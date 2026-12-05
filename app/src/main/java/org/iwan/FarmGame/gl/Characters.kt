package org.iwan.FarmGame.gl

/*
 * Model karakter low-poly Harvest Moon (Upgraded). Semua bagian menghadap +Z.
 * Bagian yang bergerak (kaki, lengan, kepala, ekor) dibuat dengan titik putar di (0,0,0)
 * sehingga GameRenderer.kt dapat menggerakkannya secara natural per bagian.
 * Seluruh konstanta & signature fungsi lama tetap dipertahankan kompatibel 100%.
 */

private const val SKIN = 0xEDC39A
private const val SKIN_SHADE = 0xD9A87E

// ---------------------------------------------------------------- petani

object Farmer {
    const val HIP_Y = .45f
    const val HIP_X = .09f
    const val SHOULDER_Y = .8f
    const val SHOULDER_X = .245f
    const val HAND_Y = -.39f
    const val HEAD_Y = .9f

    fun leg() = MeshBuilder().apply {
        val pants = 0x6B4E36
        val pantsShade = shade(pants, .86f)
        // Paha & lutut celana kerja
        box(-.075f, -.32f, -.08f, .075f, .01f, .08f, pants)
        box(-.06f, -.24f, .068f, .06f, -.14f, .09f, pantsShade)
        // Lipatan bawah celana
        box(-.083f, -.345f, -.088f, .083f, -.295f, .088f, pantsShade, pants)
        // Sepatu bot kulit: batang, ujung membulat, lidah sepatu, & sol tebal
        box(-.078f, -.425f, -.086f, .078f, -.335f, .092f, 0x453022, 0x593F2D)
        sphere(0f, -.395f, .078f, .074f, .048f, .075f, 8, 5, 0x4D3626, 0x3B281C)
        box(-.04f, -.38f, .075f, .04f, -.34f, .1f, 0x634632)
        // Sol & hak sepatu
        box(-.088f, -.45f, -.096f, .088f, -.422f, .152f, 0x241913, 0x2F2119)
        box(-.088f, -.45f, -.096f, .088f, -.415f, -.02f, 0x1E140F)
    }

    fun torso() = MeshBuilder().apply {
        val vest = 0x4B7B38
        val vestTrim = 0x3A622B
        val shirt = 0xF2EBDD
        // Pinggul celana
        box(-.175f, .42f, -.105f, .175f, .525f, .105f, 0x6B4E36)
        // Kemeja krem dengan garis kancing
        box(-.19f, .5f, -.12f, .19f, .845f, .12f, shirt)
        box(-.032f, .53f, .116f, .032f, .82f, .128f, shade(shirt, .94f))
        // Rompi petani hijau berlapis: panel depan, saku, dan kancing kuningan
        box(-.196f, .5f, .112f, -.042f, .825f, .136f, vest, shade(vest, 1.06f))
        box(.042f, .5f, .112f, .196f, .825f, .136f, vest, shade(vest, 1.06f))
        box(-.196f, .5f, -.136f, .196f, .825f, -.112f, vest, shade(vest, 1.06f))
        box(-.202f, .5f, -.122f, -.184f, .825f, .122f, vestTrim)
        box(.184f, .5f, -.122f, .202f, .825f, .122f, vestTrim)
        for (sx in floatArrayOf(-1f, 1f)) {
            val px = sx * .118f
            box(px - .048f, .545f, .132f, px + .048f, .63f, .146f, vestTrim, vest)
            box(px - .048f, .618f, .134f, px + .048f, .635f, .15f, shade(vest, 1.1f))
        }
        for (k in 0..2) sphere(0f, .57f + k * .075f, .128f, .014f, .014f, .01f, 6, 3, 0xD9B44A)
        // Sabuk kulit & gesper emas
        box(-.184f, .47f, -.114f, .184f, .53f, .114f, 0x4A3322)
        box(-.042f, .472f, .108f, .042f, .528f, .13f, 0xE3B94B)
        box(-.02f, .486f, .114f, .02f, .514f, .134f, 0x4A3322)
        // Syal / bandana merah dengan simpul depan & dua ujung pita
        box(-.135f, .8f, -.11f, .135f, .87f, .135f, 0xC93B2B, 0xDF4C3A)
        sphere(0f, .805f, .145f, .042f, .036f, .034f, 7, 4, 0xA82D20)
        tri(-.01f, .8f, .148f, -.075f, .69f, .148f, .015f, .72f, .152f, 0xC93B2B)
        tri(.01f, .8f, .148f, -.005f, .71f, .154f, .075f, .68f, .148f, 0xB33022)
        // Leher
        cyl(0f, .84f, 0f, .062f, .058f, .08f, 8, SKIN)
    }

    fun arm() = MeshBuilder().apply {
        val shirt = 0xF2EBDD
        // Bahu membulat & lengan baju tergulung
        sphere(0f, .005f, 0f, .062f, .06f, .062f, 8, 5, shirt)
        box(-.056f, -.2f, -.06f, .056f, .015f, .06f, shirt)
        box(-.063f, -.23f, -.067f, .063f, -.185f, .067f, shade(shirt, .9f), shirt)
        // Lengan bawah, gelang kulit, & tangan dengan ibu jari
        box(-.045f, -.355f, -.048f, .045f, -.22f, .048f, SKIN)
        box(-.05f, -.35f, -.052f, .05f, -.322f, .052f, 0x5A3D28)
        sphere(0f, -.39f, 0f, .056f, .058f, .056f, 8, 5, SKIN, SKIN_SHADE)
        sphere(0f, -.375f, .048f, .022f, .024f, .026f, 6, 3, SKIN, SKIN_SHADE)
    }

