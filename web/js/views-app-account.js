import {
  DATA_REQUEST_TYPES,
  escapeHtml,
  formatKes,
  formatKesInt,
  formatPoints,
  formatStatusLabel,
  formatTimestamp,
  pointsToKes,
  statusBadgeClass,
} from "./utils.js";

export function renderWalletView(state, config) {
  const profile = state.profile || {};
  const settings = state.settings;
  const rate = Math.max(1, Number(settings.pointsPerKes || 10));
  const availPts = Number(profile.pointsBalance || 0);
  const pendingPts = Number(profile.pendingPoints || 0);
  const totalPts = Number(profile.totalEarnedPoints || 0);
  const adCredits = Number(state.adCreditWallet?.creditsBalance || 0);

  return `
    <div class="row-between">
      <div>
        <h1 class="page-title">Wallet &amp; Referrals</h1>
        <p class="muted" style="margin:4px 0 0;">Unified ledger synced live with your Android app. Conversion rate: ${escapeHtml(rate)} pts = KES 1.</p>
      </div>
      <a href="#/withdraw" class="btn btn-primary btn-sm">Request Withdrawal</a>
    </div>

    <div class="card card-purple stack-md">
      <div class="row-between wrap">
        <div>
          <div style="font-size:0.82rem; text-transform:uppercase; letter-spacing:0.05em; color:#c8cdef;">Withdrawable Earner Balance</div>
          <div style="font-size:2.3rem; font-weight:800; line-height:1.15; margin-top:4px;">${escapeHtml(formatPoints(availPts))} pts</div>
          <div style="font-size:1rem; color:#e9d5ff;">Approximate value: ${escapeHtml(formatKes(pointsToKes(availPts, rate)))}</div>
        </div>
        <div class="stack-sm" style="text-align:right;">
          <div><span style="color:#c8cdef;">Pending Hold:</span> <strong>${escapeHtml(formatPoints(pendingPts))} pts</strong></div>
          <div><span style="color:#c8cdef;">Lifetime Earned:</span> <strong>${escapeHtml(formatPoints(totalPts))} pts</strong></div>
          <div><span style="color:#c8cdef;">Min Withdrawal:</span> <strong>${escapeHtml(formatKesInt(settings.minWithdrawalKes || 100))}</strong></div>
        </div>
      </div>
    </div>

    <div class="grid-2">
      <div class="card stack-sm">
        <div class="row-between">
          <h3 style="margin:0;">AD CREDITS (Separate)</h3>
          <span class="badge badge-neutral">Non-withdrawable</span>
        </div>
        <div style="font-size:1.5rem; font-weight:800;">${escapeHtml(formatPoints(adCredits))} credits</div>
        <p class="muted" style="margin:0; font-size:0.88rem;">${escapeHtml(config.advertising.notice)}</p>
      </div>

      ${
        profile.accountRole === "promoter"
          ? `<div class="card card-lavender stack-sm">
              <div class="row-between">
                <h3 style="margin:0;">Advertising Wallet</h3>
                <span class="badge badge-purple">Promoter</span>
              </div>
              <div style="font-size:1.5rem; font-weight:800;">${escapeHtml(formatKesInt(state.advertisingWallet?.availableBalanceKes || 0))}</div>
              <p class="muted" style="margin:0; font-size:0.88rem;">
                Reserved: ${escapeHtml(formatKesInt(state.advertisingWallet?.reservedBalanceKes || 0))} · Deposited: ${escapeHtml(formatKesInt(state.advertisingWallet?.totalDepositedKes || 0))}. Isolated from earner rewards.
              </p>
            </div>`
          : `<div class="card stack-sm">
              <div class="row-between">
                <h3 style="margin:0;">Payout Methods</h3>
                <span class="badge badge-pending">Manual Review</span>
              </div>
              <p class="muted" style="margin:0; font-size:0.9rem;">
                M-Pesa and PayPal withdrawals are processed manually by an administrator after verifying your request. Automated Daraja / PayPal Payouts APIs are not active yet.
              </p>
            </div>`
      }
    </div>

    <div class="card stack-md">
      <div class="row-between wrap">
        <div>
          <h3 style="margin:0;">Your Referral Code</h3>
          <p class="subtle" style="margin:4px 0 0;">Bonus per verified referral: ${escapeHtml(formatPoints(settings.referralBonusPoints || 150))} pts (admin reviewed).</p>
        </div>
        <div class="row">
          <span class="mono" style="font-size:1.2rem; font-weight:800; padding:8px 14px; border-radius:10px; background:var(--lavender-mist); color:var(--royal-purple);">${escapeHtml(profile.referralCode || "—")}</span>
          <button type="button" class="btn btn-soft btn-sm" data-copy-text="${escapeHtml(profile.referralCode || "")}">Copy Code</button>
        </div>
      </div>

      ${
        profile.referredByCode
          ? `<div class="notice notice-success">You linked referral code <strong class="mono">${escapeHtml(profile.referredByCode)}</strong>.</div>`
          : `<form id="apply-referral-form" class="row wrap" style="align-items:flex-end;">
              <div class="field" style="flex:1; min-width:220px;">
                <label for="referral-code-input">Have a friend's referral code?</label>
                <input id="referral-code-input" class="input mono" minlength="4" maxlength="16" placeholder="e.g. CZAB1234" required />
              </div>
              <button type="submit" class="btn btn-primary">Apply Code</button>
            </form>`
      }

      <div>
        <h4 style="margin:8px 0;">My Referrals (${state.referrals.length})</h4>
        ${
          state.referrals.length
            ? `<div class="table-wrap">
                <table>
                  <thead><tr><th>Member</th><th>Bonus</th><th>Status</th><th>Date (EAT)</th></tr></thead>
                  <tbody>
                    ${state.referrals
                      .map(
                        (r) => `<tr>
                          <td>${escapeHtml(r.referredName)}</td>
                          <td>${escapeHtml(formatPoints(r.bonusPoints))} pts</td>
                          <td><span class="badge ${statusBadgeClass(r.status)}">${escapeHtml(formatStatusLabel(r.status))}</span></td>
                          <td class="subtle">${escapeHtml(formatTimestamp(r.createdAt))}</td>
                        </tr>`
                      )
                      .join("")}
                  </tbody>
                </table>
              </div>`
            : `<div class="empty-state">No referrals recorded yet. Share your code above to invite friends.</div>`
        }
      </div>
    </div>
  `;
}

