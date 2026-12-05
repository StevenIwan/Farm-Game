package org.iwan.FarmGame.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign
import kotlin.random.Random

// Peta: ladang di barat (x < TOWN_X), kota di timur, tambang di selatan kota, lalu hutan, sungai,
// danau, dan pemandian air panas di selatan lembah. Ukuran harus genap.
// Wilayah baru selalu ditambahkan sebagai baris di bawah, jadi MAP_W tetap dan indeks petak lama tetap sama.
const val MAP_W = 56
const val MAP_H = 52
const val TOWN_X = 27

/** Tinggi lembah lama (ladang, kota, tambang). Baris VALLEY_H ke bawah adalah wilayah selatan. */
const val VALLEY_H = 38

// Jalan setapak dari ladang menembus hutan ke selatan, menyeberangi sungai lewat jembatan.
const val TRAIL_X = 22
const val RIVER_Y0 = 40
const val RIVER_Y1 = 42

// Danau berbentuk elips dengan dermaga di sisi utara.
const val LAKE_CX = 10.5f
const val LAKE_CZ = 47f
const val LAKE_RX = 5f
const val LAKE_RZ = 3.2f
const val PIER_X = 10
const val PIER_Y0 = 44
const val PIER_Y1 = 46

// Pemandian air panas 3x3 petak.
const val SPRING_X0 = 44
const val SPRING_X1 = 46
const val SPRING_Y0 = 45
const val SPRING_Y1 = 47

const val FISH_STAMINA = 2
const val FORAGE_PER_DAY = 7
const val RIDE_SPEED = 6f
const val RIDE_RADIUS = .4f

// Tambang batu: lantai x MINE_X0..MINE_X1, y MINE_Y0..MINE_Y1, tebing di baris MINE_CLIFF_Y.
const val MINE_CLIFF_Y = VALLEY_H - 1
const val MINE_X0 = 33
const val MINE_X1 = 49
const val MINE_Y0 = 30
const val MINE_Y1 = 36
/** Jalan dari alun-alun ke tambang, juga letak mulut gua di tebing. */
const val MINE_PATH_X = 41
const val MINE_STAMINA = 3

// Lapak pedagang hasil tambang (2 petak) di sudut barat laut tambang, menghadap selatan.
const val STALL_X = 38
const val STALL_Y = 30
const val MERCHANT_OPEN = 9 * 60
const val MERCHANT_CLOSE = 17 * 60
const val MERCHANT_NAME = "Pak Wiryo"

/** Minggu berjalan terus sejak Hari 1 Tahun 1 (Senin). */
val WEEKDAYS = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

const val DAY_START = 6 * 60
const val DAY_END = 24 * 60
const val GAME_MIN_PER_SEC = 4f
const val DAYS_PER_SEASON = 10
const val MAX_STAMINA = 100
const val CAN_CAPACITY = 20
const val FODDER_PRICE = 10
const val SHOP_OPEN = 9 * 60
const val SHOP_CLOSE = 17 * 60
/** Warga yang ada di rumah tidur di kasurnya mulai jam ini. */
const val NPC_BEDTIME = 22 * 60
const val START_X = 4
const val START_Y = 5
const val PLAYER_SPEED = 3.2f
const val PLAYER_RADIUS = 0.28f

const val POND_X0 = 2
const val POND_X1 = 4
const val POND_Y0 = 14
const val POND_Y1 = 16

// Rumah anjing di sebelah kanan rumah pemain; anjing tidur di petak depannya.
const val DOGHOUSE_X = 7
const val DOGHOUSE_Y = 3

class Pen(val x1: Int, val y1: Int, val x2: Int, val y2: Int) {
    fun contains(x: Int, y: Int) = x in x1..x2 && y in y1..y2
}

/** Bagian dalam pagar (pagar ada di sekelilingnya). */
val COW_PEN = Pen(17, 6, 21, 8)
val HORSE_PEN = Pen(10, 6, 13, 8)

// Ladang: hanya petak di dalam area ini yang bisa dicangkul. Pojok barat lautnya tetap di
// selatan jalan utama; setiap perluasan menambah petak ke timur dan ke selatan.
// Ukuran terbesar (14x14 = x 7..20, y 12..25) hanya berisi rumput. Kalau menambah tingkat,
// pastikan areanya tidak menabrak kolam, pohon, atau dekorasi.
const val FIELD_X = 7
const val FIELD_Y = 12

/** Panjang sisi ladang pada satu tingkat dan ongkos perluasan ke tingkat itu di Toko Pak Danu. */
class FieldLevel(val size: Int, val price: Int)

val FIELD_LEVELS = listOf(
    FieldLevel(10, 0),
    FieldLevel(12, 1500),
    FieldLevel(14, 3000)
)

fun fieldArea(level: Int): Pen {
    val s = FIELD_LEVELS[level.coerceIn(0, FIELD_LEVELS.lastIndex)].size
    return Pen(FIELD_X, FIELD_Y, FIELD_X + s - 1, FIELD_Y + s - 1)
}

enum class Season(val label: String) {
    SPRING("Semi"),
    SUMMER("Panas"),
    AUTUMN("Gugur"),
    WINTER("Dingin");

    fun next(): Season = entries[(ordinal + 1) % entries.size]
}

enum class Weather(val label: String) {
    SUNNY("Cerah"),
    RAIN("Hujan"),
    SNOW("Salju")
}

