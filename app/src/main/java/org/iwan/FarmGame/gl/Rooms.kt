package org.iwan.FarmGame.gl

import org.iwan.FarmGame.game.Building
import org.iwan.FarmGame.game.Dir
import org.iwan.FarmGame.game.Furn
import org.iwan.FarmGame.game.Furniture
import org.iwan.FarmGame.game.Interior
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Bagian dalam rumah. Ruangan dibangun di koordinat ruangannya sendiri (lantai x 0..w, z 0..h).
 * Setiap dinding punya versi penuh dan versi rendah. Renderer memakai versi rendah untuk dinding
 * yang berada di antara kamera dan ruangan, jadi isi ruangan selalu terlihat.
 */

const val WALL_T = .18f
private const val STUB_H = .32f
private const val DOOR_W = .92f
private const val DOOR_H = 2.05f
private const val BED_TOP = .5f
private const val BED_TOP_LOW = .26f

private const val GORGA_RED = 0xA0281E
private const val GORGA_WHITE = 0xF2EEE6
private const val GORGA_BLACK = 0x1E1A18

private class Theme(
    val floorA: Int, val floorB: Int, val tiles: Boolean,
    val wall: Int, val wainscot: Int?, val trim: Int, val beam: Int?,
    val curtain: Int?, val rug: Int, val rugTrim: Int,
    val wood: Int, val woodDark: Int, val fabric: Int,
    val blanket: Int, val sheet: Int, val cabinet: Int, val frame: Int,
    val wallH: Float,
    val stripes: Boolean = false,
    val gorga: Boolean = false,
    val lowBed: Boolean = false,
    /** Pondok Bu Rumi: selimut perca, taplak renda, kompor email. */
    val cottage: Boolean = false
)

private val FARMHOUSE = Theme(
    floorA = 0xB98A5A, floorB = 0xA47548, tiles = false,
    wall = 0xF0E2C4, wainscot = 0xB88A5E, trim = 0x6B4A2E, beam = 0x6B4A2E,
    curtain = 0xC9564C, rug = 0xB0443A, rugTrim = 0xF2E6C8,
    wood = 0x9A6A3C, woodDark = 0x5E4430, fabric = 0x6E8B4A,
    blanket = 0xC0504A, sheet = 0xF4EFE4, cabinet = 0xE8DCC4, frame = 0x6B4A2E,
    wallH = 2.5f
)

private val TOWN = Theme(
    floorA = 0xE6DFD0, floorB = 0xC9BEA6, tiles = true,
    wall = 0xF2F0EA, wainscot = 0x5A7AA8, trim = 0x2F4A70, beam = null,
    curtain = 0x3F5E8C, rug = 0x8C2F39, rugTrim = 0xD9B44A,
    wood = 0x8A5A30, woodDark = 0x5A3A20, fabric = 0x9A3A44,
    blanket = 0x3F5E8C, sheet = 0xF4F2EC, cabinet = 0xF2F0EA, frame = 0xF7F3EA,
    wallH = 2.7f
)

private val COTTAGE = Theme(
    floorA = 0xC9A06E, floorB = 0xB48A5C, tiles = false,
    wall = 0xF6E7D4, wainscot = null, trim = 0x7A4E9A, beam = null,
    curtain = 0xC8A8DC, rug = 0xC99AC4, rugTrim = 0xF3E9D6,
    wood = 0xA87850, woodDark = 0x6E4A30, fabric = 0xD98A9A,
    blanket = 0x9A6AB8, sheet = 0xFFF6EE, cabinet = 0xDCE8DA, frame = 0xF7F3EA,
    wallH = 2.45f, stripes = true, cottage = true
)

private val BATAK = Theme(
    floorA = 0x6E4A2E, floorB = 0x5A3B24, tiles = false,
    wall = 0x4A2E1C, wainscot = null, trim = 0x2A1A10, beam = 0x2A1A10,
    curtain = null, rug = 0x8E1B1B, rugTrim = 0xF2EEE6,
    wood = 0x6E4628, woodDark = 0x3B2A1E, fabric = 0x8E1B1B,
    blanket = 0x8E1B1B, sheet = 0xE8DCC4, cabinet = 0x4A2E1C, frame = GORGA_RED,
    wallH = 2.25f, gorga = true, lowBed = true
)

private fun themeOf(room: Interior): Theme = when (room.building.kind) {
    Building.Kind.TOWNHOUSE -> TOWN
    Building.Kind.COTTAGE -> COTTAGE
    Building.Kind.BATAK -> BATAK
    else -> FARMHOUSE
}

/** Tinggi permukaan kasur, untuk warga yang tidur. */
fun bedTop(room: Interior): Float = if (themeOf(room).lowBed) BED_TOP_LOW else BED_TOP

fun blanketColor(room: Interior): Int = themeOf(room).blanket

/** Warna latar di luar ruangan. */
const val ROOM_VOID = 0x15110D

class WallBuild(val full: MeshBuilder, val stub: MeshBuilder, val glass: MeshBuilder)

/**
 * [room] lantai dan perabot, [glow] bagian yang bercahaya sendiri (api, layar, kap lampu),
 * [shadows] bayangan lembut di lantai, [walls] dinding belakang, kiri, kanan, depan.
 * Kaca jendela dan lubang pintu ada di [WallBuild.glass], digambar dengan warna langit di luar.
 */
class InteriorBuild(val room: MeshBuilder, val glow: MeshBuilder, val shadows: MeshBuilder, val walls: List<WallBuild>)

fun buildInterior(room: Interior): InteriorBuild {
    val t = themeOf(room)
    val b = MeshBuilder(1 shl 17)
    val gl = MeshBuilder(1 shl 12)
    val sh = MeshBuilder(1 shl 12).apply { alpha = .3f }
    floor(b, room, t)
    wallShadows(sh, room)
    doormat(b, room)
    for (f in room.items) if (!f.kind.onWall) furniture(b, gl, sh, f, t)
    val walls = List(4) { side -> buildWall(room, t, side) }
    return InteriorBuild(b, gl, sh, walls)
}

// ---------------------------------------------------------------- dinding

/** 0 = belakang (z = 0), 1 = kiri (x = 0), 2 = kanan (x = w), 3 = depan (z = h, berpintu). */
private fun buildWall(room: Interior, t: Theme, side: Int): WallBuild {
    val full = MeshBuilder(1 shl 14)
    val stub = MeshBuilder(1 shl 11)
    val glass = MeshBuilder(1 shl 9)
    val w = room.w.toFloat()
    val h = room.h.toFloat()
    val len = if (side == 1 || side == 2) h else w
    // Setiap dinding dibangun di bingkai lokal: memanjang di +x dari 0 sampai len,
    // muka dalam di z = 0 menghadap +z (ke dalam ruangan), tebal ke arah -z.
    val all = arrayOf(full, stub, glass)
    for (m in all) {
        m.push()
        when (side) {
            0 -> Unit
            1 -> { m.translate(0f, 0f, h); m.rotY(90f) }
            2 -> { m.translate(w, 0f, 0f); m.rotY(-90f) }
            else -> { m.translate(w, 0f, h); m.rotY(180f) }
        }
    }
    val door = if (side == 3) w - (room.doorX + .5f) else null
    val items = room.items.filter { it.kind.onWall && wallOf(room, it) == side }
    val spans = items.map { along(room, it, side) to (if (side == 1 || side == 2) it.h else it.w).toFloat() }
    wallBody(full, stub, glass, len, corners = side == 0 || side == 3, door = door, t = t, spans = spans)
    for ((i, f) in items.withIndex()) wallItem(full, glass, f, spans[i].first, spans[i].second, t)
    for (m in all) m.pop()
    return WallBuild(full, stub, glass)
}

private fun wallOf(room: Interior, f: Furniture): Int = when {
    f.y < 0 -> 0
    f.x < 0 -> 1
    f.x >= room.w -> 2
    else -> 3
}

/** Titik tengah benda dinding di sepanjang dinding, dalam bingkai lokal dinding itu. */
private fun along(room: Interior, f: Furniture, side: Int): Float = when (side) {
    0 -> f.x + f.w / 2f
    1 -> room.h - (f.y + f.h / 2f)
    2 -> f.y + f.h / 2f
    else -> room.w - (f.x + f.w / 2f)
}

