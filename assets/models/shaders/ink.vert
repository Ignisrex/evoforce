attribute vec3 a_position;
attribute vec3 a_normal;
uniform mat4 u_camera;
uniform mat4 u_world;
uniform mat3 u_normal;
uniform float u_width;

void main() {
    vec4 world = u_world * vec4(a_position, 1.);
    world.xyz += normalize(u_normal * a_normal) * u_width;
    gl_Position = u_camera * world;
}
