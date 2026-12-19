#ifndef MAGICRT_TERRAIN_LIGHT
#define MAGICRT_TERRAIN_LIGHT

#include "lib/lighting.glsl"
#include "lib/relight.glsl"
#include "lib/terrain_gbuffer.glsl"
#include "lib/nether.glsl"
#include "lib/pbr.glsl"
#include "lib/end.glsl"

const vec3 TORCH_COLOR = vec3(1.0, 0.66, 0.36);
const float TORCH_FALLOFF = 2.6;
const float MIN_LIGHT = 0.02;
const float FOLIAGE_WRAP = 0.5;
const float FOLIAGE_TRANSLUCENCY = 0.45;
const float SUN_SKY_GATE_LOW = 0.5;
const float SUN_SKY_GATE_HIGH = 0.95;
const float DIRECT_AO = 0.3;
const float NIGHT_DESATURATION = 0.35;
const float MOON_DIRECT = 0.6;
const float OVERCAST_DESATURATION = 0.4;

struct TerrainLight {
    vec3 ambient;
    vec3 direct;
    vec3 block;
};

// The light the surroundings bounce onto this pixel (ray-traced global illumination: the ao pass's rgb), which terrainLight adds to the
// shade's; the opaque pass sets it, before it shades a pixel. None elsewhere.
vec3 g_bounce = vec3(0.0);
// How much the occlusion darkens the sun's and moon's light too (in creases); none when it is the rays' occlusion of the whole sky (with
// global illumination), which a room's sunlit floor must not take: the sun's own traced shadow answers for what is in its way.
float g_directAo = DIRECT_AO;

float dayLevel() {
    return skyLightLevel(ml_TimeCustom > 0.5 ? targetDaylight() : ml_GameDaylight);
}

// The sun's share of the daylight: none of it through the rain's clouds, near enough.
float directShare() {
    return opt_shadow_strength * sunShadowWeight() * (1.0 - 0.85 * rainLevel());
}

vec3 skyAmbientTint(vec3 normal) {
    SkyTone tone = skyTone();
    vec3 sky = proceduralSky() ? mix(tone.horizon, tone.zenith, normal.y * 0.5 + 0.5) : toLinear(ml_FogColor.rgb);
    sky /= max(max(sky.r, sky.g), max(sky.b, 1.0e-3));
    return mix(vec3(1.0), sky, opt_shadow_tint);
}

float directFacing(vec3 normal, bool foliage) {
    float nDotL = dot(normal, ml_SunDir);
    return foliage ? max(nDotL * FOLIAGE_WRAP + FOLIAGE_WRAP, 0.0) : sqrt(max(nDotL, 0.0));
}

TerrainLight terrainLight(vec3 normal, vec2 light, bool foliage, float ao, float visibility) {
    TerrainLight l;
    if (ml_inNether()) {
        l.ambient = netherAmbient(normal) * ao + g_bounce;
        l.direct = vec3(0.0);
        l.block = netherBlockLight(light.x) * mix(1.0, ao, NETHER_BLOCK_AO);
        return l;
    }
    if (ml_inEnd()) {
        l.ambient = endAmbient(normal) * ao + g_bounce;
        l.direct = END_LIGHT_HUE * END_DIRECT * opt_shadow_strength * directFacing(normal, foliage) * visibility
            * mix(1.0, ao, DIRECT_AO);
        l.block = endBlockLight(light.x) * mix(1.0, ao, END_BLOCK_AO);
        return l;
    }
    float sky = light.y * light.y * dayLevel();
    float sunGate = smoothstep(SUN_SKY_GATE_LOW, SUN_SKY_GATE_HIGH, light.y);
    l.ambient = skyAmbientTint(normal) * (1.0 - directShare()) * sky * ao + g_bounce;
    l.direct = sunHue() * directShare() * directFacing(normal, foliage) * visibility * sunGate * sky
        * mix(1.0, ao, g_directAo);
    float moon = (1.0 - sunShadowWeight()) * MOON_DIRECT;
    if (moon > 0.0) {
        l.direct += moonLight() * moon * sqrt(max(dot(normal, moonDir()), 0.0)) * sunGate * light.y * light.y
            * mix(1.0, ao, g_directAo);
    }
    l.block = TORCH_COLOR * pow(clamp(light.x, 0.0, 1.0), TORCH_FALLOFF) * opt_block_light;
    return l;
}

vec3 foliageGlow(vec3 normal, vec2 light, float visibility) {
    float behind = max(-dot(normal, ml_SunDir), 0.0);
    return sunHue() * directShare() * behind * visibility * FOLIAGE_TRANSLUCENCY * opt_foliage_glow * light.y
        * light.y * dayLevel();
}

vec3 gradeModelLight(vec3 linearColor) {
    if (ml_inNether() || ml_inEnd()) return linearColor;
    linearColor = mix(linearColor, vec3(ml_luma(linearColor)), nightWeight() * NIGHT_DESATURATION);
    if (ml_Weather == ML_WEATHER_GAME && gameRain() <= 0.0) return linearColor;
    Weather w = currentWeather();
    return mix(linearColor, vec3(ml_luma(linearColor)), w.overcast * OVERCAST_DESATURATION) * (1.0 - w.darken);
}

