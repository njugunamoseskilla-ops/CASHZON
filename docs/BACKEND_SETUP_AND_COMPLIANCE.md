# CASHZONE v3 — Backend Reference, Integration Status & Public Launch Readiness

> **Launch Gate Verdict: NOT YET CLEARED FOR PUBLIC LAUNCH IN KENYA**
> Core Android app flows, role separation, separate ledgers, Firestore security rules, Support Centre, and Kenya DPA request workflows are implemented. However, public launch **must wait** until external payment credentials, server-side webhooks, rewarded ad policy decision, Firebase App Check, and qualified Kenyan legal/regulatory approvals listed below are completed.

---

## 1. Honest Integration Status Matrix

| Module | Current State | Live / Automated? | What Is Missing |
|---|---|---|---|
| Google Sign-In + Auth | Implemented (`CredentialManager` + Firebase Auth) | Yes | None for dev; release SHA-1/SHA-256 fingerprints required for Play Store builds |
| Role-Based Dashboards (`earner` / `promoter`) | Implemented + Role Switch Requests | Yes | None |
| 6 Separate Financial Ledgers | Implemented (`users`, `ad_credit_wallets`, `advertising_wallets`, campaign reserved/refund fields, `platform_revenue`) | Yes (Firestore Rules + Admin/Client) | Migrate balance mutations to server-side Cloud Functions once live billing is active |
| M-Pesa Deposits (Safaricom Daraja STK Push) | Architecture & pending-verification workflow only | **NO (Manual Admin Verification)** | Live Safaricom Paybill/Till, Daraja credentials, HTTPS webhook (`functions_mpesa_reference.ts`), reconciliation & reversal handling |
| M-Pesa Withdrawals (Daraja B2C) | Manual Admin Approval / Paid / Rejected | **NO (Manual Admin Payout)** | Live B2C shortcode, Initiator credentials, SecurityCredential cert, callback/timeout HTTPS endpoints |
| PayPal Withdrawals | Manual Admin Payout Only | **NO (NOT PayPal Payouts API)** | PayPal Business Payouts API approval, server-side OAuth token exchange, webhook verification (if automation desired) |
| Rewarded Ads / AD CREDITS | Non-cash AD CREDITS wallet (`10`/ad, `5`/day, `50`/day) | **NO (Provider Paused)** | **Policy conflict**: Google Play Creator Program prohibits `play-services-ads` / AdMob SDKs. Keep paused or opt out of Creator Program & deploy SSV callback backend |
| Daily Check-In (EAT) | Implemented (`Africa/Nairobi` calendar day + Firestore rules) | Yes | Optional server-time endpoint for stricter anti-tamper |
| Support Centre & Disputes | Implemented (`support_tickets` + Admin reply queue) | Yes | Optional email/push notification relay |
| Privacy & Kenya DPA (2019) | Consent timestamps + Deletion/Access/Correction request queue | Yes (manual review) | Qualified Kenyan legal counsel review + ODPC registration assessment |
| Firebase App Check | Dependencies commented out in `app/build.gradle.kts` | **NO** | Console setup (Play Integrity for release, Debug provider for dev) before enforcement |

---

## 2. Six Strictly Separated Financial Records

1. **Withdrawable Earner Balance** — `users/{uid}` (`pointsBalance`, `pendingPoints`, `totalEarnedPoints`) + immutable `users/{uid}/transactions/{txId}`.
2. **Non-Transferable AD CREDITS** — `ad_credit_wallets/{uid}` (`creditsBalance`, `todayAdsWatched` max 5, `todayCreditsEarned` max 50) + immutable `ad_credit_wallets/{uid}/transactions/{txId}`. **Cannot** transfer to other users, withdraw, or convert to cash. Clients cannot mint credits.
3. **Promoter Advertising Wallet** — `advertising_wallets/{uid}` (`availableBalanceKes`, `totalDepositedKes`, `totalSpentKes`).
4. **Reserved Campaign Funds** — `advertising_wallets/{uid}.reservedBalanceKes` + `campaigns/{id}.remainingBudgetKes`.
5. **Refundable Campaign Balances** — Released back atomically via `cancelCampaignWithRefund` (`CAMPAIGN_REFUND` ledger entry) and zeroes `remainingBudgetKes` to prevent duplicate refunds.
6. **Platform Revenue Ledger** — `platform_revenue/{entryId}` (admin-only immutable ledger, completely isolated from user wallets).

---

## 3. M-Pesa Daraja Setup (Un-Deployed Reference: `docs/functions_mpesa_reference.ts`)

**NEVER put Daraja secrets inside the Android APK.** Configure them strictly as server-side secrets (Firebase Functions Secrets / Cloud Run env vars):

