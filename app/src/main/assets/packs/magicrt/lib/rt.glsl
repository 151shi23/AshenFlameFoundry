#ifndef MAGICRT_RT
#define MAGICRT_RT

// MagicRT's light at what a ray meets, for its ray passes. The frame's light (frame_light) is a fragment pass a ray pass cannot read, so
// terrain_light.glsl's terrainLight is here by hand, kept in step with it: the sky's share of the daylight in the shade, tinted by the sky,
// the sun's share where a ray towards it is clear, the moon by night, the torches by the block light's level. Linear, in MagicRT's
// units: the albedo times this is the colour.

const float RT_GAMMA = 2.2;
const vec3 RT_TORCH = vec3(1.0, 0.66, 0.36);       // terrain_light.glsl's TORCH_COLOR
const float RT_TORCH_FALLOFF = 2.6;                // and TORCH_FALLOFF
const float RT_TORCH_FLOOR = 0.1;                  // ray_torch.glsl's RAY_TORCH_FLOOR: the block light hidden torches still leave
const float RT_MIN_LIGHT = 0.02;
const float RT_NIGHT_SKY = 0.1;                    // relight.glsl's NIGHT_SKY_LEVEL
const vec3 RT_MOON = vec3(0.5, 0.6, 0.85) * 0.07;  // time.glsl's moonLight
const float RT_MOON_DIRECT = 0.6;
const float RT_SUN_GATE_LOW = 0.5;
const float RT_SUN_GATE_HIGH = 0.95;
const float RT_SHADOW_REACH = 160.0;
const float RT_EMISSION = 1.6;                     // a glowing block's own light, in what it sends on

#include "lib/rain_ripples.glsl"

// How hard it rains, 0 to 1 (weather.glsl's rainLevel): with the World tab's weather on Game the game's own rain, Rain and Storm always.
float rtRain() {
    int weather = int(rl_Weather.z + 0.5);
    if (weather == 0) return clamp(rl_Weather.x, 0.0, 1.0);
    return weather >= 3 ? 1.0 : 0.0;
}

// How wet the world is (weather.glsl's wetLevel).
float rtWetness() {
    return clamp(rl_Weather.y, 0.0, 1.0);
}

vec3 rtLinear(vec3 display) {
    return pow(max(display, vec3(0.0)), vec3(RT_GAMMA));
}

vec3 rtSunDir() {
    return normalize(rl_SunDir.xyz);
}

// time.glsl's sunShadowWeight: the sun's light fades in over its rise.
float rtSunWeight() {
    return smoothstep(-0.02, 0.08, rtSunDir().y);
}

// relight.glsl's skyLightLevel(targetDaylight()): the hour's daylight, from the sun's height (a custom hour's too).
float rtDayLevel() {
    return mix(RT_NIGHT_SKY, 1.0, smoothstep(-0.12, 0.3, rtSunDir().y));
}

// The sun's colour through the air, its brightest channel 1 (time.glsl's sunHue, near enough).
vec3 rtSunHue() {
    vec3 c = mix(vec3(1.0, 0.5, 0.25), vec3(1.0, 0.96, 0.9), smoothstep(0.0, 0.45, rtSunDir().y));
    return c / max(c.r, max(c.g, c.b));
}

// The shade's sky tint (terrain_light.glsl's skyAmbientTint, with the game's fog colour for its sky).
vec3 rtSkyTint() {
    vec3 fog = rtLinear(rl_Sky.rgb);
    fog /= max(max(fog.r, fog.g), max(fog.b, 1.0e-3));
    return mix(vec3(1.0), fog, opt_shadow_tint);
}

float rtDirectShare() {
    return opt_shadow_strength * rtSunWeight() * (1.0 - 0.85 * rtRain());
}

