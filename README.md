# HelaClock-Pro

[![license](https://img.shields.io/github/license/DAVFoundation/captain-n3m0.svg?style=flat-square)](https://github.com/00sanoj00/HelaClock-Pro/blob/master/LICENSE) [![Total downloads](https://img.shields.io/github/downloads/bhashanaliyanage/HelaClock-Pro/total?style=flat-square)](https://github.com/bhashanaliyanage/HelaClock-Pro/releases/)

###### @SaNoJ :+1: Simple Sinhala TextClock Widget  - it's ready :shipit:

#### [Download](https://github.com/bhashanaliyanage/HelaClock-Pro/releases/)

## Build

Install JDK 17 and Android SDK Platform 37, and configure the Android SDK path in
`local.properties` or `ANDROID_HOME`. Then build the debug APK with:

```sh
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The app supports
Android 7.0 (API 24) and newer. On Android 12 and later, Widget Settings offers
access to precise alarms when the widget needs it; without access, Android may
delay updates.

## Signed releases

Pushing a version tag such as `v3.1.4` builds a signed release APK and publishes
it as a GitHub Release. Before creating the first tag:

1. Create a release keystore and keep a secure backup. You must use this same
   keystore for every future update so Android accepts the APK as an upgrade.
   For example, run `keytool -genkeypair -v -keystore helaclock-release.jks
   -keyalg RSA -keysize 2048 -validity 10000 -alias helaclock` and retain the
   passwords and alias you choose.
2. In the repository's **Settings → Secrets and variables → Actions**, add these
   repository secrets: `ANDROID_KEYSTORE_BASE64` (the keystore file encoded as
   one Base64 string), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and
   `ANDROID_KEY_PASSWORD`.
3. On Windows PowerShell, encode the keystore for the first secret with:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes(".\helaclock-release.jks"))
   ```

4. Update `versionCode` and `versionName` in `app/build.gradle`, commit, and
   push the matching tag (for example, `git tag v3.1.4; git push origin v3.1.4`).

The workflow at `.github/workflows/release.yml` builds `app-release.apk` and
attaches it to the generated GitHub Release. Never commit the keystore or its
passwords. Local `assembleRelease` builds also require the four signing
environment variables used by the workflow.

## Recent Updates (December 2026)
- Released HelaClock-Pro v3.1.7
- Redesigned settings and desk clock screens with organized section headings and segmented lists
- Added live wallpaper previews and improved desk clock wallpaper selection
- Added four AMOLED wallpapers: Aurora, Contours, Nebula, and Orbits
- Added clock drop shadows and a dedicated back icon
- Added Android SDK and signing configuration guidance

## Screenshots

### Widget settings and Sinhala fonts

<img src="Image/screenshots/widget-settings.png" alt="Widget settings with a live wallpaper preview and clock appearance controls" width="300">
<img src="Image/screenshots/sinhala-font-chooser.png" alt="Sinhala font chooser with Editor’s picks and Malithi selected in the live preview" width="300">

### Desk clock settings

<img src="Image/screenshots/desk-clock-settings.png" alt="Desk clock settings with Widget style selected and 50%, 75%, and 100% size options" width="300">

### Desk clock layouts

**Classic**

![Classic landscape desk clock with centered Sinhala time and a digital readout](Image/screenshots/desk-clock.png)

**Widget style at 50%**

![Widget style landscape desk clock at 50% with Sinhala time and a time-of-day illustration](Image/screenshots/desk-clock-widget-style.png)
