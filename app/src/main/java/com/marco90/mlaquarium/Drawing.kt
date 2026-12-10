package com.marco90.mlaquarium

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

fun currentHour(): Float {
    val t = LocalTime.now()
    return t.hour + t.minute / 60f
}

fun nightAmount(h: Float): Float = when {
    h in 8f..19f -> 0f
    h < 6f || h > 21f -> 1f
    h < 8f -> (8f - h) / 2f
    else -> (h - 19f) / 2f
}

private val nightC = Color(0xFF0B2A3A)
private val round = StrokeCap.Round
private fun st(w: Float) = Stroke(width = w, cap = round)

// ====================================================================== PESCI

/**
 * Disegna un pesce con la coda a sinistra e la testa a destra (facing = 1)
 * o specchiato (facing = -1). [length] è la lunghezza in pixel del corpo.
 */
fun DrawScope.drawFish(
    sp: Species,
    cx: Float,
    cy: Float,
    length: Float,
    facing: Float,
    time: Float,
    night: Float = 0f,
    sick: Boolean = false,
    silhouette: Boolean = false,
    morph: Int = 0,
    scared: Float = 0f,
    tailPh: Float = Float.NaN,
    swim: Float = 0.5f,
    pitch: Float = 0f,
) {
    val s = length / 52f
    val gray = Color(0xFF9AA8AE)
    val mo = Catalog.morph(morph)
    fun recolor(c: Color): Color = if (mo.id == 0) c else lerp(c, Color(mo.color), mo.amount)
    fun tint(c: Color): Color {
        if (silhouette) return Color(0xFFB9C7CC)
        var r = c
        if (sick) r = lerp(r, gray, 0.55f)
        if (night > 0f) r = lerp(r, nightC, night * 0.45f)
        return r
    }
    if (!sp.isFish) {
        drawCritter(sp, cx, cy, length, facing, time, { tint(recolor(it)) }, silhouette, scared.coerceIn(0f, 1f), pitch)
        return
    }
    if (sp.shape == Shape.SHARK) {
        drawShark(sp, cx, cy, s, facing, time, { tint(recolor(it)) }, silhouette)
        return
    }
    if (sp.shape == Shape.HORSE) {
        drawSeahorse(sp, cx, cy, s, facing, time, { tint(recolor(it)) }, silhouette)
        return
    }
    val sw = if (tailPh.isNaN()) sin(time * 6f + length) * 4f else sin(tailPh) * (1.2f + 4.2f * swim)
    val hh = when (sp.shape) {
        Shape.TALL -> 27f
        Shape.SLIM -> 12f
        Shape.ROUND -> 24f
        Shape.FLAT -> 15f
        else -> 18f
    }
    val bodyC = tint(recolor(Color(sp.body)))
    val finC = tint(recolor(Color(sp.tail)))
    val acc = tint(Color(sp.accent))
    withTransform({
        translate(cx - 26f * s * facing, cy)
        scale(facing * s, s, Offset.Zero)
        if (pitch != 0f) rotate(pitch, Offset(26f, 0f))
    }) {
        // ---- coda
        val tail = Path().apply {
            when (sp.tailStyle) {
                TailStyle.FORK -> {
                    moveTo(3f, 0f)
                    lineTo(-17f, -13f + sw)
                    quadraticBezierTo(-12f, -4f + sw * 0.4f, -10f, sw * 0.3f)
                    quadraticBezierTo(-12f, 4f + sw * 0.4f, -17f, 13f + sw)
                    close()
                }
                TailStyle.ROUND -> {
                    moveTo(3f, 0f)
                    cubicTo(-8f, -15f + sw, -21f, -12f + sw, -20f, sw * 0.5f)
                    cubicTo(-21f, 12f + sw, -8f, 15f + sw, 3f, 0f)
                    close()
                }
                TailStyle.LONG -> {
                    moveTo(4f, 0f)
                    cubicTo(-10f, -22f + sw, -32f, -22f + sw * 1.5f, -36f, -6f + sw * 1.6f)
                    cubicTo(-31f, 4f + sw * 1.6f, -28f, 18f + sw * 1.4f, -10f, 21f + sw)
                    cubicTo(-4f, 13f, -1f, 6f, 4f, 0f)
                    close()
                }
                TailStyle.FAN -> {
                    moveTo(3f, 0f)
                    cubicTo(-7f, -18f + sw, -23f, -21f + sw, -26f, -11f + sw)
                    cubicTo(-19f, -6f + sw * 0.5f, -19f, 6f + sw * 0.5f, -26f, 11f + sw)
                    cubicTo(-23f, 21f + sw, -7f, 18f + sw, 3f, 0f)
                    close()
                }
            }
        }
        drawPath(tail, finC)
        if (!silhouette) {
            clipPath(tail) {
                val ray = lerp(finC, Color.Black, 0.18f).copy(alpha = 0.45f)
                for (i in -3..3) {
                    drawLine(ray, Offset(2f, 0f), Offset(-36f, i * 7f + sw), strokeWidth = 0.8f, cap = round)
                }
            }
        }

        // ---- pinne dorsale e anale
        val fh = when {
            sp.shape == Shape.TALL -> 22f
            sp.tailStyle == TailStyle.LONG -> 11f
            else -> 6f
        }
        val dorsal = Path().apply {
            moveTo(12f, -hh * 0.6f)
            cubicTo(16f, -hh * 0.62f - fh, 24f + sw * 0.2f, -hh * 0.62f - fh * 1.05f, 33f, -hh * 0.58f)
            close()
        }
        drawPath(dorsal, finC)
        if (sp.shape == Shape.TALL || sp.tailStyle == TailStyle.LONG) {
            val anal = Path().apply {
                moveTo(12f, hh * 0.55f)
                cubicTo(16f, hh * 0.6f + fh, 24f - sw * 0.2f, hh * 0.6f + fh, 32f, hh * 0.5f)
                close()
            }
            drawPath(anal, finC)
        }

        // ---- corpo
        val body = Path().apply {
            when (sp.shape) {
                Shape.ROUND -> {
                    moveTo(0f, 0f)
                    cubicTo(3f, -hh * 1.15f, 42f, -hh * 1.1f, 52f, 0f)
                    cubicTo(42f, hh * 1.1f, 3f, hh * 1.15f, 0f, 0f)
                }
                Shape.FLAT -> {
                    moveTo(0f, 0f)
                    cubicTo(9f, -hh, 36f, -hh * 1.1f, 52f, 1f)
                    cubicTo(40f, hh * 0.55f, 9f, hh * 0.6f, 0f, 0f)
                }
                Shape.TALL -> {
                    moveTo(1f, 0f)
                    cubicTo(10f, -hh, 34f, -hh, 52f, 0f)
                    cubicTo(34f, hh, 10f, hh, 1f, 0f)
                }
                else -> {
                    moveTo(0f, 0f)
                    cubicTo(9f, -hh, 38f, -hh, 52f, 0f)
                    cubicTo(38f, hh, 9f, hh, 0f, 0f)
                }
            }
            close()
        }
        drawPath(body, bodyC)
        if (!silhouette) {
            clipPath(body) {
                drawPattern(sp, hh, acc, bodyC, time)
                // pancia più chiara e dorso più scuro
                drawOval(Color.White.copy(alpha = 0.22f), Offset(6f, hh * 0.15f), Size(42f, hh * 1.1f))
                drawRect(Color.Black.copy(alpha = 0.09f), Offset(0f, -hh * 1.2f), Size(56f, hh * 0.65f))
                // riflesso
                drawOval(Color.White.copy(alpha = 0.18f), Offset(18f, -hh * 0.62f), Size(20f, hh * 0.28f))
                if (mo.id == 5 || mo.id == 2) {
                    val sx = ((time * 0.6f) % 3f) * 30f - 20f
                    drawRect(Color.White.copy(alpha = 0.3f), Offset(sx, -hh * 1.2f), Size(6f, hh * 2.4f))
                }
            }
            // opercolo
            drawPath(
                Path().apply { moveTo(38f, -hh * 0.42f); quadraticBezierTo(34f, 0f, 38f, hh * 0.42f) },
                Color.Black.copy(alpha = 0.14f), style = st(1.4f),
            )
            // pinna pettorale
            val pf = if (tailPh.isNaN()) sin(time * 5f) * 2f else sin(tailPh * 0.7f) * (1.2f + 2.6f * (1f - swim))
            drawPath(Path().apply {
                moveTo(33f, 3f)
                cubicTo(28f, 5f + pf, 25f, 10f + pf, 27f, 11f + pf)
                cubicTo(30f, 10f, 33f, 7f, 33f, 3f)
                close()
            }, lerp(finC, Color.White, 0.15f).copy(alpha = 0.85f))
            // occhio
            val eyeY = if (sp.shape == Shape.FLAT) -4f else -3f
            drawCircle(tint(Color.White), 3.6f, Offset(43f, eyeY))
            drawCircle(tint(Color(if (mo.id == 1) 0xFFE5484D else 0xFF17323D)), 1.9f, Offset(44f, eyeY))
            drawCircle(Color.White.copy(alpha = 0.9f), 0.7f, Offset(44.6f, eyeY - 0.8f))
            // bocca
            drawLine(Color.Black.copy(alpha = 0.25f), Offset(49.5f, 2.2f), Offset(51.5f, 1.4f), strokeWidth = 0.9f, cap = round)
            if (sp.bottom && sp.shape == Shape.FLAT) {
                val bc = lerp(bodyC, Color.Black, 0.3f)
                drawLine(bc, Offset(50f, 2f), Offset(55f, 5f), strokeWidth = 0.7f, cap = round)
                drawLine(bc, Offset(49f, 3f), Offset(53f, 7f), strokeWidth = 0.7f, cap = round)
            }
        }
    }
}

private val spotPts = listOf(
    12f to -5f, 18f to 3f, 24f to -8f, 27f to 6f, 31f to -2f, 15f to 9f,
    20f to -11f, 35f to 4f, 9f to 2f, 29f to -11f, 22f to 10f, 37f to -6f,
)

private fun DrawScope.drawPattern(sp: Species, hh: Float, acc: Color, bodyC: Color, time: Float) {
    val outline = Color(0xFF1B1B1B)
    when (sp.pattern) {
        1 -> { // bande bianche bordate di nero (pagliaccio)
            for ((x0, w) in listOf(4f to 4f, 19f to 7f, 37f to 5f)) {
                val p = Path().apply {
                    moveTo(x0, -hh * 1.2f); cubicTo(x0 + 4f, -hh * 0.4f, x0 + 4f, hh * 0.4f, x0, hh * 1.2f)
                    lineTo(x0 + w, hh * 1.2f); cubicTo(x0 + w + 4f, hh * 0.4f, x0 + w + 4f, -hh * 0.4f, x0 + w, -hh * 1.2f)
                    close()
                }
                drawPath(p, outline.copy(alpha = 0.85f), style = Stroke(1.6f))
                drawPath(p, Color.White)
            }
        }
        2 -> { // linea lungo il corpo
            drawPath(
                Path().apply { moveTo(10f, -2f); cubicTo(20f, -hh * 0.45f, 34f, -hh * 0.45f, 46f, -1f) },
                acc, style = st(2.4f),
            )
        }
        3 -> { // banda verticale sull'occhio e macchia
            drawRect(acc.copy(alpha = 0.85f), Offset(40f, -hh * 1.2f), Size(5f, hh * 2.4f))
            drawCircle(acc.copy(alpha = 0.7f), hh * 0.28f, Offset(18f, -hh * 0.35f))
        }
        4 -> { // puntini
            for ((px, py) in spotPts) {
                drawCircle(acc.copy(alpha = 0.6f), 1.6f, Offset(px, py * hh / 18f))
            }
        }
        5 -> { // neon: banda blu e rosso sulla parte posteriore
            drawRect(Color(0xFFE5484D), Offset(0f, 1f), Size(30f, hh * 1.2f))
            val shimmer = 0.75f + 0.25f * sin(time * 2f)
            drawPath(
                Path().apply { moveTo(6f, -1f); cubicTo(18f, -4f, 34f, -4f, 46f, -2f) },
                lerp(acc, Color(0xFF7FE7FF), 1f - shimmer), style = st(3.2f),
            )
        }
        6 -> { // righe orizzontali
            for (yy in listOf(-hh * 0.5f, -hh * 0.05f, hh * 0.4f)) {
                drawPath(
                    Path().apply { moveTo(0f, yy); cubicTo(16f, yy - 2f, 32f, yy - 2f, 52f, yy * 0.4f) },
                    acc, style = st(2.2f),
                )
            }
        }
        7 -> { // bande verticali (scalare)
            for (x in listOf(14f, 26f, 38f)) {
                drawRect(acc.copy(alpha = 0.55f), Offset(x, -hh * 1.2f), Size(3f, hh * 2.4f))
            }
        }
        8 -> { // linee ondulate (discus)
            for (row in -3..3) {
                val y0 = row * hh * 0.28f
                drawPath(Path().apply {
                    moveTo(0f, y0)
                    var x = 0f
                    while (x < 52f) {
                        quadraticBezierTo(x + 3f, y0 - 2f, x + 6f, y0); x += 6f
                    }
                }, acc.copy(alpha = 0.75f), style = st(1.3f))
            }
        }
        9 -> { // idolo moresco: bande nere larghe e sella gialla
            drawRect(Color(0xFFFFD23F), Offset(16f, -hh * 1.2f), Size(14f, hh * 0.9f))
            drawRect(acc, Offset(4f, -hh * 1.2f), Size(12f, hh * 2.4f))
            drawRect(acc, Offset(31f, -hh * 1.2f), Size(7f, hh * 2.4f))
        }
        10 -> { // mandarino: ghirigori arancioni
            for (row in -2..2) {
                val y0 = row * hh * 0.35f
                drawPath(Path().apply {
                    moveTo(2f, y0)
                    var x = 2f
                    var up = true
                    while (x < 50f) {
                        quadraticBezierTo(x + 2.5f, y0 + if (up) -3f else 3f, x + 5f, y0); x += 5f; up = !up
                    }
                }, acc, style = st(1.5f))
            }
            for ((px, py) in spotPts.take(6)) drawCircle(Color(0xFF3DDC97), 1.1f, Offset(px, py * hh / 18f))
        }
        15 -> { // piranha: pancia rossa e macchie scure sul fianco
            drawPath(Path().apply {
                moveTo(4f, hh * 0.05f); cubicTo(18f, hh * 0.35f, 40f, hh * 0.3f, 52f, hh * 0.05f)
                lineTo(52f, hh * 1.3f); lineTo(4f, hh * 1.3f); close()
            }, acc.copy(alpha = 0.85f))
            for ((px, py) in listOf(14f to -hh * 0.35f, 22f to -hh * 0.1f, 28f to -hh * 0.45f, 34f to -hh * 0.2f, 19f to -hh * 0.6f, 40f to -hh * 0.4f)) {
                drawCircle(Color(0xFF2C343A).copy(alpha = 0.55f), 1.3f, Offset(px, py))
            }
            drawRect(Color(0xFF2C343A).copy(alpha = 0.5f), Offset(47f, -hh * 0.3f), Size(2f, hh * 0.35f))
        }
        11 -> { // corydoras panda: maschera sull'occhio, macchia sul dorso e alla coda
            drawRect(acc, Offset(39f, -hh * 1.2f), Size(7f, hh * 1.6f))
            drawOval(acc, Offset(16f, -hh * 1.3f), Size(13f, hh * 0.9f))
            drawCircle(acc, hh * 0.45f, Offset(2f, 0f))
        }
        12 -> { // rasbora arlecchino: triangolo nero
            drawPath(Path().apply {
                moveTo(14f, 0f); lineTo(33f, -hh * 0.85f); lineTo(33f, hh * 0.65f); close()
            }, acc.copy(alpha = 0.9f))
        }
        13 -> { // ghiozzo neon: striscia azzurra elettrica
            val shimmer = 0.8f + 0.2f * sin(time * 2.5f)
            drawLine(lerp(acc, Color.White, 1f - shimmer), Offset(0f, -hh * 0.25f), Offset(52f, -hh * 0.25f), strokeWidth = hh * 0.35f)
        }
        14 -> { // ghiozzo testa gialla: testa gialla e riga blu sulla guancia
            drawRect(Color(0xFFFFD23F), Offset(34f, -hh * 1.2f), Size(20f, hh * 2.4f))
            drawLine(acc, Offset(38f, hh * 0.15f), Offset(50f, hh * 0.05f), strokeWidth = 1.8f, cap = round)
        }
    }
}