    fun head() = MeshBuilder().apply {
        val hair = 0x4A3020
        val hairHi = 0x64432E
        // Titik putar di leher (y = HEAD_Y = .90)
        sphere(0f, .105f, 0f, .162f, .172f, .158f, 14, 9, SKIN, SKIN_SHADE)
        sphere(0f, .06f, .025f, .145f, .105f, .135f, 12, 6, SKIN, SKIN_SHADE)
        // Telinga dengan lekuk dalam
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .16f, .1f, 0f, .032f, .046f, .03f, 6, 4, SKIN, SKIN_SHADE)
            sphere(sx * .166f, .1f, .008f, .016f, .026f, .015f, 5, 3, SKIN_SHADE)
        }
        // Rambut belakang, cambang di depan telinga, & poni menyembul dari topi
        sphere(0f, .15f, -.045f, .166f, .145f, .135f, 12, 7, hair)
        for (sx in floatArrayOf(-1f, 1f)) {
            val cx = sx * .138f
            box(cx - .02f, .085f, .02f, cx + .02f, .185f, .075f, hair, hairHi)
        }
        push(); translate(0f, .185f, .115f); rotX(18f)
        sphere(-.07f, 0f, 0f, .055f, .04f, .055f, 7, 4, hair, hairHi)
        sphere(.01f, .005f, .01f, .065f, .042f, .06f, 7, 4, hairHi, hair)
        sphere(.08f, -.005f, 0f, .05f, .038f, .052f, 7, 4, hair)
        pop()
        // Mata ekspresif: sklera putih, iris, kilau mata, & alis miring
        for (sx in floatArrayOf(-1f, 1f)) {
            val ex = sx * .062f
            box(ex - .022f, .092f, .134f, ex + .022f, .142f, .152f, 0xFAF7F2)
            box(ex - .014f, .095f, .14f, ex + .014f, .14f, .159f, 0x261911)
            sphere(ex + sx * .006f, .128f, .161f, .009f, .009f, .006f, 5, 3, 0xFFFFFF)
            push(); translate(ex, .166f, .146f); rotZ(-sx * 8f)
            box(-.028f, -.009f, -.01f, .028f, .009f, .01f, 0x3A2418)
            pop()
        }
        // Hidung, pipi merona, & senyum hangat
        sphere(0f, .072f, .16f, .026f, .022f, .026f, 6, 4, SKIN, SKIN_SHADE)
        sphere(-.098f, .052f, .124f, .032f, .02f, .018f, 6, 3, 0xF29F88)
        sphere(.098f, .052f, .124f, .032f, .02f, .018f, 6, 3, 0xF29F88)
        box(-.032f, .016f, .134f, .032f, .028f, .15f, 0x9A4B3A)
        box(-.044f, .023f, .13f, -.028f, .035f, .146f, 0x9A4B3A)
        box(.028f, .023f, .13f, .044f, .035f, .146f, 0x9A4B3A)
        // Topi jerami bertingkat dengan pita merah & simpul samping
        val straw = 0xE8C76B
        val strawDark = 0xD2AF52
        push(); translate(0f, .21f, -.012f); rotX(-6f)
        cyl(0f, 0f, 0f, .34f, .285f, .028f, 18, strawDark, topColor = shade(straw, 1.06f), cTop = shade(straw, 1.06f))
        cyl(0f, .022f, 0f, .22f, .176f, .026f, 16, straw, topColor = shade(straw, 1.08f))
        cyl(0f, .04f, 0f, .172f, .144f, .145f, 16, straw, topColor = shade(straw, 1.12f))
        cyl(0f, .042f, 0f, .177f, .168f, .044f, 16, 0xB8382C, cap = false)
        sphere(.168f, .062f, .03f, .024f, .022f, .026f, 6, 4, 0xA12C22)
        tri(.172f, .055f, .03f, .22f, -.01f, .06f, .19f, -.015f, .01f, 0xB8382C)
        tri(.172f, .055f, .03f, .21f, -.02f, -.01f, .185f, -.01f, -.04f, 0x9E291F)
        pop()
    }

    fun hoe() = MeshBuilder().apply {
        cyl(0f, -.75f, 0f, .02f, .022f, .9f, 6, 0x8E6A44, topColor = 0xA67E54)
        box(-.028f, -.78f, -.028f, .028f, -.69f, .032f, 0x4F555C)
        box(-.085f, -.8f, .01f, .085f, -.73f, .19f, 0x8E959C, 0xC8CDD2)
        tri(-.085f, -.8f, .19f, .085f, -.8f, .19f, .085f, -.76f, .25f, 0xD8DDE2)
        tri(-.085f, -.8f, .19f, .085f, -.76f, .25f, -.085f, -.76f, .25f, 0xD8DDE2)
    }

    fun can() = MeshBuilder().apply {
        cyl(0f, -.33f, .02f, .125f, .11f, .23f, 12, 0x4F8F5A, topColor = 0x3B6D44, cTop = 0x5CA168)
        cyl(0f, -.32f, .02f, .128f, .126f, .025f, 12, 0x3A6A42, cap = false)
        cyl(0f, -.115f, .02f, .095f, .095f, .02f, 10, 0x3B89B8)
        box(-.015f, -.11f, -.1f, .015f, .02f, .09f, 0x3E7348)
        box(-.015f, -.24f, -.12f, .015f, .01f, -.09f, 0x3E7348)
        push(); translate(0f, -.22f, .12f); rotX(58f)
        cyl(0f, 0f, 0f, .028f, .018f, .29f, 8, 0x4F8F5A)
        cyl(0f, .28f, 0f, .018f, .045f, .045f, 8, 0xD4AD48, topColor = 0xE6C86E)
        pop()
    }

    fun seedBag() = MeshBuilder().apply {
        sphere(0f, -.1f, .04f, .092f, .115f, .082f, 10, 6, 0xCFA96C, 0xA6834A)
        box(-.045f, -.14f, .11f, .045f, -.06f, .126f, 0xF2EBDD)
        sphere(0f, -.1f, .128f, .02f, .024f, .008f, 6, 3, 0x5CA148)
        cyl(0f, .0f, .04f, .036f, .052f, .055f, 8, 0x8E6A44)
        cyl(0f, .005f, .04f, .042f, .042f, .018f, 8, 0xB8382C, cap = false)
    }

    fun pickaxe() = MeshBuilder().apply {
        cyl(0f, -.7f, 0f, .02f, .022f, .86f, 6, 0x8E6A44, topColor = 0xA67E54)
        box(-.038f, -.78f, -.045f, .038f, -.68f, .045f, 0x4E545A)
        push(); translate(0f, -.72f, .03f); rotX(-78f)
        cyl(0f, 0f, 0f, .035f, 0f, .27f, 6, 0x8A9198, cTop = 0xD0D6DC)
        pop()
        push(); translate(0f, -.72f, -.03f); rotX(78f)
        cyl(0f, 0f, 0f, .032f, 0f, .21f, 6, 0x8A9198, cTop = 0xD0D6DC)
        pop()
    }

    fun hay() = MeshBuilder().apply {
        box(-.13f, -.16f, -.04f, .13f, -.0f, .17f, 0xD4AA42, 0xEBD06B)
        box(-.138f, -.145f, -.03f, .138f, -.015f, .16f, 0xDFB852)
        box(-.136f, -.115f, -.046f, .136f, -.095f, .176f, 0x8F6B24)
        box(-.136f, -.055f, -.046f, .136f, -.035f, .176f, 0x8F6B24)
    }

    /** Panjang joran dan sudutnya terhadap lengan. Ujungnya ada di [ROD_TIP] (koordinat tangan). */
    const val ROD_LEN = 1.7f
    private const val ROD_TILT = 143f
    val ROD_TIP = floatArrayOf(
        0f,
        ROD_LEN * kotlin.math.cos(Math.toRadians(ROD_TILT.toDouble())).toFloat(),
        ROD_LEN * kotlin.math.sin(Math.toRadians(ROD_TILT.toDouble())).toFloat(),
        1f
    )

    fun rod() = MeshBuilder().apply {
        push(); rotX(ROD_TILT)
        cyl(0f, -.12f, 0f, .028f, .025f, .32f, 8, 0x8A5E36, topColor = 0x3A2A1E)
        cyl(0f, .2f, 0f, .022f, .007f, ROD_LEN - .2f, 6, 0xC9A060, cTop = 0xF2E4BA)
        for (k in 0..2) cyl(0f, .52f + k * .42f, .015f, .012f, .012f, .012f, 6, 0xC2C7CC, cap = false)
        // Gulungan senar
        push(); translate(0f, .05f, .05f); rotZ(90f)
        cyl(0f, -.04f, 0f, .05f, .05f, .08f, 8, 0x8A9198, topColor = 0xD0D5DA)
        pop()
        pop()
    }
}

// ---------------------------------------------------------------- ikan, pelampung, pelana & penanda

