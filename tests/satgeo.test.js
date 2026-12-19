// Satellites (sat.js) and the KML / GeoJSON / LandXML exports (geo.js).
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { satFromAndroid, satNmeaOk, satState, satFeedNmea, satFromNmea, satSummary, satXY, satSignal } = require('../app/src/main/assets/sat.js');
const { utmInverse, geoZone, geoLatLon, geoKml, geoJson, geoLandXml } = require('../app/src/main/assets/geo.js');
const { utm } = require('../app/src/main/assets/survey.js');
const near = (a, b, t, m = '') => assert.ok(Math.abs(a - b) <= t, `${m} ${a} != ${b}`);

const dir = path.join(__dirname, '../app/src/main/assets/');
const html = fs.readFileSync(dir + 'index.html', 'utf8');
for (const [f, m] of [['sat.js', 'sat'], ['geo.js', 'geo']]) {
  const src = fs.readFileSync(dir + f, 'utf8');
  const block = (s) => s.slice(s.indexOf(`/*${m}:start*/`), s.indexOf(`/*${m}:end*/`));
  assert.ok(block(src).length > 1000, f + ' block');
  assert.equal(block(html), block(src), `index.html and ${f} differ between the ${m} marks`);
}

// ---- NMEA with real checksums
const nm = (body) => { let x = 0; for (const c of body) x ^= c.charCodeAt(0); return `$${body}*${x.toString(16).toUpperCase().padStart(2, '0')}`; };
assert.ok(satNmeaOk(nm('GPGSV,1,1,01,05,45,120,40')));
assert.ok(!satNmeaOk('$GPGSV,1,1,01,05,45,120,40*00'));
assert.ok(!satNmeaOk('nonsense'));

// a GPS set over two messages, a Galileo set, a combined GSA with the NMEA 4.1 system id
const st = satState();
assert.equal(satFeedNmea(st, nm('GPGSV,2,1,06,05,45,120,40,07,60,250,38,09,15,010,25,13,80,300,44')), false, 'set not complete yet');
assert.equal(satFeedNmea(st, nm('GPGSV,2,2,06,21,30,040,,28,10,200,18')), true);
assert.equal(satFeedNmea(st, nm('GAGSV,1,1,02,03,50,100,42,11,20,330,31')), true);
assert.equal(satFeedNmea(st, nm('GNGSA,A,3,05,07,13,,,,,,,,,,1.8,0.9,1.5,1')), true);
assert.equal(satFeedNmea(st, nm('GNGSA,A,3,03,,,,,,,,,,,,1.8,0.9,1.5,3')), true);
let list = satFromNmea(st);
assert.equal(list.length, 8);
const g5 = list.find((s) => s.k === 'GPS' && s.id === 5);
assert.deepEqual([g5.el, g5.az, g5.cn0, g5.u], [45, 120, 40, true]);
assert.equal(list.find((s) => s.k === 'GPS' && s.id === 9).u, false, 'in view, not used');
assert.equal(list.find((s) => s.k === 'GPS' && s.id === 21).cn0, null, 'a satellite with no signal');
assert.equal(list.find((s) => s.k === 'Galileo' && s.id === 3).u, true, 'used through the Galileo GSA');
assert.equal(list.find((s) => s.k === 'Galileo' && s.id === 11).u, false);
assert.deepEqual(st.dop, { pdop: 1.8, hdop: 0.9, vdop: 1.5 });
// out-of-order messages are dropped, not mixed
const bad = satState();
assert.equal(satFeedNmea(bad, nm('GPGSV,2,2,06,21,30,040,40,28,10,200,18')), false);
assert.equal(satFromNmea(bad).length, 0);

// summary by constellation
const sum = satSummary(list);
assert.equal(sum.total, 8); assert.equal(sum.used, 4);
assert.deepEqual(sum.cons.map((c) => [c.k, c.total, c.used]), [['GPS', 6, 3], ['Galileo', 2, 1]]);
near(sum.cn0, (40 + 38 + 44 + 42) / 4, 1e-9);
assert.equal(satSummary([]).cn0, null);

// Android's list
const a = satFromAndroid([{ c: 1, id: 12, cn0: 33.5, el: 70, az: 10, u: true }, { c: 6, id: 4, cn0: 0, el: 5, az: 355, u: false }, { c: 99, id: 1 }, { c: 3, id: 'x' }]);
assert.equal(a.length, 2);
assert.deepEqual(a[0], { k: 'GPS', l: 'G', id: 12, cn0: 33.5, el: 70, az: 10, u: true });
assert.equal(a[1].cn0, null); assert.equal(a[1].k, 'Galileo');
assert.deepEqual(satFromAndroid(null), []);

