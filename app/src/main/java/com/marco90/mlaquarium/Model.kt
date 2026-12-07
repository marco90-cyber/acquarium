package com.marco90.mlaquarium

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class Temper(val label: String) {
    SOCIABLE("Socievole"),
    SHY("Timido"),
    TERRITORIAL("Territoriale"),
}

data class Species(
    val id: String,
    val name: String,
    val body: Long,
    val tail: Long,
    val price: Int,
    val rarity: Int,
    val temper: Temper,
    val stripe: Int = 0,
    val sizeFactor: Float = 1f,
    val inShop: Boolean = true,
)

data class Decor(val id: String, val name: String, val price: Int)

object Catalog {
    const val CAPACITY = 12
    const val ADULT_AGE = 300f
    const val EGG_TIME = 180f
    const val BREED_COST = 50
    const val CURE_COST = 25
    const val MAX_FILTER = 5

    val all = listOf(
        Species("neon", "Neon", 0xFF5CC8B8, 0xFF2E9C8D, 40, 1, Temper.SOCIABLE, 0, 0.7f),
        Species("pagliaccio", "Pagliaccio", 0xFFFF7A3D, 0xFFF0592A, 80, 1, Temper.SOCIABLE, 1, 1f),
        Species("chirurgo", "Chirurgo giallo", 0xFFFFC857, 0xFF3B6FB6, 90, 1, Temper.SHY, 2, 1.05f),
        Species("angelo", "Angelo", 0xFFE9E2B8, 0xFFC9BE82, 140, 2, Temper.SHY, 3, 1.15f),
        Species("betta", "Betta lilla", 0xFF8E7CC3, 0xFFB7A8E6, 220, 3, Temper.TERRITORIAL, 0, 1.1f),
        Species("rosa", "Corallo rosa", 0xFFE88AB8, 0xFFF4B6D2, 400, 3, Temper.SOCIABLE, 1, 1f, false),
    )

    val decorAll = listOf(
        Decor("pianta", "Pianta alta", 80),
        Decor("conchiglia", "Conchiglia", 60),
        Decor("tronco", "Tronco", 120),
        Decor("castello", "Castello", 350),
    )

    fun byId(id: String): Species = all.firstOrNull { it.id == id } ?: all[0]
}

class Fish(val id: Long, val speciesId: String) {
    var x = 0.1f + Random.nextFloat() * 0.8f
    var y = 0.1f + Random.nextFloat() * 0.7f
    var tx = x
    var ty = y
    var vx = 0f
    var vy = 0f
    var facing = 1f
    var pause = 0f
    var happiness = 0.8f
    var health = 1f
    var hunger = 0.2f
    var age = 0f
    var favorite = false
    var sick = false
    val phase = Random.nextFloat()

    val species: Species get() = Catalog.byId(speciesId)
    val adult: Boolean get() = age >= Catalog.ADULT_AGE
}

class Egg(val speciesId: String, var remaining: Float)

class Game {
    var coins = 300
    val fish = mutableListOf<Fish>()
    val eggs = mutableListOf<Egg>()
    val discovered = mutableSetOf<String>()
    val decor = mutableSetOf<String>()
    val claimed = mutableSetOf<String>()
    var pollution = 0.1f
    var glass = 0.1f
    var filter = 1
    var coinFrac = 0f
    var nextId = 1L
    var lastStepMs = System.currentTimeMillis()
    var day = LocalDate.now().toString()
    var mFeed = 0
    var mClean = 0
    var mHatch = 0
    var eventTimer = 600f
    val events = ArrayList<String>()

    fun quality(): Float = (1f - (pollution * 0.9f + glass * 0.1f)).coerceIn(0f, 1f)
    fun plants(): Int = if ("pianta" in decor) 3 else 0

    fun addFish(speciesId: String, adult: Boolean): Fish {
        val f = Fish(nextId++, speciesId)
        f.age = if (adult) Catalog.ADULT_AGE + 60f else 0f
        f.tx = f.x
        f.ty = f.y
        fish.add(f)
        discovered.add(speciesId)
        return f
    }

