// MagicRT: the light round each pixel (the ao pass's: the rays' bounce and how much of the sky they find, steadied over frames), filtered
// once more and wider: 5x5 taps WIDE_STEP texels apart (a step of an à-trous filter), over this surface only. A tap off this pixel's
// plane (a block's step, the wall behind a pillar) or facing another way (the floor at a wall's foot) is left out, so a wall's light
// stays off the floor beside it and a block's edge stays sharp, while the few rays a pixel takes settle into smooth light. Without
// rays, the ao pass's as it is.
//
// Out: as the ao pass's: rgb the bounced light (linear, what the albedo multiplies; 0 without it), a the ambient occlusion (1 open).
const float WIDE_STEP = 2.0;         // ao texels between taps
const float WIDE_BLUR = 1.5;         // taps: the Gaussian over the 5x5
const float PLANE_KEEP = 0.03;       // blocks off this pixel's plane past which a tap is another surface, and per block of distance
const float PLANE_KEEP_FAR = 0.004;  // (the depth's own error grows with it)
const float FACING_KEEP = 16.0;      // how sharply a tap facing another way is left out

// A block face's own facing: the G-buffer's normal (bent by its texture) snapped to its axis, when near one.
vec3 faceAxis(vec3 n) {
    vec3 a = abs(n);
    if (max(a.x, max(a.y, a.z)) < 0.9) return n;  // off the axes (grass, flowers): its own
    if (a.x >= a.y && a.x >= a.z) return vec3(sign(n.x), 0.0, 0.0);
    if (a.y >= a.z) return vec3(0.0, sign(n.y), 0.0);
    return vec3(0.0, 0.0, sign(n.z));
}

// The surface's facing at `uv`, world space: its block face's, from the terrain G-buffer; `fallback` where that holds none (a mob, the
// far LOD).
vec3 facing(vec2 uv, vec3 fallback) {
    vec4 n = texture(ml_TerrainNormal, uv);
    return n.a > 0.5 && !ml_isLodCoverage(n.a) ? faceAxis(normalize(n.xyz * 2.0 - 1.0)) : fallback;
}

// A tap's facing, from its surface's normal bytes (the accumulation pass's surfaceAt, w): as facing() finds it there; `fallback` where
// it holds no face.
vec3 tapFacing(float code, vec3 fallback) {
    if (code < 0.0) return fallback;
    uint v = uint(code);
    vec3 n = vec3(float(v & 255u), float((v >> 8u) & 255u), float(v >> 16u)) / 255.0;
    return faceAxis(normalize(n * 2.0 - 1.0));
}

void main() {
    vec4 centre = texture(pass_ao, vUv);
    float depth = texture(ml_SceneDepth, vUv).r;
    vec3 viewPos = ml_viewPos(vUv, depth);
    vec3 fromDepth = ml_worldNormal(viewPos);  // before any branch: it takes the pixels round it
    bool traced = ml_raysActive() && (opt_rt_gi > 0.5 || opt_rt_ao > 0.5 || opt_rt_sun > 0.5);
    if (!traced || ml_isSky(depth)) {
        fragColor = centre;
        return;
    }
    vec3 world = (ml_InvView * vec4(viewPos, 1.0)).xyz;
    vec3 n = facing(vUv, fromDepth);
    float keep = PLANE_KEEP + PLANE_KEEP_FAR * length(viewPos);
    // Each tap's surface as the accumulation pass found it at that texel (its second output: one read, near the others, where the
    // scene's depth and the terrain's normal were two at full size, far apart).
    ivec2 size = textureSize(pass_ao, 0);
    ivec2 at = ivec2(gl_FragCoord.xy);
    vec4 sum = vec4(0.0);
    float weight = 0.0;
    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            ivec2 t = at + ivec2(x, y) * int(WIDE_STEP);
            if (any(lessThan(t, ivec2(0))) || any(greaterThanEqual(t, size))) continue;
            vec4 g = texelFetch(pass_ao_1, t, 0);
            if (g.w < -1.5) continue;  // the sky
            float off = dot(n, g.xyz - world) / keep;
            float turn = pow(max(dot(n, tapFacing(g.w, n)), 0.0), FACING_KEEP);
            float w = exp(-float(x * x + y * y) / (2.0 * WIDE_BLUR * WIDE_BLUR) - off * off) * turn;
            sum += texelFetch(pass_ao, t, 0) * w;
            weight += w;
        }
    }
    fragColor = weight > 1.0e-4 ? sum / weight : centre;
}
