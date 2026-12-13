package com.liquidgeo.app.service

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.IBinder
import android.os.Process
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.liquidgeo.app.MainActivity
import com.liquidgeo.app.data.model.LatLngPoint
import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.SimulationMode
import com.liquidgeo.app.engine.CoordConverter
import com.liquidgeo.app.engine.GnssTelemetrySimulator
import com.liquidgeo.app.engine.KinematicEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class MockLocationService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var simJob: Job? = null
    private lateinit var locationManager: LocationManager
    private lateinit var joystickOverlay: JoystickOverlayManager
    private val kinematicEngine = KinematicEngine()

    private val activeProviders = mutableSetOf<String>()
    private var isPaused = false
    private var startTimestampMs = 0L
    private var totalDistanceM = 0.0
    private var frameCounter = 0L
    private val trailBuffer = ArrayDeque<LatLngPoint>(200)

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        joystickOverlay = JoystickOverlayManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSimulation()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                isPaused = !isPaused
                SimulationStateHub.updateTelemetry { it.copy(isPaused = isPaused) }
                updateNotification(SimulationStateHub.telemetry.value.wgsLat, SimulationStateHub.telemetry.value.wgsLng)
                return START_STICKY
            }
            ACTION_SHOW_JOYSTICK -> {
                joystickOverlay.show()
                return START_STICKY
            }
            ACTION_HIDE_JOYSTICK -> {
                joystickOverlay.hide()
                return START_STICKY
            }
            ACTION_START, null -> {
                startForegroundWithNotification()
                startSimulationLoop()
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithNotification() {
        val cfg = SimulationStateHub.config.value
        val notif = buildNotification(cfg.targetWgsLat, cfg.targetWgsLng)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notif)
        }
    }

    private fun startSimulationLoop() {
        if (simJob?.isActive == true) return
        val initialCfg = SimulationStateHub.config.value
        kinematicEngine.reset(initialCfg)
        SimulationStateHub.resetRequested = false
        isPaused = false
        startTimestampMs = System.currentTimeMillis()
        totalDistanceM = 0.0
        frameCounter = 0L
        trailBuffer.clear()

        val setupResult = setupProviders(initialCfg)
        if (setupResult.isFailure) {
            val msg = setupResult.exceptionOrNull()?.message ?: "无法初始化模拟定位提供器"
            SimulationStateHub.updateTelemetry {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    lastError = msg
                )
            }
            stopSelf()
            return
        }

        SimulationStateHub.updateTelemetry {
            it.copy(
                isRunning = true,
                isPaused = false,
                injectedProviders = activeProviders.toList(),
                lastError = null
            )
        }

        simJob = serviceScope.launch {
            var lastTickNs = SystemClock.elapsedRealtimeNanos()
            while (isActive) {
                val cfg = SimulationStateHub.config.value
                if (SimulationStateHub.resetRequested) {
                    kinematicEngine.reset(cfg)
                    SimulationStateHub.resetRequested = false
                    totalDistanceM = 0.0
                    trailBuffer.clear()
                }

                // Sync provider list if user toggled providers live
                ensureProviderSelection(cfg)

                val nowNs = SystemClock.elapsedRealtimeNanos()
                val dtSec = ((nowNs - lastTickNs) / 1_000_000_000.0).coerceIn(0.05, 1.5)
                lastTickNs = nowNs

                if (!isPaused) {
                    kinematicEngine.joystickVectorX = SimulationStateHub.joystickX
                    kinematicEngine.joystickVectorY = SimulationStateHub.joystickY

                    val frame = kinematicEngine.step(cfg, dtSec)
                    totalDistanceM += frame.distanceDeltaMeters
                    frameCounter++

                    val nowMs = System.currentTimeMillis()
                    val sats = GnssTelemetrySimulator.generateConstellation(
                        frame.wgsLat, frame.wgsLng, cfg.signalEnvironment, nowMs
                    )
                    val nmea = GnssTelemetrySimulator.generateNmea(frame, sats, cfg.signalEnvironment, nowMs)

                    // Inject into all active framework providers
                    val injectErr = injectLocationFrame(frame)
                    if (injectErr != null) {
                        SimulationStateHub.updateTelemetry {
                            it.copy(isRunning = false, isPaused = false, lastError = injectErr)
                        }
                        stopSimulation()
                        stopSelf()
                        break
                    }

                    // Keep a compact breadcrumb trail for map visualization
                    val pt = LatLngPoint(frame.wgsLat, frame.wgsLng)
                    val lastPt = trailBuffer.lastOrNull()
                    if (lastPt == null || CoordConverter.haversineDistanceMeters(lastPt.lat, lastPt.lng, pt.lat, pt.lng) >= 1.2) {
                        if (trailBuffer.size >= 180) trailBuffer.removeFirst()
                        trailBuffer.addLast(pt)
                    }

                    SimulationStateHub.updateTelemetry {
                        it.copy(
                            isRunning = true,
                            isPaused = false,
                            wgsLat = frame.wgsLat,
                            wgsLng = frame.wgsLng,
                            altitudeMeters = frame.altitudeMeters,
                            speedMps = frame.speedMps,
                            bearingDeg = frame.bearingDeg,
                            horizontalAccuracyMeters = frame.horizontalAccuracyMeters,
                            verticalAccuracyMeters = frame.verticalAccuracyMeters,
                            elapsedTimeSec = (nowMs - startTimestampMs) / 1000L,
                            distanceTraveledMeters = totalDistanceM,
                            routeProgressFraction = frame.routeProgressFraction,
                            activeWaypointIndex = frame.activeWaypointIndex,
                            injectedProviders = activeProviders.toList(),
                            frameCount = frameCounter,
                            lastError = null,
                            satellites = sats,
                            latestNmea = nmea,
                            recentTrailWgs = trailBuffer.toList()
                        )
                    }

                    if (frameCounter % 5L == 0L) {
                        updateNotification(frame.wgsLat, frame.wgsLng)
                    }
                }

                val intervalMs = (1000L / cfg.updateRateHz.coerceIn(1, 10)).coerceAtLeast(100L)
                delay(intervalMs)
            }
        }
    }

    private fun setupProviders(cfg: SimulationConfig): Result<Unit> {
        teardownProviders()
        val desired = buildDesiredProviders(cfg)
        if (desired.isEmpty()) {
            return Result.failure(IllegalStateException("请至少启用一个定位注入源 (GPS / Network / Fused)"))
        }

        var anySecurityError = false
        for (provider in desired) {
            val res = registerTestProvider(provider)
            if (res.isSuccess) {
                activeProviders += provider
            } else if (res.exceptionOrNull() is SecurityException) {
                anySecurityError = true
            }
        }

        if (activeProviders.isEmpty()) {
            val msg = if (anySecurityError) {
                "请在手机「开发者选项 → 选择模拟位置信息应用」中选中 Simulation"
            } else {
                "系统拒绝注册 TestProvider，请检查定位权限与开发者选项"
            }
            return Result.failure(SecurityException(msg))
        }
        return Result.success(Unit)
    }

    private fun ensureProviderSelection(cfg: SimulationConfig) {
        val desired = buildDesiredProviders(cfg)
        if (desired == activeProviders) return
        val toRemove = activeProviders - desired
        val toAdd = desired - activeProviders
        toRemove.forEach { p ->
            runCatching {
                locationManager.setTestProviderEnabled(p, false)
                locationManager.removeTestProvider(p)
            }
            activeProviders -= p
        }
        toAdd.forEach { p ->
            if (registerTestProvider(p).isSuccess) {
                activeProviders += p
            }
        }
    }

    private fun buildDesiredProviders(cfg: SimulationConfig): Set<String> {
        val set = linkedSetOf<String>()
        if (cfg.injectGpsProvider) set += LocationManager.GPS_PROVIDER
        if (cfg.injectNetworkProvider) set += LocationManager.NETWORK_PROVIDER
        if (cfg.injectFusedProvider && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            set += LocationManager.FUSED_PROVIDER
        }
        return set
    }

    @Suppress("DEPRECATION")
    private fun registerTestProvider(provider: String): Result<Unit> = runCatching {
        runCatching { locationManager.removeTestProvider(provider) }
        val isGps = provider == LocationManager.GPS_PROVIDER
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val props = ProviderProperties.Builder()
                .setHasNetworkRequirement(!isGps)
                .setHasSatelliteRequirement(isGps)
                .setHasCellRequirement(false)
                .setHasMonetaryCost(false)
                .setHasAltitudeSupport(true)
                .setHasSpeedSupport(true)
                .setHasBearingSupport(true)
                .setPowerUsage(ProviderProperties.POWER_USAGE_LOW)
                .setAccuracy(if (isGps) ProviderProperties.ACCURACY_FINE else ProviderProperties.ACCURACY_COARSE)
                .build()
            locationManager.addTestProvider(provider, props)
        } else {
            locationManager.addTestProvider(
                provider,
                !isGps,
                isGps,
                false,
                false,
                true,
                true,
                true,
                android.location.Criteria.POWER_LOW,
                if (isGps) android.location.Criteria.ACCURACY_FINE else android.location.Criteria.ACCURACY_COARSE
            )
        }
        locationManager.setTestProviderEnabled(provider, true)
    }

    private fun injectLocationFrame(frame: com.liquidgeo.app.engine.KinematicFrame): String? {
        val timeMs = System.currentTimeMillis()
        val elapsedNs = SystemClock.elapsedRealtimeNanos()
        for (provider in activeProviders.toList()) {
            val isNetwork = provider == LocationManager.NETWORK_PROVIDER
            val loc = Location(provider).apply {
                latitude = frame.wgsLat
                longitude = frame.wgsLng
                altitude = frame.altitudeMeters
                speed = frame.speedMps
                bearing = frame.bearingDeg
                accuracy = if (isNetwork) {
                    (frame.horizontalAccuracyMeters * 2.6f).coerceAtLeast(12f)
                } else {
                    frame.horizontalAccuracyMeters
                }
                time = timeMs
                elapsedRealtimeNanos = elapsedNs
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    verticalAccuracyMeters = frame.verticalAccuracyMeters
                    speedAccuracyMetersPerSecond = if (frame.speedMps > 0.1f) 0.35f else 0.12f
                    bearingAccuracyDegrees = if (frame.speedMps > 0.2f) 4.5f else 18.0f
                }
            }
            val err = runCatching {
                locationManager.setTestProviderLocation(provider, loc)
            }.exceptionOrNull()
            if (err is SecurityException) {
                return "模拟位置权限失效，请在「开发者选项」重新选择本应用"
            }
        }
        return null
    }

    private fun teardownProviders() {
        activeProviders.toList().forEach { provider ->
            runCatching {
                locationManager.setTestProviderEnabled(provider, false)
                locationManager.removeTestProvider(provider)
            }
        }
        activeProviders.clear()
    }

    private fun stopSimulation() {
        simJob?.cancel()
        simJob = null
        teardownProviders()
        joystickOverlay.hide()
        SimulationStateHub.updateTelemetry {
            it.copy(
                isRunning = false,
                isPaused = false,
                injectedProviders = emptyList()
            )
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Simulation 定位模拟服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保持后台高精度定位仿真运行"
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun updateNotification(lat: Double, lng: Double) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(lat, lng))
    }

    private fun buildNotification(lat: Double, lng: Double): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MockLocationService::class.java).setAction(ACTION_TOGGLE_PAUSE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, MockLocationService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val modeLabel = SimulationStateHub.config.value.mode.label
        val statusText = if (isPaused) "已暂停" else "运行中 · $modeLabel"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("Simulation · $statusText")
            .setContentText(String.format(Locale.US, "WGS84: %.6f, %.6f", lat, lng))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, if (isPaused) "继续" else "暂停", pauseIntent)
            .addAction(0, "停止", stopIntent)
            .build()
    }

    override fun onDestroy() {
        stopSimulation()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "liquidgeo_sim_channel"
        private const val NOTIFICATION_ID = 4108

        const val ACTION_START = "com.liquidgeo.app.ACTION_START"
        const val ACTION_STOP = "com.liquidgeo.app.ACTION_STOP"
        const val ACTION_TOGGLE_PAUSE = "com.liquidgeo.app.ACTION_TOGGLE_PAUSE"
        const val ACTION_SHOW_JOYSTICK = "com.liquidgeo.app.ACTION_SHOW_JOYSTICK"
        const val ACTION_HIDE_JOYSTICK = "com.liquidgeo.app.ACTION_HIDE_JOYSTICK"

        fun isMockAppSelected(context: Context): Boolean {
            return runCatching {
                val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    appOps.unsafeCheckOpNoThrow(
                        AppOpsManager.OPSTR_MOCK_LOCATION,
                        Process.myUid(),
                        context.packageName
                    )
                } else {
                    @Suppress("DEPRECATION")
                    appOps.checkOpNoThrow(
                        AppOpsManager.OPSTR_MOCK_LOCATION,
                        Process.myUid(),
                        context.packageName
                    )
                }
                mode == AppOpsManager.MODE_ALLOWED
            }.getOrDefault(false)
        }

        fun start(context: Context) {
            val intent = Intent(context, MockLocationService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, MockLocationService::class.java).setAction(ACTION_STOP))
        }

        fun togglePause(context: Context) {
            context.startService(Intent(context, MockLocationService::class.java).setAction(ACTION_TOGGLE_PAUSE))
        }

        fun setJoystickOverlay(context: Context, show: Boolean) {
            val action = if (show) ACTION_SHOW_JOYSTICK else ACTION_HIDE_JOYSTICK
            context.startService(Intent(context, MockLocationService::class.java).setAction(action))
        }
    }
}
