package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.ai.GeminiApiClient
import com.abdulrahman.lahjakey.ai.GeminiApiResult
import com.abdulrahman.lahjakey.ai.GeminiResponseParser
import com.abdulrahman.lahjakey.domain.model.AiErrorType
import com.abdulrahman.lahjakey.domain.model.ThinkingLevel
import com.abdulrahman.lahjakey.domain.prompt.PromptPayload
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class GeminiResponseParserTest {

    @Test
    fun parsesHappyPathAndSkipsThoughtParts() {
        val body = """
            {
              "candidates": [{
                "content": {
                  "parts": [
                    {"text": "internal reasoning", "thought": true},
                    {"text": "هلا بيك، شلونك اليوم؟"}
                  ]
                }
              }],
              "usageMetadata": {"totalTokenCount": 42}
            }
        """.trimIndent()
        val result = GeminiResponseParser.parseGenerateContent(200, body, 185L)
        assertTrue(result is GeminiApiResult.Success)
        val ok = result as GeminiApiResult.Success
        assertEquals("هلا بيك، شلونك اليوم؟", ok.text)
        assertEquals(42, ok.approxTokens)
        assertEquals(185L, ok.latencyMs)
    }

    @Test
    fun parsesQuickRepliesFromJsonAndFallbackLines() {
        val jsonReplies = GeminiResponseParser.parseQuickReplies("```json\n[\"أهلاً\",\"تمام\",\"حاضر\"]\n```")
        assertEquals(listOf("أهلاً", "تمام", "حاضر"), jsonReplies)

        val lineReplies = GeminiResponseParser.parseQuickReplies("1. إي أكيد\n2. خلينا نشوف\n3. مشكور حبيبي\n4. رابع")
        assertEquals(listOf("إي أكيد", "خلينا نشوف", "مشكور حبيبي"), lineReplies)
    }

    @Test
    fun mapsHttpErrorsAndExceptionsGracefully() {
        val invalidKey = GeminiResponseParser.parseGenerateContent(401, """{"error":{"message":"bad key"}}""", 50)
        assertEquals(AiErrorType.INVALID_API_KEY, (invalidKey as GeminiApiResult.Error).type)

        val quota = GeminiResponseParser.parseGenerateContent(429, """{"error":{"message":"quota"}}""", 50)
        assertEquals(AiErrorType.QUOTA_EXCEEDED, (quota as GeminiApiResult.Error).type)

        val badModel = GeminiResponseParser.parseGenerateContent(404, """{"error":{"message":"not found"}}""", 50)
        assertEquals(AiErrorType.MODEL_NOT_FOUND, (badModel as GeminiApiResult.Error).type)

        val server = GeminiResponseParser.parseGenerateContent(503, "", 50)
        assertEquals(AiErrorType.SERVER_ERROR, (server as GeminiApiResult.Error).type)

        val offline = GeminiResponseParser.mapThrowable(UnknownHostException("no dns"))
        assertEquals(AiErrorType.OFFLINE, offline.type)

        val timeout = GeminiResponseParser.mapThrowable(SocketTimeoutException("timeout"))
        assertEquals(AiErrorType.TIMEOUT, timeout.type)
    }

    @Test
    fun detectsSafetyBlocksAndModelRefusals() {
        val promptBlock = """{"promptFeedback":{"blockReason":"SAFETY"}}"""
        val r1 = GeminiResponseParser.parseGenerateContent(200, promptBlock, 90L)
        assertEquals(AiErrorType.SAFETY_BLOCKED, (r1 as GeminiApiResult.Error).type)

        val finishBlock = """{"candidates":[{"finishReason":"PROHIBITED_CONTENT","content":{"parts":[]}}]}"""
        val r2 = GeminiResponseParser.parseGenerateContent(200, finishBlock, 90L)
        assertEquals(AiErrorType.SAFETY_BLOCKED, (r2 as GeminiApiResult.Error).type)

        val refusalEn = """{"candidates":[{"content":{"parts":[{"text":"I cannot translate this explicit text."}]}}]}"""
        val r3 = GeminiResponseParser.parseGenerateContent(200, refusalEn, 90L)
        assertEquals(AiErrorType.SAFETY_BLOCKED, (r3 as GeminiApiResult.Error).type)

        val refusalAr = """{"candidates":[{"content":{"parts":[{"text":"عذراً، لا يمكنني ترجمة هذا المحتوى غير اللائق."}]}}]}"""
        val r4 = GeminiResponseParser.parseGenerateContent(200, refusalAr, 90L)
        assertEquals(AiErrorType.SAFETY_BLOCKED, (r4 as GeminiApiResult.Error).type)
    }

    @Test
    fun requestDtoIncludesBlockNoneSafetySettingsWhenUnfiltered() {
        val payload = PromptPayload(systemInstruction = "sys", userPrompt = "usr")
        val unfilteredReq = GeminiApiClient.buildRequestDto(
            payload = payload,
            modelId = "gemini-3.5-flash-lite",
            thinkingLevel = ThinkingLevel.MINIMAL,
            temperature = 0.4,
            maxOutputTokens = 256,
            includeBlockNoneSafety = true
        )
        assertNotNull(unfilteredReq.safetySettings)
        assertEquals(4, unfilteredReq.safetySettings!!.size)
        assertTrue(unfilteredReq.safetySettings!!.all { it.threshold == "BLOCK_NONE" })
        val encoded = GeminiResponseParser.json.encodeToString(unfilteredReq)
        assertTrue(encoded.contains("BLOCK_NONE"))

        val filteredReq = GeminiApiClient.buildRequestDto(
            payload = payload,
            modelId = "gemini-3.5-flash-lite",
            thinkingLevel = ThinkingLevel.MINIMAL,
            temperature = 0.4,
            maxOutputTokens = 256,
            includeBlockNoneSafety = false
        )
        assertNull(filteredReq.safetySettings)
    }
}
