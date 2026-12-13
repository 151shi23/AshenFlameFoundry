#ifndef MAGICRT_RAIN_RIPPLES
#define MAGICRT_RAIN_RIPPLES

// Rain on still water and on the ground: MagicRT's lib/rain_ripples.glsl, the same, kept in step by hand. For the fragment passes and the
// ray passes alike: no uniforms here, each pass gives its own time and the place in the world (camera-relative plus ml_CameraPos, or
// rl_CameraPos in a ray pass: the same session position), so what the rays trace off a puddle and what lit.glsl draws of it agree.

vec4 rippleHash(vec2 p) {
    vec4 p4 = fract(p.xyxy * vec4(0.1031, 0.1030, 0.0973, 0.1099));
    p4 += dot(p4, p4.wzxy + 33.33);
    return fract((p4.xxyz + p4.yzzw) * p4.zywx);
}

// Rings spreading from where drops land, a few at a time in each small patch of the surface, each lasting a moment: the slope they give the
// surface at `p` (blocks, along x and z) at `time` seconds, as much as a hard rain gives (scale it by how hard it rains).
vec2 rainRipples(vec2 p, float time) {
    vec2 slope = vec2(0.0);
    for (int layer = 0; layer < 2; layer++) {
        vec2 q = p * (layer == 0 ? 1.7 : 2.6) + float(layer) * vec2(7.7, 3.1);
        vec2 base = floor(q - 0.5);
        for (int i = 0; i < 4; i++) {
            vec2 cell = base + vec2(float(i & 1), float(i >> 1));
            vec4 h = rippleHash(cell + float(layer) * 19.3);
            float age = fract(time / (0.7 + 0.6 * h.z) + h.w);
            vec2 d = q - (cell + 0.15 + 0.7 * h.xy);
            float r = length(d);
            float front = r - age * 0.75;
            float fade = (1.0 - age) * (1.0 - age);
            slope += d / max(r, 1.0e-3) * sin(front * 38.0) * exp(-front * front * 90.0) * fade;
        }
    }
    return slope * 0.35;
}

float puddleNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = rippleHash(i).x;
    float b = rippleHash(i + vec2(1.0, 0.0)).x;
    float c = rippleHash(i + vec2(0.0, 1.0)).x;
    float d = rippleHash(i + vec2(1.0, 1.0)).x;
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

// How much of a surface at `p` (blocks, x and z) holds a puddle: what faces up (`up`, its block face's normal's y) and is open to the sky
// (`sky`, its sky light), in the dips of a slow noise over the world, more of them the wetter the world (`wetness`, 0 to 1). 0 to 1.
float puddleAmount(vec2 p, float up, float sky, float wetness) {
    if (up < 0.9 || wetness <= 0.02) return 0.0;
    float shape = puddleNoise(p * 0.16) * 0.65 + puddleNoise(p * 0.43 + 17.0) * 0.35;
    float level = 1.0 - 0.62 * wetness;
    return smoothstep(level, level + 0.07, shape) * smoothstep(0.9, 0.97, sky);
}

#endif
