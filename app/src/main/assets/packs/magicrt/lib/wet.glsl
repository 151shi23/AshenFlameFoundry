#ifndef MAGICRT_WET
#define MAGICRT_WET

// Rain on the terrain (Bliss's look, our own take on it): what the sky reaches gets soaked, darker, the sky glancing off it; in the
// ground's dips stand puddles, still water rippled by the rain, mirroring the sky (and, with rays, the world: ray_mirror.glsl traces off
// them and surface_ssr.glsl lays it in). It comes with the rain and dries a while after (weather.glsl's wetLevel).
#include "lib/lighting.glsl"
#include "lib/rain_ripples.glsl"

const float WET_DARKEN = 0.68;     // a soaked surface's colour against its dry one
const float WET_SHEEN = 0.35;      // how much of the sky a soaked surface shows where it grazes (a puddle shows all of it)
const float PUDDLE_DARKEN = 0.75;  // the ground under a puddle's water, darker still

// How soaked a surface is: the world's wetness where the sky reaches it (`sky`, its sky light), more on what faces up (`up`, its block
// face's normal's y).
float surfaceDamp(float up, float sky) {
    return wetLevel() * opt_wetness * smoothstep(0.82, 0.96, sky) * mix(0.45, 1.0, smoothstep(-0.2, 0.8, up));
}

// How much of the surface at `worldPos` holds a puddle (rain_ripples.glsl's, anchored in the world as the ray passes anchor it).
float puddleAt(vec3 worldPos, float up, float sky) {
    return puddleAmount((worldPos + ml_CameraPos).xz, up, sky, wetLevel() * opt_wetness) * opt_puddles;
}

// A puddle's water, flat, rippled where the rain falls on it.
vec3 puddleNormal(vec3 worldPos) {
    vec2 s = rainRipples((worldPos + ml_CameraPos).xz, ml_Time) * rainLevel();
    return normalize(vec3(s.x, 1.0, s.y));
}

// The sky a wet surface shows along `dir`: MagicRT's, with its clouds over it where they are on the screen.
vec3 wetSky(vec3 dir) {
    vec3 plain = reflectionSky(dir);
    if (ml_inNether()) return plain;
    vec3 view = mat3(ml_View) * normalize(vec3(dir.x, max(dir.y, 0.02), dir.z));
    if (view.z > -0.02) return plain;
    vec2 uv = ml_project(view);
    vec2 edge = min(uv, 1.0 - uv);
    float seen = smoothstep(0.0, 0.08, min(edge.x, edge.y));
    if (seen <= 0.0) return plain;
    vec4 clouds = texture(pass_cloud_acc, uv);
    clouds.a = clamp(clouds.a, 0.0, 1.0);
    vec3 sky = proceduralSky() ? texture(pass_skydome, uv).rgb : plain;
    return mix(plain, sky * (1.0 - clouds.a) + clouds.rgb, seen);
}

// What the rain does to the terrain at `worldPos`: soaked, and puddled. `axis` its block face's normal, `normal` its own, `sky` its sky
// light.
vec3 applyWetness(vec3 c, vec3 worldPos, vec3 axis, vec3 normal, float sky, vec3 rayDir) {
    if (opt_wetness <= 0.0 || ml_inNether() || ml_inEnd()) return c;
    float damp = surfaceDamp(axis.y, sky);
    if (damp <= 0.0) return c;
    float puddle = puddleAt(worldPos, axis.y, sky);
    c *= mix(1.0, WET_DARKEN, damp) * mix(1.0, PUDDLE_DARKEN, puddle);
    vec3 n = puddle > 0.0 ? normalize(mix(normal, puddleNormal(worldPos), puddle)) : normal;
    float fresnel = schlick(0.02, dot(n, -rayDir));
    return mix(c, wetSky(reflect(rayDir, n)) * sky * sky, fresnel * mix(WET_SHEEN * damp, 1.0, puddle));
}

// Soaked only (what a reflection shows of the terrain).
vec3 soaked(vec3 c, vec3 normal, float sky) {
    if (opt_wetness <= 0.0 || ml_inNether() || ml_inEnd()) return c;
    return c * mix(1.0, WET_DARKEN, surfaceDamp(normal.y, sky));
}

#endif
