package com.savchenko.smsvitlo.ui

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.savchenko.smsvitlo.data.Settings
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Налаштування вигляду, що живуть у Compose-стані (щоб зміни застосовувались одразу). */
class Look(st: Settings) {
    var theme by mutableStateOf(st.theme)
    var dynamicColor by mutableStateOf(st.dynamicColor)
    var accent by mutableStateOf(st.accent)
    var amoled by mutableStateOf(st.amoled)
    var snow by mutableStateOf(st.snow)
    var snowAmount by mutableStateOf(st.snowAmount)
    var tileStyle by mutableStateOf(st.tileStyle)
    var columns by mutableStateOf(st.columns)
    var cardTimeline by mutableStateOf(st.cardTimeline)
    var scale by mutableStateOf(st.scale)
}

val LocalLook = compositionLocalOf<Look?> { null }
val LocalDark = compositionLocalOf { false }

/** The Pulse palette currently in effect; glass surfaces and widgets can read it. */
internal val LocalPalette = compositionLocalOf<Palette?> { null }

/** Semantic power colors, kept out of the Material role mapping so they never shift hue. */
data class PowerColors(val on: Color, val off: Color, val maybe: Color)
val LocalPowerColors = compositionLocalOf { PowerColors(Color(0xFF1F9D55), Color(0xFFD6453F), Color(0xFFB4790F)) }

data class Accent(val name: String, val light: Color, val dark: Color, val lightContainer: Color, val darkContainer: Color)

val ACCENTS = listOf(
    Accent("Індиго", Color(0xFF344E8F), Color(0xFFB3C5FF), Color(0xFFDCE2F9), Color(0xFF2A3A63)),
    Accent("Бурштин", Color(0xFF8A5A00), Color(0xFFFFB952), Color(0xFFFFDDB3), Color(0xFF5A3E05)),
    Accent("Смарагд", Color(0xFF00695C), Color(0xFF7FD8C6), Color(0xFFB9F0E4), Color(0xFF0F4A42)),
    Accent("Лаванда", Color(0xFF6750A4), Color(0xFFD0BCFF), Color(0xFFEADDFF), Color(0xFF4A3B78)),
    Accent("Корал", Color(0xFFA2393A), Color(0xFFFFB3AE), Color(0xFFFFDAD7), Color(0xFF6E2627)),
    Accent("Графіт", Color(0xFF3A3A3F), Color(0xFFE3E3E8), Color(0xFFE2E2E6), Color(0xFF3A3A3F)),
)

private fun accentArgb(look: Look?, dark: Boolean, ctx: android.content.Context): Int {
    // Widget/preview callers have no Look; they follow the Pulse prefs directly.
    if (look == null) return Prefs.accent(ctx)
    val a = ACCENTS[look.accent.coerceIn(0, ACCENTS.lastIndex)]
    return (if (dark) a.dark else a.light).toArgb()
}

/** Maps the CSS-derived Pulse palette onto Material roles. Meaningful power colors stay as-is. */
private fun schemeOf(p: Palette): ColorScheme {
    val base = if (p.light) lightColorScheme() else darkColorScheme()
    val acc = Color(p.acc)
    val onAcc = Color(p.onAcc)
    val bg = Color(p.bg)
    val fg = Color(p.fg)
    val soft = Color(Palette.mix(p.bg, p.acc, 86))
    return base.copy(
        primary = acc, onPrimary = onAcc,
        primaryContainer = soft, onPrimaryContainer = fg,
        secondary = acc, onSecondary = onAcc,
        secondaryContainer = Color(p.panelBgStrong), onSecondaryContainer = fg,
        tertiary = Color(p.ok), onTertiary = onAcc,
        tertiaryContainer = Color(Palette.mix(p.bg, p.ok, 82)), onTertiaryContainer = fg,
        error = Color(p.bad), onError = onAcc,
        errorContainer = Color(Palette.mix(p.bg, p.bad, 82)), onErrorContainer = fg,
        background = bg, onBackground = fg,
        surface = bg, onSurface = fg,
        surfaceVariant = Color(Palette.mix(p.bg, p.fg, 92)), onSurfaceVariant = Color(p.fgDim),
        surfaceContainerLowest = Color(p.panelBg),
        surfaceContainerLow = Color(p.panelBg),
        surfaceContainer = Color(p.panelBg),
        surfaceContainerHigh = Color(p.panelBgStrong),
        surfaceContainerHighest = Color(p.panelBgStrong),
        surfaceTint = acc,
        outline = Color(p.fgMute), outlineVariant = Color(p.panelBd),
        inverseSurface = fg, inverseOnSurface = bg,
    )
}

