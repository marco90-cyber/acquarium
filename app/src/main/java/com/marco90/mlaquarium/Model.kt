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

enum class Water(val label: String, val short: String) {
    FRESH("Acqua dolce", "Dolce"),
    SALT("Acqua salata", "Salata"),
}

enum class TankKind(val label: String, val short: String) {
    MIXED("Tropicale mista", "Mista"),
    FRESH("Acqua dolce", "Dolce"),
    SALT("Acqua salata", "Salata"),
    /** Vasca tonda dedicata alle meduse. */
    JELLY("Medusario", "Medusario"),
}

enum class TankSize(val label: String) { SMALL("Piccola"), MEDIUM("Media"), LARGE("Grande") }

enum class Shape { NORMAL, TALL, SLIM, ROUND, FLAT, HORSE, SHARK }

enum class TailStyle { FORK, ROUND, LONG, FAN }

data class Species(
    val id: String,
    val name: String,
    val body: Long,
    val tail: Long,
    val price: Int,
    val rarity: Int,
    val temper: Temper,
    val water: Water,
    val pattern: Int = 0,
    val accent: Long = 0xFF17323D,
    val sizeFactor: Float = 1f,
    val shape: Shape = Shape.NORMAL,
    val tailStyle: TailStyle = TailStyle.FORK,
    val bottom: Boolean = false,
    val inShop: Boolean = true,
    val kind: Kind = Kind.FISH,
) {
    val bio: Bio get() = Bios.of(id)
    fun has(t: Trait): Boolean = t in bio.traits
    val isFish: Boolean get() = kind == Kind.FISH
    /** Polpi e meduse: non sono pesci ma nuotano a getti in tutta la vasca. */
    val swimmer: Boolean get() = kind == Kind.OCTOPUS || kind == Kind.JELLY
    /** Animali che camminano sulla sabbia (non nuotano). */
    val crawler: Boolean get() = kind != Kind.FISH && !swimmer

    /**
     * Taglia reale in cm presa dalla scheda biologica (media dell'intervallo, es. "3–6 cm" → 4,5).
     * Se la scheda non ha un numero in cm, torna alla vecchia stima da [sizeFactor].
     */
    val sizeCm: Float by lazy {
        val m = Regex("(\\d+(?:[.,]\\d+)?)(?:\\s*[–-]\\s*(\\d+(?:[.,]\\d+)?))?\\s*cm").find(bio.size)
        if (m == null) sizeFactor * 8f else {
            val a = m.groupValues[1].replace(',', '.').toFloat()
            val b = m.groupValues[2].takeIf { it.isNotEmpty() }?.replace(',', '.')?.toFloat() ?: a
            (a + b) / 2f
        }
    }

    /** Scala di disegno: cresce con la taglia reale ma compressa, così un neon e un pleco si distinguono bene. */
    val lengthScale: Float by lazy {
        // curva ripida fino a 30 cm, poi più piatta: un neon (4 cm) è piccolo, un pleco (40 cm) enorme, uno squalo ancora di più
        val v = if (sizeCm <= 30f) Math.pow((sizeCm / 8f).toDouble(), 0.7)
        else Math.pow(30.0 / 8.0, 0.7) * Math.pow(sizeCm / 30.0, 0.3)
        v.toFloat().coerceIn(0.4f, 4.2f)
    }

    /** Didascalia per il negozio: cosa pulisce questo animale (vuota se non pulisce). */
    val cleanNote: String? get() = listOfNotNull(
        if (has(Trait.ALGAE)) "il vetro" else null,
        if (has(Trait.SIFTER)) "il fondale" else null,
        if (has(Trait.CLEANER)) "gli altri pesci" else null,
    ).takeIf { it.isNotEmpty() }?.let { "Pulisce " + it.joinToString(" e ") }
}

/** Unità di misura scelte nelle impostazioni (usate anche dai messaggi del gioco). */
object Units {
    var fahrenheit = false
    fun t(c: Float): String = if (fahrenheit) "%.1f °F".format(c * 9f / 5f + 32f) else "%.1f °C".format(c)
    fun range(a: Float, b: Float): String =
        if (fahrenheit) "%.0f–%.0f °F".format(a * 9f / 5f + 32f, b * 9f / 5f + 32f) else "%.0f–%.0f °C".format(a, b)
}

/** Un problema di convivenza con la vasca: [hard] = non può proprio entrarci. */
class Issue(val text: String, val hard: Boolean)

data class Decor(
    val id: String,
    val name: String,
    val price: Int,
    val desc: String,
    /** Posizione orizzontale (0..1) e base verticale (0..1) nella vasca. */
    val x: Float,
    val base: Float,
    /** Ingombro in unità (1 unità = 1/100 della larghezza della vasca). */
    val w: Float,
    val h: Float,
    val back: Boolean = false,
    val plant: Int = 0,
    val water: Water? = null,
    /** Falso per sassi e coralli di base: ci sono già in ogni vasca e non si comprano. */
    val shop: Boolean = true,
)

/** Un arredio messo in vasca: se ne possono avere più copie e si possono spostare. */
class Placed(val id: String, var x: Float, var base: Float) {
    val def: Decor? get() = Catalog.decor(id)
}

data class Morph(val id: Int, val name: String, val color: Long, val amount: Float, val value: Float)

data class SandStyle(
    val id: String, val name: String, val price: Int,
    val c1: Long, val c2: Long,
    /** 0 granelli fini, 1 ghiaia, 2 ciottoli, 3 muschio */
    val grain: Int, val grains: List<Long>,
)

data class BgStyle(
    val id: String, val name: String, val price: Int,
    val top: Long, val bottom: Long, val nightTop: Long, val nightBottom: Long,
    /** 0 niente, 1 roccia, 2 piante, 3 rovine, 4 coralli, 5 dune, 6 abisso, 7 grotta */
    val scene: Int,
)

data class Mission(val id: String, val title: String, val target: Int, val reward: Int)

data class TankDef(
    val index: Int,
    val name: String,
    val kind: TankKind,
    val liters: Int,
    val capacity: Int,
    val price: Int,
    val temp: Float,
    val ph: Float,
)

object Catalog {
    const val ADULT_AGE = 300f
    const val EGG_TIME = 180f
    const val BREED_COST = 50
    const val CURE_COST = 10
    const val MAX_FILTER = 5
    const val DIVIDER_PRICE = 150
    const val AERATOR_PRICE = 120
    const val MAX_DECOR = 40
    const val MAX_TANKS = 10

    /** Litri e capienza (pesci) di una vasca nuova. */
    fun tankSpec(kind: TankKind, size: TankSize): Pair<Int, Int> = when (kind) {
        TankKind.JELLY -> when (size) { TankSize.SMALL -> 100 to 3; TankSize.MEDIUM -> 200 to 5; TankSize.LARGE -> 300 to 8 }
        TankKind.SALT -> when (size) { TankSize.SMALL -> 80 to 7; TankSize.MEDIUM -> 150 to 12; TankSize.LARGE -> 300 to 20 }
        else -> when (size) { TankSize.SMALL -> 80 to 8; TankSize.MEDIUM -> 150 to 14; TankSize.LARGE -> 300 to 22 }
    }

    fun defaultTemp(kind: TankKind): Float = when (kind) {
        TankKind.JELLY -> 20f
        TankKind.SALT -> 25.5f
        else -> 25f
    }

    fun defaultName(kind: TankKind): String = when (kind) {
        TankKind.JELLY -> "Medusario"
        TankKind.SALT -> "Barriera"
        else -> "Fiume"
    }
    const val TEMP_MIN = 16f
    const val TEMP_MAX = 32f

