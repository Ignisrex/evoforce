attribute vec3 a_position;
attribute vec4 a_color;
attribute vec2 a_texCoord0;
uniform mat4 u_projView;
uniform mat4 u_world;
varying vec4 v_color;
varying vec2 v_uv;

void main() {
    v_color = a_color;
    // libGDX packed colors reserve the last alpha bit.
    v_color.a *= 255.0 / 254.0;
    v_uv = a_texCoord0;
    gl_Position = u_projView * u_world * vec4(a_position, 1.0);
}
