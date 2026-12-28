package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.AdvertisingWallet
import com.example.data.Announcement
import com.example.data.AppSettings
import com.example.data.AuditLog
import com.example.data.Campaign
import com.example.data.CampaignReport
import com.example.data.CampaignSubmission
import com.example.data.CashZoneFormatters
import com.example.data.DataRequest
import com.example.data.DepositRequest
import com.example.data.FraudSignalDetector
import com.example.data.PlatformRevenueEntry
import com.example.data.ReferralRecord
import com.example.data.RewardTask
import com.example.data.RoleChangeRequest
import com.example.data.SupportTicket
import com.example.data.TaskSubmission
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    settings: AppSettings,
    users: List<UserProfile>,
    tasks: List<RewardTask>,
    submissions: List<TaskSubmission>,
    withdrawals: List<WithdrawalRequest>,
    referrals: List<ReferralRecord>,
    announcements: List<Announcement>,
    auditLogs: List<AuditLog>,
    campaigns: List<Campaign>,
    campaignSubmissions: List<CampaignSubmission>,
    depositRequests: List<DepositRequest>,
    adWallets: List<AdvertisingWallet>,
    reports: List<CampaignReport>,
    roleRequests: List<RoleChangeRequest>,
    supportTickets: List<SupportTicket> = emptyList(),
    dataRequests: List<DataRequest> = emptyList(),
    revenueEntries: List<PlatformRevenueEntry> = emptyList(),
    adCreditWallets: List<AdCreditWallet> = emptyList(),
    busy: Boolean,
    onBack: () -> Unit,
    onInitializeStarterCatalog: () -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit,
    onAdjustPoints: (UserProfile, Long, String, () -> Unit) -> Unit,
    onSaveTask: (RewardTask?, String, String, String, Long, String, Long, Boolean, () -> Unit) -> Unit,
    onDeleteTask: (RewardTask) -> Unit,
    onReviewSubmission: (TaskSubmission, Boolean, String, () -> Unit) -> Unit,
    onReviewReferral: (ReferralRecord, Boolean) -> Unit,
    onUpdateWithdrawal: (WithdrawalRequest, String, String, () -> Unit) -> Unit,
    onCreateAnnouncement: (String, String, String, Boolean, () -> Unit) -> Unit,
    onDeleteAnnouncement: (Announcement) -> Unit,
    onReviewDeposit: (DepositRequest, Boolean, String, () -> Unit) -> Unit,
    onReviewCampaign: (Campaign, String, String, () -> Unit) -> Unit,
    onReviewCampaignSubmission: (CampaignSubmission, Boolean, String, () -> Unit) -> Unit,
    onReviewRoleChange: (RoleChangeRequest, Boolean, String, () -> Unit) -> Unit,
    onReviewReport: (CampaignReport, String, String, () -> Unit) -> Unit,
    onRespondToTicket: (SupportTicket, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onReviewDataRequest: (DataRequest, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onRecordRevenue: (String, Long, String, String, () -> Unit) -> Unit = { _, _, _, _, _ -> },
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Overview", "Users", "Campaigns", "Ad Proofs", "Deposits",
        "Reports", "Tasks", "Proofs", "Payouts", "Referrals", "Settings", "Logs",
        "Support", "Revenue", "Ad Credits", "Compliance", "Fraud"
    )
    val fraudSignals = remember(users, withdrawals, depositRequests, referrals, reports, submissions, campaignSubmissions) {
        FraudSignalDetector.analyze(
            users = users,
            withdrawals = withdrawals,
            deposits = depositRequests,
            referrals = referrals,
            reports = reports,
            submissions = submissions,
            campaignSubmissions = campaignSubmissions,
        )
    }

    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<RewardTask?>(null) }
    var adjustTarget by remember { mutableStateOf<UserProfile?>(null) }
    var reviewSubTarget by remember { mutableStateOf<TaskSubmission?>(null) }
    var withdrawalTarget by remember { mutableStateOf<WithdrawalRequest?>(null) }
    var campaignTarget by remember { mutableStateOf<Campaign?>(null) }
    var campaignSubTarget by remember { mutableStateOf<CampaignSubmission?>(null) }
    var depositTarget by remember { mutableStateOf<DepositRequest?>(null) }
    var roleReqTarget by remember { mutableStateOf<RoleChangeRequest?>(null) }
    var reportTarget by remember { mutableStateOf<CampaignReport?>(null) }
    var ticketTarget by remember { mutableStateOf<SupportTicket?>(null) }
    var dataReqTarget by remember { mutableStateOf<DataRequest?>(null) }
    var showRevenueDialog by remember { mutableStateOf(false) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var userSearch by remember { mutableStateOf("") }
    var userRoleFilter by remember { mutableStateOf("all") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Console") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        text = { Text(label) },
                        modifier = Modifier.testTag("admin_tab_${label.lowercase()}")
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (tab) {
                        // OVERVIEW
                        0 -> {
                            val earnerCount = users.count { it.accountRole == "earner" }
                            val promoterCount = users.count { it.accountRole == "promoter" }
                            val totalPointsIssued = users.sumOf { it.totalEarnedPoints }
                            val pendingWdCount = withdrawals.count { it.status == "pending" }
                            val pendingWdKes = withdrawals.filter { it.status == "pending" || it.status == "approved" }.sumOf { it.amountKes }
                            val paidWdKes = withdrawals.filter { it.status == "paid" }.sumOf { it.amountKes }
                            val pendingProofs = submissions.count { it.status == "pending" } + campaignSubmissions.count { it.status == "pending" }
                            val pendingCampaigns = campaigns.count { it.status == "pending_approval" }
                            val pendingDeposits = depositRequests.count { it.status == "pending_verification" }
                            val openReports = reports.count { it.status == "pending" }
                            val pendingRoles = roleRequests.count { it.status == "pending" }
                            val totalAdBalance = adWallets.sumOf { it.availableBalanceKes + it.reservedBalanceKes }
                            val totalDepositsKes = adWallets.sumOf { it.totalDepositedKes }
                            val totalAdSpendKes = adWallets.sumOf { it.totalSpentKes }

                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatTile("Earners / Promoters", "$earnerCount / $promoterCount", Icons.Rounded.Group, RoyalPurple, Modifier.weight(1f))
                                    StatTile("Active Accounts", users.count { it.activeAccount }.toString(), Icons.Rounded.Security, EmeraldSuccess, Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatTile("Ad Wallets (Total)", CashZoneFormatters.formatKesInt(totalAdBalance), Icons.Rounded.AccountBalanceWallet, RoyalPurple, Modifier.weight(1f))
                                    StatTile("Promoter Deposits", CashZoneFormatters.formatKesInt(totalDepositsKes), Icons.Rounded.AccountBalanceWallet, EmeraldSuccess, Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatTile("Total Ad Spend", CashZoneFormatters.formatKesInt(totalAdSpendKes), Icons.Rounded.Campaign, RoyalPurple, Modifier.weight(1f))
                                    StatTile("Points Issued", CashZoneFormatters.formatPoints(totalPointsIssued), Icons.Rounded.TaskAlt, EmeraldSuccess, Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatTile("Pending Reviews", "${pendingCampaigns} ads • ${pendingProofs} proofs", Icons.Rounded.History, AmberPending, Modifier.weight(1f))
                                    StatTile("Deposits / Roles", "$pendingDeposits dep • $pendingRoles role • $openReports rep", Icons.Rounded.History, AmberPending, Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatTile("Pending Payouts", "$pendingWdCount (${CashZoneFormatters.formatKesInt(pendingWdKes)})", Icons.Rounded.AccountBalanceWallet, AmberPending, Modifier.weight(1f))
                                    StatTile("Paid Out", CashZoneFormatters.formatKesInt(paidWdKes), Icons.Rounded.AccountBalanceWallet, EmeraldSuccess, Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatTile("Platform Revenue", CashZoneFormatters.formatKesInt(revenueEntries.sumOf { it.amountKes }), Icons.Rounded.AccountBalanceWallet, EmeraldSuccess, Modifier.weight(1f))
                                    StatTile("Tickets / Fraud", "${supportTickets.count { it.status == "open" }} open • ${fraudSignals.size} flags", Icons.Rounded.Security, AmberPending, Modifier.weight(1f))
                                }
                            }
                            item {
                                SectionCard {
                                    Text("Starter Catalog Setup", style = MaterialTheme.typography.titleLarge)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Initialize default reward rates, 4 social media tasks, and a launch announcement in Cloud Firestore.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = onInitializeStarterCatalog,
                                        enabled = !busy,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_init_catalog_button")
                                    ) {
                                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Initialize Starter Catalog")
                                    }
                                }
                            }
                        }

                        // USERS
                        1 -> {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = userSearch,
                                        onValueChange = { userSearch = it },
                                        label = { Text("Search users by name, email or code") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_user_search_input")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("all" to "All", "earner" to "Earners", "promoter" to "Promoters").forEach { (k, label) ->
                                            FilterChip(
                                                selected = userRoleFilter == k,
                                                onClick = { userRoleFilter = k },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }
                            val filtered = users.filter {
                                val roleOk = userRoleFilter == "all" || it.accountRole == userRoleFilter
                                val q = userSearch.trim().lowercase()
                                roleOk && (q.isEmpty() || it.displayName.lowercase().contains(q) ||
                                    it.email.lowercase().contains(q) || it.referralCode.lowercase().contains(q))
                            }
                            items(filtered, key = { it.userId.ifBlank { it.id } }) { u ->
                                SectionCard {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(u.displayName, style = MaterialTheme.typography.titleMedium)
                                            Text(u.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                "Bal: ${CashZoneFormatters.formatPoints(u.pointsBalance)} pts • Pending: ${u.pendingPoints} • Code: ${u.referralCode}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            StatusPill(u.accountStatus)
                                            if (u.accountRole.isNotBlank()) StatusPill(u.accountRole)
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onToggleUserStatus(u) },
                                            enabled = !busy,
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text(if (u.activeAccount) "Suspend" else "Activate")
                                        }
                                        Button(
                                            onClick = { adjustTarget = u },
                                            enabled = !busy,
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Adjust Pts")
                                        }
                                    }
                                }
                            }
                        }

                        // CAMPAIGNS
                        2 -> adminCampaignsSection(
                            campaigns = campaigns,
                            busy = busy,
                            onSelectReview = { campaignTarget = it }
                        )

                        // AD PROOFS
                        3 -> adminCampaignProofsSection(
                            submissions = campaignSubmissions,
                            busy = busy,
                            onSelectReview = { campaignSubTarget = it }
                        )

                        // DEPOSITS
                        4 -> adminDepositsSection(
                            deposits = depositRequests,
                            busy = busy,
                            onSelectReview = { depositTarget = it }
                        )

                        // REPORTS & ROLES
                        5 -> adminReportsAndRolesSection(
                            reports = reports,
                            roleRequests = roleRequests,
                            busy = busy,
                            onSelectReport = { reportTarget = it },
                            onSelectRoleRequest = { roleReqTarget = it }
                        )

                        // TASKS
                        6 -> {
                            item {
                                Button(
                                    onClick = { editingTask = null; showTaskDialog = true },
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_add_task_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Create New Task")
                                }
                            }
                            if (tasks.isEmpty()) {
                                item { EmptyStateCard(Icons.Rounded.TaskAlt, "No tasks yet", "Create a task or run Initialize Starter Catalog.") }
                            } else {
                                items(tasks, key = { it.id }) { t ->
                                    SectionCard {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(t.title, style = MaterialTheme.typography.titleMedium)
                                                Text("${t.category} • +${t.rewardPoints} pts • ${t.completionsCount}/${t.maxCompletions}", style = MaterialTheme.typography.labelSmall)
                                            }
                                            StatusPill(if (t.active) "active" else "suspended")
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                            IconButton(onClick = { editingTask = t; showTaskDialog = true }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit task")
                                            }
                                            IconButton(onClick = { onDeleteTask(t) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = RoseError)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // PROOFS
                        7 -> {
                            if (submissions.isEmpty()) {
                                item { EmptyStateCard(Icons.Rounded.TaskAlt, "No submissions", "User task proofs will appear here for review.") }
                            } else {
                                items(submissions, key = { it.id }) { sub ->
                                    SectionCard {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(sub.taskTitle, style = MaterialTheme.typography.titleMedium)
                                                Text("By ${sub.userDisplayName} • +${sub.rewardPoints} pts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            StatusPill(sub.status)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text("Proof: ${sub.proofText}", style = MaterialTheme.typography.bodyMedium)
                                        if (!sub.proofUrl.isNullOrBlank()) {
                                            Text("Link: ${sub.proofUrl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (sub.status == "pending") {
                                            Spacer(Modifier.height(10.dp))
                                            Button(
                                                onClick = { reviewSubTarget = sub },
                                                enabled = !busy,
                                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                            ) { Text("Review & Approve / Reject") }
                                        }
                                    }
                                }
                            }
                        }

                        // PAYOUTS
                        8 -> {
                            if (withdrawals.isEmpty()) {
                                item { EmptyStateCard(Icons.Rounded.AccountBalanceWallet, "No withdrawals", "User payout requests will appear here.") }
                            } else {
                                items(withdrawals, key = { it.id }) { wd ->
                                    SectionCard {
                                        WithdrawalHistoryCard(wd)
                                        if (wd.status == "pending" || wd.status == "approved") {
                                            Spacer(Modifier.height(10.dp))
                                            Button(
                                                onClick = { withdrawalTarget = wd },
                                                enabled = !busy,
                                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                            ) { Text("Manage Payout Status") }
                                        }
                                    }
                                }
                            }
                        }

                        // REFERRALS
                        9 -> {
                            if (referrals.isEmpty()) {
                                item { EmptyStateCard(Icons.Rounded.Group, "No referrals", "Linked user referrals will appear here for fraud review.") }
                            } else {
                                items(referrals, key = { it.id }) { ref ->
                                    SectionCard {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text("${ref.referredName} via ${ref.referrerCode}", style = MaterialTheme.typography.titleMedium)
                                                Text("Bonus: +${ref.bonusPoints} pts", style = MaterialTheme.typography.labelSmall)
                                            }
                                            StatusPill(ref.status)
                                        }
                                        if (ref.status == "pending") {
                                            Spacer(Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = { onReviewReferral(ref, false) },
                                                    enabled = !busy,
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) { Text("Reject") }
                                                Button(
                                                    onClick = { onReviewReferral(ref, true) },
                                                    enabled = !busy,
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) { Text("Approve") }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // SETTINGS & ANNOUNCEMENTS
                        10 -> {
                            item {
                                AdminSettingsEditorCard(
                                    current = settings,
                                    busy = busy,
                                    onSave = onSaveSettings
                                )
                            }
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Announcements", style = MaterialTheme.typography.titleLarge)
                                    TextButton(onClick = { showAnnouncementDialog = true }) { Text("+ New") }
                                }
                            }
                            items(announcements, key = { it.id }) { a ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(a.title, style = MaterialTheme.typography.titleMedium)
                                            Text(a.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onDeleteAnnouncement(a) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete announcement", tint = RoseError)
                                        }
                                    }
                                }
                            }
                        }

                        // AUDIT LOGS
                        11 -> {
                            if (auditLogs.isEmpty()) {
                                item { EmptyStateCard(Icons.Rounded.Security, "No audit events", "Sensitive admin actions are recorded here permanently.") }
                            } else {
                                items(auditLogs, key = { it.id }) { log ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(log.action, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.primary)
                                            Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                                            Text("${log.adminEmail} • ${CashZoneFormatters.formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }

                        // v3 Tabs
                        12 -> adminSupportTicketsSection(supportTickets, busy) { ticketTarget = it }
                        13 -> adminPlatformRevenueSection(revenueEntries, busy) { showRevenueDialog = true }
                        14 -> adminAdCreditsSection(adCreditWallets)
                        15 -> adminComplianceSection(dataRequests, busy) { dataReqTarget = it }
                        16 -> adminFraudSignalsSection(fraudSignals)
                    }
                }
            }
        }
    }

    // ---- Dialogs ----
    if (showTaskDialog) {
        AdminTaskDialog(
            existing = editingTask,
            busy = busy,
            onDismiss = { showTaskDialog = false },
            onSave = { title, desc, cat, reward, url, max, active ->
                onSaveTask(editingTask, title, desc, cat, reward, url, max, active) { showTaskDialog = false }
            }
        )
    }

    adjustTarget?.let { target ->
        var deltaText by remember(target.userId) { mutableStateOf("") }
        var reason by remember(target.userId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!busy) adjustTarget = null },
            title = { Text("Adjust Points: ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current balance: ${target.pointsBalance} pts")
                    OutlinedTextField(
                        value = deltaText,
                        onValueChange = { deltaText = it },
                        label = { Text("Delta (+50 or -50)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val delta = deltaText.trim().toLongOrNull() ?: 0L
                        if (delta != 0L) onAdjustPoints(target, delta, reason) { adjustTarget = null }
                    },
                    enabled = !busy
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { adjustTarget = null }) { Text("Cancel") } }
        )
    }

    reviewSubTarget?.let { sub ->
        var note by remember(sub.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!busy) reviewSubTarget = null },
            title = { Text("Review Proof") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${sub.taskTitle} (+${sub.rewardPoints} pts)", fontWeight = FontWeight.Bold)
                    Text("Proof: ${sub.proofText}")
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Admin note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onReviewSubmission(sub, true, note) { reviewSubTarget = null } }, enabled = !busy) {
                    Text("Approve")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { onReviewSubmission(sub, false, note) { reviewSubTarget = null } },
                    enabled = !busy,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError)
                ) { Text("Reject") }
            }
        )
    }

    withdrawalTarget?.let { wd ->
        var note by remember(wd.id) { mutableStateOf(wd.adminNote) }
        AlertDialog(
            onDismissRequest = { if (!busy) withdrawalTarget = null },
            title = { Text("Manage ${CashZoneFormatters.formatKesInt(wd.amountKes)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${wd.userDisplayName} • ${wd.method.uppercase()} • ${wd.paymentDetail}")
                    Text("Only mark Paid after sending the real payment externally.")
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Reference / Admin note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (wd.status == "pending") {
                        TextButton(onClick = { onUpdateWithdrawal(wd, "approved", note) { withdrawalTarget = null } }, enabled = !busy) {
                            Text("Approve")
                        }
                    }
                    Button(onClick = { onUpdateWithdrawal(wd, "paid", note) { withdrawalTarget = null } }, enabled = !busy) {
                        Text("Mark Paid")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onUpdateWithdrawal(wd, "rejected", note) { withdrawalTarget = null } },
                    enabled = !busy,
                    colors = ButtonDefaults.textButtonColors(contentColor = RoseError)
                ) { Text("Reject & Refund") }
            }
        )
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf("info") }
        AlertDialog(
            onDismissRequest = { if (!busy) showAnnouncementDialog = false },
            title = { Text("New Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("info", "promo", "alert").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onCreateAnnouncement(title, message, priority, true) { showAnnouncementDialog = false } }, enabled = !busy) {
                    Text("Publish")
                }
            },
            dismissButton = { TextButton(onClick = { showAnnouncementDialog = false }) { Text("Cancel") } }
        )
    }

    campaignTarget?.let { c ->
        AdminCampaignReviewDialog(
            campaign = c,
            busy = busy,
            onDismiss = { campaignTarget = null },
            onReview = { st, note -> onReviewCampaign(c, st, note) { campaignTarget = null } }
        )
    }

    campaignSubTarget?.let { sub ->
        AdminCampaignProofDialog(
            submission = sub,
            busy = busy,
            onDismiss = { campaignSubTarget = null },
            onReview = { ok, note -> onReviewCampaignSubmission(sub, ok, note) { campaignSubTarget = null } }
        )
    }

    depositTarget?.let { dep ->
        AdminDepositReviewDialog(
            deposit = dep,
            busy = busy,
            onDismiss = { depositTarget = null },
            onReview = { ok, note -> onReviewDeposit(dep, ok, note) { depositTarget = null } }
        )
    }

    roleReqTarget?.let { req ->
        AdminRoleRequestDialog(
            request = req,
            busy = busy,
            onDismiss = { roleReqTarget = null },
            onReview = { ok, note -> onReviewRoleChange(req, ok, note) { roleReqTarget = null } }
        )
    }

    reportTarget?.let { rep ->
        AdminReportReviewDialog(
            report = rep,
            busy = busy,
            onDismiss = { reportTarget = null },
            onReview = { st, note -> onReviewReport(rep, st, note) { reportTarget = null } }
        )
    }

    ticketTarget?.let { t ->
        AdminTicketReplyDialog(
            ticket = t,
            busy = busy,
            onDismiss = { ticketTarget = null },
            onSave = { st, reply -> onRespondToTicket(t, st, reply) { ticketTarget = null } }
        )
    }

    dataReqTarget?.let { req ->
        AdminDataRequestDialog(
            request = req,
            busy = busy,
            onDismiss = { dataReqTarget = null },
            onSave = { st, note -> onReviewDataRequest(req, st, note) { dataReqTarget = null } }
        )
    }

    if (showRevenueDialog) {
        AdminAddRevenueDialog(
            busy = busy,
            onDismiss = { showRevenueDialog = false },
            onSave = { src, amt, ref, desc -> onRecordRevenue(src, amt, ref, desc) { showRevenueDialog = false } }
        )
    }
}

