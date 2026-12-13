// VanillaRT: the game's world lit the way ray tracing lights it, with MagicRT's light. The terrain is shaded again from its colour (the
// game's texture and vertex colour, which keeps its smooth-lighting shade) and its block materials, by MagicRT's model
// (magicrt/lib/terrain_light.glsl): the sky's light and the sun's sharing the daylight, the sun only where terrain does not block it
// (light_acc's a), torches and lanterns lighting only what they can see, and the light the surroundings bounce (global illumination),
// both in light_acc's rgb, the sky's light where the rays find it open (ambient occlusion), glowing texels shining, and, with PBR, a highlight
// from the sun and reflections on what is smooth (ray_reflect). Water takes after Complementary Reimagined's look: clear and deep, its
// texture's streaks and ripples, the seabed seen through it by ray-traced refraction (ray_refract), sun caustics on it, the sky in it at
// every angle. Under water, MagicRT's: water that absorbs and scatters as it does (MagicRT's lib/water_medium.glsl), caustics, light
// shafts the rays find (ray_shafts, steadied over frames by shafts_acc) and a gentle wobble. The game's sky, clouds, fog and mobs stay
// as it drew them; the Image tab's post (tone curve, exposure, bloom) then takes the whole frame, as it does MagicRT's.
uniform sampler2D ray_reflect;
uniform sampler2D ray_refract;

#include "rain_ripples.glsl"

// MagicRT's light (ray_reflect.glsl keeps the same, for what it mirrors).
const vec3 TORCH_COLOR = vec3(1.0, 0.66, 0.36);
const float TORCH_FILL = 0.06;  // of the game's block light, for the light rooms bounce (and lights the rays do not know)
const float MIN_LIGHT = 0.02;
const float NIGHT_SKY_LEVEL = 0.1;
const float SUN_SKY_GATE_LOW = 0.5;
const float SUN_SKY_GATE_HIGH = 0.95;
const float SHADOW_TINT = 0.6;
const float SUN_WARMTH = 0.6;
const vec3 MOON_LIGHT = vec3(0.5, 0.6, 0.85) * 0.07;
const float MOON_DIRECT = 0.6;
const float EMISSION = 2.2;
const float PI = 3.14159265;

const float GLOSSY = 0.55;  // ray_reflect.glsl's: smoother than this, a block's reflection was traced (MagicRT's SMOOTH)
const float DRAWN_AFTER_COPY_BIAS = 1.0e-6;
const float WATER_TINT_SATURATION = 0.08;
const float PATH_SCALE = 16.0;  // ray_refract.glsl's encoding
const float GAME_FOG_MIN_KEEP = 0.3;

// MagicRT's water medium (lib/water_medium.glsl).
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

// The screen position everything is read at: the pixel's own, or, under water, wobbled.
vec2 g_uv = vec2(0.0);

struct Surface {
    vec3 albedo;  // linear
    vec3 normal;
    vec2 light;   // the game's block and sky light levels
    float rough;
    float metal;
    float emission;
};

struct Lighting {
    vec3 ambient;
    vec3 direct;
    vec3 block;
    vec3 highlight;
};

// ---- MagicRT's daylight ----
float dayLevel() {
    return mix(NIGHT_SKY_LEVEL, 1.0, clamp(ml_GameDaylight, 0.0, 1.0));
}

float sunWeight() {
    return smoothstep(-0.02, 0.08, ml_SunDir.y);
}

// How hard it rains, 0 to 1: the World tab's Rain and Storm, or on Game the game's own rain as it comes (ml_Rain.x).
float rainLevel() {
    if (ml_Weather >= 3) return 1.0;
    return ml_Weather == 0 ? clamp(ml_Rain.x, 0.0, 1.0) : 0.0;
}

// How much of the sun the weather lets through (MagicRT's, near enough): Cloudy dims it, rain all but hides it.
float weatherSun() {
    if (ml_Weather == 2) return 0.6;
    if (ml_Weather >= 3) return 0.15;
    return ml_Weather == 0 ? 1.0 - 0.85 * clamp(ml_Rain.x, 0.0, 1.0) : 1.0;
}

float directShare() {
    return opt_shadow_strength * sunWeight() * weatherSun();
}

// The sun's colour by its height: white high up, gold then orange towards the horizon (MagicRT takes it from its atmosphere).
vec3 sunHue() {
    vec3 c = mix(vec3(1.0, 0.5, 0.25), vec3(1.0, 0.96, 0.9), smoothstep(0.0, 0.45, ml_SunDir.y));
    return c / max(c.r, max(c.g, c.b));
}

vec3 goldenLight(float visibility) {
    float golden = smoothstep(-0.02, 0.04, ml_SunDir.y) * (1.0 - smoothstep(0.08, 0.45, ml_SunDir.y));
    return mix(vec3(1.0), sunHue() * 1.15, SUN_WARMTH * golden * visibility);
}

vec3 skyAmbientTint() {
    vec3 sky = toLinear(ml_FogColor.rgb);
    sky /= max(max(sky.r, sky.g), max(sky.b, 1.0e-3));
    return mix(vec3(1.0), sky, SHADOW_TINT);
}

vec3 moonLight() {
    return MOON_LIGHT * smoothstep(-0.02, 0.15, -ml_SunDir.y);
}

float gameFog(float distance) {
    float range = ml_FogControl.y - ml_FogControl.x;
    if (ml_FogControl.z <= 0.0 || range <= 0.0) return 0.0;
    return clamp((distance / ml_FogControl.z - ml_FogControl.x) / range, 0.0, 1.0);
}

