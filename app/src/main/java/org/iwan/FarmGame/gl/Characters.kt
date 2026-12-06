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

enum class ToolVariant { NORMAL, LIGHT, HEAVY, WEIRD, GODDESS }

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
        // Rambut penuh & menyatu tanpa celah: mahkota penuh, jembatan pelipis, tengkuk, cambang, & poni berlapis
        val hairShade = shade(hair, .84f)
        sphere(0f, .186f, -.01f, .171f, .084f, .165f, 16, 8, hair, hairShade)
        sphere(0f, .125f, -.042f, .166f, .112f, .135f, 14, 7, hairShade, hair)
        for (k in -2..2) {
            val rad = k * 19f * kotlin.math.PI.toFloat() / 180f
            push()
            translate(kotlin.math.sin(rad) * .125f, .085f, -kotlin.math.cos(rad) * .145f - .01f)
            rotX(22f); rotZ(k * 8f)
            cyl(0f, -.065f, 0f, .008f, .038f, .082f, 6, hairShade, topColor = hair)
            pop()
        }
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .125f, .165f, .02f, .052f, .058f, .078f, 8, 5, hair, hairShade)
            push(); translate(sx * .148f, .175f, .046f); rotX(-14f); rotZ(-sx * 8f)
            cyl(0f, -.088f, 0f, .008f, .034f, .1f, 7, hair, topColor = hairHi)
            pop()

            push(); translate(sx * .118f, .192f, .086f); rotX(-16f); rotZ(sx * 20f)
            cyl(0f, -.032f, 0f, .012f, .038f, .052f, 7, hair, topColor = hairHi)
            pop()
        }
        push(); translate(-.015f, .2f, .138f); rotX(-20f); rotZ(-14f)
        sphere(0f, 0f, 0f, .052f, .028f, .032f, 8, 5, hairHi, hair)
        cyl(0f, -.024f, 0f, .012f, .038f, .034f, 7, hair, topColor = hairHi)
        pop()
        push(); translate(-.078f, .198f, .114f); rotX(-18f); rotZ(-18f)
        sphere(0f, 0f, 0f, .044f, .027f, .03f, 8, 5, hair, hairShade)
        cyl(0f, -.022f, 0f, .01f, .032f, .032f, 7, hairShade, topColor = hair)
        pop()
        push(); translate(.054f, .2f, .126f); rotX(-20f); rotZ(18f)
        sphere(0f, 0f, 0f, .046f, .027f, .03f, 8, 5, hairHi, hair)
        cyl(0f, -.022f, 0f, .01f, .032f, .032f, 7, hair, topColor = hairHi)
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

    fun hoe(variant: ToolVariant = ToolVariant.NORMAL) = MeshBuilder().apply {
        when (variant) {
            ToolVariant.LIGHT -> {
                cyl(0f, -.74f, 0f, .017f, .019f, .88f, 7, 0xC9A06C, topColor = 0xDFB985)
                cyl(0f, -.05f, 0f, .022f, .022f, .16f, 7, 0x3B6EA8, cap = false)
                box(-.024f, -.77f, -.024f, .024f, -.7f, .028f, 0x5C82AD)
                box(-.068f, -.785f, .01f, .068f, -.735f, .18f, 0x6F9ED1, 0xC4DDF7)
                tri(-.068f, -.785f, .18f, 0f, -.785f, .18f, 0f, -.755f, .255f, 0xD8ECFF)
                tri(0f, -.785f, .18f, .068f, -.785f, .18f, 0f, -.755f, .255f, 0xD8ECFF)
            }
            ToolVariant.HEAVY -> {
                cyl(0f, -.76f, 0f, .024f, .026f, .92f, 8, 0x5C381F, topColor = 0x73492C)
                cyl(0f, .13f, 0f, .029f, .029f, .05f, 8, 0x8C552D)
                box(-.036f, -.8f, -.038f, .036f, -.68f, .04f, 0x784A28)
                box(-.115f, -.815f, .01f, .115f, -.725f, .205f, 0x5A6068, 0xB8C0C8)
                box(-.022f, -.73f, .02f, .022f, -.705f, .19f, 0x8C552D)
                tri(-.115f, -.815f, .205f, .115f, -.815f, .205f, .115f, -.77f, .275f, 0xD8DFE6)
                tri(-.115f, -.815f, .205f, .115f, -.77f, .275f, -.115f, -.77f, .275f, 0xD8DFE6)
            }
            ToolVariant.WEIRD -> {
                cyl(0f, -.74f, 0f, .02f, .022f, .89f, 8, 0x6B3A78, topColor = 0x884C96)
                sphere(0f, .155f, 0f, .032f, .032f, .032f, 7, 5, 0xE3B848, 0xB88624)
                box(-.032f, -.785f, -.034f, .032f, -.685f, .034f, 0xD9B043)
                box(-.088f, -.79f, .01f, .088f, -.735f, .15f, 0x7E46A8, 0xB176DB)
                tri(-.088f, -.79f, .15f, -.135f, -.76f, .24f, -.04f, -.755f, .195f, 0xF0C954)
                tri(.088f, -.79f, .15f, .135f, -.76f, .24f, .04f, -.755f, .195f, 0xF0C954)
                tri(-.04f, -.79f, .15f, .04f, -.79f, .15f, 0f, -.75f, .26f, 0xC78CF2)
            }
            ToolVariant.GODDESS -> {
                cyl(0f, -.75f, 0f, .021f, .023f, .91f, 8, 0xF0EADC, topColor = 0xFFFCF5)
                cyl(0f, .06f, 0f, .026f, .026f, .04f, 8, 0xEFC244, cap = false)
                cyl(0f, -.16f, 0f, .026f, .026f, .035f, 8, 0xEFC244, cap = false)
                sphere(0f, .165f, 0f, .03f, .035f, .03f, 7, 5, 0xEFC244)
                box(-.034f, -.79f, -.036f, .034f, -.685f, .038f, 0xEFC244)
                sphere(0f, -.738f, -.038f, .018f, .022f, .014f, 6, 4, 0x2B8AFF)
                box(-.095f, -.8f, .01f, .095f, -.73f, .195f, 0x4CC4F0, 0xD8F8FF)
                box(-.102f, -.74f, .02f, -.072f, -.715f, .17f, 0xEFC244)
                box(.072f, -.74f, .02f, .102f, -.715f, .17f, 0xEFC244)
                tri(-.095f, -.8f, .195f, .095f, -.8f, .195f, .095f, -.76f, .265f, 0xE8FCFF)
                tri(-.095f, -.8f, .195f, .095f, -.76f, .265f, -.095f, -.76f, .265f, 0xE8FCFF)
            }
            ToolVariant.NORMAL -> {
                cyl(0f, -.75f, 0f, .02f, .022f, .9f, 6, 0x8E6A44, topColor = 0xA67E54)
                box(-.028f, -.78f, -.028f, .028f, -.69f, .032f, 0x4F555C)
                box(-.085f, -.8f, .01f, .085f, -.73f, .19f, 0x8E959C, 0xC8CDD2)
                tri(-.085f, -.8f, .19f, .085f, -.8f, .19f, .085f, -.76f, .25f, 0xD8DDE2)
                tri(-.085f, -.8f, .19f, .085f, -.76f, .25f, -.085f, -.76f, .25f, 0xD8DDE2)
            }
        }
    }

    fun can(variant: ToolVariant = ToolVariant.NORMAL) = MeshBuilder().apply {
        when (variant) {
            ToolVariant.LIGHT -> {
                cyl(0f, -.34f, .02f, .115f, .105f, .26f, 12, 0x3B84C4, topColor = 0x5CA4E2, cTop = 0x70B8F0)
                cyl(0f, -.33f, .02f, .118f, .116f, .024f, 12, 0xECF3FA, cap = false)
                cyl(0f, -.09f, .02f, .092f, .092f, .02f, 10, 0x8AD8FF)
                box(-.014f, -.09f, -.095f, .014f, .025f, .085f, 0x2C699E)
                box(-.014f, -.24f, -.115f, .014f, .015f, -.085f, 0x2C699E)
                push(); translate(0f, -.22f, .115f); rotX(54f)
                cyl(0f, 0f, 0f, .025f, .016f, .31f, 8, 0x3B84C4)
                cyl(0f, .3f, 0f, .016f, .048f, .046f, 10, 0xC8D4E0, topColor = 0xEEF5FC)
                pop()
            }
            ToolVariant.HEAVY -> {
                cyl(0f, -.34f, .02f, .145f, .132f, .24f, 12, 0xB86A3A, topColor = 0x8F4E27, cTop = 0xC97B49)
                cyl(0f, -.33f, .02f, .148f, .146f, .028f, 12, 0x454A50, cap = false)
                cyl(0f, -.16f, .02f, .14f, .138f, .022f, 12, 0x454A50, cap = false)
                cyl(0f, -.11f, .02f, .11f, .11f, .022f, 10, 0x3B89B8)
                box(-.018f, -.1f, -.125f, .018f, .025f, .105f, 0x5C361E)
                box(-.018f, -.26f, -.145f, .018f, .015f, -.115f, 0x5C361E)
                push(); translate(0f, -.22f, .14f); rotX(60f)
                cyl(0f, 0f, 0f, .032f, .022f, .3f, 8, 0xB86A3A)
                cyl(0f, .29f, 0f, .022f, .058f, .052f, 10, 0xD4A448, topColor = 0xEBD06B)
                pop()
            }
            ToolVariant.WEIRD -> {
                sphere(0f, -.21f, .02f, .138f, .128f, .138f, 12, 8, 0x7B45A8, 0x5C2E82)
                cyl(0f, -.23f, .02f, .142f, .142f, .024f, 12, 0xE3B848, cap = false)
                cyl(0f, -.095f, .02f, .068f, .01f, .075f, 10, 0xE3B848, topColor = 0xF7D86E)
                box(-.015f, -.09f, -.115f, .015f, .025f, .05f, 0xE3B848)
                box(-.015f, -.24f, -.135f, .015f, .015f, -.105f, 0x7B45A8)
                push(); translate(0f, -.2f, .125f); rotX(50f)
                cyl(0f, 0f, 0f, .028f, .018f, .29f, 8, 0x8E52BD)
                cyl(0f, .28f, 0f, .018f, .052f, .048f, 6, 0xF0C954, topColor = 0xFFE484)
                pop()
            }
            ToolVariant.GODDESS -> {
                cyl(0f, -.34f, .02f, .132f, .12f, .24f, 14, 0x50BFE6, topColor = 0xA2E8FF, cTop = 0xDFF9FF)
                cyl(0f, -.33f, .02f, .136f, .134f, .026f, 14, 0xEFC244, cap = false)
                cyl(0f, -.12f, .02f, .124f, .124f, .024f, 14, 0xEFC244, cap = false)
                cyl(0f, -.105f, .02f, .098f, .098f, .02f, 12, 0x2B8AFF)
                sphere(0f, -.07f, .02f, .024f, .028f, .024f, 8, 5, 0x54D8FF)
                for (sx in floatArrayOf(-1f, 1f)) {
                    tri(sx * .128f, -.22f, .02f, sx * .19f, -.13f, -.02f, sx * .13f, -.16f, .06f, 0xF7D560)
                }
                box(-.015f, -.1f, -.11f, .015f, .025f, .095f, 0xEFC244)
                box(-.015f, -.25f, -.13f, .015f, .015f, -.1f, 0xEFC244)
                push(); translate(0f, -.21f, .13f); rotX(56f)
                cyl(0f, 0f, 0f, .028f, .019f, .3f, 10, 0xEFC244, topColor = 0xFFE484)
                cyl(0f, .29f, 0f, .02f, .056f, .05f, 12, 0xFFE484, topColor = 0xFFF3B8)
                pop()
            }
            ToolVariant.NORMAL -> {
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
        }
    }

    fun seedBag() = MeshBuilder().apply {
        sphere(0f, -.1f, .04f, .092f, .115f, .082f, 10, 6, 0xCFA96C, 0xA6834A)
        box(-.045f, -.14f, .11f, .045f, -.06f, .126f, 0xF2EBDD)
        sphere(0f, -.1f, .128f, .02f, .024f, .008f, 6, 3, 0x5CA148)
        cyl(0f, .0f, .04f, .036f, .052f, .055f, 8, 0x8E6A44)
        cyl(0f, .005f, .04f, .042f, .042f, .018f, 8, 0xB8382C, cap = false)
    }

    fun pickaxe(variant: ToolVariant = ToolVariant.NORMAL) = MeshBuilder().apply {
        when (variant) {
            ToolVariant.LIGHT -> {
                cyl(0f, -.7f, 0f, .017f, .019f, .85f, 7, 0xC9A06C, topColor = 0xDFB985)
                cyl(0f, -.04f, 0f, .022f, .022f, .15f, 7, 0x3B6EA8, cap = false)
                box(-.032f, -.77f, -.038f, .032f, -.69f, .038f, 0x5C82AD)
                push(); translate(0f, -.725f, .025f); rotX(-76f)
                cyl(0f, 0f, 0f, .028f, 0f, .28f, 6, 0x6F9ED1, cTop = 0xD6EBFF)
                pop()
                push(); translate(0f, -.725f, -.025f); rotX(76f)
                cyl(0f, 0f, 0f, .026f, 0f, .22f, 6, 0x6F9ED1, cTop = 0xD6EBFF)
                pop()
            }
            ToolVariant.HEAVY -> {
                cyl(0f, -.72f, 0f, .024f, .026f, .89f, 8, 0x5C381F, topColor = 0x73492C)
                cyl(0f, .14f, 0f, .029f, .029f, .05f, 8, 0x8C552D)
                box(-.048f, -.8f, -.055f, .048f, -.665f, .055f, 0x784A28)
                push(); translate(0f, -.72f, .04f); rotX(-78f)
                cyl(0f, 0f, 0f, .044f, .005f, .3f, 7, 0x5A6068, cTop = 0xD8DFE6)
                pop()
                box(-.046f, -.775f, -.18f, .046f, -.665f, -.04f, 0x5A6068, 0x9AA2AB)
            }
            ToolVariant.WEIRD -> {
                cyl(0f, -.7f, 0f, .02f, .022f, .87f, 8, 0x6B3A78, topColor = 0x884C96)
                sphere(0f, .165f, 0f, .032f, .032f, .032f, 7, 5, 0xE3B848)
                box(-.04f, -.78f, -.046f, .04f, -.68f, .046f, 0xD9B043)
                push(); translate(0f, -.72f, .03f); rotX(-74f)
                cyl(0f, 0f, 0f, .038f, 0f, .28f, 5, 0x9B4DE0, cTop = 0xF0CCFF)
                pop()
                push(); translate(0f, -.72f, -.03f); rotX(82f)
                cyl(0f, 0f, 0f, .034f, .01f, .2f, 6, 0xE3B848, cTop = 0xFFF0A8)
                pop()
            }
            ToolVariant.GODDESS -> {
                cyl(0f, -.71f, 0f, .021f, .023f, .88f, 8, 0xF0EADC, topColor = 0xFFFCF5)
                cyl(0f, .04f, 0f, .026f, .026f, .04f, 8, 0xEFC244, cap = false)
                sphere(0f, .17f, 0f, .03f, .035f, .03f, 7, 5, 0xEFC244)
                box(-.044f, -.785f, -.048f, .044f, -.675f, .048f, 0xEFC244)
                sphere(-.045f, -.73f, 0f, .014f, .02f, .02f, 6, 4, 0x2B8AFF)
                sphere(.045f, -.73f, 0f, .014f, .02f, .02f, 6, 4, 0x2B8AFF)
                push(); translate(0f, -.72f, .032f); rotX(-78f)
                cyl(0f, 0f, 0f, .038f, 0f, .29f, 8, 0x4CC4F0, cTop = 0xE8FCFF)
                pop()
                push(); translate(0f, -.72f, -.032f); rotX(78f)
                cyl(0f, 0f, 0f, .035f, 0f, .24f, 8, 0x4CC4F0, cTop = 0xE8FCFF)
                pop()
            }
            ToolVariant.NORMAL -> {
                cyl(0f, -.7f, 0f, .02f, .022f, .86f, 6, 0x8E6A44, topColor = 0xA67E54)
                box(-.038f, -.78f, -.045f, .038f, -.68f, .045f, 0x4E545A)
                push(); translate(0f, -.72f, .03f); rotX(-78f)
                cyl(0f, 0f, 0f, .035f, 0f, .27f, 6, 0x8A9198, cTop = 0xD0D6DC)
                pop()
                push(); translate(0f, -.72f, -.03f); rotX(78f)
                cyl(0f, 0f, 0f, .032f, 0f, .21f, 6, 0x8A9198, cTop = 0xD0D6DC)
                pop()
            }
        }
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

enum class FishVariant {
    CLASSIC, GOLDFISH, KOI, CATFISH, BLUEGILL, SALMON, AROWANA, EEL, KING,
    CLOWNFISH, SNAPPER, PUFFER, TUNA, MARLIN, SHARK, MANTA, ANGLER
}

/** Model ikan sungai & laut bervariasi; [FishVariant.CLASSIC] putih polos agar mendukung tint. */
fun fishModel(variant: FishVariant = FishVariant.CLASSIC) = MeshBuilder().apply {
    when (variant) {
        FishVariant.GOLDFISH -> {
            sphere(0f, 0f, .01f, .082f, .112f, .175f, 12, 7, 0xFF9429, 0xFFD578)
            tri(0f, 0f, -.145f, .04f, .135f, -.295f, 0f, .02f, -.22f, 0xFFB347)
            tri(0f, 0f, -.145f, -.04f, .135f, -.295f, 0f, .02f, -.22f, 0xFFB347)
            tri(0f, 0f, -.145f, .04f, -.135f, -.295f, 0f, -.02f, -.22f, 0xFFE09E)
            tri(0f, 0f, -.145f, -.04f, -.135f, -.295f, 0f, -.02f, -.22f, 0xFFE09E)
            tri(0f, .095f, .02f, 0f, .175f, -.07f, 0f, .085f, -.11f, 0xFFB84D)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .074f, -.015f, .04f, sx * .132f, -.065f, -.04f, sx * .072f, -.05f, -.05f, 0xFFE09E)
                sphere(sx * .058f, .036f, .112f, .024f, .024f, .018f, 6, 4, 0xFAFAFA)
                sphere(sx * .064f, .036f, .12f, .015f, .015f, .011f, 5, 3, 0x1A1412)
            }
        }
        FishVariant.KOI -> {
            sphere(0f, 0f, 0f, .068f, .096f, .23f, 12, 7, 0xFAF8F2, 0xE3DFD5)
            sphere(0f, .06f, .06f, .048f, .045f, .082f, 8, 5, 0xE53928)
            sphere(-.015f, .052f, -.065f, .042f, .042f, .07f, 8, 5, 0xE53928)
            sphere(.028f, .045f, -.02f, .024f, .024f, .032f, 6, 4, 0x262428)
            tri(0f, 0f, -.2f, 0f, .125f, -.35f, 0f, 0f, -.27f, 0xF2EEE6)
            tri(0f, 0f, -.2f, 0f, 0f, -.27f, 0f, -.125f, -.35f, 0xE53928)
            tri(0f, .08f, .01f, 0f, .155f, -.09f, 0f, .075f, -.13f, 0xF5F2EA)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .06f, -.01f, .05f, sx * .122f, -.05f, -.03f, sx * .06f, -.04f, -.05f, 0xF5F2EA)
                cyl(sx * .022f, .005f, .225f, .005f, .002f, .045f, 5, 0xE53928)
                sphere(sx * .048f, .03f, .148f, .019f, .019f, .015f, 6, 4, 0xFAFAFA)
                sphere(sx * .052f, .03f, .155f, .012f, .012f, .009f, 5, 3, 0x1A1412)
            }
        }
        FishVariant.CATFISH -> {
            sphere(0f, 0f, 0f, .092f, .072f, .235f, 12, 7, 0x526152, 0x9AA38E)
            sphere(0f, .01f, .13f, .078f, .048f, .095f, 10, 5, 0x455246, 0x88917D)
            tri(0f, 0f, -.2f, 0f, .085f, -.34f, 0f, 0f, -.33f, 0x455246)
            tri(0f, 0f, -.2f, 0f, 0f, -.33f, 0f, -.085f, -.34f, 0x627060)
            tri(0f, .065f, .02f, 0f, .11f, -.14f, 0f, .055f, -.18f, 0x455246)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .085f, -.01f, .04f, sx * .145f, -.04f, -.04f, sx * .082f, -.03f, -.05f, 0x6C7A6A)
                push(); translate(sx * .048f, -.005f, .21f); rotZ(-sx * 68f); rotX(18f)
                cyl(0f, 0f, 0f, .006f, .002f, .11f, 5, 0x353E35)
                pop()
                push(); translate(sx * .034f, -.022f, .2f); rotZ(-sx * 45f); rotX(35f)
                cyl(0f, 0f, 0f, .005f, .002f, .085f, 5, 0x727D6E)
                pop()
                sphere(sx * .056f, .026f, .152f, .016f, .016f, .012f, 6, 4, 0xF2E8C4)
                sphere(sx * .059f, .026f, .158f, .01f, .01f, .008f, 5, 3, 0x1A1412)
            }
        }
        FishVariant.BLUEGILL -> {
            sphere(0f, 0f, 0f, .056f, .125f, .185f, 12, 7, 0x3882C4, 0xF29F3D)
            tri(0f, 0f, -.16f, 0f, .11f, -.29f, 0f, 0f, -.23f, 0x5CA4E2)
            tri(0f, 0f, -.16f, 0f, 0f, -.23f, 0f, -.11f, -.29f, 0x3882C4)
            tri(0f, .105f, .03f, 0f, .175f, -.08f, 0f, .09f, -.13f, 0x2C6BA3)
            for (sx in floatArrayOf(-1f, 1f)) {
                sphere(sx * .048f, .005f, .065f, .012f, .02f, .018f, 6, 4, 0x1B2B48)
                tri(sx * .05f, -.015f, .03f, sx * .108f, -.055f, -.04f, sx * .05f, -.045f, -.05f, 0x7BC2F5)
                sphere(sx * .042f, .036f, .12f, .019f, .019f, .014f, 6, 4, 0xFAFAFA)
                sphere(sx * .046f, .036f, .126f, .012f, .012f, .009f, 5, 3, 0x1A1412)
            }
        }
        FishVariant.SALMON -> {
            sphere(0f, 0f, 0f, .064f, .098f, .24f, 12, 7, 0x4D7E8A, 0xE8EEF0)
            tri(0f, 0f, -.21f, 0f, .118f, -.35f, 0f, 0f, -.27f, 0x4D7E8A)
            tri(0f, 0f, -.21f, 0f, 0f, -.27f, 0f, -.118f, -.35f, 0x3B6570)
            tri(0f, .085f, .01f, 0f, .16f, -.08f, 0f, .08f, -.11f, 0x6296A3)
            tri(0f, .065f, -.13f, 0f, .105f, -.17f, 0f, .055f, -.18f, 0x4D7E8A)
            for (sx in floatArrayOf(-1f, 1f)) {
                sphere(sx * .052f, .005f, .01f, .016f, .022f, .145f, 8, 4, 0xF28B78)
                tri(sx * .056f, -.015f, .04f, sx * .115f, -.055f, -.04f, sx * .056f, -.045f, -.05f, 0xD4DEE2)
                sphere(sx * .044f, .03f, .158f, .018f, .018f, .014f, 6, 4, 0xFAFAFA)
                sphere(sx * .048f, .03f, .164f, .011f, .011f, .008f, 5, 3, 0x1A1412)
            }
        }
        FishVariant.PUFFER -> {
            sphere(0f, 0f, 0f, .116f, .116f, .135f, 14, 9, 0xF4C458, 0xFFF3D4)
            cyl(0f, .11f, 0f, .014f, 0f, .036f, 6, 0xD4962C)
            cyl(0f, .08f, -.075f, .014f, 0f, .036f, 6, 0xD4962C)
            tri(0f, 0f, -.125f, 0f, .075f, -.23f, 0f, 0f, -.21f, 0xF7D57C)
            tri(0f, 0f, -.125f, 0f, 0f, -.21f, 0f, -.075f, -.23f, 0xFFE8A8)
            sphere(0f, -.018f, .134f, .022f, .014f, .014f, 6, 4, 0xE87B88)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .105f, -.01f, .02f, sx * .155f, -.035f, -.03f, sx * .105f, -.04f, -.04f, 0xFFE8A8)
                push(); translate(sx * .11f, .02f, -.02f); rotZ(-sx * 90f)
                cyl(0f, 0f, 0f, .014f, 0f, .036f, 6, 0xD4962C)
                pop()
                push(); translate(sx * .085f, -.06f, .01f); rotZ(-sx * 125f)
                cyl(0f, 0f, 0f, .013f, 0f, .032f, 6, 0xE8D49C)
                pop()
                sphere(sx * .068f, .042f, .095f, .024f, .024f, .018f, 7, 4, 0xFAFAFA)
                sphere(sx * .074f, .042f, .103f, .015f, .015f, .011f, 5, 3, 0x1A1412)
                sphere(sx * .085f, .005f, .085f, .024f, .016f, .014f, 6, 3, 0xF5A3AE)
            }
        }
        FishVariant.KING -> {
            sphere(0f, 0f, 0f, .072f, .112f, .255f, 14, 8, 0x24468C, 0x70B8FF)
            tri(0f, 0f, -.22f, 0f, .145f, -.4f, 0f, 0f, -.3f, 0xF0C243)
            tri(0f, 0f, -.22f, 0f, 0f, -.3f, 0f, -.145f, -.4f, 0xD93B3B)
            tri(0f, .095f, .06f, 0f, .2f, -.05f, 0f, .09f, -.11f, 0xF0C243)
            tri(0f, .085f, -.08f, 0f, .165f, -.17f, 0f, .07f, -.2f, 0xF7D86E)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .066f, -.01f, .05f, sx * .148f, -.068f, -.06f, sx * .064f, -.05f, -.07f, 0xF0C243)
                sphere(sx * .052f, .036f, .165f, .022f, .022f, .016f, 6, 4, 0xFFF6D6)
                sphere(sx * .056f, .036f, .172f, .014f, .014f, .01f, 5, 3, 0x162447)
            }
        }
        FishVariant.AROWANA -> {
            sphere(0f, 0f, 0f, .056f, .092f, .255f, 12, 7, 0xE8B43C, 0xFBE394)
            box(-.02f, .014f, .205f, .02f, .042f, .265f, 0xD89624, 0xF0C243)
            tri(0f, 0f, -.22f, 0f, .115f, -.355f, 0f, 0f, -.285f, 0xD93829)
            tri(0f, 0f, -.22f, 0f, 0f, -.285f, 0f, -.115f, -.355f, 0xF06B2E)
            tri(0f, .072f, -.05f, 0f, .145f, -.18f, 0f, .065f, -.21f, 0xE85A2A)
            tri(0f, -.068f, -.04f, 0f, -.135f, -.18f, 0f, -.058f, -.21f, 0xF07D35)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .05f, -.02f, .06f, sx * .125f, -.075f, -.05f, sx * .048f, -.055f, -.06f, 0xF5B841)
                push(); translate(sx * .016f, .018f, .26f); rotX(58f); rotZ(-sx * 24f)
                cyl(0f, 0f, 0f, .005f, .0015f, .052f, 5, 0xE85A2A)
                pop()
                sphere(sx * .044f, .032f, .165f, .018f, .018f, .014f, 6, 4, 0xFFF6D6)
                sphere(sx * .048f, .032f, .171f, .011f, .011f, .009f, 5, 3, 0x1A1412)
            }
        }
        FishVariant.EEL -> {
            sphere(0f, .01f, .145f, .048f, .046f, .095f, 10, 6, 0x45563E, 0x9AA688)
            sphere(-.024f, .005f, .04f, .045f, .044f, .095f, 10, 6, 0x4B5D43, 0x9AA688)
            sphere(.022f, 0f, -.07f, .04f, .04f, .095f, 10, 6, 0x4B5D43, 0x9AA688)
            sphere(-.012f, -.004f, -.17f, .032f, .034f, .085f, 9, 5, 0x45563E, 0x8D997B)
            tri(-.012f, 0f, -.22f, -.012f, .068f, -.32f, -.012f, 0f, -.34f, 0x627356)
            tri(-.012f, 0f, -.22f, -.012f, 0f, -.34f, -.012f, -.068f, -.32f, 0x76876A)
            tri(-.02f, .042f, .05f, .018f, .078f, -.08f, .012f, .034f, -.17f, 0x5D6E52)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .04f, -.005f, .09f, sx * .076f, -.024f, .03f, sx * .038f, -.02f, .02f, 0x76876A)
                sphere(sx * .034f, .026f, .19f, .013f, .013f, .011f, 5, 3, 0xF7DC6F)
                sphere(sx * .037f, .026f, .195f, .008f, .008f, .007f, 4, 3, 0x1A1412)
            }
        }
        FishVariant.CLOWNFISH -> {
            sphere(0f, 0f, 0f, .072f, .105f, .185f, 12, 7, 0xFF6B1A, 0xFF9A4D)
            sphere(0f, 0f, .075f, .068f, .098f, .022f, 10, 6, 0x1E1815)
            sphere(0f, 0f, .075f, .071f, .101f, .015f, 10, 6, 0xFFFFFF)
            sphere(0f, 0f, -.008f, .074f, .107f, .026f, 10, 6, 0x1E1815)
            sphere(0f, 0f, -.008f, .077f, .11f, .019f, 10, 6, 0xFFFFFF)
            sphere(0f, 0f, -.105f, .056f, .082f, .02f, 10, 6, 0x1E1815)
            sphere(0f, 0f, -.105f, .059f, .085f, .014f, 10, 6, 0xFFFFFF)
            tri(0f, 0f, -.155f, 0f, .1f, -.275f, 0f, 0f, -.25f, 0xFF7B29)
            tri(0f, 0f, -.155f, 0f, 0f, -.25f, 0f, -.1f, -.275f, 0x1E1815)
            tri(0f, .09f, .02f, 0f, .165f, -.06f, 0f, .08f, -.1f, 0xFF7B29)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .064f, -.012f, .04f, sx * .12f, -.05f, -.03f, sx * .062f, -.04f, -.04f, 0xFF9A4D)
                sphere(sx * .052f, .034f, .118f, .021f, .021f, .016f, 6, 4, 0xFAFAFA)
                sphere(sx * .056f, .034f, .125f, .013f, .013f, .01f, 5, 3, 0x1A1412)
            }
        }
        FishVariant.SNAPPER -> {
            sphere(0f, 0f, 0f, .062f, .128f, .205f, 12, 7, 0xE03E36, 0xF7A49B)
            tri(0f, 0f, -.175f, 0f, .128f, -.32f, 0f, 0f, -.245f, 0xE03E36)
            tri(0f, 0f, -.175f, 0f, 0f, -.245f, 0f, -.128f, -.32f, 0xC72C26)
            tri(0f, .108f, .04f, 0f, .188f, -.07f, 0f, .09f, -.13f, 0xEB5E4B)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .054f, -.015f, .04f, sx * .118f, -.058f, -.04f, sx * .052f, -.048f, -.05f, 0xF58478)
                sphere(sx * .046f, .038f, .132f, .021f, .021f, .015f, 6, 4, 0xFFE082)
                sphere(sx * .05f, .038f, .138f, .013f, .013f, .01f, 5, 3, 0x1A1412)
            }
        }
        FishVariant.TUNA -> {
            sphere(0f, 0f, 0f, .08f, .112f, .25f, 14, 8, 0x1A3A6C, 0xDCE6F2)
            tri(0f, 0f, -.22f, 0f, .155f, -.355f, 0f, 0f, -.28f, 0x1A3A6C)
            tri(0f, 0f, -.22f, 0f, 0f, -.28f, 0f, -.155f, -.355f, 0x142C52)
            tri(0f, .092f, .04f, 0f, .18f, -.05f, 0f, .085f, -.09f, 0x264D8A)
            tri(0f, .068f, -.1f, 0f, .132f, -.15f, 0f, .052f, -.16f, 0xF2C94C)
            for (fz in floatArrayOf(-.175f, -.205f)) {
                tri(0f, .045f, fz, 0f, .072f, fz - .02f, 0f, .034f, fz - .025f, 0xF2C94C)
                tri(0f, -.042f, fz, 0f, -.068f, fz - .02f, 0f, -.032f, fz - .025f, 0xF2C94C)
            }
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .072f, -.01f, .06f, sx * .15f, -.065f, -.06f, sx * .07f, -.048f, -.07f, 0x2B5494)
                sphere(sx * .058f, .032f, .165f, .02f, .02f, .015f, 6, 4, 0xFAFAFA)
                sphere(sx * .062f, .032f, .172f, .013f, .013f, .01f, 5, 3, 0x162447)
            }
        }
        FishVariant.MARLIN -> {
            sphere(0f, 0f, -.02f, .066f, .105f, .235f, 14, 7, 0x1E5099, 0xD8E8F8)
            push(); translate(0f, .008f, .195f); rotX(90f)
            cyl(0f, 0f, 0f, .022f, .003f, .17f, 8, 0x16386B, cTop = 0x3B6EB5)
            pop()
            tri(0f, .085f, .09f, 0f, .225f, -.04f, 0f, .075f, -.1f, 0x2C6EC8)
            tri(0f, .075f, -.04f, 0f, .165f, -.13f, 0f, .062f, -.15f, 0x1E5099)
            tri(0f, 0f, -.22f, 0f, .155f, -.36f, 0f, 0f, -.275f, 0x1E5099)
            tri(0f, 0f, -.22f, 0f, 0f, -.275f, 0f, -.155f, -.36f, 0x163C75)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .058f, -.012f, .04f, sx * .145f, -.065f, -.07f, sx * .056f, -.046f, -.08f, 0x2C6EC8)
                sphere(sx * .048f, .032f, .135f, .018f, .018f, .014f, 6, 4, 0xFAFAFA)
                sphere(sx * .052f, .032f, .141f, .011f, .011f, .009f, 5, 3, 0x14223D)
            }
        }
        FishVariant.SHARK -> {
            sphere(0f, 0f, 0f, .078f, .102f, .265f, 14, 8, 0x5B7288, 0xEDF2F7)
            sphere(0f, .005f, .18f, .052f, .056f, .105f, 10, 6, 0x5B7288, 0xEDF2F7)
            tri(0f, .085f, .05f, 0f, .235f, -.07f, 0f, .08f, -.1f, 0x4B6075)
            tri(0f, .052f, -.14f, 0f, .105f, -.185f, 0f, .042f, -.195f, 0x4B6075)
            tri(0f, 0f, -.23f, 0f, .165f, -.39f, 0f, 0f, -.3f, 0x4B6075)
            tri(0f, 0f, -.23f, 0f, 0f, -.3f, 0f, -.105f, -.34f, 0x7B91A6)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .07f, -.015f, .06f, sx * .165f, -.072f, -.06f, sx * .068f, -.052f, -.07f, 0x5B7288)
                for (gz in floatArrayOf(.105f, .088f, .071f)) {
                    box(sx * .066f - .004f, -.014f, gz - .004f, sx * .066f + .004f, .022f, gz + .004f, 0x2A3642)
                }
                sphere(sx * .048f, .028f, .195f, .016f, .016f, .012f, 6, 4, 0x161C24)
                sphere(sx * .051f, .031f, .201f, .006f, .006f, .005f, 4, 3, 0xFFFFFF)
            }
        }
        FishVariant.MANTA -> {
            sphere(0f, 0f, .02f, .148f, .044f, .165f, 12, 6, 0x28435E, 0xF2F6FA)
            push(); translate(0f, 0f, -.125f); rotX(-90f)
            cyl(0f, 0f, 0f, .018f, .003f, .25f, 6, 0x28435E)
            pop()
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .105f, .012f, .11f, sx * .345f, .026f, -.04f, sx * .105f, -.004f, -.11f, 0x28435E)
                tri(sx * .105f, -.012f, .1f, sx * .345f, .018f, -.04f, sx * .105f, -.018f, -.11f, 0xE8EFF5)
                push(); translate(sx * .055f, -.004f, .16f); rotX(85f); rotZ(-sx * 16f)
                cyl(0f, 0f, 0f, .018f, .008f, .058f, 6, 0x28435E)
                pop()
                sphere(sx * .095f, .022f, .12f, .015f, .014f, .014f, 5, 4, 0x141C24)
                sphere(sx * .1f, .024f, .126f, .006f, .006f, .005f, 4, 3, 0xFFFFFF)
            }
        }
        FishVariant.ANGLER -> {
            sphere(0f, 0f, -.02f, .108f, .112f, .145f, 12, 8, 0x3B2B5E, 0x5C4B85)
            box(-.072f, -.068f, .055f, .072f, -.022f, .136f, 0x4D3B75, 0x624D92)
            for (tx in floatArrayOf(-.048f, -.024f, 0f, .024f, .048f)) {
                cyl(tx, -.024f, .126f, .008f, .001f, .024f, 5, 0xFAFAFA)
            }
            push(); translate(0f, .09f, .03f); rotX(48f)
            cyl(0f, 0f, 0f, .007f, .004f, .135f, 6, 0x7E68B0)
            pop()
            push(); translate(0f, .175f, .125f); rotX(118f)
            cyl(0f, 0f, 0f, .005f, .003f, .1f, 6, 0x7E68B0)
            pop()
            sphere(0f, .128f, .212f, .028f, .028f, .028f, 8, 6, 0x8EF9FF, 0xFFF39C)
            tri(0f, 0f, -.14f, 0f, .088f, -.255f, 0f, 0f, -.225f, 0x5C4B85)
            tri(0f, 0f, -.14f, 0f, 0f, -.225f, 0f, -.088f, -.255f, 0x45356B)
            for (sx in floatArrayOf(-1f, 1f)) {
                tri(sx * .098f, -.015f, .02f, sx * .148f, -.045f, -.04f, sx * .095f, -.045f, -.05f, 0x6C5999)
                sphere(sx * .065f, .036f, .088f, .022f, .022f, .016f, 6, 4, 0xFFF08A)
                sphere(sx * .07f, .036f, .096f, .012f, .012f, .009f, 5, 3, 0x1A1412)
            }
        }
        FishVariant.CLASSIC -> {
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
    }
}