enum class Dir(val dx: Int, val dy: Int) {
    UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0)
}

enum class Tool(val label: String) {
    HAND("Tangan"),
    HOE("Cangkul"),
    CAN("Siram"),
    SEEDS("Benih"),
    FODDER("Pakan"),
    PICKAXE("Beliung"),
    ROD("Pancing")
}

enum class ItemKind(val label: String) {
    FARM("Hasil ladang"),
    ORE("Hasil tambang"),
    FISH("Ikan"),
    FORAGE("Hasil hutan"),
    JUNK("Barang bekas")
}

/**
 * [price] adalah harga kotak kiriman. Untuk hasil tambang ([ore]) adalah harga beli
 * pedagang; hasil tambang tidak bisa dikirim lewat kotak.
 */
enum class Item(val label: String, val price: Int, val kind: ItemKind = ItemKind.FARM, val rgb: Int = 0) {
    TURNIP("Lobak", 60),
    POTATO("Kentang", 90),
    TOMATO("Tomat", 70),
    CORN("Jagung", 100),
    SWEET_POTATO("Ubi", 80),
    PUMPKIN("Labu", 250),
    MILK("Susu", 100),
    MILK_GOOD("Susu Super", 180),
    COAL("Batu Bara", 15, ItemKind.ORE, 0x2B2A2E),
    COPPER("Bijih Tembaga", 25, ItemKind.ORE, 0xD9803A),
    IRON("Bijih Besi", 40, ItemKind.ORE, 0x7D8A9C),
    SILVER("Bijih Perak", 70, ItemKind.ORE, 0xE8EEF4),
    GOLD("Bijih Emas", 130, ItemKind.ORE, 0xF2C230),
    AKIK("Batu Akik", 350, ItemKind.ORE, 0xB3264F),
    NILA("Ikan Nila", 60, ItemKind.FISH, 0x8E9AA6),
    LELE("Lele", 75, ItemKind.FISH, 0x5A5048),
    IKAN_MAS("Ikan Mas", 90, ItemKind.FISH, 0xE8A33A),
    GABUS("Ikan Gabus", 120, ItemKind.FISH, 0x56603E),
    SIDAT("Sidat", 240, ItemKind.FISH, 0x6A5A3A),
    IKAN_BATAK("Ikan Batak", 320, ItemKind.FISH, 0xC9CFD6),
    BOOT("Sepatu Butut", 5, ItemKind.JUNK, 0x5A3A22),
    FERN("Pakis", 30, ItemKind.FORAGE, 0x5E9E43),
    BAMBOO("Rebung", 55, ItemKind.FORAGE, 0xC9B26A),
    BERRY("Arbei Hutan", 40, ItemKind.FORAGE, 0xD8382E),
    TELANG("Bunga Telang", 45, ItemKind.FORAGE, 0x3A4FC9),
    MUSHROOM("Jamur Kuping", 65, ItemKind.FORAGE, 0x7A5A3E),
    KEMIRI("Kemiri", 40, ItemKind.FORAGE, 0xE8DCC0),
    GINGER("Jahe Liar", 70, ItemKind.FORAGE, 0xD9B06A),
    KUNYIT("Kunyit", 55, ItemKind.FORAGE, 0xE8902A);

    val ore: Boolean get() = kind == ItemKind.ORE
}

/** Bobot peluang isi setiap batu tambang. */
val ORE_TABLE = listOf(
    Item.COAL to 30, Item.COPPER to 30, Item.IRON to 20,
    Item.SILVER to 12, Item.GOLD to 6, Item.AKIK to 2
)

/** Air yang bisa dipancing. Kolam dan danau membeku di musim dingin, sungai tidak. */
fun fishTable(t: Terrain, s: Season): List<Pair<Item, Int>> = when (t) {
    Terrain.POND -> listOf(Item.NILA to 50, Item.LELE to 38, Item.BOOT to 12)
    Terrain.RIVER -> buildList {
        add(Item.LELE to 30); add(Item.GABUS to 28); add(Item.NILA to 18); add(Item.BOOT to 12)
        if (s == Season.AUTUMN || s == Season.WINTER) add(Item.SIDAT to 12)
    }
    Terrain.LAKE -> buildList {
        add(Item.IKAN_MAS to 40); add(Item.NILA to 28); add(Item.GABUS to 12); add(Item.BOOT to 10)
        add(Item.IKAN_BATAK to if (s == Season.SUMMER) 9 else 5)
    }
    else -> emptyList()
}

fun isFishWater(t: Terrain) = t == Terrain.POND || t == Terrain.RIVER || t == Terrain.LAKE

/** Hasil hutan yang bisa muncul di titik pungut, menurut musim (dengan bobot peluang). */
val FORAGE_TABLE = mapOf(
    Season.SPRING to listOf(Item.FERN to 3, Item.BAMBOO to 2),
    Season.SUMMER to listOf(Item.BERRY to 3, Item.TELANG to 2),
    Season.AUTUMN to listOf(Item.MUSHROOM to 3, Item.KEMIRI to 2),
    Season.WINTER to listOf(Item.GINGER to 2, Item.KUNYIT to 3)
)

/** Selera hadiah tiap warga. Barang lain dianggap biasa saja. */
class Taste(val loved: Set<Item>, val liked: Set<Item>, val disliked: Set<Item>)

