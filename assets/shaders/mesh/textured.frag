#ifdef GL_ES
precision mediump float;
#endif
varying vec2 v_uv;
uniform sampler2D u_texture;
uniform vec4 u_tint;
uniform float u_alphaCutoff;

void main() {
    vec4 color = texture2D(u_texture, v_uv) * u_tint;
    if (color.a < u_alphaCutoff) discard;
    gl_FragColor = color;
}
