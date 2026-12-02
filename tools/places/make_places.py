"""Built-in shrine and temple list for one prefecture (owner, 2026-12-02): both names and a position for every
shrine and temple, so a goshuin gets its names when it is added instead of being looked up afterwards.

Sources (both allow keeping the data): Wikidata (CC0) first, OpenStreetMap (ODbL, credited) adding what Wikidata
lacks. Google Maps is never read by this script (its terms forbid it); it is only the by-hand check.

    python tools/places/make_places.py JP-15 Q132705 新潟県 <out dir>

Writes:
  <pref>-goshuin.csv   catalogue rows (type GOSHUIN, the catalogue header), for tools/packs/make_packs.py
  <pref>-review.csv    one row per place for checking: both names, where each came from, how sure, map links
Every English name is in one style: long marks, "-ji" / "-in" for temples, and " Shrine" / " Temple" always added.
"""
import csv, json, math, re, sys, time, unicodedata, urllib.parse, urllib.request

UA = {"User-Agent": "MeguriData/0.1 (https://github.com/thisisartman/Meguri)"}


def fetch(url, data=None, accept="application/json"):
    for attempt in range(6):
        try:
            req = urllib.request.Request(url, data=data, headers={**UA, "Accept": accept})
            return json.load(urllib.request.urlopen(req, timeout=300))
        except urllib.error.HTTPError as e:
            wait = int(e.headers.get("Retry-After", "0") or 0) or (65 if e.code == 429 else 10 * (attempt + 1))
            print(f"  {e.code}, waiting {wait} s"); time.sleep(wait)
        except Exception as e:
            print("  retry:", e); time.sleep(10 * (attempt + 1))
    raise SystemExit("gave up on " + url[:90])


def km(a, b, c, d):
    p = math.pi / 180
    x = math.sin((c - a) * p / 2) ** 2 + math.cos(a * p) * math.cos(c * p) * math.sin((d - b) * p / 2) ** 2
    return 12742 * math.asin(math.sqrt(x))


# ---- English style -------------------------------------------------------------------------------------------
LONG = [("ou", "ō"), ("oo", "ō"), ("uu", "ū"), ("Ou", "Ō"), ("Oo", "Ō"), ("Uu", "Ū")]
SUFFIX = {"寺": "ji", "院": "in", "庵": "an", "堂": "dō"}


def style(en, ja, kind, kana=""):
    """One English style. Returns (name, changed)."""
    if not en:
        return "", False
    s = re.sub(r"\s*\([^)]*\)\s*$", "", en.strip())                     # "Suwa Shrine (Agano)" -> "Suwa Shrine"
    s = re.sub(r"\s+(Shrine|Temple|Jinja|jinja|Jinjya)$", "", s)          # bare name first
    s = re.sub(r"(?i)[- ]?jinja$", "", s)
    if kind == "temple":
        s = re.sub(r"(?i)\s+temple$", "", s)
        ja_core = re.sub(r"[（(].*$", "", ja)
        suf = SUFFIX.get(ja_core[-1:]) if ja_core else None
        if ja_core.endswith("寺") and re.search(r"(?i)dera$", s):
            s = re.sub(r"(?i)[- ]?dera$", "-dera", s)
        elif suf:
            plain = unicodedata.normalize("NFKD", suf).encode("ascii", "ignore").decode()
            s = re.sub(rf"(?i)[- ]?({suf}|{plain})$", f"-{suf}", s)
    # Long marks: from the kana reading when there is one (りゅう・うん is Ryūun, not Ryūn), else from doubled vowels
    s = s.strip(" -")
    words = []
    for w in s.split(" "):
        if not re.search(r"[A-Za-z]", w) or w.isupper():
            words.append(w); continue
        for a, b in LONG:
            w = w.replace(a, b)
        words.append(w)
    doubled = " ".join(words)
    s = marks_from_kana(s, kana) or marks_from_kana(doubled, kana) or doubled
    s = s + (" Shrine" if kind == "shrine" else " Temple")
    base = en.strip()
    return s, s != base


