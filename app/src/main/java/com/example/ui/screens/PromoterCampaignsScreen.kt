package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AdvertisingWallet
import com.example.data.Campaign
import com.example.data.CampaignConstants
import com.example.data.CampaignSubmission
import com.example.data.CashZoneFormatters
import com.example.data.PromoterProfile
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalPurple

@Composable
fun PromoterCampaignsScreen(
    profile: UserProfile,
    promoterProfile: PromoterProfile?,
    adWallet: AdvertisingWallet?,
    campaigns: List<Campaign>,
    submissions: List<CampaignSubmission>,
    busy: Boolean,
    openComposerInitially: Boolean,
    onConsumedOpenComposer: () -> Unit,
    onSaveCampaign: (
        existingDraft: Campaign?,
        businessName: String,
        title: String,
        description: String,
        platform: String,
        campaignType: String,
        targetUrl: String,
        instructions: String,
        imageUrl: String,
        rewardPerParticipantKes: Long,
        requiredParticipants: Long,
        durationDays: Long,
        submitForApproval: Boolean,
        sponsoredDisclosureConfirmed: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onTogglePause: (Campaign) -> Unit,
    onCancelCampaign: (Campaign, () -> Unit) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf("all") }
    var showEditor by remember { mutableStateOf(false) }
    var editingCampaign by remember { mutableStateOf<Campaign?>(null) }
    var cancelTarget by remember { mutableStateOf<Campaign?>(null) }

    LaunchedEffect(openComposerInitially) {
        if (openComposerInitially) {
            editingCampaign = null
            showEditor = true
            onConsumedOpenComposer()
        }
    }

    val filterOptions = listOf(
        "all" to "All",
        "active" to "Active",
        "pending_approval" to "Pending",
        "draft" to "Drafts",
        "rejected" to "Rejected",
        "completed" to "Completed",
    )

    val filtered = campaigns.filter { c ->
        when (selectedFilter) {
            "all" -> true
            "active" -> c.status == "active" || c.status == "approved" || c.status == "paused"
            else -> c.status == selectedFilter
        }
    }

    val availableKes = adWallet?.availableBalanceKes ?: 0L

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("My Campaigns", style = MaterialTheme.typography.displayMedium)
                        Text(
                            "Ad Wallet Available: ${CashZoneFormatters.formatKesInt(availableKes)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(
                        onClick = { editingCampaign = null; showEditor = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("promoter_new_campaign_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filterOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("campaign_filter_$key")
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Campaign,
                        title = "No campaigns here yet",
                        subtitle = "Create a legitimate promotional campaign to reach verified CASHZONE earners.",
                        action = {
                            Button(
                                onClick = { editingCampaign = null; showEditor = true },
                                modifier = Modifier.height(48.dp)
                            ) { Text("Create Campaign") }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { c ->
                    val subsForCampaign = submissions.filter { it.campaignId == c.id }
                    val pendingSubs = subsForCampaign.count { it.status == "pending" }
                    val progress = if (c.requiredParticipants > 0) {
                        (c.approvedParticipantsCount.toFloat() / c.requiredParticipants.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${c.platform} • ${c.campaignType} • ${CashZoneFormatters.formatKesInt(c.rewardPerParticipantKes)} / earner",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusPill(c.status)
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            c.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )

                        if (c.status == "rejected" && c.rejectionReason.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(shape = RoundedCornerShape(10.dp), color = RoseContainer, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Rejection reason: ${c.rejectionReason}",
                                    modifier = Modifier.padding(10.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoseError
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                            color = RoyalPurple,
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${c.approvedParticipantsCount}/${c.requiredParticipants} approved • $pendingSubs pending",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)
                            )
                            Text(
                                "Budget: ${CashZoneFormatters.formatKesInt(c.totalBudgetKes)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (c.remainingBudgetKes > 0L && c.status != "draft") {
                            Text(
                                "Reserved remaining: ${CashZoneFormatters.formatKesInt(c.remainingBudgetKes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Action row based on status
                        val canEdit = c.status == "draft" || c.status == "rejected"
                        val canPauseToggle = c.status == "active" || c.status == "paused"
                        val canCancel = c.status == "draft" || c.status == "pending_approval" || c.status == "approved" || c.status == "active" || c.status == "paused"

                        if (canEdit || canPauseToggle || canCancel) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canEdit) {
                                    Button(
                                        onClick = { editingCampaign = c; showEditor = true },
                                        enabled = !busy,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (c.status == "rejected") "Revise" else "Edit")
                                    }
                                }
                                if (canPauseToggle) {
                                    OutlinedButton(
                                        onClick = { onTogglePause(c) },
                                        enabled = !busy,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(
                                            if (c.status == "active") Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (c.status == "active") "Pause" else "Resume")
                                    }
                                }
                                if (canCancel) {
                                    OutlinedButton(
                                        onClick = { cancelTarget = c },
                                        enabled = !busy,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError),
                                        border = BorderStroke(1.dp, RoseError.copy(alpha = 0.5f)),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        CampaignEditorDialog(
            existing = editingCampaign,
            defaultBusinessName = promoterProfile?.businessName?.ifBlank { profile.displayName } ?: profile.displayName,
            availableBalanceKes = availableKes,
            busy = busy,
            onDismiss = { if (!busy) showEditor = false },
            onSave = { businessName, title, desc, platform, type, targetUrl, instructions, imageUrl, reward, qty, days, submit, disclosed ->
                onSaveCampaign(
                    editingCampaign,
                    businessName,
                    title,
                    desc,
                    platform,
                    type,
                    targetUrl,
                    instructions,
                    imageUrl,
                    reward,
                    qty,
                    days,
                    submit,
                    disclosed,
                ) { showEditor = false }
            }
        )
    }

    cancelTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!busy) cancelTarget = null },
            title = { Text("Cancel Campaign?") },
            text = {
                Text(
                    if (target.remainingBudgetKes > 0L && target.status != "draft") {
                        "Cancelling \"${target.title}\" will immediately refund the unused reserved budget (${CashZoneFormatters.formatKesInt(target.remainingBudgetKes)}) back to your Advertising Wallet."
                    } else {
                        "Are you sure you want to cancel \"${target.title}\"?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = { onCancelCampaign(target) { cancelTarget = null } },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                    modifier = Modifier.testTag("confirm_cancel_campaign_button")
                ) { Text("Cancel Campaign") }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) { Text("Keep") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampaignEditorDialog(
    existing: Campaign?,
    defaultBusinessName: String,
    availableBalanceKes: Long,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        businessName: String,
        title: String,
        desc: String,
        platform: String,
        type: String,
        targetUrl: String,
        instructions: String,
        imageUrl: String,
        rewardKes: Long,
        participants: Long,
        durationDays: Long,
        submitForApproval: Boolean,
        sponsoredDisclosureConfirmed: Boolean,
    ) -> Unit,
) {
    var businessName by remember(existing?.id) { mutableStateOf(existing?.businessName?.ifBlank { defaultBusinessName } ?: defaultBusinessName) }
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var desc by remember(existing?.id) { mutableStateOf(existing?.description ?: "") }
    var platform by remember(existing?.id) { mutableStateOf(existing?.platform ?: CampaignConstants.PLATFORMS.first()) }
    var campaignType by remember(existing?.id) { mutableStateOf(existing?.campaignType ?: CampaignConstants.LEGITIMATE_CAMPAIGN_TYPES.first()) }
    var targetUrl by remember(existing?.id) { mutableStateOf(existing?.targetUrl ?: "https://") }
    var instructions by remember(existing?.id) { mutableStateOf(existing?.instructions ?: "") }
    var imageUrl by remember(existing?.id) { mutableStateOf(existing?.imageUrl ?: "") }
    var rewardText by remember(existing?.id) { mutableStateOf((existing?.rewardPerParticipantKes ?: 25L).toString()) }
    var qtyText by remember(existing?.id) { mutableStateOf((existing?.requiredParticipants ?: 20L).toString()) }
    var daysText by remember(existing?.id) { mutableStateOf((existing?.durationDays ?: 7L).toString()) }
    var disclosureConfirmed by remember(existing?.id) { mutableStateOf(existing?.sponsoredDisclosureConfirmed ?: false) }

    val rewardKes = rewardText.toLongOrNull() ?: 0L
    val qty = qtyText.toLongOrNull() ?: 0L
    val days = (daysText.toLongOrNull() ?: 7L).coerceIn(1L, 90L)
    val totalBudgetKes = rewardKes * qty
    val hasEnoughBalance = totalBudgetKes in 1L..availableBalanceKes
    val urlOk = CashZoneFormatters.isSafeWebUrl(targetUrl)
    val imageOk = imageUrl.isBlank() || CashZoneFormatters.isSafeWebUrl(imageUrl)
    val basicValid = businessName.trim().length >= 2 &&
        title.trim().length >= 4 &&
        desc.trim().length >= 10 &&
        instructions.trim().length >= 5 &&
        urlOk && imageOk &&
        rewardKes >= 5L && qty >= 1L &&
        disclosureConfirmed

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Campaign" else "Edit Campaign") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it.take(80) },
                    label = { Text("Business / Brand Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_business_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Campaign Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_title_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it.take(500) },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_desc_input")
                )

                Text("Platform", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CampaignConstants.PLATFORMS.forEach { p ->
                        FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p) })
                    }
                }

                Text("Approved Campaign Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CampaignConstants.LEGITIMATE_CAMPAIGN_TYPES.forEach { t ->
                        FilterChip(selected = campaignType == t, onClick = { campaignType = t }, label = { Text(t) })
                    }
                }

                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it.take(300) },
                    label = { Text("Target HTTPS Link") },
                    singleLine = true,
                    isError = targetUrl.isNotBlank() && !urlOk,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_url_input")
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it.take(500) },
                    label = { Text("Instructions & Proof Required") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_instructions_input")
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it.take(300) },
                    label = { Text("Cover Image URL (optional)") },
                    singleLine = true,
                    isError = !imageOk,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rewardText,
                        onValueChange = { rewardText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("KES / Earner") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("campaign_reward_input")
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Participants") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("campaign_qty_input")
                    )
                }
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Duration (days, 1-90)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = disclosureConfirmed,
                        onCheckedChange = { disclosureConfirmed = it },
                        modifier = Modifier.testTag("campaign_disclosure_checkbox")
                    )
                    Text(
                        "I confirm this is legitimate sponsored promotion (NO fake followers, likes, views, or comments) and will display as Sponsored.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasEnoughBalance || totalBudgetKes == 0L) MaterialTheme.colorScheme.primaryContainer else RoseContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Total Budget: ${CashZoneFormatters.formatKesInt(totalBudgetKes)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (hasEnoughBalance || totalBudgetKes == 0L) MaterialTheme.colorScheme.primary else RoseError,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (hasEnoughBalance) {
                                "Available balance: ${CashZoneFormatters.formatKesInt(availableBalanceKes)}. Budget will be reserved on submit."
                            } else {
                                "Available balance: ${CashZoneFormatters.formatKesInt(availableBalanceKes)}. Deposit more KES to submit, or save as Draft."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasEnoughBalance || totalBudgetKes == 0L) MaterialTheme.colorScheme.onPrimaryContainer else RoseError
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        businessName.trim(),
                        title.trim(),
                        desc.trim(),
                        platform,
                        campaignType,
                        targetUrl.trim(),
                        instructions.trim(),
                        imageUrl.trim(),
                        rewardKes,
                        qty,
                        days,
                        true,
                        disclosureConfirmed
                    )
                },
                enabled = !busy && basicValid && hasEnoughBalance,
                modifier = Modifier.testTag("campaign_submit_approval_button")
            ) { Text("Submit") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        onSave(
                            businessName.trim(),
                            title.trim(),
                            desc.trim(),
                            platform,
                            campaignType,
                            targetUrl.trim(),
                            instructions.trim(),
                            imageUrl.trim(),
                            rewardKes,
                            qty,
                            days,
                            false,
                            disclosureConfirmed
                        )
                    },
                    enabled = !busy && basicValid,
                    modifier = Modifier.testTag("campaign_save_draft_button")
                ) { Text("Draft") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