    /** Coppie di specie che non vanno d'accordo, con il motivo. */
    private val conflicts = listOf(
        Triple("betta", "guppy", "il betta morde le pinne lunghe"),
        Triple("betta", "arcobaleno", "il betta morde le pinne lunghe"),
        Triple("betta", "ramirezi", "litigano per il territorio"),
        Triple("angelo", "neon", "lo scalare mangia i neon"),
        Triple("rosso", "discus", "il pesce rosso vuole acqua più fredda"),
        Triple("rosso", "betta", "il pesce rosso vuole acqua più fredda"),
        Triple("rosso", "ramirezi", "il pesce rosso vuole acqua più fredda"),
        Triple("pleco", "discus", "il pleco si attacca alla pelle dei discus"),
        Triple("imperatore", "farfalla", "l'angelo imperatore li scaccia"),
        Triple("imperatore", "idolo", "l'angelo imperatore li scaccia"),
        Triple("imperatore", "cavalluccio", "è troppo aggressivo per i cavallucci"),
        Triple("blu", "chirurgo", "due chirurghi litigano"),
        Triple("palla", "cavalluccio", "il pesce palla morde le pinne"),
        Triple("damigella", "cavalluccio", "la damigella è troppo vivace"),
        Triple("damigella", "mandarino", "la damigella gli ruba il cibo"),
        Triple("squalo_bambu", "polpo", "lo squalo mangia i polpi"),
        Triple("squalo_nero", "polpo", "lo squalo mangia i polpi"),
        Triple("squalo_bambu", "polpo_comune", "lo squalo mangia i polpi"),
        Triple("squalo_nero", "polpo_comune", "lo squalo mangia i polpi"),
        Triple("polpo", "polpo_comune", "i polpi sono solitari e si attaccano tra loro"),
        Triple("medusa_luna", "farfalla", "il pesce farfalla morde le meduse"),
        Triple("medusa_luna", "palla", "il pesce palla morde le meduse"),
        Triple("medusa_pelagia", "farfalla", "il pesce farfalla morde le meduse"),
        Triple("medusa_pelagia", "palla", "il pesce palla morde le meduse"),
        Triple("medusa_pelagia", "cavalluccio", "la Pelagia punge i cavallucci"),
        Triple("medusa_pelagia", "medusa_luna", "la Pelagia punge e disturba le altre meduse"),
        // ---- nuove specie d'acqua dolce
        Triple("angelo", "zanzara", "lo scalare mangia i pesciolini piccoli"),
        Triple("angelo", "rasbora", "lo scalare può mangiare le rasbore"),
        Triple("angelo", "cherry", "lo scalare mangia i gamberetti"),
        Triple("angelo", "caridina", "lo scalare mangia i gamberetti"),
        Triple("betta", "cherry", "il betta caccia i gamberetti"),
        Triple("betta", "caridina", "il betta caccia i gamberetti"),
        Triple("rosso", "cherry", "il pesce rosso mangia i gamberetti"),
        Triple("rosso", "caridina", "il pesce rosso mangia i gamberetti"),
        Triple("rosso", "zanzara", "il pesce rosso mangia i pesciolini piccoli"),
        Triple("cpo", "cherry", "il gambero mangia i gamberetti"),
        Triple("cpo", "caridina", "il gambero mangia i gamberetti"),
        Triple("cpo", "corydoras", "il gambero pinza i pesci di fondo"),
        Triple("cpo", "panda", "il gambero pinza i pesci di fondo"),
        Triple("pleco", "ancistrus", "si contendono le tane"),
        Triple("ancistrus", "discus", "l'Ancistrus si attacca alla pelle dei discus"),
        // ---- nuove specie d'acqua salata
        Triple("clarkii", "pagliaccio", "pagliacci di specie diverse litigano per l'anemone"),
        Triple("clarkii", "rosa", "pagliacci di specie diverse litigano per l'anemone"),
        Triple("viola", "chirurgo", "due chirurghi litigano"),
        Triple("viola", "blu", "due chirurghi litigano"),
        Triple("fiamma", "imperatore", "due pesci angelo litigano"),
        Triple("palla", "lysmata", "il pesce palla mangia i gamberetti"),
        Triple("palla", "riccio", "il pesce palla mangia i ricci"),
        Triple("palla", "fromia", "il pesce palla mangia le stelle marine"),
        Triple("palla", "archaster", "il pesce palla mangia le stelle marine"),
        Triple("palla", "paguro", "il pesce palla mangia i paguri"),
        Triple("anemone_viva", "cavalluccio", "l'anemone punge i cavallucci"),
        Triple("anemone_viva", "farfalla", "il pesce farfalla mangia l'anemone"),
        Triple("anemone_viva", "idolo", "l'idolo morde l'anemone"),
        Triple("anemone_viva", "imperatore", "l'angelo imperatore morde l'anemone"),
    )

    /** Motivo per cui [a] non va d'accordo con [b], oppure null. */
    fun conflict(a: Species, b: Species): String? {
        if (a.id == b.id) {
            return if (a.temper == Temper.TERRITORIAL) "due ${a.name.lowercase()} litigano per il territorio" else null
        }
        conflicts.firstOrNull { (x, y, _) -> (x == a.id && y == b.id) || (x == b.id && y == a.id) }?.third?.let { return it }
        // i predatori mangiano tutto ciò che vive nella loro acqua (tranne chi sta fisso come gli anemoni)
        val pa = a.has(Trait.PREDATOR)
        val pb = b.has(Trait.PREDATOR)
        if (pa != pb && a.water == b.water) {
            val pred = if (pa) a else b
            val prey = if (pa) b else a
            if (!prey.has(Trait.SESSILE)) return "${pred.name.lowercase()} è un predatore: mangia ${prey.name.lowercase()}"
        }
        return null
    }

    val tanks = listOf(
        TankDef(0, "Fiume", TankKind.FRESH, 150, 14, 0, 25f, 7.0f),
        TankDef(1, "Barriera", TankKind.SALT, 150, 12, 0, 25.5f, 8.2f),
        TankDef(2, "Lago", TankKind.FRESH, 300, 22, 900, 23f, 7.2f),
        TankDef(3, "Oceano", TankKind.SALT, 300, 20, 1300, 25f, 8.3f),
    )

    private val F = Water.FRESH
    private val S = Water.SALT

