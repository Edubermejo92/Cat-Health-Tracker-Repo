package padelpulseapp2.netlify.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.Text
import org.json.JSONObject
import padelpulseapp2.netlify.app.sync.CloudHistory
import padelpulseapp2.netlify.app.ui.PP
import padelpulseapp2.netlify.app.ui.PPCard
import padelpulseapp2.netlify.app.ui.PPLabel

/*
 * Historial por jugador registrado (7.2.9).
 *
 * Los jugadores son los de la agenda de la cuenta y el balance lo calcula el
 * movil sobre TODO el historial (aqui solo viajan los ultimos 30 partidos).
 * Llegan con /padel/history, igual que el resto del historial, y se guardan en
 * el reloj: se pueden consultar sin el movil cerca.
 */

/** Lista de jugadores registrados con su balance. */
@Composable
fun PlayersHistoryScreen(
    engine: GameEngine,
    listState: ScalingLazyListState,
    onPlayer: (String) -> Unit,
    onBack: () -> Unit
) {
    val accent = ThemeUtils.getColor(engine.theme)
    val es = engine.lang == "es"
    val jugadores = CloudHistory.players()
    ScalingLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(PP.Bg).rotaryScroll(listState),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = roundSafePadding()
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PPLabel(I18n.t("JUGADORES", "PLAYERS", engine.lang), color = accent, size = PP.Label)
                PPLabel(I18n.t("DE TU AGENDA", "FROM YOUR CONTACTS", engine.lang), color = PP.TextMuted, size = PP.Micro)
            }
        }
        if (jugadores.isEmpty()) {
            item {
                Text(
                    I18n.t("Pon los jugadores al empezar un partido en el móvil y aparecerán aquí.", "Add the players when you start a match on the phone and they show up here.", engine.lang),
                    color = PP.TextDim, fontSize = PP.Micro, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp)
                )
            }
        } else {
            items(jugadores) { pl -> PlayerRow(pl, accent, es) { onPlayer(pl.optString("name")) } }
        }
        item { BackChip(engine, accent, onBack) }
    }
}

@Composable
private fun PlayerRow(pl: JSONObject, accent: Color, es: Boolean, onClick: () -> Unit) {
    val pct = pl.optInt("winPct", 0)
    PPCard(
        modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp).clickable(onClick = onClick),
        accent = if (pct >= 50) accent else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    pl.optString("name").uppercase(), color = PP.TextBright, fontSize = PP.Label,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${pl.optInt("played")} ${tr("partidos", "matches")} · " +
                        "${pl.optInt("won")}${tr("V", "W")}-${pl.optInt("lost")}${tr("D", "L")}",
                    color = PP.TextMuted, fontSize = PP.Micro, maxLines = 1
                )
            }
            Text(
                "$pct%", color = if (pct >= 50) accent else PP.TextDim,
                fontSize = PP.Title, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false
            )
        }
    }
}

/** Ficha de un jugador: balance, racha, forma, pareja y rival, y sus partidos. */
@Composable
fun PlayerDetailScreen(
    engine: GameEngine,
    name: String,
    listState: ScalingLazyListState,
    onBack: () -> Unit
) {
    val accent = ThemeUtils.getColor(engine.theme)
    val es = engine.lang == "es"
    val pl = CloudHistory.players().firstOrNull { it.optString("name").equals(name, ignoreCase = true) }
    val partidos = CloudHistory.matchesOf(name).sortedByDescending { it.optLong("date", 0L) }
    ScalingLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(PP.Bg).rotaryScroll(listState),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = roundSafePadding()
    ) {
        item {
            PPLabel(name.uppercase(), color = accent, size = PP.Label)
        }
        if (pl != null) {
            item {
                PPCard(modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Stat(pl.optInt("played").toString(), I18n.t("JUGADOS", "PLAYED", engine.lang), PP.TextBright)
                        Stat(pl.optInt("won").toString(), I18n.t("GANADOS", "WON", engine.lang), accent)
                        Stat("${pl.optInt("winPct")}%", I18n.t("RATIO", "WIN %", engine.lang), accent)
                    }
                }
            }
            val forma = pl.optString("recent")
            if (forma.isNotEmpty()) {
                item {
                    // Ultimos partidos, del mas reciente al mas antiguo
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                        forma.forEach { r ->
                            val w = r == 'W'
                            Text(
                                if (w) (I18n.t("V", "W", engine.lang)) else (I18n.t("D", "L", engine.lang)),
                                color = if (w) Color.Black else PP.TextBright,
                                fontSize = PP.Micro, fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .background(if (w) accent else PP.Danger.copy(alpha = 0.55f), PP.CardShape)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            val racha = pl.optInt("streak")
            val extra = listOfNotNull(
                if (racha > 1) (if (pl.optString("streakType") == "W")
                    I18n.f(I18n.t("🔥 {0} seguidos ganados", "🔥 {0} wins in a row", engine.lang), racha)
                else I18n.f(I18n.t("❄ {0} seguidos perdidos", "❄ {0} losses in a row", engine.lang), racha)) else null,
                pl.optString("partner").takeIf { it.isNotEmpty() }?.let { (I18n.t("Pareja: ", "Partner: ", engine.lang)) + it },
                pl.optString("rival").takeIf { it.isNotEmpty() }?.let { (I18n.t("Rival: ", "Rival: ", engine.lang)) + it }
            )
            items(extra) { t ->
                Text(
                    t, color = PP.TextDim, fontSize = PP.Micro, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }
        item {
            PPLabel(
                I18n.t("SUS PARTIDOS", "THEIR MATCHES", engine.lang), color = accent, size = PP.Micro,
                modifier = Modifier.padding(top = 6.dp, bottom = 1.dp)
            )
        }
        if (partidos.isEmpty()) {
            item {
                PPLabel(I18n.t("NINGUNO ENTRE LOS ÚLTIMOS 30", "NONE IN THE LAST 30", engine.lang), color = PP.TextMuted, size = PP.Micro)
            }
        } else {
            items(partidos) { m -> PlayerMatchRow(m, name, accent, es) }
        }
        item { BackChip(engine, accent, onBack) }
    }
}

@Composable
private fun Stat(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = PP.Label, fontWeight = FontWeight.Black)
        PPLabel(label, size = PP.Micro)
    }
}

/** Un partido visto desde el jugador: gano si gano SU lado. */
@Composable
private fun PlayerMatchRow(m: JSONObject, name: String, accent: Color, es: Boolean) {
    val lado = CloudHistory.sideOf(m, name) ?: "A"
    val gano = m.optString("winner", "") == lado
    val suyo = if (lado == "A") m.optInt("scoreA", 0) else m.optInt("scoreB", 0)
    val otro = if (lado == "A") m.optInt("scoreB", 0) else m.optInt("scoreA", 0)
    val rival = if (lado == "A") m.optString("teamB", "") else m.optString("teamA", "")
    val t = m.optLong("date", 0L)
    val fecha = if (t > 0L) java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault())
        .format(java.util.Date(t)).replace(".", "") else ""
    PPCard(
        modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp),
        accent = if (gano) accent else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    (tr("vs ", "vs ")) + rival.uppercase(), color = PP.TextDim, fontSize = PP.Micro,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(fecha, color = PP.TextMuted, fontSize = PP.Micro)
            }
            Text(
                "$suyo–$otro", color = if (gano) accent else PP.TextDim,
                fontSize = PP.Title, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false
            )
        }
    }
}
