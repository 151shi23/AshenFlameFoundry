#include "lib/terrain_light.glsl"
#include "lib/translucent_gbuffer.glsl"
#include "lib/fog.glsl"
#include "lib/lod_terrain.glsl"
#include "lib/water_medium.glsl"
#include "lib/wet.glsl"

const float GBUFFER_FADE_START = 0.8;

vec3 shadeSky(vec3 sceneDisplay, vec3 rayDir) {
    if (ml_inNether()) return texture(pass_fog, vUv).rgb;
    vec4 clouds = texture(pass_cloud_acc, vUv);
    clouds.a = clamp(clouds.a, 0.0, 1.0);
    vec3 sky = toLinear(sceneDisplay);
    if (proceduralSky()) sky = texture(pass_skydome, vUv).rgb + skyDisks(rayDir);
    return sky * (1.0 - clouds.a) + clouds.rgb;
}

float terrainVisibility(vec3 worldPos, vec3 normal, vec4 seabed) {
    if (sunShadowWeight() <= 0.0 || ml_inNether()) return 1.0;
    float shadow = seabed.a >= 0.0 ? seabed.a * smoothstep(-0.05, 0.2, dot(normal, ml_SunDir))
                                   : (ml_ShadowTexel > 0.0 ? sunVisibility(worldPos, normal) : 1.0);
    return shadow * seabed.b;
}

vec3 relitScene(vec3 sceneDisplay, vec3 viewPos, float ao, float visibility) {
    if (ml_inNether()) {
        vec3 cleared = toLinear(clearGameFogBy(sceneDisplay, viewPos, 1.0)) * ao;
        return mix(cleared, texture(pass_fog, vUv).rgb, smoothstep(0.55, 0.85, gameFogAmount(viewPos)));
    }
    if (ml_inEnd()) {
        vec3 albedo = toLinear(clearGameFogBy(sceneDisplay, viewPos, 1.0)) / END_GAME_LIGHT;
        vec3 light = endAmbient(vec3(0.0, 1.0, 0.0)) +
            END_LIGHT_HUE * END_DIRECT * opt_shadow_strength * END_RELIT_FACING * visibility;
        return albedo * light * ao;
    }
    vec3 cleared = cameraSubmerged() ? clearGameFogBy(sceneDisplay, viewPos, 1.0) : clearGameFog(sceneDisplay, viewPos);
    vec3 linearColor = relight(toLinear(cleared)) * ao;
    if (sunShadowWeight() > 0.0) linearColor *= shadowShade(visibility) * goldenLight(visibility);
    return linearColor;
}

// seabed.r: the torch light's visibility, with 2 added where a translucent surface covers the pixel.
bool seabedCovered(vec4 seabed) {
    return seabed.r > 1.5;
}

float torchVisibility(vec4 seabed) {
    return seabed.r - (seabedCovered(seabed) ? 2.0 : 0.0);
}

float seabedDepth(vec3 worldPos, bool covered, vec4 seabed) {
    if (!covered || seabed.g < -9.0e3) return 0.0;
    return seabed.g - worldPos.y;
}

float gbufferWeight(TerrainSample t, float distance) {
    if (!t.covered) return 0.0;
    if (ml_TerrainDistance <= 0.0) return 1.0;
    return 1.0 - smoothstep(ml_TerrainDistance * GBUFFER_FADE_START, ml_TerrainDistance, distance);
}

vec3 debugView(TerrainSample t, vec3 worldPos, vec3 viewPos, vec3 normal, vec4 seabed) {
    if (opt_debug_view < 1.5) return normal * 0.5 + 0.5;
    if (opt_debug_view < 2.5) return vec3(terrainVisibility(worldPos, normal, seabed));
    if (opt_debug_view < 3.5) return vec3(texture(pass_gi_wide, vUv).a);
    if (opt_debug_view < 4.5) return vec3(gameFogAmount(viewPos));
    if (opt_debug_view < 5.5) return vec3(fogAmount(viewPos));
    if (opt_debug_view < 7.5) return toDisplay(t.albedo);
    if (opt_debug_view < 8.5) return t.tint;
    if (opt_debug_view < 9.5) return vec3(t.light, t.covered ? 1.0 : 0.0);
    // The ray passes' output: the sun's (ml_RayShadow through seabed.a), then the torches' (ray_torch, filtered, in seabed.r) over the
    // block light; red: no rays this frame.
    if (opt_debug_view > 11.5) {
        // The ray-traced ambient occlusion, then the bounced light (red: no rays this frame).
        if (!ml_raysActive()) return vec3(1.0, 0.0, 0.0);
        vec4 aoGi = texture(pass_gi_wide, vUv);
        return opt_debug_view < 12.5 ? vec3(aoGi.a) : toDisplay(aoGi.rgb * 2.0);
    }
    if (seabed.a < 0.0) return vec3(1.0, 0.0, 0.0);
    if (opt_debug_view < 10.5) return vec3(seabed.a);
    return vec3(torchVisibility(seabed)) * (t.covered ? max(t.light.x, 0.05) : 0.05);
}

