package com.example.ui.navigation

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ads.CashZoneAdsManager
import com.example.data.AdminRepository
import com.example.data.AppNotification
import com.example.data.AppSettings
import com.example.data.CashZoneRepository
import com.example.data.PromoterRepository
import com.example.data.RoleChangeRequest
import com.example.data.SupportAndComplianceRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.signOutFromCashZone
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingCenter
import com.example.ui.components.findHostActivity
import com.example.ui.screens.AdCreditsScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EarnScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InfoPageType
import com.example.ui.screens.InfoPagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PrivacyRightsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PromoterCampaignsScreen
import com.example.ui.screens.PromoterDashboardScreen
import com.example.ui.screens.PromoterProfileScreen
import com.example.ui.screens.PromoterWalletScreen
import com.example.ui.screens.ReferralsScreen
import com.example.ui.screens.RoleOnboardingScreen
import com.example.ui.screens.SupportCentreScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.CashZoneViewModel
import com.example.viewmodel.PromoterViewModel
import com.example.viewmodel.SupportViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class CashZoneDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    EARN("Earn", Icons.Rounded.Bolt, Icons.Outlined.Bolt, "nav_earn"),
    TASKS("Tasks", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt, "nav_tasks"),
    WALLET("Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
    REFERRALS("Referrals", Icons.Rounded.GroupAdd, Icons.Rounded.GroupAdd, "nav_referrals"),
    NOTIFICATIONS("Alerts", Icons.Rounded.Home, Icons.Outlined.Home, "nav_notifications"),
    ADMIN("Admin", Icons.Rounded.Home, Icons.Outlined.Home, "nav_admin"),
    AD_CREDITS("Credits", Icons.Rounded.Bolt, Icons.Outlined.Bolt, "nav_ad_credits"),
    SUPPORT("Support", Icons.Rounded.Home, Icons.Outlined.Home, "nav_support"),
    PRIVACY_RIGHTS("Privacy", Icons.Rounded.Home, Icons.Outlined.Home, "nav_privacy"),
}

private enum class PromoterDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    DASHBOARD("Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_promoter_dashboard"),
    CAMPAIGNS("Campaigns", Icons.Rounded.Campaign, Icons.Outlined.Campaign, "nav_promoter_campaigns"),
    WALLET("Ad Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_promoter_wallet"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_promoter_profile"),
}

