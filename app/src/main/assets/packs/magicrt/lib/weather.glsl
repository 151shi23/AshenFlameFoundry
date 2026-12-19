#ifndef MAGICRT_WEATHER
#define MAGICRT_WEATHER

struct Weather {
    float overcast;
    float darken;
    float rain;
    float storm;
};

// The game's own rain, with the World tab's weather on Game (ml_Rain.x: 0 to 1 as it comes and goes).
float gameRain() {
    return ml_Weather == ML_WEATHER_GAME ? clamp(ml_Rain.x, 0.0, 1.0) : 0.0;
}

Weather currentWeather() {
    if (ml_Weather == ML_WEATHER_CLOUDY) return Weather(0.45, 0.08, 0.0, 0.0);
    if (ml_Weather == ML_WEATHER_RAIN) return Weather(0.85, 0.22, 1.0, 0.0);
    if (ml_Weather == ML_WEATHER_STORM) return Weather(1.0, 0.34, 1.6, 1.0);
    // The game's rain: as the Rain weather, without its darkening (the game's own daylight falls with it already).
    float r = gameRain();
    return Weather(0.85 * r, 0.0, r, 0.0);
}

// How hard it rains, 0 to 1 (a storm's counts as 1).
float rainLevel() {
    return min(currentWeather().rain, 1.0);
}

// How wet the world is, 0 to 1: it follows the rain, and dries a while after it stops (ml_Rain.y).
float wetLevel() {
    return clamp(ml_Rain.y, 0.0, 1.0);
}

float cloudCoverage() {
    if (ml_Weather == ML_WEATHER_CLEAR) return opt_cloud_coverage * 0.45;
    if (ml_Weather == ML_WEATHER_CLOUDY) return max(opt_cloud_coverage, 0.72);
    if (ml_Weather == ML_WEATHER_RAIN) return max(opt_cloud_coverage, 0.86);
    if (ml_Weather == ML_WEATHER_STORM) return max(opt_cloud_coverage, 0.93);
    return mix(opt_cloud_coverage, max(opt_cloud_coverage, 0.86), gameRain());
}

float cloudDensityScale() {
    if (ml_Weather == ML_WEATHER_CLEAR) return 0.6;
    if (ml_Weather == ML_WEATHER_CLOUDY) return 1.25;
    if (ml_Weather == ML_WEATHER_RAIN) return 1.6;
    if (ml_Weather == ML_WEATHER_STORM) return 2.0;
    return mix(1.0, 1.6, gameRain());
}

float cloudAlbedo() {
    if (ml_Weather == ML_WEATHER_CLOUDY) return 0.88;
    if (ml_Weather == ML_WEATHER_RAIN) return 0.5;
    if (ml_Weather == ML_WEATHER_STORM) return 0.32;
    return mix(1.0, 0.5, gameRain());
}

float hash11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

float lightningFlash() {
    if (ml_Weather != ML_WEATHER_STORM || opt_lightning < 0.5) return 0.0;
    float slot = floor(ml_Time * 1.5);
    if (hash11(slot) < 0.88) return 0.0;
    float f = fract(ml_Time * 1.5);
    float strike = exp(-f * 18.0);
    float restrike = step(0.18, f) * exp(-max(f - 0.18, 0.0) * 22.0) * 0.7;
    return clamp(strike + restrike, 0.0, 1.0);
}

#endif
