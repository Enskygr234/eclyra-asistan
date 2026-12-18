package com.enskygr234.eclyra.ui

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.enskygr234.eclyra.Phase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAU = (2 * PI).toFloat()

/** Dinlerken bütün renkler bu sıcak takıma kayar. */
private val HOT = listOf(
    Color(0xFFFFB347), Color(0xFFFF5F9E), Color(0xFFFF785A), Color(0xFFFFC86E), Color(0xFFFF5F9E), Color(0xFFFF9650)
)

/** Ana ekrandaki dört düğümün renkleri: sol üst, sağ üst, sol alt, sağ alt. */
val NODE_COLORS = listOf(Color(0xFF3DF2FF), Color(0xFFFFB347), Color(0xFF6DFFC4), Color(0xFFFF7EB0))
private val CORNERS = listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)

/** Küre yüzeyine eşit dağılmış noktalar: x, y, z. */
private const val DOTS = 320
private val sphere = FloatArray(DOTS * 3).also { a ->
    for (i in 0 until DOTS) {
        val y = 1f - 2f * (i + 0.5f) / DOTS
        val r = sqrt(1f - y * y)
        val g = i * 2.39996f
        a[i * 3] = r * cos(g)
        a[i * 3 + 1] = y
        a[i * 3 + 2] = r * sin(g)
    }
}

private class Motion {
    var time by mutableFloatStateOf(0f)
    var rot = 0f
    var spin = 1f
    var heat = 0f
    var level = 0f
    var links = 0f
}

/**
 * Eclyra'nın yüzü: parçacık küresi, dönen halkalar ve dairesel ses çubukları.
 * Merkez ve yarıçap piksel olarak verilir; değişince yeni yerine süzülür.
 *
 * @param synthetic telefonun kendi sesi konuşurken gerçek şiddet bilinmez, hareket taklit edilir
 * @param nodeDx,nodeDy düğümlerin merkeze uzaklığı; showLinks açıkken onlara ışıklı hat çizilir
 */
@Composable
fun Hologram(
    phase: Phase,
    level: Float,
    synthetic: Boolean,
    at: Offset,
    radius: Float,
    showLinks: Boolean,
    nodeDx: Float,
    nodeDy: Float,
    modifier: Modifier = Modifier,
) {
    val m = remember { Motion() }
    val ctx = LocalContext.current
    // telefonda animasyonlar kapalıysa çok yavaş döner
    val calm = remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val nowPhase by rememberUpdatedState(phase)
    val nowLevel by rememberUpdatedState(level)
    val nowSynthetic by rememberUpdatedState(synthetic)
    val nowLinks by rememberUpdatedState(showLinks)

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (last == 0L) 0f else min(0.05f, (ns - last) / 1e9f)
                last = ns
                val t = m.time + dt
                val ease = 1f - exp(-dt * 7f)
                val target = when {
                    nowPhase == Phase.LISTENING || (nowPhase == Phase.SPEAKING && !nowSynthetic) -> nowLevel
                    nowPhase == Phase.SPEAKING ->
                        (0.5f + 0.5f * sin(t * 7.3f)) * (0.55f + 0.45f * sin(t * 2.9f + 1f)) * (0.7f + 0.3f * sin(t * 13f))
                    else -> 0.06f + 0.04f * sin(t * 1.4f)
                }
                m.level += (target.coerceIn(0f, 1f) - m.level) * min(1f, dt * 14f)
                m.heat += ((if (nowPhase == Phase.LISTENING) 1f else 0f) - m.heat) * ease
                val spin = when (nowPhase) {
                    Phase.THINKING -> 5f
                    Phase.IDLE -> 1f
                    else -> 1.8f
                }
                m.spin += (spin - m.spin) * ease
                m.links += ((if (nowLinks) 1f else 0f) - m.links) * ease
                m.rot += dt * m.spin * (if (calm) 0.1f else 1f)
                m.time = t // en son yazılır: çizimi bu tetikler
            }
        }
    }

    Canvas(modifier) {
        val t = m.time
        val spectrum = C.palette.spectrum
        fun col(u: Float, alpha: Float, white: Float = 0f): Color {
            val v = (u - kotlin.math.floor(u)) * 6f
            val i = v.toInt().coerceIn(0, 5)
            val j = (i + 1) % 6
            var c = lerp(spectrum[i], spectrum[j], v - i)
            if (m.heat > 0.01f) c = lerp(c, lerp(HOT[i], HOT[j], v - i), m.heat.coerceIn(0f, 1f))
            if (white > 0f) c = lerp(c, Color.White, white)
            return c.copy(alpha = alpha.coerceIn(0f, 1f))
        }
        core(m, t, at, radius, ::col)
        if (m.links > 0.02f) links(m.links, t, at, radius, nodeDx, nodeDy)
    }
}

