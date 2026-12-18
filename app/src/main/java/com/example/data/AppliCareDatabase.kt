package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.model.AppNotification
import com.example.model.Booking
import com.example.model.EstimateStatus
import com.example.model.OfficeWorker
import com.example.model.SupportTicket
import com.example.model.Technician
import com.example.model.UserProfile
import com.example.model.decodeEstimateItems
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

class RoomConverters {
    @TypeConverter
    fun fromStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }
        }.getOrDefault(emptyList())
    }
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val age: Int,
    val email: String,
    val phone: String,
    val phoneVerified: Boolean,
    val preferredLanguage: String,
    val savedAddress: String,
    val savedLat: Double,
    val savedLng: Double,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel(): UserProfile = UserProfile(
        id = userId,
        userId = userId,
        displayName = displayName,
        age = age,
        email = email,
        phone = phone,
        phoneVerified = phoneVerified,
        preferredLanguage = preferredLanguage,
        savedAddress = savedAddress,
        savedLat = savedLat,
        savedLng = savedLng,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "technicians")
data class TechnicianEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val name: String,
    val phone: String,
    val dateOfBirth: String = "",
    val mobileVerified: Boolean = false,
    val aadhaarNumber: String = "",
    val panNumber: String = "",
    val bankAccountNumber: String = "",
    val ifscCode: String = "",
    val profilePhotoPath: String = "",
    val aadhaarPhotoPath: String = "",
    val panPhotoPath: String = "",
    val passbookPhotoPath: String = "",
    val kycVerified: Boolean = false,
    val partnerPin: String,
    val badgeCode: String,
    val approvalStatus: String,
    val specialties: List<String>,
    val rating: Double,
    val completedJobs: Long,
    val totalEarnings: Long,
    val active: Boolean,
    val currentLat: Double,
    val currentLng: Double,
    val city: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel(): Technician = Technician(
        id = id,
        ownerId = ownerId,
        name = name,
        phone = phone,
        dateOfBirth = dateOfBirth,
        mobileVerified = mobileVerified,
        aadhaarNumber = aadhaarNumber,
        panNumber = panNumber,
        bankAccountNumber = bankAccountNumber,
        ifscCode = ifscCode,
        profilePhotoPath = profilePhotoPath,
        aadhaarPhotoPath = aadhaarPhotoPath,
        panPhotoPath = panPhotoPath,
        passbookPhotoPath = passbookPhotoPath,
        kycVerified = kycVerified,
        partnerPin = partnerPin,
        badgeCode = badgeCode,
        approvalStatus = approvalStatus,
        specialties = specialties,
        rating = rating,
        completedJobs = completedJobs,
        totalEarnings = totalEarnings,
        active = active,
        currentLat = currentLat,
        currentLng = currentLng,
        city = city,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "office_workers")
