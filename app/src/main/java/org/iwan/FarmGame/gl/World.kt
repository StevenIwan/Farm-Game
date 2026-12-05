package org.iwan.FarmGame.gl

import org.iwan.FarmGame.game.Building
import org.iwan.FarmGame.game.CropType
import org.iwan.FarmGame.game.Decor
import org.iwan.FarmGame.game.FarmMap
import org.iwan.FarmGame.game.GameState
import org.iwan.FarmGame.game.MAP_H
import org.iwan.FarmGame.game.MAP_W
import org.iwan.FarmGame.game.Item
import org.iwan.FarmGame.game.LAKE_CX
import org.iwan.FarmGame.game.LAKE_CZ
import org.iwan.FarmGame.game.LAKE_RX
import org.iwan.FarmGame.game.LAKE_RZ
import org.iwan.FarmGame.game.MINE_CLIFF_Y
import org.iwan.FarmGame.game.MINE_PATH_X
import org.iwan.FarmGame.game.MINE_Y0
import org.iwan.FarmGame.game.PIER_X
import org.iwan.FarmGame.game.PIER_Y0
import org.iwan.FarmGame.game.PIER_Y1
import org.iwan.FarmGame.game.RIVER_Y0
import org.iwan.FarmGame.game.RIVER_Y1
import org.iwan.FarmGame.game.SPRING_X0
import org.iwan.FarmGame.game.SPRING_X1
import org.iwan.FarmGame.game.SPRING_Y0
import org.iwan.FarmGame.game.SPRING_Y1
import org.iwan.FarmGame.game.TRAIL_X
import org.iwan.FarmGame.game.waterTile
import org.iwan.FarmGame.game.STALL_X
import org.iwan.FarmGame.game.STALL_Y
import org.iwan.FarmGame.game.POND_X0
import org.iwan.FarmGame.game.POND_X1
import org.iwan.FarmGame.game.POND_Y0
import org.iwan.FarmGame.game.POND_Y1
import org.iwan.FarmGame.game.Pen
import org.iwan.FarmGame.game.Plot
import org.iwan.FarmGame.game.Season
import org.iwan.FarmGame.game.Terrain
import org.iwan.FarmGame.game.inPen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// ---------------------------------------------------------------- palet musim

private fun grass(s: Season) = when (s) {
    Season.SPRING -> 0x86C25A
    Season.SUMMER -> 0x63AE46
    Season.AUTUMN -> 0xB4A04C
    Season.WINTER -> 0xE8EDF2
}

private fun grassDark(s: Season) = when (s) {
    Season.SPRING -> 0x5E9E43
    Season.SUMMER -> 0x3F8A33
    Season.AUTUMN -> 0x8A7836
    Season.WINTER -> 0xC6D3DF
}

private fun dirt(s: Season) = if (s == Season.WINTER) 0xD3CBC2.toInt() else 0xC9A574

private fun foliage(s: Season, seed: Float) = when (s) {
    Season.SPRING -> mix(0x66AE42, 0x4E9A3A, seed)
    Season.SUMMER -> mix(0x3F8A35, 0x2F7430, seed)
    Season.AUTUMN -> listOf(0xD9692B, 0xE3A33A, 0xC0452E, 0xB8862E)[(seed * 3.99f).toInt()]
    Season.WINTER -> 0x3E6B48
}

private const val WOOD = 0x8E6A44
private const val WOOD_DARK = 0x5E4430
private const val TRUNK = 0x6B4A2E
private const val STONE = 0x8C877D
private const val SNOW = 0xF4F7FA

// ---------------------------------------------------------------- tinggi tanah

// Grid dekat (sel 2 unit) mengelilingi peta sejauh ±32; lebarnya kelipatan 8 agar pas dengan grid jauh.
private const val NEAR_X0 = -32f
private const val NEAR_X1 = NEAR_X0 + ((MAP_W + 64 + 7) / 8) * 8
private const val NEAR_Z0 = -32f
private const val NEAR_Z1 = NEAR_Z0 + ((MAP_H + 64 + 7) / 8) * 8

private fun rawHeight(x: Float, z: Float): Float {
    val dx = max(max(-x, x - MAP_W), 0f)
    val dz = max(max(-z, z - MAP_H), 0f)
    val d = sqrt(dx * dx + dz * dz)
    if (d <= 0f) {
        // Titik yang dikelilingi empat petak air (kolam, sungai, danau, pemandian) menjadi dasar air.
        val tx = floor(x - .5f).toInt()
        val tz = floor(z - .5f).toInt()
        val wet = waterTile(tx, tz) && waterTile(tx + 1, tz) && waterTile(tx, tz + 1) && waterTile(tx + 1, tz + 1)
        return if (wet) -0.32f else 0f
    }
    // Sungai terus mengalir keluar peta di sela bukit.
    if (z > RIVER_Y0 - .8f && z < RIVER_Y1 + 1.8f && d < 12f) return -.32f + d * d * .028f
    val rise = 9f * (1f - exp(-d / 12f))
    val noise = (fbm(x, z) - 0.5f) * 3.2f * min(d / 6f, 1f)
    return rise * min(d / 3f, 1f) + noise
}

/** Tinggi tanah di titik mana pun. Titik di batas grid dekat diinterpolasi agar tidak ada celah dengan grid jauh. */
fun groundHeight(x: Float, z: Float): Float {
    if (x == NEAR_X0 || x == NEAR_X1) return edgeLerp(x, z, alongZ = true)
    if (z == NEAR_Z0 || z == NEAR_Z1) return edgeLerp(x, z, alongZ = false)
    return rawHeight(x, z)
}

private fun edgeLerp(x: Float, z: Float, alongZ: Boolean): Float {
    val v = if (alongZ) z else x
    val o = if (alongZ) NEAR_Z0 else NEAR_X0
    val a = o + floor((v - o) / 8f) * 8f
    val t = (v - a) / 8f
    return if (alongZ) rawHeight(x, a) * (1 - t) + rawHeight(x, a + 8f) * t
    else rawHeight(a, z) * (1 - t) + rawHeight(a + 8f, z) * t
}

private fun distFromMap(x: Float, z: Float): Float {
    val dx = max(max(-x, x - MAP_W), 0f)
    val dz = max(max(-z, z - MAP_H), 0f)
    return sqrt(dx * dx + dz * dz)
}

// ---------------------------------------------------------------- dunia statis

/** [flow] berisi tirai air terjun air mancur yang digambar dengan shader air mengalir. */
class WorldBuild(val opaque: MeshBuilder, val shadows: MeshBuilder, val water: MeshBuilder, val flow: MeshBuilder)

fun buildWorld(map: FarmMap, s: Season, field: Pen): WorldBuild {
    val b = MeshBuilder(1 shl 20)
    val sh = MeshBuilder(1 shl 14).apply { alpha = 0.32f }
    val wa = MeshBuilder(1 shl 10)
    val fl = MeshBuilder(1 shl 12)

    farmGround(b, map, s, field)
    fieldBorder(b, field, s)
    outerGround(b, s)
    mountains(b, s)
    outerForest(b, sh, s)

    for (y in 0 until MAP_H) for (x in 0 until MAP_W) {
        when (map.terrain(x, y)) {
            Terrain.TREE -> {
                val seed = hash2(x * 3 + 1, y * 7 + 2)
                // Pita hutan selatan (tempat tambang) sangat padat: pohon jauh dari jalan digambar jarang dan sederhana.
                val southBand = y >= MINE_Y0 - 1
                val nearWalk = !southBand || nearWalkable(map, x, y)
                if (nearWalk || seed < .3f) {
                    tree(b, sh, x + .5f + (seed - .5f) * .2f, y + .5f, seed, s, low = !nearWalk)
                    if (nearWalk) tufts(b, x.toFloat(), y.toFloat(), s, 3)
                }
            }
            Terrain.FENCE -> fence(b, map, x, y, s)
            Terrain.CLIFF -> cliff(b, x, y, s)
            else -> Unit
        }
    }
    for (bd in map.buildings) {
        sh.disc(bd.x + bd.w / 2f, .02f, bd.y + bd.h / 2f, bd.w / 2f + .45f, bd.h / 2f + .5f, 20, 0)
        when (bd.kind) {
            Building.Kind.HOUSE -> house(b, bd, s, 0xF0E2C4, 0xB0443A, 0x7A5232)
            Building.Kind.TOWNHOUSE -> house(b, bd, s, 0xEEF0F2, 0x3F5E8C, 0x5E3E26)
            Building.Kind.COTTAGE -> house(b, bd, s, 0xF3E3C8, 0x8C5A3C, 0x7A4E9A)
            Building.Kind.BARN -> barn(b, bd, s)
            Building.Kind.STABLE -> stable(b, bd, s)
            Building.Kind.SHOP -> shop(b, bd, s)
            Building.Kind.BATAK -> rumahBolon(b, bd, s)
        }
    }
    silo(b, sh, map.siloX, map.siloZ, s)
    fountain(b, sh, wa, fl, map.fountainX, map.fountainZ, s)
    shippingBin(b, sh, 6, 5, s)
    oreStall(b, sh, STALL_X, STALL_Y, s)
    mineEntrance(b, MINE_PATH_X, MINE_CLIFF_Y)
    for ((pos, d) in map.decor) decor(b, sh, pos.first, pos.second, d, s)
    pond(b, wa, s)
    river(b, wa, s)
    bridge(b, sh, s)
    lake(b, wa, s)
    pier(b, sh, s)
    hotSpring(b, sh, wa, s)
    pathPebbles(b, map, s)
    return WorldBuild(b, sh, wa, fl)
}

private fun vary(base: Int, x: Float, z: Float, amount: Float = 0.16f): Int {
    val n = valueNoise(x * .45f, z * .45f)
    val j = hash2((x * 3).toInt(), (z * 5).toInt())
    return shade(base, 1f - amount + n * amount * 1.4f + (j - .5f) * .05f)
}

private fun farmGround(b: MeshBuilder, map: FarmMap, s: Season, field: Pen) {
    b.upHint = true
    val g = grass(s)
    val gd = grassDark(s)
    for (ty in 0 until MAP_H) for (tx in 0 until MAP_W) {
        val t = map.terrain(tx, ty)
        val xs = floatArrayOf(tx.toFloat(), tx + 1f, tx + 1f, tx.toFloat())
        val zs = floatArrayOf(ty.toFloat(), ty.toFloat(), ty + 1f, ty + 1f)
        val col = IntArray(4)
        val hs = FloatArray(4)
        for (i in 0..3) {
            val x = xs[i]; val z = zs[i]
            hs[i] = groundHeight(x, z)
            val grassCol = mix(g, gd, valueNoise(x * .3f, z * .3f) * .7f)
            col[i] = when {
                t == Terrain.PATH -> vary(dirt(s), x, z, .12f)
                t == Terrain.MINE || t == Terrain.STALL || t == Terrain.CLIFF ->
                    vary(if (s == Season.WINTER) 0xC9C6C2.toInt() else 0x9A8C7A, x, z, .2f)
                t == Terrain.PLAZA -> plazaColor(tx, ty, s)
                waterTile(tx, ty) -> when {
                    hs[i] >= 0f -> shade(gd, .9f)
                    t == Terrain.SPRING -> 0x8FA89A
                    s == Season.WINTER && t != Terrain.RIVER && t != Terrain.BRIDGE -> 0x9FB8C8
                    else -> 0x4A5A3A
                }
                inPen(tx, ty) -> vary(shade(grassCol, .96f), x, z)
                field.contains(tx, ty) -> vary(fieldSoil(grassCol, s), x, z, .1f)
                else -> vary(grassCol, x, z)
            }
        }
        b.quad(xs[0], hs[0], zs[0], xs[1], hs[1], zs[1], xs[2], hs[2], zs[2], xs[3], hs[3], zs[3], col[0], col[1], col[2], col[3])
    }
    b.upHint = false
}

/** Rumput tipis bercampur tanah: tanah ladang yang belum dicangkul. */
private fun fieldSoil(grassCol: Int, s: Season) =
    if (s == Season.WINTER) mix(grassCol, 0xB9AC9C, .3f) else mix(grassCol, 0x8A6A40, .42f)

/**
 * Papan kayu rendah di sekeliling ladang dengan patok setiap dua petak.
 * Hanya penanda batas, tidak menghalangi: pemain dan anjing bisa melangkahinya.
 */
