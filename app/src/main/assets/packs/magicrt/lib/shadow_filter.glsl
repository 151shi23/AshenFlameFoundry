#ifndef MAGICRT_SHADOW_FILTER
#define MAGICRT_SHADOW_FILTER

const int SHADOW_TAPS = 8;
const float SHADOW_NORMAL_OFFSET = 0.6;
const float SHADOW_GRAZING_OFFSET = 1.2;
const float SHADOW_EDGE_FADE = 0.08;

float filteredShadow(vec3 worldPos, vec3 normal) {
    float facing = clamp(dot(normal, ml_SunDir), 0.0, 1.0);
    float offset = ml_ShadowTexelWorld * (SHADOW_NORMAL_OFFSET + SHADOW_GRAZING_OFFSET * (1.0 - facing));
    vec3 s = (ml_ShadowMatrix * vec4(worldPos + normal * offset, 1.0)).xyz * 0.5 + 0.5;
    vec2 edge = min(s.xy, 1.0 - s.xy);
    if (min(edge.x, edge.y) <= 0.0 || s.z >= 1.0) return 1.0;
    float spin = ml_noise(gl_FragCoord.xy) * 6.2831853;
    float lit = 0.0;
    for (int i = 0; i < SHADOW_TAPS; i++) {
        float fi = float(i);
        float a = fi * 2.3999632 + spin;
        vec2 o = vec2(cos(a), sin(a)) * sqrt((fi + 0.5) / float(SHADOW_TAPS)) * ml_ShadowTexel * opt_shadow_softness;
        lit += texture(ml_ShadowMap, vec3(s.xy + o, s.z));
    }
    return mix(1.0, lit / float(SHADOW_TAPS), smoothstep(0.0, SHADOW_EDGE_FADE, min(edge.x, edge.y)));
}

#endif
