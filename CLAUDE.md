# Location Tracker — agent instructions

Android app (Kotlin, Jetpack Compose, Material 3). POC that will grow into a location-based reminders app on Google Play.

## Stack
- UI: Jetpack Compose + Material 3. Light/dark/system theme via `ThemeRepository`.
- Auth: Credential Manager "Sign in with Google" -> Firebase Auth (`data/AuthRepository.kt`).
- Data: Firestore at `users/{uid}/items/{id}`, rules in `firestore.rules`.
- DI: manual, in `App.kt`. No Hilt unless asked.
- Versions: `gradle/libs.versions.toml` only. Never hardcode versions in build files.

## Rules
- The UI talks to data only through interfaces in `data/` (e.g. `ItemRepository`). Never import Firebase classes in `ui/`. This keeps a later move off Firebase cheap.
- Keep `applicationId` = `com.sreekar.locationtracker`. Never change it after the first Play upload.
- Never commit `app/google-services.json`, keystores, or service-account JSON.
- `compileSdk` is 37.2 (latest AndroidX needs it); `targetSdk` must meet Google Play's current requirement (36 as of Aug 2026).
- Location work (later): use the Geofencing API. Request background location only when the user creates their first location reminder, never at install.
- If you change `firestore.rules`, say so in the PR description: rules are deployed by hand.

## Workflow
1. Work on a branch, never directly on `main`.
2. Before finishing, run: `./gradlew lintDebug testDebugUnitTest assembleDebug` and fix failures.
3. Verify on the device (T3 Code device panel or adb):
   - Install: `./gradlew installDebug` (debug app id is `com.sreekar.locationtracker.debug`)
   - Launch: `adb shell monkey -p com.sreekar.locationtracker.debug 1`
   - Screenshot and check the UI you changed.
   - After every install, check `adb logcat -d -s AndroidRuntime:E` for crashes.
4. Open a PR. CI (`.github/workflows/ci.yml`) must be green. Merging to `main` ships to Play internal testing automatically.
