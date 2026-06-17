package com.research.moneromobile.ui

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.research.moneromobile.data.MiningConfig
import com.research.moneromobile.data.MiningRepository
import com.research.moneromobile.data.MiningStats
import java.util.Locale

private val NAVY = Color(0xFF1F3864)
private val GREEN = Color(0xFF1F7A1F)
private val RED = Color(0xFFB00020)
private val CARD_BG = Color(0xFFF2F5FA)

private fun hms(s: Long): String {
    val h = s / 3600; val m = (s % 3600) / 60; val x = s % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, x)
}
private fun fmt(d: Double): String = String.format(Locale.US, "%,.0f", d)

/**
 * Tablou de bord principal, in stilul unei aplicatii mobile reale:
 * stare, pornire/oprire, hashrate, total minat, date tehnice si ale dispozitivului.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onStart: (MiningConfig) -> Unit,
    onStop: () -> Unit
) {
    val stats by MiningRepository.stats.collectAsStateWithLifecycle()
    val savedConfig by MiningRepository.config.collectAsStateWithLifecycle()

    var wallet by remember { mutableStateOf(savedConfig.walletAddress) }
    var poolHost by remember { mutableStateOf(savedConfig.poolHost) }
    var poolPort by remember { mutableStateOf(savedConfig.poolPort.toString()) }
    var threads by remember { mutableStateOf(savedConfig.threads.toString()) }
    var cutoff by remember { mutableStateOf(savedConfig.thermalCutoffCelsius.toString()) }
    var demoMode by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Monero Research Miner", color = Color.White, fontSize = 17.sp)
                        Spacer(Modifier.width(8.dp))
                        if (stats.running && stats.demo) {
                            Box(
                                Modifier.clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFFFF3D6))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) { Text("DEMO", color = Color(0xFF8A6D00), fontSize = 10.sp) }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NAVY)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stare
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(9.dp).clip(RoundedCornerShape(50))
                        .background(if (stats.running) GREEN else Color(0xFFB4B2A9))
                )
                Spacer(Modifier.width(8.dp))
                Text(stats.statusMessage, fontSize = 13.sp, color = Color.Gray)
            }

            // Hashrate principal
            Card(colors = CardDefaults.cardColors(containerColor = CARD_BG)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Hashrate curent", fontSize = 12.sp, color = Color.Gray)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(fmt(stats.currentHashrate), fontSize = 34.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.width(6.dp))
                        Text("H/s", fontSize = 14.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 4.dp))
                    }
                }
            }

            // Buton start/stop
            if (!stats.running) {
                Button(
                    onClick = {
                        onStart(
                            MiningConfig(
                                poolHost = poolHost.trim(),
                                poolPort = poolPort.toIntOrNull() ?: 3333,
                                walletAddress = wallet.trim(),
                                threads = threads.toIntOrNull() ?: 2,
                                thermalCutoffCelsius = cutoff.toFloatOrNull() ?: 42f,
                                demoMode = demoMode
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GREEN)
                ) { Text(if (demoMode) "Pornește (mod demonstrativ)" else "Pornește mineritul") }
            } else {
                Button(
                    onClick = onStop,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RED)
                ) { Text("Oprește") }
            }

            if (stats.thermalThrottled) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE0E0))) {
                    Text("⚠ Oprit automat de protecția termică.",
                        Modifier.padding(12.dp), color = RED, fontSize = 12.sp)
                }
            }

            if (stats.running) {
                Text("Rulează în fundal — poți închide aplicația sau stinge ecranul. Oprești din notificare sau de aici.",
                    fontSize = 11.sp, color = Color(0xFF1F7A1F))
            }

            // Grila de metrici
            MetricGrid(stats)

            // Temperatura cu bara si prag
            ThermalCard(stats, cutoff.toFloatOrNull() ?: 42f)

            // Sistem live (date dinamice in timpul mineritului)
            SystemLiveCard(stats)

            // Date tehnice + dispozitiv
            TechCard(stats, threads, poolHost, poolPort)

            // Jurnal XMRig (vizibil la minerit real, pentru depanare)
            if (stats.running && !stats.demo && stats.minerLog.isNotBlank()) {
                MinerLogCard(stats.minerLog)
            }

            // Configurare (doar cand e oprit)
            if (!stats.running) {
                Text("Configurare", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                OutlinedTextField(wallet, { wallet = it },
                    label = { Text("Adresă portofel — Facultatea de Economie") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Toate sumele minate merg către acest portofel, administrat de Facultatea de Economie.",
                    fontSize = 11.sp, color = Color.Gray)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(poolHost, { poolHost = it }, label = { Text("Pool") },
                        singleLine = true, modifier = Modifier.weight(2f))
                    OutlinedTextField(poolPort, { poolPort = it.filter(Char::isDigit) }, label = { Text("Port") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(threads, { threads = it.filter(Char::isDigit) }, label = { Text("Fire") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f))
                    OutlinedTextField(cutoff, { cutoff = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Prag °C") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Mod demonstrativ (fără XMRig)", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text("Hashrate simulat; baterie și temperatură reale.",
                            fontSize = 11.sp, color = Color.Gray)
                    }
                    Switch(checked = demoMode, onCheckedChange = { demoMode = it })
                }
            }

            stats.csvPath?.let {
                Text("Jurnal CSV: $it", fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

@Composable
private fun MetricGrid(s: MiningStats) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("Total minat", "${fmt(s.totalHashes)} hash", Modifier.weight(1f))
            Metric("Timp activ", hms(s.elapsedSec), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("Hashrate mediu", "${fmt(s.avgHashrate)} H/s", Modifier.weight(1f))
            Metric("Hashrate maxim", "${fmt(s.maxHashrate)} H/s", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("Share-uri acceptate", s.acceptedShares.toString(), Modifier.weight(1f))
            Metric("Măsurători (CSV)", s.samplesLogged.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(8.dp)).background(CARD_BG).padding(12.dp)
    ) {
        Column {
            Text(label, fontSize = 11.sp, color = Color.Gray)
            Spacer(Modifier.height(3.dp))
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ThermalCard(s: MiningStats, cutoff: Float) {
    val frac = ((s.batteryTempCelsius - 25f) / 20f).coerceIn(0f, 1f)
    val hot = s.batteryTempCelsius >= cutoff
    Card(colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFFDDDDDD))) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Temperatură", fontSize = 12.sp, color = Color.Gray)
                Text("%.1f °C".format(s.batteryTempCelsius), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color(0xFFE6E6E6))) {
                Box(Modifier.fillMaxWidth(frac).height(8.dp).clip(RoundedCornerShape(50))
                    .background(if (hot) RED else Color(0xFFD85A30)))
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("25°C", fontSize = 10.sp, color = Color.Gray)
                Text("prag oprire ${cutoff.toInt()}°C", fontSize = 10.sp, color = Color(0xFF993C1D))
                Text("45°C", fontSize = 10.sp, color = Color.Gray)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric("Baterie", "${s.batteryLevelPct} %", Modifier.weight(1f))
                Metric("Curent", "${s.batteryCurrentMicroA / 1000} mA", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MinerLogCard(log: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101418))) {
        Column(Modifier.padding(12.dp)) {
            Text("Jurnal XMRig (live)", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9AD29A))
            Spacer(Modifier.height(6.dp))
            Text(
                log,
                fontSize = 10.sp,
                color = Color(0xFFB8C0C8),
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun SystemLiveCard(s: MiningStats) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFFDDDDDD))) {
        Column(Modifier.padding(14.dp)) {
            Text("Sistem (live)", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.Gray)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric("RAM folosit", "${s.ramUsedMb} / ${s.ramTotalMb} MB", Modifier.weight(1f))
                Metric("Frecvență CPU", if (s.cpuFreqMhz > 0) "${s.cpuFreqMhz} MHz" else "n/d", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric("Voltaj baterie", "${s.batteryVoltageMv} mV", Modifier.weight(1f))
                Metric("Status termic", s.thermalStatus, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            TechRow("Stare încărcare", s.chargingState)
            TechRow("Sănătate baterie", s.batteryHealth)
            TechRow("Rețea", s.network)
            TechRow("Ecran", if (s.screenOn) "pornit" else "oprit (fundal)")
        }
    }
}

@Composable
private fun TechCard(s: MiningStats, threads: String, pool: String, port: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFFDDDDDD))) {
        Column(Modifier.padding(14.dp)) {
            Text("Date tehnice", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.Gray)
            Spacer(Modifier.height(8.dp))
            TechRow("Model dispozitiv", "${Build.MANUFACTURER} ${Build.MODEL}")
            TechRow("Versiune Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            TechRow("Procesor / nuclee", "${Build.SUPPORTED_ABIS.firstOrNull() ?: "?"} · ${Runtime.getRuntime().availableProcessors()} nuclee")
            TechRow("Fire active", threads)
            TechRow("Algoritm", "RandomX")
            TechRow("Pool", "$pool:$port")
            TechRow("Destinatar fonduri", "Facultatea de Economie")
            TechRow("Mod", if (s.demo) "Demonstrativ (simulat)" else "Minerit real (XMRig)")
        }
    }
}

@Composable
private fun TechRow(k: String, v: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(k, fontSize = 12.sp, color = Color.Gray)
        Text(v, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
