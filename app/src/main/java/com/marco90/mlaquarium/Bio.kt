package com.marco90.mlaquarium

/** Che tipo di animale è: decide come viene disegnato e come si muove. */
enum class Kind(val label: String, val baby: String) {
    FISH("Pesce", "un pesciolino"),
    SHRIMP("Gamberetto", "un gamberetto"),
    SNAIL("Lumaca", "una lumachina"),
    CRAYFISH("Gambero", "un gamberetto"),
    STAR("Stella marina", "una stellina"),
    URCHIN("Riccio di mare", "un riccio"),
    HERMIT("Paguro", "un paguro"),
    ANEMONE("Anemone", "una nuova anemone"),
    OCTOPUS("Polpo", "un polpetto"),
    JELLY("Medusa", "una piccola medusa"),
}

/** Comportamenti particolari, usati dalla simulazione e dalle animazioni. */
enum class Trait {
    /** Bruca le alghe: il vetro si sporca più piano. */
    ALGAE,
    /** Rimesta la sabbia: l'acqua si sporca un po' meno. */
    SIFTER,
    /** Pulisce gli altri pesci: va da loro e loro si fermano. */
    CLEANER,
    /** Pesce pagliaccio: vive tra i tentacoli di un'anemone. */
    CLOWN,
    /** Banco molto stretto. */
    SCHOOL,
    /** Risale di scatto in superficie a prendere aria (Corydoras). */
    AIR,
    /** Si attacca al vetro e agli arredi. */
    GLASS,
    /** Resta ferma nello stesso punto. */
    SESSILE,
    /** Si riproduce dividendosi: basta un solo adulto. */
    SPLIT,
    /** Predatore: non può vivere con le sue prede (gli altri animali della stessa acqua). */
    PREDATOR,
}

/** Scheda biologica di una specie. Temperatura in °C, ossigeno 1 basso · 2 medio · 3 alto. */
class Bio(
    val sci: String,
    val habitat: String,
    val size: String,
    val tMin: Float,
    val tMax: Float,
    val phMin: Float,
    val phMax: Float,
    val o2: Int,
    val diet: String,
    val behavior: String,
    val compat: String,
    val env: String,
    val repro: String,
    val anim: String,
    val traits: Set<Trait> = emptySet(),
    /** Litri minimi della vasca. */
    val minL: Int = 0,
) {
    /** Ossigeno minimo, in percentuale di saturazione. */
    val o2Min: Float get() = when (o2) { 1 -> 0.55f; 2 -> 0.68f; else -> 0.8f }
    val o2Label: String get() = when (o2) { 1 -> "Basso"; 2 -> "Medio"; else -> "Alto" }
    val tempIdeal: Float get() = (tMin + tMax) / 2f
}

object Bios {
    private fun t(vararg x: Trait) = x.toSet()

