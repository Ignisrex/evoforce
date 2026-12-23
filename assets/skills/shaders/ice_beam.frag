#ifdef GL_ES
precision mediump float;
#endif
varying vec2 v_uv;
uniform float u_tiles;
uniform float u_shell;
uniform float u_opacity;

void main() {
    float x = v_uv.x * u_tiles;
    float angle = v_uv.y * 6.2831853;
    float edge = min(x, u_tiles - x);
    float fade = smoothstep(0.0, 0.12, edge);
    vec3 white = vec3(0.88, 1.0, 1.0);
    if (u_shell < 0.5) {
        float rim = smoothstep(0.62, 0.98, abs(cos(angle + 0.35)));
        vec3 light = mix(white, vec3(0.23, 0.91, 1.0), rim);
        gl_FragColor = vec4(light, fade * u_opacity);
    } else {
        // Periodic cylindrical texture. Integer angular frequencies join at the seam.
        float curl = angle + 0.48*x + 0.09*sin(3.2*x + 2.0*angle);
        float mask = sin(6.0*curl) + 0.55*sin(9.0*curl - 4.0*x)
                   + 0.31*sin(17.0*curl + 6.0*x) + 0.13*sin(28.0*angle - 10.0*x);
        float coverage = smoothstep(0.08, 0.22, mask);
        vec3 ink = mix(vec3(0.035, 0.27, 0.72), vec3(0.02, 0.75, 1.0), smoothstep(0.2, 0.55, mask));
        ink = mix(ink, white, smoothstep(1.14, 1.27, mask));
        gl_FragColor = vec4(ink, coverage * fade * u_opacity * 0.94);
    }
}
