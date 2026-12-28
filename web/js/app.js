import { FirebaseService } from "./firebase-service.js";
import {
  DEFAULT_APP_SETTINGS,
  escapeHtml,
  formatCountdown,
  formatKesInt,
  formatPoints,
  millisUntilNextMidnightEat,
  openModal,
  showToast,
} from "./utils.js";
import {
  renderDownloadView,
  renderHomeView,
  renderLoginView,
  renderPrivacyView,
  renderPublicSupportView,
} from "./views-public.js";
import {
  renderAppShell,
  renderCheckInView,
  renderDashboardView,
  renderOpportunitiesView,
  renderTasksView,
} from "./views-app-core.js";
import {
  renderProfileView,
  renderTransactionsView,
  renderWalletView,
  renderWithdrawView,
} from "./views-app-account.js";

const config = window.CASHZONE_CONFIG;
const service = new FirebaseService(config);

const state = {
  authReady: false,
  user: null,
  profile: null,
  profileLoading: false,
  authError: "",
  settings: { ...DEFAULT_APP_SETTINGS },
  checkIns: [],
  transactions: [],
  notifications: [],
  tasks: [],
  taskSubmissions: [],
  campaigns: [],
  campaignSubmissions: [],
  referrals: [],
  withdrawals: [],
  announcements: [],
  adCreditWallet: null,
  advertisingWallet: null,
  roleChangeRequests: [],
  supportTickets: [],
  userConsent: null,
  dataRequests: [],
  campaignPlatformFilter: "All",
  taskCategoryFilter: "All",
  txFilter: "ALL",
};

const PROTECTED_ROUTES = new Set([
  "/dashboard",
  "/checkin",
  "/opportunities",
  "/tasks",
  "/wallet",
  "/withdraw",
  "/transactions",
  "/profile",
]);

let unsubscribeData = null;

