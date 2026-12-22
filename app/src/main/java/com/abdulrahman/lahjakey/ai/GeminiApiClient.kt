package com.abdulrahman.lahjakey.ai

import com.abdulrahman.lahjakey.ai.model.GeminiContent
import com.abdulrahman.lahjakey.ai.model.GeminiGenerateRequest
import com.abdulrahman.lahjakey.ai.model.GeminiGenerationConfig
import com.abdulrahman.lahjakey.ai.model.GeminiPart
import com.abdulrahman.lahjakey.ai.model.GeminiSafetySetting
import com.abdulrahman.lahjakey.ai.model.GeminiThinkingConfig
import com.abdulrahman.lahjakey.domain.model.AiErrorType
import com.abdulrahman.lahjakey.domain.model.ConnectionTestResult
import com.abdulrahman.lahjakey.domain.model.ModelPreset
import com.abdulrahman.lahjakey.domain.model.ThinkingLevel
import com.abdulrahman.lahjakey.domain.prompt.PromptPayload
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.encodeToString
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class GeminiApiClient(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        val blockNoneSafetySettings: List<GeminiSafetySetting> = listOf(
            GeminiSafetySetting("HARM_CATEGORY_HARASSMENT", "BLOCK_NONE"),
            GeminiSafetySetting("HARM_CATEGORY_HATE_SPEECH", "BLOCK_NONE"),
            GeminiSafetySetting("HARM_CATEGORY_SEXUALLY_EXPLICIT", "BLOCK_NONE"),
            GeminiSafetySetting("HARM_CATEGORY_DANGEROUS_CONTENT", "BLOCK_NONE")
        )

        fun defaultHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
                .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .writeTimeout(6, TimeUnit.SECONDS)
                .callTimeout(10, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }

        fun buildRequestDto(
            payload: PromptPayload,
            modelId: String,
            thinkingLevel: ThinkingLevel,
            temperature: Double,
            maxOutputTokens: Int,
            includeBlockNoneSafety: Boolean
        ): GeminiGenerateRequest {
            val thinkingConfig = if (modelId.contains("helium", ignoreCase = true)) {
                GeminiThinkingConfig(thinkingLevel = thinkingLevel.apiValue)
            } else {
                null
            }
            return GeminiGenerateRequest(
                systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = payload.systemInstruction))),
                contents = listOf(
                    GeminiContent(
                        role = "user",
                        parts = listOf(GeminiPart(text = payload.userPrompt))
                    )
                ),
                generationConfig = GeminiGenerationConfig(
                    temperature = temperature,
                    maxOutputTokens = maxOutputTokens,
                    responseMimeType = if (payload.expectJsonArray) "application/json" else null,
                    thinkingConfig = thinkingConfig
                ),
                safetySettings = if (includeBlockNoneSafety) blockNoneSafetySettings else null
            )
        }
    }

    suspend fun generateContent(
        apiKey: String,
        modelId: String,
        payload: PromptPayload,
        thinkingLevel: ThinkingLevel = ThinkingLevel.MINIMAL,
        temperature: Double = 0.45,
        maxOutputTokens: Int = 512,
        unfilteredSlangMode: Boolean = true
    ): GeminiApiResult {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return GeminiApiResult.Error(
                type = AiErrorType.MISSING_API_KEY,
                arabicMessage = "أضف مفتاح Gemini API من الإعدادات للتفعيل الكامل.",
                englishMessage = "Add your Gemini API key in Settings to enable full AI conversion."
            )
        }

        val resolvedModel = modelId.trim().ifBlank { ModelPreset.DEFAULT_MODEL_ID }
        val firstAttempt = executeRequest(
            cleanKey = cleanKey,
            modelId = resolvedModel,
            payload = payload,
            thinkingLevel = thinkingLevel,
            temperature = temperature,
            maxOutputTokens = maxOutputTokens,
            includeBlockNoneSafety = unfilteredSlangMode
        )

        // If a custom/newer model endpoint rejects BLOCK_NONE safetySettings, retry once cleanly without them
        if (unfilteredSlangMode &&
            firstAttempt is GeminiApiResult.Error &&
            GeminiResponseParser.isUnsupportedSafetyThresholdError(firstAttempt)
        ) {
            return executeRequest(
                cleanKey = cleanKey,
                modelId = resolvedModel,
                payload = payload,
                thinkingLevel = thinkingLevel,
                temperature = temperature,
                maxOutputTokens = maxOutputTokens,
                includeBlockNoneSafety = false
            )
        }

        return firstAttempt
    }

    private suspend fun executeRequest(
        cleanKey: String,
        modelId: String,
        payload: PromptPayload,
        thinkingLevel: ThinkingLevel,
        temperature: Double,
        maxOutputTokens: Int,
        includeBlockNoneSafety: Boolean
    ): GeminiApiResult {
        val requestDto = buildRequestDto(
            payload = payload,
            modelId = modelId,
            thinkingLevel = thinkingLevel,
            temperature = temperature,
            maxOutputTokens = maxOutputTokens,
            includeBlockNoneSafety = includeBlockNoneSafety
        )
        val requestJson = GeminiResponseParser.json.encodeToString(requestDto)
        val request = Request.Builder()
            .url("$BASE_URL/$modelId:generateContent")
            .addHeader("x-goog-api-key", cleanKey)
            .addHeader("Content-Type", "application/json")
            .post(requestJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val startNanos = System.nanoTime()
        return try {
            val (code, body) = executeCancellable(request)
            val latencyMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            GeminiResponseParser.parseGenerateContent(code, body, latencyMs)
        } catch (t: Throwable) {
            GeminiResponseParser.mapThrowable(t)
        }
    }

    suspend fun testConnection(
        apiKey: String,
        modelId: String,
        thinkingLevel: ThinkingLevel
    ): ConnectionTestResult {
        val resolvedModel = modelId.trim().ifBlank { ModelPreset.DEFAULT_MODEL_ID }
        val probePayload = PromptPayload(
            systemInstruction = "Reply with the single word OK.",
            userPrompt = "Ping",
            expectJsonArray = false
        )
        return when (
            val result = generateContent(
                apiKey = apiKey,
                modelId = resolvedModel,
                payload = probePayload,
                thinkingLevel = thinkingLevel,
                temperature = 0.0,
                maxOutputTokens = 16,
                unfilteredSlangMode = false
            )
        ) {
            is GeminiApiResult.Success -> ConnectionTestResult(
                success = true,
                latencyMs = result.latencyMs,
                modelId = resolvedModel,
                arabicMessage = "تم الاتصال بنجاح عبر $resolvedModel (${result.latencyMs} مللي ثانية)",
                englishMessage = "Connected via $resolvedModel (${result.latencyMs} ms)"
            )
            is GeminiApiResult.Error -> ConnectionTestResult(
                success = false,
                latencyMs = 0L,
                modelId = resolvedModel,
                arabicMessage = result.arabicMessage,
                englishMessage = result.englishMessage,
                errorType = result.type
            )
        }
    }

    private suspend fun executeCancellable(request: Request): Pair<Int, String> =
        suspendCancellableCoroutine { continuation ->
            val call = httpClient.newCall(request)
            continuation.invokeOnCancellation {
                call.cancel()
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(e)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        val bodyString = res.body?.string().orEmpty()
                        if (continuation.isActive) {
                            continuation.resume(res.code to bodyString)
                        }
                    }
                }
            })
        }
}