// The light a surface takes: `light` its block and sky levels; the sun's only where a ray towards it is clear (traced when `trace`).
vec3 rtLight(vec3 position, vec3 normal, vec2 light, bool trace) {
    vec3 sun = rtSunDir();
    float level = clamp(light.y, 0.0, 1.0);
    float sky = level * level * rtDayLevel();
    float gate = smoothstep(RT_SUN_GATE_LOW, RT_SUN_GATE_HIGH, level);
    float share = rtDirectShare();
    vec3 l = rtSkyTint() * (1.0 - share) * sky + vec3(RT_MIN_LIGHT);
    float nDotL = dot(normal, sun);
    if (share > 0.0 && nDotL > 0.0 && gate > 0.0) {
        // The sun pass's answer where the camera sees this surface too, else traced (rl_sunSeen).
        float seen = trace ? rl_sunSeen(position, normal, rl_offset(position, normal), sun, RT_SHADOW_REACH) : 1.0;
        l += rtSunHue() * share * seen * gate * sky * sqrt(nDotL);
    }
    float moon = (1.0 - rtSunWeight()) * RT_MOON_DIRECT;
    if (moon > 0.0) {
        l += RT_MOON * smoothstep(-0.02, 0.15, -sun.y) * moon * sqrt(max(dot(normal, -sun), 0.0)) * gate * level * level;
    }
    // The torches, by the game's block light, shaded as the face light cache has it there (face_torch.glsl: each light's own shadow).
    float block = clamp(light.x, 0.0, 1.0);
    vec4 cached;
    float shade = block > 0.0 && rl_faceLight(position, normal, cached) ? mix(RT_TORCH_FLOOR, 1.0, clamp(cached.x, 0.0, 1.0)) : 1.0;
    l += RT_TORCH * pow(block, RT_TORCH_FALLOFF) * opt_block_light * shade;
    return l;
}

// The sun's light that comes to a surface through stained glass (rl_traceTinted), coloured as the glass is; none where nothing coloured is
// in the way (the white light is the runtime sun pass's, which glass keeps out). terrainLight's direct light, near enough: what the albedo
// multiplies.
vec3 rtGlassLight(vec3 position, vec3 normal, vec2 light) {
    vec3 sun = rtSunDir();
    float nDotL = dot(normal, sun);
    float share = rtDirectShare();
    float level = clamp(light.y, 0.0, 1.0);
    float gate = smoothstep(RT_SUN_GATE_LOW, RT_SUN_GATE_HIGH, level);
    if (share <= 0.0 || nDotL <= 0.0 || gate <= 0.0 || sun.y < -0.05) return vec3(0.0);
    vec3 through = rl_traceTinted(rl_offset(position, normal), sun, RT_SHADOW_REACH);
    if (all(greaterThan(through, vec3(0.999)))) return vec3(0.0);
    return rtSunHue() * share * through * gate * level * level * rtDayLevel() * sqrt(nDotL);
}

// What a ray that met terrain sees there: its colour lit, and a glowing block's own light.
vec3 rtRadiance(RlHit h, bool trace) {
    vec3 albedo = rtLinear(h.color.rgb);
    vec3 c = albedo * rtLight(h.position, h.normal, h.light, trace);
    if (rl_glows(h.uv)) c += albedo * RT_EMISSION;
    return c;
}

// A sky for what a ray in a ray pass sees past everything, where the pass that reads it cannot draw MagicRT's own (a ray off water): the
// game's horizon colour, bluer and darker overhead, and the sun's disc. Linear.
vec3 rtSky(vec3 dir) {
    vec3 horizon = rtLinear(rl_Sky.rgb);
    vec3 sky = mix(horizon, horizon * vec3(0.55, 0.7, 1.0), clamp(dir.y, 0.0, 1.0));
    float sunDisc = pow(max(dot(dir, rtSunDir()), 0.0), 1200.0) * 40.0 * rtSunWeight();
    return sky + rtSunHue() * sunDisc;
}

