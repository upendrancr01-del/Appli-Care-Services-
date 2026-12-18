package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.LocalOtpAuth
import com.example.data.AppliCareRepository
import com.example.data.SelfieHelper
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.AppRole
import com.example.model.ApplianceType
import com.example.model.OfficeWorker
import com.example.model.Technician
import com.example.ui.components.AppliCareLogoMark
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LocalSelfieThumbnail
import com.example.ui.components.WarrantyBadge
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onCustomerPhoneLoginSuccess: (phone: String, displayName: String, email: String) -> Unit,
    onCustomerSkipAsGuest: () -> Unit,
    onPartnerLoginSuccess: (Technician) -> Unit,
    onAdminLoginSuccess: (OfficeWorker) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { AppliCareRepository(context.applicationContext) }

    var selectedPortal by remember { mutableStateOf(AppRole.CUSTOMER) }

    val portalTitle = when (selectedPortal) {
        AppRole.CUSTOMER -> strings.appName
        AppRole.TECHNICIAN -> strings.partnerAppName
        AppRole.ADMIN -> strings.adminAppName
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AppliCareLogoMark(size = 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = portalTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LanguageTogglePill(language = language, onToggle = onToggleLanguage)
            }

            Spacer(Modifier.height(14.dp))

            // Portal Switcher Tabs: Appli Care (Customer) | Appli Care Partner | Appli Care Admin
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    Triple(AppRole.CUSTOMER, strings.roleCustomer, Icons.Rounded.Person),
                    Triple(AppRole.TECHNICIAN, strings.roleTechnician, Icons.Rounded.Engineering),
                    Triple(AppRole.ADMIN, strings.roleAdmin, Icons.Rounded.AdminPanelSettings)
                ).forEach { (portal, label, icon) ->
                    FilterChip(
                        selected = selectedPortal == portal,
                        onClick = { selectedPortal = portal },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_portal_${portal.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            when (selectedPortal) {
                AppRole.CUSTOMER -> CustomerAuthCard(
                    language = language,
                    onPhoneLoginSuccess = onCustomerPhoneLoginSuccess,
                    onSkipAsGuest = onCustomerSkipAsGuest
                )
                AppRole.TECHNICIAN -> PartnerAuthCard(
                    language = language,
                    repository = repository,
                    onPartnerLoginSuccess = onPartnerLoginSuccess
                )
                AppRole.ADMIN -> AdminAuthCard(
                    language = language,
                    repository = repository,
                    onAdminLoginSuccess = onAdminLoginSuccess
                )
            }

            Spacer(Modifier.height(18.dp))

            Image(
                painter = painterResource(id = R.drawable.img_appliance_hero_1797523535497),
                contentDescription = "Appli Care Appliances Hero",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.large)
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = strings.heroTitle,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.signInSubtitle,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = strings.transparentPricingPill,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.slotWindowBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            WarrantyBadge(text = strings.warranty90Badge)
        }
    }
}