export function renderWithdrawView(state) {
  const profile = state.profile || {};
  const settings = state.settings;
  const rate = Math.max(1, Number(settings.pointsPerKes || 10));
  const minKes = Math.max(10, Number(settings.minWithdrawalKes || 100));
  const availPts = Number(profile.pointsBalance || 0);
  const maxKes = Math.floor(availPts / rate);

  return `
    <div>
      <h1 class="page-title">Withdrawal Requests</h1>
      <p class="muted" style="margin:4px 0 0;">Request M-Pesa or PayPal payouts from your verified earner balance. Minimum withdrawal: <strong>${escapeHtml(formatKesInt(minKes))}</strong>.</p>
    </div>

    <div class="notice notice-warn">
      <strong>Manual Payout Verification:</strong> Automated Safaricom Daraja B2C and PayPal Payouts APIs are not connected to a live server yet. Submitting a request places an exact points hold on your balance until an administrator manually verifies and processes the payout (or refunds the hold if rejected).
    </div>

    <div class="grid-2">
      <div class="card stack-md">
        <h3 style="margin:0;">New Withdrawal Request</h3>
        <div class="row-between subtle">
          <span>Available: <strong>${escapeHtml(formatPoints(availPts))} pts</strong> (≈ ${escapeHtml(formatKes(pointsToKes(availPts, rate)))})</span>
          <span>Rate: ${escapeHtml(rate)} pts = KES 1</span>
        </div>
        <form id="withdrawal-form" class="stack-md">
          <div class="field">
            <label for="wd-method">Payout Method</label>
            <select id="wd-method" class="select" required>
              <option value="mpesa">M-Pesa (Kenya Mobile Money)</option>
              <option value="paypal">PayPal Email</option>
            </select>
          </div>
          <div class="field">
            <label for="wd-detail" id="wd-detail-label">M-Pesa Phone Number</label>
            <input id="wd-detail" class="input" minlength="5" maxlength="160" required placeholder="e.g. 0712345678 or 254712345678" />
          </div>
          <div class="field">
            <label for="wd-amount">Amount in KES (max ${escapeHtml(maxKes)})</label>
            <input id="wd-amount" type="number" class="input" min="${escapeHtml(minKes)}" step="1" required placeholder="${escapeHtml(minKes)}" />
            <span class="subtle" id="wd-points-preview">Required points: 0 pts</span>
          </div>
          <button type="submit" class="btn btn-primary btn-block" ${profile.accountStatus !== "active" || maxKes < minKes ? "disabled" : ""}>
            ${maxKes < minKes ? `Need at least ${formatKesInt(minKes)} balance` : "Submit Withdrawal Request"}
          </button>
        </form>
      </div>

      <div class="card stack-md">
        <h3 style="margin:0;">Before You Request</h3>
        <ul style="margin:0; padding-left:20px; color:var(--ink-secondary); display:grid; gap:10px; font-size:0.92rem;">
          <li>Double-check your M-Pesa number or PayPal email before submitting — payout details cannot be edited once queued.</li>
          <li>Exact points are moved from <strong>Available Balance</strong> to <strong>Pending Hold</strong> atomically via Firestore batch write.</li>
          <li>If an administrator rejects a request, the held points are refunded back to your wallet.</li>
          <li>You can track every status change in both the web app and CASHZONE Android app.</li>
        </ul>
      </div>
    </div>

    <div class="card stack-md">
      <h3 style="margin:0;">Withdrawal History</h3>
      ${
        state.withdrawals.length
          ? `<div class="table-wrap">
              <table>
                <thead><tr><th>Method &amp; Destination</th><th>Amount</th><th>Status</th><th>Date (EAT)</th></tr></thead>
                <tbody>
                  ${state.withdrawals
                    .map(
                      (w) => `<tr>
                        <td><strong>${escapeHtml(w.method === "paypal" ? "PayPal" : "M-Pesa")}</strong><div class="subtle mono">${escapeHtml(w.paymentDetail)}</div></td>
                        <td><strong>${escapeHtml(formatKesInt(w.amountKes))}</strong><div class="subtle">${escapeHtml(formatPoints(w.amountPoints))} pts</div></td>
                        <td><span class="badge ${statusBadgeClass(w.status)}">${escapeHtml(formatStatusLabel(w.status))}</span>${w.adminNote ? `<div class="subtle">${escapeHtml(w.adminNote)}</div>` : ""}</td>
                        <td class="subtle">${escapeHtml(formatTimestamp(w.createdAt))}</td>
                      </tr>`
                    )
                    .join("")}
                </tbody>
              </table>
            </div>`
          : `<div class="empty-state">No withdrawal requests submitted yet.</div>`
      }
    </div>
  `;
}

