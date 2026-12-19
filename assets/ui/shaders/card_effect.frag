#ifdef GL_ES
precision mediump float;
#endif

varying vec4 v_color;
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform vec2 u_size;
uniform float u_radius;
uniform float u_age;
uniform int u_effect;

float hash(float x) {
    return fract(sin(x * 71.31) * 4375.83);
}

float noise(float x) {
    float i = floor(x);
    float f = fract(x);
    return mix(hash(i), hash(i + 1.0), f * f * (3.0 - 2.0 * f));
}

void main() {
    vec2 uv = vec2(v_texCoords.x, 1.0 - v_texCoords.y);
    vec2 p = (uv - 0.5) * u_size;
    vec2 q = abs(p) - 0.5 * u_size + u_radius;
    float d = u_radius - length(max(q, 0.0)) - min(max(q.x, q.y), 0.0);
    // Inward distance measured in card heights. Keep the middle and prompt clear.
    float edge = d / u_size.y;
    if (edge < -0.005 || edge > 0.18) discard;
    float t = u_age;
    float intro = 1.0 - smoothstep(0.08, 0.42, t);
    float rim = smoothstep(-0.005, 0.012, edge);
    float base = 1.0 - smoothstep(0.018, 0.042, edge);
    float alpha;
    vec3 color;
    if (u_effect == 1) {
        // Rising side wisps and bottom tongues, with a quiet perimeter.
        float y = uv.y - 0.49 * t;
        float wave = noise(y * 9.0 + 5.0 * uv.x);
        float x = uv.x * 7.0 + wave * 0.65 + 0.22 * sin(t * 3.0);
        float tip = 1.0 - abs(2.0 * fract(x) - 1.0);
        float tongue = tip * (0.1 + noise(x + t * 0.75)) * smoothstep(0.25, 0.65, noise(x * 0.7 - t));
        float side = smoothstep(0.30, 0.48, abs(uv.x - 0.5));
        float rise = 1.0 - smoothstep(0.08, 0.24, uv.y);
        float reach = 0.02 + 0.103 * wave * wave * side + 0.13 * tongue * rise;
        reach = min(0.178, reach + 0.02 * intro);
        float flame = 1.0 - smoothstep(reach * 0.46, reach, edge);
        float core = 1.0 - smoothstep(0.012, 0.036 + reach * 0.28, edge);
        color = mix(vec3(1.0, 0.095, 0.008), vec3(1.0, 0.59, 0.12), core);
        alpha = max(base * 0.13, flame * smoothstep(0.025, 0.085, reach) * 0.91);
    } else if (u_effect == 2) {
        // Two smooth white currents orbit a narrow gold band. One sweep on entry.
        float angle = atan(p.y, p.x) / 6.2831853;
        float phase = fract(2.0 * angle + 0.52 * t);
        float current = smoothstep(0.60, 0.96, phase) * (1.0 - smoothstep(0.96, 1.0, phase));
        float sweep = (1.0 - smoothstep(0.0, 0.20, abs(uv.x - (3.2 * t - 0.2)))) * intro;
        float light = max(current, sweep);
        float rail = 1.0 - smoothstep(0.007, 0.023, abs(edge - 0.025));
        float halo = 1.0 - smoothstep(0.025, 0.102, edge);
        color = mix(vec3(1.0, 0.78, 0.35), vec3(1.0, 0.99, 0.91), light);
        alpha = rail * (0.62 + 0.30 * light) + halo * (0.09 + 0.26 * light);
    } else {
        // A continuous cyan rail and a broken, angular inner arc.
        float path = (uv.x + uv.y * 1.13) * 19.0;
        float node = floor(path);
        float a = mix(hash(node), hash(node + 1.0), fract(path));
        float pulse = pow(0.5 + 0.5 * cos(path * 0.48 - t * 3.3), 3.0);
        float arc = abs(edge - (0.022 + a * (0.035 + pulse * 0.055)));
        float spark = (1.0 - smoothstep(0.002, 0.021, arc)) * (0.42 + 0.58 * pulse);
        color = mix(vec3(0.05, 0.54, 1.0), vec3(0.80, 1.0, 1.0), max(spark, base * pulse));
        alpha = max(base * 0.94, spark) + 0.36 * (1.0 - smoothstep(0.0, 0.12, edge));
    }
    float prompt = smoothstep(0.76, 0.87, uv.x) * (1.0 - smoothstep(0.14, 0.24, uv.y));
    alpha = mix(alpha, base * 0.12, prompt);
    gl_FragColor = texture2D(u_texture, v_texCoords)
        * vec4(color + 0.22 * intro, min(1.0, alpha) * rim * v_color.a);
}
