#ifndef MAGICRT_SKY
#define MAGICRT_SKY

#include "lib/noise.glsl"
#include "lib/time.glsl"
#include "lib/nether.glsl"
#include "lib/end.glsl"

const float SUN_RADIUS = 0.025;
const float SUN_DISK_GAIN = 9.0;
const float SUN_LIMB = 0.6;
const float SUN_GLOW = 0.35;
const float SUN_GLOW_FALLOFF = 1.5;
const float MOON_RADIUS = 0.022;
const vec3 MOON_ALBEDO = vec3(0.86, 0.88, 0.94);
const float MOON_GAIN = 1.3;
const float MOON_HALO = 0.08;
const vec3 MOON_AXIS = vec3(0.0, 0.0, 1.0);

bool proceduralSky() {
    if (ml_inEnd()) return opt_sky > 0.5;
    return opt_sky > 0.5 || ml_TimeCustom > 0.5 || ml_Weather >= ML_WEATHER_CLOUDY;
}

vec3 viewRayWorld(vec2 uv) {
    return normalize(mat3(ml_InvView) * ml_viewPos(uv, 0.0));
}

vec3 stars(vec3 dir) {
    float a = ml_TimeOfDay * 0.2617994;
    float c = cos(a);
    float s = sin(a);
    vec3 d = vec3(c * dir.x - s * dir.y, s * dir.x + c * dir.y, dir.z) * 180.0;
    vec3 cell = floor(d);
    float h = hash3(cell);
    if (h < 0.9975) return vec3(0.0);
    float r = length(fract(d) - 0.5);
    float twinkle = 0.7 + 0.3 * sin(ml_Time * 3.0 + h * 1000.0);
    return vec3(0.85, 0.9, 1.0) * smoothstep(0.2, 0.0, r) * twinkle * 0.6;
}

vec3 skyBase(vec3 dir) {
    vec3 up = normalize(vec3(dir.x, max(dir.y, 0.0) + 1.0e-3, dir.z));
    vec3 c = atmoExpose(atmoSky(up, ml_SunDir));
    float overhead = smoothstep(0.05, 0.6, dir.y);
    c = max(mix(vec3(ml_luma(c)), c, 1.0 + 1.1 * overhead) * (1.0 - 0.3 * overhead), 0.0);
    if (dir.y < 0.0) c *= mix(1.0, 0.35, smoothstep(0.0, 0.3, -dir.y));
    return weatherGrade(c);
}

float discRadius(vec3 dir, vec3 center, float radius) {
    return acos(clamp(dot(dir, center), -1.0, 1.0)) / radius;
}

vec3 sunDisk(vec3 dir) {
    float r = discRadius(dir, ml_SunDir, SUN_RADIUS * opt_sun_size);
    float limb = mix(1.0 - SUN_LIMB, 1.0, sqrt(max(1.0 - r * r, 0.0)));
    float disk = (1.0 - smoothstep(0.92, 1.0, r)) * limb * SUN_DISK_GAIN;
    float glow = exp(-max(r - 1.0, 0.0) * SUN_GLOW_FALLOFF) * SUN_GLOW * step(1.0, r);
    return sunLightRaw() * (disk + glow);
}

vec3 moonDisk(vec3 dir) {
    vec3 center = moonDir();
    float radius = MOON_RADIUS * opt_moon_size;
    float r = discRadius(dir, center, radius);
    if (r > 8.0) return vec3(0.0);
    vec3 tangent = normalize(cross(center, MOON_AXIS));
    vec3 bitangent = cross(center, tangent);
    vec2 local = vec2(dot(dir, tangent), dot(dir, bitangent)) / radius;
    float surface = mix(0.7, 1.08, fbm(vec3(local * 2.6, 7.0), 3));
    float limb = mix(0.55, 1.0, sqrt(max(1.0 - r * r, 0.0)));
    float disk = (1.0 - smoothstep(0.94, 1.0, r)) * surface * limb * MOON_GAIN;
    float halo = exp(-max(r - 1.0, 0.0) * SUN_GLOW_FALLOFF) * MOON_HALO * step(1.0, r);
    return MOON_ALBEDO * (disk + halo);
}

const float STAR_TRAIL_RATE = 0.25;
const float STAR_TRAIL_CHANCE = 0.6;
const float STAR_TRAIL_LIFE = 0.3;
const float STAR_TRAIL_WIDTH = 0.0025;

vec3 shootingStar(vec3 dir) {
    if (opt_shooting_stars < 0.5 || dir.y <= 0.0) return vec3(0.0);
    float slot = floor(ml_Time * STAR_TRAIL_RATE);
    if (hash11(slot * 7.13) < STAR_TRAIL_CHANCE) return vec3(0.0);
    float age = fract(ml_Time * STAR_TRAIL_RATE) / STAR_TRAIL_LIFE;
    if (age >= 1.0) return vec3(0.0);
    float azimuth = hash11(slot * 3.1) * 6.2831853;
    float elevation = 0.45 + hash11(slot * 5.7) * 0.6;
    vec3 start = vec3(cos(azimuth) * cos(elevation), sin(elevation), sin(azimuth) * cos(elevation));
    vec3 travel = normalize(cross(start, vec3(0.0, 1.0, 0.0)) + vec3(0.0, -0.4, 0.0));
    vec3 head = normalize(start + travel * age * 0.25);
    vec3 tail = normalize(start + travel * max(age - 0.35, 0.0) * 0.25);
    vec3 span = head - tail;
    float along = clamp(dot(dir - tail, span) / max(dot(span, span), 1.0e-6), 0.0, 1.0);
    float glow = smoothstep(STAR_TRAIL_WIDTH, 0.0, length(dir - (tail + span * along))) * along;
    return vec3(0.9, 0.95, 1.0) * glow * (1.0 - age) * 1.5;
}

vec3 skyDisks(vec3 dir) {
    if (ml_inEnd()) return endSkyDetail(dir);
    Weather w = currentWeather();
    float clearSky = 1.0 - w.overcast;
    vec3 c = sunDisk(dir) * clearSky * clearSky;
    float moonUp = smoothstep(-0.02, 0.06, moonDir().y) * (1.0 - w.overcast * 0.9);
    c += moonDisk(dir) * moonUp;
    if (dir.y > 0.0) c += (stars(dir) * opt_stars + shootingStar(dir)) * nightWeight() * clearSky;
    return c + vec3(0.5, 0.55, 0.7) * lightningFlash() * w.overcast;
}

vec3 skyColor(vec3 dir, bool withDisks) {
    vec3 c = ml_inEnd() ? endSky(dir) : skyBase(dir);
    if (withDisks) c += skyDisks(dir);
    return c;
}

vec3 reflectionSky(vec3 dir) {
    vec3 d = normalize(vec3(dir.x, max(dir.y, 0.02), dir.z));
    if (ml_inNether()) return netherHaze(d);
    if (ml_inEnd() && proceduralSky()) return endReflectionSky(d);
    if (proceduralSky()) return skyColor(d, false);
    return toLinear(ml_FogColor.rgb);
}

vec3 hazeColor() {
    return proceduralSky() ? skyTone().horizon : toLinear(ml_FogColor.rgb);
}

#endif
