# Setup checklist

Do these once. After that, every merge to `main` ships to Play internal testing on its own.

## 1. This PC (Windows)
1. **Android Studio** (latest). In SDK Manager install: Android 16 (API 36) platform, SDK Platform-Tools, Android Emulator, Command-line Tools (latest).
2. In Device Manager, create a virtual device (Pixel, API 36). Edit it and set **Graphics: Hardware** so it uses your NVIDIA GPU.
3. **ffmpeg** for T3 Code's emulator video: `winget install Gyan.FFmpeg`, then restart T3 Code.
4. **T3 Code**: Settings -> Devices -> turn on **Agents can use devices**. Open a thread in `D:\location-tracker`, then **+ -> Device**.
5. Open this folder in Android Studio once so it writes `local.properties` (points at the SDK).

## 2. GitHub
1. Create a private repo and push this folder.
2. Settings -> Environments -> create `play`.
3. Add these repository secrets:

| Secret | Value |
|---|---|
| `UPLOAD_KEYSTORE_BASE64` | base64 of your upload keystore (below) |
| `UPLOAD_KEYSTORE_PASSWORD` | keystore password |
| `UPLOAD_KEY_ALIAS` | `upload` |
| `UPLOAD_KEY_PASSWORD` | key password |
| `PLAY_SERVICE_ACCOUNT_JSON` | full contents of the Play service-account key |

The keystore is `D:\keys\metrodost-upload.jks` (alias `upload`). Its password is in `D:\keys\metrodost-upload.properties`. Keep a backup of both files outside this PC, for example in a password manager. Without them you cannot release updates that install over earlier versions.

Copy the keystore as base64 for the `UPLOAD_KEYSTORE_BASE64` secret:
```
[Convert]::ToBase64String([IO.File]::ReadAllBytes("D:\keys\metrodost-upload.jks")) | Set-Clipboard
```

## Signed APK to share
Build a release APK signed with the keystore (PowerShell, from `D:\location-tracker`):
```
$p = ConvertFrom-StringData (Get-Content -Raw D:\keys\metrodost-upload.properties)
$env:UPLOAD_KEYSTORE_PATH = $p.storeFile; $env:UPLOAD_KEY_ALIAS = $p.keyAlias
$env:UPLOAD_KEYSTORE_PASSWORD = $p.storePassword; $env:UPLOAD_KEY_PASSWORD = $p.keyPassword
.\gradlew assembleRelease -PversionCode=2
```
The APK is `app\build\outputs\apk\release\app-release.apk`. Increase `versionCode` for each APK that you share, so it installs over the earlier one.

## 3. Google Play Console
1. Developer account ($25 one-time) + identity verification.
2. Create the app. Opt in to **Play App Signing**. If people already use an APK that you shared, choose to use your own app signing key (`D:\keys\metrodost-upload.jks`) instead of a key that Google makes. Otherwise the Play version cannot update the shared APK, and those people must uninstall it first.
3. **First upload by hand**: build locally with the upload key (`Build -> Generate Signed App Bundle`) and upload it to **Internal testing**. The API can't create the app's first release.
4. Google Cloud -> create a service account -> JSON key. In Play Console -> Users and permissions, invite its email with release permissions for this app.
5. Fill in: privacy policy URL, Data safety, content rating, target audience, store listing.
6. New personal account: start a **Closed testing** track with 12+ testers for 14 continuous days before applying for production.

## Pipeline
- PR or push -> `ci.yml`: lint, unit tests, debug APK.
- Merge to `main` -> `release.yml`: signed AAB -> Play **internal** track (version code = 1000 + run number).
- Promote internal -> closed/production by hand in Play Console.
