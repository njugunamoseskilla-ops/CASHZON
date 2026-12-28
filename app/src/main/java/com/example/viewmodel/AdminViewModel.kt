package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdCreditWallet
import com.example.data.AdminRepository
import com.example.data.AdvertisingWallet
import com.example.data.Announcement
import com.example.data.AppSettings
import com.example.data.AuditLog
import com.example.data.Campaign
import com.example.data.CampaignReport
import com.example.data.CampaignSubmission
import com.example.data.DataRequest
import com.example.data.DepositRequest
import com.example.data.PlatformRevenueEntry
import com.example.data.ReferralRecord
import com.example.data.RewardTask
import com.example.data.RoleChangeRequest
import com.example.data.SupportAndComplianceRepository
import com.example.data.SupportTicket
import com.example.data.TaskSubmission
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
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

class AdminViewModel(
    private val repository: AdminRepository,
    private val v3Repository: SupportAndComplianceRepository,
) : ViewModel() {
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<Pair<Boolean, String>?>(null)
    val message: StateFlow<Pair<Boolean, String>?> = _message.asStateFlow()

    private fun <T> Flow<T>.asAdminUiState(fallback: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(UiState.Error((fe ?: error).toUserFriendlyFirestoreMessage(fallback)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeAllUsers().asAdminUiState("Failed to load users.")

    val tasksState: StateFlow<UiState<List<RewardTask>>> =
        repository.observeAllTasks().asAdminUiState("Failed to load tasks.")

    val submissionsState: StateFlow<UiState<List<TaskSubmission>>> =
        repository.observeAllSubmissions().asAdminUiState("Failed to load submissions.")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeAllWithdrawals().asAdminUiState("Failed to load withdrawals.")

    val referralsState: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeAllReferrals().asAdminUiState("Failed to load referrals.")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observeAllAnnouncements().asAdminUiState("Failed to load announcements.")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs().asAdminUiState("Failed to load audit logs.")

    val campaignsState: StateFlow<UiState<List<Campaign>>> =
        repository.observeAllCampaigns().asAdminUiState("Failed to load campaigns.")

    val campaignSubmissionsState: StateFlow<UiState<List<CampaignSubmission>>> =
        repository.observeAllCampaignSubmissions().asAdminUiState("Failed to load campaign submissions.")

    val depositRequestsState: StateFlow<UiState<List<DepositRequest>>> =
        repository.observeAllDepositRequests().asAdminUiState("Failed to load deposit requests.")

    val adWalletsState: StateFlow<UiState<List<AdvertisingWallet>>> =
        repository.observeAllAdvertisingWallets().asAdminUiState("Failed to load advertising wallets.")

    val reportsState: StateFlow<UiState<List<CampaignReport>>> =
        repository.observeAllCampaignReports().asAdminUiState("Failed to load campaign reports.")

    val roleRequestsState: StateFlow<UiState<List<RoleChangeRequest>>> =
        repository.observeAllRoleChangeRequests().asAdminUiState("Failed to load role change requests.")

    val supportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        v3Repository.observeAllSupportTickets().asAdminUiState("Failed to load support tickets.")

    val dataRequestsState: StateFlow<UiState<List<DataRequest>>> =
        v3Repository.observeAllDataRequests().asAdminUiState("Failed to load data requests.")

    val revenueEntriesState: StateFlow<UiState<List<PlatformRevenueEntry>>> =
        v3Repository.observePlatformRevenue().asAdminUiState("Failed to load platform revenue.")

    val adCreditWalletsState: StateFlow<UiState<List<AdCreditWallet>>> =
        v3Repository.observeAllAdCreditWallets().asAdminUiState("Failed to load ad credit wallets.")

    fun clearMessage() {
        _message.value = null
    }

    private fun runAdminTask(successText: String, block: suspend () -> Result<Unit>, onDone: () -> Unit = {}) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = block()
            _busy.value = false
            result.onSuccess {
                _message.value = true to successText
                onDone()
            }.onFailure { err ->
                _message.value = false to err.toUserFriendlyFirestoreMessage("Admin action failed.")
            }
        }
    }

    fun initializeStarterCatalog() = runAdminTask(
        "Starter catalog & default settings initialized!",
        { repository.initializeStarterCatalog() }
    )

    fun saveSettings(settings: AppSettings) = runAdminTask(
        "Platform settings updated.",
        { repository.updateSettings(settings) }
    )

    fun toggleUserStatus(user: UserProfile) {
        val next = if (user.activeAccount) "suspended" else "active"
        runAdminTask(
            "${user.displayName} is now $next.",
            { repository.setUserAccountStatus(user, next) }
        )
    }

    fun adjustPoints(user: UserProfile, delta: Long, reason: String, onDone: () -> Unit) = runAdminTask(
        "Balance adjusted for ${user.displayName}.",
        { repository.adjustUserPoints(user, delta, reason) },
        onDone = onDone
    )

    fun saveTask(
        existing: RewardTask?,
        title: String,
        description: String,
        category: String,
        rewardPoints: Long,
        targetUrl: String,
        maxCompletions: Long,
        active: Boolean,
        onDone: () -> Unit,
    ) = runAdminTask(
        if (existing == null) "Task created." else "Task updated.",
        { repository.saveTask(existing, title, description, category, rewardPoints, targetUrl, maxCompletions, active) },
        onDone = onDone
    )

    fun deleteTask(task: RewardTask) = runAdminTask(
        "Task deleted.",
        { repository.deleteTask(task) }
    )

    fun reviewSubmission(submission: TaskSubmission, approve: Boolean, note: String, onDone: () -> Unit) = runAdminTask(
        if (approve) "Submission approved & points credited." else "Submission rejected.",
        { repository.reviewTaskSubmission(submission, approve, note) },
        onDone = onDone
    )

    fun reviewReferral(referral: ReferralRecord, approve: Boolean) = runAdminTask(
        if (approve) "Referral approved & bonus credited." else "Referral rejected.",
        { repository.reviewReferral(referral, approve) }
    )

    fun updateWithdrawal(request: WithdrawalRequest, status: String, note: String, onDone: () -> Unit) = runAdminTask(
        "Withdrawal marked $status.",
        { repository.updateWithdrawalStatus(request, status, note) },
        onDone = onDone
    )

    fun createAnnouncement(title: String, message: String, priority: String, active: Boolean, onDone: () -> Unit) = runAdminTask(
        "Announcement published.",
        { repository.saveAnnouncement(title, message, priority, active) },
        onDone = onDone
    )

    fun deleteAnnouncement(announcement: Announcement) = runAdminTask(
        "Announcement deleted.",
        { repository.deleteAnnouncement(announcement) }
    )

    fun reviewDeposit(request: DepositRequest, verify: Boolean, note: String, onDone: () -> Unit) = runAdminTask(
        if (verify) "Deposit verified & credited to wallet." else "Deposit rejected.",
        { repository.reviewDepositRequest(request, verify, note) },
        onDone = onDone
    )

    fun reviewCampaign(campaign: Campaign, status: String, note: String, onDone: () -> Unit) = runAdminTask(
        "Campaign updated to $status.",
        { repository.reviewCampaign(campaign, status, note) },
        onDone = onDone
    )

    fun reviewCampaignSubmission(submission: CampaignSubmission, approve: Boolean, note: String, onDone: () -> Unit) = runAdminTask(
        if (approve) "Campaign proof approved & earner credited." else "Campaign proof rejected.",
        { repository.reviewCampaignSubmission(submission, approve, note) },
        onDone = onDone
    )

    fun reviewRoleChange(request: RoleChangeRequest, approve: Boolean, note: String, onDone: () -> Unit) = runAdminTask(
        if (approve) "Role switched to ${request.requestedRole}." else "Role request rejected.",
        { repository.reviewRoleChangeRequest(request, approve, note) },
        onDone = onDone
    )

    fun reviewReport(report: CampaignReport, status: String, note: String, onDone: () -> Unit) = runAdminTask(
        "Report marked $status.",
        { repository.reviewCampaignReport(report, status, note) },
        onDone = onDone
    )

    fun respondToTicket(ticket: SupportTicket, status: String, reply: String, onDone: () -> Unit) = runAdminTask(
        "Support ticket updated to $status.",
        { v3Repository.respondToSupportTicket(ticket, status, reply) },
        onDone = onDone
    )

    fun reviewDataRequest(request: DataRequest, status: String, note: String, onDone: () -> Unit) = runAdminTask(
        "Data request marked $status.",
        { v3Repository.reviewDataRequest(request, status, note) },
        onDone = onDone
    )

    fun recordRevenue(sourceType: String, amountKes: Long, referenceId: String, description: String, onDone: () -> Unit) = runAdminTask(
        "Platform revenue entry recorded.",
        { v3Repository.recordPlatformRevenue(sourceType, amountKes, referenceId, description) },
        onDone = onDone
    )
}
