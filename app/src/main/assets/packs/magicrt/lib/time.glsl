#ifndef MAGICRT_TIME
#define MAGICRT_TIME

#include "lib/weather.glsl"
#include "lib/atmosphere.glsl"

struct SkyTone {
    vec3 zenith;
    vec3 horizon;
};

const vec3 SIDE_HORIZON = vec3(0.0, 0.03, 0.9995);
const int LIGHT_SUN_HUE = 0;
const int LIGHT_SUN_RADIANCE = 1;
const int LIGHT_ZENITH = 2;
const int LIGHT_HORIZON = 3;
const int LIGHT_AMBIENT = 4;
const int LIGHT_SUN_RAW = 5;
const int LIGHT_SKY_UP = 6;
const int LIGHT_MOON = 7;
const int LIGHT_TEXELS = 8;

float goldenWeight() {
    float e = ml_SunDir.y;
    return smoothstep(-0.1, 0.0, e) * (1.0 - smoothstep(0.06, 0.3, e));
}

float duskWeight() {
    float e = ml_SunDir.y;
    return smoothstep(-0.3, -0.08, e) * (1.0 - smoothstep(-0.06, 0.04, e));
}

float nightWeight() {
    return 1.0 - smoothstep(-0.28, -0.08, ml_SunDir.y);
}

float sunShadowWeight() {
    return smoothstep(-0.02, 0.08, ml_SunDir.y);
}

vec3 moonDir() {
    return -ml_SunDir;
}

bool sunIsKeyLight() {
    return ml_SunDir.y > -0.04;
}

vec3 keyLightDir() {
    return sunIsKeyLight() ? ml_SunDir : moonDir();
}

vec3 weatherGrade(vec3 c) {
    Weather w = currentWeather();
    vec3 grey = vec3(ml_luma(c)) * vec3(0.92, 0.96, 1.0);
    return mix(c, grey, w.overcast * 0.85) * (1.0 - w.darken * 1.6);
}

#ifdef MAGICRT_COMPUTE_LIGHT

vec3 sunHue() {
    vec3 t = atmoTransmittance(ml_SunDir.y);
    return t / max(max(t.r, t.g), max(t.b, 1.0e-4));
}

vec3 sunLightRaw() {
    return atmoSunLight(ml_SunDir);
}

vec3 sunRadiance() {
    return sunLightRaw() * (1.0 - currentWeather().overcast * 0.8);
}

vec3 moonLight() {
    return vec3(0.5, 0.6, 0.85) * 0.07 * smoothstep(-0.02, 0.15, -ml_SunDir.y) * (1.0 - currentWeather().overcast * 0.8);
}

SkyTone skyTone() {
    vec3 zenith = atmoExpose(atmoSky(vec3(0.0, 1.0, 0.0), ml_SunDir));
    vec3 horizon = atmoExpose(atmoSky(SIDE_HORIZON, ml_SunDir));
    return SkyTone(weatherGrade(zenith), weatherGrade(horizon));
}

vec3 skyUp() {
    return skyTone().zenith;
}

vec3 ambientLight() {
    SkyTone tone = skyTone();
    return mix(tone.zenith, tone.horizon, 0.45) + moonLight() * 0.5 + vec3(0.004, 0.005, 0.008);
}

#else

vec3 frameLight(int index) {
    return texelFetch(pass_frame_light, ivec2(index, 0), 0).rgb;
}

vec3 sunHue() { return frameLight(LIGHT_SUN_HUE); }
vec3 sunLightRaw() { return frameLight(LIGHT_SUN_RAW); }
vec3 sunRadiance() { return frameLight(LIGHT_SUN_RADIANCE); }
vec3 moonLight() { return frameLight(LIGHT_MOON); }
SkyTone skyTone() { return SkyTone(frameLight(LIGHT_ZENITH), frameLight(LIGHT_HORIZON)); }
vec3 skyUp() { return frameLight(LIGHT_SKY_UP); }
vec3 ambientLight() { return frameLight(LIGHT_AMBIENT); }

#endif

// The sun's light; behind the game's rain clouds as it rains (the World tab's Rain has the runtime dim ml_SunStrength itself).
vec3 sunLight() {
    return sunHue() * ml_SunStrength * (1.0 - 0.75 * gameRain());
}

vec3 keyLight() {
    return sunIsKeyLight() ? sunLight() : moonLight();
}

vec3 timeTint() {
    vec3 tint = mix(vec3(1.0), mix(vec3(1.0), sunHue(), 0.55), goldenWeight());
    tint = mix(tint, vec3(0.74, 0.8, 0.95), duskWeight());
    return mix(tint, vec3(0.58, 0.68, 1.0), nightWeight());
}

#endif
