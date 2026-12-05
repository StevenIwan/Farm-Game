package org.iwan.FarmGame.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import org.iwan.FarmGame.game.Sfx
import org.iwan.FarmGame.game.SoundSink
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicIntegerArray
import kotlin.concurrent.thread
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pemutar efek suara berbasis SoundPool. Semua bunyi disintesis [Synth] di thread latar,
 * ditulis sebagai WAV ke folder cache, lalu dimuat ke SoundPool. Bunyi yang belum siap
 * dilewati saja. [play], [rain], [pause], dan [resume] dipanggil dari thread utama.
 */
class SoundFx(context: Context) : SoundSink {
    private val pool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    /** ID sampel SoundPool per [Sfx.ordinal], ditambah satu slot untuk hujan. 0 = belum dimuat. */
    private val ids = AtomicIntegerArray(RAIN + 1)
    private val ready: MutableSet<Int> = ConcurrentHashMap.newKeySet()
    private val lock = Any()
    @Volatile private var released = false

    private var paused = false
    private var rainStream = 0

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) ready += id }
        val dir = File(context.cacheDir, "sfx")
        thread(name = "sfx-synth", isDaemon = true, priority = Thread.MIN_PRIORITY) {
            try {
                dir.mkdirs()
                for (s in Sfx.entries) {
                    if (released) break
                    load(dir, s.ordinal, s.name, Synth.render(s))
                }
                if (!released) load(dir, RAIN, "RAIN", Synth.rain())
            } catch (e: Exception) {
                Log.w(TAG, "Efek suara gagal disiapkan", e)
            }
        }
    }

    private fun load(dir: File, slot: Int, name: String, pcm: FloatArray) {
        val file = File(dir, "${name.lowercase()}.wav")
        writeWav(file, pcm)
        synchronized(lock) {
            if (!released) ids.set(slot, pool.load(file.path, 1))
        }
    }

    private fun sample(slot: Int): Int {
        val id = ids.get(slot)
        return if (id != 0 && id in ready) id else 0
    }

    override fun play(s: Sfx, pitch: Float) {
        if (paused || released) return
        val id = sample(s.ordinal)
        if (id == 0) return
        val rate = pitch * (1f + (Random.nextFloat() * 2f - 1f) * jitter(s))
        val priority = if (s == Sfx.STEP_SOFT || s == Sfx.STEP_HARD) 0 else 1
        pool.play(id, 1f, 1f, priority, 0, rate.coerceIn(.5f, 2f))
    }

    override fun rain(on: Boolean) {
        if (paused || released) return
        if (on && rainStream == 0) {
            val id = sample(RAIN)
            if (id != 0) rainStream = pool.play(id, 1f, 1f, 2, -1, 1f)
        } else if (!on && rainStream != 0) {
            pool.stop(rainStream)
            rainStream = 0
        }
    }

    /** Hentikan sementara semua bunyi, misalnya saat aplikasi ke latar belakang. */
    fun pause() {
        if (released) return
        paused = true
        pool.autoPause()
    }

    fun resume() {
        if (released) return
        paused = false
        pool.autoResume()
    }

    fun release() {
        synchronized(lock) {
            released = true
            pool.release()
        }
    }

    /** Variasi nada acak supaya bunyi yang sering diulang tidak terdengar seperti mesin. */
    private fun jitter(s: Sfx): Float = when (s) {
        Sfx.STEP_SOFT, Sfx.STEP_HARD -> .1f
        Sfx.HOE, Sfx.WATER, Sfx.SPLASH, Sfx.PLANT, Sfx.HARVEST, Sfx.CLEAR,
        Sfx.KNOCK, Sfx.BARK, Sfx.EAT, Sfx.MILK -> .05f
        Sfx.MOO, Sfx.NEIGH, Sfx.TALK -> .03f
        else -> 0f
    }

    private fun writeWav(file: File, pcm: FloatArray) {
        val bytes = pcm.size * 2
        val b = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray(Charsets.US_ASCII)).putInt(36 + bytes)
        b.put("WAVE".toByteArray(Charsets.US_ASCII))
        b.put("fmt ".toByteArray(Charsets.US_ASCII)).putInt(16)
        b.putShort(1).putShort(1)                       // PCM, mono
        b.putInt(Synth.RATE).putInt(Synth.RATE * 2)     // laju sampel, byte per detik
        b.putShort(2).putShort(16)                      // byte per sampel, bit per sampel
        b.put("data".toByteArray(Charsets.US_ASCII)).putInt(bytes)
        for (v in pcm) b.putShort((v.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())
        file.writeBytes(b.array())
    }

    private companion object {
        const val TAG = "SoundFx"
        val RAIN = Sfx.entries.size
    }
}
