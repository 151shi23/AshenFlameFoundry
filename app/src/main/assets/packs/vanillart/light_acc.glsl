// VanillaRT: the rays' light for lit.glsl, filtered to the screen and steadied over frames. ray_light (the torches' light), the sun's
// shadow (ml_RayShadow) and the bounced light and the occlusion (ray_gi, already steadied and filtered wider at half size by gi_acc and
// gi_wide) are read around each pixel leaving out texels at another distance (a wall's light does not bleed onto the floor in front of it); blended with what this surface held last frame (found where it
// was then, the camera's move and turn undone) and that held inside the range the rays around it span now (so nothing old smears), the
// few rays a frame settle into smooth light. The light shafts (ray_shafts, a quarter size) are light along a view ray: blended along the
// view direction, as the sky is.
//
// Out 0: rgb the light the rays bring a surface besides the sun's and the sky's (the torches', the bounce: what the albedo multiplies), a
// how much the sun reaches. Out 1: rgb the light shafts (linear, over the picture), a the ambient occlusion.
uniform sampler2D ray_light;
uniform sampler2D ray_shafts;
uniform sampler2D ml_RayShadow;  // the sun's shadow, the runtime's, at every ray pixel (pack.ini ray_sun_scale)
layout(location = 1) out vec4 shaftsAndOcclusion;

const vec3 TORCH_COLOR = vec3(1.0, 0.66, 0.36);  // lit.glsl's
const float LIGHT_RANGE = 4.0;   // ray_light.glsl's encoding
const float LIGHT_FAR = 256.0;
const float LIGHT_BLUR = 1.4;  // ray_light texels: its rays (new each frame) joined into a soft shadow
const float SUN_BLUR_SHARP = 0.6;  // ml_RayShadow texels: the blur of a shadow cast from close by (sharp) and of one cast from far
const float SUN_BLUR_SOFT = 1.6;   // (soft), its rays (towards points over the sun's disc, turned anew each frame) joined
const float SUN_CONE = 0.0047;     // radians: the sun's angular radius (the runtime's sun pass's)
const float SUN_BLOCKER_FAR = 64.0;  // blocks: the sun pass's encoding of how far what shades a pixel is (a: the square root of its share)
const float SHAFT_RANGE = 2.0;   // ray_shafts.glsl's
const float FRESH_WEIGHT = 0.15;
const float SHAFT_FRESH_WEIGHT = 0.12;
const float DEPTH_KEEP = 0.04;   // a neighbour's share of the distance off this pixel's, past which it is another surface

float lightDistance(vec4 s) {
    return (floor(s.g * 255.0 + 0.5) * 256.0 + floor(s.b * 255.0 + 0.5)) / 65535.0 * LIGHT_FAR;
}

// A 4x4 Gaussian stepped tap by tap (the 2D one is the product of its row's and its column's): the first tap's weight along one axis
// (taps -1 to 2 texels from the pixel's, `f` its place in that texel) and its ratio to the next; each step on multiplies the weight by
// the ratio and the ratio by the blur's own constant step (exp(-1 / blur²)). Two exp's an axis in place of one a tap, and no arrays
// (which the phone's compiler keeps in memory, slower than the exp's).
vec2 gaussianStart(float f, float blur) {
    float k = 0.5 / (blur * blur);
    float d = -1.0 - f;
    return vec2(exp(-d * d * k), exp(-(2.0 * d + 1.0) * k));
}
vec2 gaussianNext(vec2 g, float step) {
    return vec2(g.x * g.y, g.y * step);
}
const float LIGHT_STEP = exp(-1.0 / (LIGHT_BLUR * LIGHT_BLUR));
const float SUN_SHARP_STEP = exp(-1.0 / (SUN_BLUR_SHARP * SUN_BLUR_SHARP));
const float SUN_SOFT_STEP = exp(-1.0 / (SUN_BLUR_SOFT * SUN_BLUR_SOFT));

