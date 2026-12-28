package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftViolet

@Composable
fun RoleOnboardingScreen(
    displayName: String,
    busy: Boolean,
    onSelectRole: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) } // 0 = intro, 1 = role selection
    var chosenRole by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightNavy, DeepNavy, MaterialTheme.colorScheme.background)
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (step == 1) {
                        IconButton(onClick = { step = 0 }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CrispWhite)
                        }
                    } else {
                        Image(
                            painter = painterResource(R.drawable.img_cashzone_logo_1798379327340),
                            contentDescription = "CASHZONE logo",
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        "CASHZONE",
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("onboarding_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = SoftViolet, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sign Out", color = SoftViolet)
                }
            }

            AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                if (currentStep == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MidnightNavy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(168.dp)) {
                                Image(
                                    painter = painterResource(R.drawable.img_promoter_hero_1798403420735),
                                    contentDescription = "CASHZONE ecosystem",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, DeepNavy.copy(alpha = 0.88f))
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        "Welcome, ${displayName.substringBefore(" ").ifBlank { "Member" }}!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = CrispWhite
                                    )
                                    Text(
                                        "One trusted platform for earners and businesses.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SoftViolet
                                    )
                                }
                            }
                        }

                        IntroStepRow(
                            icon = Icons.Rounded.Paid,
                            title = "For Earners",
                            body = "Complete daily check-ins, admin-reviewed tasks, and approved promotional campaigns. Redeem verified points in KES."
                        )
                        IntroStepRow(
                            icon = Icons.Rounded.Campaign,
                            title = "For Businesses & Promoters",
                            body = "Fund a dedicated KES advertising wallet, launch legitimate promotional campaigns, and pay only for verified participation."
                        )
                        IntroStepRow(
                            icon = Icons.Rounded.Security,
                            title = "Admin-Verified & Transparent",
                            body = "Every campaign, proof submission, deposit, and withdrawal is tracked in a real-time ledger with strict verification."
                        )

                        Button(
                            onClick = { step = 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = CrispWhite),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("onboarding_continue_button")
                        ) {
                            Text("Choose Account Type", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "HOW WOULD YOU LIKE TO USE CASHZONE?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = CrispWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Choose your starting dashboard. You can request a role switch later from Profile without losing any history or financial records.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftViolet
                        )

                        RoleSelectionCard(
                            selected = chosenRole == "earner",
                            tag = "role_option_earner",
                            badge = "OPTION A",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accent = EmeraldSuccess,
                            title = "I WANT TO EARN MONEY",
                            description = "Join CASHZONE to complete promotional campaigns, perform available tasks, earn rewards, participate in daily check-ins, invite friends, and withdraw eligible earnings.",
                            onClick = { chosenRole = "earner" }
                        )

                        RoleSelectionCard(
                            selected = chosenRole == "promoter",
                            tag = "role_option_promoter",
                            badge = "OPTION B",
                            icon = Icons.Rounded.Campaign,
                            accent = RoyalPurple,
                            title = "I WANT TO PROMOTE MY BUSINESS",
                            description = "Promote your business, social media pages, products, services, and content by creating advertising campaigns that other CASHZONE users can participate in.",
                            onClick = { chosenRole = "promoter" }
                        )

                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { chosenRole?.let(onSelectRole) },
                            enabled = chosenRole != null && !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = CrispWhite),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("confirm_role_button")
                        ) {
                            if (busy) {
                                CircularProgressIndicator(color = CrispWhite, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Setting up account…")
                            } else {
                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    when (chosenRole) {
                                        "earner" -> "Continue as Earner"
                                        "promoter" -> "Continue as Promoter"
                                        else -> "Select an Option Above"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroStepRow(icon: ImageVector, title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RoleSelectionCard(
    selected: Boolean,
    tag: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = if (selected) 4.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(shape = RoundedCornerShape(999.dp), color = accent.copy(alpha = 0.14f)) {
                        Text(
                            badge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (selected) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = accent, modifier = Modifier.size(26.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
