#include "lib/cloud_light.glsl"

const int MIN_STEPS = 8;
const int MAX_STEPS = 22;
const float STEP_TARGET = 9.0;
const float MAX_DISTANCE = 3200.0;
const float AERIAL = 0.00035;
const float DETAIL_DISTANCE = 700.0;
const float CIRRUS_OFFSET = 380.0;
const vec2 CIRRUS_STRETCH = vec2(0.0007, 0.0035);
const ivec2 CLOUD_PHASE[4] = ivec2[4](ivec2(0, 0), ivec2(1, 1), ivec2(1, 0), ivec2(0, 1));

float frameJitter() {
    return fract(ml_noise(gl_FragCoord.xy) + float(uint(ml_Frame) % 64u) * 0.618034);
}

vec2 shellRange(vec3 cam, vec3 dir) {
    float r = CLOUD_PLANET_RADIUS + cam.y;
    float b = r * dir.y;
    vec2 heights = vec2(cloudBase(), cloudTop());
    vec2 k = (cam.y - heights) * (2.0 * CLOUD_PLANET_RADIUS + cam.y + heights);
    vec2 root = sqrt(max(b * b - k, 0.0));
    return b > 0.0 ? -k / (b + root) : root - b;
}

vec3 shellPoint(vec3 cam, vec3 p) {
    vec3 o = vec3(p.x - cam.x, p.y + CLOUD_PLANET_RADIUS, p.z - cam.z);
    return vec3(p.x, length(o) - CLOUD_PLANET_RADIUS, p.z);
}

vec4 cirrus(vec3 dir, vec3 cam, vec3 light, vec3 ambient, float mu) {
    float amount = opt_cirrus * opt_cirrus;
    if (amount <= 0.0 || dir.y <= 0.0) return vec4(0.0);
    float t = (cloudTop() + CIRRUS_OFFSET - cam.y) / dir.y;
    if (t <= 0.0 || t > MAX_DISTANCE * 2.0) return vec4(0.0);
    vec2 p = cam.xz + dir.xz * t + cloudWind().xz * 1.6;
    vec2 streak = vec2(p.x * 0.6 + p.y * 0.8, p.y * 0.6 - p.x * 0.8) * CIRRUS_STRETCH;
    float density = remap01(fbm(vec3(streak, ml_Time * 0.003), 3), 1.0 - amount * 0.75, 1.0) * amount * 0.55;
    if (density <= 0.0) return vec4(0.0);
    vec3 rgb = (light * (0.6 + cloudPhase(mu, 1.0) * 6.0) * 0.5 + ambient) * density;
    return vec4(rgb, density) * exp(-t * AERIAL * 0.5);
}

vec4 cumulus(vec3 dir, vec3 cam, vec3 light, CloudAmbient ambient, float mu, vec3 lightDir) {
    vec2 range = shellRange(cam, dir);
    float tStart = max(range.x, 0.0);
    float tEnd = min(range.y, MAX_DISTANCE);
    if (tEnd <= tStart) return vec4(0.0, 0.0, 0.0, 1.0);
    int steps = int(clamp(ceil((tEnd - tStart) / STEP_TARGET), float(MIN_STEPS), float(MAX_STEPS)));
    float stepLength = (tEnd - tStart) / float(steps);
    float t = tStart + stepLength * frameJitter();
    float coverage = cloudCoverageNear(cam + dir * (tStart + tEnd) * 0.5);
    if (coverage <= 0.01) return vec4(0.0, 0.0, 0.0, 1.0);
    float fill = cloudFillAmount(coverage);
    float densityScale = cloudDensityScale() * opt_cloud_density;
    vec3 wind = cloudWind();
    vec3 scattered = vec3(0.0);
    float transmittance = 1.0;
    for (int i = 0; i < MAX_STEPS; i++) {
        if (i >= steps) break;
        vec3 p = shellPoint(cam, cam + dir * t);
        vec3 q = p + wind;
        float y = p.y - cloudBase();
        CloudCell c = cloudCellAt(q.xz, y, coverage);
        float detail = clamp(2.0 - t / DETAIL_DISTANCE, 0.0, 1.0);
        float density = cloudCellDensity(c, q, y, detail);
        if (fill > 0.0) density = max(density, cloudFillDensity(q, y, coverage) * fill);
        density *= densityScale;
        if (density > 0.002) {
            float optical = opticalToLight(c, q, y, lightDir, coverage, densityScale);
            vec3 lit = light * multiScatter(optical, mu) + mix(ambient.ground, ambient.top, cloudSkyVisibility(c, y));
            float absorbed = 1.0 - exp(-density * CLOUD_EXTINCTION * stepLength);
            scattered += transmittance * absorbed * lit;
            transmittance *= 1.0 - absorbed;
            if (transmittance < 0.02) break;
        }
        t += stepLength;
    }
    float aerial = exp(-tStart * AERIAL);
    return vec4(scattered * aerial, mix(1.0, transmittance, aerial));
}

bool skyUnderTexel(vec2 uv) {
    vec2 h = ml_TexelSize * 0.5;
    return ml_isSky(texture(ml_SceneDepth, uv).r) || ml_isSky(texture(ml_SceneDepth, uv + vec2(-h.x, -h.y)).r) ||
           ml_isSky(texture(ml_SceneDepth, uv + vec2(h.x, -h.y)).r) ||
           ml_isSky(texture(ml_SceneDepth, uv + vec2(-h.x, h.y)).r) || ml_isSky(texture(ml_SceneDepth, uv + h).r);
}

void main() {
    vec2 uv = vUv + (vec2(CLOUD_PHASE[uint(ml_Frame) % 4u]) - 0.5) * 0.5 * ml_TexelSize;
    vec3 dir = viewRayWorld(uv);
    bool submerged = opt_water > 0.5 && ml_Water.x > 0.5;
    if (opt_clouds < 0.5 || ml_inNether() || ml_inEnd() || submerged || dir.y < -0.02 || !skyUnderTexel(vUv)) {
        fragColor = vec4(0.0);
        return;
    }
    vec3 cam = ml_CameraPos;
    vec3 lightDir = keyLightDir();
    vec3 light = cloudKeyLight();
    CloudAmbient ambient = cloudAmbient();
    float mu = dot(dir, lightDir);
    vec4 low = cumulus(dir, cam, light, ambient, mu, lightDir);
    vec4 high = cirrus(dir, cam, light, ambient.top, mu);
    vec3 rgb = low.rgb + low.a * high.rgb;
    float alpha = 1.0 - low.a * (1.0 - high.a);
    float horizon = smoothstep(-0.02, 0.03, dir.y);
    fragColor = vec4(rgb * horizon, alpha * horizon);
}