- `MPESA_ENV` = `sandbox` | `production`
- `MPESA_CONSUMER_KEY`
- `MPESA_CONSUMER_SECRET`
- `MPESA_SHORTCODE` (Paybill or Till)
- `MPESA_PASSKEY` (Lipa Na M-Pesa Online)
- `MPESA_CALLBACK_URL` (HTTPS public URL with unguessable token/verification)
- `MPESA_B2C_INITIATOR_NAME`
- `MPESA_B2C_SECURITY_CREDENTIAL`
- `MPESA_B2C_RESULT_URL`
- `MPESA_B2C_TIMEOUT_URL`

Additional Daraja checks before going live:
1. Validate callback `MerchantRequestID`, `CheckoutRequestID`, exact `Amount`, and `MpesaReceiptNumber` against the stored `deposit_requests` document.
2. Enforce **idempotency** (a receipt code can credit `advertising_wallets` **once** only).
3. Handle failed, timed-out, cancelled, and reversed transactions explicitly.
4. Keep HTTPS callbacks behind Safaricom IP allowlisting or secret webhook path + Cloud Audit Logs.

---

## 4. Google AdMob / Play Creator Program Evaluation

- This build intentionally **does not include** `com.google.android.gms:play-services-ads`, `AdView`, `RewardedAd`, or `AD_ID`.
- Reason: Under the **Google Play Creator Program** policy, bundling third-party ad monetization SDKs is prohibited.
- If you later choose to leave the Creator Program and distribute under a standard Play Developer monetization account:
  1. Explicitly confirm AdMob opt-in before adding `play-services-ads`.
  2. Never tie rewarded ad views to cash-convertible/withdrawable balances — keep them strictly in the separate **AD CREDITS** wallet.
  3. Require **Server-Side Verification (SSV)** callbacks (ECDSA signature verification shown in `docs/functions_mpesa_reference.ts`) so clients can never forge ad completions.
- For the supplied interstitial AdMob unit IDs, policy review, Flutter-vs-native-Android notice, and build/test steps, see `docs/ADMOB_INTEGRATION_REVIEW.md` and `app/src/main/java/com/example/data/AdMobIntegrationConfig.kt` (production ads disabled, test IDs enforced, zero ad SDK bundled).

---

## 5. Firebase App Check Console Setup (Required Before Public Launch)

Do **NOT** enable App Check enforcement before completing all steps below (doing so prematurely locks out real users and the streaming emulator):
1. Register the release APK SHA-256 fingerprint in Firebase Console → Project Settings.
2. Enable **Play Integrity** in Firebase Console → App Check → Android app.
3. For local/emulator testing, add a debug token via **App Check → Manage debug tokens**.
4. Uncomment `firebase.appcheck.*` in `app/build.gradle.kts` and initialize `Firebase.appCheck.installAppCheckProviderFactory(...)` in `MainActivity` / `Application`.
5. Monitor unverified traffic metrics in **Monitor** mode before switching Firestore/Auth to **Enforce**.

---

## 6. Investigation Summary: `Bob Fields` Account

- No seed/mock/demo account named `Bob Fields` exists anywhere in the Android source code, resources, starter catalog, or test fixtures.
- The only `"Bob"` references exist in `firestore.test.js` (`bob_456`, `"bob@example.com"`, `"Bob Biz"`), which executes strictly against the local emulator (`demo-no-project` on `127.0.0.1:8085`).
- The app connects to the shared live Firestore database (`gen-lang-client-0153204704` / `ai-studio-android-cashzone-a1bdffed-aacf-4691-9b22-98e8583df404`), so `Bob Fields` is a persistent record created via Google Sign-In or manual Firebase Console creation.
- **No user accounts or financial records were deleted or modified.**

---

## 7. Kenya Legal, Regulatory & Pre-Launch Checklist

Have qualified Kenyan legal counsel review and confirm before opening public registration:

- [ ] **ODPC Registration**: Confirm whether CASHZONE must register as a Data Controller / Data Processor with Kenya's Office of the Data Protection Commissioner under the Data Protection Act, 2019.
- [ ] **Privacy Policy & Retention Schedule**: Formalize exact retention periods for financial audit logs, M-Pesa/PayPal records, and account deletion SLAs.
- [ ] **Financial / Payments Compliance**: Review whether holding promoter advertising wallets or paying earner rewards triggers Central Bank of Kenya (CBK) / National Payment System Act considerations, or if direct third-party escrow/PSP processing is required.
- [ ] **Tax Compliance (KRA)**: Confirm withholding tax, VAT, and eTIMS obligations for promoter deposits and creator payouts.
- [ ] **Consumer Protection & Sponsored Content**: Finalize Terms & Conditions, dispute SLAs, and creator sponsored-disclosure obligations (Kenya Consumer Protection Act / Advertising Standards).
- [ ] **External Credentials**: Live Daraja Paybill/Till + B2C credentials, PayPal Business payout process/API decision, Firebase App Check Play Integrity, Release signing keystore (`upload.jks`), Play Store Data Safety form.
