package com.mindsparq.keyboard.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<ClipboardEntryEntity>>

    @Query("SELECT * FROM clipboard_entries WHERE contentHash = :hash LIMIT 1")
    suspend fun findByHash(hash: String): ClipboardEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ClipboardEntryEntity): Long

    @Update
    suspend fun update(entry: ClipboardEntryEntity)

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_entries WHERE isPinned = 0 AND expiresAt IS NOT NULL AND expiresAt < :now")
    suspend fun purgeExpired(now: Long): Int

    @Query("DELETE FROM clipboard_entries")
    suspend fun deleteAll()
}

@Dao
interface SnippetDao {
    @Query("SELECT * FROM text_snippets ORDER BY shortcut ASC")
    fun observeAll(): Flow<List<TextSnippetEntity>>

    @Query("SELECT * FROM text_snippets WHERE shortcut = :shortcut LIMIT 1")
    suspend fun findByShortcut(shortcut: String): TextSnippetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snippet: TextSnippetEntity): Long

    @Query("DELETE FROM text_snippets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PersonalDictionaryDao {
    @Query("SELECT * FROM personal_dictionary ORDER BY frequency DESC, lastUsedAt DESC")
    fun observeAll(): Flow<List<PersonalWordEntity>>

    @Query("SELECT * FROM personal_dictionary WHERE word LIKE :prefix || '%' ORDER BY frequency DESC LIMIT 8")
    suspend fun searchByPrefix(prefix: String): List<PersonalWordEntity>

    @Query("SELECT * FROM personal_dictionary WHERE word = :word AND language = :language LIMIT 1")
    suspend fun findExact(word: String, language: String): PersonalWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PersonalWordEntity): Long

    @Query("DELETE FROM personal_dictionary WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM personal_dictionary")
    suspend fun clearAll()
}

@Dao
interface EmojiStatDao {
    @Query("SELECT * FROM emoji_stats ORDER BY lastUsedAt DESC LIMIT 36")
    fun observeRecent(): Flow<List<EmojiStatEntity>>

    @Query("SELECT * FROM emoji_stats WHERE isFavorite = 1 ORDER BY useCount DESC")
    fun observeFavorites(): Flow<List<EmojiStatEntity>>

    @Query("SELECT * FROM emoji_stats WHERE emoji = :emoji LIMIT 1")
    suspend fun find(emoji: String): EmojiStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: EmojiStatEntity)

    @Query("DELETE FROM emoji_stats WHERE isFavorite = 0")
    suspend fun clearRecent()
}

@Dao
interface ThemeConfigDao {
    @Query("SELECT * FROM theme_configurations ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ThemeConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(theme: ThemeConfigEntity): Long

    @Query("DELETE FROM theme_configurations WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AiRegistryDao {
    @Query("SELECT * FROM ai_providers")
    fun observeProviders(): Flow<List<AiProviderConfigEntity>>

    @Query("SELECT * FROM ai_providers")
    suspend fun getProvidersOnce(): List<AiProviderConfigEntity>

    @Query("SELECT * FROM ai_providers WHERE providerId = :id LIMIT 1")
    suspend fun getProvider(id: String): AiProviderConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProvider(provider: AiProviderConfigEntity)

    @Query("DELETE FROM ai_providers WHERE providerId = :id")
    suspend fun deleteProvider(id: String)

    @Query("SELECT * FROM ai_models_cache WHERE providerId = :providerId ORDER BY isFree DESC, contextLength DESC, releasedAtEpoch DESC, displayName ASC")
    fun observeModelsForProvider(providerId: String): Flow<List<AiModelCacheEntity>>

    @Query("SELECT * FROM ai_models_cache WHERE providerId = :providerId ORDER BY isFree DESC, contextLength DESC, releasedAtEpoch DESC, displayName ASC")
    suspend fun getModelsForProviderOnce(providerId: String): List<AiModelCacheEntity>

    @Query("SELECT * FROM ai_models_cache ORDER BY providerId ASC, isFree DESC, contextLength DESC, releasedAtEpoch DESC, displayName ASC")
    fun observeAllModels(): Flow<List<AiModelCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModels(models: List<AiModelCacheEntity>)

    @Query("DELETE FROM ai_models_cache WHERE providerId = :providerId")
    suspend fun clearModelsForProvider(providerId: String)

    @Query("SELECT * FROM ai_usage_records ORDER BY timestamp DESC LIMIT 100")
    fun observeUsageRecords(): Flow<List<AiUsageRecordEntity>>

    @Insert
    suspend fun insertUsage(record: AiUsageRecordEntity)

    @Query("DELETE FROM ai_usage_records")
    suspend fun clearUsage()
}

@Dao
interface PromptTemplateDao {
    @Query("SELECT * FROM prompt_templates ORDER BY isFavorite DESC, id ASC")
    fun observeAll(): Flow<List<PromptTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(template: PromptTemplateEntity): Long

    @Query("DELETE FROM prompt_templates WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface OfflineModelDao {
    @Query("SELECT * FROM offline_models ORDER BY engineType ASC, name ASC")
    fun observeAll(): Flow<List<OfflineModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(models: List<OfflineModelEntity>)
}

@Dao
interface FeatureFlagDao {
    @Query("SELECT * FROM feature_flags ORDER BY tier ASC, flagKey ASC")
    fun observeAll(): Flow<List<FeatureFlagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(flags: List<FeatureFlagEntity>)

    @Query("UPDATE feature_flags SET enabled = :enabled WHERE flagKey = :key")
    suspend fun setEnabled(key: String, enabled: Boolean)
}