fun bobberModel() = MeshBuilder().apply {
    sphere(0f, 0f, 0f, .07f, .072f, .07f, 12, 7, 0xE53935, 0xF7F3EA)
    cyl(0f, -.004f, 0f, .072f, .072f, .012f, 12, 0xD9B44A, cap = false)
    cyl(0f, .05f, 0f, .012f, .009f, .11f, 6, 0xF7F3EA, cTop = 0xFFC107)
}

/** Pelana dan selimutnya, diletakkan di punggung kuda saat ditunggangi. */
fun saddleModel() = MeshBuilder().apply {
    box(-.285f, 1.15f, -.32f, .285f, 1.28f, .21f, 0x9E2C22, 0xB8382C)
    box(-.29f, 1.145f, -.325f, .29f, 1.175f, .215f, 0xD9B44A)
    box(-.2f, 1.26f, -.24f, .2f, 1.38f, .14f, 0x6B381C, 0x8A4E2A)
    box(-.14f, 1.36f, -.25f, .14f, 1.45f, -.16f, 0x5A2E16)
    box(-.07f, 1.37f, .09f, .07f, 1.5f, .17f, 0x5A2E16, 0x733D1F)
    sphere(0f, 1.51f, .13f, .042f, .028f, .038f, 6, 4, 0xD9B44A)
    for (sx in floatArrayOf(-1f, 1f)) {
        box(sx * .275f - .016f, .84f, -.07f, sx * .275f + .016f, 1.25f, -.025f, 0x3A2A1E)
        box(sx * .275f - .05f, .8f, -.105f, sx * .275f + .05f, .845f, .005f, 0x9AA1A8)
        box(sx * .275f - .032f, .81f, -.085f, sx * .275f + .032f, .835f, -.015f, 0x241913)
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

// ---------------------------------------------------------------- tanaman & buah

enum class CropKind { TURNIP, CARROT, TOMATO, CORN, EGGPLANT, STRAWBERRY, PUMPKIN, WATERMELON }
enum class FruitKind { APPLE, ORANGE, GRAPE, BANANA, PEACH, PINEAPPLE }
enum class TreeKind { APPLE_TREE, ORANGE_TREE, PEACH_TREE, BANANA_TREE, GRAPE_VINE }

object CropModel {
    private fun MeshBuilder.soilMound(stage: Int) {
        val soilDark = if (stage == 0) 0x52341D else 0x5C3C22
        val soilTop = if (stage == 0) 0x694326 else 0x744D2D
        cyl(0f, 0f, 0f, .22f, .185f, .042f, 12, soilDark, cTop = soilTop)
        sphere(0f, .036f, 0f, .155f, .03f, .155f, 10, 4, soilTop, shade(soilTop, 1.08f))
        for (i in 0 until 5) {
            val a = (i / 5f) * kotlin.math.PI.toFloat() * 2f + .4f
            sphere(kotlin.math.cos(a) * .15f, .024f, kotlin.math.sin(a) * .15f, .034f, .02f, .03f, 5, 3, soilDark)
        }
    }

    fun crop(kind: CropKind = CropKind.TURNIP, stage: Int = 3) = MeshBuilder().apply {
        val st = stage.coerceIn(0, 3)
        soilMound(st)
        val leaf = 0x4B9E38
        val leafHi = 0x6BC44B
        val leafDark = 0x347526
        val stem = 0x569638

        // Fase 0: Belum ada apa2 (tanah gembur kosong beralur)
        if (st == 0) {
            for (zOff in floatArrayOf(-.075f, 0f, .075f)) {
                box(-.125f, .038f, zOff - .018f, .125f, .052f, zOff + .018f, 0x4B2F19, 0x623F24)
            }
            return@apply
        }

        // Fase 1: Tumbuh dikit (kecambah / tunas muda)
        if (st == 1) {
            when (kind) {
                CropKind.CORN -> {
                    for (sp in arrayOf(floatArrayOf(-.014f, 14f), floatArrayOf(.014f, -18f))) {
                        push(); translate(sp[0], .045f, 0f); rotZ(sp[1])
                        cyl(0f, 0f, 0f, .012f, .004f, .115f, 5, leaf, cTop = leafHi)
                        pop()
                    }
                }
                CropKind.TURNIP, CropKind.CARROT -> {
                    for (i in 0 until 3) {
                        val a = (i / 3f) * kotlin.math.PI.toFloat() * 2f + .3f
                        push(); translate(kotlin.math.cos(a) * .012f, .05f, kotlin.math.sin(a) * .012f)
                        rotX(kotlin.math.sin(a) * 38f); rotZ(-kotlin.math.cos(a) * 38f)
                        sphere(0f, .042f, 0f, .018f, .042f, .012f, 6, 4, leaf, leafHi)
                        pop()
                    }
                }
                else -> {
                    cyl(0f, .04f, 0f, .013f, .01f, .08f, 6, stem, cTop = leafHi)
                    for (sx in floatArrayOf(-1f, 1f)) {
                        push(); translate(sx * .01f, .11f, 0f); rotZ(-sx * 48f)
                        sphere(0f, .036f, 0f, .02f, .042f, .026f, 6, 4, leaf, leafHi)
                        pop()
                    }
                }
            }
            return@apply
        }

        // Fase 2: Tumbuh dewasa (tanaman rimbun/berbunga, belum berbuah)
        if (st == 2) {
            when (kind) {
                CropKind.TURNIP -> {
                    for (i in 0 until 5) {
                        val a = (i / 5f) * kotlin.math.PI.toFloat() * 2f + .2f
                        push(); translate(kotlin.math.cos(a) * .022f, .055f, kotlin.math.sin(a) * .022f)
                        rotX(kotlin.math.sin(a) * 36f); rotZ(-kotlin.math.cos(a) * 36f)
                        cyl(0f, 0f, 0f, .012f, .009f, .068f, 5, stem)
                        sphere(0f, .105f, 0f, .04f, .068f, .014f, 6, 4, leaf, leafHi)
                        pop()
                    }
                }
                CropKind.CARROT -> {
                    for (i in 0 until 6) {
                        val a = (i / 6f) * kotlin.math.PI.toFloat() * 2f
                        push(); translate(kotlin.math.cos(a) * .015f, .055f, kotlin.math.sin(a) * .015f)
                        rotX(kotlin.math.sin(a) * 28f); rotZ(-kotlin.math.cos(a) * 28f)
                        cyl(0f, 0f, 0f, .008f, .005f, .125f, 5, leaf, cTop = leafHi)
                        sphere(0f, .135f, 0f, .03f, .052f, .015f, 6, 4, leafHi, leaf)
                        pop()
                    }
                }
                CropKind.TOMATO -> {
                    cyl(-.075f, .03f, -.05f, .013f, .011f, .42f, 6, 0x8A623C)
                    cyl(.075f, .03f, -.05f, .013f, .011f, .42f, 6, 0x8A623C)
                    box(-.095f, .24f, -.06f, .095f, .262f, -.04f, 0x755130)
                    box(-.095f, .39f, -.06f, .095f, .412f, -.04f, 0x755130)
                    cyl(0f, .04f, 0f, .02f, .013f, .33f, 7, leafDark, cTop = leaf)
                    for (i in 0 until 6) {
                        val a = i * 1.9f
                        val yy = .13f + (i % 4) * .062f
                        push(); translate(kotlin.math.cos(a) * .026f, yy, kotlin.math.sin(a) * .026f)
                        rotX(kotlin.math.sin(a) * 52f); rotZ(-kotlin.math.cos(a) * 52f)
                        sphere(0f, .05f, 0f, .04f, .054f, .015f, 6, 4, leaf, leafHi)
                        pop()
                    }
                    for (fl in arrayOf(
                        floatArrayOf(-.06f, .22f, .065f),
                        floatArrayOf(.065f, .29f, .05f),
                        floatArrayOf(.01f, .36f, -.03f)
                    )) {
                        sphere(fl[0], fl[1], fl[2], .018f, .018f, .018f, 5, 3, 0xF7E159)
                    }
                }
                CropKind.CORN -> {
                    cyl(0f, .04f, 0f, .025f, .015f, .41f, 7, stem, cTop = leafHi)
                    for (i in 0 until 5) {
                        val a = i * 1.45f
                        val yy = .13f + i * .054f
                        push(); translate(kotlin.math.cos(a) * .022f, yy, kotlin.math.sin(a) * .022f)
                        rotX(kotlin.math.sin(a) * 54f); rotZ(-kotlin.math.cos(a) * 54f)
                        sphere(0f, .085f, 0f, .022f, .095f, .012f, 6, 4, leaf, leafHi)
                        pop()
                    }
                }
                CropKind.EGGPLANT -> {
                    cyl(0f, .04f, 0f, .02f, .013f, .24f, 7, leafDark)
                    for (i in 0 until 6) {
                        val a = (i / 6f) * kotlin.math.PI.toFloat() * 2f + .3f
                        val yy = .15f + (i % 2) * .06f
                        push(); translate(kotlin.math.cos(a) * .028f, yy, kotlin.math.sin(a) * .028f)
                        rotX(kotlin.math.sin(a) * 48f); rotZ(-kotlin.math.cos(a) * 48f)
                        sphere(0f, .055f, 0f, .042f, .06f, .015f, 6, 4, leafDark, leaf)
                        pop()
                    }
                    for (fl in arrayOf(floatArrayOf(-.055f, .21f, .055f), floatArrayOf(.058f, .19f, .045f))) {
                        sphere(fl[0], fl[1], fl[2], .018f, .018f, .018f, 5, 3, 0xB884E6)
                    }
                }
                CropKind.STRAWBERRY -> {
                    for (i in 0 until 6) {
                        val a = (i / 6f) * kotlin.math.PI.toFloat() * 2f
                        push(); translate(kotlin.math.cos(a) * .032f, .06f, kotlin.math.sin(a) * .032f)
                        rotX(kotlin.math.sin(a) * 56f); rotZ(-kotlin.math.cos(a) * 56f)
                        sphere(0f, .055f, 0f, .04f, .06f, .015f, 6, 4, leaf, leafHi)
                        pop()
                    }
                    sphere(0f, .108f, 0f, .054f, .04f, .054f, 8, 5, leafHi)
                    for (fl in arrayOf(
                        floatArrayOf(-.065f, .115f, .06f),
                        floatArrayOf(.068f, .112f, .055f),
                        floatArrayOf(0f, .145f, -.045f)
                    )) {
                        sphere(fl[0], fl[1], fl[2], .02f, .009f, .02f, 6, 3, 0xFFFFFF)
                        sphere(fl[0], fl[1] + .006f, fl[2], .009f, .007f, .009f, 5, 3, 0xF5CC38)
                    }
                }
                CropKind.PUMPKIN, CropKind.WATERMELON -> {
                    for (i in 0 until 5) {
                        val a = (i / 5f) * kotlin.math.PI.toFloat() * 2f + .4f
                        push(); translate(kotlin.math.cos(a) * .06f, .065f, kotlin.math.sin(a) * .06f)
                        rotX(kotlin.math.sin(a) * 34f); rotZ(-kotlin.math.cos(a) * 34f)
                        sphere(0f, .024f, 0f, .056f, .016f, .052f, 7, 4, leafDark, leafHi)
                        pop()
                    }
                    sphere(-.045f, .1f, .04f, .022f, .018f, .022f, 6, 3, 0xF7C934)
                    sphere(.055f, .095f, -.025f, .02f, .016f, .02f, 6, 3, 0xF7C934)
                }
            }
            return@apply
        }

        when (kind) {
            CropKind.TURNIP -> {
                sphere(0f, .115f, 0f, .118f, .098f, .118f, 12, 7, 0xF2EFE4, 0xFDFCF7)
                sphere(0f, .165f, 0f, .096f, .044f, .096f, 10, 5, 0xD98FB0, 0xEBA7C4)
                for (i in 0 until 5) {
                    val a = (i / 5f) * kotlin.math.PI.toFloat() * 2f + .2f
                    push(); translate(kotlin.math.cos(a) * .028f, .195f, kotlin.math.sin(a) * .028f)
                    rotX(kotlin.math.sin(a) * 34f); rotZ(-kotlin.math.cos(a) * 34f)
                    cyl(0f, 0f, 0f, .013f, .01f, .075f, 5, stem)
                    sphere(0f, .115f, 0f, .042f, .072f, .015f, 7, 4, leaf, leafHi)
                    pop()
                }
            }
            CropKind.CARROT -> {
                cyl(0f, .025f, 0f, .044f, .072f, .095f, 10, 0xE86C1A, cTop = 0xF78631)
                sphere(0f, .118f, 0f, .072f, .028f, .072f, 10, 4, 0xF78631)
                for (i in 0 until 6) {
                    val a = (i / 6f) * kotlin.math.PI.toFloat() * 2f
                    push(); translate(kotlin.math.cos(a) * .018f, .135f, kotlin.math.sin(a) * .018f)
                    rotX(kotlin.math.sin(a) * 28f); rotZ(-kotlin.math.cos(a) * 28f)
                    cyl(0f, 0f, 0f, .009f, .005f, .135f, 5, leaf, cTop = leafHi)
                    sphere(0f, .145f, 0f, .032f, .056f, .016f, 6, 4, leafHi, leaf)
                    sphere(kotlin.math.cos(a + .5f) * .018f, .105f, kotlin.math.sin(a + .5f) * .018f, .024f, .034f, .014f, 5, 3, leaf)
                    pop()
                }
            }
            CropKind.TOMATO -> {
                cyl(-.075f, .03f, -.05f, .013f, .011f, .44f, 6, 0x8A623C)
                cyl(.075f, .03f, -.05f, .013f, .011f, .44f, 6, 0x8A623C)
                box(-.095f, .25f, -.06f, .095f, .272f, -.04f, 0x755130)
                box(-.095f, .41f, -.06f, .095f, .432f, -.04f, 0x755130)
                cyl(0f, .04f, 0f, .022f, .014f, .36f, 7, leafDark, cTop = leaf)
                for (i in 0 until 7) {
                    val a = i * 1.9f
                    val yy = .14f + (i % 4) * .068f
                    push(); translate(kotlin.math.cos(a) * .03f, yy, kotlin.math.sin(a) * .03f)
                    rotX(kotlin.math.sin(a) * 52f); rotZ(-kotlin.math.cos(a) * 52f)
                    sphere(0f, .055f, 0f, .044f, .058f, .016f, 6, 4, leaf, leafHi)
                    pop()
                }
                for (tm in arrayOf(
                    floatArrayOf(-.075f, .2f, .078f, .046f),
                    floatArrayOf(.078f, .27f, .068f, .048f),
                    floatArrayOf(-.062f, .34f, -.02f, .042f),
                    floatArrayOf(.058f, .16f, -.055f, .044f)
                )) {
                    val r = tm[3]
                    sphere(tm[0], tm[1], tm[2], r, r * .88f, r, 9, 6, 0xDC2B22, 0xF25244)
                    sphere(tm[0], tm[1] + r * .82f, tm[2], r * .42f, .01f, r * .42f, 6, 3, leafDark)
                }
                sphere(.025f, .39f, .05f, .016f, .016f, .016f, 5, 3, 0xF7E159)
            }
            CropKind.CORN -> {
                cyl(0f, .04f, 0f, .028f, .017f, .48f, 8, stem, cTop = leafHi)
                for (i in 0 until 5) {
                    val a = i * 1.45f
                    val yy = .14f + i * .06f
                    push(); translate(kotlin.math.cos(a) * .024f, yy, kotlin.math.sin(a) * .024f)
                    rotX(kotlin.math.sin(a) * 56f); rotZ(-kotlin.math.cos(a) * 56f)
                    sphere(0f, .09f, 0f, .024f, .105f, .012f, 6, 4, leaf, leafHi)
                    pop()
                }
                for (cob in arrayOf(floatArrayOf(1f, .23f, .025f, -34f), floatArrayOf(-1f, .31f, -.02f, 34f))) {
                    push(); translate(cob[0] * .022f, cob[1], cob[2]); rotZ(cob[3])
                    cyl(0f, 0f, 0f, .038f, .032f, .075f, 8, 0x7BC248)
                    cyl(0f, .055f, 0f, .03f, .022f, .095f, 8, 0xF0BE2E, cTop = 0xFAE06B)
                    sphere(0f, .15f, 0f, .022f, .02f, .022f, 6, 4, 0xFAE06B)
                    pop()
                }
                for (k in -1..1) {
                    push(); translate(0f, .5f, 0f); rotZ(k * 20f)
                    cyl(0f, 0f, 0f, .008f, .004f, .09f, 5, 0xD9B86C)
                    pop()
                }
            }
            CropKind.EGGPLANT -> {
                cyl(0f, .04f, 0f, .022f, .014f, .26f, 7, leafDark)
                for (i in 0 until 6) {
                    val a = (i / 6f) * kotlin.math.PI.toFloat() * 2f + .3f
                    val yy = .17f + (i % 2) * .07f
                    push(); translate(kotlin.math.cos(a) * .03f, yy, kotlin.math.sin(a) * .03f)
                    rotX(kotlin.math.sin(a) * 48f); rotZ(-kotlin.math.cos(a) * 48f)
                    sphere(0f, .06f, 0f, .046f, .065f, .016f, 6, 4, leafDark, leaf)
                    pop()
                }
                for (ep in arrayOf(
                    floatArrayOf(-.065f, .18f, .065f, 16f, 18f),
                    floatArrayOf(.068f, .21f, .045f, 12f, -16f),
                    floatArrayOf(0f, .16f, -.072f, -14f, 4f)
                )) {
                    push(); translate(ep[0], ep[1], ep[2]); rotX(ep[3]); rotZ(ep[4])
                    sphere(0f, -.055f, 0f, .042f, .068f, .042f, 8, 6, 0x552275, 0x7E3CA8)
                    cyl(0f, -.008f, 0f, .03f, .016f, .028f, 7, 0x3B6E28)
                    pop()
                }
            }
            CropKind.STRAWBERRY -> {
                for (i in 0 until 6) {
                    val a = (i / 6f) * kotlin.math.PI.toFloat() * 2f
                    push(); translate(kotlin.math.cos(a) * .035f, .065f, kotlin.math.sin(a) * .035f)
                    rotX(kotlin.math.sin(a) * 58f); rotZ(-kotlin.math.cos(a) * 58f)
                    sphere(0f, .06f, 0f, .044f, .064f, .016f, 6, 4, leaf, leafHi)
                    pop()
                }
                sphere(0f, .115f, 0f, .06f, .045f, .06f, 8, 5, leafHi)
                for (sb in arrayOf(
                    floatArrayOf(-.088f, .075f, .072f),
                    floatArrayOf(.086f, .08f, .068f),
                    floatArrayOf(.005f, .082f, .105f),
                    floatArrayOf(-.06f, .08f, -.078f),
                    floatArrayOf(.068f, .078f, -.072f)
                )) {
                    sphere(sb[0], sb[1], sb[2], .03f, .038f, .03f, 7, 5, 0xD9262E, 0xF2444D)
                    sphere(sb[0], sb[1] + .034f, sb[2], .022f, .008f, .022f, 6, 3, leafDark)
                }
                sphere(-.042f, .145f, .048f, .018f, .008f, .018f, 6, 3, 0xFFFFFF)
                sphere(-.042f, .15f, .048f, .008f, .006f, .008f, 5, 3, 0xF5CC38)
            }
            CropKind.PUMPKIN -> {
                for (lf in arrayOf(
                    floatArrayOf(-.125f, -.08f, 2.4f),
                    floatArrayOf(.128f, -.06f, .5f),
                    floatArrayOf(-.09f, .12f, 3.8f)
                )) {
                    push(); translate(lf[0], .065f, lf[1])
                    rotX(kotlin.math.sin(lf[2]) * 28f); rotZ(-kotlin.math.cos(lf[2]) * 28f)
                    sphere(0f, .018f, 0f, .062f, .014f, .056f, 7, 4, leafDark, leaf)
                    pop()
                }
                for (i in 0 until 6) {
                    val a = (i / 6f) * kotlin.math.PI.toFloat() * 2f
                    sphere(kotlin.math.cos(a) * .038f, .125f, kotlin.math.sin(a) * .038f, .092f, .088f, .092f, 8, 6, 0xE06A14, 0xF58E33)
                }
                push(); translate(0f, .2f, 0f); rotZ(-14f)
                cyl(0f, 0f, 0f, .024f, .014f, .068f, 7, 0x3B6E28, cTop = 0x568C38)
                pop()
            }
            CropKind.WATERMELON -> {
                for (lf in arrayOf(floatArrayOf(-.135f, .06f), floatArrayOf(.135f, -.05f), floatArrayOf(.02f, -.13f))) {
                    sphere(lf[0], .058f, lf[1], .056f, .014f, .048f, 7, 3, leafDark, leaf)
                }
                sphere(0f, .135f, 0f, .135f, .102f, .106f, 12, 7, 0x26632E, 0x357D3D)
                for (zOff in floatArrayOf(-.052f, 0f, .052f)) {
                    sphere(0f, .136f, zOff, .137f, .098f, .015f, 10, 5, 0x7AC75C)
                }
                push(); translate(-.125f, .155f, 0f); rotZ(52f)
                cyl(0f, 0f, 0f, .012f, .008f, .05f, 5, 0x457D2C)
                pop()
            }
        }
    }

    fun fruit(kind: FruitKind = FruitKind.APPLE) = MeshBuilder().apply {
        when (kind) {
            FruitKind.APPLE -> {
                sphere(-.022f, .088f, 0f, .082f, .088f, .086f, 10, 7, 0xC9221C, 0xEB4B3F)
                sphere(.022f, .088f, 0f, .082f, .088f, .086f, 10, 7, 0xC9221C, 0xEB4B3F)
                sphere(0f, .086f, .02f, .082f, .086f, .072f, 10, 6, 0xD62B24, 0xF25B4D)
                push(); translate(0f, .165f, 0f); rotZ(-12f)
                cyl(0f, 0f, 0f, .011f, .008f, .058f, 6, 0x5C3A1F)
                pop()
                push(); translate(.016f, .195f, 0f); rotZ(-56f)
                sphere(0f, .038f, 0f, .024f, .044f, .01f, 6, 4, 0x4CA338, 0x6EC752)
                pop()
            }
            FruitKind.ORANGE -> {
                sphere(0f, .092f, 0f, .095f, .092f, .095f, 12, 8, 0xE87B12, 0xFFA638)
                sphere(0f, .18f, 0f, .02f, .008f, .02f, 6, 3, 0x3B7328)
                cyl(0f, .18f, 0f, .009f, .007f, .036f, 5, 0x5C3A1F)
                push(); translate(.012f, .195f, 0f); rotZ(-52f)
                sphere(0f, .036f, 0f, .02f, .042f, .009f, 6, 4, 0x4CA338, 0x6EC752)
                pop()
            }
            FruitKind.GRAPE -> {
                cyl(0f, .18f, 0f, .012f, .009f, .075f, 6, 0x5E3B20)
                push(); translate(.02f, .205f, 0f); rotZ(-54f)
                sphere(0f, .04f, 0f, .036f, .046f, .01f, 6, 4, 0x4B9E38, 0x6AC24D)
                pop()
                for (b in arrayOf(
                    floatArrayOf(-.042f, .155f, .02f, .033f),
                    floatArrayOf(.042f, .155f, .02f, .033f),
                    floatArrayOf(0f, .16f, .046f, .033f),
                    floatArrayOf(0f, .158f, -.036f, .033f),
                    floatArrayOf(-.038f, .115f, -.015f, .032f),
                    floatArrayOf(.038f, .115f, -.015f, .032f),
                    floatArrayOf(-.02f, .112f, .038f, .032f),
                    floatArrayOf(.022f, .112f, .038f, .032f),
                    floatArrayOf(0f, .075f, .024f, .031f),
                    floatArrayOf(-.026f, .072f, -.018f, .03f),
                    floatArrayOf(.026f, .072f, -.018f, .03f),
                    floatArrayOf(0f, .035f, 0f, .03f)
                )) {
                    sphere(b[0], b[1], b[2], b[3], b[3], b[3], 7, 5, 0x642A87, 0x914CB8)
                }
            }
            FruitKind.BANANA -> {
                box(-.068f, .165f, -.02f, .068f, .195f, .02f, 0x87A334, 0xA2BD46)
                for (i in 0 until 4) {
                    val bx = -.054f + i * .036f
                    push(); translate(bx, .165f, 0f); rotX(-26f)
                    cyl(0f, -.068f, 0f, .021f, .018f, .07f, 7, 0xF2CB33, cTop = 0xFFE366)
                    push(); translate(0f, -.068f, 0f); rotX(38f)
                    cyl(0f, -.072f, 0f, .015f, .021f, .074f, 7, 0xE8BE25, cTop = 0xF2CB33)
                    sphere(0f, -.078f, 0f, .01f, .012f, .01f, 5, 3, 0x4D341C)
                    pop(); pop()
                }
            }
            FruitKind.PEACH -> {
                sphere(-.016f, .088f, 0f, .08f, .086f, .084f, 10, 7, 0xF0787E, 0xFFBE94)
                sphere(.016f, .088f, 0f, .08f, .086f, .084f, 10, 7, 0xF0787E, 0xFFBE94)
                cyl(0f, .165f, 0f, .009f, .007f, .035f, 5, 0x5C3A1F)
                for (sx in floatArrayOf(-1f, 1f)) {
                    push(); translate(sx * .01f, .185f, 0f); rotZ(-sx * 54f)
                    sphere(0f, .036f, 0f, .016f, .042f, .008f, 6, 4, 0x52A83E, 0x73CC58)
                    pop()
                }
            }
            FruitKind.PINEAPPLE -> {
                sphere(0f, .095f, 0f, .076f, .098f, .076f, 10, 7, 0xD68F18, 0xF2B938)
                for (row in 0 until 3) {
                    val yy = .055f + row * .04f
                    val rad = if (row == 1) .075f else .064f
                    for (k in 0 until 6) {
                        val a = (k / 6f) * kotlin.math.PI.toFloat() * 2f + row * .5f
                        sphere(kotlin.math.cos(a) * rad, yy, kotlin.math.sin(a) * rad, .018f, .018f, .018f, 5, 3, 0xF7CB4D, 0xC97B14)
                    }
                }
                for (i in 0 until 8) {
                    val a = (i / 8f) * kotlin.math.PI.toFloat() * 2f
                    push(); translate(kotlin.math.cos(a) * .016f, .18f, kotlin.math.sin(a) * .016f)
                    rotX(kotlin.math.sin(a) * 32f); rotZ(-kotlin.math.cos(a) * 32f)
                    cyl(0f, 0f, 0f, .018f, .003f, .1f, 5, 0x3B8C30, cTop = 0x62BD4C)
                    pop()
                }
                cyl(0f, .185f, 0f, .018f, .003f, .115f, 5, 0x4CA63C, cTop = 0x72CC58)
            }
        }
    }

    fun fruitTree(kind: TreeKind = TreeKind.APPLE_TREE, stage: Int = 3) = MeshBuilder().apply {
        val st = stage.coerceIn(0, 3)
        soilMound(st)
        val trunk = 0x6B4528
        val trunkHi = 0x855936
        val leaf = 0x4B9E38
        val leafHi = 0x6BC44B

        // Fase 0: Belum ada apa2
        if (st == 0) {
            sphere(0f, .042f, 0f, .11f, .012f, .11f, 8, 3, 0x4B2F19)
            return@apply
        }

        // Fase 1: Tumbuh dikit (bibit pohon muda)
        if (st == 1) {
            when (kind) {
                TreeKind.BANANA_TREE -> {
                    cyl(0f, .04f, 0f, .034f, .022f, .14f, 7, 0x5C8532, cTop = 0x7CA644)
                    for (sx in floatArrayOf(-1f, 1f)) {
                        push(); translate(sx * .012f, .16f, 0f); rotZ(-sx * 44f)
                        sphere(0f, .06f, 0f, .034f, .068f, .012f, 6, 4, 0x499C36, 0x6EC24F)
                        pop()
                    }
                }
                TreeKind.GRAPE_VINE -> {
                    cyl(0f, .04f, 0f, .02f, .016f, .24f, 6, trunk, cTop = trunkHi)
                    cyl(-.024f, .04f, .012f, .012f, .008f, .14f, 5, leaf, cTop = leafHi)
                    sphere(-.03f, .18f, .02f, .028f, .032f, .014f, 6, 4, leaf, leafHi)
                    sphere(.02f, .14f, .02f, .024f, .026f, .012f, 5, 3, leafHi)
                }
                else -> {
                    cyl(0f, .04f, 0f, .024f, .014f, .2f, 7, trunk, cTop = trunkHi)
                    for (i in 0 until 3) {
                        val a = (i / 3f) * kotlin.math.PI.toFloat() * 2f + .4f
                        push(); translate(kotlin.math.cos(a) * .014f, .22f, kotlin.math.sin(a) * .014f)
                        rotX(kotlin.math.sin(a) * 40f); rotZ(-kotlin.math.cos(a) * 40f)
                        sphere(0f, .042f, 0f, .024f, .048f, .014f, 6, 4, leaf, leafHi)
                        pop()
                    }
                }
            }
            return@apply
        }

        if (kind == TreeKind.BANANA_TREE) {
            cyl(0f, .04f, 0f, .09f, .066f, .14f, 10, 0x6E5232, cTop = 0x708C38)
            cyl(0f, .18f, 0f, .066f, .05f, .42f, 10, 0x5C8532, cTop = 0x7CA644)
            for (i in 0 until 6) {
                val a = (i / 6f) * kotlin.math.PI.toFloat() * 2f
                push(); translate(kotlin.math.cos(a) * .03f, .58f, kotlin.math.sin(a) * .03f)
                rotX(kotlin.math.sin(a) * 58f); rotZ(-kotlin.math.cos(a) * 58f)
                cyl(0f, 0f, 0f, .016f, .008f, .14f, 5, 0x7AA644)
                sphere(0f, .24f, 0f, .088f, .16f, .016f, 7, 4, 0x499C36, 0x6EC24F)
                pop()
            }
            if (st == 2) {
                push(); translate(.045f, .54f, .06f); rotX(16f)
                sphere(0f, -.05f, 0f, .022f, .038f, .022f, 6, 4, 0x8A2442, 0xA83254)
                pop()
                return@apply
            }
            push(); translate(.06f, .52f, .08f); rotX(18f)
            cyl(0f, -.14f, 0f, .01f, .012f, .15f, 5, 0x567A2E)
            for (tier in 0 until 2) {
                for (k in -1..1) {
                    push(); translate(k * .024f, -.04f - tier * .045f, .02f); rotX(-22f)
                    cyl(0f, -.055f, 0f, .012f, .014f, .06f, 6, 0xF2CB33, cTop = 0xFFE366)
                    pop()
                }
            }
            sphere(0f, -.175f, 0f, .028f, .048f, .028f, 7, 5, 0x8A2442, 0xA83254)
            pop()
            return@apply
        }

        if (kind == TreeKind.GRAPE_VINE) {
            for (sx in floatArrayOf(-1f, 1f)) {
                cyl(sx * .19f, 0f, 0f, .032f, .028f, .72f, 8, trunk, cTop = trunkHi)
                box(sx * .19f - .025f, .69f, -.18f, sx * .19f + .025f, .73f, .18f, trunkHi)
            }
            box(-.26f, .72f, -.04f, .26f, .76f, .04f, trunkHi)
            box(-.24f, .73f, -.14f, .24f, .76f, -.1f, trunk)
            box(-.24f, .73f, .1f, .24f, .76f, .14f, trunk)
            cyl(-.15f, .03f, .02f, .018f, .014f, .71f, 6, 0x543822)
            for (c in arrayOf(
                floatArrayOf(0f, .81f, 0f, .27f, .095f, .21f),
                floatArrayOf(-.14f, .77f, .06f, .16f, .075f, .16f),
                floatArrayOf(.14f, .77f, -.05f, .16f, .075f, .16f),
                floatArrayOf(0f, .76f, .14f, .18f, .065f, .11f)
            )) {
                sphere(c[0], c[1], c[2], c[3], c[4], c[5], 9, 5, 0x428F34, 0x62B54C)
            }
            if (st == 2) return@apply
            for (g in arrayOf(
                floatArrayOf(-.11f, .08f, .63f),
                floatArrayOf(0f, .11f, .61f),
                floatArrayOf(.11f, .06f, .64f),
                floatArrayOf(-.06f, -.09f, .63f),
                floatArrayOf(.08f, -.08f, .62f)
            )) {
                cyl(g[0], g[2] + .06f, g[1], .007f, .007f, .06f, 5, 0x5E3B20)
                sphere(g[0], g[2] + .03f, g[1], .034f, .036f, .034f, 7, 5, 0x642A87, 0x914CB8)
                sphere(g[0], g[2] - .01f, g[1], .026f, .028f, .026f, 6, 4, 0x642A87, 0x843DA8)
                sphere(g[0], g[2] - .04f, g[1], .018f, .02f, .018f, 5, 3, 0x552175)
            }
            return@apply
        }

        cyl(0f, .04f, 0f, .09f, .06f, .16f, 10, trunk, cTop = trunkHi)
        cyl(0f, .18f, 0f, .062f, .048f, .32f, 10, trunk, cTop = trunkHi)
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .02f, .44f, 0f); rotZ(-sx * 34f)
            cyl(0f, 0f, 0f, .032f, .02f, .16f, 7, trunkHi)
            pop()
        }
        val leafBase = when (kind) {
            TreeKind.ORANGE_TREE -> 0x347D30
            TreeKind.PEACH_TREE -> 0x52A142
            else -> 0x428F36
        }
        val leafTop = when (kind) {
            TreeKind.ORANGE_TREE -> 0x4FA642
            TreeKind.PEACH_TREE -> 0x76C45C
            else -> 0x62B34C
        }
        val fruitCol = when (kind) {
            TreeKind.ORANGE_TREE -> 0xF28518
            TreeKind.PEACH_TREE -> 0xF5848A
            else -> 0xDC2B22
        }
        val fruitHi = when (kind) {
            TreeKind.ORANGE_TREE -> 0xFFAE3D
            TreeKind.PEACH_TREE -> 0xFFC499
            else -> 0xF75C4E
        }
        sphere(0f, .72f, 0f, .25f, .21f, .24f, 11, 7, leafBase, leafTop)
        sphere(-.15f, .64f, .06f, .16f, .14f, .15f, 9, 5, leafBase, leafTop)
        sphere(.15f, .65f, -.05f, .16f, .14f, .15f, 9, 5, leafBase, leafTop)
        sphere(0f, .66f, .14f, .15f, .13f, .14f, 8, 5, leafBase, leafTop)
        sphere(0f, .87f, -.02f, .16f, .12f, .15f, 9, 5, leafTop, shade(leafTop, 1.08f))
        if (st == 2) {
            val blossomCol = when (kind) {
                TreeKind.PEACH_TREE -> 0xFFA6BE
                TreeKind.ORANGE_TREE -> 0xFFFFFF
                else -> 0xFFF0F3
            }
            for (b in arrayOf(
                floatArrayOf(-.17f, .64f, .15f),
                floatArrayOf(.16f, .7f, .14f),
                floatArrayOf(-.03f, .58f, .24f),
                floatArrayOf(.05f, .8f, .18f),
                floatArrayOf(-.19f, .75f, -.09f)
            )) {
                sphere(b[0], b[1], b[2], .022f, .022f, .022f, 6, 4, blossomCol)
            }
            return@apply
        }
        for (f in arrayOf(
            floatArrayOf(-.17f, .62f, .15f),
            floatArrayOf(.16f, .68f, .14f),
            floatArrayOf(-.03f, .56f, .24f),
            floatArrayOf(.05f, .78f, .18f),
            floatArrayOf(-.19f, .74f, -.09f),
            floatArrayOf(.18f, .6f, -.14f)
        )) {
            sphere(f[0], f[1], f[2], .036f, .036f, .036f, 7, 5, fruitCol, fruitHi)
        }
    }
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

enum class CowVariant(
    val coat: Int,
    val under: Int,
    val spot: Int,
    val muzzle: Int,
    val muzzleShade: Int,
    val muzzleTop: Int,
    val nostril: Int,
    val collar: Int,
    val tuft: Int,
    val tuftShade: Int,
    val hoof: Int,
    val hoofHi: Int,
    val udder: Int,
    val udderShade: Int,
    val earInnerLeft: Int,
    val earInnerRight: Int,
    val hornBase: Int,
    val hornTip: Int
) {
    HOLSTEIN(
        0xF4F2EE, 0xD6D0C7, 0x2A2624,
        0xF4B9BF, 0xDE979F, 0xF6C5C9, 0x6C383A,
        0xC0392B, 0xF8F5EE, 0xEEE8DC,
        0x362922, 0x4E3C32, 0xF2A7B5, 0xDF8C9C,
        0xF0ADB6, 0xDF98A2, 0xE8DEC8, 0xF4ECDA
    ),
    BROWN(
        0xC2834E, 0xA26639, 0xF4E8D4,
        0xF2D3BA, 0xD9B396, 0xF6DFCC, 0x5C3626,
        0x3E7A47, 0xE3B17E, 0xCC9762,
        0x2D211B, 0x46352C, 0xF0B2B8, 0xD9929A,
        0xEBB1B4, 0xEBB1B4, 0xE6DAC2, 0xF5EEDB
    ),
    CREAM(
        0xF5EAD2, 0xDECBB0, 0x9C5B32,
        0xF6C2C2, 0xDF9FA1, 0xF8D0D0, 0x6D3C39,
        0x3D7FB5, 0xFBF4E4, 0xEFE3CA,
        0x3E2D24, 0x574135, 0xF2A7B5, 0xDF8C9C,
        0xF2B4BC, 0xE09AA4, 0xE8DEC8, 0xF6EFE0
    ),
    PINK(
        0xFBE0E4, 0xEBC0C9, 0xD86B86,
        0xF5B0C0, 0xDE8EA2, 0xF9C6D2, 0x7D3549,
        0x9A4C78, 0xFFF0F3, 0xF7D8E0,
        0x683C48, 0x82505D, 0xF7B6C4, 0xE597A8,
        0xF59EB0, 0xF28FA4, 0xF7E7E0, 0xFFF7F4
    )
}

object CowModel {
    const val LEG_Y = .48f
    val legPos = arrayOf(-.17f to .3f, .17f to .3f, -.17f to -.32f, .17f to -.32f)
    const val TAIL_Y = .86f
    const val TAIL_Z = -.53f
    const val HEAD_Y = .94f
    const val HEAD_Z = .54f

    fun body(variant: CowVariant = CowVariant.HOLSTEIN) = MeshBuilder().apply {
        val coat = variant.coat
        val under = variant.under
        val spot = variant.spot
        // Tubuh utama bulat gemuk + punuk bahu lembut
        sphere(0f, .73f, 0f, .33f, .31f, .56f, 16, 10, coat, under)
        sphere(0f, .835f, .22f, .24f, .215f, .24f, 12, 7, coat, under)
        // Corak rata mengikuti kontur elipsoid tubuh (tanpa tonjolan menggumpal)
        fun bodySpot(ux: Float, uy: Float, uz: Float, s: Float) {
            val l = kotlin.math.sqrt(ux * ux + uy * uy + uz * uz).coerceAtLeast(1e-4f)
            val nx = ux / l; val ny = uy / l; val nz = uz / l
            val depth = 1.018f - s
            sphere(nx * .33f * depth, .73f + ny * .31f * depth, nz * .56f * depth, .33f * s, .31f * s, .56f * s, 10, 6, spot)
        }
        bodySpot(-.78f, .45f, -.15f, .37f)
        bodySpot(-.62f, .68f, -.36f, .29f)
        bodySpot(-.88f, .14f, .06f, .21f)
        bodySpot(.8f, .38f, .26f, .33f)
        bodySpot(.62f, .65f, .1f, .24f)
        bodySpot(.76f, .3f, -.58f, .33f)
        bodySpot(.42f, .68f, -.66f, .24f)
        bodySpot(-.72f, .28f, .56f, .23f)
        bodySpot(.86f, -.05f, -.16f, .16f)
        bodySpot(-.45f, .72f, .44f, .17f)
        // Ambing susu merah muda & 4 puting rapi
        sphere(0f, .455f, -.24f, .125f, .085f, .135f, 10, 5, variant.udder, variant.udderShade)
        for (k in 0..3) {
            val tx = if (k % 2 == 0) -.052f else .052f
            val tz = if (k < 2) -.19f else -.29f
            cyl(tx, .355f, tz, .018f, .013f, .055f, 6, shade(variant.udder, .94f))
        }
        // Leher + kalung kulit & lonceng emas berkilau
        sphere(0f, .86f, .43f, .185f, .2f, .2f, 12, 7, coat, under)
        push(); translate(0f, .85f, .5f); rotX(35f)
        cyl(0f, -.02f, 0f, .192f, .182f, .052f, 14, variant.collar, cap = false)
        pop()
        cyl(0f, .695f, .585f, .012f, .012f, .04f, 6, 0xD9A832)
        cyl(0f, .632f, .59f, .048f, .03f, .072f, 12, 0xF0C748, topColor = 0xC99C2C)
        sphere(0f, .625f, .59f, .02f, .02f, .02f, 6, 4, 0xB88620)
    }

    fun head(variant: CowVariant = CowVariant.HOLSTEIN) = MeshBuilder().apply {
        val coat = variant.coat
        val under = variant.under
        val spot = variant.spot
        // Titik putar di leher (y = HEAD_Y = .94, z = HEAD_Z = .54)
        sphere(0f, .025f, .085f, .172f, .168f, .195f, 16, 10, coat, under)
        for (sx in floatArrayOf(-1f, 1f)) sphere(sx * .072f, -.045f, .135f, .112f, .096f, .115f, 12, 7, coat, under)
        // Corak kepala rata kontur di pelipis kanan (aman di belakang mata kanan) & belakang telinga kiri
        fun headSpot(ux: Float, uy: Float, uz: Float, s: Float) {
            val l = kotlin.math.sqrt(ux * ux + uy * uy + uz * uz).coerceAtLeast(1e-4f)
            val nx = ux / l; val ny = uy / l; val nz = uz / l
            val depth = 1.028f - s
            sphere(nx * .172f * depth, .025f + ny * .168f * depth, .085f + nz * .195f * depth, .172f * s, .168f * s, .195f * s, 9, 5, spot)
        }
        headSpot(.64f, .64f, .36f, .34f)
        headSpot(.88f, .25f, .05f, .31f)
        headSpot(-.88f, -.08f, -.18f, .28f)
        // Jambul dahi lembut 3 helai
        sphere(0f, .176f, .112f, .064f, .042f, .062f, 8, 5, variant.tuft)
        sphere(-.044f, .168f, .118f, .044f, .032f, .048f, 7, 4, variant.tuftShade)
        sphere(.044f, .168f, .118f, .044f, .032f, .048f, 7, 4, variant.tuftShade)
        // Moncong lebar lembut, lubang hidung miring, senyum, & lidah kecil
        sphere(0f, -.072f, .255f, .136f, .096f, .096f, 14, 7, variant.muzzle, variant.muzzleShade)
        sphere(0f, -.026f, .228f, .078f, .044f, .052f, 8, 4, variant.muzzleTop)
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .054f, -.056f, .34f); rotZ(-sx * 24f)
            sphere(0f, 0f, 0f, .022f, .017f, .012f, 6, 4, variant.nostril)
            pop()
        }
        box(-.042f, -.125f, .322f, .042f, -.114f, .338f, 0x8A4549)
        sphere(0f, -.128f, .328f, .022f, .012f, .014f, 6, 3, 0xE87B88)
        // Sepasang mata besar berkilau ganda + bulu mata + rona pipi hangat
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .112f, .048f, .218f); rotZ(90f); rotX(sx * 28f); rotZ(-90f)
            sphere(0f, 0f, 0f, .036f, .041f, .022f, 10, 6, 0xFAFAF8)
            push(); translate(0f, .028f, .006f); rotZ(-sx * 10f)
            box(-.032f, -.007f, -.012f, .032f, .008f, .015f, 0x2A1F1A)
            pop()
            sphere(sx * .002f, -.002f, .014f, .027f, .033f, .016f, 9, 5, 0x1C1410)
            sphere(-sx * .008f, .01f, .026f, .01f, .011f, .006f, 6, 4, 0xFFFFFF)
            sphere(sx * .01f, -.012f, .025f, .0055f, .0055f, .004f, 5, 3, 0xFFFFFF)
            pop()
            sphere(sx * .122f, -.022f, .188f, .036f, .024f, .022f, 8, 4, 0xF5A3AE)
        }
        // Telinga berbentuk daun dengan lekuk lembut di bagian dalam
        for (sx in floatArrayOf(-1f, 1f)) {
            val earCol = if (sx < 0f) coat else spot
            val innerCol = if (sx < 0f) variant.earInnerLeft else variant.earInnerRight
            push(); translate(sx * .155f, .088f, .045f); rotZ(-sx * 68f); rotX(12f)
            sphere(0f, .065f, 0f, .038f, .078f, .022f, 8, 5, earCol)
            sphere(0f, .062f, .012f, .024f, .055f, .012f, 7, 4, innerCol)
            pop()
        }
        // Tanduk gading melengkung dua ruas
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .092f, .145f, .065f); rotZ(-sx * 32f)
            cyl(0f, 0f, 0f, .03f, .019f, .075f, 8, variant.hornBase)
            translate(0f, .07f, 0f); rotZ(sx * 24f)
            cyl(0f, 0f, 0f, .019f, 0f, .068f, 8, variant.hornTip)
            pop()
        }
    }

    fun leg(variant: CowVariant = CowVariant.HOLSTEIN) = MeshBuilder().apply {
        val coat = variant.coat
        val under = variant.under
        val kneeHi = shade(coat, .96f)
        val kneeLo = shade(under, .96f)
        val shin = shade(coat, .97f)
        val ankle = shade(under, .98f)
        sphere(0f, .025f, 0f, .068f, .075f, .072f, 10, 6, coat, under)
        cyl(0f, -.24f, 0f, .05f, .068f, .265f, 10, under, topColor = coat, cTop = coat)
        sphere(0f, -.245f, .006f, .053f, .044f, .055f, 10, 5, kneeHi, kneeLo)
        cyl(0f, -.405f, 0f, .047f, .051f, .165f, 10, shin, topColor = kneeHi)
        sphere(0f, -.405f, -.004f, .049f, .032f, .052f, 8, 4, ankle, under)
        sphere(0f, -.39f, -.048f, .015f, .014f, .016f, 6, 4, variant.hoofHi)
        for (sx in floatArrayOf(-1f, 1f)) {
            cyl(sx * .029f, -.48f, .01f, .029f, .024f, .074f, 8, variant.hoof, topColor = variant.hoofHi, cTop = variant.hoofHi)
        }
    }

    fun tail(variant: CowVariant = CowVariant.HOLSTEIN) = MeshBuilder().apply {
        val spotShade = shade(variant.spot, .85f)
        cyl(0f, -.41f, 0f, .013f, .018f, .41f, 8, variant.coat, topColor = variant.under)
        sphere(0f, -.45f, 0f, .046f, .082f, .046f, 9, 6, variant.spot, spotShade)
        sphere(0f, -.51f, 0f, .024f, .032f, .024f, 7, 4, spotShade)
    }
}

