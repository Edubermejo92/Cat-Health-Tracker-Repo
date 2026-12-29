import Toybox.Lang;
import Toybox.Application;
import Toybox.Time;

// Motor del marcador de padel: 1 set con ventaja y tie-break a 7.
//
// Mismas reglas que el motor del reloj Wear OS (GameEngine.kt, sin punto de oro):
// - Juego: 15, 30, 40. A 40-40 hay IGUALES; quien gana el siguiente tiene VENTAJA;
//   si la gana otra vez se lleva el juego, si la pierde vuelve a IGUALES.
// - Set: a 6 juegos con 2 de diferencia (6-4, 7-5). A 6-6, tie-break.
// - Tie-break: a 7 puntos con 2 de diferencia. El set queda 7-6.
// - Saque: cambia de pareja cada juego. En el tie-break saca primero quien
//   tocaba, cambia tras el 1er punto y despues cada 2 puntos.
//
// Las parejas son 0 (A) y 1 (B). No usa pantalla ni botones: asi se puede
// probar sola (tests/engine_test.js reproduce esta misma logica linea a linea).
// Que paso con el ultimo punto: la vista y la vibracion lo usan.
enum {
    EV_NONE = 0,
    EV_POINT = 1,
    EV_GAME = 2,
    EV_TIEBREAK = 3,
    EV_MATCH = 4
}

class ScoreEngine {

    const MAX_UNDO = 40;
    const STORAGE_KEY = "pp_state";
    const STORAGE_UNDO = "pp_undo";
    const STATE_VERSION = 1;

    var pts;        // puntos del juego actual [A, B] (0, 1, 2, 3 = 40, 4+ = ventaja)
    var games;      // juegos del set [A, B]
    var tb;         // puntos del tie-break [A, B]
    var inTb;       // hay tie-break
    var tbCount;    // puntos jugados en el tie-break (para el saque)
    var server;     // quien saca: 0 (A) o 1 (B)
    var winner;     // -1 si el partido sigue; 0 o 1 si ha terminado
    var startSec;   // segundo (epoch) del primer punto; 0 si no ha empezado
    var endSec;     // segundo (epoch) del ultimo punto del partido; 0 si sigue
    var undoStack;  // fotos del estado antes de cada punto

    function initialize() {
        undoStack = [];
        reset();
    }

    // Partido nuevo (no borra la pila de deshacer: eso lo hace newMatch).
    function reset() {
        pts = [0, 0];
        games = [0, 0];
        tb = [0, 0];
        inTb = false;
        tbCount = 0;
        server = 0;
        winner = -1;
        startSec = 0;
        endSec = 0;
    }

    // "Nuevo partido" desde el menu, despues de confirmar.
    function newMatch() {
        reset();
        undoStack = [];
        save();
    }

    function isOver() {
        return winner >= 0;
    }

    function canUndo() {
        return undoStack.size() > 0;
    }

    // ---------- Puntos ----------

    // Suma un punto a la pareja t. Devuelve que paso (EV_*).
    function addPoint(t, nowSec) {
        if (isOver()) {
            return EV_NONE;
        }
        pushUndo();
        if (startSec == 0) {
            startSec = nowSec;
        }
        var ev = inTb ? addTieBreakPoint(t) : addGamePoint(t);
        if (ev == EV_MATCH) {
            endSec = nowSec;
        }
        save();
        return ev;
    }

    hidden function addGamePoint(t) {
        var o = 1 - t;
        pts[t] += 1;
        if (pts[t] >= 4 && pts[t] - pts[o] >= 2) {
            return winGame(t);
        }
        // Volver a IGUALES: 4-4 se guarda como 3-3
        if (pts[0] >= 3 && pts[0] == pts[1]) {
            pts[0] = 3;
            pts[1] = 3;
        }
        return EV_POINT;
    }

    hidden function winGame(t) {
        var o = 1 - t;
        games[t] += 1;
        pts = [0, 0];
        server = 1 - server;

        if (games[0] == 6 && games[1] == 6) {
            inTb = true;
            tb = [0, 0];
            tbCount = 0;
            return EV_TIEBREAK;
        }
        if (games[t] >= 6 && games[t] - games[o] >= 2) {
            winner = t;
            return EV_MATCH;
        }
        return EV_GAME;
    }

