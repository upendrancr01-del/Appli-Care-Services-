package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.CustomerDispatchHelper
import com.example.data.AppliCareDatabase
import com.example.data.AppliCareRepository
import com.example.data.LanguagePreferences
import com.example.data.NotificationHelper
import com.example.data.UserSession
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.model.AppRole
import com.example.model.UiState
import com.example.ui.components.AiHelpBottomSheet
import com.example.ui.components.AppliCareTopBar
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.SosAlertDialog
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookingFlowScreen
import com.example.ui.screens.CustomerBookingsScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.TechnicianPortalScreen
import com.example.ui.theme.AppliCareTheme
import com.example.viewmodel.AppliCareViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        setContent {
            AppliCareTheme {
                AppliCareRoot()
            }
        }
    }
}

@Composable
private fun AppliCareRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val preAuthLang by languagePrefs.languageFlow.collectAsState(initial = AppLanguage.EN)
    val sessionState by languagePrefs.sessionFlow.collectAsState(initial = null)

    val session = sessionState
    if (session == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (!session.isLoggedIn) {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(preAuthLang)) {
            AuthScreen(
                language = preAuthLang,
                onToggleLanguage = {
                    val next = if (preAuthLang == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
                    scope.launch { languagePrefs.setLanguage(next) }
                },
                onCustomerPhoneLoginSuccess = { phone, displayName, email ->
                    scope.launch {
                        languagePrefs.signInCustomerWithPhone(phone, displayName, email)
                    }
                },
                onCustomerSkipAsGuest = {
                    scope.launch {
                        languagePrefs.continueCustomerAsGuest()
                    }
                },
                onPartnerLoginSuccess = { tech ->
                    scope.launch {
                        languagePrefs.signInAsTechnician(tech.id, tech.phone, tech.name)
                    }
                },
                onAdminLoginSuccess = { worker ->
                    scope.launch {
                        languagePrefs.signInAsAdminOrStaff(worker.id, worker.phone, worker.name, worker.isOwner)
                    }
                }
            )
        }
    } else {
        key(session.userId, session.portalRole) {
            AuthenticatedAppliCareApp(
                session = session,
                languagePrefs = languagePrefs
            )
        }
    }
}

