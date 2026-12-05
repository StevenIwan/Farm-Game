# Rencana: Peletakan rumah kota diacak

Status: **SELESAI dan sudah diverifikasi jalan di perangkat sungguhan + emulator.**

Tujuan: TOWNHOUSE/SHOP/COTTAGE/BATAK (4 rumah kota) posisinya diacak setiap permainan baru
(dan dipulihkan dari simpanan saat "Lanjutkan"), bukan satu baris tetap. Rumah ladang
(HOUSE/STABLE/BARN), alun-alun, air mancur, silo, kolam TIDAK diubah (tetap statis).

## Implementasi (lihat desain lengkap di riwayat chat / diff kode)

1. `game/Data.kt`: `TOWN_ROW_X0/X1`, `TOWN_SIDEWALK_Y`, `TownSpec`/`TOWN_SPECS`, `TownSlot`
   (publik, dipakai GameState untuk simpan/muat), `TownLayout`, `isValidTownLayout`,
   `deriveTownExtras` (dekorasi celah + pohon belakang + jalan setapak, dijamin tidak
   bertabrakan karena tiap rumah punya slot X sendiri), `layoutTown()` (acak baru) dan
   `layoutTownFrom(saved)` (pulihkan). `Npc.homeX/homeY/area` jadi `var`. `FarmMap.buildings
   /interiors/decor` jadi `var ... private set`, `init{}` lama jadi `rebuild(town)`, ditambah
   `regenerateTown(saved)` dan `townSlots()`.
2. `game/GameState.kt`: `gaddiel`/`rumi` dikonstruksi dengan placeholder (0,0,Pen kosong),
   `mapVersion`, `syncTownNpcHomes()`/`townWanderPen()`, wrapper `regenerateTown()` (panggil
   map.regenerateTown + sync + mapVersion++), dipanggil di `newGameValues()`. `save()` tambah
   field `"town"`. `load()` baca `"town"` dan panggil `regenerateTown(slots)` sebelum restore
   posisi pemain.
3. `gl/GameRenderer.kt`: `builtMap`/`sMap` meniru pola `builtField`/`sField` yang sudah ada,
   supaya world mesh dibangun ulang saat `mapVersion` berubah (bukan cuma saat musim berganti).

## Verifikasi yang sudah dilakukan

- `gradlew :app:compileDebugKotlin` -> BUILD SUCCESSFUL (setelah fix 5 error exhaustive-when
  milik pekerjaan tambang/beliung sesi lain, tidak terkait kerjaan ini - base sebelum mulai).
- Dipasang & dijalankan di HP fisik (SM-A528B) yang sedang aktif dipakai - cuma dibaca
  (logcat, file simpanan), TIDAK disentuh lewat input simulasi supaya tidak mengganggu sesi
  pemilik HP. File simpanan menunjukkan tata letak valid: SHOP x30y4, TOWNHOUSE x37y5,
  COTTAGE x45y4, BATAK x51y6 (urutan dan jarak beda dari baris lama, tidak ada crash).
- Dipasang & diuji interaktif penuh di emulator Pixel_9_Pro_XL (aman, bukan perangkat orang):
  - "Main Baru" 2x menghasilkan 2 tata letak acak BERBEDA dan valid (dicek lewat
    `adb run-as ... cat shared_prefs/farm_save.xml`): SHOP x30y4/TOWNHOUSE x37y5/COTTAGE
    x45y4/BATAK x51y6, lalu SHOP x31y1/BATAK x37y3/COTTAGE x42y7/TOWNHOUSE x49y5. Keduanya
    sum-check pas (total lebar + gap = 27 = lebar baris kota) dan tidak tumpang tindih.
  - Screenshot title screen (kamera orbit) menunjukkan rumah kota di ketinggian/posisi
    berbeda-beda (BATAK, SHOP, COTTAGE, TOWNHOUSE tidak lagi satu baris lurus seragam),
    alun-alun+air mancur+bangku+pot bunga tetap di tempat yang sama, ladang (rumah/kandang
    kuda/kandang sapi/silo) tetap di tempat yang sama.
  - "Lanjutkan" lalu tombol Home (trigger onPause->save) lalu cek ulang file simpanan:
    field "town" PERSIS SAMA seperti sebelum dimuat -> load() memulihkan tata letak yang
    sama, bukan mengacak ulang. Posisi pemain (px/pz) juga pulih benar (4.5,5.5 sesuai
    simpanan sebelum berjalan).
  - Tidak ada FATAL/crash di logcat selama semua pengujian di atas (satu insiden proses
    HarvestMoon "lowmemorykiller" karena beban RAM host menjalankan 2 device + emulator
    sekaligus - bukan bug kode, hanya tekanan memori lingkungan uji).
- Tool Beliung (pickaxe) dan Pancing (fishing rod) ikut tampil benar di toolbar in-game -
  mengonfirmasi error exhaustive-when dari sesi tambang/beliung sudah beres sebelumnya dan
  tidak ada regresi dari perubahan ini.

## Yang sengaja TIDAK diubah (di luar scope)

Rumah ladang, alun-alun+air mancur, silo, kolam, tambang, hutan, sungai, danau, pemandian,
NPC Pak Darmo (tidak punya rumah/Building) - semua terkonfirmasi independen dari posisi
rumah kota lewat context-gatherer di awal sesi ini, dan terbukti tetap utuh di semua
screenshot verifikasi di atas.
