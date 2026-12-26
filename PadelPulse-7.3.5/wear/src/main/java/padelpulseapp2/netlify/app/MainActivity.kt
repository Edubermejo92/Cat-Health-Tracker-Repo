package padelpulseapp2.netlify.app

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import androidx.wear.ambient.AmbientLifecycleObserver
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.MessageClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import padelpulseapp2.netlify.app.sync.CloudHistory
import padelpulseapp2.netlify.app.ui.PP
import padelpulseapp2.netlify.app.sync.PhoneLink
import padelpulseapp2.netlify.app.sync.SyncProtocol
import padelpulseapp2.netlify.app.sync.WatchAccount
import padelpulseapp2.netlify.app.voice.VoiceParser
import padelpulseapp2.netlify.app.voice.VoiceReferee
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener, SensorEventListener {

    companion object {
        const val TAG = "PadelPulseWatch"
        const val APP_VERSION = "7.3.5"
        var gameEngine: GameEngine? = null
        var instance: MainActivity? = null
        private const val KEY_HEALTH_DISCLOSURE = "health_disclosure_seen"
    }

    private lateinit var tts: TextToSpeech
    private var ttsReady = false

    /**
     * 7.3.2: la app se abrio para enseñar el error de la vez anterior
     * (CrashScreen). No se arranca nada mas hasta pulsar Continuar.
     */
    private var safeMode = false

    /** Version de protocolo del movil; si no cuadra con la nuestra, hay que avisar. */
    var phoneProtocol by mutableIntStateOf(0)
    var phoneAppVersion by mutableStateOf("")

    var matchTimeSeconds by mutableIntStateOf(0)
    var timerRunning by mutableStateOf(false)
    private var timerJob: Job? = null
    private var helloJob: Job? = null

    private var speechResultCallback: ((String) -> Unit)? = null

    /** Arbitro por voz: canta los puntos y se suman. */
    val voice by lazy { VoiceReferee(this) }

    // ── Volumen de la voz ────────────────────────────────────────────────
    //
    // La voz sale por el volumen multimedia del reloj, asi que el control
    // mueve ese volumen. El parametro de volumen del TTS no vale para esto:
    // solo puede bajar la voz respecto al volumen del sistema, nunca subirla,
    // y en una pista con ruido lo que hace falta es mas fuerte.

    private val audio: AudioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    /** Nivel de 0 a 5. Se lee del sistema, asi que sigue a los botones fisicos. */
    var voiceLevel by mutableIntStateOf(3)

    fun refreshVoiceLevel() {
        runCatching {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            voiceLevel = Math.round(audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 5f / max)
        }
    }

    /**
     * Pone el nivel y lo canta, para oir como queda sin esperar a un punto.
     * No puede llamarse setVoiceLevel: esa firma ya la genera Kotlin para el
     * setter de voiceLevel y la compilacion falla con "Platform declaration
     * clash".
     */
    fun changeVoiceLevel(level: Int) {
        val l = level.coerceIn(0, 5)
        runCatching {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(l * max / 5f), 0)
        }
        voiceLevel = l
        val engine = gameEngine ?: return
        if (l > 0 && engine.voiceEnabled) {
            val v = Translations.vd[engine.lang] ?: Translations.vd["es"]!!
            speak("${v.fifteen}, ${v.zero}.", engine.lang)
        }
    }

    // ── Enlace con el movil ─────────────────────────────────────────────

    // 7.3.2: con la app abierta el mensaje se atiende aqui mismo; antes solo se
    // apuntaba la presencia y el contenido dependia de que el sistema arrancase
    // WearListenerService, cosa que no siempre pasa. Repetidos: acceptSeq.
    private val messageListener = MessageClient.OnMessageReceivedListener { ev ->
        PhoneLink.setConnected(true)
        if (ev.path.startsWith("/padel")) {
            val payload = String(ev.data, Charsets.UTF_8)
            runCatching { PhoneInbox(applicationContext).dispatch(ev.path, payload) }
                .onFailure { android.util.Log.e("PadelPulseWatch", "Error atendiendo ${ev.path}", it) }
        }
    }

    // La capacidad dice si PadelPulse esta en el movil, no si hay enlace: el
    // enlace lo da el sistema (refreshConnection). Antes se mezclaban y el reloj
    // decia "sin movil" aunque el Bluetooth estuviera bien.
    private val capabilityListener = CapabilityClient.OnCapabilityChangedListener { info ->
        PhoneLink.appOnPhone = info.nodes.isNotEmpty() || PhoneLink.lastHeardAt > 0
        PhoneLink.refreshConnection(this)
    }

    /** Modo actual normalizado (SOLO / PHONE / WATCH). Fuente unica: el engine. */
    val syncMode: String
        get() = SyncProtocol.MODE_SYNC

    val isPaired: Boolean
        get() = PhoneLink.paired

    /**
     * [phonePaired] es lo que el movil cree: null si es un movil antiguo que
     * no lo dice. Asi los dos lados se ponen de acuerdo solos, sin pantallas.
     */
    fun onPhoneHello(appVersion: String, proto: Int, phonePaired: Boolean? = null) {
        phoneAppVersion = appVersion
        phoneProtocol = proto
        PhoneLink.setConnected(true)
        when {
            // El movil nos tiene vinculados y nosotros lo habiamos olvidado
            phonePaired == true && !PhoneLink.paired -> {
                PhoneLink.paired = true
                PhoneLink.save(this)
                sendSettingsToPhone()
                pushStateToPhone()
            }
            // El movil ya no nos tiene (reinstalado, o desvinculado alli)
            phonePaired == false && PhoneLink.paired -> {
                PhoneLink.paired = false
                PhoneLink.save(this)
                autoPairIfNeeded()
            }
        }
    }

    /**
     * Pide el vinculo sin codigo si hay movil y aun no estamos vinculados. El
     * movil lo acepta solo -tambien con su app cerrada- mientras tenga activado
     * "Vincular sin codigo", que viene activado de serie.
     */
    fun autoPairIfNeeded() {
        if (PhoneLink.paired || !PhoneLink.connected) return
        PhoneLink.countUnanswered()
        PhoneLink.send(
            this, SyncProtocol.PATH_PAIR,
            SyncProtocol.pairRequest(PhoneLink.nextSeq(), "AUTO", android.os.Build.MODEL ?: "Wear OS")
        )
    }

    fun onPairingConfirmed(code: String) {
        PhoneLink.paired = true
        PhoneLink.pairedCode = code
        PhoneLink.lastError = null
        PhoneLink.save(this)
        gameEngine?.pairingCode = code
        sendSettingsToPhone()
        pushStateToPhone()
    }

    fun onPairingRejected() {
        PhoneLink.paired = false
        PhoneLink.save(this)
        PhoneLink.lastError = "codigo"
    }

    /**
     * El movil nos ha mandado -o retirado- la sesion. Los estados de
     * [WatchAccount] son observables, asi que la pantalla se repinta sola;
     * aqui solo hace falta mover al usuario si se quedo sin cuenta estando
     * ya dentro, o sacarlo de la pantalla de cuenta cuando entra.
     */
    fun onAccountChanged() {
        val engine = gameEngine ?: return
        // La sesion trae tu nombre: la pareja A pasa a ser tuya.
        if (engine.adoptarMiNombre(WatchAccount.name)) engine.saveState()
        if (!WatchAccount.signedIn && !WatchAccount.skipped &&
            engine.currentScreen == "splash" && !engine.hasSavedMatch()) {
            engine.currentScreen = "account"
        }
    }

    fun sendPairRequest(code: String) {
        PhoneLink.pairedCode = code
        gameEngine?.pairingCode = code
        PhoneLink.send(
            this, SyncProtocol.PATH_PAIR,
            SyncProtocol.pairRequest(PhoneLink.nextSeq(), code, android.os.Build.MODEL ?: "Wear OS")
        )
    }

    fun sendHello() {
        val engine = gameEngine ?: return
        PhoneLink.send(
            this, SyncProtocol.PATH_HELLO,
            SyncProtocol.hello(PhoneLink.nextSeq(), APP_VERSION, SyncProtocol.MODE_SYNC, PhoneLink.paired)
        )
    }

    /** Difunde el estado al movil. Siempre que haya movil vinculado. */
    fun pushStateToPhone() {
        val engine = gameEngine ?: return
        // 7.3.2: sincronizar con el movil es gratis para todos (antes, Premium)
        if (PhoneLink.applyingRemote) return
        if (!PhoneLink.paired) return
        PhoneLink.send(
            this, SyncProtocol.PATH_STATE,
            engine.buildState(PhoneLink.nextSeq(), matchTimeSeconds)
        )
    }

    /** La salud siempre va del reloj al movil, en cualquier modo. */
    fun pushHealthToPhone() {
        val engine = gameEngine ?: return
        if (!PhoneLink.paired) return
        PhoneLink.send(
            this, SyncProtocol.PATH_HEALTH,
            SyncProtocol.health(
                PhoneLink.nextSeq(), engine.heartRate, engine.calories,
                engine.distanceKm, totalSteps
            )
        )
    }

    /**
     * "Sincronizar ahora": el reloj se anuncia, manda su marcador y su salud,
     * y pide al movil todo lo suyo (ajustes con el idioma, la cuenta con el
     * historial y su marcador). Sin vincular, intenta vincularse primero.
     */
    fun syncNow() {
        val es = gameEngine?.lang != "en"
        PhoneLink.refreshConnection(this)
        sendHello()
        if (PhoneLink.paired) {
            PhoneLink.send(this, SyncProtocol.PATH_CMD, SyncProtocol.command(PhoneLink.nextSeq(), "sync", null))
            pushStateToPhone()
            pushHealthToPhone()
            toast(I18n.t("Sincronizando con el móvil…", "Syncing with the phone…", (gameEngine?.lang ?: "es")))
        } else {
            autoPairIfNeeded()
            toast(I18n.t("Vinculando con el móvil…", "Linking with the phone…", (gameEngine?.lang ?: "es")))
        }
    }

    /**
     * Iniciar sesion "desde el reloj". En la muñeca no se teclean correo ni
     * contraseña: se abre la pantalla de cuenta en el movil y, al entrar alli,
     * la sesion y el historial llegan solos al reloj. Si el movil no se puede
     * abrir asi (app sin instalar o sin conexion), se le pide por mensaje por si
     * la app ya estuviera abierta.
     */
    fun openLoginOnPhone() {
        val es = gameEngine?.lang != "en"
        val sendCommand = {
            PhoneLink.send(this, SyncProtocol.PATH_CMD, SyncProtocol.command(PhoneLink.nextSeq(), "login", null))
        }
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("padelpulse://login"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val future = runCatching {
            androidx.wear.remote.interactions.RemoteActivityHelper(this).startRemoteActivity(intent)
        }.getOrNull()
        if (future == null) {
            sendCommand()
            toast(I18n.t("Abre PadelPulse en el móvil e inicia sesión", "Open PadelPulse on your phone and sign in", (gameEngine?.lang ?: "es")))
            return
        }
        future.addListener({
            val ok = runCatching { future.get() }.isSuccess
            if (!ok) sendCommand()
            toast(
                if (ok) (I18n.t("Mira el móvil: inicia sesión allí", "Check your phone: sign in there", (gameEngine?.lang ?: "es")))
                else (I18n.t("Abre PadelPulse en el móvil e inicia sesión", "Open PadelPulse on your phone and sign in", (gameEngine?.lang ?: "es")))
            )
        }, androidx.core.content.ContextCompat.getMainExecutor(this))
    }

    /**
     * "Buscar movil": mira el enlace del sistema, si PadelPulse esta en el
     * movil, y le saluda. A los 3 s dice que ha encontrado.
     */
    fun findPhone() {
        PhoneLink.refreshConnection(this)
        sendHello()
        if (PhoneLink.paired) {
            PhoneLink.send(this, SyncProtocol.PATH_CMD, SyncProtocol.command(PhoneLink.nextSeq(), "sync", null))
        } else {
            PhoneLink.send(
                this, SyncProtocol.PATH_PAIR,
                SyncProtocol.pairRequest(PhoneLink.nextSeq(), "AUTO", android.os.Build.MODEL ?: "Wear OS")
            )
        }
        val es = gameEngine?.lang != "en"
        toast(I18n.t("Buscando el móvil…", "Looking for the phone…", (gameEngine?.lang ?: "es")))
        lifecycleScope.launch {
            delay(3000)
            toast(
                when (PhoneLink.link) {
                    PhoneLink.Link.SYNCED -> I18n.f(I18n.t("Sincronizado con {0}", "Synced with the phone", gameEngine?.lang ?: "es"), PhoneLink.phoneName.ifEmpty { "el móvil" })
                    PhoneLink.Link.NO_APP -> I18n.t("El móvil no tiene PadelPulse: instálalo", "PadelPulse is not on the phone: install it", (gameEngine?.lang ?: "es"))
                    PhoneLink.Link.WAITING -> I18n.t("Móvil encontrado. Abre PadelPulse en el móvil", "Phone found. Open PadelPulse on the phone", (gameEngine?.lang ?: "es"))
                    PhoneLink.Link.NO_PHONE -> I18n.t("Sin enlace: revisa el Bluetooth y la app del reloj en el móvil", "No link: check Bluetooth and the watch app on the phone", (gameEngine?.lang ?: "es"))
                }
            )
        }
    }

    /**
     * Sin Premium: abre el pago en el movil (padelpulse://premium). Si no se
     * puede abrir asi, se le pide al movil por mensaje por si ya esta abierto.
     */
    fun openPremiumOnPhone() {
        val es = gameEngine?.lang != "en"
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("padelpulse://premium"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val future = runCatching {
            androidx.wear.remote.interactions.RemoteActivityHelper(this).startRemoteActivity(intent)
        }.getOrNull()
        if (future == null) {
            toast(I18n.t("Abre PadelPulse en el móvil para suscribirte", "Open PadelPulse on your phone to subscribe", (gameEngine?.lang ?: "es")))
            return
        }
        future.addListener({
            val ok = runCatching { future.get() }.isSuccess
            toast(
                if (ok) (I18n.t("Mira el móvil: suscríbete allí", "Check your phone: subscribe there", (gameEngine?.lang ?: "es")))
                else (I18n.t("Abre PadelPulse en el móvil para suscribirte", "Open PadelPulse on your phone to subscribe", (gameEngine?.lang ?: "es")))
            )
        }, androidx.core.content.ContextCompat.getMainExecutor(this))
    }

    /** "Ya pagué": pregunta a Play del reloj y al movil. */
    fun recheckPremium() {
        WatchPremium.refresh()
        sendHello()
        val es = gameEngine?.lang != "en"
        toast(I18n.t("Comprobando la suscripción…", "Checking the subscription…", (gameEngine?.lang ?: "es")))
    }

    /** Abre la ficha de PadelPulse en la Play Store del movil. */
    fun openPlayOnPhone() {
        val es = gameEngine?.lang != "en"
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=$packageName"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val future = runCatching {
            androidx.wear.remote.interactions.RemoteActivityHelper(this).startRemoteActivity(intent)
        }.getOrNull()
        if (future == null) {
            toast(I18n.t("No se pudo abrir la Play Store del móvil", "Couldn't open the phone's Play Store", (gameEngine?.lang ?: "es")))
            return
        }
        future.addListener({
            val ok = runCatching { future.get() }.isSuccess
            toast(
                if (ok) (I18n.t("Mira el móvil: instala PadelPulse", "Check your phone: install PadelPulse", (gameEngine?.lang ?: "es")))
                else (I18n.t("No se pudo abrir la Play Store del móvil", "Couldn't open the phone's Play Store", (gameEngine?.lang ?: "es")))
            )
        }, androidx.core.content.ContextCompat.getMainExecutor(this))
    }

    fun toast(text: String) {
        runOnUiThread { runCatching { android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_LONG).show() } }
    }

    /** Pide al movil que abra su hoja de compartir con la invitacion. */
    fun sendInviteToPhone(): Boolean {
        if (!PhoneLink.paired) return false
        PhoneLink.send(this, SyncProtocol.PATH_CMD, SyncProtocol.command(PhoneLink.nextSeq(), "invite", null))
        return true
    }

    fun sendSettingsToPhone() {
        val engine = gameEngine ?: return
        if (!PhoneLink.paired) return
        PhoneLink.send(
            this, SyncProtocol.PATH_SETTINGS,
            SyncProtocol.settings(
                PhoneLink.nextSeq(), engine.lang, engine.theme,
                ThemeUtils.getHexColor(engine.theme), engine.goldenPoint,
                engine.superTb, engine.bestOf, engine.nameA, engine.nameB, SyncProtocol.MODE_SYNC,
                listOf(engine.playerA1, engine.playerA2, engine.playerB1, engine.playerB2)
            )
        )
    }

    /**
     * Punto unico tras cualquier accion local sobre el marcador: sube la
     * revision y manda el estado entero.
     *
     * Se manda el estado completo y no la accion suelta a proposito: si un
     * mensaje se pierde -y por Bluetooth se pierden-, el siguiente estado
     * vuelve a poner a los dos de acuerdo. Con acciones sueltas, un punto
     * perdido dejaria los marcadores descuadrados hasta el final del partido.
     */
    fun onLocalScoreAction(action: String, team: String? = null) {
        gameEngine?.bumpRev()
        pushStateToPhone()
        refreshOngoingActivity()
    }

    fun setMatchClock(seconds: Int) {
        if (seconds >= 0) matchTimeSeconds = seconds
    }

    // ── Voz ──────────────────────────────────────────────────────────────

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.getOrNull(0)?.let { speechResultCallback?.invoke(it) }
        }
    }

    fun startSpeechToText(callback: (String) -> Unit) {
        speechResultCallback = callback
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }
        try {
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Dictado no disponible", e)
        }
    }

    // ── Cronometro ───────────────────────────────────────────────────────

    fun startTimer() {
        timerRunning = true
        // Publica la actividad en curso: partido en marcha visible desde la
        // esfera del reloj y recientes, con un toque para volver al marcador.
        MatchOngoingService.start(this)
        // Y le dice al reloj que ya hay un entreno: sin esto, la deteccion
        // automatica de la app de salud salta encima del marcador.
        WorkoutGuard.start(this)
        if (timerJob?.isActive == true) return
        timerJob = lifecycleScope.launch {
            while (true) {
                delay(1000)
                if (timerRunning) {
                    matchTimeSeconds++
                    // El engine necesita el cronometro para guardarlo al terminar
                    gameEngine?.clockSeconds = matchTimeSeconds
                    // Empuja salud al movil entre puntos, sin esperar a que pase nada
                    if (matchTimeSeconds % 10 == 0) pushHealthToPhone()
                    if (matchTimeSeconds % 30 == 0) sendHello()
                }
            }
        }
    }

    fun stopTimer() { timerRunning = false }

    /**
     * Salir de verdad. El partido queda guardado -al volver se ofrece
     * continuarlo-, pero se quita de la esfera, se cierra el entreno propio y
     * la app desaparece tambien de recientes.
     */
    // ── Arbitro por voz ──────────────────────────────────────────────────

    /** Solo escucha uno: al encender la voz aqui, el movil apaga la suya. */
    fun claimVoice() {
        if (!PhoneLink.paired) return
        PhoneLink.send(this, SyncProtocol.PATH_CMD, SyncProtocol.command(PhoneLink.nextSeq(), "voice_owner", null))
    }

    private val voiceOnceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.let { voice.handle(it) }
        }
    }

    /** Reloj sin reconocimiento continuo: una frase con el dictado del sistema. */
    fun listenOnce() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, voice.voiceLang())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        runCatching { voiceOnceLauncher.launch(intent) }.onFailure { Log.e(TAG, "Dictado no disponible", it) }
    }

    /**
     * Aplica lo que se ha cantado. Hace lo mismo que el boton equivalente del
     * marcador, asi que el movil se entera por el estado como siempre.
     */
    fun applyVoice(a: VoiceParser.Action) {
        val e = gameEngine ?: return
        val srv = e.serving
        val rcv = if (srv == "A") "B" else "A"
        val team = when (a.team) { "SRV" -> srv; "RCV" -> rcv; else -> a.team }
        val v = Translations.vd[e.lang] ?: Translations.vd["es"]!!
        fun ask() { speak(Translations.ask[e.lang] ?: Translations.ask.getValue("en"), e.lang) }
        when (a.type) {
            "point" -> if (team == null) ask() else { e.addPoint(team); onLocalScoreAction("point", team) }
            "adv" -> if (team == null) ask() else { e.giveAdvantage(team); onLocalScoreAction("point", team) }
            "game" -> if (team == null) ask() else { e.forceGame(team); onLocalScoreAction("game", team) }
            "set" -> if (team == null) ask() else { e.forceSet(team); onLocalScoreAction("set", team) }
            "score" -> { e.setPoints(a.a, a.b); onLocalScoreAction("score") }
            "undo" -> {
                e.undo(); onLocalScoreAction("undo")
                speak((Translations.ui[e.lang] ?: Translations.ui.getValue("es")).undo + ".", e.lang)
            }
            "fault" -> { e.handleFault(e.serving); onLocalScoreAction("fault", e.serving) }
            "doubleFault" -> {
                // La segunda falta de la misma jugada es la doble
                e.faultCount = 1
                e.handleFault(e.serving); onLocalScoreAction("fault", e.serving)
            }
            "serve" -> {
                val quien = team ?: rcv
                e.serving = quien; e.faultCount = 0
                e.askServe = false
                e.speakServe(quien); onLocalScoreAction("serve", quien)
            }
            "newMatch" -> startNewMatch()
            "query" -> e.speakScore()
        }
    }

    fun exitApp() {
        gameEngine?.clockSeconds = matchTimeSeconds
        gameEngine?.saveState()
        timerRunning = false
        MatchOngoingService.stop(this)
        WorkoutGuard.stop(this)
        voice.stop()
        // El tile deja de ensenar el pulso en vivo
        ScoreTileService.refresh(this)
        finishAndRemoveTask()
    }

    fun resetTimer() {
        matchTimeSeconds = 0
        timerRunning = false
        MatchOngoingService.stop(this)
        WorkoutGuard.stop(this)
    }

    /**
     * Nuevo partido, venga de donde venga (menu, Controles, fin de partido,
     * Continuar/Nueva, voz). Un solo sitio para que todos hagan lo mismo:
     *
     * 1. Si el que habia se llego a jugar, se guarda en el historial con su
     *    resultado, la fecha y las parejas. Un partido terminado ya se guardo
     *    al acabar y no se repite.
     * 2. Marcador a cero y cronometro a cero, SIN parar la actividad en curso
     *    ni el entreno: pararlos y arrancarlos seguidos cerraba la app (el
     *    servicio se detenia con la orden de arrancar aun pendiente).
     * 3. El movil se entera como de cualquier cambio.
     */
    fun startNewMatch() {
        val e = gameEngine ?: return
        if (matchTimeSeconds > 0) e.clockSeconds = matchTimeSeconds
        if (e.hasSavedMatch()) e.saveMatchToHistory()
        e.resetMatch()
        // Lo primero del partido nuevo: quien saca (pantalla en el marcador)
        e.askServe = true
        matchTimeSeconds = 0
        e.clockSeconds = 0
        startTimer()
        onLocalScoreAction("reset")
    }

    /**
     * Refresca el marcador que se ve en la actividad en curso. El cronometro
     * corre solo, asi que esto solo hace falta cuando cambia el tanteo.
     */
    fun refreshOngoingActivity() {
        // El tile del marcador tambien: lo pinta el sistema y no se entera solo
        ScoreTileService.refresh(this)
        val engine = gameEngine
        if (engine != null && engine.over) {
            // Partido acabado: ya no hay nada "en curso" que mostrar
            MatchOngoingService.stop(this)
            WorkoutGuard.stop(this)
            return
        }
        if (timerRunning) MatchOngoingService.start(this)
    }

    fun getTimerDisplay(): String {
        val h = matchTimeSeconds / 3600
        val m = (matchTimeSeconds % 3600) / 60
        val s = matchTimeSeconds % 60
        return if (h > 0) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    // ── Sensores ─────────────────────────────────────────────────────────

    private var isHrRegistered = false
    private var isStepRegistered = false
    private var initialStepCount = -1f
    var totalSteps by mutableIntStateOf(0)
        private set

    fun registerHeartRateSensor() {
        if (isHrRegistered) return
        if (!WorkoutGuard.hasHeartRatePermission(this)) return
        val sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE)?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            isHrRegistered = true
        }
    }

    fun registerStepSensor() {
        if (isStepRegistered) return
        // Android 10+: el podometro no entrega eventos sin ACTIVITY_RECOGNITION
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q &&
            checkSelfPermission(android.Manifest.permission.ACTIVITY_RECOGNITION) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) return
        val sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            isStepRegistered = true
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val engine = gameEngine ?: return
        if (event == null) return
        when (event.sensor.type) {
            Sensor.TYPE_HEART_RATE -> {
                val hr = event.values.getOrNull(0)?.toInt() ?: 0
                if (hr > 0) {
                    engine.heartRate = hr
                    // Media y maximo solo del partido en juego
                    if (timerRunning && !engine.over) engine.recordHeartRate(hr)
                }
            }
            Sensor.TYPE_STEP_COUNTER -> {
                val steps = event.values.getOrNull(0) ?: 0f
                if (initialStepCount < 0) initialStepCount = steps
                val activeSteps = steps - initialStepCount
                totalSteps = activeSteps.toInt()
                engine.calories = (activeSteps * 0.045f).toInt()
                engine.distanceKm = activeSteps * 0.00075
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == VoiceReferee.MIC_REQUEST) {
            if (grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) voice.start()
            return
        }
        if (requestCode != 101) return
        permissions.forEachIndexed { i, perm ->
            if (grantResults.getOrNull(i) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                when (perm) {
                    android.Manifest.permission.BODY_SENSORS -> registerHeartRateSensor()
                    android.Manifest.permission.ACTIVITY_RECOGNITION -> registerStepSensor()
                }
            }
        }
    }

    // ── Aviso del pulso ──────────────────────────────────────────────────

    /** Se ve la explicacion del pulso antes de pedir el permiso. */
    var showHealthDisclosure by mutableStateOf(false)

    /**
     * El pulso solo existe hasta Wear OS 5 (BODY_SENSORS). En Wear OS 6 haria
     * falta el permiso de Salud conectada READ_HEART_RATE, que Play no admite
     * para un marcador; ahi la app funciona sin pulso y no pregunta nada.
     */
    val heartRateAvailable: Boolean
        get() = android.os.Build.VERSION.SDK_INT <= 35

    /** Desde Ajustes: explica el pulso y, si acepta, pide el permiso. */
    fun askHeartRate() {
        if (heartRateAvailable && !WorkoutGuard.hasHeartRatePermission(this)) showHealthDisclosure = true
    }

    private fun heartRatePermission(): String = android.Manifest.permission.BODY_SENSORS

    fun answerHealthDisclosure(accept: Boolean) {
        getSharedPreferences("padel_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_HEALTH_DISCLOSURE, true).apply()
        showHealthDisclosure = false
        if (accept && heartRateAvailable && !WorkoutGuard.hasHeartRatePermission(this)) {
            requestPermissions(arrayOf(heartRatePermission()), 101)
        }
    }

    // ── Modo ambiente ────────────────────────────────────────────────────
    //
    // Con la muñeca bajada (o la mano tapando la esfera) el reloj pasa a
    // ambiente. Sin esto la app desaparecia y volvia la esfera; ahora el
    // marcador sigue a la vista en una version de bajo consumo: sin rellenos,
    // en gris y moviendose un poco cada minuto para no marcar la pantalla.

    /** True mientras el reloj esta en ambiente. Lo lee PadelApp. */
    var ambient by mutableStateOf(false)
        private set

    /** La pantalla pide no dejar pixeles fijos (OLED): hay que mover el contenido. */
    var ambientBurnIn by mutableStateOf(false)
        private set

    /** Sube una vez por minuto en ambiente: mueve el contenido y refresca. */
    var ambientTick by mutableIntStateOf(0)
        private set

    private val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
            ambientBurnIn = ambientDetails.burnInProtectionRequired
            ambient = true
        }

        override fun onUpdateAmbient() {
            ambientTick++
        }

        override fun onExitAmbient() {
            ambient = false
        }
    }

    private val ambientObserver = AmbientLifecycleObserver(this, ambientCallback)

    // ── Ciclo de vida ────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 7.3.2: si la app se cae, el error se apunta; y si la vez anterior se
        // cayo, se enseña antes de arrancar nada (sin depender de nada mas)
        CrashLog.install(this)
        val fallo = CrashLog.pending(this)
        if (fallo != null) {
            safeMode = true
            setContent {
                CrashScreen(fallo) {
                    CrashLog.clear(this)
                    recreate()
                }
            }
            return
        }
        instance = this
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        lifecycle.addObserver(ambientObserver)

        tts = TextToSpeech(this, this)

        val engine = GameEngine(this)
        gameEngine = engine
        // Los colores de la app siguen al tema del marcador, igual que en el movil
        PP.themeSource = { engine.theme }
        engine.onSpeak = { text -> speak(text, engine.lang) }

        // La app arranca por la cuenta: o llega la sesion del movil, o el
        // usuario elige jugar sin ella. Solo se pregunta una vez.
        WatchAccount.load(this)
        // 7.2.9: Premium (lo paga el movil; el reloj tambien lo mira en su Play)
        WatchPremium.init(this)
        CloudHistory.load(this)
        InviteLink.load(this)
        WorkoutGuard.load(this)
        WorkoutGuard.cleanUpIfOrphan(this, timerRunning)
        // La pareja A eres tu, igual que en el movil.
        if (engine.adoptarMiNombre(WatchAccount.name)) engine.saveState()
        if (!WatchAccount.signedIn && !WatchAccount.skipped) {
            engine.currentScreen = "account"
        }

        updateBrightness(engine.brightness)
        PhoneLink.load(this)
        engine.pairingCode = PhoneLink.pairedCode.ifEmpty { engine.pairingCode }
        PhoneLink.announce(this)

        val neededPerms = mutableListOf<String>()
        // El pulso ya no se pregunta al arrancar: es una pantalla menos antes
        // del marcador. Se activa desde Ajustes > Pulso, que enseña primero la
        // explicacion (requisito de la politica de salud de Play) y despues
        // pide el permiso.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q &&
            checkSelfPermission(android.Manifest.permission.ACTIVITY_RECOGNITION) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            neededPerms.add(android.Manifest.permission.ACTIVITY_RECOGNITION)
        }
        // Sin este permiso (Android 13+) no se puede publicar la actividad en
        // curso, que es requisito de Play para las apps de Wear OS.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            neededPerms.add(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        if (neededPerms.isNotEmpty()) requestPermissions(neededPerms.toTypedArray(), 101)

        registerHeartRateSensor()
        registerStepSensor()

        setContent { PadelApp(engine = engine, activity = this) }
    }

    override fun onResume() {
        super.onResume()
        if (safeMode) return
        WatchPremium.refresh()
        refreshVoiceLevel()
        registerHeartRateSensor()
        registerStepSensor()
        PhoneLink.addListeners(this, messageListener, capabilityListener)
        PhoneLink.refreshConnection(this)
        sendHello()
        helloJob?.cancel()
        helloJob = lifecycleScope.launch {
            // Un primer intento enseguida -refreshConnection va en otro hilo y
            // tarda un poco en saber si hay movil- y despues uno cada 30 s
            // mientras siga sin vincular.
            delay(2_000)
            autoPairIfNeeded()
            while (true) {
                delay(30_000)
                PhoneLink.refreshConnection(this@MainActivity)
                sendHello()
                autoPairIfNeeded()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (safeMode) return
        // Con la app fuera de pantalla no se escucha: gasta y no se ve que oye
        voice.stop()
    }

    override fun onPause() {
        super.onPause()
        if (safeMode) return
        PhoneLink.removeListeners(this, messageListener, capabilityListener)
        helloJob?.cancel()
    }

    fun updateBrightness(value: Float) {
        val lp = window.attributes
        lp.screenBrightness = value / 255f
        window.attributes = lp
    }

    /** Calla ya: al silenciar la voz desde el marcador. */
    fun stopSpeaking() {
        if (ttsReady) runCatching { tts.stop() }
        voice.onAppDoneSpeaking()
    }

    fun speak(text: String, currentLang: String = "es") {
        if (!ttsReady) return
        val voiceLang = Translations.langs.find { it.id == currentLang }?.voiceLang ?: "es-ES"
        // El motor de voz del reloj puede haberse caido o no tener ese idioma:
        // cantar el punto es un extra y no puede cerrar el marcador.
        runCatching {
            tts.language = Locale.forLanguageTag(voiceLang)
            // Que el arbitro por voz no se oiga a si mismo cantar el punto
            voice.onAppSpeaks(text)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "padel_voice")
        }.onFailure { Log.w(TAG, "No se pudo cantar el punto", it) }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts.language = Locale("es", "ES")
            tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { runOnUiThread { voice.onAppDoneSpeaking() } }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { runOnUiThread { voice.onAppDoneSpeaking() } }
            })
        } else {
            Log.e(TAG, "TTS no disponible")
        }
    }

    override fun onDestroy() {
        runCatching { tts.stop(); tts.shutdown() }
        timerJob?.cancel()
        helloJob?.cancel()
        (getSystemService(Context.SENSOR_SERVICE) as SensorManager).unregisterListener(this)
        gameEngine = null
        instance = null
        super.onDestroy()
    }
}
