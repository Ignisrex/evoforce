attribute vec3 a_position;
attribute vec3 a_normal;
attribute vec4 a_color;
uniform mat4 u_world;
uniform mat4 u_camera;
uniform vec3 u_eye;
varying vec3 v_inner;
varying vec3 v_world;
varying vec3 v_normal;
varying vec3 v_local;
varying vec3 v_tint;

void main() {
    vec4 world = u_world * vec4(a_position, 1.);
    v_world = world.xyz;
    // Shard placement and the four fan child transforms use uniform scale.
    v_normal = mat3(u_world) * a_normal;
    // Transform the refracted direction back into the tilted shard's axes.
    vec3 ray = refract(normalize(world.xyz - u_eye), normalize(v_normal), .69);
    v_inner = a_position + .23 * normalize(ray * mat3(u_world));
    v_local = a_position;
    v_tint = a_color.rgb;
    gl_Position = u_camera * world;
}
