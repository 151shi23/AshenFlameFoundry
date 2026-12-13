#ifndef MAGICRT_WATER_MEDIUM
#define MAGICRT_WATER_MEDIUM

#include "lib/terrain_light.glsl"
#include "lib/noise.glsl"
#include "lib/water_common.glsl"

const float WATER_IOR = 1.333;
const float UW_F0 = 0.02;
const float UW_UNKNOWN_DEPTH = 4.0;
const float UW_DEFAULT_FOG_END = 48.0;
const float UW_MIN_VISIBILITY = 16.0;
const float UW_MAX_VISIBILITY = 96.0;
const float UW_INSCATTER_GAIN = 0.4;
const float UW_INSCATTER_SUN = 0.5;
const float UW_SKY_LOSS = 1.0;
const float UW_CAUSTIC_FADE = 18.0;
const float UW_CAUSTIC_CELL = 1.15;
const float UW_CAUSTIC_FINE = 0.55;
const float UW_CAUSTIC_WARP = 0.42;
const float UW_CAUSTIC_LINE = 0.05;
const float UW_CAUSTIC_SPREAD = 0.09;
const float UW_CAUSTIC_FLOOR = 0.4;
const float UW_CAUSTIC_PEAK = 3.8;
const float UW_CAUSTIC_MEAN = 0.18;
const float UW_CAUSTIC_DISPERSION = 0.022;

bool cameraSubmerged() {
    return opt_water > 0.5 && ml_Water.x > 0.5;
}

bool waterSurfaceKnown() {
    return ml_Water.z > 0.0;
}

float waterSurfaceY() {
    return waterSurfaceKnown() ? max(ml_Water.y, 0.0) : UW_UNKNOWN_DEPTH;
}

struct WaterMedium {
    vec3 hue;
    vec3 absorb;
    vec3 scatter;
    vec3 extinct;
};

float underwaterVisibility() {
    float gameEnd = ml_WaterColor.w > 0.0 ? ml_WaterColor.w : UW_DEFAULT_FOG_END;
    return clamp(mix(gameEnd, 64.0, 0.35) * mix(0.8, 1.5, opt_water_clarity), UW_MIN_VISIBILITY, UW_MAX_VISIBILITY);
}

WaterMedium waterMedium(vec3 hue) {
    float sigma = 3.0 / underwaterVisibility();
    vec3 shape = -log(clamp(hue, 0.03, 1.0)) + 0.15;
    WaterMedium m;
    m.hue = hue;
    m.absorb = shape * (0.65 * sigma / ml_luma(shape));
    m.scatter = vec3(0.8, 1.0, 1.25) * (0.35 * sigma / 0.975);
    m.extinct = m.absorb + m.scatter;
    return m;
}

WaterMedium cameraWater() {
    return waterMedium(toLinear(ml_WaterColor.rgb));
}

vec3 waterTransmit(WaterMedium m, float distance) {
    return exp(-m.extinct * max(distance, 0.0));
}

vec3 sunInWater() {
    vec3 l = keyLightDir();
    l = normalize(vec3(l.x, max(l.y, 0.05), l.z));
    return -refract(-l, vec3(0.0, 1.0, 0.0), 1.0 / WATER_IOR);
}

float sunIntoWater() {
    return 1.0 - schlick(UW_F0, max(keyLightDir().y, 0.05));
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
            vec2 wander = 0.38 * vec2(sin(time * (0.7 + 0.6 * h.z) + 6.2831853 * h.x),
                                      cos(time * (0.6 + 0.7 * h.w) + 6.2831853 * h.y));
            float d = length(o + 0.5 + wander - f);
            second = d < nearest ? nearest : min(second, d);
            nearest = min(nearest, d);
        }
    }
    return second - nearest;
}

