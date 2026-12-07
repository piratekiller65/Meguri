"""Meguri launcher icon M3 (owner, 2026-12-03): the 駅 station-stamp mark with a rubber stamp just lifted, on the cream page.
Writes the vector drawables into the app: colour foreground, one-colour themed icon, and the DEV / ALPHA / BETA test copies
with the house band (Noto Sans Bold letters). Run from the repo root: python tools/icons/make_icons.py. Every shape is baked into absolute paths (rotations and scales applied here), so
Android draws exactly what was designed. The design was drawn on the full 108 canvas; the launcher shows only the middle
72 (18..90), so the whole drawing is scaled by 2/3 about the centre to keep the approved look.
The band letters are Noto Sans Bold (SIL Open Font Licence). The 駅 comes from Kosugi Maru (Apache License 2.0)."""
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
# Owner's hand placement in Lunacy (2026-12-03): the logo sits 5.41 left and 3.77 lower, midway between the spots
# picked for the round mask (2.27 lower) and the squircle (5.27 lower); one foreground serves every launcher shape
LOGO_SHIFT = (-5.41, 3.765)
GLOBAL = mul(tr(*LOGO_SHIFT), mul(about(sc(2 / 3), 54, 54), rot(-10, 54, 54)))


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

# --- test copies: the house band standard (owner, 2026-12-03; Handbook "App icons") ------------------------------
# A band across the bottom from y=74 of the 108 canvas, white Noto Sans Bold capitals 8.9 tall on baseline y=85 with
# 0.4 extra spacing, centred; alpha copies show a Greek alpha scaled to cap height (owner, 2026-12-03). Lower than 74,
# or wider spacing, and a round mask clips the longer words.
# Themed icons carry the band too (owner, 2026-12-03): a solid bar with the letters cut out, and the mark cut off 1.5
# above the bar so the tint does not run the two together.
BG = json.load(open(os.path.join(HERE, "band_glyphs.json")))  # made by band_glyphs.py
STAGES = {"dev": ("DEV", "#1E5AA8"), "alpha": ("\u03b1", "#2E7D32"), "beta": ("BETA", "#111111")}
TO_CAP = {"\u03b1"}  # lowercase letters drawn at cap height (the alpha is only about 6.7 tall at its own size)
# cap height 8.9 (was 8.4): the owner sized BETA up by hand in Lunacy (2026-12-03); the largest that clears a round mask
BAND_TOP, CAP, BASE, TRACK, GAP = 74.0, 8.9, 85.0, 0.4, 1.5


def word_cmds(word):
    scale = {c: CAP / (BG["glyphs"][c]["top"] if c in TO_CAP else BG["capHeight"]) for c in word}
    width = sum(BG["glyphs"][c]["adv"] * scale[c] for c in word) + TRACK * (len(word) - 1)
    x, out = 54 - width / 2, []
    for c in word:
        k = scale[c]
        for op in parse_svg(BG["glyphs"][c]["d"]):
            out.append(op if op[0] == "Z" else (op[0], *[(x + v * k) if i % 2 == 0 else (BASE - v * k) for i, v in enumerate(op[1:])]))
        x += BG["glyphs"][c]["adv"] * k + TRACK
    return out


def first_contour(cmds):
    out = []
    for c in cmds:
        out.append(c)
        if c[0] == "Z":
            return out
    return out


BAR = rect(0, BAND_TOP, 108, 108 - BAND_TOP)
for stage, (word, col) in STAGES.items():
    letters = word_cmds(word)
    open(f"{RES}/drawable/ic_launcher_banner_{stage}.xml", "w", encoding="utf-8").write(
        HEAD.format(note=f"The {word} band for test copies (house standard, owner 2026-12-03): Noto Sans Bold letters on a band from y=74, baseline 85; it may cover the bottom of the mark.")
        + fill(path(BAR, tr(0, 0)), col)
        + fill(path(letters, tr(0, 0)), "#FFFFFF")
        + "</vector>\n")
    # One-colour band: the bar wound against the letters' outer edges, so the letters come out as holes (non-zero fill)
    bar = BAR if (area(BAR, tr(0, 0)) > 0) != (area(first_contour(letters), tr(0, 0)) > 0) else [BAR[0]] + list(reversed(BAR[1:-1])) + [("Z",)]
    inner = mono.split(">\n", 1)[1].split("<vector", 1)[1].split(">\n", 1)[1].rsplit("</vector>", 1)[0]
    open(f"{RES}/drawable/ic_launcher_monochrome_{stage}.xml", "w", encoding="utf-8").write(
        HEAD.format(note=f"Themed icon for {word} test copies (owner, 2026-12-03): the one-colour mark cut off 1.5 above a solid band with the letters cut out.")
        + f'    <group>\n        <clip-path android:pathData="{path(rect(0, 0, 108, BAND_TOP - GAP), tr(0, 0))}" />\n'
        + inner + "    </group>\n"
        + fill(path(bar, tr(0, 0)) + " " + path(letters, tr(0, 0)), "#FFFFFF")
        + "</vector>\n")

for name in ["ic_launcher", "ic_launcher_dev", "ic_launcher_alpha", "ic_launcher_beta"]:
    p = f"{RES}/mipmap-anydpi/{name}.xml"
    s = open(p, encoding="utf-8").read()
    want = "ic_launcher_monochrome" + ("" if name == "ic_launcher" else name[len("ic_launcher"):])
    s2 = re.sub(r'<monochrome android:drawable="@drawable/[a-z_]+" />', f'<monochrome android:drawable="@drawable/{want}" />', s)
    assert want in s2, name
    open(p, "w", encoding="utf-8").write(s2)
print("ok", len(colour), len(mono))
