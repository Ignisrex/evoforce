#ifdef GL_ES
precision highp float;
#endif
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform float u_time;

float hash(vec2 p) {
    vec3 q = fract(p.xyx * vec3(.1031, .1030, .0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f*f*(3.0-2.0*f);
    return mix(mix(hash(i), hash(i+vec2(1,0)), f.x),
               mix(hash(i+vec2(0,1)), hash(i+vec2(1,1)), f.x), f.y);
}

void main() {
    float u = v_texCoords.x;
    float lane = floor(v_texCoords.y * .5);
    float v = v_texCoords.y - 2.0*lane - .5;
    float age = u_time - u*.375;
    float head = smoothstep(-.018, .015, age);
    float taper = smoothstep(.0,.032,u)*(1.0-smoothstep(.968,1.0,u));

    // Advect long streaks of ink along the inside of each blade.
    vec2 p = vec2(u*9.0 + lane*37.0 - u_time*3.8, v*4.0);
    float curl = noise(p + vec2(0.0, u_time*2.2))-.5;
    vec2 flow = p + vec2(.45,1.5)*curl;
    float wash = noise(flow*vec2(1.3,2.6));
    float grain = noise(flow*vec2(3.5,6.0));
    float ink = .56*wash + .28*grain + .16*(curl+.5);
    float breakUp = smoothstep(.16,.51,age);
    float erosion = age + breakUp*(ink-.5)*.64;
    float life = taper*head*(1.0-smoothstep(.91,1.0,u_time));

    // A crisp outer cutting edge and a ragged, curling inner brush stroke.
    float edge = .145 + .027*curl + .12*breakUp*(wash-.5);
    float d = abs(v-edge);
    float paper = smoothstep(-.37,-.33,v + (ink-.5)*.37)
                * (1.0-smoothstep(.275,.30,v + curl*.065));
    float streak = smoothstep(.49,.53,ink + .14*sin(v*51.0+curl*7.0));
    float body = paper*(1.0-smoothstep(.31,.59,erosion));
    float heat = 1.0-smoothstep(.225,.49,erosion);
    float cut = 1.0-smoothstep(.012,.045,d);
    float fire = 1.0-smoothstep(.063,.16,d + (ink-.5)*.14);
    float veins = streak*smoothstep(-.38,.015,v)*paper;
    // Let the orange underlayer break through the ink in tongues of fire.
    float tongues = smoothstep(-.24,.06,v + .52*(wash-.5) + .15*curl)*paper;
    vec3 inkColor = vec3(.045,.009,.021) + vec3(.095,.017,.008)*wash;
    vec3 rgb = inkColor*body + heat*(vec3(1.0,.32,.012)*fire
        + vec3(1.0,1.04,.86)*cut + vec3(.94,.16,.003)*veins
        + vec3(.74,.085,.003)*tongues + vec3(.48,.19,.012)*exp(-10.0*d));
    gl_FragColor = vec4(rgb, max(body,fire*heat))*life*texture2D(u_texture, vec2(.5)).a;
}
