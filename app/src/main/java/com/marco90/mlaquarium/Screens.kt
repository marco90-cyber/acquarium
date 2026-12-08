package com.marco90.mlaquarium

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ScreenHeader(title: String, sub: String, coins: Int) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(title, color = C.ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text(sub, color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        CoinPill(coins)
    }
}

// ---------------------------------------------------------------- ACQUA

@Composable
fun WaterScreen(vm: GameViewModel) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    val t = g.tank
    val q = g.quality()
    val p = t.pollution
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Acqua", "${t.def.name} · ${t.def.kind.label}", g.coins)

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Canvas(Modifier.size(120.dp)) {
                    val sw = 12.dp.toPx()
                    val tl = Offset(sw / 2f, sw / 2f)
                    val sz = Size(size.width - sw, size.height - sw)
                    drawArc(C.chipBg, -90f, 360f, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
                    drawArc(C.green, -90f, 360f * q, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawPath(Path().apply {
                        moveTo(cx, cy - 22.dp.toPx())
                        cubicTo(cx + 9.dp.toPx(), cy - 10.dp.toPx(), cx + 12.dp.toPx(), cy - 4.dp.toPx(), cx + 12.dp.toPx(), cy + 2.dp.toPx())
                        cubicTo(cx + 12.dp.toPx(), cy + 9.dp.toPx(), cx - 12.dp.toPx(), cy + 9.dp.toPx(), cx - 12.dp.toPx(), cy + 2.dp.toPx())
                        cubicTo(cx - 12.dp.toPx(), cy - 4.dp.toPx(), cx - 9.dp.toPx(), cy - 10.dp.toPx(), cx, cy - 22.dp.toPx())
                        close()
                    }, C.sky)
                }
                Column {
                    Text("Salute dell'acqua", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("${(q * 100).toInt()}%", color = C.ink, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
                    val label = when {
                        q >= 0.8f -> "Ottima"
                        q >= 0.6f -> "Buona"
                        q >= 0.4f -> "Così così"
                        else -> "Da pulire"
                    }
                    Text(
                        label,
                        Modifier
                            .clip(CircleShape)
                            .background(if (q >= 0.6f) C.greenBg else C.coinBg)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        color = if (q >= 0.6f) C.greenFg else C.coinFg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }

        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val ph = t.phNow()
                val ammonia = p * 0.5f
                val nitrates = p * 60f
                // zona verde = intervallo che va bene a tutti gli abitanti
                val sps = t.fish.map { it.species }.distinctBy { it.id }
                val tLo = sps.maxOfOrNull { it.bio.tMin } ?: (t.def.temp - 2f)
                val tHi = sps.minOfOrNull { it.bio.tMax } ?: (t.def.temp + 2f)
                Meter("Temperatura", vm.temp(t.temp), (t.temp - 16f) / 16f, (tLo - 16f) / 16f, (tHi - 16f) / 16f)
                val pLo = sps.maxOfOrNull { it.bio.phMin } ?: (t.def.ph - 0.4f)
                val pHi = sps.minOfOrNull { it.bio.phMax } ?: (t.def.ph + 0.2f)
                Meter("pH", "%.1f".format(ph), (ph - 5f) / 4f, (pLo - 5f) / 4f, (pHi - 5f) / 4f)
                val o2 = t.oxygen()
                val o2Need = sps.maxOfOrNull { it.bio.o2Min } ?: 0.6f
                Meter("Ossigeno", "%.1f mg/L · %d%%".format(t.oxygenMg(), (o2 * 100).toInt()), (o2 - 0.3f) / 0.7f, (o2Need - 0.3f) / 0.7f, 1f)
                if (t.def.kind != TankKind.FRESH) {
                    val sal = 1.025f - p * 0.004f
                    Meter("Salinità", "%.3f".format(sal), (sal - 1.015f) / 0.015f, 0.47f, 0.8f)
                }
                Meter("Ammoniaca", "%.2f ppm".format(ammonia), ammonia, 0f, 0.25f)
                Meter("Nitrati", "%.0f ppm".format(nitrates), nitrates / 80f, 0f, 0.31f)
            }
        }

        HeaterPanel(vm)

        Panel {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Aeratore", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (t.aerator) "Acceso: le bollicine portano ossigeno" else "Più ossigeno per le specie che ne vogliono tanto",
                        color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
                if (t.aerator) {
                    Text("Acceso", color = C.greenFg, fontWeight = FontWeight.ExtraBold)
                } else {
                    PillButton("Compra · ${money(Catalog.AERATOR_PRICE)}", { vm.act { buyAerator() } }, enabled = g.coins >= Catalog.AERATOR_PRICE, container = C.coinBg, content = C.coinFg)
                }
            }
            val lowO2 = t.fish.filter { t.oxygen() < it.species.bio.o2Min }.map { it.species.name }.distinct()
            if (lowO2.isNotEmpty()) {
                Text(
                    "⚠ Poco ossigeno per: ${lowO2.joinToString(", ")}. Aiutano aeratore, filtro migliore, piante, acqua pulita e meno caldo.",
                    Modifier.padding(top = 8.dp), color = C.coinFg, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                )
            }
        }

        Panel {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Cambio acqua parziale", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Toglie circa il 25% dello sporco", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                PillButton("Cambia 25%", { vm.act { changeWater() } })
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.track))
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Filtro · livello ${t.filter}", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (g.plants() > 0) "Piante: ${g.plants()} nella vasca" else "Nessuna pianta: ne trovi una nel negozio",
                        color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
                if (t.filter < Catalog.MAX_FILTER) {
                    PillButton("Migliora · ${money(g.filterCost())}", { vm.act { upgradeFilter() } }, container = C.coinBg, content = C.coinFg)
                } else {
                    Text("Massimo", color = C.greenFg, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun HeaterPanel(vm: GameViewModel) {
    // legge il tick: così il pannello si aggiorna quando premi + e − e mentre l'acqua si scalda
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    val t = g.tank
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Riscaldatore", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (kotlin.math.abs(t.tempSet - t.temp) < 0.1f) "L'acqua è a ${vm.temp(t.temp)}" else "Ora ${vm.temp(t.temp)} · sta andando a ${vm.temp(t.tempSet)}",
                    color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            PillButton("−", { vm.act { setTemp(tank.tempSet - 0.5f) } }, enabled = t.tempSet > Catalog.TEMP_MIN, container = C.chipBg, content = C.chipFg)
            Text(vm.temp(t.tempSet), color = C.ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            PillButton("+", { vm.act { setTemp(tank.tempSet + 0.5f) } }, enabled = t.tempSet < Catalog.TEMP_MAX, container = C.chipBg, content = C.chipFg)
        }
        val out = t.fish.map { it.species }.distinctBy { it.id }.filter { t.tempSet < it.bio.tMin || t.tempSet > it.bio.tMax }
        if (out.isNotEmpty()) {
            Text(
                "⚠ A ${vm.temp(t.tempSet)} staranno male: " + out.joinToString(", ") { "${it.name} (${Units.range(it.bio.tMin, it.bio.tMax)})" },
                Modifier.padding(top = 8.dp), color = C.sellFg, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            )
        } else if (t.fish.isNotEmpty()) {
            Text("Va bene a tutti gli abitanti della vasca", Modifier.padding(top = 8.dp), color = C.greenFg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            "L'acqua cambia di circa 1 °C ogni minuto e mezzo. Più è calda, meno ossigeno contiene.",
            Modifier.padding(top = 6.dp), color = C.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        )
    }
}

// ---------------------------------------------------------------- COLLEZIONE

@Composable
fun CollectionScreen(vm: GameViewModel) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    var filter by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<String?>(null) }
    val list = Catalog.all.filter {
        when (filter) {
            1 -> it.id in g.discovered
            2 -> it.rarity >= 3
            3 -> it.water == Water.FRESH
            4 -> it.water == Water.SALT
            5 -> it.isFish
            6 -> !it.isFish
            else -> true
        }
    }
    open?.let { id -> SpeciesSheet(vm, Catalog.byId(id)) { open = null } }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScreenHeader("Collezione", "Enciclopedia di pesci e invertebrati", g.coins)
                Panel(pad = 14.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Specie scoperte", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${g.discovered.size} / ${Catalog.all.size}", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(C.track)) {
                        Box(
                            Modifier
                                .fillMaxWidth(g.discovered.size / Catalog.all.size.toFloat())
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(C.green),
                        )
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Tutti", filter == 0) { filter = 0 }
                    ChoiceChip("Scoperte", filter == 1) { filter = 1 }
                    ChoiceChip("Dolce", filter == 3) { filter = 3 }
                    ChoiceChip("Salata", filter == 4) { filter = 4 }
                    ChoiceChip("Pesci", filter == 5) { filter = 5 }
                    ChoiceChip("Invertebrati", filter == 6) { filter = 6 }
                    ChoiceChip("Rare", filter == 2) { filter = 2 }
                }
            }
        }
        items(list) { sp ->
            val known = sp.id in g.discovered
            val owned = g.tanks.sumOf { t -> t.fish.count { it.speciesId == sp.id } }
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .clickable { open = sp.id }
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (known) lerp(Color(sp.body), Color.White, 0.8f) else C.track),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(110.dp, 64.dp)) {
                        drawFish(sp, size.width / 2f, size.height / 2f, previewLength(sp, size.width), 1f, 0f, silhouette = !known)
                    }
                }
                Column(Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (known) sp.name else "???", color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (known) Text(sp.bio.sci, color = C.sub, fontSize = 11.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (known) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            for (i in 0 until 3) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(if (i < sp.rarity) C.amber else Color(0xFFCFD8DC)))
                            }
                            Text("  ${sp.water.short} · $owned in vasca", color = C.sub, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        val cols = Catalog.morphs.filter { "${sp.id}:${it.id}" in g.morphsFound }
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            for (m in Catalog.morphs) {
                                val found = m in cols
                                val c = if (m.id == 0) Color(sp.body) else lerp(Color(sp.body), Color(m.color), m.amount)
                                Box(Modifier.size(10.dp).clip(CircleShape).background(if (found) c else Color(0xFFE3ECEE)))
                            }
                            Text("  ${cols.size}/${Catalog.morphs.size} colori", color = C.sub, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text("Bloccato · ${sp.water.short}", color = C.sub, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- ALLEVAMENTO

@Composable
fun BreedingScreen(vm: GameViewModel) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    val sel = remember { mutableStateListOf<Long>() }
    val ids = sel.filter { id -> g.fish.any { it.id == id } }
    val a = g.fish.firstOrNull { it.id == ids.getOrNull(0) }
    val b = g.fish.firstOrNull { it.id == ids.getOrNull(1) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Allevamento", "${g.tank.def.name} · varianti e nascite", g.coins)

        Panel {
            Text("Coppia in riproduzione", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Slot(a)
                Canvas(Modifier.size(32.dp)) {
                    val u = size.width / 24f
                    drawPath(Path().apply {
                        moveTo(12f * u, 21f * u)
                        cubicTo(4f * u, 15.8f * u, 4f * u, 10f * u, 4f * u, 10f * u)
                        cubicTo(4f * u, 6f * u, 10f * u, 5f * u, 12f * u, 7.2f * u)
                        cubicTo(14f * u, 5f * u, 20f * u, 6f * u, 20f * u, 10f * u)
                        cubicTo(20f * u, 10f * u, 20f * u, 15.8f * u, 12f * u, 21f * u)
                        close()
                    }, C.red)
                }
                Slot(b)
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.track))
            Spacer(Modifier.height(12.dp))
            if (g.eggs.isEmpty()) {
                Text("Nessun uovo in schiusa", color = C.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (e in g.eggs) {
                        val sec = e.remaining.toInt().coerceAtLeast(0)
                        StatBar("Schiusa tra %d:%02d".format(sec / 60, sec % 60), 1f - e.remaining / Catalog.EGG_TIME, C.amber, "")
                    }
                }
            }
        }

        if (a != null && b != null) {
            Panel {
                Text("Possibili varianti", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                val same = a.speciesId == b.speciesId
                if (same) {
                    Variant(a.species, if (a.species.isFish) "92%" else "100%", false)
                } else {
                    Variant(a.species, "46%", false)
                    Variant(b.species, "46%", false)
                }
                if (a.species.isFish && b.species.isFish) Variant(Catalog.byId(Catalog.rareFor(a.species.water)), "8%", true)
                Spacer(Modifier.height(10.dp))
                Text("Colore del piccolo", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                val odds = g.morphOdds(a, b)
                for ((mi, pr) in odds.take(4)) {
                    val m = Catalog.morph(mi)
                    val col = if (mi == 0) Color(a.species.body) else lerp(Color(a.species.body), Color(m.color), m.amount)
                    Row(
                        Modifier.fillMaxWidth().height(36.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(col))
                        Text(m.name + if (m.value > 1f) "  · vale ×${"%.1f".format(m.value)}" else "", Modifier.weight(1f), color = C.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("%.0f%%".format(pr * 100f), color = C.ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (odds.size > 4) {
                    Text("Gli altri colori rari escono per mutazione (${(Catalog.MUTATION * 100).toInt()}% in tutto).", color = C.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Taglia del piccolo: media dei genitori (${(a.sizeGene * 100).toInt()}% e ${(b.sizeGene * 100).toInt()}%) con piccole variazioni.",
                    Modifier.padding(top = 6.dp), color = C.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (a != null && b != null) g.breedProblem(a, b)?.let {
            Text("✕ $it", color = C.sellFg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        PillButton(
            "Avvia · ${Catalog.BREED_COST} monete",
            { if (a != null && b != null) vm.act { startBreeding(a, b) }; sel.clear() },
            Modifier.fillMaxWidth(),
            enabled = g.canBreed(a, b),
        )

        val sick = g.sickCount()
        if (sick > 0) {
            Panel(pad = 14.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(if (sick == 1) "1 pesce malato" else "$sick pesci malati", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text("I malati non possono riprodursi", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    PillButton("Cura tutti · ${money(g.cureAllCost())}", { vm.act { cureAll() } }, enabled = g.coins >= g.cureAllCost())
                }
            }
        }

        Text("Scegli due pesci adulti e sani", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        val adults = g.fish.filter { it.adult }
        if (adults.isEmpty()) {
            Text("Nessun pesce adulto: i piccoli crescono in 5 minuti.", color = C.sub, fontSize = 14.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in adults.chunked(4)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (f in row) {
                            val on = f.id in ids
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (on) C.chipBg else Color.White)
                                    .clickable {
                                        if (on) sel.remove(f.id) else {
                                            if (sel.size >= 2) sel.removeAt(0)
                                            sel.add(f.id)
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Canvas(Modifier.fillMaxWidth().height(44.dp)) {
                                    val len = previewLength(f.species, size.width) * 1.15f
                                    drawFish(f.species, size.width / 2f, size.height / 2f, len, 1f, 0f, sick = f.sick, morph = f.morph)
                                }
                                Text(
                                    f.label, color = C.ink, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    if (f.sick) "Malato" else "Sano",
                                    color = if (f.sick) C.sellFg else C.greenFg, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Slot(f: Fish?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(112.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (f == null) C.track else lerp(Color(f.species.body), Color.White, 0.8f)),
            contentAlignment = Alignment.Center,
        ) {
            if (f != null) {
                Canvas(Modifier.size(100.dp, 60.dp)) {
                    drawFish(f.species, size.width / 2f, size.height / 2f, previewLength(f.species, size.width), 1f, 0f, morph = f.morph)
                }
            } else {
                Text("Scegli", color = C.sub, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
        Text(f?.label ?: "—", Modifier.padding(top = 4.dp), maxLines = 1, color = C.ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun Variant(sp: Species, pct: String, rare: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn44(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(sp.body)))
        Text(sp.name + if (rare) "  ★ rara" else "", Modifier.weight(1f), color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(pct, color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    }
}

private fun Modifier.heightIn44(): Modifier = this.height(44.dp)
