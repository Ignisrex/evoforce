#ifdef GL_ES
precision highp float;
#endif
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform float u_time;

float band(float x, float center, float width, float softness) {
    return 1.0 - smoothstep(width, width + softness, abs(x - center));
}

void main() {
    float u = v_texCoords.x;
    float lane = floor(v_texCoords.y * .5);
    float v = v_texCoords.y - 2.0 * lane - .5;
    // Frame 10 of 26 is the contact pose. Peel away from the heel on release.
    float sweep = u_time * 2.6;
    float release = clamp((sweep - 1.0) / 1.6, 0.0, 1.0);
    float head = smoothstep(-.015, .045, sweep - u);
    float taper = smoothstep(0.0, .045, u) * (1.0 - smoothstep(.965, 1.0, u));
    float phase = 15.0 * u - 12.0 * u_time + lane * 3.1;
    float curl = sin(phase + 5.0 * v) * .035 + sin(32.0 * u + 7.0 * v) * .012;
    float strands = sin(54.0 * v + 3.5 * sin(phase * .45) - u * 9.0);
    float erosion = release * 1.55 - .62 * u;
    float life = head * taper * (1.0 - smoothstep(.26, .82, erosion + release * .24 * strands))
                 * (1.0 - smoothstep(.72, 1.0, release));
    vec3 mint = vec3(.23, 1.0, .74);
    vec3 pearl = vec3(.89, 1.0, .96);
    vec3 rgb;
    float alpha;
    if (lane < .5) {
        // A continuous razor edge over a dark turquoise undercut and separated filaments.
        float edge = .27 - release * .16 + curl * release;
        float body = smoothstep(-.42, -.34, v + curl + .075 * strands)
                   * (1.0 - smoothstep(.32, .36, v));
        float cut = band(v, edge, .035, .05);
        float blade = band(v, edge - .095, .028, .115);
        float stream = band(v + curl, -.12 + .11 * cos(phase * .39), .008, .044);
        float thread = band(v - curl, -.32, .005, .025);
        float glow = exp(-7.5 * abs(v - edge));
        rgb = vec3(.005,.13,.17) * body + mint * (.68 * blade + .54 * stream + .85 * thread)
            + pearl * cut + vec3(.08,.56,.48) * glow;
        alpha = max(.86 * body, max(cut, thread));
    } else {
        float line = band(v, curl, .035, .18);
        float glint = pow(max(0.0, cos(phase)), 4.0);
        rgb = (mint + glint * pearl) * line + vec3(.015,.18,.2) * band(v, 0.0, .19, .29);
        alpha = line;
    }
    gl_FragColor = vec4(rgb, alpha) * life * texture2D(u_texture, vec2(.5)).a;
}
