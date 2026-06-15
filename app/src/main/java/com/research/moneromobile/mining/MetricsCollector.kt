package com.research.moneromobile.mining

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.research.moneromobile.data.MetricsSample
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Citeste o gama larga de senzori si indicatori ai dispozitivului si scrie
 * masuratorile intr-un fisier CSV, pentru analiza de cercetare.
 *
 * Pe langa baterie/temperatura, colecteaza: voltaj, stare incarcare, sanatate
 * baterie, memorie RAM, frecventa CPU, status termic al sistemului, starea
 * ecranului (util pentru a demonstra functionarea in fundal) si tipul de retea.
 */
class MetricsCollector(private val context: Context) {

    private val batteryManager =
        context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private val activityManager =
        context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val powerManager =
        context.getSystemService(Context.POWER_SERVICE) as PowerManager

    private var csvFile: File? = null

    fun startNewLog(): File {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "minerit_cercetare_$ts.csv")
        file.writeText(
            "timestamp_ms,timp_scurs_s,hashrate_hs,baterie_pct,temperatura_c,curent_uA," +
                "share_uri,fire,voltaj_mV,stare_incarcare,sanatate_baterie," +
                "ram_folosit_mb,ram_total_mb,cpu_freq_mhz,status_termic,ecran,retea\n"
        )
        csvFile = file
        return file
    }

    fun appendSample(s: MetricsSample) {
        val f = csvFile ?: return
        f.appendText(
            "${s.timestampMs},${s.elapsedSec},${s.hashrate},${s.batteryLevelPct}," +
                "${s.batteryTempCelsius},${s.batteryCurrentMicroA},${s.acceptedShares}," +
                "${s.threads},${s.batteryVoltageMv},${s.chargingState},${s.batteryHealth}," +
                "${s.ramUsedMb},${s.ramTotalMb},${s.cpuFreqMhz},${s.thermalStatus}," +
                "${if (s.screenOn) "pornit" else "oprit"},${s.network}\n"
        )
    }

    fun currentCsvPath(): String? = csvFile?.absolutePath

    // ---- Baterie (un singur intent sticky, mai multe campuri) ----

    data class BatteryInfo(
        val level: Int, val tempC: Float, val voltageMv: Int,
        val charging: String, val health: String
    )

    fun readBattery(): BatteryInfo {
        val i: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val tenths = i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltage = i?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val health = i?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        return BatteryInfo(
            level = level,
            tempC = tenths / 10.0f,
            voltageMv = voltage,
            charging = when (status) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "incarca"
                BatteryManager.BATTERY_STATUS_FULL -> "plin"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "descarca"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "neutru"
                else -> "necunoscut"
            },
            health = when (health) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "buna"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "supraincalzire"
                BatteryManager.BATTERY_HEALTH_DEAD -> "uzata"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "supratensiune"
                BatteryManager.BATTERY_HEALTH_COLD -> "rece"
                else -> "necunoscut"
            }
        )
    }

    fun batteryCurrentMicroA(): Long =
        batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)

    // ---- Memorie RAM ----

    data class RamInfo(val usedMb: Int, val totalMb: Int)

    fun readRam(): RamInfo {
        val mi = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(mi)
        val totalMb = (mi.totalMem / (1024 * 1024)).toInt()
        val availMb = (mi.availMem / (1024 * 1024)).toInt()
        return RamInfo(usedMb = totalMb - availMb, totalMb = totalMb)
    }

    // ---- Frecventa CPU (kHz -> MHz). Poate fi inaccesibila pe unele telefoane. ----

    fun cpuFreqMhz(): Int {
        return try {
            val f = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
            if (f.canRead()) (f.readText().trim().toLong() / 1000).toInt() else -1
        } catch (e: Exception) {
            -1
        }
    }

    // ---- Status termic al sistemului (API 29+) ----

    fun thermalStatus(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "indisponibil"
        return when (powerManager.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> "normal"
            PowerManager.THERMAL_STATUS_LIGHT -> "usor"
            PowerManager.THERMAL_STATUS_MODERATE -> "moderat"
            PowerManager.THERMAL_STATUS_SEVERE -> "sever"
            PowerManager.THERMAL_STATUS_CRITICAL -> "critic"
            PowerManager.THERMAL_STATUS_EMERGENCY -> "urgenta"
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "oprire"
            else -> "necunoscut"
        }
    }

    // ---- Ecran pornit/oprit: dovada ca mineritul merge in fundal ----

    fun isScreenOn(): Boolean = powerManager.isInteractive

    // ---- Tip retea ----

    fun networkType(): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return "fara"
        val caps = cm.getNetworkCapabilities(net) ?: return "fara"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobil"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            else -> "alta"
        }
    }
}
