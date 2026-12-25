package com.abdulrahman.lahjakey.domain.localai

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min

@Serializable
data class TouchCentroid(
    val meanX: Float = 0f,
    val meanY: Float = 0f,
    val samples: Int = 0
)

/**
 * Real on-device 2D spatial touch-offset learner.
 * Tracks per-key normalized thumb landing offsets (dx, dy in [-0.5, 0.5]) via EMA,
 * and scores candidate typo substitutions using 2D Gaussian spatial probability on the
 * exact physical 11-column Arabic and English QWERTY keyboard coordinates.
 */
class TouchHeatmapModel {

    private val centroids = ConcurrentHashMap<String, TouchCentroid>()
    private val json = Json { ignoreUnknownKeys = true }

    // Recent tap offsets aligned with chars of current in-progress word
    private val recentWordOffsets = ArrayDeque<Triple<Char, Float, Float>>(32)

    fun loadFromJson(raw: String) {
        if (raw.isBlank()) return
        runCatching {
            val map = json.decodeFromString<Map<String, TouchCentroid>>(raw)
            centroids.clear()
            centroids.putAll(map)
        }
    }

    fun exportToJson(): String = runCatching {
        json.encodeToString(centroids.toMap())
    }.getOrDefault("")

    fun recordKeyTap(keyChar: Char, normDx: Float, normDy: Float) {
        val clampedX = normDx.coerceIn(-0.5f, 0.5f)
        val clampedY = normDy.coerceIn(-0.5f, 0.5f)
        if (recentWordOffsets.size >= 32) recentWordOffsets.removeFirst()
        recentWordOffsets.addLast(Triple(keyChar, clampedX, clampedY))
    }

    fun commitCleanWordOffsets() {
        val alpha = 0.15f
        while (recentWordOffsets.isNotEmpty()) {
            val (ch, dx, dy) = recentWordOffsets.removeFirst()
            val key = ch.toString()
            val prev = centroids[key]
            val updated = if (prev == null) {
                TouchCentroid(meanX = dx, meanY = dy, samples = 1)
            } else {
                TouchCentroid(
                    meanX = prev.meanX + alpha * (dx - prev.meanX),
                    meanY = prev.meanY + alpha * (dy - prev.meanY),
                    samples = (prev.samples + 1).coerceAtMost(500)
                )
            }
            centroids[key] = updated
        }
    }

    fun clearPendingWordOffsets() {
        recentWordOffsets.clear()
    }

    fun centroidFor(ch: Char): TouchCentroid? = centroids[ch.toString()]

    /**
     * Computes 2D Gaussian spatial proximity score in [0.0, 1.0] for replacing typed -> candidate.
     * Higher score = very plausible accidental touch slip (e.g., اقزل -> اقول, افول -> اقول, اويد -> اريد).
     */
    fun spatialSimilarity(typedNorm: String, candidateNorm: String, isArabic: Boolean): Double {
        if (typedNorm == candidateNorm) return 1.0
        val coords = if (isArabic) arabicKeyCoords else englishKeyCoords
        val n = typedNorm.length
        val m = candidateNorm.length
        if (abs(n - m) > 2) return 0.0

        val weightedDist = weightedDamerauLevenshtein(typedNorm, candidateNorm, isArabic, coords)
        return exp(-weightedDist * 1.15).coerceIn(0.0, 1.0)
    }

    fun substitutionCost(a: Char, b: Char, isArabic: Boolean): Double {
        val coords = if (isArabic) arabicKeyCoords else englishKeyCoords
        return charSubCost(a, b, isArabic, coords)
    }

    private fun charSubCost(
        a: Char,
        b: Char,
        isArabic: Boolean,
        coords: Map<Char, Pair<Float, Float>>
    ): Double {
        if (a == b) return 0.0
        if (isArabic && pairKey(a, b) in arabicSlipPairs) return 0.34
        val ca = coords[a]
        val cb = coords[b]
        if (ca != null && cb != null) {
            // Adjust key center by user's learned personal thumb centroid (dx, dy)
            val centA = centroids[a.toString()]
            val effX = ca.first + (centA?.meanY ?: 0f) * 0.45f
            val effY = ca.second + (centA?.meanX ?: 0f) * 0.45f
            val dist = hypot((effX - cb.first).toDouble(), (effY - cb.second).toDouble())
            if (dist <= 1.15) return 0.36
            if (dist <= 1.55) return 0.44
            if (dist <= 2.35) return 0.65
        }
        return 0.90
    }