private fun fieldBorder(b: MeshBuilder, field: Pen, s: Season) {
    val x0 = field.x1.toFloat(); val x1 = field.x2 + 1f
    val z0 = field.y1.toFloat(); val z1 = field.y2 + 1f
    // Setengah tebal papan, sedikit lebih tipis dari celah tepi petak cangkulan (0.05) agar tidak bertumpuk.
    val t = .04f
    val top = if (s == Season.WINTER) SNOW else shade(WOOD, 1.12f)
    for (z in floatArrayOf(z0, z1)) b.box(x0 - t, 0f, z - t, x1 + t, .13f, z + t, WOOD, top)
    for (x in floatArrayOf(x0, x1)) b.box(x - t, 0f, z0 + t, x + t, .13f, z1 - t, shade(WOOD, .95f), top)

    val cap = if (s == Season.WINTER) SNOW else shade(WOOD_DARK, 1.25f)
    fun post(x: Float, z: Float) = b.box(x - .06f, 0f, z - .06f, x + .06f, .24f, z + .06f, WOOD_DARK, cap)
    val w = field.x2 + 1 - field.x1
    val d = field.y2 + 1 - field.y1
    for (i in 0..w) if (i % 2 == 0 || i == w) { post(x0 + i, z0); post(x0 + i, z1) }
    for (k in 1 until d) if (k % 2 == 0) { post(x0, z0 + k); post(x1, z0 + k) }
}

/** Ubin batu alun-alun dengan pola papan catur lembut. */
private fun plazaColor(tx: Int, ty: Int, s: Season): Int {
    val base = if (s == Season.WINTER) 0xD9D6D0 else 0xBDB4A4
    val alt = (tx + ty) % 2 == 0
    return shade(base, (if (alt) 1.04f else .94f) + (hash2(tx, ty) - .5f) * .06f)
}

private fun outerGround(b: MeshBuilder, s: Season) {
    b.upHint = true
    val g = grass(s)
    val gd = grassDark(s)
    val high = if (s == Season.WINTER) 0xDCE4EA else 0x7E8F5C
    fun color(x: Float, z: Float, h: Float): Int {
        var c = mix(g, gd, fbm(x * 1.4f, z * 1.4f) * 1.2f)
        if (h > 4f) c = mix(c, high, (h - 4f) / 7f)
        return vary(c, x, z, .1f)
    }
    fun cell(x0: Float, z0: Float, sz: Float) {
        val x1 = x0 + sz; val z1 = z0 + sz
        val h00 = groundHeight(x0, z0); val h10 = groundHeight(x1, z0)
        val h11 = groundHeight(x1, z1); val h01 = groundHeight(x0, z1)
        b.quad(
            x0, h00, z0, x1, h10, z0, x1, h11, z1, x0, h01, z1,
            color(x0, z0, h00), color(x1, z0, h10), color(x1, z1, h11), color(x0, z1, h01)
        )
    }
    // Grid dekat (2 unit), melewati area ladang.
    var z = NEAR_Z0
    while (z < NEAR_Z1) {
        var x = NEAR_X0
        while (x < NEAR_X1) {
            val inside = x >= 0f && x + 2f <= MAP_W && z >= 0f && z + 2f <= MAP_H
            if (!inside) cell(x, z, 2f)
            x += 2f
        }
        z += 2f
    }
    // Grid jauh (8 unit) sampai kaki gunung.
    z = NEAR_Z0 - 80f
    while (z < NEAR_Z1 + 80f) {
        var x = NEAR_X0 - 80f
        while (x < NEAR_X1 + 80f) {
            val inside = x >= NEAR_X0 && x + 8f <= NEAR_X1 && z >= NEAR_Z0 && z + 8f <= NEAR_Z1
            if (!inside) cell(x, z, 8f)
            x += 8f
        }
        z += 8f
    }
    b.upHint = false
}

private fun mountains(b: MeshBuilder, s: Season) {
    val cx = MAP_W / 2f
    val cz = MAP_H / 2f
    val n = 20
    for (i in 0 until n) {
        val a = i.toFloat() / n * 2f * PI.toFloat() + hash2(i, 3) * 0.25f
        val dist = 70f + hash2(i, 5) * 22f
        val h = 18f + hash2(i, 7) * 20f
        val r = 18f + hash2(i, 9) * 12f
        mountain(b, cx + cos(a) * dist, cz + sin(a) * dist, r, h, i, s)
    }
}

private fun mountain(b: MeshBuilder, x: Float, z: Float, r: Float, h: Float, id: Int, s: Season) {
    val seg = 11
    val base = groundHeight(x, z) - 3f
    val low = if (s == Season.WINTER) 0x8E9EA8 else if (s == Season.AUTUMN) 0x6E6A40 else 0x46703F
    val mid = if (s == Season.WINTER) 0xD8E0E8 else 0x6C7C5E
    val top = if (s == Season.WINTER || h > 30f) SNOW else 0x8C9284
    fun ring(k: Int, f: Float, out: FloatArray) {
        val a = (k % seg).toFloat() / seg * 2f * PI.toFloat()
        val j = 0.78f + hash2(id * 31 + (k % seg), (f * 10).toInt()) * 0.44f
        out[0] = x + cos(a) * r * f * j
        out[1] = z + sin(a) * r * f * j
    }
    val p0 = FloatArray(2); val p1 = FloatArray(2); val q0 = FloatArray(2); val q1 = FloatArray(2)
    val midY = base + h * 0.5f
    val px = x + (hash2(id, 13) - .5f) * r * .2f
    val pz = z + (hash2(id, 17) - .5f) * r * .2f
    b.setCenter(x, base + h * .3f, z)
    for (k in 0 until seg) {
        ring(k, 1f, p0); ring(k + 1, 1f, p1); ring(k, .5f, q0); ring(k + 1, .5f, q1)
        b.quad(p0[0], base, p0[1], p1[0], base, p1[1], q1[0], midY, q1[1], q0[0], midY, q0[1], low, low, mid, mid)
        b.tri(q0[0], midY, q0[1], q1[0], midY, q1[1], px, base + h, pz, mid, mid, top)
    }
    b.clearCenter()
}

private fun outerForest(b: MeshBuilder, sh: MeshBuilder, s: Season) {
    var z = NEAR_Z0
    while (z < NEAR_Z1) {
        var x = NEAR_X0
        while (x < NEAR_X1) {
            val cx = x + 1f; val cz = z + 1f
            val d = distFromMap(cx, cz)
            // Jangan menanam pohon di alur sungai yang keluar dari peta.
            val channel = cz > RIVER_Y0 - 2f && cz < RIVER_Y1 + 3f && d < 14f
            if (d > 1.2f && !channel) {
                val chance = when {
                    d < 7f -> .36f
                    d < 16f -> .18f
                    else -> .06f
                }
                val r = hash2(x.toInt() * 13 + 7, z.toInt() * 17 + 3)
                if (r < chance) {
                    val jx = (hash2(x.toInt(), z.toInt() + 99) - .5f) * 1.4f
                    val jz = (hash2(x.toInt() + 77, z.toInt()) - .5f) * 1.4f
                    tree(b, sh, cx + jx, cz + jz, hash2(x.toInt() + 5, z.toInt() + 9), s, low = d > 9f)
                } else if (d < 6f) {
                    tufts(b, x, z, s, 4, size = 2f)
                    if ((s == Season.SPRING || s == Season.SUMMER) && r > .8f) flowers(b, cx, cz, s, r)
                }
            }
            x += 2f
        }
        z += 2f
    }
}

private fun tufts(b: MeshBuilder, x0: Float, z0: Float, s: Season, n: Int, size: Float = 1f) {
    val c = shade(grassDark(s), if (s == Season.WINTER) .95f else .85f)
    val tip = if (s == Season.WINTER) 0xFFFFFF else shade(grass(s), 1.12f)
    for (i in 0 until n) {
        val x = x0 + hash2((x0 * 7).toInt() + i, (z0 * 3).toInt()) * size
        val z = z0 + hash2((x0 * 5).toInt(), (z0 * 11).toInt() + i) * size
        val y = groundHeight(x, z)
        val h = .14f + hash2(i, (x * 9).toInt()) * .1f
        for (k in 0..2) {
            val a = k * 2.1f + i
            val dx = cos(a) * .07f; val dz = sin(a) * .07f
            b.tri(x - dz * .5f, y, z + dx * .5f, x + dz * .5f, y, z - dx * .5f, x + dx, y + h, z + dz, c, c, tip)
        }
    }
}

private fun flowers(b: MeshBuilder, x: Float, z: Float, s: Season, seed: Float) {
    val cols = if (s == Season.SPRING) intArrayOf(0xF7C6D9, 0xFFFFFF, 0xF2D35B) else intArrayOf(0xF2D35B, 0xE55B4B, 0xFFFFFF)
    for (i in 0 until 5) {
        val fx = x + (hash2(i, (seed * 1000).toInt()) - .5f) * 1.6f
        val fz = z + (hash2((seed * 999).toInt(), i) - .5f) * 1.6f
        val y = groundHeight(fx, fz)
        b.cyl(fx, y, fz, .012f, .012f, .16f, 3, 0x4E8A3A, cap = false)
        b.sphere(fx, y + .18f, fz, .045f, .03f, .045f, 5, 3, cols[i % cols.size])
    }
}

private fun tree(b: MeshBuilder, sh: MeshBuilder, x: Float, z: Float, seed: Float, s: Season, low: Boolean) {
    val y = groundHeight(x, z)
    val size = 0.85f + seed * 0.5f
    val seg = if (low) 6 else 9
    val rings = if (low) 4 else 6
    sh.disc(x, y + .03f, z, .9f * size, .9f * size, 10, 0)
    val conifer = hash2((seed * 7919).toInt(), 3) < 0.32f
    if (conifer) {
        b.cyl(x, y, z, .14f * size, .1f * size, .7f * size, 6, TRUNK)
        val green = mix(0x2E6B3A, 0x3B7A44, seed)
        for (i in 0..2) {
            val r = (1.0f - i * .25f) * size * .85f
            val y0 = y + (.5f + i * .62f) * size
            b.cyl(x, y0, z, r, 0f, 1.15f * size, seg, shade(green, .78f + i * .06f), cTop = shade(green, 1.2f))
            if (s == Season.WINTER) b.cyl(x, y0 + .6f * size, z, r * .5f, 0f, .58f * size, seg, SNOW)
        }
        return
    }
    b.cyl(x, y, z, .16f * size, .1f * size, 1.35f * size, 6, TRUNK, cTop = shade(TRUNK, .85f))
    if (s == Season.WINTER) {
        for (k in 0..3) {
            b.push()
            b.translate(x, y + (1.0f + k * .12f) * size, z)
            b.rotY(k * 90f + seed * 60f)
            b.rotZ(38f)
            b.cyl(0f, 0f, 0f, .06f * size, .02f * size, .85f * size, 4, TRUNK)
            b.pop()
        }
        b.sphere(x, y + 1.38f * size, z, .14f * size, .05f * size, .14f * size, 6, 3, SNOW)
        return
    }
    val leaf = foliage(s, seed)
    val top = y + 1.6f * size
    val hi = shade(leaf, 1.12f)
    val lo = shade(leaf, .62f)
    b.sphere(x, top, z, .78f * size, .64f * size, .78f * size, seg, rings, hi, lo)
    b.sphere(x + .38f * size, top - .22f * size, z + .2f * size, .52f * size, .46f * size, .52f * size, seg, rings, hi, lo)
    b.sphere(x - .34f * size, top - .12f * size, z - .22f * size, .52f * size, .46f * size, .52f * size, seg, rings, hi, lo)
    b.sphere(x - .1f * size, top + .34f * size, z + .1f * size, .45f * size, .38f * size, .45f * size, seg, rings, shade(hi, 1.05f), leaf)
    if (s == Season.SPRING && seed > .5f && !low) {
        for (i in 0 until 9) {
            val a = i * 2.4f + seed * 10f
            val e = (hash2(i, (seed * 500).toInt()) - .3f) * 1.2f
            val bx = x + cos(a) * cos(e) * .74f * size
            val bz = z + sin(a) * cos(e) * .74f * size
            val by = top + sin(e) * .6f * size
            b.sphere(bx, by, bz, .07f, .06f, .07f, 5, 3, 0xF8C3D8)
        }
    }
    if (s == Season.SUMMER && seed > .7f && !low) {
        for (i in 0 until 5) {
            val a = i * 1.3f + seed * 7f
            b.sphere(x + cos(a) * .7f * size, top - .25f * size, z + sin(a) * .7f * size, .07f, .07f, .07f, 5, 3, 0xD8382E)
        }
    }
}

private fun fence(b: MeshBuilder, map: FarmMap, x: Int, y: Int, s: Season) {
    val cx = x + .5f
    val cz = y + .5f
    val top = if (s == Season.WINTER) SNOW else shade(WOOD, 1.15f)
    b.box(cx - .07f, 0f, cz - .07f, cx + .07f, .9f, cz + .07f, WOOD, top)
    if (map.terrain(x + 1, y) == Terrain.FENCE) {
        for (ry in floatArrayOf(.38f, .66f)) b.box(cx, ry, cz - .035f, cx + 1f, ry + .08f, cz + .035f, shade(WOOD, .95f), top)
    }
    if (map.terrain(x, y + 1) == Terrain.FENCE) {
        for (ry in floatArrayOf(.38f, .66f)) b.box(cx - .035f, ry, cz, cx + .035f, ry + .08f, cz + 1f, shade(WOOD, .95f), top)
    }
}

