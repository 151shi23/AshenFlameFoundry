// MagicRT's reflections on smooth blocks (PBR): with rays (the RT tab's Reflections), what ray_mirror.glsl traced, every one; otherwise
// (and only with PBR reflections on) the screen-space march. Out: what the reflection adds over the environment light the opaque pass
// gave the surface already.
#include "lib/terrain_light.glsl"
#include "lib/ssr.glsl"
#include "lib/water_medium.glsl"
#include "lib/wet.glsl"

uniform sampler2D ray_mirror;
const float MIRROR_RANGE = 4.0;  // ray_mirror.glsl's encoding

const float PBR_SSR_ROUGH_LOW = 0.1;
const float PBR_SSR_ROUGH_HIGH = 0.55;
const float PBR_SSR_REACH = 72.0;
const float PBR_SSR_BLUR = 0.1;
const int PBR_SSR_STEPS = 32;
const float PBR_SSR_FIRST_STEP = 0.25;
const float PBR_SSR_GROWTH = 1.12;
const float PBR_SSR_THICKNESS = 0.35;

// One read of ray_mirror (premultiplied, sqrt-encoded): linear, still premultiplied by a, how much of it is terrain.
vec4 mirrorTap(vec2 uv) {
    vec4 m = texture(ray_mirror, uv);
    if (m.a <= 0.01) return vec4(0.0);
    vec3 c = m.rgb / m.a;
    return vec4(c * c * MIRROR_RANGE * m.a, m.a);
}

const float MIRROR_BLUR = 2.5;  // ray_mirror texels across, at the roughest surface traced

// What ray_mirror traced around `uv` (linear; a how much of it is terrain): over five taps as far apart as the surface is rough, so a
// rough block's rays (one each sixteenth of it) gather into its blurred reflection.
vec4 tracedMirror(vec2 uv, float rough) {
    vec4 sum = mirrorTap(uv);
    float radius = clamp((rough - PBR_SSR_ROUGH_LOW) / (PBR_SSR_ROUGH_HIGH - PBR_SSR_ROUGH_LOW), 0.0, 1.0) * MIRROR_BLUR;
    if (radius > 0.25) {
        vec2 d = radius / vec2(textureSize(ray_mirror, 0));
        sum += mirrorTap(uv + d * vec2(1.0, 0.5)) + mirrorTap(uv + d * vec2(-0.5, 1.0)) + mirrorTap(uv + d * vec2(-1.0, -0.5)) +
               mirrorTap(uv + d * vec2(0.5, -1.0));
        sum /= 5.0;
    }
    return sum.a > 0.01 ? vec4(sum.rgb / sum.a, sum.a) : vec4(0.0);
}

float pbrScreenFade(vec2 uv) {
    vec2 edge = min(uv, 1.0 - uv);
    return smoothstep(0.0, 0.08, min(edge.x, edge.y));
}

vec3 pbrHitColor(vec2 uv, float rough, float distance) {
    vec3 sum = texture(pass_opaque, uv).rgb;
    float radius = (rough - PBR_SSR_ROUGH_LOW) * PBR_SSR_BLUR * min(distance / 8.0, 1.0);
    if (radius <= 0.0) return sum;
    vec2 r = vec2(radius * ml_Resolution.y / ml_Resolution.x, radius);
    sum += texture(pass_opaque, clamp(uv + r * vec2(1.0, 0.4), vec2(0.0), vec2(1.0))).rgb;
    sum += texture(pass_opaque, clamp(uv + r * vec2(-0.4, 1.0), vec2(0.0), vec2(1.0))).rgb;
    sum += texture(pass_opaque, clamp(uv + r * vec2(-1.0, -0.4), vec2(0.0), vec2(1.0))).rgb;
    sum += texture(pass_opaque, clamp(uv + r * vec2(0.4, -1.0), vec2(0.0), vec2(1.0))).rgb;
    return sum / 5.0;
}

vec4 pbrTrace(vec3 origin, vec3 dir) {
    float stepLength = PBR_SSR_FIRST_STEP;
    float prevT = 0.0;
    float t = 0.05 + stepLength * 0.5;
    for (int i = 0; i < PBR_SSR_STEPS; i++) {
        vec3 q = origin + dir * t;
        if (q.z > -ml_Near) break;
        vec2 uv;
        float gap = rayDepthGap(origin, dir, t, uv);
        if (!insideScreen(uv)) break;
        if (gap > 0.0 && gap < max(PBR_SSR_THICKNESS, stepLength * 1.2)) {
            return vec4(refineHit(origin, dir, prevT, t), t, 1.0);
        }
        prevT = t;
        stepLength *= PBR_SSR_GROWTH;
        t += stepLength;
    }
    return vec4(0.0);
}

