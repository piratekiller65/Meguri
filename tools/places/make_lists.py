"""Every place of each Meguri category in one prefecture, for checking by hand (owner, 2026-12-02): one CSV per category
with both names, where each name came from, how sure it is, the position and a Google Maps link.

    python tools/places/make_lists.py JP-15 Q132705 <out dir> [category ...]

Categories: stations (station stamps, Ekitag), dams (dam cards), roadside (roadside stations), museums (museum stamps),
castles, viewpoints, ferry (ferry terminals). Shrines and temples (goshuin) come from make_places.py.
Manhole card handout points and Ekitag stations are not in OpenStreetMap as such; they stay with the catalogue.

Sources: OpenStreetMap (ODbL) and Wikidata (CC0), matched by name within 1 km. Google Maps is never read here.
"""
import csv, re, sys, time, urllib.parse
from collections import Counter
from make_places import fetch, km, marks_from_kana, NOT_A_PLACE

CATS = {
    #  osm filter (Overpass), Wikidata class, English word, Japanese word kept on the name, kana word on the reading
    "stations":   ('nwr[railway~"^(station|halt)$"][name]', "Q55488", "Station", "駅", "えき"),
    "dams":       ('nwr[waterway=dam][name]', "Q12323", "Dam", "ダム", "だむ"),
    "roadside":   ('nwr[name~"^道の駅"]', "Q1187691", "", "", ""),
    "museums":    ('nwr[tourism=museum][name]', "Q33506", "", "", ""),
    "castles":    ('nwr[historic=castle][name]', "Q92026", "Castle", "", "じょう"),
    "viewpoints": ('nwr[tourism=viewpoint][name]', "", "", "", ""),
    "ferry":      ('nwr[amenity=ferry_terminal][name]', "Q1478783", "", "", ""),
}
HAS_JA = lambda s: any(ord(c) >= 0x3000 for c in s)


def wikidata(cls, qid):
    import os
    if not cls or os.environ.get("SKIP_WDQS"):  # SKIP_WDQS=1 when the query service is down: linked labels still come
        return []
    q = f"""SELECT ?i ?ja ?en ?kana ?c WHERE {{
      ?i wdt:P31 ?t . ?t wdt:P279? wd:{cls} .
      ?i wdt:P131+ wd:{qid} ; wdt:P625 ?c .
      FILTER NOT EXISTS {{ ?i wdt:P576 [] }}
      ?i rdfs:label ?ja FILTER(lang(?ja) = "ja")
      OPTIONAL {{ ?i rdfs:label ?en FILTER(lang(?en) = "en") }}
      OPTIONAL {{ ?i wdt:P1814 ?kana }}
    }}"""
    try:
        d = fetch("https://query.wikidata.org/sparql?format=json&query=" + urllib.parse.quote(q), accept="application/sparql-results+json")
    except SystemExit as e:
        print("  Wikidata unavailable for this category, OpenStreetMap only:", str(e)[:60])
        return []
    out = {}
    for b in d["results"]["bindings"]:
        m = re.match(r"Point\(([-\d.]+) ([-\d.]+)\)", b["c"]["value"])
        if m:
            out.setdefault(b["i"]["value"].rsplit("/", 1)[1], dict(ja=b["ja"]["value"], en=b.get("en", {}).get("value", ""),
                           kana=b.get("kana", {}).get("value", ""), lat=float(m[2]), lng=float(m[1])))
    return [dict(wd=k, **v) for k, v in out.items()]


def osm(flt, pref):
    q = f'[out:json][timeout:240];area["ISO3166-2"="{pref}"]->.a;{flt}(area.a);out center tags;'
    d = fetch("https://overpass-api.de/api/interpreter", urllib.parse.urlencode({"data": q}).encode())
    out = []
    for e in d["elements"]:
        t = e.get("tags", {})
        ja = t.get("name:ja") or (t["name"] if HAS_JA(t.get("name", "")) else "")
        lat = e.get("lat") or e.get("center", {}).get("lat")
        if ja and lat is not None:
            out.append(dict(osm=f"{e['type']}/{e['id']}", ja=ja, en=t.get("name:en", ""), wd=t.get("wikidata", ""),
                            kana=t.get("name:ja-Hira") or t.get("name:ja_kana") or t.get("name:ja-Kana") or "",
                            lat=lat, lng=e.get("lon") or e["center"]["lon"], operator=t.get("operator", "")))
    return out


def core(ja, jword):
    """For matching OSM to Wikidata: 長岡 and 長岡駅 are the same station; brackets and spaces ignored."""
    s = re.sub(r"[（(].*?[）)]|\s", "", ja)
    return s[: -len(jword)] if jword and s.endswith(jword) else s


def style(en, eword, kana, kword):
    if not en:
        return ""
    s = re.sub(r"\s*\([^)]*\)\s*$", "", en.strip())
    if eword:
        s = re.sub(rf"(?i)\s+{eword}$", "", s)
    if kana and kword:
        kana = re.sub(kword + "$", "", kana)
    s = marks_from_kana(s, kana) or s
    return f"{s} {eword}" if eword else s


