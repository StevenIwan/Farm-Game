package org.iwan.FarmGame.game

import android.opengl.GLSurfaceView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.iwan.FarmGame.gl.GameRenderer
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import kotlin.math.sin

private val Parchment = Color(0xFFF6EBD3)
private val ParchmentDark = Color(0xFFE6D3AE)
private val Bark = Color(0xFF5B3F28)
private val Ink = Color(0xFF3E2A1C)
private val Leaf = Color(0xFF5E9E43)
private val Serif = FontFamily.Serif

@Composable
fun GameScreen(g: GameState, onGlView: (GLSurfaceView?) -> Unit) {
    val ctx = LocalContext.current

    LaunchedEffect(g) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                g.update(dt)
            }
            if (g.pendingSave) {
                g.pendingSave = false
                g.save(ctx)
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { c ->
                GLSurfaceView(c).apply {
                    setEGLContextClientVersion(3)
                    setEGLConfigChooser(MsaaConfigChooser())
                    preserveEGLContextOnPause = true
                    setRenderer(GameRenderer(g))
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    onGlView(this)
                }
            },
            onRelease = { onGlView(null) },
            modifier = Modifier.fillMaxSize()
        )
        WeatherOverlay(g)

        // Geser di area kosong untuk memutar kamera.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        g.camYaw -= drag.x * 0.006f
                    }
                }
        )

        if (!g.showTitle) {
            var toolsHidden by rememberSaveable { mutableStateOf(false) }
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    DateCard(g)
                    Spacer(Modifier.weight(1f))
                    InventoryCard(g)
                }
                Spacer(Modifier.weight(1f))
                // Landscape: joystick kiri, bilah alat di tengah bawah, tombol aksi kanan.
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                    Joystick(g)
                    Spacer(Modifier.weight(1f))
                    if (!toolsHidden) {
                        ToolBar(g, Modifier.padding(bottom = 6.dp)) { toolsHidden = true }
                        Spacer(Modifier.weight(1f))
                    } else {
                        ToolChip(g, Modifier.padding(bottom = 18.dp)) { toolsHidden = false }
                    }
                    ActionButton(g)
                }
            }
        }

        g.toast?.let { msg ->
            Text(
                msg,
                color = Color.White,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 14.dp, start = 24.dp, end = 24.dp)
                    .widthIn(max = 420.dp)
                    .background(Color(0xCC2A1D12), RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }

        if (g.shopOpen) ShopPanel(g)
        if (g.merchantOpen) MerchantPanel(g)
        if (g.bagOpen) BagPanel(g)
        g.giftTarget?.let { GiftPanel(g, it) }
        // Dialog di atas toko, supaya konfirmasi Pak Danu terlihat saat toko masih terbuka.
        g.dialog?.let { DialogBox(g, it, Modifier.align(Alignment.BottomCenter)) }
        g.dayReport?.let { DayReport(it) { g.dayReport = null } }
        if (g.showTitle) TitleScreen(g)
    }
}

// ---------------------------------------------------------------- HUD

@Composable
private fun DateCard(g: GameState) {
    g.ui
    Column(
        Modifier
            .shadow(6.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Parchment, ParchmentDark)))
            .border(2.dp, Bark, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text("${g.weekdayName()} · Musim ${g.season.label} · Hari ${g.day}", color = Bark, fontSize = 12.sp, fontFamily = Serif, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(g.timeText(), color = Ink, fontSize = 28.sp, fontFamily = Serif, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            WeatherIcon(g.weather, Modifier.size(24.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${g.gold} G", color = Color(0xFF9A6A10), fontSize = 15.sp, fontFamily = Serif, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            StaminaBar(g.stamina / MAX_STAMINA.toFloat())
        }
    }
}

@Composable
private fun StaminaBar(f: Float) {
    Canvas(Modifier.width(70.dp).height(9.dp)) {
        drawRoundRect(Color(0x553E2A1C), cornerRadius = CornerRadius(size.height / 2))
        val c = if (f > .3f) Color(0xFF7DBB3C) else Color(0xFFD8452F)
        drawRoundRect(c, size = Size(size.width * f.coerceIn(0f, 1f), size.height), cornerRadius = CornerRadius(size.height / 2))
    }
}

@Composable
private fun InventoryCard(g: GameState) {
    g.ui
    Column(
        horizontalAlignment = Alignment.End,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x993E2A1C))
            .clickable { g.bagOpen = true }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        val style = TextStyle(color = Color.White, fontSize = 12.sp, fontFamily = Serif)
        Text("Tas ${g.bag.values.sum()} ▸", style = style.copy(fontWeight = FontWeight.Bold))
        Text("Air ${g.water}/$CAN_CAPACITY", style = style)
        Text("Pakan ${g.fodder}", style = style)
        Text("Tahun ${g.year}", style = style)
    }
}

