package com.liquidgeo.app.viewmodel

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liquidgeo.app.data.local.LocalGeoStore
import com.liquidgeo.app.data.model.AppLanguage
import com.liquidgeo.app.data.model.CoordSystem
import com.liquidgeo.app.data.model.GlassSettings
import com.liquidgeo.app.data.model.LatLngPoint
import com.liquidgeo.app.data.model.MapTileSource
import com.liquidgeo.app.data.model.RouteLoopMode
import com.liquidgeo.app.data.model.SavedPlace
import com.liquidgeo.app.data.model.SavedRoute
import com.liquidgeo.app.data.model.SignalEnvironment
import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.SimulationMode
import com.liquidgeo.app.data.model.SpeedProfile
import com.liquidgeo.app.data.model.ThemePreset
import com.liquidgeo.app.data.model.Waypoint
import com.liquidgeo.app.data.remote.GeocodingService
import com.liquidgeo.app.data.remote.PlaceSearchResult
import com.liquidgeo.app.engine.CoordConverter
import com.liquidgeo.app.engine.GpxKmlSerializer
import com.liquidgeo.app.service.MockLocationService
import com.liquidgeo.app.service.SimulationStateHub
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalGeoStore(application)

    // 3-tab Dock: 0=地图, 1=收藏, 2=设置
    var selectedTab by mutableIntStateOf(0)
        private set

    // Sub-section inside Settings: 0=基础设置, 1=轨迹引擎, 2=遥测终端
    var settingsSection by mutableIntStateOf(0)
        private set

    var glassSettings by mutableStateOf(store.loadGlassSettings())
        private set

    var simConfig by mutableStateOf(store.loadSimConfig())
        private set

    var savedPlaces by mutableStateOf(store.loadSavedPlaces())
        private set

    var savedRoutes by mutableStateOf(store.loadSavedRoutes())
        private set

    val telemetry: StateFlow<com.liquidgeo.app.data.model.TelemetrySnapshot> = SimulationStateHub.telemetry
    val joystickVisible: StateFlow<Boolean> = SimulationStateHub.joystickEnabled

    // Map camera state
    var mapCenterLat by mutableStateOf(simConfig.targetWgsLat)
        private set
    var mapCenterLng by mutableStateOf(simConfig.targetWgsLng)
        private set
    var mapZoom by mutableFloatStateOf(15.2f)
        private set

    // Cached real physical device location (separate from tapped target pin)
    var realDeviceWgs by mutableStateOf<LatLngPoint?>(null)
        private set

    // Route drawing mode on map
    var mapEditRouteMode by mutableStateOf(false)
        private set

    // Address search state
    var searchResults by mutableStateOf<List<PlaceSearchResult>>(emptyList())
        private set
    var searchBusy by mutableStateOf(false)
        private set

    // Environment status flags
    var isMockAppSelected by mutableStateOf(MockLocationService.isMockAppSelected(application))
        private set
    var canDrawOverlay by mutableStateOf(Settings.canDrawOverlays(application))
        private set

    // Floating status pills
    var statusNotice by mutableStateOf<String?>(null)
        private set
    var errorNotice by mutableStateOf<String?>(null)
        private set

    init {
        SimulationStateHub.updateConfig(simConfig)
        prefetchRealLocationQuietly()
    }

    fun selectTab(index: Int) {
        selectedTab = index.coerceIn(0, 2)
    }

    fun selectSettingsSection(section: Int) {
        settingsSection = section.coerceIn(0, 2)
    }

    fun refreshSystemFlags() {
        val ctx = getApplication<Application>()
        isMockAppSelected = MockLocationService.isMockAppSelected(ctx)
        canDrawOverlay = Settings.canDrawOverlays(ctx)
        if (realDeviceWgs == null) {
            prefetchRealLocationQuietly()
        }
    }

    // Simplified to clean Light / Dark palette only
    fun activeThemePreset(): ThemePreset = ThemePreset.SKY_GLASS

    fun isDarkMode(): Boolean = glassSettings.isDarkForTheme(ThemePreset.SKY_GLASS)

    fun setDarkMode(dark: Boolean) {
        updateGlassSettings {
            it.copy(
                themeId = ThemePreset.SKY_GLASS.id,
                themeDarkOverrides = mapOf(ThemePreset.SKY_GLASS.id to dark)
            )
        }
    }

    fun setLanguage(lang: AppLanguage) {
        updateGlassSettings { it.copy(languageCode = lang.code) }
    }

    fun updateGlassSettings(transform: (GlassSettings) -> GlassSettings) {
        glassSettings = transform(glassSettings)
        store.saveGlassSettings(glassSettings)
    }

    fun cycleTileSource() {
        val all = MapTileSource.entries
        val next = all[(all.indexOf(glassSettings.mapTileSource) + 1) % all.size]
        updateGlassSettings { it.copy(mapTileSourceId = next.id) }
        showNotice("地图源已切换为「${next.label}」")
    }

    fun cycleCoordSystem() {
        val all = CoordSystem.entries
        val next = all[(all.indexOf(simConfig.displayCoordSystem) + 1) % all.size]
        updateSimConfig { it.copy(displayCoordSystem = next) }
        showNotice("显示坐标系切换为 ${next.label}")
    }

    fun updateSimConfig(resetEngine: Boolean = false, transform: (SimulationConfig) -> SimulationConfig) {
        val updated = transform(simConfig)
        simConfig = updated
        store.saveSimConfig(updated)
        SimulationStateHub.updateConfig(updated, requestReset = resetEngine)
    }

    fun updateCamera(lat: Double, lng: Double, zoom: Float) {
        mapCenterLat = lat
        mapCenterLng = lng
        mapZoom = zoom
    }

    fun zoomBy(delta: Float) {
        mapZoom = (mapZoom + delta).coerceIn(3f, 18.5f)
    }

    fun focusMapOn(wgsLat: Double, wgsLng: Double, zoom: Float? = null) {
        mapCenterLat = wgsLat
        mapCenterLng = wgsLng
        if (zoom != null) mapZoom = zoom.coerceIn(3f, 18.5f)
    }

    /**
     * Locates the device's actual physical position (never snaps to the tapped target cursor).
     */
    @SuppressLint("MissingPermission")
    fun locateActualDevicePosition() {
        val ctx = getApplication<Application>()
        val hasFine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            showError("请先授予系统定位权限，才能获取设备实际位置")
            return
        }

        // If simulation is currently running, framework providers are actively mocked; fall back to cached real location
        if (telemetry.value.isRunning) {
            val cached = realDeviceWgs
            if (cached != null) {
                focusMapOn(cached.lat, cached.lng, zoom = 16f)
                showNotice("已回正至设备实际位置（模拟前缓存）")
            } else {
                showNotice("模拟运行中，暂无法直读真实定位，停止模拟后可刷新实际位置")
            }
            return
        }

        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

        val bestLast = providers
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .filter { !isLocationFromMock(it) }
            .maxByOrNull { it.time }

        if (bestLast != null) {
            val pt = LatLngPoint(bestLast.latitude, bestLast.longitude)
            realDeviceWgs = pt
            focusMapOn(pt.lat, pt.lng, zoom = 16f)
            showNotice("已定位至设备实际位置")
        }

        // Also request a fresh physical fix asynchronously when not mocking
        val activeProvider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        }

        if (activeProvider == null) {
            if (bestLast == null) {
                showError("系统定位服务未开启或暂无定位缓存")
            }
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                lm.getCurrentLocation(
                    activeProvider,
                    CancellationSignal(),
                    ctx.mainExecutor
                ) { loc ->
                    if (loc != null && !isLocationFromMock(loc)) {
                        val pt = LatLngPoint(loc.latitude, loc.longitude)
                        realDeviceWgs = pt
                        focusMapOn(pt.lat, pt.lng, zoom = 16f)
                        if (bestLast == null) {
                            showNotice("已获取设备实际位置")
                        }
                    } else if (bestLast == null) {
                        showError("暂未获取到真实 GPS/网络定位，请检查定位开关")
                    }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                lm.requestSingleUpdate(activeProvider, object : LocationListener {
                    override fun onLocationChanged(loc: Location) {
                        if (!isLocationFromMock(loc)) {
                            val pt = LatLngPoint(loc.latitude, loc.longitude)
                            realDeviceWgs = pt
                            focusMapOn(pt.lat, pt.lng, zoom = 16f)
                            if (bestLast == null) showNotice("已获取设备实际位置")
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                }, Looper.getMainLooper())
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun prefetchRealLocationQuietly() {
        if (telemetry.value.isRunning) return
        val ctx = getApplication<Application>()
        val hasFine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return

        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val last = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .filter { !isLocationFromMock(it) }
            .maxByOrNull { it.time }

        if (last != null) {
            realDeviceWgs = LatLngPoint(last.latitude, last.longitude)
        }
    }

    @Suppress("DEPRECATION")
    private fun isLocationFromMock(loc: Location): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            loc.isMock
        } else {
            loc.isFromMockProvider
        }
    }

    fun toggleMapEditRouteMode() {
        mapEditRouteMode = !mapEditRouteMode
        showNotice(if (mapEditRouteMode) "已进入路线采点模式：点击地图添加航点" else "已切回单点选点模式")
    }

    fun onMapTapped(wgsLat: Double, wgsLng: Double) {
        if (mapEditRouteMode) {
            appendWaypoint(wgsLat, wgsLng)
        } else {
            updateSimConfig(resetEngine = false) {
                it.copy(
                    targetWgsLat = wgsLat,
                    targetWgsLng = wgsLng
                )
            }
        }
    }

    fun setTargetFromCoordInput(raw: String, inputSystem: CoordSystem): Boolean {
        val parsed = CoordConverter.parseCoordinateInput(raw) ?: run {
            showError("坐标格式无法识别，请输入如 39.9088, 116.3974")
            return false
        }
        val wgs = CoordConverter.toWgs(parsed.lat, parsed.lng, inputSystem)
        updateSimConfig(resetEngine = true) {
            it.copy(
                mode = SimulationMode.STATIC,
                targetWgsLat = wgs.lat,
                targetWgsLng = wgs.lng
            )
        }
        focusMapOn(wgs.lat, wgs.lng, zoom = 16f)
        showNotice("已定位至 ${inputSystem.label} 坐标并转为 WGS-84 锚点")
        return true
    }

    fun onSearchInputChanged(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) {
            searchResults = emptyList()
            return
        }
        val local = GeocodingService.instantLocalMatch(clean)
        if (local.isNotEmpty()) {
            searchResults = local
        }
    }

    fun searchAddress(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) {
            searchResults = emptyList()
            return
        }
        val directCoord = CoordConverter.parseCoordinateInput(clean)
        if (directCoord != null) {
            val wgs = CoordConverter.toWgs(directCoord.lat, directCoord.lng, simConfig.displayCoordSystem)
            updateSimConfig(resetEngine = true) {
                it.copy(targetWgsLat = wgs.lat, targetWgsLng = wgs.lng)
            }
            focusMapOn(wgs.lat, wgs.lng, 16f)
            searchResults = emptyList()
            showNotice("已解析坐标并锁定锚点")
            return
        }

        // Show instant local matches immediately while parallel online engines resolve
        val instant = GeocodingService.instantLocalMatch(clean)
        if (instant.isNotEmpty()) {
            searchResults = instant
        }

        searchBusy = true
        viewModelScope.launch {
            val res = GeocodingService.searchAddress(clean)
            searchBusy = false
            res.onSuccess { list ->
                searchResults = list
                if (list.isEmpty()) showNotice("未找到匹配地点，可尝试更详细的地名或直接输入经纬度")
            }.onFailure { err ->
                if (searchResults.isEmpty()) {
                    showError("地名搜索失败：${err.message ?: "请检查网络"}")
                }
            }
        }
    }

    fun clearSearchResults() {
        searchResults = emptyList()
    }

    fun applySearchResult(result: PlaceSearchResult) {
        searchResults = emptyList()
        updateSimConfig(resetEngine = true) {
            it.copy(
                targetWgsLat = result.wgsLat,
                targetWgsLng = result.wgsLng
            )
        }
        focusMapOn(result.wgsLat, result.wgsLng, 16f)
        showNotice("已锁定目标：${result.displayName.substringBefore('·').substringBefore(',').trim()}")
    }

    /**
     * Starts or stops simulation. Automatically pops up the floating joystick overlay
     * ONLY when starting in JOYSTICK mode; never displays it for STATIC or ROUTE modes.
     */
    fun toggleSimulation() {
        val ctx = getApplication<Application>()
        refreshSystemFlags()
        if (telemetry.value.isRunning) {
            MockLocationService.stop(ctx)
            showNotice("定位模拟已停止")
        } else {
            if (!isMockAppSelected) {
                showError("请先在「开发者选项 → 选择模拟位置信息应用」中选中 Simulation")
                return
            }
            if (simConfig.mode == SimulationMode.ROUTE && simConfig.waypoints.size < 2) {
                showError("路线模式至少需要 2 个航点，请先点击右侧「✎」或在设置-轨迹引擎中添加航点")
                return
            }
            if (simConfig.mode == SimulationMode.JOYSTICK && !canDrawOverlay) {
                showError("摇杆漫游需开启「显示在其他应用上层」悬浮窗权限")
                openOverlayPermissionSettings()
                return
            }

            MockLocationService.start(ctx)
            if (simConfig.mode == SimulationMode.JOYSTICK) {
                MockLocationService.setJoystickOverlay(ctx, true)
            } else {
                MockLocationService.setJoystickOverlay(ctx, false)
            }
            showNotice("深度定位模拟已启动 (${simConfig.mode.label})")
        }
    }

    fun togglePauseSimulation() {
        if (telemetry.value.isRunning) {
            MockLocationService.togglePause(getApplication())
        }
    }

    fun setSimulationMode(mode: SimulationMode) {
        updateSimConfig(resetEngine = mode == SimulationMode.ROUTE) {
            it.copy(mode = mode)
        }
        if (telemetry.value.isRunning) {
            val ctx = getApplication<Application>()
            if (mode == SimulationMode.JOYSTICK) {
                if (canDrawOverlay) {
                    MockLocationService.setJoystickOverlay(ctx, true)
                } else {
                    showError("摇杆漫游需开启悬浮窗权限")
                    openOverlayPermissionSettings()
                }
            } else {
                MockLocationService.setJoystickOverlay(ctx, false)
            }
        }
    }

    fun applySpeedProfile(profile: SpeedProfile) {
        updateSimConfig { it.copy(speedMps = profile.defaultMps) }
    }

    fun setSignalEnvironment(env: SignalEnvironment) {
        updateSimConfig {
            it.copy(
                signalEnvironment = env,
                driftRadiusMeters = env.driftRadiusMeters
            )
        }
    }

    fun setLoopMode(loopMode: RouteLoopMode) {
        updateSimConfig(resetEngine = true) { it.copy(loopMode = loopMode) }
    }

    fun appendWaypoint(wgsLat: Double, wgsLng: Double, name: String? = null) {
        val idx = simConfig.waypoints.size + 1
        val wp = Waypoint(
            name = name ?: "航点 $idx",
            wgsLat = wgsLat,
            wgsLng = wgsLng,
            altitudeMeters = simConfig.baseAltitudeMeters
        )
        updateSimConfig(resetEngine = false) {
            it.copy(waypoints = it.waypoints + wp)
        }
    }

    fun removeWaypoint(id: String) {
        updateSimConfig(resetEngine = true) {
            it.copy(waypoints = it.waypoints.filterNot { wp -> wp.id == id })
        }
    }

    fun reverseWaypoints() {
        updateSimConfig(resetEngine = true) {
            it.copy(waypoints = it.waypoints.reversed())
        }
        showNotice("航点顺序已反转")
    }

    fun clearWaypoints() {
        updateSimConfig(resetEngine = true) {
            it.copy(waypoints = emptyList())
        }
        showNotice("已清空当前路线航点")
    }

    fun saveCurrentRoute(name: String) {
        if (simConfig.waypoints.size < 2) {
            showError("至少需要 2 个航点才能保存路线")
            return
        }
        val cleanName = name.trim().ifEmpty { "自定义路线 ${savedRoutes.size + 1}" }
        val route = SavedRoute(
            name = cleanName,
            waypoints = simConfig.waypoints,
            totalDistanceMeters = LocalGeoStore.computeRouteDistance(simConfig.waypoints)
        )
        savedRoutes = listOf(route) + savedRoutes
        store.saveSavedRoutes(savedRoutes)
        showNotice("路线「$cleanName」已保存")
    }

    fun loadSavedRoute(route: SavedRoute) {
        updateSimConfig(resetEngine = true) {
            it.copy(
                mode = SimulationMode.ROUTE,
                waypoints = route.waypoints,
                targetWgsLat = route.waypoints.firstOrNull()?.wgsLat ?: it.targetWgsLat,
                targetWgsLng = route.waypoints.firstOrNull()?.wgsLng ?: it.targetWgsLng
            )
        }
        route.waypoints.firstOrNull()?.let {
            focusMapOn(it.wgsLat, it.wgsLng, 15f)
        }
        selectedTab = 0
        showNotice("已载入路线「${route.name}」")
    }

    fun deleteSavedRoute(id: String) {
        savedRoutes = savedRoutes.filterNot { it.id == id }
        store.saveSavedRoutes(savedRoutes)
    }

    fun saveCurrentPointAsPlace(name: String, category: String = "常用点位") {
        val cleanName = name.trim().ifEmpty { "收藏点 ${savedPlaces.size + 1}" }
        val place = SavedPlace(
            name = cleanName,
            category = category.trim().ifEmpty { "常用点位" },
            wgsLat = simConfig.targetWgsLat,
            wgsLng = simConfig.targetWgsLng,
            altitudeMeters = simConfig.baseAltitudeMeters
        )
        savedPlaces = listOf(place) + savedPlaces
        store.saveSavedPlaces(savedPlaces)
        showNotice("已收藏「$cleanName」")
    }

    fun applySavedPlace(place: SavedPlace, autoStart: Boolean = false) {
        updateSimConfig(resetEngine = true) {
            it.copy(
                mode = SimulationMode.STATIC,
                targetWgsLat = place.wgsLat,
                targetWgsLng = place.wgsLng,
                baseAltitudeMeters = place.altitudeMeters
            )
        }
        focusMapOn(place.wgsLat, place.wgsLng, 16f)
        selectedTab = 0
        if (autoStart && !telemetry.value.isRunning) {
            toggleSimulation()
        } else {
            showNotice("已定位至「${place.name}」")
        }
    }

    fun appendPlaceToRoute(place: SavedPlace) {
        appendWaypoint(place.wgsLat, place.wgsLng, place.name)
        showNotice("已将「${place.name}」加入路线航点")
    }

    fun deleteSavedPlace(id: String) {
        savedPlaces = savedPlaces.filterNot { it.id == id }
        store.saveSavedPlaces(savedPlaces)
    }

    fun importGpxOrKml(rawContent: String, fileName: String) {
        val waypoints = GpxKmlSerializer.parseRoute(rawContent, fallbackPrefix = "轨迹点")
        if (waypoints.size < 2) {
            showError("未能从文件中解析出有效轨迹点（至少需 2 个点）")
            return
        }
        val routeName = fileName.substringBeforeLast('.').ifBlank { "导入轨迹" }
        val route = SavedRoute(
            name = routeName,
            waypoints = waypoints,
            totalDistanceMeters = LocalGeoStore.computeRouteDistance(waypoints)
        )
        savedRoutes = listOf(route) + savedRoutes
        store.saveSavedRoutes(savedRoutes)
        loadSavedRoute(route)
        showNotice("成功导入 ${waypoints.size} 个轨迹点")
    }

    fun buildCurrentGpxExport(): String? {
        val pts = if (simConfig.waypoints.size >= 2) {
            simConfig.waypoints
        } else {
            telemetry.value.recentTrailWgs.mapIndexed { idx, p ->
                Waypoint(name = "记录点 ${idx + 1}", wgsLat = p.lat, wgsLng = p.lng, altitudeMeters = simConfig.baseAltitudeMeters)
            }
        }
        if (pts.size < 2) {
            showError("当前没有可导出的路线或轨迹记录")
            return null
        }
        return GpxKmlSerializer.exportGpx("Simulation_Track", pts)
    }

    fun openDeveloperSettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(fallback)
        }
    }

    fun openOverlayPermissionSettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${ctx.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }

    fun showNotice(msg: String) {
        statusNotice = msg
    }

    fun showError(msg: String) {
        errorNotice = msg
    }

    fun clearStatusNotice() {
        statusNotice = null
    }

    fun clearErrorNotice() {
        errorNotice = null
    }
}
