# SPDX-License-Identifier: AGPL-3.0-or-later
# Copyright (c) 2026 DFD (dfdx047)
# Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

"""Renders the launcher icon (adaptive foreground/background + legacy square/round) from the
emblem drawn in Brand.kt: the Vitruvian circle with its ticks, the square standing on the
circle's lowest point, the X of its diagonals and the diamond core. Run from the project root."""
import math, os
from PIL import Image, ImageDraw, ImageFilter

ACC = (0x8F, 0xDB, 0x4F)
METAL = (0xE8, 0xDF, 0xC4)
BG = (0x09, 0x0D, 0x0B)
DYN = (0x1D, 0x4F, 0x3A)
RES = "app/src/main/res"
DENS = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
SS = 4  # supersampling

def lerp(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def background(px):
    n = px * SS
    img = Image.new("RGB", (n, n), BG)
    d = ImageDraw.Draw(img)
    cx, cy = n * 0.5, n * 0.56
    steps = 120
    for i in range(steps, 0, -1):
        t = i / steps
        r = n * 0.75 * t
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=lerp(DYN, BG, t ** 0.7))
    # Fine measuring lines, like the setting-out of a plan.
    for k in range(1, 12):
        y = n * k / 12
        d.line([(0, y), (n, y)], fill=lerp(BG, ACC, 0.05), width=max(1, SS))
    return img.resize((px, px), Image.LANCZOS)

def emblem(px, scale):
    """The emblem on a transparent px square; scale = emblem size / px."""
    n = px * SS
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    s = n * scale
    cx, cy = n / 2, n / 2
    r = s * 0.44
    line = s * 0.038
    half = r * 0.80
    bottom = cy + r
    top = bottom - half * 2
    sq = (cx, (top + bottom) / 2)
    # glow
    glow = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    g = ImageDraw.Draw(glow)
    gr = s * 0.30
    g.ellipse([sq[0] - gr, sq[1] - gr, sq[0] + gr, sq[1] + gr], fill=ACC + (150,))
    glow = glow.filter(ImageFilter.GaussianBlur(s * 0.12))
    img.alpha_composite(glow)
    d = ImageDraw.Draw(img)
    # circle + quarter ticks
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=METAL + (255,), width=int(line))
    for k in range(4):
        a = math.radians(k * 90 - 90)
        p1 = (cx + math.cos(a) * (r - s * 0.055), cy + math.sin(a) * (r - s * 0.055))
        p2 = (cx + math.cos(a) * (r + s * 0.055), cy + math.sin(a) * (r + s * 0.055))
        d.line([p1, p2], fill=METAL + (255,), width=int(line))
    # square
    d.rectangle([cx - half, top, cx + half, bottom], outline=METAL + (205,), width=int(line))
    # beams: white at the crossing to the accent at the corners
    # one radial gradient (white at the crossing, accent outwards) seen through the two diagonals
    grad = Image.new("RGBA", (n, n), ACC + (255,))
    gd = ImageDraw.Draw(grad)
    reach = half * 1.45
    for i in range(160, 0, -1):
        t = i / 160
        rr = reach * t
        gd.ellipse([sq[0] - rr, sq[1] - rr, sq[0] + rr, sq[1] + rr], fill=lerp((255, 255, 255), ACC, min(1, t * 1.25)) + (255,))
    m = Image.new("L", (n, n), 0)
    md = ImageDraw.Draw(m)
    w = int(line * 1.8)
    for dx, dy in [(-1, -1), (1, 1)], [(1, -1), (-1, 1)]:
        a = (sq[0] + dx[0] * half, sq[1] + dx[1] * half); b = (sq[0] + dy[0] * half, sq[1] + dy[1] * half)
        md.line([a, b], fill=255, width=w)
        for e in (a, b): md.ellipse([e[0] - w / 2, e[1] - w / 2, e[0] + w / 2, e[1] + w / 2], fill=255)
    img.paste(grad, (0, 0), m)
    d = ImageDraw.Draw(img)
    dd = s * 0.07
    d.polygon([(sq[0], sq[1] - dd), (sq[0] + dd, sq[1]), (sq[0], sq[1] + dd), (sq[0] - dd, sq[1])], fill=(255, 255, 255, 255))
    return img.resize((px, px), Image.LANCZOS)

def mask(px, round_):
    n = px * SS
    m = Image.new("L", (n, n), 0)
    d = ImageDraw.Draw(m)
    if round_: d.ellipse([0, 0, n - 1, n - 1], fill=255)
    else: d.rounded_rectangle([0, 0, n - 1, n - 1], radius=n * 0.22, fill=255)
    return m.resize((px, px), Image.LANCZOS)

for name, k in DENS.items():
    out = f"{RES}/mipmap-{name}"
    os.makedirs(out, exist_ok=True)
    big = int(108 * k)
    background(big).save(f"{out}/ic_launcher_background.webp", lossless=True)
    emblem(big, 0.60).save(f"{out}/ic_launcher_foreground.webp", lossless=True)
    small = int(48 * k)
    for fname, rnd in [("ic_launcher.webp", False), ("ic_launcher_round.webp", True)]:
        base = background(small).convert("RGBA")
        base.alpha_composite(emblem(small, 0.80))
        base.putalpha(mask(small, rnd))
        base.save(f"{out}/{fname}", lossless=True)
# a large preview for the docs / store
prev = background(512).convert("RGBA"); prev.alpha_composite(emblem(512, 0.62)); prev.save("build/lab/icon-preview.png")
print("ok")
