const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "njugunamoseskilla@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function baseUserPayload(uid, email, displayName, referralCode, ts = pastDate()) {
  return {
    userId: uid,
    email,
    displayName,
    referralCode,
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
    createdAt: ts,
    updatedAt: ts,
  };
}

function defaultSettings(ts = pastDate()) {
  return {
    pointsPerKes: 10,
    dailyCheckInPoints: 50,
    streakBonusPoints: 10,
    adRewardPoints: 20,
    dailyAdLimit: 5,
    adsEnabled: false,
    referralBonusPoints: 150,
    minWithdrawalKes: 100,
    dailyEarningLimitPoints: 2000,
    appAnnouncement: "Welcome to CASHZONE!",
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function adminDb() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
}

function spoofedAdminDb() {
  return testEnv.authenticatedContext("spoof_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
}

function userDb(uid, email = `${uid}@example.com`) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  }).firestore();
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("settings").doc("app").get());
  await assertFails(unauth.collection("tasks").where("active", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(baseUserPayload(ALICE_UID, "a@x.com", "Alice", "ALICE1")));
  await assertFails(unauth.collection("withdrawals").get());
});

test("Bootstrapped admin with verified email can manage settings; unverified spoof denied", async () => {
  await assertSucceeds(adminDb().collection("settings").doc("app").set(defaultSettings()));
  await assertFails(spoofedAdminDb().collection("settings").doc("app").set(defaultSettings()));
  await assertFails(userDb(ALICE_UID).collection("settings").doc("app").set(defaultSettings()));
  await assertSucceeds(userDb(ALICE_UID).collection("settings").doc("app").get());
});

test("User onboarding creates zero-balance profile, referral code, and blocks PII cross-read or self-inflation", async () => {
  const alice = userDb(ALICE_UID, "alice@example.com");
  const bob = userDb(BOB_UID, "bob@example.com");

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(baseUserPayload(ALICE_UID, "alice@example.com", "Alice", "ALICE1")));
  await assertSucceeds(alice.collection("referral_codes").doc("ALICE1").set({
    ownerUid: ALICE_UID,
    ownerDisplayName: "Alice",
    createdAt: pastDate(),
  }));

  // Cannot create profile with non-zero starting balance
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      ...baseUserPayload(BOB_UID, "bob@example.com", "Bob", "BOB222"),
      pointsBalance: 5000,
    })
  );

  // Ghost field rejected
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      ...baseUserPayload(BOB_UID, "bob@example.com", "Bob", "BOB222"),
      isAdmin: true,
    })
  );

  // PII isolation: Bob cannot read or list Alice's profile
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());
  await assertSucceeds(adminDb().collection("users").get());

  // Alice cannot inflate her own balance directly
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      pointsBalance: 9999,
      totalEarnedPoints: 9999,
      updatedAt: pastDate(1000),
    })
  );

  // Alice can update displayName only
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Alice K.",
      updatedAt: pastDate(1000),
    })
  );
});

test("Daily check-in atomic batch enforces date key uniqueness and bounded reward", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("settings").doc("app").set(defaultSettings());
    await db.collection("users").doc(ALICE_UID).set(baseUserPayload(ALICE_UID, "alice@example.com", "Alice", "ALICE1"));
  });

  const alice = userDb(ALICE_UID, "alice@example.com");
  const batch = alice.batch();
  const dateKey = "2026-12-27";
  const now = pastDate(1000);
  batch.set(alice.collection("users").doc(ALICE_UID).collection("check_ins").doc(dateKey), {
    userId: ALICE_UID,
    dateKey,
    rewardPoints: 60,
    streakDay: 1,
    createdAt: now,
  });
  batch.update(alice.collection("users").doc(ALICE_UID), {
    pointsBalance: 60,
    totalEarnedPoints: 60,
    todayEarnedPoints: 60,
    dailyEarnedDate: dateKey,
    lastCheckInDate: dateKey,
    lastCheckInAt: now,
    checkInStreak: 1,
    updatedAt: now,
  });
  batch.set(alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_ci_1"), {
    userId: ALICE_UID,
    type: "CHECK_IN",
    title: "Daily Check-In Reward (Day 1)",
    pointsAmount: 60,
    status: "completed",
    referenceId: dateKey,
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Duplicate check-in same day must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("check_ins").doc(dateKey).set({
      userId: ALICE_UID,
      dateKey,
      rewardPoints: 60,
      streakDay: 2,
      createdAt: pastDate(500),
    })
  );

  // Over-reward check-in next day must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      pointsBalance: 5000,
      totalEarnedPoints: 5000,
      todayEarnedPoints: 5000,
      dailyEarnedDate: "2026-12-28",
      lastCheckInDate: "2026-12-28",
      lastCheckInAt: pastDate(500),
      checkInStreak: 2,
      updatedAt: pastDate(500),
    })
  );
});

