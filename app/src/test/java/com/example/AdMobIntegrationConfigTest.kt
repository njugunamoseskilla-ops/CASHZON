package com.example

import com.example.data.AdMobIntegrationConfig
import com.example.data.InterstitialAdState
import com.example.data.NoOpInterstitialAdController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdMobIntegrationConfigTest {

    @Test
    fun config_keepsProductionAdsDisabledAndBlocksCashRewards() {
        assertFalse(AdMobIntegrationConfig.ADS_ENABLED)
        assertTrue(AdMobIntegrationConfig.USE_TEST_ADS)
        assertFalse(AdMobIntegrationConfig.REWARD_CASH_EQUIVALENT_POINTS)
        assertFalse(AdMobIntegrationConfig.canLoadAds(sdkBundled = false))
        assertFalse(AdMobIntegrationConfig.canLoadAds(sdkBundled = true))
    }

    @Test
    fun config_alwaysResolvesOfficialGoogleTestIdsWhileDisabledOrInTestMode() {
        assertEquals(
            AdMobIntegrationConfig.TEST_APP_ID,
            AdMobIntegrationConfig.activeAppId(isDebug = true),
        )
        assertEquals(
            AdMobIntegrationConfig.TEST_APP_ID,
            AdMobIntegrationConfig.activeAppId(isDebug = false),
        )
        assertEquals(
            AdMobIntegrationConfig.TEST_INTERSTITIAL_UNIT_ID,
            AdMobIntegrationConfig.activeInterstitialUnitId(isDebug = true),
        )
        assertEquals(
            AdMobIntegrationConfig.TEST_INTERSTITIAL_UNIT_ID,
            AdMobIntegrationConfig.activeInterstitialUnitId(isDebug = false),
        )
        assertEquals("ca-app-pub-5520978214178545~8804119795", AdMobIntegrationConfig.ADMOB_APP_ID)
        assertEquals(
            "ca-app-pub-5520978214178545/9836953689",
            AdMobIntegrationConfig.PRODUCTION_INTERSTITIAL_UNIT_ID,
        )
        assertEquals(
            "ca-app-pub-3940256099942544/1033173712",
            AdMobIntegrationConfig.TEST_INTERSTITIAL_UNIT_ID,
        )
    }

    @Test
    fun noOpController_staysDisabledAndAlwaysCompletesNavigation() {
        val controller = NoOpInterstitialAdController()
        controller.initialize()
        assertTrue(controller.state.value is InterstitialAdState.Disabled)

        controller.loadInterstitial(isDebug = true)
        assertTrue(controller.state.value is InterstitialAdState.Disabled)

        var shownCalled = false
        var errorMessage: String? = null
        var completedCalled = false

        controller.showInterstitialIfReady(
            onShown = { shownCalled = true },
            onError = { errorMessage = it },
            onCompleted = { completedCalled = true },
        )

        assertFalse(shownCalled)
        assertTrue(!errorMessage.isNullOrBlank())
        assertTrue(completedCalled)

        controller.dispose()
        assertTrue(controller.state.value is InterstitialAdState.Disabled)
    }

    @Test
    fun config_resolvesBannerAndRewardedTestIdsAndGatesRuntimeAdsCorrectly() {
        assertTrue(AdMobIntegrationConfig.SDK_BUNDLED)
        assertEquals("", AdMobIntegrationConfig.PRODUCTION_BANNER_UNIT_ID)
        assertEquals("", AdMobIntegrationConfig.PRODUCTION_REWARDED_UNIT_ID)

        // Debug & disabled production modes must always resolve official Google test unit IDs
        assertEquals(
            AdMobIntegrationConfig.TEST_BANNER_UNIT_ID,
            AdMobIntegrationConfig.activeBannerUnitId(isDebug = true),
        )
        assertEquals(
            AdMobIntegrationConfig.TEST_BANNER_UNIT_ID,
            AdMobIntegrationConfig.activeBannerUnitId(isDebug = false),
        )
        assertEquals(
            AdMobIntegrationConfig.TEST_REWARDED_UNIT_ID,
            AdMobIntegrationConfig.activeRewardedUnitId(isDebug = true),
        )
        assertEquals(
            AdMobIntegrationConfig.TEST_REWARDED_UNIT_ID,
            AdMobIntegrationConfig.activeRewardedUnitId(isDebug = false),
        )

        // Debug allows Google's official test ads immediately even before remote toggle is flipped
        assertTrue(AdMobIntegrationConfig.isRuntimeAdsAllowed(isDebug = true, remoteAdsEnabled = false))
        assertTrue(AdMobIntegrationConfig.isRuntimeAdsAllowed(isDebug = true, remoteAdsEnabled = true))

        // Production/release stays strictly blocked until ADS_ENABLED is intentionally turned on
        assertFalse(AdMobIntegrationConfig.isRuntimeAdsAllowed(isDebug = false, remoteAdsEnabled = false))
        assertFalse(AdMobIntegrationConfig.isRuntimeAdsAllowed(isDebug = false, remoteAdsEnabled = true))

        assertTrue(AdMobIntegrationConfig.isUsingTestAds(isDebug = true))
        assertTrue(AdMobIntegrationConfig.isUsingTestAds(isDebug = false))
        assertTrue(AdMobIntegrationConfig.MIN_INTERSTITIAL_INTERVAL_MS >= 180_000L)
        assertEquals(3, AdMobIntegrationConfig.MAX_RETRY_ATTEMPTS)
    }
}
