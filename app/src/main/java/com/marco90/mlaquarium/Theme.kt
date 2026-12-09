package com.marco90.mlaquarium

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

object C {
    /** Tema scuro attivo (impostato da MLTheme). */
    var dark by mutableStateOf(false)

    private fun pick(light: Long, night: Long) = Color(if (dark) night else light)

    val bg get() = pick(0xFFEEF4F1, 0xFF0E1A20)
    val surface get() = pick(0xFFFFFFFF, 0xFF16262D)
    val ink get() = pick(0xFF17323D, 0xFFE6EEF0)
    val sub get() = pick(0xFF4B6470, 0xFF9FB4BC)
    val teal get() = pick(0xFF1F6F8B, 0xFF2A8FAE)
    val chipBg get() = pick(0xFFD6EEF2, 0xFF1B3A44)
    val chipFg get() = pick(0xFF0F4C5F, 0xFFBFE9F2)
    val coinBg get() = pick(0xFFFFE3A3, 0xFF4A3A12)
    val coinFg get() = pick(0xFF5A3B00, 0xFFFFE3A3)
    val green get() = Color(0xFF2FA879)
    val greenBg get() = pick(0xFFCDEBD9, 0xFF1C3D2D)
    val greenFg get() = pick(0xFF14603F, 0xFF9BE0BC)
    val track get() = pick(0xFFE3ECEE, 0xFF22343B)
    val zone get() = pick(0xFFBFE6D0, 0xFF2E6B4F)
    val amber = Color(0xFFF5B83D)
    val sky = Color(0xFF54B7CF)
    val sellBg get() = pick(0xFFFFD9CF, 0xFF4A241B)
    val sellFg get() = pick(0xFF8A2F18, 0xFFFFB9A6)
    val red = Color(0xFFE5534B)
    val warnBg get() = pick(0xFFFFF1E6, 0xFF3A2A1C)
    val warnChip get() = pick(0xFFFFE08A, 0xFF5A4A1A)
    val dot get() = pick(0xFFCFD8DC, 0xFF35484F)

    /** Sfondo chiaro tinto col colore di un animale (anteprime e schede). */
    fun tintOf(body: Long): Color = androidx.compose.ui.graphics.lerp(Color(body), surface, 0.8f)
}

/** Vero se il tema scuro va usato: 0 come il telefono, 1 chiaro, 2 scuro. */
@Composable
fun isDarkMode(mode: Int): Boolean = when (mode) {
    1 -> false
    2 -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun MLTheme(dark: Boolean, content: @Composable () -> Unit) {
    if (C.dark != dark) C.dark = dark
    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(
            primary = C.teal,
            onPrimary = Color.White,
            background = C.bg,
            surface = C.bg,
            onSurface = C.ink,
            onBackground = C.ink,
            onSurfaceVariant = C.sub,
            surfaceContainer = C.surface,
            surfaceContainerHigh = C.surface,
            secondaryContainer = C.chipBg,
            onSecondaryContainer = C.chipFg,
        ) else lightColorScheme(
            primary = C.teal,
            onPrimary = Color.White,
            background = C.bg,
            surface = C.bg,
            onSurface = C.ink,
            onBackground = C.ink,
            secondaryContainer = C.chipBg,
            onSecondaryContainer = C.chipFg,
        ),
        content = content,
    )
}

@Composable
fun Panel(modifier: Modifier = Modifier, pad: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(C.surface)
            .padding(pad),
        content = content,
    )
}

fun money(n: Int): String = String.format(Locale.ITALY, "%,d", n)

@Composable
fun CoinIcon(size: Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        drawCircle(C.amber, r)
        drawCircle(C.coinFg, r - 1.5f, style = Stroke(width = 2f))
        drawLine(
            C.coinFg,
            Offset(this.size.width / 2f, this.size.height * 0.28f),
            Offset(this.size.width / 2f, this.size.height * 0.72f),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun CoinPill(amount: Int, prefix: String = "") {
    Row(
        Modifier
            .clip(CircleShape)
            .background(C.coinBg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CoinIcon(18.dp)
        Text(prefix + money(amount), color = C.coinFg, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
}

@Composable
fun StatBar(label: String, value: Float, color: Color, text: String) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = C.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(text, color = C.ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
        Box(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(C.track),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(value.coerceIn(0f, 1f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(color),
            )
        }
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = C.teal,
    content: Color = Color.White,
) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(if (enabled) container else C.track)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) content else C.sub,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
        )
    }
}

@Composable
fun Tag(text: String) {
    Text(
        text,
        Modifier
            .clip(CircleShape)
            .background(C.chipBg)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        color = C.chipFg,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 13.sp,
    )
}

@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(if (selected) C.teal else C.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Color.White else C.ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}

/** Indicatore con zona ideale (verde) e marcatore, valori da 0 a 1. */
@Composable
fun Meter(label: String, value: String, pos: Float, zoneStart: Float, zoneEnd: Float) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = C.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(value, color = C.ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
        Canvas(
            Modifier
                .padding(top = 4.dp)
                .fillMaxWidth()
                .height(20.dp),
        ) {
            val h = 10.dp.toPx()
            val top = (size.height - h) / 2f
            drawRoundRect(C.track, Offset(0f, top), Size(size.width, h), CornerRadius(h / 2f))
            drawRoundRect(
                C.zone,
                Offset(zoneStart.coerceIn(0f, 1f) * size.width, top),
                Size((zoneEnd.coerceAtMost(1f) - zoneStart.coerceAtLeast(0f)).coerceAtLeast(0f) * size.width, h),
                CornerRadius(h / 2f),
            )
            val cx = pos.coerceIn(0f, 1f) * size.width
            drawCircle(Color.White, 9.dp.toPx(), Offset(cx, size.height / 2f))
            drawCircle(C.ink, 6.dp.toPx(), Offset(cx, size.height / 2f))
        }
    }
}

val noBorder = BorderStroke(0.dp, Color.Transparent)
