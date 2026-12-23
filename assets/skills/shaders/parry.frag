// Short contact flash, expanding light ring and six radial sparks.
#ifdef GL_ES
#extension GL_OES_standard_derivatives : enable
precision highp float;
#endif
varying vec2 v_uv;
uniform float u_time;

void main() {
    vec2 p = (v_uv - 0.5) * 72.0;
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
    vec3 gold = mix(vec3(1.,.55,.09),vec3(1.,.94,.62),sparks);
    gl_FragColor = vec4(mix(gold,vec3(1.),max(core,flash)),alpha);
}
