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

    var game: Game = load()
        private set
    var tick by mutableIntStateOf(0)
        private set
    var toast by mutableStateOf<String?>(null)
        private set

    init {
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
        val dt = ((now - game.lastStepMs) / 1000f).coerceAtLeast(0f)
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
            game.lastStepMs = System.currentTimeMillis()
            save()
            tick++
            toast = "Backup ripristinato"
        } catch (e: Exception) {
            toast = "File di backup non valido"
        }
    }
}
