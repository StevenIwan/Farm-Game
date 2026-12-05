# Interior rumah: status pekerjaan

Tujuan: setiap rumah bisa dimasuki. Rumah yang punya interior: Rumahmu, Rumah Kepala Desa,
Rumah Bu Rumi, Rumah Gaddiel Sitorus. Toko Pak Danu dan kandang sengaja tidak diubah.

## Status singkat

- Kode sudah selesai ditulis, tapi **belum pernah dijalankan di HP/emulator**.
- Build masih gagal karena 3 error dari pekerjaan tambang/beliung (sesi lain), bukan dari kode interior:
  - `game/GameScreen.kt:339` `when` belum punya cabang `Tool.PICKAXE` (ikon alat)
  - `gl/GameRenderer.kt:~470` `when` belum punya cabang `Tool.PICKAXE` (alat di tangan petani)
  - `gl/World.kt:639` `when` belum punya cabang `Decor.MINECART`, `RUBBLE`, `LANTERN`
- Compiler tidak melaporkan error di file interior. Setelah 3 error di atas beres, compile ulang untuk memastikan.

Compile:
```
$env:JAVA_HOME='D:\Android Studio\jbr'; .\gradlew.bat :app:compileDebugKotlin
```

## Perubahan cara main

- Pintu rumah sekarang tombol **"Masuk"** (dulu pintu rumahmu = "Tidur", pintu warga = "Ketuk").
- Keluar: jalan menembus pintu, atau hadap pintu lalu tekan **"Keluar"**.
- Tidur sekarang lewat **kasur di dalam rumahmu**. Pagi hari pemain bangun di dalam rumah, di samping kasur.
- Bu Rumi dan Gaddiel ada di dalam rumahnya saat tidak sedang di kota. Bisa diajak bicara (ada sapaan khusus di rumah).
  Mulai 22:00 mereka tidur di kasur ("Zzz..."). Warga tidak keluar rumah selama pemain bertamu di rumahnya.
- Rumah Kepala Desa kosong (dia "bertugas di balai desa"), tapi perabotnya bisa dilihat.
- Simpan/muat ikut menyimpan posisi di dalam rumah (`"room"` di JSON simpanan).
- Hujan/salju di layar disembunyikan saat di dalam rumah.

## File yang diubah

| File | Isi |
|---|---|
| `game/Interior.kt` (baru) | `Furn`, `Use`, `Furniture`, `Interior`, `createInteriors()` dan tata letak 4 rumah |
| `game/Data.kt` | `NPC_BEDTIME`; `Npc.inMover/asleep/homeTimer`; `FarmMap.interiors/interiorOf()/interior()` |
| `game/GameState.kt` | `inside`, `sceneVersion`, masuk/keluar, tabrakan di dalam, fokus & aksi perabot, warga di rumah, bangun di rumah, simpan/muat. `knock()` dihapus |
| `gl/Rooms.kt` (baru) | Mesh interior: lantai, 4 dinding (penuh + versi rendah), kaca jendela, semua perabot dan benda dinding |
| `gl/GameRenderer.kt` | Gambar interior, cahaya dalam ruangan, kamera dalam, dinding yang menghalangi kamera diganti versi rendah, layar pudar saat pindah tempat, warga berbaring saat tidur |
| `game/GameScreen.kt` | `WeatherOverlay` tidak digambar saat `g.inside != null` |

## Koordinat ruangan

Lantai x `0 until w`, z `0 until h`. Dinding belakang z=0, kiri x=0, kanan x=w, depan z=h (pintu di kolom `doorX`).
Benda dinding memakai y=-1 (belakang), x=-1 (kiri), x=w (kanan). Pemain masuk di petak `(doorX, h-1)` menghadap ke dalam.

## Yang perlu dicek setelah bisa di-build

1. Masuk dan keluar keempat rumah; posisi keluar tepat di depan pintu.
2. Semua perabot yang punya tombol (Tidur, Baca, Nonton, Lihat, Buka, Duduk) memunculkan dialog yang benar.
3. Tidur di kasur -> laporan pagi -> bangun di dalam rumah.
4. Putar kamera di dalam: dinding di sisi kamera harus jadi rendah, tidak menutupi ruangan.
5. Kunjungi Bu Rumi/Gaddiel di luar jam kota, dan setelah 22:00 (posisi berbaring dan selimut mungkin perlu disetel: `drawOwner()` di GameRenderer, `lift`, skala `blanket`).
6. Simpan saat di dalam rumah, tutup aplikasi, lanjutkan: harus tetap di dalam rumah.
7. Setel rasa: jarak kamera dalam (`dist 6.6, height 5.0` di `updateCamera`), warna cahaya (`indoorLight()`).

## Catatan untuk sesi audio

- `knock()` sudah dihapus. Kalau mau bunyi pintu, pasang di `enterInterior()` / `exitInterior()` di GameState.
- Suara hujan sebaiknya dimatikan atau dikecilkan saat `inside != null`.
- Dua sesi sempat mengedit file yang sama. Pastikan perubahan interior di atas masih utuh setelah edit audio.