float causticWeb(vec2 p, float depth, float footprint) {
    float t = ml_Time;
    vec2 q = p / UW_CAUSTIC_CELL;
    vec2 bend = vec2(valueNoise(vec3(q * 0.55, t * 0.18)), valueNoise(vec3(q * 0.55 + 31.7, t * 0.18))) - 0.5;
    q += UW_CAUSTIC_WARP * 2.0 * bend;
    float width = UW_CAUSTIC_LINE * (1.0 + depth * UW_CAUSTIC_SPREAD);
    float coarse = exp(-causticEdge(q + t * vec2(0.05, 0.03), t * 0.9) / width);
    float fine = exp(-causticEdge(q / UW_CAUSTIC_FINE + vec2(17.3, -4.1) - t * vec2(0.04, 0.07), t * 1.3)
                     / (width * 0.7));
    float web = clamp(coarse + 0.5 * fine + 1.5 * coarse * fine, 0.0, 1.0);
    float clarity = clamp(1.6 * width * UW_CAUSTIC_CELL * UW_CAUSTIC_FINE / max(footprint, 1.0e-4), 0.0, 1.0);
    return mix(UW_CAUSTIC_MEAN, web, clarity);
}

float causticLight(float web) {
    return mix(UW_CAUSTIC_FLOOR, UW_CAUSTIC_PEAK, web);
}

vec3 causticEdge3(vec2 p, vec2 d, float time) {
    vec2 cell = floor(p);
    vec2 f = p - cell;
    vec3 nearest = vec3(8.0);
    vec3 second = vec3(8.0);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 o = vec2(float(x), float(y));
            vec4 h = hash42(cell + o);
            vec2 wander = 0.38 * vec2(sin(time * (0.7 + 0.6 * h.z) + 6.2831853 * h.x),
                                      cos(time * (0.6 + 0.7 * h.w) + 6.2831853 * h.y));
            vec2 c = o + 0.5 + wander - f;
            vec3 dist = vec3(length(c - d), length(c), length(c + d));
            second = mix(min(second, dist), nearest, lessThan(dist, nearest));
            nearest = min(nearest, dist);
        }
    }
    return second - nearest;
}

vec3 causticWeb3(vec2 p, vec2 spread, float depth, float footprint) {
    float t = ml_Time;
    vec2 q = p / UW_CAUSTIC_CELL;
    vec2 bend = vec2(valueNoise(vec3(q * 0.55, t * 0.18)), valueNoise(vec3(q * 0.55 + 31.7, t * 0.18))) - 0.5;
    q += UW_CAUSTIC_WARP * 2.0 * bend;
    float width = UW_CAUSTIC_LINE * (1.0 + depth * UW_CAUSTIC_SPREAD);
    vec2 d = spread / UW_CAUSTIC_CELL;
    vec3 coarse = exp(-causticEdge3(q + t * vec2(0.05, 0.03), d, t * 0.9) / width);
    vec3 fine = exp(-causticEdge3(q / UW_CAUSTIC_FINE + vec2(17.3, -4.1) - t * vec2(0.04, 0.07), d / UW_CAUSTIC_FINE,
                                  t * 1.3) / (width * 0.7));
    vec3 web = clamp(coarse + 0.5 * fine + 1.5 * coarse * fine, 0.0, 1.0);
    float clarity = clamp(1.6 * width * UW_CAUSTIC_CELL * UW_CAUSTIC_FINE / max(footprint, 1.0e-4), 0.0, 1.0);
    return mix(vec3(UW_CAUSTIC_MEAN), web, clarity);
}

float causticFootprint(vec3 worldPos) {
    float distance = max(length(worldPos), 1.0e-3);
    float pixel = 2.0 / (ml_Proj[1][1] * ml_Resolution.y);
    return distance * pixel / max(abs(worldPos.y) / distance, 0.15);
}

float causticStrength(float depth) {
    return smoothstep(0.0, 1.2, depth) * exp(-depth / UW_CAUSTIC_FADE) * clamp(opt_wave_strength, 0.0, 1.0);
}

