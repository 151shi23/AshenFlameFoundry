#ifndef MAGICRT_ATMOSPHERE
#define MAGICRT_ATMOSPHERE

const vec3 ATMO_RAYLEIGH = vec3(0.035, 0.080, 0.200);
const float ATMO_MIE = 0.060;
const float ATMO_MIE_SKY = 0.006;
const vec3 ATMO_OZONE = vec3(0.010, 0.030, 0.001);
const float ATMO_RAYLEIGH_RATIO = 795.0;
const float ATMO_MIE_RATIO = 5300.0;
const float ATMO_MIE_G = 0.76;
const float ATMO_SKY_SCALE = 48.0;
const float ATMO_MOON_SCALE = 0.12;
const float ATMO_TWILIGHT = 0.18;
const float ATMO_EXPOSURE = 1.4;
const float ATMO_HUE_KEEP = 0.6;
const vec3 ATMO_NIGHT = vec3(0.0009, 0.0015, 0.0036);

float atmoChapman(float sinElevation, float earthOverScaleHeight) {
    float y = max(sinElevation, 0.0);
    float r = earthOverScaleHeight;
    return sqrt(r * r * y * y + 2.0 * r + 1.0) - r * y;
}

vec3 atmoTransmittance(float sinElevation) {
    float rayleighPath = atmoChapman(sinElevation, ATMO_RAYLEIGH_RATIO);
    float miePath = atmoChapman(sinElevation, ATMO_MIE_RATIO);
    return exp(-(ATMO_RAYLEIGH + ATMO_OZONE) * rayleighPath - ATMO_MIE * miePath);
}

float atmoRayleighPhase(float mu) {
    return 0.0596831 * (1.0 + mu * mu);
}

float atmoMiePhase(float mu, float g) {
    float g2 = g * g;
    return 0.0795775 * (1.0 - g2) / pow(max(1.0 + g2 - 2.0 * g * mu, 1.0e-4), 1.5);
}

vec3 atmoSunLight(vec3 sunDir) {
    return atmoTransmittance(sunDir.y) * smoothstep(-0.04, 0.02, sunDir.y);
}

vec3 atmoScatter(vec3 dir, vec3 lightDir, float illuminance) {
    float viewY = clamp(dir.y, 0.0, 1.0);
    float mu = dot(dir, lightDir);
    vec3 rayleighDepth = ATMO_RAYLEIGH * opt_rayleigh * atmoChapman(viewY, ATMO_RAYLEIGH_RATIO);
    float mieDepth = ATMO_MIE_SKY * opt_sky_haze * atmoChapman(viewY, ATMO_MIE_RATIO);
    vec3 depth = rayleighDepth + mieDepth + ATMO_OZONE * atmoChapman(viewY, ATMO_RAYLEIGH_RATIO);
    vec3 scatter = rayleighDepth * atmoRayleighPhase(mu) + mieDepth * atmoMiePhase(mu, ATMO_MIE_G);
    vec3 inscatter = scatter * (1.0 - exp(-depth)) / max(depth, vec3(1.0e-4));
    float litHeight = max(lightDir.y + mix(0.02, 0.15, viewY), 0.0);
    vec3 light = atmoTransmittance(litHeight) * smoothstep(-ATMO_TWILIGHT, 0.02, lightDir.y);
    return inscatter * light * illuminance;
}

vec3 atmoSky(vec3 dir, vec3 sunDir) {
    return atmoScatter(dir, sunDir, ATMO_SKY_SCALE) + atmoScatter(dir, -sunDir, ATMO_MOON_SCALE) + ATMO_NIGHT;
}

vec3 atmoExpose(vec3 hdr) {
    vec3 perChannel = 1.0 - exp(-hdr * ATMO_EXPOSURE);
    float peak = max(max(hdr.r, hdr.g), max(hdr.b, 1.0e-5));
    vec3 hueKept = hdr * (1.0 - exp(-peak * ATMO_EXPOSURE)) / peak;
    return mix(perChannel, hueKept, ATMO_HUE_KEEP);
}

#endif
