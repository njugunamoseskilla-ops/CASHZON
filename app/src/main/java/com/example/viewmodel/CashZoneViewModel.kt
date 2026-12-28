package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Announcement
import com.example.data.AppNotification
import com.example.data.AppSettings
import com.example.data.Campaign
import com.example.data.CampaignSubmission
import com.example.data.CashZoneRepository
import com.example.data.CheckInRecord
import com.example.data.ReferralRecord
import com.example.data.RewardTask
import com.example.data.RoleChangeRequest
import com.example.data.TaskSubmission
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.example.data.toUserFriendlyFirestoreMessage
import com.google.firebase.auth.FirebaseUser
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

class CashZoneViewModel(
    private val repository: CashZoneRepository,
    private val currentUser: FirebaseUser,
) : ViewModel() {
    val currentUserId: String = currentUser.uid

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<Pair<Boolean, String>?>(null)
    val feedbackMessage: StateFlow<Pair<Boolean, String>?> = _feedbackMessage.asStateFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureUserOnboarded(currentUser)
            res.onFailure {
                _feedbackMessage.value = false to it.toUserFriendlyFirestoreMessage("Failed to initialize profile.")
            }
        }
    }

    private fun <T> Flow<T>.asUiState(defaultMessage: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.toUserFriendlyFirestoreMessage(defaultMessage)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val settingsState: StateFlow<UiState<AppSettings>> =
        repository.observeSettings(currentUserId).asUiState("Unable to load platform settings.")

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("Unable to load your profile.")

    val isAdmin: StateFlow<Boolean> =
        repository.observeIsAdmin(currentUserId, currentUser.email, currentUser.isEmailVerified)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val checkInsState: StateFlow<UiState<List<CheckInRecord>>> =
        repository.observeCheckIns(currentUserId).asUiState("Unable to load check-in history.")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId).asUiState("Unable to load transactions.")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).asUiState("Unable to load notifications.")

    val tasksState: StateFlow<UiState<List<RewardTask>>> =
        repository.observeActiveTasks(currentUserId).asUiState("Unable to load tasks.")

    val submissionsState: StateFlow<UiState<List<TaskSubmission>>> =
        repository.observeMySubmissions(currentUserId).asUiState("Unable to load submissions.")

    val referralsState: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeMyReferrals(currentUserId).asUiState("Unable to load referrals.")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeMyWithdrawals(currentUserId).asUiState("Unable to load withdrawals.")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observeActiveAnnouncements(currentUserId).asUiState("Unable to load announcements.")

    val activeCampaignsState: StateFlow<UiState<List<Campaign>>> =
        repository.observeActiveCampaigns(currentUserId).asUiState("Unable to load campaigns.")

    val myCampaignSubmissionsState: StateFlow<UiState<List<CampaignSubmission>>> =
        repository.observeMyCampaignSubmissions(currentUserId).asUiState("Unable to load campaign submissions.")

    val myRoleRequestsState: StateFlow<UiState<List<RoleChangeRequest>>> =
        repository.observeMyRoleChangeRequests(currentUserId).asUiState("Unable to load role change requests.")

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun claimDailyCheckIn(profile: UserProfile, settings: AppSettings) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.claimDailyCheckIn(profile, settings)
            _busyAction.value = false
            result.onSuccess { pts ->
                _feedbackMessage.value = true to "Daily check-in claimed! +$pts points added."
            }.onFailure { err ->
                _feedbackMessage.value = false to err.toUserFriendlyFirestoreMessage("Check-in failed.")
            }
        }
    }

    fun submitTaskProof(
        task: RewardTask,
        profile: UserProfile,
        proofText: String,
        proofUrl: String,
        onSuccess: () -> Unit,
    ) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.submitTaskProof(task, profile, proofText, proofUrl)
            _busyAction.value = false
            result.onSuccess {
                _feedbackMessage.value = true to "Proof submitted for admin review!"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = false to err.toUserFriendlyFirestoreMessage("Could not submit proof.")
            }
        }
    }

    fun applyReferralCode(profile: UserProfile, code: String, settings: AppSettings, onSuccess: () -> Unit) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.applyReferralCode(profile, code, settings)
            _busyAction.value = false
            result.onSuccess { name ->
                _feedbackMessage.value = true to "Referral linked to $name! Pending admin verification."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = false to err.toUserFriendlyFirestoreMessage("Referral code rejected.")
            }
        }
    }

    fun requestWithdrawal(
        profile: UserProfile,
        settings: AppSettings,
        method: String,
        paymentDetail: String,
        amountKes: Long,
        onSuccess: () -> Unit,
    ) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.requestWithdrawal(profile, settings, method, paymentDetail, amountKes)
            _busyAction.value = false
            result.onSuccess {
                _feedbackMessage.value = true to "Withdrawal request submitted for admin payout review."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = false to err.toUserFriendlyFirestoreMessage("Withdrawal failed.")
            }
        }
    }

    fun updateDisplayName(newName: String, onSuccess: () -> Unit) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.updateDisplayName(newName)
            _busyAction.value = false
            result.onSuccess {
                _feedbackMessage.value = true to "Profile name updated."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = false to err.toUserFriendlyFirestoreMessage("Update failed.")
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead(list: List<AppNotification>) {
        viewModelScope.launch {
            repository.markAllNotificationsRead(list).onSuccess {
                _feedbackMessage.value = true to "All notifications marked read."
            }
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    fun selectAccountRole(profile: UserProfile, role: String, onSuccess: () -> Unit = {}) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.selectAccountRole(profile, role)
            _busyAction.value = false
            result.onSuccess {
                _feedbackMessage.value = true to "Welcome! Your ${role.replaceFirstChar { it.uppercase() }} dashboard is ready."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = false to err.toUserFriendlyFirestoreMessage("Could not save account type.")
            }
        }
    }

    fun submitCampaignProof(
        campaign: Campaign,
        profile: UserProfile,
        settings: AppSettings,
        proofText: String,
        proofUrl: String,
        onSuccess: () -> Unit,
    ) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.submitCampaignProof(campaign, profile, settings, proofText, proofUrl)
            _busyAction.value = false
            result.onSuccess {
                _feedbackMessage.value = true to "Campaign proof submitted for verification!"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = false to err.toUserFriendlyFirestoreMessage("Could not submit campaign proof.")
            }
        }
    }

    fun reportCampaign(campaign: Campaign, reason: String, onSuccess: () -> Unit) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.reportCampaign(campaign, reason)
            _busyAction.value = false
            result.onSuccess {
                _feedbackMessage.value = true to "Report sent to administrators for review."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = false to err.toUserFriendlyFirestoreMessage("Could not submit report.")
            }
        }
    }

    fun requestRoleChange(profile: UserProfile, requestedRole: String, reason: String, onSuccess: () -> Unit) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.requestRoleChange(profile, requestedRole, reason)
            _busyAction.value = false
            result.onSuccess {
                _feedbackMessage.value = true to "Role switch request submitted for admin review."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = false to err.toUserFriendlyFirestoreMessage("Could not submit request.")
            }
        }
    }
}
