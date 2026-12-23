package padelpulseapp2.netlify.app

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Vibraciones por evento (7.2.8).
 *
 * No se engancha a cada boton: compara el marcador antes y despues de cada
 * cambio (PadelApp lo observa con snapshotFlow). Asi vibra igual si el punto
 * se marca con el dedo, la corona, la voz o llega del movil, y cada cosa con
 * su patron: con la muñeca bajada se sabe que ha pasado sin mirar.
 *
 * - Punto: un toque corto.
 * - Punto que llega del movil: un toque suave.
 * - Juego: dos toques. Set: tres. Fin del partido: patron largo.
 * - Cambio de saque a mano (o de jugador): un toque largo.
 * - Deshacer, restar y corregir: nada (ya vibra el boton).
 */
object ScoreHaptics {

    enum class Event { POINT, REMOTE, GAME, SET, MATCH, SERVE }

    /** Hasta cuando se considera que el cambio viene del movil. */
    @Volatile var remoteUntil = 0L

    /** Hasta cuando un cambio es deshacer o corregir y no debe vibrar. */
    @Volatile var quietUntil = 0L

    fun markRemote() { remoteUntil = SystemClock.elapsedRealtime() + 1500 }
    fun markQuiet() { quietUntil = SystemClock.elapsedRealtime() + 800 }

    data class Sig(
        val pts: Int, val deuce: Boolean, val adv: String?,
        val games: Int, val sets: Int, val over: Boolean, val serveKey: String
    )

    fun sig(e: GameEngine) = Sig(
        pts = e.ptsA + e.ptsB + e.tbPtsA + e.tbPtsB,
        deuce = e.isDeuce, adv = e.adv,
        games = e.gamesA + e.gamesB, sets = e.setsA + e.setsB,
        over = e.over, serveKey = e.serving + e.serverIndex()
    )

    /** Que ha pasado entre [o] y [n]; null si no hay que vibrar. */
    fun detect(o: Sig?, n: Sig, remote: Boolean, quiet: Boolean): Event? {
        if (o == null || o == n) return null
        if (n.over && !o.over) return Event.MATCH
        if (n.sets < o.sets || n.games < o.games && n.sets == o.sets) return null
        if (n.sets > o.sets) return Event.SET
        if (n.games > o.games) return Event.GAME
        if (quiet) return null
        if (n.pts > o.pts) return if (remote) Event.REMOTE else Event.POINT
        // En iguales los puntos no cambian: cambia la ventaja
        if (n.pts == o.pts && n.deuce && (n.adv != o.adv || n.deuce != o.deuce))
            return if (remote) Event.REMOTE else Event.POINT
        if (n.pts == o.pts && n.serveKey != o.serveKey && !remote) return Event.SERVE
        return null
    }

    fun check(context: Context, o: Sig?, n: Sig, enabled: Boolean) {
        val now = SystemClock.elapsedRealtime()
        val ev = detect(o, n, now < remoteUntil, now < quietUntil) ?: return
        if (enabled) play(context, ev)
    }

    fun play(context: Context, ev: Event) {
        // Tiempos: espera, vibra, pausa, vibra... (createWaveform)
        val (timings, amp) = when (ev) {
            Event.POINT -> longArrayOf(0, 40) to -1
            Event.REMOTE -> longArrayOf(0, 30) to 100
            Event.GAME -> longArrayOf(0, 60, 90, 60) to -1
            Event.SET -> longArrayOf(0, 70, 80, 70, 80, 70) to -1
            Event.MATCH -> longArrayOf(0, 380, 120, 140, 120, 380) to -1
            Event.SERVE -> longArrayOf(0, 250) to -1
        }
        runCatching {
            val v: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!v.hasVibrator()) return
            val a = if (amp in 1..255 && v.hasAmplitudeControl()) amp else VibrationEffect.DEFAULT_AMPLITUDE
            val amps = IntArray(timings.size) { if (it % 2 == 1) a else 0 }
            v.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
        }
    }
}