// The game's picture with its own fog taken out (MagicRT's clearGameFogBy): under water that is the game's thick blue.
vec3 clearGameFog(vec3 sceneDisplay, float distance) {
    float f = gameFog(distance);
    return clamp((sceneDisplay - ml_FogColor.rgb * f) / max(1.0 - f, GAME_FOG_MIN_KEEP), 0.0, 1.0);
}

// ---- noise (MagicRT's lib/noise.glsl) ----
float hash3(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float valueNoise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash3(i), hash3(i + vec3(1.0, 0.0, 0.0)), f.x), mix(hash3(i + vec3(0.0, 1.0, 0.0)), hash3(i + vec3(1.0, 1.0, 0.0)), f.x),
                   f.y),
               mix(mix(hash3(i + vec3(0.0, 0.0, 1.0)), hash3(i + vec3(1.0, 0.0, 1.0)), f.x), mix(hash3(i + vec3(0.0, 1.0, 1.0)), hash3(i + vec3(1.0)), f.x),
                   f.y),
               f.z);
}

vec4 hash42(vec2 p) {
    vec4 p4 = fract(p.xyxy * vec4(0.1031, 0.1030, 0.0973, 0.1099));
    p4 += dot(p4, p4.wzxy + 33.33);
    return fract((p4.xxyz + p4.yzzw) * p4.zywx);
}

// ---- water as a medium (MagicRT's lib/water_medium.glsl) ----
struct WaterMedium {
    vec3 hue;
    vec3 absorb;
    vec3 scatter;
    vec3 extinct;
};

bool cameraSubmerged() {
    return ml_EyeInWater == 1;
}

float waterSurfaceY() {
    return ml_Water.z > 0.0 ? max(ml_Water.y, 0.0) : UW_UNKNOWN_DEPTH;
}

float underwaterVisibility() {
    float gameEnd = ml_WaterColor.w > 0.0 ? ml_WaterColor.w : UW_DEFAULT_FOG_END;
    return clamp(mix(gameEnd, 64.0, 0.35) * mix(0.8, 1.5, opt_water_clarity), UW_MIN_VISIBILITY, UW_MAX_VISIBILITY);
}

