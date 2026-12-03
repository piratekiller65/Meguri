"""Capital letters A-Z and the Greek alpha from Noto Sans JP at Bold (SIL Open Font Licence; its Latin letters are the Noto Sans design), as SVG
paths in font units (y up) with their advance widths, into band_glyphs.json. make_icons.py draws the DEV / ALPHA / BETA
test-copy bands from it, so building the icons does not need the font.

The variable font builds some letters (A, B, P...) from overlapping pieces. The themed-icon band cuts the letters out of a
solid bar, and overlapping pieces would leave solid patches there, so each letter is merged into one clean outline here:
curves are flattened into short straight segments (invisible at icon size) and the pieces united with shapely.
Outer edges run one way and the holes inside letters the other, as the band cut-out expects.
Usage: python tools/icons/band_glyphs.py [path/to/NotoSansJP-VF.ttf]   (Windows has it in C:/Windows/Fonts)"""
import json, os, sys
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.boundsPen import BoundsPen
from shapely.geometry import Polygon
from shapely.geometry.polygon import orient
from shapely.ops import unary_union

STEPS = 12  # straight segments per curve


def contours(glyphset, name):
    pen = DecomposingRecordingPen(glyphset)
    glyphset[name].draw(pen)
    out, cur, start = [], [], None
    for op, args in pen.value:
        if op == "moveTo":
            cur = [args[0]]; start = args[0]
        elif op == "lineTo":
            cur.append(args[0])
        elif op == "qCurveTo":
            # TrueType: implied on-curve points between consecutive off-curve points
            p0, pts = cur[-1], list(args)
            offs, end = pts[:-1], pts[-1]
            if end is None:  # closed all-off-curve contour
                end = ((offs[-1][0] + offs[0][0]) / 2, (offs[-1][1] + offs[0][1]) / 2)
            segs = []
            for i, c in enumerate(offs):
                e = end if i == len(offs) - 1 else ((c[0] + offs[i + 1][0]) / 2, (c[1] + offs[i + 1][1]) / 2)
                segs.append((c, e))
            for c, e in segs:
                for s in range(1, STEPS + 1):
                    t = s / STEPS
                    cur.append(((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * c[0] + t * t * e[0],
                                (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * c[1] + t * t * e[1]))
                p0 = e
        elif op == "curveTo":
            p0 = cur[-1]; c1, c2, e = args
            for s in range(1, STEPS + 1):
                t = s / STEPS; u = 1 - t
                cur.append((u ** 3 * p0[0] + 3 * u * u * t * c1[0] + 3 * u * t * t * c2[0] + t ** 3 * e[0],
                            u ** 3 * p0[1] + 3 * u * u * t * c1[1] + 3 * u * t * t * c2[1] + t ** 3 * e[1]))
        elif op in ("closePath", "endPath"):
            if len(cur) >= 3:
                out.append(cur)
            cur = []
    return out


def merged(glyphset, name):
    polys = [Polygon(c) for c in contours(glyphset, name)]
    polys = [p if p.is_valid else p.buffer(0) for p in polys]
    # TrueType outer contours run clockwise (negative area in y-up), holes the other way
    outer = unary_union([p for p, c in zip(polys, contours(glyphset, name)) if Polygon(c).exterior.is_ccw is False])
    holes = unary_union([p for p, c in zip(polys, contours(glyphset, name)) if Polygon(c).exterior.is_ccw is True])
    shape = outer.difference(holes) if not holes.is_empty else outer
    geoms = list(shape.geoms) if hasattr(shape, "geoms") else [shape]
    d = []
    for g in geoms:
        g = orient(g, sign=-1.0)  # exterior clockwise, holes counter-clockwise (y-up), as TrueType
        for ring in [g.exterior, *g.interiors]:
            pts = list(ring.coords)[:-1]
            d.append("M" + " L".join(f"{x:.1f} {y:.1f}" for x, y in pts) + " Z")
    return " ".join(d)


f = TTFont(sys.argv[1] if len(sys.argv) > 1 else "C:/Windows/Fonts/NotoSansJP-VF.ttf")
if "fvar" in f:
    f = instantiateVariableFont(f, {"wght": 700})
gs, cmap, hmtx = f.getGlyphSet(), f.getBestCmap(), f["hmtx"]
out = {"capHeight": f["OS/2"].sCapHeight, "glyphs": {}}
# A-Z, plus the Greek alpha that alpha test copies show (owner, 2026-12-03)
for c in "ABCDEFGHIJKLMNOPQRSTUVWXYZ\u03b1":
    n = cmap[ord(c)]
    bp = BoundsPen(gs); gs[n].draw(bp)
    out["glyphs"][c] = {"adv": hmtx[n][0], "top": bp.bounds[3], "d": merged(gs, n)}
json.dump(out, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "band_glyphs.json"), "w"))
print("cap", out["capHeight"], "letters", len(out["glyphs"]), "chars", sum(len(g["d"]) for g in out["glyphs"].values()))
