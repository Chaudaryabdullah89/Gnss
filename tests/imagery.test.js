// Satellite imagery tile maths (imagery.js)
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const I = require('../app/src/main/assets/imagery.js');
const { utm } = require('../app/src/main/assets/survey.js');
const near = (a, b, t, m = '') => assert.ok(Math.abs(a - b) <= t, `${m} ${a} != ${b}`);

const dir = path.join(__dirname, '../app/src/main/assets/');
const html = fs.readFileSync(dir + 'index.html', 'utf8'), src = fs.readFileSync(dir + 'imagery.js', 'utf8');
const block = (s) => s.slice(s.indexOf('/*img:start*/'), s.indexOf('/*img:end*/'));
assert.ok(block(src).length > 1000, 'imagery block');
assert.equal(block(html), block(src), 'index.html and imagery.js differ between the img marks');

// tile numbers: Lahore at zoom 17 (checked with Python's asinh form of the formula)
const t = I.imgTileXY(31.5204, 74.3587, 17);
assert.equal(Math.floor(t.x), 92609); assert.equal(Math.floor(t.y), 53432);
// corner round trip
const ll = I.imgLatLon(t.x, t.y, 17); near(ll.lat, 31.5204, 1e-9); near(ll.lon, 74.3587, 1e-9);
// zoom: about 0.5 m per screen pixel at 31.5 N gives zoom 18 (0.51 m/px) or finer
const z = I.imgZoom(31.5, 0.5); assert.ok(z >= 18 && z <= 19, 'zoom ' + z); assert.ok(I.imgMPerPx(31.5, z) <= 0.5);
assert.equal(I.imgZoom(31.5, 0.001), I.IMG_MAX_Z); assert.equal(I.imgZoom(31.5, 0), null);

// inverse through UTM 43N, and through UTM plus a site calibration (rotation, scale, shift)
const f43 = (la, lo) => utm(la, lo, 43, 'N');
const p = f43(31.5204, 74.3587), back = I.imgInverse(f43, p.e, p.n, { lat: 31, lon: 75 });
near(back.lat, 31.5204, 1e-8); near(back.lon, 74.3587, 1e-8);
const c = { a: Math.cos(0.01) * 1.0002, b: Math.sin(0.01) * 1.0002, tx: -120.5, ty: 33.2 };
const fCal = (la, lo) => { const q = f43(la, lo); return { e: c.tx + c.a * q.e - c.b * q.n, n: c.ty + c.b * q.e + c.a * q.n }; };
const pc = fCal(31.5204, 74.3587), bc = I.imgInverse(fCal, pc.e, pc.n, { lat: 31, lon: 75 });
near(bc.lat, 31.5204, 1e-8); near(bc.lon, 74.3587, 1e-8);
// an impossible projection returns null instead of throwing
assert.equal(I.imgInverse(() => { throw Error('x'); }, 0, 0, { lat: 0, lon: 0 }), null);

// tiles for a 500 m box at zoom 17 and 19, and the cap
const box = [{ lat: 31.518, lon: 74.356 }, { lat: 31.523, lon: 74.361 }];
const t17 = I.imgTiles(box, 17); assert.ok(t17.length >= 4 && t17.length <= 9, 'tiles ' + t17.length);
assert.deepEqual(I.imgTiles(box, 19, 10), []);
// matrix: an axis-aligned 256 px tile at (10, 20) is the identity plus the shift
assert.deepEqual(I.imgMatrix({ x: 10, y: 20 }, { x: 266, y: 20 }, { x: 10, y: 276 }), [1, 0, 0, 1, 10, 20]);
// a tile's corners, through UTM, land where the tile's pixels say: the tile centre maps to its own UTM position
const T = t17[0], nw = f43(I.imgLatLon(T.x, T.y, 17).lat, I.imgLatLon(T.x, T.y, 17).lon), ne = f43(I.imgLatLon(T.x + 1, T.y, 17).lat, I.imgLatLon(T.x + 1, T.y, 17).lon), sw = f43(I.imgLatLon(T.x, T.y + 1, 17).lat, I.imgLatLon(T.x, T.y + 1, 17).lon);
const m = I.imgMatrix({ x: nw.e, y: -nw.n }, { x: ne.e, y: -ne.n }, { x: sw.e, y: -sw.n }), cl = I.imgLatLon(T.x + 0.5, T.y + 0.5, 17), cu = f43(cl.lat, cl.lon);
near(m[0] * 128 + m[2] * 128 + m[4], cu.e, 0.05, 'centre E'); near(-(m[1] * 128 + m[3] * 128 + m[5]), cu.n, 0.05, 'centre N');
assert.equal(I.imgUrl(17, 1, 2), 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/17/2/1');
console.log('imagery tests passed');