/** Atap pelana memanjang di sumbu X. */
private fun gableRoof(
    b: MeshBuilder, x0: Float, x1: Float, z0: Float, z1: Float,
    eaveY: Float, ridgeY: Float, color: Int, s: Season
) {
    val zm = (z0 + z1) / 2
    val under = shade(color, .55f)
    b.setCenter((x0 + x1) / 2, eaveY - .5f, zm)
    b.quad(x0, eaveY, z0, x1, eaveY, z0, x1, ridgeY, zm, x0, ridgeY, zm, shade(color, .9f), shade(color, .9f), color, color)
    b.quad(x0, eaveY, z1, x1, eaveY, z1, x1, ridgeY, zm, x0, ridgeY, zm, shade(color, .9f), shade(color, .9f), color, color)
    b.clearCenter()
    // Tebal atap dan sisi bawah.
    val t = .12f
    b.setCenter((x0 + x1) / 2, eaveY + 2f, zm)
    b.quad(x0, eaveY - t, z0, x1, eaveY - t, z0, x1, ridgeY - t, zm, x0, ridgeY - t, zm, under)
    b.quad(x0, eaveY - t, z1, x1, eaveY - t, z1, x1, ridgeY - t, zm, x0, ridgeY - t, zm, under)
    b.clearCenter()
    b.box(x0, eaveY - t, z0 - .01f, x1, eaveY, z0 + .02f, shade(color, .7f))
    b.box(x0, eaveY - t, z1 - .02f, x1, eaveY, z1 + .01f, shade(color, .7f))
    b.box(x0 - .02f, ridgeY - .06f, zm - .08f, x1 + .02f, ridgeY + .06f, zm + .08f, shade(color, .75f))
    if (s == Season.WINTER) {
        val e = .25f
        b.setCenter((x0 + x1) / 2, eaveY - .5f, zm)
        b.quad(x0, eaveY + e * .4f + .03f, z0 + (zm - z0) * .25f, x1, eaveY + e * .4f + .03f, z0 + (zm - z0) * .25f, x1, ridgeY + .05f, zm, x0, ridgeY + .05f, zm, SNOW)
        b.quad(x0, eaveY + e * .4f + .03f, z1 - (z1 - zm) * .25f, x1, eaveY + e * .4f + .03f, z1 - (z1 - zm) * .25f, x1, ridgeY + .05f, zm, x0, ridgeY + .05f, zm, SNOW)
        b.clearCenter()
    }
}

private fun window(b: MeshBuilder, x0: Float, y0: Float, x1: Float, y1: Float, z: Float, frame: Int) {
    b.box(x0 - .06f, y0 - .06f, z - .02f, x1 + .06f, y1 + .06f, z + .04f, frame)
    b.box(x0, y0, z + .03f, x1, y1, z + .05f, 0x9ED3EA, 0xC8EAF7)
    b.box((x0 + x1) / 2 - .02f, y0, z + .04f, (x0 + x1) / 2 + .02f, y1, z + .07f, frame)
    b.box(x0, (y0 + y1) / 2 - .02f, z + .04f, x1, (y0 + y1) / 2 + .02f, z + .07f, frame)
}

private fun house(b: MeshBuilder, bd: Building, s: Season, wall: Int, roof: Int, door: Int) {
    val x0 = bd.x + .15f; val x1 = bd.x + bd.w - .15f
    val z0 = bd.y + .2f; val z1 = bd.y + bd.h - .1f
    val wallTop = 1.9f
    b.box(x0 - .06f, 0f, z0 - .06f, x1 + .06f, .28f, z1 + .06f, STONE, shade(STONE, 1.1f))
    b.box(x0, .28f, z0, x1, wallTop, z1, wall)
    // Balok kayu
    val beam = 0x6B4A2E
    for (bx in floatArrayOf(x0, x0 + (x1 - x0) * .5f, x1)) {
        b.box(bx - .06f, .28f, z1 - .02f, bx + .06f, wallTop, z1 + .05f, beam)
        b.box(bx - .06f, .28f, z0 - .05f, bx + .06f, wallTop, z0 + .02f, beam)
    }
    b.box(x0, wallTop - .1f, z1 - .02f, x1, wallTop, z1 + .05f, beam)
    b.box(x0, .9f, z1 - .02f, x1, .98f, z1 + .04f, beam)
    // Dinding pelana
    val zm = (z0 + z1) / 2
    val ridge = 3.05f
    for (gx in floatArrayOf(x0, x1)) {
        b.setCenter((x0 + x1) / 2, wallTop, zm)
        b.tri(gx, wallTop, z0, gx, wallTop, z1, gx, ridge - .05f, zm, shade(wall, .95f))
        b.clearCenter()
    }
    gableRoof(b, x0 - .35f, x1 + .35f, z0 - .45f, z1 + .5f, wallTop - .15f, ridge, roof, s)
    // Cerobong
    b.box(x1 - .9f, 2.1f, z0 + .25f, x1 - .5f, 3.45f, z0 + .65f, 0x8C5A44, if (s == Season.WINTER) SNOW else 0x6E463A)
    // Pintu
    val d0 = bd.doorX + .2f; val d1 = bd.doorX + .8f
    b.box(d0 - .07f, .28f, z1 - .02f, d1 + .07f, 1.55f, z1 + .06f, beam)
    b.box(d0, .28f, z1 + .02f, d1, 1.48f, z1 + .08f, door)
    for (k in 1..2) b.box(d0 + k * .2f - .01f, .3f, z1 + .07f, d0 + k * .2f + .01f, 1.46f, z1 + .09f, shade(door, .75f))
    b.sphere(d1 - .08f, .9f, z1 + .1f, .03f, .03f, .03f, 5, 3, 0xE5C04A)
    b.box(d0 - .25f, 1.6f, z1, d1 + .25f, 1.68f, z1 + .5f, shade(roof, .8f))
    b.box(d0 - .25f, 0f, z1 + .02f, d1 + .25f, .14f, z1 + .4f, STONE, shade(STONE, 1.12f))
    // Jendela dan kotak bunga
    window(b, x1 - 1.25f, 1.0f, x1 - .45f, 1.55f, z1 + .02f, 0xF7F3EA)
    b.box(x1 - 1.35f, .78f, z1 + .02f, x1 - .35f, .92f, z1 + .25f, 0x7A5232)
    if (s == Season.SPRING || s == Season.SUMMER) {
        for (i in 0 until 6) {
            val fx = x1 - 1.25f + i * .16f
            b.sphere(fx, .97f, z1 + .14f, .07f, .06f, .07f, 6, 3, 0x4E8A3A)
            b.sphere(fx, 1.03f, z1 + .16f, .045f, .04f, .045f, 5, 3, if (i % 2 == 0) 0xE5484D else 0xF2D35B)
        }
    }
    window(b, x0 + .35f, 1.0f, x0 + .95f, 1.55f, z1 + .02f, 0xF7F3EA)
    // Jendela samping
    b.push()
    b.translate(x0, 0f, zm)
    b.rotY(-90f)
    window(b, -.35f, 1.0f, .35f, 1.5f, .0f, 0xF7F3EA)
    b.pop()
}

private fun barn(b: MeshBuilder, bd: Building, s: Season) {
    val x0 = bd.x + .1f; val x1 = bd.x + bd.w - .1f
    val z0 = bd.y + .15f; val z1 = bd.y + bd.h - .05f
    val wallTop = 2.3f
    val red = 0xA8432F
    val trim = 0xF2EEE6
    b.box(x0, 0f, z0, x1, wallTop, z1, red)
    for (k in 0..9) {
        val px = x0 + (x1 - x0) * k / 9f
        b.box(px - .012f, .05f, z1 - .01f, px + .012f, wallTop - .05f, z1 + .02f, shade(red, .82f))
    }
    for (cx in floatArrayOf(x0, x1)) for (cz in floatArrayOf(z0, z1)) {
        b.box(cx - .08f, 0f, cz - .08f, cx + .08f, wallTop, cz + .08f, trim)
    }
    b.box(x0 - .05f, wallTop - .1f, z1, x1 + .05f, wallTop, z1 + .06f, trim)
    // Atap gambrel
    val zm = (z0 + z1) / 2
    val prof = listOf(
        z0 - .4f to wallTop - .1f, z0 + .55f to 3.25f, zm to 3.8f, z1 - .55f to 3.25f, z1 + .4f to wallTop - .1f
    )
    val roof = 0x5B4636
    b.setCenter((x0 + x1) / 2, 1.5f, zm)
    for (i in 0 until prof.size - 1) {
        val (za, ya) = prof[i]; val (zb, yb) = prof[i + 1]
        b.quad(x0 - .3f, ya, za, x1 + .3f, ya, za, x1 + .3f, yb, zb, x0 - .3f, yb, zb, if (i == 1 || i == 2) roof else shade(roof, .9f))
        if (s == Season.WINTER && (i == 1 || i == 2)) {
            b.quad(x0 - .3f, ya + .05f, za, x1 + .3f, ya + .05f, za, x1 + .3f, yb + .05f, zb, x0 - .3f, yb + .05f, zb, SNOW)
        }
    }
    b.clearCenter()
    // Dinding ujung
    val outline = listOf(z0 to wallTop, z0 + .55f to 3.2f, zm to 3.72f, z1 - .55f to 3.2f, z1 to wallTop)
    for (gx in floatArrayOf(x0, x1)) {
        b.setCenter((x0 + x1) / 2, wallTop, zm)
        for (i in 0 until outline.size - 1) {
            b.tri(gx, wallTop, zm, gx, outline[i].second, outline[i].first, gx, outline[i + 1].second, outline[i + 1].first, red)
        }
        b.clearCenter()
    }
    // Pintu besar dengan silang putih
    val d0 = bd.doorX - .5f; val d1 = bd.doorX + 1.5f
    b.box(d0 - .1f, 0f, z1, d1 + .1f, 2.0f, z1 + .06f, trim)
    b.box(d0, 0f, z1 + .03f, d1, 1.9f, z1 + .08f, 0x7A2E1F)
    b.box((d0 + d1) / 2 - .04f, 0f, z1 + .05f, (d0 + d1) / 2 + .04f, 1.9f, z1 + .1f, trim)
    for ((cx, sign) in listOf(d0 + .5f to 1f, d1 - .5f to -1f)) {
        b.push()
        b.translate(cx, .95f, z1 + .09f)
        b.rotZ(sign * 62f)
        b.box(-1.05f, -.05f, -.01f, 1.05f, .05f, .02f, trim)
        b.pop()
    }
    // Jendela loteng
    b.box(bd.doorX + .15f, 2.55f, z1 - .02f, bd.doorX + .85f, 3.1f, z1 + .05f, trim)
    b.box(bd.doorX + .23f, 2.62f, z1 + .03f, bd.doorX + .77f, 3.03f, z1 + .07f, 0x3A2A20)
    // Lentera
    b.box(d1 + .3f, 1.6f, z1 + .05f, d1 + .45f, 1.82f, z1 + .2f, 0xFFE3A0)
}

private fun silo(b: MeshBuilder, sh: MeshBuilder, x: Float, z: Float, s: Season) {
    sh.disc(x, .02f, z, 1.2f, 1.2f, 14, 0)
    b.cyl(x, 0f, z, .85f, .85f, 4f, 14, 0xC9C2B4, cap = false)
    for (k in 0..3) b.cyl(x, .6f + k * .95f, z, .87f, .87f, .08f, 14, 0x8E8A82, cap = false)
    b.sphere(x, 4f, z, .88f, .7f, .88f, 14, 6, if (s == Season.WINTER) SNOW else 0x6F8494, 0x55606C)
}

