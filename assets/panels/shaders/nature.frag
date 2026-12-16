#ifdef GL_ES
#extension GL_OES_standard_derivatives : enable
precision mediump float;
#endif

// @foliage
varying vec3 v_color;
varying vec2 v_blade;
varying float v_style;
varying vec3 v_normal;
varying float v_pulse;

// Panel-only ink weight. Keep interior veins and grass fine at battle scale.
const float INK_WEIGHT = 1.0;

void main() {
    vec2 pixel = fwidth(v_blade);
    vec3 n = normalize(v_normal);
    vec3 key = normalize(vec3(-.42, .87, .27));
    float light = dot(n, key);
    vec3 color = v_color;
    // Style IDs in UV1: moss, grass, stem, leaf, petal, pollen.
    if (v_style < .5) {
        color *= mix(.95, 1.04, smoothstep(.78, .95, light));
    } else if (v_style < 1.5) {
        color *= mix(.92, 1.12, smoothstep(.38, .75, abs(light)));
        color += vec3(.075, .06, .01) * (1. - smoothstep(.0, .38, v_blade.y));
    } else if (v_style < 2.5) {
        color *= celBands(light, vec2(.05, .74), .075,
            vec3(.52, .64, .79), vec3(.94, 1., .92), vec3(1.23, 1.19, .98));
        float facing = abs(dot(n, normalize(vec3(0., .6, .8))));
        float rim = 1. - smoothstep(.05, .36, facing / INK_WEIGHT);
        color = mix(color, vec3(.035, .13, .12), .64 * rim);
        float sweep = v_pulse * 5.0 - .5;
        float glow = 1. - smoothstep(.025, .19, abs(sweep - (1. - v_blade.y)));
        color += vec3(.23, .31, .075) * glow * (1. - rim);
    } else if (v_style < 4.5) {
        bool petal = v_style > 3.5;
        color *= celBands(abs(light), vec2(.32, .78), .06,
            vec3(.73, .78, .95), vec3(1.), vec3(1.18, 1.15, 1.04));
        float side = abs(v_blade.x - .5);
        float edge = floraStroke(.5 - side, pixel.x, INK_WEIGHT * (petal ? .72 : .57));
        if (petal) {
            edge = max(edge, floraStroke(v_blade.y, pixel.y, INK_WEIGHT * .55));
            color = mix(color, vec3(.21, .04, .30), .76 * edge);
        } else {
            float vein = floraStroke(side, pixel.x, .36) * bladeTaper(1. - v_blade.y);
            color += vec3(.16, .17, .035) * vein;
            color = mix(color, vec3(.025, .14, .13), .72 * edge);
        }
    }
    gl_FragColor = vec4(color, 1.);
}