    val all = listOf(
        // ---------- acqua dolce
        Species("neon", "Neon", 0xFF8FD3E0, 0xFF6FB8C6, 40, 1, Temper.SOCIABLE, F, pattern = 5, accent = 0xFF2F8CFF, sizeFactor = 0.7f, shape = Shape.SLIM),
        Species("guppy", "Guppy", 0xFFC9D2D8, 0xFFFF7A3D, 30, 1, Temper.SOCIABLE, F, pattern = 4, accent = 0xFFFF9B5C, sizeFactor = 0.7f, tailStyle = TailStyle.LONG),
        Species("platy", "Platy", 0xFFFF9F43, 0xFF3A3F47, 35, 1, Temper.SOCIABLE, F, sizeFactor = 0.8f, tailStyle = TailStyle.ROUND),
        Species("danio", "Danio zebra", 0xFFEDE7C8, 0xFFD9D1A8, 25, 1, Temper.SOCIABLE, F, pattern = 6, accent = 0xFF2B4F8C, sizeFactor = 0.75f, shape = Shape.SLIM),
        Species("rosso", "Pesce rosso", 0xFFFF8C2E, 0xFFFFB05C, 50, 1, Temper.SOCIABLE, F, sizeFactor = 1.05f, shape = Shape.ROUND, tailStyle = TailStyle.FAN),
        Species("corydoras", "Corydoras bronzeo", 0xFFD2C3A4, 0xFFBFAE8B, 45, 1, Temper.SHY, F, pattern = 4, accent = 0xFF5A4A35, sizeFactor = 0.8f, shape = Shape.FLAT, bottom = true),
        Species("angelo", "Angelo (Scalare)", 0xFFE9E2B8, 0xFFC9BE82, 140, 2, Temper.SHY, F, pattern = 7, accent = 0xFF2E2A22, sizeFactor = 1.15f, shape = Shape.TALL),
        Species("betta", "Betta lilla", 0xFF8E7CC3, 0xFFB7A8E6, 220, 3, Temper.TERRITORIAL, F, sizeFactor = 1.1f, tailStyle = TailStyle.LONG),
        Species("gourami", "Gourami perlato", 0xFFBDB6DB, 0xFF9D95C7, 120, 2, Temper.SHY, F, pattern = 4, accent = 0xFFFFFFFF, sizeFactor = 1.05f, tailStyle = TailStyle.ROUND),
        Species("ramirezi", "Ramirezi", 0xFFFFD66B, 0xFF4C8DFF, 150, 2, Temper.TERRITORIAL, F, pattern = 3, accent = 0xFF26303A, sizeFactor = 0.8f, tailStyle = TailStyle.ROUND),
        Species("pleco", "Pleco", 0xFF7A6852, 0xFF63533F, 90, 2, Temper.SHY, F, pattern = 4, accent = 0xFFE8D9B5, sizeFactor = 1.1f, shape = Shape.FLAT, bottom = true),
        Species("discus", "Discus", 0xFFE8674F, 0xFFD9553D, 300, 3, Temper.SHY, F, pattern = 8, accent = 0xFF3D8BFF, sizeFactor = 1.2f, shape = Shape.TALL, tailStyle = TailStyle.ROUND),
        Species("piranha", "Piranha rosso", 0xFF8E9BA3, 0xFF5C6770, 260, 3, Temper.SOCIABLE, F, pattern = 15, accent = 0xFFD8352A, sizeFactor = 0.95f, shape = Shape.ROUND),
        Species("arcobaleno", "Guppy arcobaleno", 0xFF7FD1FF, 0xFFFF6FB5, 380, 3, Temper.SOCIABLE, F, pattern = 4, accent = 0xFFFFE066, sizeFactor = 0.8f, tailStyle = TailStyle.LONG, inShop = false),
        Species("panda", "Corydoras panda", 0xFFF2EBDD, 0xFFEDE4D2, 60, 2, Temper.SOCIABLE, F, pattern = 11, accent = 0xFF1E2228, sizeFactor = 0.7f, shape = Shape.FLAT, bottom = true),
        Species("ancistrus", "Ancistrus", 0xFF5E5446, 0xFF4C4338, 80, 1, Temper.SHY, F, pattern = 4, accent = 0xFFE6DCC4, sizeFactor = 0.95f, shape = Shape.FLAT, bottom = true),
        Species("rasbora", "Rasbora arlecchino", 0xFFF0A27A, 0xFFE5845A, 35, 1, Temper.SOCIABLE, F, pattern = 12, accent = 0xFF1E2228, sizeFactor = 0.7f),
        Species("zanzara", "Rasbora zanzara", 0xFFFF5A47, 0xFFE8432F, 55, 2, Temper.SHY, F, pattern = 2, accent = 0xFF2A1A1A, sizeFactor = 0.45f, shape = Shape.SLIM),
        Species("caridina", "Caridina Crystal Red", 0xFFFFFFFF, 0xFFF2F2F2, 70, 2, Temper.SHY, F, pattern = 1, accent = 0xFFD8263A, sizeFactor = 0.5f, bottom = true, kind = Kind.SHRIMP),
        Species("cherry", "Gamberetto Red Cherry", 0xFFE0322E, 0xFFC8231F, 30, 1, Temper.SOCIABLE, F, accent = 0xFF8E1512, sizeFactor = 0.5f, bottom = true, kind = Kind.SHRIMP),
        Species("neritina", "Lumaca Neritina", 0xFF6B5A2E, 0xFFB8B0A0, 25, 1, Temper.SHY, F, pattern = 1, accent = 0xFF1E1A12, sizeFactor = 0.45f, bottom = true, kind = Kind.SNAIL),
        Species("cpo", "Gambero nano arancione", 0xFFFF8A1F, 0xFFF07410, 90, 2, Temper.SHY, F, accent = 0xFFB34E00, sizeFactor = 0.7f, bottom = true, kind = Kind.CRAYFISH),
        // ---------- acqua salata
        Species("pagliaccio", "Pagliaccio", 0xFFFF7A3D, 0xFFF0592A, 80, 1, Temper.SOCIABLE, S, pattern = 1, tailStyle = TailStyle.ROUND),
        Species("damigella", "Damigella azzurra", 0xFF3FA9F5, 0xFF2A8BD6, 40, 1, Temper.SOCIABLE, S, sizeFactor = 0.7f),
        Species("anthias", "Anthias", 0xFFFF86AE, 0xFFFFA3C2, 90, 1, Temper.SOCIABLE, S, pattern = 2, accent = 0xFFFFD23F, sizeFactor = 0.8f),
        Species("chirurgo", "Chirurgo giallo", 0xFFFFC857, 0xFFF0B53C, 90, 1, Temper.SHY, S, pattern = 2, accent = 0xFFFFFFFF, sizeFactor = 1.05f, shape = Shape.TALL),
        Species("blu", "Chirurgo blu", 0xFF2E6FD8, 0xFFFFD23F, 160, 2, Temper.SOCIABLE, S, pattern = 2, accent = 0xFF14213D, sizeFactor = 1.1f),
        Species("farfalla", "Pesce farfalla", 0xFFFFE066, 0xFFFFC233, 130, 2, Temper.SHY, S, pattern = 3, accent = 0xFF26303A, shape = Shape.TALL, tailStyle = TailStyle.ROUND),
        Species("palla", "Pesce palla", 0xFFE6D8A8, 0xFFD2C38E, 170, 2, Temper.SHY, S, pattern = 4, accent = 0xFF5A4A35, shape = Shape.ROUND, tailStyle = TailStyle.ROUND),
        Species("mandarino", "Mandarino", 0xFF2F6FE0, 0xFFFF8A3D, 280, 3, Temper.SHY, S, pattern = 10, accent = 0xFFFF8A3D, sizeFactor = 0.8f, shape = Shape.FLAT, tailStyle = TailStyle.ROUND, bottom = true),
        Species("idolo", "Idolo moresco", 0xFFF4F1E1, 0xFF222831, 260, 3, Temper.SHY, S, pattern = 9, accent = 0xFF222831, sizeFactor = 1.1f, shape = Shape.TALL),
        Species("imperatore", "Angelo imperatore", 0xFF1E3D8F, 0xFFFFC93C, 350, 3, Temper.TERRITORIAL, S, pattern = 6, accent = 0xFFFFD23F, sizeFactor = 1.25f, shape = Shape.TALL, tailStyle = TailStyle.ROUND),
        Species("cavalluccio", "Cavalluccio marino", 0xFFF7B32B, 0xFFE89B1C, 240, 3, Temper.SHY, S, accent = 0xFFB36B00, sizeFactor = 0.9f, shape = Shape.HORSE),
        Species("rosa", "Corallo rosa", 0xFFE88AB8, 0xFFF4B6D2, 400, 3, Temper.SOCIABLE, S, pattern = 1, inShop = false),
        Species("clarkii", "Pagliaccio di Clark", 0xFF3A2414, 0xFFFFB23F, 110, 2, Temper.SOCIABLE, S, pattern = 1, sizeFactor = 1.05f, tailStyle = TailStyle.ROUND),
        Species("viola", "Chirurgo viola", 0xFF4B2E83, 0xFFFFD23F, 260, 3, Temper.SHY, S, pattern = 4, accent = 0xFF2A1850, sizeFactor = 1.1f, shape = Shape.TALL),
        Species("fiamma", "Angelo fiamma", 0xFFFF4A2E, 0xFFFF6A3D, 190, 2, Temper.TERRITORIAL, S, pattern = 7, accent = 0xFF1B1B1B, sizeFactor = 0.8f, tailStyle = TailStyle.ROUND),
        Species("ghiozzo_neon", "Ghiozzo neon", 0xFF1E2228, 0xFF1E2228, 85, 2, Temper.SOCIABLE, S, pattern = 13, accent = 0xFF3FB8FF, sizeFactor = 0.55f, shape = Shape.SLIM),
        Species("ghiozzo_sabbia", "Ghiozzo testa gialla", 0xFFE9F1F3, 0xFFD6E2E6, 95, 1, Temper.SHY, S, pattern = 14, accent = 0xFF3FA9F5, sizeFactor = 0.95f, shape = Shape.SLIM, bottom = true),
        Species("lysmata", "Gamberetto pulitore", 0xFFF4C542, 0xFFE7B02E, 120, 2, Temper.SOCIABLE, S, pattern = 2, accent = 0xFFD8263A, sizeFactor = 0.7f, bottom = true, kind = Kind.SHRIMP),
        Species("fromia", "Stella marina rossa", 0xFFE5402E, 0xFFC9301F, 140, 2, Temper.SHY, S, pattern = 4, accent = 0xFF8A1A10, sizeFactor = 0.7f, bottom = true, kind = Kind.STAR),
        Species("archaster", "Stella di sabbia", 0xFFCDBA92, 0xFFB8A57C, 90, 1, Temper.SHY, S, pattern = 4, accent = 0xFF7A6A4C, sizeFactor = 0.85f, bottom = true, kind = Kind.STAR),
        Species("riccio", "Riccio smoking", 0xFF1C2A3A, 0xFF3AA6B9, 110, 2, Temper.SHY, S, accent = 0xFF6B3A2A, sizeFactor = 0.55f, bottom = true, kind = Kind.URCHIN),
        Species("paguro", "Paguro zampe blu", 0xFFC9B79A, 0xFF2F6FE0, 45, 1, Temper.SOCIABLE, S, accent = 0xFFE5402E, sizeFactor = 0.45f, bottom = true, kind = Kind.HERMIT),
        Species("squalo_bambu", "Squalo bambù", 0xFFB59368, 0xFF9A7A50, 600, 4, Temper.SHY, S, pattern = 1, accent = 0xFF4B3420, sizeFactor = 1.5f, shape = Shape.SHARK, bottom = true),
        Species("squalo_nero", "Squalo pinna nera", 0xFF8D9CA6, 0xFF6E7D87, 900, 5, Temper.SOCIABLE, S, pattern = 0, accent = 0xFF1B1B1B, sizeFactor = 1.7f, shape = Shape.SHARK),
        Species("polpo", "Polpo diurno", 0xFFC9694A, 0xFF9E4A33, 450, 4, Temper.SHY, S, accent = 0xFFF2D9C8, sizeFactor = 1.25f, kind = Kind.OCTOPUS),
        Species("polpo_comune", "Polpo comune", 0xFF9A8068, 0xFF7C6450, 380, 3, Temper.SHY, S, accent = 0xFFE3D2BC, sizeFactor = 1.35f, kind = Kind.OCTOPUS),
        Species("medusa_luna", "Medusa luna", 0xFFD7E6F2, 0xFFB9CBE0, 160, 2, Temper.SHY, S, accent = 0xFFC9A6E0, sizeFactor = 1.0f, kind = Kind.JELLY),
        Species("medusa_pelagia", "Medusa Pelagia", 0xFFD98AC4, 0xFFB45FA6, 210, 3, Temper.SHY, S, accent = 0xFF7B3E8F, sizeFactor = 0.9f, kind = Kind.JELLY),
        Species("anemone_viva", "Anemone a bolla", 0xFFD94F6E, 0xFFB5384F, 320, 3, Temper.SHY, S, accent = 0xFFFFB3C7, sizeFactor = 0.9f, bottom = true, kind = Kind.ANEMONE),
    )

    val decorAll = listOf(
        Decor("pianta", "Vallisneria", 80, "Pianta alta · tiene l'acqua più pulita", 0.88f, 0.9f, 16f, 34f, back = true, plant = 3),
        Decor("felce", "Felce di Java", 90, "Pianta su roccia · pulisce l'acqua", 0.36f, 0.93f, 18f, 22f, plant = 2, water = F),
        Decor("alga", "Ludwigia rossa", 110, "Pianta a stelo rossa · pulisce l'acqua", 0.77f, 0.9f, 12f, 28f, back = true, plant = 2, water = F),
        Decor("kelp", "Kelp", 120, "Alga marina gigante · pulisce l'acqua", 0.06f, 0.9f, 14f, 44f, back = true, plant = 2, water = S),
        Decor("conchiglia", "Conchiglia", 60, "Capasanta con le venature", 0.43f, 0.975f, 10f, 8f),
        Decor("stella", "Stella decorativa", 70, "In resina, si appoggia sulla sabbia", 0.32f, 0.985f, 11f, 4f, water = S),
        Decor("anfora", "Anfora antica", 150, "Terracotta con decori greci", 0.55f, 0.95f, 12f, 16f),
        Decor("tronco", "Tronco", 120, "Legno con muschio e anelli", 0.74f, 0.965f, 26f, 9f),
        Decor("palombaro", "Elmo da palombaro", 200, "Ottone con oblò, fa le bolle", 0.25f, 0.955f, 12f, 13f),
        Decor("roccia", "Arco di roccia", 220, "I pesci timidi ci passano sotto", 0.87f, 0.955f, 22f, 16f),
        Decor("anemone", "Anemone decorativa", 180, "In silicone, i tentacoli ondeggiano", 0.46f, 0.935f, 12f, 12f, water = S),
        Decor("cervello", "Corallo cervello", 240, "Cupola con disegno a labirinto", 0.94f, 0.975f, 14f, 9f, water = S),
        Decor("ventaglio", "Gorgonia a ventaglio", 200, "Corallo a ventaglio viola", 0.3f, 0.9f, 16f, 22f, back = true, water = S),
        Decor("scrigno", "Scrigno del tesoro", 300, "Si apre e lascia uscire le bolle", 0.6f, 0.985f, 14f, 11f),
        Decor("castello", "Castello", 350, "Torri, bandiere e mattoncini", 0.14f, 0.965f, 24f, 30f),
        Decor("nave", "Nave affondata", 500, "Relitto con albero e oblò", 0.66f, 0.92f, 34f, 22f, back = true),
        // di base in ogni vasca, si spostano come gli altri arredi
        Decor("sasso", "Sasso grande", 0, "", 0.29f, 0.905f, 20f, 9f, shop = false),
        Decor("sasso2", "Sasso", 0, "", 0.385f, 0.915f, 10f, 5f, shop = false),
        Decor("ciottolo", "Ciottolo", 0, "", 0.17f, 0.905f, 5f, 2f, shop = false),
        Decor("corallo_base", "Corallo ramificato", 0, "", 0.6f, 0.93f, 16f, 16f, shop = false, water = S),
        Decor("radice", "Radice", 0, "", 0.6f, 0.9f, 16f, 16f, shop = false, water = F),
    )