private fun shop(b: MeshBuilder, bd: Building, s: Season) {
    val x0 = bd.x + .1f; val x1 = bd.x + bd.w - .1f
    val z0 = bd.y + .15f; val z1 = bd.y + bd.h - .4f
    val wallTop = 2.0f
    val wall = 0xF3D9A0
    b.box(x0 - .05f, 0f, z0 - .05f, x1 + .05f, .22f, z1 + .05f, STONE)
    b.box(x0, .22f, z0, x1, wallTop, z1, wall)
    for (k in 1..8) {
        val y = .22f + k * .2f
        b.box(x0 - .01f, y - .015f, z1, x1 + .01f, y, z1 + .02f, shade(wall, .85f))
    }
    val zm = (z0 + z1) / 2
    for (gx in floatArrayOf(x0, x1)) {
        b.setCenter((x0 + x1) / 2, wallTop, zm)
        b.tri(gx, wallTop, z0, gx, wallTop, z1, gx, 2.95f, zm, shade(wall, .95f))
        b.clearCenter()
    }
    gableRoof(b, x0 - .3f, x1 + .3f, z0 - .4f, z1 + .4f, wallTop - .12f, 3.0f, 0x3E6E9E, s)
    // Kanopi bergaris
    val ax0 = x0 + .15f; val ax1 = x1 - .15f
    val n = 10
    b.setCenter((ax0 + ax1) / 2, 0f, z1)
    for (i in 0 until n) {
        val a = ax0 + (ax1 - ax0) * i / n
        val c = ax0 + (ax1 - ax0) * (i + 1) / n
        val col = if (i % 2 == 0) 0xD9473B else 0xF7F3EA
        b.quad(a, 1.72f, z1 + .02f, c, 1.72f, z1 + .02f, c, 1.38f, z1 + .62f, a, 1.38f, z1 + .62f, col)
        b.quad(a, 1.38f, z1 + .62f, c, 1.38f, z1 + .62f, c, 1.26f, z1 + .62f, a, 1.26f, z1 + .62f, shade(col, .9f))
    }
    b.clearCenter()
    // Papan nama dengan lambang sayur
    b.box(bd.x + 1.2f, 1.85f, z1 + .02f, bd.x + 2.8f, 2.3f, z1 + .1f, 0x6B4A2E)
    b.sphere(bd.x + 1.75f, 2.07f, z1 + .12f, .12f, .12f, .05f, 8, 4, 0xE8822A)
    b.sphere(bd.x + 2.05f, 2.07f, z1 + .12f, .1f, .1f, .05f, 8, 4, 0xE0392B)
    b.sphere(bd.x + 2.3f, 2.07f, z1 + .12f, .09f, .11f, .05f, 8, 4, 0x6AAE42)
    // Pintu kaca
    val d0 = bd.doorX + .2f; val d1 = bd.doorX + .8f
    b.box(d0 - .06f, .22f, z1 - .01f, d1 + .06f, 1.3f, z1 + .05f, 0x6B4A2E)
    b.box(d0, .25f, z1 + .03f, d1, 1.24f, z1 + .06f, 0xA9D9EE)
    window(b, x1 - 1.1f, .7f, x1 - .3f, 1.2f, z1 + .02f, 0x6B4A2E)
    // Peti hasil bumi
    val cx = bd.x + .35f
    b.box(cx, .0f, z1 + .05f, cx + .55f, .38f, z1 + .38f, WOOD)
    for (i in 0..2) b.sphere(cx + .12f + i * .16f, .43f, z1 + .2f, .08f, .07f, .08f, 6, 3, 0xE0392B)
    b.box(x1 - .55f, .0f, z1 + .05f, x1 - .05f, .32f, z1 + .36f, WOOD)
    for (i in 0..1) b.sphere(x1 - .42f + i * .24f, .4f, z1 + .2f, .1f, .09f, .1f, 6, 3, 0xF2C933)
}

private fun shippingBin(b: MeshBuilder, sh: MeshBuilder, tx: Int, ty: Int, s: Season) {
    val x0 = tx + .12f; val x1 = tx + .88f
    val z0 = ty + .2f; val z1 = ty + .85f
    sh.disc(tx + .5f, .02f, ty + .52f, .55f, .45f, 12, 0)
    b.box(x0, 0f, z0, x1, .52f, z1, 0x9A6534)
    for (k in 1..3) b.box(x0 - .01f, k * .13f - .01f, z1, x1 + .01f, k * .13f + .01f, z1 + .02f, 0x6E4523)
    b.box(x0 - .05f, .52f, z0 - .05f, x1 + .05f, .6f, z1 + .05f, 0x6E4523, if (s == Season.WINTER) SNOW else 0x7E522C)
}

private fun decor(b: MeshBuilder, sh: MeshBuilder, tx: Int, ty: Int, d: Decor, s: Season) {
    val cx = tx + .5f
    val cz = ty + .5f
    when (d) {
        Decor.HAY -> {
            sh.disc(cx, .02f, cz, .55f, .5f, 12, 0)
            b.push()
            b.translate(cx, .38f, cz)
            b.rotZ(90f)
            b.cyl(0f, -.42f, 0f, .38f, .38f, .84f, 12, 0xD8B24C, topColor = 0xC9A23E)
            b.cyl(0f, -.42f, 0f, .385f, .385f, .05f, 12, 0x9E7B2E, cap = false)
            b.cyl(0f, .37f, 0f, .385f, .385f, .05f, 12, 0x9E7B2E, cap = false)
            b.pop()
            b.cyl(cx, .38f, cz - .385f, .015f, .015f, .02f, 3, 0x9E7B2E)
        }
        Decor.LOGS -> {
            sh.disc(cx, .02f, cz, .55f, .45f, 12, 0)
            val logs = listOf(-.2f to .14f, .2f to .14f, 0f to .4f)
            for ((ox, oy) in logs) {
                b.push()
                b.translate(cx + ox, oy, cz)
                b.rotX(90f)
                b.cyl(0f, -.4f, 0f, .14f, .14f, .8f, 8, 0x7A5232, topColor = 0xD9B98A)
                b.pop()
            }
        }
        Decor.BUSH -> {
            sh.disc(cx, .02f, cz, .55f, .55f, 12, 0)
            val leaf = if (s == Season.WINTER) 0x557A5A else foliage(if (s == Season.AUTUMN) Season.AUTUMN else Season.SUMMER, .4f)
            b.sphere(cx, .35f, cz, .45f, .38f, .45f, 9, 5, shade(leaf, 1.1f), shade(leaf, .6f))
            b.sphere(cx + .25f, .25f, cz + .15f, .3f, .26f, .3f, 8, 4, shade(leaf, 1.05f), shade(leaf, .6f))
            if (s == Season.WINTER) b.sphere(cx, .6f, cz, .32f, .12f, .32f, 8, 3, SNOW)
            if (s == Season.SPRING || s == Season.SUMMER) {
                for (i in 0 until 6) {
                    val a = i * 1.05f
                    b.sphere(cx + cos(a) * .38f, .42f + sin(i * 2f) * .1f, cz + sin(a) * .38f, .05f, .05f, .05f, 5, 3, if (s == Season.SPRING) 0xFFFFFF else 0xE5484D)
                }
            }
        }
        Decor.SIGN -> {
            b.box(cx - .04f, 0f, cz - .04f, cx + .04f, 1f, cz + .04f, WOOD_DARK)
            b.box(cx - .4f, .62f, cz - .03f, cx + .4f, .98f, cz + .05f, WOOD, if (s == Season.WINTER) SNOW else shade(WOOD, 1.1f))
            b.box(cx - .3f, .78f, cz + .05f, cx + .3f, .82f, cz + .06f, WOOD_DARK)
        }
        Decor.LAMP -> {
            b.box(cx - .05f, 0f, cz - .05f, cx + .05f, 1.6f, cz + .05f, 0x3A3A3A)
            b.box(cx - .05f, 1.5f, cz - .05f, cx + .3f, 1.56f, cz + .05f, 0x3A3A3A)
            b.box(cx + .17f, 1.22f, cz - .09f, cx + .35f, 1.48f, cz + .09f, 0xFFE9A8)
            b.cyl(cx + .26f, 1.48f, cz, .14f, 0f, .12f, 4, 0x3A3A3A)
        }
        Decor.BENCH -> {
            sh.disc(cx, .02f, cz, .55f, .3f, 10, 0)
            val wood = 0x9A6A3C
            val iron = 0x3A3A3A
            for (lx in floatArrayOf(cx - .38f, cx + .34f)) {
                b.box(lx, 0f, cz - .16f, lx + .05f, .38f, cz - .12f, iron)
                b.box(lx, 0f, cz + .12f, lx + .05f, .38f, cz + .16f, iron)
                b.box(lx, .38f, cz - .2f, lx + .05f, .78f, cz - .16f, iron)
            }
            for (k in 0..2) b.box(cx - .45f, .38f, cz - .16f + k * .11f, cx + .45f, .42f, cz - .08f + k * .11f, wood, if (s == Season.WINTER) SNOW else shade(wood, 1.1f))
            for (k in 0..1) b.box(cx - .45f, .5f + k * .14f, cz - .2f, cx + .45f, .6f + k * .14f, cz - .17f, wood)
        }
        Decor.FLOWERBED -> {
            b.box(cx - .45f, 0f, cz - .45f, cx + .45f, .22f, cz + .45f, STONE, shade(STONE, 1.12f))
            b.box(cx - .38f, .2f, cz - .38f, cx + .38f, .24f, cz + .38f, if (s == Season.WINTER) SNOW else 0x5A3A22)
            if (s != Season.WINTER) {
                val cols = when (s) {
                    Season.SPRING -> intArrayOf(0xF7C6D9, 0xF2D35B, 0xFFFFFF)
                    Season.SUMMER -> intArrayOf(0xE5484D, 0xF2A93B, 0xF2D35B)
                    else -> intArrayOf(0xC0452E, 0xE3A33A, 0x9C4F8F)
                }
                for (i in 0 until 9) {
                    val fx = cx - .25f + (i % 3) * .25f
                    val fz = cz - .25f + (i / 3) * .25f
                    b.sphere(fx, .3f, fz, .09f, .07f, .09f, 6, 3, 0x4E8A3A)
                    b.sphere(fx, .38f, fz, .055f, .045f, .055f, 6, 3, cols[i % cols.size])
                }
            }
        }
        Decor.DOGHOUSE -> doghouse(b, sh, cx, cz, s)
        Decor.RUBBLE -> {
            sh.disc(cx, .02f, cz, .55f, .5f, 12, 0)
            for (i in 0 until 6) {
                val a = i * 1.9f + tx
                val r = .1f + hash2(tx * 7 + i, ty) * .25f
                val sz = .12f + hash2(i, tx + ty) * .14f
                b.sphere(cx + cos(a) * r, sz * .4f, cz + sin(a) * r, sz * 1.2f, sz * .8f, sz, 6, 4, mix(STONE, 0x6E6A62, hash2(i, ty)), shade(STONE, .65f))
            }
            if (s == Season.WINTER) b.sphere(cx, .2f, cz, .3f, .08f, .3f, 8, 3, SNOW)
        }
        Decor.LANTERN -> {
            b.box(cx - .05f, 0f, cz - .05f, cx + .05f, 1.3f, cz + .05f, WOOD_DARK)
            b.box(cx - .05f, 1.2f, cz - .05f, cx + .05f, 1.26f, cz + .3f, WOOD_DARK)
            b.box(cx - .09f, .88f, cz + .14f, cx + .09f, 1.12f, cz + .32f, 0xFFD27A)
            b.cyl(cx, 1.12f, cz + .23f, .12f, 0f, .1f, 4, 0x3A3A3A)
        }
        Decor.MINECART -> {
            sh.disc(cx, .02f, cz, .55f, .4f, 12, 0)
            for (rx in floatArrayOf(cx - .22f, cx + .22f)) b.box(rx - .02f, 0f, cz - .5f, rx + .02f, .04f, cz + .5f, 0x5E646A)
            for (k in 0..3) b.box(cx - .35f, 0f, cz - .42f + k * .28f, cx + .35f, .03f, cz - .36f + k * .28f, WOOD_DARK)
            for (wx in floatArrayOf(cx - .27f, cx + .27f)) for (wz in floatArrayOf(cz - .2f, cz + .2f)) {
                b.push(); b.translate(wx, .1f, wz); b.rotZ(90f)
                b.cyl(0f, -.03f, 0f, .09f, .09f, .06f, 8, 0x3A3A3A)
                b.pop()
            }
            b.box(cx - .3f, .14f, cz - .32f, cx + .3f, .52f, cz + .32f, 0x7A5A3A, 0x5A3E26)
            b.box(cx - .31f, .48f, cz - .33f, cx + .31f, .53f, cz + .33f, 0x5E646A)
            for (i in 0 until 5) b.sphere(cx - .16f + i * .08f, .55f, cz + (hash2(i, 3) - .5f) * .3f, .09f, .07f, .09f, 6, 3, if (i == 2) 0xD9803A else 0x3A3836)
        }
    }
}

