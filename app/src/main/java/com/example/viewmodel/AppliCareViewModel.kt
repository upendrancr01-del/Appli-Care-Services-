package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AppliCareAiService
import com.example.ai.HelpChatMessage
import com.example.auth.LocalOtpAuth
import com.example.data.AppliCareRepository
import com.example.data.LanguagePreferences
import com.example.data.LocationHelper
import com.example.data.NotificationHelper
import com.example.data.UserSession
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.model.AppNotification
import com.example.model.AppRole
import com.example.model.ApplianceType
import com.example.model.Booking
import com.example.model.BookingStatus
import com.example.model.EstimatePartItem
import com.example.model.OfficeWorker
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.PricingConstants
import com.example.model.SlotCatalog
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.model.SupportTicketType
import com.example.model.Technician
import com.example.model.TechnicianApprovalStatus
import com.example.model.UiState
import com.example.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

data class OtpSession(
    val phone: String = "",
    val generatedCode: String = "",
    val sent: Boolean = false,
    val errorMsg: String? = null
)

data class BookingDraft(
    val appliance: ApplianceType = ApplianceType.WASHING_MACHINE_SEMI,
    val customerName: String = "",
    val customerEmail: String = "",
    val issueDescription: String = "",
    val scheduledDate: String = defaultDateStrings().first(),
    val timeSlot: String = SlotCatalog.nineToSixSlots.first().slotText,
    val address: String = "",
    val landmark: String = "",
    val lat: Double = 28.6139,
    val lng: Double = 77.2090,
    val detectedAreaText: String = "",
    val autoGpsCapturing: Boolean = false,
    val locationShared: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.UPI,
    val submitting: Boolean = false,
    val errorMessage: String? = null
)

fun defaultDateStrings(): List<String> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    return (0..6).map { offset ->
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, offset)
        fmt.format(c.time)
    }
}

