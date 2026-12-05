package org.iwan.FarmGame.audio

import org.iwan.FarmGame.game.Sfx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

private const val SR = 44100
private const val TWO_PI = 2.0 * PI
private const val MAX_HARM = 48

// Keluaran saringan
private const val LOW = 0
private const val BAND = 1
private const val HIGH = 2

private val PURE = floatArrayOf(1f)

/**
 * Semua efek suara dibuat dari rumus, seperti grafik game ini, jadi tidak ada file audio
 * yang perlu dibawa. Hasilnya PCM mono -1..1 pada [RATE] Hz. Setiap bunyi memakai benih
 * acak sendiri, sehingga hasilnya selalu sama.
 */
internal object Synth {
    const val RATE = SR

    fun render(s: Sfx): FloatArray = when (s) {
        Sfx.CLICK -> click()
        Sfx.DENY -> deny()
        Sfx.COIN -> coin()
        Sfx.STEP_SOFT -> stepSoft()
        Sfx.STEP_HARD -> stepHard()
        Sfx.HOE -> hoe()
        Sfx.WATER -> water()
        Sfx.FILL -> fill()
        Sfx.SPLASH -> splash()
        Sfx.PLANT -> plant()
        Sfx.HARVEST -> harvest()
        Sfx.CLEAR -> clear()
        Sfx.SHIP -> ship()
        Sfx.KNOCK -> knock()
        Sfx.BELL -> shopBell()
        Sfx.TALK -> talk()
        Sfx.MOO -> moo()
        Sfx.NEIGH -> neigh()
        Sfx.BARK -> bark()
        Sfx.EAT -> eat()
        Sfx.MILK -> milk()
        Sfx.SLEEP -> sleep()
        Sfx.MORNING -> morning()
        Sfx.FAINT -> faint()
    }

    /** Hujan 3 detik yang bisa diputar berulang tanpa sambungan terdengar. */
    fun rain(): FloatArray {
        val n = 3 * SR
        val rnd = Random(99)
        val white = FloatArray(n) { rnd.nextFloat() * 2f - 1f }
        val out = FloatArray(n)
        // Desis: derau yang sama disaring dua putaran, jadi ujung loop menyambung ke awalnya.
        val lo = Svf()
        val hi = Svf()
        for (pass in 0..1) {
            for (i in 0 until n) {
                val y = hi.run(lo.run(white[i], 5000f, .6f, LOW), 450f, .6f, HIGH)
                if (pass == 1) out[i] = y * (.85f + .15f * sin(TWO_PI * 2 * i / n).toFloat())
            }
        }
        // Tetesan: "tik" pendek yang posisinya dibungkus ke awal loop.
        repeat(260) {
            val at = rnd.nextInt(n)
            val f = 2000f + rnd.nextFloat() * 4000f
            val amp = .08f + rnd.nextFloat() * .22f
            val tau = .002f + rnd.nextFloat() * .004f
            var ph = 0.0
            for (j in 0 until (tau * 6f * SR).toInt()) {
                val t = j.toFloat() / SR
                ph += TWO_PI * f * (1f + .3f * t / tau) / SR
                out[(at + j) % n] += amp * exp(-t / tau) * sin(ph).toFloat()
            }
        }
        return level(out, .07f, trim = false)
    }
}

// ---------------------------------------------------------------- antarmuka

private fun click() = Buf(.1f, 1).run {
    tone(0f, .07f, 500f, 1150f, att = .002f, tau = .018f, harm = floatArrayOf(1f, .12f))
    finish(.09f)
}

private fun deny() = Buf(.4f, 2).run {
    val warm = floatArrayOf(1f, .35f, .12f)
    tone(0f, .1f, 330f, 315f, att = .006f, tau = .08f, harm = warm)
    tone(.12f, .2f, 247f, 233f, att = .006f, tau = .1f, harm = warm)
    finish(.11f)
}

private fun coin() = Buf(1.3f, 3).run {
    chime(0f, 988f, .7f, .05f, bright = .8f)
    chime(.075f, 1319f, 1f, .17f, bright = .8f)
    finish(.12f)
}

// ---------------------------------------------------------------- langkah

