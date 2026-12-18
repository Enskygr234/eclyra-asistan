package com.enskygr234.eclyra.ui

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.enskygr234.eclyra.R

/** Bir renk takımı. spectrum: hologramın çevresinde dönen altı renk. */
data class Palette(
    val id: String,
    val label: String,
    val night: Color,
    val night2: Color,
    val card: Color,
    val card2: Color,
    val line: Color,
    val accent: Color,
    val glow: Color,
    val warm: Color,
    val text: Color,
    val muted: Color,
    val bubble: List<Color>,
    val spectrum: List<Color>,
)

val PALETTES = listOf(
    Palette(
        "renkli", "Çok renkli",
        Color(0xFF030D1B), Color(0xFF0A2C4D), Color(0xFF0A2138), Color(0xFF0F3150), Color(0xFF1F4C70),
        Color(0xFF3DF2FF), Color(0xFF6DFFC4), Color(0xFFFFB347),
        Color(0xFFE8FBFF), Color(0xFF8FC3D9),
        listOf(Color(0xFF2360E0), Color(0xFF8A3FF0)),
        listOf(Color(0xFF3DF2FF), Color(0xFF5B8CFF), Color(0xFFC75BFF), Color(0xFFFF5F9E), Color(0xFFFFB347), Color(0xFF6DFFC4))
    ),
    Palette(
        "mavi", "Mavi",
        Color(0xFF020C18), Color(0xFF083257), Color(0xFF08213A), Color(0xFF0C3355), Color(0xFF1A5078),
        Color(0xFF5AE6FF), Color(0xFF78FFF0), Color(0xFFFFB347),
        Color(0xFFE6F8FF), Color(0xFF8ABFDB),
        listOf(Color(0xFF1B5FD0), Color(0xFF0B759C)),
        listOf(Color(0xFF3DF2FF), Color(0xFF28AAFF), Color(0xFF78FFF0), Color(0xFF3278FF), Color(0xFF5AE6FF), Color(0xFFA0DCFF))
    ),
    Palette(
        "ates", "Ateş",
        Color(0xFF140709), Color(0xFF471A1C), Color(0xFF2A1113), Color(0xFF421C1C), Color(0xFF67322C),
        Color(0xFFFFB347), Color(0xFFFFD98A), Color(0xFFFF7A5C),
        Color(0xFFFFF3EA), Color(0xFFDBAA9B),
        listOf(Color(0xFFBF3D1C), Color(0xFFB0246B)),
        listOf(Color(0xFFFFB347), Color(0xFFFF6E3C), Color(0xFFFF4678), Color(0xFFFFC85A), Color(0xFFFF823C), Color(0xFFFF5A5A))
    ),
)

/** Seçili temanın renkleri. Tema değişince bunları okuyan her yer kendiliğinden yeniden çizilir. */
object C {
    var palette by mutableStateOf(PALETTES[0])
        private set

    fun use(id: String) {
        palette = PALETTES.firstOrNull { it.id == id } ?: PALETTES[0]
    }

    val Night get() = palette.night
    val Night2 get() = palette.night2
    val Card get() = palette.card
    val Card2 get() = palette.card2
    val Line get() = palette.line
    val Accent get() = palette.accent
    val Glow get() = palette.glow
    val Warm get() = palette.warm
    val Text get() = palette.text
    val Muted get() = palette.muted
    val Error = Color(0xFFFCA5A5)
}

val Body = FontFamily(
    Font(R.font.saira_regular, FontWeight.Normal),
    Font(R.font.saira_semibold, FontWeight.SemiBold),
)

/** Arayüzün ortak köşe kesimi: sol üst ve sağ alt kırpık. */
fun cut(size: Dp): Shape = CutCornerShape(topStart = size, bottomEnd = size)

private fun TextStyle.body() = copy(fontFamily = Body)

private val type = Typography().run {
    Typography(
        displayLarge = displayLarge.body(), displayMedium = displayMedium.body(), displaySmall = displaySmall.body(),
        headlineLarge = headlineLarge.body(), headlineMedium = headlineMedium.body(), headlineSmall = headlineSmall.body(),
        titleLarge = titleLarge.body(), titleMedium = titleMedium.body(), titleSmall = titleSmall.body(),
        bodyLarge = bodyLarge.body(), bodyMedium = bodyMedium.body(), bodySmall = bodySmall.body(),
        labelLarge = labelLarge.body(), labelMedium = labelMedium.body(), labelSmall = labelSmall.body(),
    )
}

@Composable
fun EclyraTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = C.Accent,
        onPrimary = C.Night,
        primaryContainer = C.Card2,
        onPrimaryContainer = C.Text,
        secondary = C.Glow,
        onSecondary = C.Night,
        background = C.Night,
        onBackground = C.Text,
        surface = C.Card,
        onSurface = C.Text,
        surfaceVariant = C.Card2,
        onSurfaceVariant = C.Muted,
        outline = C.Line,
        error = C.Error,
    )
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
