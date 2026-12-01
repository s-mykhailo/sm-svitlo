package com.savchenko.smsvitlo.ui

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savchenko.smsvitlo.data.Half
import com.savchenko.smsvitlo.data.Settings
import com.savchenko.smsvitlo.widget.WidgetRenderer

/**
 * Shared "glass" surface: translucent fill + hairline border, shaped by the corner prefs.
 * No real blur — the animated BgView behind the content supplies the depth.
 */
@Composable
fun Modifier.glassPanel(radiusDp: Float = 24f, strong: Boolean = false): Modifier {
    val p = LocalPalette.current ?: return this
    val shape = pulseShape(radiusDp)
    val fill = Color(if (strong) p.panelBgStrong else p.panelBg)
    return clip(shape).background(fill).border(1.dp, Color(p.panelBd), shape)
}

/** Glass card built on [glassPanel], for content that needs a padded panel. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radiusDp: Float = 24f,
    strong: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.glassPanel(radiusDp, strong).padding(16.dp), content = content)
}

@Composable
fun ScheduleBar(halves: List<Half>, nowIdx: Int, nowFrac: Float, possible: Boolean, modifier: Modifier = Modifier) {
    val d = LocalDensity.current.density
    val bg = MaterialTheme.colorScheme.surfaceContainerHighest.toArgb()
    val dark = isSystemInDarkTheme()
    val base = WidgetRenderer.palette(Settings.STYLE_COLOR, 100)
    val p = WidgetRenderer.Palette(
        bg = bg, text = base.text, sub = MaterialTheme.colorScheme.onSurfaceVariant.toArgb(),
        on = base.on, off = base.off, maybe = base.maybe,
        unknown = MaterialTheme.colorScheme.outlineVariant.toArgb(),
        marker = if (dark) android.graphics.Color.WHITE else android.graphics.Color.BLACK,
        hatch = false, outline = null,
    )
    Canvas(modifier.fillMaxWidth().height(18.dp).glassPanel(12f)) {
        drawIntoCanvas {
            WidgetRenderer.drawBar(it.nativeCanvas, halves, p, d, 0f, 2 * d, size.width, size.height - 4 * d, nowIdx, nowFrac, possible)
        }
    }
}

@Composable
fun HourLabels() {
    val c = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val d = LocalDensity.current.density
    Canvas(Modifier.fillMaxWidth().height(13.dp)) {
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = c; textSize = 10 * d }
        for (h in 0..24 step 3) {
            p.textAlign = when (h) {
                0 -> android.graphics.Paint.Align.LEFT; 24 -> android.graphics.Paint.Align.RIGHT
                else -> android.graphics.Paint.Align.CENTER
            }
            drawIntoCanvas { it.nativeCanvas.drawText(h.toString(), size.width * h / 24f, 10 * d, p) }
        }
    }
}
