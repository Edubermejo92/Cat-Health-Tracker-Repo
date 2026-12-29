import Toybox.Graphics;
import Toybox.Lang;
import Toybox.System;
import Toybox.Timer;
import Toybox.WatchUi;

// Colores de PadelPulse (tema "Neon Verde" del movil).
const COLOR_BG = 0x000000;
const COLOR_ACCENT = 0x00FD87;   // verde PadelPulse
const COLOR_TEXT = 0xF0F0F0;
const COLOR_DIM = 0x8A8A8A;
const COLOR_LINE = 0x2A2A2A;
const COLOR_BALL = 0xE8FF3A;     // pelota: quien saca
const COLOR_HOT = 0xFFC24B;      // ventaja y bola de set

// Pantalla del partido, pensada para leerse de un vistazo en pista:
//
//            12:34              <- tiempo de partido
//          ● PAREJA A           <- la pelota amarilla marca quien saca
//         [ 40 ]      [3]       <- puntos grandes y juegos en su recuadro
//   ────── IGUALES ──────       <- estado: iguales, ventaja, tie-break...
//         [ 30 ]      [2]
//            PAREJA B
//
// Fondo negro (gasta menos en AMOLED) y solo numeros grandes.
class ScoreView extends WatchUi.View {

    hidden var engine;
    hidden var timer;
    hidden var bigFont;
    hidden var midFont;
    hidden var toastText;
    hidden var toastUntil;

    function initialize(e) {
        View.initialize();
        engine = e;
        toastText = null;
        toastUntil = 0;
    }

    function onLayout(dc) {
        var h = dc.getHeight();
        bigFont = pickFont(dc, [Graphics.FONT_NUMBER_THAI_HOT, Graphics.FONT_NUMBER_HOT,
                                Graphics.FONT_NUMBER_MEDIUM, Graphics.FONT_NUMBER_MILD], h * 0.30);
        midFont = pickFont(dc, [Graphics.FONT_NUMBER_MEDIUM, Graphics.FONT_NUMBER_MILD,
                                Graphics.FONT_LARGE, Graphics.FONT_MEDIUM], h * 0.20);
    }

    // El reloj refresca el tiempo de partido una vez por segundo mientras se ve.
    function onShow() {
        timer = new Timer.Timer();
        timer.start(method(:onTick), 1000, true);
    }

    function onHide() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    function onTick() as Void {
        WatchUi.requestUpdate();
    }

    // Mensaje corto en el centro durante 1,5 s (p. ej. "Nada que deshacer").
    function showToast(text) {
        toastText = text;
        toastUntil = System.getTimer() + 1500;
        WatchUi.requestUpdate();
    }

    function onUpdate(dc) {
        var w = dc.getWidth();
        var h = dc.getHeight();
        dc.setColor(COLOR_BG, COLOR_BG);
        dc.clear();

        var over = engine.isOver();
        var deuce = engine.deuceState();
        var cx = w / 2;
        var yA = (h * 0.335).toNumber();
        var yB = (h * 0.665).toNumber();

        // Tiempo de partido arriba
        dc.setColor(COLOR_DIM, Graphics.COLOR_TRANSPARENT);
        dc.drawText(cx, (h * 0.055).toNumber(), Graphics.FONT_XTINY,
                    formatTime(engine.elapsed(ScoreEngine.nowSec())), Graphics.TEXT_JUSTIFY_CENTER);

        drawTeam(dc, 0, w, h, yA, (h * 0.135).toNumber(), over, deuce);
        drawTeam(dc, 1, w, h, yB, (h * 0.80).toNumber(), over, deuce);

        drawMiddle(dc, w, h, over, deuce);
    }

