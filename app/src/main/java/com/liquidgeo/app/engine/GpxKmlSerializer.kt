package com.liquidgeo.app.engine

import com.liquidgeo.app.data.model.Waypoint
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parses GPX / KML route files and serializes waypoints to standard GPX 1.1 XML.
 */
object GpxKmlSerializer {

    fun parseRoute(rawXml: String, fallbackPrefix: String = "航点"): List<Waypoint> {
        val trimmed = rawXml.trim()
        if (trimmed.isEmpty()) return emptyList()
        return if (trimmed.contains("<kml", ignoreCase = true) || trimmed.contains("<coordinates", ignoreCase = true)) {
            parseKml(trimmed, fallbackPrefix)
        } else {
            parseGpx(trimmed, fallbackPrefix)
        }
    }

    private fun parseGpx(xml: String, prefix: String): List<Waypoint> {
        val result = mutableListOf<Waypoint>()
        runCatching {
            val factory = DocumentBuilderFactory.newInstance()
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(InputSource(StringReader(xml)))
            val tags = listOf("trkpt", "rtept", "wpt")
            for (tag in tags) {
                val nodes = doc.getElementsByTagName(tag)
                if (nodes.length == 0) continue
                for (i in 0 until nodes.length) {
                    val el = nodes.item(i) as? Element ?: continue
                    val lat = el.getAttribute("lat").toDoubleOrNull() ?: continue
                    val lng = el.getAttribute("lon").toDoubleOrNull() ?: continue
                    if (lat !in -90.0..90.0 || lng !in -180.0..180.0) continue

                    val eleText = el.getElementsByTagName("ele").item(0)?.textContent?.trim()
                    val nameText = el.getElementsByTagName("name").item(0)?.textContent?.trim()
                    result += Waypoint(
                        name = if (!nameText.isNullOrEmpty()) nameText else "$prefix ${result.size + 1}",
                        wgsLat = lat,
                        wgsLng = lng,
                        altitudeMeters = eleText?.toDoubleOrNull() ?: 42.0
                    )
                }
                if (result.isNotEmpty()) break
            }
        }
        return result
    }

    private fun parseKml(xml: String, prefix: String): List<Waypoint> {
        val result = mutableListOf<Waypoint>()
        val coordRegex = Regex("""<coordinates[^>]*>([\s\S]*?)</coordinates>""", RegexOption.IGNORE_CASE)
        coordRegex.findAll(xml).forEach { match ->
            val block = match.groupValues[1].trim()
            val tokens = block.split(Regex("""\s+""")).filter { it.isNotBlank() }
            tokens.forEach { token ->
                val parts = token.split(",")
                if (parts.size >= 2) {
                    val lng = parts[0].toDoubleOrNull()
                    val lat = parts[1].toDoubleOrNull()
                    val alt = parts.getOrNull(2)?.toDoubleOrNull() ?: 42.0
                    if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) {
                        result += Waypoint(
                            name = "$prefix ${result.size + 1}",
                            wgsLat = lat,
                            wgsLng = lng,
                            altitudeMeters = alt
                        )
                    }
                }
            }
        }
        return result
    }

    fun exportGpx(routeName: String, waypoints: List<Waypoint>): String {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<gpx version="1.1" creator="Simulation" xmlns="http://www.topografix.com/GPX/1/1">""")
        sb.appendLine("""  <metadata><name>${escapeXml(routeName)}</name><time>${isoFmt.format(Date())}</time></metadata>""")
        sb.appendLine("""  <trk>""")
        sb.appendLine("""    <name>${escapeXml(routeName)}</name>""")
        sb.appendLine("""    <trkseg>""")
        waypoints.forEach { wp ->
            sb.appendLine(
                String.format(
                    Locale.US,
                    """      <trkpt lat="%.6f" lon="%.6f"><ele>%.1f</ele><name>%s</name></trkpt>""",
                    wp.wgsLat, wp.wgsLng, wp.altitudeMeters, escapeXml(wp.name)
                )
            )
        }
        sb.appendLine("""    </trkseg>""")
        sb.appendLine("""  </trk>""")
        sb.appendLine("""</gpx>""")
        return sb.toString()
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