// The sun's shadow over this surface (ml_RayShadow: half the RT tab's Ray count of rays a pixel, towards points over the sun's disc,
// turned anew each frame): a 4x4 Gaussian of it around the pixel, a texel at another distance (another surface) left out, as wide as the
// shadow's own soft edge is there (contact hardening: the sun's disc seen past what shades it, from how far that is, the sun pass's a,
// over the shaded texels round it; sharp where the caster touches, softer the further it is); and the range those span (wide enough that
// the frames before stay in it: a few texels' rays agreeing by chance must not throw them away, or the edge stays speckled). The
// sharpest and the softest blur are both taken in the one look at the texels, and mixed. Gathered tap by tap (sunTap), with the
// torches' filter when ray_light is the same size (the same texels, each one's share of this surface read once), else by sunShadow.
struct SunSums {
    float sharpSum;
    float sharpWeight;
    float softSum;
    float softWeight;
    float blocker;
    float blockerWeight;
    float low;
    float high;
};

SunSums sunStart() {
    return SunSums(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0);
}

void sunTap(inout SunSums a, vec4 texel, float same, float sharpW, float softW) {
    float s = texel.r;
    a.sharpSum += s * sharpW;
    a.sharpWeight += sharpW;
    a.softSum += s * softW;
    a.softWeight += softW;
    float shaded = (1.0 - s) * softW;
    a.blocker += texel.a * texel.a * shaded;
    a.blockerWeight += shaded;
    if (same > 0.3) {
        a.low = min(a.low, s);
        a.high = max(a.high, s);
    }
}

float sunResolve(SunSums a, float distance, ivec2 size, out float low, out float high) {
    float alone = texture(ml_RayShadow, vUv).r;
    float sharp = a.sharpWeight > 1.0e-4 ? a.sharpSum / a.sharpWeight : alone;
    float soft = a.softWeight > 1.0e-4 ? a.softSum / a.softWeight : alone;
    // The soft edge's width (the sun's disc past the caster) over a sun pass texel's here: twice the blur's, between the two.
    float penumbra = a.blockerWeight > 1.0e-4 ? 2.0 * SUN_CONE * SUN_BLOCKER_FAR * a.blocker / a.blockerWeight : 0.0;
    float texelWidth = distance * 2.0 / (ml_Proj[1][1] * float(size.y));
    float blur = 0.5 * penumbra / max(texelWidth, 1.0e-4);
    float sun = mix(sharp, soft, clamp((blur - SUN_BLUR_SHARP) / (SUN_BLUR_SOFT - SUN_BLUR_SHARP), 0.0, 1.0));
    low = a.low;
    high = a.high;
    if (low > high) {
        low = sun;
        high = sun;
    }
    return sun;
}

float sunShadow(float distance, out float low, out float high) {
    ivec2 size = textureSize(ml_RayShadow, 0);
    vec2 at = vUv * vec2(size) - 0.5;
    ivec2 base = ivec2(floor(at));
    vec2 f = at - vec2(base);
    SunSums a = sunStart();
    vec2 sharpX0 = gaussianStart(f.x, SUN_BLUR_SHARP);
    vec2 softX0 = gaussianStart(f.x, SUN_BLUR_SOFT);
    vec2 sharpY = gaussianStart(f.y, SUN_BLUR_SHARP);
    vec2 softY = gaussianStart(f.y, SUN_BLUR_SOFT);
    for (int y = -1; y <= 2; y++) {
        vec2 sharpX = sharpX0;
        vec2 softX = softX0;
        for (int x = -1; x <= 2; x++) {
            vec4 texel = texelFetch(ml_RayShadow, clamp(base + ivec2(x, y), ivec2(0), size - 1), 0);
            float same = exp(-abs(lightDistance(texel) - distance) / (0.05 + 0.03 * distance));  // its distance, the sun pass's g and b
            sunTap(a, texel, same, sharpX.x * sharpY.x * same, softX.x * softY.x * same);
            sharpX = gaussianNext(sharpX, SUN_SHARP_STEP);
            softX = gaussianNext(softX, SUN_SOFT_STEP);
        }
        sharpY = gaussianNext(sharpY, SUN_SHARP_STEP);
        softY = gaussianNext(softY, SUN_SOFT_STEP);
    }
    return sunResolve(a, distance, size, low, high);
}

