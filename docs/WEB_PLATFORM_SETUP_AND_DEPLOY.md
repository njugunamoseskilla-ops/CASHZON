# CASHZONE Web Platform — Setup, Deployment & APK Distribution Guide

> **Deployment Status: NOT YET PUBLISHED / NOT LIVE**
> Nothing in `web/` has been published automatically. Follow the steps below once you are ready to connect Firebase Web Auth, host the website, and publish a signed Android release APK.

---

## 1. Shared Backend Verification (Web + Android)

The CASHZONE website (`web/`) connects directly to the **exact same backend** as the existing Android application:

- **Firebase Project ID**: `gen-lang-client-0153204704`
- **Firebase Project Number**: `461924929383`
- **Named Firestore Database ID**: `ai-studio-android-cashzone-a1bdffed-aacf-4691-9b22-98e8583df404`
- **Authentication Provider**: Firebase Authentication (Google Sign-In)
- **Security Rules**: `/firestore.rules` (server-enforced; **no Android-only lockouts**, so web and Android share identical read/write validation)

No second wallet, duplicate points ledger, or separate password database was created. Every collection matches Android:
- `users/{uid}` (+ `check_ins`, `transactions`, `notifications`)
- `settings/app`, `announcements`, `tasks`, `task_submissions`
- `campaigns`, `campaign_submissions`, `campaign_reports`
- `referral_codes`, `referrals`, `withdrawals`, `role_change_requests`
- `ad_credit_wallets/{uid}` (non-withdrawable), `advertising_wallets/{uid}` (promoter)
- `support_tickets`, `user_consents`, `data_requests`

---

## 2. Step-by-Step: Enable Live Sign-In & Sync on the Web

1. Open **Firebase Console** → Project `gen-lang-client-0153204704`.
2. Go to **Project Settings → General → Your apps → Add app → Web (`</>`)**.
3. Register a nickname (e.g., `CASHZONE Web`).
4. Copy the generated public `apiKey`, `authDomain`, and `appId` into `web/config.js` under `firebase`:
   ```js
   firebase: {
     projectId: "gen-lang-client-0153204704",
     messagingSenderId: "461924929383",
     storageBucket: "gen-lang-client-0153204704.firebasestorage.app",
     authDomain: "gen-lang-client-0153204704.firebaseapp.com",
     apiKey: "<YOUR_WEB_API_KEY>",
     appId: "<YOUR_WEB_APP_ID>",
   }
   ```
   *(Never add service account JSON, Safaricom Daraja keys, PayPal secrets, or admin credentials to `web/config.js`.)*
5. Go to **Firebase Console → Authentication → Settings → Authorized domains** and add:
   - Your deployed hosting domain (e.g., `gen-lang-client-0153204704.web.app` or your custom domain)
   - `localhost` (already enabled by default for local testing)

---

## 3. Build & Local Preview (Zero Build Step Required)

`web/` uses modern ES Modules + official Firebase v11 modular Web SDK, so there is **no bundler or compilation step** required.

Serve `web/` locally with any static HTTP server (do not open `index.html` via `file://`, because ES modules and Firebase Auth require HTTP/HTTPS):

```bash
# Option A (Python)
python3 -m http.server 8080 --directory web

# Option B (Node)
npx serve web -l 8080
```

Then open `http://localhost:8080` in Google Chrome.

---

## 4. Deploy the Website (When Ready — Do Not Auto-Publish)

### Option A — Firebase Hosting (Recommended, Same Project)
`firebase.json` is already configured with `"hosting": { "public": "web", ... }` while preserving your existing `"firestore"` and `"emulators"` config.

```bash
npm install -g firebase-tools
firebase login
firebase deploy --only hosting --project gen-lang-client-0153204704
```

### Option B — Cloudflare Pages or Netlify
- **Publish directory**: `web`
- **Build command**: *(none / leave empty)*
- After deployment, add the assigned HTTPS domain to **Firebase Console → Authentication → Authorized domains**.

---

## 5. Build, Host & Link the Signed Android Release APK Separately

> **Important:** The file `.build-outputs/app-debug.apk` in this workspace is a **debug** build, not a signed production release APK, and is not publicly hosted. Do **not** distribute `app-debug.apk` to public users.

1. **Generate an upload/release keystore** (store securely outside Git; never commit passwords or `.jks` files):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. **Build the signed release APK**:
   ```bash
   export KEYSTORE_PATH=/secure/path/my-upload-key.jks
   export STORE_PASSWORD="<your-store-password>"
   export KEY_PASSWORD="<your-key-password>"
   ./gradlew :app:assembleRelease
   ```
   Output: `app/build/outputs/apk/release/app-release.apk`
3. **Compute its SHA-256 checksum**:
   ```bash
   sha256sum app/build/outputs/apk/release/app-release.apk
   ```
4. **Register release SHA-1 & SHA-256** in **Firebase Console → Project Settings → Android app** so Google Sign-In works in the release APK.
5. **Upload the signed APK to trusted HTTPS hosting**:
   - **Google Play Store** (preferred for public Android distribution and user trust), or
   - **GitHub Releases** (free HTTPS direct download URL + release notes + checksums), or
   - **Firebase Storage** / **Cloudflare R2** (direct HTTPS download with CDN caching).
6. **Activate the download button** by setting `androidApp.apkDownloadUrl`, `androidApp.sha256Checksum`, and `androidApp.approximateSizeLabel` in `web/config.js`, then redeploy hosting (`firebase deploy --only hosting`).

*(Only HTTPS URLs are accepted by the Download page button — `http://`, `javascript:`, or empty values safely keep the button disabled.)*

---

## 6. Remaining Items Before Public Launch

- [ ] Register Firebase Web App and add `apiKey` / `appId` to `web/config.js`.
- [ ] Add final domain to Firebase Auth Authorized Domains.
- [ ] Verify real Google Sign-In + Earner/Promoter sync between Chrome and Android using one test account.
- [ ] Replace placeholder emails (`support@cashzone.co.ke`, `privacy@cashzone.co.ke`) with monitored business inboxes.
- [ ] Build, sign, verify, and upload the release APK to HTTPS hosting and set `apkDownloadUrl` + `sha256Checksum`.
- [ ] Complete Kenyan legal/ODPC/CBK/KRA review, Safaricom Daraja / PayPal payout decisions, and Firebase App Check before public launch (see `docs/BACKEND_SETUP_AND_COMPLIANCE.md`).
- [ ] Keep production advertising disabled (`adsEnabled: false`, `rewardCashEquivalentPoints: false`) until full policy compliance is verified (see `docs/ADMOB_INTEGRATION_REVIEW.md`).
