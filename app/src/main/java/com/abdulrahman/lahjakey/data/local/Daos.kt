package com.abdulrahman.lahjakey.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversionCacheDao {

    @Query("SELECT * FROM conversion_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun findByKey(cacheKey: String): ConversionCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ConversionCacheEntity)

    @Query("UPDATE conversion_cache SET hitCount = hitCount + 1, updatedAtMs = :nowMs WHERE cacheKey = :cacheKey")
    suspend fun recordHit(cacheKey: String, nowMs: Long)

    @Query("UPDATE conversion_cache SET isFavorite = :isFavorite, updatedAtMs = :nowMs WHERE cacheKey = :cacheKey")
    suspend fun setFavorite(cacheKey: String, isFavorite: Boolean, nowMs: Long)

    @Query("SELECT * FROM conversion_cache ORDER BY updatedAtMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<ConversionCacheEntity>>

    @Query("SELECT * FROM conversion_cache WHERE isFavorite = 1 ORDER BY updatedAtMs DESC")
    fun observeFavorites(): Flow<List<ConversionCacheEntity>>

    @Query("SELECT * FROM conversion_cache WHERE isFavorite = 1 ORDER BY updatedAtMs DESC")
    suspend fun getFavorites(): List<ConversionCacheEntity>

    @Query("SELECT COUNT(*) FROM conversion_cache")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM conversion_cache WHERE cacheKey = :cacheKey")
    suspend fun deleteByKey(cacheKey: String)

    @Query("DELETE FROM conversion_cache WHERE isFavorite = 0")
    suspend fun clearNonFavorites()

    @Query("DELETE FROM conversion_cache")
    suspend fun clearAll()

    @Query(
        """
        DELETE FROM conversion_cache
        WHERE isFavorite = 0 AND cacheKey NOT IN (
            SELECT cacheKey FROM conversion_cache
            WHERE isFavorite = 0
            ORDER BY updatedAtMs DESC
            LIMIT :maxKeep
        )
        """
    )
    suspend fun pruneNonFavorites(maxKeep: Int = 500)
}

@Dao
interface ClipboardDao {

    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, createdAtMs DESC")
    fun observeAll(): Flow<List<ClipboardItemEntity>>

    @Query("SELECT * FROM clipboard_items WHERE text = :text LIMIT 1")
    suspend fun findByText(text: String): ClipboardItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ClipboardItemEntity)

    @Query("UPDATE clipboard_items SET createdAtMs = :nowMs WHERE id = :id")
    suspend fun touch(id: Long, nowMs: Long)

    @Query("UPDATE clipboard_items SET isPinned = :isPinned WHERE id = :id")
    suspend fun setPinned(id: Long, isPinned: Boolean)

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0")
    suspend fun clearUnpinned()

    @Query("DELETE FROM clipboard_items")
    suspend fun clearAll()

    @Query(
        """
        DELETE FROM clipboard_items
        WHERE isPinned = 0 AND id NOT IN (
            SELECT id FROM clipboard_items
            WHERE isPinned = 0
            ORDER BY createdAtMs DESC
            LIMIT :maxUnpinned
        )
        """
    )
    suspend fun pruneUnpinned(maxUnpinned: Int = 20)
}

@Dao
interface TextShortcutDao {

    @Query("SELECT * FROM text_shortcuts ORDER BY trigger ASC")
    fun observeAll(): Flow<List<TextShortcutEntity>>

    @Query("SELECT * FROM text_shortcuts ORDER BY trigger ASC")
    suspend fun getAll(): List<TextShortcutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shortcut: TextShortcutEntity)

    @Query("DELETE FROM text_shortcuts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM text_shortcuts")
    suspend fun count(): Int
}

@Dao
interface CustomLexiconDao {

    @Query("SELECT * FROM custom_lexicon ORDER BY priority DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<CustomLexiconEntity>>

    @Query("SELECT * FROM custom_lexicon ORDER BY priority DESC, updatedAtMs DESC")
    suspend fun getAll(): List<CustomLexiconEntity>

    @Query("SELECT * FROM custom_lexicon WHERE targetDialect = :dialectId OR targetDialect = '*' ORDER BY priority DESC")
    suspend fun getForDialect(dialectId: String): List<CustomLexiconEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: CustomLexiconEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<CustomLexiconEntity>)

    @Query("DELETE FROM custom_lexicon WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM custom_lexicon")
    suspend fun deleteAll()
}
