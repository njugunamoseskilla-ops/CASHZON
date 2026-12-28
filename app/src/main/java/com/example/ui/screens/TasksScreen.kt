package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.Campaign
import com.example.data.CampaignConstants
import com.example.data.CampaignSubmission
import com.example.data.CashZoneFormatters
import com.example.data.RewardTask
import com.example.data.TaskSubmission
import com.example.data.UserProfile
import com.example.ui.components.AdBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    profile: UserProfile,
    settings: AppSettings,
    campaigns: List<Campaign>,
    campaignSubmissions: List<CampaignSubmission>,
    tasks: List<RewardTask>,
    submissions: List<TaskSubmission>,
    busy: Boolean,
    remoteAdsEnabled: Boolean = false,
    onSubmitCampaignProof: (Campaign, String, String, () -> Unit) -> Unit,
    onReportCampaign: (Campaign, String, () -> Unit) -> Unit,
    onSubmitProof: (RewardTask, String, String, () -> Unit) -> Unit,
    onOpenDispute: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Campaigns, 1 = Tasks, 2 = Submissions
    var selectedPlatform by remember { mutableStateOf("All") }
    var selectedCategory by remember { mutableStateOf("All") }
    var activeTaskForSheet by remember { mutableStateOf<RewardTask?>(null) }
    var activeCampaignForSheet by remember { mutableStateOf<Campaign?>(null) }
    var reportCampaignTarget by remember { mutableStateOf<Campaign?>(null) }

    val filteredCampaigns = remember(campaigns, selectedPlatform) {
        if (selectedPlatform == "All") campaigns else campaigns.filter { it.platform == selectedPlatform }
    }
    val filteredTasks = remember(tasks, selectedCategory) {
        if (selectedCategory == "All") tasks else tasks.filter { it.category == selectedCategory }
    }
    val submittedCampaignIds = remember(campaignSubmissions) {
        campaignSubmissions.map { it.campaignId }.toSet()
    }
    val submittedTaskIds = remember(submissions) {
        submissions.filter { it.status != "rejected" }.map { it.taskId }.toSet()
    }
    val totalSubmissions = campaignSubmissions.size + submissions.size

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("Marketplace", style = MaterialTheme.typography.displayMedium)
                    Text(
                        "Join approved promotional campaigns or complete platform tasks. Rewards are credited after manual verification.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Campaigns (${campaigns.size})", maxLines = 1) },
                        modifier = Modifier.testTag("tasks_tab_campaigns")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Tasks (${tasks.size})", maxLines = 1) },
                        modifier = Modifier.testTag("tasks_tab_available")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Proofs ($totalSubmissions)", maxLines = 1) },
                        modifier = Modifier.testTag("tasks_tab_submissions")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (listOf("All") + CampaignConstants.PLATFORMS).forEach { plat ->
                                FilterChip(
                                    selected = selectedPlatform == plat,
                                    onClick = { selectedPlatform = plat },
                                    label = { Text(plat) },
                                    modifier = Modifier.testTag("campaign_filter_${plat.lowercase()}")
                                )
                            }
                        }
                    }
                    if (filteredCampaigns.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Campaign,
                                title = "No active campaigns right now",
                                subtitle = "Approved business promotional campaigns will appear here as soon as administrators verify them."
                            )
                        }
                    } else {
                        items(filteredCampaigns, key = { it.id }) { camp ->
                            val rewardPoints = camp.rewardPerParticipantKes * settings.pointsPerKes.coerceAtLeast(1L)
                            val alreadySubmitted = camp.id in submittedCampaignIds
                            val isOwnCampaign = camp.promoterUid == profile.userId
                            PromotionalCampaignCard(
                                campaign = camp,
                                rewardPoints = rewardPoints,
                                alreadySubmitted = alreadySubmitted,
                                isOwnCampaign = isOwnCampaign,
                                onOpenLink = {
                                    if (CashZoneFormatters.isSafeWebUrl(camp.targetUrl)) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(camp.targetUrl)))
                                        }
                                    }
                                },
                                onParticipate = { activeCampaignForSheet = camp },
                                onReport = { reportCampaignTarget = camp },
                                onDispute = { onOpenDispute(camp.id) },
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "Instagram", "TikTok", "YouTube", "Website", "Other").forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) },
                                    modifier = Modifier.testTag("task_filter_${cat.lowercase()}")
                                )
                            }
                        }
                    }
                    if (filteredTasks.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.TaskAlt,
                                title = "No platform tasks available",
                                subtitle = "Check back soon — administrators publish new tasks regularly."
                            )
                        }
                    } else {
                        items(filteredTasks, key = { it.id }) { task ->
                            TaskMarketplaceCard(
                                task = task,
                                alreadySubmitted = task.id in submittedTaskIds,
                                isFull = task.completionsCount >= task.maxCompletions,
                                onOpenLink = {
                                    if (CashZoneFormatters.isSafeWebUrl(task.targetUrl)) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(task.targetUrl)))
                                        }
                                    }
                                },
                                onSubmitClick = { activeTaskForSheet = task }
                            )
                        }
                    }
                }
                else -> {
                    if (campaignSubmissions.isEmpty() && submissions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.AssignmentTurnedIn,
                                title = "No submissions yet",
                                subtitle = "Participate in an approved campaign or task to track your verification status here."
                            )
                        }
                    } else {
                        if (campaignSubmissions.isNotEmpty()) {
                            item { Text("Campaign Proofs", style = MaterialTheme.typography.titleMedium) }
                            items(campaignSubmissions, key = { "cs_${it.id}" }) { cs ->
                                CampaignSubmissionCard(cs)
                            }
                        }
                        if (submissions.isNotEmpty()) {
                            item { Text("Task Proofs", style = MaterialTheme.typography.titleMedium) }
                            items(submissions, key = { "ts_${it.id}" }) { sub ->
                                SubmissionHistoryCard(sub)
                            }
                        }
                    }
                }
            }

            item {
                AdBanner(
                    remoteAdsEnabled = remoteAdsEnabled,
                    placementTag = "tasks_banner",
                )
            }
        }
    }

    // Campaign participation bottom sheet
    activeCampaignForSheet?.let { camp ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val rewardPts = camp.rewardPerParticipantKes * settings.pointsPerKes.coerceAtLeast(1L)
        var proofText by remember(camp.id) { mutableStateOf("") }
        var proofUrl by remember(camp.id) { mutableStateOf("") }
        var localError by remember(camp.id) { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { if (!busy) activeCampaignForSheet = null },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(camp.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${camp.businessName} • ${camp.platform} • ${camp.campaignType}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Instructions", style = MaterialTheme.typography.labelLarge)
                        Text(camp.instructions, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Reward: ${CashZoneFormatters.formatKesInt(camp.rewardPerParticipantKes)} ($rewardPts pts) • ${camp.remainingSlots} slots left",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                OutlinedTextField(
                    value = proofText,
                    onValueChange = { proofText = it; localError = null },
                    label = { Text("Evidence / participation summary") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_proof_text_input")
                )
                OutlinedTextField(
                    value = proofUrl,
                    onValueChange = { proofUrl = it; localError = null },
                    label = { Text("Optional proof link (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_proof_url_input")
                )
                if (localError != null) {
                    Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        when {
                            proofText.trim().length < 3 -> localError = "Enter at least 3 characters of proof."
                            proofUrl.isNotBlank() && !CashZoneFormatters.isSafeWebUrl(proofUrl) ->
                                localError = "Optional URL must begin with https:// or http://."
                            else -> onSubmitCampaignProof(camp, proofText, proofUrl) {
                                activeCampaignForSheet = null
                                selectedTab = 2
                            }
                        }
                    },
                    enabled = !busy && profile.activeAccount,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("campaign_submit_proof_button")
                ) {
                    Text(if (busy) "Submitting…" else "Submit Campaign Proof")
                }
            }
        }
    }

    // Legacy task proof sheet
    activeTaskForSheet?.let { sheetTask ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var proofText by remember(sheetTask.id) { mutableStateOf("") }
        var proofUrl by remember(sheetTask.id) { mutableStateOf("") }
        var localError by remember(sheetTask.id) { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { if (!busy) activeTaskForSheet = null },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Submit Task Proof", style = MaterialTheme.typography.headlineSmall)
                Text("${sheetTask.title} • +${sheetTask.rewardPoints} pts", color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = proofText,
                    onValueChange = { proofText = it; localError = null },
                    label = { Text("Completion proof") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("task_proof_text_input")
                )
                OutlinedTextField(
                    value = proofUrl,
                    onValueChange = { proofUrl = it; localError = null },
                    label = { Text("Optional proof URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_proof_url_input")
                )
                if (localError != null) Text(localError!!, color = MaterialTheme.colorScheme.error)
                Button(
                    onClick = {
                        when {
                            proofText.trim().length < 3 -> localError = "Enter at least 3 characters of proof."
                            proofUrl.isNotBlank() && !CashZoneFormatters.isSafeWebUrl(proofUrl) ->
                                localError = "URL must begin with https:// or http://."
                            else -> onSubmitProof(sheetTask, proofText, proofUrl) {
                                activeTaskForSheet = null
                                selectedTab = 2
                            }
                        }
                    },
                    enabled = !busy && profile.activeAccount,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("task_submit_proof_button")
                ) { Text(if (busy) "Submitting…" else "Submit for Manual Review") }
            }
        }
    }

    // Report campaign dialog
    reportCampaignTarget?.let { camp ->
        var reason by remember(camp.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!busy) reportCampaignTarget = null },
            title = { Text("Report Campaign") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Report \"${camp.title}\" if it violates policy or requests misleading actions.")
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(600) },
                        label = { Text("Reason") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("report_campaign_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onReportCampaign(camp, reason) { reportCampaignTarget = null } },
                    enabled = !busy && reason.trim().length >= 5
                ) { Text("Send Report") }
            },
            dismissButton = {
                TextButton(onClick = { reportCampaignTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PromotionalCampaignCard(
    campaign: Campaign,
    rewardPoints: Long,
    alreadySubmitted: Boolean,
    isOwnCampaign: Boolean,
    onOpenLink: () -> Unit,
    onParticipate: () -> Unit,
    onReport: () -> Unit,
    onDispute: () -> Unit = {},
) {
    val isFull = campaign.remainingSlots <= 0L
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            "SPONSORED",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text(
                        "${campaign.businessName} • ${campaign.platform}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    campaign.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(campaign.campaignType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        CashZoneFormatters.formatKesInt(campaign.rewardPerParticipantKes),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text("+$rewardPoints pts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(campaign.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${campaign.remainingSlots} of ${campaign.requiredParticipants} slots remaining",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDispute, modifier = Modifier.testTag("campaign_dispute_${campaign.id}")) {
                    Text("Dispute", style = MaterialTheme.typography.labelSmall)
                }
                StatusPill(campaign.status)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (CashZoneFormatters.isSafeWebUrl(campaign.targetUrl)) {
                OutlinedButton(
                    onClick = onOpenLink,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open")
                }
            }
            Button(
                onClick = onParticipate,
                enabled = !alreadySubmitted && !isFull && !isOwnCampaign,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("campaign_join_${campaign.id}")
            ) {
                Text(
                    when {
                        isOwnCampaign -> "Your Campaign"
                        alreadySubmitted -> "Submitted"
                        isFull -> "Full"
                        else -> "Participate"
                    }
                )
            }
            IconButton(onClick = onReport, modifier = Modifier.testTag("campaign_report_${campaign.id}")) {
                Icon(Icons.Rounded.Flag, contentDescription = "Report campaign", tint = RoseError, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun CampaignSubmissionCard(sub: CampaignSubmission) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(sub.campaignTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                StatusPill(sub.status)
            }
            Text(
                "${sub.businessName} • ${sub.platform} • ${CashZoneFormatters.formatKesInt(sub.rewardKes)} (+${sub.rewardPoints} pts)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Proof: ${sub.proofText}", style = MaterialTheme.typography.bodySmall)
            if (sub.adminNote.isNotBlank()) {
                Text("Reviewer note: ${sub.adminNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun TaskMarketplaceCard(
    task: RewardTask,
    alreadySubmitted: Boolean,
    isFull: Boolean,
    onOpenLink: () -> Unit,
    onSubmitClick: () -> Unit,
) {
    val icon = when (task.category) {
        "Instagram" -> Icons.Rounded.PhotoCamera
        "TikTok" -> Icons.Rounded.MusicNote
        "YouTube" -> Icons.Rounded.PlayCircle
        "Website" -> Icons.Rounded.Language
        else -> Icons.Rounded.Stars
    }
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(RoyalPurple.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = task.category, tint = RoyalPurple, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(task.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(task.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    "+${task.rewardPoints} pts",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Text("${task.completionsCount} / ${task.maxCompletions} completed", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (CashZoneFormatters.isSafeWebUrl(task.targetUrl)) {
                OutlinedButton(onClick = onOpenLink, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Link")
                }
            }
            Button(
                onClick = onSubmitClick,
                enabled = !alreadySubmitted && !isFull,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text(when { alreadySubmitted -> "Submitted"; isFull -> "Full"; else -> "Submit Proof" })
            }
        }
    }
}

@Composable
private fun SubmissionHistoryCard(sub: TaskSubmission) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(sub.taskTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp))
                StatusPill(sub.status)
            }
            Text("${sub.taskCategory} • +${sub.rewardPoints} pts • ${CashZoneFormatters.formatTimestamp(sub.createdAt)}", style = MaterialTheme.typography.labelSmall)
            Text("Proof: ${sub.proofText}", style = MaterialTheme.typography.bodySmall)
            if (sub.adminNote.isNotBlank()) {
                Text("Admin note: ${sub.adminNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
