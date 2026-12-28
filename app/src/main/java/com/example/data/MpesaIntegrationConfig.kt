package com.example.data

/**
 * Integration contract for Safaricom M-Pesa Daraja API (STK Push + C2B Callbacks).
 *
 * SECURITY & HONESTY REQUIREMENT:
 * Consumer keys, passkeys, and shortcodes MUST NEVER be embedded inside the Android APK.
 * To enable automated real-time STK Push deposits, deploy a server-side HTTPS endpoint
 * (e.g., Firebase Cloud Functions or Cloud Run) holding these server-only environment variables:
 *
 * - MPESA_ENV=sandbox|production
 * - MPESA_CONSUMER_KEY=<server-only secret>
 * - MPESA_CONSUMER_SECRET=<server-only secret>
 * - MPESA_SHORTCODE=<Paybill or Till shortcode>
 * - MPESA_PASSKEY=<Lipa Na M-Pesa Online passkey>
 * - MPESA_CALLBACK_URL=<HTTPS webhook URL that verifies the transaction & credits advertising_wallets>
 *
 * Until a live callback backend is connected, every deposit submitted inside CASHZONE
 * is recorded strictly with status = "pending_verification" and is NEVER credited
 * to the promoter's advertising wallet until verified by a trusted backend or administrator.
 */
object MpesaIntegrationConfig {
    val automatedStkPushEnabled: Boolean = false
    val requiredServerEnvKeys: List<String> = listOf(
        "MPESA_ENV",
        "MPESA_CONSUMER_KEY",
        "MPESA_CONSUMER_SECRET",
        "MPESA_SHORTCODE",
        "MPESA_PASSKEY",
        "MPESA_CALLBACK_URL",
    )
    const val MIN_DEPOSIT_KES: Long = 50L
    const val MAX_DEPOSIT_KES: Long = 500_000L
}
