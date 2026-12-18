package com.example.data

import android.content.Context
import com.example.i18n.AppLanguage
import com.example.model.AppNotification
import com.example.model.Booking
import com.example.model.BookingStatus
import com.example.model.EstimatePartItem
import com.example.model.EstimateStatus
import com.example.model.OfficeWorker
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.PricingConstants
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.model.Technician
import com.example.model.TechnicianApprovalStatus
import com.example.model.UserProfile
import com.example.model.encodeEstimateItems
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.random.Random

class AppliCareRepository(private val db: AppliCareDatabase) {
    constructor(context: Context) : this(AppliCareDatabase.getInstance(context))

    private val userDao = db.userProfileDao()
    private val techDao = db.technicianDao()
    private val workerDao = db.officeWorkerDao()
    private val bookingDao = db.bookingDao()
    private val supportTicketDao = db.supportTicketDao()
    private val notificationDao = db.notificationDao()

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        userDao.observeUserProfile(userId).map { it?.toModel() }

    suspend fun ensureInitialSeedData() {
        val now = System.currentTimeMillis()
        if (workerDao.countWorkers() == 0) {
            workerDao.upsertWorker(
                OfficeWorkerEntity(
                    id = "owner_admin",
                    name = "Appli Care Owner",
                    phone = PricingConstants.OWNER_ADMIN_PHONE,
                    accessPin = PricingConstants.DEFAULT_OWNER_PIN,
                    isOwner = true,
                    active = true,
                    createdAtMillis = now
                )
            )
        }
        if (techDao.countTechnicians() == 0) {
            techDao.insertTechnicians(
                listOf(
                    TechnicianEntity(
                        id = "t_rakesh",
                        ownerId = "owner_admin",
                        name = "Rakesh Kumar",
                        phone = "9811022334",
                        dateOfBirth = "14/05/1992",
                        mobileVerified = true,
                        aadhaarNumber = "428910234512",
                        panNumber = "ABCPR1234K",
                        bankAccountNumber = "309812345611",
                        ifscCode = "SBIN0001234",
                        kycVerified = true,
                        partnerPin = "1101",
                        badgeCode = "AC-101",
                        approvalStatus = TechnicianApprovalStatus.APPROVED.name,
                        specialties = listOf(
                            "SPLIT_AC_SERVICE",
                            "WINDOW_AC_SERVICE",
                            "SPLIT_AC_INSTALLATION",
                            "WINDOW_AC_INSTALLATION",
                            "FRIDGE",
                            "WASHING_MACHINE_SEMI",
                            "WASHING_MACHINE_TOP_LOAD",
                            "WASHING_MACHINE_FRONT_LOAD",
                            "WASHING_MACHINE_INSTALLATION"
                        ),
                        rating = 4.9,
                        completedJobs = 124L,
                        totalEarnings = 89400L,
                        active = true,
                        currentLat = 28.6020,
                        currentLng = 77.2150,
                        city = "New Delhi",
                        createdAtMillis = now,
                        updatedAtMillis = now
                    ),
                    TechnicianEntity(
                        id = "t_suresh",
                        ownerId = "owner_admin",
                        name = "Suresh Verma",
                        phone = "9811022335",
                        dateOfBirth = "22/09/1990",
                        mobileVerified = true,
                        aadhaarNumber = "519023456789",
                        panNumber = "DEFPV5678L",
                        bankAccountNumber = "401198765432",
                        ifscCode = "HDFC0000456",
                        kycVerified = true,
                        partnerPin = "1102",
                        badgeCode = "AC-102",
                        approvalStatus = TechnicianApprovalStatus.APPROVED.name,
                        specialties = listOf("MICROWAVE", "CHIMNEY", "HOB"),
                        rating = 4.8,
                        completedJobs = 98L,
                        totalEarnings = 68200L,
                        active = true,
                        currentLat = 28.6100,
                        currentLng = 77.2050,
                        city = "New Delhi",
                        createdAtMillis = now + 1,
                        updatedAtMillis = now + 1
                    ),
                    TechnicianEntity(
                        id = "t_imran",
                        ownerId = "owner_admin",
                        name = "Imran Khan",
                        phone = "9811022336",
                        dateOfBirth = "08/03/1994",
                        mobileVerified = true,
                        aadhaarNumber = "630134567890",
                        panNumber = "GHIPK9012M",
                        bankAccountNumber = "502234567890",
                        ifscCode = "ICIC0000789",
                        kycVerified = true,
                        partnerPin = "1103",
                        badgeCode = "AC-103",
                        approvalStatus = TechnicianApprovalStatus.APPROVED.name,
                        specialties = listOf("DISHWASHER", "GEYSER"),
                        rating = 4.9,
                        completedJobs = 76L,
                        totalEarnings = 54100L,
                        active = true,
                        currentLat = 28.6180,
                        currentLng = 77.2180,
                        city = "New Delhi",
                        createdAtMillis = now + 2,
                        updatedAtMillis = now + 2
                    )
                )
            )
        }
    }