@Composable
private fun CustomerAuthCard(
    language: AppLanguage,
    onPhoneLoginSuccess: (phone: String, displayName: String, email: String) -> Unit,
    onSkipAsGuest: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var generatedOtp by remember { mutableStateOf<String?>(null) }
    var verifiedPhone by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.loginWithPhoneTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = strings.loginWithPhoneSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { value ->
                        phoneInput = value.filter { it.isDigit() }.take(10)
                        errorMessage = null
                    },
                    label = { Text(strings.mobileNumberLabel) },
                    prefix = { Text("+91 ") },
                    singleLine = true,
                    enabled = generatedOtp == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_phone_input")
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(60); errorMessage = null },
                    label = { Text(strings.customerNameOptionalLabel) },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_name_input")
                )

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it.take(100); errorMessage = null },
                    label = { Text(strings.customerEmailLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_email_input")
                )

                if (generatedOtp == null) {
                    Button(
                        onClick = {
                            val cleanName = nameInput.trim()
                            val cleanEmail = emailInput.trim()
                            if (cleanName.length < 2 || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                                errorMessage = strings.customerDetailsRequiredError
                                return@Button
                            }
                            val res = LocalOtpAuth.generateAndNotifyOtp(context, phoneInput, language)
                            res.onSuccess { (cleanPhone, code) ->
                                verifiedPhone = cleanPhone
                                generatedOtp = code
                                otpInput = ""
                                errorMessage = null
                            }.onFailure { err ->
                                errorMessage = err.message ?: strings.phoneRequiredError
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_send_otp_button")
                    ) {
                        Text(strings.sendOtpBtn, style = MaterialTheme.typography.titleSmall)
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${strings.otpSentMessage}: $generatedOtp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }

                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { value ->
                            otpInput = value.filter { it.isDigit() }.take(6)
                            errorMessage = null
                        },
                        label = { Text(strings.enterOtpLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_otp_input")
                    )

                    Button(
                        onClick = {
                            if (otpInput.trim() == generatedOtp && !verifiedPhone.isNullOrBlank()) {
                                onPhoneLoginSuccess(
                                    verifiedPhone!!,
                                    nameInput.trim(),
                                    emailInput.trim()
                                )
                            } else {
                                errorMessage = strings.otpInvalidMessage
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_verify_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.verifyAndLoginBtn, style = MaterialTheme.typography.titleSmall)
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(
                            onClick = {
                                generatedOtp = null
                                otpInput = ""
                                errorMessage = null
                            }
                        ) {
                            Text(strings.changePhoneNumberBtn)
                        }
                        TextButton(
                            onClick = {
                                val res = LocalOtpAuth.generateAndNotifyOtp(context, phoneInput, language)
                                res.onSuccess { (cleanPhone, code) ->
                                    verifiedPhone = cleanPhone
                                    generatedOtp = code
                                    errorMessage = null
                                }
                            }
                        ) {
                            Text(strings.sendOtpBtn)
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onSkipAsGuest,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("skip_login_button")
        ) {
            Text(strings.skipLoginBrowseBtn)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartnerAuthCard(
    language: AppLanguage,
    repository: AppliCareRepository,
    onPartnerLoginSuccess: (Technician) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var partnerTab by remember { mutableIntStateOf(0) } // 0 = Login, 1 = KYC & Apply
    var phoneInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var pinVisible by remember { mutableStateOf(false) }

    // KYC Registration state
    var applyName by remember { mutableStateOf("") }
    var applyPhone by remember { mutableStateOf("") }
    var applyOtpCode by remember { mutableStateOf<String?>(null) }
    var applyOtpInput by remember { mutableStateOf("") }
    var applyMobileVerified by remember { mutableStateOf(false) }
    var applyDob by remember { mutableStateOf("") }
    var applyAadhaar by remember { mutableStateOf("") }
    var applyPan by remember { mutableStateOf("") }
    var applyBankAccount by remember { mutableStateOf("") }
    var applyIfsc by remember { mutableStateOf("") }
    var profilePhotoPath by remember { mutableStateOf("") }
    var aadhaarPhotoPath by remember { mutableStateOf("") }
    var panPhotoPath by remember { mutableStateOf("") }
    var passbookPhotoPath by remember { mutableStateOf("") }
    var pendingDocTarget by remember { mutableStateOf("profile") }

    var applyCity by remember { mutableStateOf("New Delhi") }
    var selectedSpecialties by remember {
        mutableStateOf(setOf(ApplianceType.WASHING_MACHINE_SEMI.name, ApplianceType.SPLIT_AC_SERVICE.name))
    }

    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    val assignPhotoPath: (String, String) -> Unit = { target, path ->
        when (target) {
            "profile" -> profilePhotoPath = path
            "aadhaar" -> aadhaarPhotoPath = path
            "pan" -> panPhotoPath = path
            "passbook" -> passbookPhotoPath = path
        }
        errorMsg = null
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val path = SelfieHelper.saveTechnicianDocBitmap(context, pendingDocTarget, bitmap)
            assignPhotoPath(pendingDocTarget, path)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val target = pendingDocTarget
            scope.launch {
                val saved = SelfieHelper.saveTechnicianDocUri(context, target, uri)
                if (saved != null) {
                    assignPhotoPath(target, saved)
                }
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.partnerAppName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = partnerTab == 0,
                    onClick = {
                        partnerTab = 0
                        errorMsg = null
                        successMsg = null
                    },
                    label = { Text(strings.partnerLoginTab) },
                    modifier = Modifier.weight(1f).testTag("partner_login_tab")
                )
                FilterChip(
                    selected = partnerTab == 1,
                    onClick = {
                        partnerTab = 1
                        errorMsg = null
                        successMsg = null
                    },
                    label = { Text(strings.partnerRequestTab) },
                    modifier = Modifier.weight(1f).testTag("partner_request_tab")
                )
            }

            if (partnerTab == 0) {
                Text(
                    text = strings.partnerLoginSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = it.filter { c -> c.isDigit() }.take(10)
                        errorMsg = null
                    },
                    label = { Text(strings.mobileNumberLabel) },
                    prefix = { Text("+91 ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_phone_input")
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.filter { c -> c.isDigit() }.take(6)
                        errorMsg = null
                    },
                    label = { Text(strings.partnerPinLabel) },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { pinVisible = !pinVisible }) {
                            Icon(
                                imageVector = if (pinVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle PIN visibility"
                            )
                        }
                    },
                    visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_pin_input")
                )

                Button(
                    onClick = {
                        loading = true
                        errorMsg = null
                        scope.launch {
                            val res = repository.authenticateTechnician(phoneInput, pinInput, language)
                            loading = false
                            res.onSuccess { tech ->
                                onPartnerLoginSuccess(tech)
                            }.onFailure { err ->
                                errorMsg = err.message
                            }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("partner_login_button")
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.partnerLoginBtn)
                    }
                }
            } else {
                Text(
                    text = strings.partnerRequestSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Step 1: Full Name + Mobile Number + OTP Verification
                OutlinedTextField(
                    value = applyName,
                    onValueChange = { applyName = it.take(60); errorMsg = null },
                    label = { Text(strings.fullNameLabel) },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("partner_apply_name_input")
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (applyMobileVerified) SuccessContainer.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.verifyMobileFirstHint,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (applyMobileVerified) SuccessContainer else MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = if (applyMobileVerified) strings.otpVerifiedBadge else strings.otpNotVerifiedBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (applyMobileVerified) SuccessGreen else MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = applyPhone,
                                onValueChange = {
                                    applyPhone = it.filter { c -> c.isDigit() }.take(10)
                                    applyMobileVerified = false
                                    applyOtpCode = null
                                    errorMsg = null
                                },
                                label = { Text(strings.mobileNumberLabel) },
                                prefix = { Text("+91 ") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1f).testTag("partner_apply_phone_input")
                            )
                            if (!applyMobileVerified) {
                                Button(
                                    onClick = {
                                        val res = LocalOtpAuth.generateAndNotifyOtp(context, applyPhone, language)
                                        res.onSuccess { (_, code) ->
                                            applyOtpCode = code
                                            applyOtpInput = ""
                                            errorMsg = null
                                        }.onFailure { err ->
                                            errorMsg = err.message ?: strings.phoneRequiredError
                                        }
                                    },
                                    modifier = Modifier.testTag("partner_apply_send_otp")
                                ) {
                                    Text(strings.sendOtpBtn, maxLines = 1)
                                }
                            }
                        }

                        if (!applyMobileVerified && !applyOtpCode.isNullOrBlank()) {
                            Text(
                                text = "${strings.otpSentMessage}: $applyOtpCode",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = applyOtpInput,
                                    onValueChange = { applyOtpInput = it.filter { c -> c.isDigit() }.take(6) },
                                    label = { Text(strings.enterOtpLabel) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("partner_apply_otp_input")
                                )
                                Button(
                                    onClick = {
                                        if (applyOtpInput.trim() == applyOtpCode) {
                                            applyMobileVerified = true
                                            errorMsg = null
                                        } else {
                                            errorMsg = strings.otpInvalidMessage
                                        }
                                    },
                                    modifier = Modifier.testTag("partner_apply_verify_otp")
                                ) {
                                    Text(strings.verifyOtpBtn)
                                }
                            }
                        }
                    }
                }

                // Step 2: Date of Birth + Account Photo
                OutlinedTextField(
                    value = applyDob,
                    onValueChange = { applyDob = it.take(10); errorMsg = null },
                    label = { Text(strings.dobLabel) },
                    placeholder = { Text("15/08/1994") },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        applyDob = String.format(Locale.US, "%02d/%02d/%04d", d, m + 1, y)
                                        errorMsg = null
                                    },
                                    1995,
                                    0,
                                    1
                                ).show()
                            }
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = strings.dobLabel)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("partner_apply_dob_input")
                )

                KycPhotoAttachmentCard(
                    title = strings.accountPhotoLabel,
                    photoPath = profilePhotoPath,
                    attachedBadge = strings.docAttachedBadge,
                    cameraLabel = strings.takePhotoBtn,
                    galleryLabel = strings.chooseGalleryBtn,
                    onCameraClick = {
                        pendingDocTarget = "profile"
                        cameraLauncher.launch(null)
                    },
                    onGalleryClick = {
                        pendingDocTarget = "profile"
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )

                // Step 3: Aadhaar Card, PAN Card, Bank Passbook
                OutlinedTextField(
                    value = applyAadhaar,
                    onValueChange = { applyAadhaar = it.filter { c -> c.isDigit() }.take(12); errorMsg = null },
                    label = { Text(strings.aadhaarNumberLabel) },
                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("partner_apply_aadhaar_input")
                )
                KycPhotoAttachmentCard(
                    title = strings.aadhaarPhotoLabel,
                    photoPath = aadhaarPhotoPath,
                    attachedBadge = strings.docAttachedBadge,
                    cameraLabel = strings.takePhotoBtn,
                    galleryLabel = strings.chooseGalleryBtn,
                    onCameraClick = {
                        pendingDocTarget = "aadhaar"
                        cameraLauncher.launch(null)
                    },
                    onGalleryClick = {
                        pendingDocTarget = "aadhaar"
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )

                OutlinedTextField(
                    value = applyPan,
                    onValueChange = {
                        applyPan = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(10)
                        errorMsg = null
                    },
                    label = { Text(strings.panNumberLabel) },
                    leadingIcon = { Icon(Icons.Rounded.CreditCard, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth().testTag("partner_apply_pan_input")
                )
                KycPhotoAttachmentCard(
                    title = strings.panPhotoLabel,
                    photoPath = panPhotoPath,
                    attachedBadge = strings.docAttachedBadge,
                    cameraLabel = strings.takePhotoBtn,
                    galleryLabel = strings.chooseGalleryBtn,
                    onCameraClick = {
                        pendingDocTarget = "pan"
                        cameraLauncher.launch(null)
                    },
                    onGalleryClick = {
                        pendingDocTarget = "pan"
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = applyBankAccount,
                        onValueChange = { applyBankAccount = it.filter { c -> c.isDigit() }.take(20); errorMsg = null },
                        label = { Text(strings.bankAccountLabel) },
                        leadingIcon = { Icon(Icons.Rounded.AccountBalance, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.58f).testTag("partner_apply_bank_input")
                    )
                    OutlinedTextField(
                        value = applyIfsc,
                        onValueChange = {
                            applyIfsc = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(11)
                            errorMsg = null
                        },
                        label = { Text(strings.ifscCodeLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.weight(0.42f).testTag("partner_apply_ifsc_input")
                    )
                }
                KycPhotoAttachmentCard(
                    title = strings.passbookPhotoLabel,
                    photoPath = passbookPhotoPath,
                    attachedBadge = strings.docAttachedBadge,
                    cameraLabel = strings.takePhotoBtn,
                    galleryLabel = strings.chooseGalleryBtn,
                    onCameraClick = {
                        pendingDocTarget = "passbook"
                        cameraLauncher.launch(null)
                    },
                    onGalleryClick = {
                        pendingDocTarget = "passbook"
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )

                OutlinedTextField(
                    value = applyCity,
                    onValueChange = { applyCity = it.take(50); errorMsg = null },
                    label = { Text(strings.cityLabel) },
                    leadingIcon = { Icon(Icons.Rounded.LocationCity, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("partner_apply_city_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ApplianceType.entries.forEach { app ->
                        FilterChip(
                            selected = app.name in selectedSpecialties,
                            onClick = {
                                selectedSpecialties = if (app.name in selectedSpecialties) {
                                    selectedSpecialties - app.name
                                } else {
                                    selectedSpecialties + app.name
                                }
                            },
                            label = { Text(app.title(language), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Button(
                    onClick = {
                        loading = true
                        errorMsg = null
                        successMsg = null
                        scope.launch {
                            val res = repository.submitTechnicianApprovalRequest(
                                name = applyName,
                                rawPhone = applyPhone,
                                dateOfBirth = applyDob,
                                mobileVerified = applyMobileVerified,
                                aadhaarNumber = applyAadhaar,
                                panNumber = applyPan,
                                bankAccountNumber = applyBankAccount,
                                ifscCode = applyIfsc,
                                profilePhotoPath = profilePhotoPath,
                                aadhaarPhotoPath = aadhaarPhotoPath,
                                panPhotoPath = panPhotoPath,
                                passbookPhotoPath = passbookPhotoPath,
                                city = applyCity,
                                specialties = selectedSpecialties.toList(),
                                lang = language
                            )
                            loading = false
                            res.onSuccess {
                                successMsg = strings.approvalRequestSubmittedMsg
                                applyName = ""
                                applyPhone = ""
                                applyMobileVerified = false
                                applyOtpCode = null
                                applyDob = ""
                                applyAadhaar = ""
                                applyPan = ""
                                applyBankAccount = ""
                                applyIfsc = ""
                                profilePhotoPath = ""
                                aadhaarPhotoPath = ""
                                panPhotoPath = ""
                                passbookPhotoPath = ""
                            }.onFailure { err ->
                                errorMsg = err.message
                            }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("partner_submit_request_button")
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text(strings.submitApprovalRequestBtn)
                    }
                }
            }

            if (!successMsg.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = SuccessContainer
                ) {
                    Text(
                        text = successMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen,
                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                    )
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun KycPhotoAttachmentCard(
    title: String,
    photoPath: String,
    attachedBadge: String,
    cameraLabel: String,
    galleryLabel: String,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (photoPath.isNotBlank()) SuccessContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(
            1.dp,
            if (photoPath.isNotBlank()) SuccessGreen.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            if (photoPath.isNotBlank()) {
                LocalSelfieThumbnail(
                    selfiePath = photoPath,
                    contentDescription = title,
                    size = 48.dp
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                if (photoPath.isNotBlank()) {
                    Text(
                        text = attachedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onCameraClick) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(cameraLabel, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = onGalleryClick) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(galleryLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAuthCard(
    language: AppLanguage,
    repository: AppliCareRepository,
    onAdminLoginSuccess: (OfficeWorker) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var phoneInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var pinVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.adminAppName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = strings.adminLoginSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = phoneInput,
                onValueChange = {
                    phoneInput = it.filter { c -> c.isDigit() }.take(10)
                    errorMsg = null
                },
                label = { Text(strings.mobileNumberLabel) },
                prefix = { Text("+91 ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_phone_input")
            )

            OutlinedTextField(
                value = pinInput,
                onValueChange = {
                    pinInput = it.filter { c -> c.isDigit() }.take(6)
                    errorMsg = null
                },
                label = { Text(strings.adminPinLabel) },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { pinVisible = !pinVisible }) {
                        Icon(
                            imageVector = if (pinVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle PIN visibility"
                        )
                    }
                },
                visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_pin_input")
            )

            Button(
                onClick = {
                    loading = true
                    errorMsg = null
                    scope.launch {
                        val res = repository.authenticateAdminOrWorker(phoneInput, pinInput, language)
                        loading = false
                        res.onSuccess { worker ->
                            onAdminLoginSuccess(worker)
                        }.onFailure { err ->
                            errorMsg = err.message
                        }
                    }
                },
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_login_button")
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adminLoginBtn)
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