class AppliCareViewModel(
    private val repository: AppliCareRepository,
    private val prefs: LanguagePreferences,
    val session: UserSession
) : ViewModel() {

    private val currentUserId: String = session.userId
    val portalRole: AppRole = session.portalRole

    private val _language = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _otpSession = MutableStateFlow(OtpSession(phone = session.phone))
    val otpSession: StateFlow<OtpSession> = _otpSession.asStateFlow()

    private val _bookingDraft = MutableStateFlow(
        BookingDraft(
            customerName = if (session.isGuest) "" else session.displayName,
            customerEmail = session.email
        )
    )
    val bookingDraft: StateFlow<BookingDraft> = _bookingDraft.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _lastBookedForDispatch = MutableStateFlow<Booking?>(null)
    val lastBookedForDispatch: StateFlow<Booking?> = _lastBookedForDispatch.asStateFlow()

    private val _helpMessages = MutableStateFlow<List<HelpChatMessage>>(emptyList())
    val helpMessages: StateFlow<List<HelpChatMessage>> = _helpMessages.asStateFlow()

    private val _helpUiState = MutableStateFlow<UiState<Boolean>>(UiState.Success(false))
    val helpUiState: StateFlow<UiState<Boolean>> = _helpUiState.asStateFlow()

    private var seenNotificationIds = mutableSetOf<String>()
    private var initialNotifsLoaded = false

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("ObserveUserProfile")

    val customerBookings: StateFlow<UiState<List<Booking>>> =
        if (portalRole == AppRole.CUSTOMER) {
            repository.observeCustomerBookings(currentUserId).toUiState("ObserveCustomerBookings")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val technicianJobs: StateFlow<UiState<List<Booking>>> =
        if (portalRole == AppRole.TECHNICIAN && session.technicianId.isNotBlank()) {
            repository.observeAssignedBookingsForTechnician(session.technicianId)
                .toUiState("ObserveTechnicianJobs")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val adminBookings: StateFlow<UiState<List<Booking>>> =
        if (portalRole == AppRole.ADMIN) {
            repository.observeAdminBookings().toUiState("ObserveAdminBookings")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val technicians: StateFlow<UiState<List<Technician>>> =
        if (portalRole == AppRole.ADMIN) {
            repository.observeTechnicians().toUiState("ObserveTechnicians")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val currentTechnician: StateFlow<UiState<Technician?>> =
        if (portalRole == AppRole.TECHNICIAN && session.technicianId.isNotBlank()) {
            repository.observeTechnicianById(session.technicianId).toUiState("ObserveCurrentTechnician")
        } else {
            MutableStateFlow(UiState.Success(null))
        }

    val officeWorkers: StateFlow<UiState<List<OfficeWorker>>> =
        if (portalRole == AppRole.ADMIN) {
            repository.observeOfficeWorkers().toUiState("ObserveOfficeWorkers")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val supportTicketsForAdmin: StateFlow<UiState<List<SupportTicket>>> =
        if (portalRole == AppRole.ADMIN) {
            repository.observeAllSupportTickets().toUiState("ObserveSupportTickets")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val userSupportTickets: StateFlow<UiState<List<SupportTicket>>> =
        if (portalRole != AppRole.ADMIN) {
            repository.observeSupportTicketsForUser(currentUserId).toUiState("ObserveUserTickets")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId)
            .toUiState("ObserveNotifications")

    init {
        viewModelScope.launch {
            val savedLang = prefs.languageFlow.first()
            _language.value = savedLang
            repository.ensureUserProfile(
                userId = currentUserId,
                displayName = session.displayName.ifBlank { "Customer" },
                age = session.age,
                email = session.email,
                phone = session.phone,
                phoneVerified = !session.isGuest && session.phone.length == 10,
                preferredLanguage = savedLang
            )
        }
        viewModelScope.launch {
            userProfile.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val profile = state.data
                    val cur = _bookingDraft.value
                    _bookingDraft.value = cur.copy(
                        customerName = if (cur.customerName.isBlank() && !session.isGuest && profile.displayName != "Customer") {
                            profile.displayName
                        } else cur.customerName,
                        customerEmail = if (cur.customerEmail.isBlank() && profile.email.isNotBlank()) {
                            profile.email
                        } else cur.customerEmail,
                        address = if (cur.address.isBlank() && profile.savedAddress.isNotBlank()) {
                            profile.savedAddress
                        } else cur.address,
                        lat = if (!cur.locationShared) profile.savedLat else cur.lat,
                        lng = if (!cur.locationShared) profile.savedLng else cur.lng
                    )
                    if (profile.phone.isNotBlank() && _otpSession.value.phone.isBlank()) {
                        _otpSession.value = _otpSession.value.copy(phone = profile.phone)
                    }
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w("AppliCareVM", "$tag error", error)
                emit(UiState.Error(error.message ?: "Unable to load data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
        setLanguage(next)
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        viewModelScope.launch {
            prefs.setLanguage(lang)
            repository.updateUserProfile(userId = currentUserId, preferredLanguage = lang)
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun dismissBookingDispatchDialog() {
        _lastBookedForDispatch.value = null
    }

    fun updateCustomerProfileDetails(name: String, email: String) {
        val strings = stringsFor(_language.value)
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        if (cleanName.length < 2 || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            _bannerMessage.value = strings.customerDetailsRequiredError
            return
        }
        viewModelScope.launch {
            repository.updateUserProfile(
                userId = currentUserId,
                displayName = cleanName,
                email = cleanEmail
            )
            prefs.updateCustomerSessionDetails(cleanName, cleanEmail)
            _bookingDraft.value = _bookingDraft.value.copy(
                customerName = cleanName,
                customerEmail = cleanEmail
            )
            _bannerMessage.value = strings.profileSavedMsg
        }
    }

    fun captureLiveLocation(context: Context) {
        if (!LocationHelper.hasLocationPermission(context)) return
        viewModelScope.launch {
            _bookingDraft.value = _bookingDraft.value.copy(autoGpsCapturing = true)
            val captured = LocationHelper.fetchCurrentLocation(context)
            if (captured != null) {
                _bookingDraft.value = _bookingDraft.value.copy(
                    lat = captured.lat,
                    lng = captured.lng,
                    detectedAreaText = captured.addressText,
                    locationShared = true,
                    autoGpsCapturing = false
                )
                repository.updateUserProfile(
                    userId = currentUserId,
                    savedLat = captured.lat,
                    savedLng = captured.lng
                )
            } else {
                _bookingDraft.value = _bookingDraft.value.copy(autoGpsCapturing = false)
            }
        }
    }

    fun sendOtp(context: Context, rawPhone: String) {
        val strings = stringsFor(_language.value)
        val result = LocalOtpAuth.generateAndNotifyOtp(context, rawPhone, _language.value)
        result.onSuccess { (cleanPhone, code) ->
            _otpSession.value = OtpSession(
                phone = cleanPhone,
                generatedCode = code,
                sent = true,
                errorMsg = null
            )
            _bannerMessage.value = "${strings.otpSentMessage}: $code"
        }.onFailure { err ->
            _otpSession.value = _otpSession.value.copy(errorMsg = err.message ?: strings.phoneRequiredError)
        }
    }

    fun verifyOtp(enteredOtp: String, onVerified: () -> Unit = {}) {
        val sessionOtp = _otpSession.value
        val strings = stringsFor(_language.value)
        if (enteredOtp.trim() == sessionOtp.generatedCode && sessionOtp.generatedCode.isNotBlank()) {
            viewModelScope.launch {
                val res = repository.updateUserProfile(
                    userId = currentUserId,
                    phone = sessionOtp.phone,
                    phoneVerified = true
                )
                if (res.isSuccess) {
                    prefs.updateSessionPhone(sessionOtp.phone)
                    _otpSession.value = OtpSession(phone = sessionOtp.phone, sent = false)
                    _bookingDraft.value = _bookingDraft.value.copy(errorMessage = null)
                    _bannerMessage.value = strings.otpVerifiedBadge
                    onVerified()
                } else {
                    _otpSession.value = sessionOtp.copy(errorMsg = res.exceptionOrNull()?.message)
                }
            }
        } else {
            _otpSession.value = sessionOtp.copy(errorMsg = strings.otpInvalidMessage)
        }
    }

    fun startBookingFor(appliance: ApplianceType) {
        val existingProfile = (userProfile.value as? UiState.Success)?.data
        val defaultName = existingProfile?.displayName?.takeIf {
            it.isNotBlank() && it != "Customer" && it != "Guest Customer"
        } ?: session.displayName.takeIf { it.isNotBlank() && it != "Guest Customer" } ?: ""
        val defaultEmail = existingProfile?.email?.takeIf { it.isNotBlank() } ?: session.email

        _bookingDraft.value = BookingDraft(
            appliance = appliance,
            customerName = defaultName,
            customerEmail = defaultEmail,
            address = existingProfile?.savedAddress ?: _bookingDraft.value.address,
            lat = existingProfile?.savedLat ?: _bookingDraft.value.lat,
            lng = existingProfile?.savedLng ?: _bookingDraft.value.lng,
            locationShared = _bookingDraft.value.locationShared
        )
    }

    fun updateDraft(transform: (BookingDraft) -> BookingDraft) {
        _bookingDraft.value = transform(_bookingDraft.value)
    }

    fun submitBooking(
        context: Context,
        phoneOverride: String,
        onBooked: (String) -> Unit
    ) {
        val draft = _bookingDraft.value
        val profile = (userProfile.value as? UiState.Success)?.data
        val strings = stringsFor(_language.value)
        val cleanInputPhone = phoneOverride.filter { it.isDigit() }.takeLast(10)
        val effectivePhone = cleanInputPhone.ifBlank { profile?.phone ?: "" }

        if (effectivePhone.length < 10) {
            _bookingDraft.value = draft.copy(errorMessage = strings.phoneRequiredError)
            return
        }
        val isPhoneVerified = profile?.phoneVerified == true && profile.phone == effectivePhone
        if (!isPhoneVerified) {
            _bookingDraft.value = draft.copy(errorMessage = strings.verifyPhoneToBookError)
            return
        }

        val effectiveName = draft.customerName.trim().ifBlank {
            profile.displayName.takeIf { it != "Customer" && it != "Guest Customer" } ?: ""
        }
        val effectiveEmail = draft.customerEmail.trim().ifBlank { profile.email }

        if (effectiveName.length < 2 || !effectiveEmail.contains("@") || !effectiveEmail.contains(".")) {
            _bookingDraft.value = draft.copy(errorMessage = strings.customerDetailsRequiredError)
            return
        }

        if (draft.address.trim().length < 5) {
            _bookingDraft.value = draft.copy(errorMessage = strings.serviceAddressLabel)
            return
        }

        _bookingDraft.value = draft.copy(submitting = true, errorMessage = null)
        viewModelScope.launch {
            val appliance = draft.appliance
            val subtotal = appliance.subtotal
            val isInstantPay = draft.paymentMethod != PaymentMethod.PAY_ON_VISIT
            val gstAmount = if (isInstantPay) PricingConstants.calculateGst(subtotal) else 0L
            val totalAmount = subtotal + gstAmount
            val payStatus = if (isInstantPay) PaymentStatus.PARTIAL else PaymentStatus.PENDING
            val payRef = if (isInstantPay) "PAY_AC_${System.currentTimeMillis().toString().takeLast(6)}" else ""

            val booking = Booking(
                customerId = currentUserId,
                customerName = effectiveName,
                customerEmail = effectiveEmail,
                customerPhone = effectivePhone,
                customerAddress = draft.address.trim(),
                customerLandmark = draft.landmark.trim(),
                customerLat = draft.lat,
                customerLng = draft.lng,
                applianceType = appliance.name,
                issueDescription = draft.issueDescription.trim(),
                scheduledDate = draft.scheduledDate,
                timeSlot = draft.timeSlot,
                status = BookingStatus.BOOKED.name,
                visitCharge = appliance.basePrice,
                serviceCharge = appliance.serviceCharge,
                gstAmount = gstAmount,
                totalAmount = totalAmount,
                paymentStatus = payStatus.name,
                paymentMethod = draft.paymentMethod.name,
                paymentRef = payRef
            )

            val result = repository.createBooking(currentUserId, booking)
            if (result.isSuccess) {
                val newBookingId = result.getOrThrow()
                repository.updateUserProfile(
                    userId = currentUserId,
                    displayName = effectiveName,
                    email = effectiveEmail,
                    phone = effectivePhone,
                    phoneVerified = true,
                    savedAddress = draft.address.trim(),
                    savedLat = draft.lat,
                    savedLng = draft.lng
                )
                prefs.updateCustomerSessionDetails(effectiveName, effectiveEmail)
                dispatchBilingualNotification(
                    context = context,
                    recipientId = currentUserId,
                    bookingId = newBookingId,
                    titleEn = "Booking Sent to Appli Care Admin • ${appliance.titleEn}",
                    titleHi = "बुकिंग Appli Care एडमिन को भेजी गई • ${appliance.titleHi}",
                    bodyEn = "Slot ${draft.timeSlot} on ${draft.scheduledDate} • Total ₹$totalAmount. Admin will assign a verified Partner shortly.",
                    bodyHi = "${draft.scheduledDate} को ${draft.timeSlot} स्लॉट बुक हुआ • कुल ₹$totalAmount। एडमिन जल्द ही पार्टनर नियुक्त करेंगे।"
                )
                _lastBookedForDispatch.value = booking.copy(id = newBookingId)
                _bookingDraft.value = draft.copy(submitting = false)
                onBooked(newBookingId)
            } else {
                _bookingDraft.value = draft.copy(
                    submitting = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Failed to book"
                )
            }
        }
    }

    fun payBookingBill(context: Context, booking: Booking, method: PaymentMethod) {
        viewModelScope.launch {
            val ref = "PAY_AC_${System.currentTimeMillis().toString().takeLast(6)}"
            val subtotal = booking.subtotalAmount
            val gst = PricingConstants.calculateGst(subtotal)
            val totalWithGst = subtotal + gst
            val targetStatus = if (booking.statusEnum == BookingStatus.COMPLETED || booking.partsCharge + booking.extraWorkCharge > 0) {
                PaymentStatus.PAID
            } else {
                PaymentStatus.PARTIAL
            }
            val res = repository.updatePayment(booking.id, targetStatus, method, ref)
            if (res.isSuccess) {
                dispatchBilingualNotification(
                    context = context,
                    recipientId = booking.customerId,
                    bookingId = booking.id,
                    titleEn = "Payment Successful • ₹$totalWithGst (incl. 18% GST)",
                    titleHi = "भुगतान सफल • ₹$totalWithGst (18% GST सहित)",
                    bodyEn = "Paid via ${method.name} (Ref: $ref) for ${booking.applianceEnum.titleEn}.",
                    bodyHi = "${booking.applianceEnum.titleHi} के लिए ${method.name} (रेफ: $ref) से भुगतान प्राप्त हुआ।",
                    category = "PAYMENT"
                )
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.message
            }
        }
    }

    fun cancelBooking(context: Context, booking: Booking) {
        viewModelScope.launch {
            val res = repository.cancelBooking(booking.id)
            if (res.isSuccess) {
                dispatchBilingualNotification(
                    context = context,
                    recipientId = booking.customerId,
                    bookingId = booking.id,
                    titleEn = "Booking Cancelled",
                    titleHi = "बुकिंग रद्द हो गई",
                    bodyEn = "Your ${booking.applianceEnum.titleEn} booking for ${booking.timeSlot} has been cancelled.",
                    bodyHi = "${booking.timeSlot} के लिए आपकी ${booking.applianceEnum.titleHi} बुकिंग रद्द कर दी गई है।"
                )
            }
        }
    }

    fun submitReview(bookingId: String, rating: Int, reviewText: String, tags: List<String>) {
        viewModelScope.launch {
            val res = repository.submitReview(bookingId, rating, reviewText, tags)
            if (res.isSuccess) {
                _bannerMessage.value = if (_language.value == AppLanguage.HI) {
                    "आपकी समीक्षा के लिए धन्यवाद!"
                } else {
                    "Thank you for your review!"
                }
            }
        }
    }

    fun updateTechnicianJob(
        context: Context,
        booking: Booking,
        newStatus: BookingStatus,
        partsCharge: Long,
        extraWorkCharge: Long,
        partsNotes: String,
        moveCloser: Boolean = false
    ) {
        viewModelScope.launch {
            val nextLat = if (moveCloser) {
                booking.techLat + (booking.customerLat - booking.techLat) * 0.45
            } else booking.techLat
            val nextLng = if (moveCloser) {
                booking.techLng + (booking.customerLng - booking.techLng) * 0.45
            } else booking.techLng

            val res = repository.updateTechnicianProgress(
                bookingId = booking.id,
                newStatus = newStatus,
                partsCharge = partsCharge,
                extraWorkCharge = extraWorkCharge,
                partsNotes = partsNotes,
                techLat = nextLat,
                techLng = nextLng
            )
            if (res.isSuccess) {
                val subtotal = booking.visitCharge + booking.serviceCharge + partsCharge + extraWorkCharge
                val gstAlreadyApplied = booking.gstAmount > 0L || booking.paymentStatusEnum != PaymentStatus.PENDING
                val gst = if (gstAlreadyApplied) PricingConstants.calculateGst(subtotal) else 0L
                val totalBill = subtotal + gst

                val titleEn = when (newStatus) {
                    BookingStatus.ON_THE_WAY -> "Partner Technician is On the Way"
                    BookingStatus.IN_PROGRESS -> "Repair Started"
                    BookingStatus.COMPLETED -> "Repair Completed • 90-Day Warranty Active"
                    else -> "Booking Updated"
                }
                val titleHi = when (newStatus) {
                    BookingStatus.ON_THE_WAY -> "तकनीशियन रास्ते में हैं"
                    BookingStatus.IN_PROGRESS -> "रिपेयर शुरू हो गई है"
                    BookingStatus.COMPLETED -> "रिपेयर पूरी हुई • 90 दिन की वारंटी चालू"
                    else -> "बुकिंग अपडेट"
                }
                val bodyEn = "${booking.applianceEnum.titleEn}: Current total ₹$totalBill."
                val bodyHi = "${booking.applianceEnum.titleHi}: वर्तमान कुल बिल ₹$totalBill।"

                dispatchBilingualNotification(
                    context = context,
                    recipientId = booking.customerId,
                    bookingId = booking.id,
                    titleEn = titleEn,
                    titleHi = titleHi,
                    bodyEn = bodyEn,
                    bodyHi = bodyHi,
                    category = if (moveCloser) "TECH_ALERT" else "BOOKING_UPDATE"
                )
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.message
            }
        }
    }

    fun startTechnicianJobWithSelfie(context: Context, booking: Booking, selfiePath: String) {
        viewModelScope.launch {
            val res = repository.startJobWithSelfie(
                bookingId = booking.id,
                selfiePath = selfiePath,
                techLat = booking.customerLat,
                techLng = booking.customerLng
            )
            if (res.isSuccess) {
                dispatchBilingualNotification(
                    context = context,
                    recipientId = booking.customerId,
                    bookingId = booking.id,
                    titleEn = "Technician Arrived & Started Job (Selfie Verified)",
                    titleHi = "तकनीशियन ने सेल्फी के साथ काम शुरू किया",
                    bodyEn = "${booking.assignedTechName} verified selfie & began inspecting your ${booking.applianceEnum.titleEn}.",
                    bodyHi = "${booking.assignedTechName} ने सेल्फी के साथ आपके ${booking.applianceEnum.titleHi} की जांच शुरू की है।",
                    category = "BOOKING_UPDATE"
                )
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.message
            }
        }
    }

    fun sendTechnicianEstimate(
        context: Context,
        booking: Booking,
        diagnosedIssue: String,
        estimateItems: List<EstimatePartItem>,
        extraWorkCharge: Long,
        partsNotes: String
    ) {
        val strings = stringsFor(_language.value)
        viewModelScope.launch {
            val res = repository.sendEstimateToCustomer(
                bookingId = booking.id,
                diagnosedIssue = diagnosedIssue,
                estimateItems = estimateItems,
                extraWorkCharge = extraWorkCharge,
                partsNotes = partsNotes
            )
            res.onSuccess { newTotal ->
                val partListSummary = estimateItems.filter { it.name.isNotBlank() }
                    .joinToString(", ") { "${it.name} (₹${it.price})" }
                dispatchBilingualNotification(
                    context = context,
                    recipientId = booking.customerId,
                    bookingId = booking.id,
                    titleEn = "Inspection Estimate Sent • Total ₹$newTotal",
                    titleHi = "जांच व पार्ट्स एस्टीमेट मिला • कुल ₹$newTotal",
                    bodyEn = "Problem: $diagnosedIssue | Parts: $partListSummary. Open Bookings to Approve.",
                    bodyHi = "समस्या: $diagnosedIssue | पार्ट्स: $partListSummary। स्वीकार करने के लिए बुकिंग खोलें।",
                    category = "ESTIMATE_SENT"
                )
                _bannerMessage.value = strings.estimateSentSuccess
            }.onFailure { err ->
                _bannerMessage.value = err.message
            }
        }
    }

    fun respondToTechnicianEstimate(context: Context, booking: Booking, approve: Boolean) {
        viewModelScope.launch {
            val res = repository.respondToEstimate(booking.id, approve)
            if (res.isSuccess) {
                val titleEn = if (approve) "Customer Approved Parts Estimate!" else "Customer Declined Extra Parts"
                val titleHi = if (approve) "ग्राहक ने पार्ट्स एस्टीमेट स्वीकार किया!" else "ग्राहक ने पार्ट्स मना किए"
                val bodyEn = "${booking.customerName} (${booking.applianceEnum.titleEn}): " +
                    if (approve) "Proceed with replacement (${booking.partsNotes})." else "Base visit & service only."
                val bodyHi = "${booking.customerName} (${booking.applianceEnum.titleHi}): " +
                    if (approve) "पार्ट्स बदलने का काम शुरू करें (${booking.partsNotes})।" else "केवल बेस विज़िट व सर्विस।"

                if (booking.assignedTechId.isNotBlank()) {
                    dispatchBilingualNotification(
                        context = context,
                        recipientId = "tech_${booking.assignedTechId}",
                        bookingId = booking.id,
                        titleEn = titleEn,
                        titleHi = titleHi,
                        bodyEn = bodyEn,
                        bodyHi = bodyHi,
                        category = "ESTIMATE_RESPONSE"
                    )
                }
                repository.createNotification(
                    senderId = currentUserId,
                    recipientId = "admin_owner_admin",
                    bookingId = booking.id,
                    titleEn = titleEn,
                    titleHi = titleHi,
                    bodyEn = bodyEn,
                    bodyHi = bodyHi,
                    category = "ESTIMATE_RESPONSE"
                )
                _bannerMessage.value = if (approve) {
                    if (_language.value == AppLanguage.HI) "एस्टीमेट स्वीकृत! तकनीशियन को सूचित किया गया।" else "Estimate approved! Technician notified."
                } else {
                    if (_language.value == AppLanguage.HI) "पार्ट्स अस्वीकृत, केवल बेस शुल्क रहेगा।" else "Parts declined. Base visit charge applies."
                }
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.message
            }
        }
    }

    fun adminAssignTech(context: Context, booking: Booking, technician: Technician) {
        viewModelScope.launch {
            val res = repository.adminAssignTechnician(currentUserId, booking.id, technician)
            if (res.isSuccess) {
                dispatchBilingualNotification(
                    context = context,
                    recipientId = booking.customerId,
                    bookingId = booking.id,
                    titleEn = "Technician Assigned by Appli Care Admin",
                    titleHi = "Appli Care एडमिन द्वारा तकनीशियन नियुक्त",
                    bodyEn = "${technician.name} (+91 ${technician.phone}) will handle your ${booking.applianceEnum.titleEn} in ${booking.timeSlot}.",
                    bodyHi = "${technician.name} (+91 ${technician.phone}) आपकी ${booking.applianceEnum.titleHi} रिपेयर (${booking.timeSlot}) के लिए आएंगे।"
                )
                repository.createNotification(
                    senderId = currentUserId,
                    recipientId = "tech_${technician.id}",
                    bookingId = booking.id,
                    titleEn = "New Job Assigned • ${booking.applianceEnum.titleEn}",
                    titleHi = "नया काम मिला • ${booking.applianceEnum.titleHi}",
                    bodyEn = "${booking.customerName} (+91 ${booking.customerPhone}) • ${booking.scheduledDate} (${booking.timeSlot}) • ${booking.customerAddress}",
                    bodyHi = "${booking.customerName} (+91 ${booking.customerPhone}) • ${booking.scheduledDate} (${booking.timeSlot}) • ${booking.customerAddress}",
                    category = "JOB_ASSIGNED"
                )
                _bannerMessage.value = stringsFor(_language.value).techAssignedSuccess
            }
        }
    }

    fun addApprovedTechnician(
        name: String,
        phone: String,
        partnerPin: String,
        badgeCode: String,
        specialties: List<String>,
        city: String
    ) {
        viewModelScope.launch {
            val res = repository.addApprovedTechnician(currentUserId, name, phone, partnerPin, badgeCode, specialties, city)
            res.onSuccess { tech ->
                _bannerMessage.value = "${tech.name} (${tech.phone}) • PIN: ${tech.partnerPin}"
            }.onFailure { err ->
                _bannerMessage.value = err.message
            }
        }
    }

    fun approveTechnician(tech: Technician, customPin: String) {
        viewModelScope.launch {
            val res = repository.approveTechnician(tech.id, customPin)
            res.onSuccess { pin ->
                _bannerMessage.value = "${tech.name} Approved • Partner PIN: $pin"
            }.onFailure { err ->
                _bannerMessage.value = err.message
            }
        }
    }

    fun updatePartnerPhotoAndKyc(
        profilePhotoPath: String? = null,
        aadhaarPhotoPath: String? = null,
        panPhotoPath: String? = null,
        passbookPhotoPath: String? = null
    ) {
        if (session.technicianId.isBlank()) return
        viewModelScope.launch {
            val res = repository.updateTechnicianPhotoAndKyc(
                techId = session.technicianId,
                profilePhotoPath = profilePhotoPath,
                aadhaarPhotoPath = aadhaarPhotoPath,
                panPhotoPath = panPhotoPath,
                passbookPhotoPath = passbookPhotoPath
            )
            res.onSuccess {
                _bannerMessage.value = stringsFor(_language.value).profileSavedMsg
            }.onFailure { err ->
                _bannerMessage.value = err.message
            }
        }
    }

    fun rejectOrToggleTechnician(tech: Technician, approvalStatus: TechnicianApprovalStatus? = null, active: Boolean? = null) {
        viewModelScope.launch {
            repository.rejectOrToggleTechnician(tech.id, approvalStatus, active)
        }
    }

    fun addOfficeWorker(name: String, phone: String, accessPin: String) {
        viewModelScope.launch {
            val res = repository.addOfficeWorker(name, phone, accessPin)
            res.onSuccess {
                _bannerMessage.value = stringsFor(_language.value).staffAddedSuccess
            }.onFailure { err ->
                _bannerMessage.value = err.message
            }
        }
    }

    fun toggleOfficeWorkerActive(worker: OfficeWorker, active: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleOfficeWorkerActive(worker.phone, active)
            res.onFailure { err ->
                _bannerMessage.value = err.message
            }
        }
    }

    fun sendAiHelpMessage(context: Context, rawText: String) {
        val cleanText = rawText.trim()
        if (cleanText.isBlank()) return
        val profile = (userProfile.value as? UiState.Success)?.data
        val senderName = profile?.displayName?.takeIf { it.isNotBlank() && it != "Customer" }
            ?: session.displayName.ifBlank { if (portalRole == AppRole.TECHNICIAN) "Partner" else "Customer" }
        val senderPhone = profile?.phone?.ifBlank { session.phone } ?: session.phone
        val senderAge = profile?.age?.takeIf { it > 0 } ?: session.age
        val senderEmail = profile?.email?.ifBlank { session.email } ?: session.email
        val draft = _bookingDraft.value
        val senderAddress = draft.address.ifBlank { profile?.savedAddress ?: "" }
        val senderLat = if (draft.locationShared) draft.lat else (profile?.savedLat ?: 28.6139)
        val senderLng = if (draft.locationShared) draft.lng else (profile?.savedLng ?: 77.2090)

        val activeCustomerBooking = if (portalRole == AppRole.CUSTOMER) {
            val list = (customerBookings.value as? UiState.Success)?.data.orEmpty()
            list.firstOrNull {
                it.assignedTechPhone.isNotBlank() &&
                    it.statusEnum != BookingStatus.CANCELLED &&
                    it.statusEnum != BookingStatus.COMPLETED
            } ?: list.firstOrNull {
                it.statusEnum != BookingStatus.CANCELLED && it.statusEnum != BookingStatus.COMPLETED
            } ?: list.firstOrNull { it.assignedTechPhone.isNotBlank() }
        } else null

        val activeTechJob = if (portalRole == AppRole.TECHNICIAN) {
            val list = (technicianJobs.value as? UiState.Success)?.data.orEmpty()
            list.firstOrNull {
                it.statusEnum != BookingStatus.CANCELLED && it.statusEnum != BookingStatus.COMPLETED
            } ?: list.firstOrNull()
        } else null

        val activeBooking = activeCustomerBooking ?: activeTechJob

        val historySnapshot = _helpMessages.value
        val userMsg = HelpChatMessage(
            id = "u_${UUID.randomUUID().toString().take(8)}",
            isFromUser = true,
            text = cleanText
        )
        _helpMessages.value = historySnapshot + userMsg
        _helpUiState.value = UiState.Loading

        viewModelScope.launch {
            val captured = if (LocationHelper.hasLocationPermission(context)) {
                LocationHelper.fetchCurrentLocation(context)
            } else null
            val lat = captured?.lat ?: senderLat
            val lng = captured?.lng ?: senderLng

            val aiResult = AppliCareAiService.askHelpAssistant(
                role = portalRole,
                senderName = senderName,
                senderPhone = senderPhone,
                language = _language.value,
                history = historySnapshot,
                userMessage = cleanText,
                activeBookingId = activeBooking?.id.orEmpty(),
                activeAppliance = activeBooking?.applianceEnum?.title(_language.value).orEmpty(),
                activeBookingStatus = activeBooking?.status.orEmpty(),
                assignedTechName = activeCustomerBooking?.assignedTechName.orEmpty(),
                assignedTechPhone = activeCustomerBooking?.assignedTechPhone.orEmpty(),
                activeCustomerName = activeTechJob?.customerName.orEmpty(),
                activeCustomerPhone = activeTechJob?.customerPhone.orEmpty()
            )
            aiResult.onSuccess { reply ->
                val aiMsg = HelpChatMessage(
                    id = "a_${UUID.randomUUID().toString().take(8)}",
                    isFromUser = false,
                    text = reply.assistantReply
                )
                _helpMessages.value = _helpMessages.value + aiMsg
                _helpUiState.value = UiState.Success(true)

                val techNoteForAdmin = if (!activeCustomerBooking?.assignedTechName.isNullOrBlank()) {
                    " | Assigned Tech: ${activeCustomerBooking?.assignedTechName} (+91 ${activeCustomerBooking?.assignedTechPhone})"
                } else ""

                val ticket = SupportTicket(
                    senderRole = portalRole.name,
                    senderUserId = currentUserId,
                    senderName = senderName,
                    senderPhone = senderPhone,
                    senderAge = senderAge,
                    senderEmail = senderEmail,
                    senderAddress = senderAddress.ifBlank { captured?.addressText ?: "" },
                    senderLat = lat,
                    senderLng = lng,
                    ticketType = SupportTicketType.HELP_AI.name,
                    issueText = cleanText,
                    aiSummaryForAdmin = "[${reply.urgency}] ${reply.adminSummary}$techNoteForAdmin",
                    status = SupportTicketStatus.OPEN.name
                )
                repository.createSupportTicket(ticket)
                repository.createNotification(
                    senderId = currentUserId,
                    recipientId = "admin_owner_admin",
                    bookingId = activeBooking?.id.orEmpty(),
                    titleEn = "AI Help Report • $senderName (${portalRole.name})",
                    titleHi = "AI मदद रिपोर्ट • $senderName (${portalRole.name})",
                    bodyEn = "${reply.adminSummary}$techNoteForAdmin",
                    bodyHi = "${reply.adminSummary}$techNoteForAdmin",
                    category = "SUPPORT_AI"
                )
                if (portalRole == AppRole.CUSTOMER && !activeCustomerBooking?.assignedTechId.isNullOrBlank()) {
                    val techId = activeCustomerBooking!!.assignedTechId
                    repository.createNotification(
                        senderId = currentUserId,
                        recipientId = techId,
                        bookingId = activeCustomerBooking.id,
                        titleEn = "Customer Help Alert • $senderName",
                        titleHi = "ग्राहक मदद अलर्ट • $senderName",
                        bodyEn = "${reply.technicianSummary} (Booking ${activeCustomerBooking.id})",
                        bodyHi = "${reply.technicianSummary} (बुकिंग ${activeCustomerBooking.id})",
                        category = "SUPPORT_AI"
                    )
                }
            }.onFailure { err ->
                _helpUiState.value = UiState.Error(err.message ?: "Unable to reach AI Help right now.")
            }
        }
    }

    fun sendSosAlert(context: Context, rawNote: String) {
        val strings = stringsFor(_language.value)
        val profile = (userProfile.value as? UiState.Success)?.data
        val senderName = profile?.displayName?.takeIf { it.isNotBlank() && it != "Customer" }
            ?: session.displayName.ifBlank { if (portalRole == AppRole.TECHNICIAN) "Partner" else "Customer" }
        val senderPhone = profile?.phone?.ifBlank { session.phone } ?: session.phone
        val senderAge = profile?.age?.takeIf { it > 0 } ?: session.age
        val senderEmail = profile?.email?.ifBlank { session.email } ?: session.email
        val draft = _bookingDraft.value
        val senderAddress = draft.address.ifBlank { profile?.savedAddress ?: "" }
        val cleanNote = rawNote.trim().ifBlank { "Urgent SOS assistance requested!" }

        viewModelScope.launch {
            val captured = if (LocationHelper.hasLocationPermission(context)) {
                LocationHelper.fetchCurrentLocation(context)
            } else null
            val lat = captured?.lat ?: if (draft.locationShared) draft.lat else (profile?.savedLat ?: 28.6139)
            val lng = captured?.lng ?: if (draft.locationShared) draft.lng else (profile?.savedLng ?: 77.2090)
            val finalAddress = senderAddress.ifBlank { captured?.addressText ?: "" }
            val roleLabel = if (portalRole == AppRole.TECHNICIAN) "Partner Technician" else "Customer"

            val ticket = SupportTicket(
                senderRole = portalRole.name,
                senderUserId = currentUserId,
                senderName = senderName,
                senderPhone = senderPhone,
                senderAge = senderAge,
                senderEmail = senderEmail,
                senderAddress = finalAddress,
                senderLat = lat,
                senderLng = lng,
                ticketType = SupportTicketType.SOS.name,
                issueText = cleanNote,
                aiSummaryForAdmin = "URGENT SOS from $roleLabel $senderName (+91 $senderPhone): $cleanNote",
                status = SupportTicketStatus.OPEN.name
            )
            repository.createSupportTicket(ticket)
            dispatchBilingualNotification(
                context = context,
                recipientId = "admin_owner_admin",
                bookingId = "",
                titleEn = "SOS ALERT • $senderName ($roleLabel)",
                titleHi = "आपातकालीन SOS अलर्ट • $senderName",
                bodyEn = "$cleanNote • Call +91 $senderPhone immediately.",
                bodyHi = "$cleanNote • तुरंत +91 $senderPhone पर कॉल करें।",
                category = "SOS_ALERT"
            )
            _bannerMessage.value = strings.sosAlertSentMsg
        }
    }

    fun resolveSupportTicket(ticketId: String) {
        viewModelScope.launch {
            repository.resolveSupportTicket(ticketId)
        }
    }

    fun sendCustomPushNotification(
        context: Context,
        recipientId: String,
        titleEn: String,
        titleHi: String,
        bodyEn: String,
        bodyHi: String
    ) {
        viewModelScope.launch {
            dispatchBilingualNotification(
                context = context,
                recipientId = recipientId.ifBlank { currentUserId },
                bookingId = "",
                titleEn = titleEn,
                titleHi = titleHi,
                bodyEn = bodyEn,
                bodyHi = bodyHi,
                category = "PROMO"
            )
            _bannerMessage.value = stringsFor(_language.value).pushSentSuccess
        }
    }

    fun markNotificationsRead(items: List<AppNotification>) {
        viewModelScope.launch {
            items.filter { !it.readFlag }.forEach { notif ->
                repository.markNotificationRead(notif.id)
            }
        }
    }

    fun syncIncomingNotificationsToSystemTray(context: Context, list: List<AppNotification>) {
        if (!initialNotifsLoaded) {
            seenNotificationIds.addAll(list.map { it.id })
            initialNotifsLoaded = true
            return
        }
        val lang = _language.value
        list.filter { !it.readFlag && it.id !in seenNotificationIds }.forEach { notif ->
            seenNotificationIds.add(notif.id)
            NotificationHelper.showNotification(
                context = context,
                notificationId = notif.id.hashCode(),
                title = notif.title(lang),
                body = notif.body(lang)
            )
        }
    }

    private suspend fun dispatchBilingualNotification(
        context: Context,
        recipientId: String,
        bookingId: String,
        titleEn: String,
        titleHi: String,
        bodyEn: String,
        bodyHi: String,
        category: String = "BOOKING_UPDATE"
    ) {
        repository.createNotification(
            senderId = currentUserId,
            recipientId = recipientId,
            bookingId = bookingId,
            titleEn = titleEn,
            titleHi = titleHi,
            bodyEn = bodyEn,
            bodyHi = bodyHi,
            category = category
        )
        val lang = _language.value
        NotificationHelper.showNotification(
            context = context,
            notificationId = (bookingId + System.currentTimeMillis()).hashCode(),
            title = if (lang == AppLanguage.HI) titleHi else titleEn,
            body = if (lang == AppLanguage.HI) bodyHi else bodyEn
        )
    }
}
