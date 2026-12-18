package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Microwave
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import kotlin.math.roundToLong

object PricingConstants {
    const val STANDARD_BASE_PRICE = 149L
    const val STANDARD_SERVICE_CHARGE = 0L
    const val STANDARD_SUBTOTAL = STANDARD_BASE_PRICE // 149

    const val AC_BASE_PRICE = 259L
    const val AC_SERVICE_CHARGE = 0L
    const val AC_SUBTOTAL = AC_BASE_PRICE // 259

    const val SPLIT_AC_INSTALL_BASE_PRICE = 1499L
    const val WINDOW_AC_INSTALL_BASE_PRICE = 799L
    const val WM_INSTALL_BASE_PRICE = 399L

    const val GST_RATE = 0.18
    const val WARRANTY_DAYS = 90L
    const val DISPATCH_PHONE = "09654077108"
    const val DISPATCH_WHATSAPP_NUMBER = "919654077108"
    const val OWNER_ADMIN_PHONE = "9654077108"
    const val DEFAULT_OWNER_PIN = "7108"

    fun calculateGst(subtotal: Long): Long {
        if (subtotal <= 0L) return 0L
        return (subtotal * GST_RATE).roundToLong()
    }
}

fun buildCustomerDetailsMessage(booking: Booking, lang: AppLanguage): String {
    val mapsUrl = "https://maps.google.com/?q=${booking.customerLat},${booking.customerLng}"
    return if (lang == AppLanguage.HI) {
        buildString {
            appendLine("Appli Care - नई कस्टमर बुकिंग डिटेल")
            appendLine("बुकिंग ID: ${booking.id}")
            appendLine("ग्राहक का नाम: ${booking.customerName}")
            if (booking.customerEmail.isNotBlank()) appendLine("ईमेल: ${booking.customerEmail}")
            appendLine("मोबाइल नंबर: +91 ${booking.customerPhone}")
            appendLine("उपकरण: ${booking.applianceEnum.titleHi}")
            if (booking.issueDescription.isNotBlank()) {
                appendLine("समस्या: ${booking.issueDescription}")
            }
            appendLine("तारीख व समय: ${booking.scheduledDate} (${booking.timeSlot})")
            appendLine("पता: ${booking.customerAddress}")
            if (booking.customerLandmark.isNotBlank()) {
                appendLine("लैंडमार्क: ${booking.customerLandmark}")
            }
            appendLine("GPS लोकेशन: $mapsUrl")
            appendLine("बेस प्राइस: ₹${booking.visitCharge}")
            if (booking.serviceCharge > 0L) appendLine("सर्विस चार्ज: ₹${booking.serviceCharge}")
            if (booking.gstAmount > 0L) {
                appendLine("18% GST: ₹${booking.gstAmount}")
            }
            appendLine("कुल बिल: ₹${booking.totalAmount} (${booking.paymentMethod} - ${booking.paymentStatus})")
        }.trim()
    } else {
        buildString {
            appendLine("Appli Care - New Customer Booking Details")
            appendLine("Booking ID: ${booking.id}")
            appendLine("Customer: ${booking.customerName}")
            if (booking.customerEmail.isNotBlank()) appendLine("Email: ${booking.customerEmail}")
            appendLine("Mobile: +91 ${booking.customerPhone}")
            appendLine("Appliance: ${booking.applianceEnum.titleEn}")
            if (booking.issueDescription.isNotBlank()) {
                appendLine("Issue: ${booking.issueDescription}")
            }
            appendLine("Slot: ${booking.scheduledDate} (${booking.timeSlot})")
            appendLine("Address: ${booking.customerAddress}")
            if (booking.customerLandmark.isNotBlank()) {
                appendLine("Landmark: ${booking.customerLandmark}")
            }
            appendLine("GPS Location: $mapsUrl")
            appendLine("Base Price: ₹${booking.visitCharge}")
            if (booking.serviceCharge > 0L) appendLine("Service Charge: ₹${booking.serviceCharge}")
            if (booking.gstAmount > 0L) {
                appendLine("18% GST: ₹${booking.gstAmount}")
            }
            appendLine("Total Bill: ₹${booking.totalAmount} (${booking.paymentMethod} - ${booking.paymentStatus})")
        }.trim()
    }
}

enum class AppRole {
    CUSTOMER,
    TECHNICIAN,
    ADMIN;

