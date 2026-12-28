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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdCreditsConfig
import com.example.data.CashZoneFormatters
import com.example.data.DataRequest
import com.example.data.DataRequestConstants
import com.example.data.UserConsent
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyRightsScreen(
    consent: UserConsent?,
    requests: List<DataRequest>,
    busy: Boolean,
    adPrivacyOptionsRequired: Boolean = false,
    consentStatusMessage: String = "",
    onOpenAdPrivacyOptions: () -> Unit = {},
    onSaveConsent: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSubmitDataRequest: (requestType: String, details: String, onDone: () -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    var termsAccepted by remember(consent?.termsAccepted) { mutableStateOf(consent?.termsAccepted ?: false) }
    var privacyAccepted by remember(consent?.privacyAccepted) { mutableStateOf(consent?.privacyAccepted ?: false) }
    var sponsoredAccepted by remember(consent?.sponsoredDisclosureAccepted) { mutableStateOf(consent?.sponsoredDisclosureAccepted ?: false) }
    var marketingOptIn by remember(consent?.marketingOptIn) { mutableStateOf(consent?.marketingOptIn ?: false) }
    var activeRequestType by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy & Data Rights") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("privacy_back_button")) {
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Legal review disclosure notice
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberPending.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AmberPending.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, tint = AmberPending, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Kenya Data Protection Notice", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "These workflows are designed around Kenya's Data Protection Act (2019). Before public launch, formal ODPC registration requirements, tax/financial retention rules, and terms must be reviewed by qualified Kenyan legal counsel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Consent Management Card
                item {
                    SectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Consent Preferences", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Version: ${consent?.consentVersion ?: AdCreditsConfig.CONSENT_VERSION} • Last saved: ${if (consent?.updatedAt != null) CashZoneFormatters.formatTimestamp(consent.updatedAt) else "Not yet saved"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))

                        ConsentSwitchRow(
                            title = "Terms & Conditions",
                            subtitle = "Platform rules, manual payouts, and non-cash AD CREDITS terms.",
                            checked = termsAccepted,
                            onChange = { termsAccepted = it },
                            tag = "consent_terms_switch"
                        )
                        ConsentSwitchRow(
                            title = "Privacy Policy & Data Processing",
                            subtitle = "Processing account data to operate wallets, proofs, and support.",
                            checked = privacyAccepted,
                            onChange = { privacyAccepted = it },
                            tag = "consent_privacy_switch"
                        )
                        ConsentSwitchRow(
                            title = "Sponsored Content Disclosures",
                            subtitle = "Understanding that Marketplace campaigns are clearly labelled Sponsored.",
                            checked = sponsoredAccepted,
                            onChange = { sponsoredAccepted = it },
                            tag = "consent_sponsored_switch"
                        )
                        ConsentSwitchRow(
                            title = "Optional Marketing Updates",
                            subtitle = "Receive optional promotional alerts. Not required to use CASHZONE.",
                            checked = marketingOptIn,
                            onChange = { marketingOptIn = it },
                            tag = "consent_marketing_switch"
                        )

                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onSaveConsent(termsAccepted, privacyAccepted, sponsoredAccepted, marketingOptIn) },
                            enabled = !busy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("privacy_save_consent_button")
                        ) {
                            Text(if (busy) "Saving…" else "Save Consent Preferences")
                        }
                    }
                }

                // Google UMP Ad Privacy Choices
                item {
                    SectionCard {
                        Text("Advertising Privacy Choices", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            consentStatusMessage.ifBlank { "Manage your Google advertising consent choices at any time." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenAdPrivacyOptions,
                            enabled = adPrivacyOptionsRequired,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("privacy_ad_options_button")
                        ) {
                            Text(
                                if (adPrivacyOptionsRequired) {
                                    "Manage Ad Privacy Options"
                                } else {
                                    "No Additional Ad Consent Required"
                                }
                            )
                        }
                    }
                }

                // Data Rights Actions
                item {
                    SectionCard {
                        Text("Exercise Your Data Rights", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Requests are logged securely for administrator review. Financial audit logs are retained where required for accounting and fraud prevention.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { activeRequestType = "data_access" },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("privacy_request_access_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Request Data Access / Export Copy")
                            }
                            OutlinedButton(
                                onClick = { activeRequestType = "data_correction" },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("privacy_request_correction_button")
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Request Data Correction")
                            }
                            OutlinedButton(
                                onClick = { activeRequestType = "account_deletion" },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError),
                                border = BorderStroke(1.dp, RoseError.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("privacy_request_deletion_button")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Request Account Deletion")
                            }
                        }
                    }
                }

                // Request History
                if (requests.isNotEmpty()) {
                    item { Text("Your Data Requests", style = MaterialTheme.typography.titleLarge) }
                    items(requests, key = { it.id }) { req ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(DataRequestConstants.labelFor(req.requestType), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    StatusPill(req.status)
                                }
                                Text(req.details, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    CashZoneFormatters.formatTimestamp(req.createdAt),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (req.adminNote.isNotBlank()) {
                                    Text("Compliance note: ${req.adminNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeRequestType?.let { type ->
        var details by remember(type) { mutableStateOf("") }
        val isDeletion = type == "account_deletion"
        AlertDialog(
            onDismissRequest = { if (!busy) activeRequestType = null },
            title = { Text(DataRequestConstants.labelFor(type)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isDeletion) {
                            "Submitting this request asks an administrator to deactivate and delete personal profile information. Completed financial transactions, payouts, and audit logs are NOT auto-deleted so financial integrity is preserved."
                        } else {
                            "Describe which account records you would like to receive or correct."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it.take(1000) },
                        label = { Text(if (isDeletion) "Reason / confirmation note" else "Details") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("data_request_details_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSubmitDataRequest(type, details) { activeRequestType = null } },
                    enabled = !busy && details.trim().length >= 5,
                    colors = if (isDeletion) ButtonDefaults.buttonColors(containerColor = RoseError) else ButtonDefaults.buttonColors(),
                    modifier = Modifier.testTag("data_request_submit_button")
                ) { Text("Submit Request") }
            },
            dismissButton = {
                TextButton(onClick = { activeRequestType = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ConsentSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}
