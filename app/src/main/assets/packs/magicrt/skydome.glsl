#include "lib/sky.glsl"
#include "lib/aurora.glsl"

void main() {
    if (!proceduralSky() || ml_inNether()) {
        fragColor = vec4(0.0);
        return;
    }
    vec3 dir = viewRayWorld(vUv);
    if (ml_inEnd()) {
        fragColor = vec4(endSky(dir), 1.0);
        return;
    }
    fragColor = vec4(skyBase(dir) + aurora(dir), 1.0);
}
