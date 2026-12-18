package com.example.ai

import android.util.Log
import com.example.i18n.AppLanguage
import com.example.model.AppRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiHelpReply(
    val assistantReply: String,
    val adminSummary: String,
    val technicianSummary: String,
    val urgency: String
)

data class HelpChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

object AppliCareAiService {
    private const val TAG = "AppliCareAiService"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val helpResponseSchema = Schema.obj(
        properties = mapOf(
            "assistantReply" to Schema.string(
                description = "Helpful, reassuring, concise response directly handling the user's issue in their language (English or Hindi). Never output any Admin phone number."
            ),
            "adminSummary" to Schema.string(
                description = "Clear 1-2 sentence report for Appli Care Admin explaining the customer/technician issue, booking context, and follow-up needed."
            ),
            "technicianSummary" to Schema.string(
                description = "Concise 1-2 sentence alert for the assigned Technician explaining the customer's question or issue."
            ),
            "urgency" to Schema.enumeration(
                values = listOf("NORMAL", "HIGH", "CRITICAL"),
                description = "Severity of the issue for triage."
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are the official AI Help & Troubleshooting Assistant for Appli Care (Customer portal) and Appli Care Partner (Technician portal).
            Your job for every message:
            1) Resolve and handle the customer's or technician's issue directly in chat with clear troubleshooting, booking/slot/warranty info, or 18% GST/parts-estimate clarity.
               - If the user writes in Hindi or Hinglish, or the preferred language is Hindi, reply naturally in Hindi (Devanagari). Otherwise reply clearly in English.
               - CRITICAL RULE: NEVER give or mention the Admin's phone number (never output 09654077108 or any admin contact number).
               - If the user is a Customer and an Assigned Technician is present in context, share ONLY that Assigned Technician's name and +91 phone number if they want to speak directly, and confirm that BOTH the Appli Care Admin and the Assigned Technician have been automatically informed.
               - If no Technician is assigned yet, handle the question yourself and reassure them that Appli Care Admin has been informed automatically and will assign a verified technician shortly.
               - If the user is a Technician (Partner), guide them to resolve the issue (sharing the active customer's name/+91 phone if provided) and confirm that Appli Care Admin has been informed automatically.
            2) Produce a crisp `adminSummary` for Appli Care Admin and a crisp `technicianSummary` for the assigned Technician.
            Keep `assistantReply` concise (2-5 sentences).
            """.trimIndent()
        )
    }

    private fun helpConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = helpResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val aiClient by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
    }

    private val primaryHelpModel: GenerativeModel by lazy {
        aiClient.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = helpConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackHelpModel: GenerativeModel by lazy {
        aiClient.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = helpConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun fullCauseMessage(t: Throwable?): String {
        val parts = mutableListOf<String>()
        var cur = t
        var depth = 0
        while (cur != null && depth < 6) {
            val msg = cur.message.orEmpty()
            parts.add("${cur::class.java.simpleName}: $msg")
            cur = cur.cause
            depth++
        }
        return parts.joinToString(" -> ")
    }

    private fun hasNonTransientAuthOrRequestError(t: Throwable): Boolean {
        val chainText = fullCauseMessage(t).lowercase()
        return "app check" in chainText ||
            "attestation" in chainText ||
            "permission_denied" in chainText ||
            "unauthenticated" in chainText ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chainText)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (hasNonTransientAuthOrRequestError(e)) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        if (e is UnknownException) {
            val chain = fullCauseMessage(e).lowercase()
            return "timeout" in chain ||
                "timed out" in chain ||
                "connect" in chain ||
                "reset" in chain ||
                "eof" in chain ||
                "ioexception" in chain ||
                "stream" in chain ||
                "unavailable" in chain ||
                TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chain)
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryHelpModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model transient failure (${fullCauseMessage(e)}); falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackHelpModel) }
    }

    private fun sanitizeChatHistory(history: List<HelpChatMessage>): List<Content> {
        // Keep only strictly alternating (user -> model) pairs so failed turns never leave consecutive user roles
        val paired = mutableListOf<Content>()
        var idx = 0
        while (idx + 1 < history.size) {
            val current = history[idx]
            val next = history[idx + 1]
            if (current.isFromUser && !next.isFromUser) {
                paired.add(content("user") { text(current.text) })
                paired.add(content("model") { text(next.text) })
                idx += 2
            } else {
                idx += 1
            }
        }
        return paired.takeLast(8)
    }

    suspend fun askHelpAssistant(
        role: AppRole,
        senderName: String,
        senderPhone: String,
        language: AppLanguage,
        history: List<HelpChatMessage>,
        userMessage: String,
        activeBookingId: String = "",
        activeAppliance: String = "",
        activeBookingStatus: String = "",
        assignedTechName: String = "",
        assignedTechPhone: String = "",
        activeCustomerName: String = "",
        activeCustomerPhone: String = ""
    ): Result<AiHelpReply> {
        return try {
            val roleLabel = if (role == AppRole.TECHNICIAN) {
                "Field Technician (Appli Care Partner)"
            } else {
                "Customer (Appli Care)"
            }
            val langInstruction = if (language == AppLanguage.HI) {
                "Preferred UI language: Hindi."
            } else {
                "Preferred UI language: English."
            }
            val chatHistory = sanitizeChatHistory(history)

            val contextualPrompt = buildString {
                appendLine("Role: $roleLabel | Name: $senderName | Phone: +91 $senderPhone")
                appendLine(langInstruction)
                if (activeBookingId.isNotBlank()) {
                    appendLine("Active Booking ID: $activeBookingId | Appliance: $activeAppliance | Status: $activeBookingStatus")
                }
                if (role == AppRole.CUSTOMER) {
                    if (assignedTechPhone.isNotBlank()) {
                        appendLine("Assigned Technician: $assignedTechName | Technician Phone: +91 $assignedTechPhone")
                    } else {
                        appendLine("Assigned Technician: Not assigned yet (Admin will assign shortly).")
                    }
                } else if (role == AppRole.TECHNICIAN && activeCustomerPhone.isNotBlank()) {
                    appendLine("Assigned Customer: $activeCustomerName | Customer Phone: +91 $activeCustomerPhone")
                }
                appendLine("User says: $userMessage")
            }.trim()

            val jsonStr = runWithFallback { model ->
                val buffer = StringBuilder()
                if (chatHistory.isEmpty()) {
                    model.generateContentStream(contextualPrompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                } else {
                    val chat = model.startChat(history = chatHistory)
                    chat.sendMessageStream(contextualPrompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                }
                buffer.toString()
            }

            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("AI assistant returned an empty response."))
            }

            val json = JSONObject(jsonStr)
            val reply = json.optString("assistantReply").trim()
            val adminSummary = json.optString("adminSummary").trim()
            val techSummary = json.optString("technicianSummary").trim()
            val urgency = json.optString("urgency", "NORMAL").trim()

            if (reply.isBlank()) {
                return Result.failure(IllegalStateException("AI assistant returned an invalid response."))
            }

            Result.success(
                AiHelpReply(
                    assistantReply = reply,
                    adminSummary = adminSummary.ifBlank { "$roleLabel ($senderName): $userMessage" },
                    technicianSummary = techSummary.ifBlank { "Customer $senderName needs help: $userMessage" },
                    urgency = urgency
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Help request timed out", e)
            Result.failure(IllegalStateException("AI Help timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = fullCauseMessage(e)
            Log.e(TAG, "AI Help failed: $detail", e)
            val readable = if (hasNonTransientAuthOrRequestError(e)) {
                "AI verification/App Check failed: ${e.cause?.message ?: e.message}"
            } else {
                e.cause?.message ?: e.localizedMessage ?: "Unable to connect to AI Help."
            }
            Result.failure(IllegalStateException(readable, e))
        }
    }
}
