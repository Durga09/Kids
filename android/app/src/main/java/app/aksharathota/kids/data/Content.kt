package app.aksharathota.kids.data

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Akshara Thota (అక్షర తోట — "Letter Garden") — all original content.

data class Bi(val en: String, val te: String)

data class Character(val id: String, val name: String, val te: String, val about: String, val hello: Bi)

val CHARACTERS = mapOf(
    "sitara" to Character("sitara", "Sitara", "సితార", "A curious girl in a pink pattu langa with jasmine in her braid. Loves singing.",
        Bi("Hi! I'm Sitara. Let's sing the letters!", "హాయ్! నేను సితార. అక్షరాల పాట పాడుదాం!")),
    "akash" to Character("akash", "Akash", "ఆకాష్", "An energetic boy with spiky hair and a star badge. Loves jumping and kites.",
        Bi("Hello! I'm Akash. Ready, jump, learn!", "హలో! నేను ఆకాష్. రండి, ఆడుకుంటూ నేర్చుకుందాం!")),
    "pikku" to Character("pikku", "Pikku", "పిక్కు", "A shy sky-blue baby elephant with a golden bell. Giggles when tapped.",
        Bi("Pikku says: toot toot! Tickle me!", "పిక్కు: టూట్ టూట్! నాకు చక్కిలిగింతలు పెట్టు!")),
)

/** A stroke is a list of (x, y) points in a 0..1 box, y up. */
typealias Stroke = List<FloatArray>

private fun p(x: Double, y: Double) = floatArrayOf(x.toFloat(), y.toFloat())
private fun line(vararg xy: Double): Stroke = (xy.indices step 2).map { p(xy[it], xy[it + 1]) }
private fun arc(cx: Double, cy: Double, rx: Double, ry: Double, a0: Double, a1: Double, n: Int = 14): Stroke =
    (0..n).map { i -> val a = (a0 + (a1 - a0) * i / n) * PI / 180; p(cx + cos(a) * rx, cy + sin(a) * ry) }

val STROKES: Map<Char, List<Stroke>> = mapOf(
    'A' to listOf(line(0.1, 0.0, 0.5, 1.0, 0.9, 0.0), line(0.26, 0.38, 0.74, 0.38)),
    'B' to listOf(line(0.15, 0.0, 0.15, 1.0),
        line(0.15, 1.0, 0.5, 1.0) + arc(0.5, 0.76, 0.27, 0.24, 90.0, -90.0, 10) + line(0.15, 0.52),
        line(0.15, 0.52, 0.55, 0.52) + arc(0.55, 0.26, 0.3, 0.26, 90.0, -90.0, 10) + line(0.15, 0.0)),
    'C' to listOf(arc(0.55, 0.5, 0.42, 0.5, 50.0, 310.0, 20)),
    'D' to listOf(line(0.15, 0.0, 0.15, 1.0), line(0.15, 1.0, 0.38, 1.0) + arc(0.38, 0.5, 0.47, 0.5, 90.0, -90.0, 16) + line(0.15, 0.0)),
    'E' to listOf(line(0.85, 1.0, 0.15, 1.0, 0.15, 0.0, 0.85, 0.0), line(0.15, 0.5, 0.7, 0.5)),
    'F' to listOf(line(0.85, 1.0, 0.15, 1.0, 0.15, 0.0), line(0.15, 0.5, 0.7, 0.5)),
    'G' to listOf(arc(0.55, 0.5, 0.42, 0.5, 50.0, 360.0, 20) + line(0.6, 0.5)),
    'H' to listOf(line(0.15, 0.0, 0.15, 1.0), line(0.85, 0.0, 0.85, 1.0), line(0.15, 0.5, 0.85, 0.5)),
    'I' to listOf(line(0.5, 0.0, 0.5, 1.0), line(0.25, 1.0, 0.75, 1.0), line(0.25, 0.0, 0.75, 0.0)),
    'J' to listOf(line(0.3, 1.0, 0.85, 1.0), line(0.7, 1.0, 0.7, 0.3) + arc(0.45, 0.3, 0.25, 0.3, 0.0, -180.0, 10)),
    'K' to listOf(line(0.15, 0.0, 0.15, 1.0), line(0.85, 1.0, 0.15, 0.4), line(0.38, 0.6, 0.85, 0.0)),
    'L' to listOf(line(0.15, 1.0, 0.15, 0.0, 0.85, 0.0)),
    'M' to listOf(line(0.1, 0.0, 0.1, 1.0, 0.5, 0.4, 0.9, 1.0, 0.9, 0.0)),
    'N' to listOf(line(0.15, 0.0, 0.15, 1.0, 0.85, 0.0, 0.85, 1.0)),
    'O' to listOf(arc(0.5, 0.5, 0.4, 0.5, 90.0, 450.0, 24)),
    'P' to listOf(line(0.15, 0.0, 0.15, 1.0), line(0.15, 1.0, 0.55, 1.0) + arc(0.55, 0.75, 0.28, 0.25, 90.0, -90.0, 10) + line(0.15, 0.5)),
    'Q' to listOf(arc(0.5, 0.5, 0.4, 0.5, 90.0, 450.0, 24), line(0.58, 0.28, 0.95, -0.05)),
    'R' to listOf(line(0.15, 0.0, 0.15, 1.0), line(0.15, 1.0, 0.55, 1.0) + arc(0.55, 0.75, 0.28, 0.25, 90.0, -90.0, 10) + line(0.15, 0.5), line(0.45, 0.5, 0.85, 0.0)),
    'S' to listOf(arc(0.5, 0.75, 0.33, 0.25, 20.0, 270.0, 12) + arc(0.5, 0.25, 0.35, 0.25, 90.0, -160.0, 12).drop(1)),
    'T' to listOf(line(0.1, 1.0, 0.9, 1.0), line(0.5, 1.0, 0.5, 0.0)),
    'U' to listOf(line(0.15, 1.0, 0.15, 0.35) + arc(0.5, 0.35, 0.35, 0.35, 180.0, 360.0, 12) + line(0.85, 1.0)),
    'V' to listOf(line(0.1, 1.0, 0.5, 0.0, 0.9, 1.0)),
    'W' to listOf(line(0.05, 1.0, 0.27, 0.0, 0.5, 0.65, 0.73, 0.0, 0.95, 1.0)),
    'X' to listOf(line(0.15, 1.0, 0.85, 0.0), line(0.85, 1.0, 0.15, 0.0)),
    'Y' to listOf(line(0.1, 1.0, 0.5, 0.5, 0.9, 1.0), line(0.5, 0.5, 0.5, 0.0)),
    'Z' to listOf(line(0.15, 1.0, 0.85, 1.0, 0.15, 0.0, 0.85, 0.0)),
)

