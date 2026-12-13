// MagicRT: the water's refraction and the sun on see-through surfaces, traced. Through water: the eye's ray bent at the rippled surface
// (Snell's law), to the seabed it meets, which the translucent pass samples where it lies on the screen (lit there already, with all
// MagicRT's light); where that point is hidden on the screen (something nearer stands in front of it) or off the screen, no place is given
// and the pass bends the old, screen-space way. And on glass and water alike, whether the sun reaches the surface (what the shadow map
// told before).
//
// Under water, the other way (VanillaRT's): the eye's ray out through the surface overhead (Snell's window), to what it meets in the air,
// lit there as MagicRT lights terrain (rt.glsl, the sun traced), fading far off into the sky the translucent pass draws behind it; where
// it meets nothing, the sky (SKY_PLACE).
//
// Out: rgb the seabed's place on the screen, x and y in twelve bits each (0: none; SKY_PLACE: under water, the ray left into the sky);
// a the sun on the surface (1 lit, 0 shaded). Under water, where the ray out met something: rgb what it met, lit (linear, sqrt-encoded over
// WINDOW_RANGE, premultiplied by how much of it is not fog), a that share times WINDOW_COVER: under 1, so a place's a of 1 tells them apart
// (water_shade.glsl's tracedWindow reads it).
#include "lib/rt.glsl"

const float WATER_IOR = 1.333;
const float REFRACT_REACH = 64.0;
const float SAME_SURFACE = 0.3;  // blocks, and a share of the distance: the screen's surface there is the one the ray met
const float ABOVE_REACH = 160.0;  // out of the water, into the air
const vec3 SKY_PLACE = vec3(0.0, 0.0, 1.0 / 255.0);  // x 0, y 1: no place a real one can be (both are 1 at least)
const float WINDOW_RANGE = 4.0;
const float WINDOW_COVER = 254.0 / 255.0;

// A place on the screen in three 8-bit channels: x and y in twelve bits each, 1 to 4095 (0 is none).
vec3 packPlace(vec2 uv) {
    uvec2 q = uvec2(clamp(uv, 0.0, 1.0) * 4094.0 + 1.0);
    return vec3(float(q.x >> 4u), float(((q.x & 15u) << 4u) | (q.y >> 8u)), float(q.y & 255u)) / 255.0;
}

// Where the screen shows what the ray met at `position`: its place, or none (off the screen, or something nearer in front of it there).
vec3 placeOf(vec3 position) {
    vec4 s = rl_project(position);
    if (s.w <= 0.0 || any(lessThan(s.xy, vec2(0.0))) || any(greaterThan(s.xy, vec2(1.0)))) return vec3(0.0);
    float there = rl_inputDepth(rl_inputPixel(s.xy));
    float seen = length(rl_viewPos(s.xy, there));
    float met = length(position);
    return there < 1.0 && abs(seen - met) < SAME_SURFACE + 0.02 * met ? packPlace(s.xy) : vec3(0.0);
}

void main() {
    ivec2 p = rl_pixel();
    if (!rl_inside(p)) return;
    if (!rl_sceneReady()) {
        rl_write(p, vec4(0.0, 0.0, 0.0, 1.0));
        return;
    }
    vec3 below;
    if (rtSurfaceFromBelow(p, below)) {
        vec4 window = vec4(0.0, 0.0, 0.0, 1.0);  // none (no refraction, or all of it mirrored): what is straight behind the surface
        if (opt_rt_refraction > 0.5) {
            float distance = length(below);
            vec3 dir = refract(below / max(distance, 1.0e-3), -rtWaterNormal(below), RT_WATER_IOR);
            if (dot(dir, dir) > 0.0) {
                dir = normalize(dir);
                RlHit h = rl_traceSurface(below + vec3(0.0, 0.03 + 0.002 * distance, 0.0), dir, ABOVE_REACH, RL_SOLID);
                if (h.hit) {
                    float cover = 1.0 - smoothstep(ABOVE_REACH * 0.6, ABOVE_REACH, h.t);
                    window = vec4(rtEncode(rtRadiance(h, true), WINDOW_RANGE) * cover, cover * WINDOW_COVER);
                } else {
                    window = vec4(SKY_PLACE, 1.0);
                }
            }
        }
        rl_write(p, window);
        return;
    }
    if (!rl_translucent(p)) {
        rl_write(p, vec4(0.0, 0.0, 0.0, 1.0));
        return;
    }
    vec3 surface = rl_translucentPos(p);
    float distance = length(surface);
    bool water = rl_translucentUp(p) > 0.9;
    float lit = 1.0;
    if (opt_rt_sun > 0.5 && rtSunWeight() > 0.0) {
        vec3 sun = rtSunDir();
        // Off the surface towards the eye (glass: its own face is not known here), then towards the sun: glass and water do not stop it.
        vec3 origin = water ? surface + vec3(0.0, 0.03 + 0.002 * distance, 0.0) : surface - surface / max(distance, 1.0e-3) * (0.05 + 0.002 * distance);
        lit = sun.y > -0.05 ? rl_traceShadow(origin, sun, RT_SHADOW_REACH) : 0.0;
    }
    vec3 place = vec3(0.0);
    if (water && opt_rt_refraction > 0.5 && opt_water > 0.5 && rl_Water.x < 0.5) {
        vec3 dir = refract(surface / max(distance, 1.0e-3), rtWaterNormal(surface), 1.0 / WATER_IOR);
        if (dot(dir, dir) > 0.0) {
            RlHit h = rl_traceSurface(surface - vec3(0.0, 0.02, 0.0), normalize(dir), REFRACT_REACH, RL_SOLID);
            if (h.hit) place = placeOf(h.position);
        }
    }
    rl_write(p, vec4(place, lit));
}
