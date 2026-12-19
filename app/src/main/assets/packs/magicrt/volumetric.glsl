// MagicRT's light shafts: the sunlight the air (and, with the camera under water, the water) scatters towards the eye, darker where
// terrain stands between the sun and the way. With rays (the RT tab's Light shafts) the shafts come from ray_shafts.glsl, traced, and are
// steadied over frames (its rays are jittered anew each frame): above water how much of the way the sun reaches; under water the light
// the water scatters itself, the sun's (VanillaRT's shafts) and the glowing blocks' (the RT tab's Light glow under water). Otherwise
// from the shadow map.
#include "lib/lighting.glsl"
#include "lib/water_medium.glsl"

uniform sampler2D ray_shafts;

const int VL_STEPS = 12;
const float UW_SHAFT_REACH = 48.0;
const float UW_SHAFT_ANISOTROPY = 0.6;
const float UW_SHAFT_GAIN = 0.5;
const float VL_DENSITY = 0.006;
const float VL_GAIN = 0.6;
const float VL_ANISOTROPY = 0.45;
const float VL_SHADOW_BIAS = 0.002;
const float VL_SKY_DISTANCE = 1.0e6;
const float RT_SHAFT_REACH = 128.0;  // ray_shafts.glsl's SHAFT_AIR_REACH
const float FRESH_WEIGHT = 0.2;
const float UW_CAUSTIC_SHARE = 0.45;  // how much the caustics' web shapes the shafts under water (VanillaRT's)
const float UW_SHAFT_RANGE = 2.0;     // ray_shafts.glsl's encodings under water
const float UW_GLOW_RANGE = 2.0;
const float UW_FRESH_WEIGHT = 0.12;   // VanillaRT's: the traced shafts under water settle over more frames
const float GLOW_GAIN = 0.5;
const float GLOW_TINT_DISTANCE = 4.0;

// The sun's light (or by night the moon's) the water scatters towards the eye along `dir` from where the light reaches, per block of the
// way's light (what multiplies the walk's sum of it): into the water past its surface, the share the water scatters, at the angle to it.
vec3 underwaterShaftLight(WaterMedium m, vec3 dir, vec3 u) {
    float phase = atmoMiePhase(dot(dir, u), UW_SHAFT_ANISOTROPY) * 12.566371;
    return keyLight() * sunIntoWater() * m.scatter * phase * opt_water_shafts * UW_SHAFT_GAIN / 0.3;
}

bool tracedShafts() {
    return ml_raysActive() && opt_rt_volumetric > 0.5;
}

float litAt(vec3 worldPos) {
    vec3 s = (ml_ShadowMatrix * vec4(worldPos, 1.0)).xyz * 0.5 + 0.5;
    if (any(lessThan(s, vec3(0.0))) || any(greaterThan(s, vec3(1.0)))) return 1.0;
    return texture(ml_ShadowMap, vec3(s.xy, s.z - VL_SHADOW_BIAS));
}

// The traced share of the way the sun reaches, per colour (stained glass in the way colours it): a 3x3 tent of ray_shafts, and the range
// it spans (the history is held in it).
vec3 tracedLit(out vec3 low, out vec3 high) {
    vec2 texel = 1.0 / vec2(textureSize(ray_shafts, 0));
    vec3 sum = vec3(0.0);
    float weight = 0.0;
    low = vec3(1.0);
    high = vec3(0.0);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec3 s = texture(ray_shafts, vUv + vec2(float(x), float(y)) * texel).rgb;
            float w = (x == 0 ? 2.0 : 1.0) * (y == 0 ? 2.0 : 1.0);
            sum += s * w;
            weight += w;
            low = min(low, s);
            high = max(high, s);
        }
    }
    return sum / weight;
}

// Light along a view ray, as the sky is: last frame's at the same direction.
vec2 previousUv(vec2 uv) {
    vec4 clip = ml_PrevViewProj * vec4(viewRayWorld(uv), 0.0);
    return clip.w > 0.0 ? clip.xy / clip.w * 0.5 + 0.5 : vec2(-1.0);
}

// `now`, steadied: blended with last frame's along this direction, held within what `low` and `high` of the traced share would give.
vec3 steadied(vec3 now, vec3 lit, vec3 low, vec3 high) {
    vec2 prev = previousUv(vUv);
    bool onScreen = all(greaterThanEqual(prev, vec2(0.0))) && all(lessThanEqual(prev, vec2(1.0)));
    if (ml_Frame == 0 || !onScreen || max(lit.r, max(lit.g, lit.b)) <= 1.0e-4) return now;
    vec3 unit = now / max(lit, vec3(1.0e-4));
    vec3 history = clamp(texture(prev_volumetric, prev).rgb, unit * low, unit * high);
    return mix(history, now, FRESH_WEIGHT);
}