data class OfficeWorkerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val accessPin: String,
    val isOwner: Boolean,
    val active: Boolean,
    val createdAtMillis: Long
) {
    fun toModel(): OfficeWorker = OfficeWorker(
        id = id,
        name = name,
        phone = phone,
        accessPin = accessPin,
        isOwner = isOwner,
        active = active,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerName: String,
    val customerAge: Int,
    val customerEmail: String,
    val customerPhone: String,
    val customerAddress: String,
    val customerLandmark: String,
    val customerLat: Double,
    val customerLng: Double,
    val applianceType: String,
    val issueDescription: String,
    val scheduledDate: String,
    val timeSlot: String,
    val status: String,
    val visitCharge: Long,
    val serviceCharge: Long,
    val partsCharge: Long,
    val extraWorkCharge: Long,
    val gstAmount: Long,
    val partsNotes: String,
    val totalAmount: Long,
    val paymentStatus: String,
    val paymentMethod: String,
    val paymentRef: String,
    val warrantyDays: Long,
    val assignedTechId: String,
    val technicianOwnerId: String,
    val assignedTechName: String,
    val assignedTechPhone: String,
    val techLat: Double,
    val techLng: Double,
    val techSelfiePath: String,
    val techSelfieCapturedAtMillis: Long,
    val diagnosedIssue: String,
    val estimateItemsJson: String,
    val estimateStatus: String,
    val rating: Long,
    val reviewText: String,
    val reviewTags: List<String>,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val completedAtMillis: Long?
) {
    fun toModel(): Booking = Booking(
        id = id,
        customerId = customerId,
        customerName = customerName,
        customerAge = customerAge,
        customerEmail = customerEmail,
        customerPhone = customerPhone,
        customerAddress = customerAddress,
        customerLandmark = customerLandmark,
        customerLat = customerLat,
        customerLng = customerLng,
        applianceType = applianceType,
        issueDescription = issueDescription,
        scheduledDate = scheduledDate,
        timeSlot = timeSlot,
        status = status,
        visitCharge = visitCharge,
        serviceCharge = serviceCharge,
        partsCharge = partsCharge,
        extraWorkCharge = extraWorkCharge,
        gstAmount = gstAmount,
        partsNotes = partsNotes,
        totalAmount = totalAmount,
        paymentStatus = paymentStatus,
        paymentMethod = paymentMethod,
        paymentRef = paymentRef,
        warrantyDays = warrantyDays,
        assignedTechId = assignedTechId,
        technicianOwnerId = technicianOwnerId,
        assignedTechName = assignedTechName,
        assignedTechPhone = assignedTechPhone,
        techLat = techLat,
        techLng = techLng,
        techSelfiePath = techSelfiePath,
        techSelfieCapturedAtMillis = techSelfieCapturedAtMillis,
        diagnosedIssue = diagnosedIssue,
        estimateItems = decodeEstimateItems(estimateItemsJson),
        estimateStatus = estimateStatus,
        rating = rating,
        reviewText = reviewText,
        reviewTags = reviewTags,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        completedAtMillis = completedAtMillis
    )
}

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
    @PrimaryKey val id: String,
    val senderRole: String,
    val senderUserId: String,
    val senderName: String,
    val senderPhone: String,
    val senderAge: Int,
    val senderEmail: String,
    val senderAddress: String,
    val senderLat: Double,
    val senderLng: Double,
    val ticketType: String,
    val issueText: String,
    val aiSummaryForAdmin: String,
    val status: String,
    val createdAtMillis: Long
) {
    fun toModel(): SupportTicket = SupportTicket(
        id = id,
        senderRole = senderRole,
        senderUserId = senderUserId,
        senderName = senderName,
        senderPhone = senderPhone,
        senderAge = senderAge,
        senderEmail = senderEmail,
        senderAddress = senderAddress,
        senderLat = senderLat,
        senderLng = senderLng,
        ticketType = ticketType,
        issueText = issueText,
        aiSummaryForAdmin = aiSummaryForAdmin,
        status = status,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "notifications")
data class AppNotificationEntity(
    @PrimaryKey val id: String,
    val recipientId: String,
    val senderId: String,
    val bookingId: String,
    val titleEn: String,
    val titleHi: String,
    val bodyEn: String,
    val bodyHi: String,
    val category: String,
    val readFlag: Boolean,
    val createdAtMillis: Long
) {
    fun toModel(): AppNotification = AppNotification(
        id = id,
        recipientId = recipientId,
        senderId = senderId,
        bookingId = bookingId,
        titleEn = titleEn,
        titleHi = titleHi,
        bodyEn = bodyEn,
        bodyHi = bodyHi,
        category = category,
        readFlag = readFlag,
        createdAtMillis = createdAtMillis
    )
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun observeUserProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getUserProfile(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)
}

@Dao
interface TechnicianDao {
    @Query("SELECT * FROM technicians ORDER BY createdAtMillis DESC")
    fun observeAllTechnicians(): Flow<List<TechnicianEntity>>

    @Query("SELECT * FROM technicians WHERE phone = :phone LIMIT 1")
    suspend fun getTechnicianByPhone(phone: String): TechnicianEntity?

    @Query("SELECT * FROM technicians WHERE id = :techId LIMIT 1")
    suspend fun getTechnicianById(techId: String): TechnicianEntity?

    @Query("SELECT * FROM technicians WHERE id = :techId LIMIT 1")
    fun observeTechnicianById(techId: String): Flow<TechnicianEntity?>

    @Query("SELECT COUNT(*) FROM technicians")
    suspend fun countTechnicians(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTechnicians(technicians: List<TechnicianEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTechnician(technician: TechnicianEntity)
}

@Dao
interface OfficeWorkerDao {
    @Query("SELECT * FROM office_workers ORDER BY isOwner DESC, createdAtMillis ASC")
    fun observeOfficeWorkers(): Flow<List<OfficeWorkerEntity>>

    @Query("SELECT * FROM office_workers WHERE phone = :phone LIMIT 1")
    suspend fun getWorkerByPhone(phone: String): OfficeWorkerEntity?

    @Query("SELECT COUNT(*) FROM office_workers")
    suspend fun countWorkers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorker(worker: OfficeWorkerEntity)
}

@Dao
interface BookingDao {
    @Query("SELECT * FROM bookings WHERE customerId = :userId ORDER BY createdAtMillis DESC")
    fun observeCustomerBookings(userId: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE assignedTechId = :techId ORDER BY createdAtMillis DESC")
    fun observeBookingsForTechnician(techId: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings ORDER BY createdAtMillis DESC")
    fun observeAllBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :bookingId LIMIT 1")
    suspend fun getBookingById(bookingId: String): BookingEntity?

    @Query("SELECT * FROM bookings WHERE assignedTechId = :techId AND rating > 0")
    suspend fun getRatedBookingsForTechnician(techId: String): List<BookingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBooking(booking: BookingEntity)
}

@Dao
interface SupportTicketDao {
    @Query("SELECT * FROM support_tickets ORDER BY createdAtMillis DESC")
    fun observeAllSupportTickets(): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE senderUserId = :userId ORDER BY createdAtMillis DESC")
    fun observeSupportTicketsForUser(userId: String): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupportTicket(ticket: SupportTicketEntity)

    @Query("UPDATE support_tickets SET status = :status WHERE id = :ticketId")
    suspend fun updateSupportTicketStatus(ticketId: String, status: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE recipientId = :userId ORDER BY createdAtMillis DESC")
    fun observeNotifications(userId: String): Flow<List<AppNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotificationEntity)

    @Query("UPDATE notifications SET readFlag = 1 WHERE id = :notificationId")
    suspend fun markRead(notificationId: String)
}

@Database(
    entities = [
        UserProfileEntity::class,
        TechnicianEntity::class,
        OfficeWorkerEntity::class,
        BookingEntity::class,
        SupportTicketEntity::class,
        AppNotificationEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppliCareDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun technicianDao(): TechnicianDao
    abstract fun officeWorkerDao(): OfficeWorkerDao
    abstract fun bookingDao(): BookingDao
    abstract fun supportTicketDao(): SupportTicketDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: AppliCareDatabase? = null

        fun getInstance(context: Context): AppliCareDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppliCareDatabase::class.java,
                    "applicare_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
