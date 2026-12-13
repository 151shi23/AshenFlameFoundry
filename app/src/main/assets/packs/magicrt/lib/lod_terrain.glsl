#ifndef MAGICRT_LOD_TERRAIN
#define MAGICRT_LOD_TERRAIN

#include "lib/terrain_gbuffer.glsl"

float lodAo(TerrainSample t, float ao) {
    return t.lod ? 1.0 : ao;
}

float lodGbufferWeight(TerrainSample t, float weight) {
    return t.lod ? 1.0 : weight;
}

#endif
