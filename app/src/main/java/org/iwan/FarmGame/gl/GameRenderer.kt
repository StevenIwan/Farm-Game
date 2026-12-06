package org.iwan.FarmGame.gl

import android.opengl.GLSurfaceView
import android.opengl.Matrix
import org.iwan.FarmGame.game.Animal
import org.iwan.FarmGame.game.FishPhase
import org.iwan.FarmGame.game.GameState
import org.iwan.FarmGame.game.RIVER_Y0
import org.iwan.FarmGame.game.RIVER_Y1
import org.iwan.FarmGame.game.SPRING_X0
import org.iwan.FarmGame.game.SPRING_X1
import org.iwan.FarmGame.game.SPRING_Y0
import org.iwan.FarmGame.game.SPRING_Y1
import org.iwan.FarmGame.game.TRAIL_X
import org.iwan.FarmGame.game.VALLEY_H
import org.iwan.FarmGame.game.Interior
import org.iwan.FarmGame.game.MAP_W
import org.iwan.FarmGame.game.STALL_X
import org.iwan.FarmGame.game.STALL_Y
import org.iwan.FarmGame.game.Season
import org.iwan.FarmGame.game.Tool
import org.iwan.FarmGame.game.Weather
import org.iwan.FarmGame.game.approachAngle
import org.iwan.FarmGame.game.fieldArea
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import android.opengl.GLES30 as GL

class GameRenderer(private val g: GameState) : GLSurfaceView.Renderer {

    private lateinit var shader: Shader

    private var world: Mesh? = null
    private var worldShadow: Mesh? = null
    private var worldWater: Mesh? = null
    private var worldFlow: Mesh? = null
    private var builtSeason: Season? = null
    private var builtField = -1
    private var builtMap = -1
    private var plots: Mesh? = null
    private var builtVersion = -1

    private lateinit var sky: Mesh
    private lateinit var clouds: Mesh
    private lateinit var fLeg: Mesh
    private lateinit var fTorso: Mesh
    private lateinit var fArm: Mesh
    private lateinit var fHead: Mesh
    private lateinit var tHoe: Mesh
    private lateinit var tCan: Mesh
    private lateinit var tSeed: Mesh
    private lateinit var tHay: Mesh
    private lateinit var tPick: Mesh
    private lateinit var tRod: Mesh
    private lateinit var fishMesh: Mesh
    private lateinit var bobber: Mesh
    private lateinit var saddle: Mesh
    private lateinit var fisherBody: Mesh
    private lateinit var fisherHead: Mesh
    private lateinit var fisherArm: Mesh
    private lateinit var merchantBody: Mesh
    private lateinit var merchantHead: Mesh
    private lateinit var merchantArm: Mesh
    private class CowMeshes(v: CowVariant) {
        val body = Mesh(CowModel.body(v))
        val head = Mesh(CowModel.head(v))
        val leg = Mesh(CowModel.leg(v))
        val tail = Mesh(CowModel.tail(v))
    }
    private lateinit var cowMeshes: Array<CowMeshes>
    var cowVariant = CowVariant.HOLSTEIN
    private lateinit var sheepBody: Mesh
    private lateinit var sheepHead: Mesh
    private lateinit var sheepLeg: Mesh
    private lateinit var sheepTail: Mesh
    private class HorseMeshes(v: HorseVariant) {
        val body = Mesh(HorseModel.body(v))
        val head = Mesh(HorseModel.head(v))
        val leg = Mesh(HorseModel.leg(v))
        val tail = Mesh(HorseModel.tail(v))
    }
    private lateinit var horseMeshes: Array<HorseMeshes>
    var horseVariant = HorseVariant.BROWN
    private class DogMeshes(g: DogGender) {
        val body = Mesh(DogModel.body(g))
        val head = Mesh(DogModel.head(g))
        val leg = Mesh(DogModel.leg(g))
        val tail = Mesh(DogModel.tail(g))
    }
    private lateinit var dogMeshes: Array<DogMeshes>
    var dogGender = DogGender.MALE
    private lateinit var rumiBody: Mesh
    private lateinit var rumiHead: Mesh
    private lateinit var rumiArm: Mesh
    private lateinit var gLeg: Mesh
    private lateinit var gTorso: Mesh
    private lateinit var gArm: Mesh
    private lateinit var gHead: Mesh
    private class SpriteMeshes(k: SpriteKind) {
        val torso = Mesh(SpriteModel.torso(k))
        val head = Mesh(SpriteModel.head(k))
        val arm = Mesh(SpriteModel.arm(k))
        val leg = Mesh(SpriteModel.leg(k))
    }
    private lateinit var spriteMeshes: Array<SpriteMeshes>
    private lateinit var milk: Mesh
    private lateinit var alert: Mesh
    private lateinit var frame: Mesh
    private lateinit var shadow: Mesh
    private lateinit var droplet: Mesh
    private lateinit var ripple: Mesh
    private lateinit var fadeQuad: Mesh
    private lateinit var blanket: Mesh

    /** Mesh bagian dalam rumah, dibangun saat rumah itu pertama kali dimasuki. */
    private class RoomMeshes(b: InteriorBuild) {
        val room = Mesh(b.room)
        val glow = Mesh(b.glow)
        val shadows = Mesh(b.shadows)
        val full = Array(4) { Mesh(b.walls[it].full) }
        val stub = Array(4) { Mesh(b.walls[it].stub) }
        val glass = Array(4) { Mesh(b.walls[it].glass) }
    }

    private val roomMeshes = HashMap<String, RoomMeshes>()

    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    private val model = FloatArray(16)
    private val base = FloatArray(16)
    private val part = FloatArray(16)

    private val eye = FloatArray(3)
    private val look = FloatArray(3)
    private var camReady = false
    private var lastNs = 0L
    private var time = 0f

    // Cahaya
    private val sunDir = FloatArray(3)
    private val sunCol = FloatArray(3)
    private val skyCol = FloatArray(3)
    private val groundCol = FloatArray(3)
    private val horizon = FloatArray(3)
    private val zenith = FloatArray(3)
    private var fogNear = 25f
    private var fogFar = 140f
    private var daylight = 1f

    /** Salinan posisi satu aktor berbasis petak per frame. */
    private class ActorSnap {
        var x = 0f; var z = 0f; var yaw = 0f; var shownYaw = 0f
        var moving = false; var walk = 0f; var visible = false
    }

    private val cowSnap = ActorSnap()
    private val horseSnap = ActorSnap()
    private val npcSnaps = Array(3) { ActorSnap() }
    private val npcIds = arrayOf("", "", "")

    // Memancing dan berkuda
    private var sRiding = false
    private var sFish = FishPhase.NONE
    private var sBobX = 0f; private var sBobZ = 0f
    private var sCaughtRgb = 0
    /** Ujung joran pemain dan Pak Darmo (koordinat dunia), diisi saat menggambar badan, dipakai untuk senar. */
    private val rodTip = FloatArray(4)
    private val fisherTip = FloatArray(4)
    private var fisherLine = false
    private var fisherBobX = 0f; private var fisherBobY = -.05f; private var fisherBobZ = 0f
    private var fisherBite = 0f

    /** Pemilik rumah yang sedang dikunjungi, kalau dia ada di rumah. */
    private val ownerSnap = ActorSnap()
    private var ownerId = ""
    private var ownerAsleep = false

    // Salinan state per frame
    private var sPx = 0f; private var sPz = 0f; private var sPyaw = 0f
    private var sPmoving = false; private var sPwalk = 0f; private var sAct = 0f
    private var sTool = Tool.HAND
    private var sCowMilk = false; private var sCowHungry = false
    private var sDogX = 0f; private var sDogZ = 0f; private var sDogYaw = 0f
    private var sDogMoving = false; private var sDogWalk = 0f; private var sDogSleep = false
    private var sMinutes = 360f; private var sWeather = Weather.SUNNY; private var sSeason = Season.SPRING
    private var sTx = 0; private var sTz = 0; private var sPaused = false; private var sTitle = true
    private var sCamYaw = 0f
    private var sField = 0
    private var sMap = 0
    private var sMerchant = false
    private var sRoom: Interior? = null
    private var sScene = -1

    /** Layar hitam yang memudar setiap kali pemain pindah tempat. */
    private var fade = 0f

