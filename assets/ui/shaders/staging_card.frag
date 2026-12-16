#ifdef GL_ES
precision highp float;
#endif
varying vec4 v_color;
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform vec3 u_tint;
uniform vec3 u_corner; // radius in card widths, chill, debt
uniform float u_time;

float branch(vec2 p, vec2 v) {
    return length(p - v * clamp(dot(p, v) / dot(v, v), 0.0, 1.0));
}

float crystal(vec2 p) {
    float d = branch(p, vec2(0.0, 0.074));
    p.x = abs(p.x);
    d = min(d, branch(p - vec2(0.0, 0.015), vec2(0.029, 0.023)));
    d = min(d, branch(p - vec2(0.0, 0.038), vec2(0.022, 0.021)));
    return 1.0 - smoothstep(0.003, 0.008, d);
}

vec3 badge(vec2 p, vec3 color) {
    float r = u_corner.x;
    float d = length(p) - r;
    vec3 rim = vec3(0.49, 0.76, 0.92);
    vec3 ink = vec3(0.035, 0.075, 0.14);
    if (u_corner.z > 0.5) {
        rim = vec3(0.73, 0.48, 0.97);
        ink = vec3(0.09, 0.033, 0.16);
        // Two strands flow toward the corner, following its arc.
        float a = atan(p.y, p.x);
        float wave = sin(a * 12.0 + 2.2 * u_time);
        float wisp = abs(d - 0.028 - 0.021 * wave - 0.01 * sin(22.0 * a - u_time));
        float mask = smoothstep(0.03, 0.11, min(p.x, p.y));
        color = mix(color, ink, mask * (1.0 - smoothstep(0.0, 0.05, wisp)));
        color = mix(color, rim, mask * (1.0 - smoothstep(0.0, 0.011, wisp)));
        ink += rim * 0.31 * smoothstep(-0.12, 0.0, d) * (0.6 + 0.4 * wave);
    }
    color = mix(color, ink, 1.0 - smoothstep(0.003, 0.012, d));
    color = mix(color, rim, 1.0 - smoothstep(0.003, 0.01, abs(d + 0.006)));
    if (u_corner.y > 0.5) {
        // Tangent and inward distance along the arc keep the ice off the numeral.
        vec2 ice = vec2((atan(p.y, p.x) - 0.79) * r, -d);
        float frost = max(crystal(ice), max(crystal((ice - vec2(0.115, 0.0)) * 1.3),
                                            crystal((ice + vec2(0.12, 0.0)) * 1.5)));
        color = mix(color, vec3(0.52 + 0.24 * sin(u_time * 2.0 + ice.x * 26.0), 0.98, 1.0), frost);
    }
    return color;
}

void main() {
    vec2 uv = v_texCoords;
    vec2 p = uv * vec2(1.0, 1.25);
    vec2 q = min(p, vec2(1.0, 1.25) - p);
    float edge = min(min(q.x, q.y), (q.x + q.y - 0.055) * 0.7071);
    vec3 steel = mix(vec3(0.43, 0.58, 0.73), u_tint, 0.27);
    vec3 ink = vec3(0.045, 0.085, 0.145);
    // Match the icon well to the element without competing with the skill silhouette.
    vec2 offset = abs(p - vec2(0.5, 0.4375));
    float diamond = offset.x + offset.y;
    vec3 color = mix(ink, u_tint, 0.10);
    if (diamond < 0.38) color = mix(ink, u_tint, 0.035);
    if (abs(diamond - 0.38) < 0.006) color = mix(ink, u_tint, 0.36);
    if (uv.y > 0.674 || edge < 0.034) color = ink;
    if (abs(edge - 0.026) < 0.0035) color = steel;
    float x = abs(p.x - 0.5);
    float y = abs(p.y - 0.875);
    if (x < 0.44 && x > 0.047 && y < 0.005) color = steel;
    if (x + y < 0.028 || (p.y < 0.025 && x + p.y < 0.11)) color = u_tint;
    if (u_corner.x > 0.0 && max(p.x, p.y) < u_corner.x + 0.12) color = badge(p, color);
    if (edge < 0.014) color = steel;
    gl_FragColor = texture2D(u_texture, uv) * vec4(color, smoothstep(-0.004, 0.004, edge)) * v_color;
}
