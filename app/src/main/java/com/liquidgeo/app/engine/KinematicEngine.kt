package com.liquidgeo.app.engine

import com.liquidgeo.app.data.model.LatLngPoint
import com.liquidgeo.app.data.model.RouteLoopMode
import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.SimulationMode
import com.liquidgeo.app.data.model.Waypoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class KinematicFrame(
    val wgsLat: Double,
    val wgsLng: Double,
    val altitudeMeters: Double,
    val speedMps: Float,
    val bearingDeg: Float,
    val horizontalAccuracyMeters: Float,
    val verticalAccuracyMeters: Float,
    val distanceDeltaMeters: Double,
    val routeProgressFraction: Float,
    val activeWaypointIndex: Int,
    val routeCompleted: Boolean = false
)

/**
 * High-fidelity 4D kinematic motion & stochastic GNSS signal simulator.
 * Combines Ornstein-Uhlenbeck mean-reverting micro-drift, route spline/turn-deceleration
 * interpolation, smooth bearing slewing, and terrain altitude synthesis.
 */
class KinematicEngine {
    private val random = Random(System.nanoTime())

    // Ornstein-Uhlenbeck drift state in local North/East meters
    private var driftNorthM = 0.0
    private var driftEastM = 0.0
    private var accuracyWalk = 0f

    // Current dynamic anchor (used by joystick & static)
    private var currentLat = 39.908823
    private var currentLng = 116.397470
    private var currentSpeedMps = 0f
    private var currentBearingDeg = 0f
    private var simClockSec = 0.0

    // Route progress state
    private var routeDistanceMeters = 0.0
    private var routeForward = true

    // Joystick input vector (x = East [-1..1], y = North [-1..1])
    @Volatile
    var joystickVectorX: Float = 0f
    @Volatile
    var joystickVectorY: Float = 0f

    fun reset(config: SimulationConfig) {
        driftNorthM = 0.0
        driftEastM = 0.0
        accuracyWalk = 0f
        simClockSec = 0.0
        routeDistanceMeters = 0.0
        routeForward = true
        currentSpeedMps = 0f
        if (config.mode == SimulationMode.ROUTE && config.waypoints.isNotEmpty()) {
            currentLat = config.waypoints.first().wgsLat
            currentLng = config.waypoints.first().wgsLng
        } else {
            currentLat = config.targetWgsLat
            currentLng = config.targetWgsLng
        }
    }

    fun step(config: SimulationConfig, dtSec: Double): KinematicFrame {
        val clampedDt = dtSec.coerceIn(0.05, 2.0)
        simClockSec += clampedDt

        // 1. Update Ornstein-Uhlenbeck mean-reverting drift (smooth organic wander, no wild jumps)
        val driftSigma = if (config.enableMicroDrift) {
            config.driftRadiusMeters.coerceAtLeast(0.4f).toDouble()
        } else {
            0.0
        }
        if (driftSigma > 0.0) {
            val theta = 0.55 // mean-reversion rate
            val scale = driftSigma * sqrt(2.0 * theta * clampedDt) * 0.52
            driftNorthM = (driftNorthM - theta * driftNorthM * clampedDt + nextGaussian() * scale)
                .coerceIn(-driftSigma * 1.4, driftSigma * 1.4)
            driftEastM = (driftEastM - theta * driftEastM * clampedDt + nextGaussian() * scale)
                .coerceIn(-driftSigma * 1.4, driftSigma * 1.4)
        } else {
            driftNorthM = 0.0
            driftEastM = 0.0
        }

        // 2. Smooth accuracy jitter around environment baseline
        val envBaseAcc = config.signalEnvironment.baseAccuracyMeters
        accuracyWalk = (accuracyWalk * 0.72f + nextGaussian().toFloat() * (envBaseAcc * 0.14f))
            .coerceIn(-envBaseAcc * 0.35f, envBaseAcc * 0.65f)
        val hAcc = (envBaseAcc + accuracyWalk).coerceAtLeast(1.8f)
        val vAcc = (hAcc * 1.28f).coerceAtLeast(2.5f)

        return when (config.mode) {
            SimulationMode.STATIC -> stepStatic(config, clampedDt, hAcc, vAcc)
            SimulationMode.JOYSTICK -> stepJoystick(config, clampedDt, hAcc, vAcc)
            SimulationMode.ROUTE -> stepRoute(config, clampedDt, hAcc, vAcc)
        }
    }

