package com.example.ai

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ShikorrAiRepo"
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

data class GeneratedSocialPost(
    val headline: String,
    val facebookCaption: String,
    val shortAdCopy: String,
    val hashtags: String,
    val callToAction: String,
    val bestPostTime: String,
)

class ShikorrAiRepository {

    private val brandSystemInstruction = content {
        text(
            "You are the official smart sales & customer-care agent for শিকড় (Shikorr), " +
                "a trusted Bangladesh organic, handicraft, fashion, and multivendor store (https://shikorr.com). " +
                "Key facts: Hotline +880 1736-729708, Location: Radhika, Hablauchcha, Brahmanbaria Sadar. " +
                "Cash on Delivery (COD) available nationwide (3–5 days). 5% discount on advance bKash payment. " +
                "Always reply politely in clear, warm, natural Bengali (mixing concise English terms only where helpful)."
        )
    }

    private fun createReplyModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = brandSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private val primaryReplyModel by lazy {
        createReplyModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackReplyModel by lazy {
        createReplyModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val postSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Catchy short Bengali headline"),
            "facebookCaption" to Schema.string(description = "Complete persuasive Facebook/social post caption in Bengali with bullet points"),
            "shortAdCopy" to Schema.string(description = "Short 2-line ad hook in Bengali"),
            "hashtags" to Schema.string(description = "Space-separated relevant hashtags including #Shikorr"),
            "callToAction" to Schema.string(description = "Clear CTA with phone +880 1736-729708 and https://shikorr.com"),
            "bestPostTime" to Schema.string(description = "Recommended posting time window in Bangladesh"),
        ),
    )

    private fun createPostModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = brandSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = postSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private val primaryPostModel by lazy {
        createPostModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackPostModel by lazy {
        createPostModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
            Log.w(TAG, "Primary AI model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamCustomerReply(
        customerMessage: String,
        tone: String,
        trackingId: String,
        productContext: String,
    ): Flow<String> = flow {
        val prompt = buildString {
            appendLine("একজন কাস্টমার আমাদের নিচের মেসেজ/কমেন্টটি করেছেন:")
            appendLine("\"$customerMessage\"")
            appendLine("উত্তরের ধরন (Tone): $tone")
            if (productContext.isNotBlank()) appendLine("পণ্য/প্রসঙ্গ: $productContext")
            if (trackingId.isNotBlank()) appendLine("ট্র্যাকিং আইডি: $trackingId")
            appendLine("কাস্টমারকে পাঠানোর জন্য সরাসরি, আন্তরিক ও কার্যকর একটি বাংলা রিপ্লাই লিখে দিন (কোনো অতিরিক্ত ভূমিকা ছাড়াই)।")
        }

        val fullText = runWithFallback(primaryReplyModel, fallbackReplyModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("AI returned an empty reply. Please try again.")
        }
    }

    suspend fun generateSocialPost(
        productName: String,
        priceBdt: String,
        offerNote: String,
        category: String,
    ): GeneratedSocialPost {
        val prompt = buildString {
            appendLine("নিচের পণ্যের জন্য ফেসবুক পেজ ও স্টোর মার্কেটিং পোস্ট তৈরি করুন:")
            appendLine("পণ্যের নাম: $productName")
            if (category.isNotBlank()) appendLine("ক্যাটাগরি: $category")
            if (priceBdt.isNotBlank()) appendLine("মূল্য: ৳$priceBdt")
            if (offerNote.isNotBlank()) appendLine("বিশেষ অফার: $offerNote")
            appendLine("ক্যাশ অন ডেলিভারি, ৫% অগ্রিম বিকাশ ছাড় ও ৩–৫ দিনে সারা দেশে ডেলিভারি উল্লেখ করবেন।")
        }

        val jsonString = runWithFallback(primaryPostModel, fallbackPostModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty post payload.")
        }

        val json = JSONObject(jsonString)
        return GeneratedSocialPost(
            headline = json.getString("headline"),
            facebookCaption = json.getString("facebookCaption"),
            shortAdCopy = json.getString("shortAdCopy"),
            hashtags = json.getString("hashtags"),
            callToAction = json.getString("callToAction"),
            bestPostTime = json.getString("bestPostTime"),
        )
    }
}
