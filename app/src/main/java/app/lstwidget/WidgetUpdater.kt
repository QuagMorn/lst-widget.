package app.lstwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

object WidgetUpdater {
    const val ACTION_TOGGLE = "app.lstwidget.TOGGLE_COLOR"
    const val ACTION_RESTART = "app.lstwidget.RESTART_TICK"

    // cache bitmap: orbit diperbarui tiap 30 menit, ikon bulan hanya saat fase/warna berubah
    @Volatile
    private var lightLayout = false

    private var orbitKey = ""
    private var orbitBmp: android.graphics.Bitmap? = null
    private var moonKey = ""
    private var moonBmp: android.graphics.Bitmap? = null

    private fun orbitFor(jd: Double, mode: String, pal: Palette): android.graphics.Bitmap {
        val key = mode + "|" + (jd * 48.0).toLong()       // 1/48 hari = 30 menit
        val c = orbitBmp
        if (c != null && key == orbitKey) return c
        return Orbit.draw(jd, pal).also { orbitBmp = it; orbitKey = key }
    }

    private fun moonFor(ph: Double, litRight: Boolean, mode: String, pal: Palette): android.graphics.Bitmap {
        val key = mode + "|" + litRight + "|" + Math.round(ph * 200.0)
        val c = moonBmp
        if (c != null && key == moonKey) return c
        return MoonIcon.draw(ph, litRight, pal).also { moonBmp = it; moonKey = key }
    }

    @Volatile
    private var lastMinute = -1L

    private fun ids(ctx: Context, m: AppWidgetManager): IntArray =
        m.getAppWidgetIds(ComponentName(ctx, LstWidgetProvider::class.java))

    fun hasWidgets(ctx: Context): Boolean = ids(ctx, AppWidgetManager.getInstance(ctx)).isNotEmpty()

    private fun applyTime(rv: RemoteViews, lstH: Double, gmstH: Double) {
        val l = Astro.hms(lstH)
        val g = Astro.hms(gmstH)
        rv.setTextViewText(R.id.lstHM, l.first + ":" + l.second)
        rv.setTextViewText(R.id.lstS, ":" + l.third)
        rv.setTextViewText(R.id.gmst, "GMST: " + g.first + ":" + g.second + ":" + g.third)
    }

