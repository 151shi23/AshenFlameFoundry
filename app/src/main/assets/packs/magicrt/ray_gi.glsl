// MagicRT: the light around a pixel, traced. Rays leave the surface cosine-weighted, the RT tab's GI ray count of them a pixel, spread
// over the sky above it and new each frame (the ao pass steadies them over frames, gi_wide.glsl filters them wider). What they meet
// hides the sky from the pixel: close by, within the AO's reach (ambient occlusion), and with global illumination anywhere within
// GI_REACH, so a room is lit by its windows and the ground under a tree or an overhang by the sky past its edge, where the game's sky
// light comes round every corner (the RT tab's Sky occlusion: how much of the sky's light the rays' answer gives). What they meet lit
// sends some of its light back (one bounce of global illumination: the sun on a wall lighting the floor beside it, a lava pool
// reddening its cave, a torch's light off the walls round a corner), and more of it where the pixel is shut in, as light goes round a
// room more than once. Under water (the camera in it), what a ray meets under the surface is lit as terrain under water is, and dimmed
// by the water on the way.
//
// And the sun's light that comes through stained glass (ice, honey, a portal), coloured as the glass is (rt.glsl's rtGlassLight): the
// runtime's sun pass keeps its white light out of the pixel, so it is given here with the bounce, as light the albedo multiplies.
//
// Out: rgb the bounced light and the glass's (what the albedo multiplies, as the ambient), sqrt-encoded over GI_RANGE; a how much of the
// sky the pixel sees (1: all of it, 0 shut in).
#include "lib/rt.glsl"

const float GI_REACH = 32.0;
const float GI_RANGE = 2.0;
const float AO_REACH = 1.6;      // blocks, at an AO radius of 1
const uint AO_ONLY_RAYS = 4u;   // the occlusion's rays a pixel without GI
const float GI_AROUND_MAX = 0.6;  // the most of the bounced light that goes round again: 1 / (1 - 0.6), two and a half times it
const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

// How sure the game's sky light is that the sky is near: where it is none (a cave, the Nether, the End) the pixel's openness stays the
// AO's, as the sky's light there is none anyway and what rays find open is past the terrain the scene holds, not the sky.
float skyNear(float level) {
    return smoothstep(0.1, 0.6, level);
}

void main() {
    ivec2 p = rl_pixel();
    if (!rl_inside(p)) return;
    bool gi = opt_rt_gi > 0.5;
    bool ao = opt_rt_ao > 0.5;
    bool glass = opt_rt_sun > 0.5;
    float depth = rl_depth(p);
    if ((!gi && !ao && !glass) || depth >= 1.0 || !rl_covered(p) || !rl_sceneReady()) {
        rl_write(p, vec4(0.0, 0.0, 0.0, 1.0));
        return;
    }
    vec3 world = rl_worldPos(p);
    // The block face's own normal (the G-buffer's is bent by the texture): rays leave the face, never into it (Windows' ray_gi does too).
    vec3 normal = rl_faceNormal(p);
    vec3 origin = rl_offset(world, normal);
    float aoReach = AO_REACH * opt_ao_radius;
    float reach = gi ? max(GI_REACH, aoReach) : aoReach;
    vec3 bounce = vec3(0.0);
    float open = 0.0;       // the AO's: a wall at the face hides all the sky that way, one at its reach's end none
    float escaped = 0.0;    // rays that met nothing: they see the sky
    vec3 reflected = vec3(0.0);  // what the rays met gives back of each colour (its albedo), for the light that goes round again
    // With GI, its rays give the occlusion too; the occlusion alone, a few short rays (it reaches a block or two, and gi_acc and gi_wide
    // steady and spread it), not the GI ray count, raised for the bounce.
    uint count = gi ? rl_giRayCount() : (ao ? min(rl_giRayCount(), AO_ONLY_RAYS) : 0u);
    for (uint i = 0u; i < count; i++) {
        vec3 dir = rl_cosineDir(normal, rl_hemisphere2(p, 0u, i, count));
        RlHit h = rl_traceSurface(origin, dir, reach, RL_SOLID);
        if (!h.hit) {
            open += 1.0;
            escaped += 1.0;
            continue;
        }
        float near = clamp(h.t / aoReach, 0.0, 1.0);
        open += near * near;
        if (!gi) continue;
        bool inWater = rl_Water.x > 0.5 && rl_Water.z > 0.0 && h.position.y < rl_Water.y;
        bounce += inWater ? rtRadianceInWater(h) * rtWaterTransmit(h.t) : rtRadiance(h, true);
        reflected += rtLinear(h.color.rgb);
    }
    float rays = float(max(count, 1u));
    // What the surfaces round the pixel send on again, and again, colour by colour: as much as the rays met them, times how much of each
    // they give back (the light in a red room goes round redder).
    bounce *= opt_rt_gi_strength / (1.0 - min(reflected / rays, vec3(GI_AROUND_MAX))) / rays;
    // The RT tab's GI colour: the bounce's colour beyond its grey, strengthened (1 as the blocks give it; more, a red carpet's light
    // redder on the white wall beside it, grey light as it is).
    float grey = dot(bounce, LUMA);
    bounce = max(vec3(grey) + (bounce - vec3(grey)) * opt_rt_gi_color, vec3(0.0));
    if (glass) bounce += rtGlassLight(world, normal, rl_light(p));
    float sky = ao ? open / rays : 1.0;
    if (gi) sky = mix(sky, escaped / rays, opt_rt_gi_sky * skyNear(rl_light(p).y));
    rl_write(p, vec4(rtEncode(bounce, GI_RANGE), sky));
}
