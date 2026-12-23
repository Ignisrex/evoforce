attribute vec3 a_position;
attribute vec2 a_texCoord0;
uniform mat4 u_projView;
uniform mat4 u_world;
uniform float u_layer;
uniform vec3 u_beam;
varying vec3 v_local;
varying vec2 v_uv;
varying vec2 v_section;
varying float v_front;

void main() {
    v_uv = a_texCoord0;
    vec3 p = a_position;
    v_local = p;
    if (u_layer > 5.5) {
        // The orb is uniformly scaled. Rotate the surface normal with its geometry.
        v_local = normalize((u_world * vec4(p,0.)).xyz);
    }
    // Blender supplies the silhouette. A small wave travels down the shaft.
    if (u_layer < .5) {
        p.yz *= 1.+.028*sin(6.*p.x*u_beam.x-42.*u_beam.y);
    }
    v_section = p.yz;
    v_front = (u_world * vec4(0., p.yz, 0.)).z;
    gl_Position = u_projView * u_world * vec4(p, 1.);
}
