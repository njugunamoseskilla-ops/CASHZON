package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AdCreditWallet
import com.example.data.AdCreditsConfig
import com.example.data.CashZoneFormatters
import com.example.data.DataRequest
import com.example.data.DataRequestConstants
import com.example.data.FraudSignal
import com.example.data.PlatformRevenueConstants
import com.example.data.PlatformRevenueEntry
import com.example.data.SupportConstants
import com.example.data.SupportTicket
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalPurple

internal fun LazyListScope.adminSupportTicketsSection(
    tickets: List<SupportTicket>,
    busy: Boolean,
    onSelectTicket: (SupportTicket) -> Unit,
) {
    if (tickets.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.SupportAgent,
                "No support tickets",
                "User inquiries, complaints, campaign disputes, and security reports appear here."
            )
        }
    } else {
        items(tickets, key = { it.id }) { t ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(t.subject, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${SupportConstants.labelForCategory(t.category)} • ${t.userDisplayName} (${t.userRole.ifBlank { "user" }})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    StatusPill(t.status)
                }
                Spacer(Modifier.height(6.dp))
                Text(t.message, style = MaterialTheme.typography.bodySmall)
                if (t.referenceId.isNotBlank()) {
                    Text(
                        "Ref: ${t.referenceId}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (t.adminResponse.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Text("Reply: ${t.adminResponse}", modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onSelectTicket(t) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Reply / Update Status") }
            }
        }
    }
}