private fun wallBody(
    full: MeshBuilder, stub: MeshBuilder, glass: MeshBuilder, len: Float, corners: Boolean,
    door: Float?, t: Theme, spans: List<Pair<Float, Float>>
) {
    val x0 = if (corners) -WALL_T else 0f
    val x1 = if (corners) len + WALL_T else len
    val hgt = t.wallH
    val segs = if (door == null) listOf(x0 to x1) else listOf(x0 to door - DOOR_W / 2, door + DOOR_W / 2 to x1)
    val cut = shade(t.wall, .42f)
    val cap = shade(t.trim, .9f)
    for ((a, c) in segs) {
        full.box(a, 0f, -WALL_T, c, hgt, 0f, t.wall, cap)
        stub.box(a, 0f, -WALL_T, c, STUB_H, 0f, t.wall, cut)
        // Hiasan hanya di muka dalam, tidak di bagian sudut.
        val ia = max(a, 0f)
        val ic = min(c, len)
        if (ic <= ia) continue
        for (m in arrayOf(full, stub)) m.box(ia, 0f, 0f, ic, .14f, .035f, t.trim)
        t.wainscot?.let { wc ->
            full.box(ia, .14f, 0f, ic, .95f, .02f, wc)
            full.box(ia, .93f, 0f, ic, 1.0f, .045f, t.trim)
            stub.box(ia, .14f, 0f, ic, STUB_H, .02f, wc)
        }
        full.box(ia, hgt - .12f, 0f, ic, hgt, .05f, t.trim)
        if (t.stripes) {
            var sx = ia + .15f
            while (sx < ic - .05f) {
                full.box(sx - .035f, .14f, 0f, sx + .035f, hgt - .12f, .006f, shade(t.wall, .93f))
                sx += .3f
            }
        }
        if (t.gorga) {
            val y0 = hgt - .6f
            val y1 = hgt - .16f
            full.box(ia, y0, 0f, ic, y1, .02f, GORGA_RED)
            full.box(ia, y0 - .04f, 0f, ic, y0, .03f, GORGA_BLACK)
            full.box(ia, y1, 0f, ic, y1 + .04f, .03f, GORGA_BLACK)
            gorgaZigzag(full, ia, ic, y0 + .05f, y1 - .05f, .025f)
        }
    }
    if (door != null) {
        val d0 = door - DOOR_W / 2
        val d1 = door + DOOR_W / 2
        full.box(d0, DOOR_H, -WALL_T, d1, hgt, 0f, t.wall, cap)
        full.box(d0 - .09f, 0f, -.02f, d0, DOOR_H + .1f, .05f, t.woodDark)
        full.box(d1, 0f, -.02f, d1 + .09f, DOOR_H + .1f, .05f, t.woodDark)
        full.box(d0 - .09f, DOOR_H, -.02f, d1 + .09f, DOOR_H + .1f, .05f, t.woodDark)
        // Cahaya luar terlihat di lubang pintu.
        val z = -WALL_T * .5f
        glass.quad(d0, 0f, z, d1, 0f, z, d1, DOOR_H, z, d0, DOOR_H, z, 0xB8D8A8, 0xB8D8A8, 0xFFFFFF, 0xFFFFFF)
        for (m in arrayOf(full, stub)) m.box(d0, 0f, -WALL_T, d1, .03f, .02f, t.woodDark)
    }
    // Tiang kayu di sudut, dan di tengah dinding kalau tidak tertutup benda dinding atau pintu.
    t.beam?.let { bc ->
        val posts = mutableListOf(.07f, len - .07f)
        val mid = len / 2
        val blocked = spans.any { (c, s) -> abs(mid - c) < s / 2 + .2f } || (door != null && abs(mid - door) < 1f)
        if (!blocked) posts += mid
        for (px in posts) full.box(px - .07f, 0f, 0f, px + .07f, hgt, .07f, bc)
    }
}

/** Pola gorga zigzag: segitiga putih menghadap atas dan hitam menghadap bawah di bidang z. */
private fun gorgaZigzag(m: MeshBuilder, a: Float, c: Float, y0: Float, y1: Float, z: Float) {
    val n = ((c - a) / .3f).toInt().coerceAtLeast(1)
    val step = (c - a) / n
    m.setCenter((a + c) / 2, (y0 + y1) / 2, z - 1f)
    for (i in 0 until n) {
        val u0 = a + i * step
        val u1 = u0 + step
        val um = (u0 + u1) / 2
        m.tri(u0, y0, z, u1, y0, z, um, y1, z, GORGA_WHITE)
        if (i < n - 1) m.tri(um, y1, z + .001f, um + step, y1, z + .001f, u1, y0, z + .001f, GORGA_BLACK)
    }
    m.clearCenter()
}

// ---------------------------------------------------------------- lantai

private fun floor(b: MeshBuilder, room: Interior, t: Theme) {
    val w = room.w
    val h = room.h
    b.upHint = true
    if (t.tiles) {
        b.quad(0f, 0f, 0f, w.toFloat(), 0f, 0f, w.toFloat(), 0f, h.toFloat(), 0f, 0f, h.toFloat(), shade(t.floorB, .72f))
        val g = .02f
        for (y in 0 until h) for (x in 0 until w) {
            val col = shade(if ((x + y) % 2 == 0) t.floorA else t.floorB, .97f + hash2(x, y) * .06f)
            b.quad(x + g, .002f, y + g, x + 1 - g, .002f, y + g, x + 1 - g, .002f, y + 1 - g, x + g, .002f, y + 1 - g, col)
        }
    } else {
        // Papan kayu memanjang ke arah x, empat papan per petak, sambungannya berselang-seling.
        val seam = shade(t.floorB, .62f)
        for (r in 0 until h * 4) {
            val z0 = r * .25f
            val z1 = z0 + .25f
            var x = -(r % 3) * .7f
            var k = 0
            while (x < w) {
                val len = 1.6f + hash2(r, k) * 1.2f
                val xa = max(x, 0f)
                val xb = min(x + len, w.toFloat())
                if (xb > xa) {
                    val col = mix(t.floorA, t.floorB, hash2(r * 7 + k, 3))
                    b.quad(xa, 0f, z0, xb, 0f, z0, xb, 0f, z1 - .014f, xa, 0f, z1 - .014f, col)
                    b.quad(xa, 0f, z1 - .014f, xb, 0f, z1 - .014f, xb, 0f, z1, xa, 0f, z1, seam)
                    if (xb < w) b.quad(xb - .014f, .001f, z0, xb, .001f, z0, xb, .001f, z1, xb - .014f, .001f, z1, seam)
                }
                x += len
                k++
            }
        }
    }
    b.upHint = false
}

/** Lantai sedikit lebih gelap di kaki dinding. */
private fun wallShadows(sh: MeshBuilder, room: Interior) {
    val w = room.w.toFloat()
    val h = room.h.toFloat()
    val y = .004f
    sh.upHint = true
    for ((a, d) in listOf(.2f to .16f, .1f to .45f)) {
        sh.alpha = a
        sh.quad(0f, y, 0f, w, y, 0f, w, y, d, 0f, y, d, 0)
        sh.quad(0f, y, 0f, d, y, 0f, d, y, h, 0f, y, h, 0)
        sh.quad(w - d, y, 0f, w, y, 0f, w, y, h, w - d, y, h, 0)
        sh.quad(0f, y, h - d, w, y, h - d, w, y, h, 0f, y, h, 0)
    }
    sh.alpha = .3f
    sh.upHint = false
}

private fun doormat(b: MeshBuilder, room: Interior) {
    val x = room.doorX.toFloat()
    val z = room.h.toFloat()
    b.box(x + .12f, 0f, z - .66f, x + .88f, .018f, z - .1f, 0x7A5A3A)
    b.box(x + .2f, .018f, z - .58f, x + .8f, .022f, z - .18f, 0xA8844E)
}

// ---------------------------------------------------------------- perabot

/**
 * Perabot dibangun di bingkai lokal: titik (0, 0, 0) di tengah petaknya, muka menghadap +z,
 * lebar [lw] di sumbu x dan dalam [ld] di sumbu z. Sisi belakang (z negatif) biasanya menempel dinding.
 */
private fun furniture(b: MeshBuilder, gl: MeshBuilder, sh: MeshBuilder, f: Furniture, t: Theme) {
    val sideways = f.facing == Dir.LEFT || f.facing == Dir.RIGHT
    val lw = (if (sideways) f.h else f.w).toFloat()
    val ld = (if (sideways) f.w else f.h).toFloat()
    val yaw = when (f.facing) {
        Dir.DOWN -> 0f
        Dir.UP -> 180f
        Dir.RIGHT -> 90f
        Dir.LEFT -> -90f
    }
    val all = arrayOf(b, gl, sh)
    for (m in all) {
        m.push()
        m.translate(f.x + f.w / 2f, 0f, f.y + f.h / 2f)
        m.rotY(yaw)
    }
    if (f.kind.solid) sh.disc(0f, .006f, 0f, lw * .5f, ld * .5f, 18, 0)
    when (f.kind) {
        Furn.BED -> bed(b, t, lw, ld)
        Furn.NIGHTSTAND -> nightstand(b, gl, t)
        Furn.BOOKSHELF -> bookshelf(b, t, f.x * 7 + f.y * 3)
        Furn.CUPBOARD -> cupboard(b, t, lw, trophies = false)
        Furn.TROPHY_CASE -> cupboard(b, t, lw, trophies = true)
        Furn.COUNTER -> counter(b, t, lw)
        Furn.STOVE -> stove(b, gl, t)
        Furn.TABLE -> table(b, t, lw, ld)
        Furn.COFFEE_TABLE -> coffeeTable(b, t, lw, ld)
        Furn.CHAIR -> chair(b, t)
        Furn.ARMCHAIR -> seat(b, t, .34f)
        Furn.SOFA -> seat(b, t, lw / 2 - .08f)
        Furn.ROCKING_CHAIR -> rockingChair(b, t)
        Furn.DESK -> desk(b, gl, t, lw)
        Furn.TV -> tv(b, gl, t)
        Furn.CHEST -> chest(b, t, lw, ld)
        Furn.PLANT -> plant(b, t, hash2(f.x, f.y))
        Furn.FLAG -> flag(b)
        Furn.BASKET -> basket(b)
        Furn.HEARTH -> hearth(b, gl, t)
        Furn.ULOS_RACK -> ulosRack(b, lw)
        Furn.DRUMS -> drums(b, t)
        Furn.RUG -> rug(b, t, lw, ld)
        Furn.MAT -> mat(b, lw, ld)
        else -> Unit
    }
    for (m in all) m.pop()
}

