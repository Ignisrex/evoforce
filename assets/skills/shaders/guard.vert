attribute vec3 a_position;
attribute vec3 a_pivot;
attribute vec2 a_texCoord0;
attribute vec2 a_texCoord1;
uniform mat4 u_projView;
uniform mat4 u_world;
uniform float u_break;
uniform float u_parry;
varying vec2 v_uv;
varying vec3 v_edge;

void main() {
    v_uv = a_texCoord0;
    v_edge = vec3(a_texCoord1, 1. - a_texCoord1.x - a_texCoord1.y);
    vec3 p = a_position;
    if (u_break >= 0.) {
        float t = u_break;
        float seed = fract(sin(dot(a_pivot, vec3(13., 83., 49.))) * 4321.);
        vec3 axis = normalize(vec3(seed-.5, .35, a_pivot.z));
        float a = (seed-.5)*13.*t;
        vec3 r = (p-a_pivot)*(1.-smoothstep(.28,1.,t));
        p = a_pivot + r*cos(a) + cross(axis,r)*sin(a) + axis*dot(axis,r)*(1.-cos(a));
        p += t*vec3(.65*seed-.43, .95*seed-.86*t, a_pivot.z*.86);
        p.y = max(.018,p.y);
    } else {
        p.x -= .085*sin(6.283*min(1.,u_parry*2.))* (1.-u_parry);
    }
    gl_Position = u_projView * u_world * vec4(p,1.);
}