private fun DrawScope.core(m: Motion, t: Float, c: Offset, r: Float, col: (Float, Float, Float) -> Color) {
    val rot = m.rot
    val lvl = m.level
    val s = r / 120f

    drawCircle(
        Brush.radialGradient(
            0f to col(rot * 0.03f + 0.35f, 0.45f + lvl * 0.3f, 0f),
            0.45f to col(rot * 0.03f + 0.1f, 0.15f, 0f),
            1f to Color.Transparent, center = c, radius = r * 2f
        ), radius = r * 2f, center = c, blendMode = BlendMode.Plus
    )

    // parçacık küresi: ses yükselince yüzeyi dalgalanır
    val ca = cos(rot * 0.5f)
    val sa = sin(rot * 0.5f)
    val cb = cos(0.45f)
    val sb = sin(0.45f)
    for (i in 0 until DOTS) {
        val px = sphere[i * 3]
        val py = sphere[i * 3 + 1]
        val pz = sphere[i * 3 + 2]
        val u = i / DOTS.toFloat()
        val swell = r * 0.5f * (1f + lvl * 0.45f * sin(py * 5f + t * 5f + u * 9f))
        val x = px * ca - pz * sa
        val z = px * sa + pz * ca
        val y = py * cb - z * sb
        val k = (py * sb + z * cb + 1f) / 2f
        drawCircle(
            col(u + rot * 0.05f, 0.2f + 0.8f * k, k * 0.35f), radius = (0.6f + 1.9f * k) * s,
            center = Offset(c.x + x * swell, c.y + y * swell), blendMode = BlendMode.Plus
        )
    }

    // halkalar: kısa parçalar hâlinde çizilir ki renk yay boyunca değişsin
    fun arc(radius: Float, width: Float, from: Float, length: Float, u: Float, alpha: Float) {
        val n = max(2, (length * 9f).toInt())
        val step = length / n
        val box = Size(radius * 2f, radius * 2f)
        val at = Offset(c.x - radius, c.y - radius)
        for (i in 0 until n) {
            val a = from + step * i
            drawArc(
                col(u + a / TAU, alpha, 0f), Math.toDegrees(a.toDouble()).toFloat(),
                Math.toDegrees(step.toDouble()).toFloat(), false, at, box,
                style = Stroke(width), blendMode = BlendMode.Plus
            )
        }
    }
    for (i in 0 until 3) arc(r * 0.68f, 7f * s, rot * 0.6f + i * TAU / 3f, 1.35f, 0.1f, 0.95f)
    for (i in 0 until 4) arc(r * 0.765f, 2f * s, -rot * 0.9f + i * TAU / 4f, 1.1f, 0.5f, 0.8f)
    arc(r * 0.84f, 11f * s, -rot * 0.35f, 1.9f, 0.3f, 0.55f)
    arc(r * 0.84f, 11f * s, -rot * 0.35f + 2.6f, 0.7f, 0.3f, 0.9f)
    arc(r * 0.84f, 2f * s, 0f, TAU, 0.3f, 0.3f)
    for (i in 0 until 3) {
        val a = rot * 1.3f + i * TAU / 3f
        drawCircle(col(a / TAU, 1f, 0.6f), 4f * s, Offset(c.x + cos(a) * r * 0.765f, c.y + sin(a) * r * 0.765f))
    }

    // dairesel ses çubukları
    val bar = max(1.2.dp.toPx(), 3.2f * s)
    for (i in 0 until 96) {
        val a = i / 96f * TAU + rot * 0.08f
        val wave = abs(sin(i * 0.39f + t * 6f) * sin(i * 0.17f - t * 3.4f))
        val from = r * 0.95f
        val to = from + r * (0.035f + lvl * 0.34f * wave)
        drawLine(
            col(i / 96f + rot * 0.04f, 0.95f, 0f),
            Offset(c.x + cos(a) * from, c.y + sin(a) * from), Offset(c.x + cos(a) * to, c.y + sin(a) * to),
            strokeWidth = bar, cap = StrokeCap.Round
        )
    }
}

/** Halkadan düğümlere giden ışıklı hatlar ve üzerlerinde akan noktalar. */
private fun DrawScope.links(alpha: Float, t: Float, c: Offset, r: Float, dx: Float, dy: Float) {
    CORNERS.forEachIndexed { i, (sx, sy) ->
        val color = NODE_COLORS[i]
        val start = Offset(c.x + sx * r * 0.74f, c.y + sy * r * 0.74f)
        val y = c.y + sy * dy
        val bend = Offset(start.x + sx * 8.dp.toPx(), y)
        val end = Offset(c.x + sx * (dx - 26.dp.toPx()), y)
        if ((end.x - bend.x) * sx <= 0f) return@forEachIndexed // dar ekranda hatta yer yok
        val line = color.copy(alpha = 0.6f * alpha)
        drawLine(line, start, bend, 1.5.dp.toPx())
        drawLine(line, bend, end, 1.5.dp.toPx())
        val f = (t * 0.5f + i * 0.25f) % 1f
        drawCircle(color.copy(alpha = alpha), 2.6.dp.toPx(), Offset(bend.x + (end.x - bend.x) * f, y))
    }
}

/** Arka plan: ortadan yayılan ışık ve ince ağ çizgileri. */
@Composable
fun HoloBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(C.Night)
        drawRect(
            Brush.radialGradient(
                0f to C.Night2, 0.5f to lerp(C.Night2, C.Night, 0.55f), 1f to C.Night,
                center = Offset(size.width / 2f, size.height * 0.4f), radius = size.height * 0.62f
            )
        )
        val gap = 34.dp.toPx()
        val line = C.Accent.copy(alpha = 0.05f)
        var x = (size.width / 2f) % gap
        while (x < size.width) {
            drawLine(line, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            x += gap
        }
        var y = 0f
        while (y < size.height) {
            drawLine(line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            y += gap
        }
    }
}

/** Renk takımı seçicideki küçük, hareketsiz hologram. */
@Composable
fun MiniHologram(p: Palette, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = min(size.width, size.height) * 0.32f
        for (i in 0 until 6) {
            drawArc(
                p.spectrum[i], i * 60f - 80f, 46f, false,
                Offset(center.x - r, center.y - r), Size(r * 2f, r * 2f), style = Stroke(r * 0.2f)
            )
            val a = i * TAU / 6f
            drawCircle(p.spectrum[i], r * 0.1f, Offset(center.x + cos(a) * r * 0.45f, center.y + sin(a) * r * 0.45f))
        }
        drawCircle(Color.White, r * 0.12f)
    }
}
