// Cross sections and earthworks (app/src/main/assets/xsec.js): template levels, catch points,
// cut and fill areas against hand-worked polygons, volumes, grouping, and the copy in index.html.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { XS_TEMPLATE, xsDesign, xsSection, xsVolumes, xsGroup, xsInterp } = require('../app/src/main/assets/xsec.js');
const near = (a, b, t = 1e-6, m = '') => assert.ok(Math.abs(a - b) <= t, `${m} ${a} != ${b}`);

const src = fs.readFileSync(path.join(__dirname, '../app/src/main/assets/xsec.js'), 'utf8');
const html = fs.readFileSync(path.join(__dirname, '../app/src/main/assets/index.html'), 'utf8');
const block = (s) => s.slice(s.indexOf('/*xsec:start*/'), s.indexOf('/*xsec:end*/'));
assert.ok(block(src).length > 1000);
assert.equal(block(html), block(src), 'index.html and xsec.js differ between the xsec marks');

const shoelace = (poly) => Math.abs(poly.reduce((s, p, i) => { const q = poly[(i + 1) % poly.length]; return s + p[0] * q[1] - q[0] * p[1] }, 0)) / 2;
const t = { cwL: 3.5, cwR: 3.5, cfL: -2.5, cfR: -2.5, sw: 1.5, sf: -4, depth: 0.3, cut: 1, fill: 2 };

// template levels
near(xsDesign(t, 101, 0), 101);
near(xsDesign(t, 101, 3.5), 101 - 0.0875);
near(xsDesign(t, 101, -2), 101 - 0.05);
near(xsDesign(t, 101, 5), 101 - 0.0875 - 0.06);
near(xsDesign(t, 101, 5, 'formation'), 101 - 0.0875 - 0.06 - 0.3);
assert.equal(xsDesign(t, 101, 5.01), null);
near(xsDesign({ ...t, cfL: 4, cfR: -4 }, 100, -3), 100.12); // one-way crossfall (superelevation)
assert.ok(XS_TEMPLATE.cwL > 0);
near(xsInterp([[0, 1], [10, 3]], 5), 2); near(xsInterp([[0, 1], [10, 3]], -5), 1); near(xsInterp([[0, 1], [10, 3]], 50), 3);

// all fill: flat ground at 100, centreline finished 101
const F = (o) => xsDesign(t, 101, o, 'formation');
let s = xsSection(t, 101, [[-20, 100], [0, 100], [20, 100]]);
const edge = F(5); near(s.catchR.o, 5 + (edge - 100) * 2, 1e-9); assert.equal(s.catchR.cut, false); near(s.catchL.o, -s.catchR.o, 1e-9);
let poly = [[s.catchL.o, 100], [-5, F(-5)], [-3.5, F(-3.5)], [0, F(0)], [3.5, F(3.5)], [5, F(5)], [s.catchR.o, 100]];
near(s.fill, shoelace(poly), 1e-9); near(s.cut, 0); assert.equal(s.extrap, false);

// all cut: flat ground at 105, slopes 1:1
s = xsSection(t, 101, [[-30, 105], [30, 105]]);
near(s.catchR.o, 5 + (105 - edge), 1e-9); assert.equal(s.catchR.cut, true);
poly = [[s.catchL.o, 105], [-5, F(-5)], [-3.5, F(-3.5)], [0, F(0)], [3.5, F(3.5)], [5, F(5)], [s.catchR.o, 105]];
near(s.cut, shoelace(poly), 1e-9); near(s.fill, 0);

// side-long ground: rising to the right through the formation, cut on the right and fill on the left
const g = [[-25, 97], [25, 103]]; // grade 0.12
s = xsSection(t, 100.3, g);
assert.equal(s.catchL.cut, false); assert.equal(s.catchR.cut, true);
// check against a fine numerical integration of ground − design between the catch points
let c = 0, f = 0; const n = 200000, a = s.catchL.o, b = s.catchR.o;
for (let i = 0; i < n; i++) { const o = a + (b - a) * (i + 0.5) / n, d = xsInterp(g, o) - xsInterp(s.design, o); if (d > 0) c += d; else f -= d }
near(s.cut, c * (b - a) / n, 1e-6); near(s.fill, f * (b - a) / n, 1e-6);
// the catch points lie on the ground
near(s.catchR.z, xsInterp(g, s.catchR.o), 1e-9); near(s.catchL.z, xsInterp(g, s.catchL.o), 1e-9);

// ground surveyed only near the centreline: the slope meets the held level beyond it (flagged)
s = xsSection(t, 101, [[-2, 100], [2, 100]]); assert.equal(s.extrap, true); assert.ok(s.fill > 0);
assert.equal(xsSection(t, 101, [[0, 100]]), null);
assert.equal(xsSection(t, NaN, [[0, 100], [1, 100]]), null);

// volumes by average end areas
const v = xsVolumes([{ ch: 20, cut: 20, fill: 0 }, { ch: 0, cut: 10, fill: 4 }, { ch: 50, cut: 0, fill: 6 }]);
assert.deepEqual(v.map((x) => x.ch), [0, 20, 50]);
near(v[0].vc, 0); near(v[1].vc, 300); near(v[1].vf, 40); near(v[2].vc, 300); near(v[2].vf, 90);
near(v[2].tc, 600); near(v[2].tf, 130); near(v[2].net, 470);

// grouping: recorded for a section, or near a multiple of the interval
const pts = [{ off: -3, z: 1, xs: 40 }, { off: 2, z: 1, xs: 40 }, { off: 0, z: 1, ch: 20.3 }, { off: 5, z: 1, ch: 20.9 }, { off: 1, z: 1, ch: 61 }, { off: 1, z: null, ch: 20 }];
const gr = xsGroup(pts, 20, 0.5);
assert.deepEqual(gr.map((x) => [x.ch, x.pts.length]), [[20, 1], [40, 2]]);
assert.deepEqual(gr[1].pts.map((p) => p.off), [-3, 2]);

console.log('Cross section and earthworks tests passed.');
