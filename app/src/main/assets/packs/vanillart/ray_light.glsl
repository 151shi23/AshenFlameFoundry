// VanillaRT: the light of torches, lanterns, glowstone and lava as ray tracing gives it. Each light lights what it can see, its
// strength falls with distance, a face takes it by how squarely it meets it, and what stands in the way casts a soft shadow (the
// rays end at points across the light). On a block face, how much of each light arrives is the face light cache's (face_light.glsl):
// every light traced from the face, its own shadow each. Elsewhere (grass, flowers, a face not cached yet) the two lights that matter
// most to a pixel are traced, the RT tab's Ray count of rays to the first and half as many to the second; the rest count as seen as
// much as those were.
//
// The rays stop short of the light by its size: a wall torch sits a few pixels off its wall, so a ray aimed at its middle from the wall
// or the floor below would graze the wall and read as hidden.
//
// The sun's shadow is the runtime's own sun pass's (ray_sun = on, ray_sun_scale = 1: at every ray pixel), which light_acc.glsl reads.
//
// Out: r the irradiance, sqrt-encoded (r² * LIGHT_RANGE); g and b the pixel's distance from the camera in sixteen bits (0 to LIGHT_FAR
// blocks), for light_acc's edge-aware filter; a 1 (the sun's shadow is ml_RayShadow's).
// opt_torch_light: the pack's torch_light (0: no torch rays).
#include "torch_light.glsl"

const float LIGHT_RANGE = 4.0;
const float LIGHT_FAR = 256.0;
const float RAY_TEXELS = 16.0;

vec3 axisNormal(vec3 n) {
    vec3 a = abs(n);
    if (max(a.x, max(a.y, a.z)) < 0.9) return n;  // off the axes (grass, flowers): its own, not flipping between two
    if (a.x >= a.y && a.x >= a.z) return vec3(sign(n.x), 0.0, 0.0);
    if (a.y >= a.z) return vec3(0.0, sign(n.y), 0.0);
    return vec3(0.0, 0.0, sign(n.z));
}

vec4 encode(float irradiance, float distance, float sun) {
    uint q = uint(clamp(distance / LIGHT_FAR, 0.0, 1.0) * 65535.0 + 0.5);
    return vec4(sqrt(clamp(irradiance / LIGHT_RANGE, 0.0, 1.0)), float(q >> 8) / 255.0, float(q & 255u) / 255.0, sun);
}

void main() {
    ivec2 p = rl_pixel();
    if (!rl_inside(p)) return;
    float depth = rl_depth(p);
    if (depth >= 1.0) {
        rl_write(p, encode(0.0, LIGHT_FAR, 1.0));
        return;
    }
    vec3 view = rl_viewPos(rl_uv(p), depth);
    float distance = length(view);
    if (!rl_sceneReady() || !rl_covered(p)) {
        rl_write(p, encode(0.0, distance, 1.0));
        return;
    }
    vec3 world = (rl_InvView * vec4(view, 1.0)).xyz;
    vec3 normal = rl_normal(p);
    // Towards the sun off the block face itself (a bent normal facing away from it on a lit face read as shade, in specks).
    // The sun's shadow is the runtime's sun pass's now (pack.ini ray_sun, at every ray pixel): a is left 1.
    float sun = 1.0;
    uint count = rl_lightCount();
    if (count == 0u || opt_torch_light <= 0.0) {
        rl_write(p, encode(0.0, distance, sun));
        return;
    }
    float total = 0.0;
    float best = 0.0;
    float second = 0.0;
    uint bestLight = 0u;
    uint secondLight = 0u;
    for (uint i = 0u; i < count; i++) {
        float amount = lightAmount(rl_sceneLight(i), world, normal);
        total += amount;
        if (amount > best) {
            second = best;
            secondLight = bestLight;
            best = amount;
            bestLight = i;
        } else if (amount > second) {
            second = amount;
            secondLight = i;
        }
    }
    if (total <= 0.0) {
        rl_write(p, encode(0.0, distance, sun));
        return;
    }
    // How much of it reaches this face: the face light cache's share (face_light.glsl: every light traced from every texel of the face,
    // steadied over its updates), where it holds the face; else traced here, the two lights that matter most.
    vec4 cached;
    if (rl_faceLight(world, rl_faceNormal(p), cached)) {
        rl_write(p, encode(total * cached.x, distance, sun));
        return;
    }
    vec3 origin = world + axisNormal(normal) * (RAY_NORMAL_OFFSET + RAY_DISTANCE_OFFSET * length(world));
    // Where on the lights' faces the rays aim: new each frame (a fixed spot for each of the block's pixels froze their shadows into a
    // pattern of its texels where bars or a frame stand half in the way).
    vec2 xi = rl_random2(p, 5u);
    float spin = xi.x * 6.2831853;
    uint rays = rl_rayCount();
    float seenBest = lightSeen(rl_sceneLight(bestLight), origin, spin, xi.y, rays);
    float seenSecond = second > 0.0 ? lightSeen(rl_sceneLight(secondLight), origin, spin + 1.3, fract(xi.y + 0.5), (rays + 1u) / 2u) : 1.0;
    float traced = best + second;
    float lit = best * seenBest + second * seenSecond;
    float irradiance = lit + (total - traced) * (lit / traced);
    rl_write(p, encode(irradiance, distance, sun));
}
