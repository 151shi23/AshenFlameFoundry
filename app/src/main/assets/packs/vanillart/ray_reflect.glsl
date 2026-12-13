// VanillaRT: what the water and the smooth blocks mirror. Water is a still mirror; a smooth block (a metal, glass,
// polished stone: the block materials' roughness under GLOSSY) along a lobe as wide as it is rough. What a ray meets is lit as lit.glsl
// lights the terrain (the same sun, sky, torches and curve, kept in step with it by hand); water it meets shows the sky and what it
// mirrors over its own deep colour, and glass is seen through; a ray that meets nothing sees the sky, with the sun or the moon in it.
//
// Under water, the surface overhead mirrors the water under it, seen from below (all of it outside the window to the sky, where light cannot
// leave the water): traced down off its underside, what the ray meets lit as terrain under water is, dimmed by the water on the way.
//
// Out: premultiplied, the reflection (display values) in rgb and 1 in a where a ray was traced, 0
// elsewhere, so lit.glsl's filtered read divides by a and never mixes in what was not traced. Under water, a is how much of what the
// ray met the water lets through (lit.glsl adds the water's own light for the rest).
const float REFLECT_REACH = 192.0;
const float GLOSSY = 0.55;  // MagicRT's SMOOTH: the same blocks mirror in both
const float RAY_NORMAL_OFFSET = 0.03;
const float RAY_DISTANCE_OFFSET = 0.0015;
const float SHADOW_REACH = 160.0;
const float RAY_TEXELS = 16.0;
const float DISPLAY_GAMMA = 2.2;

// lit.glsl's light (MagicRT's).
const vec3 TORCH_COLOR = vec3(1.0, 0.66, 0.36);
const float MIN_LIGHT = 0.02;
const float NIGHT_SKY_LEVEL = 0.1;
const float SHADOW_TINT = 0.6;
const vec3 MOON_LIGHT = vec3(0.5, 0.6, 0.85) * 0.07;
const float MOON_DIRECT = 0.6;

vec3 toLinear(vec3 c) { return pow(max(c, vec3(0.0)), vec3(DISPLAY_GAMMA)); }
vec3 toDisplay(vec3 c) { return pow(clamp(c, 0.0, 1.0), vec3(1.0 / DISPLAY_GAMMA)); }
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

vec2 rayJitter(vec3 worldPos) {
    ivec3 texel = ivec3(floor((worldPos + rl_CameraPos.xyz) * RAY_TEXELS));
    uvec3 v = uvec3(texel) * uvec3(1664525u, 1013904223u, 2654435761u);
    uint h = v.x ^ (v.y >> 3) ^ (v.z << 5);
    h ^= h >> 16;
    h *= 0x7feb352du;
    h ^= h >> 15;
    h *= 0x846ca68bu;
    uint g = h * 0x9e3779b9u;
    return vec2(float(h >> 8), float(g >> 8)) / 16777216.0;
}

// The sky a ray that met nothing sees: the game's horizon colour, bluer overhead. No sun or moon in it: their reflection is lit.glsl's
// (the water's glint, a block's highlight), bright as the sun is; a disc here, in display values, could only be a dull white one.
#include "rain_ripples.glsl"

// How hard it rains, 0 to 1 (lit.glsl's rainLevel): the World tab's Rain and Storm, or on Game the game's own as it comes.
float rainNow() {
    int w = int(rl_Weather.z + 0.5);
    if (w >= 3) return 1.0;
    return w == 0 ? clamp(rl_Weather.x, 0.0, 1.0) : 0.0;
}

vec3 skyColor(vec3 dir) {
    vec3 horizon = toLinear(rl_Sky.rgb);
    return toDisplay(mix(horizon, horizon * vec3(0.55, 0.7, 1.0), clamp(dir.y, 0.0, 1.0)));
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
        light += sunHue() * share * seen * gate * sky * sqrt(nDotL);
    }
    float moon = (1.0 - sunWeight()) * MOON_DIRECT;
    if (moon > 0.0) light += MOON_LIGHT * smoothstep(-0.02, 0.15, -sun.y) * moon * sqrt(max(dot(h.normal, -sun), 0.0)) * gate * level * level;
    float block = clamp(h.light.x, 0.0, 1.0);
    light += TORCH_COLOR * 1.1 * block * block * opt_torch_light;
    vec3 color = toDisplay(albedo * light);
    return mix(color, skyColor(dir), smoothstep(REFLECT_REACH * 0.6, REFLECT_REACH, h.t));
}

