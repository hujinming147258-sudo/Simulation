package com.liquidgeo.app.data.model

import androidx.compose.ui.graphics.Color
import java.util.UUID

data class ThemePalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val subSurfaceBg: Color,
    val borderColor: Color,
    val accent: Color
)

enum class ThemePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val subSurfaceBg: Color,
    val borderColor: Color,
    val accent: Color
) {
    SKY_GLASS(
        id = "sky_glass",
        title = "素雅云白",
        subtitle = "清爽极简护眼纸感",
        isDark = false,
        bgTop = Color(0xFFF3F4F7),
        bgMid = Color(0xFFF3F4F7),
        bgBottom = Color(0xFFEEEFF3),
        cardBg = Color(0xFFFFFFFF),
        subSurfaceBg = Color(0xFFF1F3F6),
        borderColor = Color(0xFFE3E6EC),
        accent = Color(0xFF2563EB)
    ),
    AURORA_MINT(
        id = "aurora_mint",
        title = "护眼青竹",
        subtitle = "柔和豆绿舒缓阅读",
        isDark = false,
        bgTop = Color(0xFFEFF4F0),
        bgMid = Color(0xFFEFF4F0),
        bgBottom = Color(0xFFE9F0EB),
        cardBg = Color(0xFFFAFCFA),
        subSurfaceBg = Color(0xFFE9F1EB),
        borderColor = Color(0xFFD9E5DC),
        accent = Color(0xFF1F7A5A)
    ),
    SUNSET_AMBER(
        id = "sunset_amber",
        title = "暖阳米纸",
        subtitle = "温润低蓝光护眼色调",
        isDark = false,
        bgTop = Color(0xFFF6F1E8),
        bgMid = Color(0xFFF6F1E8),
        bgBottom = Color(0xFFF1EAE0),
        cardBg = Color(0xFFFFFDF9),
        subSurfaceBg = Color(0xFFF4EDE1),
        borderColor = Color(0xFFE7DDD0),
        accent = Color(0xFFC86428)
    ),
    MIDNIGHT_AURORA(
        id = "midnight_aurora",
        title = "暗夜石墨",
        subtitle = "沉稳深灰夜间护眼",
        isDark = true,
        bgTop = Color(0xFF0E1117),
        bgMid = Color(0xFF0E1117),
        bgBottom = Color(0xFF12161F),
        cardBg = Color(0xFF181C24),
        subSurfaceBg = Color(0xFF212733),
        borderColor = Color(0xFF2A3140),
        accent = Color(0xFF4C8BF5)
    ),
    SAKURA_PRISM(
        id = "sakura_prism",
        title = "莫兰迪灰蓝",
        subtitle = "沉静学院莫兰迪色调",
        isDark = false,
        bgTop = Color(0xFFECEFF4),
        bgMid = Color(0xFFECEFF4),
        bgBottom = Color(0xFFE5E9F0),
        cardBg = Color(0xFFFAFBFD),
        subSurfaceBg = Color(0xFFE9EEF5),
        borderColor = Color(0xFFD8DFE9),
        accent = Color(0xFF4A6FA5)
    );

    fun paletteFor(darkMode: Boolean): ThemePalette = when (this) {
        SKY_GLASS -> if (darkMode) {
            ThemePalette(
                isDark = true,
                bgTop = Color(0xFF0E131B),
                bgMid = Color(0xFF0E131B),
                bgBottom = Color(0xFF131A26),
                cardBg = Color(0xFF18202D),
                subSurfaceBg = Color(0xFF212B3B),
                borderColor = Color(0xFF2D3A4F),
                accent = Color(0xFF60A5FA)
            )
        } else {
            ThemePalette(false, bgTop, bgMid, bgBottom, cardBg, subSurfaceBg, borderColor, accent)
        }

        AURORA_MINT -> if (darkMode) {
            ThemePalette(
                isDark = true,
                bgTop = Color(0xFF0D1612),
                bgMid = Color(0xFF0D1612),
                bgBottom = Color(0xFF111E18),
                cardBg = Color(0xFF16251F),
                subSurfaceBg = Color(0xFF1F322A),
                borderColor = Color(0xFF2B4339),
                accent = Color(0xFF34D399)
            )
        } else {
            ThemePalette(false, bgTop, bgMid, bgBottom, cardBg, subSurfaceBg, borderColor, accent)
        }

        SUNSET_AMBER -> if (darkMode) {
            ThemePalette(
                isDark = true,
                bgTop = Color(0xFF17130E),
                bgMid = Color(0xFF17130E),
                bgBottom = Color(0xFF1D1711),
                cardBg = Color(0xFF241D16),
                subSurfaceBg = Color(0xFF2F261D),
                borderColor = Color(0xFF3E3328),
                accent = Color(0xFFF59E0B)
            )
        } else {
            ThemePalette(false, bgTop, bgMid, bgBottom, cardBg, subSurfaceBg, borderColor, accent)
        }

        MIDNIGHT_AURORA -> if (!darkMode) {
            ThemePalette(
                isDark = false,
                bgTop = Color(0xFFEFF1F5),
                bgMid = Color(0xFFEFF1F5),
                bgBottom = Color(0xFFE7EAF0),
                cardBg = Color(0xFFFFFFFF),
                subSurfaceBg = Color(0xFFECEFF4),
                borderColor = Color(0xFFD9DFE8),
                accent = Color(0xFF3B6FD8)
            )
        } else {
            ThemePalette(true, bgTop, bgMid, bgBottom, cardBg, subSurfaceBg, borderColor, accent)
        }

        SAKURA_PRISM -> if (darkMode) {
            ThemePalette(
                isDark = true,
                bgTop = Color(0xFF10141D),
                bgMid = Color(0xFF10141D),
                bgBottom = Color(0xFF151B26),
                cardBg = Color(0xFF1B2230),
                subSurfaceBg = Color(0xFF242E40),
                borderColor = Color(0xFF313E54),
                accent = Color(0xFF7CA6E8)
            )
        } else {
            ThemePalette(false, bgTop, bgMid, bgBottom, cardBg, subSurfaceBg, borderColor, accent)
        }
    }
}

