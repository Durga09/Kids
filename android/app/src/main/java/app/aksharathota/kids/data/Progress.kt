package app.aksharathota.kids.data

import android.content.Context
import org.json.JSONObject

/** Stars, heard rhymes and settings, stored on the device. */
class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("akshara-thota", Context.MODE_PRIVATE)
    private val stars = HashMap<Char, MutableSet<Act>>()
    private val songs = HashSet<Char>()
    var last: Int = prefs.getInt("last", 0); set(v) { field = v; prefs.edit().putInt("last", v).apply() }
    var music: Boolean = prefs.getBoolean("music", true); set(v) { field = v; prefs.edit().putBoolean("music", v).apply() }
    var sfx: Boolean = prefs.getBoolean("sfx", true); set(v) { field = v; prefs.edit().putBoolean("sfx", v).apply() }
    var voice: Boolean = prefs.getBoolean("voice", true); set(v) { field = v; prefs.edit().putBoolean("voice", v).apply() }
    var lang: String = prefs.getString("lang", "both") ?: "both"; set(v) { field = v; prefs.edit().putString("lang", v).apply() }

    init {
        runCatching {
            val o = JSONObject(prefs.getString("stars", "{}") ?: "{}")
            o.keys().forEach { k -> val arr = o.getJSONArray(k); stars[k[0]] = (0 until arr.length()).mapNotNull { i -> Act.entries.find { it.name == arr.getString(i) } }.toMutableSet() }
            (prefs.getString("songs", "") ?: "").forEach { songs.add(it) }
        }
    }

    private fun save() {
        val o = JSONObject(); stars.forEach { (k, v) -> o.put(k.toString(), org.json.JSONArray(v.map { it.name })) }
        prefs.edit().putString("stars", o.toString()).putString("songs", songs.joinToString("")).apply()
    }

    fun has(L: Char, a: Act) = stars[L]?.contains(a) == true
    fun count(L: Char) = stars[L]?.size ?: 0
    fun total() = stars.values.sumOf { it.size }
    fun songsHeard() = songs.size
    fun heard(L: Char) = L in songs
    /** Returns true if this is a new star. */
    fun award(L: Char, a: Act): Boolean { val isNew = stars.getOrPut(L) { mutableSetOf() }.add(a); save(); return isNew }
    fun songDone(L: Char) { songs.add(L); save() }
    fun reset() { stars.clear(); songs.clear(); save() }
}
