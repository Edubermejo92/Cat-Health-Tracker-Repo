package padelpulseapp2.netlify.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.material.InlineSlider
import androidx.wear.compose.material.Text
import padelpulseapp2.netlify.app.sync.PhoneLink
import padelpulseapp2.netlify.app.sync.WatchAccount
import padelpulseapp2.netlify.app.ui.PP
import padelpulseapp2.netlify.app.ui.PPCard
import padelpulseapp2.netlify.app.ui.PPChip
import padelpulseapp2.netlify.app.ui.PPLabel

/*
 * Paginas 3 y 4 del marcador: Ajustes y Sincronizacion.
 *
 * Antes habia dos sitios de ajustes (Controles, en el marcador, y una pantalla
 * de Ajustes aparte) con cosas repetidas. Ahora hay uno solo, ordenado por lo
 * que se busca: partido, equipos, color, sets, juegos, voz e idioma. Todo lo
 * del movil (enlace, cuenta, historial) va en Sincronizacion.
 */

/** Rotulo de cada grupo de Ajustes. */
@Composable
private fun SectionHeader(text: String, accent: Color) {
    PPLabel(text, color = accent, size = PP.Micro, modifier = Modifier.padding(top = 8.dp, bottom = 1.dp))
}

/** Fila de ajuste: titulo y, debajo, su valor actual. Crece con la letra. */
@Composable
private fun SettingRow(
    label: String,
    value: String?,
    accent: Color,
    danger: Boolean = false,
    icon: String? = null,
    onClick: () -> Unit
) {
    PPChip(
        label, onClick = onClick,
        modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp),
        background = if (danger) Color(0xFF2A1212) else PP.Surface,
        content = if (danger) PP.Danger else PP.TextBright,
        secondary = value, secondaryColor = if (danger) PP.Danger.copy(alpha = 0.8f) else accent,
        secondarySize = 12.sp, fontSize = 14.sp, icon = icon
    )
}

