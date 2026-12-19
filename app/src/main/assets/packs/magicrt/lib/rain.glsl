#ifndef MAGICRT_RAIN
#define MAGICRT_RAIN

#include "lib/time.glsl"
#include "lib/noise.glsl"

// The rain falling (Bliss's look, our own take on it: the game's own drops are relit away with the terrain they fall over). Curtains of
// streaks around the camera, a few blocks apart and each further one finer and fainter, fixed in the world as the camera turns and
// slanted by the wind; behind what the eye sees nearer they are not drawn, nor where the sky does not reach (under a roof, in a cave).
const int RAIN_CURTAINS = 5;
const float RAIN_NEAR = 1.6;       // blocks: the nearest curtain, each next 1.65 times as far
const float RAIN_SPEED = 11.0;     // blocks a second
const float RAIN_PERIOD = 2.6;     // blocks between drops down a column
const float RAIN_LENGTH = 0.55;    // blocks: a falling drop's streak
const float RAIN_WIDTH = 0.0035;   // blocks
const float RAIN_SPACING = 0.22;   // blocks between columns on the nearest curtain
const float RAIN_FILL = 0.55;      // of the columns that hold drops
const float RAIN_SLANT = 0.08;     // blocks sideways a block down: the wind
const float RAIN_SHOWING = 0.35;   // how much of what is behind a streak it hides

// How much of a streak the view ray `dir` meets out to `reach` blocks (a pixel's share: a far streak dims rather than flickers).
float rainCurtains(vec3 dir, float reach) {
    float level = length(dir.xz);
    if (level < 0.08) return 0.0;
    float turn = atan(dir.z, dir.x) / 6.2831853 + 0.5;
    float pixel = 2.0 / (ml_Proj[1][1] * ml_Resolution.y);
    float sum = 0.0;
    float radius = RAIN_NEAR;
    for (int k = 0; k < RAIN_CURTAINS; k++) {
        float t = radius / level;
        if (t > reach) break;
        float height = dir.y * t + ml_CameraPos.y;
        float columns = max(floor(6.2831853 * radius / (RAIN_SPACING * (1.0 + 0.25 * float(k)))), 8.0);
        float a = turn * columns + height * RAIN_SLANT * columns / (6.2831853 * radius);
        float column = floor(a);
        vec3 h = hash33(vec3(mod(column, columns), float(k) * 7.31, 3.3));
        if (h.z < RAIN_FILL) {
            float x = (fract(a) - (0.25 + 0.5 * h.x)) * 6.2831853 * radius / columns;
            float y = fract((height + ml_Time * RAIN_SPEED * (0.85 + 0.3 * h.y)) / RAIN_PERIOD + h.y * 7.0) * RAIN_PERIOD;
            if (y < RAIN_LENGTH) {
                float width = max(RAIN_WIDTH, pixel * t * 0.7);
                sum += (RAIN_WIDTH / width) * exp(-x * x / (width * width)) * (1.0 - y / RAIN_LENGTH) * (1.0 - 0.12 * float(k));
            }
        }
        radius *= 1.65;
    }
    return sum;
}

// The rain over the picture along `dir` (`reach` the distance to what the pixel shows, `open` how much the sky reaches it), and the
// lightning's flash. A streak shows the sky's light, as a drop does, over what is behind it.
vec3 applyWeatherOverlay(vec3 linearColor, vec3 dir, float reach, float open, float flash) {
    float rain = rainLevel() * opt_rain_streaks * open;
    if (rain > 0.0) {
        float streak = clamp(rainCurtains(dir, reach), 0.0, 1.0) * rain;
        vec3 light = ambientLight() * 0.9 + vec3(0.015);
        linearColor = mix(linearColor, max(light, linearColor * 1.1), streak * RAIN_SHOWING);
    }
    return linearColor * (1.0 + flash * 1.2) + flash * vec3(0.04, 0.045, 0.055);
}

#endif
