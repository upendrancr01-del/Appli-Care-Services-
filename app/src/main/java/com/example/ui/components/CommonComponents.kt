package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.HelpChatMessage
import com.example.data.SelfieHelper
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.AppNotification
import com.example.model.AppRole
import com.example.model.ApplianceType
import com.example.model.BookingStatus
import com.example.model.EstimatePartItem
import com.example.model.PricingConstants
import com.example.model.UiState
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.OtpSession
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun AppliCareLogoMark(size: Dp = 36.dp) {
    Image(
        painter = painterResource(id = R.drawable.appli_care_icon),
        contentDescription = "Appli Care Logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
    )
}

@Composable
fun LocalSelfieThumbnail(
    selfiePath: String,
    contentDescription: String,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = selfiePath) {
        value = SelfieHelper.loadSelfieImageBitmap(selfiePath)
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_technician_avatar_1797523535912),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        )
    }
}

@Composable
fun PhotoPreviewDialog(
    imagePath: String,
    title: String,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = imagePath) {
        value = SelfieHelper.loadSelfieImageBitmap(imagePath)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Text(
                    text = if (strings.language == AppLanguage.HI) "दस्तावेज़ फोटो अपलोड नहीं है।" else "No document image attached.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeBtn)
            }
        }
    )
}

@Composable
fun LanguageTogglePill(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Translate,
                contentDescription = "Toggle Language",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (language == AppLanguage.EN) "EN | हिं" else "हिं | EN",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppliCareTopBar(
    language: AppLanguage,
    unreadCount: Int,
    onToggleLanguage: () -> Unit,
    onOpenNotifications: () -> Unit,
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    onOpenHelp: (() -> Unit)? = null,
    onOpenSos: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        ),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppliCareLogoMark(size = 34.dp)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = titleOverride ?: strings.appName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleOverride ?: strings.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            if (onOpenHelp != null) {
                IconButton(
                    onClick = onOpenHelp,
                    modifier = Modifier.testTag("topbar_ai_help_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = strings.aiHelpBtn,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (onOpenSos != null) {
                IconButton(
                    onClick = onOpenSos,
                    modifier = Modifier.testTag("topbar_sos_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sos,
                        contentDescription = strings.sosBtn,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            LanguageTogglePill(language = language, onToggle = onToggleLanguage)
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("notifications_bell_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge {
                                Text(text = if (unreadCount > 9) "9+" else unreadCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = strings.notificationsTitle,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (onSignOut != null) {
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("topbar_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = strings.signOutBtn,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    )
}

@Composable
fun WarrantyBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = SuccessContainer,
        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = SuccessGreen
            )
        }
    }
}

@Composable
fun StatusPill(status: BookingStatus) {
    val strings = LocalAppStrings.current
    val (bg, fg) = when (status) {
        BookingStatus.BOOKED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        BookingStatus.ASSIGNED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        BookingStatus.ON_THE_WAY -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        BookingStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        BookingStatus.COMPLETED -> SuccessContainer to SuccessGreen
        BookingStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = status.label(strings),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PhoneOtpCard(
    currentPhone: String,
    phoneVerified: Boolean,
    otpSession: OtpSession,
    onSendOtp: (String) -> Unit,
    onVerifyOtp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var phoneInput by remember(currentPhone) { mutableStateOf(currentPhone) }
    var otpInput by remember { mutableStateOf("") }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (phoneVerified) SuccessContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        text = strings.phoneOtpTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (phoneVerified) SuccessContainer else MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (phoneVerified) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (phoneVerified) SuccessGreen else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (phoneVerified) strings.otpVerifiedBadge else strings.otpNotVerifiedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (phoneVerified) SuccessGreen else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Text(
                text = strings.phoneOtpSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { value -> phoneInput = value.filter { it.isDigit() }.take(10) },
                    label = { Text(strings.mobileNumberLabel) },
                    prefix = { Text("+91 ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("otp_phone_input")
                )
                Button(
                    onClick = { onSendOtp(phoneInput) },
                    modifier = Modifier.testTag("send_otp_button")
                ) {
                    Text(strings.sendOtpBtn)
                }
            }

            if (otpSession.sent) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${strings.otpSentMessage}: ${otpSession.generatedCode}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { value -> otpInput = value.filter { it.isDigit() }.take(6) },
                        label = { Text(strings.enterOtpLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("otp_code_input")
                    )
                    Button(
                        onClick = { onVerifyOtp(otpInput) },
                        modifier = Modifier.testTag("verify_otp_button")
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
}

@Composable
fun LiveTrackingMap(
    customerLat: Double,
    customerLng: Double,
    techLat: Double,
    techLng: Double,
    status: BookingStatus,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val pulseTransition = rememberInfiniteTransition(label = "techPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseRadius"
    )

    val distKm = remember(customerLat, customerLng, techLat, techLng) {
        haversineKm(customerLat, customerLng, techLat, techLng)
    }
    val etaMins = when (status) {
        BookingStatus.COMPLETED, BookingStatus.IN_PROGRESS -> 0
        BookingStatus.CANCELLED -> 0
        else -> ((distKm * 4.5).toInt()).coerceIn(3, 35)
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    val bgTop = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    val bgBottom = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(MaterialTheme.shapes.large)
                .background(Brush.linearGradient(listOf(bgTop, bgBottom)))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stepX = size.width / 6f
                val stepY = size.height / 4f
                for (i in 1..5) {
                    drawLine(
                        color = gridColor,
                        start = Offset(stepX * i, 0f),
                        end = Offset(stepX * i, size.height),
                        strokeWidth = 2f
                    )
                }
                for (j in 1..3) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, stepY * j),
                        end = Offset(size.width, stepY * j),
                        strokeWidth = 2f
                    )
                }

                val customerPos = Offset(size.width * 0.78f, size.height * 0.34f)
                val progress = when (status) {
                    BookingStatus.BOOKED -> 0.12f
                    BookingStatus.ASSIGNED -> 0.32f
                    BookingStatus.ON_THE_WAY -> (1f - (distKm / 3.0).toFloat().coerceIn(0.08f, 0.7f))
                    BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED -> 0.96f
                    BookingStatus.CANCELLED -> 0.1f
                }
                val startPos = Offset(size.width * 0.16f, size.height * 0.74f)
                val techPos = Offset(
                    x = startPos.x + (customerPos.x - startPos.x) * progress,
                    y = startPos.y + (customerPos.y - startPos.y) * progress
                )

                drawLine(
                    color = primary.copy(alpha = 0.75f),
                    start = techPos,
                    end = customerPos,
                    strokeWidth = 7f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                )

                drawCircle(color = secondary.copy(alpha = 0.2f), radius = 30f, center = customerPos)
                drawCircle(color = secondary, radius = 14f, center = customerPos)

                drawCircle(color = tertiary.copy(alpha = 0.25f), radius = 28f * pulse, center = techPos)
                drawCircle(color = primary, radius = 16f, center = techPos)
                drawCircle(color = Color.White, radius = 6f, center = techPos)
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
                    Text(
                        text = "${strings.etaLabel}: ${if (etaMins == 0) "0 min" else "$etaMins min"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
                    Text(
                        text = "${strings.distanceLabel}: ${"%.1f".format(distKm)} km",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
                    Text(
                        text = "● ${strings.techPin}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondary) {
                    Text(
                        text = "● ${strings.customerHomePin}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    return r * (2 * atan2(sqrt(a), sqrt(1 - a)))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<AppNotification>,
    language: AppLanguage,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.notificationsTitle,
                    style = MaterialTheme.typography.titleLarge
                )
                Row {
                    if (notifications.any { !it.readFlag }) {
                        TextButton(onClick = onMarkAllRead) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.markAllRead)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            if (notifications.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = strings.noNotifications,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(340.dp)
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.readFlag) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!notif.readFlag) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = notif.title(language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = notif.body(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiHelpBottomSheet(
    language: AppLanguage,
    portalRole: AppRole,
    messages: List<HelpChatMessage>,
    uiState: UiState<Boolean>,
    assignedTechName: String = "",
    assignedTechPhone: String = "",
    onSendMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var lastSentText by remember { mutableStateOf("") }

    val quickPrompts = if (portalRole == AppRole.TECHNICIAN) {
        if (language == AppLanguage.HI) {
            listOf("ग्राहक का पता नहीं मिल रहा", "स्पेयर पार्ट उपलब्ध नहीं है", "ग्राहक से संपर्क नहीं हो रहा")
        } else {
            listOf("Unable to locate customer", "Spare part needed from office", "Customer not reachable")
        }
    } else {
        if (language == AppLanguage.HI) {
            listOf("मेरी बुकिंग कब आएगी?", "पेमेंट या GST जानकारी चाहिए", "रिपेयर के बाद फिर समस्या आई")
        } else {
            listOf("When will technician arrive?", "Payment / 18% GST question", "Issue came back after repair")
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.aiHelpTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ) {
                Text(
                    text = strings.aiHelpSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                quickPrompts.forEach { prompt ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            lastSentText = prompt
                            onSendMessage(prompt)
                        },
                        label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Row(
                        horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (msg.isFromUser) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isFromUser) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!msg.isFromUser) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = strings.aiHelpSharedAdminNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState is UiState.Loading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = if (language == AppLanguage.HI) "AI उत्तर लिख रहा है..." else "AI Help is typing...",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (uiState is UiState.Error) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        if (lastSentText.isNotBlank()) {
                            TextButton(onClick = { onSendMessage(lastSentText) }) {
                                Text(strings.aiHelpRetryBtn)
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it.take(400) },
                    placeholder = { Text(strings.aiHelpPlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_help_input")
                )
                Button(
                    onClick = {
                        val txt = inputText.trim()
                        if (txt.isNotBlank()) {
                            lastSentText = txt
                            onSendMessage(txt)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && uiState !is UiState.Loading,
                    modifier = Modifier.testTag("ai_help_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.aiHelpSendBtn, modifier = Modifier.size(18.dp))
                }
            }

            if (portalRole == AppRole.CUSTOMER && assignedTechPhone.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91$assignedTechPhone"))
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.callAssignedTechBtn}: $assignedTechName (+91 $assignedTechPhone)")
                }
            }
        }
    }
}

@Composable
fun SosAlertDialog(
    onSendSos: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var noteInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Sos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
        },
        title = { Text(strings.sosTitle, color = MaterialTheme.colorScheme.error) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.sosSubtitle, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it.take(300) },
                    label = { Text(strings.sosNoteLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sos_note_input")
                )
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${PricingConstants.DISPATCH_PHONE}"))
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.sosCallHelplineBtn)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSendSos(noteInput)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("sos_confirm_button")
            ) {
                Text(strings.sosSendAlertBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeBtn) }
        }
    )
}

@Composable
fun PricingBreakdownBox(
    appliance: ApplianceType = ApplianceType.WASHING_MACHINE_SEMI,
    partsCharge: Long = 0L,
    extraWorkCharge: Long = 0L,
    gstAmount: Long = 0L,
    showPendingGstNote: Boolean = false,
    partsNotes: String = "",
    estimateItems: List<EstimatePartItem> = emptyList()
) {
    val strings = LocalAppStrings.current
    val basePrice = appliance.basePrice
    val serviceCharge = appliance.serviceCharge
    val subtotal = basePrice + serviceCharge + partsCharge + extraWorkCharge
    val grandTotal = subtotal + gstAmount

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = strings.priceSummaryTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            PriceRow(strings.visitChargeLabel, "₹$basePrice")
            if (serviceCharge > 0L) {
                PriceRow(strings.serviceChargeLabel, "₹$serviceCharge")
            }
            if (estimateItems.isNotEmpty()) {
                estimateItems.forEach { item ->
                    PriceRow(item.name, "₹${item.price}")
                }
            } else if (partsCharge > 0) {
                PriceRow(strings.partsCostLabel, "₹$partsCharge")
            }
            if (extraWorkCharge > 0) {
                PriceRow(strings.extraLaborLabel, "₹$extraWorkCharge")
            }
            if (partsNotes.isNotBlank() && estimateItems.isEmpty()) {
                Text(
                    text = partsNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (serviceCharge > 0L || partsCharge > 0L || extraWorkCharge > 0L) {
                PriceRow(strings.baseSubtotalLabel, "₹$subtotal")
            }
            if (gstAmount > 0L) {
                PriceRow(strings.gstLabel, "₹$gstAmount")
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.grandTotalLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "₹$grandTotal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (gstAmount > 0L) {
                Text(
                    text = strings.gstOnPaymentNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen,
                    fontWeight = FontWeight.SemiBold
                )
            } else if (showPendingGstNote) {
                Text(
                    text = strings.gstPendingNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = strings.partsAfterInspectionNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PriceRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
