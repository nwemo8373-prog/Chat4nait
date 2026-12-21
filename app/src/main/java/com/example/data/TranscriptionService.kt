package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import java.io.File

private const val TRANSCRIBE_TAG = "TranscriptionService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class TranscriptionResult(
    val text: String,
    val detectedLanguage: String,
)

/**
 * Real multimodal voice transcription using Firebase AI Logic (no API key required).
 * Primary model: gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient availability errors.
 */
class TranscriptionService(private val context: Context) {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a precise audio transcription engine for VERA NEGM. " +
                        "Transcribe the spoken audio faithfully in its original language " +
                        "(Arabic including Egyptian dialect, or English). " +
                        "Output ONLY in this exact two-line format:\n" +
                        "LANG: <ar-EG | ar | en | auto>\n" +
                        "TEXT: <exact transcript>"
                )
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TRANSCRIBE_TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TRANSCRIBE_TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun transcribeAudioFile(filePath: String): Result<TranscriptionResult> {
        if (!FirebaseSafe.isFirebaseAvailable(context)) {
            return Result.failure(
                IllegalStateException("خدمة التفريغ الصوتي تتطلب إعداد Firebase AI Logic (أضف google-services.json).")
            )
        }
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            return Result.failure(
                IllegalArgumentException("لم يتم العثور على ملف صوتي محلي للتفريغ. سجّل رسالة صوتية جديدة ثم أعد المحاولة.")
            )
        }
        if (file.length() > MAX_INLINE_AUDIO_BYTES) {
            return Result.failure(
                IllegalArgumentException("حجم التسجيل الصوتي كبير جداً للتفريغ المباشر (الحد الأقصى 18MB).")
            )
        }
        return try {
            val audioBytes = file.readBytes()
            val mime = when (file.extension.lowercase()) {
                "mp3" -> "audio/mp3"
                "wav" -> "audio/wav"
                "ogg" -> "audio/ogg"
                else -> "audio/mp4"
            }
            val prompt = content {
                inlineData(audioBytes, mime)
                text("Transcribe this voice message accurately. Support Arabic (including Egyptian dialect) and English.")
            }
            val raw = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString().trim()
            }
            if (raw.isBlank()) {
                return Result.failure(IllegalStateException("لم يُعد نموذج التفريغ نصاً. حاول مرة أخرى."))
            }
            val langLine = raw.lines().firstOrNull { it.startsWith("LANG:", ignoreCase = true) }
            val textLine = raw.substringAfter("TEXT:", missingDelimiterValue = raw).trim()
            val lang = langLine?.substringAfter(":")?.trim().orEmpty().ifBlank { "auto" }
            Result.success(TranscriptionResult(text = textLine, detectedLanguage = lang))
        } catch (e: TimeoutCancellationException) {
            Log.e(TRANSCRIBE_TAG, "Transcription timed out after fallback", e)
            Result.failure(Exception("انتهت مهلة التفريغ الصوتي. يرجى المحاولة مرة أخرى."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TRANSCRIBE_TAG, "Transcription failed", e)
            Result.failure(Exception(e.localizedMessage ?: "تعذر تفريغ الرسالة الصوتية."))
        }
    }
}
