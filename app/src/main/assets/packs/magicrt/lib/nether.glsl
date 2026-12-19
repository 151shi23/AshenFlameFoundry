#ifndef MAGICRT_NETHER
#define MAGICRT_NETHER

const float NETHER_HUE_KEEP = 0.2;
const float NETHER_AMBIENT = 0.13;
const float NETHER_AMBIENT_UP = 0.7;
const float NETHER_AMBIENT_DOWN = 0.85;
const float NETHER_AMBIENT_EMBER = 0.05;
const float NETHER_MIN_LIGHT = 0.008;
const vec3 NETHER_BLOCK_DEEP = vec3(1.0, 0.34, 0.1);
const vec3 NETHER_BLOCK_HOT = vec3(1.0, 0.66, 0.32);
const vec3 NETHER_BLOCK_SOUL = vec3(0.3, 0.75, 1.0);
const float NETHER_BLOCK_SOUL_SHARE = 0.75;
const float NETHER_BLOCK_TAIL = 0.7;
const float NETHER_BLOCK_TAIL_FALLOFF = 2.2;
const float NETHER_BLOCK_CORE = 0.7;
const float NETHER_BLOCK_CORE_FALLOFF = 6.0;
const float NETHER_BLOCK_AO = 0.6;
const float NETHER_EMISSION = 0.42;
const float NETHER_EMISSION_HOT = 0.55;
const float NETHER_EMISSION_HUE = 0.8;
const float NETHER_EMISSION_COOL_HUE = 1.25;
const float NETHER_PORTAL_EMISSION = 0.8;
const float NETHER_HAZE_DENSITY = 0.4;
const float NETHER_HAZE_GAIN = 1.0;
const float NETHER_HAZE_GAIN_COOL = 0.45;
const float NETHER_HAZE_SATURATION = 1.0;
const float NETHER_HAZE_CLEAR = 0.6;
const float NETHER_HAZE_LOW = 1.15;
const float NETHER_HAZE_HIGH = 0.75;
const float NETHER_HAZE_HEIGHT = 16.0;
const float NETHER_HAZE_EDGE = 0.72;
const float NETHER_HAZE_TOP = 0.5;
const float NETHER_HAZE_BOTTOM = 1.2;
const float NETHER_DEFAULT_FOG_DENSITY = 0.0008;
const vec3 NETHER_EMBER = vec3(1.0, 0.09, 0.004);
const float NETHER_EMBER_GAIN = 0.08;
const float NETHER_EMBER_COOL = 0.15;
const float NETHER_EMBER_BAND = 5.0;

vec3 netherFog() {
    return toLinear(ml_FogColor.rgb);
}

float netherWarmth() {
    vec3 f = ml_FogColor.rgb;
    return clamp((f.r - max(f.g, f.b)) / max(f.r, 1.0e-3) * 1.25, 0.0, 1.0);
}

float netherSoul() {
    vec3 f = ml_FogColor.rgb;
    return clamp((min(f.g, f.b) - f.r) / max(max(f.g, f.b), 1.0e-3) * 2.0, 0.0, 1.0);
}

vec3 netherAmbientColor() {
    vec3 f = max(ml_FogColor.rgb, vec3(1.0e-3));
    vec3 hue = toLinear(mix(vec3(1.0), f / max(max(f.r, f.g), f.b), NETHER_HUE_KEEP));
    return hue / sqrt(max(ml_luma(hue), 0.05)) * mix(0.95, 1.2, smoothstep(0.05, 0.4, ml_luma(f)));
}

vec3 netherEmberColor() {
    vec3 f = max(ml_FogColor.rgb, vec3(1.0e-3));
    vec3 air = toLinear(f / max(max(f.r, f.g), f.b));
    return mix(air, NETHER_EMBER, netherWarmth());
}

vec3 netherAmbient(vec3 normal) {
    float below = clamp(0.5 - 0.5 * normal.y, 0.0, 1.0);
    float air = mix(NETHER_AMBIENT_UP, NETHER_AMBIENT_DOWN, below);
    return netherAmbientColor() * NETHER_AMBIENT * air + netherEmberColor() * NETHER_AMBIENT_EMBER * below * below;
}

vec3 netherBlockColor(float blockLight) {
    vec3 color = mix(NETHER_BLOCK_DEEP, NETHER_BLOCK_HOT, blockLight * blockLight);
    return mix(color, NETHER_BLOCK_SOUL, netherSoul() * NETHER_BLOCK_SOUL_SHARE);
}

