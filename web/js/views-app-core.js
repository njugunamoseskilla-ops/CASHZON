import {
  escapeHtml,
  formatCountdown,
  formatKes,
  formatKesInt,
  formatPoints,
  formatStatusLabel,
  formatTimestamp,
  isSafeWebUrl,
  millisUntilNextMidnightEat,
  pointsToKes,
  statusBadgeClass,
  todayDateKeyEat,
} from "./utils.js";

const APP_NAV_ITEMS = [
  { route: "/dashboard", label: "Dashboard" },
  { route: "/checkin", label: "Daily Check-In" },
  { route: "/opportunities", label: "Opportunities" },
  { route: "/tasks", label: "Tasks" },
  { route: "/wallet", label: "Wallet & Referrals" },
  { route: "/withdraw", label: "Withdrawals" },
  { route: "/transactions", label: "Transactions" },
  { route: "/profile", label: "Profile & Settings" },
  { route: "/support", label: "Support Centre" },
  { route: "/download", label: "Android App" },
];

export function renderAppShell(route, state, innerHtml) {
  const profile = state.profile || {};
  const unread = (state.notifications || []).filter((n) => !n.read).length;
  const initials = (profile.displayName || state.user?.email || "CZ")
    .trim()
    .slice(0, 2)
    .toUpperCase();
  const safePhoto = profile.photoUrl && isSafeWebUrl(profile.photoUrl) ? profile.photoUrl : "";
  const roleLabel =
    profile.accountRole === "promoter"
      ? "Promoter"
      : profile.accountRole === "earner"
      ? "Earner"
      : "Member";

  return `
    <div class="app-shell">
      <aside class="app-sidebar" aria-label="Account navigation">
        <div class="sidebar-profile">
          <div class="avatar">
            ${safePhoto ? `<img src="${escapeHtml(safePhoto)}" alt="Account avatar" />` : escapeHtml(initials)}
          </div>
          <div style="min-width:0;">
            <div style="font-weight:700; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${escapeHtml(profile.displayName || "Member")}</div>
            <div class="subtle">${escapeHtml(roleLabel)} account</div>
          </div>
        </div>

        <nav class="sidebar-nav">
          ${APP_NAV_ITEMS.map((item) => {
            const active = route === item.route;
            const badge =
              item.route === "/profile" && unread > 0
                ? `<span class="badge badge-purple">${unread}</span>`
                : "";
            return `<a href="#${item.route}" class="sidebar-link ${active ? "active" : ""}">
              <span>${escapeHtml(item.label)}</span>${badge}
            </a>`;
          }).join("")}
        </nav>

        <button type="button" class="btn btn-outline btn-sm btn-block" data-action="sign-out" style="margin-top:auto;">
          Sign Out
        </button>
      </aside>

      <div class="app-main stack-lg">
        ${innerHtml}
      </div>
    </div>
  `;
}

