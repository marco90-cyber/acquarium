package com.marco90.mlaquarium

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Grandezza giusta per mostrare una specie in un riquadro largo [w]. */
fun previewLength(sp: Species, w: Float): Float = w * when {
    sp.shape == Shape.HORSE -> 0.42f
    sp.shape == Shape.SHARK -> 0.7f
    sp.kind == Kind.ANEMONE || sp.kind == Kind.STAR || sp.kind == Kind.URCHIN -> 0.5f
    sp.kind == Kind.SNAIL || sp.kind == Kind.HERMIT -> 0.55f
    else -> 0.62f
}

/** Scheda dell'enciclopedia: tutte le caratteristiche biologiche della specie. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeciesSheet(vm: GameViewModel, sp: Species, onDismiss: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val tickRead = vm.tick
    val g = vm.game
    val known = sp.id in g.discovered || sp.inShop
    val b = sp.bio
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.bg) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(if (known) sp.name else "???", color = C.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                if (known) Text(b.sci, color = C.sub, fontSize = 15.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (known) lerp(Color(sp.body), Color.White, 0.8f) else C.track),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val len = minOf(previewLength(sp, size.width) * 0.75f, size.height * 1.2f)
                    drawFish(sp, size.width / 2f, size.height / 2f, len, 1f, vm.tick * 0.5f, silhouette = !known)
                }
            }
            if (!known) {
                Panel {
                    Text(
                        "Specie rara: nasce solo in allevamento (${sp.water.label.lowercase()}). Scoprila per leggere la sua scheda.",
                        color = C.sub, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
                return@Column
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag(sp.kind.label)
                Tag(sp.water.short)
                Tag(sp.temper.label)
                Tag("Rarità " + "★".repeat(sp.rarity))
            }

            // ---- adatta alla vasca che stai guardando?
            val t = g.tank
            val issues = t.habitat(sp)
            Panel(pad = 14.dp) {
                Text("In ${t.def.name}", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                if (issues.isEmpty()) {
                    Text("Può viverci bene", color = C.greenFg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                } else {
                    for (i in issues) {
                        Text(
                            (if (i.hard) "✕ " else "⚠ ") + i.text,
                            color = if (i.hard) C.sellFg else C.coinFg, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                }
                val enemies = t.fish.map { it.species }.distinctBy { it.id }.mapNotNull { o -> Catalog.conflict(sp, o)?.let { o.name to it } }
                for ((n, why) in enemies) Text("⚠ $n: $why", color = C.coinFg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }

            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BioRow("Nome comune", sp.name)
                    BioRow("Nome scientifico", b.sci)
                    BioRow("Habitat", b.habitat)
                    BioRow("Dimensione adulta", b.size)
                    BioRow("Temperatura ideale", Units.range(b.tMin, b.tMax))
                    BioRow("pH", "%.1f – %.1f".format(b.phMin, b.phMax))
                    BioRow("Ossigenazione", b.o2Label + " (almeno ${(b.o2Min * 100).toInt()}% di saturazione)")
                    BioRow("Alimentazione", b.diet)
                    BioRow("Comportamento", b.behavior)
                    BioRow("Compatibilità", b.compat)
                    BioRow("Esigenze ambientali", b.env)
                    BioRow("Riproduzione", b.repro)
                    BioRow("Animazioni in vasca", b.anim)
                    val extra = buildList {
                        if (Trait.ALGAE in b.traits) add("Bruca le alghe: il vetro si sporca più piano")
                        if (Trait.SIFTER in b.traits) add("Rimesta la sabbia: l'acqua resta più pulita")
                        if (Trait.CLEANER in b.traits) add("Pulisce gli altri pesci")
                        if (Trait.CLOWN in b.traits) add("Cerca un'anemone (viva o decorativa) in cui vivere")
                        if (Trait.NO_BREED in b.traits) add("Non si riproduce in vasca")
                        if (Trait.SPLIT in b.traits) add("Si moltiplica dividendosi in due")
                        if (Trait.PREDATOR in b.traits) add("Predatore: mangia gli altri animali della sua acqua")
                        if (b.minL > 0) add("Vasca da almeno ${b.minL} litri")
                    }
                    if (extra.isNotEmpty()) BioRow("Nel gioco", extra.joinToString("\n") { "• $it" })
                }
            }
        }
    }
}

@Composable
private fun BioRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.width(118.dp), color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(value, Modifier.weight(1f), color = C.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
