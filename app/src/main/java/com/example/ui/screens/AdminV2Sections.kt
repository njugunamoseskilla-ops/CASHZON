package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Campaign
import com.example.data.CampaignReport
import com.example.data.CampaignSubmission
import com.example.data.CashZoneFormatters
import com.example.data.DepositRequest
import com.example.data.RoleChangeRequest
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError

internal fun LazyListScope.adminCampaignsSection(
    campaigns: List<Campaign>,
    busy: Boolean,
    onSelectReview: (Campaign) -> Unit,
) {
    if (campaigns.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.Campaign,
                "No promoter campaigns",
                "Promoter campaigns submitted for approval will appear here."
            )
        }
    } else {
        items(campaigns, key = { it.id }) { c ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(c.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${c.businessName} • ${c.platform} • ${c.campaignType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(c.status)
                }
                Spacer(Modifier.height(6.dp))
                Text(c.description, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Reward: ${CashZoneFormatters.formatKesInt(c.rewardPerParticipantKes)} × ${c.requiredParticipants} = ${CashZoneFormatters.formatKesInt(c.totalBudgetKes)} (Left: ${CashZoneFormatters.formatKesInt(c.remainingBudgetKes)})",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                if (c.targetUrl.isNotBlank()) {
                    Text(c.targetUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (c.rejectionReason.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = RoseContainer, modifier = Modifier.fillMaxWidth()) {
                        Text("Rejected: ${c.rejectionReason}", modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall, color = RoseError)
                    }
                }
                val actionable = c.status == "pending_approval" || c.status == "approved" || c.status == "active" || c.status == "paused"
                if (actionable) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onSelectReview(c) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text(if (c.status == "pending_approval") "Review & Approve / Reject" else "Manage Campaign") }
                }
            }
        }
    }
}

internal fun LazyListScope.adminCampaignProofsSection(
    submissions: List<CampaignSubmission>,
    busy: Boolean,
    onSelectReview: (CampaignSubmission) -> Unit,
) {
    if (submissions.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.TaskAlt,
                "No campaign proofs",
                "Earner submissions for promotional campaigns will appear here."
            )
        }
    } else {
        items(submissions, key = { it.id }) { sub ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(sub.campaignTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${sub.earnerDisplayName} • ${CashZoneFormatters.formatKesInt(sub.rewardKes)} (+${sub.rewardPoints} pts)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(sub.status)
                }
                Spacer(Modifier.height(6.dp))
                Text("Proof: ${sub.proofText}", style = MaterialTheme.typography.bodyMedium)
                if (!sub.proofUrl.isNullOrBlank()) {
                    Text("URL: ${sub.proofUrl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                if (sub.status == "pending") {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onSelectReview(sub) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Verify & Credit Earner") }
                }
            }
        }
    }
}

internal fun LazyListScope.adminDepositsSection(
    deposits: List<DepositRequest>,
    busy: Boolean,
    onSelectReview: (DepositRequest) -> Unit,
) {
    if (deposits.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.Payments,
                "No deposit requests",
                "Promoter M-Pesa deposit verification requests will appear here."
            )
        }
    } else {
        items(deposits, key = { it.id }) { d ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            CashZoneFormatters.formatKesInt(d.amountKes),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${d.userDisplayName} • ${d.phoneNumber} • Ref: ${d.mpesaReceiptCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(d.status)
                }
                Text(
                    CashZoneFormatters.formatTimestamp(d.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (d.adminNote.isNotBlank()) {
                    Text("Note: ${d.adminNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                if (d.status == "pending_verification") {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onSelectReview(d) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Verify & Credit Ad Wallet") }
                }
            }
        }
    }
}

