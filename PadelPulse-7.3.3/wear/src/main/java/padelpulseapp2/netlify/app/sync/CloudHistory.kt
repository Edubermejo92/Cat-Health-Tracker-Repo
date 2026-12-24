package padelpulseapp2.netlify.app.sync

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * Historial de la cuenta, tal y como lo tiene el movil.
 *
 * El reloj no habla con Supabase: el movil ya sincroniza el historial de cada
 * usuario y nos manda sus ultimos partidos por /padel/history, en el mismo
 * formato que los que guarda el reloj. Asi el Historial de la muñeca es el de
 * la cuenta, y no solo lo que se jugo con este reloj.
 *
 * Con sesion en el movil se ensena la lista de la cuenta aunque este vacia
 * -cuenta nueva-: los partidos locales del reloj pueden ser de otra persona.
 * Solo sin sesion, o con un movil antiguo que no manda esto, se vuelve a los
 * partidos jugados con este reloj.
 */
object CloudHistory {

    private const val PREFS = "padel_prefs"
    private const val KEY = "cloud_history"

    /** Partidos en JSON, el mas reciente primero. */
    var json by mutableStateOf("[]")
        private set
    /** Balance sobre todo el historial de la cuenta, no solo lo que viaja. */
    var played by mutableStateOf(0)
        private set
    var won by mutableStateOf(0)
        private set
    /** El movil tiene sesion y esta lista es la de esa cuenta. */
    var fromAccount by mutableStateOf(false)
        private set
    /**
     * Historial por jugador registrado (7.2.9): los de la agenda de la cuenta,
     * con su balance sobre todo el historial. Lo calcula el movil.
     */
    var playersJson by mutableStateOf("[]")
        private set

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        json = p.getString(KEY, "[]") ?: "[]"
        played = p.getInt("${KEY}_played", 0)
        won = p.getInt("${KEY}_won", 0)
        fromAccount = p.getBoolean("${KEY}_account", false)
        playersJson = p.getString("${KEY}_players", "[]") ?: "[]"
    }

    fun applyFromPhone(context: Context, obj: JSONObject) {
        val matches = obj.optJSONArray("matches") ?: JSONArray()
        json = matches.toString()
        played = obj.optInt("played", matches.length())
        won = obj.optInt("won", 0)
        fromAccount = obj.optBoolean("signedIn", false)
        // Un movil antiguo no lo manda: se deja lo que hubiera
        obj.optJSONArray("players")?.let { playersJson = it.toString() }
        save(context)
    }

    /** Al cerrar sesion: el historial de esa cuenta no se queda en la muñeca. */
    fun clear(context: Context) {
        json = "[]"; played = 0; won = 0; fromAccount = false; playersJson = "[]"
        save(context)
    }

    private fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, json)
            .putInt("${KEY}_played", played)
            .putInt("${KEY}_won", won)
            .putBoolean("${KEY}_account", fromAccount)
            .putString("${KEY}_players", playersJson)
            .apply()
    }

    fun players(): List<JSONObject> = runCatching {
        val array = JSONArray(playersJson)
        (0 until array.length()).map { array.getJSONObject(it) }
    }.getOrDefault(emptyList())

    /** Partidos de la cuenta en los que jugo [name] (sin distinguir mayusculas). */
    fun matchesOf(name: String): List<JSONObject> {
        val k = name.trim().lowercase()
        fun has(a: JSONArray?) = a != null && (0 until a.length()).any { a.optString(it).trim().lowercase() == k }
        return matches().filter { has(it.optJSONArray("playersA")) || has(it.optJSONArray("playersB")) }
    }

    /** Lado (A/B) en el que jugo [name] en [m], o null. */
    fun sideOf(m: JSONObject, name: String): String? {
        val k = name.trim().lowercase()
        fun has(a: JSONArray?) = a != null && (0 until a.length()).any { a.optString(it).trim().lowercase() == k }
        return when { has(m.optJSONArray("playersA")) -> "A"; has(m.optJSONArray("playersB")) -> "B"; else -> null }
    }

    fun matches(): List<JSONObject> = runCatching {
        val array = JSONArray(json)
        (0 until array.length()).map { array.getJSONObject(it) }
    }.getOrDefault(emptyList())
}
