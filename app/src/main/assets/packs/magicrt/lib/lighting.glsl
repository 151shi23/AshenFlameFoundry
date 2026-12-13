#ifndef MAGICRT_LIGHTING
#define MAGICRT_LIGHTING

#include "lib/sky.glsl"
#include "lib/shadow_filter.glsl"

float shadowRange() {
    return ml_ShadowTexelWorld / (2.0 * ml_ShadowTexel);
}

float sunVisibility(vec3 worldPos, vec3 normal) {
    if (sunShadowWeight() <= 0.0 || ml_ShadowTexel <= 0.0) return 1.0;
    float range = shadowRange();
    float fade = 1.0 - smoothstep(range * 0.7, range, length(worldPos.xz));
    if (fade <= 0.0) return 1.0;
    float facing = smoothstep(-0.05, 0.2, dot(normal, ml_SunDir));
    float lit = facing > 0.0 ? filteredShadow(worldPos, normal) * facing : 0.0;
    return mix(1.0, lit, fade);
}

vec3 shadowShade(float visibility) {
    vec3 sky = proceduralSky() ? skyTone().zenith : toLinear(ml_FogColor.rgb);
    sky /= max(max(sky.r, sky.g), max(sky.b, 1.0e-3));
    vec3 shade = (1.0 - opt_shadow_strength) * mix(vec3(1.0), sky, opt_shadow_tint);
    return mix(vec3(1.0), shade, (1.0 - visibility) * sunShadowWeight());
}

vec3 goldenLight(float visibility) {
    float golden = smoothstep(-0.02, 0.04, ml_SunDir.y) * (1.0 - smoothstep(0.08, 0.45, ml_SunDir.y));
    return mix(vec3(1.0), sunHue() * 1.15, opt_sun_warmth * golden * visibility);
}

float schlick(float f0, float cosTheta) {
    float m = 1.0 - clamp(cosTheta, 0.0, 1.0);
    float m2 = m * m;
    return f0 + (1.0 - f0) * m2 * m2 * m;
}


#endif
