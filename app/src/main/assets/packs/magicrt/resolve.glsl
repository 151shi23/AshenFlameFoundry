#include "lib/fog.glsl"
#include "lib/rain.glsl"
#include "lib/water_medium.glsl"

bool passthroughDebug() {
    return opt_debug_view > 5.5 && opt_debug_view < 6.5;
}

// ---- under water: specks the water carries, catching the light ----
const float MOTE_CELL = 1.6;         // blocks: the grid the specks sit in, one in most cells
const float MOTE_REACH = 9.0;        // blocks from the eye
const int MOTE_CELLS = 14;           // cells a view ray crosses at most out to the reach
const float MOTE_RADIUS = 0.006;     // blocks
const float MOTE_SHARE = 0.7;        // of the cells that hold one
const float MOTE_SHAFT_GAIN = 8.0;   // a speck in the shafts' light, against the shafts there
const float MOTE_WATER_GAIN = 1.5;   // and in the water's own light, against the water's

// How much of a speck's light the view ray `dir` meets out to `reach` blocks: each speck a soft disc in the world, never under a pixel
// across (a far one dims rather than flickers), faded close to the eye (out of focus), dimmed by the water between (`extinct`). The specks
// sit in a grid in the world, so they stay where they are as the camera moves, swaying a little.
float motes(vec3 dir, float reach, float extinct) {
    vec3 origin = ml_CameraPos / MOTE_CELL;
    vec3 cell = floor(origin);
    vec3 stepDir = vec3(greaterThanEqual(dir, vec3(0.0))) * 2.0 - 1.0;
    vec3 inv = 1.0 / max(abs(dir), vec3(1.0e-5));
    vec3 tMax = (stepDir * (cell - origin) + max(stepDir, 0.0)) * inv;
    float limit = reach / MOTE_CELL;
    float pixel = 2.0 / (ml_Proj[1][1] * ml_Resolution.y);
    float surface = waterSurfaceKnown() ? waterSurfaceY() : 1.0e4;
    float sum = 0.0;
    for (int i = 0; i < MOTE_CELLS; i++) {
        vec3 h = hash33(cell);
        float k = hash33(cell + 17.31).x;
        if (k < MOTE_SHARE) {
            vec3 sway = 0.1 * vec3(sin(ml_Time * (0.31 + 0.2 * h.x) + 6.2831853 * h.y), sin(ml_Time * (0.23 + 0.2 * h.y) + 6.2831853 * h.z),
                                   cos(ml_Time * (0.27 + 0.2 * h.z) + 6.2831853 * h.x));
            vec3 mote = (cell + 0.2 + 0.6 * h + sway) * MOTE_CELL - ml_CameraPos;
            float along = dot(mote, dir);
            if (along > 0.2 && along < reach && mote.y < surface) {
                float size = MOTE_RADIUS * (0.6 + 0.8 * fract(k * 7.31));
                float spread = max(size, pixel * along * 0.75);
                vec3 off = mote - dir * along;
                float share = size / spread;
                float twinkle = 0.55 + 0.45 * sin(ml_Time * (1.3 + 2.0 * h.z) + 40.0 * k);
                sum += share * share * exp(-dot(off, off) / (spread * spread)) * twinkle * smoothstep(0.2, 1.2, along) * exp(-extinct * along);
            }
        }
        float next = min(tMax.x, min(tMax.y, tMax.z));
        if (next > limit) break;
        vec3 axis = vec3(lessThanEqual(tMax, vec3(next)));
        cell += stepDir * axis;
        tMax += inv * axis;
    }
    return sum;
}

// ---- the lens, as the camera comes up out of the water (and goes in) ----
const float LENS_SHEET = 0.8;   // seconds the sheet of water takes to run off the screen
const float LENS_LIFE = 3.2;    // seconds until the last trickle has dried
const float LENS_SPLASH = 0.7;  // seconds the splash going in takes to settle
const float LENS_COLUMNS = 22.0;

