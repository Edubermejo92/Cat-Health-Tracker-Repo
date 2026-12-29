import Toybox.Attention;
import Toybox.Lang;
import Toybox.System;

// Vibraciones, parecidas a las del reloj Wear OS (ScoreHaptics.kt):
// punto corto, juego doble, tie-break triple y fin de partido largo.
// Respeta el ajuste de vibracion del propio reloj.
module Haptics {

    // pattern = [[intensidad 0-100, milisegundos], ...]. Intensidad 0 = pausa.
    function play(pattern) {
        if (!(Attention has :vibrate)) {
            return;
        }
        if (!System.getDeviceSettings().vibrateOn) {
            return;
        }
        var profiles = [];
        for (var i = 0; i < pattern.size(); i++) {
            profiles.add(new Attention.VibeProfile(pattern[i][0], pattern[i][1]));
        }
        Attention.vibrate(profiles);
    }

    function forEvent(ev) {
        if (ev == EV_POINT) {
            play([[50, 40]]);
        } else if (ev == EV_GAME) {
            play([[70, 60], [0, 90], [70, 60]]);
        } else if (ev == EV_TIEBREAK) {
            play([[80, 70], [0, 80], [80, 70], [0, 80], [80, 70]]);
        } else if (ev == EV_MATCH) {
            play([[100, 380], [0, 120], [60, 140], [0, 120], [100, 380]]);
        }
    }

    function undo() {
        play([[40, 30], [0, 60], [40, 30]]);
    }

    function tick() {
        play([[40, 30]]);
    }
}
