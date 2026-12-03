"""Capital letters A-Z from Noto Sans JP at Bold (SIL Open Font Licence; its Latin letters are the Noto Sans design), as SVG
paths in font units (y up) with their advance widths, into band_glyphs.json. make_icons.py draws the DEV / ALPHA / BETA
test-copy bands from it, so building the icons does not need the font.
Usage: python tools/icons/band_glyphs.py [path/to/NotoSansJP-VF.ttf]   (Windows has it in C:/Windows/Fonts)"""
import json, os, sys
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from fontTools.pens.svgPathPen import SVGPathPen
f = TTFont(sys.argv[1] if len(sys.argv) > 1 else "C:/Windows/Fonts/NotoSansJP-VF.ttf")
f = instantiateVariableFont(f, {"wght": 700})
gs, cmap, hmtx = f.getGlyphSet(), f.getBestCmap(), f["hmtx"]
out = {"capHeight": f["OS/2"].sCapHeight, "glyphs": {}}
for c in "ABCDEFGHIJKLMNOPQRSTUVWXYZ":
    n = cmap[ord(c)]
    pen = SVGPathPen(gs); gs[n].draw(pen)
    out["glyphs"][c] = {"adv": hmtx[n][0], "d": pen.getCommands()}
json.dump(out, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "band_glyphs.json"), "w"))
print("cap", out["capHeight"], "letters", len(out["glyphs"]))
