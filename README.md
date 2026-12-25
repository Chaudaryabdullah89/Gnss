# SurveyX GNSS Pro 2.0 - engineering preview

Android 10+ project, package com.surveyx.gnss. Rebuilt from the supplied HTML prototype. This source is not an APK, and no Android SDK was available in the preparation environment, so Android compilation, installation and real-device hardware tests remain outstanding. Do not use for construction setout or acceptance surveys without validation against independent control.

## Build an APK in the cloud (no desktop required)
1. Extract this ZIP on your phone. Create a private GitHub repository and upload the contents (not the containing folder). The root must contain `settings.gradle`, `build.gradle`, `app/`, `tests/` and `.github/workflows/build-apk.yml`. Hidden `.github` must be included; create its workflow file manually in GitHub if necessary.
2. In GitHub, open Actions > Build SurveyX Android APK > Run workflow (or push to main/master to trigger the build). Actions must be enabled. If no workflow is visible, check that the workflow file is committed to the default branch.
3. When a build succeeds, open its run > Artifacts > SurveyX-GNSS-Pro-debug-APK. Download the artifact, extract the included `app-debug.apk`, and install on Android after permitting installation from the trusted file manager/browser. The APK is a debug build, not a production-signed release. Never share credentials or private survey data in the repository.

Local build: JDK 17, Gradle 8.9, Android SDK platform 35 and build-tools 35.0.0; run `gradle :app:assembleDebug`. Output: `app/build/outputs/apk/debug/app-debug.apk`. Use a managed release keystore for a production release.

## Releasing (signed APK and automatic updates)
One-time: make the release key and give it to GitHub as secrets. **Keep the .jks file and its password safe: without them no later version can update the app on phones.**
```
keytool -genkeypair -v -keystore surveyx-gnss-release.jks -alias surveyx -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=SurveyX Digital"
gh secret set SURVEYX_KEYSTORE_BASE64 --repo Chaudaryabdullah89/Gnss --body "$(base64 -i surveyx-gnss-release.jks)"
gh secret set SURVEYX_KEYSTORE_PASSWORD --repo Chaudaryabdullah89/Gnss   # the keystore password
gh secret set SURVEYX_KEY_PASSWORD --repo Chaudaryabdullah89/Gnss        # the same password
gh secret set SURVEYX_KEY_ALIAS --repo Chaudaryabdullah89/Gnss --body surveyx
```
Each release: raise `versionCode` and `versionName` in `app/build.gradle`, add a `## <version>: ...` section here (it becomes the release notes), merge, then push the tag `v<versionName>` (for example `v2.9.1`). `.github/workflows/release-apk.yml` builds the signed APK and publishes it with `latest.json`; phones offer the update within a day.

## What is implemented
- Native Android GPS in the foreground; browser GPS in the browser edition (requires a secure origin and location permission).
- WGS84 UTM north/south conversion; set the correct zone for each project. Defaults to 43N as a starting point for the user in central Punjab, Pakistan. No local datum/geoid/grid-to-ground conversion.
- Point IDs/codes, project separation, local WebView storage, CSV/XYZ exports and JSON backup/restore, coordinate-scaled north-up plot, imports of supported CSV/JSON records, accuracy gates and stale/duplicate observation prevention.
- Distance, grid bearing, simple polygon area and grid stakeout offsets. XYZ requires known and matching height references. Receiver antenna correction assumes uncorrected antenna elevation; set to 0 if the receiver already reports ground elevation. Never mix vertical datums.
- Android Bluetooth Classic SPP paired-device connection with checksum-validated GGA/GST parsing. RTK status comes from receiver GGA quality 4/5; no fabricated RTK, and no invented accuracy from HDOP. GST horizontal standard-deviation magnitude is not the same confidence measure as Android's reported horizontal accuracy. Confirm receiver output conventions.
- Basic NTRIP v1 TCP/TLS client supporting ICY 200 OK and unchunked HTTP 200, forwarding raw correction bytes to the connected receiver and transmitting fresh GGA when available. TLS verifies hostname; plain TCP explicitly warns of unencrypted credentials. Caster credentials are not persisted. No NTRIP v2 chunked decoding, source-table browsing or automatic reconnect.