    // Una pareja: nombre, pelota de saque, puntos grandes y juegos.
    hidden function drawTeam(dc, t, w, h, y, labelY, over, deuce) {
        var cx = w / 2;
        var isWinner = over && engine.winner == t;
        var serving = !over && engine.server == t;

        // Nombre de la pareja (verde si saca o si ha ganado)
        var label = WatchUi.loadResource(t == 0 ? Rez.Strings.TeamA : Rez.Strings.TeamB);
        dc.setColor((serving || isWinner) ? COLOR_ACCENT : COLOR_DIM, Graphics.COLOR_TRANSPARENT);
        dc.drawText(cx, labelY, Graphics.FONT_XTINY, label, Graphics.TEXT_JUSTIFY_CENTER);

        // Pelota amarilla a la izquierda de quien saca
        if (serving) {
            var r = (h * 0.032).toNumber();
            dc.setColor(COLOR_BALL, Graphics.COLOR_TRANSPARENT);
            dc.fillCircle((w * 0.17).toNumber(), y, r);
        }

        // Puntos (o los juegos finales cuando acaba el partido)
        var txt;
        var color = COLOR_TEXT;
        if (over) {
            txt = engine.games[t].toString();
            color = isWinner ? COLOR_ACCENT : COLOR_DIM;
        } else {
            txt = engine.pointText(t);
            if (deuce == t) {
                color = COLOR_HOT;
            }
        }
        dc.setColor(color, Graphics.COLOR_TRANSPARENT);
        // "AD" no existe en las fuentes de numeros: va con la fuente de letras grande
        var font = txt.equals("AD") ? Graphics.FONT_LARGE : bigFont;
        dc.drawText(cx, y, font, txt, Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);

        // Juegos en un recuadro a la derecha (durante el partido)
        if (!over) {
            var gx = (w * 0.80).toNumber();
            var bw = (w * 0.15).toNumber();
            var bh = (h * 0.16).toNumber();
            dc.setColor(COLOR_ACCENT, Graphics.COLOR_TRANSPARENT);
            dc.setPenWidth(2);
            dc.drawRoundedRectangle(gx - bw / 2, y - bh / 2, bw, bh, 6);
            dc.drawText(gx, y, midFont, engine.games[t].toString(),
                        Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);
        }
    }

    // Linea del centro con el estado del juego.
    hidden function drawMiddle(dc, w, h, over, deuce) {
        var cx = w / 2;
        var y = h / 2;
        var text = null;
        var color = COLOR_DIM;

        if (toastText != null && System.getTimer() < toastUntil) {
            text = toastText;
            color = COLOR_TEXT;
        } else if (over) {
            text = WatchUi.loadResource(engine.winner == 0 ? Rez.Strings.WinsA : Rez.Strings.WinsB);
            color = COLOR_ACCENT;
        } else if (engine.isSetPoint(0) || engine.isSetPoint(1)) {
            text = WatchUi.loadResource(Rez.Strings.SetPoint);
            color = COLOR_HOT;
        } else if (engine.inTb) {
            text = WatchUi.loadResource(Rez.Strings.TieBreak);
            color = COLOR_ACCENT;
        } else if (deuce == 2) {
            text = WatchUi.loadResource(Rez.Strings.Deuce);
            color = COLOR_TEXT;
        } else if (deuce == 0 || deuce == 1) {
            text = WatchUi.loadResource(deuce == 0 ? Rez.Strings.AdvA : Rez.Strings.AdvB);
            color = COLOR_HOT;
        } else if (engine.startSec == 0) {
            var touch = System.getDeviceSettings().isTouchScreen;
            text = WatchUi.loadResource(touch ? Rez.Strings.StartTouch : Rez.Strings.Start);
        }

        dc.setPenWidth(1);
        dc.setColor(COLOR_LINE, Graphics.COLOR_TRANSPARENT);
        if (text == null) {
            dc.drawLine((w * 0.08).toNumber(), y, (w * 0.92).toNumber(), y);
            return;
        }
        var tw = dc.getTextWidthInPixels(text, Graphics.FONT_XTINY);
        var gap = tw / 2 + 8;
        dc.drawLine((w * 0.08).toNumber(), y, cx - gap, y);
        dc.drawLine(cx + gap, y, (w * 0.92).toNumber(), y);
        dc.setColor(color, Graphics.COLOR_TRANSPARENT);
        dc.drawText(cx, y, Graphics.FONT_XTINY, text,
                    Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);
    }

    // La fuente mas grande de la lista que quepa en maxH pixeles.
    hidden function pickFont(dc, fonts, maxH) {
        for (var i = 0; i < fonts.size(); i++) {
            if (dc.getFontHeight(fonts[i]) <= maxH) {
                return fonts[i];
            }
        }
        return fonts[fonts.size() - 1];
    }

    // 754 -> "12:34"; 3754 -> "1:02:34"
    hidden function formatTime(sec) {
        var hh = sec / 3600;
        var mm = (sec % 3600) / 60;
        var ss = sec % 60;
        if (hh > 0) {
            return hh.format("%d") + ":" + mm.format("%02d") + ":" + ss.format("%02d");
        }
        return mm.format("%d") + ":" + ss.format("%02d");
    }
}