/** say = English letter name; teName = the letter name written in Telugu. */
data class Letter(val L: Char, val say: String, val teName: String, val word: String, val te: String, val tr: String, val color: String, val rhyme: List<String>)

val LETTERS = listOf(
    Letter('A', "ay", "ఏ", "Apple", "ఆపిల్ పండు", "Āpil paṇḍu", "#ff5d5d", listOf("ఎర్ర ఎర్రని ఆపిల్ పండు,", "గుండ్రంగా ఉంది చూడండి,", "ఏ అంటే ఆపిల్ అందాం,", "చప్పట్లు కొట్టి పాడండి!")),
    Letter('B', "bee", "బీ", "Ball", "బంతి", "Banti", "#ff9f2e", listOf("ఎగిరే ఎగిరే రంగుల బంతి,", "గెంతుతూ ఆడే చిన్నారి బంతి,", "బీ అంటే బాల్ అందాం,", "అందరం కలిసి ఆడేద్దాం!")),
    Letter('C', "see", "సీ", "Coconut", "కొబ్బరికాయ", "Kobbarikāya", "#e2b12a", listOf("చెట్టు మీద కొబ్బరికాయ,", "లోపల తియ్యని నీళ్ళ మాయ,", "సీ అంటే కోకోనట్ అందాం,", "కొబ్బరి నీళ్ళు తాగేద్దాం!")),
    Letter('D', "dee", "డీ", "Drum", "డప్పు", "Ḍappu", "#4cc46a", listOf("డం డం డం డప్పు మోత,", "అడుగులు వేస్తూ ఆటా పాట,", "డీ అంటే డ్రమ్ అందాం,", "గంతులు వేస్తూ నవ్వేద్దాం!")),
    Letter('E', "ee", "ఈ", "Egg", "గుడ్డు", "Guḍḍu", "#2ec4b6", listOf("తెల్లని గుడ్డు గుండ్రని గుడ్డు,", "లోపల ఉంది చిన్ని పిట్ట,", "ఈ అంటే ఎగ్ అందాం,", "టక్ టక్ అని పిలిచేద్దాం!")),
    Letter('F', "eff", "ఎఫ్", "Fish", "చేప", "Chēpa", "#3d9bff", listOf("నీటిలో ఈదే చిన్ని చేప,", "తళతళ మెరిసే రంగుల చేప,", "ఎఫ్ అంటే ఫిష్ అందాం,", "చేపలా మనము ఈదేద్దాం!")),
    Letter('G', "jee", "జీ", "Grapes", "ద్రాక్ష", "Drāksha", "#8e6cf0", listOf("గుత్తులు గుత్తులు ద్రాక్ష పళ్ళు,", "తియ్యగ ఉంటాయి గుండ్రని పళ్ళు,", "జీ అంటే గ్రేప్స్ అందాం,", "ఒక్కొక్కటిగా లెక్కిద్దాం!")),
    Letter('H', "aitch", "హెచ్", "House", "ఇల్లు", "Illu", "#e84a8a", listOf("అమ్మా నాన్న ఉండే ఇల్లు,", "ప్రేమతో నిండిన మన ఇల్లు,", "హెచ్ అంటే హౌస్ అందాం,", "ఇంటిని శుభ్రంగా ఉంచుదాం!")),
    Letter('I', "eye", "ఐ", "Ice cream", "ఐస్ క్రీమ్", "Ais krīm", "#ff6fb1", listOf("చల్ల చల్లని ఐస్ క్రీమ్,", "రంగు రంగుల ఐస్ క్రీమ్,", "ఐ అంటే ఐస్ క్రీమ్ అందాం,", "మెల్లగ మెల్లగ తినేద్దాం!")),
    Letter('J', "jay", "జే", "Jasmine", "మల్లెపువ్వు", "Mallepuvvu", "#20b486", listOf("తెల్లని తెల్లని మల్లెపువ్వు,", "గుమగుమలాడే మల్లెపువ్వు,", "జే అంటే జాస్మిన్ అందాం,", "అమ్మ జడలో పెట్టేద్దాం!")),
    Letter('K', "kay", "కే", "Kite", "గాలిపటం", "Gālipaṭam", "#ff7a45", listOf("గాలిలో ఎగిరే గాలిపటం,", "ఆకాశం అంటే దానికి ఇష్టం,", "కే అంటే కైట్ అందాం,", "దారం పట్టి పరుగెడదాం!")),
    Letter('L', "el", "ఎల్", "Lamp", "దీపం", "Dīpam", "#f5a623", listOf("చిన్ని చిన్ని దీపం,", "వెలుగులు నింపే దీపం,", "ఎల్ అంటే ల్యాంప్ అందాం,", "చీకటిని తరిమేద్దాం!")),
    Letter('M', "em", "ఎమ్", "Mango", "మామిడి పండు", "Māmiḍi paṇḍu", "#ffb700", listOf("పసుపు పచ్చని మామిడి పండు,", "వేసవి రాజు మామిడి పండు,", "ఎమ్ అంటే మ్యాంగో అందాం,", "తియ్యగ తియ్యగ తినేద్దాం!")),
    Letter('N', "en", "ఎన్", "Nest", "గూడు", "Gūḍu", "#b0793b", listOf("చెట్టు కొమ్మపై చిన్ని గూడు,", "పిట్టలు కట్టిన అందాల గూడు,", "ఎన్ అంటే నెస్ట్ అందాం,", "కిచ కిచ పాట పాడేద్దాం!")),
    Letter('O', "oh", "ఓ", "Orange", "నారింజ", "Nārinja", "#ff8c1a", listOf("గుండ్రని నారింజ పండు,", "పుల్ల పుల్లని తియ్యని పండు,", "ఓ అంటే ఆరెంజ్ అందాం,", "తొక్క తీసి పంచేద్దాం!")),
    Letter('P', "pee", "పీ", "Pot", "కుండ", "Kuṇḍa", "#d9653b", listOf("మట్టితో చేసిన కుండ,", "చల్లని నీళ్ళ కుండ,", "పీ అంటే పాట్ అందాం,", "గటగట నీళ్ళు తాగేద్దాం!")),
    Letter('Q', "cue", "క్యూ", "Queen", "రాణి", "Rāṇi", "#c04dd8", listOf("తల మీద మెరిసే కిరీటం,", "రాణి గారికి అది ఇష్టం,", "క్యూ అంటే క్వీన్ అందాం,", "రాజభవనం చూసొద్దాం!")),
    Letter('R', "ar", "ఆర్", "Rainbow", "ఇంద్రధనుస్సు", "Indradhanussu", "#ff4f81", listOf("వాన వెలిశాక ఆకాశంలో,", "ఏడు రంగుల వంతెన చూడు,", "ఆర్ అంటే రెయిన్‌బో అందాం,", "రంగులు అన్నీ లెక్కిద్దాం!")),
    Letter('S', "ess", "ఎస్", "Sun", "సూర్యుడు", "Sūryuḍu", "#ffc21a", listOf("తూర్పున వచ్చే సూర్యుడు,", "వెలుగులు పంచే సూర్యుడు,", "ఎస్ అంటే సన్ అందాం,", "పొద్దున్నే లేచి నవ్వేద్దాం!")),
    Letter('T', "tee", "టీ", "Tree", "చెట్టు", "Cheṭṭu", "#3fb950", listOf("పచ్చని ఆకుల పెద్ద చెట్టు,", "చల్లని నీడను ఇచ్చే చెట్టు,", "టీ అంటే ట్రీ అందాం,", "మొక్కలు మనము నాటేద్దాం!")),
    Letter('U', "you", "యూ", "Umbrella", "గొడుగు", "Goḍugu", "#5a7dff", listOf("వానలో పట్టే గొడుగు,", "ఎండలో కాచే గొడుగు,", "యూ అంటే అంబ్రెల్లా అందాం,", "చినుకుల్లో ఆడేద్దాం!")),
    Letter('V', "vee", "వీ", "Veena", "వీణ", "Vīṇa", "#a0612e", listOf("తీయని రాగాల వీణ,", "తీగలు మీటే వీణ,", "వీ అంటే వీణ అందాం,", "సరిగమ పాట పాడేద్దాం!")),
    Letter('W', "double-you", "డబ్ల్యూ", "Watermelon", "పుచ్చకాయ", "Puchchakāya", "#2f9e44", listOf("పైన పచ్చ లోపల ఎరుపు,", "ఎండాకాలం దాహం తీర్పు,", "డబ్ల్యూ అంటే వాటర్‌మెలన్ అందాం,", "చల్లగ ముక్కలు తినేద్దాం!")),
    Letter('X', "ex", "ఎక్స్", "Xylophone", "జైలోఫోన్", "Jailōphōn", "#7b61ff", listOf("టింగ్ టింగ్ టింగ్ జైలోఫోన్,", "రంగుల మెట్ల జైలోఫోన్,", "ఎక్స్ అంటే జైలోఫోన్ అందాం,", "కర్రతో కొట్టి పాడేద్దాం!")),
    Letter('Y', "why", "వై", "Yo-yo", "యో-యో", "Yō-yō", "#ff5a5f", listOf("పైకి కిందకి యో-యో,", "దారంతో ఆడే యో-యో,", "వై అంటే యో-యో అందాం,", "గిర గిర తిప్పి ఆడేద్దాం!")),
    Letter('Z', "zed", "జెడ్", "Zebra", "జీబ్రా", "Jībrā", "#4a4a68", listOf("నలుపు తెలుపు చారల జీబ్రా,", "అడవిలో పరుగెత్తే జీబ్రా,", "జెడ్ అంటే జీబ్రా అందాం,", "చారలు అన్నీ లెక్కిద్దాం!")),
)