/** Rumah anjing kecil menghadap selatan. */
private fun doghouse(b: MeshBuilder, sh: MeshBuilder, cx: Float, cz: Float, s: Season) {
    sh.disc(cx, .02f, cz, .6f, .55f, 12, 0)
    val wall = 0xB5653A
    val x0 = cx - .38f; val x1 = cx + .38f
    val z0 = cz - .36f; val z1 = cz + .36f
    b.box(x0, 0f, z0, x1, .55f, z1, wall)
    b.setCenter(cx, .3f, cz)
    b.tri(x0, .55f, z1, x1, .55f, z1, cx, .85f, z1, shade(wall, .95f))
    b.tri(x0, .55f, z0, x1, .55f, z0, cx, .85f, z0, shade(wall, .95f))
    b.clearCenter()
    val roof = if (s == Season.WINTER) SNOW else 0x7A2E24
    b.setCenter(cx, .4f, cz)
    b.quad(x0 - .08f, .5f, z0 - .08f, x0 - .08f, .5f, z1 + .1f, cx, .9f, z1 + .1f, cx, .9f, z0 - .08f, roof)
    b.quad(x1 + .08f, .5f, z0 - .08f, x1 + .08f, .5f, z1 + .1f, cx, .9f, z1 + .1f, cx, .9f, z0 - .08f, roof)
    b.clearCenter()
    // Lubang pintu dan papan nama
    b.box(cx - .17f, 0f, z1, cx + .17f, .42f, z1 + .02f, 0x22160E)
    b.sphere(cx, .42f, z1 + .01f, .17f, .1f, .02f, 8, 3, 0x22160E)
    b.box(cx - .14f, .62f, z1 + .01f, cx + .14f, .72f, z1 + .04f, 0xF2E6C8)
    // Mangkuk makan
    b.cyl(cx + .5f, 0f, cz + .55f, .12f, .14f, .07f, 10, 0xC0392B, topColor = 0x6E4628)
}

/** Kandang kuda kayu dengan dua bilik berpintu setengah. */
private fun stable(b: MeshBuilder, bd: Building, s: Season) {
    val x0 = bd.x + .1f; val x1 = bd.x + bd.w - .1f
    val z0 = bd.y + .2f; val z1 = bd.y + bd.h - .05f
    val wallTop = 2.0f
    val wood = 0x8A5A34
    b.box(x0, 0f, z0, x1, wallTop, z1, wood)
    for (k in 0..12) {
        val px = x0 + (x1 - x0) * k / 12f
        b.box(px - .012f, .03f, z1 - .01f, px + .012f, wallTop - .03f, z1 + .02f, shade(wood, .78f))
    }
    for (cx in floatArrayOf(x0, x1)) for (cz in floatArrayOf(z0, z1)) {
        b.box(cx - .08f, 0f, cz - .08f, cx + .08f, wallTop, cz + .08f, WOOD_DARK)
    }
    val zm = (z0 + z1) / 2
    for (gx in floatArrayOf(x0, x1)) {
        b.setCenter((x0 + x1) / 2, wallTop, zm)
        b.tri(gx, wallTop, z0, gx, wallTop, z1, gx, 3.0f, zm, shade(wood, .92f))
        b.clearCenter()
    }
    gableRoof(b, x0 - .3f, x1 + .3f, z0 - .4f, z1 + .45f, wallTop - .12f, 3.05f, 0x4E6B3A, s)
    // Dua bilik
    val stallW = 1.2f
    for (sx in floatArrayOf(x0 + .35f, x1 - .35f - stallW)) {
        b.box(sx - .08f, 0f, z1, sx + stallW + .08f, 1.65f, z1 + .05f, WOOD_DARK)
        b.box(sx, 0f, z1 + .02f, sx + stallW, 1.55f, z1 + .06f, 0x1E140C)
        b.box(sx + .1f, .9f, z1 - .3f, sx + stallW - .1f, 1.2f, z1 - .05f, 0xD8B24C)
        b.box(sx, 0f, z1 + .05f, sx + stallW, .85f, z1 + .1f, shade(wood, 1.15f))
        b.box(sx, .8f, z1 + .05f, sx + stallW, .88f, z1 + .12f, WOOD_DARK)
        b.push()
        b.translate(sx + stallW / 2, .43f, z1 + .11f)
        b.rotZ(45f)
        b.box(-.5f, -.03f, -.01f, .5f, .03f, .02f, WOOD_DARK)
        b.pop()
    }
    // Tapal kuda di atas, lentera, dan ember air
    val hx = (x0 + x1) / 2
    for (i in 0..6) {
        val a = PI.toFloat() * (i / 6f)
        b.sphere(hx + cos(a) * .14f, 1.72f - sin(a) * .14f, z1 + .06f, .03f, .03f, .02f, 5, 3, 0xA9A9A9)
    }
    b.box(hx - .07f, 1.25f, z1 + .05f, hx + .07f, 1.47f, z1 + .2f, 0xFFE3A0)
    b.cyl(x1 + .25f, 0f, z1 + .2f, .15f, .17f, .3f, 10, 0x8E8A82, topColor = 0x3D7FB5)
}

/** Rumah adat Batak (rumah bolon): bertiang, dinding miring, atap pelana melengkung tinggi, dan gorga. */
private fun rumahBolon(b: MeshBuilder, bd: Building, s: Season) {
    val x0 = bd.x + .15f; val x1 = bd.x + bd.w - .15f
    val z0 = bd.y + .3f; val z1 = bd.y + bd.h - .4f
    val xm = (x0 + x1) / 2
    val zm = (z0 + z1) / 2
    val floorY = .95f
    val wallTop = 1.75f
    val red = 0xA0281E
    val white = 0xF2EEE6
    val black = 0x1E1A18
    val woodDark = 0x4A2E1C

    // Tiang dan lantai panggung
    for (px in floatArrayOf(x0 + .15f, xm, x1 - .15f)) for (pz in floatArrayOf(z0 + .2f, zm, z1 - .2f)) {
        b.cyl(px, 0f, pz, .1f, .1f, floorY, 6, 0x3B2A1E)
        b.cyl(px, 0f, pz, .16f, .14f, .1f, 6, STONE)
    }
    b.box(x0 - .05f, floorY, z0 - .05f, x1 + .05f, floorY + .14f, z1 + .05f, 0x5A3A22)
    b.box(x0 - .1f, floorY + .1f, z1 + .02f, x1 + .1f, floorY + .2f, z1 + .1f, red)

    // Dinding miring keluar
    val fy = floorY + .14f
    val lean = .22f
    b.setCenter(xm, (fy + wallTop) / 2, zm)
    b.quad(x0, fy, z1, x1, fy, z1, x1 + lean, wallTop, z1 + lean * .6f, x0 - lean, wallTop, z1 + lean * .6f, woodDark)
    b.quad(x0, fy, z0, x1, fy, z0, x1 + lean, wallTop, z0 - lean * .6f, x0 - lean, wallTop, z0 - lean * .6f, woodDark)
    b.quad(x0, fy, z0, x0, fy, z1, x0 - lean, wallTop, z1 + lean * .6f, x0 - lean, wallTop, z0 - lean * .6f, shade(woodDark, .9f))
    b.quad(x1, fy, z0, x1, fy, z1, x1 + lean, wallTop, z1 + lean * .6f, x1 + lean, wallTop, z0 - lean * .6f, shade(woodDark, .9f))
    b.clearCenter()

    // Gorga: pola segitiga merah-putih-hitam di dinding depan
    fun wall(u: Float, t: Float, out: FloatArray) {
        val bx = x0 + (x1 - x0) * u
        val tx = (x0 - lean) + (x1 - x0 + 2 * lean) * u
        out[0] = bx + (tx - bx) * t
        out[1] = fy + (wallTop - fy) * t
        out[2] = z1 + lean * .6f * t + .025f
    }
    val p = FloatArray(3); val q = FloatArray(3); val r = FloatArray(3)
    val n = 8
    b.setCenter(xm, (fy + wallTop) / 2, zm)
    for (i in 0 until n) {
        val u0 = i / n.toFloat(); val u1 = (i + 1) / n.toFloat(); val um = (u0 + u1) / 2
        wall(u0, .5f, p); wall(u1, .5f, q); wall(um, .92f, r)
        b.tri(p[0], p[1], p[2], q[0], q[1], q[2], r[0], r[1], r[2], red)
        wall(um, .92f, p); wall(u1, .5f, q)
        val nx = if (i + 1 < n) (i + 1.5f) / n else u1
        wall(nx, .92f, r)
        b.tri(p[0], p[1], p[2], q[0], q[1], q[2], r[0], r[1], r[2], if (i % 2 == 0) white else black)
    }
    wall(0f, .4f, p); wall(1f, .4f, q); wall(1f, .48f, r)
    val s4 = FloatArray(3); wall(0f, .48f, s4)
    b.quad(p[0], p[1], p[2], q[0], q[1], q[2], r[0], r[1], r[2], s4[0], s4[1], s4[2], white)
    b.clearCenter()

    // Pintu kecil dan tangga kayu
    val d0 = bd.doorX + .25f; val d1 = bd.doorX + .75f
    b.box(d0 - .06f, fy, z1 + .02f, d1 + .06f, fy + .55f, z1 + .1f, red)
    b.box(d0, fy, z1 + .06f, d1, fy + .5f, z1 + .12f, 0x2A1A10)
    for (sx in floatArrayOf(d0, d1 - .05f)) {
        b.push()
        b.translate(sx, 0f, z1 + .75f)
        b.rotX(-38f)
        b.box(0f, 0f, -.03f, .05f, 1.25f, .03f, 0x5A3A22)
        b.pop()
    }
    for (k in 0..3) {
        val t = (k + .5f) / 4f
        b.box(d0, floorY * t, z1 + .75f - .7f * t, d1, floorY * t + .05f, z1 + .82f - .7f * t, 0x6E4628)
    }

    // Atap pelana melengkung: ujung depan dan belakang naik tinggi
    val zs = z0 - .95f
    val ze = z1 + 1.05f
    val hw = (x1 - x0) / 2 + .55f
    fun ridge(t: Float): Float { val c = (2 * t - 1); return 3.45f + 1.35f * c * c }
    fun eave(t: Float): Float { val c = (2 * t - 1); return wallTop + .1f + .5f * c * c }
    val roof = 0x2F2925
    val segs = 12
    b.setCenter(xm, wallTop - 1f, zm)
    for (i in 0 until segs) {
        val t0 = i / segs.toFloat(); val t1 = (i + 1) / segs.toFloat()
        val za = zs + (ze - zs) * t0; val zb = zs + (ze - zs) * t1
        val c = shade(roof, .9f + hash2(i, 5) * .2f)
        b.quad(xm - hw, eave(t0), za, xm - hw, eave(t1), zb, xm, ridge(t1), zb, xm, ridge(t0), za, c, c, shade(c, 1.15f), shade(c, 1.15f))
        b.quad(xm + hw, eave(t0), za, xm + hw, eave(t1), zb, xm, ridge(t1), zb, xm, ridge(t0), za, c, c, shade(c, 1.15f), shade(c, 1.15f))
        if (s == Season.WINTER && t0 > .2f && t1 < .8f) {
            b.quad(xm - hw * .6f, (eave(t0) + ridge(t0)) / 2 + .1f, za, xm - hw * .6f, (eave(t1) + ridge(t1)) / 2 + .1f, zb, xm, ridge(t1) + .06f, zb, xm, ridge(t0) + .06f, za, SNOW)
            b.quad(xm + hw * .6f, (eave(t0) + ridge(t0)) / 2 + .1f, za, xm + hw * .6f, (eave(t1) + ridge(t1)) / 2 + .1f, zb, xm, ridge(t1) + .06f, zb, xm, ridge(t0) + .06f, za, SNOW)
        }
    }
    b.clearCenter()

    // Segitiga muka depan dengan lapisan gorga, dan muka belakang polos
    fun gable(z: Float, decorated: Boolean) {
        val t = (z - zs) / (ze - zs)
        val ey = eave(t); val ry = ridge(t) - .08f
        val ax = xm - hw + .25f; val bx2 = xm + hw - .25f
        b.setCenter(xm, ey, zm)
        if (!decorated) {
            b.tri(ax, ey, z, bx2, ey, z, xm, ry, z, woodDark)
        } else {
            val cy = (ey * 2 + ry) / 3
            val layers = listOf(1f to red, .72f to white, .5f to black, .3f to red)
            for ((k, layer) in layers.withIndex()) {
                val (sc, col) = layer
                val dz = k * .012f
                b.tri(
                    xm + (ax - xm) * sc, cy + (ey - cy) * sc, z + dz,
                    xm + (bx2 - xm) * sc, cy + (ey - cy) * sc, z + dz,
                    xm, cy + (ry - cy) * sc, z + dz, col
                )
            }
        }
        b.clearCenter()
    }
    gable(z1 + lean * .6f + .02f, decorated = true)
    gable(z0 - lean * .6f - .02f, decorated = false)
    // Kepala kerbau kecil di ujung bubungan depan
    b.sphere(xm, ridge(1f) - .1f, ze - .05f, .12f, .1f, .1f, 8, 4, white)
    for (sx in floatArrayOf(-1f, 1f)) {
        b.push(); b.translate(xm + sx * .1f, ridge(1f) - .05f, ze - .05f); b.rotZ(-sx * 60f)
        b.cyl(0f, 0f, 0f, .03f, 0f, .2f, 5, white)
        b.pop()
    }
}

