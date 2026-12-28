import {
  escapeHtml,
  isSafeHttpsUrl,
  SUPPORT_FAQS,
  SUPPORT_CATEGORIES,
  formatStatusLabel,
  statusBadgeClass,
  formatTimestamp,
} from "./utils.js";

export function renderHomeView({ state, config }) {
  const signedIn = Boolean(state.user);
  return `
    <section class="hero">
      <div class="container hero-grid">
        <div>
          <span class="eyebrow">Shared Android &amp; Web Platform · Kenya</span>
          <h1>Earn &amp; Promote With One Verified CASHZONE Account</h1>
          <p class="lead">
            Access daily check-ins, approved social promotional campaigns, tasks, wallet tracking in Kenyan Shillings (KES), and withdrawal requests from Google Chrome or the CASHZONE Android app — all synced to the exact same backend database.
          </p>
          <div class="row wrap" style="gap:12px;">
            <a href="${signedIn ? "#/dashboard" : "#/login"}" class="btn btn-white">
              ${signedIn ? "Open My Dashboard" : "Sign In / Get Started"}
            </a>
            <a href="#/download" class="btn btn-ghost-light">
              Download Android App (v${escapeHtml(config.androidApp.versionName)})
            </a>
          </div>
          <p style="margin:18px 0 0; font-size:0.86rem; color:#c8cdef;">
            Google Sign-In keeps your Earner and Promoter records unified across devices. Production advertising is paused pending policy compliance review.
          </p>
        </div>

        <div class="hero-media">
          <img src="./assets/hero.jpg" alt="CASHZONE rewards platform preview" />
          <div class="hero-media-caption">
            <span><strong>Unified Ledger:</strong> Same balance on Web &amp; Android</span>
            <span class="badge badge-purple" style="background:rgba(167,139,250,0.22); color:#f3e8ff;">Pre-launch</span>
          </div>
        </div>
      </div>
    </section>

    <section class="section section-white">
      <div class="container">
        <div class="section-head">
          <span class="badge badge-purple">How CASHZONE Works</span>
          <h2>One Ecosystem, Two Clear Account Types</h2>
          <p>After signing in with Google, choose how you want to use CASHZONE. You can request a role switch later without losing your history or balances.</p>
        </div>

        <div class="grid-2">
          <div class="card stack-md">
            <div class="row">
              <div class="icon-box">E</div>
              <div>
                <h3 style="margin:0;">Earner Account</h3>
                <span class="subtle">Complete verified activities &amp; track rewards</span>
              </div>
            </div>
            <ul style="margin:0; padding-left:20px; color:var(--ink-secondary); display:grid; gap:8px;">
              <li>Claim daily check-in streak rewards (reset midnight EAT).</li>
              <li>Browse active approved social campaigns &amp; tasks.</li>
              <li>Submit proof for manual review — rewards only post after approval.</li>
              <li>Track points &amp; KES value, referrals, and withdrawal requests.</li>
            </ul>
            <div>
              <a href="${signedIn ? "#/dashboard" : "#/login"}" class="btn btn-primary btn-sm">Start as an Earner</a>
            </div>
          </div>

          <div class="card card-purple stack-md">
            <div class="row">
              <div class="icon-box dark">P</div>
              <div>
                <h3 style="margin:0; color:#ffffff;">Promoter Account</h3>
                <span style="color:#c8cdef; font-size:0.875rem;">Run transparent sponsored campaigns</span>
              </div>
            </div>
            <ul style="margin:0; padding-left:20px; color:#dce0f7; display:grid; gap:8px;">
              <li>Separate Advertising Wallet isolated from earner reward balances.</li>
              <li>Disclosed sponsored promotions on TikTok, Instagram, YouTube, Facebook &amp; Web.</li>
              <li>No fake followers, bots, or artificial engagement exchanges.</li>
              <li>Manage full campaign creation and deposits on the CASHZONE Android app.</li>
            </ul>
            <div>
              <a href="#/download" class="btn btn-white btn-sm">Get Android App for Promoters</a>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-head">
          <span class="badge badge-purple">Core Features</span>
          <h2>Built for Clarity &amp; Account Security</h2>
          <p>Every balance, check-in, campaign submission, and withdrawal uses strict Firestore security rules shared with the Android app.</p>
        </div>

        <div class="grid-3">
          <div class="card stack-sm">
            <div class="icon-box">01</div>
            <h3 style="margin:8px 0 0;">Real-Time Wallet Sync</h3>
            <p class="muted" style="margin:0;">Your available points, pending holds, total earned, and transaction ledger stay synchronized between web and Android.</p>
          </div>
          <div class="card stack-sm">
            <div class="icon-box">02</div>
            <h3 style="margin:8px 0 0;">Honest Payout Workflow</h3>
            <p class="muted" style="margin:0;">M-Pesa and PayPal withdrawals are recorded as pending holds and reviewed manually by an administrator — no fake instant payouts.</p>
          </div>
          <div class="card stack-sm">
            <div class="icon-box">03</div>
            <h3 style="margin:8px 0 0;">Policy-First Advertising</h3>
            <p class="muted" style="margin:0;">Production ad networks remain disabled pending compliance review. AD CREDITS stay strictly separated from cash balances.</p>
          </div>
        </div>
      </div>
    </section>

    <section class="section section-tint">
      <div class="container hero-grid">
        <div class="stack-md">
          <span class="badge badge-purple">Invite Friends</span>
          <h2 style="margin:0; font-size:clamp(1.6rem,3vw,2.2rem);">Share Your Referral Code From Anywhere</h2>
          <p class="muted" style="margin:0;">
            Every CASHZONE account receives a unique referral code stored safely in Firestore. Track pending and approved referrals directly inside your Wallet on web or Android.
          </p>
          <div class="row wrap">
            <a href="${signedIn ? "#/wallet" : "#/login"}" class="btn btn-primary">View Referral Wallet</a>
            <a href="#/support" class="btn btn-outline">Visit Support Centre</a>
          </div>
        </div>
        <div class="card" style="padding:12px;">
          <img src="./assets/referral.jpg" alt="CASHZONE referral program artwork" style="border-radius:12px; width:100%; aspect-ratio:16/10; object-fit:cover;" />
        </div>
      </div>
    </section>
  `;
}

