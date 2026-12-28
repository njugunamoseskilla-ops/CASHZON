package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

const val BOOTSTRAPPED_ADMIN_EMAIL = "njugunamoseskilla@gmail.com"

object CampaignConstants {
    val PLATFORMS = listOf("TikTok", "Instagram", "YouTube", "Facebook", "Website", "Other")
    val LEGITIMATE_CAMPAIGN_TYPES = listOf(
        "Watch Sponsored Content",
        "Visit Business Website",
        "Share Approved Content",
        "Create Sponsored Content",
        "Creator Promotion",
        "Product Feedback",
    )
    val BUSINESS_CATEGORIES = listOf(
        "E-commerce", "Food & Hospitality", "Fashion & Beauty",
        "Tech & Apps", "Education", "Media & Creators", "Services", "Other"
    )
}

@Keep
@IgnoreExtraProperties
data class AppSettings(
    val pointsPerKes: Long = 10L,
    val dailyCheckInPoints: Long = 50L,
    val streakBonusPoints: Long = 10L,
    val adRewardPoints: Long = 20L,
    val dailyAdLimit: Long = 5L,
    val adsEnabled: Boolean = false,
    val referralBonusPoints: Long = 150L,
    val minWithdrawalKes: Long = 100L,
    val dailyEarningLimitPoints: Long = 2000L,
    val appAnnouncement: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val accountRole: String = "", // "", "earner", or "promoter"
    val referralCode: String = "",
    val referredByCode: String = "",
    val referredByUid: String = "",
    val accountStatus: String = "active",
    val pointsBalance: Long = 0L,
    val pendingPoints: Long = 0L,
    val totalEarnedPoints: Long = 0L,
    val todayEarnedPoints: Long = 0L,
    val dailyEarnedDate: String = "",
    val lastCheckInDate: String = "",
    @ServerTimestamp val lastCheckInAt: Timestamp? = null,
    val checkInStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val activeAccount: Boolean get() = accountStatus == "active"
    val hasSelectedRole: Boolean get() = accountRole == "earner" || accountRole == "promoter"
    val promoterAccount: Boolean get() = accountRole == "promoter"
}