    hidden function addTieBreakPoint(t) {
        var o = 1 - t;
        tb[t] += 1;
        tbCount += 1;
        // Cambia el saque tras el 1er punto y despues cada 2 (3, 5, 7...)
        if (tbCount % 2 == 1) {
            server = 1 - server;
        }
        if (tb[t] >= 7 && tb[t] - tb[o] >= 2) {
            games[t] += 1;     // el set queda 7-6
            winner = t;
            return EV_MATCH;
        }
        return EV_POINT;
    }

    // Cambia quien saca (por si empezo sacando la otra pareja).
    function toggleServer() {
        pushUndo();
        server = 1 - server;
        save();
    }

    // ---------- Deshacer ----------

    function snapshot() {
        return [STATE_VERSION, pts[0], pts[1], games[0], games[1], tb[0], tb[1],
                inTb ? 1 : 0, tbCount, server, winner, startSec, endSec];
    }

    function restore(s) {
        if (!(s instanceof Array) || s.size() < 13 || s[0] != STATE_VERSION) {
            return false;
        }
        pts = [s[1], s[2]];
        games = [s[3], s[4]];
        tb = [s[5], s[6]];
        inTb = s[7] == 1;
        tbCount = s[8];
        server = s[9];
        winner = s[10];
        startSec = s[11];
        endSec = s[12];
        return true;
    }

    hidden function pushUndo() {
        undoStack.add(snapshot());
        if (undoStack.size() > MAX_UNDO) {
            undoStack = undoStack.slice(1, null);
        }
    }

    // Vuelve al estado anterior al ultimo punto. false si no habia nada.
    function undo() {
        var n = undoStack.size();
        if (n == 0) {
            return false;
        }
        restore(undoStack[n - 1]);
        undoStack = undoStack.slice(0, n - 1);
        save();
        return true;
    }

    // ---------- Textos para la pantalla ----------

    // Lo que se ve grande de la pareja t: "0", "15", "30", "40", "AD", o los
    // puntos del tie-break. Cuando la otra pareja tiene ventaja se ve "40".
    function pointText(t) {
        if (inTb) {
            return tb[t].toString();
        }
        var o = 1 - t;
        var p = pts[t];
        if (p >= 3 && pts[o] >= 3) {
            return p > pts[o] ? "AD" : "40";
        }
        return ["0", "15", "30", "40"][p];
    }

    // -1 normal, 2 iguales, 0/1 ventaja de esa pareja (solo fuera del tie-break).
    function deuceState() {
        if (inTb || pts[0] < 3 || pts[1] < 3) {
            return -1;
        }
        if (pts[0] == pts[1]) {
            return 2;
        }
        return pts[0] > pts[1] ? 0 : 1;
    }

    // true si la pareja t gana el set con el proximo punto.
    function isSetPoint(t) {
        if (isOver()) {
            return false;
        }
        var o = 1 - t;
        if (inTb) {
            return tb[t] + 1 >= 7 && tb[t] + 1 - tb[o] >= 2;
        }
        var winsGame = pts[t] >= 3 && pts[t] - pts[o] >= 1;
        if (!winsGame) {
            return false;
        }
        return games[t] + 1 >= 6 && games[t] + 1 - games[o] >= 2;
    }

    // Segundos de partido (se para al terminar).
    function elapsed(nowSec) {
        if (startSec == 0) {
            return 0;
        }
        var end = endSec > 0 ? endSec : nowSec;
        var d = end - startSec;
        return d > 0 ? d : 0;
    }

    // ---------- Guardar en el reloj ----------
    // Se guarda tras cada punto: si sales de la app o se apaga el reloj,
    // el partido sigue donde estaba.

    function save() {
        try {
            Application.Storage.setValue(STORAGE_KEY, snapshot());
            Application.Storage.setValue(STORAGE_UNDO, undoStack);
        } catch (e) {
            // Sin espacio o error de guardado: el marcador sigue funcionando en memoria.
        }
    }

    function load() {
        try {
            var s = Application.Storage.getValue(STORAGE_KEY);
            if (s instanceof Array && restore(s)) {
                var u = Application.Storage.getValue(STORAGE_UNDO);
                undoStack = (u instanceof Array) ? u : [];
            }
        } catch (e) {
            reset();
            undoStack = [];
        }
    }

    static function nowSec() {
        return Time.now().value();
    }
}
