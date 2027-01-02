package app.lstwidget

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Color
import android.os.Build

/** Perkiraan terang/gelapnya wallpaper dari WallpaperColors (ringan, tanpa izin tambahan). */
object WallpaperTone {
    /** true jika wallpaper terang (teks sebaiknya gelap). Gagal/kosong -> false (teks putih). */
    fun isLight(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 27) return false
        return try {
            val wc = WallpaperManager.getInstance(ctx).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                ?: return false
            var sum = Color.luminance(wc.primaryColor.toArgb()) * 0.6
            var w = 0.6
            wc.secondaryColor?.let { sum += Color.luminance(it.toArgb()) * 0.25; w += 0.25 }
            wc.tertiaryColor?.let { sum += Color.luminance(it.toArgb()) * 0.15; w += 0.15 }
            sum / w > 0.5
        } catch (_: Exception) {
            false
        }
    }
}
