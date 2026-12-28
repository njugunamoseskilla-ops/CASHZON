package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdCreditTransaction
import com.example.data.AdCreditWallet
import com.example.data.DataRequest
import com.example.data.SupportAndComplianceRepository
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserConsent
import com.example.data.UserProfile
import com.example.data.toUserFriendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SupportViewModel(
    private val repository: SupportAndComplianceRepository,
    private val userId: String,
) : ViewModel() {
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedback = MutableStateFlow<Pair<Boolean, String>?>(null)
    val feedback: StateFlow<Pair<Boolean, String>?> = _feedback.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureAdCreditWallet(userId)
        }
    }

    private fun <T> Flow<T>.asUiState(fallback: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(UiState.Error((fe ?: error).toUserFriendlyFirestoreMessage(fallback)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adCreditWalletState: StateFlow<UiState<AdCreditWallet?>> =
        repository.observeAdCreditWallet(userId).asUiState("Unable to load Ad Credits wallet.")

    val adCreditTxState: StateFlow<UiState<List<AdCreditTransaction>>> =
        repository.observeAdCreditTransactions(userId).asUiState("Unable to load Ad Credits history.")

    val supportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeMySupportTickets(userId).asUiState("Unable to load support tickets.")

    val userConsentState: StateFlow<UiState<UserConsent?>> =
        repository.observeUserConsent(userId).asUiState("Unable to load consent preferences.")

    val dataRequestsState: StateFlow<UiState<List<DataRequest>>> =
        repository.observeMyDataRequests(userId).asUiState("Unable to load data rights requests.")

    fun clearFeedback() {
        _feedback.value = null
    }

    fun submitTicket(
        profile: UserProfile,
        category: String,
        subject: String,
        message: String,
        referenceId: String,
        onDone: () -> Unit,
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.submitSupportTicket(profile, category, subject, message, referenceId)
            _busy.value = false
            result.onSuccess {
                _feedback.value = true to "Support ticket submitted. Track replies here."
                onDone()
            }.onFailure { err ->
                _feedback.value = false to err.toUserFriendlyFirestoreMessage("Could not submit support ticket.")
            }
        }
    }

    fun saveConsent(
        termsAccepted: Boolean,
        privacyAccepted: Boolean,
        sponsoredDisclosureAccepted: Boolean,
        marketingOptIn: Boolean,
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.saveUserConsent(
                termsAccepted = termsAccepted,
                privacyAccepted = privacyAccepted,
                sponsoredDisclosureAccepted = sponsoredDisclosureAccepted,
                marketingOptIn = marketingOptIn,
            )
            _busy.value = false
            result.onSuccess {
                _feedback.value = true to "Consent preferences saved with timestamp."
            }.onFailure { err ->
                _feedback.value = false to err.toUserFriendlyFirestoreMessage("Could not save preferences.")
            }
        }
    }

    fun submitDataRequest(
        profile: UserProfile,
        requestType: String,
        details: String,
        onDone: () -> Unit,
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.submitDataRequest(profile, requestType, details)
            _busy.value = false
            result.onSuccess {
                _feedback.value = true to "Request logged for privacy & compliance review."
                onDone()
            }.onFailure { err ->
                _feedback.value = false to err.toUserFriendlyFirestoreMessage("Could not submit data request.")
            }
        }
    }
}