    val morphs = listOf(
        Morph(0, "Normale", 0, 0f, 1f),
        Morph(1, "Albino", 0xFFFFF1EC, 0.65f, 1.5f),
        Morph(2, "Dorato", 0xFFFFC93C, 0.55f, 2f),
        Morph(3, "Blu cobalto", 0xFF2F6FE0, 0.5f, 1.6f),
        Morph(4, "Melanico", 0xFF1E2228, 0.6f, 1.4f),
        Morph(5, "Platino", 0xFFE8EEF2, 0.55f, 2.5f),
        Morph(6, "Rubino", 0xFFE0303C, 0.5f, 1.8f),
    )
    const val MUTATION = 0.10f

    val sands = listOf(
        SandStyle("auto", "Predefinita della vasca", 0, 0, 0, 0, emptyList()),
        SandStyle("dorata", "Sabbia dorata", 60, 0xFFE6D29B, 0xFFD6BF86, 0, listOf(0xFFFFF3D6, 0xFFC9AE6E)),
        SandStyle("bianca", "Sabbia corallina", 80, 0xFFF3E9CF, 0xFFE6D8B5, 0, listOf(0xFFFFFFFF, 0xFFF2B6B0)),
        SandStyle("ghiaia", "Ghiaia di fiume", 80, 0xFFB59B76, 0xFF9C8462, 1, listOf(0xFF8A7458, 0xFFD2C1A0, 0xFF6E5A44)),
        SandStyle("nera", "Sabbia vulcanica", 120, 0xFF4A4A50, 0xFF33343A, 0, listOf(0xFF8A8A94, 0xFF5E5E66)),
        SandStyle("rosa", "Sabbia rosa", 120, 0xFFF2C4C4, 0xFFE3A9AE, 0, listOf(0xFFFFFFFF, 0xFFD98A96)),
        SandStyle("colorata", "Ghiaia colorata", 150, 0xFFC9D6DF, 0xFFB3C2CC, 1, listOf(0xFFFF6B6B, 0xFFFFD93D, 0xFF6BCB77, 0xFF4D96FF, 0xFFC77DFF)),
        SandStyle("ciottoli", "Ciottoli", 150, 0xFFA8A29A, 0xFF8F897F, 2, listOf(0xFFC9C3BA, 0xFF8A847A, 0xFF6F6A62)),
        SandStyle("muschio", "Prato di muschio", 180, 0xFF6BAA5E, 0xFF4F8F48, 3, listOf(0xFF8FD17F, 0xFF3E7A39)),
    )

    val backgrounds = listOf(
        BgStyle("auto", "Predefinito della vasca", 0, 0, 0, 0, 0, 0),
        BgStyle("oceano", "Blu oceano", 80, 0xFF54B7CF, 0xFF1A6E9C, 0xFF1B5A7A, 0xFF08233A, 0),
        BgStyle("laguna", "Laguna turchese", 100, 0xFF8FE6DA, 0xFF22A6B3, 0xFF1F5C66, 0xFF0A2A33, 0),
        BgStyle("fiume", "Foresta di fiume", 120, 0xFF9CD3AA, 0xFF2F7F6B, 0xFF24503F, 0xFF0B241D, 2),
        BgStyle("roccia", "Parete di roccia", 150, 0xFF6FB3C8, 0xFF24708F, 0xFF1D4A5C, 0xFF09202B, 1),
        BgStyle("rovine", "Rovine sommerse", 200, 0xFF6AB0C9, 0xFF1D5F80, 0xFF1A4458, 0xFF071C29, 3),
        BgStyle("barriera", "Barriera lontana", 200, 0xFF5CC6E0, 0xFF1B7FB0, 0xFF1A4E6B, 0xFF061E33, 4),
        BgStyle("tramonto", "Tramonto", 220, 0xFFF7B79B, 0xFF2E6E9A, 0xFF4A3550, 0xFF0B1A33, 5),
        BgStyle("abisso", "Abisso luminoso", 250, 0xFF2A4F7A, 0xFF050F24, 0xFF101E36, 0xFF02060F, 6),
        BgStyle("grotta", "Grotta", 200, 0xFF4E8FA8, 0xFF173E52, 0xFF183847, 0xFF061319, 7),
    )

    fun sand(id: String): SandStyle = sands.firstOrNull { it.id == id } ?: sands[0]
    fun bg(id: String): BgStyle = backgrounds.firstOrNull { it.id == id } ?: backgrounds[0]

    fun morph(i: Int): Morph = morphs.getOrElse(i) { morphs[0] }

    val daily = listOf(
        Mission("clean", "Pulisci il vetro", 1, 30),
        Mission("feed", "Dai da mangiare 3 volte", 3, 50),
        Mission("water", "Fai un cambio d'acqua", 1, 40),
        Mission("hatch", "Fai nascere un pesciolino", 1, 150),
        Mission("sell", "Vendi un pesce", 1, 40),
    )

    val goals = listOf(
        Mission("g_name", "Dai un nome a un pesce", 1, 50),
        Mission("g_decor5", "Metti 5 arredi", 5, 150),
        Mission("g_fiume", "Crea la tua terza vasca", 1, 300),
        Mission("g_barriera", "Crea la tua quarta vasca", 1, 500),
        Mission("g_species10", "Scopri 10 specie", 10, 200),
        Mission("g_species20", "Scopri 20 specie", 20, 600),
        Mission("g_species35", "Scopri 35 specie", 35, 1200),
        Mission("g_invert", "Ospita 5 invertebrati", 5, 300),
        Mission("g_morph", "Ottieni un colore raro", 1, 250),
        Mission("g_morph6", "Trova tutti i 6 colori rari", 6, 1000),
        Mission("g_rare", "Fai nascere una specie rara", 1, 400),
        Mission("g_fish30", "Arriva a 30 pesci in tutto", 30, 300),
    )

    fun byId(id: String): Species = all.firstOrNull { it.id == id } ?: all[0]
    fun decor(id: String): Decor? = decorAll.firstOrNull { it.id == id }
    fun rareFor(w: Water): String = if (w == Water.FRESH) "arcobaleno" else "rosa"
}

/** Quota della sabbia per chi cammina sul fondo (coordinate dei pesci). */
const val FLOOR_Y = 1.06f

class Fish(val id: Long, val speciesId: String, val morph: Int = 0, val sizeGene: Float = 1f) {
    var name = ""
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
    /** Spavento dopo un colpo sul vetro (secondi, non salvato). */
    var scare = 0f
    /** Lato della vasca quando c'è il separé: 0 sinistra, 1 destra. */
    var side = 0
    /** Scatto veloce (es. Corydoras che sale a prendere aria), secondi. Non salvato. */
    var dash = 0f
    /** Pesce che sta pulendo (pulitori) e da quanto. Non salvato. */
    var cleanId = 0L
    var cleanT = 0f

    // ---- comportamento (non salvato)
    var mode = 0
    var modeT = 0f
    var clock = 0f
    var turn = 1f
    var pitch = 0f
    var swim = 0.3f
    var tailPh = Random.nextFloat() * 6f
    var homeX = -1f
    var homeY = 0.8f
    var chase = 0L
    var peck = 0f
    var hideT = 0f
    var cool = 0f
    var curT = 0f
    var curX = 0f
    var curY = 0f
    var forageLeft = 0

    val species: Species get() = Catalog.byId(speciesId)
    val adult: Boolean get() = age >= Catalog.ADULT_AGE
    val label: String get() = name.ifBlank { species.name }
}

class Egg(val speciesId: String, var remaining: Float, val morph: Int = 0, val sizeGene: Float = 1f, val side: Int = 0)

class Tank(val def: TankDef) {
    var unlocked = def.price == 0
    val fish = mutableListOf<Fish>()
    val eggs = mutableListOf<Egg>()
    val decor = mutableListOf<Placed>()

    fun addDecor(id: String): Placed? {
        val d = Catalog.decor(id) ?: return null
        val n = decor.count { it.id == id }
        val x = if (n == 0) d.x else 0.06f + Random.nextFloat() * 0.88f
        return Placed(id, x, d.base).also { decor.add(it) }
    }

    fun decorCount(id: String): Int = decor.count { it.id == id }

    /** Arredi comprati (sassi e corallo di base non contano nel limite). */
    fun shopDecorCount(): Int = decor.count { it.def?.shop != false }