@Composable
private fun WeatherIcon(w: Weather, modifier: Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2
        when (w) {
            Weather.SUNNY -> {
                for (i in 0 until 8) {
                    val a = i / 8f * 2f * Math.PI.toFloat()
                    drawLine(Color(0xFFF2A93B), c + Offset(kotlin.math.cos(a), sin(a)) * r * .62f, c + Offset(kotlin.math.cos(a), sin(a)) * r * .95f, r * .14f, StrokeCap.Round)
                }
                drawCircle(Color(0xFFF7C948), r * .45f, c)
            }
            Weather.RAIN -> {
                drawCloud(c, r, Color(0xFF8E99A6))
                for (i in 0..2) {
                    val x = c.x - r * .45f + i * r * .45f
                    drawLine(Color(0xFF4A8FD0), Offset(x, c.y + r * .35f), Offset(x - r * .12f, c.y + r * .8f), r * .12f, StrokeCap.Round)
                }
            }
            Weather.SNOW -> {
                drawCloud(c, r, Color(0xFFB8C4D0))
                for (i in 0..2) drawCircle(Color.White, r * .1f, Offset(c.x - r * .45f + i * r * .45f, c.y + r * .62f))
            }
        }
    }
}

private fun DrawScope.drawCloud(c: Offset, r: Float, col: Color) {
    drawCircle(col, r * .35f, c + Offset(-r * .3f, -r * .05f))
    drawCircle(col, r * .45f, c + Offset(r * .1f, -r * .2f))
    drawRoundRect(col, Offset(c.x - r * .65f, c.y - r * .05f), Size(r * 1.3f, r * .4f), CornerRadius(r * .2f))
}

/** Bilah alat yang sedang disembunyikan: hanya ikon alat aktif. Ketuk untuk menampilkan lagi. */
@Composable
private fun ToolChip(g: GameState, modifier: Modifier, onShow: () -> Unit) {
    g.ui
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(end = 18.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0x883E2A1C))
            .clickable(onClick = onShow)
            .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFFFFE6A3))
                .border(2.dp, Color(0xFFE0902A), CircleShape)
        ) {
            ToolIcon(g.tool, g.seedChoice, Modifier.size(26.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text("Alat ▲", color = Color.White, fontSize = 12.sp, fontFamily = Serif, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ToolBar(g: GameState, modifier: Modifier, onHide: () -> Unit) {
    g.ui
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0x883E2A1C))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Tool.entries.forEach { t ->
            val selected = g.tool == t
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(if (selected) 6.dp else 0.dp, CircleShape)
                        .clip(CircleShape)
                        .background(if (selected) Color(0xFFFFE6A3) else Parchment)
                        .border(if (selected) 3.dp else 1.5.dp, if (selected) Color(0xFFE0902A) else Bark, CircleShape)
                        .clickable { g.selectTool(t) }
                ) {
                    ToolIcon(t, g.seedChoice, Modifier.size(32.dp))
                }
                val sub = when (t) {
                    Tool.SEEDS -> "${g.seedChoice.label} ${g.seeds[g.seedChoice] ?: 0}"
                    else -> t.label
                }
                Text(sub, color = Color.White, fontSize = 10.sp, fontFamily = Serif, maxLines = 1)
            }
        }
        // Tombol sembunyikan
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(0x55000000))
                .border(1.5.dp, Parchment.copy(alpha = .7f), CircleShape)
                .clickable(onClick = onHide)
        ) {
            Text("▼", color = Parchment, fontSize = 13.sp)
        }
    }
}

