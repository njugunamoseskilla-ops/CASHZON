// Shared Firebase Web SDK (v11 modular) service connected to the EXACT same
// Firebase project & named Firestore database as the CASHZONE Android application.
//
// Zero private credentials or admin secrets live here. Security is enforced server-side
// by /firestore.rules.

import {
  DEFAULT_APP_SETTINGS,
  generateReferralCode,
  isSafeWebUrl,
  todayDateKeyEat,
  yesterdayDateKeyEat,
  timestampToMillis,
} from "./utils.js";

const FIREBASE_SDK_VERSION = "11.1.0";

export class FirebaseService {
  constructor(config) {
    this.config = config;
    this.initialized = false;
    this.auth = null;
    this.db = null;
    this.authMod = null;
    this.fsMod = null;
    this.initError = "";
  }

  isConfigured() {
    const fb = this.config?.firebase || {};
    return Boolean(
      fb.apiKey &&
        fb.apiKey.trim() &&
        fb.appId &&
        fb.appId.trim() &&
        fb.projectId &&
        fb.authDomain &&
        this.config?.firestoreDatabaseId
    );
  }

  async init() {
    if (this.initialized) return true;
    if (!this.isConfigured()) {
      this.initError =
        "Firebase Web App credentials are not configured yet in web/config.js. Register a Web App for project gen-lang-client-0153204704 in Firebase Console to enable live sign-in and database sync.";
      return false;
    }

    try {
      const [appMod, authMod, fsMod] = await Promise.all([
        import(`https://www.gstatic.com/firebasejs/${FIREBASE_SDK_VERSION}/firebase-app.js`),
        import(`https://www.gstatic.com/firebasejs/${FIREBASE_SDK_VERSION}/firebase-auth.js`),
        import(`https://www.gstatic.com/firebasejs/${FIREBASE_SDK_VERSION}/firebase-firestore.js`),
      ]);

      const app = appMod.getApps().length
        ? appMod.getApp()
        : appMod.initializeApp(this.config.firebase);

      this.auth = authMod.getAuth(app);
      // Connect explicitly to the SAME named Firestore database as Android!
      this.db = fsMod.getFirestore(app, this.config.firestoreDatabaseId);
      this.authMod = authMod;
      this.fsMod = fsMod;
      this.initialized = true;
      this.initError = "";
      return true;
    } catch (err) {
      this.initError = err?.message || "Failed to initialize Firebase Web SDK.";
      return false;
    }
  }

  onAuthChanged(cb) {
    if (!this.initialized) {
      cb(null);
      return () => {};
    }
    return this.authMod.onAuthStateChanged(this.auth, cb);
  }

  async signInWithGoogle() {
    await this.init();
    if (!this.initialized) throw new Error(this.initError);
    const provider = new this.authMod.GoogleAuthProvider();
    provider.setCustomParameters({ prompt: "select_account" });
    try {
      const res = await this.authMod.signInWithPopup(this.auth, provider);
      return res.user;
    } catch (err) {
      if (err?.code === "auth/popup-blocked") {
        await this.authMod.signInWithRedirect(this.auth, provider);
        return null;
      }
      throw err;
    }
  }

  async signOut() {
    if (!this.initialized) return;
    await this.authMod.signOut(this.auth);
  }

  requireUid() {
    const uid = this.auth?.currentUser?.uid;
    if (!uid) throw new Error("Please sign in with Google to continue.");
    return uid;
  }

