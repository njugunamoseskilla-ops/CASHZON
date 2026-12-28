package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.SectionCard

enum class InfoPageType(val title: String) {
    ABOUT("About CASHZONE"),
    HOW_IT_WORKS("How It Works"),
    FAQ("Frequently Asked Questions"),
    TERMS("Terms & Conditions"),
    PRIVACY("Privacy Policy"),
}

private data class InfoBlock(val heading: String, val body: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoPagesScreen(
    page: InfoPageType,
    onBack: () -> Unit,
) {
    val blocks = when (page) {
        InfoPageType.ABOUT -> listOf(
            InfoBlock(
                "Our Mission",
                "CASHZONE is a transparent two-sided earning and legitimate promotional marketplace designed for Kenya and supported international users. Balances are tracked in Kenyan Shillings (KES)."
            ),
            InfoBlock(
                "Built for Transparency",
                "Every withdrawable Earner balance, separate non-cash AD CREDITS ledger, Promoter advertising wallet, reserved campaign budget, refund, and platform revenue record is stored in Firebase Cloud Firestore with strict role-based security rules and immutable audit logs."
            ),
            InfoBlock(
                "Honest Integration Status",
                "CASHZONE does not simulate instant M-Pesa STK Push settlements, automated PayPal Payouts API transfers, or fake rewarded ad views. Deposits and payouts require manual verification until live server-side webhooks and approvals are connected."
            ),
        )
        InfoPageType.HOW_IT_WORKS -> listOf(
            InfoBlock("1. Sign In & Choose Role", "Sign in with Google and select Earner or Promoter. You can request a role switch later without losing your financial history."),
            InfoBlock("2. Daily Check-In (EAT)", "Earners claim daily check-in rewards once per Kenya calendar day (Africa/Nairobi) with streak bonuses protected by database rules."),
            InfoBlock("3. Legitimate Sponsored Campaigns", "Promoters fund real business promotions (videos, product feedback, sponsored content, website visits). No artificial followers, likes, or fake engagement are allowed. Every campaign carries a Sponsored disclosure."),
            InfoBlock("4. Separate AD CREDITS", "AD CREDITS (max 5 ads / 50 credits per day) are strictly non-transferable, non-withdrawable, and cannot convert into cash."),
            InfoBlock("5. Manual Withdrawals", "Once you meet the minimum KES threshold, submit an M-Pesa or PayPal withdrawal request. Both methods are currently reviewed and paid manually by an administrator."),
        )
        InfoPageType.FAQ -> listOf(
            InfoBlock("Are AD CREDITS withdrawable?", "No. AD CREDITS are strictly non-transferable, non-withdrawable, and non-cash-convertible. They are separated from your KES cash wallet."),
            InfoBlock("Is PayPal withdrawal automatic?", "No. PayPal payouts are processed manually by an administrator — there is currently no automated PayPal Payouts API integration."),
            InfoBlock("Is M-Pesa STK Push / B2C automatic?", "Not yet. Live Safaricom Daraja credentials and HTTPS callback servers are required before automating deposits or payouts. All requests stay Pending Verification until manually confirmed."),
            InfoBlock("Why are rewarded video ads paused?", "Third-party ad SDKs (such as Google AdMob) are excluded to preserve Google Play Creator Program compliance. No simulated ad credits are awarded."),
            InfoBlock("How do I dispute a campaign or payment?", "Open Profile → Support Centre to submit a Payment Complaint, Withdrawal Complaint, Campaign Dispute, or Account Security ticket tracked in real time."),
        )
        InfoPageType.TERMS -> listOf(
            InfoBlock("Account Integrity & Prohibited Conduct", "One personal account per user. Fake proof submissions, duplicate receipt codes, self-referrals, and artificial engagement manipulation (fake followers/likes/views/comments) are strictly prohibited."),
            InfoBlock("Sponsored Content Disclosures", "Promoters must confirm sponsored content disclosures before submitting campaigns. Earners must honestly represent sponsored content where applicable."),
            InfoBlock("AD CREDITS Non-Cash Terms", "AD CREDITS have zero cash value, cannot be transferred between users, and cannot be withdrawn via M-Pesa or PayPal."),
            InfoBlock("Manual Payout Verification", "M-Pesa and PayPal withdrawals are manually verified and processed by administrators. Points are reserved while a request is pending."),
            InfoBlock("Legal Review Notice", "These draft terms are provided for operational clarity and must be formally reviewed by qualified Kenyan legal counsel before public launch."),
        )
        InfoPageType.PRIVACY -> listOf(
            InfoBlock("Data We Collect", "Google Sign-In display name, email, UID, role, wallet ledgers, proof submissions, support tickets, consent timestamps, and user-provided payout/deposit references."),
            InfoBlock("Kenya Data Protection Act (2019)", "CASHZONE provides in-app Consent Management, Data Access/Copy, Data Correction, and Account Deletion request flows (Profile → Privacy & Data Rights). Formal ODPC registration and legal compliance assessment are still required prior to public launch."),
            InfoBlock("Data Retention & Audit Records", "When account deletion is requested, personal profile details are reviewed for removal. Financial ledgers, completed payouts, and audit logs are retained where necessary for accounting, tax, dispute resolution, and fraud prevention."),
            InfoBlock("No Ad Tracking SDKs", "This build excludes third-party advertising SDKs and advertising identifier permissions."),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(page.title) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("info_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(blocks) { block ->
                    SectionCard {
                        Text(block.heading, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(block.body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
