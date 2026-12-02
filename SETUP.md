# Setup

## Build and run

1. Install **Android Studio** (latest version). In SDK Manager, install the Android 16 (API 36) platform, SDK Platform-Tools, Android Emulator and Command-line Tools.
2. Open this folder in Android Studio once. Android Studio writes `local.properties`, which points to the SDK.
3. In Device Manager, create a virtual device (Pixel, API 36) with Google Play services.
4. Build, test and install:
   ```
   ./gradlew lintDebug testDebugUnitTest assembleDebug
   ./gradlew installDebug
   adb shell monkey -p com.sreekar.metrofriend.debug 1
   ```
5. After each install, check for crashes:
   ```
   adb logcat -d -s AndroidRuntime:E
   ```

## Test the station bubble on an emulator

The emulator has no real location. Use a test location provider:

```
adb shell appops set com.android.shell android:mock_location allow
adb shell cmd location providers add-test-provider gps
adb shell cmd location providers set-test-provider-enabled gps true
adb shell cmd location providers set-test-provider-location gps --location 17.435417,78.444669
```

The example location is Ameerpet station. When you are done:

```
adb shell cmd location providers remove-test-provider gps
adb shell appops set com.android.shell android:mock_location default
```

## Signed release build

A release build is signed only when these environment variables are set:

| Variable | Value |
|---|---|
| `UPLOAD_KEYSTORE_PATH` | path to the upload keystore (`.jks`) |
| `UPLOAD_KEY_ALIAS` | key alias |
| `UPLOAD_KEYSTORE_PASSWORD` | keystore password |
| `UPLOAD_KEY_PASSWORD` | key password |

```
./gradlew assembleRelease -PversionCode=12
```

The APK is `app/build/outputs/apk/release/app-release.apk`. Increase `versionCode` for each APK, so that it installs over the earlier one.

The version name that users see is `appVersion` in `gradle.properties`. Change the last number for fixes and the middle number for new features. Version 1.0.0 is the first Play production release. Never commit a keystore, a password or a Play service-account key. Remove the variables from the shell after the build.

## Continuous integration

- Each pull request and each push to `main` runs `ci.yml`: lint, unit tests and a debug APK.
- `release.yml` builds a signed bundle and uploads it to the Play **internal** track. It runs on a push to `main` only when the repository variable `PLAY_RELEASE` is `true`. Forks do not run it.

To turn on Play releases:
1. In the repository settings, create the environment `play`.
2. Add these secrets: `UPLOAD_KEYSTORE_BASE64` (the keystore as base64), `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`, `UPLOAD_KEY_PASSWORD` and `PLAY_SERVICE_ACCOUNT_JSON`.
3. Add the repository variable `PLAY_RELEASE` with the value `true`.

## Google Play Console

1. Create a developer account and complete the identity check.
2. Create the app. Opt in to **Play App Signing** and upload your own app signing key, so that Play builds and the APKs that you share can update each other.
3. Upload the first bundle by hand to **Internal testing**. The Play API cannot create the first release.
4. In Google Cloud, create a service account and a JSON key. In Play Console, Users and permissions, give the service account release permissions for this app.
5. Complete the privacy policy URL, Data safety, content rating, target audience and store listing.
6. A new personal account must run a **Closed testing** track with 12 or more testers for 14 days before it can apply for production.
