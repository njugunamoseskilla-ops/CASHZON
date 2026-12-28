package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PromoterRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.logAndRethrow(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val fe = generateSequence<Throwable>(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fe == null && error is CancellationException) throw error
        val exceptionToLog = fe ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    suspend fun ensurePromoterResources(userId: String, fallbackName: String): Result<Unit> {
        return try {
            val profileRef = db.collection("promoter_profiles").document(userId)
            val walletRef = db.collection("advertising_wallets").document(userId)
            val profileSnap = profileRef.get().await()
            val walletSnap = walletRef.get().await()
            if (profileSnap.exists() && walletSnap.exists()) return Result.success(Unit)
            val batch = db.batch()
            if (!profileSnap.exists()) {
                batch.set(
                    profileRef,
                    mapOf(
                        "userId" to userId,
                        "businessName" to fallbackName.ifBlank { "My Business" }.take(100),
                        "businessCategory" to "Other",
                        "websiteUrl" to "",
                        "contactPhone" to "",
                        "bio" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            if (!walletSnap.exists()) {
                batch.set(
                    walletRef,
                    mapOf(
                        "userId" to userId,
                        "availableBalanceKes" to 0L,
                        "reservedBalanceKes" to 0L,
                        "totalDepositedKes" to 0L,
                        "totalSpentKes" to 0L,
                        "totalRefundedKes" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "promoter_profiles/$userId")
            Result.failure(e)
        }
    }

    fun observePromoterProfile(userId: String): Flow<PromoterProfile?> = flow {
        emitAll(
            db.collection("promoter_profiles").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(PromoterProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.GET, "promoter_profiles/$userId")
        )
    }

    fun observeAdvertisingWallet(userId: String): Flow<AdvertisingWallet?> = flow {
        emitAll(
            db.collection("advertising_wallets").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(AdvertisingWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.GET, "advertising_wallets/$userId")
        )
    }

    fun observeAdWalletTransactions(userId: String): Flow<List<AdWalletTransaction>> = flow {
        emitAll(
            db.collection("advertising_wallets").document(userId).collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdWalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "advertising_wallets/$userId/transactions")
        )
    }

    fun observeMyDepositRequests(userId: String): Flow<List<DepositRequest>> = flow {
        emitAll(
            db.collection("deposit_requests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "deposit_requests")
        )
    }

    fun observeMyCampaigns(userId: String): Flow<List<Campaign>> = flow {
        emitAll(
            db.collection("campaigns")
                .whereEqualTo("promoterUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Campaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "campaigns")
        )
    }

    fun observeMyCampaignSubmissions(userId: String): Flow<List<CampaignSubmission>> = flow {
        emitAll(
            db.collection("campaign_submissions")
                .whereEqualTo("promoterUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CampaignSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "campaign_submissions")
        )
    }

    suspend fun updateBusinessProfile(
        businessName: String,
        businessCategory: String,
        websiteUrl: String,
        contactPhone: String,
        bio: String,
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = businessName.trim()
        val cleanUrl = websiteUrl.trim()
        if (cleanName.isEmpty() || cleanName.length > 100) {
            return Result.failure(IllegalArgumentException("Enter a valid business name (1–100 characters)."))
        }
        if (cleanUrl.isNotEmpty() && !CashZoneFormatters.isSafeWebUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Website URL must start with https:// or http://."))
        }
        return try {
            val ref = db.collection("promoter_profiles").document(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "businessName" to cleanName,
                        "businessCategory" to businessCategory.trim().take(60),
                        "websiteUrl" to cleanUrl.take(500),
                        "contactPhone" to contactPhone.trim().take(40),
                        "bio" to bio.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "businessName" to cleanName,
                        "businessCategory" to businessCategory.trim().take(60),
                        "websiteUrl" to cleanUrl.take(500),
                        "contactPhone" to contactPhone.trim().take(40),
                        "bio" to bio.trim().take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "promoter_profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun submitMpesaDepositRequest(
        profile: UserProfile,
        phoneNumber: String,
        amountKes: Long,
        mpesaReceiptCode: String,
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanPhone = phoneNumber.trim()
        val cleanReceipt = mpesaReceiptCode.trim().uppercase()
        if (!profile.activeAccount) {
            return Result.failure(IllegalStateException("Your account is suspended and cannot request deposits."))
        }
        if (!CashZoneFormatters.isValidKenyanPhone(cleanPhone)) {
            return Result.failure(IllegalArgumentException("Enter a valid M-Pesa phone number (e.g., 0712345678)."))
        }
        if (amountKes < MpesaIntegrationConfig.MIN_DEPOSIT_KES || amountKes > MpesaIntegrationConfig.MAX_DEPOSIT_KES) {
            return Result.failure(
                IllegalArgumentException(
                    "Deposit amount must be between ${CashZoneFormatters.formatKesInt(MpesaIntegrationConfig.MIN_DEPOSIT_KES)} and ${CashZoneFormatters.formatKesInt(MpesaIntegrationConfig.MAX_DEPOSIT_KES)}."
                )
            )
        }
        if (cleanReceipt.length > 40) {
            return Result.failure(IllegalArgumentException("Receipt code must be 40 characters or fewer."))
        }

        val depositRef = db.collection("deposit_requests").document()
        val walletRef = db.collection("advertising_wallets").document(uid)
        val txRef = walletRef.collection("transactions").document()
        val notifRef = db.collection("users").document(uid).collection("notifications").document()

        return try {
            // Make sure wallet document exists before logging transactions
            ensurePromoterResources(uid, profile.displayName)
            val batch = db.batch()
            batch.set(
                depositRef,
                mapOf(
                    "userId" to uid,
                    "userDisplayName" to profile.displayName.ifBlank { "Promoter" }.take(80),
                    "method" to "mpesa",
                    "phoneNumber" to cleanPhone.take(20),
                    "mpesaReceiptCode" to cleanReceipt,
                    "amountKes" to amountKes,
                    "status" to "pending_verification",
                    "adminNote" to "",
                    "reviewedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "DEPOSIT_PENDING",
                    "title" to if (cleanReceipt.isNotEmpty()) "M-Pesa Deposit ($cleanReceipt)" else "M-Pesa Deposit Request",
                    "amountKes" to amountKes,
                    "status" to "pending",
                    "referenceId" to depositRef.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Deposit awaiting verification",
                    "body" to "${CashZoneFormatters.formatKesInt(amountKes)} via M-Pesa is pending verification. Funds are credited only after confirmed settlement.",
                    "category" to "deposit",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, depositRef.path)
            Result.failure(e)
        }
    }

    suspend fun createCampaign(
        profile: UserProfile,
        existingDraft: Campaign?,
        businessName: String,
        title: String,
        description: String,
        platform: String,
        campaignType: String,
        targetUrl: String,
        instructions: String,
        imageUrl: String,
        rewardPerParticipantKes: Long,
        requiredParticipants: Long,
        durationDays: Long,
        submitForApproval: Boolean,
        sponsoredDisclosureConfirmed: Boolean = true,
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanBiz = businessName.trim()
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val cleanUrl = targetUrl.trim()
        val cleanInstr = instructions.trim()
        val cleanImg = imageUrl.trim()

        if (!profile.activeAccount) {
            return Result.failure(IllegalStateException("Suspended accounts cannot create campaigns."))
        }
        if (!sponsoredDisclosureConfirmed) {
            return Result.failure(IllegalArgumentException("Confirm the Sponsored Content Disclosure before saving or submitting."))
        }
        if (cleanBiz.length < 2 || cleanTitle.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a business name and campaign title."))
        }
        if (cleanDesc.length < 10) {
            return Result.failure(IllegalArgumentException("Description must be at least 10 characters."))
        }
        if (cleanInstr.length < 5) {
            return Result.failure(IllegalArgumentException("Provide clear participation instructions."))
        }
        if (platform !in CampaignConstants.PLATFORMS) {
            return Result.failure(IllegalArgumentException("Select a supported platform."))
        }
        if (campaignType !in CampaignConstants.LEGITIMATE_CAMPAIGN_TYPES) {
            return Result.failure(IllegalArgumentException("Select a legitimate promotional campaign type."))
        }
        if (cleanUrl.isNotEmpty() && !CashZoneFormatters.isSafeWebUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Campaign URL must start with https:// or http://."))
        }
        if (cleanImg.isNotEmpty() && !CashZoneFormatters.isSafeWebUrl(cleanImg)) {
            return Result.failure(IllegalArgumentException("Campaign image URL must start with https:// or http://."))
        }
        if (rewardPerParticipantKes < 1L || rewardPerParticipantKes > 10_000L) {
            return Result.failure(IllegalArgumentException("Reward per participant must be between KES 1 and KES 10,000."))
        }
        if (requiredParticipants < 1L || requiredParticipants > 100_000L) {
            return Result.failure(IllegalArgumentException("Participants required must be between 1 and 100,000."))
        }
        val totalBudgetKes = rewardPerParticipantKes * requiredParticipants
        val clampedDuration = durationDays.coerceIn(1L, 365L)

        return try {
            ensurePromoterResources(uid, cleanBiz)
            val walletRef = db.collection("advertising_wallets").document(uid)
            val campRef = if (existingDraft != null) {
                db.collection("campaigns").document(existingDraft.id)
            } else {
                db.collection("campaigns").document()
            }

            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val available = walletSnap.getLong("availableBalanceKes") ?: 0L
                val reserved = walletSnap.getLong("reservedBalanceKes") ?: 0L

                if (submitForApproval && available < totalBudgetKes) {
                    throw IllegalStateException(
                        "Insufficient advertising balance. Required: ${CashZoneFormatters.formatKesInt(totalBudgetKes)}, Available: ${CashZoneFormatters.formatKesInt(available)}."
                    )
                }

                val targetStatus = if (submitForApproval) "pending_approval" else "draft"
                if (existingDraft == null) {
                    val payload = buildMap<String, Any> {
                        put("promoterUid", uid)
                        put("businessName", cleanBiz.take(100))
                        put("title", cleanTitle.take(120))
                        put("description", cleanDesc.take(1200))
                        put("platform", platform)
                        put("campaignType", campaignType)
                        put("targetUrl", cleanUrl.take(500))
                        put("instructions", cleanInstr.take(1000))
                        if (cleanImg.isNotEmpty()) put("imageUrl", cleanImg.take(500))
                        put("rewardPerParticipantKes", rewardPerParticipantKes)
                        put("requiredParticipants", requiredParticipants)
                        put("totalBudgetKes", totalBudgetKes)
                        put("remainingBudgetKes", totalBudgetKes)
                        put("approvedParticipantsCount", 0L)
                        put("pendingSubmissionsCount", 0L)
                        put("durationDays", clampedDuration)
                        put("status", targetStatus)
                        put("sponsoredDisclosureConfirmed", sponsoredDisclosureConfirmed)
                        put("rejectionReason", "")
                        put("adminNote", "")
                        put("reviewedBy", "")
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    tx.set(campRef, payload)
                } else {
                    val updateMap = buildMap<String, Any> {
                        put("businessName", cleanBiz.take(100))
                        put("title", cleanTitle.take(120))
                        put("description", cleanDesc.take(1200))
                        put("platform", platform)
                        put("campaignType", campaignType)
                        put("targetUrl", cleanUrl.take(500))
                        put("instructions", cleanInstr.take(1000))
                        if (cleanImg.isNotEmpty()) put("imageUrl", cleanImg.take(500))
                        put("rewardPerParticipantKes", rewardPerParticipantKes)
                        put("requiredParticipants", requiredParticipants)
                        put("totalBudgetKes", totalBudgetKes)
                        put("remainingBudgetKes", totalBudgetKes)
                        put("durationDays", clampedDuration)
                        put("status", targetStatus)
                        put("sponsoredDisclosureConfirmed", sponsoredDisclosureConfirmed)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    tx.update(campRef, updateMap)
                }

                if (submitForApproval) {
                    tx.update(
                        walletRef,
                        mapOf(
                            "availableBalanceKes" to (available - totalBudgetKes),
                            "reservedBalanceKes" to (reserved + totalBudgetKes),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    tx.set(
                        walletRef.collection("transactions").document(),
                        mapOf(
                            "userId" to uid,
                            "type" to "CAMPAIGN_RESERVE",
                            "title" to "Reserved: $cleanTitle".take(140),
                            "amountKes" to -totalBudgetKes,
                            "status" to "completed",
                            "referenceId" to campRef.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    tx.set(
                        db.collection("users").document(uid).collection("notifications").document(),
                        mapOf(
                            "userId" to uid,
                            "title" to "Campaign submitted for review",
                            "body" to "\"$cleanTitle\" (${CashZoneFormatters.formatKesInt(totalBudgetKes)} reserved) is pending admin approval.",
                            "category" to "campaign",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                campRef.id
            }.await().let { Result.success(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "campaigns")
            Result.failure(e)
        }
    }

    suspend fun toggleCampaignPause(campaign: Campaign): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (campaign.promoterUid != uid) {
            return Result.failure(IllegalStateException("You can only manage your own campaigns."))
        }
        val nextStatus = when (campaign.status) {
            "active" -> "paused"
            "paused" -> "active"
            else -> return Result.failure(IllegalStateException("Only active or paused campaigns can be toggled."))
        }
        return try {
            db.collection("campaigns").document(campaign.id)
                .update(mapOf("status" to nextStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "campaigns/${campaign.id}")
            Result.failure(e)
        }
    }

    suspend fun cancelCampaignWithRefund(campaign: Campaign): Result<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (campaign.promoterUid != uid) {
            return Result.failure(IllegalStateException("You can only cancel your own campaigns."))
        }
        if (campaign.status !in listOf("draft", "pending_approval", "approved", "active", "paused")) {
            return Result.failure(IllegalStateException("This campaign cannot be cancelled in its current state."))
        }

        val campRef = db.collection("campaigns").document(campaign.id)
        val walletRef = db.collection("advertising_wallets").document(uid)

        return try {
            val refunded = db.runTransaction { tx ->
                val campSnap = tx.get(campRef)
                val statusNow = campSnap.getString("status") ?: ""
                if (statusNow !in listOf("draft", "pending_approval", "approved", "active", "paused")) {
                    throw IllegalStateException("Campaign was already updated or cancelled.")
                }
                val remaining = campSnap.getLong("remainingBudgetKes") ?: 0L
                val shouldRefund = statusNow != "draft" && remaining > 0L

                val walletSnap = if (shouldRefund) tx.get(walletRef) else null

                tx.update(
                    campRef,
                    mapOf(
                        "status" to "cancelled",
                        "remainingBudgetKes" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                if (shouldRefund && walletSnap != null && walletSnap.exists()) {
                    val curAvail = walletSnap.getLong("availableBalanceKes") ?: 0L
                    val curReserved = walletSnap.getLong("reservedBalanceKes") ?: 0L
                    val curRefunded = walletSnap.getLong("totalRefundedKes") ?: 0L
                    val refundAmount = remaining.coerceAtMost(curReserved)
                    if (refundAmount > 0L) {
                        tx.update(
                            walletRef,
                            mapOf(
                                "availableBalanceKes" to (curAvail + refundAmount),
                                "reservedBalanceKes" to (curReserved - refundAmount),
                                "totalRefundedKes" to (curRefunded + refundAmount),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                        tx.set(
                            walletRef.collection("transactions").document(),
                            mapOf(
                                "userId" to uid,
                                "type" to "CAMPAIGN_REFUND",
                                "title" to "Refund: ${campaign.title}".take(140),
                                "amountKes" to refundAmount,
                                "status" to "reversed",
                                "referenceId" to campaign.id,
                                "createdAt" to FieldValue.serverTimestamp(),
                            )
                        )
                        tx.set(
                            db.collection("users").document(uid).collection("notifications").document(),
                            mapOf(
                                "userId" to uid,
                                "title" to "Campaign cancelled & refunded",
                                "body" to "${CashZoneFormatters.formatKesInt(refundAmount)} unspent budget returned to your advertising wallet.",
                                "category" to "campaign",
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                    refundAmount
                } else {
                    0L
                }
            }.await()
            Result.success(refunded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "campaigns/${campaign.id}")
            Result.failure(e)
        }
    }
}
