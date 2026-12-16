// Soft transitions keep the painted bands stable on curved surfaces.
vec3 celBands(float light, vec2 cuts, float softness, vec3 shadow, vec3 mid, vec3 sun) {
    vec2 weight = smoothstep(cuts - softness, cuts + softness, vec2(light));
    return mix(mix(shadow, mid, weight.x), sun, weight.y);
}
