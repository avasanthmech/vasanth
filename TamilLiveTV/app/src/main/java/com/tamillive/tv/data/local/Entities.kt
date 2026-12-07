package com.tamillive.tv.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val SOURCE_IPTV = "iptv"
const val SOURCE_CUSTOM = "custom"
const val SOURCE_PLAYLIST = "playlist"

/** One live TV channel. The stream URL is the primary key. */
@Entity(
    tableName = "channels",
    indices = [Index("language"), Index("favorite"), Index("lastWatchedAt")]
)
data class ChannelEntity(
    @PrimaryKey val url: String,
    val name: String,
    val logo: String = "",
    val category: String = "Undefined",
    val language: String = "Tamil",
    val userAgent: String? = null,
    val referrer: String? = null,
    val source: String = SOURCE_IPTV,
    val favorite: Boolean = false,
    val deleted: Boolean = false,
    val dead: Boolean = false,
    val checkedAt: Long = 0L,
    val lastWatchedAt: Long = 0L,
    val watchCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
) {
    val categories: List<String>
        get() = category.split(';').map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Undefined") }

    /** Name without "(720p)" / "[Not 24/7]" tags, used to find alternate streams of the same channel. */
    val baseName: String
        get() = name.lowercase()
            .replace(Regex("[\\(\\[][^\\)\\]]*[\\)\\]]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
}

/** An extra M3U playlist link added by the user. */
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val enabled: Boolean = true,
    val lastSyncedAt: Long = 0L,
    val channelCount: Int = 0
)

data class LanguageCount(val language: String, val count: Int)