private fun DrawScope.drawSeahorse(
    sp: Species, cx: Float, cy: Float, s: Float, facing: Float, time: Float,
    tint: (Color) -> Color, silhouette: Boolean,
) {
    val c = tint(Color(sp.body))
    val dark = tint(Color(sp.accent))
    val bob = sin(time * 1.5f) * 1.5f
    withTransform({
        translate(cx, cy + bob * s)
        scale(facing * s * 1.1f, s * 1.1f, Offset.Zero)
    }) {
        // coda arricciata
        drawPath(Path().apply {
            moveTo(-2f, 8f)
            cubicTo(-4f, 18f, -2f, 24f, 4f, 24f)
            cubicTo(8f, 24f, 8f, 19f, 4f, 19f)
            cubicTo(2f, 19f, 2f, 21f, 3.5f, 21.5f)
        }, c, style = st(3.2f))
        // corpo
        val body = Path().apply {
            moveTo(-1f, -18f)
            cubicTo(6f, -16f, 9f, -8f, 7f, -1f)
            cubicTo(5f, 6f, 2f, 10f, -2f, 10f)
            cubicTo(-5f, 6f, -6f, -4f, -5f, -10f)
            cubicTo(-4.5f, -14f, -3f, -17f, -1f, -18f)
            close()
        }
        drawPath(body, c)
        // testa e muso
        drawCircle(c, 4.2f, Offset(0f, -20f))
        drawPath(Path().apply {
            moveTo(2f, -21.5f); lineTo(11f, -20f); lineTo(11f, -17.5f); lineTo(2f, -17f); close()
        }, c)
        // corona
        drawPath(Path().apply { moveTo(-2f, -23f); lineTo(-1f, -27f); lineTo(1.5f, -23.5f); close() }, c)
        if (!silhouette) {
            clipPath(body) {
                for (i in 0 until 8) {
                    val y = -14f + i * 3f
                    drawLine(dark.copy(alpha = 0.45f), Offset(-6f, y), Offset(9f, y + 1f), strokeWidth = 0.8f)
                }
                drawOval(Color.White.copy(alpha = 0.22f), Offset(0f, -12f), Size(6f, 16f))
            }
            // pinna dorsale che vibra
            val fl = sin(time * 14f) * 1.2f
            drawPath(Path().apply {
                moveTo(-5f, -6f); cubicTo(-10f + fl, -5f, -10f - fl, 1f, -4.5f, 2f); close()
            }, tint(Color(sp.tail)).copy(alpha = 0.8f))
            drawCircle(tint(Color.White), 1.6f, Offset(1.5f, -21f))
            drawCircle(tint(Color(0xFF17323D)), 0.9f, Offset(1.9f, -21f))
        }
    }
}

// ====================================================================== INVERTEBRATI

/**
 * Disegna gamberetti, lumache, gamberi, stelle, ricci, paguri e anemoni.
 * Il centro (cx, cy) sta circa a metà dell'animale; la testa guarda verso +x.
 * [scared] (0..1) chiude lumache e paguri nel guscio e ritira i tentacoli dell'anemone.
 */
private fun DrawScope.drawCritter(
    sp: Species, cx: Float, cy: Float, length: Float, facing: Float, time: Float,
    col: (Color) -> Color, silhouette: Boolean, scared: Float, pitch: Float = 0f,
) {
    val s = length / 52f
    val body = col(Color(sp.body))
    val second = col(Color(sp.tail))
    val acc = col(Color(sp.accent))
    val dark = col(Color(0xFF17323D))
    withTransform({
        translate(cx, cy)
        scale(facing * s, s, Offset.Zero)
        if ((sp.swimmer || sp.crawler) && pitch != 0f) rotate(pitch, Offset.Zero)
    }) {
        when (sp.kind) {
            Kind.SHRIMP -> drawShrimp(sp, body, acc, dark, time, silhouette)
            Kind.CRAYFISH -> drawCrayfish(body, second, acc, dark, time, silhouette)
            Kind.SNAIL -> drawSnail(body, second, acc, dark, time, silhouette, scared)
            Kind.STAR -> drawStar(body, acc, time, silhouette)
            Kind.URCHIN -> drawUrchin(body, second, acc, time, silhouette)
            Kind.HERMIT -> drawHermit(body, second, acc, dark, time, silhouette, scared)
            Kind.ANEMONE -> drawAnemone(body, second, acc, time, silhouette, scared)
            Kind.OCTOPUS -> drawOctopusSwim(body, second, acc, dark, time, silhouette, scared)
            Kind.JELLY -> drawJelly(sp.id == "medusa_luna", body, second, acc, time, silhouette)
            Kind.FISH -> {}
        }
    }
}

/** Polpo che nuota a getti: testa tonda davanti, le braccia scorrono dietro e si stringono a ogni spinta. */
private fun DrawScope.drawOctopusSwim(body: Color, second: Color, spots: Color, dark: Color, time: Float, silhouette: Boolean, scared: Float) {
    val camo = 0.5f + 0.5f * sin(time * 0.35f)
    var c = lerp(body, Color(0xFF8A7A6A), camo * 0.55f)
    var arm = lerp(second, Color(0xFF6E6052), camo * 0.55f)
    if (scared > 0f) { c = lerp(c, Color(0xFF5B2630), 0.7f); arm = lerp(arm, Color(0xFF3F1A22), 0.7f) }
    val jet = 0.5f + 0.5f * sin(time * 2.4f)
    val squeeze = 1f - 0.14f * jet
    val spread = 0.6f + 0.4f * (1f - jet)
    for (i in 0 until 8) {
        val d = (i - 3.5f) / 3.5f
        val y0 = d * 5.5f
        val len = 25f + 5f * (1f - abs(d))
        val w = sin(time * 2.4f - 1f + i * 0.7f) * (1f - scared * 0.4f)
        val path = Path().apply {
            moveTo(-2f, y0)
            cubicTo(-10f, y0 * 1.4f * spread + w * 2.5f, -19f, y0 * 1.9f * spread - w * 3f, -len, y0 * 2.3f * spread + w * 3.5f)
        }
        drawPath(path, arm, style = st(3.6f - abs(d) * 0.7f))
        if (!silhouette) drawPath(path, lerp(arm, Color.White, 0.25f), style = st(0.9f))
    }
    val mantle = Path().apply {
        moveTo(-3f, -9f * squeeze)
        cubicTo(8f, -15f * squeeze, 22f, -9f * squeeze, 24f, 0f)
        cubicTo(22f, 9f * squeeze, 8f, 14f * squeeze, -3f, 9f * squeeze)
        cubicTo(-8f, 5f, -8f, -5f, -3f, -9f * squeeze)
        close()
    }
    drawPath(mantle, c)
    if (!silhouette) {
        clipPath(mantle) {
            for ((px, py) in listOf(2f to -6f, 8f to 4f, 14f to -3f, 5f to 0f, 17f to 5f, -1f to 3f)) {
                drawCircle(spots.copy(alpha = 0.45f), 1.5f, Offset(px, py))
            }
            drawOval(Color.White.copy(alpha = 0.22f), Offset(2f, -11f * squeeze), Size(14f, 4f))
        }
        drawCircle(lerp(c, Color.White, 0.5f), 4f, Offset(15f, -3.5f))
        drawCircle(Color(0xFFE9C46A), 3f, Offset(15.6f, -3.5f))
        drawRect(dark, Offset(13.5f, -4.2f), Size(5f, 1.5f))
        drawOval(arm, Offset(-1f, 5f), Size(5f * (1f + 0.3f * jet), 3f))
    }
}

/** Medusa: ombrello che pulsa e tentacoli che lo seguono. [luna] = ombrello chiaro con quattro anelli, altrimenti Pelagia viola. */
private fun DrawScope.drawJelly(luna: Boolean, body: Color, second: Color, acc: Color, time: Float, silhouette: Boolean) {
    val p = sin(time * 2.6f)
    val w = 17f + 2.6f * p
    val h = 11f - 2.4f * p
    val top = -14f
    withTransform({ translate(0f, 6f) }) {
        // tentacoli e braccia orali (dietro l'ombrello)
        val n = if (luna) 14 else 8
        for (i in 0 until n) {
            val d = (i - (n - 1) / 2f) / ((n - 1) / 2f)
            val x0 = d * (w - 2f)
            val len = if (luna) 7f else 26f + 6f * (1f - abs(d))
            val wv = sin(time * 2.6f - 1.2f + i * 0.8f) * (if (luna) 1.2f else 3.2f)
            val path = Path().apply {
                moveTo(x0, 1f)
                cubicTo(x0 + wv, 1f + len * 0.35f, x0 - wv, 1f + len * 0.7f, x0 + wv * 0.6f, 1f + len)
            }
            drawPath(path, second.copy(alpha = if (luna) 0.55f else 0.7f), style = st(if (luna) 1.1f else 1.3f))
        }
        val oralLen = if (luna) 15f else 21f
        for (i in 0 until 4) {
            val x0 = (i - 1.5f) * 4.5f
            val wv = sin(time * 2.6f - 0.6f + i * 1.3f) * 2.4f
            val path = Path().apply {
                moveTo(x0, 0f)
                cubicTo(x0 + wv, oralLen * 0.35f, x0 - wv, oralLen * 0.7f, x0 + wv * 0.5f, oralLen)
            }
            drawPath(path, acc.copy(alpha = 0.75f), style = st(2.6f))
        }
        // ombrello
        val bell = Path().apply {
            moveTo(-w, 1f)
            cubicTo(-w, top - h * 0.4f, w, top - h * 0.4f, w, 1f)
            quadraticBezierTo(w * 0.5f, 4f + p, 0f, 2f)
            quadraticBezierTo(-w * 0.5f, 4f + p, -w, 1f)
            close()
        }
        drawPath(bell, body.copy(alpha = if (silhouette) 1f else 0.78f))
        if (!silhouette) {
            clipPath(bell) {
                if (luna) {
                    for ((px, py) in listOf(-5.5f to -6f, 5.5f to -6f, -4f to -2.5f, 4f to -2.5f)) {
                        drawCircle(acc.copy(alpha = 0.55f), 3.6f, Offset(px, py), style = Stroke(width = 1.6f))
                    }
                } else {
                    for ((px, py) in listOf(-9f to -4f, -3f to -8f, 4f to -9f, 10f to -5f, 0f to -3f, -6f to -1f, 7f to -1f)) {
                        drawCircle(acc.copy(alpha = 0.5f), 1.5f, Offset(px, py))
                    }
                }
                drawOval(Color.White.copy(alpha = 0.3f), Offset(-w * 0.6f, top + 3f), Size(w * 0.8f, 3.5f))
            }
            drawPath(bell, second.copy(alpha = 0.7f), style = Stroke(width = 1.2f))
        }
    }
}

private fun DrawScope.drawOctopus(body: Color, second: Color, spots: Color, dark: Color, time: Float, silhouette: Boolean, scared: Float) {
    // si mimetizza: il colore cambia piano piano; spaventato diventa scuro e arriccia le braccia
    val camo = 0.5f + 0.5f * sin(time * 0.35f)
    var c = lerp(body, Color(0xFF8A7A6A), camo * 0.55f)
    var arm = lerp(second, Color(0xFF6E6052), camo * 0.55f)
    if (scared > 0f) { c = lerp(c, Color(0xFF5B2630), 0.7f); arm = lerp(arm, Color(0xFF3F1A22), 0.7f) }
    val curl = 1f - 0.45f * scared
    // braccia
    for (i in 0 until 8) {
        val bx = 16f - i * 4.2f
        val d = (i - 3.5f)
        val w = sin(time * 2.2f + i * 0.9f) * 3f * (1f - scared * 0.5f)
        val ex = bx + d * 4.5f * curl + w
        val ey = 15f
        val path = Path().apply {
            moveTo(bx, 2f)
            cubicTo(bx + d * 1.5f, 10f, ex - d * 2f + w, 17f, ex, ey)
            cubicTo(ex + d * 1.5f, ey - 1f, ex + d * 2f + 2f, ey - 5f * curl, ex + d * 2.5f + 3f * curl, ey - 3f * curl)
        }
        drawPath(path, arm, style = st(4.2f))
        if (!silhouette) drawPath(path, lerp(arm, Color.White, 0.25f), style = st(1f))
    }
    // mantello e testa
    val mantle = Path().apply {
        moveTo(18f, 4f); cubicTo(22f, -10f, 12f, -14f, 0f, -16f)
        cubicTo(-14f, -17f, -22f, -9f, -17f, 0f); cubicTo(-10f, 5f, 6f, 8f, 18f, 4f); close()
    }
    drawPath(mantle, c)
    if (!silhouette) {
        clipPath(mantle) {
            for ((px, py) in listOf(-12f to -8f, -5f to -12f, 3f to -9f, -8f to -2f, 8f to -3f, 13f to -6f, -1f to -4f)) {
                drawCircle(spots.copy(alpha = 0.45f), 1.6f, Offset(px, py))
            }
            drawOval(Color.White.copy(alpha = 0.2f), Offset(-10f, -14f), Size(14f, 4f))
        }
        // occhi con pupilla orizzontale
        drawCircle(lerp(c, Color.White, 0.5f), 4f, Offset(11f, -5f))
        drawCircle(Color(0xFFE9C46A), 3f, Offset(11.5f, -5f))
        drawRect(dark, Offset(9.2f, -5.7f), Size(5f, 1.5f))
        // sifone che pulsa
        val pulse = 1f + 0.12f * sin(time * 2.4f)
        drawOval(arm, Offset(15f, 2f), Size(4f * pulse, 3f))
    }
}

private fun DrawScope.drawShark(sp: Species, cx: Float, cy: Float, s: Float, facing: Float, time: Float, col: (Color) -> Color, silhouette: Boolean) {
    val k = s * 0.7f
    val body = col(Color(sp.body))
    val fin = col(Color(sp.tail))
    val acc = col(Color(sp.accent))
    val sw = sin(time * 3.2f) * 3.5f
    val pf = sin(time * 2f) * 1.5f
    withTransform({
        translate(cx + 7.5f * k * facing, cy)
        scale(facing * k, k, Offset.Zero)
    }) {
        // coda eterocerca: lobo superiore più lungo
        val tail = Path().apply {
            moveTo(-24f, sw * 0.4f)
            quadraticBezierTo(-34f, -7f + sw, -45f, -22f + sw * 1.7f)
            quadraticBezierTo(-39f, -9f + sw, -38f, -2f + sw)
            quadraticBezierTo(-41f, 5f + sw, -38f, 11f + sw * 1.4f)
            quadraticBezierTo(-31f, 6f + sw * 0.6f, -24f, sw * 0.4f)
            close()
        }
        drawPath(tail, fin)
        // pinne: seconda dorsale, pelviche, pettorale e dorsale
        drawPath(Path().apply { moveTo(-13f, -5.5f); lineTo(-18f, -11f); lineTo(-21f, -4f); close() }, fin)
        drawPath(Path().apply { moveTo(-9f, 7.5f); lineTo(-14f, 13f); lineTo(-17f, 6f); close() }, fin)
        val bodyP = Path().apply {
            moveTo(30f, 2f)
            cubicTo(24f, -9f, 5f, -12.5f, -12f, -6.5f)
            cubicTo(-19f, -4f, -23f, -1f + sw * 0.3f, -26f, sw * 0.4f)
            cubicTo(-22f, 3f + sw * 0.3f, -12f, 7f, 0f, 9f)
            cubicTo(12f, 10f, 24f, 8f, 30f, 2f)
            close()
        }
        drawPath(bodyP, body)
        val dorsal = Path().apply { moveTo(7f, -10.5f); lineTo(-3f, -25f); lineTo(-10f, -7f); close() }
        val pect = Path().apply { moveTo(15f, 5.5f); lineTo(4f, 18f + pf); lineTo(-1f, 7f); close() }
        drawPath(dorsal, fin)
        drawPath(pect, fin)
        if (silhouette) return@withTransform
        clipPath(bodyP) {
            if (sp.pattern == 1) {
                // squalo bambù: fasce scure e macchie sul dorso
                for (x in listOf(18f, 8f, -2f, -12f, -21f)) {
                    drawRect(acc.copy(alpha = 0.55f), Offset(x, -14f), Size(4.5f, 11f))
                }
                for ((px, py) in listOf(21f to -2f, 12f to -4f, 2f to -3.5f, -8f to -2f, -17f to -1f)) {
                    drawCircle(acc.copy(alpha = 0.6f), 1.2f, Offset(px, py))
                }
                drawOval(Color.White.copy(alpha = 0.18f), Offset(-20f, 2f), Size(48f, 9f))
            } else {
                // pancia bianca (controombreggiatura)
                drawPath(Path().apply {
                    moveTo(31f, 2.5f); cubicTo(20f, 3.5f, 0f, 2f, -26f, 0.5f)
                    lineTo(-26f, 12f); lineTo(31f, 12f); close()
                }, Color.White.copy(alpha = 0.85f))
            }
            drawRect(Color.Black.copy(alpha = 0.1f), Offset(-30f, -14f), Size(64f, 6f))
            drawOval(Color.White.copy(alpha = 0.18f), Offset(2f, -9.5f), Size(22f, 3f))
        }
        if (sp.pattern == 0) {
            // punte nere delle pinne
            drawPath(Path().apply { moveTo(-0.5f, -20f); lineTo(-3f, -25f); lineTo(-6f, -15.5f); close() }, acc)
            drawPath(Path().apply { moveTo(-1f, 14f + pf); lineTo(4f, 18f + pf); lineTo(1.5f, 9f); close() }, acc)
            drawPath(Path().apply { moveTo(-45f, -22f + sw * 1.7f); lineTo(-37f, -13f + sw); lineTo(-41f, -9f + sw); close() }, acc)
            drawPath(Path().apply { moveTo(-38f, 11f + sw * 1.4f); lineTo(-41f, 5f + sw); lineTo(-35f, 8f + sw); close() }, acc)
        } else {
            // barbigli
            drawLine(col(Color(0xFF6B4C30)), Offset(27f, 4.5f), Offset(29f, 8f), strokeWidth = 1f, cap = round)
        }
        // branchie, bocca e occhio
        for (i in 0 until 4) drawLine(Color.Black.copy(alpha = 0.3f), Offset(15f - i * 2f, -3.5f), Offset(14f - i * 2f, 3.5f), strokeWidth = 0.8f)
        drawPath(Path().apply { moveTo(28f, 4.2f); quadraticBezierTo(24f, 6f, 20f, 5f) }, Color.Black.copy(alpha = 0.4f), style = st(0.9f))
        drawCircle(Color(0xFF111A1F), 1.7f, Offset(22f, -2.5f))
        drawCircle(Color.White.copy(alpha = 0.8f), 0.5f, Offset(22.5f, -3f))
    }
}

