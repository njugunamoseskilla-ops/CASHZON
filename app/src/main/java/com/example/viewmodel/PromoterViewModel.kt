package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdWalletTransaction
import com.example.data.AdvertisingWallet
import com.example.data.Campaign
import com.example.data.CampaignSubmission
import com.example.data.CashZoneFormatters
import com.example.data.DepositRequest
import com.example.data.PromoterProfile
import com.example.data.PromoterRepository
import com.example.data.UiState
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

class PromoterViewModel(
    private val repository: PromoterRepository,
    private val userId: String,
    fallbackName: String,
) : ViewModel() {
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedback = MutableStateFlow<Pair<Boolean, String>?>(null)
    val feedback: StateFlow<Pair<Boolean, String>?> = _feedback.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensurePromoterResources(userId, fallbackName)
        }
    }

    private fun <T> Flow<T>.asPromoterUiState(fallback: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(UiState.Error((fe ?: error).toUserFriendlyFirestoreMessage(fallback)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val promoterProfileState: StateFlow<UiState<PromoterProfile?>> =
        repository.observePromoterProfile(userId).asPromoterUiState("Unable to load business profile.")

    val adWalletState: StateFlow<UiState<AdvertisingWallet?>> =
        repository.observeAdvertisingWallet(userId).asPromoterUiState("Unable to load advertising wallet.")

    val adTransactionsState: StateFlow<UiState<List<AdWalletTransaction>>> =
        repository.observeAdWalletTransactions(userId).asPromoterUiState("Unable to load wallet transactions.")

    val depositRequestsState: StateFlow<UiState<List<DepositRequest>>> =
        repository.observeMyDepositRequests(userId).asPromoterUiState("Unable to load deposit requests.")

    val campaignsState: StateFlow<UiState<List<Campaign>>> =
        repository.observeMyCampaigns(userId).asPromoterUiState("Unable to load campaigns.")

    val submissionsState: StateFlow<UiState<List<CampaignSubmission>>> =
        repository.observeMyCampaignSubmissions(userId).asPromoterUiState("Unable to load campaign submissions.")

    fun clearFeedback() {
        _feedback.value = null
    }

    fun updateBusinessProfile(
        businessName: String,
        businessCategory: String,
        websiteUrl: String,
        contactPhone: String,
        bio: String,
        onDone: () -> Unit,
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.updateBusinessProfile(businessName, businessCategory, websiteUrl, contactPhone, bio)
            _busy.value = false
            result.onSuccess {
                _feedback.value = true to "Business profile updated."
                onDone()
            }.onFailure { err ->
                _feedback.value = false to err.toUserFriendlyFirestoreMessage("Failed to update business profile.")
            }
        }
    }

    fun submitDepositRequest(
        profile: UserProfile,
        phoneNumber: String,
        amountKes: Long,
        receiptCode: String,
        onDone: () -> Unit,
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.submitMpesaDepositRequest(profile, phoneNumber, amountKes, receiptCode)
            _busy.value = false
            result.onSuccess {
                _feedback.value = true to "Deposit request logged as Pending Verification."
                onDone()
            }.onFailure { err ->
                _feedback.value = false to err.toUserFriendlyFirestoreMessage("Deposit request failed.")
            }
        }
    }

    fun saveCampaign(
        profile: UserProfile,
        existingDraft: Campaign?,
        businessName: String,
        title: String,
        description: String,
        platform: String,
        campaignType: String,
        targetUrl: String,
        instructions: String,
        imageUrl: String,
        rewardPerParticipantKes: Long,
        requiredParticipants: Long,
        durationDays: Long,
        submitForApproval: Boolean,
        sponsoredDisclosureConfirmed: Boolean = true,
        onDone: () -> Unit,
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.createCampaign(
                profile = profile,
                existingDraft = existingDraft,
                businessName = businessName,
                title = title,
                description = description,
                platform = platform,
                campaignType = campaignType,
                targetUrl = targetUrl,
                instructions = instructions,
                imageUrl = imageUrl,
                rewardPerParticipantKes = rewardPerParticipantKes,
                requiredParticipants = requiredParticipants,
                durationDays = durationDays,
                submitForApproval = submitForApproval,
                sponsoredDisclosureConfirmed = sponsoredDisclosureConfirmed,
            )
            _busy.value = false
            result.onSuccess {
                _feedback.value = true to if (submitForApproval) {
                    "Campaign submitted for approval & budget reserved."
                } else {
                    "Campaign saved as draft."
                }
                onDone()
            }.onFailure { err ->
                _feedback.value = false to err.toUserFriendlyFirestoreMessage("Could not save campaign.")
            }
        }
    }

    fun toggleCampaignPause(campaign: Campaign) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.toggleCampaignPause(campaign)
            _busy.value = false
            result.onSuccess {
                val label = if (campaign.status == "active") "paused" else "resumed"
                _feedback.value = true to "Campaign $label."
            }.onFailure { err ->
                _feedback.value = false to err.toUserFriendlyFirestoreMessage("Could not update campaign.")
            }
        }
    }

    fun cancelCampaign(campaign: Campaign, onDone: () -> Unit = {}) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.cancelCampaignWithRefund(campaign)
            _busy.value = false
            result.onSuccess { refunded ->
                _feedback.value = true to if (refunded > 0L) {
                    "Campaign cancelled. ${CashZoneFormatters.formatKesInt(refunded)} refunded to wallet."
                } else {
                    "Campaign cancelled."
                }
                onDone()
            }.onFailure { err ->
                _feedback.value = false to err.toUserFriendlyFirestoreMessage("Could not cancel campaign.")
            }
        }
    }
}
