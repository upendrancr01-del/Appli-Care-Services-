package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.SelfieHelper
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.ApplianceType
import com.example.model.Booking
import com.example.model.BookingStatus
import com.example.model.EstimatePartItem
import com.example.model.EstimateStatus
import com.example.model.PaymentStatus
import com.example.model.PricingConstants
import com.example.model.Technician
import com.example.model.UiState
import com.example.ui.components.LocalSelfieThumbnail
import com.example.ui.components.PhotoPreviewDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.WarrantyBadge
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.launch

@Composable
fun TechnicianPortalScreen(
    language: AppLanguage,
    partnerName: String,
    partnerPhone: String,
    technicianProfile: Technician? = null,
    techJobsState: UiState<List<Booking>>,
    onOpenHelp: () -> Unit,
    onOpenSos: () -> Unit,
    onUpdatePartnerPhotoAndKyc: (
        profilePhotoPath: String?,
        aadhaarPhotoPath: String?,
        panPhotoPath: String?,
        passbookPhotoPath: String?
    ) -> Unit = { _, _, _, _ -> },
    onStartJobWithSelfie: (booking: Booking, selfiePath: String) -> Unit,
    onSendEstimate: (
        booking: Booking,
        diagnosedIssue: String,
        estimateItems: List<EstimatePartItem>,
        extraWorkCharge: Long,
        partsNotes: String
    ) -> Unit,
    onUpdateJob: (
        booking: Booking,
        newStatus: BookingStatus,
        partsCharge: Long,
        extraWorkCharge: Long,
        partsNotes: String,
        moveCloser: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Assigned, 1 = Closed, 2 = Account & Rating
    var previewPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (techJobsState is UiState.Loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val assignedJobs = (techJobsState as? UiState.Success)?.data.orEmpty()
    val openJobs = assignedJobs.filter {
        it.statusEnum != BookingStatus.COMPLETED && it.statusEnum != BookingStatus.CANCELLED
    }
    val closedJobs = assignedJobs.filter {
        it.statusEnum == BookingStatus.COMPLETED || it.statusEnum == BookingStatus.CANCELLED
    }
    val completedJobs = assignedJobs.filter { it.statusEnum == BookingStatus.COMPLETED }
    val ratedJobs = assignedJobs.filter { it.rating > 0L }
    val displayedRating = if (ratedJobs.isNotEmpty()) {
        ratedJobs.map { it.rating }.average()
    } else {
        technicianProfile?.rating ?: 4.9
    }
    val totalEarnings = completedJobs.sumOf { it.totalAmount }
    val todayEarnings = completedJobs.take(5).sumOf { it.totalAmount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            LocalSelfieThumbnail(
                                selfiePath = technicianProfile?.profilePhotoPath.orEmpty(),
                                contentDescription = technicianProfile?.name ?: partnerName,
                                size = 54.dp,
                                modifier = Modifier.clickable {
                                    val path = technicianProfile?.profilePhotoPath.orEmpty()
                                    if (path.isNotBlank()) {
                                        previewPhoto = path to strings.accountPhotoLabel
                                    } else {
                                        selectedTab = 2
                                    }
                                }
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = technicianProfile?.name ?: partnerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "${technicianProfile?.badgeCode ?: "Partner"} • +91 $partnerPhone",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                if (technicianProfile?.kycVerified == true) {
                                    Spacer(Modifier.padding(top = 2.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = SuccessContainer
                                    ) {
                                        Text(
                                            text = "✓ ${strings.kycVerifiedBadge}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            onClick = { selectedTab = 2 },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = strings.avgRatingLabel,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "%.1f".format(displayedRating),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TechMetricTile(
                            label = strings.todayEarningsLabel,
                            value = "₹$todayEarnings",
                            modifier = Modifier.weight(1f)
                        )
                        TechMetricTile(
                            label = strings.totalEarningsLabel,
                            value = "₹$totalEarnings",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TechMetricTile(
                            label = strings.openJobsLabel,
                            value = "${openJobs.size}",
                            modifier = Modifier.weight(1f)
                        )
                        TechMetricTile(
                            label = strings.completedJobsLabel,
                            value = "${maxOf(completedJobs.size.toLong(), technicianProfile?.completedJobs ?: 0L)}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onOpenHelp,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).testTag("partner_ai_help_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.aiHelpBtn, maxLines = 1)
                        }
                        Button(
                            onClick = onOpenSos,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).testTag("partner_sos_button")
                        ) {
                            Icon(Icons.Rounded.Sos, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.sosBtn, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("${strings.openJobsTab} (${openJobs.size})") },
                        modifier = Modifier.testTag("tech_tab_open")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("${strings.closedJobsTab} (${closedJobs.size})") },
                        modifier = Modifier.testTag("tech_tab_closed")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        label = { Text(strings.partnerAccountTab) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("tech_tab_account")
                    )
                }
            }
        }

        if (selectedTab == 2) {
            item {
                PartnerAccountAndRatingView(
                    language = language,
                    partnerName = partnerName,
                    partnerPhone = partnerPhone,
                    technician = technicianProfile,
                    displayedRating = displayedRating,
                    completedJobsCount = maxOf(completedJobs.size.toLong(), technicianProfile?.completedJobs ?: 0L),
                    ratedBookings = ratedJobs,
                    onUpdatePhotoAndKyc = onUpdatePartnerPhotoAndKyc,
                    onPreviewPhoto = { path, title -> previewPhoto = path to title }
                )
            }
        } else {
            val displayed = if (selectedTab == 0) openJobs else closedJobs
            if (displayed.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.noBookingsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.noAssignedJobsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(displayed, key = { it.id }) { booking ->
                    TechnicianJobCard(
                        language = language,
                        booking = booking,
                        onStartJobWithSelfie = { path -> onStartJobWithSelfie(booking, path) },
                        onSendEstimate = { diagnosed, items, extra, notes ->
                            onSendEstimate(booking, diagnosed, items, extra, notes)
                        },
                        onUpdateJob = { newStatus, parts, extra, notes, moveCloser ->
                            onUpdateJob(booking, newStatus, parts, extra, notes, moveCloser)
                        }
                    )
                }
            }
        }
    }

    previewPhoto?.let { (path, title) ->
        PhotoPreviewDialog(
            imagePath = path,
            title = title,
            onDismiss = { previewPhoto = null }
        )
    }
}

@Composable
private fun TechMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

private class EditablePartRow(
    initialName: String,
    initialPriceText: String
) {
    var name by mutableStateOf(initialName)
    var priceText by mutableStateOf(initialPriceText)
}

@Composable
private fun TechnicianJobCard(
    language: AppLanguage,
    booking: Booking,
    onStartJobWithSelfie: (String) -> Unit,
    onSendEstimate: (String, List<EstimatePartItem>, Long, String) -> Unit,
    onUpdateJob: (
        newStatus: BookingStatus,
        partsCharge: Long,
        extraWorkCharge: Long,
        partsNotes: String,
        moveCloser: Boolean
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val status = booking.statusEnum

    var diagnosedProblemInput by remember(booking.id, booking.diagnosedIssue) {
        mutableStateOf(booking.diagnosedIssue)
    }
    val partRows = remember(booking.id, booking.estimateItems) {
        mutableStateListOf<EditablePartRow>().apply {
            if (booking.estimateItems.isNotEmpty()) {
                booking.estimateItems.forEach { add(EditablePartRow(it.name, it.price.toString())) }
            } else {
                add(EditablePartRow("", ""))
            }
        }
    }
    var extraPriceInput by remember(booking.id, booking.extraWorkCharge) {
        mutableStateOf(if (booking.extraWorkCharge > 0L) booking.extraWorkCharge.toString() else "0")
    }
    var partsNotesInput by remember(booking.id, booking.partsNotes) {
        mutableStateOf(booking.partsNotes)
    }
    var selfieMessage by remember { mutableStateOf<String?>(null) }

    val takeSelfieLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val savedPath = SelfieHelper.saveTechnicianSelfieBitmap(context, booking.id, bitmap)
            selfieMessage = null
            onStartJobWithSelfie(savedPath)
        } else {
            selfieMessage = strings.selfieRequiredToStartMsg
        }
    }

    val partsTotal = partRows.sumOf { it.priceText.toLongOrNull() ?: 0L }
    val extraVal = extraPriceInput.toLongOrNull() ?: 0L
    val baseAndService = booking.visitCharge + booking.serviceCharge
    val subtotal = baseAndService + partsTotal + extraVal
    val gstVal = if (booking.gstAmount > 0L || booking.paymentStatusEnum != PaymentStatus.PENDING) {
        PricingConstants.calculateGst(subtotal)
    } else 0L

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
                            .size(54.dp)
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
                            text = "ID: ${booking.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(status = status)
            }

            WarrantyBadge(text = strings.warranty90Badge)

            // Full Customer Information Box (Name, Age, Email, Phone, Product, Issue, Time, Address & GPS)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val emailText = if (booking.customerEmail.isNotBlank()) " • ${booking.customerEmail}" else ""
                    InfoDetailRow(
                        icon = Icons.Rounded.Person,
                        label = booking.customerName,
                        value = "+91 ${booking.customerPhone}$emailText"
                    )
                    InfoDetailRow(
                        icon = Icons.Rounded.Schedule,
                        label = strings.scheduledVisitLabel,
                        value = "${booking.scheduledDate} • ${booking.timeSlot}"
                    )
                    InfoDetailRow(
                        icon = Icons.Rounded.Build,
                        label = strings.customerIssueLabel,
                        value = booking.issueDescription.ifBlank { booking.applianceEnum.subtitle(language) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.customerLocationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(text = booking.customerAddress, style = MaterialTheme.typography.bodySmall)
                            if (booking.customerLandmark.isNotBlank()) {
                                Text(
                                    text = "${strings.landmarkLabel}: ${booking.customerLandmark}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "GPS: ${"%.4f".format(booking.customerLat)}, ${"%.4f".format(booking.customerLng)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val uri = Uri.parse("geo:${booking.customerLat},${booking.customerLng}?q=${booking.customerLat},${booking.customerLng}(${Uri.encode(booking.customerName)})")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.openInMapsBtn, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91${booking.customerPhone}"))
                        runCatching { context.startActivity(intent) }
                    }
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = "Call Customer", modifier = Modifier.size(16.dp))
                }
            }

            if (booking.techSelfiePath.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = SuccessContainer.copy(alpha = 0.45f),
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
                        Text(
                            text = strings.selfieVerifiedBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }
                }
            }

            // Inspection Problem & Itemized Spare Parts Estimate Builder (available once job started with selfie / in progress)
            if (status == BookingStatus.IN_PROGRESS || status == BookingStatus.ON_THE_WAY) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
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
                                text = strings.estimatePendingApprovalTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (booking.estimateStatusEnum != EstimateStatus.NONE) {
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
                                    Text(
                                        text = when (booking.estimateStatusEnum) {
                                            EstimateStatus.SENT -> strings.estimateSentBadge
                                            EstimateStatus.APPROVED -> strings.estimateApprovedBadge
                                            EstimateStatus.DECLINED -> strings.estimateDeclinedBadge
                                            EstimateStatus.NONE -> ""
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (booking.estimateStatusEnum == EstimateStatus.APPROVED) SuccessGreen else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = diagnosedProblemInput,
                            onValueChange = { diagnosedProblemInput = it.take(250) },
                            label = { Text(strings.diagnosedProblemLabel) },
                            modifier = Modifier.fillMaxWidth().testTag("tech_diagnosed_input_${booking.id}")
                        )

                        partRows.forEachIndexed { idx, row ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = row.name,
                                    onValueChange = { row.name = it.take(60) },
                                    label = { Text(strings.partNameLabel) },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.58f)
                                )
                                OutlinedTextField(
                                    value = row.priceText,
                                    onValueChange = { row.priceText = it.filter { c -> c.isDigit() }.take(5) },
                                    label = { Text(strings.partPriceLabel) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.32f)
                                )
                                if (partRows.size > 1) {
                                    IconButton(onClick = { partRows.removeAt(idx) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove part", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }

                        TextButton(onClick = { partRows.add(EditablePartRow("", "")) }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addPartItemBtn)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = extraPriceInput,
                                onValueChange = { extraPriceInput = it.filter { c -> c.isDigit() }.take(5) },
                                label = { Text(strings.extraWorkInputLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.45f)
                            )
                            OutlinedTextField(
                                value = partsNotesInput,
                                onValueChange = { partsNotesInput = it.take(180) },
                                label = { Text(strings.partsNeededLabel) },
                                singleLine = true,
                                modifier = Modifier.weight(0.55f)
                            )
                        }

                        val basePrefix = if (booking.serviceCharge > 0L) "Base+Service" else strings.visitChargeLabel
                        Text(
                            text = "${strings.grandTotalLabel}: ₹${subtotal + gstVal} ($basePrefix ₹$baseAndService + Parts/Extra ₹${partsTotal + extraVal}" +
                                (if (gstVal > 0L) " + 18% GST ₹$gstVal" else "") + ")",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Button(
                            onClick = {
                                val items = partRows
                                    .filter { it.name.isNotBlank() }
                                    .map { EstimatePartItem(it.name.trim(), it.priceText.toLongOrNull() ?: 0L) }
                                onSendEstimate(diagnosedProblemInput, items, extraVal, partsNotesInput)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tech_send_estimate_${booking.id}")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.sendEstimateToCustomerBtn)
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        onUpdateJob(status, partsTotal, extraVal, partsNotesInput, true)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.moveCloserBtn)
                }
            }

            if (!selfieMessage.isNullOrBlank()) {
                Text(
                    text = selfieMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Status Action Button (Assigned -> On The Way -> Selfie Start -> Completed)
            when (status) {
                BookingStatus.ASSIGNED -> {
                    Button(
                        onClick = {
                            onUpdateJob(BookingStatus.ON_THE_WAY, partsTotal, extraVal, partsNotesInput, true)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.markOnTheWayBtn)
                    }
                }
                BookingStatus.ON_THE_WAY -> {
                    Button(
                        onClick = { takeSelfieLauncher.launch(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tech_selfie_start_${booking.id}")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.takeSelfieStartBtn)
                    }
                }
                BookingStatus.IN_PROGRESS -> {
                    Button(
                        onClick = {
                            onUpdateJob(BookingStatus.COMPLETED, partsTotal, extraVal, partsNotesInput, true)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.completeRepairBtn)
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun InfoDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(6.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartnerAccountAndRatingView(
    language: AppLanguage,
    partnerName: String,
    partnerPhone: String,
    technician: Technician?,
    displayedRating: Double,
    completedJobsCount: Long,
    ratedBookings: List<Booking>,
    onUpdatePhotoAndKyc: (
        profilePhotoPath: String?,
        aadhaarPhotoPath: String?,
        panPhotoPath: String?,
        passbookPhotoPath: String?
    ) -> Unit,
    onPreviewPhoto: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingDocTarget by remember { mutableStateOf("profile") }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val path = SelfieHelper.saveTechnicianDocBitmap(context, pendingDocTarget, bitmap)
            when (pendingDocTarget) {
                "profile" -> onUpdatePhotoAndKyc(path, null, null, null)
                "aadhaar" -> onUpdatePhotoAndKyc(null, path, null, null)
                "pan" -> onUpdatePhotoAndKyc(null, null, path, null)
                "passbook" -> onUpdatePhotoAndKyc(null, null, null, path)
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val target = pendingDocTarget
            scope.launch {
                val path = SelfieHelper.saveTechnicianDocUri(context, target, uri)
                if (path != null) {
                    when (target) {
                        "profile" -> onUpdatePhotoAndKyc(path, null, null, null)
                        "aadhaar" -> onUpdatePhotoAndKyc(null, path, null, null)
                        "pan" -> onUpdatePhotoAndKyc(null, null, path, null)
                        "passbook" -> onUpdatePhotoAndKyc(null, null, null, path)
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        // 1. Official Partner ID Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.partnerIdCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (technician?.kycVerified == true) SuccessContainer else MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = if (technician?.kycVerified == true) strings.kycVerifiedBadge else strings.kycPendingBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (technician?.kycVerified == true) SuccessGreen else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LocalSelfieThumbnail(
                        selfiePath = technician?.profilePhotoPath.orEmpty(),
                        contentDescription = strings.accountPhotoLabel,
                        size = 76.dp,
                        modifier = Modifier.clickable {
                            val path = technician?.profilePhotoPath.orEmpty()
                            if (path.isNotBlank()) onPreviewPhoto(path, strings.accountPhotoLabel)
                        }
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = technician?.name ?: partnerName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${technician?.badgeCode ?: "AC-PARTNER"} • +91 ${technician?.phone ?: partnerPhone}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    pendingDocTarget = "profile"
                                    cameraLauncher.launch(null)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.takePhotoBtn, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingDocTarget = "profile"
                                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.chooseGalleryBtn, maxLines = 1)
                            }
                        }
                    }
                }

                HorizontalDivider()

                if (!technician?.dateOfBirth.isNullOrBlank()) {
                    InfoDetailRow(
                        icon = Icons.Rounded.Cake,
                        label = strings.dobLabel,
                        value = technician!!.dateOfBirth
                    )
                }
                InfoDetailRow(
                    icon = Icons.Rounded.LocationOn,
                    label = strings.cityLabel,
                    value = technician?.city?.ifBlank { "New Delhi" } ?: "New Delhi"
                )
                val specNames = technician?.specialties.orEmpty().map { raw ->
                    ApplianceType.entries.firstOrNull { it.name == raw }?.title(language) ?: raw
                }
                if (specNames.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        specNames.forEach { label ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. KYC & Bank Details Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SuccessGreen)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.kycDocsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                PartnerDocSummaryRow(
                    icon = Icons.Rounded.CreditCard,
                    title = strings.aadhaarPhotoLabel,
                    subtitle = technician?.aadhaarNumber?.takeIf { it.length == 12 }
                        ?.let { "XXXX-XXXX-${it.takeLast(4)}" } ?: "—",
                    photoPath = technician?.aadhaarPhotoPath.orEmpty(),
                    onPreview = { path -> onPreviewPhoto(path, strings.aadhaarPhotoLabel) },
                    onPickCamera = {
                        pendingDocTarget = "aadhaar"
                        cameraLauncher.launch(null)
                    },
                    onPickGallery = {
                        pendingDocTarget = "aadhaar"
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                HorizontalDivider()
                PartnerDocSummaryRow(
                    icon = Icons.Rounded.Badge,
                    title = strings.panPhotoLabel,
                    subtitle = technician?.panNumber?.ifBlank { "—" } ?: "—",
                    photoPath = technician?.panPhotoPath.orEmpty(),
                    onPreview = { path -> onPreviewPhoto(path, strings.panPhotoLabel) },
                    onPickCamera = {
                        pendingDocTarget = "pan"
                        cameraLauncher.launch(null)
                    },
                    onPickGallery = {
                        pendingDocTarget = "pan"
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                HorizontalDivider()
                val bankText = buildString {
                    val ac = technician?.bankAccountNumber.orEmpty()
                    val ifsc = technician?.ifscCode.orEmpty()
                    if (ac.isNotBlank()) append("A/C: $ac")
                    if (ifsc.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append("IFSC: $ifsc")
                    }
                    if (isEmpty()) append("—")
                }
                PartnerDocSummaryRow(
                    icon = Icons.Rounded.AccountBalance,
                    title = strings.passbookPhotoLabel,
                    subtitle = bankText,
                    photoPath = technician?.passbookPhotoPath.orEmpty(),
                    onPreview = { path -> onPreviewPhoto(path, strings.passbookPhotoLabel) },
                    onPickCamera = {
                        pendingDocTarget = "passbook"
                        cameraLauncher.launch(null)
                    },
                    onPickGallery = {
                        pendingDocTarget = "passbook"
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
            }
        }

        // 3. Customer Ratings & Reviews Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.myRatingsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${"%.1f".format(displayedRating)} / 5.0",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Text(
                    text = "${ratedBookings.size} ${strings.avgRatingLabel} • $completedJobsCount ${strings.completedJobsLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (ratedBookings.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.noReviewsYetMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    ratedBookings.forEach { booking ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${booking.customerName} • ${booking.applianceEnum.title(language)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        repeat(booking.rating.toInt().coerceIn(1, 5)) {
                                            Icon(
                                                Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = Color(0xFFF59E0B),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                                if (booking.reviewTags.isNotEmpty()) {
                                    Text(
                                        text = booking.reviewTags.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (booking.reviewText.isNotBlank()) {
                                    Text(
                                        text = "\"${booking.reviewText}\"",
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
}

@Composable
private fun PartnerDocSummaryRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    photoPath: String,
    onPreview: (String) -> Unit,
    onPickCamera: () -> Unit,
    onPickGallery: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (photoPath.isNotBlank()) {
                LocalSelfieThumbnail(
                    selfiePath = photoPath,
                    contentDescription = title,
                    size = 48.dp,
                    modifier = Modifier.clickable { onPreview(photoPath) }
                )
            } else {
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        text = strings.kycPendingBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        if (photoPath.isBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onPickCamera, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.takePhotoBtn, maxLines = 1)
                }
                OutlinedButton(onClick = onPickGallery, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.chooseGalleryBtn, maxLines = 1)
                }
            }
        }
    }
}
