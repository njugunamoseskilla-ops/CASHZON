# CASHZONE — Release Signing & GitHub Releases Guide

## Current Status (Verified Signed Release APK Built)
- **Permanent Upload Keystore**: `my-upload-key.jks` generated locally (`alias = "upload"`, RSA 2048-bit, `SHA384withRSA`, valid until **May 15, 2054**). **Back it up immediately.**
- **Local Signing Credentials File**: `release-signing.secrets` (`chmod 600`, gitignored, NOT read by Gradle's Secrets plugin and NOT compiled into the APK). Download both `my-upload-key.jks` and `release-signing.secrets` from your private AI Studio file explorer into a password manager, then delete `release-signing.secrets` once backed up.
- **Public Release Certificate Fingerprints**:
  - **SHA-1**: `A8:C7:C7:72:6A:8C:8B:CB:64:3A:AE:09:9B:0B:5B:A8:E7:7B:BA:8B`
  - **SHA-256**: `06:F6:1F:A9:8D:78:6C:E4:71:B3:22:3F:C1:CA:D4:90:3E:B1:05:1C:0A:D4:4E:51:70:72:0D:D9:82:B3:E6:6E`
- **Signed Release APK**: `app/build/outputs/apk/release/app-release.apk`
  - **Exact Size**: `24,643,393` bytes (`24M`)
  - **SHA-256 Checksum**: `caa3ca53aef0be82086c788c3f89fa19f1788e1d2c9f4d18c908aa9710a0e974`
  - **Package / Version**: `com.aistudio.cashzone.kqwvmn` • `versionCode 5` • `versionName 5.0` • `minSdk 24` • `targetSdk 37`
  - **Signature**: Verified with `apksigner` (APK Signature Scheme v2, RSA 2048-bit).
- **Secrets Protection**: `.gitignore` ignores `*.jks`, `*.keystore`, `*.p12`, `*.pfx`, `key.properties`, `release-signing.secrets`, `*.secrets`, and `app-release*.apk`.
- **Tests & Integrity**: Unit/Robolectric tests **10/10 passed**; `lintVitalRelease` passed; `unzip -t` reported zero archive errors; zero secret/keystore files inside APK or `BuildConfig`.

> **CRITICAL — Firebase Google Sign-In**: `app/google-services.json` currently only contains the debug SHA-1 (`52abf662927f56d2caff4582b1382171b7fbd24f`). You MUST **add** (do not delete the debug one) the release SHA-1 and SHA-256 above in Firebase Console (`gen-lang-client-0153204704` → `com.aistudio.cashzone.kqwvmn`) and replace `app/google-services.json` before Google Sign-In will work in the release APK.

---

## Step 1: Create Your Own Release Upload Keystore (Keep It Private & Backed Up)
Run this on your computer (or Google Cloud Shell on your phone):

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Store `my-upload-key.jks` and both passwords safely in a password manager. Never commit `my-upload-key.jks` to GitHub.

---

## Step 2: Register the Release Key SHA-1/SHA-256 in Firebase (Required for Google Sign-In)
`app/google-services.json` currently only lists the **debug** SHA-1 fingerprint (`52abf662927f56d2caff4582b1382171b7fbd24f`). Without your release certificate fingerprint, **Google Sign-In will fail** in the release APK.

1. Print your release fingerprints:
   ```bash
   keytool -list -v -keystore my-upload-key.jks -alias upload
   ```
2. Open **Firebase Console → Project `gen-lang-client-0153204704` → Project Settings → Your apps → `com.aistudio.cashzone.kqwvmn`**.
3. Click **Add fingerprint** and paste both the **SHA-1** and **SHA-256** values.
4. Download the updated `google-services.json` and replace `app/google-services.json` before building.

---

## Step 3: Build & Verify the Signed Release APK

### Option A — GitHub Actions (No Computer Required)
1. Push your project to GitHub.
2. Base64-encode your keystore:
   ```bash
   base64 -w 0 my-upload-key.jks
   ```
3. In your GitHub repo go to **Settings → Secrets and variables → Actions** and add:
   - `KEYSTORE_BASE64` — base64 output of `my-upload-key.jks`
   - `STORE_PASSWORD` — keystore password
   - `KEY_PASSWORD` — key password for alias `upload`
4. Open the **Actions** tab → **Build Signed Release APK** → **Run workflow**.
5. Download the `cashzone-release-signed-apk` artifact (`app-release.apk`). This workflow never auto-publishes a GitHub Release.

### Option B — Local Command Line
```bash
export KEYSTORE_PATH="$PWD/my-upload-key.jks"
export STORE_PASSWORD="<your-store-password>"
export KEY_PASSWORD="<your-key-password>"

./gradlew :app:testDebugUnitTest :app:assembleRelease
```

The signed APK will be generated at:
`app/build/outputs/apk/release/app-release.apk`

Verify the signature before uploading to GitHub Releases:
```bash
"$ANDROID_SDK_ROOT/build-tools/37.0.0/apksigner" verify --verbose app/build/outputs/apk/release/app-release.apk
```

---

## Pre-Release Reminders
- **Verify on a real Android phone**: install `app-release.apk`, test Google Sign-In, wallet display, navigation, and confirm release behavior before uploading to GitHub Releases.
- **AdMob status**: `app/build.gradle.kts` sets the production AdMob App ID (`ca-app-pub-5520978214178545~8804119795`) on release builds, while `AdMobIntegrationConfig.ADS_ENABLED` remains `false` so live ads stay paused until Banner/Rewarded unit IDs, server-side verification (SSV), and policy checks are completed.
- **Distribution notice**: Bundling `play-services-ads` makes this app ineligible for the Google Play Creator Program.