export function renderLoginView({ state, config, service }) {
  const configured = service.isConfigured();
  const hasRole = state.profile?.accountRole === "earner" || state.profile?.accountRole === "promoter";

  if (state.user && !state.profileLoading && state.profile && !hasRole) {
    return `
      <section class="section">
        <div class="container" style="max-width:760px;">
          <div class="card stack-lg">
            <div style="text-align:center;">
              <span class="badge badge-purple">One-Time Setup</span>
              <h1 style="margin:12px 0 8px;">How Would You Like to Use CASHZONE?</h1>
              <p class="muted" style="margin:0;">This selection is saved to your shared Firebase account and applies across both web and Android.</p>
            </div>
            <div class="grid-2">
              <div class="card card-lavender stack-md">
                <h3 style="margin:0;">I Want to Earn Money</h3>
                <p class="muted" style="margin:0; font-size:0.92rem;">Join promotional campaigns, complete approved tasks, claim daily check-ins, invite friends, and request withdrawals.</p>
                <button type="button" class="btn btn-primary btn-block" data-select-role="earner">Choose Earner</button>
              </div>
              <div class="card stack-md">
                <h3 style="margin:0;">I Want to Promote My Business</h3>
                <p class="muted" style="margin:0; font-size:0.92rem;">Activate a separate Advertising Wallet for legitimate sponsored campaigns and creator promotions.</p>
                <button type="button" class="btn btn-dark btn-block" data-select-role="promoter">Choose Promoter</button>
              </div>
            </div>
            <div style="text-align:center;">
              <button type="button" class="btn btn-outline btn-sm" data-action="sign-out">Sign Out</button>
            </div>
          </div>
        </div>
      </section>
    `;
  }

  return `
    <section class="section">
      <div class="container" style="max-width:520px;">
        <div class="card stack-lg" style="text-align:center;">
          <img src="./assets/logo.jpg" alt="CASHZONE Logo" style="width:72px; height:72px; border-radius:18px; margin:0 auto; box-shadow:var(--shadow-md);" />
          <div>
            <h1 style="margin:0 0 8px; font-size:1.7rem;">Sign In or Register</h1>
            <p class="muted" style="margin:0;">
              Continue with the same Google account you use on the CASHZONE Android app so your wallet, points, and history stay unified.
            </p>
          </div>

          ${
            !configured
              ? `<div class="notice notice-warn" style="text-align:left;">
                  <strong>Firebase Web App Setup Required</strong><br />
                  To enable live Google Sign-In on the web, register a Web App for project <span class="mono">${escapeHtml(config.firebase.projectId)}</span> in Firebase Console and add its public <span class="mono">apiKey</span> and <span class="mono">appId</span> in <span class="mono">web/config.js</span>.
                </div>`
              : ""
          }

          ${
            state.authError
              ? `<div class="notice notice-error" style="text-align:left;">${escapeHtml(state.authError)}</div>`
              : ""
          }

          <button type="button" class="btn btn-primary btn-block" id="google-signin-btn" ${!configured ? "disabled" : ""}>
            Continue with Google
          </button>

          <p class="subtle" style="margin:0;">
            No separate password database is created. CASHZONE uses Firebase Authentication (Google Sign-In) with server-enforced Firestore security rules.
          </p>

          <div class="row-between" style="border-top:1px solid var(--cool-border); padding-top:16px; font-size:0.86rem;">
            <a href="#/privacy">Privacy &amp; Terms</a>
            <a href="#/download">Android APK Download</a>
          </div>
        </div>
      </div>
    </section>
  `;
}

