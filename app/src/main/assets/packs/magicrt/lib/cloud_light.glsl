#ifndef MAGICRT_CLOUD_LIGHT
#define MAGICRT_CLOUD_LIGHT

#include "lib/cloud_shape.glsl"
#include "lib/sky.glsl"

const float CLOUD_EXTINCTION = 0.16;
const float CLOUD_LIGHT_ABSORB = 1.6;
const vec2 CLOUD_LIGHT_NEAR = vec2(3.0, 10.0);
const vec2 CLOUD_LIGHT_LENGTH = vec2(6.5, 9.5);
const float CLOUD_SUN_GAIN = 1.35;
const float CLOUD_MOON_GAIN = 1.1;
const float CLOUD_SKY_FALLOFF = 0.045;

float henyeyGreenstein(float mu, float g) {
    float g2 = g * g;
    return (1.0 - g2) / (12.566371 * pow(max(1.0 + g2 - 2.0 * g * mu, 1.0e-3), 1.5));
}

float cloudPhase(float mu, float spread) {
    return mix(henyeyGreenstein(mu, 0.8 * spread), henyeyGreenstein(mu, -0.3 * spread), 0.25);
}

float cloudExitDistance(CloudCell c, float y, vec3 dir) {
    vec3 s = vec3(1.0 / max(c.radius, 1.0), 1.0 / max(c.height, 1.0), 1.0 / max(c.radius, 1.0));
    vec3 o = vec3(c.offset.x, y, c.offset.y) * s;
    vec3 d = dir * s;
    float a = dot(d, d);
    float b = dot(o, d);
    float k = dot(o, o) - 1.0;
    float t = (-b + sqrt(max(b * b - a * k, 0.0))) / a;
    if (dir.y < 0.0) t = min(t, y / -dir.y);
    return max(t, 0.0);
}

float opticalToLight(CloudCell c, vec3 q, float y, vec3 lightDir, float coverage, float densityScale) {
    float optical = 0.0;
    float fill = cloudFillAmount(coverage);
    if (c.distance > -CLOUD_LIGHT_NEAR.y) {
        for (int i = 0; i < 2; i++) {
            vec3 move = lightDir * CLOUD_LIGHT_NEAR[i];
            CloudCell n = cloudCellMoved(c, move, y);
            optical += cloudCellDensity(n, q + move, y + move.y, 0.0) * CLOUD_LIGHT_LENGTH[i];
        }
        if (c.distance > 0.0) {
            optical += max(cloudExitDistance(c, y, lightDir) - (CLOUD_LIGHT_LENGTH.x + CLOUD_LIGHT_LENGTH.y), 0.0);
        }
    }
    if (fill > 0.0) {
        float layerTop = opt_cloud_thickness * (0.25 + 0.55 * coverage);
        optical = max(optical, fill * 0.5 * max(layerTop - y, 0.0) / max(lightDir.y, 0.15));
    }
    return optical * densityScale * CLOUD_EXTINCTION * CLOUD_LIGHT_ABSORB;
}

float multiScatter(float optical, float mu) {
    float sum = 0.0;
    float a = 1.0;
    float b = 1.0;
    float c = 1.0;
    for (int i = 0; i < 3; i++) {
        sum += b * cloudPhase(mu, c) * exp(-optical * a);
        a *= 0.5;
        b *= 0.5;
        c *= 0.5;
    }
    return sum * 12.566371;
}

float cloudSkyVisibility(CloudCell c, float y) {
    if (c.radius <= 0.5) return 1.0;
    float top = c.height * sqrt(clamp(1.0 - dot(c.offset, c.offset) / (c.radius * c.radius), 0.0, 1.0));
    return exp(-max(top - y, 0.0) * CLOUD_SKY_FALLOFF);
}

vec3 cloudKeyLight() {
    vec3 direct = sunIsKeyLight() ? sunRadiance() * CLOUD_SUN_GAIN : moonLight() * CLOUD_MOON_GAIN;
    return direct * cloudAlbedo();
}

struct CloudAmbient {
    vec3 top;
    vec3 ground;
};

CloudAmbient cloudAmbient() {
    SkyTone tone = skyTone();
    vec3 top = mix(tone.zenith, tone.horizon, 0.3) * cloudAlbedo();
    vec3 ground = (tone.horizon * 0.42 + tone.zenith * 0.12 + sunRadiance() * max(ml_SunDir.y, 0.0) * 0.06) * cloudAlbedo();
    return CloudAmbient(top, ground);
}

#endif