val PRAISE = listOf(
    Bi("Super!", "సూపర్!"), Bi("Very good!", "చాలా బాగుంది!"), Bi("Well done!", "భలే!"),
    Bi("You did it!", "నువ్వు చేశావు!"), Bi("Wonderful!", "అద్భుతం!"),
)
val TRY_AGAIN = Bi("Try again!", "మళ్ళీ ప్రయత్నించు!")

enum class Act(val title: String, val te: String) {
    TOUCH("Touch", "తాకు"), LISTEN("Say it", "చెప్పు"), MATCH("Match", "జత"), TELUGU("Telugu", "తెలుగు"), TRACE("Trace", "రాయి");

    fun prompt(d: Letter) = when (this) {
        TOUCH -> Bi("Touch the letter ${d.L}!", "${d.L} అక్షరాన్ని తాకండి!")
        MATCH -> Bi("Which one starts with ${d.L}?", "${d.L} తో మొదలయ్యేది ఏది?")
        TELUGU -> Bi("${d.word} in Telugu?", "సరైన తెలుగు పదాన్ని ఎంచుకోండి!")
        LISTEN -> Bi("Listen and say: ${d.L} for ${d.word}!", "విని, మళ్ళీ చెప్పండి!")
        TRACE -> Bi("Trace the letter ${d.L} with your finger!", "వేలితో ${d.L} రాయండి!")
    }
}
