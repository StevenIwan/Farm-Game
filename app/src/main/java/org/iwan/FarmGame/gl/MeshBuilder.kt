package org.iwan.FarmGame.gl

import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Format vertex: posisi(3) normal(3) warna RGBA(4). */
const val STRIDE = 10

/**
 * Pembuat mesh low-poly dengan matriks transformasi bertumpuk.
 * Normal datar dihitung dari segitiga lalu diarahkan keluar dari pusat primitif.
 */
class MeshBuilder(initialFloats: Int = 1 shl 14) {
    var data = FloatArray(initialFloats)
        private set
    var size = 0
        private set
    val vertexCount: Int get() = size / STRIDE

    private val m = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
    private val stack = ArrayDeque<FloatArray>()
    private val tin = FloatArray(4)
    private val tout = FloatArray(4)
    private val p = FloatArray(9)
    private val center = FloatArray(3)
    private var hasCenter = false
    var upHint = false
    var alpha = 1f

    fun push() { stack.addLast(m.copyOf()) }
    fun pop() { stack.removeLast().copyInto(m) }
    fun translate(x: Float, y: Float, z: Float) = Matrix.translateM(m, 0, x, y, z)
    fun rotY(deg: Float) = Matrix.rotateM(m, 0, deg, 0f, 1f, 0f)
    fun rotX(deg: Float) = Matrix.rotateM(m, 0, deg, 1f, 0f, 0f)
    fun rotZ(deg: Float) = Matrix.rotateM(m, 0, deg, 0f, 0f, 1f)
    fun scale(x: Float, y: Float, z: Float) = Matrix.scaleM(m, 0, x, y, z)

    private fun ensure(n: Int) {
        if (size + n > data.size) data = data.copyOf(max(data.size * 2, size + n))
    }

    private fun xf(x: Float, y: Float, z: Float, out: FloatArray, o: Int) {
        tin[0] = x; tin[1] = y; tin[2] = z; tin[3] = 1f
        Matrix.multiplyMV(tout, 0, m, 0, tin, 0)
        out[o] = tout[0]; out[o + 1] = tout[1]; out[o + 2] = tout[2]
    }

    private fun put(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float, c: Int) {
        ensure(STRIDE)
        val d = data
        var i = size
        d[i++] = px; d[i++] = py; d[i++] = pz
        d[i++] = nx; d[i++] = ny; d[i++] = nz
        d[i++] = ((c shr 16) and 255) / 255f
        d[i++] = ((c shr 8) and 255) / 255f
        d[i++] = (c and 255) / 255f
        d[i++] = alpha
        size = i
    }

    fun setCenter(x: Float, y: Float, z: Float) {
        xf(x, y, z, center, 0)
        hasCenter = true
    }

    fun clearCenter() { hasCenter = false }

