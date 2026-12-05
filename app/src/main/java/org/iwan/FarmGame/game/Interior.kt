package org.iwan.FarmGame.game

/**
 * Bagian dalam rumah. Lantai ruangan memakai petak sendiri: x 0 until w, y 0 until h.
 * Dinding belakang di y = 0, dinding depan (berpintu di kolom [doorX]) di y = h.
 * Benda dinding (jendela, lukisan, kalender) diletakkan di y = -1 (belakang), x = -1 (kiri), atau x = w (kanan).
 */
enum class Furn(val solid: Boolean = true, val onWall: Boolean = false) {
    BED, NIGHTSTAND, BOOKSHELF, CUPBOARD, TROPHY_CASE, COUNTER, STOVE, TABLE, COFFEE_TABLE,
    CHAIR, ARMCHAIR, SOFA, ROCKING_CHAIR, DESK, TV, CHEST, PLANT, FLAG, BASKET, HEARTH,
    ULOS_RACK, DRUMS,
    RUG(solid = false), MAT(solid = false),
    WINDOW(false, true), CALENDAR(false, true), CLOCK(false, true), PAINTING(false, true),
    PHOTO(false, true), GORGA(false, true), HASAPI(false, true)
}

/** Apa yang terjadi saat perabot dipakai. INFO menampilkan [Furniture.lines]. */
enum class Use { INFO, SLEEP, CROP_GUIDE, TV, CALENDAR }

/** Perabot menempati w x h petak. [facing] adalah arah muka perabot (DOWN = menghadap pintu). */
class Furniture(
    val kind: Furn,
    val x: Int,
    val y: Int,
    val w: Int = 1,
    val h: Int = 1,
    val facing: Dir = Dir.DOWN,
    val hint: String? = null,
    val title: String? = null,
    val lines: List<String> = emptyList(),
    val use: Use = Use.INFO
) {
    fun covers(tx: Int, ty: Int) = tx in x until x + w && ty in y until y + h
}

class Interior(
    val id: String,
    val building: Building,
    val w: Int,
    val h: Int,
    val doorX: Int,
    val items: List<Furniture>,
    val ownerId: String? = null,
    /** Tempat pemilik berdiri saat di rumah. */
    val ownerX: Int = 0,
    val ownerY: Int = 0,
    /** Tempat pemain bangun pagi (hanya rumah pemain). */
    val wakeX: Int = 0,
    val wakeY: Int = 0
) {
    private val solid = BooleanArray(w * h)

    init {
        for (f in items) {
            if (!f.kind.solid) continue
            for (x in f.x until f.x + f.w) for (y in f.y until f.y + f.h) {
                if (x in 0 until w && y in 0 until h) solid[y * w + x] = true
            }
        }
        require(walkable(doorX, h - 1)) { "Petak pintu $id tertutup perabot" }
    }

    fun walkable(x: Int, y: Int): Boolean = x in 0 until w && y in 0 until h && !solid[y * w + x]

    /** Petak di luar dinding depan, tepat di lubang pintu. */
    fun isExit(x: Int, y: Int) = x == doorX && y == h

    /** Petak keset di depan pintu, di dalam ruangan. */
    fun isDoorway(x: Int, y: Int) = x == doorX && y == h - 1

    fun itemAt(x: Int, y: Int): Furniture? = items.firstOrNull { it.hint != null && it.covers(x, y) }

    val bed: Furniture? = items.firstOrNull { it.kind == Furn.BED }

    /** Petak di luar rumah, tepat di depan pintu. */
    val outX: Int get() = building.doorX
    val outY: Int get() = building.y + building.h
}

private fun f(
    kind: Furn, x: Int, y: Int, w: Int = 1, h: Int = 1, facing: Dir = Dir.DOWN,
    hint: String? = null, title: String? = null, lines: Array<String> = emptyArray(), use: Use = Use.INFO
) = Furniture(kind, x, y, w, h, facing, hint, title, lines.toList(), use)

fun createInteriors(buildings: List<Building>): List<Interior> = buildings.mapNotNull { b ->
    when (b.kind) {
        Building.Kind.HOUSE -> homeInterior(b)
        Building.Kind.TOWNHOUSE -> chiefInterior(b)
        Building.Kind.COTTAGE -> rumiInterior(b)
        Building.Kind.BATAK -> gaddielInterior(b)
        else -> null
    }
}