    /** Sassi, ciottolo e corallo (o radice in acqua dolce) che ogni vasca ha di partenza. */
    fun addBase() {
        val ids = listOf("sasso", "sasso2", "ciottolo", if (def.kind == TankKind.FRESH) "radice" else "corallo_base")
        for (id in ids) {
            val d = Catalog.decor(id) ?: continue
            if (decor.none { it.id == id }) decor.add(Placed(id, d.x, d.base))
        }
    }
    var pollution = 0.1f
    var glass = 0.1f
    var filter = 1
    var sand = "auto"
    var bg = "auto"
    var divider = false
    /** Temperatura dell'acqua adesso e quella impostata sul riscaldatore (°C). */
    var temp = def.temp
    var tempSet = def.temp
    /** Aeratore con pietra porosa: più ossigeno. */
    var aerator = false

    val salt: Boolean get() = def.kind == TankKind.SALT || def.kind == TankKind.JELLY

    /** pH attuale: lo sporco lo abbassa. */
    fun phNow(): Float = def.ph - pollution * 0.8f

    /** Ossigeno disciolto a saturazione (mg/L) alla temperatura attuale. */
    fun o2Saturation(): Float {
        val t = temp
        val fresh = 14.62f - 0.3898f * t + 0.006969f * t * t - 0.00005897f * t * t * t
        return if (salt) fresh * 0.81f else fresh
    }

    /** Ossigeno in percentuale di saturazione (0..1). */
    fun oxygen(): Float {
        val load = fish.size / def.capacity.toFloat()
        var f = 0.8f + 0.04f * filter + (if (aerator) 0.15f else 0f) + min(0.1f, plants() * 0.012f)
        f -= load * 0.15f + pollution * 0.3f + max(0f, temp - 26f) * 0.02f
        return f.coerceIn(0.3f, 1f)
    }

    fun oxygenMg(): Float = o2Saturation() * oxygen()

    /** Cosa non va per [sp] in questa vasca: acqua e temperatura sono obbligatorie, pH e ossigeno no. */
    fun habitat(sp: Species): List<Issue> {
        val out = ArrayList<Issue>()
        val b = sp.bio
        if (!accepts(sp)) {
            out.add(Issue(if (def.kind == TankKind.JELLY) "Il medusario ospita solo meduse" else "Vive in ${sp.water.label.lowercase()}", true))
        }
        if (def.liters < b.minL) out.add(Issue("Serve una vasca da almeno ${b.minL} litri", true))
        if (temp < b.tMin - 0.05f || temp > b.tMax + 0.05f) {
            out.add(Issue("Vuole ${Units.range(b.tMin, b.tMax)}, qui ci sono ${Units.t(temp)}", true))
        }
        val ph = phNow()
        if (ph < b.phMin - 0.05f || ph > b.phMax + 0.05f) {
            out.add(Issue("pH ideale %.1f–%.1f, qui è %.1f".format(b.phMin, b.phMax, ph), false))
        }
        if (oxygen() < b.o2Min) out.add(Issue("Vuole più ossigeno (${b.o2Label.lowercase()})", false))
        return out
    }

    fun blocker(sp: Species): String? = habitat(sp).firstOrNull { it.hard }?.text

    fun count(t: Trait): Int = fish.count { it.species.has(t) }

    fun sameSide(a: Fish, b: Fish): Boolean = !divider || a.side == b.side

    /** Le specie con cui [f] non va d'accordo nella sua parte di vasca, con il motivo. */
    fun enemiesOf(f: Fish): List<Pair<Species, String>> = fish
        .filter { it.id != f.id && sameSide(it, f) }
        .mapNotNull { o -> Catalog.conflict(f.species, o.species)?.let { o.species to it } }
        .distinctBy { it.first.id }

    fun conflictsWith(sp: Species, side: Int): List<Pair<Species, String>> = fish
        .filter { !divider || it.side == side }
        .mapNotNull { o -> Catalog.conflict(sp, o.species)?.let { o.species to it } }
        .distinctBy { it.first.id }

    /** Il lato migliore per un nuovo pesce: senza nemici e meno affollato. */
    fun bestSide(sp: Species): Int {
        if (!divider) return 0
        val c0 = conflictsWith(sp, 0).size
        val c1 = conflictsWith(sp, 1).size
        if (c0 != c1) return if (c0 < c1) 0 else 1
        return if (fish.count { it.side == 0 } <= fish.count { it.side == 1 }) 0 else 1
    }

    fun inConflict(): Boolean = fish.any { enemiesOf(it).isNotEmpty() }

    fun quality(): Float = (1f - (pollution * 0.9f + glass * 0.1f)).coerceIn(0f, 1f)

    /** Temperatura che va bene al maggior numero di abitanti (per i vecchi salvataggi). */
    fun bestTemp(): Float {
        if (fish.isEmpty()) return def.temp
        var best = def.temp
        var bestN = -1
        var t = 16f
        while (t <= 31f) {
            val n = fish.count { t >= it.species.bio.tMin && t <= it.species.bio.tMax }
            if (n > bestN || (n == bestN && kotlin.math.abs(t - def.temp) < kotlin.math.abs(best - def.temp))) {
                best = t; bestN = n
            }
            t += 0.5f
        }
        return best
    }
    fun plants(): Int = decor.sumOf { it.def?.plant ?: 0 }
    fun accepts(sp: Species): Boolean = when (def.kind) {
        TankKind.MIXED -> true
        TankKind.JELLY -> sp.kind == Kind.JELLY
        else -> sp.water.name == def.kind.name
    }
    fun acceptsDecor(d: Decor): Boolean =
        d.water == null || def.kind == TankKind.MIXED || d.water.name == (if (def.kind == TankKind.JELLY) "SALT" else def.kind.name)
    fun full(): Boolean = fish.size >= def.capacity
}

class Game {
    var coins = 300
    /** Le vasche del giocatore (da 1 a [Catalog.MAX_TANKS]); vuota finché non sceglie la prima. */
    val tanks = mutableListOf<Tank>()
    var current = 0
    val discovered = mutableSetOf<String>()
    val claimed = mutableSetOf<String>()
    val goalsClaimed = mutableSetOf<String>()
    /** Stili comprati, come "sand:id" o "bg:id". */
    val styles = mutableSetOf<String>()
    /** Colori trovati, come "specie:colore". */
    val morphsFound = mutableSetOf<String>()
    var named = false
    var rareBorn = false
    var mWater = 0
    var mSell = 0
    var coinFrac = 0f
    var nextId = 1L
    var lastStepMs = System.currentTimeMillis()
    var day = LocalDate.now().toString()
    var mFeed = 0
    var mClean = 0
    var mHatch = 0
    var eventTimer = 600f
    val events = ArrayList<String>()

    /** Ritmo della simulazione (impostazioni): 1 normale, 0.5 rilassato. Non viene salvato. */
    var pace = 1f
    /** Riproduzione spontanea (impostazioni). Non viene salvata. */
    var autoBreed = true

    val tank: Tank get() = tanks[current]
    val fish: MutableList<Fish> get() = tank.fish
    val eggs: MutableList<Egg> get() = tank.eggs

    fun quality(): Float = tank.quality()
    fun plants(): Int = tank.plants()

    fun addFish(t: Tank, speciesId: String, adult: Boolean, morph: Int = 0, sizeGene: Float = 1f): Fish {
        val f = Fish(nextId++, speciesId, morph, sizeGene)
        f.age = if (adult) Catalog.ADULT_AGE + 60f else 0f
        if (f.species.bottom) f.y = 0.8f + Random.nextFloat() * 0.12f
        if (f.species.crawler) f.y = FLOOR_Y + Random.nextFloat() * 0.02f
        f.side = t.bestSide(f.species)
        if (t.divider) f.x = if (f.side == 0) 0.08f + Random.nextFloat() * 0.36f else 0.56f + Random.nextFloat() * 0.36f
        f.tx = f.x
        f.ty = f.y
        t.fish.add(f)
        discovered.add(speciesId)
        morphsFound.add("$speciesId:$morph")
        return f
    }

