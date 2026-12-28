// Utility & formatting helpers mirrored from Android CashZoneFormatters.kt

const EAT_TIMEZONE = "Africa/Nairobi";

export function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

export function isSafeWebUrl(raw) {
  if (typeof raw !== "string") return false;
  const trimmed = raw.trim();
  if (!trimmed) return false;
  try {
    const parsed = new URL(trimmed);
    return parsed.protocol === "https:" || parsed.protocol === "http:";
  } catch {
    return false;
  }
}

export function isSafeHttpsUrl(raw) {
  if (typeof raw !== "string") return false;
  const trimmed = raw.trim();
  if (!trimmed) return false;
  try {
    const parsed = new URL(trimmed);
    return parsed.protocol === "https:";
  } catch {
    return false;
  }
}

export function isValidKenyanPhone(raw) {
  const digits = String(raw ?? "").replace(/\D/g, "");
  return digits.length >= 9 && digits.length <= 13;
}

export function todayDateKeyEat(date = new Date()) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: EAT_TIMEZONE,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(date);
  const y = parts.find((p) => p.type === "year")?.value ?? "2026";
  const m = parts.find((p) => p.type === "month")?.value ?? "01";
  const d = parts.find((p) => p.type === "day")?.value ?? "01";
  return `${y}-${m}-${d}`;
}

export function yesterdayDateKeyEat() {
  return todayDateKeyEat(new Date(Date.now() - 24 * 60 * 60 * 1000));
}

export function millisUntilNextMidnightEat() {
  const now = new Date();
  const [hh, mm, ss] = new Intl.DateTimeFormat("en-GB", {
    timeZone: EAT_TIMEZONE,
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
    hour12: false,
  })
    .format(now)
    .split(":")
    .map((n) => parseInt(n, 10) || 0);
  const elapsedMs = ((hh * 3600 + mm * 60 + ss) * 1000) + now.getMilliseconds();
  return Math.max(0, 24 * 60 * 60 * 1000 - elapsedMs);
}

export function formatCountdown(ms) {
  const total = Math.max(0, Math.floor(ms / 1000));
  const h = String(Math.floor(total / 3600)).padStart(2, "0");
  const m = String(Math.floor((total % 3600) / 60)).padStart(2, "0");
  const s = String(total % 60).padStart(2, "0");
  return `${h}:${m}:${s}`;
}

export function formatPoints(points) {
  const num = Number(points ?? 0);
  return new Intl.NumberFormat("en-US", { maximumFractionDigits: 0 }).format(num);
}

export function pointsToKes(points, pointsPerKes) {
  const rate = Math.max(1, Number(pointsPerKes || 10));
  return Number(points || 0) / rate;
}

export function formatKes(value) {
  const num = Number(value ?? 0);
  return `KES ${new Intl.NumberFormat("en-US", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(num)}`;
}

export function formatKesInt(value) {
  const num = Math.round(Number(value ?? 0));
  return `KES ${new Intl.NumberFormat("en-US", { maximumFractionDigits: 0 }).format(num)}`;
}

export function timestampToMillis(ts) {
  if (!ts) return 0;
  if (typeof ts.toMillis === "function") return ts.toMillis();
  if (typeof ts.seconds === "number") return ts.seconds * 1000;
  return 0;
}

export function formatTimestamp(ts) {
  const ms = timestampToMillis(ts);
  if (!ms) return "Just now";
  return new Intl.DateTimeFormat("en-GB", {
    timeZone: EAT_TIMEZONE,
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).format(new Date(ms));
}

export function generateReferralCode(uid) {
  const clean = String(uid ?? "")
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, "");
  const base = clean.length >= 6 ? clean.slice(0, 6) : clean.padEnd(6, "X");
  let hash = 0;
  for (let i = 0; i < String(uid).length; i += 1) {
    hash = ((hash << 5) - hash + String(uid).charCodeAt(i)) | 0;
  }
  const suffix = String((Math.abs(hash) % 90) + 10);
  return `CZ${base}${suffix}`.slice(0, 10);
}

export function formatStatusLabel(status) {
  const s = String(status ?? "pending").toLowerCase();
  if (s === "pending_approval") return "Pending Approval";
  if (s === "pending_verification") return "Pending Verification";
  if (s === "in_progress") return "In Progress";
  if (s === "in_review") return "In Review";
  return s.replaceAll("_", " ").replace(/\b\w/g, (c) => c.toUpperCase());
}