private fun bed(b: MeshBuilder, t: Theme, lw: Float, ld: Float) {
    val hw = lw / 2 - .05f
    val hd = ld / 2 - .05f
    if (t.lowBed) {
        // Kasur tipis di atas alas kayu rendah, berselimut ulos.
        val top = BED_TOP_LOW
        b.box(-hw, 0f, -hd, hw, .1f, hd, t.woodDark, shade(t.woodDark, 1.15f))
        b.box(-hw + .05f, .1f, -hd + .05f, hw - .05f, top, hd - .05f, t.sheet)
        b.sphere(0f, top + .05f, -hd + .28f, .28f, .07f, .14f, 10, 4, 0xF4EEE0, 0xD9D0C0)
        b.box(-hw + .02f, top - .03f, -hd + .62f, hw - .02f, top + .04f, hd - .03f, t.blanket)
        for (k in 0 until 5) {
            val z = -hd + .8f + k * .22f
            b.box(-hw + .02f, top + .04f, z, hw - .02f, top + .046f, z + .05f, if (k % 2 == 0) GORGA_WHITE else GORGA_BLACK)
        }
        return
    }
    val top = BED_TOP
    for (sx in floatArrayOf(-1f, 1f)) for (sz in floatArrayOf(-1f, 1f)) {
        val x = sx * (hw - .04f)
        val z = sz * (hd - .04f)
        b.box(x - .045f, 0f, z - .045f, x + .045f, .3f, z + .045f, t.woodDark)
    }
    b.box(-hw, .22f, -hd, hw, .32f, hd, t.wood)
    b.box(-hw - .02f, 0f, -hd - .03f, hw + .02f, 1.02f, -hd + .05f, t.wood, shade(t.wood, 1.12f))
    b.box(-hw - .04f, .98f, -hd - .05f, hw + .04f, 1.06f, -hd + .07f, t.woodDark)
    b.box(-hw - .02f, 0f, hd - .05f, hw + .02f, .62f, hd + .02f, t.wood, shade(t.wood, 1.12f))
    b.box(-hw + .03f, .32f, -hd + .06f, hw - .03f, top, hd - .07f, t.sheet)
    b.sphere(0f, top + .06f, -hd + .3f, .3f, .08f, .15f, 10, 4, 0xFFFFFF, 0xE6E2DA)
    // Selimut sedikit menjuntai di sisi kasur, dengan lipatan seprai di ujung kepala.
    val z0 = -hd + .62f
    val z1 = hd - .07f
    b.box(-hw + .01f, top - .14f, z0, hw - .01f, top + .045f, z1, t.blanket)
    b.box(-hw + .01f, top + .045f, z0, hw - .01f, top + .055f, z0 + .14f, t.sheet)
    if (t.cottage) {
        val cols = intArrayOf(shade(t.blanket, 1.2f), 0xF2D7E4, shade(t.blanket, .8f))
        val nx = 3
        val nz = 4
        val cw = (2 * hw - .06f) / nx
        val cd = (z1 - z0 - .2f) / nz
        for (i in 0 until nx) for (j in 0 until nz) {
            if ((i + j) % 2 == 1) continue
            val x = -hw + .04f + i * cw
            val z = z0 + .18f + j * cd
            b.box(x, top + .045f, z, x + cw - .02f, top + .052f, z + cd - .02f, cols[(i + j * 2) % cols.size])
        }
    }
}

private fun nightstand(b: MeshBuilder, gl: MeshBuilder, t: Theme) {
    b.box(-.26f, 0f, -.44f, .26f, .52f, -.04f, t.wood, shade(t.wood, 1.1f))
    b.box(-.22f, .3f, -.04f, .22f, .46f, -.02f, shade(t.wood, 1.12f))
    b.sphere(0f, .38f, -.01f, .025f, .025f, .02f, 6, 3, 0xD9B44A)
    b.cyl(0f, .52f, -.26f, .07f, .085f, .05f, 10, 0x8C877D)
    b.cyl(0f, .57f, -.26f, .014f, .014f, .2f, 6, 0x5E5A54)
    gl.cyl(0f, .72f, -.26f, .17f, .1f, .2f, 12, 0xFFE0A0, cTop = 0xFFF0C8)
}

private val BOOKS = intArrayOf(0xB0443A, 0x3F5E8C, 0x4E8A3A, 0xD9B44A, 0x7A4E9A, 0xE8DCC4, 0x8C5A3C, 0x2E6B6B)

private fun bookshelf(b: MeshBuilder, t: Theme, seed: Int) {
    val x0 = -.44f
    val x1 = .44f
    val z0 = -.47f
    val z1 = 0f
    val top = 1.95f
    b.box(x0, 0f, z0, x0 + .05f, top, z1, t.wood)
    b.box(x1 - .05f, 0f, z0, x1, top, z1, t.wood)
    b.box(x0, 0f, z0, x1, top, z0 + .03f, shade(t.wood, .78f))
    b.box(x0 - .02f, top - .05f, z0 - .01f, x1 + .02f, top + .03f, z1 + .03f, t.woodDark)
    val shelves = floatArrayOf(.04f, .5f, .96f, 1.42f)
    for (sy in shelves) b.box(x0 + .05f, sy, z0 + .03f, x1 - .05f, sy + .04f, z1, shade(t.wood, 1.06f))
    for ((si, sy) in shelves.withIndex()) {
        var x = x0 + .07f
        var k = 0
        while (true) {
            val r = hash2(seed * 31 + k, si * 17 + 5)
            val bw = .045f + r * .045f
            if (x + bw > x1 - .07f) break
            if (r > .86f && k > 0) {
                x += .07f
                k++
                continue
            }
            val bh = .24f + hash2(k * 3 + seed, si) * .15f
            val col = BOOKS[(hash2(k + seed, si * 13) * BOOKS.size).toInt().coerceIn(0, BOOKS.size - 1)]
            b.box(x, sy + .04f, z0 + .07f, x + bw, sy + .04f + bh, z1 - .05f, col, shade(col, .85f))
            x += bw + .006f
            k++
        }
    }
}

/** Lemari bawah berpintu dengan rak terbuka di atasnya: berisi piring, atau piala dan piagam. */
private fun cupboard(b: MeshBuilder, t: Theme, lw: Float, trophies: Boolean) {
    val hw = lw / 2 - .06f
    val body = if (trophies) t.wood else t.cabinet
    val dark = if (trophies) t.woodDark else shade(t.cabinet, .78f)
    b.box(-hw, 0f, -.46f, hw, .86f, -.02f, body)
    b.box(-hw + .05f, .08f, -.02f, -.03f, .8f, 0f, shade(body, 1.06f))
    b.box(.03f, .08f, -.02f, hw - .05f, .8f, 0f, shade(body, 1.06f))
    for (sx in floatArrayOf(-.09f, .09f)) b.sphere(sx, .46f, .01f, .025f, .025f, .02f, 6, 3, 0xD9B44A)
    b.box(-hw - .03f, .86f, -.48f, hw + .03f, .91f, .03f, dark)
    b.box(-hw, .91f, -.47f, hw, 1.9f, -.43f, shade(body, .82f))
    b.box(-hw, .91f, -.47f, -hw + .05f, 1.9f, -.2f, body)
    b.box(hw - .05f, .91f, -.47f, hw, 1.9f, -.2f, body)
    val shelves = floatArrayOf(1.26f, 1.6f)
    for (sy in shelves) b.box(-hw + .05f, sy, -.43f, hw - .05f, sy + .03f, -.2f, body)
    b.box(-hw - .04f, 1.9f, -.49f, hw + .04f, 1.98f, -.17f, dark)
    if (!trophies) {
        for (sy in shelves) {
            var x = -hw + .17f
            while (x < hw - .12f) {
                b.sphere(x, sy + .17f, -.39f, .1f, .1f, .014f, 10, 3, 0xF7F3EA)
                b.sphere(x, sy + .17f, -.376f, .055f, .055f, .006f, 8, 2, 0x5A7FB5)
                x += .24f
            }
        }
        for (i in 0..2) b.cyl(-hw + .25f + i * .2f, .91f, -.25f, .04f, .045f, .07f, 8, 0xF7F3EA)
        b.sphere(hw - .3f, 1.0f, -.27f, .09f, .08f, .09f, 8, 5, 0xF7F3EA)
        b.cyl(hw - .3f, 1.07f, -.27f, .03f, .02f, .04f, 6, 0x5A7FB5)
        return
    }
    val gold = 0xE5B84A
    for ((si, sy) in floatArrayOf(.91f, 1.29f, 1.63f).withIndex()) {
        var x = -hw + .2f
        var k = 0
        while (x < hw - .15f) {
            if ((k + si) % 3 == 2) {
                // Piagam berbingkai
                b.box(x - .11f, sy, -.44f, x + .11f, sy + .24f, -.41f, gold)
                b.box(x - .09f, sy + .02f, -.41f, x + .09f, sy + .22f, -.405f, 0xF7F5EE)
            } else {
                val s = if ((k + si) % 2 == 0) 1f else .8f
                b.box(x - .06f * s, sy, -.33f, x + .06f * s, sy + .05f, -.21f, t.woodDark)
                b.cyl(x, sy + .05f, -.27f, .016f, .016f, .08f * s, 6, gold)
                b.cyl(x, sy + .05f + .08f * s, -.27f, .03f * s, .075f * s, .12f * s, 10, gold, cap = false)
                b.sphere(x - .075f * s, sy + .05f + .14f * s, -.27f, .025f, .035f, .01f, 5, 3, gold)
                b.sphere(x + .075f * s, sy + .05f + .14f * s, -.27f, .025f, .035f, .01f, 5, 3, gold)
            }
            x += .3f
            k++
        }
    }
}

