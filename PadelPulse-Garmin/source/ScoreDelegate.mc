import Toybox.Lang;
import Toybox.System;
import Toybox.WatchUi;

// Controles del marcador.
//
// Relojes con 5 botones (fenix, Forerunner):
//   ARRIBA = punto pareja A · ABAJO = punto pareja B
//   ATRAS  = deshacer (si no hay nada que deshacer, pregunta si salir)
//   START  = menu (tambien manteniendo ARRIBA)
// Pantalla tactil (Venu, vivoactive y los que la tengan):
//   tocar la mitad de arriba = punto A · la de abajo = punto B
//   Los deslizamientos no hacen nada: asi un roce no suma un punto por error.
class ScoreDelegate extends WatchUi.BehaviorDelegate {

    hidden var engine;
    hidden var view;

    function initialize(e, v) {
        BehaviorDelegate.initialize();
        engine = e;
        view = v;
    }

    function onPreviousPage() {     // boton ARRIBA
        return point(0);
    }

    function onNextPage() {         // boton ABAJO
        return point(1);
    }

    function onTap(evt) {
        var xy = evt.getCoordinates();
        var h = System.getDeviceSettings().screenHeight;
        return point(xy[1] < h / 2 ? 0 : 1);
    }

    function onSwipe(evt) {
        return true;
    }

    function onSelect() {           // boton START (o tocar en algunos relojes)
        $.openMenu(engine, view);
        return true;
    }

    function onMenu() {             // mantener ARRIBA
        $.openMenu(engine, view);
        return true;
    }

    function onBack() {             // boton ATRAS
        if (engine.undo()) {
            Haptics.undo();
            WatchUi.requestUpdate();
        } else {
            $.askExit();
        }
        return true;
    }

    hidden function point(t) {
        var ev = engine.addPoint(t, ScoreEngine.nowSec());
        if (ev == EV_NONE) {
            // Partido terminado: los puntos ya no cuentan. START -> Nuevo partido.
            Haptics.tick();
        } else {
            Haptics.forEvent(ev);
        }
        WatchUi.requestUpdate();
        return true;
    }
}

// ---------- Menu ----------

function openMenu(engine, view) {
    var m = new WatchUi.Menu2({:title => WatchUi.loadResource(Rez.Strings.Menu)});
    m.addItem(new WatchUi.MenuItem(WatchUi.loadResource(Rez.Strings.MenuUndo), null, :undo, null));
    m.addItem(new WatchUi.MenuItem(WatchUi.loadResource(Rez.Strings.MenuServe), null, :serve, null));
    m.addItem(new WatchUi.MenuItem(WatchUi.loadResource(Rez.Strings.MenuReset), null, :reset, null));
    m.addItem(new WatchUi.MenuItem(WatchUi.loadResource(Rez.Strings.MenuHelp), null, :help, null));
    m.addItem(new WatchUi.MenuItem(WatchUi.loadResource(Rez.Strings.MenuExit), null, :exit, null));
    WatchUi.pushView(m, new ScoreMenuDelegate(engine, view), WatchUi.SLIDE_UP);
}

function askExit() {
    var c = new WatchUi.Confirmation(WatchUi.loadResource(Rez.Strings.ConfirmExit));
    WatchUi.pushView(c, new ExitConfirmDelegate(), WatchUi.SLIDE_IMMEDIATE);
}

class ScoreMenuDelegate extends WatchUi.Menu2InputDelegate {

    hidden var engine;
    hidden var view;

    function initialize(e, v) {
        Menu2InputDelegate.initialize();
        engine = e;
        view = v;
    }

    function onSelect(item) {
        var id = item.getId();
        // Primero se cierra el menu y luego se hace la accion
        WatchUi.popView(WatchUi.SLIDE_IMMEDIATE);

        if (id == :undo) {
            if (engine.undo()) {
                Haptics.undo();
            } else {
                view.showToast(WatchUi.loadResource(Rez.Strings.NothingToUndo));
            }
        } else if (id == :serve) {
            engine.toggleServer();
            Haptics.tick();
        } else if (id == :reset) {
            var c = new WatchUi.Confirmation(WatchUi.loadResource(Rez.Strings.ConfirmReset));
            WatchUi.pushView(c, new ResetConfirmDelegate(engine), WatchUi.SLIDE_IMMEDIATE);
        } else if (id == :help) {
            WatchUi.pushView(new HelpView(), new HelpDelegate(), WatchUi.SLIDE_LEFT);
        } else if (id == :exit) {
            engine.save();
            System.exit();
        }
        WatchUi.requestUpdate();
    }
}

// ---------- Confirmaciones ----------

class ResetConfirmDelegate extends WatchUi.ConfirmationDelegate {

    hidden var engine;

    function initialize(e) {
        ConfirmationDelegate.initialize();
        engine = e;
    }

    function onResponse(response) {
        if (response == WatchUi.CONFIRM_YES) {
            engine.newMatch();
            Haptics.forEvent(EV_GAME);
        }
        WatchUi.requestUpdate();
        return true;
    }
}

class ExitConfirmDelegate extends WatchUi.ConfirmationDelegate {

    function initialize() {
        ConfirmationDelegate.initialize();
    }

    function onResponse(response) {
        if (response == WatchUi.CONFIRM_YES) {
            System.exit();
        }
        return true;
    }
}