  async ensureUserOnboarded(user) {
    const { doc, getDoc, writeBatch, serverTimestamp, collection } = this.fsMod;
    const uid = user.uid;
    const userRef = doc(this.db, "users", uid);
    const snap = await getDoc(userRef);

    if (!snap.exists()) {
      const rawName = (user.displayName || "").trim();
      const safeName = (rawName || (user.email ? user.email.split("@")[0] : "Member")).slice(0, 80);
      const email = String(user.email || "").slice(0, 160);
      const photo = user.photoURL && isSafeWebUrl(user.photoURL) ? user.photoURL.slice(0, 500) : null;
      const refCode = generateReferralCode(uid);

      const profile = {
        userId: uid,
        email,
        displayName: safeName,
        referralCode: refCode,
        accountRole: "",
        referredByCode: "",
        referredByUid: "",
        accountStatus: "active",
        pointsBalance: 0,
        pendingPoints: 0,
        totalEarnedPoints: 0,
        todayEarnedPoints: 0,
        dailyEarnedDate: "",
        lastCheckInDate: "",
        checkInStreak: 0,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      if (photo) profile.photoUrl = photo;

      const batch = writeBatch(this.db);
      batch.set(userRef, profile);
      batch.set(doc(this.db, "referral_codes", refCode), {
        ownerUid: uid,
        ownerDisplayName: safeName,
        createdAt: serverTimestamp(),
      });
      const notifRef = doc(collection(this.db, "users", uid, "notifications"));
      batch.set(notifRef, {
        userId: uid,
        title: "Welcome to CASHZONE!",
        body: "Your web and Android account are synced. Claim your daily check-in and explore verified opportunities.",
        category: "welcome",
        read: false,
        createdAt: serverTimestamp(),
      });
      await batch.commit();
    }
  }

  subscribeDashboardData(userId, handlers) {
    const { doc, collection, query, where, onSnapshot } = this.fsMod;
    const unsubs = [];

    const safeSnap = (label, ref, onData, onErr) => {
      const unsub = onSnapshot(
        ref,
        (snap) => onData(snap),
        (err) => {
          console.warn(`[CASHZONE] ${label} listener error:`, err?.message || err);
          if (onErr) onErr(err);
        }
      );
      unsubs.push(unsub);
    };

    const mapList = (snap, sortKey = "createdAt") =>
      snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => timestampToMillis(b[sortKey]) - timestampToMillis(a[sortKey]));

    safeSnap("settings", doc(this.db, "settings", "app"), (snap) => {
      handlers.onSettings(snap.exists() ? { ...DEFAULT_APP_SETTINGS, ...snap.data() } : { ...DEFAULT_APP_SETTINGS });
    });

    safeSnap("profile", doc(this.db, "users", userId), (snap) => {
      handlers.onProfile(snap.exists() ? { id: snap.id, ...snap.data() } : null);
    });

    safeSnap("checkIns", collection(this.db, "users", userId, "check_ins"), (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => String(b.dateKey || "").localeCompare(String(a.dateKey || "")));
      handlers.onCheckIns(list);
    });

    safeSnap("transactions", collection(this.db, "users", userId, "transactions"), (snap) => {
      handlers.onTransactions(mapList(snap));
    });

    safeSnap("notifications", collection(this.db, "users", userId, "notifications"), (snap) => {
      handlers.onNotifications(mapList(snap));
    });

