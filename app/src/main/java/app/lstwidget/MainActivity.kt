package app.lstwidget

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Layar pengaturan: lokasi, warna, service, dan jalan pintas setelan baterai. */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(24))
        }

        fun label(t: String, size: Float = 14f) = TextView(this).apply {
            text = t
            textSize = size
            setPadding(0, dp(8), 0, dp(4))
        }

        fun field(h: String, value: String, numeric: Boolean) = EditText(this).apply {
            setHint(h)
            setText(value)
            setSingleLine()
            if (numeric) {
                inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            }
        }

        fun button(t: String, onClick: () -> Unit) = Button(this).apply {
            text = t
            isAllCaps = false
            setOnClickListener { onClick() }
        }

        col.addView(label("LST Widget", 24f))
        col.addView(label("Widget Local Sidereal Time. Tahan Home Screen, pilih Widget, lalu cari \"LST Widget\" (ukuran 4x2). Tap widget untuk ganti warna, tap jam untuk restart detik, tap baris bawah untuk buka app. Auto = putih siang, merah saat malam gelap (Matahari di bawah -18°). Adaptif = teks gelap di wallpaper terang, putih di wallpaper gelap.", 13f))

        col.addView(label("Bujur (Timur = +, Barat = -)"))
        val etLon = field("107.22", Prefs.lon(this).toString(), true)
        col.addView(etLon)

        col.addView(label("Lintang (Utara = +, Selatan = -)"))
        val etLat = field("-6.83", Prefs.lat(this).toString(), true)
        col.addView(etLat)

        col.addView(label("Nama lokasi (label widget)"))
        val etName = field("CIANJUR", Prefs.name(this), false)
        col.addView(etName)

        col.addView(button("Simpan lokasi") {
            val lon = etLon.text.toString().toDoubleOrNull()
            val lat = etLat.text.toString().toDoubleOrNull()
            if (lon == null || lat == null || lon < -180.0 || lon > 180.0 || lat < -90.0 || lat > 90.0) {
                Toast.makeText(this, "Angka bujur/lintang tidak valid", Toast.LENGTH_SHORT).show()
            } else {
                Prefs.save(this, lon, lat, etName.text.toString().trim())
                WidgetUpdater.full(this)
                Toast.makeText(this, "Tersimpan", Toast.LENGTH_SHORT).show()
            }
        })

        col.addView(label("Warna"))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((name, mode) in listOf("Auto" to "auto", "Adaptif" to "adaptif", "Putih" to "white", "Merah" to "red", "Cyan" to "cyan")) {
            row.addView(
                button(name) {
                    Prefs.setMode(this, mode)
                    WidgetUpdater.full(this)
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
        col.addView(row)

        col.addView(label("Supaya detik jalan terus (HyperOS)"))
        col.addView(label("1) Mulai service. 2) Baterai: Tanpa batasan. 3) Autostart: ON. 4) Kunci app di Recents (ikon gembok).", 13f))

        col.addView(button("Mulai / restart service detik") {
            ServiceStarter.start(this)
            Toast.makeText(this, "Service dijalankan", Toast.LENGTH_SHORT).show()
        })
        col.addView(button("Izinkan abaikan optimasi baterai") {
            try {
                startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
                )
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        })
        col.addView(button("Buka info aplikasi (Autostart, Baterai)") {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        })

        setContentView(ScrollView(this).apply { addView(col) })
    }
}
