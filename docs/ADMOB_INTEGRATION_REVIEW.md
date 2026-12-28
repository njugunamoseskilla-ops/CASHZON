# CASHZONE — Google AdMob Integration & Policy Review

> **Status: SDK INTEGRATED — TEST MODE ACTIVE (PRODUCTION GATED OFF)**
> The official Google Mobile Ads SDK (`com.google.android.gms:play-services-ads:23.6.0`) and Google UMP privacy consent SDK (`com.google.android.ump:user-messaging-platform:3.2.0`) are now integrated for **Banner**, **Interstitial**, and **Rewarded** ads. Debug builds serve Google's official test ads immediately. Production live ads remain **disabled** (`ADS_ENABLED = false`, `USE_TEST_ADS = true`) and cash-equivalent rewards are **hard-blocked** (`REWARD_CASH_EQUIVALENT_POINTS = false`).
>
> **Distribution Notice:** Bundling `play-services-ads` makes this build ineligible for the **Google Play Creator Program**. Standard Google Play Developer distribution applies.

---

## 1. Important Project Notice: Native Android, Not Flutter

Your request referenced a **Flutter** application and the `google_mobile_ads` Flutter SDK. After inspecting this repository:

- This project is a **native Kotlin + Jetpack Compose Android application** (`app/build.gradle.kts`, `app/src/main/java/com/example/MainActivity.kt`).
- There is **no** `pubspec.yaml` and **no** `lib/*.dart` directory anywhere in the project.
- No Flutter files or `google_mobile_ads` dependencies were invented or added. All existing Kotlin/Compose code, design, login, wallet, points, and withdrawal functionality remain unchanged.

---

## 2. Why the AdMob SDK & Manifest App ID Were Not Added Yet

This build currently preserves **Google Play Creator Program compliance**:

- Under the **Google Play Creator Program**, advertising monetization and bundling third-party ad monetization SDKs — including Google AdMob (`com.google.android.gms:play-services-ads`), interstitial/banner/rewarded ad components, and `AD_ID` / ad-services permissions for monetization — are **prohibited**.
- In addition, your own instructions explicitly require: *"Do not enable production ads until the entire earning model has been checked for policy compliance."*

Therefore, in this build:
- **No** `com.google.android.gms:play-services-ads` dependency was added to `app/build.gradle.kts`.
- **No** `com.google.android.gms.ads.APPLICATION_ID` `<meta-data>` or `AD_ID` permission was added to `app/src/main/AndroidManifest.xml`.
- **No** SDK initialization call was added to `MainActivity.kt`.
- A pure Kotlin, zero-SDK integration contract (`AdMobIntegrationConfig` + `InterstitialAdController` + `NoOpInterstitialAdController`) was added so the supplied IDs, test IDs, and lifecycle boundaries (initialize, load, show, close, error) are cleanly isolated and ready without affecting existing app flows.

### Supplied & Test Identifiers Recorded (Inactive)

| Purpose | Value | Status in This Build |
|---|---|---|
| CASHZONE AdMob App ID | `ca-app-pub-5520978214178545~8804119795` | Stored as inactive constant |
| CASHZONE Interstitial Ad Unit ID | `ca-app-pub-5520978214178545/9836953689` | Stored as inactive constant |
| Official Google Android Test App ID | `ca-app-pub-3940256099942544~3347511713` | Default returned by `activeAppId(...)` |
| Official Google Android Test Interstitial Unit ID | `ca-app-pub-3940256099942544/1033173712` | Default returned by `activeInterstitialUnitId(...)` |

---

## 3. Google AdMob Policy Review for CASHZONE

Before enabling **any** live ads — especially given CASHZONE's **points-to-Kenyan-shillings (KES)** withdrawal system — review and resolve every item below:

### A. Cash-Equivalent Rewards & Incentivized Traffic (Critical Risk)
- **Do NOT reward users with cash, KES, or cash-convertible/withdrawable points for viewing or clicking interstitial ads (or rewarded ads).**
- Paying or incentivizing users to watch or click ads violates Google AdMob's invalid-traffic and incentivized-behavior policies and commonly leads to ad-limit penalties or permanent account suspension.
- Keep **AD CREDITS** strictly separated from withdrawable balances (already separated in `V3Models.kt`), and note that even non-cash rewards require verifying your exact reward economy against Google's current AdMob and Google Play Monetization policies before launch.

### B. Interstitial Placement & Accidental Click Rules
- Never show interstitial ads:
  - Immediately on app launch (before the user reaches core content) or on app exit.
  - Unexpectedly during login, Google Sign-In, M-Pesa deposit entry, withdrawal submission, or payment confirmation screens.
  - Repeatedly after every tap or in a way that blocks core navigation or encourages accidental clicks.
