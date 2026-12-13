// MagicRT's ambient occlusion and, with rays, the light the surroundings bounce (ray_gi.glsl), steadied over frames (gi_wide.glsl then
// filters it once more, wider). Each frame's rays are few and new: a 3x3 Gaussian of them over this surface, blended with what this surface held last frame (found where it
// was then, the camera's move and turn undone), and that held inside the range the rays round it span now (so nothing old smears), they
// settle within a few frames. Without rays, or with the RT tab's Ambient occlusion and Global illumination off, the occlusion is the
// screen-space one (the depth around the pixel).
//
// Out 0: rgb the bounced light (linear, what the albedo multiplies; 0 without it), a the ambient occlusion (1 open). Out 1: the surface
// (surfaceAt), for gi_wide.
uniform sampler2D ray_gi;
layout(location = 1) out vec4 geometry;

const int AO_SAMPLES = 8;
const float AO_MAX_SCREEN = 0.06;
const float AO_NETHER_REACH = 2.0;
const float GI_RANGE = 2.0;      // ray_gi.glsl's encoding
const float GI_BLUR = 1.0;       // ray_gi texels: each one's rays joined with its neighbours'
const float FRESH_WEIGHT = 0.08;
const float DEPTH_KEEP = 0.04;   // a neighbour's share of the distance off this pixel's, past which it is another surface

float screenAo(float depth) {
    vec3 p = ml_viewPos(vUv, depth);
    float reach = opt_ao_radius * (ml_inNether() ? AO_NETHER_REACH : 1.0);
    float footprint = reach * ml_Proj[1][1] * 0.5 / max(-p.z, 1.0e-3);
    float radius = reach * min(1.0, AO_MAX_SCREEN / max(footprint, 1.0e-5));
    vec3 n = ml_viewNormal(p);
    vec3 t = normalize(abs(n.z) < 0.99 ? cross(n, vec3(0.0, 0.0, 1.0)) : cross(n, vec3(0.0, 1.0, 0.0)));
    vec3 b = cross(n, t);
    float spin = ml_noise(gl_FragCoord.xy) * 6.2831853;
    float occlusion = 0.0;
    for (int i = 0; i < AO_SAMPLES; i++) {
        float fi = float(i);
        float angle = fi * 2.3999632 + spin;
        float r = sqrt((fi + 0.5) / float(AO_SAMPLES));
        vec3 h = vec3(cos(angle) * r, sin(angle) * r, sqrt(max(1.0 - r * r, 0.0)));
        float scale = mix(0.2, 1.0, fract(fi * 0.618034 + spin * 0.159));
        vec3 s = p + (t * h.x + b * h.y + n * h.z) * radius * scale;
        vec2 suv = ml_project(s);
        if (suv.x < 0.0 || suv.y < 0.0 || suv.x > 1.0 || suv.y > 1.0) continue;
        vec3 sp = ml_viewPos(suv, texture(ml_SceneDepth, suv).r);
        float range = smoothstep(0.0, 1.0, radius / max(abs(p.z - sp.z), 1.0e-3));
        occlusion += (sp.z >= s.z + 0.03 ? 1.0 : 0.0) * range;
    }
    float ao = 1.0 - occlusion / float(AO_SAMPLES);
    return pow(clamp(ao, 0.0, 1.0), 1.4);
}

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
    if (ml_isSky(depth)) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    bool rtAo = ml_raysActive() && opt_rt_ao > 0.5;
    bool rtGi = ml_raysActive() && opt_rt_gi > 0.5;
    // The sun's light through stained glass comes in the same channel as the bounce (ray_gi.glsl), with the RT tab's Sun shadows.
    bool rtGlass = ml_raysActive() && opt_rt_sun > 0.5;
    if (!rtAo && !rtGi && !rtGlass) {
        fragColor = vec4(vec3(0.0), screenAo(depth));
        return;
    }
    // This frame's rays: a 3x3 Gaussian of them over this surface (a neighbour at another distance is another surface, left out), and
    // the range they span, which the history is held in.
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
    if (ml_Frame != 0 && onScreen) result = mix(clamp(texture(prev_ao, prev), low, high), now, FRESH_WEIGHT);
    if (!rtAo && !rtGi) result.a = screenAo(depth);
    if (!rtGi && !rtGlass) result.rgb = vec3(0.0);
    fragColor = result;
}
