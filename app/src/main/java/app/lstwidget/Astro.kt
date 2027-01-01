package app.lstwidget

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** Semua perhitungan astronomi, 100% offline. Port dari versi HTML. */
object Astro {
    private const val RAD = Math.PI / 180.0

    fun mod(a: Double, n: Double): Double = ((a % n) + n) % n
    fun p2(n: Int): String = if (n < 10) "0$n" else "$n"
    fun julianDate(ms: Long): Double = ms / 86400000.0 + 2440587.5

    /** GMST (jam), rumus IAU 1982 / Meeus 12.4 */
    fun gmstHours(jd: Double): Double {
        val d = jd - 2451545.0
        val t = d / 36525.0
        val deg = 280.46061837 + 360.98564736629 * d + 0.000387933 * t * t - (t * t * t) / 38710000.0
        return mod(deg, 360.0) / 15.0
    }

    fun lstHours(gmst: Double, lonDeg: Double): Double = mod(gmst + lonDeg / 15.0, 24.0)

    fun hms(h: Double): Triple<String, String, String> {
        val t = minOf(Math.floor(mod(h, 24.0) * 3600.0).toInt(), 86399)
        return Triple(p2(t / 3600), p2(t / 60 % 60), p2(t % 60))
    }

    class SunPos(val L: Double, val lam: Double, val ra: Double, val dec: Double, val r: Double)

    fun sunPos(jd: Double): SunPos {
        val d = jd - 2451545.0
        val L = mod(280.460 + 0.9856474 * d, 360.0)
        val g = mod(357.528 + 0.9856003 * d, 360.0) * RAD
        val lam = mod(L + 1.915 * sin(g) + 0.020 * sin(2 * g), 360.0)
        val eps = (23.4393 - 3.563e-7 * d) * RAD
        val ra = mod(atan2(cos(eps) * sin(lam * RAD), cos(lam * RAD)) / RAD, 360.0)
        val dec = asin(sin(eps) * sin(lam * RAD))
        val r = 1.00014 - 0.01671 * cos(g) - 0.00014 * cos(2 * g)
        return SunPos(L, lam, ra, dec, r)
    }

    /** Tinggi Matahari (derajat) di atas horizon pada saat [now]. */
    fun sunAltitudeDeg(now: Long, lat: Double, lon: Double): Double {
        val jd = julianDate(now)
        val sp = sunPos(jd)
        val lst = lstHours(gmstHours(jd), lon)
        val h = (lst * 15.0 - sp.ra) * RAD
        return asin(sin(lat * RAD) * sin(sp.dec) + cos(lat * RAD) * cos(sp.dec) * cos(h)) / RAD
    }

    class SunEvents(val sunrise: Long?, val sunset: Long?, val dusk: Long?, val dawn: Long?)

    /** Sunrise, sunset & twilight astronomis (matahari -18 derajat). Akurasi ~1-2 menit. */
    fun sunEvents(now: Long, lat: Double, lon: Double): SunEvents {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val day0 = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli().toDouble()
        val sp = sunPos(julianDate((day0 + (720 - 4 * lon) * 60000.0).toLong()))
        val eotMin = (mod(sp.L - sp.ra + 180.0, 360.0) - 180.0) * 4.0
        val noon = day0 + (720 - 4 * lon - eotMin) * 60000.0
        fun ev(alt: Double): Pair<Long, Long>? {
            val c = (sin(alt * RAD) - sin(lat * RAD) * sin(sp.dec)) / (cos(lat * RAD) * cos(sp.dec))
            if (c < -1.0 || c > 1.0) return null
            val h = acos(c) / RAD * 4.0 * 60000.0
            return Pair((noon - h).toLong(), (noon + h).toLong())
        }
        val a = ev(-0.833)
        val b = ev(-18.0)
        return SunEvents(a?.first, a?.second, b?.second, b?.first)
    }

    fun hm(ms: Long?): String {
        if (ms == null) return "--:--"
        val z = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
        return p2(z.hour) + ":" + p2(z.minute)
    }

    class MoonPos(val lam: Double, val ra: Double, val dec: Double, val par: Double)

