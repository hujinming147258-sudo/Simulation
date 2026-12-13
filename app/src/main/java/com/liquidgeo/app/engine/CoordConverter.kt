package com.liquidgeo.app.engine

import com.liquidgeo.app.data.model.CoordSystem
import com.liquidgeo.app.data.model.LatLngPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Bi-directional coordinate converter (WGS-84 / GCJ-02 / BD-09) and spherical geodesic utilities.
 */
object CoordConverter {
    private const val EARTH_RADIUS_M = 6_371_000.0
    private const val A = 6378245.0
    private const val EE = 0.00669342162296594323
    private const val X_PI = PI * 3000.0 / 180.0

    fun isOutOfChina(lat: Double, lng: Double): Boolean {
        return lng < 72.004 || lng > 137.8347 || lat < 0.8293 || lat > 55.8271
    }

    fun wgsToGcj(wgsLat: Double, wgsLng: Double): LatLngPoint {
        if (isOutOfChina(wgsLat, wgsLng)) return LatLngPoint(wgsLat, wgsLng)
        var dLat = transformLat(wgsLng - 105.0, wgsLat - 35.0)
        var dLng = transformLng(wgsLng - 105.0, wgsLat - 35.0)
        val radLat = wgsLat / 180.0 * PI
        var magic = sin(radLat)
        magic = 1 - EE * magic * magic
        val sqrtMagic = sqrt(magic)
        dLat = (dLat * 180.0) / ((A * (1 - EE)) / (magic * sqrtMagic) * PI)
        dLng = (dLng * 180.0) / (A / sqrtMagic * cos(radLat) * PI)
        return LatLngPoint(wgsLat + dLat, wgsLng + dLng)
    }

    /**
     * Exact iterative GCJ-02 -> WGS-84 inverse (sub-millimeter convergence in ~6 iterations).
     */
    fun gcjToWgs(gcjLat: Double, gcjLng: Double): LatLngPoint {
        if (isOutOfChina(gcjLat, gcjLng)) return LatLngPoint(gcjLat, gcjLng)
        var wgsLat = gcjLat
        var wgsLng = gcjLng
        val threshold = 1e-9
        for (i in 0 until 10) {
            val mapped = wgsToGcj(wgsLat, wgsLng)
            val dLat = mapped.lat - gcjLat
            val dLng = mapped.lng - gcjLng
            wgsLat -= dLat
            wgsLng -= dLng
            if (abs(dLat) < threshold && abs(dLng) < threshold) break
        }
        return LatLngPoint(wgsLat, wgsLng)
    }

    fun gcjToBd(gcjLat: Double, gcjLng: Double): LatLngPoint {
        val z = sqrt(gcjLng * gcjLng + gcjLat * gcjLat) + 0.00002 * sin(gcjLat * X_PI)
        val theta = atan2(gcjLat, gcjLng) + 0.000003 * cos(gcjLng * X_PI)
        val bdLng = z * cos(theta) + 0.0065
        val bdLat = z * sin(theta) + 0.006
        return LatLngPoint(bdLat, bdLng)
    }

    fun bdToGcj(bdLat: Double, bdLng: Double): LatLngPoint {
        val x = bdLng - 0.0065
        val y = bdLat - 0.006
        val z = sqrt(x * x + y * y) - 0.00002 * sin(y * X_PI)
        val theta = atan2(y, x) - 0.000003 * cos(x * X_PI)
        val gcjLng = z * cos(theta)
        val gcjLat = z * sin(theta)
        return LatLngPoint(gcjLat, gcjLng)
    }

    fun wgsToBd(wgsLat: Double, wgsLng: Double): LatLngPoint {
        val gcj = wgsToGcj(wgsLat, wgsLng)
        return gcjToBd(gcj.lat, gcj.lng)
    }

    fun bdToWgs(bdLat: Double, bdLng: Double): LatLngPoint {
        val gcj = bdToGcj(bdLat, bdLng)
        return gcjToWgs(gcj.lat, gcj.lng)
    }