vec3 netherBlockLight(float blockLight) {
    float b = clamp(blockLight, 0.0, 1.0);
    float level = NETHER_BLOCK_TAIL * pow(b, NETHER_BLOCK_TAIL_FALLOFF) + NETHER_BLOCK_CORE * pow(b, NETHER_BLOCK_CORE_FALLOFF);
    return netherBlockColor(b) * level * opt_block_light;
}

float netherHot(vec3 albedo, float blockLight) {
    float peak = max(albedo.r, max(albedo.g, albedo.b));
    float warm = clamp((albedo.r - albedo.b) / max(albedo.r, 1.0e-3), 0.0, 1.0);
    return smoothstep(0.82, 0.93, blockLight) * smoothstep(0.3, 0.7, peak) * warm * clamp(opt_block_light, 0.0, 1.0);
}

float netherPortalGlow(vec3 albedo, float blockLight) {
    float peak = max(albedo.r, max(albedo.g, albedo.b));
    float violet = clamp((min(albedo.r, albedo.b) - albedo.g * 1.4) / max(peak, 1.0e-3) * 3.0, 0.0, 1.0);
    violet *= smoothstep(0.7, 1.0, albedo.b / max(albedo.r, 1.0e-3));
    return smoothstep(0.62, 0.72, blockLight) * violet * NETHER_PORTAL_EMISSION * opt_block_light;
}

vec3 netherEmission(vec3 albedo) {
    float peak = max(albedo.r, max(albedo.g, albedo.b));
    float warm = clamp((albedo.r - albedo.b) / max(peak, 1.0e-3), 0.0, 1.0);
    vec3 hue = pow(albedo / max(peak, 1.0e-3), vec3(mix(NETHER_EMISSION_COOL_HUE, NETHER_EMISSION_HUE, warm)));
    float heat = peak * peak * peak;
    return hue * peak * (NETHER_EMISSION + NETHER_EMISSION_HOT * heat * heat);
}

vec3 shadeNether(vec3 albedo, vec3 normal, vec2 light, float ao) {
    vec3 lit = netherAmbient(normal) * ao + netherBlockLight(light.x) * mix(1.0, ao, NETHER_BLOCK_AO);
    vec3 color = albedo * (lit + NETHER_MIN_LIGHT + netherPortalGlow(albedo, light.x));
    return mix(color, netherEmission(albedo), netherHot(albedo, light.x));
}

float netherHazeScale() {
    if (opt_fog < 0.5) return 0.35;
    return sqrt(clamp(opt_fog_density / NETHER_DEFAULT_FOG_DENSITY, 0.25, 4.0));
}

float netherHazeAmount(vec3 viewPos) {
    float range = max(ml_FogControl.z, 16.0);
    float start = clamp(ml_FogControl.x * range, 0.0, 32.0);
    float end = clamp(ml_FogControl.y * range, start + 16.0, 256.0);
    float height = (ml_InvView * vec4(viewPos, 0.0)).y;
    float tilt = mix(NETHER_HAZE_LOW, NETHER_HAZE_HIGH,
                     smoothstep(-NETHER_HAZE_HEIGHT, NETHER_HAZE_HEIGHT, 0.5 * height));
    float density = NETHER_HAZE_DENSITY / (end - start) * netherHazeScale() * tilt;
    float distance = max(length(viewPos) - start * NETHER_HAZE_CLEAR, 0.0);
    return max(1.0 - exp(-density * distance), smoothstep(NETHER_HAZE_EDGE, 1.0, length(viewPos) / range));
}

vec3 netherHaze(vec3 dir) {
    vec3 fog = netherFog();
    float warmth = netherWarmth();
    fog = mix(vec3(ml_luma(fog)), fog, NETHER_HAZE_SATURATION) * mix(NETHER_HAZE_GAIN_COOL, NETHER_HAZE_GAIN, warmth);
    fog *= mix(1.0, NETHER_HAZE_TOP, smoothstep(0.03, 0.8, dir.y)) * mix(1.0, NETHER_HAZE_BOTTOM, smoothstep(0.1, -0.5, dir.y));
    float band = exp(-abs(dir.y + 0.08) * NETHER_EMBER_BAND);
    return fog + netherEmberColor() * NETHER_EMBER_GAIN * mix(NETHER_EMBER_COOL, 1.0, warmth) * band;
}

#endif
