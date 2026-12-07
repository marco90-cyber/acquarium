package com.marco90.mlaquarium

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.hypot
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
) {
    val s = length / 52f
    val gray = Color(0xFF9AA8AE)
    val nightC = Color(0xFF0B2A3A)
    fun tint(c: Color): Color {
        if (silhouette) return Color(0xFFB9C7CC)
        var r = c
        if (sick) r = lerp(r, gray, 0.55f)
        if (night > 0f) r = lerp(r, nightC, night * 0.45f)
        return r
    }
    val sw = sin(time * 6f + length) * 4f
    withTransform({
        translate(cx - 26f * s * facing, cy)
        scale(facing * s, s, Offset.Zero)
    }) {
        val tail = Path().apply {
            moveTo(0f, 0f)
            lineTo(-20f, -13f + sw)
            cubicTo(-14f, -4f, -14f, 4f, -20f, 13f + sw)
            close()
        }
        drawPath(tail, tint(Color(sp.tail)))
        val body = Path().apply {
            moveTo(0f, 0f)
            cubicTo(9f, -19f, 38f, -19f, 52f, 0f)
            cubicTo(38f, 19f, 9f, 19f, 0f, 0f)
            close()
        }
        drawPath(body, tint(Color(sp.body)))
        if (!silhouette) {
            when (sp.stripe) {
                1 -> {
                    val w = tint(Color.White)
                    drawPath(Path().apply {
                        moveTo(20f, -13f); cubicTo(25f, -5f, 25f, 5f, 20f, 13f)
                        lineTo(26f, 13f); cubicTo(31f, 5f, 31f, -5f, 26f, -13f); close()
                    }, w)
                    drawPath(Path().apply {
                        moveTo(40f, -9f); cubicTo(43f, -3f, 43f, 3f, 40f, 9f)
                        lineTo(44f, 8f); cubicTo(46f, 3f, 46f, -3f, 44f, -8f); close()
                    }, w)
                }
                2 -> drawPath(
                    Path().apply {
                        moveTo(14f, -3f); cubicTo(22f, -8f, 36f, -8f, 44f, -1f)
                    },
                    tint(Color(0xFF17323D)),
                    style = Stroke(width = 2.5f, cap = StrokeCap.Round),
                )
                3 -> drawPath(Path().apply {
                    moveTo(22f, -15f); cubicTo(27f, -5f, 27f, 5f, 22f, 15f)
                    lineTo(28f, 15f); cubicTo(33f, 5f, 33f, -5f, 28f, -15f); close()
                }, tint(Color(0xFF17323D)).copy(alpha = 0.7f))
            }
            drawCircle(tint(Color.White), 3.2f, Offset(43f, -3f))
            drawCircle(tint(Color(0xFF17323D)), 1.5f, Offset(44f, -3f))
        }
    }
}

private fun DrawScope.drawPlant(x: Float, base: Float, hgt: Float, color: Color, sway: Float) {
    val p = Path().apply {
        moveTo(x, base)
        cubicTo(x - hgt * 0.25f + sway, base - hgt * 0.35f, x + hgt * 0.2f + sway, base - hgt * 0.65f, x + sway * 1.5f, base - hgt)
    }
    drawPath(p, color, style = Stroke(width = 8f, cap = StrokeCap.Round))
}

class Bubble(val x: Float, val speed: Float, val offset: Float, val r: Float)

private val bubbles = List(7) { Bubble(Random.nextFloat(), 24f + Random.nextFloat() * 30f, Random.nextFloat() * 400f, 2.5f + Random.nextFloat() * 4f) }

fun fishY(f: Fish, h: Float): Float = h * 0.06f + f.y * h * 0.74f
fun fishX(f: Fish, w: Float): Float = f.x * w
fun fishLength(f: Fish, w: Float): Float {
    val grow = if (f.adult) 1f else 0.5f + 0.5f * (f.age / Catalog.ADULT_AGE)
    return 46f * f.species.sizeFactor * grow * (w / 360f).coerceIn(0.8f, 1.7f)
}

