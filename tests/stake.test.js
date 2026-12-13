// Setting out (app/src/main/assets/stake.js): deltas, lines, grids, skewed structures, as-built, design point files.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { stakeDelta, lineRel, pointOnLine, polar, stakeGrid, skewAxis, stakeCulvert, stakeAxisLine, asBuilt, parseTargets } = require('../app/src/main/assets/stake.js');
const near = (a, b, t = 1e-9, m = '') => assert.ok(Math.abs(a - b) <= t, `${m} ${a} != ${b}`);

const src = fs.readFileSync(path.join(__dirname, '../app/src/main/assets/stake.js'), 'utf8');
const html = fs.readFileSync(path.join(__dirname, '../app/src/main/assets/index.html'), 'utf8');
const block = (s) => s.slice(s.indexOf('/*stake:start*/'), s.indexOf('/*stake:end*/'));
assert.ok(block(src).length > 1000);
assert.equal(block(html), block(src), 'index.html and stake.js differ between the stake marks');

// to a target
let d = stakeDelta({ e: 100, n: 100, z: 10 }, { e: 103, n: 104, z: 9.5 });
near(d.dist, 5); near(d.brg, 36.86989764584402); near(d.dz, -0.5);
assert.equal(stakeDelta({ e: 0, n: 0 }, { e: 0, n: 0 }).brg, null);
assert.equal(stakeDelta({ e: 0, n: 0, z: 1 }, { e: 1, n: 0, z: null }).dz, null);
near(stakeDelta({ e: 0, n: 0 }, { e: -1, n: 0 }).brg, 270);

// against a line
const A = { e: 0, n: 0 }, B = { e: 0, n: 100 };
let r = lineRel(A, B, { e: 2, n: 30 }); near(r.along, 30); near(r.off, 2); near(r.len, 100); near(r.brg, 0);
r = lineRel(A, B, { e: -1.5, n: 120 }); near(r.along, 120); near(r.off, -1.5);
r = lineRel({ e: 0, n: 0 }, { e: 10, n: 10 }, { e: 10, n: 0 }); near(r.off, Math.SQRT2 * 5); near(r.brg, 45);
let q = pointOnLine({ e: 0, n: 0 }, { e: 10, n: 0 }, 4, 2); near(q.e, 4); near(q.n, -2); // east-going line: right is south
assert.throws(() => lineRel(A, A, A));
q = polar({ e: 0, n: 0 }, 90, 10); near(q.e, 10); near(q.n, 0, 1e-12);

// pier grid: rows along the bearing, columns to its right
let g = stakeGrid({ e: 1000, n: 2000, brg: 0, rows: 2, cols: 3, dr: 10, dc: 5, prefix: 'P', z: 50 });
assert.deepEqual(g.map((p) => p.id), ['PA1', 'PA2', 'PA3', 'PB1', 'PB2', 'PB3']);
near(g[2].e, 1010); near(g[2].n, 2000); near(g[3].e, 1000); near(g[3].n, 2010); assert.equal(g[0].z, 50);
g = stakeGrid({ e: 0, n: 0, brg: 90, rows: 1, cols: 2, dc: 4 }); near(g[1].e, 0, 1e-12); near(g[1].n, -4);
assert.equal(stakeGrid({ e: 0, n: 0, brg: 0, rows: 28, cols: 1, dr: 1 })[27].id, 'AB1');
assert.throws(() => stakeGrid({ e: 0, n: 0, brg: 0, rows: 0, cols: 1 }));
assert.throws(() => stakeGrid({ e: 0, n: 0, brg: 0, rows: 2, cols: 1, dr: 0 }));
assert.throws(() => stakeGrid({ e: 0, n: 0, brg: 0, rows: 100, cols: 100, dr: 1, dc: 1 }));

// a skewed axis across a road running north (az 0): square is east-west, +15° skew turns it clockwise
const c = { e: 500, n: 500 };
let ax = skewAxis(c, 0, 0); near(ax.brg, 90); q = ax.at(5); near(q.e, 505); near(q.n, 500, 1e-9);
ax = skewAxis(c, 0, 15); near(ax.brg, 105); q = ax.at(-10); near(q.e, 500 - 10 * Math.sin(Math.PI * 105 / 180)); near(q.n, 500 - 10 * Math.cos(Math.PI * 105 / 180));
ax = skewAxis(c, Math.PI / 2, -10); near(ax.brg, 170);

// culvert: 8 m left, 12 m right, inverts 100.20 → 100.00, 1.2 m barrel
const cv = stakeCulvert(c, 0, { skew: 0, lenL: 8, lenR: 12, invL: 100.2, invR: 100.0, width: 1.2, prefix: 'C1' });
assert.deepEqual(cv.points.map((p) => p.id), ['C1-IN', 'C1-CL', 'C1-OUT', 'C1-IN-L', 'C1-IN-R', 'C1-OUT-L', 'C1-OUT-R']);
near(cv.length, 20); near(cv.grade, -0.01);
near(cv.points[0].e, 492); near(cv.points[2].e, 512); near(cv.points[1].z, 100.12);
near(cv.points[3].n, 500.6); near(cv.points[4].n, 499.4); // corners square to the barrel: left of an east-going axis is north
assert.equal(stakeCulvert(c, 0, { lenL: 2, lenR: 2 }).points[0].z, null);
assert.throws(() => stakeCulvert(c, 0, { lenL: 0, lenR: 0 }));

// abutment line every 2.5 m over ±5 m
const ab = stakeAxisLine(c, 0, { skew: 0, half: 5, step: 2.5, prefix: 'A1', z: 104.5 });
assert.deepEqual(ab.points.map((p) => p.id), ['A1-L5', 'A1-L2.5', 'A1-C0', 'A1-R2.5', 'A1-R5']);
near(ab.points[0].e, 495); near(ab.points[4].e, 505); assert.equal(ab.points[2].z, 104.5);
assert.throws(() => stakeAxisLine(c, 0, { half: 0 }));

// as built
let a = asBuilt({ e: 10, n: 10, z: 5 }, { e: 10.006, n: 9.992, z: 5.012 }, 0.015, 0.02);
near(a.dR, 0.01); near(a.dH, 0.012); assert.equal(a.ok, true);
a = asBuilt({ e: 10, n: 10, z: 5 }, { e: 10.02, n: 10, z: 5.0 }, 0.015, 0.02); assert.equal(a.okH, false); assert.equal(a.ok, false);
a = asBuilt({ e: 10, n: 10, z: 5 }, { e: 10, n: 10, z: 5.05 }, 0.015, 0.02); assert.equal(a.okV, false); assert.equal(a.ok, false);
a = asBuilt({ e: 10, n: 10, z: null }, { e: 10, n: 10, z: 5 }, 0.015, 0.02); assert.equal(a.okV, null); assert.equal(a.ok, true);

// design point files
const t = parseTargets('Name,Easting,Northing,Level,Code\nP1,500.1,600.2,10.5,PIER\nP2\t501\t601\nbad,line\nP3;502;602;;\n# comment\nP4 503 603 11\n');
assert.deepEqual(t.points.map((p) => p.id), ['P1', 'P2', 'P3', 'P4']);
assert.equal(t.points[0].code, 'PIER'); assert.equal(t.points[1].z, null); assert.equal(t.points[3].z, 11);
assert.deepEqual(t.bad, [4]);

console.log('Setting out tests passed.');
