// VanillaRT: how much of the torches' light reaches each block face the other passes ask for (the face light cache, rl_faceLight: as
// Tencent's SmartGI lights each face of its scene once and keeps it). From every texel of the face every light that reaches it is traced,
// a ray each update to a point across its face (new each update, so the soft edges fill in), and the share of their light that arrives
// kept (1 where nothing is in the way): the cache averages it over the updates. ray_light.glsl multiplies it into the light it works out
// for each pixel (its own normal, its own distance from each light); ray_gi.glsl into what the game's block light gives what its rays
// meet.
#include "torch_light.glsl"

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
    float lit = 0.0;
    uint count = rl_lightCount();
    uint rays = rl_faceUpdates(slot) == 0u ? FIRST_RAYS : 1u;
    for (uint i = 0u; i < count; i++) {
        vec4 light = rl_sceneLight(i);
        float amount = lightAmount(light, world, normal);
        if (amount <= 0.0) continue;
        total += amount;
        lit += amount * lightSeen(light, origin, spin + float(i) * 2.3999632, fract(along + float(i) * 0.618034), rays);
    }
    rl_faceStore(slot, vec4(total > 0.0 ? lit / total : 1.0, 0.0, 0.0, 1.0));
}
