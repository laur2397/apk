# Ghid — minerit REAL și protocol de măsurare

Acest ghid acoperă etapa finală: trecerea de la modul demonstrativ la **minerit real**,
pe telefonul Android dedicat, plus protocolul de colectare a datelor pentru raportul de
cercetare (resurse consumate și rentabilitate).

---

## Partea 1 — Obținerea APK-ului care minează real

Nu trebuie să instalezi niciun mediu de compilare. Cloud-ul (GitHub) compilează și XMRig,
și aplicația.

1. Urcă proiectul pe GitHub (ca la `GHID_OBTINERE_APK.md`). Asigură-te că folderul
   `.github/workflows/` ajunge complet — conține două workflow-uri:
   - `build-apk.yml` → APK fără XMRig (doar mod demonstrativ);
   - `build-apk-with-xmrig.yml` → **APK cu minerit real**.
2. Mergi la tab-ul **Actions** → alege **„Build APK cu XMRig (minerit real)"** →
   apasă **Run workflow**.
3. Așteaptă (compilarea XMRig durează mai mult, ~8–15 min). La final, descarcă artifactul
   **`MoneroResearchMiner-REAL-apk`** → conține `app-debug.apk`.
4. Instalează APK-ul pe telefonul dedicat (sideload).

### Dacă compilarea dă eroare
Compilarea XMRig din sursă poate necesita un mic reglaj. Dacă pasul „Compileaza XMRig"
eșuează: deschide rularea în GitHub → pasul roșu → copiază textul erorii și trimite-l.
Se rezolvă iterativ (exact acest proces — AI care depanează build-ul pe baza logului — este
parte din ceea ce documentezi în raport).

### Alternativă
Dacă preferi, se poate folosi un binar XMRig pentru Android compilat în prealabil (verificat),
pus manual în `app/src/main/jniLibs/arm64-v8a/libxmrig.so`, apoi rulezi workflow-ul simplu.

---

## Partea 2 — Configurarea în aplicație

1. Deschide aplicația pe telefonul dedicat.
2. **Dezactivează** comutatorul „Mod demonstrativ" → astfel pornește mineritul real.
3. Completează:
   - **Adresă portofel Monero** — adresa publică a **Facultății de Economie** (începe cu 4...).
     Toate sumele minate merg la acest portofel. Vezi `Politica_Guvernanta_Custodie_Portofel.docx`.
   - **Pool** — implicit `pool.supportxmr.com:3333` (funcțional).
   - **Fire (threads)** — începe cu 2.
   - **Prag termic** — recomandat 42 °C (oprire automată de siguranță).
4. Apasă **Pornește**. Verifică în dashboard că hashrate-ul devine real (valori stabile,
   nu simulate) și că apar share-uri acceptate după câteva minute.

---

## Partea 3 — Protocol de măsurare (pentru raport)

Pentru date comparabile și concludente, recomand un protocol standardizat.

### Condiții constante
- Telefonul dedicat, fără husă, pe o suprafață fixă, la temperatură ambientală constantă.
- Neconectat la încărcător în timpul testului (ca să măsori descărcarea reală).
- Pornire de la un nivel de baterie fix (ex. 90%).

### Serii de teste
Rulează sesiuni de durată egală (ex. **15 minute**) pentru fiecare configurație de fire:

| Sesiune | Fire | Durată | Repetări |
|--------:|:----:|:------:|:--------:|
| A | 1 | 15 min | 3 |
| B | 2 | 15 min | 3 |
| C | 4 | 15 min | 3 |

Între sesiuni, lasă telefonul să revină la temperatura inițială (~10 min).

### Date colectate automat (CSV, 17 coloane)
Aplicația salvează totul singură: hashrate, temperatură, baterie, voltaj, curent, RAM,
frecvență CPU, status termic etc. Fișierele sunt în
`Android/data/com.research.moneromobile/files/`.

### Indicatori de calculat (din CSV)
- hashrate mediu și stabil pe fiecare configurație de fire;
- creșterea de temperatură (Δ°C) și timpul până la platou;
- rata de descărcare a bateriei (%/oră) și curentul mediu (mA);
- consum estimat de energie (vezi calculatorul Excel din folderul `../analiza_rentabilitate/`).

---

## Partea 4 — Siguranță (telefon dedicat, dar tot cu grijă)

- Nu depăși pragul termic; dacă telefonul devine fierbinte la atingere, oprește și lasă-l să se răcească.
- Nu mina cu telefonul în încărcare simultană (căldură cumulată) decât dacă măsori intenționat acest scenariu.
- Sesiuni scurte și repetate sunt mai sigure (și mai bune statistic) decât o sesiune foarte lungă.

---

## Partea 5 — Spre raportul final

Datele colectate alimentează direct cele două analize cerute:
1. **Raportul de resurse consumate** — hashrate vs. temperatură, baterie, energie, pe configurații de fire.
2. **Raportul de rentabilitate** — folosind calculatorul Excel: câștig estimat (preț XMR × producție)
   vs. cost energie + uzură baterie, demonstrând cantitativ de ce mineritul mobil nu este rentabil.
