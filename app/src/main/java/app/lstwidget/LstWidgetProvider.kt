package app.lstwidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

class LstWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.full(context)
        ServiceStarter.start(context)
    }

    override fun onEnabled(context: Context) {
        ServiceStarter.start(context)
    }

    override fun onDisabled(context: Context) {
        context.stopService(Intent(context, TickService::class.java))
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        WidgetUpdater.full(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == WidgetUpdater.ACTION_TOGGLE) {
            Prefs.cycleMode(context)
            WidgetUpdater.full(context)
        } else if (intent.action == WidgetUpdater.ACTION_RESTART) {
            ServiceStarter.start(context)
            WidgetUpdater.full(context)
            android.widget.Toast.makeText(context, "Detik dijalankan ulang", android.widget.Toast.LENGTH_SHORT).show()
        } else {
            super.onReceive(context, intent)
        }
    }
}
