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

/**
 * Modular repository for v3 capabilities:
 * - Separate non-withdrawable AD CREDITS ledger (read-only for clients; admin/server credits only)
 * - Customer Support Centre tickets (earners & promoters)
 * - Privacy consent tracking & Kenya DPA data access/correction/deletion requests
 * - Platform revenue ledger (admin-only immutable entries)
 */
class SupportAndComplianceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun requireAdminIdentity(): Pair<String, String> {
        val user = auth.currentUser ?: throw IllegalStateException("Administrator must be signed in.")
        return user.uid to (user.email ?: "admin@cashzone")
    }

    private fun <T> Flow<T>.logError(operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val fe = generateSequence<Throwable>(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            handleFirestoreError(fe ?: error, operation, path)
            throw error
        }

    // ---- AD CREDITS (Non-transferable, Non-withdrawable) ----

    suspend fun ensureAdCreditWallet(userId: String): Result<Unit> {
        return try {
            val ref = db.collection("ad_credit_wallets").document(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to userId,
                        "creditsBalance" to 0L,
                        "todayCreditsEarned" to 0L,
                        "todayAdsWatched" to 0L,
                        "todayDateKey" to CashZoneFormatters.todayDateKey(),
                        "totalCreditsEarned" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "ad_credit_wallets/$userId")
            Result.failure(e)
        }
    }

    fun observeAdCreditWallet(userId: String): Flow<AdCreditWallet?> = flow {
        emitAll(
            db.collection("ad_credit_wallets").document(userId).snapshots()
                .map { it.toObject(AdCreditWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logError(OperationType.GET, "ad_credit_wallets/$userId")
        )
    }

    fun observeAdCreditTransactions(userId: String): Flow<List<AdCreditTransaction>> = flow {
        emitAll(
            db.collection("ad_credit_wallets").document(userId).collection("transactions").snapshots()
                .map { snap ->
                    snap.toObjects(AdCreditTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logError(OperationType.LIST, "ad_credit_wallets/$userId/transactions")
        )
    }

    fun observeAllAdCreditWallets(): Flow<List<AdCreditWallet>> = flow {
        emitAll(
            db.collection("ad_credit_wallets").snapshots()
                .map { snap ->
                    snap.toObjects(AdCreditWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalCreditsEarned }
                }
                .logError(OperationType.LIST, "ad_credit_wallets")
        )
    }

    // ---- CUSTOMER SUPPORT TICKETS ----

    fun observeMySupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        emitAll(
            db.collection("support_tickets")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logError(OperationType.LIST, "support_tickets")
        )
    }

    fun observeAllSupportTickets(): Flow<List<SupportTicket>> = flow {
        emitAll(
            db.collection("support_tickets").snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logError(OperationType.LIST, "support_tickets")
        )
    }

    suspend fun submitSupportTicket(
        profile: UserProfile,
        category: String,
        subject: String,
        message: String,
        referenceId: String,
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanSubject = subject.trim()
        val cleanMessage = message.trim()
        val validCats = SupportConstants.CATEGORIES.map { it.first }
        if (category !in validCats) {
            return Result.failure(IllegalArgumentException("Select a valid support category."))
        }
        if (cleanSubject.length < 3) {
            return Result.failure(IllegalArgumentException("Subject must be at least 3 characters."))
        }
        if (cleanMessage.length < 10) {
            return Result.failure(IllegalArgumentException("Please describe your issue in at least 10 characters."))
        }
        return try {
            val ref = db.collection("support_tickets").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "userDisplayName" to profile.displayName.ifBlank { "Member" }.take(80),
                    "userEmail" to profile.email.ifBlank { auth.currentUser?.email ?: "member@cashzone" }.take(160),
                    "userRole" to if (profile.accountRole in listOf("earner", "promoter")) profile.accountRole else "",
                    "category" to category,
                    "subject" to cleanSubject.take(120),
                    "message" to cleanMessage.take(1500),
                    "referenceId" to referenceId.trim().take(128),
                    "status" to "open",
                    "adminResponse" to "",
                    "handledBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "support_tickets")
            Result.failure(e)
        }
    }

    suspend fun respondToSupportTicket(
        ticket: SupportTicket,
        status: String,
        adminResponse: String,
    ): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        if (status !in listOf("open", "in_progress", "resolved", "closed")) {
            return Result.failure(IllegalArgumentException("Invalid ticket status."))
        }
        return try {
            val batch = db.batch()
            val ref = db.collection("support_tickets").document(ticket.id)
            batch.update(
                ref,
                mapOf(
                    "status" to status,
                    "adminResponse" to adminResponse.trim().take(1500),
                    "handledBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("users").document(ticket.userId).collection("notifications").document(),
                mapOf(
                    "userId" to ticket.userId,
                    "title" to "Support ticket updated ($status)",
                    "body" to "Re: \"${ticket.subject}\". Open Support Centre to view the administrator reply.",
                    "category" to "announcement",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "SUPPORT_TICKET_$status".uppercase(),
                    "targetType" to "support_ticket",
                    "targetId" to ticket.id,
                    "summary" to "Updated ticket \"${ticket.subject.take(60)}\" to $status.",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "support_tickets/${ticket.id}")
            Result.failure(e)
        }
    }

    // ---- PRIVACY CONSENTS & DATA RIGHTS ----

    fun observeUserConsent(userId: String): Flow<UserConsent?> = flow {
        emitAll(
            db.collection("user_consents").document(userId).snapshots()
                .map { it.toObject(UserConsent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logError(OperationType.GET, "user_consents/$userId")
        )
    }

    suspend fun saveUserConsent(
        termsAccepted: Boolean,
        privacyAccepted: Boolean,
        sponsoredDisclosureAccepted: Boolean,
        marketingOptIn: Boolean,
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("user_consents").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "termsAccepted" to termsAccepted,
                    "privacyAccepted" to privacyAccepted,
                    "sponsoredDisclosureAccepted" to sponsoredDisclosureAccepted,
                    "marketingOptIn" to marketingOptIn,
                    "consentVersion" to AdCreditsConfig.CONSENT_VERSION,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "user_consents/$uid")
            Result.failure(e)
        }
    }

    fun observeMyDataRequests(userId: String): Flow<List<DataRequest>> = flow {
        emitAll(
            db.collection("data_requests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DataRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logError(OperationType.LIST, "data_requests")
        )
    }

    fun observeAllDataRequests(): Flow<List<DataRequest>> = flow {
        emitAll(
            db.collection("data_requests").snapshots()
                .map { snap ->
                    snap.toObjects(DataRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logError(OperationType.LIST, "data_requests")
        )
    }

    suspend fun submitDataRequest(
        profile: UserProfile,
        requestType: String,
        details: String,
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanDetails = details.trim()
        if (requestType !in listOf("account_deletion", "data_access", "data_correction")) {
            return Result.failure(IllegalArgumentException("Select a valid request type."))
        }
        if (cleanDetails.length < 5) {
            return Result.failure(IllegalArgumentException("Provide at least 5 characters of detail."))
        }
        return try {
            db.collection("data_requests").document().set(
                mapOf(
                    "userId" to uid,
                    "userEmail" to profile.email.ifBlank { auth.currentUser?.email ?: "member@cashzone" }.take(160),
                    "requestType" to requestType,
                    "details" to cleanDetails.take(1000),
                    "status" to "pending",
                    "adminNote" to "",
                    "handledBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "data_requests")
            Result.failure(e)
        }
    }

    suspend fun reviewDataRequest(
        request: DataRequest,
        status: String,
        adminNote: String,
    ): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        if (status !in listOf("pending", "in_review", "completed", "rejected")) {
            return Result.failure(IllegalArgumentException("Invalid request status."))
        }
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("data_requests").document(request.id),
                mapOf(
                    "status" to status,
                    "adminNote" to adminNote.trim().take(500),
                    "handledBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "DATA_REQUEST_$status".uppercase(),
                    "targetType" to "data_request",
                    "targetId" to request.id,
                    "summary" to "${request.requestType} for ${request.userEmail} -> $status.",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "data_requests/${request.id}")
            Result.failure(e)
        }
    }

    // ---- PLATFORM REVENUE LEDGER (Admin-only immutable) ----

    fun observePlatformRevenue(): Flow<List<PlatformRevenueEntry>> = flow {
        emitAll(
            db.collection("platform_revenue").snapshots()
                .map { snap ->
                    snap.toObjects(PlatformRevenueEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logError(OperationType.LIST, "platform_revenue")
        )
    }

    suspend fun recordPlatformRevenue(
        sourceType: String,
        amountKes: Long,
        referenceId: String,
        description: String,
    ): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        val validSources = PlatformRevenueConstants.SOURCE_TYPES.map { it.first }
        if (sourceType !in validSources) {
            return Result.failure(IllegalArgumentException("Select a valid revenue source."))
        }
        if (amountKes <= 0L || amountKes > 100_000_000L) {
            return Result.failure(IllegalArgumentException("Amount must be a positive KES integer."))
        }
        val cleanDesc = description.trim()
        if (cleanDesc.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a description (at least 3 characters)."))
        }
        return try {
            val batch = db.batch()
            val entryRef = db.collection("platform_revenue").document()
            batch.set(
                entryRef,
                mapOf(
                    "sourceType" to sourceType,
                    "amountKes" to amountKes,
                    "referenceId" to referenceId.trim().take(128),
                    "description" to cleanDesc.take(400),
                    "recordedBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "REVENUE_RECORDED",
                    "targetType" to "platform_revenue",
                    "targetId" to entryRef.id,
                    "summary" to "Recorded ${CashZoneFormatters.formatKesInt(amountKes)} ($sourceType): ${cleanDesc.take(80)}",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "platform_revenue")
            Result.failure(e)
        }
    }
}