@Composable
private fun AuthenticatedAppliCareApp(
    session: UserSession,
    languagePrefs: LanguagePreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: AppliCareViewModel = viewModel(
        key = "${session.userId}_${session.portalRole.name}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = AppliCareDatabase.getInstance(app.applicationContext)
                val repo = AppliCareRepository(db)
                AppliCareViewModel(repo, languagePrefs, session)
            }
        }
    )

    val portalRole = viewModel.portalRole
    val language by viewModel.language.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val customerBookingsState by viewModel.customerBookings.collectAsStateWithLifecycle()
    val techJobsState by viewModel.technicianJobs.collectAsStateWithLifecycle()
    val adminBookingsState by viewModel.adminBookings.collectAsStateWithLifecycle()
    val techniciansState by viewModel.technicians.collectAsStateWithLifecycle()
    val currentTechState by viewModel.currentTechnician.collectAsStateWithLifecycle()
    val officeWorkersState by viewModel.officeWorkers.collectAsStateWithLifecycle()
    val supportTicketsForAdminState by viewModel.supportTicketsForAdmin.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val otpSession by viewModel.otpSession.collectAsStateWithLifecycle()
    val bookingDraft by viewModel.bookingDraft.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val lastBookedForDispatch by viewModel.lastBookedForDispatch.collectAsStateWithLifecycle()
    val helpMessages by viewModel.helpMessages.collectAsStateWithLifecycle()
    val helpUiState by viewModel.helpUiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showBookingFlow by rememberSaveable { mutableStateOf(false) }
    var showNotificationsSheet by rememberSaveable { mutableStateOf(false) }
    var showAiHelpSheet by rememberSaveable { mutableStateOf(false) }
    var showSosDialog by rememberSaveable { mutableStateOf(false) }
    var customerTab by rememberSaveable { mutableIntStateOf(0) } // 0=Home, 1=Bookings, 2=Account

    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.readFlag }
    val profile = (profileState as? UiState.Success)?.data
    val currentTech = (currentTechState as? UiState.Success)?.data

    LaunchedEffect(notifications) {
        viewModel.syncIncomingNotificationsToSystemTray(context, notifications)
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    CompositionLocalProvider(LocalAppStrings provides stringsFor(language)) {
        val strings = LocalAppStrings.current

        if (showBookingFlow && portalRole == AppRole.CUSTOMER) {
            BookingFlowScreen(
                language = language,
                draft = bookingDraft,
                userProfile = profile,
                otpSession = otpSession,
                onSendOtp = { phone -> viewModel.sendOtp(context, phone) },
                onVerifyOtp = { code -> viewModel.verifyOtp(code) },
                onCaptureLiveLocation = { viewModel.captureLiveLocation(context) },
                onUpdateDraft = viewModel::updateDraft,
                onBack = { showBookingFlow = false },
                onConfirmBooking = { phone ->
                    viewModel.submitBooking(context, phone) {
                        showBookingFlow = false
                        customerTab = 1
                    }
                }
            )
            return@CompositionLocalProvider
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                when (portalRole) {
                    AppRole.CUSTOMER -> AppliCareTopBar(
                        language = language,
                        unreadCount = unreadCount,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onOpenNotifications = { showNotificationsSheet = true },
                        onOpenHelp = { showAiHelpSheet = true },
                        onOpenSos = { showSosDialog = true }
                    )
                    AppRole.TECHNICIAN -> AppliCareTopBar(
                        language = language,
                        unreadCount = unreadCount,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onOpenNotifications = { showNotificationsSheet = true },
                        titleOverride = strings.partnerAppName,
                        subtitleOverride = "${session.displayName} • +91 ${session.phone}",
                        onOpenHelp = { showAiHelpSheet = true },
                        onOpenSos = { showSosDialog = true },
                        onSignOut = { scope.launch { languagePrefs.signOut() } }
                    )
                    AppRole.ADMIN -> AppliCareTopBar(
                        language = language,
                        unreadCount = unreadCount,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onOpenNotifications = { showNotificationsSheet = true },
                        titleOverride = strings.adminAppName,
                        subtitleOverride = "${session.displayName} • +91 ${session.phone}",
                        onSignOut = { scope.launch { languagePrefs.signOut() } }
                    )
                }
            },
            bottomBar = {
                if (portalRole == AppRole.CUSTOMER) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = customerTab == 0,
                            onClick = { customerTab = 0 },
                            icon = { Icon(Icons.Rounded.HomeRepairService, contentDescription = strings.navHome) },
                            label = { Text(strings.navHome) },
                            modifier = Modifier.testTag("nav_services")
                        )
                        NavigationBarItem(
                            selected = customerTab == 1,
                            onClick = { customerTab = 1 },
                            icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = strings.navBookings) },
                            label = { Text(strings.navBookings) },
                            modifier = Modifier.testTag("nav_bookings")
                        )
                        NavigationBarItem(
                            selected = customerTab == 2,
                            onClick = { customerTab = 2 },
                            icon = { Icon(Icons.Rounded.Person, contentDescription = strings.navProfile) },
                            label = { Text(strings.navProfile) },
                            modifier = Modifier.testTag("nav_account")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 720.dp)) {
                    when (portalRole) {
                        AppRole.CUSTOMER -> {
                            when (customerTab) {
                                0 -> CustomerHomeScreen(
                                    language = language,
                                    userProfile = profile,
                                    otpSession = otpSession,
                                    onSendOtp = { phone -> viewModel.sendOtp(context, phone) },
                                    onVerifyOtp = { code -> viewModel.verifyOtp(code) },
                                    onOpenHelp = { showAiHelpSheet = true },
                                    onOpenSos = { showSosDialog = true },
                                    onSelectAppliance = { appliance ->
                                        viewModel.startBookingFor(appliance)
                                        showBookingFlow = true
                                    }
                                )
                                1 -> CustomerBookingsScreen(
                                    language = language,
                                    bookingsState = customerBookingsState,
                                    onPayBooking = { booking, method ->
                                        viewModel.payBookingBill(context, booking, method)
                                    },
                                    onCancelBooking = { booking ->
                                        viewModel.cancelBooking(context, booking)
                                    },
                                    onRespondEstimate = { booking, approve ->
                                        viewModel.respondToTechnicianEstimate(context, booking, approve)
                                    },
                                    onSubmitReview = viewModel::submitReview
                                )
                                else -> AccountScreen(
                                    language = language,
                                    userProfile = profile,
                                    otpSession = otpSession,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSaveProfileDetails = viewModel::updateCustomerProfileDetails,
                                    onSendOtp = { phone -> viewModel.sendOtp(context, phone) },
                                    onVerifyOtp = { code -> viewModel.verifyOtp(code) },
                                    onSignOut = {
                                        scope.launch { languagePrefs.signOut() }
                                    }
                                )
                            }
                        }
                        AppRole.TECHNICIAN -> {
                            TechnicianPortalScreen(
                                language = language,
                                partnerName = session.displayName,
                                partnerPhone = session.phone,
                                technicianProfile = currentTech,
                                techJobsState = techJobsState,
                                onOpenHelp = { showAiHelpSheet = true },
                                onOpenSos = { showSosDialog = true },
                                onUpdatePartnerPhotoAndKyc = { profilePath, aadhaarPath, panPath, passbookPath ->
                                    viewModel.updatePartnerPhotoAndKyc(profilePath, aadhaarPath, panPath, passbookPath)
                                },
                                onStartJobWithSelfie = { booking, selfiePath ->
                                    viewModel.startTechnicianJobWithSelfie(context, booking, selfiePath)
                                },
                                onSendEstimate = { booking, diagnosed, items, extra, notes ->
                                    viewModel.sendTechnicianEstimate(context, booking, diagnosed, items, extra, notes)
                                },
                                onUpdateJob = { booking, status, parts, extra, notes, moveCloser ->
                                    viewModel.updateTechnicianJob(
                                        context = context,
                                        booking = booking,
                                        newStatus = status,
                                        partsCharge = parts,
                                        extraWorkCharge = extra,
                                        partsNotes = notes,
                                        moveCloser = moveCloser
                                    )
                                }
                            )
                        }
                        AppRole.ADMIN -> {
                            AdminPanelScreen(
                                language = language,
                                adminName = session.displayName,
                                adminPhone = session.phone,
                                isOwnerAdmin = session.isOwnerAdmin,
                                adminBookingsState = adminBookingsState,
                                techniciansState = techniciansState,
                                officeWorkersState = officeWorkersState,
                                supportTicketsState = supportTicketsForAdminState,
                                onAssignTech = { booking, tech ->
                                    viewModel.adminAssignTech(context, booking, tech)
                                },
                                onAddApprovedTechnician = viewModel::addApprovedTechnician,
                                onApproveTechnician = viewModel::approveTechnician,
                                onRejectOrToggleTechnician = viewModel::rejectOrToggleTechnician,
                                onAddOfficeWorker = viewModel::addOfficeWorker,
                                onToggleOfficeWorkerActive = viewModel::toggleOfficeWorkerActive,
                                onSendPush = { recipientId, tEn, tHi, bEn, bHi ->
                                    viewModel.sendCustomPushNotification(
                                        context = context,
                                        recipientId = recipientId,
                                        titleEn = tEn,
                                        titleHi = tHi,
                                        bodyEn = bEn,
                                        bodyHi = bHi
                                    )
                                },
                                onResolveSupportTicket = viewModel::resolveSupportTicket
                            )
                        }
                    }
                }
            }
        }

        if (showNotificationsSheet) {
            NotificationsSheet(
                notifications = notifications,
                language = language,
                onMarkAllRead = { viewModel.markNotificationsRead(notifications) },
                onDismiss = { showNotificationsSheet = false }
            )
        }

        if (showAiHelpSheet && portalRole != AppRole.ADMIN) {
            val activeAssignedBooking = if (portalRole == AppRole.CUSTOMER) {
                val list = (customerBookingsState as? UiState.Success)?.data.orEmpty()
                list.firstOrNull {
                    it.assignedTechPhone.isNotBlank() &&
                        it.status != com.example.model.BookingStatus.CANCELLED.name &&
                        it.status != com.example.model.BookingStatus.COMPLETED.name
                } ?: list.firstOrNull { it.assignedTechPhone.isNotBlank() }
            } else null

            AiHelpBottomSheet(
                language = language,
                portalRole = portalRole,
                messages = helpMessages,
                uiState = helpUiState,
                assignedTechName = activeAssignedBooking?.assignedTechName.orEmpty(),
                assignedTechPhone = activeAssignedBooking?.assignedTechPhone.orEmpty(),
                onSendMessage = { txt -> viewModel.sendAiHelpMessage(context, txt) },
                onDismiss = { showAiHelpSheet = false }
            )
        }

        if (showSosDialog && portalRole != AppRole.ADMIN) {
            SosAlertDialog(
                onSendSos = { note -> viewModel.sendSosAlert(context, note) },
                onDismiss = { showSosDialog = false }
            )
        }

        lastBookedForDispatch?.let { booked ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissBookingDispatchDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = { Text(strings.bookingConfirmedDialogTitle) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${booked.applianceEnum.title(language)} • ${booked.scheduledDate} (${booked.timeSlot})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "₹${booked.totalAmount} (${booked.paymentStatusEnum.label(strings)})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.sendDetailsToOwnerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.sendDetailsToOwnerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    CustomerDispatchHelper.sendViaWhatsApp(context, booked, language)
                                    viewModel.dismissBookingDispatchDialog()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    CustomerDispatchHelper.sendViaSms(context, booked, language)
                                    viewModel.dismissBookingDispatchDialog()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SMS", maxLines = 1)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.dismissBookingDispatchDialog() }) {
                        Text(strings.closeBtn)
                    }
                }
            )
        }
    }
}
