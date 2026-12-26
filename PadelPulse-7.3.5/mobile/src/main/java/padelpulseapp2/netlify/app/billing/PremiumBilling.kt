package padelpulseapp2.netlify.app.billing

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import org.json.JSONObject

/**
 * Suscripcion PadelPulse Premium con Google Play Billing (7.2.9).
 *
 * - Producto: suscripcion [PRODUCT_ID], plan base [BASE_PLAN] y oferta de
 *   prueba [TRIAL_OFFER] (7 dias gratis). El precio SIEMPRE sale de Google
 *   Play: aqui no hay ningun importe escrito.
 * - Un solo pago en el movil vale para el movil y el reloj: el estado se manda
 *   al reloj (ver MainActivity.sendPremiumToWatch) y el reloj ademas lo
 *   comprueba en su propio Google Play.
 * - El estado se guarda en el movil: sin conexion, quien ya pago sigue
 *   jugando (hasta [CACHE_MAX_MS] sin que Play lo confirme).
 *
 * La compra se valida en el propio movil (Google Play firma la respuesta y la
 * libreria la comprueba). Para mas adelante: verificarla tambien en servidor
 * con la API de Google Play Developer.
 */
object PremiumBilling {
    const val PRODUCT_ID = "padelpulse_premium"
    const val BASE_PLAN = "monthly"
    const val TRIAL_OFFER = "prueba-7-dias"

    private const val TAG = "PadelPulseBilling"
    private const val PREFS = "pp_premium"
    private const val CACHE_MAX_MS = 30L * 24 * 60 * 60 * 1000

    @Volatile private var client: BillingClient? = null
    private var appContext: Context? = null

    /** Suscripcion activa (de Play o, si Play no contesta, de la cache). */
    @Volatile var active = false
        private set
    /** Play ha contestado en esta sesion. */
    @Volatile var checked = false
        private set
    /** Hay una compra pendiente de pago (p. ej. pago en efectivo). */
    @Volatile var pending = false
        private set
    @Volatile var available = false
        private set
    @Volatile var lastError: String? = null
        private set
    /**
     * 7.3.2: que ha fallado, para que el muro lo diga claro en vez de quedarse
     * "pensando": no_product (Play no tiene la suscripcion activa), setup (Play
     * no deja pagar en este movil o cuenta), query, not_ready, launch, purchase.
     */
    @Volatile var errorCode: String? = null
        private set
    @Volatile var responseCode: Int = 0
        private set
    @Volatile private var product: ProductDetails? = null
    @Volatile private var cachedAt = 0L

    /** 7.3.4: "Tester vitalicio 2026" (lista de Supabase). Lo pone la web al entrar. */
    @Volatile var tester = false
        private set
    /** Premium para toda la app: ha pagado en Google Play o es tester. */
    val premium: Boolean get() = active || tester

    fun setTester(on: Boolean) {
        if (tester == on) return
        tester = on
        notifyChange()
    }