// ---------------------------------------------------------------- domba

/** Domba berbulu wol tebal mengembang dengan wajah biskuit imut, pita merah, & lonceng kuningan. */
object SheepModel {
    const val LEG_Y = .34f
    val legPos = arrayOf(-.13f to .21f, .13f to .21f, -.13f to -.22f, .13f to -.22f)
    const val TAIL_Y = .62f
    const val TAIL_Z = -.39f
    const val HEAD_Y = .72f
    const val HEAD_Z = .38f

    fun body() = MeshBuilder().apply {
        val woolHi = 0xFFFCF5
        val woolBase = 0xF7F2E7
        val woolShade = 0xE0D8C8
        // Inti tubuh wol lembut
        sphere(0f, .56f, 0f, .24f, .22f, .37f, 14, 9, woolBase, woolShade)
        // Gumpalan wol mengembang di dada, punggung, samping, & pinggul
        sphere(0f, .61f, .29f, .175f, .165f, .145f, 10, 6, woolHi, woolBase)
        sphere(0f, .72f, .14f, .165f, .12f, .17f, 10, 6, woolHi, woolBase)
        sphere(0f, .73f, -.05f, .175f, .125f, .18f, 10, 6, woolHi, woolBase)
        sphere(0f, .69f, -.24f, .16f, .125f, .16f, 10, 6, woolHi, woolBase)
        sphere(0f, .56f, -.34f, .17f, .16f, .13f, 10, 6, woolBase, woolShade)
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .11f, .58f, .25f, .12f, .125f, .12f, 9, 5, woolBase, woolShade)
            sphere(sx * .2f, .58f, .14f, .135f, .145f, .16f, 10, 6, woolBase, woolShade)
            sphere(sx * .22f, .57f, -.05f, .145f, .15f, .17f, 10, 6, woolBase, woolShade)
            sphere(sx * .19f, .56f, -.23f, .13f, .135f, .15f, 9, 5, woolBase, woolShade)
            sphere(sx * .13f, .68f, .04f, .12f, .11f, .14f, 8, 5, woolHi, woolBase)
            sphere(sx * .12f, .67f, -.15f, .12f, .11f, .14f, 8, 5, woolHi, woolBase)
        }
        // Leher wol + pita merah & lonceng kuningan mungil
        sphere(0f, .67f, .32f, .115f, .11f, .11f, 10, 6, woolBase, woolShade)
        push(); translate(0f, .65f, .36f); rotX(35f)
        cyl(0f, -.015f, 0f, .122f, .115f, .04f, 12, 0xD64B45, cap = false)
        pop()
        cyl(0f, .515f, .425f, .01f, .01f, .035f, 6, 0xD9A832)
        cyl(0f, .468f, .43f, .036f, .022f, .054f, 10, 0xF0C748, topColor = 0xC99C2C)
        sphere(0f, .462f, .43f, .015f, .015f, .015f, 6, 4, 0xB88620)
    }

    fun head() = MeshBuilder().apply {
        val woolHi = 0xFFFCF5
        val woolBase = 0xF7F2E7
        val face = 0xE8CFB4
        val faceShade = 0xD2B394
        // Titik putar di leher (y = HEAD_Y = .72, z = HEAD_Z = .38)
        sphere(0f, .01f, .085f, .115f, .112f, .135f, 14, 9, face, faceShade)
        for (sx in floatArrayOf(-1f, 1f)) sphere(sx * .052f, -.032f, .115f, .072f, .064f, .076f, 10, 6, face, faceShade)
        // Mahkota wol tebal mengembang bak awan di atas kepala
        sphere(0f, .115f, .055f, .115f, .072f, .115f, 10, 6, woolHi, woolBase)
        sphere(-.062f, .095f, .065f, .068f, .056f, .075f, 8, 5, woolHi, woolBase)
        sphere(.062f, .095f, .065f, .068f, .056f, .075f, 8, 5, woolHi, woolBase)
        sphere(0f, .105f, .125f, .058f, .044f, .052f, 8, 4, woolHi, woolBase)
        // Moncong lembut, hidung merah muda imut, & senyum ramah
        sphere(0f, -.042f, .192f, .074f, .062f, .068f, 12, 6, 0xF2DCC5, 0xDCBE9F)
        sphere(0f, -.025f, .254f, .025f, .018f, .014f, 8, 4, 0xE8909C, 0xCF7280)
        sphere(-.022f, -.032f, .252f, .01f, .008f, .008f, 5, 3, 0x7D484D)
        sphere(.022f, -.032f, .252f, .01f, .008f, .008f, 5, 3, 0x7D484D)
        box(-.022f, -.068f, .242f, .022f, -.06f, .252f, 0x8A4E52)
        // Sepasang mata besar berkilau ganda + bulu mata + rona pipi
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .076f, .025f, .162f); rotZ(90f); rotX(sx * 28f); rotZ(-90f)
            sphere(0f, 0f, 0f, .028f, .032f, .018f, 10, 6, 0xFAFAF8)
            push(); translate(0f, .022f, .005f); rotZ(-sx * 10f)
            box(-.024f, -.005f, -.01f, .024f, .006f, .012f, 0x2A1F1A)
            pop()
            sphere(sx * .002f, -.002f, .012f, .021f, .026f, .013f, 9, 5, 0x1C1410)
            sphere(-sx * .006f, .008f, .021f, .008f, .009f, .005f, 6, 4, 0xFFFFFF)
            sphere(sx * .008f, -.009f, .02f, .0045f, .0045f, .0035f, 5, 3, 0xFFFFFF)
            pop()
            sphere(sx * .082f, -.022f, .145f, .028f, .018f, .016f, 8, 4, 0xF4A3AE)
        }
        // Telinga daun menjuntai berlekuk pink lembut
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .112f, .045f, .035f); rotZ(-sx * 64f); rotX(10f)
            sphere(0f, .055f, 0f, .032f, .066f, .018f, 8, 5, face, faceShade)
            sphere(0f, .052f, .01f, .02f, .046f, .01f, 7, 4, 0xF2AEB8)
            pop()
        }
    }

    fun leg() = MeshBuilder().apply {
        val woolBase = 0xF7F2E7
        val woolShade = 0xE0D8C8
        val face = 0xE8CFB4
        val faceShade = 0xD2B394
        sphere(0f, .015f, 0f, .058f, .065f, .062f, 9, 5, woolBase, woolShade)
        cyl(0f, -.26f, 0f, .03f, .042f, .27f, 9, faceShade, topColor = face, cTop = face)
        sphere(0f, -.17f, .004f, .036f, .032f, .038f, 8, 4, face, faceShade)
        for (sx in floatArrayOf(-1f, 1f)) {
            cyl(sx * .018f, -.34f, .008f, .02f, .017f, .056f, 8, 0x362A24, topColor = 0x4E3E35, cTop = 0x4E3E35)
        }
    }

    fun tail() = MeshBuilder().apply {
        val woolHi = 0xFFFCF5
        val woolShade = 0xE0D8C8
        sphere(0f, -.035f, -.025f, .062f, .068f, .058f, 9, 6, woolHi, woolShade)
        sphere(0f, -.065f, -.045f, .038f, .04f, .038f, 7, 4, woolHi)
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
        val shawl = 0xB86884
        val shawlDark = 0x944864
        val lace = 0xF5EFE2
        // Sepatu rapi
        for (sx in floatArrayOf(-.075f, .075f)) {
            box(sx - .052f, 0f, -.06f, sx + .052f, .065f, .115f, 0x3B281C, 0x4F3626)
        }
        // Rok gaun berlipit & renda bawah krem
        cyl(0f, .045f, 0f, .28f, .265f, .055f, 16, lace, cTop = shade(lace, .94f), cap = false)
        cyl(0f, .085f, 0f, .272f, .152f, .74f, 16, dressDark, cTop = DRESS, cap = false)
        // Badan atas gaun ungu mulus (tetap di dalam selendang tanpa bocor)
        sphere(0f, .83f, 0f, .17f, .13f, .148f, 14, 7, DRESS)
        // Selendang rajut hangat di bahu dengan ujung depan & bros emas
        cyl(0f, .865f, 0f, .185f, .128f, .08f, 16, shawlDark, cTop = shawl, cap = true)
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .044f, .87f, .168f); rotX(-7f); rotZ(sx * 6f)
            box(-.028f, -.095f, -.012f, .028f, .005f, .012f, shawlDark, shawl)
            pop()
        }
        sphere(0f, .888f, .174f, .02f, .022f, .014f, 6, 4, 0xE8C468, 0xC49A38)
        // Kerah renda putih rapi di atas selendang
        cyl(0f, .934f, 0f, .14f, .134f, .016f, 14, 0xFFFFFF)
        cyl(0f, .944f, 0f, .134f, .102f, .04f, 14, lace, cTop = 0xFFFFFF)
        // Celemek putih miring mengikuti rok + saku depan, sabuk melingkar, & pita belakang
        push(); translate(0f, .65f, .184f); rotX(-9.2f)
        box(-.145f, -.5f, -.014f, .145f, 0f, .014f, lace, 0xFFFFFF)
        box(-.07f, -.34f, .01f, .07f, -.21f, .028f, shade(lace, .92f))
        pop()
        cyl(0f, .62f, 0f, .19f, .184f, .044f, 16, lace)
        sphere(0f, .642f, -.192f, .036f, .032f, .03f, 6, 4, shade(lace, .94f))
        tri(0f, .642f, -.196f, -.075f, .692f, -.216f, -.07f, .592f, -.212f, lace)
        tri(0f, .642f, -.196f, .075f, .692f, -.216f, .07f, .592f, -.212f, lace)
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
        sphere(0f, 0f, 0f, .06f, .058f, .06f, 8, 5, DRESS)
        cyl(0f, -.31f, 0f, .048f, .052f, .31f, 10, DRESS)
        cyl(0f, -.335f, 0f, .056f, .054f, .03f, 10, 0xF5EFE2)
        sphere(0f, -.37f, 0f, .048f, .048f, .048f, 7, 4, 0xE0B28A, 0xC9976E)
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
        // Ulos Ragidup Batak rapi memeluk bahu kiri hingga pinggang kanan (tanpa ujung mencuat)
        for (zSide in floatArrayOf(.123f, -.123f)) {
            push()
            translate(.015f, .67f, zSide)
            rotZ(-50f)
            box(-.205f, -.055f, -.008f, .205f, .055f, .008f, ULOS)
            box(-.205f, -.044f, -.01f, .205f, -.036f, .01f, GOLD)
            box(-.205f, .036f, -.01f, .205f, .044f, .01f, GOLD)
            box(-.205f, -.027f, -.012f, .205f, -.016f, .012f, 0xF2EEE6)
            box(-.205f, .016f, -.012f, .205f, .027f, .012f, 0xF2EEE6)
            box(-.205f, -.007f, -.014f, .205f, .007f, .014f, 0x1E1A18)
            pop()
        }
        // Jembatan kain ulos di atas bahu kiri menghubungkan panel depan & belakang
        box(-.172f, .854f, -.131f, -.075f, .874f, .131f, ULOS)
        box(-.161f, .855f, -.133f, -.153f, .877f, .133f, GOLD)
        box(-.094f, .855f, -.133f, -.086f, .877f, .133f, GOLD)
        box(-.144f, .856f, -.134f, -.133f, .879f, .134f, 0xF2EEE6)
        box(-.114f, .856f, -.134f, -.103f, .879f, .134f, 0xF2EEE6)
        box(-.13f, .857f, -.135f, -.117f, .881f, .135f, 0x1E1A18)
        // Lipatan ulos memeluk sisi pinggang kanan & rumbai rapi di pinggul
        box(.175f, .478f, -.13f, .204f, .548f, .13f, ULOS)
        box(.177f, .488f, -.132f, .207f, .497f, .132f, GOLD)
        box(.177f, .529f, -.132f, .207f, .538f, .132f, GOLD)
        box(.179f, .506f, -.134f, .21f, .52f, .134f, 0x1E1A18)
        for (k in 0..4) {
            val fx = .106f + k * .019f
            box(fx, .395f, .108f, fx + .011f, .48f, .128f, 0xF2EEE6)
            box(fx, .405f, -.128f, fx + .011f, .48f, -.108f, 0xE8E2D6)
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
        val frame = 0x1E1D20
        val frameHi = 0x38363C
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
            // Kacamata bingkai rapi & gagang bertumpu di telinga
            box(ex - .036f, .144f, .156f, ex + .036f, .153f, .166f, frame, frameHi)
            box(ex - .036f, .095f, .156f, ex + .036f, .102f, .165f, frame)
            box(ex - .036f, .095f, .156f, ex - .028f, .153f, .165f, frame)
            box(ex + .028f, .095f, .156f, ex + .036f, .153f, .165f, frame)
            box(minOf(sx * .094f, sx * .166f), .137f, .152f, maxOf(sx * .094f, sx * .166f), .146f, .163f, frameHi)
            box(sx * .163f - .004f, .134f, -.005f, sx * .163f + .004f, .143f, .162f, frame)
            box(sx * .163f - .004f, .106f, -.022f, sx * .163f + .004f, .138f, -.004f, frame)
        }
        // Jembatan hidung kacamata
        box(-.028f, .132f, .157f, .028f, .141f, .166f, frameHi)
        sphere(0f, .072f, .158f, .032f, .028f, .028f, 6, 4, SKIN_DARK)
        // Kumis tipis rapi di atas bibir
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .024f, .044f, .153f); rotZ(-sx * 8f)
            box(-.022f, -.005f, -.007f, .022f, .005f, .008f, hair)
            pop()
            push(); translate(sx * .048f, .038f, .146f); rotZ(-sx * 20f)
            box(-.011f, -.004f, -.006f, .011f, .004f, .007f, hair)
            pop()
        }
        box(-.045f, .012f, .134f, .045f, .026f, .149f, 0x7A3A2E)
        box(-.06f, .018f, .13f, -.04f, .031f, .146f, 0x7A3A2E)
        box(.04f, .018f, .13f, .06f, .031f, .146f, 0x7A3A2E)
    }
}