    fun tri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        ca: Int, cb: Int = ca, cc: Int = ca
    ) {
        xf(ax, ay, az, p, 0); xf(bx, by, bz, p, 3); xf(cx, cy, cz, p, 6)
        val ux = p[3] - p[0]; val uy = p[4] - p[1]; val uz = p[5] - p[2]
        val vx = p[6] - p[0]; val vy = p[7] - p[1]; val vz = p[8] - p[2]
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len < 1e-9f) return
        nx /= len; ny /= len; nz /= len
        if (hasCenter) {
            val mx = (p[0] + p[3] + p[6]) / 3f - center[0]
            val my = (p[1] + p[4] + p[7]) / 3f - center[1]
            val mz = (p[2] + p[5] + p[8]) / 3f - center[2]
            if (nx * mx + ny * my + nz * mz < 0f) { nx = -nx; ny = -ny; nz = -nz }
        } else if (upHint && ny < 0f) {
            nx = -nx; ny = -ny; nz = -nz
        }
        put(p[0], p[1], p[2], nx, ny, nz, ca)
        put(p[3], p[4], p[5], nx, ny, nz, cb)
        put(p[6], p[7], p[8], nx, ny, nz, cc)
    }

    fun quad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        ca: Int, cb: Int = ca, cc: Int = ca, cd: Int = ca
    ) {
        tri(ax, ay, az, bx, by, bz, cx, cy, cz, ca, cb, cc)
        tri(ax, ay, az, cx, cy, cz, dx, dy, dz, ca, cc, cd)
    }

    fun box(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, c: Int, top: Int = c) {
        setCenter((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2)
        val side = shade(c, 0.92f)
        quad(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, top)
        quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, shade(c, 0.7f))
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, c)
        quad(x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, c)
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, side)
        quad(x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, side)
        clearCenter()
    }

    /** Silinder atau kerucut (r1 = 0) tegak dari y0 setinggi h. */
    fun cyl(
        cx: Float, y0: Float, cz: Float, r0: Float, r1: Float, h: Float, seg: Int,
        c: Int, topColor: Int = c, cap: Boolean = true, cTop: Int = c
    ) {
        setCenter(cx, y0 + h * 0.4f, cz)
        val y1 = y0 + h
        for (i in 0 until seg) {
            val a0 = (i.toFloat() / seg * 2 * PI).toFloat()
            val a1 = ((i + 1).toFloat() / seg * 2 * PI).toFloat()
            val c0 = cos(a0); val s0 = sin(a0); val c1 = cos(a1); val s1 = sin(a1)
            if (r1 <= 0f) {
                tri(cx + c0 * r0, y0, cz + s0 * r0, cx + c1 * r0, y0, cz + s1 * r0, cx, y1, cz, c, c, cTop)
            } else {
                quad(
                    cx + c0 * r0, y0, cz + s0 * r0, cx + c1 * r0, y0, cz + s1 * r0,
                    cx + c1 * r1, y1, cz + s1 * r1, cx + c0 * r1, y1, cz + s0 * r1,
                    c, c, cTop, cTop
                )
                if (cap) tri(cx + c0 * r1, y1, cz + s0 * r1, cx + c1 * r1, y1, cz + s1 * r1, cx, y1, cz, topColor)
            }
        }
        clearCenter()
    }

    /** Elipsoid dengan normal halus. */
    fun sphere(
        cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float,
        seg: Int, rings: Int, c: Int, bottom: Int = c
    ) {
        val n = FloatArray(3)
        fun vert(ring: Int, s: Int) {
            val th = (ring.toFloat() / rings * PI).toFloat()
            val ph = (s.toFloat() / seg * 2 * PI).toFloat()
            val ux = sin(th) * cos(ph); val uy = cos(th); val uz = sin(th) * sin(ph)
            xf(cx + ux * rx, cy + uy * ry, cz + uz * rz, p, 0)
            // Normal elipsoid lalu ditransformasi sebagai arah.
            tin[0] = ux / rx; tin[1] = uy / ry; tin[2] = uz / rz; tin[3] = 0f
            Matrix.multiplyMV(tout, 0, m, 0, tin, 0)
            val l = sqrt(tout[0] * tout[0] + tout[1] * tout[1] + tout[2] * tout[2]).coerceAtLeast(1e-6f)
            n[0] = tout[0] / l; n[1] = tout[1] / l; n[2] = tout[2] / l
            val t = ring.toFloat() / rings
            put(p[0], p[1], p[2], n[0], n[1], n[2], mix(c, bottom, t))
        }
        for (r in 0 until rings) for (s in 0 until seg) {
            vert(r, s); vert(r + 1, s); vert(r + 1, s + 1)
            vert(r, s); vert(r + 1, s + 1); vert(r, s + 1)
        }
    }

    /** Cincin datar menghadap atas (bibir kolam, riak air). */
    fun ring(cx: Float, y: Float, cz: Float, rIn: Float, rOut: Float, seg: Int, c: Int) {
        val saved = upHint
        upHint = true
        for (i in 0 until seg) {
            val a0 = (i.toFloat() / seg * 2 * PI).toFloat()
            val a1 = ((i + 1).toFloat() / seg * 2 * PI).toFloat()
            val c0 = cos(a0); val s0 = sin(a0); val c1 = cos(a1); val s1 = sin(a1)
            quad(
                cx + c0 * rIn, y, cz + s0 * rIn, cx + c0 * rOut, y, cz + s0 * rOut,
                cx + c1 * rOut, y, cz + s1 * rOut, cx + c1 * rIn, y, cz + s1 * rIn, c
            )
        }
        upHint = saved
    }

    /** Cakram datar menghadap atas (bayangan, daun teratai). */
    fun disc(cx: Float, y: Float, cz: Float, rx: Float, rz: Float, seg: Int, c: Int) {
        val saved = upHint
        upHint = true
        for (i in 0 until seg) {
            val a0 = (i.toFloat() / seg * 2 * PI).toFloat()
            val a1 = ((i + 1).toFloat() / seg * 2 * PI).toFloat()
            tri(cx, y, cz, cx + cos(a0) * rx, y, cz + sin(a0) * rz, cx + cos(a1) * rx, y, cz + sin(a1) * rz, c)
        }
        upHint = saved
    }
}

// ---------------------------------------------------------------- warna & noise

fun mix(a: Int, b: Int, t: Float): Int {
    val tt = t.coerceIn(0f, 1f)
    val r = ((a shr 16) and 255) + (((b shr 16) and 255) - ((a shr 16) and 255)) * tt
    val g = ((a shr 8) and 255) + (((b shr 8) and 255) - ((a shr 8) and 255)) * tt
    val bl = (a and 255) + ((b and 255) - (a and 255)) * tt
    return (r.toInt() shl 16) or (g.toInt() shl 8) or bl.toInt()
}

fun shade(c: Int, f: Float): Int {
    val r = (((c shr 16) and 255) * f).toInt().coerceIn(0, 255)
    val g = (((c shr 8) and 255) * f).toInt().coerceIn(0, 255)
    val b = ((c and 255) * f).toInt().coerceIn(0, 255)
    return (r shl 16) or (g shl 8) or b
}

fun hash2(x: Int, y: Int): Float {
    var h = x * 374761393 + y * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFFFF) / 16777215f
}

fun valueNoise(x: Float, y: Float): Float {
    val xi = floor(x).toInt()
    val yi = floor(y).toInt()
    val fx = x - xi
    val fy = y - yi
    val sx = fx * fx * (3 - 2 * fx)
    val sy = fy * fy * (3 - 2 * fy)
    val a = hash2(xi, yi)
    val b = hash2(xi + 1, yi)
    val c = hash2(xi, yi + 1)
    val d = hash2(xi + 1, yi + 1)
    return (a + (b - a) * sx) + ((c + (d - c) * sx) - (a + (b - a) * sx)) * sy
}

fun fbm(x: Float, y: Float): Float =
    valueNoise(x * 0.07f, y * 0.07f) * 0.6f +
        valueNoise(x * 0.19f + 11f, y * 0.19f) * 0.3f +
        valueNoise(x * 0.5f, y * 0.5f + 7f) * 0.1f
