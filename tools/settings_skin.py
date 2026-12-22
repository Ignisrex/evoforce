"""Build the static Settings background and control atlas. Requires Pillow and NumPy."""
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parents[1] / "assets/ui/settings"
OUT.mkdir(exist_ok=True)
y, x = np.mgrid[0:900, 0:1600] / np.array([900, 1600])[:, None, None]


def light(cx, cy, w, h):
    return np.exp(-((x - cx) / w)**2 - ((y - cy) / h)**2)


# Quiet center for text. The broad sweeps stay near the edges.
v = .13 + .49*light(.1, .09, .45, .24) + .88*light(1.04, .02, .24, .5)
v += .54*light(.85, 1.1, .56, .32) + .25*light(.28, .56, .5, .5)
for i in range(7):
    d = y - 1.17 + .81*x**3 - i*.06
    v += (.09*np.exp(-abs(d)*18) + .14*np.exp(-abs(d)*600)) * x**3
for offset in (1.03, 1.12, 1.21, 1.24):
    d = x + y*.46 - offset
    v += np.exp(-abs(d)*24) * .23 * (1-y)**4
v *= np.where((y > .16) & (y < .84), .73, 1)
v *= np.where(y >= .84, .51, 1)
rgb = np.array([3, 9, 27]) + v[..., None] * [12, 72, 139]
Image.fromarray(np.clip(rgb, 0, 255).astype("uint8")).save(OUT / "blue.png")

atlas = Image.new("RGBA", (1320, 320))
# A selection ribbon with tapered highlights and an open right edge.
y, x = np.mgrid[0:96, 0:1320]
edge = np.minimum(abs(y-9), abs(y-86))
fade = np.clip(x/95, 0, 1) * np.clip((1320-x)/340, 0, 1)
shine = np.exp(-edge/6)
a = (y >= 9) & (y <= 86)
rgba = np.stack([10+73*shine, 95+115*shine, 220+35*shine,
                 fade*(a*(118-65*x/1320)+86*shine+145*(edge<1))], axis=2)
atlas.paste(Image.fromarray(np.clip(rgba, 0, 255).astype("uint8")))
for active in [0, 1]:
    tab = Image.new("RGBA", (1040, 288))
    draw = ImageDraw.Draw(tab)
    points = [(5,71), (32,18), (38,14), (222,14), (228,18), (255,71)]
    points = [(4*x, 4*y) for x, y in points]
    draw.polygon(points, "#105094" if active else "#091f40")
    draw.line(points, "#a0f4ff" if active else "#477599", 7)
    if active:
        halo = Image.new("RGBA", tab.size)
        ImageDraw.Draw(halo).line(points, "#26caff", 40)
        tab = Image.alpha_composite(halo.filter(ImageFilter.GaussianBlur(20)), tab)
    atlas.paste(tab.resize((260, 72), Image.Resampling.LANCZOS), (260*active, 100))

# White masks, drawn at high resolution for antialiasing.
icons = Image.new("RGBA", (10*192, 192))
pen = ImageDraw.Draw(icons)


def line(i, *points):
    pen.line([(i*192 + 4*a, 4*b) for a,b in points], "white", 11, joint="curve")


line(0, (5,18),(14,18),(24,9),(24,39),(14,30),(5,30),(5,18))
for r in [11,18]:
    pen.arc(((22-r)*4,(24-r)*4,(22+r)*4,(24+r)*4), -48,48,"white",11)
line(1, (3,24),(13,24),(18,11),(25,38),(31,18),(35,24),(45,24))
for sign in [-1,1]:
    line(2, *[(24+sign*x,y) for x,y in [(-15,39),(-8,32),(14,10),(16,8),(15,15),(-6,34)]])
    line(2, (24-sign*16,26),(24-sign*2,40))
line(3, (10,6),(39,25),(26,26),(34,39),(28,42),(20,29),(11,38),(10,6))
line(4, (6,9),(42,9),(42,33),(6,33),(6,9))
line(4, (24,33),(24,40))
line(4, (14,40),(34,40))
line(5, (5,39),(5,29),(15,29),(15,19),(25,19),(25,9),(41,9))
line(5, (15,41),(41,15))
line(6, (30,10),(16,24),(30,38))
line(7, (18,10),(32,24),(18,38))
pen.polygon([(8*192+38,33),(8*192+164,96),(8*192+38,159),(8*192+66,96)],"white")
for i in range(3):
    h = 12 + 9*i
    pen.rounded_rectangle((9*192+32+48*i,96-2*h,9*192+58+48*i,96+2*h), 10, "white")
atlas.paste(icons.resize((480,48),Image.Resampling.LANCZOS), (0,180))
pen = ImageDraw.Draw(atlas)
pen.rounded_rectangle((0,240,79,281), 8, "#092041", "#c3defc", 2)
pen.rounded_rectangle((90,240,105,271), 6, "#e2ffff", "#53ccff", 2)
for i in range(32):
    pen.line((120, 240+i, 151, 240+i), (47, 224, 255, int(80*np.exp(-abs(i-16)/6))))
atlas.save(OUT / "controls.png")