private fun stepSoft() = Buf(.15f, 4).run {
    noise(0f, .1f, 1000f, q = .6f, amp = .8f, att = .006f, tau = .022f)
    crackle(0f, .07f, 900f, 2800f, amp = .3f, att = .004f, tau = .018f)
    tone(0f, .07f, 100f, 60f, amp = .5f, att = .003f, tau = .02f)
    finish(.045f)
}

private fun stepHard() = Buf(.12f, 5).run {
    crackle(0f, .06f, 2200f, 2300f, q = .9f, amp = .8f, att = .001f, tau = .014f)
    noise(0f, .05f, 1500f, q = .8f, amp = .4f, att = .001f, tau = .012f)
    tone(0f, .05f, 140f, 85f, amp = .55f, att = .002f, tau = .014f)
    finish(.05f)
}

// ---------------------------------------------------------------- ladang

private fun hoe() = Buf(.5f, 6).run {
    tone(0f, .2f, 150f, 55f, att = .002f, tau = .05f)                                // hentakan
    noise(0f, .25f, 1000f, q = .8f, amp = .8f, att = .002f, tau = .055f, f1 = 450f)  // tanah terbelah
    crackle(.005f, .3f, 650f, 2400f, q = 1.1f, amp = .45f, att = .004f, tau = .08f)  // butir tanah
    finish(.17f)
}

private fun water() = Buf(1f, 7).run {
    noise(0f, .75f, 3000f, q = .55f, amp = .45f, att = .07f, rel = .25f)  // pancuran
    noise(0f, .7f, 650f, q = .7f, amp = .18f, att = .05f, rel = .25f)     // percikan rendah
    repeat(40) {
        bubble(rand(.02f, .6f), rand(1100f, 3000f), rand(.12f, .35f), rand(.004f, .01f), rise = .35f)
    }
    finish(.12f)
}

private fun fill() = Buf(1.3f, 8).run {
    noise(0f, .3f, 1400f, q = .7f, amp = .7f, att = .003f, tau = .06f)   // penyiram dicelup
    noise(.05f, .95f, 900f, q = .6f, amp = .12f, att = .1f, rel = .3f)   // air mengalir masuk
    for (i in 0 until 10) {                                              // "glug" makin tinggi saat penuh
        val at = .1f + i * .075f + rand(-.012f, .012f)
        bubble(at, 330f + i * 45f + rand(-20f, 20f), rand(.6f, 1f), rand(.02f, .032f), rise = .5f)
    }
    finish(.15f)
}

private fun splash() = Buf(.6f, 9).run {
    noise(0f, .35f, 1700f, q = .6f, amp = .8f, att = .003f, tau = .06f, f1 = 900f)
    repeat(5) { bubble(rand(.02f, .2f), rand(600f, 1500f), rand(.3f, .6f), rand(.01f, .02f), rise = .4f) }
    finish(.13f)
}

private fun plant() = Buf(.5f, 10).run {
    crackle(0f, .14f, 450f, 4200f, q = 1.6f, amp = .55f, att = .01f, tau = .05f)  // biji berjatuhan
    for (at in floatArrayOf(.13f, .25f)) {                                         // ditepuk ke tanah
        tone(at, .09f, 120f, 70f, amp = .9f, att = .003f, tau = .025f)
        noise(at, .08f, 600f, amp = .5f, att = .002f, tau = .02f, mode = LOW)
    }
    finish(.12f)
}

private fun harvest() = Buf(1.3f, 11).run {
    noise(0f, .12f, 3000f, q = .8f, amp = .35f, att = .01f, tau = .035f)                   // daun bergesek
    tone(.03f, .12f, 240f, 760f, att = .003f, tau = .04f, harm = floatArrayOf(1f, .25f))  // "plop" tercabut
    crackle(.03f, .1f, 600f, 1800f, amp = .3f, tau = .04f)                                 // tanah rontok
    itemJingle(.14f, .45f)
    finish(.15f)
}

private fun clear() = Buf(.6f, 12).run {
    crackle(0f, .38f, 1100f, 3400f, q = .9f, amp = .8f, att = .03f, tau = .14f)  // daun kering
    noise(0f, .35f, 2400f, q = .6f, amp = .25f, att = .03f, tau = .12f)
    tone(.16f, .1f, 200f, 480f, amp = .5f, att = .003f, tau = .03f)              // akar tercabut
    finish(.13f)
}

