"""駅 from Noto Sans JP (OFL) at Bold, as an SVG path in font units (y up), with its bounding box, into eki.json.
Needs fontTools and NotoSansJP-VF.ttf (Windows: C:/Windows/Fonts; or download it from Google Fonts)."""
import os, sys
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.boundsPen import BoundsPen
import json
f = TTFont(sys.argv[1] if len(sys.argv) > 1 else "C:/Windows/Fonts/NotoSansJP-VF.ttf")
f = instantiateVariableFont(f, {"wght": 700})
gs = f.getGlyphSet()
name = f.getBestCmap()[ord("駅")]
pen = SVGPathPen(gs); gs[name].draw(pen)
bp = BoundsPen(gs); gs[name].draw(bp)
out = {"d": pen.getCommands(), "bbox": bp.bounds, "upm": f["head"].unitsPerEm}
json.dump(out, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "eki.json"), "w"))
print(name, out["bbox"], len(out["d"]))
