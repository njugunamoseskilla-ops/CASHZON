package com.example.ui.components

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ads.CashZoneAdsManager
import com.example.data.AdMobIntegrationConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private const val BANNER_TAG = "AdBanner"

/**
 * Lifecycle-aware anchored adaptive Google AdMob Banner.
 *
 * - Never shown on login, wallet, deposit, or withdrawal screens.
 * - Collapses cleanly when ads are disabled, consent is pending, or a request fails.
 * - Retries up to [AdMobIntegrationConfig.MAX_RETRY_ATTEMPTS] times with exponential backoff.
 */
@Composable
fun AdBanner(
    remoteAdsEnabled: Boolean,
    modifier: Modifier = Modifier,
    placementTag: String = "ad_banner",
) {
    val allowed = AdMobIntegrationConfig.isRuntimeAdsAllowed(BuildConfig.DEBUG, remoteAdsEnabled)
    val canRequestAds by CashZoneAdsManager.canRequestAds.collectAsStateWithLifecycle()
    val sdkReady by CashZoneAdsManager.sdkReady.collectAsStateWithLifecycle()

    if (!allowed || !canRequestAds || !sdkReady) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var loaded by remember { mutableStateOf(false) }
    var retryCount by remember { mutableIntStateOf(0) }
    val unitId = remember { AdMobIntegrationConfig.activeBannerUnitId(BuildConfig.DEBUG) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag(placementTag),
        contentAlignment = Alignment.Center,
    ) {
        val widthDp = maxWidth.value.toInt().coerceAtLeast(320)
        val adView = remember(unitId, widthDp) {
            AdView(context).apply {
                adUnitId = unitId
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
            }
        }

        DisposableEffect(adView, lifecycleOwner) {
            var retryRunnable: Runnable? = null
            adView.adListener = object : AdListener() {
                override fun onAdLoaded() {
                    loaded = true
                    retryCount = 0
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loaded = false
                    Log.w(BANNER_TAG, "Banner failed (${error.code}): ${error.message}")
                    if (retryCount < AdMobIntegrationConfig.MAX_RETRY_ATTEMPTS) {
                        val delayMs = AdMobIntegrationConfig.RETRY_BASE_DELAY_MS shl retryCount
                        retryCount += 1
                        retryRunnable?.let { mainHandler.removeCallbacks(it) }
                        val task = Runnable {
                            runCatching { adView.loadAd(AdRequest.Builder().build()) }
                        }
                        retryRunnable = task
                        mainHandler.postDelayed(task, delayMs)
                    }
                }
            }

            runCatching { adView.loadAd(AdRequest.Builder().build()) }
                .onFailure { Log.w(BANNER_TAG, "Banner initial load failed: ${it.message}") }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> runCatching { adView.resume() }
                    Lifecycle.Event.ON_PAUSE -> runCatching { adView.pause() }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            onDispose {
                retryRunnable?.let { mainHandler.removeCallbacks(it) }
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { adView.destroy() }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = if (loaded) 1.dp else 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (loaded) 4.dp else 0.dp),
            ) {
                if (loaded && AdMobIntegrationConfig.isUsingTestAds(BuildConfig.DEBUG)) {
                    Text(
                        text = "Test Advertisement",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AndroidView(
                    factory = { adView },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

tailrec fun android.content.Context.findHostActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
