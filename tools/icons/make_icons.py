"""Meguri launcher icon M3 (owner, 2026-12-03): the 駅 station-stamp mark with a rubber stamp just lifted, on the cream page.
Writes the vector drawables into the app: colour foreground, one-colour themed icon, and the DEV / ALPHA / BETA test copies
with a thinner band and bold letters. Run from the repo root: python tools/icons/make_icons.py. Every shape is baked into absolute paths (rotations and scales applied here), so
Android draws exactly what was designed. The design was drawn on the full 108 canvas; the launcher shows only the middle
72 (18..90), so the whole drawing is scaled by 2/3 about the centre to keep the approved look.
The 駅 comes from Kosugi Maru (Apache License 2.0)."""
import json, math, re
import os
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "app", "src", "main", "res")
G = json.load(open(os.path.join(HERE, "eki.json")))  # made by eki_glyph.py
R, RD, INK, INK2 = "#C8342B", "#8E1F19", "#2F2A26", "#4A433D"


# --- affine transforms, as (a, b, c, d, e, f): x' = a x + c y + e, y' = b x + d y + f -----------------
def mul(m, n):  # m after n
    a, b, c, d, e, f = m; A, B, C, D, E, F = n
    return (a * A + c * B, b * A + d * B, a * C + c * D, b * C + d * D, a * E + c * F + e, b * E + d * F + f)
def tr(x, y): return (1, 0, 0, 1, x, y)
def sc(sx, sy=None): return (sx, 0, 0, sx if sy is None else sy, 0, 0)
def rot(deg, cx=0, cy=0):
    r = math.radians(deg); co, si = math.cos(r), math.sin(r)
    return mul(tr(cx, cy), mul((co, si, -si, co, 0, 0), tr(-cx, -cy)))
def about(m, cx, cy): return mul(tr(cx, cy), mul(m, tr(-cx, -cy)))
def ap(m, x, y): return (m[0] * x + m[2] * y + m[4], m[1] * x + m[3] * y + m[5])

# Owner, 2026-12-03 (round 8, D): the whole drawing turned a further 10 degrees anticlockwise about the icon centre.
GLOBAL = mul(about(sc(2 / 3), 54, 54), rot(-10, 54, 54))


def path(cmds, m):
    """cmds: list of (op, x, y, ...) with absolute points; ops M L Q C Z. Returns pathData under transform m."""
    out = []
    for c in cmds:
        if c[0] == "Z": out.append("Z"); continue
        pts = [ap(m, c[i], c[i + 1]) for i in range(1, len(c), 2)]
        out.append(c[0] + " ".join(f"{x:.2f},{y:.2f}" for x, y in pts))
    return " ".join(out)


def parse_svg(d):
    """fontTools SVGPathPen output (M L H V Q C Z, absolute) into point commands."""
    toks = re.findall(r"[MLHVQCZ]|-?\d*\.?\d+(?:e-?\d+)?", d)
    cmds, i, cur, start, op = [], 0, (0, 0), (0, 0), None
    while i < len(toks):
        t = toks[i]
        if t in "MLHVQCZ":
            op = t; i += 1
            if op == "Z": cmds.append(("Z",)); cur = start; continue
        n = {"M": 2, "L": 2, "H": 1, "V": 1, "Q": 4, "C": 6}[op]
        v = [float(x) for x in toks[i:i + n]]; i += n
        if op == "H": cmds.append(("L", v[0], cur[1])); cur = (v[0], cur[1])
        elif op == "V": cmds.append(("L", cur[0], v[0])); cur = (cur[0], v[0])
        else:
            cmds.append((op, *v)); cur = (v[-2], v[-1])
            if op == "M": start = cur; op = "L"
    return cmds


def rrect(x, y, w, h, r):
    k = 0.5523 * r
    return [("M", x + r, y), ("L", x + w - r, y), ("C", x + w - r + k, y, x + w, y + r - k, x + w, y + r),
            ("L", x + w, y + h - r), ("C", x + w, y + h - r + k, x + w - r + k, y + h, x + w - r, y + h),
            ("L", x + r, y + h), ("C", x + r - k, y + h, x, y + h - r + k, x, y + h - r),
            ("L", x, y + r), ("C", x, y + r - k, x + r - k, y, x + r, y), ("Z",)]


def rect(x, y, w, h): return [("M", x, y), ("L", x + w, y), ("L", x + w, y + h), ("L", x, y + h), ("Z",)]


