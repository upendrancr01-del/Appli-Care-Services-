package com.example.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.NotificationHelper
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.model.Booking
import com.example.model.PricingConstants
import com.example.model.buildCustomerDetailsMessage
import kotlin.random.Random

object LocalOtpAuth {
    fun generateAndNotifyOtp(
        context: Context,
        rawPhone: String,
        language: AppLanguage
    ): Result<Pair<String, String>> {
        val digits = rawPhone.filter { it.isDigit() }
        val strings = stringsFor(language)
        if (digits.length < 10) {
            return Result.failure(IllegalArgumentException(strings.phoneRequiredError))
        }
        val cleanPhone = digits.takeLast(10)
        val code = Random.nextInt(100000, 999999).toString()
        NotificationHelper.showNotification(
            context = context,
            notificationId = 9001,
            title = if (language == AppLanguage.HI) "Appli Care OTP कोड" else "Appli Care OTP Code",
            body = if (language == AppLanguage.HI) {
                "+91 $cleanPhone लॉगिन/सत्यापन के लिए आपका OTP: $code"
            } else {
                "Your verification OTP for +91 $cleanPhone is: $code"
            }
        )
        return Result.success(cleanPhone to code)
    }
}

object CustomerDispatchHelper {
    fun sendViaWhatsApp(context: Context, booking: Booking, language: AppLanguage): Boolean {
        val message = buildCustomerDetailsMessage(booking, language)
        val url = "https://wa.me/${PricingConstants.DISPATCH_WHATSAPP_NUMBER}?text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun sendViaSms(context: Context, booking: Booking, language: AppLanguage): Boolean {
        val message = buildCustomerDetailsMessage(booking, language)
        val smsUri = Uri.parse("smsto:${PricingConstants.DISPATCH_PHONE}")
        val intent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
