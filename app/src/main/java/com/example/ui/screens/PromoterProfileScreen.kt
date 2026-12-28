package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CampaignConstants
import com.example.data.CashZoneFormatters
import com.example.data.PromoterProfile
import com.example.data.RoleChangeRequest
import com.example.data.UserProfile
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalPurple

@Composable
fun PromoterProfileScreen(
    profile: UserProfile,
    promoterProfile: PromoterProfile?,
    isAdmin: Boolean,
    unreadNotifications: Int,
    roleRequests: List<RoleChangeRequest>,
    busy: Boolean,
    onUpdateBusinessProfile: (
        businessName: String,
        businessCategory: String,
        websiteUrl: String,
        contactPhone: String,
        bio: String,
        onDone: () -> Unit,
    ) -> Unit,
    onRequestRoleChange: (requestedRole: String, reason: String, onDone: () -> Unit) -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateInfo: (InfoPageType) -> Unit,
    onNavigateSupport: () -> Unit = {},
    onNavigatePrivacy: () -> Unit = {},
    onNavigateAdmin: () -> Unit,
    onSignOut: () -> Unit,
) {
    var showBusinessDialog by remember { mutableStateOf(false) }
    var showRoleDialog by remember { mutableStateOf(false) }
    val hasPendingRoleRequest = roleRequests.any { it.status == "pending" }
    val bizName = promoterProfile?.businessName?.ifBlank { profile.displayName } ?: profile.displayName

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Business Profile", style = MaterialTheme.typography.displayMedium)
            }

            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Business,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bizName.ifBlank { "Business Account" }, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    promoterProfile?.businessCategory ?: "Other",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(profile.accountStatus)
                                    StatusPill("promoter")
                                }
                            }
                        }
                        IconButton(
                            onClick = { showBusinessDialog = true },
                            modifier = Modifier.testTag("promoter_edit_business_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit business profile", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    if (!promoterProfile?.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(promoterProfile?.bio.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "User ID: ${profile.userId}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!promoterProfile?.contactPhone.isNullOrBlank()) {
                                Text(
                                    "Contact: ${promoterProfile?.contactPhone}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!promoterProfile?.websiteUrl.isNullOrBlank()) {
                                Text(
                                    "Website: ${promoterProfile?.websiteUrl}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                "Joined: ${CashZoneFormatters.formatDateOnly(profile.createdAt)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isAdmin) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onNavigateAdmin)
                            .testTag("promoter_profile_admin_button"),
                        shape = RoundedCornerShape(18.dp),
                        color = RoyalPurple,
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Administrator Dashboard", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
                                Text("Review campaigns, deposits, proofs, roles & payouts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f))
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            item {
                Text("Account Controls", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PromoterRowItem(
                        icon = Icons.Rounded.Notifications,
                        title = if (unreadNotifications > 0) "Notifications ($unreadNotifications unread)" else "Notifications",
                        onClick = onNavigateNotifications,
                        tag = "promoter_profile_notifications_item"
                    )
                    PromoterRowItem(
                        icon = Icons.Rounded.Business,
                        title = "Edit Business Details",
                        onClick = { showBusinessDialog = true },
                        tag = "promoter_profile_edit_item"
                    )
                    PromoterRowItem(
                        icon = Icons.Rounded.SwapHoriz,
                        title = if (hasPendingRoleRequest) {
                            "Role Switch Request (Pending)"
                        } else {
                            "Request Switch to Earner"
                        },
                        onClick = { showRoleDialog = true },
                        tag = "promoter_role_switch_item"
                    )
                }
            }

            item {
                Text("Support & Privacy", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PromoterRowItem(Icons.Rounded.SupportAgent, "Support Centre & Disputes", onNavigateSupport, "promoter_support_item")
                    PromoterRowItem(Icons.Rounded.Shield, "Privacy & Data Rights", onNavigatePrivacy, "promoter_privacy_rights_item")
                    PromoterRowItem(Icons.Rounded.Info, "About CASHZONE", { onNavigateInfo(InfoPageType.ABOUT) }, "promoter_info_about")
                    PromoterRowItem(Icons.AutoMirrored.Rounded.HelpOutline, "How It Works", { onNavigateInfo(InfoPageType.HOW_IT_WORKS) }, "promoter_info_how")
                    PromoterRowItem(Icons.Rounded.Quiz, "Frequently Asked Questions", { onNavigateInfo(InfoPageType.FAQ) }, "promoter_info_faq")
                    PromoterRowItem(Icons.Rounded.Description, "Terms & Conditions", { onNavigateInfo(InfoPageType.TERMS) }, "promoter_info_terms")
                    PromoterRowItem(Icons.Rounded.Policy, "Privacy Policy", { onNavigateInfo(InfoPageType.PRIVACY) }, "promoter_info_privacy")
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError),
                    border = BorderStroke(1.dp, RoseError.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("promoter_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (showBusinessDialog) {
        var name by remember(promoterProfile?.businessName) { mutableStateOf(bizName) }
        var category by remember(promoterProfile?.businessCategory) { mutableStateOf(promoterProfile?.businessCategory ?: CampaignConstants.BUSINESS_CATEGORIES.first()) }
        var website by remember(promoterProfile?.websiteUrl) { mutableStateOf(promoterProfile?.websiteUrl ?: "") }
        var phone by remember(promoterProfile?.contactPhone) { mutableStateOf(promoterProfile?.contactPhone ?: "") }
        var bio by remember(promoterProfile?.bio) { mutableStateOf(promoterProfile?.bio ?: "") }

        AlertDialog(
            onDismissRequest = { if (!busy) showBusinessDialog = false },
            title = { Text("Edit Business Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        label = { Text("Business Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("biz_name_input")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CampaignConstants.BUSINESS_CATEGORIES.forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(
                        value = website,
                        onValueChange = { website = it.take(200) },
                        label = { Text("Website URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.take(15) },
                        label = { Text("Contact Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(300) },
                        label = { Text("Business Bio") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateBusinessProfile(name.trim(), category, website.trim(), phone.trim(), bio.trim()) {
                            showBusinessDialog = false
                        }
                    },
                    enabled = !busy && name.trim().length >= 2,
                    modifier = Modifier.testTag("biz_save_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showBusinessDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRoleDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!busy) showRoleDialog = false },
            title = { Text("Request Role Change") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Switch from Promoter to Earner. Your campaigns, wallet ledger, and transaction history will remain intact.")
                    if (hasPendingRoleRequest) {
                        Text(
                            "You already have a pending request awaiting administrator review.",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it.take(400) },
                            label = { Text("Reason for switching") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("promoter_role_reason_input")
                        )
                    }
                }
            },
            confirmButton = {
                if (!hasPendingRoleRequest) {
                    TextButton(
                        onClick = { onRequestRoleChange("earner", reason) { showRoleDialog = false } },
                        enabled = !busy && reason.trim().length >= 5,
                        modifier = Modifier.testTag("promoter_role_submit_button")
                    ) { Text("Submit Request") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showRoleDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PromoterRowItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
