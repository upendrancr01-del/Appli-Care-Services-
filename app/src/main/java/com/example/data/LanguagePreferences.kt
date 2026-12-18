package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import com.example.model.AppRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "applicare_prefs")

data class UserSession(
    val isLoggedIn: Boolean = false,
    val isGuest: Boolean = false,
    val portalRole: AppRole = AppRole.CUSTOMER,
    val userId: String = "",
    val phone: String = "",
    val displayName: String = "",
    val age: Int = 0,
    val email: String = "",
    val technicianId: String = "",
    val isOwnerAdmin: Boolean = false
)

class LanguagePreferences(private val context: Context) {
    private val langKey = stringPreferencesKey("preferred_language")
    private val loggedInKey = booleanPreferencesKey("session_logged_in")
    private val guestKey = booleanPreferencesKey("session_is_guest")
    private val portalRoleKey = stringPreferencesKey("session_portal_role")
    private val userIdKey = stringPreferencesKey("session_user_id")
    private val phoneKey = stringPreferencesKey("session_phone")
    private val nameKey = stringPreferencesKey("session_display_name")
    private val ageKey = intPreferencesKey("session_age")
    private val emailKey = stringPreferencesKey("session_email")
    private val techIdKey = stringPreferencesKey("session_technician_id")
    private val ownerAdminKey = booleanPreferencesKey("session_is_owner_admin")

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[langKey])
    }

    val sessionFlow: Flow<UserSession> = context.dataStore.data.map { prefs ->
        UserSession(
            isLoggedIn = prefs[loggedInKey] ?: false,
            isGuest = prefs[guestKey] ?: false,
            portalRole = AppRole.fromRaw(prefs[portalRoleKey]),
            userId = prefs[userIdKey] ?: "",
            phone = prefs[phoneKey] ?: "",
            displayName = prefs[nameKey] ?: "",
            age = prefs[ageKey] ?: 0,
            email = prefs[emailKey] ?: "",
            technicianId = prefs[techIdKey] ?: "",
            isOwnerAdmin = prefs[ownerAdminKey] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[langKey] = language.code
        }
    }

    suspend fun signInCustomerWithPhone(
        phone: String,
        displayName: String,
        email: String = ""
    ) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        val cleanName = displayName.trim().ifBlank { "Customer" }.take(80)
        val cleanEmail = email.trim().take(120)
        context.dataStore.edit { prefs ->
            prefs[loggedInKey] = true
            prefs[guestKey] = false
            prefs[portalRoleKey] = AppRole.CUSTOMER.name
            prefs[userIdKey] = "phone_$cleanPhone"
            prefs[phoneKey] = cleanPhone
            prefs[nameKey] = cleanName
            prefs[ageKey] = 0
            prefs[emailKey] = cleanEmail
            prefs[techIdKey] = ""
            prefs[ownerAdminKey] = false
        }
    }

    suspend fun continueCustomerAsGuest() {
        context.dataStore.edit { prefs ->
            prefs[loggedInKey] = true
            prefs[guestKey] = true
            prefs[portalRoleKey] = AppRole.CUSTOMER.name
            prefs[userIdKey] = "guest_local"
            prefs[phoneKey] = ""
            prefs[nameKey] = "Guest Customer"
            prefs[ageKey] = 0
            prefs[emailKey] = ""
            prefs[techIdKey] = ""
            prefs[ownerAdminKey] = false
        }
    }

    suspend fun signInAsTechnician(technicianId: String, phone: String, displayName: String) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        context.dataStore.edit { prefs ->
            prefs[loggedInKey] = true
            prefs[guestKey] = false
            prefs[portalRoleKey] = AppRole.TECHNICIAN.name
            prefs[userIdKey] = "tech_$technicianId"
            prefs[phoneKey] = cleanPhone
            prefs[nameKey] = displayName
            prefs[ageKey] = 0
            prefs[emailKey] = ""
            prefs[techIdKey] = technicianId
            prefs[ownerAdminKey] = false
        }
    }

    suspend fun signInAsAdminOrStaff(staffId: String, phone: String, displayName: String, isOwner: Boolean) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        context.dataStore.edit { prefs ->
            prefs[loggedInKey] = true
            prefs[guestKey] = false
            prefs[portalRoleKey] = AppRole.ADMIN.name
            prefs[userIdKey] = "admin_$staffId"
            prefs[phoneKey] = cleanPhone
            prefs[nameKey] = displayName
            prefs[ageKey] = 0
            prefs[emailKey] = ""
            prefs[techIdKey] = ""
            prefs[ownerAdminKey] = isOwner
        }
    }

    suspend fun updateSessionPhone(phone: String) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone.length == 10) {
            context.dataStore.edit { prefs ->
                prefs[phoneKey] = cleanPhone
                prefs[guestKey] = false
            }
        }
    }

    suspend fun updateCustomerSessionDetails(displayName: String, email: String) {
        context.dataStore.edit { prefs ->
            if (displayName.isNotBlank()) prefs[nameKey] = displayName.trim().take(80)
            if (email.isNotBlank()) prefs[emailKey] = email.trim().take(120)
        }
    }

    suspend fun signOut() {
        context.dataStore.edit { prefs ->
            prefs[loggedInKey] = false
            prefs[guestKey] = false
            prefs[portalRoleKey] = AppRole.CUSTOMER.name
            prefs[userIdKey] = ""
            prefs[phoneKey] = ""
            prefs[nameKey] = ""
            prefs[ageKey] = 0
            prefs[emailKey] = ""
            prefs[techIdKey] = ""
            prefs[ownerAdminKey] = false
        }
    }
}
