package com.example

import com.example.data.AdCreditWallet
import com.example.data.AdCreditsConfig
import com.example.data.CampaignReport
import com.example.data.DepositRequest
import com.example.data.FraudSignalDetector
import com.example.data.ReferralRecord
import com.example.data.TaskSubmission
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V3LogicUnitTest {
    @Test
    fun adCreditWallet_enforcesDailyCapsAndDateRollover() {
        val w = AdCreditWallet(
            userId = "u1",
            creditsBalance = 50L,
            todayCreditsEarned = 50L,
            todayAdsWatched = 5L,
            todayDateKey = "2026-12-26",
            totalCreditsEarned = 50L,
        )
        assertEquals(5L, w.effectiveTodayAds("2026-12-26"))
        assertEquals(50L, w.effectiveTodayCredits("2026-12-26"))
        assertFalse(w.canEarnMoreToday("2026-12-26"))

        // Next calendar day resets daily counters while keeping balance separate
        assertEquals(0L, w.effectiveTodayAds("2026-12-27"))
        assertEquals(0L, w.effectiveTodayCredits("2026-12-27"))
        assertTrue(w.canEarnMoreToday("2026-12-27"))
        assertFalse(AdCreditsConfig.AD_PROVIDER_CONFIGURED)
        assertEquals(10L, AdCreditsConfig.CREDITS_PER_AD)
        assertEquals(5L, AdCreditsConfig.MAX_ADS_PER_DAY)
        assertEquals(50L, AdCreditsConfig.MAX_CREDITS_PER_DAY)
    }

    @Test
    fun fraudSignalDetector_flagsSharedPayoutsAndDuplicateReceipts() {
        val users = listOf(
            UserProfile(userId = "u1", email = "a@example.com"),
            UserProfile(userId = "u2", email = "b@example.com"),
        )
        val withdrawals = listOf(
            WithdrawalRequest(id = "w1", userId = "u1", paymentDetail = "0712345678"),
            WithdrawalRequest(id = "w2", userId = "u2", paymentDetail = "0712345678"),
        )
        val deposits = listOf(
            DepositRequest(id = "d1", userId = "u1", phoneNumber = "0711000222", mpesaReceiptCode = "QH123456"),
            DepositRequest(id = "d2", userId = "u2", phoneNumber = "0711000222", mpesaReceiptCode = "QH123456"),
        )
        val referrals = (1..5).map {
            ReferralRecord(id = "r$it", referrerUid = "u1", referredUid = "f$it", status = "pending")
        }
        val reports = listOf(CampaignReport(id = "rep1", reporterUid = "u2", status = "pending"))
        val submissions = (1..3).map { TaskSubmission(id = "s$it", userId = "u1", status = "rejected") }

        val signals = FraudSignalDetector.analyze(
            users = users,
            withdrawals = withdrawals,
            deposits = deposits,
            referrals = referrals,
            reports = reports,
            submissions = submissions,
            campaignSubmissions = emptyList(),
        )
        val categories = signals.map { it.category }.toSet()
        assertTrue("Shared Payout Detail" in categories)
        assertTrue("Shared Deposit Phone" in categories)
        assertTrue("Duplicate Receipt Code" in categories)
        assertTrue("Referral Spike" in categories)
        assertTrue("Repeated Proof Rejections" in categories)
        assertTrue("Open Campaign Reports" in categories)
    }
}
