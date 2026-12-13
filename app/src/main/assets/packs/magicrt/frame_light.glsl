#define MAGICRT_COMPUTE_LIGHT
#include "lib/time.glsl"
#include "lib/end.glsl"

vec3 endLightValue(int index) {
    if (index == LIGHT_SUN_HUE || index == LIGHT_SUN_RAW || index == LIGHT_SUN_RADIANCE) return END_LIGHT_HUE;
    if (index == LIGHT_ZENITH || index == LIGHT_SKY_UP) return END_ZENITH;
    if (index == LIGHT_HORIZON) return END_HORIZON;
    if (index == LIGHT_AMBIENT) return END_AMBIENT_SKY * END_AMBIENT;
    return vec3(0.0);
}

vec3 lightValue(int index) {
    if (ml_inEnd()) return endLightValue(index);
    if (index == LIGHT_SUN_HUE) return sunHue();
    if (index == LIGHT_SUN_RADIANCE) return sunRadiance();
    if (index == LIGHT_ZENITH) return skyTone().zenith;
    if (index == LIGHT_HORIZON) return skyTone().horizon;
    if (index == LIGHT_AMBIENT) return ambientLight();
    if (index == LIGHT_SUN_RAW) return sunLightRaw();
    if (index == LIGHT_SKY_UP) return skyUp();
    return moonLight();
}

void main() {
    fragColor = vec4(lightValue(int(gl_FragCoord.x)), 1.0);
}
