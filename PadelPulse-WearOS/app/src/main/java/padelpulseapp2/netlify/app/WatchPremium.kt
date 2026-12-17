package padelpulseapp2.netlify.app

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryPurchasesParams
import org.json.JSONObject

/**
 * Premium en el reloj (7.2.9). Se paga en el movil y vale para los dos.
 *
 * El reloj se entera por dos caminos, y basta con uno:
 * 1. El movil se lo dice (mensaje /padel/premium y campo "premium" de los
 *    ajustes) cada vez que cambia o que se saludan.
 * 2. El reloj lo pregunta a su propio Google Play: la suscripcion es de la
 *    cuenta de Google, la misma que suele tener el reloj.
 * Asi no se queda bloqueado si uno de los dos caminos falla. Lo ultimo que se
 * supo se guarda: sin movil ni conexion se sigue jugando un tiempo.
 *
 * El reloj no vende: sin Premium enseña una pantalla que abre el pago en el
 * movil (ver PremiumLockScreen).
 */
object WatchPremium {
    const val PRODUCT_ID = "padelpulse_premium"
    private const val TAG = "PadelPulsePremium"
    private const val PREFS = "pp_premium"
    private const val CACHE_MAX_MS = 30L * 24 * 60 * 60 * 1000
    /** Tiempo que se espera a Play y al movil antes de enseñar el bloqueo. */
    private const val GRACE_MS = 4000L

    /** true = se puede jugar. Estado de Compose: la app se repinta sola. */
    var allowed by mutableStateOf(true)
        private set
    /** Aun no se sabe (primeros segundos sin cache). */
    var checking by mutableStateOf(true)
        private set

    private var fromPlay: Boolean? = null
    private var fromPhone: Boolean? = null
    private var cached = false
    private var cachedAt = 0L
    private var startedAt = 0L
    private var client: BillingClient? = null
    private var ctx: Context? = null

    fun init(context: Context) {
        val c = context.applicationContext
        ctx = c
        startedAt = System.currentTimeMillis()
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        cachedAt = p.getLong("at", 0L)
        cached = p.getBoolean("active", false) && System.currentTimeMillis() - cachedAt < CACHE_MAX_MS
        recompute()
        if (client == null) {
            client = runCatching {
                BillingClient.newBuilder(c)
                    // El reloj no compra, pero la libreria pide un listener
                    .setListener { _, _ -> refresh() }
                    .enablePendingPurchases(
                        PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
                    )
                    .enableAutoServiceReconnection()
                    .build()
            }.onFailure { Log.w(TAG, "Sin Google Play Billing en el reloj", it) }.getOrNull()
        }
        refresh()
    }

    /** Pregunta a Google Play del reloj. */
    fun refresh() {
        val c = client ?: return
        if (!c.isReady) {
            runCatching {
                c.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) queryPurchases()
                        else Log.w(TAG, "Play en el reloj: ${result.responseCode} ${result.debugMessage}")
                    }
                    override fun onBillingServiceDisconnected() {}
                })
            }
            return
        }
        queryPurchases()
    }

    private fun queryPurchases() {
        client?.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                fromPlay = purchases.any {
                    PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                recompute()
            }
        }
    }

    /** Lo que manda el movil: {"premium":true|false,...}. */
    fun applyFromPhone(obj: JSONObject) {
        if (!obj.has("premium")) return
        fromPhone = obj.optBoolean("premium", false)
        recompute()
    }

    private fun recompute() {
        val now = System.currentTimeMillis()
        val d = decide(fromPlay, fromPhone, cached, now - startedAt < GRACE_MS)
        if (d.save != null) save(d.save)
        allowed = d.allowed
        checking = d.checking
    }

    data class Decision(val allowed: Boolean, val checking: Boolean, val save: Boolean?)

    /**
     * La regla, sin efectos (se prueba sola):
     * - Play del reloj o el movil dicen que si: se juega (y se recuerda).
     * - Los dos dicen que no: bloqueado (y se recuerda).
     * - Solo se sabe una parte, o nada: manda lo ultimo que se supo. Sin nada
     *   guardado, unos segundos de gracia mientras contestan.
     */
    fun decide(play: Boolean?, phone: Boolean?, cache: Boolean, inGrace: Boolean): Decision {
        if (play == true || phone == true) return Decision(true, false, true)
        if (play == false && phone == false) return Decision(false, false, false)
        val nothing = play == null && phone == null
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
        cachedAt = System.currentTimeMillis()
        ctx?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("active", active)?.putLong("at", cachedAt)?.apply()
    }
}