val TASTES = mapOf(
    "gaddiel" to Taste(
        setOf(Item.IKAN_BATAK, Item.IKAN_MAS),
        setOf(Item.GABUS, Item.NILA, Item.CORN, Item.POTATO, Item.GINGER),
        setOf(Item.BOOT, Item.TELANG)
    ),
    "rumi" to Taste(
        setOf(Item.MILK_GOOD, Item.PUMPKIN, Item.TELANG),
        setOf(Item.MILK, Item.TOMATO, Item.BERRY, Item.FERN, Item.TURNIP),
        setOf(Item.BOOT, Item.COAL, Item.LELE)
    ),
    "darmo" to Taste(
        setOf(Item.SWEET_POTATO, Item.MUSHROOM),
        setOf(Item.CORN, Item.KEMIRI, Item.BAMBOO, Item.GINGER),
        setOf(Item.BOOT, Item.NILA)
    )
)

// Petak air ditentukan dari tata letak, bukan dari isi peta, supaya tinggi tanah bisa dihitung tanpa FarmMap.
// Sungai dianggap mengalir terus di luar peta.
fun inLake(x: Int, y: Int): Boolean {
    val dx = (x + .5f - LAKE_CX) / LAKE_RX
    val dz = (y + .5f - LAKE_CZ) / LAKE_RZ
    return dx * dx + dz * dz < 1f
}

fun inRiver(y: Int) = y in RIVER_Y0..RIVER_Y1
fun inSpring(x: Int, y: Int) = x in SPRING_X0..SPRING_X1 && y in SPRING_Y0..SPRING_Y1
fun waterTile(x: Int, y: Int): Boolean =
    inRiver(y) || inLake(x, y) || inSpring(x, y) || (x in POND_X0..POND_X1 && y in POND_Y0..POND_Y1)

enum class CropType(
    val label: String,
    val season: Season,
    val seedPrice: Int,
    val growDays: Int,
    val regrowDays: Int,
    val produce: Item,
    val rgb: Int
) {
    TURNIP("Lobak", Season.SPRING, 20, 4, 0, Item.TURNIP, 0xF2EEE4),
    POTATO("Kentang", Season.SPRING, 30, 6, 0, Item.POTATO, 0xB98A52),
    TOMATO("Tomat", Season.SUMMER, 40, 7, 3, Item.TOMATO, 0xE0392B),
    CORN("Jagung", Season.SUMMER, 50, 9, 3, Item.CORN, 0xF2C933),
    SWEET_POTATO("Ubi", Season.AUTUMN, 30, 5, 0, Item.SWEET_POTATO, 0x9C4F8F),
    PUMPKIN("Labu", Season.AUTUMN, 80, 10, 0, Item.PUMPKIN, 0xE8822A)
}

enum class Terrain(val walkable: Boolean) {
    GRASS(true),
    PATH(true),
    PLAZA(true),
    POND(false),
    TREE(false),
    FENCE(false),
    BUILDING(false),
    HOUSE_DOOR(false),
    SHOP_DOOR(false),
    DOOR(false),
    BIN(false),
    DECOR(false),
    /** Lantai berbatu tambang. Batu yang belum dipecah menghalangi lewat (dicek di GameState). */
    MINE(true),
    CLIFF(false),
    STALL(false),
    LAKE(false),
    RIVER(false),
    SPRING(false),
    /** Jembatan kayu di atas sungai dan dermaga di atas danau. */
    BRIDGE(true),
    PIER(true)
}

enum class Decor { HAY, LOGS, BUSH, SIGN, LAMP, BENCH, FLOWERBED, DOGHOUSE, MINECART, RUBBLE, LANTERN }

class Plot {
    var tilled = false
    var watered = false
    var crop: CropType? = null
    var age = 0
    var ready = false
    var dead = false

    fun clearCrop() {
        crop = null
        age = 0
        ready = false
        dead = false
    }
}

/** Posisi berbasis petak dengan gerak halus antar petak (hewan ternak dan warga). */
class Mover(startX: Int, startY: Int, private val speed: Float) {
    var tileX = startX
    var tileY = startY
    var targetX = startX
    var targetY = startY
    var x = startX.toFloat()
    var y = startY.toFloat()
    var facing = Dir.DOWN
    var walkPhase = 0f

    val moving: Boolean get() = targetX != tileX || targetY != tileY

    fun start(d: Dir) {
        facing = d
        targetX = tileX + d.dx
        targetY = tileY + d.dy
    }

    fun update(dt: Float) {
        if (!moving) return
        val step = speed * dt
        walkPhase += step
        val dx = targetX - x
        val dy = targetY - y
        if (abs(dx) + abs(dy) <= step) {
            x = targetX.toFloat()
            y = targetY.toFloat()
            tileX = targetX
            tileY = targetY
        } else {
            x += dx.sign * step
            y += dy.sign * step
        }
    }

    fun occupies(tx: Int, ty: Int): Boolean =
        (tileX == tx && tileY == ty) || (targetX == tx && targetY == ty)

    fun teleport(tx: Int, ty: Int) {
        tileX = tx; tileY = ty
        targetX = tx; targetY = ty
        x = tx.toFloat(); y = ty.toFloat()
    }
}

/** Pemain bergerak bebas. Koordinat dunia: pusat petak (x, y) ada di (x + 0.5, y + 0.5). */
class Player {
    var x = START_X + .5f
    var z = START_Y + .5f
    var fx = 0f
    var fz = 1f
    var yaw = 0f
    var moving = false
    var walkPhase = 0f

