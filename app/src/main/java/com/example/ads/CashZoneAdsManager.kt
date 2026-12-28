package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.example.data.AdMobIntegrationConfig
import com.example.data.InterstitialAdState
import com.example.data.RewardedAdState
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "CashZoneAds"

/**
 * Coordinates Google User Messaging Platform (UMP) privacy consent, MobileAds SDK initialization,
 * Banner consent gating, Interstitial ad preloading/frequency capping, and Rewarded ad playback
 * with Server-Side Verification (SSV) hooks.
 *
 * FINANCIAL SAFETY: Never mutates Earner cash/points balances or Promoter wallets on-device.
 */
object CashZoneAdsManager {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mobileAdsInitialized = AtomicBoolean(false)
    private val consentFlowStarted = AtomicBoolean(false)

    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _sdkReady = MutableStateFlow(false)
    val sdkReady: StateFlow<Boolean> = _sdkReady.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private val _consentStatusMessage = MutableStateFlow("Checking privacy consent…")
    val consentStatusMessage: StateFlow<String> = _consentStatusMessage.asStateFlow()

    private val _interstitialState = MutableStateFlow<InterstitialAdState>(InterstitialAdState.Idle)
    val interstitialState: StateFlow<InterstitialAdState> = _interstitialState.asStateFlow()

    private val _rewardedState = MutableStateFlow<RewardedAdState>(RewardedAdState.Idle)
    val rewardedState: StateFlow<RewardedAdState> = _rewardedState.asStateFlow()

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var interstitialRetryAttempt = 0
    private var rewardedRetryAttempt = 0
    private var lastInterstitialShownAtMs = 0L

    private var interstitialRetryRunnable: Runnable? = null
    private var rewardedRetryRunnable: Runnable? = null

