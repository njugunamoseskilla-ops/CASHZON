/**
 * REFERENCE ONLY — NOT DEPLOYED IN THIS ANDROID CONTAINER.
 *
 * Firebase Cloud Functions (2nd Gen, TypeScript) scaffold illustrating:
 * 1. Safaricom Daraja M-Pesa STK Push initiation (no secrets in APK)
 * 2. Idempotent M-Pesa STK Callback verification & wallet credit
 * 3. Safaricom Daraja B2C payout & reversal handling
 * 4. Server-Side Verification (SSV) webhook for rewarded AD CREDITS
 *
 * Before deploying:
 * - Install `firebase-functions`, `firebase-admin`, and verify Node >= 20
 * - Set server secrets via `firebase functions:secrets:set ...`
 * - Validate Safaricom callback authenticity, exact amount, and receipt uniqueness
 * - Complete Daraja sandbox testing and formal legal/ODPC review
 */

/* eslint-disable @typescript-eslint/no-explicit-any */
import * as admin from "firebase-admin";
import { onCall, onRequest, HttpsError } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";

admin.initializeApp();
const db = admin.firestore(); // In production pass your named DB id via getFirestore(app, DATABASE_ID)

const MPESA_CONSUMER_KEY = defineSecret("MPESA_CONSUMER_KEY");
const MPESA_CONSUMER_SECRET = defineSecret("MPESA_CONSUMER_SECRET");
const MPESA_SHORTCODE = defineSecret("MPESA_SHORTCODE");
const MPESA_PASSKEY = defineSecret("MPESA_PASSKEY");
const MPESA_CALLBACK_URL = defineSecret("MPESA_CALLBACK_URL");

const MAX_ADS_PER_DAY = 5;
const CREDITS_PER_AD = 10;
const MAX_CREDITS_PER_DAY = 50;

export const initiateMpesaStkPush = onCall(
  {
    secrets: [
      MPESA_CONSUMER_KEY,
      MPESA_CONSUMER_SECRET,
      MPESA_SHORTCODE,
      MPESA_PASSKEY,
      MPESA_CALLBACK_URL,
    ],
  },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Google sign-in is required.");
    }
    const uid = request.auth.uid;
    const phone = String(request.data?.phoneNumber ?? "").replace(/\D/g, "");
    const amountKes = Number(request.data?.amountKes ?? 0);

    if (phone.length < 9 || phone.length > 12) {
      throw new HttpsError("invalid-argument", "Invalid Kenyan M-Pesa phone number.");
    }
    if (!Number.isInteger(amountKes) || amountKes < 50 || amountKes > 500000) {
      throw new HttpsError("invalid-argument", "Deposit must be an integer between KES 50 and 500,000.");
    }

    // 1. Create pending deposit record BEFORE calling Daraja
    const depRef = db.collection("deposit_requests").doc();
    await depRef.set({
      userId: uid,
      method: "mpesa",
      phoneNumber: phone,
      mpesaReceiptCode: "",
      amountKes,
      status: "pending_verification",
      adminNote: "Awaiting Daraja STK Push callback",
      reviewedBy: "",
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    // 2. TODO (Production): Exchange OAuth token using MPESA_CONSUMER_KEY/SECRET,
    //    call Safaricom `/mpesa/stkpush/v1/processrequest`, and store CheckoutRequestID
    //    on depRef so the callback can match it strictly.
    return { depositId: depRef.id, status: "pending_verification" };
  }
);