@Composable
private fun ToolIcon(t: Tool, seed: CropType, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val wood = Color(0xFF8E6A44)
        when (t) {
            Tool.HAND -> {
                val skin = Color(0xFFEDC39A)
                drawRoundRect(skin, Offset(w * .25f, w * .42f), Size(w * .5f, w * .45f), CornerRadius(w * .14f))
                for (i in 0..3) drawRoundRect(skin, Offset(w * (.26f + i * .125f), w * .16f + (if (i == 0 || i == 3) w * .06f else 0f)), Size(w * .1f, w * .36f), CornerRadius(w * .05f))
                drawRoundRect(skin, Offset(w * .08f, w * .46f), Size(w * .26f, w * .1f), CornerRadius(w * .05f))
                drawRoundRect(Color(0xFFB98A62), Offset(w * .25f, w * .42f), Size(w * .5f, w * .45f), CornerRadius(w * .14f), style = Stroke(w * .03f))
            }
            Tool.HOE -> {
                drawLine(wood, Offset(w * .2f, w * .9f), Offset(w * .72f, w * .18f), w * .1f, StrokeCap.Round)
                val blade = Path().apply {
                    moveTo(w * .62f, w * .1f); lineTo(w * .95f, w * .22f); lineTo(w * .88f, w * .42f); lineTo(w * .66f, w * .3f); close()
                }
                drawPath(blade, Color(0xFF9AA0A6))
            }
            Tool.CAN -> {
                val green = Color(0xFF4F8F5A)
                drawRoundRect(green, Offset(w * .18f, w * .38f), Size(w * .5f, w * .48f), CornerRadius(w * .08f))
                drawLine(green, Offset(w * .62f, w * .62f), Offset(w * .92f, w * .3f), w * .09f, StrokeCap.Round)
                drawArc(Color(0xFF3E7348), 180f, 180f, false, Offset(w * .22f, w * .18f), Size(w * .42f, w * .42f), style = Stroke(w * .07f))
            }
            Tool.SEEDS -> {
                val bag = Path().apply {
                    moveTo(w * .35f, w * .25f); lineTo(w * .65f, w * .25f)
                    quadraticTo(w * .9f, w * .55f, w * .78f, w * .9f); lineTo(w * .22f, w * .9f)
                    quadraticTo(w * .1f, w * .55f, w * .35f, w * .25f); close()
                }
                drawPath(bag, Color(0xFFC9A86A))
                drawLine(Color(0xFF8E6A44), Offset(w * .33f, w * .27f), Offset(w * .67f, w * .27f), w * .07f, StrokeCap.Round)
                val sc = Color(0xFF000000 or seed.rgb.toLong())
                drawCircle(sc, w * .14f, Offset(w * .5f, w * .6f))
                drawCircle(Color(0x553E2A1C), w * .14f, Offset(w * .5f, w * .6f), style = Stroke(w * .03f))
            }
            Tool.FODDER -> {
                val hay = Color(0xFFD8B24C)
                drawRoundRect(hay, Offset(w * .15f, w * .3f), Size(w * .7f, w * .5f), CornerRadius(w * .1f))
                for (i in 0..4) drawLine(Color(0xFFB08A2E), Offset(w * (.22f + i * .14f), w * .34f), Offset(w * (.2f + i * .14f), w * .76f), w * .03f)
                drawLine(Color(0xFF9E3A2E), Offset(w * .15f, w * .55f), Offset(w * .85f, w * .55f), w * .06f)
            }
            Tool.ROD -> {
                drawLine(Color(0xFFC9A060), Offset(w * .15f, w * .92f), Offset(w * .82f, w * .1f), w * .06f, StrokeCap.Round)
                drawLine(Color(0xFF3A2A1E), Offset(w * .15f, w * .92f), Offset(w * .3f, w * .74f), w * .1f, StrokeCap.Round)
                drawCircle(Color(0xFF8A9198), w * .08f, Offset(w * .32f, w * .8f))
                val line = Path().apply {
                    moveTo(w * .82f, w * .1f)
                    quadraticTo(w * .9f, w * .45f, w * .78f, w * .66f)
                }
                drawPath(line, Color(0xFF3E2A1C), style = Stroke(w * .025f))
                drawCircle(Color(0xFFE53935), w * .07f, Offset(w * .78f, w * .7f))
                drawCircle(Color(0xFFF7F3EA), w * .07f, Offset(w * .78f, w * .7f), style = Stroke(w * .025f))
            }
            Tool.PICKAXE -> {
                drawLine(wood, Offset(w * .25f, w * .9f), Offset(w * .62f, w * .25f), w * .1f, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * .12f, w * .32f)
                    quadraticTo(w * .5f, w * .02f, w * .92f, w * .3f)
                    lineTo(w * .86f, w * .38f)
                    quadraticTo(w * .52f, w * .18f, w * .18f, w * .4f)
                    close()
                }
                drawPath(head, Color(0xFF8A9198))
                drawCircle(Color(0xFF5E646A), w * .07f, Offset(w * .55f, w * .19f))
            }
        }
    }
}

