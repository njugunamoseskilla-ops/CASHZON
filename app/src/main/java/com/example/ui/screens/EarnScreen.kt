package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdCreditWallet
import com.example.data.AdCreditsConfig
import com.example.data.AppSettings
import com.example.data.CashZoneFormatters
import com.example.data.CheckInRecord
import com.example.data.UserProfile
import com.example.BuildConfig
import com.example.data.AdMobIntegrationConfig
import com.example.ui.components.AdBanner
import com.example.ui.components.CheckInCountdownBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoyalPurple

@Composable
fun EarnScreen(
    profile: UserProfile,
    settings: AppSettings,
    checkIns: List<CheckInRecord>,
    adCreditWallet: AdCreditWallet? = null,
    remoteAdsEnabled: Boolean = false,
    busy: Boolean,
    onClaimCheckIn: () -> Unit,
    onNavigateTasks: () -> Unit,
    onNavigateReferrals: () -> Unit,
    onOpenAdCredits: () -> Unit = {},
) {
    val todayKey = CashZoneFormatters.todayDateKey()
    val checkedInToday = profile.lastCheckInDate == todayKey
    val streakBonusSteps = (if (profile.lastCheckInDate == CashZoneFormatters.yesterdayDateKey()) {
        profile.checkInStreak.coerceIn(0L, 7L)
    } else 0L)
    val nextReward = settings.dailyCheckInPoints + streakBonusSteps * settings.streakBonusPoints

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        "Earn Rewards",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Complete daily activities and verified tasks to build your points balance.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Daily Check-In Hero Card
            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AmberPending.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AmberPending, modifier = Modifier.size(26.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Daily Check-In", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Base ${settings.dailyCheckInPoints} pts + ${settings.streakBonusPoints} pts/streak day",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // 7-day streak visualizer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val activeStreakMod = ((profile.checkInStreak - 1L).coerceAtLeast(0L) % 7L).toInt()
                        for (day in 1..7) {
                            val claimed = if (profile.checkInStreak == 0L) false else (day - 1) <= activeStreakMod
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (claimed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "D$day",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (claimed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (claimed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (checkedInToday) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill("Completed today")
                            CheckInCountdownBadge()
                        }
                    } else {
                        Button(
                            onClick = onClaimCheckIn,
                            enabled = !busy && profile.activeAccount,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("earn_claim_checkin_button")
                        ) {
                            Text("Claim Today's +$nextReward Points")
                        }
                    }
                }
            }

            // Separate Non-Cash AD CREDITS Module
            item {
                val adCredits = adCreditWallet?.creditsBalance ?: 0L
                val todayAds = adCreditWallet?.effectiveTodayAds(todayKey) ?: 0L
                val todayCr = adCreditWallet?.effectiveTodayCredits(todayKey) ?: 0L
                SectionCard(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenAdCredits)
                        .testTag("earn_open_ad_credits_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AD CREDITS (Non-Cash)", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${CashZoneFormatters.formatPoints(adCredits)} cr • Today: $todayAds/${AdCreditsConfig.MAX_ADS_PER_DAY} ads ($todayCr/${AdCreditsConfig.MAX_CREDITS_PER_DAY} cr)",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        StatusPill(
                            when {
                                AdMobIntegrationConfig.isRuntimeAdsAllowed(BuildConfig.DEBUG, remoteAdsEnabled) &&
                                    AdMobIntegrationConfig.isUsingTestAds(BuildConfig.DEBUG) -> "test"
                                AdCreditsConfig.AD_PROVIDER_CONFIGURED -> "active"
                                else -> "paused"
                            }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Strictly non-transferable, non-withdrawable, and non-cash-convertible. Tap to view live Google AdMob test ads, daily limits, policy status & credit history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Other Earning Pathways
            item {
                Text("More Ways to Earn", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EarnChannelRow(
                        icon = Icons.Rounded.TaskAlt,
                        title = "Social Media Task Marketplace",
                        subtitle = "Complete Instagram, TikTok, YouTube & website tasks with proof verification.",
                        onClick = onNavigateTasks,
                        tag = "earn_open_tasks_card"
                    )
                    EarnChannelRow(
                        icon = Icons.Rounded.GroupAdd,
                        title = "Referral Bonus Program",
                        subtitle = "Share your unique code and earn +${settings.referralBonusPoints} pts per approved referral.",
                        onClick = onNavigateReferrals,
                        tag = "earn_open_referrals_card"
                    )
                }
            }

            // Check-In History
            item {
                Text("Check-In History", style = MaterialTheme.typography.titleLarge)
            }
            if (checkIns.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "No check-ins recorded yet",
                        subtitle = "Your verified daily check-in claims will appear here."
                    )
                }
            } else {
                items(checkIns.take(14), key = { it.dateKey }) { record ->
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldSuccess.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(record.dateKey, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily)
                                    Text("Streak Day ${record.streakDay}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                "+${record.rewardPoints} pts",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                AdBanner(
                    remoteAdsEnabled = remoteAdsEnabled,
                    placementTag = "earn_banner",
                )
            }
        }
    }
}

@Composable
private fun EarnChannelRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
