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
        CustomLexiconEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LahjaDatabase : RoomDatabase() {
    abstract fun conversionCacheDao(): ConversionCacheDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun textShortcutDao(): TextShortcutDao
    abstract fun customLexiconDao(): CustomLexiconDao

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

        fun create(context: Context): LahjaDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                LahjaDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}
