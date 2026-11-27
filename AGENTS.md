# MetroDost — agent instructions

Android app (Kotlin, Jetpack Compose, Material 3). POC for MetroDost, an app that helps people navigate the Hyderabad Metro. It will ship on Google Play.

## Stack
- UI: Jetpack Compose + Material 3. Light/dark/system theme via `ThemeRepository`.
- Auth: Credential Manager "Sign in with Google" -> Firebase Auth (`data/AuthRepository.kt`).
- Data: preset routes are stored on the phone (`LocalPresetRouteRepository`). Firestore and `firestore.rules` are set up but not used yet.
- DI: manual, in `App.kt`. No Hilt unless asked.
- Versions: `gradle/libs.versions.toml` only. Never hardcode versions in build files.

## Rules
- The UI talks to data only through interfaces in `data/` (e.g. `PresetRouteRepository`). Never import Firebase classes in `ui/`. This keeps a later move off Firebase cheap.
- Keep `applicationId` = `com.sreekar.metrodost`. Never change it after the first Play upload.
- Never commit `app/google-services.json`, keystores, or service-account JSON.
- `compileSdk` is 37.2 (latest AndroidX needs it); `targetSdk` must meet Google Play's current requirement (36 as of Aug 2026).
- Location features (later): request location only when the user first uses a feature that needs it, never at install. Ask for background location only if a feature cannot work without it.
- If you change `firestore.rules`, say so in the PR description: rules are deployed by hand.

## Workflow
1. Work on a branch, never directly on `main`.
2. Before finishing, run: `./gradlew lintDebug testDebugUnitTest assembleDebug` and fix failures.
3. Verify on the device (T3 Code device panel or adb):
   - Install: `./gradlew installDebug` (debug app id is `com.sreekar.metrodost.debug`)
   - Launch: `adb shell monkey -p com.sreekar.metrodost.debug 1`
   - Screenshot and check the UI you changed.
   - After every install, check `adb logcat -d -s AndroidRuntime:E` for crashes.
4. Open a PR. CI (`.github/workflows/ci.yml`) must be green. Merging to `main` ships to Play internal testing automatically.