_K = dict(zip("あいうえおかきくけこさしすせそたちつてとなにぬねのはひふへほまみむめもやゆよらりるれろわをがぎぐげござじずぜぞだぢづでどばびぶべぼぱぴぷぺぽ",
              "a i u e o ka ki ku ke ko sa shi su se so ta chi tsu te to na ni nu ne no ha hi fu he ho ma mi mu me mo ya yu yo ra ri ru re ro wa o ga gi gu ge go za ji zu ze zo da ji zu de do ba bi bu be bo pa pi pu pe po".split()))
_Y = {"ゃ": "a", "ゅ": "u", "ょ": "o"}


def hepburn(kana):
    """Kana reading to Hepburn with long marks (ふちゅうはちまんぐう -> fuchūhachimangū), no spaces."""
    h = "".join(chr(ord(c) - 0x60) if "ァ" <= c <= "ヶ" else c for c in kana)
    out, i, double = "", 0, False
    while i < len(h):
        c = h[i]
        if c == "っ": double = True; i += 1; continue
        if c == "ん": out += "n"; i += 1; continue
        if c == "ー" and out: out = out[:-1] + {"a": "ā", "i": "ī", "u": "ū", "e": "ē", "o": "ō"}.get(out[-1], out[-1]); i += 1; continue
        r = _K.get(c)
        if r is None: i += 1; continue
        if i + 1 < len(h) and h[i + 1] in _Y and r.endswith("i"):
            r = (r[:-1] if r in ("shi", "chi", "ji") else r[:-1] + "y") + _Y[h[i + 1]]; i += 1
        if double: r = ("t" if r.startswith("ch") else r[0]) + r; double = False
        out += r; i += 1
    out = out.replace("ou", "ō").replace("oo", "ō").replace("uu", "ū")
    return out


def marks_from_kana(name, kana):
    """Put the reading's long marks on an English name that spells the same sounds without them."""
    if not kana: return None
    kana = re.sub(r"(じんじゃ|ジンジャ|じんしゃ)$", "", kana.strip())  # the English says Shrine instead
    rom = hepburn(kana)
    flat = unicodedata.normalize("NFKD", rom).encode("ascii", "ignore").decode()
    letters = [(i, ch) for i, ch in enumerate(name) if ch.isalpha()]
    plain = "".join(unicodedata.normalize("NFKD", ch).encode("ascii", "ignore").decode().lower() for _, ch in letters)
    if flat not in plain:
        return None
    start = plain.find(flat)
    chars = list(name)
    for j, r in enumerate(rom):
        pos = letters[start + j][0]
        base = unicodedata.normalize("NFKD", chars[pos])[0]
        chars[pos] = unicodedata.normalize("NFC", base + "̄") if r in "āīūēō" else base
    return "".join(chars)


def key(en):
    """For comparing two English names: no marks, hyphens, spaces or Shrine/Temple words."""
    s = unicodedata.normalize("NFKD", en).encode("ascii", "ignore").decode().lower()
    s = re.sub(r"\b(shrine|temple|jinja)\b", "", s)
    s = re.sub(r"ou|oo", "o", s).replace("uu", "u")
    return re.sub(r"[^a-z]", "", s)


# ---- sources -------------------------------------------------------------------------------------------------
def wikidata(qid):
    q = f"""SELECT ?i ?ja ?en ?kana ?c ?kind WHERE {{
      VALUES (?cls ?kind) {{ (wd:Q845945 "shrine") (wd:Q5393308 "temple") }}
      ?i wdt:P31/wdt:P279* ?cls ; wdt:P131+ wd:{qid} ; wdt:P625 ?c .
      FILTER NOT EXISTS {{ ?i wdt:P576 [] }}
      ?i rdfs:label ?ja FILTER(lang(?ja) = "ja")
      OPTIONAL {{ ?i rdfs:label ?en FILTER(lang(?en) = "en") }}
      OPTIONAL {{ ?i wdt:P1814 ?kana }}
    }}"""
    d = fetch("https://query.wikidata.org/sparql?format=json&query=" + urllib.parse.quote(q), accept="application/sparql-results+json")
    out = {}
    for b in d["results"]["bindings"]:
        qid_ = b["i"]["value"].rsplit("/", 1)[1]
        m = re.match(r"Point\(([-\d.]+) ([-\d.]+)\)", b["c"]["value"])
        if not m:
            continue
        out.setdefault(qid_, dict(wd=qid_, kind=b["kind"]["value"], ja=b["ja"]["value"], en=b.get("en", {}).get("value", ""),
                                  kana=b.get("kana", {}).get("value", ""), lat=float(m[2]), lng=float(m[1])))
    return list(out.values())


