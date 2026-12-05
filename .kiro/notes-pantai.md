# Rencana: Pantai Karang + memancing

Tata letak (MAP_W 56, MAP_H 30 -> 52, harus genap):
- Lembah lama: baris 0..29 (VALLEY_H = 30). Celah pohon di baris 29, x 11..13.
- Jalan hutan: x 6..19, baris 30..39 (pohon di kolom 6 dan 19).
- Pantai: x 0..33, baris 40..45 (baris 40 = pohon kecuali bukaan x 7..18; pasir 41..45; batu di kolom 0 dan 33).
- Laut mulai baris 46 (SEA_ROW). Dermaga x 22..23, baris 46..50.
- Petak di luar daratan dan di atas laut = WILD (bukit berhutan, tidak bisa dilewati).
- Indeks petak (y * MAP_W + x) tidak berubah -> simpanan lama tetap cocok.

Langkah:
1. Data.kt: konstanta, Terrain baru (SAND, SEA, PIER, ROCK, WILD), Tool.ROD, Item ikan, enum Fish, peta baru, papan nama.
2. GameState.kt: status memancing (CAST/WAIT/BITE/CATCH), aksi, petunjuk, anjing hanya di lembah, cangkul hanya di ladang, buang petak ladang di tanah non-rumput saat load.
3. MeshBuilder.kt: byte atas warna = alpha per-vertex.
4. Gpu.kt: shader mode 4 = laut (ombak + normal per-piksel + fresnel).
5. World.kt: tinggi tanah pesisir, dasar laut, permukaan laut, pasir, kelapa, batu, dermaga, perahu, gubuk nelayan, pulau.
6. Characters.kt + GameRenderer.kt: joran, senar, pelampung, ikan diangkat, pose memancing.
7. GameScreen.kt: ikon joran.
8. Build: gradlew assembleDebug.