def ellipse(cx, cy, rx, ry):
    k = 0.5523
    return [("M", cx + rx, cy), ("C", cx + rx, cy + k * ry, cx + k * rx, cy + ry, cx, cy + ry),
            ("C", cx - k * rx, cy + ry, cx - rx, cy + k * ry, cx - rx, cy), ("C", cx - rx, cy - k * ry, cx - k * rx, cy - ry, cx, cy - ry),
            ("C", cx + k * rx, cy - ry, cx + rx, cy - k * ry, cx + rx, cy), ("Z",)]


# --- the design (mockup coordinates, as approved) -------------------------------------------------------
MCX, MCY, MSZ, MROT = 50, 60, 50, -6
M_MARK = mul(GLOBAL, rot(MROT, MCX, MCY))
x0, y0, x1, y1 = G["bbox"]
kk = MSZ * 0.6 / (x1 - x0)
M_GLYPH = mul(M_MARK, mul(tr(MCX - (x0 + x1) / 2 * kk, MCY + 0.5 + (y0 + y1) / 2 * kk), sc(kk, -kk)))
FRAME = rrect(MCX - MSZ / 2, MCY - MSZ / 2, MSZ, MSZ, MSZ * 0.12)
FRAME_W = MSZ * 0.09 * 2 / 3
GLYPH = parse_svg(G["d"])

TCX, TCY = 78, 28  # owner, 2026-12-03: the stamp larger (1.8x), may touch the 駅's top-right corner, some of the handle still showing
M_TOOL = mul(GLOBAL, mul(about(sc(1.8), TCX, TCY), rot(38, TCX, TCY)))
cx, cy = TCX, TCY
KNOB, NECK = ellipse(cx, cy - 19, 8.5, 7.5), rect(cx - 4, cy - 14, 8, 10)
TOP, BODY, RUB = rrect(cx - 17, cy - 5, 34, 5, 1.5), rrect(cx - 17, cy - 1, 34, 11, 1.5), rect(cx - 15, cy + 10, 30, 3.2)
# One-colour pieces: the same stamp with thin gaps where the colour version changes shade
TOP_M, BODY_M, RUB_M = rrect(cx - 17, cy - 5, 34, 3.8, 1.5), rrect(cx - 17, cy + 0.2, 34, 9.4, 1.5), rect(cx - 15, cy + 10.9, 30, 2.3)
# The gap that keeps the stamp apart from the mark it overlaps (stamp outline grown by 2.5), as a hole in the mark's clip
g = 2.5
HALO = [("M", cx - 17 - g, cy - 5 - g), ("L", cx - 4 - g, cy - 5 - g), ("L", cx - 4 - g, cy - 26.5 - g), ("L", cx + 4 + g, cy - 26.5 - g),
        ("L", cx + 4 + g, cy - 5 - g), ("L", cx + 17 + g, cy - 5 - g), ("L", cx + 17 + g, cy + 13.2 + g), ("L", cx - 17 - g, cy + 13.2 + g), ("Z",)]


def area(cmds, m):
    p = [ap(m, c[1], c[2]) for c in cmds if c[0] in "ML"]
    return sum(p[i][0] * p[(i + 1) % len(p)][1] - p[(i + 1) % len(p)][0] * p[i][1] for i in range(len(p))) / 2


outer = rect(0, 0, 108, 108)
halo = HALO if (area(HALO, M_TOOL) > 0) != (area(outer, tr(0, 0)) > 0) else [HALO[0]] + list(reversed(HALO[1:-1])) + [("Z",)]
CLIP = path(outer, tr(0, 0)) + " " + path(halo, M_TOOL)

HEAD = """<?xml version="1.0" encoding="utf-8"?>
<!-- {note}
     Generated by make_icons.py (owner, 2026-12-03, logo M3); the 駅 is from Kosugi Maru (Apache License 2.0). -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
"""
def fill(d, col): return f'    <path android:fillColor="{col}" android:pathData="{d}" />\n'
def stroke(d, col, w): return f'    <path android:fillColor="#00000000" android:strokeColor="{col}" android:strokeWidth="{w:.2f}" android:strokeLineJoin="round" android:pathData="{d}" />\n'

colour = (HEAD.format(note="The Meguri mark: a station stamp's 駅 on the page, the rubber stamp just lifted.")
          + stroke(path(FRAME, M_MARK), R, FRAME_W) + fill(path(GLYPH, M_GLYPH), R)
          + "".join(fill(path(s, M_TOOL), c) for s, c in [(KNOB, R), (NECK, R), (TOP, INK2), (BODY, INK), (RUB, RD)])
          + "</vector>\n")