function currentRoute() {
  const hash = window.location.hash.replace(/^#/, "");
  if (!hash || hash === "") return "/";
  return hash.startsWith("/") ? hash : `/${hash}`;
}

function navigate(route) {
  window.location.hash = `#${route}`;
}

function clearDataSubscriptions() {
  if (unsubscribeData) {
    unsubscribeData();
    unsubscribeData = null;
  }
  state.profile = null;
  state.checkIns = [];
  state.transactions = [];
  state.notifications = [];
  state.tasks = [];
  state.taskSubmissions = [];
  state.campaigns = [];
  state.campaignSubmissions = [];
  state.referrals = [];
  state.withdrawals = [];
  state.announcements = [];
  state.adCreditWallet = null;
  state.advertisingWallet = null;
  state.roleChangeRequests = [];
  state.supportTickets = [];
  state.userConsent = null;
  state.dataRequests = [];
}

function subscribeUser(user) {
  clearDataSubscriptions();
  state.profileLoading = true;
  render();

  service
    .ensureUserOnboarded(user)
    .then(() => {
      unsubscribeData = service.subscribeDashboardData(user.uid, {
        onSettings: (v) => { state.settings = v; render(); },
        onProfile: (v) => { state.profile = v; state.profileLoading = false; render(); },
        onCheckIns: (v) => { state.checkIns = v; render(); },
        onTransactions: (v) => { state.transactions = v; render(); },
        onNotifications: (v) => { state.notifications = v; render(); },
        onTasks: (v) => { state.tasks = v; render(); },
        onTaskSubmissions: (v) => { state.taskSubmissions = v; render(); },
        onCampaigns: (v) => { state.campaigns = v; render(); },
        onCampaignSubmissions: (v) => { state.campaignSubmissions = v; render(); },
        onReferrals: (v) => { state.referrals = v; render(); },
        onWithdrawals: (v) => { state.withdrawals = v; render(); },
        onAnnouncements: (v) => { state.announcements = v; render(); },
        onAdCreditWallet: (v) => { state.adCreditWallet = v; render(); },
        onAdvertisingWallet: (v) => { state.advertisingWallet = v; render(); },
        onRoleChangeRequests: (v) => { state.roleChangeRequests = v; render(); },
        onSupportTickets: (v) => { state.supportTickets = v; render(); },
        onUserConsent: (v) => { state.userConsent = v; render(); },
        onDataRequests: (v) => { state.dataRequests = v; render(); },
      });
    })
    .catch((err) => {
      state.profileLoading = false;
      state.authError = err?.message || "Could not load your CASHZONE account.";
      showToast(state.authError, "error");
      render();
    });
}

function updateChrome(route) {
  const dashLink = document.getElementById("nav-dashboard-link");
  const loginBtn = document.getElementById("header-login-btn");
  const ctaBtn = document.getElementById("header-cta-btn");
  const bannerRoot = document.getElementById("system-banner-root");

  if (dashLink) dashLink.hidden = !state.user;
  if (loginBtn) {
    if (state.user) {
      loginBtn.textContent = "Dashboard";
      loginBtn.setAttribute("href", "#/dashboard");
    } else {
      loginBtn.textContent = "Sign In";
      loginBtn.setAttribute("href", "#/login");
    }
  }
  if (ctaBtn) {
    ctaBtn.textContent = "Get Android App";
    ctaBtn.setAttribute("href", "#/download");
  }

  document.querySelectorAll("[data-nav]").forEach((el) => {
    el.classList.toggle("active", el.getAttribute("data-nav") === route);
  });

  const drawerPanel = document.getElementById("mobile-drawer-panel");
  if (drawerPanel) {
    drawerPanel.innerHTML = `
      <a href="#/" class="nav-link">Home</a>
      <a href="#/download" class="nav-link">Download Android App</a>
      <a href="#/support" class="nav-link">Support Centre</a>
      <a href="#/privacy" class="nav-link">Privacy &amp; Terms</a>
      ${
        state.user
          ? `<hr style="width:100%; border:none; border-top:1px solid var(--cool-border); margin:6px 0;" />
             <a href="#/dashboard" class="nav-link">Dashboard</a>
             <a href="#/checkin" class="nav-link">Daily Check-In</a>
             <a href="#/opportunities" class="nav-link">Opportunities</a>
             <a href="#/tasks" class="nav-link">Tasks</a>
             <a href="#/wallet" class="nav-link">Wallet &amp; Referrals</a>
             <a href="#/withdraw" class="nav-link">Withdrawals</a>
             <a href="#/transactions" class="nav-link">Transactions</a>
             <a href="#/profile" class="nav-link">Profile &amp; Settings</a>
             <button type="button" class="btn btn-outline btn-sm" data-action="sign-out" style="margin-top:8px;">Sign Out</button>`
          : `<a href="#/login" class="btn btn-primary btn-sm" style="margin-top:8px;">Sign In / Register</a>`
      }
    `;
  }

  if (bannerRoot) {
    if (!service.isConfigured()) {
      bannerRoot.innerHTML = `
        <div class="system-banner">
          <div class="container">
            <strong>Setup Pending:</strong> Add your Firebase Web App <span class="mono">apiKey</span> and <span class="mono">appId</span> in <span class="mono">web/config.js</span> to activate live Google Sign-In and shared Firestore sync. Public pages &amp; Android info work now.
          </div>
        </div>
      `;
    } else {
      bannerRoot.innerHTML = "";
    }
  }
}

function render() {
  const root = document.getElementById("app-root");
  if (!root) return;
  const route = currentRoute();
  updateChrome(route);

  if (PROTECTED_ROUTES.has(route) && !state.user) {
    root.innerHTML = renderLoginView({ state, config, service });
    bindEvents();
    return;
  }

  if (PROTECTED_ROUTES.has(route) && state.user && state.profileLoading) {
    root.innerHTML = `
      <div class="container section" style="text-align:center;">
        <span class="spinner" aria-hidden="true"></span>
        <p class="muted" style="margin-top:12px;">Syncing your CASHZONE account…</p>
      </div>
    `;
    return;
  }

  if (
    PROTECTED_ROUTES.has(route) &&
    state.user &&
    state.profile &&
    !["earner", "promoter"].includes(state.profile.accountRole)
  ) {
    root.innerHTML = renderLoginView({ state, config, service });
    bindEvents();
    return;
  }

  switch (route) {
    case "/":
      root.innerHTML = renderHomeView({ state, config });
      break;
    case "/login":
      if (state.user && ["earner", "promoter"].includes(state.profile?.accountRole)) {
        navigate("/dashboard");
        return;
      }
      root.innerHTML = renderLoginView({ state, config, service });
      break;
    case "/download":
      root.innerHTML = renderDownloadView({ config });
      break;
    case "/support":
      root.innerHTML = renderPublicSupportView({ state, config });
      break;
    case "/privacy":
      root.innerHTML = renderPrivacyView({ config });
      break;
    case "/dashboard":
      root.innerHTML = renderAppShell(route, state, renderDashboardView(state, config));
      break;
    case "/checkin":
      root.innerHTML = renderAppShell(route, state, renderCheckInView(state));
      break;
    case "/opportunities":
      root.innerHTML = renderAppShell(route, state, renderOpportunitiesView(state));
      break;
    case "/tasks":
      root.innerHTML = renderAppShell(route, state, renderTasksView(state));
      break;
    case "/wallet":
      root.innerHTML = renderAppShell(route, state, renderWalletView(state, config));
      break;
    case "/withdraw":
      root.innerHTML = renderAppShell(route, state, renderWithdrawView(state));
      break;
    case "/transactions":
      root.innerHTML = renderAppShell(route, state, renderTransactionsView(state));
      break;
    case "/profile":
      root.innerHTML = renderAppShell(route, state, renderProfileView(state));
      break;
    default:
      root.innerHTML = renderHomeView({ state, config });
  }

  bindEvents();
}

function bindEvents() {
  document.getElementById("google-signin-btn")?.addEventListener("click", async () => {
    state.authError = "";
    try {
      await service.signInWithGoogle();
    } catch (err) {
      state.authError = err?.message || "Google Sign-In failed. Check Authorized Domains in Firebase Console.";
      showToast(state.authError, "error");
      render();
    }
  });

  document.querySelectorAll("[data-select-role]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const role = btn.getAttribute("data-select-role");
      btn.disabled = true;
      try {
        await service.selectAccountRole(state.profile, role);
        showToast(`${role === "promoter" ? "Promoter" : "Earner"} account activated!`, "success");
        navigate("/dashboard");
      } catch (err) {
        showToast(err?.message || "Could not save account role.", "error");
        btn.disabled = false;
      }
    });
  });

  document.querySelectorAll('[data-action="sign-out"]').forEach((btn) => {
    btn.addEventListener("click", async () => {
      closeDrawer();
      await service.signOut();
      showToast("Signed out safely.");
      navigate("/");
    });
  });

  document.querySelectorAll('[data-action="claim-checkin"]').forEach((btn) => {
    btn.addEventListener("click", async () => {
      btn.disabled = true;
      try {
        const reward = await service.claimDailyCheckIn(state.profile, state.settings);
        showToast(`Daily check-in claimed: +${formatPoints(reward)} pts!`, "success");
      } catch (err) {
        showToast(err?.message || "Could not claim check-in.", "error");
        btn.disabled = false;
      }
    });
  });

  document.querySelectorAll('[data-action="mark-all-read"]').forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        await service.markAllNotificationsRead(state.notifications);
        showToast("All notifications marked as read.", "success");
      } catch (err) {
        showToast(err?.message || "Failed to update notifications.", "error");
      }
    });
  });

  document.querySelectorAll("[data-mark-read]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        await service.markNotificationRead(btn.getAttribute("data-mark-read"));
      } catch (err) {
        showToast(err?.message || "Failed to mark read.", "error");
      }
    });
  });

  document.querySelectorAll("[data-copy-text]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const text = btn.getAttribute("data-copy-text") || "";
      try {
        await navigator.clipboard.writeText(text);
        showToast(`Copied ${text}`, "success");
      } catch {
        showToast(`Code: ${text}`);
      }
    });
  });

  document.querySelectorAll("[data-campaign-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.campaignPlatformFilter = btn.getAttribute("data-campaign-filter");
      render();
    });
  });

  document.querySelectorAll("[data-task-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.taskCategoryFilter = btn.getAttribute("data-task-filter");
      render();
    });
  });

  document.querySelectorAll("[data-tx-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.txFilter = btn.getAttribute("data-tx-filter");
      render();
    });
  });

  document.querySelectorAll("[data-open-campaign]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const c = state.campaigns.find((item) => item.id === btn.getAttribute("data-open-campaign"));
      if (!c) return;
      openModal({
        title: c.title,
        bodyHtml: `
          <div class="stack-md">
            <div class="row wrap">
              <span class="badge badge-purple">${escapeHtml(c.platform)}</span>
              <span class="badge badge-success">${escapeHtml(formatKesInt(c.rewardPerParticipantKes))} reward</span>
              <span class="badge badge-neutral">Sponsored</span>
            </div>
            <div><strong>Instructions:</strong><p class="muted" style="margin:4px 0 0;">${escapeHtml(c.instructions)}</p></div>
            <form id="campaign-proof-form" class="stack-md">
              <div class="field">
                <label for="cp-text">Completion Proof (3–600 chars)</label>
                <textarea id="cp-text" class="textarea" minlength="3" maxlength="600" required placeholder="Describe what you completed or paste your handle/reference…"></textarea>
              </div>
              <div class="field">
                <label for="cp-url">Optional Proof Link (https://)</label>
                <input id="cp-url" type="url" class="input" maxlength="500" placeholder="https://..." />
              </div>
              <button type="submit" class="btn btn-primary btn-block">Submit Proof for Verification</button>
            </form>
          </div>
        `,
        onMount: (root, close) => {
          root.querySelector("#campaign-proof-form")?.addEventListener("submit", async (e) => {
            e.preventDefault();
            try {
              await service.submitCampaignProof(
                c,
                state.profile,
                state.settings,
                root.querySelector("#cp-text").value,
                root.querySelector("#cp-url").value
              );
              showToast("Campaign proof submitted for review!", "success");
              close();
            } catch (err) {
              showToast(err?.message || "Could not submit proof.", "error");
            }
          });
        },
      });
    });
  });

  document.querySelectorAll("[data-report-campaign]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const c = state.campaigns.find((item) => item.id === btn.getAttribute("data-report-campaign"));
      if (!c) return;
      openModal({
        title: `Report: ${c.title}`,
        bodyHtml: `
          <form id="report-campaign-form" class="stack-md">
            <p class="muted" style="margin:0;">Flag misleading instructions, undisclosed sponsorships, or policy violations for administrator review.</p>
            <div class="field">
              <label for="rc-reason">Reason (5–600 chars)</label>
              <textarea id="rc-reason" class="textarea" minlength="5" maxlength="600" required></textarea>
            </div>
            <button type="submit" class="btn btn-danger btn-block">Submit Report</button>
          </form>
        `,
        onMount: (root, close) => {
          root.querySelector("#report-campaign-form")?.addEventListener("submit", async (e) => {
            e.preventDefault();
            try {
              await service.reportCampaign(c, root.querySelector("#rc-reason").value);
              showToast("Campaign report submitted.", "success");
              close();
            } catch (err) {
              showToast(err?.message || "Failed to report campaign.", "error");
            }
          });
        },
      });
    });
  });

  document.querySelectorAll("[data-open-task]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const t = state.tasks.find((item) => item.id === btn.getAttribute("data-open-task"));
      if (!t) return;
      openModal({
        title: t.title,
        bodyHtml: `
          <form id="task-proof-form" class="stack-md">
            <p class="muted" style="margin:0;">${escapeHtml(t.description)}</p>
            <div class="field">
              <label for="tp-text">Proof Details (3–600 chars)</label>
              <textarea id="tp-text" class="textarea" minlength="3" maxlength="600" required placeholder="Share your completion confirmation or username…"></textarea>
            </div>
            <div class="field">
              <label for="tp-url">Optional Proof URL (https://)</label>
              <input id="tp-url" type="url" class="input" maxlength="500" placeholder="https://..." />
            </div>
            <button type="submit" class="btn btn-primary btn-block">Submit Task Proof</button>
          </form>
        `,
        onMount: (root, close) => {
          root.querySelector("#task-proof-form")?.addEventListener("submit", async (e) => {
            e.preventDefault();
            try {
              await service.submitTaskProof(
                t,
                state.profile,
                root.querySelector("#tp-text").value,
                root.querySelector("#tp-url").value
              );
              showToast("Task proof submitted for review!", "success");
              close();
            } catch (err) {
              showToast(err?.message || "Could not submit task proof.", "error");
            }
          });
        },
      });
    });
  });

  // Apply referral code
  document.getElementById("apply-referral-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      const owner = await service.applyReferralCode(
        state.profile,
        document.getElementById("referral-code-input").value,
        state.settings
      );
      showToast(`Linked to ${owner}'s referral code!`, "success");
    } catch (err) {
      showToast(err?.message || "Could not apply referral code.", "error");
    }
  });

  // Withdrawal form dynamic labels & preview
  const wdMethod = document.getElementById("wd-method");
  const wdDetailLabel = document.getElementById("wd-detail-label");
  const wdDetail = document.getElementById("wd-detail");
  const wdAmount = document.getElementById("wd-amount");
  const wdPreview = document.getElementById("wd-points-preview");
  const rate = Math.max(1, Number(state.settings.pointsPerKes || 10));

  wdMethod?.addEventListener("change", () => {
    const isPaypal = wdMethod.value === "paypal";
    if (wdDetailLabel) wdDetailLabel.textContent = isPaypal ? "PayPal Email Address" : "M-Pesa Phone Number";
    if (wdDetail) wdDetail.placeholder = isPaypal ? "you@example.com" : "e.g. 0712345678 or 254712345678";
  });

  wdAmount?.addEventListener("input", () => {
    const amt = Math.max(0, Math.floor(Number(wdAmount.value || 0)));
    if (wdPreview) wdPreview.textContent = `Required points: ${formatPoints(amt * rate)} pts`;
  });

  document.getElementById("withdrawal-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      await service.requestWithdrawal(
        state.profile,
        state.settings,
        wdMethod.value,
        wdDetail.value,
        wdAmount.value
      );
      showToast("Withdrawal request queued for manual review!", "success");
      e.target.reset();
    } catch (err) {
      showToast(err?.message || "Withdrawal request failed.", "error");
    }
  });

  // Profile updates
  document.getElementById("profile-name-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      await service.updateDisplayName(document.getElementById("profile-display-name").value);
      showToast("Display name updated.", "success");
    } catch (err) {
      showToast(err?.message || "Failed to update name.", "error");
    }
  });

  document.getElementById("role-change-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const nextRole = state.profile?.accountRole === "promoter" ? "earner" : "promoter";
    try {
      await service.requestRoleChange(
        state.profile,
        nextRole,
        document.getElementById("role-change-reason").value
      );
      showToast("Role change request submitted.", "success");
      e.target.reset();
    } catch (err) {
      showToast(err?.message || "Could not submit role request.", "error");
    }
  });

  document.getElementById("consent-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      await service.saveUserConsent({
        termsAccepted: document.getElementById("consent-terms").checked,
        privacyAccepted: document.getElementById("consent-privacy").checked,
        sponsoredDisclosureAccepted: document.getElementById("consent-disclosure").checked,
        marketingOptIn: document.getElementById("consent-marketing").checked,
      });
      showToast("Privacy consent preferences saved.", "success");
    } catch (err) {
      showToast(err?.message || "Could not save preferences.", "error");
    }
  });

  document.getElementById("data-request-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      await service.submitDataRequest(
        state.profile,
        document.getElementById("data-req-type").value,
        document.getElementById("data-req-details").value
      );
      showToast("Data rights request submitted.", "success");
      e.target.reset();
    } catch (err) {
      showToast(err?.message || "Could not submit request.", "error");
    }
  });

  document.getElementById("support-ticket-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      await service.submitSupportTicket(
        state.profile,
        document.getElementById("ticket-category").value,
        document.getElementById("ticket-subject").value,
        document.getElementById("ticket-message").value,
        document.getElementById("ticket-ref").value
      );
      showToast("Support ticket created.", "success");
      e.target.reset();
    } catch (err) {
      showToast(err?.message || "Could not create support ticket.", "error");
    }
  });
}