// What a ray that meets water's surface sees there: what the water mirrors (a ray traced off it, to what stands over it or the sky), more
// of it the more the ray grazes the water, and under that the water's own colour, deep, lit by the sky. Linear.
vec3 rtWaterSurface(RlHit h, vec3 dir, float reach) {
    float fresnel = 0.02 + 0.98 * pow(1.0 - clamp(-dir.y, 0.0, 1.0), 5.0);
    vec3 r = normalize(vec3(dir.x, max(-dir.y, 0.02), dir.z));
    RlHit m = rl_traceSurface(h.position + vec3(0.0, 0.03 + 0.0015 * h.t, 0.0), r, reach, RL_SOLID);
    vec3 mirrored = m.hit ? rtRadiance(m, true) : rtSky(r);
    float level = clamp(h.light.y, 0.0, 1.0);
    vec3 deep = rtLinear(h.color.rgb) * (rtSkyTint() * level * level * rtDayLevel() * 0.45 + vec3(RT_MIN_LIGHT));
    return mix(deep, mirrored, fresnel);
}

// What a ray sees first: terrain, lit, or water's surface (rtWaterSurface); through glass, and the sides of water. False where it met
// nothing within `reach` (the sky, which the pass that reads it draws); h.t how far it went.
bool rtTraceSeen(vec3 origin, vec3 dir, float reach, out RlHit h, out vec3 seen) {
    seen = vec3(0.0);
    h = rl_traceSurface(origin, dir, reach, RL_SOLID | RL_BLENDED);
    if (!h.hit) return false;
    if (h.blended) {
        if (h.normal.y > 0.5) {
            seen = rtWaterSurface(h, dir, reach);
            return true;
        }
        float through = h.t + 0.02;
        h = rl_traceSurface(origin + dir * through, dir, reach - through, RL_SOLID);
        if (!h.hit) return false;
        h.t += through;
    }
    seen = rtRadiance(h, true);
    return true;
}

// [0, 1)² for the sixteenth of a block `world` lies in, on the face whose normal is `normal`: the same from frame to frame, so a rough
// mirror's rays stay where they are and its reflection does not crawl (VanillaRT's rayJitter).
vec2 rtTexelJitter(vec3 world, vec3 normal) {
    ivec3 texel = ivec3(floor((world + rl_CameraPos.xyz - normal * (0.5 / 16.0)) * 16.0));
    uvec3 v = uvec3(texel) * uvec3(1664525u, 1013904223u, 2654435761u);
    uint h = v.x ^ (v.y >> 3) ^ (v.z << 5);
    h ^= h >> 16;
    h *= 0x7feb352du;
    h ^= h >> 15;
    h *= 0x846ca68bu;
    uint g = h * 0x9e3779b9u;
    return vec2(float(h >> 8), float(g >> 8)) / 16777216.0;
}

// ---- under the water the camera is in (water_medium.glsl's medium, kept in step with it by hand) ----
const float RT_WATER_IOR = 1.333;
const float RT_UW_DEFAULT_FOG_END = 48.0;

// How far one sees under water, in blocks (water_medium.glsl's underwaterVisibility).
float rtWaterVisibility() {
    float gameEnd = rl_WaterColor.w > 0.0 ? rl_WaterColor.w : RT_UW_DEFAULT_FOG_END;
    return clamp(mix(gameEnd, 64.0, 0.35) * mix(0.8, 1.5, opt_water_clarity), 16.0, 96.0);
}

// How much of the light the water scatters, per block (waterMedium's scatter).
vec3 rtWaterScatter() {
    return vec3(0.8, 1.0, 1.25) * (0.35 * 3.0 / rtWaterVisibility() / 0.975);
}

// How much of the light the water takes, absorbed and scattered, per block (waterMedium's extinct).
vec3 rtWaterExtinct() {
    float sigma = 3.0 / rtWaterVisibility();
    vec3 shape = -log(clamp(rtLinear(rl_WaterColor.rgb), 0.03, 1.0)) + 0.15;
    return shape * (0.65 * sigma / dot(shape, vec3(0.2126, 0.7152, 0.0722))) + rtWaterScatter();
}

// What a path of `distance` blocks through that water lets through (waterTransmit).
vec3 rtWaterTransmit(float distance) {
    return exp(-rtWaterExtinct() * max(distance, 0.0));
}

