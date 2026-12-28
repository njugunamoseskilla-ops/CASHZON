package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdWalletTransaction
import com.example.data.AdvertisingWallet
import com.example.data.CashZoneFormatters
import com.example.data.DepositRequest
import com.example.data.MpesaIntegrationConfig
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftViolet

@Composable
fun PromoterWalletScreen(
    adWallet: AdvertisingWallet?,
    depositRequests: List<DepositRequest>,
    transactions: List<AdWalletTransaction>,
    busy: Boolean,
    onSubmitDeposit: (phone: String, amountKes: Long, receiptCode: String, onDone: () -> Unit) -> Unit,
) {
    var phone by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var receiptCode by remember { mutableStateOf("") }

    val availableKes = adWallet?.availableBalanceKes ?: 0L
    val reservedKes = adWallet?.reservedBalanceKes ?: 0L
    val totalDepositedKes = adWallet?.totalDepositedKes ?: 0L
    val totalSpentKes = adWallet?.totalSpentKes ?: 0L
    val totalRefundedKes = adWallet?.totalRefundedKes ?: 0L

    val amountKes = amountText.toLongOrNull() ?: 0L
    val validDeposit = CashZoneFormatters.isValidKenyanPhone(phone) &&
        amountKes in MpesaIntegrationConfig.MIN_DEPOSIT_KES..MpesaIntegrationConfig.MAX_DEPOSIT_KES &&
        receiptCode.trim().length in 6..24

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Advertising Wallet", style = MaterialTheme.typography.displayMedium)
                Text(
                    "Separate from earner rewards • KES ledger",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Balance Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(listOf(MidnightNavy, DeepNavy, RoyalPurple))
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Available Ad Balance", style = MaterialTheme.typography.labelLarge, color = CrispWhite.copy(alpha = 0.82f))
                        }
                        Text(
                            CashZoneFormatters.formatKesInt(availableKes),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp),
                            color = CrispWhite
                        )
                        Text(
                            "Reserved in campaigns: ${CashZoneFormatters.formatKesInt(reservedKes)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = SoftViolet
                        )
                    }
                }
            }

            // Wallet Summary Tiles
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Deposited",
                        value = CashZoneFormatters.formatKesInt(totalDepositedKes),
                        icon = Icons.Rounded.Savings,
                        tint = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Total Spent",
                        value = CashZoneFormatters.formatKesInt(totalSpentKes),
                        icon = Icons.Rounded.Payments,
                        tint = RoyalPurple,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                StatTile(
                    label = "Total Refunded from Cancelled / Rejected Campaigns",
                    value = CashZoneFormatters.formatKesInt(totalRefundedKes),
                    icon = Icons.Rounded.Undo,
                    tint = AmberPending,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // M-Pesa Honest Integration Status Banner + Request Form
            item {
                SectionCard {
                    Text("Deposit Funds (M-Pesa)", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = AmberPending, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (MpesaIntegrationConfig.automatedStkPushEnabled) {
                                    "Live M-Pesa STK Push enabled."
                                } else {
                                    "Manual verification mode: automated Daraja STK Push requires deploying a server-side webhook with ${MpesaIntegrationConfig.requiredServerEnvKeys.joinToString(", ")}. Deposits submitted below are logged as Pending Verification and are only credited after real verification."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberPending
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.take(15) },
                            label = { Text("M-Pesa Phone Number (e.g. 0712345678)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth().testTag("deposit_phone_input")
                        )
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Amount (KES ${MpesaIntegrationConfig.MIN_DEPOSIT_KES} – ${MpesaIntegrationConfig.MAX_DEPOSIT_KES})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("deposit_amount_input")
                        )
                        OutlinedTextField(
                            value = receiptCode,
                            onValueChange = { receiptCode = it.uppercase().take(24) },
                            label = { Text("M-Pesa Confirmation / Receipt Code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("deposit_receipt_input")
                        )
                        Button(
                            onClick = {
                                onSubmitDeposit(phone.trim(), amountKes, receiptCode.trim()) {
                                    phone = ""
                                    amountText = ""
                                    receiptCode = ""
                                }
                            },
                            enabled = !busy && validDeposit,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("submit_deposit_request_button")
                        ) {
                            if (busy) {
                                CircularProgressIndicator(color = CrispWhite, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Log Deposit for Verification")
                        }
                    }
                }
            }

            // Deposit Requests History
            item {
                Text("Deposit Requests", style = MaterialTheme.typography.titleLarge)
            }
            if (depositRequests.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Payments,
                        title = "No deposits yet",
                        subtitle = "Submitted M-Pesa deposit verification requests will appear here."
                    )
                }
            } else {
                items(depositRequests, key = { it.id }) { req ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    CashZoneFormatters.formatKesInt(req.amountKes),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(req.status)
                            }
                            Text(
                                "M-Pesa • ${req.phoneNumber} • Ref: ${req.mpesaReceiptCode}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                CashZoneFormatters.formatTimestamp(req.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (req.adminNote.isNotBlank()) {
                                Text(
                                    "Note: ${req.adminNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Full Ad Wallet Transaction Ledger
            item {
                Text("Wallet Ledger", style = MaterialTheme.typography.titleLarge)
            }
            if (transactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "No transactions yet",
                        subtitle = "Deposits, reserves, spending, and refunds are logged here."
                    )
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    val isCredit = tx.amountKes >= 0L
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background((if (isCredit) EmeraldSuccess else RoseError).copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (isCredit) EmeraldSuccess else RoseError,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${tx.type} • ${CashZoneFormatters.formatTimestamp(tx.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${if (isCredit) "+" else ""}${CashZoneFormatters.formatKesInt(tx.amountKes)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (isCredit) EmeraldSuccess else RoseError,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(tx.status)
                            }
                        }
                    }
                }
            }
        }
    }
}
