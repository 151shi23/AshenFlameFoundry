#ifndef MAGICRT_BLOCK_GLOW
#define MAGICRT_BLOCK_GLOW

float blockGlowAround(vec2 uv, float radius, int taps) {
    float aspect = ml_Resolution.x / ml_Resolution.y;
    float b = ml_textureBilinear(ml_TerrainLight, uv).r;
    float sum = b * b * b;
    float turn = 6.2831853 / float(taps);
    for (int i = 0; i < taps; i++) {
        float a = float(i) * turn + 0.4;
        float r = radius * ((i & 1) == 0 ? 0.45 : 1.0);
        vec2 p = clamp(uv + vec2(cos(a) / aspect, sin(a)) * r, 0.0, 1.0);
        b = ml_textureBilinear(ml_TerrainLight, p).r;
        sum += b * b * b;
    }
    return sum / float(taps + 1);
}

#endif
