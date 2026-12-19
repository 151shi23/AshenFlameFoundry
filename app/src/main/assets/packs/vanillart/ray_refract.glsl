// VanillaRT: what lies under the water, seen through its surface. Each view ray that meets water bends into it by Snell's law (water's
// index 1.33, the surface still), as light does, and goes on to the seabed: the bottom shows where it really is to the eye, nearer and
// shallower than straight through, the far side of a pool lifting into view. What the ray meets is lit as ray_reflect.glsl lights what
// it mirrors (the same light, kept in step by hand).
//
// Under water, the other way: the eye's ray out through the surface overhead (Snell's window), to what it meets in the air, lit, or the sky
// where it meets nothing; a 1/255 (no water on its way: lit.glsl has the water up to the surface).
//
// Out: the seabed (display values) in rgb, and in a how far the ray went through the water, for lit.glsl's absorption, with whether the
// sun reaches the water's surface there, for its glint: (1 + 2 q + sun) / 255, q = 126 (1 - exp(-t / PATH_SCALE)) rounded, sun 1 lit;
// 0 where the pixel is not water. Nothing met within REFRACT_REACH (or refraction off): black, as far as can be.
const float REFRACT_REACH = 96.0;
const float WATER_INDEX = 1.33;
const float PATH_SCALE = 16.0;
const float RAY_NORMAL_OFFSET = 0.03;
const float RAY_DISTANCE_OFFSET = 0.0015;
const float SHADOW_REACH = 160.0;
const float REFLECT_REACH = 192.0;
const float ABOVE_REACH = 192.0;  // out of the water, into the air
const float DISPLAY_GAMMA = 2.2;

float g_caustic = 1.0;  // the sun's caustics on what litHit lights (set per hit in main; 1 elsewhere)

vec3 toLinear(vec3 c) { return pow(max(c, vec3(0.0)), vec3(DISPLAY_GAMMA)); }
vec3 toDisplay(vec3 c) { return pow(clamp(c, 0.0, 1.0), vec3(1.0 / DISPLAY_GAMMA)); }

// lit.glsl's light (MagicRT's).
const vec3 TORCH_COLOR = vec3(1.0, 0.66, 0.36);
const float MIN_LIGHT = 0.02;
const float NIGHT_SKY_LEVEL = 0.1;
const float SHADOW_TINT = 0.6;
const vec3 MOON_LIGHT = vec3(0.5, 0.6, 0.85) * 0.07;
const float MOON_DIRECT = 0.6;

float sunWeight() { return smoothstep(-0.02, 0.08, normalize(rl_SunDir.xyz).y); }

// How much of the sun the weather lets through (MagicRT's, near enough): the World tab's Cloudy, Rain and Storm, or on Game the game's
// own rain as it comes (rl_Weather: x its level, z the World tab's choice).
float weatherSun() {
    int w = int(rl_Weather.z + 0.5);
    if (w == 2) return 0.6;
    if (w >= 3) return 0.15;
    if (w == 0) return 1.0 - 0.85 * clamp(rl_Weather.x, 0.0, 1.0);
    return 1.0;
}
float dayLevel() { return mix(NIGHT_SKY_LEVEL, 1.0, clamp(rl_Sky.a, 0.0, 1.0)); }
vec3 sunHue() {
    vec3 c = mix(vec3(1.0, 0.5, 0.25), vec3(1.0, 0.96, 0.9), smoothstep(0.0, 0.45, normalize(rl_SunDir.xyz).y));
    return c / max(c.r, max(c.g, c.b));
}
vec3 skyTint() {
    vec3 fog = toLinear(rl_Sky.rgb);
    return mix(vec3(1.0), fog / max(max(fog.r, fog.g), max(fog.b, 1.0e-3)), SHADOW_TINT);
}

