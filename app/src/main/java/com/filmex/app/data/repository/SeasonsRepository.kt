package com.filmex.app.data.repository

import com.filmex.app.data.model.Episode
import com.filmex.app.data.model.Season
import com.filmex.app.data.model.Source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SeasonsRepository : BaseRepository() {
    private val BASE_URL = "https://server-hi-speed-iran.info/api/season/by/serie"
    
    suspend fun getSeasons(seriesId: Int, strict: Boolean = false): List<Season> {
        return withContext(Dispatchers.IO) {
            try {
                val url = "$BASE_URL/$seriesId/$API_KEY/"
                
                val jsonData = executeRequest(url) { Request.Builder().url(it).build() }
                
                val list = parseSeasons(jsonData)
                if (strict) {
                    val raw = JSONArray(jsonData)
                    require(list.size == raw.length() && list.indices.all { i ->
                        val rows = raw.getJSONObject(i).getJSONArray("episodes")
                        list[i].episodes.size == (0 until rows.length()).count {
                            !rows.getJSONObject(it).isTrailerRow()
                        }
                    })
                }
                list
            } catch (e: Exception) {
                throw Exception("Error fetching seasons: ${e.message}")
            }
        }
    }
    
    private fun parseSeasons(jsonData: String): List<Season> {
        val seasons = mutableListOf<Season>()
        val jsonArray = JSONArray(jsonData)
        
        for (i in 0 until jsonArray.length()) {
            try {
                val seasonObj = jsonArray.getJSONObject(i)
                val season = parseSeason(seasonObj)
                seasons.add(season)
            } catch (e: Exception) {
                // Skip seasons that fail to parse
                continue
            }
        }
        
        return seasons
    }
    
    private fun JSONObject.isTrailerRow(): Boolean {
        val label = optString("title").trim().lowercase().replace('ي','ی')
        return optBoolean("is_trailer") || label in setOf("تیزر", "پیش نمایش", "پیش‌نمایش",
            "تریلر", "trailer", "teaser", "preview") ||
            (optJSONArray("sources")?.let { rows ->
                rows.length() > 0 && (0 until rows.length()).all { rows.optJSONObject(it)?.isPreviewSource() == true }
            } == true && videoPreview() != null)
    }

    internal fun parseSeason(seasonObj: JSONObject): Season {
        val rows = seasonObj.optJSONArray("episodes")
        val clip = (0 until (rows?.length() ?: 0)).asSequence().mapNotNull { rows?.optJSONObject(it) }
            .filter { it.isTrailerRow() }.mapNotNull { it.videoPreview(trailerRow = true) }.firstOrNull()
        return Season(
            trailer = seasonObj.videoPreview() ?: clip,
            id = seasonObj.optInt("id", 0),
            title = seasonObj.optString("title", "Unknown Season"),
            episodes = try {
                parseEpisodes(seasonObj.getJSONArray("episodes"))
            } catch (e: Exception) {
                emptyList()
            }
        )
    }
    
    private fun parseEpisodes(episodesArray: JSONArray): List<Episode> {
        val episodes = mutableListOf<Episode>()
        for (i in 0 until episodesArray.length()) {
            try {
                val episodeObj = episodesArray.getJSONObject(i)
                if (episodeObj.isTrailerRow()) continue
                episodes.add(
                    Episode(
                        id = episodeObj.optInt("id", 0),
                        title = episodeObj.optString("title", "Episode ${i + 1}"),
                        description = episodeObj.optString("description", ""),
                        trailer = episodeObj.videoPreview(),
            duration = episodeObj.optString("duration", null).takeIf { it != "null" },
                        image = episodeObj.optString("image", ""),
                        sources = try {
                            parseSources(episodeObj.getJSONArray("sources"))
                        } catch (e: Exception) {
                            emptyList()
                        }
                    )
                )
            } catch (e: Exception) {
                // Skip episodes that fail to parse
                continue
            }
        }
        return episodes
    }
    
    private fun parseSources(sourcesArray: JSONArray): List<Source> {
        val sources = mutableListOf<Source>()
        for (i in 0 until sourcesArray.length()) {
            try {
                val sourceObj = sourcesArray.getJSONObject(i)
                if (sourceObj.isPreviewSource()) continue
                sources.add(
                    Source(
                        id = sourceObj.optInt("id", 0),
                        quality = sourceObj.optString("quality", "Unknown"),
                        type = sourceObj.optString("type", "Unknown"),
                        url = sourceObj.optString("url", "")
                    )
                )
            } catch (e: Exception) {
                // Skip sources that fail to parse
                continue
            }
        }
        return sources
    }
}