// ---------------------------------------------------------------- anjing

enum class DogGender(
    val fur: Int,
    val furShade: Int,
    val light: Int,
    val dark: Int,
    val earInner: Int,
    val collar: Int,
    val blush: Int
) {
    MALE(0xB57B42, 0x96612E, 0xF4E0BA, 0x6B4222, 0x966040, 0xC93B2B, 0xEA9A80),
    FEMALE(0xD49B6A, 0xB87F50, 0xFBF2E4, 0x8C5534, 0xF0B2BD, 0xEC6090, 0xF4A0B2)
}

object DogModel {
    const val LEG_Y = .24f
    val legPos = arrayOf(-.072f to .155f, .072f to .155f, -.072f to -.155f, .072f to -.155f)
    const val TAIL_Y = .42f
    const val TAIL_Z = -.25f
    const val HEAD_Y = .46f
    const val HEAD_Z = .22f

    fun body(gender: DogGender = DogGender.MALE) = MeshBuilder().apply {
        val fur = gender.fur
        val light = gender.light
        // Badan anak anjing membulat & dada berbulu empuk
        sphere(0f, .36f, 0f, .142f, .135f, .255f, 14, 8, fur, light)
        sphere(0f, .33f, .145f, .122f, .118f, .125f, 12, 6, light, shade(light, .94f))
        sphere(0f, .365f, -.13f, .132f, .125f, .125f, 10, 6, fur, light)
        // Kalung melingkar rapi di leher
        push(); translate(0f, .415f, .185f); rotX(42f)
        cyl(0f, -.02f, 0f, .118f, .105f, .044f, 14, gender.collar, cap = false)
        pop()
        if (gender == DogGender.FEMALE) {
            // Pita kecil manis + liontin emas di dada cewek
            sphere(0f, .378f, .276f, .02f, .02f, .015f, 7, 4, 0xF5D05A)
            sphere(-.028f, .382f, .272f, .022f, .014f, .012f, 6, 4, 0xF48FB1)
            sphere(.028f, .382f, .272f, .022f, .014f, .012f, 6, 4, 0xF48FB1)
        } else {
            // Syal bandana merah + lonceng emas di dada cowok
            tri(-.055f, .405f, .262f, .055f, .405f, .262f, 0f, .305f, .278f, gender.collar)
            sphere(0f, .382f, .278f, .022f, .022f, .018f, 8, 5, 0xF2C94C, 0xD49C24)
        }
    }

