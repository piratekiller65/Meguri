"""Meguri's launcher icons in Lunacy as native layers (no SVG import), ported from eSaifu's builder
(docs/design/icon/lunacy/lunacy_icons.py in the eSaifu repo). Each icon is a GROUP: [mask, background, artwork...];
clip-paths become a GROUP whose bottom layer is a mask path. Paths carry their exact bounds as the frame, with the
path data shifted to start at the frame corner (Lunacy's placement rule), and non-zero winding.
Needs Lunacy 15+ running with its MCP server on; works in the open document named "Meguri icons".
usage: python tools/icons/lunacy/lunacy_icons.py Y0 [--probe]   (Y0 = top of the grid in page coordinates).
Adds the grid without saving; delete the old grid first if rebuilding, then save in Lunacy."""
import json, os, re, sys, uuid
import xml.etree.ElementTree as ET
import numpy as np
from matplotlib.path import Path
Y0 = float(sys.argv[1]); PROBE = "--probe" in sys.argv
sys.argv = [sys.argv[0]]
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lunacy_mcp import Lunacy
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", "app", "src", "main", "res", "drawable") + "/"
A = "{http://schemas.android.com/apk/res/android}"
CREAM, THEMED_BG, THEMED_INK = "F4EFE6", "D6E3FF", "1F3A68"
NAMES = ["Frame", "駅", "Knob", "Neck", "Top", "Body", "Rubber"]
STAGES = [("", "Release"), ("dev", "DEV"), ("alpha", "α Alpha"), ("beta", "BETA")]
PITCH = 100


def tokens(d):
    return re.findall(r"[MLQCZ]|-?\d*\.?\d+(?:e-?\d+)?", d)


def bounds(d):
    verts, codes, cmd, nums = [], [], None, []
    toks = tokens(d) + ["M"]
    n = {"M": 2, "L": 2, "Q": 4, "C": 6, "Z": 0}
    code = {"M": [Path.MOVETO], "L": [Path.LINETO], "Q": [Path.CURVE3] * 2, "C": [Path.CURVE4] * 3}
    for t in toks:
        if t.isalpha():
            if t == "Z" and verts:
                pass
            cmd = t
            continue
        nums.append(float(t))
        if len(nums) == n[cmd]:
            pts = list(zip(nums[::2], nums[1::2]))
            verts += pts; codes += code[cmd]
            nums = []
            if cmd == "M":
                cmd = "L"
    b = Path(np.array(verts), codes).get_extents()
    return [round(b.x0, 4), round(b.y0, 4), round(b.width, 4), round(b.height, 4)]


def shift(d, dx, dy):
    out, axis = [], 0
    for t in tokens(d):
        if t.isalpha():
            axis = 0; out.append(t); continue
        v = float(t) + (dx if axis == 0 else dy); axis ^= 1
        out.append(f"{v:.4f}".rstrip("0").rstrip("."))
    return " ".join(out)


def colour(c):
    c = c.lstrip("#").upper()
    return None if (len(c) == 8 and c[:2] == "00") else c[-6:]


def path_layer(name, d, fill=None, stroke=None, width=0, tint=None):
    f = bounds(d)
    l = {"_t": "PATH", "name": name, "pathData": shift(d, -f[0], -f[1]), "frame": f, "winding": 0}
    fill = tint if (tint and fill) else fill
    if fill:
        l["fill"] = fill
    else:
        l["fills"] = []
    if stroke:
        l.update({"border": tint or stroke, "thickness": float(width), "lineJoin": 1, "linePos": 0})
    return l


def convert(node, names, tint=None):
    out = []
    for ch in node:
        if ch.tag == "path":
            nm = names.pop(0) if names else "Band, letters cut out"
            out.append(path_layer(nm, ch.get(A + "pathData"), colour(ch.get(A + "fillColor", "#00000000")),
                                  ch.get(A + "strokeColor") and colour(ch.get(A + "strokeColor")),
                                  ch.get(A + "strokeWidth", 0), tint))
        elif ch.tag == "group":
            clip = ch.find("clip-path")
            m = dict(path_layer("Clip (mask)", clip.get(A + "pathData"), "000000"), mask=True)
            out.append({"_t": "GROUP", "name": "Clipped", "layers": [m] + convert(ch, names, tint)})
    return out


def colour_art(stage):
    fg = convert(ET.parse(D + "ic_launcher_foreground.xml").getroot(), list(NAMES))
    art = [{"_t": "GROUP", "name": "Mark", "layers": fg[:2]}, {"_t": "GROUP", "name": "Stamp", "layers": fg[2:]}]
    if stage:
        bar, letters = convert(ET.parse(D + f"ic_launcher_banner_{stage}.xml").getroot(), ["Bar", "Letters"])
        art.append({"_t": "GROUP", "name": "Band", "layers": [bar, letters]})
    return art


