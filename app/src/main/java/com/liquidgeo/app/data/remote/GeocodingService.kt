package com.liquidgeo.app.data.remote

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class PlaceSearchResult(
    val displayName: String,
    val wgsLat: Double,
    val wgsLng: Double,
    val type: String
)

private data class NominatimDto(
    val display_name: String? = null,
    val lat: String? = null,
    val lon: String? = null,
    val type: String? = null
)

private data class PhotonResponse(
    val features: List<PhotonFeature>? = null
)

private data class PhotonFeature(
    val geometry: PhotonGeometry? = null,
    val properties: PhotonProps? = null
)

private data class PhotonGeometry(
    val coordinates: List<Double>? = null
)

private data class PhotonProps(
    val name: String? = null,
    val city: String? = null,
    val state: String? = null,
    val country: String? = null,
    val street: String? = null,
    val osm_value: String? = null
)

private data class OpenMeteoResponse(
    val results: List<OpenMeteoDto>? = null
)

private data class OpenMeteoDto(
    val name: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val country: String? = null,
    val admin1: String? = null,
    val admin2: String? = null
)

/**
 * Multi-engine fast geocoding service combining:
 * 1) Instant local city/landmark index (0 ms)
 * 2) In-memory query cache
 * 3) Parallel race across Photon, Open-Meteo Geocoding, and Nominatim
 */
