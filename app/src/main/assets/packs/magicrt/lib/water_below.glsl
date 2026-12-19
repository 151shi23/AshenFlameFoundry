#ifndef MAGICRT_WATER_BELOW
#define MAGICRT_WATER_BELOW

#include "lib/water_medium.glsl"
#include "lib/water_shade.glsl"

// Water bends blue a little more than red, so Snell's window is a little smaller in blue than in red and its rim, where the window gives
// way to the mirror, shows the colours apart. Here about three times real water's spread, so the rim reads at a phone's pixels.
const vec3 WINDOW_IOR = vec3(WATER_IOR - 0.012, WATER_IOR, WATER_IOR + 0.012);

// How much of each colour the underside mirrors along `v`: all of it past the window's rim (total internal reflection), Schlick's inside.
vec3 windowFresnel(vec3 v, vec3 normal) {
    vec3 r = refract(v, normal, WINDOW_IOR.r);
    vec3 g = refract(v, normal, WINDOW_IOR.g);
    vec3 b = refract(v, normal, WINDOW_IOR.b);
    return vec3(dot(r, r) < 1.0e-6 ? 1.0 : schlick(UW_F0, dot(r, -normal)), dot(g, g) < 1.0e-6 ? 1.0 : schlick(UW_F0, dot(g, -normal)),
                dot(b, b) < 1.0e-6 ? 1.0 : schlick(UW_F0, dot(b, -normal)));
}

// The surface overhead seen from under the water (VanillaRT's). What its underside mirrors: the water's own light, and with rays what of
// the water under it the rays met (ray_mirror through the water pass, premultiplied: all of it outside Snell's window, where no light
// leaves the water). What comes in through the window: with rays, what the ray bent out through it met in the air, lit, or the sky where
// it met nothing (ray_refract); otherwise what is straight behind the surface. The rim between them in the colours apart.
vec3 shadeFromBelow(vec3 worldPos, vec3 normal, vec2 uv, bool sky) {
    WaterMedium m = cameraWater();
    vec3 v = worldPos / max(length(worldPos), 1.0e-4);
    vec3 mirror = underwaterInscatter(m, reflect(v, normal));
    vec4 traced = sampleWaterReflection(uv);
    mirror = traced.rgb + mirror * (1.0 - clamp(traced.a, 0.0, 1.0));
    vec3 fresnel = windowFresnel(v, normal);
    if (min(fresnel.r, min(fresnel.g, fresnel.b)) >= 1.0) return mirror;
    // The way out: green's, or at the rim, where green is already mirrored, red's.
    vec3 toAir = refract(v, normal, WATER_IOR);
    if (dot(toAir, toAir) < 1.0e-6) toAir = refract(v, normal, WINDOW_IOR.r);
    vec3 d = normalize(vec3(toAir.x, max(toAir.y, 0.02), toAir.z));
    // MagicRT's sky that way; without it the game's, as drawn behind the surface here when it is sky (it is smooth), its fog colour if not.
    vec3 skyThere = proceduralSky() ? skyColor(d, true) : sky ? texture(pass_opaque, uv).rgb : reflectionSky(d);
    vec4 window = tracedWindow(uv);
    vec3 above;
    if (window.a >= 0.0) above = window.rgb + skyThere * (1.0 - window.a);
    else above = sky ? skyThere : texture(pass_opaque, uv).rgb;
    return mix(above, mirror, fresnel);
}

vec3 belowNormal(vec3 worldPos) {
    return -waveSample(worldPos, opt_wave_strength / (1.0 + length(worldPos) * 0.15)).xyz;
}

#endif
