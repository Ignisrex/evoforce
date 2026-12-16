#ifdef GL_ES
precision highp float;
#endif

varying vec2 v_pool;
uniform sampler2D u_basin;
uniform vec3 u_map;
uniform float u_phase;
uniform vec2 u_fan;
uniform vec2 u_prism;

// Broken strips of reflected crystal light, compressed toward the near bank.
float reflection(vec2 source, vec2 p, float drift) {
    vec2 center = u_map.xy + 0.5 * u_map.z;
    vec2 delta = p - mix(center, source, vec2(.34,.18));
    float width = .46 + .17 * sin(8.0*p.y + 2.0*u_phase);
    float x = abs(delta.x + .22*delta.y + .38*drift);
    return (1.0 - smoothstep(.0, width, x)) * (1.0 - smoothstep(.4, 2.2, abs(delta.y)));
}

void main() {
    vec2 p = v_pool;
    vec2 basin = texture2D(u_basin, (p - u_map.xy) / u_map.z).rg;
    float t = u_phase;
    float a = sin(p.x*3.7 + p.y*5.4 + t*5.);
    float b = sin(p.x*6.1 - p.y*9.3 - t*8.);
    float swell = sin(p.y*13. + a*.84 + b*.44 + t*6.);
    float drift = .58*swell + .27*a + .15*b;
    float crest = sin(28.*p.y + 1.75*drift + t*9.);
    float cuts = smoothstep(.72,.93,crest) * smoothstep(.15,.63,a*.6+b*.4);
    float edge = basin.y;
    float deep = smoothstep(.0,.32,basin.x);
    vec3 color = mix(vec3(.067,.52,.53),vec3(.027,.245,.395),deep);
    float light = 1. - smoothstep(.3,3.3,length((p-vec2(.25,-7.65))*vec2(.86,1.)));
    color += vec3(.015,.22,.29)*light;
    color += vec3(.01,.083,.097)*(smoothstep(.17,.32,drift)-.48);
    float glint = reflection(u_fan,p,drift) + .64*reflection(u_prism,p,drift);
    color += vec3(.025,.25,.27)*glint*(.24 + smoothstep(.12,.52,swell));
    color = mix(color,vec3(.55,.99,1.),cuts*(.27+.55*glint));
    color *= .64 + .36*smoothstep(.0,.46,edge);
    float wash = edge + .023*a + .012*b;
    float foam = 1.-smoothstep(.018,.052,abs(wash-.064));
    foam *= smoothstep(.05,.84,a+.5*b);
    float fringe = 1.-smoothstep(.008,.027,abs(wash-.18-.033*swell));
    color = mix(color,vec3(.56,.94,.88),.76*foam+.48*fringe*smoothstep(.36,.88,b));
    color *= .77+.23*smoothstep(.0,.056,edge);
    gl_FragColor = vec4(color,1.);
}
