package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AdvertisingWallet
import com.example.data.Campaign
import com.example.data.CampaignSubmission
import com.example.data.CashZoneFormatters
import com.example.data.PromoterProfile
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftViolet

@Composable
fun PromoterDashboardScreen(
    profile: UserProfile,
    promoterProfile: PromoterProfile?,
    adWallet: AdvertisingWallet?,
    campaigns: List<Campaign>,
    submissions: List<CampaignSubmission>,
    isAdmin: Boolean,
    unreadNotifications: Int,
    onCreateCampaign: () -> Unit,
    onDepositFunds: () -> Unit,
    onViewCampaigns: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateAdmin: () -> Unit,
) {
    val availableKes = adWallet?.availableBalanceKes ?: 0L
    val reservedKes = adWallet?.reservedBalanceKes ?: 0L
    val totalSpentKes = adWallet?.totalSpentKes ?: 0L
    val activeCount = campaigns.count { it.status == "active" || it.status == "approved" }
    val pendingCount = campaigns.count { it.status == "pending_approval" }
    val completedCount = campaigns.count { it.status == "completed" }
    val pendingProofs = submissions.count { it.status == "pending" }
    val verifiedProofs = submissions.count { it.status == "approved" }
    val brandLabel = promoterProfile?.businessName?.ifBlank { profile.displayName } ?: profile.displayName

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top greeting & actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Promoter Studio",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = brandLabel.ifBlank { "Your Business" },
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isAdmin) {
                            IconButton(
                                onClick = onNavigateAdmin,
                                modifier = Modifier.testTag("promoter_admin_button")
                            ) {
                                Icon(
                                    Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Admin Dashboard",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = onNavigateNotifications,
                            modifier = Modifier.testTag("promoter_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifications > 0) {
                                        Badge { Text(unreadNotifications.coerceAtMost(99).toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Ad Wallet Hero Card with artwork banner
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MidnightNavy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(R.drawable.img_promoter_hero_1798403420735),
                            contentDescription = "Promoter advertising wallet banner",
                            modifier = Modifier.matchParentSize(),
                            contentScale = ContentScale.Crop,
                            alpha = 0.28f
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MidnightNavy.copy(alpha = 0.90f),
                                            DeepNavy.copy(alpha = 0.86f),
                                            RoyalPurple.copy(alpha = 0.82f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(CrispWhite.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = CrispWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Advertising Wallet",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CrispWhite.copy(alpha = 0.85f)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = CrispWhite.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        "KES",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrispWhite,
                                        fontFamily = JetBrainsMonoFamily
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = CashZoneFormatters.formatKesInt(availableKes),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 34.sp,
                                    letterSpacing = (-0.8).sp
                                ),
                                color = CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Available for new campaigns",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftViolet
                            )

                            Spacer(Modifier.height(16.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CrispWhite.copy(alpha = 0.10f))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PromoterHeroStat("Reserved", CashZoneFormatters.formatKesInt(reservedKes))
                                PromoterHeroStat("Total Spend", CashZoneFormatters.formatKesInt(totalSpentKes))
                                PromoterHeroStat("Verified", verifiedProofs.toString())
                            }

                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onCreateCampaign,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrispWhite,
                                        contentColor = MidnightNavy
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("promoter_create_campaign_cta")
                                ) {
                                    Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Create Ad", fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onDepositFunds,
                                    border = BorderStroke(1.dp, CrispWhite.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispWhite),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("promoter_deposit_funds_cta")
                                ) {
                                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Deposit", fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // KPI Grid
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Active Ads",
                        value = activeCount.toString(),
                        icon = Icons.Rounded.Campaign,
                        tint = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Pending Review",
                        value = pendingCount.toString(),
                        icon = Icons.Rounded.Schedule,
                        tint = AmberPending,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Completed",
                        value = completedCount.toString(),
                        icon = Icons.Rounded.CheckCircle,
                        tint = RoyalPurple,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Proofs Pending",
                        value = pendingProofs.toString(),
                        icon = Icons.Rounded.TrendingUp,
                        tint = AmberPending,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Campaign Performance Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Campaign Performance", style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = onViewCampaigns,
                        modifier = Modifier.testTag("promoter_view_all_campaigns")
                    ) { Text("View All") }
                }
            }

            if (campaigns.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Campaign,
                        title = "Launch your first campaign",
                        subtitle = "Deposit funds into your Advertising Wallet, then submit a legitimate promotional campaign for admin approval.",
                        action = {
                            Button(
                                onClick = onCreateCampaign,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Create Campaign") }
                        }
                    )
                }
            } else {
                items(campaigns.take(4), key = { it.id }) { c ->
                    val progress = if (c.requiredParticipants > 0) {
                        (c.approvedParticipantsCount.toFloat() / c.requiredParticipants.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    SectionCard(
                        modifier = Modifier.clickable(onClick = onViewCampaigns)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${c.platform} • ${c.campaignType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusPill(c.status)
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = RoyalPurple,
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${c.approvedParticipantsCount}/${c.requiredParticipants} verified",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Left: ${CashZoneFormatters.formatKesInt(c.remainingBudgetKes)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromoterHeroStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CrispWhite.copy(alpha = 0.70f)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = CrispWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
