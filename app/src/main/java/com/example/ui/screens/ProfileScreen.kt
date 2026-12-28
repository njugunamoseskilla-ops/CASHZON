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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.SwapHoriz
import com.example.data.CashZoneFormatters
import com.example.data.RoleChangeRequest
import com.example.data.UserProfile
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalPurple

@Composable
fun ProfileScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    unreadNotifications: Int,
    roleRequests: List<RoleChangeRequest>,
    busy: Boolean,
    onUpdateDisplayName: (String, () -> Unit) -> Unit,
    onRequestRoleChange: (String, String, () -> Unit) -> Unit,
    onNavigateReferrals: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateInfo: (InfoPageType) -> Unit,
    onNavigateSupport: () -> Unit = {},
    onNavigatePrivacy: () -> Unit = {},
    onNavigateAdmin: () -> Unit,
    onSignOut: () -> Unit,
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showRoleDialog by remember { mutableStateOf(false) }
    val hasPendingRoleRequest = roleRequests.any { it.status == "pending" }
    val oppositeRole = if (profile.accountRole == "promoter") "earner" else "promoter"

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Profile & Settings", style = MaterialTheme.typography.displayMedium)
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
                                Text(
                                    profile.displayName.take(2).uppercase().ifBlank { "CZ" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.displayName.ifBlank { "Member" }, style = MaterialTheme.typography.titleLarge)
                                Text(profile.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(profile.accountStatus)
                                    if (profile.hasSelectedRole) {
                                        StatusPill(profile.accountRole)
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("profile_edit_name_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit display name", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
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
                            Text(
                                "Joined: ${CashZoneFormatters.formatDateOnly(profile.createdAt)} • Invite Code: ${profile.referralCode}",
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
                            .testTag("profile_admin_dashboard_button"),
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
                                Text("Manage users, tasks, payouts, rates & audit logs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f))
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            item {
                Text("Account", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileRowItem(
                        icon = Icons.Rounded.Notifications,
                        title = if (unreadNotifications > 0) "Notifications ($unreadNotifications unread)" else "Notifications",
                        onClick = onNavigateNotifications,
                        tag = "profile_notifications_item"
                    )
                    ProfileRowItem(
                        icon = Icons.Rounded.GroupAdd,
                        title = "Referral Program (${profile.referralCode})",
                        onClick = onNavigateReferrals,
                        tag = "profile_referrals_item"
                    )
                    if (profile.hasSelectedRole) {
                        ProfileRowItem(
                            icon = Icons.Rounded.SwapHoriz,
                            title = if (hasPendingRoleRequest) {
                                "Role Switch Request (Pending)"
                            } else {
                                "Request Switch to ${oppositeRole.replaceFirstChar { it.uppercase() }}"
                            },
                            onClick = { showRoleDialog = true },
                            tag = "profile_role_switch_item"
                        )
                    }
                }
            }

            item {
                Text("Support & Privacy", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileRowItem(Icons.Rounded.SupportAgent, "Support Centre & Disputes", onNavigateSupport, "profile_support_item")
                    ProfileRowItem(Icons.Rounded.Shield, "Privacy & Data Rights", onNavigatePrivacy, "profile_privacy_rights_item")
                    ProfileRowItem(Icons.Rounded.Info, "About CASHZONE", { onNavigateInfo(InfoPageType.ABOUT) }, "info_about_item")
                    ProfileRowItem(Icons.AutoMirrored.Rounded.HelpOutline, "How It Works", { onNavigateInfo(InfoPageType.HOW_IT_WORKS) }, "info_how_item")
                    ProfileRowItem(Icons.Rounded.Quiz, "Frequently Asked Questions", { onNavigateInfo(InfoPageType.FAQ) }, "info_faq_item")
                    ProfileRowItem(Icons.Rounded.Description, "Terms & Conditions", { onNavigateInfo(InfoPageType.TERMS) }, "info_terms_item")
                    ProfileRowItem(Icons.Rounded.Policy, "Privacy Policy", { onNavigateInfo(InfoPageType.PRIVACY) }, "info_privacy_item")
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
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(profile.displayName) }
        AlertDialog(
            onDismissRequest = { if (!busy) showEditDialog = false },
            title = { Text("Edit Display Name") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(80) },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_dialog_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateDisplayName(nameInput) { showEditDialog = false }
                    },
                    enabled = !busy && nameInput.trim().isNotEmpty(),
                    modifier = Modifier.testTag("profile_name_dialog_save")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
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
                    Text(
                        "Switch from ${profile.accountRole.replaceFirstChar { it.uppercase() }} to ${oppositeRole.replaceFirstChar { it.uppercase() }}. Your transaction history and wallet records will be preserved."
                    )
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
                            modifier = Modifier.fillMaxWidth().testTag("role_change_reason_input")
                        )
                    }
                }
            },
            confirmButton = {
                if (!hasPendingRoleRequest) {
                    TextButton(
                        onClick = { onRequestRoleChange(oppositeRole, reason) { showRoleDialog = false } },
                        enabled = !busy && reason.trim().length >= 5,
                        modifier = Modifier.testTag("role_change_submit_button")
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
private fun ProfileRowItem(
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
