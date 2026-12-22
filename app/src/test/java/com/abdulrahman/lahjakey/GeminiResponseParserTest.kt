package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.ai.GeminiApiResult
import com.abdulrahman.lahjakey.ai.GeminiResponseParser
import com.abdulrahman.lahjakey.domain.model.AiErrorType
import org.junit.Assert.assertEquals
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
}
