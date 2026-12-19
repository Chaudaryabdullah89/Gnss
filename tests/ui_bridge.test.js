// Browser test of the app with a fake Android bridge (needs Playwright and Chromium: `node tests/ui_bridge.test.js`).
// Checks: the first position chooses the zone, a zone picked by hand is kept and explained, satellites from the phone and
// from a receiver, exports saved straight to the phone, road buttons, and every item of the survey feature list.
let chromium; try { ({ chromium } = require('playwright')); } catch { ({ chromium } = require('/opt/node22/lib/node_modules/playwright')); }
const http = require('node:http'), fs = require('node:fs'), path = require('node:path');
const root = path.join(__dirname, '../app/src/main/assets');
const server = http.createServer((q, r) => { const f = path.join(root, q.url.split('?')[0] === '/' ? 'index.html' : q.url.split('?')[0]); fs.readFile(f, (e, d) => { if (e) { r.writeHead(404); r.end(); } else { r.writeHead(200, { 'content-type': f.endsWith('.html') ? 'text/html' : 'text/javascript' }); r.end(d); } }); });
const R = {}; const fail = [];
const ok = (c, m) => { R[m] = !!c; if (!c) fail.push(m); };
const nm = (b) => { let x = 0; for (const c of b) x ^= c.charCodeAt(0); return `$${b}*${x.toString(16).toUpperCase().padStart(2, '0')}`; };
(async () => {
  await new Promise((res) => server.listen(0, '127.0.0.1', res)); const URL = `http://127.0.0.1:${server.address().port}/index.html`;
  const b = await chromium.launch();
  const ctx = await b.newContext({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2 });
  const p = await ctx.newPage(); const errs = [];
  p.on('pageerror', e => errs.push('pageerror: ' + e.message)); p.on('console', m => m.type() === 'error' && errs.push('console: ' + m.text()));
  p.on('dialog', d => d.accept());
  await p.addInitScript(() => {
    window.__calls = [];
    window.Android = {
      startPhone() { window.__calls.push(['startPhone']); },
      stopPhone() { window.__calls.push(['stopPhone']); },
      listPaired() {}, connectReceiver() {}, disconnectReceiver() {}, startNtrip() {}, stopNtrip() {},
      saveFile(n, m, t) { window.__calls.push(['saveFile', n, m, t.length]); },
      saveToDevice(n, m, t, s) { window.__calls.push(['saveToDevice', n, m, t, s]); setTimeout(() => window.fileStatus && window.fileStatus('Saved: Downloads › SurveyX › ' + n), 20); },
      openFile() {}, openUrl() {},
    };
  });
  await p.goto(URL); await p.waitForTimeout(600);
  const T = (id) => p.$eval('#' + id, e => e.textContent);
  // 1. nothing yet: a reason, not a silent dash
  ok((await T('whyNo')).includes('Start phone GPS'), 'no fix: header says what to do');
  ok((await T('zoneTxt')) === 'UTM 43N', 'default zone chip shows');
  // start GPS: phone fix in Nigeria, UTM zone 33N, default zone is 43
  await p.click('#start'); await p.waitForTimeout(100);
  ok((await p.evaluate(() => __calls.some(c => c[0] === 'startPhone'))), 'start phone GPS calls the bridge');
  const sats = [
    { c: 1, id: 5, cn0: 41, el: 60, az: 40, u: true }, { c: 1, id: 12, cn0: 33, el: 25, az: 200, u: true }, { c: 1, id: 20, cn0: 0, el: 10, az: 300, u: false },
    { c: 3, id: 7, cn0: 28, el: 45, az: 120, u: true }, { c: 6, id: 3, cn0: 38, el: 70, az: 310, u: true }, { c: 5, id: 11, cn0: 24, el: 15, az: 80, u: false }];
  await p.evaluate(s => window.satStatus(s), sats);
  ok((await T('satTxt')) === '4/6', 'satellite chip shows used/in view: ' + await T('satTxt'));
  await p.evaluate(() => window.phoneFix({ lat: 9.07, lon: 12.4, alt: 412.5, acc: 4.2, time: Date.now() - 40000 /* the phone clock is 40 s out */, quality: 1, source: 'phone', heightRef: 'phone ellipsoidal' }));
  await p.waitForTimeout(150);
  ok((await T('zoneTxt')) === 'UTM 33N', 'zone chosen from the first position: ' + await T('zoneTxt'));
  const E = await T('e'), N = await T('n'), Z = await T('z');
  ok(/^\d{6}\.\d{3}$/.test(E) && /^\d{6,7}\.\d{3}$/.test(N) && Z === '412.500', `easting/northing/level show: ${E} ${N} ${Z}`);
  ok((await T('whyNo')) === '', 'no warning when coordinates show');
  // 2. a zone chosen by hand is respected, and a clear reason shows when it cannot work
  await p.click('#zoneBtn'); await p.waitForTimeout(100);
  ok(await p.isVisible('#zoneSheet'), 'zone sheet opens');
  await p.click('#zoneQuick button:has-text("31N")'); await p.waitForTimeout(150);
  ok((await T('zoneTxt')) === 'UTM 31N', 'zone 31N chosen');
  await p.click('#zoneDone');
  await p.evaluate(() => window.phoneFix({ lat: 9.07, lon: 12.4, alt: 412.5, acc: 4.2, time: Date.now(), quality: 1, source: 'phone', heightRef: 'phone ellipsoidal' }));
  await p.waitForTimeout(150);
  ok((await T('e')) === '—', 'outside the chosen zone: no coordinates');
  ok((await T('whyNo')).includes('zone 33N') && (await T('whyNo')).includes('31N'), 'and the header says why: ' + await T('whyNo'));
  ok(await p.$eval('#zoneBtn', e => e.classList.contains('warn')), 'zone chip turns amber');
  await p.click('#zoneBtn'); await p.click('#zoneMine'); await p.waitForTimeout(150); await p.click('#zoneDone');
  ok((await T('zoneTxt')) === 'UTM 33N' && /^\d{6}\.\d{3}$/.test(await T('e')), 'use my position: back to 33N with coordinates');
  // pick 33 from the list, then 31S through the selects
  await p.click('#zoneBtn'); await p.selectOption('#zoneSel', '31'); await p.selectOption('#hemSel', 'S'); await p.waitForTimeout(100);
  ok((await T('zoneTxt')) === 'UTM 31S', 'any zone and hemisphere from the lists'); await p.click('#zoneMine'); await p.click('#zoneDone');
  // 3. record points on the road buttons
  await p.click('[data-go="collect"]');
  await p.click('#roadBtns button:has-text("Centreline")');
  ok((await p.inputValue('#code')) === 'CL', 'road button sets the CL code');
  ok(await p.$eval('#roadBtns button', e => e.getAttribute('aria-pressed') === 'true'), 'road button shows pressed');
  for (let i = 0; i < 3; i++) {
    await p.evaluate((i) => window.phoneFix({ lat: 9.07 + i * 1e-4, lon: 12.4 + i * 1e-4, alt: 412.5 + i * .1, acc: 3, time: Date.now() + i, quality: 1, source: 'phone', heightRef: 'phone ellipsoidal' }), i);
    await p.click('#record'); await p.waitForTimeout(60);
  }
  await p.click('#roadBtns button:has-text("Left edge")'); await p.evaluate(() => window.phoneFix({ lat: 9.0702, lon: 12.4003, alt: 413, acc: 3, time: Date.now() + 99, quality: 1, source: 'phone', heightRef: 'phone ellipsoidal' })); await p.click('#record');
  ok((await T('count')).startsWith('4'), 'four points recorded: ' + await T('count'));
  // 4. satellites screen
  await p.click('[data-go="more"]'); await p.click('[data-view="sats"]'); await p.waitForTimeout(150);
  ok((await T('sUsed')) === '4' && (await T('sView')) === '6', 'satellite screen counts');
  ok((await p.$$eval('#skyplot circle', e => e.length)) >= 3 + 6, 'sky plot draws rings and every satellite');
  ok((await p.$$eval('#satRows tr', e => e.length)) === 6 && (await p.$$eval('#satBars .sbar', e => e.length)) === 6, 'signal bars and table list all six');
  ok((await T('satCons')).includes('GPS 2/3') && (await T('satCons')).includes('Galileo 1/1'), 'constellation counts: ' + await T('satCons'));
  // live update while open
  await p.evaluate(() => window.satStatus([{ c: 1, id: 5, cn0: 45, el: 60, az: 40, u: true }]));
  ok((await T('sView')) === '1', 'satellite screen updates live');
  // 5. exports go straight to the phone
  await p.click('[data-viewpane="sats"] [data-back]'); await p.click('[data-go="points"]'); await p.click('[data-sub-btn="export"]');
  ok((await p.inputValue('#exportMode')) === 'device', 'export defaults to saving on the phone');
  await p.evaluate(() => (window.__calls.length = 0));
  for (const id of ['csv', 'xyz', 'geojson', 'kml', 'landxml', 'dxfQ', 'txtQ', 'backup']) { await p.click('#' + id); await p.waitForTimeout(60); }
  const calls = await p.evaluate(() => __calls);
  const sv = (n) => calls.find(c => c[0] === 'saveToDevice' && c[1].endsWith(n));
  for (const ext of ['.csv', '.xyz', '.geojson', '.kml', '.xml', '.dxf', '.txt', '.json']) ok(sv(ext), 'saved straight to the phone: ' + ext);
  ok(!calls.some(c => c[0] === 'saveFile'), 'no save dialog is opened');
  ok(sv('.kml')?.[3].includes('<Placemark>') && sv('.geojson')?.[3].includes('FeatureCollection') && sv('.xml')?.[3].includes('<CgPoint '), 'new formats have content');
  ok(JSON.parse(sv('.geojson')[3]).features.some(f => f.geometry.type === 'LineString'), 'GeoJSON carries the CL feature line');
  ok((await T('exportSay')).startsWith('Saved: Downloads'), 'a saved message with the folder: ' + await T('exportSay'));
  await p.selectOption('#exportMode', 'share'); await p.evaluate(() => (window.__calls.length = 0)); await p.click('#kml'); await p.waitForTimeout(50);
  ok((await p.evaluate(() => __calls.find(c => c[0] === 'saveToDevice')))[4] === true, 'share mode asks Android to share');
  await p.selectOption('#exportMode', 'picker'); await p.evaluate(() => (window.__calls.length = 0)); await p.click('#kml'); await p.waitForTimeout(50);
  ok(await p.evaluate(() => __calls.some(c => c[0] === 'saveFile') && !__calls.some(c => c[0] === 'saveToDevice')), 'picker mode uses the save dialog');
  await p.selectOption('#exportMode', 'device');
  // 6. every feature in the list opens something
  await p.click('[data-go="more"]'); await p.click('[data-view="features"]');
  const n = await p.$$eval('#moreMenu ~ [data-viewpane="features"] .feat', e => e.length); ok(n === 18, 'feature list has 18 rows: ' + n);
  const want = { 1: '#zoneSheet', 4: '[data-sub="road:sections"]', 5: '[data-sub="road:align"]', 6: '#drawingBox', 7: '#csv', 8: '#csv', 11: '[data-sub="road:long"]', 12: '[data-sub="road:sections"]', 13: '[data-sub="stake:add"]', 14: '[data-sub="stake:add"]', 15: '[data-sub="stake:add"]', 16: '[data-sub="road:checks"]', 17: '[data-sub="road:sections"]', 18: '[data-sub="stake:asbuilt"]', 2: '#record', 3: '#roadBtns', 9: '#roadBtns', 10: '#roadBtns' };
  for (const k of Object.keys(want)) {
    await p.click('[data-go="more"]'); await p.evaluate(() => window.surveyxGoto('more:features'));
    await p.locator('[data-viewpane="features"] .feat').nth(+k - 1).click(); await p.waitForTimeout(80);
    ok(await p.isVisible(want[k]), `feature ${k} opens ${want[k]}`);
    if (k === '1') await p.click('#zoneDone');
  }
  // 7. a receiver instead of the phone: NMEA position, satellites and DOP
  await p.evaluate(() => window.surveyxGoto('collect')); await p.click('#stop');
  await p.evaluate(() => window.receiverStatus('Connected'));
  const lines = [nm('GPGSV,2,1,06,05,45,120,40,07,60,250,38,09,15,010,25,13,80,300,44'), nm('GPGSV,2,2,06,21,30,040,35,28,10,200,18'), nm('GNGSA,A,3,05,07,13,21,,,,,,,,,1.8,0.9,1.5,1'),
    nm('GNGGA,123519.00,0904.2000,N,01224.0000,E,4,16,0.6,412.500,M,30.0,M,1.0,0000')];
  for (const l of lines) await p.evaluate(l => window.receiverLine(l), l);
  await p.waitForTimeout(100);
  ok((await T('fix')) === 'RTK FIX', 'receiver RTK fix shows: ' + await T('fix'));
  ok((await T('satTxt')) === '4/6', 'receiver satellites in the header: ' + await T('satTxt'));
  ok(/^\d{6}\.\d{3}$/.test(await T('e')), 'receiver coordinates show');
  ok(errs.length === 0, 'no script errors: ' + errs.join(' | '));
  console.log(JSON.stringify(R, null, 1)); console.log('FAILED:', fail.length, fail);
  await b.close(); server.close(); process.exit(fail.length ? 1 : 0);
})();