    /**
     * Posisi Bulan, rumus presisi rendah Astronomical Almanac (akurasi ~0,3 derajat).
     * lam = bujur ekliptika, ra/dec dalam derajat, par = paralaks horizontal (derajat).
     */
    fun moonPos(jd: Double): MoonPos {
        val t = (jd - 2451545.0) / 36525.0
        fun s(a: Double) = sin(a * RAD)
        fun c(a: Double) = cos(a * RAD)
        val lam = mod(
            218.32 + 481267.881 * t + 6.29 * s(135.0 + 477198.87 * t) - 1.27 * s(259.3 - 413335.36 * t) +
                0.66 * s(235.7 + 890534.22 * t) + 0.21 * s(269.9 + 954397.74 * t) -
                0.19 * s(357.5 + 35999.05 * t) - 0.11 * s(186.5 + 966404.03 * t), 360.0
        )
        val beta = 5.13 * s(93.3 + 483202.02 * t) + 0.28 * s(228.2 + 960400.89 * t) -
            0.28 * s(318.3 + 6003.15 * t) - 0.17 * s(217.6 - 407332.21 * t)
        val par = 0.9508 + 0.0518 * c(135.0 + 477198.87 * t) + 0.0095 * c(259.3 - 413335.36 * t) +
            0.0078 * c(235.7 + 890534.22 * t) + 0.0028 * c(269.9 + 954397.74 * t)
        val eps = (23.4393 - 0.0130042 * t) * RAD
        val l = lam * RAD
        val b = beta * RAD
        val x = cos(b) * cos(l)
        val y = cos(b) * sin(l) * cos(eps) - sin(b) * sin(eps)
        val z = cos(b) * sin(l) * sin(eps) + sin(b) * cos(eps)
        return MoonPos(lam, mod(atan2(y, x) / RAD, 360.0), asin(z) / RAD, par)
    }

    /** Fase bulan 0..1 dari elongasi Bulan-Matahari (0 = baru, 0.5 = purnama). */
    fun moonPhase(jd: Double): Double = mod(moonPos(jd).lam - sunPos(jd).lam, 360.0) / 360.0

    private fun moonAltExcess(jd: Double, lat: Double, lon: Double): Double {
        val m = moonPos(jd)
        val lst = lstHours(gmstHours(jd), lon)
        val h = (lst * 15.0 - m.ra) * RAD
        val alt = asin(sin(lat * RAD) * sin(m.dec * RAD) + cos(lat * RAD) * cos(m.dec * RAD) * cos(h)) / RAD
        return alt - (0.7275 * m.par - 0.5667)          // tinggi standar terbit/terbenam Bulan
    }

    /** Moonrise dan moonset berikutnya dalam 26 jam ke depan; tanda + berarti besok. */
    fun moonRiseSet(now: Long, lat: Double, lon: Double): String {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        fun fmt(ms: Long?): String {
            if (ms == null) return "--:--"
            val day = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
            return hm(ms) + (if (day.isAfter(today)) "+" else "")
        }
        val stepMs = 600000L
        var riseT: Long? = null
        var setT: Long? = null
        var prevT = now
        var prev = moonAltExcess(julianDate(prevT), lat, lon)
        for (k in 1..156) {
            val t = now + k * stepMs
            val v = moonAltExcess(julianDate(t), lat, lon)
            val frac = if (v != prev) -prev / (v - prev) else 0.0
            val cross = prevT + (frac * stepMs).toLong()
            if (riseT == null && prev < 0 && v >= 0) riseT = cross
            if (setT == null && prev >= 0 && v < 0) setT = cross
            if (riseT != null && setT != null) break
            prevT = t
            prev = v
        }
        return "rise " + fmt(riseT) + " set " + fmt(setT)
    }

    private val CONS = arrayOf(
        29.1 to "Aries", 53.5 to "Taurus", 90.4 to "Gemini", 118.2 to "Cancer", 138.2 to "Leo",
        174.0 to "Virgo", 218.0 to "Libra", 241.1 to "Scorpius", 247.7 to "Ophiuchus",
        266.3 to "Sagittarius", 299.7 to "Capricornus", 327.5 to "Aquarius", 351.6 to "Pisces"
    )

    fun sunConstellation(lam: Double): String {
        var n = "Pisces"
        for ((s, name) in CONS) if (lam >= s) n = name
        return n
    }

