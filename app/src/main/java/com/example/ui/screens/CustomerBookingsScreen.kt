package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.CustomerDispatchHelper
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.Booking
import com.example.model.BookingStatus
import com.example.model.EstimateStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.PricingConstants
import com.example.model.UiState
import com.example.ui.components.LiveTrackingMap
import com.example.ui.components.LocalSelfieThumbnail
import com.example.ui.components.PricingBreakdownBox
import com.example.ui.components.StatusPill
import com.example.ui.components.WarrantyBadge
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun CustomerBookingsScreen(
    language: AppLanguage,
    bookingsState: UiState<List<Booking>>,
    onPayBooking: (Booking, PaymentMethod) -> Unit,
    onCancelBooking: (Booking) -> Unit,
    onRespondEstimate: (Booking, Boolean) -> Unit,
    onSubmitReview: (bookingId: String, rating: Int, text: String, tags: List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var trackedBookingId by remember { mutableStateOf<String?>(null) }
    var paymentTarget by remember { mutableStateOf<Booking?>(null) }
    var reviewTarget by remember { mutableStateOf<Booking?>(null) }

    when (bookingsState) {
        is UiState.Loading -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(text = bookingsState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val bookings = bookingsState.data
            if (bookings.isEmpty()) {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.noBookingsTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.noBookingsSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = strings.myBookingsTitle,
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                    items(bookings, key = { it.id }) { booking ->
                        BookingItemCard(
                            language = language,
                            booking = booking,
                            onTrack = { trackedBookingId = booking.id },
                            onPay = { paymentTarget = booking },
                            onCancel = { onCancelBooking(booking) },
                            onRespondEstimate = { approve -> onRespondEstimate(booking, approve) },
                            onReview = { reviewTarget = booking }
                        )
                    }
                }

                val liveBooking = bookings.firstOrNull { it.id == trackedBookingId }
                if (liveBooking != null) {
                    LiveTrackingSheet(
                        language = language,
                        booking = liveBooking,
                        onDismiss = { trackedBookingId = null }
                    )
                }
            }
        }
    }

    paymentTarget?.let { booking ->
        QuickPayDialog(
            booking = booking,
            onConfirmPay = { method ->
                onPayBooking(booking, method)
                paymentTarget = null
            },
            onDismiss = { paymentTarget = null }
        )
    }

    reviewTarget?.let { booking ->
        ReviewDialog(
            language = language,
            onSubmit = { rating, comment, tags ->
                onSubmitReview(booking.id, rating, comment, tags)
                reviewTarget = null
            },
            onDismiss = { reviewTarget = null }
        )
    }
}