vec3 skyColor(vec3 dir) {
    vec3 horizon = toLinear(rl_Sky.rgb);
    vec3 sky = mix(horizon, horizon * vec3(0.55, 0.7, 1.0), clamp(dir.y, 0.0, 1.0));
    vec3 sun = normalize(rl_SunDir.xyz);
    float sunDisc = pow(max(dot(dir, sun), 0.0), 1200.0) * 40.0 * sunWeight();
    float moonDisc = pow(max(dot(dir, -sun), 0.0), 2400.0) * 2.0 * (1.0 - sunWeight());
    return toDisplay(sky + sunHue() * sunDisc + vec3(0.6, 0.7, 0.9) * moonDisc);
}

// MagicRT's terrain light, for what a ray meets (lit.glsl's shade, without the light list: the game's own block light stands in for
// the torches, on the curve ray_light.glsl gives a torch's).
vec3 litHit(RlHit h, vec3 dir) {
    vec3 sun = normalize(rl_SunDir.xyz);
    vec3 albedo = toLinear(h.color.rgb);
    float level = clamp(h.light.y, 0.0, 1.0);
    float sky = level * level * dayLevel();
    float gate = smoothstep(0.5, 0.95, level);
    float share = opt_shadow_strength * sunWeight() * weatherSun();
    vec3 light = skyTint() * (1.0 - share) * sky + vec3(MIN_LIGHT);
    float nDotL = dot(h.normal, sun);
    if (share > 0.0 && nDotL > 0.0 && gate > 0.0) {
        float seen = rl_sunSeen(h.position, h.normal, h.position + h.normal * 0.03, sun, SHADOW_REACH);  // the sun pass's, where it can
        light += sunHue() * share * seen * gate * sky * sqrt(nDotL) * g_caustic;
    }
    float moon = (1.0 - sunWeight()) * MOON_DIRECT;
    if (moon > 0.0) light += MOON_LIGHT * smoothstep(-0.02, 0.15, -sun.y) * moon * sqrt(max(dot(h.normal, -sun), 0.0)) * gate * level * level;
    float block = clamp(h.light.x, 0.0, 1.0);
    light += TORCH_COLOR * 1.1 * block * block * opt_torch_light;
    vec3 color = toDisplay(albedo * light);
    return mix(color, skyColor(dir), smoothstep(REFLECT_REACH * 0.6, REFLECT_REACH, h.t));
}

// The sun's caustics on the seabed (lit.glsl's caustic, MagicRT's): litHit multiplies its sun by g_caustic, set per hit.
const float UW_CAUSTIC_FADE = 18.0;
const float UW_CAUSTIC_CELL = 1.15;
const float UW_CAUSTIC_FINE = 0.55;
const float UW_CAUSTIC_WARP = 0.42;
const float UW_CAUSTIC_LINE = 0.05;
const float UW_CAUSTIC_SPREAD = 0.09;
const float UW_CAUSTIC_FLOOR = 0.4;
const float UW_CAUSTIC_PEAK = 3.8;
const float UW_CAUSTIC_MEAN = 0.18;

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

vec3 sunInWater() {
    vec3 l = normalize(rl_SunDir.xyz);
    if (l.y <= -0.04) l = -l;
    l = normalize(vec3(l.x, max(l.y, 0.05), l.z));
    return -refract(-l, vec3(0.0, 1.0, 0.0), 1.0 / WATER_INDEX);
}