mono = (HEAD.format(note="Themed icon (Android 13+): the Meguri mark in one colour; the launcher tints it. A thin gap keeps the stamp apart from the mark.")
        + f'    <group>\n        <clip-path android:pathData="{CLIP}" />\n'
        + "    " + stroke(path(FRAME, M_MARK), "#FFFFFF", FRAME_W) + "    " + fill(path(GLYPH, M_GLYPH), "#FFFFFF") + "    </group>\n"
        + "".join(fill(path(s, M_TOOL), "#FFFFFF") for s in [KNOB, NECK, TOP_M, BODY_M, RUB_M])
        + "</vector>\n")
open(f"{RES}/drawable/ic_launcher_foreground.xml", "w", encoding="utf-8").write(colour)
open(f"{RES}/drawable/ic_launcher_monochrome.xml", "w", encoding="utf-8").write(mono)

# --- test copies: a thinner band with bold letters (owner, 2026-12-03) ---------------------------------------
LET = {
    "D": [["M", 0, 0], ["L", 0, 8], ["L", 2.6, 8], ["Q", 5, 8, 5, 5.4], ["L", 5, 2.6], ["Q", 5, 0, 2.6, 0], ["Z"]],
    "E": [["M", 4.8, 0], ["L", 0, 0], ["L", 0, 8], ["L", 4.8, 8], ["M", 0, 4], ["L", 4, 4]],
    "V": [["M", 0, 0], ["L", 2.5, 8], ["L", 5, 0]],
    "A": [["M", 0, 8], ["L", 2.5, 0], ["L", 5, 8], ["M", 0.95, 5.1], ["L", 4.05, 5.1]],
    "L": [["M", 0, 0], ["L", 0, 8], ["L", 4.8, 8]],
    "P": [["M", 0, 8], ["L", 0, 0], ["L", 3, 0], ["Q", 5, 0, 5, 2.1], ["Q", 5, 4.2, 3, 4.2], ["L", 0, 4.2]],
    "H": [["M", 0, 0], ["L", 0, 8], ["M", 5, 0], ["L", 5, 8], ["M", 0, 4], ["L", 5, 4]],
    "B": [["M", 0, 4], ["L", 3.2, 4], ["Q", 5, 4, 5, 6], ["Q", 5, 8, 3.2, 8], ["L", 0, 8], ["L", 0, 0], ["L", 2.9, 0], ["Q", 4.6, 0, 4.6, 2], ["Q", 4.6, 4, 2.9, 4]],
    "T": [["M", 0, 0], ["L", 5, 0], ["M", 2.5, 0], ["L", 2.5, 8]],
}
STAGES = {"dev": ("DEV", "#1E5AA8"), "alpha": ("ALPHA", "#2E7D32"), "beta": ("BETA", "#111111")}
BAND_TOP, LET_TOP, ADV, BOLD = 74.0, 76.0, 7.6, 2.4


def word_cmds(word):
    w = (len(word) - 1) * ADV + 5
    ox0 = 54 - w / 2
    out = []
    for i, ch in enumerate(word):
        for c in LET[ch]:
            out.append(("Z",) if c[0] == "Z" else (c[0], *[(ox0 + i * ADV + v) if k % 2 == 0 else (LET_TOP + v) for k, v in enumerate(c[1:])]))
    return out


for stage, (word, col) in STAGES.items():
    open(f"{RES}/drawable/ic_launcher_banner_{stage}.xml", "w", encoding="utf-8").write(
        HEAD.format(note=f"The {word} band for test copies: thinner, bold letters (owner, 2026-12-03); it may cover the bottom of the mark.")
        + fill(path(rect(0, BAND_TOP, 108, 108 - BAND_TOP), tr(0, 0)), col)
        + f'    <path android:fillColor="#00000000" android:strokeColor="#FFFFFF" android:strokeWidth="{BOLD}" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="{path(word_cmds(word), tr(0, 0))}" />\n'
        + "</vector>\n")

for name in ["ic_launcher", "ic_launcher_dev", "ic_launcher_alpha", "ic_launcher_beta"]:
    p = f"{RES}/mipmap-anydpi/{name}.xml"
    s = open(p, encoding="utf-8").read()
    s2 = s.replace('<monochrome android:drawable="@drawable/ic_launcher_foreground" />', '<monochrome android:drawable="@drawable/ic_launcher_monochrome" />')
    assert "ic_launcher_monochrome" in s2, name
    open(p, "w", encoding="utf-8").write(s2)
print("ok", len(colour), len(mono))
