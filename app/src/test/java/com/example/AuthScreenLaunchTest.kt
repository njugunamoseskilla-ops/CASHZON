package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.CashZoneTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthScreenLaunchTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun authScreen_rendersBrandAndGoogleSignInButton() {
        composeRule.setContent {
            CashZoneTheme {
                AuthScreen(onAuthSuccess = {}, onOpenInfoPage = {})
            }
        }
        composeRule.onNodeWithText("CASHZONE").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    }
}