private fun counter(b: MeshBuilder, t: Theme, lw: Float) {
    val hw = lw / 2 - .02f
    b.box(-hw, 0f, -.46f, hw, .84f, 0f, t.cabinet)
    val n = (lw / .5f).toInt().coerceAtLeast(1)
    val dw = (2 * hw - .08f) / n
    for (i in 0 until n) {
        val x = -hw + .04f + i * dw
        b.box(x + .02f, .1f, 0f, x + dw - .02f, .76f, .02f, shade(t.cabinet, 1.05f))
        b.box(x + dw / 2 - .05f, .66f, .02f, x + dw / 2 + .05f, .68f, .035f, 0x8C877D)
    }
    b.box(-hw - .02f, .84f, -.48f, hw + .02f, .9f, .05f, t.woodDark, shade(t.wood, 1.1f))
    // Ubin dinding di belakang meja dapur
    b.box(-hw, .9f, -.5f, hw, 1.4f, -.47f, 0xE3ECEE)
    var gx = -hw + .15f
    while (gx < hw) {
        b.box(gx - .006f, .9f, -.47f, gx + .006f, 1.4f, -.466f, 0xB8C4C8)
        gx += .15f
    }
    for (gy in floatArrayOf(1.05f, 1.2f, 1.35f)) b.box(-hw, gy - .006f, -.47f, hw, gy + .006f, -.466f, 0xB8C4C8)
    // Rak bumbu
    b.box(-hw + .05f, 1.6f, -.5f, hw - .05f, 1.64f, -.3f, t.wood)
    val lids = intArrayOf(0xC0392B, 0xD9B44A, 0x4E8A3A, 0x8C5A3C)
    var jx = -hw + .15f
    var k = 0
    while (jx < hw - .1f) {
        val col = lids[k % lids.size]
        b.cyl(jx, 1.64f, -.4f, .035f, .035f, .1f, 8, 0xEDEFF0, topColor = col)
        b.cyl(jx, 1.74f, -.4f, .037f, .037f, .025f, 8, col)
        jx += .14f
        k++
    }
    if (lw >= 2f) {
        // Bak cuci, keran, talenan dengan sayur
        b.box(-.6f, .885f, -.36f, -.06f, .905f, -.04f, 0x9AA3AD)
        b.box(-.56f, .9f, -.32f, -.1f, .907f, -.08f, 0x5E6670)
        b.cyl(-.33f, .9f, -.42f, .02f, .02f, .22f, 6, 0xB8BEC4)
        b.box(-.345f, 1.1f, -.43f, -.315f, 1.13f, -.3f, 0xB8BEC4)
        b.box(.15f, .9f, -.32f, .55f, .925f, -.08f, 0xD9B98A)
        b.sphere(.3f, .96f, -.2f, .06f, .055f, .06f, 8, 4, 0xF2EEE4)
        b.sphere(.45f, .95f, -.18f, .05f, .045f, .05f, 8, 4, 0xE0392B)
    } else {
        b.cyl(0f, .9f, -.25f, .09f, .07f, .16f, 10, 0xEDE3D0, topColor = 0xD9C9AE)
        b.box(.08f, .98f, -.26f, .16f, 1.0f, -.24f, 0xEDE3D0)
    }
}

private fun stove(b: MeshBuilder, gl: MeshBuilder, t: Theme) {
    val body = if (t.cottage) 0xEDE3D0 else 0x3A3A3E
    for (sx in floatArrayOf(-.33f, .33f)) for (sz in floatArrayOf(-.36f, .14f)) {
        b.box(sx - .03f, 0f, sz - .03f, sx + .03f, .1f, sz + .03f, 0x2A2A2E)
    }
    b.box(-.38f, .1f, -.42f, .38f, .8f, .18f, body)
    b.box(-.24f, .22f, .18f, .24f, .62f, .2f, shade(body, .85f))
    b.box(-.12f, .62f, .2f, .12f, .65f, .23f, 0xB8BEC4)
    gl.box(-.14f, .32f, .2f, .14f, .44f, .205f, 0xFF8A3A)
    b.box(-.4f, .8f, -.44f, .4f, .85f, .2f, 0x2A2A2E)
    for (sx in floatArrayOf(-.18f, .18f)) b.cyl(sx, .85f, -.12f, .12f, .12f, .012f, 12, 0x1A1A1C)
    // Cerobong naik sampai puncak dinding
    b.cyl(0f, .85f, -.36f, .06f, .06f, t.wallH - .87f, 8, 0x2A2A2E, cap = false)
    if (t.cottage) {
        val red = 0xC0392B
        b.sphere(.18f, .97f, -.12f, .12f, .1f, .12f, 10, 6, red, shade(red, .7f))
        b.sphere(.18f, 1.08f, -.12f, .03f, .025f, .03f, 6, 3, 0x2A2A2E)
        b.push(); b.translate(.06f, .95f, -.12f); b.rotZ(55f)
        b.cyl(0f, 0f, 0f, .025f, .015f, .16f, 6, red)
        b.pop()
    } else {
        b.cyl(.18f, .862f, -.12f, .13f, .12f, .17f, 12, 0x9AA0A6, cap = false)
        b.disc(.18f, 1.0f, -.12f, .12f, .12f, 12, 0xC98A3A)
        for (sx in floatArrayOf(.03f, .33f)) b.box(sx - .02f, .98f, -.13f, sx + .02f, 1.0f, -.11f, 0x2A2A2E)
    }
}

private fun table(b: MeshBuilder, t: Theme, lw: Float, ld: Float) {
    val hw = lw / 2 - .1f
    val hd = ld / 2 - .14f
    val y = .74f
    for (sx in floatArrayOf(-1f, 1f)) for (sz in floatArrayOf(-1f, 1f)) {
        val x = sx * (hw - .08f)
        val z = sz * (hd - .07f)
        b.box(x - .04f, 0f, z - .04f, x + .04f, y, z + .04f, t.woodDark)
    }
    b.box(-hw, y - .08f, -hd + .04f, hw, y, hd - .04f, t.woodDark)
    b.box(-hw, y, -hd, hw, y + .06f, hd, t.wood, shade(t.wood, 1.1f))
    val ty = y + .06f
    if (t.cottage) {
        // Taplak renda, teko, dan dua cangkir teh
        val lace = 0xFBF7F0
        b.box(-hw - .05f, ty, -hd - .05f, hw + .05f, ty + .012f, hd + .05f, lace)
        for (sz in floatArrayOf(-1f, 1f)) {
            b.box(-hw - .05f, ty - .12f, sz * (hd + .05f) - .006f, hw + .05f, ty + .012f, sz * (hd + .05f) + .006f, lace)
        }
        for (sx in floatArrayOf(-1f, 1f)) {
            b.box(sx * (hw + .05f) - .006f, ty - .12f, -hd - .05f, sx * (hw + .05f) + .006f, ty + .012f, hd + .05f, lace)
        }
        val py = ty + .012f
        b.sphere(0f, py + .1f, 0f, .11f, .1f, .11f, 10, 6, 0xF7F3EA, 0xE0D8CC)
        b.sphere(0f, py + .2f, 0f, .035f, .03f, .035f, 6, 3, 0x9A6AB8)
        b.push(); b.translate(.09f, py + .08f, 0f); b.rotZ(-55f)
        b.cyl(0f, 0f, 0f, .022f, .014f, .14f, 6, 0xF7F3EA)
        b.pop()
        b.box(-.15f, py + .05f, -.015f, -.1f, py + .16f, .015f, 0xF7F3EA)
        for (sx in floatArrayOf(-1f, 1f)) {
            val cx = sx * (hw - .22f)
            b.cyl(cx, py, .05f, .075f, .075f, .01f, 12, 0xF7F3EA)
            b.cyl(cx, py + .01f, .05f, .04f, .048f, .07f, 10, 0xF7F3EA, topColor = 0x9A5A2A)
        }
        return
    }
    // Keranjang buah dan dua piring
    b.cyl(0f, ty, 0f, .14f, .19f, .1f, 12, 0xB98A52, topColor = 0x6E5235)
    b.sphere(-.06f, ty + .13f, .02f, .07f, .07f, .07f, 8, 5, 0xD83A2E)
    b.sphere(.07f, ty + .13f, -.03f, .065f, .065f, .065f, 8, 5, 0xF2A93B)
    b.sphere(.01f, ty + .19f, .03f, .06f, .06f, .06f, 8, 5, 0x7DBB3C)
    b.push(); b.translate(-.02f, ty + .17f, -.06f); b.rotZ(20f)
    b.sphere(0f, 0f, 0f, .13f, .035f, .04f, 8, 4, 0xF2D35B)
    b.pop()
    for (sx in floatArrayOf(-1f, 1f)) b.cyl(sx * (hw - .2f), ty, 0f, .13f, .13f, .012f, 12, 0xF7F3EA)
}