    fun fromWgs(wgsLat: Double, wgsLng: Double, target: CoordSystem): LatLngPoint = when (target) {
        CoordSystem.WGS84 -> LatLngPoint(wgsLat, wgsLng)
        CoordSystem.GCJ02 -> wgsToGcj(wgsLat, wgsLng)
        CoordSystem.BD09 -> wgsToBd(wgsLat, wgsLng)
    }

    fun toWgs(lat: Double, lng: Double, source: CoordSystem): LatLngPoint = when (source) {
        CoordSystem.WGS84 -> LatLngPoint(lat, lng)
        CoordSystem.GCJ02 -> gcjToWgs(lat, lng)
        CoordSystem.BD09 -> bdToWgs(lat, lng)
    }

    fun haversineDistanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(rLat1) * cos(rLat2) * sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_M * c
    }

    fun initialBearingDeg(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lng2 - lng1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val deg = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        return deg.toFloat()
    }

    fun destinationPoint(lat: Double, lng: Double, distanceMeters: Double, bearingDeg: Double): LatLngPoint {
        if (abs(distanceMeters) < 1e-6) return LatLngPoint(lat, lng)
        val angularDist = distanceMeters / EARTH_RADIUS_M
        val brng = Math.toRadians(bearingDeg)
        val phi1 = Math.toRadians(lat)
        val lambda1 = Math.toRadians(lng)

        val sinPhi2 = sin(phi1) * cos(angularDist) + cos(phi1) * sin(angularDist) * cos(brng)
        val phi2 = asin(sinPhi2.coerceIn(-1.0, 1.0))
        val y = sin(brng) * sin(angularDist) * cos(phi1)
        val x = cos(angularDist) - sin(phi1) * sin(phi2)
        val lambda2 = lambda1 + atan2(y, x)
        return LatLngPoint(
            lat = Math.toDegrees(phi2),
            lng = ((Math.toDegrees(lambda2) + 540.0) % 360.0) - 180.0
        )
    }

    /**
     * Offset a point by local North/East meters (flat-Earth accurate within kilometers).
     */
    fun offsetByMeters(lat: Double, lng: Double, northMeters: Double, eastMeters: Double): LatLngPoint {
        val dLat = Math.toDegrees(northMeters / EARTH_RADIUS_M)
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.01)
        val dLng = Math.toDegrees(eastMeters / (EARTH_RADIUS_M * cosLat))
        return LatLngPoint(
            lat = (lat + dLat).coerceIn(-89.999, 89.999),
            lng = ((lng + dLng + 540.0) % 360.0) - 180.0
        )
    }

    /**
     * Parses user-pasted "lat, lng" or "lng, lat" coordinates cleanly.
     */
    fun parseCoordinateInput(raw: String): LatLngPoint? {
        val nums = Regex("""[-+]?\d+(?:\.\d+)?""")
            .findAll(raw.trim())
            .mapNotNull { it.value.toDoubleOrNull() }
            .toList()
        if (nums.size < 2) return null
        val a = nums[0]
        val b = nums[1]
        // Heuristic: if |a| > 90 and |b| <= 90, user pasted "lng, lat"
        return when {
            abs(a) <= 90.0 && abs(b) <= 180.0 -> {
                // In China, if a > 70 and b < 60, very likely "lng, lat"
                if (a > 70.0 && b in 0.0..60.0) LatLngPoint(b, a) else LatLngPoint(a, b)
            }
            abs(b) <= 90.0 && abs(a) <= 180.0 -> LatLngPoint(b, a)
            else -> null
        }
    }

    private fun transformLat(x: Double, y: Double): Double {
        var ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * sqrt(abs(x))
        ret += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        ret += (20.0 * sin(y * PI) + 40.0 * sin(y / 3.0 * PI)) * 2.0 / 3.0
        ret += (160.0 * sin(y / 12.0 * PI) + 320.0 * sin(y * PI / 30.0)) * 2.0 / 3.0
        return ret
    }

    private fun transformLng(x: Double, y: Double): Double {
        var ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * sqrt(abs(x))
        ret += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        ret += (20.0 * sin(x * PI) + 40.0 * sin(x / 3.0 * PI)) * 2.0 / 3.0
        ret += (150.0 * sin(x / 12.0 * PI) + 300.0 * sin(x / 30.0 * PI)) * 2.0 / 3.0
        return ret
    }
}