bool onScreen(vec2 uv) {
    return all(greaterThanEqual(uv, vec2(0.0))) && all(lessThanEqual(uv, vec2(1.0)));
}

// The shafts: a 3x3 tent of this frame's march, blended with last frame's along the view direction, held in the range around it.
vec3 shafts() {
    vec2 texel = 1.0 / vec2(textureSize(ray_shafts, 0));
    vec3 sum = vec3(0.0);
    float weight = 0.0;
    vec3 low = vec3(1.0e9);
    vec3 high = vec3(0.0);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec3 s = texture(ray_shafts, vUv + vec2(float(x), float(y)) * texel).rgb;
            s = s * s * SHAFT_RANGE;
            float w = (x == 0 ? 2.0 : 1.0) * (y == 0 ? 2.0 : 1.0);
            sum += s * w;
            weight += w;
            low = min(low, s);
            high = max(high, s);
        }
    }
    vec3 now = sum / weight;
    vec3 dir = normalize(mat3(ml_InvView) * ml_viewPos(vUv, 1.0));
    vec4 clip = ml_PrevViewProj * vec4(dir, 0.0);
    vec2 prev = clip.w > 0.0 ? clip.xy / clip.w * 0.5 + 0.5 : vec2(-1.0);
    if (ml_Frame == 0 || !onScreen(prev)) return now;
    vec3 history = texture(prev_light_acc_1, prev).rgb;
    return mix(clamp(history, low, high), now, SHAFT_FRESH_WEIGHT);
}

