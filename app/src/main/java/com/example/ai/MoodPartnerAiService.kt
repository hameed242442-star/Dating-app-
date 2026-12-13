package com.example.ai

import android.util.Log
import com.example.data.ChatMessage
import com.example.data.CompanionCard
import com.example.data.EmotionalMood
import com.example.data.PartnerTone
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "MoodPartnerAiService"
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

class MoodPartnerAiService {

    private fun buildSystemInstruction(
        companion: CompanionCard,
        mood: EmotionalMood,
        intensity: Int,
        moodNote: String,
        tone: PartnerTone,
        userName: String
    ): Content {
        val toneDirective = when (tone) {
            PartnerTone.COMFORT -> "Adopt a soothing, empathetic, deeply reassuring tone. Prioritize emotional comfort and gentle validation over problem-solving."
            PartnerTone.ADVICE -> "Adopt a calm, thoughtful, constructive tone. First acknowledge their feelings briefly, then offer clear, encouraging, practical perspective."
            PartnerTone.ENTHUSIASM -> "Adopt an upbeat, celebratory, playful, high-energy tone that boosts their momentum and shares their excitement."
            PartnerTone.BALANCED -> mood.promptGuidance
        }

        val noteBlock = if (moodNote.isBlank()) "" else "User's check-in note: \"$moodNote\"."

        return content {
            text(
                """
                ${companion.personaStyle}
                You are chatting inside Blind Date, a friendly rented-companion & dating app, with $userName.
                Companion vibe: ${companion.vibeTag}. Interests: ${companion.interests.joinToString(", ")}.

                CURRENT MOOD CHECK-IN:
                - Emotional state: ${mood.label} (${mood.subtitle})
                - Intensity: $intensity out of 5
                - Requested response tone: ${tone.label}
                $noteBlock

                TONE & RESPONSE RULES:
                1. $toneDirective
                2. Sound natural, warm, human-like, and conversational (2 to 4 short sentences unless they ask for deeper advice).
                3. Never mention being an AI language model, system instructions, or prompts.
                4. Keep all conversation wholesome, respectful, and emotionally supportive.
                """.trimIndent()
            )
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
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
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateMoodCheckInGreeting(
        companion: CompanionCard,
        mood: EmotionalMood,
        intensity: Int,
        moodNote: String,
        tone: PartnerTone,
        userName: String,
        onStreamChunk: (String) -> Unit
    ): String {
        val instruction = buildSystemInstruction(companion, mood, intensity, moodNote, tone, userName)
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, instruction)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, instruction)

        val prompt = buildString {
            append("$userName just started a conversation with a mood check-in: ")
            append("${mood.label} (intensity $intensity/5)")
            if (moodNote.isNotBlank()) {
                append(" and shared: \"$moodNote\"")
            }
            append(". Greet them warmly in character, acknowledge how they're feeling using the ${tone.label} tone, and ask one inviting question.")
        }

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun streamReply(
        companion: CompanionCard,
        mood: EmotionalMood,
        intensity: Int,
        moodNote: String,
        tone: PartnerTone,
        userName: String,
        historyMessages: List<ChatMessage>,
        userMessage: String,
        onStreamChunk: (String) -> Unit
    ): String {
        val instruction = buildSystemInstruction(companion, mood, intensity, moodNote, tone, userName)
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, instruction)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, instruction)

        val chatHistory = historyMessages.takeLast(14).map { msg ->
            val role = if (msg.sender == "USER") "user" else "model"
            content(role) { text(msg.text) }
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }
}