@Composable
private fun Joystick(g: GameState) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier
            .size(150.dp)
            .pointerInput(Unit) {
                val radius = size.width / 2f
                val maxR = radius * .62f
                awaitEachGesture {
                    val down = awaitFirstDown()
                    fun move(pos: Offset) {
                        var v = pos - Offset(radius, radius)
                        val len = v.getDistance()
                        if (len > maxR) v *= maxR / len
                        knob = v
                        g.joyX = v.x / maxR
                        g.joyY = v.y / maxR
                    }
                    move(down.position)
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        move(ch.position)
                        ch.consume()
                    }
                    knob = Offset.Zero
                    g.joyX = 0f
                    g.joyY = 0f
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2
            drawCircle(Color(0x44000000), r * .92f, c)
            drawCircle(Color(0x88F6EBD3), r * .92f, c, style = Stroke(r * .04f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6E0), Color(0xFFD9C29A)), c + knob, r * .4f), r * .36f, c + knob)
            drawCircle(Bark, r * .36f, c + knob, style = Stroke(r * .04f))
        }
    }
}

@Composable
private fun ActionButton(g: GameState) {
    val label = g.hint
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(end = 6.dp, bottom = 12.dp)
            .size(104.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF8FCB5A), Color(0xFF4E8A2E))))
            .border(4.dp, Color(0xFF2F5A1C), CircleShape)
            .pointerInput(Unit) { detectTapGestures { g.act() } }
    ) {
        Text(
            label.ifEmpty { "Aksi" },
            color = Color.White,
            fontSize = if (label.length > 7) 15.sp else 19.sp,
            fontFamily = Serif,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            style = TextStyle(shadow = Shadow(Color(0x88000000), Offset(0f, 3f), 4f))
        )
    }
}

@Composable
private fun WeatherOverlay(g: GameState) {
    Canvas(Modifier.fillMaxSize()) {
        g.frame
        // Di dalam rumah tidak ada hujan atau salju.
        if (g.inside != null) return@Canvas
        when (g.weather) {
            Weather.RAIN -> for (i in 0 until 90) {
                val sx = ((i * 97) % 100) / 100f * size.width
                val speed = 1100f + (i % 5) * 140f
                val sy = ((g.clock * speed + i * 211) % (size.height + 60f)) - 30f
                drawLine(Color(0x88C8E0F0), Offset(sx, sy), Offset(sx - 8f, sy + 30f), 2.5f)
            }
            Weather.SNOW -> for (i in 0 until 80) {
                val baseX = ((i * 53) % 100) / 100f * size.width
                val sx = baseX + sin(g.clock + i) * 22f
                val sy = ((g.clock * (55f + i % 4 * 20f) + i * 137) % (size.height + 20f)) - 10f
                drawCircle(Color.White.copy(alpha = .85f), 3f + i % 4, Offset(sx, sy))
            }
            Weather.SUNNY -> Unit
        }
    }
}