/** Ikan putih polos; warnanya diberi lewat tint sesuai jenis ikan. */
fun fishModel() = MeshBuilder().apply {
    sphere(0f, 0f, 0f, .068f, .105f, .21f, 12, 7, 0xFFFFFF, 0xC8D2DC)
    tri(0f, 0f, -.18f, 0f, .115f, -.32f, 0f, 0f, -.25f, 0xE8ECF0)
    tri(0f, 0f, -.18f, 0f, 0f, -.25f, 0f, -.115f, -.32f, 0xD8DFE6)
    tri(0f, .085f, 0f, 0f, .165f, -.09f, 0f, .08f, -.12f, 0xE0E6EC)
    for (sx in floatArrayOf(-1f, 1f)) {
        tri(sx * .06f, -.01f, .04f, sx * .115f, -.05f, -.04f, sx * .06f, -.04f, -.05f, 0xDCE2E8)
        sphere(sx * .048f, .032f, .135f, .02f, .02f, .016f, 6, 4, 0xFAFAFA)
        sphere(sx * .052f, .032f, .142f, .013f, .013f, .01f, 5, 3, 0x1A1412)
    }
}

fun bobberModel() = MeshBuilder().apply {
    sphere(0f, 0f, 0f, .07f, .072f, .07f, 12, 7, 0xE53935, 0xF7F3EA)
    cyl(0f, -.004f, 0f, .072f, .072f, .012f, 12, 0xD9B44A, cap = false)
    cyl(0f, .05f, 0f, .012f, .009f, .11f, 6, 0xF7F3EA, cTop = 0xFFC107)
}

/** Pelana dan selimutnya, diletakkan di punggung kuda saat ditunggangi. */
fun saddleModel() = MeshBuilder().apply {
    box(-.32f, 1.19f, -.34f, .32f, 1.3f, .23f, 0x9E2C22, 0xB8382C)
    box(-.325f, 1.185f, -.345f, .325f, 1.21f, .235f, 0xD9B44A)
    box(-.21f, 1.28f, -.25f, .21f, 1.39f, .15f, 0x6B381C, 0x8A4E2A)
    box(-.14f, 1.37f, -.26f, .14f, 1.46f, -.17f, 0x5A2E16)
    box(-.07f, 1.38f, .1f, .07f, 1.51f, .18f, 0x5A2E16, 0x733D1F)
    sphere(0f, 1.52f, .14f, .045f, .03f, .04f, 6, 4, 0xD9B44A)
    for (sx in floatArrayOf(-1f, 1f)) {
        box(sx * .305f - .018f, .85f, -.07f, sx * .305f + .018f, 1.26f, -.025f, 0x3A2A1E)
        box(sx * .305f - .052f, .81f, -.105f, sx * .305f + .052f, .855f, .005f, 0x9AA1A8)
        box(sx * .305f - .035f, .82f, -.085f, sx * .305f + .035f, .845f, -.015f, 0x241913)
    }
}

// ---------------------------------------------------------------- penanda

fun milkMarker() = MeshBuilder().apply {
    cyl(0f, 0f, 0f, .085f, .072f, .2f, 12, 0xFFFFFF, cTop = 0xF2F2F2)
    cyl(0f, .12f, 0f, .082f, .078f, .035f, 12, 0x3E7FB5, cap = false)
    cyl(0f, .2f, 0f, .046f, .046f, .06f, 10, 0x3E7FB5)
}

fun alertMarker() = MeshBuilder().apply {
    cyl(0f, .11f, 0f, .035f, .052f, .27f, 8, 0xE53935, topColor = 0xFF5252)
    sphere(0f, .038f, 0f, .042f, .042f, .042f, 8, 5, 0xE53935, 0xC62828)
}

fun tileFrame() = MeshBuilder().apply {
    val t = .06f
    val c = 0xFFFFFF
    box(0f, 0f, 0f, 1f, .02f, t, c)
    box(0f, 0f, 1f - t, 1f, .02f, 1f, c)
    box(0f, 0f, t, t, .02f, 1f - t, c)
    box(1f - t, 0f, t, 1f, .02f, 1f - t, c)
}

fun blobShadow() = MeshBuilder().apply {
    alpha = .38f
    disc(0f, 0f, 0f, 1f, 1f, 16, 0)
}

// ---------------------------------------------------------------- Pak Darmo

/** Pemancing tua bercaping anyaman bambu, berkemeja lusuh dan bersarung kotak-kotak, dengan ember ikan. */
object FisherModel {
    const val SHOULDER_Y = .82f
    const val SHOULDER_X = .23f
    const val HAND_Y = -.39f
    const val HEAD_Y = .91f
    private const val SKIN = 0xB97E52
    private const val SKIN_DARK = 0x9A6640
    private const val SHIRT = 0x7A93A6

    fun body() = MeshBuilder().apply {
        // Sarung kotak-kotak dengan lipatan pinggang (gulungan sarung)
        cyl(0f, .06f, 0f, .205f, .185f, .43f, 14, 0x3A6646, cTop = 0x2E5438, cap = false)
        cyl(0f, .45f, 0f, .205f, .195f, .065f, 14, 0x2F5439, cTop = 0x41734E)
        for (k in 0..3) cyl(0f, .1f + k * .095f, 0f, .207f - k * .004f, .205f - k * .004f, .022f, 14, 0x8E3A2E, cap = false)
        for (sx in floatArrayOf(-1f, 1f)) box(sx * .12f - .018f, .07f, .175f, sx * .12f + .018f, .46f, .198f, 0xD4A84E)
        // Kaki & sandal kayu tradisional
        for (sx in floatArrayOf(-.085f, .085f)) {
            box(sx - .055f, .025f, -.045f, sx + .055f, .08f, .105f, SKIN)
            box(sx - .062f, 0f, -.055f, sx + .062f, .028f, .13f, 0x4A3322, 0x62442E)
            box(sx - .058f, .028f, .02f, sx + .058f, .055f, .06f, 0x2D1E14)
        }
        // Kemeja lusuh dengan kerah terbuka, saku, & kancing
        box(-.19f, .48f, -.12f, .19f, .86f, .12f, SHIRT, shade(SHIRT, 1.05f))
        box(-.055f, .72f, .118f, .055f, .86f, .132f, SKIN)
        tri(-.055f, .86f, .128f, -.11f, .74f, .132f, -.045f, .72f, .132f, shade(SHIRT, .86f))
        tri(.055f, .86f, .128f, .11f, .74f, .132f, .045f, .72f, .132f, shade(SHIRT, .86f))
        box(.06f, .62f, .118f, .145f, .72f, .134f, shade(SHIRT, .88f))
        for (k in 0..2) sphere(0f, .53f + k * .075f, .126f, .013f, .013f, .01f, 5, 3, 0xE8E0D0)
        cyl(0f, .86f, 0f, .06f, .06f, .06f, 8, SKIN)
        // Ember ikan dengan cincin besi, gagang kawat, air, & ikan menyembul
        cyl(.42f, 0f, .05f, .12f, .142f, .26f, 12, 0x8E8A82, topColor = 0x3D7FB5)
        cyl(.42f, .07f, .05f, .128f, .13f, .02f, 12, 0x52565C, cap = false)
        cyl(.42f, .21f, .05f, .14f, .142f, .02f, 12, 0x52565C, cap = false)
        box(.412f, .25f, -.09f, .428f, .37f, -.075f, 0x62666C)
        box(.412f, .25f, .175f, .428f, .37f, .19f, 0x62666C)
        box(.412f, .36f, -.09f, .428f, .375f, .19f, 0x62666C)
        push(); translate(.44f, .25f, .06f); rotX(-32f)
        sphere(0f, 0f, 0f, .032f, .055f, .075f, 7, 4, 0x9AB0C2, 0xD8E0E6)
        tri(0f, .05f, 0f, .04f, .12f, -.03f, -.04f, .12f, -.03f, 0x7D95A8)
        pop()
    }

