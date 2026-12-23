package padelpulseapp2.netlify.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Text

/**
 * Reloj sin Premium (7.2.9). No se cobra aqui: el boton abre el pago en el
 * movil, y en cuanto se paga el movil se lo dice al reloj y esta pantalla
 * desaparece sola (7.3.2: el reloj ya no mira su Google Play).
 *
 * Es una lista con su indicador de desplazamiento: con la letra grande no
 * cabe entera, y Play rechaza el texto cortado en los relojes redondos.
 */
@Composable
fun PremiumLockScreen(
    activity: MainActivity, lang: String, accent: Color,
    state: ScalingLazyListState, checking: Boolean,
    onBack: (() -> Unit)? = null
) {
    val es = lang != "en"
    ScalingLazyColumn(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Text(
                "PadelPulse Premium", color = accent, fontSize = 15.sp, fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp)
            )
        }
        if (checking) {
            item {
                Text(
                    if (es) "Comprobando tu suscripción…" else "Checking your subscription…",
                    color = Color(0xFFCFCFCF), fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
            return@ScalingLazyColumn
        }
        item {
            Text(
                if (es) "Gratis juegas a 1 set. Con Premium: 3 y 5 sets, móvil y reloj sincronizados e historial. Se paga en el móvil y vale para los dos."
                else "Free plays 1 set. Premium adds 3 and 5 sets, phone and watch in sync and history. Pay on your phone; it works on both.",
                color = Color(0xFFCFCFCF), fontSize = 13.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
        item {
            Chip(
                onClick = { activity.openPremiumOnPhone() },
                label = { Text(if (es) "Abrir en el móvil" else "Open on phone", fontWeight = FontWeight.Bold) },
                colors = ChipDefaults.chipColors(backgroundColor = accent, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth(0.9f)
            )
        }
        item {
            Chip(
                onClick = { activity.recheckPremium() },
                label = { Text(if (es) "Ya pagué: comprobar" else "I paid: check") },
                colors = ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth(0.9f)
            )
        }
        item {
            Text(
                if (es) "El precio y la prueba gratis se ven en el móvil, en Google Play."
                else "Price and free trial are shown on the phone, in Google Play.",
                color = Color(0xFF8A8A8A), fontSize = 11.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = if (onBack == null) 24.dp else 4.dp)
            )
        }
        if (onBack != null) {
            item {
                Chip(
                    onClick = onBack,
                    label = { Text(if (es) "‹ Volver" else "‹ Back") },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(0.9f).padding(bottom = 24.dp)
                )
            }
        }
    }
}
