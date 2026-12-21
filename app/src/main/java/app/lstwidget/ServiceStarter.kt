package app.lstwidget

import android.content.Context
import android.content.Intent

object ServiceStarter {
    /** Aman dipanggil dari mana saja: kalau sistem menolak start dari background, diabaikan. */
    fun start(ctx: Context) {
        try {
            ctx.startForegroundService(Intent(ctx, TickService::class.java))
        } catch (_: Exception) {
            // Android menolak start foreground service dari background; widget tetap jalan per menit.
        }
    }
}