function closeDrawer() {
  const drawer = document.getElementById("mobile-drawer");
  const toggle = document.getElementById("menu-toggle");
  drawer?.classList.remove("open");
  drawer?.setAttribute("aria-hidden", "true");
  toggle?.setAttribute("aria-expanded", "false");
}

document.getElementById("menu-toggle")?.addEventListener("click", () => {
  const drawer = document.getElementById("mobile-drawer");
  const toggle = document.getElementById("menu-toggle");
  const open = !drawer?.classList.contains("open");
  drawer?.classList.toggle("open", open);
  drawer?.setAttribute("aria-hidden", String(!open));
  toggle?.setAttribute("aria-expanded", String(open));
});

document.getElementById("mobile-drawer")?.addEventListener("click", (e) => {
  if (e.target.id === "mobile-drawer" || e.target.closest("a")) closeDrawer();
});

window.addEventListener("hashchange", () => {
  closeDrawer();
  render();
  window.scrollTo({ top: 0, behavior: "instant" });
});

// Live EAT midnight countdown updater (no re-render thrashing)
setInterval(() => {
  const nodes = document.querySelectorAll("[data-eat-countdown]");
  if (!nodes.length) return;
  const text = formatCountdown(millisUntilNextMidnightEat());
  nodes.forEach((n) => {
    n.textContent = text;
  });
}, 1000);

async function bootstrap() {
  await service.init();
  service.onAuthChanged((user) => {
    state.authReady = true;
    state.user = user;
    state.authError = "";
    if (user) {
      subscribeUser(user);
    } else {
      clearDataSubscriptions();
      render();
    }
  });
  render();
}

bootstrap();
