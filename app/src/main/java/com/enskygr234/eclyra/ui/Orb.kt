package com.enskygr234.eclyra.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.enskygr234.eclyra.Phase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val TAU = (2 * PI).toFloat()

/**
 * Eclyra'nın yüzü: tutulma. Karanlık ay diski sabit durur, arkasındaki ışık tacı
 * kullanıcının sesiyle (LISTENING) ve Eclyra'nın konuşmasıyla (SPEAKING) büyür.
 * Düşünürken "elmas yüzük" ışığı diskin çevresinde döner.
 */
@Composable
fun Orb(phase: Phase, level: Float, modifier: Modifier = Modifier, synthetic: Boolean = false) {
    val t = rememberInfiniteTransition(label = "eclipse")
    // Bütün harmonikler tam sayı olduğu için döngünün başı ve sonu birleşir
    val drift by t.animateFloat(0f, TAU, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "drift")
    val orbit by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "orbit")

    val voice by animateFloatAsState(
        if (phase == Phase.LISTENING || phase == Phase.SPEAKING) level.coerceIn(0f, 1f) else 0f, tween(110), label = "voice"
    )
    val speaking by animateFloatAsState(if (phase == Phase.SPEAKING && synthetic) 1f else 0f, tween(350), label = "speaking")
    val warmth by animateFloatAsState(if (phase == Phase.LISTENING) 1f else 0f, tween(450), label = "warmth")
    val energy by animateFloatAsState(
        when (phase) {
            Phase.IDLE -> 0.35f
            Phase.THINKING -> 0.25f
            Phase.LISTENING -> 0.55f
            Phase.SPEAKING -> 0.5f
        }, tween(500), label = "energy"
    )
    val path = remember { Path() }

    Canvas(modifier) {
        val half = min(size.width, size.height) / 2f
        val r = half * 0.5f
        // konuşma ritmi: hızlı iki dalganın çarpımı heceleri andırır
        val syllable = speaking * (0.5f + 0.5f * sin(drift * 46)) * (0.6f + 0.4f * sin(drift * 17))
        val push = (energy + voice * 0.75f + syllable * 0.4f).coerceIn(0f, 1.2f)
        val inner = lerpColor(C.Accent, C.Warm, warmth)
        val outer = lerpColor(C.AccentDeep, C.Accent, warmth * 0.6f)

        // gökyüzüne yayılan hale
        drawCircle(
            Brush.radialGradient(
                0.35f to outer.copy(alpha = 0.30f + 0.25f * push.coerceAtMost(1f)),
                1f to Color.Transparent,
                center = center, radius = half
            ), radius = half
        )

        // ışık tacı: farklı hızlarda dalgalanan üç katman
        corona(path, r, push, drift, 0f, 0.75f, outer.copy(alpha = 0.40f), half)
        corona(path, r, push, -drift, 2.1f, 0.52f, inner.copy(alpha = 0.38f), half)
        corona(path, r, push, drift, 4.4f, 0.28f, lerpColor(inner, Color.White, 0.5f).copy(alpha = 0.55f), half)

        // ay diski
        drawCircle(
            Brush.radialGradient(
                0f to lerpColor(C.Night, C.Night2, 0.75f), 1f to C.Night,
                center = Offset(center.x - r * 0.35f, center.y + r * 0.35f), radius = r * 1.5f
            ), radius = r
        )

        // ince parlak kenar + elmas yüzük
        val angle = if (phase == Phase.THINKING) orbit - 50f else -50f
        rotate(angle) {
            drawCircle(
                Brush.sweepGradient(
                    0f to Color.White, 0.12f to inner, 0.5f to inner.copy(alpha = 0.25f),
                    0.88f to inner, 1f to Color.White, center = center
                ), radius = r, style = Stroke(width = r * 0.035f)
            )
            val bead = Offset(center.x + r, center.y)
            val b = r * (0.30f + 0.12f * push)
            drawCircle(
                Brush.radialGradient(
                    0f to Color.White, 0.22f to Color.White.copy(alpha = 0.85f),
                    0.45f to inner.copy(alpha = 0.35f), 1f to Color.Transparent,
                    center = bead, radius = b
                ), radius = b, center = bead
            )
        }
    }
}

