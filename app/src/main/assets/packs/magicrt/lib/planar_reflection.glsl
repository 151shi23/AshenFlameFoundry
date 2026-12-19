#ifndef MAGICRT_PLANAR_REFLECTION
#define MAGICRT_PLANAR_REFLECTION

#include "lib/terrain_gbuffer.glsl"
#include "lib/terrain_light.glsl"
#include "lib/lighting.glsl"
#include "lib/fog.glsl"
#include "lib/wet.glsl"

const float PLANAR_HEIGHT_TOLERANCE = 0.3;
const float PLANAR_SKY_LEG = 512.0;
const float PLANAR_EDGE_FADE = 0.04;
const int PLANAR_ITERATIONS = 2;
const vec2 PLANAR_MAX_BEND = vec2(0.012, 0.045);

bool planarUsable(vec3 worldPos, vec3 flatNormal) {
    return ml_reflectionActive() && flatNormal.y > 0.9 && abs(worldPos.y - ml_ReflectionPlane.x) < PLANAR_HEIGHT_TOLERANCE;
}

struct PlanarHit {
    bool hit;
    vec2 reflectionUv;
    vec3 hitPos;
    vec3 imagePos;
};

PlanarHit planarSample(vec2 reflectionUv) {
    PlanarHit h;
    h.reflectionUv = reflectionUv;
    float depth = texture(ml_ReflectionDepth, reflectionUv).r;
    h.hit = depth < 1.0 && texture(ml_ReflectionNormal, reflectionUv).a > 0.5;
    h.hitPos = h.hit ? ml_reflectedPoint(reflectionUv, depth) : vec3(0.0);
    h.imagePos = (ml_InvView * vec4(ml_viewPos(ml_reflectionMainUv(reflectionUv), depth), 1.0)).xyz;
    return h;
}

PlanarHit planarTrace(vec2 uv, vec3 worldPos, vec3 reflectedDir) {
    vec3 imageDir = vec3(reflectedDir.x, -max(reflectedDir.y, 1.0e-3), reflectedDir.z);
    PlanarHit h = planarSample(ml_reflectionUv(uv));
    for (int i = 0; i < PLANAR_ITERATIONS; i++) {
        float leg = h.hit ? length(h.hitPos - worldPos) : PLANAR_SKY_LEG;
        vec4 clip = ml_ViewProj * vec4(worldPos + imageDir * leg, 1.0);
        vec2 mainUv = clip.w > 0.0 ? clip.xy / clip.w * 0.5 + 0.5 : uv;
        mainUv = uv + clamp(mainUv - uv, -PLANAR_MAX_BEND, PLANAR_MAX_BEND);
        h = planarSample(ml_reflectionUv(mainUv));
    }
    return h;
}

TerrainSample readReflection(vec2 reflectionUv) {
    TerrainSample t;
    vec4 normal = texture(ml_ReflectionNormal, reflectionUv);
    t.covered = normal.a > 0.5;
    float coverage = max(ml_textureBilinear(ml_ReflectionNormal, reflectionUv).a, 1.0e-3);
    t.albedo = toLinear(ml_textureBilinear(ml_ReflectionColor, reflectionUv).rgb / coverage);
    t.tint = ml_textureBilinear(ml_ReflectionTint, reflectionUv).rgb / coverage;
    t.normal = normalize(normal.xyz * 2.0 - 1.0);
    t.light = ml_textureBilinear(ml_ReflectionLight, reflectionUv).xy / coverage;
    t.foliage = foliageTint(t.tint);
    t.pbr = false;
    t.known = false;
    t.emission = 0.0;
    t.rough = 1.0;
    t.metal = 0.0;
    t.lod = false;
    return t;
}

vec3 shadePlanar(PlanarHit h, vec3 waterViewPos, vec3 reflectedDir) {
    TerrainSample t = readReflection(h.reflectionUv);
    float visibility = sunShadowWeight() > 0.0 && ml_ShadowTexel > 0.0 ? sunVisibility(h.hitPos, t.normal) : 1.0;
    vec3 color = shadeLitTerrain(t, 1.0, visibility);
    color = soaked(color, t.normal, t.light.y);
    vec3 imageView = (ml_View * vec4(h.imagePos, 1.0)).xyz;
    float waterFog = fogAmount(waterViewPos);
    float pathFog = fogAmount(imageView);
    float extra = clamp(1.0 - (1.0 - pathFog) / max(1.0 - waterFog, 1.0e-3), 0.0, 1.0);
    color = mix(color, fogLight(reflectedDir), extra);
    if (ml_TerrainDistance > 0.0) {
        float distance = length(h.imagePos);
        float f = gameFogAmount(imageView);
        float k = opt_clear_game_fog;
        float kept = f * (1.0 - k) / max(1.0 - f * k, 1.0e-3);
        kept *= smoothstep(ml_TerrainDistance * 0.8, ml_TerrainDistance, distance);
        color = mix(color, toLinear(ml_FogColor.rgb), clamp(kept, 0.0, 1.0));
    }
    return color;
}

float planarConfidence(PlanarHit h) {
    if (!h.hit) return 0.0;
    vec2 edge = min(h.reflectionUv, 1.0 - h.reflectionUv);
    float fade = smoothstep(0.0, PLANAR_EDGE_FADE, min(edge.x, edge.y));
    fade *= clamp(ml_textureBilinear(ml_ReflectionNormal, h.reflectionUv).a * 1.25, 0.0, 1.0);
    float reach = ml_ReflectionParams.y;
    if (reach > 0.0) fade *= 1.0 - smoothstep(reach * 0.7, reach, length(h.hitPos));
    return fade;
}

vec4 planarReflection(vec2 uv, vec3 worldPos, vec3 flatNormal, vec3 normal, vec3 viewPos) {
    if (!planarUsable(worldPos, flatNormal)) return vec4(0.0);
    vec3 worldRay = reflect(normalize(worldPos), normal);
    PlanarHit planar = planarTrace(uv, worldPos, worldRay);
    float c = planarConfidence(planar);
    if (c <= 0.0) return vec4(0.0);
    return vec4(shadePlanar(planar, viewPos, worldRay) * c, c);
}

#endif