private fun DrawScope.drawShrimp(sp: Species, body: Color, acc: Color, dark: Color, time: Float, silhouette: Boolean) {
    val legC = lerp(body, Color.Black, 0.25f).copy(alpha = 0.85f)
    val longAnt = sp.pattern == 2
    val antC = if (longAnt) Color.White.copy(alpha = if (silhouette) 0.6f else 0.95f) else legC
    // antenne che ondeggiano
    val a1 = sin(time * 3f) * 3f
    val a2 = sin(time * 2.4f + 1f) * 3f
    drawPath(Path().apply { moveTo(25f, -6f); quadraticBezierTo(40f, -20f, if (longAnt) 58f else 48f, -14f + a1) }, antC, style = st(0.8f))
    drawPath(Path().apply { moveTo(25f, -6f); quadraticBezierTo(14f, -22f, if (longAnt) -22f else -6f, -20f + a2) }, antC, style = st(0.8f))
    // zampe che camminano
    for (i in 0 until 5) {
        val x = 8f + i * 3.6f
        val k = sin(time * 9f + i * 1.3f) * 1.6f
        drawLine(legC, Offset(x, 1f), Offset(x - 1.5f + k, 10f), strokeWidth = 0.9f, cap = round)
    }
    // pleopodi che vibrano sotto l'addome
    for (i in 0 until 4) {
        val x = 2f - i * 5f
        val k = sin(time * 18f + i) * 1.3f
        drawLine(legC, Offset(x, 3f), Offset(x - 2f + k, 7f), strokeWidth = 0.9f, cap = round)
    }
    // addome a segmenti, arcuato
    val segs = List(6) { i ->
        val x = 4f - i * 4.6f
        val y = -3f + i * i * 0.28f
        floatArrayOf(x, y, 6f - i * 0.45f, 5.4f - i * 0.4f)
    }
    for (sg in segs.reversed()) drawOval(body, Offset(sg[0] - sg[2], sg[1] - sg[3]), Size(sg[2] * 2f, sg[3] * 2f))
    val last = segs.last()
    // ventaglio della coda
    for (k in -1..1) {
        drawPath(Path().apply {
            moveTo(last[0] - 1f, last[1])
            quadraticBezierTo(last[0] - 6f, last[1] + k * 4f - 2f, last[0] - 9f, last[1] + k * 4.5f)
            quadraticBezierTo(last[0] - 5f, last[1] + k * 4f + 2f, last[0] - 1f, last[1])
            close()
        }, body)
    }
    // carapace e rostro
    drawOval(body, Offset(5f, -10f), Size(21f, 12f))
    drawPath(Path().apply { moveTo(23f, -8f); lineTo(31f, -10f); lineTo(24f, -5f); close() }, body)
    if (!silhouette) {
        when (sp.pattern) {
            1 -> { // Crystal Red: bande rosse su bianco
                drawOval(acc, Offset(6f, -10f), Size(10f, 12f))
                for (i in listOf(1, 3, 5)) {
                    val sg = segs[i]
                    drawOval(acc, Offset(sg[0] - sg[2], sg[1] - sg[3]), Size(sg[2] * 2f, sg[3] * 2f))
                }
            }
            2 -> { // pulitore: banda rossa sul dorso con riga bianca
                val back = Path().apply {
                    moveTo(26f, -8f); cubicTo(14f, -12f, 0f, -9f, segs[3][0], segs[3][1] - segs[3][3])
                    lineTo(last[0], last[1] - last[3])
                }
                drawPath(back, acc, style = st(4f))
                drawPath(back, Color.White, style = st(0.9f))
            }
        }
        drawOval(Color.White.copy(alpha = 0.25f), Offset(10f, -9f), Size(10f, 3f))
        drawCircle(dark, 1.7f, Offset(24f, -8.5f))
        drawCircle(Color.White.copy(alpha = 0.8f), 0.5f, Offset(24.5f, -9f))
    }
}

private fun DrawScope.drawCrayfish(body: Color, second: Color, acc: Color, dark: Color, time: Float, silhouette: Boolean) {
    val legC = lerp(body, Color.Black, 0.2f)
    val a1 = sin(time * 2.2f) * 3f
    drawPath(Path().apply { moveTo(24f, -6f); quadraticBezierTo(40f, -18f, 52f, -10f + a1) }, legC, style = st(0.9f))
    drawPath(Path().apply { moveTo(24f, -6f); quadraticBezierTo(36f, -14f, 46f, -16f - a1) }, legC, style = st(0.9f))
    for (i in 0 until 4) {
        val x = 6f + i * 4f
        val k = sin(time * 6f + i * 1.6f) * 1.8f
        drawPath(Path().apply { moveTo(x, 2f); lineTo(x + 1f + k, 6f); lineTo(x - 1f + k, 10f) }, legC, style = st(1.1f))
    }
    // addome piatto e coda
    for (i in 5 downTo 0) {
        val x = 2f - i * 4.4f
        drawOval(if (i % 2 == 0) body else second, Offset(x - 5f, -6f + i * 0.3f), Size(10f, 9f - i * 0.4f))
    }
    for (k in -1..1) {
        drawPath(Path().apply {
            moveTo(-22f, -2f); quadraticBezierTo(-28f, k * 5f - 3f, -31f, k * 5.5f - 1f)
            quadraticBezierTo(-27f, k * 5f + 1f, -22f, -2f); close()
        }, body)
    }
    // carapace
    drawOval(body, Offset(3f, -11f), Size(24f, 13f))
    // chele che si aprono e chiudono
    val open = (sin(time * 1.8f) + 1f) * 9f
    for ((dy, ph) in listOf(-1f to 0f, 3f to 1.2f)) {
        drawPath(Path().apply { moveTo(22f, dy); quadraticBezierTo(28f, dy - 4f, 31f, dy - 3f) }, body, style = st(2.4f))
        drawOval(body, Offset(30f, dy - 6f), Size(10f, 5.5f))
        withTransform({ rotate(-open - ph * 4f, Offset(38f, dy - 4.5f)) }) {
            drawPath(Path().apply { moveTo(38f, dy - 5.5f); lineTo(46f, dy - 5f); lineTo(38f, dy - 3.5f); close() }, body)
        }
        drawPath(Path().apply { moveTo(39f, dy - 3f); lineTo(46f, dy - 2f); lineTo(39f, dy - 1f); close() }, body)
    }
    if (!silhouette) {
        drawOval(Color.White.copy(alpha = 0.22f), Offset(8f, -10f), Size(12f, 3.5f))
        for (i in 0 until 5) drawLine(acc.copy(alpha = 0.5f), Offset(1f - i * 4.4f, -6f), Offset(1f - i * 4.4f, 1f), strokeWidth = 0.6f)
        drawCircle(dark, 1.6f, Offset(25f, -10f))
    }
}

private fun DrawScope.drawSnail(body: Color, foot: Color, acc: Color, dark: Color, time: Float, silhouette: Boolean, scared: Float) {
    val out = 1f - scared
    if (out > 0.05f) {
        val wave = sin(time * 2f) * 0.8f
        // il piede si allunga e si accorcia mentre scivola
        drawRoundRect(foot, Offset(-16f, 4f), Size(30f + 10f * out + sin(time * 2.4f) * 1.6f, 6f), CornerRadius(3f))
        val hx = 12f + 10f * out
        drawPath(Path().apply { moveTo(hx, 6f); quadraticBezierTo(hx + 3f, 0f, hx + 4f + wave, -4f * out) }, foot, style = st(1.3f))
        drawPath(Path().apply { moveTo(hx - 1f, 6f); quadraticBezierTo(hx + 4f, 2f, hx + 7f - wave, -1f * out) }, foot, style = st(1.3f))
        if (!silhouette) drawCircle(dark, 0.9f, Offset(hx + 1.5f, 4.5f))
    }
    val shell = Path().apply {
        moveTo(-17f, 7f); cubicTo(-18f, -14f, 14f, -16f, 16f, 7f); close()
    }
    drawPath(shell, body)
    if (!silhouette) {
        clipPath(shell) {
            for (i in -4..4) {
                val x = i * 4.2f
                drawPath(Path().apply { moveTo(x - 6f, -14f); quadraticBezierTo(x + 4f, -4f, x - 2f, 8f) }, acc, style = st(1.6f))
            }
            drawOval(Color.White.copy(alpha = 0.25f), Offset(-8f, -10f), Size(12f, 5f))
        }
        drawCircle(lerp(body, Color.White, 0.3f), 2.5f, Offset(-10f, -3f))
        drawPath(shell, Color.Black.copy(alpha = 0.18f), style = st(0.8f))
    }
}

private fun DrawScope.drawStar(body: Color, acc: Color, time: Float, silhouette: Boolean) {
    withTransform({ scale(1f, 0.5f, Offset(0f, 6f)) }) {
        val star = Path()
        for (i in 0 until 5) {
            val a = -PI.toFloat() / 2f + i * 2f * PI.toFloat() / 5f + sin(time * 0.7f + i * 1.7f) * 0.07f
            val a0 = a - PI.toFloat() / 5f
            val tip = Offset(cos(a) * 25f, 6f + sin(a) * 25f)
            val inner = Offset(cos(a0) * 8f, 6f + sin(a0) * 8f)
            if (i == 0) star.moveTo(inner.x, inner.y) else star.lineTo(inner.x, inner.y)
            val c1 = Offset(cos(a - 0.18f) * 17f, 6f + sin(a - 0.18f) * 17f)
            val c2 = Offset(cos(a + 0.18f) * 17f, 6f + sin(a + 0.18f) * 17f)
            star.quadraticBezierTo(c1.x, c1.y, tip.x, tip.y)
            val a1 = a + PI.toFloat() / 5f
            star.quadraticBezierTo(c2.x, c2.y, cos(a1) * 8f, 6f + sin(a1) * 8f)
        }
        star.close()
        drawPath(star, body)
        if (!silhouette) {
            clipPath(star) {
                for (i in 0 until 5) {
                    val a = -PI.toFloat() / 2f + i * 2f * PI.toFloat() / 5f
                    var r = 6f
                    while (r < 23f) {
                        drawCircle(acc.copy(alpha = 0.55f), 1.3f, Offset(cos(a) * r, 6f + sin(a) * r))
                        r += 3.5f
                    }
                }
                drawCircle(Color.White.copy(alpha = 0.18f), 7f, Offset(-2f, 3f))
            }
            drawPath(star, Color.Black.copy(alpha = 0.15f), style = Stroke(0.8f))
        }
    }
}

private fun DrawScope.drawUrchin(body: Color, band: Color, spine: Color, time: Float, silhouette: Boolean) {
    // aculei
    for (i in 0 ..16) {
        val a = PI.toFloat() * (1.05f + i * 0.9f / 16f) + sin(time * 1.1f + i * 0.8f) * 0.08f
        val base = Offset(cos(a) * 13f, 8f + sin(a) * 15f)
        val tip = Offset(cos(a) * 22f, 8f + sin(a) * 24f)
        drawLine(spine, base, tip, strokeWidth = 1.3f, cap = round)
    }
    val dome = Path().apply { moveTo(-15f, 9f); cubicTo(-15f, -12f, 15f, -12f, 15f, 9f); close() }
    drawPath(dome, body)
    if (!silhouette) {
        clipPath(dome) {
            for (i in -2..2) {
                val x = i * 6.5f
                drawPath(Path().apply { moveTo(x * 0.3f, -8f); quadraticBezierTo(x, 0f, x * 1.1f, 10f) }, band, style = Stroke(2.6f))
            }
            drawOval(Color.White.copy(alpha = 0.2f), Offset(-8f, -6f), Size(9f, 4f))
        }
        // pezzetti di conchiglia che porta sopra
        drawOval(Color(0xFFF2E6D0), Offset(-5f, -10f), Size(5f, 2.6f))
        drawOval(Color(0xFFE8C9B8), Offset(3f, -8f), Size(4f, 2.2f))
        for (i in 0 until 6) {
            val x = -12f + i * 4.8f
            drawLine(band.copy(alpha = 0.7f), Offset(x, 9f), Offset(x + sin(time * 3f + i) * 0.8f, 11f), strokeWidth = 0.6f)
        }
    }
}

private fun DrawScope.drawHermit(shellC: Color, legs: Color, ant: Color, dark: Color, time: Float, silhouette: Boolean, scared: Float) {
    val out = scared < 0.5f
    if (out) {
        val a = sin(time * 2.6f) * 3f
        drawPath(Path().apply { moveTo(14f, -4f); quadraticBezierTo(24f, -14f, 34f, -10f + a) }, ant, style = st(0.8f))
        drawPath(Path().apply { moveTo(14f, -4f); quadraticBezierTo(22f, -16f, 30f, -16f - a) }, ant, style = st(0.8f))
        for (i in 0 until 3) {
            val k = sin(time * 8f + i * 2f) * 2f
            val x0 = 7f + i * 2.5f
            val mid = Offset(x0 + 5f + k, 3f)
            val end = Offset(x0 + 7f + k * 1.3f, 10f)
            drawLine(legs, Offset(x0, 0f), mid, strokeWidth = 2f, cap = round)
            drawLine(legs, mid, end, strokeWidth = 1.8f, cap = round)
            if (!silhouette) drawCircle(Color(0xFFFFB347), 0.8f, mid)
        }
        drawOval(legs, Offset(13f, -1f), Size(7f, 4.5f))
        drawOval(legs, Offset(12f, 3f), Size(5f, 3.5f))
        drawLine(ant, Offset(12f, -4f), Offset(15f, -11f), strokeWidth = 1f)
        drawLine(ant, Offset(13f, -4f), Offset(18f, -10f), strokeWidth = 1f)
        if (!silhouette) {
            drawCircle(dark, 1.2f, Offset(15f, -11f))
            drawCircle(dark, 1.2f, Offset(18f, -10f))
        }
    } else {
        drawOval(legs, Offset(8f, -1f), Size(5f, 4f))
    }
    // conchiglia a spirale
    val shell = Path().apply {
        moveTo(10f, 8f); cubicTo(10f, -6f, 2f, -14f, -10f, -12f)
        cubicTo(-22f, -10f, -24f, 2f, -18f, 8f); close()
    }
    drawPath(shell, shellC)
    if (!silhouette) {
        clipPath(shell) {
            val line = lerp(shellC, Color.Black, 0.3f)
            drawPath(Path().apply { moveTo(-18f, 6f); cubicTo(-20f, -6f, -4f, -12f, 2f, -2f) }, line, style = st(1f))
            drawPath(Path().apply { moveTo(-14f, 6f); cubicTo(-16f, -3f, -6f, -6f, -3f, 1f) }, line, style = st(1f))
            drawOval(Color.White.copy(alpha = 0.25f), Offset(-12f, -10f), Size(10f, 4f))
        }
        drawOval(lerp(shellC, Color.Black, 0.45f), Offset(5f, -3f), Size(6f, 11f))
    }
}

