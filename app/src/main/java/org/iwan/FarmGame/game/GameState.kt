package org.iwan.FarmGame.game

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

class Dialog(
    val speaker: String?,
    val pages: List<String>,
    val onYes: (() -> Unit)? = null
) {
    var page by mutableStateOf(0)
    val isLast: Boolean get() = page >= pages.lastIndex
}

/** WAIT: kail dilempar, menunggu ikan. BITE: pelampung tenggelam, tekan untuk menarik. CATCH: ikan diangkat. */
enum class FishPhase { NONE, WAIT, BITE, CATCH }

/**
 * Seluruh aturan main. Fungsi yang mengubah dunia diberi @Synchronized karena
 * renderer OpenGL membaca state ini dari thread lain.
 */
class GameState {
    val map = FarmMap()
    val player = Player()
    val cow = Animal("Belang", COW_PEN, 19, 7, 1.3f)
    val horse = Animal("Kilat", HORSE_PEN, 11, 7, 1.6f)
    val dog = Dog()
    // homeX/homeY/area sebenarnya (0,0,Pen kosong) cuma tempat; disinkronkan ke posisi rumah
    // kota yang sebenarnya oleh syncTownNpcHomes(), dipanggil dari regenerateTown() di bawah.
    val gaddiel = Npc("gaddiel", "Gaddiel Sitorus", 0, 0, Pen(0, 0, 0, 0), 8, 18, outInRain = true, speed = 1.7f)
    val rumi = Npc("rumi", "Bu Rumi", 0, 0, Pen(0, 0, 0, 0), 10, 16, outInRain = false, speed = 1.5f)
    /** Pemancing tua yang duduk di tepi timur Danau Teduh, menghadap ke danau. */
    val darmo = Npc("darmo", "Pak Darmo", 15, 47, Pen(15, 47, 15, 47), 7, 17, outInRain = true, speed = 1.2f, idleFacing = Dir.LEFT)
    val npcs = listOf(gaddiel, rumi, darmo)
    val animals = listOf(cow, horse)
    val plots = HashMap<Int, Plot>()

    /** Tingkat perluasan ladang, indeks ke [FIELD_LEVELS]. */
    var fieldLevel = 0
        private set

    var gold = 500
    var day = 1
    var season = Season.SPRING
    var year = 1
    var minutes = DAY_START.toFloat()
    var weather = Weather.SUNNY
    var stamina = MAX_STAMINA
    var water = CAN_CAPACITY
    var fodder = 5
    val seeds = mutableMapOf<CropType, Int>()
    val bag = mutableMapOf<Item, Int>()
    val bin = mutableMapOf<Item, Int>()

    /** Batu tambang yang belum dipecah hari ini: indeks petak -> isi bijihnya. */
    val rocks = HashMap<Int, Item>()
    /** Dua hari dalam seminggu (indeks [WEEKDAYS]) saat pedagang datang. Diacak ulang setiap awal musim. */
    val marketDays = mutableListOf<Int>()

    /** Hasil hutan yang belum dipungut hari ini: indeks petak -> barangnya. */
    val forage = HashMap<Int, Item>()

    /** Pemain sedang menunggang kuda. Selama itu kuda tidak ada di kandang. */
    var riding = false
        private set
    private var riddenToday = false
    private var soakedToday = false

    // Memancing
    var fishPhase = FishPhase.NONE
        private set
    private var fishTimer = 0f
    private var fishWater = Terrain.POND
    private var hooked: Item? = null
    /** Posisi pelampung (koordinat dunia). */
    var bobberX = 0f
        private set
    var bobberZ = 0f
        private set
    /** Ikan yang sedang diangkat tinggi-tinggi setelah tertangkap. */
    var caught: Item? = null
        private set

    var tool = Tool.HAND
    var seedChoice = CropType.TURNIP
    var actionFlash = 0f
    var clock = 0f

    // Input dari UI (thread utama), dibaca saat update.
    @Volatile var joyX = 0f
    @Volatile var joyY = 0f
    @Volatile var camYaw = 0f

    /** Naik setiap kali isi ladang berubah, supaya renderer tahu kapan membangun ulang mesh. */
    @Volatile var version = 0

    /** Naik setiap kali tata letak kota diacak ulang, supaya renderer membangun ulang dunia
     * (bukan cuma ladang) walau musimnya tidak berubah. Lihat [regenerateTown]. */
    @Volatile var mapVersion = 0

    /** Ruangan tempat pemain berada (null = di luar). Saat di dalam, posisi pemain memakai koordinat ruangan. */
    @Volatile var inside: Interior? = null
        private set

    /** Naik setiap kali pemain pindah tempat, supaya renderer mengatur ulang kamera dan memudarkan layar. */
    @Volatile var sceneVersion = 0
        private set

    /** Arah kamera di luar sebelum masuk rumah, dipulihkan saat keluar. */
    private var outdoorYaw = 0f

    // State yang diamati Compose
    var frame by mutableLongStateOf(0L)
    var ui by mutableLongStateOf(0L)
    var hint by mutableStateOf("")
    var showTitle by mutableStateOf(true)
    var dialog by mutableStateOf<Dialog?>(null)
    var shopOpen by mutableStateOf(false)
    var merchantOpen by mutableStateOf(false)
    /** Warga yang sedang dipilihkan hadiah (panel hadiah terbuka). */
    var giftTarget by mutableStateOf<Npc?>(null)
    var bagOpen by mutableStateOf(false)
    var dayReport by mutableStateOf<List<String>?>(null)
    var toast by mutableStateOf<String?>(null)
    private var toastTimer = 0f
    private var lastShownMinute = -1
    var pendingSave = false

    val paused: Boolean
        get() = showTitle || dialog != null || shopOpen || merchantOpen || giftTarget != null || bagOpen || dayReport != null

    init {
        newGameValues()
    }

    fun touch() {
        ui++
        version++
    }

    // ---------------------------------------------------------------- waktu

    fun timeText(): String {
        val m = (minutes.toInt() / 10) * 10
        return "%02d:%02d".format(m / 60 % 24, m % 60)
    }

    /** Hari dalam minggu (0 = Senin). Minggu berjalan terus melewati pergantian musim. */
    fun weekday(): Int {
        val absDay = ((year - 1) * Season.entries.size + season.ordinal) * DAYS_PER_SEASON + (day - 1)
        return absDay % WEEKDAYS.size
    }

    fun weekdayName(): String = WEEKDAYS[weekday()]

    fun isMarketDay(): Boolean = weekday() in marketDays

    /** Pedagang berdiri di lapaknya pada hari pasar, jam buka sampai jam tutup. */
    fun merchantHere(): Boolean = isMarketDay() && minutes >= MERCHANT_OPEN && minutes < MERCHANT_CLOSE

    fun marketDaysText(): String = marketDays.sorted().joinToString(" dan ") { WEEKDAYS[it] }

    /** Dua hari acak yang berjarak minimal dua hari, supaya kunjungan tersebar dalam seminggu. */
    private fun rollMarketDays() {
        val n = WEEKDAYS.size
        val first = Random.nextInt(n)
        val second = (first + 2 + Random.nextInt(n - 3)) % n
        marketDays.clear()
        marketDays += first
        marketDays += second
    }

    private fun respawnRocks() {
        rocks.clear()
        val total = ORE_TABLE.sumOf { it.second }
        for ((x, y) in map.rockSpots) {
            var r = Random.nextInt(total)
            var ore = ORE_TABLE.first().first
            for ((item, w) in ORE_TABLE) {
                if (r < w) { ore = item; break }
                r -= w
            }
            rocks[y * MAP_W + x] = ore
        }
    }

    fun rockAt(x: Int, y: Int): Item? = rocks[y * MAP_W + x]

    private fun respawnForage() {
        forage.clear()
        val table = FORAGE_TABLE[season] ?: return
        for ((x, y) in map.forageSpots.shuffled().take(FORAGE_PER_DAY)) forage[y * MAP_W + x] = pickWeighted(table)
    }

    fun forageAt(x: Int, y: Int): Item? = forage[y * MAP_W + x]

    private fun <T> pickWeighted(list: List<Pair<T, Int>>): T {
        var r = Random.nextInt(list.sumOf { it.second })
        for ((v, w) in list) {
            if (r < w) return v
            r -= w
        }
        return list.last().first
    }

