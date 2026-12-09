package com.marco90.mlaquarium

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Stati del comportamento di un pesce. */
object Mode {
    const val EXPLORE = 0
    const val FORAGE = 1
    const val REST = 2
    const val SHELTER = 3
    const val DEFEND = 4
    const val HUNT = 5
    const val MINGLE = 6
    const val FLEE = 7
}

private val nocturnal = setOf("pleco", "ancistrus", "cpo", "polpo", "squalo_bambu")
private val plantLovers = setOf(
    "neon", "danio", "rasbora", "zanzara", "guppy", "platy", "betta", "gourami", "ramirezi", "angelo", "discus", "arcobaleno",
)
private val reefLovers = setOf("damigella", "farfalla", "idolo", "fiamma", "ghiozzo_neon", "mandarino", "chirurgo", "viola", "clarkii")

/** Un rifugio: una pianta, un sasso o un arredo dove i pesci si nascondono e dormono. */
private class Spot(val x: Float, val y: Float, val plant: Boolean)

private fun spotsOf(tank: Tank, lo: Float, hi: Float): List<Spot> {
    val out = ArrayList<Spot>()
    out.add(Spot(0.14f, 0.8f, true))
    out.add(Spot(0.29f, 0.92f, false))
    out.add(Spot(0.385f, 0.93f, false))
    for (p in tank.decor) {
        val d = p.def ?: continue
        if (p.id == "anemone" || p.id == "stella") continue
        out.add(Spot(p.x, (toFishY(p.base) - 0.08f).coerceIn(0.45f, 0.93f), d.plant > 0))
    }
    return out.filter { it.x in lo..hi }
}

/** Probabilità di mettersi a riposare: i diurni la notte, i notturni di giorno. */
internal fun restChance(sp: Species, night: Float): Float {
    if (sp.id in nocturnal) return 0.45f * (1f - night) * (1f - night)
    return ((night - 0.4f) / 0.5f).coerceIn(0f, 1f) * 0.95f
}

private fun activity(sp: Species, night: Float): Float =
    if (sp.id in nocturnal) 0.6f + 0.4f * night else 1f - 0.5f * night

private fun speedMul(sp: Species): Float {
    var m = when (sp.shape) {
        Shape.SLIM -> 1.25f
        Shape.TALL -> 0.8f
        Shape.ROUND -> 0.9f
        Shape.FLAT -> 0.85f
        Shape.HORSE -> 0.35f
        Shape.SHARK -> 1.3f
        else -> 1f
    }
    if (sp.has(Trait.SCHOOL)) m *= 1.1f
    if (sp.temper == Temper.SHY) m *= 0.9f
    if (sp.bottom) m *= 0.7f
    return m
}

private fun bodyLen(f: Fish): Float {
    val grow = if (f.adult) 1f else 0.5f + 0.5f * (f.age / Catalog.ADULT_AGE)
    return 0.075f * f.species.lengthScale * f.sizeGene * grow
}

private fun dist(a: Fish, b: Fish): Float = hypot(a.x - b.x, (a.y - b.y) * 0.75f)

/** Direzione di disegno: il pesce si gira piano piano mostrando prima il fianco stretto. */
internal fun visualFacing(f: Fish): Float {
    val sign = if (f.facing > 0f) 1f else -1f
    return if (abs(f.turn) < 0.16f) 0.16f * sign else f.turn
}

private fun goShelter(f: Fish, spots: List<Spot>, awayX: Float, awayY: Float, lo: Float, hi: Float) {
    val best = spots.maxByOrNull { hypot(it.x - awayX, it.y - awayY) * (if (it.plant) 1.2f else 1f) + Random.nextFloat() * 0.1f }
    if (best != null) {
        f.tx = (best.x + (Random.nextFloat() - 0.5f) * 0.05f).coerceIn(lo, hi)
        f.ty = (best.y - Random.nextFloat() * 0.08f).coerceIn(0.05f, 0.95f)
    } else {
        f.tx = (f.x + (f.x - awayX) * 1.5f).coerceIn(lo, hi)
        f.ty = (f.y + 0.3f).coerceIn(0.05f, 0.95f)
    }
}