// ---------------------------------------------------------------- panel

@Composable
private fun DialogBox(g: GameState, d: Dialog, modifier: Modifier) {
    Box(
        modifier
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .widthIn(max = 680.dp)
            .fillMaxWidth()
    ) {
        Column(
            Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Parchment, ParchmentDark)))
                .border(3.dp, Bark, RoundedCornerShape(18.dp))
                .clickable { g.advanceDialog() }
                .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 14.dp)
        ) {
            Text(d.pages[d.page], color = Ink, fontSize = 17.sp, fontFamily = Serif, lineHeight = 24.sp)
            if (d.isLast && d.onYes != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 14.dp)) {
                    PillButton("Ya", Leaf) { g.answer(true) }
                    PillButton("Tidak", Bark) { g.answer(false) }
                }
            } else {
                Text("▼", color = Bark, fontSize = 14.sp, modifier = Modifier.align(Alignment.End))
            }
        }
        d.speaker?.let {
            Text(
                it,
                color = Color.White,
                fontSize = 14.sp,
                fontFamily = Serif,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(start = 18.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Bark)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun PillButton(text: String, color: Color, onClick: () -> Unit) {
    Text(
        text,
        color = Color.White,
        fontFamily = Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 9.dp)
    )
}

@Composable
private fun ShopPanel(g: GameState) {
    g.ui
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .shadow(12.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Parchment, ParchmentDark)))
                .border(3.dp, Bark, RoundedCornerShape(18.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Toko Pak Danu", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink, fontFamily = Serif)
            Text("Uangmu: ${g.gold} G", color = Color(0xFF9A6A10), fontSize = 14.sp, fontFamily = Serif)
            Spacer(Modifier.height(10.dp))

            val seasonal = CropType.entries.filter { it.season == g.season }
            if (seasonal.isEmpty()) {
                Text("Musim dingin, tidak ada benih yang dijual.", color = Ink, fontSize = 14.sp, fontFamily = Serif)
            }
            seasonal.forEach { c ->
                val info = if (c.regrowDays > 0) "${c.growDays} hari, berbuah lagi tiap ${c.regrowDays} hari"
                else "${c.growDays} hari sampai panen"
                ShopRow("Benih ${c.label}", "$info · jual ${c.produce.price} G · punya ${g.seeds[c] ?: 0}", c.seedPrice) { g.buySeed(c) }
            }
            ShopRow("Pakan sapi", "1 porsi per hari · punya ${g.fodder}", FODDER_PRICE) { g.buyFodder() }
            ShopRow("Nasi bungkus", "Dimakan langsung, tenaga +40", 60) { g.buyMeal() }

            val size = FIELD_LEVELS[g.fieldLevel].size
            val next = FIELD_LEVELS.getOrNull(g.fieldLevel + 1)
            if (next != null) {
                ShopRow("Perluas ladang", "Ladangmu ${size}x$size petak, diperluas jadi ${next.size}x${next.size}", next.price) {
                    g.offerFieldUpgrade()
                }
            } else {
                ShopRow("Ladang ${size}x$size", "Ladangmu sudah paling luas", price = null)
            }

            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PillButton("Keluar", Bark) { g.shopOpen = false }
            }
        }
    }
}

/** Baris barang toko. Tanpa [price], baris hanya berisi keterangan tanpa tombol beli. */
@Composable
private fun ShopRow(title: String, info: String, price: Int?, onBuy: () -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x22FFFFFF))
            .padding(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp, fontFamily = Serif)
            Text(info, color = Color(0xFF6D5D50), fontSize = 11.sp)
        }
        if (price != null) PillButton("$price G", Leaf, onBuy)
    }
}

