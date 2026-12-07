package com.marco90.mlaquarium

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    val food = remember { ArrayList<FloatArray>() }
    var frame by remember { mutableLongStateOf(0L) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var menu by remember { mutableStateOf(false) }

    LaunchedEffect(vm) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    updateFish(vm.game, dt, nightAmount(currentHour()))
                    val iter = food.iterator()
                    while (iter.hasNext()) {
                        val p = iter.next()
                        p[1] += dt * 0.22f
                        if (p[1] > 0.86f) iter.remove()
                    }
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
            Column {
                Text("Vasca 1", color = C.ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text("Acqua dolce · 120 L", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMissions) {
                    Icon(Icons.Default.Check, contentDescription = "Missioni", tint = C.chipFg)
                }
                CoinPill(g.coins)
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Altro", tint = C.ink)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Esporta backup") }, onClick = { menu = false; onExport() })
                        DropdownMenuItem(text = { Text("Importa backup") }, onClick = { menu = false; onImport() })
                    }
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(28.dp))
                .onSizeChanged { boxSize = it }
                .pointerInput(Unit) {
                    detectTapGestures { off ->
                        val w = boxSize.width.toFloat()
                        val h = boxSize.height.toFloat()
                        val best = vm.game.fish.minByOrNull { f ->
                            val dx = off.x - fishX(f, w)
                            val dy = off.y - fishY(f, h)
                            dx * dx + dy * dy
                        }
                        if (best != null) {
                            val dx = off.x - fishX(best, w)
                            val dy = off.y - fishY(best, h)
                            val r = fishLength(best, w) * 0.8f + 24f
                            if (dx * dx + dy * dy < r * r) onFish(best.id)
                        }
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val t = frame / 1_000_000_000f
                drawTank(vm.game, t, nightAmount(currentHour()), food)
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
            InfoChip("Temp.", "25 °C", C.ink)
            InfoChip("Pesci", "${g.fish.size} su ${Catalog.CAPACITY}", C.ink)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton("Mangime", C.coinBg, {
                repeat(14) { food.add(floatArrayOf(0.08f + Random.nextFloat() * 0.84f, Random.nextFloat() * 0.05f)) }
                vm.act { feed() }
            }) { FoodIcon() }
            ActionButton("Pulisci", C.chipBg, { vm.act { clean() } }) { SparkleIcon() }
            ActionButton("Negozio", C.sellBg, onShop) { BagIcon() }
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
