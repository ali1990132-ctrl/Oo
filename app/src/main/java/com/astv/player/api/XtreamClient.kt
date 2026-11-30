package com.astv.player.api

import com.astv.player.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Minimal Xtream Codes API client.
 * Talks to a standard Xtream-compatible panel via player_api.php.
 * Host/username/password all come from what the user types on the login screen.
 */
class XtreamClient(
    private var host: String,
    private val username: String,
    private val password: String
) {

    private val gson = Gson()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    init {
        host = host.trim().trimEnd('/')
        if (!host.startsWith("http://") && !host.startsWith("https://")) {
            host = "http://$host"
        }
    }

    private fun base(action: String? = null, extra: String = ""): String {
        val b = "$host/player_api.php?username=$username&password=$password"
        return if (action != null) "$b&action=$action$extra" else b
    }

    private fun get(url: String): String {
        val req = Request.Builder().url(url).get().build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw ApiException("HTTP ${resp.code}")
            return resp.body?.string() ?: throw ApiException("Empty response")
        }
    }

    fun login(): LoginResponse {
        val body = get(base())
        return gson.fromJson(body, LoginResponse::class.java)
            ?: throw ApiException("Invalid server response")
    }

    fun getLiveCategories(): List<Category> =
        parseList(get(base("get_live_categories")))

    fun getLiveStreams(categoryId: String? = null): List<LiveStream> {
        val extra = if (categoryId != null) "&category_id=$categoryId" else ""
        return parseList(get(base("get_live_streams", extra)))
    }

    fun getVodCategories(): List<Category> =
        parseList(get(base("get_vod_categories")))

    fun getVodStreams(categoryId: String? = null): List<VodStream> {
        val extra = if (categoryId != null) "&category_id=$categoryId" else ""
        return parseList(get(base("get_vod_streams", extra)))
    }

    fun getSeriesCategories(): List<Category> =
        parseList(get(base("get_series_categories")))

    fun getSeries(categoryId: String? = null): List<SeriesItem> {
        val extra = if (categoryId != null) "&category_id=$categoryId" else ""
        return parseList(get(base("get_series", extra)))
    }

    fun getSeriesInfo(seriesId: Int): SeriesInfoResponse {
        val body = get(base("get_series_info", "&series_id=$seriesId"))
        return gson.fromJson(body, SeriesInfoResponse::class.java)
            ?: throw ApiException("Invalid server response")
    }

    fun liveStreamUrl(streamId: Int, ext: String = "m3u8"): String =
        "$host/live/$username/$password/$streamId.$ext"

    fun vodStreamUrl(streamId: Int, ext: String): String =
        "$host/movie/$username/$password/$streamId.$ext"

    fun seriesEpisodeUrl(episodeId: String, ext: String): String =
        "$host/series/$username/$password/$episodeId.$ext"

    private inline fun <reified T> parseList(body: String): List<T> {
        val type = TypeToken.getParameterized(List::class.java, T::class.java).type
        return try {
            gson.fromJson(body, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}

class ApiException(message: String) : Exception(message)
