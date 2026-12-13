package com.liquidgeo.app.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.liquidgeo.app.data.model.AppLanguage
import com.liquidgeo.app.data.model.CoordSystem
import com.liquidgeo.app.data.model.MapTileSource
import com.liquidgeo.app.data.model.RouteLoopMode
import com.liquidgeo.app.data.model.SignalEnvironment
import com.liquidgeo.app.data.model.SimulationMode
import com.liquidgeo.app.data.model.SpeedProfile

@Immutable
data class SimStrings(
    val tabMap: String,
    val tabSaved: String,
    val tabSettings: String,
    val titleMap: String,
    val titleSaved: String,
    val titleSettings: String,
    val statusRunning: String,
    val statusIdle: String,

    // Map screen
    val searchPlaceholder: String,
    val locateBtn: String,
    val mockNotAuthorizedTitle: String,
    val mockNotAuthorizedDesc: String,
    val goSettingsBtn: String,
    val savePlaceAction: String,
    val startSimAction: String,
    val pauseSimAction: String,
    val resumeSimAction: String,
    val stopSimAction: String,
    val saveDialogTitle: String,
    val saveDialogHint: String,
    val cancelBtn: String,
    val confirmSaveBtn: String,
    val zoomInDesc: String,
    val zoomOutDesc: String,
    val locateActualDesc: String,
    val switchMapDesc: String,
    val routeTapModeDesc: String,
    val speedLabel: String,
    val headingLabel: String,
    val accuracyLabel: String,
    val altitudeLabel: String,

    // Saved places screen
    val coordConverterTitle: String,
    val coordConverterDesc: String,
    val coordInputHint: String,
    val clearInputBtn: String,
    val jumpToCoordBtn: String,
    val addWaypointBtn: String,
    val setAnchorBtn: String,

    // Settings screen
    val settingsTabGeneral: String,
    val settingsTabRoute: String,
    val settingsTabTelemetry: String,
    val languageTitle: String,
    val languageDesc: String,
    val appearanceTitle: String,
    val appearanceDesc: String,
    val lightModeBtn: String,
    val darkModeBtn: String,
    val providersTitle: String,
    val mockGrantedText: String,
    val mockPendingText: String,
    val devOptionsOkBtn: String,
    val devOptionsGrantBtn: String,
    val overlayOkBtn: String,
    val overlayGrantBtn: String,
    val gpsProviderTitle: String,
    val gpsProviderDesc: String,
    val networkProviderTitle: String,
    val networkProviderDesc: String,
    val fusedProviderTitle: String,
    val fusedProviderDesc: String,
    val mapSourceTitle: String,
    val mapSourceDesc: String,
    val glassTitle: String,
    val glassStrengthLabel: String,
    val blurIntensityLabel: String,
    val chromaticTitle: String,
    val chromaticDesc: String,
    val hideTopBannerTitle: String,
    val hideTopBannerDesc: String,
    val sideDockRightTitle: String,
    val sideDockRightDesc: String,

    // Route & Kinematics screen
    val kinematicsTitle: String,
    val currentSpeedFmt: String,
    val fineTuneSpeedLabel: String,
    val baseAltitudeLabel: String,
    val physicsEngineTitle: String,
    val ouDriftTitle: String,
    val ouDriftDesc: String,
    val driftRadiusLabel: String,
    val speedWaveTitle: String,
    val speedWaveDesc: String,
    val turnDecelTitle: String,
    val turnDecelDesc: String,
    val terrainAltTitle: String,
    val terrainAltDesc: String,
    val signalEnvTitle: String,
    val updateRateTitle: String,
    val currentWaypointsTitle: String,
    val waypointsTipFmt: String,
    val reverseWaypointsBtn: String,
    val clearWaypointsBtn: String,
    val importGpxBtn: String,
    val exportGpxBtn: String,
    val saveRouteBtn: String,
    val startRouteMapBtn: String,
    val savedRoutesTitle: String,
    val loadRouteBtn: String,
    val saveRouteDialogTitle: String,
    val saveRouteDialogHint: String,

    // Telemetry screen
    val coordMatrixTitle: String,
    val liveInjectingTag: String,
    val staticPreviewTag: String,
    val copyBtn: String,
    val copyFrameBtn: String,
    val metricSpeedTitle: String,
    val metricAltTitle: String,
    val metricTimeTitle: String,
    val metricProviderTitle: String,
    val providerIdleText: String,
    val providerActiveFmt: String,
    val skyplotTitleFmt: String,
    val nmeaTitle: String,
    val nmeaSubtitle: String
) {
    fun modeLabel(mode: SimulationMode): String = when (this) {
        EnStrings -> when (mode) {
            SimulationMode.STATIC -> "Static"
            SimulationMode.ROUTE -> "Route"
            SimulationMode.JOYSTICK -> "Joystick"
        }
        ZhTwStrings -> when (mode) {
            SimulationMode.STATIC -> "定點駐留"
            SimulationMode.ROUTE -> "路徑巡航"
            SimulationMode.JOYSTICK -> "搖桿漫遊"
        }
        else -> mode.label
    }

    fun speedProfileLabel(profile: SpeedProfile): String = when (this) {
        EnStrings -> when (profile) {
            SpeedProfile.STATIC -> "Idle"
            SpeedProfile.WALK -> "Walk"
            SpeedProfile.JOG -> "Jog"
            SpeedProfile.BIKE -> "Bike"
            SpeedProfile.DRIVE -> "Drive"
            SpeedProfile.HIGH_SPEED -> "Rail"
        }
        ZhTwStrings -> when (profile) {
            SpeedProfile.STATIC -> "靜止"
            SpeedProfile.WALK -> "步行"
            SpeedProfile.JOG -> "慢跑"
            SpeedProfile.BIKE -> "騎行"
            SpeedProfile.DRIVE -> "駕車"
            SpeedProfile.HIGH_SPEED -> "高鐵"
        }
        else -> profile.label
    }

    fun signalEnvLabel(env: SignalEnvironment): String = when (this) {
        EnStrings -> when (env) {
            SignalEnvironment.OPEN_SKY -> "Open Sky"
            SignalEnvironment.URBAN_CANYON -> "Urban"
            SignalEnvironment.INDOOR_WEAK -> "Indoor"
        }
        ZhTwStrings -> when (env) {
            SignalEnvironment.OPEN_SKY -> "開闊天空"
            SignalEnvironment.URBAN_CANYON -> "城市樓宇"
            SignalEnvironment.INDOOR_WEAK -> "室內弱訊號"
        }
        else -> env.label
    }

    fun loopModeLabel(loop: RouteLoopMode): String = when (this) {
        EnStrings -> when (loop) {
            RouteLoopMode.ONCE -> "Once"
            RouteLoopMode.PING_PONG -> "Ping-Pong"
            RouteLoopMode.LOOP -> "Loop"
        }
        ZhTwStrings -> when (loop) {
            RouteLoopMode.ONCE -> "單次到達"
            RouteLoopMode.PING_PONG -> "往返折返"
            RouteLoopMode.LOOP -> "閉合循環"
        }
        else -> loop.label
    }

    fun tileSourceLabel(src: MapTileSource): String = when (this) {
        EnStrings -> when (src) {
            MapTileSource.AMAP_VECTOR -> "AMap Standard"
            MapTileSource.CARTO_LIGHT -> "OSM Light"
            MapTileSource.CARTO_DARK -> "OSM Dark"
            MapTileSource.OSM_STANDARD -> "OSM Classic"
        }
        ZhTwStrings -> when (src) {
            MapTileSource.AMAP_VECTOR -> "高德標準"
            MapTileSource.CARTO_LIGHT -> "OSM 淺色"
            MapTileSource.CARTO_DARK -> "OSM 深色"
            MapTileSource.OSM_STANDARD -> "OSM 原版"
        }
        else -> src.label
    }

    fun coordDesc(sys: CoordSystem): String = when (this) {
        EnStrings -> when (sys) {
            CoordSystem.WGS84 -> "Standard International GPS"
            CoordSystem.GCJ02 -> "China Mars Offset (AMap/Tencent)"
            CoordSystem.BD09 -> "Baidu Map Encrypted Datum"
        }
        ZhTwStrings -> when (sys) {
            CoordSystem.WGS84 -> "GPS 原始國際標準坐標"
            CoordSystem.GCJ02 -> "國測局火星坐標 (高德/騰訊)"
            CoordSystem.BD09 -> "百度地圖二次加密坐標"
        }
        else -> sys.description
    }
}

