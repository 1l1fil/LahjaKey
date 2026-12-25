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

@Dao
interface LearnedWordDao {

    @Query("SELECT * FROM learned_words WHERE isConfirmed = 1 ORDER BY useCount DESC, lastUsedAt DESC")
    fun observeConfirmed(): Flow<List<LearnedWordEntity>>

    @Query("SELECT * FROM learned_words ORDER BY useCount DESC, lastUsedAt DESC")
    suspend fun getAll(): List<LearnedWordEntity>

    @Query("SELECT * FROM learned_words WHERE normalizedWord = :normalizedWord AND language = :language LIMIT 1")
    suspend fun findByNormalized(normalizedWord: String, language: String): LearnedWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LearnedWordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<LearnedWordEntity>)

    @Query("DELETE FROM learned_words WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM learned_words WHERE normalizedWord = :normalizedWord")
    suspend fun deleteByNormalized(normalizedWord: String)

    @Query("DELETE FROM learned_words")
    suspend fun deleteAll()
}

@Dao
interface LearnedCorrectionDao {

    @Query("SELECT * FROM learned_corrections ORDER BY useCount DESC, lastUsedAt DESC")
    fun observeAll(): Flow<List<LearnedCorrectionEntity>>

    @Query("SELECT * FROM learned_corrections ORDER BY useCount DESC, lastUsedAt DESC")
    suspend fun getAll(): List<LearnedCorrectionEntity>

    @Query("SELECT * FROM learned_corrections WHERE typoNormalized = :typoNormalized LIMIT 1")
    suspend fun findByTypo(typoNormalized: String): LearnedCorrectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LearnedCorrectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<LearnedCorrectionEntity>)

    @Query("DELETE FROM learned_corrections WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM learned_corrections WHERE typoNormalized = :typoNormalized")
    suspend fun deleteByTypo(typoNormalized: String)

    @Query("DELETE FROM learned_corrections")
    suspend fun deleteAll()
}

@Dao
interface BigramDao {

    @Query("SELECT * FROM bigrams ORDER BY useCount DESC")
    suspend fun getAll(): List<BigramEntity>

    @Query("SELECT * FROM bigrams WHERE prevWord = :prevWord AND nextWord = :nextWord LIMIT 1")
    suspend fun find(prevWord: String, nextWord: String): BigramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BigramEntity)

    @Query("DELETE FROM bigrams")
    suspend fun deleteAll()
}

@Dao
interface EmojiUsageDao {

    @Query("SELECT * FROM emoji_usage ORDER BY useCount DESC, lastUsedAt DESC")
    fun observeAll(): Flow<List<EmojiUsageEntity>>

    @Query("SELECT * FROM emoji_usage ORDER BY useCount DESC, lastUsedAt DESC")
    suspend fun getAll(): List<EmojiUsageEntity>

    @Query("SELECT * FROM emoji_usage WHERE emoji = :emoji LIMIT 1")
    suspend fun find(emoji: String): EmojiUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EmojiUsageEntity)

    @Query("DELETE FROM emoji_usage")
    suspend fun deleteAll()
}

@Dao
interface ContextNgramDao {

    @Query("SELECT * FROM context_ngrams ORDER BY count DESC, lastUsedAt DESC")
    suspend fun getAll(): List<ContextNgramEntity>

    @Query("SELECT * FROM context_ngrams WHERE contextKey = :contextKey AND nextToken = :nextToken LIMIT 1")
    suspend fun find(contextKey: String, nextToken: String): ContextNgramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ContextNgramEntity)

    @Query("DELETE FROM context_ngrams")
    suspend fun deleteAll()
}

@Dao
interface TopicContextDao {

    @Query("SELECT * FROM topic_contexts ORDER BY count DESC, lastUsedAt DESC")
    suspend fun getAll(): List<TopicContextEntity>

    @Query("SELECT * FROM topic_contexts WHERE topicWord = :topicWord AND targetWord = :targetWord LIMIT 1")
    suspend fun find(topicWord: String, targetWord: String): TopicContextEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TopicContextEntity)

    @Query("DELETE FROM topic_contexts")
    suspend fun deleteAll()
}

@Dao
interface LearnedEmojiAssociationDao {

    @Query("SELECT * FROM learned_emoji_associations ORDER BY count DESC, lastUsedAt DESC")
    suspend fun getAll(): List<LearnedEmojiAssociationEntity>

    @Query("SELECT * FROM learned_emoji_associations WHERE triggerNorm = :triggerNorm AND emoji = :emoji LIMIT 1")
    suspend fun find(triggerNorm: String, emoji: String): LearnedEmojiAssociationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LearnedEmojiAssociationEntity)

    @Query("DELETE FROM learned_emoji_associations")
    suspend fun deleteAll()
}


