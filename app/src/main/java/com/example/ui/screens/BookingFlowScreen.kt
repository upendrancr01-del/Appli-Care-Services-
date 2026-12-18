package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.LocationHelper
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.DayPeriod
import com.example.model.PaymentMethod
import com.example.model.PricingConstants
import com.example.model.SlotCatalog
import com.example.model.UserProfile
import com.example.ui.components.PricingBreakdownBox
import com.example.ui.components.WarrantyBadge
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.BookingDraft
import com.example.viewmodel.OtpSession
import com.example.viewmodel.defaultDateStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookingFlowScreen(
    language: AppLanguage,
    draft: BookingDraft,
    userProfile: UserProfile?,
    otpSession: OtpSession,
    onSendOtp: (String) -> Unit,
    onVerifyOtp: (String) -> Unit,
    onCaptureLiveLocation: () -> Unit,
    onUpdateDraft: ((BookingDraft) -> BookingDraft) -> Unit,
    onBack: () -> Unit,
    onConfirmBooking: (phone: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    BackHandler(onBack = onBack)

    var phoneInput by remember(userProfile?.phone) {
        mutableStateOf(userProfile?.phone ?: "")
    }
    var otpInput by remember { mutableStateOf("") }
    var permissionDenied by remember { mutableStateOf(false) }

    val cleanPhone = phoneInput.filter { it.isDigit() }.takeLast(10)
    val isPhoneVerified = userProfile?.phoneVerified == true &&
        userProfile.phone == cleanPhone &&
        cleanPhone.length == 10

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            permissionDenied = false
            onCaptureLiveLocation()
        } else {
            permissionDenied = true
        }
    }

    // Automatically capture live GPS location when customer opens booking screen
    LaunchedEffect(Unit) {
        if (LocationHelper.hasLocationPermission(context)) {
            onCaptureLiveLocation()
        } else {
            locationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val dateOptions = remember { defaultDateStrings() }
    val subtotal = draft.appliance.subtotal
    val isInstantPay = draft.paymentMethod != PaymentMethod.PAY_ON_VISIT
    val gstAmount = if (isInstantPay) PricingConstants.calculateGst(subtotal) else 0L
    val totalWithGst = subtotal + gstAmount

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.bookServiceTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.closeBtn)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = draft.appliance.imageRes),
                            contentDescription = draft.appliance.title(language),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = draft.appliance.title(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.visitChargeLabel}: ₹${draft.appliance.basePrice}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        WarrantyBadge(text = "90d")
                    }
                }
            }

            // Quick issue chips + description
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.describeIssueLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        draft.appliance.quickIssues(language).forEach { issue ->
                            FilterChip(
                                selected = draft.issueDescription == issue,
                                onClick = { onUpdateDraft { it.copy(issueDescription = issue) } },
                                label = { Text(issue) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draft.issueDescription,
                        onValueChange = { txt -> onUpdateDraft { it.copy(issueDescription = txt.take(280)) } },
                        label = { Text(strings.describeIssueLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Date selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.selectDateLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(dateOptions) { dateStr ->
                            FilterChip(
                                selected = draft.scheduledDate == dateStr,
                                onClick = { onUpdateDraft { it.copy(scheduledDate = dateStr) } },
                                label = { Text(dateStr) }
                            )
                        }
                    }
                }
            }

            // 9 AM to 6 PM Time Slots
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.selectSlotLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = strings.slotTimingHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    listOf(
                        DayPeriod.MORNING to strings.morningLabel,
                        DayPeriod.AFTERNOON to strings.afternoonLabel,
                        DayPeriod.EVENING to strings.eveningLabel
                    ).forEach { (period, periodTitle) ->
                        Text(
                            text = periodTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SlotCatalog.nineToSixSlots.filter { it.period == period }.forEach { slot ->
                                FilterChip(
                                    selected = draft.timeSlot == slot.slotText,
                                    onClick = { onUpdateDraft { it.copy(timeSlot = slot.slotText) } },
                                    label = { Text(slot.shortLabel) },
                                    modifier = Modifier.testTag("slot_${slot.shortLabel}")
                                )
                            }
                        }
                    }
                }
            }

            // Customer Details (Name, Age, Email), Phone OTP, Auto GPS + Address
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.customerDetailsTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedTextField(
                                value = draft.customerName,
                                onValueChange = { txt -> onUpdateDraft { it.copy(customerName = txt.take(60), errorMessage = null) } },
                                label = { Text(strings.customerNameOptionalLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("booking_name_input")
                            )
                            OutlinedTextField(
                                value = draft.customerEmail,
                                onValueChange = { txt -> onUpdateDraft { it.copy(customerEmail = txt.take(100), errorMessage = null) } },
                                label = { Text(strings.customerEmailLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth().testTag("booking_email_input")
                            )
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPhoneVerified) SuccessContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhoneAndroid,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.verifyPhoneToBookTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isPhoneVerified) SuccessContainer else MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = if (isPhoneVerified) strings.otpVerifiedBadge else strings.otpNotVerifiedBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPhoneVerified) SuccessGreen else MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (!isPhoneVerified) {
                                Text(
                                    text = strings.verifyPhoneToBookSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = { v -> phoneInput = v.filter { it.isDigit() }.take(10) },
                                    label = { Text(strings.mobileNumberLabel) },
                                    prefix = { Text("+91 ") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("booking_phone_input")
                                )
                                if (!isPhoneVerified) {
                                    Button(
                                        onClick = { onSendOtp(phoneInput) },
                                        modifier = Modifier.testTag("booking_send_otp_button")
                                    ) {
                                        Text(strings.sendOtpBtn)
                                    }
                                }
                            }

                            if (!isPhoneVerified && otpSession.sent) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${strings.otpSentMessage}: ${otpSession.generatedCode}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = otpInput,
                                        onValueChange = { v -> otpInput = v.filter { it.isDigit() }.take(6) },
                                        label = { Text(strings.enterOtpLabel) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("booking_otp_input")
                                    )
                                    Button(
                                        onClick = { onVerifyOtp(otpInput) },
                                        modifier = Modifier.testTag("booking_verify_otp_button")
                                    ) {
                                        Text(strings.verifyOtpBtn)
                                    }
                                }
                            }

                            if (!otpSession.errorMsg.isNullOrBlank()) {
                                Text(
                                    text = otpSession.errorMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    // Automatic GPS Capture Indicator + Refresh Button
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (draft.locationShared) SuccessContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    if (draft.autoGpsCapturing) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = if (draft.locationShared) Icons.Rounded.CheckCircle else Icons.Rounded.MyLocation,
                                            contentDescription = null,
                                            tint = if (draft.locationShared) SuccessGreen else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            draft.autoGpsCapturing -> strings.autoGpsCapturingLabel
                                            draft.locationShared -> "${strings.locationCapturedLabel} (${"%.4f".format(draft.lat)}, ${"%.4f".format(draft.lng)})"
                                            permissionDenied -> strings.locationPermissionDenied
                                            else -> strings.useCurrentLocationBtn
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (draft.locationShared) SuccessGreen else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (LocationHelper.hasLocationPermission(context)) {
                                            onCaptureLiveLocation()
                                        } else {
                                            locationLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.useCurrentLocationBtn, maxLines = 1)
                                }
                            }
                            if (draft.detectedAreaText.isNotBlank()) {
                                Text(
                                    text = draft.detectedAreaText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft.address,
                        onValueChange = { txt -> onUpdateDraft { it.copy(address = txt.take(240), errorMessage = null) } },
                        label = { Text(strings.serviceAddressLabel) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("booking_address_input")
                    )

                    OutlinedTextField(
                        value = draft.landmark,
                        onValueChange = { txt -> onUpdateDraft { it.copy(landmark = txt.take(100)) } },
                        label = { Text(strings.landmarkLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Pricing Breakdown with live 18% GST preview when paying online
            item {
                PricingBreakdownBox(
                    appliance = draft.appliance,
                    gstAmount = gstAmount,
                    showPendingGstNote = !isInstantPay
                )
            }

            // Payment Gateway Checkout Options
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.paymentGatewayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    PaymentMethod.entries.forEach { method ->
                        val icon = when (method) {
                            PaymentMethod.UPI -> Icons.Rounded.QrCode2
                            PaymentMethod.CARD -> Icons.Rounded.CreditCard
                            PaymentMethod.NETBANKING -> Icons.Rounded.AccountBalance
                            PaymentMethod.PAY_ON_VISIT -> Icons.Rounded.Payments
                        }
                        Surface(
                            onClick = { onUpdateDraft { it.copy(paymentMethod = method) } },
                            shape = MaterialTheme.shapes.medium,
                            color = if (draft.paymentMethod == method) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (draft.paymentMethod == method) 2.dp else 1.dp,
                                color = if (draft.paymentMethod == method) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = method.label(strings),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (draft.paymentMethod == method) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!draft.errorMessage.isNullOrBlank()) {
                item {
                    Text(
                        text = draft.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            item {
                Button(
                    onClick = { onConfirmBooking(phoneInput) },
                    enabled = !draft.submitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("book_slot_confirm_button")
                ) {
                    if (draft.submitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isInstantPay) {
                                "${strings.confirmAndPayBtn} (₹$totalWithGst incl. GST)"
                            } else {
                                "${strings.confirmBookingBtn} (₹$subtotal)"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
