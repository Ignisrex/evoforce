#ifdef GL_ES
#extension GL_OES_standard_derivatives : enable
precision highp float;
#endif
varying vec2 v_uv;
varying vec2 v_section;
varying vec3 v_local;
varying float v_front;
uniform float u_layer;
uniform vec3 u_beam; // span in tiles, integrated travel, opacity
uniform vec2 u_light; // charge, impact age

uniform float u_age; // active progress, negative outside ACTIVE
const vec3 pearl = vec3(1.,.97,1.);
const vec3 silver = vec3(.68,.65,.79);
const vec3 ink = vec3(.029,.019,.065);

float hash(float p) {
    return fract(sin(p * 127.1) * 4375.53);
}

float noise(float x) {
    float f = fract(x);
    return mix(hash(floor(x)), hash(floor(x) + 1.), f*f*(3.-2.*f));
}

float line(float d, float w) {
    return 1. - smoothstep(w, w + .026, abs(d));
}

// A few long, oblique cuts scroll through a continuous bright mass.
vec4 lance() {
    float x = v_uv.x*u_beam.x;
    float run = x - 9.*u_beam.y;
    float y = normalize(v_section).x;
    float d = y + .10*sin(1.1*run + y) + .05*noise(run*3.);
    float split = abs(d - .14*sin(run*1.5)) - .105*noise(run*1.4);
    float slash = abs(fract(.22*run + .72*y + .1*noise(run*2.))-.5);
    float streak = (1.-smoothstep(.008,.095,slash))*smoothstep(.12,.68,abs(y));
    float seam = 1.-smoothstep(-.03,.13,split);
    float wash = noise(2.2*run + floor(y*24.)*.17);
    vec3 rgb = mix(silver,pearl,.18+.59*smoothstep(-.78,.22,y)+.22*wash);
    rgb *= 1.-.2*exp(-4.*abs(d+.29));
    rgb = mix(rgb,ink,max(streak*.83,seam*.93)*smoothstep(.04,.25,x));
    rgb = mix(rgb,pearl,smoothstep(.87,.98,abs(y)));
    if (u_age > .01 && u_age < .04) rgb = mix(ink,pearl,seam);
    float opening = 1.-smoothstep(.025,.08,u_age);
    float gap = line(y+.14*sin(6.*x),.22)*opening;
    if (u_age > .97 || u_age < .01) rgb = pearl;
    // Feather only the peripheral brush tips. Keep the center lit up to the row edge.
    float fringe = min(.22,.13*u_beam.x)*noise(8.*y+run)*smoothstep(.05,.48,abs(y));
    float end = 1.-smoothstep(.0,.07,fringe-(u_beam.x-x));
    return vec4(rgb, end*u_beam.z*(1.-gap));
}

vec4 fin() {
    float x = v_uv.x*u_beam.x - 7.*u_beam.y;
    float v = v_uv.y + .08*sin(4.*x);
    float brush = line(v-.43,.10+.08*noise(4.*x));
    float tip = line(v-.18,.055);
    float alpha = smoothstep(-.02,.07,v_front)*(.42+.58*noise(2.*x));
    float taper = sin(3.14159*v_uv.x);
    if (u_layer > 4.5) {
        float glint = noise(v_uv.x*4.-u_beam.y*13.);
        return vec4(pearl,u_beam.z*alpha*glint*line(v-.51,.12)*taper);
    }
    return vec4(mix(ink,pearl,tip),u_beam.z*max(brush*.41,tip)*alpha*taper);
}

vec4 fracture() {
    float t = u_light.y;
    float u = v_uv.x;
    float d = abs(v_uv.y-.5);
    vec3 rgb = mix(ink,silver,line(d,.39));
    rgb = mix(rgb,pearl,line(d,.23+.11*u));
    float peel = smoothstep(t*1.4-.58,t*1.4-.28,u);
    return vec4(rgb,peel*(1.-smoothstep(.56,1.,t)));
}

// Signed distances in focus-plane units. The glint stays legible on the far row.
float coverage(float distanceToEdge, float pixel) {
    return 1. - smoothstep(-.55*pixel,.55*pixel,distanceToEdge);
}

float glint(vec2 p, float reach, float pixel) {
    vec2 q = abs(p);
    float along = max(q.x,q.y);
    float across = min(q.x,q.y);
    float taper = max(0.,1.-along/max(reach,pixel));
    return coverage(max(along-reach,across-.032*taper*taper-.32*pixel),pixel);
}

vec4 focus(vec2 p) {
    float pixel = max(length(dFdx(p)),length(dFdy(p)));
    float r = length(p);
    float q = u_light.x;
    float a = atan(p.y,p.x+.0001);
    if (u_age < 0.) {
        float pin = coverage(r-.58*pixel,pixel);
        float pulse = smoothstep(.748,.85,q)*(1.-smoothstep(.842,.975,q));
        float angle = .52-2.8*(q-.71);
        vec2 rays = mat2(cos(angle),sin(angle),-sin(angle),cos(angle))*p;
        float star = glint(rays,.26*pulse,pixel)*smoothstep(.0,.12,pulse);
        float back = smoothstep(-.225,-.115,p.x);
        return vec4(pearl,max(pin,max(star,.35*pulse*exp(-15.*r)))*back);
    }
    float burst = 1.-smoothstep(.0,.084,u_age);
    float spike = .018+.34*pow(.5+.5*cos(11.*a+sin(7.*a)),6.);
    float star = max(coverage(r-.014,pixel),burst*coverage(r-spike,pixel));
    return vec4(pearl,star*q*smoothstep(-.21,-.1,p.x));
}

// Cel bands on the rotating icosphere. Keep a dark lip against the bright terrain.
vec4 orb() {
    vec3 n = normalize(v_local);
    float key = dot(n,normalize(vec3(-.26,.62,.74)));
    float turn = 11.*u_light.x;
    float bevel = dot(n,vec3(.0,.60,.80))+.08*sin(10.*n.x+6.*n.y+turn);
    float cut = smoothstep(.47,.59,bevel);
    vec3 shadow = mix(ink,silver,.62);
    vec3 lit = mix(shadow,pearl*.89,smoothstep(.42,.52,key));
    vec3 color = mix(ink,lit,cut);
    float spark = smoothstep(.84,.93,key) + .53*line(bevel-.31,.025);
    return vec4(mix(color,vec3(1.),min(spark,1.)),1.);
}

vec4 gather() {
    float t = u_light.x;
    float v = abs(v_uv.y-.5);
    float sweep = smoothstep(.0,.14,t)*(1.-smoothstep(.37,.6,t));
    float glint = smoothstep(.06,.45,v_uv.x+.32*sin(9.*v_uv.x-19.*t));
    return vec4(mix(ink,pearl,max(glint,line(v,.065))),line(v,.35)*sweep);
}

void main() {
    if (u_layer > 5.5) gl_FragColor = orb();
    else if (u_layer < .5) gl_FragColor = lance();
    else if (u_layer < 1.5) gl_FragColor = focus(v_uv*2.-1.);
    else if (u_layer < 2.5) gl_FragColor = fin();
    else if (u_layer < 3.5) gl_FragColor = fracture();
    else gl_FragColor = gather();
}