// Ukuran air mancur, dipakai juga oleh efek partikel di renderer.
const val FOUNTAIN_BASIN_R = 1.25f
const val FOUNTAIN_WATER_Y = .36f
const val FOUNTAIN_BOWL_R = .52f
const val FOUNTAIN_BOWL_Y = 1.11f
const val FOUNTAIN_JET_Y = 1.78f

/**
 * Air mancur dua tingkat di tengah alun-alun. Kolam bawah dan mangkuk atas berlubang
 * (dinding + bibir + dasar), jadi permukaan air terlihat dan tidak bertabrakan dengan batu.
 */
private fun fountain(b: MeshBuilder, sh: MeshBuilder, wa: MeshBuilder, fl: MeshBuilder, x: Float, z: Float, s: Season) {
    sh.disc(x, .02f, z, 1.75f, 1.75f, 24, 0)
    val stone = 0xCFC8BC
    val inner = shade(stone, .72f)
    val bed = 0x51626A
    val seg = 28

    // Kolam bawah: dinding luar, dinding dalam, bibir, dasar.
    b.cyl(x, 0f, z, 1.48f, 1.45f, .5f, seg, shade(stone, .9f), cap = false, cTop = stone)
    b.cyl(x, .05f, z, FOUNTAIN_BASIN_R, FOUNTAIN_BASIN_R, .45f, seg, inner, cap = false)
    b.ring(x, .5f, z, FOUNTAIN_BASIN_R, 1.48f, seg, stone)
    b.ring(x, .5f, z, 1.36f, 1.39f, seg, shade(stone, .85f))
    b.disc(x, .05f, z, FOUNTAIN_BASIN_R, FOUNTAIN_BASIN_R, seg, bed)

    // Tiang tengah dan mangkuk atas.
    b.cyl(x, 0f, z, .22f, .16f, 1.0f, 12, stone)
    b.cyl(x, .92f, z, .16f, .62f, .24f, 18, shade(stone, .92f), cap = false, cTop = stone)
    b.ring(x, 1.16f, z, FOUNTAIN_BOWL_R, .62f, 18, stone)
    // Dasar mangkuk dibuat lebih kecil dari dinding corong di ketinggian itu supaya tidak menonjol keluar.
    b.disc(x, 1.08f, z, .45f, .45f, 18, bed)
    b.cyl(x, 1.04f, z, .09f, .065f, .6f, 10, stone)
    b.sphere(x, 1.68f, z, .1f, .09f, .1f, 10, 5, stone, shade(stone, .8f))

    val frozen = s == Season.WINTER
    val water = if (frozen) 0xD8ECF6 else 0x4A90C8
    val saved = wa.alpha
    wa.alpha = if (frozen) .96f else .78f
    wa.disc(x, FOUNTAIN_WATER_Y, z, FOUNTAIN_BASIN_R, FOUNTAIN_BASIN_R, seg, water)
    wa.disc(x, FOUNTAIN_BOWL_Y, z, FOUNTAIN_BOWL_R, FOUNTAIN_BOWL_R, 18, water)
    wa.alpha = saved

    if (frozen) {
        // Musim dingin: air membeku, ada es yang menggantung di bibir mangkuk.
        for (i in 0 until 12) {
            val a = i / 12f * 2f * PI.toFloat()
            val len = .12f + hash2(i, 21) * .16f
            b.cyl(x + cos(a) * .6f, 1.16f - len, z + sin(a) * .6f, .004f, .03f, len, 5, 0xE6F4FB)
        }
        return
    }

    // Tirai air yang jatuh dari bibir mangkuk atas ke kolam bawah.
    val profile = floatArrayOf(.63f, 1.16f, .7f, 1.0f, .8f, .75f, .9f, .5f, .96f, FOUNTAIN_WATER_Y)
    fl.alpha = .6f
    val fseg = 32
    for (k in 0 until profile.size / 2 - 1) {
        val r0 = profile[k * 2]; val y0 = profile[k * 2 + 1]
        val r1 = profile[k * 2 + 2]; val y1 = profile[k * 2 + 3]
        for (i in 0 until fseg) {
            val a0 = i / fseg.toFloat() * 2f * PI.toFloat()
            val a1 = (i + 1) / fseg.toFloat() * 2f * PI.toFloat()
            fl.quad(
                x + cos(a0) * r0, y0, z + sin(a0) * r0, x + cos(a1) * r0, y0, z + sin(a1) * r0,
                x + cos(a1) * r1, y1, z + sin(a1) * r1, x + cos(a0) * r1, y1, z + sin(a0) * r1,
                0xCFEAF7
            )
        }
    }
}

private fun pond(b: MeshBuilder, wa: MeshBuilder, s: Season) {
    val cx = (POND_X0 + POND_X1 + 1) / 2f
    val cz = (POND_Y0 + POND_Y1 + 1) / 2f
    val frozen = s == Season.WINTER
    wa.alpha = if (frozen) .95f else .8f
    wa.disc(cx, -.07f, cz, 1.55f, 1.5f, 24, if (frozen) 0xCFE6F2 else 0x3D7FB5)
    for (i in 0 until 16) {
        val a = i / 16f * 2f * PI.toFloat()
        val r = 1.5f + hash2(i, 8) * .12f
        val sz = .13f + hash2(i, 2) * .1f
        b.sphere(cx + cos(a) * r, .02f, cz + sin(a) * r * .97f, sz * 1.3f, sz * .7f, sz, 6, 4, mix(STONE, 0xA9A49A, hash2(i, 4)), shade(STONE, .7f))
    }
    if (!frozen && s != Season.AUTUMN) {
        for (i in 0 until 4) {
            val a = i * 1.7f + .4f
            val px = cx + cos(a) * .8f
            val pz = cz + sin(a) * .75f
            b.disc(px, -.035f, pz, .2f, .18f, 9, 0x4E8A3A)
            if (i % 2 == 0) b.sphere(px + .05f, 0f, pz, .06f, .04f, .06f, 6, 3, 0xF4B6CF)
        }
    }
    if (!frozen) {
        for (i in 0 until 7) {
            val a = 3.6f + i * .22f
            val px = cx + cos(a) * 1.35f
            val pz = cz + sin(a) * 1.3f
            b.cyl(px, -.1f, pz, .025f, 0f, .7f + hash2(i, 1) * .3f, 4, if (s == Season.AUTUMN) 0xA48A4A else 0x5E8A3A)
        }
    }
}

private fun pathPebbles(b: MeshBuilder, map: FarmMap, s: Season) {
    for (y in 0 until MAP_H) for (x in 0 until MAP_W) {
        if (map.terrain(x, y) != Terrain.PATH) continue
        for (i in 0..1) {
            val r = hash2(x * 31 + i, y * 17)
            if (r < .45f) continue
            val px = x + .15f + hash2(x, y * 3 + i) * .7f
            val pz = y + .15f + hash2(x * 7 + i, y) * .7f
            b.sphere(px, .0f, pz, .06f, .03f, .05f, 5, 2, if (s == Season.WINTER) 0xBFB8AE else 0xA08A6A)
        }
    }
}

// ---------------------------------------------------------------- ladang

fun buildPlots(g: GameState): MeshBuilder {
    val b = MeshBuilder(1 shl 14)
    for ((idx, p) in g.plots) {
        if (!p.tilled && p.crop == null) continue
        val tx = idx % MAP_W
        val ty = idx / MAP_W
        val soil = if (p.watered) 0x4A2F1E else 0x8A5F3A
        val ridge = if (p.watered) 0x3E2718 else 0x7A5232
        b.box(tx + .05f, -.02f, ty + .05f, tx + .95f, .06f, ty + .95f, soil)
        for (k in 0..2) {
            val z = ty + .22f + k * .28f
            b.box(tx + .1f, .06f, z - .06f, tx + .9f, .1f, z + .06f, ridge, shade(soil, 1.08f))
        }
        val crop = p.crop ?: continue
        crop(b, crop, p, tx + .5f, ty + .5f, hash2(tx, ty))
    }
    // Batu tambang ikut mesh dinamis karena hilang saat dipecah dan muncul lagi setiap pagi.
    for ((idx, ore) in g.rocks) {
        val tx = idx % MAP_W
        val ty = idx / MAP_W
        oreRock(b, tx + .5f, ty + .5f, ore.rgb, hash2(tx * 5, ty * 3))
    }
    for ((idx, item) in g.forage) {
        val tx = idx % MAP_W
        val ty = idx / MAP_W
        forageItem(b, item, tx + .5f, ty + .5f, hash2(tx * 11, ty * 7))
    }
    return b
}

/** Hasil hutan di tanah. Dibuat agak besar dan berwarna mencolok supaya mudah ditemukan. */
private fun forageItem(b: MeshBuilder, item: Item, cx: Float, cz: Float, seed: Float) {
    val c = item.rgb
    val rot = seed * 360f
    // Serasah daun di bawahnya
    b.disc(cx, .015f, cz, .3f, .26f, 10, 0x6E5A36)
    when (item) {
        Item.FERN -> for (i in 0 until 6) leaf(b, cx, .04f, cz, rot + i * 60f, 30f, .36f, c)
        Item.BAMBOO -> for (k in 0..1) {
            val ox = if (k == 0) -.08f else .1f
            b.cyl(cx + ox, 0f, cz + ox * .5f, .08f - k * .015f, 0f, .38f - k * .1f, 7, c, cTop = shade(c, 1.2f))
            b.cyl(cx + ox, 0f, cz + ox * .5f, .085f - k * .015f, .06f, .08f, 7, 0x7A6A3A, cap = false)
        }
        Item.BERRY -> {
            b.sphere(cx, .14f, cz, .22f, .15f, .22f, 8, 4, shade(LEAF, 1.05f), shade(LEAF, .65f))
            for (i in 0 until 7) {
                val a = i * .9f + seed * 6f
                b.sphere(cx + cos(a) * .17f, .18f + sin(i * 2.3f) * .04f, cz + sin(a) * .17f, .045f, .045f, .045f, 5, 3, c)
            }
        }
        Item.TELANG -> {
            for (i in 0 until 4) leaf(b, cx, .05f, cz, rot + i * 90f, 20f, .22f)
            for (i in 0 until 5) {
                val a = i * 1.26f + seed * 4f
                val fx = cx + cos(a) * .12f
                val fz = cz + sin(a) * .12f
                b.cyl(fx, 0f, fz, .01f, .01f, .2f, 3, LEAF_DARK, cap = false)
                b.sphere(fx, .22f, fz, .06f, .035f, .06f, 6, 3, c, shade(c, .7f))
            }
        }
        Item.MUSHROOM -> for (i in 0 until 3) {
            val a = i * 2.1f + seed * 5f
            val fx = cx + cos(a) * .1f
            val fz = cz + sin(a) * .1f
            val h = .1f + i * .04f
            b.cyl(fx, 0f, fz, .03f, .025f, h, 6, 0xEDE2CC)
            b.sphere(fx, h, fz, .1f - i * .015f, .05f, .1f - i * .015f, 8, 3, shade(c, 1.15f), shade(c, .7f))
        }
        Item.KEMIRI -> for (i in 0 until 6) {
            val a = i * 1.05f + seed * 3f
            val r = .05f + (i % 3) * .05f
            b.sphere(cx + cos(a) * r, .04f, cz + sin(a) * r, .055f, .045f, .05f, 6, 3, c, shade(c, .75f))
        }
        Item.GINGER, Item.KUNYIT -> {
            for (i in 0 until 4) leaf(b, cx, .2f, cz, rot + i * 90f, 50f, .28f)
            b.cyl(cx, 0f, cz, .02f, .015f, .22f, 4, LEAF_DARK)
            for (i in 0 until 4) {
                val a = i * 1.6f + seed * 2f
                b.sphere(cx + cos(a) * .1f, .04f, cz + sin(a) * .08f, .08f, .045f, .05f, 6, 3, c, shade(c, .7f))
            }
        }
        else -> b.sphere(cx, .1f, cz, .12f, .1f, .12f, 8, 4, c)
    }
}

// ---------------------------------------------------------------- wilayah selatan

