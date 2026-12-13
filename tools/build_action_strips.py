"""
Cut a monster's non-idle pose frames into runtime strips.

Action poses reach outside the idle footprint (a lunging arm, a falling body), so
their cell is the idle box grown by PAD on every side. The idle box stays dead
centre in the cell, which is the whole contract with the renderer: it draws a
frame at (frame width / idle frame width) times the idle quad, centred on it, so
the character keeps its size and its feet stay on the idle floor line.

Source:  tools/pixellab_raw/<monster>/<state>/<se|sw>/<N>.png   (256px canvas)
Dest:    assets/sprites/<monster>/<state>/<se|sw>.png           (one row, square cells)

Run tools/normalize_idle.py first; this reuses its idle box.

Usage:
    python tools/build_action_strips.py beastkin
"""
import os
import sys
from PIL import Image

from normalize_idle import RAW, DEST, FACINGS, MARGIN, strip_bbox, place

STATES = ["move", "attack_windup", "attack_release", "cast_windup", "cast_release", "hurt", "death"]
PAD = 52  # px added on every side of the idle box


def idle_boxes(monster):
    bboxes, cell = {}, None
    for d in FACINGS:
        im = Image.open(os.path.join(RAW, monster, "idle", d, "spritesheet.png")).convert("RGBA")
        cell = im.height
        bboxes[d] = strip_bbox(im, cell)
    side = min(cell, max(max(b[2] - b[0], b[3] - b[1]) for b in bboxes.values()) + 2 * MARGIN)
    return {d: place(bboxes[d], side, cell) for d in FACINGS}, side


def process(monster):
    corners, side = idle_boxes(monster)
    cell = side + 2 * PAD
    for state in STATES:
        for d in FACINGS:
            src = os.path.join(RAW, monster, state, d)
            if not os.path.isdir(src):
                continue
            left, top = corners[d][0] - PAD, corners[d][1] - PAD
            n = len([f for f in os.listdir(src) if f.endswith(".png")])
            out = Image.new("RGBA", (n * cell, cell), (0, 0, 0, 0))
            for i in range(n):
                im = Image.open(os.path.join(src, f"{i}.png")).convert("RGBA")
                box = (left, top, left + cell, top + cell)
                bb = im.getbbox()
                if bb and (bb[0] < box[0] or bb[1] < box[1] or bb[2] > box[2] or bb[3] > box[3]):
                    raise SystemExit(f"{monster}/{state}/{d}/{i}.png {bb} does not fit {box}: raise PAD")
                out.paste(im.crop(box), (i * cell, 0))
            dst = os.path.join(DEST, monster, state, f"{d}.png")
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            out.save(dst)
            print(f"{monster}/{state}/{d}: {n} frames, cell {cell} (idle {side})")


if __name__ == "__main__":
    for m in sys.argv[1:] or ["beastkin"]:
        process(m)
