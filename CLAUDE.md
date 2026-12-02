# MetroFriend — agent instructions

Android app (Kotlin, Jetpack Compose, Material 3). POC for MetroFriend, an app that helps people navigate the Hyderabad Metro. It will ship on Google Play.

## Stack
- UI: Jetpack Compose + Material 3. Light/dark/system theme via `ThemeRepository`.
- Auth: none. The app has no sign-in.
- Data: preset routes are stored on the phone (`LocalPresetRouteRepository`). There is no backend.
- DI: manual, in `App.kt`. No Hilt unless asked.
- Versions: `gradle/libs.versions.toml` only. Never hardcode versions in build files.

## Rules
- The UI talks to data only through interfaces in `data/` (e.g. `PresetRouteRepository`). This keeps a later move to a backend cheap.
- Keep `applicationId` = `com.sreekar.metrofriend`. Never change it after the first Play upload.
- Never commit keystores or service-account JSON.
- `compileSdk` is 37.2 (latest AndroidX needs it); `targetSdk` must meet Google Play's current requirement (36 as of Aug 2026).
- Location features (later): request location only when the user first uses a feature that needs it, never at install. Ask for background location only if a feature cannot work without it.

## Workflow
1. Work and commit directly on `main`. This is a solo project: do not create branches or PRs unless asked.
2. Before finishing, run: `./gradlew lintDebug testDebugUnitTest assembleDebug` and fix failures.
3. Verify on the device (T3 Code device panel or adb):
   - Install: `./gradlew installDebug` (debug app id is `com.sreekar.metrofriend.debug`)
   - Launch: `adb shell monkey -p com.sreekar.metrofriend.debug 1`
   - Screenshot and check the UI you changed.
   - After every install, check `adb logcat -d -s AndroidRuntime:E` for crashes.
4. Commit on `main`. When the repo has a GitHub remote, each push to `main` runs CI (`ci.yml`) and `release.yml` ships a build to Play internal testing.
