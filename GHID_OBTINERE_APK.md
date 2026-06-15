# Cum obții fișierul APK (gata de instalat pe telefon)

Codul aplicației trebuie compilat într-un mediu Android pentru a deveni un `.apk`.
Ai două căi. Prima nu cere instalarea niciunui program pe calculatorul tău.

---

## Calea A — Compilare automată în cloud (GitHub Actions) — RECOMANDAT

Produce un APK descarcabil, fără să instalezi nimic. Ai nevoie doar de un cont GitHub (gratuit).

1. Creează un cont gratuit pe https://github.com (dacă nu ai).
2. Apasă **New repository** → dă-i un nume (ex. `monero-research-miner`) → **Create**.
3. Pe pagina noului repository, apasă **uploading an existing file** (sau „Add file" → „Upload files").
4. Trage **tot conținutul folderului `MoneroMinerResearch`** (inclusiv folderul ascuns
   `.github`) în zona de upload, apoi **Commit changes**.
   - Important: trebuie urcat și folderul `.github/workflows/build-apk.yml` — el declanșează compilarea.
5. Mergi la tab-ul **Actions** (sus). Vei vedea un workflow numit **„Build APK"** care rulează
   automat. Așteaptă ~3–5 minute să se termine (bifă verde).
6. Intră în rularea terminată → secțiunea **Artifacts** (jos) → descarcă
   **`MoneroResearchMiner-debug-apk`**. În arhivă găsești `app-debug.apk`.

Dacă workflow-ul nu a pornit singur: tab **Actions** → alege „Build APK" → buton **Run workflow**.

---

## Calea B — Android Studio (pe calculatorul tău)

1. Descarcă și instalează Android Studio: https://developer.android.com/studio
2. **Open** → selectează folderul `MoneroMinerResearch` → lasă Gradle să sincronizeze.
3. Meniu **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
4. Când termină, apasă **locate** → vei găsi `app-debug.apk` în
   `app/build/outputs/apk/debug/`.

---

## Instalarea APK-ului pe telefon (sideload)

1. Copiază `app-debug.apk` pe telefon (cablu USB, e-mail către tine, Google Drive etc.).
2. Pe telefon, deschide fișierul. Android va cere permisiunea de a instala din
   **surse necunoscute** — aprob-o pentru aplicația din care deschizi (Fișiere/Chrome).
3. Instalează și deschide aplicația.
4. Lasă **modul demonstrativ** pornit (implicit) → apasă **Pornește**. Vei vedea datele
   reale ale telefonului (baterie, temperatură, model, Android, nuclee) plus hashrate simulat.

> APK-ul este „debug" (semnat cu cheia de debug) — perfect pentru testare și cercetare pe
> dispozitiv propriu. Nu este destinat publicării în magazine.

---

## Etapa următoare (minerit real)

Pentru minerit real (nu simulat), adaugi binarul XMRig conform `README_BUILD.md` (Pasul 2),
reconstruiești APK-ul cu aceiași pași și dezactivezi modul demonstrativ din aplicație.
