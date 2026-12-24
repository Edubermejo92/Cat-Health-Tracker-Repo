package padelpulseapp2.netlify.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Locale

/**
 * Registro del ultimo cierre por error (7.3.2).
 *
 * La 7290 se cerraba al abrirla y no habia forma de saber por que sin cables
 * ni Android Studio. Ahora, si la app se cae, el error se guarda en el reloj y
 * la siguiente vez que se abre sale en pantalla (CrashScreen): basta una foto.
 * El error sigue llegando tambien a Google Play (Android vitals): aqui solo se
 * apunta y se le pasa al gestor de siempre.
 */
object CrashLog {
    private const val PREFS = "pp_crash"
    /** Mas antiguo que esto ya no se enseña. */
    private const val MAX_AGE_MS = 3L * 24 * 60 * 60 * 1000

    fun install(context: Context) {
        val app = context.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        if (prev is Recorder) return
        Thread.setDefaultUncaughtExceptionHandler(Recorder(app, prev))
    }

    private class Recorder(
        val app: Context,
        val prev: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(t: Thread, e: Throwable) {
            runCatching {
                val sw = StringWriter()
                e.printStackTrace(PrintWriter(sw))
                val text = "PadelPulse ${MainActivity.APP_VERSION} · hilo ${t.name}\n" + sw.toString()
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString("trace", text.take(6000))
                    .putLong("at", System.currentTimeMillis())
                    // commit y no apply: el proceso muere justo despues
                    .commit()
            }
            prev?.uncaughtException(t, e)
        }
    }

    /** El ultimo error, si es reciente; null si no hay. */
    fun pending(context: Context): String? = runCatching {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val at = p.getLong("at", 0L)
        if (System.currentTimeMillis() - at > MAX_AGE_MS) null else p.getString("trace", null)
    }.getOrNull()

    fun clear(context: Context) {
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    /** Lo util primero: la excepcion, sus causas y las lineas de la app. */
    fun resumen(trace: String): String {
        val lines = trace.lines()
        val keep = lines.filterIndexed { i, l ->
            i < 3 || l.startsWith("Caused by") || "padelpulseapp2" in l
        }.take(30)
        return keep.joinToString("\n")
    }
}

/** Pantalla que sale al abrir la app si la vez anterior se cerro por un error. */
@Composable
fun CrashScreen(trace: String, onContinue: () -> Unit) {
    val es = Locale.getDefault().language == "es"
    val state = rememberScalingLazyListState()
    Scaffold(
        positionIndicator = { PositionIndicator(scalingLazyListState = state) }
    ) {
        ScalingLazyColumn(
            state = state,
            modifier = Modifier.fillMaxSize().background(Color.Black).rotaryScroll(state),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Text(
                    if (es) "PadelPulse se cerró" else "PadelPulse closed",
                    color = Color(0xFF00FD87), fontSize = 15.sp, fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 20.dp)
                )
            }
            item {
                Text(
                    if (es) "La última vez hubo un error. Haz una foto de esta pantalla para soporte y pulsa Continuar."
                    else "There was an error last time. Take a photo of this screen for support and tap Continue.",
                    color = Color(0xFFCFCFCF), fontSize = 12.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
            item {
                Chip(
                    onClick = onContinue,
                    label = { Text(if (es) "Continuar" else "Continue", fontWeight = FontWeight.Bold) },
                    colors = ChipDefaults.chipColors(backgroundColor = Color(0xFF00FD87), contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth(0.9f)
                )
            }
            item {
                Text(
                    CrashLog.resumen(trace),
                    color = Color(0xFFBDBDBD), fontSize = 9.sp, fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 36.dp)
                )
            }
        }
    }
}
