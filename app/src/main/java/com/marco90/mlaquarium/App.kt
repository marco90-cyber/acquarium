package com.marco90.mlaquarium

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val tabs = listOf("Vasca", "Acqua", "Collezione", "Allevamento")

@Composable
fun App(vm: GameViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var fishId by remember { mutableStateOf<Long?>(null) }
    var shop by remember { mutableStateOf(false) }
    var missions by remember { mutableStateOf(false) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var tanksScreen by remember { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val view = LocalView.current
    SideEffect { view.keepScreenOn = vm.keepScreenOn }
    val host = remember { SnackbarHostState() }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportTo(uri)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFrom(uri)
    }

    val toast = vm.toast
    LaunchedEffect(toast) {
        if (toast != null) {
            host.showSnackbar(toast)
            vm.clearToast()
        }
    }

    if (vm.game.tanks.isEmpty()) {
        StartScreen(vm)
        return
    }

    if (tanksScreen) {
        TanksScreen(vm, onBack = { tanksScreen = false })
        return
    }

    if (settings) {
        BackHandler { settings = false }
        Scaffold(containerColor = C.bg, snackbarHost = { SnackbarHost(host) }) { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                SettingsScreen(
                    vm,
                    onBack = { settings = false },
                    onExport = { exporter.launch("MLAquarium-backup.json") },
                    onImport = { importer.launch(arrayOf("application/json", "*/*")) },
                )
            }
        }
        return
    }

    Scaffold(
        containerColor = C.bg,
        snackbarHost = { SnackbarHost(host) },
        bottomBar = {
            NavigationBar(containerColor = C.surface) {
                tabs.forEachIndexed { i, name ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { NavIcon(i, if (tab == i) C.chipFg else C.sub) },
                        label = { Text(name, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = C.chipBg,
                            selectedTextColor = C.chipFg,
                            unselectedTextColor = C.sub,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when (tab) {
                0 -> TankScreen(
                    vm,
                    onFish = { fishId = it },
                    onShop = { shop = true },
                    onMissions = { missions = true },
                    onSettings = { settings = true },
                    onTanks = { tanksScreen = true },
                )
                1 -> WaterScreen(vm)
                2 -> CollectionScreen(vm)
                else -> BreedingScreen(vm)
            }
        }
    }

    fishId?.let { id -> FishSheet(vm, id) { fishId = null } }
    if (shop) ShopSheet(vm) { shop = false }
    if (missions) MissionsSheet(vm) { missions = false }
}

@Composable
fun NavIcon(kind: Int, color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24f
        val st = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path()
        when (kind) {
            0 -> {
                p.moveTo(3f * u, 12f * u)
                p.cubicTo(6f * u, 7f * u, 12f * u, 6f * u, 16f * u, 10f * u)
                p.lineTo(21f * u, 7f * u)
                p.lineTo(21f * u, 17f * u)
                p.lineTo(16f * u, 14f * u)
                p.cubicTo(12f * u, 18f * u, 6f * u, 17f * u, 3f * u, 12f * u)
                p.close()
            }
            1 -> {
                p.moveTo(12f * u, 3f * u)
                p.cubicTo(16f * u, 8f * u, 18f * u, 11f * u, 18f * u, 14f * u)
                p.cubicTo(18f * u, 17.3f * u, 15.3f * u, 20f * u, 12f * u, 20f * u)
                p.cubicTo(8.7f * u, 20f * u, 6f * u, 17.3f * u, 6f * u, 14f * u)
                p.cubicTo(6f * u, 11f * u, 8f * u, 8f * u, 12f * u, 3f * u)
                p.close()
            }
            2 -> {
                p.moveTo(5f * u, 4f * u)
                p.lineTo(15f * u, 4f * u)
                p.cubicTo(16.7f * u, 4f * u, 18f * u, 5.3f * u, 18f * u, 7f * u)
                p.lineTo(18f * u, 20f * u)
                p.lineTo(8f * u, 20f * u)
                p.cubicTo(6.3f * u, 20f * u, 5f * u, 18.7f * u, 5f * u, 17f * u)
                p.close()
                p.moveTo(5f * u, 17f * u)
                p.cubicTo(5f * u, 15.3f * u, 6.3f * u, 14f * u, 8f * u, 14f * u)
                p.lineTo(18f * u, 14f * u)
            }
            else -> {
                p.moveTo(12f * u, 3f * u)
                p.cubicTo(16f * u, 3f * u, 19f * u, 8f * u, 19f * u, 13f * u)
                p.cubicTo(19f * u, 16.9f * u, 15.9f * u, 20f * u, 12f * u, 20f * u)
                p.cubicTo(8.1f * u, 20f * u, 5f * u, 16.9f * u, 5f * u, 13f * u)
                p.cubicTo(5f * u, 8f * u, 8f * u, 3f * u, 12f * u, 3f * u)
                p.close()
            }
        }
        drawPath(p, color, style = st)
    }
}

// ---------------------------------------------------------------- scheda pesce

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FishSheet(vm: GameViewModel, fishId: Long, onDismiss: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    val f = g.fish.firstOrNull { it.id == fishId }
    if (f == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    var confirm by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf(f.name) }
    val sp = f.species
    val mo = Catalog.morph(f.morph)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.bg) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(f.label, color = C.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        (if (f.name.isNotBlank()) sp.name + " · " else "") + "Colore " + mo.name.lowercase(),
                        color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
                PillButton("Rinomina", { newName = f.name; renaming = true }, container = C.surface, content = C.ink)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(C.tintOf(sp.body)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawFish(sp, size.width / 2f, size.height / 2f, minOf(previewLength(sp, size.width) * 0.75f, size.height * if (sp.shape == Shape.HORSE) 0.75f else 1.3f), 1f, 0f, sick = f.sick, morph = f.morph)
                }
            }
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    StatBar("Felicità", f.happiness, C.amber, "${(f.happiness * 100).toInt()}%")
                    StatBar("Salute", f.health, if (f.sick) C.red else C.green, if (f.sick) "Malato" else "Ottima")
                    val hungerText = when {
                        f.hunger < 0.3f -> "Sazio"
                        f.hunger < 0.7f -> "Un po' di fame"
                        else -> "Ha fame"
                    }
                    StatBar("Fame", f.hunger, C.sky, hungerText)
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!sp.isFish) Tag(sp.kind.label)
                Tag(sp.temper.label)
                Tag(sp.water.short)
                Tag(if (f.adult) "Adulto" else "Piccolo")
                Tag("Taglia ${(f.sizeGene * 100).toInt()}%")
            }
            val t = g.tank
            val env = t.habitat(sp)
            if (env.isNotEmpty()) {
                Panel(pad = 14.dp) {
                    Text("Non sta bene in questa vasca", color = C.sellFg, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    for (i in env) Text("• ${i.text}", color = C.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Cambia la temperatura nella pagina Acqua, oppure spostalo in un'altra vasca.",
                        Modifier.padding(top = 6.dp), color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Scheda specie", { info = true }, Modifier.weight(1f), container = C.surface, content = C.ink)
                PillButton("Cambia vasca", { moving = true }, Modifier.weight(1f), container = C.chipBg, content = C.chipFg)
            }
            val enemies = t.enemiesOf(f)
            if (enemies.isNotEmpty()) {
                Panel(pad = 14.dp) {
                    Text("Non va d'accordo", color = C.sellFg, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    for ((other, why) in enemies) {
                        Text("• ${other.name}: $why", color = C.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        if (t.divider) "Spostalo dall'altra parte del separé." else "Compra un separé nel negozio (Arredi) per dividere la vasca.",
                        Modifier.padding(top = 6.dp), color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (t.divider) {
                PillButton(
                    if (f.side == 0) "Sposta a destra del separé →" else "← Sposta a sinistra del separé",
                    { vm.act { moveSide(f) } },
                    Modifier.fillMaxWidth(),
                    container = C.chipBg,
                    content = C.chipFg,
                )
            }
            if (f.sick) {
                PillButton(
                    "Cura · ${Catalog.CURE_COST} monete",
                    { vm.act { cure(f) } },
                    Modifier.fillMaxWidth(),
                    enabled = g.coins >= Catalog.CURE_COST,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(
                    if (f.favorite) "★ Tolta la stella" else "☆ Tienilo",
                    { vm.act { f.favorite = !f.favorite } },
                    Modifier.weight(1f),
                    container = C.surface,
                    content = C.ink,
                )
                PillButton(
                    if (f.favorite) "Vendi (bloccato)" else "Vendi · ${money(g.sellPrice(f))}",
                    { confirm = true },
                    Modifier.weight(1f),
                    enabled = !f.favorite,
                    container = C.sellBg,
                    content = C.sellFg,
                )
            }
            Text(
                "Prima di vendere ti chiediamo conferma. I pesci con la stella non si vendono per sbaglio.",
                color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Vendere ${f.label}?") },
            text = { Text("Lo vendi per ${money(g.sellPrice(f))} monete. Non si può annullare.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    vm.act { sell(f) }
                    onDismiss()
                }) { Text("Vendi") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Annulla") } },
        )
    }

    if (info) SpeciesSheet(vm, sp) { info = false }

    if (moving) {
        AlertDialog(
            onDismissRequest = { moving = false },
            title = { Text("Sposta ${f.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((tIndex, tk) in g.tanks.withIndex()) {
                        val here = g.tankOf(f) === tk
                        val problem = if (here) null else g.moveProblem(f, tIndex)
                        val warn = if (here || problem != null) emptyList() else tk.habitat(sp).filter { !it.hard }.map { it.text } +
                            tk.conflictsWith(sp, tk.bestSide(sp)).map { (o, why) -> "${o.name}: $why" }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (here) C.chipBg else C.surface)
                                .clickable(enabled = !here && problem == null) {
                                    moving = false
                                    vm.act { moveFish(f, tIndex) }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                "${tk.def.name} · ${tk.def.kind.short} · ${vm.temp(tk.temp)}",
                                color = if (problem == null) C.ink else C.sub, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                when {
                                    here -> "È qui adesso"
                                    problem != null -> "✕ $problem"
                                    warn.isNotEmpty() -> "⚠ " + warn.joinToString(" · ")
                                    else -> "Va bene · ${tk.fish.size} su ${tk.def.capacity}"
                                },
                                color = when {
                                    here -> C.chipFg
                                    problem != null -> C.sellFg
                                    warn.isNotEmpty() -> C.coinFg
                                    else -> C.greenFg
                                },
                                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moving = false }) { Text("Chiudi") } },
        )
    }

    if (renaming) {
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Nome del pesce") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(16) },
                    singleLine = true,
                    placeholder = { Text(sp.name) },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    renaming = false
                    vm.act { rename(f, newName) }
                }) { Text("Salva") }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Annulla") } },
        )
    }
}

// ---------------------------------------------------------------- negozio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopSheet(vm: GameViewModel, onDismiss: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    var page by remember { mutableIntStateOf(0) }
    var water by remember { mutableStateOf<Water?>(null) }
    var group by remember { mutableIntStateOf(0) }
    var info by remember { mutableStateOf<String?>(null) }
    val t = g.tank
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.bg) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Negozio", color = C.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Per ${t.def.name} · ${t.def.kind.label}", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                CoinPill(g.coins)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Animali", page == 0) { page = 0 }
                ChoiceChip("Arredi", page == 1) { page = 1 }
                ChoiceChip("Fondale", page == 2) { page = 2 }
            }
            if (page == 0) {
                if (t.def.kind == TankKind.MIXED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Tutti", water == null) { water = null }
                        ChoiceChip("Dolce", water == Water.FRESH) { water = Water.FRESH }
                        ChoiceChip("Salata", water == Water.SALT) { water = Water.SALT }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Tutti", group == 0) { group = 0 }
                    ChoiceChip("Pesci", group == 1) { group = 1 }
                    ChoiceChip("Invertebrati", group == 2) { group = 2 }
                }
                val list = Catalog.all.filter {
                    it.inShop && t.accepts(it) && (water == null || it.water == water) &&
                        (group == 0 || (group == 1) == it.isFish)
                }.sortedWith(compareBy({ t.blocker(it) != null }, { it.price }))
                for (sp in list) {
                    val blocked = t.blocker(sp)
                    ShopRow(
                        title = sp.name,
                        subtitle = blocked?.let { "✕ $it" }
                            ?: t.conflictsWith(sp, t.bestSide(sp)).firstOrNull()?.let { (o, _) -> "⚠ Non va d'accordo con: ${o.name}" }
                            ?: (sp.bio.sci + " · " + Units.range(sp.bio.tMin, sp.bio.tMax)),
                        price = sp.price,
                        owned = false,
                        enabled = blocked == null && g.coins >= sp.price && !t.full(),
                        onBuy = { vm.act { buyFish(sp.id) } },
                        onInfo = { info = sp.id },
                        tag = sp.cleanNote,
                    ) {
                        Canvas(Modifier.size(84.dp, 52.dp)) {
                            drawFish(sp, size.width / 2f, size.height / 2f, previewLength(sp, size.width), 1f, 0f)
                        }
                    }
                }
                Text(
                    "Tocca un animale per leggere la sua scheda. Quelli con ✕ non possono vivere in questa vasca: cambia la temperatura nella pagina Acqua.",
                    color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
                Text("Posti in vasca: ${t.fish.size} su ${t.def.capacity}", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            } else if (page == 2) {
                Text("Sabbia", color = C.ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                for (st in Catalog.sands) {
                    StyleRow(st.name, st.price, g.ownsStyle("sand:${st.id}"), t.sand == st.id, g.coins >= st.price, { vm.act { useSand(st.id) } }) {
                        Canvas(Modifier.size(84.dp, 52.dp).clip(RoundedCornerShape(12.dp))) {
                            drawRect(Color(0xFF5FB3CD))
                            drawSandPreview(t.def.kind, st)
                        }
                    }
                }
                Text("Sfondo", Modifier.padding(top = 8.dp), color = C.ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                for (b in Catalog.backgrounds) {
                    StyleRow(b.name, b.price, g.ownsStyle("bg:${b.id}"), t.bg == b.id, g.coins >= b.price, { vm.act { useBg(b.id) } }) {
                        Canvas(Modifier.size(84.dp, 52.dp).clip(RoundedCornerShape(12.dp))) {
                            drawBackground(t.def.kind, b, 0f, 0f)
                        }
                    }
                }
                Text(
                    "Una volta comprati, sabbie e sfondi si possono usare in tutte le vasche.",
                    color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            } else {
                ShopRow(
                    title = "Separé",
                    subtitle = "Divide la vasca in due: tieni lontani i pesci che litigano",
                    price = Catalog.DIVIDER_PRICE,
                    owned = t.divider,
                    enabled = g.coins >= Catalog.DIVIDER_PRICE,
                    onBuy = { vm.act { buyDivider() } },
                ) {
                    Canvas(Modifier.size(84.dp, 60.dp)) {
                        val x = size.width / 2f
                        drawRect(Color(0xFFBFE3EE), Offset(x - 6f, 6f), Size(12f, size.height - 12f))
                        drawLine(Color(0xFF7FA3B0), Offset(x - 6f, 6f), Offset(x - 6f, size.height - 6f), strokeWidth = 3f)
                        drawLine(Color(0xFF7FA3B0), Offset(x + 6f, 6f), Offset(x + 6f, size.height - 6f), strokeWidth = 3f)
                        var yy = 14f
                        while (yy < size.height - 10f) { drawCircle(Color.White, 2f, Offset(x, yy)); yy += 12f }
                    }
                }
                for (d in Catalog.decorAll.filter { it.shop && t.acceptsDecor(it) }.sortedBy { it.price }) {
                    ShopRow(
                        title = d.name,
                        subtitle = d.desc + t.decorCount(d.id).let { if (it > 0) " · ne hai $it" else "" },
                        price = d.price,
                        owned = false,
                        enabled = g.coins >= d.price && t.shopDecorCount() < Catalog.MAX_DECOR,
                        onBuy = { vm.act { buyDecor(d.id) } },
                    ) {
                        Canvas(Modifier.size(84.dp, 60.dp)) { drawDecorPreview(d) }
                    }
                }
                Text(
                    "Ogni vasca ha i suoi arredi: puoi comprarne più copie e, nella vasca, tenere premuto su un arredo per spostarlo. Coralli e anemoni solo in acqua salata o mista.",
                    color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
    info?.let { id -> SpeciesSheet(vm, Catalog.byId(id)) { info = null } }
}

@Composable
private fun StyleRow(
    title: String,
    price: Int,
    owned: Boolean,
    inUse: Boolean,
    canBuy: Boolean,
    onUse: () -> Unit,
    preview: @Composable () -> Unit,
) {
    Panel(pad = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            preview()
            Column(Modifier.weight(1f)) {
                Text(title, color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    when {
                        inUse -> "In uso in questa vasca"
                        owned -> "Già tuo"
                        else -> money(price) + " monete"
                    },
                    color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            when {
                inUse -> Text("In uso", color = C.greenFg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                owned -> PillButton("Usa", onUse)
                else -> PillButton("Compra", onUse, enabled = canBuy)
            }
        }
    }
}

@Composable
private fun ShopRow(
    title: String,
    subtitle: String,
    price: Int,
    owned: Boolean,
    enabled: Boolean,
    onBuy: () -> Unit,
    onInfo: (() -> Unit)? = null,
    tag: String? = null,
    art: @Composable () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(C.surface)
            .then(if (onInfo != null) Modifier.clickable(onClick = onInfo) else Modifier)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(C.track), contentAlignment = Alignment.Center) { art() }
        Column(Modifier.weight(1f)) {
            Text(title, color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (tag != null) Text("✔ $tag", color = C.greenFg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
        if (owned) {
            Text("Posseduto", color = C.greenFg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        } else {
            PillButton(money(price), onBuy, enabled = enabled, container = C.coinBg, content = C.coinFg)
        }
    }
}

// ---------------------------------------------------------------- missioni

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionsSheet(vm: GameViewModel, onDismiss: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    var page by remember { mutableIntStateOf(0) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.bg) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Missioni", color = C.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Di oggi", page == 0) { page = 0 }
                ChoiceChip("Traguardi", page == 1) { page = 1 }
            }
            if (page == 0) {
                for (m in Catalog.daily) {
                    MissionRow(m, g.dailyProgress(m.id), m.id in g.claimed) { vm.act { claimDaily(m) } }
                }
                Text(
                    "Si rinnovano ogni giorno, senza scadenze né pressione.",
                    color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            } else {
                val sorted = Catalog.goals.sortedBy { if (it.id in g.goalsClaimed) 1 else 0 }
                for (m in sorted) {
                    MissionRow(m, g.goalProgress(m.id), m.id in g.goalsClaimed) { vm.act { claimGoal(m) } }
                }
                Text(
                    "I traguardi si riscuotono una volta sola.",
                    color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MissionRow(m: Mission, progress: Int, claimed: Boolean, onClaim: () -> Unit) {
    val target = m.target
    val done = progress >= target
    Panel(pad = 14.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.title, color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text("${minOf(progress, target)} su $target", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            when {
                claimed -> Text("Riscossa", color = C.greenFg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                done -> PillButton("Riscuoti", onClaim)
                else -> CoinPill(m.reward, "+")
            }
        }
        Spacer(Modifier.height(10.dp))
        StatBar("", minOf(progress, target) / target.toFloat(), if (done) C.green else C.sky, "")
    }
}
