package com.abdulrahman.lahjakey.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversionCacheEntity::class,
        ClipboardItemEntity::class,
        TextShortcutEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LahjaDatabase : RoomDatabase() {
    abstract fun conversionCacheDao(): ConversionCacheDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun textShortcutDao(): TextShortcutDao

    companion object {
        private const val DB_NAME = "lahjakey_local.db"

        fun create(context: Context): LahjaDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                LahjaDatabase::class.java,
                DB_NAME
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}
