// Field codes, feature lines, the DXF writer and reader, and the text export (app/src/main/assets/cad.js).
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const cad = require('../app/src/main/assets/cad.js');
const { cadStrings, cadNextString, cadDxf, cadParseDxf, cadTargets, cadText, cadLayer, CAD_DEFAULT_CODES } = cad;

// index.html carries the same code as cad.js
const src = fs.readFileSync(path.join(__dirname, '../app/src/main/assets/cad.js'), 'utf8');
const html = fs.readFileSync(path.join(__dirname, '../app/src/main/assets/index.html'), 'utf8');
const block = (s) => s.slice(s.indexOf('/*cad:start*/'), s.indexOf('/*cad:end*/'));
assert.ok(block(src).length > 1000);
assert.equal(block(html), block(src), 'index.html and cad.js differ between the cad marks');

// layers
assert.equal(cadLayer('ep-l'), 'EP-L');
assert.equal(cadLayer('road edge / left'), 'ROAD_EDGE_LEFT');
assert.equal(cadLayer(''), 'POINTS');

// feature lines: points that share a string key, in record order; a single point is not a line
const pts = [
  { id: 'P001', e: 500000, n: 3500000, z: 210.1, code: 'CL', str: 'CL#1' },
  { id: 'P002', e: 500000, n: 3500020, z: 210.4, code: 'EP-L', str: 'EP-L#1' },
  { id: 'P003', e: 500010, n: 3500000, z: 210.2, code: 'CL', str: 'CL#1' },
  { id: 'P004', e: 500010, n: 3500020, z: 210.5, code: 'EP-L', str: 'EP-L#1' },
  { id: 'P005', e: 500020, n: 3500000, z: 210.3, code: 'CL', str: 'CL#1' },
  { id: 'P006', e: 500030, n: 3500030, z: 211.0, code: 'TBM' },
  { id: 'P007', e: 500050, n: 3500050, z: 0, code: 'BLD', str: 'BLD#1' },
  { id: 'P008', e: 500060, n: 3500050, z: 0, code: 'BLD', str: 'BLD#1' },
  { id: 'P009', e: 500060, n: 3500060, z: 0, code: 'BLD', str: 'BLD#1', close: true },
  { id: 'P010', e: 500070, n: 3500070, z: 0, code: 'FN', str: 'FN#1' },
];
const s = cadStrings(pts);
assert.deepEqual(s.map((x) => x.key), ['CL#1', 'EP-L#1', 'BLD#1']);
assert.deepEqual(s[0].pts.map((p) => p.id), ['P001', 'P003', 'P005']);
assert.equal(s[2].closed, true);
assert.equal(cadNextString(pts, 'CL'), 2);
assert.equal(cadNextString(pts, 'SH-R'), 1);

// DXF: written, then read back
const dxf = cadDxf(pts, { codes_: CAD_DEFAULT_CODES, height: 0.4 });
assert.ok(dxf.includes('AC1009'));
assert.ok(/\r\n2\r\nLAYER\r\n70\r\n/.test(dxf));
assert.ok(dxf.includes('\r\nEP-L\r\n'));
const back = cadParseDxf(dxf);
const lines = back.entities.filter((e) => e.t === 'ln');
assert.equal(lines.length, 3);
const cl = lines.find((e) => e.layer === 'CL');
assert.equal(cl.pts.length, 3);
assert.deepEqual(cl.pts[2], [500020, 3500000, 210.3]);
assert.equal(lines.find((e) => e.layer === 'BLD').closed, true);
assert.equal(back.entities.filter((e) => e.t === 'pt' && !e.text).length, pts.length);
assert.ok(back.entities.some((e) => e.text === 'P006'));
assert.ok(back.entities.some((e) => e.text === '211.000'));
assert.ok(back.layers.includes('SX_ID'));
// 2D and no labels
const flat = cadParseDxf(cadDxf(pts, { threeD: false, labels: false, levels: false }));
assert.equal(flat.entities.filter((e) => e.t === 'pt' && e.text).length, 0);
assert.equal(flat.entities.find((e) => e.t === 'ln').pts[0][2], 0);

