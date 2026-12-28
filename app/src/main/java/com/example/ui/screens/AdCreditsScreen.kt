package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ads.CashZoneAdsManager
import com.example.data.AdCreditTransaction
import com.example.data.AdCreditWallet
import com.example.data.AdCreditsConfig
import com.example.data.AdMobIntegrationConfig
import com.example.data.CashZoneFormatters
import com.example.data.InterstitialAdState
import com.example.data.RewardedAdState
import com.example.ui.components.AdBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.findHostActivity
import com.example.ui.theme.AmberPending
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoyalPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdCreditsScreen(
    wallet: AdCreditWallet?,
    transactions: List<AdCreditTransaction>,
    userId: String = "",
    remoteAdsEnabled: Boolean = false,
    onShowFeedback: (Boolean, String) -> Unit = { _, _ -> },
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context.findHostActivity()
    val adsAllowed = AdMobIntegrationConfig.isRuntimeAdsAllowed(BuildConfig.DEBUG, remoteAdsEnabled)
    val isTestMode = AdMobIntegrationConfig.isUsingTestAds(BuildConfig.DEBUG)
    val canRequestAds by CashZoneAdsManager.canRequestAds.collectAsStateWithLifecycle()
    val sdkReady by CashZoneAdsManager.sdkReady.collectAsStateWithLifecycle()
    val rewardedState by CashZoneAdsManager.rewardedState.collectAsStateWithLifecycle()
    val interstitialState by CashZoneAdsManager.interstitialState.collectAsStateWithLifecycle()
    val consentMessage by CashZoneAdsManager.consentStatusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(adsAllowed, canRequestAds, sdkReady) {
        if (adsAllowed && canRequestAds && sdkReady) {
            CashZoneAdsManager.preloadRewarded(context)
            CashZoneAdsManager.preloadInterstitial(context)
        }
    }
    val todayKey = CashZoneFormatters.todayDateKey()
    val balance = wallet?.creditsBalance ?: 0L
    val totalEarned = wallet?.totalCreditsEarned ?: 0L
    val todayAds = wallet?.effectiveTodayAds(todayKey) ?: 0L
    val todayCredits = wallet?.effectiveTodayCredits(todayKey) ?: 0L
    val adsProgress = (todayAds.toFloat() / AdCreditsConfig.MAX_ADS_PER_DAY.toFloat()).coerceIn(0f, 1f)
    val creditsProgress = (todayCredits.toFloat() / AdCreditsConfig.MAX_CREDITS_PER_DAY.toFloat()).coerceIn(0f, 1f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AD CREDITS") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ad_credits_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Separate Non-Cash Hero Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Brush.linearGradient(listOf(DeepNavy, RoyalPurple)))
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "AD CREDITS BALANCE",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Block, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "NON-WITHDRAWABLE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "${CashZoneFormatters.formatPoints(balance)} Credits",
                                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Lifetime earned: ${CashZoneFormatters.formatPoints(totalEarned)} credits • Kept strictly separate from your KES cash wallet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // Non-cash policy badge card
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberPending.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AmberPending.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = AmberPending, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "Non-Transferable • Non-Cash Credits",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "AD CREDITS cannot be transferred to other users, withdrawn to M-Pesa/PayPal, or converted into cash. Only your verified Earner wallet balance is eligible for cash withdrawal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Daily Limits & Progress
                item {
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Daily Ad Limits", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${AdCreditsConfig.CREDITS_PER_AD} credits / verified ad",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(12.dp))

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Ads completed today", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "$todayAds / ${AdCreditsConfig.MAX_ADS_PER_DAY}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { adsProgress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                            color = RoyalPurple,
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )

                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Credits earned today", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "$todayCredits / ${AdCreditsConfig.MAX_CREDITS_PER_DAY}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { creditsProgress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                            color = EmeraldSuccess,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }

                // Live Google AdMob Rewarded & Interstitial Player
                item {
                    val statusLabel = when {
                        !adsAllowed -> "paused"
                        rewardedState is RewardedAdState.Ready -> "active"
                        rewardedState is RewardedAdState.Loading -> "pending"
                        rewardedState is RewardedAdState.CompletedAwaitingVerification -> "approved"
                        rewardedState is RewardedAdState.Failed -> "rejected"
                        else -> "pending"
                    }
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(RoyalPurple.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Rewarded Ad Player", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        when {
                                            !adsAllowed -> AdCreditsConfig.POLICY_STATUS_TITLE
                                            isTestMode -> "Google AdMob Test Mode (non-cash SSV)"
                                            else -> "Google AdMob (server-verified non-cash)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(statusLabel)
                        }
                        Spacer(Modifier.height(10.dp))

                        val detailText = when (val state = rewardedState) {
                            is RewardedAdState.Disabled -> state.reason
                            RewardedAdState.Idle -> if (!canRequestAds) {
                                consentMessage
                            } else if (!sdkReady) {
                                "Initializing Google Mobile Ads SDK…"
                            } else {
                                "Ready to load a rewarded advertisement."
                            }
                            RewardedAdState.Loading -> "Loading rewarded advertisement…"
                            RewardedAdState.Ready -> if (isTestMode) {
                                "Official Google test rewarded ad is ready. Watching does NOT credit cash or withdrawable points."
                            } else {
                                "Rewarded ad is ready. Any AD CREDITS require server-side verification (SSV)."
                            }
                            RewardedAdState.Showing -> "Playing rewarded advertisement…"
                            is RewardedAdState.CompletedAwaitingVerification ->
                                "Ad completed (${state.amount} ${state.adType}). Sent for server-side verification — no cash or points were credited on-device."
                            is RewardedAdState.Failed ->
                                "Ad failed to load/show (${state.code}): ${state.message}"
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    detailText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (adsAllowed) {
                            Spacer(Modifier.height(12.dp))
                            val canPlayRewarded = activity != null &&
                                canRequestAds &&
                                sdkReady &&
                                rewardedState is RewardedAdState.Ready

                            Button(
                                onClick = {
                                    val host = activity ?: return@Button
                                    CashZoneAdsManager.showRewardedAd(
                                        activity = host,
                                        userId = userId,
                                        onCompletedRewardEvent = { type, amount ->
                                            onShowFeedback(
                                                true,
                                                "Rewarded ad completed ($amount $type). Awaiting server verification — no cash credited."
                                            )
                                        },
                                        onError = { msg -> onShowFeedback(false, msg) },
                                    )
                                },
                                enabled = canPlayRewarded,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("watch_rewarded_ad_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    when {
                                        rewardedState is RewardedAdState.Loading -> "Loading Rewarded Ad…"
                                        isTestMode -> "Watch Rewarded Test Ad"
                                        else -> "Watch Rewarded Ad"
                                    }
                                )
                            }

                            if (rewardedState is RewardedAdState.Failed || rewardedState is RewardedAdState.CompletedAwaitingVerification) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        CashZoneAdsManager.preloadRewarded(context, forceRetry = true)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("retry_rewarded_ad_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (rewardedState is RewardedAdState.Failed) "Retry Loading Rewarded Ad" else "Load Another Rewarded Ad")
                                }
                            }

                            if (BuildConfig.DEBUG) {
                                Spacer(Modifier.height(8.dp))
                                val interstitialLabel = when (interstitialState) {
                                    InterstitialAdState.Loading -> "Interstitial Loading…"
                                    InterstitialAdState.Ready -> "Test Interstitial Ad (Ready)"
                                    is InterstitialAdState.Failed -> "Retry Interstitial Test Ad"
                                    else -> "Test Interstitial Ad"
                                }
                                OutlinedButton(
                                    onClick = {
                                        val host = activity ?: return@OutlinedButton
                                        if (interstitialState is InterstitialAdState.Failed) {
                                            CashZoneAdsManager.preloadInterstitial(context, forceRetry = true)
                                            onShowFeedback(true, "Retrying interstitial ad load…")
                                        } else {
                                            CashZoneAdsManager.showInterstitialIfReady(
                                                activity = host,
                                                bypassCooldownForDebugTest = true,
                                                onError = { msg -> onShowFeedback(false, msg) },
                                                onCompleted = {
                                                    onShowFeedback(true, "Interstitial ad flow finished.")
                                                },
                                            )
                                        }
                                    },
                                    enabled = canRequestAds && sdkReady,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("test_interstitial_ad_button")
                                ) {
                                    Text(interstitialLabel)
                                }
                            }
                        }

                        if (!AdCreditsConfig.AD_PROVIDER_CONFIGURED) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Production note: ${AdCreditsConfig.POLICY_STATUS_BODY}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Credit Transaction History
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ad Credits History", style = MaterialTheme.typography.titleLarge)
                    }
                }

                if (transactions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Stars,
                            title = "No ad credit entries yet",
                            subtitle = "Verified server-side ad credit rewards and redemptions will appear here with provider references."
                        )
                    }
                } else {
                    items(transactions, key = { it.id }) { tx ->
                        val positive = tx.creditsAmount >= 0L
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background((if (positive) EmeraldSuccess else AmberPending).copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Stars,
                                            contentDescription = null,
                                            tint = if (positive) EmeraldSuccess else AmberPending,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(tx.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${CashZoneFormatters.formatTimestamp(tx.createdAt)} • Ref: ${tx.providerRef.ifBlank { "n/a" }.take(14)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    "${if (positive) "+" else ""}${tx.creditsAmount} cr",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (positive) EmeraldSuccess else AmberPending,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                item {
                    AdBanner(
                        remoteAdsEnabled = remoteAdsEnabled,
                        placementTag = "ad_credits_banner",
                    )
                }
            }
        }
    }
}