    val tileX: Int get() = floor(x).toInt()
    val tileZ: Int get() = floor(z).toInt()

    fun place(tx: Int, tz: Int) {
        x = tx + .5f; z = tz + .5f
        fx = 0f; fz = 1f; yaw = 0f
        moving = false
    }
}

/** Hewan di dalam pagar (sapi, kuda). */
class Animal(val name: String, val pen: Pen, val homeX: Int, val homeY: Int, speed: Float) {
    val mover = Mover(homeX, homeY, speed)
    var affection = 10
    var fedToday = false
    var milkReady = false
    var brushedToday = false
    var wanderTimer = 2f

    fun reset() {
        mover.teleport(homeX, homeY)
        affection = 10
        fedToday = false
        milkReady = false
        brushedToday = false
    }
}

/** Anjing peliharaan yang bergerak bebas dan mengikuti pemain di ladang. */
class Dog {
    val name = "Kopi"
    val homeX = DOGHOUSE_X + .5f
    val homeZ = DOGHOUSE_Y + 1.55f
    var x = homeX
    var z = homeZ
    var yaw = 0f
    var moving = false
    var walkPhase = 0f
    var sleeping = false
    var goalX = homeX
    var goalZ = homeZ
    var timer = 0f
    var affection = 10
    var pettedToday = false

    fun goHome() {
        x = homeX; z = homeZ; yaw = 0f
        goalX = homeX; goalZ = homeZ
        moving = false
    }
}

/** Warga kota dengan jadwal harian dan area jalan-jalan. */
class Npc(
    val id: String,
    val name: String,
    /** Posisi dan area jalan-jalan di luar rumah. Untuk warga yang rumahnya di kota (gaddiel,
     * rumi), nilainya disinkronkan ulang tiap tata letak kota diacak - lihat syncTownNpcHomes()
     * di GameState. */
    initHomeX: Int,
    initHomeY: Int,
    initArea: Pen,
    val fromHour: Int,
    val toHour: Int,
    val outInRain: Boolean,
    speed: Float,
    /** Warga yang tidak berjalan-jalan dan selalu kembali menghadap arah ini (misalnya ke danau). */
    val idleFacing: Dir? = null
) {
    var homeX: Int = initHomeX
    var homeY: Int = initHomeY
    var area: Pen = initArea
    val mover = Mover(homeX, homeY, speed)
    /** Visible = sedang di kota. Saat tidak terlihat, warga ada di dalam rumahnya (koordinat ruangan). */
    var visible = false
    val inMover = Mover(0, 0, speed * .6f)
    var asleep = false
    var homeTimer = 1f
    var friendship = 0
    var talkedToday = false
    var giftedToday = false
    var wanderTimer = 1f

    fun reset() {
        mover.teleport(homeX, homeY)
        visible = false
        asleep = false
        friendship = 0
        talkedToday = false
        giftedToday = false
    }
}

class Building(
    val kind: Kind,
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
    val doorX: Int,
    val label: String,
    val ownerId: String? = null
) {
    enum class Kind { HOUSE, BARN, STABLE, SHOP, TOWNHOUSE, COTTAGE, BATAK }
}

// ---------------------------------------------------------------- tata letak kota (acak)

// Baris rumah kota: dari pembatas ladang sampai pohon tepi timur, menghadap trotoar baris 10
// (jalan utama ada di baris 11). Rumah selalu menghadap selatan (pintu di baris bawah
// footprint-nya) karena fungsi render di World.kt (house/shop/stable/rumahBolon) mengasumsikan itu.
const val TOWN_ROW_X0 = TOWN_X + 1
const val TOWN_ROW_X1 = MAP_W - 2
const val TOWN_SIDEWALK_Y = 10
private const val TOWN_GAP_MIN = 2

/** Ukuran dan identitas satu rumah kota. Posisinya (x,y) diacak; sisanya tetap. */
private class TownSpec(val kind: Building.Kind, val w: Int, val h: Int, val doorOffset: Int, val label: String, val ownerId: String?)

private val TOWN_SPECS = listOf(
    TownSpec(Building.Kind.TOWNHOUSE, 4, 3, 1, "Rumah Kepala Desa", null),
    TownSpec(Building.Kind.SHOP, 4, 3, 1, "Toko Pak Danu", null),
    TownSpec(Building.Kind.COTTAGE, 4, 3, 1, "Rumah Bu Rumi", "rumi"),
    TownSpec(Building.Kind.BATAK, 3, 4, 1, "Rumah Gaddiel Sitorus", "gaddiel")
)

/** Posisi satu rumah kota, cukup untuk membangun ulang [Building]-nya secara persis lewat [TOWN_SPECS]. Dipakai untuk menyimpan/memulihkan tata letak. */
class TownSlot(val kind: Building.Kind, val x: Int, val y: Int)

/** Hasil tata letak kota: rumah-rumahnya, lalu dekorasi/jalan/pohon yang mengikuti posisinya. */
private class TownLayout(
    val buildings: List<Building>,
    val decor: Map<Pair<Int, Int>, Decor>,
    val trees: List<Pair<Int, Int>>,
    val paths: List<Pair<Int, Int>>
)

/** Benar kalau [saved] berisi persis 4 rumah (satu per [TOWN_SPECS]), masing-masing di dalam
 * batas baris kota dan tidak bertabrakan dengan yang lain (dengan jarak minimal 1 petak). */