private fun forageStep(f: Fish, spots: List<Spot>, lo: Float, hi: Float) {
    val sp = f.species
    if (sp.bottom) {
        f.tx = (f.x + (Random.nextFloat() - 0.5f) * 0.3f).coerceIn(lo, hi)
        f.ty = 0.86f + Random.nextFloat() * 0.08f
    } else {
        val s = spots.filter { it.plant }.randomOrNull() ?: spots.randomOrNull()
        if (s != null) {
            f.tx = (s.x + (Random.nextFloat() - 0.5f) * 0.08f).coerceIn(lo, hi)
            f.ty = (s.y - Random.nextFloat() * 0.18f).coerceIn(0.05f, 0.93f)
        } else {
            f.tx = lo + Random.nextFloat() * (hi - lo)
            f.ty = 0.05f
        }
    }
}

/** Sceglie la prossima cosa da fare: riposo, rifugio, caccia, cibo, compagnia o semplice esplorazione. */
private fun choose(tank: Tank, f: Fish, night: Float, lo: Float, hi: Float, mates: List<Fish>, others: List<Fish>) {
    val sp = f.species
    val spots = spotsOf(tank, lo, hi)
    f.mode = Mode.EXPLORE
    f.pause = 0f
    f.chase = 0L

    // ---- territorio: la tana è il posto da difendere
    if (sp.temper == Temper.TERRITORIAL && (f.homeX !in lo..hi)) {
        val s = spots.randomOrNull()
        f.homeX = s?.x ?: (lo + Random.nextFloat() * (hi - lo))
        f.homeY = ((s?.y ?: 0.85f) - 0.1f).coerceIn(0.2f, 0.9f)
    }

    // ---- riposo (ciclo giorno/notte)
    if (Random.nextFloat() < restChance(sp, night)) {
        val s = (if (sp.temper == Temper.SHY || sp.id in plantLovers) spots.filter { it.plant } else spots).randomOrNull() ?: spots.randomOrNull()
        val cx = if (mates.isNotEmpty() && sp.has(Trait.SCHOOL)) mates.map { it.x }.average().toFloat() else s?.x ?: (lo + Random.nextFloat() * (hi - lo))
        f.mode = Mode.REST
        f.modeT = 10f + Random.nextFloat() * 25f
        f.tx = (cx + (Random.nextFloat() - 0.5f) * 0.06f).coerceIn(lo, hi)
        f.ty = when {
            sp.bottom -> 0.9f
            s != null -> (s.y - Random.nextFloat() * 0.12f).coerceIn(0.1f, 0.93f)
            else -> 0.8f
        }
        return
    }

    // ---- timidi: dopo uno spavento restano nascosti
    if (f.hideT > 0f && sp.temper == Temper.SHY) {
        f.mode = Mode.SHELTER
        f.modeT = f.hideT
        goShelter(f, spots, f.x, f.y - 0.3f, lo, hi)
        return
    }

    // ---- predatori: ogni tanto inseguono una preda più piccola (senza mai prenderla)
    if (sp.has(Trait.PREDATOR) && f.cool <= 0f && Random.nextFloat() < 0.35f) {
        val prey = others.filter { !it.species.has(Trait.PREDATOR) && bodyLen(it) < bodyLen(f) * 0.9f }.minByOrNull { dist(f, it) }
        if (prey != null && dist(f, prey) < 0.5f) {
            f.mode = Mode.HUNT
            f.chase = prey.id
            f.modeT = 5f
            return
        }
    }

    // ---- curiosità verso il punto dove si è toccato il vetro
    if (f.curT > 0f && Random.nextFloat() < 0.6f) {
        f.tx = f.curX.coerceIn(lo, hi)
        f.ty = f.curY.coerceIn(0.05f, 0.9f)
        f.curT = 0f
        f.pause = 0.8f
        return
    }

    // ---- cibo: i fondali si razzolano, gli altri beccano le piante
    if (!sp.has(Trait.GLASS) && sp.shape != Shape.HORSE && (f.hunger > 0.45f && Random.nextFloat() < 0.5f || Random.nextFloat() < 0.12f)) {
        f.mode = Mode.FORAGE
        f.forageLeft = 2 + Random.nextInt(3)
        forageStep(f, spots, lo, hi)
        return
    }

    // ---- compagnia: i socievoli ogni tanto seguono un'altra specie compatibile
    if (sp.temper == Temper.SOCIABLE && !sp.has(Trait.SCHOOL) && !sp.has(Trait.PREDATOR) && Random.nextFloat() < 0.18f) {
        val pal = others.filter {
            it.speciesId != f.speciesId && it.species.temper == Temper.SOCIABLE && !it.species.has(Trait.PREDATOR) &&
                it.species.lengthScale / sp.lengthScale in 0.6f..1.7f && it.mode != Mode.REST
        }.randomOrNull()
        if (pal != null) {
            f.mode = Mode.MINGLE
            f.chase = pal.id
            f.modeT = 6f + Random.nextFloat() * 6f
            return
        }
    }

    // ---- esplorazione
    val meanX = if (mates.isEmpty()) 0.5f else mates.map { it.x }.average().toFloat()
    val meanY = if (mates.isEmpty()) 0.4f else mates.map { it.y }.average().toFloat()
    f.pause = Random.nextFloat() * when {
        sp.shape == Shape.HORSE -> 5f
        sp.has(Trait.GLASS) -> 7f
        sp.has(Trait.SCHOOL) -> 0.8f
        sp.shape == Shape.SHARK -> 0.3f
        else -> 2.5f
    }
    var nx = lo + 0.04f + Random.nextFloat() * (hi - lo - 0.08f)
    var ny = when {
        sp.bottom -> 0.82f + Random.nextFloat() * 0.12f
        sp.temper == Temper.SHY -> 0.45f + Random.nextFloat() * 0.45f
        sp.has(Trait.SCHOOL) || sp.shape == Shape.SLIM -> 0.12f + Random.nextFloat() * 0.6f
        else -> 0.08f + Random.nextFloat() * 0.8f
    }
    if (sp.temper == Temper.SOCIABLE && mates.isNotEmpty()) nx = 0.5f * nx + 0.5f * meanX
    // pesci di piante o di scogliera: restano vicino al loro ambiente
    val habitat = when {
        sp.id in plantLovers -> spots.filter { it.plant }
        sp.id in reefLovers -> spots.filter { !it.plant }
        else -> emptyList()
    }
    if (habitat.isNotEmpty() && Random.nextFloat() < 0.65f) {
        val s = habitat.random()
        nx = s.x + (Random.nextFloat() - 0.5f) * 0.12f
        ny = s.y - Random.nextFloat() * 0.3f
    } else if (sp.temper == Temper.SHY && spots.isNotEmpty() && Random.nextFloat() < 0.55f) {
        val s = spots.random()
        nx = s.x + (Random.nextFloat() - 0.5f) * 0.1f
        ny = s.y - Random.nextFloat() * 0.25f
    }
    // territoriali: girano intorno alla tana
    if (sp.temper == Temper.TERRITORIAL) {
        nx = f.homeX + (Random.nextFloat() - 0.5f) * 0.36f
        ny = f.homeY + (Random.nextFloat() - 0.5f) * 0.3f
    }
    if (sp.has(Trait.SCHOOL) && mates.isNotEmpty()) ny = (meanY + (Random.nextFloat() - 0.5f) * 0.2f).coerceIn(0.06f, 0.9f)
    if (sp.has(Trait.AIR) && Random.nextFloat() < 0.07f) {
        ny = 0.03f
        f.dash = 3f
        f.pause = 0f
    }
    if (sp.has(Trait.GLASS) && Random.nextFloat() < 0.35f) ny = 0.15f + Random.nextFloat() * 0.75f
    if (sp.has(Trait.CLOWN)) {
        val host = hostOf(tank, f)
        if (host != null && Random.nextFloat() < 0.75f) {
            nx = host.first + (Random.nextFloat() - 0.5f) * 0.1f
            ny = host.second + (Random.nextFloat() - 0.5f) * 0.08f
        }
    }
    if (sp.has(Trait.CLEANER) && Random.nextFloat() < 0.35f) {
        val client = tank.fish.filter { it.species.isFish && !it.species.has(Trait.CLEANER) && tank.sameSide(it, f) }.randomOrNull()
        if (client != null) { f.cleanId = client.id; f.cleanT = 0f }
    }
    f.tx = nx.coerceIn(lo, hi)
    f.ty = ny.coerceIn(0.03f, 0.95f)
}