export const mpesaStkCallback = onRequest(async (req, res) => {
  const stk = req.body?.Body?.stkCallback;
  if (!stk || typeof stk.CheckoutRequestID !== "string") {
    res.status(400).json({ ok: false, error: "Invalid callback payload" });
    return;
  }

  const checkoutId: string = stk.CheckoutRequestID;
  const resultCode: number = Number(stk.ResultCode);

  // Locate matching deposit strictly by CheckoutRequestID stored during initiation
  const q = await db
    .collection("deposit_requests")
    .where("checkoutRequestId", "==", checkoutId)
    .limit(1)
    .get();

  if (q.empty) {
    res.status(404).json({ ok: false, error: "Deposit record not found" });
    return;
  }

  const depDoc = q.docs[0];
  const items: any[] = stk.CallbackMetadata?.Item ?? [];
  const receipt = String(items.find((i) => i.Name === "MpesaReceiptNumber")?.Value ?? "");
  const paidAmount = Number(items.find((i) => i.Name === "Amount")?.Value ?? 0);

  await db.runTransaction(async (tx) => {
    const snap = await tx.get(depDoc.ref);
    if (!snap.exists || snap.get("status") !== "pending_verification") {
      return; // Idempotent exit: already processed
    }

    if (resultCode !== 0) {
      tx.update(depDoc.ref, {
        status: "rejected",
        adminNote: `Daraja ResultCode ${resultCode}: ${stk.ResultDesc ?? "Failed/Cancelled"}`,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      return;
    }

    const expectedAmount = Number(snap.get("amountKes"));
    if (!receipt || paidAmount !== expectedAmount) {
      tx.update(depDoc.ref, {
        status: "rejected",
        adminNote: "Amount or receipt mismatch — flagged for manual reconciliation.",
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      return;
    }

    // Ensure receipt code was never credited previously
    const receiptGuardRef = db.collection("mpesa_receipts").doc(receipt);
    const guardSnap = await tx.get(receiptGuardRef);
    if (guardSnap.exists) {
      return; // Duplicate webhook delivery
    }

    const uid = String(snap.get("userId"));
    const walletRef = db.collection("advertising_wallets").doc(uid);
    const walletSnap = await tx.get(walletRef);
    const avail = Number(walletSnap.get("availableBalanceKes") ?? 0);
    const totalDep = Number(walletSnap.get("totalDepositedKes") ?? 0);

    tx.set(receiptGuardRef, {
      depositId: depDoc.id,
      userId: uid,
      amountKes: paidAmount,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    tx.update(depDoc.ref, {
      status: "verified",
      mpesaReceiptCode: receipt,
      reviewedBy: "system_daraja_webhook",
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    tx.update(walletRef, {
      availableBalanceKes: avail + paidAmount,
      totalDepositedKes: totalDep + paidAmount,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    tx.set(walletRef.collection("transactions").doc(), {
      userId: uid,
      type: "DEPOSIT_VERIFIED",
      title: `M-Pesa Deposit (${receipt})`,
      amountKes: paidAmount,
      status: "completed",
      referenceId: depDoc.id,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  });

  res.status(200).json({ ResultCode: 0, ResultDesc: "Accepted" });
});

/**
 * Rewarded Ad Server-Side Verification (SSV) Webhook Reference.
 * ONLY enable if the app leaves the Google Play Creator Program and connects
 * an approved ad provider that sends cryptographically signed SSV callbacks.
 * Strictly credits non-withdrawable AD CREDITS (NEVER withdrawable cash/points).
 */
export const rewardedAdSsvCallback = onRequest(async (req, res) => {
  const uid = String(req.query.user_id ?? "");
  const txId = String(req.query.transaction_id ?? "");
  const dateKey = new Date().toISOString().slice(0, 10); // Or format in Africa/Nairobi

  if (!uid || !txId) {
    res.status(400).send("Missing user_id or transaction_id");
    return;
  }

  // TODO (Production): Verify provider ECDSA signature over query parameters BEFORE trusting!

  const walletRef = db.collection("ad_credit_wallets").doc(uid);
  const creditTxRef = walletRef.collection("transactions").doc(txId);

  await db.runTransaction(async (tx) => {
    const existingTx = await tx.get(creditTxRef);
    if (existingTx.exists) return; // Idempotency: prevent duplicate credit

    const wSnap = await tx.get(walletRef);
    const prevDate = String(wSnap.get("todayDateKey") ?? "");
    const todayAds = prevDate === dateKey ? Number(wSnap.get("todayAdsWatched") ?? 0) : 0;
    const todayCredits = prevDate === dateKey ? Number(wSnap.get("todayCreditsEarned") ?? 0) : 0;

    if (todayAds >= MAX_ADS_PER_DAY || todayCredits + CREDITS_PER_AD > MAX_CREDITS_PER_DAY) {
      return; // Daily limit reached
    }

    const bal = Number(wSnap.get("creditsBalance") ?? 0);
    const total = Number(wSnap.get("totalCreditsEarned") ?? 0);

    tx.set(
      walletRef,
      {
        userId: uid,
        creditsBalance: bal + CREDITS_PER_AD,
        todayAdsWatched: todayAds + 1,
        todayCreditsEarned: todayCredits + CREDITS_PER_AD,
        todayDateKey: dateKey,
        totalCreditsEarned: total + CREDITS_PER_AD,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
    tx.set(creditTxRef, {
      userId: uid,
      type: "AD_REWARD_VERIFIED",
      title: "Verified Rewarded Ad (Non-Cash)",
      creditsAmount: CREDITS_PER_AD,
      nonWithdrawable: true,
      providerRef: txId,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  });

  res.status(200).send("OK");
});