/** Shape honoring the user's corner prefs (rounded vs cut, radius scale). */
@Composable
fun pulseShape(radiusDp: Float): Shape {
    val ctx = LocalContext.current
    val r = (radiusDp * Prefs.cornerScale(ctx)).coerceIn(0f, 64f).dp
    return if (Prefs.cornerStyle(ctx) == Shapes.CUT) CutCornerShape(r) else RoundedCornerShape(r)
}

@Composable
fun AppTheme(look: Look? = null, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val mode = look?.theme ?: Prefs.themeMode(ctx)
    val dark = when (mode) {
        Prefs.MODE_LIGHT -> false
        Prefs.MODE_DARK -> true
        else -> isSystemInDarkTheme()
    }
    SideEffect { Shapes.load(ctx) }
    val palette = remember(dark, look?.accent) {
        val raw = if (look != null) accentArgb(look, dark, ctx) else Prefs.accent(ctx)
        Palette.of(raw, !dark)
    }
    val cs = if (look?.dynamicColor == true && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(ctx).copy(background = Color.Transparent, surface = Color.Transparent)
        else dynamicLightColorScheme(ctx).copy(background = Color.Transparent, surface = Color.Transparent)
    } else schemeOf(palette)
    val densityScale = when (look?.scale) { 0 -> 0.86f; 2 -> 1.08f; else -> 0.95f }
    val base = androidx.compose.ui.platform.LocalDensity.current
    val dens = androidx.compose.ui.unit.Density(base.density * densityScale, base.fontScale)
    val cornerScale = Prefs.cornerScale(ctx).coerceIn(0.4f, Shapes.MAX_SCALE)
    fun shape(dp: Float): CornerBasedShape =
        (dp * cornerScale).dp.let { if (Prefs.cornerStyle(ctx) == Shapes.CUT) CutCornerShape(it) else RoundedCornerShape(it) }
    val shapes = androidx.compose.material3.Shapes(
        extraSmall = shape(8f), small = shape(12f), medium = shape(16f),
        large = shape(24f), extraLarge = shape(30f),
    )
    androidx.compose.runtime.CompositionLocalProvider(
        LocalLook provides look, LocalDark provides dark, LocalPalette provides palette,
        LocalPowerColors provides PowerColors(Color(palette.ok), Color(palette.bad), Color(palette.warn)),
        androidx.compose.ui.platform.LocalDensity provides dens,
    ) {
        MaterialTheme(colorScheme = cs, shapes = shapes, content = content)
    }
}

// ------------------- сніг -------------------

private class Flake(val x0: Float, val y0: Float, val r: Float, val speed: Float, val amp: Float, val freq: Float, val phase: Float, val alpha: Float)

@Composable
fun Snow(amount: Int, dark: Boolean, modifier: Modifier = Modifier) {
    val n = when (amount) { 0 -> 35; 1 -> 75; else -> 150 }
    val flakes = remember(n) {
        val r = Random(42)
        List(n) {
            val depth = r.nextFloat() // далекі - дрібні й повільні
            Flake(
                x0 = r.nextFloat(), y0 = r.nextFloat(),
                r = 1.2f + depth * 3.2f,
                speed = 0.035f + depth * 0.09f,
                amp = 0.005f + r.nextFloat() * 0.02f,
                freq = 0.3f + r.nextFloat() * 0.8f,
                phase = r.nextFloat() * 2 * PI.toFloat(),
                alpha = 0.35f + depth * 0.6f,
            )
        }
    }
    var time by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { time = it - start }
    }
    val base = if (dark) Color.White else Color(0xFF9DB0D6)
    Canvas(modifier.fillMaxSize()) {
        val t = time / 1e9f
        val wind = sin(t * 0.15f) * 0.015f
        for (f in flakes) {
            val y = ((f.y0 + t * f.speed) % 1.08f) - 0.04f
            val x = ((f.x0 + sin(t * f.freq + f.phase) * f.amp + wind * f.r + 1f) % 1f)
            drawCircle(base.copy(alpha = f.alpha * if (dark) 0.85f else 0.9f), f.r * density, Offset(x * size.width, y * size.height))
        }
    }
}