export function statusBadgeClass(status) {
  const s = String(status ?? "").toLowerCase();
  if (["active", "approved", "completed", "paid", "verified", "resolved"].includes(s)) {
    return "badge-success";
  }
  if (["pending", "pending_approval", "pending_verification", "in_progress", "in_review", "open", "paused"].includes(s)) {
    return "badge-pending";
  }
  if (["rejected", "cancelled", "suspended", "reversed"].includes(s)) {
    return "badge-error";
  }
  return "badge-neutral";
}

export function showToast(message, type = "info") {
  const root = document.getElementById("toast-root");
  if (!root) return;
  const node = document.createElement("div");
  node.className = `toast ${type}`;
  node.textContent = message;
  root.appendChild(node);
  setTimeout(() => {
    node.remove();
  }, 4200);
}

export function openModal({ title, bodyHtml, onMount }) {
  const root = document.getElementById("modal-root");
  if (!root) return;
  root.innerHTML = `
    <div class="modal-backdrop" id="active-modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="modal-title">
      <div class="modal-card">
        <div class="row-between" style="margin-bottom:16px;">
          <h3 id="modal-title" style="margin:0; font-size:1.25rem;">${escapeHtml(title)}</h3>
          <button type="button" class="btn btn-outline btn-sm" id="modal-close-btn" aria-label="Close modal">Close</button>
        </div>
        <div id="modal-body">${bodyHtml}</div>
      </div>
    </div>
  `;
  const close = () => {
    root.innerHTML = "";
  };
  root.querySelector("#modal-close-btn")?.addEventListener("click", close);
  root.querySelector("#active-modal-backdrop")?.addEventListener("click", (e) => {
    if (e.target.id === "active-modal-backdrop") close();
  });
  const onEsc = (e) => {
    if (e.key === "Escape") {
      close();
      document.removeEventListener("keydown", onEsc);
    }
  };
  document.addEventListener("keydown", onEsc);
  if (typeof onMount === "function") onMount(root, close);
}

export const SUPPORT_CATEGORIES = [
  { key: "general", label: "General Help" },
  { key: "issue", label: "Report an Issue" },
  { key: "payment_complaint", label: "Payment Complaint" },
  { key: "withdrawal_complaint", label: "Withdrawal Complaint" },
  { key: "campaign_dispute", label: "Campaign Dispute" },
  { key: "account_security", label: "Account Security" },
];

export const SUPPORT_FAQS = [
  {
    q: "Do the website and Android app share the same account and wallet?",
    a: "Yes. Both platforms connect to the exact same Firebase Authentication and named Firestore database. Sign in with the same Google account to see your live balance, check-ins, campaigns, and transaction history across devices.",
  },
  {
    q: "Are AD CREDITS withdrawable as cash?",
    a: "No. AD CREDITS are strictly non-transferable, non-withdrawable, and cannot be converted into cash, M-Pesa, or PayPal payouts. Your withdrawable Earner balance is tracked separately.",
  },
  {
    q: "How are M-Pesa deposits and withdrawals handled?",
    a: "Automated Safaricom Daraja STK Push / B2C webhooks are not yet live on a production server. Deposits stay Pending Verification and withdrawals are manually reviewed and paid by an administrator.",
  },
  {
    q: "Is PayPal withdrawal automatic?",
    a: "No. PayPal withdrawals are currently a manual administrator payout process — CASHZONE does not connect directly to the automated PayPal Payouts API.",
  },
  {
    q: "Do you reward cash-equivalent points for watching ads?",
    a: "No. Production advertising is currently disabled pending full policy review, and CASHZONE does not award cash-equivalent points or KES for viewing ads.",
  },
  {
    q: "Can I switch between Earner and Promoter?",
    a: "Yes. From Profile & Settings, submit a Role Change Request. An administrator reviews it without creating a duplicate account or losing your financial history.",
  },
];

export const DATA_REQUEST_TYPES = [
  { key: "data_access", label: "Data Access / Copy" },
  { key: "data_correction", label: "Data Correction" },
  { key: "account_deletion", label: "Account Deletion Request" },
];

export const DEFAULT_APP_SETTINGS = {
  pointsPerKes: 10,
  dailyCheckInPoints: 50,
  streakBonusPoints: 10,
  adRewardPoints: 20,
  dailyAdLimit: 5,
  adsEnabled: false,
  referralBonusPoints: 150,
  minWithdrawalKes: 100,
  dailyEarningLimitPoints: 2000,
  appAnnouncement: "",
};