@Keep
@IgnoreExtraProperties
data class PromoterProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val businessName: String = "",
    val businessCategory: String = "Other",
    val websiteUrl: String = "",
    val contactPhone: String = "",
    val bio: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdvertisingWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val availableBalanceKes: Long = 0L,
    val reservedBalanceKes: Long = 0L,
    val totalDepositedKes: Long = 0L,
    val totalSpentKes: Long = 0L,
    val totalRefundedKes: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdWalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "DEPOSIT_PENDING",
    val title: String = "",
    val amountKes: Long = 0L,
    val status: String = "pending",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DepositRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val method: String = "mpesa",
    val phoneNumber: String = "",
    val mpesaReceiptCode: String = "",
    val amountKes: Long = 0L,
    val status: String = "pending_verification",
    val adminNote: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Campaign(
    @DocumentId val id: String = "",
    val promoterUid: String = "",
    val businessName: String = "",
    val title: String = "",
    val description: String = "",
    val platform: String = "TikTok",
    val campaignType: String = "Watch Sponsored Content",
    val targetUrl: String = "",
    val instructions: String = "",
    val imageUrl: String? = null,
    val rewardPerParticipantKes: Long = 0L,
    val requiredParticipants: Long = 0L,
    val totalBudgetKes: Long = 0L,
    val remainingBudgetKes: Long = 0L,
    val approvedParticipantsCount: Long = 0L,
    val pendingSubmissionsCount: Long = 0L,
    val durationDays: Long = 7L,
    val status: String = "draft",
    val sponsoredDisclosureConfirmed: Boolean = true,
    val rejectionReason: String = "",
    val adminNote: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val remainingSlots: Long get() = (requiredParticipants - approvedParticipantsCount).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class CampaignSubmission(
    @DocumentId val id: String = "",
    val campaignId: String = "",
    val campaignTitle: String = "",
    val businessName: String = "",
    val platform: String = "",
    val campaignType: String = "",
    val promoterUid: String = "",
    val earnerUid: String = "",
    val earnerDisplayName: String = "",
    val rewardKes: Long = 0L,
    val rewardPoints: Long = 0L,
    val proofText: String = "",
    val proofUrl: String? = null,
    val status: String = "pending",
    val adminNote: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CampaignReport(
    @DocumentId val id: String = "",
    val campaignId: String = "",
    val campaignTitle: String = "",
    val reporterUid: String = "",
    val reason: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoleChangeRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val currentRole: String = "earner",
    val requestedRole: String = "promoter",
    val reason: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReferralCodeDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerDisplayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CheckInRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val rewardPoints: Long = 0L,
    val streakDay: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "CHECK_IN",
    val title: String = "",
    val pointsAmount: Long = 0L,
    val status: String = "completed",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "announcement",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RewardTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Instagram",
    val rewardPoints: Long = 0L,
    val targetUrl: String = "",
    val maxCompletions: Long = 100L,
    val completionsCount: Long = 0L,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TaskSubmission(
    @DocumentId val id: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val taskCategory: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val rewardPoints: Long = 0L,
    val proofText: String = "",
    val proofUrl: String? = null,
    val status: String = "pending",
    val adminNote: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referrerCode: String = "",
    val referredUid: String = "",
    val referredName: String = "",
    val bonusPoints: Long = 0L,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val method: String = "mpesa",
    val paymentDetail: String = "",
    val amountPoints: Long = 0L,
    val amountKes: Long = 0L,
    val pointsPerKes: Long = 10L,
    val status: String = "pending",
    val adminNote: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val priority: String = "info",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

// Formatting & date utility helpers
object CashZoneFormatters {
    private val eastAfricaTz: TimeZone = TimeZone.getTimeZone("Africa/Nairobi")

    fun todayDateKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = eastAfricaTz
        return fmt.format(Date())
    }

    fun yesterdayDateKey(): String {
        val cal = Calendar.getInstance(eastAfricaTz)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = eastAfricaTz
        return fmt.format(cal.time)
    }

    fun millisUntilNextMidnightEat(): Long {
        val now = Calendar.getInstance(eastAfricaTz)
        val next = Calendar.getInstance(eastAfricaTz).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (next.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
    }

    fun formatCountdown(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatPoints(points: Long): String {
        return NumberFormat.getIntegerInstance(Locale.US).format(points)
    }

    fun pointsToKes(points: Long, pointsPerKes: Long): Double {
        val rate = pointsPerKes.coerceAtLeast(1L).toDouble()
        return points.toDouble() / rate
    }

    fun formatKes(kes: Double): String {
        return String.format(Locale.US, "KES %,.2f", kes)
    }

    fun formatKesInt(kes: Long): String {
        return "KES ${NumberFormat.getIntegerInstance(Locale.US).format(kes)}"
    }

    fun formatTimestamp(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "Just now"
        val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
        fmt.timeZone = eastAfricaTz
        return fmt.format(date)
    }

    fun formatDateOnly(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "Pending"
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
        fmt.timeZone = eastAfricaTz
        return fmt.format(date)
    }

    fun generateReferralCode(uid: String): String {
        val clean = uid.uppercase(Locale.US).filter { it in 'A'..'Z' || it in '0'..'9' }
        val base = if (clean.length >= 6) clean.take(6) else clean.padEnd(6, 'X')
        val suffix = ((uid.hashCode() and 0x7FFFFFFF) % 90 + 10).toString()
        return "CZ$base$suffix".take(10)
    }

    fun isSafeWebUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }

    fun isValidKenyanPhone(raw: String): Boolean {
        val digits = raw.filter { it.isDigit() }
        return digits.length in 9..13
    }

    fun formatCampaignStatus(status: String): String = when (status.lowercase(Locale.US)) {
        "pending_approval" -> "Pending Approval"
        "pending_verification" -> "Pending Verification"
        else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
}
