// MagicRT: what water and smooth blocks mirror, traced (in place of the planar reflection and the screen-space ones: what is off the
// screen or hidden on it is mirrored too). Water: off its surface, rippled a little (rt.glsl's rtWaterNormal). A smooth block (PBR on, its
// roughness under SMOOTH): along a lobe as wide as it is rough, a ray for each sixteenth of the block, the same each frame (surface_ssr.glsl
// blurs them by the roughness). What a ray meets is lit as MagicRT lights terrain (rt.glsl), fading into the fog far off; water it meets
// shows the sky and what it mirrors over its own deep colour (rt.glsl's rtWaterSurface), and glass is seen through. A ray that meets
// nothing leaves the sky to the passes that read this, which draw MagicRT's own.
//
// Under water, the surface overhead mirrors the water under it, seen from below (all of it outside the window to the sky, where light
// cannot leave the water): traced down off its underside, what the ray meets is lit as terrain under water is and dimmed by the water on
// the ray's way.
//
// Out: premultiplied by a, rgb what the ray saw (linear), sqrt-encoded over MIRROR_RANGE; a how much of it is terrain (1 met close by,
// fading to 0 into the fog, 0 where it met nothing or no ray was traced; under water, how much of it the water lets through, the rest
// the water's own light, water.glsl's to add). A filtered read divides rgb by a.
#include "lib/rt.glsl"

const float MIRROR_REACH = 160.0;
const float MIRROR_RANGE = 4.0;
const float SMOOTH = 0.55;  // surface_ssr.glsl's PBR_SSR_ROUGH_HIGH: rougher, no reflection is traced
const float MIRROR_LIFT = 0.03;

vec4 traced(vec3 origin, vec3 dir) {
    RlHit h;
    vec3 seen;
    if (!rtTraceSeen(origin, dir, MIRROR_REACH, h, seen)) return vec4(0.0);
    float fog = smoothstep(MIRROR_REACH * 0.6, MIRROR_REACH, h.t);
    float terrain = 1.0 - fog;
    return vec4(rtEncode(seen, MIRROR_RANGE) * terrain, terrain);
}

vec3 axisNormal(vec3 n) {
    vec3 a = abs(n);
    if (max(a.x, max(a.y, a.z)) < 0.9) return n;  // off the axes (grass, flowers): its own, not flipping between two
    if (a.x >= a.y && a.x >= a.z) return vec3(sign(n.x), 0.0, 0.0);
    if (a.y >= a.z) return vec3(0.0, sign(n.y), 0.0);
    return vec3(0.0, 0.0, sign(n.z));
}

void main() {
    ivec2 p = rl_pixel();
    if (!rl_inside(p)) return;
    if (opt_rt_reflections < 0.5 || !rl_sceneReady()) {
        rl_write(p, vec4(0.0));
        return;
    }
    vec3 below;
    if (rtSurfaceFromBelow(p, below)) {
        vec3 dir = reflect(normalize(below), -rtWaterNormal(below));
        dir.y = min(dir.y, -0.02);
        dir = normalize(dir);
        float reach = min(MIRROR_REACH, 1.5 * rtWaterVisibility());
        RlHit h = rl_traceSurface(below - vec3(0.0, MIRROR_LIFT + 0.0015 * length(below), 0.0), dir, reach, RL_SOLID);
        if (!h.hit) {
            rl_write(p, vec4(0.0));
            return;
        }
        vec3 through = rtWaterTransmit(h.t);
        float share = dot(through, vec3(0.2126, 0.7152, 0.0722));
        vec3 seen = rtRadianceInWater(h) * through / max(share, 1.0e-3);
        rl_write(p, vec4(rtEncode(seen, MIRROR_RANGE) * share, share));
        return;
    }
    // Water in front (the game writes no depth for it: its place comes with the inputs), facing up.
    if (rl_translucent(p)) {
        if (rl_translucentUp(p) < 0.9 || opt_water < 0.5) {
            rl_write(p, vec4(0.0));
            return;
        }
        vec3 surface = rl_translucentPos(p);
        vec3 dir = reflect(normalize(surface), rtWaterNormal(surface));
        dir.y = max(dir.y, 0.02);
        rl_write(p, traced(surface + vec3(0.0, MIRROR_LIFT + 0.0015 * length(surface), 0.0), normalize(dir)));
        return;
    }
    float depth = rl_depth(p);
    if (depth >= 1.0 || !rl_covered(p)) {
        rl_write(p, vec4(0.0));
        return;
    }
    vec3 world = rl_worldPos(p);
    vec3 n = rl_normal(p);
    // A puddle while the world is wet (lib/rain_ripples.glsl, as lib/wet.glsl finds it): still water, rippled by the rain, mirroring.
    float wet = rtWetness() * opt_wetness;
    if (wet > 0.02 && opt_puddles > 0.0) {
        vec3 axis = axisNormal(n);
        vec2 anchored = (world + rl_CameraPos.xyz).xz;
        float puddle = puddleAmount(anchored, axis.y, rl_light(p).y, wet) * opt_puddles;
        if (puddle > 0.0) {
            vec2 s = rainRipples(anchored, rl_CameraPos.w) * rtRain();
            vec3 water = normalize(mix(n, normalize(vec3(s.x, 1.0, s.y)), puddle));
            vec3 dir = reflect(normalize(world), water);
            dir.y = max(dir.y, 0.02);
            rl_write(p, traced(world + axis * (MIRROR_LIFT + 0.0015 * length(world)), normalize(dir)));
            return;
        }
    }
    vec2 material = rl_material(p);
    if (opt_pbr < 0.5 || material.x >= SMOOTH) {
        rl_write(p, vec4(0.0));
        return;
    }
    vec3 mirror = reflect(normalize(world), n);
    // A rough surface's lobe: the mirror direction spread by its roughness squared, a point in it for each sixteenth of the block (the
    // same each frame: the reflection stays put, rough like the block's own texture; surface_ssr.glsl blurs it by the roughness).
    vec2 xi = rtTexelJitter(world, axisNormal(n));
    float spread = material.x * material.x * 1.2 * sqrt(xi.x);
    vec3 t = normalize(abs(mirror.y) < 0.99 ? cross(mirror, vec3(0.0, 1.0, 0.0)) : cross(mirror, vec3(1.0, 0.0, 0.0)));
    vec3 b = cross(mirror, t);
    vec3 dir = normalize(mirror + (t * cos(xi.y * 6.2831853) + b * sin(xi.y * 6.2831853)) * spread);
    if (dot(dir, n) <= 0.0) dir = mirror;
    rl_write(p, traced(world + axisNormal(n) * (MIRROR_LIFT + 0.0015 * length(world)), dir));
}