@Composable
fun CashZoneApp(auth: FirebaseAuth? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val resolvedAuth = remember(auth) { auth ?: runCatching { Firebase.auth }.getOrNull() }
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val authFlow = remember(resolvedAuth) { resolvedAuth?.authStateFlow() }
    val currentUser by if (authFlow != null) {
        authFlow.collectAsStateWithLifecycle(initialValue = resolvedAuth?.currentUser)
    } else {
        remember { mutableStateOf<FirebaseUser?>(null) }
    }
    var publicInfoPage by remember { mutableStateOf<InfoPageType?>(null) }

    LaunchedEffect(resolvedAuth, credentialManager) {
        val activeAuth = resolvedAuth ?: return@LaunchedEffect
        val cm = credentialManager ?: return@LaunchedEffect
        if (activeAuth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = cm,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    val user = currentUser
    if (user == null) {
        val info = publicInfoPage
        if (info != null) {
            BackHandler { publicInfoPage = null }
            InfoPagesScreen(page = info, onBack = { publicInfoPage = null })
        } else {
            val startupError = if (resolvedAuth == null) {
                "Firebase services are still initializing or unavailable on this device. Please restart the app."
            } else {
                null
            }
            AuthScreen(
                onAuthSuccess = {},
                onOpenInfoPage = { publicInfoPage = it },
                startupError = startupError,
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedCashZoneShell(
                firebaseUser = user,
                onSignOut = {
                    val cm = credentialManager
                    if (cm != null) {
                        signOutFromCashZone(cm, scope)
                    } else {
                        runCatching { resolvedAuth?.signOut() }
                    }
                }
            )
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun AuthenticatedCashZoneShell(
    firebaseUser: FirebaseUser,
    onSignOut: () -> Unit,
) {
    val vm: CashZoneViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                CashZoneViewModel(CashZoneRepository(db), firebaseUser)
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val settingsState by vm.settingsState.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val checkInsState by vm.checkInsState.collectAsStateWithLifecycle()
    val txState by vm.transactionsState.collectAsStateWithLifecycle()
    val notifState by vm.notificationsState.collectAsStateWithLifecycle()
    val tasksState by vm.tasksState.collectAsStateWithLifecycle()
    val subsState by vm.submissionsState.collectAsStateWithLifecycle()
    val refsState by vm.referralsState.collectAsStateWithLifecycle()
    val wdState by vm.withdrawalsState.collectAsStateWithLifecycle()
    val annState by vm.announcementsState.collectAsStateWithLifecycle()
    val activeCampaignsState by vm.activeCampaignsState.collectAsStateWithLifecycle()
    val myCampaignSubsState by vm.myCampaignSubmissionsState.collectAsStateWithLifecycle()
    val myRoleRequestsState by vm.myRoleRequestsState.collectAsStateWithLifecycle()
    val busy by vm.busyAction.collectAsStateWithLifecycle()
    val feedback by vm.feedbackMessage.collectAsStateWithLifecycle()

    val supportVm: SupportViewModel = viewModel(
        key = "support_${firebaseUser.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SupportViewModel(SupportAndComplianceRepository(db), firebaseUser.uid)
            }
        }
    )
    val adCreditWalletState by supportVm.adCreditWalletState.collectAsStateWithLifecycle()
    val adCreditTxState by supportVm.adCreditTxState.collectAsStateWithLifecycle()
    val supportTicketsState by supportVm.supportTicketsState.collectAsStateWithLifecycle()
    val userConsentState by supportVm.userConsentState.collectAsStateWithLifecycle()
    val dataRequestsState by supportVm.dataRequestsState.collectAsStateWithLifecycle()
    val supportBusy by supportVm.busy.collectAsStateWithLifecycle()
    val supportFeedback by supportVm.feedback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val shellScope = rememberCoroutineScope()
    val shellContext = LocalContext.current
    val hostActivity = remember(shellContext) { shellContext.findHostActivity() }
    val adPrivacyOptionsRequired by CashZoneAdsManager.privacyOptionsRequired.collectAsStateWithLifecycle()
    val adConsentMessage by CashZoneAdsManager.consentStatusMessage.collectAsStateWithLifecycle()
    var lastSuccess by remember { mutableStateOf(true) }
    var currentDest by remember { mutableStateOf(CashZoneDest.HOME) }
    var activeInfoPage by remember { mutableStateOf<InfoPageType?>(null) }
    var pendingDisputeRef by remember { mutableStateOf("") }
    var pendingSupportCategory by remember { mutableStateOf("general") }

    LaunchedEffect(feedback) {
        feedback?.let { (ok, msg) ->
            lastSuccess = ok
            snackbarHostState.showSnackbar(msg)
            vm.clearFeedback()
        }
    }
    LaunchedEffect(supportFeedback) {
        supportFeedback?.let { (ok, msg) ->
            lastSuccess = ok
            snackbarHostState.showSnackbar(msg)
            supportVm.clearFeedback()
        }
    }

    val info = activeInfoPage
    if (info != null) {
        BackHandler { activeInfoPage = null }
        InfoPagesScreen(page = info, onBack = { activeInfoPage = null })
        return
    }

    val settings = (settingsState as? UiState.Success)?.data ?: AppSettings()
    val notifications = (notifState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }
    val roleRequests = (myRoleRequestsState as? UiState.Success)?.data.orEmpty()

    if (currentDest == CashZoneDest.ADMIN) {
        if (!isAdmin) {
            currentDest = CashZoneDest.HOME
        } else {
            BackHandler { currentDest = CashZoneDest.PROFILE }
            val adminVm: AdminViewModel = viewModel(
                key = "admin_${firebaseUser.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        AdminViewModel(AdminRepository(db), SupportAndComplianceRepository(db))
                    }
                }
            )
            val adminBusy by adminVm.busy.collectAsStateWithLifecycle()
            val adminMsg by adminVm.message.collectAsStateWithLifecycle()
            val allUsers by adminVm.usersState.collectAsStateWithLifecycle()
            val allTasks by adminVm.tasksState.collectAsStateWithLifecycle()
            val allSubs by adminVm.submissionsState.collectAsStateWithLifecycle()
            val allWds by adminVm.withdrawalsState.collectAsStateWithLifecycle()
            val allRefs by adminVm.referralsState.collectAsStateWithLifecycle()
            val allAnns by adminVm.announcementsState.collectAsStateWithLifecycle()
            val auditLogs by adminVm.auditLogsState.collectAsStateWithLifecycle()
            val allCampaigns by adminVm.campaignsState.collectAsStateWithLifecycle()
            val allCampaignSubs by adminVm.campaignSubmissionsState.collectAsStateWithLifecycle()
            val allDeposits by adminVm.depositRequestsState.collectAsStateWithLifecycle()
            val allAdWallets by adminVm.adWalletsState.collectAsStateWithLifecycle()
            val allReports by adminVm.reportsState.collectAsStateWithLifecycle()
            val allRoleReqs by adminVm.roleRequestsState.collectAsStateWithLifecycle()
            val allTickets by adminVm.supportTicketsState.collectAsStateWithLifecycle()
            val allDataReqs by adminVm.dataRequestsState.collectAsStateWithLifecycle()
            val allRevenue by adminVm.revenueEntriesState.collectAsStateWithLifecycle()
            val allAdCredits by adminVm.adCreditWalletsState.collectAsStateWithLifecycle()

            LaunchedEffect(adminMsg) {
                adminMsg?.let { (ok, msg) ->
                    lastSuccess = ok
                    snackbarHostState.showSnackbar(msg)
                    adminVm.clearMessage()
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                AdminScreen(
                    settings = settings,
                    users = (allUsers as? UiState.Success)?.data.orEmpty(),
                    tasks = (allTasks as? UiState.Success)?.data.orEmpty(),
                    submissions = (allSubs as? UiState.Success)?.data.orEmpty(),
                    withdrawals = (allWds as? UiState.Success)?.data.orEmpty(),
                    referrals = (allRefs as? UiState.Success)?.data.orEmpty(),
                    announcements = (allAnns as? UiState.Success)?.data.orEmpty(),
                    auditLogs = (auditLogs as? UiState.Success)?.data.orEmpty(),
                    campaigns = (allCampaigns as? UiState.Success)?.data.orEmpty(),
                    campaignSubmissions = (allCampaignSubs as? UiState.Success)?.data.orEmpty(),
                    depositRequests = (allDeposits as? UiState.Success)?.data.orEmpty(),
                    adWallets = (allAdWallets as? UiState.Success)?.data.orEmpty(),
                    reports = (allReports as? UiState.Success)?.data.orEmpty(),
                    roleRequests = (allRoleReqs as? UiState.Success)?.data.orEmpty(),
                    supportTickets = (allTickets as? UiState.Success)?.data.orEmpty(),
                    dataRequests = (allDataReqs as? UiState.Success)?.data.orEmpty(),
                    revenueEntries = (allRevenue as? UiState.Success)?.data.orEmpty(),
                    adCreditWallets = (allAdCredits as? UiState.Success)?.data.orEmpty(),
                    busy = adminBusy,
                    onBack = { currentDest = CashZoneDest.HOME },
                    onInitializeStarterCatalog = { adminVm.initializeStarterCatalog() },
                    onSaveSettings = { adminVm.saveSettings(it) },
                    onToggleUserStatus = { adminVm.toggleUserStatus(it) },
                    onAdjustPoints = { u, d, r, done -> adminVm.adjustPoints(u, d, r, done) },
                    onSaveTask = { ex, t, desc, cat, r, url, max, act, done ->
                        adminVm.saveTask(ex, t, desc, cat, r, url, max, act, done)
                    },
                    onDeleteTask = { adminVm.deleteTask(it) },
                    onReviewSubmission = { sub, ok, note, done -> adminVm.reviewSubmission(sub, ok, note, done) },
                    onReviewReferral = { ref, ok -> adminVm.reviewReferral(ref, ok) },
                    onUpdateWithdrawal = { wd, st, note, done -> adminVm.updateWithdrawal(wd, st, note, done) },
                    onCreateAnnouncement = { t, m, p, act, done -> adminVm.createAnnouncement(t, m, p, act, done) },
                    onDeleteAnnouncement = { adminVm.deleteAnnouncement(it) },
                    onReviewDeposit = { d, ok, note, done -> adminVm.reviewDeposit(d, ok, note, done) },
                    onReviewCampaign = { c, st, note, done -> adminVm.reviewCampaign(c, st, note, done) },
                    onReviewCampaignSubmission = { s, ok, note, done -> adminVm.reviewCampaignSubmission(s, ok, note, done) },
                    onReviewRoleChange = { r, ok, note, done -> adminVm.reviewRoleChange(r, ok, note, done) },
                    onReviewReport = { rep, st, note, done -> adminVm.reviewReport(rep, st, note, done) },
                    onRespondToTicket = { t, st, reply, done -> adminVm.respondToTicket(t, st, reply, done) },
                    onReviewDataRequest = { req, st, note, done -> adminVm.reviewDataRequest(req, st, note, done) },
                    onRecordRevenue = { src, amt, ref, desc, done -> adminVm.recordRevenue(src, amt, ref, desc, done) },
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                )
            }
            return
        }
    }

    if (currentDest == CashZoneDest.NOTIFICATIONS) {
        BackHandler { currentDest = CashZoneDest.HOME }
        NotificationsScreen(
            notifications = notifications,
            onBack = { currentDest = CashZoneDest.HOME },
            onMarkRead = { vm.markNotificationRead(it) },
            onMarkAllRead = { vm.markAllNotificationsRead(notifications) },
            onDelete = { vm.deleteNotification(it) },
        )
        return
    }

    // Resolve profile first so we can gate onboarding vs Promoter Shell vs Earner Shell cleanly
    when (val pState = profileState) {
        is UiState.Loading -> {
            LoadingCenter()
            return
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(16.dp)) { ErrorBanner(pState.message) }
            return
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                LoadingCenter()
                return
            }

            if (!profile.hasSelectedRole) {
                Box(modifier = Modifier.fillMaxSize()) {
                    RoleOnboardingScreen(
                        displayName = profile.displayName,
                        busy = busy,
                        onSelectRole = { role -> vm.selectAccountRole(profile, role) },
                        onSignOut = onSignOut,
                    )
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = if (lastSuccess) EmeraldSuccess else RoseError,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                return
            }

            if (currentDest == CashZoneDest.AD_CREDITS) {
                val leaveAdCredits = {
                    val act = hostActivity
                    if (act != null && settings.adsEnabled) {
                        CashZoneAdsManager.showInterstitialIfReady(
                            activity = act,
                            onCompleted = { currentDest = CashZoneDest.EARN },
                        )
                    } else {
                        currentDest = CashZoneDest.EARN
                    }
                }
                BackHandler { leaveAdCredits() }
                Box(modifier = Modifier.fillMaxSize()) {
                    AdCreditsScreen(
                        wallet = (adCreditWalletState as? UiState.Success)?.data,
                        transactions = (adCreditTxState as? UiState.Success)?.data.orEmpty(),
                        userId = firebaseUser.uid,
                        remoteAdsEnabled = settings.adsEnabled,
                        onShowFeedback = { ok, msg ->
                            lastSuccess = ok
                            shellScope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onBack = leaveAdCredits,
                    )
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = if (lastSuccess) EmeraldSuccess else RoseError,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                return
            }

            if (currentDest == CashZoneDest.SUPPORT) {
                BackHandler { currentDest = CashZoneDest.HOME; pendingDisputeRef = ""; pendingSupportCategory = "general" }
                Box(modifier = Modifier.fillMaxSize()) {
                    SupportCentreScreen(
                        tickets = (supportTicketsState as? UiState.Success)?.data.orEmpty(),
                        initialCategory = pendingSupportCategory,
                        initialReferenceId = pendingDisputeRef,
                        busy = supportBusy,
                        onSubmitTicket = { cat, subj, msg, ref, done ->
                            supportVm.submitTicket(profile, cat, subj, msg, ref, done)
                        },
                        onBack = { currentDest = CashZoneDest.HOME; pendingDisputeRef = ""; pendingSupportCategory = "general" },
                    )
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = if (lastSuccess) EmeraldSuccess else RoseError,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                return
            }

            if (currentDest == CashZoneDest.PRIVACY_RIGHTS) {
                BackHandler { currentDest = CashZoneDest.HOME }
                Box(modifier = Modifier.fillMaxSize()) {
                    PrivacyRightsScreen(
                        consent = (userConsentState as? UiState.Success)?.data,
                        requests = (dataRequestsState as? UiState.Success)?.data.orEmpty(),
                        busy = supportBusy,
                        adPrivacyOptionsRequired = adPrivacyOptionsRequired,
                        consentStatusMessage = adConsentMessage,
                        onOpenAdPrivacyOptions = {
                            val act = hostActivity ?: return@PrivacyRightsScreen
                            CashZoneAdsManager.showPrivacyOptionsForm(act) { err ->
                                lastSuccess = false
                                shellScope.launch { snackbarHostState.showSnackbar(err) }
                            }
                        },
                        onSaveConsent = { t, p, s, m -> supportVm.saveConsent(t, p, s, m) },
                        onSubmitDataRequest = { type, details, done -> supportVm.submitDataRequest(profile, type, details, done) },
                        onBack = { currentDest = CashZoneDest.HOME },
                    )
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = if (lastSuccess) EmeraldSuccess else RoseError,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                return
            }

            if (profile.accountRole == "promoter") {
                PromoterShell(
                    firebaseUser = firebaseUser,
                    profile = profile,
                    isAdmin = isAdmin,
                    unreadNotifications = unreadCount,
                    roleRequests = roleRequests,
                    cashZoneBusy = busy,
                    snackbarHostState = snackbarHostState,
                    lastSuccess = lastSuccess,
                    onSetLastSuccess = { lastSuccess = it },
                    onRequestRoleChange = { role, reason, done -> vm.requestRoleChange(profile, role, reason, done) },
                    onNavigateNotifications = { currentDest = CashZoneDest.NOTIFICATIONS },
                    onNavigateAdmin = { currentDest = CashZoneDest.ADMIN },
                    onNavigateInfo = { activeInfoPage = it },
                    onNavigateSupport = { pendingSupportCategory = "general"; pendingDisputeRef = ""; currentDest = CashZoneDest.SUPPORT },
                    onNavigatePrivacy = { currentDest = CashZoneDest.PRIVACY_RIGHTS },
                    onSignOut = onSignOut,
                )
                return
            }

            // Default: Earner Shell (preserving existing functionality + upgraded Campaign Marketplace)
            if (currentDest != CashZoneDest.HOME) {
                BackHandler { currentDest = CashZoneDest.HOME }
            }

            val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
            val transactions = (txState as? UiState.Success)?.data.orEmpty()
            val checkIns = (checkInsState as? UiState.Success)?.data.orEmpty()
            val submissions = (subsState as? UiState.Success)?.data.orEmpty()
            val referrals = (refsState as? UiState.Success)?.data.orEmpty()
            val withdrawals = (wdState as? UiState.Success)?.data.orEmpty()
            val announcements = (annState as? UiState.Success)?.data.orEmpty()
            val activeCampaigns = (activeCampaignsState as? UiState.Success)?.data.orEmpty()
            val myCampaignSubs = (myCampaignSubsState as? UiState.Success)?.data.orEmpty()

            val bottomItems = listOf(
                CashZoneDest.HOME,
                CashZoneDest.EARN,
                CashZoneDest.TASKS,
                CashZoneDest.WALLET,
                CashZoneDest.PROFILE,
            )
            val railItems = listOf(
                CashZoneDest.HOME,
                CashZoneDest.EARN,
                CashZoneDest.TASKS,
                CashZoneDest.REFERRALS,
                CashZoneDest.WALLET,
                CashZoneDest.PROFILE,
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 680.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.statusBars,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = if (lastSuccess) EmeraldSuccess else RoseError,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    },
                    bottomBar = {
                        if (!isWide) {
                            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                bottomItems.forEach { dest ->
                                    val selected = currentDest == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentDest = dest },
                                        icon = {
                                            Icon(
                                                if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        modifier = Modifier.testTag(dest.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isWide) {
                            NavigationRail(
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                railItems.forEach { dest ->
                                    val selected = currentDest == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentDest = dest },
                                        icon = {
                                            Icon(
                                                if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag("rail_${dest.tag}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (currentDest) {
                                CashZoneDest.HOME -> HomeScreen(
                                    profile = profile,
                                    settings = settings,
                                    isAdmin = isAdmin,
                                    unreadNotifications = unreadCount,
                                    tasks = tasks,
                                    transactions = transactions,
                                    referrals = referrals,
                                    withdrawals = withdrawals,
                                    announcements = announcements,
                                    busy = busy,
                                    onClaimCheckIn = { vm.claimDailyCheckIn(profile, settings) },
                                    onNavigateEarn = { currentDest = CashZoneDest.EARN },
                                    onNavigateTasks = { currentDest = CashZoneDest.TASKS },
                                    onNavigateReferrals = { currentDest = CashZoneDest.REFERRALS },
                                    onNavigateWallet = { currentDest = CashZoneDest.WALLET },
                                    onNavigateNotifications = { currentDest = CashZoneDest.NOTIFICATIONS },
                                    onNavigateAdmin = { currentDest = CashZoneDest.ADMIN },
                                )
                                CashZoneDest.EARN -> EarnScreen(
                                    profile = profile,
                                    settings = settings,
                                    checkIns = checkIns,
                                    adCreditWallet = (adCreditWalletState as? UiState.Success)?.data,
                                    remoteAdsEnabled = settings.adsEnabled,
                                    busy = busy,
                                    onClaimCheckIn = { vm.claimDailyCheckIn(profile, settings) },
                                    onNavigateTasks = { currentDest = CashZoneDest.TASKS },
                                    onNavigateReferrals = { currentDest = CashZoneDest.REFERRALS },
                                    onOpenAdCredits = { currentDest = CashZoneDest.AD_CREDITS },
                                )
                                CashZoneDest.TASKS -> TasksScreen(
                                    profile = profile,
                                    settings = settings,
                                    campaigns = activeCampaigns,
                                    campaignSubmissions = myCampaignSubs,
                                    tasks = tasks,
                                    submissions = submissions,
                                    busy = busy,
                                    remoteAdsEnabled = settings.adsEnabled,
                                    onSubmitCampaignProof = { campaign, text, url, done ->
                                        vm.submitCampaignProof(campaign, profile, settings, text, url, done)
                                    },
                                    onReportCampaign = { campaign, reason, done ->
                                        vm.reportCampaign(campaign, reason, done)
                                    },
                                    onSubmitProof = { task, text, url, done ->
                                        vm.submitTaskProof(task, profile, text, url, done)
                                    },
                                    onOpenDispute = { campId ->
                                        pendingSupportCategory = "campaign_dispute"
                                        pendingDisputeRef = campId
                                        currentDest = CashZoneDest.SUPPORT
                                    },
                                )
                                CashZoneDest.REFERRALS -> ReferralsScreen(
                                    profile = profile,
                                    settings = settings,
                                    referrals = referrals,
                                    busy = busy,
                                    onApplyCode = { code, done -> vm.applyReferralCode(profile, code, settings, done) },
                                    onNotify = { msg ->
                                        lastSuccess = true
                                        shellScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                                CashZoneDest.WALLET -> WalletScreen(
                                    profile = profile,
                                    settings = settings,
                                    transactions = transactions,
                                    withdrawals = withdrawals,
                                    busy = busy,
                                    onRequestWithdrawal = { method, detail, amountKes, done ->
                                        vm.requestWithdrawal(profile, settings, method, detail, amountKes, done)
                                    }
                                )
                                CashZoneDest.PROFILE -> ProfileScreen(
                                    profile = profile,
                                    isAdmin = isAdmin,
                                    unreadNotifications = unreadCount,
                                    roleRequests = roleRequests,
                                    busy = busy,
                                    onUpdateDisplayName = { name, done -> vm.updateDisplayName(name, done) },
                                    onRequestRoleChange = { role, reason, done -> vm.requestRoleChange(profile, role, reason, done) },
                                    onNavigateReferrals = { currentDest = CashZoneDest.REFERRALS },
                                    onNavigateNotifications = { currentDest = CashZoneDest.NOTIFICATIONS },
                                    onNavigateInfo = { activeInfoPage = it },
                                    onNavigateSupport = { pendingSupportCategory = "general"; pendingDisputeRef = ""; currentDest = CashZoneDest.SUPPORT },
                                    onNavigatePrivacy = { currentDest = CashZoneDest.PRIVACY_RIGHTS },
                                    onNavigateAdmin = { currentDest = CashZoneDest.ADMIN },
                                    onSignOut = onSignOut,
                                )
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun PromoterShell(
    firebaseUser: FirebaseUser,
    profile: UserProfile,
    isAdmin: Boolean,
    unreadNotifications: Int,
    roleRequests: List<RoleChangeRequest>,
    cashZoneBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    lastSuccess: Boolean,
    onSetLastSuccess: (Boolean) -> Unit,
    onRequestRoleChange: (String, String, () -> Unit) -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onNavigateInfo: (InfoPageType) -> Unit,
    onNavigateSupport: () -> Unit,
    onNavigatePrivacy: () -> Unit,
    onSignOut: () -> Unit,
) {
    val promoterVm: PromoterViewModel = viewModel(
        key = "promoter_${firebaseUser.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                PromoterViewModel(PromoterRepository(db), firebaseUser.uid, profile.displayName)
            }
        }
    )

    val pProfileState by promoterVm.promoterProfileState.collectAsStateWithLifecycle()
    val adWalletState by promoterVm.adWalletState.collectAsStateWithLifecycle()
    val adTxState by promoterVm.adTransactionsState.collectAsStateWithLifecycle()
    val depositsState by promoterVm.depositRequestsState.collectAsStateWithLifecycle()
    val campaignsState by promoterVm.campaignsState.collectAsStateWithLifecycle()
    val subsState by promoterVm.submissionsState.collectAsStateWithLifecycle()
    val busy by promoterVm.busy.collectAsStateWithLifecycle()
    val feedback by promoterVm.feedback.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        feedback?.let { (ok, msg) ->
            onSetLastSuccess(ok)
            snackbarHostState.showSnackbar(msg)
            promoterVm.clearFeedback()
        }
    }

    var dest by remember { mutableStateOf(PromoterDest.DASHBOARD) }
    var openComposer by remember { mutableStateOf(false) }

    if (dest != PromoterDest.DASHBOARD) {
        BackHandler { dest = PromoterDest.DASHBOARD }
    }

    val promoterProfile = (pProfileState as? UiState.Success)?.data
    val adWallet = (adWalletState as? UiState.Success)?.data
    val adTxs = (adTxState as? UiState.Success)?.data.orEmpty()
    val deposits = (depositsState as? UiState.Success)?.data.orEmpty()
    val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
    val submissions = (subsState as? UiState.Success)?.data.orEmpty()

    val navItems = PromoterDest.entries

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (lastSuccess) EmeraldSuccess else RoseError,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        navItems.forEach { item ->
                            val selected = dest == item
                            NavigationBarItem(
                                selected = selected,
                                onClick = { dest = item },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = dest == item
                            NavigationRailItem(
                                selected = selected,
                                onClick = { dest = item },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("rail_${item.tag}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (dest) {
                        PromoterDest.DASHBOARD -> PromoterDashboardScreen(
                            profile = profile,
                            promoterProfile = promoterProfile,
                            adWallet = adWallet,
                            campaigns = campaigns,
                            submissions = submissions,
                            isAdmin = isAdmin,
                            unreadNotifications = unreadNotifications,
                            onCreateCampaign = {
                                openComposer = true
                                dest = PromoterDest.CAMPAIGNS
                            },
                            onDepositFunds = { dest = PromoterDest.WALLET },
                            onViewCampaigns = { dest = PromoterDest.CAMPAIGNS },
                            onNavigateNotifications = onNavigateNotifications,
                            onNavigateAdmin = onNavigateAdmin,
                        )
                        PromoterDest.CAMPAIGNS -> PromoterCampaignsScreen(
                            profile = profile,
                            promoterProfile = promoterProfile,
                            adWallet = adWallet,
                            campaigns = campaigns,
                            submissions = submissions,
                            busy = busy,
                            openComposerInitially = openComposer,
                            onConsumedOpenComposer = { openComposer = false },
                            onSaveCampaign = { ex, biz, title, desc, plat, type, url, instr, img, rew, qty, days, submit, disclosed, done ->
                                promoterVm.saveCampaign(
                                    profile = profile,
                                    existingDraft = ex,
                                    businessName = biz,
                                    title = title,
                                    description = desc,
                                    platform = plat,
                                    campaignType = type,
                                    targetUrl = url,
                                    instructions = instr,
                                    imageUrl = img,
                                    rewardPerParticipantKes = rew,
                                    requiredParticipants = qty,
                                    durationDays = days,
                                    submitForApproval = submit,
                                    sponsoredDisclosureConfirmed = disclosed,
                                    onDone = done,
                                )
                            },
                            onTogglePause = { promoterVm.toggleCampaignPause(it) },
                            onCancelCampaign = { c, done -> promoterVm.cancelCampaign(c, done) },
                        )
                        PromoterDest.WALLET -> PromoterWalletScreen(
                            adWallet = adWallet,
                            depositRequests = deposits,
                            transactions = adTxs,
                            busy = busy,
                            onSubmitDeposit = { phone, amt, ref, done ->
                                promoterVm.submitDepositRequest(profile, phone, amt, ref, done)
                            },
                        )
                        PromoterDest.PROFILE -> PromoterProfileScreen(
                            profile = profile,
                            promoterProfile = promoterProfile,
                            isAdmin = isAdmin,
                            unreadNotifications = unreadNotifications,
                            roleRequests = roleRequests,
                            busy = busy || cashZoneBusy,
                            onUpdateBusinessProfile = { name, cat, url, phone, bio, done ->
                                promoterVm.updateBusinessProfile(name, cat, url, phone, bio, done)
                            },
                            onRequestRoleChange = onRequestRoleChange,
                            onNavigateNotifications = onNavigateNotifications,
                            onNavigateInfo = onNavigateInfo,
                            onNavigateSupport = onNavigateSupport,
                            onNavigatePrivacy = onNavigatePrivacy,
                            onNavigateAdmin = onNavigateAdmin,
                            onSignOut = onSignOut,
                        )
                    }
                }
            }
        }
    }
}
