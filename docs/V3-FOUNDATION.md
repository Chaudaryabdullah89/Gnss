# SurveyX GNSS Pro 3.0 — Phase 1
Native Kotlin / Compose application in the v3 module. Existing app module and main branch retain V2. Separate application ID com.surveyx.gnss.v3 permits side-by-side testing. Minimum Android 10; compile/target API 35. Debug signing only.
## Scope
Theme and navigation shell, persisted appearance preference via DataStore, view model, explicit no-fix domain model, unit tests and Compose smoke tests. No fake live values. Hardware, project database, real maps and surveying actions are intentionally unavailable until their own milestones. Phase 2 expands the UI design system; Phase 3 introduces Room; Phase 4 integrates location.
## Build
JDK 17, Android SDK 35, Gradle 8.9. Run gradle :v3:testDebugUnitTest :v3:assembleDebug :v3:assembleDebugAndroidTest. CI runs on develop-v3. Emulator/device smoke tests require connectedDebugAndroidTest on a device. Verify launch, navigation, theme persistence, system bar contrast and font scaling before declaring phase complete.
## Release
Do not publish as stable. Debug signing keys are not guaranteed to persist between cloud builds. No production signing key or secrets are committed.
