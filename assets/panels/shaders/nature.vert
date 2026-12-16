attribute vec3 a_position;
attribute vec4 a_color;
attribute vec3 a_normal;
attribute vec2 a_texCoord0;
attribute vec2 a_texCoord1;
attribute vec2 a_cells;
uniform float u_growth[CELL_COUNT];
varying float v_pulse;
varying vec2 v_blade;
varying float v_style;
varying vec3 v_normal;
uniform mat4 u_projTrans;
uniform float u_time;
varying vec3 v_color;

void main() {
    vec3 p = a_position;
    v_normal = a_normal;
    v_blade = a_texCoord0;
    v_style = a_texCoord1.x;
    // A connecting vine grows only as fast as its less mature endpoint.
    float state = min(u_growth[int(a_cells.x)], u_growth[int(a_cells.y)]);
    float growth = smoothstep(0., 1., abs(state));
    p.y = mix(.025, p.y, growth);
    // A constant phase per tile or bridge keeps the UV sweep continuous across rings.
    v_pulse = fract(u_time * .19 + .381966 * a_cells.x + .17 * (a_cells.y - a_cells.x));
    // Continuous breeze across tiles. Alpha encodes flexibility, zero at roots and on moss.
    float wave = sin(dot(p.xz, vec2(3.2, 1.7)) + 2.1 * u_time);
    // A negative palette pins both materials of a shared-edge connector.
    float flexibility = a_texCoord1.y < 0.0 ? 0.0 : a_color.a;
    p.xz += growth * flexibility * vec2(0.028 * wave, 0.009 * sin(2.8 * u_time + p.x * 4.0));
    gl_Position = u_projTrans * vec4(p, 1.0);

    vec3 tint = a_color.rgb;
    // Palette swaps apply only to petals. Keep leaves and pollen untouched.
    if (v_style == 4.0) {
        if (a_texCoord1.y == 1.0) tint = tint.brg;
        if (a_texCoord1.y == 2.0) tint = tint.gbr;
    }
    v_color = mix(12.92 * tint, 1.055 * pow(tint, vec3(1.0 / 2.4)) - 0.055,
                  step(vec3(0.0031308), tint));
    if (state < 0.) v_color = mix(v_color, vec3(.43, .27, .09), 1. - growth);
}