    fun head() = MeshBuilder().apply {
        // Titik putar di leher (y = HEAD_Y = .91)
        sphere(0f, .11f, 0f, .156f, .166f, .152f, 14, 9, SKIN, SKIN_DARK)
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .152f, .1f, 0f, .03f, .045f, .03f, 6, 3, SKIN_DARK)
            val ex = sx * .058f
            box(ex - .018f, .108f, .132f, ex + .018f, .136f, .149f, 0xFAF7F2)
            box(ex - .012f, .11f, .138f, ex + .012f, .134f, .154f, 0x1A1210)
            sphere(ex + sx * .005f, .126f, .156f, .007f, .007f, .005f, 4, 3, 0xFFFFFF)
            push(); translate(ex, .154f, .142f); rotZ(-sx * 8f)
            box(-.026f, -.01f, -.01f, .026f, .01f, .01f, 0xDCD6CC)
            pop()
        }
        sphere(0f, .08f, .154f, .032f, .026f, .028f, 6, 4, SKIN_DARK)
        sphere(-.036f, .045f, .145f, .042f, .018f, .022f, 6, 3, 0xEAE6DE)
        sphere(.036f, .045f, .145f, .042f, .018f, .022f, 6, 3, 0xEAE6DE)
        sphere(0f, -.015f, .125f, .035f, .03f, .028f, 6, 3, 0xDAD5CC)
        sphere(0f, .18f, -.03f, .152f, .075f, .145f, 10, 4, 0xC9C4BC)
        // Caping anyaman bambu berlapis dengan tali dagu
        cyl(0f, .19f, 0f, .41f, 0f, .21f, 18, 0xDFC278, cTop = 0xC5A256)
        cyl(0f, .38f, 0f, .045f, 0f, .04f, 12, 0xA88442)
        cyl(0f, .17f, 0f, .412f, .412f, .026f, 18, 0x8F6B36, cap = false)
        box(-.095f, 0f, .04f, -.085f, .18f, .055f, 0x4A3322)
        box(.085f, 0f, .04f, .095f, .18f, .055f, 0x4A3322)
        box(-.09f, -.01f, .04f, .09f, .005f, .055f, 0x4A3322)
    }

    fun arm() = MeshBuilder().apply {
        sphere(0f, 0f, 0f, .06f, .058f, .06f, 7, 4, SHIRT)
        box(-.056f, -.22f, -.06f, .056f, .015f, .06f, SHIRT)
        box(-.06f, -.245f, -.064f, .06f, -.21f, .064f, shade(SHIRT, .88f))
        box(-.045f, -.36f, -.05f, .045f, -.23f, .05f, SKIN)
        sphere(0f, -.39f, 0f, .055f, .055f, .055f, 8, 5, SKIN, SKIN_DARK)
    }
}

// ---------------------------------------------------------------- sapi

object CowModel {
    const val LEG_Y = .48f
    val legPos = arrayOf(-.17f to .3f, .17f to .3f, -.17f to -.32f, .17f to -.32f)
    const val TAIL_Y = .86f
    const val TAIL_Z = -.53f
    const val HEAD_Y = .94f
    const val HEAD_Z = .54f

    fun body() = MeshBuilder().apply {
        val white = 0xF4F2EE
        val under = 0xD3CEC6
        val black = 0x2A2624
        // Tubuh utama bulat gemuk + punuk bahu lembut
        sphere(0f, .73f, 0f, .33f, .31f, .56f, 16, 9, white, under)
        sphere(0f, .84f, .24f, .24f, .22f, .24f, 12, 7, white, under)
        // Corak Holstein menyatu halus mengikuti kontur tubuh
        val spots = listOf(
            floatArrayOf(.24f, .8f, .14f, .14f),
            floatArrayOf(-.23f, .78f, -.18f, .16f),
            floatArrayOf(.12f, .94f, -.24f, .15f),
            floatArrayOf(-.18f, .78f, .3f, .13f),
            floatArrayOf(.22f, .65f, -.32f, .14f),
            floatArrayOf(-.08f, .97f, .06f, .12f)
        )
        for (s in spots) {
            val r = s[3]
            sphere(s[0], s[1], s[2], r, r * .88f, r * 1.15f, 10, 6, black)
        }
        // Ambing susu merah muda & 4 puting rapi
        sphere(0f, .455f, -.24f, .125f, .085f, .135f, 10, 5, 0xF2A7B5, 0xDF8C9C)
        for (k in 0..3) {
            val tx = if (k % 2 == 0) -.052f else .052f
            val tz = if (k < 2) -.19f else -.29f
            cyl(tx, .355f, tz, .018f, .014f, .055f, 6, 0xE88FA0)
        }
        // Leher + kalung kulit merah & lonceng sapi emas
        sphere(0f, .86f, .43f, .185f, .2f, .2f, 12, 7, white, under)
        push(); translate(0f, .85f, .5f); rotX(35f)
        cyl(0f, -.02f, 0f, .19f, .18f, .05f, 14, 0xC0392B, cap = false)
        pop()
        cyl(0f, .64f, .59f, .046f, .032f, .075f, 10, 0xE6BD45, topColor = 0xC99C2C)
        sphere(0f, .64f, .59f, .022f, .022f, .022f, 6, 4, 0xB88620)
    }

    fun head() = MeshBuilder().apply {
        val white = 0xF4F2EE
        val under = 0xD3CEC6
        val black = 0x2A2624
        // Titik putar di leher (y = HEAD_Y = .94, z = HEAD_Z = .54)
        sphere(0f, .02f, .09f, .175f, .172f, .205f, 14, 8, white, under)
        sphere(.08f, .07f, .14f, .095f, .085f, .095f, 9, 5, black)
        sphere(0f, .18f, .11f, .075f, .045f, .07f, 8, 4, 0xF6F3EC)
        // Moncong lebar lembut, lubang hidung, & senyum
        sphere(0f, -.075f, .27f, .14f, .102f, .1f, 12, 6, 0xF2B5BA, 0xDC959C)
        sphere(-.055f, -.06f, .355f, .024f, .022f, .012f, 6, 3, 0x6A3A3A)
        sphere(.055f, -.06f, .355f, .024f, .022f, .012f, 6, 3, 0x6A3A3A)
        box(-.045f, -.135f, .33f, .045f, -.122f, .35f, 0x8A4549)
        // Mata besar berkilau khas Harvest Moon
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .118f, .055f, .17f, .036f, .04f, .028f, 8, 4, 0xFAFAFA)
            sphere(sx * .124f, .055f, .182f, .028f, .033f, .022f, 7, 4, 0x1A1412)
            sphere(sx * .132f, .068f, .198f, .011f, .011f, .008f, 5, 3, 0xFFFFFF)
        }
        // Telinga lebar dengan bagian dalam merah muda
        sphere(-.215f, .08f, .04f, .095f, .038f, .054f, 8, 4, white, 0xE8B9BE)
        sphere(.215f, .08f, .04f, .095f, .038f, .054f, 8, 4, black, 0xD89CA4)
        // Tanduk gading melengkung dua ruas
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .095f, .14f, .06f); rotZ(-sx * 32f)
            cyl(0f, 0f, 0f, .032f, .02f, .08f, 7, 0xE8DEC8)
            translate(0f, .075f, 0f); rotZ(sx * 22f)
            cyl(0f, 0f, 0f, .02f, 0f, .075f, 7, 0xF2EAD6)
            pop()
        }
    }

    fun leg() = MeshBuilder().apply {
        box(-.062f, -.34f, -.066f, .062f, .03f, .066f, 0xF2EFE9)
        sphere(0f, -.35f, 0f, .06f, .045f, .065f, 8, 4, 0xE6E1D8)
        box(-.066f, -.42f, -.07f, .066f, -.35f, .072f, 0xEBE6DD)
        box(-.066f, -.48f, -.072f, -.006f, -.415f, .082f, 0x362A24, 0x4A3B33)
        box(.006f, -.48f, -.072f, .066f, -.415f, .082f, 0x362A24, 0x4A3B33)
    }

    fun tail() = MeshBuilder().apply {
        box(-.016f, -.41f, -.016f, .016f, 0f, .016f, 0xF0EDE8)
        sphere(0f, -.45f, 0f, .048f, .085f, .048f, 8, 5, 0x2A2624, 0x1E1A18)
    }
}

