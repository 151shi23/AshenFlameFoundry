// VanillaRT: the torches' light model, ray_light.glsl's and face_light.glsl's (the face light cache's): how much a light gives a face
// before shadows, and how much of it a point sees.
const float LIGHT_REACH = 15.0;
const float RAY_NORMAL_OFFSET = 0.03;
const float RAY_DISTANCE_OFFSET = 0.0015;

// What a light gives a face, before shadows: nothing past LIGHT_REACH blocks beyond its edge (the game's fifteen of block light),
// falling the way the game's light falls; big lights (a lava pool, a wall of glowstone) brighter; a face turned away still taking a
// little, the light the room around bounces.
float lightAmount(vec4 light, vec3 worldPos, vec3 normal) {
    vec3 to = light.xyz - worldPos;
    float d = length(to);
    float x = clamp(1.0 - max(d - light.w, 0.0) / LIGHT_REACH, 0.0, 1.0);
    float size = clamp(light.w / 0.3, 1.0, 3.0);
    float facing = 0.15 + 0.85 * max(dot(normal, to / max(d, 1.0e-4)), 0.0);
    return 1.1 * x * x * size * facing;
}

// How much of a light `origin` sees, by `rays` rays to points across its middle.
// `spin` and `along`: where on the light's face this frame's rays aim (new each frame, per pixel: light_acc.glsl steadies them).
float lightSeen(vec4 light, vec3 origin, float spin, float along, uint rays) {
    vec3 axis = light.xyz - origin;
    float d = length(axis);
    if (d <= light.w) return 1.0;
    axis /= d;
    vec3 side = normalize(abs(axis.y) < 0.99 ? cross(axis, vec3(0.0, 1.0, 0.0)) : cross(axis, vec3(1.0, 0.0, 0.0)));
    vec3 up = cross(axis, side);
    float seen = 0.0;
    for (uint s = 0u; s < rays; s++) {
        float a = spin + float(s) * 2.3999632;
        float r = sqrt((float(s) + along) / float(rays)) * light.w * 0.3;  // the shadow's soft edge: a little of the light's face
        vec3 to = light.xyz + (side * cos(a) + up * sin(a)) * r - origin;
        float len = length(to);
        seen += rl_traceLightShadow(origin, to / max(len, 1.0e-4), max(len - light.w, 0.0));
    }
    return seen / float(rays);
}
