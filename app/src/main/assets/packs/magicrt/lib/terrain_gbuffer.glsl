#ifndef MAGICRT_TERRAIN_GBUFFER
#define MAGICRT_TERRAIN_GBUFFER

const float FOLIAGE_SATURATION = 0.12;
const float DRAWN_AFTER_COPY_BIAS = 1.0e-6;
const float NO_COLOUR = 0.004;

struct TerrainSample {
    bool covered;
    bool lod;
    bool foliage;
    vec3 albedo;
    vec3 tint;
    vec3 normal;
    vec2 light;
    bool pbr;
    bool known;
    float emission;
    float rough;
    float metal;
};

bool drawnAfterCopy(vec2 uv) {
    return texture(ml_SceneDepth, uv).r + DRAWN_AFTER_COPY_BIAS < texture(ml_OpaqueDepth, uv).r;
}

bool foliageTint(vec3 tint) {
    return tint.g > tint.r && tint.g > tint.b && max(tint.r, max(tint.g, tint.b)) - min(tint.r, min(tint.g, tint.b)) > FOLIAGE_SATURATION;
}

TerrainSample readTerrain(vec2 uv, bool underWater) {
    TerrainSample t;
    vec4 normal = texture(ml_TerrainNormal, uv);
    vec4 colourTexel = texture(ml_TerrainColor, uv);
    vec3 colour = colourTexel.rgb;
    t.covered = opt_gbuffer_lighting > 0.5 && normal.a > 0.5 && (underWater || !drawnAfterCopy(uv)) &&
                max(colour.r, max(colour.g, colour.b)) > NO_COLOUR;
    t.albedo = toLinear(colour);
    vec4 tint = texture(ml_TerrainTint, uv);
    vec4 light = texture(ml_TerrainLight, uv);
    t.tint = tint.rgb;
    t.normal = normalize(normal.xyz * 2.0 - 1.0);
    t.light = light.xy;
    t.foliage = foliageTint(t.tint);
    t.lod = ml_isLodCoverage(normal.a);
    t.pbr = opt_pbr > 0.5 && !t.lod;
    t.known = t.pbr && light.a > 0.002;
    t.emission = t.known ? clamp((light.a * 255.0 - 1.0) / 254.0, 0.0, 1.0) : 0.0;
    t.rough = t.pbr ? tint.a : 1.0;
    t.metal = t.pbr ? colourTexel.a : 0.0;
    return t;
}

#endif