private fun DrawScope.drawAnemone(tent: Color, column: Color, tip: Color, time: Float, silhouette: Boolean, scared: Float) {
    val shrink = 1f - 0.7f * scared
    val back = lerp(tent, Color.Black, 0.18f)
    for (row in 0..1) {
        val n = if (row == 0) 12 else 14
        for (i in 0 until n) {
            val bx = -14f + i * (28f / (n - 1)) + row * 1f
            val len = (12f + ((i * 7 + row * 3) % 5) * 2f) * shrink
            val dir = (bx / 14f) * 0.9f + sin(time * 1.3f + i * 0.5f + row) * 0.25f
            val baseY = -4f + row * 2f
            val end = Offset(bx + sin(dir) * len, baseY - cos(dir) * len)
            val c = if (row == 0) back else tent
            drawPath(Path().apply {
                moveTo(bx, baseY); quadraticBezierTo(bx + sin(dir) * len * 0.4f, baseY - len * 0.6f, end.x, end.y)
            }, c, style = st(2.8f))
            if (!silhouette) {
                val bulb = Offset(bx + sin(dir) * len * 0.78f, baseY - cos(dir) * len * 0.78f)
                drawCircle(lerp(c, tip, 0.35f), 2.2f, bulb)
                drawCircle(tip, 1.1f, end)
            }
        }
    }
    drawRoundRect(column, Offset(-9f, -2f), Size(18f, 12f), CornerRadius(4f))
    drawOval(lerp(tent, Color.Black, 0.3f), Offset(-14f, -6f), Size(28f, 6f))
    if (!silhouette) drawOval(Color.White.copy(alpha = 0.18f), Offset(-6f, 0f), Size(5f, 7f))
}

// ====================================================================== ARREDI

private fun DrawScope.leaf(len: Float, wid: Float, color: Color, vein: Color) {
    val p = Path().apply {
        moveTo(0f, 0f)
        cubicTo(wid, -len * 0.3f, wid * 0.8f, -len * 0.8f, 0f, -len)
        cubicTo(-wid * 0.8f, -len * 0.8f, -wid, -len * 0.3f, 0f, 0f)
        close()
    }
    drawPath(p, color)
    drawLine(vein, Offset(0f, 0f), Offset(0f, -len * 0.92f), strokeWidth = 0.35f, cap = round)
    var y = -len * 0.2f
    while (y > -len * 0.85f) {
        drawLine(vein, Offset(0f, y), Offset(wid * 0.55f, y - len * 0.08f), strokeWidth = 0.25f)
        drawLine(vein, Offset(0f, y), Offset(-wid * 0.55f, y - len * 0.08f), strokeWidth = 0.25f)
        y -= len * 0.14f
    }
}