    // Rasi IAU: nama, RA tengah (jam), Dec tengah (derajat) - pendekatan dari tabel batas IAU
    private val IAU = arrayOf(
        Triple("Andromeda", 1.0, 38.0), Triple("Aquarius", 22.3, -10.0), Triple("Aquila", 19.7, 3.0),
        Triple("Aries", 2.6, 20.0), Triple("Auriga", 5.9, 42.0), Triple("Bootes", 14.7, 31.0),
        Triple("Cancer", 8.6, 20.0), Triple("Canis Major", 6.8, -22.0), Triple("Canis Minor", 7.6, 6.0),
        Triple("Capricornus", 21.0, -18.0), Triple("Carina", 8.7, -63.0), Triple("Centaurus", 13.0, -47.0),
        Triple("Cetus", 1.4, -8.0), Triple("Corona Borealis", 15.9, 32.0), Triple("Corvus", 12.4, -18.0),
        Triple("Crux", 12.4, -60.0), Triple("Cygnus", 20.6, 42.0), Triple("Delphinus", 20.7, 14.0),
        Triple("Eridanus", 3.3, -25.0), Triple("Gemini", 7.1, 23.0), Triple("Grus", 22.5, -46.0),
        Triple("Hercules", 17.4, 27.0), Triple("Hydra", 10.5, -14.0), Triple("Leo", 10.7, 13.0),
        Triple("Lepus", 5.5, -19.0), Triple("Libra", 15.2, -15.0), Triple("Lupus", 15.2, -42.0),
        Triple("Lyra", 18.9, 36.0), Triple("Monoceros", 7.0, -3.0), Triple("Ophiuchus", 17.4, -8.0),
        Triple("Orion", 5.6, 5.0), Triple("Pegasus", 22.7, 17.0), Triple("Perseus", 3.1, 45.0),
        Triple("Phoenix", 0.9, -48.0), Triple("Pisces", 0.5, 14.0), Triple("Puppis", 7.7, -31.0),
        Triple("Sagittarius", 19.0, -29.0), Triple("Scorpius", 16.9, -27.0), Triple("Taurus", 4.6, 15.0),
        Triple("Triangulum", 2.1, 33.0), Triple("Vela", 9.5, -47.0), Triple("Virgo", 13.2, -4.0)
    )

    /** Rasi yang paling pas dilihat pukul 21:00 waktu lokal (RA dekat meridian). */
    fun bestAt21(now: Long, lat: Double, lon: Double): String {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val ms21 = date.atTime(21, 0).atZone(zone).toInstant().toEpochMilli()
        val raM = lstHours(gmstHours(julianDate(ms21)), lon)
        val cand = IAU.filter { abs(it.third - lat) <= 60.0 }
            .map { it.first to abs(mod(it.second - raM + 12.0, 24.0) - 12.0) }
            .sortedBy { it.second }
        val names = ArrayList<String>()
        for (c in cand) {
            if (c.second > 1.6 || names.size == 3) break
            if ((names + c.first).joinToString(" · ").length > 26) break
            names.add(c.first)
        }
        return if (names.isEmpty()) "--" else names.joinToString(" · ")
    }

    private class Star(val name: String, val raH: Double, val decDeg: Double)

    // Bintang favorit: nama, RA (jam), Dec (derajat)
    private val STARS = arrayOf(
        Star("Altair", 19.8464, 8.8683),
        Star("Fomalhaut", 22.9608, -29.6222)
    )

    /** Tinggi sekarang dan jam transit (melintasi meridian) berikutnya, waktu lokal. */
    fun starsInfo(now: Long, lat: Double, lon: Double): String {
        val lst = lstHours(gmstHours(julianDate(now)), lon)
        return STARS.joinToString("\n") { s ->
            val h = mod(lst - s.raH, 24.0) * 15.0 * RAD
            val alt = asin(
                sin(lat * RAD) * sin(s.decDeg * RAD) + cos(lat * RAD) * cos(s.decDeg * RAD) * cos(h)
            ) / RAD
            val dH = mod(s.raH - lst, 24.0) / 1.00273790935        // jam sideris -> jam matahari
            val t = now + (dH * 3600000.0).toLong()
            val a = Math.round(alt).toInt()
            s.name.padEnd(10) + (if (a >= 0) "+" else "") + a + "° | transit " + hm(t)
        }
    }

    private fun moonPercent(jd: Double): Int =
        Math.round((1 - cos(2 * Math.PI * moonPhase(jd))) / 2 * 100).toInt()

    class Slow(
        val sun: String, val dark: String, val moon: String,
        val objs: String, val sunl: String, val stars: String,
        val moonPh: Double
    )

    /** Info yang cukup di-update sekali per menit. */
    fun slow(now: Long, lat: Double, lon: Double): Slow {
        val jd = julianDate(now)
        val sp = sunPos(jd)
        val ev = sunEvents(now, lat, lon)
        val pct = moonPercent(jd)
        val moonLine = "Moon".padEnd(10) + "$pct%".padStart(4) + " | " + moonRiseSet(now, lat, lon)
        return Slow(
            sun = "SUN " + hm(ev.sunrise) + "–" + hm(ev.sunset),
            dark = "DARK " + hm(ev.dusk) + "–" + hm(ev.dawn),
            moon = "$pct%",
            moonPh = moonPhase(jd),
            objs = bestAt21(now, lat, lon),
            sunl = "Sun: " + sunConstellation(sp.lam) + " " + String.format(java.util.Locale.US, "%.2f", sp.r) + "AU",
            stars = starsInfo(now, lat, lon) + "\n" + moonLine
        )
    }
}