// The sun, or by night the moon (time.glsl's keyLightDir).
vec3 rtKeyLightDir() {
    return rtSunDir().y > -0.04 ? rtSunDir() : -rtSunDir();
}

// The way the key light goes down through the water's surface, bent (water_medium.glsl's sunInWater), towards it.
vec3 rtSunInWater() {
    vec3 l = rtKeyLightDir();
    l = normalize(vec3(l.x, max(l.y, 0.05), l.z));
    return -refract(-l, vec3(0.0, 1.0, 0.0), 1.0 / RT_WATER_IOR);
}

// atmosphere.glsl's atmoMiePhase (Henyey-Greenstein): how much of the light a medium scatters goes off at the angle whose cosine is `mu`.
float rtMiePhase(float mu, float g) {
    float g2 = g * g;
    return 0.0795775 * (1.0 - g2) / pow(max(1.0 + g2 - 2.0 * g * mu, 1.0e-4), 1.5);
}

// What a ray under the water meets, lit as shadeLitUnderwater lights terrain there, near enough: the sky's light given back the levels the
// water took from it on the way down (UW_SKY_LOSS), and all of it dimmed by the water above, along the sun's bent way down.
vec3 rtRadianceInWater(RlHit h) {
    float depth = rl_Water.z > 0.0 ? max(rl_Water.y - h.position.y, 0.0) : 0.0;
    RlHit lit = h;
    lit.light.y = clamp(h.light.y + depth / 15.0, 0.0, 1.0);
    return rtRadiance(lit, true) * rtWaterTransmit(depth / max(rtSunInWater().y, 0.05));
}

// The camera under water, and this pixel the surface overhead seen from below: where on it. Drawn (the translucent G-buffer's face, which
// faces the eye, so down) or, where the game drew none, the plane at the surface's height the water tracking knows (rl_Water.y), in front
// of what the pixel shows (translucent.glsl's surfacePlane).
bool rtSurfaceFromBelow(ivec2 p, out vec3 surface) {
    surface = vec3(0.0);
    if (rl_Water.x < 0.5 || opt_water < 0.5) return false;
    if (rl_translucent(p)) {
        if (rl_translucentUp(p) > -0.5) return false;
        surface = rl_translucentPos(p);
        return true;
    }
    if (rl_Water.z <= 0.0) return false;
    vec3 dir = normalize(mat3(rl_InvView) * rl_viewPos(rl_uv(p), 0.5));
    if (dir.y <= 1.0e-3) return false;
    float distance = max(rl_Water.y, 0.0) / dir.y;
    float depth = rl_depth(p);
    if (depth < 1.0 && distance >= length(rl_viewPos(rl_uv(p), depth))) return false;
    surface = dir * distance;
    return true;
}

// Linear light into an 8-bit channel: its square root, over `range` (the passes that read it square it back).
vec3 rtEncode(vec3 c, float range) {
    return sqrt(clamp(c / range, 0.0, 1.0));
}

// A gentle ripple on still water's normal (the reflection and refraction are traced off the flat surface, bent by it), from where on the
// water the point is and the time: opt_wave_strength's share of water.glsl's waves.
vec3 rtWaterNormal(vec3 world) {
    vec2 p = (world.xz + rl_CameraPos.xz) * 0.9;
    float t = rl_CameraPos.w;
    vec2 slope = vec2(sin(p.x * 1.7 + t * 1.3) + 0.6 * sin(p.y * 2.3 - t * 0.9 + p.x * 0.7),
                      cos(p.y * 1.9 + t * 1.1) + 0.6 * cos(p.x * 2.1 + t * 0.7 - p.y * 0.5));
    vec3 n = normalize(vec3(slope.x * 0.025 * opt_wave_strength, 1.0, slope.y * 0.025 * opt_wave_strength));
    // The rain's rings on it (water_shade.glsl's, the same).
    float rain = rtRain();
    if (rain > 0.0) {
        vec2 s = rainRipples((world + rl_CameraPos.xyz).xz, rl_CameraPos.w) * rain;
        n = normalize(n + vec3(s.x, 0.0, s.y));
    }
    return n;
}

#endif