    /**
     * Runs Google's UMP consent check and initializes MobileAds ONLY after consent allows
     * ad requests. Safe to call repeatedly from `MainActivity.onCreate`.
     */
    fun gatherConsentAndInitialize(activity: Activity) {
        val appContext = activity.applicationContext
        val isDebug = BuildConfig.DEBUG

        if (!AdMobIntegrationConfig.isRuntimeAdsAllowed(isDebug, remoteAdsEnabled = true)) {
            _consentStatusMessage.value = "Advertising is paused in this build."
            _interstitialState.value = InterstitialAdState.Disabled("Production ads are disabled.")
            _rewardedState.value = RewardedAdState.Disabled("Production ads are disabled.")
            return
        }

        val consentInfo = runCatching { UserMessagingPlatform.getConsentInformation(appContext) }
            .onFailure {
                Log.w(TAG, "UMP unavailable; falling back safely: ${it.message}")
                _consentStatusMessage.value = "Privacy consent module unavailable."
            }
            .getOrNull()

        if (consentInfo == null) {
            return
        }

        updatePrivacyOptionsStatus(consentInfo)

        if (consentInfo.canRequestAds()) {
            _canRequestAds.value = true
            initializeMobileAdsOnce(appContext)
        }

        if (!consentFlowStarted.compareAndSet(false, true)) {
            return
        }

        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.w(TAG, "Consent form notice (${formError.errorCode}): ${formError.message}")
                        _consentStatusMessage.value = formError.message
                    } else {
                        _consentStatusMessage.value =
                            if (consentInfo.canRequestAds()) "Privacy consent ready." else "Consent required before loading ads."
                    }
                    updatePrivacyOptionsStatus(consentInfo)
                    if (consentInfo.canRequestAds()) {
                        _canRequestAds.value = true
                        initializeMobileAdsOnce(appContext)
                    } else {
                        _canRequestAds.value = false
                    }
                }
            },
            { requestError ->
                Log.w(TAG, "Consent info update failed (${requestError.errorCode}): ${requestError.message}")
                _consentStatusMessage.value = "Consent check offline (${requestError.message})."
                updatePrivacyOptionsStatus(consentInfo)
                if (consentInfo.canRequestAds() || isDebug) {
                    // In debug test mode, allow official Google sample test ads if UMP endpoint is unreachable.
                    _canRequestAds.value = true
                    initializeMobileAdsOnce(appContext)
                }
            },
        )
    }

    private fun updatePrivacyOptionsStatus(consentInfo: ConsentInformation) {
        _privacyOptionsRequired.value =
            consentInfo.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    fun showPrivacyOptionsForm(activity: Activity, onError: (String) -> Unit = {}) {
        runCatching {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                if (formError != null) {
                    onError(formError.message)
                } else {
                    val info = UserMessagingPlatform.getConsentInformation(activity.applicationContext)
                    _canRequestAds.value = info.canRequestAds()
                    updatePrivacyOptionsStatus(info)
                    if (info.canRequestAds()) {
                        initializeMobileAdsOnce(activity.applicationContext)
                    }
                }
            }
        }.onFailure {
            onError(it.localizedMessage ?: "Privacy options form is unavailable right now.")
        }
    }

    private fun initializeMobileAdsOnce(appContext: Context) {
        if (!mobileAdsInitialized.compareAndSet(false, true)) {
            if (_sdkReady.value) {
                preloadInterstitial(appContext)
                preloadRewarded(appContext)
            }
            return
        }
        runCatching {
            MobileAds.initialize(appContext) {
                Log.d(TAG, "Google Mobile Ads initialized (testAds=${AdMobIntegrationConfig.isUsingTestAds(BuildConfig.DEBUG)})")
                _sdkReady.value = true
                preloadInterstitial(appContext)
                preloadRewarded(appContext)
            }
        }.onFailure {
            mobileAdsInitialized.set(false)
            Log.e(TAG, "MobileAds initialization failed", it)
            _interstitialState.value = InterstitialAdState.Failed(-1, it.localizedMessage ?: "SDK init failed")
            _rewardedState.value = RewardedAdState.Failed(-1, it.localizedMessage ?: "SDK init failed")
        }
    }

    // ---- Interstitial Ads ----

    fun preloadInterstitial(context: Context, forceRetry: Boolean = false) {
        val appContext = context.applicationContext
        if (!_canRequestAds.value || !_sdkReady.value) return
        if (!AdMobIntegrationConfig.isRuntimeAdsAllowed(BuildConfig.DEBUG, remoteAdsEnabled = true)) {
            _interstitialState.value = InterstitialAdState.Disabled("Ads disabled by policy gate.")
            return
        }
        if (interstitialAd != null) {
            _interstitialState.value = InterstitialAdState.Ready
            return
        }
        if (_interstitialState.value is InterstitialAdState.Loading) return
        if (forceRetry) {
            interstitialRetryAttempt = 0
            interstitialRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        }

        _interstitialState.value = InterstitialAdState.Loading
        val unitId = AdMobIntegrationConfig.activeInterstitialUnitId(BuildConfig.DEBUG)
        val request = AdRequest.Builder().build()

        InterstitialAd.load(
            appContext,
            unitId,
            request,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    interstitialRetryAttempt = 0
                    _interstitialState.value = InterstitialAdState.Ready
                    Log.d(TAG, "Interstitial loaded ($unitId)")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    _interstitialState.value = InterstitialAdState.Failed(error.code, error.message)
                    Log.w(TAG, "Interstitial load failed (${error.code}): ${error.message}")
                    scheduleInterstitialRetry(appContext)
                }
            },
        )
    }

    private fun scheduleInterstitialRetry(appContext: Context) {
        if (interstitialRetryAttempt >= AdMobIntegrationConfig.MAX_RETRY_ATTEMPTS) return
        val delayMs = AdMobIntegrationConfig.RETRY_BASE_DELAY_MS shl interstitialRetryAttempt
        interstitialRetryAttempt += 1
        interstitialRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        val task = Runnable { preloadInterstitial(appContext) }
        interstitialRetryRunnable = task
        mainHandler.postDelayed(task, delayMs)
    }

    /**
     * Shows a preloaded interstitial at a non-disruptive transition.
     * ALWAYS calls [onCompleted] so core navigation is never blocked.
     */
    fun showInterstitialIfReady(
        activity: Activity,
        bypassCooldownForDebugTest: Boolean = false,
        onError: (String) -> Unit = {},
        onCompleted: () -> Unit,
    ) {
        val now = System.currentTimeMillis()
        val enforceCooldown = !(bypassCooldownForDebugTest && BuildConfig.DEBUG)
        if (enforceCooldown && (now - lastInterstitialShownAtMs) < AdMobIntegrationConfig.MIN_INTERSTITIAL_INTERVAL_MS) {
            onCompleted()
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            preloadInterstitial(activity.applicationContext)
            onError("Interstitial ad is still loading. Try again shortly.")
            onCompleted()
            return
        }

        interstitialAd = null
        _interstitialState.value = InterstitialAdState.Showing
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                lastInterstitialShownAtMs = System.currentTimeMillis()
            }

            override fun onAdDismissedFullScreenContent() {
                _interstitialState.value = InterstitialAdState.Idle
                preloadInterstitial(activity.applicationContext)
                onCompleted()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Interstitial failed to show (${adError.code}): ${adError.message}")
                _interstitialState.value = InterstitialAdState.Failed(adError.code, adError.message)
                onError(adError.message)
                preloadInterstitial(activity.applicationContext)
                onCompleted()
            }
        }
        ad.show(activity)
    }

    // ---- Rewarded Ads (Non-Cash AD CREDITS / Server-Side Verification) ----

    fun preloadRewarded(context: Context, forceRetry: Boolean = false) {
        val appContext = context.applicationContext
        if (!_canRequestAds.value || !_sdkReady.value) return
        if (!AdMobIntegrationConfig.isRuntimeAdsAllowed(BuildConfig.DEBUG, remoteAdsEnabled = true)) {
            _rewardedState.value = RewardedAdState.Disabled("Ads disabled by policy gate.")
            return
        }
        if (rewardedAd != null) {
            _rewardedState.value = RewardedAdState.Ready
            return
        }
        if (_rewardedState.value is RewardedAdState.Loading) return
        if (forceRetry) {
            rewardedRetryAttempt = 0
            rewardedRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        }

        _rewardedState.value = RewardedAdState.Loading
        val unitId = AdMobIntegrationConfig.activeRewardedUnitId(BuildConfig.DEBUG)
        val request = AdRequest.Builder().build()

        RewardedAd.load(
            appContext,
            unitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    rewardedRetryAttempt = 0
                    _rewardedState.value = RewardedAdState.Ready
                    Log.d(TAG, "Rewarded ad loaded ($unitId)")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    _rewardedState.value = RewardedAdState.Failed(error.code, error.message)
                    Log.w(TAG, "Rewarded load failed (${error.code}): ${error.message}")
                    scheduleRewardedRetry(appContext)
                }
            },
        )
    }

    private fun scheduleRewardedRetry(appContext: Context) {
        if (rewardedRetryAttempt >= AdMobIntegrationConfig.MAX_RETRY_ATTEMPTS) return
        val delayMs = AdMobIntegrationConfig.RETRY_BASE_DELAY_MS shl rewardedRetryAttempt
        rewardedRetryAttempt += 1
        rewardedRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        val task = Runnable { preloadRewarded(appContext) }
        rewardedRetryRunnable = task
        mainHandler.postDelayed(task, delayMs)
    }

    /**
     * Plays a Rewarded Ad with Server-Side Verification metadata attached.
     * NEVER credits cash, KES, or withdrawable Earner points directly on-device.
     */
    fun showRewardedAd(
        activity: Activity,
        userId: String,
        onCompletedRewardEvent: (rewardType: String, amount: Int) -> Unit,
        onError: (String) -> Unit = {},
        onDismissed: () -> Unit = {},
    ) {
        val ad = rewardedAd
        if (ad == null) {
            preloadRewarded(activity.applicationContext, forceRetry = true)
            onError("Rewarded ad is loading — please try again in a moment.")
            return
        }

        // Attach SSV user identity so only the verified backend webhook can ever mint non-cash AD CREDITS.
        if (userId.isNotBlank()) {
            val ssvOptions = ServerSideVerificationOptions.Builder()
                .setUserId(userId)
                .setCustomData("non_cash_ad_credit")
                .build()
            ad.setServerSideVerificationOptions(ssvOptions)
        }

        rewardedAd = null
        _rewardedState.value = RewardedAdState.Showing
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                if (_rewardedState.value is RewardedAdState.Showing) {
                    _rewardedState.value = RewardedAdState.Idle
                }
                preloadRewarded(activity.applicationContext)
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Rewarded failed to show (${adError.code}): ${adError.message}")
                _rewardedState.value = RewardedAdState.Failed(adError.code, adError.message)
                onError(adError.message)
                preloadRewarded(activity.applicationContext)
                onDismissed()
            }
        }

        ad.show(activity) { rewardItem ->
            Log.d(TAG, "Rewarded ad completed: ${rewardItem.amount} ${rewardItem.type} (awaiting SSV; no cash credited)")
            _rewardedState.value = RewardedAdState.CompletedAwaitingVerification(
                adType = rewardItem.type,
                amount = rewardItem.amount,
            )
            onCompletedRewardEvent(rewardItem.type, rewardItem.amount)
        }
    }

    fun clearCallbacks() {
        interstitialRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        rewardedRetryRunnable?.let { mainHandler.removeCallbacks(it) }
    }
}
