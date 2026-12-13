package com.surveyx.gnss3.survey.geo

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt

/** An ellipsoid: semi-major axis (m) and flattening. */
data class Ellipsoid(val a: Double, val f: Double) {
    val e2 get() = f * (2 - f)
    companion object {
        val WGS84 = Ellipsoid(6378137.0, 1 / 298.257223563)
        val GRS80 = Ellipsoid(6378137.0, 1 / 298.257222101)
    }
}

/** Latitude and longitude in degrees, with an optional ellipsoidal height in metres. */
data class LatLon(val lat: Double, val lon: Double, val h: Double? = null)

/** A grid position: easting and northing in metres. */
data class Grid(val e: Double, val n: Double)

internal fun rad(d: Double) = d * Math.PI / 180
internal fun deg(r: Double) = r * 180 / Math.PI
/** Longitude difference in degrees, wrapped to −180…180. */
internal fun lonDiff(lon: Double, lon0: Double): Double = ((lon - lon0 + 540) % 360 + 360) % 360 - 180
private fun atanh(x: Double) = 0.5 * ln((1 + x) / (1 - x))

/**
 * Transverse Mercator by Krüger's series in n (third order): within about a millimetre over 3,000 km
 * from the central meridian, so far better than the series the 2.x app used outside a UTM zone.
 * [maxLonDiff] guards against a position far from the central meridian.
 */
class TransverseMercator(
    val lon0: Double,
    val lat0: Double = 0.0,
    val k0: Double,
    val falseE: Double,
    val falseN: Double,
    val ellipsoid: Ellipsoid = Ellipsoid.WGS84,
    val maxLonDiff: Double = 15.0,
) {
    init {
        require(lon0.isFinite() && lat0.isFinite() && k0.isFinite() && falseE.isFinite() && falseN.isFinite() && k0 > 0 && abs(lat0) < 90) {
            "Invalid projection settings"
        }
    }

    private val n = ellipsoid.f / (2 - ellipsoid.f)
    private val bigA = ellipsoid.a / (1 + n) * (1 + n * n / 4 + n * n * n * n / 64)
    private val alpha = doubleArrayOf(n / 2 - 2 * n * n / 3 + 5 * n * n * n / 16, 13 * n * n / 48 - 3 * n * n * n / 5, 61 * n * n * n / 240)
    private val beta = doubleArrayOf(n / 2 - 2 * n * n / 3 + 37 * n * n * n / 96, n * n / 48 + n * n * n / 15, 17 * n * n * n / 480)
    private val delta = doubleArrayOf(2 * n - 2 * n * n / 3 - 2 * n * n * n, 7 * n * n / 3 - 8 * n * n * n / 5, 56 * n * n * n / 15)
    private val c = 2 * sqrt(n) / (1 + n)
    /** The unscaled northing of the origin latitude on the central meridian. */
    private val y0 = raw(lat0, 0.0).second

    /** x and y before the scale factor and false origin, for latitude [lat] and longitude difference [dl] (degrees). */
    private fun raw(lat: Double, dl: Double): Pair<Double, Double> {
        val p = rad(lat)
        val t = sinh(atanh(sin(p)) - c * atanh(c * sin(p)))
        val l = rad(dl)
        val xi = atan2(t, cos(l))
        val eta = atanh(sin(l) / sqrt(1 + t * t))
        var x = eta
        var y = xi
        for (j in 1..3) {
            x += alpha[j - 1] * cos(2 * j * xi) * sinh(2 * j * eta)
            y += alpha[j - 1] * sin(2 * j * xi) * cosh(2 * j * eta)
        }
        return bigA * x to bigA * y
    }

    fun forward(lat: Double, lon: Double): Grid {
        require(lat.isFinite() && lon.isFinite() && abs(lat) <= 89.0) { "Invalid projection settings" }
        val dl = lonDiff(lon, lon0)
        require(abs(dl) <= maxLonDiff) { "Position too far from the central meridian" }
        val (x, y) = raw(lat, dl)
        return Grid(falseE + k0 * x, falseN + k0 * (y - y0))
    }

    fun inverse(e: Double, n: Double): LatLon {
        val xi = ((n - falseN) / k0 + y0) / bigA
        val eta = (e - falseE) / k0 / bigA
        var xp = xi
        var ep = eta
        for (j in 1..3) {
            xp -= beta[j - 1] * sin(2 * j * xi) * cosh(2 * j * eta)
            ep -= beta[j - 1] * cos(2 * j * xi) * sinh(2 * j * eta)
        }
        val chi = asin(sin(xp) / cosh(ep))
        var phi = chi
        for (j in 1..3) phi += delta[j - 1] * sin(2 * j * chi)
        val lon = lon0 + deg(atan(sinh(ep) / cos(xp)))
        return LatLon(deg(phi), ((lon + 540) % 360 + 360) % 360 - 180)
    }
}
