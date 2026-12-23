#ifdef GL_ES
#extension GL_OES_standard_derivatives : enable
precision highp float;
#endif
varying vec2 v_uv;
varying vec3 v_edge;
uniform float u_time;
uniform float u_guard;
uniform float u_form;
uniform float u_block;
uniform float u_parry;
uniform float u_break;

void main() {
    vec2 p = (v_uv-.5)*vec2(1.6,1.);
    vec2 q = abs(p)-vec2(.774,.47);
    float d = -max(max(q.x,q.y), (q.x+q.y+.14)*.707);
    float aa = clamp(.62*fwidth(d),.003,.024);
    float coverage = smoothstep(-aa,aa,d);
    float rim = 1.-smoothstep(.024-aa,.024+aa,d);
    float silver = 1.-smoothstep(.003,.003+aa,abs(d-.048));
    float front = .88*u_form-abs(p.x);
    float reveal = smoothstep(0.,.08,front)*u_form;
    float edge = min(min(v_edge.x,v_edge.y),v_edge.z);
    float seam = 1.-smoothstep(.0,max(.01,.63*fwidth(edge)),edge);
    float fatigue = clamp(1.-2.*u_guard,0.,1.);
    float reach = min(length(p-vec2(-.43,.44)), length(p-vec2(.37,-.42))+.09);
    float cracks = seam*(1.-smoothstep(.76*fatigue,.76*fatigue+.08,reach))*min(1.,fatigue*12.);
    float warning = (1.-smoothstep(.2,.25,u_guard))*(.57+.34*sin(15.*u_time));
    float sheen = abs(p.x-.19*p.y-.55*sin(u_time*1.7));
    float reflection = 1.-smoothstep(.026,.064,sheen);
    float block = (1.-u_block)*exp(-22.*abs(length(p)-.94*u_block));
    float wave = (1.-u_parry)*exp(-26.*abs(length(p)-1.38*u_parry));
    float parry = (1.-u_parry)*(1.-u_parry);
    vec3 light = mix(vec3(.48,.92,1.),vec3(1.,.46,.08),warning);
    vec3 face = mix(vec3(.06,.27,.55),vec3(.29,.7,.94),reflection);
    float alpha = .24+.17*reflection+.22*silver;
    float shine = max(max(rim,cracks),max(block,1.-smoothstep(.07,.12,front)));
    if (u_break >= 0.) {
        shine = max(seam,1.-smoothstep(.0,.21,u_break));
        light = vec3(.86,.99,1.);
        alpha = .58;
        reveal *= 1.-smoothstep(.48,1.,u_break);
    }
    vec3 color = mix(face,light,shine);
    color = mix(color,vec3(1.,.86,.42),parry);
    color = mix(color,vec3(1.,1.,.93),wave);
    shine = max(shine,wave);
    gl_FragColor = vec4(color, coverage*reveal*max(alpha,max(.95*shine,parry)));
}