float caustic(vec3 worldPos, float depth) {
    float strength = depth > 0.0 ? smoothstep(0.0, 1.2, depth) * exp(-depth / UW_CAUSTIC_FADE) * opt_water_caustics : 0.0;
    if (strength <= 0.0) return 1.0;
    vec3 u = sunInWater();
    float t = rl_CameraPos.w;
    vec2 q = (worldPos + u * (depth / u.y) + rl_CameraPos.xyz).xz / UW_CAUSTIC_CELL;
    vec2 bend = vec2(valueNoise(vec3(q * 0.55, t * 0.18)), valueNoise(vec3(q * 0.55 + 31.7, t * 0.18))) - 0.5;
    q += UW_CAUSTIC_WARP * 2.0 * bend;
    float width = UW_CAUSTIC_LINE * (1.0 + depth * UW_CAUSTIC_SPREAD);
    float coarse = exp(-causticEdge(q + t * vec2(0.05, 0.03), t * 0.9) / width);
    float fine = exp(-causticEdge(q / UW_CAUSTIC_FINE + vec2(17.3, -4.1) - t * vec2(0.04, 0.07), t * 1.3) / (width * 0.7));
    float web = clamp(coarse + 0.5 * fine + 1.5 * coarse * fine, 0.0, 1.0);
    float distance = max(length(worldPos), 1.0e-3);
    float footprint = distance * (2.0 / (rl_Proj[1][1] * rl_InputSize.y)) / max(abs(worldPos.y) / distance, 0.15);
    float clarity = clamp(1.6 * width * UW_CAUSTIC_CELL * UW_CAUSTIC_FINE / max(footprint, 1.0e-4), 0.0, 1.0);
    return mix(1.0, mix(UW_CAUSTIC_FLOOR, UW_CAUSTIC_PEAK, mix(UW_CAUSTIC_MEAN, web, clarity)), strength);
}

float pathCode(float t, float sun) {
    float q = floor((1.0 - exp(-t / PATH_SCALE)) * 126.0 + 0.5);
    return (1.0 + 2.0 * q + (sun > 0.5 ? 1.0 : 0.0)) / 255.0;
}

void main() {
    ivec2 p = rl_pixel();
    if (!rl_inside(p)) return;
    // Under water, the surface overhead seen from below (its face faces the eye: down).
    if (rl_sceneReady() && opt_water_refraction > 0.5 && rl_Water.x > 0.5 && rl_translucent(p) && rl_translucentUp(p) < -0.5) {
        vec3 surface = rl_translucentPos(p);
        vec3 dir = refract(normalize(surface), vec3(0.0, -1.0, 0.0), WATER_INDEX);
        if (dot(dir, dir) < 0.5) {
            rl_write(p, vec4(0.0));  // all of it mirrored: ray_reflect's
            return;
        }
        float lift = RAY_NORMAL_OFFSET + RAY_DISTANCE_OFFSET * length(surface);
        RlHit h = rl_traceSurface(surface + vec3(0.0, lift, 0.0), dir, ABOVE_REACH, RL_SOLID);
        rl_write(p, vec4(h.hit ? litHit(h, dir) : skyColor(dir), 1.0 / 255.0));
        return;
    }
    if (!rl_sceneReady() || !rl_translucent(p) || rl_translucentUp(p) < 0.9) {
        rl_write(p, vec4(0.0));
        return;
    }
    vec3 surface = rl_translucentPos(p);
    const vec3 n = vec3(0.0, 1.0, 0.0);
    float lift = RAY_NORMAL_OFFSET + RAY_DISTANCE_OFFSET * length(surface);
    // The sun at the water's surface, for its glint (lit.glsl): terrain between it and the sun shades it (the seabed's own shadow is
    // ray_light's, and says nothing of the surface: a low sun leaves the bed of a river in the banks' shade while its water still shines).
    vec3 sunDir = normalize(rl_SunDir.xyz);
    float sun = sunDir.y > -0.05 ? rl_traceShadow(surface + n * lift, sunDir, SHADOW_REACH) : 0.0;
    // opt_water_refraction: the pack's water_refraction switch.
    if (opt_water_refraction < 0.5) {
        rl_write(p, vec4(0.0, 0.0, 0.0, pathCode(1.0e9, sun)));
        return;
    }
    vec3 dir = refract(normalize(surface), n, 1.0 / WATER_INDEX);
    if (dot(dir, dir) < 0.5) {
        rl_write(p, vec4(0.0, 0.0, 0.0, pathCode(1.0e9, sun)));
        return;
    }
    RlHit h = rl_traceSurface(surface - n * lift, dir, REFRACT_REACH, RL_SOLID);
    if (!h.hit) {
        rl_write(p, vec4(0.0, 0.0, 0.0, pathCode(1.0e9, sun)));
        return;
    }
    g_caustic = caustic(h.position, max(surface.y - h.position.y, 0.0));
    rl_write(p, vec4(litHit(h, dir), pathCode(h.t, sun)));
}
