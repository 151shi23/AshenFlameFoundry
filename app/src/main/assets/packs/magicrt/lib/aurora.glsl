#ifndef MAGICRT_AURORA
#define MAGICRT_AURORA

#include "lib/time.glsl"
#include "lib/noise.glsl"

const int AURORA_LAYERS = 10;
const vec3 AURORA_LOW = vec3(0.12, 1.0, 0.55);
const vec3 AURORA_HIGH = vec3(0.55, 0.2, 1.0);
const float AURORA_GAIN = 0.07;

vec3 aurora(vec3 dir) {
    float night = nightWeight() * (1.0 - currentWeather().overcast);
    if (opt_aurora <= 0.0 || night <= 0.0 || dir.y <= 0.04) return vec3(0.0);
    vec3 glow = vec3(0.0);
    for (int i = 0; i < AURORA_LAYERS; i++) {
        float layer = float(i) / float(AURORA_LAYERS);
        vec2 p = dir.xz / dir.y * (0.9 + layer * 0.5);
        float curtain = fbm(vec3(p.x * 0.35 + ml_Time * 0.015, p.y * 1.6, layer * 0.4 + ml_Time * 0.03), 3);
        float band = smoothstep(0.55, 0.9, curtain) * (1.0 - layer);
        glow += mix(AURORA_LOW, AURORA_HIGH, layer) * band;
    }
    return glow * AURORA_GAIN * night * opt_aurora * smoothstep(0.04, 0.3, dir.y);
}

#endif
