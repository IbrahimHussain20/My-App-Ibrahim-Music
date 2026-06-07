package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class MusicRepository(private val musicDao: MusicDao) {

    val allSongs: Flow<List<SongEntity>> = musicDao.getAllSongs()
    val downloadedSongs: Flow<List<SongEntity>> = musicDao.getDownloadedSongs()
    val syncLogs: Flow<List<SyncLog>> = musicDao.getSyncLogs()

    suspend fun getSongById(id: String): SongEntity? = musicDao.getSongById(id)

    suspend fun insertSong(song: SongEntity) = musicDao.insertSong(song)

    suspend fun insertSyncLog(log: SyncLog) = musicDao.insertSyncLog(log)

    suspend fun clearSyncLogs() = musicDao.clearSyncLogs()

    // Prepopulate database with gorgeous default custom songs if empty
    suspend fun prepopulateIfEmpty() {
        val currentSongs = allSongs.first()
        if (currentSongs.isEmpty()) {
            val defaults = listOf(
                SongEntity(
                    id = "song_sunset",
                    title = "Sunset Chill",
                    artist = "Lofi Wave",
                    album = "Golden Hour Session",
                    url = "https://assets.mixkit.co/music/preview/mixkit-sunset-play-1011.mp3",
                    artworkUrl = "https://images.unsplash.com/photo-1518173946687-a4c8a3833923?q=80&w=400",
                    durationSec = 153,
                    lyrics = "[00:05] Sunset fades into golden lines...\n[00:15] Driving into the twilight sky...\n[00:30] Golden hours slip away...\n[01:00] Beautiful memories we made today...\n[01:30] Feeling the peace of the lofi sounds...\n[02:00] Best dreams are found when we are unwinding.",
                    category = "Chill"
                ),
                SongEntity(
                    id = "song_ambient",
                    title = "Solace Calm",
                    artist = "Aero Ambient",
                    album = "Ethereal Walks",
                    url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                    artworkUrl = "https://images.unsplash.com/photo-1494905998402-395d579af36f?q=80&w=400",
                    durationSec = 372,
                    lyrics = "[00:00] (Instrumental - Deep Ambient Synth Meditation)\n[01:00] Drift into tranquility...\n[02:00] Let your mind float away...",
                    category = "Relax"
                ),
                SongEntity(
                    id = "song_synth",
                    title = "Future Glide",
                    artist = "Neon Skyline",
                    album = "Cyber Retro 1984",
                    url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                    artworkUrl = "https://images.unsplash.com/photo-1515462277126-270d878326e5?q=80&w=400",
                    durationSec = 423,
                    lyrics = "[00:00] (Neon Beats rising)\n[00:45] Retro futuristic synthesizers in overdrive\n[01:30] Feel the digital heat of the grid!",
                    category = "Electronic"
                ),
                SongEntity(
                    id = "song_acoustic",
                    title = "Rustic Pines",
                    artist = "Wind & Meadow",
                    album = "Timberland Tales",
                    url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                    artworkUrl = "https://images.unsplash.com/photo-1459749411175-04bf5292ceea?q=80&w=400",
                    durationSec = 304,
                    lyrics = "[00:00] (Rustic acoustic guitar plucking)\n[00:30] Whispering wind through green pine needles...\n[01:15] Firewood crackles under starry skies.",
                    category = "Acoustic"
                ),
                SongEntity(
                    id = "song_urban",
                    title = "Midnight Café",
                    artist = "Street Jazz Duo",
                    album = "Rainy Day Corner",
                    url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
                    artworkUrl = "https://images.unsplash.com/photo-1519608487953-e999c86e7455?q=80&w=400",
                    durationSec = 282,
                    lyrics = "[00:00] (Warm keyboard Rhodes & electric bass intro)\n[00:40] Steamy warm espresso, neon reflection in puddles\n[01:40] Jazz notes echoing through historical corridors.",
                    category = "Chill"
                ),
                SongEntity(
                    id = "song_dream",
                    title = "Cloud Surfer",
                    artist = "Sky Flight",
                    album = "Daydreamer",
                    url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3",
                    artworkUrl = "https://images.unsplash.com/photo-1534796636912-3b95b3ab5986?q=80&w=400",
                    durationSec = 345,
                    lyrics = "[00:00] (Dreamy guitar reverb pad)\n[01:10] Soaring above fluffy pink cotton candy clouds\n[02:30] Gliding effortlessly on cool high-altitude currents.",
                    category = "Dreamy"
                )
            )
            musicDao.insertSongs(defaults)
        }
    }

    // Direct background safe file downloader
    suspend fun downloadSong(
        context: Context,
        song: SongEntity,
        onProgress: (Float) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val urlSpec = URL(song.url)
            val connection = urlSpec.openConnection() as HttpURLConnection
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.connect()

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val fileLength = connection.contentLength
                val inputStream = connection.inputStream
                val cacheDir = File(context.filesDir, "cached_music")
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }
                val cacheFile = File(cacheDir, "${song.id}.mp3")
                val outputStream = FileOutputStream(cacheFile)

                val data = ByteArray(4096)
                var total: Long = 0
                var count: Int
                while (inputStream.read(data).also { count = it } != -1) {
                    total += count
                    if (fileLength > 0) {
                        val progress = total.toFloat() / fileLength.toFloat()
                        withContext(Dispatchers.Main) {
                            onProgress(progress)
                        }
                    }
                    outputStream.write(data, 0, count)
                }

                outputStream.flush()
                outputStream.close()
                inputStream.close()

                // Update database
                musicDao.updateDownloadState(song.id, true, cacheFile.absolutePath)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun deleteOfflineCache(context: Context, song: SongEntity) = withContext(Dispatchers.IO) {
        try {
            val cacheFile = File(context.filesDir, "cached_music/${song.id}.mp3")
            if (cacheFile.exists()) {
                cacheFile.delete()
            }
            musicDao.updateDownloadState(song.id, false, null)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