@Composable
private fun AdminSettingsEditorCard(
    current: AppSettings,
    busy: Boolean,
    onSave: (AppSettings) -> Unit,
) {
    var rate by remember(current.pointsPerKes) { mutableStateOf(current.pointsPerKes.toString()) }
    var checkIn by remember(current.dailyCheckInPoints) { mutableStateOf(current.dailyCheckInPoints.toString()) }
    var streak by remember(current.streakBonusPoints) { mutableStateOf(current.streakBonusPoints.toString()) }
    var adPts by remember(current.adRewardPoints) { mutableStateOf(current.adRewardPoints.toString()) }
    var adLimit by remember(current.dailyAdLimit) { mutableStateOf(current.dailyAdLimit.toString()) }
    var refPts by remember(current.referralBonusPoints) { mutableStateOf(current.referralBonusPoints.toString()) }
    var minWd by remember(current.minWithdrawalKes) { mutableStateOf(current.minWithdrawalKes.toString()) }
    var dailyLimit by remember(current.dailyEarningLimitPoints) { mutableStateOf(current.dailyEarningLimitPoints.toString()) }
    var announcement by remember(current.appAnnouncement) { mutableStateOf(current.appAnnouncement) }

    SectionCard {
        Text("Platform Rates & Limits", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Pts / 1 KES", rate, { rate = it }, Modifier.weight(1f))
                NumField("Min Wd (KES)", minWd, { minWd = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Check-In Pts", checkIn, { checkIn = it }, Modifier.weight(1f))
                NumField("Streak Bonus", streak, { streak = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Referral Bonus", refPts, { refPts = it }, Modifier.weight(1f))
                NumField("Daily Limit", dailyLimit, { dailyLimit = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Ad Reward Pts", adPts, { adPts = it }, Modifier.weight(1f))
                NumField("Ad Limit / Day", adLimit, { adLimit = it }, Modifier.weight(1f))
            }
            OutlinedTextField(
                value = announcement,
                onValueChange = { announcement = it.take(500) },
                label = { Text("Global Banner Message") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSave(
                        AppSettings(
                            pointsPerKes = rate.toLongOrNull() ?: 10L,
                            dailyCheckInPoints = checkIn.toLongOrNull() ?: 50L,
                            streakBonusPoints = streak.toLongOrNull() ?: 10L,
                            adRewardPoints = adPts.toLongOrNull() ?: 20L,
                            dailyAdLimit = adLimit.toLongOrNull() ?: 5L,
                            adsEnabled = false,
                            referralBonusPoints = refPts.toLongOrNull() ?: 150L,
                            minWithdrawalKes = minWd.toLongOrNull() ?: 100L,
                            dailyEarningLimitPoints = dailyLimit.toLongOrNull() ?: 2000L,
                            appAnnouncement = announcement,
                        )
                    )
                },
                enabled = !busy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_settings_button")
            ) {
                Text("Save Configuration")
            }
        }
    }
}

@Composable
private fun NumField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter { ch -> ch.isDigit() }) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

@Composable
private fun AdminTaskDialog(
    existing: RewardTask?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String, Long, Boolean) -> Unit,
) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var desc by remember(existing?.id) { mutableStateOf(existing?.description ?: "") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "Instagram") }
    var reward by remember(existing?.id) { mutableStateOf((existing?.rewardPoints ?: 100L).toString()) }
    var url by remember(existing?.id) { mutableStateOf(existing?.targetUrl ?: "https://") }
    var max by remember(existing?.id) { mutableStateOf((existing?.maxCompletions ?: 200L).toString()) }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (existing == null) "Create Task" else "Edit Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Instagram", "TikTok", "YouTube").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Website", "Other").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Reward Pts", reward, { reward = it }, Modifier.weight(1f))
                    NumField("Max Claims", max, { max = it }, Modifier.weight(1f))
                }
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Target URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, desc, category, reward.toLongOrNull() ?: 50L, url, max.toLongOrNull() ?: 100L, active) },
                enabled = !busy
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