/** Diskin çevresinde kapalı, dalgalı bir ışık eğrisi çizer. */
private fun DrawScope.corona(
    path: Path, r: Float, push: Float, t: Float, seed: Float, reach: Float, color: Color, half: Float,
) {
    val steps = 90
    path.reset()
    for (k in 0 until steps) {
        val a = TAU * k / steps
        val n = 0.5f + 0.5f * (
            0.5f * sin(3 * a + 2 * t + seed) + 0.3f * sin(5 * a - 3 * t + seed * 2) + 0.2f * sin(9 * a + 5 * t - seed)
        )
        val rr = min(r * (1.02f + reach * (0.18f + push * n)), half * 0.98f)
        val x = center.x + rr * cos(a)
        val y = center.y + rr * sin(a)
        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    val end = r * (1.06f + reach * (0.16f + push * 0.72f)) // dalga tepelerinden önce söner, kenar belli olmaz
    drawPath(
        path,
        Brush.radialGradient(
            (r / end * 0.96f).coerceIn(0f, 0.99f) to color, 1f to color.copy(alpha = 0f),
            center = center, radius = end
        )
    )
}

private fun lerpColor(a: Color, b: Color, f: Float) = androidx.compose.ui.graphics.lerp(a, b, f.coerceIn(0f, 1f))

/** Arka planda çok yavaş gezinen kutup ışıkları. Dinlerken sıcak renge döner. */
@Composable
fun Aurora(modifier: Modifier = Modifier, warm: Boolean = false) {
    val t = rememberInfiniteTransition(label = "aurora")
    val a by t.animateFloat(0f, TAU, infiniteRepeatable(tween(26000, easing = LinearEasing)), label = "a")
    val w by animateFloatAsState(if (warm) 1f else 0f, tween(900), label = "w")
    Canvas(modifier) {
        fun light(x: Float, y: Float, r: Float, c: Color, alpha: Float) {
            val at = Offset(size.width * x, size.height * y)
            val rr = size.width * r
            drawCircle(
                Brush.radialGradient(
                    0f to c.copy(alpha = alpha), 0.5f to c.copy(alpha = alpha * 0.35f), 1f to c.copy(alpha = 0f),
                    center = at, radius = rr
                ), radius = rr, center = at
            )
        }
        light(0.15f + 0.12f * sin(a), 0.92f + 0.04f * cos(a), 0.95f, lerpColor(C.AccentDeep, C.Warm, w * 0.7f), 0.42f)
        light(0.95f + 0.10f * cos(a), 0.74f + 0.06f * sin(2 * a), 0.75f, lerpColor(C.Accent, C.Warm, w), 0.16f)
        light(0.55f + 0.15f * sin(a + 2f), 1.05f, 0.70f, C.Glow, 0.12f)
    }
}

private class Star(val x: Float, val y: Float, val r: Float, val a: Float)

/** Ana ekranın arkasındaki sabit yıldızlar. Yukarıda sık, aşağıda seyrek. */
@Composable
fun Stars(modifier: Modifier = Modifier) {
    val stars = remember {
        val rnd = Random(11)
        List(64) {
            val y = rnd.nextFloat() * rnd.nextFloat()
            Star(rnd.nextFloat(), y, 0.5f + rnd.nextFloat() * 0.9f, (0.15f + rnd.nextFloat() * 0.5f) * (1f - y * 0.8f))
        }
    }
    Canvas(modifier) {
        stars.forEach {
            drawCircle(C.Text.copy(alpha = it.a), radius = it.r * density, center = Offset(it.x * size.width, it.y * size.height))
        }
    }
}

/** Tema seçicideki küçük, hareketsiz tutulma. */
@Composable
fun MiniEclipse(p: Palette, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val half = min(size.width, size.height) / 2f
        val r = half * 0.52f
        drawCircle(
            Brush.radialGradient(
                0.45f to p.accent.copy(alpha = 0.85f), 0.7f to p.accentDeep.copy(alpha = 0.4f), 1f to Color.Transparent,
                center = center, radius = half
            ), radius = half
        )
        drawCircle(p.night, radius = r)
        drawCircle(p.accent, radius = r, style = Stroke(width = r * 0.06f))
        val bead = Offset(center.x + r * cos(-0.87f), center.y + r * sin(-0.87f))
        drawCircle(Color.White, radius = r * 0.14f, center = bead)
    }
}
