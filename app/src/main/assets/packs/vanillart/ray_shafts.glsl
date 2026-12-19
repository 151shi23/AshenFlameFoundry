// VanillaRT: light shafts under water, ray traced (after MagicRT's underwaterShafts, volumetric.glsl). With the camera in the water, the
// view ray is walked through it in steps (marchSteps); at each, a ray towards the sun as the water bends it says whether terrain (a cliff, a
// ship's hull, the seabed's own hills) is in the way, and the light that gets there, thinned by the water on its way down and drawn
// into the caustics' web, is scattered towards the eye. Shadowed water stays dark: the shafts fall between the shadows.
//
// Above water, the sun's shafts in the air the same way (opt_sun_shafts): along the view ray to what it meets, whether the sun reaches
// each step, and the light the air scatters towards the eye from where it does: shafts between the trees and past the cliffs.
//
// Each frame's steps are jittered anew; light_acc.glsl blends the frames.
//
// Out: the light scattered towards the eye (linear), sqrt-encoded (rgb² * SHAFT_RANGE).
// The march's steps, air and water: more with the RT tab's Ray count.
int marchSteps() {
    return 8 + 2 * int(rl_rayCount());
}
const float SHAFT_REACH = 48.0;
const float SHAFT_ANISOTROPY = 0.6;
const float SHAFT_GAIN = 0.5;
const float SHAFT_RANGE = 2.0;
const float WATER_IOR = 1.333;
const float UW_F0 = 0.02;
const float UW_UNKNOWN_DEPTH = 4.0;
const float UW_DEFAULT_FOG_END = 48.0;
const float UW_MIN_VISIBILITY = 16.0;
const float UW_MAX_VISIBILITY = 96.0;
const float UW_CAUSTIC_FADE = 18.0;
const float UW_CAUSTIC_CELL = 1.15;
const float UW_CAUSTIC_FINE = 0.55;
const float UW_CAUSTIC_LINE = 0.05;
const float UW_CAUSTIC_SPREAD = 0.09;
const float UW_CAUSTIC_FLOOR = 0.4;
const float UW_CAUSTIC_PEAK = 3.8;
const float UW_CAUSTIC_MEAN = 0.18;
const float NIGHT_SKY_LEVEL = 0.1;
const vec3 MOON_LIGHT = vec3(0.5, 0.6, 0.85) * 0.07;
const float MOON_DIRECT = 0.6;
const vec3 LUMA_WEIGHTS = vec3(0.2126, 0.7152, 0.0722);
const float DISPLAY_GAMMA = 2.2;

vec3 toLinear(vec3 c) { return pow(max(c, vec3(0.0)), vec3(DISPLAY_GAMMA)); }

struct WaterMedium {
    vec3 hue;
    vec3 absorb;
    vec3 scatter;
    vec3 extinct;
};

float visibility() {
    float gameEnd = rl_WaterColor.w > 0.0 ? rl_WaterColor.w : UW_DEFAULT_FOG_END;
    return clamp(mix(gameEnd, 64.0, 0.35) * mix(0.8, 1.5, opt_water_clarity), UW_MIN_VISIBILITY, UW_MAX_VISIBILITY);
}

WaterMedium waterMedium(vec3 hue) {
    float sigma = 3.0 / visibility();
    vec3 shape = -log(clamp(hue, 0.03, 1.0)) + 0.15;
    WaterMedium m;
    m.hue = hue;
    m.absorb = shape * (0.65 * sigma / dot(shape, LUMA_WEIGHTS));
    m.scatter = vec3(0.8, 1.0, 1.25) * (0.35 * sigma / 0.975);
    m.extinct = m.absorb + m.scatter;
    return m;
}

vec3 waterTransmit(WaterMedium m, float distance) {
    return exp(-m.extinct * max(distance, 0.0));
}

vec3 sunDir() { return normalize(rl_SunDir.xyz); }
float sunWeight() { return smoothstep(-0.02, 0.08, sunDir().y); }

// How much of the sun the weather lets through (MagicRT's, near enough): the World tab's Cloudy, Rain and Storm, or on Game the game's
// own rain as it comes (rl_Weather: x its level, z the World tab's choice).
float weatherSun() {
    int w = int(rl_Weather.z + 0.5);
    if (w == 2) return 0.6;
    if (w >= 3) return 0.15;
    if (w == 0) return 1.0 - 0.85 * clamp(rl_Weather.x, 0.0, 1.0);
    return 1.0;
}
vec3 keyLightDir() { return sunDir().y > -0.04 ? sunDir() : -sunDir(); }

vec3 sunHue() {
    vec3 c = mix(vec3(1.0, 0.5, 0.25), vec3(1.0, 0.96, 0.9), smoothstep(0.0, 0.45, sunDir().y));
    return c / max(c.r, max(c.g, c.b));
}