def osm(pref):
    q = f"""[out:json][timeout:240];area["ISO3166-2"="{pref}"]->.a;
    nwr[amenity=place_of_worship][religion~"^(shinto|buddhist)$"](area.a);out center tags;"""
    d = fetch("https://overpass-api.de/api/interpreter", urllib.parse.urlencode({"data": q}).encode())
    out = []
    for e in d["elements"]:
        t = e.get("tags", {})
        ja = t.get("name:ja") or (t["name"] if any(ord(c) >= 0x3000 for c in t.get("name", "")) else "")
        lat = e.get("lat") or e.get("center", {}).get("lat")
        if not ja or lat is None:
            continue
        out.append(dict(osm=f"{e['type']}/{e['id']}", kind="shrine" if t["religion"] == "shinto" else "temple", ja=ja,
                        en=t.get("name:en", ""), kana=t.get("name:ja-Hira") or t.get("name:ja_kana") or t.get("name:ja-Kana") or "",
                        wd=t.get("wikidata", ""), lat=lat, lng=e.get("lon") or e["center"]["lon"],
                        city=t.get("addr:city", "")))
    return out


# Not somewhere to visit for a goshuin: gates, offices, ruins, cemeteries, placeholder names (found in the Niigata run:
# 一の鳥居, 新潟県神社庁, 某神社)
NOT_A_PLACE = re.compile(r"鳥居|社務所|神社庁|宗務所|教区|^某|跡$|跡地|旧跡|霊園|墓地|墓所|納骨|斎場|会館$|幼稚園|保育園")


def keep(p):
    return not NOT_A_PLACE.search(re.sub(r"[（(].*$", "", p["ja"]))


# ---- merge ---------------------------------------------------------------------------------------------------
def merge(wd, om):
    places = [dict(kind=w["kind"], ja=w["ja"], lat=w["lat"], lng=w["lng"], kana=w["kana"], wd=w["wd"], osm="",
                   en_wd=w["en"], en_osm="") for w in wd]
    by_wd = {p["wd"]: p for p in places}
    matched = 0
    for o in om:
        p = by_wd.get(o["wd"]) if o["wd"] else None
        if p is None:
            near = [p for p in places if p["ja"] == o["ja"] and p["kind"] == o["kind"] and km(p["lat"], p["lng"], o["lat"], o["lng"]) < 1.0]
            p = min(near, key=lambda p: km(p["lat"], p["lng"], o["lat"], o["lng"])) if near else None
        if p is not None and not p["osm"]:
            p["osm"], p["en_osm"] = o["osm"], o["en"]
            p["kana"] = p["kana"] or o["kana"]
            matched += 1
        else:
            places.append(dict(kind=o["kind"], ja=o["ja"], lat=o["lat"], lng=o["lng"], kana=o["kana"], wd="", osm=o["osm"],
                               en_wd="", en_osm=o["en"]))
    return places, matched


def decide(p):
    """English name, its source and how sure we are, before anyone has checked it."""
    names = [(src, style(en, p["ja"], p["kind"], p["kana"])) for src, en in (("wikidata", p["en_wd"]), ("osm", p["en_osm"])) if en]
    if not names:
        made = from_reading(p["kana"], p["ja"], p["kind"])
        return (made, "kana reading", "from its reading") if made else ("", "", "no English")
    keys = {key(n) for _, (n, _) in names}
    src, (name, changed) = names[0]
    if len(names) == 2 and len(keys) == 1:
        sure = "agreed by two sources"
    elif len(names) == 2:
        sure = "sources disagree"
        src = "wikidata (OSM says " + names[1][1][0] + ")"
    elif p["kana"]:
        # The reading is a second, independent check on a one-source name
        sure = "matches its reading" if marks_from_kana(name.rsplit(" ", 1)[0], p["kana"]) is not None else "differs from its reading"
    else:
        sure = "one source"
    return name, src, sure


