#include "lib/sky.glsl"
#include "lib/water_medium.glsl"

const int SHAFT_SAMPLES = 24;
const float SHAFT_REACH = 0.9;
const float SHAFT_DECAY = 0.955;
const float SHAFT_GAIN = 0.35;
const float MOON_SHAFT_GAIN = 1.2;

vec3 cameraForward() {
    return -normalize(ml_InvView[2].xyz);
}

const int FLARE_GHOSTS = 5;
const float FLARE_GAIN = 0.09;

float lightMask(vec2 uv);

vec3 lensFlare(vec2 uv, vec2 source, float visibility) {
    float aspect = ml_Resolution.x / ml_Resolution.y;
    vec2 axis = vec2(0.5) - source;
    vec3 flare = vec3(0.0);
    for (int i = 0; i < FLARE_GHOSTS; i++) {
        float fi = float(i);
        vec2 ghost = source + axis * (0.45 + fi * 0.38);
        float radius = 0.025 + fract(fi * 0.618) * 0.05;
        float d = length((uv - ghost) * vec2(aspect, 1.0));
        vec3 tint = 0.5 + 0.5 * cos(6.2831853 * (fi * 0.17 + vec3(0.0, 0.33, 0.67)));
        flare += tint * (1.0 - smoothstep(radius * 0.55, radius, d)) * (0.35 + 0.65 * fract(fi * 0.37));
    }
    float ring = length((uv - (source + axis * 2.0)) * vec2(aspect, 1.0));
    flare += vec3(0.6, 0.75, 1.0) * smoothstep(0.03, 0.0, abs(ring - 0.28)) * 0.5;
    return flare * FLARE_GAIN * visibility * opt_lens_flare;
}

float sunVisibleAt(vec2 source) {
    float sum = 0.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) sum += lightMask(source + vec2(float(x), float(y)) * 0.006);
    }
    return sum / 9.0;
}

float lightMask(vec2 uv) {
    if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) return 0.0;
    if (!ml_isSky(texture(ml_SceneDepth, uv).r)) return 0.0;
    return 1.0 - texture(pass_cloud_acc, uv).a;
}

void main() {
    vec3 lightDir = keyLightDir();
    float facing = smoothstep(0.0, 0.5, dot(cameraForward(), lightDir));
    vec4 clip = ml_ViewProj * vec4(lightDir, 0.0);
    if (opt_sun_rays <= 0.0 || facing <= 0.0 || clip.w <= 0.0 || lightDir.y < -0.02 || cameraSubmerged() ||
        ml_inNether()) {
        fragColor = vec4(0.0);
        return;
    }
    vec2 source = clip.xy / clip.w * 0.5 + 0.5;
    vec2 stepUv = (source - vUv) * SHAFT_REACH / float(SHAFT_SAMPLES);
    vec2 uv = vUv + stepUv * ml_noise(gl_FragCoord.xy);
    float decay = 1.0;
    float sum = 0.0;
    for (int i = 0; i < SHAFT_SAMPLES; i++) {
        sum += lightMask(uv) * decay;
        decay *= SHAFT_DECAY;
        uv += stepUv;
    }
    vec3 light = sunIsKeyLight() ? sunHue() * sunShadowWeight() : moonLight() * MOON_SHAFT_GAIN;
    if (ml_inEnd()) light *= END_SHAFT_GAIN;
    float shafts = sum / float(SHAFT_SAMPLES) * SHAFT_GAIN * opt_sun_rays * facing;
    vec3 flare = vec3(0.0);
    if (sunIsKeyLight() && !ml_inEnd()) flare = lensFlare(vUv, source, sunVisibleAt(source) * facing) * sunRadiance();
    fragColor = vec4(light * shafts + flare, 1.0);
}