    private fun weightedDamerauLevenshtein(
        a: String,
        b: String,
        isArabic: Boolean,
        coords: Map<Char, Pair<Float, Float>>
    ): Double {
        val n = a.length
        val m = b.length
        val dp = Array(n + 1) { DoubleArray(m + 1) }
        for (i in 1..n) dp[i][0] = dp[i - 1][0] + if (i >= 2 && a[i - 1] == a[i - 2]) 0.36 else 0.80
        for (j in 1..m) dp[0][j] = dp[0][j - 1] + if (j >= 2 && b[j - 1] == b[j - 2]) 0.36 else 0.80

        for (i in 1..n) {
            for (j in 1..m) {
                val delCost = if (i >= 2 && a[i - 1] == a[i - 2]) 0.36 else 0.80
                val insCost = if (j >= 2 && b[j - 1] == b[j - 2]) 0.36 else 0.80
                val subCost = charSubCost(a[i - 1], b[j - 1], isArabic, coords)
                var best = minOf(dp[i - 1][j] + delCost, dp[i][j - 1] + insCost, dp[i - 1][j - 1] + subCost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + 0.48)
                }
                dp[i][j] = best
            }
        }
        return dp[n][m]
    }

    companion object {
        private fun pairKey(a: Char, b: Char): Long = (a.code.toLong() shl 16) or b.code.toLong()

        // Physical (row, col) coordinates matching KeyboardLayouts.arabicRows (11 aligned columns)
        val arabicKeyCoords: Map<Char, Pair<Float, Float>> = mapOf(
            'ض' to (0f to 0f), 'ص' to (0f to 1f), 'ث' to (0f to 2f), 'ق' to (0f to 3f),
            'ف' to (0f to 4f), 'غ' to (0f to 5f), 'ع' to (0f to 6f), 'ه' to (0f to 7f),
            'خ' to (0f to 8f), 'ح' to (0f to 9f), 'ج' to (0f to 10f), 'چ' to (0f to 10f),
            'ش' to (1f to 0f), 'س' to (1f to 1f), 'ي' to (1f to 2f), 'ب' to (1f to 3f),
            'ل' to (1f to 4f), 'ا' to (1f to 5f), 'ت' to (1f to 6f), 'ن' to (1f to 7f),
            'م' to (1f to 8f), 'ك' to (1f to 9f), 'ط' to (1f to 10f),
            'پ' to (1f to 3f), 'گ' to (1f to 9f), 'ڤ' to (0f to 4f),
            'ذ' to (2f to 0f), 'ء' to (2f to 1f), 'ؤ' to (2f to 2f), 'ر' to (2f to 3f),
            'ى' to (2f to 4f), 'ة' to (2f to 5f), 'و' to (2f to 6f), 'ز' to (2f to 7f),
            'ظ' to (2f to 8f), 'د' to (2f to 9f), 'ئ' to (1f to 2f)
        )

        val arabicSlipPairs: Set<Long> = buildSet {
            fun addPair(a: Char, b: Char) {
                add(pairKey(a, b))
                add(pairKey(b, a))
            }
            addPair('و', 'ر') // اويد -> اريد
            addPair('ز', 'و') // اقزل -> اقول
            addPair('ف', 'ق') // افول -> اقول
            addPair('ذ', 'ن') // شلوذك -> شلونك
            addPair('و', 'م') // السلاو -> السلام
            addPair('ت', 'ن')
            addPair('ي', 'ب') // حبيبب -> حبيبي
            addPair('ا', 'ل')
            addPair('د', 'ذ')
            addPair('ر', 'ز')
            addPair('ط', 'ظ')
            addPair('ك', 'ق')
            addPair('س', 'ش')
            addPair('ص', 'ض')
            addPair('ح', 'خ')
            addPair('ع', 'غ')
        }

        val englishKeyCoords: Map<Char, Pair<Float, Float>> = mapOf(
            'q' to (0f to 0f), 'w' to (0f to 1f), 'e' to (0f to 2f), 'r' to (0f to 3f), 't' to (0f to 4f),
            'y' to (0f to 5f), 'u' to (0f to 6f), 'i' to (0f to 7f), 'o' to (0f to 8f), 'p' to (0f to 9f),
            'a' to (1f to 0.5f), 's' to (1f to 1.5f), 'd' to (1f to 2.5f), 'f' to (1f to 3.5f), 'g' to (1f to 4.5f),
            'h' to (1f to 5.5f), 'j' to (1f to 6.5f), 'k' to (1f to 7.5f), 'l' to (1f to 8.5f),
            'z' to (2f to 1.2f), 'x' to (2f to 2.2f), 'c' to (2f to 3.2f), 'v' to (2f to 4.2f),
            'b' to (2f to 5.2f), 'n' to (2f to 6.2f), 'm' to (2f to 7.2f)
        )
    }
}
