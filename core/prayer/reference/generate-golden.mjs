// Generates golden prayer times from the reference praytime.js for PrayTimesGoldenTest.
// Usage (from this directory): TZ=Pacific/Kiritimati node generate-golden.mjs
// TZ is deliberately exotic: results must not depend on the host timezone.

import { createRequire } from 'node:module';
import { writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const { PrayTime } = require('./praytime.js');

// Mirrors the port's one deviation (PrayTimes.adjustHighLats): minute-based twilight never sets
// `adjusted`, which praytime.js does via their NaN angle time, skewing sunset-to-Fajr midnight.
class PortedPrayTime extends PrayTime {
  adjustTime(time, base, angle, night, direction) {
    return this.isMin(angle) ? time : super.adjustTime(time, base, angle, night, direction);
  }
}

const output = fileURLToPath(
  new URL('../src/test/resources/golden/praytimes.json', import.meta.url),
);

const cities = [
  ['Makkah', 21.4225, 39.8262, 'Asia/Riyadh'],
  ['Cairo', 30.0444, 31.2357, 'Africa/Cairo'],
  ['Karachi', 24.8607, 67.0011, 'Asia/Karachi'],
  ['Dhaka', 23.8103, 90.4125, 'Asia/Dhaka'],
  ['Jakarta', -6.2088, 106.8456, 'Asia/Jakarta'],
  ['Kuala Lumpur', 3.139, 101.6869, 'Asia/Kuala_Lumpur'],
  ['Istanbul', 41.0082, 28.9784, 'Europe/Istanbul'],
  ['Tehran', 35.6892, 51.389, 'Asia/Tehran'],
  ['London', 51.5074, -0.1278, 'Europe/London'],
  ['Paris', 48.8566, 2.3522, 'Europe/Paris'],
  ['Moscow', 55.7558, 37.6173, 'Europe/Moscow'],
  ['Toronto', 43.6532, -79.3832, 'America/Toronto'],
  ['New York', 40.7128, -74.006, 'America/New_York'],
  ['Los Angeles', 34.0522, -118.2437, 'America/Los_Angeles'],
  ['Sydney', -33.8688, 151.2093, 'Australia/Sydney'],
  ['Cape Town', -33.9249, 18.4241, 'Africa/Johannesburg'],
  ['Reykjavik', 64.1466, -21.9426, 'Atlantic/Reykjavik'],
  ['Oslo', 59.9139, 10.7522, 'Europe/Oslo'],
  ['Tromso', 69.6492, 18.9553, 'Europe/Oslo'],
  ['Anchorage', 61.2181, -149.9003, 'America/Anchorage'],
  ['Auckland', -36.8485, 174.7633, 'Pacific/Auckland'],
  ['Longyearbyen', 78.2232, 15.6267, 'Arctic/Longyearbyen'],
].map(([name, lat, lng, zone]) => ({ name, lat, lng, zone }));

const dates = [
  ...Array.from({ length: 12 }, (_, i) => `2026-${String(i + 1).padStart(2, '0')}-01`),
  // DST transitions: US start/end, EU start/end, AU/NZ end, NZ start, AU start
  '2026-03-08', '2026-11-01', '2026-03-29', '2026-10-25', '2026-04-05', '2026-09-27', '2026-10-04',
  // equinoxes and solstices
  '2026-03-20', '2026-06-21', '2026-09-23', '2026-12-21',
  '2000-01-01', '2024-02-29', '2030-07-15',
];

const methods = ['MWL', 'ISNA', 'Egypt', 'Makkah', 'Karachi', 'France', 'Russia', 'Singapore'];
const prayers = ['fajr', 'sunrise', 'dhuhr', 'asr', 'sunset', 'maghrib', 'isha', 'midnight'];

const configs = [];
const config = (c) => {
  configs.push({
    asr: 'Standard', midnight: 'Standard', highLats: 'NightMiddle', dhuhr: 0, tune: {}, rounding: 'nearest', ...c,
  });
  return configs.length - 1;
};

const cases = [];
const run = (configIndex, cityIndices) => {
  const c = configs[configIndex];
  for (const cityIndex of cityIndices) {
    const city = cities[cityIndex];
    const pt = new PortedPrayTime(c.method)
      .location([city.lat, city.lng])
      .timezone(city.zone)
      .adjust({ asr: c.asr, midnight: c.midnight, highLats: c.highLats, dhuhr: `${c.dhuhr} min` })
      .tune(c.tune)
      .round(c.rounding)
      .format('x');
    for (const date of dates) {
      const times = pt.times(date.split('-').map(Number));
      const row = prayers.map((p) => {
        const t = times[p];
        if (typeof t !== 'number') return null;
        return c.rounding === 'none' ? t : t / 60000;
      });
      cases.push([cityIndex, configIndex, date, row]);
    }
  }
};

const allCities = cities.map((_, i) => i);
const cityIndex = (name) => cities.findIndex((c) => c.name === name);
const highLatCities = ['Makkah', 'London', 'Paris', 'Moscow', 'Toronto', 'Reykjavik', 'Oslo', 'Tromso', 'Anchorage', 'Longyearbyen']
  .map(cityIndex);

for (const method of methods) run(config({ method }), allCities);

for (const method of ['MWL', 'Karachi', 'ISNA']) run(config({ method, asr: 'Hanafi' }), allCities);

const sunsetToFajr = ['MWL', 'Makkah', 'Karachi'];
for (const method of sunsetToFajr) run(config({ method, midnight: 'Jafari' }), allCities);

for (const highLats of ['None', 'OneSeventh', 'AngleBased']) {
  for (const method of ['MWL', 'ISNA', 'Makkah', 'France']) {
    run(config({ method, highLats }), highLatCities);
  }
  for (const method of sunsetToFajr) run(config({ method, midnight: 'Jafari', highLats }), highLatCities);
}

const tune = { fajr: 2, sunrise: -1, dhuhr: 3, asr: 1, sunset: 0, maghrib: 2, isha: -3, midnight: 4 };
const tuneCities = ['Makkah', 'London', 'New York', 'Sydney', 'Tromso'].map(cityIndex);
for (const [method, midnight] of [['MWL', 'Standard'], ['Makkah', 'Standard'], ['MWL', 'Jafari']]) {
  run(config({ method, midnight, dhuhr: 5 }), tuneCities);
  run(config({ method, midnight, tune }), tuneCities);
  run(config({ method, midnight, dhuhr: 2, tune, asr: 'Hanafi', highLats: 'AngleBased' }), tuneCities);
}
for (const rounding of ['up', 'down', 'none']) {
  run(config({ method: 'MWL', rounding }), tuneCities);
  run(config({ method: 'Karachi', midnight: 'Jafari', rounding, highLats: 'OneSeventh' }), tuneCities);
}

const json = JSON.stringify({ source: 'praytime.js v3.2', prayers, cities, configs, cases })
  .replace(/\],\[(?=\d+,\d+,")/g, '],\n[');
writeFileSync(output, json + '\n');
console.log(`${cases.length} cases, ${configs.length} configs, ${(json.length / 1024).toFixed(0)} KiB -> ${output}`);