test("Tasks & submissions: active query alignment, anti-tamper rewardPoints, admin approval", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(baseUserPayload(ALICE_UID, "alice@example.com", "Alice", "ALICE1"));
  });

  const admin = adminDb();
  const alice = userDb(ALICE_UID, "alice@example.com");
  const bob = userDb(BOB_UID, "bob@example.com");

  await assertSucceeds(admin.collection("tasks").doc("task_ig_1").set({
    title: "Follow CASHZONE on Instagram",
    description: "Follow our verified page and submit your handle.",
    category: "Instagram",
    rewardPoints: 100,
    targetUrl: "https://instagram.com/cashzone",
    maxCompletions: 500,
    completionsCount: 0,
    active: true,
    createdBy: ADMIN_UID,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Filtered active query succeeds for Alice; unfiltered fails
  await assertSucceeds(alice.collection("tasks").where("active", "==", true).get());
  await assertFails(alice.collection("tasks").get());

  // Tampered rewardPoints rejected
  await assertFails(alice.collection("task_submissions").doc("sub_bad").set({
    taskId: "task_ig_1",
    taskTitle: "Follow CASHZONE on Instagram",
    taskCategory: "Instagram",
    userId: ALICE_UID,
    userDisplayName: "Alice",
    rewardPoints: 9999,
    proofText: "@alice_ke",
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Valid submission succeeds
  await assertSucceeds(alice.collection("task_submissions").doc("sub_1").set({
    taskId: "task_ig_1",
    taskTitle: "Follow CASHZONE on Instagram",
    taskCategory: "Instagram",
    userId: ALICE_UID,
    userDisplayName: "Alice",
    rewardPoints: 100,
    proofText: "@alice_ke",
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Alice cannot approve her own submission; Bob cannot read it
  await assertFails(alice.collection("task_submissions").doc("sub_1").update({
    status: "approved",
    reviewedBy: ALICE_UID,
    updatedAt: pastDate(500),
  }));
  await assertFails(bob.collection("task_submissions").doc("sub_1").get());
  await assertSucceeds(alice.collection("task_submissions").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collection("task_submissions").get());

  // Admin approves submission
  await assertSucceeds(admin.collection("task_submissions").doc("sub_1").update({
    status: "approved",
    adminNote: "Verified follow",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(500),
  }));
});

test("Referrals prevent self-referral and duplicate attribution", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("settings").doc("app").set(defaultSettings());
    await db.collection("users").doc(ALICE_UID).set(baseUserPayload(ALICE_UID, "alice@example.com", "Alice", "ALICE1"));
    await db.collection("referral_codes").doc("ALICE1").set({
      ownerUid: ALICE_UID,
      ownerDisplayName: "Alice",
      createdAt: pastDate(),
    });
    await db.collection("users").doc(BOB_UID).set(baseUserPayload(BOB_UID, "bob@example.com", "Bob", "BOB222"));
    await db.collection("referral_codes").doc("BOB222").set({
      ownerUid: BOB_UID,
      ownerDisplayName: "Bob",
      createdAt: pastDate(),
    });
  });

  const alice = userDb(ALICE_UID, "alice@example.com");
  const bob = userDb(BOB_UID, "bob@example.com");

  // Self-referral blocked
  await assertFails(alice.collection("referrals").doc(ALICE_UID).set({
    referrerUid: ALICE_UID,
    referrerCode: "ALICE1",
    referredUid: ALICE_UID,
    referredName: "Alice",
    bonusPoints: 150,
    status: "pending",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Valid referral from Bob -> Alice
  await assertSucceeds(bob.collection("referrals").doc(BOB_UID).set({
    referrerUid: ALICE_UID,
    referrerCode: "ALICE1",
    referredUid: BOB_UID,
    referredName: "Bob",
    bonusPoints: 150,
    status: "pending",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));
  await assertSucceeds(alice.collection("referrals").where("referrerUid", "==", ALICE_UID).get());
  await assertFails(bob.collection("referrals").get());
});

test("Withdrawals enforce minimum KES, exact hold math, and admin-only status updates", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("settings").doc("app").set(defaultSettings());
    await db.collection("users").doc(ALICE_UID).set({
      ...baseUserPayload(ALICE_UID, "alice@example.com", "Alice", "ALICE1"),
      pointsBalance: 2000,
      totalEarnedPoints: 2000,
    });
  });

  const alice = userDb(ALICE_UID, "alice@example.com");
  const bob = userDb(BOB_UID, "bob@example.com");
  const admin = adminDb();

  // Below minimum KES fails
  await assertFails(alice.collection("withdrawals").doc("wd_low").set({
    userId: ALICE_UID,
    userDisplayName: "Alice",
    method: "mpesa",
    paymentDetail: "0712345678",
    amountPoints: 500,
    amountKes: 50,
    pointsPerKes: 10,
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Valid withdrawal hold batch
  const batch = alice.batch();
  const now = pastDate(1000);
  batch.set(alice.collection("withdrawals").doc("wd_1"), {
    userId: ALICE_UID,
    userDisplayName: "Alice",
    method: "mpesa",
    paymentDetail: "0712345678",
    amountPoints: 1500,
    amountKes: 150,
    pointsPerKes: 10,
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: now,
    updatedAt: now,
  });
  batch.update(alice.collection("users").doc(ALICE_UID), {
    pointsBalance: 500,
    pendingPoints: 1500,
    updatedAt: now,
  });
  batch.set(alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_1"), {
    userId: ALICE_UID,
    type: "WITHDRAWAL_HOLD",
    title: "Withdrawal Request (M-Pesa)",
    pointsAmount: -1500,
    status: "pending",
    referenceId: "wd_1",
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Bob cannot read Alice's payout details
  await assertFails(bob.collection("withdrawals").doc("wd_1").get());
  // Alice cannot mark her withdrawal paid
  await assertFails(alice.collection("withdrawals").doc("wd_1").update({
    status: "paid",
    reviewedBy: ALICE_UID,
    updatedAt: pastDate(500),
  }));
  // Admin can mark paid
  await assertSucceeds(admin.collection("withdrawals").doc("wd_1").update({
    status: "paid",
    adminNote: "Sent via M-Pesa ref ABC123",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(500),
  }));
  // Terminal state locked even for admin
  await assertFails(admin.collection("withdrawals").doc("wd_1").update({
    status: "rejected",
    adminNote: "Attempt overwrite",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(200),
  }));
});

test("Audit logs and notifications enforce strict ownership and immutability", async () => {
  const alice = userDb(ALICE_UID, "alice@example.com");
  const admin = adminDb();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").set({
    userId: ALICE_UID,
    title: "Welcome",
    body: "Welcome to CASHZONE!",
    category: "welcome",
    read: false,
    createdAt: pastDate(),
  }));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").update({
    read: true,
  }));
  await assertFails(alice.collection("audit_logs").doc("log_1").set({
    adminUid: ALICE_UID,
    adminEmail: "alice@example.com",
    action: "FORGE",
    targetType: "user",
    targetId: ALICE_UID,
    summary: "Spoofed log",
    createdAt: pastDate(),
  }));
  await assertSucceeds(admin.collection("audit_logs").doc("log_1").set({
    adminUid: ADMIN_UID,
    adminEmail: ADMIN_EMAIL,
    action: "APPROVE_TASK",
    targetType: "task_submission",
    targetId: "sub_1",
    summary: "Approved submission sub_1",
    createdAt: pastDate(),
  }));
  await assertFails(admin.collection("audit_logs").doc("log_1").delete());
});

// ---- v2 Two-Role Platform Security Tests ----

function baseAdWallet(uid, ts = pastDate()) {
  return {
    userId: uid,
    availableBalanceKes: 0,
    reservedBalanceKes: 0,
    totalDepositedKes: 0,
    totalSpentKes: 0,
    totalRefundedKes: 0,
    updatedAt: ts,
  };
}

function baseCampaign(promoterUid, overrides = {}, ts = pastDate()) {
  const reward = overrides.rewardPerParticipantKes ?? 25;
  const qty = overrides.requiredParticipants ?? 20;
  const total = reward * qty;
  return {
    promoterUid,
    businessName: "Nairobi Tech Hub",
    title: "Watch Our App Launch Video",
    description: "Watch the 60-second product demo and share honest feedback.",
    platform: "YouTube",
    campaignType: "Watch Sponsored Content",
    targetUrl: "https://example.com/demo",
    instructions: "Watch the video and submit one key feature you noticed.",
    rewardPerParticipantKes: reward,
    requiredParticipants: qty,
    totalBudgetKes: total,
    remainingBudgetKes: total,
    approvedParticipantsCount: 0,
    pendingSubmissionsCount: 0,
    durationDays: 7,
    status: "pending_approval",
    sponsoredDisclosureConfirmed: true,
    rejectionReason: "",
    adminNote: "",
    reviewedBy: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("v2 One-time accountRole selection allows unset->earner and blocks self-switching", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...baseUserPayload(ALICE_UID, "alice@example.com", "Alice", "ALICE1"),
      accountRole: "",
    });
  });

  const alice = userDb(ALICE_UID, "alice@example.com");
  const admin = adminDb();

  // First-time selection allowed
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      accountRole: "earner",
      updatedAt: pastDate(500),
    })
  );

  // Self-switching afterward denied
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      accountRole: "promoter",
      updatedAt: pastDate(200),
    })
  );

  // Admin can switch role cleanly
  await assertSucceeds(
    admin.collection("users").doc(ALICE_UID).update({
      accountRole: "promoter",
      updatedAt: pastDate(100),
    })
  );
});

