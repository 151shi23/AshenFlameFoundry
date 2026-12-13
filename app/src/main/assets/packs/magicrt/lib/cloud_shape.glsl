#ifndef MAGICRT_CLOUD_SHAPE
#define MAGICRT_CLOUD_SHAPE

#include "lib/noise.glsl"
#include "lib/weather.glsl"

const float CLOUD_MAP_SCALE = 0.0011;
const vec3 CLOUD_SHAPE_SCALE = vec3(0.0075, 0.012, 0.0075);
const float CLOUD_PLANET_RADIUS = 30000.0;
const float CLOUD_CELL = 150.0;
const float CLOUD_JITTER = 0.26;
const vec2 CLOUD_RADIUS = vec2(0.14, 0.72);
const float CLOUD_HEIGHT_MIN = 0.4;
const float CLOUD_PRESENCE = 0.95;
const float CLOUD_GROWTH = 3.5;
const float CLOUD_EDGE = 4.0;
const float CLOUD_BASE_EDGE = 2.0;
const float CLOUD_BILLOW_SCALE = 0.026;
const float CLOUD_BILLOW_DEPTH = 40.0;
const float CLOUD_DETAIL_SCALE = 0.085;
const float CLOUD_DETAIL_DEPTH = 9.0;
const float CLOUD_RISE = 0.15;
const float CLOUD_FILL_START = 0.55;
const float CLOUD_FILL_FULL = 0.9;

float remap01(float value, float low, float high) {
    return clamp((value - low) / max(high - low, 1.0e-4), 0.0, 1.0);
}

float cloudBase() {
    return opt_cloud_height;
}

float cloudTop() {
    return opt_cloud_height + opt_cloud_thickness;
}

vec3 cloudWind() {
    return vec3(1.0, 0.0, 0.35) * ml_Time * 3.0 * opt_cloud_speed;
}

float cloudCoverageAt(vec2 xz) {
    float clusters = fbm(vec3(xz * CLOUD_MAP_SCALE, 0.37), 2);
    return clamp(cloudCoverage() + (clusters - 0.375) * 0.5, 0.0, 1.0);
}

float cloudCoverageNear(vec3 p) {
    return cloudCoverageAt((p + cloudWind()).xz);
}

float cloudFillAmount(float coverage) {
    return smoothstep(CLOUD_FILL_START, CLOUD_FILL_FULL, coverage);
}

struct CloudCell {
    vec2 offset;
    float radius;
    float height;
    float distance;
};

vec2 cloudSize(vec4 r, float coverage) {
    float grow = clamp((coverage - r.w * CLOUD_PRESENCE) * CLOUD_GROWTH, 0.0, 1.0);
    float size = r.z * r.z;
    return vec2(CLOUD_CELL * mix(CLOUD_RADIUS.x, CLOUD_RADIUS.y, size) * grow,
                opt_cloud_thickness * mix(CLOUD_HEIGHT_MIN, 1.0, size) * mix(0.6, 1.0, grow));
}

float cloudSurfaceDistance(vec2 offset, float y, vec2 size) {
    vec2 inv = 1.0 / max(size * size, 1.0e-3);
    float r2 = dot(offset, offset);
    float f = r2 * inv.x + y * y * inv.y;
    float g = 2.0 * sqrt(r2 * inv.x * inv.x + y * y * inv.y * inv.y);
    return (1.0 - f) / max(g, 1.0e-3);
}

CloudCell cloudCellAt(vec2 xz, float y, float coverage) {
    vec2 x = xz / CLOUD_CELL;
    vec2 cell = floor(x);
    vec2 f = x - cell;
    vec2 low = step(0.5, f) - 1.0;
    CloudCell best = CloudCell(vec2(0.0), 0.0, 1.0, -1.0e4);
    for (int i = 0; i < 4; i++) {
        vec2 o = low + vec2(float(i & 1), float(i >> 1));
        vec4 r = hash42(cell + o);
        vec2 size = cloudSize(r, coverage);
        vec2 offset = (f - o - 0.5 - (r.xy - 0.5) * (2.0 * CLOUD_JITTER)) * CLOUD_CELL;
        float d = cloudSurfaceDistance(offset, y, size);
        if (size.x > 0.5 && d > best.distance) best = CloudCell(offset, size.x, size.y, d);
    }
    return best;
}

CloudCell cloudCellMoved(CloudCell c, vec3 move, float y) {
    vec2 offset = c.offset + move.xz;
    return CloudCell(offset, c.radius, c.height, cloudSurfaceDistance(offset, y + move.y, vec2(c.radius, c.height)));
}

float cloudCellDensity(CloudCell c, vec3 q, float y, float detail) {
    if (c.distance <= 0.0 || y <= 0.0) return 0.0;
    float base = clamp(y / CLOUD_BASE_EDGE, 0.0, 1.0);
    float scale = clamp(min(c.radius, c.height) / 40.0, 0.35, 1.0);
    if (c.distance >= (CLOUD_BILLOW_DEPTH + CLOUD_DETAIL_DEPTH) * scale + CLOUD_EDGE) return base;
    float top = clamp(y / c.height, 0.0, 1.0);
    vec3 b = (q + vec3(0.0, -ml_Time * CLOUD_RISE, 0.0)) * CLOUD_BILLOW_SCALE;
    float carve = min(worleySquared(b), 1.0) * CLOUD_BILLOW_DEPTH * mix(0.25, 1.0, top);
    if (detail > 0.0) {
        carve += min(worleySquared(b * (CLOUD_DETAIL_SCALE / CLOUD_BILLOW_SCALE) + 7.3), 1.0) * CLOUD_DETAIL_DEPTH * detail;
    }
    return clamp((c.distance - carve * scale) / CLOUD_EDGE, 0.0, 1.0) * base;
}

float cloudFillDensity(vec3 q, float y, float coverage) {
    float h = y / opt_cloud_thickness;
    if (h <= 0.0 || h >= 1.0) return 0.0;
    float profile = smoothstep(0.0, 0.08, h) * (1.0 - smoothstep(0.25 + 0.55 * coverage, 1.0, h));
    return remap01(fbm(q * CLOUD_SHAPE_SCALE, 2) * profile, 1.0 - coverage, 1.0);
}

float cloudDensityAt(vec3 p, float coverage) {
    vec3 q = p + cloudWind();
    float y = p.y - cloudBase();
    float density = cloudCellDensity(cloudCellAt(q.xz, y, coverage), q, y, 0.0);
    float fill = cloudFillAmount(coverage);
    if (fill > 0.0) density = max(density, cloudFillDensity(q, y, coverage) * fill);
    return density * cloudDensityScale() * opt_cloud_density;
}

#endif
