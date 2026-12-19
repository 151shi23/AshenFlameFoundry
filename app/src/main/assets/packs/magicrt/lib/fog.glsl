#ifndef MAGICRT_FOG
#define MAGICRT_FOG

#include "lib/sky.glsl"
#include "lib/nether.glsl"

const float FOG_SUN_GLOW = 0.6;
const float FOG_HEIGHT_FALLOFF = 0.06;
const float FOG_BELOW_CAMERA = 4.0;
const float FOG_MAX_HEIGHT_GAIN = 8.0;
const float FOG_MAX_AMOUNT = 0.85;
const float GAME_FOG_MIN_KEEP = 0.3;

vec3 fogLight(vec3 dir) {
    if (ml_inNether()) return netherHaze(dir);
    if (ml_inEnd()) return endHaze(dir);
    vec3 level = normalize(vec3(dir.x, max(dir.y, 0.0) * 0.3 + 0.02, dir.z));
    vec3 base = proceduralSky() ? skyBase(level) : toLinear(ml_FogColor.rgb);
    float mu = max(dot(dir, keyLightDir()), 0.0);
    vec3 glow = (sunIsKeyLight() ? sunRadiance() : moonLight()) * atmoMiePhase(mu, 0.7) * FOG_SUN_GLOW;
    return base + glow * (1.0 - currentWeather().overcast * 0.7);
}

float heightGain(float surfaceHeight) {
    float k = FOG_HEIGHT_FALLOFF;
    float atCamera = exp(-k * FOG_BELOW_CAMERA);
    if (abs(surfaceHeight) < 0.01) return atCamera;
    return clamp(atCamera * (1.0 - exp(-k * surfaceHeight)) / (k * surfaceHeight), 0.0, FOG_MAX_HEIGHT_GAIN);
}

float fogAmount(vec3 viewPos) {
    if (ml_inNether()) return netherHazeAmount(viewPos);
    if (ml_inEnd()) return endHazeAmount(viewPos);
    if (opt_fog < 0.5) return 0.0;
    vec3 world = (ml_InvView * vec4(viewPos, 1.0)).xyz;
    float distance = max(length(viewPos) - opt_fog_start, 0.0);
    float density = opt_fog_density * (1.0 + currentWeather().overcast * 2.0);
    density *= mix(1.0, heightGain(world.y), opt_height_fog);
    return clamp(1.0 - exp(-density * distance), 0.0, FOG_MAX_AMOUNT);
}

float gameFogAmount(vec3 viewPos) {
    float range = ml_FogControl.y - ml_FogControl.x;
    if (ml_FogControl.z <= 0.0 || range <= 0.0) return 0.0;
    return clamp((length(viewPos) / ml_FogControl.z - ml_FogControl.x) / range, 0.0, 1.0);
}

vec3 clearGameFogBy(vec3 sceneDisplay, vec3 viewPos, float share) {
    float f = gameFogAmount(viewPos) * share;
    vec3 cleared = (sceneDisplay - ml_FogColor.rgb * f) / max(1.0 - f, GAME_FOG_MIN_KEEP);
    return clamp(cleared, 0.0, 1.0);
}

vec3 clearGameFog(vec3 sceneDisplay, vec3 viewPos) {
    return clearGameFogBy(sceneDisplay, viewPos, opt_clear_game_fog);
}

#endif