/** Disegna un arredo: origine al centro della base, unità = [k] pixel. */
fun DrawScope.drawDecor(d: Decor, cx: Float, by: Float, k: Float, time: Float, night: Float) {
    fun tc(c: Long): Color = lerp(Color(c), nightC, night * 0.55f)
    withTransform({
        translate(cx, by)
        scale(k, k, Offset.Zero)
    }) {
        when (d.id) {
            "pianta" -> {
                val greens = listOf(0xFF3FA879, 0xFF2F8E64, 0xFF4DBB86)
                for (i in 0 until 9) {
                    val bx = -7f + i * 1.7f
                    val hgt = 22f + (i * 37 % 11)
                    val sw = sin(time * 0.9f + i * 0.7f) * 3f
                    val p = Path().apply {
                        moveTo(bx, 0f)
                        cubicTo(bx - 2f + sw * 0.3f, -hgt * 0.35f, bx + 3f + sw * 0.7f, -hgt * 0.7f, bx + sw * 1.4f, -hgt)
                    }
                    drawPath(p, tc(greens[i % 3]), style = st(2.3f))
                    drawPath(p, tc(0xFF9BE6BE).copy(alpha = 0.45f), style = st(0.45f))
                }
            }
            "felce" -> {
                val angles = listOf(-62f, -42f, -22f, -5f, 12f, 30f, 50f, 66f)
                for ((i, a) in angles.withIndex()) {
                    val sway = sin(time * 0.8f + i) * 3f
                    withTransform({ rotate(a + sway, Offset(0f, -2.5f)) }) {
                        withTransform({ translate(0f, -2.5f) }) {
                            leaf(13f + (i * 13 % 6), 2.6f, tc(if (i % 2 == 0) 0xFF3E9A5C else 0xFF2E8250), tc(0xFF1E5E38))
                        }
                    }
                }
                drawOval(tc(0xFF6E7F8A), Offset(-7f, -4.5f), Size(14f, 5.5f))
                drawOval(tc(0xFF8D9DA7), Offset(-5f, -4.2f), Size(6f, 2f))
                drawLine(tc(0xFF5B4632), Offset(-6f, -3.5f), Offset(5f, -3.8f), strokeWidth = 1f, cap = round)
            }
            "alga" -> {
                for ((i, sx) in listOf(-4f, 0f, 4f).withIndex()) {
                    val hgt = listOf(22f, 28f, 18f)[i]
                    val sway = sin(time * 0.7f + i * 1.3f) * 1.5f
                    drawLine(tc(0xFF6B8F4E), Offset(sx, 0f), Offset(sx + sway, -hgt), strokeWidth = 0.7f, cap = round)
                    var y = -2f
                    while (y > -hgt) {
                        val f = -y / hgt
                        val col = lerp(tc(0xFF4E9A5A), tc(0xFFE0503C), f)
                        val lx = sx + sway * f
                        for (rot in listOf(-35f, 215f)) {
                            withTransform({ rotate(rot, Offset(lx, y)) }) {
                                drawOval(col, Offset(lx, y - 0.8f), Size(3.4f, 1.6f))
                            }
                        }
                        y -= 2.6f
                    }
                }
            }
            "kelp" -> {
                for ((i, sx) in listOf(-3f, 3.5f).withIndex()) {
                    val hgt = if (i == 0) 44f else 36f
                    val stalk = Path()
                    stalk.moveTo(sx, 0f)
                    var y = 0f
                    val pts = ArrayList<Offset>()
                    while (y > -hgt) {
                        val ny = y - 6f
                        val wx = sx + sin(time * 0.7f + ny * 0.12f + i) * (1.5f + -ny * 0.05f)
                        stalk.quadraticBezierTo(wx + 1.5f, (y + ny) / 2f, wx, ny)
                        pts.add(Offset(wx, ny))
                        y = ny
                    }
                    drawPath(stalk, tc(0xFF6E6A2A), style = st(1f))
                    for ((j, p) in pts.withIndex()) {
                        val side = if ((j + i) % 2 == 0) 1f else -1f
                        val bl = Path().apply {
                            moveTo(p.x, p.y)
                            cubicTo(p.x + side * 5f, p.y - 1f, p.x + side * 7f, p.y - 6f, p.x + side * 2f, p.y - 8f)
                            cubicTo(p.x + side * 3f, p.y - 4f, p.x + side * 1f, p.y - 2f, p.x, p.y)
                            close()
                        }
                        drawPath(bl, tc(if (j % 2 == 0) 0xFF9A8F3A else 0xFF85792F))
                        drawPath(bl, tc(0xFFC9BC62).copy(alpha = 0.5f), style = Stroke(0.3f))
                        drawCircle(tc(0xFFB8A84A), 0.9f, p)
                    }
                }
            }
            "conchiglia" -> {
                drawOval(Color.Black.copy(alpha = 0.15f), Offset(-5.5f, -0.8f), Size(11f, 1.8f))
                val shell = Path().apply {
                    moveTo(-1.5f, 0f)
                    cubicTo(-6f, -1f, -6f, -7.5f, 0f, -8f)
                    cubicTo(6f, -7.5f, 6f, -1f, 1.5f, 0f)
                    close()
                }
                drawPath(shell, Brush.verticalGradient(listOf(tc(0xFFFFD9CF), tc(0xFFF2A7A0)), -8f, 0f))
                clipPath(shell) {
                    for (i in 0..8) {
                        val a = PI.toFloat() * (0.1f + i * 0.1f)
                        drawLine(tc(0xFFD9867F), Offset(0f, 0f), Offset(-cos(a) * 9f, -sin(a) * 9f), strokeWidth = 0.45f)
                    }
                }
                drawPath(shell, tc(0xFFD9867F), style = Stroke(0.4f))
                drawRect(tc(0xFFE89A93), Offset(-3f, -1.6f), Size(2f, 1.6f))
                drawRect(tc(0xFFE89A93), Offset(1f, -1.6f), Size(2f, 1.6f))
                drawOval(Color.White.copy(alpha = 0.35f), Offset(-3f, -7f), Size(3f, 2f))
            }
            "stella" -> {
                withTransform({ scale(1f, 0.5f, Offset(0f, -2f)) }) {
                    val star = Path()
                    for (i in 0 until 10) {
                        val a = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
                        val r = if (i % 2 == 0) 5.5f else 2.2f
                        val px = cos(a) * r
                        val py = -2f + sin(a) * r
                        if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                    }
                    star.close()
                    drawPath(star, tc(0xFFFF8A4C))
                    drawPath(star, tc(0xFFD9622A), style = Stroke(0.4f))
                    for (i in 0 until 5) {
                        val a = -PI.toFloat() / 2f + i * 2f * PI.toFloat() / 5f
                        for (r in listOf(1.5f, 3f, 4.3f)) drawCircle(tc(0xFFFFC08A), 0.35f, Offset(cos(a) * r, -2f + sin(a) * r))
                    }
                }
            }
            "anfora" -> {
                withTransform({ rotate(-10f, Offset.Zero) }) {
                    val body = Path().apply {
                        moveTo(-2.2f, -15f)
                        cubicTo(-2.2f, -12f, -6f, -12f, -6f, -8f)
                        cubicTo(-6f, -4f, -2f, -2f, -1.5f, 0f)
                        lineTo(1.5f, 0f)
                        cubicTo(2f, -2f, 6f, -4f, 6f, -8f)
                        cubicTo(6f, -12f, 2.2f, -12f, 2.2f, -15f)
                        close()
                    }
                    val handle = Path().apply { moveTo(-2.2f, -14.3f); cubicTo(-5.5f, -15f, -6.8f, -12f, -5.4f, -10.4f) }
                    val handle2 = Path().apply { moveTo(2.2f, -14.3f); cubicTo(5.5f, -15f, 6.8f, -12f, 5.4f, -10.4f) }
                    drawPath(handle, tc(0xFFB05A2E), style = st(1f))
                    drawPath(handle2, tc(0xFFB05A2E), style = st(1f))
                    drawPath(body, Brush.horizontalGradient(listOf(tc(0xFFE08A57), tc(0xFFC86B3C), tc(0xFF9E4F28)), -6f, 6f))
                    clipPath(body) {
                        drawRect(tc(0xFF2A1D14), Offset(-7f, -10.2f), Size(14f, 2.2f))
                        val z = Path()
                        z.moveTo(-7f, -9f)
                        var x = -7f
                        var up = true
                        while (x < 7f) { x += 1f; z.lineTo(x, if (up) -9.8f else -8.6f); up = !up }
                        drawPath(z, tc(0xFFE08A57), style = Stroke(0.35f))
                        drawRect(tc(0xFF2A1D14), Offset(-7f, -5.2f), Size(14f, 0.6f))
                        drawOval(Color.White.copy(alpha = 0.18f), Offset(-4.5f, -12f), Size(2.4f, 8f))
                    }
                    drawPath(Path().apply { moveTo(3.5f, -6f); lineTo(2.5f, -4.5f); lineTo(3.3f, -3.4f); lineTo(2.4f, -2f) }, tc(0xFF5E2E17), style = Stroke(0.3f))
                    drawRoundRect(tc(0xFFB05A2E), Offset(-3f, -16.4f), Size(6f, 1.6f), CornerRadius(0.6f))
                }
            }
            "tronco" -> {
                drawOval(Color.Black.copy(alpha = 0.15f), Offset(-13f, -1.2f), Size(27f, 2.2f))
                // ramo
                withTransform({ rotate(-35f, Offset(-6f, -7f)) }) {
                    drawRoundRect(tc(0xFF8E6038), Offset(-7.2f, -13f), Size(2.4f, 7f), CornerRadius(1.2f))
                }
                drawRoundRect(
                    Brush.verticalGradient(listOf(tc(0xFFB98458), tc(0xFFA8764B), tc(0xFF7E5533)), -9f, 0f),
                    Offset(-13f, -9f), Size(24f, 8.5f), CornerRadius(4.2f),
                )
                for ((i, y) in listOf(-7.5f, -5.6f, -3.8f, -2.2f).withIndex()) {
                    drawPath(Path().apply {
                        moveTo(-11f + i, y)
                        cubicTo(-6f, y - 0.6f, -1f, y + 0.6f, 4f + i, y - 0.3f)
                    }, tc(0xFF6E4A2B), style = st(0.4f))
                }
                // sezione tagliata con gli anelli
                drawOval(tc(0xFFD8AD7C), Offset(8.5f, -9f), Size(5f, 8.5f))
                for (r in listOf(1.8f, 1.2f, 0.6f)) {
                    drawOval(tc(0xFFA8764B), Offset(11f - r * 1.1f, -4.75f - r * 1.9f), Size(r * 2.2f, r * 3.8f), style = Stroke(0.3f))
                }
                // muschio
                for ((mx, mr) in listOf(-9f to 1.6f, -6.5f to 1.2f, -2f to 1.8f, 2.5f to 1.1f)) {
                    drawCircle(tc(0xFF5FAE5A), mr, Offset(mx, -8.8f))
                    drawCircle(tc(0xFF7FC77A), mr * 0.5f, Offset(mx - 0.3f, -9.3f))
                }
            }
            "palombaro" -> {
                drawOval(Color.Black.copy(alpha = 0.15f), Offset(-7f, -1f), Size(14f, 2f))
                drawPath(Path().apply { moveTo(5f, -9f); cubicTo(9f, -9f, 10f, -5f, 9f, -1f) }, tc(0xFF4A4F55), style = st(1.3f))
                drawRoundRect(tc(0xFFA6782A), Offset(-6.5f, -3.5f), Size(13f, 3.5f), CornerRadius(1f))
                for (bx in listOf(-5f, -2f, 1f, 4f)) drawCircle(tc(0xFF6E4E18), 0.4f, Offset(bx + 0.5f, -1.8f))
                drawCircle(
                    Brush.radialGradient(listOf(tc(0xFFF2C66A), tc(0xFFD9A441), tc(0xFF9C7022)), Offset(-2f, -10f), 7f),
                    5.8f, Offset(0f, -8.5f),
                )
                drawCircle(tc(0xFF1F4E5F), 1.2f, Offset(-4.3f, -9.5f))
                drawCircle(tc(0xFFB07F25), 1.2f, Offset(-4.3f, -9.5f), style = Stroke(0.4f))
                drawCircle(tc(0xFF1F4E5F), 2.8f, Offset(1f, -8.3f))
                drawArc(Color.White.copy(alpha = 0.5f), 200f, 70f, false, Offset(-1f, -10.3f), Size(4f, 4f), style = st(0.4f))
                drawCircle(tc(0xFFB07F25), 2.9f, Offset(1f, -8.3f), style = Stroke(0.9f))
                for (i in 0 until 8) {
                    val a = i * PI.toFloat() / 4f
                    drawCircle(tc(0xFF7A5718), 0.35f, Offset(1f + cos(a) * 3.6f, -8.3f + sin(a) * 3.6f))
                }
                drawRoundRect(tc(0xFFB07F25), Offset(-1f, -15.4f), Size(2f, 1.6f), CornerRadius(0.4f))
                for (i in 0 until 3) {
                    val prog = (time * 5f + i * 9f) % 26f
                    val bx = sin(time * 2f + i) * 0.8f
                    drawCircle(Color.White.copy(alpha = 0.6f * (1f - prog / 26f)), 0.6f + i * 0.2f, Offset(bx, -16f - prog), style = Stroke(0.25f))
                }
            }
            "roccia" -> {
                drawOval(Color.Black.copy(alpha = 0.15f), Offset(-12f, -1.2f), Size(24f, 2.4f))
                val arch = Path().apply {
                    moveTo(-11f, 0f)
                    cubicTo(-12f, -10f, -6f, -16f, 0f, -16f)
                    cubicTo(6f, -16f, 12f, -10f, 11f, 0f)
                    lineTo(6f, 0f)
                    cubicTo(6f, -6f, 3f, -9f, 0f, -9f)
                    cubicTo(-3f, -9f, -6f, -6f, -6f, 0f)
                    close()
                }
                drawPath(arch, Brush.verticalGradient(listOf(tc(0xFFA3B2BC), tc(0xFF7E8E99), tc(0xFF5F6E78)), -16f, 0f))
                clipPath(arch) {
                    drawPath(Path().apply { moveTo(-8f, -11f); lineTo(-6f, -8f); lineTo(-7.5f, -5f) }, tc(0xFF4E5C66), style = Stroke(0.4f))
                    drawPath(Path().apply { moveTo(5f, -14f); lineTo(6.5f, -11f); lineTo(8.5f, -10f) }, tc(0xFF4E5C66), style = Stroke(0.4f))
                    drawPath(Path().apply { moveTo(-2f, -15.5f); lineTo(-1f, -12.5f) }, tc(0xFF4E5C66), style = Stroke(0.4f))
                    drawOval(Color.White.copy(alpha = 0.15f), Offset(-8f, -15f), Size(9f, 3f))
                }
                for ((mx, mr) in listOf(-4f to 1.4f, -1f to 1.1f, 2f to 1.5f, 5f to 1f)) {
                    drawCircle(tc(0xFF5FAE5A), mr, Offset(mx, -15.2f + abs(mx) * 0.2f))
                }
                drawOval(tc(0xFF8D9DA7), Offset(-13f, -3f), Size(5f, 3f))
                drawOval(tc(0xFF73838E), Offset(9f, -2.5f), Size(4.5f, 2.5f))
                drawOval(tc(0xFF9FAFB9), Offset(7f, -1.6f), Size(2.5f, 1.6f))
            }
            "anemone" -> {
                for (i in 0 until 18) {
                    val bx = -4f + i * (8f / 17f)
                    val len = 5f + (i * 7 % 3)
                    val sway = sin(time * 1.4f + i * 0.6f) * 1.8f
                    val dir = (bx / 4f) * 3f
                    val tip = Offset(bx + dir + sway, -5f - len)
                    drawPath(Path().apply {
                        moveTo(bx, -5f); quadraticBezierTo(bx + dir * 0.3f, -5f - len * 0.6f, tip.x, tip.y)
                    }, tc(0xFFFF9DCB), style = st(0.9f))
                    drawCircle(tc(0xFFFFD1E6), 0.55f, tip)
                }
                drawRoundRect(
                    Brush.verticalGradient(listOf(tc(0xFFC774E0), tc(0xFF8E44AD)), -6f, 0f),
                    Offset(-3.2f, -6f), Size(6.4f, 6f), CornerRadius(1.6f),
                )
                drawOval(tc(0xFFE6A6F5), Offset(-3f, -6.6f), Size(6f, 1.6f))
            }
            "cervello" -> {
                drawOval(Color.Black.copy(alpha = 0.15f), Offset(-7.5f, -1f), Size(15f, 2f))
                val dome = Path().apply { moveTo(-7f, 0f); cubicTo(-7f, -12f, 7f, -12f, 7f, 0f); close() }
                drawPath(dome, Brush.radialGradient(listOf(tc(0xFFD2DC86), tc(0xFFB8C46A), tc(0xFF8E9A4A)), Offset(-2f, -7f), 9f))
                clipPath(dome) {
                    for (row in 0 until 6) {
                        val y0 = -1.2f - row * 1.5f
                        drawPath(Path().apply {
                            moveTo(-8f, y0)
                            var x = -8f
                            var up = row % 2 == 0
                            while (x < 8f) { quadraticBezierTo(x + 0.9f, y0 + if (up) -1.1f else 1.1f, x + 1.8f, y0); x += 1.8f; up = !up }
                        }, tc(0xFF6F7A34), style = st(0.4f))
                    }
                }
            }
            "ventaglio" -> {
                val sway = sin(time * 0.6f) * 2f
                fun branch(x: Float, y: Float, ang: Float, len: Float, depth: Int) {
                    val a = (ang + sway * (6 - depth) * 0.3f) * PI.toFloat() / 180f
                    val ex = x + cos(a) * len
                    val ey = y + sin(a) * len
                    val col = lerp(tc(0xFF7B3FC4), tc(0xFFC79BFF), (5 - depth) / 5f)
                    drawLine(col, Offset(x, y), Offset(ex, ey), strokeWidth = 0.3f + depth * 0.3f, cap = round)
                    if (depth == 0) {
                        drawCircle(tc(0xFFE3CCFF), 0.4f, Offset(ex, ey))
                        return
                    }
                    branch(ex, ey, ang - 24f, len * 0.78f, depth - 1)
                    branch(ex, ey, ang + 24f, len * 0.78f, depth - 1)
                }
                branch(0f, 0f, -90f, 6f, 5)
                drawOval(tc(0xFF6E7F8A), Offset(-2.5f, -1.2f), Size(5f, 2f))
            }
            "scrigno" -> {
                drawOval(Color.Black.copy(alpha = 0.15f), Offset(-8f, -1f), Size(16f, 2f))
                val o = ((sin(time * 0.35f) - 0.55f) * 3f).coerceIn(0f, 1f)
                drawRoundRect(tc(0xFF9A6233), Offset(-7f, -7f), Size(14f, 7f), CornerRadius(0.6f))
                for (y in listOf(-4.8f, -2.4f)) drawLine(tc(0xFF6E4220), Offset(-7f, y), Offset(7f, y), strokeWidth = 0.3f)
                for (bx in listOf(-5f, 4f)) drawRect(tc(0xFFC9A646), Offset(bx, -7f), Size(1f, 7f))
                if (o > 0f) {
                    drawOval(tc(0xFFFFD23F), Offset(-6f, -8f - o), Size(12f, 2.4f + o))
                    for ((gx, gy) in listOf(-3f to -8.2f, 0f to -8.8f, 3f to -8.1f)) {
                        drawCircle(tc(0xFFFFE680), 0.7f, Offset(gx, gy - o))
                    }
                    val glint = (sin(time * 6f) + 1f) / 2f
                    drawCircle(Color.White.copy(alpha = 0.8f * glint * o), 0.5f, Offset(1.5f, -9.5f - o))
                    for (i in 0 until 3) {
                        val prog = (time * 6f + i * 5f) % 18f
                        drawCircle(Color.White.copy(alpha = 0.6f * o * (1f - prog / 18f)), 0.5f + i * 0.2f, Offset(-1f + i * 1.2f + sin(time + i) * 0.5f, -10f - prog), style = Stroke(0.25f))
                    }
                }
                withTransform({
                    translate(0f, -3.5f * o)
                    rotate(-18f * o, Offset(-7f, -7f))
                }) {
                    val lid = Path().apply {
                        moveTo(-7f, -7f); lineTo(-7f, -9f); cubicTo(-7f, -12f, 7f, -12f, 7f, -9f); lineTo(7f, -7f); close()
                    }
                    drawPath(lid, tc(0xFFAD7140))
                    drawPath(lid, tc(0xFF6E4220), style = Stroke(0.3f))
                    for (bx in listOf(-5f, 4f)) drawRect(tc(0xFFC9A646), Offset(bx, -11.2f), Size(1f, 4.2f))
                }
                drawRoundRect(tc(0xFFC9A646), Offset(-1f, -7.6f), Size(2f, 2.2f), CornerRadius(0.3f))
                drawCircle(tc(0xFF5A4610), 0.3f, Offset(0f, -6.6f))
            }
            "castello" -> {
                drawOval(Color.Black.copy(alpha = 0.15f), Offset(-13f, -1.2f), Size(26f, 2.4f))
                val c1 = tc(0xFFB9A6D9)
                val c2 = tc(0xFF9C86C9)
                val mortar = tc(0xFF8571B4).copy(alpha = 0.6f)
                fun bricks(x: Float, y: Float, w: Float, h: Float) {
                    var row = 0
                    var yy = y + 2f
                    while (yy < y + h) {
                        drawLine(mortar, Offset(x, yy), Offset(x + w, yy), strokeWidth = 0.25f)
                        var xx = x + if (row % 2 == 0) 1.5f else 0f
                        while (xx < x + w) {
                            drawLine(mortar, Offset(xx, yy - 2f), Offset(xx, yy), strokeWidth = 0.25f); xx += 3f
                        }
                        yy += 2f; row++
                    }
                }
                drawRect(c1, Offset(-8f, -15f), Size(16f, 15f))
                bricks(-8f, -15f, 16f, 15f)
                for (x in listOf(-8f, -4f, 0f, 4f)) drawRect(c1, Offset(x, -17f), Size(2.4f, 2f))
                for (tx in listOf(-13f, 7f)) {
                    drawRect(c2, Offset(tx, -23f), Size(6f, 23f))
                    bricks(tx, -23f, 6f, 23f)
                    drawPath(Path().apply { moveTo(tx - 0.8f, -23f); lineTo(tx + 3f, -31f); lineTo(tx + 6.8f, -23f); close() }, tc(0xFF6C4FA3))
                    drawLine(tc(0xFF5A4A35), Offset(tx + 3f, -31f), Offset(tx + 3f, -35f), strokeWidth = 0.35f)
                    val wv = sin(time * 3f + tx) * 0.6f
                    drawPath(Path().apply {
                        moveTo(tx + 3f, -35f); quadraticBezierTo(tx + 4.5f, -35.3f + wv, tx + 6f, -34.5f + wv); lineTo(tx + 3f, -33.3f); close()
                    }, tc(0xFFFF7A9A))
                    drawPath(Path().apply {
                        moveTo(tx + 2f, -15f); lineTo(tx + 2f, -17f); cubicTo(tx + 2f, -18.4f, tx + 4f, -18.4f, tx + 4f, -17f); lineTo(tx + 4f, -15f); close()
                    }, tc(0xFF3F3060))
                }
                drawPath(Path().apply {
                    moveTo(-2.5f, 0f); lineTo(-2.5f, -5f); cubicTo(-2.5f, -8.3f, 2.5f, -8.3f, 2.5f, -5f); lineTo(2.5f, 0f); close()
                }, tc(0xFF3F3060))
                drawLine(tc(0xFF6C5A92), Offset(0f, 0f), Offset(0f, -7.2f), strokeWidth = 0.25f)
                drawRect(tc(0xFF3F3060), Offset(-6f, -11f), Size(1.6f, 2.4f))
                drawRect(tc(0xFF3F3060), Offset(4.4f, -11f), Size(1.6f, 2.4f))
                for ((mx, mr) in listOf(-12f to 1.4f, -9f to 1f, 8f to 1.3f, 12f to 1f, -5f to 0.9f)) {
                    drawCircle(tc(0xFF5FAE5A), mr, Offset(mx, -0.4f))
                }
            }
            // sassi e corallo di base: disegnati in pixel, per questo si annulla la scala dell'arredo
            "sasso", "sasso2" -> withTransform({ scale(1f / k, 1f / k, Offset.Zero) }) {
                drawRock(0f, 0f, d.w * k, d.h * k, night, if (d.id == "sasso") 3 else 9)
            }
            "ciottolo" -> drawOval(lerp(Color(0xFF9FAFB9), Color(0xFF3A4C57), night * 0.7f), Offset(-d.w / 2f, -d.h), Size(d.w, d.h))
            "corallo_base" -> withTransform({ scale(1f / k, 1f / k, Offset.Zero) }) {
                drawBranchCoral(0f, 0f, k, night, time)
            }
            "radice" -> {
                val wc = lerp(Color(0xFF6B4A2E), Color(0xFF2E2216), night * 0.7f)
                drawPath(Path().apply {
                    moveTo(-7f, 0f); cubicTo(-3f, -6f, 1f, -10f, 7f, -14f)
                }, wc, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
                drawPath(Path().apply {
                    moveTo(1f, -9f); cubicTo(3f, -10f, 4f, -8f, 8f, -8f)
                }, wc, style = Stroke(width = 1.4f, cap = StrokeCap.Round))
            }
            "nave" -> {
                withTransform({ rotate(-8f, Offset(0f, 0f)) }) {
                    // albero e vela strappata
                    drawLine(tc(0xFF5E4027), Offset(0f, -10f), Offset(-1f, -24f), strokeWidth = 1.2f, cap = round)
                    drawLine(tc(0xFF5E4027), Offset(-6f, -20f), Offset(5f, -21f), strokeWidth = 0.7f, cap = round)
                    val wv = sin(time * 0.8f) * 0.8f
                    drawPath(Path().apply {
                        moveTo(-5.5f, -19.8f); lineTo(4.5f, -20.7f)
                        lineTo(4f + wv, -14f); lineTo(2f + wv, -15.5f); lineTo(0.5f + wv, -13.2f)
                        lineTo(-2f + wv, -15f); lineTo(-4.5f + wv, -13.8f); close()
                    }, tc(0xFFE8DDBF).copy(alpha = 0.85f))
                    drawRoundRect(tc(0xFF5E4027), Offset(-2.5f, -25.5f), Size(3.2f, 1.6f), CornerRadius(0.4f))
                    // scafo
                    val hull = Path().apply {
                        moveTo(-17f, 0f); lineTo(-16f, -9f); lineTo(13f, -11f)
                        cubicTo(17f, -11f, 18f, -7f, 16f, -3f); lineTo(14f, 0f); close()
                    }
                    drawPath(hull, Brush.verticalGradient(listOf(tc(0xFF8E6640), tc(0xFF7A5534), tc(0xFF57391F)), -11f, 0f))
                    clipPath(hull) {
                        var y = -9f
                        while (y < 0f) {
                            drawLine(tc(0xFF4E3219), Offset(-18f, y), Offset(18f, y - 1.3f), strokeWidth = 0.3f); y += 1.8f
                        }
                        drawPath(Path().apply {
                            moveTo(-9f, -6f); lineTo(-6f, -7.2f); lineTo(-4f, -5f); lineTo(-5f, -2.5f); lineTo(-8f, -2f); lineTo(-9.8f, -4f); close()
                        }, tc(0xFF21160C))
                    }
                    drawLine(tc(0xFFA27A4E), Offset(-16f, -9f), Offset(13f, -11f), strokeWidth = 0.6f, cap = round)
                    for (px in listOf(2f, 6f, 10f)) {
                        drawCircle(tc(0xFF1F4E5F), 1f, Offset(px, -6.5f - px * 0.05f))
                        drawCircle(tc(0xFFC9A646), 1.05f, Offset(px, -6.5f - px * 0.05f), style = Stroke(0.35f))
                    }
                    for ((i, sx) in listOf(-12f, -3f, 8f).withIndex()) {
                        val sw2 = sin(time + i) * 0.8f
                        drawPath(Path().apply {
                            moveTo(sx, -9.5f + sx * -0.06f); quadraticBezierTo(sx + sw2, -6f, sx + sw2 * 1.5f, -3.5f + i)
                        }, tc(0xFF4E9A5A), style = st(0.6f))
                    }
                }
            }
        }
    }
}

/** Anteprima di un arredo centrata in un riquadro (negozio). */
fun DrawScope.drawDecorPreview(d: Decor, time: Float = 0f) {
    val k = min(size.width * 0.78f / d.w, size.height * 0.78f / d.h)
    drawDecor(d, size.width / 2f, size.height * 0.92f, k, time, 0f)
}

// ====================================================================== VASCA

class Bubble(val x: Float, val speed: Float, val offset: Float, val r: Float)

private val bubbles = List(9) { Bubble(Random.nextFloat(), 24f + Random.nextFloat() * 30f, Random.nextFloat() * 400f, 2.5f + Random.nextFloat() * 4f) }
private val grains = Random(7).let { r -> List(140) { floatArrayOf(r.nextFloat(), 0.865f + r.nextFloat() * 0.13f, 1.5f + r.nextFloat() * 2.5f, r.nextFloat()) } }
private val specks = Random(11).let { r -> List(70) { floatArrayOf(r.nextFloat(), r.nextFloat() * 0.85f, 0.5f + r.nextFloat(), r.nextFloat() * 6f) } }
private val algae = Random(5).let { r ->
    List(46) {
        val edge = r.nextFloat()
        val x = if (edge < 0.5f) r.nextFloat() * 0.22f else 1f - r.nextFloat() * 0.22f
        floatArrayOf(x, r.nextFloat(), 0.4f + r.nextFloat(), 0.3f + r.nextFloat() * 0.6f)
    }
}
private val glows = Random(13).let { r -> List(30) { floatArrayOf(r.nextFloat(), r.nextFloat() * 0.8f, r.nextFloat() * 6f, 1f + r.nextFloat() * 2f) } }

/** Effetti temporanei della vasca (non salvati). */
class TankFx {
    /** x, y in pixel ed età in secondi. */
    val ripples = ArrayList<FloatArray>()
    var now = 0f
    /** Pulizia a mano: il vetro è diviso in celle, la spugna le pulisce. */
    var cleaning = false
    var glassBefore = 0f
    val grid = BooleanArray(GRID_COLS * GRID_ROWS)
    var spongeX = -1f
    var spongeY = -1f
    var sparkleStart = -10f

    fun startCleaning(glass: Float) {
        cleaning = true
        glassBefore = glass
        grid.fill(false)
        spongeX = -1f
    }

    /** Passa la spugna in (x, y) pixel; ritorna la parte pulita (0..1). */
    fun scrub(x: Float, y: Float, w: Float, h: Float): Float {
        spongeX = x
        spongeY = y
        val r = w * 0.1f
        val cw = w / GRID_COLS
        val ch = h / GRID_ROWS
        for (row in 0 until GRID_ROWS) for (col in 0 until GRID_COLS) {
            val cx = (col + 0.5f) * cw
            val cy = (row + 0.5f) * ch
            if (hypot(cx - x, cy - y) < r + cw * 0.3f) grid[row * GRID_COLS + col] = true
        }
        return grid.count { it } / grid.size.toFloat()
    }
}

const val GRID_COLS = 10
const val GRID_ROWS = 14

fun fishY(f: Fish, h: Float): Float = h * 0.06f + f.y * h * 0.74f
fun fishX(f: Fish, w: Float): Float = f.x * w
fun fishLength(f: Fish, w: Float): Float {
    val grow = if (f.adult) 1f else 0.5f + 0.5f * (f.age / Catalog.ADULT_AGE)
    return 46f * f.species.lengthScale * f.sizeGene * grow * (w / 360f).coerceIn(0.8f, 1.7f)
}

/** Da coordinata verticale dello schermo (0..1) a quella dei pesci. */
fun toFishY(py: Float): Float = (py - 0.06f) / 0.74f

private fun DrawScope.drawPlant(x: Float, base: Float, hgt: Float, color: Color, sway: Float) {
    val p = Path().apply {
        moveTo(x, base)
        cubicTo(x - hgt * 0.25f + sway, base - hgt * 0.35f, x + hgt * 0.2f + sway, base - hgt * 0.65f, x + sway * 1.5f, base - hgt)
    }
    drawPath(p, color, style = Stroke(width = 8f, cap = StrokeCap.Round))
    drawPath(p, lerp(color, Color.White, 0.3f).copy(alpha = 0.5f), style = Stroke(width = 2f, cap = StrokeCap.Round))
}

// ---------------------------------------------------------------- sfondo

private fun waterColors(kind: TankKind, bg: BgStyle): List<Long> = if (bg.id != "auto") {
    listOf(bg.top, bg.bottom, bg.nightTop, bg.nightBottom)
} else when (kind) {
    TankKind.FRESH -> listOf(0xFF7CC2B6, 0xFF2E8780, 0xFF1C4A45, 0xFF0B2A2A)
    TankKind.SALT -> listOf(0xFF5BB6E6, 0xFF176FA8, 0xFF173F66, 0xFF07223F)
    TankKind.MIXED -> listOf(0xFF5FB3CD, 0xFF237E9E, 0xFF1B4E68, 0xFF0A2C42)
    TankKind.JELLY -> listOf(0xFF4AA3E0, 0xFF1F5AA8, 0xFF182C66, 0xFF070E2E)
}

fun DrawScope.drawBackground(kind: TankKind, bg: BgStyle, night: Float, time: Float) {
    val w = size.width
    val h = size.height
    val c = waterColors(kind, bg)
    val top = lerp(Color(c[0]), Color(c[2]), night)
    val bottom = lerp(Color(c[1]), Color(c[3]), night)
    drawRect(Brush.verticalGradient(listOf(top, lerp(top, bottom, 0.55f), bottom), 0f, h))
    val far = lerp(lerp(top, bottom, 0.7f), Color.Black, 0.12f).copy(alpha = 0.55f)
    val near = lerp(bottom, Color.Black, 0.28f).copy(alpha = 0.6f)
    when (bg.scene) {
        1 -> { // parete di roccia
            for ((layer, col) in listOf(far, near).withIndex()) {
                val base = if (layer == 0) 0.3f else 0.5f
                val p = Path()
                p.moveTo(0f, h)
                p.lineTo(0f, h * base)
                var x = 0f
                var i = 0
                while (x < w) {
                    val nx = x + w * (0.08f + ((i * 37 + layer * 11) % 7) * 0.012f)
                    val ny = h * (base + (((i * 53 + layer * 29) % 9) - 4) * 0.02f)
                    p.quadraticBezierTo((x + nx) / 2f, ny - h * 0.04f, nx, ny)
                    x = nx; i++
                }
                p.lineTo(w, h); p.close()
                drawPath(p, col)
            }
        }
        2 -> { // foresta di piante
            for (i in 0 until 18) {
                val x = w * (i / 17f) + ((i * 31) % 7) * 3f
                val hh = h * (0.35f + ((i * 17) % 10) * 0.04f)
                val sw = sin(time * 0.5f + i) * 10f
                val col = if (i % 2 == 0) far else near
                drawPath(Path().apply {
                    moveTo(x, h)
                    cubicTo(x - 12f + sw * 0.3f, h - hh * 0.4f, x + 14f + sw * 0.7f, h - hh * 0.75f, x + sw, h - hh)
                }, col, style = Stroke(width = 10f, cap = StrokeCap.Round))
            }
        }
        3 -> { // rovine
            for ((i, cx) in listOf(0.12f, 0.3f, 0.62f, 0.82f).withIndex()) {
                val colH = h * listOf(0.45f, 0.3f, 0.5f, 0.22f)[i]
                val cw = w * 0.07f
                val x = cx * w
                drawRect(far, Offset(x - cw / 2f, h - colH), Size(cw, colH))
                for (k in 1..3) drawRect(far.copy(alpha = 0.25f), Offset(x - cw / 2f + k * cw / 4f, h - colH), Size(cw * 0.06f, colH))
                if (i != 3) drawRect(far, Offset(x - cw * 0.75f, h - colH - h * 0.02f), Size(cw * 1.5f, h * 0.025f))
                else drawPath(Path().apply {
                    moveTo(x - cw / 2f, h - colH); lineTo(x - cw * 0.1f, h - colH - h * 0.04f); lineTo(x + cw * 0.2f, h - colH - h * 0.01f); lineTo(x + cw / 2f, h - colH - h * 0.03f); lineTo(x + cw / 2f, h - colH); close()
                }, far)
            }
            drawRect(far, Offset(w * 0.08f, h * 0.53f), Size(w * 0.28f, h * 0.03f))
            drawArc(near, 180f, 180f, false, Offset(w * 0.45f, h * 0.55f), Size(w * 0.3f, h * 0.3f), style = Stroke(width = w * 0.04f))
        }
        4 -> { // barriera lontana
            for (i in 0 until 9) {
                val x = w * (i / 8f)
                val r = w * (0.05f + ((i * 13) % 5) * 0.012f)
                val col = if (i % 2 == 0) far else near
                drawCircle(col, r, Offset(x, h * 0.86f))
                drawCircle(col, r * 0.7f, Offset(x + r * 0.6f, h * 0.83f))
                for (b in -1..1) {
                    drawLine(col, Offset(x, h * 0.85f), Offset(x + b * r * 0.9f, h * 0.85f - r * 2f), strokeWidth = r * 0.25f, cap = StrokeCap.Round)
                }
            }
        }
        5 -> { // tramonto
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFE3A3).copy(alpha = 0.6f * (1f - night)), Color.Transparent), Offset(w * 0.5f, 0f), w * 0.7f),
                w * 0.7f, Offset(w * 0.5f, 0f),
            )
            for ((layer, col) in listOf(far, near).withIndex()) {
                val base = if (layer == 0) 0.62f else 0.72f
                drawPath(Path().apply {
                    moveTo(0f, h); lineTo(0f, h * base)
                    cubicTo(w * 0.3f, h * (base - 0.1f), w * 0.55f, h * (base + 0.06f), w, h * (base - 0.05f))
                    lineTo(w, h); close()
                }, col)
            }
        }
        6 -> { // abisso con luci
            for (g in glows) {
                val a = 0.3f + 0.7f * ((sin(time * 1.2f + g[2]) + 1f) / 2f)
                val p = Offset(g[0] * w, g[1] * h + sin(time * 0.3f + g[2]) * 6f)
                drawCircle(Color(0xFF7FFFE0).copy(alpha = 0.15f * a), g[3] * 5f, p)
                drawCircle(Color(0xFFB8FFF0).copy(alpha = 0.8f * a), g[3], p)
            }
        }
        7 -> { // grotta
            val dark = lerp(bottom, Color.Black, 0.55f)
            drawPath(Path().apply {
                moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h)
                lineTo(w * 0.92f, h)
                cubicTo(w * 0.95f, h * 0.5f, w * 0.82f, h * 0.12f, w * 0.5f, h * 0.1f)
                cubicTo(w * 0.18f, h * 0.12f, w * 0.05f, h * 0.5f, w * 0.08f, h)
                lineTo(0f, h); close()
            }, dark.copy(alpha = 0.85f))
            for (i in 0 until 6) {
                val x = w * (0.15f + i * 0.14f)
                drawPath(Path().apply {
                    moveTo(x - 8f, h * 0.1f); lineTo(x, h * (0.16f + (i % 3) * 0.03f)); lineTo(x + 8f, h * 0.1f); close()
                }, dark.copy(alpha = 0.85f))
            }
        }
    }
}

