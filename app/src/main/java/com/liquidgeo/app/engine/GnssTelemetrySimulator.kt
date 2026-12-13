package com.liquidgeo.app.engine

import com.liquidgeo.app.data.model.GnssConstellation
import com.liquidgeo.app.data.model.GnssSatellite
import com.liquidgeo.app.data.model.NmeaFrame
import com.liquidgeo.app.data.model.SignalEnvironment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates realistic multi-constellation GNSS satellite ephemeris snapshots (GPS / BDS / GLONASS / Galileo)
 * and checksum-verified NMEA-0183 telemetry sentences ($GPGGA, $GPRMC, $GPVTG, $GPGSA).
 */
object GnssTelemetrySimulator {
    private val utcTimeFmt = SimpleDateFormat("HHmmss.SS", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    private val utcDateFmt = SimpleDateFormat("ddMMyy", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun generateConstellation(
        wgsLat: Double,
        wgsLng: Double,
        env: SignalEnvironment,
        timestampMs: Long
    ): List<GnssSatellite> {
        val phase = (timestampMs / 1000.0) * 0.015 + (wgsLat + wgsLng) * 0.1
        val targetCount = env.visibleSatellites
        val list = ArrayList<GnssSatellite>(targetCount)
        val constellations = GnssConstellation.entries

        for (i in 0 until targetCount) {
            val c = constellations[i % constellations.size]
            val svid = when (c) {
                GnssConstellation.GPS -> 2 + (i * 3) % 30
                GnssConstellation.BDS -> 201 + (i * 2) % 35
                GnssConstellation.GLONASS -> 65 + (i * 2) % 24
                GnssConstellation.GALILEO -> 301 + (i * 3) % 30
            }
            val az = ((i * (360f / targetCount) + (sin(phase + i) * 12.0).toFloat() + 360f) % 360f)
            val elev = (14f + 68f * abs(cos(phase * 0.6 + i * 0.85)).toFloat()).coerceIn(8f, 87f)
            val elevFactor = (elev / 90f) * 6f
            val cn0Jitter = (sin(phase * 3.1 + i * 1.7) * 2.4).toFloat()
            val cn0 = (env.baseCn0 + elevFactor + cn0Jitter).coerceIn(14f, 49f)
            val used = elev >= 12f && cn0 >= 20f
            list += GnssSatellite(
                svid = svid,
                constellation = c,
                elevationDeg = elev,
                azimuthDeg = az,
                cn0DbHz = cn0,
                usedInFix = used
            )
        }
        return list
    }

    fun generateNmea(
        frame: KinematicFrame,
        satellites: List<GnssSatellite>,
        env: SignalEnvironment,
        timestampMs: Long
    ): NmeaFrame {
        val now = Date(timestampMs)
        val utcTime = synchronized(utcTimeFmt) { utcTimeFmt.format(now) }
        val utcDate = synchronized(utcDateFmt) { utcDateFmt.format(now) }

        val latDm = toNmeaLat(frame.wgsLat)
        val latHem = if (frame.wgsLat >= 0) "N" else "S"
        val lngDm = toNmeaLng(frame.wgsLng)
        val lngHem = if (frame.wgsLng >= 0) "E" else "W"

        val usedCount = satellites.count { it.usedInFix }.coerceIn(4, 12)
        val hdop = String.format(Locale.US, "%.1f", env.hdop)
        val pdop = String.format(Locale.US, "%.1f", env.hdop * 1.38f)
        val vdop = String.format(Locale.US, "%.1f", env.hdop * 1.15f)
        val altStr = String.format(Locale.US, "%.1f", frame.altitudeMeters)

        val knots = frame.speedMps * 1.943844f
        val kmh = frame.speedMps * 3.6f
        val knotsStr = String.format(Locale.US, "%.2f", knots)
        val kmhStr = String.format(Locale.US, "%.2f", kmh)
        val brngStr = String.format(Locale.US, "%.1f", frame.bearingDeg)

        val ggaBody = "GPGGA,$utcTime,$latDm,$latHem,$lngDm,$lngHem,1,${String.format(Locale.US, "%02d", usedCount)},$hdop,$altStr,M,0.0,M,,"
        val rmcBody = "GPRMC,$utcTime,A,$latDm,$latHem,$lngDm,$lngHem,$knotsStr,$brngStr,$utcDate,,,A"
        val vtgBody = "GPVTG,$brngStr,T,,M,$knotsStr,N,$kmhStr,K,A"

        val prns = satellites.filter { it.usedInFix }.take(12).map {
            String.format(Locale.US, "%02d", (it.svid % 99).coerceAtLeast(1))
        }
        val paddedPrns = (0 until 12).joinToString(",") { idx -> prns.getOrElse(idx) { "" } }
        val gsaBody = "GPGSA,A,3,$paddedPrns,$pdop,$hdop,$vdop"

        return NmeaFrame(
            timestampMs = timestampMs,
            gga = wrapNmea(ggaBody),
            rmc = wrapNmea(rmcBody),
            vtg = wrapNmea(vtgBody),
            gsa = wrapNmea(gsaBody)
        )
    }

    fun wrapNmea(body: String): String {
        var xor = 0
        for (ch in body) {
            xor = xor xor ch.code
        }
        return String.format(Locale.US, "$%s*%02X", body, xor and 0xFF)
    }

    private fun toNmeaLat(lat: Double): String {
        val absLat = abs(lat)
        val deg = absLat.toInt()
        val min = (absLat - deg) * 60.0
        return String.format(Locale.US, "%02d%07.4f", deg, min)
    }

    private fun toNmeaLng(lng: Double): String {
        val absLng = abs(lng)
        val deg = absLng.toInt()
        val min = (absLng - deg) * 60.0
        return String.format(Locale.US, "%03d%07.4f", deg, min)
    }
}