// The shafts under water from the shadow map (no rays, or the RT tab's Light shafts off): the view ray walked through the water, the sun's
// light that gets to each step (thinned by the water on its way down, drawn into the caustics' web) scattered towards the eye.
vec3 underwaterShafts(vec2 uv) {
    WaterMedium m = cameraWater();
    float depth = texture(ml_SceneDepth, uv).r;
    vec3 dir = viewRayWorld(uv);
    float sceneDistance = ml_isSky(depth) ? VL_SKY_DISTANCE : length(ml_viewPos(uv, depth));
    float surface = waterSurfaceY();
    float toSurface = dir.y > 1.0e-3 ? surface / dir.y : VL_SKY_DISTANCE;
    float end = min(min(sceneDistance, toSurface), min(1.2 * underwaterVisibility(), UW_SHAFT_REACH));
    vec3 u = sunInWater();
    bool mapped = ml_ShadowTexel > 0.0 && sunShadowWeight() > 0.0;
    float stepLength = end / float(VL_STEPS);
    float t = stepLength * fract(ml_noise(gl_FragCoord.xy) + float(uint(ml_Frame) % 16u) * 0.618034);
    vec3 sum = vec3(0.0);
    for (int i = 0; i < VL_STEPS; i++) {
        vec3 q = dir * t;
        float above = max(surface - q.y, 0.0);
        float lit = mapped ? litAt(q) : 1.0;
        sum += waterTransmit(m, t + above / u.y) * lit * mix(1.0, causticShaft(q, above), UW_CAUSTIC_SHARE);
        t += stepLength;
    }
    return underwaterShaftLight(m, dir, u) * sum * stepLength;
}

// The shafts under water, traced (ray_shafts.glsl): a 3x3 tent of what its rays found, the sun's light the water scatters given its colour,
// phase and strength, the lights' glow theirs; steadied over frames along the view direction, held within the range the tent spans.
vec3 tracedUnderwater() {
    vec2 texel = 1.0 / vec2(textureSize(ray_shafts, 0));
    vec4 sum = vec4(0.0);
    float weight = 0.0;
    vec4 low = vec4(1.0e9);
    vec4 high = vec4(0.0);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec4 s = texture(ray_shafts, vUv + vec2(float(x), float(y)) * texel);
            s = s * s * vec4(vec3(UW_SHAFT_RANGE), UW_GLOW_RANGE);
            float w = (x == 0 ? 2.0 : 1.0) * (y == 0 ? 2.0 : 1.0);
            sum += s * w;
            weight += w;
            low = min(low, s);
            high = max(high, s);
        }
    }
    vec4 now = sum / weight;
    WaterMedium m = cameraWater();
    // ray_shafts' share is of the light the water takes along the way (its extinction): the scattered part of it (the medium's albedo).
    vec3 sun = underwaterShaftLight(m, viewRayWorld(vUv), sunInWater()) / m.extinct;
    // The lights' glow: a lantern's warm light, whitened, its red taken by the water on the way (a few blocks' worth).
    vec3 tint = waterTransmit(m, GLOW_TINT_DISTANCE);
    vec3 glow = mix(TORCH_COLOR, vec3(1.0), 0.4) * tint / max(ml_luma(tint), 1.0e-3) * opt_rt_water_glow * GLOW_GAIN;
    vec3 colour = sun * now.rgb + glow * now.a;
    vec2 prev = previousUv(vUv);
    bool onScreen = all(greaterThanEqual(prev, vec2(0.0))) && all(lessThanEqual(prev, vec2(1.0)));
    if (ml_Frame == 0 || !onScreen) return colour;
    vec3 history = clamp(texture(prev_volumetric, prev).rgb, sun * low.rgb + glow * low.a, sun * high.rgb + glow * high.a);
    return mix(history, colour, UW_FRESH_WEIGHT);
}

vec3 underwaterLight() {
    return tracedShafts() ? tracedUnderwater() : opt_water_shafts > 0.0 ? underwaterShafts(vUv) : vec3(0.0);
}

void main() {
    if (ml_inNether()) {
        fragColor = vec4(0.0);
        return;
    }
    if (cameraSubmerged()) {
        fragColor = vec4(underwaterLight(), 1.0);
        return;
    }
    bool traced = tracedShafts();
    if (opt_volumetric <= 0.0 || sunShadowWeight() <= 0.0 || (!traced && ml_ShadowTexel <= 0.0)) {
        fragColor = vec4(0.0);
        return;
    }
    float depth = texture(ml_SceneDepth, vUv).r;
    vec3 dir = viewRayWorld(vUv);
    float sceneDistance = ml_isSky(depth) ? VL_SKY_DISTANCE : length(ml_viewPos(vUv, depth));
    float end = min(sceneDistance, traced ? RT_SHAFT_REACH : shadowRange());
    vec3 lit = vec3(0.0);
    vec3 low = vec3(0.0);
    vec3 high = vec3(1.0);
    if (traced) {
        lit = tracedLit(low, high);
    } else {
        float stepLength = end / float(VL_STEPS);
        float t = stepLength * fract(ml_noise(gl_FragCoord.xy) + float(uint(ml_Frame) % 16u) * 0.618034);
        float mapped = 0.0;
        for (int i = 0; i < VL_STEPS; i++) {
            mapped += litAt(dir * t);
            t += stepLength;
        }
        lit = vec3(mapped / float(VL_STEPS));
    }
    float density = VL_DENSITY * opt_volumetric * (1.0 + currentWeather().overcast);
    float amount = 1.0 - exp(-density * end);
    float anisotropy = ml_inEnd() ? END_VOLUMETRIC_ANISOTROPY : VL_ANISOTROPY;
    float phase = atmoMiePhase(dot(dir, ml_SunDir), anisotropy) * 12.566371;
    // The sun's, gone behind the rain's clouds as it rains.
    vec3 light = ml_inEnd() ? END_LIGHT_HUE * END_VOLUMETRIC_GAIN : sunHue() * sunShadowWeight() * VL_GAIN * (1.0 - 0.85 * rainLevel());
    vec3 shafts = light * lit * amount * phase;
    fragColor = vec4(traced ? steadied(shafts, lit, low, high) : shafts, 1.0);
}
