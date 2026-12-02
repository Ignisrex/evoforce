// Sprite blended toward solid white by u_amount: the hurt flash.
#ifdef GL_ES
precision mediump float;
#endif

varying vec4 v_color;
varying vec2 v_texCoords;

uniform sampler2D u_texture;
uniform float u_amount;

void main() {
    vec4 c = texture2D(u_texture, v_texCoords) * v_color;
    gl_FragColor = vec4(mix(c.rgb, vec3(1.0), u_amount), c.a);
}