// ---------------------------------------------------------------- kota

private fun ship() = Buf(1.6f, 13).run {
    knockHit(0f, 190f, 1f)      // tutup kotak kayu
    knockHit(.09f, 260f, .45f)  // isinya jatuh
    chime(.2f, 784f, .4f, .12f)
    chime(.29f, 1047f, .45f, .25f)
    finish(.15f)
}

private fun knock() = Buf(.7f, 14).run {
    knockHit(0f, 150f, .9f)
    knockHit(.17f, 156f, 1f)
    knockHit(.34f, 147f, .85f)
    finish(.17f)
}

private fun shopBell() = Buf(2f, 15).run {
    ring(0f, 1760f, 1f, .35f)
    ring(.1f, 2217f, .8f, .3f)
    ring(.22f, 1760f, .55f, .3f)
    ring(.36f, 2217f, .35f, .3f)
    finish(.11f)
}

private val VOWELS = arrayOf(
    floatArrayOf(800f, 1200f, 2500f),  // a
    floatArrayOf(480f, 1850f, 2600f),  // e
    floatArrayOf(320f, 2250f, 3000f),  // i
    floatArrayOf(520f, 900f, 2450f),   // o
    floatArrayOf(350f, 780f, 2300f)    // u
)

/** Ocehan lima suku kata acak; tinggi suaranya diatur per warga lewat pitch. */
private fun talk() = Buf(.8f, 16).run {
    var at = 0f
    for (i in 0 until 5) {
        val vowel = VOWELS[rnd.nextInt(VOWELS.size)]
        val dur = rand(.065f, .085f)
        val p0 = 230f * rand(.92f, 1.2f)
        val p1 = if (i == 4) p0 * .82f else p0 * rand(.95f, 1.1f)
        voice(at, dur, 1f) { t, u ->
            f0 = p0 + (p1 - p0) * u
            gain = env(t, dur, .01f, .03f, 0f)
            vowel.copyInto(fmt)
            fg[0] = 1f; fg[1] = .7f; fg[2] = .3f
            breath = .05f
        }
        at += dur + rand(.025f, .045f)
    }
    finish(.11f)
}

// ---------------------------------------------------------------- hewan

private fun moo() = Buf(1.7f, 17).run {
    val dur = 1.4f
    val pitch = floatArrayOf(0f, 98f, .2f, 128f, .55f, 132f, 1f, 90f)
    var drift = 0f
    voice(0f, dur, 1f, tilt = .85f) { t, u ->
        drift += (white() - drift) * .002f
        val vib = .012f * sin(TWO_PI * 4.5 * t).toFloat() * smooth(.25f, .5f, u)
        f0 = keys(u, pitch) * (1f + vib + .6f * drift)
        // "mmm" tertutup, mulut membuka jadi "ooo", lalu menutup lagi.
        val open = smooth(.05f, .45f, u) * (1f - .55f * smooth(.7f, 1f, u))
        fmt[0] = 250f + 330f * open
        fmt[1] = 820f + 380f * open
        fmt[2] = 2400f
        fg[0] = 1f; fg[1] = .35f + .4f * open; fg[2] = .12f * open
        gain = env(t, dur, .2f, .4f, 0f) * (.75f + .25f * sin(PI * u).toFloat())
        breath = .15f
    }
    finish(.18f)
}

private fun neigh() = Buf(1.6f, 18).run {
    val dur = 1.3f
    val pitch = floatArrayOf(0f, 480f, .1f, 1020f, .3f, 900f, 1f, 430f)
    var vib = 0.0
    voice(0f, dur, 1f, tilt = .6f) { t, u ->
        // Getaran makin cepat dan dalam di akhir: "hiiii-hihihi".
        vib += TWO_PI * (9f + 13f * u) / SR
        val wob = sin(vib).toFloat()
        f0 = keys(u, pitch) * (1f + (.03f + .09f * smooth(.1f, .8f, u)) * wob)
        fmt[0] = 900f; fmt[1] = 1700f; fmt[2] = 3000f
        fg[0] = 1f; fg[1] = .8f; fg[2] = .45f
        val pulse = 1f - (.15f + .7f * smooth(.25f, .9f, u)) * (.5f - .5f * wob)
        gain = env(t, dur, .03f, .2f, 0f) * pulse
        breath = .25f + .25f * u
    }
    finish(.17f)
}

