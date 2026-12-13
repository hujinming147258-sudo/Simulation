package com.liquidgeo.app.data.local

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.liquidgeo.app.data.model.GlassSettings
import com.liquidgeo.app.data.model.SavedPlace
import com.liquidgeo.app.data.model.SavedRoute
import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.Waypoint
import com.liquidgeo.app.engine.CoordConverter

class LocalGeoStore(context: Context) {
    private val prefs = context.getSharedPreferences("liquidgeo_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadGlassSettings(): GlassSettings {
        val raw = prefs.getString(KEY_GLASS_SETTINGS, null) ?: return GlassSettings()
        return runCatching { gson.fromJson(raw, GlassSettings::class.java) }.getOrNull() ?: GlassSettings()
    }

    fun saveGlassSettings(settings: GlassSettings) {
        prefs.edit().putString(KEY_GLASS_SETTINGS, gson.toJson(settings)).apply()
    }

    fun loadSimConfig(): SimulationConfig {
        val raw = prefs.getString(KEY_SIM_CONFIG, null) ?: return SimulationConfig()
        return runCatching { gson.fromJson(raw, SimulationConfig::class.java) }.getOrNull() ?: SimulationConfig()
    }

    fun saveSimConfig(config: SimulationConfig) {
        prefs.edit().putString(KEY_SIM_CONFIG, gson.toJson(config)).apply()
    }

    fun loadSavedPlaces(): List<SavedPlace> {
        val raw = prefs.getString(KEY_SAVED_PLACES, null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultPlaces()
            saveSavedPlaces(defaults)
            return defaults
        }
        val type = object : TypeToken<List<SavedPlace>>() {}.type
        return runCatching<List<SavedPlace>> { gson.fromJson(raw, type) }.getOrNull() ?: defaultPlaces()
    }

    fun saveSavedPlaces(places: List<SavedPlace>) {
        prefs.edit().putString(KEY_SAVED_PLACES, gson.toJson(places)).apply()
    }

    fun loadSavedRoutes(): List<SavedRoute> {
        val raw = prefs.getString(KEY_SAVED_ROUTES, null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultRoutes()
            saveSavedRoutes(defaults)
            return defaults
        }
        val type = object : TypeToken<List<SavedRoute>>() {}.type
        return runCatching<List<SavedRoute>> { gson.fromJson(raw, type) }.getOrNull() ?: defaultRoutes()
    }

    fun saveSavedRoutes(routes: List<SavedRoute>) {
        prefs.edit().putString(KEY_SAVED_ROUTES, gson.toJson(routes)).apply()
    }

    private fun defaultPlaces(): List<SavedPlace> = listOf(
        SavedPlace(name = "北京 · 天安门广场", category = "华北测试点", wgsLat = 39.908823, wgsLng = 116.397470, altitudeMeters = 45.0),
        SavedPlace(name = "上海 · 陆家嘴中心", category = "华东测试点", wgsLat = 31.239666, wgsLng = 121.499763, altitudeMeters = 12.0),
        SavedPlace(name = "深圳 · 市民中心", category = "华南测试点", wgsLat = 22.543099, wgsLng = 114.057868, altitudeMeters = 18.0),
        SavedPlace(name = "杭州 · 西湖断桥", category = "华东测试点", wgsLat = 30.259610, wgsLng = 120.151090, altitudeMeters = 24.0),
        SavedPlace(name = "成都 · 天府广场", category = "西南测试点", wgsLat = 30.657400, wgsLng = 104.065800, altitudeMeters = 502.0),
        SavedPlace(name = "东京 · 东京站丸之内", category = "国际测试点", wgsLat = 35.681236, wgsLng = 139.767125, altitudeMeters = 8.0)
    )

    private fun defaultRoutes(): List<SavedRoute> {
        val loopWaypoints = listOf(
            Waypoint(name = "起点 · 午门南侧", wgsLat = 39.911400, wgsLng = 116.397020, altitudeMeters = 46.0),
            Waypoint(name = "东华门外环路", wgsLat = 39.914250, wgsLng = 116.403600, altitudeMeters = 47.0),
            Waypoint(name = "东长安街节点", wgsLat = 39.907800, wgsLng = 116.404100, altitudeMeters = 45.0),
            Waypoint(name = "广场东侧回环", wgsLat = 39.907100, wgsLng = 116.397400, altitudeMeters = 44.0)
        )
        val total = computeRouteDistance(loopWaypoints)
        return listOf(
            SavedRoute(
                name = "城市矩形巡航示例 (约 ${(total / 1000.0).let { String.format("%.2f", it) }} km)",
                waypoints = loopWaypoints,
                totalDistanceMeters = total
            )
        )
    }

    companion object {
        private const val KEY_GLASS_SETTINGS = "glass_settings_v1"
        private const val KEY_SIM_CONFIG = "sim_config_v1"
        private const val KEY_SAVED_PLACES = "saved_places_v1"
        private const val KEY_SAVED_ROUTES = "saved_routes_v1"

        fun computeRouteDistance(waypoints: List<Waypoint>): Double {
            if (waypoints.size < 2) return 0.0
            var total = 0.0
            for (i in 0 until waypoints.size - 1) {
                total += CoordConverter.haversineDistanceMeters(
                    waypoints[i].wgsLat, waypoints[i].wgsLng,
                    waypoints[i + 1].wgsLat, waypoints[i + 1].wgsLng
                )
            }
            return total
        }
    }
}