def build(cat, pref, qid, out):
    flt, cls, eword, jword, kword = CATS[cat]
    wd = wikidata(cls, qid)
    om = osm(flt, pref)
    places = [dict(ja=w["ja"], en_wd=w["en"], en_osm="", kana=w["kana"], wd=w["wd"], osm="", lat=w["lat"], lng=w["lng"], operator="") for w in wd]
    by_wd = {p["wd"]: p for p in places}
    for o in om:
        p = by_wd.get(o["wd"]) if o["wd"] else None
        if p is None:
            near = [p for p in places if not p["osm"] and core(p["ja"], jword) == core(o["ja"], jword) and km(p["lat"], p["lng"], o["lat"], o["lng"]) < 1]
            p = near[0] if near else None
        if p is not None and not p["osm"]:
            p.update(osm=o["osm"], en_osm=o["en"], kana=p["kana"] or o["kana"], operator=o["operator"])
            if jword and not p["ja"].endswith(jword) and o["ja"].endswith(jword):
                p["ja"] = o["ja"]
        else:
            places.append(dict(ja=o["ja"], en_wd="", en_osm=o["en"], kana=o["kana"], wd=o["wd"], osm=o["osm"], lat=o["lat"], lng=o["lng"], operator=o["operator"]))
    places = [p for p in places if not NOT_A_PLACE.search(p["ja"])]
    # Wikidata items that OpenStreetMap links to: English label and kana reading through the plain API, which keeps
    # working when the query service is overloaded (it was, all night on 2026-12-02)
    need = sorted({p["wd"] for p in places if re.fullmatch(r"Q\d+", p["wd"] or "") and not p["en_wd"]})
    got = {}
    for i in range(0, len(need), 50):
        d = fetch("https://www.wikidata.org/w/api.php?action=wbgetentities&format=json&props=labels%7Cclaims&languages=en&ids=" + "%7C".join(need[i:i + 50]))
        for k, v in d.get("entities", {}).items():
            kana = ""
            for c in v.get("claims", {}).get("P1814", []):
                kana = c.get("mainsnak", {}).get("datavalue", {}).get("value", "") or kana
            got[k] = (v.get("labels", {}).get("en", {}).get("value", ""), kana)
        time.sleep(1)
    for p in places:
        if p["wd"] in got:
            p["en_wd"] = p["en_wd"] or got[p["wd"]][0]
            p["kana"] = p["kana"] or got[p["wd"]][1]
    if need:
        print(f"  Wikidata labels for {len(need)} linked items, {sum(bool(v[0]) for v in got.values())} with English")
    if cat == "stations":
        # The catalogue names stations with 駅; OpenStreetMap names them without it
        for p in places:
            if not core(p["ja"], "駅").endswith("駅") and not p["ja"].endswith("駅"):
                p["ja"] = re.sub(r"^(.*?)(\s*[（(].*)?$", lambda m: m[1] + "駅" + (m[2] or ""), p["ja"])
    rows = []
    for p in sorted(places, key=lambda p: (p["ja"], p["lat"])):
        names = [(s, style(e, eword, p["kana"], kword)) for s, e in (("wikidata", p["en_wd"]), ("osm", p["en_osm"])) if e]
        if not names:
            en, src, sure = "", "", "no English"
        else:
            src, en = names[0]
            flat = lambda n: re.sub(r"[^a-z]", "", n.lower().replace("ō", "o").replace("ū", "u"))
            if len(names) == 2 and flat(names[0][1]) == flat(names[1][1]):
                sure = "agreed by two sources"
            elif len(names) == 2:
                sure, src = "sources disagree", f"wikidata (OSM says {names[1][1]})"
            elif p["kana"]:
                k = re.sub((kword or "^$") + "$", "", p["kana"])
                sure = "matches its reading" if marks_from_kana(en[: -len(eword) - 1] if eword else en, k) is not None else "differs from its reading"
            else:
                sure = "one source"
        q = urllib.parse.quote(p["ja"])
        rows.append(dict(category=cat, name_ja=p["ja"], name_en=en, kana=p["kana"], source=src, sure=sure,
                         en_wikidata=p["en_wd"], en_osm=p["en_osm"], operator=p["operator"], checked="", official_name_seen_at="",
                         new_to_osm="yes" if en and not p["en_osm"] else "", lat=f"{p['lat']:.6f}", lng=f"{p['lng']:.6f}",
                         google_maps=f"https://www.google.com/maps/search/{q}/@{p['lat']:.6f},{p['lng']:.6f},15z",
                         wikidata=p["wd"], osm=p["osm"]))
    if rows:
        with open(f"{out}/{pref}-{cat}.csv", "w", encoding="utf-8", newline="") as f:
            w = csv.DictWriter(f, fieldnames=list(rows[0].keys())); w.writeheader(); w.writerows(rows)
    print(f"{cat}: {len(rows)} (Wikidata {len(wd)}, OSM {len(om)}) |", dict(Counter(r["sure"] for r in rows)))


if __name__ == "__main__":
    pref, qid, out = sys.argv[1:4]
    for cat in sys.argv[4:] or list(CATS):
        build(cat, pref, qid, out)
        time.sleep(5)