private fun river(b: MeshBuilder, wa: MeshBuilder, s: Season) {
    val z0 = RIVER_Y0.toFloat()
    val z1 = RIVER_Y1 + 1f
    val saved = wa.upHint
    wa.upHint = true
    wa.alpha = .82f
    val col = if (s == Season.WINTER) 0x55829E else 0x3A86B8
    var x = -14f
    while (x < MAP_W + 14f) {
        wa.quad(x, -.08f, z0, x + 2f, -.08f, z0, x + 2f, -.08f, z1, x, -.08f, z1, col)
        x += 2f
    }
    wa.upHint = saved
    // Batu kali di kedua tepi dan beberapa di tengah arus.
    for (i in 0 until 70) {
        val bx = i * .8f + hash2(i, 31) * .6f
        if (kotlin.math.abs(bx - (TRAIL_X + .5f)) < 1.2f) continue
        val bank = if (i % 2 == 0) z0 + .05f + hash2(i, 5) * .15f else z1 - .05f - hash2(i, 6) * .15f
        val sz = .1f + hash2(i, 7) * .12f
        b.sphere(bx, -.02f, bank, sz * 1.3f, sz * .6f, sz, 6, 3, mix(STONE, 0x9A948A, hash2(i, 8)), shade(STONE, .7f))
        if (i % 9 == 0) b.sphere(bx, -.08f, (z0 + z1) / 2 + (hash2(i, 9) - .5f), .2f, .1f, .16f, 6, 3, 0x7E786E, 0x5E5A52)
    }
    if (s != Season.WINTER) {
        for (i in 0 until 18) {
            val rx = 2f + i * 3f + hash2(i, 12) * 2f
            if (kotlin.math.abs(rx - (TRAIL_X + .5f)) < 1.5f) continue
            val rz = if (i % 2 == 0) z0 + .1f else z1 - .1f
            for (k in 0 until 4) {
                b.cyl(rx + k * .08f, -.1f, rz + (hash2(i, k) - .5f) * .2f, .02f, 0f, .55f + hash2(k, i) * .3f, 4,
                    if (s == Season.AUTUMN) 0xA48A4A else 0x5E8A3A)
            }
        }
    }
}

/** Jembatan kayu berpagar di atas sungai, di ujung jalan hutan. */
private fun bridge(b: MeshBuilder, sh: MeshBuilder, s: Season) {
    val x0 = TRAIL_X - .1f; val x1 = TRAIL_X + 1.1f
    val z0 = RIVER_Y0 - .4f; val z1 = RIVER_Y1 + 1.4f
    sh.disc(TRAIL_X + .5f, -.06f, (z0 + z1) / 2, .9f, (z1 - z0) / 2, 14, 0)
    val plank = 0x9A6A3C
    val top = if (s == Season.WINTER) SNOW else shade(plank, 1.1f)
    // Gelagar bawah dan tiang di dalam air
    for (gx in floatArrayOf(x0 + .05f, x1 - .15f)) b.box(gx, -.12f, z0, gx + .1f, 0f, z1, WOOD_DARK)
    for (pz in floatArrayOf(RIVER_Y0 + .2f, (RIVER_Y0 + RIVER_Y1 + 1) / 2f, RIVER_Y1 + .8f)) {
        for (px in floatArrayOf(x0 + .05f, x1 - .15f)) b.box(px, -.5f, pz - .05f, px + .1f, 0f, pz + .05f, WOOD_DARK)
    }
    // Papan lantai melintang
    var z = z0
    var k = 0
    while (z < z1 - .01f) {
        val ze = (z + .24f).coerceAtMost(z1)
        b.box(x0, 0f, z + .01f, x1, .04f, ze - .01f, shade(plank, .92f + hash2(k, 3) * .16f), top)
        z = ze; k++
    }
    // Pagar di kedua sisi
    for (rx in floatArrayOf(x0, x1 - .07f)) {
        var pz = z0 + .05f
        while (pz <= z1) {
            b.box(rx, 0f, pz - .035f, rx + .07f, .72f, pz + .035f, WOOD_DARK, if (s == Season.WINTER) SNOW else shade(WOOD_DARK, 1.2f))
            pz += 1.05f
        }
        b.box(rx - .01f, .64f, z0, rx + .08f, .72f, z1, WOOD, top)
        b.box(rx, .34f, z0, rx + .07f, .4f, z1, shade(WOOD, .9f))
    }
}

private fun lake(b: MeshBuilder, wa: MeshBuilder, s: Season) {
    val frozen = s == Season.WINTER
    wa.alpha = if (frozen) .95f else .8f
    wa.disc(LAKE_CX, -.07f, LAKE_CZ, LAKE_RX + .1f, LAKE_RZ + .1f, 36, if (frozen) 0xCFE6F2 else 0x2F78A8)
    val pierX = PIER_X + .5f
    for (i in 0 until 34) {
        val a = i / 34f * 2f * PI.toFloat()
        val r = 1f + hash2(i, 18) * .05f
        val px = LAKE_CX + cos(a) * LAKE_RX * r
        val pz = LAKE_CZ + sin(a) * LAKE_RZ * r
        if (kotlin.math.abs(px - pierX) < .8f && pz < LAKE_CZ) continue
        val sz = .13f + hash2(i, 12) * .12f
        b.sphere(px, .02f, pz, sz * 1.3f, sz * .7f, sz, 6, 4, mix(STONE, 0xA9A49A, hash2(i, 14)), shade(STONE, .7f))
    }
    if (!frozen) {
        // Teratai dan bunganya
        if (s != Season.AUTUMN) for (i in 0 until 9) {
            val a = i * 2.3f + .7f
            val rr = .35f + hash2(i, 21) * .5f
            val px = LAKE_CX + cos(a) * LAKE_RX * rr
            val pz = LAKE_CZ + sin(a) * LAKE_RZ * rr
            if (kotlin.math.abs(px - pierX) < .9f) continue
            b.disc(px, -.04f, pz, .26f, .22f, 9, 0x4E8A3A)
            if (i % 3 == 0) b.sphere(px + .06f, -.01f, pz, .07f, .05f, .07f, 6, 3, 0xF4B6CF)
        }
        // Rumpun gelagah di tepi barat daya
        for (i in 0 until 14) {
            val a = 2.2f + i * .12f
            val px = LAKE_CX + cos(a) * (LAKE_RX - .25f)
            val pz = LAKE_CZ + sin(a) * (LAKE_RZ - .2f)
            b.cyl(px, -.1f, pz, .025f, 0f, .75f + hash2(i, 1) * .35f, 4, if (s == Season.AUTUMN) 0xA48A4A else 0x5E8A3A)
        }
    }
    // Perahu dayung yang ditambatkan di samping dermaga
    val bx = PIER_X + 1.45f
    val bz = PIER_Y1 - .2f
    val hull = 0x7A4E2E
    b.push(); b.translate(bx, -.06f, bz)
    b.sphere(0f, 0f, 0f, .36f, .2f, .85f, 10, 4, shade(hull, .85f), hull)
    b.box(-.3f, .08f, -.6f, .3f, .12f, .6f, 0x9A6A3C)
    b.box(-.32f, .1f, -.1f, .32f, .14f, .1f, WOOD_DARK)
    b.pop()
    b.cyl(bx - .2f, .12f, bz - .7f, .008f, .008f, .5f, 3, 0xD9C9A0, cap = false)
}

/** Dermaga sempit dari tepi utara danau. */
private fun pier(b: MeshBuilder, sh: MeshBuilder, s: Season) {
    val x0 = PIER_X + .12f; val x1 = PIER_X + .88f
    val z0 = PIER_Y0 - .35f; val z1 = PIER_Y1 + .95f
    sh.disc(PIER_X + .5f, -.06f, (z0 + z1) / 2, .55f, (z1 - z0) / 2, 12, 0)
    val plank = 0xA07A50
    val top = if (s == Season.WINTER) SNOW else shade(plank, 1.08f)
    for (gx in floatArrayOf(x0 + .04f, x1 - .12f)) b.box(gx, -.12f, z0, gx + .08f, 0f, z1, WOOD_DARK)
    var z = z0
    var k = 0
    while (z < z1 - .01f) {
        val ze = (z + .2f).coerceAtMost(z1)
        b.box(x0, 0f, z + .012f, x1, .035f, ze - .012f, shade(plank, .9f + hash2(k, 9) * .18f), top)
        z = ze; k++
    }
    for (pz in floatArrayOf(PIER_Y0 + .3f, PIER_Y0 + 1.3f, z1 - .08f)) {
        for (px in floatArrayOf(x0 - .02f, x1 - .08f)) {
            b.cyl(px + .05f, -.55f, pz, .06f, .06f, if (pz > z1 - .1f) .9f else .6f, 6, WOOD_DARK, topColor = shade(WOOD_DARK, 1.3f))
        }
    }
    // Ember dan tali di ujung dermaga
    b.cyl(x1 - .18f, .035f, z1 - .35f, .1f, .12f, .2f, 8, 0x8E8A82, topColor = 0x3D7FB5)
}

/** Kolam air panas berbatu dengan pagar bambu di belakangnya. Uapnya digambar di renderer. */
private fun hotSpring(b: MeshBuilder, sh: MeshBuilder, wa: MeshBuilder, s: Season) {
    val cx = (SPRING_X0 + SPRING_X1 + 1) / 2f
    val cz = (SPRING_Y0 + SPRING_Y1 + 1) / 2f
    wa.alpha = .86f
    wa.disc(cx, -.06f, cz, 1.5f, 1.5f, 28, 0x5FC2BC)
    for (i in 0 until 22) {
        val a = i / 22f * 2f * PI.toFloat()
        val r = 1.5f + hash2(i, 41) * .12f
        val sz = .2f + hash2(i, 42) * .12f
        b.sphere(cx + cos(a) * r, .05f, cz + sin(a) * r, sz * 1.2f, sz * .8f, sz, 7, 4, mix(0x7E786E, 0x5E5A52, hash2(i, 43)), 0x4A4640)
    }
    if (s == Season.WINTER) for (i in 0 until 8) {
        val a = i / 8f * 2f * PI.toFloat() + .3f
        b.sphere(cx + cos(a) * 1.65f, .2f, cz + sin(a) * 1.65f, .2f, .07f, .18f, 6, 3, SNOW)
    }
    // Pagar bambu di sisi selatan
    val bz = SPRING_Y1 + 1.15f
    val bamboo = if (s == Season.WINTER) 0xB8B089 else 0xA8A04A
    var x = SPRING_X0 - .4f
    var k = 0
    while (x < SPRING_X1 + 1.4f) {
        val h = 1.3f + hash2(k, 44) * .2f
        b.cyl(x, 0f, bz, .05f, .05f, h, 6, shade(bamboo, .9f + hash2(k, 45) * .2f), topColor = 0xE8E0B0)
        x += .12f; k++
    }
    b.box(SPRING_X0 - .4f, .9f, bz - .07f, SPRING_X1 + 1.4f, .96f, bz + .07f, 0x6E5A2E)
    b.box(SPRING_X0 - .4f, .35f, bz - .07f, SPRING_X1 + 1.4f, .41f, bz + .07f, 0x6E5A2E)
    // Gayung kayu di tepi kolam
    b.cyl(SPRING_X0 - .1f, .05f, SPRING_Y0 + .1f, .09f, .1f, .12f, 8, 0x9A6A3C, topColor = 0x5A3A22)
    sh.disc(cx, .02f, cz, 1.8f, 1.8f, 20, 0)
}

/** Bongkahan batu dengan butir bijih berwarna yang menonjol, jadi isinya bisa ditebak dari jauh. */
private fun oreRock(b: MeshBuilder, cx: Float, cz: Float, ore: Int, seed: Float) {
    val stone = mix(0x8C877D, 0x6E6A62, seed)
    b.sphere(cx, .26f, cz, .42f, .34f, .38f, 9, 5, shade(stone, 1.1f), shade(stone, .6f))
    b.sphere(cx + .2f, .16f, cz + .18f, .22f, .18f, .2f, 7, 4, shade(stone, 1.05f), shade(stone, .6f))
    b.sphere(cx - .22f, .14f, cz - .12f, .18f, .15f, .17f, 7, 4, shade(stone, 1.02f), shade(stone, .6f))
    for (i in 0 until 5) {
        val a = i * 1.26f + seed * 6f
        val e = .35f + hash2(i, (seed * 997).toInt()) * .6f
        val px = cx + cos(a) * cos(e) * .4f
        val pz = cz + sin(a) * cos(e) * .36f
        val py = .26f + sin(e) * .32f
        b.sphere(px, py, pz, .075f, .06f, .075f, 6, 3, shade(ore, 1.1f), shade(ore, .75f))
    }
}

/** Ada petak yang bisa dilalui di sekitar (jarak 2), dipakai untuk menipiskan pohon jauh di hutan selatan. */
private fun nearWalkable(map: FarmMap, x: Int, y: Int): Boolean {
    for (dy in -2..2) for (dx in -2..2) if (map.terrain(x + dx, y + dy).walkable) return true
    return false
}

