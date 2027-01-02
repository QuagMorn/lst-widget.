package app.lstwidget

import android.content.Context

class Palette(val c: Int, val sun: Int, val earth: Int, val darkText: Boolean = false)

object Themes {
    val order = listOf("auto", "adaptif", "white", "red", "cyan")

    fun palette(mode: String): Palette = when (mode) {
        "red" -> Palette(0xFFFF3B30.toInt(), 0xFFFF3B30.toInt(), 0xFFFF3B30.toInt())     // night vision
        "dark" -> Palette(0xFF15171A.toInt(), 0xFFC98A00.toInt(), 0xFF0F5FC2.toInt(), true)   // teks gelap untuk wallpaper terang
        "cyan" -> Palette(0xFF00A8B5.toInt(), 0xFF00A8B5.toInt(), 0xFF00A8B5.toInt())
        else -> Palette(0xFFFFFFFF.toInt(), 0xFFF6C744.toInt(), 0xFF4DA3FF.toInt())
    }

    fun withAlpha(color: Int, a: Float): Int = (color and 0x00FFFFFF) or ((a * 255).toInt() shl 24)
}

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("lst", Context.MODE_PRIVATE)

    fun lon(c: Context): Double = sp(c).getString("lon", null)?.toDoubleOrNull() ?: 107.22
    fun lat(c: Context): Double = sp(c).getString("lat", null)?.toDoubleOrNull() ?: -6.83
    fun name(c: Context): String = sp(c).getString("name", null) ?: "CIANJUR"
    fun mode(c: Context): String = sp(c).getString("mode", null) ?: "auto"

    fun save(c: Context, lon: Double, lat: Double, name: String) {
        sp(c).edit().putString("lon", lon.toString()).putString("lat", lat.toString())
            .putString("name", name.uppercase().ifBlank { "LOKASI" }).apply()
    }

    fun setMode(c: Context, mode: String) {
        sp(c).edit().putString("mode", mode).apply()
    }

    fun cycleMode(c: Context) {
        val i = Themes.order.indexOf(mode(c))
        setMode(c, Themes.order[(i + 1) % Themes.order.size])
    }
}
