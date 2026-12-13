package com.liquidgeo.app.ui.map

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.liquidgeo.app.data.model.MapTileSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class MapTileCache(context: Context) {
    private val diskDir = File(context.cacheDir, "map_tiles").apply { mkdirs() }
    private val memCache = object : LruCache<String, ImageBitmap>(180) {}
    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    private val semaphore = Semaphore(6)

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun getCached(source: MapTileSource, z: Int, x: Int, y: Int): ImageBitmap? {
        return memCache.get(key(source, z, x, y))
    }

    suspend fun loadTile(source: MapTileSource, z: Int, x: Int, y: Int): ImageBitmap? {
        val k = key(source, z, x, y)
        memCache.get(k)?.let { return it }
        if (!inFlight.add(k)) return null

        return try {
            withContext(Dispatchers.IO) {
                semaphore.withPermit {
                    val diskFile = File(diskDir, "${source.id}_${z}_${x}_${y}.png")
                    val bytes = if (diskFile.exists() && diskFile.length() > 100L) {
                        runCatching { diskFile.readBytes() }.getOrNull()
                    } else {
                        null
                    } ?: fetchRemote(tileUrl(source, z, x, y))?.also { raw ->
                        runCatching { diskFile.writeBytes(raw) }
                    }

                    bytes?.let { raw ->
                        BitmapFactory.decodeByteArray(raw, 0, raw.size)?.asImageBitmap()?.also { bmp ->
                            memCache.put(k, bmp)
                        }
                    }
                }
            }
        } finally {
            inFlight.remove(k)
        }
    }

    private fun fetchRemote(url: String): ByteArray? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Simulation/1.0 (Android)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.bytes() else null
            }
        }.getOrNull()
    }

    private fun tileUrl(source: MapTileSource, z: Int, x: Int, y: Int): String {
        val subIdx = ((x + y) and 3)
        return when (source) {
            MapTileSource.AMAP_VECTOR -> {
                val node = (subIdx % 4) + 1
                "https://webrd0$node.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=2&style=8&x=$x&y=$y&z=$z"
            }
            MapTileSource.CARTO_LIGHT -> {
                val sub = charArrayOf('a', 'b', 'c', 'd')[subIdx]
                "https://$sub.basemaps.cartocdn.com/light_all/$z/$x/$y@2x.png"
            }
            MapTileSource.CARTO_DARK -> {
                val sub = charArrayOf('a', 'b', 'c', 'd')[subIdx]
                "https://$sub.basemaps.cartocdn.com/dark_all/$z/$x/$y@2x.png"
            }
            MapTileSource.OSM_STANDARD -> {
                val sub = charArrayOf('a', 'b', 'c')[((x + y) and 3) % 3]
                "https://$sub.tile.openstreetmap.org/$z/$x/$y.png"
            }
        }
    }

    private fun key(source: MapTileSource, z: Int, x: Int, y: Int): String = "${source.id}:$z:$x:$y"
}
