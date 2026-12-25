package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.domain.localai.SemanticEmojiEngine
import com.abdulrahman.lahjakey.ime.emoji.EmojiRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UniversalSemanticEmojiTest {

    private fun readAsset(relativePath: String): String {
        val direct = File("src/main/assets/$relativePath")
        return if (direct.exists()) direct.readText(Charsets.UTF_8)
        else File("app/src/main/assets/$relativePath").readText(Charsets.UTF_8)
    }

    private fun buildEngine(): SemanticEmojiEngine {
        val dataset = EmojiRepository.parse(readAsset("emojis_full.json"))
        val concepts = readAsset("dictionaries/emoji_concepts.json")
        return SemanticEmojiEngine().apply {
            load(dataset, concepts)
        }
    }

    @Test
    fun universalSemanticEngineCoversMultipleCategoriesAndSlangVariants() {
        val engine = buildEngine()

        // Kiss phonetic skeleton & elongation variants
        for (variant in listOf("امواح", "امح", "امواهه", "اموااااححح")) {
            val kiss = engine.recommend(variant, limit = 3)
            assertTrue("Expected kiss emoji for '$variant', got $kiss", kiss.any { it in setOf("😘", "💋", "😚", "😗") })
        }

        // Hug inflections
        for (hugWord in listOf("احضنك", "حضني")) {
            val hugs = engine.recommend(hugWord, limit = 3)
            assertTrue("Expected hug emoji for '$hugWord', got $hugs", hugs.any { it in setOf("🫂", "🤗") })
        }

        // Food & elongation
        val hungry = engine.recommend("جوعااان", limit = 4)
        assertTrue("Expected food emoji for 'جوعااان', got $hungry", hungry.isNotEmpty())
        val pizza = engine.recommend("بيتزا", limit = 3)
        assertTrue("Expected 🍕 for 'بيتزا', got $pizza", "🍕" in pizza)

        // Gym / workout
        val gym = engine.recommend("رايح للجيم تمرين", limit = 4)
        assertTrue("Expected gym emoji for 'رايح للجيم تمرين', got $gym", gym.any { it in setOf("💪", "🏋️", "🏋️‍♂️", "🏋️‍♀️", "🔥") })

        // Weather
        val weather = engine.recommend("مطر وبرد", limit = 4)
        assertTrue("Expected weather/cold emoji for 'مطر وبرد', got $weather", weather.any { it in setOf("🌧️", "🥶", "❄️", "☔", "⛈️") })

        // Celebration & elongation
        val party = engine.recommend("مبرووووك", limit = 4)
        assertTrue("Expected celebration emoji for 'مبرووووك', got $party", party.any { it in setOf("🎉", "🥳", "🎊", "👏") })

        // Sentence vibe phrase
        val masterpiece = engine.recommend("تحفة فنية", limit = 4)
        assertTrue("Expected 🔥 or ✨ for 'تحفة فنية', got $masterpiece", masterpiece.any { it in setOf("🔥", "✨", "🤩", "👏") })
    }

    @Test
    fun personalWordToEmojiAssociationLearningWorks() = runBlocking {
        val engine = buildEngine()
        repeat(3) {
            engine.learnAssociation(
                textBeforeCursor = "كودينغ بالليل",
                emoji = "🚀",
                isSensitiveField = false,
                learningEnabled = true
            )
        }
        val recs = engine.recommend("كودينغ بالليل", limit = 3)
        assertTrue("Expected learned 🚀 for 'كودينغ بالليل', got $recs", "🚀" in recs)
    }
}