/** Dinding tebing batu di ujung selatan tambang. */
private fun cliff(b: MeshBuilder, x: Int, y: Int, s: Season) {
    val h = 2.4f + hash2(x, 41) * 1.1f
    val rock = mix(0x7E766A, 0x655E55, hash2(x, y))
    val top = if (s == Season.WINTER) SNOW else mix(rock, 0x6E8A4A, .5f)
    b.box(x - .02f, 0f, y + .1f, x + 1.02f, h, y + 1f, rock, top)
    for (k in 0..2) {
        val oy = .4f + k * .7f + hash2(x * 3, k) * .3f
        val ox = x + .2f + hash2(x, k * 7) * .6f
        b.sphere(ox, oy, y + .12f, .28f, .22f, .14f, 6, 3, shade(rock, 1.08f), shade(rock, .7f))
    }
}

/** Mulut gua tambang dengan kusen kayu di tebing. */
private fun mineEntrance(b: MeshBuilder, tx: Int, ty: Int) {
    val z = ty + .08f
    b.box(tx - .2f, 0f, z, tx + 1.2f, 1.75f, z + .04f, 0x15100C)
    for (px in floatArrayOf(tx - .25f, tx + 1.12f)) b.box(px, 0f, z - .02f, px + .13f, 1.8f, z + .12f, WOOD_DARK)
    b.box(tx - .35f, 1.72f, z - .04f, tx + 1.35f, 1.9f, z + .14f, WOOD_DARK)
    // Rel keluar dari gua
    for (rx in floatArrayOf(tx + .28f, tx + .72f)) b.box(rx - .02f, 0f, ty - 1.2f, rx + .02f, .04f, z, 0x5E646A)
    for (k in 0..3) b.box(tx + .15f, 0f, ty - 1.1f + k * .3f, tx + .85f, .03f, ty - 1.04f + k * .3f, WOOD_DARK)
}

/** Lapak kayu beratap kain tempat Pak Wiryo menimbang hasil tambang (2 petak, menghadap selatan). */
private fun oreStall(b: MeshBuilder, sh: MeshBuilder, tx: Int, ty: Int, s: Season) {
    val x0 = tx + .08f; val x1 = tx + 1.92f
    val zf = ty + .62f; val zb = ty + .05f
    sh.disc(tx + 1f, .02f, ty + .5f, 1.2f, .6f, 16, 0)
    // Meja depan
    b.box(x0, 0f, zf, x1, .72f, ty + .95f, 0x8E6A44, 0xA07A50)
    b.box(x0 - .04f, .72f, zf - .04f, x1 + .04f, .8f, ty + .99f, WOOD_DARK)
    // Tiang dan atap kain bergaris
    for (px in floatArrayOf(x0, x1 - .08f)) for (pz in floatArrayOf(zb, ty + .9f)) {
        b.box(px, 0f, pz, px + .08f, 2f, pz + .08f, WOOD_DARK)
    }
    val n = 8
    b.setCenter(tx + 1f, 1.2f, ty + .5f)
    for (i in 0 until n) {
        val a = x0 - .1f + (x1 - x0 + .2f) * i / n
        val c = x0 - .1f + (x1 - x0 + .2f) * (i + 1) / n
        val col = if (s == Season.WINTER) SNOW else if (i % 2 == 0) 0x3E6E9E else 0xF2EEE6
        b.quad(a, 2.15f, zb - .1f, c, 2.15f, zb - .1f, c, 1.85f, ty + 1.15f, a, 1.85f, ty + 1.15f, col)
    }
    b.clearCenter()
    // Timbangan dan contoh bijih di atas meja
    b.box(tx + 1.3f, .8f, ty + .72f, tx + 1.36f, 1.12f, ty + .78f, 0x5E646A)
    b.box(tx + 1.1f, 1.1f, ty + .73f, tx + 1.56f, 1.13f, ty + .77f, 0x5E646A)
    b.cyl(tx + 1.13f, .98f, ty + .75f, .09f, .09f, .03f, 8, 0xC9A24A)
    b.cyl(tx + 1.53f, .98f, ty + .75f, .09f, .09f, .03f, 8, 0xC9A24A)
    val samples = intArrayOf(0x2B2A2E, 0xD9803A, 0x7D8A9C, 0xF2C230, 0xB3264F)
    for ((i, c) in samples.withIndex()) b.sphere(tx + .3f + i * .16f, .86f, ty + .8f, .06f, .05f, .06f, 6, 3, c)
    // Papan nama
    b.box(tx + .55f, 1.6f, ty + .93f, tx + 1.45f, 1.84f, ty + .98f, 0x6B4A2E)
    b.box(tx + .65f, 1.69f, ty + .98f, tx + 1.35f, 1.74f, ty + 1f, 0xF2E6C8)
}

private const val LEAF = 0x4E9E3A
private const val LEAF_DARK = 0x3A7D2C

private fun leaf(b: MeshBuilder, x: Float, y: Float, z: Float, yaw: Float, tilt: Float, len: Float, c: Int = LEAF) {
    b.push()
    b.translate(x, y, z)
    b.rotY(yaw)
    b.rotZ(tilt)
    b.sphere(len * .5f, 0f, 0f, len * .5f, .018f, len * .2f, 6, 3, shade(c, 1.1f), shade(c, .75f))
    b.pop()
}

private fun crop(b: MeshBuilder, c: CropType, p: Plot, cx: Float, cz: Float, seed: Float) {
    val y = .09f
    val rot = seed * 360f
    if (p.dead) {
        val brown = 0x6E5235
        for (k in 0..2) {
            b.push(); b.translate(cx, y, cz); b.rotY(rot + k * 120f); b.rotZ(25f)
            b.cyl(0f, 0f, 0f, .02f, .01f, .3f, 4, brown)
            b.pop()
        }
        return
    }
    val prog = p.age.toFloat() / c.growDays
    val mature = p.ready || (c.regrowDays > 0 && p.age >= c.growDays - c.regrowDays)
    if (!mature && prog < .34f) {
        b.cyl(cx, y, cz, .012f, .01f, .07f, 4, LEAF_DARK)
        leaf(b, cx, y + .07f, cz, rot, 25f, .11f)
        leaf(b, cx, y + .07f, cz, rot + 180f, 25f, .11f)
        return
    }
    if (!mature) {
        val tall = if (c == CropType.CORN) 2.2f else 1f
        val h = (.12f + .3f * prog) * tall
        b.cyl(cx, y, cz, .02f, .014f, h, 4, LEAF_DARK)
        val n = 3 + (prog * 4).toInt()
        for (i in 0 until n) {
            leaf(b, cx, y + h * (.3f + .7f * i / n), cz, rot + i * 137f, 30f, .14f + .1f * prog)
        }
        return
    }
    when (c) {
        CropType.TURNIP -> {
            for (i in 0 until 5) leaf(b, cx, y + .17f, cz, rot + i * 72f, 55f, .3f)
            b.sphere(cx, y + .08f, cz, .14f, .13f, .14f, 10, 6, if (p.ready) 0xB27AB0 else 0xDCCFD8, 0xF4F0EA)
        }
        CropType.POTATO -> {
            for (k in 0..2) {
                val a = rot + k * 120f
                val ox = cos(Math.toRadians(a.toDouble())).toFloat() * .12f
                val oz = sin(Math.toRadians(a.toDouble())).toFloat() * .12f
                b.sphere(cx + ox, y + .2f, cz + oz, .17f, .14f, .17f, 8, 5, shade(LEAF, 1.08f), shade(LEAF, .65f))
            }
            if (p.ready) {
                b.sphere(cx + .2f, y + .02f, cz + .12f, .08f, .06f, .07f, 6, 3, 0xB98A52)
                b.sphere(cx - .18f, y + .02f, cz - .15f, .07f, .05f, .06f, 6, 3, 0xA97A42)
                for (i in 0..2) b.sphere(cx + (i - 1) * .1f, y + .36f, cz, .035f, .03f, .035f, 5, 3, 0xFFFFFF)
            }
        }
        CropType.TOMATO -> {
            b.box(cx - .02f, 0f, cz - .02f, cx + .02f, .95f, cz + .02f, WOOD)
            b.sphere(cx, y + .28f, cz, .2f, .18f, .2f, 8, 5, shade(LEAF, 1.05f), shade(LEAF, .62f))
            b.sphere(cx + .04f, y + .52f, cz, .16f, .15f, .16f, 8, 5, shade(LEAF, 1.08f), shade(LEAF, .65f))
            b.sphere(cx - .02f, y + .72f, cz + .02f, .11f, .1f, .11f, 8, 4, shade(LEAF, 1.1f), shade(LEAF, .7f))
            if (p.ready) {
                val spots = listOf(.17f to .25f, -.16f to .35f, .1f to .52f, -.12f to .6f, .02f to .4f)
                for ((i, sp) in spots.withIndex()) {
                    val a = rot + i * 75f
                    val r = Math.toRadians(a.toDouble())
                    b.sphere(
                        cx + cos(r).toFloat() * .18f, y + sp.second, cz + sin(r).toFloat() * .18f,
                        .07f, .065f, .07f, 7, 4, 0xE0392B, 0xA8261C
                    )
                }
            }
        }
        CropType.CORN -> {
            b.cyl(cx, y, cz, .04f, .025f, 1.3f, 5, LEAF_DARK, cTop = LEAF)
            for (i in 0 until 6) leaf(b, cx, y + .25f + i * .16f, cz, rot + i * 150f, 20f - i * 4f, .42f)
            b.cyl(cx, y + 1.3f, cz, .05f, 0f, .2f, 4, 0xD9C27A)
            if (p.ready) {
                for (k in 0..1) {
                    b.push()
                    b.translate(cx, y + .62f + k * .2f, cz)
                    b.rotY(rot + k * 180f)
                    b.rotZ(-22f)
                    b.translate(.05f, 0f, 0f)
                    b.cyl(0f, 0f, 0f, .05f, .035f, .24f, 6, 0xF2C933, cTop = 0xF6DA63)
                    b.cyl(0f, -.02f, 0f, .056f, .03f, .14f, 6, 0x6AAE42, cap = false)
                    b.pop()
                }
            }
        }
        CropType.SWEET_POTATO -> {
            for (i in 0 until 7) leaf(b, cx, y + .06f, cz, rot + i * 51f, 12f, .32f, if (i % 2 == 0) LEAF else 0x5A9E46)
            if (p.ready) {
                b.sphere(cx + .1f, y + .04f, cz, .12f, .07f, .08f, 7, 4, 0x9C4F8F)
                b.sphere(cx - .12f, y + .03f, cz + .08f, .1f, .06f, .07f, 7, 4, 0x8C3F7F)
            }
        }
        CropType.PUMPKIN -> {
            for (i in 0 until 4) leaf(b, cx, y + .05f, cz, rot + i * 90f + 45f, 8f, .4f)
            if (p.ready) {
                val o = 0xE8822A
                for (k in 0 until 6) {
                    val a = k / 6f * 2f * PI.toFloat()
                    b.sphere(cx + cos(a) * .11f, y + .18f, cz + sin(a) * .11f, .16f, .18f, .16f, 8, 5, shade(o, 1.08f), shade(o, .75f))
                }
                b.cyl(cx, y + .33f, cz, .035f, .025f, .1f, 5, 0x6E7A3A)
            } else {
                b.sphere(cx, y + .1f, cz, .12f, .1f, .12f, 8, 4, 0x8DBA4A)
            }
        }
    }
}

// ---------------------------------------------------------------- langit

fun buildSkyDome(): MeshBuilder = MeshBuilder(1 shl 13).apply { sphere(0f, 0f, 0f, 1f, 1f, 1f, 18, 10, 0xFFFFFF) }

fun buildClouds(): MeshBuilder {
    val b = MeshBuilder(1 shl 14)
    val cx = MAP_W / 2f
    val cz = MAP_H / 2f
    for (i in 0 until 14) {
        val a = i / 14f * 2f * PI.toFloat() + hash2(i, 1)
        val d = 55f + hash2(i, 2) * 60f
        val x = cx + cos(a) * d
        val z = cz + sin(a) * d
        val y = 34f + hash2(i, 3) * 14f
        val s = 3f + hash2(i, 4) * 4f
        for (k in 0 until 5) {
            val ox = (k - 2) * s * .7f + (hash2(i, k) - .5f) * s
            val oz = (hash2(k, i) - .5f) * s
            val r = s * (.6f + hash2(i * 3, k) * .6f) * (1f - kotlin.math.abs(k - 2) * .15f)
            b.sphere(x + ox, y, z + oz, r, r * .45f, r * .8f, 8, 4, 0xFFFFFF, 0xD3DAE4)
        }
    }
    return b
}
