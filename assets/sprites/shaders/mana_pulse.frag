// Full mana stays on the sprite silhouette, inside the current atlas frame.
#ifdef GL_ES
precision highp float;
#endif
varying vec4 v_color;
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform vec2 u_texel;
uniform vec4 u_frame;
uniform float u_strength;

float coverage(vec2 offset) {
    vec2 uv = v_texCoords + offset * u_texel;
    vec2 lo = min(u_frame.xy, u_frame.zw);
    vec2 hi = max(u_frame.xy, u_frame.zw);
    if (any(lessThan(uv, lo)) || any(greaterThanEqual(uv, hi))) return 0.0;
    return texture2D(u_texture, uv).a;
}

void main() {
    vec4 sprite = texture2D(u_texture, v_texCoords) * v_color;
    float inside = min(min(coverage(vec2(1.0, 0.0)), coverage(vec2(-1.0, 0.0))),
                       min(coverage(vec2(0.0, 1.0)), coverage(vec2(0.0, -1.0))));
    float edge = 1.0 - inside;
    vec3 lit = sprite.rgb + vec3(0.015, 0.075, 0.18) * u_strength;
    gl_FragColor = vec4(mix(lit, vec3(0.16, 0.56, 1.0), edge * u_strength), sprite.a);
}
