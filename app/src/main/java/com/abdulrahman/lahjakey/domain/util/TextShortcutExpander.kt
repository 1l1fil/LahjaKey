package com.abdulrahman.lahjakey.domain.util

data class ShortcutRule(
    val trigger: String,
    val expansion: String
)

data class ShortcutMatch(
    val trigger: String,
    val expansion: String,
    val replaceLength: Int
)

object TextShortcutExpander {

    fun findMatchBeforeCursor(
        textBeforeCursor: String,
        rules: List<ShortcutRule>
    ): ShortcutMatch? {
        if (textBeforeCursor.isEmpty() || rules.isEmpty()) return null
        val sortedRules = rules
            .filter { it.trigger.isNotBlank() && it.expansion.isNotEmpty() }
            .sortedByDescending { it.trigger.length }

        for (rule in sortedRules) {
            val trigger = rule.trigger.trim()
            if (textBeforeCursor.endsWith(trigger)) {
                val startIdx = textBeforeCursor.length - trigger.length
                val hasValidBoundary = startIdx == 0 || textBeforeCursor[startIdx - 1].isWhitespace() ||
                    textBeforeCursor[startIdx - 1] in listOf('،', '؛', '.', '!', '؟', '(', '[', '"', '\'', '\n')
                if (hasValidBoundary) {
                    return ShortcutMatch(
                        trigger = trigger,
                        expansion = rule.expansion,
                        replaceLength = trigger.length
                    )
                }
            }
        }
        return null
    }
}
