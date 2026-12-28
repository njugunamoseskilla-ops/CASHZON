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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.AppSettings
import com.example.data.CashZoneFormatters
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.example.ui.components.BalanceHeroCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    profile: UserProfile,
    settings: AppSettings,
    transactions: List<WalletTransaction>,
    withdrawals: List<WithdrawalRequest>,
    busy: Boolean,
    onRequestWithdrawal: (method: String, detail: String, amountKes: Long, onSuccess: () -> Unit) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showWithdrawSheet by remember { mutableStateOf(false) }

    val todayKey = CashZoneFormatters.todayDateKey()
    val todayEarned = if (profile.dailyEarnedDate == todayKey) profile.todayEarnedPoints else 0L
    val availableKes = CashZoneFormatters.pointsToKes(profile.pointsBalance, settings.pointsPerKes)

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
                    Text("Wallet", style = MaterialTheme.typography.displayMedium)
                    Text(
                        "Real-time cloud ledger synced with Firestore. Min withdrawal: ${CashZoneFormatters.formatKesInt(settings.minWithdrawalKes)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                BalanceHeroCard(
                    pointsBalance = profile.pointsBalance,
                    pointsPerKes = settings.pointsPerKes,
                    pendingPoints = profile.pendingPoints,
                    todayEarned = todayEarned,
                    totalEarned = profile.totalEarnedPoints,
                )
            }

            item {
                Button(
                    onClick = { showWithdrawSheet = true },
                    enabled = !busy && profile.activeAccount,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("wallet_request_withdrawal_button")
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Request Withdrawal (M-Pesa / PayPal)")
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Payouts are NOT sent automatically. M-Pesa Daraja B2C webhooks are not yet live and PayPal uses a manual administrator payout process (NOT the automated PayPal Payouts API). Requests reserve points until paid manually.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Transactions (${transactions.size})") },
                        modifier = Modifier.testTag("wallet_tab_transactions")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Withdrawals (${withdrawals.size})") },
                        modifier = Modifier.testTag("wallet_tab_withdrawals")
                    )
                }
            }

            if (selectedTab == 0) {
                if (transactions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "No transactions yet",
                            subtitle = "Every reward, hold, refund, and payout adjustment is logged here with a unique ID."
                        )
                    }
                } else {
                    items(transactions, key = { it.id }) { tx ->
                        Column {
                            TransactionRowCard(tx)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "TX ID: ${tx.id.take(12)} • Ref: ${tx.referenceId.take(14)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            } else {
                if (withdrawals.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "No withdrawal requests",
                            subtitle = "Once you reach ${CashZoneFormatters.formatKesInt(settings.minWithdrawalKes)}, submit a payout request above."
                        )
                    }
                } else {
                    items(withdrawals, key = { it.id }) { wd ->
                        WithdrawalHistoryCard(wd)
                    }
                }
            }
        }
    }

    if (showWithdrawSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var method by remember { mutableStateOf("mpesa") }
        var detail by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        val enteredKes = amountText.toLongOrNull() ?: 0L
        val neededPoints = enteredKes * settings.pointsPerKes.coerceAtLeast(1L)

        ModalBottomSheet(
            onDismissRequest = { if (!busy) showWithdrawSheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("New Withdrawal Request", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Available: ${CashZoneFormatters.formatKes(availableKes)} (${CashZoneFormatters.formatPoints(profile.pointsBalance)} pts) • Min: ${CashZoneFormatters.formatKesInt(settings.minWithdrawalKes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = method == "mpesa",
                        onClick = { method = "mpesa"; error = null },
                        label = { Text("M-Pesa") },
                        leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("withdraw_method_mpesa")
                    )
                    FilterChip(
                        selected = method == "paypal",
                        onClick = { method = "paypal"; error = null },
                        label = { Text("PayPal (Manual)") },
                        leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("withdraw_method_paypal")
                    )
                }

                Text(
                    if (method == "mpesa") {
                        "M-Pesa: Manual administrator payout verification (Safaricom Daraja B2C automation pending deployment)."
                    } else {
                        "PayPal: Manual administrator payout only — CASHZONE does not connect to an automated PayPal Payouts API."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it; error = null },
                    label = { Text(if (method == "mpesa") "M-Pesa phone number" else "PayPal email address") },
                    placeholder = { Text(if (method == "mpesa") "e.g., 0712345678" else "you@example.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (method == "mpesa") KeyboardType.Phone else KeyboardType.Email
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_detail_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(7); error = null },
                    label = { Text("Amount in KES (whole shillings)") },
                    placeholder = { Text("Minimum ${settings.minWithdrawalKes}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input")
                )

                if (enteredKes > 0L) {
                    Text(
                        "Points to reserve: ${CashZoneFormatters.formatPoints(neededPoints)} pts (${settings.pointsPerKes} pts = KES 1)",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = if (neededPoints <= profile.pointsBalance) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }

                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                Button(
                    onClick = {
                        when {
                            enteredKes < settings.minWithdrawalKes ->
                                error = "Minimum withdrawal is ${CashZoneFormatters.formatKesInt(settings.minWithdrawalKes)}."
                            neededPoints > profile.pointsBalance ->
                                error = "Insufficient points balance for this request."
                            method == "mpesa" && detail.filter { it.isDigit() }.length < 9 ->
                                error = "Enter a valid M-Pesa phone number."
                            method == "paypal" && !detail.contains("@") ->
                                error = "Enter a valid PayPal email address."
                            else -> onRequestWithdrawal(method, detail, enteredKes) {
                                showWithdrawSheet = false
                                selectedTab = 1
                            }
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("withdraw_submit_button")
                ) {
                    Text(if (busy) "Submitting…" else "Submit Withdrawal Request")
                }
            }
        }
    }
}

@Composable
fun WithdrawalHistoryCard(wd: WithdrawalRequest, modifier: Modifier = Modifier) {
    val methodLabel = if (wd.method == "mpesa") "M-Pesa" else "PayPal"
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${CashZoneFormatters.formatKesInt(wd.amountKes)} • $methodLabel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(wd.status)
            }
            Text(
                "${CashZoneFormatters.formatPoints(wd.amountPoints)} pts • To: ${wd.paymentDetail}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Requested: ${CashZoneFormatters.formatTimestamp(wd.createdAt)} • ID: ${wd.id.take(10)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (wd.adminNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Admin note: ${wd.adminNote}",
                        modifier = Modifier.padding(8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