private fun bark() = Buf(.7f, 19).run {
    woof(0f, 1f, 1f)
    woof(.21f, .93f, .85f)
    finish(.18f)
}

private fun eat() = Buf(.8f, 20).run {
    for (i in 0 until 4) {
        val at = i * .15f + rand(-.01f, .01f)
        val a = if (i % 2 == 0) 1f else .75f
        crackle(at, .08f, 1800f, 1700f, q = .8f, amp = a * .8f, att = .004f, tau = .025f)
        noise(at, .07f, 800f, amp = a * .4f, att = .004f, tau = .022f, mode = LOW)
    }
    finish(.13f)
}

private fun milk() = Buf(1.5f, 21).run {
    for (at in floatArrayOf(0f, .2f)) {
        noise(at, .13f, 4200f, q = 1.3f, amp = .6f, att = .006f, tau = .05f, f1 = 2600f)  // semprotan susu
        partial(at + .01f, 1320f, .12f, .12f)                                               // ember logam
        partial(at + .01f, 2290f, .08f, .09f)
        partial(at + .01f, 3460f, .05f, .07f)
    }
    itemJingle(.4f, .4f)
    finish(.14f)
}

// ---------------------------------------------------------------- pergantian hari

private fun sleep() = Buf(2.2f, 22).run {
    val notes = floatArrayOf(784f, 659f, 587f, 523f)  // sol mi re do
    val soft = floatArrayOf(1f, .18f, .05f)
    for ((i, f) in notes.withIndex()) {
        val last = i == notes.lastIndex
        tone(
            i * .26f, if (last) 1.2f else .6f, f, amp = .8f, att = .03f,
            tau = if (last) .45f else .22f, harm = soft, vibHz = 5f, vib = .004f
        )
    }
    finish(.1f)
}

private fun morning() = Buf(2.3f, 23).run {
    val notes = floatArrayOf(523f, 659f, 784f, 1047f)  // do mi sol do
    for ((i, f) in notes.withIndex()) {
        val last = i == notes.lastIndex
        chime(i * .1f, f, if (last) 1f else .75f, if (last) .3f else .18f, bright = .6f)
    }
    chirp(.62f, 2600f, 4300f)  // kicau burung
    chirp(.73f, 2700f, 4400f)
    chirp(.9f, 4200f, 2900f)
    finish(.12f)
}

private fun faint() = Buf(1.5f, 24).run {
    tone(
        0f, .95f, 520f, 140f, amp = .8f, att = .02f, rel = .15f,
        harm = floatArrayOf(1f, 0f, .11f, 0f, .04f), vibHz = 6f, vib = .025f
    )
    tone(.9f, .3f, 90f, 45f, att = .003f, tau = .08f)  // bruk, jatuh
    noise(.9f, .25f, 400f, amp = .5f, att = .002f, tau = .06f, mode = LOW)
    finish(.14f)
}

// ---------------------------------------------------------------- bahan dasar

/** Kendali suara bervokal, diisi ulang setiap sampel oleh [Buf.voice]. */
private class Voice {
    var f0 = 100f
    var gain = 0f
    var breath = 0f
    val fmt = floatArrayOf(500f, 1500f, 2500f)  // pusat forman (Hz)
    val fg = floatArrayOf(1f, .5f, .25f)        // kekuatan forman
}

/** Kanvas suara: setiap bagian dicampur (dijumlahkan) ke [data]. */
private class Buf(seconds: Float, seed: Int) {
    val data = FloatArray((seconds * SR).toInt())
    val rnd = Random(seed)

    fun rand(a: Float, b: Float) = a + rnd.nextFloat() * (b - a)
    fun white() = rnd.nextFloat() * 2f - 1f

    private fun add(i: Int, v: Float) {
        if (i >= 0 && i < data.size) data[i] += v
    }

