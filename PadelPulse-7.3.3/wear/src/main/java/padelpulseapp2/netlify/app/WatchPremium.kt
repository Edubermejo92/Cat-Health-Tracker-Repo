package padelpulseapp2.netlify.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/**
 * Premium en el reloj. Se paga en el movil y vale para los dos.
 *
 * 7.3.2: el reloj ya NO pregunta a su propio Google Play. Desde la 7.2.9 lo
 * hacia con Play Billing, y esa version (7290) se cerraba nada mas abrirla:
 * Billing en Wear OS no se habia probado en ningun reloj y metia librerias de
 * mas (Firebase transport, location). Ahora manda solo el movil, que es donde
 * se paga: se lo dice al reloj (mensaje /padel/premium y campo "premium" de
 * los ajustes) cada vez que cambia y cada vez que se saludan. El reloj recuerda
 * lo ultimo 30 dias, para jugar sin el movil cerca.
 *
 * El reloj no vende: sin Premium juega gratis a 1 set y el boton de Ajustes
 * abre el pago en el movil (ver PremiumLockScreen).
 */
object WatchPremium {
    const val PRODUCT_ID = "padelpulse_premium"
    private const val PREFS = "pp_premium"
    private const val CACHE_MAX_MS = 30L * 24 * 60 * 60 * 1000
    /** Tiempo que se espera al movil antes de decidir sin el. */
    private const val GRACE_MS = 4000L

    /** true = Premium. Estado de Compose: la app se repinta sola. */
    var allowed by mutableStateOf(true)
        private set
    /** Aun no se sabe (primeros segundos sin nada guardado). */
    var checking by mutableStateOf(true)
        private set

    private var fromPhone: Boolean? = null
    /** El movil ya habia hablado con Google Play cuando dijo "no". */
    private var phoneSure = false
    private var cached = false
    private var startedAt = 0L
    private var ctx: Context? = null

    fun init(context: Context) {
        val c = context.applicationContext
        ctx = c
        startedAt = System.currentTimeMillis()
        runCatching {
            val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val at = p.getLong("at", 0L)
            cached = p.getBoolean("active", false) && System.currentTimeMillis() - at < CACHE_MAX_MS
        }
        recompute()
    }

    /**
     * Se llamaba para preguntar a Google Play del reloj. Ahora solo vuelve a
     * decidir: la respuesta llega del movil al saludarse (sendHello).
     */
    fun refresh() = recompute()

    /** Lo que manda el movil: {"premium":true|false,"checked":true|false,...}. */
    fun applyFromPhone(obj: JSONObject) {
        if (!obj.has("premium")) return
        val premium = obj.optBoolean("premium", false)
        fromPhone = premium
        // Un "no" del movil antes de que Google Play le conteste (p. ej. justo
        // al abrirlo) no quita Premium: solo cuenta el "no" ya comprobado.
        phoneSure = premium || obj.optBoolean("checked", false)
        recompute()
    }

    private fun recompute() {
        val now = System.currentTimeMillis()
        val d = decide(fromPhone, phoneSure, cached, now - startedAt < GRACE_MS)
        if (d.save != null) save(d.save)
        allowed = d.allowed
        checking = d.checking
    }

    data class Decision(val allowed: Boolean, val checking: Boolean, val save: Boolean?)

    /**
     * La regla, sin efectos (se prueba sola):
     * - El movil dice que si: Premium (y se recuerda).
     * - El movil dice que no, ya comprobado con Google Play: gratis (y se recuerda).
     * - Si no, manda lo ultimo que se supo. Sin nada guardado, unos segundos de
     *   gracia mientras contesta el movil.
     */
    fun decide(phone: Boolean?, sure: Boolean, cache: Boolean, inGrace: Boolean): Decision {
        if (phone == true) return Decision(true, false, true)
        if (phone == false && sure) return Decision(false, false, false)
        val nothing = phone == null
        return Decision(
            allowed = cache || (nothing && inGrace),
            checking = nothing && !cache && inGrace,
            save = null
        )
    }

    /** Pasados los segundos de gracia, vuelve a decidir. */
    fun tick() = recompute()

    private fun save(active: Boolean) {
        cached = active
        runCatching {
            ctx?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
                ?.putBoolean("active", active)?.putLong("at", System.currentTimeMillis())?.apply()
        }
    }
}
