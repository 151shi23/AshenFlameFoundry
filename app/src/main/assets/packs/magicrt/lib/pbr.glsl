#ifndef MAGICRT_PBR
#define MAGICRT_PBR

const float PBR_DIELECTRIC_F0 = 0.04;
const float PBR_MIN_ALPHA = 0.015;
const float PBR_RELIEF = 1.1;
const float PBR_BLOCK_TILT = 0.7;
const float PBR_ROUGH_SHARE = 0.3;
const float PBR_ENV_SATURATION = 0.35;
const float PBR_ENV_GROUND = 0.6;
const float PBR_ENV_FLOOR = 0.7;
const float PBR_SPEC_MAX = 6.0;
const vec3 PBR_RELIEF_DIR = vec3(0.37, 0.74, 0.56);

float pbrSpecularShare(float rough, float metal) {
    return mix(PBR_ROUGH_SHARE, 1.0, max(metal, 1.0 - rough));
}

vec3 pbrSpecularTint(vec3 albedo, float rough, float metal) {
    vec3 hue = albedo / max(max(albedo.r, max(albedo.g, albedo.b)), 1.0e-3);
    return mix(vec3(1.0), hue, clamp((rough - 0.3) / 0.4, 0.0, 1.0) * (1.0 - metal));
}

float pbrAlpha(float rough) {
    return max(rough * rough, PBR_MIN_ALPHA);
}

vec3 pbrF0(vec3 albedo, float metal) {
    return mix(vec3(PBR_DIELECTRIC_F0), albedo, metal);
}

vec3 pbrAxisNormal(vec3 n) {
    vec3 a = abs(n);
    if (a.x >= a.y && a.x >= a.z) return vec3(sign(n.x), 0.0, 0.0);
    if (a.y >= a.z) return vec3(0.0, sign(n.y), 0.0);
    return vec3(0.0, 0.0, sign(n.z));
}

vec3 pbrBlockPull(vec3 worldPos, float block, vec3 geo) {
    vec3 dx = dFdx(worldPos);
    vec3 dy = dFdy(worldPos);
    float bx = dFdx(block);
    float by = dFdy(block);
    vec3 r1 = cross(dy, geo);
    vec3 r2 = cross(geo, dx);
    float det = dot(dx, r1);
    if (abs(det) < 1.0e-7) return vec3(0.0);
    vec3 g = (r1 * bx + r2 * by) / det;
    float size = length(g);
    if (size < 1.0e-4) return vec3(0.0);
    return g / size * min(size * 15.0 * PBR_BLOCK_TILT, PBR_BLOCK_TILT);
}

vec3 pbrFresnel(vec3 f0, float cosTheta) {
    float m = 1.0 - clamp(cosTheta, 0.0, 1.0);
    float m2 = m * m;
    return f0 + (vec3(1.0) - f0) * m2 * m2 * m;
}

vec3 pbrLobe(vec3 n, vec3 v, vec3 l, vec3 f0, float rough) {
    float nDotL = dot(n, l);
    if (nDotL <= 0.0) return vec3(0.0);
    vec3 h = normalize(l + v);
    float nDotV = max(dot(n, v), 0.04);
    float nDotH = clamp(dot(n, h), 0.0, 1.0);
    float a = pbrAlpha(rough);
    float a2 = a * a;
    float d = nDotH * nDotH * (a2 - 1.0) + 1.0;
    float distribution = a2 / (3.1415927 * d * d);
    float visibility = 0.5 / max(nDotL * (nDotV * (1.0 - a) + a) + nDotV * (nDotL * (1.0 - a) + a), 1.0e-4);
    return pbrFresnel(f0, dot(h, v)) * min(distribution * visibility, PBR_SPEC_MAX) * nDotL;
}

vec3 pbrEnvBrdf(vec3 f0, float rough, float nDotV) {
    vec4 r = rough * vec4(-1.0, -0.0275, -0.572, 0.022) + vec4(1.0, 0.0425, 1.04, -0.04);
    float a004 = min(r.x * r.x, pow(2.0, -9.28 * nDotV)) * r.x + r.y;
    float bias = -1.04 * a004 + r.z;
    float scale = 1.04 * a004 + r.w;
    return f0 * bias + vec3(scale);
}

#endif
