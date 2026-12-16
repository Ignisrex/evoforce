attribute vec3 a_position;
attribute vec4 a_effect;
uniform mat4 u_view;
uniform mat4 u_projection;
uniform float u_phase;
varying vec2 v_uv;
varying float v_intensity;

void main() {
    vec3 p = a_position;
    float id = a_effect.z;
    vec2 radius;
    v_uv = a_effect.xy;
    if (id < 0.) {
        float t = u_phase + id * 2.4;
        p.x += .72 * sin(t);
        p.y += .05 * cos(3. * t);
        radius = vec2(1.86, .41);
        v_intensity = id;
    } else {
        float seed = id * 2.39996;
        float age = fract(id * .17321 + u_phase * (3. + mod(id, 3.)) / 6.2831853);
        float size = fract(id * .75488);
        float spread = a_effect.w;
        p.x += spread * (cos(seed) + .23 * sin(3. * u_phase + seed));
        p.z += spread * .65 * sin(seed);
        p.y += age * (1.85 + .51 * size) * spread;
        radius = vec2(.082 + .07 * size);
        v_intensity = sin(age * 3.14159265) * (.74 + .24 * sin(7. * u_phase + seed));
    }
    vec4 eye = u_view * vec4(p, 1.);
    eye.xy += radius * v_uv;
    gl_Position = u_projection * eye;
}
