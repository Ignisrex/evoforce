// Continuous UVs across the projected guard strip.
#ifdef GL_ES
#extension GL_OES_standard_derivatives : enable
precision highp float;
#endif
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform float u_guard;
uniform float u_pulse;
uniform float u_form;
uniform float u_block;
uniform float u_parry;

varying vec4 v_color;
uniform float u_break;
uniform vec2 u_sites[16];

// A compact point of light with a faint cyan halo, no trail.
vec4 dust(vec2 uv, float age) {
    vec2 p = uv * 2.0 - 1.0;
    float d = length(p);
    float aa = max(.01, .55 * fwidth(d));
    float fade = 1.0 - smoothstep(.12, 1.0, age);
    float radius = .16 + .20 * fade;
    float core = 1.0 - smoothstep(radius - aa, radius + aa, d);
    float halo = exp(-5.5 * dot(p, p));
    vec3 rgb = vec3(.65, .94, 1.0) * core + vec3(.02, .32, .55) * halo;
    return vec4(rgb, .82 * core) * fade;
}

void main() {
    if (v_color.r < .5) {
        gl_FragColor = dust(v_texCoords, v_color.g);
        return;
    }
    vec2 p = (v_texCoords - .5) * vec2(1.44, .60);
    vec2 a = abs(p);
    // Clip the corners in surface space. The mesh supplies the curvature.
    vec2 q = a - vec2(.60, .19);
    float d = -max(max(q.x, q.y), (q.x + q.y + .075) * .707107);
    float aa = clamp(.60 * fwidth(d), .0008, .012);
    float inside = smoothstep(-aa, aa, d);
    float rim = 1.0 - smoothstep(.005 - aa, .005 + aa, abs(d));
    float gap = smoothstep(.008, .022, abs(a.x - .35));
    float trim = (1.0 - smoothstep(.001, .001 + aa, abs(d - .022))) * gap;
    float reveal = 1.0 - smoothstep(u_form, u_form + .09, a.x / .61);
    float sheen = exp(-38.0 * abs(a.x - .32 + p.y * .23));
    float facing = 1.0 - smoothstep(.0, .62, a.x);
    float hit = 1.0 - u_block;
    float parry = (1.0 - u_parry) * (1.0 - u_parry);
    float wave = length(p) - .68 * u_block;
    float ripple = exp(-60.0 * abs(wave)) * hit;
    float low = 1.0 - smoothstep(.20, .25, u_guard);
    float strain = low * (.42 + .38 * u_pulse);
    vec3 steel = mix(vec3(.12, .32, .58), vec3(.35, .65, .84), facing);
    vec3 light = mix(vec3(.58, .84, .98), vec3(1.0, .52, .18), strain);
    vec3 face = mix(steel, light, .33 * sheen + .26 * trim);
    float opacity = .13 + .20 * exp(-18.0 * max(d, .0)) + .16 * sheen + .12 * trim;
    float edge = rim * (.40 + .47 * facing) * (.68 + .32 * gap);

    float crack = 0.0;
    float shadow = 0.0;
    if (u_guard <= .5) {
        // The two nearest sites define a seam.
        float first = 10.0, second = 10.0;
        for (int i = 0; i < 16; i++) {
            vec2 delta = p - u_sites[i];
            float dist = dot(delta, delta);
            if (dist < first) {
                second = first;
                first = dist;
            } else {
                second = min(second, dist);
            }
        }
        float seam = .5 * (sqrt(second) - sqrt(first));
        float soft = clamp(.65 * fwidth(seam), .001, .009);
        float fatigue = 1.0 - 2.0 * u_guard;
        // Grow from a pair of rim chips into a connected network.
        float reach = min(length(p - vec2(-.32, .18)), length(p - vec2(.29, -.19)) + .10);
        float growth = 1.0 - smoothstep(.055 + .49 * fatigue, .085 + .49 * fatigue, reach);
        float width = .002 + .003 * fatigue;
        crack = growth * (1.0 - smoothstep(width - soft, width + soft, seam));
        shadow = growth * (1.0 - smoothstep(width, width + .009 + soft, seam));
        if (u_break >= 0.0) {
            reveal *= 1.0 - smoothstep(.0, .18, u_break);
            light = vec3(.74, .96, 1.0);
        }
        face = mix(face, vec3(.03, .10, .20), .85 * shadow);
        opacity = max(opacity, .66 * shadow);
    }
    float lit = clamp(max(crack, ripple) + parry, 0.0, 1.0);
    vec3 glint = mix(light, vec3(.90, 1.0, 1.0), parry);
    float alpha = max(edge, inside * mix(opacity, .94, lit)) * reveal * u_form;
    vec3 color = mix(face, glint, max(lit, rim));
    gl_FragColor = vec4(color * alpha, alpha) * texture2D(u_texture, v_texCoords).a;
}
