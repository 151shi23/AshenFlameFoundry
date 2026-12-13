#ifndef MAGICRT_END
#define MAGICRT_END

#include "lib/noise.glsl"
#include "lib/block_glow.glsl"

const vec3 END_ZENITH = vec3(0.0009, 0.00045, 0.002);
const vec3 END_HORIZON = vec3(0.0045, 0.002, 0.009);
const vec3 END_VOID = vec3(0.0007, 0.00025, 0.0016);
const float END_VOID_DEPTH = 0.7;
const vec3 END_NEBULA_VIOLET = vec3(0.62, 0.18, 1.0);
const vec3 END_NEBULA_TEAL = vec3(0.08, 0.55, 0.75);
const float END_NEBULA_GAIN = 0.018;
const float END_NEBULA_SCALE = 1.7;
const float END_NEBULA_DRIFT = 0.004;
const vec3 END_BAND_POLE = vec3(0.34, 0.56, -0.76);
const float END_BAND_WIDTH = 0.42;
const float END_STAR_CELLS = 230.0;
const float END_STAR_EMPTY = 0.9955;
const float END_STAR_GAIN = 0.55;

const vec3 END_LIGHT_HUE = vec3(0.95, 0.88, 1.0);
const float END_ORB_RADIUS = 0.05;
const float END_DISC_SHADE = 0.3;
const float END_RIM_GAIN = 3.0;
const float END_RIM_WIDTH = 0.06;
const float END_CORONA_GAIN = 0.08;
const float END_CORONA_FALLOFF = 1.1;
const float END_CORONA_RAYS = 9.0;
const float END_GLOW_REACH = 0.18;
const float END_GLOW_SHARE = 0.08;

const vec3 END_AMBIENT_SKY = vec3(0.55, 0.32, 1.0);
const vec3 END_AMBIENT_VOID = vec3(0.7, 0.3, 1.0);
const float END_AMBIENT = 0.12;
const float END_AMBIENT_UP = 0.3;
const float END_AMBIENT_DOWN = 0.35;
const float END_DIRECT = 0.5;
const float END_MIN_LIGHT = 0.012;
const vec3 END_BLOCK_COLOR = vec3(1.0, 0.76, 0.56);
const float END_BLOCK_FALLOFF = 2.4;
const float END_BLOCK_AO = 0.6;
const float END_EMISSION = 0.85;
const float END_VOLUMETRIC_GAIN = 0.008;
const float END_VOLUMETRIC_ANISOTROPY = 0.3;
const float END_SHAFT_GAIN = 0.08;
const vec3 END_GAME_LIGHT = vec3(0.34, 0.44, 0.27);
const float END_RELIT_FACING = 0.85;

const vec3 END_HAZE = vec3(0.0035, 0.0016, 0.0075);
const vec3 END_VOID_MIST = vec3(0.006, 0.0022, 0.012);
const float END_HAZE_LIGHT = 0.012;
const float END_HAZE_LIGHT_POWER = 8.0;
const float END_HAZE_DENSITY = 0.0035;
const float END_HAZE_CLEAR = 10.0;
const float END_HAZE_LOW = 2.2;
const float END_HAZE_HIGH = 0.55;
const float END_HAZE_HEIGHT = 20.0;
const float END_HAZE_MAX = 0.95;
const float END_DEFAULT_FOG_DENSITY = 0.0008;
const float END_GLOW_GAIN = 0.02;
const float END_GLOW_RADIUS = 0.03;
const int END_GLOW_TAPS = 4;

vec3 endSkyBase(vec3 dir) {
    vec3 c = mix(END_HORIZON, END_ZENITH, smoothstep(0.0, 0.55, dir.y));
    return mix(c, END_VOID, smoothstep(0.0, END_VOID_DEPTH, -dir.y));
}

vec3 endNebula(vec3 dir) {
    float across = dot(dir, normalize(END_BAND_POLE)) / END_BAND_WIDTH;
    float band = exp(-across * across);
    vec3 p = dir * END_NEBULA_SCALE + vec3(0.0, ml_Time * END_NEBULA_DRIFT, 0.0);
    vec2 warp = vec2(fbm(p + vec3(3.1, 0.0, 7.4), 3), fbm(p + vec3(8.3, 2.8, 1.2), 3)) - 0.5;
    float cloud = smoothstep(0.38, 0.76, fbm(p * 1.9 + vec3(warp, 0.0) * 2.2, 4));
    float teal = smoothstep(0.35, 0.7, fbm(p * 0.8 + vec3(11.0), 2));
    vec3 color = mix(END_NEBULA_VIOLET, END_NEBULA_TEAL, teal * 0.6);
    return color * cloud * cloud * (0.15 + 0.85 * band) * END_NEBULA_GAIN * smoothstep(-0.25, 0.1, dir.y);
}

