package app.lstwidget

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Elemen Keplerian planet (NASA JPL "Approximate Positions of the Planets", Tabel 1, valid 1800-2050).
 * Urutan array: a, da, e, de, I, dI, L, dL, long.peri, d, long.node, d  (per abad dari J2000).
 */
object Planets {
    class Elem(val name: String, val v: DoubleArray)

    val ALL = arrayOf(
        Elem("Mercury", doubleArrayOf(0.38709927, 0.00000037, 0.20563593, 0.00001906, 7.00497902, -0.00594749, 252.25032350, 149472.67411175, 77.45779628, 0.16047689, 48.33076593, -0.12534081)),
        Elem("Venus", doubleArrayOf(0.72333566, 0.00000390, 0.00677672, -0.00004107, 3.39467605, -0.00078890, 181.97909950, 58517.81538729, 131.60246718, 0.00268329, 76.67984255, -0.27769418)),
        Elem("Earth", doubleArrayOf(1.00000261, 0.00000562, 0.01671123, -0.00004392, -0.00001531, -0.01294668, 100.46457166, 35999.37244981, 102.93768193, 0.32327364, 0.0, 0.0)),
        Elem("Mars", doubleArrayOf(1.52371034, 0.00001847, 0.09339410, 0.00007882, 1.84969142, -0.00813131, -4.55343205, 19140.30268499, -23.94362959, 0.44441088, 49.55953891, -0.29257343)),
        Elem("Jupiter", doubleArrayOf(5.20288700, -0.00011607, 0.04838624, -0.00013253, 1.30439695, -0.00183714, 34.39644051, 3034.74612775, 14.72847983, 0.21252668, 100.47390909, 0.20469106)),
        Elem("Saturn", doubleArrayOf(9.53667594, -0.00125060, 0.05386179, -0.00050991, 2.48599187, 0.00193609, 49.95424423, 1222.49362201, 92.59887831, -0.41897216, 113.66242448, -0.28867794)),
        Elem("Uranus", doubleArrayOf(19.18916464, -0.00196176, 0.04725744, -0.00004397, 0.77263783, -0.00242939, 313.23810451, 428.48202785, 170.95427630, 0.40805281, 74.01692503, 0.04240589)),
        Elem("Neptune", doubleArrayOf(30.06992276, 0.00026291, 0.00859048, 0.00005105, 1.77004347, 0.00035372, -55.12002969, 218.45945325, 44.96476227, -0.32241464, 131.78422574, -0.00508664))
    )

    private const val RAD = PI / 180.0

    /** Posisi (x, y) dalam AU pada bidang ekliptika J2000 untuk anomali eksentrik E. */
    private fun xy(v: DoubleArray, t: Double, bigE: Double): Pair<Double, Double> {
        val a = v[0] + v[1] * t
        val e = v[2] + v[3] * t
        val inc = (v[4] + v[5] * t) * RAD
        val w = v[8] + v[9] * t
        val node = (v[10] + v[11] * t)
        val om = (w - node) * RAD
        val n = node * RAD
        val xp = a * (cos(bigE) - e)
        val yp = a * sqrt(1 - e * e) * sin(bigE)
        val x = (cos(om) * cos(n) - sin(om) * sin(n) * cos(inc)) * xp +
            (-sin(om) * cos(n) - cos(om) * sin(n) * cos(inc)) * yp
        val y = (cos(om) * sin(n) + sin(om) * cos(n) * cos(inc)) * xp +
            (-sin(om) * sin(n) + cos(om) * cos(n) * cos(inc)) * yp
        return Pair(x, y)
    }

    /** Posisi planet pada Julian Date tertentu. */
    fun position(p: Elem, jd: Double): Pair<Double, Double> {
        val t = (jd - 2451545.0) / 36525.0
        val v = p.v
        val e = v[2] + v[3] * t
        var m = ((v[6] + v[7] * t) - (v[8] + v[9] * t)) * RAD
        m = Astro.mod(m + PI, 2 * PI) - PI
        var bigE = m + e * sin(m)
        for (i in 0 until 12) {
            bigE -= (bigE - e * sin(bigE) - m) / (1 - e * cos(bigE))
        }
        return xy(v, t, bigE)
    }

    /** Titik-titik elips orbit (bentuk dan orientasi asli). */
    fun orbit(p: Elem, jd: Double, n: Int): List<Pair<Double, Double>> {
        val t = (jd - 2451545.0) / 36525.0
        return List(n + 1) { k -> xy(p.v, t, 2 * PI * k / n) }
    }
}
