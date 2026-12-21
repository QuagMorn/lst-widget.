package app.lstwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import kotlin.math.cos
import kotlin.math.sin

/** Diagram mini orbit Bumi (tampak dari kutub utara ekliptika, berlawanan arah jarum jam). */
object Orbit {
    fun draw(earthLonRad: Double, p: Palette): Bitmap {
        val size = 240
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        cv.scale(size / 116f, size / 116f)       // ruang gambar 100 unit + margin 8 di tiap sisi
        cv.translate(8f, 8f)

        val ringHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.6f
            color = 0x70000000
        }
        cv.drawCircle(50f, 50f, 40f, ringHalo)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            color = Themes.withAlpha(p.c, 0.75f)
        }
        cv.drawCircle(50f, 50f, 40f, ring)

        // label bulan: ada halo gelap tipis supaya terbaca di atas wallpaper ramai
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            color = 0xB0000000.toInt()
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Themes.withAlpha(p.c, 0.9f)
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        for ((label, x, y) in listOf(
            Triple("Dec", 50f, 31f), Triple("Mar", 27f, 54f), Triple("Sep", 73f, 54f), Triple("Jun", 50f, 77f)
        )) {
            cv.drawText(label, x, y, halo)
            cv.drawText(label, x, y, tp)
        }

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        fill.color = p.sun
        cv.drawCircle(50f, 50f, 7f, fill)

        val cx = cos(earthLonRad).toFloat()
        val sy = (-sin(earthLonRad)).toFloat()

        val ray = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            strokeCap = Paint.Cap.ROUND
            color = Themes.withAlpha(p.c, 0.65f)
            pathEffect = DashPathEffect(floatArrayOf(2.5f, 3f), 0f)
        }
        cv.drawLine(50f + 46f * cx, 50f + 46f * sy, 50f + 54f * cx, 50f + 54f * sy, ray)

        fill.color = p.earth
        cv.drawCircle(50f + 40f * cx, 50f + 40f * sy, 5.5f, fill)
        return bmp
    }
}