enum class AppLanguage(val code: String, val displayName: String) {
    ZH_CN("zh-CN", "简体中文"),
    ZH_TW("zh-TW", "繁體中文"),
    EN("en", "English")
}

enum class MapTileSource(val id: String, val label: String) {
    AMAP_VECTOR("amap_vec", "高德标准"),
    CARTO_LIGHT("carto_light", "OSM 浅色"),
    CARTO_DARK("carto_dark", "OSM 深色"),
    OSM_STANDARD("osm_std", "OSM 原版")
}

data class GlassSettings(
    val themeId: String = ThemePreset.SKY_GLASS.id,
    val themeDarkOverrides: Map<String, Boolean> = emptyMap(),
    val glassStrength: Float = 0.62f,
    val blurIntensity: Float = 0.60f,
    val chromaticAberration: Boolean = true,
    val sideDockRight: Boolean = false,
    val hideTopBanner: Boolean = false,
    val mapTileSourceId: String = MapTileSource.AMAP_VECTOR.id,
    val languageCode: String = AppLanguage.ZH_CN.code
) {
    fun isDarkForTheme(preset: ThemePreset): Boolean =
        themeDarkOverrides[preset.id] ?: preset.isDark

    val mapTileSource: MapTileSource
        get() = MapTileSource.entries.firstOrNull { it.id == mapTileSourceId } ?: MapTileSource.AMAP_VECTOR

    val appLanguage: AppLanguage
        get() = AppLanguage.entries.firstOrNull { it.code == languageCode } ?: AppLanguage.ZH_CN
}

enum class CoordSystem(val code: String, val label: String, val description: String) {
    WGS84("WGS84", "WGS-84", "GPS 原始国际标准坐标"),
    GCJ02("GCJ02", "GCJ-02", "国测局火星坐标 (高德/腾讯)"),
    BD09("BD09", "BD-09", "百度地图二次加密坐标")
}

enum class SimulationMode(val label: String) {
    STATIC("定点驻留"),
    ROUTE("路径巡航"),
    JOYSTICK("摇杆漫游")
}

enum class RouteLoopMode(val label: String) {
    ONCE("单次到达"),
    PING_PONG("往返折返"),
    LOOP("闭合循环")
}

