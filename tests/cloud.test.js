// Cloud save merge rules (cloud.js)
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const C = require('../app/src/main/assets/cloud.js');

const dir = path.join(__dirname, '../app/src/main/assets/');
const html = fs.readFileSync(dir + 'index.html', 'utf8'), src = fs.readFileSync(dir + 'cloud.js', 'utf8');
const block = (s) => s.slice(s.indexOf('/*cloud:start*/'), s.indexOf('/*cloud:end*/'));
assert.ok(block(src).length > 1000, 'cloud block');
assert.equal(block(html), block(src), 'index.html and cloud.js differ between the cloud marks');

const pt = (key, id, at = '2026-12-01') => ({ key, id, project: 'Road', e: 1, n: 2, z: 3, recordedAt: at });
const snap = (data) => C.cloudSnapshot((k) => (k in data ? JSON.stringify(data[k]) : null));

// the snapshot leaves the ArcGIS key on the phone
const s0 = snap({ 'surveyx-v2-settings': { zone: '43', esriKey: 'SECRET' }, 'surveyx-v2-points': [pt('a', 'P001')] });
assert.equal(s0.data['surveyx-v2-settings'].esriKey, undefined);
assert.equal(s0.data['surveyx-v2-settings'].zone, '43');
assert.equal(s0.data['surveyx-codes'], null);

// a new phone (nothing on it) takes everything, settings included, and keeps its own ArcGIS key
const cloud = snap({ 'surveyx-v2-points': [pt('a', 'P001'), pt('b', 'P002')], 'surveyx-v2-settings': { zone: '42', prefix: 'K' }, 'surveyx-road': { Road: { ips: [1] } } });
const newPhone = snap({ 'surveyx-v2-settings': { zone: '43', esriKey: 'MINE' } });
newPhone.data['surveyx-v2-settings'].esriKey = 'MINE'; // as read back for the merge on the phone
let m = C.cloudMerge(newPhone, cloud, []);
assert.deepEqual(m.pointKeys, ['a', 'b']);
assert.equal(m.added, 2);
assert.deepEqual(m.snap.data['surveyx-v2-settings'], { zone: '42', prefix: 'K', esriKey: 'MINE' });
assert.deepEqual(m.snap.data['surveyx-road'], { Road: { ips: [1] } });
assert.ok(C.cloudChanged(newPhone, m.snap));

// two phones recorded since the last save: both kept, the other phone's in time order
const base = ['a', 'b'];
const phoneA = snap({ 'surveyx-v2-points': [pt('a', 'P001'), pt('b', 'P002'), pt('c', 'P003', '2026-12-03')], 'surveyx-v2-settings': { zone: '43' } });
const fromB = snap({ 'surveyx-v2-points': [pt('a', 'P001'), pt('b', 'P002'), pt('e', 'K002', '2026-12-05'), pt('d', 'K001', '2026-12-04')], 'surveyx-v2-settings': { zone: '42' } });
m = C.cloudMerge(phoneA, fromB, base);
assert.deepEqual(m.pointKeys, ['a', 'b', 'c', 'd', 'e']);
assert.equal(m.snap.data['surveyx-v2-settings'].zone, '43', 'a phone in use keeps its own settings');

// deletions survive: b deleted on this phone, a deleted on the other
const delHere = snap({ 'surveyx-v2-points': [pt('a', 'P001')] });
const delThere = snap({ 'surveyx-v2-points': [pt('b', 'P002'), pt('f', 'P009')] });
m = C.cloudMerge(delHere, delThere, base);
assert.deepEqual(m.pointKeys, ['f']);
assert.equal(m.removed, 1);
assert.equal(m.added, 1);

// nothing new on either side: unchanged
m = C.cloudMerge(phoneA, phoneA, C.cloudKeysOf(phoneA));
assert.ok(!C.cloudChanged(phoneA, m.snap));

// per-project data and codes: both sides, this phone's wins
const l = snap({ 'surveyx-cad': { A: { v: 'phone' }, B: { v: 'phone' } }, 'surveyx-codes': [{ code: 'TREE', s: 1 }], 'surveyx-targets': { A: [1] } });
const r = snap({ 'surveyx-cad': { B: { v: 'cloud' }, C: { v: 'cloud' } }, 'surveyx-codes': [{ code: 'TREE', s: 2 }, { code: 'POLE' }], 'surveyx-targets': { Z: [2] } });
m = C.cloudMerge(l, r, []);
assert.deepEqual(m.snap.data['surveyx-cad'], { A: { v: 'phone' }, B: { v: 'phone' }, C: { v: 'cloud' } });
assert.deepEqual(m.snap.data['surveyx-codes'], [{ code: 'TREE', s: 1 }, { code: 'POLE' }]);
assert.deepEqual(m.snap.data['surveyx-targets'], { A: [1], Z: [2] });

// old points without a key are matched by number, project and time
const old = { id: 'P001', project: 'X', recordedAt: '2025-01-01' };
assert.equal(C.cloudPointKey(old), 'X|P001|2025-01-01');
m = C.cloudMerge(snap({ 'surveyx-v2-points': [old] }), snap({ 'surveyx-v2-points': [{ ...old }] }), []);
assert.equal(m.pointKeys.length, 1);
console.log('cloud ok');
