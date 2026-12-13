#ifndef MAGICRT_RELIGHT
#define MAGICRT_RELIGHT

#include "lib/time.glsl"

const float NIGHT_SKY_LEVEL = 0.1;
const float GAME_NIGHT_LEVEL = 0.2;

float skyLightLevel(float daylight) {
    return mix(NIGHT_SKY_LEVEL, 1.0, clamp(daylight, 0.0, 1.0));
}

float gameLightLevel(float daylight) {
    return mix(GAME_NIGHT_LEVEL, 1.0, clamp(daylight, 0.0, 1.0));
}

float targetDaylight() {
    return smoothstep(-0.12, 0.3, ml_SunDir.y);
}

vec3 relight(vec3 linearColor) {
    if (ml_TimeCustom > 0.5) {
        float ratio = skyLightLevel(targetDaylight()) / max(gameLightLevel(ml_GameDaylight), 0.05);
        linearColor *= clamp(ratio, 0.0, 4.0) * timeTint();
        linearColor = mix(linearColor, vec3(ml_luma(linearColor)), nightWeight() * 0.35);
    } else {
        linearColor *= skyLightLevel(ml_GameDaylight) / gameLightLevel(ml_GameDaylight);
    }
    if (ml_Weather != ML_WEATHER_GAME) {
        Weather w = currentWeather();
        linearColor = mix(linearColor, vec3(ml_luma(linearColor)), w.overcast * 0.4) * (1.0 - w.darken);
    }
    return linearColor;
}

#endif
