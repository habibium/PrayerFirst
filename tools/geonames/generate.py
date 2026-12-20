#!/usr/bin/env python3
"""Builds app/src/main/assets/cities.tsv from a GeoNames dump.

Usage:
  python3 -I generate.py --dump DIR --out FILE

DIR must contain cities15000.txt, admin1CodesASCII.txt and (optionally)
alternateNamesV2.zip, all from https://download.geonames.org/export/dump/.

Output format (UTF-8, LF, tab separated), read by platform/CityDatabase.kt:
  PFC1 <zones> <regions> <cities>     header
  <zone id>                           one line per IANA zone
  <region name>                       one line per admin1 region
  name ascii english arabic cc region lat lng zone population
                                      one line per city, by population desc;
                                      ascii is empty when equal to name, english
                                      only set when it differs from both, region
                                      and zone are indices into the tables above
                                      (region empty when unknown).
"""

import argparse
import csv
import io
import os
import sys
import zipfile

csv.field_size_limit(sys.maxsize)


def read_tsv(stream):
    return csv.reader(stream, delimiter="\t", quoting=csv.QUOTE_NONE)


def load_admin1(path):
    names = {}
    with open(path, encoding="utf-8") as f:
        for row in read_tsv(f):
            if len(row) >= 3:
                names[row[0]] = row[2] or row[1]
    return names


def load_cities(path):
    cities = []
    with open(path, encoding="utf-8") as f:
        for row in read_tsv(f):
            if len(row) < 19:
                continue
            cities.append({
                "id": row[0],
                "name": clean(row[1]),
                "ascii": clean(row[2]) or clean(row[1]),
                "lat": float(row[4]),
                "lng": float(row[5]),
                "cc": row[8],
                "admin1": row[10],
                "population": int(row[14] or 0),
                "zone": row[17],
            })
    return cities


def clean(value):
    return value.replace("\t", " ").replace("\n", " ").strip()


def load_alternates(zip_path, wanted_ids, languages):
    """Best alternate name per (language, geonameid): preferred > short > plain; skips historic/colloquial."""
    best = {lang: {} for lang in languages}
    with zipfile.ZipFile(zip_path) as archive:
        with archive.open("alternateNamesV2.txt") as raw:
            for row in read_tsv(io.TextIOWrapper(raw, encoding="utf-8")):
                if len(row) < 4 or row[2] not in best or row[1] not in wanted_ids:
                    continue
                preferred, short, colloquial, historic = (row[i] if len(row) > i else "" for i in (4, 5, 6, 7))
                valid_to = row[9] if len(row) > 9 else ""
                if colloquial == "1" or historic == "1" or valid_to:
                    continue
                name = clean(row[3])
                if not name:
                    continue
                score = (2 if preferred == "1" else 0) + (1 if short == "1" else 0)
                names = best[row[2]]
                current = names.get(row[1])
                if current is None or score > current[0]:
                    names[row[1]] = (score, name)
    return {lang: {gid: name for gid, (_, name) in names.items()} for lang, names in best.items()}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--dump", required=True)
    parser.add_argument("--out", required=True)
    parser.add_argument("--no-alternates", action="store_true")
    args = parser.parse_args()

    admin1 = load_admin1(os.path.join(args.dump, "admin1CodesASCII.txt"))
    cities = load_cities(os.path.join(args.dump, "cities15000.txt"))
    cities.sort(key=lambda c: (-c["population"], c["ascii"]))

    arabic, english = {}, {}
    alt_zip = os.path.join(args.dump, "alternateNamesV2.zip")
    if not args.no_alternates and os.path.exists(alt_zip):
        alternates = load_alternates(alt_zip, {c["id"] for c in cities}, ("ar", "en"))
        arabic, english = alternates["ar"], alternates["en"]

    zones, zone_index = [], {}
    regions, region_index = [], {}
    lines = []
    for c in cities:
        if c["zone"] not in zone_index:
            zone_index[c["zone"]] = len(zones)
            zones.append(c["zone"])
        region_name = admin1.get(f'{c["cc"]}.{c["admin1"]}', "")
        region = ""
        if region_name:
            if region_name not in region_index:
                region_index[region_name] = len(regions)
                regions.append(region_name)
            region = str(region_index[region_name])
        ascii_name = "" if c["ascii"] == c["name"] else c["ascii"]
        english_name = english.get(c["id"], "")
        if english_name.casefold() in (c["name"].casefold(), c["ascii"].casefold()):
            english_name = ""
        lines.append("\t".join([
            c["name"],
            ascii_name,
            english_name,
            arabic.get(c["id"], ""),
            c["cc"],
            region,
            f'{c["lat"]:.4f}'.rstrip("0").rstrip("."),
            f'{c["lng"]:.4f}'.rstrip("0").rstrip("."),
            str(zone_index[c["zone"]]),
            str(c["population"]),
        ]))

    with open(args.out, "w", encoding="utf-8", newline="\n") as out:
        out.write(f"PFC1\t{len(zones)}\t{len(regions)}\t{len(lines)}\n")
        for z in zones:
            out.write(z + "\n")
        for r in regions:
            out.write(r + "\n")
        for line in lines:
            out.write(line + "\n")

    print(f"{len(lines)} cities, {len(zones)} zones, {len(regions)} regions, "
          f"{len(arabic)} arabic and {sum(1 for l in lines if l.split(chr(9))[2])} english names -> {args.out} ({os.path.getsize(args.out)} bytes)")


if __name__ == "__main__":
    main()
