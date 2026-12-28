package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.CashZoneFormatters
import com.example.data.ReferralRecord
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoyalPurple

@Composable
fun ReferralsScreen(
    profile: UserProfile,
    settings: AppSettings,
    referrals: List<ReferralRecord>,
    busy: Boolean,
    onApplyCode: (String, () -> Unit) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var codeInput by remember { mutableStateOf("") }
    val referralLink = "https://cashzone.app/join?ref=${profile.referralCode}"
    val approvedCount = referrals.count { it.status == "approved" }
    val pendingCount = referrals.count { it.status == "pending" }
    val earnedFromReferrals = referrals.filter { it.status == "approved" }.sumOf { it.bonusPoints }

    val artPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_referral_art_1798379329064)
    } else null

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
                    Text("Referrals", style = MaterialTheme.typography.displayMedium)
                    Text(
                        "Invite friends using your unique code. Earn +${settings.referralBonusPoints} pts after each verified referral.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        AsyncImage(
                            model = R.drawable.img_referral_art_1798379329064,
                            contentDescription = "Referral network rewards illustration",
                            placeholder = artPreview,
                            error = artPreview,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 2.2f)
                                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Your Unique Invite Code", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = profile.referralCode,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "+${settings.referralBonusPoints} pts/invite",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                referralLink,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("CASHZONE Referral Code", profile.referralCode))
                                        onNotify("Referral code copied!")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("referral_copy_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Code")
                                }
                                Button(
                                    onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Join me on CASHZONE and earn daily rewards in KES! Use my invite code ${profile.referralCode}: $referralLink"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share CASHZONE Invite"))
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("referral_share_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share Link")
                                }
                            }
                        }
                    }
                }
            }

            // Stats row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile("Verified", approvedCount.toString(), Icons.Rounded.Verified, EmeraldSuccess, Modifier.weight(1f))
                    StatTile("Pending", pendingCount.toString(), Icons.Rounded.GroupAdd, AmberPending, Modifier.weight(1f))
                    StatTile("Pts Earned", CashZoneFormatters.formatPoints(earnedFromReferrals), Icons.Rounded.GroupAdd, RoyalPurple, Modifier.weight(1f))
                }
            }

            // Apply a friend's referral code (anti-self-referral & one-time only)
            item {
                SectionCard {
                    Text("Have a Friend's Code?", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    if (profile.referredByUid.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Account already linked to referral code ${profile.referredByCode}. Duplicate referrals are blocked to prevent fraud.",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    } else {
                        Text(
                            "Enter one invite code to credit your referrer after admin review. Self-referrals are strictly blocked.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { codeInput = it.uppercase().take(16) },
                                label = { Text("Referral code") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("referral_apply_input")
                            )
                            Button(
                                onClick = {
                                    onApplyCode(codeInput) { codeInput = "" }
                                },
                                enabled = !busy && codeInput.length >= 4 && profile.activeAccount,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("referral_apply_button")
                            ) {
                                Text("Apply")
                            }
                        }
                    }
                }
            }

            item {
                Text("Referral History", style = MaterialTheme.typography.titleLarge)
            }
            if (referrals.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.GroupAdd,
                        title = "No referrals yet",
                        subtitle = "Share your invite code with friends to start earning verified referral bonuses."
                    )
                }
            } else {
                items(referrals, key = { it.id }) { ref ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ref.referredName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Code ${ref.referrerCode} • ${CashZoneFormatters.formatDateOnly(ref.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "+${ref.bonusPoints} pts",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = EmeraldSuccess
                                )
                                Spacer(Modifier.height(4.dp))
                                StatusPill(ref.status)
                            }
                        }
                    }
                }
            }
        }
    }
}
