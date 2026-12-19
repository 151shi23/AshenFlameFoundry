// MagicRT: the torches' rays, ray_torch.glsl's and face_torch.glsl's (the face light cache's): how much of a pixel's block light a light
// near it brings (its weight by distance, and how squarely the face takes it), and how much of the light a point sees.
const float RAY_TORCH_REACH = 15.0;
const float RAY_TORCH_FLOOR = 0.1;
const float RAY_TORCH_SPREAD = 0.12;  // blocks across a light its rays aim at: its shadows' soft edge
const float RAY_NORMAL_OFFSET = 0.02;
const float RAY_DISTANCE_OFFSET = 0.0015;

// A light's weight at a point by its distance (x), and that as the face takes it, by how squarely it meets it (y); 0 out of its reach.
vec2 torchWeight(vec4 light, vec3 worldPos, vec3 normal) {
    vec3 to = light.xyz - worldPos;
    float d = length(to);
    float reach = RAY_TORCH_REACH + light.w;
    if (d >= reach) return vec2(0.0);
    float w = 1.0 - d / reach;
    w *= w;
    return vec2(w, w * smoothstep(-0.1, 0.25, dot(normal, to) / max(d, 1.0e-3)));
}

// How much of a light `origin` sees, by `samples` rays to points across its middle, within its own size; the rays end at its edge (a
// wall torch sits a few pixels off its wall, so rays aimed further out, or all the way in, from the wall or the floor below would graze
// the wall and read as hidden). `spin` and `along`: where on the light they aim (new each frame).
float torchSeen(vec4 light, vec3 origin, float spin, float along, uint samples) {
    vec3 axis = normalize(light.xyz - origin);
    vec3 side = normalize(abs(axis.y) < 0.99 ? cross(axis, vec3(0.0, 1.0, 0.0)) : cross(axis, vec3(1.0, 0.0, 0.0)));
    vec3 up = cross(axis, side);
    float lit = 0.0;
    for (uint s = 0u; s < samples; s++) {
        float a = spin + float(s) * 2.3999632;
        float r = sqrt((float(s) + along) / float(samples)) * min(RAY_TORCH_SPREAD, light.w * 0.5);
        vec3 to = light.xyz + (side * cos(a) + up * sin(a)) * r - origin;
        float d = length(to);
        lit += d <= light.w ? 1.0 : rl_traceLightShadow(origin, to / max(d, 1.0e-4), d - light.w);
    }
    return lit / float(samples);
}
