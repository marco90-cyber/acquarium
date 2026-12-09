package com.marco90.mlaquarium

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("mlaquarium", 0)

    // ---------------------------------------------------------------- impostazioni
    /** 0 = segue l'ora reale, 1 = sempre giorno, 2 = sempre notte. */
    var dayMode by mutableIntStateOf(prefs.getInt("set_dayMode", 0))
        private set
    var effects by mutableStateOf(prefs.getBoolean("set_effects", true))
        private set
    var haptics by mutableStateOf(prefs.getBoolean("set_haptics", true))
        private set
    var offlineProgress by mutableStateOf(prefs.getBoolean("set_offline", true))
        private set
    var relaxed by mutableStateOf(prefs.getBoolean("set_relaxed", false))
        private set
    var fahrenheit by mutableStateOf(prefs.getBoolean("set_fahrenheit", false))
        private set
    var keepScreenOn by mutableStateOf(prefs.getBoolean("set_screenOn", false))
        private set
    var autoBreed by mutableStateOf(prefs.getBoolean("set_autoBreed", true))
        private set
    /** Tema dell'interfaccia: 0 come il telefono, 1 chiaro, 2 scuro. */
    var themeMode by mutableIntStateOf(prefs.getInt("set_theme", 0))
        private set
    fun updateTheme(v: Int) { themeMode = v; prefs.edit().putInt("set_theme", v).apply() }

    /** Termometro in vasca: 0 digitale, 1 analogico, 2 nascosto. */
    var thermo by mutableIntStateOf(prefs.getInt("set_thermo", 0))
        private set

    /** Posizione del termometro sul vetro (0..1 in larghezza e altezza). */
    var thermoX by mutableStateOf(prefs.getFloat("set_thermoX", 0f))
        private set
    var thermoY by mutableStateOf(prefs.getFloat("set_thermoY", 0.4f))
        private set

    fun moveThermo(x: Float, y: Float) {
        thermoX = x.coerceIn(0f, 1f)
        thermoY = y.coerceIn(0f, 1f)
        prefs.edit().putFloat("set_thermoX", thermoX).putFloat("set_thermoY", thermoY).apply()
    }

    fun updateThermo(v: Int) { thermo = v; prefs.edit().putInt("set_thermo", v).apply() }

    fun updateAutoBreed(v: Boolean) {
        autoBreed = v
        game.autoBreed = v
        prefs.edit().putBoolean("set_autoBreed", v).apply()
    }

    fun updateDayMode(v: Int) { dayMode = v; prefs.edit().putInt("set_dayMode", v).apply() }
    fun updateEffects(v: Boolean) { effects = v; prefs.edit().putBoolean("set_effects", v).apply() }
    fun updateHaptics(v: Boolean) { haptics = v; prefs.edit().putBoolean("set_haptics", v).apply() }
    fun updateOffline(v: Boolean) { offlineProgress = v; prefs.edit().putBoolean("set_offline", v).apply() }
    fun updateRelaxed(v: Boolean) {
        relaxed = v
        game.pace = if (v) 0.5f else 1f
        prefs.edit().putBoolean("set_relaxed", v).apply()
    }
    fun updateFahrenheit(v: Boolean) { fahrenheit = v; Units.fahrenheit = v; prefs.edit().putBoolean("set_fahrenheit", v).apply() }
    fun updateScreenOn(v: Boolean) { keepScreenOn = v; prefs.edit().putBoolean("set_screenOn", v).apply() }

    fun night(): Float = when (dayMode) {
        1 -> 0f
        2 -> 1f
        else -> nightAmount(currentHour())
    }

    fun temp(c: Float): String = Units.t(c)

    // ---------------------------------------------------------------- partita
    var game: Game = load()
        private set
    var tick by mutableIntStateOf(0)
        private set
    var toast by mutableStateOf<String?>(null)
        private set

    init {
        Units.fahrenheit = fahrenheit
        game.pace = if (relaxed) 0.5f else 1f
        game.autoBreed = autoBreed
        tickNow()
        viewModelScope.launch {
            var n = 0
            while (true) {
                delay(1000)
                tickNow()
                n++
                if (n % 10 == 0) save()
            }
        }
    }

    private fun load(): Game {
        val s = prefs.getString("game", null) ?: return Game.newGame()
        return try {
            Game.fromJson(s)
        } catch (e: Exception) {
            Game.newGame()
        }
    }

    /** Aggiorna la simulazione usando l'orologio reale (copre anche il tempo ad app chiusa). */
    fun tickNow() {
        val now = System.currentTimeMillis()
        var dt = ((now - game.lastStepMs) / 1000f).coerceAtLeast(0f)
        if (!offlineProgress && dt > 5f) dt = 1f
        game.lastStepMs = now
        if (dt > 0f) game.advance(dt)
        game.checkDay()
        drain()
        tick++
    }

    private fun drain() {
        if (game.events.isNotEmpty()) {
            toast = game.events.last()
            game.events.clear()
        }
    }

    fun act(block: Game.() -> Unit) {
        game.block()
        drain()
        tick++
        save()
    }

    fun clearToast() {
        toast = null
    }

    fun save() {
        prefs.edit().putString("game", game.toJson()).apply()
    }

    fun newGame() {
        game = Game.newGame()
        game.pace = if (relaxed) 0.5f else 1f
        game.autoBreed = autoBreed
        save()
        tick++
        toast = "Nuova partita iniziata"
    }

    fun exportTo(uri: Uri) {
        try {
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
                it.write(game.toJson().toByteArray())
            }
            toast = "Backup salvato"
        } catch (e: Exception) {
            toast = "Impossibile salvare il backup"
        }
    }

    fun importFrom(uri: Uri) {
        try {
            val text = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: return
            game = Game.fromJson(text)
            game.pace = if (relaxed) 0.5f else 1f
        game.autoBreed = autoBreed
            game.lastStepMs = System.currentTimeMillis()
            save()
            tick++
            toast = "Backup ripristinato"
        } catch (e: Exception) {
            toast = "File di backup non valido"
        }
    }
}
