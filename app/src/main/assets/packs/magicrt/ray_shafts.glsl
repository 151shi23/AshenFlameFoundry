// MagicRT: the light shafts, traced (in place of the shadow map's).
//
// Above water: along each view ray, out to what it meets (or the shafts' reach), at points jittered anew each frame, more with the RT
// tab's Ray count (the volumetric pass steadies them), whether the sun reaches each: terrain in between casts the shafts' shadows, through trees, past cliffs, into caves.
//
// Under water (the camera in it), VanillaRT's: the view ray is walked through the water in steps (as many as above it); at each, a ray towards the sun
// as the water bends it says whether terrain (a cliff, a ship's hull, the seabed's own hills) is in the way, and the light that gets there,
// thinned by the water on its way down and drawn into the caustics' web, is what the water scatters towards the eye. Shadowed water stays
// dark: the shafts fall between the shadows. With the RT tab's Light glow under water, the same walk for the lights near the camera
// (rays_scene's: sea lanterns, glowstone, lanterns, lava): at each step whether the light that matters most to this view ray is in sight
// (every other step, the next one's), and what the water scatters of its light, so each light hangs in a glow of its own, shadowed by
// what stands in its way.
//
// Out, above water: rgb the share of the way the sun reaches (1 all of it), per colour (stained glass in the way colours it); a 1. Under water: rgb the sun's light the water scatters
// towards the eye as a share, per colour, of what all the way's light would give before the shadows, the caustics and the phase have their
// say (volumetric.glsl gives it the light's colour, the phase and the strength), sqrt-encoded over UW_SHAFT_RANGE; a the lights' glow
// (volumetric.glsl gives it their colour), sqrt-encoded over UW_GLOW_RANGE.
#include "lib/rt.glsl"

const float SHAFT_AIR_REACH = 128.0;  // volumetric.glsl's RT_SHAFT_REACH

const float UW_SHAFT_REACH = 48.0;    // volumetric.glsl's
const float UW_SHAFT_RANGE = 2.0;     // and the encodings it reads
const float UW_GLOW_RANGE = 2.0;
const float UW_UNKNOWN_DEPTH = 4.0;   // water_medium.glsl's: the surface when the water tracking does not know it
const float UW_CAUSTIC_SHARE = 0.45;  // how much the caustics' web shapes the shafts (VanillaRT's)
const float GLOW_REACH = 15.0;        // blocks past a light's edge its light reaches (the game's fifteen levels of block light)
const float GLOW_ANISOTROPY = 0.5;    // the water scatters a light's glow forward: brighter looking towards the light

// ---- the caustics' coarse web, which the shafts follow down (water_medium.glsl's causticShaft) ----
const float UW_CAUSTIC_FADE = 18.0;
const float UW_CAUSTIC_CELL = 1.15;
const float UW_CAUSTIC_FINE = 0.55;
const float UW_CAUSTIC_LINE = 0.05;
const float UW_CAUSTIC_SPREAD = 0.09;
const float UW_CAUSTIC_FLOOR = 0.4;
const float UW_CAUSTIC_PEAK = 3.8;
const float UW_CAUSTIC_MEAN = 0.18;

vec4 hash42(vec2 p) {
    vec4 p4 = fract(p.xyxy * vec4(0.1031, 0.1030, 0.0973, 0.1099));
    p4 += dot(p4, p4.wzxy + 33.33);
    return fract((p4.xxyz + p4.yzzw) * p4.zywx);
}

float causticEdge(vec2 p, float time) {
    vec2 cell = floor(p);
    vec2 f = p - cell;
    float nearest = 8.0;
    float second = 8.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 o = vec2(float(x), float(y));
            vec4 h = hash42(cell + o);
            vec2 wander = 0.38 * vec2(sin(time * (0.7 + 0.6 * h.z) + 6.2831853 * h.x), cos(time * (0.6 + 0.7 * h.w) + 6.2831853 * h.y));
            float d = length(o + 0.5 + wander - f);
            second = d < nearest ? nearest : min(second, d);
            nearest = min(nearest, d);
        }
    }
    return second - nearest;
}