export function renderDownloadView({ config }) {
  const app = config.androidApp;
  const validDownloadUrl = isSafeHttpsUrl(app.apkDownloadUrl);

  return `
    <section class="hero" style="padding:52px 0 58px;">
      <div class="container hero-grid">
        <div class="stack-md">
          <span class="eyebrow">Official Android Application</span>
          <h1 style="margin:0; font-size:clamp(2rem,4vw,3rem);">Download CASHZONE for Android</h1>
          <p class="lead" style="margin:0;">
            Take your Earner and Promoter dashboards anywhere with the native Kotlin &amp; Jetpack Compose Android app — connected live to the same Firebase account and wallet.
          </p>
          <div class="row wrap" style="gap:12px; margin-top:8px;">
            ${
              validDownloadUrl
                ? `<a href="${escapeHtml(app.apkDownloadUrl)}" class="btn btn-white" rel="noopener noreferrer" download>
                    Download APK (v${escapeHtml(app.versionName)})
                  </a>`
                : `<button type="button" class="btn btn-white" disabled aria-disabled="true">
                    APK Pending Signed Release Upload
                  </button>`
            }
            <a href="#/login" class="btn btn-ghost-light">Use Web Version Now</a>
          </div>
          ${
            !validDownloadUrl
              ? `<p style="margin:6px 0 0; font-size:0.86rem; color:#fde68a;">
                  To protect users, no download link is shown until a signed production release APK is built and uploaded to trusted HTTPS hosting.
                </p>`
              : ""
          }
        </div>

        <div class="hero-media">
          <img src="./assets/promoter-hero.jpg" alt="CASHZONE Android app overview" />
          <div class="hero-media-caption">
            <span><strong>Package:</strong> <span class="mono">${escapeHtml(app.packageName)}</span></span>
            <span class="badge badge-purple" style="background:rgba(167,139,250,0.22); color:#f3e8ff;">v${escapeHtml(app.versionName)} (${escapeHtml(app.versionCode)})</span>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container stack-lg">
        <div class="grid-4">
          <div class="stat-card">
            <div class="stat-label">App Version</div>
            <div class="stat-value">v${escapeHtml(app.versionName)}</div>
            <div class="stat-sub">Build code ${escapeHtml(app.versionCode)}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">Minimum Android</div>
            <div class="stat-value" style="font-size:1.25rem;">Android 7.0+</div>
            <div class="stat-sub">${escapeHtml(app.minAndroidVersion)}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">Package ID</div>
            <div class="stat-value mono" style="font-size:0.9rem; word-break:break-all;">${escapeHtml(app.packageName)}</div>
            <div class="stat-sub">Same Firebase account</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">Release Status</div>
            <div class="stat-value" style="font-size:1.2rem;">${validDownloadUrl ? "Hosted" : "Pending Upload"}</div>
            <div class="stat-sub">${escapeHtml(app.approximateSizeLabel)}</div>
          </div>
        </div>

        ${
          app.sha256Checksum
            ? `<div class="card stack-sm">
                <h3 style="margin:0;">SHA-256 Verification Checksum</h3>
                <p class="mono" style="margin:0; word-break:break-all; font-size:0.86rem;">${escapeHtml(app.sha256Checksum)}</p>
              </div>`
            : ""
        }

        <div class="grid-2">
          <div class="card stack-md">
            <h2 style="margin:0; font-size:1.35rem;">Installation Instructions</h2>
            <ol style="margin:0; padding-left:20px; color:var(--ink-secondary); display:grid; gap:10px;">
              <li>Download the official signed CASHZONE release APK from the link above once published.</li>
              <li>Open the downloaded <span class="mono">.apk</span> file from your browser Downloads or Files app.</li>
              <li>If prompted by Android, allow your browser or Files app to install apps from this source (you can turn this permission back off right after installing).</li>
              <li>Launch CASHZONE and sign in with the <strong>exact same Google account</strong> you use on this website.</li>
              <li>Verify your points balance, check-in streak, and transaction history match immediately.</li>
            </ol>
          </div>

          <div class="card stack-md">
            <h2 style="margin:0; font-size:1.35rem;">What's Included in v${escapeHtml(app.versionName)}</h2>
            <ul style="margin:0; padding-left:20px; color:var(--ink-secondary); display:grid; gap:10px;">
              ${app.releaseNotes.map((item) => `<li>${escapeHtml(item)}</li>`).join("")}
            </ul>
            <div class="notice notice-info">
              <strong>Requirements:</strong> ${escapeHtml(app.minAndroidVersion)}, active internet connection, and a Google account. Only the <span class="mono">INTERNET</span> and <span class="mono">ACCESS_NETWORK_STATE</span> permissions are requested.
            </div>
          </div>
        </div>

        <div class="notice notice-warn">
          <strong>Distribution Note:</strong> A local debug build (<span class="mono">app-debug.apk</span>) exists inside the development environment, not on public hosting. Debug builds should never be distributed to public users; build a signed release APK with your upload keystore, verify it, host it on HTTPS storage (e.g., Firebase Storage, GitHub Releases, or Google Play), and then update <span class="mono">androidApp.apkDownloadUrl</span> in <span class="mono">web/config.js</span>.
        </div>
      </div>
    </section>
  `;
}