// sky plot geometry: zenith in the middle, north up, east right
let p = satXY(90, 123, 100, 100, 80); near(p.x, 100, 1e-9); near(p.y, 100, 1e-9);
p = satXY(0, 0, 100, 100, 80); near(p.x, 100, 1e-9); near(p.y, 20, 1e-9);
p = satXY(0, 90, 100, 100, 80); near(p.x, 180, 1e-9); near(p.y, 100, 1e-9);
p = satXY(45, 180, 100, 100, 80); near(p.x, 100, 1e-9); near(p.y, 140, 1e-9);
assert.deepEqual(['strong', 'good', 'weak', 'poor', 'none'].map((x, i) => satSignal([45, 33, 22, 10, null][i]) === x), [true, true, true, true, true]);

// ---- inverse UTM against the app's own forward UTM
for (const [lat, lon, zone, hem] of [[6.45, 3.4, 31, 'N'], [4.95, 8.33, 32, 'N'], [9.07, 12.4, 33, 'N'], [-8.84, 13.23, 33, 'S'], [31.5, 74.3, 43, 'N'], [25.2, 55.27, 40, 'N'], [51.5, -0.12, 30, 'N'], [-33.9, 18.4, 34, 'S']]) {
  const f = utm(lat, lon, zone, hem), b = utmInverse(f.e, f.n, zone, hem);
  near(b.lat, lat, 1e-8, `lat ${zone}${hem}`); near(b.lon, lon, 1e-8, `lon ${zone}${hem}`);
}
assert.throws(() => utmInverse(500000, 1e6, 61, 'N')); assert.throws(() => utmInverse(500000, 1e6, 31, 'X'));
assert.deepEqual(geoZone('33N+CAL'), { zone: 33, hem: 'N' }); assert.equal(geoZone('TM15'), null);

// ---- exports
const e33 = utm(9.07, 12.4, 33, 'N');
const pts = [
  { id: 'P001', e: e33.e, n: e33.n, z: 412.5, crs: '33N', code: 'CL', str: 'CL#1', lat: 9.07, lon: 12.4 },
  { id: 'P002', e: e33.e + 20, n: e33.n + 10, z: 412.9, crs: '33N', code: 'CL', str: 'CL#1' },  // no lat/lon: turned back from UTM
  { id: 'T<&>', e: e33.e + 5, n: e33.n + 5, z: null, crs: 'TM15', code: '' },                 // custom projection: skipped, and the name is escaped elsewhere
];
const ll2 = geoLatLon(pts[1]); near(ll2.lat, utmInverse(e33.e + 20, e33.n + 10, 33, 'N').lat, 1e-12); assert.equal(geoLatLon(pts[2]), null);

const kml = geoKml(pts, 'Road & "survey"');
assert.equal(kml.skipped, 1);
assert.ok(kml.text.startsWith('<?xml') && kml.text.includes('<name>Road &amp; &quot;survey&quot;</name>'));
assert.equal((kml.text.match(/<Point>/g) || []).length, 2);
assert.equal((kml.text.match(/<LineString>/g) || []).length, 1);
assert.ok(kml.text.includes('12.400000000,9.070000000,412.500'));

const gj = geoJson(pts, 'x'); assert.equal(gj.skipped, 1);
const g = JSON.parse(gj.text);
assert.equal(g.type, 'FeatureCollection'); assert.equal(g.features.length, 3);
assert.deepEqual(g.features[0].geometry.coordinates, [12.4, 9.07, 412.5]);
assert.equal(g.features[2].geometry.type, 'LineString'); assert.equal(g.features[2].geometry.coordinates.length, 2);
assert.equal(g.features[0].properties.crs, '33N'); assert.equal(g.features[0].properties.elevation, 412.5);

const lx = geoLandXml(pts, 'Job 1', 'Road & Bridge');
assert.ok(lx.includes('epsgCode="32633"') && lx.includes('WGS 84 / UTM zone 33N'));
assert.ok(lx.includes('<Project name="Road &amp; Bridge"/>'));
assert.ok(lx.includes(`<CgPoint name="P001" code="CL" desc="CL#1">${e33.n.toFixed(3)} ${e33.e.toFixed(3)} 412.500</CgPoint>`), 'LandXML order is northing easting elevation');
assert.ok(lx.includes('name="T&lt;&amp;&gt;"'), 'names are escaped');
const south = geoLandXml([{ id: 'S1', e: 400000, n: 9000000, z: 1, crs: '33S' }], 'x'); assert.ok(south.includes('epsgCode="32733"'));
console.log('Satellite and GeoJSON / KML / LandXML tests passed.');
