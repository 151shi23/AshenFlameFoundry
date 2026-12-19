void main() {
    fragColor = vec4(texture(ml_SceneColor, vUv).rgb, 1.0);
}
