# SurveyX GNSS 3.0: native Android rebuild

The 2.x app (a web page inside an Android window) does the job, but it is hard to grow and cannot
run receivers and corrections in the background. 3.0 is rebuilt natively, keeps every 2.7 feature
and answer, and puts **ease of use first**: a surveyor who has never opened it should record a
point, stake a point and check a level without help.

## 1. Ease of use: the rules every screen follows

1. **Start from the task, not the menu.** The first screen (Home) shows what you can do next:
   *Continue survey · Stake next point · Check levels on the road · New project*. One tap starts it.
2. **Four tabs, never more:** Home, Survey, Map, Stake. Road work is a *mode* inside Survey
   (Points · Long section · Cross section · Formation check) and Stake (Point · Chainage · Line ·
   Structure), so nobody hunts for a Road tab. Settings sit behind one gear on Home.
3. **One main button per screen**, in a bottom action bar in the thumb's reach (like a chat app's
   message box): Record, Next point, Record as-built. Everything else is secondary.
4. **Two taps to any main action**, and Back always goes where you expect. The app reopens where
   you left it.
5. **Guided first start:** project name → coordinate system (suggested from your position) →
   phone GPS or receiver (with a pairing helper) → ready. Skippable, and repeatable from Settings.
6. **Plain words.** The status chip says *RTK FIX · 1.2 cm*; tap it and it explains in a sentence
   what that means and what to do if it drops. Each setting has a one-line explanation and a "?" .
7. **Mistakes are cheap:** Undo after recording, deleting or ending a line (a bar at the bottom for
   a few seconds); nothing is deleted without saying what.
8. **Find anything:** one search for points, targets, codes and settings.
9. **Made for the field:** 56 dp touch targets, one-handed use, a glove mode (bigger still),
   high contrast in sun, full dark mode, spoken directions and vibration when staking.
10. **Checked with people:** each phase ends with 5 timed tasks on a phone (record a coded point,
    stake a target, check a formation level, export a DXF, switch project). A task that needs help
    or more than a minute is redesigned before the phase is done.

## 2. Look and feel

Calm and simple, in the spirit of Claude's app (not a copy): a warm off-white background, one
accent colour, generous space, big readable numbers, few lines and boxes, rounded cards and bottom
sheets, gentle motion. Dark mode is designed, not inverted.

## 3. Technology

- **Kotlin + Jetpack Compose (Material 3, own theme)**, one activity, Navigation Compose.
- ViewModels with coroutines and Flow; Hilt; **Room** for jobs; DataStore for settings.
- Modules: `core-geo` (UTM/TM, EPSG systems via proj4j, EGM96/2008 geoid, least-squares
  calibration) · `core-road` (alignments with spirals, vertical curves, superelevation, template,
  sections, volumes, TIN/contours) · `core-stake` · `core-cad` (DXF, LandXML, KML) · `gnss` (phone
  location, Bluetooth Classic/LE, USB serial, NMEA, NTRIP v1/v2, foreground service) · `data` ·
  `feature-home/survey/map/stake/settings` · `app`.
- Map: MapLibre with offline areas; the survey drawn on top.
- Tests: the 2.7 maths suites (cad, road, xsec, stake, survey) ported to Kotlin with the same
  expected answers; Compose UI tests; screenshot tests (Roborazzi) that run on GitHub without a
  phone. GitHub Actions builds every phase.
- The existing `v3` alpha module is replaced; its useful screens and receiver code are carried over.
- The website copy (surveyxdigital.com/gnss/app) stays the 2.7 web app: native code cannot run in
  a browser.

## 4. Phases

| Phase | Delivers |
|---|---|
| R0 Foundation | Modules, design system (colours, type, buttons, cards, sheets, action bar, status chip), Home + four tabs, guided first start shell, Room schema, CI with screenshot tests |
| R1 Core maths | Coordinates (5,800+ EPSG), geoid, 3+ point calibration with residuals, road, sections, stake, DXF/LandXML, all ported tests passing |
| R2 GNSS engine | Phone GPS; Bluetooth Classic, LE and USB receivers; NTRIP v1/v2 with mountpoint list, correction age, auto reconnect; background service; plain-words status |
| R3 Survey and Map | Projects, codes and feature lines, record/average/auto, undo, offline basemap, photos and notes, imports and exports |
| R4 Road and earthworks | Alignments from IP table, DXF or LandXML (spirals), superelevation, template, long and cross sections, volumes, surfaces, contours, stockpiles |
| R5 Stake and as-built | Stake modes, spoken directions and vibration, all target sources, as-built checks, PDF reports |
| R6 Move over and release | Import 2.x backups, tablet layout, accessibility, speed, signed release (Play Store ready) |

Hardware (Bluetooth, USB, RTK) cannot be tested in the cloud: each phase ends with a check on a
real phone and receiver.

## Progress
- [x] R0 Foundation: modules, design system, Home + four tabs, guided first start, Room v1, settings, 27 tests and 15 screenshots, GitHub build (`gnss3/README.md`)
- [ ] R1 Core maths
- [ ] R2 GNSS engine
- [ ] R3 Survey and Map
- [ ] R4 Road and earthworks
- [ ] R5 Stake and as-built
- [ ] R6 Move over and release