// ---------------------------------------------------------------- sabbia

fun DrawScope.drawSand(kind: TankKind, sand: SandStyle, night: Float, time: Float) {
    val w = size.width
    val h = size.height
    val st = if (sand.id != "auto") sand else when (kind) {
        TankKind.FRESH -> Catalog.sand("ghiaia")
        TankKind.SALT -> Catalog.sand("bianca")
        TankKind.MIXED -> Catalog.sand("dorata")
        TankKind.JELLY -> Catalog.sand("bianca")
    }
    val dark = Color(0xFF3E3A30)
    val s1 = lerp(Color(st.c1), dark, night * 0.75f)
    val s2 = lerp(Color(st.c2), dark, night * 0.75f)
    drawPath(Path().apply {
        moveTo(0f, h * 0.86f)
        cubicTo(w * 0.25f, h * 0.82f, w * 0.5f, h * 0.88f, w * 0.7f, h * 0.85f)
        cubicTo(w * 0.85f, h * 0.83f, w * 0.95f, h * 0.85f, w, h * 0.84f)
        lineTo(w, h); lineTo(0f, h); close()
    }, Brush.verticalGradient(listOf(lerp(s1, Color.White, 0.12f), s1), h * 0.83f, h * 0.92f))
    drawPath(Path().apply {
        moveTo(0f, h * 0.93f)
        cubicTo(w * 0.3f, h * 0.9f, w * 0.6f, h * 0.95f, w, h * 0.92f)
        lineTo(w, h); lineTo(0f, h); close()
    }, s2)
    val cols = st.grains.ifEmpty { listOf(st.c2) }
    for ((i, g) in grains.withIndex()) {
        val c = lerp(Color(cols[i % cols.size]), dark, night * 0.7f)
        val p = Offset(g[0] * w, g[1] * h)
        when (st.grain) {
            0 -> if (i % 2 == 0) drawCircle(c.copy(alpha = 0.55f), g[2] * 0.4f, p)
            1 -> {
                drawOval(c, p, Size(g[2] * 1.5f, g[2]))
                drawOval(Color.White.copy(alpha = 0.25f), Offset(p.x + g[2] * 0.2f, p.y + g[2] * 0.1f), Size(g[2] * 0.5f, g[2] * 0.3f))
            }
            2 -> if (i % 3 == 0) {
                val r = g[2] * 2.6f
                drawOval(Color.Black.copy(alpha = 0.15f), Offset(p.x, p.y + r * 0.35f), Size(r * 1.6f, r * 0.8f))
                drawOval(c, p, Size(r * 1.6f, r))
                drawOval(Color.White.copy(alpha = 0.22f), Offset(p.x + r * 0.3f, p.y + r * 0.12f), Size(r * 0.6f, r * 0.3f))
            }
            else -> if (i % 2 == 0) {
                val sw = sin(time * 1.1f + i) * 1.5f
                for (b in -1..1) {
                    drawLine(c, p, Offset(p.x + b * 3f + sw, p.y - 6f - g[2] * 1.5f), strokeWidth = 1.6f, cap = StrokeCap.Round)
                }
            }
        }
    }
}

/** Anteprima della sabbia: ingrandisce la parte bassa della vasca nel riquadro. */
fun DrawScope.drawSandPreview(kind: TankKind, sand: SandStyle) {
    val h = size.height
    withTransform({
        scale(4f, 4f, Offset.Zero)
        translate(0f, -h * 0.84f + h * 0.06f)
    }) {
        drawSand(kind, sand, 0f, 0f)
    }
}

// ---------------------------------------------------------------- sasso e corallo

private fun DrawScope.drawRock(cx: Float, by: Float, rw: Float, rh: Float, night: Float, seed: Int) {
    val nt = night * 0.7f
    drawOval(Color.Black.copy(alpha = 0.18f), Offset(cx - rw * 0.55f, by - rh * 0.12f), Size(rw * 1.1f, rh * 0.3f))
    val rock = Path().apply {
        moveTo(cx - rw * 0.5f, by)
        cubicTo(cx - rw * 0.58f, by - rh * 0.55f, cx - rw * 0.3f, by - rh * 1.02f, cx + rw * 0.02f, by - rh)
        cubicTo(cx + rw * 0.3f, by - rh * 0.98f, cx + rw * 0.56f, by - rh * 0.55f, cx + rw * 0.5f, by)
        close()
    }
    drawPath(
        rock,
        Brush.radialGradient(
            listOf(lerp(Color(0xFFB4C3CD), Color(0xFF4A5A64), nt), lerp(Color(0xFF7E93A1), Color(0xFF34444E), nt), lerp(Color(0xFF52646F), Color(0xFF1F2A31), nt)),
            Offset(cx - rw * 0.2f, by - rh * 0.8f), rw * 0.75f,
        ),
    )
    clipPath(rock) {
        // faccia in ombra
        drawPath(Path().apply {
            moveTo(cx + rw * 0.08f, by - rh * 1.1f); lineTo(cx + rw * 0.2f, by - rh * 0.5f); lineTo(cx + rw * 0.1f, by); lineTo(cx + rw * 0.7f, by); lineTo(cx + rw * 0.7f, by - rh * 1.1f); close()
        }, Color.Black.copy(alpha = 0.16f))
        val crack = lerp(Color(0xFF3E4C55), Color(0xFF151C21), nt)
        drawPath(Path().apply {
            moveTo(cx - rw * 0.25f, by - rh * 0.85f); lineTo(cx - rw * 0.18f, by - rh * 0.55f); lineTo(cx - rw * 0.27f, by - rh * 0.3f)
        }, crack, style = Stroke(width = 2f, cap = StrokeCap.Round))
        drawPath(Path().apply {
            moveTo(cx + rw * 0.28f, by - rh * 0.7f); lineTo(cx + rw * 0.35f, by - rh * 0.45f)
        }, crack, style = Stroke(width = 1.6f, cap = StrokeCap.Round))
        // licheni e muschio
        val r = Random(seed)
        for (i in 0 until 7) {
            val mx = cx + (r.nextFloat() - 0.5f) * rw * 0.7f
            val my = by - rh * (0.75f + r.nextFloat() * 0.3f)
            drawCircle(lerp(Color(0xFF6FBF6A), Color(0xFF233F25), nt).copy(alpha = 0.85f), rw * (0.025f + r.nextFloat() * 0.03f), Offset(mx, my))
        }
        for (i in 0 until 5) {
            drawCircle(lerp(Color(0xFFE8D27A), Color(0xFF4A4428), nt).copy(alpha = 0.6f), rw * 0.012f, Offset(cx + (r.nextFloat() - 0.5f) * rw * 0.8f, by - rh * r.nextFloat() * 0.8f))
        }
        drawOval(Color.White.copy(alpha = 0.18f * (1f - night)), Offset(cx - rw * 0.32f, by - rh * 0.95f), Size(rw * 0.3f, rh * 0.18f))
    }
    drawPath(rock, lerp(Color(0xFF41525C), Color(0xFF10171B), nt), style = Stroke(width = 1.5f))
}

