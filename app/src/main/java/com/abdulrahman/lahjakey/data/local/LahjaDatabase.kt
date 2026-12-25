package com.abdulrahman.lahjakey.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ConversionCacheEntity::class,
        ClipboardItemEntity::class,
        TextShortcutEntity::class,
        CustomLexiconEntity::class,
        LearnedWordEntity::class,
        LearnedCorrectionEntity::class,
        BigramEntity::class,
        EmojiUsageEntity::class,
        ContextNgramEntity::class,
        TopicContextEntity::class,
        LearnedEmojiAssociationEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class LahjaDatabase : RoomDatabase() {
    abstract fun conversionCacheDao(): ConversionCacheDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun textShortcutDao(): TextShortcutDao
    abstract fun customLexiconDao(): CustomLexiconDao
    abstract fun learnedWordDao(): LearnedWordDao
    abstract fun learnedCorrectionDao(): LearnedCorrectionDao
    abstract fun bigramDao(): BigramDao
    abstract fun emojiUsageDao(): EmojiUsageDao
    abstract fun contextNgramDao(): ContextNgramDao
    abstract fun topicContextDao(): TopicContextDao
    abstract fun learnedEmojiAssociationDao(): LearnedEmojiAssociationDao

    companion object {
        private const val DB_NAME = "lahjakey_local.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_lexicon` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `conceptKey` TEXT NOT NULL DEFAULT '',
                        `sourceText` TEXT NOT NULL,
                        `targetDialect` TEXT NOT NULL,
                        `replacement` TEXT NOT NULL,
                        `category` TEXT NOT NULL DEFAULT 'custom',
                        `priority` INTEGER NOT NULL DEFAULT 100,
                        `isAdultOrSlang` INTEGER NOT NULL DEFAULT 0,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_custom_lexicon_targetDialect` ON `custom_lexicon` (`targetDialect`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_custom_lexicon_sourceText_targetDialect` ON `custom_lexicon` (`sourceText`, `targetDialect`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `learned_words` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `word` TEXT NOT NULL,
                        `normalizedWord` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `useCount` INTEGER NOT NULL,
                        `pendingCount` INTEGER NOT NULL,
                        `isConfirmed` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_learned_words_normalizedWord_language` ON `learned_words` (`normalizedWord`, `language`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_learned_words_isConfirmed_useCount` ON `learned_words` (`isConfirmed`, `useCount`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `learned_corrections` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `typoNormalized` TEXT NOT NULL,
                        `correctedWord` TEXT NOT NULL,
                        `useCount` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_learned_corrections_typoNormalized` ON `learned_corrections` (`typoNormalized`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_learned_corrections_useCount` ON `learned_corrections` (`useCount`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bigrams` (
                        `prevWord` TEXT NOT NULL,
                        `nextWord` TEXT NOT NULL,
                        `useCount` INTEGER NOT NULL,
                        PRIMARY KEY(`prevWord`, `nextWord`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_bigrams_prevWord_useCount` ON `bigrams` (`prevWord`, `useCount`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `emoji_usage` (
                        `emoji` TEXT NOT NULL,
                        `useCount` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`emoji`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_emoji_usage_useCount_lastUsedAt` ON `emoji_usage` (`useCount`, `lastUsedAt`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `context_ngrams` (
                        `contextKey` TEXT NOT NULL,
                        `nextToken` TEXT NOT NULL,
                        `isPhrase` INTEGER NOT NULL,
                        `count` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`contextKey`, `nextToken`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_context_ngrams_contextKey_count` ON `context_ngrams` (`contextKey`, `count`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `topic_contexts` (
                        `topicWord` TEXT NOT NULL,
                        `targetWord` TEXT NOT NULL,
                        `count` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`topicWord`, `targetWord`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_topic_contexts_topicWord_count` ON `topic_contexts` (`topicWord`, `count`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `learned_emoji_associations` (
                        `triggerNorm` TEXT NOT NULL,
                        `emoji` TEXT NOT NULL,
                        `count` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`triggerNorm`, `emoji`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_learned_emoji_associations_triggerNorm_count` ON `learned_emoji_associations` (`triggerNorm`, `count`)"
                )
            }
        }

        fun create(context: Context): LahjaDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                LahjaDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}

