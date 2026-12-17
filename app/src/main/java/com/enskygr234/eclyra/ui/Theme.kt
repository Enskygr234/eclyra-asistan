package com.enskygr234.eclyra.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enskygr234.eclyra.R

/** Bir temanın bütün renkleri. Night = gökyüzü, Accent = ışık tacı, Glow = onay/bağlantı, Warm = dinleme. */
data class Palette(
    val id: String,
    val label: String,
    val night: Color,
    val night2: Color,
    val card: Color,
    val card2: Color,
    val line: Color,
    val accent: Color,
    val accentDeep: Color,
    val glow: Color,
    val warm: Color,
    val text: Color,
    val muted: Color,
)

val PALETTES = listOf(
    Palette(
        "tutulma", "Tutulma",
        Color(0xFF0A0616), Color(0xFF1B1036), Color(0xFF181029), Color(0xFF251A40), Color(0xFF36294F),
        Color(0xFFB7A1FF), Color(0xFF6B3FDB), Color(0xFF8FE3F5), Color(0xFFFFB38A),
        Color(0xFFF0ECFF), Color(0xFFABA1CC)
    ),
    Palette(
        "kizil", "Kızıl Ay",
        Color(0xFF120609), Color(0xFF2E0E16), Color(0xFF211016), Color(0xFF331A23), Color(0xFF4A2832),
        Color(0xFFFF9E8A), Color(0xFFB0303D), Color(0xFFFFD2A1), Color(0xFFFF7A6B),
        Color(0xFFFCEBE8), Color(0xFFC9A6A4)
    ),
    Palette(
        "buzul", "Buzul",
        Color(0xFF040B14), Color(0xFF0B2238), Color(0xFF0D1A29), Color(0xFF16293E), Color(0xFF24415B),
        Color(0xFF7FCBFF), Color(0xFF1667B8), Color(0xFFA6F0E4), Color(0xFFFFC48A),
        Color(0xFFE7F3FC), Color(0xFF96B2C9)
    ),
    Palette(
        "neon", "Neon",
        Color(0xFF06080A), Color(0xFF0D1A17), Color(0xFF12171A), Color(0xFF1C2428), Color(0xFF2B363B),
        Color(0xFFC8FF4D), Color(0xFF3B6611), Color(0xFF7DF3D0), Color(0xFFFF8FB8),
        Color(0xFFF1F7EE), Color(0xFF9FB0AC)
    ),
    Palette(
        "siyah", "Tam Siyah",
        Color(0xFF000000), Color(0xFF000000), Color(0xFF111115), Color(0xFF1D1D23), Color(0xFF2E2E37),
        Color(0xFFD9D6EA), Color(0xFF4B4760), Color(0xFFC9D6FF), Color(0xFFFFCF9E),
        Color(0xFFF2F1F7), Color(0xFFA6A4B3)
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
    val AccentDeep get() = palette.accentDeep
    val Glow get() = palette.glow
    val Warm get() = palette.warm
    val Text get() = palette.text
    val Muted get() = palette.muted
    val Error = Color(0xFFFCA5A5)
}

/** Başlıklar: ay diski gibi yuvarlak harfler. */
val Display = FontFamily(Font(R.font.outfit_medium, FontWeight.Medium))

/** Metinler. */
val Body = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
)

/** Cam yüzey: arkadaki ışığı geçirir, üst kenarı ince parlar. */
fun Modifier.glass(shape: Shape): Modifier = this
    .clip(shape)
    .background(C.Text.copy(alpha = 0.065f))
    .border(1.dp, Brush.verticalGradient(listOf(C.Text.copy(alpha = 0.20f), C.Text.copy(alpha = 0.04f))), shape)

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
        primaryContainer = C.AccentDeep,
        onPrimaryContainer = Color.White,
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