// ---- under the water the camera is in (lit.glsl's medium, kept in step with it by hand) ----
const float UW_DEFAULT_FOG_END = 48.0;

float waterVisibility() {
    float gameEnd = rl_WaterColor.w > 0.0 ? rl_WaterColor.w : UW_DEFAULT_FOG_END;
    return clamp(mix(gameEnd, 64.0, 0.35) * mix(0.8, 1.5, opt_water_clarity), 16.0, 96.0);
}

// What a path of `distance` blocks through that water lets through.
vec3 waterTransmit(float distance) {
    float sigma = 3.0 / waterVisibility();
    vec3 shape = -log(clamp(toLinear(rl_WaterColor.rgb), 0.03, 1.0)) + 0.15;
    vec3 absorb = shape * (0.65 * sigma / dot(shape, vec3(0.2126, 0.7152, 0.0722)));
    vec3 scatter = vec3(0.8, 1.0, 1.25) * (0.35 * sigma / 0.975);
    return exp(-(absorb + scatter) * max(distance, 0.0));
}

// What a ray under the water meets (lit.glsl's underwaterTerrain, near enough): the sky's light given back the levels the water took from
// it, and all of it dimmed by the water above along the sun's bent way down. Linear.
vec3 litInWater(RlHit h, vec3 dir) {
    float depth = rl_Water.z > 0.0 ? max(rl_Water.y - h.position.y, 0.0) : 0.0;
    RlHit lifted = h;
    lifted.light.y = clamp(h.light.y + depth / 15.0, 0.0, 1.0);
    vec3 l = normalize(rl_SunDir.xyz);
    l = normalize(vec3(l.x, max(l.y, 0.05), l.z));
    vec3 down = -refract(-l, vec3(0.0, 1.0, 0.0), 1.0 / 1.333);
    return toLinear(litHit(lifted, dir)) * waterTransmit(depth / max(down.y, 0.05));
}

// What a ray that meets water's surface sees there: what the water mirrors (a ray traced off it, to what stands over it or the sky),
// more of it the more the ray grazes the water, and under that the water's own colour, deep, lit by the sky (MagicRT's rtWaterSurface).
vec3 waterSeen(RlHit h, vec3 dir) {
    float fresnel = 0.02 + 0.98 * pow(1.0 - clamp(-dir.y, 0.0, 1.0), 5.0);
    vec3 r = normalize(vec3(dir.x, max(-dir.y, 0.02), dir.z));
    RlHit m = rl_traceSurface(h.position + vec3(0.0, RAY_NORMAL_OFFSET + RAY_DISTANCE_OFFSET * h.t, 0.0), r, REFLECT_REACH, RL_SOLID);
    vec3 mirrored = toLinear(m.hit ? litHit(m, r) : skyColor(r));
    float level = clamp(h.light.y, 0.0, 1.0);
    vec3 deep = toLinear(h.color.rgb) * (skyTint() * level * level * dayLevel() * 0.45 + vec3(MIN_LIGHT));
    return toDisplay(mix(deep, mirrored, fresnel));
}

// What a ray sees: terrain, lit; water's surface; through glass and the sides of water; the sky past everything.
vec3 trace(vec3 origin, vec3 dir) {
    RlHit h = rl_traceSurface(origin, dir, REFLECT_REACH, RL_SOLID | RL_BLENDED);
    if (h.hit && h.blended) {
        if (h.normal.y > 0.5) return waterSeen(h, dir);
        float through = h.t + 0.02;
        h = rl_traceSurface(origin + dir * through, dir, REFLECT_REACH - through, RL_SOLID);
        if (h.hit) h.t += through;
    }
    return h.hit ? litHit(h, dir) : skyColor(dir);
}

vec3 axisNormal(vec3 n) {
    vec3 a = abs(n);
    if (max(a.x, max(a.y, a.z)) < 0.9) return n;  // off the axes (grass, flowers): its own, not flipping between two
    if (a.x >= a.y && a.x >= a.z) return vec3(sign(n.x), 0.0, 0.0);
    if (a.y >= a.z) return vec3(0.0, sign(n.y), 0.0);
    return vec3(0.0, 0.0, sign(n.z));
}