void main() {
    float depth = texture(ml_SceneDepth, vUv).r;
    vec3 rayDir = viewRayWorld(vUv);
    if (ml_isSky(depth)) {
        fragColor = vec4(shadeSky(texture(ml_SceneColor, vUv).rgb, rayDir), 0.0);
        return;
    }
    vec4 seabed = texture(pass_seabed, vUv);
    bool underWater = seabedCovered(seabed);
    vec3 viewPos = ml_trueViewPos(vUv, depth);
    vec3 worldPos = (ml_InvView * vec4(viewPos, 1.0)).xyz;
    TerrainSample t = readTerrain(vUv, underWater);
    // Torch light the rays found blocked (ray_torch.glsl): the block light's level drops so its light, level^TORCH_FALLOFF, scales by it.
    if (ml_raysActive() && t.covered && t.light.x > 0.0) t.light.x *= pow(clamp(torchVisibility(seabed), 0.0, 1.0), 1.0 / TORCH_FALLOFF);
    vec3 normal = t.covered ? t.normal : ml_blockNormal(vUv);
    if (opt_debug_view > 0.5 && (opt_debug_view < 5.5 || opt_debug_view > 6.5)) {
        fragColor = vec4(debugView(t, worldPos, viewPos, normal, seabed), 1.0);
        return;
    }
    // The ao pass's, filtered wider (gi_wide): the occlusion in a; the light the surroundings bounce in rgb (ray-traced GI, 0 without),
    // terrainLight's to add.
    vec4 aoGi = texture(pass_gi_wide, vUv);
    float ao = lodAo(t, mix(1.0, aoGi.a, opt_ao_strength));
    g_bounce = t.covered ? aoGi.rgb : vec3(0.0);
    if (ml_raysActive() && opt_rt_gi > 0.5) g_directAo = 0.0;
    vec3 geometry = t.pbr && t.covered ? pbrAxisNormal(normal) : normal;
    vec3 blockPull = t.pbr && t.covered ? pbrBlockPull(worldPos, t.light.x, geometry) : vec3(0.0);
    float visibility = terrainVisibility(worldPos, geometry, seabed);
    float weight = lodGbufferWeight(t, gbufferWeight(t, length(viewPos)));
    bool submerged = cameraSubmerged();
    float waterDepth = submerged ? waterSurfaceY() - worldPos.y : seabedDepth(worldPos, underWater, seabed);
    vec3 linearColor = vec3(0.0);
    if (weight > 0.0) {
        if (waterDepth > 0.0) linearColor = shadeLitUnderwater(t, ao, visibility, worldPos, waterDepth, submerged);
        else if (t.pbr) linearColor = shadePbrTerrain(t, ao, visibility, rayDir, blockPull);
        else linearColor = shadeLitTerrain(t, ao, visibility);
    }
    if (weight < 1.0) {
        vec3 scene = underWater ? texture(ml_OpaqueColor, vUv).rgb : texture(ml_SceneColor, vUv).rgb;
        linearColor = mix(relitScene(scene, viewPos, ao, visibility), linearColor, weight);
    }
    // The rain on it (lib/wet.glsl): soaked where the sky reaches, puddles in the dips of what faces up.
    if (!submerged && t.covered && weight > 0.0) {
        linearColor = applyWetness(linearColor, worldPos, pbrAxisNormal(normal), normal, t.light.y, rayDir);
    }
    fragColor = vec4(linearColor, 1.0);
}