export function renderDashboardView(state, config) {
  const profile = state.profile || {};
  const settings = state.settings;
  const today = todayDateKeyEat();
  const checkedInToday = profile.lastCheckInDate === today;
  const rate = Number(settings.pointsPerKes || 10);
  const availPts = Number(profile.pointsBalance || 0);
  const pendingPts = Number(profile.pendingPoints || 0);
  const totalPts = Number(profile.totalEarnedPoints || 0);
  const unread = (state.notifications || []).filter((n) => !n.read).length;
  const recentTx = (state.transactions || []).slice(0, 5);
  const activeAnn = (state.announcements || []).slice(0, 2);

  const promoterCard =
    profile.accountRole === "promoter"
      ? `<div class="card card-purple row-between wrap">
          <div class="stack-sm">
            <span class="badge" style="background:rgba(167,139,250,0.22); color:#f3e8ff;">Promoter Advertising Wallet</span>
            <h2 style="margin:0; color:#fff;">${escapeHtml(formatKesInt(state.advertisingWallet?.availableBalanceKes || 0))} Available</h2>
            <p style="margin:0; color:#d6daef; font-size:0.9rem;">
              Reserved: ${escapeHtml(formatKesInt(state.advertisingWallet?.reservedBalanceKes || 0))} · Spent: ${escapeHtml(formatKesInt(state.advertisingWallet?.totalSpentKes || 0))}. Manage campaign creation &amp; deposits in the Android app.
            </p>
          </div>
          <a href="#/download" class="btn btn-white btn-sm">Open Android App</a>
        </div>`
      : "";

  return `
    <div class="row-between">
      <div>
        <h1 class="page-title">Welcome back, ${escapeHtml((profile.displayName || "Member").split(" ")[0])}</h1>
        <p class="muted" style="margin:4px 0 0;">Live data synced with your CASHZONE Android account (${escapeHtml(rate)} pts = KES 1).</p>
      </div>
      <div class="row wrap">
        ${unread > 0 ? `<a href="#/profile" class="btn btn-soft btn-sm">${unread} unread notice${unread === 1 ? "" : "s"}</a>` : ""}
        <a href="#/withdraw" class="btn btn-primary btn-sm">Request Withdrawal</a>
      </div>
    </div>

    ${
      settings.appAnnouncement
        ? `<div class="notice notice-info"><strong>Announcement:</strong> ${escapeHtml(settings.appAnnouncement)}</div>`
        : ""
    }
    ${activeAnn
      .map(
        (a) =>
          `<div class="notice ${a.priority === "alert" ? "notice-warn" : "notice-info"}"><strong>${escapeHtml(a.title)}:</strong> ${escapeHtml(a.message)}</div>`
      )
      .join("")}

    ${profile.accountStatus !== "active" ? `<div class="notice notice-error"><strong>Account Status:</strong> Your account is currently suspended. Check Support Centre for assistance.</div>` : ""}

    <div class="grid-4">
      <div class="stat-card">
        <div class="stat-label">Available Balance</div>
        <div class="stat-value">${escapeHtml(formatPoints(availPts))} <span style="font-size:0.9rem; font-weight:600; color:var(--ink-secondary);">pts</span></div>
        <div class="stat-sub">≈ ${escapeHtml(formatKes(pointsToKes(availPts, rate)))}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Pending Hold</div>
        <div class="stat-value">${escapeHtml(formatPoints(pendingPts))} <span style="font-size:0.9rem; font-weight:600; color:var(--ink-secondary);">pts</span></div>
        <div class="stat-sub">Withdrawals in review</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Total Earned</div>
        <div class="stat-value">${escapeHtml(formatPoints(totalPts))} <span style="font-size:0.9rem; font-weight:600; color:var(--ink-secondary);">pts</span></div>
        <div class="stat-sub">Lifetime verified earnings</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Check-In Streak</div>
        <div class="stat-value">${escapeHtml(profile.checkInStreak || 0)} <span style="font-size:0.9rem; font-weight:600; color:var(--ink-secondary);">day${Number(profile.checkInStreak || 0) === 1 ? "" : "s"}</span></div>
        <div class="stat-sub">${checkedInToday ? "Claimed today (EAT)" : "Ready to claim today"}</div>
      </div>
    </div>

    ${promoterCard}

    <div class="grid-2">
      <div class="card card-lavender stack-md">
        <div class="row-between">
          <h3 style="margin:0;">Daily Check-In</h3>
          <span class="badge ${checkedInToday ? "badge-success" : "badge-pending"}">${checkedInToday ? "Claimed" : "Available"}</span>
        </div>
        <p class="muted" style="margin:0;">
          ${
            checkedInToday
              ? `Today's check-in (${escapeHtml(today)} EAT) is already recorded. Next reward resets in <strong class="mono" data-eat-countdown>${escapeHtml(formatCountdown(millisUntilNextMidnightEat()))}</strong>.`
              : `Claim today's streak reward now and add verified points directly to your shared wallet.`
          }
        </p>
        <div class="row wrap">
          <button type="button" class="btn btn-primary btn-sm" data-action="claim-checkin" ${checkedInToday || profile.accountStatus !== "active" ? "disabled" : ""}>
            ${checkedInToday ? "Already Claimed Today" : "Claim Daily Check-In"}
          </button>
          <a href="#/checkin" class="btn btn-outline btn-sm">View Streak History</a>
        </div>
      </div>

      <div class="card stack-md">
        <div class="row-between">
          <h3 style="margin:0;">Earning Opportunities</h3>
          <span class="badge badge-purple">${escapeHtml(state.campaigns.length)} campaigns · ${escapeHtml(state.tasks.length)} tasks</span>
        </div>
        <p class="muted" style="margin:0;">Browse approved promotional campaigns and tasks. Rewards are only credited after proof verification.</p>
        <div class="row wrap">
          <a href="#/opportunities" class="btn btn-primary btn-sm">Browse Campaigns</a>
          <a href="#/tasks" class="btn btn-outline btn-sm">Open Tasks</a>
        </div>
      </div>
    </div>

    <div class="card stack-md">
      <div class="row-between">
        <h3 style="margin:0;">Recent Transactions</h3>
        <a href="#/transactions" class="btn btn-soft btn-sm">View All</a>
      </div>
      ${
        recentTx.length
          ? `<div class="table-wrap">
              <table>
                <thead><tr><th>Activity</th><th>Amount</th><th>Status</th><th>Date (EAT)</th></tr></thead>
                <tbody>
                  ${recentTx
                    .map(
                      (tx) => `<tr>
                        <td><strong>${escapeHtml(tx.title)}</strong><div class="subtle">${escapeHtml(tx.type)}</div></td>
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
          : `<div class="empty-state">No transactions recorded yet. Claim your daily check-in to get started.</div>`
      }
    </div>

    <div class="notice notice-info">
      <strong>Advertising Policy:</strong> ${escapeHtml(config.advertising.notice)}
    </div>
  `;
}

export function renderCheckInView(state) {
  const profile = state.profile || {};
  const settings = state.settings;
  const today = todayDateKeyEat();
  const claimed = profile.lastCheckInDate === today;
  const basePts = Number(settings.dailyCheckInPoints || 50);
  const bonusPts = Number(settings.streakBonusPoints || 10);
  const nextStreakPreview = claimed ? Number(profile.checkInStreak || 1) : Number(profile.checkInStreak || 0) + 1;
  const bonusSteps = Math.max(0, Math.min(7, nextStreakPreview - 1));
  const todayReward = basePts + bonusSteps * bonusPts;

  return `
    <div>
      <h1 class="page-title">Daily Check-In</h1>
      <p class="muted" style="margin:4px 0 0;">Calendar resets daily at midnight East Africa Time (EAT / Africa/Nairobi). Today: <span class="mono">${escapeHtml(today)}</span>.</p>
    </div>

    <div class="card card-purple stack-md">
      <div class="row-between wrap">
        <div>
          <span class="badge" style="background:rgba(167,139,250,0.22); color:#f3e8ff;">Current Streak: ${escapeHtml(profile.checkInStreak || 0)} Days</span>
          <h2 style="margin:10px 0 4px; color:#fff;">${claimed ? "Today's Reward Claimed" : `Next Reward: +${escapeHtml(formatPoints(todayReward))} pts`}</h2>
          <p style="margin:0; color:#d6daef;">Base ${escapeHtml(basePts)} pts + streak bonus (${escapeHtml(bonusPts)} pts/day up to Day 8).</p>
        </div>
        <div style="text-align:right;">
          <div style="font-size:0.78rem; text-transform:uppercase; letter-spacing:0.05em; color:#c8cdef;">Resets In (EAT)</div>
          <div class="mono" style="font-size:1.7rem; font-weight:800;" data-eat-countdown>${escapeHtml(formatCountdown(millisUntilNextMidnightEat()))}</div>
        </div>
      </div>
      <div>
        <button type="button" class="btn btn-white" data-action="claim-checkin" ${claimed || profile.accountStatus !== "active" ? "disabled" : ""}>
          ${claimed ? "Come Back After Midnight EAT" : `Claim +${formatPoints(todayReward)} Points`}
        </button>
      </div>
    </div>

    <div class="card stack-md">
      <h3 style="margin:0;">Check-In History</h3>
      ${
        state.checkIns.length
          ? `<div class="table-wrap">
              <table>
                <thead><tr><th>Date (EAT)</th><th>Streak Day</th><th>Reward</th></tr></thead>
                <tbody>
                  ${state.checkIns
                    .map(
                      (c) => `<tr>
                        <td class="mono">${escapeHtml(c.dateKey)}</td>
                        <td>Day ${escapeHtml(c.streakDay)}</td>
                        <td style="font-weight:700; color:var(--emerald);">+${escapeHtml(formatPoints(c.rewardPoints))} pts</td>
                      </tr>`
                    )
                    .join("")}
                </tbody>
              </table>
            </div>`
          : `<div class="empty-state">No check-ins recorded yet. Claim your first reward above.</div>`
      }
    </div>
  `;
}

export function renderOpportunitiesView(state) {
  const filter = state.campaignPlatformFilter || "All";
  const platforms = ["All", "TikTok", "Instagram", "YouTube", "Facebook", "Website", "Other"];
  const rate = Math.max(1, Number(state.settings.pointsPerKes || 10));
  const filtered = state.campaigns.filter((c) => filter === "All" || c.platform === filter);
  const subByCampaign = new Map(state.campaignSubmissions.map((s) => [s.campaignId, s]));

  return `
    <div>
      <h1 class="page-title">Earning Opportunities</h1>
      <p class="muted" style="margin:4px 0 0;">Active approved promotional campaigns. Sponsored content must follow platform disclosure rules. Rewards are credited only after verification.</p>
    </div>

    <div class="pill-group" role="group" aria-label="Filter campaigns by platform">
      ${platforms
        .map(
          (p) => `<button type="button" class="pill-btn ${filter === p ? "active" : ""}" data-campaign-filter="${escapeHtml(p)}">${escapeHtml(p)}</button>`
        )
        .join("")}
    </div>

    ${
      filtered.length
        ? `<div class="grid-2">
            ${filtered
              .map((c) => {
                const slotsLeft = Math.max(0, Number(c.requiredParticipants || 0) - Number(c.approvedParticipantsCount || 0));
                const existing = subByCampaign.get(c.id);
                const isOwn = c.promoterUid === state.user?.uid;
                const pts = Number(c.rewardPerParticipantKes || 0) * rate;
                const safeTarget = isSafeWebUrl(c.targetUrl) ? c.targetUrl : "";
                return `
                  <article class="card stack-md">
                    <div class="row-between">
                      <span class="badge badge-purple">${escapeHtml(c.platform)}</span>
                      <span class="badge badge-success">${escapeHtml(formatKesInt(c.rewardPerParticipantKes))} · ${escapeHtml(formatPoints(pts))} pts</span>
                    </div>
                    <div>
                      <h3 style="margin:0 0 4px;">${escapeHtml(c.title)}</h3>
                      <div class="subtle">${escapeHtml(c.businessName)} · ${escapeHtml(c.campaignType)} · Sponsored</div>
                    </div>
                    <p class="muted" style="margin:0; font-size:0.92rem;">${escapeHtml(c.description)}</p>
                    <div class="row-between subtle">
                      <span>${escapeHtml(slotsLeft)} slots remaining</span>
                      <span class="badge ${statusBadgeClass(c.status)}">${escapeHtml(formatStatusLabel(c.status))}</span>
                    </div>
                    <div class="row wrap" style="margin-top:auto;">
                      ${
                        safeTarget
                          ? `<a href="${escapeHtml(safeTarget)}" target="_blank" rel="noopener noreferrer" class="btn btn-outline btn-sm">Open Link</a>`
                          : ""
                      }
                      ${
                        existing
                          ? `<span class="badge ${statusBadgeClass(existing.status)}">Submitted: ${escapeHtml(formatStatusLabel(existing.status))}</span>`
                          : isOwn
                          ? `<span class="badge badge-neutral">Your Campaign</span>`
                          : slotsLeft <= 0
                          ? `<span class="badge badge-neutral">Slots Filled</span>`
                          : `<button type="button" class="btn btn-primary btn-sm" data-open-campaign="${escapeHtml(c.id)}">View &amp; Submit Proof</button>`
                      }
                      <button type="button" class="btn btn-danger btn-sm" data-report-campaign="${escapeHtml(c.id)}">Report</button>
                    </div>
                  </article>
                `;
              })
              .join("")}
          </div>`
        : `<div class="empty-state">No active campaigns match "${escapeHtml(filter)}" right now. Check back soon.</div>`
    }

    <div class="card stack-md">
      <h3 style="margin:0;">My Campaign Submissions</h3>
      ${
        state.campaignSubmissions.length
          ? `<div class="table-wrap">
              <table>
                <thead><tr><th>Campaign</th><th>Reward</th><th>Status</th><th>Submitted</th></tr></thead>
                <tbody>
                  ${state.campaignSubmissions
                    .map(
                      (s) => `<tr>
                        <td><strong>${escapeHtml(s.campaignTitle)}</strong><div class="subtle">${escapeHtml(s.businessName)} · ${escapeHtml(s.platform)}</div></td>
                        <td>${escapeHtml(formatKesInt(s.rewardKes))} (${escapeHtml(formatPoints(s.rewardPoints))} pts)</td>
                        <td><span class="badge ${statusBadgeClass(s.status)}">${escapeHtml(formatStatusLabel(s.status))}</span>${s.adminNote ? `<div class="subtle">${escapeHtml(s.adminNote)}</div>` : ""}</td>
                        <td class="subtle">${escapeHtml(formatTimestamp(s.createdAt))}</td>
                      </tr>`
                    )
                    .join("")}
                </tbody>
              </table>
            </div>`
          : `<div class="empty-state">You have not submitted proof for any promotional campaigns yet.</div>`
      }
    </div>
  `;
}

export function renderTasksView(state) {
  const filter = state.taskCategoryFilter || "All";
  const cats = ["All", "Instagram", "TikTok", "YouTube", "Website", "Other"];
  const filtered = state.tasks.filter((t) => filter === "All" || t.category === filter);

  return `
    <div>
      <h1 class="page-title">Available Tasks</h1>
      <p class="muted" style="margin:4px 0 0;">Complete verified tasks and submit proof. Administrators review submissions before crediting points.</p>
    </div>

    <div class="pill-group" role="group" aria-label="Filter tasks by category">
      ${cats
        .map(
          (c) => `<button type="button" class="pill-btn ${filter === c ? "active" : ""}" data-task-filter="${escapeHtml(c)}">${escapeHtml(c)}</button>`
        )
        .join("")}
    </div>

    ${
      filtered.length
        ? `<div class="grid-2">
            ${filtered
              .map((t) => {
                const left = Math.max(0, Number(t.maxCompletions || 0) - Number(t.completionsCount || 0));
                const safeTarget = isSafeWebUrl(t.targetUrl) ? t.targetUrl : "";
                return `
                  <article class="card stack-md">
                    <div class="row-between">
                      <span class="badge badge-purple">${escapeHtml(t.category)}</span>
                      <span class="badge badge-success">+${escapeHtml(formatPoints(t.rewardPoints))} pts</span>
                    </div>
                    <h3 style="margin:0;">${escapeHtml(t.title)}</h3>
                    <p class="muted" style="margin:0; font-size:0.92rem;">${escapeHtml(t.description)}</p>
                    <div class="subtle">${escapeHtml(left)} of ${escapeHtml(t.maxCompletions)} slots remaining</div>
                    <div class="row wrap">
                      ${
                        safeTarget
                          ? `<a href="${escapeHtml(safeTarget)}" target="_blank" rel="noopener noreferrer" class="btn btn-outline btn-sm">Open Task</a>`
                          : ""
                      }
                      <button type="button" class="btn btn-primary btn-sm" data-open-task="${escapeHtml(t.id)}" ${left <= 0 ? "disabled" : ""}>
                        ${left <= 0 ? "Task Full" : "Submit Proof"}
                      </button>
                    </div>
                  </article>
                `;
              })
              .join("")}
          </div>`
        : `<div class="empty-state">No active tasks available in "${escapeHtml(filter)}" right now.</div>`
    }

    <div class="card stack-md">
      <h3 style="margin:0;">My Task Submissions</h3>
      ${
        state.taskSubmissions.length
          ? `<div class="table-wrap">
              <table>
                <thead><tr><th>Task</th><th>Reward</th><th>Status</th><th>Date (EAT)</th></tr></thead>
                <tbody>
                  ${state.taskSubmissions
                    .map(
                      (s) => `<tr>
                        <td><strong>${escapeHtml(s.taskTitle)}</strong><div class="subtle">${escapeHtml(s.taskCategory)}</div></td>
                        <td>+${escapeHtml(formatPoints(s.rewardPoints))} pts</td>
                        <td><span class="badge ${statusBadgeClass(s.status)}">${escapeHtml(formatStatusLabel(s.status))}</span>${s.adminNote ? `<div class="subtle">${escapeHtml(s.adminNote)}</div>` : ""}</td>
                        <td class="subtle">${escapeHtml(formatTimestamp(s.createdAt))}</td>
                      </tr>`
                    )
                    .join("")}
                </tbody>
              </table>
            </div>`
          : `<div class="empty-state">No task proof submissions yet.</div>`
      }
    </div>
  `;
}