void main() {
    ivec2 p = rl_pixel();
    if (!rl_inside(p)) return;
    if (!rl_sceneReady()) {
        rl_write(p, vec4(0.0));
        return;
    }
    // Under water, the surface overhead seen from below (the translucent G-buffer's face faces the eye: down).
    if (rl_Water.x > 0.5 && rl_translucent(p) && rl_translucentUp(p) < -0.5) {
        if (opt_water_reflections <= 0.0) {
            rl_write(p, vec4(0.0));
            return;
        }
        vec3 surface = rl_translucentPos(p);
        vec3 dir = reflect(normalize(surface), vec3(0.0, -1.0, 0.0));
        dir.y = min(dir.y, -0.02);
        dir = normalize(dir);
        float lift = RAY_NORMAL_OFFSET + RAY_DISTANCE_OFFSET * length(surface);
        RlHit h = rl_traceSurface(surface - vec3(0.0, lift, 0.0), dir, min(REFLECT_REACH, 1.5 * waterVisibility()), RL_SOLID);
        if (!h.hit) {
            rl_write(p, vec4(0.0));
            return;
        }
        vec3 through = waterTransmit(h.t);
        float share = dot(through, vec3(0.2126, 0.7152, 0.0722));
        vec3 seen = litInWater(h, dir) * through / max(share, 1.0e-3);
        rl_write(p, vec4(toDisplay(seen) * share, share));
        return;
    }
    // Water: a translucent surface in front, facing up (the game writes no depth for it: its own place comes with the inputs).
    if (rl_translucent(p)) {
        if (rl_translucentUp(p) < 0.9 || opt_water_reflections <= 0.0) {
            rl_write(p, vec4(0.0));
            return;
        }
        vec3 surface = rl_translucentPos(p);
        // Still, but where it rains, rings where the drops land (lit.glsl bends its glint by the same).
        vec3 water = vec3(0.0, 1.0, 0.0);
        float rain = rainNow();
        if (rain > 0.0) {
            vec2 slope = rainRipples((surface + rl_CameraPos.xyz).xz, rl_CameraPos.w) * rain;
            water = normalize(vec3(slope.x, 1.0, slope.y));
        }
        vec3 dir = reflect(normalize(surface), water);
        dir.y = max(dir.y, 0.02);
        dir = normalize(dir);
        float lift = RAY_NORMAL_OFFSET + RAY_DISTANCE_OFFSET * length(surface);
        rl_write(p, vec4(trace(surface + vec3(0.0, lift, 0.0), dir), 1.0));
        return;
    }
    float depth = rl_depth(p);
    if (depth >= 1.0) {
        rl_write(p, vec4(0.0));
        return;
    }
    vec3 world = rl_worldPos(p);
    vec3 view = normalize(world);
    float offset = RAY_NORMAL_OFFSET + RAY_DISTANCE_OFFSET * length(world);
    // A puddle while the world is wet (rain_ripples.glsl, as lit.glsl finds it): still water on the ground, rippled by the rain, mirroring.
    float wet = clamp(rl_Weather.y, 0.0, 1.0) * opt_wetness;
    if (wet > 0.02 && opt_puddles > 0.0 && rl_covered(p)) {
        vec3 bent = rl_normal(p);
        vec3 axis = axisNormal(bent);
        vec2 anchored = (world + rl_CameraPos.xyz).xz;
        float puddle = puddleAmount(anchored, axis.y, rl_light(p).y, wet) * opt_puddles;
        if (puddle > 0.0) {
            vec2 slope = rainRipples(anchored, rl_CameraPos.w) * rainNow();
            vec3 water = normalize(mix(bent, normalize(vec3(slope.x, 1.0, slope.y)), puddle));
            vec3 dir = reflect(view, water);
            dir.y = max(dir.y, 0.02);
            rl_write(p, vec4(trace(world + axis * offset, normalize(dir)), 1.0));
            return;
        }
    }
    // A smooth block, with PBR on.
    vec2 material = rl_material(p);
    if (!rl_covered(p) || opt_pbr < 0.5 || material.x >= GLOSSY) {
        rl_write(p, vec4(0.0));
        return;
    }
    vec3 n = rl_normal(p);
    vec3 mirror = reflect(view, n);
    vec2 xi = rayJitter(world - axisNormal(n) * (0.5 / RAY_TEXELS));  // inside the block's own texel, not on the face between two
    float a = material.x * material.x;
    vec3 t = normalize(abs(mirror.y) < 0.99 ? cross(mirror, vec3(0.0, 1.0, 0.0)) : cross(mirror, vec3(1.0, 0.0, 0.0)));
    vec3 b = cross(mirror, t);
    float r = a * 1.2 * sqrt(xi.x);
    vec3 dir = normalize(mirror + (t * cos(xi.y * 6.2831853) + b * sin(xi.y * 6.2831853)) * r);
    if (dot(dir, n) <= 0.0) dir = mirror;
    rl_write(p, vec4(trace(world + axisNormal(n) * offset, dir), 1.0));
}