fun DrawScope.drawTank(game: Game, time: Float, night: Float, food: List<FloatArray>) {
    val w = size.width
    val h = size.height
    val water = lerp(Color(0xFF2B8FB0), Color(0xFF0E3550), night)
    val band = lerp(Color(0xFF54B7CF), Color(0xFF1B5A7A), night)
    drawRect(water)
    drawRect(band.copy(alpha = 0.5f), Offset.Zero, Size(w, h * 0.2f))

    // raggi di luce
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
    }

    // piante di fondo
    val green1 = lerp(Color(0xFF3FA879), Color(0xFF1F5D49), night)
    val green2 = lerp(Color(0xFF2F8E64), Color(0xFF184B3B), night)
    val sway = sin(time) * 6f
    val groundY = h * 0.9f
    drawPlant(w * 0.11f, groundY, h * 0.3f, green1, sway)
    drawPlant(w * 0.17f, groundY, h * 0.22f, green2, -sway)
    if ("pianta" in game.decor) {
        drawPlant(w * 0.84f, groundY, h * 0.34f, green1, -sway)
        drawPlant(w * 0.9f, groundY, h * 0.25f, green2, sway)
        drawPlant(w * 0.47f, groundY, h * 0.2f, green1, sway)
    }

    // sabbia
    val sand1 = lerp(Color(0xFFE6D29B), Color(0xFF6E6A58), night * 0.8f)
    val sand2 = lerp(Color(0xFFD6BF86), Color(0xFF5C5848), night * 0.8f)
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

    // sassi e corallo
    drawOval(lerp(Color(0xFF7E93A1), Color(0xFF3A4C57), night * 0.7f), Offset(w * 0.22f, h * 0.87f), Size(w * 0.2f, h * 0.09f))
    drawOval(lerp(Color(0xFF92A6B3), Color(0xFF475A66), night * 0.7f), Offset(w * 0.3f, h * 0.85f), Size(w * 0.11f, h * 0.07f))
    val coral = lerp(Color(0xFFFF8A7A), Color(0xFF8A4A58), night * 0.7f)
    val cx = w * 0.6f
    val cb = h * 0.93f
    val st = Stroke(width = 7f, cap = StrokeCap.Round)
    drawPath(Path().apply { moveTo(cx, cb); lineTo(cx, cb - h * 0.1f) }, coral, style = st)
    drawPath(Path().apply { moveTo(cx, cb - h * 0.05f); lineTo(cx - w * 0.04f, cb - h * 0.09f) }, coral, style = st)
    drawPath(Path().apply { moveTo(cx, cb - h * 0.07f); lineTo(cx + w * 0.04f, cb - h * 0.11f) }, coral, style = st)

    // decorazioni
    if ("tronco" in game.decor) {
        val tc = lerp(Color(0xFFA8764B), Color(0xFF4F3A28), night * 0.7f)
        drawRoundRect(tc, Offset(w * 0.64f, h * 0.88f), Size(w * 0.24f, h * 0.07f), CornerRadius(h * 0.035f))
        drawOval(lerp(Color(0xFFC99869), Color(0xFF6A5139), night * 0.7f), Offset(w * 0.84f, h * 0.88f), Size(w * 0.05f, h * 0.07f))
    }
    if ("conchiglia" in game.decor) {
        val sc = lerp(Color(0xFFF2A7A0), Color(0xFF8A5560), night * 0.7f)
        drawPath(Path().apply {
            moveTo(w * 0.42f, h * 0.95f)
            cubicTo(w * 0.36f, h * 0.95f, w * 0.34f, h * 0.89f, w * 0.42f, h * 0.86f)
            cubicTo(w * 0.5f, h * 0.89f, w * 0.48f, h * 0.95f, w * 0.42f, h * 0.95f)
            close()
        }, sc)
    }
    if ("castello" in game.decor) {
        val c1 = lerp(Color(0xFFB9A6D9), Color(0xFF50446A), night * 0.7f)
        val c2 = lerp(Color(0xFF9C86C9), Color(0xFF3F3558), night * 0.7f)
        val bx = w * 0.05f
        val by = h * 0.96f
        drawRect(c1, Offset(bx + w * 0.04f, by - h * 0.12f), Size(w * 0.16f, h * 0.12f))
        drawRect(c2, Offset(bx, by - h * 0.18f), Size(w * 0.07f, h * 0.18f))
        drawRect(c2, Offset(bx + w * 0.17f, by - h * 0.18f), Size(w * 0.07f, h * 0.18f))
        drawRoundRect(lerp(Color(0xFF5E4A8C), Color(0xFF2A2240), night * 0.7f), Offset(bx + w * 0.09f, by - h * 0.07f), Size(w * 0.06f, h * 0.07f), CornerRadius(w * 0.03f))
    }

    // pesci
    for (f in game.fish) {
        val dim = if (f.sick) 1f else 0f
        drawFish(
            f.species, fishX(f, w), fishY(f, h), fishLength(f, w), f.facing,
            time + f.phase * 10f, night, f.sick,
        )
        if (dim == 0f && f.favorite) {
            drawCircle(Color(0xFFF5B83D), 5f, Offset(fishX(f, w), fishY(f, h) - fishLength(f, w) * 0.45f))
        }
    }

    // mangime
    for (p in food) drawCircle(Color(0xFFE9B96E), 4f, Offset(p[0] * w, p[1] * h))

    // bolle
    for (b in bubbles) {
        val y = h - ((time * b.speed + b.offset) % (h * 0.95f))
        val x = b.x * w + sin(time + b.offset) * 6f
        drawCircle(Color.White.copy(alpha = 0.6f), b.r, Offset(x, y), style = Stroke(width = 2f))
    }

    // vetro sporco e notte
    if (game.glass > 0.4f) {
        drawRect(Color(0xFF6B9E4A).copy(alpha = ((game.glass - 0.4f) * 0.5f).coerceIn(0f, 0.3f)))
    }
    if (night > 0f) drawRect(Color(0xFF02101A).copy(alpha = night * 0.22f))
}

