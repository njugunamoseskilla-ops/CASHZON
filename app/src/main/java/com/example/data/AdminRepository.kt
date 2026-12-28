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

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireAdminIdentity(): Pair<String, String> {
        val user = auth.currentUser
            ?: throw IllegalStateException("Administrator must be signed in.")
        return user.uid to (user.email ?: "admin@cashzone")
    }

    private fun <T> Flow<T>.logAdminError(operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            handleFirestoreError(firestoreError ?: error, operation, path)
            throw error
        }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "users")
        )
    }

    fun observeAllTasks(): Flow<List<RewardTask>> = flow {
        emitAll(
            db.collection("tasks").snapshots()
                .map { snap ->
                    snap.toObjects(RewardTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "tasks")
        )
    }

    fun observeAllSubmissions(): Flow<List<TaskSubmission>> = flow {
        emitAll(
            db.collection("task_submissions").snapshots()
                .map { snap ->
                    snap.toObjects(TaskSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "task_submissions")
        )
    }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        emitAll(
            db.collection("withdrawals").snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "withdrawals")
        )
    }

    fun observeAllReferrals(): Flow<List<ReferralRecord>> = flow {
        emitAll(
            db.collection("referrals").snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "referrals")
        )
    }

    fun observeAllAnnouncements(): Flow<List<Announcement>> = flow {
        emitAll(
            db.collection("announcements").snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "announcements")
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        emitAll(
            db.collection("audit_logs").snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(100)
                }
                .logAdminError(OperationType.LIST, "audit_logs")
        )
    }

    fun observeAllCampaigns(): Flow<List<Campaign>> = flow {
        emitAll(
            db.collection("campaigns").snapshots()
                .map { snap ->
                    snap.toObjects(Campaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "campaigns")
        )
    }

    fun observeAllCampaignSubmissions(): Flow<List<CampaignSubmission>> = flow {
        emitAll(
            db.collection("campaign_submissions").snapshots()
                .map { snap ->
                    snap.toObjects(CampaignSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "campaign_submissions")
        )
    }

    fun observeAllDepositRequests(): Flow<List<DepositRequest>> = flow {
        emitAll(
            db.collection("deposit_requests").snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "deposit_requests")
        )
    }

    fun observeAllAdvertisingWallets(): Flow<List<AdvertisingWallet>> = flow {
        emitAll(
            db.collection("advertising_wallets").snapshots()
                .map { snap ->
                    snap.toObjects(AdvertisingWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAdminError(OperationType.LIST, "advertising_wallets")
        )
    }

    fun observeAllCampaignReports(): Flow<List<CampaignReport>> = flow {
        emitAll(
            db.collection("campaign_reports").snapshots()
                .map { snap ->
                    snap.toObjects(CampaignReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "campaign_reports")
        )
    }

    fun observeAllRoleChangeRequests(): Flow<List<RoleChangeRequest>> = flow {
        emitAll(
            db.collection("role_change_requests").snapshots()
                .map { snap ->
                    snap.toObjects(RoleChangeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAdminError(OperationType.LIST, "role_change_requests")
        )
    }

    private fun auditLogMap(
        adminUid: String,
        adminEmail: String,
        action: String,
        targetType: String,
        targetId: String,
        summary: String,
    ): Map<String, Any> = mapOf(
        "adminUid" to adminUid,
        "adminEmail" to adminEmail.take(160),
        "action" to action.take(80),
        "targetType" to targetType.take(60),
        "targetId" to targetId.take(128),
        "summary" to summary.take(400),
        "createdAt" to FieldValue.serverTimestamp(),
    )

    suspend fun initializeStarterCatalog(): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val batch = db.batch()
            batch.set(
                db.collection("settings").document("app"),
                mapOf(
                    "pointsPerKes" to 10L,
                    "dailyCheckInPoints" to 50L,
                    "streakBonusPoints" to 10L,
                    "adRewardPoints" to 20L,
                    "dailyAdLimit" to 5L,
                    "adsEnabled" to false,
                    "referralBonusPoints" to 150L,
                    "minWithdrawalKes" to 100L,
                    "dailyEarningLimitPoints" to 2000L,
                    "appAnnouncement" to "Welcome to CASHZONE! Complete daily check-ins and verified social tasks to earn points redeemable in KES.",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val starterTasks = listOf(
                Triple("Follow CASHZONE on Instagram", "Instagram", 80L) to
                    Pair("Follow the official CASHZONE Instagram page and submit your Instagram handle for manual review.", "https://instagram.com"),
                Triple("Subscribe on YouTube", "YouTube", 120L) to
                    Pair("Subscribe to our featured creator channel and enter your YouTube display handle as proof.", "https://youtube.com"),
                Triple("Engage on TikTok", "TikTok", 90L) to
                    Pair("Follow and watch our partner announcement on TikTok, then provide your username.", "https://tiktok.com"),
                Triple("Visit Partner Website", "Website", 50L) to
                    Pair("Explore our featured partner guide and share the headline you read as completion proof.", "https://example.com"),
            )
            starterTasks.forEachIndexed { idx, (meta, details) ->
                val ref = db.collection("tasks").document("starter_task_${idx + 1}")
                batch.set(
                    ref,
                    mapOf(
                        "title" to meta.first,
                        "description" to details.first,
                        "category" to meta.second,
                        "rewardPoints" to meta.third,
                        "targetUrl" to details.second,
                        "maxCompletions" to 500L,
                        "completionsCount" to 0L,
                        "active" to true,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            val annRef = db.collection("announcements").document("welcome_launch")
            batch.set(
                annRef,
                mapOf(
                    "title" to "CASHZONE Rewards Live",
                    "message" to "Daily check-ins, social tasks, and referral bonuses are active. Withdrawals are manually verified and processed by administrators.",
                    "priority" to "promo",
                    "active" to true,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                auditLogMap(
                    adminUid, adminEmail, "INIT_STARTER_CATALOG",
                    "settings", "app", "Initialized default settings, 4 starter tasks, and launch announcement."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "settings/app")
            Result.failure(e)
        }
    }

    suspend fun updateSettings(settings: AppSettings): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val batch = db.batch()
            batch.set(
                db.collection("settings").document("app"),
                mapOf(
                    "pointsPerKes" to settings.pointsPerKes.coerceIn(1L, 10000L),
                    "dailyCheckInPoints" to settings.dailyCheckInPoints.coerceIn(0L, 10000L),
                    "streakBonusPoints" to settings.streakBonusPoints.coerceIn(0L, 5000L),
                    "adRewardPoints" to settings.adRewardPoints.coerceIn(0L, 5000L),
                    "dailyAdLimit" to settings.dailyAdLimit.coerceIn(0L, 100L),
                    "adsEnabled" to settings.adsEnabled,
                    "referralBonusPoints" to settings.referralBonusPoints.coerceIn(0L, 50000L),
                    "minWithdrawalKes" to settings.minWithdrawalKes.coerceIn(10L, 100000L),
                    "dailyEarningLimitPoints" to settings.dailyEarningLimitPoints.coerceIn(0L, 1000000L),
                    "appAnnouncement" to settings.appAnnouncement.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                auditLogMap(
                    adminUid, adminEmail, "UPDATE_SETTINGS", "settings", "app",
                    "Rate=${settings.pointsPerKes} pts/KES, CheckIn=${settings.dailyCheckInPoints}, MinWd=KES ${settings.minWithdrawalKes}"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "settings/app")
            Result.failure(e)
        }
    }

    suspend fun setUserAccountStatus(targetUser: UserProfile, newStatus: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            require(newStatus in listOf("active", "suspended"))
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUser.userId),
                mapOf("accountStatus" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("users").document(targetUser.userId).collection("notifications").document(),
                mapOf(
                    "userId" to targetUser.userId,
                    "title" to if (newStatus == "active") "Account reactivated" else "Account suspended",
                    "body" to if (newStatus == "active") {
                        "Your CASHZONE account is active again. You can continue earning."
                    } else {
                        "Your account has been temporarily suspended by an administrator."
                    },
                    "category" to "announcement",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                auditLogMap(
                    adminUid, adminEmail, "USER_STATUS_$newStatus".uppercase(),
                    "user", targetUser.userId, "Set ${targetUser.displayName} status to $newStatus."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${targetUser.userId}")
            Result.failure(e)
        }
    }

    suspend fun adjustUserPoints(targetUser: UserProfile, delta: Long, reason: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            if (delta == 0L) return Result.failure(IllegalArgumentException("Enter a non-zero points adjustment."))
            val newBalance = (targetUser.pointsBalance + delta).coerceAtLeast(0L)
            val actualDelta = newBalance - targetUser.pointsBalance
            val newTotal = (targetUser.totalEarnedPoints + actualDelta.coerceAtLeast(0L))
            val userRef = db.collection("users").document(targetUser.userId)
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "pointsBalance" to newBalance,
                    "totalEarnedPoints" to newTotal,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to targetUser.userId,
                    "type" to "ADMIN_ADJUSTMENT",
                    "title" to reason.trim().ifBlank { "Administrator adjustment" }.take(140),
                    "pointsAmount" to actualDelta,
                    "status" to "completed",
                    "referenceId" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                userRef.collection("notifications").document(),
                mapOf(
                    "userId" to targetUser.userId,
                    "title" to "Balance updated by admin",
                    "body" to "${if (actualDelta >= 0) "+" else ""}$actualDelta pts: ${reason.trim().ifBlank { "Account adjustment" }}",
                    "category" to "announcement",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                auditLogMap(
                    adminUid, adminEmail, "ADJUST_POINTS", "user", targetUser.userId,
                    "Adjusted ${targetUser.displayName} by $actualDelta pts ($reason)."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${targetUser.userId}")
            Result.failure(e)
        }
    }

    suspend fun saveTask(existingTask: RewardTask?, title: String, description: String, category: String, rewardPoints: Long, targetUrl: String, maxCompletions: Long, active: Boolean): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanUrl = targetUrl.trim()
            if (cleanTitle.length < 3 || cleanDesc.length < 5) {
                return Result.failure(IllegalArgumentException("Provide a clear task title and description."))
            }
            if (cleanUrl.isNotEmpty() && !CashZoneFormatters.isSafeWebUrl(cleanUrl)) {
                return Result.failure(IllegalArgumentException("Task link must start with https:// or http://."))
            }
            if (rewardPoints < 1L || maxCompletions < 1L) {
                return Result.failure(IllegalArgumentException("Reward points and limit must be at least 1."))
            }
            val batch = db.batch()
            if (existingTask == null) {
                val ref = db.collection("tasks").document()
                batch.set(
                    ref,
                    mapOf(
                        "title" to cleanTitle.take(120),
                        "description" to cleanDesc.take(1000),
                        "category" to category,
                        "rewardPoints" to rewardPoints,
                        "targetUrl" to cleanUrl.take(500),
                        "maxCompletions" to maxCompletions,
                        "completionsCount" to 0L,
                        "active" to active,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    db.collection("audit_logs").document(),
                    auditLogMap(adminUid, adminEmail, "CREATE_TASK", "task", ref.id, "Created task: $cleanTitle (+$rewardPoints pts)")
                )
            } else {
                val ref = db.collection("tasks").document(existingTask.id)
                batch.update(
                    ref,
                    mapOf(
                        "title" to cleanTitle.take(120),
                        "description" to cleanDesc.take(1000),
                        "category" to category,
                        "rewardPoints" to rewardPoints,
                        "targetUrl" to cleanUrl.take(500),
                        "maxCompletions" to maxCompletions.coerceAtLeast(existingTask.completionsCount.coerceAtLeast(1L)),
                        "completionsCount" to existingTask.completionsCount,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    db.collection("audit_logs").document(),
                    auditLogMap(adminUid, adminEmail, "UPDATE_TASK", "task", ref.id, "Updated task: $cleanTitle")
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tasks")
            Result.failure(e)
        }
    }

    suspend fun deleteTask(task: RewardTask): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val batch = db.batch()
            batch.delete(db.collection("tasks").document(task.id))
            batch.set(
                db.collection("audit_logs").document(),
                auditLogMap(adminUid, adminEmail, "DELETE_TASK", "task", task.id, "Deleted task: ${task.title}")
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tasks/${task.id}")
            Result.failure(e)
        }
    }

    suspend fun reviewTaskSubmission(submission: TaskSubmission, approve: Boolean, note: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val subRef = db.collection("task_submissions").document(submission.id)
            val userRef = db.collection("users").document(submission.userId)
            val taskRef = db.collection("tasks").document(submission.taskId)
            val today = CashZoneFormatters.todayDateKey()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val taskSnap = if (approve) tx.get(taskRef) else null
                val status = if (approve) "approved" else "rejected"
                val cleanNote = note.trim().take(400)

                tx.update(
                    subRef,
                    mapOf(
                        "status" to status,
                        "adminNote" to cleanNote,
                        "reviewedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                if (approve && userSnap.exists()) {
                    val curBalance = (userSnap.getLong("pointsBalance") ?: 0L)
                    val curTotal = (userSnap.getLong("totalEarnedPoints") ?: 0L)
                    val curToday = if (userSnap.getString("dailyEarnedDate") == today) {
                        (userSnap.getLong("todayEarnedPoints") ?: 0L)
                    } else 0L

                    tx.update(
                        userRef,
                        mapOf(
                            "pointsBalance" to curBalance + submission.rewardPoints,
                            "totalEarnedPoints" to curTotal + submission.rewardPoints,
                            "todayEarnedPoints" to curToday + submission.rewardPoints,
                            "dailyEarnedDate" to today,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    if (taskSnap != null && taskSnap.exists()) {
                        val count = taskSnap.getLong("completionsCount") ?: 0L
                        val maxCount = taskSnap.getLong("maxCompletions") ?: (count + 1L)
                        if (count < maxCount) {
                            tx.update(
                                taskRef,
                                mapOf(
                                    "completionsCount" to count + 1L,
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                        }
                    }
                    tx.set(
                        userRef.collection("transactions").document(),
                        mapOf(
                            "userId" to submission.userId,
                            "type" to "TASK_REWARD",
                            "title" to "Task: ${submission.taskTitle}".take(140),
                            "pointsAmount" to submission.rewardPoints,
                            "status" to "completed",
                            "referenceId" to submission.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                tx.set(
                    userRef.collection("notifications").document(),
                    mapOf(
                        "userId" to submission.userId,
                        "title" to if (approve) "Task approved: +${submission.rewardPoints} pts" else "Task submission rejected",
                        "body" to if (approve) {
                            "\"${submission.taskTitle}\" was verified and points were credited to your wallet."
                        } else {
                            "\"${submission.taskTitle}\" was not approved. ${cleanNote.ifBlank { "Please verify proof requirements." }}"
                        },
                        "category" to "task",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    db.collection("audit_logs").document(),
                    auditLogMap(
                        adminUid, adminEmail,
                        if (approve) "APPROVE_SUBMISSION" else "REJECT_SUBMISSION",
                        "task_submission", submission.id,
                        "${if (approve) "Approved" else "Rejected"} ${submission.taskTitle} for ${submission.userDisplayName}"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "task_submissions/${submission.id}")
            Result.failure(e)
        }
    }

    suspend fun reviewReferral(referral: ReferralRecord, approve: Boolean): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val refDoc = db.collection("referrals").document(referral.id)
            val referrerRef = db.collection("users").document(referral.referrerUid)
            val today = CashZoneFormatters.todayDateKey()

            db.runTransaction { tx ->
                val userSnap = tx.get(referrerRef)
                val newStatus = if (approve) "approved" else "rejected"
                tx.update(
                    refDoc,
                    mapOf(
                        "status" to newStatus,
                        "bonusPoints" to referral.bonusPoints,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                if (approve && userSnap.exists() && referral.bonusPoints > 0L) {
                    val curBalance = userSnap.getLong("pointsBalance") ?: 0L
                    val curTotal = userSnap.getLong("totalEarnedPoints") ?: 0L
                    val curToday = if (userSnap.getString("dailyEarnedDate") == today) {
                        userSnap.getLong("todayEarnedPoints") ?: 0L
                    } else 0L
                    tx.update(
                        referrerRef,
                        mapOf(
                            "pointsBalance" to curBalance + referral.bonusPoints,
                            "totalEarnedPoints" to curTotal + referral.bonusPoints,
                            "todayEarnedPoints" to curToday + referral.bonusPoints,
                            "dailyEarnedDate" to today,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    tx.set(
                        referrerRef.collection("transactions").document(),
                        mapOf(
                            "userId" to referral.referrerUid,
                            "type" to "REFERRAL_BONUS",
                            "title" to "Referral Bonus (${referral.referredName})".take(140),
                            "pointsAmount" to referral.bonusPoints,
                            "status" to "completed",
                            "referenceId" to referral.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                tx.set(
                    referrerRef.collection("notifications").document(),
                    mapOf(
                        "userId" to referral.referrerUid,
                        "title" to if (approve) "Referral bonus credited: +${referral.bonusPoints} pts" else "Referral not approved",
                        "body" to if (approve) {
                            "Your referral of ${referral.referredName} was verified."
                        } else {
                            "Referral for ${referral.referredName} did not meet verification requirements."
                        },
                        "category" to "referral",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    db.collection("audit_logs").document(),
                    auditLogMap(
                        adminUid, adminEmail,
                        if (approve) "APPROVE_REFERRAL" else "REJECT_REFERRAL",
                        "referral", referral.id,
                        "${if (approve) "Approved" else "Rejected"} referral from ${referral.referredName}"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referrals/${referral.id}")
            Result.failure(e)
        }
    }

    suspend fun updateWithdrawalStatus(
        request: WithdrawalRequest,
        newStatus: String,
        adminNote: String,
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            require(newStatus in listOf("approved", "rejected", "paid"))
            val wdRef = db.collection("withdrawals").document(request.id)
            val userRef = db.collection("users").document(request.userId)
            val cleanNote = adminNote.trim().take(400)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                tx.update(
                    wdRef,
                    mapOf(
                        "status" to newStatus,
                        "adminNote" to cleanNote,
                        "reviewedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                if (userSnap.exists()) {
                    val curBalance = userSnap.getLong("pointsBalance") ?: 0L
                    val curPending = userSnap.getLong("pendingPoints") ?: 0L
                    when (newStatus) {
                        "rejected" -> {
                            tx.update(
                                userRef,
                                mapOf(
                                    "pointsBalance" to curBalance + request.amountPoints,
                                    "pendingPoints" to (curPending - request.amountPoints).coerceAtLeast(0L),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                            tx.set(
                                userRef.collection("transactions").document(),
                                mapOf(
                                    "userId" to request.userId,
                                    "type" to "WITHDRAWAL_REFUND",
                                    "title" to "Refund: Withdrawal Rejected",
                                    "pointsAmount" to request.amountPoints,
                                    "status" to "reversed",
                                    "referenceId" to request.id,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                )
                            )
                        }
                        "paid" -> {
                            tx.update(
                                userRef,
                                mapOf(
                                    "pendingPoints" to (curPending - request.amountPoints).coerceAtLeast(0L),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                            tx.set(
                                userRef.collection("transactions").document(),
                                mapOf(
                                    "userId" to request.userId,
                                    "type" to "WITHDRAWAL_PAID",
                                    "title" to "Payout Processed (${CashZoneFormatters.formatKesInt(request.amountKes)})",
                                    "pointsAmount" to -request.amountPoints,
                                    "status" to "completed",
                                    "referenceId" to request.id,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                )
                            )
                        }
                    }
                }
                tx.set(
                    userRef.collection("notifications").document(),
                    mapOf(
                        "userId" to request.userId,
                        "title" to "Withdrawal ${newStatus.replaceFirstChar { it.uppercase() }}",
                        "body" to "${CashZoneFormatters.formatKesInt(request.amountKes)} request marked $newStatus. ${cleanNote.ifBlank { "" }}".trim(),
                        "category" to "withdrawal",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    db.collection("audit_logs").document(),
                    auditLogMap(
                        adminUid, adminEmail, "WITHDRAWAL_${newStatus.uppercase()}",
                        "withdrawal", request.id,
                        "Marked ${CashZoneFormatters.formatKesInt(request.amountKes)} for ${request.userDisplayName} as $newStatus."
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawals/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun saveAnnouncement(title: String, message: String, priority: String, active: Boolean): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val cleanTitle = title.trim()
            val cleanMessage = message.trim()
            if (cleanTitle.length < 3 || cleanMessage.length < 5) {
                return Result.failure(IllegalArgumentException("Provide a title and announcement message."))
            }
            val ref = db.collection("announcements").document()
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "title" to cleanTitle.take(120),
                    "message" to cleanMessage.take(1000),
                    "priority" to priority,
                    "active" to active,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                auditLogMap(adminUid, adminEmail, "CREATE_ANNOUNCEMENT", "announcement", ref.id, "Posted: $cleanTitle")
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcement: Announcement): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val batch = db.batch()
            batch.delete(db.collection("announcements").document(announcement.id))
            batch.set(
                db.collection("audit_logs").document(),
                auditLogMap(adminUid, adminEmail, "DELETE_ANNOUNCEMENT", "announcement", announcement.id, "Deleted: ${announcement.title}")
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "announcements/${announcement.id}")
            Result.failure(e)
        }
    }

    suspend fun reviewDepositRequest(request: DepositRequest, verify: Boolean, note: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val depRef = db.collection("deposit_requests").document(request.id)
            val walletRef = db.collection("advertising_wallets").document(request.userId)
            val cleanNote = note.trim().take(400)
            val newStatus = if (verify) "verified" else "rejected"

            db.runTransaction { tx ->
                val depSnap = tx.get(depRef)
                if (depSnap.getString("status") != "pending_verification") {
                    throw IllegalStateException("This deposit request has already been processed.")
                }
                val walletSnap = tx.get(walletRef)
                tx.update(
                    depRef,
                    mapOf(
                        "status" to newStatus,
                        "adminNote" to cleanNote,
                        "reviewedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                if (verify) {
                    val curAvail = if (walletSnap.exists()) walletSnap.getLong("availableBalanceKes") ?: 0L else 0L
                    val curRes = if (walletSnap.exists()) walletSnap.getLong("reservedBalanceKes") ?: 0L else 0L
                    val curDep = if (walletSnap.exists()) walletSnap.getLong("totalDepositedKes") ?: 0L else 0L
                    val curSpent = if (walletSnap.exists()) walletSnap.getLong("totalSpentKes") ?: 0L else 0L
                    val curRef = if (walletSnap.exists()) walletSnap.getLong("totalRefundedKes") ?: 0L else 0L
                    if (walletSnap.exists()) {
                        tx.update(
                            walletRef,
                            mapOf(
                                "availableBalanceKes" to (curAvail + request.amountKes),
                                "totalDepositedKes" to (curDep + request.amountKes),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    } else {
                        tx.set(
                            walletRef,
                            mapOf(
                                "userId" to request.userId,
                                "availableBalanceKes" to request.amountKes,
                                "reservedBalanceKes" to curRes,
                                "totalDepositedKes" to request.amountKes,
                                "totalSpentKes" to curSpent,
                                "totalRefundedKes" to curRef,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                    tx.set(
                        walletRef.collection("transactions").document(),
                        mapOf(
                            "userId" to request.userId,
                            "type" to "DEPOSIT_VERIFIED",
                            "title" to "M-Pesa Deposit Verified (${request.mpesaReceiptCode.ifBlank { "Manual" }})".take(140),
                            "amountKes" to request.amountKes,
                            "status" to "completed",
                            "referenceId" to request.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    tx.set(
                        walletRef.collection("transactions").document(),
                        mapOf(
                            "userId" to request.userId,
                            "type" to "DEPOSIT_REJECTED",
                            "title" to "Deposit Rejected (${request.mpesaReceiptCode.ifBlank { "Unverified" }})".take(140),
                            "amountKes" to 0L,
                            "status" to "rejected",
                            "referenceId" to request.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                tx.set(
                    db.collection("users").document(request.userId).collection("notifications").document(),
                    mapOf(
                        "userId" to request.userId,
                        "title" to if (verify) "Deposit verified: +${CashZoneFormatters.formatKesInt(request.amountKes)}" else "Deposit rejected",
                        "body" to if (verify) {
                            "Your M-Pesa deposit was verified and credited to your advertising wallet."
                        } else {
                            "Your deposit request could not be verified. ${cleanNote.ifBlank { "Check your receipt details." }}"
                        },
                        "category" to "deposit",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    db.collection("audit_logs").document(),
                    auditLogMap(
                        adminUid, adminEmail,
                        if (verify) "VERIFY_DEPOSIT" else "REJECT_DEPOSIT",
                        "deposit_request", request.id,
                        "${if (verify) "Verified" else "Rejected"} ${CashZoneFormatters.formatKesInt(request.amountKes)} for ${request.userDisplayName}"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "deposit_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun reviewCampaign(
        campaign: Campaign,
        newStatus: String,
        reasonOrNote: String,
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            require(newStatus in listOf("approved", "active", "paused", "rejected", "cancelled"))
            val campRef = db.collection("campaigns").document(campaign.id)
            val walletRef = db.collection("advertising_wallets").document(campaign.promoterUid)
            val cleanNote = reasonOrNote.trim().take(500)

            if (newStatus == "rejected" && cleanNote.length < 3) {
                return Result.failure(IllegalArgumentException("Provide a clear rejection reason."))
            }

            db.runTransaction { tx ->
                val campSnap = tx.get(campRef)
                val oldStatus = campSnap.getString("status") ?: ""
                val remaining = campSnap.getLong("remainingBudgetKes") ?: 0L
                val shouldRefund = (newStatus == "rejected" || newStatus == "cancelled") &&
                    oldStatus != "draft" && oldStatus != "rejected" && oldStatus != "cancelled" &&
                    remaining > 0L
                val walletSnap = if (shouldRefund) tx.get(walletRef) else null

                val updateData = buildMap<String, Any> {
                    put("status", newStatus)
                    put("rejectionReason", if (newStatus == "rejected") cleanNote else (campSnap.getString("rejectionReason") ?: ""))
                    put("adminNote", cleanNote)
                    put("reviewedBy", adminUid)
                    if (shouldRefund) put("remainingBudgetKes", 0L)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.update(campRef, updateData)

                if (shouldRefund && walletSnap != null && walletSnap.exists()) {
                    val curAvail = walletSnap.getLong("availableBalanceKes") ?: 0L
                    val curRes = walletSnap.getLong("reservedBalanceKes") ?: 0L
                    val curRef = walletSnap.getLong("totalRefundedKes") ?: 0L
                    val refundAmt = remaining.coerceAtMost(curRes)
                    if (refundAmt > 0L) {
                        tx.update(
                            walletRef,
                            mapOf(
                                "availableBalanceKes" to (curAvail + refundAmt),
                                "reservedBalanceKes" to (curRes - refundAmt),
                                "totalRefundedKes" to (curRef + refundAmt),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                        tx.set(
                            walletRef.collection("transactions").document(),
                            mapOf(
                                "userId" to campaign.promoterUid,
                                "type" to "CAMPAIGN_REFUND",
                                "title" to "Refund ($newStatus): ${campaign.title}".take(140),
                                "amountKes" to refundAmt,
                                "status" to "reversed",
                                "referenceId" to campaign.id,
                                "createdAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }
                tx.set(
                    db.collection("users").document(campaign.promoterUid).collection("notifications").document(),
                    mapOf(
                        "userId" to campaign.promoterUid,
                        "title" to "Campaign ${CashZoneFormatters.formatCampaignStatus(newStatus)}",
                        "body" to "\"${campaign.title}\" status is now ${CashZoneFormatters.formatCampaignStatus(newStatus)}. ${cleanNote}".trim(),
                        "category" to "campaign",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    db.collection("audit_logs").document(),
                    auditLogMap(
                        adminUid, adminEmail, "CAMPAIGN_${newStatus.uppercase()}",
                        "campaign", campaign.id,
                        "Set campaign '${campaign.title}' to $newStatus. $cleanNote"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "campaigns/${campaign.id}")
            Result.failure(e)
        }
    }

    suspend fun reviewCampaignSubmission(
        submission: CampaignSubmission,
        approve: Boolean,
        note: String,
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val subRef = db.collection("campaign_submissions").document(submission.id)
            val campRef = db.collection("campaigns").document(submission.campaignId)
            val walletRef = db.collection("advertising_wallets").document(submission.promoterUid)
            val earnerRef = db.collection("users").document(submission.earnerUid)
            val today = CashZoneFormatters.todayDateKey()
            val cleanNote = note.trim().take(400)

            db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                if (subSnap.getString("status") != "pending") {
                    throw IllegalStateException("This submission has already been reviewed.")
                }
                val campSnap = if (approve) tx.get(campRef) else null
                val walletSnap = if (approve) tx.get(walletRef) else null
                val earnerSnap = if (approve) tx.get(earnerRef) else null

                if (approve) {
                    if (campSnap == null || !campSnap.exists()) {
                        throw IllegalStateException("Parent campaign no longer exists.")
                    }
                    val approvedCount = campSnap.getLong("approvedParticipantsCount") ?: 0L
                    val requiredCount = campSnap.getLong("requiredParticipants") ?: 0L
                    val remainingBudget = campSnap.getLong("remainingBudgetKes") ?: 0L
                    if (approvedCount >= requiredCount) {
                        throw IllegalStateException("Campaign participant limit already reached.")
                    }
                    if (remainingBudget < submission.rewardKes) {
                        throw IllegalStateException("Insufficient remaining campaign budget.")
                    }
                    val nextCount = approvedCount + 1L
                    val nextBudget = remainingBudget - submission.rewardKes
                    val nextCampStatus = if (nextCount >= requiredCount) "completed" else (campSnap.getString("status") ?: "active")
                    tx.update(
                        campRef,
                        mapOf(
                            "approvedParticipantsCount" to nextCount,
                            "remainingBudgetKes" to nextBudget,
                            "status" to nextCampStatus,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    if (walletSnap != null && walletSnap.exists()) {
                        val curRes = walletSnap.getLong("reservedBalanceKes") ?: 0L
                        val curSpent = walletSnap.getLong("totalSpentKes") ?: 0L
                        tx.update(
                            walletRef,
                            mapOf(
                                "reservedBalanceKes" to (curRes - submission.rewardKes).coerceAtLeast(0L),
                                "totalSpentKes" to (curSpent + submission.rewardKes),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                        tx.set(
                            walletRef.collection("transactions").document(),
                            mapOf(
                                "userId" to submission.promoterUid,
                                "type" to "CAMPAIGN_SPEND",
                                "title" to "Verified Participant: ${submission.campaignTitle}".take(140),
                                "amountKes" to -submission.rewardKes,
                                "status" to "completed",
                                "referenceId" to submission.id,
                                "createdAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                    if (earnerSnap != null && earnerSnap.exists()) {
                        val curBal = earnerSnap.getLong("pointsBalance") ?: 0L
                        val curTotal = earnerSnap.getLong("totalEarnedPoints") ?: 0L
                        val curToday = if (earnerSnap.getString("dailyEarnedDate") == today) {
                            earnerSnap.getLong("todayEarnedPoints") ?: 0L
                        } else 0L
                        tx.update(
                            earnerRef,
                            mapOf(
                                "pointsBalance" to (curBal + submission.rewardPoints),
                                "totalEarnedPoints" to (curTotal + submission.rewardPoints),
                                "todayEarnedPoints" to (curToday + submission.rewardPoints),
                                "dailyEarnedDate" to today,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                        tx.set(
                            earnerRef.collection("transactions").document(),
                            mapOf(
                                "userId" to submission.earnerUid,
                                "type" to "TASK_REWARD",
                                "title" to "Campaign: ${submission.campaignTitle}".take(140),
                                "pointsAmount" to submission.rewardPoints,
                                "status" to "completed",
                                "referenceId" to submission.id,
                                "createdAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }

                tx.update(
                    subRef,
                    mapOf(
                        "status" to if (approve) "approved" else "rejected",
                        "adminNote" to cleanNote,
                        "reviewedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    earnerRef.collection("notifications").document(),
                    mapOf(
                        "userId" to submission.earnerUid,
                        "title" to if (approve) "Campaign reward: +${submission.rewardPoints} pts" else "Campaign proof rejected",
                        "body" to if (approve) {
                            "\"${submission.campaignTitle}\" verified (${CashZoneFormatters.formatKesInt(submission.rewardKes)} equivalent credited)."
                        } else {
                            "\"${submission.campaignTitle}\" was not approved. ${cleanNote.ifBlank { "Ensure instructions are followed." }}"
                        },
                        "category" to "campaign",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    db.collection("audit_logs").document(),
                    auditLogMap(
                        adminUid, adminEmail,
                        if (approve) "APPROVE_CAMPAIGN_PROOF" else "REJECT_CAMPAIGN_PROOF",
                        "campaign_submission", submission.id,
                        "${if (approve) "Approved" else "Rejected"} ${submission.earnerDisplayName} on ${submission.campaignTitle}"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "campaign_submissions/${submission.id}")
            Result.failure(e)
        }
    }

    suspend fun reviewRoleChangeRequest(request: RoleChangeRequest, approve: Boolean, note: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val reqRef = db.collection("role_change_requests").document(request.id)
            val userRef = db.collection("users").document(request.userId)
            val walletRef = db.collection("advertising_wallets").document(request.userId)
            val profRef = db.collection("promoter_profiles").document(request.userId)
            val cleanNote = note.trim().take(400)

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                if (reqSnap.getString("status") != "pending") {
                    throw IllegalStateException("This role request has already been processed.")
                }
                val walletSnap = if (approve && request.requestedRole == "promoter") tx.get(walletRef) else null
                val profSnap = if (approve && request.requestedRole == "promoter") tx.get(profRef) else null

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to if (approve) "approved" else "rejected",
                        "adminNote" to cleanNote,
                        "reviewedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                if (approve) {
                    tx.update(
                        userRef,
                        mapOf(
                            "accountRole" to request.requestedRole,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    if (request.requestedRole == "promoter") {
                        if (walletSnap != null && !walletSnap.exists()) {
                            tx.set(
                                walletRef,
                                mapOf(
                                    "userId" to request.userId,
                                    "availableBalanceKes" to 0L,
                                    "reservedBalanceKes" to 0L,
                                    "totalDepositedKes" to 0L,
                                    "totalSpentKes" to 0L,
                                    "totalRefundedKes" to 0L,
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                        }
                        if (profSnap != null && !profSnap.exists()) {
                            tx.set(
                                profRef,
                                mapOf(
                                    "userId" to request.userId,
                                    "businessName" to request.userDisplayName.ifBlank { "My Business" }.take(100),
                                    "businessCategory" to "Other",
                                    "websiteUrl" to "",
                                    "contactPhone" to "",
                                    "bio" to "",
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                        }
                    }
                }
                tx.set(
                    userRef.collection("notifications").document(),
                    mapOf(
                        "userId" to request.userId,
                        "title" to if (approve) "Role switched to ${request.requestedRole.replaceFirstChar { it.uppercase() }}" else "Role change declined",
                        "body" to if (approve) {
                            "Your account is now configured as ${request.requestedRole}. All previous records and balances remain intact."
                        } else {
                            "Your request to switch roles was not approved. $cleanNote".trim()
                        },
                        "category" to "role",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    db.collection("audit_logs").document(),
                    auditLogMap(
                        adminUid, adminEmail,
                        if (approve) "APPROVE_ROLE_CHANGE" else "REJECT_ROLE_CHANGE",
                        "role_change_request", request.id,
                        "${if (approve) "Approved" else "Rejected"} ${request.userDisplayName}: ${request.currentRole} -> ${request.requestedRole}"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "role_change_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun reviewCampaignReport(report: CampaignReport, status: String, note: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            require(status in listOf("resolved", "dismissed"))
            val batch = db.batch()
            batch.update(
                db.collection("campaign_reports").document(report.id),
                mapOf(
                    "status" to status,
                    "adminNote" to note.trim().take(400),
                    "reviewedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                auditLogMap(
                    adminUid, adminEmail, "REPORT_${status.uppercase()}",
                    "campaign_report", report.id,
                    "Marked report on '${report.campaignTitle}' as $status"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "campaign_reports/${report.id}")
            Result.failure(e)
        }
    }
}
