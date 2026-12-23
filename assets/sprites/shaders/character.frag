// Full mana stays on the sprite silhouette, inside the current atlas frame.
#ifdef GL_ES
precision highp float;
#endif
uniform vec4 u_tint;
uniform float u_flash;
uniform float u_solid;
varying vec2 v_uv;
uniform sampler2D u_texture;
uniform vec2 u_texel;
uniform vec4 u_frame;
uniform float u_strength;

float coverage(vec2 frameUV, vec2 offset) {
    vec2 uv = frameUV + offset * u_texel;
    vec2 lo = min(u_frame.xy, u_frame.zw);
    vec2 hi = max(u_frame.xy, u_frame.zw);
    if (any(lessThan(uv, lo)) || any(greaterThanEqual(uv, hi))) return 0.0;
    return texture2D(u_texture, uv).a;
}

void main() {
    vec2 uv = mix(u_frame.xy, u_frame.zw, v_uv);
    vec4 sprite = texture2D(u_texture, uv) * u_tint;
    // Only fully covered texels occlude. The complementary draw blends filtered edges and fades.
    if (sprite.a <= 0.0 || (sprite.a >= 0.999) != (u_solid > 0.5)) discard;
    if (u_strength <= 0.0) {
        gl_FragColor = vec4(mix(sprite.rgb, vec3(1.0), u_flash), sprite.a);
        return;
    }
    float inside = min(min(coverage(uv, vec2(1.0, 0.0)), coverage(uv, vec2(-1.0, 0.0))),
                       min(coverage(uv, vec2(0.0, 1.0)), coverage(uv, vec2(0.0, -1.0))));
    float edge = 1.0 - inside;
    vec3 lit = sprite.rgb + vec3(0.015, 0.075, 0.18) * u_strength;
    gl_FragColor = vec4(mix(lit, vec3(0.16, 0.56, 1.0), edge * u_strength), sprite.a);
}