@Composable
fun SettingsPage(
    engine: GameEngine,
    activity: MainActivity,
    accent: Color,
    listState: ScalingLazyListState,
    onNewMatch: () -> Unit,
    onEditName: (String) -> Unit,
    onPicker: (String) -> Unit,
    onLanguage: () -> Unit,
    onInvite: () -> Unit
) {
    val ui = Translations.ui[engine.lang] ?: Translations.ui["es"]!!
    val es = engine.lang == "es"
    fun sinNombre(v: String) = v.ifBlank { I18n.t("Sin nombre", "No name", engine.lang) }
    fun saveSettings() {
        engine.saveState()
        activity.sendSettingsToPhone()
    }

    ScalingLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(PP.Bg).rotaryScroll(listState),
        horizontalAlignment = Alignment.CenterHorizontally,
        // un poco mas abajo: la ultima fila tiene que poder subir por encima
        // de los puntos del pager
        contentPadding = roundSafePadding(extraVertical = 10.dp)
    ) {
        item { PPLabel(ui.settings, color = accent, size = PP.Label) }

        // ── Partido ──
        item { SectionHeader(I18n.t("PARTIDO", "MATCH", engine.lang), accent) }
        item {
            SettingRow(
                ui.newMatch, I18n.t("Guarda este y empieza otro", "Saves this one and starts another", engine.lang),
                accent, danger = true, icon = "↺"
            ) { onNewMatch() }
        }
        item {
            SettingRow(ui.undo, I18n.t("Último punto", "Last point", engine.lang), accent, icon = "↩") {
                engine.undo()
                activity.onLocalScoreAction("undo")
            }
        }

        // ── Nombre de equipos ──
        item { SectionHeader(I18n.t("NOMBRE DE EQUIPOS", "TEAM NAMES", engine.lang), accent) }
        for (t in listOf("A", "B")) {
            item { SettingRow(if (t == "A") ui.teamA else ui.teamB, engine.getName(t), accent) { onEditName(t) } }
            for (n in 1..2) {
                item {
                    SettingRow(
                        (I18n.t("Jugador ", "Player ", engine.lang)) + "$t$n",
                        sinNombre(engine.getName("$t$n")), accent
                    ) { onEditName("$t$n") }
                }
            }
        }

        // ── Color de la app ──
        item { SectionHeader(I18n.t("COLOR DE LA APP", "APP COLOR", engine.lang), accent) }
        item {
            PPCard(modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ThemeUtils.themesList.forEach { th ->
                        val sel = engine.theme == th
                        // El circulo se ve pequeño, pero el toque es mas grande
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable {
                                    engine.theme = th
                                    saveSettings()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (sel) 24.dp else 18.dp)
                                    .clip(CircleShape)
                                    .background(ThemeUtils.getDotColor(th))
                                    .border(if (sel) 2.dp else 0.dp, PP.TextBright, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // ── Sets ──
        item { SectionHeader(ui.sets.uppercase(), accent) }
        item {
            PPCard(modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp)) {
                PPLabel(ui.bestOf, size = PP.Micro)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 3, 5).forEach { n ->
                        val sel = engine.bestOf == n
                        Box(
                            modifier = Modifier
                                .defaultMinSize(44.dp, 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent else PP.SurfaceHigh)
                                .clickable {
                                    // 7.2.9: gratis solo se juega a 1 set
                                    if (n != 1 && !WatchPremium.allowed) {
                                        activity.toast(I18n.t("3 y 5 sets son Premium: suscríbete en el móvil", "3 and 5 sets are Premium: subscribe on your phone", engine.lang))
                                    } else {
                                        engine.bestOf = n
                                        saveSettings()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$n", color = if (sel) PP.OnAccent else PP.TextBright,
                                fontSize = PP.Body, fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
        item {
            ToggleRow(ui.superTB, engine.superTb, accent) {
                engine.superTb = it
                saveSettings()
            }
        }
        item {
            SettingRow(
                I18n.t("Corregir sets", "Fix sets", engine.lang), "${engine.setsA} – ${engine.setsB}", accent, icon = "✎"
            ) { onPicker("sets") }
        }

        // ── Juegos ──
        item { SectionHeader(ui.games.uppercase(), accent) }
        item {
            ToggleRow(ui.goldenPt, engine.goldenPoint, accent) {
                engine.goldenPoint = it
                saveSettings()
            }
        }
        item {
            SettingRow(
                I18n.t("Corregir juegos", "Fix games", engine.lang), "${engine.gamesA} – ${engine.gamesB}", accent, icon = "✎"
            ) { onPicker("games") }
        }

        // ── Voz e idioma ──
        // 7.2.9: Premium (se paga en el movil y vale para los dos)
        item {
            SettingRow(
                "⭐ PadelPulse Premium",
                if (WatchPremium.allowed) (I18n.t("Activo: todo desbloqueado", "Active: everything unlocked", engine.lang))
                else (I18n.t("Gratis: 1 set. Toca para suscribirte en el móvil", "Free: 1 set. Tap to subscribe on your phone", engine.lang)),
                accent
            ) { if (!WatchPremium.allowed) activity.openPremiumOnPhone() }
        }

        item { SectionHeader(I18n.t("VOZ E IDIOMA", "VOICE AND LANGUAGE", engine.lang), accent) }
        item {
            val actual = Translations.langs.find { it.id == engine.lang }
            SettingRow(
                I18n.t("Idioma", "Language", engine.lang),
                actual?.let { "${it.flag} ${it.name}" } ?: engine.lang.uppercase(), accent
            ) { onLanguage() }
        }
        item {
            ToggleRow(I18n.t("Voz del marcador", "Scoreboard voice", engine.lang), engine.voiceEnabled, accent) {
                engine.voiceEnabled = it
                engine.persist()
                if (!it) activity.stopSpeaking()
            }
        }
        item {
            // 7.2.8: punto, juego, set y fin vibran distinto
            ToggleRow(I18n.t("Vibración", "Vibration", engine.lang), engine.hapticsEnabled, accent) {
                engine.hapticsEnabled = it
                engine.persist()
                if (it) ScoreHaptics.play(activity, ScoreHaptics.Event.GAME)
            }
        }
        item {
            val v = activity.voice
            SettingRow(
                I18n.t("Árbitro por voz", "Voice referee", engine.lang),
                if (v.on) (I18n.t("Escuchando · canta los puntos", "Listening · call the points", engine.lang))
                else (I18n.t("Apagado", "Off", engine.lang)),
                accent, icon = "🎙"
            ) { v.toggle() }
        }
        item { VoiceVolumeCard(engine, activity, accent) }

        // ── Pantalla ──
        item { SectionHeader(I18n.t("PANTALLA", "DISPLAY", engine.lang), accent) }
        item {
            PPCard(modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp)) {
                PPLabel(I18n.t("BRILLO", "BRIGHTNESS", engine.lang), size = PP.Micro)
                InlineSlider(
                    value = engine.brightness,
                    onValueChange = {
                        engine.brightness = it
                        activity.updateBrightness(it)
                        engine.persist()
                    },
                    valueRange = 10f..255f,
                    steps = 5,
                    increaseIcon = { Text("+", color = accent) },
                    decreaseIcon = { Text("−", color = accent) }
                )
            }
        }

        // ── Mas ──
        item { SectionHeader(I18n.t("MÁS", "MORE", engine.lang), accent) }
        // El pulso no se pregunta al arrancar: se activa aqui. Primero sale la
        // explicacion de para que se usa (politica de salud de Play) y, si
        // acepta, el permiso del sistema. Solo existe hasta Wear OS 5.
        if (activity.heartRateAvailable) item {
            val on = WorkoutGuard.hasHeartRatePermission(activity)
            SettingRow(
                I18n.t("Pulso ♥", "Heart rate ♥", engine.lang),
                if (on) (I18n.t("Activado", "On", engine.lang))
                else (I18n.t("Toca para verlo en Salud", "Tap to show it in Health", engine.lang)),
                accent
            ) { if (!on) activity.askHeartRate() }
        }
        item {
            SettingRow(I18n.t("Invita a un amigo", "Invite a friend", engine.lang), null, accent, icon = "✉") { onInvite() }
        }
        // Play exige enlazar la politica de privacidad dentro de la app,
        // sobre todo con permisos de salud (el pulso)
        item {
            SettingRow(I18n.t("Política de privacidad", "Privacy policy", engine.lang), null, accent, icon = "🔒") {
                runCatching {
                    activity.startActivity(android.content.Intent(activity, PrivacyPolicyActivity::class.java))
                }
            }
        }
        item { ExitButton(engine, activity) }
        item {
            Text(
                "PadelPulse Live ${MainActivity.APP_VERSION}",
                color = PP.TextMuted, fontSize = PP.Micro, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

/** Una comprobacion: ✓ hecho, ✕ falla, … aun no se sabe. */
@Composable
private fun CheckLine(ok: Boolean?, text: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            when (ok) { true -> "✓"; false -> "✕"; null -> "…" },
            color = when (ok) { true -> accent; false -> PP.Warn; null -> PP.TextMuted },
            fontSize = PP.Micro, fontWeight = FontWeight.Black,
            modifier = Modifier.width(14.dp)
        )
        Text(text, color = if (ok == true) PP.TextBright else PP.TextDim, fontSize = PP.Micro)
    }
}

/**
 * Pagina 4: todo lo que tiene que ver con el movil. Enlace, sincronizar a
 * mano, la cuenta (iniciar sesion se hace en el movil, a un toque desde aqui)
 * y el historial de la cuenta.
 */
@Composable
fun SyncPage(
    engine: GameEngine,
    activity: MainActivity,
    accent: Color,
    listState: ScalingLazyListState,
    onHistory: () -> Unit
) {
    val es = engine.lang == "es"

    ScalingLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(PP.Bg).rotaryScroll(listState),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = roundSafePadding(extraVertical = 10.dp)
    ) {
        item { PPLabel(I18n.t("SINCRONIZACIÓN", "SYNC", engine.lang), color = accent, size = PP.Label) }

        // ── Movil: diagnostico en tres pasos ──
        // 1) enlace del sistema (Bluetooth/Wi-Fi), 2) PadelPulse en el movil,
        // 3) PadelPulse contesta. Cada uno dice que hacer si falla.
        item {
            PPCard(modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp)) {
                LinkPill(engine)
                Spacer(Modifier.height(4.dp))
                val link = PhoneLink.connected
                val app = PhoneLink.appOnPhone
                val heard = PhoneLink.lastHeardAt > 0
                CheckLine(
                    link,
                    if (link) I18n.f(I18n.t("Enlace con {0}", "Linked to {0}", engine.lang), PhoneLink.phoneName.ifEmpty { I18n.t("el móvil", "the phone", engine.lang) })
                    else (I18n.t("Sin enlace: activa el Bluetooth y abre la app Galaxy Wearable o Wear OS del móvil", "No link: turn on Bluetooth and open the Galaxy Wearable or Wear OS app on the phone", engine.lang)),
                    accent
                )
                if (link) CheckLine(
                    app,
                    when (app) {
                        true -> I18n.t("PadelPulse está en el móvil", "PadelPulse is on the phone", engine.lang)
                        false -> I18n.t("Falta PadelPulse en el móvil", "PadelPulse is missing on the phone", engine.lang)
                        null -> I18n.t("Comprobando PadelPulse en el móvil…", "Checking PadelPulse on the phone…", engine.lang)
                    },
                    accent
                )
                if (link && app != false) CheckLine(
                    if (heard) true else null,
                    if (heard) (I18n.t("PadelPulse del móvil responde", "Phone app is answering", engine.lang))
                    else (I18n.t("Abre PadelPulse en el móvil", "Open PadelPulse on the phone", engine.lang)),
                    accent
                )
            }
        }
        item {
            PPChip(
                I18n.t("BUSCAR MÓVIL", "FIND PHONE", engine.lang),
                onClick = { activity.findPhone() },
                modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp),
                content = accent, icon = "📡", weight = FontWeight.Black
            )
        }
        if (PhoneLink.connected && PhoneLink.appOnPhone == false) item {
            PPChip(
                I18n.t("INSTALAR EN EL MÓVIL", "INSTALL ON PHONE", engine.lang),
                onClick = { activity.openPlayOnPhone() },
                modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp),
                background = PP.Warn, content = PP.Bg,
                secondary = I18n.t("Abre la Play Store en el móvil", "Opens the Play Store on the phone", engine.lang),
                secondaryColor = PP.Bg, icon = "⬇", weight = FontWeight.Black
            )
        }
        item {
            PPChip(
                I18n.t("SINCRONIZAR AHORA", "SYNC NOW", engine.lang),
                onClick = { activity.syncNow() },
                modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp),
                background = accent, content = PP.OnAccent,
                secondary = I18n.t("Marcador, idioma, nombres e historial", "Score, language, names and history", engine.lang),
                secondaryColor = PP.OnAccent.copy(alpha = 0.8f),
                icon = "⇄", weight = FontWeight.Black
            )
        }

        // ── Cuenta ──
        item {
            PPLabel(I18n.t("CUENTA", "ACCOUNT", engine.lang), color = accent, size = PP.Micro, modifier = Modifier.padding(top = 8.dp))
        }
        if (WatchAccount.signedIn) {
            item {
                PPCard(modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp)) {
                    Text(
                        I18n.t("Sesión iniciada", "Signed in", engine.lang),
                        color = accent, fontSize = PP.Micro, fontWeight = FontWeight.Bold
                    )
                    Text(
                        WatchAccount.name.ifEmpty { WatchAccount.email },
                        color = PP.TextBright, fontSize = PP.Body, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (WatchAccount.name.isNotEmpty() && WatchAccount.email.isNotEmpty()) {
                        Text(WatchAccount.email, color = PP.TextMuted, fontSize = PP.Micro, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            item {
                Text(
                    I18n.t("En el reloj no se escriben contraseñas: toca el botón, inicia sesión en el móvil y el reloj entra solo.", "No passwords on the watch: tap the button, sign in on your phone and the watch follows.", engine.lang),
                    color = PP.TextDim, fontSize = PP.Micro, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(0.9f).padding(vertical = 2.dp)
                )
            }
            item {
                PPChip(
                    I18n.t("INICIAR SESIÓN EN EL MÓVIL", "SIGN IN ON THE PHONE", engine.lang),
                    onClick = { activity.openLoginOnPhone() },
                    modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp),
                    background = accent, content = PP.OnAccent,
                    icon = "📱", weight = FontWeight.Black
                )
            }
        }
        item {
            PPChip(
                I18n.t("HISTORIAL", "HISTORY", engine.lang),
                onClick = onHistory,
                modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 2.dp),
                secondary = if (WatchAccount.signedIn) (I18n.t("Partidos por día", "Matches by day", engine.lang))
                            else (I18n.t("🔒 Hace falta cuenta", "🔒 Account needed", engine.lang)),
                secondaryColor = accent,
                icon = "📅"
            )
        }
        item {
            Text(
                I18n.t("Idioma, nombres, color y reglas se sincronizan solos con el móvil.", "Language, names, colour and rules sync with the phone by themselves.", engine.lang),
                color = PP.TextMuted, fontSize = PP.Micro, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(0.9f).padding(top = 6.dp)
            )
        }
    }
}