    /** Avanza la simulazione di dt secondi di gioco. */
    fun step(dt: Float, offline: Boolean) {
        val n = fish.size
        val territorial = fish.count { it.species.temper == Temper.TERRITORIAL }
        var income = 0f
        for (f in fish) {
            f.age += dt
            f.hunger = min(1f, f.hunger + dt / 2400f)
            var target = 1f - f.hunger * 0.5f - pollution * 0.8f - glass * 0.1f
            if (n > Catalog.CAPACITY) target -= 0.2f
            when (f.species.temper) {
                Temper.TERRITORIAL -> if (territorial > 1) target -= 0.25f
                Temper.SHY -> if (n > 8) target -= 0.15f
                Temper.SOCIABLE -> if (fish.count { it.speciesId == f.speciesId } < 2) target -= 0.1f
            }
            if (f.sick) target -= 0.3f
            target = target.coerceIn(0f, 1f)
            f.happiness += (target - f.happiness) * min(1f, dt * 0.02f)
            if (!f.sick) {
                val risk = max(0f, pollution - 0.5f) + max(0f, f.hunger - 0.8f)
                if (risk > 0f && Random.nextFloat() < risk * dt * 0.0004f) f.sick = true
                f.health = min(1f, f.health + dt * 0.0003f)
            } else {
                f.health = max(0.15f, f.health - dt * 0.0002f)
            }
            val grown = if (f.adult) 1f else 0.3f
            income += f.happiness * 0.004f * (1 + f.species.rarity) * grown
        }

        pollution += (n * 0.0000025f * (1f + glass * 0.5f) - filter * 0.000004f - plants() * 0.0000025f) * dt
        pollution = pollution.coerceIn(0f, 1f)
        glass = min(1f, glass + dt * 0.00002f)

        coinFrac += income * dt
        if (coinFrac >= 1f) {
            val whole = coinFrac.toInt()
            coins += whole
            coinFrac -= whole
        }

        val iter = eggs.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            e.remaining -= dt
            if (e.remaining <= 0f) {
                iter.remove()
                val baby = addFish(e.speciesId, false)
                baby.hunger = 0.2f
                mHatch++
                events.add("È nato un pesciolino: ${baby.species.name}!")
            }
        }

