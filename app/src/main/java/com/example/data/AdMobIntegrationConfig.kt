package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Central configuration and lifecycle contracts for Google AdMob (Banner, Interstitial, Rewarded)
 * in CASHZONE.
 *
 * POLICY & FINANCIAL SAFEGUARDS:
 * - In DEBUG builds (`isDebug = true`), Google's official TEST ad units load automatically so you
 *   can test real ad rendering, loading, closing, retries, and callbacks with zero invalid traffic.
 * - Production live ads remain gated off ([ADS_ENABLED] = false, [USE_TEST_ADS] = true) until:
 *   1. Banner and Rewarded production ad unit IDs are supplied.
 *   2. Server-side verification (SSV) webhook is deployed for Rewarded ads.
 *   3. Policy & legal compliance review is completed.
 * - [REWARD_CASH_EQUIVALENT_POINTS] is permanently false: watching ads NEVER credits withdrawable
 *   Earner points or KES balances directly on-device.
 *
 * NOTE: Bundling `com.google.android.gms:play-services-ads` makes the app ineligible for the
 * Google Play Creator Program. Standard Google Play distribution applies.
 */
object AdMobIntegrationConfig {
    /** True now that the official Google Mobile Ads SDK is integrated in this project. */
    const val SDK_BUNDLED: Boolean = true

    /** Hard production gate: keep false until live unit IDs, SSV, and policy approval are ready. */
    const val ADS_ENABLED: Boolean = false

    /** Development safeguard: serve Google's official test ads until explicitly flipped for release. */
    const val USE_TEST_ADS: Boolean = true

    /** Hard safeguard: ads must NEVER grant cash-equivalent points or withdrawable KES on-device. */
    const val REWARD_CASH_EQUIVALENT_POINTS: Boolean = false

    /** Minimum delay between automatic interstitial impressions (3 minutes). */
    const val MIN_INTERSTITIAL_INTERVAL_MS: Long = 180_000L

    /** Maximum automatic retry attempts after an ad load failure. */
    const val MAX_RETRY_ATTEMPTS: Int = 3

    /** Base exponential backoff delay (15s, 30s, 60s). */
    const val RETRY_BASE_DELAY_MS: Long = 15_000L

    // ---- Production AdMob Identifiers (supplied by CASHZONE owner) ----
    const val ADMOB_APP_ID: String = "ca-app-pub-5520978214178545~8804119795"
    const val PRODUCTION_INTERSTITIAL_UNIT_ID: String = "ca-app-pub-5520978214178545/9836953689"

    /** Provide real Banner Ad Unit ID from AdMob Console before enabling production ads. */
    const val PRODUCTION_BANNER_UNIT_ID: String = ""

    /** Provide real Rewarded Ad Unit ID (with SSV callback configured) before enabling production ads. */
    const val PRODUCTION_REWARDED_UNIT_ID: String = ""

    // ---- Official Google Android Sample / Test Identifiers ----
    const val TEST_APP_ID: String = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_UNIT_ID: String = "ca-app-pub-3940256099942544/9214589741"
    const val TEST_INTERSTITIAL_UNIT_ID: String = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_UNIT_ID: String = "ca-app-pub-3940256099942544/5224354917"

    fun activeAppId(isDebug: Boolean): String =
        if (!ADS_ENABLED || isDebug || USE_TEST_ADS) TEST_APP_ID else ADMOB_APP_ID

    fun activeBannerUnitId(isDebug: Boolean): String =
        if (!ADS_ENABLED || isDebug || USE_TEST_ADS || PRODUCTION_BANNER_UNIT_ID.isBlank()) {
            TEST_BANNER_UNIT_ID
        } else {
            PRODUCTION_BANNER_UNIT_ID
        }

    fun activeInterstitialUnitId(isDebug: Boolean): String =
        if (!ADS_ENABLED || isDebug || USE_TEST_ADS || PRODUCTION_INTERSTITIAL_UNIT_ID.isBlank()) {
            TEST_INTERSTITIAL_UNIT_ID
        } else {
            PRODUCTION_INTERSTITIAL_UNIT_ID
        }

    fun activeRewardedUnitId(isDebug: Boolean): String =
        if (!ADS_ENABLED || isDebug || USE_TEST_ADS || PRODUCTION_REWARDED_UNIT_ID.isBlank()) {
            TEST_REWARDED_UNIT_ID
        } else {
            PRODUCTION_REWARDED_UNIT_ID
        }

    /** Preserves compatibility with existing production gate checks. */
    fun canLoadAds(sdkBundled: Boolean = SDK_BUNDLED): Boolean = sdkBundled && ADS_ENABLED

    /**
     * Runtime gate for ad requests:
     * - Debug builds always allow official Google TEST ads so integration can be tested immediately.
     * - Release builds require BOTH [ADS_ENABLED] == true AND the admin kill-switch
     *   `settings.adsEnabled == true`.
     */
    fun isRuntimeAdsAllowed(isDebug: Boolean, remoteAdsEnabled: Boolean): Boolean =
        if (isDebug && USE_TEST_ADS) true else (SDK_BUNDLED && ADS_ENABLED && remoteAdsEnabled)

    fun isUsingTestAds(isDebug: Boolean): Boolean = isDebug || USE_TEST_ADS || !ADS_ENABLED
}

sealed interface InterstitialAdState {
    data class Disabled(val reason: String) : InterstitialAdState
    data object Idle : InterstitialAdState
    data object Loading : InterstitialAdState
    data object Ready : InterstitialAdState
    data object Showing : InterstitialAdState
    data class Failed(val code: Int, val message: String) : InterstitialAdState
}

sealed interface RewardedAdState {
    data class Disabled(val reason: String) : RewardedAdState
    data object Idle : RewardedAdState
    data object Loading : RewardedAdState
    data object Ready : RewardedAdState
    data object Showing : RewardedAdState
    data class CompletedAwaitingVerification(val adType: String, val amount: Int) : RewardedAdState
    data class Failed(val code: Int, val message: String) : RewardedAdState
}

interface InterstitialAdController {
    val state: StateFlow<InterstitialAdState>
    fun initialize()
    fun loadInterstitial(isDebug: Boolean)
    fun showInterstitialIfReady(
        onShown: () -> Unit = {},
        onError: (String) -> Unit = {},
        onCompleted: () -> Unit,
    )
    fun dispose()
}

class NoOpInterstitialAdController(
    private val disabledReason: String = "Advertising is currently disabled.",
) : InterstitialAdController {
    private val _state = MutableStateFlow<InterstitialAdState>(
        InterstitialAdState.Disabled(disabledReason),
    )
    override val state: StateFlow<InterstitialAdState> = _state.asStateFlow()

    override fun initialize() {
        _state.value = InterstitialAdState.Disabled(disabledReason)
    }

    override fun loadInterstitial(isDebug: Boolean) {
        _state.value = InterstitialAdState.Disabled(disabledReason)
    }

    override fun showInterstitialIfReady(
        onShown: () -> Unit,
        onError: (String) -> Unit,
        onCompleted: () -> Unit,
    ) {
        onError(disabledReason)
        onCompleted()
    }

    override fun dispose() {
        _state.value = InterstitialAdState.Disabled(disabledReason)
    }
}
