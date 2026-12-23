attribute vec3 a_position;
attribute vec2 a_texCoord0;
attribute float a_lane;

uniform mat4 u_projView;
uniform mat4 u_world;
varying vec2 v_texCoords;

void main() {
    gl_Position = u_projView * u_world * vec4(a_position, 1.0);
    // Adapt normalized UVs to the original fire material's lane bands.
    v_texCoords = a_texCoord0 + vec2(0.0, a_lane * 2.0);
}
