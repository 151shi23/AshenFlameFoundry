#include "lib/sky.glsl"

const ivec2 CLOUD_PHASE[4] = ivec2[4](ivec2(0, 0), ivec2(1, 1), ivec2(1, 0), ivec2(0, 1));
const float FRESH_WEIGHT = 0.3;

vec2 previousUv(vec2 uv) {
    vec4 clip = ml_PrevViewProj * vec4(viewRayWorld(uv), 0.0);
    return clip.w > 0.0 ? clip.xy / clip.w * 0.5 + 0.5 : vec2(-1.0);
}

void main() {
    if (ml_inNether() || ml_inEnd()) {
        fragColor = vec4(0.0);
        return;
    }
    vec2 marchSize = vec2(textureSize(pass_clouds, 0));
    vec2 marchTexel = 1.0 / marchSize;
    vec2 q = vUv * marchSize;
    vec2 centreUv = (floor(q) + 0.5) * marchTexel;
    ivec2 quarter = ivec2(fract(q) * 2.0);
    vec4 sampled = texture(pass_clouds, centreUv);
    bool fresh = all(equal(quarter, CLOUD_PHASE[uint(ml_Frame) % 4u]));
    vec2 prev = previousUv(vUv);
    bool onScreen = all(greaterThanEqual(prev, vec2(0.0))) && all(lessThanEqual(prev, vec2(1.0)));
    if (ml_Frame == 0 || !onScreen) {
        fragColor = fresh ? sampled : texture(pass_clouds, vUv);
        return;
    }
    vec4 low = sampled;
    vec4 high = sampled;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec4 n = texture(pass_clouds, centreUv + vec2(float(x), float(y)) * marchTexel);
            low = min(low, n);
            high = max(high, n);
        }
    }
    vec4 history = clamp(texture(prev_cloud_acc, prev), low, high);
    fragColor = fresh ? mix(history, sampled, FRESH_WEIGHT) : history;
}
