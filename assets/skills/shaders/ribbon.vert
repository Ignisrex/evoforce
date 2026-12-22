attribute vec2 a_position;
attribute vec2 a_texCoord0;
attribute float a_lane;

uniform mat4 u_projTrans;
uniform vec4 u_placement;
varying vec2 v_texCoords;

void main() {
    vec2 position = u_placement.xy + a_position * u_placement.zw;
    gl_Position = u_projTrans * vec4(position, 0.0, 1.0);
    // Adapt normalized UVs to the original fire material's lane bands.
    v_texCoords = a_texCoord0 + vec2(0.0, a_lane * 2.0);
}