private fun isValidTownLayout(saved: List<TownSlot>): Boolean {
    val specByKind = TOWN_SPECS.associateBy { it.kind }
    if (saved.size != TOWN_SPECS.size || saved.map { it.kind }.toSet() != specByKind.keys) return false
    val boxes = saved.map { slot ->
        val spec = specByKind.getValue(slot.kind)
        intArrayOf(slot.x, slot.y, slot.x + spec.w - 1, slot.y + spec.h - 1)
    }
    for (box in boxes) {
        if (box[0] < TOWN_ROW_X0 || box[2] > TOWN_ROW_X1 || box[1] < 1 || box[3] >= TOWN_SIDEWALK_Y) return false
    }
    for (i in boxes.indices) for (j in i + 1 until boxes.size) {
        val a = boxes[i]; val c = boxes[j]
        val nearX = a[0] <= c[2] + 1 && c[0] <= a[2] + 1
        val overlapY = a[1] <= c[3] && c[1] <= a[3]
        if (nearX && overlapY) return false
    }
    return true
}

/** Dari rumah-rumah yang sudah diposisikan (diurutkan dari barat ke timur), hasilkan dekorasi di
 * celah antar rumah, pohon kecil di belakang sebagian rumah, dan jalan setapak dari tiap pintu
 * ke trotoar baris [TOWN_SIDEWALK_Y]. Semuanya dijamin tidak bertabrakan karena tiap rumah
 * menempati rentang X sendiri yang tidak tumpang tindih dengan rumah lain. */
private fun deriveTownExtras(ordered: List<Pair<Building, TownSpec>>): TownLayout {
    val decor = mutableMapOf<Pair<Int, Int>, Decor>()
    val trees = mutableListOf<Pair<Int, Int>>()
    val paths = mutableListOf<Pair<Int, Int>>()
    val reserved = HashSet<Pair<Int, Int>>()
    fun reserve(x: Int, y: Int) = reserved.add(x to y)

    var prevEnd = TOWN_ROW_X0
    for ((index, pair) in ordered.withIndex()) {
        val (b, spec) = pair
        val gapW = b.x - prevEnd
        if (gapW >= 1) {
            val gx = prevEnd + gapW / 2
            if (reserve(gx, TOWN_SIDEWALK_Y - 1)) decor[gx to (TOWN_SIDEWALK_Y - 1)] = if (Random.nextBoolean()) Decor.BUSH else Decor.LAMP
        }
        for (sy in (b.y + b.h) until TOWN_SIDEWALK_Y) { reserve(b.doorX, sy); paths += b.doorX to sy }
        if (b.y >= 2) {
            val tx = (b.x - 1 + Random.nextInt(spec.w + 2)).coerceIn(TOWN_ROW_X0, TOWN_ROW_X1)
            if (reserve(tx, b.y - 1)) trees += tx to (b.y - 1)
        }
        prevEnd = b.x + b.w
        if (index == ordered.lastIndex) {
            val tailGap = TOWN_ROW_X1 + 1 - prevEnd
            if (tailGap >= 1) {
                val gx = prevEnd + tailGap / 2
                if (reserve(gx, TOWN_SIDEWALK_Y - 1)) decor[gx to (TOWN_SIDEWALK_Y - 1)] = if (Random.nextBoolean()) Decor.BUSH else Decor.LAMP
            }
        }
    }
    return TownLayout(ordered.map { it.first }, decor, trees, paths)
}

/** Acak posisi baru untuk keempat rumah kota: urutan barat-timur diacak, lalu tiap rumah dapat
 * slot X yang tidak tumpang tindih (gap antar slot juga diacak) dan kedalaman Y bebas di dalam
 * slotnya sendiri. Karena slot X tidak pernah tumpang tindih, jalur pintu->trotoar tiap rumah
 * dijamin tidak pernah menembus rumah lain. */
private fun layoutTown(): TownLayout {
    val order = TOWN_SPECS.shuffled()
    val n = order.size
    val span = TOWN_ROW_X1 - TOWN_ROW_X0 + 1
    val totalW = order.sumOf { it.w }
    val gapsCount = n + 1
    val baseGap = IntArray(gapsCount) { i -> if (i == 0 || i == gapsCount - 1) 1 else TOWN_GAP_MIN }
    val slack = (span - totalW - baseGap.sum()).coerceAtLeast(0)
    val weight = IntArray(gapsCount) { 1 + Random.nextInt(4) }
    val weightSum = weight.sum()
    val gap = IntArray(gapsCount) { i -> baseGap[i] + slack * weight[i] / weightSum }
    gap[Random.nextInt(gapsCount)] += span - (totalW + gap.sum())

    val ordered = mutableListOf<Pair<Building, TownSpec>>()
    var x = TOWN_ROW_X0
    for ((i, spec) in order.withIndex()) {
        x += gap[i]
        val maxY = (TOWN_SIDEWALK_Y - spec.h).coerceAtLeast(1)
        val y = 1 + Random.nextInt(maxY)
        val doorX = x + spec.doorOffset
        ordered += Building(spec.kind, x, y, spec.w, spec.h, doorX, spec.label, spec.ownerId) to spec
        x += spec.w
    }
    return deriveTownExtras(ordered)
}