vec2 causticOrigin(vec3 worldPos, float depth) {
    vec3 u = sunInWater();
    return ml_anchoredPos(worldPos + u * (depth / u.y)).xz;
}

vec3 caustic(vec3 worldPos, float depth) {
    float strength = depth > 0.0 ? causticStrength(depth) : 0.0;
    if (strength <= 0.0) return vec3(1.0);
    vec2 p = causticOrigin(worldPos, depth);
    float footprint = causticFootprint(worldPos);
    vec2 spread = normalize(sunInWater().xz + vec2(1.0e-3, 0.0)) * UW_CAUSTIC_DISPERSION * (1.0 + 0.2 * depth);
    vec3 light = mix(vec3(UW_CAUSTIC_FLOOR), vec3(UW_CAUSTIC_PEAK), causticWeb3(p, spread, depth, footprint));
    return mix(vec3(1.0), light, strength);
}

float causticMono(vec3 worldPos, float depth) {
    float strength = depth > 0.0 ? causticStrength(depth) : 0.0;
    if (strength <= 0.0) return 1.0;
    float web = causticWeb(causticOrigin(worldPos, depth), depth, causticFootprint(worldPos));
    return mix(1.0, causticLight(web), strength);
}

const float COARSE_TO_WEB = 1.44;

float causticShaft(vec3 worldPos, float depth) {
    float strength = depth > 0.0 ? causticStrength(depth) : 0.0;
    if (strength <= 0.02) return 1.0;
    float t = ml_Time;
    vec2 q = causticOrigin(worldPos, depth) / UW_CAUSTIC_CELL;
    float width = UW_CAUSTIC_LINE * (1.0 + depth * UW_CAUSTIC_SPREAD);
    float web = min(COARSE_TO_WEB * exp(-causticEdge(q + t * vec2(0.05, 0.03), t * 0.9) / width), 1.0);
    float clarity = clamp(1.6 * width * UW_CAUSTIC_CELL * UW_CAUSTIC_FINE / max(causticFootprint(worldPos), 1.0e-4),
                          0.0, 1.0);
    return mix(1.0, causticLight(mix(UW_CAUSTIC_MEAN, web, clarity)), strength);
}

vec3 underwaterInscatter(WaterMedium m, vec3 dir) {
    TerrainLight l = terrainLight(vec3(0.0, 1.0, 0.0), vec2(0.0, 1.0), false, 1.0, 1.0);
    vec3 surfaceLight = l.ambient + l.direct * UW_INSCATTER_SUN + MIN_LIGHT;
    vec3 kd = m.absorb + 0.4 * m.scatter;
    vec3 gradient = clamp(m.extinct / max(m.extinct - kd * dir.y, 0.2 * m.extinct), 0.4, 2.5);
    return m.hue * surfaceLight * waterTransmit(m, 1.2 * waterSurfaceY()) * gradient * UW_INSCATTER_GAIN;
}

vec3 shadeLitUnderwater(TerrainSample t, float ao, float visibility, vec3 worldPos, float depth, bool submerged) {
    vec2 light = t.light;
    if (submerged && light.y > 0.0) light.y = clamp(light.y + depth * UW_SKY_LOSS / 15.0, 0.0, 1.0);
    TerrainLight l = terrainLight(t.normal, light, t.foliage, ao, visibility);
    vec3 down = sunIntoWater() * caustic(worldPos, depth);
    vec3 ambient = l.ambient;
    if (submerged) {
        WaterMedium m = cameraWater();
        down *= waterTransmit(m, depth / sunInWater().y);
        vec3 tint = waterTransmit(m, depth);
        ambient *= mix(vec3(1.0), tint / max(ml_luma(tint), 1.0e-3), 0.5);
    }
    vec3 color = t.albedo * (ambient + l.direct * down * goldenLight(visibility) + l.block + MIN_LIGHT);
    if (t.foliage) color += t.albedo * foliageGlow(t.normal, light, visibility) * down;
    return gradeModelLight(color);
}

#endif