val ZhCnStrings = SimStrings(
    tabMap = "地图",
    tabSaved = "收藏",
    tabSettings = "设置",
    titleMap = "地图选点",
    titleSaved = "收藏点位",
    titleSettings = "系统设置",
    statusRunning = "● 运行中",
    statusIdle = "○ 待机中",
    searchPlaceholder = "搜索地名或粘贴 纬度,经度",
    locateBtn = "定位",
    mockNotAuthorizedTitle = "尚未授权模拟位置应用",
    mockNotAuthorizedDesc = "需在「开发者选项 → 选择模拟位置信息应用」选中 Simulation",
    goSettingsBtn = "去设置",
    savePlaceAction = "收藏点位",
    startSimAction = "启动模拟",
    pauseSimAction = "暂停模拟",
    resumeSimAction = "继续模拟",
    stopSimAction = "停止模拟",
    saveDialogTitle = "收藏当前坐标点位",
    saveDialogHint = "输入点位名称（如：测试园区东门）",
    cancelBtn = "取消",
    confirmSaveBtn = "保存点位",
    zoomInDesc = "放大",
    zoomOutDesc = "缩小",
    locateActualDesc = "定位到设备实际位置",
    switchMapDesc = "切换底图",
    routeTapModeDesc = "路线采点",
    speedLabel = "速度",
    headingLabel = "航向",
    accuracyLabel = "精度",
    altitudeLabel = "海拔",
    coordConverterTitle = "多坐标系精确输入与转换",
    coordConverterDesc = "选择输入坐标所属坐标系，支持自动识别 纬度,经度 或 经度,纬度",
    coordInputHint = "例如：39.908823, 116.397470",
    clearInputBtn = "清空输入",
    jumpToCoordBtn = "跳转定位",
    addWaypointBtn = "加入航点",
    setAnchorBtn = "设为锚点",
    settingsTabGeneral = "基础设置",
    settingsTabRoute = "轨迹引擎",
    settingsTabTelemetry = "遥测终端",
    languageTitle = "界面语言",
    languageDesc = "实时切换应用界面显示语言",
    appearanceTitle = "外观主题模式",
    appearanceDesc = "仅保留简洁护眼的浅色与深色双模式切换",
    lightModeBtn = "☀️ 浅色模式",
    darkModeBtn = "🌙 深色模式",
    providersTitle = "系统定位源与权限状态",
    mockGrantedText = "模拟位置权限：已授权（开发者选项已选中 Simulation）",
    mockPendingText = "模拟位置权限：未授权（需在开发者选项选择本应用）",
    devOptionsOkBtn = "开发者选项 ✓",
    devOptionsGrantBtn = "授权模拟位置",
    overlayOkBtn = "悬浮窗权限 ✓",
    overlayGrantBtn = "授权悬浮摇杆",
    gpsProviderTitle = "注入 GPS_PROVIDER (卫星定位通道)",
    gpsProviderDesc = "注入高精度经纬度、海拔、航向角与速度精度字段",
    networkProviderTitle = "注入 NETWORK_PROVIDER (网络定位通道)",
    networkProviderDesc = "同步写入网络定位帧并匹配差异化精度半径",
    fusedProviderTitle = "注入 FUSED_PROVIDER (Android 12+ 融合通道)",
    fusedProviderDesc = "直接写入系统级融合定位通道，提升现代 App 兼容度",
    mapSourceTitle = "地图底图源选择",
    mapSourceDesc = "高德底图使用 GCJ-02 纠偏投影，OSM 底图使用 WGS-84 原生投影，均自动对齐",
    glassTitle = "液态玻璃光学与布局设置",
    glassStrengthLabel = "实时折射强度",
    blurIntensityLabel = "磨砂模糊深度",
    chromaticTitle = "边缘光学色散 (Chromatic Aberration)",
    chromaticDesc = "在液态玻璃胶囊边缘模拟微弱棱镜折射效果",
    hideTopBannerTitle = "隐藏顶部状态横幅",
    hideTopBannerDesc = "关闭顶部常驻页面名称与状态胶囊，为地图腾出更多视野",
    sideDockRightTitle = "侧边导航栏移至右侧",
    sideDockRightDesc = "横屏或平板视图下切换侧边液态玻璃 Dock 栏位置",
    kinematicsTitle = "四维运动学速度配置",
    currentSpeedFmt = "当前速度：%.1f m/s (%.1f km/h) · 基准海拔：%.0f m",
    fineTuneSpeedLabel = "微调速度 (%.1f m/s)",
    baseAltitudeLabel = "基准海拔高度 (%.0f m)",
    physicsEngineTitle = "深度拟真物理引擎",
    ouDriftTitle = "OU 均值回归微漂移",
    ouDriftDesc = "驻留或行进时按 Ornstein-Uhlenbeck 过程平滑微动，杜绝坐标死锁",
    driftRadiusLabel = "漂移半径 (%.1f m)",
    speedWaveTitle = "速度自然波动",
    speedWaveDesc = "叠加平滑生理/路况速度起伏 (±7.5%)，避免恒定机械匀速",
    turnDecelTitle = "弯道曲率自动减速",
    turnDecelDesc = "接近航点大角度拐弯前提前降速，出弯后平滑回升",
    terrainAltTitle = "地形海拔微起伏",
    terrainAltDesc = "根据经纬度空间波函数模拟连续地形高程变化",
    signalEnvTitle = "卫星信号环境模拟",
    updateRateTitle = "帧注入频率",
    currentWaypointsTitle = "当前巡航航点",
    waypointsTipFmt = "总里程约 %.2f km · 在地图右侧点「✎」可追加航点",
    reverseWaypointsBtn = "反转航点",
    clearWaypointsBtn = "清空航点",
    importGpxBtn = "导入GPX/KML",
    exportGpxBtn = "导出 GPX",
    saveRouteBtn = "保存路线",
    startRouteMapBtn = "地图巡航",
    savedRoutesTitle = "已保存路线",
    loadRouteBtn = "载入",
    saveRouteDialogTitle = "保存当前轨迹路线",
    saveRouteDialogHint = "输入路线名称（如：早高峰测试环线）",
    coordMatrixTitle = "三系实时坐标矩阵",
    liveInjectingTag = "实时注入中",
    staticPreviewTag = "静态锚点预览",
    copyBtn = "复制",
    copyFrameBtn = "复制帧",
    metricSpeedTitle = "瞬时速度 / 航向",
    metricAltTitle = "高程 / 定位精度",
    metricTimeTitle = "运行时间 / 里程",
    metricProviderTitle = "多源注入通道",
    providerIdleText = "未启动",
    providerActiveFmt = "%d 路激活",
    skyplotTitleFmt = "GNSS 多星座天空视图 (%d/%d 参与解算)",
    nmeaTitle = "NMEA-0183 实时报文终端",
    nmeaSubtitle = "标准校验和帧 (\$GPGGA / \$GPRMC / \$GPVTG / \$GPGSA)"
)