    fun head(gender: DogGender = DogGender.MALE) = MeshBuilder().apply {
        val fur = gender.fur
        val furShade = gender.furShade
        val light = gender.light
        val dark = gender.dark
        // Titik putar di leher (y = HEAD_Y = .46, z = HEAD_Z = .22): kepala bundar menggemaskan
        sphere(0f, .078f, .052f, .142f, .132f, .136f, 14, 8, fur, furShade)
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .072f, .032f, .125f, .068f, .052f, .062f, 9, 5, light, shade(light, .94f))
        }
        // Moncong pendek bundar + hidung kancing mengilap + lidah ceria
        sphere(0f, .032f, .168f, .066f, .052f, .066f, 10, 6, light, shade(light, .94f))
        sphere(0f, .058f, .228f, .028f, .021f, .02f, 8, 5, 0x221814)
        sphere(.008f, .066f, .244f, .008f, .006f, .005f, 5, 3, 0x706058)
        box(-.022f, .006f, .21f, .022f, .014f, .224f, 0x5A2824)
        push(); translate(0f, -.004f, .212f); rotX(36f)
        sphere(0f, 0f, 0f, .021f, .008f, .03f, 7, 3, 0xF48294)
        pop()
        for (sx in floatArrayOf(-1f, 1f)) {
            // Mata besar berbinar ganda + alis bulat + rona pipi
            sphere(sx * .058f, .104f, .156f, .027f, .031f, .022f, 8, 5, 0x1A1310)
            sphere(sx * .052f, .115f, .172f, .011f, .012f, .007f, 5, 3, 0xFFFFFF)
            sphere(sx * .064f, .094f, .173f, .005f, .005f, .004f, 4, 3, 0xFFFFFF)
            sphere(sx * .052f, .148f, .14f, .021f, .013f, .012f, 6, 3, light)
            sphere(sx * .096f, .064f, .136f, .022f, .014f, .012f, 6, 3, gender.blush)
            if (gender == DogGender.FEMALE) {
                push(); translate(sx * .082f, .118f, .16f); rotZ(-sx * 28f)
                box(-.014f, -.003f, -.004f, .014f, .003f, .004f, 0x1A1310)
                pop()
            }
            // Telinga lembut terkulai dengan bantalan dalam
            push(); translate(sx * .122f, .118f, .035f); rotZ(sx * 28f); rotX(10f)
            sphere(0f, -.056f, 0f, .034f, .082f, .058f, 8, 5, dark, shade(dark, .84f))
            sphere(-sx * .012f, -.056f, .012f, .02f, .06f, .038f, 7, 4, gender.earInner)
            pop()
        }
        if (gender == DogGender.FEMALE) {
            // Pita merah muda manis di sebelah telinga cewek
            push(); translate(.086f, .182f, .058f); rotZ(-24f); rotX(14f)
            sphere(0f, 0f, 0f, .018f, .016f, .016f, 6, 4, 0xE91E63)
            sphere(-.028f, .005f, 0f, .024f, .018f, .014f, 6, 4, 0xF46292, 0xD81B60)
            sphere(.028f, .005f, 0f, .024f, .018f, .014f, 6, 4, 0xF46292, 0xD81B60)
            pop()
        } else {
            // Jambul bulu ceria di ubun-ubun cowok
            sphere(0f, .205f, .068f, .028f, .022f, .032f, 6, 4, fur, furShade)
            sphere(-.016f, .2f, .082f, .018f, .016f, .022f, 5, 3, light)
        }
    }

    fun leg(gender: DogGender = DogGender.MALE) = MeshBuilder().apply {
        val fur = gender.fur
        val furShade = gender.furShade
        val light = gender.light
        sphere(0f, .005f, 0f, .038f, .04f, .038f, 8, 5, fur, furShade)
        cyl(0f, -.205f, 0f, .028f, .036f, .215f, 8, furShade, topColor = fur)
        sphere(0f, -.216f, .012f, .04f, .024f, .048f, 8, 5, light, shade(light, .92f))
        sphere(-.014f, -.224f, .046f, .014f, .013f, .016f, 5, 3, light)
        sphere(.014f, -.224f, .046f, .014f, .013f, .016f, 5, 3, light)
    }

    fun tail(gender: DogGender = DogGender.MALE) = MeshBuilder().apply {
        val fur = gender.fur
        val light = gender.light
        push(); rotX(-34f)
        cyl(0f, 0f, 0f, .024f, .036f, .145f, 8, fur, topColor = light)
        translate(0f, .135f, 0f); rotX(24f)
        sphere(0f, .045f, 0f, .038f, .062f, .038f, 8, 5, light, shade(light, .92f))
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
    BROWN(0x94623A, 0x8A5A34, 0x734928, 0x6B4325, 0x2A1C12, 0x1E130C, 0xDAB496, 0xF2EEE6, 0xF0EBE2, 0x2A231F, 0xE8ACA4),
    WHITE(0xFCFBF8, 0xF5F3EE, 0xE8E5DD, 0xEBE8E0, 0xF7F5F0, 0xE4E0D7, 0xF5D6D2, 0xFFFFFF, 0xF5F3EE, 0xB0A396, 0xF2BEC4),
    BLACK(0x35343B, 0x28272C, 0x1E1D22, 0x18171B, 0x141317, 0x0D0C0F, 0x686066, 0xF2EEE6, 0xE8E4DE, 0x141316, 0xC4949C),
    GRAY(0x9BA0A7, 0x8D9299, 0x757A82, 0x6D727A, 0x3A3E45, 0x2B2E34, 0xB2B4BC, 0xF2F4F7, 0xE6E8EC, 0x2A2D32, 0xDCAAB2)
}