    private fun span(at: Float, dur: Float): Pair<Int, Int> {
        val start = (at * SR).toInt()
        return start to min((dur * SR).toInt(), data.size - start)
    }

    fun finish(loud: Float) = level(data, loud, trim = true)

    /**
     * Nada aditif yang meluncur f0 -> f1 secara eksponensial. [harm] adalah amplitudo
     * harmonik ke-1, ke-2, dan seterusnya.
     */
    fun tone(
        at: Float, dur: Float, f0: Float, f1: Float = f0, amp: Float = 1f,
        att: Float = .004f, tau: Float = 0f, rel: Float = min(.015f, dur * .3f),
        harm: FloatArray = PURE, vibHz: Float = 0f, vib: Float = 0f
    ) {
        val (start, n) = span(at, dur)
        val glide = ln(f1 / f0)
        var ph = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / SR
            var f = f0 * exp(glide * t / dur)
            if (vib > 0f) f *= 1f + vib * sin(TWO_PI * vibHz * t).toFloat()
            ph += TWO_PI * f / SR
            if (ph > TWO_PI) ph -= TWO_PI
            var s = 0.0
            for (k in harm.indices) s += harm[k] * sin((k + 1) * ph)
            add(start + i, amp * env(t, dur, att, rel, tau) * s.toFloat())
        }
    }

    /**
     * Derau putih tersaring di sekitar [f] (boleh meluncur ke [f1]). Kerasnya disamakan
     * dengan derau putih, berapa pun lebar pitanya.
     */
    fun noise(
        at: Float, dur: Float, f: Float, q: Float = .7f, amp: Float = 1f,
        att: Float = .002f, tau: Float = 0f, rel: Float = min(.015f, dur * .3f),
        mode: Int = BAND, f1: Float = f
    ) {
        val (start, n) = span(at, dur)
        val glide = ln(f1 / f)
        val svf = Svf()
        for (i in 0 until n) {
            val t = i.toFloat() / SR
            val fc = f * exp(glide * t / dur)
            val y = svf.run(white(), fc, q, mode) * flat(fc, q, mode)
            add(start + i, amp * env(t, dur, att, rel, tau) * y)
        }
    }

    /** Letupan kecil acak ([rate] per detik) lewat saringan: butir tanah, daun kering, kunyahan. */
    fun crackle(
        at: Float, dur: Float, rate: Float, f: Float, q: Float = 1f, amp: Float = 1f,
        att: Float = .002f, tau: Float = 0f, rel: Float = min(.015f, dur * .3f)
    ) {
        val (start, n) = span(at, dur)
        val p = rate / SR
        val kick = sqrt(SR / rate)  // daya rata-ratanya setara derau putih
        val svf = Svf()
        for (i in 0 until n) {
            val t = i.toFloat() / SR
            val x = if (rnd.nextFloat() < p) white() * kick else 0f
            add(start + i, amp * env(t, dur, att, rel, tau) * svf.run(x, f, q, BAND) * flat(f, q, BAND))
        }
    }

    /** Gelembung air: sinus yang nadanya naik sambil meluruh cepat. */
    fun bubble(at: Float, f: Float, amp: Float, tau: Float, rise: Float = .3f) {
        val (start, n) = span(at, tau * 6f)
        var ph = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / SR
            ph += TWO_PI * f * (1f + rise * t / tau) / SR
            add(start + i, amp * min(1f, t / .001f) * exp(-t / tau) * sin(ph).toFloat())
        }
    }

    /** Satu sinus yang dipetik lalu meluruh. */
    fun partial(at: Float, f: Float, amp: Float, tau: Float) {
        if (f < SR * .45f) tone(at, tau * 7f, f, amp = amp, att = .0015f, tau = tau)
    }

    /** Nada kotak musik: harmonik meluruh, yang tinggi lebih cepat. */
    fun chime(at: Float, f: Float, amp: Float, tau: Float, bright: Float = .5f) {
        partial(at, f, amp, tau)
        partial(at, f * 2f, amp * .5f * bright, tau * .5f)
        partial(at, f * 3f, amp * .25f * bright, tau * .33f)
        partial(at, f * 4.2f, amp * .12f * bright, tau * .2f)
    }

    /** Lonceng logam kecil dengan nada atas tak harmonis. */
    fun ring(at: Float, f: Float, amp: Float, tau: Float) {
        partial(at, f, amp, tau)
        partial(at, f * 2.76f, amp * .45f, tau * .6f)
        partial(at, f * 5.4f, amp * .25f, tau * .35f)
        partial(at, f * 8.93f, amp * .12f, tau * .2f)
    }

    /** Tiga nada naik: tanda dapat barang. */
    fun itemJingle(at: Float, amp: Float) {
        chime(at, 1047f, amp, .08f)
        chime(at + .06f, 1319f, amp, .08f)
        chime(at + .12f, 1568f, amp * 1.1f, .2f)
    }

    /** Ketukan kayu: gaung resonan, dentum, dan klik tajam. */
    fun knockHit(at: Float, f: Float, amp: Float) {
        noise(at, .08f, f * 2.2f, q = 3f, amp = amp * .5f, att = .0008f, tau = .02f)
        tone(at, .12f, f, f * .92f, amp = amp, att = .001f, tau = .03f, harm = floatArrayOf(1f, .35f))
        noise(at, .012f, 3000f, amp = amp * .3f, att = .0005f, tau = .003f, mode = HIGH)
    }

    /** Kicauan burung: sinus pendek yang meluncur cepat. */
    fun chirp(at: Float, f0: Float, f1: Float) {
        tone(at, .07f, f0, f1, amp = .35f, att = .005f, tau = .03f, vibHz = 40f, vib = .03f)
    }

    /** Satu gonggongan pendek "guk". */
    fun woof(at: Float, pitch: Float, amp: Float) {
        val dur = .17f
        val contour = floatArrayOf(0f, 380f, .12f, 620f, .45f, 520f, 1f, 300f)
        noise(at, .025f, 1500f, q = .8f, amp = amp * .5f, att = .001f, tau = .006f)  // letupan "g"
        voice(at, dur, amp, tilt = .7f) { t, u ->
            f0 = keys(u, contour) * pitch
            fmt[0] = 700f - 220f * u; fmt[1] = 1300f - 300f * u; fmt[2] = 2600f
            fg[0] = 1f; fg[1] = .8f; fg[2] = .35f
            gain = env(t, dur, .006f, .03f, .06f)
            breath = .6f
        }
    }

    /**
     * Suara bervokal: harmonik nada dasar diberi bobot oleh tiga forman (rongga mulut),
     * ditambah desah. [ctl] dipanggil setiap sampel dengan waktu t (detik) dan u (0..1).
     */
    fun voice(at: Float, dur: Float, amp: Float, tilt: Float = 1f, ctl: Voice.(t: Float, u: Float) -> Unit) {
        val (start, n) = span(at, dur)
        val v = Voice()
        val air = Svf()
        val roll = FloatArray(MAX_HARM + 1) { if (it == 0) 0f else it.toFloat().pow(-tilt) }
        val weight = DoubleArray(MAX_HARM + 1)
        var top = 0
        var ph = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / SR
            v.ctl(t, t / dur)
            // Bobot harmonik berubah pelan, jadi cukup dihitung ulang setiap 16 sampel.
            // Bobot dinormalkan supaya kerasnya tidak ikut naik-turun saat forman bergeser.
            if (i % 16 == 0) {
                top = min(MAX_HARM, (5500f / v.f0).toInt())
                var power = 0.0
                for (k in 1..top) {
                    val fk = k * v.f0
                    var w = 0f
                    for (j in 0 until 3) {
                        val d = (fk - v.fmt[j]) / (60f + .09f * v.fmt[j])
                        w += v.fg[j] / (1f + d * d)
                    }
                    weight[k] = (roll[k] * w).toDouble()
                    power += weight[k] * weight[k]
                }
                val norm = if (power > 0.0) 1.0 / sqrt(power) else 0.0
                for (k in 1..top) weight[k] *= norm
            }
            ph += TWO_PI * v.f0 / SR
            if (ph > TWO_PI) ph -= TWO_PI
            // sin(k*ph) untuk semua k lewat rekurensi Chebyshev: cukup satu sin dan satu cos.
            val c2 = 2.0 * cos(ph)
            var prev = 0.0
            var cur = sin(ph)
            var sum = 0.0
            for (k in 1..top) {
                sum += weight[k] * cur
                val next = c2 * cur - prev
                prev = cur
                cur = next
            }
            val breath = if (v.breath > 0f) {
                v.breath * air.run(white(), v.fmt[1], 1.5f, BAND) * flat(v.fmt[1], 1.5f, BAND)
            } else 0f
            add(start + i, amp * v.gain * (sum.toFloat() + breath))
        }
    }
}