    private fun stepTank(t: Tank, dt: Float): Float {
        val n = t.fish.size
        var income = 0f
        for (f in t.fish) {
            f.age += dt
            f.hunger = min(1f, f.hunger + dt / 7200f * pace)
            var target = 1f - f.hunger * 0.5f - t.pollution * 0.8f - t.glass * 0.1f
            if (n > t.def.capacity) target -= 0.2f
            when (f.species.temper) {
                Temper.SHY -> if (n > 8) target -= 0.15f
                Temper.SOCIABLE -> if (t.fish.count { it.speciesId == f.speciesId && t.sameSide(it, f) } < 2) target -= 0.1f
                else -> {}
            }
            if (t.enemiesOf(f).isNotEmpty()) target -= 0.35f
            // ambiente: temperatura, pH e ossigeno
            val b = f.species.bio
            val off = max(b.tMin - t.temp, t.temp - b.tMax)
            if (off > 0f) target -= 0.15f + min(0.3f, off * 0.08f)
            val ph = t.phNow()
            if (ph < b.phMin - 0.05f || ph > b.phMax + 0.05f) target -= 0.1f
            val lowO2 = t.oxygen() < b.o2Min
            if (lowO2) target -= 0.25f
            if (f.sick) target -= 0.3f
            target = target.coerceIn(0f, 1f)
            f.happiness += (target - f.happiness) * min(1f, dt * 0.02f)
            if (!f.sick) {
                val risk = max(0f, t.pollution - 0.5f) + max(0f, f.hunger - 0.9f) +
                    (if (off > 1f) 0.15f else 0f) + (if (lowO2) 0.1f else 0f)
                if (risk > 0f && Random.nextFloat() < risk * dt * 0.0004f * pace) f.sick = true
                f.health = min(1f, f.health + dt * 0.0003f)
            } else {
                f.health = max(0.15f, f.health - dt * 0.0002f)
                // in acqua pulita e a pancia piena guariscono anche da soli, piano piano
                if (t.pollution < 0.3f && f.hunger < 0.5f && Random.nextFloat() < dt * 0.0003f) {
                    f.sick = false
                    f.health = 0.6f
                }
            }
            val grown = if (f.adult) 1f else 0.3f
            income += f.happiness * 0.012f * (1 + f.species.rarity) * grown * Catalog.morph(f.morph).value
        }

        val sifters = t.count(Trait.SIFTER)
        // Taratura: una vasca a metà capienza con il filtro base diventa "sporca" in circa 24 ore reali.
        // Filtro, piante e animali puliscono, ma non fermano mai del tutto lo sporco (minimo 15% della produzione).
        val load = n.toFloat() / t.def.capacity.coerceAtLeast(1)
        val produced = if (n == 0) 0f else (0.25f + 0.75f * load) * 0.000012f * (1f + t.glass * 0.5f) * pace
        val cleaned = t.filter * 0.0000012f + t.plants() * 0.0000006f
        // chi setaccia il fondale lo pulisce davvero: con abbastanza animali l'acqua torna limpida
        t.pollution += (produced - minOf(cleaned, produced * 0.85f) - sifters * 0.000003f) * dt
        t.pollution = t.pollution.coerceIn(0f, 1f)
        // chi bruca le alghe pulisce il vetro: uno rallenta lo sporco di molto, due lo tengono pulito
        val grazers = t.count(Trait.ALGAE)
        t.glass = (t.glass + dt * (0.00005f * pace - grazers * 0.00003f)).coerceIn(0f, 1f)
        // il riscaldatore porta l'acqua alla temperatura impostata, piano piano
        val dT = t.tempSet - t.temp
        t.temp += dT.coerceIn(-dt * 0.01f, dt * 0.01f)

        // riproduzione spontanea: coppie adulte, sane e felici della stessa specie
        if (autoBreed && t.eggs.size < 2 && t.fish.size + t.eggs.size < t.def.capacity && t.quality() > 0.55f) {
            val ready = t.fish.filter { it.adult && !it.sick && it.happiness > 0.65f && it.hunger < 0.6f }
            val pairs = ready.groupBy { it.speciesId to (if (t.divider) it.side else 0) }.values
                .filter { it.size >= (if (it[0].species.has(Trait.SPLIT)) 1 else 2) }
            for (group in pairs) {
                if (Random.nextFloat() < dt * 0.00006f) {
                    val a = group.random()
                    val split = a.species.has(Trait.SPLIT)
                    val b = if (split) a else group.filter { it.id != a.id }.random()
                    t.eggs.add(makeEgg(t, a, b))
                    events.add(
                        when {
                            split -> "${t.def.name}: ${a.species.name.lowercase()} si sta dividendo in due!"
                            a.species.kind == Kind.SHRIMP || a.species.kind == Kind.CRAYFISH -> "${t.def.name}: una femmina di ${a.species.name.lowercase()} porta le uova!"
                            else -> "${t.def.name}: due ${a.species.name.lowercase()} hanno deposto le uova!"
                        },
                    )
                    break
                }
            }
        }

        val iter = t.eggs.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            e.remaining -= dt
            if (e.remaining <= 0f) {
                iter.remove()
                val baby = addFish(t, e.speciesId, false, e.morph, e.sizeGene)
                if (t.divider) {
                    baby.side = e.side
                    baby.x = if (e.side == 0) 0.25f else 0.75f
                    baby.tx = baby.x
                }
                baby.hunger = 0.2f
                mHatch++
                if (!baby.species.inShop) rareBorn = true
                val col = if (baby.morph != 0) " ${Catalog.morph(baby.morph).name.lowercase()}" else ""
                events.add(
                    if (baby.species.has(Trait.SPLIT)) "${t.def.name}: si è formata una nuova ${baby.species.name.lowercase()}!"
                    else "${t.def.name}: è nato ${baby.species.kind.baby}, ${baby.species.name}$col!",
                )
            }
        }
        return income
    }

    /** Avanza la simulazione di dt secondi di gioco, in tutte le vasche sbloccate. */
    fun step(dt: Float, offline: Boolean) {
        var income = 0f
        for (t in tanks) if (t.unlocked) income += stepTank(t, dt)

        coinFrac += income * dt
        if (coinFrac >= 1f) {
            val whole = coinFrac.toInt()
            coins += whole
            coinFrac -= whole
        }

        eventTimer -= dt
        if (eventTimer <= 0f) {
            eventTimer = 600f + Random.nextFloat() * 600f
            if (tanks.any { it.fish.isNotEmpty() } && !offline) {
                val tip = 40 + Random.nextInt(100)
                coins += tip
                events.add("Un visitatore ha lasciato $tip monete")
            }
        }
    }

    /** Avanza di dt secondi a blocchi, per recuperare il tempo passato a app chiusa. */
    fun advance(seconds: Float) {
        if (tanks.isEmpty()) return
        var left = min(seconds, 8f * 3600f)
        val offline = left > 5f
        while (left > 0f) {
            val d = min(30f, left)
            step(d, offline)
            left -= d
        }
    }

    fun checkDay() {
        if (tanks.isEmpty()) return
        val today = LocalDate.now().toString()
        if (today != day) {
            day = today
            mFeed = 0
            mClean = 0
            mHatch = 0
            mWater = 0
            mSell = 0
            claimed.clear()
        }
    }

    fun select(i: Int) {
        if (i in tanks.indices) current = i
    }

    /** Crea una vasca nuova (gratis, massimo [Catalog.MAX_TANKS]) e ci passa subito. */
    fun createTank(name: String, kind: TankKind, size: TankSize, sand: String, bg: String, temp: Float, starter: Boolean = false): Boolean {
        if (tanks.size >= Catalog.MAX_TANKS) {
            events.add("Hai già ${Catalog.MAX_TANKS} vasche")
            return false
        }
        val (liters, cap) = Catalog.tankSpec(kind, size)
        val nm = name.trim().ifEmpty { "Vasca ${tanks.size + 1}" }.take(20)
        val t0 = (Math.round(temp * 2f) / 2f).coerceIn(Catalog.TEMP_MIN, Catalog.TEMP_MAX)
        val def = TankDef(tanks.size, nm, kind, liters, cap, 0, t0, if (kind == TankKind.FRESH) 7.0f else 8.2f)
        val t = Tank(def)
        t.sand = sand
        t.bg = bg
        t.addBase()
        tanks.add(t)
        current = tanks.size - 1
        events.add("Nuova vasca: $nm")
        if (starter) {
            val ids = when (kind) {
                TankKind.JELLY -> listOf("medusa_luna")
                TankKind.SALT -> listOf("pagliaccio", "pagliaccio")
                else -> listOf("neon", "neon", "guppy")
            }
            for (id in ids) if (t.blocker(Catalog.byId(id)) == null) addFish(t, id, true)
        }
        return true
    }

    /** Prima vasca della partita, scelta all'avvio. */
    fun startWith(kind: TankKind, name: String) {
        createTank(name.ifBlank { Catalog.defaultName(kind) }, kind, TankSize.MEDIUM, "auto", "auto", Catalog.defaultTemp(kind), starter = true)
        events.clear()
    }

    fun feed() {
        if (fish.isEmpty()) return
        for (f in fish) f.hunger = max(0f, f.hunger - 0.7f)
        tank.pollution = min(1f, tank.pollution + 0.004f * fish.size)
        mFeed++
    }

    fun clean() {
        tank.glass = 0f
        mClean++
        val tip = 5 + Random.nextInt(11)
        coins += tip
        events.add("Vetro splendente! +$tip monete")
    }

    fun buyDivider(): Boolean {
        if (tank.divider) return false
        if (coins < Catalog.DIVIDER_PRICE) {
            events.add("Monete insufficienti")
            return false
        }
        coins -= Catalog.DIVIDER_PRICE
        tank.divider = true
        // ognuno va dal lato dove ha meno nemici
        for (f in tank.fish) f.side = 0
        for (f in tank.fish.sortedByDescending { tank.enemiesOf(it).size }) {
            f.side = 0
            val c0 = tank.enemiesOf(f).size
            f.side = 1
            val c1 = tank.enemiesOf(f).size
            f.side = if (c0 < c1) 0 else if (c1 < c0) 1 else if (tank.fish.count { it.side == 0 } <= tank.fish.count { it.side == 1 }) 0 else 1
            f.x = if (f.side == 0) 0.25f else 0.75f
            f.tx = f.x
        }
        events.add("Separé montato: i pesci sono stati divisi")
        return true
    }

    fun moveSide(f: Fish) {
        if (!tank.divider) return
        f.side = 1 - f.side
        f.x = if (f.side == 0) 0.3f else 0.7f
        f.tx = f.x
    }

    fun changeWater() {
        tank.pollution *= 0.75f
        mWater++
    }

    fun buyFish(id: String): Boolean {
        val sp = Catalog.byId(id)
        tank.blocker(sp)?.let {
            events.add("${sp.name}: $it")
            return false
        }
        if (tank.full()) {
            events.add("La vasca è piena")
            return false
        }
        if (coins < sp.price) {
            events.add("Monete insufficienti")
            return false
        }
        coins -= sp.price
        addFish(tank, id, true)
        return true
    }

    fun buyDecor(id: String): Boolean {
        val d = Catalog.decor(id) ?: return false
        if (!tank.acceptsDecor(d)) return false
        if (tank.shopDecorCount() >= Catalog.MAX_DECOR) {
            events.add("La vasca è piena di arredi (max ${Catalog.MAX_DECOR})")
            return false
        }
        if (coins < d.price) {
            events.add("Monete insufficienti")
            return false
        }
        coins -= d.price
        tank.addDecor(id)
        return true
    }

    fun filterCost(): Int = 200 * tank.filter

    fun upgradeFilter(): Boolean {
        if (tank.filter >= Catalog.MAX_FILTER) return false
        if (coins < filterCost()) {
            events.add("Monete insufficienti")
            return false
        }
        coins -= filterCost()
        tank.filter++
        return true
    }

    fun sellPrice(f: Fish): Int {
        val q = 0.5f + 0.4f * f.happiness + 0.2f * f.health
        val grown = if (f.adult) 1f else 0.5f
        return (f.species.price * q * grown * Catalog.morph(f.morph).value * f.sizeGene).toInt()
    }

    fun sell(f: Fish) {
        if (f.favorite) return
        coins += sellPrice(f)
        fish.remove(f)
        mSell++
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

    fun sickCount(): Int = fish.count { it.sick }

    /** Curarli tutti insieme costa il 20% in meno. */
    fun cureAllCost(): Int = (sickCount() * Catalog.CURE_COST * 0.8f).toInt().coerceAtLeast(if (sickCount() > 0) 1 else 0)

    fun cureAll() {
        val n = sickCount()
        if (n == 0) return
        val cost = cureAllCost()
        if (coins < cost) {
            events.add("Monete insufficienti")
            return
        }
        coins -= cost
        for (f in fish) if (f.sick) {
            f.sick = false
            f.health = 0.7f
        }
        events.add(if (n == 1) "Pesce curato" else "$n pesci curati")
    }

    fun ownsStyle(key: String): Boolean = key.endsWith(":auto") || key in styles

    fun useSand(id: String) {
        val st = Catalog.sand(id)
        val key = "sand:$id"
        if (!ownsStyle(key)) {
            if (coins < st.price) { events.add("Monete insufficienti"); return }
            coins -= st.price
            styles.add(key)
        }
        tank.sand = id
    }

    fun useBg(id: String) {
        val st = Catalog.bg(id)
        val key = "bg:$id"
        if (!ownsStyle(key)) {
            if (coins < st.price) { events.add("Monete insufficienti"); return }
            coins -= st.price
            styles.add(key)
        }
        tank.bg = id
    }

    /** Perché questi due non possono avere piccoli (null = possono). */
    fun breedProblem(a: Fish, b: Fish): String? = when {
        (!a.species.isFish || !b.species.isFish) && a.speciesId != b.speciesId -> "Gli invertebrati si riproducono solo con la loro specie"
        else -> null
    }

    fun canBreed(a: Fish?, b: Fish?): Boolean {
        if (a == null || b == null || a.id == b.id) return false
        if (breedProblem(a, b) != null) return false
        return a.adult && b.adult && !a.sick && !b.sick && eggs.size < 3 && coins >= Catalog.BREED_COST
    }

    // ---------------------------------------------------------------- cambio vasca e temperatura

    fun tankOf(f: Fish): Tank? = tanks.firstOrNull { it.fish.contains(f) }

    /** Perché [f] non può andare nella vasca [i] (null = può). */
    fun moveProblem(f: Fish, i: Int): String? {
        val to = tanks.getOrNull(i) ?: return "Vasca inesistente"
        if (tankOf(f) === to) return "È già in questa vasca"
        if (!to.unlocked) return "Vasca ancora bloccata"
        if (to.full()) return "La vasca è piena"
        return to.blocker(f.species)
    }

    fun moveFish(f: Fish, i: Int): Boolean {
        val problem = moveProblem(f, i)
        if (problem != null) {
            events.add(problem)
            return false
        }
        val from = tankOf(f) ?: return false
        val to = tanks[i]
        from.fish.remove(f)
        f.side = to.bestSide(f.species)
        f.x = if (to.divider) (if (f.side == 0) 0.25f else 0.75f) else 0.15f + Random.nextFloat() * 0.7f
        f.y = when {
            f.species.crawler -> FLOOR_Y + Random.nextFloat() * 0.02f
            f.species.bottom -> 0.82f + Random.nextFloat() * 0.1f
            else -> 0.2f + Random.nextFloat() * 0.5f
        }
        f.tx = f.x
        f.ty = f.y
        f.scare = 0f
        f.pause = 1f
        to.fish.add(f)
        events.add("${f.label} ora vive in ${to.def.name}")
        return true
    }

    fun setTemp(c: Float) {
        tank.tempSet = (Math.round(c * 2f) / 2f).coerceIn(Catalog.TEMP_MIN, Catalog.TEMP_MAX)
    }

    fun buyAerator(): Boolean {
        if (tank.aerator) return false
        if (coins < Catalog.AERATOR_PRICE) {
            events.add("Monete insufficienti")
            return false
        }
        coins -= Catalog.AERATOR_PRICE
        tank.aerator = true
        events.add("Aeratore acceso: più ossigeno nell'acqua")
        return true
    }

    fun startBreeding(a: Fish, b: Fish) {
        if (!canBreed(a, b)) return
        coins -= Catalog.BREED_COST
        eggs.add(makeEgg(tank, a, b))
    }

    private fun makeEgg(t: Tank, a: Fish, b: Fish): Egg {
        val child = if (a.species.isFish && b.species.isFish && Random.nextFloat() < 0.08f) Catalog.rareFor(a.species.water)
        else if (Random.nextBoolean()) a.speciesId else b.speciesId
        val r = Random.nextFloat()
        val morph = when {
            r < Catalog.MUTATION -> 1 + Random.nextInt(Catalog.morphs.size - 1)
            r < Catalog.MUTATION + (1f - Catalog.MUTATION) / 2f -> a.morph
            else -> b.morph
        }
        val size = ((a.sizeGene + b.sizeGene) / 2f + (Random.nextFloat() - 0.5f) * 0.12f).coerceIn(0.85f, 1.2f)
        return Egg(child, Catalog.EGG_TIME, morph, size, if (t.divider) a.side else 0)
    }

    /** Probabilità dei colori di un piccolo nato da [a] e [b]. */
    fun morphOdds(a: Fish, b: Fish): List<Pair<Int, Float>> {
        val m = LinkedHashMap<Int, Float>()
        val half = (1f - Catalog.MUTATION) / 2f
        m[a.morph] = (m[a.morph] ?: 0f) + half
        m[b.morph] = (m[b.morph] ?: 0f) + half
        val each = Catalog.MUTATION / (Catalog.morphs.size - 1)
        for (i in 1 until Catalog.morphs.size) m[i] = (m[i] ?: 0f) + each
        return m.entries.map { it.key to it.value }.sortedByDescending { it.second }
    }

    fun dailyProgress(id: String): Int = when (id) {
        "clean" -> mClean
        "feed" -> mFeed
        "water" -> mWater
        "hatch" -> mHatch
        "sell" -> mSell
        else -> 0
    }

    fun goalProgress(id: String): Int = when (id) {
        "g_name" -> if (named) 1 else 0
        "g_decor5" -> tanks.sumOf { it.shopDecorCount() }
        "g_fiume" -> if (tanks.size >= 3) 1 else 0
        "g_barriera" -> if (tanks.size >= 4) 1 else 0
        "g_species10", "g_species20", "g_species35" -> discovered.size
        "g_invert" -> tanks.sumOf { t -> t.fish.count { !it.species.isFish } }
        "g_morph" -> if (morphsFound.any { !it.endsWith(":0") }) 1 else 0
        "g_morph6" -> morphsFound.map { it.substringAfter(':') }.filter { it != "0" }.toSet().size
        "g_rare" -> if (rareBorn) 1 else 0
        "g_fish30" -> tanks.sumOf { it.fish.size }
        else -> 0
    }

    fun claimDaily(m: Mission) {
        if (dailyProgress(m.id) >= m.target && m.id !in claimed) {
            claimed.add(m.id)
            coins += m.reward
        }
    }

    fun claimGoal(m: Mission) {
        if (goalProgress(m.id) >= m.target && m.id !in goalsClaimed) {
            goalsClaimed.add(m.id)
            coins += m.reward
        }
    }

    fun rename(f: Fish, n: String) {
        f.name = n.trim().take(16)
        if (f.name.isNotEmpty()) named = true
    }

    fun claimable(): Int =
        Catalog.daily.count { dailyProgress(it.id) >= it.target && it.id !in claimed } +
            Catalog.goals.count { goalProgress(it.id) >= it.target && it.id !in goalsClaimed }

    fun toJson(): String {
        val o = JSONObject()
        o.put("v", 5)
        o.put("coins", coins)
        o.put("current", current)
        o.put("coinFrac", coinFrac.toDouble())
        o.put("nextId", nextId)
        o.put("lastStepMs", lastStepMs)
        o.put("day", day)
        o.put("mFeed", mFeed)
        o.put("mClean", mClean)
        o.put("mHatch", mHatch)
        o.put("eventTimer", eventTimer.toDouble())
        o.put("discovered", JSONArray(discovered.toList()))
        o.put("claimed", JSONArray(claimed.toList()))
        o.put("goalsClaimed", JSONArray(goalsClaimed.toList()))
        o.put("morphsFound", JSONArray(morphsFound.toList()))
        o.put("named", named)
        o.put("styles", JSONArray(styles.toList()))
        o.put("rareBorn", rareBorn)
        o.put("mWater", mWater)
        o.put("mSell", mSell)
        val ta = JSONArray()
        for (t in tanks) {
            val tj = JSONObject()
            tj.put("unlocked", t.unlocked)
            tj.put("name", t.def.name)
            tj.put("kind", t.def.kind.name)
            tj.put("liters", t.def.liters)
            tj.put("cap", t.def.capacity)
            tj.put("defTemp", t.def.temp.toDouble())
            tj.put("defPh", t.def.ph.toDouble())
            tj.put("pollution", t.pollution.toDouble())
            tj.put("glass", t.glass.toDouble())
            tj.put("filter", t.filter)
            tj.put("sand", t.sand)
            tj.put("bg", t.bg)
            tj.put("divider", t.divider)
            tj.put("temp", t.temp.toDouble())
            tj.put("tempSet", t.tempSet.toDouble())
            tj.put("aerator", t.aerator)
            tj.put("decorP", JSONArray().also { arr ->
                for (p in t.decor) arr.put(JSONObject().put("id", p.id).put("x", p.x.toDouble()).put("b", p.base.toDouble()))
            })
            tj.put("fish", fishJson(t.fish))
            tj.put("eggs", eggsJson(t.eggs))
            ta.put(tj)
        }
        o.put("tanks", ta)
        return o.toString()
    }

    companion object {
        /** Partita vuota: la prima vasca la sceglie il giocatore all'avvio. */
        fun newGame(): Game = Game()

        private fun strings(a: JSONArray?): List<String> {
            if (a == null) return emptyList()
            return (0 until a.length()).map { a.getString(it) }
        }

        private fun fishJson(list: List<Fish>): JSONArray {
            val fa = JSONArray()
            for (f in list) {
                val j = JSONObject()
                j.put("id", f.id)
                j.put("sp", f.speciesId)
                j.put("morph", f.morph)
                j.put("size", f.sizeGene.toDouble())
                j.put("name", f.name)
                j.put("side", f.side)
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
            return fa
        }

        private fun eggsJson(list: List<Egg>): JSONArray {
            val ea = JSONArray()
            for (e in list) {
                val j = JSONObject()
                j.put("sp", e.speciesId)
                j.put("rem", e.remaining.toDouble())
                j.put("morph", e.morph)
                j.put("size", e.sizeGene.toDouble())
                j.put("side", e.side)
                ea.put(j)
            }
            return ea
        }

        private fun readFish(fa: JSONArray?, into: MutableList<Fish>) {
            if (fa == null) return
            for (i in 0 until fa.length()) {
                val j = fa.getJSONObject(i)
                val f = Fish(j.getLong("id"), j.getString("sp"), j.optInt("morph", 0), j.optDouble("size", 1.0).toFloat())
                f.name = j.optString("name", "")
                f.side = j.optInt("side", 0)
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
                into.add(f)
            }
        }

        private fun readEggs(ea: JSONArray?, into: MutableList<Egg>) {
            if (ea == null) return
            for (i in 0 until ea.length()) {
                val j = ea.getJSONObject(i)
                into.add(Egg(j.getString("sp"), j.optDouble("rem", 60.0).toFloat(), j.optInt("morph", 0), j.optDouble("size", 1.0).toFloat(), j.optInt("side", 0)))
            }
        }

        private fun readTank(tj: JSONObject, t: Tank, legacyRoot: Boolean) {
            if (!legacyRoot) t.unlocked = tj.optBoolean("unlocked", t.unlocked) || t.def.price == 0
            t.pollution = tj.optDouble("pollution", 0.1).toFloat()
            t.glass = tj.optDouble("glass", 0.1).toFloat()
            t.filter = tj.optInt("filter", 1)
            t.sand = tj.optString("sand", "auto")
            t.bg = tj.optString("bg", "auto")
            t.divider = tj.optBoolean("divider", false)
            t.aerator = tj.optBoolean("aerator", false)
            if (tj.has("tempSet")) {
                t.tempSet = tj.optDouble("tempSet", t.def.temp.toDouble()).toFloat()
                t.temp = tj.optDouble("temp", t.tempSet.toDouble()).toFloat()
            }
            val dp = tj.optJSONArray("decorP")
            if (dp != null) {
                for (i in 0 until dp.length()) {
                    val o = dp.getJSONObject(i)
                    val d = Catalog.decor(o.getString("id")) ?: continue
                    t.decor.add(Placed(d.id, o.optDouble("x", d.x.toDouble()).toFloat(), o.optDouble("b", d.base.toDouble()).toFloat()))
                }
            } else {
                for (id in strings(tj.optJSONArray("decor"))) t.addDecor(id)
            }
            readFish(tj.optJSONArray("fish"), t.fish)
            readEggs(tj.optJSONArray("eggs"), t.eggs)
        }

        fun fromJson(s: String): Game {
            val o = JSONObject(s)
            val g = Game()
            g.coins = o.optInt("coins", 300)
            g.coinFrac = o.optDouble("coinFrac", 0.0).toFloat()
            g.nextId = o.optLong("nextId", 1L)
            g.lastStepMs = o.optLong("lastStepMs", System.currentTimeMillis())
            g.day = o.optString("day", g.day)
            g.mFeed = o.optInt("mFeed", 0)
            g.mClean = o.optInt("mClean", 0)
            g.mHatch = o.optInt("mHatch", 0)
            g.eventTimer = o.optDouble("eventTimer", 600.0).toFloat()
            g.discovered.addAll(strings(o.optJSONArray("discovered")))
            g.claimed.addAll(strings(o.optJSONArray("claimed")))
            g.goalsClaimed.addAll(strings(o.optJSONArray("goalsClaimed")))
            g.morphsFound.addAll(strings(o.optJSONArray("morphsFound")))
            g.named = o.optBoolean("named", false)
            g.styles.addAll(strings(o.optJSONArray("styles")))
            g.rareBorn = o.optBoolean("rareBorn", false)
            g.mWater = o.optInt("mWater", 0)
            g.mSell = o.optInt("mSell", 0)
            val ta = o.optJSONArray("tanks")
            val ver = o.optInt("v", 1)
            if (ver >= 5 && ta != null) {
                for (i in 0 until ta.length()) {
                    val tj = ta.getJSONObject(i)
                    val kind = try { TankKind.valueOf(tj.optString("kind", "FRESH")) } catch (e: Exception) { TankKind.FRESH }
                    val def = TankDef(
                        i, tj.optString("name", "Vasca ${i + 1}"), kind, tj.optInt("liters", 150), tj.optInt("cap", 14), 0,
                        tj.optDouble("defTemp", Catalog.defaultTemp(kind).toDouble()).toFloat(),
                        tj.optDouble("defPh", if (kind == TankKind.FRESH) 7.0 else 8.2).toFloat(),
                    )
                    val t = Tank(def)
                    readTank(tj, t, false)
                    t.unlocked = true
                    g.tanks.add(t)
                }
            } else if (ver >= 3 && ta != null) {
                for (d in Catalog.tanks) g.tanks.add(Tank(d))
                for (i in 0 until minOf(ta.length(), g.tanks.size)) readTank(ta.getJSONObject(i), g.tanks[i], false)
            } else {
                for (d in Catalog.tanks) g.tanks.add(Tank(d))
                // salvataggi fino alla 0.4: vasca mista + Fiume + Barriera.
                // I pesci vanno nella vasca della loro acqua; le vasche pagate vengono rimborsate.
                g.tanks[0].fish.clear(); g.tanks[1].fish.clear()
                val old = ArrayList<JSONObject>()
                if (ta == null) old.add(o) else for (i in 0 until ta.length()) old.add(ta.getJSONObject(i))
                for ((i, tj) in old.withIndex()) {
                    if (i > 0 && !tj.optBoolean("unlocked", false)) continue
                    if (i == 1) g.coins += 600
                    if (i == 2) g.coins += 900
                    val tmp = Tank(Catalog.tanks[0])
                    readTank(tj, tmp, true)
                    for (t in listOf(g.tanks[0], g.tanks[1])) {
                        if (i == 0 || (i == 1 && t.def.kind == TankKind.FRESH) || (i == 2 && t.def.kind == TankKind.SALT)) {
                            t.pollution = tmp.pollution
                            t.glass = tmp.glass
                            t.filter = maxOf(t.filter, tmp.filter)
                            if (tmp.sand != "auto") t.sand = tmp.sand
                            if (tmp.bg != "auto") t.bg = tmp.bg
                        }
                        for (p in tmp.decor) if (p.def?.let { t.acceptsDecor(it) } == true) t.decor.add(p)
                    }
                    for (f in tmp.fish) (if (f.species.water == Water.FRESH) g.tanks[0] else g.tanks[1]).fish.add(f)
                    for (e in tmp.eggs) (if (Catalog.byId(e.speciesId).water == Water.FRESH) g.tanks[0] else g.tanks[1]).eggs.add(e)
                }
            }
            // salvataggi fino alla 0.8: le vasche bloccate spariscono (non le aveva pagate) e sassi e corallo diventano spostabili
            if (ver < 5) {
                val savedCurrent = o.optInt("current", 0)
                val keep = g.tanks.indices.filter { g.tanks[it].unlocked }
                val kept = keep.map { g.tanks[it] }
                g.tanks.clear()
                g.tanks.addAll(kept)
                for (t in g.tanks) t.addBase()
                g.current = keep.indexOf(savedCurrent).coerceAtLeast(0)
            }
            for (t in g.tanks) for (f in t.fish) g.morphsFound.add("${f.speciesId}:${f.morph}")
            // salvataggi senza riscaldatore: si parte dalla temperatura migliore per chi c'è già
            if (o.optInt("v", 1) < 4) for (t in g.tanks) {
                t.tempSet = t.bestTemp()
                t.temp = t.tempSet
            }
            if (ver >= 5) g.current = o.optInt("current", 0)
            g.current = g.current.coerceIn(0, maxOf(0, g.tanks.size - 1))
            return g
        }
    }
}
