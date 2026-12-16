varying vec2 v_bladeUV;

// Width in screen pixels. Limit the footprint where a blade turns edge-on.
float floraStroke(float distanceUV, float footprint, float width) {
    float d = distanceUV / clamp(footprint, .001, .15);
    return 1. - smoothstep(width - .5, width + .5, d);
}

vec3 shadeFlora(vec3 lit, vec3 pigment, vec3 n, vec2 uv) {
    vec3 key = -normalize(u_dirLights[0].direction);
    float light = dot(n, key);
    // Petals retain more blue than the pollen and the golden blade tips.
    float petal = smoothstep(.04, .10, pigment.b - .6 * pigment.g);
    float heart = (1. - petal) * smoothstep(.46, .54, pigment.r - .58 * pigment.g);
    float lengthwise = 1. - uv.y;
    float side = abs(uv.x - .5);
    vec2 pixel = fwidth(uv);

    vec3 leafTone = celBands(light, vec2(.22, .69), .04,
        vec3(.44, .69, .94), vec3(.87, 1.04, .99), vec3(1.47, 1.39, .83));
    vec3 leaf = (.63 * lit + .22 * pigment) * leafTone + vec3(.004, .014, .021);
    leaf += vec3(.035, .036, .002) * smoothstep(.65, .73, light) * lengthwise;
    float taper = smoothstep(.18, .42, lengthwise) * (1. - smoothstep(.62, .9, lengthwise));
    float vein = floraStroke(side, pixel.x, .62 * taper);
    leaf += vec3(.082, .108, .014) * vein * taper;
    float edge = floraStroke(.5 - side, pixel.x, .94);
    leaf = mix(leaf, vec3(.004, .024, .022), .82 * edge);

    vec3 silk = celBands(light, vec2(.27, .69), .05,
        vec3(.76, .52, .93), vec3(1., .87, 1.), vec3(1.24, 1.17, 1.11));
    vec3 bloom = (.61 * lit + .29 * pigment) * silk;
    float border = max(edge, floraStroke(uv.y, pixel.y, .85));
    bloom = mix(bloom, vec3(.105, .012, .048), .86 * border);
    vec3 gold = lit * vec3(1.2, .88, .58) + pigment * vec3(.42, .16, .07);
    return mix(mix(leaf, bloom, petal), gold, heart);
}