internal fun LazyListScope.adminReportsAndRolesSection(
    reports: List<CampaignReport>,
    roleRequests: List<RoleChangeRequest>,
    busy: Boolean,
    onSelectReport: (CampaignReport) -> Unit,
    onSelectRoleRequest: (RoleChangeRequest) -> Unit,
) {
    item {
        Text("Role Switch Requests (${roleRequests.count { it.status == "pending" }} pending)", style = MaterialTheme.typography.titleLarge)
    }
    if (roleRequests.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.SwapHoriz,
                "No role requests",
                "User requests to switch between Earner and Promoter appear here."
            )
        }
    } else {
        items(roleRequests, key = { it.id }) { req ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(req.userDisplayName, style = MaterialTheme.typography.titleMedium)
                        StatusPill(req.status)
                    }
                    Text(
                        "${req.currentRole.uppercase()} → ${req.requestedRole.uppercase()}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Reason: ${req.reason}", style = MaterialTheme.typography.bodySmall)
                    if (req.status == "pending") {
                        Button(
                            onClick = { onSelectRoleRequest(req) },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Approve / Reject Role Switch") }
                    }
                }
            }
        }
    }

    item {
        Spacer(Modifier.height(6.dp))
        Text("Campaign Reports (${reports.count { it.status == "pending" }} open)", style = MaterialTheme.typography.titleLarge)
    }
    if (reports.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.Flag,
                "No campaign reports",
                "Reports filed by earners against suspicious campaigns appear here."
            )
        }
    } else {
        items(reports, key = { it.id }) { rep ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(rep.campaignTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(rep.status)
                    }
                    Text("Reason: ${rep.reason}", style = MaterialTheme.typography.bodySmall)
                    if (rep.status == "pending") {
                        OutlinedButton(
                            onClick = { onSelectReport(rep) },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Resolve / Dismiss Report") }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminCampaignReviewDialog(
    campaign: Campaign,
    busy: Boolean,
    onDismiss: () -> Unit,
    onReview: (status: String, note: String) -> Unit,
) {
    var note by remember(campaign.id) { mutableStateOf(campaign.adminNote) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Manage Campaign") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(campaign.title, fontWeight = FontWeight.Bold)
                Text("${campaign.businessName} • Budget ${CashZoneFormatters.formatKesInt(campaign.totalBudgetKes)} (Left: ${CashZoneFormatters.formatKesInt(campaign.remainingBudgetKes)})")
                Text("Rejecting or cancelling automatically refunds unused reserved funds to the promoter's advertising wallet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Admin note / rejection reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (campaign.status == "pending_approval") {
                    Button(onClick = { onReview("active", note) }, enabled = !busy) { Text("Approve & Live") }
                } else if (campaign.status == "paused") {
                    Button(onClick = { onReview("active", note) }, enabled = !busy) { Text("Resume") }
                } else {
                    Button(onClick = { onReview("paused", note) }, enabled = !busy) { Text("Pause") }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        val action = if (campaign.status == "pending_approval") "rejected" else "cancelled"
                        onReview(action, note.ifBlank { "Did not meet campaign guidelines." })
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.textButtonColors(contentColor = RoseError)
                ) { Text(if (campaign.status == "pending_approval") "Reject" else "Cancel") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
internal fun AdminCampaignProofDialog(
    submission: CampaignSubmission,
    busy: Boolean,
    onDismiss: () -> Unit,
    onReview: (approve: Boolean, note: String) -> Unit,
) {
    var note by remember(submission.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Verify Campaign Proof") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${submission.campaignTitle} • +${submission.rewardPoints} pts (${CashZoneFormatters.formatKesInt(submission.rewardKes)})", fontWeight = FontWeight.Bold)
                Text("Earner: ${submission.earnerDisplayName}")
                Text("Proof: ${submission.proofText}")
                if (!submission.proofUrl.isNullOrBlank()) {
                    Text("Link: ${submission.proofUrl}", color = MaterialTheme.colorScheme.primary)
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Admin note (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onReview(true, note) }, enabled = !busy) { Text("Approve") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onReview(false, note) },
                enabled = !busy,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError)
            ) { Text("Reject") }
        }
    )
}

@Composable
internal fun AdminDepositReviewDialog(
    deposit: DepositRequest,
    busy: Boolean,
    onDismiss: () -> Unit,
    onReview: (verify: Boolean, note: String) -> Unit,
) {
    var note by remember(deposit.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Verify M-Pesa Deposit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${CashZoneFormatters.formatKesInt(deposit.amountKes)} from ${deposit.userDisplayName}", fontWeight = FontWeight.Bold)
                Text("Phone: ${deposit.phoneNumber}\nReceipt: ${deposit.mpesaReceiptCode}")
                Text(
                    "Only click Verify after confirming this exact receipt code in your real M-Pesa statement.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Verification / rejection note") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onReview(true, note) }, enabled = !busy) { Text("Verify & Credit") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onReview(false, note) },
                enabled = !busy,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError)
            ) { Text("Reject") }
        }
    )
}

@Composable
internal fun AdminRoleRequestDialog(
    request: RoleChangeRequest,
    busy: Boolean,
    onDismiss: () -> Unit,
    onReview: (approve: Boolean, note: String) -> Unit,
) {
    var note by remember(request.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Role Change Request") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${request.userDisplayName}: ${request.currentRole} → ${request.requestedRole}", fontWeight = FontWeight.Bold)
                Text("Reason: ${request.reason}")
                Text("All transaction history and financial records will be preserved.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Admin note (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onReview(true, note) }, enabled = !busy) { Text("Approve Switch") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onReview(false, note) },
                enabled = !busy,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError)
            ) { Text("Reject") }
        }
    )
}

@Composable
internal fun AdminReportReviewDialog(
    report: CampaignReport,
    busy: Boolean,
    onDismiss: () -> Unit,
    onReview: (status: String, note: String) -> Unit,
) {
    var note by remember(report.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Review Campaign Report") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(report.campaignTitle, fontWeight = FontWeight.Bold)
                Text("Reason: ${report.reason}")
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Resolution note") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onReview("resolved", note) }, enabled = !busy) { Text("Mark Resolved") }
        },
        dismissButton = {
            TextButton(onClick = { onReview("dismissed", note) }, enabled = !busy) { Text("Dismiss") }
        }
    )
}