void main() {
    float depth = texture(ml_SceneDepth, vUv).r;
    if (!ml_raysActive() || ml_isSky(depth)) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        shaftsAndOcclusion = vec4(ml_raysActive() ? shafts() : vec3(0.0), 1.0);
        return;
    }
    vec3 viewPos = ml_viewPos(vUv, depth);
    float distance = length(viewPos);
    // The torches' light, a 4x4 Gaussian of ray_light, over this surface; the sun's, ml_RayShadow's, in the same look at the texels when
    // the two are the same size (as pack.ini has them: each tap's share of this surface read once), else by sunShadow.
    ivec2 size = textureSize(ray_light, 0);
    bool together = textureSize(ml_RayShadow, 0) == size;
    vec2 at = vUv * vec2(size) - 0.5;
    ivec2 base = ivec2(floor(at));
    vec2 f = at - vec2(base);
    float torch = 0.0;
    float torchWeight = 0.0;
    float sun = 1.0;
    float torchLow = 1.0e9;
    float torchHigh = 0.0;
    float sunLow = 1.0;
    float sunHigh = 0.0;
    SunSums sums = sunStart();
    vec2 lightX0 = gaussianStart(f.x, LIGHT_BLUR);
    vec2 sharpX0 = gaussianStart(f.x, SUN_BLUR_SHARP);
    vec2 softX0 = gaussianStart(f.x, SUN_BLUR_SOFT);
    vec2 lightY = gaussianStart(f.y, LIGHT_BLUR);
    vec2 sharpY = gaussianStart(f.y, SUN_BLUR_SHARP);
    vec2 softY = gaussianStart(f.y, SUN_BLUR_SOFT);
    for (int y = -1; y <= 2; y++) {
        vec2 lightX = lightX0;
        vec2 sharpX = sharpX0;
        vec2 softX = softX0;
        for (int x = -1; x <= 2; x++) {
            ivec2 t = clamp(base + ivec2(x, y), ivec2(0), size - 1);
            vec4 s = texelFetch(ray_light, t, 0);
            float same = exp(-abs(lightDistance(s) - distance) / (0.05 + 0.03 * distance));
            float irradiance = s.r * s.r * LIGHT_RANGE;
            float w = lightX.x * lightY.x * same;
            torch += irradiance * w;
            torchWeight += w;
            if (same > 0.3) {
                torchLow = min(torchLow, irradiance);
                torchHigh = max(torchHigh, irradiance);
            }
            if (together) sunTap(sums, texelFetch(ml_RayShadow, t, 0), same, sharpX.x * sharpY.x * same, softX.x * softY.x * same);
            lightX = gaussianNext(lightX, LIGHT_STEP);
            sharpX = gaussianNext(sharpX, SUN_SHARP_STEP);
            softX = gaussianNext(softX, SUN_SOFT_STEP);
        }
        lightY = gaussianNext(lightY, LIGHT_STEP);
        sharpY = gaussianNext(sharpY, SUN_SHARP_STEP);
        softY = gaussianNext(softY, SUN_SOFT_STEP);
    }
    torch = torchWeight > 1.0e-4 ? torch / torchWeight : 0.0;
    if (torchLow > torchHigh) {
        torchLow = torch;
        torchHigh = torch;
    }
    sun = together ? sunResolve(sums, distance, size, sunLow, sunHigh) : sunShadow(distance, sunLow, sunHigh);
    // The bounce and the occlusion, smooth already (gi_acc, gi_wide): the 2x2 of gi_wide round the pixel, bilinear, a texel on another
    // surface (another distance, read from the scene's depth) left out; and the range those span.
    ivec2 giSize = textureSize(pass_gi_wide, 0);
    vec2 giAt = vUv * vec2(giSize) - 0.5;
    ivec2 giBase = ivec2(floor(giAt));
    vec2 giF = giAt - vec2(giBase);
    vec4 gi = vec4(0.0);
    float giWeight = 0.0;
    vec4 giLow = vec4(1.0e9);
    vec4 giHigh = vec4(-1.0e9);
    for (int i = 0; i < 4; i++) {
        ivec2 o = ivec2(i & 1, i >> 1);
        ivec2 t = clamp(giBase + o, ivec2(0), giSize - 1);
        vec2 uv = (vec2(t) + 0.5) / vec2(giSize);
        float d = length(ml_viewPos(uv, texture(ml_SceneDepth, uv).r));
        if (abs(d - distance) > DEPTH_KEEP * distance + 0.1) continue;
        vec4 s = texelFetch(pass_gi_wide, t, 0);
        vec2 wxy = mix(1.0 - giF, giF, vec2(o));
        float w = wxy.x * wxy.y + 1.0e-3;
        gi += s * w;
        giWeight += w;
        giLow = min(giLow, s);
        giHigh = max(giHigh, s);
    }
    if (giWeight > 0.0) {
        gi /= giWeight;
    } else {
        gi = vec4(0.0, 0.0, 0.0, 1.0);
    }
    if (any(greaterThan(giLow, giHigh))) {
        giLow = gi;
        giHigh = gi;
    }
    vec3 torchLight = TORCH_COLOR * opt_torch_light;
    vec4 now = vec4(torchLight * torch + gi.rgb, sun);
    vec4 low = vec4(torchLight * torchLow + giLow.rgb, sunLow);
    vec4 high = vec4(torchLight * torchHigh + giHigh.rgb, sunHigh);
    // Where this surface was last frame: its place relative to the camera then, through last frame's view.
    vec3 world = (ml_InvView * vec4(viewPos, 1.0)).xyz;
    vec4 clip = ml_PrevViewProj * vec4(world + ml_CameraPos - ml_PrevCameraPos, 1.0);
    vec2 prev = clip.w > 0.0 ? clip.xy / clip.w * 0.5 + 0.5 : vec2(-1.0);
    vec4 light = now;
    if (ml_Frame != 0 && onScreen(prev)) light = mix(clamp(texture(prev_light_acc, prev), low, high), now, FRESH_WEIGHT);
    fragColor = light;
    // The occlusion as gi_acc steadied it already.
    shaftsAndOcclusion = vec4(shafts(), opt_rt_ao > 0.5 || opt_rt_gi > 0.5 ? gi.a : 1.0);
}