## 2.10.3: update check on every start; imagery everywhere
- The app now checks for a new release each time it is opened or brought back to the screen (at most once a minute), instead of once every 20 hours. A new version shows the "is ready" bar straight away.
- Satellite imagery no longer shows Esri's grey "Map data not yet available" tiles. Where Esri has no picture at the closest zoom (much of rural Pakistan, deserts), the app enlarges the matching part of the next less detailed picture, up to 5 levels up, and keeps it on the phone. Grey tiles saved by 2.9.0 to 2.10.2 are thrown away and fetched again.

## 2.10.2: free satellite imagery
- Map › 🛰 now uses Esri's free public World Imagery service: no ArcGIS account or API key to type. The key field is gone; a key saved earlier is no longer used.
- Pictures are still kept on the phone and shown offline; the "Powered by Esri" credit stays on the plan.

## 2.10.1: sign-in on first start
- The first time the app opens, the Account sign-in page fills the screen. **Skip for now** goes to the app; it is not shown again after signing in or skipping (More › Account any time).

## 2.10.0: SurveyX account and automatic cloud save
- More › **Account**: sign in with your email and password, or create a free account, in the app itself (the website's `/api/auth/login`, `/register` and `/verify-email`, as the Windows programs use them). A new account confirms its email with the 6-digit code it is sent; admin and two-step codes go in the same box. **Forgot password?** emails a reset link. Accounts made with Google, which have no password, sign in with the browser instead (a code confirmed at surveyxdigital.com/link). The session token stays in the app's private storage; the page never sees it. The app then saves points, projects, roads, codes, CAD drawings, stake targets and settings to the account by itself, a few seconds after each change, whenever the phone is online. Offline, everything stays on the phone and is saved when it is back online.
- A new or reset phone: sign in and everything comes back. Two phones on one account: points recorded on both are combined and a point deleted on one is deleted on the other (`cloud.js`, tested in `tests/cloud.test.js`). Newer data from the other phone is loaded when the app opens, or with **Load** in the bar under the header.
- The ArcGIS key stays on the phone. The website keeps the last 5 saves of each account (`/api/gnss/cloud`, KML-WEBSITE- `lib/products/gnssCloud.ts`), up to 4 MB compressed.
- **Delete the cloud copy** removes it from the account and signs the phone out; the points on the phone stay.

## 2.9.1: automatic updates
- The app checks GitHub Releases each time it opens (and with More › About › Check for updates). When a newer version is out, a bar under the header says so; **Install** downloads it, checks its SHA-256 and opens Android's update screen (Android always asks you to confirm an app that is not from the Play Store). ✕ hides the bar for that version.
- Releases are signed with one SurveyX release key, so each version installs over the last one and keeps your points. **Copies installed from the test builds (Actions › Build SurveyX Android APK) are signed with a different key every time:** sign in under More › **Account** (2.10.0 and later) or save a backup (Map › Export & import › **Backup (JSON)**), uninstall once, install 2.9.1 from Releases, and bring the backup back with **Import**. After that, updates install over it.

## 2.9.0: satellite imagery under the map
- **🛰 button** on the Map plan (and Map › Satellite imagery): an Esri World Imagery photo under the points, lines, drawing and road, placed in the project's own coordinates (UTM, custom TM and the site calibration), north up. The zoom follows the plan: about 0.25 m per pixel close in.
- (2.10.2: no key needed any more.) Credit "Powered by Esri · Esri, Maxar, Earthstar Geographics" shows on the plan.
- **Works offline:** every picture downloaded is kept in the app's files and shown again without internet. Map › Satellite imagery shows how much is kept and deletes it.
- The WebView still loads nothing from the network: the app fetches the pictures (MainActivity `tile`) and hands them to the page. In the browser edition the page loads them itself.
- Imagery is for orientation, never for measuring: it can be a metre or more out.
- Tile maths in `app/src/main/assets/imagery.js` (copied into index.html by `python3 tools/sync-blocks.py`); `node tests/imagery.test.js`.

## 2.8.1: the header no longer hides under the status bar
- On Android 15 and on phones that draw apps edge to edge, the top bar (project, fix and **± accuracy** at the top right) was drawn under the status bar and camera, so the accuracy could not be seen. 2.8.0 padded the WebView, which a WebView ignores when it draws the page; the WebView now sits in a frame and the frame is padded by the status bar, cut-out and navigation bar.

## 2.8.0: zone, coordinates, satellites and saving files
- **Why Easting, Northing and Level could stay blank:** the app started in UTM zone 43N and refused to work out a position that is not inside the zone shown, with the reason only on the Survey tab. Anywhere else (for example zones 31, 32 or 33) the three boxes showed "—". Now the first position sets the zone (unless you chose one yourself), and the header always says what is missing or wrong.
- **Zone button** at the top (for example `UTM 33N ▾`): quick 31N / 32N / 33N, any zone 1–60, N or S, and "Use the zone of my position". It turns amber when your position is not in the zone shown, and says which zone you are in. A zone you pick yourself is never changed by the app.
- Freshness of a position is now measured from when it arrived, so a phone with a wrong clock no longer makes every fix look old.
- **Satellites** (More › Satellites, and the `4/6 satellites` button at the top): sky plot, signal strength per satellite, counts per constellation (GPS, GLONASS, Galileo, BeiDou, QZSS, NavIC, SBAS), used in the fix. Phone: Android's GnssStatus (works before a fix). Receiver: NMEA GSV and GSA, with HDOP.
- **Saving files:** exports save straight to Downloads › SurveyX on the phone, with no dialog and no permission (Android 10+, MediaStore). Choose "Choose where each time" for the system save dialog or "Share to another app" in Map › Export & import.
- New exports: GeoJSON, KML (Google Earth) and LandXML 1.2 points; DXF and TXT are now in the main export list.
- **Road survey** buttons on the Survey tab (Centreline, Left/Right edge, Left/Right shoulder) and a **Survey features** list (More) that links the 18 survey tasks to their screens.
- Pure code in `app/src/main/assets/sat.js` and `geo.js` (marked blocks copied into index.html by `python3 tools/sync-blocks.py`); `node tests/satgeo.test.js`.

## 2.7.0: a new, simpler app
- Five tabs: Survey, Map, Road, Stake, More (Receiver and Setup moved under More).
- A slim status bar: project (tap to switch), fix and accuracy (tap for the receiver), easting/northing/level (tap for satellites, HDOP, lat/long), and the chainage line.
- Survey: start GPS, big code buttons, the open line, and a Record button that stays in reach above the tabs.
- Map: a plan that fills the screen (its drawing follows the box's shape), with Points, Export & import and CAD drawing as sub-screens.
- Road and Stake: their parts as sub-screens (Alignment, Levels, Template, Long section, Sections, Checks; What to stake, Add targets, As-built) instead of one long page.
- More: a menu of Receiver and RTK, Coordinate system, Site calibration, Codes, Project, Distance/bearing/area, Community, About.
- New look: larger text and touch targets, high contrast for sunlight, dark mode; what was open comes back next time.

## 2.6.0: setting out and as-built
- Stakeout card: target name, a north-up radar, and where to go: ahead/back and left/right along the road (when an alignment is set), forward/right along a line, or north/east; turns green "On the point ✓" within the position tolerance; design level with cut/fill.
- What to stake: a target list (per project and coordinate system) with next/previous and nearest; a chainage and offset on the road (with its design level); a point along a line between two targets or survey points at a distance and offset; typed coordinates or a point from the drawing.
- Targets from: typing, a design points file (Name, E, N, Z, code: comma, tab, semicolon or space), survey points, the drawing; a pier/column grid (rows along a bearing, columns to the right, PA1…); abutment or pier lines and culverts across the road at a chainage and skew (culvert ends, barrel corners, invert levels and grade).
- As-built: record at a target, checked for position and level against tolerances (mm), optional move to the next target; as-built CSV, XYZ and an HTML report. As-built, section and formation-check points get their own codes (AB, XS, FL) so they never join a feature line.
- Pure code in `app/src/main/assets/stake.js` (between `stake:start`/`stake:end`); `node tests/stake.test.js`.

## 2.5.0: cross sections, formation check and earthworks
- Road template: carriageway width and crossfall each side (one-way crossfall for superelevation), shoulder width and crossfall, pavement depth to formation, cut and fill side slopes (1 : n).
- Live design level at your offset (finished or formation) with cut/fill and a ✓ within the level tolerance; outside the formation it says so.
- Formation level check: record check points against finished or formation level; OK / High / Low within ±tolerance (mm); CSV report.
- Cross-section survey: section chainage with "go ahead/back" and offset, Record section point tags the point to the section, Next section; points near a multiple of the interval also count.
- Each section: catch points of the side slopes on the ground (red when the slope runs past the surveyed ground), cut and fill areas to formation, drawing with cut and fill shaded.
- Volumes by average end areas with running totals and net; exports: volumes CSV, sections CSV (ground, finished, formation), sections DXF (1:1, levels and offsets), and an earthworks report (HTML, printable as PDF) with the alignment, template, volumes, checks and every section drawn.
- Pure code in `app/src/main/assets/xsec.js` (between `xsec:start`/`xsec:end` in index.html); `node tests/xsec.test.js` checks areas against hand-worked polygons and a numerical integration.

## 2.4.0: road alignment and long section
- Road tab: horizontal alignment from an IP table (straights and circular curves, radius per IP) or from a DXF polyline (arcs from bulges kept); start chainage; warnings when curves overlap.
- Vertical alignment: VIPs with parabolic curve lengths; design level and grade at any chainage.
- Live chainage, offset (+ right / − left), ground and design level and cut/fill, on the Road tab and under the coordinates on every screen.
- Long section survey: interval, offset limit, next chainage with "go ahead/back, move left/right", Record moves on to the next chainage; chart of ground against design; table.
- Exports: long section CSV and DXF (datum, vertical exaggeration, chainage and level text), setting-out list CSV (every interval plus TC/CT, bearing, design level), alignment DXF (chainage ticks, curve labels); CH and OFF columns in the text export.
- Pure code in `app/src/main/assets/road.js` (copied into index.html between `road:start`/`road:end`; `python3 tools/sync-blocks.py` copies cad.js and road.js); `node tests/road.test.js`.

## 2.3.0: codes, feature lines and CAD
- Code list (Setup → Codes) with road codes by default: CL, EP-L/R, SH-L/R, drain, fence, building (lines) and TBM, ground shot, pole, tree (points). Add your own with an AutoCAD colour.
- Line codes join their points into feature lines in record order ("CL#1", "EP-L#2"). Collect shows the open line with End line and Close shape; the points table edits a point's code and line.
- Drawing export (DXF R12): a layer per code with its colour, 3D or 2D polylines, point, level and code labels with a chosen text height.
- Text export with chosen columns (PNEZD, PENZD, ENZ… or your own), comma/space/tab, header, decimals, .txt or .csv.
- DXF import (ASCII, up to 15 MB): points, lines, polylines, circles, arcs, text and blocks as a background with layer switches, and as stakeout targets (points, block insertions, text, circle centres, optionally line corners; "Nearest to me").
- The plan zooms (buttons, wheel, pinch), pans by dragging, fits everything, centres on you, and has a scale bar and legend.
- Pure code in `app/src/main/assets/cad.js`, copied into index.html between the `cad:start`/`cad:end` marks; `node tests/cad.test.js` checks both.

## Not implemented / not verified
BLE, USB OTG, background/foreground-service recording, GIS basemap, DWG and binary DXF, local CRS/geoid models, receiver-specific commands, production signing. The Android Java bridge and real Bluetooth/NTRIP transport are uncompiled and untested. Android stops GPS, receiver and correction recording on leaving the foreground, including opening a system file picker. Reconnect afterward. Export backups regularly; uninstalling or clearing app data removes local points.

## Tests
`node tests/survey.test.js` passed in preparation environment: UTM constraints, NMEA checksums and fix types, GST, distance/bearing, area, CSV parser. Six UTM test positions were independently compared to pyproj with errors below 0.001 m for the mathematical transform only (this says nothing about GNSS accuracy). `python tests/browser_smoke.py` requires Playwright and Chromium; browser navigation was blocked by the environment, so the smoke test could not run. Run browser/UI tests in an unrestricted test environment. Real acceptance test: known control points, correct datum and elevation, fixed/float transitions, stale fixes, accuracy gate, disconnect, correction transport, export/restore, and independent repeat observations.