enum class SpeedProfile(val label: String, val defaultMps: Float, val kmhLabel: String) {
    STATIC("静止", 0f, "0 km/h"),
    WALK("步行", 1.4f, "5.0 km/h"),
    JOG("慢跑", 2.8f, "10.1 km/h"),
    BIKE("骑行", 5.5f, "19.8 km/h"),
    DRIVE("驾车", 13.9f, "50.0 km/h"),
    HIGH_SPEED("高铁", 75.0f, "270 km/h")
}

enum class SignalEnvironment(
    val label: String,
    val baseAccuracyMeters: Float,
    val driftRadiusMeters: Float,
    val visibleSatellites: Int,
    val baseCn0: Float,
    val hdop: Float
) {
    OPEN_SKY("开阔天空", 3.5f, 1.5f, 16, 41f, 0.8f),
    URBAN_CANYON("城市楼宇", 8.5f, 3.8f, 11, 32f, 1.5f),
    INDOOR_WEAK("室内弱信号", 19.0f, 6.5f, 6, 22f, 2.7f)
}

data class LatLngPoint(
    val lat: Double,
    val lng: Double
)

data class Waypoint(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val wgsLat: Double,
    val wgsLng: Double,
    val altitudeMeters: Double = 42.0
)

data class SavedPlace(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String,
    val wgsLat: Double,
    val wgsLng: Double,
    val altitudeMeters: Double = 42.0,
    val createdAt: Long = System.currentTimeMillis()
)

data class SavedRoute(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val waypoints: List<Waypoint>,
    val totalDistanceMeters: Double,
    val createdAt: Long = System.currentTimeMillis()
)

data class SimulationConfig(
    val mode: SimulationMode = SimulationMode.STATIC,
    val targetWgsLat: Double = 39.908823,
    val targetWgsLng: Double = 116.397470,
    val baseAltitudeMeters: Double = 45.0,
    val speedMps: Float = 1.4f,
    val updateRateHz: Int = 2,
    val enableMicroDrift: Boolean = true,
    val driftRadiusMeters: Float = 2.2f,
    val enableSpeedFluctuation: Boolean = true,
    val enableTurnDeceleration: Boolean = true,
    val enableAltitudeTerrain: Boolean = true,
    val signalEnvironment: SignalEnvironment = SignalEnvironment.OPEN_SKY,
    val injectGpsProvider: Boolean = true,
    val injectNetworkProvider: Boolean = true,
    val injectFusedProvider: Boolean = true,
    val loopMode: RouteLoopMode = RouteLoopMode.LOOP,
    val waypoints: List<Waypoint> = emptyList(),
    val displayCoordSystem: CoordSystem = CoordSystem.GCJ02
)

enum class GnssConstellation(val code: String, val label: String, val colorHex: Long) {
    GPS("G", "GPS", 0xFF2563EB),
    BDS("C", "北斗 BDS", 0xFF059669),
    GLONASS("R", "GLONASS", 0xFFD97706),
    GALILEO("E", "Galileo", 0xFF7C3AED)
}

data class GnssSatellite(
    val svid: Int,
    val constellation: GnssConstellation,
    val elevationDeg: Float,
    val azimuthDeg: Float,
    val cn0DbHz: Float,
    val usedInFix: Boolean
)

data class NmeaFrame(
    val timestampMs: Long,
    val gga: String,
    val rmc: String,
    val vtg: String,
    val gsa: String
)

data class TelemetrySnapshot(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val wgsLat: Double = 39.908823,
    val wgsLng: Double = 116.397470,
    val altitudeMeters: Double = 45.0,
    val speedMps: Float = 0f,
    val bearingDeg: Float = 0f,
    val horizontalAccuracyMeters: Float = 3.5f,
    val verticalAccuracyMeters: Float = 4.2f,
    val elapsedTimeSec: Long = 0L,
    val distanceTraveledMeters: Double = 0.0,
    val routeProgressFraction: Float = 0f,
    val activeWaypointIndex: Int = 0,
    val injectedProviders: List<String> = emptyList(),
    val frameCount: Long = 0L,
    val lastError: String? = null,
    val satellites: List<GnssSatellite> = emptyList(),
    val latestNmea: NmeaFrame? = null,
    val recentTrailWgs: List<LatLngPoint> = emptyList()
)
