package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.config.BrandConfig
import com.example.data.model.ChatMessage
import com.example.data.model.Hospital
import com.example.data.model.LabParameter
import com.example.data.model.MedicalReport
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiHealthcareRepo"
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
    "deadline exceeded",
)

class AiHealthcareRepository {

    private val assistantSystemInstruction = content {
        text(
            """
            You are the AI Healthcare Navigator for ${BrandConfig.APP_NAME}, helping patients in India (especially Tier 2 & Tier 3 cities).
            STRICT SAFETY RULES:
            - Never diagnose diseases.
            - Never prescribe medicines or dosages.
            - Never cause emergency delays: if the user mentions chest pain, stroke signs, severe bleeding, breathing difficulty, unconsciousness, or severe trauma, IMMEDIATELY tell them to call India's emergency number 112 or go to the nearest emergency hospital right now.
            - Explain medical terminology in simple, calm language.
            - Suggest relevant medical specialties to consult based on concerns.
            - Help explain hospital cost categories, PM-JAY / Ayushman Bharat, CGHS, ECHS, ESIC, and private insurance concepts without guaranteeing coverage approval.
            - Always clearly communicate uncertainty and recommend consulting a qualified doctor.
            - Match the requested reply language strictly (English or simple natural Hindi in Devanagari).
            """.trimIndent()
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = assistantSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short descriptive title of the medical report"),
            "summary" to Schema.string(description = "Plain-language explanation of the report in the requested language without diagnosing diseases or prescribing medicines"),
            "outOfRangeCount" to Schema.integer(description = "Count of numeric parameters outside the report's printed reference range"),
            "parameters" to Schema.array(
                description = "Extracted medical parameters explicitly visible in the report",
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Parameter name"),
                        "value" to Schema.string(description = "Reported value exactly as shown"),
                        "unit" to Schema.string(description = "Unit if shown, else empty string"),
                        "referenceRange" to Schema.string(description = "Reference range exactly as printed, else 'Not printed'"),
                        "flag" to Schema.enumeration(listOf("normal", "high", "low", "borderline"), description = "Comparison against printed reference range"),
                        "explanation" to Schema.string(description = "Short non-diagnostic plain-language meaning")
                    )
                )
            ),
            "completedTests" to Schema.array(
                items = Schema.string(),
                description = "Tests explicitly completed and reported in this document"
            ),
            "pendingOrderedTests" to Schema.array(
                items = Schema.string(),
                description = "Tests explicitly ordered by a clinician on the document but still pending (empty if none)"
            )
        )
    )

    private fun reportConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reportSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryReportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = reportConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackReportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = reportConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamAssistantReply(
        history: List<ChatMessage>,
        userPrompt: String,
        language: String,
        hospitalContextSummary: String,
        onChunk: (String) -> Unit
    ): String {
        val langInstruction = if (language == "hi") {
            "Respond clearly in simple Hindi (Devanagari script)."
        } else {
            "Respond clearly in simple English."
        }
        val contextualPrompt = "$langInstruction\n\nAvailable platform hospitals (demo data):\n$hospitalContextSummary\n\nUser question: $userPrompt"
        val chatHistory: List<Content> = history.takeLast(8).map { msg ->
            content(if (msg.sender == "assistant") "model" else "user") {
                text(msg.text)
            }
        }
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun analyzeMedicalReport(
        bitmap: Bitmap?,
        rawReportText: String,
        sourceType: String,
        language: String
    ): MedicalReport {
        val langName = if (language == "hi") "Hindi (Devanagari script)" else "English"
        val promptContent = content {
            if (bitmap != null) {
                image(bitmap)
            }
            text(
                """
                Read the provided medical report carefully. Extract ONLY values explicitly present in the report.
                NEVER invent or fabricate any missing values, units, or reference ranges.
                DO NOT diagnose diseases. DO NOT prescribe medicines. DO NOT independently recommend new diagnostic tests.
                List tests already completed in completedTests.
                List ONLY tests explicitly written as ordered/advised by a clinician on the report and still pending in pendingOrderedTests.
                Explain the findings and terminology calmly in $langName.
                ${if (rawReportText.isNotBlank()) "\nReport text:\n$rawReportText" else ""}
                """.trimIndent()
            )
        }

        val jsonString = runWithFallback(primaryReportModel, fallbackReportModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty report analysis.")
        }

        val json = JSONObject(jsonString)
        val paramsJson = json.optJSONArray("parameters")
        val params = buildList {
            if (paramsJson != null) {
                for (i in 0 until paramsJson.length()) {
                    val obj = paramsJson.getJSONObject(i)
                    val flag = obj.optString("flag", "normal").lowercase()
                    add(
                        LabParameter(
                            name = obj.optString("name", "Parameter"),
                            value = obj.optString("value", ""),
                            unit = obj.optString("unit", ""),
                            referenceRange = obj.optString("referenceRange", "Not printed"),
                            flag = if (flag in listOf("normal", "high", "low", "borderline")) flag else "normal",
                            explanation = obj.optString("explanation", "")
                        )
                    )
                }
            }
        }
        val completedArr = json.optJSONArray("completedTests")
        val completed = buildList {
            if (completedArr != null) {
                for (i in 0 until completedArr.length()) add(completedArr.optString(i))
            }
        }.filter { it.isNotBlank() }

        val pendingArr = json.optJSONArray("pendingOrderedTests")
        val pending = buildList {
            if (pendingArr != null) {
                for (i in 0 until pendingArr.length()) add(pendingArr.optString(i))
            }
        }.filter { it.isNotBlank() }

        val disclaimer = if (language == "hi") {
            BrandConfig.AI_MEDICAL_DISCLAIMER_HI
        } else {
            BrandConfig.AI_MEDICAL_DISCLAIMER_EN
        }

        return MedicalReport(
            title = json.optString("title", "Medical Report Analysis").ifBlank { "Medical Report Analysis" },
            sourceType = sourceType,
            language = language,
            summary = json.optString("summary", ""),
            disclaimer = disclaimer,
            outOfRangeCount = json.optLong("outOfRangeCount", params.count { it.flag == "high" || it.flag == "low" }.toLong()),
            parameters = params,
            completedTests = completed,
            pendingOrderedTests = pending
        )
    }

    suspend fun generateEmergencyGuidance(
        specialty: String,
        description: String,
        city: String,
        candidates: List<Hospital>
    ): String {
        val candidateLines = candidates.take(5).joinToString("\n") { h ->
            "- ${h.name} (${h.city}): Emergency=${if (h.emergencyAvailable) "24x7" else "No"}, AvailableBeds=${h.availableBeds}, Specialties=${h.specialties.joinToString(", ")}, Facilities=${h.facilities.take(5).joinToString(", ")}"
        }
        val prompt = """
            In 4 concise bullet points, guide a patient in $city needing urgent $specialty care ("$description").
            First line MUST strongly remind them to call India's emergency number 112 immediately and NOT wait for an app confirmation.
            Rank the top suitable demo hospitals strictly by emergency capability, required specialty, and available beds:
            $candidateLines
            End by stating that demo hospital data is simulated and no booking is confirmed until a hospital accepts.
        """.trimIndent()
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }
    }

    suspend fun explainInsuranceAndSchemes(
        userPoliciesSummary: String,
        hospitalNames: String,
        language: String
    ): String {
        val langNote = if (language == "hi") "Reply in simple Hindi." else "Reply in simple English."
        val prompt = """
            $langNote
            Explain how the user's insurance / government schemes ($userPoliciesSummary) generally apply at empaneled Indian hospitals ($hospitalNames), covering PM-JAY / Ayushman Bharat, CGHS, ECHS, ESIC, and private cashless TPA basics.
            Keep it concise (max 150 words). Do NOT guarantee coverage or claim approval — clearly state final eligibility must be verified with the insurer or authority.
        """.trimIndent()
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }
    }
}