// ---------------------------------------------------------------- warga desa

object VillagerModel {
    const val SHOULDER_Y = .9f
    const val SHOULDER_X = .2f
    const val HEAD_Y = .98f
    private const val DRESS = 0x7A4E9A

    fun body() = MeshBuilder().apply {
        val dressDark = shade(DRESS, .84f)
        val lace = 0xF5EFE2
        // Sepatu rapi
        for (sx in floatArrayOf(-.075f, .075f)) {
            box(sx - .052f, 0f, -.06f, sx + .052f, .065f, .115f, 0x3B281C, 0x4F3626)
        }
        // Rok gaun berlipit & renda bawah krem
        cyl(0f, .045f, 0f, .28f, .265f, .055f, 16, lace, cTop = shade(lace, .94f), cap = false)
        cyl(0f, .085f, 0f, .272f, .152f, .74f, 16, dressDark, cTop = DRESS, cap = false)
        // Badan atas, selendang rajut hangat di bahu, & kerah renda
        sphere(0f, .84f, 0f, .175f, .145f, .135f, 12, 7, DRESS)
        sphere(0f, .87f, -.015f, .19f, .095f, .15f, 12, 5, 0xC79E78, 0xB08762)
        sphere(0f, .945f, .01f, .125f, .055f, .108f, 10, 4, lace)
        // Celemek putih dengan saku depan, tali pinggang, & pita simpul belakang
        box(-.145f, .15f, .155f, .145f, .66f, .19f, lace, 0xFFFFFF)
        box(-.07f, .3f, .184f, .07f, .43f, .2f, shade(lace, .92f))
        box(-.158f, .62f, -.145f, .158f, .665f, .185f, lace)
        sphere(0f, .64f, -.155f, .036f, .032f, .03f, 6, 4, shade(lace, .94f))
        tri(0f, .64f, -.16f, -.075f, .69f, -.18f, -.07f, .59f, -.175f, lace)
        tri(0f, .64f, -.16f, .075f, .69f, -.18f, .07f, .59f, -.175f, lace)
    }

    fun head() = MeshBuilder().apply {
        // Kepala nenek ramah dengan anting mutiara & rambut sanggul bertusuk konde (y = HEAD_Y = .98)
        val skin = 0xE0B28A
        val skinShade = 0xC9976E
        sphere(0f, .12f, 0f, .152f, .162f, .148f, 14, 8, skin, skinShade)
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .15f, .11f, 0f, .026f, .04f, .025f, 5, 3, skinShade)
            sphere(sx * .152f, .075f, .005f, .016f, .016f, .016f, 6, 3, 0xFAF6EE)
        }
        sphere(0f, .175f, -.04f, .155f, .13f, .125f, 12, 6, 0xB8B8B8, 0x989898)
        sphere(-.07f, .225f, .055f, .085f, .05f, .08f, 8, 4, 0xC2C2C2)
        sphere(.07f, .225f, .055f, .085f, .05f, .08f, 8, 4, 0xC2C2C2)
        sphere(0f, .265f, -.115f, .085f, .075f, .085f, 10, 5, 0xA8A8A8, 0x8E8E8E)
        push(); translate(0f, .275f, -.12f); rotZ(28f)
        cyl(0f, -.12f, 0f, .009f, .009f, .24f, 6, 0x5C341C)
        sphere(0f, .12f, 0f, .024f, .024f, .024f, 6, 4, 0xE06050)
        pop()
        // Mata ramah, kacamata dua bingkai lengkap, pipi merona, & senyum
        for (sx in floatArrayOf(-1f, 1f)) {
            val ex = sx * .058f
            box(ex - .018f, .115f, .126f, ex + .018f, .148f, .144f, 0xFAF7F2)
            box(ex - .012f, .117f, .132f, ex + .012f, .146f, .148f, 0x2B1D14)
            sphere(ex + sx * .005f, .136f, .15f, .007f, .007f, .005f, 4, 3, 0xFFFFFF)
            box(ex - .032f, .152f, .148f, ex + .032f, .162f, .156f, 0x6A5A4A)
            box(ex - .032f, .1f, .148f, ex + .032f, .11f, .156f, 0x6A5A4A)
            box(ex - .032f, .1f, .148f, ex - .022f, .162f, .156f, 0x6A5A4A)
            box(ex + .022f, .1f, .148f, ex + .032f, .162f, .156f, 0x6A5A4A)
            box(sx * .145f - .005f, .13f, 0f, sx * .145f + .005f, .14f, .15f, 0x6A5A4A)
        }
        box(-.026f, .132f, .148f, .026f, .142f, .156f, 0x6A5A4A)
        sphere(0f, .09f, .148f, .026f, .022f, .022f, 6, 3, skinShade)
        sphere(-.092f, .072f, .118f, .028f, .018f, .015f, 5, 3, 0xEAA092)
        sphere(.092f, .072f, .118f, .028f, .018f, .015f, 5, 3, 0xEAA092)
        box(-.035f, .038f, .13f, .035f, .05f, .144f, 0x9A4B3A)
    }

    fun arm() = MeshBuilder().apply {
        sphere(0f, 0f, 0f, .056f, .055f, .056f, 7, 4, DRESS)
        box(-.05f, -.31f, -.05f, .05f, .015f, .05f, DRESS)
        box(-.056f, -.335f, -.056f, .056f, -.305f, .056f, 0xF5EFE2)
        sphere(0f, -.37f, 0f, .05f, .05f, .05f, 7, 4, 0xE0B28A, 0xC9976E)
    }
}

// ---------------------------------------------------------------- Pak Wiryo, pedagang hasil tambang

/** Bapak berkumis tebal dengan blangkon batik Jawa, rompi cokelat, dan celemek kulit. */
object MerchantModel {
    const val SHOULDER_Y = .84f
    const val SHOULDER_X = .23f
    const val HEAD_Y = .93f
    private const val SKIN = 0xD49A6A
    private const val SKIN_DARK = 0xB57C50
    private const val SHIRT = 0x3E5E7A
    private const val VEST = 0x6B4A2E

