package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Policy-compliant AD CREDITS configuration.
 *
 * AD CREDITS are strictly separate from withdrawable earner points/KES balances and promoter
 * advertising wallets. They are non-transferable, non-withdrawable, and cannot be converted
 * to cash or M-Pesa/PayPal payouts.
 *
 * IMPORTANT: Google Play Creator Program rules prohibit bundling third-party ad monetization
 * SDKs (such as Google AdMob / play-services-ads). Therefore [adProviderConfigured] remains
 * false until an approved provider & server-side verification (SSV) webhook are deployed.
 */
object AdCreditsConfig {
    const val CREDITS_PER_AD: Long = 10L
    const val MAX_ADS_PER_DAY: Long = 5L
    const val MAX_CREDITS_PER_DAY: Long = 50L
    const val AD_PROVIDER_CONFIGURED: Boolean = false
    const val CONSENT_VERSION: String = "v3.0-ke-dpa"
    const val POLICY_STATUS_TITLE: String = "Ad Provider Not Active in This Build"
    const val POLICY_STATUS_BODY: String =
        "Ad monetization SDKs (e.g., Google AdMob) are intentionally excluded to comply with Google Play Creator Program rules. No simulated ad views or fake credits are generated. Credits are only issued by a verified server-side reward callback once an approved provider is configured."
}

@Keep
@IgnoreExtraProperties
data class AdCreditWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creditsBalance: Long = 0L,
    val todayCreditsEarned: Long = 0L,
    val todayAdsWatched: Long = 0L,
    val todayDateKey: String = "",
    val totalCreditsEarned: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun effectiveTodayAds(todayKey: String): Long =
        if (todayDateKey == todayKey) todayAdsWatched.coerceIn(0L, AdCreditsConfig.MAX_ADS_PER_DAY) else 0L

    fun effectiveTodayCredits(todayKey: String): Long =
        if (todayDateKey == todayKey) todayCreditsEarned.coerceIn(0L, AdCreditsConfig.MAX_CREDITS_PER_DAY) else 0L

    fun canEarnMoreToday(todayKey: String): Boolean =
        effectiveTodayAds(todayKey) < AdCreditsConfig.MAX_ADS_PER_DAY &&
            effectiveTodayCredits(todayKey) + AdCreditsConfig.CREDITS_PER_AD <= AdCreditsConfig.MAX_CREDITS_PER_DAY
}

