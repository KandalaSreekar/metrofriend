# Setup checklist

Do these once. After that, every merge to `main` ships to Play internal testing on its own.

## 1. This PC (Windows)
1. **Android Studio** (latest). In SDK Manager install: Android 16 (API 36) platform, SDK Platform-Tools, Android Emulator, Command-line Tools (latest).
2. In Device Manager, create a virtual device (Pixel, API 36). Edit it and set **Graphics: Hardware** so it uses your NVIDIA GPU.
3. **ffmpeg** for T3 Code's emulator video: `winget install Gyan.FFmpeg`, then restart T3 Code.
4. **T3 Code**: Settings -> Devices -> turn on **Agents can use devices**. Open a thread in `D:\location-tracker`, then **+ -> Device**.
5. Open this folder in Android Studio once so it writes `local.properties` (points at the SDK).

## 2. Firebase
You can skip this section while you design UI. A debug build without `app/google-services.json` runs in **demo mode**: "Sign in with Google" signs in a demo user, and items stay in memory until the app restarts. A release build without the file shows a "Firebase is not configured" screen.

1. Create a project at console.firebase.google.com.
2. Add an Android app with package `com.sreekar.metrodost`. Add a second one for `com.sreekar.metrodost.debug` (debug builds).
3. Add your **SHA-1** fingerprints to each app:
   - Debug: `cd D:\location-tracker` then `gradlew signingReport`
   - Release: after enabling Play App Signing, copy the **app signing key** SHA-1 from Play Console -> Test and release -> App integrity.
4. Authentication -> Sign-in method -> enable **Google**.
5. Firestore -> create database (region `asia-south1`, Mumbai), then paste `firestore.rules` into the Rules tab and publish.
6. Download `google-services.json` (after step 3-4, so it contains the web client ID) into `app/`.

## 3. GitHub
1. Create a private repo and push this folder.
2. Settings -> Environments -> create `play`.
3. Add these repository secrets:

| Secret | Value |
|---|---|
| `GOOGLE_SERVICES_JSON` | full contents of `app/google-services.json` |
| `UPLOAD_KEYSTORE_BASE64` | base64 of your upload keystore (below) |
| `UPLOAD_KEYSTORE_PASSWORD` | keystore password |
| `UPLOAD_KEY_ALIAS` | `upload` |
| `UPLOAD_KEY_PASSWORD` | key password |
| `PLAY_SERVICE_ACCOUNT_JSON` | full contents of the Play service-account key |

Create the upload keystore (keep a backup outside the repo, e.g. a password manager):
```
keytool -genkeypair -v -keystore D:\keys\upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
[Convert]::ToBase64String([IO.File]::ReadAllBytes("D:\keys\upload.jks")) | Set-Clipboard
```

## 4. Google Play Console
1. Developer account ($25 one-time) + identity verification.
2. Create the app. Opt in to **Play App Signing**.
3. **First upload by hand**: build locally with the upload key (`Build -> Generate Signed App Bundle`) and upload it to **Internal testing**. The API can't create the app's first release.
4. Google Cloud -> create a service account -> JSON key. In Play Console -> Users and permissions, invite its email with release permissions for this app.
5. Fill in: privacy policy URL, Data safety, content rating, target audience, store listing.
6. New personal account: start a **Closed testing** track with 12+ testers for 14 continuous days before applying for production.

## Pipeline
- PR or push -> `ci.yml`: lint, unit tests, debug APK.
- Merge to `main` -> `release.yml`: signed AAB -> Play **internal** track (version code = 1000 + run number).
- Promote internal -> closed/production by hand in Play Console.
