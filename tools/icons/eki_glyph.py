"""駅 from Kosugi Maru (Apache License 2.0; owner's pick, 2026-12-03) as an SVG path in font units (y up), with its
bounding box, into eki.json. Needs fontTools and KosugiMaru-Regular.ttf (Google Fonts, apache/kosugimaru).
Usage: python tools/icons/eki_glyph.py path/to/KosugiMaru-Regular.ttf"""
import json, os, sys
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.boundsPen import BoundsPen
f = TTFont(sys.argv[1])
gs = f.getGlyphSet()
name = f.getBestCmap()[ord("駅")]
pen = SVGPathPen(gs); gs[name].draw(pen)
bp = BoundsPen(gs); gs[name].draw(bp)
out = {"d": pen.getCommands(), "bbox": bp.bounds, "upm": f["head"].unitsPerEm}
json.dump(out, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "eki.json"), "w"))
print(name, out["bbox"], len(out["d"]))