private fun coffeeTable(b: MeshBuilder, t: Theme, lw: Float, ld: Float) {
    val hw = lw / 2 - .14f
    val hd = ld / 2 - .2f
    val y = .4f
    for (sx in floatArrayOf(-1f, 1f)) for (sz in floatArrayOf(-1f, 1f)) {
        val x = sx * (hw - .06f)
        val z = sz * (hd - .06f)
        b.box(x - .035f, 0f, z - .035f, x + .035f, y, z + .035f, t.woodDark)
    }
    b.box(-hw, y, -hd, hw, y + .05f, hd, t.wood, shade(t.wood, 1.12f))
    b.box(-hw + .05f, .1f, -hd + .05f, hw - .05f, .13f, hd - .05f, t.wood)
    val ty = y + .05f
    // Toples kue bertutup merah
    b.cyl(-.4f, ty, 0f, .09f, .09f, .18f, 10, 0xE6F0F0)
    b.cyl(-.4f, ty + .18f, 0f, .1f, .1f, .04f, 10, 0xC0392B)
    b.sphere(-.4f, ty + .24f, 0f, .03f, .025f, .03f, 6, 3, 0xC0392B)
    // Sepiring nastar
    b.cyl(.05f, ty, .02f, .15f, .15f, .012f, 14, 0xF7F3EA)
    b.sphere(.05f, ty + .04f, .02f, .035f, .03f, .035f, 6, 4, 0xE8A93A, 0xC98A2A)
    for (i in 0 until 6) {
        val a = i / 6f * 2f * PI.toFloat()
        b.sphere(.05f + cos(a) * .085f, ty + .04f, .02f + sin(a) * .085f, .035f, .03f, .035f, 6, 4, 0xE8A93A, 0xC98A2A)
    }
    // Segelas teh manis
    b.cyl(.42f, ty, -.04f, .04f, .045f, .12f, 8, 0xB86A2A, topColor = 0xC97A3A)
}

private fun chair(b: MeshBuilder, t: Theme) {
    val y = .46f
    for (sx in floatArrayOf(-1f, 1f)) for (sz in floatArrayOf(-1f, 1f)) {
        b.box(sx * .18f - .028f, 0f, sz * .17f - .028f, sx * .18f + .028f, y - .05f, sz * .17f + .028f, t.woodDark)
    }
    b.box(-.22f, y - .05f, -.21f, .22f, y, .22f, t.wood, shade(t.wood, 1.1f))
    for (sx in floatArrayOf(-1f, 1f)) b.box(sx * .19f - .028f, y, -.23f, sx * .19f + .028f, 1.0f, -.18f, t.woodDark)
    b.box(-.2f, .78f, -.225f, .2f, .96f, -.185f, t.wood)
    b.box(-.2f, .58f, -.22f, .2f, .64f, -.19f, t.wood)
    if (t.cottage) b.box(-.19f, y, -.17f, .19f, y + .04f, .19f, t.fabric, shade(t.fabric, 1.1f))
}

/** Kursi tamu berbingkai kayu dengan bantalan. [hw] setengah lebar: kursi berlengan atau sofa. */
private fun seat(b: MeshBuilder, t: Theme, hw: Float) {
    val y = .4f
    val legs = if (hw > .5f) floatArrayOf(-hw + .05f, 0f, hw - .05f) else floatArrayOf(-hw + .05f, hw - .05f)
    for (x in legs) for (z in floatArrayOf(-.27f, .28f)) b.box(x - .035f, 0f, z - .035f, x + .035f, y, z + .035f, t.woodDark)
    b.box(-hw, y - .07f, -.31f, hw, y, .33f, t.wood)
    b.box(-hw + .05f, y, -.25f, hw - .05f, y + .11f, .31f, t.fabric, shade(t.fabric, 1.12f))
    b.box(-hw, y, -.36f, hw, 1.0f, -.28f, t.wood, shade(t.wood, 1.1f))
    b.box(-hw + .07f, y + .11f, -.29f, hw - .07f, .92f, -.19f, t.fabric, shade(t.fabric, 1.1f))
    for (sx in floatArrayOf(-1f, 1f)) b.box(sx * hw - .05f, y, -.3f, sx * hw + .05f, .66f, .33f, t.wood, shade(t.wood, 1.12f))
    if (hw > .5f) b.box(-.012f, y + .11f, -.19f, .012f, .9f, -.185f, shade(t.fabric, .7f))
}

private fun rockingChair(b: MeshBuilder, t: Theme) {
    // Kaki melengkung: beberapa potongan kayu mengikuti busur
    for (sx in floatArrayOf(-.21f, .21f)) {
        val n = 4
        for (i in 0 until n) {
            val za = -.42f + i * (.84f / n)
            val zb = za + .84f / n
            val ya = .03f + .35f * za * za
            val yb = .03f + .35f * zb * zb
            val len = sqrt((zb - za) * (zb - za) + (yb - ya) * (yb - ya))
            val ang = Math.toDegrees(atan2((yb - ya).toDouble(), (zb - za).toDouble())).toFloat()
            b.push(); b.translate(sx, (ya + yb) / 2, (za + zb) / 2); b.rotX(-ang)
            b.box(-.025f, -.025f, -len / 2 - .01f, .025f, .025f, len / 2 + .01f, t.woodDark)
            b.pop()
        }
        for (z in floatArrayOf(-.2f, .2f)) b.box(sx - .022f, .03f + .35f * z * z, z - .022f, sx + .022f, .42f, z + .022f, t.woodDark)
    }
    b.box(-.24f, .38f, -.22f, .24f, .43f, .23f, t.wood, shade(t.wood, 1.1f))
    b.box(-.2f, .43f, -.18f, .2f, .47f, .2f, t.fabric, shade(t.fabric, 1.1f))
    for (sx in floatArrayOf(-1f, 1f)) b.box(sx * .22f - .025f, .43f, -.25f, sx * .22f + .025f, 1.18f, -.2f, t.woodDark)
    b.box(-.24f, 1.1f, -.255f, .24f, 1.19f, -.195f, t.wood)
    for (k in 0 until 4) {
        val x = -.12f + k * .08f
        b.box(x - .012f, .47f, -.24f, x + .012f, 1.1f, -.21f, t.wood)
    }
    for (sx in floatArrayOf(-1f, 1f)) {
        b.box(sx * .24f - .03f, .64f, -.22f, sx * .24f + .03f, .68f, .22f, t.wood)
        b.box(sx * .24f - .018f, .43f, .16f, sx * .24f + .018f, .64f, .2f, t.woodDark)
    }
    // Selendang rajut tersampir di sandaran
    b.box(-.2f, .72f, -.29f, .2f, 1.08f, -.255f, t.blanket)
    for (k in 0 until 5) b.box(-.2f + k * .09f, .67f, -.285f, -.17f + k * .09f, .72f, -.26f, t.blanket)
}

private fun desk(b: MeshBuilder, gl: MeshBuilder, t: Theme, lw: Float) {
    val hw = lw / 2 - .05f
    val y = .76f
    b.box(-hw, 0f, -.45f, -hw + .46f, y, .02f, t.wood)
    for (k in 0..2) {
        val y0 = .07f + k * .23f
        b.box(-hw + .03f, y0, .02f, -hw + .43f, y0 + .19f, .035f, shade(t.wood, 1.08f))
        b.box(-hw + .19f, y0 + .08f, .035f, -hw + .27f, y0 + .11f, .05f, 0xD9B44A)
    }
    b.box(hw - .06f, 0f, -.45f, hw, y, .02f, t.woodDark)
    b.box(-hw + .46f, y - .2f, -.45f, hw - .06f, y, -.42f, t.woodDark)
    b.box(-hw - .02f, y, -.47f, hw + .02f, y + .05f, .06f, t.wood, shade(t.wood, 1.12f))
    val ty = y + .05f
    // Berkas, buku tamu, stempel, dan papan nama
    for (k in 0..2) {
        val o = k * .012f
        b.box(-.32f + o, ty + o, -.3f + o, .02f + o, ty + .01f + o, -.02f + o, 0xF7F5EE)
    }
    b.box(.12f, ty, -.32f, .45f, ty + .05f, -.08f, 0x2F4A70)
    b.cyl(.62f, ty, -.08f, .035f, .04f, .035f, 8, 0x3A3A3A)
    b.sphere(.62f, ty + .07f, -.08f, .03f, .035f, .03f, 6, 3, 0x6E4628)
    b.box(.55f, ty, -.3f, .75f, ty + .02f, -.18f, 0x7A4E9A)
    b.box(-.18f, ty, -.02f, .18f, ty + .07f, .03f, 0x3A2A20)
    b.box(-.15f, ty + .015f, .03f, .15f, ty + .055f, .035f, 0xD9B44A)
    // Lampu meja
    b.cyl(-hw + .2f, ty, -.32f, .08f, .09f, .03f, 10, 0x2F4A70)
    b.box(-hw + .19f, ty + .03f, -.33f, -hw + .21f, ty + .42f, -.31f, 0x2F4A70)
    gl.cyl(-hw + .2f, ty + .3f, -.24f, .13f, .05f, .14f, 10, 0xFFE9B0)
    // Kursi kerja menghadap meja
    b.cyl(0f, .06f, .3f, .03f, .03f, .38f, 6, 0x3A3A3A)
    for (a in floatArrayOf(0f, 72f, 144f, 216f, 288f)) {
        b.push(); b.translate(0f, .04f, .3f); b.rotY(a)
        b.box(-.02f, -.02f, 0f, .02f, .02f, .2f, 0x3A3A3A)
        b.pop()
    }
    b.box(-.22f, .44f, .1f, .22f, .52f, .46f, t.fabric, shade(t.fabric, 1.1f))
    b.box(-.2f, .52f, .42f, .2f, 1.02f, .49f, t.fabric, shade(t.fabric, 1.1f))
}