// The light at the surface, as lit.glsl gives the sun's (and the moon's) share.
vec3 keyLight() {
    float day = mix(NIGHT_SKY_LEVEL, 1.0, clamp(rl_Sky.a, 0.0, 1.0));
    return sunHue() * opt_shadow_strength * sunWeight() * weatherSun() * day + MOON_LIGHT * smoothstep(-0.02, 0.15, -sunDir().y) * MOON_DIRECT * (1.0 - sunWeight());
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

vec4 hash42(vec2 p) {
    vec4 p4 = fract(p.xyxy * vec4(0.1031, 0.1030, 0.0973, 0.1099));
    p4 += dot(p4, p4.wzxy + 33.33);
    return fract((p4.xxyz + p4.yzzw) * p4.zywx);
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

// MagicRT's causticShaft: the web's coarse lines, which shafts follow down.
float causticShaft(vec3 q, float depth) {
    float strength = depth > 0.0 ? smoothstep(0.0, 1.2, depth) * exp(-depth / UW_CAUSTIC_FADE) * opt_water_caustics : 0.0;
    if (strength <= 0.02) return 1.0;
    float t = rl_CameraPos.w;
    vec3 u = sunInWater();
    vec2 origin = (q + u * (depth / u.y) + rl_CameraPos.xyz).xz / UW_CAUSTIC_CELL;
    float width = UW_CAUSTIC_LINE * (1.0 + depth * UW_CAUSTIC_SPREAD);
    float web = min(1.44 * exp(-causticEdge(origin + t * vec2(0.05, 0.03), t * 0.9) / width), 1.0);
    float distance = max(length(q), 1.0e-3);
    float footprint = distance * (2.0 / (rl_Proj[1][1] * rl_InputSize.y)) / max(abs(q.y) / distance, 0.15);
    float clarity = clamp(1.6 * width * UW_CAUSTIC_CELL * UW_CAUSTIC_FINE / max(footprint, 1.0e-4), 0.0, 1.0);
    return mix(1.0, mix(UW_CAUSTIC_FLOOR, UW_CAUSTIC_PEAK, mix(UW_CAUSTIC_MEAN, web, clarity)), strength);
}

float miePhase(float mu, float g) {
    float g2 = g * g;
    return 0.0795775 * (1.0 - g2) / pow(max(1.0 + g2 - 2.0 * g * mu, 1.0e-4), 1.5);
}

const float AIR_REACH = 128.0;
const float AIR_DENSITY = 0.006;
const float AIR_ANISOTROPY = 0.55;
const float AIR_GAIN = 0.6;

// The sun's shafts in the air: the share of the view ray the sun reaches, times what the air scatters towards the eye over it.
vec3 airShafts(ivec2 p) {
    vec3 sun = sunDir();
    if (opt_sun_shafts <= 0.0 || sun.y < -0.05 || sunWeight() <= 0.0) return vec3(0.0);
    float depth = rl_depth(p);
    vec3 dir = normalize(mat3(rl_InvView) * rl_viewPos(rl_uv(p), 0.5));
    float end = depth >= 1.0 ? AIR_REACH : min(length(rl_viewPos(rl_uv(p), depth)), AIR_REACH);
    float jitter = fract(52.9829189 * fract(0.06711056 * float(p.x) + 0.00583715 * float(p.y)) + float(uint(rl_Info.x) % 64u) * 0.618034);
    vec3 lit = vec3(0.0);
    int steps = marchSteps();
    for (int i = 0; i < steps; i++) {
        float t = end * (float(i) + jitter) / float(steps);
        lit += rl_traceTinted(dir * t, sun, 160.0);  // through stained glass, its colour
    }
    lit /= float(steps);
    float amount = 1.0 - exp(-AIR_DENSITY * end);
    float phase = miePhase(dot(dir, sun), AIR_ANISOTROPY) * 12.566371;
    return sunHue() * opt_shadow_strength * sunWeight() * weatherSun() * lit * amount * phase * AIR_GAIN * opt_sun_shafts;
}

void main() {
    ivec2 p = rl_pixel();
    if (!rl_inside(p)) return;
    if (!rl_sceneReady()) {
        rl_write(p, vec4(0.0));
        return;
    }
    if (rl_Water.x < 0.5) {
        rl_write(p, vec4(sqrt(clamp(airShafts(p) / SHAFT_RANGE, 0.0, 1.0)), 1.0));
        return;
    }
    if (opt_water_shafts <= 0.0) {
        rl_write(p, vec4(0.0));
        return;
    }
    WaterMedium m = waterMedium(toLinear(rl_WaterColor.rgb));
    float depth = rl_depth(p);
    vec3 dir = normalize(mat3(rl_InvView) * rl_viewPos(rl_uv(p), 0.5));
    float sceneDistance = depth >= 1.0 ? 1.0e6 : length(rl_viewPos(rl_uv(p), depth));
    float surface = rl_Water.z > 0.0 ? max(rl_Water.y, 0.0) : UW_UNKNOWN_DEPTH;
    float toSurface = dir.y > 1.0e-3 ? surface / dir.y : 1.0e6;
    float end = min(min(sceneDistance, toSurface), min(1.2 * visibility(), SHAFT_REACH));
    vec3 u = sunInWater();
    int steps = marchSteps();
    float stepLength = end / float(steps);
    // Jittered anew each frame (shafts_acc.glsl blends the frames into smooth light).
    float t = stepLength * fract(52.9829189 * fract(0.06711056 * float(p.x) + 0.00583715 * float(p.y)) + float(uint(rl_Info.x) % 64u) * 0.618034);
    vec3 sum = vec3(0.0);
    for (int i = 0; i < steps; i++) {
        vec3 q = dir * t;
        float above = max(surface - q.y, 0.0);
        float lit = rl_traceShadow(q, u, above / max(u.y, 0.05) + SHAFT_REACH);
        sum += waterTransmit(m, t + above / u.y) * lit * mix(1.0, causticShaft(q, above), 0.45);
        t += stepLength;
    }
    float phase = miePhase(dot(dir, u), SHAFT_ANISOTROPY) * 12.566371;
    vec3 shafts = keyLight() * sunIntoWater() * m.scatter * phase * sum * stepLength * opt_water_shafts * SHAFT_GAIN / 0.3;
    rl_write(p, vec4(sqrt(clamp(shafts / SHAFT_RANGE, 0.0, 1.0)), 1.0));
}
