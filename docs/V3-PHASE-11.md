# Phase 11 — QA review and release gates
Static review and targeted fixes: receiver disconnect on lifecycle stop, denied permission feedback, duplicate receiver epoch suppression, GST age checks, coordinate bounds/CRS validation, duplicate observation guard across restarts, stale point edit guards, local file validation before writing, interrupted file detection, clearer workspace labels, imported height caution, backup roundtrip instrumentation tests. Android manifest blocks platform cleartext HTTP; raw TCP sockets and optional unauthenticated NTRIP remain explicit exceptions to this policy. No automatic GitHub build triggered.

## Required final gates
- Compile :v3:testDebugUnitTest :v3:assembleDebug :v3:assembleDebugAndroidTest and run lint.
- Resolve compiler/lint errors and examine unit test XML; compiling instrumentation tests is not running them.
- Install on Android 10 and recent Android; run connectedDebugAndroidTest; manually test theme, font scale, rotation, back navigation, permission denial and process recreation.
- Collect and restore points offline; verify deleted points, file interruption and imports; roundtrip exports in target CAD/GIS software.
- Validate UTM against independent reference vectors; check COGO, volumes and contour results against known datasets.
- Verify GNSS and external receiver on physical hardware, accuracy and correction loss, repeated epochs, disconnect, NTRIP TLS and opt-in location sharing.
- Verify report layout and memory/performance with large projects.
- Confirm no automatic workflow runs. Do not label a debug APK as production or publish stable until acceptance gates pass.

## Deferred scope
BLE/USB, auto reconnect, background recording, map imagery, automatic TIN, CAD curves/DWG, permanent geometries, geoid/vertical datum transformation and additional exchange formats. No backend or database. Static review is not a complete build or field validation.
