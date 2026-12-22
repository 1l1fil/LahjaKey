package com.abdulrahman.lahjakey.ai

import com.abdulrahman.lahjakey.ai.model.GeminiGenerateResponse
import com.abdulrahman.lahjakey.domain.model.AiErrorType
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed interface GeminiApiResult {
    data class Success(
        val text: String,
        val latencyMs: Long,
        val approxTokens: Int
    ) : GeminiApiResult

    data class Error(
        val type: AiErrorType,
        val arabicMessage: String,
        val englishMessage: String,
        val httpCode: Int? = null
    ) : GeminiApiResult
}

object GeminiResponseParser {

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    private val fencedJsonRegex = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE)
    private val bulletPrefixRegex = Regex("""^\s*(?:[-*•]|\d+[.)])\s*""")

    fun parseGenerateContent(httpCode: Int, body: String, latencyMs: Long): GeminiApiResult {
        if (httpCode !in 200..299) {
            val apiErrorMessage = runCatching {
                json.decodeFromString<GeminiGenerateResponse>(body).error?.message
            }.getOrNull().orEmpty()
            return mapHttpError(httpCode, apiErrorMessage)
        }

        val decoded = runCatching {
            json.decodeFromString<GeminiGenerateResponse>(body)
        }.getOrElse {
            return GeminiApiResult.Error(
                type = AiErrorType.UNKNOWN,
                arabicMessage = "تعذّر قراءة استجابة الخادم. حاول مرة أخرى.",
                englishMessage = "Failed to parse server response. Please try again.",
                httpCode = httpCode
            )
        }

        val primaryCandidate = decoded.candidates.firstOrNull()
        val rawText = primaryCandidate?.content?.parts
            ?.filter { it.thought != true && !it.text.isNullOrBlank() }
            ?.joinToString(separator = "") { it.text.orEmpty() }
            ?.trim()
            .orEmpty()

        if (rawText.isEmpty()) {
            return GeminiApiResult.Error(
                type = AiErrorType.EMPTY_RESPONSE,
                arabicMessage = "لم يُرجع النموذج أي نص. جرّب صياغة مختلفة.",
                englishMessage = "The model returned an empty response. Try again.",
                httpCode = httpCode
            )
        }

        val totalTokens = decoded.usageMetadata?.totalTokenCount
            ?: ((decoded.usageMetadata?.promptTokenCount ?: 0) + (decoded.usageMetadata?.candidatesTokenCount ?: 0))
                .takeIf { it > 0 }
            ?: (rawText.length / 3).coerceAtLeast(1)

        return GeminiApiResult.Success(
            text = cleanModelOutput(rawText),
            latencyMs = latencyMs,
            approxTokens = totalTokens
        )
    }

    fun cleanModelOutput(raw: String): String {
        var result = raw.trim()
        val fencedMatch = fencedJsonRegex.find(result)
        if (fencedMatch != null && result.startsWith("```") && result.endsWith("```")) {
            result = fencedMatch.groupValues[1].trim()
        }
        return result
    }

    fun parseQuickReplies(rawText: String): List<String> {
        val cleaned = cleanModelOutput(rawText)
        val parsedJson = runCatching {
            val start = cleaned.indexOf('[')
            val end = cleaned.lastIndexOf(']')
            if (start >= 0 && end > start) {
                json.decodeFromString<List<String>>(cleaned.substring(start, end + 1))
            } else {
                emptyList()
            }
        }.getOrDefault(emptyList())

        val candidates = if (parsedJson.isNotEmpty()) {
            parsedJson
        } else {
            cleaned.lines()
                .map { bulletPrefixRegex.replace(it, "").trim().trim('"', '\'', '“', '”') }
        }

        return candidates
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(3)
    }

    fun mapHttpError(httpCode: Int, serverMessage: String): GeminiApiResult.Error {
        val lower = serverMessage.lowercase()
        return when (httpCode) {
            400 -> {
                if (lower.contains("api key") || lower.contains("api_key_invalid")) {
                    GeminiApiResult.Error(
                        type = AiErrorType.INVALID_API_KEY,
                        arabicMessage = "مفتاح Gemini API غير صالح. تحقّق منه في الإعدادات.",
                        englishMessage = "Invalid Gemini API key. Please check Settings.",
                        httpCode = httpCode
                    )
                } else {
                    GeminiApiResult.Error(
                        type = AiErrorType.BAD_REQUEST,
                        arabicMessage = "طلب غير صالح للنموذج. تحقّق من اسم النموذج في الإعدادات.",
                        englishMessage = "Invalid request sent to the model. Check model ID in Settings.",
                        httpCode = httpCode
                    )
                }
            }
            401, 403 -> GeminiApiResult.Error(
                type = AiErrorType.INVALID_API_KEY,
                arabicMessage = "تم رفض مفتاح API أو لا يملك الصلاحية. تأكد من صحته.",
                englishMessage = "API key was rejected or lacks permission.",
                httpCode = httpCode
            )
            404 -> GeminiApiResult.Error(
                type = AiErrorType.MODEL_NOT_FOUND,
                arabicMessage = "النموذج المحدد غير متوفر حالياً. بدّل النموذج من الإعدادات.",
                englishMessage = "Selected model was not found. Switch models in Settings.",
                httpCode = httpCode
            )
            429 -> GeminiApiResult.Error(
                type = AiErrorType.QUOTA_EXCEEDED,
                arabicMessage = "تم تجاوز حد الاستخدام (Quota). انتظر لحظة أو راجع حسابك.",
                englishMessage = "API quota exceeded. Wait a moment or check your billing.",
                httpCode = httpCode
            )
            in 500..599 -> GeminiApiResult.Error(
                type = AiErrorType.SERVER_ERROR,
                arabicMessage = "خادم Gemini مشغول حالياً ($httpCode). حاول بعد قليل.",
                englishMessage = "Gemini service is temporarily unavailable ($httpCode).",
                httpCode = httpCode
            )
            else -> GeminiApiResult.Error(
                type = AiErrorType.UNKNOWN,
                arabicMessage = "حدث خطأ في الاتصال ($httpCode). حاول مجدداً.",
                englishMessage = "Connection error ($httpCode). Please try again.",
                httpCode = httpCode
            )
        }
    }

    fun mapThrowable(t: Throwable): GeminiApiResult.Error {
        if (t is CancellationException) throw t
        return when (t) {
            is UnknownHostException, is ConnectException -> GeminiApiResult.Error(
                type = AiErrorType.OFFLINE,
                arabicMessage = "لا يوجد اتصال بالإنترنت. تم استخدام القاموس المحلي إن توفّر.",
                englishMessage = "No internet connection. Offline phrasebook used when available."
            )
            is SocketTimeoutException, is InterruptedIOException -> GeminiApiResult.Error(
                type = AiErrorType.TIMEOUT,
                arabicMessage = "انتهت مهلة الاتصال بالخادم. حاول مرة أخرى.",
                englishMessage = "Request timed out. Please try again."
            )
            else -> GeminiApiResult.Error(
                type = AiErrorType.UNKNOWN,
                arabicMessage = "تعذّر إتمام الطلب. تحقّق من الاتصال ومفتاح API.",
                englishMessage = "Could not complete request. Check connection and API key."
            )
        }
    }
}
