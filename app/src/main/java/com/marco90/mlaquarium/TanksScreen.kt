package com.marco90.mlaquarium

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Una vasca "finta" per le anteprime (nessun animale, solo sfondo, sabbia, sassi e corallo). */
private fun previewTank(kind: TankKind, size: TankSize, sand: String, bg: String, temp: Float): Tank {
    val (liters, cap) = Catalog.tankSpec(kind, size)
    val t = Tank(TankDef(0, "", kind, liters, cap, 0, temp, 7f))
    t.sand = sand
    t.bg = bg
    t.addBase()
    return t
}

private fun kindInfo(k: TankKind): String = when (k) {
    TankKind.JELLY -> "Vasca tonda solo per meduse."
    TankKind.SALT -> "Pesci, invertebrati e meduse d'acqua salata."
    else -> "Pesci e invertebrati d'acqua dolce."
}

@Composable
private fun TankPreview(tank: Tank, modifier: Modifier = Modifier) {
    val round = tank.def.kind == TankKind.JELLY
    Canvas(
        modifier
            .aspectRatio(if (round) 1f else 1.3f)
            .clip(if (round) RoundedCornerShape(percent = 42) else RoundedCornerShape(16.dp)),
    ) {
        drawTank(tank, 0f, 0f, emptyList(), effects = false)
    }
}

/** Elenco delle vasche con anteprima; da qui si cambia vasca o se ne crea una nuova. */
@Composable
fun TanksScreen(vm: GameViewModel, onBack: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    var creating by remember { mutableStateOf(false) }
    BackHandler { if (creating) creating = false else onBack() }
    if (creating) {
        CreateTankScreen(vm, onCancel = { creating = false }, onDone = { creating = false; onBack() })
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(C.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("‹ Indietro") }
            Text("Le mie vasche", color = C.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text("${g.tanks.size}/${Catalog.MAX_TANKS}", color = C.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        val items = ArrayList<Tank?>(g.tanks)
        if (g.tanks.size < Catalog.MAX_TANKS) items.add(null)
        for (row in items.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (t in row) {
                    if (t != null) {
                        val index = g.tanks.indexOf(t)
                        val sel = index == g.current
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (sel) C.chipBg else C.surface)
                                .clickable { vm.act { select(index) }; onBack() }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TankPreview(t, Modifier.fillMaxWidth())
                            Text(t.def.name, color = if (sel) C.chipFg else C.ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            Text(
                                "${t.def.kind.short} · ${t.def.liters} L · ${t.fish.size}/${t.def.capacity}",
                                color = C.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                            )
                        }
                    } else {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(150.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(C.surface)
                                .clickable { creating = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("+", color = C.teal, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Nuova vasca", color = C.ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Creazione di una vasca: tipo, nome, dimensione, sabbia, sfondo e temperatura iniziale. */
@Composable
private fun CreateTankScreen(vm: GameViewModel, onCancel: () -> Unit, onDone: () -> Unit) {
    var kind by remember { mutableStateOf(TankKind.FRESH) }
    var size by remember { mutableStateOf(TankSize.MEDIUM) }
    var name by remember { mutableStateOf("") }
    var sand by remember { mutableStateOf("auto") }
    var bg by remember { mutableStateOf("auto") }
    var temp by remember { mutableFloatStateOf(Catalog.defaultTemp(TankKind.FRESH)) }
    val preview = remember(kind, size, sand, bg, temp) { previewTank(kind, size, sand, bg, temp) }
    val (liters, cap) = Catalog.tankSpec(kind, size)
    Column(
        Modifier
            .fillMaxSize()
            .background(C.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onCancel) { Text("‹ Annulla") }
            Text("Nuova vasca", color = C.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
        TankPreview(preview, Modifier.fillMaxWidth(0.8f).align(Alignment.CenterHorizontally))

        Label("Tipo")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in listOf(TankKind.FRESH, TankKind.SALT, TankKind.JELLY)) {
                ChoiceChip(k.short, kind == k) { kind = k; temp = Catalog.defaultTemp(k) }
            }
        }
        Hint(kindInfo(kind))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(20) },
            label = { Text("Nome (facoltativo)") },
            placeholder = { Text(Catalog.defaultName(kind)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Label("Dimensione")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in TankSize.values()) ChoiceChip(s.label, size == s) { size = s }
        }
        Hint("$liters L · fino a $cap animali")

        Label("Sabbia")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in Catalog.sands) ChoiceChip(if (s.id == "auto") "Predefinita" else s.name, sand == s.id) { sand = s.id }
        }

        Label("Sfondo")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (b in Catalog.backgrounds) ChoiceChip(if (b.id == "auto") "Predefinito" else b.name, bg == b.id) { bg = b.id }
        }

        Label("Temperatura iniziale · ${Units.t(temp)}")
        Slider(
            value = temp,
            onValueChange = { temp = Math.round(it * 2f) / 2f },
            valueRange = Catalog.TEMP_MIN..Catalog.TEMP_MAX,
            steps = ((Catalog.TEMP_MAX - Catalog.TEMP_MIN) / 0.5f).toInt() - 1,
        )

        PillButton("Crea vasca", onClick = {
            vm.act { createTank(name, kind, size, sand, bg, temp) }
            onDone()
        }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun Hint(text: String) {
    Text(text, color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

/** Primo avvio (o nuova partita): si sceglie il tipo della prima vasca. */
@Composable
fun StartScreen(vm: GameViewModel) {
    var kind by remember { mutableStateOf(TankKind.FRESH) }
    var name by remember { mutableStateOf("") }
    Column(
        Modifier
            .fillMaxSize()
            .background(C.bg)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("MLAquarium", color = C.ink, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            "Scegli la tua prima vasca. Le altre le crei quando vuoi, fino a ${Catalog.MAX_TANKS}.",
            color = C.sub, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
        )
        for (k in listOf(TankKind.FRESH, TankKind.SALT, TankKind.JELLY)) {
            val sel = kind == k
            val preview = remember(k) { previewTank(k, TankSize.MEDIUM, "auto", "auto", Catalog.defaultTemp(k)) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (sel) C.chipBg else C.surface)
                    .clickable { kind = k }
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TankPreview(preview, Modifier.weight(0.45f))
                Column(Modifier.weight(0.55f)) {
                    Text(k.label, color = if (sel) C.chipFg else C.ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text(kindInfo(k), color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(20) },
            label = { Text("Nome della vasca (facoltativo)") },
            placeholder = { Text(Catalog.defaultName(kind)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        PillButton("Inizia", onClick = { vm.act { startWith(kind, name) } }, modifier = Modifier.fillMaxWidth())
    }
}
