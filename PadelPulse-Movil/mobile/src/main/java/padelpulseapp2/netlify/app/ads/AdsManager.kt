package padelpulseapp2.netlify.app.ads

import android.app.Activity
import android.content.pm.ApplicationInfo
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import padelpulseapp2.netlify.app.billing.PremiumBilling
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Anuncios de la version GRATUITA (7.3.0). Premium no ve ninguno.
 *
 * Reglas (docs/DECISIONES_7.3.0.md):
 * - Banner solo en Historial y Salud (lo pide la capa web). Nunca en el
 *   marcador, el marcador grande, Ajustes ni el muro de pago.
 * - Pantalla completa solo al terminar un partido gratis, como mucho uno cada
 *   [INTERSTITIAL_GAP_MS].
 * - En la UE, el formulario de consentimiento de Google (UMP) va antes de
 *   pedir ningun anuncio.
 * - El reloj no lleva anuncios.
 *
 * Identificadores: la version release (la de Google Play) usa los REALES de la
 * cuenta de AdMob de EBLDigital; la debug (Run desde Android Studio) usa los DE
 * PRUEBA de Google, para que nadie vea ni toque anuncios reales mientras
 * prueba. El ID de la app va en build.gradle.kts (admobAppId), por tipo de build.
 */
object AdsManager {
    // ── Identificadores ──
    // Reales (AdMob, app ca-app-pub-4839497814812734~7043833060)
    private const val BANNER_REAL = "ca-app-pub-4839497814812734/3142924537"        // PadelPulse banner
    private const val INTERSTITIAL_REAL = "ca-app-pub-4839497814812734/5128116164"  // PadelPulse fin de partido
    // De prueba de Google (solo en la build debug)
    private const val BANNER_TEST = "ca-app-pub-3940256099942544/9214589741"
    private const val INTERSTITIAL_TEST = "ca-app-pub-3940256099942544/1033173712"

    private fun isDebug(activity: Activity) =
        (activity.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    private fun bannerUnit(activity: Activity) = if (isDebug(activity)) BANNER_TEST else BANNER_REAL
    private fun interstitialUnit(activity: Activity) =
        if (isDebug(activity)) INTERSTITIAL_TEST else INTERSTITIAL_REAL

    private const val TAG = "PadelPulseAds"
    private const val INTERSTITIAL_GAP_MS = 4L * 60 * 1000

    private val started = AtomicBoolean(false)
    @Volatile private var ready = false
    private var consent: ConsentInformation? = null
    private var banner: AdView? = null
    private var interstitial: InterstitialAd? = null
    private var lastInterstitialAt = 0L

    /** Quien paga no ve anuncios: se comprueba aqui tambien, no solo en la web. */
    private val allowed get() = !PremiumBilling.active

    /**
     * Consentimiento y arranque del SDK, una sola vez y solo para quien no
     * tiene Premium. Lo llama la web cuando Play confirma que es gratis.
     */
    fun ensureStarted(activity: Activity) {
        if (!allowed || !started.compareAndSet(false, true)) return
        val ci = UserMessagingPlatform.getConsentInformation(activity)
        consent = ci
        ci.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) Log.w(TAG, "Consentimiento: ${formError.message}")
                    if (ci.canRequestAds()) startSdk(activity)
                }
            },
            { err -> Log.w(TAG, "Consentimiento: ${err.message}") }
        )
        // Si ya se dio el consentimiento en otra sesion, no hace falta esperar
        if (ci.canRequestAds()) startSdk(activity)
    }

    private fun startSdk(activity: Activity) {
        if (ready) return
        ready = true
        MobileAds.initialize(activity) {}
        preloadInterstitial(activity)
    }

    /** ¿Hay que ofrecer "Privacidad de anuncios" en Ajustes? (UE) */
    fun privacyOptionsRequired(): Boolean =
        consent?.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { err ->
            if (err != null) Log.w(TAG, "Opciones de privacidad: ${err.message}")
        }
    }

    /**
     * Banner abajo, encima de la barra de pestañas de la web.
     * [bottomCssPx]: alto de la barra de pestañas, en px CSS de la web.
     */
    fun showBanner(activity: Activity, show: Boolean, bottomCssPx: Int) {
        if (!show || !allowed || !ready) { hideBanner(); return }
        val root = activity.findViewById<ViewGroup>(padelpulseapp2.netlify.app.R.id.main) ?: return
        val density = activity.resources.displayMetrics.density
        val ad = banner ?: AdView(activity).also { v ->
            val widthDp = (activity.resources.displayMetrics.widthPixels / density).toInt()
            v.adUnitId = bannerUnit(activity)
            v.setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp))
            v.loadAd(AdRequest.Builder().build())
            banner = v
        }
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply { bottomMargin = (bottomCssPx * density).toInt() }
        if (ad.parent == null) root.addView(ad, lp) else ad.layoutParams = lp
        ad.visibility = View.VISIBLE
    }

    fun hideBanner() {
        banner?.visibility = View.GONE
    }

    /** Al acabar Premium o al pagar: fuera todo. */
    fun disable() {
        banner?.let { (it.parent as? ViewGroup)?.removeView(it); it.destroy() }
        banner = null
        interstitial = null
    }

    private fun preloadInterstitial(activity: Activity) {
        if (!allowed || !ready || interstitial != null) return
        InterstitialAd.load(activity, interstitialUnit(activity), AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "Pantalla completa sin cargar: ${error.message}")
                }
            })
    }

    /** Al terminar un partido gratis. Devuelve true si se ha enseñado. */
    fun showInterstitial(activity: Activity): Boolean {
        if (!allowed || !ready) return false
        val now = SystemClock.elapsedRealtime()
        if (lastInterstitialAt != 0L && now - lastInterstitialAt < INTERSTITIAL_GAP_MS) return false
        val ad = interstitial ?: run { preloadInterstitial(activity); return false }
        interstitial = null
        lastInterstitialAt = now
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { preloadInterstitial(activity) }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { preloadInterstitial(activity) }
        }
        ad.show(activity)
        return true
    }
}