export function renderPublicSupportView({ state, config }) {
  const signedIn = Boolean(state.user && state.profile);
  return `
    <section class="section">
      <div class="container stack-lg" style="max-width:920px;">
        <div class="stack-sm">
          <span class="badge badge-purple">Contact &amp; Support</span>
          <h1 style="margin:0;">CASHZONE Support Centre</h1>
          <p class="muted" style="margin:0;">Answers about your shared account, wallet balances, manual M-Pesa/PayPal withdrawals, and dispute resolution.</p>
        </div>

        <div class="grid-3">
          <div class="card stack-sm">
            <div class="stat-label">Support Email</div>
            <div style="font-weight:700; word-break:break-word;">${escapeHtml(config.support.publicSupportEmail)}</div>
            <div class="subtle">Update to verified inbox before launch</div>
          </div>
          <div class="card stack-sm">
            <div class="stat-label">Privacy / Data Rights</div>
            <div style="font-weight:700; word-break:break-word;">${escapeHtml(config.support.privacyEmail)}</div>
            <div class="subtle">Kenya DPA (2019) requests</div>
          </div>
          <div class="card stack-sm">
            <div class="stat-label">Operating Hours</div>
            <div style="font-weight:700;">${escapeHtml(config.support.operatingRegion)}</div>
            <div class="subtle">${escapeHtml(config.support.responseWindow)}</div>
          </div>
        </div>

        <div class="card stack-md">
          <h2 style="margin:0; font-size:1.3rem;">Submit a Support Ticket</h2>
          ${
            signedIn
              ? `<form id="support-ticket-form" class="stack-md">
                  <div class="grid-2">
                    <div class="field">
                      <label for="ticket-category">Category</label>
                      <select id="ticket-category" class="select" required>
                        ${SUPPORT_CATEGORIES.map((c) => `<option value="${escapeHtml(c.key)}">${escapeHtml(c.label)}</option>`).join("")}
                      </select>
                    </div>
                    <div class="field">
                      <label for="ticket-ref">Reference ID (optional)</label>
                      <input id="ticket-ref" class="input" maxlength="128" placeholder="Withdrawal, campaign, or receipt ID" />
                    </div>
                  </div>
                  <div class="field">
                    <label for="ticket-subject">Subject</label>
                    <input id="ticket-subject" class="input" minlength="3" maxlength="120" required placeholder="Short summary of your question or issue" />
                  </div>
                  <div class="field">
                    <label for="ticket-message">Message</label>
                    <textarea id="ticket-message" class="textarea" minlength="10" maxlength="1500" required placeholder="Describe what happened so our team can review your record accurately…"></textarea>
                  </div>
                  <button type="submit" class="btn btn-primary">Send Support Ticket</button>
                </form>`
              : `<div class="notice notice-info">
                  Please <a href="#/login"><strong>sign in with Google</strong></a> to open a tracked support ticket linked directly to your account and visible in both the web and Android Support Centre.
                </div>`
          }
        </div>

        ${
          signedIn
            ? `<div class="card stack-md">
                <h2 style="margin:0; font-size:1.3rem;">My Support Tickets</h2>
                ${
                  state.supportTickets.length
                    ? `<div class="stack-sm">
                        ${state.supportTickets
                          .map(
                            (t) => `
                          <div class="list-item" style="flex-direction:column; align-items:stretch;">
                            <div class="row-between">
                              <strong>${escapeHtml(t.subject)}</strong>
                              <span class="badge ${statusBadgeClass(t.status)}">${escapeHtml(formatStatusLabel(t.status))}</span>
                            </div>
                            <div class="subtle">${escapeHtml(t.category.replaceAll("_", " "))} · ${escapeHtml(formatTimestamp(t.createdAt))}${t.referenceId ? ` · Ref: ${escapeHtml(t.referenceId)}` : ""}</div>
                            <p style="margin:4px 0 0; font-size:0.92rem;">${escapeHtml(t.message)}</p>
                            ${
                              t.adminResponse
                                ? `<div class="notice notice-success" style="margin-top:8px;"><strong>Admin Reply:</strong> ${escapeHtml(t.adminResponse)}</div>`
                                : ""
                            }
                          </div>`
                          )
                          .join("")}
                      </div>`
                    : `<div class="empty-state">No support tickets submitted yet.</div>`
                }
              </div>`
            : ""
        }

        <div class="stack-sm">
          <h2 style="margin:0 0 6px; font-size:1.3rem;">Frequently Asked Questions</h2>
          ${SUPPORT_FAQS.map(
            (faq) => `
            <details class="faq-item">
              <summary>${escapeHtml(faq.q)}</summary>
              <div class="faq-body">${escapeHtml(faq.a)}</div>
            </details>`
          ).join("")}
        </div>
      </div>
    </section>
  `;
}

