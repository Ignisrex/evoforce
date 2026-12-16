attribute vec3 a_position;
uniform mat4 u_world;
uniform mat4 u_camera;
varying vec2 v_pool;

void main() {
    vec4 world = u_world * vec4(a_position, 1.0);
    v_pool = world.xz;
    gl_Position = u_camera * world;
}
