// Torch light through the terrain, the Windows pack's ray_light (rayTorchVisibility in native/windows/packs/magicrt/lib/ray_trace.hlsl):
// how much of a pixel's block light its torches really reach. The game spreads block light around corners and through walls; here the
// two strongest lights near the pixel are traced, the RT tab's Ray count of rays each across the light's face, and what blocks them darkens the light, down
// to RAY_TORCH_FLOOR (the game's light still leaks a little, so caves are never black).
//
// Out: r the visibility (1 where nothing is in the way, and everywhere with the RT tab's Torch shadows off), g and b the pixel's
// distance from the camera in sixteen bits (0 to RAY_TORCH_FAR blocks), for the edge-aware filter that reads it (seabed.glsl); a 1.
#include "lib/torch_rays.glsl"

const float RAY_TEXELS = 16.0;
const float RAY_TORCH_FAR = 256.0;

vec3 axisNormal(vec3 n) {
    vec3 a = abs(n);
    if (max(a.x, max(a.y, a.z)) < 0.9) return n;  // off the axes (grass, flowers): its own, not flipping between two
    if (a.x >= a.y && a.x >= a.z) return vec3(sign(n.x), 0.0, 0.0);
    if (a.y >= a.z) return vec3(0.0, sign(n.y), 0.0);
    return vec3(0.0, 0.0, sign(n.z));
}

// `jitter`: [0, 1)², the pixel's for this frame: where on the lights' faces its rays aim (new each frame; seabed.glsl steadies them).
// On a block face, how much of each light arrives is the face light cache's (face_torch.glsl: every light traced from the face, each
// its own shadow); elsewhere (grass, flowers, a face not cached yet) the two lights that weigh most are traced here, the rest counted seen.
float rayTorchVisibility(vec3 worldPos, vec3 normal, vec2 jitter) {
    uint count = rl_lightCount();
    if (count == 0u) return 1.0;
    vec4 cached;
    if (rl_faceLight(worldPos, normal, cached)) return mix(RAY_TORCH_FLOOR, 1.0, clamp(cached.x, 0.0, 1.0));
    float total = 0.0;
    float faced = 0.0;
    float best = 0.0;
    float second = 0.0;
    uint bestLight = 0u;
    uint secondLight = 0u;
    for (uint i = 0u; i < count; i++) {
        vec2 w = torchWeight(rl_sceneLight(i), worldPos, normal);
        if (w.x <= 0.0) continue;
        total += w.x;
        faced += w.y;
        if (w.y > best) {
            second = best;
            secondLight = bestLight;
            best = w.y;
            bestLight = i;
        } else if (w.y > second) {
            second = w.y;
            secondLight = i;
        }
    }
    if (total <= 0.0) return 1.0;
    vec3 origin = worldPos + normal * (RAY_NORMAL_OFFSET + RAY_DISTANCE_OFFSET * length(worldPos));
    float spin = jitter.x * 6.2831853;
    uint samples = rl_rayCount();
    float blocked = 0.0;
    if (best > 0.0) blocked += best * (1.0 - torchSeen(rl_sceneLight(bestLight), origin, spin, jitter.y, samples));
    if (second > 0.0) blocked += second * (1.0 - torchSeen(rl_sceneLight(secondLight), origin, spin, jitter.y, samples));
    return mix(RAY_TORCH_FLOOR, 1.0, clamp((faced - blocked) / total, 0.0, 1.0));
}

vec4 withDistance(float visibility, float distance) {
    uint q = uint(clamp(distance / RAY_TORCH_FAR, 0.0, 1.0) * 65535.0 + 0.5);
    return vec4(visibility, float(q >> 8) / 255.0, float(q & 255u) / 255.0, 1.0);
}

void main() {
    ivec2 p = rl_pixel();
    if (!rl_inside(p)) return;
    float depth = rl_depth(p);
    if (depth >= 1.0) {
        rl_write(p, withDistance(1.0, RAY_TORCH_FAR));
        return;
    }
    vec3 view = rl_viewPos(rl_uv(p), depth);
    float distance = length(view);
    float level = rl_light(p).x;
    if (opt_rt_torch < 0.5 || !rl_sceneReady() || !rl_covered(p) || level <= 0.0) {
        rl_write(p, withDistance(1.0, distance));
        return;
    }
    vec3 world = (rl_InvView * vec4(view, 1.0)).xyz;
    rl_write(p, withDistance(rayTorchVisibility(world, axisNormal(rl_normal(p)), rl_random2(p, 5u)), distance));
}
