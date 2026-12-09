package com.marco90.mlaquarium

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectTapGestures
import kotlin.math.abs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

@Composable
fun TankScreen(
    vm: GameViewModel,
    onFish: (Long) -> Unit,
    onShop: () -> Unit,
    onMissions: () -> Unit,
    onSettings: () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    val food = remember { ArrayList<FloatArray>() }
    var frame by remember { mutableLongStateOf(0L) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var unlockAsk by remember { mutableStateOf<Int?>(null) }
    val fx = remember { TankFx() }
    val knocks = remember { ArrayList<Float>() }
    var calmUntil by remember { mutableFloatStateOf(0f) }
    var cleaning by remember { mutableStateOf(false) }
    var cleaned by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(g.current) { cleaning = false; fx.cleaning = false }
    val haptic = LocalHapticFeedback.current
    fun buzz() {
        if (vm.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    val tank = g.tank
    fun finishCleaning() {
        cleaning = false
        fx.cleaning = false
        fx.sparkleStart = fx.now
        buzz()
        vm.act { clean() }
    }
    LaunchedEffect(g.current) { food.clear() }

    LaunchedEffect(vm) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    fx.now += dt
                    val iter = food.iterator()
                    while (iter.hasNext()) {
                        val p = iter.next()
                        if (p[1] < 0.865f) p[1] += dt * 0.07f
                        p[0] += kotlin.math.sin(fx.now * 2f + p[2] * 3f) * dt * 0.004f
                        p[2] += dt
                        if (p[2] > 25f) iter.remove()
                    }
                    updateFish(vm.game.tank, dt, vm.night(), food)
                    fx.ripples.removeAll { r -> r[2] += dt; r[2] > 0.9f }
                }
                last = now
                frame = now
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(tank.def.name, color = C.ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text("${tank.def.kind.label} · ${tank.def.liters} L", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(onClick = onMissions) {
                        Icon(Icons.Default.Check, contentDescription = "Missioni", tint = C.chipFg)
                    }
                    if (g.claimable() > 0) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(C.red),
                        )
                    }
                }
                CoinPill(g.coins)
                IconButton(onClick = onSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Impostazioni", tint = C.ink)
                }
            }
        }

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (t in g.tanks) {
                val sel = t.def.index == g.current
                Column(
                    Modifier
                        .width(128.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) C.chipBg else Color.White)
                        .clickable {
                            if (t.unlocked) vm.act { select(t.def.index) } else unlockAsk = t.def.index
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!t.unlocked) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = C.sub, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(t.def.name, color = if (sel) C.chipFg else C.ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                    Text(
                        if (t.unlocked) "${t.def.kind.short} · ${t.fish.size} pesci" else money(t.def.price) + " monete",
                        color = C.sub, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(28.dp))
                .onSizeChanged { boxSize = it }
                .pointerInput(cleaning) {
                    // tenendo premuto su un arredo lo si trascina in un'altra posizione
                    if (cleaning) return@pointerInput
                    var grabbed: Placed? = null
                    detectDragGesturesAfterLongPress(
                        onDragStart = { off ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val k = w / 100f
                            grabbed = vm.game.tank.decor.filter { p ->
                                val d = p.def ?: return@filter false
                                val hw = d.w * k / 2f + 16f
                                val top = p.base * h - d.h * k - 16f
                                abs(off.x - p.x * w) < hw && off.y > top && off.y < p.base * h + 16f
                            }.minByOrNull { p -> abs(off.x - p.x * w) }
                            if (grabbed != null) buzz()
                        },
                        onDragEnd = { grabbed = null; vm.save() },
                        onDragCancel = { grabbed = null },
                    ) { change, amount ->
                        val p = grabbed ?: return@detectDragGesturesAfterLongPress
                        change.consume()
                        p.x = (p.x + amount.x / size.width).coerceIn(0.04f, 0.96f)
                        p.base = (p.base + amount.y / size.height).coerceIn(0.72f, 1f)
                    }
                }
                .pointerInput(cleaning) {
                    if (cleaning) {
                        detectDragGestures(
                            onDragStart = { off ->
                                cleaned = fx.scrub(off.x, off.y, size.width.toFloat(), size.height.toFloat())
                            },
                            onDragEnd = { fx.spongeX = -1f },
                            onDragCancel = { fx.spongeX = -1f },
                        ) { change, _ ->
                            change.consume()
                            cleaned = fx.scrub(change.position.x, change.position.y, size.width.toFloat(), size.height.toFloat())
                            if (cleaned >= 0.9f) finishCleaning()
                        }
                        return@pointerInput
                    }
                    detectTapGestures { off ->
                        val w = boxSize.width.toFloat()
                        val h = boxSize.height.toFloat()
                        val best = vm.game.tank.fish.minByOrNull { f ->
                            val dx = off.x - fishX(f, w)
                            val dy = off.y - fishY(f, h)
                            dx * dx + dy * dy
                        }
                        if (best != null) {
                            val dx = off.x - fishX(best, w)
                            val dy = off.y - fishY(best, h)
                            val r = fishLength(best, w) * 0.8f + 24f
                            if (dx * dx + dy * dy < r * r) {
                                buzz()
                                onFish(best.id)
                                return@detectTapGestures
                            }
                        }
                        // colpo sul vetro: massimo 3 di fila, poi i pesci devono calmarsi
                        val t = fx.now
                        if (t >= calmUntil && w > 0f && h > 0f) {
                            knocks.removeAll { t - it > 6f }
                            knocks.add(t)
                            fx.ripples.add(floatArrayOf(off.x, off.y, 0f))
                            knock(vm.game.tank, off.x / w, toFishY(off.y / h))
                            buzz()
                            if (knocks.size >= 3) {
                                calmUntil = t + 20f
                                knocks.clear()
                            }
                        }
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val t = frame / 1_000_000_000f
                drawTank(vm.game.tank, t, vm.night(), food, vm.effects, fx)
            }
            if (vm.thermo != 2 && !cleaning) {
                Thermometer(vm, tank, boxSize, { buzz() })
            }
            if (cleaning) {
                Row(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Passa la spugna sul vetro · ${(cleaned * 100 / 0.9f).toInt().coerceAtMost(100)}%",
                        color = C.chipFg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                    )
                    TextButton(onClick = { cleaning = false; fx.cleaning = false }) { Text("Annulla") }
                }
            }
            if (!cleaning && tank.inConflict()) {
                Text(
                    "⚠ Alcuni pesci non vanno d'accordo · tocca un pesce",
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (g.sickCount() > 0) 52.dp else 10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFFFF1E6).copy(alpha = 0.94f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    color = C.sellFg, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                )
            }
            val sick = g.sickCount()
            if (sick > 0 && !cleaning) {
                Row(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                        .clickable(enabled = g.coins >= g.cureAllCost()) { buzz(); vm.act { cureAll() } }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (sick == 1) "1 pesce malato · " else "$sick pesci malati · ",
                        color = C.sellFg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                    )
                    Text("Cura tutti ${money(g.cureAllCost())}", color = C.chipFg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            val calm = (calmUntil - fx.now).toInt()
            if (calm > 0) {
                Text(
                    "I pesci si stanno calmando · $calm s",
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                )
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val q = g.quality()
            val (qText, qColor) = when {
                q >= 0.8f -> "Ottima" to C.greenFg
                q >= 0.6f -> "Buona" to C.greenFg
                q >= 0.4f -> "Così così" to C.coinFg
                else -> "Sporca" to C.sellFg
            }
            InfoChip("Acqua", qText, qColor)
            val gl = tank.glass
            InfoChip(
                "Vetro",
                when { gl < 0.12f -> "Pulito"; gl < 0.35f -> "Opaco"; else -> "Sporco" },
                when { gl < 0.12f -> C.greenFg; gl < 0.35f -> C.ink; else -> C.sellFg },
            )
            InfoChip("Abitanti", "${g.fish.size} su ${tank.def.capacity}", C.ink)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton("Mangime", C.coinBg, {
                repeat(maxOf(8, g.fish.size * 2).coerceAtMost(30)) {
                    food.add(floatArrayOf(0.15f + Random.nextFloat() * 0.7f, 0.02f + Random.nextFloat() * 0.06f, Random.nextFloat() * 2f - 2f))
                }
                buzz()
                vm.act { feed() }
            }) { FoodIcon() }
            ActionButton(
                when { cleaning -> "Strofina!"; tank.glass >= 0.35f -> "Pulisci!"; else -> "Pulisci" },
                if (tank.glass >= 0.35f && !cleaning) Color(0xFFFFE08A) else C.chipBg, {
                buzz()
                if (cleaning) {
                    cleaning = false
                    fx.cleaning = false
                } else if (g.tank.glass < 0.05f) {
                    vm.act { events.add("Il vetro è già pulito") }
                } else {
                    fx.startCleaning(g.tank.glass)
                    cleaned = 0f
                    cleaning = true
                }
            }) { SparkleIcon() }
            ActionButton("Negozio", C.sellBg, onShop) { BagIcon() }
        }
    }

    unlockAsk?.let { i ->
        val t = g.tanks[i]
        AlertDialog(
            onDismissRequest = { unlockAsk = null },
            title = { Text("Sbloccare ${t.def.name}?") },
            text = {
                Text(
                    "Nuova vasca ${t.def.kind.label.lowercase()} da ${t.def.liters} L, fino a ${t.def.capacity} pesci. " +
                        "Costa ${money(t.def.price)} monete (ne hai ${money(g.coins)}).",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { unlockAsk = null; vm.act { unlockTank(i) } },
                    enabled = g.coins >= t.def.price,
                ) { Text("Sblocca") }
            },
            dismissButton = { TextButton(onClick = { unlockAsk = null }) { Text("Annulla") } },
        )
    }
}

/** Termometro attaccato al vetro: digitale o analogico, si cambia toccandolo. */
@Composable
private fun Thermometer(vm: GameViewModel, tank: Tank, box: IntSize, buzz: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val ok = tank.fish.all { tank.temp >= it.species.bio.tMin - 0.05f && tank.temp <= it.species.bio.tMax + 0.05f }
    var own by remember { mutableStateOf(IntSize.Zero) }
    var dragging by remember { mutableStateOf(false) }
    // posizione in pixel mentre lo trascini, poi salvata in frazioni della vasca
    var px by remember { mutableFloatStateOf(-1f) }
    var py by remember { mutableFloatStateOf(-1f) }
    val pad = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.toPx() }
    val freeW = (box.width - own.width - pad * 2f).coerceAtLeast(0f)
    val freeH = (box.height - own.height - pad * 2f).coerceAtLeast(0f)
    val x = if (dragging && px >= 0f) px else pad + vm.thermoX * freeW
    val y = if (dragging && py >= 0f) py else pad + vm.thermoY * freeH
    val clickMod = Modifier
        .offset { androidx.compose.ui.unit.IntOffset(x.toInt(), y.toInt()) }
        .onSizeChanged { own = it }
        .graphicsLayer {
            val k = if (dragging) 1.12f else 1f
            scaleX = k; scaleY = k
            alpha = if (dragging) 0.9f else 1f
        }
        .pointerInput(box, own) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    dragging = true
                    px = pad + vm.thermoX * freeW
                    py = pad + vm.thermoY * freeH
                    buzz()
                },
                onDragEnd = {
                    dragging = false
                    vm.moveThermo(if (freeW > 0f) (px - pad) / freeW else 0f, if (freeH > 0f) (py - pad) / freeH else 0f)
                },
                onDragCancel = { dragging = false },
            ) { change, amount ->
                change.consume()
                px = (px + amount.x).coerceIn(pad, pad + freeW)
                py = (py + amount.y).coerceIn(pad, pad + freeH)
            }
        }
        .clickable { vm.updateThermo(if (vm.thermo == 0) 1 else 0) }
    if (vm.thermo == 0) {
        Column(clickMod, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.55f)))
            Column(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE9EEF0))
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    vm.temp(tank.temp).replace(" ", ""),
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1F2B2F))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    color = if (ok) Color(0xFF7CF29A) else Color(0xFFFF8A7A),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                )
                Box(
                    Modifier
                        .padding(top = 3.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (ok) Color(0xFF2FA879) else Color(0xFFE5534B)),
                )
            }
        }
    } else {
        Column(clickMod, horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(width = 26.dp, height = 120.dp)) {
                val w = size.width
                val h = size.height
                val tubeW = w * 0.32f
                val x = w * 0.62f
                val top = h * 0.04f
                val bulbR = w * 0.26f
                val bulbY = h - bulbR - 2f
                val bottom = bulbY - bulbR * 0.6f
                // vetro del tubo
                drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(x - tubeW / 2f, top), androidx.compose.ui.geometry.Size(tubeW, bulbY - top), androidx.compose.ui.geometry.CornerRadius(tubeW / 2f))
                // scala: 16..32 °C, tacche ogni 2 °C
                for (i in 0..8) {
                    val y = bottom - (bottom - top - 6f) * i / 8f
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(x - tubeW / 2f - (if (i % 2 == 0) 8f else 5f), y), Offset(x - tubeW / 2f - 1f, y), strokeWidth = 2f)
                }
                // liquido
                val frac = ((tank.temp - 16f) / 16f).coerceIn(0f, 1f)
                val liquid = if (ok) Color(0xFFE5534B) else Color(0xFFFF7A1A)
                val ly = bottom - (bottom - top - 6f) * frac
                drawRoundRect(liquid, Offset(x - tubeW * 0.22f, ly), androidx.compose.ui.geometry.Size(tubeW * 0.44f, bulbY - ly), androidx.compose.ui.geometry.CornerRadius(tubeW * 0.22f))
                drawCircle(liquid, bulbR, Offset(x, bulbY))
                drawCircle(Color.White.copy(alpha = 0.5f), bulbR * 0.35f, Offset(x - bulbR * 0.3f, bulbY - bulbR * 0.3f))
                // zona giusta per gli abitanti
                val sps = tank.fish.map { it.species }
                if (sps.isNotEmpty()) {
                    val lo = ((sps.maxOf { it.bio.tMin } - 16f) / 16f).coerceIn(0f, 1f)
                    val hi = ((sps.minOf { it.bio.tMax } - 16f) / 16f).coerceIn(0f, 1f)
                    if (hi > lo) {
                        val y1 = bottom - (bottom - top - 6f) * hi
                        val y2 = bottom - (bottom - top - 6f) * lo
                        drawLine(Color(0xFF7CF29A), Offset(x + tubeW / 2f + 3f, y1), Offset(x + tubeW / 2f + 3f, y2), strokeWidth = 3f)
                    }
                }
            }
            Text(
                vm.temp(tank.temp).replace(" ", ""),
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.3f))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun RowScope.InfoChip(label: String, value: String, color: Color) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(label, color = C.sub, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun RowScope.ActionButton(label: String, tint: Color, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) { icon() }
        Text(label, Modifier.padding(top = 6.dp), color = C.ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun FoodIcon() {
    Canvas(Modifier.size(22.dp)) {
        val u = size.width / 24f
        val c = Color(0xFF8A5A00)
        drawCircle(c, 2f * u, Offset(7f * u, 8f * u))
        drawCircle(c, 2f * u, Offset(14f * u, 6f * u))
        drawCircle(c, 2f * u, Offset(17f * u, 13f * u))
        drawCircle(c, 2f * u, Offset(9f * u, 15f * u))
    }
}

@Composable
private fun SparkleIcon() {
    Canvas(Modifier.size(22.dp)) {
        val u = size.width / 24f
        val p = Path().apply {
            moveTo(12f * u, 3f * u)
            lineTo(13.8f * u, 8.2f * u)
            lineTo(19f * u, 10f * u)
            lineTo(13.8f * u, 11.8f * u)
            lineTo(12f * u, 17f * u)
            lineTo(10.2f * u, 11.8f * u)
            lineTo(5f * u, 10f * u)
            lineTo(10.2f * u, 8.2f * u)
            close()
        }
        drawPath(p, C.chipFg, style = Stroke(width = 2f * u, cap = StrokeCap.Round))
    }
}

@Composable
private fun BagIcon() {
    Canvas(Modifier.size(22.dp)) {
        val u = size.width / 24f
        val p = Path().apply {
            moveTo(5f * u, 8f * u); lineTo(19f * u, 8f * u); lineTo(18f * u, 20f * u); lineTo(6f * u, 20f * u); close()
        }
        drawPath(p, C.sellFg, style = Stroke(width = 2f * u, cap = StrokeCap.Round))
        val h = Path().apply {
            moveTo(9f * u, 8f * u); cubicTo(9f * u, 2f * u, 15f * u, 2f * u, 15f * u, 8f * u)
        }
        drawPath(h, C.sellFg, style = Stroke(width = 2f * u, cap = StrokeCap.Round))
    }
}