/** Bangun ulang rumah-rumah kota dari posisi [saved] (dibaca dari simpanan), dengan dekorasi
 * baru di sekitarnya (lihat [deriveTownExtras] - dekorasinya sendiri tidak perlu disimpan
 * karena cuma hiasan, tidak memengaruhi jalannya permainan). */
private fun layoutTownFrom(saved: List<TownSlot>): TownLayout {
    val specByKind = TOWN_SPECS.associateBy { it.kind }
    val ordered = saved.sortedBy { it.x }.map { slot ->
        val spec = specByKind.getValue(slot.kind)
        Building(spec.kind, slot.x, slot.y, spec.w, spec.h, slot.x + spec.doorOffset, spec.label, spec.ownerId) to spec
    }
    return deriveTownExtras(ordered)
}

class FarmMap {
    private val tiles = Array(MAP_W * MAP_H) { Terrain.GRASS }

    /** Rumah ladang: posisinya tetap (terkait pagar, silo, rumah anjing, titik mulai pemain). */
    private val farmBuildings = listOf(
        Building(Building.Kind.HOUSE, 3, 2, 4, 3, 4, "Rumahmu"),
        Building(Building.Kind.STABLE, 10, 2, 4, 3, 11, "Kandang Kuda"),
        Building(Building.Kind.BARN, 17, 2, 5, 3, 19, "Kandang Sapi")
    )

    /** Rumah ladang + rumah kota (lihat [regenerateTown]). */
    var buildings: List<Building> = farmBuildings
        private set

    /** Bagian dalam setiap rumah yang bisa dimasuki. */
    var interiors: List<Interior> = emptyList()
        private set

    fun interiorOf(b: Building?): Interior? = interiors.firstOrNull { it.building === b }

    fun interior(id: String): Interior? = interiors.firstOrNull { it.id == id }

    /** Silo di samping kandang sapi (petak 22..23, 2..3). */
    val siloX = 23f
    val siloZ = 3f

    /** Air mancur di tengah alun-alun (petak 40..42, 14..16). */
    val fountainX = 41.5f
    val fountainZ = 15.5f

    /** Dekorasi yang posisinya tetap. Dekorasi di celah/belakang rumah kota (dulu baris tetap di
     * sini) sekarang dibuat oleh [deriveTownExtras] tiap tata letak kota diacak, lihat [decor]. */
    private val fixedDecor = mapOf(
        (DOGHOUSE_X to DOGHOUSE_Y) to Decor.DOGHOUSE,
        (15 to 3) to Decor.HAY,
        (16 to 3) to Decor.HAY,
        (15 to 4) to Decor.HAY,
        (8 to 2) to Decor.LOGS,
        (2 to 3) to Decor.BUSH,
        (2 to 5) to Decor.LAMP,
        (25 to 10) to Decor.SIGN,
        (24 to 12) to Decor.BUSH,
        // Kota: sudut alun-alun (tetap, tidak terkait posisi rumah)
        (33 to 12) to Decor.SIGN,
        (35 to 12) to Decor.LAMP,
        (47 to 12) to Decor.LAMP,
        (35 to 19) to Decor.LAMP,
        (47 to 19) to Decor.LAMP,
        (37 to 13) to Decor.BENCH,
        (45 to 13) to Decor.BENCH,
        (37 to 18) to Decor.BENCH,
        (45 to 18) to Decor.BENCH,
        (36 to 15) to Decor.FLOWERBED,
        (46 to 15) to Decor.FLOWERBED,
        (39 to 19) to Decor.FLOWERBED,
        (43 to 19) to Decor.FLOWERBED,
        // Jalan ke tambang dan isi tambang
        (MINE_PATH_X - 1 to 20) to Decor.SIGN,
        (MINE_X0 to MINE_Y0) to Decor.RUBBLE,
        (MINE_X1 to MINE_Y0) to Decor.RUBBLE,
        (MINE_X0 to MINE_Y1) to Decor.RUBBLE,
        (MINE_X1 to MINE_Y1) to Decor.RUBBLE,
        (MINE_PATH_X - 1 to MINE_Y1) to Decor.LANTERN,
        (MINE_PATH_X + 1 to MINE_Y1) to Decor.LANTERN,
        (MINE_PATH_X + 2 to MINE_Y1) to Decor.MINECART,
        // Jalan hutan dan lapangan kecil di tengah hutan
        (TRAIL_X + 1 to VALLEY_H - 10) to Decor.SIGN,
        (14 to 32) to Decor.LOGS,
        (17 to 35) to Decor.BUSH,
        (9 to 34) to Decor.BUSH,
        // Sungai, danau, dan pemandian
        (TRAIL_X + 1 to RIVER_Y0 - 1) to Decor.SIGN,
        (PIER_X - 1 to PIER_Y0 - 1) to Decor.SIGN,
        (SPRING_X0 to SPRING_Y0 - 1) to Decor.SIGN,
        (SPRING_X1 to SPRING_Y0 - 1) to Decor.BENCH,
        (SPRING_X0 - 1 to SPRING_Y0 + 1) to Decor.LANTERN,
        (SPRING_X1 + 1 to SPRING_Y0 + 1) to Decor.LANTERN,
        (SPRING_X0 - 1 to SPRING_Y1 + 1) to Decor.BUSH,
        (SPRING_X1 + 1 to SPRING_Y1 + 1) to Decor.BUSH
    )

    /** [fixedDecor] ditambah dekorasi di sekitar rumah kota, dibuat ulang tiap [regenerateTown]. */
    var decor: Map<Pair<Int, Int>, Decor> = fixedDecor
        private set