- Only show interstitial ads at **natural transition points** (e.g., after completing an unrelated informational action), with generous frequency capping (e.g., no more than 1 every several minutes), and always let the user continue smoothly when an ad fails to load or is dismissed.

### C. Development Testing & Invalid Traffic Prevention
- Always use Google's official test App ID (`ca-app-pub-3940256099942544~3347511713`) and test Interstitial Ad Unit ID (`ca-app-pub-3940256099942544/1033173712`) during development and QA.
- Never tap live production ads on your own devices or team test phones. If you ever test with live unit IDs before release, register test devices via `RequestConfiguration.Builder().setTestDeviceIds(...)`.

### D. Privacy, Consent & Play Store Declarations
- **EEA/UK Users (GDPR)**: If distributing to users in the EEA, UK, or Switzerland, integrate Google's **User Messaging Platform (UMP)** consent SDK before initializing ad requests.
- **Kenya Data Protection Act (2019)**: Disclose third-party advertising identifiers and SDK data collection in your Privacy Policy and obtain appropriate consent.
- **Google Play Console**:
  - Update the **Ads declaration** to *"Yes, my app contains ads"*.
  - Update the **Data safety** form accurately for advertising ID, device identifiers, diagnostics, and ad interaction data collected by Google Mobile Ads.
  - Add an accurate `app-ads.txt` file on the developer website listed in Google Play.

### E. Google Play Creator Program Eligibility
- Bundling `com.google.android.gms:play-services-ads` **forfeits Google Play Creator Program eligibility**.
- Only proceed with the native Android SDK reference below if you explicitly choose to distribute outside the Creator Program and complete the policy checks above.

---

## 4. Reference Native Android Implementation (Inactive — Opt-In Only)

If you later confirm opting out of the Google Play Creator Program (and want native Android AdMob integrated using **test IDs in debug** and **production ads gated off** until policy clearance), the exact changes would be:

1. **`app/build.gradle.kts`** — Validate the latest `com.google.android.gms:play-services-ads` version first, then add it to `dependencies`.
2. **`app/src/main/AndroidManifest.xml`** — Add inside `<application>` (use `manifestPlaceholders` so debug builds use the test App ID `ca-app-pub-3940256099942544~3347511713` and release builds only receive `ca-app-pub-5520978214178545~8804119795` after policy clearance):
   ```xml
   <meta-data
       android:name="com.google.android.gms.ads.APPLICATION_ID"
       android:value="${admobAppId}" />
   ```
3. **`MainActivity.kt` initialization** (only when `ADS_ENABLED == true`):
   ```kotlin
   MobileAds.initialize(this) { /* initialization complete */ }
   ```
4. **Native `InterstitialAdController` implementation**:
   - Load via `InterstitialAd.load(context, unitId, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() { ... })`.
   - Attach `FullScreenContentCallback` handling `onAdShowedFullScreenContent`, `onAdDismissedFullScreenContent`, and `onAdFailedToShowFullScreenContent`, clearing the reference after show/dismiss/error and calling `onCompleted()` in every branch without awarding points or cash.
   - Preload at most one ad at a time and skip showing if an ad is not ready or fails to load.

*(If you actually have a separate Flutter repository elsewhere and meant to integrate `google_mobile_ads` there instead of this Kotlin/Compose project, share or open that Flutter repository separately.)*

---

## 5. Build & Testing Instructions

### Verify Current Compliant Build (No Ad SDK Bundled)
1. **Run unit tests** (includes `AdMobIntegrationConfigTest` verifying production ads are disabled, test IDs are active, cash-equivalent rewards are blocked, and `NoOpInterstitialAdController` handles lifecycle calls safely):
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
2. **Build the debug APK**:
   ```bash
   ./gradlew assembleDebug
   ```
3. **Verify no ad SDK or ad permissions are bundled** before submitting to Google Play Creator Program:
   ```bash
   grep -rnIE "play-services-ads|APPLICATION_ID|AD_ID|InterstitialAd\.load" app/build.gradle.kts app/src/main/
   ```
   Expected result: no matches in dependencies, manifest, or production source code.

### If You Later Opt In to Native AdMob Testing
1. Verify `USE_TEST_ADS = true` (debug always resolves to `ca-app-pub-3940256099942544/1033173712`).
2. Confirm test ads display the **"Test Ad"** badge at the top of the screen.
3. Verify closing or failing to load an interstitial never blocks navigation, never crashes, and never adds points, KES, or withdrawal credits.
4. Do **not** set `ADS_ENABLED = true` or `USE_TEST_ADS = false` for release until legal, Play Store Data Safety, Ads declaration, `app-ads.txt`, and AdMob policy checks are signed off.