    /** Update lengkap (sekali per menit, saat ganti warna/ukuran/lokasi). */
    fun full(ctx: Context) {
        val m = AppWidgetManager.getInstance(ctx)
        val all = ids(ctx, m)
        if (all.isEmpty()) return

        val now = System.currentTimeMillis()
        lastMinute = now / 60000
        val lon = Prefs.lon(ctx)
        val lat = Prefs.lat(ctx)
        // auto: putih siang hari, merah saat langit benar-benar gelap (Matahari < -18 derajat)
        val mode = Prefs.mode(ctx).let {
            when (it) {
                "auto" -> if (Astro.sunAltitudeDeg(now, lat, lon) < -18.0) "red" else "white"
                "adaptif" -> if (WallpaperTone.isLight(ctx)) "dark" else "white"
                else -> it
            }
        }
        val pal = Themes.palette(mode)
        lightLayout = pal.darkText
        val jd = Astro.julianDate(now)
        val gmst = Astro.gmstHours(jd)
        val lst = Astro.lstHours(gmst, lon)
        val slow = Astro.slow(now, lat, lon)
        val bmp = orbitFor(jd, mode, pal)
        val waxing = slow.moonPh < 0.5
        val moonBmp = moonFor(slow.moonPh, waxing != (lat < 0), mode, pal)   // belahan selatan: sisi terang terbalik

        for (id in all) {
            val opt = m.getAppWidgetOptions(id)
            var w = opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            var h = opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            if (w <= 0) w = 360
            if (h <= 0) h = 180
            val s = minOf(w / 360f, h / 180f).coerceIn(0.5f, 2.2f)
            val compact = w.toFloat() / h > 3f       // widget 4x1: ringkas

            val rv = RemoteViews(ctx.packageName, if (pal.darkText) R.layout.widget_lst_light else R.layout.widget_lst)
            applyTime(rv, lst, gmst)

            fun size(viewId: Int, dp: Float) = rv.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_DIP, dp)
            fun color(viewId: Int, a: Float) = rv.setTextColor(viewId, Themes.withAlpha(pal.c, a))
            fun vis(viewId: Int, show: Boolean) = rv.setViewVisibility(viewId, if (show) View.VISIBLE else View.GONE)

            rv.setTextViewText(R.id.label, "LST (" + Prefs.name(ctx) + ")")
            rv.setTextViewText(R.id.season, "Best at 21:00")
            rv.setTextViewText(R.id.objs, slow.objs)
            rv.setTextViewText(R.id.sunl, slow.sunl)
            rv.setTextViewText(R.id.stars, slow.stars)
            rv.setTextViewText(R.id.sun, slow.sun)
            rv.setTextViewText(R.id.dark, slow.dark)
            rv.setTextViewText(R.id.moon, slow.moon)
            rv.setImageViewBitmap(R.id.orbit, bmp)
            rv.setImageViewBitmap(R.id.moonIcon, moonBmp)
            if (Build.VERSION.SDK_INT >= 31) {
                rv.setViewLayoutWidth(R.id.moonIcon, 12f * s, TypedValue.COMPLEX_UNIT_DIP)
                rv.setViewLayoutHeight(R.id.moonIcon, 12f * s, TypedValue.COMPLEX_UNIT_DIP)
            }

            val clock = if (compact) minOf(0.56f * h, 0.15f * w) else minOf(0.34f * h, 0.16f * w)
            size(R.id.lstHM, clock)
            size(R.id.lstS, clock * 0.4f)
            size(R.id.label, 8.3f * s)
            size(R.id.gmst, 10f * s)
            size(R.id.season, 10.4f * s)
            size(R.id.objs, 8.1f * s)
            size(R.id.sunl, 8.1f * s)
            size(R.id.stars, 8f * s)
            for (v in intArrayOf(R.id.sun, R.id.dark, R.id.moon)) size(v, 8.6f * s)

            color(R.id.label, 0.65f)
            color(R.id.lstHM, 1f)
            color(R.id.lstS, 0.8f)
            color(R.id.gmst, 0.62f)
            color(R.id.season, 1f)
            color(R.id.objs, 0.68f)
            color(R.id.sunl, 0.68f)
            color(R.id.stars, 0.7f)
            for (v in intArrayOf(R.id.sun, R.id.dark, R.id.moon)) color(v, 0.72f)

            vis(R.id.extra, !compact)
            vis(R.id.objs, !compact)
            vis(R.id.sunl, !compact)
            vis(R.id.gmst, !compact)
            vis(R.id.stars, !compact)
            vis(R.id.season, !compact)

            val orbitDp = if (compact) 0.7f * h else minOf(0.52f * h, 0.27f * w)
            if (Build.VERSION.SDK_INT >= 31) {
                rv.setViewLayoutWidth(R.id.orbit, orbitDp, TypedValue.COMPLEX_UNIT_DIP)
                rv.setViewLayoutHeight(R.id.orbit, orbitDp, TypedValue.COMPLEX_UNIT_DIP)
            }

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            // tap widget = ganti warna: auto -> putih -> merah -> cyan
            rv.setOnClickPendingIntent(
                R.id.root,
                PendingIntent.getBroadcast(ctx, 0, Intent(ctx, LstWidgetProvider::class.java).setAction(ACTION_TOGGLE), flags)
            )
            // tap area jam = jalankan ulang service detik (tap dari user boleh memulai foreground service)
            rv.setOnClickPendingIntent(
                R.id.left,
                PendingIntent.getBroadcast(ctx, 1, Intent(ctx, LstWidgetProvider::class.java).setAction(ACTION_RESTART), flags)
            )
            // tap baris bawah = buka app pengaturan
            rv.setOnClickPendingIntent(
                R.id.extra,
                PendingIntent.getActivity(ctx, 2, Intent(ctx, MainActivity::class.java), flags)
            )

            m.updateAppWidget(id, rv)
        }
    }

    /** Dipanggil tiap detik oleh TickService: hanya teks jam yang dikirim (ringan). */
    fun tick(ctx: Context) {
        val now = System.currentTimeMillis()
        if (now / 60000 != lastMinute) {
            full(ctx)
            return
        }
        val m = AppWidgetManager.getInstance(ctx)
        val all = ids(ctx, m)
        if (all.isEmpty()) return
        val jd = Astro.julianDate(now)
        val gmst = Astro.gmstHours(jd)
        val lst = Astro.lstHours(gmst, Prefs.lon(ctx))
        val rv = RemoteViews(ctx.packageName, if (lightLayout) R.layout.widget_lst_light else R.layout.widget_lst)
        applyTime(rv, lst, gmst)
        m.partiallyUpdateAppWidget(all, rv)
    }
}