/**
 * Un passo di nuoto di un pesce: stati (riposo, rifugio, caccia, difesa…), branco, distanze,
 * ostacoli, accelerazione e virate morbide, coda e pinne in base alla velocità.
 */
internal fun swimFish(tank: Tank, f: Fish, dt: Float, night: Float, lo: Float, hi: Float, maxY: Float, eating: Boolean) {
    val sp = f.species
    f.clock += dt
    if (f.cool > 0f) f.cool -= dt
    if (f.hideT > 0f) f.hideT -= dt
    if (f.peck > 0f) f.peck -= dt
    if (f.curT > 0f) f.curT -= dt
    if (f.modeT > 0f) f.modeT -= dt

    val mates = ArrayList<Fish>()
    val others = ArrayList<Fish>()
    for (o in tank.fish) {
        if (o === f || !o.species.isFish || !tank.sameSide(o, f)) continue
        others.add(o)
        if (o.speciesId == f.speciesId) mates.add(o)
    }
    val spots = spotsOf(tank, lo, hi)

    // ---- reazioni
    if (eating) {
        f.mode = Mode.EXPLORE
        f.modeT = 0f
    } else if (f.scare > 0f) {
        f.mode = Mode.FLEE
        if (sp.temper == Temper.SHY) f.hideT = maxOf(f.hideT, 7f)
    } else if (f.mode == Mode.FLEE) {
        f.mode = Mode.EXPLORE
        f.modeT = 0f
        f.pause = 0f
        if (sp.temper == Temper.SHY) {
            f.mode = Mode.SHELTER
            f.modeT = 6f
            goShelter(f, spots, f.x, f.y - 0.3f, lo, hi)
        } else {
            f.tx = f.x; f.ty = f.y; f.pause = 0.5f
        }
    }

    // minaccia: i predatori e i territoriali grossi mettono in fuga i timidi e le prede
    var threat: Fish? = null
    var td = 0.22f
    if (!sp.has(Trait.PREDATOR) && f.scare <= 0f) {
        for (o in others) {
            val scary = o.species.has(Trait.PREDATOR) ||
                (sp.temper == Temper.SHY && o.species.temper == Temper.TERRITORIAL && bodyLen(o) >= bodyLen(f) * 0.9f)
            if (!scary || o.mode == Mode.REST) continue
            val d = dist(f, o)
            if (d < td) { td = d; threat = o }
        }
    }
    if (threat != null && f.mode != Mode.FLEE && (f.mode != Mode.SHELTER || f.modeT < 1f)) {
        f.mode = Mode.SHELTER
        f.modeT = 4f
        f.pause = 0f
        goShelter(f, spots, threat.x, threat.y, lo, hi)
    }

    // territoriali: scacciano chi entra nella tana
    if (sp.temper == Temper.TERRITORIAL && (f.mode == Mode.EXPLORE || f.mode == Mode.FORAGE) && f.cool <= 0f && f.scare <= 0f && f.homeX in lo..hi) {
        val intruder = others.firstOrNull {
            hypot(it.x - f.homeX, (it.y - f.homeY) * 0.75f) < 0.16f && bodyLen(it) > bodyLen(f) * 0.5f && it.mode != Mode.REST
        }
        if (intruder != null) {
            f.mode = Mode.DEFEND
            f.chase = intruder.id
            f.modeT = 3.5f
            f.pause = 0f
        }
    }

    // ---- decisioni a tempo scaduto
    val timed = f.mode == Mode.REST || f.mode == Mode.SHELTER || f.mode == Mode.DEFEND || f.mode == Mode.HUNT || f.mode == Mode.MINGLE
    if (timed && f.modeT <= 0f && f.pause <= 0f) {
        if (f.mode == Mode.DEFEND || f.mode == Mode.HUNT) f.cool = 6f + Random.nextFloat() * 5f
        f.tx = f.x; f.ty = f.y
        choose(tank, f, night, lo, hi, mates, others)
    }

    // ---- bersagli che si muovono (inseguimento, compagnia, branco)
    var follower = false
    if (f.mode == Mode.DEFEND || f.mode == Mode.HUNT || f.mode == Mode.MINGLE) {
        val target = others.firstOrNull { it.id == f.chase }
        if (target == null) {
            f.mode = Mode.EXPLORE
            f.modeT = 0f
        } else {
            f.pause = 0f
            val close = dist(f, target) < 0.06f
            if (f.mode == Mode.MINGLE) {
                f.tx = (target.x - target.facing * 0.07f).coerceIn(lo, hi)
                f.ty = (target.y + 0.02f).coerceIn(0.05f, 0.93f)
            } else if (close) {
                // la preda o l'intruso scappa; l'inseguitore si ferma a riprendere fiato
                target.scare = maxOf(target.scare, if (f.mode == Mode.DEFEND) 0.9f else 1.2f)
                target.tx = (target.x + (if (target.x >= f.x) 0.25f else -0.25f)).coerceIn(lo, hi)
                target.ty = target.y
                target.pause = 0f
                val wasDefend = f.mode == Mode.DEFEND
                f.cool = 7f
                f.mode = Mode.EXPLORE
                f.modeT = 0f
                f.pause = 1f
                f.tx = if (wasDefend && f.homeX in lo..hi) f.homeX else f.x
                f.ty = if (wasDefend && f.homeX in lo..hi) f.homeY else f.y
            } else {
                f.tx = target.x.coerceIn(lo, hi)
                f.ty = target.y.coerceIn(0.05f, 0.93f)
            }
        }
    } else if (sp.has(Trait.SCHOOL) && mates.isNotEmpty() && f.scare <= 0f && !eating && restChance(sp, night) < 0.5f &&
        (f.mode == Mode.EXPLORE || f.mode == Mode.FORAGE)
    ) {
        // il branco segue il capobranco (il compagno con il numero più basso)
        val leader = mates.minByOrNull { it.id }!!
        if (leader.id < f.id && leader.mode != Mode.REST) {
            follower = true
            f.mode = Mode.EXPLORE
            f.pause = 0f
            f.tx = (leader.x + (f.phase - 0.5f) * 0.14f).coerceIn(lo, hi)
            f.ty = (leader.y + (((f.phase * 7f) % 1f) - 0.5f) * 0.12f).coerceIn(0.05f, 0.93f)
        }
    }

    // ---- arrivo al bersaglio
    val dx0 = f.tx - f.x
    val dy0 = f.ty - f.y
    val dTarget = hypot(dx0, dy0)
    val arrived = dTarget < 0.03f
    if (!follower && arrived && f.pause <= 0f && !eating && f.cleanId == 0L && f.scare <= 0f) {
        when (f.mode) {
            Mode.EXPLORE -> choose(tank, f, night, lo, hi, mates, others)
            Mode.FORAGE -> {
                f.peck = 1.0f
                f.pause = 1.0f
                f.forageLeft--
                if (f.forageLeft <= 0) f.mode = Mode.EXPLORE else forageStep(f, spots, lo, hi)
            }
            Mode.REST, Mode.SHELTER -> f.pause = min(5f, maxOf(1f, f.modeT))
            else -> {}
        }
    }
    if (f.pause > 0f) f.pause -= dt

    // ---- velocità desiderata
    val resting = f.mode == Mode.REST && arrived
    var maxSp = (0.05f + f.phase * 0.03f) * speedMul(sp) * activity(sp, night)
    if (f.sick) maxSp *= 0.5f
    if (eating) maxSp *= 2.4f
    if (f.dash > 0f) maxSp *= 3f
    if (f.cleanId != 0L) maxSp *= 1.6f
    when (f.mode) {
        Mode.FLEE -> maxSp *= 3.8f
        Mode.DEFEND -> maxSp *= 2.2f
        Mode.HUNT -> maxSp *= 2.4f
        Mode.SHELTER -> maxSp *= 1.8f
        Mode.REST -> maxSp *= 0.45f
        Mode.MINGLE -> maxSp *= 1.1f
        else -> {}
    }
    if (follower) maxSp *= (0.7f + dTarget * 4f).coerceIn(0.7f, 1.8f)
    val ref = 0.06f

    var dvx = 0f
    var dvy = 0f
    if (f.pause <= 0f && dTarget > 0.004f && !resting) {
        val rush = eating || f.mode == Mode.FLEE || f.mode == Mode.DEFEND || f.mode == Mode.HUNT
        val arrive = if (rush) 1f else (dTarget / 0.12f).coerceIn(0.12f, 1f)
        val s = maxSp * arrive
        dvx = dx0 / dTarget * s
        dvy = dy0 / dTarget * s * 0.65f
        // traiettoria ondulata: ogni pesce serpeggia un po' lungo la strada
        val wob = sin(f.clock * 0.9f + f.phase * 6.28f) * 0.28f * s * min(1f, dTarget / 0.15f)
        dvx += -dy0 / dTarget * wob
        dvy += dx0 / dTarget * wob * 0.5f
    } else {
        // fermo: lieve deriva, come un pesce che galleggia
        val calm = if (resting) 0.15f else 0.5f
        dvx = sin(f.clock * 0.7f + f.phase * 6f) * 0.006f * calm
        dvy = sin(f.clock * 0.9f + f.phase * 9f) * 0.005f * calm
    }

    // ---- distanze con gli altri pesci
    val myLen = bodyLen(f)
    for (o in others) {
        val ox = f.x - o.x
        val oy = (f.y - o.y) * 0.75f
        val dd = hypot(ox, oy)
        val same = o.speciesId == f.speciesId
        var minD = (myLen + bodyLen(o)) * 0.5f * (if (same && sp.has(Trait.SCHOOL)) 0.75f else 1.15f)
        if (!same && (sp.temper != Temper.SOCIABLE || o.species.temper == Temper.TERRITORIAL)) minD *= 1.5f
        if (f.mode == Mode.DEFEND || f.mode == Mode.HUNT || f.mode == Mode.MINGLE) minD *= 0.4f
        if (dd < minD && dd > 0.0001f) {
            val push = 1f - dd / minD
            dvx += ox / dd * push * ref * 1.8f
            dvy += oy / dd * push * ref * 1.4f
        }
    }
    // chi non è un pagliaccio evita i tentacoli urticanti dell'anemone
    if (!sp.has(Trait.CLOWN)) {
        for (o in tank.fish) {
            if (o.species.kind != Kind.ANEMONE || !tank.sameSide(o, f)) continue
            val ax = f.x - o.x
            val ay = (f.y - (o.y - 0.05f)) * 0.75f
            val ad = hypot(ax, ay)
            if (ad < 0.11f && ad > 0.0001f) {
                dvx += ax / ad * (1f - ad / 0.11f) * ref * 1.5f
                dvy += ay / ad * (1f - ad / 0.11f) * ref * 1.5f
            }
        }
    }
    // vetri, superficie e sabbia: si curva prima di toccarli
    val m = 0.07f
    if (f.x - lo < m) dvx += (1f - (f.x - lo) / m) * ref
    if (hi - f.x < m) dvx -= (1f - (hi - f.x) / m) * ref
    if (f.y < 0.08f) dvy += (1f - f.y / 0.08f) * ref
    if (!sp.bottom && f.mode != Mode.REST && f.y > 0.9f) dvy -= ((f.y - 0.9f) / 0.05f).coerceAtMost(1f) * ref
    // fuga dalla minaccia
    if (threat != null && f.mode != Mode.SHELTER) {
        val ax = f.x - threat.x
        val ay = f.y - threat.y
        val ad = hypot(ax, ay).coerceAtLeast(0.001f)
        dvx += ax / ad * (1f - td / 0.22f) * ref * 2.5f
        dvy += ay / ad * (1f - td / 0.22f) * ref * 1.2f
    }

    // ---- accelerazione e decelerazione
    val accel = when (sp.shape) {
        Shape.SLIM -> 3.2f
        Shape.TALL -> 1.6f
        Shape.SHARK -> 1.0f
        Shape.HORSE -> 1.5f
        else -> 2.2f
    } * (if (f.scare > 0f || f.mode == Mode.DEFEND || f.mode == Mode.HUNT) 2.5f else 1f)
    val k = min(1f, accel * dt)
    f.vx += (dvx - f.vx) * k
    f.vy += (dvy - f.vy) * k
    val vmax = maxSp * 1.6f + ref
    val v = hypot(f.vx, f.vy)
    if (v > vmax) { f.vx *= vmax / v; f.vy *= vmax / v }

    f.x = (f.x + f.vx * dt).coerceIn(lo, hi)
    f.y = (f.y + f.vy * dt).coerceIn(0.03f, maxY)

    // ---- orientamento: si gira piano; beccare = muso in giù, dormire = muso leggermente in giù
    if (!resting && abs(f.vx) > 0.008f) f.facing = if (f.vx > 0f) 1f else -1f
    f.turn += (f.facing - f.turn) * min(1f, dt * 6f)
    val speed = hypot(f.vx, f.vy)
    var pitchT = atan2(f.vy, abs(f.vx) + 0.012f) * 57.3f * 0.8f
    pitchT = pitchT.coerceIn(-22f, 22f)
    if (f.peck > 0f) pitchT = 24f
    if (resting) pitchT = 6f
    f.pitch += (pitchT - f.pitch) * min(1f, dt * 5f)

    // ---- coda e pinne: più veloce il nuoto, più ampio e rapido il colpo di coda
    val swimT = (speed / 0.14f).coerceIn(0f, 1f).let { if (resting) 0.03f else maxOf(it, 0.08f) }
    f.swim += (swimT - f.swim) * min(1f, dt * 4f)
    f.tailPh += dt * (1.6f + 11f * f.swim)
}