        eventTimer -= dt
        if (eventTimer <= 0f) {
            eventTimer = 900f + Random.nextFloat() * 900f
            if (n > 0 && !offline) {
                val tip = 20 + Random.nextInt(60)
                coins += tip
                events.add("Un visitatore ha lasciato $tip monete")
            }
        }
    }

    /** Avanza di dt secondi a blocchi, per recuperare il tempo passato a app chiusa. */
    fun advance(seconds: Float) {
        var left = min(seconds, 8f * 3600f)
        val offline = left > 5f
        while (left > 0f) {
            val d = min(30f, left)
            step(d, offline)
            left -= d
        }
    }

    fun checkDay() {
        val today = LocalDate.now().toString()
        if (today != day) {
            day = today
            mFeed = 0
            mClean = 0
            mHatch = 0
            claimed.clear()
        }
    }

    fun feed() {
        if (fish.isEmpty()) return
        for (f in fish) f.hunger = max(0f, f.hunger - 0.7f)
        pollution = min(1f, pollution + 0.004f * fish.size)
        mFeed++
    }

    fun clean() {
        glass = 0f
        mClean++
    }

    fun changeWater() {
        pollution *= 0.75f
    }

    fun buyFish(id: String): Boolean {
        val sp = Catalog.byId(id)
        if (fish.size >= Catalog.CAPACITY) {
            events.add("La vasca è piena")
            return false
        }
        if (coins < sp.price) {
            events.add("Monete insufficienti")
            return false
        }
        coins -= sp.price
        addFish(id, true)
        return true
    }

    fun buyDecor(id: String): Boolean {
        val d = Catalog.decorAll.first { it.id == id }
        if (id in decor) return false
        if (coins < d.price) {
            events.add("Monete insufficienti")
            return false
        }
        coins -= d.price
        decor.add(id)
        return true
    }

    fun filterCost(): Int = 200 * filter

    fun upgradeFilter(): Boolean {
        if (filter >= Catalog.MAX_FILTER) return false
        if (coins < filterCost()) {
            events.add("Monete insufficienti")
            return false
        }
        coins -= filterCost()
        filter++
        return true
    }

    fun sellPrice(f: Fish): Int {
        val q = 0.4f + 0.4f * f.happiness + 0.2f * f.health
        val grown = if (f.adult) 1f else 0.5f
        return (f.species.price * q * grown).toInt()
    }

    fun sell(f: Fish) {
        if (f.favorite) return
        coins += sellPrice(f)
        fish.remove(f)
    }

    fun cure(f: Fish) {
        if (!f.sick) return
        if (coins < Catalog.CURE_COST) {
            events.add("Monete insufficienti")
            return
        }
        coins -= Catalog.CURE_COST
        f.sick = false
        f.health = 0.7f
    }

    fun canBreed(a: Fish?, b: Fish?): Boolean {
        if (a == null || b == null || a.id == b.id) return false
        return a.adult && b.adult && !a.sick && !b.sick && eggs.size < 3 && coins >= Catalog.BREED_COST
    }

    fun startBreeding(a: Fish, b: Fish) {
        if (!canBreed(a, b)) return
        coins -= Catalog.BREED_COST
        val child = if (Random.nextFloat() < 0.08f) "rosa" else if (Random.nextBoolean()) a.speciesId else b.speciesId
        eggs.add(Egg(child, Catalog.EGG_TIME))
    }

    fun claim(id: String, progress: Int, target: Int, reward: Int) {
        if (progress >= target && id !in claimed) {
            claimed.add(id)
            coins += reward
        }
    }

    fun toJson(): String {
        val o = JSONObject()
        o.put("coins", coins)
        o.put("pollution", pollution.toDouble())
        o.put("glass", glass.toDouble())
        o.put("filter", filter)
        o.put("coinFrac", coinFrac.toDouble())
        o.put("nextId", nextId)
        o.put("lastStepMs", lastStepMs)
        o.put("day", day)
        o.put("mFeed", mFeed)
        o.put("mClean", mClean)
        o.put("mHatch", mHatch)
        o.put("eventTimer", eventTimer.toDouble())
        o.put("discovered", JSONArray(discovered.toList()))
        o.put("decor", JSONArray(decor.toList()))
        o.put("claimed", JSONArray(claimed.toList()))
        val fa = JSONArray()
        for (f in fish) {
            val j = JSONObject()
            j.put("id", f.id)
            j.put("sp", f.speciesId)
            j.put("x", f.x.toDouble())
            j.put("y", f.y.toDouble())
            j.put("happy", f.happiness.toDouble())
            j.put("health", f.health.toDouble())
            j.put("hunger", f.hunger.toDouble())
            j.put("age", f.age.toDouble())
            j.put("fav", f.favorite)
            j.put("sick", f.sick)
            fa.put(j)
        }
        o.put("fish", fa)
        val ea = JSONArray()
        for (e in eggs) {
            val j = JSONObject()
            j.put("sp", e.speciesId)
            j.put("rem", e.remaining.toDouble())
            ea.put(j)
        }
        o.put("eggs", ea)
        return o.toString()
    }

    companion object {
        fun newGame(): Game {
            val g = Game()
            g.addFish("pagliaccio", true)
            g.addFish("pagliaccio", true)
            g.addFish("neon", true)
            return g
        }

        private fun strings(a: JSONArray?): List<String> {
            if (a == null) return emptyList()
            return (0 until a.length()).map { a.getString(it) }
        }

        fun fromJson(s: String): Game {
            val o = JSONObject(s)
            val g = Game()
            g.coins = o.optInt("coins", 300)
            g.pollution = o.optDouble("pollution", 0.1).toFloat()
            g.glass = o.optDouble("glass", 0.1).toFloat()
            g.filter = o.optInt("filter", 1)
            g.coinFrac = o.optDouble("coinFrac", 0.0).toFloat()
            g.nextId = o.optLong("nextId", 1L)
            g.lastStepMs = o.optLong("lastStepMs", System.currentTimeMillis())
            g.day = o.optString("day", g.day)
            g.mFeed = o.optInt("mFeed", 0)
            g.mClean = o.optInt("mClean", 0)
            g.mHatch = o.optInt("mHatch", 0)
            g.eventTimer = o.optDouble("eventTimer", 600.0).toFloat()
            g.discovered.addAll(strings(o.optJSONArray("discovered")))
            g.decor.addAll(strings(o.optJSONArray("decor")))
            g.claimed.addAll(strings(o.optJSONArray("claimed")))
            val fa = o.optJSONArray("fish")
            if (fa != null) {
                for (i in 0 until fa.length()) {
                    val j = fa.getJSONObject(i)
                    val f = Fish(j.getLong("id"), j.getString("sp"))
                    f.x = j.optDouble("x", 0.5).toFloat()
                    f.y = j.optDouble("y", 0.4).toFloat()
                    f.tx = f.x
                    f.ty = f.y
                    f.happiness = j.optDouble("happy", 0.8).toFloat()
                    f.health = j.optDouble("health", 1.0).toFloat()
                    f.hunger = j.optDouble("hunger", 0.2).toFloat()
                    f.age = j.optDouble("age", 0.0).toFloat()
                    f.favorite = j.optBoolean("fav", false)
                    f.sick = j.optBoolean("sick", false)
                    g.fish.add(f)
                }
            }
            val ea = o.optJSONArray("eggs")
            if (ea != null) {
                for (i in 0 until ea.length()) {
                    val j = ea.getJSONObject(i)
                    g.eggs.add(Egg(j.getString("sp"), j.optDouble("rem", 60.0).toFloat()))
                }
            }
            return g
        }
    }
}
