// Pigments are linear vertex colors. Keep the cream stem and gills distinct.
vec3 shadeEmberCap(vec3 lit, vec3 pigment, vec3 n, vec3 view) {
    float cap = smoothstep(.04, .23, pigment.b - pigment.g);
    vec3 light = -normalize(u_dirLights[0].direction);
    float key = dot(n, light);
    float facing = clamp(dot(n, view), 0., 1.);

    vec3 flesh = celBands(key, vec2(-.1, .54), .045,
        vec3(.48, .36, .71), vec3(.92, .82, .93), vec3(1.24, 1.2, 1.08));
    vec3 stem = (lit + .21 * pigment) * flesh;

    // Round the crown's lighting across the pinched normals at the mesh pole.
    // This local ellipsoid follows the tilted cap when the prop is placed.
    vec3 center = (u_worldTrans * vec4(.067, .49, 0., 1.)).xyz;
    // Explicit columns work on GLSL versions without matrix conversion constructors.
    mat3 basis = mat3(u_worldTrans[0].xyz, u_worldTrans[1].xyz, u_worldTrans[2].xyz);
    vec3 radial = (v_position - center) * basis;
    vec3 dome = normalize(basis * vec3(radial.x + .28 * radial.y,
                          1.5 * radial.y + .28 * radial.x, radial.z));
    vec3 capNormal = normalize(mix(n, dome, .96 * smoothstep(.18, .66, n.y)));
    float capLight = dot(capNormal, light);
    vec3 dye = celBands(capLight, vec2(.57, .92), .014,
        vec3(.41, .26, .97), vec3(.93, .57, .93), vec3(1.48, 1.37, 1.24));
    vec3 velvet = (.26 * lit + .44 * pigment) * dye;
    // A sliver of lilac bounce turns the shaded lip back toward the light.
    float lip = (1. - smoothstep(.15, .32, facing)) * (1. - smoothstep(.1, .55, key));
    velvet += lip * vec3(.085, .026, .13);
    return mix(stem, velvet, cap);
}
