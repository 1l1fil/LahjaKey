package com.abdulrahman.lahjakey.domain.offline.model

import kotlinx.serialization.Serializable

@Serializable
data class LexiconFile(
    val version: String = "2.0",
    val entries: List<LexiconEntry> = emptyList()
)

@Serializable
data class LexiconEntry(
    val id: String,
    val category: String,
    val forms: Map<String, List<String>>
)

@Serializable
data class CustomLexiconExportFile(
    val schemaVersion: Int = 1,
    val entries: List<CustomLexiconRule> = emptyList()
)

@Serializable
data class CustomLexiconRule(
    val conceptKey: String = "",
    val sourceText: String,
    val targetDialect: String,
    val replacement: String,
    val category: String = "custom",
    val priority: Int = 100,
    val isAdultOrSlang: Boolean = false
)
