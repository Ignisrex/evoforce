#ifdef GL_ES
precision highp float;
#endif

#include <cel>

uniform vec3 u_eye;
uniform vec3 u_key;
uniform float u_pulse;
varying vec3 v_world;
varying vec3 v_normal;
varying vec3 v_local;
varying vec3 v_tint;
varying vec3 v_inner;

void main() {
    vec3 n = normalize(v_normal);
    vec3 view = normalize(u_eye - v_world);
    vec3 key = -u_key;
    float facing = abs(dot(n,view));
    float rim = pow(1. - facing, 3.);
    float diffuse = dot(n,key);
    vec3 face = celBands(diffuse, vec2(.09,.56), .026,
        vec3(.32,.54,.62), vec3(.69,.84,.90), vec3(1.16,1.13,1.09));
    float h = clamp((v_local.y + .09) / 1.85, 0., 1.);
    float base = smoothstep(.03,.49,h);
    vec3 mineral = mix(vec3(.072,.133,.30),vec3(.015,.40,.63),base);
    mineral = mix(mineral,vec3(.27,.81,.91),smoothstep(.53,1.,h));
    vec3 color = mineral * face + .12*sqrt(v_tint);
    color *= 1. - .21*smoothstep(.27,.55,n.x)*smoothstep(.22,.41,n.y);

    // Offset the luminous core inside each facet, preserving the darker roots.
    vec2 axis = abs(v_inner.xz - vec2(.078*v_inner.y,0.));
    float depth = max(axis.y, dot(axis,vec2(.866,.5)));
    float core = (1.-smoothstep(.04,.235,depth)) * smoothstep(.12,.49,h)
                 * (1.-smoothstep(.62,.88,h));
    color += vec3(.18,.50,.39)*core*(.78+.22*u_pulse) * mix(.78,1.,face.g);
    color += vec3(.29,.56,.55)*rim*(.54+.46*base);
    float spec = max(dot(n,normalize(view+key)),0.);
    color += vec3(.64,.55,.47)*smoothstep(.89,.99,spec);
    color += vec3(.024,.055,.049)*base*u_pulse;
    gl_FragColor = vec4(min(color,vec3(1.)),1.);
}
