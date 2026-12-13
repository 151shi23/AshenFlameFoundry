#ifndef MAGICRT_TRANSLUCENT_GBUFFER
#define MAGICRT_TRANSLUCENT_GBUFFER

const float WATER_TINT_SATURATION = 0.08;

struct TranslucentSample {
    bool covered;
    bool water;
    vec4 color;
    vec3 tint;
    vec3 normal;
    vec2 light;
    float depth;
};

bool translucentCovered(vec2 uv) {
    return texture(ml_TranslucentNormal, uv).a > 0.5;
}

bool waterTint(vec3 tint) {
    return max(tint.r, max(tint.g, tint.b)) - min(tint.r, min(tint.g, tint.b)) > WATER_TINT_SATURATION;
}

TranslucentSample readTranslucent(vec2 uv) {
    TranslucentSample t;
    vec4 normal = texture(ml_TranslucentNormal, uv);
    t.covered = normal.a > 0.5;
    t.color = texture(ml_TranslucentColor, uv);
    t.tint = texture(ml_TranslucentTint, uv).rgb;
    t.normal = normalize(normal.xyz * 2.0 - 1.0);
    t.light = texture(ml_TranslucentLight, uv).xy;
    t.depth = texture(ml_TranslucentDepth, uv).r;
    t.water = t.covered && opt_water > 0.5 && waterTint(t.tint);
    return t;
}

#endif