/** Saringan state-variable (TPT); frekuensinya boleh berubah setiap sampel. */
private class Svf {
    private var ic1 = 0f
    private var ic2 = 0f

    fun run(x: Float, f: Float, q: Float, mode: Int): Float {
        val g = tan(PI * min(f, SR * .45f) / SR).toFloat()
        val k = 1f / q
        val a1 = 1f / (1f + g * (g + k))
        val a2 = g * a1
        val a3 = g * a2
        val v3 = x - ic2
        val v1 = a1 * ic1 + a2 * v3
        val v2 = ic2 + a2 * ic1 + a3 * v3
        ic1 = 2f * v1 - ic1
        ic2 = 2f * v2 - ic2
        return when (mode) {
            LOW -> v2
            HIGH -> x - k * v1 - v2
            else -> k * v1  // pita, puncaknya 0 dB
        }
    }
}

/** Penguat agar derau tersaring tetap sekeras derau putih, berapa pun lebar pitanya. */
private fun flat(f: Float, q: Float, mode: Int): Float {
    val nyq = SR / 2f
    val width = when (mode) {
        LOW -> 1.1f * f
        HIGH -> nyq - f
        else -> 1.571f * f / q
    }
    return sqrt(nyq / width.coerceIn(20f, nyq))
}

/**
 * Selubung: naik linear selama [att], luruh eksponensial dengan konstanta [tau]
 * (0 = tidak luruh), lalu turun linear selama [rel] di ujung [dur].
 */