// The water on the lens just out of the water: a sheet that runs down off the screen, its top edge wavy and holding on longer in places,
// bending what is behind it as it flows; then trickles that run down after it, each a drop with its trail, drying one by one. Where to
// read the picture at `uv` (xy, bent by the water) and how it is shaded (z: how much water is over it, w: its glint, a share of the light).
vec4 lensWater(vec2 uv) {
    float t = ml_Water.w;
    float aspect = ml_Resolution.x / ml_Resolution.y;
    vec2 offset = vec2(0.0);
    float water = 0.0;
    float glint = 0.0;
    // The sheet.
    float f = t / LENS_SHEET;
    if (f < 1.6) {
        float hold = valueNoise(vec3(uv.x * aspect * 2.3, 0.0, 7.0));
        float front = 1.05 - f * (1.3 - 0.5 * hold) + 0.02 * sin(uv.x * aspect * 21.0 + f * 6.0) + 0.012 * sin(uv.x * aspect * 47.0 - f * 9.0);
        float thick = smoothstep(front + 0.012, front - 0.012, uv.y) * (1.0 - smoothstep(0.6, 1.6, f));
        vec2 q = vec2(uv.x * aspect * 38.0, uv.y * 5.0 + t * 6.0);
        offset += (vec2(valueNoise(vec3(q, 1.0)), valueNoise(vec3(q + 13.1, 2.0))) - 0.5) * 0.018 * thick;
        float rim = exp(-pow((uv.y - front) / 0.008, 2.0)) * (1.0 - smoothstep(1.0, 1.6, f));
        offset.y += rim * 0.01;
        water = thick * 0.8;
        glint = rim * 0.25;
    }
    // The trickles: one in some of the screen's columns, starting where the sheet left it and running down faster as it goes.
    float column = floor(uv.x * LENS_COLUMNS);
    vec3 h = hash33(vec3(column, 3.7, 1.1));
    float start = 0.25 + 0.7 * h.z;
    if (h.x < 0.6 && t > start) {
        float age = t - start;
        float top = 0.9 - 0.55 * h.x;
        float y = top - (0.08 + 0.25 * fract(h.y * 7.0)) * age - 0.12 * age * age;
        float radius = (0.006 + 0.008 * fract(h.z * 13.0)) * (1.0 - 0.5 * smoothstep(LENS_LIFE * 0.5, LENS_LIFE, t));
        float cx = (column + 0.25 + 0.5 * h.y) / LENS_COLUMNS;
        vec2 d = vec2((uv.x - cx) * aspect, (uv.y - y) * 0.85) / radius;
        float trail = (1.0 - smoothstep(0.25, 0.4, abs(d.x))) * step(y, uv.y) * step(uv.y, top) * (1.0 - smoothstep(0.0, 1.5, age));
        if (dot(d, d) < 1.0) {
            offset += -d * radius * 1.3 * vec2(1.0 / aspect, 1.0);
            water = max(water, 1.0);
            vec2 spot = d - vec2(-0.3, 0.35);
            glint = max(glint, 0.3 * exp(-dot(spot, spot) / 0.03));
        } else if (trail > 0.0) {
            offset.x -= sign(d.x) * 0.002 * trail;
            water = max(water, 0.4 * trail);
        }
    }
    float dry = 1.0 - smoothstep(LENS_LIFE * 0.7, LENS_LIFE, t);
    return vec4(clamp(uv + offset * dry, 0.0, 1.0), water * dry, glint * dry);
}

// Going in: the wobble, stronger for a moment (1 settled).
float splash() {
    float s = 1.0 - clamp(ml_Water.w / LENS_SPLASH, 0.0, 1.0);
    return 1.0 + 6.0 * s * s;
}

vec2 underwaterWobble(vec2 uv) {
    float aspect = ml_Resolution.x / ml_Resolution.y;
    float t = ml_Time;
    vec2 w = vec2(sin(23.0 * uv.y + 1.7 * t + sin(13.0 * aspect * uv.x + 0.9 * t)),
                  cos(19.0 * aspect * uv.x - 1.3 * t + sin(11.0 * uv.y + 1.1 * t)));
    return clamp(uv + 0.0018 * opt_wave_strength * (opt_lens_drops > 0.5 ? splash() : 1.0) * w / vec2(aspect, 1.0), 0.0, 1.0);
}

