// World-space mineral washes. All tinting happens in linear color before gamma.
float slateHash(vec2 p) {
    vec3 h = fract(vec3(p.xyx) * vec3(.1031, .1030, .0973));
    h += dot(h, h.yzx + 33.33);
    return fract((h.x + h.y) * h.z);
}

// Triangular interpolation gives the washes broken, angular edges.
float slateNoise(vec2 p) {
    vec2 cell = floor(p);
    vec2 f = fract(p);
    vec2 corner = f.x > f.y ? vec2(1., 0.) : vec2(0., 1.);
    return slateHash(cell) * (1. - max(f.x, f.y))
         + slateHash(cell + corner) * abs(f.x - f.y)
         + slateHash(cell + 1.) * min(f.x, f.y);
}

vec3 shadeSlate(vec3 lit, vec3 albedo, vec3 p, vec3 normal) {
    float floorMask = (abs(p.y + .02) < .001 && normal.y > .99) ? 1. : 0.;
    vec3 axis = abs(normal);
    vec2 uv = axis.x > axis.z ? p.zy + p.x*vec2(.31, -.29)
                             : p.xy + p.z*vec2(.36, .27);
    uv = axis.y > max(axis.x, axis.z) ? p.xz : uv * .73;
    uv = mat2(.92, -.28, .38, 1.38) * uv;
    float large = slateNoise(uv * .83);
    float mid = slateNoise(uv * 3.2 + 11.);
    float grain = slateNoise(uv * 11. + 72.);
    float wash = .61*large + .27*mid + .12*grain;
    float cool = 1. - smoothstep(.382, .398, wash);
    float warm = smoothstep(.606, .623, wash);
    float flecks = smoothstep(.71, .76, .54*mid + .46*grain);

    // Compress diffuse lighting into broad bands while preserving the colored fill.
    const vec3 luma = vec3(.2126, .7152, .0722);
    float level = dot(lit, luma) / max(.012, dot(albedo, luma));
    float band = .32 + .31*smoothstep(.435, .49, level + .09*(mid-.5))
                     + .34*smoothstep(.78, .85, level + .08*(mid-.5));
    vec3 stone = lit * mix(1., band / max(.31, level), .52*(1.-floorMask));
    vec3 tint = mix(vec3(.88, 1.02, 1.06), vec3(.54, .76, .93), cool);
    tint = mix(tint, vec3(1.46, 1.16, .87), warm);
    tint += flecks * vec3(.36,.28,.14);
    float quiet = 1. - smoothstep(0., .94, max(abs(p.x)-5.5, abs(p.z + .5)-2.5));
    stone *= mix(vec3(1.), tint, mix(.88, .24, floorMask*quiet));

    // Short dry-brush cuts and a second, lighter lip.
    float seam = large + .12*mid + .055*grain;
    float broken = smoothstep(.51,.63,mid) * (1.-quiet*floorMask);
    float line = 1.-smoothstep(.006,.016,abs(seam-.514));
    float lip = 1.-smoothstep(.004,.014,abs(seam-.533));
    stone *= 1. + broken * (.28*lip - .48*line);
    // Shape the warm overhead opening around the play space. Break up its
    // edges with the same broad washes used on the stone.
    vec3 key = u_dirLights[0].direction;
    vec2 ground = p.xz + key.xz * p.y / max(.01, -key.y);
    vec2 offset = vec2(ground.x + .42 * ground.y, ground.y + .65);
    float edge = length(offset / vec2(8.4, 5.4)) + .17 * (large - .5);
    float opening = 1. - smoothstep(.59, 1.19, edge);
    float direct = smoothstep(.27, .71, level) * max(normal.y, 0.);
    float warmLight = opening * direct;
    // Keep cyan spill visible even on stone outside the opening.
    float spill = smoothstep(.015, .13, lit.g - lit.r);
    vec3 shade = vec3(.48, .52, .72);
    stone *= mix(shade, vec3(1.22, .99, .94), warmLight);
    stone += lit * vec3(.04, .37, .34) * spill;
    float foreground = smoothstep(1.85, 4.85, p.z);
    stone *= 1. - .58 * foreground;
    float facing = abs(dot(normal, normalize(u_cameraPosition.xyz - p)));
    float ink = 1. - smoothstep(.11, .29, facing);
    return mix(stone, vec3(.004,.011,.027), ink*.78*(1.-floorMask));
}
