#ifdef GL_ES
precision highp float;
#endif
uniform float u_phase;
varying vec2 v_uv;
varying float v_intensity;

void main() {
    if (v_intensity < 0.) {
        float t = u_phase + v_intensity * 2.4;
        float x = v_uv.x;
        float curl = sin(6. * x + 2. * t) + .46 * sin(14. * x - 3. * t);
        float y = v_uv.y - .21 * curl;
        float veil = 1. - smoothstep(.0, .95, x*x + 1.7*y*y);
        float thread = 1. - smoothstep(.0, .19, abs(y + .18 + .09 * curl));
        gl_FragColor = vec4(.64, .92, .98, veil * (.24 + .085 * curl + .14 * thread));
    } else {
        float diamond = abs(v_uv.x) + .72 * abs(v_uv.y);
        float core = 1. - smoothstep(.05, .26, diamond);
        float halo = 1. - smoothstep(.0, 1., length(v_uv));
        vec3 tint = mix(vec3(.12, .83, 1.), vec3(.86, 1., 1.), core);
        gl_FragColor = vec4(tint, v_intensity * (.81 * core + .24 * halo));
    }
}
