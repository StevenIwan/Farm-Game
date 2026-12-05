# Farm Game — Lembah Pelangi

**Kisah Hidup di Ladang** — game bertani 3D bergaya *low-poly* untuk Android, bertema desa di Indonesia. Bertani, memelihara ternak, memancing, menambang, dan berteman dengan warga desa.

> **Versi 3.2** — Update kali ini menambah **karakter** dan menyegarkan **map**:
> - Peletakan **rumah kota diacak** tiap permainan baru (dan dipulihkan saat "Lanjutkan"), sehingga desa terasa seperti kota sungguhan, bukan satu baris lurus yang kaku.
> - Penyegaran karakter dan modelnya.

---

## Fitur

- **Bertani** — cangkul, tanam, siram, panen. Ladang bisa diperluas di toko.
- **Ternak** — sapi (perah susu), kuda (bisa ditunggangi), dan anjing yang ikut berkeliling.
- **Memancing** — di kolam, sungai, dan Danau Teduh; jenis ikan berbeda tiap musim.
- **Menambang** — pecahkan batu dengan beliung; jual hasilnya ke pedagang keliling.
- **Hasil hutan** — pungut tanaman liar di jalan hutan, berganti tiap pagi dan musim.
- **Warga desa** — Bu Rumi, Gaddiel Sitorus (rumah adat Batak), dan Pak Darmo si pemancing. Bisa diajak bicara dan diberi hadiah.
- **Rumah bisa dimasuki** — tidur di kasir untuk mengakhiri hari; kunjungi rumah warga.
- **Siklus waktu, musim, dan cuaca** — pagi–malam, empat musim, cuaca cerah/hujan/salju.
- **Simpan & muat** otomatis.

## Teknologi

- **Bahasa:** Kotlin
- **UI:** Jetbrains Compose (Material 3)
- **Grafis:** OpenGL ES 3.0 — seluruh model 3D, animasi, dan efek suara **dibangkitkan lewat kode** (tidak ada aset gambar/model/audio eksternal).
- **Min SDK:** 27 · **Target SDK:** 36
- **AGP** 9.2.1 · **Kotlin** 2.2.10 · **Compose BOM** 2026.02.01

## Struktur kode singkat

```
app/src/main/java/org/iwan/FarmGame/
├─ MainActivity.kt          # entry point
├─ game/                    # aturan main & data dunia
│  ├─ Data.kt               # peta (FarmMap), tata letak, terrain, item
│  ├─ GameState.kt          # seluruh logika permainan + simpan/muat
│  ├─ GameScreen.kt         # UI (Compose): joystick, HUD, dialog, toko
│  ├─ Interior.kt           # tata letak dalam rumah
│  └─ Sound.kt              # daftar efek suara
├─ gl/                      # render 3D
│  ├─ MeshBuilder.kt        # alat bikin bentuk 3D (box/cyl/sphere)
│  ├─ World.kt              # mesh dunia: rumah, pohon, air, dsb.
│  ├─ Characters.kt         # model karakter & hewan
│  ├─ Rooms.kt              # mesh interior rumah
│  ├─ GameRenderer.kt       # render loop + animasi + kamera
│  └─ Gpu.kt                # Mesh/VBO + shader
└─ audio/
   ├─ Synth.kt              # sintesis bunyi (procedural)
   └─ SoundFx.kt            # pemutar via SoundPool
```

## Cara membuka & menjalankan

### Lewat Android Studio (paling mudah)
1. Buka **Android Studio**.
2. **File → Open**, pilih folder project ini (`FarmGame`), lalu tunggu **Gradle sync** selesai.
3. Sambungkan HP (aktifkan *USB debugging*) atau jalankan **emulator**.
4. Klik tombol **Run ▶** (atau `Shift+F10`).

### Lewat terminal (Gradle)
```powershell
# pasang & jalankan di perangkat/emulator yang tersambung
.\gradlew installDebug

# atau hanya membuat APK debug (hasil di app/build/outputs/apk/debug/)
.\gradlew assembleDebug
```
> Pastikan `JAVA_HOME` menunjuk ke JDK (mis. JBR bawaan Android Studio) dan `local.properties` berisi `sdk.dir` yang benar.

## Cara main

- **Gerak:** joystick di kiri bawah. **Geser layar** untuk memutar kamera.
- **Aksi:** tombol di kanan bawah (teksnya berubah sesuai yang dihadapi: *Cangkul, Tanam, Panen, Perah, Bicara, Masuk, Pancing,* dll).
- **Alat:** pilih di bilah alat bawah (Tangan, Cangkul, Siram, Benih, Pakan, Beliung, Pancing).
- **Akhiri hari:** masuk rumah, tidur di kasir.

## Lisensi

Proyek pribadi untuk pembelajaran.
