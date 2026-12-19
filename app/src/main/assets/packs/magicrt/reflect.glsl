#include "lib/translucent_gbuffer.glsl"
#include "lib/water_common.glsl"
#include "lib/planar_reflection.glsl"
#include "lib/water_medium.glsl"

const float REFLECTION_RIPPLE = 0.5;

void main() {
    fragColor = vec4(0.0);
    if (!ml_reflectionActive() || opt_water < 0.5 || !translucentCovered(vUv) || !waterTint(texture(ml_TranslucentTint, vUv).rgb)) return;
    vec3 viewPos = ml_viewPos(vUv, texture(ml_TranslucentDepth, vUv).r);
    vec3 flatNormal = normalize(texture(ml_TranslucentNormal, vUv).xyz * 2.0 - 1.0);
    vec3 worldPos = (ml_InvView * vec4(viewPos, 1.0)).xyz;
    float slopeVariance = 0.0;
    vec3 normal = flatNormal.y > 0.9 ? waveSampleFiltered(worldPos, waveStrengthAt(length(viewPos)) * REFLECTION_RIPPLE, slopeVariance).xyz : flatNormal;
    fragColor = planarReflection(vUv, worldPos, flatNormal, normal, viewPos);
}