// A puddle (lib/wet.glsl): what the rays traced off its water (ray_mirror.glsl), or the screen-space march found, over the sky the opaque
// pass gave it there. False where the pixel holds none.
bool puddleReflection(bool traced, float depth) {
    if (!traced && opt_pbr_reflections < 0.5) return false;
    if (wetLevel() <= 0.0 || opt_wetness <= 0.0 || opt_puddles <= 0.0) return false;
    TerrainSample t = readTerrain(vUv, false);
    if (!t.covered) return false;
    vec3 viewPos = ml_trueViewPos(vUv, depth);
    vec3 worldPos = (ml_InvView * vec4(viewPos, 1.0)).xyz;
    vec3 axis = pbrAxisNormal(t.normal);
    float puddle = puddleAt(worldPos, axis.y, t.light.y);
    if (puddle <= 0.0) return false;
    vec3 rayDir = viewRayWorld(vUv);
    vec3 n = normalize(mix(t.normal, puddleNormal(worldPos), puddle));
    vec3 hitColor = vec3(0.0);
    float weight = 0.0;
    if (traced) {
        vec4 m = tracedMirror(vUv, 0.0);
        hitColor = m.rgb;
        weight = m.a;
    } else {
        vec3 viewNormal = mat3(ml_View) * n;
        vec3 ray = reflect(normalize(viewPos), viewNormal);
        vec4 hit = pbrTrace(viewPos + viewNormal * 0.03, ray);
        if (hit.w > 0.5) {
            float facing = 1.0 - smoothstep(0.1, 0.6, ray.z);
            float reach = 1.0 - smoothstep(PBR_SSR_REACH * 0.6, PBR_SSR_REACH, hit.z);
            weight = pbrScreenFade(hit.xy) * facing * reach;
            if (weight > 0.0) hitColor = pbrHitColor(hit.xy, 0.0, hit.z);
        }
    }
    if (weight > 0.0) {
        vec3 sky = wetSky(reflect(rayDir, n)) * t.light.y * t.light.y;
        fragColor = vec4((hitColor - sky) * schlick(0.02, dot(n, -rayDir)) * puddle * weight, 1.0);
    }
    return true;
}

void main() {
    fragColor = vec4(0.0);
    bool traced = ml_raysActive() && opt_rt_reflections > 0.5;
    float sceneDepth = texture(ml_SceneDepth, vUv).r;
    if (ml_isSky(sceneDepth) || cameraSubmerged()) return;
    if (puddleReflection(traced, sceneDepth)) return;
    if (opt_pbr < 0.5 || (!traced && opt_pbr_reflections < 0.5)) return;
    if (texture(ml_TerrainTint, vUv).a >= PBR_SSR_ROUGH_HIGH) return;
    float depth = texture(ml_SceneDepth, vUv).r;
    if (ml_isSky(depth) || cameraSubmerged()) return;
    TerrainSample t = readTerrain(vUv, false);
    if (!t.covered || !t.pbr) return;
    vec3 viewPos = ml_trueViewPos(vUv, depth);
    vec3 rayDir = viewRayWorld(vUv);
    float smoothness = 1.0 - smoothstep(PBR_SSR_ROUGH_LOW, PBR_SSR_ROUGH_HIGH, t.rough);
    vec3 hitColor = vec3(0.0);
    float weight = 0.0;
    if (traced) {
        vec4 m = tracedMirror(vUv, t.rough);
        hitColor = m.rgb;
        weight = m.a * smoothness;
    } else {
        vec3 viewNormal = mat3(ml_View) * t.normal;
        vec3 ray = reflect(normalize(viewPos), viewNormal);
        vec4 hit = pbrTrace(viewPos + viewNormal * 0.03, ray);
        if (hit.w < 0.5) return;
        float facing = 1.0 - smoothstep(0.1, 0.6, ray.z);
        float reach = 1.0 - smoothstep(PBR_SSR_REACH * 0.6, PBR_SSR_REACH, hit.z);
        weight = pbrScreenFade(hit.xy) * facing * reach * smoothness;
        if (weight > 0.0) hitColor = pbrHitColor(hit.xy, t.rough, hit.z);
    }
    if (weight <= 0.0) return;
    vec3 n = t.normal;
    float nDotV = max(dot(n, -rayDir), 0.04);
    TerrainLight l = terrainLight(n, t.light, t.foliage, 1.0, 1.0);
    vec3 env = pbrEnvLight(t.rough, t.light.y, reflect(rayDir, n), l.ambient + l.block, t.albedo) * mix(1.0, texture(pass_gi_wide, vUv).a, opt_ao_strength);
    vec3 reflectance = pbrEnvBrdf(pbrF0(t.albedo, t.metal), t.rough, nDotV) * pbrSpecularShare(t.rough, t.metal) * pbrSpecularTint(t.albedo, t.rough, t.metal);
    fragColor = vec4(reflectance * (hitColor - env) * weight, 1.0);
}