val ZhTwStrings = SimStrings(
    tabMap = "地圖",
    tabSaved = "收藏",
    tabSettings = "設定",
    titleMap = "地圖選點",
    titleSaved = "收藏點位",
    titleSettings = "系統設定",
    statusRunning = "● 運行中",
    statusIdle = "○ 待機中",
    searchPlaceholder = "搜尋地名或貼上 緯度,經度",
    locateBtn = "定位",
    mockNotAuthorizedTitle = "尚未授權模擬位置應用",
    mockNotAuthorizedDesc = "需在「開發者選項 → 選擇模擬位置資訊應用」選中 Simulation",
    goSettingsBtn = "去設定",
    savePlaceAction = "收藏點位",
    startSimAction = "啟動模擬",
    pauseSimAction = "暫停模擬",
    resumeSimAction = "繼續模擬",
    stopSimAction = "停止模擬",
    saveDialogTitle = "收藏目前坐標點位",
    saveDialogHint = "輸入點位名稱（如：測試園區東門）",
    cancelBtn = "取消",
    confirmSaveBtn = "儲存點位",
    zoomInDesc = "放大",
    zoomOutDesc = "縮小",
    locateActualDesc = "定位到裝置實際位置",
    switchMapDesc = "切換底圖",
    routeTapModeDesc = "路線採點",
    speedLabel = "速度",
    headingLabel = "航向",
    accuracyLabel = "精度",
    altitudeLabel = "海拔",
    coordConverterTitle = "多坐標系精確輸入與轉換",
    coordConverterDesc = "選擇輸入坐標所屬坐標系，支援自動識別 緯度,經度 或 經度,緯度",
    coordInputHint = "例如：39.908823, 116.397470",
    clearInputBtn = "清空輸入",
    jumpToCoordBtn = "跳轉定位",
    addWaypointBtn = "加入航點",
    setAnchorBtn = "設為錨點",
    settingsTabGeneral = "基礎設定",
    settingsTabRoute = "軌跡引擎",
    settingsTabTelemetry = "遙測終端",
    languageTitle = "介面語言",
    languageDesc = "即時切換應用介面顯示語言",
    appearanceTitle = "外觀主題模式",
    appearanceDesc = "僅保留簡潔護眼的淺色與深色雙模式切換",
    lightModeBtn = "☀️ 淺色模式",
    darkModeBtn = "🌙 深色模式",
    providersTitle = "系統定位源與權限狀態",
    mockGrantedText = "模擬位置權限：已授權（開發者選項已選中 Simulation）",
    mockPendingText = "模擬位置權限：未授權（需在開發者選項選擇本應用）",
    devOptionsOkBtn = "開發者選項 ✓",
    devOptionsGrantBtn = "授權模擬位置",
    overlayOkBtn = "懸浮窗權限 ✓",
    overlayGrantBtn = "授權懸浮搖桿",
    gpsProviderTitle = "注入 GPS_PROVIDER (衛星定位通道)",
    gpsProviderDesc = "注入高精度經緯度、海拔、航向角與速度精度欄位",
    networkProviderTitle = "注入 NETWORK_PROVIDER (網路定位通道)",
    networkProviderDesc = "同步寫入網路定位影格並匹配差異化精度半徑",
    fusedProviderTitle = "注入 FUSED_PROVIDER (Android 12+ 融合通道)",
    fusedProviderDesc = "直接寫入系統級融合定位通道，提升現代 App 相容度",
    mapSourceTitle = "地圖底圖源選擇",
    mapSourceDesc = "高德底圖使用 GCJ-02 糾偏投影，OSM 底圖使用 WGS-84 原生投影，均自動對齊",
    glassTitle = "液態玻璃光學與版面設定",
    glassStrengthLabel = "即時折射強度",
    blurIntensityLabel = "磨砂模糊深度",
    chromaticTitle = "邊緣光學色散 (Chromatic Aberration)",
    chromaticDesc = "在液態玻璃膠囊邊緣模擬微弱稜鏡折射效果",
    hideTopBannerTitle = "隱藏頂部狀態橫幅",
    hideTopBannerDesc = "關閉頂部常駐頁面名稱與狀態膠囊，為地圖騰出更多視野",
    sideDockRightTitle = "側邊導覽列移至右側",
    sideDockRightDesc = "橫螢幕或平板檢視下切換側邊液態玻璃 Dock 列位置",
    kinematicsTitle = "四維運動學速度配置",
    currentSpeedFmt = "目前速度：%.1f m/s (%.1f km/h) · 基準海拔：%.0f m",
    fineTuneSpeedLabel = "微調速度 (%.1f m/s)",
    baseAltitudeLabel = "基準海拔高度 (%.0f m)",
    physicsEngineTitle = "深度擬真物理引擎",
    ouDriftTitle = "OU 均值回歸微漂移",
    ouDriftDesc = "駐留或行進時依 Ornstein-Uhlenbeck 過程平滑微動，杜絕坐標死鎖",
    driftRadiusLabel = "漂移半徑 (%.1f m)",
    speedWaveTitle = "速度自然波動",
    speedWaveDesc = "疊加平滑路況速度起伏 (±7.5%)，避免恆定機械等速",
    turnDecelTitle = "彎道曲率自動減速",
    turnDecelDesc = "接近航點大角度轉彎前提前降速，出彎後平滑回升",
    terrainAltTitle = "地形海拔微起伏",
    terrainAltDesc = "依經緯度空間波函數模擬連續地形高程變化",
    signalEnvTitle = "衛星訊號環境模擬",
    updateRateTitle = "影格注入頻率",
    currentWaypointsTitle = "目前巡航航點",
    waypointsTipFmt = "總里程約 %.2f km · 在地圖右側點「✎」可追加航點",
    reverseWaypointsBtn = "反轉航點",
    clearWaypointsBtn = "清空航點",
    importGpxBtn = "匯入GPX/KML",
    exportGpxBtn = "匯出 GPX",
    saveRouteBtn = "儲存路線",
    startRouteMapBtn = "地圖巡航",
    savedRoutesTitle = "已儲存路線",
    loadRouteBtn = "載入",
    saveRouteDialogTitle = "儲存目前軌跡路線",
    saveRouteDialogHint = "輸入路線名稱（如：早尖峰測試環線）",
    coordMatrixTitle = "三系即時坐標矩陣",
    liveInjectingTag = "即時注入中",
    staticPreviewTag = "靜態錨點預覽",
    copyBtn = "複製",
    copyFrameBtn = "複製影格",
    metricSpeedTitle = "瞬時速度 / 航向",
    metricAltTitle = "高程 / 定位精度",
    metricTimeTitle = "運行時間 / 里程",
    metricProviderTitle = "多源注入通道",
    providerIdleText = "未啟動",
    providerActiveFmt = "%d 路啟動",
    skyplotTitleFmt = "GNSS 多星座天空檢視 (%d/%d 參與解算)",
    nmeaTitle = "NMEA-0183 即時報文終端",
    nmeaSubtitle = "標準校驗和影格 (\$GPGGA / \$GPRMC / \$GPVTG / \$GPGSA)"
)

