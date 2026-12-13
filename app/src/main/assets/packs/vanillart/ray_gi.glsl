// VanillaRT: the light around a pixel, traced (as MagicRT's ray_gi.glsl, lit the way lit.glsl lights). The RT tab's GI ray count of rays
// a pixel leave the surface cosine-weighted, spread over the sky above it and new each frame (gi_acc.glsl steadies them over frames,
// gi_wide.glsl filters them wider). What they meet hides the sky from the pixel: close by (ambient occlusion, over the game's own smooth
// lighting) and, with global illumination, anywhere within GI_REACH, so a room is lit by its windows and the ground under a tree by the
// sky past its edge (the RT tab's Sky occlusion: how much of the sky's light the rays' answer gives, over the game's sky light that
// comes round every corner). What they meet lit sends some of its light back (one bounce of global illumination: sunlit grass greening
// the wall beside it, lava reddening its cave, a torch's light round the corner), and more of it where the pixel is shut in, as light
// goes round a room more than once.
//
// And the sun's light through stained glass (ice, honey, a portal), coloured as the glass is (glassLight): it comes with the bounce.
//
// Out: rgb the bounced light and the glass's (what the albedo multiplies), sqrt-encoded over GI_RANGE; a how much of the sky the pixel
// sees (1: all of it, 0 shut in). Under water (the camera in it), what a ray meets under the surface is lit as terrain under water is,
// and dimmed by the water on the way.
const float GI_REACH = 32.0;
const float GI_RANGE = 2.0;
const float AO_REACH = 2.0;
const uint AO_ONLY_RAYS = 4u;   // the occlusion's rays a pixel without GI
const float GI_AROUND_MAX = 0.6;  // the most of the bounced light that goes round again: 1 / (1 - 0.6), two and a half times it
const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);
const float SHADOW_REACH = 160.0;
const float DISPLAY_GAMMA = 2.2;
// lit.glsl's light (MagicRT's).
const vec3 TORCH_COLOR = vec3(1.0, 0.66, 0.36);
const float MIN_LIGHT = 0.02;
const float NIGHT_SKY_LEVEL = 0.1;
const float SHADOW_TINT = 0.6;
const vec3 MOON_LIGHT = vec3(0.5, 0.6, 0.85) * 0.07;
const float MOON_DIRECT = 0.6;
const float EMISSION = 2.2;

vec3 toLinear(vec3 c) { return pow(max(c, vec3(0.0)), vec3(DISPLAY_GAMMA)); }
vec3 sunDir() { return normalize(rl_SunDir.xyz); }
float sunWeight() { return smoothstep(-0.02, 0.08, sunDir().y); }

// How much of the sun the weather lets through (MagicRT's, near enough): the World tab's Cloudy, Rain and Storm, or on Game the game's
// own rain as it comes (rl_Weather: x its level, z the World tab's choice).
float weatherSun() {
    int w = int(rl_Weather.z + 0.5);
    if (w == 2) return 0.6;
    if (w >= 3) return 0.15;
    if (w == 0) return 1.0 - 0.85 * clamp(rl_Weather.x, 0.0, 1.0);
    return 1.0;
}
float dayLevel() { return mix(NIGHT_SKY_LEVEL, 1.0, clamp(rl_Sky.a, 0.0, 1.0)); }
vec3 sunHue() {
    vec3 c = mix(vec3(1.0, 0.5, 0.25), vec3(1.0, 0.96, 0.9), smoothstep(0.0, 0.45, sunDir().y));
    return c / max(c.r, max(c.g, c.b));
}
vec3 skyTint() {
    vec3 fog = toLinear(rl_Sky.rgb);
    return mix(vec3(1.0), fog / max(max(fog.r, fog.g), max(fog.b, 1.0e-3)), SHADOW_TINT);
}

// What a ray that met terrain sees there: lit.glsl's terrain light, the sun traced, the game's block light standing in for the torches.
vec3 radiance(RlHit h) {
    vec3 sun = sunDir();
    vec3 albedo = toLinear(h.color.rgb);
    float level = clamp(h.light.y, 0.0, 1.0);
    float sky = level * level * dayLevel();
    float gate = smoothstep(0.5, 0.95, level);
    float share = opt_shadow_strength * sunWeight() * weatherSun();
    vec3 light = skyTint() * (1.0 - share) * sky + vec3(MIN_LIGHT);
    float nDotL = dot(h.normal, sun);
    if (share > 0.0 && nDotL > 0.0 && gate > 0.0) {
        // The sun pass's answer where the camera sees this surface too, else traced (rl_sunSeen).
        light += sunHue() * share * rl_sunSeen(h.position, h.normal, rl_offset(h.position, h.normal), sun, SHADOW_REACH) * gate * sky * sqrt(nDotL);
    }
    float moon = (1.0 - sunWeight()) * MOON_DIRECT;
    if (moon > 0.0) light += MOON_LIGHT * smoothstep(-0.02, 0.15, -sun.y) * moon * sqrt(max(dot(h.normal, -sun), 0.0)) * gate * level * level;
    // The torches, by the game's block light, shaded as the face light cache has it there (face_light.glsl: each light's own shadow).
    float block = clamp(h.light.x, 0.0, 1.0);
    vec4 cached;
    float shade = block > 0.0 && rl_faceLight(h.position, h.normal, cached) ? cached.x : 1.0;
    light += TORCH_COLOR * 1.1 * block * block * opt_torch_light * shade;
    vec3 c = albedo * light;
    if (rl_glows(h.uv)) c += albedo * EMISSION;
    return c;
}

// ---- under the water the camera is in (lit.glsl's medium, kept in step with it by hand) ----
const float UW_DEFAULT_FOG_END = 48.0;

