// Rime follows the sprite, with a thin drift of cold air at ground level.
#ifdef GL_ES
precision highp float;
#endif
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform vec4 u_frame;
uniform float u_scale;
uniform float u_frost;

float hash(vec2 p) {
    vec3 q = fract(p.xyx * vec3(.1031, .1030, .0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1., 0.)), f.x),
               mix(hash(i + vec2(0., 1.)), hash(i + 1.), f.x), f.y);
}

float silhouette(vec2 uv) {
    if (any(lessThan(uv, vec2(0.))) || any(greaterThan(uv, vec2(1.)))) return 0.;
    return texture2D(u_texture, mix(u_frame.xy, u_frame.zw, uv)).a;
}

void main() {
    vec2 uv = (v_texCoords - u_frame.xy) / (u_frame.zw - u_frame.xy);
    // Cancel extra sprite-sheet padding in extended attack frames.
    vec2 p = (uv - .5) * vec2(1., -1.) * u_scale + vec2(0., .5);
    float height = u_frost;
    if (p.y > height + .09 || p.y < 0. || abs(p.x) > .46) discard;

    float grain = noise(p * 18.) * .68 + noise(p * 51.) * .32;
    float frost = 1. - smoothstep(height - .14, height + .045, p.y + (grain - .5) * .14);
    float mask = silhouette(uv);
    vec2 d = vec2(.012 / u_scale, 0.);
    float rim = 1. - .25 * (silhouette(uv + d) + silhouette(uv - d)
                          + silhouette(uv + d.yx) + silhouette(uv - d.yx));
    float light = smoothstep(.22, .84, grain + .36 * rim);
    vec3 color = mix(vec3(.20, .43, .58), vec3(.74, .89, .93), light);
    float coat = mask * frost * (.33 + .24 * u_frost + .22 * light);

    // An irregular, low veil softens contact with the floor without hiding the tile.
    float drift = noise(p * vec2(7., 23.) + 4.);
    float mist = (1. - smoothstep(.16, .44, abs(p.x))) * smoothstep(.005, .048, p.y)
               * (1. - smoothstep(.05, .085 + drift * .12, p.y)) * u_frost * .32;
    vec3 rgb = color * coat + vec3(.56, .78, .88) * mist * (1. - coat);
    gl_FragColor = vec4(rgb, coat + mist * (1. - coat));
}