@Keep
@IgnoreExtraProperties
data class AdCreditTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "AD_REWARD_VERIFIED",
    val title: String = "",
    val creditsAmount: Long = 0L,
    val nonWithdrawable: Boolean = true,
    val providerRef: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlatformRevenueEntry(
    @DocumentId val id: String = "",
    val sourceType: String = "campaign_fee",
    val amountKes: Long = 0L,
    val referenceId: String = "",
    val description: String = "",
    val recordedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

object PlatformRevenueConstants {
    val SOURCE_TYPES = listOf(
        "campaign_fee" to "Campaign Platform Fee",
        "featured_listing" to "Featured Listing Fee",
        "partner_settlement" to "Partner Settlement",
        "adjustment" to "Verified Adjustment",
    )

    fun labelFor(sourceType: String): String =
        SOURCE_TYPES.firstOrNull { it.first == sourceType }?.second ?: sourceType
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val userEmail: String = "",
    val userRole: String = "earner",
    val category: String = "general",
    val subject: String = "",
    val message: String = "",
    val referenceId: String = "",
    val status: String = "open",
    val adminResponse: String = "",
    val handledBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object SupportConstants {
    val CATEGORIES = listOf(
        "general" to "General Help",
        "issue" to "Report an Issue",
        "payment_complaint" to "Payment Complaint",
        "withdrawal_complaint" to "Withdrawal Complaint",
        "campaign_dispute" to "Campaign Dispute",
        "account_security" to "Account Security",
    )

    fun labelForCategory(key: String): String =
        CATEGORIES.firstOrNull { it.first == key }?.second ?: key

    val FAQS = listOf(
        "Are AD CREDITS withdrawable as cash?" to
            "No. AD CREDITS are strictly non-transferable, non-withdrawable, and cannot be converted into cash, M-Pesa, or PayPal payouts. Your withdrawable Earner balance is tracked separately.",
        "How are M-Pesa deposits and withdrawals handled?" to
            "Automated Safaricom Daraja STK Push / B2C webhooks are not yet live on a production server. Deposits stay Pending Verification and withdrawals are manually reviewed and paid by an administrator.",
        "Is PayPal withdrawal automatic?" to
            "No. PayPal withdrawals are currently a manual administrator payout process — CASHZONE does not connect directly to the automated PayPal Payouts API.",
        "How do I report a misleading or unpaid campaign?" to
            "Use the Flag icon on any campaign card in the Marketplace, or open a 'Campaign Dispute' ticket right here in the Support Centre with the campaign title or ID.",
        "What happens if I request account deletion?" to
            "You can submit an Account Deletion Request from Privacy & Data Rights. Profile personal details are reviewed for removal, while immutable financial transaction & audit records are retained where required for accounting and fraud prevention.",
        "Can I switch between Earner and Promoter?" to
            "Yes. From Profile, submit a Role Change Request. An administrator reviews it without creating a duplicate account or losing your financial history.",
    )
}

@Keep
@IgnoreExtraProperties
data class UserConsent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val sponsoredDisclosureAccepted: Boolean = false,
    val marketingOptIn: Boolean = false,
    val consentVersion: String = AdCreditsConfig.CONSENT_VERSION,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DataRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val requestType: String = "data_access",
    val details: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    val handledBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object DataRequestConstants {
    val TYPES = listOf(
        "data_access" to "Data Access / Copy",
        "data_correction" to "Data Correction",
        "account_deletion" to "Account Deletion Request",
    )

    fun labelFor(type: String): String =
        TYPES.firstOrNull { it.first == type }?.second ?: type
}

data class FraudSignal(
    val id: String,
    val severity: String, // "high", "medium", "low"
    val category: String,
    val summary: String,
    val involvedUids: List<String>,
)

/**
 * Pure read-only heuristic detector for Administrator review.
 * Never auto-bans users or mutates financial records.
 */
object FraudSignalDetector {
    fun analyze(
        users: List<UserProfile>,
        withdrawals: List<WithdrawalRequest>,
        deposits: List<DepositRequest>,
        referrals: List<ReferralRecord>,
        reports: List<CampaignReport>,
        submissions: List<TaskSubmission>,
        campaignSubmissions: List<CampaignSubmission>,
    ): List<FraudSignal> {
        val signals = mutableListOf<FraudSignal>()

        // 1. Same payout destination across multiple distinct accounts
        withdrawals
            .filter { it.paymentDetail.isNotBlank() }
            .groupBy { it.paymentDetail.trim().lowercase() }
            .forEach { (detail, list) ->
                val uids = list.map { it.userId }.distinct()
                if (uids.size >= 2) {
                    signals.add(
                        FraudSignal(
                            id = "shared_wd_$detail",
                            severity = "high",
                            category = "Shared Payout Detail",
                            summary = "Payment detail \"$detail\" used across ${uids.size} accounts (${list.size} withdrawals).",
                            involvedUids = uids,
                        )
                    )
                }
            }

        // 2. Same M-Pesa deposit phone across multiple distinct accounts
        deposits
            .filter { it.phoneNumber.isNotBlank() }
            .groupBy { it.phoneNumber.filter { ch -> ch.isDigit() }.takeLast(9) }
            .forEach { (phoneTail, list) ->
                val uids = list.map { it.userId }.distinct()
                if (phoneTail.length >= 9 && uids.size >= 2) {
                    signals.add(
                        FraudSignal(
                            id = "shared_dep_$phoneTail",
                            severity = "high",
                            category = "Shared Deposit Phone",
                            summary = "M-Pesa number ending in $phoneTail submitted by ${uids.size} distinct accounts.",
                            involvedUids = uids,
                        )
                    )
                }
            }

        // 3. Duplicate M-Pesa receipt code submissions
        deposits
            .filter { it.mpesaReceiptCode.isNotBlank() }
            .groupBy { it.mpesaReceiptCode.trim().uppercase() }
            .forEach { (code, list) ->
                if (list.size >= 2) {
                    val uids = list.map { it.userId }.distinct()
                    signals.add(
                        FraudSignal(
                            id = "dup_receipt_$code",
                            severity = "high",
                            category = "Duplicate Receipt Code",
                            summary = "M-Pesa receipt \"$code\" appears ${list.size} times across deposit requests.",
                            involvedUids = uids,
                        )
                    )
                }
            }

        // 4. High referral volume pending review for one referrer
        referrals
            .filter { it.status == "pending" }
            .groupBy { it.referrerUid }
            .forEach { (uid, list) ->
                if (list.size >= 5) {
                    signals.add(
                        FraudSignal(
                            id = "ref_spike_$uid",
                            severity = "medium",
                            category = "Referral Spike",
                            summary = "${list.size} pending referrals awaiting review for account ${uid.take(8)}.",
                            involvedUids = listOf(uid),
                        )
                    )
                }
            }

        // 5. Repeated rejected proof submissions (>= 3)
        val rejectionsByUser = mutableMapOf<String, Int>()
        submissions.filter { it.status == "rejected" }.forEach {
            rejectionsByUser[it.userId] = (rejectionsByUser[it.userId] ?: 0) + 1
        }
        campaignSubmissions.filter { it.status == "rejected" }.forEach {
            rejectionsByUser[it.earnerUid] = (rejectionsByUser[it.earnerUid] ?: 0) + 1
        }
        rejectionsByUser.filter { it.value >= 3 }.forEach { (uid, count) ->
            signals.add(
                FraudSignal(
                    id = "rej_count_$uid",
                    severity = "medium",
                    category = "Repeated Proof Rejections",
                    summary = "Account ${uid.take(8)} has $count rejected task/campaign proof submissions.",
                    involvedUids = listOf(uid),
                )
            )
        }

        // 6. Pending campaign reports
        val pendingReports = reports.filter { it.status == "pending" }
        if (pendingReports.isNotEmpty()) {
            signals.add(
                FraudSignal(
                    id = "open_reports",
                    severity = "low",
                    category = "Open Campaign Reports",
                    summary = "${pendingReports.size} user campaign report(s) require moderation review.",
                    involvedUids = pendingReports.map { it.reporterUid }.distinct(),
                )
            )
        }

        // 7. Duplicate emails (sanity check)
        users.groupBy { it.email.trim().lowercase() }
            .filter { it.key.isNotBlank() && it.value.size >= 2 }
            .forEach { (email, list) ->
                signals.add(
                    FraudSignal(
                        id = "dup_email_$email",
                        severity = "high",
                        category = "Duplicate Email Records",
                        summary = "Email \"$email\" appears on ${list.size} user profiles.",
                        involvedUids = list.map { it.userId },
                    )
                )
            }

        return signals.sortedBy {
            when (it.severity) {
                "high" -> 0
                "medium" -> 1
                else -> 2
            }
        }
    }
}