    private fun stepStatic(
        config: SimulationConfig,
        dtSec: Double,
        hAcc: Float,
        vAcc: Float
    ): KinematicFrame {
        val prevLat = currentLat
        val prevLng = currentLng
        currentLat = config.targetWgsLat
        currentLng = config.targetWgsLng

        val outputPos = CoordConverter.offsetByMeters(currentLat, currentLng, driftNorthM, driftEastM)
        val driftSpeed = if (config.enableMicroDrift) {
            (hypot(driftNorthM, driftEastM) * 0.18).toFloat().coerceIn(0f, 0.35f)
        } else {
            0f
        }
        currentSpeedMps = driftSpeed
        if (config.enableMicroDrift && (abs(driftNorthM) + abs(driftEastM)) > 0.05) {
            val driftHeading = ((Math.toDegrees(atan2(driftEastM, driftNorthM)) + 360.0) % 360.0).toFloat()
            currentBearingDeg = slewBearing(currentBearingDeg, driftHeading, maxDeltaDeg = 22f * dtSec.toFloat())
        }

        val alt = computeAltitude(config, outputPos.lat, outputPos.lng, config.baseAltitudeMeters)
        val deltaDist = CoordConverter.haversineDistanceMeters(prevLat, prevLng, currentLat, currentLng)

        return KinematicFrame(
            wgsLat = outputPos.lat,
            wgsLng = outputPos.lng,
            altitudeMeters = alt,
            speedMps = currentSpeedMps,
            bearingDeg = currentBearingDeg,
            horizontalAccuracyMeters = hAcc,
            verticalAccuracyMeters = vAcc,
            distanceDeltaMeters = deltaDist,
            routeProgressFraction = 0f,
            activeWaypointIndex = 0
        )
    }

    private fun stepJoystick(
        config: SimulationConfig,
        dtSec: Double,
        hAcc: Float,
        vAcc: Float
    ): KinematicFrame {
        val mag = hypot(joystickVectorX.toDouble(), joystickVectorY.toDouble()).coerceIn(0.0, 1.0)
        val targetSpeed = if (mag > 0.08) {
            val base = config.speedMps.coerceAtLeast(0.5f) * mag.toFloat()
            applySpeedFluctuation(config, base)
        } else {
            0f
        }

        // Smooth acceleration/deceleration
        val accelRate = (config.speedMps.coerceAtLeast(1.5f) * 1.8f) * dtSec.toFloat()
        currentSpeedMps = approach(currentSpeedMps, targetSpeed, accelRate)

        var distStep = 0.0
        if (mag > 0.08) {
            val desiredHeading = ((Math.toDegrees(atan2(joystickVectorX.toDouble(), joystickVectorY.toDouble())) + 360.0) % 360.0).toFloat()
            currentBearingDeg = slewBearing(currentBearingDeg, desiredHeading, maxDeltaDeg = 180f * dtSec.toFloat())
        }

        if (currentSpeedMps > 0.02f) {
            distStep = currentSpeedMps * dtSec
            val moved = CoordConverter.destinationPoint(currentLat, currentLng, distStep, currentBearingDeg.toDouble())
            currentLat = moved.lat
            currentLng = moved.lng
        }

        val outputPos = CoordConverter.offsetByMeters(currentLat, currentLng, driftNorthM * 0.65, driftEastM * 0.65)
        val alt = computeAltitude(config, outputPos.lat, outputPos.lng, config.baseAltitudeMeters)

        return KinematicFrame(
            wgsLat = outputPos.lat,
            wgsLng = outputPos.lng,
            altitudeMeters = alt,
            speedMps = currentSpeedMps,
            bearingDeg = currentBearingDeg,
            horizontalAccuracyMeters = hAcc,
            verticalAccuracyMeters = vAcc,
            distanceDeltaMeters = distStep,
            routeProgressFraction = 0f,
            activeWaypointIndex = 0
        )
    }

