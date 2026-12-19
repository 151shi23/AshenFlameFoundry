#include "lib/translucent_gbuffer.glsl"

uniform sampler2D ml_RayShadow;
uniform sampler2D ray_torch;

const float NO_SURFACE = -1.0e4;
// ray_torch.glsl's: the distance's range in its g and b.
const float RAY_TORCH_FAR = 256.0;
const float RAY_LIGHT_BLUR = 1.3;  // ray_torch texels: its rays (new each frame) joined into a soft shadow
const float SUN_BLUR_SHARP = 0.6;  // ml_RayShadow texels: the blur of a shadow cast from close by (sharp) and of one cast from far
const float SUN_BLUR_SOFT = 1.6;   // (soft), its rays (towards points over the sun's disc, turned anew each frame) joined
const float SUN_CONE = 0.0047;     // radians: the sun's angular radius (the runtime's sun pass's)
const float SUN_BLOCKER_FAR = 64.0;  // blocks: the sun pass's encoding of how far what shades a pixel is (a: the square root of its share)
const float FRESH_WEIGHT = 0.15;   // this frame's share of the steadied shadows

// A texel's distance from the eye, as ray_torch and the runtime's sun pass give it in g and b (sixteen bits over RAY_TORCH_FAR).
float torchDistance(vec4 s) {
    return (floor(s.g * 255.0 + 0.5) * 256.0 + floor(s.b * 255.0 + 0.5)) / 65535.0 * RAY_TORCH_FAR;
}