test("v2 Advertising wallet & deposit requests enforce zero-start, pending_verification, and exact reserve/refund math", async () => {
  const promoter = userDb(BOB_UID, "bob@example.com");
  const alice = userDb(ALICE_UID, "alice@example.com");
  const admin = adminDb();

  // Wallet must start at zero
  await assertFails(promoter.collection("advertising_wallets").doc(BOB_UID).set({
    ...baseAdWallet(BOB_UID),
    availableBalanceKes: 5000,
  }));
  await assertSucceeds(promoter.collection("advertising_wallets").doc(BOB_UID).set(baseAdWallet(BOB_UID)));
  // Alice cannot read Bob's ad wallet
  await assertFails(alice.collection("advertising_wallets").doc(BOB_UID).get());

  // Deposit request cannot be forged as verified
  await assertFails(promoter.collection("deposit_requests").doc("dep_bad").set({
    userId: BOB_UID,
    userDisplayName: "Bob Biz",
    method: "mpesa",
    phoneNumber: "0712345678",
    mpesaReceiptCode: "QAB123XYZ",
    amountKes: 1000,
    status: "verified",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Valid pending_verification deposit succeeds
  await assertSucceeds(promoter.collection("deposit_requests").doc("dep_1").set({
    userId: BOB_UID,
    userDisplayName: "Bob Biz",
    method: "mpesa",
    phoneNumber: "0712345678",
    mpesaReceiptCode: "QAB123XYZ",
    amountKes: 1000,
    status: "pending_verification",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));
  // Promoter cannot self-verify deposit or inflate wallet
  await assertFails(promoter.collection("deposit_requests").doc("dep_1").update({
    status: "verified",
    reviewedBy: BOB_UID,
    updatedAt: pastDate(500),
  }));
  await assertFails(promoter.collection("advertising_wallets").doc(BOB_UID).update({
    availableBalanceKes: 1000,
    totalDepositedKes: 1000,
    updatedAt: pastDate(500),
  }));

  // Admin verifies deposit & credits wallet
  const verifyBatch = admin.batch();
  const now = pastDate(500);
  verifyBatch.update(admin.collection("deposit_requests").doc("dep_1"), {
    status: "verified",
    adminNote: "Confirmed on M-Pesa statement",
    reviewedBy: ADMIN_UID,
    updatedAt: now,
  });
  verifyBatch.update(admin.collection("advertising_wallets").doc(BOB_UID), {
    availableBalanceKes: 1000,
    totalDepositedKes: 1000,
    updatedAt: now,
  });
  await assertSucceeds(verifyBatch.commit());

  // Promoter exact reserve (available 1000->500, reserved 0->500) succeeds
  await assertSucceeds(promoter.collection("advertising_wallets").doc(BOB_UID).update({
    availableBalanceKes: 500,
    reservedBalanceKes: 500,
    updatedAt: pastDate(300),
  }));

  // Promoter mismatched reserve/release fails
  await assertFails(promoter.collection("advertising_wallets").doc(BOB_UID).update({
    availableBalanceKes: 900,
    reservedBalanceKes: 500,
    updatedAt: pastDate(200),
  }));

  // Exact cancel refund (reserved 500->0, available 500->1000, refunded 0->500) succeeds
  await assertSucceeds(promoter.collection("advertising_wallets").doc(BOB_UID).update({
    availableBalanceKes: 1000,
    reservedBalanceKes: 0,
    totalRefundedKes: 500,
    updatedAt: pastDate(100),
  }));
});

test("v2 Campaigns & submissions enforce budget parity, no self-approval, cancel-zero, deterministic IDs, and no self-participation", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("settings").doc("app").set(defaultSettings());
  });

  const promoter = userDb(BOB_UID, "bob@example.com");
  const earner = userDb(ALICE_UID, "alice@example.com");
  const admin = adminDb();

  // Bad budget math rejected
  await assertFails(promoter.collection("campaigns").doc("camp_bad").set(
    baseCampaign(BOB_UID, { totalBudgetKes: 100, remainingBudgetKes: 100 })
  ));

  // Self-approved campaign rejected
  await assertFails(promoter.collection("campaigns").doc("camp_self").set(
    baseCampaign(BOB_UID, { status: "active" })
  ));

  // Valid campaign submission succeeds
  await assertSucceeds(promoter.collection("campaigns").doc("camp_1").set(baseCampaign(BOB_UID)));

  // Active query only shows approved/active; pending invisible to earners
  await assertSucceeds(earner.collection("campaigns").where("status", "==", "active").get());
  await assertFails(earner.collection("campaigns").doc("camp_1").get());

  // Admin approves & activates campaign
  await assertSucceeds(admin.collection("campaigns").doc("camp_1").update({
    status: "active",
    adminNote: "Looks legitimate",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(500),
  }));

  // Promoter cannot self-participate in own campaign
  await assertFails(promoter.collection("campaign_submissions").doc(`camp_1_${BOB_UID}`).set({
    campaignId: "camp_1",
    campaignTitle: "Watch Our App Launch Video",
    businessName: "Nairobi Tech Hub",
    platform: "YouTube",
    campaignType: "Watch Sponsored Content",
    promoterUid: BOB_UID,
    earnerUid: BOB_UID,
    earnerDisplayName: "Bob",
    rewardKes: 25,
    rewardPoints: 250,
    proofText: "Self test proof",
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Random non-deterministic ID rejected
  await assertFails(earner.collection("campaign_submissions").doc("random_id_1").set({
    campaignId: "camp_1",
    campaignTitle: "Watch Our App Launch Video",
    businessName: "Nairobi Tech Hub",
    platform: "YouTube",
    campaignType: "Watch Sponsored Content",
    promoterUid: BOB_UID,
    earnerUid: ALICE_UID,
    earnerDisplayName: "Alice",
    rewardKes: 25,
    rewardPoints: 250,
    proofText: "Mentioned offline mode feature",
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Tampered rewardPoints rejected
  await assertFails(earner.collection("campaign_submissions").doc(`camp_1_${ALICE_UID}`).set({
    campaignId: "camp_1",
    campaignTitle: "Watch Our App Launch Video",
    businessName: "Nairobi Tech Hub",
    platform: "YouTube",
    campaignType: "Watch Sponsored Content",
    promoterUid: BOB_UID,
    earnerUid: ALICE_UID,
    earnerDisplayName: "Alice",
    rewardKes: 25,
    rewardPoints: 99999,
    proofText: "Mentioned offline mode feature",
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Valid deterministic submission succeeds
  await assertSucceeds(earner.collection("campaign_submissions").doc(`camp_1_${ALICE_UID}`).set({
    campaignId: "camp_1",
    campaignTitle: "Watch Our App Launch Video",
    businessName: "Nairobi Tech Hub",
    platform: "YouTube",
    campaignType: "Watch Sponsored Content",
    promoterUid: BOB_UID,
    earnerUid: ALICE_UID,
    earnerDisplayName: "Alice",
    rewardKes: 25,
    rewardPoints: 250,
    proofText: "Mentioned offline mode feature",
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Promoter cancel without zeroing remainingBudgetKes fails (prevents double-refunds)
  await assertFails(promoter.collection("campaigns").doc("camp_1").update({
    status: "cancelled",
    remainingBudgetKes: 500,
    updatedAt: pastDate(200),
  }));
  // Promoter cancel WITH remainingBudgetKes == 0 succeeds
  await assertSucceeds(promoter.collection("campaigns").doc("camp_1").update({
    status: "cancelled",
    remainingBudgetKes: 0,
    updatedAt: pastDate(200),
  }));
});

test("v2 Campaign reports and role change requests enforce strict ownership and admin-only decisions", async () => {
  const alice = userDb(ALICE_UID, "alice@example.com");
  const bob = userDb(BOB_UID, "bob@example.com");
  const admin = adminDb();

  await assertSucceeds(alice.collection("campaign_reports").doc("rep_1").set({
    campaignId: "camp_1",
    campaignTitle: "Suspicious Ad",
    reporterUid: ALICE_UID,
    reason: "External link looked misleading.",
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));
  await assertFails(bob.collection("campaign_reports").doc("rep_1").get());
  await assertFails(alice.collection("campaign_reports").doc("rep_1").update({
    status: "resolved",
    reviewedBy: ALICE_UID,
    updatedAt: pastDate(200),
  }));
  await assertSucceeds(admin.collection("campaign_reports").doc("rep_1").update({
    status: "resolved",
    adminNote: "Campaign paused and reviewed.",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(200),
  }));

  await assertSucceeds(alice.collection("role_change_requests").doc("role_1").set({
    userId: ALICE_UID,
    userDisplayName: "Alice",
    currentRole: "earner",
    requestedRole: "promoter",
    reason: "Launching my clothing store campaigns.",
    status: "pending",
    adminNote: "",
    reviewedBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));
  await assertFails(alice.collection("role_change_requests").doc("role_1").update({
    status: "approved",
    reviewedBy: ALICE_UID,
    updatedAt: pastDate(200),
  }));
  await assertSucceeds(admin.collection("role_change_requests").doc("role_1").update({
    status: "approved",
    adminNote: "Approved store account.",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(200),
  }));
});

test("v3 Sponsored disclosure required on non-admin campaign creation", async () => {
  const promoter = userDb(BOB_UID, "bob@example.com");
  await assertFails(
    promoter.collection("campaigns").doc("camp_nodisclose").set(
      baseCampaign(BOB_UID, { sponsoredDisclosureConfirmed: false })
    )
  );
  await assertSucceeds(
    promoter.collection("campaigns").doc("camp_disclosed").set(
      baseCampaign(BOB_UID, { sponsoredDisclosureConfirmed: true })
    )
  );
});

test("v3 AD CREDITS wallet prevents client minting and enforces owner isolation", async () => {
  const alice = userDb(ALICE_UID, "alice@example.com");
  const bob = userDb(BOB_UID, "bob@example.com");
  const admin = adminDb();

  // Client cannot initialize with forged balance
  await assertFails(alice.collection("ad_credit_wallets").doc(ALICE_UID).set({
    userId: ALICE_UID,
    creditsBalance: 500,
    todayCreditsEarned: 0,
    todayAdsWatched: 0,
    todayDateKey: "2026-12-27",
    totalCreditsEarned: 500,
    updatedAt: pastDate(),
  }));

  // Valid zero-balance initialization succeeds
  await assertSucceeds(alice.collection("ad_credit_wallets").doc(ALICE_UID).set({
    userId: ALICE_UID,
    creditsBalance: 0,
    todayCreditsEarned: 0,
    todayAdsWatched: 0,
    todayDateKey: "2026-12-27",
    totalCreditsEarned: 0,
    updatedAt: pastDate(),
  }));

  // Other user cannot read Alice's ad credits wallet
  await assertFails(bob.collection("ad_credit_wallets").doc(ALICE_UID).get());

  // Client cannot self-credit ad rewards or ledger entries
  await assertFails(alice.collection("ad_credit_wallets").doc(ALICE_UID).update({
    creditsBalance: 10,
    todayCreditsEarned: 10,
    todayAdsWatched: 1,
    totalCreditsEarned: 10,
    updatedAt: pastDate(200),
  }));
  await assertFails(alice.collection("ad_credit_wallets").doc(ALICE_UID).collection("transactions").doc("tx_fake").set({
    userId: ALICE_UID,
    type: "AD_REWARD_VERIFIED",
    title: "Fake Ad",
    creditsAmount: 10,
    nonWithdrawable: true,
    providerRef: "fake",
    createdAt: pastDate(),
  }));

  // Admin/SSV trusted writer can record non-withdrawable credits and immutable ledger entry
  await assertSucceeds(admin.collection("ad_credit_wallets").doc(ALICE_UID).update({
    creditsBalance: 10,
    todayCreditsEarned: 10,
    todayAdsWatched: 1,
    totalCreditsEarned: 10,
    updatedAt: pastDate(200),
  }));
  await assertSucceeds(admin.collection("ad_credit_wallets").doc(ALICE_UID).collection("transactions").doc("tx_ssv_1").set({
    userId: ALICE_UID,
    type: "AD_REWARD_VERIFIED",
    title: "Verified Rewarded Ad",
    creditsAmount: 10,
    nonWithdrawable: true,
    providerRef: "ssv_ref_1",
    createdAt: pastDate(),
  }));
  await assertFails(admin.collection("ad_credit_wallets").doc(ALICE_UID).collection("transactions").doc("tx_ssv_1").delete());
});

test("v3 Platform revenue is strictly admin-only and immutable", async () => {
  const alice = userDb(ALICE_UID, "alice@example.com");
  const admin = adminDb();

  await assertFails(alice.collection("platform_revenue").get());
  await assertFails(alice.collection("platform_revenue").doc("rev_1").set({
    sourceType: "campaign_fee",
    amountKes: 500,
    referenceId: "c1",
    description: "Fake fee",
    recordedBy: ALICE_UID,
    createdAt: pastDate(),
  }));

  await assertSucceeds(admin.collection("platform_revenue").doc("rev_1").set({
    sourceType: "campaign_fee",
    amountKes: 500,
    referenceId: "camp_1",
    description: "Verified campaign service fee",
    recordedBy: ADMIN_UID,
    createdAt: pastDate(),
  }));
  await assertFails(admin.collection("platform_revenue").doc("rev_1").update({ amountKes: 999 }));
  await assertFails(admin.collection("platform_revenue").doc("rev_1").delete());
});

test("v3 Support tickets, consents, and data requests enforce ownership and admin workflows", async () => {
  const alice = userDb(ALICE_UID, "alice@example.com");
  const bob = userDb(BOB_UID, "bob@example.com");
  const admin = adminDb();

  // Support ticket
  await assertSucceeds(alice.collection("support_tickets").doc("tk_1").set({
    userId: ALICE_UID,
    userDisplayName: "Alice",
    userEmail: "alice@example.com",
    userRole: "earner",
    category: "withdrawal_complaint",
    subject: "Delayed M-Pesa payout",
    message: "My withdrawal has been pending for 48 hours.",
    referenceId: "wd_1",
    status: "open",
    adminResponse: "",
    handledBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));
  await assertFails(bob.collection("support_tickets").doc("tk_1").get());
  await assertFails(alice.collection("support_tickets").doc("tk_1").update({
    status: "resolved",
    adminResponse: "Spoofed reply",
    handledBy: ALICE_UID,
    updatedAt: pastDate(200),
  }));
  await assertSucceeds(admin.collection("support_tickets").doc("tk_1").update({
    status: "resolved",
    adminResponse: "Manual payout completed.",
    handledBy: ADMIN_UID,
    updatedAt: pastDate(200),
  }));

  // User consents
  await assertSucceeds(alice.collection("user_consents").doc(ALICE_UID).set({
    userId: ALICE_UID,
    termsAccepted: true,
    privacyAccepted: true,
    sponsoredDisclosureAccepted: true,
    marketingOptIn: false,
    consentVersion: "v3.0-ke-dpa",
    updatedAt: pastDate(),
  }));
  await assertFails(bob.collection("user_consents").doc(ALICE_UID).get());

  // Data requests (deletion preserves ledgers, owner cannot self-complete)
  await assertSucceeds(alice.collection("data_requests").doc("dr_1").set({
    userId: ALICE_UID,
    userEmail: "alice@example.com",
    requestType: "account_deletion",
    details: "Please remove my personal profile data.",
    status: "pending",
    adminNote: "",
    handledBy: "",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));
  await assertFails(bob.collection("data_requests").doc("dr_1").get());
  await assertFails(alice.collection("data_requests").doc("dr_1").update({
    status: "completed",
    handledBy: ALICE_UID,
    updatedAt: pastDate(200),
  }));
  await assertSucceeds(admin.collection("data_requests").doc("dr_1").update({
    status: "in_review",
    adminNote: "Financial audit records retained per policy.",
    handledBy: ADMIN_UID,
    updatedAt: pastDate(200),
  }));
});