    safeSnap("tasks", query(collection(this.db, "tasks"), where("active", "==", true)), (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => Number(b.rewardPoints || 0) - Number(a.rewardPoints || 0));
      handlers.onTasks(list);
    });

    safeSnap(
      "taskSubmissions",
      query(collection(this.db, "task_submissions"), where("userId", "==", userId)),
      (snap) => handlers.onTaskSubmissions(mapList(snap))
    );

    safeSnap(
      "campaigns",
      query(collection(this.db, "campaigns"), where("status", "==", "active")),
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => Number(b.rewardPerParticipantKes || 0) - Number(a.rewardPerParticipantKes || 0));
        handlers.onCampaigns(list);
      }
    );

    safeSnap(
      "campaignSubmissions",
      query(collection(this.db, "campaign_submissions"), where("earnerUid", "==", userId)),
      (snap) => handlers.onCampaignSubmissions(mapList(snap))
    );

    safeSnap(
      "referrals",
      query(collection(this.db, "referrals"), where("referrerUid", "==", userId)),
      (snap) => handlers.onReferrals(mapList(snap))
    );

    safeSnap(
      "withdrawals",
      query(collection(this.db, "withdrawals"), where("userId", "==", userId)),
      (snap) => handlers.onWithdrawals(mapList(snap))
    );

    safeSnap(
      "announcements",
      query(collection(this.db, "announcements"), where("active", "==", true)),
      (snap) => handlers.onAnnouncements(mapList(snap))
    );

    safeSnap(
      "adCreditWallet",
      doc(this.db, "ad_credit_wallets", userId),
      (snap) => handlers.onAdCreditWallet(snap.exists() ? { id: snap.id, ...snap.data() } : null)
    );

    safeSnap(
      "advertisingWallet",
      doc(this.db, "advertising_wallets", userId),
      (snap) => handlers.onAdvertisingWallet(snap.exists() ? { id: snap.id, ...snap.data() } : null)
    );

    safeSnap(
      "roleChangeRequests",
      query(collection(this.db, "role_change_requests"), where("userId", "==", userId)),
      (snap) => handlers.onRoleChangeRequests(mapList(snap))
    );

    safeSnap(
      "supportTickets",
      query(collection(this.db, "support_tickets"), where("userId", "==", userId)),
      (snap) => handlers.onSupportTickets(mapList(snap))
    );

    safeSnap(
      "userConsent",
      doc(this.db, "user_consents", userId),
      (snap) => handlers.onUserConsent(snap.exists() ? { id: snap.id, ...snap.data() } : null)
    );

    safeSnap(
      "dataRequests",
      query(collection(this.db, "data_requests"), where("userId", "==", userId)),
      (snap) => handlers.onDataRequests(mapList(snap))
    );

    return () => {
      unsubs.forEach((fn) => {
        try {
          fn();
        } catch {
          // ignore teardown errors
        }
      });
    };
  }

  async selectAccountRole(profile, role) {
    const { doc, writeBatch, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    if (!["earner", "promoter"].includes(role)) throw new Error("Choose Earner or Promoter.");
    if (profile?.accountRole === "earner" || profile?.accountRole === "promoter") {
      throw new Error("Account role is already set. Request a role change from Profile.");
    }
    const userRef = doc(this.db, "users", uid);
    const batch = writeBatch(this.db);
    batch.update(userRef, { accountRole: role, updatedAt: serverTimestamp() });

    if (role === "promoter") {
      batch.set(doc(this.db, "promoter_profiles", uid), {
        userId: uid,
        businessName: (profile?.displayName || "My Business").slice(0, 100),
        businessCategory: "Other",
        websiteUrl: "",
        contactPhone: "",
        bio: "",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      batch.set(doc(this.db, "advertising_wallets", uid), {
        userId: uid,
        availableBalanceKes: 0,
        reservedBalanceKes: 0,
        totalDepositedKes: 0,
        totalSpentKes: 0,
        totalRefundedKes: 0,
        updatedAt: serverTimestamp(),
      });
    }

    batch.set(doc(collection(this.db, "users", uid, "notifications")), {
      userId: uid,
      title: role === "promoter" ? "Promoter account activated" : "Earner account activated",
      body:
        role === "promoter"
          ? "Your business advertising wallet is ready. Use the Android app to manage and submit campaigns."
          : "Explore daily check-ins, social tasks, and approved promotional campaigns.",
      category: "role",
      read: false,
      createdAt: serverTimestamp(),
    });
    await batch.commit();
  }

  async claimDailyCheckIn(profile, settings) {
    const { doc, writeBatch, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    const today = todayDateKeyEat();
    if (profile.accountStatus !== "active") {
      throw new Error("Your account is currently suspended.");
    }
    if (profile.lastCheckInDate === today) {
      throw new Error("You have already claimed today's check-in reward.");
    }

    const yesterday = yesterdayDateKeyEat();
    const nextStreak = profile.lastCheckInDate === yesterday ? Number(profile.checkInStreak || 0) + 1 : 1;
    const bonusSteps = Math.max(0, Math.min(7, nextStreak - 1));
    const reward = Math.max(
      1,
      Math.floor(Number(settings.dailyCheckInPoints || 50) + bonusSteps * Number(settings.streakBonusPoints || 10))
    );
    const todayEarned =
      profile.dailyEarnedDate === today ? Number(profile.todayEarnedPoints || 0) + reward : reward;

    const userRef = doc(this.db, "users", uid);
    const batch = writeBatch(this.db);
    batch.set(doc(this.db, "users", uid, "check_ins", today), {
      userId: uid,
      dateKey: today,
      rewardPoints: reward,
      streakDay: nextStreak,
      createdAt: serverTimestamp(),
    });
    batch.update(userRef, {
      pointsBalance: Number(profile.pointsBalance || 0) + reward,
      totalEarnedPoints: Number(profile.totalEarnedPoints || 0) + reward,
      todayEarnedPoints: todayEarned,
      dailyEarnedDate: today,
      lastCheckInDate: today,
      lastCheckInAt: serverTimestamp(),
      checkInStreak: nextStreak,
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(collection(this.db, "users", uid, "transactions")), {
      userId: uid,
      type: "CHECK_IN",
      title: `Daily Check-In (Day ${nextStreak})`,
      pointsAmount: reward,
      status: "completed",
      referenceId: today,
      createdAt: serverTimestamp(),
    });
    batch.set(doc(collection(this.db, "users", uid, "notifications")), {
      userId: uid,
      title: `Check-in claimed: +${reward} pts`,
      body: `Streak Day ${nextStreak} recorded. Come back after midnight EAT for your next reward.`,
      category: "checkin",
      read: false,
      createdAt: serverTimestamp(),
    });
    await batch.commit();
    return reward;
  }

  async submitTaskProof(task, profile, proofText, proofUrl) {
    const { doc, writeBatch, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    const cleanProof = String(proofText || "").trim();
    const cleanUrl = String(proofUrl || "").trim();

    if (profile.accountStatus !== "active") throw new Error("Your account is suspended.");
    if (cleanProof.length < 3 || cleanProof.length > 600) {
      throw new Error("Proof details must be between 3 and 600 characters.");
    }
    if (cleanUrl && !isSafeWebUrl(cleanUrl)) {
      throw new Error("Optional proof link must start with https:// or http://.");
    }
    if (Number(task.completionsCount || 0) >= Number(task.maxCompletions || 0)) {
      throw new Error("This task has reached its maximum completions.");
    }

    const payload = {
      taskId: task.id,
      taskTitle: String(task.title || "").slice(0, 120),
      taskCategory: String(task.category || "Other").slice(0, 40),
      userId: uid,
      userDisplayName: String(profile.displayName || "Member").slice(0, 80),
      rewardPoints: Math.floor(Number(task.rewardPoints || 1)),
      proofText: cleanProof,
      status: "pending",
      adminNote: "",
      reviewedBy: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (cleanUrl) payload.proofUrl = cleanUrl.slice(0, 500);

    const batch = writeBatch(this.db);
    batch.set(doc(collection(this.db, "task_submissions")), payload);
    batch.set(doc(collection(this.db, "users", uid, "notifications")), {
      userId: uid,
      title: "Task proof submitted",
      body: `Your proof for "${String(task.title || "").slice(0, 80)}" is pending administrator verification.`,
      category: "task",
      read: false,
      createdAt: serverTimestamp(),
    });
    await batch.commit();
  }

  async submitCampaignProof(campaign, profile, settings, proofText, proofUrl) {
    const { doc, getDoc, writeBatch, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    const cleanProof = String(proofText || "").trim();
    const cleanUrl = String(proofUrl || "").trim();

    if (profile.accountStatus !== "active") throw new Error("Your account is suspended.");
    if (campaign.promoterUid === uid) throw new Error("You cannot participate in your own campaign.");
    if (campaign.status !== "active") throw new Error("This campaign is not currently active.");
    if (Number(campaign.approvedParticipantsCount || 0) >= Number(campaign.requiredParticipants || 0)) {
      throw new Error("All campaign slots are filled.");
    }
    if (cleanProof.length < 3 || cleanProof.length > 600) {
      throw new Error("Completion proof must be 3–600 characters.");
    }
    if (cleanUrl && !isSafeWebUrl(cleanUrl)) {
      throw new Error("Optional proof link must start with https:// or http://.");
    }

    const subId = `${campaign.id}_${uid}`;
    const subRef = doc(this.db, "campaign_submissions", subId);
    const existing = await getDoc(subRef);
    if (existing.exists()) {
      throw new Error("You have already submitted proof for this campaign.");
    }

    const rate = Math.max(1, Math.floor(Number(settings.pointsPerKes || 10)));
    const rewardKes = Math.floor(Number(campaign.rewardPerParticipantKes || 0));
    const rewardPoints = rewardKes * rate;

    const payload = {
      campaignId: campaign.id,
      campaignTitle: String(campaign.title || "").slice(0, 120),
      businessName: String(campaign.businessName || "").slice(0, 100),
      platform: String(campaign.platform || "Other").slice(0, 40),
      campaignType: String(campaign.campaignType || "").slice(0, 60),
      promoterUid: campaign.promoterUid,
      earnerUid: uid,
      earnerDisplayName: String(profile.displayName || "Member").slice(0, 80),
      rewardKes,
      rewardPoints,
      proofText: cleanProof,
      status: "pending",
      adminNote: "",
      reviewedBy: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (cleanUrl) payload.proofUrl = cleanUrl.slice(0, 500);

    const batch = writeBatch(this.db);
    batch.set(subRef, payload);
    batch.set(doc(collection(this.db, "users", uid, "notifications")), {
      userId: uid,
      title: "Campaign proof submitted",
      body: `Your proof for "${String(campaign.title || "").slice(0, 80)}" is awaiting verification.`,
      category: "campaign",
      read: false,
      createdAt: serverTimestamp(),
    });
    await batch.commit();
  }

  async reportCampaign(campaign, reason) {
    const { doc, setDoc, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    const cleanReason = String(reason || "").trim();
    if (cleanReason.length < 5 || cleanReason.length > 600) {
      throw new Error("Please explain the issue (5–600 characters).");
    }
    await setDoc(doc(collection(this.db, "campaign_reports")), {
      campaignId: campaign.id,
      campaignTitle: String(campaign.title || "").slice(0, 120),
      reporterUid: uid,
      reason: cleanReason,
      status: "pending",
      adminNote: "",
      reviewedBy: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  async applyReferralCode(profile, rawCode, settings) {
    const { doc, getDoc, writeBatch, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    const code = String(rawCode || "").trim().toUpperCase();
    if (profile.accountStatus !== "active") throw new Error("Suspended accounts cannot apply referral codes.");
    if (profile.referredByUid) throw new Error("You have already linked a referral code.");
    if (!/^[A-Z0-9]{4,16}$/.test(code)) {
      throw new Error("Enter a valid referral code (4–16 letters or numbers).");
    }
    if (code === profile.referralCode) throw new Error("Self-referrals are not allowed.");

    const codeSnap = await getDoc(doc(this.db, "referral_codes", code));
    if (!codeSnap.exists()) throw new Error("Referral code not found.");
    const ownerUid = codeSnap.data().ownerUid || "";
    const ownerName = codeSnap.data().ownerDisplayName || "Member";
    if (!ownerUid || ownerUid === uid) throw new Error("Self-referrals are not allowed.");

    const existingRef = await getDoc(doc(this.db, "referrals", uid));
    if (existingRef.exists()) throw new Error("A referral has already been recorded for this account.");

    const batch = writeBatch(this.db);
    batch.update(doc(this.db, "users", uid), {
      referredByCode: code,
      referredByUid: ownerUid,
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(this.db, "referrals", uid), {
      referrerUid: ownerUid,
      referrerCode: code,
      referredUid: uid,
      referredName: String(profile.displayName || "Member").slice(0, 80),
      bonusPoints: Math.max(0, Math.floor(Number(settings.referralBonusPoints || 0))),
      status: "pending",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(collection(this.db, "users", uid, "notifications")), {
      userId: uid,
      title: "Referral code applied",
      body: `Linked to ${ownerName} (${code}). Referral bonus will be reviewed by an administrator.`,
      category: "referral",
      read: false,
      createdAt: serverTimestamp(),
    });
    await batch.commit();
    return ownerName;
  }

  async requestWithdrawal(profile, settings, method, paymentDetail, amountKesRaw) {
    const { doc, writeBatch, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    const cleanMethod = String(method || "").toLowerCase();
    const cleanDetail = String(paymentDetail || "").trim();
    const amountKes = Math.floor(Number(amountKesRaw));

    if (profile.accountStatus !== "active") {
      throw new Error("Your account is suspended and cannot withdraw.");
    }
    if (!["mpesa", "paypal"].includes(cleanMethod)) throw new Error("Select M-Pesa or PayPal.");
    if (cleanDetail.length < 5 || cleanDetail.length > 160) {
      throw new Error("Enter valid payout details (5–160 characters).");
    }
    if (cleanMethod === "paypal" && !cleanDetail.includes("@")) {
      throw new Error("Enter a valid PayPal email address.");
    }
    if (cleanMethod === "mpesa" && cleanDetail.replace(/\D/g, "").length < 9) {
      throw new Error("Enter a valid M-Pesa phone number.");
    }

    const minKes = Math.max(10, Math.floor(Number(settings.minWithdrawalKes || 100)));
    if (!Number.isFinite(amountKes) || amountKes < minKes) {
      throw new Error(`Minimum withdrawal is KES ${minKes}.`);
    }
    const rate = Math.max(1, Math.floor(Number(settings.pointsPerKes || 10)));
    const pointsRequired = amountKes * rate;
    if (pointsRequired > Number(profile.pointsBalance || 0)) {
      throw new Error("Insufficient available points balance.");
    }

    const withdrawalRef = doc(collection(this.db, "withdrawals"));
    const userRef = doc(this.db, "users", uid);
    const methodLabel = cleanMethod === "mpesa" ? "M-Pesa" : "PayPal";

    const batch = writeBatch(this.db);
    batch.set(withdrawalRef, {
      userId: uid,
      userDisplayName: String(profile.displayName || "Member").slice(0, 80),
      method: cleanMethod,
      paymentDetail: cleanDetail,
      amountPoints: pointsRequired,
      amountKes,
      pointsPerKes: rate,
      status: "pending",
      adminNote: "",
      reviewedBy: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    batch.update(userRef, {
      pointsBalance: Number(profile.pointsBalance || 0) - pointsRequired,
      pendingPoints: Number(profile.pendingPoints || 0) + pointsRequired,
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(collection(this.db, "users", uid, "transactions")), {
      userId: uid,
      type: "WITHDRAWAL_HOLD",
      title: `Withdrawal Request (${methodLabel})`,
      pointsAmount: -pointsRequired,
      status: "pending",
      referenceId: withdrawalRef.id,
      createdAt: serverTimestamp(),
    });
    batch.set(doc(collection(this.db, "users", uid, "notifications")), {
      userId: uid,
      title: "Withdrawal request received",
      body: `KES ${amountKes} via ${methodLabel} is pending administrator verification and manual payout.`,
      category: "withdrawal",
      read: false,
      createdAt: serverTimestamp(),
    });
    await batch.commit();
  }

  async updateDisplayName(newName) {
    const { doc, updateDoc, serverTimestamp } = this.fsMod;
    const uid = this.requireUid();
    const clean = String(newName || "").trim();
    if (!clean || clean.length > 80) throw new Error("Display name must be 1–80 characters.");
    await updateDoc(doc(this.db, "users", uid), {
      displayName: clean,
      updatedAt: serverTimestamp(),
    });
  }

  async markNotificationRead(notifId) {
    const { doc, updateDoc } = this.fsMod;
    const uid = this.requireUid();
    await updateDoc(doc(this.db, "users", uid, "notifications", notifId), { read: true });
  }

  async markAllNotificationsRead(notifications) {
    const { doc, writeBatch } = this.fsMod;
    const uid = this.requireUid();
    const unread = (notifications || []).filter((n) => !n.read).slice(0, 400);
    if (!unread.length) return;
    const batch = writeBatch(this.db);
    unread.forEach((n) => batch.update(doc(this.db, "users", uid, "notifications", n.id), { read: true }));
    await batch.commit();
  }

  async requestRoleChange(profile, requestedRole, reason) {
    const { doc, writeBatch, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    const currentRole = profile?.accountRole;
    if (!["earner", "promoter"].includes(currentRole) || !["earner", "promoter"].includes(requestedRole)) {
      throw new Error("Invalid account role selection.");
    }
    if (currentRole === requestedRole) throw new Error(`You already have the ${requestedRole} role.`);
    const cleanReason = String(reason || "").trim();
    if (cleanReason.length < 5 || cleanReason.length > 400) {
      throw new Error("Please explain why you want to switch roles (5–400 characters).");
    }
    const batch = writeBatch(this.db);
    batch.set(doc(collection(this.db, "role_change_requests")), {
      userId: uid,
      userDisplayName: String(profile.displayName || "Member").slice(0, 80),
      currentRole,
      requestedRole,
      reason: cleanReason,
      status: "pending",
      adminNote: "",
      reviewedBy: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(collection(this.db, "users", uid, "notifications")), {
      userId: uid,
      title: "Role change requested",
      body: `Your request to switch from ${currentRole} to ${requestedRole} is pending admin review.`,
      category: "role",
      read: false,
      createdAt: serverTimestamp(),
    });
    await batch.commit();
  }

  async submitSupportTicket(profile, category, subject, message, referenceId) {
    const { doc, setDoc, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    const cleanSubject = String(subject || "").trim();
    const cleanMessage = String(message || "").trim();
    if (cleanSubject.length < 3 || cleanSubject.length > 120) {
      throw new Error("Subject must be 3–120 characters.");
    }
    if (cleanMessage.length < 10 || cleanMessage.length > 1500) {
      throw new Error("Message must be 10–1,500 characters.");
    }
    await setDoc(doc(collection(this.db, "support_tickets")), {
      userId: uid,
      userDisplayName: String(profile.displayName || "Member").slice(0, 80),
      userEmail: String(profile.email || this.auth.currentUser?.email || "member@cashzone").slice(0, 160),
      userRole: ["earner", "promoter"].includes(profile.accountRole) ? profile.accountRole : "",
      category,
      subject: cleanSubject,
      message: cleanMessage,
      referenceId: String(referenceId || "").trim().slice(0, 128),
      status: "open",
      adminResponse: "",
      handledBy: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  async saveUserConsent(consent) {
    const { doc, setDoc, serverTimestamp } = this.fsMod;
    const uid = this.requireUid();
    await setDoc(doc(this.db, "user_consents", uid), {
      userId: uid,
      termsAccepted: Boolean(consent.termsAccepted),
      privacyAccepted: Boolean(consent.privacyAccepted),
      sponsoredDisclosureAccepted: Boolean(consent.sponsoredDisclosureAccepted),
      marketingOptIn: Boolean(consent.marketingOptIn),
      consentVersion: "v3.0-ke-dpa",
      updatedAt: serverTimestamp(),
    });
  }

  async submitDataRequest(profile, requestType, details) {
    const { doc, setDoc, serverTimestamp, collection } = this.fsMod;
    const uid = this.requireUid();
    const cleanDetails = String(details || "").trim();
    if (!["account_deletion", "data_access", "data_correction"].includes(requestType)) {
      throw new Error("Select a valid request type.");
    }
    if (cleanDetails.length < 5 || cleanDetails.length > 1000) {
      throw new Error("Please provide 5–1,000 characters of detail.");
    }
    await setDoc(doc(collection(this.db, "data_requests")), {
      userId: uid,
      userEmail: String(profile.email || this.auth.currentUser?.email || "member@cashzone").slice(0, 160),
      requestType,
      details: cleanDetails,
      status: "pending",
      adminNote: "",
      handledBy: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
}