export function renderPrivacyView({ config }) {
  return `
    <section class="section">
      <div class="container stack-lg" style="max-width:860px;">
        <div>
          <span class="badge badge-purple">Privacy, Terms &amp; Compliance</span>
          <h1 style="margin:10px 0 6px;">CASHZONE Platform Policies</h1>
          <p class="muted" style="margin:0;">Pre-launch summary aligned with Kenya Data Protection Act (2019) workflows. Formal legal review is required before public launch.</p>
        </div>

        <div class="card stack-md">
          <h2 style="margin:0; font-size:1.25rem;">1. Shared Account &amp; Data Protection</h2>
          <p class="muted" style="margin:0;">
            Both the web platform and the CASHZONE Android app use Firebase Authentication (Google Sign-In) and a single Firestore database (<span class="mono">${escapeHtml(config.firestoreDatabaseId)}</span>). Access is restricted strictly to your authenticated user record and authorized administrators via Firestore security rules.
          </p>
        </div>

        <div class="card stack-md">
          <h2 style="margin:0; font-size:1.25rem;">2. Financial Separation &amp; Payout Transparency</h2>
          <ul style="margin:0; padding-left:20px; color:var(--ink-secondary); display:grid; gap:8px;">
            <li><strong>Earner Balance:</strong> Withdrawable points converted at the configured <span class="mono">pointsPerKes</span> rate upon manual administrator verification.</li>
            <li><strong>AD CREDITS:</strong> Non-transferable and non-withdrawable; cannot be converted into cash, M-Pesa, or PayPal payouts.</li>
            <li><strong>Advertising Wallet:</strong> Strictly reserved for Promoter sponsored campaigns and isolated from Earner rewards.</li>
            <li><strong>Payment Processing:</strong> M-Pesa and PayPal withdrawals are currently reviewed and paid manually by an administrator.</li>
          </ul>
        </div>

        <div class="card stack-md">
          <h2 style="margin:0; font-size:1.25rem;">3. Advertising Policy Notice</h2>
          <p class="muted" style="margin:0;">${escapeHtml(config.advertising.notice)}</p>
        </div>

        <div class="card stack-md">
          <h2 style="margin:0; font-size:1.25rem;">4. Data Access, Correction &amp; Deletion</h2>
          <p class="muted" style="margin:0;">
            Signed-in users can record consent choices and submit Data Access, Data Correction, or Account Deletion requests under <a href="#/profile">Profile &amp; Settings</a>. Immutable financial transaction and audit logs are retained where required for accounting and fraud prevention.
          </p>
        </div>
      </div>
    </section>
  `;
}