/** Lapak Pak Wiryo: hanya membeli hasil tambang yang ada di tas. */
@Composable
private fun MerchantPanel(g: GameState) {
    g.ui
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .shadow(12.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Parchment, ParchmentDark)))
                .border(3.dp, Bark, RoundedCornerShape(18.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Lapak $MERCHANT_NAME", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink, fontFamily = Serif)
            Text(
                "Datang setiap hari ${g.marketDaysText()} musim ini · Uangmu: ${g.gold} G",
                color = Color(0xFF9A6A10), fontSize = 13.sp, fontFamily = Serif
            )
            Spacer(Modifier.height(6.dp))
            Text("\"${g.merchantGreeting()}\"", color = Ink, fontSize = 14.sp, fontFamily = Serif)
            Spacer(Modifier.height(10.dp))

            val ores = Item.entries.filter { it.ore }
            val owned = ores.filter { (g.bag[it] ?: 0) > 0 }
            if (owned.isEmpty()) {
                Text("Tasmu tidak berisi hasil tambang. Pecahkan batu di tambang dengan beliung.", color = Ink, fontSize = 14.sp, fontFamily = Serif)
            }
            owned.forEach { ore ->
                val n = g.bag[ore] ?: 0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x22FFFFFF))
                        .padding(8.dp)
                ) {
                    Canvas(Modifier.size(22.dp)) {
                        drawCircle(Color(0xFF000000 or ore.rgb.toLong()), size.minDimension / 2.4f)
                        drawCircle(Color(0x663E2A1C), size.minDimension / 2.4f, style = Stroke(2f))
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ore.label, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp, fontFamily = Serif)
                        Text("${ore.price} G per buah · punya $n", color = Color(0xFF6D5D50), fontSize = 11.sp)
                    }
                    PillButton("Jual 1", Leaf) { g.sellOre(ore, all = false) }
                    if (n > 1) {
                        Spacer(Modifier.width(6.dp))
                        PillButton("Semua", Leaf) { g.sellOre(ore, all = true) }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "Harga: " + ores.joinToString(" · ") { "${it.label} ${it.price}G" },
                color = Color(0xFF6D5D50), fontSize = 11.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (owned.isNotEmpty()) {
                    val total = owned.sumOf { it.price * (g.bag[it] ?: 0) }
                    PillButton("Jual semua ($total G)", Leaf) { g.sellAllOre() }
                }
                PillButton("Keluar", Bark) { g.merchantOpen = false }
            }
        }
    }
}

/** Kotak panel bergaya perkamen yang dipakai panel tas dan panel hadiah. */
@Composable
private fun ParchmentPanel(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .shadow(12.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Parchment, ParchmentDark)))
                .border(3.dp, Bark, RoundedCornerShape(18.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) { content() }
    }
}

@Composable
private fun ItemDot(item: Item) {
    Canvas(Modifier.size(22.dp)) {
        val c = if (item.rgb != 0) Color(0xFF000000 or item.rgb.toLong()) else Color(0xFF8FCB5A)
        drawCircle(c, size.minDimension / 2.4f)
        drawCircle(Color(0x663E2A1C), size.minDimension / 2.4f, style = Stroke(2f))
    }
}

/** Isi tas: barang, jumlah, dan ke mana menjualnya. */
@Composable
private fun BagPanel(g: GameState) {
    g.ui
    ParchmentPanel {
        Text("Isi Tas", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink, fontFamily = Serif)
        Spacer(Modifier.height(8.dp))
        val items = g.bag.entries.filter { it.value > 0 }.sortedBy { it.key.ordinal }
        if (items.isEmpty()) {
            Text("Tasmu kosong. Panen, memancing, menambang, atau pungut hasil hutan.", color = Ink, fontSize = 14.sp, fontFamily = Serif)
        }
        items.forEach { (item, n) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x22FFFFFF))
                    .padding(8.dp)
            ) {
                ItemDot(item)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("${item.label} ×$n", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp, fontFamily = Serif)
                    val where = if (item.ore) "jual ke $MERCHANT_NAME" else "kirim lewat kotak kiriman"
                    Text("${item.kind.label} · ${item.price} G · $where", color = Color(0xFF6D5D50), fontSize = 11.sp)
                }
            }
        }
        val seeds = g.seeds.entries.filter { it.value > 0 }
        if (seeds.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("Benih: " + seeds.joinToString(" · ") { "${it.key.label} ${it.value}" }, color = Ink, fontSize = 13.sp, fontFamily = Serif)
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PillButton("Tutup", Bark) { g.bagOpen = false }
        }
    }
}

