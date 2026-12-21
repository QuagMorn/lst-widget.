package app.lstwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.cos

/** Ikon fase bulan: bagian terang digambar sesuai fase (0 = baru, 0.5 = purnama). */
object MoonIcon {
    /**
     * @param ph fase 0..1 (0..0.5 menuju purnama, 0.5..1 menyusut)
     * @param litRight true jika sisi terang ada di kanan (belahan bumi utara untuk bulan membesar)
     */
    fun draw(ph: Double, litRight: Boolean, p: Palette): Bitmap {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        if (!litRight) {
            cv.scale(-1f, 1f, size / 2f, size / 2f)     // cerminkan: sisi terang di kiri
        }
        val c = size / 2f
        val r = size / 2f - 5f
        val t = cos(2 * Math.PI * ph)                  // 1 = baru, -1 = purnama

        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Themes.withAlpha(p.c, 0.22f)
        }
        cv.drawCircle(c, c, r, dark)

        val lit = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (p.c == 0xFFFFFFFF.toInt()) 0xFFF2EFE4.toInt() else p.c
        }
        val rx = maxOf(abs(t).toFloat() * r, 0.01f)
        val path = Path()
        path.moveTo(c, c - r)
        path.arcTo(RectF(c - r, c - r, c + r, c + r), -90f, 180f)          // tepi kanan, atas ke bawah
        val term = RectF(c - rx, c - r, c + rx, c + r)
        if (t > 0) path.arcTo(term, 90f, -180f) else path.arcTo(term, 90f, 180f)   // terminator
        path.close()
        cv.drawPath(path, lit)

        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Themes.withAlpha(p.c, 0.7f)
        }
        cv.drawCircle(c, c, r, rim)
        return bmp
    }
}