    private fun stepRoute(
        config: SimulationConfig,
        dtSec: Double,
        hAcc: Float,
        vAcc: Float
    ): KinematicFrame {
        val rawWaypoints = config.waypoints
        if (rawWaypoints.size < 2) {
            return stepStatic(config, dtSec, hAcc, vAcc)
        }

        // Build effective path (add closing segment if LOOP)
        val points: List<Waypoint> = if (config.loopMode == RouteLoopMode.LOOP) {
            rawWaypoints + rawWaypoints.first()
        } else {
            rawWaypoints
        }

        val segmentLengths = DoubleArray(points.size - 1)
        val cumulative = DoubleArray(points.size)
        for (i in 0 until points.size - 1) {
            val d = CoordConverter.haversineDistanceMeters(
                points[i].wgsLat, points[i].wgsLng,
                points[i + 1].wgsLat, points[i + 1].wgsLng
            )
            segmentLengths[i] = d
            cumulative[i + 1] = cumulative[i] + d
        }
        val totalLen = cumulative.last().coerceAtLeast(1.0)
        routeDistanceMeters = routeDistanceMeters.coerceIn(0.0, totalLen)

        // Find current segment
        var segIdx = findSegmentIndex(cumulative, routeDistanceMeters)
        val segLen = segmentLengths[segIdx].coerceAtLeast(0.01)
        val segOffset = (routeDistanceMeters - cumulative[segIdx]).coerceIn(0.0, segLen)
        val segBearing = if (routeForward) {
            CoordConverter.initialBearingDeg(
                points[segIdx].wgsLat, points[segIdx].wgsLng,
                points[segIdx + 1].wgsLat, points[segIdx + 1].wgsLng
            )
        } else {
            CoordConverter.initialBearingDeg(
                points[segIdx + 1].wgsLat, points[segIdx + 1].wgsLng,
                points[segIdx].wgsLat, points[segIdx].wgsLng
            )
        }

        // Turn-angle deceleration when approaching a corner
        var speedFactor = 1.0f
        if (config.enableTurnDeceleration) {
            val distToNextNode = if (routeForward) (segLen - segOffset) else segOffset
            val lookAheadDist = (config.speedMps * 2.5f).coerceIn(4f, 45f).toDouble()
            if (distToNextNode < lookAheadDist) {
                val nextBearing = if (routeForward && segIdx + 2 < points.size) {
                    CoordConverter.initialBearingDeg(
                        points[segIdx + 1].wgsLat, points[segIdx + 1].wgsLng,
                        points[segIdx + 2].wgsLat, points[segIdx + 2].wgsLng
                    )
                } else if (!routeForward && segIdx > 0) {
                    CoordConverter.initialBearingDeg(
                        points[segIdx].wgsLat, points[segIdx].wgsLng,
                        points[segIdx - 1].wgsLat, points[segIdx - 1].wgsLng
                    )
                } else {
                    segBearing
                }
                val turnAngle = angleDiffDeg(segBearing, nextBearing)
                if (turnAngle > 22f) {
                    val cornerSeverity = ((turnAngle - 22f) / 130f).coerceIn(0f, 0.65f)
                    val proximity = (1.0 - distToNextNode / lookAheadDist).toFloat().coerceIn(0f, 1f)
                    speedFactor = (1f - cornerSeverity * proximity).coerceAtLeast(0.35f)
                }
            }
        }

        // Ease-out deceleration near terminal endpoint in ONCE mode
        var completed = false
        if (config.loopMode == RouteLoopMode.ONCE) {
            val remaining = totalLen - routeDistanceMeters
            if (remaining < 0.4) {
                completed = true
                speedFactor = 0f
            } else if (remaining < 8.0) {
                speedFactor = minOf(speedFactor, (remaining / 8.0).toFloat().coerceIn(0.2f, 1f))
            }
        }

        val targetSpeed = if (completed) 0f else applySpeedFluctuation(config, config.speedMps * speedFactor)
        val accelLimit = (config.speedMps.coerceAtLeast(1.5f) * 1.4f) * dtSec.toFloat()
        currentSpeedMps = approach(currentSpeedMps, targetSpeed, accelLimit)

        val stepDist = (currentSpeedMps * dtSec).coerceAtLeast(0.0)
        if (!completed && stepDist > 0.0) {
            if (routeForward) {
                routeDistanceMeters += stepDist
                if (routeDistanceMeters >= totalLen) {
                    when (config.loopMode) {
                        RouteLoopMode.ONCE -> {
                            routeDistanceMeters = totalLen
                            completed = true
                            currentSpeedMps = 0f
                        }
                        RouteLoopMode.LOOP -> {
                            routeDistanceMeters %= totalLen
                        }
                        RouteLoopMode.PING_PONG -> {
                            routeDistanceMeters = (2 * totalLen - routeDistanceMeters).coerceIn(0.0, totalLen)
                            routeForward = false
                        }
                    }
                }
            } else {
                routeDistanceMeters -= stepDist
                if (routeDistanceMeters <= 0.0) {
                    routeDistanceMeters = (-routeDistanceMeters).coerceIn(0.0, totalLen)
                    routeForward = true
                }
            }
        }

        segIdx = findSegmentIndex(cumulative, routeDistanceMeters)
        val sLen = segmentLengths[segIdx].coerceAtLeast(0.01)
        val t = ((routeDistanceMeters - cumulative[segIdx]) / sLen).coerceIn(0.0, 1.0)
        val p0 = points[segIdx]
        val p1 = points[segIdx + 1]

        currentLat = p0.wgsLat + (p1.wgsLat - p0.wgsLat) * t
        currentLng = p0.wgsLng + (p1.wgsLng - p0.wgsLng) * t
        val interpAlt = p0.altitudeMeters + (p1.altitudeMeters - p0.altitudeMeters) * t

        val desiredBearing = if (routeForward) {
            CoordConverter.initialBearingDeg(p0.wgsLat, p0.wgsLng, p1.wgsLat, p1.wgsLng)
        } else {
            CoordConverter.initialBearingDeg(p1.wgsLat, p1.wgsLng, p0.wgsLat, p0.wgsLng)
        }
        currentBearingDeg = slewBearing(currentBearingDeg, desiredBearing, maxDeltaDeg = 140f * dtSec.toFloat())

        val driftScale = if (currentSpeedMps > 2f) 0.45 else 0.75
        val outputPos = CoordConverter.offsetByMeters(
            currentLat, currentLng,
            driftNorthM * driftScale,
            driftEastM * driftScale
        )
        val alt = computeAltitude(config, outputPos.lat, outputPos.lng, interpAlt)

        return KinematicFrame(
            wgsLat = outputPos.lat,
            wgsLng = outputPos.lng,
            altitudeMeters = alt,
            speedMps = currentSpeedMps,
            bearingDeg = currentBearingDeg,
            horizontalAccuracyMeters = hAcc,
            verticalAccuracyMeters = vAcc,
            distanceDeltaMeters = stepDist,
            routeProgressFraction = (routeDistanceMeters / totalLen).toFloat().coerceIn(0f, 1f),
            activeWaypointIndex = segIdx.coerceIn(0, rawWaypoints.lastIndex),
            routeCompleted = completed
        )
    }