    companion object {
        fun fromRaw(raw: String?): AppRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class TechnicianApprovalStatus {
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun fromRaw(raw: String?): TechnicianApprovalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class SupportTicketType {
    HELP_AI,
    SOS;

    companion object {
        fun fromRaw(raw: String?): SupportTicketType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HELP_AI
    }
}

enum class SupportTicketStatus {
    OPEN,
    RESOLVED;

    companion object {
        fun fromRaw(raw: String?): SupportTicketStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class EstimateStatus {
    NONE,
    SENT,
    APPROVED,
    DECLINED;

    companion object {
        fun fromRaw(raw: String?): EstimateStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

data class EstimatePartItem(
    val name: String = "",
    val price: Long = 0L
)

fun encodeEstimateItems(items: List<EstimatePartItem>): String {
    val arr = org.json.JSONArray()
    items.filter { it.name.isNotBlank() }.forEach { item ->
        arr.put(
            org.json.JSONObject().apply {
                put("name", item.name.trim())
                put("price", item.price.coerceAtLeast(0L))
            }
        )
    }
    return arr.toString()
}

fun decodeEstimateItems(raw: String): List<EstimatePartItem> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val arr = org.json.JSONArray(raw)
        (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val name = obj.optString("name").trim()
            val price = obj.optLong("price", 0L).coerceAtLeast(0L)
            if (name.isBlank()) null else EstimatePartItem(name = name, price = price)
        }
    }.getOrDefault(emptyList())
}

enum class ApplianceType(
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String,
    val subtitleHi: String,
    val basePrice: Long,
    val serviceCharge: Long,
    val icon: ImageVector,
    @DrawableRes val imageRes: Int,
    val quickIssuesEn: List<String>,
    val quickIssuesHi: List<String>,
    val samplePartsEn: String
) {
    WASHING_MACHINE_SEMI(
        titleEn = "Semi-Auto Washing Machine",
        titleHi = "सेमी-ऑटो वॉशिंग मशीन",
        subtitleEn = "Twin-tub wash, spin & drain",
        subtitleHi = "ट्विन-टब वॉश, स्पिन और ड्रेन",
        basePrice = PricingConstants.STANDARD_BASE_PRICE,
        serviceCharge = PricingConstants.STANDARD_SERVICE_CHARGE,
        icon = Icons.Rounded.LocalLaundryService,
        imageRes = R.drawable.img_wm_semi_1797584655648,
        quickIssuesEn = listOf("Spin tub not working", "Water not draining", "Wash timer issue", "Power / wire issue"),
        quickIssuesHi = listOf("स्पिन टब नहीं चल रहा", "पानी नहीं निकल रहा", "वॉश टाइमर समस्या", "पावर / तार समस्या"),
        samplePartsEn = "Spin Motor / Drain Valve / Timer"
    ),
    WASHING_MACHINE_TOP_LOAD(
        titleEn = "Top Load Washing Machine",
        titleHi = "टॉप लोड वॉशिंग मशीन",
        subtitleEn = "Automatic drum, inlet & PCB",
        subtitleHi = "ऑटोमैटिक ड्रम, इनलेट व PCB",
        basePrice = PricingConstants.STANDARD_BASE_PRICE,
        serviceCharge = PricingConstants.STANDARD_SERVICE_CHARGE,
        icon = Icons.Rounded.LocalLaundryService,
        imageRes = R.drawable.img_wm_top_1797584657677,
        quickIssuesEn = listOf("Not spinning", "Water inlet slow", "Error code on display", "Heavy vibration"),
        quickIssuesHi = listOf("स्पिन नहीं चल रहा", "पानी धीरे भर रहा", "डिस्प्ले एरर कोड", "तेज़ कंपन"),
        samplePartsEn = "Inlet Valve / Clutch / PCB"
    ),
    WASHING_MACHINE_FRONT_LOAD(
        titleEn = "Front Load Washing Machine",
        titleHi = "फ्रंट लोड वॉशिंग मशीन",
        subtitleEn = "Drum bearing, door lock & pump",
        subtitleHi = "ड्रम बेयरिंग, डोर लॉक व पंप",
        basePrice = PricingConstants.STANDARD_BASE_PRICE,
        serviceCharge = PricingConstants.STANDARD_SERVICE_CHARGE,
        icon = Icons.Rounded.LocalLaundryService,
        imageRes = R.drawable.img_cat_washing_machine_1797526794322,
        quickIssuesEn = listOf("Door not unlocking", "Water leaking front", "Drum loud noise", "Not heating/draining"),
        quickIssuesHi = listOf("दरवाज़ा लॉक समस्या", "सामने से पानी लीक", "ड्रम से तेज़ आवाज़", "ड्रेन / हीटिंग समस्या"),
        samplePartsEn = "Door Lock / Drain Pump / Bearing"
    ),
    WASHING_MACHINE_INSTALLATION(
        titleEn = "Washing Machine Installation",
        titleHi = "वॉशिंग मशीन इंस्टॉलेशन",
        subtitleEn = "Inlet, drain pipe & demo setup",
        subtitleHi = "इनलेट, ड्रेन पाइप व डेमो सेटअप",
        basePrice = PricingConstants.WM_INSTALL_BASE_PRICE,
        serviceCharge = 0L,
        icon = Icons.Rounded.LocalLaundryService,
        imageRes = R.drawable.img_wm_install_1797584849695,
        quickIssuesEn = listOf("New machine install", "Inlet & drain pipe fit", "Uninstall + Re-install", "Leveling & demo"),
        quickIssuesHi = listOf("नई मशीन इंस्टॉलेशन", "इनलेट व ड्रेन पाइप फिटिंग", "खोलना + दोबारा लगाना", "लेवलिंग व डेमो"),
        samplePartsEn = "Inlet Hose / Tap Adapter / Stand"
    ),
    SPLIT_AC_SERVICE(
        titleEn = "Split AC Repair",
        titleHi = "स्प्लिट एसी रिपेयर",
        subtitleEn = "Cooling, jet service & gas check",
        subtitleHi = "कूलिंग, जेट सर्विस व गैस जांच",
        basePrice = PricingConstants.AC_BASE_PRICE,
        serviceCharge = PricingConstants.AC_SERVICE_CHARGE,
        icon = Icons.Rounded.AcUnit,
        imageRes = R.drawable.img_cat_ac_1797526812686,
        quickIssuesEn = listOf("Low cooling", "Indoor water dripping", "Gas refill needed", "Jet foam service"),
        quickIssuesHi = listOf("कम कूलिंग", "इनडोर से पानी टपकना", "गैस रिफिल", "जेट फोम सर्विस"),
        samplePartsEn = "Gas Charge / PCB / Capacitor"
    ),
    WINDOW_AC_SERVICE(
        titleEn = "Window AC Repair",
        titleHi = "विंडो एसी रिपेयर",
        subtitleEn = "Cooling, fan motor & coil clean",
        subtitleHi = "कूलिंग, फैन मोटर व कॉइल सफाई",
        basePrice = PricingConstants.AC_BASE_PRICE,
        serviceCharge = PricingConstants.AC_SERVICE_CHARGE,
        icon = Icons.Rounded.AcUnit,
        imageRes = R.drawable.img_ac_window_1797584656181,
        quickIssuesEn = listOf("Low cooling", "Loud compressor noise", "Water leak inside", "Jet cleaning service"),
        quickIssuesHi = listOf("कम कूलिंग", "कंप्रेसर से आवाज़", "कमरे में पानी लीक", "जेट क्लीनिंग सर्विस"),
        samplePartsEn = "Capacitor / Fan Motor / Gas"
    ),
    SPLIT_AC_INSTALLATION(
        titleEn = "Split AC Installation",
        titleHi = "स्प्लिट एसी इंस्टॉलेशन",
        subtitleEn = "Indoor + outdoor unit mounting",
        subtitleHi = "इनडोर व आउटडोर यूनिट फिटिंग",
        basePrice = PricingConstants.SPLIT_AC_INSTALL_BASE_PRICE,
        serviceCharge = 0L,
        icon = Icons.Rounded.AcUnit,
        imageRes = R.drawable.img_split_install_1797584656407,
        quickIssuesEn = listOf("New Split AC install", "Uninstall + Re-install", "Copper pipe & vacuum", "Outdoor stand mount"),
        quickIssuesHi = listOf("नया स्प्लिट AC इंस्टॉल", "खोलना + दोबारा लगाना", "कॉपर पाइप व वैक्यूम", "आउटडोर स्टैंड फिटिंग"),
        samplePartsEn = "Copper Pipe / Outdoor Stand / Drain Pipe"
    ),
    WINDOW_AC_INSTALLATION(
        titleEn = "Window AC Installation",
        titleHi = "विंडो एसी इंस्टॉलेशन",
        subtitleEn = "Window frame fit & sealing",
        subtitleHi = "विंडो फ्रेम फिटिंग व सीलिंग",
        basePrice = PricingConstants.WINDOW_AC_INSTALL_BASE_PRICE,
        serviceCharge = 0L,
        icon = Icons.Rounded.AcUnit,
        imageRes = R.drawable.img_window_install_1797584656859,
        quickIssuesEn = listOf("New Window AC install", "Frame & grill cutting", "Uninstall + Re-fit", "Power socket check"),
        quickIssuesHi = listOf("नया विंडो AC इंस्टॉल", "फ्रेम व ग्रिल फिटिंग", "खोलना + दोबारा फिट", "पावर सॉकेट जांच"),
        samplePartsEn = "Wooden Frame / Foam Seal / Bracket"
    ),
    MICROWAVE(
        titleEn = "Microwave",
        titleHi = "माइक्रोवेव",
        subtitleEn = "Heating, touchpad & magnetron",
        subtitleHi = "हीटिंग, टचपैड और मैग्नेट्रॉन",
        basePrice = PricingConstants.STANDARD_BASE_PRICE,
        serviceCharge = PricingConstants.STANDARD_SERVICE_CHARGE,
        icon = Icons.Rounded.Microwave,
        imageRes = R.drawable.img_cat_microwave_1797526795024,
        quickIssuesEn = listOf("Not heating", "Sparking inside", "Turntable stuck", "Keypad dead"),
        quickIssuesHi = listOf("गर्म नहीं हो रहा", "अंदर चिंगारी", "प्लेट नहीं घूम रही", "बटन काम नहीं कर रहे"),
        samplePartsEn = "Magnetron / Diode / Fuse"
    ),
    DISHWASHER(
        titleEn = "Dishwasher",
        titleHi = "डिशवॉशर",
        subtitleEn = "Spray arm, leak & heater",
        subtitleHi = "स्प्रे आर्म, लीक और हीटर",
        basePrice = PricingConstants.STANDARD_BASE_PRICE,
        serviceCharge = PricingConstants.STANDARD_SERVICE_CHARGE,
        icon = Icons.Rounded.TableRestaurant,
        imageRes = R.drawable.img_cat_dishwasher_1797526794545,
        quickIssuesEn = listOf("Dishes not clean", "Water leakage", "Not draining", "Error code"),
        quickIssuesHi = listOf("बर्तन साफ नहीं", "पानी लीक हो रहा", "पानी जमा है", "एरर कोड"),
        samplePartsEn = "Inlet Valve / Wash Motor"
    ),
    HOB(
        titleEn = "Hob / Gas Stove",
        titleHi = "हॉब / गैस स्टोव",
        subtitleEn = "Auto-ignition, flame & valve",
        subtitleHi = "ऑटो-इग्निशन, बर्नर और वाल्व",
        basePrice = PricingConstants.STANDARD_BASE_PRICE,
        serviceCharge = PricingConstants.STANDARD_SERVICE_CHARGE,
        icon = Icons.Rounded.LocalFireDepartment,
        imageRes = R.drawable.img_cat_hob_1797526794869,
        quickIssuesEn = listOf("Auto-ignition fail", "Low/yellow flame", "Gas smell", "Knob jammed"),
        quickIssuesHi = listOf("इग्निशन काम नहीं", "धीमी/पीली लौ", "गैस की गंध", "नॉब जाम है"),
        samplePartsEn = "Spark Plug / Gas Valve"
    ),
    CHIMNEY(
        titleEn = "Chimney",
        titleHi = "चिमनी",
        subtitleEn = "Suction, motor & deep clean",
        subtitleHi = "सक्शन, मोटर और डीप क्लीन",
        basePrice = PricingConstants.STANDARD_BASE_PRICE,
        serviceCharge = PricingConstants.STANDARD_SERVICE_CHARGE,
        icon = Icons.Rounded.Air,
        imageRes = R.drawable.img_cat_chimney_1797526808473,
        quickIssuesEn = listOf("Low suction", "Motor noisy", "Touch switch issue", "Oil dripping"),
        quickIssuesHi = listOf("सक्शन कम है", "मोटर से आवाज़", "टच पैनल खराब", "तेल टपक रहा है"),
        samplePartsEn = "Blower Motor / Capacitor"
    ),
    GEYSER(
        titleEn = "Geyser",
        titleHi = "गीज़र",
        subtitleEn = "Thermostat, coil & leakage",
        subtitleHi = "थर्मोस्टेट, कॉइल और लीकेज",
        basePrice = PricingConstants.STANDARD_BASE_PRICE,
        serviceCharge = PricingConstants.STANDARD_SERVICE_CHARGE,
        icon = Icons.Rounded.WaterDrop,
        imageRes = R.drawable.img_cat_geyser_1797526812350,
        quickIssuesEn = listOf("No hot water", "Tank leaking", "MCB tripping", "Overheating"),
        quickIssuesHi = listOf("पानी गर्म नहीं", "टैंक से लीक", "MCB ट्रिप हो रही", "ज़्यादा गर्म होना"),
        samplePartsEn = "Heating Element / Thermostat"
    ),
    FRIDGE(
        titleEn = "Fridge",
        titleHi = "फ्रिज",
        subtitleEn = "Cooling, compressor & gas",
        subtitleHi = "कूलिंग, कंप्रेसर और गैस",
        basePrice = PricingConstants.STANDARD_BASE_PRICE,
        serviceCharge = PricingConstants.STANDARD_SERVICE_CHARGE,
        icon = Icons.Rounded.Kitchen,
        imageRes = R.drawable.img_cat_fridge_1797526812921,
        quickIssuesEn = listOf("Not cooling", "Heavy ice buildup", "Water leaking", "Compressor loud"),
        quickIssuesHi = listOf("ठंडा नहीं हो रहा", "ज़्यादा बर्फ जमना", "पानी बाहर आना", "कंप्रेसर आवाज़"),
        samplePartsEn = "Gas Refill / Relay / Thermostat"
    );

    val subtotal: Long get() = basePrice + serviceCharge

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.HI) titleHi else titleEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.HI) subtitleHi else subtitleEn
    fun quickIssues(lang: AppLanguage): List<String> = if (lang == AppLanguage.HI) quickIssuesHi else quickIssuesEn

    companion object {
        fun fromRaw(raw: String?): ApplianceType = when (raw) {
            "WASHING_MACHINE" -> WASHING_MACHINE_SEMI
            "AC" -> SPLIT_AC_SERVICE
            else -> entries.firstOrNull { it.name == raw } ?: WASHING_MACHINE_SEMI
        }
    }
}

enum class BookingStatus {
    BOOKED,
    ASSIGNED,
    ON_THE_WAY,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    fun label(strings: AppStrings): String = when (this) {
        BOOKED -> strings.statusBooked
        ASSIGNED -> strings.statusAssigned
        ON_THE_WAY -> strings.statusOnTheWay
        IN_PROGRESS -> strings.statusInProgress
        COMPLETED -> strings.statusCompleted
        CANCELLED -> strings.statusCancelled
    }

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: BOOKED
    }
}

enum class PaymentStatus {
    PENDING,
    PARTIAL,
    PAID;

    fun label(strings: AppStrings): String = when (this) {
        PENDING -> strings.paymentPending
        PARTIAL -> strings.paymentPartial
        PAID -> strings.paymentPaid
    }

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod {
    UPI,
    CARD,
    NETBANKING,
    PAY_ON_VISIT;

    fun label(strings: AppStrings): String = when (this) {
        UPI -> strings.payUpi
        CARD -> strings.payCard
        NETBANKING -> strings.payNetBanking
        PAY_ON_VISIT -> strings.payOnVisit
    }

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class DayPeriod { MORNING, AFTERNOON, EVENING }

data class TimeSlotOption(
    val slotText: String,
    val shortLabel: String,
    val period: DayPeriod
)

object SlotCatalog {
    val nineToSixSlots: List<TimeSlotOption> = listOf(
        TimeSlotOption("09:00 AM - 10:00 AM", "9–10 AM", DayPeriod.MORNING),
        TimeSlotOption("10:00 AM - 11:00 AM", "10–11 AM", DayPeriod.MORNING),
        TimeSlotOption("11:00 AM - 12:00 PM", "11–12 PM", DayPeriod.MORNING),
        TimeSlotOption("12:00 PM - 01:00 PM", "12–1 PM", DayPeriod.AFTERNOON),
        TimeSlotOption("01:00 PM - 02:00 PM", "1–2 PM", DayPeriod.AFTERNOON),
        TimeSlotOption("02:00 PM - 03:00 PM", "2–3 PM", DayPeriod.AFTERNOON),
        TimeSlotOption("03:00 PM - 04:00 PM", "3–4 PM", DayPeriod.EVENING),
        TimeSlotOption("04:00 PM - 05:00 PM", "4–5 PM", DayPeriod.EVENING),
        TimeSlotOption("05:00 PM - 06:00 PM", "5–6 PM", DayPeriod.EVENING)
    )
}

data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Int = 0,
    val email: String = "",
    val phone: String = "",
    val phoneVerified: Boolean = false,
    val preferredLanguage: String = "EN",
    val savedAddress: String = "",
    val savedLat: Double = 28.6139,
    val savedLng: Double = 77.2090,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class Technician(
    val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val phone: String = "",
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
    val partnerPin: String = "",
    val badgeCode: String = "",
    val approvalStatus: String = TechnicianApprovalStatus.PENDING.name,
    val specialties: List<String> = emptyList(),
    val rating: Double = 4.8,
    val completedJobs: Long = 0L,
    val totalEarnings: Long = 0L,
    val active: Boolean = true,
    val currentLat: Double = 28.6020,
    val currentLng: Double = 77.2150,
    val city: String = "New Delhi",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val approvalEnum: TechnicianApprovalStatus get() = TechnicianApprovalStatus.fromRaw(approvalStatus)
}

data class OfficeWorker(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val accessPin: String = "",
    val isOwner: Boolean = false,
    val active: Boolean = true,
    val createdAtMillis: Long = 0L
)

data class Booking(
    val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerAge: Int = 0,
    val customerEmail: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val customerLandmark: String = "",
    val customerLat: Double = 28.6139,
    val customerLng: Double = 77.2090,
    val applianceType: String = ApplianceType.WASHING_MACHINE_SEMI.name,
    val issueDescription: String = "",
    val scheduledDate: String = "",
    val timeSlot: String = SlotCatalog.nineToSixSlots.first().slotText,
    val status: String = BookingStatus.BOOKED.name,
    val visitCharge: Long = PricingConstants.STANDARD_BASE_PRICE,
    val serviceCharge: Long = PricingConstants.STANDARD_SERVICE_CHARGE,
    val partsCharge: Long = 0L,
    val extraWorkCharge: Long = 0L,
    val gstAmount: Long = 0L,
    val partsNotes: String = "",
    val totalAmount: Long = PricingConstants.STANDARD_SUBTOTAL,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentRef: String = "",
    val warrantyDays: Long = PricingConstants.WARRANTY_DAYS,
    val assignedTechId: String = "",
    val technicianOwnerId: String = "",
    val assignedTechName: String = "",
    val assignedTechPhone: String = "",
    val techLat: Double = 28.5980,
    val techLng: Double = 77.1960,
    val techSelfiePath: String = "",
    val techSelfieCapturedAtMillis: Long = 0L,
    val diagnosedIssue: String = "",
    val estimateItems: List<EstimatePartItem> = emptyList(),
    val estimateStatus: String = EstimateStatus.NONE.name,
    val rating: Long = 0L,
    val reviewText: String = "",
    val reviewTags: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val completedAtMillis: Long? = null
) {
    val applianceEnum: ApplianceType get() = ApplianceType.fromRaw(applianceType)
    val statusEnum: BookingStatus get() = BookingStatus.fromRaw(status)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val estimateStatusEnum: EstimateStatus get() = EstimateStatus.fromRaw(estimateStatus)
    val subtotalAmount: Long get() = visitCharge + serviceCharge + partsCharge + extraWorkCharge
}

data class SupportTicket(
    val id: String = "",
    val senderRole: String = AppRole.CUSTOMER.name,
    val senderUserId: String = "",
    val senderName: String = "",
    val senderPhone: String = "",
    val senderAge: Int = 0,
    val senderEmail: String = "",
    val senderAddress: String = "",
    val senderLat: Double = 28.6139,
    val senderLng: Double = 77.2090,
    val ticketType: String = SupportTicketType.HELP_AI.name,
    val issueText: String = "",
    val aiSummaryForAdmin: String = "",
    val status: String = SupportTicketStatus.OPEN.name,
    val createdAtMillis: Long = 0L
) {
    val senderRoleEnum: AppRole get() = AppRole.fromRaw(senderRole)
    val ticketTypeEnum: SupportTicketType get() = SupportTicketType.fromRaw(ticketType)
    val statusEnum: SupportTicketStatus get() = SupportTicketStatus.fromRaw(status)
}

data class AppNotification(
    val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val bookingId: String = "",
    val titleEn: String = "",
    val titleHi: String = "",
    val bodyEn: String = "",
    val bodyHi: String = "",
    val category: String = "BOOKING_UPDATE",
    val readFlag: Boolean = false,
    val createdAtMillis: Long = 0L
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.HI) titleHi else titleEn
    fun body(lang: AppLanguage): String = if (lang == AppLanguage.HI) bodyHi else bodyEn
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
