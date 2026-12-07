package com.tamillive.tv.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ChannelDao {

    @Query("SELECT * FROM channels WHERE deleted = 0 AND language = :lang AND (:hideDead = 0 OR dead = 0) ORDER BY name COLLATE NOCASE")
    abstract fun observeByLanguage(lang: String, hideDead: Boolean): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE deleted = 0 AND favorite = 1 ORDER BY name COLLATE NOCASE")
    abstract fun observeFavorites(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE deleted = 0 AND lastWatchedAt > 0 ORDER BY lastWatchedAt DESC LIMIT :limit")
    abstract fun observeRecent(limit: Int): Flow<List<ChannelEntity>>

    @Query("SELECT language, COUNT(*) AS count FROM channels WHERE deleted = 0 GROUP BY language ORDER BY count DESC")
    abstract fun observeLanguages(): Flow<List<LanguageCount>>

    @Query(
        "SELECT * FROM channels WHERE deleted = 0 AND (:hideDead = 0 OR dead = 0) " +
            "AND (name LIKE '%' || :q || '%' OR category LIKE '%' || :q || '%' OR language LIKE '%' || :q || '%') " +
            "ORDER BY (language = 'Tamil') DESC, name COLLATE NOCASE LIMIT 300"
    )
    abstract fun search(q: String, hideDead: Boolean): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE url = :url LIMIT 1")
    abstract suspend fun getByUrl(url: String): ChannelEntity?

    @Query("SELECT * FROM channels WHERE deleted = 0 AND name LIKE '%' || :part || '%' LIMIT 60")
    abstract suspend fun findByNamePart(part: String): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE deleted = 0 AND language = :lang")
    abstract suspend fun getForCheck(lang: String): List<ChannelEntity>

    @Query("SELECT COUNT(*) FROM channels WHERE deleted = 0 AND language = :lang")
    abstract suspend fun countLanguage(lang: String): Int

    @Query("SELECT COUNT(*) FROM channels WHERE dead = 1 AND deleted = 0")
    abstract fun observeDeadCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM channels WHERE deleted = 1")
    abstract fun observeDeletedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertIgnore(items: List<ChannelEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(item: ChannelEntity)

    @Query("UPDATE channels SET name = :name, logo = :logo, category = :category, userAgent = :ua, referrer = :ref WHERE url = :url AND source != 'custom'")
    abstract suspend fun updateMeta(url: String, name: String, logo: String, category: String, ua: String?, ref: String?)

    /** Insert new channels, refresh metadata of known ones, but never touch favorites/history/flags. */
    @Transaction
    open suspend fun upsertAll(items: List<ChannelEntity>) {
        val results = insertIgnore(items)
        items.forEachIndexed { i, c ->
            if (results[i] == -1L) updateMeta(c.url, c.name, c.logo, c.category, c.userAgent, c.referrer)
        }
    }

    @Query("UPDATE channels SET favorite = :fav WHERE url = :url")
    abstract suspend fun setFavorite(url: String, fav: Boolean)

    @Query("UPDATE channels SET deleted = :deleted WHERE url = :url")
    abstract suspend fun setDeleted(url: String, deleted: Boolean)

    @Query("UPDATE channels SET dead = :dead, checkedAt = :ts WHERE url = :url")
    abstract suspend fun setDead(url: String, dead: Boolean, ts: Long)

    @Query("UPDATE channels SET lastWatchedAt = :ts, watchCount = watchCount + 1 WHERE url = :url")
    abstract suspend fun markWatched(url: String, ts: Long)

    @Query("DELETE FROM channels WHERE url = :url AND source = 'custom'")
    abstract suspend fun deleteCustom(url: String)

    @Query("DELETE FROM channels WHERE source = :source")
    abstract suspend fun deleteBySource(source: String)

    @Query("UPDATE channels SET dead = 0")
    abstract suspend fun clearDeadFlags()

    @Query("UPDATE channels SET deleted = 0")
    abstract suspend fun restoreDeleted()

    @Query("UPDATE channels SET favorite = 0")
    abstract suspend fun clearFavorites()

    @Query("UPDATE channels SET lastWatchedAt = 0")
    abstract suspend fun clearHistory()

    @Query("DELETE FROM channels WHERE source != 'custom' AND favorite = 0 AND deleted = 0 AND lastWatchedAt = 0")
    abstract suspend fun clearCache()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY id")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE enabled = 1")
    suspend fun getEnabled(): List<PlaylistEntity>

    @Insert
    suspend fun insert(p: PlaylistEntity): Long

    @Update
    suspend fun update(p: PlaylistEntity)

    @Delete
    suspend fun delete(p: PlaylistEntity)
}