// The caustics' light at `q`, `depth` blocks under the surface (1 where there are none).
float causticShaft(vec3 q, float depth, vec3 u) {
    float strength = depth > 0.0 ? smoothstep(0.0, 1.2, depth) * exp(-depth / UW_CAUSTIC_FADE) * clamp(opt_wave_strength, 0.0, 1.0) : 0.0;
    if (strength <= 0.02) return 1.0;
    float t = rl_CameraPos.w;
    vec2 origin = (q + u * (depth / u.y) + rl_CameraPos.xyz).xz / UW_CAUSTIC_CELL;
    float width = UW_CAUSTIC_LINE * (1.0 + depth * UW_CAUSTIC_SPREAD);
    float web = min(1.44 * exp(-causticEdge(origin + t * vec2(0.05, 0.03), t * 0.9) / width), 1.0);
    float distance = max(length(q), 1.0e-3);
    float footprint = distance * (2.0 / (rl_Proj[1][1] * rl_InputSize.y)) / max(abs(q.y) / distance, 0.15);
    float clarity = clamp(1.6 * width * UW_CAUSTIC_CELL * UW_CAUSTIC_FINE / max(footprint, 1.0e-4), 0.0, 1.0);
    return mix(1.0, mix(UW_CAUSTIC_FLOOR, UW_CAUSTIC_PEAK, mix(UW_CAUSTIC_MEAN, web, clarity)), strength);
}

// The march's steps, air and water: more with the RT tab's Ray count.
int marchSteps() {
    return 8 + 2 * int(rl_rayCount());
}

// [0, 1): this pixel's, a new one each frame (VanillaRT's: interleaved gradient noise, stepped by the golden ratio over 64 frames).
float stepJitter(ivec2 p) {
    return fract(52.9829189 * fract(0.06711056 * float(p.x) + 0.00583715 * float(p.y)) + float(uint(rl_Info.x) % 64u) * 0.618034);
}

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

// ---- the lights' glow ----
// A light's strength `d` blocks from its middle, as the game's light falls: none GLOW_REACH blocks past its edge; big lights (a lava pool,
// a wall of glowstone) brighter.
float glowFalloff(vec4 light, float d) {
    float x = clamp(1.0 - max(d - light.w, 0.0) / GLOW_REACH, 0.0, 1.0);
    return 1.1 * x * x * clamp(light.w / 0.3, 1.0, 3.0);
}

// What the water at `q`, `t` blocks along the view ray `dir`, scatters towards the eye of `light`'s light: as strong as the light is
// there, if it is in sight, thinned by the water from the light and on to the eye (`extinct`, as luminance).
float glowAt(vec4 light, vec3 q, float t, vec3 dir, float extinct) {
    vec3 to = light.xyz - q;
    float d = length(to);
    float strength = glowFalloff(light, d);
    if (strength <= 0.0) return 0.0;
    vec3 l = to / max(d, 1.0e-4);
    float seen = d <= light.w ? 1.0 : rl_traceLightShadow(q, l, d - light.w);
    return strength * seen * rtMiePhase(dot(l, dir), GLOW_ANISOTROPY) * 12.566371 * exp(-extinct * (t + d));
}

// The two lights that matter most to the view ray out to `end`: by how strong each is where the way passes nearest it, thinned by the
// water to there. -1 for none.
ivec2 brightestLights(vec3 dir, float end, float extinct) {
    float best = 0.0;
    float second = 0.0;
    ivec2 picked = ivec2(-1);
    uint count = rl_lightCount();
    for (uint i = 0u; i < count; i++) {
        vec4 light = rl_sceneLight(i);
        float t0 = clamp(dot(light.xyz, dir), 0.0, end);
        float h = length(light.xyz - dir * t0);
        float score = glowFalloff(light, h) * exp(-extinct * (t0 + h));
        if (score > best) {
            second = best;
            picked.y = picked.x;
            best = score;
            picked.x = int(i);
        } else if (score > second) {
            second = score;
            picked.y = int(i);
        }
    }
    return picked;
}