object HorseModel {
    const val LEG_Y = .86f
    val legPos = arrayOf(-.145f to .38f, .145f to .38f, -.148f to -.38f, .148f to -.38f)
    const val TAIL_Y = 1.24f
    const val TAIL_Z = -.54f
    const val HEAD_Y = 1.69f
    const val HEAD_Z = .67f

    fun body(variant: HorseVariant = HorseVariant.BROWN) = MeshBuilder().apply {
        val coat = variant.coat
        val coatHi = variant.coatHi
        val coatShade = variant.coatShade
        val belly = variant.belly
        val mane = variant.mane
        val maneShade = variant.maneShade
        // Tubuh kuda ramping namun lembut membulat: dada hangat, gumba bahu halus, & pinggul bundar
        sphere(0f, 1.01f, -.02f, .258f, .26f, .56f, 16, 10, coat, belly)
        sphere(0f, 1.03f, .35f, .23f, .26f, .24f, 14, 8, coat, belly)
        sphere(0f, 1.01f, .44f, .178f, .196f, .172f, 12, 7, coat, belly)
        sphere(0f, 1.24f, .29f, .125f, .12f, .18f, 10, 6, coatHi, coat)
        sphere(0f, 1.07f, -.33f, .248f, .266f, .26f, 14, 8, coat, belly)
        sphere(0f, 1.22f, -.41f, .148f, .126f, .16f, 10, 6, coatHi, coat)
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .155f, 1.01f, .34f, .096f, .165f, .142f, 10, 6, coat, coatShade)
            sphere(sx * .158f, 1.02f, -.36f, .1f, .175f, .156f, 10, 6, coat, coatShade)
        }
        // Leher kuda melengkung anggun 3 ruas + surai lembut mengembang berlapis
        push(); translate(0f, 1.13f, .39f); rotX(35f)
        cyl(0f, 0f, 0f, .142f, .115f, .28f, 12, coat, topColor = coatHi, cTop = coatHi)
        sphere(0f, .11f, .035f, .114f, .155f, .14f, 10, 6, coat, coatShade)
        for (k in 0..3) {
            sphere(.018f, .04f + k * .062f, -.106f + k * .008f, .044f, .066f, .06f, 8, 5, mane, maneShade)
        }
        translate(0f, .25f, 0f); rotX(-11f)
        cyl(0f, 0f, 0f, .115f, .094f, .24f, 12, coatHi, topColor = coat, cTop = coat)
        sphere(0f, .12f, -.02f, .076f, .135f, .094f, 10, 5, coatHi, coat)
        for (k in 0..3) {
            sphere(.02f, .02f + k * .058f, -.09f + k * .006f, .042f, .06f, .054f, 8, 5, mane, maneShade)
        }
        translate(0f, .21f, 0f); rotX(-9f)
        cyl(0f, 0f, 0f, .094f, .078f, .18f, 12, coat, topColor = coatShade, cTop = coatShade)
        for (k in 0..2) {
            sphere(.018f, .02f + k * .055f, -.078f + k * .004f, .036f, .052f, .048f, 8, 4, mane, maneShade)
        }
        pop()
    }

    fun head(variant: HorseVariant = HorseVariant.BROWN) = MeshBuilder().apply {
        val coat = variant.coat
        val coatHi = variant.coatHi
        val coatShade = variant.coatShade
        val mane = variant.mane
        val maneShade = variant.maneShade
        // Titik putar di kuduk atas leher (y = HEAD_Y = 1.69, z = HEAD_Z = .67)
        sphere(0f, .026f, 0f, .095f, .1f, .104f, 12, 8, coat, coatShade)
        // Pipi empuk & rahang membulat imut khas kuda lucu
        for (sx in floatArrayOf(-1f, 1f)) {
            sphere(sx * .046f, -.028f, .042f, .066f, .08f, .084f, 10, 6, coat, coatShade)
        }
        // Batang hidung meruncing & moncong miring 44 derajat yang lembut dan ramah
        push(); translate(0f, .032f, .045f); rotX(44f)
        push(); rotX(90f)
        cyl(0f, 0f, 0f, .096f, .058f, .265f, 12, coat, topColor = coatShade, cTop = coatShade)
        pop()
        sphere(0f, .026f, .038f, .088f, .072f, .088f, 10, 6, coatHi, coat)
        push(); translate(0f, -.046f, .028f); rotX(83f)
        cyl(0f, 0f, 0f, .074f, .042f, .218f, 10, coatShade, topColor = coat)
        pop()
        sphere(0f, -.004f, .265f, .068f, .054f, .056f, 12, 7, variant.muzzle, shade(variant.muzzle, .92f))
        sphere(0f, -.039f, .252f, .048f, .03f, .042f, 8, 5, shade(variant.muzzle, .9f), shade(variant.muzzle, .82f))
        box(-.028f, -.024f, .298f, .028f, -.017f, .319f, 0x3B1F1B)
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .034f, -.017f, .306f); rotZ(-sx * 24f)
            box(-.01f, -.0035f, -.006f, .01f, .0035f, .01f, 0x3B1F1B)
            pop()
            push(); translate(sx * .036f, .013f, .304f); rotZ(90f); rotX(sx * 28f); rotZ(-90f)
            sphere(0f, 0f, 0f, .014f, .011f, .008f, 6, 4, 0x261A18)
            pop()
        }
        sphere(0f, .09f, .032f, .036f, .016f, .036f, 8, 4, variant.blaze)
        sphere(0f, .071f, .105f, .022f, .014f, .105f, 8, 4, variant.blaze)
        // Sepasang mata besar imut berkilau ganda + bulu mata + rona pipi hangat
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .075f, .034f, .075f); rotZ(90f); rotX(sx * 36f); rotZ(-90f)
            sphere(0f, 0f, 0f, .029f, .034f, .017f, 10, 6, 0xFAFAF8)
            push(); translate(0f, .025f, .005f); rotZ(-sx * 10f)
            box(-.026f, -.006f, -.01f, .026f, .007f, .012f, 0x241914)
            pop()
            sphere(sx * .002f, -.002f, .011f, .022f, .027f, .013f, 9, 5, 0x1C1410)
            sphere(-sx * .006f, .008f, .021f, .009f, .01f, .005f, 6, 4, 0xFFFFFF)
            sphere(sx * .008f, -.009f, .02f, .0045f, .0045f, .003f, 5, 3, 0xFFFFFF)
            pop()
            sphere(sx * .078f, -.012f, .092f, .028f, .019f, .022f, 8, 4, 0xF5A3AE)
        }
        // Tali kekang kulit rapi di bawah pipi & cincin kuningan
        push(); translate(0f, -.012f, .198f); rotX(90f)
        cyl(0f, -.008f, 0f, .071f, .071f, .018f, 12, 0x4A2E1D, cap = false)
        pop()
        for (sx in floatArrayOf(-1f, 1f)) {
            box(sx * .072f - .006f, -.022f, .02f, sx * .072f + .006f, -.01f, .205f, 0x4A2E1D)
            sphere(sx * .062f, -.018f, .232f, .013f, .013f, .013f, 6, 4, 0xD9B44A)
        }
        pop()
        // Telinga tegak lembut berujung membulat dengan bagian dalam merah muda hangat
        for (sx in floatArrayOf(-1f, 1f)) {
            push(); translate(sx * .052f, .114f, -.006f); rotX(12f); rotZ(-sx * 16f)
            cyl(0f, 0f, 0f, .024f, .03f, .052f, 8, coatShade, topColor = coat, cTop = coat)
            cyl(0f, .05f, 0f, .03f, .009f, .082f, 8, coat, topColor = coatHi, cTop = coatHi)
            sphere(0f, .132f, 0f, .01f, .01f, .01f, 6, 4, coatHi)
            sphere(0f, .054f, .012f, .015f, .044f, .009f, 6, 4, variant.earInner)
            pop()
        }
        // Jambul poni lebat mengembang 3 helai di dahi di antara kedua telinga
        push(); translate(0f, .125f, .024f); rotX(46f)
        sphere(0f, .012f, .036f, .038f, .026f, .066f, 9, 5, mane, maneShade)
        sphere(-.024f, .006f, .052f, .024f, .019f, .054f, 7, 4, maneShade, mane)
        sphere(.024f, .006f, .052f, .024f, .019f, .054f, 7, 4, maneShade, mane)
        pop()
    }

    fun leg(variant: HorseVariant = HorseVariant.BROWN) = MeshBuilder().apply {
        val coat = variant.coat
        val coatShade = variant.coatShade
        // Paha atas membulat, lutut rapi, tulang kering ramping, kaus kaki berbulu empuk, & kuku rapi
        sphere(0f, .025f, 0f, .075f, .092f, .082f, 10, 6, coat, coatShade)
        cyl(0f, -.42f, 0f, .048f, .076f, .46f, 10, coatShade, topColor = coat, cTop = coat)
        sphere(0f, -.425f, .004f, .051f, .044f, .052f, 10, 5, coatShade, coatShade)
        cyl(0f, -.715f, 0f, .038f, .045f, .295f, 10, coatShade, topColor = coatShade)
        sphere(0f, -.72f, -.002f, .045f, .038f, .048f, 9, 5, variant.sock, shade(variant.sock, .94f))
        sphere(0f, -.745f, -.038f, .022f, .028f, .024f, 6, 4, variant.sock, shade(variant.sock, .9f))
        push(); translate(0f, -.735f, 0f); rotX(-22f)
        cyl(0f, -.078f, 0f, .045f, .038f, .082f, 10, variant.sock, topColor = variant.sock)
        pop()
        cyl(0f, -.86f, .024f, .058f, .044f, .062f, 12, variant.hoof, topColor = shade(variant.hoof, 1.18f))
    }

    fun tail(variant: HorseVariant = HorseVariant.BROWN) = MeshBuilder().apply {
        val mane = variant.mane
        val maneShade = variant.maneShade
        // Ekor melengkung empuk & berbulu lebat membulat
        push(); rotX(44f)
        cyl(0f, -.13f, 0f, .056f, .042f, .15f, 10, mane, topColor = maneShade)
        translate(0f, -.125f, 0f); rotX(-28f)
        sphere(0f, -.14f, 0f, .088f, .165f, .088f, 10, 6, mane, maneShade)
        sphere(0f, -.31f, -.015f, .096f, .165f, .096f, 10, 6, maneShade, mane)
        sphere(0f, -.45f, -.03f, .072f, .125f, .072f, 9, 5, mane, maneShade)
        sphere(0f, -.555f, -.04f, .042f, .07f, .042f, 8, 4, maneShade)
        pop()
    }
}

