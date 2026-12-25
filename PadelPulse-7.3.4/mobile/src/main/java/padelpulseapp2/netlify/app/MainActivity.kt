package padelpulseapp2.netlify.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.MessageClient
import org.json.JSONObject
import padelpulseapp2.netlify.app.sync.AuthLink
import padelpulseapp2.netlify.app.sync.PendingInbox
import padelpulseapp2.netlify.app.sync.SyncProtocol
import padelpulseapp2.netlify.app.sync.WearLink
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    companion object {
        const val TAG = "PadelPulse"
        const val APP_VERSION = "7.3.4"

        // Los mismos que usa la capa JS. La clave publicable esta pensada para
        // ir en el cliente; lo que protege los datos son las politicas RLS.
        const val SUPABASE_URL = "https://fdlcdzlvvxqhzougcjwd.supabase.co"
        const val SUPABASE_KEY = "sb_publishable_Q7D-EMj-MW4df-VzAbSNmg_eumYPvtM"
        var webView: WebView? = null
        var instance: MainActivity? = null
    }

    /** Sesion del enlace del correo llegada antes de que el WebView estuviera listo. */
    private var sesionPendiente: String? = null
    /** El reloj pidio iniciar sesion antes de que la pagina terminara de cargar. */
    private var loginPendiente = false
    private var premiumPendiente = false

    /**
     * Volumen de la voz de la app, de 0 a 1.
     *
     * En una pista hay viento, pelotazos y gente hablando: la voz por defecto
     * del sistema se pierde. Este valor se aplica a cada frase, y con
     * [subirVolumenDelMovil] se puede ademas poner el volumen multimedia del
     * telefono al maximo mientras dura el partido.
     */
    internal var volumenVoz: Float = 1.0f

    /** Escucha continua: el microfono se vuelve a abrir solo tras cada frase. */
    internal var escuchaContinua = false

    /** True mientras el TTS canta el punto: el microfono no debe estar abierto. */
    @Volatile private var hablando = false
    private var escuchando = false

    private var speechRecognizer: SpeechRecognizer? = null
    internal var tts: TextToSpeech? = null
    private var webReady = false

    internal val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startMic()
            else Toast.makeText(this, "Permiso de audio denegado", Toast.LENGTH_SHORT).show()
        }

    // 7.3.2: con la app abierta el mensaje del reloj se entrega aqui mismo a la
    // web. Antes solo se apuntaba la presencia y el contenido dependia de que el
    // sistema arrancase PhoneWearableListenerService, cosa que en algunos moviles
    // (OPPO/ColorOS) no pasa: el movil decia "El reloj no contesta". Si llega por
    // los dos lados, PPSync descarta el repetido por su seq.
    private val messageListener = MessageClient.OnMessageReceivedListener { ev ->
        WearLink.setConnected(true)
        WearLink.updateAppOnWatch(true)
        if (ev.path.startsWith("/padel")) {
            val payload = String(ev.data, Charsets.UTF_8)
            Log.d(TAG, "Del reloj (app abierta): ${ev.path}")
            if (!deliverToWeb(ev.path, payload)) PendingInbox.put(this, ev.path, payload)
        }
    }

    // La capacidad dice si PadelPulse esta en el reloj, no si hay enlace (eso
    // lo da el sistema): antes se mezclaban y salia "sin reloj" con el
    // Bluetooth bien.
    private val capabilityListener = CapabilityClient.OnCapabilityChangedListener { info ->
        WearLink.updateAppOnWatch(info.nodes.isNotEmpty() || WearLink.appOnWatch == true)
        WearLink.refreshConnection(this)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this
        try {
            setContentView(R.layout.activity_main)
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

            // 7.2.9: suscripcion Premium. Cada cambio va a la web y al reloj.
            padelpulseapp2.netlify.app.billing.PremiumBilling.onChange = {
                runOnUiThread {
                    // Quien paga no ve anuncios: se quitan en el acto
                    if (padelpulseapp2.netlify.app.billing.PremiumBilling.premium) {
                        padelpulseapp2.netlify.app.ads.AdsManager.disable()
                    }
                    val json = padelpulseapp2.netlify.app.billing.PremiumBilling.statusJson()
                    evalJs("if(window.PPPremium) PPPremium.onNative(${JSONObject.quote(json)});")
                    sendPremiumToWatch()
                }
            }
            padelpulseapp2.netlify.app.billing.PremiumBilling.init(this)
            // 7.3.2: cuando el SDK de anuncios termina de arrancar, la web vuelve
            // a pedir el banner (si ya estaba en Historial o Salud no salia)
            padelpulseapp2.netlify.app.ads.AdsManager.onReady = {
                evalJs("if(window.PPAds) PPAds.sync();")
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    "score_channel", "PadelPulse", NotificationManager.IMPORTANCE_LOW
                )
                getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
            }

            val wv = findViewById<WebView>(R.id.webView)
            webView = wv
            wv?.apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                // La app es 100% local (Tailwind, tipografias e iconos van en assets),
                // asi que no hace falta permitir contenido mixto ni trafico en claro.
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

                addJavascriptInterface(AndroidBridge(this@MainActivity), "AndroidBridge")

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        webReady = true
                        WearLink.refreshConnection(this@MainActivity)
                        pushConnectionToWeb(WearLink.connected, WearLink.watchName)
                        // Mensajes que llegaron con la app cerrada
                        val pending = PendingInbox.drain(this@MainActivity)
                        evalJs("if(window.PPSync) PPSync.drainNative(${JSONObject.quote(pending)});")
                        // Si el enlace del correo abrio la app desde cero, la
                        // sesion espera aqui a que la pagina este lista.
                        if (loginPendiente) {
                            loginPendiente = false
                            evalJs("if(window.openLoginFromWatch) openLoginFromWatch();")
                        }
                        if (premiumPendiente) {
                            premiumPendiente = false
                            evalJs("if(window.PPPremium) PPPremium.openPaywall();")
                        }
                        sesionPendiente?.let { json ->
                            sesionPendiente = null
                            evalJs("if(window.Auth) Auth.onEmailLink(${JSONObject.quote(json)});")
                        }
                    }
                }
                setBackgroundColor(android.graphics.Color.BLACK)
                loadUrl("file:///android_asset/code.html")
            }

            tts = TextToSpeech(this, this)
            if (SpeechRecognizer.isRecognitionAvailable(this)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
            }

            WearLink.onConnectionChanged = { connected, name ->
                runOnUiThread { pushConnectionToWeb(connected, name) }
            }
            WearLink.onWatchApp = { onWatch ->
                evalJs("if(window.PPSync && PPSync.onWatchApp) PPSync.onWatchApp(${onWatch ?: "null"});")
            }
            WearLink.announce(this)

            // El enlace del correo puede haber arrancado la app desde cero
            manejarEnlaceDelCorreo(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error en onCreate", e)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        manejarEnlaceDelCorreo(intent)
    }

    /**
     * El usuario ha abierto el enlace de "he perdido la contraseña". Se lee la
     * sesion temporal que trae -en segundo plano, que hay una llamada de red-
     * y se le pasa a la capa JS, que pedira la contraseña nueva.
     */
    private fun manejarEnlaceDelCorreo(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme != "padelpulse") return
        // El reloj pide iniciar sesion: se abre la pantalla de cuenta
        if (uri.host == "login") {
            if (webReady && webView != null) evalJs("if(window.openLoginFromWatch) openLoginFromWatch();")
            else loginPendiente = true
            return
        }
        // El reloj pide suscribirse: se abre el muro de Premium
        if (uri.host == "premium") {
            if (webReady && webView != null) evalJs("if(window.PPPremium) PPPremium.openPaywall();")
            else premiumPendiente = true
            return
        }
        Thread {
            val json = AuthLink.handleCallback(uri, SUPABASE_URL, SUPABASE_KEY)
            if (json == null) {
                Log.w(TAG, "El enlace del correo no traia nada aprovechable")
                return@Thread
            }
            runOnUiThread {
                if (webReady && webView != null) {
                    evalJs("if(window.Auth) Auth.onEmailLink(${JSONObject.quote(json)});")
                } else {
                    sesionPendiente = json
                }
            }
        }.start()
    }

    override fun onResume() {
        super.onResume()
        WearLink.addListeners(this, messageListener, capabilityListener)
        WearLink.refreshConnection(this)
        sendHello()
        // Al volver (p. ej. de cancelar en Google Play) se pregunta otra vez
        padelpulseapp2.netlify.app.billing.PremiumBilling.refresh()
        // 7.3.2: y si fallo la consulta del consentimiento de anuncios, tambien
        padelpulseapp2.netlify.app.ads.AdsManager.onResume(this)
    }

    /** Un solo pago vale para los dos: el reloj recibe si hay suscripcion. */
    fun sendPremiumToWatch() {
        WearLink.send(this, SyncProtocol.PATH_PREMIUM,
            JSONObject(padelpulseapp2.netlify.app.billing.PremiumBilling.watchJson())
                .put("seq", WearLink.nextSeq()).toString())
    }

    override fun onPause() {
        super.onPause()
        WearLink.removeListeners(this, messageListener, capabilityListener)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
        WearLink.onConnectionChanged = null
        WearLink.onWatchApp = null
        webReady = false
        instance = null
        webView = null
        super.onDestroy()
    }

    // ── Puente hacia la capa JS ──────────────────────────────────────────

    internal fun evalJs(js: String) {
        runOnUiThread { runCatching { webView?.evaluateJavascript(js, null) } }
    }

    /**
     * Entrega un mensaje del reloj a PPSync. Devuelve false si el WebView no esta
     * listo, para que el servicio lo guarde en el buzon.
     */
    fun deliverToWeb(path: String, payload: String): Boolean {
        if (!webReady || webView == null) return false
        evalJs(
            "if(window.PPSync) PPSync.onNative(${JSONObject.quote(path)}, ${JSONObject.quote(payload)});"
        )
        return true
    }

    private fun pushConnectionToWeb(connected: Boolean, name: String) {
        evalJs(
            "if(window.PPSync) PPSync.onConnection($connected, ${JSONObject.quote(name)});"
        )
    }

    fun sendToWatch(path: String, payload: String) = WearLink.send(this, path, payload)

    private fun sendHello() {
        val payload = JSONObject()
            .put("v", SyncProtocol.VERSION)
            .put("src", SyncProtocol.SRC_PHONE)
            .put("seq", WearLink.nextSeq())
            .put("ts", System.currentTimeMillis())
            .put("app", APP_VERSION)
            .put("proto", SyncProtocol.VERSION)
            .toString()
        sendToWatch(SyncProtocol.PATH_HELLO, payload)
    }

    // ── Voz ──────────────────────────────────────────────────────────────

    /** Idioma con el que se escucha. Lo pone la capa JS al cambiarlo. */
    internal var idiomaVoz: String = "es-ES"

    internal fun startMic() {
        if (escuchando) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            // Sin esto se escucha en el idioma del telefono, que no tiene por
            // que ser el de la app.
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, idiomaVoz)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // Un punto se canta en dos palabras: no hace falta esperar mas.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 900L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 900L)
        }
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                escuchando = false
                // Todas las transcripciones, de mas a menos probable: la web se
                // queda con la primera que entienda del todo ("punto para Edu"
                // puede llegar como "punto para él").
                val lista = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val txt = lista.firstOrNull()?.lowercase() ?: ""
                val todas = org.json.JSONArray(lista).toString()
                evalJs("if(typeof processVoiceAlternatives==='function') processVoiceAlternatives($todas);" +
                       " else if(typeof processVoiceCommand==='function') processVoiceCommand(${JSONObject.quote(txt)});")
                reabrirSiContinua()
            }
            override fun onPartialResults(p0: Bundle?) {
                val txt = p0?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull() ?: return
                // Se enseña lo que va oyendo: sin esto el usuario no sabe si el
                // microfono le esta cogiendo o esta hablando a la nada.
                evalJs("if(typeof onVoicePartial==='function') onVoicePartial(${JSONObject.quote(txt)});")
            }
            override fun onReadyForSpeech(p0: Bundle?) {
                escuchando = true
                evalJs("if(typeof onVoiceState==='function') onVoiceState('listening');")
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(p0: Float) {}
            override fun onBufferReceived(p0: ByteArray?) {}
            override fun onEndOfSpeech() {
                evalJs("if(typeof onVoiceState==='function') onVoiceState('processing');")
            }
            override fun onError(code: Int) {
                escuchando = false
                Log.w(TAG, "Error de voz: $code")
                // Que no se oyera nada es lo normal entre punto y punto: se
                // vuelve a abrir sin molestar. Lo demas si se cuenta.
                val silencio = code == SpeechRecognizer.ERROR_NO_MATCH ||
                               code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                if (!silencio) {
                    evalJs("if(typeof onVoiceError==='function') onVoiceError($code);")
                }
                reabrirSiContinua()
            }
            override fun onEvent(p0: Int, p1: Bundle?) {}
        })
        runCatching { speechRecognizer?.startListening(intent) }
            .onFailure { Log.w(TAG, "No se pudo abrir el microfono", it) }
    }

    /**
     * En modo continuo el microfono se vuelve a abrir solo, con un respiro
     * para que no se grabe a si misma la voz de la app cantando el punto.
     */
    private fun reabrirSiContinua() {
        if (!escuchaContinua) {
            evalJs("if(typeof onVoiceState==='function') onVoiceState('off');")
            return
        }
        // Mientras la app canta el punto no se abre el microfono: se oiria a si
        // misma y volveria a procesar el comando que acaba de ejecutar. Se
        // vuelve a mirar cada poco hasta que termine.
        if (hablando) {
            webView?.postDelayed({ reabrirSiContinua() }, 250)
            return
        }
        webView?.postDelayed({ if (escuchaContinua && !hablando) startMic() }, 700)
    }

    internal fun pararMic() {
        escuchaContinua = false
        escuchando = false
        runCatching { speechRecognizer?.cancel() }
        evalJs("if(typeof onVoiceState==='function') onVoiceState('off');")
    }

    // ── Voz de la app ────────────────────────────────────────────────────

    /**
     * Habla. El volumen va por parametro en cada frase porque el TTS no
     * guarda un volumen "de serie": si no se le dice nada, usa el del sistema
     * y en una pista eso no se oye.
     */
    /** Idioma que tiene puesto el TTS ahora mismo, para no recargarlo en cada punto. */
    private var idiomaTts = ""

    /**
     * Canta un texto en el idioma de la app.
     *
     * Antes el TTS se fijaba en español al arrancar y no se volvia a tocar, asi
     * que jugando en ingles o en italiano el movil cantaba los puntos con
     * fonetica española. El idioma llega ya resuelto desde el JS (es-ES, en-GB,
     * ...) y solo se cambia cuando cambia de verdad.
     *
     * Si el telefono no tiene voz para ese idioma se sigue con la que haya: mas
     * vale cantar el punto con acento raro que quedarse callado.
     */
    internal fun decir(texto: String, idioma: String = "") {
        val tag = idioma.ifBlank { "es-ES" }
        if (tag != idiomaTts) {
            val res = runCatching { tts?.setLanguage(Locale.forLanguageTag(tag)) }.getOrNull()
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "Sin voz instalada para $tag; se canta con la que haya")
            }
            idiomaTts = tag
        }
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volumenVoz)
        }
        hablando = true
        tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, params, "pp")
    }

    /**
     * Sube el volumen multimedia del telefono al maximo. Es lo unico que hace
     * que se oiga de verdad al otro lado de la pista: por muy alto que se pida
     * el TTS, nunca pasa del volumen del sistema.
     */
    internal fun subirVolumenDelMovil(): Int {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return -1
        return runCatching {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, max, 0)
            100
        }.getOrDefault(-1)
    }

    /** Volumen multimedia del telefono, en porcentaje. */
    internal fun volumenDelMovil(): Int {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return -1
        return runCatching {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (max <= 0) -1
            else (am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / max)
        }.getOrDefault(-1)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        // El idioma lo pone decir() en cada frase, segun el que tenga la app.
        /*
         * Saber cuando la app esta cantando el punto es lo que evita que el
         * microfono se oiga a si misma. Sin esto se reabria a los 700 ms, en
         * mitad del anuncio, y el reconocedor devolvia otra vez la misma frase:
         * el ultimo comando se contaba dos veces.
         */
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { hablando = true }
            override fun onDone(id: String?) { hablando = false }
            @Deprecated("La firma sin errorCode es la que llaman las versiones viejas")
            override fun onError(id: String?) { hablando = false }
            override fun onError(id: String?, errorCode: Int) { hablando = false }
        })
        // Por multimedia y no por notificaciones: es el canal que el usuario
        // sube con los botones del lateral, y el que no se silencia solo.
        runCatching {
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        }
    }

    // ── Interfaz que ve el JavaScript ────────────────────────────────────

    class AndroidBridge(private val activity: MainActivity) {

        /** 7.3.3: hay ID de cliente de Google puesto (si no, no sale el boton). */
        @JavascriptInterface
        fun googleAvailable(): Boolean =
            padelpulseapp2.netlify.app.auth.GoogleSignIn.configured(activity)

        /** 7.3.3: abre el selector de cuentas de Google; contesta en Auth.onGoogle. */
        @JavascriptInterface
        fun googleSignIn() {
            activity.runOnUiThread {
                padelpulseapp2.netlify.app.auth.GoogleSignIn.start(activity) { ok, token, nonce, error ->
                    val json = JSONObject()
                        .put("ok", ok).put("id_token", token).put("nonce", nonce).put("error", error)
                        .toString()
                    activity.evalJs("if(window.Auth && Auth.onGoogle) Auth.onGoogle(${JSONObject.quote(json)});")
                }
            }
        }

        /** Envio generico: PPSync construye el JSON y lo manda por aqui. */
        @JavascriptInterface
        fun send(path: String, payload: String) {
            if (path.startsWith("/padel/")) activity.sendToWatch(path, payload)
        }

        @JavascriptInterface
        fun isWatchConnected(): Boolean = WearLink.connected

        /** "true", "false" o "null" (aun no se sabe): PadelPulse en el reloj. */
        @JavascriptInterface
        fun appOnWatch(): String = WearLink.appOnWatch?.toString() ?: "null"

        /** "Buscar reloj": vuelve a mirar el enlace y si la app esta en el reloj. */
        @JavascriptInterface
        fun findWatch() = WearLink.refreshConnection(activity)

        /**
         * "Instalar en el reloj": abre la ficha de PadelPulse en la Play Store
         * de cada reloj conectado. Es la forma oficial de Wear OS.
         */
        @JavascriptInterface
        fun installOnWatch() {
            Thread {
                val ok = runCatching {
                    val nodes = com.google.android.gms.tasks.Tasks.await(
                        com.google.android.gms.wearable.Wearable.getNodeClient(activity).connectedNodes
                    )
                    if (nodes.isEmpty()) return@runCatching false
                    val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=${activity.packageName}"))
                        .addCategory(Intent.CATEGORY_BROWSABLE)
                    val helper = androidx.wear.remote.interactions.RemoteActivityHelper(activity)
                    nodes.forEach { n -> helper.startRemoteActivity(intent, n.id).get() }
                    true
                }.getOrDefault(false)
                activity.runOnUiThread {
                    Toast.makeText(
                        activity,
                        if (ok) "Mira el reloj: instala PadelPulse" else "No se pudo abrir la Play Store del reloj",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }.start()
        }

        @JavascriptInterface
        fun watchName(): String = WearLink.watchName

        @JavascriptInterface
        fun nextSeq(): String = WearLink.nextSeq().toString()

        @JavascriptInterface
        fun acceptSeq(seq: String): Boolean =
            WearLink.acceptSeq(seq.toLongOrNull() ?: 0L)

        @JavascriptInterface
        fun appVersion(): String = APP_VERSION

        @JavascriptInterface
        fun protocolVersion(): Int = SyncProtocol.VERSION

        @JavascriptInterface
        fun refreshConnection() = WearLink.refreshConnection(activity)

        @JavascriptInterface
        fun savePairing(code: String, paired: Boolean) {
            activity.getSharedPreferences("padel", 0).edit()
                .putString("pairingCode", code)
                .putBoolean("watchPaired", paired)
                .apply()
        }

        /**
         * La parte nativa tiene que saber si se acepta el vinculo sin codigo:
         * con la app cerrada no hay web que lo decida, y el reloj pide el
         * vinculo en cuanto ve el movil.
         */
        @JavascriptInterface
        fun setAutoPair(on: Boolean) {
            activity.getSharedPreferences("padel", 0).edit().putBoolean("autoPair", on).apply()
        }

        @JavascriptInterface
        fun loadPairing(): String = JSONObject()
            .put("code", activity.getSharedPreferences("padel", 0).getString("pairingCode", "") ?: "")
            .put("paired", activity.getSharedPreferences("padel", 0).getBoolean("watchPaired", false))
            .toString()

        @JavascriptInterface
        fun toast(msg: String) {
            activity.runOnUiThread { Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show() }
        }

        // ── Compartir ────────────────────────────────────────────────────
        // Dentro de un WebView no hay window.open ni navigator.share, asi que
        // los botones de compartir no hacian nada. Todo pasa por intents nativos.

        /** Hoja de compartir del sistema: WhatsApp, Telegram, correo, lo que haya. */
        @JavascriptInterface
        fun shareText(text: String, subject: String) {
            activity.runOnUiThread {
                runCatching {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                        if (subject.isNotEmpty()) putExtra(Intent.EXTRA_SUBJECT, subject)
                    }
                    activity.startActivity(Intent.createChooser(send, subject.ifEmpty { "PadelPulse" }))
                }.onFailure {
                    Toast.makeText(activity, "No se pudo compartir", Toast.LENGTH_SHORT).show()
                }
            }
        }

        /**
         * Invitacion con el logo: la imagen va adjunta y el mensaje (con el enlace
         * de Play) es su pie. Con [phone] va directa al chat de esa persona en
         * WhatsApp; sin el, a la hoja de compartir. Si algo falla cae en el texto
         * solo, para que invitar nunca se quede en un boton mudo.
         */
        @JavascriptInterface
        fun shareInvite(text: String, subject: String, phone: String) {
            activity.runOnUiThread {
                val uri = runCatching {
                    val dir = java.io.File(activity.cacheDir, "share").apply { mkdirs() }
                    val file = java.io.File(dir, "padelpulse-logo.png")
                    activity.resources.openRawResource(R.drawable.logo).use { input ->
                        file.outputStream().use { input.copyTo(it) }
                    }
                    FileProvider.getUriForFile(activity, activity.packageName + ".fileprovider", file)
                }.getOrNull()
                if (uri == null) { shareText(text, subject); return@runOnUiThread }

                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, text)
                    if (subject.isNotEmpty()) putExtra(Intent.EXTRA_SUBJECT, subject)
                    clipData = android.content.ClipData.newRawUri("PadelPulse", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                if (phone.isNotEmpty()) {
                    for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
                        val direct = Intent(send).setPackage(pkg)
                            .putExtra("jid", "$phone@s.whatsapp.net")
                        if (runCatching { activity.startActivity(direct); true }.getOrDefault(false)) return@runOnUiThread
                    }
                }
                runCatching {
                    activity.startActivity(Intent.createChooser(send, subject.ifEmpty { "PadelPulse" }))
                }.onFailure { shareText(text, subject) }
            }
        }

        /**
         * Directo a WhatsApp. Si no esta instalado cae en la hoja de compartir
         * normal, para no dejar al usuario con un boton que no hace nada.
         */
        @JavascriptInterface
        fun shareToWhatsApp(text: String) {
            activity.runOnUiThread {
                val direct = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                    setPackage("com.whatsapp")
                }
                val ok = runCatching { activity.startActivity(direct); true }.getOrDefault(false)
                if (!ok) {
                    // WhatsApp Business o sin WhatsApp: probamos y si no, hoja generica
                    val business = Intent(direct).setPackage("com.whatsapp.w4b")
                    val ok2 = runCatching { activity.startActivity(business); true }.getOrDefault(false)
                    if (!ok2) shareText(text, "PadelPulse")
                }
            }
        }

        @JavascriptInterface
        fun copyText(text: String) {
            activity.runOnUiThread {
                runCatching {
                    val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE)
                        as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("PadelPulse", text))
                    Toast.makeText(activity, "Copiado", Toast.LENGTH_SHORT).show()
                }
            }
        }

        /** Abre una url fuera de la app (navegador), no dentro del WebView. */
        @JavascriptInterface
        fun openExternal(url: String) {
            activity.runOnUiThread {
                runCatching {
                    activity.startActivity(
                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }

        @JavascriptInterface
        fun vibrate(ms: Int) {
            runCatching {
                val v = activity.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(android.os.VibrationEffect.createOneShot(
                        ms.toLong().coerceIn(10, 500), android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION") v.vibrate(ms.toLong().coerceIn(10, 500))
                }
            }
        }

        /**
         * Vibracion con patron (7.2.8): "vibra,pausa,vibra..." en ms, como
         * navigator.vibrate. amplitude 1..255 para un toque suave (punto que
         * llega del reloj); -1 = la fuerza normal del movil.
         */
        @JavascriptInterface
        fun vibratePattern(pattern: String, amplitude: Int) {
            runCatching {
                val on = pattern.split(',').mapNotNull { it.trim().toLongOrNull() }
                    .map { it.coerceIn(0L, 1000L) }.take(12)
                if (on.isEmpty()) return
                val v = activity.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                if (!v.hasVibrator()) return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    // createWaveform empieza con una espera: se antepone un 0
                    val timings = LongArray(on.size + 1) { if (it == 0) 0L else on[it - 1] }
                    val amp = if (amplitude in 1..255 && v.hasAmplitudeControl()) amplitude
                              else android.os.VibrationEffect.DEFAULT_AMPLITUDE
                    val amps = IntArray(timings.size) { if (it % 2 == 1) amp else 0 }
                    v.vibrate(android.os.VibrationEffect.createWaveform(timings, amps, -1))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(LongArray(on.size + 1) { if (it == 0) 0L else on[it - 1] }, -1)
                }
            }
        }

        /**
         * Marcador grande (7.2.8): brillo de esta ventana, 1..100 (%); -1 vuelve
         * al brillo del sistema. No pide permisos: solo afecta a la app abierta.
         */
        @JavascriptInterface
        fun setScreenBrightness(percent: Int) {
            activity.runOnUiThread {
                runCatching {
                    val lp = activity.window.attributes
                    lp.screenBrightness = if (percent in 1..100) percent / 100f
                        else android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    activity.window.attributes = lp
                }
            }
        }

        /** Marcador grande (7.2.8): oculta o muestra las barras del sistema. */
        @JavascriptInterface
        fun setImmersive(on: Boolean) {
            activity.runOnUiThread {
                runCatching {
                    val ctl = androidx.core.view.WindowCompat.getInsetsController(
                        activity.window, activity.window.decorView)
                    if (on) {
                        ctl.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat
                            .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        ctl.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                    } else {
                        ctl.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                    }
                }
            }
        }

        /** Escucha una sola frase. */
        @JavascriptInterface
        fun startVoiceCommand() = pedirMicro(false)

        /** Modo arbitro: el microfono se queda abierto entre punto y punto. */
        @JavascriptInterface
        fun startVoiceContinuous() = pedirMicro(true)

        @JavascriptInterface
        fun stopVoice() {
            activity.runOnUiThread { activity.pararMic() }
        }

        private fun pedirMicro(continuo: Boolean) {
            activity.runOnUiThread {
                if (ContextCompat.checkSelfPermission(activity, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                    activity.escuchaContinua = continuo
                    activity.startMic()
                } else {
                    activity.requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }

        /** Corta la frase que se este cantando: al silenciar la voz, calla ya. */
        @JavascriptInterface
        fun stopSpeaking() {
            activity.runOnUiThread { runCatching { activity.tts?.stop() } }
        }

        @JavascriptInterface
        fun speak(text: String) {
            activity.runOnUiThread { activity.decir(text) }
        }

        /** Canta en el idioma de la app: "es-ES", "en-GB", "it-IT"... */
        @JavascriptInterface
        fun speakIn(text: String, lang: String) {
            activity.runOnUiThread { activity.decir(text, lang) }
        }

        /** Volumen de la voz de la app, 0-100. */
        @JavascriptInterface
        fun setVoiceVolume(pct: Int) {
            activity.volumenVoz = (pct.coerceIn(0, 100)) / 100f
        }

        /**
         * Pone el volumen multimedia del telefono al maximo. Por muy alto que
         * se pida el TTS nunca pasa del volumen del sistema, asi que sin esto
         * no hay forma de que se oiga al otro lado de la pista.
         */
        @JavascriptInterface
        fun maxDeviceVolume(): Int = activity.subirVolumenDelMovil()

        // ── Premium (7.2.9) ──
        /** Estado de la suscripcion y precio de Google Play, en JSON. */
        @JavascriptInterface
        fun premiumStatus(): String = padelpulseapp2.netlify.app.billing.PremiumBilling.statusJson()

        @JavascriptInterface
        fun premiumRefresh() { padelpulseapp2.netlify.app.billing.PremiumBilling.refresh() }

        @JavascriptInterface
        fun premiumBuy() {
            activity.runOnUiThread { padelpulseapp2.netlify.app.billing.PremiumBilling.buy(activity) }
        }

        /** Gestionar o cancelar: la pagina de suscripciones de Google Play. */
        @JavascriptInterface
        fun premiumManage() {
            runCatching {
                activity.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                    "https://play.google.com/store/account/subscriptions?sku=" +
                        padelpulseapp2.netlify.app.billing.PremiumBilling.PRODUCT_ID +
                        "&package=" + activity.packageName)))
            }
        }

        // ── Anuncios, solo version gratuita (7.3.0) ──
        /** La web lo llama cuando Play confirma que no hay Premium. */
        @JavascriptInterface
        fun adsStart() {
            activity.runOnUiThread { padelpulseapp2.netlify.app.ads.AdsManager.ensureStarted(activity) }
        }

        /** Banner encima de la barra de pestañas (alto en px CSS). */
        @JavascriptInterface
        fun adsBanner(show: Boolean, bottomCssPx: Int) {
            activity.runOnUiThread {
                padelpulseapp2.netlify.app.ads.AdsManager.showBanner(activity, show, bottomCssPx)
            }
        }

        @JavascriptInterface
        fun adsInterstitial() {
            activity.runOnUiThread { padelpulseapp2.netlify.app.ads.AdsManager.showInterstitial(activity) }
        }

        @JavascriptInterface
        fun adsPrivacyRequired(): Boolean = padelpulseapp2.netlify.app.ads.AdsManager.privacyOptionsRequired()

        @JavascriptInterface
        fun adsPrivacyForm() {
            activity.runOnUiThread { padelpulseapp2.netlify.app.ads.AdsManager.showPrivacyOptions(activity) }
        }

        /** 7.3.4: la web dice si la cuenta esta en la lista de testers vitalicios. */
        @JavascriptInterface
        fun premiumSetTester(on: Boolean) {
            activity.runOnUiThread { padelpulseapp2.netlify.app.billing.PremiumBilling.setTester(on) }
        }

        /** Para que el reloj se entere ya (p. ej. justo tras pagar). */
        @JavascriptInterface
        fun premiumToWatch() { activity.runOnUiThread { activity.sendPremiumToWatch() } }

        /** Volumen multimedia actual del telefono, en porcentaje (-1 si no se sabe). */
        @JavascriptInterface
        fun deviceVolume(): Int = activity.volumenDelMovil()

        @JavascriptInterface
        fun setLanguage(langCode: String) {
            activity.runOnUiThread {
                runCatching {
                    val locale = if (langCode.contains("-")) {
                        val parts = langCode.split("-")
                        Locale(parts[0], parts[1])
                    } else Locale(langCode)
                    activity.tts?.setLanguage(locale)
                    activity.idiomaVoz = if (langCode.contains("-")) langCode
                                         else locale.language + "-" + locale.language.uppercase()
                }.onFailure { Log.e(TAG, "Idioma TTS no valido", it) }
            }
        }

        // ── Compatibilidad con la v2 (por si queda HTML viejo cacheado) ──

        @JavascriptInterface
        fun syncSnapshot(json: String) = activity.sendToWatch(SyncProtocol.PATH_STATE, json)

        @JavascriptInterface
        fun syncSettings(json: String) = activity.sendToWatch(SyncProtocol.PATH_SETTINGS, json)

        @JavascriptInterface
        fun setBTCode(code: String) {
            savePairing(code, false)
            activity.sendToWatch(
                SyncProtocol.PATH_PAIR,
                JSONObject().put("v", SyncProtocol.VERSION).put("action", "accept").put("code", code).toString()
            )
        }
    }
}
