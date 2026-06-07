package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiLoader {
    private const val TAG = "GeminiLoader"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun getRecommendations(mood: String, recentArtists: List<String>): List<SongEntity> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API Key is empty or placeholder, using offline fallbacks")
            return@withContext getLocalFallbackRecommendations(mood)
        }

        val prompt = """
            You are a YouTube Music personalized music recommendations engine.
            The user wants music recommendations for the mood: "$mood".
            Their recently listened artists are: ${recentArtists.joinToString()}.
            
            Recommend 4 fresh songs that fit this exact vibe perfectly. 
            Provide the list in a strict JSON array format of objects, where each object contains:
              - "title": (String) A creative song title fitting the mood.
              - "artist": (String) A realistic matching artist name.
              - "album": (String) A creative album title.
              - "durationSec": (Integer duration between 120 and 360 seconds).
              - "category": (String, use "$mood").
            
            Strictly return a raw JSON array. DO NOT wrap it in ```json blocks or other text.
            Example:
            [
              {
                "title": "Midnight Chill",
                "artist": "Vibe Architect",
                "album": "Dreamscape",
                "durationSec": 180,
                "category": "$mood"
              }
            ]
        """.trimIndent()

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.7)
            })
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = jsonRequest.toString().toRequestBody(mediaType)
        
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Gemini API Call failed: Code ${response.code} - ${response.message}")
                    return@withContext getLocalFallbackRecommendations(mood)
                }
                
                val responseBodyStr = response.body?.string() ?: return@withContext getLocalFallbackRecommendations(mood)
                Log.d(TAG, "Gemini Response: $responseBodyStr")
                
                val responseJson = JSONObject(responseBodyStr)
                val candidates = responseJson.optJSONArray("candidates")
                val firstCandidate = candidates?.optJSONObject(0)
                val content = firstCandidate?.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                val firstPart = parts?.optJSONObject(0)
                val textResponse = firstPart?.optString("text") ?: ""
                
                if (textResponse.trim().isEmpty()) {
                    return@withContext getLocalFallbackRecommendations(mood)
                }

                val songsList = mutableListOf<SongEntity>()
                val jsonArray = JSONArray(textResponse.trim())
                
                // We have a selection of streamable MP3 URLs that we assign to generated recommendations
                // so the user can play them for real!
                val sampleUrls = listOf(
                    "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-6.mp3",
                    "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3",
                    "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
                    "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3",
                    "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3"
                )
                
                val sampleArtwork = listOf(
                    "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?q=80&w=400", // Retro mic
                    "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?q=80&w=400", // DJ controller
                    "https://images.unsplash.com/photo-1487180142328-054b783fc471?q=80&w=400", // Vinyl record
                    "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?q=80&w=400"  // Concert lights
                )

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val title = obj.getString("title")
                    val artist = obj.getString("artist")
                    val album = obj.optString("album", "AI Session")
                    val durationSec = obj.optInt("durationSec", 185)
                    val category = obj.optString("category", mood)
                    
                    val songId = "ai_rec_" + Math.abs((title + artist).hashCode())
                    val streamUrl = sampleUrls[i % sampleUrls.size]
                    val artUrl = sampleArtwork[i % sampleArtwork.size]
                    
                    songsList.add(
                        SongEntity(
                            id = songId,
                            title = title,
                            artist = artist,
                            album = album,
                            url = streamUrl,
                            artworkUrl = artUrl,
                            durationSec = durationSec,
                            lyrics = "[00:05] (This recommendation was tailored by Gemini for theme: ${mood})\n[00:15] Listening to the rhythmic waves of $title...\n[00:45] Enjoying your personalized $category soundtrack.\n[02:00] Perfect acoustic balance designed for you.",
                            isDownloaded = false,
                            localPath = null,
                            category = category
                        )
                    )
                }
                songsList
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error executing recommended songs parsing", e)
            getLocalFallbackRecommendations(mood)
        }
    }

    private fun getLocalFallbackRecommendations(mood: String): List<SongEntity> {
        val list = mutableListOf<SongEntity>()
        // Return highly descriptive fallback recommendations matching the user mood
        val sampleUrls = listOf(
            "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-6.mp3",
            "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3",
            "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
            "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3"
        )
        val artworks = listOf(
            "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?q=80&w=400",
            "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?q=80&w=400",
            "https://images.unsplash.com/photo-1487180142328-054b783fc471?q=80&w=400",
            "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?q=80&w=400"
        )

        when (mood.lowercase()) {
            "energetic", "workout" -> {
                list.add(SongEntity("rec_e1", "High Volt Groove", "Astro Synth", "Neon Dynamo", sampleUrls[0], artworks[1], 195, "[00:10] (Energize vibe auto-play active)\n[00:40] Pounding synthesized bassline sets the flow...", category = mood))
                list.add(SongEntity("rec_e2", "Power Strut", "Volt Brigade", "Beat Arsenal", sampleUrls[1], artworks[3], 215, "[00:12] Heartbeat synchronized with continuous melody...", category = mood))
            }
            "focus", "study" -> {
                list.add(SongEntity("rec_f1", "Bibliophile Chill", "Lofi Librarian", "Overdue Books", sampleUrls[2], artworks[0], 240, "[00:00] (Rain drops pattering softly outside library)\n[01:00] Study concentration loops actively...", category = mood))
                list.add(SongEntity("rec_f2", "Theta Waves", "Neuro Ambient", "Brain Hack Series", sampleUrls[3], artworks[2], 290, "[00:00] (Theta sound waves layered over slow rhythm)\n[02:00] Relaxing cerebral frequency active.", category = mood))
            }
            else -> { // Default is standard Chill Lofi
                list.add(SongEntity("rec_c1", "Rainy Window Corner", "Coffee Shop Pianist", "Double Espresso", sampleUrls[0], artworks[0], 180, "[00:10] Cozy coffee shop murmurs inside Rain Day...\n[00:50] Piano keys keys echoing with beautiful chords.", category = mood))
                list.add(SongEntity("rec_c2", "Sunset Horizon", "Ocean Breeze", "Coastal Cruise", sampleUrls[1], artworks[2], 220, "[00:15] Ocean waves crash softly in the background.", category = mood))
            }
        }
        return list
    }
}
