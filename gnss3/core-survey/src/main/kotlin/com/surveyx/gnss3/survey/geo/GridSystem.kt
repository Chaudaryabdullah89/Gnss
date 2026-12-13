package com.surveyx.gnss3.survey.geo

import org.locationtech.proj4j.CRSFactory
import org.locationtech.proj4j.CoordinateReferenceSystem
import org.locationtech.proj4j.CoordinateTransformFactory
import org.locationtech.proj4j.ProjCoordinate

/**
 * A coordinate system the surveyor works in. Positions come from the receiver as WGS84 latitude and
 * longitude; each system turns them into grid eastings and northings and back.
 */
sealed interface GridSystem {
    /** A short name for the status line and files, e.g. "UTM 43N" or "EPSG:24313". */
    val label: String
    fun toGrid(lat: Double, lon: Double): Grid
    fun toLatLon(e: Double, n: Double): LatLon

    data class Utm(val zone: Int, val south: Boolean) : GridSystem {
        init { require(zone in 1..60) { "UTM zone must be 1 to 60" } }
        override val label get() = "UTM $zone${if (south) "S" else "N"}"
        override fun toGrid(lat: Double, lon: Double) = com.surveyx.gnss3.survey.geo.Utm.forward(lat, lon, zone, south)
        override fun toLatLon(e: Double, n: Double) = com.surveyx.gnss3.survey.geo.Utm.inverse(e, n, zone, south)
    }

    /** A local Transverse Mercator on WGS84, as site grids often are. */
    data class CustomTm(val lon0: Double, val lat0: Double, val k0: Double, val falseE: Double, val falseN: Double) : GridSystem {
        private val tm = TransverseMercator(lon0, lat0, k0, falseE, falseN)
        override val label get() = "TM ${"%.4f".format(lon0)}°"
        override fun toGrid(lat: Double, lon: Double) = tm.forward(lat, lon)
        override fun toLatLon(e: Double, n: Double) = tm.inverse(e, n)
    }

    /**
     * A system from the EPSG list (national grids, older datums with their shift to WGS84). Uses the
     * PROJ definitions in proj4j; the datum shift is the list's 3- or 7-parameter one, good to about
     * a metre for most old datums, so calibrate on control for survey work.
     */
    data class Epsg(val code: Int) : GridSystem {
        @Transient private val crs: CoordinateReferenceSystem = factory.createFromName("EPSG:$code")
        @Transient private val toCrs = transforms.createTransform(wgs84, crs)
        @Transient private val fromCrs = transforms.createTransform(crs, wgs84)
        init { require(!crs.projection.isGeographic) { "EPSG:$code is latitude and longitude, not a grid" } }
        override val label get() = "EPSG:$code"
        override fun toGrid(lat: Double, lon: Double): Grid {
            val out = ProjCoordinate()
            synchronized(toCrs) { toCrs.transform(ProjCoordinate(lon, lat), out) }
            require(out.x.isFinite() && out.y.isFinite()) { "The position is outside EPSG:$code" }
            return Grid(out.x, out.y)
        }
        override fun toLatLon(e: Double, n: Double): LatLon {
            val out = ProjCoordinate()
            synchronized(fromCrs) { fromCrs.transform(ProjCoordinate(e, n), out) }
            return LatLon(out.y, out.x)
        }
        companion object {
            private val factory = CRSFactory()
            private val transforms = CoordinateTransformFactory()
            private val wgs84 = factory.createFromName("EPSG:4326")
        }
    }

    companion object {
        /** "UTM 43N", "UTM 12S", "EPSG:24313" or "TM:lon0,lat0,k0,fe,fn" back to a system. */
        fun parse(text: String): GridSystem {
            val s = text.trim()
            Regex("""(?i)^UTM\s*(\d{1,2})\s*([NS])$""").find(s)?.let { return Utm(it.groupValues[1].toInt(), it.groupValues[2].uppercase() == "S") }
            Regex("""(?i)^EPSG:(\d{4,6})$""").find(s)?.let { return Epsg(it.groupValues[1].toInt()) }
            Regex("""(?i)^TM:(.+)$""").find(s)?.let {
                val v = it.groupValues[1].split(',').map { x -> x.trim().toDouble() }
                require(v.size == 5) { "A TM system needs lon0, lat0, k0, false easting and false northing" }
                return CustomTm(v[0], v[1], v[2], v[3], v[4])
            }
            throw IllegalArgumentException("Unknown coordinate system: $text")
        }
        fun key(g: GridSystem): String = when (g) {
            is Utm -> g.label
            is Epsg -> g.label
            is CustomTm -> "TM:${g.lon0},${g.lat0},${g.k0},${g.falseE},${g.falseN}"
        }
    }
}
