package org.iwan.FarmGame.game

/** Efek suara yang dipicu aturan main. Bunyinya disintesis di paket audio. */
enum class Sfx {
    // Antarmuka
    CLICK, DENY, COIN,

    // Langkah kaki: rumput/tanah lunak dan jalan/alun-alun
    STEP_SOFT, STEP_HARD,

    // Ladang
    HOE, WATER, FILL, SPLASH, PLANT, HARVEST, CLEAR,

    // Kota dan kotak kiriman
    SHIP, KNOCK, BELL, TALK,

    // Hewan
    MOO, NEIGH, BARK, EAT, MILK,

    // Pergantian hari
    SLEEP, MORNING, FAINT
}

/** Pemutar suara yang dipasang ke [GameState]. Dipanggil dari thread utama. */
interface SoundSink {
    /** [pitch] 1 berarti nada asli; nilai lain juga mengubah tempo. */
    fun play(s: Sfx, pitch: Float = 1f)

    /** Suara hujan diputar berulang selama [on] bernilai true. */
    fun rain(on: Boolean)
}