    /** Tulisan papan kayu yang bisa dibaca. Kuncinya harus petak [Decor.SIGN]. */
    val signs: Map<Pair<Int, Int>, List<String>> = mapOf(
        (25 to 10) to listOf(
            "Ke barat: Ladang Lembah Pelangi. Ke timur: Kota.",
            "Ada jalan setapak di selatan ladang, menembus hutan menuju sungai dan danau."
        ),
        (33 to 12) to listOf(
            "Alun-alun Lembah Pelangi. Toko Pak Danu buka pukul 09:00 - 17:00.",
            "Tambang batu ada di ujung jalan selatan alun-alun."
        ),
        (MINE_PATH_X - 1 to 20) to listOf(
            "Tambang Batu. Batu baru muncul setiap pagi.",
            "Pak Wiryo membeli hasil tambang dua kali seminggu di lapak dekat pintu tambang."
        ),
        (TRAIL_X + 1 to VALLEY_H - 10) to listOf(
            "Jalan Hutan. Terus ke selatan menyeberangi Sungai Jernih, lalu ke Danau Teduh dan Pemandian Air Panas.",
            "Di hutan sering tumbuh hasil hutan yang bisa dipungut. Isinya berganti setiap pagi dan setiap musim."
        ),
        (TRAIL_X + 1 to RIVER_Y0 - 1) to listOf(
            "Jembatan Sungai Jernih. Airnya tidak pernah membeku, bahkan di musim dingin.",
            "Lele dan ikan gabus suka bersembunyi di sini. Di musim gugur dan dingin, sidat ikut muncul."
        ),
        (PIER_X - 1 to PIER_Y0 - 1) to listOf(
            "Danau Teduh. Dermaga ini dirawat Pak Darmo. Silakan memancing, asal jangan berisik!",
            "Konon ikan batak juga hidup di danau ini. Paling sering terlihat di musim panas."
        ),
        (SPRING_X0 to SPRING_Y0 - 1) to listOf(
            "Pemandian Air Panas. Gratis untuk warga!",
            "Berendam sekali sehari memulihkan seluruh tenaga. Berendam memakan waktu satu jam."
        )
    )

    /** Titik munculnya hasil hutan. Setiap pagi sebagian diisi secara acak oleh GameState. */
    val forageSpots = listOf(
        10 to 32, 12 to 35, 15 to 33, 16 to 31,
        5 to 38, 30 to 39, 50 to 38,
        3 to 46, 18 to 49, 20 to 45, 27 to 47, 33 to 50, 38 to 46, 51 to 45, 52 to 49
    )

    /** Titik munculnya batu tambang. Isinya diacak ulang setiap pagi oleh GameState. */
    val rockSpots = listOf(
        35 to 31, 44 to 31, 48 to 31, 37 to 32, 34 to 33, 40 to 33,
        46 to 33, 39 to 34, 43 to 34, 49 to 34, 36 to 35, 46 to 35
    )

    init { regenerateTown() }

    /** Posisi rumah kota saat ini, untuk disimpan (lihat GameState.save/load). */
    fun townSlots(): List<TownSlot> {
        val townKinds = TOWN_SPECS.map { it.kind }.toSet()
        return buildings.filter { it.kind in townKinds }.map { TownSlot(it.kind, it.x, it.y) }
    }

    /** Acak ulang (atau pulihkan lewat [saved]) posisi rumah kota, lalu bangun ulang seluruh
     * petak. Dipanggil GameState saat permainan baru dan saat memuat simpanan. */
    fun regenerateTown(saved: List<TownSlot>? = null) {
        val town = if (saved != null && isValidTownLayout(saved)) layoutTownFrom(saved) else layoutTown()
        rebuild(town)
    }