export function renderTransactionsView(state) {
  const filter = state.txFilter || "ALL";
  const filters = [
    { key: "ALL", label: "All" },
    { key: "CHECK_IN", label: "Check-Ins" },
    { key: "TASK_REWARD", label: "Rewards" },
    { key: "REFERRAL_BONUS", label: "Referrals" },
    { key: "WITHDRAWAL", label: "Withdrawals" },
  ];

  const list = state.transactions.filter((tx) => {
    if (filter === "ALL") return true;
    if (filter === "WITHDRAWAL") return String(tx.type || "").startsWith("WITHDRAWAL_");
    return tx.type === filter;
  });

  return `
    <div>
      <h1 class="page-title">Transaction History</h1>
      <p class="muted" style="margin:4px 0 0;">Immutable points ledger synced directly with the CASHZONE Android app.</p>
    </div>

    <div class="pill-group" role="group" aria-label="Filter transactions">
      ${filters
        .map(
          (f) => `<button type="button" class="pill-btn ${filter === f.key ? "active" : ""}" data-tx-filter="${escapeHtml(f.key)}">${escapeHtml(f.label)}</button>`
        )
        .join("")}
    </div>

    <div class="card">
      ${
        list.length
          ? `<div class="table-wrap">
              <table>
                <thead><tr><th>Activity</th><th>Type</th><th>Amount</th><th>Status</th><th>Date (EAT)</th></tr></thead>
                <tbody>
                  ${list
                    .map(
                      (tx) => `<tr>
                        <td><strong>${escapeHtml(tx.title)}</strong>${tx.referenceId ? `<div class="subtle mono">${escapeHtml(tx.referenceId)}</div>` : ""}</td>
                        <td><span class="badge badge-neutral">${escapeHtml(tx.type)}</span></td>
                        <td style="font-weight:700; color:${Number(tx.pointsAmount || 0) >= 0 ? "var(--emerald)" : "var(--rose)"};">
                          ${Number(tx.pointsAmount || 0) >= 0 ? "+" : ""}${escapeHtml(formatPoints(tx.pointsAmount))} pts
                        </td>
                        <td><span class="badge ${statusBadgeClass(tx.status)}">${escapeHtml(formatStatusLabel(tx.status))}</span></td>
                        <td class="subtle">${escapeHtml(formatTimestamp(tx.createdAt))}</td>
                      </tr>`
                    )
                    .join("")}
                </tbody>
              </table>
            </div>`
          : `<div class="empty-state">No transactions found for this filter.</div>`
      }
    </div>
  `;
}

