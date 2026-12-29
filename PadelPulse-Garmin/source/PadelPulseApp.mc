import Toybox.Application;
import Toybox.Lang;
import Toybox.WatchUi;

// Punto de entrada (manifest.xml: entry="PadelPulseApp").
// Al abrir recupera el partido guardado; al salir lo vuelve a guardar.
class PadelPulseApp extends Application.AppBase {

    hidden var engine;

    function initialize() {
        AppBase.initialize();
        engine = new ScoreEngine();
    }

    function onStart(state) {
        engine.load();
    }

    function onStop(state) {
        engine.save();
    }

    function getInitialView() {
        var view = new ScoreView(engine);
        return [view, new ScoreDelegate(engine, view)];
    }
}
