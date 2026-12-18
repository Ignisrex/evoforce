// Short contact flash, expanding light ring and six radial sparks.
#ifdef GL_ES
#extension GL_OES_standard_derivatives : enable
precision highp float;
#endif
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform float u_time;
uniform vec3 u_tint;

void main() {
    vec2 p = (v_texCoords - 0.5) * 72.0;
    float aa = .65 * fwidth(p.x);
    float r = length(p);
    float fade = 1.0 - u_time;
    float distanceToRing = abs(r - (3.0 + 26.0 * (1.0 - fade * fade)));
    float ring = (1.0 - smoothstep(.56 - aa, .56 + aa, distanceToRing)) * fade;
    float flash = (1.0 - smoothstep(0.0, 0.32, u_time));
    float core = (1.0 - smoothstep(2.0, 10.0, r)) * flash;
    float sparks = 0.0;
    for (int i = 0; i < 6; i++) {
        float a = float(i) * 1.0472 + 0.36;
        vec2 axis = vec2(cos(a), sin(a));
        float d = dot(p, axis) - (7.0 + (1.0 - fade * fade) * (22.0 + 4.0 * sin(float(i))));
        float ray = abs(dot(p, vec2(-axis.y, axis.x))) + abs(d) * .19 - 1.1 * fade;
        sparks = max(sparks, 1.0 - smoothstep(-aa, aa, ray));
    }
    float alpha = max(core, max(ring, sparks * fade));
    gl_FragColor = vec4(mix(u_tint, vec3(1.0), max(core, flash)) * alpha, alpha)
                 * texture2D(u_texture, v_texCoords).a;
}