// DXF from CAD programs: LWPOLYLINE, LINE, CIRCLE, ARC, TEXT, MTEXT, INSERT, blocks ignored, units read
const g = (...a) => a.join('\n');
const sample = g(
  '0', 'SECTION', '2', 'HEADER', '9', '$INSUNITS', '70', '6', '0', 'ENDSEC',
  '0', 'SECTION', '2', 'BLOCKS', '0', 'BLOCK', '8', '0', '2', 'PILE', '0', 'POINT', '8', '0', '10', '9', '20', '9', '30', '0', '0', 'ENDBLK', '0', 'ENDSEC',
  '0', 'SECTION', '2', 'ENTITIES',
  '0', 'LWPOLYLINE', '8', 'ROAD', '90', '3', '70', '1', '38', '12.5', '10', '0', '20', '0', '10', '10', '20', '0', '10', '10', '20', '5',
  '0', 'LINE', '8', 'GRID', '10', '1', '20', '2', '30', '3', '11', '4', '21', '5', '31', '6',
  '0', 'CIRCLE', '8', 'PIER', '10', '100', '20', '200', '30', '0', '40', '0.6',
  '0', 'ARC', '8', 'KERB', '10', '0', '20', '0', '30', '0', '40', '10', '50', '0', '51', '90',
  '0', 'TEXT', '8', 'NOTES', '10', '7', '20', '8', '30', '0', '40', '1', '1', 'Abutment A1',
  '0', 'MTEXT', '8', 'NOTES', '10', '1', '20', '1', '30', '0', '1', '{\\fArial;Pier\\PP2}',
  '0', 'INSERT', '8', 'PILES', '2', 'PILE', '10', '50', '20', '60', '30', '0',
  '0', 'HATCH', '8', 'X',
  '0', 'ENDSEC', '0', 'EOF', '');
const d = cadParseDxf(sample);
assert.equal(d.units, 6);
assert.equal(d.skipped.HATCH, 1);
const lw = d.entities.find((e) => e.layer === 'ROAD');
assert.equal(lw.closed, true);
assert.deepEqual(lw.pts[2], [10, 5, 12.5]);
assert.deepEqual(d.entities.find((e) => e.layer === 'GRID').pts, [[1, 2, 3], [4, 5, 6]]);
const pier = d.entities.find((e) => e.layer === 'PIER');
assert.deepEqual(pier.centre, [100, 200, 0]);
assert.ok(Math.abs(Math.hypot(pier.pts[5][0] - 100, pier.pts[5][1] - 200) - 0.6) < 1e-9);
const arc = d.entities.find((e) => e.layer === 'KERB');
assert.ok(Math.abs(arc.pts[0][0] - 10) < 1e-9 && Math.abs(arc.pts.at(-1)[1] - 10) < 1e-9);
assert.equal(d.entities.find((e) => e.text === 'Abutment A1').pts[0][0], 7);
assert.equal(d.entities.find((e) => e.layer === 'NOTES' && e.text !== 'Abutment A1').text, 'Pier P2');
assert.equal(d.entities.find((e) => e.layer === 'PILES').text, 'PILE');
assert.ok(!d.entities.some((e) => e.pts[0][0] === 9), 'block contents are not entities');

// stake targets
const t = cadTargets(d, false);
assert.ok(t.some((x) => x.label.startsWith('Abutment A1')));
assert.ok(t.some((x) => x.label === 'Centre · PIER' && x.e === 100));
assert.ok(cadTargets(d, true).length > t.length);
assert.deepEqual(cadTargets(null, true), []);

// files that are not ASCII DXF
assert.throws(() => cadParseDxf('AutoCAD Binary DXF\r\n\x1a\x00'), /Binary DXF/);
assert.throws(() => cadParseDxf('AC1032\x00\x00'), /DWG/);
assert.throws(() => cadParseDxf('id,e,n\nP1,1,2\nP2,3,4\nP3,5,6\n'), /Not a DXF/);
assert.throws(() => cadParseDxf(g('0', 'SECTION', '2', 'ENTITIES', '0', 'ENDSEC', '0', 'EOF')), /No points/);
assert.throws(() => cadParseDxf(sample, 5), /more than 5 points/);

// text export: PNEZD with commas and a header, PENZ with spaces and no header, quoting
const csv = cadText(pts.slice(0, 2), ['P', 'N', 'E', 'Z', 'D']);
assert.equal(csv, 'Point,Northing,Easting,Elevation,Code\r\nP001,3500000.000,500000.000,210.100,CL\r\nP002,3500020.000,500000.000,210.400,EP-L\r\n');
assert.equal(cadText(pts.slice(0, 1), ['P', 'E', 'N', 'Z'], { sep: ' ', header: false, decimals: 4 }), 'P001 500000.0000 3500000.0000 210.1000\r\n');
assert.equal(cadText([{ id: 'A', code: 'edge, "left"' }], ['P', 'D'], { header: false }), 'A,"edge, ""left"""\r\n');
assert.equal(cadText([{ id: 'A', code: 'road edge' }], ['P', 'D'], { sep: '\t', header: false }), 'A\troad_edge\r\n');
assert.throws(() => cadText(pts, []));

console.log('Feature line, DXF and text export tests passed.');
