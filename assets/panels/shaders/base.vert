attribute vec3 a_position;
attribute vec4 a_color;
attribute vec4 a_color1;
uniform mat4 u_projTrans;
uniform vec4 u_cell; // center XZ, opponent flag, skill coverage
varying vec3 v_color;

void main() {
    vec3 position = a_position + vec3(u_cell.x, 0.0, u_cell.y);
    gl_Position = u_projTrans * vec4(position, 1.0);
    // glTF colors are linear. The battle target expects display-space RGB.
    vec3 tint = mix(a_color.rgb, a_color1.rgb, u_cell.z);
    v_color = mix(12.92 * tint, 1.055 * pow(tint, vec3(1.0 / 2.4)) - 0.055,
                  step(vec3(0.0031308), tint));
    v_color += vec3(0.14, 0.12, 0.05) * u_cell.w;
}
