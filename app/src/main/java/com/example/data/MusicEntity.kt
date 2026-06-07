package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val url: String,
    val artworkUrl: String,
    val durationSec: Int,
    val lyrics: String,
    val isDownloaded: Boolean = false,
    val localPath: String? = null,
    val category: String = "Popular"
)

@Entity(tableName = "sync_logs")
data class SyncLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val songId: String,
    val songTitle: String,
    val platform: String, // "Chrome macOS", "Windows PC", "Browser Dev", etc.
    val direction: String  // "Mobile ➔ Desktop" or "Desktop ➔ Mobile"
)
