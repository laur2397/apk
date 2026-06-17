package com.research.moneromobile.data

/**
 * Configurarea sesiunii de minerit pentru cercetare.
 * Toate valorile pot fi modificate din interfata, inainte de pornire.
 */
data class MiningConfig(
    // Adresa pool-ului de minerit (gazda:port). Implicit: pool public SupportXMR.
    val poolHost: String = "pool.supportxmr.com",
    val poolPort: Int = 3333,
    // Adresa portofelului Monero (Facultatea de Economie) unde merg toate sumele minate.
    // Custodia fondurilor apartine Facultatii de Economie; echipa tehnica introduce
    // doar adresa publica (incepe cu 4...). Vezi Politica_Guvernanta_Custodie_Portofel.
    val walletAddress: String = "49HYzQ4JRTfjaKxJY8jM9nNTdGiBDCMnbTnoDqxA4gKGb1AHjr3WaQu8M842hewjTT7KdGSeF12A4X1UE89a6SLNDGSEPNM",
    // Eticheta destinatarului, afisata in interfata pentru claritate.
    val recipientLabel: String = "Facultatea de Economie",
    // Identificator distinct per telefon (apare in statisticile pool-ului, pentru atribuire).
    val workerId: String = "research-phone-01",
    // Numarul de fire de executie folosite. Mic, intentionat, pentru a limita
    // suprasolicitarea termica a telefonului in timpul cercetarii.
    val threads: Int = 2,
    // Prag de siguranta termica (°C). La depasire, mineritul se opreste automat.
    val thermalCutoffCelsius: Float = 42.0f,
    // Intervalul (secunde) la care se inregistreaza o masuratoare in fisierul CSV.
    val samplingIntervalSec: Int = 5,
    // Mod demonstrativ: ruleaza fara binarul XMRig, cu hashrate/share-uri simulate.
    // Permite testarea interfetei si a colectarii de date inainte de adaugarea XMRig.
    // Bateria si temperatura raman valori REALE, citite de la senzori.
    val demoMode: Boolean = false
)

/**
 * O singura masuratoare instantanee, salvata in jurnalul de cercetare (CSV).
 */
data class MetricsSample(
    val timestampMs: Long,
    val elapsedSec: Long,
    val hashrate: Double,            // hash-uri pe secunda raportate de XMRig
    val batteryLevelPct: Int,        // nivel baterie 0..100
    val batteryTempCelsius: Float,   // temperatura bateriei (proxy termic)
    val batteryCurrentMicroA: Long,  // curent instantaneu (consum) in microamperi
    val acceptedShares: Int,         // share-uri acceptate de pool
    val threads: Int,
    // --- date tehnice extinse ---
    val batteryVoltageMv: Int,       // voltaj baterie (mV)
    val chargingState: String,       // incarca / descarca / plin
    val batteryHealth: String,       // sanatate baterie
    val ramUsedMb: Int,              // RAM folosit (MB)
    val ramTotalMb: Int,             // RAM total (MB)
    val cpuFreqMhz: Int,             // frecventa CPU (MHz), -1 daca inaccesibil
    val thermalStatus: String,       // status termic sistem (Android)
    val screenOn: Boolean,           // ecran pornit/oprit (test fundal)
    val network: String              // tip retea
)

/**
 * Starea curenta a mineritului, observata in timp real de interfata.
 */
data class MiningStats(
    val running: Boolean = false,
    val statusMessage: String = "Oprit",
    val currentHashrate: Double = 0.0,
    val avgHashrate: Double = 0.0,
    val maxHashrate: Double = 0.0,
    val totalHashes: Double = 0.0,      // „cat a minat" — suma cumulata de hash-uri
    val acceptedShares: Int = 0,
    val batteryLevelPct: Int = 0,
    val batteryStartPct: Int = 0,
    val batteryTempCelsius: Float = 0f,
    val batteryCurrentMicroA: Long = 0,
    val elapsedSec: Long = 0,
    val samplesLogged: Int = 0,
    val csvPath: String? = null,
    val thermalThrottled: Boolean = false,
    val demo: Boolean = false,
    // --- date tehnice extinse (pentru dashboard) ---
    val batteryVoltageMv: Int = 0,
    val chargingState: String = "-",
    val batteryHealth: String = "-",
    val ramUsedMb: Int = 0,
    val ramTotalMb: Int = 0,
    val cpuFreqMhz: Int = -1,
    val thermalStatus: String = "-",
    val screenOn: Boolean = true,
    val network: String = "-",
    // Ultimele linii din jurnalul XMRig (pentru depanarea mineritului real).
    val minerLog: String = ""
)
