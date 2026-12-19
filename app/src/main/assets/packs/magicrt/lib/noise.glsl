#ifndef MAGICRT_NOISE
#define MAGICRT_NOISE

float hash3(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float valueNoise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash3(i), hash3(i + vec3(1.0, 0.0, 0.0)), f.x),
                   mix(hash3(i + vec3(0.0, 1.0, 0.0)), hash3(i + vec3(1.0, 1.0, 0.0)), f.x), f.y),
               mix(mix(hash3(i + vec3(0.0, 0.0, 1.0)), hash3(i + vec3(1.0, 0.0, 1.0)), f.x),
                   mix(hash3(i + vec3(0.0, 1.0, 1.0)), hash3(i + vec3(1.0, 1.0, 1.0)), f.x), f.y), f.z);
}

vec3 hash33(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

float worley(vec3 p) {
    vec3 cell = floor(p);
    vec3 f = p - cell;
    vec3 low = step(0.5, f) - 1.0;
    float nearest = 1.0;
    for (int i = 0; i < 8; i++) {
        vec3 o = low + vec3(float(i & 1), float((i >> 1) & 1), float((i >> 2) & 1));
        vec3 d = o + hash33(cell + o) - f;
        nearest = min(nearest, dot(d, d));
    }
    return 1.0 - sqrt(nearest);
}

float fbm(vec3 p, int octaves) {
    float sum = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 5; i++) {
        if (i >= octaves) break;
        sum += valueNoise(p) * amplitude;
        p = p * 2.03 + vec3(17.1, 3.7, 9.2);
        amplitude *= 0.5;
    }
    return sum;
}

vec4 hash42(vec2 p) {
    vec4 p4 = fract(p.xyxy * vec4(0.1031, 0.1030, 0.0973, 0.1099));
    p4 += dot(p4, p4.wzxy + 33.33);
    return fract((p4.xxyz + p4.yzzw) * p4.zywx);
}

float worleySquared(vec3 p) {
    vec3 cell = floor(p);
    vec3 f = p - cell;
    vec3 low = step(0.5, f) - 1.0;
    float nearest = 1.0;
    for (int i = 0; i < 8; i++) {
        vec3 o = low + vec3(float(i & 1), float((i >> 1) & 1), float((i >> 2) & 1));
        vec3 d = o + hash33(cell + o) - f;
        nearest = min(nearest, dot(d, d));
    }
    return nearest;
}

#endif