private fun DrawScope.drawBranchCoral(cx: Float, by: Float, k: Float, night: Float, time: Float) {
    val nt = night * 0.7f
    val base = lerp(Color(0xFFE8614F), Color(0xFF6B2E36), nt)
    val tip = lerp(Color(0xFFFFB3A3), Color(0xFF8A4A58), nt)
    val edge = lerp(Color(0xFFB43E30), Color(0xFF3E1A20), nt)
    val segs = ArrayList<FloatArray>() // x1,y1,x2,y2,width,depthFrac
    val r = Random(21)
    fun branch(x: Float, y: Float, ang: Float, len: Float, wid: Float, depth: Int) {
        val a = ang * PI.toFloat() / 180f
        val ex = x + cos(a) * len
        val ey = y + sin(a) * len
        segs.add(floatArrayOf(x, y, ex, ey, wid, depth / 4f))
        if (depth == 0) return
        val n = if (depth >= 3) 2 else 1 + r.nextInt(2)
        val spread = 26f + r.nextFloat() * 10f
        if (n == 1) branch(ex, ey, ang + (r.nextFloat() - 0.5f) * 30f, len * 0.8f, wid * 0.75f, depth - 1)
        else {
            branch(ex, ey, ang - spread, len * 0.78f, wid * 0.72f, depth - 1)
            branch(ex, ey, ang + spread, len * 0.78f, wid * 0.72f, depth - 1)
        }
    }
    val sway = sin(time * 0.5f) * 2f
    branch(cx, by, -90f + sway, 4.5f * k, 3.2f * k, 4)
    for (sg in segs) drawLine(edge, Offset(sg[0], sg[1]), Offset(sg[2], sg[3]), strokeWidth = sg[4] + 2.2f, cap = StrokeCap.Round)
    for (sg in segs) {
        val col = lerp(tip, base, sg[5])
        drawLine(col, Offset(sg[0], sg[1]), Offset(sg[2], sg[3]), strokeWidth = sg[4], cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.22f), Offset(sg[0] - sg[4] * 0.2f, sg[1]), Offset(sg[2] - sg[4] * 0.2f, sg[3]), strokeWidth = sg[4] * 0.25f, cap = StrokeCap.Round)
    }
    for (sg in segs) {
        if (sg[5] == 0f) drawCircle(lerp(tip, Color.White, 0.35f), sg[4] * 0.55f, Offset(sg[2], sg[3]))
        val mx = (sg[0] + sg[2]) / 2f
        val my = (sg[1] + sg[3]) / 2f
        drawCircle(lerp(tip, Color.White, 0.5f).copy(alpha = 0.8f), sg[4] * 0.16f, Offset(mx + sg[4] * 0.2f, my))
    }
    drawOval(lerp(Color(0xFFC9AE8E), Color(0xFF4A4030), nt), Offset(cx - 3.5f * k, by - 1.2f * k), Size(7f * k, 2.4f * k))
}

// ---------------------------------------------------------------- vasca

fun DrawScope.drawTank(tank: Tank, time: Float, night: Float, food: List<FloatArray>, effects: Boolean = true, fx: TankFx? = null) {
    val w = size.width
    val h = size.height
    val kind = tank.def.kind
    val bg = Catalog.bg(tank.bg)
    drawBackground(kind, bg, night, time)

    if (effects) {
        val rayA = 0.07f * (1f - night)
        if (rayA > 0f) {
            for ((i, rx) in listOf(0.17f, 0.55f, 0.82f).withIndex()) {
                val sway = sin(time * 0.4f + i) * 8f
                val ray = Path().apply {
                    moveTo(rx * w + sway, 0f)
                    lineTo(rx * w + 0.12f * w + sway, 0f)
                    lineTo(rx * w + 0.05f * w, h * 0.8f)
                    lineTo(rx * w - 0.07f * w, h * 0.8f)
                    close()
                }
                drawPath(ray, Color.White.copy(alpha = rayA))
            }
            for (i in 0 until 5) {
                val y = h * 0.02f + i * h * 0.012f
                drawPath(Path().apply {
                    moveTo(0f, y)
                    var x = 0f
                    while (x < w) {
                        quadraticBezierTo(x + w * 0.05f, y + sin(time * 1.2f + x * 0.02f + i) * 4f, x + w * 0.1f, y); x += w * 0.1f
                    }
                }, Color.White.copy(alpha = 0.06f * (1f - night)), style = Stroke(2f))
            }
        }
    }

    val k = w / 100f
    val decor = tank.decor.mapNotNull { p -> p.def?.let { it to p } }

    val green1 = lerp(Color(0xFF3FA879), Color(0xFF1F5D49), night)
    val green2 = lerp(Color(0xFF2F8E64), Color(0xFF184B3B), night)
    val sway = sin(time) * 6f
    val groundY = h * 0.9f
    drawPlant(w * 0.11f, groundY, h * 0.3f, green1, sway)
    drawPlant(w * 0.17f, groundY, h * 0.22f, green2, -sway)

    for ((d, p) in decor.filter { it.first.back }) drawDecor(d, p.x * w, p.base * h, k, time, night)

    drawSand(kind, Catalog.sand(tank.sand), night, time)

    for ((d, p) in decor.filter { !it.first.back }.sortedBy { it.second.base }) drawDecor(d, p.x * w, p.base * h, k, time, night)

    if (tank.divider) drawDivider(w, h, night)

    // mangime
    for (p in food) {
        val c = Offset(p[0] * w, p[1] * h)
        drawCircle(Color(0xFFB07A2E), 4.5f, c)
        drawCircle(Color(0xFFE9B96E), 3.2f, Offset(c.x - 0.6f, c.y - 0.6f))
    }

    if (tank.aerator) drawAerator(w, h, time, night, effects)

    // prima chi sta sul fondo (anemoni, stelle, gamberetti…), poi i pesci che ci nuotano davanti
    for (f in tank.fish.sortedBy { if (it.species.kind == Kind.ANEMONE) 0 else if (it.species.isFish) 2 else 1 }) {
        // sul vetro laterale lumache e ricci stanno in verticale, con il piede contro la parete
        val (wlo, whi) = xRange(tank, f)
        val wall = onWall(f, wlo, whi)
        val rightWall = f.x > (wlo + whi) / 2f
        val len = fishLength(f, w)
        // le lumache sul fondo seguono la sabbia: il piede appoggia sulla superficie e il guscio si inclina in salita e discesa
        val onFloor = f.species.kind == Kind.SNAIL && !wall && f.y >= FLOOR_Y - 0.03f
        val cy = if (onFloor) sandTopY(f.x) * h - 8.5f * len / 52f else fishY(f, h)
        val tilt = if (onFloor) {
            val d = atan2((sandTopY(f.x + 0.01f) - sandTopY(f.x - 0.01f)) * h, 0.02f * w) * 180f / PI.toFloat()
            d.coerceIn(-22f, 22f) * (if (f.facing < 0f) -1f else 1f)
        } else 0f
        drawFish(
            f.species, fishX(f, w), cy, len,
            if (wall) (if (rightWall) 1f else -1f) else if (f.species.isFish) visualFacing(f) else f.facing,
            time + f.phase * 10f, night, f.sick, morph = f.morph, scared = f.scare,
            tailPh = f.tailPh, swim = f.swim, pitch = if (wall) -90f else if (onFloor) tilt else f.pitch,
        )
        if (!f.sick && f.favorite) {
            drawCircle(Color(0xFFF5B83D), 5f, Offset(fishX(f, w), fishY(f, h) - fishLength(f, w) * 0.5f))
        }
    }

    if (effects) {
        for (b in bubbles) {
            val y = h - ((time * b.speed + b.offset) % (h * 0.95f))
            val x = b.x * w + sin(time + b.offset) * 6f
            drawCircle(Color.White.copy(alpha = 0.6f), b.r, Offset(x, y), style = Stroke(width = 2f))
            drawCircle(Color.White.copy(alpha = 0.5f), b.r * 0.3f, Offset(x - b.r * 0.35f, y - b.r * 0.35f))
        }
    }

    // ---- acqua sporca: torbidità e particelle
    val p = tank.pollution
    val murk = ((p - 0.15f) / 0.85f).coerceIn(0f, 1f)
    if (murk > 0f) {
        drawRect(lerp(Color(0xFF7D8A3E), Color(0xFF2A2E16), night).copy(alpha = murk * 0.5f))
        val n = (murk * specks.size).toInt()
        for (i in 0 until n) {
            val s = specks[i]
            val x = (s[0] + sin(time * 0.3f * s[2] + s[3]) * 0.02f) * w
            val y = ((s[1] + time * 0.006f * s[2]) % 0.86f) * h
            drawCircle(Color(0xFF5E5428).copy(alpha = 0.55f), 1.5f + s[2] * 1.5f, Offset(x, y))
        }
    }

    // ---- vetro sporco: pulito a mano con la spugna
    if (fx != null && fx.cleaning) {
        drawGlassDirtCells(fx.glassBefore, fx.grid)
        if (fx.spongeX >= 0f) drawSponge(fx.spongeX, fx.spongeY, w)
    } else {
        drawGlassDirt(tank.glass)
    }
    if (fx != null) {
        val sp = fx.now - fx.sparkleStart
        if (sp in 0f..1.4f) {
            val r = Random(4)
            for (i in 0 until 14) {
                val a = (1f - sp / 1.4f) * (0.6f + 0.4f * sin(sp * 12f + i))
                drawSparkle(Offset(r.nextFloat() * w, r.nextFloat() * h * 0.85f), 6f + r.nextFloat() * 10f, Color.White.copy(alpha = a.coerceIn(0f, 1f)))
            }
        }
    }

    // ---- cerchi dei colpi sul vetro
    if (fx != null) {
        for (r in fx.ripples) {
            val a = (1f - r[2] / 0.9f).coerceIn(0f, 1f)
            drawCircle(Color.White.copy(alpha = a * 0.7f), 12f + r[2] * 170f, Offset(r[0], r[1]), style = Stroke(width = 3f))
            drawCircle(Color.White.copy(alpha = a * 0.4f), 6f + r[2] * 100f, Offset(r[0], r[1]), style = Stroke(width = 2f))
        }
    }

    if (night > 0f) drawRect(Color(0xFF02101A).copy(alpha = night * 0.22f))
}

/** Pompa con pietra porosa: una colonna di bollicine. */
private fun DrawScope.drawAerator(w: Float, h: Float, time: Float, night: Float, effects: Boolean) {
    val x = w * 0.93f
    val by = h * 0.885f
    val tube = lerp(Color(0xFFCFE3E8), Color(0xFF3A4C57), night * 0.6f).copy(alpha = 0.8f)
    drawLine(tube, Offset(w * 0.985f, 0f), Offset(w * 0.985f, by - h * 0.02f), strokeWidth = 3f)
    drawLine(tube, Offset(w * 0.985f, by - h * 0.02f), Offset(x, by - h * 0.005f), strokeWidth = 3f)
    drawRoundRect(lerp(Color(0xFF8FA0A8), Color(0xFF2E3B42), night * 0.6f), Offset(x - w * 0.025f, by - h * 0.01f), Size(w * 0.05f, h * 0.022f), CornerRadius(6f))
    if (!effects) return
    for (i in 0 until 22) {
        val sp = 0.55f + (i * 37 % 10) / 20f
        val y = by - ((time * h * 0.22f * sp + i * h * 0.047f) % (by - h * 0.03f))
        val xx = x + sin(time * 3f + i * 1.7f) * w * 0.008f * (1f - y / by)
        val r = 1.5f + (i % 4) * 0.9f
        drawCircle(Color.White.copy(alpha = 0.55f), r, Offset(xx, y), style = Stroke(1.2f))
    }
}

private fun DrawScope.drawDivider(w: Float, h: Float, night: Float) {
    val x = w * 0.5f
    val top = h * 0.04f
    val bottom = h * 0.93f
    val pw = w * 0.022f
    drawRect(Color.White.copy(alpha = 0.16f * (1f - night * 0.5f)), Offset(x - pw / 2f, top), Size(pw, bottom - top))
    // forellini per far passare l'acqua
    var y = top + 12f
    var row = 0
    while (y < bottom - 8f) {
        drawCircle(Color.White.copy(alpha = 0.22f), 1.6f, Offset(x + if (row % 2 == 0) -pw * 0.2f else pw * 0.2f, y))
        y += 14f; row++
    }
    val frame = lerp(Color(0xFFDDE7EB), Color(0xFF4A5A62), night * 0.6f)
    drawLine(frame, Offset(x - pw / 2f, top), Offset(x - pw / 2f, bottom), strokeWidth = 2.5f)
    drawLine(frame, Offset(x + pw / 2f, top), Offset(x + pw / 2f, bottom), strokeWidth = 2.5f)
    drawRoundRect(frame, Offset(x - pw, top - 6f), Size(pw * 2f, 10f), CornerRadius(4f))
    drawRoundRect(frame, Offset(x - pw * 1.4f, bottom - 6f), Size(pw * 2.8f, 12f), CornerRadius(4f))
    drawLine(Color.White.copy(alpha = 0.45f), Offset(x - pw * 0.15f, top + 20f), Offset(x - pw * 0.15f, top + h * 0.25f), strokeWidth = 2f, cap = StrokeCap.Round)
}