// ---------------------------------------------------------------- 3 Peri Panen (Nic, Flak, Nak)

/** Tiga Peri Panen: [NIC] (biru mungil), [FLAK] (kuning gembul), dan [NAK] (merah tinggi). */
enum class SpriteKind(
    val coat: Int,
    val coatShade: Int,
    val pom: Int,
    val pomShade: Int,
    val hipX: Float,
    val hipY: Float,
    val shoulderX: Float,
    val shoulderY: Float,
    val headY: Float,
    val headZ: Float
) {
    NIC(0x4EB2F0, 0x3290CF, 0xDC3C36, 0xB02822, .068f, .16f, .142f, .36f, .42f, .01f),
    FLAK(0xF0D646, 0xCFB124, 0x4EB2F0, 0x3290CF, .095f, .16f, .232f, .43f, .50f, .01f),
    NAK(0xD23A32, 0xA4241E, 0xF0D646, 0xCFB124, .072f, .24f, .148f, .54f, .61f, .01f)
}

object SpriteModel {
    private const val WHITE = 0xF8F9FC
    private const val SKIN = 0xEDC2A4
    private const val SKIN_SHADE = 0xD39F7D
    private const val GREEN = 0x459842
    private const val GREEN_DARK = 0x2F702D

    fun torso(kind: SpriteKind = SpriteKind.NIC) = MeshBuilder().apply {
        val belt = 0x5C381E
        val buckle = 0x8EB0C6
        val buckleHi = 0xC8DEEC
        fun addBuckle(yMid: Float, zFace: Float, w: Float, h: Float) {
            box(-w, yMid - h, zFace - .004f, w, yMid + h, zFace + .012f, buckle, buckleHi)
            box(-w * .58f, yMid - h * .56f, zFace + .004f, w * .58f, yMid + h * .56f, zFace + .015f, 0x3B2210)
            box(-.006f, yMid - h * .65f, zFace + .008f, .006f, yMid + h * .65f, zFace + .018f, buckleHi)
        }
        when (kind) {
            SpriteKind.NIC -> {
                cyl(0f, .145f, 0f, .182f, .174f, .032f, 14, WHITE, cTop = 0xFFFFFF)
                cyl(0f, .16f, 0f, .172f, .125f, .25f, 14, kind.coatShade, cTop = kind.coat)
                sphere(0f, .36f, 0f, .142f, .088f, .122f, 12, 6, kind.coat, kind.coatShade)
                cyl(0f, .405f, .005f, .124f, .104f, .04f, 14, WHITE, cTop = 0xFFFFFF)
                cyl(0f, .235f, 0f, .164f, .155f, .046f, 14, belt, cTop = shade(belt, 1.12f))
                addBuckle(.258f, .16f, .032f, .03f)
            }
            SpriteKind.FLAK -> {
                cyl(0f, .165f, 0f, .246f, .222f, .275f, 16, kind.coatShade, cTop = kind.coat)
                sphere(0f, .39f, 0f, .235f, .125f, .205f, 14, 7, kind.coat, kind.coatShade)
                cyl(0f, .478f, .005f, .155f, .136f, .036f, 14, WHITE, cTop = 0xFFFFFF)
                cyl(0f, .49f, .01f, .124f, .114f, .03f, 12, 0xC9382E)
                cyl(0f, .255f, 0f, .246f, .242f, .056f, 16, belt, cTop = shade(belt, 1.12f))
                addBuckle(.283f, .244f, .046f, .036f)
            }
            SpriteKind.NAK -> {
                cyl(0f, .228f, 0f, .17f, .164f, .028f, 14, WHITE, cTop = 0xFFFFFF)
                cyl(0f, .24f, 0f, .162f, .125f, .255f, 14, kind.coatShade, cTop = kind.coat)
                sphere(0f, .49f, 0f, .144f, .11f, .118f, 12, 6, kind.coat, kind.coatShade)
                cyl(0f, .582f, .005f, .12f, .098f, .04f, 14, WHITE, cTop = 0xFFFFFF)
                cyl(0f, .33f, 0f, .154f, .148f, .046f, 14, belt, cTop = shade(belt, 1.12f))
                addBuckle(.353f, .152f, .034f, .03f)
            }
        }
    }

