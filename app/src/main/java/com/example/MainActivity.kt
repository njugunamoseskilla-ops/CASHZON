package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ads.CashZoneAdsManager
import com.example.ui.navigation.CashZoneApp
import com.example.ui.theme.CashZoneTheme
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseApp.getApps(this).isEmpty()) {
            runCatching { FirebaseApp.initializeApp(this) }
                .onFailure { Log.e("MainActivity", "FirebaseApp init failed", it) }
        }
        enableEdgeToEdge()
        CashZoneAdsManager.gatherConsentAndInitialize(this)
        setContent {
            CashZoneTheme {
                CashZoneApp()
            }
        }
    }

    override fun onDestroy() {
        CashZoneAdsManager.clearCallbacks()
        super.onDestroy()
    }
}