WaterMedium waterMedium(vec3 hue) {
    float sigma = 3.0 / underwaterVisibility();
    vec3 shape = -log(clamp(hue, 0.03, 1.0)) + 0.15;
    WaterMedium m;
    m.hue = hue;
    m.absorb = shape * (0.65 * sigma / dot(shape, LUMA));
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

vec3 keyLightDir() {
    return ml_SunDir.y > -0.04 ? ml_SunDir : -ml_SunDir;
}

vec3 sunInWater() {
    vec3 l = keyLightDir();
    l = normalize(vec3(l.x, max(l.y, 0.05), l.z));
    return -refract(-l, vec3(0.0, 1.0, 0.0), 1.0 / WATER_IOR);
}

float sunIntoWater() {
    float m = 1.0 - clamp(max(keyLightDir().y, 0.05), 0.0, 1.0);
    return 1.0 - (UW_F0 + (1.0 - UW_F0) * m * m * m * m * m);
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
            vec2 wander = 0.38 * vec2(sin(time * (0.7 + 0.6 * h.z) + 6.2831853 * h.x), cos(time * (0.6 + 0.7 * h.w) + 6.2831853 * h.y));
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
    float fine = exp(-causticEdge(q / UW_CAUSTIC_FINE + vec2(17.3, -4.1) - t * vec2(0.04, 0.07), t * 1.3) / (width * 0.7));
    float web = clamp(coarse + 0.5 * fine + 1.5 * coarse * fine, 0.0, 1.0);
    float clarity = clamp(1.6 * width * UW_CAUSTIC_CELL * UW_CAUSTIC_FINE / max(footprint, 1.0e-4), 0.0, 1.0);
    return mix(UW_CAUSTIC_MEAN, web, clarity);
}

float causticFootprint(vec3 worldPos) {
    float distance = max(length(worldPos), 1.0e-3);
    float pixel = 2.0 / (ml_Proj[1][1] * ml_Resolution.y);
    return distance * pixel / max(abs(worldPos.y) / distance, 0.15);
}

// The sun's light on what lies `depth` blocks under the water: its caustic web, fading with depth (1 where none).
float caustic(vec3 worldPos, float depth) {
    float strength = depth > 0.0 ? smoothstep(0.0, 1.2, depth) * exp(-depth / UW_CAUSTIC_FADE) * opt_water_caustics : 0.0;
    if (strength <= 0.0) return 1.0;
    vec3 u = sunInWater();
    vec2 p = (worldPos + u * (depth / u.y) + ml_CameraPos).xz;
    return mix(1.0, mix(UW_CAUSTIC_FLOOR, UW_CAUSTIC_PEAK, causticWeb(p, depth, causticFootprint(worldPos))), strength);
}

// ---- the rain (MagicRT's lib/rain.glsl and lib/wet.glsl, kept in step by hand) ----
const int RAIN_CURTAINS = 5;
const float RAIN_NEAR = 1.6;       // blocks: the nearest curtain of streaks, each next 1.65 times as far
const float RAIN_SPEED = 11.0;     // blocks a second
const float RAIN_PERIOD = 2.6;     // blocks between drops down a column
const float RAIN_LENGTH = 0.55;    // blocks: a falling drop's streak
const float RAIN_WIDTH = 0.0035;   // blocks
const float RAIN_SPACING = 0.22;   // blocks between columns on the nearest curtain
const float RAIN_FILL = 0.55;      // of the columns that hold drops
const float RAIN_SLANT = 0.08;     // blocks sideways a block down: the wind
const float RAIN_SHOWING = 0.35;   // how much of what is behind a streak it hides

vec3 rainHash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

// How much of a falling streak the view ray `dir` meets out to `reach` blocks: curtains of them around the camera, fixed in the world
// as it turns, slanted by the wind (a pixel's share: a far streak dims rather than flickers).
float rainCurtains(vec3 dir, float reach) {
    float level = length(dir.xz);
    if (level < 0.08) return 0.0;
    float turn = atan(dir.z, dir.x) / 6.2831853 + 0.5;
    float pixel = 2.0 / (ml_Proj[1][1] * ml_Resolution.y);
    float sum = 0.0;
    float radius = RAIN_NEAR;
    for (int k = 0; k < RAIN_CURTAINS; k++) {
        float t = radius / level;
        if (t > reach) break;
        float height = dir.y * t + ml_CameraPos.y;
        float columns = max(floor(6.2831853 * radius / (RAIN_SPACING * (1.0 + 0.25 * float(k)))), 8.0);
        float a = turn * columns + height * RAIN_SLANT * columns / (6.2831853 * radius);
        float column = floor(a);
        vec3 h = rainHash(vec3(mod(column, columns), float(k) * 7.31, 3.3));
        if (h.z < RAIN_FILL) {
            float x = (fract(a) - (0.25 + 0.5 * h.x)) * 6.2831853 * radius / columns;
            float y = fract((height + ml_Time * RAIN_SPEED * (0.85 + 0.3 * h.y)) / RAIN_PERIOD + h.y * 7.0) * RAIN_PERIOD;
            if (y < RAIN_LENGTH) {
                float width = max(RAIN_WIDTH, pixel * t * 0.7);
                sum += (RAIN_WIDTH / width) * exp(-x * x / (width * width)) * (1.0 - y / RAIN_LENGTH) * (1.0 - 0.12 * float(k));
            }
        }
        radius *= 1.65;
    }
    return sum;
}

// The rain over the picture along `dir` (`reach` how far what the pixel shows is, `open` how much the sky reaches it): a streak shows
// the sky's light, as a drop does, over what is behind it. Linear.
vec3 withRain(vec3 c, vec3 dir, float reach, float open) {
    float rain = rainLevel() * opt_rain_streaks * open;
    if (rain <= 0.0) return c;
    float streak = clamp(rainCurtains(dir, reach), 0.0, 1.0) * rain;
    vec3 light = toLinear(ml_FogColor.rgb) * 0.9 + vec3(0.015);
    return mix(c, max(light, c * 1.1), streak * RAIN_SHOWING);
}

// ---- the ray outputs ----
// The rays' light (light_acc.glsl: ray_light and ray_gi filtered to the screen and steadied over frames): rgb the torches' and the
// bounced light (what the albedo multiplies), a how much the sun reaches.
vec4 rayLight() {
    return texture(pass_light_acc, g_uv);
}

// The ambient occlusion the rays found (light_acc's second output, a), for the sky's light in the shade: 1 open.
float g_ao = 1.0;

// ray_refract's texel at `uv` (the nearest: the water's edge must not blend in what is off it): the seabed in rgb, the path's code in a.
vec4 refractionAt(vec2 uv) {
    ivec2 size = textureSize(ray_refract, 0);
    return texelFetch(ray_refract, clamp(ivec2(clamp(uv, vec2(0.0), vec2(1.0)) * vec2(size)), ivec2(0), size - 1), 0);
}

// ray_refract's a: (1 + 2 q + sun) / 255, q the path's 126 steps, sun 1 where the sun reaches the water's surface.
float refractedPath(float code) {
    float b = floor(code * 255.0 + 0.5) - 1.0;
    float x = clamp(floor(b * 0.5) / 126.0, 0.0, 0.9999);
    return min(-PATH_SCALE * log(1.0 - x), 256.0);
}

// The sun at the water's surface at `uv` (ray_refract traced it from there): 1 lit, 0 shaded; 1 where it says nothing.
float surfaceSunAt(vec2 uv) {
    vec4 s = refractionAt(uv);
    if (s.a <= 0.0) return 1.0;
    return mod(floor(s.a * 255.0 + 0.5) - 1.0, 2.0);
}

// A few waves over the water, moving (what the still surface's mirror lacks): their slope, for the sun's glints, which break up on them
// into a glitter, a path of it towards a low sun. Gentler far off, where a pixel spans many and their glints merge into the glow.
vec3 glintNormal(vec3 worldPos, float distance) {
    vec2 p = (worldPos + ml_CameraPos).xz;
    float t = ml_Time;
    vec2 s = vec2(0.83, 0.56) * cos(dot(p, vec2(0.83, 0.56)) * 3.1 + t * 1.9) * 0.05;
    s += vec2(-0.47, 0.88) * cos(dot(p, vec2(-0.47, 0.88)) * 4.3 + t * 2.3) * 0.04;
    s += vec2(0.21, -0.98) * cos(dot(p, vec2(0.21, -0.98)) * 6.7 - t * 2.9) * 0.03;
    s += vec2(-0.93, -0.37) * cos(dot(p, vec2(-0.93, -0.37)) * 9.1 + t * 3.4) * 0.025;
    s += (vec2(valueNoise(vec3(p * 2.3, t * 0.6)), valueNoise(vec3(p * 2.3 + 11.7, t * 0.6))) - 0.5) * 0.08;
    s *= opt_water_ripples / (1.0 + distance / 48.0);
    return normalize(vec3(s.x, 1.0, s.y));
}

// ray_reflect, its filtered read divided by its coverage (it is premultiplied): display values; a 0 where nothing was traced.
vec4 reflectionAt(vec2 uv) {
    vec4 r = texture(ray_reflect, clamp(uv, vec2(0.0), vec2(1.0)));
    return r.a > 0.01 ? vec4(r.rgb / r.a, 1.0) : vec4(0.0);
}

vec4 reflection() {
    return reflectionAt(g_uv);
}

// The light shafts the rays found (ray_shafts, steadied over frames by light_acc): the light the water, or above it the air, scatters
// towards the eye, linear.
vec3 shafts() {
    return texture(pass_light_acc_1, g_uv).rgb;
}

// ---- shading ----
float ggx(float nDotH, float a) {
    float a2 = a * a;
    float d = nDotH * nDotH * (a2 - 1.0) + 1.0;
    return a2 / (PI * d * d);
}

float smithVisibility(float nDotV, float nDotL, float a) {
    float k = a * 0.5;
    return 0.25 / max((nDotV * (1.0 - k) + k) * (nDotL * (1.0 - k) + k), 1.0e-4);
}

vec3 schlick(vec3 f0, float cosine) {
    return f0 + (1.0 - f0) * pow(1.0 - clamp(cosine, 0.0, 1.0), 5.0);
}

// MagicRT's terrain light (terrainLight in its lib/terrain_light.glsl), linear: the sky's share of the daylight in the shade, tinted
// by the sky, the sun's share where it reaches (facing as a square root, so sides stay bright), the moon at night, the torches the rays
// found; and the sun's highlight.
Lighting lighting(Surface s, vec3 eye, float sunSeen, vec3 rays) {
    Lighting l;
    float sky = s.light.y * s.light.y * dayLevel();
    float gate = smoothstep(SUN_SKY_GATE_LOW, SUN_SKY_GATE_HIGH, s.light.y);
    float share = directShare();
    l.ambient = skyAmbientTint() * (1.0 - share) * sky;
    float nDotL = max(dot(s.normal, ml_SunDir), 0.0);
    vec3 sunLight = sunHue() * share * sunSeen * gate * sky * goldenLight(sunSeen);
    l.direct = sunLight * sqrt(nDotL);
    float moon = (1.0 - sunWeight()) * MOON_DIRECT;
    if (moon > 0.0) l.direct += moonLight() * moon * sqrt(max(dot(s.normal, -ml_SunDir), 0.0)) * gate * s.light.y * s.light.y;
    float block = s.light.x;
    l.block = rays + TORCH_COLOR * TORCH_FILL * block / (4.0 - 3.0 * block) * opt_torch_light;
    l.highlight = vec3(0.0);
    if (opt_pbr > 0.5 && nDotL > 0.0) {
        float a = max(s.rough * s.rough, 0.02);
        vec3 h = normalize(ml_SunDir + eye);
        float nDotV = max(dot(s.normal, eye), 1.0e-3);
        vec3 f0 = mix(vec3(0.04), s.albedo, s.metal);
        vec3 spec = ggx(max(dot(s.normal, h), 0.0), a) * smithVisibility(nDotV, nDotL, a) * schlick(f0, dot(eye, h));
        l.highlight = min(spec * PI, vec3(24.0)) * sunLight * nDotL;
    }
    return l;
}

vec3 shade(Surface s, vec3 eye, float sunSeen, vec3 rays) {
    Lighting l = lighting(s, eye, sunSeen, rays);
    return s.albedo * (1.0 - s.metal) * (l.ambient + l.direct + l.block + MIN_LIGHT);
}

// MagicRT's reflectance of a GGX surface over its lobe (lib/pbr.glsl's pbrEnvBrdf, the split-sum fit) and how much of it a rough
// dielectric keeps (pbrSpecularShare): a block mirrors as much here as it does in MagicRT.
vec3 envBrdf(vec3 f0, float rough, float nDotV) {
    vec4 r = rough * vec4(-1.0, -0.0275, -0.572, 0.022) + vec4(1.0, 0.0425, 1.04, -0.04);
    float a004 = min(r.x * r.x, pow(2.0, -9.28 * nDotV)) * r.x + r.y;
    return f0 * (-1.04 * a004 + r.z) + vec3(1.04 * a004 + r.w);
}

float specularShare(float rough, float metal) {
    return mix(0.3, 1.0, max(metal, 1.0 - rough));
}

// With PBR, a surface's reflection over it, as MagicRT gives it: what the ray traced off a smooth one (ray_reflect, sharper the smoother
// it is), the sky's light for the rest (MagicRT's environment light, near enough), by its reflectance; that light only as much as the
// rays find the sky open (g_ao: a room's floor mirrors its windows' light, not the whole sky's).
vec3 withReflection(vec3 color, Surface s, vec3 eye) {
    if (opt_pbr < 0.5) return color;
    float nDotV = max(dot(s.normal, eye), 0.04);
    vec3 f0 = mix(vec3(0.04), s.albedo, s.metal);
    vec3 mirrored = skyAmbientTint() * s.light.y * s.light.y * dayLevel() * g_ao;
    if (s.rough < GLOSSY) {
        vec4 r = reflection();
        if (r.a > 0.0) mirrored = mix(mirrored, toLinear(r.rgb), 1.0 - smoothstep(0.1, GLOSSY, s.rough));
    }
    return color + mirrored * envBrdf(f0, s.rough, nDotV) * specularShare(s.rough, s.metal);
}

// A block face's own normal: the G-buffer's (bent by its texture) snapped to its axis, when near one (ray_reflect's axisNormal).
vec3 faceNormal(vec3 n) {
    vec3 a = abs(n);
    if (max(a.x, max(a.y, a.z)) < 0.9) return n;
    if (a.x >= a.y && a.x >= a.z) return vec3(sign(n.x), 0.0, 0.0);
    if (a.y >= a.z) return vec3(0.0, sign(n.y), 0.0);
    return vec3(0.0, 0.0, sign(n.z));
}

// What the rain does to the terrain (MagicRT's lib/wet.glsl): where the sky reaches, it is soaked, darker, the sky glancing off it,
// more on what faces up; in the ground's dips stand puddles (rain_ripples.glsl's, found as ray_reflect finds them), still water rippled
// by the rain, mirroring what ray_reflect traced off them. The world's wetness follows the rain and dries a while after it (ml_Rain.y).
vec3 soaked(vec3 c, Surface s, vec3 eye, vec3 worldPos) {
    float wet = clamp(ml_Rain.y, 0.0, 1.0) * opt_wetness;
    if (wet <= 0.0) return c;
    vec3 axis = faceNormal(s.normal);
    float damp = wet * smoothstep(0.82, 0.96, s.light.y) * mix(0.45, 1.0, smoothstep(-0.2, 0.8, axis.y));
    if (damp <= 0.0) return c;
    vec2 anchored = (worldPos + ml_CameraPos).xz;
    float puddle = puddleAmount(anchored, axis.y, s.light.y, wet) * opt_puddles;
    c *= mix(1.0, 0.68, damp) * mix(1.0, 0.75, puddle);
    vec3 n = s.normal;
    if (puddle > 0.0) {
        vec2 slope = rainRipples(anchored, ml_Time) * rainLevel();
        n = normalize(mix(n, normalize(vec3(slope.x, 1.0, slope.y)), puddle));
    }
    float fresnel = 0.02 + 0.98 * pow(1.0 - clamp(dot(n, eye), 0.0, 1.0), 5.0);
    vec3 mirror = skyAmbientTint() * s.light.y * s.light.y * dayLevel();
    if (puddle > 0.0) {
        vec4 r = reflection();
        if (r.a > 0.0) mirror = mix(mirror, toLinear(r.rgb), puddle);
    }
    return mix(c, mirror, fresnel * mix(0.35 * damp, 1.0, puddle));
}

// The terrain at this pixel, linear.
vec3 terrainColor(Surface s, vec3 eye, float sunSeen, vec3 rays, vec3 worldPos) {
    Lighting l = lighting(s, eye, sunSeen, rays);
    l.ambient *= g_ao;
    vec3 color = s.albedo * (1.0 - s.metal) * (l.ambient + l.direct + l.block + MIN_LIGHT) + l.highlight + s.albedo * s.emission * EMISSION;
    return soaked(withReflection(color, s, eye), s, eye, worldPos);
}

// The terrain `depth` blocks under the water (MagicRT's shadeLitUnderwater): the sun's light comes down through the water, thinned by
// it and gathered into caustics; the sky's, tinted by it. `submerged`: the camera is in that water too, whose own light the game has
// already taken from the sky level, given back here.
vec3 underwaterTerrain(Surface s, vec3 eye, vec3 worldPos, float depth, float sunSeen, vec3 rays, bool submerged) {
    Surface t = s;
    if (submerged && t.light.y > 0.0) t.light.y = clamp(t.light.y + depth * UW_SKY_LOSS / 15.0, 0.0, 1.0);
    Lighting l = lighting(t, eye, sunSeen, rays);
    l.ambient *= g_ao;
    float down = sunIntoWater() * caustic(worldPos, depth);
    vec3 ambient = l.ambient;
    vec3 direct = l.direct * down;
    if (submerged) {
        WaterMedium m = cameraWater();
        direct *= waterTransmit(m, depth / sunInWater().y);
        vec3 tint = waterTransmit(m, depth);
        ambient *= mix(vec3(1.0), tint / max(dot(tint, LUMA), 1.0e-3), 0.5);
    }
    vec3 color = t.albedo * (1.0 - t.metal) * (ambient + direct + l.block + MIN_LIGHT) + l.highlight * down + t.albedo * t.emission * EMISSION;
    return withReflection(color, t, eye);
}

// The light the water scatters towards the eye along `dir` (MagicRT's underwaterInscatter): the surface's daylight, thinned on its way
// down, brighter looking up.
vec3 underwaterInscatter(WaterMedium m, vec3 dir) {
    Surface up;
    up.albedo = vec3(1.0);
    up.normal = vec3(0.0, 1.0, 0.0);
    up.light = vec2(0.0, 1.0);
    up.rough = 1.0;
    up.metal = 0.0;
    up.emission = 0.0;
    Lighting l = lighting(up, vec3(0.0, 1.0, 0.0), 1.0, vec3(0.0));
    vec3 surfaceLight = l.ambient + l.direct * UW_INSCATTER_SUN + MIN_LIGHT;
    vec3 kd = m.absorb + 0.4 * m.scatter;
    vec3 gradient = clamp(m.extinct / max(m.extinct - kd * dir.y, 0.2 * m.extinct), 0.4, 2.5);
    return m.hue * surfaceLight * waterTransmit(m, 1.2 * waterSurfaceY()) * gradient * UW_INSCATTER_GAIN;
}

// MagicRT's wobble of the picture under water.
vec2 underwaterWobble(vec2 uv) {
    float aspect = ml_Resolution.x / ml_Resolution.y;
    float t = ml_Time;
    vec2 w = vec2(sin(23.0 * uv.y + 1.7 * t + sin(13.0 * aspect * uv.x + 0.9 * t)), cos(19.0 * aspect * uv.x - 1.3 * t + sin(11.0 * uv.y + 1.1 * t)));
    return clamp(uv + 0.0018 * opt_water_wobble * w / vec2(aspect, 1.0), 0.0, 1.0);
}

Surface readSurface(vec2 uv) {
    Surface s;
    vec4 color = texture(ml_TerrainColor, uv);
    vec4 tint = texture(ml_TerrainTint, uv);
    vec4 light = texture(ml_TerrainLight, uv);
    s.albedo = toLinear(color.rgb);
    s.normal = normalize(texture(ml_TerrainNormal, uv).xyz * 2.0 - 1.0);
    s.light = clamp(light.xy, 0.0, 1.0);
    bool known = light.a > 0.002;
    s.emission = known ? clamp((light.a * 255.0 - 1.0) / 254.0, 0.0, 1.0) : 0.0;
    s.rough = opt_pbr > 0.5 ? clamp(tint.a, 0.05, 1.0) : 1.0;
    s.metal = opt_pbr > 0.5 && known ? color.a : 0.0;
    return s;
}

bool waterTint(vec3 tint) {
    return max(tint.r, max(tint.g, tint.b)) - min(tint.r, min(tint.g, tint.b)) > WATER_TINT_SATURATION;
}

// Water in the manner of Complementary Reimagined (our own take on its look, none of its code): clear water whose colour deepens to
// its biome's blue-green with depth, the game's water texture over it with its bright streaks standing out, ripples drawn from that
// texture's pixels (no waves in the surface itself) bending what it mirrors, the sky in it at every angle and more towards the
// horizon, and the sun as a sharp highlight in a soft glow. `under`: the seabed as shaded (linear), or the game's picture of it;
// `ripple`: the texture's brightness across the screen (main's, from its derivatives); `light`: the surface's light levels.
vec3 waterColor(vec3 worldPos, vec3 eye, float surfaceDistance, vec3 under, vec3 tint, vec4 texel, vec2 light, float sunSeen, vec3 rays,
                vec2 ripple, float skinRough) {
    const vec3 n = vec3(0.0, 1.0, 0.0);  // a still surface
    float sky = light.y;
    float opaque = texture(ml_OpaqueDepth, g_uv).r;
    float path = opaque >= 1.0 ? 64.0 : max(length(ml_viewPos(g_uv, opaque)) - surfaceDistance, 0.0);
    // The seabed through the surface, as the refraction rays found it (ray_refract, with its caustics), bent further by the ripples;
    // where they found nothing to say, the G-buffer's, straight below.
    if (opt_water_refraction > 0.5) {
        vec2 bend = ripple * (0.02 * opt_water_ripples / (1.0 + surfaceDistance / 24.0));
        float bent = length(bend);
        if (bent > 0.03) bend *= 0.03 / bent;
        vec4 seen = refractionAt(g_uv + bend);
        if (seen.a <= 0.0) seen = refractionAt(g_uv);
        if (seen.a > 0.0) {
            under = toLinear(seen.rgb);
            path = refractedPath(seen.a);
        }
    }
    vec3 water = toLinear(tint);
    vec3 absorb = (vec3(1.0) - water) * 0.22 + 0.02;
    vec3 through = exp(-absorb * path);
    vec3 deep = water * (skyAmbientTint() * sky * sky * dayLevel() * 0.45 + MIN_LIGHT);
    vec3 refracted = under * through + deep * (1.0 - through);
    // The game's water texture (its colour times the biome's, moving as the game moves it), lit as the terrain is: thin where it is
    // dark, its bright streaks fuller and brighter.
    float grey = dot(texel.rgb, LUMA) / max(dot(tint, LUMA), 0.05);
    float streak = smoothstep(0.78, 0.95, grey);
    // A resource pack made for ray-traced water (RTX: Defined PBR) gives it a texture set, its roughness near 0 (`skinRough`, the
    // translucent G-buffer's; vanilla water reads rough) and an opaque, near-flat colour map: there the texture is the water's colour,
    // not a see-through skin over it, laid on only faintly (all of it hid the seabed and the mirror in a milky blue).
    float rtxWater = max(1.0 - smoothstep(0.08, 0.2, skinRough), smoothstep(0.85, 0.98, texel.a));
    float cover = clamp(texel.a * opt_water_texture * mix(0.55, 1.0, streak) * mix(1.0, 0.15, rtxWater), 0.0, 1.0);
    // The sun at the surface itself (ray_refract's; `sunSeen` is the seabed's, under it).
    float surfaceSun = surfaceSunAt(g_uv);
    if (cover > 0.0) {
        Surface w;
        w.albedo = toLinear(texel.rgb);
        w.normal = n;
        w.light = light;
        w.rough = 1.0;
        w.metal = 0.0;
        w.emission = 0.0;
        refracted = mix(refracted, shade(w, eye, surfaceSun, rays) * mix(0.9, 1.5, streak), cover);
    }
    // The rain's rings on it (rain_ripples.glsl's, as ray_reflect bends its rays by them), where the sky reaches the water.
    float rain = rainLevel() * smoothstep(0.82, 0.96, light.y);
    vec2 rings = rain > 0.0 ? rainRipples((worldPos + ml_CameraPos).xz, ml_Time) * rain : vec2(0.0);
    // What it mirrors, bent by the ripples: less far off, where the texture's pixels are smaller than the screen's.
    vec2 bend = ripple * (0.012 * opt_water_ripples / (1.0 + surfaceDistance / 24.0));
    bend += (mat3(ml_View) * vec3(rings.x, 0.0, rings.y)).xy * (0.05 / (1.0 + surfaceDistance / 24.0));
    float bent = length(bend);
    if (bent > 0.02) bend *= 0.02 / bent;
    vec4 r = reflectionAt(g_uv + bend);
    vec3 mirrored = r.a > 0.0 ? toLinear(r.rgb) : toLinear(ml_FogColor.rgb);
    float fresnel = 0.04 + 0.96 * pow(1.0 - clamp(dot(n, eye), 0.0, 1.0), 4.0);
    vec3 color = mix(refracted, mirrored, clamp(fresnel * opt_water_reflections, 0.0, 1.0));
    // The sun: glints off the waves (sharper near, a little wider far off, where a pixel spans more of them) in a soft glow, where it
    // reaches the water's surface, stronger where the eye grazes the water, as all it mirrors is.
    vec3 h = normalize(ml_SunDir + eye);
    vec3 waves = normalize(glintNormal(worldPos, surfaceDistance) + vec3(rings.x, 0.0, rings.y));
    float sharp = ggx(max(dot(waves, h), 0.0), min(0.035 + surfaceDistance * 0.0015, 0.12)) * 0.02;
    float soft = ggx(max(dot(n, h), 0.0), 0.25) * 0.012;
    float grazing = 0.02 + 0.98 * pow(1.0 - clamp(dot(h, eye), 0.0, 1.0), 5.0);
    float glint = (sharp + soft) * mix(1.0, 4.0, grazing) * surfaceSun * smoothstep(SUN_SKY_GATE_LOW, SUN_SKY_GATE_HIGH, sky);
    return color + sunHue() * directShare() * min(glint, 40.0) * opt_water_reflections;
}

// The surface overhead seen from under the water, along `dir`. Out through it, where light can leave (Snell's window): what ray_refract's
// ray bent out through it met in the air, lit, or the sky; the rest mirrored, the water under it as ray_reflect traced it, dimmed by the
// water (its a), with the water's own light for what the water does not let through. `game`: the game's picture of it, where the rays
// have nothing to say. Linear.
vec3 fromBelow(vec3 dir, vec3 game) {
    const vec3 n = vec3(0.0, -1.0, 0.0);
    vec3 mirror = underwaterInscatter(cameraWater(), reflect(dir, n));
    vec4 r = texture(ray_reflect, g_uv);
    if (r.a > 0.01) mirror = toLinear(r.rgb / r.a) * r.a + mirror * (1.0 - r.a);
    vec3 toAir = refract(dir, n, WATER_IOR);
    if (dot(toAir, toAir) < 1.0e-6) return mirror;
    float fresnel = 0.02 + 0.98 * pow(1.0 - clamp(dot(toAir, -n), 0.0, 1.0), 5.0);
    vec4 seen = refractionAt(g_uv);
    vec3 above = seen.a > 0.0 ? toLinear(seen.rgb) : game;
    return mix(above, mirror, fresnel);
}

void main() {
    bool submerged = cameraSubmerged();
    g_uv = submerged && (ml_Flags & ML_FLAG_HUD_AFTER) != 0 ? underwaterWobble(vUv) : vUv;
    // The water texture's brightness across the screen, for the ripples: derivatives, so here, before any branch.
    vec4 waterTexel = texture(ml_TranslucentColor, g_uv);
    vec4 waterTintTexel = texture(ml_TranslucentTint, g_uv);
    vec3 waterTintHere = waterTintTexel.rgb;
    float waterGrey = dot(waterTexel.rgb, LUMA) / max(dot(waterTintHere, LUMA), 0.05);
    vec2 ripple = vec2(dFdx(waterGrey), dFdy(waterGrey));
    vec3 scene = texture(ml_SceneColor, g_uv).rgb;
    float depth = texture(ml_SceneDepth, g_uv).r;
    if (!ml_raysActive() || ml_inNether() || ml_inEnd() || (ml_EyeInWater != 0 && !submerged)) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    // The sky as the game drew it, and the sun's shafts the rays found in front of it; the World tab's rain (the game's own it draws there
    // itself). Not where water lies over it: the seabed ends lower than the water, so far out, under the horizon, a jagged band of water
    // has nothing behind it, and as sky it kept the game's own dark water, in spikes under the hazed water round it.
    bool waterOverSky = texture(ml_TranslucentNormal, g_uv).a > 0.5 && texture(ml_TranslucentDepth, g_uv).r < 1.0;
    if (ml_isSky(depth) && !submerged && !waterOverSky) {
        vec3 sky = toLinear(scene) + shafts();
        if (ml_Weather >= 3) sky = withRain(sky, normalize(mat3(ml_InvView) * ml_viewPos(g_uv, 1.0)), 1.0e4, 1.0);
        fragColor = vec4(toDisplay(sky), 1.0);
        return;
    }
    vec3 dir = normalize(mat3(ml_InvView) * ml_viewPos(g_uv, 1.0));
    vec3 viewPos = ml_viewPos(g_uv, depth);
    float distance = ml_isSky(depth) ? 1.0e4 : length(viewPos);
    vec3 worldPos = (ml_InvView * vec4(viewPos, 1.0)).xyz;
    vec3 eye = -dir;
    vec4 terrainNormal = texture(ml_TerrainNormal, g_uv);
    vec4 translucentNormal = texture(ml_TranslucentNormal, g_uv);
    // The translucent surface (water, glass) where it is in front of what the scene shows. The game writes no depth for water, so the
    // scene's depth is the seabed's: the surface is the translucent G-buffer's own, compared by distance (its depth is our replay's).
    float surfaceDepth = texture(ml_TranslucentDepth, g_uv).r;
    vec3 surfaceView = ml_viewPos(g_uv, surfaceDepth);
    float surfaceDistance = length(surfaceView);
    float sceneDistance = ml_isSky(depth) ? 1.0e4 : length(ml_trueViewPos(g_uv, depth));
    bool translucentFront = translucentNormal.a > 0.5 && surfaceDepth < 1.0 &&
                            surfaceDistance <= sceneDistance + 0.25 + 0.02 * sceneDistance;
    // The terrain G-buffer holds this pixel's surface (or, under water in front of it, the seabed); not what was drawn over it after
    // (mobs, particles). The distant terrain past the game's own (the core's, Performance tab's Distant terrain) is lit too, as MagicRT
    // lights it: it holds no block materials (no PBR, rough and not metal), and the rays reach it as they reach anything (its sun, the
    // sky round it).
    bool distant = ml_isLodCoverage(terrainNormal.a);
    bool terrain = !ml_isSky(depth) && terrainNormal.a > 0.5 &&
                   (translucentFront || depth + DRAWN_AFTER_COPY_BIAS >= texture(ml_OpaqueDepth, g_uv).r);
    float sunSeen = 1.0;
    vec3 rays = vec3(0.0);
    Surface s;
    if (terrain) {
        s = readSurface(g_uv);
        if (distant) {
            s.rough = 1.0;
            s.metal = 0.0;
            s.emission = 0.0;
        }
        vec4 traced = rayLight();
        rays = traced.rgb;
        sunSeen = traced.a;
        g_ao = texture(pass_light_acc_1, g_uv).a;
    }

    // Under water: MagicRT's. The terrain shaded as it lies in the water, the rest as the game drew it without its own fog; then this
    // water's: what it lets through over the distance, the light it scatters back, and the shafts the rays found.
    if (submerged) {
        vec3 color;
        float through = distance;
        if (terrain && !translucentFront) {
            color = underwaterTerrain(s, eye, worldPos, max(waterSurfaceY() - worldPos.y, 0.0), sunSeen, rays, true);
        } else {
            color = toLinear(clearGameFog(scene, min(distance, 512.0)));
            // Looking up out of the water: the water lasts to its surface; what is past it is air, and the surface itself mirrors.
            if (translucentFront) {
                through = surfaceDistance;
                if (normalize(translucentNormal.xyz * 2.0 - 1.0).y < -0.5) color = fromBelow(dir, color);
            } else if (dir.y > 1.0e-3) {
                through = min(distance, waterSurfaceY() / dir.y);
            }
        }
        WaterMedium m = cameraWater();
        vec3 transmit = waterTransmit(m, through);
        color = color * transmit + underwaterInscatter(m, dir) * (1.0 - transmit) + shafts();
        vec3 display = toDisplay(color);
        if (opt_debug_view > 0.5) display = opt_debug_view < 1.5 ? vec3(sunSeen) : display;
        fragColor = vec4(display, 1.0);
        return;
    }

    vec3 color = toLinear(scene);
    bool relit = false;  // the game's fog is in the scene's colour; what is shaded here gets it again after
    if (terrain && !translucentFront) {
        color = terrainColor(s, eye, sunSeen, rays, worldPos);
        relit = true;
    }
    vec4 mirrored = vec4(0.0);
    if (translucentFront) {
        vec3 tint = waterTintHere;
        if (waterTint(tint) && normalize(translucentNormal.xyz * 2.0 - 1.0).y >= 0.9) {
            vec3 surface = (ml_InvView * vec4(surfaceView, 1.0)).xyz;
            float below = terrain ? max(surface.y - worldPos.y, 0.0) : 0.0;
            vec3 under = terrain ? underwaterTerrain(s, eye, worldPos, below, sunSeen, rays, false) : color;
            // The surface's light: the seabed's, the sky's that the water above it took given back (MagicRT does the same).
            vec2 light = terrain ? vec2(s.light.x, clamp(s.light.y + below * UW_SKY_LOSS / 15.0, 0.0, 1.0)) : vec2(0.0, 1.0);
            color = waterColor(surface, -normalize(surface), surfaceDistance, under, tint, waterTexel, light, sunSeen, rays, ripple,
                               waterTintTexel.a);
            distance = surfaceDistance;
            mirrored = reflection();
            relit = true;
        }
    }
    // The rain's greyer light and its haze (MagicRT's overcast, near enough): what is far fades into the fog's colour.
    float rainHere = rainLevel();
    if (relit && rainHere > 0.0) {
        color = mix(color, vec3(dot(color, LUMA)), 0.3 * rainHere);
        color = mix(color, toLinear(ml_FogColor.rgb), (1.0 - exp(-distance * 0.012 * rainHere)) * 0.7);
    }
    vec3 display = toDisplay(color);
    if (relit) display = mix(display, ml_FogColor.rgb, gameFog(distance));
    // The sun's shafts in the air, in front of all of it, and the rain falling where the sky reaches.
    vec3 front = toLinear(display) + shafts();
    if (rainLevel() > 0.0 && opt_rain_streaks > 0.0) front = withRain(front, dir, distance, terrain && !translucentFront ? smoothstep(0.8, 0.95, s.light.y) : 1.0);
    display = toDisplay(front);
    if (opt_debug_view > 0.5) {
        if (opt_debug_view < 1.5) display = vec3(sunSeen);
        else if (opt_debug_view < 2.5) display = toDisplay(rays * 0.5);
        else if (opt_debug_view < 3.5) display = translucentFront ? mirrored.rgb : reflection().rgb;
        else if (opt_debug_view < 4.5) display = terrain ? toDisplay(s.albedo) : vec3(1.0, 0.0, 1.0);
        else if (opt_debug_view < 5.5) display = terrain ? vec3(s.rough, s.metal, s.emission) : vec3(0.0);
        else display = vec3(terrain ? g_ao : 1.0);
    }
    fragColor = vec4(display, 1.0);
}