private fun env(t: Float, dur: Float, att: Float, rel: Float, tau: Float): Float {
    var e = if (t < att) t / att else 1f
    if (tau > 0f && t > att) e *= exp(-(t - att) / tau)
    val left = dur - t
    if (left < rel) e *= left / rel
    return max(e, 0f)
}

private fun smooth(a: Float, b: Float, x: Float): Float {
    val s = ((x - a) / (b - a)).coerceIn(0f, 1f)
    return s * s * (3f - 2f * s)
}

/** Interpolasi mulus di antara titik (u, nilai) yang disusun datar: u0, v0, u1, v1, ... */
private fun keys(u: Float, k: FloatArray): Float {
    if (u <= k[0]) return k[1]
    var i = 2
    while (i < k.size) {
        if (u <= k[i]) return k[i - 1] + (k[i + 1] - k[i - 1]) * smooth(k[i - 2], k[i], u)
        i += 2
    }
    return k[k.size - 1]
}

/**
 * Menyamakan keras bunyi: RMS jendela 50 ms yang paling keras dibuat [loud], dengan puncak
 * tetap di bawah 0,97. Bila [trim], ekor yang senyap dipotong dan ujungnya dihaluskan.
 */
private fun level(d: FloatArray, loud: Float, trim: Boolean): FloatArray {
    var peak = 0f
    for (v in d) peak = max(peak, abs(v))
    if (peak == 0f) return d
    var end = d.size
    if (trim) while (end > 1 && abs(d[end - 1]) < peak * 2e-3f) end--  // ekor di bawah -54 dB
    val out = d.copyOf(end)

    val win = SR / 20
    var loudest = 0.0
    var i = 0
    do {
        var sum = 0.0
        for (j in i until min(end, i + win)) sum += out[j].toDouble() * out[j]
        loudest = max(loudest, sum / win)
        i += win / 2
    } while (i < end)

    val g = min(loud / sqrt(loudest).toFloat(), .97f / peak)
    val fade = if (trim) min(end, SR / 200) else 0
    for (j in 0 until end) {
        out[j] *= g
        val left = end - j
        if (left <= fade) out[j] *= left.toFloat() / fade
    }
    return out
}