    fun head(kind: SpriteKind = SpriteKind.NIC) = MeshBuilder().apply {
        when (kind) {
            SpriteKind.NIC -> {
                sphere(0f, .105f, 0f, .132f, .124f, .126f, 14, 8, SKIN, SKIN_SHADE)
                for (sx in floatArrayOf(-1f, 1f)) {
                    push(); translate(sx * .124f, .104f, -.01f); rotZ(-sx * 68f)
                    cyl(0f, 0f, 0f, .034f, .004f, .115f, 6, SKIN, cTop = SKIN_SHADE)
                    pop()
                    val ex = sx * .048f
                    push(); translate(ex - .008f, .11f, .124f); rotZ(24f)
                    box(-.014f, -.004f, -.005f, .014f, .004f, .005f, 0x382014)
                    pop()
                    push(); translate(ex + .008f, .11f, .124f); rotZ(-24f)
                    box(-.014f, -.004f, -.005f, .014f, .004f, .005f, 0x382014)
                    pop()
                    sphere(sx * .078f, .068f, .102f, .023f, .014f, .014f, 6, 3, 0xED9489)
                }
                sphere(0f, .085f, .128f, .017f, .014f, .015f, 6, 3, SKIN_SHADE)
                box(-.03f, .032f, .114f, .03f, .056f, .128f, 0x9E383E)
                sphere(0f, .038f, .125f, .017f, .01f, .008f, 5, 3, 0xF28488)
                for (bx in floatArrayOf(-.052f, 0f, .052f)) {
                    push(); translate(bx, .155f, .115f); rotX(132f)
                    cyl(0f, 0f, 0f, .026f, .005f, .052f, 6, GREEN, cTop = GREEN_DARK)
                    pop()
                }
                sphere(0f, .142f, -.04f, .132f, .07f, .112f, 10, 5, GREEN_DARK)
                push(); translate(0f, .162f, -.006f); rotX(-12f)
                cyl(0f, 0f, 0f, .142f, .138f, .042f, 14, WHITE, cTop = 0xFFFFFF)
                cyl(0f, .038f, 0f, .134f, .085f, .088f, 14, kind.coat, cTop = kind.coatShade)
                pop()
                push(); translate(.032f, .258f, -.042f); rotZ(-48f); rotX(-34f)
                cyl(0f, 0f, 0f, .072f, .022f, .155f, 10, kind.coat, cTop = kind.coatShade)
                sphere(0f, .162f, 0f, .038f, .038f, .038f, 8, 5, kind.pom, kind.pomShade)
                pop()
            }
            SpriteKind.FLAK -> {
                sphere(0f, .102f, 0f, .152f, .128f, .138f, 14, 8, SKIN, SKIN_SHADE)
                for (sx in floatArrayOf(-1f, 1f)) {
                    push(); translate(sx * .146f, .104f, -.01f); rotZ(-sx * 68f)
                    cyl(0f, 0f, 0f, .036f, .004f, .13f, 6, SKIN, cTop = SKIN_SHADE)
                    pop()
                    sphere(sx * .09f, .066f, .108f, .026f, .016f, .014f, 6, 3, 0xED9489)
                }
                box(-.04f, .03f, .122f, .04f, .064f, .14f, 0x9E383E)
                sphere(0f, .036f, .136f, .024f, .012f, .01f, 5, 3, 0xF28488)
                cyl(0f, .118f, .008f, .16f, .156f, .044f, 14, GREEN, cTop = GREEN_DARK)
                sphere(0f, .14f, -.045f, .148f, .065f, .118f, 10, 5, GREEN_DARK)
                cyl(0f, .16f, .002f, .158f, .152f, .04f, 14, WHITE, cTop = 0xFFFFFF)
                sphere(0f, .192f, -.004f, .146f, .088f, .138f, 14, 6, kind.coat, kind.coatShade)
                sphere(0f, .288f, -.004f, .042f, .042f, .042f, 8, 5, kind.pom, kind.pomShade)
            }
            SpriteKind.NAK -> {
                sphere(0f, .11f, 0f, .132f, .13f, .126f, 14, 8, SKIN, SKIN_SHADE)
                for (sx in floatArrayOf(-1f, 1f)) {
                    push(); translate(sx * .126f, .118f, -.01f); rotZ(-sx * 54f)
                    cyl(0f, 0f, 0f, .036f, .004f, .135f, 6, SKIN, cTop = SKIN_SHADE)
                    pop()
                    val ex = sx * .05f
                    box(ex - .015f, .104f, .11f, ex + .015f, .136f, .128f, 0xFAF8F5)
                    box(ex - .01f, .106f, .116f, ex + .01f, .133f, .132f, 0x2A1B12)
                    sphere(ex + sx * .004f, .124f, .134f, .006f, .006f, .004f, 4, 3, 0xFFFFFF)
                    sphere(sx * .08f, .072f, .104f, .022f, .014f, .014f, 6, 3, 0xED9489)
                }
                sphere(0f, .088f, .13f, .018f, .015f, .016f, 6, 3, SKIN_SHADE)
                box(-.028f, .034f, .114f, .028f, .056f, .128f, 0x9E383E)
                sphere(0f, .04f, .125f, .016f, .009f, .008f, 5, 3, 0xF28488)
                for (bang in arrayOf(
                    floatArrayOf(-.042f, .116f, 138f, 14f, .068f),
                    floatArrayOf(.012f, .122f, 142f, -16f, .082f),
                    floatArrayOf(.058f, .11f, 134f, -24f, .064f)
                )) {
                    push(); translate(bang[0], .172f, bang[1]); rotX(bang[2]); rotZ(bang[3])
                    cyl(0f, 0f, 0f, .028f, .004f, bang[4], 6, GREEN, cTop = GREEN_DARK)
                    pop()
                }
                sphere(0f, .15f, -.042f, .132f, .072f, .114f, 10, 5, GREEN_DARK)
                cyl(0f, .174f, -.002f, .14f, .136f, .04f, 14, WHITE, cTop = 0xFFFFFF)
                cyl(0f, .205f, -.005f, .133f, .068f, .095f, 14, kind.coat, cTop = kind.coatShade)
                sphere(0f, .285f, -.006f, .072f, .055f, .072f, 10, 5, kind.coat, kind.coatShade)
                sphere(0f, .342f, -.006f, .04f, .04f, .04f, 8, 5, kind.pom, kind.pomShade)
            }
        }
    }

    fun arm(kind: SpriteKind = SpriteKind.NIC) = MeshBuilder().apply {
        when (kind) {
            SpriteKind.FLAK -> {
                sphere(0f, 0f, 0f, .06f, .056f, .06f, 8, 5, kind.coat)
                cyl(0f, -.17f, 0f, .066f, .054f, .17f, 10, kind.coatShade, cTop = kind.coat)
                cyl(0f, -.195f, 0f, .072f, .068f, .036f, 10, WHITE, cTop = 0xFFFFFF)
                sphere(0f, -.234f, 0f, .046f, .046f, .046f, 7, 4, SKIN, SKIN_SHADE)
            }
            SpriteKind.NAK -> {
                sphere(0f, 0f, 0f, .048f, .046f, .048f, 8, 5, kind.coat)
                cyl(0f, -.205f, 0f, .048f, .04f, .205f, 10, kind.coatShade, cTop = kind.coat)
                cyl(0f, -.228f, 0f, .056f, .052f, .032f, 10, WHITE, cTop = 0xFFFFFF)
                sphere(0f, -.262f, 0f, .038f, .038f, .038f, 7, 4, SKIN, SKIN_SHADE)
            }
            SpriteKind.NIC -> {
                sphere(0f, 0f, 0f, .046f, .045f, .046f, 8, 5, kind.coat)
                cyl(0f, -.14f, 0f, .054f, .042f, .145f, 10, kind.coatShade, cTop = kind.coat)
                cyl(0f, -.162f, 0f, .06f, .056f, .032f, 10, WHITE, cTop = 0xFFFFFF)
                sphere(0f, -.195f, 0f, .036f, .036f, .036f, 7, 4, SKIN, SKIN_SHADE)
            }
        }
    }

    fun leg(kind: SpriteKind = SpriteKind.NIC) = MeshBuilder().apply {
        val boot = 0x7D542D
        val sole = 0x482D16
        val pant = 0x4C2D1E
        when (kind) {
            SpriteKind.NAK -> {
                cyl(0f, -.145f, 0f, .042f, .048f, .165f, 8, pant)
                box(-.046f, -.225f, -.046f, .046f, -.125f, .064f, boot, shade(boot, 1.12f))
                sphere(0f, -.198f, .062f, .042f, .028f, .036f, 7, 4, boot)
                box(-.048f, -.24f, -.05f, .048f, -.222f, .088f, sole)
            }
            SpriteKind.FLAK -> {
                cyl(0f, -.09f, 0f, .052f, .056f, .1f, 8, pant)
                box(-.056f, -.148f, -.052f, .056f, -.075f, .07f, boot, shade(boot, 1.12f))
                sphere(0f, -.122f, .068f, .05f, .03f, .036f, 7, 4, boot)
                box(-.058f, -.16f, -.056f, .058f, -.144f, .094f, sole)
            }
            SpriteKind.NIC -> {
                cyl(0f, -.09f, 0f, .044f, .048f, .1f, 8, pant)
                box(-.046f, -.148f, -.048f, .046f, -.08f, .066f, boot, shade(boot, 1.12f))
                sphere(0f, -.124f, .062f, .042f, .026f, .032f, 7, 4, boot)
                box(-.048f, -.16f, -.052f, .048f, -.144f, .084f, sole)
            }
        }
    }
}
