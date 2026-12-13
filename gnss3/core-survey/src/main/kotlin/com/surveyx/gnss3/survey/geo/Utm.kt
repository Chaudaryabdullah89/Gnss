package com.surveyx.gnss3.survey.geo

import kotlin.math.abs
import kotlin.math.floor

/** UTM on WGS84: the zone for a position (with the Norway and Svalbard exceptions) and the projection. */
object Utm {
    fun zoneFor(lat: Double, lon: Double): Int {
        if (lat >= 56 && lat < 64 && lon >= 3 && lon < 12) return 32
        if (lat >= 72 && lat < 84 && lon >= 0 && lon < 42) return when {
            lon < 9 -> 31
            lon < 21 -> 33
            lon < 33 -> 35
            else -> 37
        }
        return (floor((lon + 180) / 6).toInt() + 1).coerceIn(1, 60)
    }

    fun centralMeridian(zone: Int) = (zone - 1) * 6.0 - 177

    fun projection(zone: Int, south: Boolean) = TransverseMercator(
        lon0 = centralMeridian(zone), k0 = 0.9996, falseE = 500000.0, falseN = if (south) 10_000_000.0 else 0.0, maxLonDiff = 6.0,
    )

    /** As the 2.x app: the zone and hemisphere must suit the position, within 6° of the central meridian. */
    fun forward(lat: Double, lon: Double, zone: Int, south: Boolean): Grid {
        require(lat.isFinite() && lon.isFinite() && lat >= -80 && lat <= 84 && lon >= -180 && lon <= 180 && zone in 1..60) {
            "Invalid UTM coordinates or outside UTM latitude range"
        }
        require(!((lat < 0 && !south) || (lat > 0 && south))) { "Hemisphere does not match fix" }
        require(abs(lonDiff(lon, centralMeridian(zone))) <= 6) { "Fix is too far outside selected UTM zone" }
        return projection(zone, south).forward(lat, lon)
    }

    fun inverse(e: Double, n: Double, zone: Int, south: Boolean): LatLon = projection(zone, south).inverse(e, n)
}