void underwater(ivec2 p) {
    bool sunOn = opt_water_shafts > 0.0;
    bool glowOn = opt_rt_water_glow > 0.0 && rl_lightCount() > 0u;
    if (!sunOn && !glowOn) {
        rl_write(p, vec4(0.0));
        return;
    }
    float depth = rl_depth(p);
    vec3 dir = normalize(mat3(rl_InvView) * rl_viewPos(rl_uv(p), 0.5));
    float sceneDistance = depth >= 1.0 ? 1.0e6 : length(rl_viewPos(rl_uv(p), depth));
    // The water lasts to its surface (the game writes no depth for it: the surface drawn over the pixel, or the plane at its height).
    if (rl_translucent(p)) sceneDistance = min(sceneDistance, rl_translucentDistance(p));
    float surface = rl_Water.z > 0.0 ? max(rl_Water.y, 0.0) : UW_UNKNOWN_DEPTH;
    float toSurface = dir.y > 1.0e-3 ? surface / dir.y : 1.0e6;
    float end = min(min(sceneDistance, toSurface), min(1.2 * rtWaterVisibility(), UW_SHAFT_REACH));
    vec3 extinct = rtWaterExtinct();
    float extinctLuma = luma(extinct);
    vec3 u = rtSunInWater();
    ivec2 lights = glowOn ? brightestLights(dir, end, extinctLuma) : ivec2(-1);
    vec4 first = lights.x >= 0 ? rl_sceneLight(uint(lights.x)) : vec4(0.0);
    vec4 next = lights.y >= 0 ? rl_sceneLight(uint(lights.y)) : vec4(0.0);
    int steps = marchSteps();
    float stepLength = end / float(steps);
    float t = stepLength * stepJitter(p);
    vec3 sun = vec3(0.0);
    float glow = 0.0;
    for (int i = 0; i < steps; i++) {
        vec3 q = dir * t;
        if (sunOn) {
            float above = max(surface - q.y, 0.0);
            float lit = rl_traceShadow(q, u, above / max(u.y, 0.05) + UW_SHAFT_REACH);
            sun += exp(-extinct * (t + above / u.y)) * lit * mix(1.0, causticShaft(q, above, u), UW_CAUSTIC_SHARE);
        }
        if (lights.x >= 0) glow += glowAt(first, q, t, dir, extinctLuma);
        if (lights.y >= 0 && (i & 1) == 1) glow += 2.0 * glowAt(next, q, t, dir, extinctLuma);
        t += stepLength;
    }
    sun *= extinct * stepLength;
    glow *= luma(rtWaterScatter()) * stepLength;
    rl_write(p, vec4(sqrt(clamp(sun / UW_SHAFT_RANGE, 0.0, 1.0)), sqrt(clamp(glow / UW_GLOW_RANGE, 0.0, 1.0))));
}

void main() {
    ivec2 p = rl_pixel();
    if (!rl_inside(p)) return;
    // The camera under water, as MagicRT's passes take it (water_medium.glsl's cameraSubmerged).
    bool submerged = rl_Water.x > 0.5 && opt_water > 0.5;
    if (opt_rt_volumetric < 0.5 || !rl_sceneReady()) {
        rl_write(p, submerged ? vec4(0.0) : vec4(1.0));
        return;
    }
    if (submerged) {
        underwater(p);
        return;
    }
    vec3 sun = rtSunDir();
    if (opt_volumetric <= 0.0 || sun.y < -0.05) {
        rl_write(p, vec4(1.0));
        return;
    }
    float depth = rl_depth(p);
    vec3 dir = normalize(mat3(rl_InvView) * rl_viewPos(rl_uv(p), 0.5));
    float end = depth >= 1.0 ? SHAFT_AIR_REACH : min(length(rl_viewPos(rl_uv(p), depth)), SHAFT_AIR_REACH);
    float jitter = rl_random2(p, 7u).x;
    vec3 lit = vec3(0.0);
    int steps = marchSteps();
    for (int i = 0; i < steps; i++) {
        float t = end * (float(i) + jitter) / float(steps);
        lit += rl_traceTinted(dir * t, sun, RT_SHADOW_REACH);  // through stained glass, its colour
    }
    rl_write(p, vec4(lit / float(steps), 1.0));
}