internal fun LazyListScope.adminPlatformRevenueSection(
    entries: List<PlatformRevenueEntry>,
    busy: Boolean,
    onAddRevenueClick: () -> Unit,
) {
    val totalKes = entries.sumOf { it.amountKes }
    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Platform Revenue", CashZoneFormatters.formatKesInt(totalKes), Icons.Rounded.AccountBalance, EmeraldSuccess, Modifier.weight(1f))
            StatTile("Ledger Entries", entries.size.toString(), Icons.Rounded.AccountBalance, RoyalPurple, Modifier.weight(1f))
        }
    }
    item {
        Button(
            onClick = onAddRevenueClick,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_add_revenue_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Record Verified Revenue Entry")
        }
    }
    if (entries.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.AccountBalance,
                "No platform revenue entries",
                "Keep platform revenue strictly separate from earner balances and promoter advertising wallets."
            )
        }
    } else {
        items(entries, key = { it.id }) { e ->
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
                    Column(Modifier.weight(1f)) {
                        Text(PlatformRevenueConstants.labelFor(e.sourceType), style = MaterialTheme.typography.titleSmall)
                        Text(e.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${CashZoneFormatters.formatTimestamp(e.createdAt)} • Ref: ${e.referenceId.ifBlank { "n/a" }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        CashZoneFormatters.formatKesInt(e.amountKes),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

internal fun LazyListScope.adminAdCreditsSection(
    adCreditWallets: List<AdCreditWallet>,
) {
    val totalCredits = adCreditWallets.sumOf { it.totalCreditsEarned }
    val activeBalance = adCreditWallets.sumOf { it.creditsBalance }
    val todayKey = CashZoneFormatters.todayDateKey()
    val todayAdsTotal = adCreditWallets.sumOf { it.effectiveTodayAds(todayKey) }

    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Active Credits", CashZoneFormatters.formatPoints(activeBalance), Icons.Rounded.OndemandVideo, RoyalPurple, Modifier.weight(1f))
            StatTile("Issued Lifetime", CashZoneFormatters.formatPoints(totalCredits), Icons.Rounded.OndemandVideo, EmeraldSuccess, Modifier.weight(1f))
        }
    }
    item {
        SectionCard {
            Text("Ad Provider & Policy Status", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Limits: ${AdCreditsConfig.CREDITS_PER_AD} cr/ad • Max ${AdCreditsConfig.MAX_ADS_PER_DAY} ads/day • Max ${AdCreditsConfig.MAX_CREDITS_PER_DAY} cr/day • Ads today: $todayAdsTotal",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                AdCreditsConfig.POLICY_STATUS_BODY,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (adCreditWallets.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.OndemandVideo,
                "No AD CREDITS wallets initialized",
                "Separate non-withdrawable AD CREDITS wallets appear here once members open the app."
            )
        }
    } else {
        items(adCreditWallets, key = { it.userId }) { w ->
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
                    Column(Modifier.weight(1f)) {
                        Text("UID: ${w.userId.take(16)}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily))
                        Text(
                            "Today: ${w.effectiveTodayAds(todayKey)}/${AdCreditsConfig.MAX_ADS_PER_DAY} ads • Lifetime: ${w.totalCreditsEarned} cr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "${w.creditsBalance} cr",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = RoyalPurple,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

internal fun LazyListScope.adminComplianceSection(
    dataRequests: List<DataRequest>,
    busy: Boolean,
    onSelectRequest: (DataRequest) -> Unit,
) {
    item {
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Gavel, contentDescription = null, tint = AmberPending)
                Spacer(Modifier.width(8.dp))
                Text("Kenya DPA (2019) Compliance Queue", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Review account deletion, data access, and correction requests. Never delete immutable financial transaction or audit records.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (dataRequests.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.Shield,
                "No data rights requests",
                "Submitted deletion, access, and correction requests will appear here."
            )
        }
    } else {
        items(dataRequests, key = { it.id }) { req ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(DataRequestConstants.labelFor(req.requestType), style = MaterialTheme.typography.titleMedium)
                        Text(req.userEmail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    StatusPill(req.status)
                }
                Spacer(Modifier.height(6.dp))
                Text(req.details, style = MaterialTheme.typography.bodySmall)
                if (req.adminNote.isNotBlank()) {
                    Text("Note: ${req.adminNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onSelectRequest(req) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Review Request") }
            }
        }
    }
}

internal fun LazyListScope.adminFraudSignalsSection(signals: List<FraudSignal>) {
    item {
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = AmberPending)
                Spacer(Modifier.width(8.dp))
                Text("Read-Only Fraud & Abuse Signals", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Automated heuristic review flags shared payout destinations, duplicate M-Pesa receipt codes, referral spikes, repeated rejections, and open reports. No accounts are auto-suspended.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (signals.isEmpty()) {
        item {
            EmptyStateCard(
                Icons.Rounded.Shield,
                "No abuse signals detected",
                "All current accounts, referrals, and payment records show clean patterns."
            )
        }
    } else {
        items(signals, key = { it.id }) { sig ->
            val bg = if (sig.severity == "high") RoseContainer else AmberPending.copy(alpha = 0.12f)
            val fg = if (sig.severity == "high") RoseError else AmberPending
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(sig.category, style = MaterialTheme.typography.titleSmall, color = fg, fontWeight = FontWeight.Bold)
                        StatusPill(sig.severity)
                    }
                    Text(sig.summary, style = MaterialTheme.typography.bodySmall)
                    if (sig.involvedUids.isNotEmpty()) {
                        Text(
                            "UIDs: ${sig.involvedUids.take(4).joinToString(", ") { it.take(8) }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminTicketReplyDialog(
    ticket: SupportTicket,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (status: String, reply: String) -> Unit,
) {
    var status by remember(ticket.id) { mutableStateOf(if (ticket.status == "open") "in_progress" else ticket.status) }
    var reply by remember(ticket.id) { mutableStateOf(ticket.adminResponse) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Respond to Ticket") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ticket.subject, fontWeight = FontWeight.Bold)
                Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("open", "in_progress", "resolved", "closed").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it.take(1500) },
                    label = { Text("Administrator response") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, reply) }, enabled = !busy) { Text("Save Reply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun AdminDataRequestDialog(
    request: DataRequest,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (status: String, note: String) -> Unit,
) {
    var status by remember(request.id) { mutableStateOf(if (request.status == "pending") "in_review" else request.status) }
    var note by remember(request.id) { mutableStateOf(request.adminNote) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(DataRequestConstants.labelFor(request.requestType)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${request.userEmail} • ${request.userId.take(12)}", style = MaterialTheme.typography.labelMedium)
                Text(request.details, style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("pending", "in_review", "completed", "rejected").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(500) },
                    label = { Text("Compliance / action note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, note) }, enabled = !busy) { Text("Update") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun AdminAddRevenueDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (sourceType: String, amountKes: Long, refId: String, desc: String) -> Unit,
) {
    var source by remember { mutableStateOf("campaign_fee") }
    var amountText by remember { mutableStateOf("") }
    var refId by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    val amountKes = amountText.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Record Platform Revenue") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlatformRevenueConstants.SOURCE_TYPES.forEach { (key, label) ->
                        FilterChip(selected = source == key, onClick = { source = key }, label = { Text(label.take(16)) })
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Amount (KES)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = refId,
                    onValueChange = { refId = it.take(128) },
                    label = { Text("Reference / Receipt ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it.take(400) },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(source, amountKes, refId, desc) },
                enabled = !busy && amountKes > 0L && desc.trim().length >= 3
            ) { Text("Record Entry") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