private fun homeInterior(b: Building) = Interior(
    "home", b, w = 8, h = 6, doorX = 3, wakeX = 1, wakeY = 1,
    items = listOf(
        f(Furn.BED, 0, 0, 1, 2, hint = "Tidur", use = Use.SLEEP),
        f(Furn.NIGHTSTAND, 1, 0),
        f(Furn.BOOKSHELF, 2, 0, hint = "Baca", title = "Rak Buku", use = Use.CROP_GUIDE),
        f(Furn.WINDOW, 3, -1, 2, 1),
        f(Furn.COUNTER, 5, 0, 2, 1, hint = "Lihat", title = "Dapur",
            lines = arrayOf("Dapur kecilmu. Ada beras, garam, dan sebotol kecap.", "Urusan masak bisa menunggu. Ladang lebih dulu!")),
        f(Furn.STOVE, 7, 0, hint = "Lihat", title = "Kompor",
            lines = arrayOf("Kompor tua peninggalan pemilik ladang sebelumnya. Masih bisa dipakai.")),
        f(Furn.TABLE, 5, 2, 2, 1, hint = "Lihat", title = "Meja Makan",
            lines = arrayOf("Sekeranjang buah di atas meja makan. Sederhana, tapi rumah jadi terasa hangat.")),
        f(Furn.CHAIR, 4, 2, facing = Dir.RIGHT),
        f(Furn.CHAIR, 7, 2, facing = Dir.LEFT),
        f(Furn.RUG, 1, 2, 3, 3),
        f(Furn.TV, 0, 3, facing = Dir.RIGHT, hint = "Nonton", use = Use.TV),
        f(Furn.CALENDAR, -1, 2, hint = "Lihat", use = Use.CALENDAR),
        f(Furn.PAINTING, -1, 4, hint = "Lihat", title = "Lukisan",
            lines = arrayOf("Lukisan ladang ini di masa jayanya. Suatu hari ladangmu pasti seindah ini.")),
        f(Furn.CHEST, 0, 5, facing = Dir.RIGHT, hint = "Buka", title = "Peti Kayu",
            lines = arrayOf("Isinya topi jerami cadangan, sarung tangan, dan catatan tua tentang ladang ini.")),
        f(Furn.PLANT, 7, 5),
        f(Furn.WINDOW, 8, 2, 1, 2),
        f(Furn.CLOCK, 8, 4)
    )
)

private fun chiefInterior(b: Building) = Interior(
    "kades", b, w = 9, h = 6, doorX = 4,
    items = listOf(
        f(Furn.TROPHY_CASE, 0, 0, 2, 1, hint = "Lihat", title = "Lemari Pajangan",
            lines = arrayOf("Lemari pajangan penuh piala dan piagam.", "Juara Lomba Desa Terbersih tiga tahun berturut-turut! Kepala Desa pasti bangga.")),
        f(Furn.WINDOW, 2, -1),
        f(Furn.DESK, 3, 0, 2, 1, hint = "Lihat", title = "Meja Kerja",
            lines = arrayOf(
                "Meja kerja Kepala Desa penuh berkas, stempel, dan buku tamu.",
                "Ada secarik catatan: \"Sedang bertugas di balai desa. Tamu silakan duduk dulu.\""
            )),
        f(Furn.PAINTING, 3, -1, 2, 1),
        f(Furn.BOOKSHELF, 6, 0, hint = "Baca", title = "Rak Buku",
            lines = arrayOf(
                "Buku sejarah desa, peraturan desa, dan arsip hasil panen.",
                "Di salah satu halaman tertulis: \"Lembah Pelangi dulu terkenal dengan labu raksasanya.\""
            )),
        f(Furn.WINDOW, 7, -1),
        f(Furn.FLAG, 8, 0, hint = "Lihat", title = "Bendera", lines = arrayOf("Sang Merah Putih berdiri tegak di sudut ruangan.")),
        f(Furn.RUG, 0, 2, 4, 3),
        f(Furn.SOFA, 1, 2, 2, 1, hint = "Duduk", title = "Kursi Tamu",
            lines = arrayOf("Kursi tamu dari kayu jati dengan bantalan empuk. Kamu duduk sebentar.")),
        f(Furn.COFFEE_TABLE, 1, 3, 2, 1, hint = "Lihat", title = "Meja Tamu",
            lines = arrayOf("Ada toples kue nastar dan teh manis di meja. Sepertinya disiapkan untuk tamu.", "Rasanya tidak sopan mengambil tanpa izin.")),
        f(Furn.ARMCHAIR, 0, 3, facing = Dir.RIGHT),
        f(Furn.ARMCHAIR, 3, 3, facing = Dir.LEFT),
        f(Furn.PHOTO, -1, 1, hint = "Lihat", title = "Foto",
            lines = arrayOf("Foto Kepala Desa bersama warga saat panen raya. Semua tersenyum lebar.")),
        f(Furn.PLANT, 0, 5),
        f(Furn.PLANT, 8, 5),
        f(Furn.WINDOW, 9, 2, 1, 2),
        f(Furn.CLOCK, 9, 4)
    )
)