    fun body() = MeshBuilder().apply {
        // Kaki & sepatu bot kerja bersol
        for (sx in floatArrayOf(-.092f, .092f)) {
            box(sx - .07f, .065f, -.07f, sx + .07f, .46f, .07f, 0x3A3530)
            box(sx - .08f, .02f, -.08f, sx + .08f, .085f, .115f, 0x38281E, 0x4C3628)
            box(sx - .085f, 0f, -.085f, sx + .085f, .025f, .135f, 0x1F1610)
        }
        // Badan gempal dengan kemeja, rompi cokelat, & celemek kulit bertali bahu
        box(-.21f, .44f, -.13f, .21f, .88f, .13f, SHIRT)
        box(-.216f, .5f, -.135f, -.055f, .86f, .136f, VEST, shade(VEST, 1.08f))
        box(.055f, .5f, -.135f, .216f, .86f, .136f, VEST, shade(VEST, 1.08f))
        box(-.216f, .5f, -.136f, .216f, .86f, -.118f, VEST)
        box(-.165f, .29f, .128f, .165f, .75f, .156f, 0x8A5A34, 0x9E6A40)
        for (sx in floatArrayOf(-1f, 1f)) {
            box(sx * .11f - .02f, .74f, .132f, sx * .11f + .02f, .87f, .15f, 0x664024)
            sphere(sx * .11f, .735f, .158f, .012f, .012f, .008f, 5, 3, 0xD9B44A)
        }
        box(-.085f, .36f, .152f, .085f, .47f, .168f, 0x6E4426)
        sphere(.03f, .48f, .16f, .022f, .03f, .016f, 5, 3, 0x4FC3F7, 0x0288D1)
        box(-.205f, .5f, -.125f, .205f, .55f, .158f, 0x2A1E16)
        box(-.04f, .502f, .15f, .04f, .548f, .166f, 0xD9B44A)
        cyl(0f, .87f, 0f, .065f, .065f, .06f, 8, SKIN)
    }

    fun head() = MeshBuilder().apply {
        // Titik putar di leher (y = HEAD_Y = .93)
        sphere(0f, .11f, 0f, .162f, .172f, .156f, 14, 9, SKIN, SKIN_DARK)
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .158f, .1f, 0f, .03f, .045f, .03f, 6, 3, SKIN_DARK)
            val ex = sx * .06f
            box(ex - .019f, .108f, .135f, ex + .019f, .138f, .154f, 0xFAF7F2)
            box(ex - .013f, .11f, .141f, ex + .013f, .136f, .159f, 0x1A1210)
            sphere(ex + sx * .005f, .127f, .161f, .008f, .008f, .005f, 4, 3, 0xFFFFFF)
            push(); translate(ex, .154f, .146f); rotZ(-sx * 6f)
            box(-.028f, -.01f, -.01f, .028f, .01f, .01f, 0x6A6560)
            pop()
        }
        sphere(0f, .075f, .16f, .034f, .03f, .03f, 6, 4, SKIN, SKIN_DARK)
        // Kumis tebal melengkung beruban
        sphere(-.04f, .038f, .152f, .046f, .02f, .024f, 6, 3, 0x8A8580)
        sphere(.04f, .038f, .152f, .046f, .02f, .024f, 6, 3, 0x8A8580)
        // Blangkon batik Jawa dengan lipatan wiru, lis emas, mondolan, & dua ekor
        sphere(0f, .195f, -.01f, .17f, .105f, .162f, 14, 6, 0x5A3A1E, 0x3E2612)
        cyl(0f, .16f, 0f, .172f, .166f, .052f, 14, 0x3A2412, cap = false)
        cyl(0f, .162f, 0f, .174f, .172f, .014f, 14, 0xC99846, cap = false)
        box(-.06f, .18f, .154f, .06f, .22f, .17f, 0x6E4724)
        sphere(0f, .17f, -.172f, .062f, .062f, .052f, 8, 5, 0x3A2412)
        tri(0f, .16f, -.175f, -.065f, .03f, -.19f, -.015f, .04f, -.185f, 0x5A3A1E)
        tri(0f, .16f, -.175f, .065f, .03f, -.19f, .015f, .04f, -.185f, 0x452B15)
    }

    fun arm() = MeshBuilder().apply {
        sphere(0f, 0f, 0f, .06f, .058f, .06f, 7, 4, SHIRT)
        box(-.056f, -.22f, -.06f, .056f, .015f, .06f, SHIRT)
        box(-.06f, -.245f, -.064f, .06f, -.21f, .064f, shade(SHIRT, .88f))
        box(-.045f, -.36f, -.05f, .045f, -.23f, .05f, SKIN)
        sphere(0f, -.39f, 0f, .055f, .055f, .055f, 8, 5, SKIN, SKIN_DARK)
    }
}

// ---------------------------------------------------------------- Gaddiel Sitorus

/** Pemuda Batak berkemeja putih rapi dengan ulos Ragidup merah-emas diselempangkan di bahu. */
object GaddielModel {
    const val HIP_Y = .45f
    const val HIP_X = .09f
    const val SHOULDER_Y = .82f
    const val SHOULDER_X = .25f
    const val HEAD_Y = .92f
    private const val SKIN = 0xC68A5E
    private const val SKIN_DARK = 0xA87048
    private const val SHIRT = 0xF4F3EE
    private const val ULOS = 0x8E1B1B
    private const val GOLD = 0xE3B548

    fun leg() = MeshBuilder().apply {
        val pants = 0x2E3142
        box(-.075f, -.355f, -.08f, .075f, .01f, .08f, pants)
        box(-.08f, -.37f, -.084f, .08f, -.335f, .084f, shade(pants, .85f))
        box(-.078f, -.43f, -.088f, .078f, -.355f, .105f, 0x1A1A1C, 0x2B2B2F)
        sphere(0f, -.405f, .09f, .072f, .038f, .065f, 7, 4, 0x242428)
        box(-.084f, -.45f, -.094f, .084f, -.428f, .148f, 0x101012)
    }

    fun torso() = MeshBuilder().apply {
        box(-.175f, .42f, -.105f, .175f, .53f, .105f, 0x2E3142)
        box(-.2f, .5f, -.12f, .2f, .86f, .12f, SHIRT)
        box(-.095f, .835f, -.095f, .095f, .88f, .126f, SHIRT)
        tri(-.06f, .865f, .128f, -.115f, .79f, .128f, -.02f, .82f, .132f, shade(SHIRT, .92f))
        tri(.06f, .865f, .128f, .115f, .79f, .128f, .02f, .82f, .132f, shade(SHIRT, .92f))
        box(.065f, .64f, .116f, .148f, .74f, .128f, shade(SHIRT, .93f))
        for (k in 0..3) sphere(0f, .57f + k * .072f, .125f, .012f, .012f, .008f, 5, 3, 0xC8C8C4)
        box(-.184f, .47f, -.112f, .184f, .53f, .112f, 0x2A1E16)
        box(-.036f, .474f, .106f, .036f, .526f, .124f, 0xD8DCE0)
        cyl(0f, .86f, 0f, .06f, .06f, .06f, 8, SKIN)
        // Ulos Ragidup Batak: garis merah tua, emas, putih, & hitam di depan dan belakang
        for (zSide in floatArrayOf(.128f, -.128f)) {
            push()
            translate(0f, .68f, zSide)
            rotZ(-42f)
            box(-.33f, -.072f, -.012f, .33f, .072f, .012f, ULOS)
            box(-.33f, -.058f, -.015f, .33f, -.048f, .015f, GOLD)
            box(-.33f, .048f, -.015f, .33f, .058f, .015f, GOLD)
            box(-.33f, -.036f, -.017f, .33f, -.022f, .017f, 0xF2EEE6)
            box(-.33f, .022f, -.017f, .33f, .036f, .017f, 0xF2EEE6)
            box(-.33f, -.009f, -.019f, .33f, .009f, .019f, 0x1E1A18)
            pop()
        }
        push()
        translate(-.205f, .8f, 0f)
        box(-.034f, -.085f, -.138f, .034f, .085f, .138f, ULOS)
        box(-.038f, -.085f, -.02f, .038f, .088f, .02f, GOLD)
        pop()
        // Rumbai ulos dua lapis di pinggang kanan
        for (k in 0..5) {
            box(.12f + k * .019f, .385f, .112f, .131f + k * .019f, .475f, .138f, 0xF2EEE6)
            box(.12f + k * .019f, .405f, -.138f, .131f + k * .019f, .475f, -.112f, 0xE8E2D6)
        }
    }