private fun tv(b: MeshBuilder, gl: MeshBuilder, t: Theme) {
    b.box(-.44f, 0f, -.34f, .44f, .46f, .2f, t.wood, shade(t.wood, 1.1f))
    for (sx in floatArrayOf(-1f, 1f)) {
        b.box(sx * .21f - .19f, .06f, .2f, sx * .21f + .19f, .4f, .215f, shade(t.wood, 1.08f))
        b.sphere(sx * .04f, .23f, .22f, .018f, .018f, .012f, 5, 3, 0xD9B44A)
    }
    b.box(-.3f, .46f, -.28f, .3f, .92f, .12f, 0x3A3A3E, 0x46464A)
    b.box(-.21f, .5f, -.36f, .21f, .86f, -.28f, 0x2E2E32)
    gl.box(-.25f, .52f, .12f, .17f, .86f, .126f, 0x9FC7DE)
    for (y in floatArrayOf(.78f, .66f)) b.sphere(.235f, y, .125f, .022f, .022f, .012f, 6, 3, 0x9A9A9A)
    for (sgn in floatArrayOf(-1f, 1f)) {
        b.push(); b.translate(0f, .92f, -.1f); b.rotZ(sgn * 28f)
        b.cyl(0f, 0f, 0f, .008f, .005f, .42f, 4, 0xA9A9A9)
        b.pop()
    }
    b.sphere(0f, .93f, -.1f, .04f, .025f, .04f, 6, 3, 0x2E2E32)
}

private fun chest(b: MeshBuilder, t: Theme, lw: Float, ld: Float) {
    if (t.gorga) {
        // Hombung: peti besar berkaki dengan ukiran gorga di muka
        val hw = lw / 2 - .08f
        val hd = ld / 2 - .14f
        for (sx in floatArrayOf(-1f, 1f)) for (sz in floatArrayOf(-1f, 1f)) {
            val x = sx * (hw - .06f)
            val z = sz * (hd - .05f)
            b.box(x - .05f, 0f, z - .05f, x + .05f, .14f, z + .05f, GORGA_BLACK)
        }
        b.box(-hw, .14f, -hd, hw, .74f, hd, t.woodDark)
        b.box(-hw + .06f, .22f, hd, hw - .06f, .66f, hd + .02f, GORGA_RED)
        gorgaZigzag(b, -hw + .06f, hw - .06f, .27f, .61f, hd + .024f)
        b.box(-hw - .04f, .74f, -hd - .04f, hw + .04f, .82f, hd + .04f, GORGA_BLACK)
        b.box(-hw + .1f, .82f, -hd * .5f, hw - .1f, .9f, hd * .5f, t.woodDark)
        return
    }
    val hw = lw / 2 - .1f
    val hd = ld / 2 - .2f
    b.box(-hw, 0f, -hd, hw, .4f, hd, t.wood)
    b.box(-hw - .02f, .4f, -hd - .02f, hw + .02f, .52f, hd + .02f, t.woodDark, shade(t.wood, 1.1f))
    for (sx in floatArrayOf(-.6f, .6f)) b.box(sx * hw - .03f, 0f, -hd - .015f, sx * hw + .03f, .53f, hd + .015f, 0x6E6A64)
    b.box(-.05f, .3f, hd, .05f, .43f, hd + .025f, 0xE5C04A)
}

private fun plant(b: MeshBuilder, t: Theme, seed: Float) {
    val pot = if (t.gorga) 0x5A3A2A else 0xB5653A
    b.cyl(0f, 0f, 0f, .14f, .19f, .34f, 10, pot, topColor = 0x3E2A1E)
    b.cyl(0f, .3f, 0f, .2f, .2f, .06f, 10, shade(pot, .85f), cap = false)
    val leaf = 0x4E9E3A
    for (i in 0 until 7) {
        b.push()
        b.translate(0f, .36f, 0f)
        b.rotY(i * 51.4f + seed * 90f)
        b.rotZ(38f + (i % 3) * 14f)
        b.sphere(.22f, 0f, 0f, .23f, .03f, .085f, 7, 3, shade(leaf, 1.12f), shade(leaf, .7f))
        b.pop()
    }
    b.sphere(0f, .5f, 0f, .12f, .16f, .12f, 8, 5, shade(leaf, 1.05f), shade(leaf, .7f))
}

/** Sang Merah Putih di tiang berdiri, tiangnya di pojok kanan belakang petak. */
private fun flag(b: MeshBuilder) {
    val px = .25f
    val pz = -.25f
    b.cyl(px, 0f, pz, .16f, .2f, .07f, 12, 0xC9A23E)
    b.cyl(px, .07f, pz, .022f, .022f, 2.0f, 6, 0xEDE8DC)
    b.sphere(px, 2.1f, pz, .045f, .065f, .045f, 8, 4, 0xE5B84A)
    b.box(px - .73f, 1.71f, pz - .008f, px - .025f, 1.95f, pz + .008f, 0xD52B1E)
    b.box(px - .73f, 1.47f, pz - .008f, px - .025f, 1.71f, pz + .008f, 0xF7F7F2)
}

private fun basket(b: MeshBuilder) {
    val wicker = 0xC29A5B
    fun r(y: Float) = .19f + .05f * (y / .28f)
    b.cyl(0f, 0f, 0f, .19f, .24f, .28f, 12, wicker, cap = false)
    b.disc(0f, .04f, 0f, .19f, .19f, 12, shade(wicker, .7f))
    for (k in 0..2) {
        val y = .06f + k * .08f
        b.cyl(0f, y, 0f, r(y) + .006f, r(y + .025f) + .006f, .025f, 12, shade(wicker, .82f), cap = false)
    }
    b.cyl(0f, .265f, 0f, .248f, .248f, .03f, 12, shade(wicker, .75f), cap = false)
    b.sphere(-.07f, .29f, .03f, .1f, .1f, .1f, 8, 5, 0xE58FA8, shade(0xE58FA8, .75f))
    b.sphere(.08f, .28f, -.05f, .09f, .09f, .09f, 8, 5, 0xB79AD0, shade(0xB79AD0, .75f))
    b.sphere(.03f, .34f, .09f, .08f, .08f, .08f, 8, 5, 0xF2D35B, shade(0xF2D35B, .75f))
    for (a in floatArrayOf(20f, -15f)) {
        b.push(); b.translate(0f, .3f, 0f); b.rotY(a * 3f); b.rotZ(a + 15f)
        b.cyl(0f, 0f, 0f, .008f, .006f, .4f, 4, 0xD8D8D8)
        b.pop()
    }
}

/** Dapur tradisional: bingkai kayu berisi tanah, tiga batu tungku, kayu bakar, periuk, dan api. */
private fun hearth(b: MeshBuilder, gl: MeshBuilder, t: Theme) {
    b.box(-.46f, 0f, -.46f, .46f, .18f, .46f, t.woodDark, shade(t.woodDark, 1.2f))
    b.box(-.4f, .18f, -.4f, .4f, .2f, .4f, 0x6E6458)
    for (i in 0..2) {
        val a = (i * 120f + 90f) * PI.toFloat() / 180f
        b.sphere(cos(a) * .17f, .27f, sin(a) * .17f, .09f, .08f, .09f, 7, 4, 0x8C877D, 0x5E5A54)
    }
    for (i in 0..2) {
        b.push(); b.translate(0f, .23f, 0f); b.rotY(i * 120f + 30f)
        b.box(.06f, -.03f, -.03f, .4f, .03f, .03f, 0x5A3A22, 0x2A1E16)
        b.pop()
    }
    b.sphere(0f, .47f, 0f, .2f, .15f, .2f, 10, 6, 0x2A2420, 0x161210)
    b.cyl(0f, .55f, 0f, .145f, .15f, .05f, 10, 0x2A2420, cap = false)
    b.disc(0f, .585f, 0f, .14f, .14f, 10, 0xD9A23A)
    for (i in 0 until 5) {
        val a = i * 1.26f
        val r = if (i == 0) 0f else .09f
        gl.cyl(cos(a) * r, .2f, sin(a) * r, .05f, 0f, .16f + (i % 2) * .06f, 6, 0xFFB23A, cTop = 0xFFE680)
    }
    for (i in 0 until 6) {
        val a = i * 1.05f + .4f
        gl.sphere(cos(a) * .2f, .215f, sin(a) * .2f, .04f, .02f, .04f, 6, 3, 0xFF5A2A)
    }
}

