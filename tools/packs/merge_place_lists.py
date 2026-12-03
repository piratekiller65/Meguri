#!/usr/bin/env python3
"""
Merge one prefecture's checked place lists into the catalogue, for its region packs (owner, 2026-12-03).

    python3 tools/packs/merge_place_lists.py <catalogue.csv> <place list folder> <prefecture code> <out.csv>
    e.g. ... app/src/main/assets/catalogue/trip-niigata.csv "Place lists/Niigata 2026-12-03" JP-15 catalogue-packs.csv

What it does, for every row of the catalogue (all prefectures):
- adds `availability`: `confirmed` when an official list says the thing is handed out there (Ekitag, manhole cards,
  dam cards, roadside station stamps, station stamps without the "not confirmed" note), else `unconfirmed`;
- drops sources: `source_url` is emptied, and the credit and status sentences come out of `notes` (the OpenStreetMap
  credit, the ministry credit, "not confirmed", "name not checked"). The credits live once in the data repository's
  licence file and on the app's About page. Every other note (where a card is handed out, closing days) stays.

And for the prefecture's place lists (stations, dams, roadside, goshuin; rows marked `drop` are left out):
- a place already in the catalogue keeps its key and Japanese name, and takes the list's English name;
- a place not in the catalogue is added as `unconfirmed`, with its position and no source.
Matching is by Japanese name, then by position (within 300 m, same type). Museums, castles, ferries and viewpoints wait
for place types the app doesn't have yet. The source columns of the lists (`source`, `checked`, `name_source`,
`official_name_seen_at`, links) never reach the output.
"""
import csv
import json
import math
import os
import re
import sys

LISTS = {"stations": "EKI_STAMP", "dams": "DAM_CARD", "roadside": "ROADSIDE_STATION"}
DROP_SENTENCES = [
    r"Map data © OpenStreetMap contributors\.",
    r"(Data: )?出典：国土交通省ウェブサイト\.?",
    r"Paper stamp not confirmed at this station\.",
    r"Name not checked yet\.",
    r"No English name yet\.",
]
NOT_CONFIRMED = "Paper stamp not confirmed at this station."


def clean_notes(text):
    for pat in DROP_SENTENCES:
        text = re.sub(pat, "", text)
    return re.sub(r"\s{2,}", " ", text).strip()


def availability(row):
    t = row["type"]
    if t == "GOSHUIN":
        return "unconfirmed"
    if t == "EKI_STAMP" and NOT_CONFIRMED in row["notes"]:
        return "unconfirmed"
    return "confirmed"


def metres(a, b):
    la1, lo1, la2, lo2 = map(math.radians, (a[0], a[1], b[0], b[1]))
    x = (lo2 - lo1) * math.cos((la1 + la2) / 2)
    return math.hypot(x, la2 - la1) * 6371000


def norm(name):
    return re.sub(r"[\s・　]", "", name)


def read(path):
    with open(path, encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


def main(argv):
    if len(argv) != 5:
        print(__doc__)
        return 2
    cat_path, lists_dir, code, out = argv[1:]
    here = os.path.dirname(os.path.abspath(__file__))
    prefs = json.load(open(os.path.join(here, "..", "..", "app", "src", "main", "assets", "map", "prefectures.json"), encoding="utf-8"))
    pref = next(p["ja"] for p in prefs if p["code"] == code)

    with open(cat_path, encoding="utf-8", newline="") as f:
        reader = csv.DictReader(f)
        header = list(reader.fieldnames) + ["availability"]
        rows = list(reader)
    for r in rows:
        r["availability"] = availability(r)

    report = []
    for slug, kind in LISTS.items():
        here_rows = [r for r in rows if r["type"] == kind and r["prefecture"] == pref]
        by_name = {}
        for r in here_rows:
            by_name.setdefault(norm(r["name_ja"]), []).append(r)
        added = matched_name = matched_pos = dropped = 0
        for p in read(os.path.join(lists_dir, f"{code}-{slug}.csv")):
            if p.get("checked") == "drop":
                dropped += 1
                continue
            same = by_name.get(norm(p["name_ja"]))
            if not same and p["lat"] and p["lng"]:
                pos = (float(p["lat"]), float(p["lng"]))
                near = [(metres(pos, (float(r["lat"]), float(r["lng"]))), r) for r in here_rows if r["lat"] and r["lng"]]
                near = [x for x in near if x[0] <= 300]
                same = [min(near, key=lambda x: x[0])[1]] if near else None
                if same:
                    matched_pos += 1
            elif same:
                matched_name += 1
            if same:
                # One item can be several rows (a station on two lines): all of them take the English name
                if p["name_en"]:
                    for r in same:
                        r["name_romaji"] = p["name_en"]
                continue
            if not (p["lat"] and p["lng"]):
                continue
            new = {h: "" for h in header}
            new.update(type=kind, name_ja=p["name_ja"], name_romaji=p["name_en"], prefecture=pref, place_name=p["name_ja"],
                       lat=p["lat"], lng=p["lng"], availability="unconfirmed")
            rows.append(new)
            by_name.setdefault(norm(p["name_ja"]), []).append(new)
            added += 1
        report.append(f"{slug}: {matched_name} by name, {matched_pos} by position, {added} added, {dropped} dropped")

    # Goshuin: the catalogue-format list, with English names from the checked review list (same rows, same order)
    gos = read(os.path.join(lists_dir, f"{code}-goshuin.csv"))
    rev = read(os.path.join(lists_dir, f"{code}-review.csv"))
    assert len(gos) == len(rev) and all(g["name_ja"] == v["name_ja"] for g, v in zip(gos, rev)), "goshuin and review lists differ"
    kept = 0
    for g, v in zip(gos, rev):
        if v.get("checked") == "drop":
            continue
        g = {h: g.get(h, "") for h in header}
        g["name_romaji"] = v["name_en"]
        g["availability"] = "unconfirmed"
        rows.append(g)
        kept += 1
    report.append(f"goshuin: {kept} kept, {len(gos) - kept} dropped")

    for r in rows:
        r["source_url"] = ""
        r["notes"] = clean_notes(r["notes"])
    with open(out, "w", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, fieldnames=header, lineterminator="\n")
        w.writeheader()
        w.writerows(rows)
    print("\n".join(report))
    print(f"{len(rows)} rows written to {out}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
