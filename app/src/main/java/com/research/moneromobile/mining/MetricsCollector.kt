package com.research.moneromobile.mining

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.research.moneromobile.data.MetricsSample
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Citeste senzorii dispozitivului (baterie, temperatura, consum) si scrie
 * masuratorile intr-un fisier CSV care poate fi exportat pentru analiza de cercetare.
 *
 * Temperatura bateriei este folosita ca proxy termic, fiind cel mai fiabil senzor
 * accesibil fara permisiuni speciale pe majoritatea telefoanelor Android.
 */
class MetricsCollector(private val context: Context) {

    private val batteryManager =
        context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    private var csvFile: File? = null

    /** Creeaza un fisier CSV nou cu antet, intr-un director accesibil pentru export. */
    fun startNewLog(): File {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "minerit_cercetare_$ts.csv")
        file.writeText(
            "timestamp_ms,timp_scurs_s,hashrate_hs,baterie_pct," +
                "temperatura_c,curent_uA,share_uri,fire\n"
        )
        csvFile = file
        return file
    }

    fun appendSample(sample: MetricsSample) {
        val f = csvFile ?: return
        f.appendText(
            "${sample.timestampMs},${sample.elapsedSec},${sample.hashrate}," +
                "${sample.batteryLevelPct},${sample.batteryTempCelsius}," +
                "${sample.batteryCurrentMicroA},${sample.acceptedShares},${sample.threads}\n"
        )
    }

    fun currentCsvPath(): String? = csvFile?.absolutePath

    /** Nivelul bateriei in procente (0..100). */
    fun batteryLevel(): Int =
        batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

    /** Curentul instantaneu in microamperi (negativ = descarcare). */
    fun batteryCurrentMicroA(): Long =
        batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)

    /**
     * Temperatura bateriei in grade Celsius. Sistemul o raporteaza in zecimi de grad
     * prin difuziunea ACTION_BATTERY_CHANGED.
     */
    fun batteryTemperatureCelsius(): Float {
        val intent: Intent? = context.registerReceiver(
            null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return tenths / 10.0f
    }
}