    fun arm() = MeshBuilder().apply {
        sphere(0f, .005f, 0f, .06f, .06f, .06f, 7, 4, SHIRT)
        box(-.056f, -.22f, -.06f, .056f, .015f, .06f, SHIRT)
        box(-.062f, -.245f, -.065f, .062f, -.21f, .065f, shade(SHIRT, .9f), SHIRT)
        box(-.045f, -.37f, -.05f, .045f, -.23f, .05f, SKIN)
        sphere(0f, -.4f, 0f, .056f, .056f, .056f, 8, 5, SKIN, SKIN_DARK)
    }

    fun head() = MeshBuilder().apply {
        val hair = 0x15110F
        val hairHi = 0x29221E
        // Titik putar di leher (y = HEAD_Y = .92)
        sphere(0f, .11f, 0f, .16f, .175f, .155f, 14, 9, SKIN, SKIN_DARK)
        sphere(0f, .055f, .025f, .138f, .105f, .132f, 10, 6, SKIN, SKIN_DARK)
        // Rambut hitam tersisir rapi bervolume & cambang
        sphere(0f, .18f, -.025f, .168f, .132f, .152f, 12, 7, hair)
        push(); translate(.02f, .255f, .045f); rotZ(-10f)
        sphere(0f, 0f, 0f, .138f, .058f, .115f, 10, 5, hairHi, hair)
        pop()
        for (sx in floatArrayOf(-1f, 1f)) {
            val cx = sx * .138f
            box(cx - .018f, .085f, .015f, cx + .018f, .18f, .068f, hair)
            sphere(sx * .158f, .1f, 0f, .03f, .045f, .03f, 6, 3, SKIN_DARK)
            val ex = sx * .06f
            push(); translate(ex, .172f, .146f); rotZ(-sx * 8f)
            box(-.03f, -.011f, -.01f, .03f, .011f, .01f, hair)
            pop()
            box(ex - .02f, .102f, .135f, ex + .02f, .142f, .153f, 0xFAF7F2)
            box(ex - .013f, .104f, .141f, ex + .013f, .14f, .159f, 0x1A1210)
            sphere(ex + sx * .005f, .129f, .161f, .008f, .008f, .005f, 5, 3, 0xFFFFFF)
        }
        sphere(0f, .072f, .158f, .032f, .028f, .028f, 6, 4, SKIN_DARK)
        box(-.045f, .012f, .134f, .045f, .026f, .149f, 0x7A3A2E)
        box(-.06f, .02f, .13f, -.04f, .035f, .146f, 0x7A3A2E)
        box(.04f, .02f, .13f, .06f, .035f, .146f, 0x7A3A2E)
    }
}

// ---------------------------------------------------------------- anjing

object DogModel {
    const val LEG_Y = .24f
    val legPos = arrayOf(-.072f to .155f, .072f to .155f, -.072f to -.155f, .072f to -.155f)
    const val TAIL_Y = .42f
    const val TAIL_Z = -.25f
    const val HEAD_Y = .46f
    const val HEAD_Z = .22f
    private const val FUR = 0xA8743E
    private const val LIGHT = 0xEAD1A8
    private const val DARK = 0x6E4628

    fun body() = MeshBuilder().apply {
        sphere(0f, .36f, 0f, .135f, .132f, .265f, 12, 7, FUR, LIGHT)
        sphere(0f, .34f, .15f, .112f, .112f, .115f, 10, 6, LIGHT)
        box(-.088f, .398f, .17f, .088f, .44f, .235f, 0xC0392B)
        sphere(0f, .395f, .24f, .022f, .022f, .016f, 6, 4, 0xE5C04A)
    }

    fun head() = MeshBuilder().apply {
        // Titik putar di leher (y = HEAD_Y = .46, z = HEAD_Z = .22)
        sphere(0f, .065f, .055f, .125f, .115f, .125f, 12, 7, FUR, shade(FUR, .88f))
        sphere(0f, .025f, .165f, .068f, .056f, .078f, 9, 5, LIGHT)
        sphere(0f, .055f, .236f, .028f, .022f, .022f, 7, 4, 0x1A1412)
        push(); translate(0f, -.01f, .205f); rotX(32f)
        sphere(0f, 0f, 0f, .022f, .009f, .032f, 6, 3, 0xEE7A88)
        pop()
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .052f, .102f, .145f, .022f, .024f, .018f, 6, 4, 0x1A1412)
            sphere(sx * .048f, .11f, .158f, .008f, .008f, .006f, 4, 3, 0xFFFFFF)
            sphere(sx * .048f, .142f, .125f, .018f, .012f, .012f, 5, 3, LIGHT)
            push(); translate(sx * .114f, .105f, .035f); rotZ(sx * 22f); rotX(10f)
            sphere(0f, -.055f, 0f, .032f, .085f, .058f, 7, 4, DARK, shade(DARK, .82f))
            pop()
        }
    }

    fun leg() = MeshBuilder().apply {
        box(-.031f, -.215f, -.031f, .031f, .025f, .031f, FUR)
        sphere(0f, -.225f, .012f, .038f, .028f, .046f, 7, 4, LIGHT, shade(LIGHT, .9f))
    }

    fun tail() = MeshBuilder().apply {
        push(); rotX(-36f)
        cyl(0f, 0f, 0f, .022f, .032f, .16f, 6, FUR)
        translate(0f, .15f, 0f); rotX(22f)
        sphere(0f, .04f, 0f, .032f, .055f, .032f, 6, 4, LIGHT)
        pop()
    }
}

// ---------------------------------------------------------------- kuda

