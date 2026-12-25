package com.abdulrahman.lahjakey.domain.localai

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class RerankerWeights(
    val wSpatial: Double = 14.0,
    val wContextNgram: Double = 18.0,
    val wSentenceTopic: Double = 9.0,
    val wLearnedCorrection: Double = 55.0,
    val wPersonalFrecency: Double = 12.0,
    val wBaseFreq: Double = 6.5
)

data class CandidateFeatures(
    val spatial: Double = 0.0,
    val contextNgram: Double = 0.0,
    val sentenceTopic: Double = 0.0,
    val learnedCorrection: Double = 0.0,
    val personalFrecency: Double = 0.0,
    val baseFreq: Double = 0.0
)

/**
 * Compact 0.1ms online personalized perceptron reranker.
 * Learns per-user weights balancing spatial typo probability, sentence context,
 * topic co-occurrence, learned corrections, personal frecency, and base frequency.
 */
class OnlineStyleReranker {

    @Volatile
    private var weights: RerankerWeights = RerankerWeights()

    private val json = Json { ignoreUnknownKeys = true }

    fun currentWeights(): RerankerWeights = weights

    fun loadFromJson(raw: String) {
        if (raw.isBlank()) return
        runCatching {
            weights = json.decodeFromString<RerankerWeights>(raw)
        }
    }

    fun exportToJson(): String = runCatching {
        json.encodeToString(weights)
    }.getOrDefault("")

    fun score(features: CandidateFeatures): Double {
        val w = weights
        return (w.wSpatial * features.spatial) +
            (w.wContextNgram * features.contextNgram) +
            (w.wSentenceTopic * features.sentenceTopic) +
            (w.wLearnedCorrection * features.learnedCorrection) +
            (w.wPersonalFrecency * features.personalFrecency) +
            (w.wBaseFreq * features.baseFreq)
    }

    /**
     * Perceptron update nudging weights toward features that favored the user's chosen word
     * over the displaced runner-up candidate. Clamped for stability.
     */
    fun updateOnSelection(
        chosen: CandidateFeatures,
        runnerUp: CandidateFeatures?,
        learningRate: Double = 0.35
    ) {
        val diff = if (runnerUp == null) {
            chosen
        } else {
            CandidateFeatures(
                spatial = chosen.spatial - runnerUp.spatial,
                contextNgram = chosen.contextNgram - runnerUp.contextNgram,
                sentenceTopic = chosen.sentenceTopic - runnerUp.sentenceTopic,
                learnedCorrection = chosen.learnedCorrection - runnerUp.learnedCorrection,
                personalFrecency = chosen.personalFrecency - runnerUp.personalFrecency,
                baseFreq = chosen.baseFreq - runnerUp.baseFreq
            )
        }
        val w = weights
        weights = RerankerWeights(
            wSpatial = (w.wSpatial + learningRate * diff.spatial).coerceIn(4.0, 28.0),
            wContextNgram = (w.wContextNgram + learningRate * diff.contextNgram).coerceIn(6.0, 36.0),
            wSentenceTopic = (w.wSentenceTopic + learningRate * diff.sentenceTopic).coerceIn(2.0, 20.0),
            wLearnedCorrection = (w.wLearnedCorrection + learningRate * diff.learnedCorrection).coerceIn(35.0, 80.0),
            wPersonalFrecency = (w.wPersonalFrecency + learningRate * diff.personalFrecency).coerceIn(4.0, 24.0),
            wBaseFreq = (w.wBaseFreq + learningRate * diff.baseFreq).coerceIn(2.0, 14.0)
        )
    }
}
