package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.auth.CustomerDispatchHelper
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.AppRole
import com.example.model.ApplianceType
import com.example.model.Booking
import com.example.model.BookingStatus
import com.example.model.EstimateStatus
import com.example.model.OfficeWorker
import com.example.model.PricingConstants
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.model.SupportTicketType
import com.example.model.Technician
import com.example.model.TechnicianApprovalStatus
import com.example.model.UiState
import com.example.ui.components.LocalSelfieThumbnail
import com.example.ui.components.PhotoPreviewDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun AdminPanelScreen(
    language: AppLanguage,
    adminName: String,
    adminPhone: String,
    isOwnerAdmin: Boolean,
    adminBookingsState: UiState<List<Booking>>,
    techniciansState: UiState<List<Technician>>,
    officeWorkersState: UiState<List<OfficeWorker>>,
    supportTicketsState: UiState<List<SupportTicket>>,
    onAssignTech: (booking: Booking, technician: Technician) -> Unit,
    onAddApprovedTechnician: (name: String, phone: String, pin: String, badge: String, specialties: List<String>, city: String) -> Unit,
    onApproveTechnician: (technician: Technician, pin: String) -> Unit,
    onRejectOrToggleTechnician: (technician: Technician, status: TechnicianApprovalStatus?, active: Boolean?) -> Unit,
    onAddOfficeWorker: (name: String, phone: String, pin: String) -> Unit,
    onToggleOfficeWorkerActive: (worker: OfficeWorker, active: Boolean) -> Unit,
    onSendPush: (recipientId: String, titleEn: String, titleHi: String, bodyEn: String, bodyHi: String) -> Unit,
    onResolveSupportTicket: (ticketId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var subTab by remember { mutableIntStateOf(0) } // 0=Bookings, 1=Help&SOS, 2=Partners, 3=Staff, 4=Alerts
    var showAddTechDialog by remember { mutableStateOf(false) }
    var showAddWorkerDialog by remember { mutableStateOf(false) }
    var assignTargetBooking by remember { mutableStateOf<Booking?>(null) }
    var approveTargetTech by remember { mutableStateOf<Technician?>(null) }
    var inspectKycTech by remember { mutableStateOf<Technician?>(null) }
    var previewPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }

    val bookings = (adminBookingsState as? UiState.Success)?.data.orEmpty()
    val technicians = (techniciansState as? UiState.Success)?.data.orEmpty()
    val officeWorkers = (officeWorkersState as? UiState.Success)?.data.orEmpty()
    val supportTickets = (supportTicketsState as? UiState.Success)?.data.orEmpty()

    val openSupportCount = supportTickets.count { it.statusEnum == SupportTicketStatus.OPEN }
    val pendingTechs = technicians.filter { it.approvalEnum == TechnicianApprovalStatus.PENDING }
    val approvedTechs = technicians.filter { it.approvalEnum == TechnicianApprovalStatus.APPROVED }
    val activeApprovedTechs = approvedTechs.filter { it.active }
    val otherTechs = technicians.filter { it.approvalEnum == TechnicianApprovalStatus.REJECTED }

    if (adminBookingsState is UiState.Loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val totalRevenue = bookings.filter { it.statusEnum != BookingStatus.CANCELLED }.sumOf { it.totalAmount }
    val todayRevenue = bookings.take(6).filter { it.statusEnum != BookingStatus.CANCELLED }.sumOf { it.totalAmount }
    val rated = bookings.filter { it.rating > 0L }
    val avgRating = if (rated.isEmpty()) 4.9 else rated.map { it.rating }.average()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(text = strings.adminTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "$adminName • +91 $adminPhone" + if (isOwnerAdmin) " (Owner)" else " (Staff)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (openSupportCount > 0 || pendingTechs.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            text = if (openSupportCount > 0) "$openSupportCount SOS/Help" else "${pendingTechs.size} Pending",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiCard(strings.dailyEarningsLabel, "₹$todayRevenue", Modifier.weight(1f))
                    AdminKpiCard(strings.totalBookingsLabel, "${bookings.size}", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiCard(strings.activeTechsLabel, "${activeApprovedTechs.size}", Modifier.weight(1f))
                    AdminKpiCard(strings.avgRatingLabel, "${"%.1f".format(avgRating)} ★", Modifier.weight(1f))
                }
            }
        }

        // Sub-navigation chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                item {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = { Text("${strings.navAdminDashboard} (${bookings.size})") },
                        modifier = Modifier.testTag("admin_tab_bookings")
                    )
                }
                item {
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = {
                            val badge = if (openSupportCount > 0) " ($openSupportCount!)" else ""
                            Text("${strings.navAdminSupport}$badge")
                        },
                        modifier = Modifier.testTag("admin_tab_support")
                    )
                }
                item {
                    FilterChip(
                        selected = subTab == 2,
                        onClick = { subTab = 2 },
                        label = {
                            val badge = if (pendingTechs.isNotEmpty()) " (${pendingTechs.size}!)" else ""
                            Text("${strings.activeTechsLabel}$badge")
                        },
                        modifier = Modifier.testTag("admin_tab_partners")
                    )
                }
                item {
                    FilterChip(
                        selected = subTab == 3,
                        onClick = { subTab = 3 },
                        label = { Text("${strings.navAdminStaff} (${officeWorkers.size})") },
                        modifier = Modifier.testTag("admin_tab_staff")
                    )
                }
                item {
                    FilterChip(
                        selected = subTab == 4,
                        onClick = { subTab = 4 },
                        label = { Text(strings.navAdminAlerts) },
                        modifier = Modifier.testTag("admin_tab_alerts")
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.sendDetailsToOwnerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.sendDetailsToOwnerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item {
                    DailyRevenueChart(
                        title = strings.weeklyTrendTitle,
                        totalRevenue = totalRevenue,
                        bookings = bookings
                    )
                }
                if (bookings.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = strings.noBookingsTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                } else {
                    items(bookings, key = { it.id }) { booking ->
                        AdminBookingCard(
                            language = language,
                            booking = booking,
                            onOpenAssignPicker = { assignTargetBooking = booking }
                        )
                    }
                }
            }
            1 -> {
                item {
                    Text(
                        text = strings.supportInboxTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (supportTickets.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = strings.noSupportTicketsMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                } else {
                    items(supportTickets, key = { it.id }) { ticket ->
                        AdminSupportTicketCard(
                            ticket = ticket,
                            onResolve = { onResolveSupportTicket(ticket.id) }
                        )
                    }
                }
            }
            2 -> {
                item {
                    Button(
                        onClick = { showAddTechDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_add_partner_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addTechnicianBtn)
                    }
                }
                if (pendingTechs.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.pendingApprovalsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    items(pendingTechs, key = { "pending_${it.id}" }) { tech ->
                        PendingPartnerCard(
                            tech = tech,
                            onPreviewPhoto = { path, title -> previewPhoto = path to title },
                            onInspectClick = { inspectKycTech = tech },
                            onApproveClick = { approveTargetTech = tech },
                            onRejectClick = {
                                onRejectOrToggleTechnician(tech, TechnicianApprovalStatus.REJECTED, false)
                            }
                        )
                    }
                }
                item {
                    Text(
                        text = strings.approvedPartnersTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(approvedTechs + otherTechs, key = { it.id }) { tech ->
                    ApprovedPartnerCard(
                        tech = tech,
                        onPreviewPhoto = { path, title -> previewPhoto = path to title },
                        onInspectKyc = { inspectKycTech = tech },
                        onToggleActive = { active ->
                            onRejectOrToggleTechnician(
                                tech,
                                if (active) TechnicianApprovalStatus.APPROVED else null,
                                active
                            )
                        }
                    )
                }
            }
            3 -> {
                item {
                    Button(
                        onClick = { showAddWorkerDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_add_staff_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addOfficeWorkerBtn)
                    }
                }
                items(officeWorkers, key = { it.id }) { worker ->
                    Card(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(worker.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (worker.isOwner) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = if (worker.isOwner) "Owner" else "Office Staff",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "+91 ${worker.phone} • PIN: ${worker.accessPin}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!worker.isOwner) {
                                Switch(
                                    checked = worker.active,
                                    onCheckedChange = { checked ->
                                        onToggleOfficeWorkerActive(worker, checked)
                                    }
                                )
                            }
                        }
                    }
                }
            }
            4 -> {
                item {
                    PushNotificationComposer(
                        defaultRecipientId = bookings.firstOrNull()?.customerId ?: "",
                        onSendPush = onSendPush
                    )
                }
            }
        }
    }

    assignTargetBooking?.let { booking ->
        AssignPartnerDialog(
            booking = booking,
            language = language,
            approvedPartners = activeApprovedTechs,
            onAssign = { tech ->
                onAssignTech(booking, tech)
                assignTargetBooking = null
            },
            onDismiss = { assignTargetBooking = null }
        )
    }

    approveTargetTech?.let { tech ->
        ApprovePartnerPinDialog(
            technician = tech,
            onConfirmApprove = { pin ->
                onApproveTechnician(tech, pin)
                approveTargetTech = null
            },
            onDismiss = { approveTargetTech = null }
        )
    }

    if (showAddTechDialog) {
        AddApprovedPartnerDialog(
            onConfirm = { name, phone, pin, badge, city ->
                onAddApprovedTechnician(
                    name,
                    phone,
                    pin,
                    badge,
                    listOf("WASHING_MACHINE_SEMI", "WASHING_MACHINE_TOP_LOAD", "SPLIT_AC_SERVICE", "SPLIT_AC_INSTALLATION", "FRIDGE"),
                    city
                )
                showAddTechDialog = false
            },
            onDismiss = { showAddTechDialog = false }
        )
    }

    if (showAddWorkerDialog) {
        AddOfficeWorkerDialog(
            onConfirm = { name, phone, pin ->
                onAddOfficeWorker(name, phone, pin)
                showAddWorkerDialog = false
            },
            onDismiss = { showAddWorkerDialog = false }
        )
    }

    inspectKycTech?.let { tech ->
        PartnerKycInspectionDialog(
            language = language,
            tech = tech,
            onPreviewPhoto = { path, title -> previewPhoto = path to title },
            onApproveClick = {
                inspectKycTech = null
                approveTargetTech = tech
            },
            onRejectClick = {
                onRejectOrToggleTechnician(tech, TechnicianApprovalStatus.REJECTED, false)
                inspectKycTech = null
            },
            onToggleActive = { active ->
                onRejectOrToggleTechnician(
                    tech,
                    if (active) TechnicianApprovalStatus.APPROVED else null,
                    active
                )
                inspectKycTech = null
            },
            onDismiss = { inspectKycTech = null }
        )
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
private fun AdminSupportTicketCard(
    ticket: SupportTicket,
    onResolve: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isSos = ticket.ticketTypeEnum == SupportTicketType.SOS
    val isOpen = ticket.statusEnum == SupportTicketStatus.OPEN
    val roleLabel = if (ticket.senderRoleEnum == AppRole.TECHNICIAN) strings.roleTechnician else strings.roleCustomer

    Card(
        border = BorderStroke(
            width = if (isSos && isOpen) 2.dp else 1.dp,
            color = if (isSos) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSos && isOpen) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isSos) Icons.Rounded.Sos else Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = if (isSos) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSos) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (isSos) "SOS" else "AI HELP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSos) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isOpen) MaterialTheme.colorScheme.tertiaryContainer else SuccessContainer
                ) {
                    Text(
                        text = if (isOpen) strings.openBadge else strings.resolvedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isOpen) MaterialTheme.colorScheme.onTertiaryContainer else SuccessGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "${ticket.senderName} • +91 ${ticket.senderPhone.ifBlank { "—" }}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (ticket.senderEmail.isNotBlank()) {
                Text(ticket.senderEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (ticket.senderAddress.isNotBlank()) {
                Text(ticket.senderAddress, style = MaterialTheme.typography.bodySmall)
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = ticket.aiSummaryForAdmin,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (ticket.issueText.isNotBlank()) {
                        Text(
                            text = "\"${ticket.issueText}\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (ticket.senderPhone.isNotBlank()) {
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91${ticket.senderPhone}"))
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.weight(1f).testTag("admin_call_ticket_${ticket.id}")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.callUserBtn, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val uri = Uri.parse("geo:${ticket.senderLat},${ticket.senderLng}?q=${ticket.senderLat},${ticket.senderLng}(${Uri.encode(ticket.senderName)})")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    }
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = "Open GPS", modifier = Modifier.size(16.dp))
                }
                if (isOpen) {
                    OutlinedButton(
                        onClick = onResolve,
                        modifier = Modifier.testTag("admin_resolve_ticket_${ticket.id}")
                    ) {
                        Text(strings.markResolvedBtn, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingPartnerCard(
    tech: Technician,
    onPreviewPhoto: (String, String) -> Unit,
    onInspectClick: () -> Unit,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    LocalSelfieThumbnail(
                        selfiePath = tech.profilePhotoPath,
                        contentDescription = strings.accountPhotoLabel,
                        size = 52.dp,
                        modifier = Modifier.clickable {
                            if (tech.profilePhotoPath.isNotBlank()) {
                                onPreviewPhoto(tech.profilePhotoPath, strings.accountPhotoLabel)
                            }
                        }
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(tech.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "+91 ${tech.phone}" + (if (tech.mobileVerified) " (OTP ✓)" else "") + " • ${tech.city}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (tech.dateOfBirth.isNotBlank()) {
                            Text(
                                text = "${strings.dobLabel}: ${tech.dateOfBirth}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        text = "PENDING KYC",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (tech.aadhaarNumber.isNotBlank()) {
                        Text(
                            text = "Aadhaar: ${tech.aadhaarNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (tech.panNumber.isNotBlank()) {
                        Text(
                            text = "PAN: ${tech.panNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (tech.bankAccountNumber.isNotBlank()) {
                        Text(
                            text = "Bank A/C: ${tech.bankAccountNumber} • IFSC: ${tech.ifscCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = tech.specialties.joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        val docs = listOf(
                            strings.accountPhotoLabel to tech.profilePhotoPath,
                            strings.aadhaarPhotoLabel to tech.aadhaarPhotoPath,
                            strings.panPhotoLabel to tech.panPhotoPath,
                            strings.passbookPhotoLabel to tech.passbookPhotoPath
                        ).filter { it.second.isNotBlank() }
                        docs.forEach { (docTitle, docPath) ->
                            LocalSelfieThumbnail(
                                selfiePath = docPath,
                                contentDescription = docTitle,
                                size = 48.dp,
                                modifier = Modifier.clickable { onPreviewPhoto(docPath, docTitle) }
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onInspectClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.viewKycDocsBtn)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onApproveClick,
                    modifier = Modifier.weight(1f).testTag("approve_partner_${tech.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.approveAndSetPinBtn, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRejectClick,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.rejectBtn)
                }
            }
        }
    }
}

@Composable
private fun ApprovedPartnerCard(
    tech: Technician,
    onPreviewPhoto: (String, String) -> Unit,
    onInspectKyc: () -> Unit,
    onToggleActive: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val isApprovedAndActive = tech.approvalEnum == TechnicianApprovalStatus.APPROVED && tech.active
    Card(
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    LocalSelfieThumbnail(
                        selfiePath = tech.profilePhotoPath,
                        contentDescription = strings.accountPhotoLabel,
                        size = 48.dp,
                        modifier = Modifier.clickable {
                            if (tech.profilePhotoPath.isNotBlank()) {
                                onPreviewPhoto(tech.profilePhotoPath, strings.accountPhotoLabel)
                            } else {
                                onInspectKyc()
                            }
                        }
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tech.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(tech.badgeCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            text = "+91 ${tech.phone} • PIN: ${tech.partnerPin.ifBlank { "—" }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (tech.dateOfBirth.isNotBlank()) {
                            Text(
                                text = "DOB: ${tech.dateOfBirth} • ★ ${"%.1f".format(tech.rating)} (${tech.completedJobs} jobs)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Switch(
                    checked = isApprovedAndActive,
                    onCheckedChange = onToggleActive
                )
            }
            Text(
                text = "${tech.specialties.joinToString(", ")} • ${tech.city}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isApprovedAndActive) SuccessContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (isApprovedAndActive) strings.activeLabel else "${tech.approvalStatus} • ${strings.inactiveLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isApprovedAndActive) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (tech.kycVerified) {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = "KYC ✓",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                OutlinedButton(onClick = onInspectKyc) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.viewKycDocsBtn, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DailyRevenueChart(
    title: String,
    totalRevenue: Long,
    bookings: List<Booking>
) {
    val barColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Today")
    val values = remember(bookings) {
        val base = listOf(956f, 1434f, 758f, 1912f, 1516f, 2238f)
        val todayVal = maxOf(PricingConstants.STANDARD_SUBTOTAL.toFloat(), bookings.take(6).sumOf { it.totalAmount }.toFloat())
        base + todayVal
    }
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("₹$totalRevenue", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentColor)
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val barWidth = size.width / (values.size * 2f)
                values.forEachIndexed { index, v ->
                    val ratio = (v / maxVal).coerceIn(0.08f, 1f)
                    val h = size.height * ratio
                    val x = index * (size.width / values.size) + barWidth * 0.5f
                    drawRoundRect(
                        color = if (index == values.lastIndex) accentColor else barColor,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                days.forEach { d ->
                    Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AdminBookingCard(
    language: AppLanguage,
    booking: Booking,
    onOpenAssignPicker: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    Card(
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(id = booking.applianceEnum.imageRes),
                        contentDescription = booking.applianceEnum.title(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${booking.applianceEnum.title(language)} • ₹${booking.totalAmount}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${booking.customerName} • +91 ${booking.customerPhone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (booking.customerEmail.isNotBlank()) {
                            Text(
                                text = booking.customerEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                StatusPill(status = booking.statusEnum)
            }

            Text(
                text = "${booking.scheduledDate} (${booking.timeSlot}) • ${booking.customerAddress}" +
                    if (booking.customerLandmark.isNotBlank()) " (${booking.customerLandmark})" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val svcText = if (booking.serviceCharge > 0L) "+Service ₹${booking.serviceCharge}" else ""
            Text(
                text = "GPS: ${"%.4f".format(booking.customerLat)}, ${"%.4f".format(booking.customerLng)} • Base ₹${booking.visitCharge}$svcText" +
                    (if (booking.gstAmount > 0L) " + 18% GST ₹${booking.gstAmount}" else " (GST on Pay)"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            if (booking.issueDescription.isNotBlank()) {
                Text(
                    text = "${strings.customerIssueLabel}: ${booking.issueDescription}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (booking.techSelfiePath.isNotBlank() || booking.estimateStatusEnum != EstimateStatus.NONE) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    ) {
                        if (booking.techSelfiePath.isNotBlank()) {
                            LocalSelfieThumbnail(
                                selfiePath = booking.techSelfiePath,
                                contentDescription = strings.selfieVerifiedBadge,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            if (booking.diagnosedIssue.isNotBlank()) {
                                Text(
                                    text = "${strings.diagnosedProblemLabel}: ${booking.diagnosedIssue}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (booking.estimateStatusEnum != EstimateStatus.NONE) {
                                Text(
                                    text = "Estimate: ${booking.estimateStatus} • ${booking.partsNotes}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (booking.assignedTechName.isNotBlank()) {
                Surface(shape = RoundedCornerShape(8.dp), color = SuccessContainer.copy(alpha = 0.6f)) {
                    Text(
                        text = "${strings.assignedPartnerLabel}: ${booking.assignedTechName} (+91 ${booking.assignedTechPhone})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (booking.statusEnum != BookingStatus.COMPLETED && booking.statusEnum != BookingStatus.CANCELLED) {
                Button(
                    onClick = onOpenAssignPicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_assign_btn_${booking.id}")
                ) {
                    Icon(Icons.Rounded.Engineering, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (booking.assignedTechName.isBlank()) strings.assignTechLabel else "${strings.assignTechLabel} (${booking.assignedTechName})"
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91${booking.customerPhone}"))
                        runCatching { context.startActivity(intent) }
                    }
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = strings.callUserBtn, modifier = Modifier.size(16.dp))
                }
                OutlinedButton(
                    onClick = {
                        val uri = Uri.parse("geo:${booking.customerLat},${booking.customerLng}?q=${booking.customerLat},${booking.customerLng}(${Uri.encode(booking.customerName)})")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    }
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = strings.openInMapsBtn, modifier = Modifier.size(16.dp))
                }
                OutlinedButton(
                    onClick = { CustomerDispatchHelper.sendViaWhatsApp(context, booking, language) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WA", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { CustomerDispatchHelper.sendViaSms(context, booking, language) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SMS", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AssignPartnerDialog(
    booking: Booking,
    language: AppLanguage,
    approvedPartners: List<Technician>,
    onAssign: (Technician) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.assignTechLabel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${booking.applianceEnum.title(language)} • ${booking.customerName} (${booking.scheduledDate})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (approvedPartners.isEmpty()) {
                    Text(
                        text = "No active approved partners yet. Approve a partner first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    approvedPartners.forEach { tech ->
                        Card(
                            onClick = { onAssign(tech) },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(tech.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(tech.badgeCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    text = "+91 ${tech.phone} • ${tech.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeBtn) }
        }
    )
}

@Composable
private fun ApprovePartnerPinDialog(
    technician: Technician,
    onConfirmApprove: (pin: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var pinInput by remember { mutableStateOf("2201") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.approveAndSetPinBtn) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${technician.name} (+91 ${technician.phone})", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text(strings.partnerPinLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (pinInput.length >= 4) onConfirmApprove(pinInput) },
                enabled = pinInput.length >= 4
            ) {
                Text(strings.approveAndSetPinBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeBtn) }
        }
    )
}

@Composable
private fun AddApprovedPartnerDialog(
    onConfirm: (name: String, phone: String, pin: String, badge: String, city: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("1104") }
    var badge by remember { mutableStateOf("AC-104") }
    var city by remember { mutableStateOf("New Delhi") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addTechnicianBtn) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, label = { Text(strings.fullNameLabel) })
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text(strings.mobileNumberLabel) },
                    prefix = { Text("+91 ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text(strings.partnerPinLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(value = badge, onValueChange = { badge = it.take(20) }, label = { Text("Badge ID") }, leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) })
                OutlinedTextField(value = city, onValueChange = { city = it.take(40) }, label = { Text(strings.cityLabel) })
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, phone, pin, badge, city) },
                enabled = name.trim().length >= 2 && phone.length == 10 && pin.length >= 4
            ) {
                Text(strings.addTechnicianBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeBtn) }
        }
    )
}

@Composable
private fun AddOfficeWorkerDialog(
    onConfirm: (name: String, phone: String, pin: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addOfficeWorkerBtn) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, label = { Text(strings.fullNameLabel) })
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text(strings.mobileNumberLabel) },
                    prefix = { Text("+91 ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text(strings.adminPinLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, phone, pin) },
                enabled = name.trim().length >= 2 && phone.length == 10 && pin.length >= 4
            ) {
                Text(strings.addOfficeWorkerBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeBtn) }
        }
    )
}

@Composable
private fun PushNotificationComposer(
    defaultRecipientId: String,
    onSendPush: (recipientId: String, titleEn: String, titleHi: String, bodyEn: String, bodyHi: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var titleEn by remember { mutableStateOf("Technician Arriving Soon") }
    var titleHi by remember { mutableStateOf("तकनीशियन जल्द पहुँच रहे हैं") }
    var bodyEn by remember { mutableStateOf("Your Appli Care expert is 10 minutes away for your appliance repair.") }
    var bodyHi by remember { mutableStateOf("आपके उपकरण की रिपेयर के लिए Appli Care विशेषज्ञ 10 मिनट में पहुँच रहे हैं।") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(strings.sendPushTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            OutlinedTextField(
                value = titleEn,
                onValueChange = { titleEn = it.take(100) },
                label = { Text(strings.pushTitleEnLabel) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = titleHi,
                onValueChange = { titleHi = it.take(100) },
                label = { Text(strings.pushTitleHiLabel) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bodyEn,
                onValueChange = { bodyEn = it.take(250) },
                label = { Text(strings.pushBodyEnLabel) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bodyHi,
                onValueChange = { bodyHi = it.take(250) },
                label = { Text(strings.pushBodyHiLabel) },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSendPush(defaultRecipientId, titleEn, titleHi, bodyEn, bodyHi) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_send_push_button")
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.sendPushBtn)
            }
        }
    }
}

@Composable
private fun PartnerKycInspectionDialog(
    language: AppLanguage,
    tech: Technician,
    onPreviewPhoto: (String, String) -> Unit,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isApprovedAndActive = tech.approvalEnum == TechnicianApprovalStatus.APPROVED && tech.active
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(strings.kycDocsTitle)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LocalSelfieThumbnail(
                        selfiePath = tech.profilePhotoPath,
                        contentDescription = strings.accountPhotoLabel,
                        size = 64.dp,
                        modifier = Modifier.clickable {
                            if (tech.profilePhotoPath.isNotBlank()) {
                                onPreviewPhoto(tech.profilePhotoPath, strings.accountPhotoLabel)
                            }
                        }
                    )
                    Column {
                        Text(tech.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${tech.badgeCode} • +91 ${tech.phone}" + (if (tech.mobileVerified) " (OTP ✓)" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${"%.1f".format(tech.rating)} (${tech.completedJobs} ${strings.completedJobsLabel})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                HorizontalDivider()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Cake, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.dobLabel}: ${tech.dateOfBirth.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                }
                Text("${strings.cityLabel}: ${tech.city}", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = tech.specialties.joinToString(", ") { raw ->
                        ApplianceType.entries.firstOrNull { it.name == raw }?.title(language) ?: raw
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                AdminKycDocItem(
                    icon = Icons.Rounded.CreditCard,
                    title = strings.aadhaarPhotoLabel,
                    detail = tech.aadhaarNumber.ifBlank { "—" },
                    photoPath = tech.aadhaarPhotoPath,
                    onClick = { onPreviewPhoto(tech.aadhaarPhotoPath, strings.aadhaarPhotoLabel) }
                )
                AdminKycDocItem(
                    icon = Icons.Rounded.Badge,
                    title = strings.panPhotoLabel,
                    detail = tech.panNumber.ifBlank { "—" },
                    photoPath = tech.panPhotoPath,
                    onClick = { onPreviewPhoto(tech.panPhotoPath, strings.panPhotoLabel) }
                )
                AdminKycDocItem(
                    icon = Icons.Rounded.AccountBalance,
                    title = strings.passbookPhotoLabel,
                    detail = if (tech.bankAccountNumber.isNotBlank()) "A/C: ${tech.bankAccountNumber} • IFSC: ${tech.ifscCode}" else "—",
                    photoPath = tech.passbookPhotoPath,
                    onClick = { onPreviewPhoto(tech.passbookPhotoPath, strings.passbookPhotoLabel) }
                )

                HorizontalDivider()

                if (tech.approvalEnum != TechnicianApprovalStatus.APPROVED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onApproveClick, modifier = Modifier.weight(1f)) {
                            Text(strings.approveAndSetPinBtn, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRejectClick,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(strings.rejectBtn)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { onToggleActive(!isApprovedAndActive) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isApprovedAndActive) strings.inactiveLabel else strings.activeLabel)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeBtn) }
        }
    )
}

@Composable
private fun AdminKycDocItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
    photoPath: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (photoPath.isNotBlank()) {
            LocalSelfieThumbnail(
                selfiePath = photoPath,
                contentDescription = title,
                size = 48.dp,
                modifier = Modifier.clickable { onClick() }
            )
        } else {
            Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