val EnStrings = SimStrings(
    tabMap = "Map",
    tabSaved = "Saved",
    tabSettings = "Settings",
    titleMap = "Map Picker",
    titleSaved = "Saved Places",
    titleSettings = "Settings",
    statusRunning = "● Active",
    statusIdle = "○ Idle",
    searchPlaceholder = "Search place or paste lat, lng",
    locateBtn = "Locate",
    mockNotAuthorizedTitle = "Mock Location App Not Selected",
    mockNotAuthorizedDesc = "Select Simulation in Developer Options → Select mock location app",
    goSettingsBtn = "Setup",
    savePlaceAction = "Save Spot",
    startSimAction = "Start Sim",
    pauseSimAction = "Pause",
    resumeSimAction = "Resume",
    stopSimAction = "Stop Sim",
    saveDialogTitle = "Save Target Coordinate",
    saveDialogHint = "Enter a label (e.g. East Campus Gate)",
    cancelBtn = "Cancel",
    confirmSaveBtn = "Save",
    zoomInDesc = "Zoom In",
    zoomOutDesc = "Zoom Out",
    locateActualDesc = "Center on actual device location",
    switchMapDesc = "Switch map style",
    routeTapModeDesc = "Waypoint tap mode",
    speedLabel = "Speed",
    headingLabel = "Heading",
    accuracyLabel = "Acc",
    altitudeLabel = "Alt",
    coordConverterTitle = "Coordinate Input & Converter",
    coordConverterDesc = "Pick datum of input coordinates; auto-detects lat,lng or lng,lat",
    coordInputHint = "e.g. 39.908823, 116.397470",
    clearInputBtn = "Clear",
    jumpToCoordBtn = "Jump To",
    addWaypointBtn = "Add Waypoint",
    setAnchorBtn = "Set Anchor",
    settingsTabGeneral = "General",
    settingsTabRoute = "Route",
    settingsTabTelemetry = "Telemetry",
    languageTitle = "Interface Language",
    languageDesc = "Switch display language instantly",
    appearanceTitle = "Appearance",
    appearanceDesc = "Clean eye-friendly Light & Dark modes",
    lightModeBtn = "☀️ Light Mode",
    darkModeBtn = "🌙 Dark Mode",
    providersTitle = "Location Providers & Permissions",
    mockGrantedText = "Mock Permission: Granted (Simulation active)",
    mockPendingText = "Mock Permission: Pending (Select Simulation in Dev Options)",
    devOptionsOkBtn = "Dev Options ✓",
    devOptionsGrantBtn = "Authorize Mock",
    overlayOkBtn = "Overlay ✓",
    overlayGrantBtn = "Grant Overlay",
    gpsProviderTitle = "Inject GPS_PROVIDER",
    gpsProviderDesc = "Write fine coordinates, altitude, bearing & speed accuracy",
    networkProviderTitle = "Inject NETWORK_PROVIDER",
    networkProviderDesc = "Sync network provider frames with realistic wider accuracy",
    fusedProviderTitle = "Inject FUSED_PROVIDER (Android 12+)",
    fusedProviderDesc = "Inject framework fused location channel for modern apps",
    mapSourceTitle = "Map Tile Source",
    mapSourceDesc = "AMap uses GCJ-02 projection; OSM/Carto use WGS-84 with auto alignment",
    glassTitle = "Liquid Glass & Layout",
    glassStrengthLabel = "Refraction Strength",
    blurIntensityLabel = "Frost Blur Depth",
    chromaticTitle = "Chromatic Aberration",
    chromaticDesc = "Subtle prism dispersion along glass capsule edges",
    hideTopBannerTitle = "Hide Top Status Banner",
    hideTopBannerDesc = "Collapse top floating bar to maximize map viewport",
    sideDockRightTitle = "Right-Side Dock Rail",
    sideDockRightDesc = "Move side glass dock to right edge in landscape/tablet mode",
    kinematicsTitle = "4D Kinematic Speed Profile",
    currentSpeedFmt = "Speed: %.1f m/s (%.1f km/h) · Base Alt: %.0f m",
    fineTuneSpeedLabel = "Fine-tune Speed (%.1f m/s)",
    baseAltitudeLabel = "Base Altitude (%.0f m)",
    physicsEngineTitle = "Physics & Signal Engine",
    ouDriftTitle = "OU Mean-Reverting Drift",
    ouDriftDesc = "Organic Ornstein-Uhlenbeck wander prevents static coordinate lock",
    driftRadiusLabel = "Drift Radius (%.1f m)",
    speedWaveTitle = "Natural Speed Fluctuation",
    speedWaveDesc = "Applies smooth ±7.5% cadence variation during movement",
    turnDecelTitle = "Cornering Deceleration",
    turnDecelDesc = "Slows down smoothly before sharp route turns",
    terrainAltTitle = "Terrain Elevation Undulation",
    terrainAltDesc = "Simulates gentle elevation contours along latitude/longitude",
    signalEnvTitle = "GNSS Signal Environment",
    updateRateTitle = "Injection Rate",
    currentWaypointsTitle = "Active Waypoints",
    waypointsTipFmt = "Distance ~%.2f km · Tap '✎' on map to append waypoints",
    reverseWaypointsBtn = "Reverse",
    clearWaypointsBtn = "Clear",
    importGpxBtn = "Import GPX/KML",
    exportGpxBtn = "Export GPX",
    saveRouteBtn = "Save Route",
    startRouteMapBtn = "Run on Map",
    savedRoutesTitle = "Saved Routes",
    loadRouteBtn = "Load",
    saveRouteDialogTitle = "Save Current Route",
    saveRouteDialogHint = "Route name (e.g. Morning Test Loop)",
    coordMatrixTitle = "Tri-Datum Coordinate Matrix",
    liveInjectingTag = "Live Injection",
    staticPreviewTag = "Static Preview",
    copyBtn = "Copy",
    copyFrameBtn = "Copy NMEA",
    metricSpeedTitle = "Speed / Heading",
    metricAltTitle = "Altitude / Accuracy",
    metricTimeTitle = "Elapsed / Distance",
    metricProviderTitle = "Active Providers",
    providerIdleText = "Idle",
    providerActiveFmt = "%d Active",
    skyplotTitleFmt = "GNSS Skyplot (%d/%d in fix)",
    nmeaTitle = "NMEA-0183 Live Terminal",
    nmeaSubtitle = "Checksummed frames (\$GPGGA / \$GPRMC / \$GPVTG / \$GPGSA)"
)

fun stringsFor(lang: AppLanguage): SimStrings = when (lang) {
    AppLanguage.ZH_CN -> ZhCnStrings
    AppLanguage.ZH_TW -> ZhTwStrings
    AppLanguage.EN -> EnStrings
}

val LocalSimStrings = compositionLocalOf { ZhCnStrings }