private fun DrawScope.drawGlassDirt(g: Float) {
    if (g <= 0.03f) return
    val w = size.width
    val h = size.height
    // curva: anche poco sporco si vede subito
    val v = kotlin.math.sqrt(g)
    // patina verde: più forte vicino al fondo e ai bordi
    val film = (v * 0.55f).coerceIn(0f, 0.55f)
    drawRect(Brush.verticalGradient(listOf(Color(0xFF7FA854).copy(alpha = film * 0.6f), Color(0xFF557F35).copy(alpha = film)), 0f, h))
    drawRect(Brush.horizontalGradient(listOf(Color(0xFF4F7A30).copy(alpha = film * 0.7f), Color.Transparent, Color.Transparent, Color(0xFF4F7A30).copy(alpha = film * 0.7f)), 0f, w))
    // aloni e righe di calcare
    if (v > 0.4f) {
        val a = ((v - 0.4f) * 1.4f).coerceIn(0f, 0.7f)
        for (i in 0 until 6) {
            val x = w * (0.1f + i * 0.16f)
            drawLine(Color.White.copy(alpha = a * 0.35f), Offset(x, h * 0.05f), Offset(x - w * 0.05f, h * (0.3f + (i % 3) * 0.12f)), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
        }
    }
    for (a in algae) {
        val amt = ((v - a[3] * 0.6f) * 2.2f).coerceIn(0f, 1f)
        if (amt <= 0f) continue
        val r = w * 0.045f * a[2] * (0.5f + amt * 0.5f)
        drawCircle(Color(0xFF3F7A2A).copy(alpha = 0.7f * amt), r, Offset(a[0] * w, a[1] * h))
        drawCircle(Color(0xFF6FAE52).copy(alpha = 0.55f * amt), r * 0.6f, Offset(a[0] * w + r * 0.3f, a[1] * h - r * 0.2f))
        drawCircle(Color(0xFF2E5C1E).copy(alpha = 0.6f * amt), r * 0.25f, Offset(a[0] * w - r * 0.35f, a[1] * h + r * 0.25f))
    }
}

private fun DrawScope.drawGlassDirtCells(g: Float, grid: BooleanArray) {
    val w = size.width
    val h = size.height
    val cw = w / GRID_COLS
    val ch = h / GRID_ROWS
    // stessa intensità del vetro sporco normale: pulendo lo sporco non deve aumentare
    val v = kotlin.math.sqrt(g)
    val tintC = Color(0xFF557F35).copy(alpha = (v * 0.55f).coerceIn(0f, 0.55f) * 0.8f)
    for (row in 0 until GRID_ROWS) for (col in 0 until GRID_COLS) {
        if (!grid[row * GRID_COLS + col]) drawRect(tintC, Offset(col * cw, row * ch), Size(cw + 1f, ch + 1f))
    }
    for (a in algae) {
        val col = (a[0] * GRID_COLS).toInt().coerceIn(0, GRID_COLS - 1)
        val row = (a[1] * GRID_ROWS).toInt().coerceIn(0, GRID_ROWS - 1)
        if (grid[row * GRID_COLS + col]) continue
        val amt = ((v - a[3] * 0.6f) * 2.2f).coerceIn(0f, 1f)
        if (amt <= 0f) continue
        val r = w * 0.045f * a[2] * (0.5f + amt * 0.5f)
        drawCircle(Color(0xFF3F7A2A).copy(alpha = 0.7f * amt), r, Offset(a[0] * w, a[1] * h))
        drawCircle(Color(0xFF6FAE52).copy(alpha = 0.55f * amt), r * 0.6f, Offset(a[0] * w + r * 0.3f, a[1] * h - r * 0.2f))
    }
}

private fun DrawScope.drawSponge(x: Float, y: Float, w: Float) {
    val sw = w * 0.16f
    val sh = w * 0.1f
    drawRoundRect(Color.Black.copy(alpha = 0.15f), Offset(x - sw / 2f + 4f, y - sh / 2f + 6f), Size(sw, sh), CornerRadius(sh * 0.3f))
    drawRoundRect(Color(0xFFFFD45C), Offset(x - sw / 2f, y - sh / 2f), Size(sw, sh * 0.7f), CornerRadius(sh * 0.3f))
    drawRoundRect(Color(0xFF3FA879), Offset(x - sw / 2f, y - sh / 2f + sh * 0.6f), Size(sw, sh * 0.4f), CornerRadius(sh * 0.2f))
    val r = Random(2)
    for (i in 0 until 9) {
        drawCircle(Color(0xFFE0A92E), 1.5f + r.nextFloat() * 2.5f, Offset(x - sw * 0.42f + r.nextFloat() * sw * 0.84f, y - sh * 0.42f + r.nextFloat() * sh * 0.45f))
    }
}

private fun DrawScope.drawSparkle(c: Offset, r: Float, col: Color) {
    drawPath(Path().apply {
        moveTo(c.x, c.y - r)
        quadraticBezierTo(c.x, c.y, c.x + r, c.y)
        quadraticBezierTo(c.x, c.y, c.x, c.y + r)
        quadraticBezierTo(c.x, c.y, c.x - r, c.y)
        quadraticBezierTo(c.x, c.y, c.x, c.y - r)
        close()
    }, col)
}

// ---------------------------------------------------------------- movimento

/** Colpo sul vetro: i pesci vicini scappano via dal punto (coordinate dei pesci). */
private fun bez(t: Float, a: Float, b: Float, c: Float, d: Float): Float {
    val u = 1f - t
    return u * u * u * a + 3f * u * u * t * b + 3f * u * t * t * c + t * t * t * d
}

/** Altezza (0..1 della vasca) del bordo superiore della sabbia alla posizione orizzontale u (0..1), come la disegna [drawSand]. */
fun sandTopY(u: Float): Float {
    val x = u.coerceIn(0f, 1f)
    val c = if (x <= 0.7f) floatArrayOf(0f, 0.86f, 0.25f, 0.82f, 0.5f, 0.88f, 0.7f, 0.85f)
    else floatArrayOf(0.7f, 0.85f, 0.85f, 0.83f, 0.95f, 0.85f, 1f, 0.84f)
    var lo = 0f
    var hi = 1f
    repeat(18) {
        val t = (lo + hi) / 2f
        if (bez(t, c[0], c[2], c[4], c[6]) < x) lo = t else hi = t
    }
    val t = (lo + hi) / 2f
    return bez(t, c[1], c[3], c[5], c[7])
}

/** Vero se l'animale sta contro la parete laterale della vasca (o del separé), non sul fondo. */
internal fun onWall(f: Fish, lo: Float, hi: Float): Boolean =
    f.species.crawler && f.species.has(Trait.GLASS) && f.y < FLOOR_Y - 0.06f && (f.x <= lo + 0.03f || f.x >= hi - 0.03f)

internal fun xRange(tank: Tank, f: Fish): Pair<Float, Float> =
    if (!tank.divider) 0.04f to 0.96f else if (f.side == 0) 0.04f to 0.45f else 0.55f to 0.96f

fun knock(tank: Tank, ux: Float, uy: Float) {
    for (f in tank.fish) {
        val (lo, hi) = xRange(tank, f)
        val dx = f.x - ux
        val dy = f.y - uy
        var d = hypot(dx, dy)
        val (nx, ny) = if (d < 0.001f) {
            d = 0.001f; (Random.nextFloat() - 0.5f) to (Random.nextFloat() - 0.5f)
        } else dx / d to dy / d
        val power = (1f - d / 0.7f).coerceIn(0.15f, 1f)
        val sp = f.species
        f.scare = 0.6f + 1.2f * power
        f.cleanId = 0L
        when (sp.kind) {
            // si chiudono nel guscio o ritirano i tentacoli e restano fermi
            Kind.SNAIL, Kind.HERMIT, Kind.ANEMONE, Kind.STAR, Kind.URCHIN -> {
                f.tx = f.x; f.ty = f.y; f.vx = 0f; f.vy = 0f
                f.scare = 2f + 2f * power
                continue
            }
            // gamberetti e gamberi scattano all'indietro, senza girarsi
            Kind.SHRIMP, Kind.CRAYFISH, Kind.OCTOPUS, Kind.JELLY -> {
                f.tx = (f.x - f.facing * (if (sp.kind == Kind.CRAYFISH) 0.12f else 0.22f) * (0.5f + power)).coerceIn(lo, hi)
                f.ty = f.y
                f.pause = 0f
                continue
            }
            Kind.FISH -> {}
        }
        f.tx = (f.x + nx * 0.45f * power + (Random.nextFloat() - 0.5f) * 0.08f).coerceIn(lo, hi)
        f.ty = (f.y + ny * 0.35f * power).coerceIn(if (sp.bottom) 0.78f else 0.05f, 0.94f)
        f.pause = 0f
        f.mode = Mode.FLEE
        // i timidi si nascondono; i socievoli, calmati, vengono a vedere dov'è stato il colpo
        if (sp.temper == Temper.SHY) f.hideT = 8f
        else if (sp.temper == Temper.SOCIABLE && !sp.has(Trait.SCHOOL) && !sp.has(Trait.PREDATOR)) { f.curT = 9f; f.curX = ux; f.curY = uy }
        if (abs(nx) > 0.1f) f.facing = if (nx > 0f) 1f else -1f
    }
}

/** Dove sta l'anemone che ospita i pagliacci (coordinate dei pesci), se c'è. */
internal fun hostOf(tank: Tank, f: Fish): Pair<Float, Float>? {
    val live = tank.fish.firstOrNull { it.species.kind == Kind.ANEMONE && tank.sameSide(it, f) }
    if (live != null) return live.x to (live.y - 0.12f)
    val fake = tank.decor.filter { it.id == "anemone" && (!tank.divider || (it.x < 0.5f) == (f.side == 0)) }
        .minByOrNull { kotlin.math.abs(it.x - f.x) }
    if (fake != null) return fake.x to 0.9f
    return null
}

private fun crawlSpeed(k: Kind): Float = when (k) {
    Kind.SHRIMP -> 0.45f
    Kind.OCTOPUS -> 0.4f
    Kind.JELLY -> 0.1f
    Kind.CRAYFISH -> 0.3f
    Kind.HERMIT -> 0.22f
    Kind.SNAIL -> 0.07f
    Kind.STAR -> 0.06f
    Kind.URCHIN -> 0.05f
    Kind.ANEMONE -> 0f
    Kind.FISH -> 1f
}

/** Polpi e meduse: nuotano a getti. La spinta arriva a ondate (come l'ombrello che pulsa) e tra una spinta e l'altra si scivola. */
private fun swimSoft(f: Fish, dt: Float, night: Float, lo: Float, hi: Float, eating: Boolean) {
    val jelly = f.species.kind == Kind.JELLY
    f.clock += dt
    if (f.pause > 0f) f.pause -= dt
    var dx = f.tx - f.x
    var dy = f.ty - f.y
    var d = hypot(dx, dy)
    if (f.pause <= 0f && d < 0.05f && !eating) {
        f.pause = Random.nextFloat() * (if (jelly) 1.2f else 2.5f)
        val nx = lo + 0.05f + Random.nextFloat() * (hi - lo - 0.1f)
        var ny = if (jelly) 0.1f + Random.nextFloat() * 0.65f else 0.2f + Random.nextFloat() * 0.6f
        // il polpo ogni tanto scende a esplorare vicino al fondo, tra gli arredi
        if (!jelly && Random.nextFloat() < 0.3f) ny = 0.78f + Random.nextFloat() * 0.12f
        f.tx = nx.coerceIn(lo, hi)
        f.ty = ny.coerceIn(0.05f, 0.93f)
        dx = f.tx - f.x; dy = f.ty - f.y; d = hypot(dx, dy)
    }
    val rate = if (jelly) 0.45f else 0.38f
    val ph = f.clock * rate * 6.2832f + f.phase * 6.2832f
    val pulse = kotlin.math.max(0f, sin(ph))
    val thrust = pulse * pulse
    var base = if (jelly) 0.05f else 0.17f
    base *= if (jelly) 1f - 0.5f * night else 0.7f + 0.3f * night
    if (f.sick) base *= 0.5f
    if (eating) base *= 2f
    if (f.dash > 0f) base *= 2.5f
    if (f.scare > 0f) base *= 4f
    var tvx = 0f
    var tvy = 0f
    if (f.pause <= 0f && d > 0.0001f) {
        tvx = dx / d * base * thrust * 2.2f
        tvy = dy / d * base * thrust * 2.2f
    }
    if (jelly) tvy += 0.012f * (1f - thrust)
    val k = kotlin.math.min(1f, dt * 2.5f)
    f.vx += (tvx - f.vx) * k
    f.vy += (tvy - f.vy) * k
    f.x = (f.x + f.vx * dt).coerceIn(lo, hi)
    f.y = (f.y + f.vy * dt).coerceIn(0.05f, 0.95f)
    if (jelly) f.facing = 1f else if (abs(f.vx) > 0.01f) f.facing = if (f.vx > 0f) 1f else -1f
    val spd = hypot(f.vx, f.vy)
    val target = when {
        jelly -> (f.vx * 90f).coerceIn(-18f, 18f)
        spd > 0.01f -> (kotlin.math.atan2(f.vy, abs(f.vx) + 0.02f) * 57.3f * 0.7f).coerceIn(-40f, 40f)
        else -> 0f
    }
    f.pitch += (target - f.pitch) * kotlin.math.min(1f, dt * 3f)
}

fun updateFish(tank: Tank, dt: Float, night: Float, food: MutableList<FloatArray> = ArrayList()) {
    for (f in tank.fish) {
        val sp = f.species
        val (lo, hi) = xRange(tank, f)
        val maxY = if (sp.crawler) FLOOR_Y + 0.03f else 0.95f
        if (f.scare > 0f) f.scare -= dt
        if (f.dash > 0f) f.dash -= dt
        // chi sta fermo (anemone) o è chiuso nel guscio non si muove
        val retracted = f.scare > 0f && sp.kind in setOf(Kind.SNAIL, Kind.HERMIT, Kind.ANEMONE, Kind.STAR, Kind.URCHIN)
        if (sp.has(Trait.SESSILE) || retracted) {
            f.vx = 0f; f.vy = 0f
            continue
        }
        var eating = false
        val slow = sp.kind == Kind.SNAIL || sp.kind == Kind.STAR || sp.kind == Kind.URCHIN || sp.kind == Kind.JELLY
        if (food.isNotEmpty() && f.scare <= 0f && !slow) {
            var best: FloatArray? = null
            var bd = Float.MAX_VALUE
            for (p in food) {
                if (tank.divider && (p[0] < 0.5f) != (f.side == 0)) continue
                // chi cammina sul fondo aspetta che il mangime arrivi giù
                if (sp.crawler && p[1] < 0.8f) continue
                val d = hypot(p[0] - f.x, toFishY(p[1]) - f.y)
                if (d < bd) { bd = d; best = p }
            }
            if (best != null) {
                eating = true
                f.cleanId = 0L
                f.tx = best[0].coerceIn(lo, hi)
                f.ty = if (sp.crawler) FLOOR_Y else toFishY(best[1]).coerceIn(0.04f, 0.95f)
                f.pause = 0f
                val near = if (sp.crawler) abs(best[0] - f.x) < 0.035f else bd < 0.035f
                if (near) {
                    food.remove(best)
                    f.pause = 0.35f
                    eating = false
                }
            }
        }
        // pulitori: seguono il pesce che stanno pulendo, che intanto si ferma
        if (f.cleanId != 0L && !eating) {
            val other = tank.fish.firstOrNull { it.id == f.cleanId }
            f.cleanT += dt
            if (other == null || f.cleanT > 7f || !tank.sameSide(other, f)) {
                f.cleanId = 0L
            } else {
                f.tx = (other.x + other.facing * 0.03f).coerceIn(lo, hi)
                f.ty = other.y.coerceIn(0.04f, maxY)
                f.pause = 0f
                if (hypot(other.x - f.x, other.y - f.y) < 0.06f) {
                    other.pause = maxOf(other.pause, 0.6f)
                    other.vx = 0f; other.vy = 0f
                }
            }
        }
        if (sp.isFish) {
            swimFish(tank, f, dt, night, lo, hi, maxY, eating)
            continue
        }
        if (sp.swimmer) {
            swimSoft(f, dt, night, lo, hi, eating)
            continue
        }
        if (f.pause > 0f) {
            f.pause -= dt
            f.vx *= 0.9f
            f.vy *= 0.9f
        } else {
            val dx = f.tx - f.x
            val dy = f.ty - f.y
            val d = hypot(dx, dy)
            if (d < 0.03f && !eating && f.cleanId == 0L) {
                f.pause = Random.nextFloat() * when {
                    sp.shape == Shape.HORSE -> 5f
                    sp.has(Trait.GLASS) -> 7f
                    sp.kind == Kind.SHRIMP -> 1.6f
                    sp.crawler -> 4f
                    else -> 2.5f
                }
                val mates = tank.fish.filter { it.speciesId == f.speciesId && it.id != f.id && tank.sameSide(it, f) }
                val meanX = if (mates.isEmpty()) 0.5f else mates.map { it.x }.average().toFloat()
                val meanY = if (mates.isEmpty()) 0.4f else mates.map { it.y }.average().toFloat()
                var nx = lo + 0.04f + Random.nextFloat() * (hi - lo - 0.08f)
                if (sp.temper == Temper.SOCIABLE) nx = 0.5f * nx + 0.5f * meanX
                if (sp.has(Trait.SCHOOL) && mates.isNotEmpty()) nx = 0.25f * nx + 0.75f * meanX
                var ny = when {
                    sp.crawler -> FLOOR_Y + Random.nextFloat() * 0.02f
                    sp.bottom -> 0.82f + Random.nextFloat() * 0.12f
                    sp.temper == Temper.SHY -> 0.45f + Random.nextFloat() * 0.45f
                    else -> 0.08f + Random.nextFloat() * 0.8f
                }
                if (sp.has(Trait.SCHOOL) && mates.isNotEmpty()) ny = (meanY + (Random.nextFloat() - 0.5f) * 0.16f).coerceIn(0.06f, 0.9f)
                // Corydoras: ogni tanto uno scatto in superficie a prendere aria
                if (sp.has(Trait.AIR) && Random.nextFloat() < 0.07f) {
                    ny = 0.03f
                    f.dash = 3f
                    f.pause = 0f
                }
                // lumache, ricci e Ancistrus: a volte salgono sul vetro e ci restano attaccati
                if (sp.has(Trait.GLASS) && sp.crawler) {
                    // lumache e ricci arrivano al vetro camminando sul fondo, poi salgono e scendono lungo la parete
                    if (onWall(f, lo, hi)) {
                        nx = f.x
                        ny = if (Random.nextFloat() < 0.65f) 0.15f + Random.nextFloat() * 0.7f else FLOOR_Y
                    } else if (Random.nextFloat() < 0.3f) {
                        nx = if (f.x < (lo + hi) / 2f) lo + 0.012f else hi - 0.012f
                        ny = FLOOR_Y
                    }
                } else if (sp.has(Trait.GLASS) && Random.nextFloat() < 0.35f) ny = 0.15f + Random.nextFloat() * 0.75f
                // pagliacci: quasi sempre vicino alla loro anemone
                if (sp.has(Trait.CLOWN)) {
                    val host = hostOf(tank, f)
                    if (host != null && Random.nextFloat() < 0.75f) {
                        nx = host.first + (Random.nextFloat() - 0.5f) * 0.1f
                        ny = host.second + (Random.nextFloat() - 0.5f) * 0.08f
                    }
                }
                // pulitori: ogni tanto vanno a pulire un pesce
                if (sp.has(Trait.CLEANER) && Random.nextFloat() < 0.35f) {
                    val client = tank.fish.filter { it.species.isFish && !it.species.has(Trait.CLEANER) && tank.sameSide(it, f) }.randomOrNull()
                    if (client != null) { f.cleanId = client.id; f.cleanT = 0f }
                }
                f.tx = nx.coerceIn(lo, hi)
                f.ty = ny.coerceIn(0.03f, maxY)
            } else if (d > 0.0001f) {
                var speed = (0.05f + f.phase * 0.03f) * (1f - 0.65f * night)
                if (sp.shape == Shape.HORSE) speed *= 0.35f
                if (sp.bottom && sp.isFish) speed *= 0.7f
                if (sp.crawler) speed *= crawlSpeed(sp.kind)
                if (f.sick) speed *= 0.5f
                if (eating) speed *= 2.6f
                if (f.dash > 0f) speed *= 3f
                if (f.cleanId != 0L) speed *= 1.6f
                if (f.scare > 0f) speed *= 4.5f
                f.vx = dx / d * speed
                f.vy = dy / d * speed
            }
        }
        f.x = (f.x + f.vx * dt).coerceIn(lo, hi)
        f.y = (f.y + f.vy * dt).coerceIn(0.03f, maxY)
        // gamberetti e gamberi spaventati scappano all'indietro senza girarsi
        val backwards = f.scare > 0f && (sp.kind == Kind.SHRIMP || sp.kind == Kind.CRAYFISH)
        if (abs(f.vx) > 0.004f && !backwards) f.facing = if (f.vx > 0f) 1f else -1f
    }
}
