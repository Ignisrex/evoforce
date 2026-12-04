// Guard barrier: a cut-corner hard-light band drawn on a pixel grid.
#ifdef GL_ES
precision mediump float;
#endif

varying vec2 v_texCoords;

uniform sampler2D u_texture;
uniform float u_form;   // 0 gone .. 1 fully formed
uniform float u_block;  // age of the last blocked hit, 0..1 (1 = none)
uniform float u_parry;  // age of the last parry, 0..1 (1 = none)

const vec2 GRID = vec2(60.0, 26.0);
const vec2 HALF = vec2(25.0, 8.0);
const float CUT = 4.0;
// Kept dim on purpose: the battle pass blooms anything bright into a blur.
const vec3 BASE = vec3(0.08, 0.30, 0.78);
const vec3 HOT = vec3(0.50, 0.78, 1.0);

float panel(vec2 q) {
    vec2 a = abs(q);
    float box = max(a.x - HALF.x, a.y - HALF.y);
    float cut = (a.x + a.y - (HALF.x + HALF.y - CUT)) * 0.7071;
    return max(box, cut);
}

void main() {
    vec2 q = floor(v_texCoords * GRID) + 0.5 - GRID * 0.5;
    vec2 a = abs(q);
    float sd = panel(q);

    float edge = step(-1.0, sd) * step(sd, 0.0);
    float inner = step(-4.0, sd) * step(sd, -3.0);
    float inside = step(sd, -1.0);

    // The edge is traced from the four corners and meets mid-side.
    float trace = clamp(u_form / 0.55, 0.0, 1.0);
    float along = max((HALF.x - a.x) / HALF.x, (HALF.y - a.y) / HALF.y);
    float drawn = step(along, trace);
    float head = drawn * step(trace - 0.12, along) * step(trace, 0.999);

    float body = floor(clamp((u_form - 0.45) / 0.55, 0.0, 1.0) * 4.0) / 4.0;
    float rim = floor(clamp(1.0 + sd / 8.0, 0.0, 1.0) * 3.0 + 0.5) / 3.0;
    float diamond = a.x + a.y;
    float sigil = step(3.5, diamond) * step(diamond, 4.5) + step(diamond, 1.5);

    float hit = 1.0 - u_block;
    float ripple = inside * step(abs(length(q) - u_block * 28.0), 0.8) * hit;

    float flare = 1.0 - u_parry;
    float flash = inside * flare * flare;
    float thick = step(-2.0, sd) * step(sd, 0.0) * step(0.5, flare);
    float ring = u_parry * 4.0;
    float bloom = step(ring, sd) * step(sd, ring + 1.0) * flare;

    float lines = edge * drawn + thick
                + body * (inner * 0.35 + sigil * 0.8)
                + ripple + bloom;
    float tint = inside * body * (0.10 + 0.22 * rim) + flash * 0.7;
    float white = clamp(head + flash + thick + hit * 0.5 * edge + bloom * 0.5, 0.0, 1.0);

    float alpha = clamp(max(lines, tint), 0.0, 1.0);
    vec3 col = mix(BASE, HOT, white);
    // SpriteBatch always binds u_texture (the white pixel), so it has to stay live.
    gl_FragColor = vec4(col * alpha, alpha) * texture2D(u_texture, v_texCoords).a;
}