    /** Aktor berikutnya digambar berbaring (warga yang tidur), diangkat setinggi [lift]. */
    private var lying = false
    private var lift = 0f

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) {
        shader = Shader()
        sky = Mesh(buildSkyDome())
        clouds = Mesh(buildClouds())
        fLeg = Mesh(Farmer.leg()); fTorso = Mesh(Farmer.torso()); fArm = Mesh(Farmer.arm()); fHead = Mesh(Farmer.head())
        tHoe = Mesh(Farmer.hoe()); tCan = Mesh(Farmer.can()); tSeed = Mesh(Farmer.seedBag()); tHay = Mesh(Farmer.hay())
        tPick = Mesh(Farmer.pickaxe())
        tRod = Mesh(Farmer.rod()); fishMesh = Mesh(fishModel()); bobber = Mesh(bobberModel()); saddle = Mesh(saddleModel())
        fisherBody = Mesh(FisherModel.body()); fisherHead = Mesh(FisherModel.head()); fisherArm = Mesh(FisherModel.arm())
        merchantBody = Mesh(MerchantModel.body()); merchantHead = Mesh(MerchantModel.head()); merchantArm = Mesh(MerchantModel.arm())
        cowMeshes = Array(CowVariant.values().size) { CowMeshes(CowVariant.values()[it]) }
        sheepBody = Mesh(SheepModel.body()); sheepHead = Mesh(SheepModel.head()); sheepLeg = Mesh(SheepModel.leg()); sheepTail = Mesh(SheepModel.tail())
        horseMeshes = Array(HorseVariant.values().size) { HorseMeshes(HorseVariant.values()[it]) }
        dogMeshes = Array(DogGender.values().size) { DogMeshes(DogGender.values()[it]) }
        rumiBody = Mesh(VillagerModel.body()); rumiHead = Mesh(VillagerModel.head()); rumiArm = Mesh(VillagerModel.arm())
        gLeg = Mesh(GaddielModel.leg()); gTorso = Mesh(GaddielModel.torso()); gArm = Mesh(GaddielModel.arm()); gHead = Mesh(GaddielModel.head())
        spriteMeshes = Array(SpriteKind.values().size) { SpriteMeshes(SpriteKind.values()[it]) }
        milk = Mesh(milkMarker()); alert = Mesh(alertMarker()); frame = Mesh(tileFrame()); shadow = Mesh(blobShadow())
        droplet = Mesh(MeshBuilder().apply { alpha = .85f; sphere(0f, 0f, 0f, 1f, 1f, 1f, 6, 4, 0xEAF7FF, 0xBFE3F5) })
        ripple = Mesh(MeshBuilder().apply { ring(0f, 0f, 0f, .86f, 1f, 32, 0xFFFFFF) })
        fadeQuad = Mesh(MeshBuilder().apply { quad(-1f, -1f, 0f, 1f, -1f, 0f, 1f, 1f, 0f, -1f, 1f, 0f, 0x000000) })
        blanket = Mesh(MeshBuilder().apply { sphere(0f, 0f, 0f, .5f, .5f, .5f, 14, 7, 0xFFFFFF, 0xD8D8D8) })
        // Konteks GL baru: semua mesh lama sudah tidak berlaku.
        roomMeshes.clear()
        world = null; worldShadow = null; worldWater = null; worldFlow = null; builtSeason = null
        builtMap = -1
        plots = null; builtVersion = -1
        camReady = false

        GL.glEnable(GL.GL_DEPTH_TEST)
        GL.glDepthFunc(GL.GL_LEQUAL)
        GL.glDisable(GL.GL_CULL_FACE)
        GL.glBlendFunc(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA)
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        GL.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / max(height, 1)
        val fov = if (aspect < 1f) 58f else 45f
        Matrix.perspectiveM(proj, 0, fov, aspect, .3f, 420f)
    }

    private fun snapAnimal(a: Animal, s: ActorSnap) {
        val m = a.mover
        s.x = m.x + .5f; s.z = m.y + .5f; s.moving = m.moving; s.walk = m.walkPhase
        s.yaw = atan2(m.facing.dx.toFloat(), m.facing.dy.toFloat())
        s.visible = true
    }

    override fun onDrawFrame(unused: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastNs == 0L) 0f else ((now - lastNs) / 1e9f).coerceAtMost(.1f)
        lastNs = now
        time += dt

        var plotBuild: MeshBuilder? = null
        synchronized(g) {
            val p = g.player
            sPx = p.x; sPz = p.z; sPyaw = p.yaw; sPmoving = p.moving; sPwalk = p.walkPhase
            sAct = g.actionFlash; sTool = g.tool
            snapAnimal(g.cow, cowSnap)
            snapAnimal(g.horse, horseSnap)
            sCowMilk = g.cow.milkReady; sCowHungry = !g.cow.fedToday
            val d = g.dog
            sDogX = d.x; sDogZ = d.z; sDogYaw = d.yaw; sDogMoving = d.moving; sDogWalk = d.walkPhase; sDogSleep = d.sleeping
            for ((i, n) in g.npcs.withIndex()) {
                if (i >= npcSnaps.size) break
                val s = npcSnaps[i]
                npcIds[i] = n.id
                s.visible = n.visible
                s.x = n.mover.x + .5f; s.z = n.mover.y + .5f; s.moving = n.mover.moving; s.walk = n.mover.walkPhase
                s.yaw = atan2(n.mover.facing.dx.toFloat(), n.mover.facing.dy.toFloat())
            }
            sMinutes = g.minutes; sWeather = g.weather; sSeason = g.season
            val t = g.targetTile(); sTx = t.first; sTz = t.second
            sPaused = g.paused; sTitle = g.showTitle; sCamYaw = g.camYaw
            sField = g.fieldLevel
            sMap = g.mapVersion
            sMerchant = g.merchantHere()
            sRiding = g.riding
            sFish = g.fishPhase
            sBobX = g.bobberX; sBobZ = g.bobberZ
            sCaughtRgb = g.caught?.rgb ?: 0
            sRoom = g.inside
            if (g.sceneVersion != sScene) {
                sScene = g.sceneVersion
                fade = 1f
                camReady = false
            }
            ownerSnap.visible = false
            sRoom?.let { room ->
                g.ownerAtHome(room)?.let { o ->
                    val m = o.inMover
                    ownerId = o.id
                    ownerAsleep = o.asleep
                    ownerSnap.visible = true
                    ownerSnap.x = m.x + .5f; ownerSnap.z = m.y + .5f; ownerSnap.moving = m.moving; ownerSnap.walk = m.walkPhase
                    ownerSnap.yaw = atan2(m.facing.dx.toFloat(), m.facing.dy.toFloat())
                }
            }
            if (g.version != builtVersion) {
                builtVersion = g.version
                plotBuild = buildPlots(g)
            }
        }
        plotBuild?.let { plots?.release(); plots = Mesh(it) }
        // Batas ladang ikut dunia statis, jadi dunia dibangun ulang saat musim berganti, ladang
        // diperluas, atau tata letak kota diacak ulang (permainan baru / muat simpanan).
        if (sSeason != builtSeason || sField != builtField || sMap != builtMap) {
            builtSeason = sSeason
            builtMap = sMap
            builtField = sField
            world?.release(); worldShadow?.release(); worldWater?.release(); worldFlow?.release()
            val w = buildWorld(g.map, sSeason, fieldArea(sField))
            world = Mesh(w.opaque); worldShadow = Mesh(w.shadows); worldWater = Mesh(w.water); worldFlow = Mesh(w.flow)
        }

        val room = sRoom
        if (room != null && !sTitle) {
            drawInterior(room, dt)
            drawFade(dt)
            return
        }

        computeLight()
        updateCamera(dt)

        GL.glClearColor(horizon[0], horizon[1], horizon[2], 1f)
        GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT)
        val s = shader
        GL.glUseProgram(s.program)
        GL.glUniformMatrix4fv(s.uVP, 1, false, vp, 0)
        GL.glUniform3fv(s.uSunDir, 1, sunDir, 0)
        GL.glUniform3fv(s.uSunCol, 1, sunCol, 0)
        GL.glUniform3fv(s.uSkyCol, 1, skyCol, 0)
        GL.glUniform3fv(s.uGroundCol, 1, groundCol, 0)
        GL.glUniform3fv(s.uFogCol, 1, horizon, 0)
        GL.glUniform3fv(s.uHorizon, 1, horizon, 0)
        GL.glUniform3fv(s.uZenith, 1, zenith, 0)
        GL.glUniform2f(s.uFog, fogNear, fogFar)
        GL.glUniform3f(s.uCam, eye[0], eye[1], eye[2])
        GL.glUniform1f(s.uTime, time)

        // Langit
        GL.glDepthMask(false)
        mode(1)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, eye[0], eye[1] - 20f, eye[2])
        Matrix.scaleM(model, 0, 380f, 380f, 380f)
        draw(sky, model)
        GL.glDepthMask(true)

        // Benda padat
        mode(0)
        tint(1f, 1f, 1f, 1f)
        Matrix.setIdentityM(model, 0)
        world?.let { draw(it, model) }
        plots?.let { draw(it, model) }
        drawFarmer()
        drawCow()
        drawHorse()
        drawDog()
        fisherLine = false
        fisherBite = 0f
        fisherBobY = -.05f
        for (i in npcSnaps.indices) {
            val n = npcSnaps[i]
            if (!n.visible) continue
            when (npcIds[i]) {
                "gaddiel" -> drawGaddiel(n)
                "darmo" -> drawFisher(n)
                else -> drawRumi(n)
            }
        }
        if (sMerchant) drawMerchant()
        drawFishingProps()

        // Benda transparan
        GL.glEnable(GL.GL_BLEND)
        GL.glDepthMask(false)
        GL.glEnable(GL.GL_POLYGON_OFFSET_FILL)
        GL.glPolygonOffset(-1f, -2f)
        Matrix.setIdentityM(model, 0)
        mode(2)
        tint(1f, 1f, 1f, .4f + .6f * daylight)
        worldShadow?.let { draw(it, model) }
        if (sRiding) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, sPx, .03f, sPz)
            Matrix.rotateM(model, 0, Math.toDegrees(sPyaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(model, 0, .45f, 1f, .8f)
            draw(shadow, model)
        } else {
            blob(sPx, sPz, .32f, .3f)
            blob(horseSnap.x, horseSnap.z, .45f, .8f)
        }
        blob(cowSnap.x, cowSnap.z, .45f, .7f)
        blob(sDogX, sDogZ, .2f, .32f)
        for (n in npcSnaps) if (n.visible) blob(n.x, n.z, .32f, .3f)
        if (!sPaused && !sRiding && sFish == FishPhase.NONE) {
            val a = .35f + .25f * sin(time * 5f)
            tint(1f, 1f, .85f, a)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, sTx.toFloat(), .04f, sTz.toFloat())
            draw(frame, model)
        }
        GL.glDisable(GL.GL_POLYGON_OFFSET_FILL)
        mode(3)
        tint(1f, 1f, 1f, 1f)
        Matrix.setIdentityM(model, 0)
        worldWater?.let { draw(it, model) }
        drawFountainFx()
        drawSouthFx()
        drawFishingLines()
        mode(2)
        val cr = .55f + .45f * sunCol[0].coerceAtMost(1f)
        val cg = .55f + .45f * sunCol[1].coerceAtMost(1f)
        val cb = .6f + .4f * sunCol[2].coerceAtMost(1f)
        tint(cr * (.5f + .5f * daylight), cg * (.5f + .5f * daylight), cb * (.55f + .45f * daylight), if (sWeather == Weather.SUNNY) .92f else .6f)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, (time * .4f) % 40f, 0f, 0f)
        draw(clouds, model)
        GL.glDepthMask(true)
        GL.glDisable(GL.GL_BLEND)
        drawFade(dt)
    }

    // ---------------------------------------------------------------- bantu

    private fun mode(m: Int) = GL.glUniform1i(shader.uMode, m)
    private fun tint(r: Float, g: Float, b: Float, a: Float) = GL.glUniform4f(shader.uTint, r, g, b, a)

    private fun draw(mesh: Mesh, m: FloatArray) {
        GL.glUniformMatrix4fv(shader.uModel, 1, false, m, 0)
        mesh.draw()
    }

    private fun blob(x: Float, z: Float, rx: Float, rz: Float) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, .03f, z)
        Matrix.scaleM(model, 0, rx, 1f, rz)
        draw(shadow, model)
    }

    /**
     * Efek air mancur: tirai air mengalir, semburan dari puncak, cipratan di kolam bawah,
     * dan riak melebar. Tidak digambar saat musim dingin (air membeku) atau saat jauh dari kamera.
     */
    private fun drawFountainFx() {
        if (sSeason == Season.WINTER) return
        val cx = g.map.fountainX
        val cz = g.map.fountainZ
        val ex = cx - eye[0]
        val ez = cz - eye[2]
        if (ex * ex + ez * ez > 60f * 60f) return

        mode(4)
        GL.glUniform3f(shader.uCenter, cx, 0f, cz)
        tint(1f, 1f, 1f, 1f)
        Matrix.setIdentityM(model, 0)
        worldFlow?.let { draw(it, model) }

        mode(2)
        val lt = .6f + .4f * daylight
        val golden = 2.39996f

        // Semburan: tetesan melengkung dari puncak lalu jatuh ke mangkuk atas.
        tint(lt * .93f, lt * .97f, lt, .9f)
        val jet = 46
        for (i in 0 until jet) {
            val ph = (time * .85f + i / jet.toFloat()) % 1f
            val t = ph * .74f
            val a = i * golden + time * .25f
            val r = (.36f + (i % 5) * .018f) * t
            val y = FOUNTAIN_JET_Y + 2.8f * t - 4.9f * t * t
            if (y < FOUNTAIN_BOWL_Y) continue
            val sz = .022f + .022f * (1f - ph)
            droplet(cx + cos(a) * r, y, cz + sin(a) * r, sz)
        }
        // Pancaran tengah yang rapat supaya semburan terlihat seperti aliran, bukan butiran.
        for (k in 0 until 8) {
            val y = FOUNTAIN_JET_Y + k * .055f + ((time * 1.6f) % 1f) * .055f
            droplet(cx, y, cz, .045f - k * .003f)
        }

        // Cipratan di tempat tirai air jatuh ke kolam bawah.
        tint(lt, lt, lt, .8f)
        val splash = 30
        for (i in 0 until splash) {
            val ph = (time * 1.6f + i * .618f) % 1f
            val t = ph * .27f
            val a = i * golden
            val r = .96f + .55f * t
            val y = FOUNTAIN_WATER_Y + 1.3f * t - 4.9f * t * t
            if (y < FOUNTAIN_WATER_Y) continue
            droplet(cx + cos(a) * r, y, cz + sin(a) * r, .018f + .012f * (1f - ph))
        }

        // Riak yang melebar lalu memudar.
        for (k in 0 until 3) {
            val ph = (time * .55f + k / 3f) % 1f
            val fade = (1f - ph) * (1f - ph)
            tint(1f, 1f, 1f, .5f * fade * lt)
            ringAt(cx, FOUNTAIN_WATER_Y + .04f, cz, .97f + (FOUNTAIN_BASIN_R - .99f) * ph)
            ringAt(cx, FOUNTAIN_BOWL_Y + .035f, cz, .12f + (FOUNTAIN_BOWL_R - .15f) * ph)
        }
    }

    private fun droplet(x: Float, y: Float, z: Float, s: Float) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, s, s * 1.3f, s)
        draw(droplet, model)
    }

    private fun ringAt(x: Float, y: Float, z: Float, r: Float) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, r, 1f, r)
        draw(ripple, model)
    }

    private fun beginActor(x: Float, y: Float, z: Float, yaw: Float) {
        Matrix.setIdentityM(base, 0)
        Matrix.translateM(base, 0, x, y + lift, z)
        Matrix.rotateM(base, 0, Math.toDegrees(yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        // Berbaring telentang: kepala ke arah -z, wajah menghadap ke atas.
        if (lying) Matrix.rotateM(base, 0, -90f, 1f, 0f, 0f)
    }

    /** Memutar [base] pada titik pivot (0, py, 0) agar torso, kepala, dan lengan bergerak serempak. */
    private fun rotateBaseAt(py: Float, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
        if (rx == 0f && ry == 0f && rz == 0f) return
        Matrix.translateM(base, 0, 0f, py, 0f)
        if (ry != 0f) Matrix.rotateM(base, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(base, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(base, 0, rz, 0f, 0f, 1f)
        Matrix.translateM(base, 0, 0f, -py, 0f)
    }

    /** Menggambar bagian di titik putar (px,py,pz). Matriks [part] tetap tersimpan untuk bagian anak. */
    private fun drawPart(
        mesh: Mesh,
        px: Float,
        py: Float,
        pz: Float,
        rx: Float = 0f,
        rz: Float = 0f,
        ry: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f
    ) {
        System.arraycopy(base, 0, part, 0, 16)
        Matrix.translateM(part, 0, px, py, pz)
        if (ry != 0f) Matrix.rotateM(part, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(part, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(part, 0, rz, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(part, 0, sx, sy, sz)
        draw(mesh, part)
    }

    private fun drawFarmer() {
        if (sRiding && sRoom == null) { drawRider(); return }
        val fishing = sFish != FishPhase.NONE
        val walk = if (sPmoving) sin(sPwalk * 5.6f) else 0f
        val swing = walk * 38f
        val bob = if (sPmoving) abs(walk) * .042f else 0f
        val breath = if (!sPmoving && !fishing && sAct <= 0f) sin(time * 2.2f) * .006f else 0f

        beginActor(sPx, bob, sPz, sPyaw)

        // Kaki tetap menapak sesuai langkah
        val leftLegRx = if (sAct > 0f && !sPmoving) -10f * sin((1f - sAct) * PI.toFloat()) else swing
        val rightLegRx = if (sAct > 0f && !sPmoving) 10f * sin((1f - sAct) * PI.toFloat()) else -swing
        drawPart(fLeg, -Farmer.HIP_X, Farmer.HIP_Y, 0f, leftLegRx)
        drawPart(fLeg, Farmer.HIP_X, Farmer.HIP_Y, 0f, rightLegRx)

        // Hitung gerak tubuh atas, kepala, & lengan sesuai kondisi (memancing / aksi alat / jalan / diam)
        var torsoRx = if (sPmoving) 5.5f else 0f
        var torsoRy = if (sPmoving) -walk * 7.5f else 0f
        var torsoRz = 0f
        var headRx = if (sPmoving) -2.5f + abs(walk) * 2.5f else sin(time * 1.4f) * 2.8f
        var headRy = if (sPmoving) walk * 4.5f else sin(time * .7f) * 6.5f
        var leftArmRx = if (sPmoving) -swing * .8f else sin(time * 2.2f) * 2.5f
        var leftArmRz = -5f
        var armAngle = if (sPmoving) swing * .8f else -sin(time * 2.2f) * 2.5f
        var rightArmRz = 5f

        if (fishing) {
            leftArmRx = if (sFish == FishPhase.CATCH) -75f else -60f + sin(time * 1.4f + .5f) * 2.5f
            when (sFish) {
                FishPhase.CATCH -> {
                    armAngle = -165f
                    torsoRx = -10f
                    headRx = -8f
                    headRy = 0f
                }
                FishPhase.BITE -> {
                    armAngle = -108f + sin(time * 32f) * 7f
                    torsoRx = 7f + sin(time * 26f) * 2f
                    headRx = 10f
                }
                else -> {
                    armAngle = -100f + sin(time * 1.4f) * 2f
                    torsoRx = 4f
                    headRx = 8f + sin(time * 1.1f) * 2f
                    headRy = sin(time * .5f) * 4f
                }
            }
        } else if (sAct > 0f) {
            val ph = 1f - sAct
            val pulse = sin(ph * PI.toFloat())
            when (sTool) {
                Tool.HOE, Tool.PICKAXE -> {
                    if (ph < .35f) {
                        val k = ph / .35f
                        armAngle = -155f * k
                        torsoRx = -10f * k
                        torsoRy = -14f * k
                        headRx = -6f * k
                        leftArmRx = 18f * k
                    } else {
                        val k = (ph - .35f) / .65f
                        armAngle = -155f + 140f * k
                        torsoRx = -10f + 26f * sin(k * PI.toFloat())
                        torsoRy = -14f + 26f * k
                        headRx = 12f * sin(k * PI.toFloat())
                        leftArmRx = 18f - 28f * k
                    }
                }
                Tool.CAN -> {
                    armAngle = -72f - pulse * 26f
                    rightArmRz = 14f
                    torsoRx = 9f * pulse
                    headRx = 12f * pulse
                    leftArmRx = 10f * pulse
                }
                Tool.SEEDS -> {
                    armAngle = -45f - pulse * 65f
                    rightArmRz = 12f * pulse
                    torsoRx = 6f * pulse
                    torsoRy = pulse * 14f
                    headRx = 8f * pulse
                }
                Tool.FODDER -> {
                    armAngle = -95f + pulse * 45f
                    torsoRx = 10f * pulse
                    headRx = 6f * pulse
                }
                else -> {
                    armAngle = if (ph < .4f) -150f * (ph / .4f) else -150f + 130f * ((ph - .4f) / .6f)
                    torsoRx = 12f * pulse
                    torsoRy = -10f + 20f * ph
                    leftArmRx = 16f * pulse
                }
            }
        }

        if (breath != 0f) Matrix.translateM(base, 0, 0f, breath, 0f)
        rotateBaseAt(Farmer.HIP_Y, torsoRx, torsoRy, torsoRz)

        drawPart(fTorso, 0f, 0f, 0f)
        drawPart(fHead, 0f, Farmer.HEAD_Y, 0f, headRx, 0f, headRy)
        drawPart(fArm, -Farmer.SHOULDER_X, Farmer.SHOULDER_Y, 0f, leftArmRx, leftArmRz)
        drawPart(fArm, Farmer.SHOULDER_X, Farmer.SHOULDER_Y, 0f, armAngle, rightArmRz)

        val tool = when {
            fishing -> tRod
            sAct <= 0f -> null
            else -> when (sTool) {
                Tool.HOE -> tHoe
                Tool.CAN -> tCan
                Tool.SEEDS -> tSeed
                Tool.FODDER -> tHay
                Tool.PICKAXE -> tPick
                Tool.ROD -> tRod
                Tool.HAND -> null
            }
        }
        if (tool != null) {
            Matrix.translateM(part, 0, 0f, Farmer.HAND_Y, 0f)
            draw(tool, part)
            if (tool === tRod) Matrix.multiplyMV(rodTip, 0, part, 0, Farmer.ROD_TIP, 0)
        }
    }

    /** Petani duduk di pelana, kuda berderap mengikuti gerak pemain. */
    private fun drawRider() {
        val gait = sPwalk * 3.4f
        val legs = if (sPmoving) sin(gait) * 34f else 0f
        val bob = if (sPmoving) abs(sin(gait)) * .07f else sin(time * 2.1f) * .006f
        val bodyPitch = if (sPmoving) sin(gait) * 3.8f else 0f

        val hm = horseMeshes[horseVariant.ordinal]
        beginActor(sPx, bob, sPz, sPyaw)
        for ((i, lp) in HorseModel.legPos.withIndex()) {
            val sgn = if (i == 0 || i == 3) 1f else -1f
            drawPart(hm.leg, lp.first, HorseModel.LEG_Y, lp.second, legs * sgn)
        }

        rotateBaseAt(HorseModel.LEG_Y, bodyPitch, 0f, 0f)
        drawPart(hm.body, 0f, 0f, 0f)
        val horseHeadRx = if (sPmoving) sin(gait - .5f) * 8f else sin(time * 1.6f) * 4f
        val horseHeadRy = if (sPmoving) 0f else sin(time * .7f) * 7f
        drawPart(hm.head, 0f, HorseModel.HEAD_Y, HorseModel.HEAD_Z, horseHeadRx, 0f, horseHeadRy)
        drawPart(hm.tail, 0f, HorseModel.TAIL_Y, HorseModel.TAIL_Z, 8f + bob * 120f, sin(time * 3f) * 12f)
        drawPart(saddle, 0f, 0f, 0f)

        val seat = .92f
        val jolt = if (sPmoving) abs(sin(gait + .6f)) * .04f else 0f
        drawPart(fLeg, -Farmer.HIP_X - .03f, Farmer.HIP_Y + seat + jolt, -.05f, -55f, -32f)
        drawPart(fLeg, Farmer.HIP_X + .03f, Farmer.HIP_Y + seat + jolt, -.05f, -55f, 32f)

        val riderLean = if (sPmoving) 11f + sin(gait + .5f) * 4f else 4f
        Matrix.translateM(base, 0, 0f, seat + jolt, -.05f)
        rotateBaseAt(Farmer.HIP_Y, riderLean, 0f, 0f)
        drawPart(fTorso, 0f, 0f, 0f)
        drawPart(fHead, 0f, Farmer.HEAD_Y, 0f, -riderLean * .55f, 0f, if (sPmoving) 0f else sin(time * .9f) * 6f)
        val reinRx = if (sPmoving) -48f - sin(gait) * 4f else -48f
        drawPart(fArm, -Farmer.SHOULDER_X, Farmer.SHOULDER_Y, 0f, reinRx, -4f)
        drawPart(fArm, Farmer.SHOULDER_X, Farmer.SHOULDER_Y, 0f, reinRx, 4f)
    }

    /** Pak Darmo memancing di tepi danau dengan siklus menunggu, tarikan ikan, gulung senar, & lempar ulang. */
    private fun drawFisher(n: ActorSnap) {
        n.shownYaw = approachAngle(n.shownYaw, n.yaw, .08f)
        val idle = -PI.toFloat() / 2f
        val facingWater = abs(n.shownYaw - idle) < .3f
        val fishing = !n.moving && facingWater && sSeason != Season.WINTER

        val walk = if (n.moving) sin(n.walk * 5.6f) else 0f
        val bob = if (n.moving) abs(walk) * .026f else 0f
        val breath = if (!n.moving) sin(time * 1.3f) * .005f else 0f

        var torsoRx = if (n.moving) 4f else 2f
        var torsoRz = if (n.moving) walk * 2.5f else 0f
        var headRx = if (n.moving) abs(walk) * 2.5f else 4f + sin(time * 1.1f) * 2.2f
        var headRy = if (n.moving) walk * 4f else sin(time * .5f) * 4.5f
        var leftArmRx = if (n.moving) walk * 24f else -14f + sin(time * 1.3f) * 2.2f
        var leftArmRy = 0f
        var leftArmRz = if (n.moving) -5f else -5f
        var rightArmRx = if (n.moving) -114f + walk * 4f else -114f + sin(time * 1.1f) * 2f
        var rightArmRz = -6f

        if (fishing) {
            // Siklus 8 detik: menunggu -> pelampung disambar -> tarik & gulung senar -> lempar ulang
            val c = time % 8f
            val baseRight = -78f
            val baseLeft = -58f
            leftArmRy = 9f
            leftArmRz = 21f
            rightArmRz = -8f
            headRx = 6f + sin(time * 1.0f) * 2f

            var pullDist = 2.1f
            if (c < 4.6f) {
                rightArmRx = baseRight + sin(time * 1.1f) * 2f
                leftArmRx = baseLeft + sin(time * 1.3f + .4f) * 1.8f
                fisherBobY = -.05f + sin(time * 2.4f) * .014f
                fisherBite = 0f
            } else if (c < 5.2f) {
                // Ikan mulai menyambar: pelampung bergetar & tenggelam sedikit
                val u = (c - 4.6f) / .6f
                val env = sin(u * PI.toFloat())
                val dip = sin(u * PI.toFloat() * .5f)
                rightArmRx = baseRight + sin(time * 28f) * (2.5f * env)
                leftArmRx = baseLeft
                torsoRx = 2f + 3f * env
                headRx = 6f + 5f * env
                fisherBobY = -.05f - .06f * dip + sin(time * 34f) * (.02f * env)
                fisherBite = .85f * dip
            } else if (c < 6.7f) {
                // Tarik joran ke atas & gulung senar dengan tangan kiri
                val u = (c - 5.2f) / 1.5f
                val pull = sin(u * PI.toFloat())
                rightArmRx = baseRight - 36f * pull + sin(time * 22f) * (3.5f * pull)
                rightArmRz = -8f - 4f * pull
                leftArmRx = baseLeft - 18f * pull + cos(time * 14f) * (12f * pull)
                leftArmRz = 21f + sin(time * 14f) * (6f * pull)
                torsoRx = 2f - 10f * pull + sin(time * 16f) * (1.2f * pull)
                headRx = 6f - 6f * pull
                headRy = 0f
                pullDist = 2.1f - .38f * pull
                fisherBobY = -.11f + .06f * u + abs(sin(time * 22f)) * (.025f * pull)
                fisherBite = .95f * pull + .15f
            } else if (c < 7.5f) {
                // Ayun lempar ulang (wind-up -> cast forward -> settle)
                val u = (c - 6.7f) / .8f
                if (u < .4f) {
                    val k = sin((u / .4f) * PI.toFloat() * .5f)
                    rightArmRx = baseRight - 46f * k
                    leftArmRx = baseLeft - 14f * k
                    leftArmRz = 21f - 8f * k
                    torsoRx = 2f - 7f * k
                    headRx = 6f - 7f * k
                    fisherBobY = -.05f + .55f * k
                    pullDist = 2.1f - .9f * k
                } else {
                    val k = (u - .4f) / .6f
                    val settle = cos(k * PI.toFloat() * .5f)
                    val whip = sin(k * PI.toFloat())
                    rightArmRx = baseRight - 46f * settle + 14f * whip
                    leftArmRx = baseLeft - 14f * settle
                    leftArmRz = 21f - 8f * settle
                    torsoRx = 2f - 7f * settle + 7f * whip
                    headRx = 6f - 7f * settle + 4f * whip
                    fisherBobY = -.05f + .55f * settle + .35f * whip
                    pullDist = 1.2f + .9f * sin(k * PI.toFloat() * .5f)
                }
                fisherBite = if (u > .82f) .45f * (1f - (u - .82f) / .18f) else 0f
            } else {
                rightArmRx = baseRight + sin(time * 1.1f) * 2f
                leftArmRx = baseLeft + sin(time * 1.3f + .4f) * 1.8f
                fisherBobY = -.05f + sin(time * 2.4f) * .014f
                fisherBite = 0f
            }

            fisherLine = true
            fisherBobX = n.x + sin(n.shownYaw) * pullDist
            fisherBobZ = n.z + cos(n.shownYaw) * pullDist
        }

        beginActor(n.x, bob, n.z, n.shownYaw)
        if (breath != 0f) Matrix.translateM(base, 0, 0f, breath, 0f)
        rotateBaseAt(0f, torsoRx, 0f, torsoRz)
        drawPart(fisherBody, 0f, 0f, 0f)
        drawPart(fisherHead, 0f, FisherModel.HEAD_Y, 0f, headRx, 0f, headRy)
        drawPart(fisherArm, -FisherModel.SHOULDER_X, FisherModel.SHOULDER_Y, 0f, leftArmRx, leftArmRz, leftArmRy)
        drawPart(fisherArm, FisherModel.SHOULDER_X, FisherModel.SHOULDER_Y, 0f, rightArmRx, rightArmRz)
        Matrix.translateM(part, 0, 0f, FisherModel.HAND_Y, 0f)
        draw(tRod, part)
        Matrix.multiplyMV(fisherTip, 0, part, 0, Farmer.ROD_TIP, 0)
    }

    /** Pelampung, ikan yang diangkat, dan pelampung Pak Darmo (benda padat). */
    private fun drawFishingProps() {
        if (sFish == FishPhase.WAIT || sFish == FishPhase.BITE) {
            val y = if (sFish == FishPhase.BITE) -.13f + sin(time * 38f) * .03f else -.05f + sin(time * 3f) * .015f
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, sBobX, y, sBobZ)
            draw(bobber, model)
        }
        if (sFish == FishPhase.CATCH && sCaughtRgb != 0) {
            val c = sCaughtRgb
            tint(((c shr 16) and 255) / 255f * 1.15f, ((c shr 8) and 255) / 255f * 1.15f, (c and 255) / 255f * 1.15f, 1f)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, sPx, 2.05f + abs(sin(time * 6f)) * .08f, sPz)
            Matrix.rotateM(model, 0, time * 160f, 0f, 1f, 0f)
            Matrix.rotateM(model, 0, sin(time * 14f) * 25f, 0f, 0f, 1f)
            Matrix.scaleM(model, 0, 1.4f, 1.4f, 1.4f)
            draw(fishMesh, model)
            tint(1f, 1f, 1f, 1f)
        }
        if (fisherLine && sSeason != Season.WINTER) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, fisherBobX, fisherBobY, fisherBobZ)
            draw(bobber, model)
        }
    }

    /** Senar melengkung dari ujung joran ke pelampung, digambar sebagai butiran kecil. */
    private fun drawFishingLines() {
        val lt = .6f + .4f * daylight
        mode(2)
        tint(.12f * lt, .12f * lt, .12f * lt, .85f)
        if (sFish == FishPhase.WAIT || sFish == FishPhase.BITE) {
            val by = if (sFish == FishPhase.BITE) -.08f else .02f
            stringLine(rodTip[0], rodTip[1], rodTip[2], sBobX, by, sBobZ, if (sFish == FishPhase.BITE) .05f else .35f)
        }
        if (fisherLine && sSeason != Season.WINTER) {
            val sag = .36f * (1f - fisherBite.coerceIn(0f, 1f) * .8f)
            stringLine(fisherTip[0], fisherTip[1], fisherTip[2], fisherBobX, fisherBobY + .07f, fisherBobZ, sag)
            if (fisherBite > .15f) {
                for (k in 0 until 2) {
                    val ph = (time * 2f + k * .5f) % 1f
                    tint(1f, 1f, 1f, .52f * fisherBite.coerceAtMost(1f) * (1f - ph) * lt)
                    ringAt(fisherBobX, -.05f, fisherBobZ, .09f + ph * .4f)
                }
            }
        }
        // Riak di sekitar pelampung saat ikan menyambar.
        if (sFish == FishPhase.BITE) {
            for (k in 0 until 2) {
                val ph = (time * 2.2f + k * .5f) % 1f
                tint(1f, 1f, 1f, .6f * (1f - ph) * lt)
                ringAt(sBobX, -.05f, sBobZ, .1f + ph * .45f)
            }
        }
    }

    private fun stringLine(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, sag: Float) {
        val n = 22
        for (i in 0..n) {
            val t = i / n.toFloat()
            val y = ay + (by - ay) * t - sin(t * PI.toFloat()) * sag
            droplet(ax + (bx - ax) * t, y, az + (bz - az) * t, .008f)
        }
    }

    /** Uap pemandian air panas dan buih yang hanyut di sungai. */
    private fun drawSouthFx() {
        val lt = .6f + .4f * daylight
        mode(2)
        val scx = (SPRING_X0 + SPRING_X1 + 1) / 2f
        val scz = (SPRING_Y0 + SPRING_Y1 + 1) / 2f
        if ((scx - eye[0]) * (scx - eye[0]) + (scz - eye[2]) * (scz - eye[2]) < 55f * 55f) {
            // Uap lebih tebal saat dingin.
            val thick = if (sSeason == Season.WINTER) .5f else .3f
            for (i in 0 until 26) {
                val ph = (time * .22f + i * .618f) % 1f
                val a = i * 2.39996f
                val r = .3f + (i % 5) * .22f
                val x = scx + cos(a) * r + sin(time * .5f + i) * .15f * ph
                val z = scz + sin(a) * r
                tint(lt, lt, lt, thick * (1f - ph) * minOf(1f, ph * 5f))
                droplet(x, -.05f + ph * 1.7f, z, .08f + ph * .22f)
            }
        }
        val rz = (RIVER_Y0 + RIVER_Y1 + 1) / 2f
        if (abs(rz - eye[2]) < 45f) {
            for (i in 0 until 40) {
                val span = 70f
                val x = ((time * (.55f + hash2(i, 3) * .3f) + i * 13.7f) % span) - 7f
                if (abs(x - (TRAIL_X + .5f)) < .7f) continue
                val z = RIVER_Y0 + .3f + hash2(i, 7) * (RIVER_Y1 + 1 - RIVER_Y0 - .6f)
                tint(lt, lt, lt, .45f * lt)
                ringAt(x, -.06f, z, .07f + hash2(i, 9) * .08f)
            }
        }
    }

    private fun drawCow() {
        val c = cowSnap
        c.shownYaw = approachAngle(c.shownYaw, c.yaw, .06f)
        val walk = if (c.moving) sin(c.walk * 7f) * 24f else 0f
        val bob = if (c.moving) abs(sin(c.walk * 7f)) * .026f else 0f
        val breath = if (c.moving) 0f else sin(time * 2f) * .005f
        val cm = cowMeshes[cowVariant.ordinal]
        beginActor(c.x, bob, c.z, c.shownYaw)
        for ((i, lp) in CowModel.legPos.withIndex()) {
            val sgn = if (i == 0 || i == 3) 1f else -1f
            drawPart(cm.leg, lp.first, CowModel.LEG_Y, lp.second, walk * sgn)
        }
        drawPart(cm.body, 0f, breath, 0f)
        val graze = if (c.moving) 0f else max(0f, sin(time * .55f))
        val headRx = if (c.moving) sin(c.walk * 7f) * 5f else graze * 25f + sin(time * 4.5f) * (if (graze > .2f) 4f else 1.5f)
        val headRy = if (c.moving) 0f else sin(time * .4f) * 8f
        drawPart(cm.head, 0f, CowModel.HEAD_Y + breath, CowModel.HEAD_Z, headRx, 0f, headRy)
        drawPart(cm.tail, 0f, CowModel.TAIL_Y + breath, CowModel.TAIL_Z, -12f - abs(sin(time * 2.6f)) * 7f, sin(time * 2.6f) * 22f)
        val marker = when {
            sCowMilk -> milk
            sCowHungry -> alert
            else -> null
        }
        if (marker != null) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, c.x, 1.55f + sin(time * 3f) * .06f, c.z)
            Matrix.rotateM(model, 0, time * 90f, 0f, 1f, 0f)
            draw(marker, model)
        }
    }

    /** Helper siap pakai untuk menggambar Domba di koordinat (x, z) dengan arah [yaw]. */
    fun drawSheep(x: Float, z: Float, yaw: Float, moving: Boolean = false, walk: Float = 0f) {
        val legSwing = if (moving) sin(walk * 8f) * 26f else 0f
        val bob = if (moving) abs(sin(walk * 8f)) * .036f else 0f
        val breath = if (moving) 0f else sin(time * 2.4f) * .005f
        beginActor(x, bob, z, yaw)
        for ((i, lp) in SheepModel.legPos.withIndex()) {
            val sgn = if (i == 0 || i == 3) 1f else -1f
            drawPart(sheepLeg, lp.first, SheepModel.LEG_Y, lp.second, legSwing * sgn)
        }
        drawPart(sheepBody, 0f, breath, 0f)
        val graze = if (moving) 0f else max(0f, sin(time * .75f))
        val headRx = if (moving) sin(walk * 8f) * 5f else graze * 22f + sin(time * 4.8f) * (if (graze > .2f) 3.5f else 1.5f)
        val headRy = if (moving) 0f else sin(time * .6f) * 8f
        val headRz = if (moving) 0f else sin(time * 1.4f) * 3f
        drawPart(sheepHead, 0f, SheepModel.HEAD_Y + breath, SheepModel.HEAD_Z, headRx, headRz, headRy)
        drawPart(sheepTail, 0f, SheepModel.TAIL_Y + breath, SheepModel.TAIL_Z, 5f + abs(sin(time * 4.2f)) * 5f, sin(time * 4.2f) * 14f)
    }

    /** Helper siap pakai untuk menggambar Peri Panen ([SpriteKind.NIC], [SpriteKind.FLAK], atau [SpriteKind.NAK]). */
    fun drawSprite(
        kind: SpriteKind,
        x: Float,
        z: Float,
        yaw: Float,
        moving: Boolean = false,
        walk: Float = 0f,
        cheering: Boolean = false
    ) {
        val sm = spriteMeshes[kind.ordinal]
        val ph = time + kind.ordinal * .9f
        val hop = if (cheering) abs(sin(ph * 5.6f)) * .1f else if (moving) abs(sin(walk * 8f)) * .032f else 0f
        val baseZ = if (kind == SpriteKind.FLAK) 24f else 8f
        beginActor(x, hop, z, yaw)
        val swing = if (moving) sin(walk * 8f) * 32f else if (cheering) -abs(sin(ph * 5.6f)) * 14f else 0f
        drawPart(sm.leg, -kind.hipX, kind.hipY, 0f, swing)
        drawPart(sm.leg, kind.hipX, kind.hipY, 0f, if (moving) -swing else swing)
        val bodyBob = if (moving || cheering) 0f else sin(ph * 2.6f) * .01f
        val leanRz = if (cheering) sin(ph * 5.6f) * 4.5f else if (moving) sin(walk * 8f) * 3f else sin(ph * 1.4f) * 1.8f
        drawPart(sm.torso, 0f, bodyBob, 0f, 0f, leanRz)
        val headRx = if (cheering) -3.5f else if (moving) 2.5f else sin(ph * 1.8f) * 3f
        val headRy = if (moving) sin(walk * 4f) * 4.5f else sin(ph * .9f) * 7f
        val headRz = if (cheering) sin(ph * 5.6f) * 7f else sin(ph * 1.5f) * 2.5f
        drawPart(sm.head, 0f, kind.headY + bodyBob, kind.headZ, headRx, headRz, headRy)
        val armRx = if (cheering) -95f + sin(ph * 11.2f) * 20f else if (moving) -swing * .7f else sin(ph * 2.4f) * 3.5f
        val armRzOut = baseZ + if (cheering) 10f else sin(ph * 2.2f) * 3f
        drawPart(sm.arm, -kind.shoulderX, kind.shoulderY + bodyBob, 0f, armRx, -armRzOut)
        drawPart(sm.arm, kind.shoulderX, kind.shoulderY + bodyBob, 0f, if (cheering) -95f - sin(ph * 11.2f) * 20f else -armRx, armRzOut)
    }

    private fun drawHorse() {
        // Saat ditunggangi, kuda digambar bersama petani di drawRider().
        if (sRiding) return
        val h = horseSnap
        h.shownYaw = approachAngle(h.shownYaw, h.yaw, .07f)
        val walk = if (h.moving) sin(h.walk * 6f) * 28f else 0f
        val bob = if (h.moving) abs(sin(h.walk * 6f)) * .03f else 0f
        val breath = if (h.moving) 0f else sin(time * 1.9f) * .006f
        val hm = horseMeshes[horseVariant.ordinal]
        beginActor(h.x, bob, h.z, h.shownYaw)
        for ((i, lp) in HorseModel.legPos.withIndex()) {
            val sgn = if (i == 0 || i == 3) 1f else -1f
            drawPart(hm.leg, lp.first, HorseModel.LEG_Y, lp.second, walk * sgn)
        }
        drawPart(hm.body, 0f, breath, 0f)
        val headRx = if (h.moving) sin(h.walk * 6f - .4f) * 7f else sin(time * 1.5f) * 5f
        val headRy = if (h.moving) 0f else sin(time * .65f) * 9f
        drawPart(hm.head, 0f, HorseModel.HEAD_Y + breath, HorseModel.HEAD_Z, headRx, 0f, headRy)
        drawPart(hm.tail, 0f, HorseModel.TAIL_Y + breath, HorseModel.TAIL_Z, if (h.moving) 10f else 3f, sin(time * 2.3f) * 15f)
    }

    private fun drawDog() {
        val sleep = sDogSleep
        val walk = if (sDogMoving) sin(sDogWalk * 12f) * 35f else 0f
        val y = if (sleep) -.13f else if (sDogMoving) abs(sin(sDogWalk * 12f)) * .02f else 0f
        val dm = dogMeshes[dogGender.ordinal]
        beginActor(sDogX, y, sDogZ, sDogYaw)
        if (sleep) {
            val chestBreath = 1f + sin(time * 1.8f) * .025f
            drawPart(dm.body, 0f, 0f, 0f, 0f, 0f, 0f, 1f, chestBreath, 1f)
            drawPart(dm.head, 0f, DogModel.HEAD_Y, DogModel.HEAD_Z, 16f, 8f)
            drawPart(dm.tail, 0f, DogModel.TAIL_Y, DogModel.TAIL_Z, 14f, 0f)
            return
        }
        for ((i, lp) in DogModel.legPos.withIndex()) {
            val sgn = if (i == 0 || i == 3) 1f else -1f
            drawPart(dm.leg, lp.first, DogModel.LEG_Y, lp.second, walk * sgn)
        }
        val breath = if (sDogMoving) 0f else sin(time * 2.8f) * .004f
        drawPart(dm.body, 0f, breath, 0f)
        val headRx = if (sDogMoving) -4f + sin(sDogWalk * 12f) * 6f else -3f + sin(time * 2.4f) * 3.5f
        val headRz = if (sDogMoving) 0f else sin(time * 1.1f) * 12f
        val headRy = if (sDogMoving) 0f else sin(time * .8f) * 9f
        drawPart(dm.head, 0f, DogModel.HEAD_Y + breath, DogModel.HEAD_Z, headRx, headRz, headRy)
        val wagSpeed = if (sDogMoving) 16f else 11f
        val wag = sin(time * wagSpeed) * 34f
        drawPart(dm.tail, 0f, DogModel.TAIL_Y + breath, DogModel.TAIL_Z, -6f - abs(sin(time * wagSpeed)) * 6f, wag)
    }

    private fun drawRumi(n: ActorSnap) {
        n.shownYaw = approachAngle(n.shownYaw, n.yaw, .12f)
        if (lying) {
            beginActor(n.x, 0f, n.z, n.shownYaw)
            drawPart(rumiBody, 0f, 0f, 0f)
            drawPart(rumiHead, 0f, VillagerModel.HEAD_Y, 0f)
            drawPart(rumiArm, -VillagerModel.SHOULDER_X, VillagerModel.SHOULDER_Y, 0f, 0f, -6f)
            drawPart(rumiArm, VillagerModel.SHOULDER_X, VillagerModel.SHOULDER_Y, 0f, 0f, 6f)
            return
        }
        val walk = if (n.moving) sin(n.walk * 6f) else 0f
        val bob = if (n.moving) abs(walk) * .028f else 0f
        val breath = if (n.moving) 0f else sin(time * 1.8f) * .005f
        beginActor(n.x, bob, n.z, n.shownYaw)
        Matrix.translateM(base, 0, 0f, breath, 0f)
        rotateBaseAt(0f, 0f, 0f, if (n.moving) walk * 2.2f else 0f)
        drawPart(rumiBody, 0f, 0f, 0f)
        val headRx = if (n.moving) abs(walk) * 2.5f else sin(time * 1.4f) * 3f
        val headRy = if (n.moving) walk * 4f else sin(time * .65f) * 7f
        drawPart(rumiHead, 0f, VillagerModel.HEAD_Y, 0f, headRx, 0f, headRy)
        val armIdle = if (n.moving) 0f else sin(time * 1.8f) * 3f
        drawPart(rumiArm, -VillagerModel.SHOULDER_X, VillagerModel.SHOULDER_Y, 0f, walk * 25f + armIdle, -6f)
        drawPart(rumiArm, VillagerModel.SHOULDER_X, VillagerModel.SHOULDER_Y, 0f, -walk * 25f - armIdle, 6f)
    }

    /** Pak Wiryo berdiri di belakang meja lapak, menghadap selatan, sesekali melambai. */
    private fun drawMerchant() {
        val x = STALL_X + 1f
        val z = STALL_Y + .3f
        val breath = sin(time * 1.6f) * .006f
        val wave = sin(time * 1.1f)
        val waving = wave > .6f
        beginActor(x, 0f, z, 0f)
        Matrix.translateM(base, 0, 0f, breath, 0f)
        drawPart(merchantBody, 0f, 0f, 0f)
        val headRx = if (waving) -3f else sin(time * 1.3f) * 2.5f
        val headRz = if (waving) -4f else 0f
        val headRy = if (waving) sin(time * 1.8f) * 6f else sin(time * .75f) * 8f
        drawPart(merchantHead, 0f, MerchantModel.HEAD_Y, 0f, headRx, headRz, headRy)
        drawPart(merchantArm, -MerchantModel.SHOULDER_X, MerchantModel.SHOULDER_Y, 0f, sin(time * 1.6f) * 3f, -6f)
        val up = if (waving) -150f + sin(time * 9f) * 18f else -14f + sin(time * 1.6f) * 3f
        drawPart(merchantArm, MerchantModel.SHOULDER_X, MerchantModel.SHOULDER_Y, 0f, up, if (waving) 10f else 7f)
    }

    private fun drawGaddiel(n: ActorSnap) {
        n.shownYaw = approachAngle(n.shownYaw, n.yaw, .12f)
        if (lying) {
            beginActor(n.x, 0f, n.z, n.shownYaw)
            drawPart(gLeg, -GaddielModel.HIP_X, GaddielModel.HIP_Y, 0f)
            drawPart(gLeg, GaddielModel.HIP_X, GaddielModel.HIP_Y, 0f)
            drawPart(gTorso, 0f, 0f, 0f)
            drawPart(gHead, 0f, GaddielModel.HEAD_Y, 0f)
            drawPart(gArm, -GaddielModel.SHOULDER_X, GaddielModel.SHOULDER_Y, 0f, 0f, -5f)
            drawPart(gArm, GaddielModel.SHOULDER_X, GaddielModel.SHOULDER_Y, 0f, 0f, 5f)
            return
        }
        val walk = if (n.moving) sin(n.walk * 5.6f) else 0f
        val swing = walk * 34f
        val bob = if (n.moving) abs(walk) * .036f else 0f
        val breath = if (n.moving) 0f else sin(time * 2f + 1f) * .005f
        beginActor(n.x, bob, n.z, n.shownYaw)
        drawPart(gLeg, -GaddielModel.HIP_X, GaddielModel.HIP_Y, 0f, swing)
        drawPart(gLeg, GaddielModel.HIP_X, GaddielModel.HIP_Y, 0f, -swing)
        if (breath != 0f) Matrix.translateM(base, 0, 0f, breath, 0f)
        if (n.moving) rotateBaseAt(GaddielModel.HIP_Y, 5f, -walk * 6.5f, 0f)
        drawPart(gTorso, 0f, 0f, 0f)
        val headRx = if (n.moving) -2f + abs(walk) * 2f else sin(time * 1.4f + .5f) * 2.5f
        val headRy = if (n.moving) walk * 4f else sin(time * .65f + .8f) * 6.5f
        drawPart(gHead, 0f, GaddielModel.HEAD_Y, 0f, headRx, 0f, headRy)
        val armIdle = if (n.moving) 0f else sin(time * 2f + 1f) * 2.5f
        drawPart(gArm, -GaddielModel.SHOULDER_X, GaddielModel.SHOULDER_Y, 0f, -swing * .8f + armIdle, -5f)
        drawPart(gArm, GaddielModel.SHOULDER_X, GaddielModel.SHOULDER_Y, 0f, swing * .8f - armIdle, 5f)
    }

    private fun updateCamera(dt: Float) {
        val tx: Float; val ty: Float; val tz: Float
        val dist: Float; val height: Float; val yaw: Float
        val indoor = sRoom != null && !sTitle
        if (sTitle) {
            tx = MAP_W / 2f; ty = 0f; tz = VALLEY_H / 2f
            dist = 30f; height = 15f; yaw = time * .04f
        } else if (indoor) {
            // Sedikit lebih dekat dan lebih tinggi supaya terlihat melewati perabot.
            tx = sPx; ty = .8f; tz = sPz
            dist = 6.6f; height = 5.0f; yaw = sCamYaw
        } else {
            tx = sPx; ty = .9f; tz = sPz
            dist = 7.4f; height = 4.6f; yaw = sCamYaw
        }
        val ex = tx + sin(yaw) * dist
        val ez = tz + cos(yaw) * dist
        val ey = if (indoor) ty + height else max(ty + height, groundHeight(ex, ez) + 1.2f)
        val far = abs(ex - eye[0]) + abs(ez - eye[2]) > 12f
        if (!camReady || far) {
            eye[0] = ex; eye[1] = ey; eye[2] = ez
            look[0] = tx; look[1] = ty; look[2] = tz
            camReady = true
        } else {
            val k = 1f - exp(-dt * 7f)
            eye[0] += (ex - eye[0]) * k; eye[1] += (ey - eye[1]) * k; eye[2] += (ez - eye[2]) * k
            look[0] += (tx - look[0]) * k; look[1] += (ty - look[1]) * k; look[2] += (tz - look[2]) * k
        }
        Matrix.setLookAtM(view, 0, eye[0], eye[1], eye[2], look[0], look[1], look[2], 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)
    }

    // ---------------------------------------------------------------- di dalam rumah

    private fun drawInterior(room: Interior, dt: Float) {
        val rm = roomMeshes.getOrPut(room.id) { RoomMeshes(buildInterior(room)) }
        computeLight()
        // Warna langit di luar, terlihat lewat kaca jendela dan lubang pintu.
        val wr = ((horizon[0] * .65f + zenith[0] * .35f) * 1.1f).coerceAtMost(1f)
        val wg = ((horizon[1] * .65f + zenith[1] * .35f) * 1.1f).coerceAtMost(1f)
        val wb = ((horizon[2] * .65f + zenith[2] * .35f) * 1.1f).coerceAtMost(1f)
        indoorLight()
        updateCamera(dt)

        val vr = ((ROOM_VOID shr 16) and 255) / 255f
        val vg = ((ROOM_VOID shr 8) and 255) / 255f
        val vb = (ROOM_VOID and 255) / 255f
        GL.glClearColor(vr, vg, vb, 1f)
        GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT)
        val s = shader
        GL.glUseProgram(s.program)
        GL.glUniformMatrix4fv(s.uVP, 1, false, vp, 0)
        GL.glUniform3fv(s.uSunDir, 1, sunDir, 0)
        GL.glUniform3fv(s.uSunCol, 1, sunCol, 0)
        GL.glUniform3fv(s.uSkyCol, 1, skyCol, 0)
        GL.glUniform3fv(s.uGroundCol, 1, groundCol, 0)
        GL.glUniform3f(s.uFogCol, vr, vg, vb)
        GL.glUniform3fv(s.uHorizon, 1, horizon, 0)
        GL.glUniform3fv(s.uZenith, 1, zenith, 0)
        GL.glUniform2f(s.uFog, fogNear, fogFar)
        GL.glUniform3f(s.uCam, eye[0], eye[1], eye[2])
        GL.glUniform1f(s.uTime, time)

        // Ruangan, dinding (penuh atau terpotong), lalu orang-orangnya.
        mode(0)
        tint(1f, 1f, 1f, 1f)
        Matrix.setIdentityM(model, 0)
        draw(rm.room, model)
        for (i in 0 until 4) draw(if (wallVisible(room, i)) rm.full[i] else rm.stub[i], model)
        drawFarmer()
        if (ownerSnap.visible) drawOwner(room)

        // Kaca jendela dan cahaya lampu/api tidak terkena pencahayaan.
        mode(2)
        Matrix.setIdentityM(model, 0)
        tint(wr, wg, wb, 1f)
        for (i in 0 until 4) if (wallVisible(room, i)) draw(rm.glass[i], model)
        val flicker = .88f + .08f * sin(time * 11f) + .04f * sin(time * 23f + 1.3f)
        tint(flicker, flicker, flicker, 1f)
        draw(rm.glow, model)

        // Bayangan lembut
        GL.glEnable(GL.GL_BLEND)
        GL.glDepthMask(false)
        GL.glEnable(GL.GL_POLYGON_OFFSET_FILL)
        GL.glPolygonOffset(-1f, -2f)
        tint(1f, 1f, 1f, 1f)
        Matrix.setIdentityM(model, 0)
        draw(rm.shadows, model)
        blob(sPx, sPz, .32f, .3f)
        if (ownerSnap.visible && !ownerAsleep) blob(ownerSnap.x, ownerSnap.z, .32f, .3f)
        GL.glDisable(GL.GL_POLYGON_OFFSET_FILL)
        GL.glDepthMask(true)
        GL.glDisable(GL.GL_BLEND)
    }

    /**
     * Dinding digambar penuh hanya jika kamera ada di sisi dalam bidang dinding itu.
     * Kalau kamera di sisi luar, dinding itu bisa menutupi ruangan, jadi diganti versi rendahnya.
     */
    private fun wallVisible(room: Interior, side: Int): Boolean = when (side) {
        0 -> eye[2] > 0f
        1 -> eye[0] > 0f
        2 -> eye[0] < room.w
        else -> eye[2] < room.h
    }

    /** Cahaya dalam ruangan: terang netral di siang hari, hangat seperti lampu di malam hari. */
    private fun indoorLight() {
        val d = ((daylight - .35f) / .6f).coerceIn(0f, 1f)
        fun lerp3(out: FloatArray, nr: Float, ng: Float, nb: Float, dr: Float, dg: Float, db: Float) {
            out[0] = nr + (dr - nr) * d
            out[1] = ng + (dg - ng) * d
            out[2] = nb + (db - nb) * d
        }
        lerp3(sunCol, .64f, .48f, .3f, .6f, .57f, .52f)
        lerp3(skyCol, .38f, .31f, .26f, .54f, .53f, .52f)
        lerp3(groundCol, .3f, .23f, .18f, .45f, .41f, .37f)
        val l = sqrt(.25f * .25f + .9f * .9f + .35f * .35f)
        sunDir[0] = -.25f / l; sunDir[1] = .9f / l; sunDir[2] = .35f / l
        fogNear = 80f; fogFar = 200f
    }

    /** Pemilik rumah: berdiri/berjalan, atau berbaring di kasurnya di bawah selimut kalau sedang tidur. */
    private fun drawOwner(room: Interior) {
        val s = ownerSnap
        val bed = room.bed
        if (!ownerAsleep || bed == null) {
            if (ownerId == "gaddiel") drawGaddiel(s) else drawRumi(s)
            return
        }
        val top = bedTop(room)
        val cx = bed.x + bed.w / 2f
        s.x = cx; s.z = bed.y + 1.62f; s.moving = false; s.yaw = 0f; s.shownYaw = 0f
        lying = true
        lift = top + .14f
        if (ownerId == "gaddiel") drawGaddiel(s) else drawRumi(s)
        lying = false
        lift = 0f
        val c = blanketColor(room)
        tint(((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f, 1f)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, cx, top + .1f, bed.y + 1.2f)
        Matrix.scaleM(model, 0, .86f, .72f, 1f)
        draw(blanket, model)
        tint(1f, 1f, 1f, 1f)
    }

    /** Layar hitam yang memudar, digambar di atas segalanya dalam ruang layar. */
    private fun drawFade(dt: Float) {
        if (fade <= 0f) return
        fade = (fade - dt * 2.6f).coerceAtLeast(0f)
        Matrix.setIdentityM(model, 0)
        GL.glUniformMatrix4fv(shader.uVP, 1, false, model, 0)
        GL.glDisable(GL.GL_DEPTH_TEST)
        GL.glEnable(GL.GL_BLEND)
        mode(2)
        tint(1f, 1f, 1f, fade.coerceAtMost(1f))
        draw(fadeQuad, model)
        GL.glDisable(GL.GL_BLEND)
        GL.glEnable(GL.GL_DEPTH_TEST)
    }

    // ---------------------------------------------------------------- waktu & cuaca

    private class Key(val t: Float, val sun: Int, val sky: Int, val ground: Int, val horizon: Int, val zenith: Int)

    private val keys = listOf(
        Key(5f * 60, 0x3A3A60, 0x2A3560, 0x1E2230, 0x4A4D78, 0x1A2350),
        Key(6.5f * 60, 0xFFB37A, 0x8E8FB8, 0x5A4A48, 0xF7B98A, 0x6A8CC8),
        Key(9f * 60, 0xFFF1D6, 0xA8C8F0, 0x6E7A55, 0xCFE4F5, 0x4F92DE),
        Key(15f * 60, 0xFFF1D6, 0xA8C8F0, 0x6E7A55, 0xCFE4F5, 0x4F92DE),
        Key(17.5f * 60, 0xFFA060, 0xB09AB0, 0x6A5040, 0xFFB070, 0x7080C0),
        Key(19f * 60, 0x6A5A90, 0x48508A, 0x2A2838, 0x8A6A9A, 0x283668),
        Key(21f * 60, 0x3A4670, 0x26305A, 0x15182A, 0x2E3A66, 0x101838),
        Key(24f * 60, 0x3A4670, 0x26305A, 0x15182A, 0x2E3A66, 0x101838)
    )

    private fun computeLight() {
        val m = if (sTitle) 8.5f * 60 else sMinutes
        var i = 0
        while (i < keys.size - 2 && m > keys[i + 1].t) i++
        val a = keys[i]
        val b = keys[i + 1]
        val t = ((m - a.t) / (b.t - a.t)).coerceIn(0f, 1f)
        var sun = mix(a.sun, b.sun, t)
        var sky = mix(a.sky, b.sky, t)
        var ground = mix(a.ground, b.ground, t)
        var hor = mix(a.horizon, b.horizon, t)
        var zen = mix(a.zenith, b.zenith, t)
        fogNear = 28f; fogFar = 150f
        when (sWeather) {
            Weather.RAIN -> {
                sun = shade(mix(sun, 0x9AA3AD, .6f), .55f)
                sky = mix(sky, 0x8C96A0, .55f); ground = mix(ground, 0x50555A, .5f)
                hor = mix(hor, 0x9AA3AD, .7f); zen = mix(zen, 0x6E7884, .7f)
                fogNear = 10f; fogFar = 75f
            }
            Weather.SNOW -> {
                sun = mix(sun, 0xDDE4EE, .4f)
                sky = mix(sky, 0xC8D0DC, .4f); hor = mix(hor, 0xDCE3EC, .6f); zen = mix(zen, 0xAEB8C6, .5f)
                fogNear = 14f; fogFar = 95f
            }
            Weather.SUNNY -> Unit
        }
        rgb(sun, sunCol, .78f)
        rgb(sky, skyCol, .52f)
        rgb(ground, groundCol, .5f)
        rgb(hor, horizon, 1f)
        rgb(zen, zenith, 1f)
        daylight = ((sunCol[0] + sunCol[1] + sunCol[2]) / 2.2f).coerceIn(0f, 1f)

        val dayT = ((m - 6f * 60) / (13f * 60)).coerceIn(0f, 1f)
        val ang = dayT * PI.toFloat()
        var dx = cos(ang) * .9f
        var dy = max(sin(ang), .25f)
        var dz = .55f
        if (m > 19.5f * 60 || m < 5.5f * 60) { dx = -.3f; dy = .8f; dz = .45f }
        val l = sqrt(dx * dx + dy * dy + dz * dz)
        sunDir[0] = dx / l; sunDir[1] = dy / l; sunDir[2] = dz / l
    }

    private fun rgb(c: Int, out: FloatArray, f: Float) {
        out[0] = ((c shr 16) and 255) / 255f * f
        out[1] = ((c shr 8) and 255) / 255f * f
        out[2] = (c and 255) / 255f * f
    }
}