object GeocodingService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(3500, TimeUnit.MILLISECONDS)
        .readTimeout(4500, TimeUnit.MILLISECONDS)
        .build()

    private val gson = Gson()
    private val queryCache = ConcurrentHashMap<String, List<PlaceSearchResult>>()

    fun instantLocalMatch(query: String): List<PlaceSearchResult> {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) return emptyList()
        return BUILTIN_PLACES.filter {
            it.displayName.lowercase().contains(clean)
        }.take(6)
    }

    suspend fun searchAddress(query: String): Result<List<PlaceSearchResult>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext Result.success(emptyList())

        queryCache[clean.lowercase()]?.let { cached ->
            return@withContext Result.success(cached)
        }

        val localMatches = instantLocalMatch(clean)

        val onlineList = runCatching {
            coroutineScope {
                val dPhoton = async { queryPhoton(clean) }
                val dMeteo = async { queryOpenMeteo(clean) }
                val dNominatim = async { queryNominatim(clean) }

                val candidates = listOf(dPhoton, dMeteo, dNominatim)
                var best: List<PlaceSearchResult> = emptyList()

                // Race for first non-empty result, checking remaining ones if first was empty
                val remaining = candidates.toMutableList()
                while (remaining.isNotEmpty() && best.isEmpty()) {
                    val (finished, res) = select {
                        remaining.forEach { def ->
                            def.onAwait { list -> def to list }
                        }
                    }
                    remaining.remove(finished)
                    if (res.isNotEmpty()) {
                        best = res
                    }
                }
                candidates.forEach { it.cancel() }
                best
            }
        }.getOrDefault(emptyList())

        val merged = (onlineList + localMatches)
            .distinctBy { "${(it.wgsLat * 1000).toInt()}_${(it.wgsLng * 1000).toInt()}" }
            .take(8)

        if (merged.isNotEmpty()) {
            queryCache[clean.lowercase()] = merged
            Result.success(merged)
        } else {
            Result.success(emptyList())
        }
    }

    private fun queryPhoton(query: String): List<PlaceSearchResult> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://photon.komoot.io/api/?q=$encoded&limit=8"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Simulation-Android/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            val parsed = gson.fromJson(body, PhotonResponse::class.java) ?: return emptyList()
            parsed.features.orEmpty().mapNotNull { f ->
                val coords = f.geometry?.coordinates
                val props = f.properties
                if (coords == null || coords.size < 2 || props == null) return@mapNotNull null
                val lng = coords[0]
                val lat = coords[1]
                val label = listOfNotNull(props.name, props.street, props.city, props.state, props.country)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(" · ")
                if (label.isNotBlank()) {
                    PlaceSearchResult(label, lat, lng, props.osm_value ?: "place")
                } else null
            }
        }
    }.getOrDefault(emptyList())

    private fun queryOpenMeteo(query: String): List<PlaceSearchResult> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=zh&format=json"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Simulation-Android/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            val parsed = gson.fromJson(body, OpenMeteoResponse::class.java) ?: return emptyList()
            parsed.results.orEmpty().mapNotNull { dto ->
                val lat = dto.latitude
                val lng = dto.longitude
                val name = dto.name
                if (lat == null || lng == null || name.isNullOrBlank()) return@mapNotNull null
                val full = listOfNotNull(name, dto.admin2, dto.admin1, dto.country)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(" · ")
                PlaceSearchResult(full, lat, lng, "city")
            }
        }
    }.getOrDefault(emptyList())

    private fun queryNominatim(query: String): List<PlaceSearchResult> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=jsonv2&limit=6&accept-language=zh-CN,en"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Simulation-Android/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            val type = object : TypeToken<List<NominatimDto>>() {}.type
            val items: List<NominatimDto> = gson.fromJson(body, type) ?: return emptyList()
            items.mapNotNull { dto ->
                val lat = dto.lat?.toDoubleOrNull()
                val lng = dto.lon?.toDoubleOrNull()
                val name = dto.display_name?.trim()
                if (lat != null && lng != null && !name.isNullOrBlank()) {
                    PlaceSearchResult(name, lat, lng, dto.type ?: "place")
                } else null
            }
        }
    }.getOrDefault(emptyList())

    private val BUILTIN_PLACES = listOf(
        PlaceSearchResult("北京 · 天安门广场", 39.908823, 116.397470, "landmark"),
        PlaceSearchResult("北京 · 中关村软件园", 40.049310, 116.298120, "tech"),
        PlaceSearchResult("北京 · 北京南站", 39.865020, 116.378880, "station"),
        PlaceSearchResult("北京 · 首都国际机场", 40.079857, 116.603112, "airport"),
        PlaceSearchResult("上海 · 陆家嘴金融中心", 31.239666, 121.499763, "landmark"),
        PlaceSearchResult("上海 · 外滩", 31.240020, 121.490590, "landmark"),
        PlaceSearchResult("上海 · 虹桥火车站", 31.194060, 121.320450, "station"),
        PlaceSearchResult("上海 · 浦东国际机场", 31.144344, 121.808273, "airport"),
        PlaceSearchResult("广州 · 珠江新城 / 广州塔", 23.106470, 113.324460, "landmark"),
        PlaceSearchResult("广州 · 白云国际机场", 23.392436, 113.298786, "airport"),
        PlaceSearchResult("深圳 · 市民中心", 22.543099, 114.057868, "landmark"),
        PlaceSearchResult("深圳 · 南山科技园", 22.540560, 113.946240, "tech"),
        PlaceSearchResult("深圳 · 深圳北站", 22.609720, 114.029160, "station"),
        PlaceSearchResult("杭州 · 西湖断桥", 30.259610, 120.151090, "landmark"),
        PlaceSearchResult("杭州 · 杭州东站", 30.291080, 120.212810, "station"),
        PlaceSearchResult("成都 · 天府广场", 30.657400, 104.065800, "landmark"),
        PlaceSearchResult("成都 · 春熙路", 30.655810, 104.079320, "landmark"),
        PlaceSearchResult("南京 · 新街口", 32.041800, 118.784130, "landmark"),
        PlaceSearchResult("武汉 · 黄鹤楼 / 武昌", 30.544670, 114.302550, "landmark"),
        PlaceSearchResult("西安 · 钟楼", 34.259460, 108.947020, "landmark"),
        PlaceSearchResult("重庆 · 解放碑", 29.557230, 106.577040, "landmark"),
        PlaceSearchResult("苏州 · 苏州中心 / 金鸡湖", 31.318960, 120.674980, "landmark"),
        PlaceSearchResult("天津 · 天津之眼", 39.153640, 117.185600, "landmark"),
        PlaceSearchResult("长沙 · 五一广场", 28.194550, 112.976540, "landmark"),
        PlaceSearchResult("郑州 · 郑东新区 CBD", 34.773150, 113.736420, "landmark"),
        PlaceSearchResult("青岛 · 五四广场", 36.063190, 120.380280, "landmark"),
        PlaceSearchResult("厦门 · 鼓浪屿 / 中山路", 24.448160, 118.067250, "landmark"),
        PlaceSearchResult("昆明 · 南屏街", 25.037280, 102.712480, "landmark"),
        PlaceSearchResult("合肥 · 天鹅湖", 31.816520, 117.224810, "landmark"),
        PlaceSearchResult("福州 · 三坊七巷", 26.084020, 119.295210, "landmark"),
        PlaceSearchResult("香港 · 中环", 22.281940, 114.158060, "landmark"),
        PlaceSearchResult("台北 · 台北 101", 25.033964, 121.564468, "landmark"),
        PlaceSearchResult("东京 · 东京站", 35.681236, 139.767125, "station"),
        PlaceSearchResult("新加坡 · 滨海湾", 1.283400, 103.860700, "landmark"),
        PlaceSearchResult("伦敦 · 特拉法加广场", 51.508039, -0.128069, "landmark"),
        PlaceSearchResult("纽约 · 时代广场", 40.758896, -73.985130, "landmark")
    )
}
