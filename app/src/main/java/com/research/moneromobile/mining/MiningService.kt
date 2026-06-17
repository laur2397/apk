package com.research.moneromobile.mining

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.research.moneromobile.MainActivity
import com.research.moneromobile.R
import com.research.moneromobile.data.MetricsSample
import com.research.moneromobile.data.MiningRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Serviciu in prim-plan care ruleaza mineritul real si colecteaza datele de cercetare.
 *
 * Responsabilitati:
 *  - lanseaza XMRig prin [XmrigController];
 *  - esantioneaza periodic senzorii prin [MetricsCollector] si scrie CSV;
 *  - aplica PROTECTIA TERMICA: opreste automat mineritul daca temperatura
 *    depaseste pragul configurat, pentru a proteja dispozitivul.
 */
class MiningService : Service() {

    companion object {
        const val ACTION_START = "com.research.moneromobile.START"
        const val ACTION_STOP = "com.research.moneromobile.STOP"
        private const val CHANNEL_ID = "mining_research"
        private const val NOTIF_ID = 1001
    }

    private val scope = CoroutineScope(Dispatchers.IO)
    private val logLines = ArrayDeque<String>()
    private var loopJob: Job? = null
    private lateinit var xmrig: XmrigController
    private lateinit var metrics: MetricsCollector
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        xmrig = XmrigController(this)
        metrics = MetricsCollector(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopEverything(); return START_NOT_STICKY }
            else -> startMining()
        }
        return START_STICKY
    }

    private fun startMining() {
        if (loopJob?.isActive == true) return
        val config = MiningRepository.config.value

        startForeground(NOTIF_ID, buildNotification("Se porneste mineritul..."))
        acquireWakeLock()

        val csv = metrics.startNewLog()
        MiningRepository.updateStats {
            it.copy(
                running = true,
                demo = config.demoMode,
                statusMessage = if (config.demoMode) "Mod demonstrativ (date simulate)" else "Minerit in desfasurare",
                csvPath = csv.absolutePath,
                thermalThrottled = false,
                samplesLogged = 0,
                elapsedSec = 0
            )
        }

        // In modul demonstrativ NU pornim XMRig: hashrate-ul si share-urile sunt simulate,
        // pentru a putea testa interfata si pipeline-ul de date fara binar.
        if (!config.demoMode) {
            val started = xmrig.start(config) { line ->
                // Pastram ultimele ~12 linii din jurnalul XMRig si le afisam in interfata.
                synchronized(logLines) {
                    logLines.addLast(line)
                    while (logLines.size > 12) logLines.removeFirst()
                    val snapshot = logLines.joinToString("\n")
                    MiningRepository.updateStats { it.copy(minerLog = snapshot) }
                }
            }
            if (!started) {
                MiningRepository.updateStats {
                    it.copy(running = false, statusMessage = "Pornire esuata: lipseste binarul XMRig (vezi modul demonstrativ)")
                }
                stopEverything()
                return
            }
        }

        loopJob = scope.launch {
            val startTime = System.currentTimeMillis()
            var sampleCount = 0
            var demoShares = 0
            var totalHashes = 0.0
            var maxHr = 0.0
            var batteryStart = -1
            while (isActive) {
                val elapsed = (System.currentTimeMillis() - startTime) / 1000

                val bat = metrics.readBattery()
                val temp = bat.tempC
                val battery = bat.level
                val current = metrics.batteryCurrentMicroA()
                if (batteryStart < 0) batteryStart = battery
                val ram = metrics.readRam()
                val cpuFreq = metrics.cpuFreqMhz()
                val thermal = metrics.thermalStatus()
                val screenOn = metrics.isScreenOn()
                val net = metrics.networkType()

                val hashrate: Double
                val shares: Int
                if (config.demoMode) {
                    // Hashrate simulat: creste in primele ~20s (warm-up) si oscileaza usor.
                    val warmup = (elapsed.toDouble() / 20.0).coerceAtMost(1.0)
                    val base = config.threads * 230.0 * warmup
                    val noise = (Math.random() - 0.5) * base * 0.1
                    hashrate = (base + noise).coerceAtLeast(0.0)
                    // Share-uri acceptate ocazional (probabilistic).
                    if (elapsed > 5 && Math.random() < 0.15) demoShares++
                    shares = demoShares
                } else {
                    val xstats = xmrig.queryStats()
                    hashrate = xstats?.hashrate ?: 0.0
                    shares = xstats?.acceptedShares ?: 0
                }

                // --- PROTECTIE TERMICA ---
                if (temp >= config.thermalCutoffCelsius && temp > 0f) {
                    MiningRepository.updateStats {
                        it.copy(
                            thermalThrottled = true,
                            statusMessage = "Oprit automat: temperatura ${temp}°C peste prag"
                        )
                    }
                    updateNotification("Oprit termic la ${temp}°C")
                    break
                }

                val sample = MetricsSample(
                    timestampMs = System.currentTimeMillis(),
                    elapsedSec = elapsed,
                    hashrate = hashrate,
                    batteryLevelPct = battery,
                    batteryTempCelsius = temp,
                    batteryCurrentMicroA = current,
                    acceptedShares = shares,
                    threads = config.threads,
                    batteryVoltageMv = bat.voltageMv,
                    chargingState = bat.charging,
                    batteryHealth = bat.health,
                    ramUsedMb = ram.usedMb,
                    ramTotalMb = ram.totalMb,
                    cpuFreqMhz = cpuFreq,
                    thermalStatus = thermal,
                    screenOn = screenOn,
                    network = net
                )
                metrics.appendSample(sample)
                sampleCount++

                totalHashes += hashrate * config.samplingIntervalSec
                if (hashrate > maxHr) maxHr = hashrate
                val avg = if (elapsed > 0) totalHashes / elapsed else hashrate

                MiningRepository.updateStats {
                    it.copy(
                        currentHashrate = hashrate,
                        avgHashrate = avg,
                        maxHashrate = maxHr,
                        totalHashes = totalHashes,
                        acceptedShares = shares,
                        batteryLevelPct = battery,
                        batteryStartPct = batteryStart,
                        batteryTempCelsius = temp,
                        batteryCurrentMicroA = current,
                        elapsedSec = elapsed,
                        samplesLogged = sampleCount,
                        batteryVoltageMv = bat.voltageMv,
                        chargingState = bat.charging,
                        batteryHealth = bat.health,
                        ramUsedMb = ram.usedMb,
                        ramTotalMb = ram.totalMb,
                        cpuFreqMhz = cpuFreq,
                        thermalStatus = thermal,
                        screenOn = screenOn,
                        network = net
                    )
                }
                updateNotification("%.0f H/s · %d°C · %d%%".format(hashrate, temp.toInt(), battery))

                delay(config.samplingIntervalSec * 1000L)
            }
            // Iesire din bucla (oprire manuala sau termica)
            xmrig.stop()
            MiningRepository.updateStats { it.copy(running = false, currentHashrate = 0.0) }
            stopSelf()
        }
    }

    private fun stopEverything() {
        loopJob?.cancel()
        xmrig.stop()
        releaseWakeLock()
        MiningRepository.updateStats {
            it.copy(running = false, currentHashrate = 0.0, statusMessage = "Oprit")
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MoneroResearch:mining").apply {
            acquire(6 * 60 * 60 * 1000L) // maxim 6 ore, ca masura de siguranta
        }
    }

    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) wakeLock?.release()
        wakeLock = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(NotificationManager::class.java)).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        // Atingerea notificarii redeschide aplicatia.
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), flags
        )
        // Buton "Oprește" direct din notificare (nu trebuie sa deschizi aplicatia).
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, MiningService::class.java).apply { action = ACTION_STOP },
            flags
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Cercetare minerit Monero")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Oprește", stopIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun updateNotification(text: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification(text))
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