/** Rak bambu dengan tiga helai ulos tergantung. */
private fun ulosRack(b: MeshBuilder, lw: Float) {
    val hw = lw / 2 - .1f
    val bamboo = 0xB89A5A
    for (sx in floatArrayOf(-1f, 1f)) {
        b.cyl(sx * hw, 0f, -.25f, .035f, .035f, 1.48f, 6, bamboo)
        b.box(sx * hw - .1f, 0f, -.36f, sx * hw + .1f, .05f, -.14f, 0x3B2A1E)
    }
    b.push(); b.translate(-hw - .05f, 1.42f, -.25f); b.rotZ(-90f)
    b.cyl(0f, 0f, 0f, .03f, .03f, 2 * hw + .1f, 6, bamboo)
    b.pop()
    val cloths = arrayOf(
        intArrayOf(0x7A1616, 0x1E1A18, 0xF2EEE6),
        intArrayOf(0x1E1A18, 0xB0302A, 0xE8C55A),
        intArrayOf(0xB0302A, 0x1E1A18, 0xF2EEE6)
    )
    val cw = (2 * hw - .2f) / cloths.size
    for ((k, c) in cloths.withIndex()) {
        val x0 = -hw + .1f + k * cw + .02f
        val x1 = x0 + cw - .04f
        b.box(x0, .5f, -.28f, x1, 1.42f, -.22f, c[0])
        for (j in 0 until 4) {
            val y = .62f + j * .19f
            b.box(x0, y, -.221f, x1, y + .035f, -.215f, c[1])
            b.box(x0, y + .05f, -.221f, x1, y + .062f, -.215f, c[2])
        }
        var fx = x0 + .015f
        while (fx < x1 - .01f) {
            b.box(fx, .42f, -.255f, fx + .018f, .5f, -.245f, c[2])
            fx += .05f
        }
    }
}

/** Taganing: lima gendang berjajar di rak kayu, besar ke kecil. */
private fun drums(b: MeshBuilder, t: Theme) {
    for (sx in floatArrayOf(-.42f, .42f)) for (sz in floatArrayOf(-.2f, .16f)) {
        b.box(sx - .03f, 0f, sz - .03f, sx + .03f, .34f, sz + .03f, t.woodDark)
    }
    b.box(-.45f, .28f, -.23f, .45f, .34f, -.17f, t.woodDark)
    b.box(-.45f, .28f, .13f, .45f, .34f, .19f, t.woodDark)
    for (i in 0 until 5) {
        val x = -.34f + i * .17f
        val r = .085f - i * .007f
        val z = -.02f + abs(i - 2) * .015f
        b.cyl(x, .2f, z, r * .8f, r, .36f, 10, 0x8A5A30, topColor = 0xE8D9B8, cTop = 0x7A4A24)
        b.cyl(x, .5f, z, r + .006f, r + .006f, .03f, 10, 0x2A1A10, cap = false)
    }
    for (k in 0..1) {
        b.push(); b.translate(-.15f + k * .25f, .36f, .16f); b.rotY(15f - k * 30f); b.rotZ(90f)
        b.cyl(0f, -.15f, 0f, .012f, .01f, .3f, 5, 0xD9B98A)
        b.pop()
    }
}

private fun rug(b: MeshBuilder, t: Theme, lw: Float, ld: Float) {
    val hw = lw / 2 - .12f
    val hd = ld / 2 - .12f
    if (t.cottage) {
        // Permadani anyaman lonjong
        val cols = intArrayOf(t.rug, t.rugTrim, shade(t.rug, .8f), 0xB79AD0, t.rug)
        for ((k, c) in cols.withIndex()) {
            val f = 1f - k * .19f
            b.disc(0f, .004f + k * .003f, 0f, hw * f, hd * f, 28, c)
        }
        return
    }
    b.box(-hw, 0f, -hd, hw, .012f, hd, t.rug)
    val e = .14f
    val i = .06f
    b.upHint = true
    fun band(x0: Float, z0: Float, x1: Float, z1: Float) =
        b.quad(x0, .014f, z0, x1, .014f, z0, x1, .014f, z1, x0, .014f, z1, t.rugTrim)
    band(-hw + i, -hd + i, hw - i, -hd + i + e)
    band(-hw + i, hd - i - e, hw - i, hd - i)
    band(-hw + i, -hd + i + e, -hw + i + e, hd - i - e)
    band(hw - i - e, -hd + i + e, hw - i, hd - i - e)
    val r = min(hw, hd) * .55f
    b.quad(0f, .016f, -r, r * 1.3f, .016f, 0f, 0f, .016f, r, -r * 1.3f, .016f, 0f, t.rugTrim)
    b.quad(0f, .018f, -r * .55f, r * .7f, .018f, 0f, 0f, .018f, r * .55f, -r * .7f, .018f, 0f, shade(t.rug, .75f))
    b.upHint = false
    // Rumbai di kedua ujung
    for (sx in floatArrayOf(-1f, 1f)) {
        var z = -hd + .04f
        while (z < hd - .03f) {
            b.box(sx * hw - .05f, 0f, z, sx * hw + .05f, .008f, z + .025f, t.rugTrim)
            z += .07f
        }
    }
}

/** Tikar pandan beranyam kotak-kotak dengan dua bantal duduk. */
private fun mat(b: MeshBuilder, lw: Float, ld: Float) {
    val hw = lw / 2 - .06f
    val hd = ld / 2 - .06f
    b.box(-hw, 0f, -hd, hw, .01f, hd, 0xD9C08A)
    b.upHint = true
    val cell = .16f
    val nx = (2 * hw / cell).toInt()
    val nz = (2 * hd / cell).toInt()
    val ox = -nx * cell / 2
    val oz = -nz * cell / 2
    for (i in 0 until nx) for (j in 0 until nz) {
        if ((i + j) % 2 == 0) continue
        val x = ox + i * cell
        val z = oz + j * cell
        b.quad(x, .012f, z, x + cell, .012f, z, x + cell, .012f, z + cell, x, .012f, z + cell, 0xC4A56E)
    }
    val e = .07f
    val edge = 0x9A7A46
    b.quad(-hw, .013f, -hd, hw, .013f, -hd, hw, .013f, -hd + e, -hw, .013f, -hd + e, edge)
    b.quad(-hw, .013f, hd - e, hw, .013f, hd - e, hw, .013f, hd, -hw, .013f, hd, edge)
    b.quad(-hw, .013f, -hd, -hw + e, .013f, -hd, -hw + e, .013f, hd, -hw, .013f, hd, edge)
    b.quad(hw - e, .013f, -hd, hw, .013f, -hd, hw, .013f, hd, hw - e, .013f, hd, edge)
    b.upHint = false
    for (sx in floatArrayOf(-.35f, .35f)) b.sphere(sx, .05f, .2f, .2f, .06f, .2f, 10, 4, 0x8E1B1B, shade(0x8E1B1B, .7f))
}

// ---------------------------------------------------------------- benda dinding

/** Bingkai lokal dinding: [c] titik tengah di sepanjang dinding, [span] lebarnya dalam petak. */
private fun wallItem(m: MeshBuilder, glass: MeshBuilder, f: Furniture, c: Float, span: Float, t: Theme) {
    when (f.kind) {
        Furn.WINDOW -> window(m, glass, c, span, t)
        Furn.CALENDAR -> calendar(m, c)
        Furn.CLOCK -> clock(m, c, t)
        Furn.PAINTING -> painting(m, c, span, t)
        Furn.PHOTO -> photo(m, c)
        Furn.GORGA -> gorgaPanel(m, c)
        Furn.HASAPI -> hasapi(m, c)
        else -> Unit
    }
}

