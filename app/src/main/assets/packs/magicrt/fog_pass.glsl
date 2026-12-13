#include "lib/fog.glsl"
#include "lib/water_medium.glsl"

void main() {
    vec3 dir = viewRayWorld(vUv);
    if (cameraSubmerged()) {
        fragColor = vec4(underwaterInscatter(cameraWater(), dir), 1.0);
        return;
    }
    if (ml_inEnd()) {
        fragColor = vec4(endHaze(dir) + endHazeGlow(vUv), 1.0);
        return;
    }
    fragColor = vec4(fogLight(dir), 1.0);
}
