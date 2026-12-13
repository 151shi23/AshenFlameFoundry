// VanillaRT: the light round each pixel the rays find (ray_gi: the bounce and how much of the sky they find), steadied over frames, as
// MagicRT's ao pass steadies its own: a 3x3 Gaussian of this frame's rays over this surface (a neighbour at another distance is another
// surface, left out), blended with what this surface held last frame (found where it was then, the camera's move and turn undone) and
// held inside the range the rays round it span now, so nothing old smears. gi_wide.glsl filters it once more, wider; light_acc.glsl
// brings it to the screen.
//
// Out 0: rgb the bounced light (linear, what the albedo multiplies), a how much of the sky the pixel sees (1 open). Out 1: the surface
// (surfaceAt), for gi_wide.
uniform sampler2D ray_gi;
layout(location = 1) out vec4 geometry;

const float GI_RANGE = 2.0;      // ray_gi.glsl's encoding
const float GI_BLUR = 1.0;       // ray_gi texels: each one's rays joined with its neighbours'
const float FRESH_WEIGHT = 0.08;
const float DEPTH_KEEP = 0.04;   // a neighbour's share of the distance off this pixel's, past which it is another surface

vec4 traced(vec2 uv) {
    vec4 s = texture(ray_gi, uv);
    return vec4(s.rgb * s.rgb * GI_RANGE, s.a);
}

// This texel's surface, for gi_wide.glsl's taps (one read each, in place of the scene's depth and the terrain's normal at full size):
// xyz its place relative to the camera; w its normal's bytes as the terrain G-buffer holds them (r + g * 256 + b * 65536, which a float
// holds exactly), -1 where that holds no face (a mob, the far LOD), -2 the sky.
vec4 surfaceAt(float depth) {
    if (ml_isSky(depth)) return vec4(0.0, 0.0, 0.0, -2.0);
    vec3 q = (ml_InvView * vec4(ml_viewPos(vUv, depth), 1.0)).xyz;
    vec4 n = texture(ml_TerrainNormal, vUv);
    if (n.a <= 0.5 || ml_isLodCoverage(n.a)) return vec4(q, -1.0);
    uvec3 b = uvec3(n.rgb * 255.0 + 0.5);
    return vec4(q, float(b.r + b.g * 256u + b.b * 65536u));
}

void main() {
    float depth = texture(ml_SceneDepth, vUv).r;
    geometry = surfaceAt(depth);
    if (!ml_raysActive() || ml_isSky(depth)) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    vec3 viewPos = ml_viewPos(vUv, depth);
    float distance = length(viewPos);
    vec2 texel = 1.0 / vec2(textureSize(ray_gi, 0));
    vec4 sum = vec4(0.0);
    float weight = 0.0;
    vec4 low = vec4(1.0e9);
    vec4 high = vec4(-1.0e9);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 uv = vUv + vec2(float(x), float(y)) * texel;
            float d = length(ml_viewPos(uv, texture(ml_SceneDepth, uv).r));
            if (abs(d - distance) > DEPTH_KEEP * distance + 0.1) continue;
            vec4 s = traced(uv);
            float w = exp(-float(x * x + y * y) / (2.0 * GI_BLUR * GI_BLUR));
            sum += s * w;
            weight += w;
            low = min(low, s);
            high = max(high, s);
        }
    }
    vec4 now = weight > 0.0 ? sum / weight : traced(vUv);
    if (any(greaterThan(low, high))) {
        low = now;
        high = now;
    }
    // Where this surface was last frame: its place relative to the camera then (the camera's move undone), through last frame's view.
    vec3 world = (ml_InvView * vec4(viewPos, 1.0)).xyz;
    vec4 clip = ml_PrevViewProj * vec4(world + ml_CameraPos - ml_PrevCameraPos, 1.0);
    vec2 prev = clip.w > 0.0 ? clip.xy / clip.w * 0.5 + 0.5 : vec2(-1.0);
    bool onScreen = all(greaterThanEqual(prev, vec2(0.0))) && all(lessThanEqual(prev, vec2(1.0)));
    vec4 result = now;
    if (ml_Frame != 0 && onScreen) result = mix(clamp(texture(prev_gi_acc, prev), low, high), now, FRESH_WEIGHT);
    fragColor = result;
}