    private fun findSegmentIndex(cumulative: DoubleArray, dist: Double): Int {
        for (i in 0 until cumulative.size - 1) {
            if (dist <= cumulative[i + 1]) return i
        }
        return (cumulative.size - 2).coerceAtLeast(0)
    }

    private fun applySpeedFluctuation(config: SimulationConfig, baseSpeed: Float): Float {
        if (!config.enableSpeedFluctuation || baseSpeed <= 0.05f) return baseSpeed
        val wave = (sin(simClockSec * 0.7) * 0.05 + sin(simClockSec * 1.9) * 0.025).toFloat()
        return (baseSpeed * (1f + wave)).coerceAtLeast(0f)
    }

    private fun computeAltitude(
        config: SimulationConfig,
        lat: Double,
        lng: Double,
        anchorAlt: Double
    ): Double {
        if (!config.enableAltitudeTerrain) return anchorAlt
        val terrainWave = sin(lat * 1800.0) * 1.6 + cos(lng * 1600.0) * 1.4
        val gpsAltJitter = sin(simClockSec * 0.43) * 0.35
        return anchorAlt + terrainWave + gpsAltJitter
    }

    private fun approach(current: Float, target: Float, maxDelta: Float): Float {
        val diff = target - current
        return if (abs(diff) <= maxDelta) target else current + if (diff > 0) maxDelta else -maxDelta
    }

    private fun slewBearing(current: Float, target: Float, maxDeltaDeg: Float): Float {
        var diff = ((target - current + 540f) % 360f) - 180f
        if (abs(diff) > maxDeltaDeg) {
            diff = if (diff > 0f) maxDeltaDeg else -maxDeltaDeg
        }
        return ((current + diff + 360f) % 360f)
    }

    private fun angleDiffDeg(a: Float, b: Float): Float {
        val d = abs(((b - a + 540f) % 360f) - 180f)
        return d.coerceIn(0f, 180f)
    }

    private fun nextGaussian(): Double {
        val u1 = random.nextDouble().coerceIn(1e-7, 1.0)
        val u2 = random.nextDouble()
        return sqrt(-2.0 * kotlin.math.ln(u1)) * cos(2.0 * PI * u2)
    }
}