export function renderProfileView(state) {
  const profile = state.profile || {};
  const consent = state.userConsent || {};
  const unread = (state.notifications || []).filter((n) => !n.read).length;
  const targetRole = profile.accountRole === "promoter" ? "earner" : "promoter";

  return `
    <div class="row-between">
      <div>
        <h1 class="page-title">Profile &amp; Settings</h1>
        <p class="muted" style="margin:4px 0 0;">Manage your shared profile, notifications, role requests, and Kenya DPA privacy preferences.</p>
      </div>
      <button type="button" class="btn btn-outline btn-sm" data-action="sign-out">Sign Out</button>
    </div>

    <div class="grid-2">
      <div class="card stack-md">
        <h3 style="margin:0;">Account Profile</h3>
        <form id="profile-name-form" class="stack-md">
          <div class="field">
            <label for="profile-display-name">Display Name</label>
            <input id="profile-display-name" class="input" minlength="1" maxlength="80" required value="${escapeHtml(profile.displayName || "")}" />
          </div>
          <div class="field">
            <label>Email (Google Account)</label>
            <input class="input" value="${escapeHtml(profile.email || state.user?.email || "")}" disabled />
          </div>
          <div class="row wrap">
            <span class="badge badge-purple">Role: ${escapeHtml(profile.accountRole || "unset")}</span>
            <span class="badge ${statusBadgeClass(profile.accountStatus)}">Status: ${escapeHtml(formatStatusLabel(profile.accountStatus))}</span>
            <span class="badge badge-neutral mono">Code: ${escapeHtml(profile.referralCode || "—")}</span>
          </div>
          <button type="submit" class="btn btn-primary btn-sm">Save Display Name</button>
        </form>
      </div>

      <div class="card stack-md">
        <h3 style="margin:0;">Request Account Role Change</h3>
        <p class="muted" style="margin:0; font-size:0.9rem;">
          Switch between Earner and Promoter without creating duplicate accounts or losing financial records.
        </p>
        ${
          ["earner", "promoter"].includes(profile.accountRole)
            ? `<form id="role-change-form" class="stack-md">
                <div class="field">
                  <label for="role-change-reason">Reason to switch to <strong>${escapeHtml(targetRole)}</strong></label>
                  <textarea id="role-change-reason" class="textarea" minlength="5" maxlength="400" required placeholder="Briefly tell the admin why you'd like to switch roles…"></textarea>
                </div>
                <button type="submit" class="btn btn-soft btn-sm">Request Switch to ${escapeHtml(formatStatusLabel(targetRole))}</button>
              </form>`
            : `<a href="#/login" class="btn btn-primary btn-sm">Complete Role Selection</a>`
        }
        ${
          state.roleChangeRequests.length
            ? `<div class="stack-sm">
                ${state.roleChangeRequests
                  .slice(0, 3)
                  .map(
                    (r) => `<div class="subtle row-between">
                      <span>${escapeHtml(r.currentRole)} → ${escapeHtml(r.requestedRole)}</span>
                      <span class="badge ${statusBadgeClass(r.status)}">${escapeHtml(formatStatusLabel(r.status))}</span>
                    </div>`
                  )
                  .join("")}
              </div>`
            : ""
        }
      </div>
    </div>

    <div class="card stack-md">
      <div class="row-between">
        <h3 style="margin:0;">Notifications (${unread} unread)</h3>
        ${unread > 0 ? `<button type="button" class="btn btn-soft btn-sm" data-action="mark-all-read">Mark All Read</button>` : ""}
      </div>
      ${
        state.notifications.length
          ? `<div class="stack-sm">
              ${state.notifications
                .slice(0, 20)
                .map(
                  (n) => `<div class="list-item ${n.read ? "" : "unread"}">
                    <div>
                      <strong>${escapeHtml(n.title)}</strong>
                      <p class="muted" style="margin:4px 0 0; font-size:0.9rem;">${escapeHtml(n.body)}</p>
                      <div class="subtle" style="margin-top:4px;">${escapeHtml(n.category)} · ${escapeHtml(formatTimestamp(n.createdAt))}</div>
                    </div>
                    ${
                      n.read
                        ? `<span class="badge badge-neutral">Read</span>`
                        : `<button type="button" class="btn btn-outline btn-sm" data-mark-read="${escapeHtml(n.id)}">Mark Read</button>`
                    }
                  </div>`
                )
                .join("")}
            </div>`
          : `<div class="empty-state">You have no notifications yet.</div>`
      }
    </div>

    <div class="grid-2">
      <div class="card stack-md">
        <h3 style="margin:0;">Privacy &amp; Consent Preferences</h3>
        <form id="consent-form" class="stack-sm">
          <label class="checkbox-row">
            <input type="checkbox" id="consent-terms" ${consent.termsAccepted ? "checked" : ""} />
            <span>I accept the CASHZONE Terms &amp; Conditions.</span>
          </label>
          <label class="checkbox-row">
            <input type="checkbox" id="consent-privacy" ${consent.privacyAccepted ? "checked" : ""} />
            <span>I acknowledge the Privacy Notice (Kenya DPA 2019 alignment).</span>
          </label>
          <label class="checkbox-row">
            <input type="checkbox" id="consent-disclosure" ${consent.sponsoredDisclosureAccepted ? "checked" : ""} />
            <span>I agree to follow sponsored-content disclosure rules.</span>
          </label>
          <label class="checkbox-row">
            <input type="checkbox" id="consent-marketing" ${consent.marketingOptIn ? "checked" : ""} />
            <span>Optional: receive product announcements and updates.</span>
          </label>
          <button type="submit" class="btn btn-primary btn-sm" style="margin-top:6px;">Save Preferences</button>
        </form>
      </div>

      <div class="card stack-md">
        <h3 style="margin:0;">Data Rights Requests (Kenya DPA)</h3>
        <form id="data-request-form" class="stack-md">
          <div class="field">
            <label for="data-req-type">Request Type</label>
            <select id="data-req-type" class="select" required>
              ${DATA_REQUEST_TYPES.map((t) => `<option value="${escapeHtml(t.key)}">${escapeHtml(t.label)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label for="data-req-details">Details</label>
            <textarea id="data-req-details" class="textarea" minlength="5" maxlength="1000" required placeholder="Explain what personal data you want accessed, corrected, or deleted…"></textarea>
          </div>
          <button type="submit" class="btn btn-outline btn-sm">Submit Data Request</button>
        </form>
        ${
          state.dataRequests.length
            ? `<div class="stack-sm">
                ${state.dataRequests
                  .map(
                    (r) => `<div class="subtle row-between">
                      <span>${escapeHtml(r.requestType.replaceAll("_", " "))}</span>
                      <span class="badge ${statusBadgeClass(r.status)}">${escapeHtml(formatStatusLabel(r.status))}</span>
                    </div>`
                  )
                  .join("")}
              </div>`
            : ""
        }
      </div>
    </div>
  `;
}