vec3 shadeLit(vec3 albedo, vec3 normal, vec2 light, bool foliage, float ao, float visibility) {
    if (ml_inNether()) return shadeNether(albedo, normal, light, ao);
    TerrainLight l = terrainLight(normal, light, foliage, ao, visibility);
    if (ml_inEnd()) {
        vec3 lit = albedo * (l.ambient + l.direct + l.block + END_MIN_LIGHT);
        return mix(lit, albedo * END_EMISSION, endGlow(albedo, light.x));
    }
    vec3 color = albedo * (l.ambient + l.direct * goldenLight(visibility) + l.block + MIN_LIGHT);
    if (foliage) color += albedo * foliageGlow(normal, light, visibility);
    return gradeModelLight(color);
}

vec3 shadeLitTerrain(TerrainSample t, float ao, float visibility) {
    return shadeLit(t.albedo, t.normal, t.light, t.foliage, ao, visibility);
}

vec3 pbrKeyLight(vec2 light, float visibility, out vec3 dir) {
    dir = ml_SunDir;
    if (ml_inNether()) return vec3(0.0);
    if (ml_inEnd()) return END_LIGHT_HUE * END_DIRECT * opt_shadow_strength * visibility;
    float gate = smoothstep(SUN_SKY_GATE_LOW, SUN_SKY_GATE_HIGH, light.y);
    float level = light.y * light.y;
    float share = directShare();
    if (share > 0.0) return sunHue() * share * visibility * gate * level * dayLevel() * goldenLight(visibility);
    dir = moonDir();
    return moonLight() * MOON_DIRECT * (1.0 - sunShadowWeight()) * gate * level;
}

vec3 pbrEnvLight(float rough, float skyLight, vec3 r, vec3 diffuseLight, vec3 albedo) {
    float chroma = 1.0 - min(albedo.r, min(albedo.g, albedo.b)) / max(max(albedo.r, max(albedo.g, albedo.b)), 1.0e-3);
    vec3 sky = reflectionSky(r);
    sky = mix(vec3(ml_luma(sky)), sky, mix(1.0, PBR_ENV_SATURATION, smoothstep(0.1, 0.5, chroma)));
    sky = mix(diffuseLight * PBR_ENV_GROUND, sky, smoothstep(-0.12, 0.06, r.y)) * skyLight * skyLight;
    return max(mix(sky, diffuseLight, rough * rough), diffuseLight * PBR_ENV_FLOOR);
}

vec3 pbrEmission(TerrainSample t, vec3 lit) {
    float peak = max(t.tint.r, max(t.tint.g, t.tint.b));
    vec3 unshaded = t.albedo / max(toLinear(vec3(peak)).r, 0.15);
    vec3 glow = netherEmission(min(unshaded, vec3(1.0)));
    if (ml_inNether()) return max(mix(lit, glow, smoothstep(0.3, 0.6, t.emission)), glow * t.emission);
    return lit + glow * t.emission;
}

vec3 shadePbrTerrain(TerrainSample t, float ao, float visibility, vec3 rayDir, vec3 blockPull) {
    vec3 n = t.normal;
    vec3 v = -rayDir;
    float nDotV = max(dot(n, v), 0.04);
    vec3 bump = n - pbrAxisNormal(n);
    vec3 f0 = pbrF0(t.albedo, t.metal);
    vec3 reflectance = pbrEnvBrdf(f0, t.rough, nDotV);
    float share = pbrSpecularShare(t.rough, t.metal);
    float kd = (1.0 - t.metal) * min((1.0 - ml_luma(reflectance) * share) / (1.0 - PBR_DIELECTRIC_F0 * share), 1.0);
    TerrainLight l = terrainLight(n, t.light, t.foliage, ao, visibility);
    vec3 blockDir = normalize(pbrAxisNormal(n) + blockPull);
    vec3 ambient = l.ambient * (1.0 + PBR_RELIEF * dot(bump, PBR_RELIEF_DIR));
    vec3 block = l.block * (1.0 + PBR_RELIEF * dot(bump, blockDir));
    float floorLight = ml_inNether() ? NETHER_MIN_LIGHT : MIN_LIGHT;
    bool hotGuess = ml_inNether() && !t.known;
    vec3 irradiance = ambient + block + l.direct * goldenLight(visibility) + vec3(floorLight);
    if (hotGuess) irradiance += vec3(netherPortalGlow(t.albedo, t.light.x));
    vec3 color = t.albedo * kd * irradiance;
    if (t.foliage && !ml_inNether()) color += t.albedo * kd * foliageGlow(n, t.light, visibility);
    vec3 keyDir;
    vec3 key = pbrKeyLight(t.light, visibility, keyDir);
    vec3 specular = key * pbrLobe(n, v, keyDir, f0, t.rough) + l.block * pbrLobe(n, v, blockDir, f0, t.rough);
    specular += reflectance * pbrEnvLight(t.rough, t.light.y, reflect(rayDir, n), ambient + block + vec3(floorLight), t.albedo) * ao;
    vec3 lit = color + specular * share * pbrSpecularTint(t.albedo, t.rough, t.metal);
    if (t.known && t.emission > 0.0) lit = pbrEmission(t, lit);
    if (hotGuess) lit = mix(lit, netherEmission(t.albedo), netherHot(t.albedo, t.light.x));
    return gradeModelLight(lit);
}

vec3 pbrGlassSpecular(vec3 n, vec3 rayDir, vec2 light, float rough, float visibility) {
    vec3 v = -rayDir;
    vec3 f0 = vec3(PBR_DIELECTRIC_F0);
    vec3 keyDir;
    vec3 key = pbrKeyLight(light, visibility, keyDir);
    vec3 sky = reflectionSky(reflect(rayDir, n)) * light.y * light.y;
    return key * pbrLobe(n, v, keyDir, f0, rough) + pbrEnvBrdf(f0, rough, max(dot(n, v), 0.04)) * sky;
}

#endif
