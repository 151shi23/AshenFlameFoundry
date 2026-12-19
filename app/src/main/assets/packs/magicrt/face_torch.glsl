// MagicRT: how much of the game's block light its torches really bring to each block face the other passes ask for (the face light
// cache, rl_faceLight: as Tencent's SmartGI lights each face of its scene once and keeps it). From every texel of the face every light
// near it is traced, a ray each update to a point across its middle (new each update, so the soft edges fill in): x the lights' faced
// weight that arrives over all their weight, ray_torch.glsl's visibility before its floor, each light with its own shadow. The cache
// averages it over the updates; ray_torch.glsl and the rays' hits (lib/rt.glsl's rtLight) read it.
#include "lib/torch_rays.glsl"

// Rays to each light at a face's first update: its answer then is all the face's average starts from (rl_faceStore), so a face that
// comes into view starts near its light rather than at one ray's guess (the flicker of faces seen as the camera moves).
const uint FIRST_RAYS = 4u;

void main() {
    vec3 world;
    vec3 normal;
    uint slot;
    if (!rl_faceTexelAt(world, normal, slot)) return;
    vec3 origin = world + normal * (RAY_NORMAL_OFFSET + RAY_DISTANCE_OFFSET * length(world));
    // This texel's numbers for this update: where on each light its ray aims.
    uint h = rl_hash(slot * 64u + gl_LocalInvocationIndex + uint(rl_Info.x) * 2654435761u);
    float spin = float(h & 65535u) / 65536.0 * 6.2831853;
    float along = float(h >> 16) / 65536.0;
    float total = 0.0;
    float arrived = 0.0;
    uint count = rl_lightCount();
    uint rays = rl_faceUpdates(slot) == 0u ? FIRST_RAYS : 1u;
    for (uint i = 0u; i < count; i++) {
        vec4 light = rl_sceneLight(i);
        vec2 w = torchWeight(light, world, normal);
        if (w.x <= 0.0) continue;
        total += w.x;
        if (w.y > 0.0) arrived += w.y * torchSeen(light, origin, spin + float(i) * 2.3999632, fract(along + float(i) * 0.618034), rays);
    }
    rl_faceStore(slot, vec4(total > 0.0 ? arrived / total : 1.0, 0.0, 0.0, 1.0));
}