    private fun rebuild(town: TownLayout) {
        tiles.fill(Terrain.GRASS)
        buildings = farmBuildings + town.buildings
        interiors = createInteriors(buildings)
        decor = fixedDecor + town.decor

        for (x in 0 until MAP_W) { set(x, 0, Terrain.TREE); set(x, MAP_H - 1, Terrain.TREE) }
        for (y in 0 until MAP_H) { set(0, y, Terrain.TREE); set(MAP_W - 1, y, Terrain.TREE) }
        // Barisan pohon pemisah ladang dan kota, dengan celah untuk jalan.
        for (y in 1 until MINE_Y0 - 1) if (y !in 9..13) set(26, y, Terrain.TREE)

        // Batas selatan lembah berupa pita hutan, dengan celah untuk jalan ke tambang.
        for (y in MINE_Y0 - 1 until VALLEY_H) for (x in 0 until MAP_W) set(x, y, Terrain.TREE)
        for (y in 20 until MINE_Y0) set(MINE_PATH_X, y, Terrain.PATH)
        for (x in MINE_X0..MINE_X1) {
            for (y in MINE_Y0..MINE_Y1) set(x, y, Terrain.MINE)
            set(x, MINE_CLIFF_Y, Terrain.CLIFF)
        }
        set(STALL_X, STALL_Y, Terrain.STALL)
        set(STALL_X + 1, STALL_Y, Terrain.STALL)

        // Wilayah selatan: jalan hutan, lapangan kecil, sungai berjembatan, danau, dan pemandian.
        for (y in VALLEY_H - 10 until RIVER_Y0) set(TRAIL_X, y, Terrain.PATH)
        for (x in 9..18) for (y in 31..35) set(x, y, Terrain.GRASS)
        for (x in 19 until TRAIL_X) set(x, 33, Terrain.PATH)
        for (x in 0 until MAP_W) for (y in RIVER_Y0..RIVER_Y1) {
            set(x, y, if (x == TRAIL_X) Terrain.BRIDGE else Terrain.RIVER)
        }
        for (x in 1 until MAP_W - 1) for (y in RIVER_Y1 + 1 until MAP_H - 1) {
            when {
                inLake(x, y) -> set(x, y, if (x == PIER_X && y in PIER_Y0..PIER_Y1) Terrain.PIER else Terrain.LAKE)
                inSpring(x, y) -> set(x, y, Terrain.SPRING)
            }
        }
        for (x in PIER_X..SPRING_X0 + 1) set(x, RIVER_Y1 + 1, Terrain.PATH)
        set(SPRING_X0 + 1, SPRING_Y0 - 1, Terrain.PATH)

        // Jalan utama dari ladang ke kota.
        for (x in 1..54) set(x, 11, Terrain.PATH)
        for (y in 5..10) set(START_X, y, Terrain.PATH)
        set(11, 10, Terrain.PATH)
        set(19, 10, Terrain.PATH)
        // Trotoar kota di depan baris rumah, lalu jalan setapak dari tiap pintu ke trotoar itu.
        for (x in TOWN_ROW_X0..TOWN_ROW_X1) set(x, TOWN_SIDEWALK_Y, Terrain.PATH)
        for ((px, py) in town.paths) set(px, py, Terrain.PATH)
        // Alun-alun
        for (x in 35..47) for (y in 12..19) set(x, y, Terrain.PLAZA)

        for (x in POND_X0..POND_X1) for (y in POND_Y0..POND_Y1) set(x, y, Terrain.POND)

        fenceRect(HORSE_PEN, gateX = 11)
        fenceRect(COW_PEN, gateX = 19)

        for (b in buildings) {
            for (x in b.x until b.x + b.w) for (y in b.y until b.y + b.h) set(x, y, Terrain.BUILDING)
            val doorY = b.y + b.h - 1
            when (b.kind) {
                Building.Kind.HOUSE -> set(b.doorX, doorY, Terrain.HOUSE_DOOR)
                Building.Kind.SHOP -> set(b.doorX, doorY, Terrain.SHOP_DOOR)
                Building.Kind.BARN, Building.Kind.STABLE -> Unit
                else -> set(b.doorX, doorY, Terrain.DOOR)
            }
        }
        for (x in 22..23) for (y in 2..3) set(x, y, Terrain.BUILDING)
        for (x in 40..42) for (y in 14..16) set(x, y, Terrain.BUILDING)

        set(6, 5, Terrain.BIN)
        for ((pos, _) in decor) set(pos.first, pos.second, Terrain.DECOR)

        val trees = listOf(
            // Ladang
            1 to 9, 7 to 8, 24 to 4, 24 to 8, 8 to 27, 14 to 28, 20 to 27, 24 to 25, 2 to 27, 1 to 21,
            // Kota: taman di selatan alun-alun
            30 to 15, 31 to 20, 29 to 25, 34 to 22, 38 to 23, 42 to 25, 46 to 22, 50 to 20,
            52 to 15, 53 to 24, 36 to 27, 48 to 27, 32 to 28, 44 to 28, 51 to 12,
            // Wilayah selatan
            8 to 39, 15 to 38, 27 to 38, 35 to 38, 45 to 39,
            2 to 48, 17 to 44, 19 to 50, 25 to 49, 29 to 44, 31 to 47, 35 to 49, 39 to 44,
            40 to 50, 48 to 44, 50 to 47, 53 to 44, 53 to 50
        ) + town.trees
        for ((x, y) in trees) set(x, y, Terrain.TREE)
    }

    private fun fenceRect(p: Pen, gateX: Int) {
        val x0 = p.x1 - 1; val x1 = p.x2 + 1
        val y0 = p.y1 - 1; val y1 = p.y2 + 1
        for (x in x0..x1) { set(x, y0, Terrain.FENCE); set(x, y1, Terrain.FENCE) }
        for (y in y0..y1) { set(x0, y, Terrain.FENCE); set(x1, y, Terrain.FENCE) }
        set(gateX, y1, Terrain.GRASS)
    }

    fun inBounds(x: Int, y: Int) = x in 0 until MAP_W && y in 0 until MAP_H

    fun terrain(x: Int, y: Int): Terrain =
        if (inBounds(x, y)) tiles[y * MAP_W + x] else Terrain.TREE

    fun buildingAt(x: Int, y: Int): Building? =
        buildings.firstOrNull { x in it.x until it.x + it.w && y in it.y until it.y + it.h }

    private fun set(x: Int, y: Int, t: Terrain) {
        if (inBounds(x, y)) tiles[y * MAP_W + x] = t
    }
}

fun inPen(x: Int, y: Int) = COW_PEN.contains(x, y) || HORSE_PEN.contains(x, y)

fun approachAngle(cur: Float, target: Float, maxStep: Float): Float {
    var d = target - cur
    val twoPi = (2 * PI).toFloat()
    while (d > PI) d -= twoPi
    while (d < -PI) d += twoPi
    return if (abs(d) <= maxStep) target else cur + sign(d) * maxStep
}
