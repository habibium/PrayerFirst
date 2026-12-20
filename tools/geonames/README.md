# City database

`app/src/main/assets/cities.tsv` is generated from [GeoNames](https://www.geonames.org/) data,
licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The app must credit
GeoNames wherever it lists data sources.

Regenerate:

```sh
mkdir -p /tmp/geonames && cd /tmp/geonames
curl -LO https://download.geonames.org/export/dump/cities15000.zip && unzip cities15000.zip
curl -LO https://download.geonames.org/export/dump/admin1CodesASCII.txt
curl -LO https://download.geonames.org/export/dump/alternateNamesV2.zip   # ~200 MB, for Arabic/English names
cd -
python3 -I tools/geonames/generate.py --dump /tmp/geonames --out app/src/main/assets/cities.tsv
```

Pass `--no-alternates` to skip `alternateNamesV2.zip` (drops Arabic and English alias names).
