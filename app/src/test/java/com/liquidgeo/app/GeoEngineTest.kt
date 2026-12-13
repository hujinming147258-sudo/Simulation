package com.liquidgeo.app

import com.liquidgeo.app.data.model.RouteLoopMode
import com.liquidgeo.app.data.model.SignalEnvironment
import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.SimulationMode
import com.liquidgeo.app.data.model.Waypoint
import com.liquidgeo.app.data.remote.GeocodingService
import com.liquidgeo.app.engine.CoordConverter
import com.liquidgeo.app.engine.GnssTelemetrySimulator
import com.liquidgeo.app.engine.GpxKmlSerializer
import com.liquidgeo.app.engine.KinematicEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GeoEngineTest {

    @Test
    fun coordinateRoundTripPrecision() {
        val wgsLat = 39.908823
        val wgsLng = 116.397470

        val gcj = CoordConverter.wgsToGcj(wgsLat, wgsLng)
        val backFromGcj = CoordConverter.gcjToWgs(gcj.lat, gcj.lng)
        assertTrue(abs(backFromGcj.lat - wgsLat) < 1e-6)
        assertTrue(abs(backFromGcj.lng - wgsLng) < 1e-6)

        val bd = CoordConverter.wgsToBd(wgsLat, wgsLng)
        val backFromBd = CoordConverter.bdToWgs(bd.lat, bd.lng)
        assertTrue(abs(backFromBd.lat - wgsLat) < 2e-5)
        assertTrue(abs(backFromBd.lng - wgsLng) < 2e-5)
    }

    @Test
    fun parseCoordinateFormats() {
        val p1 = CoordConverter.parseCoordinateInput("31.239666, 121.499763")
        assertNotNull(p1)
        assertEquals(31.239666, p1!!.lat, 1e-6)
        assertEquals(121.499763, p1.lng, 1e-6)

        val p2 = CoordConverter.parseCoordinateInput("121.499763, 31.239666")
        assertNotNull(p2)
        assertEquals(31.239666, p2!!.lat, 1e-6)
        assertEquals(121.499763, p2.lng, 1e-6)
    }

    @Test
    fun kinematicEngineDriftAndRouteSimulation() {
        val engine = KinematicEngine()
        val staticCfg = SimulationConfig(
            mode = SimulationMode.STATIC,
            targetWgsLat = 39.908823,
            targetWgsLng = 116.397470,
            enableMicroDrift = true,
            driftRadiusMeters = 3.0f
        )
        engine.reset(staticCfg)
        repeat(20) {
            val frame = engine.step(staticCfg, 0.5)
            val dist = CoordConverter.haversineDistanceMeters(
                staticCfg.targetWgsLat, staticCfg.targetWgsLng,
                frame.wgsLat, frame.wgsLng
            )
            assertTrue("OU drift must remain bounded near anchor: $dist", dist < 10.0)
        }

        val routeCfg = SimulationConfig(
            mode = SimulationMode.ROUTE,
            speedMps = 10.0f,
            loopMode = RouteLoopMode.ONCE,
            waypoints = listOf(
                Waypoint(name = "A", wgsLat = 39.9000, wgsLng = 116.3900),
                Waypoint(name = "B", wgsLat = 39.9010, wgsLng = 116.3900)
            )
        )
        engine.reset(routeCfg)
        val f1 = engine.step(routeCfg, 1.0)
        assertTrue(f1.distanceDeltaMeters > 0.0)
        assertTrue(f1.routeProgressFraction > 0f)
    }

    @Test
    fun nmeaChecksumValidation() {
        val frame = com.liquidgeo.app.engine.KinematicFrame(
            wgsLat = 39.908823,
            wgsLng = 116.397470,
            altitudeMeters = 45.0,
            speedMps = 2.5f,
            bearingDeg = 90f,
            horizontalAccuracyMeters = 3.5f,
            verticalAccuracyMeters = 4.5f,
            distanceDeltaMeters = 1.2,
            routeProgressFraction = 0.5f,
            activeWaypointIndex = 0
        )
        val sats = GnssTelemetrySimulator.generateConstellation(
            frame.wgsLat, frame.wgsLng, SignalEnvironment.OPEN_SKY, 1_700_000_000_000L
        )
        val nmea = GnssTelemetrySimulator.generateNmea(frame, sats, SignalEnvironment.OPEN_SKY, 1_700_000_000_000L)
        listOf(nmea.gga, nmea.rmc, nmea.vtg, nmea.gsa).forEach { sentence ->
            assertTrue(sentence.startsWith("$"))
            val starIdx = sentence.indexOf('*')
            assertTrue(starIdx > 1)
            val body = sentence.substring(1, starIdx)
            val expected = sentence.substring(starIdx + 1).toInt(16)
            var actual = 0
            for (ch in body) actual = actual xor ch.code
            assertEquals(expected, actual)
        }
    }

    @Test
    fun gpxExportAndParseRoundTrip() {
        val wps = listOf(
            Waypoint(name = "Start", wgsLat = 39.908823, wgsLng = 116.397470, altitudeMeters = 45.0),
            Waypoint(name = "End", wgsLat = 39.914250, wgsLng = 116.403600, altitudeMeters = 48.0)
        )
        val gpx = GpxKmlSerializer.exportGpx("TestTrack", wps)
        val parsed = GpxKmlSerializer.parseRoute(gpx)
        assertEquals(2, parsed.size)
        assertEquals(39.908823, parsed[0].wgsLat, 1e-5)
        assertEquals(116.403600, parsed[1].wgsLng, 1e-5)
    }

    @Test
    fun instantSearchIndexMatches() {
        val bj = GeocodingService.instantLocalMatch("天安门")
        assertTrue(bj.isNotEmpty())
        val sh = GeocodingService.instantLocalMatch("陆家嘴")
        assertTrue(sh.isNotEmpty())
    }
}