    suspend fun authenticateTechnician(
        rawPhone: String,
        partnerPin: String,
        lang: AppLanguage
    ): Result<Technician> {
        return try {
            ensureInitialSeedData()
            val cleanPhone = rawPhone.filter { it.isDigit() }.takeLast(10)
            require(cleanPhone.length == 10) {
                if (lang == AppLanguage.HI) "कृपया 10 अंकों का मोबाइल नंबर दर्ज करें।"
                else "Please enter a valid 10-digit mobile number."
            }
            val tech = techDao.getTechnicianByPhone(cleanPhone)?.toModel()
                ?: return Result.failure(
                    IllegalStateException(
                        if (lang == AppLanguage.HI) {
                            "यह नंबर Appli Care Partner में पंजीकृत नहीं है। पहले अनुमोदन के लिए आवेदन करें।"
                        } else {
                            "This number is not registered as an Appli Care Partner. Submit an approval request first."
                        }
                    )
                )

            when (tech.approvalEnum) {
                TechnicianApprovalStatus.PENDING -> return Result.failure(
                    IllegalStateException(
                        if (lang == AppLanguage.HI) {
                            "आपका तकनीशियन खाता अभी एडमिन अनुमोदन (Approval) की प्रतीक्षा में है।"
                        } else {
                            "Your technician account is pending Admin approval. Please wait for verification."
                        }
                    )
                )
                TechnicianApprovalStatus.REJECTED -> return Result.failure(
                    IllegalStateException(
                        if (lang == AppLanguage.HI) {
                            "एडमिन द्वारा आपका तकनीशियन आवेदन अस्वीकृत या रोका गया है।"
                        } else {
                            "Your technician application was rejected or suspended by Admin."
                        }
                    )
                )
                TechnicianApprovalStatus.APPROVED -> Unit
            }

            if (!tech.active) {
                return Result.failure(
                    IllegalStateException(
                        if (lang == AppLanguage.HI) "आपका पार्टनर खाता निष्क्रिय है। एडमिन से संपर्क करें।"
                        else "Your partner account is currently inactive. Contact Admin."
                    )
                )
            }

            if (tech.partnerPin != partnerPin.trim()) {
                return Result.failure(
                    IllegalArgumentException(
                        if (lang == AppLanguage.HI) "गलत पार्टनर PIN। एडमिन द्वारा दिया गया 4-अंकीय PIN डालें।"
                        else "Invalid Partner PIN. Enter the 4-digit PIN issued by Admin."
                    )
                )
            }
            Result.success(tech)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitTechnicianApprovalRequest(
        name: String,
        rawPhone: String,
        dateOfBirth: String,
        mobileVerified: Boolean,
        aadhaarNumber: String,
        panNumber: String,
        bankAccountNumber: String,
        ifscCode: String,
        profilePhotoPath: String,
        aadhaarPhotoPath: String,
        panPhotoPath: String,
        passbookPhotoPath: String,
        city: String,
        specialties: List<String>,
        lang: AppLanguage
    ): Result<Unit> {
        return try {
            ensureInitialSeedData()
            val cleanName = name.trim().take(80)
            val cleanPhone = rawPhone.filter { it.isDigit() }.takeLast(10)
            val cleanDob = dateOfBirth.trim().take(20)
            val cleanAadhaar = aadhaarNumber.filter { it.isDigit() }.take(12)
            val cleanPan = panNumber.trim().uppercase().filter { it.isLetterOrDigit() }.take(10)
            val cleanBankAc = bankAccountNumber.filter { it.isDigit() }.take(20)
            val cleanIfsc = ifscCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(11)

            require(cleanName.length >= 2) {
                if (lang == AppLanguage.HI) "कृपया पूरा नाम दर्ज करें।" else "Please enter your full name."
            }
            require(cleanPhone.length == 10) {
                if (lang == AppLanguage.HI) "कृपया 10 अंकों का मोबाइल नंबर दर्ज करें।" else "Please enter a valid 10-digit mobile number."
            }
            require(mobileVerified) {
                if (lang == AppLanguage.HI) "पहले OTP से अपना मोबाइल नंबर सत्यापित करें।"
                else "Please verify your mobile number via OTP first."
            }
            require(cleanDob.length >= 8) {
                if (lang == AppLanguage.HI) "कृपया सही जन्म तिथि (DD/MM/YYYY) चुनें या लिखें।"
                else "Please enter a valid Date of Birth (DD/MM/YYYY)."
            }
            require(cleanAadhaar.length == 12) {
                if (lang == AppLanguage.HI) "कृपया 12 अंकों का सही आधार नंबर दर्ज करें।"
                else "Please enter a valid 12-digit Aadhaar number."
            }
            require(Regex("^[A-Z]{5}[0-9]{4}[A-Z]$").matches(cleanPan)) {
                if (lang == AppLanguage.HI) "कृपया 10 अक्षरों का सही PAN नंबर (जैसे ABCDE1234F) दर्ज करें।"
                else "Please enter a valid 10-character PAN number (e.g. ABCDE1234F)."
            }
            require(cleanBankAc.length >= 8 && cleanIfsc.length >= 8) {
                if (lang == AppLanguage.HI) "कृपया सही बैंक खाता नंबर और IFSC कोड दर्ज करें।"
                else "Please enter valid Bank Account number and IFSC code."
            }
            require(profilePhotoPath.isNotBlank()) {
                if (lang == AppLanguage.HI) "कृपया अपना अकाउंट फोटो (सेल्फी/प्रोफाइल फोटो) लगाएं।"
                else "Please capture or attach your Technician profile photo."
            }
            require(aadhaarPhotoPath.isNotBlank() && panPhotoPath.isNotBlank() && passbookPhotoPath.isNotBlank()) {
                if (lang == AppLanguage.HI) "कृपया आधार कार्ड, PAN कार्ड और बैंक पासबुक तीनों के फोटो अपलोड करें।"
                else "Please attach Aadhaar Card, PAN Card, and Bank Passbook photos."
            }

            val existing = techDao.getTechnicianByPhone(cleanPhone)
            if (existing != null && existing.approvalStatus == TechnicianApprovalStatus.APPROVED.name && existing.active) {
                return Result.failure(
                    IllegalStateException(
                        if (lang == AppLanguage.HI) "आप पहले से सत्यापित पार्टनर हैं। अपने पार्टनर PIN से लॉगिन करें।"
                        else "You are already an approved Partner. Please log in with your Partner PIN."
                    )
                )
            }
            val now = System.currentTimeMillis()
            val id = existing?.id ?: "tech_${UUID.randomUUID().toString().take(8)}"
            techDao.upsertTechnician(
                TechnicianEntity(
                    id = id,
                    ownerId = "",
                    name = cleanName,
                    phone = cleanPhone,
                    dateOfBirth = cleanDob,
                    mobileVerified = true,
                    aadhaarNumber = cleanAadhaar,
                    panNumber = cleanPan,
                    bankAccountNumber = cleanBankAc,
                    ifscCode = cleanIfsc,
                    profilePhotoPath = profilePhotoPath,
                    aadhaarPhotoPath = aadhaarPhotoPath,
                    panPhotoPath = panPhotoPath,
                    passbookPhotoPath = passbookPhotoPath,
                    kycVerified = false,
                    partnerPin = "",
                    badgeCode = existing?.badgeCode ?: "REQ-${cleanPhone.takeLast(4)}",
                    approvalStatus = TechnicianApprovalStatus.PENDING.name,
                    specialties = specialties.ifEmpty {
                        listOf("SPLIT_AC_SERVICE", "WINDOW_AC_SERVICE", "FRIDGE", "WASHING_MACHINE_SEMI")
                    },
                    rating = existing?.rating ?: 4.9,
                    completedJobs = existing?.completedJobs ?: 0L,
                    totalEarnings = existing?.totalEarnings ?: 0L,
                    active = false,
                    currentLat = 28.6050,
                    currentLng = 77.2120,
                    city = city.trim().ifBlank { "New Delhi" }.take(60),
                    createdAtMillis = existing?.createdAtMillis ?: now,
                    updatedAtMillis = now
                )
            )
            createNotification(
                senderId = "tech_$id",
                recipientId = "admin_owner_admin",
                bookingId = id,
                titleEn = "New Partner KYC Submitted • $cleanName",
                titleHi = "नया पार्टनर KYC आवेदन • $cleanName",
                bodyEn = "+91 $cleanPhone • DOB $cleanDob • Aadhaar, PAN & Passbook ready for review.",
                bodyHi = "+91 $cleanPhone • जन्म तिथि $cleanDob • आधार, PAN और पासबुक सत्यापन के लिए तैयार।",
                category = "KYC_PENDING"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun authenticateAdminOrWorker(
        rawPhone: String,
        accessPin: String,
        lang: AppLanguage
    ): Result<OfficeWorker> {
        return try {
            ensureInitialSeedData()
            val cleanPhone = rawPhone.filter { it.isDigit() }.takeLast(10)
            require(cleanPhone.length == 10) {
                if (lang == AppLanguage.HI) "कृपया 10 अंकों का मोबाइल नंबर दर्ज करें।"
                else "Please enter a valid 10-digit mobile number."
            }
            val worker = workerDao.getWorkerByPhone(cleanPhone)?.toModel()
                ?: return Result.failure(
                    IllegalStateException(
                        if (lang == AppLanguage.HI) {
                            "यह नंबर Appli Care Admin या ऑफिस स्टाफ के रूप में अधिकृत नहीं है।"
                        } else {
                            "Access denied: Only Admin and authorized Office Workers can access Appli Care Admin."
                        }
                    )
                )
            if (!worker.active) {
                return Result.failure(
                    IllegalStateException(
                        if (lang == AppLanguage.HI) "यह ऑफिस स्टाफ खाता निष्क्रिय कर दिया गया है।"
                        else "This office worker account has been deactivated."
                    )
                )
            }
            if (worker.accessPin != accessPin.trim()) {
                return Result.failure(
                    IllegalArgumentException(
                        if (lang == AppLanguage.HI) "गलत एडमिन/स्टाफ PIN।"
                        else "Incorrect Admin / Staff PIN."
                    )
                )
            }
            Result.success(worker)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        age: Int = 0,
        email: String = "",
        phone: String,
        phoneVerified: Boolean,
        preferredLanguage: AppLanguage
    ): Result<Unit> {
        return try {
            ensureInitialSeedData()
            val existing = userDao.getUserProfile(userId)
            val now = System.currentTimeMillis()
            if (existing == null) {
                val cleanName = displayName.trim().ifBlank { "Customer" }.take(80)
                val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
                userDao.upsertUserProfile(
                    UserProfileEntity(
                        userId = userId,
                        displayName = cleanName,
                        age = age.coerceIn(0, 120),
                        email = email.trim().take(120),
                        phone = cleanPhone,
                        phoneVerified = phoneVerified && cleanPhone.length == 10,
                        preferredLanguage = preferredLanguage.code,
                        savedAddress = "",
                        savedLat = 28.6139,
                        savedLng = 77.2090,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            } else {
                val updatedPhone = if (phoneVerified && phone.isNotBlank() && !existing.phoneVerified) {
                    phone.filter { it.isDigit() }.takeLast(10)
                } else existing.phone
                val updatedVerified = existing.phoneVerified || (phoneVerified && phone.isNotBlank())
                val updatedAge = if (existing.age <= 0 && age > 0) age.coerceIn(1, 120) else existing.age
                val updatedEmail = if (existing.email.isBlank() && email.isNotBlank()) email.trim().take(120) else existing.email
                if (updatedPhone != existing.phone || updatedVerified != existing.phoneVerified ||
                    updatedAge != existing.age || updatedEmail != existing.email
                ) {
                    userDao.upsertUserProfile(
                        existing.copy(
                            phone = updatedPhone,
                            phoneVerified = updatedVerified,
                            age = updatedAge,
                            email = updatedEmail,
                            updatedAtMillis = now
                        )
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String? = null,
        age: Int? = null,
        email: String? = null,
        phone: String? = null,
        phoneVerified: Boolean? = null,
        preferredLanguage: AppLanguage? = null,
        savedAddress: String? = null,
        savedLat: Double? = null,
        savedLng: Double? = null
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val current = userDao.getUserProfile(userId) ?: UserProfileEntity(
                userId = userId,
                displayName = "Customer",
                age = 0,
                email = "",
                phone = "",
                phoneVerified = false,
                preferredLanguage = AppLanguage.EN.code,
                savedAddress = "",
                savedLat = 28.6139,
                savedLng = 77.2090,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            val updated = current.copy(
                displayName = displayName?.trim()?.ifBlank { current.displayName }?.take(80) ?: current.displayName,
                age = age?.coerceIn(0, 120) ?: current.age,
                email = email?.trim()?.take(120) ?: current.email,
                phone = phone?.filter { it.isDigit() }?.takeLast(10) ?: current.phone,
                phoneVerified = phoneVerified ?: current.phoneVerified,
                preferredLanguage = preferredLanguage?.code ?: current.preferredLanguage,
                savedAddress = savedAddress?.trim()?.take(250) ?: current.savedAddress,
                savedLat = savedLat?.coerceIn(-90.0, 90.0) ?: current.savedLat,
                savedLng = savedLng?.coerceIn(-180.0, 180.0) ?: current.savedLng,
                updatedAtMillis = now
            )
            userDao.upsertUserProfile(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeCustomerBookings(userId: String): Flow<List<Booking>> =
        bookingDao.observeCustomerBookings(userId).map { list -> list.map { it.toModel() } }

    fun observeAssignedBookingsForTechnician(technicianId: String): Flow<List<Booking>> =
        bookingDao.observeBookingsForTechnician(technicianId).map { list -> list.map { it.toModel() } }

    fun observeAdminBookings(): Flow<List<Booking>> =
        bookingDao.observeAllBookings().map { list -> list.map { it.toModel() } }

    fun observeTechnicians(): Flow<List<Technician>> =
        techDao.observeAllTechnicians().map { list -> list.map { it.toModel() } }

    fun observeTechnicianById(techId: String): Flow<Technician?> =
        techDao.observeTechnicianById(techId).map { it?.toModel() }

    fun observeOfficeWorkers(): Flow<List<OfficeWorker>> =
        workerDao.observeOfficeWorkers().map { list -> list.map { it.toModel() } }

    fun observeAllSupportTickets(): Flow<List<SupportTicket>> =
        supportTicketDao.observeAllSupportTickets().map { list -> list.map { it.toModel() } }

    fun observeSupportTicketsForUser(userId: String): Flow<List<SupportTicket>> =
        supportTicketDao.observeSupportTicketsForUser(userId).map { list -> list.map { it.toModel() } }

    suspend fun createSupportTicket(ticket: SupportTicket): Result<String> {
        return try {
            val id = ticket.id.ifBlank { "SUP_${UUID.randomUUID().toString().take(8).uppercase()}" }
            val now = if (ticket.createdAtMillis > 0L) ticket.createdAtMillis else System.currentTimeMillis()
            supportTicketDao.upsertSupportTicket(
                SupportTicketEntity(
                    id = id,
                    senderRole = ticket.senderRoleEnum.name,
                    senderUserId = ticket.senderUserId,
                    senderName = ticket.senderName.trim().ifBlank { "User" }.take(80),
                    senderPhone = ticket.senderPhone.filter { it.isDigit() }.takeLast(10),
                    senderAge = ticket.senderAge.coerceIn(0, 120),
                    senderEmail = ticket.senderEmail.trim().take(120),
                    senderAddress = ticket.senderAddress.trim().take(250),
                    senderLat = ticket.senderLat.coerceIn(-90.0, 90.0),
                    senderLng = ticket.senderLng.coerceIn(-180.0, 180.0),
                    ticketType = ticket.ticketTypeEnum.name,
                    issueText = ticket.issueText.trim().take(500),
                    aiSummaryForAdmin = ticket.aiSummaryForAdmin.trim().take(600),
                    status = SupportTicketStatus.OPEN.name,
                    createdAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveSupportTicket(ticketId: String): Result<Unit> {
        return try {
            supportTicketDao.updateSupportTicketStatus(ticketId, SupportTicketStatus.RESOLVED.name)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addApprovedTechnician(
        ownerId: String,
        name: String,
        rawPhone: String,
        partnerPin: String,
        badgeCode: String,
        specialties: List<String>,
        city: String,
        dateOfBirth: String = "",
        aadhaarNumber: String = "",
        panNumber: String = "",
        bankAccountNumber: String = "",
        ifscCode: String = ""
    ): Result<Technician> {
        return try {
            val cleanName = name.trim().take(80)
            val cleanPhone = rawPhone.filter { it.isDigit() }.takeLast(10)
            val cleanPin = partnerPin.filter { it.isDigit() }.ifBlank {
                Random.nextInt(1000, 9999).toString()
            }.take(6)
            require(cleanName.length >= 2) { "Technician name must be at least 2 characters" }
            require(cleanPhone.length == 10) { "Valid 10-digit mobile number is required" }

            val now = System.currentTimeMillis()
            val entity = TechnicianEntity(
                id = "tech_${UUID.randomUUID().toString().take(8)}",
                ownerId = ownerId,
                name = cleanName,
                phone = cleanPhone,
                dateOfBirth = dateOfBirth.trim().take(20),
                mobileVerified = true,
                aadhaarNumber = aadhaarNumber.filter { it.isDigit() }.take(12),
                panNumber = panNumber.trim().uppercase().take(10),
                bankAccountNumber = bankAccountNumber.filter { it.isDigit() }.take(20),
                ifscCode = ifscCode.trim().uppercase().take(11),
                kycVerified = true,
                partnerPin = cleanPin,
                badgeCode = badgeCode.trim().ifBlank { "AC-${cleanPhone.takeLast(3)}" }.take(30),
                approvalStatus = TechnicianApprovalStatus.APPROVED.name,
                specialties = specialties.take(8),
                rating = 4.9,
                completedJobs = 0L,
                totalEarnings = 0L,
                active = true,
                currentLat = 28.6050,
                currentLng = 77.2120,
                city = city.trim().ifBlank { "New Delhi" }.take(60),
                createdAtMillis = now,
                updatedAtMillis = now
            )
            techDao.upsertTechnician(entity)
            Result.success(entity.toModel())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTechnicianPhotoAndKyc(
        techId: String,
        profilePhotoPath: String? = null,
        aadhaarPhotoPath: String? = null,
        panPhotoPath: String? = null,
        passbookPhotoPath: String? = null,
        dateOfBirth: String? = null,
        aadhaarNumber: String? = null,
        panNumber: String? = null,
        bankAccountNumber: String? = null,
        ifscCode: String? = null
    ): Result<Unit> {
        return try {
            val existing = techDao.getTechnicianById(techId)
                ?: return Result.failure(IllegalArgumentException("Technician not found"))
            techDao.upsertTechnician(
                existing.copy(
                    profilePhotoPath = profilePhotoPath ?: existing.profilePhotoPath,
                    aadhaarPhotoPath = aadhaarPhotoPath ?: existing.aadhaarPhotoPath,
                    panPhotoPath = panPhotoPath ?: existing.panPhotoPath,
                    passbookPhotoPath = passbookPhotoPath ?: existing.passbookPhotoPath,
                    dateOfBirth = dateOfBirth?.trim()?.take(20) ?: existing.dateOfBirth,
                    aadhaarNumber = aadhaarNumber?.filter { it.isDigit() }?.take(12) ?: existing.aadhaarNumber,
                    panNumber = panNumber?.trim()?.uppercase()?.take(10) ?: existing.panNumber,
                    bankAccountNumber = bankAccountNumber?.filter { it.isDigit() }?.take(20) ?: existing.bankAccountNumber,
                    ifscCode = ifscCode?.trim()?.uppercase()?.take(11) ?: existing.ifscCode,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun approveTechnician(techId: String, customPin: String): Result<String> {
        return try {
            val existing = techDao.getTechnicianById(techId)
                ?: return Result.failure(IllegalArgumentException("Technician not found"))
            val pin = customPin.filter { it.isDigit() }.ifBlank {
                existing.partnerPin.ifBlank { Random.nextInt(1000, 9999).toString() }
            }.take(6)
            techDao.upsertTechnician(
                existing.copy(
                    approvalStatus = TechnicianApprovalStatus.APPROVED.name,
                    active = true,
                    kycVerified = true,
                    partnerPin = pin,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(pin)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rejectOrToggleTechnician(
        techId: String,
        approvalStatus: TechnicianApprovalStatus? = null,
        active: Boolean? = null
    ): Result<Unit> {
        return try {
            val existing = techDao.getTechnicianById(techId)
                ?: return Result.failure(IllegalArgumentException("Technician not found"))
            techDao.upsertTechnician(
                existing.copy(
                    approvalStatus = approvalStatus?.name ?: existing.approvalStatus,
                    active = active ?: existing.active,
                    kycVerified = if (approvalStatus == TechnicianApprovalStatus.REJECTED) false else existing.kycVerified,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addOfficeWorker(
        name: String,
        rawPhone: String,
        accessPin: String
    ): Result<Unit> {
        return try {
            val cleanName = name.trim().take(80)
            val cleanPhone = rawPhone.filter { it.isDigit() }.takeLast(10)
            val cleanPin = accessPin.filter { it.isDigit() }.take(6)
            require(cleanName.length >= 2) { "Worker name must be at least 2 characters" }
            require(cleanPhone.length == 10) { "Valid 10-digit mobile number is required" }
            require(cleanPin.length >= 4) { "PIN must be at least 4 digits" }

            val existing = workerDao.getWorkerByPhone(cleanPhone)
            workerDao.upsertWorker(
                OfficeWorkerEntity(
                    id = existing?.id ?: "staff_${UUID.randomUUID().toString().take(8)}",
                    name = cleanName,
                    phone = cleanPhone,
                    accessPin = cleanPin,
                    isOwner = existing?.isOwner ?: false,
                    active = true,
                    createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleOfficeWorkerActive(phone: String, active: Boolean): Result<Unit> {
        return try {
            val existing = workerDao.getWorkerByPhone(phone)
                ?: return Result.failure(IllegalArgumentException("Staff not found"))
            if (existing.isOwner) {
                return Result.failure(IllegalStateException("Owner admin cannot be deactivated"))
            }
            workerDao.upsertWorker(existing.copy(active = active))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        notificationDao.observeNotifications(userId).map { list -> list.map { it.toModel() } }

    suspend fun createBooking(userId: String, booking: Booking): Result<String> {
        return try {
            require(booking.customerPhone.trim().length >= 10) { "Valid 10-digit phone number is required" }
            require(booking.customerAddress.trim().length >= 5) { "Valid address is required" }
            val now = System.currentTimeMillis()
            val bookingId = "BK_${UUID.randomUUID().toString().take(8).uppercase()}"
            val appliance = booking.applianceEnum
            val basePrice = appliance.basePrice
            val serviceCharge = appliance.serviceCharge
            val subtotal = basePrice + serviceCharge
            val isPayingNow = booking.paymentMethodEnum != PaymentMethod.PAY_ON_VISIT
            val gstAmount = if (isPayingNow) PricingConstants.calculateGst(subtotal) else 0L
            val totalAmount = subtotal + gstAmount

            bookingDao.upsertBooking(
                BookingEntity(
                    id = bookingId,
                    customerId = userId,
                    customerName = booking.customerName.trim().ifBlank { "Customer" }.take(80),
                    customerAge = booking.customerAge.coerceIn(0, 120),
                    customerEmail = booking.customerEmail.trim().take(120),
                    customerPhone = booking.customerPhone.filter { it.isDigit() }.takeLast(10),
                    customerAddress = booking.customerAddress.trim().take(250),
                    customerLandmark = booking.customerLandmark.trim().take(120),
                    customerLat = booking.customerLat.coerceIn(-90.0, 90.0),
                    customerLng = booking.customerLng.coerceIn(-180.0, 180.0),
                    applianceType = appliance.name,
                    issueDescription = booking.issueDescription.trim().take(300),
                    scheduledDate = booking.scheduledDate.trim().take(24),
                    timeSlot = booking.timeSlot.trim().take(40),
                    status = BookingStatus.BOOKED.name,
                    visitCharge = basePrice,
                    serviceCharge = serviceCharge,
                    partsCharge = 0L,
                    extraWorkCharge = 0L,
                    gstAmount = gstAmount,
                    partsNotes = "",
                    totalAmount = totalAmount,
                    paymentStatus = booking.paymentStatusEnum.name,
                    paymentMethod = booking.paymentMethodEnum.name,
                    paymentRef = booking.paymentRef.trim().take(80),
                    warrantyDays = PricingConstants.WARRANTY_DAYS,
                    assignedTechId = "",
                    technicianOwnerId = "",
                    assignedTechName = "",
                    assignedTechPhone = "",
                    techLat = (booking.customerLat - 0.018).coerceIn(-90.0, 90.0),
                    techLng = (booking.customerLng - 0.014).coerceIn(-180.0, 180.0),
                    techSelfiePath = "",
                    techSelfieCapturedAtMillis = 0L,
                    diagnosedIssue = "",
                    estimateItemsJson = "[]",
                    estimateStatus = EstimateStatus.NONE.name,
                    rating = 0L,
                    reviewText = "",
                    reviewTags = emptyList(),
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    completedAtMillis = null
                )
            )
            Result.success(bookingId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun startJobWithSelfie(
        bookingId: String,
        selfiePath: String,
        techLat: Double,
        techLng: Double
    ): Result<Unit> {
        return try {
            require(selfiePath.isNotBlank()) { "Technician selfie is required to start the job" }
            val existing = bookingDao.getBookingById(bookingId)
                ?: return Result.failure(IllegalArgumentException("Booking not found"))
            val now = System.currentTimeMillis()
            bookingDao.upsertBooking(
                existing.copy(
                    status = BookingStatus.IN_PROGRESS.name,
                    techSelfiePath = selfiePath,
                    techSelfieCapturedAtMillis = now,
                    techLat = techLat.coerceIn(-90.0, 90.0),
                    techLng = techLng.coerceIn(-180.0, 180.0),
                    updatedAtMillis = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendEstimateToCustomer(
        bookingId: String,
        diagnosedIssue: String,
        estimateItems: List<EstimatePartItem>,
        extraWorkCharge: Long,
        partsNotes: String
    ): Result<Long> {
        return try {
            val existing = bookingDao.getBookingById(bookingId)
                ?: return Result.failure(IllegalArgumentException("Booking not found"))
            val cleanItems = estimateItems
                .filter { it.name.isNotBlank() }
                .map { it.copy(name = it.name.trim().take(80), price = it.price.coerceIn(0L, 100000L)) }
            val partsTotal = cleanItems.sumOf { it.price }
            val cleanExtra = extraWorkCharge.coerceIn(0L, 100000L)
            val summaryNotes = partsNotes.trim().ifBlank {
                cleanItems.joinToString(", ") { "${it.name} (₹${it.price})" }
            }.take(300)
            val subtotal = existing.visitCharge + existing.serviceCharge + partsTotal + cleanExtra
            val gstAlreadyAdded = existing.gstAmount > 0L || existing.paymentStatus != PaymentStatus.PENDING.name
            val gst = if (gstAlreadyAdded) PricingConstants.calculateGst(subtotal) else 0L
            val total = subtotal + gst
            val now = System.currentTimeMillis()
            bookingDao.upsertBooking(
                existing.copy(
                    diagnosedIssue = diagnosedIssue.trim().take(300),
                    estimateItemsJson = encodeEstimateItems(cleanItems),
                    estimateStatus = EstimateStatus.SENT.name,
                    partsCharge = partsTotal,
                    extraWorkCharge = cleanExtra,
                    partsNotes = summaryNotes,
                    gstAmount = gst,
                    totalAmount = total,
                    updatedAtMillis = now
                )
            )
            Result.success(total)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun respondToEstimate(bookingId: String, approve: Boolean): Result<Unit> {
        return try {
            val existing = bookingDao.getBookingById(bookingId)
                ?: return Result.failure(IllegalArgumentException("Booking not found"))
            val now = System.currentTimeMillis()
            if (approve) {
                bookingDao.upsertBooking(
                    existing.copy(
                        estimateStatus = EstimateStatus.APPROVED.name,
                        updatedAtMillis = now
                    )
                )
            } else {
                val baseSubtotal = existing.visitCharge + existing.serviceCharge
                val gstAlreadyAdded = existing.gstAmount > 0L || existing.paymentStatus != PaymentStatus.PENDING.name
                val gst = if (gstAlreadyAdded) PricingConstants.calculateGst(baseSubtotal) else 0L
                bookingDao.upsertBooking(
                    existing.copy(
                        estimateStatus = EstimateStatus.DECLINED.name,
                        partsCharge = 0L,
                        extraWorkCharge = 0L,
                        partsNotes = "",
                        gstAmount = gst,
                        totalAmount = baseSubtotal + gst,
                        updatedAtMillis = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePayment(
        bookingId: String,
        paymentStatus: PaymentStatus,
        paymentMethod: PaymentMethod,
        paymentRef: String
    ): Result<Unit> {
        return try {
            val existing = bookingDao.getBookingById(bookingId)
                ?: return Result.failure(IllegalArgumentException("Booking not found"))
            val subtotal = existing.visitCharge + existing.serviceCharge + existing.partsCharge + existing.extraWorkCharge
            val gst = PricingConstants.calculateGst(subtotal)
            val totalWithGst = subtotal + gst
            bookingDao.upsertBooking(
                existing.copy(
                    gstAmount = gst,
                    totalAmount = totalWithGst,
                    paymentStatus = paymentStatus.name,
                    paymentMethod = paymentMethod.name,
                    paymentRef = paymentRef.trim().take(80),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(bookingId: String): Result<Unit> {
        return try {
            val existing = bookingDao.getBookingById(bookingId)
                ?: return Result.failure(IllegalArgumentException("Booking not found"))
            bookingDao.upsertBooking(
                existing.copy(
                    status = BookingStatus.CANCELLED.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitReview(
        bookingId: String,
        rating: Int,
        reviewText: String,
        tags: List<String>
    ): Result<Unit> {
        return try {
            require(rating in 1..5)
            val existing = bookingDao.getBookingById(bookingId)
                ?: return Result.failure(IllegalArgumentException("Booking not found"))
            val now = System.currentTimeMillis()
            bookingDao.upsertBooking(
                existing.copy(
                    rating = rating.toLong(),
                    reviewText = reviewText.trim().take(400),
                    reviewTags = tags.take(6),
                    updatedAtMillis = now
                )
            )
            if (existing.assignedTechId.isNotBlank()) {
                val tech = techDao.getTechnicianById(existing.assignedTechId)
                if (tech != null) {
                    val ratedBookings = bookingDao.getRatedBookingsForTechnician(tech.id)
                    if (ratedBookings.isNotEmpty()) {
                        val avg = ratedBookings.map { it.rating.toDouble() }.average()
                        val rounded = (avg * 10.0).toLong() / 10.0
                        techDao.upsertTechnician(
                            tech.copy(
                                rating = rounded,
                                updatedAtMillis = now
                            )
                        )
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTechnicianProgress(
        bookingId: String,
        newStatus: BookingStatus,
        partsCharge: Long,
        extraWorkCharge: Long,
        partsNotes: String,
        techLat: Double,
        techLng: Double
    ): Result<Unit> {
        return try {
            val existing = bookingDao.getBookingById(bookingId)
                ?: return Result.failure(IllegalArgumentException("Booking not found"))
            val cleanParts = partsCharge.coerceIn(0L, 100000L)
            val cleanExtra = extraWorkCharge.coerceIn(0L, 100000L)
            val subtotal = existing.visitCharge + existing.serviceCharge + cleanParts + cleanExtra
            val gstAlreadyAdded = existing.gstAmount > 0L || existing.paymentStatus != PaymentStatus.PENDING.name
            val gst = if (gstAlreadyAdded) PricingConstants.calculateGst(subtotal) else 0L
            val total = subtotal + gst
            val now = System.currentTimeMillis()
            val transitioningToCompleted = newStatus == BookingStatus.COMPLETED && existing.status != BookingStatus.COMPLETED.name
            bookingDao.upsertBooking(
                existing.copy(
                    status = newStatus.name,
                    partsCharge = cleanParts,
                    extraWorkCharge = cleanExtra,
                    gstAmount = gst,
                    partsNotes = partsNotes.trim().take(300),
                    totalAmount = total,
                    techLat = techLat.coerceIn(-90.0, 90.0),
                    techLng = techLng.coerceIn(-180.0, 180.0),
                    updatedAtMillis = now,
                    completedAtMillis = if (newStatus == BookingStatus.COMPLETED) now else existing.completedAtMillis
                )
            )
            if (transitioningToCompleted && existing.assignedTechId.isNotBlank()) {
                val tech = techDao.getTechnicianById(existing.assignedTechId)
                if (tech != null) {
                    techDao.upsertTechnician(
                        tech.copy(
                            completedJobs = tech.completedJobs + 1L,
                            totalEarnings = tech.totalEarnings + total,
                            updatedAtMillis = now
                        )
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminAssignTechnician(
        adminUserId: String,
        bookingId: String,
        technician: Technician
    ): Result<Unit> {
        return try {
            val existing = bookingDao.getBookingById(bookingId)
                ?: return Result.failure(IllegalArgumentException("Booking not found"))
            bookingDao.upsertBooking(
                existing.copy(
                    assignedTechId = technician.id,
                    technicianOwnerId = adminUserId,
                    assignedTechName = technician.name,
                    assignedTechPhone = technician.phone,
                    status = BookingStatus.ASSIGNED.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createNotification(
        senderId: String,
        recipientId: String,
        bookingId: String,
        titleEn: String,
        titleHi: String,
        bodyEn: String,
        bodyHi: String,
        category: String = "BOOKING_UPDATE"
    ): Result<Unit> {
        return try {
            notificationDao.insertNotification(
                AppNotificationEntity(
                    id = "NT_${UUID.randomUUID().toString().take(10)}",
                    recipientId = recipientId.trim().ifBlank { senderId },
                    senderId = senderId,
                    bookingId = bookingId.trim().take(128),
                    titleEn = titleEn.trim().ifBlank { "Appli Care Update" }.take(120),
                    titleHi = titleHi.trim().ifBlank { "Appli Care अपडेट" }.take(120),
                    bodyEn = bodyEn.trim().ifBlank { "Status updated" }.take(300),
                    bodyHi = bodyHi.trim().ifBlank { "स्थिति अपडेट की गई" }.take(300),
                    category = category,
                    readFlag = false,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return try {
            notificationDao.markRead(notificationId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