private fun rumiInterior(b: Building) = Interior(
    "rumi", b, w = 8, h = 6, doorX = 3, ownerId = "rumi", ownerX = 5, ownerY = 2,
    items = listOf(
        f(Furn.BED, 0, 0, 1, 2, hint = "Lihat", title = "Tempat Tidur",
            lines = arrayOf("Tempat tidur Bu Rumi, dengan selimut perca yang dijahitnya sendiri.")),
        f(Furn.NIGHTSTAND, 1, 0),
        f(Furn.WINDOW, 2, -1),
        f(Furn.CUPBOARD, 3, 0, 2, 1, hint = "Lihat", title = "Lemari Piring",
            lines = arrayOf("Piring dan cangkir porselen tersusun rapi. Cangkir bergambar bunga itu yang paling sering dipakai.")),
        f(Furn.WINDOW, 5, -1),
        f(Furn.COUNTER, 6, 0, hint = "Lihat", title = "Dapur", lines = arrayOf("Wangi teh melati tercium dari dapur Bu Rumi.")),
        f(Furn.STOVE, 7, 0, hint = "Lihat", title = "Kompor", lines = arrayOf("Ceret di atas kompor masih hangat.")),
        f(Furn.RUG, 1, 1, 4, 3),
        f(Furn.TABLE, 2, 2, 2, 1, hint = "Lihat", title = "Meja Makan",
            lines = arrayOf("Teko teh dan dua cangkir di atas taplak renda. Bu Rumi suka menjamu tamu.")),
        f(Furn.CHAIR, 1, 2, facing = Dir.RIGHT),
        f(Furn.CHAIR, 4, 2, facing = Dir.LEFT),
        f(Furn.ROCKING_CHAIR, 6, 3, facing = Dir.LEFT, hint = "Lihat", title = "Kursi Goyang",
            lines = arrayOf("Kursi goyang kesayangan Bu Rumi. Di sinilah dia merajut setiap sore.")),
        f(Furn.BASKET, 7, 3, hint = "Lihat", title = "Keranjang Rajut",
            lines = arrayOf("Gulungan benang warna-warni dan jarum rajut. Sepertinya Bu Rumi sedang membuat syal.")),
        f(Furn.PAINTING, -1, 3, hint = "Lihat", title = "Lukisan",
            lines = arrayOf("Lukisan bunga anggrek bulan. Kata Bu Rumi, dia melukisnya waktu masih muda.")),
        f(Furn.PLANT, 0, 5),
        f(Furn.PLANT, 7, 5),
        f(Furn.CLOCK, 8, 1),
        f(Furn.WINDOW, 8, 4)
    )
)

private fun gaddielInterior(b: Building) = Interior(
    "gaddiel", b, w = 8, h = 6, doorX = 4, ownerId = "gaddiel", ownerX = 5, ownerY = 3,
    items = listOf(
        f(Furn.ULOS_RACK, 0, 0, 2, 1, hint = "Lihat", title = "Ulos",
            lines = arrayOf("Kain ulos tergantung rapi: ada ulos ragi hotang dan ulos sadum.", "Di adat Batak, ulos diberikan sebagai tanda kasih dan berkat.")),
        f(Furn.GORGA, 2, -1, hint = "Lihat", title = "Gorga",
            lines = arrayOf(
                "Rumah adat Batak dengan atap melengkung tinggi dan ukiran gorga merah, putih, dan hitam.",
                "Gorga dipahat dan dicat dengan tangan. Kata Gaddiel, setiap motifnya punya makna."
            )),
        f(Furn.CHEST, 3, 0, 2, 1, hint = "Lihat", title = "Hombung",
            lines = arrayOf("Hombung, peti kayu besar berukir tempat menyimpan barang berharga keluarga.")),
        f(Furn.DRUMS, 5, 0, hint = "Lihat", title = "Taganing",
            lines = arrayOf("Taganing, deretan gendang khas Batak. Gaddiel sering memainkannya saat pesta adat.")),
        f(Furn.HASAPI, 6, -1, hint = "Lihat", title = "Hasapi",
            lines = arrayOf("Hasapi, kecapi dua senar khas Batak. Bunyinya merdu sekali.")),
        f(Furn.BED, 7, 0, 1, 2, hint = "Lihat", title = "Tempat Tidur",
            lines = arrayOf("Kasur tipis Gaddiel, dengan ulos sebagai selimut.")),
        f(Furn.MAT, 1, 2, 2, 2),
        f(Furn.HEARTH, 3, 2, hint = "Lihat", title = "Tungku",
            lines = arrayOf("Dapur tradisional dengan tiga batu tungku. Periuk di atasnya berisi arsik ikan mas yang wangi.")),
        f(Furn.WINDOW, -1, 3),
        f(Furn.WINDOW, 8, 3),
        f(Furn.PLANT, 0, 5),
        f(Furn.PLANT, 7, 5)
    )
)