private fun window(m: MeshBuilder, glass: MeshBuilder, c: Float, span: Float, t: Theme) {
    val ww = span - (if (t.gorga) .5f else .32f)
    // Jendela rumah bolon kecil supaya tidak menabrak pita gorga di atasnya.
    val y0 = 1.0f
    val y1 = if (t.gorga) 1.5f else 1.9f
    val a = c - ww / 2
    val e = c + ww / 2
    val fr = t.frame
    glass.quad(a, y0, .012f, e, y0, .012f, e, y1, .012f, a, y1, .012f, 0xB8D8A8, 0xB8D8A8, 0xFFFFFF, 0xFFFFFF)
    m.box(a - .08f, y0 - .06f, -.02f, a, y1 + .08f, .06f, fr)
    m.box(e, y0 - .06f, -.02f, e + .08f, y1 + .08f, .06f, fr)
    m.box(a, y1, -.02f, e, y1 + .08f, .06f, fr)
    m.box(a - .14f, y0 - .1f, -.02f, e + .14f, y0, .14f, fr, shade(fr, 1.12f))
    val ym = (y0 + y1) / 2
    m.box(a, ym - .025f, 0f, e, ym + .025f, .04f, fr)
    val mullions = if (ww > 1.2f) floatArrayOf(c - ww / 4, c, c + ww / 4) else floatArrayOf(c)
    for (mx in mullions) m.box(mx - .025f, y0, 0f, mx + .025f, y1, .04f, fr)
    // Gorden diikat di kedua sisi, di dalam bingkai jendela
    t.curtain?.let { cc ->
        val cw = min(.2f, ww * .22f)
        for (sx in floatArrayOf(a, e - cw)) {
            m.box(sx, y0 + .12f, .045f, sx + cw / 2, y1 - .02f, .09f, cc)
            m.box(sx + cw / 2, y0 + .12f, .05f, sx + cw, y1 - .02f, .095f, shade(cc, .88f))
            m.box(sx, ym - .22f, .09f, sx + cw, ym - .17f, .1f, shade(cc, .7f))
        }
        m.box(a, y1 - .16f, .05f, e, y1 - .02f, .1f, shade(cc, .94f))
    }
}

private fun calendar(m: MeshBuilder, c: Float) {
    m.box(c - .2f, 1.2f, 0f, c + .2f, 1.72f, .015f, 0xF7F5EE)
    m.box(c - .2f, 1.6f, .015f, c + .2f, 1.72f, .02f, 0xC0392B)
    for (r in 0..3) for (k in 0..4) {
        val x = c - .17f + k * .07f
        val y = 1.25f + r * .08f
        m.box(x, y, .015f, x + .05f, y + .05f, .019f, if (r == 2 && k == 2) 0xE5484D else 0xC9C4B8)
    }
    m.box(c - .005f, 1.72f, .005f, c + .005f, 1.77f, .012f, 0x6E6A64)
    m.sphere(c, 1.78f, .012f, .015f, .015f, .015f, 5, 3, 0x6E6A64)
}

private fun clock(m: MeshBuilder, c: Float, t: Theme) {
    val y = 1.85f
    m.push(); m.translate(c, y, 0f); m.rotX(90f)
    m.cyl(0f, 0f, 0f, .2f, .2f, .05f, 16, t.woodDark, topColor = 0xF8F4EA)
    m.pop()
    for (i in 0 until 12) {
        val a = i / 12f * 2f * PI.toFloat()
        val s = if (i % 3 == 0) .018f else .009f
        m.box(c + sin(a) * .155f - s, y + cos(a) * .155f - s, .05f, c + sin(a) * .155f + s, y + cos(a) * .155f + s, .056f, 0x3A3A3A)
    }
    m.box(c - .012f, y, .052f, c + .012f, y + .14f, .06f, 0x2A2420)
    m.box(c, y - .012f, .054f, c + .1f, y + .012f, .062f, 0x2A2420)
}

private fun painting(m: MeshBuilder, c: Float, span: Float, t: Theme) {
    val pw = if (span >= 2f) 1.4f else .62f
    val ph = if (span >= 2f) .78f else .72f
    val y0 = 1.15f
    val y1 = y0 + ph
    val a = c - pw / 2
    val e = c + pw / 2
    m.box(a - .07f, y0 - .07f, 0f, e + .07f, y1 + .07f, .04f, 0xB8913A, 0xD9B44A)
    if (t.cottage) {
        // Anggrek bulan putih di latar hijau tua
        m.box(a, y0, .04f, e, y1, .046f, 0x2E4A3A)
        m.box(c - .01f, y0 + .06f, .046f, c + .01f, y1 - .2f, .05f, 0x4E6B3A)
        for (i in 0 until 4) {
            val fx = c + (if (i % 2 == 0) -.11f else .11f) * (if (i > 1) .6f else 1f)
            val fy = y1 - .15f - i * .12f
            for (p in 0 until 5) {
                val ang = p / 5f * 2f * PI.toFloat()
                m.sphere(fx + cos(ang) * .04f, fy + sin(ang) * .04f, .052f, .036f, .036f, .006f, 6, 3, 0xFBFAF6)
            }
            m.sphere(fx, fy, .058f, .015f, .015f, .005f, 5, 3, 0xE58FA8)
        }
        return
    }
    // Pemandangan: langit, bukit, matahari. Rumah pemain: lumbung merah. Kepala Desa: gunung.
    val horizonY = y0 + ph * .42f
    m.box(a, y0, .04f, e, y1, .046f, 0x9ED3EA)
    m.box(a, y0, .046f, e, horizonY, .05f, 0x6AAE42)
    m.sphere(e - pw * .2f, y1 - .14f, .05f, .06f, .06f, .006f, 8, 3, 0xF7D35B)
    if (t.tiles) {
        m.setCenter(c, y0, -1f)
        m.tri(a + .05f, horizonY, .049f, c - .15f, y1 - .12f, .049f, c + .25f, horizonY, .049f, 0x6C7C5E)
        m.tri(c - .1f, horizonY, .048f, c + .3f, y1 - .2f, .048f, e - .05f, horizonY, .048f, 0x7E8F6E)
        m.tri(c - .26f, y1 - .24f, .05f, c - .15f, y1 - .12f, .05f, c - .05f, y1 - .25f, .05f, 0xF4F7FA)
        m.clearCenter()
    } else {
        val bx = a + pw * .25f
        m.box(bx, horizonY - .04f, .05f, bx + .16f, horizonY + .1f, .056f, 0xB0443A)
        m.box(bx + .06f, horizonY - .04f, .056f, bx + .1f, horizonY + .04f, .058f, 0xF2EEE6)
        for (k in 0 until 4) m.box(a + .05f, y0 + .04f + k * .06f, .05f, e - .05f, y0 + .06f + k * .06f, .052f, 0x8A5F3A)
    }
}

private fun photo(m: MeshBuilder, c: Float) {
    m.box(c - .3f, 1.25f, 0f, c + .3f, 1.7f, .03f, 0x2A2420)
    m.box(c - .25f, 1.3f, .03f, c + .25f, 1.65f, .035f, 0xD8C8A8)
    for (i in 0 until 5) {
        val x = c - .2f + i * .1f
        m.box(x - .03f, 1.32f, .035f, x + .03f, 1.45f, .04f, if (i == 2) 0x3F5E8C else 0x8A6A4A)
        m.sphere(x, 1.49f, .038f, .028f, .03f, .006f, 6, 3, 0x6E5235)
    }
    m.box(c - .25f, 1.56f, .035f, c + .25f, 1.6f, .04f, 0xBFAE8E)
}

/** Panel gorga: belah ketupat bertingkat merah, putih, hitam dengan segitiga di sudut. */
private fun gorgaPanel(m: MeshBuilder, c: Float) {
    val a = c - .42f
    val e = c + .42f
    val y0 = .72f
    val y1 = 1.5f
    val cy = (y0 + y1) / 2
    m.box(a - .05f, y0 - .05f, 0f, e + .05f, y1 + .05f, .03f, GORGA_BLACK)
    m.box(a, y0, .03f, e, y1, .04f, GORGA_RED)
    m.setCenter(c, cy, -1f)
    val layers = listOf(1f to GORGA_WHITE, .72f to GORGA_BLACK, .45f to GORGA_RED, .2f to GORGA_WHITE)
    for ((k, layer) in layers.withIndex()) {
        val (s, col) = layer
        val z = .042f + k * .002f
        val hx = (e - a) / 2 - .06f
        val hy = (y1 - y0) / 2 - .06f
        m.quad(c, cy + hy * s, z, c + hx * s, cy, z, c, cy - hy * s, z, c - hx * s, cy, z, col)
    }
    for ((sx, sy) in listOf(a to y1, e to y1, a to y0, e to y0)) {
        val dx = if (sx < c) .2f else -.2f
        val dy = if (sy > cy) -.2f else .2f
        m.tri(sx, sy, .042f, sx + dx, sy, .042f, sx, sy + dy, .042f, GORGA_BLACK)
    }
    m.clearCenter()
}

/** Hasapi, kecapi dua senar, tergantung di dinding. */
private fun hasapi(m: MeshBuilder, c: Float) {
    val wood = 0x9A6A3C
    val dark = 0x5A3A22
    m.box(c - .02f, 1.7f, 0f, c + .02f, 1.74f, .06f, 0x3A3A3A)
    m.sphere(c, 1.0f, .06f, .11f, .24f, .05f, 10, 5, wood, shade(wood, .8f))
    m.box(c - .03f, 1.2f, .04f, c + .03f, 1.56f, .08f, wood)
    m.box(c - .045f, 1.56f, .04f, c + .045f, 1.68f, .085f, dark)
    m.box(c - .075f, 1.6f, .05f, c - .045f, 1.62f, .07f, dark)
    m.box(c + .045f, 1.64f, .05f, c + .075f, 1.66f, .07f, dark)
    m.sphere(c, .98f, .108f, .03f, .03f, .005f, 6, 3, 0x2A1A10)
    for (sx in floatArrayOf(-.012f, .008f)) m.box(c + sx, .86f, .11f, c + sx + .004f, 1.56f, .114f, 0xE8E2D4)
}