    private val map: Map<String, Bio> = mapOf(
        // ======================================================== ACQUA DOLCE
        "neon" to Bio(
            "Paracheirodon innesi", "Ruscelli scuri del bacino amazzonico (Perù, Colombia, Brasile)", "4 cm",
            20f, 26f, 6.0f, 7.5f, 2,
            "Onnivoro: mangime fine, piccoli crostacei, larve",
            "Vive in banco, pacifico; di giorno nuota a mezz'acqua", "Pesci piccoli e tranquilli; non con lo scalare, che lo mangia",
            "Acqua tenera, luce soffusa, tante piante", "Ovoparo: depone tra le piante, non cura le uova",
            "La striscia azzurra brilla e cambia riflesso mentre nuota", t(Trait.SCHOOL),
        ),
        "guppy" to Bio(
            "Poecilia reticulata", "Acque dolci di Venezuela, Trinidad e Brasile", "3–6 cm",
            22f, 28f, 6.8f, 8.0f, 2,
            "Onnivoro: mangime, alghe, larve", "Vivace e socievole, i maschi corteggiano di continuo",
            "Con pesci pacifici; il betta gli morde la coda", "Acqua media o dura, piante galleggianti",
            "Viviparo: partorisce piccoli già formati ogni 4 settimane circa", "Coda lunga che ondeggia molto",
        ),
        "platy" to Bio(
            "Xiphophorus maculatus", "Fiumi e paludi dal Messico all'Honduras", "6 cm",
            20f, 26f, 7.0f, 8.0f, 2,
            "Onnivoro, bruca volentieri le alghe", "Pacifico e curioso",
            "Ottimo in comunità", "Acqua dura, piante, spazio per nuotare",
            "Viviparo, molto prolifico", "Pinne arrotondate, nuoto tranquillo",
        ),
        "danio" to Bio(
            "Danio rerio", "Corsi d'acqua di India e Bangladesh", "5 cm",
            18f, 26f, 6.5f, 7.5f, 3,
            "Onnivoro", "Velocissimo, sempre in movimento vicino alla superficie",
            "Robusto, sta bene con quasi tutti", "Acqua mossa e ben ossigenata, vasca lunga",
            "Ovoparo: sparge le uova sul fondo", "Scatti rapidi in banco", t(Trait.SCHOOL),
        ),
        "rosso" to Bio(
            "Carassius auratus", "Acque ferme e lente della Cina orientale (forma selvatica)", "15–25 cm",
            16f, 24f, 7.0f, 8.0f, 3,
            "Onnivoro vorace: mangime, verdure, piccoli invertebrati", "Pacifico, ma mangia tutto ciò che entra in bocca",
            "Vuole acqua fresca: non va con i tropicali; mangia i gamberetti", "Tanto spazio e filtro potente: sporca molto",
            "Ovoparo, in primavera con l'acqua che si scalda", "Coda a ventaglio che ondeggia",
        ),
        "corydoras" to Bio(
            "Corydoras aeneus", "Fondali sabbiosi di fiumi del Sud America", "6–7 cm",
            22f, 27f, 6.0f, 8.0f, 2,
            "Onnivoro di fondo: pastiglie, larve, avanzi", "Vive in gruppo, rovista nella sabbia con i barbigli",
            "Pacifico con tutti", "Sabbia fine (i barbigli si rovinano sulla ghiaia tagliente)",
            "Ovoparo: la femmina attacca le uova al vetro", "Ogni tanto risale di scatto a prendere aria in superficie",
            t(Trait.SIFTER, Trait.AIR),
        ),
        "angelo" to Bio(
            "Pterophyllum scalare", "Fiumi lenti dell'Amazzonia, tra radici e piante", "15 cm (25 cm d'altezza)",
            24f, 30f, 6.0f, 7.5f, 2,
            "Onnivoro predatore: mangia anche pesciolini e gamberetti", "Calmo ma diventa territoriale in coppia",
            "Non con neon, rasbore piccole e gamberetti", "Vasca alta, piante lunghe",
            "Ovoparo: la coppia pulisce una foglia e cura le uova", "Nuoto lento e maestoso, pinne lunghissime",
        ),
        "betta" to Bio(
            "Betta splendens", "Risaie e acque ferme di Thailandia e Cambogia", "6–7 cm",
            24f, 30f, 6.0f, 7.5f, 1,
            "Carnivoro: larve, piccoli crostacei", "Territoriale: i maschi si combattono",
            "Un solo maschio per vasca; morde pesci dalla coda lunga e caccia i gamberetti", "Acqua calda e calma; respira anche aria",
            "Il maschio costruisce un nido di bolle e cura le uova", "Le pinne lunghe ondeggiano come veli",
        ),
        "gourami" to Bio(
            "Trichopodus leerii", "Paludi e acque lente di Malesia, Sumatra e Borneo", "11–12 cm",
            24f, 30f, 6.0f, 7.5f, 1,
            "Onnivoro", "Timido e pacifico", "Con pesci tranquilli; può mangiare i gamberetti appena nati",
            "Superficie calma, piante galleggianti; respira aria", "Il maschio fa un nido di bolle", "Le lunghe pinne ventrali tastano l'acqua",
        ),
        "ramirezi" to Bio(
            "Mikrogeophagus ramirezi", "Llanos di Venezuela e Colombia", "5–7 cm",
            26f, 30f, 5.5f, 7.0f, 2,
            "Onnivoro di fondo", "Ciclide nano, territoriale in coppia", "Con pesci pacifici, non con il betta",
            "Acqua calda e tenera, molto pulita", "Ovoparo su sasso piatto, cure parentali", "Scatti brevi vicino al fondo",
        ),
        "pleco" to Bio(
            "Hypostomus plecostomus", "Fiumi di Guyana e Brasile", "30–50 cm",
            22f, 28f, 6.5f, 7.8f, 2,
            "Erbivoro: alghe, verdure, legno", "Notturno, di giorno resta nascosto",
            "Pacifico con i pesci; può rovinare la pelle dei discus; litiga con l'Ancistrus", "Vasca molto grande, legni e grotte",
            "Ovoparo in grotta, il maschio sorveglia", "Si attacca al vetro con la bocca a ventosa",
            t(Trait.ALGAE, Trait.GLASS),
        ),
        "discus" to Bio(
            "Symphysodon aequifasciatus", "Lagune e rami lenti del Rio delle Amazzoni", "15–20 cm",
            28f, 31f, 5.5f, 7.0f, 2,
            "Carnivoro: larve, mangime per discus", "Pacifico e sensibile, vive in gruppo",
            "Con pesci calmi da acqua calda; non con pesce rosso e pleco", "Acqua calda, tenera e acida, cambi frequenti",
            "I genitori nutrono i piccoli con il muco della pelle", "Nuoto lento a disco",
        ),
        "arcobaleno" to Bio(
            "Poecilia reticulata (varietà rara)", "Varietà nata solo in allevamento", "5 cm",
            22f, 28f, 6.8f, 8.0f, 2,
            "Onnivoro", "Vivace e socievole", "Come il guppy: il betta gli morde la coda",
            "Come il guppy", "Viviparo; nasce raramente da una coppia di acqua dolce", "Coda arcobaleno lunghissima",
        ),
        "panda" to Bio(
            "Corydoras panda", "Affluenti del Rio Ucayali e del Pachitea, Perù", "5 cm",
            20f, 25f, 6.0f, 7.5f, 2,
            "Onnivoro di fondo: pastiglie, larve, avanzi", "Pacifico, sempre in gruppo di almeno 6",
            "Va d'accordo con tutti", "Sabbia fine, acqua fresca per un tropicale e ben pulita",
            "Ovoparo: uova adesive su vetro e foglie", "Rovista nella sabbia e risale di scatto a prendere aria",
            t(Trait.SIFTER, Trait.AIR),
        ),
        "ancistrus" to Bio(
            "Ancistrus cf. cirrhosus", "Fiumi dell'Amazzonia con legni sommersi", "12–15 cm",
            23f, 27f, 6.5f, 7.6f, 2,
            "Erbivoro: alghe, verdure, legno", "Tranquillo, più attivo la sera",
            "Pacifico con i pesci, litiga con altri pleco per le tane", "Un legno da raschiare e una grotta",
            "Il maschio custodisce le uova in grotta e le ventila", "Si attacca al vetro e raschia le alghe; i maschi hanno i 'baffi'",
            t(Trait.ALGAE, Trait.GLASS),
        ),
        "rasbora" to Bio(
            "Trigonostigma heteromorpha", "Torbiere e ruscelli di Malesia, Singapore e Sumatra", "4,5 cm",
            23f, 28f, 6.0f, 7.5f, 2,
            "Onnivoro: mangime fine, larve", "Banco serrato e pacifico",
            "Con pesci piccoli; non con lo scalare", "Acqua tenera, piante, luce morbida",
            "Ovoparo: depone sotto le foglie larghe", "Nuota in un banco stretto e compatto", t(Trait.SCHOOL),
        ),
        "zanzara" to Bio(
            "Boraras brigittae", "Torbiere acide del Borneo", "2 cm",
            24f, 28f, 5.0f, 7.0f, 2,
            "Micropredatore: mangime finissimo, piccoli crostacei", "Minuscola e timida, in banco",
            "Solo con animali piccoli; lo scalare la mangia", "Acqua tenera e acida, tante piante",
            "Ovoparo, depone tra il muschio", "Banco compatto di pesciolini rossi", t(Trait.SCHOOL),
        ),
        "caridina" to Bio(
            "Caridina cantonensis var. Crystal Red", "Ruscelli della Cina meridionale (forma selvatica)", "2,5–3 cm",
            20f, 24f, 6.0f, 7.0f, 2,
            "Biofilm, alghe, avanzi, mangime per gamberetti", "Pacifica, sempre al lavoro sul fondo",
            "Solo con pesci piccoli e pacifici; preda di betta, scalare e gamberi", "Acqua fresca, tenera e acida, molto stabile",
            "La femmina porta le uova sotto l'addome; nascono gamberetti già formati", "Le zampette brucano il fondo; se spaventata scatta all'indietro con la coda",
        ),
        "cherry" to Bio(
            "Neocaridina davidi var. Red", "Fiumi di Cina e Taiwan (forma selvatica)", "3 cm",
            18f, 27f, 6.5f, 8.0f, 1,
            "Alghe, biofilm, avanzi", "Pacifica e operosa",
            "Con pesci piccoli; preda di betta, scalare, pesce rosso e gamberi", "Molto adattabile, ama il muschio",
            "Porta le uova sotto l'addome per 3 settimane; molto prolifica", "Antenne che si muovono di continuo, scatto all'indietro se si spaventa",
        ),
        "neritina" to Bio(
            "Vittina natalensis (Neritina zebra)", "Estuari e mangrovie dell'Africa orientale", "2–2,5 cm",
            22f, 28f, 7.0f, 8.5f, 1,
            "Alghe, anche le più dure sul vetro", "Lentissima e pacifica",
            "Con tutti", "Acqua dura (il guscio ha bisogno di calcio)",
            "Depone uova bianche sui sassi; nel gioco le uova schiudono anche in vasca", "Striscia sul vetro e si chiude nel guscio se tocchi la vasca",
            t(Trait.ALGAE, Trait.GLASS),
        ),
        "cpo" to Bio(
            "Cambarellus patzcuarensis 'Orange'", "Lago di Pátzcuaro, Messico", "4 cm",
            18f, 25f, 7.0f, 8.0f, 2,
            "Onnivoro: avanzi, pastiglie, piccoli invertebrati", "Gambero nano curioso, difende la sua tana",
            "Con pesci di mezz'acqua; può mangiare gamberetti e pinzare i pesci di fondo", "Tane, sassi e legni; coperchio chiuso",
            "La femmina porta le uova sotto la coda", "Apre e chiude le chele; se spaventato cammina all'indietro",
        ),

        // ======================================================== ACQUA SALATA
        "pagliaccio" to Bio(
            "Amphiprion ocellaris", "Barriere coralline dell'Indo-Pacifico", "8–11 cm",
            24f, 27f, 8.0f, 8.4f, 2,
            "Onnivoro: mangime marino, piccoli crostacei, alghe", "Vive in coppia dentro un'anemone",
            "Pacifico; litiga con altri pagliacci di specie diversa", "Acqua di barriera stabile, meglio con un'anemone",
            "Ovoparo: depone vicino all'anemone, il maschio cura le uova", "Si strofina tra i tentacoli dell'anemone",
            t(Trait.CLOWN),
        ),
        "damigella" to Bio(
            "Chrysiptera cyanea", "Lagune e barriere dell'Indo-Pacifico", "8 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Onnivoro", "Vivace e un po' prepotente", "Infastidisce i pesci lenti come cavalluccio e mandarino",
            "Rocce con tanti nascondigli", "Ovoparo, il maschio sorveglia le uova", "Scatti veloci tra le rocce",
        ),
        "anthias" to Bio(
            "Pseudanthias squamipinnis", "Pareti di barriera dell'Indo-Pacifico", "15 cm",
            24f, 27f, 8.1f, 8.4f, 3,
            "Zooplancton: più pasti piccoli al giorno", "In gruppo con un maschio e tante femmine",
            "Pacifico", "Corrente forte e tanto ossigeno",
            "Ermafrodita: una femmina può diventare maschio", "Nuota controcorrente a mezz'acqua", t(Trait.SCHOOL),
        ),
        "chirurgo" to Bio(
            "Zebrasoma flavescens", "Barriere delle Hawaii e del Pacifico", "20 cm",
            24f, 27f, 8.1f, 8.4f, 3,
            "Erbivoro: alghe e verdure", "Attivo, nuota sempre",
            "Litiga con altri chirurghi", "Vasca lunga, tanta roccia viva",
            "Ovoparo pelagico; nel gioco si riproduce in vasca", "Bruca le alghe sulle rocce",
        ),
        "blu" to Bio(
            "Paracanthurus hepatus", "Barriere dell'Indo-Pacifico", "25–30 cm",
            24f, 27f, 8.1f, 8.4f, 3,
            "Onnivoro con tante alghe", "Socievole ma attivissimo",
            "Litiga con altri chirurghi", "Vasca grande e ben ossigenata",
            "Ovoparo pelagico", "Nuoto veloce; si infila nelle fessure quando ha paura",
        ),
        "farfalla" to Bio(
            "Chaetodon auriga", "Barriere e lagune dal Mar Rosso al Pacifico", "20–23 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Onnivoro: piccoli invertebrati, polipi, alghe", "Timido, spesso in coppia",
            "Mangia anemoni e coralli molli; scacciato dall'angelo imperatore", "Acqua molto pulita",
            "Ovoparo pelagico", "Nuoto elegante, il muso fruga tra le rocce",
        ),
        "palla" to Bio(
            "Arothron hispidus", "Lagune e barriere dell'Indo-Pacifico", "40–50 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Carnivoro: crostacei, ricci, molluschi", "Curioso ma morde",
            "Mangia gamberetti, ricci, stelle e paguri; morde le pinne dei pesci lenti", "Vasca grande, filtro potente",
            "Raro in vasca", "Se spaventato si gonfia",
        ),
        "mandarino" to Bio(
            "Synchiropus splendidus", "Lagune riparate del Pacifico occidentale", "6–7 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Copepodi vivi che trova sulla roccia", "Timido e lento, saltella sul fondo",
            "Non con pesci che gli rubano il cibo", "Vasca matura con tanta roccia viva",
            "Al tramonto la coppia sale e rilascia le uova", "Saltella da un sasso all'altro",
        ),
        "idolo" to Bio(
            "Zanclus cornutus", "Barriere dell'Indo-Pacifico", "20–23 cm",
            24f, 27f, 8.1f, 8.4f, 3,
            "Spugne, alghe e piccoli invertebrati", "Timido, sensibile",
            "Può mangiare anemoni; scacciato dall'angelo imperatore", "Vasca grande e matura",
            "Ovoparo pelagico", "Il lungo filamento della dorsale ondeggia",
        ),
        "imperatore" to Bio(
            "Pomacanthus imperator", "Barriere dell'Indo-Pacifico e del Mar Rosso", "35–40 cm",
            24f, 27f, 8.1f, 8.4f, 3,
            "Spugne, alghe, mangime marino", "Territoriale con altri angeli e pesci simili",
            "Scaccia farfalla e idolo; troppo vivace per i cavallucci; può mordere le anemoni", "Vasca molto grande",
            "Ovoparo pelagico", "Da giovane ha cerchi blu e bianchi, da adulto righe gialle",
        ),
        "cavalluccio" to Bio(
            "Hippocampus kuda", "Praterie di fanerogame e mangrovie dell'Indo-Pacifico", "15–17 cm",
            23f, 26f, 8.1f, 8.4f, 2,
            "Piccoli crostacei vivi o surgelati, più volte al giorno", "Lentissimo, si aggrappa con la coda",
            "Solo con animali calmi; le anemoni lo pungono", "Corrente debole, appigli verticali",
            "Il maschio porta le uova nella sacca e partorisce", "Si tiene con la coda e nuota dritto",
        ),
        "rosa" to Bio(
            "Amphiprion sp. (varietà rara)", "Varietà nata solo in allevamento", "9 cm",
            24f, 27f, 8.0f, 8.4f, 2,
            "Onnivoro", "Socievole", "Come il pagliaccio", "Come il pagliaccio",
            "Nasce raramente da una coppia di acqua salata", "Si strofina tra i tentacoli dell'anemone",
            t(Trait.CLOWN),
        ),
        "clarkii" to Bio(
            "Amphiprion clarkii", "Barriere dal Golfo Persico al Pacifico occidentale", "12–15 cm",
            24f, 27f, 8.0f, 8.4f, 2,
            "Onnivoro: mangime marino, alghe", "Più robusto e deciso del pagliaccio comune",
            "Litiga con altri pagliacci", "Accetta molte specie di anemone",
            "Ovoparo: il maschio sorveglia le uova vicino all'anemone", "Si muove avanti e indietro tra i tentacoli",
            t(Trait.CLOWN),
        ),
        "viola" to Bio(
            "Zebrasoma xanthurum", "Mar Rosso e Golfo Persico", "22–25 cm",
            24f, 27f, 8.1f, 8.4f, 3,
            "Erbivoro: alghe e verdure", "Attivo, territoriale con i simili",
            "Litiga con gli altri chirurghi", "Vasca lunga e roccia viva",
            "Ovoparo pelagico; nel gioco si riproduce in vasca", "Bruca le alghe sulle rocce, coda gialla",
        ),
        "fiamma" to Bio(
            "Centropyge loricula", "Barriere del Pacifico centrale", "10 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Onnivoro: alghe e piccoli invertebrati", "Angelo nano curioso, un po' territoriale",
            "Uno per vasca; litiga con l'angelo imperatore", "Roccia viva con tante grotte",
            "Ermafrodita, uova pelagiche", "Entra ed esce dalle rocce",
        ),
        "piranha" to Bio(
            "Pygocentrus nattereri", "Fiumi e lagune dell'Amazzonia e del Paraguay", "25–30 cm",
            24f, 28f, 5.5f, 7.5f, 2,
            "Carnivoro: pesce, gamberetti, pezzetti di carne", "Vive in branco; timido di giorno, audace quando c'è cibo",
            "Solo con altri piranha: mangia tutti gli altri animali", "Vasca grande con piante e legni; branco di almeno 5",
            "Ovoparo: il maschio sorveglia il nido tra le piante", "Banco compatto, scatti verso il cibo, pancia rossa",
            t(Trait.PREDATOR, Trait.SCHOOL), 300,
        ),
        "squalo_bambu" to Bio(
            "Chiloscyllium punctatum", "Fondali sabbiosi e scogliere dell'Indo-Pacifico", "80–100 cm",
            22f, 26f, 8.0f, 8.4f, 2,
            "Carnivoro: gamberi, calamari, piccoli pesci", "Notturno e tranquillo, di giorno riposa sul fondo",
            "Mangia pesci piccoli e crostacei", "Vasca molto grande, sabbia morbida e nascondigli",
            "Ovipara: depone capsule dure sul fondo", "Nuota ondeggiando il corpo e si appoggia sulla sabbia",
            t(Trait.PREDATOR), 300,
        ),
        "squalo_nero" to Bio(
            "Carcharhinus melanopterus", "Lagune e barriere dell'Indo-Pacifico", "150–180 cm",
            24f, 28f, 8.1f, 8.4f, 3,
            "Carnivoro: pesci e calamari", "Nuota di continuo, schivo con le persone",
            "Mangia pesci e crostacei", "Vasca enorme e acqua molto ossigenata, deve nuotare sempre",
            "Vivipara: in vasca (nel gioco) la femmina partorisce piccoli già formati", "Nuoto continuo, punta nera sulle pinne",
            t(Trait.PREDATOR), 300,
        ),
        "polpo" to Bio(
            "Octopus cyanea", "Barriere coralline dell'Indo-Pacifico, tra rocce e tane", "Corpo 16 cm, braccia fino a 80 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Carnivoro: granchi, gamberi e pesci", "Intelligente e curioso; può uscire dalla vasca se non c'è il coperchio",
            "Mangia pesci e crostacei; lo squalo mangia lui", "Tane di roccia e acqua molto stabile",
            "Vive circa un anno; la femmina cura le uova e poi muore (nel gioco i piccoli nascono in vasca)",
            "Cambia colore, nuota a getti con le braccia dietro e se spaventato schizza via",
            t(Trait.PREDATOR), 150,
        ),
        "polpo_comune" to Bio(
            "Octopus vulgaris", "Mediterraneo e Atlantico, tra rocce, grotte e praterie di posidonia", "Mantello 25 cm, braccia fino a 100 cm",
            16f, 25f, 8.0f, 8.4f, 2,
            "Carnivoro: granchi, molluschi e piccoli pesci", "Solitario, furbo e curioso; cerca una tana e la difende",
            "Mangia pesci e crostacei; solitario con gli altri polpi; lo squalo mangia lui", "Tane di roccia, coperchio sulla vasca e acqua fresca e pulita",
            "Vive 1–2 anni; la femmina cura le uova e poi muore (nel gioco i piccoli nascono in vasca)",
            "Nuota a getti d'acqua con le braccia strette dietro, cambia colore e schizza via se spaventato",
            t(Trait.PREDATOR), 150,
        ),
        "medusa_luna" to Bio(
            "Aurelia aurita", "Mari costieri temperati di tutto il mondo, anche l'Adriatico", "Ombrello 10–25 cm",
            16f, 26f, 8.0f, 8.4f, 2,
            "Plancton e piccole prede portate dalle correnti", "Si lascia portare dall'acqua e pulsa piano; punge pochissimo",
            "Pacifica; il pesce farfalla e il pesce palla la mordono; i predatori la mangiano", "Acqua in lieve movimento, senza angoli dove restare incastrata",
            "Le larve vivono attaccate al fondo (polipi); nel gioco si riproduce in vasca", "L'ombrello pulsa e spinge piano verso l'alto, poi affonda lenta",
            emptySet(), 100,
        ),
        "medusa_pelagia" to Bio(
            "Pelagia noctiluca", "Mar Mediterraneo e Atlantico, in mare aperto", "Ombrello 3–10 cm, tentacoli fino a 1 m",
            16f, 26f, 8.0f, 8.4f, 2,
            "Plancton, uova e piccoli animali", "Nuota in superficie e a mezz'acqua; ha una puntura fastidiosa",
            "Punge i pesci piccoli e i cavallucci; il pesce farfalla e il pesce palla la mordono", "Acqua in movimento, luce soffusa",
            "Non ha polipo: le larve sono libere nel mare; nel gioco si riproduce in vasca", "Luminosa di notte, pulsa a ritmo regolare e i tentacoli la seguono",
            emptySet(), 100,
        ),
        "ghiozzo_neon" to Bio(
            "Elacatinus oceanops", "Barriere dei Caraibi e della Florida", "5 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Parassiti degli altri pesci e mangime fine", "Ghiozzo pulitore: apre 'stazioni di pulizia'",
            "Pacifico con tutti; i pesci lo riconoscono e non lo mangiano", "Un sasso da cui fare la guardia",
            "Ovoparo in piccole tane; si alleva in vasca", "Va dagli altri pesci a pulirli e loro si fermano",
            t(Trait.CLEANER),
        ),
        "ghiozzo_sabbia" to Bio(
            "Valenciennea strigata", "Lagune sabbiose dell'Indo-Pacifico", "15–18 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Filtra la sabbia per piccoli invertebrati", "Vive in coppia, scava tane sotto i sassi",
            "Pacifico", "Sabbia profonda e fine",
            "Ovoparo in tana", "Prende la sabbia in bocca e la sputa dalle branchie",
            t(Trait.SIFTER),
        ),
        "lysmata" to Bio(
            "Lysmata amboinensis", "Barriere dell'Indo-Pacifico", "5–6 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Parassiti dei pesci, avanzi, mangime", "Gamberetto pulitore: i pesci vanno da lui",
            "Pacifico; mangiato dal pesce palla", "Acqua stabile: non sopporta il rame né sbalzi di salinità",
            "Ermafrodita; nel gioco si riproduce in vasca", "Agita le antenne bianche e pulisce i pesci",
            t(Trait.CLEANER),
        ),
        "fromia" to Bio(
            "Fromia milleporella", "Barriere dell'Indo-Pacifico", "8 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Biofilm e microrganismi sulla roccia", "Lentissima, gira sulle rocce",
            "Pacifica; mangiata dal pesce palla", "Vasca matura e acqua molto stabile",
            "Nel gioco si riproduce in vasca (in natura rilascia uova e sperma in acqua)", "Le braccia si piegano lentamente mentre cammina",
            t(),
        ),
        "archaster" to Bio(
            "Archaster typicus", "Fondali sabbiosi e lagune dell'Indo-Pacifico", "10–15 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Detriti e microrganismi nella sabbia", "Si infila sotto la sabbia e riemerge",
            "Pacifica; mangiata dal pesce palla", "Sabbia fine e profonda",
            "Nel gioco si riproduce in vasca (in natura è un riproduttore in massa)", "Striscia piano rimestando la sabbia",
            t(Trait.SIFTER),
        ),
        "riccio" to Bio(
            "Mespilia globulus", "Barriere e praterie dell'Indo-Pacifico", "5–6 cm",
            24f, 27f, 8.1f, 8.4f, 2,
            "Alghe, anche quelle sul vetro", "Lento, si copre di pezzetti di conchiglia",
            "Pacifico; mangiato dal pesce palla", "Tante alghe da brucare, acqua stabile",
            "Nel gioco si riproduce in vasca", "Gli aculei si muovono piano mentre avanza",
            t(Trait.ALGAE, Trait.GLASS),
        ),
        "paguro" to Bio(
            "Clibanarius tricolor", "Fondali bassi dei Caraibi", "2–3 cm",
            24f, 27f, 8.1f, 8.4f, 1,
            "Alghe, detriti, avanzi", "Instancabile, cambia conchiglia quando cresce",
            "Pacifico con i pesci; mangiato dal pesce palla", "Conchiglie vuote di ricambio",
            "Le larve vivono nel plancton; nel gioco si riproduce in vasca", "Cammina con le zampe blu e si chiude nella conchiglia se ha paura",
            t(Trait.ALGAE),
        ),
        "anemone_viva" to Bio(
            "Entacmaea quadricolor", "Fessure delle barriere dell'Indo-Pacifico", "30 cm di diametro",
            24f, 27f, 8.1f, 8.4f, 2,
            "Fotosintesi delle alghe simbionti + pezzetti di pesce", "Si fissa a una roccia e ci resta",
            "Ospita i pesci pagliaccio; punge i cavallucci; mangiata da farfalla, idolo e angelo imperatore", "Luce forte, vasca matura",
            "Si divide in due quando sta bene", "I tentacoli a bolla ondeggiano e si ritirano se tocchi la vasca",
            t(Trait.SESSILE, Trait.SPLIT),
        ),
    )

    private val fallback = Bio(
        "—", "—", "—", 22f, 28f, 6.5f, 8.0f, 2, "—", "—", "—", "—", "—", "—",
    )

    fun of(id: String): Bio = map[id] ?: fallback
}
