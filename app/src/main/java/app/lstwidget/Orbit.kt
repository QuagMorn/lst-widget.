package app.lstwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.hypot
import kotlin.math.ln

/**
 * Diagram tata surya (tampak dari kutub utara ekliptika, planet bergerak berlawanan arah jarum jam).
 * Bentuk elips, orientasi, dan posisi planet hari ini dihitung dari elemen orbit asli.
 * Jarak digambar dengan skala logaritmik supaya Merkurius sampai Neptunus muat dalam satu gambar.
 */
object Orbit {
    // warna asli per planet (mode putih): Merkurius ... Neptunus
    private val COLORS = intArrayOf(
        0xFFB5B5B5.toInt(), 0xFFE8C27A.toInt(), 0xFF4DA3FF.toInt(), 0xFFE0603C.toInt(),
        0xFFD9A066.toInt(), 0xFFE4D191.toInt(), 0xFF7DE3E8.toInt(), 0xFF4B70DD.toInt()
    )
    private val RADII = floatArrayOf(2.0f, 2.4f, 3.1f, 2.4f, 4.0f, 3.6f, 3.0f, 3.0f)

    private const val R_MAX_UNITS = 46.0          // radius tepi Neptunus dalam ruang gambar 100 unit
    private const val R_SOFT = 0.3                // skala logaritmik: f(r) = K * ln(1 + r / R_SOFT)
    private val K = R_MAX_UNITS / ln(1 + 30.4 / R_SOFT)

    private fun map(x: Double, y: Double): Pair<Float, Float> {
        val r = hypot(x, y)
        val s = if (r > 0) K * ln(1 + r / R_SOFT) / r else 0.0
        return Pair((50 + x * s).toFloat(), (50 - y * s).toFloat())
    }

    fun draw(jd: Double, p: Palette): Bitmap {
        val size = 320
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        cv.scale(size / 104f, size / 104f)       // ruang gambar 100 unit + margin 2 di tiap sisi
        cv.translate(2f, 2f)

        val white = p.c == 0xFFFFFFFF.toInt() || p.darkText     // warna planet asli
        val edge = if (p.darkText) 0xFFFFFF else 0x000000      // tepi/halo: terang untuk teks gelap, gelap untuk teks terang
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        // 0) latar gelap semi-transparan supaya diagram terbaca di atas wallpaper ramai
        fill.color = 0x8C000000.toInt() or edge
        cv.drawCircle(50f, 50f, 50f, fill)

        // 1) orbit (elips asli): halo gelap lalu garis terang
        for ((i, pl) in Planets.ALL.withIndex()) {
            val pts = Planets.orbit(pl, jd, 180)
            val path = Path()
            for ((k, pt) in pts.withIndex()) {
                val m = map(pt.first, pt.second)
                if (k == 0) path.moveTo(m.first, m.second) else path.lineTo(m.first, m.second)
            }
            path.close()
            val earth = i == 2
            val w = if (earth) 1.6f else 1.1f
            line.color = 0x99000000.toInt() or edge
            line.strokeWidth = w + 1.4f
            cv.drawPath(path, line)
            line.color = Themes.withAlpha(p.c, if (earth) 1f else 0.7f)
            line.strokeWidth = w
            cv.drawPath(path, line)
        }

        // 2) Matahari
        fill.color = 0xB0000000.toInt() or edge
        cv.drawCircle(50f, 50f, 4.8f, fill)
        fill.color = p.sun
        cv.drawCircle(50f, 50f, 3.9f, fill)

        // 3) planet di posisi hari ini (Bumi digambar terakhir dan disorot)
        for (i in intArrayOf(0, 1, 3, 4, 5, 6, 7, 2)) {
            val pos = Planets.position(Planets.ALL[i], jd)
            val m = map(pos.first, pos.second)
            fill.color = 0xC0000000.toInt() or edge
            cv.drawCircle(m.first, m.second, RADII[i] + 0.9f, fill)          // tepi gelap
            fill.color = if (white) COLORS[i] else p.earth
            cv.drawCircle(m.first, m.second, RADII[i], fill)
            if (i == 2) {
                line.strokeWidth = 1.2f
                line.color = Themes.withAlpha(p.c, 1f)
                cv.drawCircle(m.first, m.second, RADII[i] + 2.6f, line)       // cincin sorot Bumi
            }
        }
        return bmp
    }
}
