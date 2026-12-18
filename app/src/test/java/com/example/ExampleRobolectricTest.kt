package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppliCareDatabase
import com.example.data.AppliCareRepository
import com.example.i18n.AppLanguage
import com.example.model.ApplianceType
import com.example.model.Booking
import com.example.model.BookingStatus
import com.example.model.EstimatePartItem
import com.example.model.EstimateStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.PricingConstants
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.model.SupportTicketType
import com.example.model.AppRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: AppliCareDatabase
    private lateinit var repo: AppliCareRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppliCareDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = AppliCareRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `pricing tiers and 14 category drawables match specification`() {
        assertEquals(14, ApplianceType.entries.size)
        assertEquals(149L, PricingConstants.STANDARD_BASE_PRICE)
        assertEquals(0L, PricingConstants.STANDARD_SERVICE_CHARGE)
        assertEquals(259L, PricingConstants.AC_BASE_PRICE)
        assertEquals(0L, PricingConstants.AC_SERVICE_CHARGE)
        assertEquals(399L, PricingConstants.WM_INSTALL_BASE_PRICE)
        assertEquals(1499L, PricingConstants.SPLIT_AC_INSTALL_BASE_PRICE)
        assertEquals(799L, PricingConstants.WINDOW_AC_INSTALL_BASE_PRICE)

        assertEquals(ApplianceType.WASHING_MACHINE_SEMI, ApplianceType.fromRaw("WASHING_MACHINE"))
        assertEquals(ApplianceType.SPLIT_AC_SERVICE, ApplianceType.fromRaw("AC"))

        ApplianceType.entries.forEach { category ->
            assertNotEquals("Missing drawable for ${category.name}", 0, category.imageRes)
            val expectedBase = when (category) {
                ApplianceType.WASHING_MACHINE_INSTALLATION -> 399L
                ApplianceType.SPLIT_AC_SERVICE,
                ApplianceType.WINDOW_AC_SERVICE -> 259L
                ApplianceType.SPLIT_AC_INSTALLATION -> 1499L
                ApplianceType.WINDOW_AC_INSTALLATION -> 799L
                else -> 149L
            }
            assertEquals("Unexpected basePrice for ${category.name}", expectedBase, category.basePrice)
            assertEquals(0L, category.serviceCharge)
            assertEquals(expectedBase, category.subtotal)
        }
    }

    @Test
    fun `gst 18 percent is added only when paying and covers installations`() = runTest {
        repo.ensureInitialSeedData()

        // 1. Pay on Visit booking -> 0 GST until paid
        val acBookingId = repo.createBooking(
            userId = "phone_9811112222",
            booking = Booking(
                customerName = "Rohan Mehta",
                customerEmail = "rohan@example.com",
                customerPhone = "9811112222",
                customerAddress = "Sector 18, Noida",
                customerLat = 28.5700,
                customerLng = 77.3200,
                applianceType = ApplianceType.SPLIT_AC_SERVICE.name,
                issueDescription = "Not cooling",
                scheduledDate = "2026-12-18",
                timeSlot = "10:00 AM - 11:00 AM",
                paymentMethod = PaymentMethod.PAY_ON_VISIT.name,
                paymentStatus = PaymentStatus.PENDING.name
            )
        ).getOrThrow()

        val initialAc = repo.observeAdminBookings().first().first { it.id == acBookingId }
        assertEquals(259L, initialAc.visitCharge)
        assertEquals(0L, initialAc.serviceCharge)
        assertEquals(0L, initialAc.gstAmount)
        assertEquals(259L, initialAc.totalAmount)
        assertEquals("rohan@example.com", initialAc.customerEmail)

        // 2. Customer pays -> 18% GST (47) added -> 306
        repo.updatePayment(
            bookingId = acBookingId,
            paymentStatus = PaymentStatus.PAID,
            paymentMethod = PaymentMethod.UPI,
            paymentRef = "UPI12345"
        ).getOrThrow()

        val paidAc = repo.observeAdminBookings().first().first { it.id == acBookingId }
        assertEquals(47L, paidAc.gstAmount)
        assertEquals(306L, paidAc.totalAmount)

        // 3. Semi-Auto Washing Machine booking paid upfront via UPI -> 149 + 27 GST = 176
        val wmBookingId = repo.createBooking(
            userId = "phone_9811112222",
            booking = Booking(
                customerName = "Rohan Mehta",
                customerPhone = "9811112222",
                customerAddress = "Sector 18, Noida",
                applianceType = ApplianceType.WASHING_MACHINE_SEMI.name,
                issueDescription = "Spin issue",
                scheduledDate = "2026-12-19",
                timeSlot = "12:00 PM - 01:00 PM",
                paymentMethod = PaymentMethod.UPI.name,
                paymentStatus = PaymentStatus.PAID.name
            )
        ).getOrThrow()

        val paidWm = repo.observeAdminBookings().first().first { it.id == wmBookingId }
        assertEquals(27L, paidWm.gstAmount)
        assertEquals(176L, paidWm.totalAmount)

        // 4. Split AC Installation (1499 + 270 GST = 1769) & Window AC Installation (799 + 144 GST = 943)
        val splitInstallId = repo.createBooking(
            userId = "phone_9811112222",
            booking = Booking(
                customerName = "Rohan Mehta",
                customerPhone = "9811112222",
                customerAddress = "Sector 18, Noida",
                applianceType = ApplianceType.SPLIT_AC_INSTALLATION.name,
                scheduledDate = "2026-12-20",
                timeSlot = "10:00 AM - 11:00 AM",
                paymentMethod = PaymentMethod.UPI.name,
                paymentStatus = PaymentStatus.PAID.name
            )
        ).getOrThrow()
        val paidSplitInstall = repo.observeAdminBookings().first().first { it.id == splitInstallId }
        assertEquals(1499L, paidSplitInstall.visitCharge)
        assertEquals(270L, paidSplitInstall.gstAmount)
        assertEquals(1769L, paidSplitInstall.totalAmount)

        val windowInstallId = repo.createBooking(
            userId = "phone_9811112222",
            booking = Booking(
                customerName = "Rohan Mehta",
                customerPhone = "9811112222",
                customerAddress = "Sector 18, Noida",
                applianceType = ApplianceType.WINDOW_AC_INSTALLATION.name,
                scheduledDate = "2026-12-20",
                timeSlot = "02:00 PM - 03:00 PM",
                paymentMethod = PaymentMethod.UPI.name,
                paymentStatus = PaymentStatus.PAID.name
            )
        ).getOrThrow()
        val paidWindowInstall = repo.observeAdminBookings().first().first { it.id == windowInstallId }
        assertEquals(799L, paidWindowInstall.visitCharge)
        assertEquals(144L, paidWindowInstall.gstAmount)
        assertEquals(943L, paidWindowInstall.totalAmount)

        // 5. Washing Machine Installation (399 + 72 GST = 471)
        val wmInstallId = repo.createBooking(
            userId = "phone_9811112222",
            booking = Booking(
                customerName = "Rohan Mehta",
                customerPhone = "9811112222",
                customerAddress = "Sector 18, Noida",
                applianceType = ApplianceType.WASHING_MACHINE_INSTALLATION.name,
                scheduledDate = "2026-12-20",
                timeSlot = "04:00 PM - 05:00 PM",
                paymentMethod = PaymentMethod.UPI.name,
                paymentStatus = PaymentStatus.PAID.name
            )
        ).getOrThrow()
        val paidWmInstall = repo.observeAdminBookings().first().first { it.id == wmInstallId }
        assertEquals(399L, paidWmInstall.visitCharge)
        assertEquals(72L, paidWmInstall.gstAmount)
        assertEquals(471L, paidWmInstall.totalAmount)
    }

    @Test
    fun `partner KYC requires OTP, DOB, Aadhaar, PAN, Passbook and syncs completion and customer ratings`() = runTest {
        repo.ensureInitialSeedData()

        // 0. Unverified mobile / missing KYC documents are rejected
        assertTrue(
            repo.submitTechnicianApprovalRequest(
                name = "Vikram Singh",
                rawPhone = "9876501234",
                dateOfBirth = "15/08/1994",
                mobileVerified = false,
                aadhaarNumber = "123456789012",
                panNumber = "ABCDE1234F",
                bankAccountNumber = "112233445566",
                ifscCode = "SBIN0001234",
                profilePhotoPath = "/tmp/p.jpg",
                aadhaarPhotoPath = "/tmp/a.jpg",
                panPhotoPath = "/tmp/pan.jpg",
                passbookPhotoPath = "/tmp/pb.jpg",
                city = "Noida",
                specialties = listOf("SPLIT_AC_SERVICE", "FRIDGE"),
                lang = AppLanguage.EN
            ).isFailure
        )

        // 1. Complete KYC request succeeds, but unapproved partner cannot log in yet
        repo.submitTechnicianApprovalRequest(
            name = "Vikram Singh",
            rawPhone = "9876501234",
            dateOfBirth = "15/08/1994",
            mobileVerified = true,
            aadhaarNumber = "123456789012",
            panNumber = "ABCDE1234F",
            bankAccountNumber = "112233445566",
            ifscCode = "SBIN0001234",
            profilePhotoPath = "/tmp/profile_vikram.jpg",
            aadhaarPhotoPath = "/tmp/aadhaar_vikram.jpg",
            panPhotoPath = "/tmp/pan_vikram.jpg",
            passbookPhotoPath = "/tmp/passbook_vikram.jpg",
            city = "Noida",
            specialties = listOf("SPLIT_AC_SERVICE", "FRIDGE"),
            lang = AppLanguage.EN
        ).getOrThrow()
        assertTrue(repo.authenticateTechnician("9876501234", "1234", AppLanguage.EN).isFailure)

        // 2. Owner Admin logs in; unauthorized number is blocked
        assertTrue(repo.authenticateAdminOrWorker("9999999999", "0000", AppLanguage.EN).isFailure)
        assertTrue(
            repo.authenticateAdminOrWorker(
                PricingConstants.OWNER_ADMIN_PHONE,
                PricingConstants.DEFAULT_OWNER_PIN,
                AppLanguage.EN
            ).isSuccess
        )

        // 3. Admin inspects KYC, approves Vikram with PIN, and assigns booking
        val vikram = repo.observeTechnicians().first().first { it.phone == "9876501234" }
        assertEquals("15/08/1994", vikram.dateOfBirth)
        assertEquals("123456789012", vikram.aadhaarNumber)
        assertEquals("ABCDE1234F", vikram.panNumber)
        assertEquals("/tmp/profile_vikram.jpg", vikram.profilePhotoPath)
        assertTrue(vikram.mobileVerified)

        repo.approveTechnician(vikram.id, "4455").getOrThrow()
        val verifiedVikram = repo.authenticateTechnician("9876501234", "4455", AppLanguage.EN).getOrThrow()
        assertTrue(verifiedVikram.kycVerified)

        val bookingId = repo.createBooking(
            userId = "phone_9811112222",
            booking = Booking(
                customerName = "Amit Sharma",
                customerEmail = "amit@example.com",
                customerPhone = "9811112222",
                customerAddress = "Sector 18, Noida",
                applianceType = ApplianceType.FRIDGE.name,
                issueDescription = "Freezer not cooling",
                scheduledDate = "2026-12-18",
                timeSlot = "10:00 AM - 11:00 AM",
                paymentMethod = PaymentMethod.PAY_ON_VISIT.name,
                paymentStatus = PaymentStatus.PENDING.name
            )
        ).getOrThrow()

        assertTrue(repo.observeAssignedBookingsForTechnician(vikram.id).first().isEmpty())
        repo.adminAssignTechnician("admin_owner", bookingId, verifiedVikram).getOrThrow()

        // 4. Technician starts job with selfie
        assertTrue(repo.startJobWithSelfie(bookingId, "", 28.57, 77.32).isFailure)
        repo.startJobWithSelfie(bookingId, "/tmp/selfie_test.jpg", 28.57, 77.32).getOrThrow()

        val inProgress = repo.observeAssignedBookingsForTechnician(vikram.id).first().first()
        assertEquals(BookingStatus.IN_PROGRESS, inProgress.statusEnum)
        assertEquals("/tmp/selfie_test.jpg", inProgress.techSelfiePath)

        // 5. Technician diagnoses issue and sends itemized parts estimate
        repo.sendEstimateToCustomer(
            bookingId = bookingId,
            diagnosedIssue = "Defrost thermostat faulty",
            estimateItems = listOf(
                EstimatePartItem("Thermostat Sensor", 650L),
                EstimatePartItem("Relay Switch", 350L)
            ),
            extraWorkCharge = 100L,
            partsNotes = "Includes 90-day part warranty"
        ).getOrThrow()

        val quoted = repo.observeCustomerBookings("phone_9811112222").first().first()
        assertEquals(EstimateStatus.SENT, quoted.estimateStatusEnum)
        assertEquals("Defrost thermostat faulty", quoted.diagnosedIssue)
        assertEquals(2, quoted.estimateItems.size)
        assertEquals(1000L, quoted.partsCharge)
        assertEquals(1249L, quoted.totalAmount) // 149 + 1000 + 100 (Pay on Visit -> 0 GST until paid)

        // 6. Customer approves estimate and pays (adds 18% GST on 1249 = 225 -> 1474)
        repo.respondToEstimate(bookingId, approve = true).getOrThrow()
        repo.updatePayment(bookingId, PaymentStatus.PAID, PaymentMethod.UPI, "UPI9988").getOrThrow()

        val finalized = repo.observeCustomerBookings("phone_9811112222").first().first()
        assertEquals(EstimateStatus.APPROVED, finalized.estimateStatusEnum)
        assertEquals(225L, finalized.gstAmount)
        assertEquals(1474L, finalized.totalAmount)

        // 7. Technician completes job and customer submits 4-star review -> syncs Technician stats & rating
        repo.updateTechnicianProgress(
            bookingId = bookingId,
            newStatus = BookingStatus.COMPLETED,
            partsCharge = 1000L,
            extraWorkCharge = 100L,
            partsNotes = "Includes 90-day part warranty",
            techLat = 28.57,
            techLng = 77.32
        ).getOrThrow()

        repo.submitReview(
            bookingId = bookingId,
            rating = 4,
            reviewText = "Very neat installation",
            tags = listOf("On Time", "Clean Work")
        ).getOrThrow()

        val updatedVikram = repo.observeTechnicianById(vikram.id).first()!!
        assertEquals(1L, updatedVikram.completedJobs)
        assertEquals(1474L, updatedVikram.totalEarnings)
        assertEquals(4.0, updatedVikram.rating, 0.05)
    }

    @Test
    fun `support tickets from AI help and SOS flow to admin and can be resolved`() = runTest {
        val ticketId = repo.createSupportTicket(
            SupportTicket(
                senderRole = AppRole.TECHNICIAN.name,
                senderUserId = "t_rakesh",
                senderName = "Rakesh Kumar",
                senderPhone = "9811022334",
                senderLat = 28.6139,
                senderLng = 77.2090,
                ticketType = SupportTicketType.SOS.name,
                issueText = "Customer gate locked, need urgent admin callback",
                aiSummaryForAdmin = "URGENT: Partner Rakesh unable to reach customer at gate"
            )
        ).getOrThrow()

        val openTickets = repo.observeAllSupportTickets().first()
        assertEquals(1, openTickets.size)
        assertEquals(SupportTicketStatus.OPEN, openTickets.first().statusEnum)

        repo.resolveSupportTicket(ticketId).getOrThrow()
        val resolvedTickets = repo.observeAllSupportTickets().first()
        assertEquals(SupportTicketStatus.RESOLVED, resolvedTickets.first().statusEnum)
    }
}