enum class HorseVariant(
    val coatHi: Int,
    val coat: Int,
    val coatShade: Int,
    val belly: Int,
    val mane: Int,
    val maneShade: Int,
    val muzzle: Int,
    val blaze: Int,
    val sock: Int,
    val hoof: Int,
    val earInner: Int
) {
    BROWN(0x94623A, 0x8A5A34, 0x734928, 0x6B4325, 0x2A1C12, 0x1E130C, 0x452B1C, 0xF2EEE6, 0x5C3820, 0x26201C, 0x6B4532),
    WHITE(0xFCFBF8, 0xF5F3EE, 0xE8E5DD, 0xEBE8E0, 0xF7F5F0, 0xE4E0D7, 0xF0DAD4, 0xFFFFFF, 0xF5F3EE, 0xA69B8E, 0xEBD0C8),
    BLACK(0x35343B, 0x28272C, 0x1E1D22, 0x18171B, 0x141317, 0x0D0C0F, 0x212025, 0xF2EEE6, 0x38373D, 0x111012, 0x3C3438),
    GRAY(0x9BA0A7, 0x8D9299, 0x757A82, 0x6D727A, 0x3A3E45, 0x2B2E34, 0x585D64, 0xF2F4F7, 0x50555C, 0x26282C, 0x787075)
}

object HorseModel {
    const val LEG_Y = .85f
    val legPos = arrayOf(-.145f to .4f, .145f to .4f, -.15f to -.4f, .15f to -.4f)
    const val TAIL_Y = 1.22f
    const val TAIL_Z = -.56f
    const val HEAD_Y = 1.68f
    const val HEAD_Z = .69f

    fun body(variant: HorseVariant = HorseVariant.BROWN) = MeshBuilder().apply {
        val coat = variant.coat
        val coatHi = variant.coatHi
        val belly = variant.belly
        val mane = variant.mane
        val maneShade = variant.maneShade
        // Badan kuda atletis & proporsional dengan gradasi lembut
        sphere(0f, 1.05f, 0f, .28f, .29f, .6f, 16, 10, coat, belly)
        sphere(0f, 1.06f, .34f, .235f, .255f, .25f, 12, 7, coat, belly)
        sphere(0f, 1.24f, .32f, .132f, .115f, .185f, 10, 6, coatHi, coat)
        sphere(0f, 1.08f, -.34f, .255f, .275f, .27f, 12, 7, coat, belly)
        sphere(0f, 1.22f, -.44f, .14f, .12f, .16f, 10, 5, coatHi, coat)
        // Leher ramping melengkung 2 ruas + surai menyatu alami hingga belakang telinga
        push(); translate(0f, 1.18f, .42f); rotX(34f)
        cyl(0f, 0f, 0f, .132f, .102f, .34f, 12, coat, topColor = coatHi, cTop = coatHi)
        for (k in 0..3) {
            sphere(0f, .05f + k * .075f, -.105f + k * .008f, .036f, .058f, .052f, 7, 4, mane, maneShade)
        }
        translate(0f, .31f, 0f); rotX(-12f)
        cyl(0f, 0f, 0f, .102f, .078f, .3f, 12, coatHi, topColor = coat, cTop = coat)
        for (k in 0..4) {
            sphere(0f, .02f + k * .07f, -.086f + k * .005f, .032f, .05f, .046f, 7, 4, mane, maneShade)
        }
        pop()
    }

    fun head(variant: HorseVariant = HorseVariant.BROWN) = MeshBuilder().apply {
        val coat = variant.coat
        val coatShade = variant.coatShade
        val mane = variant.mane
        val maneShade = variant.maneShade
        // Titik putar di ujung leher (y = HEAD_Y = 1.68, z = HEAD_Z = .69)
        sphere(0f, .02f, -.01f, .102f, .108f, .104f, 12, 7, coat, coatShade)
        push(); translate(0f, 0f, .06f); rotX(34f)
        sphere(0f, 0f, 0f, .102f, .112f, .252f, 12, 7, coat, coatShade)
        sphere(0f, -.012f, .205f, .08f, .078f, .076f, 10, 5, variant.muzzle, shade(variant.muzzle, .94f))
        sphere(-.034f, .018f, .268f, .014f, .014f, .01f, 5, 3, 0x1A1412)
        sphere(.034f, .018f, .268f, .014f, .014f, .01f, 5, 3, 0x1A1412)
        sphere(0f, .098f, .055f, .026f, .016f, .16f, 7, 4, variant.blaze)
        cyl(0f, -.015f, .12f, .087f, .087f, .02f, 12, 0x3B2618, cap = false)
        for (sx in floatArrayOf(-1f, 1f)) {
            box(sx * .088f - .008f, -.025f, -.055f, sx * .088f + .008f, -.008f, .125f, 0x3B2618)
            sphere(sx * .09f, -.012f, .115f, .015f, .015f, .015f, 6, 3, 0xD9B44A)
        }
        pop()
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .092f, .086f, .012f, .025f, .028f, .02f, 6, 4, 0x1A1412)
            sphere(sx * .097f, .095f, .024f, .009f, .009f, .006f, 4, 3, 0xFFFFFF)
            // Telinga tertanam rapat di mahkota kepala dengan lekuk daun telinga
            push(); translate(sx * .054f, .095f, -.034f); rotX(16f); rotZ(-sx * 16f)
            cyl(0f, 0f, 0f, .024f, .03f, .055f, 8, coatShade, topColor = coat, cTop = coat)
            cyl(0f, .052f, 0f, .03f, .007f, .078f, 8, coat, topColor = coatShade, cTop = coatShade)
            sphere(0f, .056f, .012f, .014f, .04f, .009f, 6, 4, variant.earInner)
            pop()
        }
        // Jambul poni menyatu di dahi di antara kedua telinga
        push(); translate(0f, .118f, -.008f); rotX(38f)
        sphere(0f, 0f, 0f, .034f, .028f, .07f, 7, 4, mane, maneShade)
        pop()
    }

    fun leg(variant: HorseVariant = HorseVariant.BROWN) = MeshBuilder().apply {
        val coat = variant.coat
        val coatShade = variant.coatShade
        // Pangkal paha/bahu membulat agar menyatu mulus saat berderap
        sphere(0f, .02f, 0f, .072f, .088f, .078f, 10, 6, coat, coatShade)
        cyl(0f, -.43f, 0f, .05f, .074f, .47f, 10, coatShade, topColor = coat, cTop = coat)
        sphere(0f, -.44f, .004f, .052f, .048f, .055f, 10, 5, coatShade, coatShade)
        cyl(0f, -.73f, 0f, .038f, .047f, .295f, 10, coatShade, topColor = coatShade)
        sphere(0f, -.735f, -.004f, .043f, .04f, .046f, 9, 5, variant.sock, variant.sock)
        push(); translate(0f, -.735f, 0f); rotX(-16f)
        cyl(0f, -.068f, 0f, .046f, .038f, .075f, 10, variant.sock, topColor = variant.sock)
        pop()
        cyl(0f, -.85f, .018f, .058f, .047f, .062f, 12, variant.hoof, topColor = shade(variant.hoof, 1.15f))
    }

    fun tail(variant: HorseVariant = HorseVariant.BROWN) = MeshBuilder().apply {
        val mane = variant.mane
        val maneShade = variant.maneShade
        // Pangkal ekor di pinggul atas (TAIL_Y = 1.22, TAIL_Z = -.56), menjuntai ke belakang (-Z)
        push(); rotX(34f)
        cyl(0f, -.15f, 0f, .056f, .044f, .17f, 10, mane, topColor = maneShade)
        translate(0f, -.145f, 0f); rotX(-18f)
        cyl(0f, -.33f, 0f, .078f, .052f, .35f, 10, maneShade, topColor = mane)
        translate(0f, -.325f, 0f); rotX(-6f)
        cyl(0f, -.22f, 0f, .018f, .076f, .23f, 10, maneShade, topColor = mane, cTop = mane)
        pop()
    }
}