void main() {
    if (passthroughDebug()) {
        fragColor = vec4(texture(ml_SceneColor, vUv).rgb, 1.0);
        return;
    }
    bool submerged = cameraSubmerged();
    // Warps of the picture (the hand and HUD drawn after it): under water its wobble; just out of the water, the drops on the lens.
    bool warps = (ml_Flags & ML_FLAG_HUD_AFTER) != 0;
    vec2 uv = vUv;
    float lensWet = 0.0;
    float lensGlint = 0.0;
    if (submerged && warps) {
        uv = underwaterWobble(vUv);
    } else if (warps && opt_water > 0.5 && opt_lens_drops > 0.5 && ml_Water.x < 0.5 && ml_Water.w < LENS_LIFE) {
        vec4 lens = lensWater(vUv);
        uv = lens.xy;
        lensWet = lens.z;
        lensGlint = lens.w;
    }
    vec4 opaque = texture(pass_opaque, uv);
    if (opt_debug_view > 0.5) {
        fragColor = vec4(opaque.rgb, 1.0);
        return;
    }
    vec4 translucent = texture(pass_translucent, uv);
    bool covered = translucent.a > 0.0;
    vec3 linearColor = covered ? translucent.rgb : opaque.rgb + texture(pass_surface_ssr, uv).rgb;
    if (submerged) {
        float distance = 1.0e4;
        if (covered) distance = translucent.a;
        else if (opaque.a > 0.5) distance = length(ml_trueViewPos(uv, texture(ml_SceneDepth, uv).r));
        WaterMedium m = cameraWater();
        vec3 transmit = waterTransmit(m, distance);
        vec3 water = texture(pass_fog, uv).rgb;
        vec3 shafts = texture(pass_volumetric, uv).rgb;
        linearColor = linearColor * transmit + water * (1.0 - transmit) + shafts;
        // The specks in the water: bright in the shafts (and the lights' glow), faint in the water's own light.
        if (opt_water_particles > 0.0) {
            float specks = motes(viewRayWorld(uv), min(distance, MOTE_REACH), ml_luma(m.extinct));
            linearColor += (shafts * MOTE_SHAFT_GAIN + water * MOTE_WATER_GAIN) * specks * opt_water_particles;
        }
        fragColor = vec4(toDisplay(linearColor), 1.0);
        return;
    }
    if (covered || opaque.a > 0.5) {
        vec3 viewPos = ml_trueViewPos(uv, texture(ml_SceneDepth, uv).r);
        vec3 fogView = covered ? normalize(viewPos) * translucent.a : viewPos;
        linearColor = mix(linearColor, texture(pass_fog, uv).rgb, fogAmount(fogView));
    }
    if (!ml_inNether()) {
        linearColor += texture(pass_sun, uv).rgb + texture(pass_volumetric, uv).rgb;
        // The rain falls in front of what the pixel shows, where the sky reaches it (that surface's sky light; the sky's own: all).
        if (rainLevel() > 0.0 && opt_rain_streaks > 0.0) {
            float reach = 1.0e4;
            float sky = 1.0;
            if (covered) {
                reach = translucent.a;
                sky = texture(ml_TranslucentLight, uv).y;
            } else if (opaque.a > 0.5) {
                reach = length(ml_trueViewPos(uv, texture(ml_SceneDepth, uv).r));
                sky = texture(ml_TerrainLight, uv).y;
            }
            linearColor = applyWeatherOverlay(linearColor, viewRayWorld(uv), reach, smoothstep(0.8, 0.95, sky), lightningFlash());
        } else {
            linearColor = applyWeatherOverlay(linearColor, viewRayWorld(uv), 0.0, 0.0, lightningFlash());
        }
    }
    // Water on the lens: a little brighter where it lies (it scatters the light), its edges and drops catching it.
    linearColor = linearColor * (1.0 + 0.08 * lensWet) + lensGlint * (ml_luma(linearColor) * 1.5 + 0.08);
    fragColor = vec4(toDisplay(linearColor), 1.0);
}
