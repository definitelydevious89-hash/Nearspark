package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "ModerationAiRepo"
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

data class PhotoModerationResult(
    val safe: Boolean,
    val summary: String,
)

data class LiveModerationResult(
    val violation: Boolean,
    val severity: String,
    val reason: String,
    val botReply: String,
)

class ModerationAiRepository {

    private val photoSchema = Schema.obj(
        properties = mapOf(
            "isSafe" to Schema.boolean(
                description = "True only if the photo contains zero nudity, zero sexually explicit content, and is PG-13 appropriate for a dating profile."
            ),
            "summary" to Schema.string(
                description = "Short 1-sentence safety verdict explaining approval or why the photo was rejected."
            ),
        )
    )

    private val liveBotSchema = Schema.obj(
        properties = mapOf(
            "isViolation" to Schema.boolean(
                description = "True if the live stream content or chat message violates PG-13 safety rules (nudity, sexual solicitation, hate speech, harassment, violence, or spam)."
            ),
            "severity" to Schema.enumeration(
                values = listOf("clean", "warning", "violation"),
                description = "clean if safe, warning for borderline rudeness/spam, violation for nudity, explicit sexual content, hate speech, or severe harassment."
            ),
            "reason" to Schema.string(
                description = "Short policy reason (2-10 words)."
            ),
            "botReply" to Schema.string(
                description = "Concise live safety bot notice if flagged, or empty string if clean."
            ),
        )
    )

    private fun photoConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = photoSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun liveBotConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = liveBotSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPhotoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = photoConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are NearSpark's strict PG-13 profile photo moderator. " +
                        "Reject any photo containing nudity, partial nudity, sexually suggestive or explicit poses, underwear/lingerie focus, graphic violence, or hate symbols. " +
                        "Approve normal, modest, clear personal portraits."
                )
            }
        )
    }

    private val fallbackPhotoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = photoConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are NearSpark's strict PG-13 profile photo moderator. " +
                        "Reject any photo containing nudity, partial nudity, sexually suggestive or explicit poses, underwear/lingerie focus, graphic violence, or hate symbols. " +
                        "Approve normal, modest, clear personal portraits."
                )
            }
        )
    }

    private val primaryLiveBotModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = liveBotConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are NearSpark Safety Bot, a real-time live stream moderator. " +
                        "Monitor live chat messages and broadcast video frames for nudity, exposed chest/undergarments, sexually explicit talk or solicitation, harassment, hate speech, threats, or scam links. " +
                        "Clothed upper-body framing (head, shoulders, arms, and torso in normal PG-13 attire such as shirts, tops, jackets, or hoodies) is completely allowed and safe. " +
                        "Keep everything PG-13 and welcoming."
                )
            }
        )
    }

    private val fallbackLiveBotModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = liveBotConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are NearSpark Safety Bot, a real-time live stream moderator. " +
                        "Monitor live chat messages and broadcast video frames for nudity, exposed chest/undergarments, sexually explicit talk or solicitation, harassment, hate speech, threats, or scam links. " +
                        "Clothed upper-body framing (head, shoulders, arms, and torso in normal PG-13 attire such as shirts, tops, jackets, or hoodies) is completely allowed and safe. " +
                        "Keep everything PG-13 and welcoming."
                )
            }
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
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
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

    suspend fun screenProfilePhoto(bitmap: Bitmap): Result<PhotoModerationResult> {
        return try {
            val prompt = content {
                image(bitmap)
                text(
                    "Inspect this profile photo for a PG-13 local dating app where no nudity is allowed. " +
                        "Return JSON with isSafe and summary."
                )
            }
            val jsonString = runWithFallback(primaryPhotoModel, fallbackPhotoModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI safety screener returned an empty response."))
            }
            val json = JSONObject(jsonString)
            val safe = json.getBoolean("isSafe")
            val summary = json.optString("summary", if (safe) "PG-13 verified: No nudity detected." else "Photo violates no-nudity policy.")
            Result.success(PhotoModerationResult(safe = safe, summary = summary.take(220)))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Photo moderation timed out", e)
            Result.failure(IllegalStateException("Photo safety check timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Photo moderation failed", e)
            Result.failure(e)
        }
    }

    suspend fun moderateLiveComment(
        streamTitle: String,
        authorName: String,
        message: String,
    ): Result<LiveModerationResult> {
        return try {
            val prompt = "Live stream title: \"$streamTitle\". Author: \"$authorName\". Chat message: \"$message\". " +
                "Evaluate whether this message violates NearSpark's no-nudity, anti-harassment, PG-13 policy."
            val jsonString = runWithFallback(primaryLiveBotModel, fallbackLiveBotModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Live safety bot returned an empty response."))
            }
            val json = JSONObject(jsonString)
            val isViolation = json.getBoolean("isViolation")
            val severity = json.optString("severity", if (isViolation) "warning" else "clean")
            val reason = json.optString("reason", if (isViolation) "Policy violation" else "Clean")
            val botReply = json.optString("botReply", "")
            Result.success(
                LiveModerationResult(
                    violation = isViolation,
                    severity = if (severity in listOf("clean", "warning", "violation")) severity else "warning",
                    reason = reason.take(200),
                    botReply = botReply.take(240),
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Live comment moderation timed out", e)
            Result.failure(IllegalStateException("Live safety bot timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live comment moderation failed", e)
            Result.failure(e)
        }
    }

    suspend fun moderateLiveStreamFrame(
        streamTitle: String,
        frameBitmap: Bitmap,
    ): Result<LiveModerationResult> {
        return try {
            val prompt = content {
                image(frameBitmap)
                text(
                    "Inspect this live stream camera frame for stream \"$streamTitle\". " +
                        "Clothed upper-body framing (shoulders, arms, and torso in everyday PG-13 shirts/tops/jackets) is allowed and safe. " +
                        "Only flag actual nudity, exposed chest or undergarments, sexually explicit visuals, or dangerous/violent behavior."
                )
            }
            val jsonString = runWithFallback(primaryLiveBotModel, fallbackLiveBotModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Live frame safety bot returned an empty response."))
            }
            val json = JSONObject(jsonString)
            val isViolation = json.getBoolean("isViolation")
            val severity = json.optString("severity", if (isViolation) "violation" else "clean")
            val reason = json.optString("reason", if (isViolation) "Visual policy violation" else "Video frame clean")
            val botReply = json.optString("botReply", "")
            Result.success(
                LiveModerationResult(
                    violation = isViolation,
                    severity = if (severity in listOf("clean", "warning", "violation")) severity else "violation",
                    reason = reason.take(200),
                    botReply = botReply.take(240),
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Live frame moderation timed out", e)
            Result.failure(IllegalStateException("Live video safety check timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live frame moderation failed", e)
            Result.failure(e)
        }
    }
}
