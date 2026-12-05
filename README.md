# HorizonDeck (`com.horizon.workdeck`)

Aplikasi Android Multi-Window mengambang berbasis Kotlin & Material Design 3 — 100% bebas iklan, offline-friendly, tanpa batas kuota jendela, dan dilengkapi **Stealth Engine** (penghapusan header `X-Requested-With`, spoofing Chrome User-Agent, `FLAG_SECURE` anti-screenshot/screen-recording, serta R8 Full Obfuscation).

## Cara Tercepat Build `.apk` (Via GitHub Actions — ±3 Menit)
1. Ekstrak seluruh isi file ZIP ini.
2. Buat repository baru di GitHub (bisa disetel **Private**).
3. Upload seluruh folder & file hasil ekstrak ke root repository (pastikan folder tersembunyi `.github/workflows/build-apk.yml` ikut terunggah).
4. Buka tab **Actions** pada repository GitHub $\rightarrow$ pilih workflow **Build HorizonDeck APK** $\rightarrow$ tunggu centang hijau selesai $\rightarrow$ unduh file `.apk` di bagian **Artifacts**.

## Cara Alternatif (Android Studio Lokal)
1. Ekstrak file ZIP ini.
2. Buka **Android Studio** $\rightarrow$ **Open** $\rightarrow$ pilih folder hasil ekstrak.
3. Tunggu Gradle Sync selesai, lalu pilih **Build $\rightarrow$ Build Bundle(s) / APK(s) $\rightarrow$ Build APK(s)**.