// What a path of `distance` blocks through that water lets through.
vec3 waterTransmit(float distance) {
    float gameEnd = rl_WaterColor.w > 0.0 ? rl_WaterColor.w : UW_DEFAULT_FOG_END;
    float sigma = 3.0 / clamp(mix(gameEnd, 64.0, 0.35) * mix(0.8, 1.5, opt_water_clarity), 16.0, 96.0);
    vec3 shape = -log(clamp(toLinear(rl_WaterColor.rgb), 0.03, 1.0)) + 0.15;
    vec3 absorb = shape * (0.65 * sigma / dot(shape, vec3(0.2126, 0.7152, 0.0722)));
    vec3 scatter = vec3(0.8, 1.0, 1.25) * (0.35 * sigma / 0.975);
    return exp(-(absorb + scatter) * max(distance, 0.0));
}

// What a ray under the water meets (lit.glsl's underwaterTerrain, near enough): the sky's light given back the levels the water took from
// it, all of it dimmed by the water above along the sun's bent way down, and by the water between it and the pixel.
vec3 radianceInWater(RlHit h) {
    float depth = max(rl_Water.y - h.position.y, 0.0);
    RlHit lifted = h;
    lifted.light.y = clamp(h.light.y + depth / 15.0, 0.0, 1.0);
    vec3 l = sunDir();
    l = normalize(vec3(l.x, max(l.y, 0.05), l.z));
    vec3 down = -refract(-l, vec3(0.0, 1.0, 0.0), 1.0 / 1.333);
    return radiance(lifted) * waterTransmit(depth / max(down.y, 0.05)) * waterTransmit(h.t);
}

// The sun's light that comes to a surface through stained glass (rl_traceTinted), coloured as the glass is; none where nothing coloured
// is in the way (the white light is the runtime sun pass's, which glass keeps out). lit.glsl's direct light, near enough: what the albedo
// multiplies, given with the bounce.
vec3 glassLight(vec3 position, vec3 normal, vec2 levels) {
    vec3 sun = sunDir();
    float nDotL = dot(normal, sun);
    float share = opt_shadow_strength * sunWeight() * weatherSun();
    float level = clamp(levels.y, 0.0, 1.0);
    float gate = smoothstep(0.5, 0.95, level);
    if (share <= 0.0 || nDotL <= 0.0 || gate <= 0.0 || sun.y < -0.05) return vec3(0.0);
    vec3 through = rl_traceTinted(rl_offset(position, normal), sun, SHADOW_REACH);
    if (all(greaterThan(through, vec3(0.999)))) return vec3(0.0);
    return sunHue() * share * through * gate * level * level * dayLevel() * sqrt(nDotL);
}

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
    bool glass = opt_shadow_strength > 0.0;
    float depth = rl_depth(p);
    if ((!gi && !ao && !glass) || depth >= 1.0 || !rl_covered(p) || !rl_sceneReady()) {
        rl_write(p, vec4(0.0, 0.0, 0.0, 1.0));
        return;
    }
    vec3 world = rl_worldPos(p);
    // The block face's own normal (the G-buffer's is bent by the texture): rays leave the face, never into it.
    vec3 normal = rl_faceNormal(p);
    vec3 origin = rl_offset(world, normal);
    float reach = gi ? GI_REACH : AO_REACH;
    vec3 bounce = vec3(0.0);
    float open = 0.0;       // the AO's: a wall at the face hides all the sky that way, one at its reach's end none
    float escaped = 0.0;    // rays that met nothing: they see the sky
    vec3 reflected = vec3(0.0);  // what the rays met gives back of each colour (its albedo), for the light that goes round again
    // With GI, its rays give the occlusion too; the occlusion alone, a few short rays (it reaches a block or two, and gi_acc and gi_wide
    // steady and spread it), not the GI ray count, raised for the bounce.
    uint count = gi ? rl_giRayCount() : (ao ? min(rl_giRayCount(), AO_ONLY_RAYS) : 0u);
    for (uint i = 0u; i < count; i++) {
        RlHit h = rl_traceSurface(origin, rl_cosineDir(normal, rl_hemisphere2(p, 0u, i, count)), reach, RL_SOLID);
        if (!h.hit) {
            open += 1.0;
            escaped += 1.0;
            continue;
        }
        float near = clamp(h.t / AO_REACH, 0.0, 1.0);
        open += near * near;
        if (!gi) continue;
        bool inWater = rl_Water.x > 0.5 && rl_Water.z > 0.0 && h.position.y < rl_Water.y;
        bounce += inWater ? radianceInWater(h) : radiance(h);
        reflected += toLinear(h.color.rgb);
    }
    float rays = float(max(count, 1u));
    // What the surfaces round the pixel send on again, and again, colour by colour: as much as the rays met them, times how much of each
    // they give back (the light in a red room goes round redder).
    bounce *= opt_rt_gi_strength / (1.0 - min(reflected / rays, vec3(GI_AROUND_MAX))) / rays;
    // The RT tab's GI colour: the bounce's colour beyond its grey, strengthened (1 as the blocks give it; more, a red carpet's light
    // redder on the white wall beside it, grey light as it is).
    float grey = dot(bounce, LUMA);
    bounce = max(vec3(grey) + (bounce - vec3(grey)) * opt_rt_gi_color, vec3(0.0));
    if (glass) bounce += glassLight(world, normal, rl_light(p));
    float sky = ao ? open / rays : 1.0;
    if (gi) sky = mix(sky, escaped / rays, opt_rt_gi_sky * skyNear(rl_light(p).y));
    rl_write(p, vec4(sqrt(clamp(bounce / GI_RANGE, 0.0, 1.0)), sky));
}