/** Memilih satu barang dari tas untuk diberikan kepada warga. */
@Composable
private fun GiftPanel(g: GameState, n: Npc) {
    g.ui
    ParchmentPanel {
        Text("Hadiah untuk ${n.name}", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink, fontFamily = Serif)
        Text("Satu hadiah per hari. Setiap warga punya barang kesukaan.", color = Color(0xFF6D5D50), fontSize = 12.sp, fontFamily = Serif)
        Spacer(Modifier.height(8.dp))
        g.bag.entries.filter { it.value > 0 }.sortedBy { it.key.ordinal }.forEach { (item, count) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x22FFFFFF))
                    .padding(8.dp)
            ) {
                ItemDot(item)
                Spacer(Modifier.width(8.dp))
                Text("${item.label} ×$count", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp, fontFamily = Serif, modifier = Modifier.weight(1f))
                PillButton("Beri", Leaf) { g.giveGift(item) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PillButton("Batal", Bark) { g.giftTarget = null }
        }
    }
}

@Composable
private fun DayReport(lines: List<String>, onClose: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1530), Color(0xFF3A2C4E), Color(0xFFE59A62))))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .safeDrawingPadding()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Pagi telah tiba", color = Color(0xFFFFE6A3), fontSize = 28.sp, fontFamily = Serif, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            lines.forEach {
                Text(it, color = Color.White, fontSize = 16.sp, fontFamily = Serif, textAlign = TextAlign.Center, modifier = Modifier.padding(4.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text("Ketuk untuk memulai hari", color = Color.White.copy(alpha = .7f), fontSize = 13.sp, fontFamily = Serif)
        }
    }
}

@Composable
private fun TitleScreen(g: GameState) {
    val ctx = LocalContext.current
    val canContinue = remember { g.hasSave(ctx) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0x00000000), Color(0x00000000), Color(0xAA1E140C)))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 32.dp, vertical = 24.dp)
        ) {
            val titleShadow = Shadow(Color(0xAA2A1A0C), Offset(0f, 5f), 10f)
            Text(
                "Lembah Pelangi",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = Serif,
                color = Color(0xFFFFF4D6),
                style = TextStyle(shadow = titleShadow)
            )
            Text(
                "Kisah Hidup di Ladang",
                fontSize = 17.sp,
                fontFamily = Serif,
                color = Color(0xFFFFE6A3),
                style = TextStyle(shadow = titleShadow)
            )
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (canContinue) {
                    PillButton("Lanjutkan", Bark) { if (!g.load(ctx)) g.showToast("Data simpanan rusak.") }
                }
                PillButton(if (canContinue) "Main Baru" else "Mulai Main", Leaf) { g.newGame(ctx) }
            }
        }
    }
}

// ---------------------------------------------------------------- EGL

/** Meminta antialiasing 4x, lalu turun ke konfigurasi biasa jika tidak didukung. */
private class MsaaConfigChooser : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val es3 = 0x40
        val attempts = listOf(
            intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 24, EGL10.EGL_RENDERABLE_TYPE, es3,
                EGL10.EGL_SAMPLE_BUFFERS, 1, EGL10.EGL_SAMPLES, 4, EGL10.EGL_NONE
            ),
            intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 24, EGL10.EGL_RENDERABLE_TYPE, es3, EGL10.EGL_NONE
            ),
            intArrayOf(EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, es3, EGL10.EGL_NONE)
        )
        for (a in attempts) {
            val num = IntArray(1)
            val configs = arrayOfNulls<EGLConfig>(1)
            if (egl.eglChooseConfig(display, a, configs, 1, num) && num[0] > 0 && configs[0] != null) return configs[0]!!
        }
        throw IllegalStateException("Perangkat tidak mendukung OpenGL ES 3")
    }
}
