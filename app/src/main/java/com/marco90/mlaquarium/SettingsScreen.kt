package com.marco90.mlaquarium

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    vm: GameViewModel,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro", tint = C.ink)
            }
            Text("Impostazioni", color = C.ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        }

        Section("Aspetto")
        Panel {
            Text("Tema", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text("Colori dell'interfaccia; la vasca resta uguale", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Come il telefono", vm.themeMode == 0) { vm.updateTheme(0) }
                ChoiceChip("Chiaro", vm.themeMode == 1) { vm.updateTheme(1) }
                ChoiceChip("Scuro", vm.themeMode == 2) { vm.updateTheme(2) }
            }
        }

        Section("Vasca")
        Panel {
            Text("Giorno e notte", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text("La luce della vasca", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Ora reale", vm.dayMode == 0) { vm.updateDayMode(0) }
                ChoiceChip("Sempre giorno", vm.dayMode == 1) { vm.updateDayMode(1) }
                ChoiceChip("Notte", vm.dayMode == 2) { vm.updateDayMode(2) }
            }
            Divider()
            Text("Termometro in vasca", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text("Attaccato al vetro: toccalo per cambiarlo, tienilo premuto per spostarlo", color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Digitale", vm.thermo == 0) { vm.updateThermo(0) }
                ChoiceChip("Analogico", vm.thermo == 1) { vm.updateThermo(1) }
                ChoiceChip("Nascosto", vm.thermo == 2) { vm.updateThermo(2) }
            }
            Divider()
            Toggle("Bolle e raggi di luce", "Effetti animati nell'acqua", vm.effects, vm::updateEffects)
            Divider()
            Toggle("Schermo sempre acceso", "Per guardare la vasca come un quadro", vm.keepScreenOn, vm::updateScreenOn)
        }

        Section("Gioco")
        Panel {
            Toggle("Riproduzione spontanea", "Le coppie felici depongono le uova da sole, ogni tanto", vm.autoBreed, vm::updateAutoBreed)
            Divider()
            Toggle("Ritmo rilassato", "Fame e sporco crescono a metà velocità", vm.relaxed, vm::updateRelaxed)
            Divider()
            Toggle("Il tempo passa ad app chiusa", "I pesci crescono e guadagnano anche quando non giochi (max 8 ore)", vm.offlineProgress, vm::updateOffline)
            Divider()
            Toggle("Vibrazione", "Piccolo tocco quando dai da mangiare o tocchi un pesce", vm.haptics, vm::updateHaptics)
            Divider()
            Toggle("Gradi Fahrenheit", "Altrimenti usa i gradi Celsius", vm.fahrenheit, vm::updateFahrenheit)
        }

        Section("Salvataggi")
        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Esporta backup", onExport, Modifier.weight(1f), container = C.chipBg, content = C.chipFg)
                PillButton("Importa backup", onImport, Modifier.weight(1f), container = C.chipBg, content = C.chipFg)
            }
            Text(
                "Il backup è un file .json con monete, vasche, pesci e arredi.",
                Modifier.padding(top = 8.dp), color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
            Divider()
            PillButton(
                "Nuova partita",
                { confirmReset = true },
                Modifier.fillMaxWidth(),
                container = C.sellBg,
                content = C.sellFg,
            )
        }

        Section("Info")
        Panel {
            Text("MLAquarium ${BuildInfo.VERSION}", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Parte delle MLapps · ${Catalog.all.size} specie · ${Catalog.decorAll.count { it.shop }} arredi · fino a ${Catalog.MAX_TANKS} vasche",
                color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Ricominciare da capo?") },
            text = { Text("Perdi monete, vasche, pesci e arredi. Se vuoi tenerli, esporta prima un backup.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    vm.newGame()
                    onBack()
                }) { Text("Ricomincia") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Annulla") } },
        )
    }
}

object BuildInfo {
    const val VERSION = "0.8.0"
}

@Composable
private fun Section(title: String) {
    Text(title, Modifier.padding(start = 4.dp, top = 4.dp), color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .padding(vertical = 12.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(C.track),
    )
}

@Composable
private fun Toggle(title: String, sub: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!value) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(sub, color = C.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Switch(
            checked = value,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = C.green,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = C.track,
                uncheckedBorderColor = C.track,
            ),
        )
    }
}
