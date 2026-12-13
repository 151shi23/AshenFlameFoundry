#ifndef MAGICRT_WATER_COMMON
#define MAGICRT_WATER_COMMON

const int WAVE_COUNT = 6;
const float WAVE_TILE = 16.0;
const vec2 WAVE_DIRS[WAVE_COUNT] = vec2[WAVE_COUNT](vec2(3.0, 1.0), vec2(-2.0, 3.0), vec2(4.0, -3.0),
                                                    vec2(1.0, 6.0), vec2(-6.0, -2.0), vec2(7.0, 5.0));
const float WAVE_AMPS[WAVE_COUNT] = float[WAVE_COUNT](0.05, 0.04, 0.025, 0.018, 0.014, 0.009);

const int RIPPLE_LAYERS = 4;
const float RIPPLE_SIZE[RIPPLE_LAYERS] = float[RIPPLE_LAYERS](1.3, 2.6, 4.4, 7.2);
const float RIPPLE_WEIGHT[RIPPLE_LAYERS] = float[RIPPLE_LAYERS](0.10, 0.22, 0.38, 0.30);
const float RIPPLE_LEAN[RIPPLE_LAYERS] = float[RIPPLE_LAYERS](1.6, -1.6, 1.1, -1.4);
const vec2 RIPPLE_DRIFT[RIPPLE_LAYERS] = vec2[RIPPLE_LAYERS](vec2(0.45, -0.45), vec2(-0.3, -0.5), vec2(0.4, 0.1),
                                                             vec2(-0.2, 0.3));
const float RIPPLE_HEIGHT = 0.5;

float viewZ(float depth) {
    float ndc = depth * 2.0 - 1.0;
    return (ml_InvProj[2][2] * ndc + ml_InvProj[3][2]) / (ml_InvProj[2][3] * ndc + ml_InvProj[3][3]);
}

float waveStrengthAt(float distance) {
    return opt_wave_strength / (1.0 + distance * 0.006);
}

vec2 waterGradientAt(vec2 cell) {
    vec3 h = fract(cell.xyx * vec3(0.1031, 0.1030, 0.0973));
    h += dot(h, h.yzx + 33.33);
    return fract((h.xx + h.yz) * h.zy) * 2.0 - 1.0;
}

vec3 waterNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = p - i;
    vec2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    vec2 du = 30.0 * f * f * (f * (f - 2.0) + 1.0);
    vec2 ga = waterGradientAt(i);
    vec2 gb = waterGradientAt(i + vec2(1.0, 0.0));
    vec2 gc = waterGradientAt(i + vec2(0.0, 1.0));
    vec2 gd = waterGradientAt(i + vec2(1.0, 1.0));
    float va = dot(ga, f);
    float vb = dot(gb, f - vec2(1.0, 0.0));
    float vc = dot(gc, f - vec2(0.0, 1.0));
    float vd = dot(gd, f - vec2(1.0, 1.0));
    float k = va - vb - vc + vd;
    float value = va + u.x * (vb - va) + u.y * (vc - va) + u.x * u.y * k;
    vec2 slope = ga + u.x * (gb - ga) + u.y * (gc - ga) + u.x * u.y * (ga - gb - gc + gd) +
                 du * (u.yx * k + vec2(vb, vc) - va);
    return vec3(value, slope);
}

vec4 waveSampleFiltered(vec3 worldPos, float strength, out float variance) {
    vec2 p = (worldPos + ml_CameraPos).xz;
    float distance = length(worldPos);
    float grazing = max(abs(worldPos.y) / max(distance, 1.0e-3), 0.15);
    float footprint = distance * 2.0 / (ml_Proj[1][1] * ml_Resolution.y) / grazing;
    vec2 slope = vec2(0.0);
    float height = 0.0;
    variance = 0.0;
    for (int i = 0; i < RIPPLE_LAYERS; i++) {
        float size = RIPPLE_SIZE[i];
        float lean = RIPPLE_LEAN[i];
        float lambda = size / length(vec2(1.8, lean));
        float fade = 1.0 - smoothstep(0.3 * lambda, 1.0 * lambda, footprint);
        vec2 u = p / size + RIPPLE_DRIFT[i] * ml_Time;
        vec3 n = waterNoise(vec2(1.8 * u.x, 1.1 * u.y + lean * u.x));
        float w = RIPPLE_WEIGHT[i] * fade;
        slope += w * vec2(1.8 * n.y + lean * n.z, 1.1 * n.z) / size;
        height += w * n.x;
        float layerSlope = RIPPLE_WEIGHT[i] * 0.7 * length(vec2(1.8, lean)) / size * RIPPLE_HEIGHT * strength;
        float across = clamp(footprint / lambda, 0.0, 1.0) * fade;
        variance += layerSlope * layerSlope * ((1.0 - fade * fade) + across * across);
    }
    slope *= RIPPLE_HEIGHT * strength;
    return vec4(normalize(vec3(-slope.x, 1.0, -slope.y)), height * RIPPLE_HEIGHT * strength);
}

vec4 waveSample(vec3 worldPos, float strength) {
    float variance;
    return waveSampleFiltered(worldPos, strength, variance);
}

#endif