def themed_art(stage):
    """The Android themed drawable cuts the halo and the band gap with clip-paths. Lunacy's nested masks don't scope
    the same way, so here they are drawn instead: a halo shape and a gap strip in the background colour."""
    f = f"ic_launcher_monochrome_{stage}.xml" if stage else "ic_launcher_monochrome.xml"
    names = list(NAMES)

    def flat(node):
        out = []
        for ch in node:
            if ch.tag == "path":
                nm = names.pop(0) if names else "Band, letters cut out"
                out.append(path_layer(nm, ch.get(A + "pathData"), colour(ch.get(A + "fillColor", "#00000000")),
                                      ch.get(A + "strokeColor") and colour(ch.get(A + "strokeColor")),
                                      ch.get(A + "strokeWidth", 0), THEMED_INK))
            elif ch.tag == "group":
                clip = ch.find("clip-path").get(A + "pathData")
                subs = ["M" + s for s in clip.split("M")[1:]]
                out += flat(ch)
                if len(subs) > 1:   # mark clip: canvas outline + halo around the stamp
                    out.append(path_layer("Halo (background colour, keeps the stamp apart from the mark)", subs[1].strip(), THEMED_BG))
                else:               # band gap: everything above it is cut at 72.5
                    # Android cuts the logo off at 72.5; cover everything below it so the gap and the letter holes stay clear
                    out.append({"_t": "RECT", "name": "Band gap (background colour, hides the logo below 72.5)",
                                "frame": [0, 72.5, 108, 35.5], "fill": THEMED_BG})
        return out
    art = flat(ET.parse(D + f).getroot())
    mark = [l for l in art if l["name"] in ("Frame", "駅")]
    stamp = [l for l in art if l["name"] in NAMES[2:]]
    rest = [l for l in art if l not in mark and l not in stamp]
    halo = [l for l in rest if l["name"].startswith("Halo")]
    other = [l for l in rest if not l["name"].startswith("Halo")]
    return ([{"_t": "GROUP", "name": "Mark", "layers": mark}] + halo +
            [{"_t": "GROUP", "name": "Stamp", "layers": stamp}] + other)


ROUND = {"_t": "OVAL", "name": "Mask: round r36", "frame": [18, 18, 72, 72], "fill": "000000", "mask": True}
def sq(x, y):
    return f"{18 + x * 0.72:g} {18 + y * 0.72:g}"
SQ_D = (f"M{sq(50,0)} C{sq(10,0)} {sq(0,10)} {sq(0,50)} C{sq(0,90)} {sq(10,100)} {sq(50,100)} "
        f"C{sq(90,100)} {sq(100,90)} {sq(100,50)} C{sq(100,10)} {sq(90,0)} {sq(50,0)} Z")
MASKS = {"round": ROUND, "squircle": dict(path_layer("Mask: squircle (AOSP)", SQ_D, "000000"), mask=True)}


def moved(l, x, y):
    l = dict(l)
    if "frame" in l:
        f = l["frame"]; l["frame"] = [round(f[0] + x, 4), round(f[1] + y, 4), f[2], f[3]]
    if "layers" in l:
        l["layers"] = [moved(c, x, y) for c in l["layers"]]
    return l


# Owner's hand placement (2026-12-03, Release colour round / squircle): the logo moved left and down, differently per mask
# The app drawables already carry the midpoint (make_icons.py LOGO_SHIFT = -5.41, 3.765), so these are relative to it
LOGO_SHIFT = {"round": {"Mark": (0.01, -1.495), "Stamp": (-0.01, -1.505)},
              "squircle": {"Mark": (0.01, 1.505), "Stamp": (-0.01, 1.495)}}


def board(name, x, y, bg, art, mask):
    s = LOGO_SHIFT[mask]
    art = [moved(l, *s["Mark"]) if l["name"] == "Mark" else
           moved(l, *s["Stamp"]) if (l["name"] == "Stamp" or l["name"].startswith("Halo")) else l for l in art]
    g = {"_t": "GROUP", "name": name, "layers": [dict(MASKS[mask]),
         {"_t": "RECT", "name": "Background", "frame": [0, 0, 108, 108], "fill": bg}] + art}
    return moved(g, x, y)


ROWS = [("colour", "round"), ("colour", "squircle"), ("themed", "round"), ("themed", "squircle")]
LABEL = {"font": "NotoSans-Bold", "fill": "5F5F5F", "behavior": 2, "valign": 1}
boards = []
for r, (kind, mask) in enumerate(ROWS):
    for c, (st, label) in enumerate(STAGES):
        art = colour_art(st) if kind == "colour" else themed_art(st)
        boards.append(board(f"{label.split()[-1] if st == 'alpha' else label} {kind} {mask}", c * PITCH, Y0 + r * PITCH,
                            CREAM if kind == "colour" else THEMED_BG, art, mask))
texts = [{"_t": "TEXT", "name": f"Column {lab}", "text": lab, "align": 2, "frame": [c * PITCH + 14, Y0 + 2, 80, 12], "fontSize": 9, **LABEL}
         for c, (_, lab) in enumerate(STAGES)]
texts += [{"_t": "TEXT", "name": f"Row {k} {m}", "text": f"{'Colour' if k == 'colour' else 'Themed'} · {m}", "align": 1,
           "frame": [-100, Y0 + r * PITCH + 48, 96, 12], "fontSize": 8, **LABEL} for r, (k, m) in enumerate(ROWS)]
boards.append({"_t": "GROUP", "name": "Labels (native)", "layers": texts})
if PROBE:
    boards = boards[4:5]
with Lunacy() as L:
    h = [d for d in L.tool("documents", {"operation": "list"})["data"]["items"] if d["name"] == "Meguri icons"][0]["documentHandle"]
    r = L.tool("layers", {"operation": "create", "documentHandle": h, "layersJson": json.dumps(boards, ensure_ascii=False)})
    print("create:", str(r)[:300])