    @Synchronized
    fun update(dt: Float) {
        clock += dt
        if (actionFlash > 0f) actionFlash = (actionFlash - dt * 2.2f).coerceAtLeast(0f)
        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) toast = null
        }
        frame++
        if (paused) {
            player.moving = false
            dog.moving = false
            hint = ""
            return
        }

        minutes += GAME_MIN_PER_SEC * dt
        if (minutes >= DAY_END) {
            endDay(passedOut = true)
            return
        }
        val shown = minutes.toInt() / 10
        if (shown != lastShownMinute) { lastShownMinute = shown; touch() }

        updateFishing(dt)
        updatePlayer(dt)
        for (a in animals) if (!(riding && a === horse)) updateAnimal(a, dt)
        updateDog(dt)
        for (n in npcs) updateNpc(n, dt)
        hint = computeHint()
    }

    private fun updatePlayer(dt: Float) {
        val jx = joyX
        val jy = joyY
        val mag = sqrt(jx * jx + jy * jy)
        val p = player
        if (fishPhase != FishPhase.NONE) {
            // Diam selama memancing. Menggerakkan joystick menggulung kail kembali.
            if (fishPhase == FishPhase.CATCH || mag <= .5f) { p.moving = false; return }
            endFishing()
            showToast("Kail digulung kembali.")
        }
        if (mag > 0.15f) {
            val s = kotlin.math.sin(camYaw)
            val c = kotlin.math.cos(camYaw)
            // Arah joystick relatif terhadap kamera.
            val wx = c * jx + s * jy
            val wz = -s * jx + c * jy
            val wl = sqrt(wx * wx + wz * wz)
            p.fx = wx / wl
            p.fz = wz / wl
            val step = (if (riding) RIDE_SPEED else PLAYER_SPEED) * min(mag, 1f) * dt
            val nx = p.x + p.fx * step
            if (playerFree(nx, p.z)) p.x = nx
            val nz = p.z + p.fz * step
            val room = inside
            if (playerFree(p.x, nz)) {
                p.z = nz
            } else if (room != null && p.fz > .5f && room.isExit(p.tileX, floor(nz + PLAYER_RADIUS).toInt())) {
                // Berjalan menembus lubang pintu = keluar rumah.
                exitInterior()
                return
            }
            p.moving = true
            p.walkPhase += step
        } else {
            p.moving = false
        }
        p.yaw = approachAngle(p.yaw, atan2(p.fx, p.fz), dt * 14f)
    }

    private fun walkable(tx: Int, ty: Int): Boolean =
        map.terrain(tx, ty).walkable && (rocks.isEmpty() || rockAt(tx, ty) == null)

    private fun tileFree(x: Float, z: Float, r: Float): Boolean =
        walkable(floor(x - r).toInt(), floor(z - r).toInt()) &&
            walkable(floor(x + r).toInt(), floor(z - r).toInt()) &&
            walkable(floor(x - r).toInt(), floor(z + r).toInt()) &&
            walkable(floor(x + r).toInt(), floor(z + r).toInt())

    private fun roomFree(room: Interior, x: Float, z: Float, r: Float): Boolean =
        room.walkable(floor(x - r).toInt(), floor(z - r).toInt()) &&
            room.walkable(floor(x + r).toInt(), floor(z - r).toInt()) &&
            room.walkable(floor(x - r).toInt(), floor(z + r).toInt()) &&
            room.walkable(floor(x + r).toInt(), floor(z + r).toInt())

    private fun playerFree(nx: Float, nz: Float): Boolean {
        val room = inside
        if (room != null) {
            if (!roomFree(room, nx, nz, PLAYER_RADIUS)) return false
            val o = ownerAtHome(room)
            return o == null || o.asleep || !blockedBy(o.inMover.x + .5f, o.inMover.y + .5f, nx, nz, .55f)
        }
        if (!tileFree(nx, nz, if (riding) RIDE_RADIUS else PLAYER_RADIUS)) return false
        if (blockedBy(cow.mover.x + .5f, cow.mover.y + .5f, nx, nz, if (riding) .9f else .72f)) return false
        if (!riding && blockedBy(horse.mover.x + .5f, horse.mover.y + .5f, nx, nz, .78f)) return false
        for (n in npcs) {
            if (n.visible && blockedBy(n.mover.x + .5f, n.mover.y + .5f, nx, nz, .55f)) return false
        }
        return true
    }

    /** Menghalangi hanya jika langkah baru makin mendekat, supaya pemain tidak pernah terjebak. */
    private fun blockedBy(ax: Float, az: Float, nx: Float, nz: Float, rad: Float): Boolean {
        val nd = hypot(nx - ax, nz - az)
        if (nd >= rad) return false
        return nd < hypot(player.x - ax, player.z - az)
    }

    private fun updateAnimal(a: Animal, dt: Float) {
        val m = a.mover
        m.update(dt)
        if (m.moving) return
        a.wanderTimer -= dt
        if (a.wanderTimer > 0f) return
        a.wanderTimer = Random.nextFloat() * 3.5f + 2f
        val d = Dir.entries.random()
        val nx = m.tileX + d.dx
        val ny = m.tileY + d.dy
        if (a.pen.contains(nx, ny) && canEnter(nx, ny, m)) m.start(d) else m.facing = d
    }

    private fun updateNpc(n: Npc, dt: Float) {
        val hour = minutes / 60f
        val shouldShow = hour >= n.fromHour && hour < n.toHour && (n.outInRain || weather != Weather.RAIN)
        if (shouldShow && !n.visible) {
            // Saat pemain di dalam rumah, posisinya di luar dianggap di depan pintu rumah itu.
            // Jadi warga tidak keluar rumah selagi pemain bertamu di rumahnya.
            val room = inside
            val ax = if (room != null) room.outX + .5f else player.x
            val az = if (room != null) room.outY + .5f else player.z
            val far = hypot(n.homeX + .5f - ax, n.homeY + .5f - az) > 1.2f
            if (far && canEnter(n.homeX, n.homeY, n.mover)) {
                n.mover.teleport(n.homeX, n.homeY)
                n.mover.facing = Dir.DOWN
                n.visible = true
                n.asleep = false
            }
        } else if (!shouldShow && n.visible && !n.mover.moving) {
            n.visible = false
            arriveHome(n)
        }
        if (!n.visible) {
            updateNpcAtHome(n, dt)
            return
        }

        n.mover.update(dt)
        if (n.mover.moving) return
        n.wanderTimer -= dt
        if (n.wanderTimer > 0f) return
        n.wanderTimer = Random.nextFloat() * 2.5f + 1.2f
        n.idleFacing?.let { n.mover.facing = it; return }
        val d = Dir.entries.random()
        val nx = n.mover.tileX + d.dx
        val ny = n.mover.tileY + d.dy
        val t = map.terrain(nx, ny)
        val ok = n.area.contains(nx, ny) && (t == Terrain.PATH || t == Terrain.PLAZA) && canEnter(nx, ny, n.mover)
        if (ok) n.mover.start(d) else n.mover.facing = d
    }

    private fun homeOf(n: Npc): Interior? = map.interiors.firstOrNull { it.ownerId == n.id }

    /** Pemilik ruangan yang sedang ada di rumah (tidak sedang di kota). */
    fun ownerAtHome(room: Interior): Npc? {
        val id = room.ownerId ?: return null
        return npcs.firstOrNull { it.id == id && !it.visible }
    }

    /** Menaruh warga di tempatnya di dalam rumah (awal hari). */
    private fun placeAtHome(n: Npc) {
        n.asleep = false
        n.homeTimer = 1f
        val room = homeOf(n) ?: return
        n.inMover.teleport(room.ownerX, room.ownerY)
        n.inMover.facing = Dir.DOWN
    }

    /** Warga pulang. Kalau pemain sedang di dalam rumahnya, warga terlihat masuk lewat pintu. */
    private fun arriveHome(n: Npc) {
        val room = homeOf(n) ?: return
        val m = n.inMover
        val playerAtDoor = hypot(room.doorX + .5f - player.x, room.h - .5f - player.z) < 1.2f
        if (inside === room && !playerAtDoor) {
            m.teleport(room.doorX, room.h - 1)
            m.facing = Dir.UP
            n.homeTimer = .4f
        } else {
            m.teleport(room.ownerX, room.ownerY)
            m.facing = Dir.DOWN
            n.homeTimer = 1.5f
        }
    }

    private fun updateNpcAtHome(n: Npc, dt: Float) {
        val room = homeOf(n) ?: return
        if (n.asleep) return
        val m = n.inMover
        // Tidur kalau sudah larut, tapi tidak di depan mata pemain yang sedang bertamu.
        if (minutes >= NPC_BEDTIME && inside !== room) {
            n.asleep = true
            m.teleport(room.ownerX, room.ownerY)
            return
        }
        m.update(dt)
        if (m.moving) return
        n.homeTimer -= dt
        if (n.homeTimer > 0f) return
        n.homeTimer = Random.nextFloat() * 3f + 1.5f
        val d = Dir.entries.random()
        if (Random.nextInt(5) < 2) { m.facing = d; return }
        val nx = m.tileX + d.dx
        val ny = m.tileY + d.dy
        val nearPlayer = inside === room && hypot(nx + .5f - player.x, ny + .5f - player.z) < .95f
        if (room.walkable(nx, ny) && !room.isDoorway(nx, ny) && !nearPlayer) m.start(d) else m.facing = d
    }

    private fun updateDog(dt: Float) {
        val d = dog
        val night = minutes >= 20 * 60
        val pd = hypot(player.x - d.x, player.z - d.z)
        // Koordinat pemain di dalam rumah bukan koordinat ladang, jadi anjing tidak mengikuti.
        val following = !night && inside == null && player.x < TOWN_X - 1 && pd < 9f
        var gx: Float
        var gz: Float
        var speed: Float
        when {
            night -> {
                gx = d.homeX; gz = d.homeZ; speed = 1.8f
            }
            following -> {
                gx = player.x - player.fx * 1.15f
                gz = player.z - player.fz * 1.15f
                val gd = hypot(gx - d.x, gz - d.z)
                speed = when {
                    gd > 2.5f -> 3.9f
                    gd > .5f -> 2.4f
                    else -> 0f
                }
            }
            else -> {
                d.timer -= dt
                if (d.timer <= 0f) {
                    d.timer = 3f + Random.nextFloat() * 4f
                    for (attempt in 0 until 6) {
                        val cx = d.homeX + (Random.nextFloat() - .5f) * 6f
                        val cz = d.homeZ + 1f + (Random.nextFloat() - .5f) * 5f
                        if (tileFree(cx, cz, .2f)) { d.goalX = cx; d.goalZ = cz; break }
                    }
                }
                gx = d.goalX; gz = d.goalZ
                speed = if (hypot(gx - d.x, gz - d.z) > .2f) 1.3f else 0f
            }
        }

        val dx = gx - d.x
        val dz = gz - d.z
        val dist = hypot(dx, dz)
        if (speed > 0f && dist > .05f) {
            val step = min(speed * dt, dist)
            val ux = dx / dist
            val uz = dz / dist
            var moved = false
            val nx = d.x + ux * step
            if (tileFree(nx, d.z, .2f)) { d.x = nx; moved = true }
            val nz = d.z + uz * step
            if (tileFree(d.x, nz, .2f)) { d.z = nz; moved = true }
            d.moving = moved
            if (moved) {
                d.walkPhase += step
                d.yaw = approachAngle(d.yaw, atan2(ux, uz), dt * 10f)
            } else if (!following) {
                d.timer = 0f
            }
        } else {
            d.moving = false
            if (following) d.yaw = approachAngle(d.yaw, atan2(player.x - d.x, player.z - d.z), dt * 6f)
        }
        d.sleeping = night && hypot(d.homeX - d.x, d.homeZ - d.z) < .3f
    }

    private fun canEnter(x: Int, y: Int, self: Mover): Boolean {
        if (!map.terrain(x, y).walkable) return false
        if (inside == null && hypot(x + .5f - player.x, y + .5f - player.z) < 0.95f) return false
        for (a in animals) if (a.mover !== self && a.mover.occupies(x, y)) return false
        for (n in npcs) if (n.mover !== self && n.visible && n.mover.occupies(x, y)) return false
        return true
    }

    // ---------------------------------------------------------------- sasaran

    fun facingDir(): Dir {
        val p = player
        return if (abs(p.fx) > abs(p.fz)) {
            if (p.fx > 0) Dir.RIGHT else Dir.LEFT
        } else {
            if (p.fz > 0) Dir.DOWN else Dir.UP
        }
    }

    fun targetTile(): Pair<Int, Int> {
        val d = facingDir()
        return (player.tileX + d.dx) to (player.tileZ + d.dy)
    }

    fun plotAt(x: Int, y: Int): Plot? = plots[y * MAP_W + x]

    fun inField(x: Int, y: Int): Boolean = fieldArea(fieldLevel).contains(x, y)

    private enum class Focus { ENTER, EXIT, ITEM, SHOP, BIN, STALL, SIGN, SPRING, DISMOUNT, NPC, DOG, COW, HORSE, TILE, NONE }

    private var focusNpc: Npc? = null
    private var focusSign: Pair<Int, Int>? = null
    private var focusRoom: Interior? = null
    private var focusItem: Furniture? = null

    private fun inFront(ax: Float, az: Float, range: Float): Boolean {
        val dx = ax - player.x
        val dz = az - player.z
        val d = hypot(dx, dz)
        if (d > range) return false
        if (d < 0.01f) return true
        return (dx * player.fx + dz * player.fz) / d > 0.45f
    }

    private fun focus(): Focus {
        val (tx, ty) = targetTile()
        val probeX = floor(player.x + player.fx * 0.75f).toInt()
        val probeZ = floor(player.z + player.fz * 0.75f).toInt()
        inside?.let { return focusInside(it, listOf(tx to ty, probeX to probeZ)) }
        // Di atas kuda tombol aksi hanya untuk turun.
        if (riding) return Focus.DISMOUNT
        for ((x, y) in listOf(tx to ty, probeX to probeZ)) {
            when (map.terrain(x, y)) {
                Terrain.SPRING -> return Focus.SPRING
                Terrain.DECOR -> if (map.signs.containsKey(x to y)) {
                    focusSign = x to y
                    return Focus.SIGN
                }
                Terrain.HOUSE_DOOR, Terrain.DOOR -> {
                    focusRoom = map.interiorOf(map.buildingAt(x, y))
                    if (focusRoom != null) return Focus.ENTER
                }
                Terrain.SHOP_DOOR -> return Focus.SHOP
                Terrain.BIN -> return Focus.BIN
                Terrain.STALL -> return Focus.STALL
                else -> Unit
            }
        }
        for (n in npcs) {
            if (n.visible && inFront(n.mover.x + .5f, n.mover.y + .5f, 1.35f)) {
                focusNpc = n
                return Focus.NPC
            }
        }
        if (inFront(dog.x, dog.z, 1.1f)) return Focus.DOG
        if (inFront(cow.mover.x + .5f, cow.mover.y + .5f, 1.5f)) return Focus.COW
        if (inFront(horse.mover.x + .5f, horse.mover.y + .5f, 1.6f)) return Focus.HORSE
        return Focus.TILE
    }

    /** Di dalam rumah: pemilik rumah, lalu perabot atau pintu keluar di depan pemain. */
    private fun focusInside(room: Interior, tiles: List<Pair<Int, Int>>): Focus {
        val o = ownerAtHome(room)
        if (o != null) {
            val bed = room.bed
            val hit = if (o.asleep && bed != null) inFront(bed.x + bed.w / 2f, bed.y + bed.h / 2f, 1.6f)
            else inFront(o.inMover.x + .5f, o.inMover.y + .5f, 1.35f)
            if (hit) { focusNpc = o; return Focus.NPC }
        }
        for ((x, y) in tiles) {
            if (room.isExit(x, y)) return Focus.EXIT
            val item = room.itemAt(x, y)
            if (item != null) { focusItem = item; return Focus.ITEM }
        }
        return Focus.NONE
    }

    private fun computeHint(): String = when (fishPhase) {
        FishPhase.WAIT -> "Tunggu"
        FishPhase.BITE -> "Tarik!"
        FishPhase.CATCH -> ""
        FishPhase.NONE -> focusHint()
    }

    private fun focusHint(): String = when (focus()) {
        Focus.SIGN -> "Baca"
        Focus.SPRING -> "Berendam"
        Focus.DISMOUNT -> "Turun"
        Focus.ENTER -> "Masuk"
        Focus.EXIT -> "Keluar"
        Focus.ITEM -> focusItem?.hint ?: ""
        Focus.NONE -> ""
        Focus.SHOP -> "Toko"
        Focus.BIN -> "Kirim"
        Focus.STALL -> if (merchantHere()) "Jual" else "Baca"
        Focus.NPC -> "Bicara"
        Focus.DOG -> "Elus"
        Focus.HORSE -> if (!horse.brushedToday) "Sikat" else "Tunggang"
        Focus.COW -> when {
            tool == Tool.FODDER -> "Beri Pakan"
            cow.milkReady -> "Perah"
            !cow.brushedToday -> "Elus"
            else -> "Lihat"
        }
        Focus.TILE -> {
            val (tx, ty) = targetTile()
            val p = plotAt(tx, ty)
            val rock = rockAt(tx, ty)
            val t = map.terrain(tx, ty)
            if (forageAt(tx, ty) != null) "Ambil"
            else when (tool) {
                Tool.HAND -> when {
                    p != null && p.ready -> "Panen"
                    p != null && p.dead -> "Cabut"
                    else -> "Periksa"
                }
                Tool.HOE -> "Cangkul"
                Tool.CAN -> if (isFishWater(t)) "Isi Air" else "Siram"
                Tool.SEEDS -> "Tanam"
                Tool.FODDER -> "Pakan"
                Tool.PICKAXE -> if (rock != null) "Pecah" else "Ayun"
                Tool.ROD -> if (isFishWater(t)) "Lempar" else "Pancing"
            }
        }
    }

    // ---------------------------------------------------------------- aksi

    fun showToast(msg: String) {
        toast = msg
        toastTimer = 2.4f
    }

    private fun spend(cost: Int): Boolean {
        if (stamina < cost) {
            showToast("Kamu terlalu lelah. Pulang dan tidur dulu.")
            return false
        }
        stamina -= cost
        return true
    }

    @Synchronized
    fun act() {
        if (paused) return
        if (fishPhase != FishPhase.NONE) { reelIn(); touch(); return }
        val (tx, ty) = targetTile()
        val terrain = map.terrain(tx, ty)

        when (focus()) {
            Focus.SIGN -> { focusSign?.let { dialog = Dialog("Papan Kayu", map.signs[it] ?: return) }; return }
            Focus.SPRING -> { soak(); return }
            Focus.DISMOUNT -> { dismount(); return }
            Focus.ENTER -> { focusRoom?.let { enterInterior(it) }; return }
            Focus.EXIT -> { exitInterior(); return }
            Focus.ITEM -> { focusItem?.let { useItem(it) }; return }
            Focus.NONE -> return
            Focus.SHOP -> {
                if (minutes >= SHOP_OPEN && minutes < SHOP_CLOSE) shopOpen = true
                else dialog = Dialog("Papan Toko", listOf("Toko Pak Danu buka pukul 09:00 - 17:00."))
                return
            }
            Focus.BIN -> { shipBag(); return }
            Focus.STALL -> { visitStall(); return }
            Focus.NPC -> { focusNpc?.let { talkTo(it) }; return }
            Focus.DOG -> { petDog(); return }
            Focus.COW -> { interactCow(); return }
            Focus.HORSE -> { interactHorse(); return }
            Focus.TILE -> Unit
        }

        actionFlash = 1f
        // Hasil hutan dipungut dengan alat apa pun; titiknya tidak pernah ada di ladang atau tambang.
        forageAt(tx, ty)?.let { f ->
            forage.remove(ty * MAP_W + tx)
            add(bag, f)
            showToast("Dapat 1 ${f.label}! Kirim lewat kotak kiriman (${f.price}G).")
            touch()
            return
        }
        val plot = plotAt(tx, ty)
        val rock = rockAt(tx, ty)
        when (tool) {
            Tool.HAND -> when {
                plot != null && plot.ready -> harvest(plot)
                plot != null && plot.dead -> if (spend(1)) { plot.clearCrop(); showToast("Tanaman layu dibersihkan.") }
                rock != null -> showToast("Batu ini mengandung ${rock.label}. Pecahkan dengan beliung.")
                terrain == Terrain.POND -> showToast("Airnya jernih. Isi penyiram di sini, atau pancing ikannya.")
                terrain == Terrain.RIVER -> showToast("Arus Sungai Jernih mengalir pelan. Ada ikan berenang di dekat batu.")
                terrain == Terrain.LAKE -> showToast(
                    if (season == Season.WINTER) "Permukaan danau membeku." else "Danau Teduh berkilau. Sesekali ada ikan melompat."
                )
                plot?.crop != null -> {
                    val c = plot.crop!!
                    val left = (c.growDays - plot.age).coerceAtLeast(0)
                    showToast("${c.label}: $left hari lagi. " + if (plot.watered) "Sudah disiram." else "Belum disiram!")
                }
                else -> actionFlash = 0f
            }
            Tool.HOE -> when {
                terrain == Terrain.MINE -> showToast("Tanah tambang terlalu berbatu untuk dicangkul.")
                tx >= TOWN_X -> showToast("Ini tanah kota, bukan ladangmu.")
                !inField(tx, ty) -> showToast("Di luar batas ladang. Pak Danu di toko bisa memperluas ladangmu.")
                terrain != Terrain.GRASS || inPen(tx, ty) -> showToast("Tanah ini tidak bisa dicangkul.")
                plot != null && plot.dead -> if (spend(2)) plot.clearCrop()
                plot != null && plot.tilled -> Unit
                season == Season.WINTER -> showToast("Tanah membeku. Tunggu musim semi.")
                spend(2) -> {
                    val p = plot ?: Plot().also { plots[ty * MAP_W + tx] = it }
                    p.tilled = true
                    if (weather == Weather.RAIN) p.watered = true
                }
            }
            Tool.CAN -> when {
                isFishWater(terrain) -> { water = CAN_CAPACITY; showToast("Penyiram terisi penuh ($CAN_CAPACITY).") }
                plot == null || !plot.tilled || plot.watered -> Unit
                water <= 0 -> showToast("Penyiram kosong. Isi di kolam.")
                spend(1) -> { plot.watered = true; water-- }
            }
            Tool.SEEDS -> {
                val count = seeds[seedChoice] ?: 0
                when {
                    plot == null || !plot.tilled || plot.crop != null -> Unit
                    count <= 0 -> showToast("Benih ${seedChoice.label} habis. Beli di toko.")
                    seedChoice.season != season -> showToast("${seedChoice.label} hanya tumbuh di musim ${seedChoice.season.label}.")
                    spend(1) -> {
                        plot.crop = seedChoice
                        plot.age = 0
                        seeds[seedChoice] = count - 1
                    }
                }
            }
            Tool.FODDER -> showToast("Berikan pakan langsung ke sapi.")
            Tool.PICKAXE -> when {
                rock == null -> showToast(
                    if (terrain == Terrain.MINE) "Tidak ada batu di sini. Batu baru muncul lagi besok pagi."
                    else "Beliung untuk memecah batu di tambang, selatan alun-alun."
                )
                spend(MINE_STAMINA) -> {
                    rocks.remove(ty * MAP_W + tx)
                    add(bag, rock)
                    showToast("Dapat 1 ${rock.label}! Jual ke $MERCHANT_NAME (${rock.price}G).")
                }
            }
            Tool.ROD -> castLine(tx, ty, terrain)
        }
        touch()
    }

    // ---------------------------------------------------------------- memancing

    private fun castLine(tx: Int, ty: Int, t: Terrain) {
        when {
            !isFishWater(t) -> showToast("Hadap ke kolam, sungai, atau danau, lalu lempar kailnya.")
            season == Season.WINTER && t != Terrain.RIVER ->
                showToast("Airnya membeku. Sungai Jernih di selatan tetap mengalir.")
            spend(FISH_STAMINA) -> {
                fishPhase = FishPhase.WAIT
                fishWater = t
                // Hujan membuat ikan lebih cepat menyambar.
                fishTimer = (2.5f + Random.nextFloat() * 5f) * (if (weather == Weather.RAIN) .65f else 1f)
                bobberX = tx + .5f
                bobberZ = ty + .5f
            }
        }
    }

    private fun updateFishing(dt: Float) {
        if (fishPhase == FishPhase.NONE) return
        fishTimer -= dt
        if (fishTimer > 0f) return
        when (fishPhase) {
            FishPhase.WAIT -> {
                val f = pickWeighted(fishTable(fishWater, season))
                hooked = f
                fishPhase = FishPhase.BITE
                // Ikan mahal lebih gesit: jendela menariknya lebih pendek.
                fishTimer = if (f.price >= 200) .7f else 1.05f
                showToast("Pelampungnya tenggelam! Tarik!")
            }
            FishPhase.BITE -> { endFishing(); showToast("Yah... ikannya lepas.") }
            else -> endFishing()
        }
    }

    private fun reelIn() {
        when (fishPhase) {
            FishPhase.WAIT -> { endFishing(); showToast("Terlalu cepat! Tunggu sampai pelampungnya tenggelam.") }
            FishPhase.BITE -> {
                val f = hooked ?: return
                add(bag, f)
                caught = f
                fishPhase = FishPhase.CATCH
                fishTimer = 1.5f
                showToast(if (f == Item.BOOT) "Cuma sepatu butut..." else "Dapat ${f.label}! Kirim lewat kotak kiriman (${f.price}G).")
            }
            else -> Unit
        }
    }

    private fun endFishing() {
        fishPhase = FishPhase.NONE
        fishTimer = 0f
        hooked = null
        caught = null
    }

    // ---------------------------------------------------------------- kuda dan pemandian

    private fun mount() {
        val m = horse.mover
        player.x = m.targetX + .5f
        player.z = m.targetY + .5f
        player.fx = m.facing.dx.toFloat()
        player.fz = m.facing.dy.toFloat()
        player.yaw = atan2(player.fx, player.fz)
        // Kuda dipindah keluar peta supaya tidak menghalangi apa pun selama ditunggangi.
        m.teleport(-8, -8)
        riding = true
        if (!riddenToday) {
            riddenToday = true
            horse.affection = (horse.affection + 2).coerceAtMost(100)
        }
        showToast("Kamu menunggang ${horse.name}! Tekan Turun untuk turun.")
        touch()
    }

    /** Kuda diturunkan di petak sebelah pemain dan menunggu di sana sampai ditunggangi lagi atau malam tiba. */
    private fun dismount() {
        val d = facingDir()
        val side = if (d.dx == 0) listOf(Dir.LEFT, Dir.RIGHT) else listOf(Dir.UP, Dir.DOWN)
        val back = Dir.entries.first { it.dx == -d.dx && it.dy == -d.dy }
        for (dir in side + back + d) {
            val tx = player.tileX + dir.dx
            val ty = player.tileZ + dir.dy
            val t = map.terrain(tx, ty)
            // Jangan tinggalkan kuda di jembatan atau dermaga yang sempit.
            if (!walkable(tx, ty) || t == Terrain.BRIDGE || t == Terrain.PIER) continue
            if (cow.mover.occupies(tx, ty)) continue
            if (npcs.any { it.visible && it.mover.occupies(tx, ty) }) continue
            horse.mover.teleport(tx, ty)
            horse.mover.facing = d
            riding = false
            showToast("Kamu turun dari ${horse.name}.")
            touch()
            return
        }
        showToast("Tidak ada tempat untuk turun di sini.")
    }

    private fun soak() {
        if (soakedToday) {
            dialog = Dialog("Pemandian Air Panas", listOf("Kamu sudah berendam hari ini. Kalau kelamaan, kulitmu bisa keriput!"))
            return
        }
        soakedToday = true
        stamina = MAX_STAMINA
        minutes = (minutes + 60f).coerceAtMost(kotlin.math.max(minutes, DAY_END - 5f))
        dialog = Dialog(
            "Pemandian Air Panas",
            listOf("Kamu berendam di air hangat yang mengepul...", "Satu jam berlalu. Tenagamu pulih sepenuhnya!")
        )
        sceneVersion++
        touch()
    }

    private fun harvest(plot: Plot) {
        val crop = plot.crop ?: return
        add(bag, crop.produce)
        if (crop.regrowDays > 0) {
            plot.ready = false
            plot.age = crop.growDays - crop.regrowDays
        } else {
            plot.clearCrop()
        }
        showToast("Dapat 1 ${crop.produce.label}!")
    }

    private fun shipBag() {
        // Hasil tambang tidak diterima kotak kiriman; hanya pedagang yang membelinya.
        val shippable = bag.filterKeys { !it.ore }
        val oreLeft = bag.any { it.key.ore }
        if (shippable.isEmpty()) {
            val total = bin.entries.sumOf { it.key.price * it.value }
            val lines = mutableListOf(
                if (total > 0) "Isi kotak bernilai ${total}G. Dibayar setelah kamu tidur."
                else "Masukkan hasil panen dan susu ke sini. Uangnya dibayar setiap malam."
            )
            if (oreLeft) lines += "Hasil tambang tidak bisa dikirim. Jual ke $MERCHANT_NAME di lapak tambang setiap hari ${marketDaysText()}."
            dialog = Dialog("Kotak Kiriman", lines)
            return
        }
        val total = shippable.entries.sumOf { it.key.price * it.value }
        shippable.forEach { (item, n) -> bin[item] = (bin[item] ?: 0) + n; bag.remove(item) }
        showToast(
            if (oreLeft) "Dikirim! Nilai ${total}G dibayar malam ini. Hasil tambang tetap di tas."
            else "Dikirim! Nilai ${total}G dibayar malam ini."
        )
        touch()
    }

    // ---------------------------------------------------------------- pedagang tambang

    private fun visitStall() {
        if (merchantHere()) {
            merchantOpen = true
            touch()
            return
        }
        val lines = mutableListOf(
            "Lapak kayu ini kosong. Ada papan kecil bertuliskan:",
            "\"$MERCHANT_NAME, pembeli hasil tambang. Musim ini datang setiap hari ${marketDaysText()}, pukul 09:00 - 17:00.\""
        )
        lines += if (isMarketDay()) {
            if (minutes < MERCHANT_OPEN) "Hari ini hari $MERCHANT_NAME datang. Lapaknya buka pukul 09:00."
            else "$MERCHANT_NAME sudah pulang. Dia datang lagi hari ${marketDaysText()}."
        } else {
            "Hari ini hari ${weekdayName()}. Simpan dulu hasil tambangmu di tas."
        }
        dialog = Dialog("Lapak Tambang", lines)
    }

    /** Sapaan pedagang di panel jual, ditentukan sekali per hari agar tidak berganti setiap kali tampil. */
    fun merchantGreeting(): String {
        val lines = listOf(
            "Monggo, silakan! Batu bara sampai batu akik, semua saya beli dengan harga pas.",
            "Wah, tasmu kelihatan berat. Ayo kita timbang dulu hasil tambangnya.",
            "Saya cuma mampir dua kali seminggu. Jangan sampai ketinggalan, ya!",
            "Batu akik dari lembah ini terkenal sampai ke kota. Kalau dapat, bawa ke saya."
        )
        return lines[(weekday() + day * 3 + season.ordinal) % lines.size]
    }

    @Synchronized
    fun sellOre(item: Item, all: Boolean) {
        if (!item.ore || !merchantOpen) return
        val have = bag[item] ?: 0
        if (have <= 0) return
        val n = if (all) have else 1
        if (have - n > 0) bag[item] = have - n else bag.remove(item)
        gold += item.price * n
        showToast("Terjual ${n} ${item.label}: +${item.price * n}G")
        touch()
    }

    @Synchronized
    fun sellAllOre() {
        if (!merchantOpen) return
        val ores = bag.filterKeys { it.ore }
        if (ores.isEmpty()) return
        val total = ores.entries.sumOf { it.key.price * it.value }
        ores.keys.forEach { bag.remove(it) }
        gold += total
        showToast("Semua hasil tambang terjual: +${total}G")
        touch()
    }

    // ---------------------------------------------------------------- di dalam rumah

    private fun enterInterior(room: Interior) {
        inside = room
        outdoorYaw = camYaw
        // Ruangan dilihat dari arah pintu supaya dinding depan yang terpotong.
        camYaw = 0f
        player.place(room.doorX, room.h - 1)
        player.fx = 0f; player.fz = -1f; player.yaw = kotlin.math.PI.toFloat()
        sceneVersion++
        touch()
    }

    private fun exitInterior() {
        val room = inside ?: return
        inside = null
        player.place(room.outX, room.outY)
        camYaw = outdoorYaw
        sceneVersion++
        touch()
    }

    private fun useItem(f: Furniture) {
        dialog = when (f.use) {
            Use.SLEEP -> Dialog(null, listOf("Tidur dan akhiri hari ini?"), onYes = { endDay(false) })
            Use.CROP_GUIDE -> Dialog(f.title, cropGuide())
            Use.TV -> Dialog("Televisi", tvLines())
            Use.CALENDAR -> Dialog("Kalender", calendarLines())
            Use.INFO -> Dialog(f.title, f.lines)
        }
    }

    private fun cropGuide(): List<String> {
        val crops = CropType.entries.filter { it.season == season }
        if (crops.isEmpty()) {
            return listOf(
                "Buku \"Bertani Sepanjang Tahun\".",
                "Musim dingin tanah membeku. Rawat ternakmu dan bersiaplah menanam lagi di musim semi."
            )
        }
        val list = crops.joinToString("; ") { c ->
            if (c.regrowDays > 0) "${c.label} ${c.growDays} hari, berbuah lagi tiap ${c.regrowDays} hari"
            else "${c.label} ${c.growDays} hari"
        }
        return listOf(
            "Buku \"Bertani Musim ${season.label}\".",
            "Tanaman musim ini: $list.",
            "Tanaman hanya tumbuh pada hari ia disiram. Hujan menyiram semuanya untukmu."
        )
    }

    private fun tvLines(): List<String> {
        val hour = minutes / 60f
        val greet = when {
            hour < 11f -> "Selamat pagi"
            hour < 15f -> "Selamat siang"
            hour < 18f -> "Selamat sore"
            else -> "Selamat malam"
        }
        val tip = when (season) {
            Season.SPRING -> "Lobak cepat dipanen, cocok untuk modal awal."
            Season.SUMMER -> "Tomat dan jagung bisa dipanen berkali-kali. Rajin disiram, ya!"
            Season.AUTUMN -> "Labu lama tumbuhnya, tapi harganya paling mahal."
            Season.WINTER -> "Tanah membeku. Saatnya merawat ternak sepenuh hati."
        }
        return listOf(
            "\"$greet, pemirsa Saluran Tani!\"",
            "\"Cuaca hari ini di Lembah Pelangi: ${weather.label}. $tip\""
        )
    }

    private fun calendarLines(): List<String> {
        val left = DAYS_PER_SEASON - day
        return listOf(
            "${weekdayName()}, musim ${season.label} hari ke-$day, tahun $year.",
            if (left > 0) "$left hari lagi menuju musim ${season.next().label}."
            else "Besok sudah musim ${season.next().label}!"
        )
    }

    private fun interactCow() {
        when {
            tool == Tool.FODDER -> when {
                cow.fedToday -> showToast("${cow.name} sudah kenyang hari ini.")
                fodder <= 0 -> showToast("Pakan habis. Beli di toko.")
                else -> {
                    fodder--
                    cow.fedToday = true
                    cow.affection = (cow.affection + 1).coerceAtMost(100)
                    showToast("${cow.name} makan dengan lahap. Mooo!")
                }
            }
            cow.milkReady -> if (spend(2)) {
                val good = cow.affection >= 60
                add(bag, if (good) Item.MILK_GOOD else Item.MILK)
                cow.milkReady = false
                showToast(if (good) "Dapat Susu Super!" else "Dapat 1 Susu.")
            }
            !cow.brushedToday -> if (spend(1)) {
                cow.brushedToday = true
                cow.affection = (cow.affection + 3).coerceAtMost(100)
                showToast("Kamu mengelus ${cow.name}. Dia senang.")
            }
            else -> dialog = Dialog(
                cow.name,
                listOf(
                    "Mooo~",
                    "Kasih sayang: ${cow.affection}/100. " +
                        if (cow.fedToday) "Sudah makan hari ini." else "Belum makan hari ini!"
                )
            )
        }
        touch()
    }

    private fun interactHorse() {
        when {
            !horse.brushedToday -> if (spend(1)) {
                horse.brushedToday = true
                horse.affection = (horse.affection + 3).coerceAtMost(100)
                showToast("Kamu menyikat bulu ${horse.name} sampai mengilap. Hiiih! Sekarang dia siap ditunggangi.")
            }
            else -> { mount(); return }
        }
        touch()
    }

    private fun petDog() {
        val d = dog
        if (!d.pettedToday) {
            d.pettedToday = true
            d.affection = (d.affection + 3).coerceAtMost(100)
            showToast("${d.name} menggoyangkan ekornya dengan gembira!")
        } else {
            dialog = Dialog(d.name, listOf("Guk! Guk!", "Kasih sayang: ${d.affection}/100. ${d.name} suka mengikutimu keliling ladang."))
        }
        touch()
    }

    private fun faceTowardsPlayer(m: Mover) {
        val dx = player.x - (m.x + .5f)
        val dz = player.z - (m.y + .5f)
        m.facing = if (abs(dx) > abs(dz)) (if (dx > 0) Dir.RIGHT else Dir.LEFT) else (if (dz > 0) Dir.DOWN else Dir.UP)
    }

    private fun talkTo(n: Npc) {
        val home = inside != null
        if (home && n.asleep) {
            dialog = Dialog(n.name, listOf("Zzz... Zzz...", "${n.name} tidur nyenyak. Biarkan dia beristirahat."))
            return
        }
        if (!n.talkedToday) {
            n.talkedToday = true
            n.friendship = (n.friendship + 5).coerceAtMost(100)
        }
        faceTowardsPlayer(if (home) n.inMover else n.mover)
        // Tetap menghadap pemain sebentar setelah diajak bicara.
        n.wanderTimer = 4f
        val lines = when (n.id) {
            "gaddiel" -> gaddielLines(n)
            "darmo" -> darmoLines(n)
            else -> rumiLines(n)
        }
        if (home) {
            lines.add(0, if (n.id == "gaddiel") "Horas, lae! Masuklah. Rumah ini kubangun seperti rumah bolon di kampungku."
            else "Eh, ada tamu! Ayo masuk. Maaf rumahnya berantakan, mau kubuatkan teh?")
        }
        if (n.friendship >= 30 && Random.nextInt(4) == 0) {
            if (n.id == "darmo") {
                add(bag, Item.NILA)
                lines += "Ini, bawa satu ikan nila. Tangkapan saya pagi tadi."
            } else if (season != Season.WINTER) {
                val gift = CropType.entries.filter { it.season == season }.random()
                add(seeds, gift)
                lines += if (n.id == "gaddiel") "Ini ada benih ${gift.label}, bawalah. Mauliate sudah mau berteman!"
                else "Ini, ambil sebungkus benih ${gift.label}. Hadiah dariku."
            }
        }
        dialog = if (bag.isNotEmpty() && !n.giftedToday) {
            Dialog(n.name, lines + "(Beri hadiah untuk ${n.name}?)", onYes = { giftTarget = n })
        } else {
            Dialog(n.name, lines)
        }
        touch()
    }

    /** Memberi satu barang dari tas kepada [giftTarget]. Satu hadiah per warga per hari. */
    @Synchronized
    fun giveGift(item: Item) {
        val n = giftTarget ?: return
        val have = bag[item] ?: 0
        if (have <= 0) return
        if (have > 1) bag[item] = have - 1 else bag.remove(item)
        giftTarget = null
        n.giftedToday = true
        val taste = TASTES[n.id]
        val reaction = when {
            taste == null -> 0
            item in taste.loved -> 2
            item in taste.liked -> 1
            item in taste.disliked -> -1
            else -> 0
        }
        val delta = when (reaction) { 2 -> 15; 1 -> 8; -1 -> -5; else -> 3 }
        n.friendship = (n.friendship + delta).coerceIn(0, 100)
        val face = if (inside != null) n.inMover else n.mover
        faceTowardsPlayer(face)
        n.wanderTimer = 4f
        dialog = Dialog(n.name, listOf(giftLine(n, item, reaction), "(Keakraban dengan ${n.name}: ${n.friendship}/100)"))
        touch()
    }

    private fun giftLine(n: Npc, item: Item, reaction: Int): String = when (n.id) {
        "gaddiel" -> when (reaction) {
            2 -> "${item.label}?! Wah, lae! Malam ini kumasak arsik. Mauliate godang!"
            1 -> "Mauliate, lae. ${item.label} ini pasti berguna."
            -1 -> "Eh... ${item.label}? Hmm, ya sudah, kuterima saja."
            else -> "Oh, untukku? Terima kasih, lae."
        }
        "darmo" -> when (reaction) {
            2 -> "${item.label}! Cocok sekali buat bekal memancing. Matur nuwun, Nak."
            1 -> "Wah, terima kasih. ${item.label} lumayan buat di rumah."
            -1 -> if (item == Item.BOOT) "Sepatu butut lagi? Saya sendiri sudah dapat tiga minggu ini, hahaha."
            else "Hmm... saya kurang suka ${item.label}, tapi terima kasih."
            else -> "Hm, terima kasih, Nak."
        }
        else -> when (reaction) {
            2 -> "Ya ampun, ${item.label}! Ini kesukaanku. Kamu baik sekali!"
            1 -> "Terima kasih, ${item.label} ini bagus sekali."
            -1 -> "Oh... ${item.label}. Terima kasih, ya."
            else -> "Untukku? Terima kasih banyak."
        }
    }

    private fun darmoLines(n: Npc): MutableList<String> {
        val lines = mutableListOf<String>()
        lines += when {
            n.friendship < 20 -> "Ssst... pelan-pelan, nanti ikannya kabur. Saya Darmo, sudah tiga puluh tahun memancing di danau ini."
            n.friendship < 50 -> "Kalau pelampung sudah tenggelam, langsung tarik! Ikan tidak mau menunggu."
            else -> "Kamu sudah jadi pemancing sungguhan, Nak. Ikan batak di danau ini jarang sekali, tapi pernah ada yang dapat."
        }
        lines += when {
            season == Season.WINTER -> "Danaunya membeku. Kalau mau memancing, coba di sungai. Airnya tetap mengalir, dan sidat suka cuaca dingin."
            weather == Weather.RAIN -> "Hujan begini ikan malah lapar. Waktu terbaik untuk memancing!"
            season == Season.AUTUMN -> "Musim gugur, sidat mulai muncul di sungai. Harganya mahal, lho."
            season == Season.SUMMER -> "Musim panas ikan batak paling sering muncul. Pancing dari ujung dermaga."
            else -> "Di kolam ladangmu juga ada ikan nila dan lele. Coba saja, pakai pancing di bilah alat."
        }
        return lines
    }

    private fun gaddielLines(n: Npc): MutableList<String> {
        val lines = mutableListOf<String>()
        when {
            n.friendship < 20 -> {
                lines += "Horas! Aku Gaddiel, marga Sitorus. Aku merantau dari Toba ke lembah ini."
                lines += "Di kampung kami, kalau baru kenal, yang pertama ditanya pasti marganya. Senang berkenalan denganmu!"
            }
            n.friendship < 50 -> {
                lines += "Horas, lae! Ladangmu makin rapi saja. Bapakku dulu juga bertani di kampung."
                lines += "Kalau kau dapat ikan mas dari Danau Teduh, bawa padaku. Kumasakkan arsik, masakan kebanggaan kami."
            }
            else -> {
                lines += "Mauliate godang, lae! Kau sudah kuanggap saudara sendiri."
                lines += "Ulos ini kubawa dari kampung. Di adat kami, ulos diberikan sebagai tanda kasih dan berkat."
            }
        }
        lines += when {
            weather == Weather.RAIN -> "Hujan begini aku tetap jalan-jalan. Sudah biasa waktu di kampung!"
            season == Season.SPRING -> "Pagi begini aku rindu Danau Toba. Kabutnya turun pelan di atas air, indah sekali."
            season == Season.SUMMER -> "Panas begini, enaknya minum kopi sambil duduk di alun-alun."
            season == Season.AUTUMN -> "Musim panen begini, di kampung orang-orang bergotong royong di sawah."
            else -> "Dingin sekali! Untung aku pakai ulos, jadi tetap hangat."
        }
        return lines
    }

    private fun rumiLines(n: Npc): MutableList<String> {
        val lines = mutableListOf<String>()
        lines += when {
            n.friendship < 20 -> "Oh, kamu yang baru mengurus ladang di barat itu ya? Semangat!"
            n.friendship < 50 -> "Pagi-pagi sudah sampai kota. Ladangmu mulai kelihatan hidup."
            else -> "Senang sekali tiap hari ketemu kamu. Kota ini jadi ramai lagi."
        }
        lines += when (season) {
            Season.SPRING -> "Musim semi cocok untuk lobak dan kentang. Lobak cepat panen, lho."
            Season.SUMMER -> "Tomat dan jagung bisa dipanen berkali-kali. Jangan lupa disiram."
            Season.AUTUMN -> "Labu musim gugur harganya mahal. Sabar menunggu, hasilnya sepadan."
            Season.WINTER -> "Musim dingin tanah membeku. Rawat sapimu baik-baik, susunya tetap laku."
        }
        return lines
    }

    // ---------------------------------------------------------------- toko

    @Synchronized
    fun buySeed(c: CropType) {
        if (gold < c.seedPrice) { showToast("Uangmu tidak cukup."); return }
        gold -= c.seedPrice
        add(seeds, c)
        touch()
    }

    @Synchronized
    fun buyFodder() {
        if (gold < FODDER_PRICE) { showToast("Uangmu tidak cukup."); return }
        gold -= FODDER_PRICE
        fodder++
        touch()
    }

    @Synchronized
    fun buyMeal() {
        if (gold < 60) { showToast("Uangmu tidak cukup."); return }
        if (stamina >= MAX_STAMINA) { showToast("Kamu masih kenyang."); return }
        gold -= 60
        stamina = (stamina + 40).coerceAtMost(MAX_STAMINA)
        showToast("Nasi bungkus! Tenaga +40")
        touch()
    }

    /** Pak Danu menawarkan perluasan ladang; uang baru dipotong setelah pemain menjawab "Ya". */
    @Synchronized
    fun offerFieldUpgrade() {
        val next = FIELD_LEVELS.getOrNull(fieldLevel + 1) ?: return
        if (gold < next.price) { showToast("Uangmu tidak cukup."); return }
        dialog = Dialog(
            "Pak Danu",
            listOf("Mau kuperluas ladangmu jadi ${next.size}x${next.size} petak? Ongkosnya ${next.price} G."),
            onYes = { expandField() }
        )
    }

    @Synchronized
    private fun expandField() {
        val next = FIELD_LEVELS.getOrNull(fieldLevel + 1) ?: return
        if (gold < next.price) { showToast("Uangmu tidak cukup."); return }
        gold -= next.price
        fieldLevel++
        showToast("Beres! Ladangmu sekarang ${next.size}x${next.size} petak.")
        touch()
    }

    // ---------------------------------------------------------------- dialog

    fun advanceDialog() {
        val d = dialog ?: return
        if (d.isLast) {
            if (d.onYes == null) dialog = null
        } else d.page++
    }

    fun answer(yes: Boolean) {
        val d = dialog ?: return
        dialog = null
        if (yes) d.onYes?.invoke()
    }

    fun selectTool(t: Tool) {
        if (t == Tool.SEEDS && tool == Tool.SEEDS) {
            val list = CropType.entries
            seedChoice = list[(seedChoice.ordinal + 1) % list.size]
        }
        tool = t
        touch()
    }

    // ---------------------------------------------------------------- ganti hari

    @Synchronized
    fun endDay(passedOut: Boolean) {
        val report = mutableListOf<String>()
        if (passedOut) report += "Kamu pingsan karena begadang... Tenagamu hanya pulih separuh."

        val earned = bin.entries.sumOf { it.key.price * it.value }
        if (earned > 0) {
            gold += earned
            report += "Hasil penjualan: ${earned}G"
        }
        bin.clear()

        for (p in plots.values) {
            val crop = p.crop
            if (crop != null && !p.dead && !p.ready && p.watered) {
                p.age++
                if (p.age >= crop.growDays) p.ready = true
            }
            p.watered = false
        }

        if (cow.fedToday) {
            cow.milkReady = true
            cow.affection = (cow.affection + 2).coerceAtMost(100)
        } else {
            cow.milkReady = false
            cow.affection = (cow.affection - 8).coerceAtLeast(0)
            report += "${cow.name} kelaparan semalaman. Kasih sayangnya turun."
        }
        if (!cow.brushedToday) cow.affection = (cow.affection - 1).coerceAtLeast(0)
        if (!horse.brushedToday) horse.affection = (horse.affection - 1).coerceAtLeast(0)
        if (!dog.pettedToday) dog.affection = (dog.affection - 1).coerceAtLeast(0)
        cow.fedToday = false
        cow.brushedToday = false
        horse.brushedToday = false
        dog.pettedToday = false
        riding = false
        riddenToday = false
        soakedToday = false
        endFishing()

        day++
        if (day > DAYS_PER_SEASON) {
            day = 1
            season = season.next()
            if (season == Season.SPRING) year++
            var died = 0
            for (p in plots.values) {
                if (p.crop != null && p.crop?.season != season && !p.dead) { p.dead = true; p.ready = false; died++ }
            }
            report += "Musim berganti menjadi musim ${season.label}."
            if (died > 0) report += "$died tanaman musim lalu layu."
            // Awal musim = awal bulan: jadwal pedagang diacak ulang.
            rollMarketDays()
            report += "Jadwal baru: $MERCHANT_NAME datang ke tambang setiap hari ${marketDaysText()}."
        }
        respawnRocks()
        respawnForage()
        if (isMarketDay()) report += "Hari ini $MERCHANT_NAME membuka lapak di tambang (09:00 - 17:00)."

        weather = when {
            season == Season.WINTER -> if (Random.nextInt(10) < 3) Weather.SNOW else Weather.SUNNY
            Random.nextInt(100) < 25 -> Weather.RAIN
            else -> Weather.SUNNY
        }
        if (weather == Weather.RAIN) plots.values.filter { it.tilled }.forEach { it.watered = true }

        merchantOpen = false
        stamina = if (passedOut) MAX_STAMINA / 2 else MAX_STAMINA
        minutes = DAY_START.toFloat()
        wakeUpAtHome()
        joyX = 0f; joyY = 0f
        for (n in npcs) { n.visible = false; n.talkedToday = false; n.giftedToday = false; placeAtHome(n) }
        for (a in animals) a.mover.teleport(a.homeX, a.homeY)
        dog.goHome()

        dayReport = listOf("${weekdayName()}, Musim ${season.label} Hari $day - Tahun $year", "Cuaca: ${weather.label}") + report
        pendingSave = true
        touch()
    }

    /** Pagi hari pemain bangun di samping kasurnya, di dalam rumah. */
    private fun wakeUpAtHome() {
        val home = map.interior("home")
        if (home == null) {
            inside = null
            player.place(START_X, START_Y)
        } else {
            inside = home
            player.place(home.wakeX, home.wakeY)
        }
        camYaw = 0f
        outdoorYaw = 0f
        sceneVersion++
    }

    // ---------------------------------------------------------------- simpan

    private fun <K> add(map: MutableMap<K, Int>, key: K, n: Int = 1) {
        map[key] = (map[key] ?: 0) + n
    }

    /** Pen jalan-jalan sekitar rumah kota [homeX], diperluas supaya selalu mencakup alun-alun
     * juga (warga perlu bisa berjalan dari rumahnya ke alun-alun lewat trotoar/jalan). */
    private fun townWanderPen(homeX: Int): Pen {
        val x0 = min(homeX - 2, 35).coerceAtLeast(TOWN_ROW_X0)
        val x1 = max(homeX + 2, 47).coerceAtMost(TOWN_ROW_X1)
        return Pen(x0, 1, x1, 19)
    }

    /** Selaraskan homeX/homeY/area Gaddiel dan Bu Rumi dengan posisi rumah kota saat ini.
     * Dipanggil tiap kali [regenerateTown] mengacak ulang atau memulihkan tata letak kota. */
    private fun syncTownNpcHomes() {
        map.interior("rumi")?.let { room ->
            rumi.homeX = room.outX; rumi.homeY = room.outY
            rumi.area = townWanderPen(rumi.homeX)
        }
        map.interior("gaddiel")?.let { room ->
            gaddiel.homeX = room.outX; gaddiel.homeY = room.outY
            // Gaddiel tetap suka jalan-jalan ke seluruh kota, bukan cuma dekat rumahnya.
            gaddiel.area = Pen(TOWN_ROW_X0, 1, TOWN_ROW_X1, 19)
        }
    }

    /** Acak ulang (permainan baru) atau pulihkan ([saved], dari simpanan) tata letak rumah
     * kota, lalu selaraskan rumah warga dan beri tahu renderer untuk membangun ulang dunia. */
    private fun regenerateTown(saved: List<TownSlot>? = null) {
        map.regenerateTown(saved)
        syncTownNpcHomes()
        mapVersion++
    }

    private fun newGameValues() {
        gold = 500; day = 1; season = Season.SPRING; year = 1
        minutes = DAY_START.toFloat(); weather = Weather.SUNNY
        stamina = MAX_STAMINA; water = CAN_CAPACITY; fodder = 5
        seeds.clear(); seeds[CropType.TURNIP] = 6
        bag.clear(); bin.clear(); plots.clear(); fieldLevel = 0
        rollMarketDays(); respawnRocks(); respawnForage()
        regenerateTown()
        merchantOpen = false
        giftTarget = null; bagOpen = false
        riding = false; riddenToday = false; soakedToday = false
        endFishing()
        tool = Tool.HAND; seedChoice = CropType.TURNIP
        inside = null
        player.place(START_X, START_Y)
        for (a in animals) a.reset()
        dog.goHome(); dog.affection = 10; dog.pettedToday = false
        for (n in npcs) { n.reset(); placeAtHome(n) }
        camYaw = 0f
        outdoorYaw = 0f
        sceneVersion++
        version++
    }

    @Synchronized
    fun newGame(ctx: Context) {
        newGameValues()
        showTitle = false
        dialog = Dialog(
            "Kepala Desa",
            listOf(
                "Selamat datang di Lembah Pelangi! Ladang tua di barat lembah ini sekarang milikmu.",
                "Tanah garapanmu ada di selatan jalan: ${FIELD_LEVELS[0].size}x${FIELD_LEVELS[0].size} petak yang dibatasi papan kayu. Hanya di dalamnya tanah bisa dicangkul.",
                "Kamu punya 6 benih lobak. Cangkul tanah, tanam benih, lalu siram setiap hari.",
                "Sapimu ${cow.name} ada di kandang sapi, dan kudamu ${horse.name} di kandang kuda. Beri sapi pakan setiap hari agar besok bisa diperah.",
                "Anjingmu ${dog.name} tinggal di rumah anjing di sebelah rumahmu. Dia suka ikut kamu keliling ladang.",
                "Ikuti jalan ke timur untuk sampai ke kota. Ada toko, alun-alun, dan warga seperti Bu Rumi dan Gaddiel Sitorus. Mampirlah ke rumah mereka!",
                "Dari alun-alun ada jalan ke selatan menuju tambang batu. Pecahkan batu dengan beliung; batunya muncul lagi setiap pagi.",
                "Hasil tambang hanya dibeli $MERCHANT_NAME, dua kali seminggu. Musim ini dia datang hari ${marketDaysText()}, dan harinya diacak ulang setiap awal musim.",
                "Pak Danu di toko menjual benih. Kalau uangmu cukup, dia juga bisa memperluas ladangmu.",
                "Di selatan ladangmu ada jalan hutan menuju Sungai Jernih, Danau Teduh, dan pemandian air panas. Bawa pancingmu dan pungut hasil hutan di sepanjang jalan.",
                "Sikat ${horse.name} setiap hari, lalu tunggangi dia supaya cepat sampai ke mana-mana. Warga juga senang diberi hadiah.",
                "Kirim hasil panen lewat kotak kayu di depan rumah. Kalau lelah, masuk ke rumah dan tidur di kasur. Geser layar untuk memutar kamera. Selamat bertani!"
            )
        )
        save(ctx)
        touch()
    }

    fun hasSave(ctx: Context): Boolean = prefs(ctx).contains(KEY)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("farm_save", Context.MODE_PRIVATE)

    @Synchronized
    fun save(ctx: Context) {
        val o = JSONObject()
        o.put("gold", gold); o.put("day", day); o.put("season", season.name); o.put("year", year)
        o.put("minutes", minutes.toDouble()); o.put("weather", weather.name)
        o.put("stamina", stamina); o.put("water", water); o.put("fodder", fodder)
        o.put("px", player.x.toDouble()); o.put("pz", player.z.toDouble())
        o.put("room", inside?.id ?: "")
        o.put("seeds", mapToJson(seeds)); o.put("bag", mapToJson(bag)); o.put("bin", mapToJson(bin))
        o.put("cowAff", cow.affection); o.put("cowFed", cow.fedToday)
        o.put("cowMilk", cow.milkReady); o.put("cowBrush", cow.brushedToday)
        o.put("horseAff", horse.affection); o.put("horseBrush", horse.brushedToday)
        o.put("dogAff", dog.affection); o.put("dogPet", dog.pettedToday)
        o.put("field", fieldLevel)
        o.put("town", JSONArray().apply {
            map.townSlots().forEach { put(JSONObject().put("k", it.kind.name).put("x", it.x).put("y", it.y)) }
        })
        o.put("market", JSONArray().apply { marketDays.forEach { put(it) } })
        o.put("rocks", JSONObject().apply { rocks.forEach { (i, ore) -> put(i.toString(), ore.name) } })
        o.put("forage", JSONObject().apply { forage.forEach { (i, item) -> put(i.toString(), item.name) } })
        o.put("soaked", soakedToday); o.put("ridden", riddenToday)
        val people = JSONObject()
        for (n in npcs) people.put(n.id, JSONObject().put("f", n.friendship).put("t", n.talkedToday).put("g", n.giftedToday))
        o.put("npcs", people)
        val arr = JSONArray()
        for ((i, p) in plots) {
            arr.put(JSONObject().apply {
                put("i", i); put("t", p.tilled); put("w", p.watered)
                put("c", p.crop?.name ?: ""); put("a", p.age); put("r", p.ready); put("d", p.dead)
            })
        }
        o.put("plots", arr)
        prefs(ctx).edit().putString(KEY, o.toString()).apply()
    }

    @Synchronized
    fun load(ctx: Context): Boolean {
        val raw = prefs(ctx).getString(KEY, null) ?: return false
        return try {
            val o = JSONObject(raw)
            newGameValues()
            gold = o.getInt("gold"); day = o.getInt("day"); year = o.getInt("year")
            season = Season.valueOf(o.getString("season"))
            minutes = o.getDouble("minutes").toFloat()
            weather = Weather.valueOf(o.getString("weather"))
            stamina = o.getInt("stamina"); water = o.getInt("water"); fodder = o.getInt("fodder")
            seeds.clear(); jsonToMap(o.getJSONObject("seeds"), seeds) { CropType.valueOf(it) }
            jsonToMap(o.getJSONObject("bag"), bag) { Item.valueOf(it) }
            jsonToMap(o.getJSONObject("bin"), bin) { Item.valueOf(it) }
            // Simpanan lama tanpa tata letak kota memakai hasil acak dari newGameValues() di atas.
            o.optJSONArray("town")?.let { arr ->
                val slots = (0 until arr.length()).mapNotNull { i ->
                    val so = arr.getJSONObject(i)
                    val kind = runCatching { Building.Kind.valueOf(so.getString("k")) }.getOrNull() ?: return@mapNotNull null
                    TownSlot(kind, so.getInt("x"), so.getInt("y"))
                }
                if (slots.size == 4) regenerateTown(slots)
            }
            val px = o.optDouble("px", START_X + .5).toFloat()
            val pz = o.optDouble("pz", START_Y + .5).toFloat()
            // "px"/"pz" memakai koordinat ruangan kalau pemain disimpan saat berada di dalam rumah.
            val room = map.interior(o.optString("room", ""))
            if (room != null) {
                inside = room
                if (room.walkable(floor(px).toInt(), floor(pz).toInt())) { player.x = px; player.z = pz }
                else player.place(room.doorX, room.h - 1)
            } else if (map.terrain(floor(px).toInt(), floor(pz).toInt()).walkable) {
                player.x = px; player.z = pz
            }
            cow.affection = o.getInt("cowAff"); cow.fedToday = o.getBoolean("cowFed")
            cow.milkReady = o.getBoolean("cowMilk"); cow.brushedToday = o.getBoolean("cowBrush")
            horse.affection = o.optInt("horseAff", 10); horse.brushedToday = o.optBoolean("horseBrush", false)
            dog.affection = o.optInt("dogAff", 10); dog.pettedToday = o.optBoolean("dogPet", false)
            o.optJSONObject("npcs")?.let { people ->
                for (n in npcs) people.optJSONObject(n.id)?.let {
                    n.friendship = it.optInt("f", 0)
                    n.talkedToday = it.optBoolean("t", false)
                    n.giftedToday = it.optBoolean("g", false)
                }
            }
            soakedToday = o.optBoolean("soaked", false)
            riddenToday = o.optBoolean("ridden", false)
            // Simpanan lama tanpa hasil hutan memakai isi acak dari newGameValues().
            o.optJSONObject("forage")?.let { fo ->
                forage.clear()
                for (key in fo.keys()) {
                    val item = runCatching { Item.valueOf(fo.getString(key)) }.getOrNull() ?: continue
                    key.toIntOrNull()?.let { if (item.kind == ItemKind.FORAGE) forage[it] = item }
                }
            }
            fieldLevel = o.optInt("field", 0).coerceIn(0, FIELD_LEVELS.lastIndex)
            // Simpanan lama tanpa data tambang memakai jadwal dan batu acak dari newGameValues().
            o.optJSONArray("market")?.let { arr ->
                val days = (0 until arr.length()).map { arr.getInt(it) }.filter { it in WEEKDAYS.indices }.distinct()
                if (days.size == 2) { marketDays.clear(); marketDays += days }
            }
            o.optJSONObject("rocks")?.let { ro ->
                rocks.clear()
                for (key in ro.keys()) {
                    val ore = runCatching { Item.valueOf(ro.getString(key)) }.getOrNull() ?: continue
                    key.toIntOrNull()?.let { if (ore.ore) rocks[it] = ore }
                }
            }
            val arr = o.getJSONArray("plots")
            for (k in 0 until arr.length()) {
                val po = arr.getJSONObject(k)
                val idx = po.getInt("i")
                // Simpanan lama bisa punya petak di luar ladang; petak itu kembali menjadi rumput.
                if (!inField(idx % MAP_W, idx / MAP_W)) continue
                val p = Plot()
                p.tilled = po.getBoolean("t"); p.watered = po.getBoolean("w")
                val c = po.getString("c")
                p.crop = if (c.isEmpty()) null else CropType.valueOf(c)
                p.age = po.getInt("a"); p.ready = po.getBoolean("r"); p.dead = po.getBoolean("d")
                plots[idx] = p
            }
            showTitle = false
            touch()
            true
        } catch (e: Exception) {
            newGameValues()
            false
        }
    }

    private fun <K : Enum<K>> mapToJson(m: Map<K, Int>) =
        JSONObject().apply { m.forEach { (k, v) -> if (v > 0) put(k.name, v) } }

    private fun <K> jsonToMap(o: JSONObject, out: MutableMap<K, Int>, parse: (String) -> K) {
        for (key in o.keys()) out[parse(key)] = o.getInt(key)
    }

    companion object {
        // Kunci baru karena peta berubah (indeks petak ladang ikut berubah).
        private const val KEY = "save_v3"
    }
}