def from_reading(kana, ja, kind):
    """An English name made from the kana reading alone: こうりんじ -> Kōrin-ji Temple, すわじんじゃ -> Suwa Shrine."""
    if not kana:
        return ""
    k = re.sub(r"(じんじゃ|ジンジャ|じんしゃ)$", "", kana.strip())
    suffix = ""
    if kind == "temple":
        for kn, rom in (("でら", "dera"), ("いん", "in"), ("あん", "an"), ("どう", "dō"), ("じ", "ji")):
            if k.endswith(kn) and len(k) > len(kn):
                k, suffix = k[: -len(kn)], "-" + rom
                break
    words = [hepburn(w).capitalize() for w in re.split(r"[\s・　]+", k) if w]
    if not words or not all(words):
        return ""
    return " ".join(words) + suffix + (" Shrine" if kind == "shrine" else " Temple")


def main(pref, qid, pref_ja, out):
    print("Wikidata", qid); wd = wikidata(qid); print(" ", len(wd))
    print("OpenStreetMap", pref); om = osm(pref); print(" ", len(om))
    places, matched = merge(wd, om)
    dropped = [p["ja"] for p in places if not keep(p)]
    places = [p for p in places if keep(p)]
    print("merged:", len(places), "places,", matched, "OSM entries matched to Wikidata,", len(dropped), "dropped (gates, offices, ruins...):", dropped[:12])
    rows, review = [], []
    for p in sorted(places, key=lambda p: (p["kind"], p["ja"], p["lat"])):
        en, src, sure = decide(p)
        ckey = ("wd:" + p["wd"]) if p["wd"] else ("osm:" + p["osm"])
        rows.append(dict(type="GOSHUIN", catalog_key=ckey, code="", name_ja=p["ja"], name_romaji=en, series="", release_date="",
                         prefecture=pref_ja, municipality="", place_name=p["ja"], address="", place_phone="",
                         lat=f"{p['lat']:.6f}", lng=f"{p['lng']:.6f}", hours_text="", closed_days="",
                         notes="Name not checked yet." if en else "No English name yet.",
                         source_url=("https://www.wikidata.org/wiki/" + p["wd"]) if p["wd"] else ("https://www.openstreetmap.org/" + p["osm"]),
                         line_id="", line_name_ja="", line_name_romaji="", line_seq=""))
        q = urllib.parse.quote(p["ja"])
        review.append(dict(kind=p["kind"], name_ja=p["ja"], name_en=en, kana=p["kana"], source=src, sure=sure,
                           en_wikidata=p["en_wd"], en_osm=p["en_osm"], checked="", official_name_seen_at="",
                           new_to_osm="yes" if en and not p["en_osm"] else "", lat=f"{p['lat']:.6f}", lng=f"{p['lng']:.6f}",
                           google_maps=f"https://www.google.com/maps/search/?api=1&query={q}%20{p['lat']:.5f}%2C{p['lng']:.5f}",
                           wikidata=p["wd"], osm=p["osm"]))
    for name, data in ((f"{pref}-goshuin.csv", rows), (f"{pref}-review.csv", review)):
        with open(f"{out}/{name}", "w", encoding="utf-8", newline="") as f:
            w = csv.DictWriter(f, fieldnames=list(data[0].keys())); w.writeheader(); w.writerows(data)
    from collections import Counter
    for k in ("shrine", "temple"):
        r = [x for x in review if x["kind"] == k]
        print(f"{k}: {len(r)} |", dict(Counter(x["sure"] for x in r)))


if __name__ == "__main__":
    main(*sys.argv[1:5])