fun updateFish(game: Game, dt: Float, night: Float) {
    for (f in game.fish) {
        if (f.pause > 0f) {
            f.pause -= dt
            f.vx *= 0.9f
            f.vy *= 0.9f
        } else {
            val dx = f.tx - f.x
            val dy = f.ty - f.y
            val d = hypot(dx, dy)
            if (d < 0.03f) {
                f.pause = Random.nextFloat() * 2.5f
                val mates = game.fish.filter { it.speciesId == f.speciesId && it.id != f.id }
                val meanX = if (mates.isEmpty()) 0.5f else mates.map { it.x }.average().toFloat()
                var nx = 0.08f + Random.nextFloat() * 0.84f
                if (f.species.temper == Temper.SOCIABLE) nx = 0.5f * nx + 0.5f * meanX
                f.tx = nx
                f.ty = if (f.species.temper == Temper.SHY) 0.45f + Random.nextFloat() * 0.45f else 0.08f + Random.nextFloat() * 0.8f
            } else {
                var speed = (0.05f + f.phase * 0.03f) * (1f - 0.65f * night)
                if (f.sick) speed *= 0.5f
                f.vx = dx / d * speed
                f.vy = dy / d * speed
            }
        }
        f.x = (f.x + f.vx * dt).coerceIn(0.04f, 0.96f)
        f.y = (f.y + f.vy * dt).coerceIn(0.04f, 0.95f)
        if (kotlin.math.abs(f.vx) > 0.004f) f.facing = if (f.vx > 0f) 1f else -1f
    }
}

@Suppress("unused")
private val twoPi = (2 * PI).toFloat()
