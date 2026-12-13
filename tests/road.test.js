// Road alignments (app/src/main/assets/road.js): curves from an IP table and from CAD polylines,
// chainage and offset, points at a chainage, vertical curves, and the copy in index.html.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { roadFromIPs, roadFromPolyline, roadLocate, roadPoint, roadTrace, roadVertical, roadCh } = require('../app/src/main/assets/road.js');
const { cadParseDxf } = require('../app/src/main/assets/cad.js');
const near = (a, b, t = 1e-6, m = '') => assert.ok(Math.abs(a - b) <= t, `${m} ${a} != ${b}`);

const src = fs.readFileSync(path.join(__dirname, '../app/src/main/assets/road.js'), 'utf8');
const html = fs.readFileSync(path.join(__dirname, '../app/src/main/assets/index.html'), 'utf8');
const block = (s) => s.slice(s.indexOf('/*road:start*/'), s.indexOf('/*road:end*/'));
assert.ok(block(src).length > 1000);
assert.equal(block(html), block(src), 'index.html and road.js differ between the road marks');

// chainage text
assert.equal(roadCh(0), '0+000.000');
assert.equal(roadCh(1250.5), '1+250.500');
assert.equal(roadCh(999.99995), '1+000.000');
assert.equal(roadCh(-12.3, 1), '-0+012.3');
assert.equal(roadCh(NaN), '—');

// a straight north, then a right turn of 90° with R 100 at IP (0,200), then east to (300,200)
const al = roadFromIPs([{ e: 0, n: 0 }, { e: 0, n: 200, r: 100 }, { e: 300, n: 200 }], 1000);
assert.equal(al.curves, 1);
assert.deepEqual(al.elements.map((x) => x.t), ['L', 'A', 'L']);
near(al.elements[0].len, 100);                 // TC at tangent length T = R tan(45°) = 100 before the IP
near(al.elements[1].len, Math.PI * 50, 1e-9);  // arc R·Δ
near(al.elements[1].c[0], 100); near(al.elements[1].c[1], 100); // centre on the right for a right turn
near(al.length, 100 + Math.PI * 50 + 200, 1e-9);
near(al.startCh, 1000); near(al.endCh, 1000 + al.length, 1e-9);
// on the first straight: 5 m right of chainage 1050
let q = roadLocate(al, 5, 50); near(q.ch, 1050); near(q.off, 5);
q = roadLocate(al, -3, 20); near(q.ch, 1020); near(q.off, -3);
// on the curve: the midpoint of the arc, and 2 m inside it (inside a right turn is the right side)
const mid = roadPoint(al, 1100 + Math.PI * 25, 0);
near(mid.e, 100 - 100 * Math.SQRT1_2, 1e-9); near(mid.n, 100 + 100 * Math.SQRT1_2, 1e-9);
near(mid.az, Math.PI / 4, 1e-9);
const inside = roadPoint(al, 1100 + Math.PI * 25, 2);
near(Math.hypot(inside.e - 100, inside.n - 100), 98, 1e-9);
q = roadLocate(al, inside.e, inside.n); near(q.ch, 1100 + Math.PI * 25, 1e-9); near(q.off, 2, 1e-9);
// on the last straight, both sides
q = roadLocate(al, 250, 196); near(q.ch, 1000 + 100 + Math.PI * 50 + 150, 1e-9); near(q.off, 4, 1e-9);
q = roadLocate(al, 250, 201); near(q.off, -1, 1e-9);
// round trips at many chainages and offsets
for (let ch = 1000; ch <= al.endCh; ch += 17.3) for (const off of [-12, -1, 0, 3.5, 20]) {
  const p = roadPoint(al, ch, off); const b = roadLocate(al, p.e, p.n);
  near(b.ch, ch, 1e-6, 'ch'); near(b.off, off, 1e-6, 'off');
}
// beyond the ends: nothing, unless an extension is allowed
assert.equal(roadLocate(al, 0, -10), null);
q = roadLocate(al, 1, -10, 20); near(q.ch, 990); near(q.off, 1);
assert.equal(roadPoint(al, 999), null);
// left turn, and a plain angle (radius 0) with a point outside the corner
const lt = roadFromIPs([{ e: 0, n: 0 }, { e: 0, n: 100, r: 50 }, { e: -100, n: 100 }]);
near(lt.elements[1].c[0], -50); near(lt.elements[1].c[1], 50);
for (let ch = 0; ch <= lt.endCh; ch += 9.1) for (const off of [-5, 0, 7]) { const p = roadPoint(lt, ch, off), b = roadLocate(lt, p.e, p.n); near(b.ch, ch, 1e-6); near(b.off, off, 1e-6) }
const corner = roadFromIPs([{ e: 0, n: 0 }, { e: 0, n: 100, r: 0 }, { e: 100, n: 100 }]);
assert.equal(corner.curves, 0);
q = roadLocate(corner, -3, 104); near(q.ch, 100); near(q.off, -5); // outside the corner: measured from the angle point, on the left
// curves that do not fit
assert.ok(roadFromIPs([{ e: 0, n: 0 }, { e: 0, n: 50, r: 200 }, { e: 50, n: 50 }]).warnings.length > 0);
assert.throws(() => roadFromIPs([{ e: 0, n: 0 }]));
assert.throws(() => roadFromIPs([{ e: 0, n: 0 }, { e: 0, n: 0 }]));
assert.throws(() => roadFromIPs([{ e: 0, n: 0 }, { e: 1, n: 1, r: -5 }, { e: 2, n: 0 }]));

