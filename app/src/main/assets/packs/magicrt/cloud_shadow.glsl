#include "lib/cloud_light.glsl"

const float SHADOW_DENSITY = 0.06;
const float MIN_SUN_HEIGHT = 0.05;
const float SHADOW_HEIGHT = 0.2;

void main() {
    float depth = texture(ml_SceneDepth, vUv).r;
    if (opt_clouds < 0.5 || opt_cloud_shadows <= 0.0 || ml_inNether() || ml_inEnd() || ml_isSky(depth) ||
        ml_SunDir.y < MIN_SUN_HEIGHT) {
        fragColor = vec4(1.0);
        return;
    }
    vec3 world = ml_worldPos(vUv, depth) + ml_CameraPos;
    float t = (cloudBase() + opt_cloud_thickness * SHADOW_HEIGHT - world.y) / ml_SunDir.y;
    if (t <= 0.0) {
        fragColor = vec4(1.0);
        return;
    }
    vec3 cloudPoint = world + ml_SunDir * t;
    float coverage = cloudCoverageNear(cloudPoint);
    vec3 q = cloudPoint + cloudWind();
    float y = cloudPoint.y - cloudBase();
    CloudCell c = cloudCellAt(q.xz, y, coverage);
    float density = cloudCellDensity(c, q, y, 0.0);
    float path = density > 0.0 ? cloudExitDistance(c, y, ml_SunDir) + cloudExitDistance(c, y, -ml_SunDir) : 0.0;
    float optical = density * path;
    float fill = cloudFillAmount(coverage);
    if (fill > 0.0) optical = max(optical, cloudFillDensity(q, y, coverage) * fill * opt_cloud_thickness);
    float light = exp(-optical * cloudDensityScale() * opt_cloud_density * SHADOW_DENSITY);
    fragColor = vec4(vec3(mix(1.0, light, opt_cloud_shadows)), 1.0);
}
