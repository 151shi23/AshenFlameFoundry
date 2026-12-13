#include "lib/water_shade.glsl"
#include "lib/water_below.glsl"

vec3 shadeGlass(TranslucentSample t, vec3 surfaceView) {
    vec3 worldPos = (ml_InvView * vec4(surfaceView, 1.0)).xyz;
    float visibility = surfaceSun(vUv, worldPos, t.normal);
    vec3 glass = shadeLit(toLinear(t.color.rgb), t.normal, t.light, false, 1.0, visibility);
    vec3 color = mix(texture(pass_opaque, vUv).rgb, glass, t.color.a);
    if (opt_pbr > 0.5) color += pbrGlassSpecular(t.normal, normalize(worldPos), t.light, texture(ml_TranslucentTint, vUv).a, visibility);
    return color;
}

bool skyBehind() {
    return ml_isSky(texture(ml_SceneDepth, vUv).r);
}

vec4 surfacePlane() {
    if (!cameraSubmerged() || !waterSurfaceKnown()) return vec4(0.0);
    vec3 dir = viewRayWorld(vUv);
    if (dir.y <= 1.0e-3) return vec4(0.0);
    float depth = texture(ml_SceneDepth, vUv).r;
    float sceneDistance = ml_isSky(depth) ? 1.0e6 : length(ml_viewPos(vUv, depth));
    float distance = waterSurfaceY() / dir.y;
    if (distance >= sceneDistance) return vec4(0.0);
    vec3 p = dir * distance;
    return vec4(shadeFromBelow(p, belowNormal(p), vUv, ml_isSky(depth)), distance);
}

void main() {
    TranslucentSample t = readTranslucent(vUv);
    if (opt_debug_view > 0.5) {
        fragColor = vec4(0.0);
        return;
    }
    if (!t.covered) {
        fragColor = surfacePlane();
        return;
    }
    vec3 surfaceView = ml_viewPos(vUv, t.depth);
    vec3 color;
    if (t.water && cameraSubmerged() && t.normal.y < -0.5) {
        vec3 worldPos = (ml_InvView * vec4(surfaceView, 1.0)).xyz;
        color = shadeFromBelow(worldPos, belowNormal(worldPos), vUv, skyBehind());
    } else if (t.water) {
        color = shadeWater(t, surfaceView, vUv);
    } else {
        color = shadeGlass(t, surfaceView);
    }
    fragColor = vec4(color, length(surfaceView));
}