// A neighbour at `d` blocks from the eye is this surface (at `distance`) when near it: its share, 0 for another surface.
float sameSurface(float d, float distance) {
    return exp(-abs(d - distance) / (0.05 + 0.03 * distance));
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
const float RAY_LIGHT_STEP = exp(-1.0 / (RAY_LIGHT_BLUR * RAY_LIGHT_BLUR));
const float SUN_SHARP_STEP = exp(-1.0 / (SUN_BLUR_SHARP * SUN_BLUR_SHARP));
const float SUN_SOFT_STEP = exp(-1.0 / (SUN_BLUR_SOFT * SUN_BLUR_SOFT));

// The torch rays (traced at the ray passes' size, the RT tab's Ray count of rays a light, new each frame) smoothed to the screen: a 4x4
// Gaussian that leaves out texels at another distance, so the light of a wall does not bleed onto the floor in front of it (the Windows
// pack's rayLightFiltered); and the range they span over this surface, for the history.
float torchVisibility(float distance, out float low, out float high) {
    ivec2 size = textureSize(ray_torch, 0);
    vec2 p = vUv * vec2(size) - 0.5;
    ivec2 base = ivec2(floor(p));
    vec2 f = p - vec2(base);
    vec2 blurX0 = gaussianStart(f.x, RAY_LIGHT_BLUR);
    vec2 blurY = gaussianStart(f.y, RAY_LIGHT_BLUR);
    float sum = 0.0;
    float weight = 0.0;
    low = 1.0;
    high = 0.0;
    for (int y = -1; y <= 2; y++) {
        vec2 blurX = blurX0;
        for (int x = -1; x <= 2; x++) {
            vec4 s = texelFetch(ray_torch, clamp(base + ivec2(x, y), ivec2(0), size - 1), 0);
            float same = sameSurface(torchDistance(s), distance);
            float w = blurX.x * blurY.x * same;
            sum += s.r * w;
            weight += w;
            if (same > 0.3) {
                low = min(low, s.r);
                high = max(high, s.r);
            }
            blurX = gaussianNext(blurX, RAY_LIGHT_STEP);
        }
        blurY = gaussianNext(blurY, RAY_LIGHT_STEP);
    }
    float v = weight > 1.0e-4 ? sum / weight : 1.0;
    if (low > high) {
        low = v;
        high = v;
    }
    return v;
}

// The sun's traced shadow (ml_RayShadow: half the RT tab's Ray count of rays a pixel, towards points over the sun's disc, turned anew
// each frame) over this surface: a 4x4 Gaussian of it, texels at another distance left out, as wide as the shadow's own soft edge is
// there (contact hardening: the sun's disc seen past what shades it, from how far that is, the sun pass's a, over the shaded texels round
// it; sharp where the caster touches, softer the further it is); and the range they span (wide enough that the frames before stay in it:
// a few texels' rays agreeing by chance must not throw them away, or the edge stays speckled). The sharpest and the softest blur are both
// taken in the one look at the texels, and mixed.
float sunShadow(float distance, out float low, out float high) {
    ivec2 size = textureSize(ml_RayShadow, 0);
    vec2 at = vUv * vec2(size) - 0.5;
    ivec2 base = ivec2(floor(at));
    vec2 f = at - vec2(base);
    vec2 sharpX0 = gaussianStart(f.x, SUN_BLUR_SHARP);
    vec2 softX0 = gaussianStart(f.x, SUN_BLUR_SOFT);
    vec2 sharpY = gaussianStart(f.y, SUN_BLUR_SHARP);
    vec2 softY = gaussianStart(f.y, SUN_BLUR_SOFT);
    float sharpSum = 0.0;
    float sharpWeight = 0.0;
    float softSum = 0.0;
    float softWeight = 0.0;
    float blocker = 0.0;
    float blockerWeight = 0.0;
    low = 1.0;
    high = 0.0;
    for (int y = -1; y <= 2; y++) {
        vec2 sharpX = sharpX0;
        vec2 softX = softX0;
        for (int x = -1; x <= 2; x++) {
            vec4 texel = texelFetch(ml_RayShadow, clamp(base + ivec2(x, y), ivec2(0), size - 1), 0);
            float same = sameSurface(torchDistance(texel), distance);  // its distance, the sun pass's g and b
            float sharpW = sharpX.x * sharpY.x * same;
            float softW = softX.x * softY.x * same;
            float s = texel.r;
            sharpSum += s * sharpW;
            sharpWeight += sharpW;
            softSum += s * softW;
            softWeight += softW;
            float shaded = (1.0 - s) * softW;
            blocker += texel.a * texel.a * shaded;
            blockerWeight += shaded;
            if (same > 0.3) {
                low = min(low, s);
                high = max(high, s);
            }
            sharpX = gaussianNext(sharpX, SUN_SHARP_STEP);
            softX = gaussianNext(softX, SUN_SOFT_STEP);
        }
        sharpY = gaussianNext(sharpY, SUN_SHARP_STEP);
        softY = gaussianNext(softY, SUN_SOFT_STEP);
    }
    float alone = texture(ml_RayShadow, vUv).r;
    float sharp = sharpWeight > 1.0e-4 ? sharpSum / sharpWeight : alone;
    float soft = softWeight > 1.0e-4 ? softSum / softWeight : alone;
    // The soft edge's width (the sun's disc past the caster) over a sun pass texel's here: twice the blur's, between the two.
    float penumbra = blockerWeight > 1.0e-4 ? 2.0 * SUN_CONE * SUN_BLOCKER_FAR * blocker / blockerWeight : 0.0;
    float texelWidth = distance * 2.0 / (ml_Proj[1][1] * float(size.y));
    float blur = 0.5 * penumbra / max(texelWidth, 1.0e-4);
    float v = mix(sharp, soft, clamp((blur - SUN_BLUR_SHARP) / (SUN_BLUR_SOFT - SUN_BLUR_SHARP), 0.0, 1.0));
    if (low > high) {
        low = v;
        high = v;
    }
    return v;
}

// r: the torch light's visibility (1 without rays), plus 2 where a translucent surface covers the pixel; g the water's surface height;
// b the cloud shadow; a the ray-traced sun shadow, -1 without rays (or with the RT tab's Sun shadows off: the shadow map's then). The
// traced ones steadied over frames: blended with what this surface held last frame (found where it was then, the camera's move and turn
// undone), held inside the range the rays around it span now, so they settle soft and nothing old smears.
void main() {
    vec4 normal = texture(ml_TranslucentNormal, vUv);
    bool covered = normal.a > 0.5;
    float surfaceY = NO_SURFACE;
    if (covered && opt_water > 0.5 && waterTint(texture(ml_TranslucentTint, vUv).rgb) &&
        normalize(normal.xyz * 2.0 - 1.0).y >= 0.9) {
        float depth = texture(ml_TranslucentDepth, vUv).r;
        surfaceY = (ml_InvView * vec4(ml_viewPos(vUv, depth), 1.0)).y;
    }
    float torch = 1.0;
    float sun = -1.0;
    float depth = texture(ml_SceneDepth, vUv).r;
    if (ml_raysActive() && !ml_isSky(depth)) {
        vec3 viewPos = ml_viewPos(vUv, depth);
        float distance = length(viewPos);
        float torchLow = 1.0;
        float torchHigh = 1.0;
        float sunLow = 1.0;
        float sunHigh = 1.0;
        bool torchLit = texture(ml_TerrainLight, vUv).x > 0.0;
        if (torchLit) torch = torchVisibility(distance, torchLow, torchHigh);
        bool sunTraced = opt_rt_sun > 0.5;
        if (sunTraced) sun = sunShadow(distance, sunLow, sunHigh);
        vec3 world = (ml_InvView * vec4(viewPos, 1.0)).xyz;
        vec4 clip = ml_PrevViewProj * vec4(world + ml_CameraPos - ml_PrevCameraPos, 1.0);
        vec2 prev = clip.w > 0.0 ? clip.xy / clip.w * 0.5 + 0.5 : vec2(-1.0);
        if (ml_Frame != 0 && all(greaterThanEqual(prev, vec2(0.0))) && all(lessThanEqual(prev, vec2(1.0)))) {
            vec4 last = texture(prev_seabed, prev);
            float lastTorch = last.r - (last.r > 1.5 ? 2.0 : 0.0);
            if (torchLit) torch = mix(clamp(lastTorch, torchLow, torchHigh), torch, FRESH_WEIGHT);
            if (sunTraced && last.a >= 0.0) sun = mix(clamp(last.a, sunLow, sunHigh), sun, FRESH_WEIGHT);
        }
    }
    fragColor = vec4(torch + (covered ? 2.0 : 0.0), surfaceY, texture(pass_cloud_shadow, vUv).r, sun);
}
