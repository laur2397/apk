# Monero Research Miner — Aplicație mobilă de cercetare

Aplicație Android care **chiar minează Monero (XMR)** pe telefon, concepută ca
**instrument de cercetare**: măsoară în timp real hashrate-ul, temperatura, nivelul
și consumul bateriei și le salvează într-un fișier CSV pentru analiză. Nu are scop
financiar — la nivel de telefon mineritul nu este rentabil.

> ⚠️ **Folosire responsabilă.** Rulează aplicația **doar pe un dispozitiv propriu**,
> cu consimțământ explicit, în scop de studiu. Mineritul solicită intens procesorul:
> generează căldură și descarcă bateria. Aplicația include o **protecție termică** care
> oprește automat mineritul peste un prag de temperatură configurabil. Nu distribui
> aplicația public — magazinele de aplicații (Google Play) interzic aplicațiile de minerit.

---

## ⭐ Testare rapidă fără XMRig (mod demonstrativ)

Poți compila și rula APK-ul **chiar acum, fără binarul XMRig**, pentru a testa
interfața, colectarea datelor și fișierul CSV. În aplicație, comutatorul
**„Mod demonstrativ (fără XMRig)"** este pornit implicit: hashrate-ul și share-urile
sunt simulate, iar bateria și temperatura rămân valori reale, citite de la senzori.

Astfel poți parcurge etapele propuse:
1. **Etapa 1 (acum):** compilezi APK-ul fără binar, testezi partea grafică în mod demonstrativ,
   generezi un CSV și produci graficele cu scriptul Python din `../analiza_grafica/`.
2. **Etapa 2 (ulterior):** adaugi binarul XMRig (Pasul 2 de mai jos) și dezactivezi modul
   demonstrativ pentru minerit real.

Pentru Etapa 1 sari direct la **Pasul 1** și **Pasul 3** (Pasul 2 nu este necesar încă).

## 1. Ce conține proiectul

```
MoneroMinerResearch/
├── settings.gradle.kts, build.gradle.kts, gradle.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/research/moneromobile/
        │   ├── MainActivity.kt              # interfața (Jetpack Compose)
        │   ├── ui/DashboardScreen.kt        # tablou de bord cu statistici live
        │   ├── data/Models.kt               # modele: config, eșantion, stare
        │   ├── data/MiningRepository.kt     # punte service ↔ interfață
        │   └── mining/
        │       ├── MiningService.kt         # serviciu foreground + protecție termică
        │       ├── XmrigController.kt        # lansează XMRig, citește API-ul de hashrate
        │       └── MetricsCollector.kt       # citește senzorii, scrie CSV
        ├── jniLibs/arm64-v8a/               # AICI pui libxmrig.so (vezi Pasul 2)
        └── res/                             # resurse, iconițe, teme
```

## 2. Cerințe

- **Android Studio** (versiune recentă, ex. Koala/2024+)
- Un telefon Android **ARM64** real (emulatorul nu este util pentru măsurători termice)
- Android **8.0+** (API 26+)

---

## Pasul 1 — Deschide proiectul

1. Deschide Android Studio → **Open** → selectează folderul `MoneroMinerResearch`.
2. Lasă Gradle să sincronizeze. La prima deschidere, Android Studio generează
   automat *gradle wrapper*-ul. (Alternativ, din terminal: `gradle wrapper`.)

## Pasul 2 — Obține binarul XMRig pentru Android (libxmrig.so)

Aplicația execută binarul oficial **XMRig**, compilat pentru `arm64-v8a`. Ai două variante:

**Varianta A — compilezi XMRig (recomandat, transparent pentru cercetare):**
1. Clonează sursa oficială: `https://github.com/xmrig/xmrig`
2. Compilează pentru Android ARM64 folosind Android NDK (vezi instrucțiunile de
   build din depozitul XMRig pentru platforma Android / cross-compile aarch64).
3. Rezultă un executabil `xmrig`.

**Varianta B — folosești un build existent** dintr-un proiect open-source de tip
„XMRig for Android". Verifică sursa și suma de control înainte de utilizare.

Apoi, **indiferent de variantă**:
```
# redenumește binarul în libxmrig.so și pune-l în jniLibs
cp xmrig  app/src/main/jniLibs/arm64-v8a/libxmrig.so
```
> Redenumirea în `libxmrig.so` este obligatorie: doar fișierele `lib*.so` ajung în
> `nativeLibraryDir`, singurul loc din care Android 10+ permite execuția unui binar.

## Pasul 3 — Compilează și instalează (sideload)

```
# din folderul proiectului
./gradlew assembleDebug
# APK-ul rezultă în: app/build/outputs/apk/debug/app-debug.apk
```
Transferă APK-ul pe telefon și instalează-l (activează „Surse necunoscute"), **sau**
conectează telefonul prin USB cu *USB debugging* pornit și rulează:
```
./gradlew installDebug
```

## Pasul 4 — Rulează experimentul

1. Deschide aplicația. Completează: adresa portofelului Monero (poate fi una de test),
   pool-ul (implicit `pool.supportxmr.com:3333`), numărul de fire și pragul termic.
2. Apasă **Pornește**. Mineritul rulează ca serviciu în prim-plan (notificare permanentă).
3. Urmărește în timp real: hashrate, temperatură, baterie, share-uri, timp, nr. măsurători.
4. Apasă **Oprește** (sau protecția termică oprește automat la prag).

## Pasul 5 — Exportă datele pentru analiză

Fișierul CSV este salvat în directorul de fișiere externe al aplicației:
```
Android/data/com.research.moneromobile/files/minerit_cercetare_AAAALLZZ_HHMMSS.csv
```
Coloane: `timestamp_ms, timp_scurs_s, hashrate_hs, baterie_pct, temperatura_c, curent_uA, share_uri, fire, voltaj_mV, stare_incarcare, sanatate_baterie, ram_folosit_mb, ram_total_mb, cpu_freq_mhz, status_termic, ecran, retea`.
Deschide-l în Excel sau Python (pandas) pentru grafice și statistici (ex. evoluția
temperaturii în timp, descărcarea bateriei, hashrate mediu pe nr. de fire).

---

## Idei de analiză pentru lucrare

- **Termică:** temperatura în funcție de timp și de numărul de fire (1, 2, 4...).
- **Energetică:** rata de descărcare a bateriei (%/oră) și curentul mediu (mA).
- **Performanță:** hashrate mediu/stabil vs. numărul de fire; raport H/s per grad de încălzire.
- **Eficiență:** estimarea „costului" energetic per share, ca argument cantitativ pentru
  concluzia că mineritul mobil este nepractic.

## Note de conformitate și etică

- Aplicația este destinată exclusiv cercetării pe dispozitiv propriu, cu consimțământ.
- Nu o publica în magazine de aplicații (politicile interzic mineritul cripto).
- Oprește experimentul dacă observi încălzire excesivă; pragul termic este o măsură minimă.
- Verifică legislația locală privind criptomonedele înainte de orice utilizare.