// from a CAD polyline with a bulge: the same road as the IP table above, read from a DXF
const b = Math.tan(Math.PI / 8); // 90° arc
const dxf = ['0', 'SECTION', '2', 'ENTITIES', '0', 'LWPOLYLINE', '8', 'CL', '90', '4', '70', '0',
  '10', '0', '20', '0', '10', '0', '20', '100', '42', String(-b), '10', '100', '20', '200', '10', '300', '20', '200',
  '0', 'ENDSEC', '0', 'EOF', ''].join('\n');
const ent = cadParseDxf(dxf).entities[0];
assert.ok(ent.raw && ent.pts.length > 5);
const pl = roadFromPolyline(ent.raw, 1000);
near(pl.length, al.length, 1e-6);
near(pl.elements[1].c[0], 100, 1e-6); near(pl.elements[1].c[1], 100, 1e-6);
for (const ch of [1010, 1150, 1300, pl.endCh]) { const a = roadPoint(al, ch, 2), c = roadPoint(pl, ch, 2); near(a.e, c.e, 1e-6); near(a.n, c.n, 1e-6) }
// a bulge over 180°
const big = roadFromPolyline([[0, 0, Math.tan(3 * Math.PI / 8)], [10, 0, 0]]);
near(big.elements[0].r, 10 / (2 * Math.sin(3 * Math.PI / 4)), 1e-9);
const top = roadPoint(big, big.length / 2, 0); assert.ok(top.n < 0, 'counter-clockwise from west to east goes south');
// the trace for drawing
const tr = roadTrace(al); near(tr[0][0], 0); near(tr.at(-1)[0], 300); assert.ok(tr.length > 10);

// vertical: 2% up, a 100 m crest curve at 1200, 1% down
const v = roadVertical([{ ch: 1000, z: 100 }, { ch: 1200, z: 104, L: 100 }, { ch: 1400, z: 102 }]);
near(v.at(1000).z, 100); near(v.at(1100).z, 102); near(v.at(1149).z, 102.98);
near(v.at(1150).z, 103); near(v.at(1250).z, 103.5);
near(v.at(1200).z, 104 - (0.02 + 0.01) * 100 / 8, 1e-9); // mid-ordinate (g1-g2)L/8 below the VIP
near(v.at(1200).grade, 0.005, 1e-9);
near(v.at(1400).z, 102); assert.equal(v.at(999), null); assert.equal(v.at(1401), null);
assert.equal(roadVertical([{ ch: 0, z: 1 }]).at(0), null);
assert.ok(roadVertical([{ ch: 0, z: 0 }, { ch: 50, z: 1, L: 200 }, { ch: 100, z: 0 }]).warnings.length > 0);
assert.throws(() => roadVertical([{ ch: 0, z: 0 }, { ch: 0, z: 1 }]));

console.log('Road alignment tests passed.');
