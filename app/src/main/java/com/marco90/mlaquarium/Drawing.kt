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
    if (sp.shape == Shape.HORSE) {
        drawSeahorse(sp, cx, cy, s, facing, time, { tint(recolor(it)) }, silhouette)
        return
    }
    val sw = sin(time * 6f + length) * 4f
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
            val pf = sin(time * 5f) * 2f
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
            if (sp.bottom) {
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
private val pebbles = Random(7).let { r -> List(70) { floatArrayOf(r.nextFloat(), 0.87f + r.nextFloat() * 0.12f, 1.5f + r.nextFloat() * 2.5f, r.nextFloat()) } }

fun fishY(f: Fish, h: Float): Float = h * 0.06f + f.y * h * 0.74f
fun fishX(f: Fish, w: Float): Float = f.x * w
fun fishLength(f: Fish, w: Float): Float {
    val grow = if (f.adult) 1f else 0.5f + 0.5f * (f.age / Catalog.ADULT_AGE)
    return 46f * f.species.sizeFactor * f.sizeGene * grow * (w / 360f).coerceIn(0.8f, 1.7f)
}

private fun DrawScope.drawPlant(x: Float, base: Float, hgt: Float, color: Color, sway: Float) {
    val p = Path().apply {
        moveTo(x, base)
        cubicTo(x - hgt * 0.25f + sway, base - hgt * 0.35f, x + hgt * 0.2f + sway, base - hgt * 0.65f, x + sway * 1.5f, base - hgt)
    }
    drawPath(p, color, style = Stroke(width = 8f, cap = StrokeCap.Round))
}

fun DrawScope.drawTank(tank: Tank, time: Float, night: Float, food: List<FloatArray>, effects: Boolean = true) {
    val w = size.width
    val h = size.height
    val kind = tank.def.kind
    val (dayWater, nightWater) = when (kind) {
        TankKind.FRESH -> Color(0xFF3A9A93) to Color(0xFF0F3A3A)
        TankKind.SALT -> Color(0xFF1E88C8) to Color(0xFF0B2E55)
        TankKind.MIXED -> Color(0xFF2B8FB0) to Color(0xFF0E3550)
    }
    val water = lerp(dayWater, nightWater, night)
    val band = lerp(lerp(dayWater, Color.White, 0.25f), lerp(nightWater, Color.White, 0.08f), night)
    drawRect(Brush.verticalGradient(listOf(band, water, lerp(water, Color.Black, 0.15f)), 0f, h))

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
            // riflessi sulla superficie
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
    val decor = tank.decor.mapNotNull { Catalog.decor(it) }

    // piante di fondo fisse
    val green1 = lerp(Color(0xFF3FA879), Color(0xFF1F5D49), night)
    val green2 = lerp(Color(0xFF2F8E64), Color(0xFF184B3B), night)
    val sway = sin(time) * 6f
    val groundY = h * 0.9f
    drawPlant(w * 0.11f, groundY, h * 0.3f, green1, sway)
    drawPlant(w * 0.17f, groundY, h * 0.22f, green2, -sway)

    // arredi di sfondo
    for (d in decor.filter { it.back }) drawDecor(d, d.x * w, d.base * h, k, time, night)

    // fondale
    val (s1, s2) = when (kind) {
        TankKind.FRESH -> Color(0xFFB59B76) to Color(0xFF9C8462)
        TankKind.SALT -> Color(0xFFF3E9CF) to Color(0xFFE6D8B5)
        TankKind.MIXED -> Color(0xFFE6D29B) to Color(0xFFD6BF86)
    }
    val sand1 = lerp(s1, Color(0xFF5C5848), night * 0.8f)
    val sand2 = lerp(s2, Color(0xFF4E4A3C), night * 0.8f)
    drawPath(Path().apply {
        moveTo(0f, h * 0.86f)
        cubicTo(w * 0.25f, h * 0.82f, w * 0.5f, h * 0.88f, w * 0.7f, h * 0.85f)
        cubicTo(w * 0.85f, h * 0.83f, w * 0.95f, h * 0.85f, w, h * 0.84f)
        lineTo(w, h); lineTo(0f, h); close()
    }, sand1)
    drawPath(Path().apply {
        moveTo(0f, h * 0.93f)
        cubicTo(w * 0.3f, h * 0.9f, w * 0.6f, h * 0.95f, w, h * 0.92f)
        lineTo(w, h); lineTo(0f, h); close()
    }, sand2)
    if (kind == TankKind.FRESH) {
        for (p in pebbles) {
            val c = lerp(lerp(Color(0xFF8A7458), Color(0xFFD2C1A0), p[3]), Color(0xFF3E3A30), night * 0.7f)
            drawOval(c, Offset(p[0] * w, p[1] * h), Size(p[2] * 1.4f, p[2]))
        }
    } else {
        for (p in pebbles.take(30)) {
            drawCircle(lerp(Color.White, sand1, 0.5f).copy(alpha = 0.6f), p[2] * 0.4f, Offset(p[0] * w, p[1] * h))
        }
    }

    // sassi e corallo di base
    drawOval(lerp(Color(0xFF7E93A1), Color(0xFF3A4C57), night * 0.7f), Offset(w * 0.22f, h * 0.87f), Size(w * 0.2f, h * 0.09f))
    drawOval(lerp(Color(0xFF92A6B3), Color(0xFF475A66), night * 0.7f), Offset(w * 0.3f, h * 0.85f), Size(w * 0.11f, h * 0.07f))
    if (kind != TankKind.FRESH) {
        val coral = lerp(Color(0xFFFF8A7A), Color(0xFF8A4A58), night * 0.7f)
        val cx = w * 0.6f
        val cb = h * 0.93f
        val stc = Stroke(width = 7f, cap = StrokeCap.Round)
        drawPath(Path().apply { moveTo(cx, cb); lineTo(cx, cb - h * 0.1f) }, coral, style = stc)
        drawPath(Path().apply { moveTo(cx, cb - h * 0.05f); lineTo(cx - w * 0.04f, cb - h * 0.09f) }, coral, style = stc)
        drawPath(Path().apply { moveTo(cx, cb - h * 0.07f); lineTo(cx + w * 0.04f, cb - h * 0.11f) }, coral, style = stc)
    } else {
        // legno di torbiera
        val wc = lerp(Color(0xFF6B4A2E), Color(0xFF2E2216), night * 0.7f)
        drawPath(Path().apply {
            moveTo(w * 0.52f, h * 0.9f); cubicTo(w * 0.56f, h * 0.84f, w * 0.6f, h * 0.8f, w * 0.66f, h * 0.76f)
        }, wc, style = Stroke(width = 9f, cap = StrokeCap.Round))
        drawPath(Path().apply {
            moveTo(w * 0.6f, h * 0.81f); cubicTo(w * 0.63f, h * 0.8f, w * 0.64f, h * 0.83f, w * 0.68f, h * 0.83f)
        }, wc, style = Stroke(width = 5f, cap = StrokeCap.Round))
    }

    // arredi in primo piano
    for (d in decor.filter { !it.back }.sortedBy { it.base }) drawDecor(d, d.x * w, d.base * h, k, time, night)

    // pesci
    for (f in tank.fish) {
        drawFish(
            f.species, fishX(f, w), fishY(f, h), fishLength(f, w), f.facing,
            time + f.phase * 10f, night, f.sick, morph = f.morph,
        )
        if (!f.sick && f.favorite) {
            drawCircle(Color(0xFFF5B83D), 5f, Offset(fishX(f, w), fishY(f, h) - fishLength(f, w) * 0.5f))
        }
    }

    // mangime
    for (p in food) drawCircle(Color(0xFFE9B96E), 4f, Offset(p[0] * w, p[1] * h))

    if (effects) {
        for (b in bubbles) {
            val y = h - ((time * b.speed + b.offset) % (h * 0.95f))
            val x = b.x * w + sin(time + b.offset) * 6f
            drawCircle(Color.White.copy(alpha = 0.6f), b.r, Offset(x, y), style = Stroke(width = 2f))
            drawCircle(Color.White.copy(alpha = 0.5f), b.r * 0.3f, Offset(x - b.r * 0.35f, y - b.r * 0.35f))
        }
    }

    if (tank.glass > 0.4f) {
        drawRect(Color(0xFF6B9E4A).copy(alpha = ((tank.glass - 0.4f) * 0.5f).coerceIn(0f, 0.3f)))
    }
    if (night > 0f) drawRect(Color(0xFF02101A).copy(alpha = night * 0.22f))
}

fun updateFish(tank: Tank, dt: Float, night: Float) {
    for (f in tank.fish) {
        val sp = f.species
        if (f.pause > 0f) {
            f.pause -= dt
            f.vx *= 0.9f
            f.vy *= 0.9f
        } else {
            val dx = f.tx - f.x
            val dy = f.ty - f.y
            val d = hypot(dx, dy)
            if (d < 0.03f) {
                f.pause = Random.nextFloat() * (if (sp.shape == Shape.HORSE) 5f else 2.5f)
                val mates = tank.fish.filter { it.speciesId == f.speciesId && it.id != f.id }
                val meanX = if (mates.isEmpty()) 0.5f else mates.map { it.x }.average().toFloat()
                var nx = 0.08f + Random.nextFloat() * 0.84f
                if (sp.temper == Temper.SOCIABLE) nx = 0.5f * nx + 0.5f * meanX
                f.tx = nx
                f.ty = when {
                    sp.bottom -> 0.82f + Random.nextFloat() * 0.12f
                    sp.temper == Temper.SHY -> 0.45f + Random.nextFloat() * 0.45f
                    else -> 0.08f + Random.nextFloat() * 0.8f
                }
            } else {
                var speed = (0.05f + f.phase * 0.03f) * (1f - 0.65f * night)
                if (sp.shape == Shape.HORSE) speed *= 0.35f
                if (sp.bottom) speed *= 0.7f
                if (f.sick) speed *= 0.5f
                f.vx = dx / d * speed
                f.vy = dy / d * speed
            }
        }
        f.x = (f.x + f.vx * dt).coerceIn(0.04f, 0.96f)
        f.y = (f.y + f.vy * dt).coerceIn(0.04f, 0.95f)
        if (abs(f.vx) > 0.004f) f.facing = if (f.vx > 0f) 1f else -1f
    }
}
