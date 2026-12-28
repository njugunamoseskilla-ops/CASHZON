package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import java.util.Locale

class CashZoneRepository(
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
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    suspend fun ensureUserOnboarded(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val rawName = user.displayName?.trim().orEmpty()
                val safeName = (if (rawName.isNotEmpty()) rawName else user.email?.substringBefore("@") ?: "Member")
                    .take(80)
                val email = (user.email ?: "").take(160)
                val photo = user.photoUrl?.toString()?.takeIf { CashZoneFormatters.isSafeWebUrl(it) }?.take(500)
                val refCode = CashZoneFormatters.generateReferralCode(uid)

                val profileMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("email", email)
                    put("displayName", safeName)
                    if (photo != null) put("photoUrl", photo)
                    put("referralCode", refCode)
                    put("accountRole", "")
                    put("referredByCode", "")
                    put("referredByUid", "")
                    put("accountStatus", "active")
                    put("pointsBalance", 0L)
                    put("pendingPoints", 0L)
                    put("totalEarnedPoints", 0L)
                    put("todayEarnedPoints", 0L)
                    put("dailyEarnedDate", "")
                    put("lastCheckInDate", "")
                    put("checkInStreak", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }

                val batch = db.batch()
                batch.set(userRef, profileMap)
                batch.set(
                    db.collection("referral_codes").document(refCode),
                    mapOf(
                        "ownerUid" to uid,
                        "ownerDisplayName" to safeName,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                val notifRef = userRef.collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Welcome to CASHZONE!",
                        "body" to "Claim your daily check-in reward and explore social tasks to start earning points.",
                        "category" to "welcome",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    fun observeSettings(userId: String): Flow<AppSettings> = flow {
        emitAll(
            db.collection("settings").document("app")
                .snapshots()
                .map { snap ->
                    snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettings()
                }
                .logAndRethrow(userId, OperationType.GET, "settings/app")
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.GET, "users/$userId")
        )
    }

    fun observeIsAdmin(userId: String, email: String?, emailVerified: Boolean): Flow<Boolean> = flow {
        if (emailVerified && email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
            emit(true)
            return@flow
        }
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { it.exists() }
                .catch { error ->
                    if (error is CancellationException) {
                        val fe = generateSequence<Throwable>(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fe == null) throw error
                    }
                    emit(false)
                }
        )
    }

    fun observeCheckIns(userId: String): Flow<List<CheckInRecord>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("check_ins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CheckInRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .logAndRethrow(userId, OperationType.LIST, "users/$userId/check_ins")
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "users/$userId/transactions")
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "users/$userId/notifications")
        )
    }

    fun observeActiveTasks(userId: String): Flow<List<RewardTask>> = flow {
        emitAll(
            db.collection("tasks")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RewardTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rewardPoints }
                }
                .logAndRethrow(userId, OperationType.LIST, "tasks")
        )
    }

    fun observeMySubmissions(userId: String): Flow<List<TaskSubmission>> = flow {
        emitAll(
            db.collection("task_submissions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "task_submissions")
        )
    }

    fun observeMyReferrals(userId: String): Flow<List<ReferralRecord>> = flow {
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "referrals")
        )
    }

    fun observeMyWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "withdrawals")
        )
    }

    fun observeActiveAnnouncements(userId: String): Flow<List<Announcement>> = flow {
        emitAll(
            db.collection("announcements")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "announcements")
        )
    }

    suspend fun claimDailyCheckIn(profile: UserProfile, settings: AppSettings): Result<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val today = CashZoneFormatters.todayDateKey()
        if (!profile.activeAccount) {
            return Result.failure(IllegalStateException("Your account is currently suspended."))
        }
        if (profile.lastCheckInDate == today) {
            return Result.failure(IllegalStateException("You have already claimed today's check-in reward."))
        }
        val yesterday = CashZoneFormatters.yesterdayDateKey()
        val nextStreak = if (profile.lastCheckInDate == yesterday) profile.checkInStreak + 1L else 1L
        val streakBonusSteps = (nextStreak - 1L).coerceIn(0L, 7L)
        val reward = (settings.dailyCheckInPoints + streakBonusSteps * settings.streakBonusPoints).coerceAtLeast(1L)
        val newTodayEarned = if (profile.dailyEarnedDate == today) {
            profile.todayEarnedPoints + reward
        } else {
            reward
        }

        val userRef = db.collection("users").document(uid)
        val checkInRef = userRef.collection("check_ins").document(today)
        val txRef = userRef.collection("transactions").document()
        val notifRef = userRef.collection("notifications").document()

        return try {
            val batch = db.batch()
            batch.set(
                checkInRef,
                mapOf(
                    "userId" to uid,
                    "dateKey" to today,
                    "rewardPoints" to reward,
                    "streakDay" to nextStreak,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "pointsBalance" to profile.pointsBalance + reward,
                    "totalEarnedPoints" to profile.totalEarnedPoints + reward,
                    "todayEarnedPoints" to newTodayEarned,
                    "dailyEarnedDate" to today,
                    "lastCheckInDate" to today,
                    "lastCheckInAt" to FieldValue.serverTimestamp(),
                    "checkInStreak" to nextStreak,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "CHECK_IN",
                    "title" to "Daily Check-In (Day $nextStreak)",
                    "pointsAmount" to reward,
                    "status" to "completed",
                    "referenceId" to today,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Check-in claimed: +$reward pts",
                    "body" to "Streak Day $nextStreak recorded. Come back after midnight EAT for your next reward.",
                    "category" to "checkin",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, checkInRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitTaskProof(
        task: RewardTask,
        profile: UserProfile,
        proofText: String,
        proofUrl: String,
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanProof = proofText.trim()
        val cleanUrl = proofUrl.trim()
        if (!profile.activeAccount) {
            return Result.failure(IllegalStateException("Your account is suspended and cannot submit tasks."))
        }
        if (cleanProof.length < 3 || cleanProof.length > 600) {
            return Result.failure(IllegalArgumentException("Proof details must be between 3 and 600 characters."))
        }
        if (cleanUrl.isNotEmpty() && !CashZoneFormatters.isSafeWebUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Optional proof link must start with https:// or http://."))
        }
        if (task.completionsCount >= task.maxCompletions) {
            return Result.failure(IllegalStateException("This task has reached its maximum completions."))
        }

        val subRef = db.collection("task_submissions").document()
        val notifRef = db.collection("users").document(uid).collection("notifications").document()
        val payload = buildMap<String, Any> {
            put("taskId", task.id)
            put("taskTitle", task.title.take(120))
            put("taskCategory", task.category.take(40))
            put("userId", uid)
            put("userDisplayName", profile.displayName.ifBlank { "Member" }.take(80))
            put("rewardPoints", task.rewardPoints)
            put("proofText", cleanProof)
            if (cleanUrl.isNotEmpty()) put("proofUrl", cleanUrl.take(500))
            put("status", "pending")
            put("adminNote", "")
            put("reviewedBy", "")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        return try {
            val batch = db.batch()
            batch.set(subRef, payload)
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Task proof submitted",
                    "body" to "Your proof for \"${task.title}\" is pending manual review by an administrator.",
                    "category" to "task",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, subRef.path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(
        profile: UserProfile,
        rawCode: String,
        settings: AppSettings,
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = rawCode.trim().uppercase(Locale.US)
        if (!profile.activeAccount) {
            return Result.failure(IllegalStateException("Suspended accounts cannot apply referral codes."))
        }
        if (profile.referredByUid.isNotBlank()) {
            return Result.failure(IllegalStateException("You have already linked a referral code."))
        }
        if (!code.matches(Regex("^[A-Z0-9]{4,16}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid referral code (4–16 letters or numbers)."))
        }
        if (code == profile.referralCode) {
            return Result.failure(IllegalArgumentException("Self-referrals are not allowed."))
        }

        return try {
            val codeSnap = db.collection("referral_codes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Referral code not found."))
            }
            val ownerUid = codeSnap.getString("ownerUid") ?: ""
            val ownerName = codeSnap.getString("ownerDisplayName") ?: "Member"
            if (ownerUid.isBlank() || ownerUid == uid) {
                return Result.failure(IllegalArgumentException("Self-referrals are not allowed."))
            }
            val existingReferral = db.collection("referrals").document(uid).get().await()
            if (existingReferral.exists()) {
                return Result.failure(IllegalStateException("A referral has already been recorded for this account."))
            }

            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "referredByCode" to code,
                    "referredByUid" to ownerUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("referrals").document(uid),
                mapOf(
                    "referrerUid" to ownerUid,
                    "referrerCode" to code,
                    "referredUid" to uid,
                    "referredName" to profile.displayName.ifBlank { "Member" }.take(80),
                    "bonusPoints" to settings.referralBonusPoints.coerceAtLeast(0L),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("users").document(uid).collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "Referral code applied",
                    "body" to "Linked to $ownerName ($code). Referral bonus will be reviewed by an administrator.",
                    "category" to "referral",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(ownerName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referrals/$uid")
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        profile: UserProfile,
        settings: AppSettings,
        method: String,
        paymentDetail: String,
        amountKes: Long,
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanMethod = method.lowercase(Locale.US)
        val cleanDetail = paymentDetail.trim()
        if (!profile.activeAccount) {
            return Result.failure(IllegalStateException("Your account is suspended and cannot withdraw."))
        }
        if (cleanMethod !in listOf("mpesa", "paypal")) {
            return Result.failure(IllegalArgumentException("Select M-Pesa or PayPal."))
        }
        if (cleanDetail.length < 5 || cleanDetail.length > 160) {
            return Result.failure(IllegalArgumentException("Enter valid payout details (5–160 characters)."))
        }
        if (cleanMethod == "paypal" && !cleanDetail.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid PayPal email address."))
        }
        if (cleanMethod == "mpesa" && cleanDetail.filter { it.isDigit() }.length < 9) {
            return Result.failure(IllegalArgumentException("Enter a valid M-Pesa phone number."))
        }
        val minKes = settings.minWithdrawalKes.coerceAtLeast(10L)
        if (amountKes < minKes) {
            return Result.failure(IllegalArgumentException("Minimum withdrawal is ${CashZoneFormatters.formatKesInt(minKes)}."))
        }
        val rate = settings.pointsPerKes.coerceAtLeast(1L)
        val pointsRequired = amountKes * rate
        if (pointsRequired > profile.pointsBalance) {
            return Result.failure(IllegalArgumentException("Insufficient available points balance."))
        }

        val withdrawalRef = db.collection("withdrawals").document()
        val userRef = db.collection("users").document(uid)
        val txRef = userRef.collection("transactions").document()
        val notifRef = userRef.collection("notifications").document()

        return try {
            val batch = db.batch()
            batch.set(
                withdrawalRef,
                mapOf(
                    "userId" to uid,
                    "userDisplayName" to profile.displayName.ifBlank { "Member" }.take(80),
                    "method" to cleanMethod,
                    "paymentDetail" to cleanDetail,
                    "amountPoints" to pointsRequired,
                    "amountKes" to amountKes,
                    "pointsPerKes" to rate,
                    "status" to "pending",
                    "adminNote" to "",
                    "reviewedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "pointsBalance" to profile.pointsBalance - pointsRequired,
                    "pendingPoints" to profile.pendingPoints + pointsRequired,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val methodLabel = if (cleanMethod == "mpesa") "M-Pesa" else "PayPal"
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "WITHDRAWAL_HOLD",
                    "title" to "Withdrawal Request ($methodLabel)",
                    "pointsAmount" to -pointsRequired,
                    "status" to "pending",
                    "referenceId" to withdrawalRef.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Withdrawal request received",
                    "body" to "${CashZoneFormatters.formatKesInt(amountKes)} via $methodLabel is pending administrator verification and manual payout.",
                    "category" to "withdrawal",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, withdrawalRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val clean = newName.trim()
        if (clean.isEmpty() || clean.length > 80) {
            return Result.failure(IllegalArgumentException("Display name must be between 1 and 80 characters."))
        }
        val ref = db.collection("users").document(uid)
        return try {
            ref.update(
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("users").document(uid).collection("notifications").document(notifId)
        return try {
            ref.update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val unread = notifications.filter { !it.read }
        if (unread.isEmpty()) return Result.success(Unit)
        return try {
            val batch = db.batch()
            unread.take(400).forEach { item ->
                batch.update(
                    db.collection("users").document(uid).collection("notifications").document(item.id),
                    "read",
                    true
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications")
            Result.failure(e)
        }
    }

    suspend fun selectAccountRole(profile: UserProfile, role: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (role !in listOf("earner", "promoter")) {
            return Result.failure(IllegalArgumentException("Select either Earner or Promoter."))
        }
        if (profile.hasSelectedRole) {
            return Result.failure(IllegalStateException("Account role is already set. Request a role change from your profile."))
        }
        val userRef = db.collection("users").document(uid)
        return try {
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "accountRole" to role,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (role == "promoter") {
                val promoterRef = db.collection("promoter_profiles").document(uid)
                val walletRef = db.collection("advertising_wallets").document(uid)
                batch.set(
                    promoterRef,
                    mapOf(
                        "userId" to uid,
                        "businessName" to profile.displayName.ifBlank { "My Business" }.take(100),
                        "businessCategory" to "Other",
                        "websiteUrl" to "",
                        "contactPhone" to "",
                        "bio" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    walletRef,
                    mapOf(
                        "userId" to uid,
                        "availableBalanceKes" to 0L,
                        "reservedBalanceKes" to 0L,
                        "totalDepositedKes" to 0L,
                        "totalSpentKes" to 0L,
                        "totalRefundedKes" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.set(
                userRef.collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to if (role == "promoter") "Promoter account activated" else "Earner account activated",
                    "body" to if (role == "promoter") {
                        "Set up your business profile, fund your advertising wallet, and launch verified campaigns."
                    } else {
                        "Explore daily check-ins, social tasks, and approved promotional campaigns to earn points."
                    },
                    "category" to "role",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    fun observeActiveCampaigns(userId: String): Flow<List<Campaign>> = flow {
        emitAll(
            db.collection("campaigns")
                .whereEqualTo("status", "active")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Campaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rewardPerParticipantKes }
                }
                .logAndRethrow(userId, OperationType.LIST, "campaigns")
        )
    }

    fun observeMyCampaignSubmissions(userId: String): Flow<List<CampaignSubmission>> = flow {
        emitAll(
            db.collection("campaign_submissions")
                .whereEqualTo("earnerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CampaignSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "campaign_submissions")
        )
    }

    fun observeMyRoleChangeRequests(userId: String): Flow<List<RoleChangeRequest>> = flow {
        emitAll(
            db.collection("role_change_requests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoleChangeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, "role_change_requests")
        )
    }

    suspend fun submitCampaignProof(
        campaign: Campaign,
        profile: UserProfile,
        settings: AppSettings,
        proofText: String,
        proofUrl: String,
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanProof = proofText.trim()
        val cleanUrl = proofUrl.trim()
        if (!profile.activeAccount) {
            return Result.failure(IllegalStateException("Your account is suspended and cannot participate."))
        }
        if (campaign.promoterUid == uid) {
            return Result.failure(IllegalArgumentException("You cannot participate in your own campaign."))
        }
        if (campaign.status != "active") {
            return Result.failure(IllegalStateException("This campaign is not currently active."))
        }
        if (campaign.approvedParticipantsCount >= campaign.requiredParticipants) {
            return Result.failure(IllegalStateException("All campaign slots are filled."))
        }
        if (cleanProof.length < 3 || cleanProof.length > 600) {
            return Result.failure(IllegalArgumentException("Completion proof must be 3–600 characters."))
        }
        if (cleanUrl.isNotEmpty() && !CashZoneFormatters.isSafeWebUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Optional proof link must start with https:// or http://."))
        }

        val deterministicId = "${campaign.id}_$uid"
        val subRef = db.collection("campaign_submissions").document(deterministicId)
        val notifRef = db.collection("users").document(uid).collection("notifications").document()
        val rate = settings.pointsPerKes.coerceAtLeast(1L)
        val rewardPoints = campaign.rewardPerParticipantKes * rate

        return try {
            val existing = subRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("You have already submitted proof for this campaign."))
            }
            val payload = buildMap<String, Any> {
                put("campaignId", campaign.id)
                put("campaignTitle", campaign.title.take(120))
                put("businessName", campaign.businessName.take(100))
                put("platform", campaign.platform.take(40))
                put("campaignType", campaign.campaignType.take(60))
                put("promoterUid", campaign.promoterUid)
                put("earnerUid", uid)
                put("earnerDisplayName", profile.displayName.ifBlank { "Member" }.take(80))
                put("rewardKes", campaign.rewardPerParticipantKes)
                put("rewardPoints", rewardPoints)
                put("proofText", cleanProof)
                if (cleanUrl.isNotEmpty()) put("proofUrl", cleanUrl.take(500))
                put("status", "pending")
                put("adminNote", "")
                put("reviewedBy", "")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            batch.set(subRef, payload)
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Campaign proof submitted",
                    "body" to "Your proof for \"${campaign.title}\" (+$rewardPoints pts / ${CashZoneFormatters.formatKesInt(campaign.rewardPerParticipantKes)}) is awaiting verification.",
                    "category" to "campaign",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, subRef.path)
            Result.failure(e)
        }
    }

    suspend fun reportCampaign(campaign: Campaign, reason: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanReason = reason.trim()
        if (cleanReason.length < 5 || cleanReason.length > 600) {
            return Result.failure(IllegalArgumentException("Please provide at least 5 characters explaining the issue."))
        }
        val ref = db.collection("campaign_reports").document()
        return try {
            ref.set(
                mapOf(
                    "campaignId" to campaign.id,
                    "campaignTitle" to campaign.title.take(120),
                    "reporterUid" to uid,
                    "reason" to cleanReason,
                    "status" to "pending",
                    "adminNote" to "",
                    "reviewedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun requestRoleChange(profile: UserProfile, requestedRole: String, reason: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val currentRole = profile.accountRole
        if (currentRole !in listOf("earner", "promoter") || requestedRole !in listOf("earner", "promoter")) {
            return Result.failure(IllegalArgumentException("Invalid role selection."))
        }
        if (currentRole == requestedRole) {
            return Result.failure(IllegalArgumentException("You already have the $requestedRole role."))
        }
        val cleanReason = reason.trim()
        if (cleanReason.length < 5 || cleanReason.length > 400) {
            return Result.failure(IllegalArgumentException("Please explain why you want to switch roles (5–400 characters)."))
        }
        val reqRef = db.collection("role_change_requests").document()
        val notifRef = db.collection("users").document(uid).collection("notifications").document()
        return try {
            val batch = db.batch()
            batch.set(
                reqRef,
                mapOf(
                    "userId" to uid,
                    "userDisplayName" to profile.displayName.ifBlank { "Member" }.take(80),
                    "currentRole" to currentRole,
                    "requestedRole" to requestedRole,
                    "reason" to cleanReason,
                    "status" to "pending",
                    "adminNote" to "",
                    "reviewedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Role change requested",
                    "body" to "Your request to switch from $currentRole to $requestedRole is pending admin review. Your history and balances stay safe.",
                    "category" to "role",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, reqRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notifId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("users").document(uid).collection("notifications").document(notifId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }
}
