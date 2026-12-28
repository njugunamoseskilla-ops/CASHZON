/**
 * CASHZONE Web Platform — Public Client Configuration
 *
 * SECURITY:
 * - Never place private API keys, service account JSON, Safaricom Daraja secrets,
 *   PayPal secrets, or administrator credentials in this file.
 * - Register a Web App in Firebase Console (Project Settings -> General -> Your apps -> Web)
 *   for project "gen-lang-client-0153204704" and copy the public web app fields below.
 * - Add your deployed website domain to Firebase Console -> Authentication -> Settings ->
 *   Authorized domains so Google Sign-In works in production.
 */
window.CASHZONE_CONFIG = {
  appName: "CASHZONE",
  tagline: "Verified Rewards & Sponsored Campaigns Platform",
  environment: "pre-launch",

  // Shared Firebase backend (CASHZONE Web app in project gen-lang-client-0153204704)
  firebase: {
    apiKey: "AIzaSyAYX_-yaQiF9Kh2rejIDkkCjuwLE24YuUY",
    authDomain: "gen-lang-client-0153204704.firebaseapp.com",
    projectId: "gen-lang-client-0153204704",
    storageBucket: "gen-lang-client-0153204704.firebasestorage.app",
    messagingSenderId: "461924929383",
    appId: "1:461924929383:web:a55d90eac782c603ba29c2",
  },

  // EXACT same named Firestore database used by the Android app
  firestoreDatabaseId: "ai-studio-android-cashzone-a1bdffed-aacf-4691-9b22-98e8583df404",

  // Android APK distribution metadata (matches app/build.gradle.kts)
  androidApp: {
    packageName: "com.aistudio.cashzone.kqwvmn",
    versionName: "4.0",
    versionCode: 4,
    minAndroidVersion: "Android 7.0 Nougat (API 24)",
    targetAndroidVersion: "Android API 37",
    approximateSizeLabel: "Release APK pending signed build & upload",
    // Set ONLY after a signed release APK is built, verified, and uploaded to trusted HTTPS hosting.
    // Leave empty ("") to display an honest "Download Coming Soon" state with no broken or fake links.
    apkDownloadUrl: "",
    sha256Checksum: "",
    releaseNotes: [
      "Unified Earner and Promoter dashboards with role switching requests.",
      "Separate Earner Reward Wallet, Advertising Wallet, and non-withdrawable AD CREDITS ledger.",
      "Sponsored campaign disclosure compliance and in-app reporting.",
      "Customer Support Centre, Privacy Consent tracking, and Kenya DPA data request workflows.",
    ],
  },

  // Advertising compliance gate (matches Android AdMobIntegrationConfig.kt)
  advertising: {
    adsEnabled: false,
    useTestAds: true,
    rewardCashEquivalentPoints: false,
    notice:
      "Production advertising is disabled pending full earning-model policy review. CASHZONE does not award cash-equivalent points for watching advertisements.",
  },

  // Contact & legal placeholders (replace with verified public business contacts before launch)
  support: {
    publicSupportEmail: "support@cashzone.co.ke",
    privacyEmail: "privacy@cashzone.co.ke",
    operatingRegion: "Kenya (East Africa Time / EAT)",
    responseWindow: "Within 1–2 business days via Support Centre",
  },
};