@Composable
private fun BookingItemCard(
    language: AppLanguage,
    booking: Booking,
    onTrack: () -> Unit,
    onPay: () -> Unit,
    onCancel: () -> Unit,
    onRespondEstimate: (Boolean) -> Unit,
    onReview: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val status = booking.statusEnum
    val payStatus = booking.paymentStatusEnum

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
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
                    Image(
                        painter = painterResource(id = booking.applianceEnum.imageRes),
                        contentDescription = booking.applianceEnum.title(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = booking.applianceEnum.title(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${booking.scheduledDate} • ${booking.timeSlot}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(status = status)
            }

            if (booking.assignedTechName.isNotBlank()) {
                Text(
                    text = "${strings.assignedPartnerLabel}: ${booking.assignedTechName} (+91 ${booking.assignedTechPhone})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (status == BookingStatus.BOOKED) {
                Text(
                    text = strings.awaitingAdminAssignmentLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Technician Start-Job Selfie Proof
            if (booking.techSelfiePath.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = SuccessContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        LocalSelfieThumbnail(
                            selfiePath = booking.techSelfiePath,
                            contentDescription = strings.selfieVerifiedBadge,
                            size = 48.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.selfieVerifiedBadge,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen
                            )
                        }
                    }
                }
            }

            // Inspection Problem & Itemized Parts Estimate Card (with Approve / Decline)
            if (booking.estimateStatusEnum != EstimateStatus.NONE) {
                val estStatus = booking.estimateStatusEnum
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = when (estStatus) {
                        EstimateStatus.SENT -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        EstimateStatus.APPROVED -> SuccessContainer.copy(alpha = 0.45f)
                        EstimateStatus.DECLINED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                        EstimateStatus.NONE -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        1.dp,
                        when (estStatus) {
                            EstimateStatus.SENT -> MaterialTheme.colorScheme.tertiary
                            EstimateStatus.APPROVED -> SuccessGreen
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.estimatePendingApprovalTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    text = when (estStatus) {
                                        EstimateStatus.SENT -> strings.estimateSentBadge
                                        EstimateStatus.APPROVED -> strings.estimateApprovedBadge
                                        EstimateStatus.DECLINED -> strings.estimateDeclinedBadge
                                        EstimateStatus.NONE -> ""
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (booking.diagnosedIssue.isNotBlank()) {
                            Text(
                                text = "${strings.diagnosedProblemLabel}: ${booking.diagnosedIssue}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        booking.estimateItems.forEach { part ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("• ${part.name}", style = MaterialTheme.typography.bodySmall)
                                Text("₹${part.price}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (booking.extraWorkCharge > 0L) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("• ${strings.extraLaborLabel}", style = MaterialTheme.typography.bodySmall)
                                Text("₹${booking.extraWorkCharge}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (estStatus == EstimateStatus.SENT) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { onRespondEstimate(true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("approve_estimate_${booking.id}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.approveEstimateBtn, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onRespondEstimate(false) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("decline_estimate_${booking.id}")
                                ) {
                                    Text(strings.declineEstimateBtn, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            if (booking.issueDescription.isNotBlank()) {
                Text(
                    text = booking.issueDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = booking.customerAddress,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                WarrantyBadge(text = strings.warranty90Badge)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${booking.totalAmount} • ${payStatus.label(strings)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (booking.gstAmount > 0L) {
                        Text(
                            text = "incl. 18% GST (₹${booking.gstAmount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen
                        )
                    } else if (payStatus == PaymentStatus.PENDING) {
                        Text(
                            text = "+18% GST on Pay",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (status != BookingStatus.CANCELLED) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { CustomerDispatchHelper.sendViaWhatsApp(context, booking, language) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.sendViaWhatsAppBtn, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { CustomerDispatchHelper.sendViaSms(context, booking, language) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.sendViaSmsBtn, maxLines = 1)
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (status != BookingStatus.CANCELLED) {
                    OutlinedButton(
                        onClick = onTrack,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("track_booking_${booking.id}")
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.trackLiveBtn, maxLines = 1)
                    }
                }
                if (payStatus != PaymentStatus.PAID && status != BookingStatus.CANCELLED) {
                    Button(
                        onClick = onPay,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pay_booking_${booking.id}")
                    ) {
                        Icon(Icons.Rounded.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.payNowBtn, maxLines = 1)
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (status == BookingStatus.BOOKED || status == BookingStatus.ASSIGNED) {
                    TextButton(onClick = onCancel) {
                        Text(strings.cancelBookingBtn, color = MaterialTheme.colorScheme.error)
                    }
                }
                if (status == BookingStatus.COMPLETED && booking.rating == 0L) {
                    Button(
                        onClick = onReview,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.rateServiceBtn)
                    }
                } else if (booking.rating > 0L) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(booking.rating.toInt()) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (booking.reviewText.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = booking.reviewText,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveTrackingSheet(
    language: AppLanguage,
    booking: Booking,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.liveTrackingTitle,
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                }
            }

            LiveTrackingMap(
                customerLat = booking.customerLat,
                customerLng = booking.customerLng,
                techLat = booking.techLat,
                techLng = booking.techLng,
                status = booking.statusEnum
            )

            // Technician Card (shows Selfie if verified on site)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    if (booking.techSelfiePath.isNotBlank()) {
                        LocalSelfieThumbnail(
                            selfiePath = booking.techSelfiePath,
                            contentDescription = booking.assignedTechName,
                            size = 50.dp
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_technician_avatar_1797523535912),
                            contentDescription = booking.assignedTechName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = booking.assignedTechName.ifBlank { "Awaiting Partner" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${booking.applianceEnum.title(language)} • ${booking.statusEnum.label(strings)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val tel = booking.assignedTechPhone.ifBlank { PricingConstants.DISPATCH_PHONE }
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$tel"))
                            runCatching { context.startActivity(intent) }
                        }
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Call Technician", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // 90-day warranty certificate
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    WarrantyBadge(text = strings.warrantyActiveTitle)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.warrantyDaysRemaining,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            PricingBreakdownBox(
                appliance = booking.applianceEnum,
                partsCharge = booking.partsCharge,
                extraWorkCharge = booking.extraWorkCharge,
                gstAmount = booking.gstAmount,
                showPendingGstNote = booking.gstAmount == 0L,
                partsNotes = booking.partsNotes,
                estimateItems = booking.estimateItems
            )
        }
    }
}

@Composable
private fun QuickPayDialog(
    booking: Booking,
    onConfirmPay: (PaymentMethod) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selected by remember { mutableStateOf(PaymentMethod.UPI) }
    val subtotal = booking.subtotalAmount
    val gst = PricingConstants.calculateGst(subtotal)
    val totalWithGst = subtotal + gst

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.paymentGatewayTitle} • ₹$totalWithGst") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.baseSubtotalLabel, style = MaterialTheme.typography.bodySmall)
                            Text("₹$subtotal", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.gstLabel, style = MaterialTheme.typography.bodySmall)
                            Text("₹$gst", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        HorizontalDivider()
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.grandTotalLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("₹$totalWithGst", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                listOf(PaymentMethod.UPI, PaymentMethod.CARD, PaymentMethod.NETBANKING).forEach { method ->
                    FilterChip(
                        selected = selected == method,
                        onClick = { selected = method },
                        label = { Text(method.label(strings)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmPay(selected) }) {
                Text("${strings.payNowBtn} ₹$totalWithGst")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeBtn)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewDialog(
    language: AppLanguage,
    onSubmit: (Int, String, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var stars by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    val tagOptions = if (language == AppLanguage.HI) {
        listOf("समय पर", "साफ काम", "असली पार्ट्स", "विनम्र")
    } else {
        listOf("Punctual", "Clean Work", "Genuine Parts", "Polite")
    }
    var selectedTags by remember { mutableStateOf(setOf(tagOptions.first())) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.reviewDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (1..5).forEach { idx ->
                        IconButton(onClick = { stars = idx }) {
                            Icon(
                                imageVector = if (idx <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "$idx stars",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tagOptions.forEach { tag ->
                        FilterChip(
                            selected = tag in selectedTags,
                            onClick = {
                                selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                            },
                            label = { Text(tag) }
                        )
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(300) },
                    label = { Text(strings.reviewHint) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(stars, comment, selectedTags.toList()) }) {
                Text(strings.submitReviewBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeBtn)
            }
        }
    )
}
