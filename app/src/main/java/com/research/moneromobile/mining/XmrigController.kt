package com.research.moneromobile.mining

import android.content.Context
import android.util.Log
import com.research.moneromobile.data.MiningConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Controleaza procesul XMRig: scrie configuratia, porneste binarul nativ
 * si citeste statisticile (hashrate, share-uri) prin API-ul HTTP local al XMRig.
 *
 * NOTA TEHNICA IMPORTANTA:
 * Pe Android 10+ executarea unui binar din directorul de date al aplicatiei este
 * blocata (politica W^X). Solutia acceptata este impachetarea binarului XMRig ca
 * libxmrig.so in jniLibs/arm64-v8a/ — astfel ajunge in nativeLibraryDir, care este
 * executabil. Vezi README_BUILD.md pentru pasii de obtinere a binarului.
 */
class XmrigController(private val context: Context) {

    companion object {
        private const val TAG = "XmrigController"
        private const val API_PORT = 18888
        private const val LIB_NAME = "libxmrig.so"
    }

    private var process: Process? = null
    private val http = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .build()

    /** Calea catre binarul XMRig impachetat ca librarie nativa. */
    private fun binaryPath(): File =
        File(context.applicationInfo.nativeLibraryDir, LIB_NAME)

    fun isBinaryPresent(): Boolean = binaryPath().exists()

    /**
     * Scrie config.json in directorul privat al aplicatiei.
     * Activeaza API-ul HTTP local (restrictionat la 127.0.0.1) pentru citirea statisticilor.
     */
    private fun writeConfig(config: MiningConfig): File {
        val configFile = File(context.filesDir, "config.json")
        val json = JSONObject().apply {
            put("autosave", false)
            put("background", false)
            put("colors", false)
            // Huge-pages nu sunt disponibile pe Android -> le dezactivam ca sa nu blocheze pornirea.
            put("huge-pages", false)
            put("cpu", JSONObject().apply {
                put("enabled", true)
                put("huge-pages", false)
                put("max-threads-hint", 100)
            })
            // RandomX in mod "light": foloseste ~256MB (cache), nu dataset-ul de ~2GB.
            // Esential pe telefoane: altfel alocarea memoriei esueaza si hashrate-ul ramane 0.
            put("randomx", JSONObject().apply {
                put("mode", "light")
                put("1gb-pages", false)
            })
            put("threads", config.threads)
            put("http", JSONObject().apply {
                put("enabled", true)
                put("host", "127.0.0.1")
                put("port", API_PORT)
                put("restricted", true)
            })
            put("pools", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("url", "${config.poolHost}:${config.poolPort}")
                    put("user", config.walletAddress)
                    put("pass", config.workerId)
                    put("keepalive", true)
                    put("tls", false)
                })
            })
        }
        configFile.writeText(json.toString(2))
        return configFile
    }

    /**
     * Porneste procesul de minerit. Returneaza true daca a fost lansat.
     * Liniile de iesire sunt transmise prin [onLogLine] pentru jurnalizare.
     */
    fun start(config: MiningConfig, onLogLine: (String) -> Unit): Boolean {
        if (!isBinaryPresent()) {
            onLogLine("EROARE: binarul XMRig (libxmrig.so) lipseste. Vezi README_BUILD.md.")
            return false
        }
        val configFile = writeConfig(config)
        return try {
            val pb = ProcessBuilder(
                binaryPath().absolutePath,
                "--config=${configFile.absolutePath}",
                "--threads=${config.threads}"
            ).redirectErrorStream(true)
            process = pb.start()

            // Fisier de jurnal pentru iesirea XMRig (depanare).
            val logFile = File(context.getExternalFilesDir(null) ?: context.filesDir, "xmrig_log.txt")
            logFile.writeText("== XMRig pornit ==\n")

            // Citeste iesirea procesului pe un fir separat, pentru jurnal.
            Thread {
                try {
                    process?.inputStream?.bufferedReader()?.forEachLine { line ->
                        try { logFile.appendText(line + "\n") } catch (_: Exception) {}
                        onLogLine(line)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Citirea iesirii s-a oprit: ${e.message}")
                }
            }.start()
            true
        } catch (e: Exception) {
            onLogLine("EROARE la pornirea XMRig: ${e.message}")
            Log.e(TAG, "start failed", e)
            false
        }
    }

    /** Interogheaza API-ul local al XMRig pentru hashrate si share-uri acceptate. */
    fun queryStats(): XmrigStats? {
        return try {
            val req = Request.Builder()
                .url("http://127.0.0.1:$API_PORT/2/summary")
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val obj = JSONObject(body)
                val hashrate = obj.optJSONObject("hashrate")
                    ?.optJSONArray("total")
                    ?.optDouble(0, 0.0) ?: 0.0
                val results = obj.optJSONObject("results")
                val accepted = results?.optInt("shares_good", 0) ?: 0
                XmrigStats(hashrate = if (hashrate.isNaN()) 0.0 else hashrate, acceptedShares = accepted)
            }
        } catch (e: Exception) {
            null // API-ul poate sa nu fie inca disponibil in primele secunde
        }
    }

    fun stop() {
        try {
            process?.destroy()
            process?.waitFor(3, TimeUnit.SECONDS)
        } catch (_: Exception) {
        } finally {
            process?.destroyForcibly()
            process = null
        }
    }

    data class XmrigStats(val hashrate: Double, val acceptedShares: Int)
}
