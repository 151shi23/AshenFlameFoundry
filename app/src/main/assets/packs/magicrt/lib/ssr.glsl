#ifndef MAGICRT_SSR
#define MAGICRT_SSR

#include "lib/water_common.glsl"

const int SSR_STEPS = 24;
const int SSR_REFINE = 4;
const float SSR_FIRST_STEP = 0.3;
const float SSR_GROWTH = 1.2;

bool insideScreen(vec2 uv) {
    return uv.x >= 0.0 && uv.y >= 0.0 && uv.x <= 1.0 && uv.y <= 1.0;
}

float rayDepthGap(vec3 origin, vec3 dir, float t, out vec2 uv) {
    vec3 q = origin + dir * t;
    uv = ml_project(q);
    return viewZ(texture(ml_SceneDepth, uv).r) - q.z;
}

vec2 refineHit(vec3 origin, vec3 dir, float lo, float hi) {
    vec2 uv = ml_project(origin + dir * hi);
    for (int i = 0; i < SSR_REFINE; i++) {
        float mid = 0.5 * (lo + hi);
        vec2 midUv;
        if (rayDepthGap(origin, dir, mid, midUv) > 0.0) {
            hi = mid;
            uv = midUv;
        } else {
            lo = mid;
        }
    }
    return uv;
}

vec4 traceReflection(vec3 origin, vec3 dir, float jitter) {
    float stepLength = SSR_FIRST_STEP;
    float prevT = 0.0;
    float t = 0.05 + stepLength * jitter;
    for (int i = 0; i < SSR_STEPS; i++) {
        vec3 q = origin + dir * t;
        if (q.z > -ml_Near) break;
        vec2 uv;
        float gap = rayDepthGap(origin, dir, t, uv);
        if (!insideScreen(uv)) break;
        if (gap > 0.0 && gap < max(0.6, stepLength * 2.0)) {
            return vec4(refineHit(origin, dir, prevT, t), t, 1.0);
        }
        prevT = t;
        stepLength *= SSR_GROWTH;
        t += stepLength;
    }
    return vec4(0.0);
}

#endif