    /** Avisa a la capa web y al reloj de cualquier cambio. */
    var onChange: (() -> Unit)? = null

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        cachedAt = p.getLong("at", 0L)
        active = p.getBoolean("active", false) && System.currentTimeMillis() - cachedAt < CACHE_MAX_MS
        if (client == null) client = newClient(ctx)
        refresh()
    }

    private fun newClient(ctx: Context): BillingClient =
        BillingClient.newBuilder(ctx)
            .setListener(purchasesListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
            )
            .enableAutoServiceReconnection()
            .build()

    // 7.3.2: el precio se vuelve a pedir SOLO hasta que llega. Con la conexion
    // colgada, repetir startConnection sobre el mismo cliente no sirve: hay que
    // abrir otro (video del 23 dic: 30 s en "Cargando el precio").
    private const val CONNECT_STUCK_MS = 6_000L
    private val RETRY_MS = longArrayOf(2_000, 4_000, 6_000, 8_000, 15_000, 30_000)
    private val main = Handler(Looper.getMainLooper())
    private var retryStep = 0
    private val retryTask = Runnable {
        if (product == null) {
            // Conectado pero sin respuesta despues de varios intentos: cliente nuevo
            if (retryStep == 4) resetClient()
            query()
            scheduleRetry()
        }
    }

    private fun scheduleRetry() {
        main.removeCallbacks(retryTask)
        if (product != null || retryStep >= RETRY_MS.size) return
        main.postDelayed(retryTask, RETRY_MS[retryStep++])
    }

    private fun resetClient() {
        val ctx = appContext ?: return
        // Si aun esta conectando no se corta: puede ir lento y contestar. Gana
        // el primero que responda (ver onBillingSetupFinished).
        if (client?.isReady == true) runCatching { client?.endConnection() }
        connecting = false
        available = false
        client = newClient(ctx)
    }

    @Volatile private var connecting = false
    @Volatile private var connectingSince = 0L

    private fun connect() {
        if (client?.isReady == true) { query(); return }
        if (connecting) {
            if (System.currentTimeMillis() - connectingSince < CONNECT_STUCK_MS) return
            resetClient()
        }
        val c = client ?: return
        connecting = true
        connectingSince = System.currentTimeMillis()
        runCatching {
            c.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (client !== c) { // respuesta tardia de un cliente anterior
                        val ok = result.responseCode == BillingClient.BillingResponseCode.OK
                        if (!ok || client?.isReady == true) { runCatching { c.endConnection() }; return }
                        val nuevo = client
                        client = c
                        runCatching { nuevo?.endConnection() }
                    }
                    connecting = false
                    available = result.responseCode == BillingClient.BillingResponseCode.OK
                    if (available) query() else fail("setup", result.responseCode, "setup ${result.responseCode}: ${result.debugMessage}")
                }
                override fun onBillingServiceDisconnected() {
                    if (client !== c) return
                    connecting = false
                    available = false
                    // 7.3.2: antes no se apuntaba y el muro se quedaba en
                    // "Cargando el precio" sin decir nada
                    fail("disconnected", -1, "Play cerro la conexion de pagos")
                }
            })
        }.onFailure { connecting = false; fail("setup", -1, "startConnection: ${it.message}") }
    }

    /** Vuelve a preguntar a Play. Siempre en el hilo principal: la web llama desde otro. */
    fun refresh() {
        main.post {
            query()
            retryStep = 0
            scheduleRetry()
        }
    }

    /** Compras y precio. */
    private fun query() {
        val c = client ?: return
        if (!c.isReady) { connect(); return }
        c.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, fromQuery = true)
            } else fail("query", result.responseCode, "compras ${result.responseCode}: ${result.debugMessage}")
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRODUCT_ID)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            )
        ).build()
        c.queryProductDetailsAsync(params) { result, details ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                product = details.productDetailsList.firstOrNull { it.productId == PRODUCT_ID }
                // 7.3.2: por que no viene (Billing 8): el codigo de Play va al muro
                val porQue = details.unfetchedProductList.firstOrNull { it.productId == PRODUCT_ID }?.statusCode ?: -1
                if (product == null) fail("no_product", porQue, "Play no devuelve $PRODUCT_ID (estado $porQue)")
                else { lastError = null; errorCode = null; responseCode = 0; notifyChange() }
            } else fail("query", result.responseCode, "producto ${result.responseCode}: ${result.debugMessage}")
        }
    }

    /** Oferta a comprar: la prueba gratis si Play la ofrece a este usuario; si no, el plan base. */
    private fun bestOffer(pd: ProductDetails): ProductDetails.SubscriptionOfferDetails? {
        val offers = pd.subscriptionOfferDetails.orEmpty()
        val plan = offers.filter { it.basePlanId == BASE_PLAN }.ifEmpty { offers }
        return plan.firstOrNull { it.offerId == TRIAL_OFFER }
            ?: plan.firstOrNull { it.offerId == null }
            ?: plan.firstOrNull()
    }

    fun buy(activity: Activity) {
        val c = client
        val pd = product
        if (c == null || !c.isReady || pd == null) {
            fail(if (pd == null && c?.isReady == true) "no_product" else "not_ready", 0, "Google Play aun no esta listo")
            refresh()
            return
        }
        val offer = bestOffer(pd) ?: run { fail("no_product", 0, "Sin plan $BASE_PLAN en Play"); return }
        val flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(pd)
                    .setOfferToken(offer.offerToken)
                    .build()
            )
        ).build()
        val r = c.launchBillingFlow(activity, flow)
        if (r.responseCode != BillingClient.BillingResponseCode.OK) fail("launch", r.responseCode, "compra ${r.responseCode}: ${r.debugMessage}")
    }

    private val purchasesListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> handlePurchases(purchases.orEmpty(), fromQuery = false)
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
            BillingClient.BillingResponseCode.USER_CANCELED -> notifyChange()
            else -> fail("purchase", result.responseCode, "compra ${result.responseCode}: ${result.debugMessage}")
        }
    }

    private fun handlePurchases(purchases: List<Purchase>, fromQuery: Boolean) {
        val mine = purchases.filter { PRODUCT_ID in it.products }
        val paid = mine.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        pending = mine.any { it.purchaseState == Purchase.PurchaseState.PENDING }
        // Google devuelve el dinero si no se confirma en 3 dias
        paid.filter { !it.isAcknowledged }.forEach { acknowledge(it) }
        if (fromQuery) {
            active = paid.isNotEmpty()
            checked = true
            save()
        } else if (paid.isNotEmpty()) {
            active = true
            checked = true
            save()
        }
        notifyChange()
    }

    private fun acknowledge(p: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
        client?.acknowledgePurchase(params) { r ->
            if (r.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "No se pudo confirmar la compra: ${r.responseCode} ${r.debugMessage}")
            }
        }
    }

    private fun save() {
        cachedAt = System.currentTimeMillis()
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("active", active)?.putLong("at", cachedAt)?.apply()
    }

    private fun fail(code: String, response: Int, msg: String) {
        Log.w(TAG, msg)
        lastError = msg
        errorCode = code
        responseCode = response
        notifyChange()
    }

    private fun notifyChange() { runCatching { onChange?.invoke() } }

    /** Dias de un periodo ISO 8601 de Play: P7D, P1W, P1M... */
    private fun periodDays(p: String): Int {
        val m = Regex("P(\\d+)([DWMY])").find(p) ?: return 0
        val n = m.groupValues[1].toInt()
        return when (m.groupValues[2]) { "D" -> n; "W" -> n * 7; "M" -> n * 30; else -> n * 365 }
    }

    /** Estado para la capa web, con el precio tal cual lo da Google Play. */
    fun statusJson(): String {
        val o = JSONObject()
            .put("available", available)
            .put("checked", checked)
            .put("active", premium)
            .put("paid", active)
            .put("tester", tester)
            .put("pending", pending)
            .put("cachedAt", cachedAt)
            .put("error", lastError ?: JSONObject.NULL)
            .put("errorCode", errorCode ?: JSONObject.NULL)
            .put("responseCode", responseCode)
        product?.let { pd ->
            val offer = bestOffer(pd)
            val phases = offer?.pricingPhases?.pricingPhaseList.orEmpty()
            val trial = phases.firstOrNull { it.priceAmountMicros == 0L }
            val paid = phases.lastOrNull { it.priceAmountMicros > 0L }
            o.put("product", JSONObject()
                .put("title", pd.name)
                .put("price", paid?.formattedPrice ?: "")
                .put("period", paid?.billingPeriod ?: "")
                .put("trialDays", trial?.let { periodDays(it.billingPeriod) } ?: 0)
                .put("offerId", offer?.offerId ?: JSONObject.NULL))
        }
        return o.toString()
    }

    /** Lo que se manda al reloj: solo si hay suscripcion. */
    fun watchJson(): String = JSONObject()
        .put("premium", premium)
        .put("checked", checked)
        .put("ts", System.currentTimeMillis())
        .toString()
}