float endOrbDistance(vec3 dir) {
    return acos(clamp(dot(dir, ml_SunDir), -1.0, 1.0)) / END_ORB_RADIUS;
}

vec3 endCorona(vec3 dir, float r) {
    vec3 tangent = normalize(cross(ml_SunDir, vec3(0.0, 1.0, 0.0)));
    vec3 bitangent = cross(ml_SunDir, tangent);
    float angle = atan(dot(dir, bitangent), dot(dir, tangent));
    float rays = 0.65 + 0.35 * sin(angle * END_CORONA_RAYS + ml_Time * 0.05) * sin(angle * 5.0 - ml_Time * 0.03);
    float near = exp(-(r - 1.0) * END_CORONA_FALLOFF) * rays;
    float wide = exp(-(r - 1.0) * END_GLOW_REACH) * END_GLOW_SHARE;
    return END_LIGHT_HUE * (near + wide) * END_CORONA_GAIN;
}

vec3 endSky(vec3 dir) {
    vec3 c = endSkyBase(dir);
    float r = endOrbDistance(dir);
    if (r < 1.0) return c * END_DISC_SHADE;
    return c + endNebula(dir) + endCorona(dir, r);
}

vec3 endReflectionSky(vec3 dir) {
    return endSkyBase(dir) + endCorona(dir, max(endOrbDistance(dir), 1.0));
}

vec3 endStars(vec3 dir) {
    vec3 d = dir * END_STAR_CELLS;
    float h = hash3(floor(d));
    if (h < END_STAR_EMPTY) return vec3(0.0);
    float r = length(fract(d) - 0.5);
    float twinkle = 0.75 + 0.25 * sin(ml_Time * 1.7 + h * 2000.0);
    vec3 tint = mix(vec3(0.85, 0.8, 1.0), vec3(0.6, 0.85, 1.0), fract(h * 431.0));
    float bright = fract(h * 97.0) > 0.85 ? 2.2 : 1.0;
    return tint * smoothstep(0.22, 0.0, r) * twinkle * bright * END_STAR_GAIN * smoothstep(-0.1, 0.05, dir.y);
}

vec3 endSkyDetail(vec3 dir) {
    float r = endOrbDistance(dir);
    vec3 c = r > 1.0 ? endStars(dir) : vec3(0.0);
    return c + END_LIGHT_HUE * exp(-abs(r - 1.0) / END_RIM_WIDTH) * END_RIM_GAIN;
}

vec3 endAmbient(vec3 normal) {
    float up = clamp(normal.y, 0.0, 1.0);
    float down = clamp(-normal.y, 0.0, 1.0);
    vec3 sky = END_AMBIENT_SKY * (1.0 + END_AMBIENT_UP * up - END_AMBIENT_DOWN * down);
    return (sky + END_AMBIENT_VOID * END_AMBIENT_DOWN * down) * END_AMBIENT;
}

vec3 endBlockLight(float blockLight) {
    return END_BLOCK_COLOR * pow(clamp(blockLight, 0.0, 1.0), END_BLOCK_FALLOFF) * opt_block_light;
}

float endGlow(vec3 albedo, float blockLight) {
    float peak = max(albedo.r, max(albedo.g, albedo.b));
    return smoothstep(0.86, 0.96, blockLight) * smoothstep(0.55, 0.85, peak) * clamp(opt_block_light, 0.0, 1.0);
}

vec3 endHaze(vec3 dir) {
    vec3 c = mix(END_HAZE, END_VOID_MIST, smoothstep(0.05, -0.6, dir.y));
    return c + END_LIGHT_HUE * END_HAZE_LIGHT * pow(max(dot(dir, ml_SunDir), 0.0), END_HAZE_LIGHT_POWER);
}

float endHazeScale() {
    if (opt_fog < 0.5) return 0.35;
    return sqrt(clamp(opt_fog_density / END_DEFAULT_FOG_DENSITY, 0.25, 4.0));
}

float endHazeAmount(vec3 viewPos) {
    float height = (ml_InvView * vec4(viewPos, 0.0)).y;
    float tilt = mix(END_HAZE_LOW, END_HAZE_HIGH, smoothstep(-END_HAZE_HEIGHT, END_HAZE_HEIGHT, 0.5 * height));
    float distance = max(length(viewPos) - END_HAZE_CLEAR, 0.0);
    return min(1.0 - exp(-END_HAZE_DENSITY * endHazeScale() * tilt * distance), END_HAZE_MAX);
}

vec3 endHazeGlow(vec2 uv) {
    return END_BLOCK_COLOR * blockGlowAround(uv, END_GLOW_RADIUS, END_GLOW_TAPS) * END_GLOW_GAIN * opt_block_light;
}

#endif
