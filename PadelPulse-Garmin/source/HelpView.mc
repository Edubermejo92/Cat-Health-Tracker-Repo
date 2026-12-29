import Toybox.Graphics;
import Toybox.Lang;
import Toybox.WatchUi;

// Pantalla "Controles" del menu. ATRAS o tocar para volver.
class HelpView extends WatchUi.View {

    function initialize() {
        View.initialize();
    }

    function onUpdate(dc) {
        var w = dc.getWidth();
        var h = dc.getHeight();
        dc.setColor(COLOR_BG, COLOR_BG);
        dc.clear();

        var lines = [Rez.Strings.Help1, Rez.Strings.Help2, Rez.Strings.Help3,
                     Rez.Strings.Help4, Rez.Strings.Help5, Rez.Strings.Help6];
        var lineH = dc.getFontHeight(Graphics.FONT_XTINY);
        var y = h / 2 - (lines.size() * lineH) / 2 + lineH / 2;
        for (var i = 0; i < lines.size(); i++) {
            // 1a, 3a y 5a linea = el boton (verde); las otras = lo que hace (blanco)
            dc.setColor(i % 2 == 0 ? COLOR_ACCENT : COLOR_TEXT, Graphics.COLOR_TRANSPARENT);
            dc.drawText(w / 2, y + i * lineH, Graphics.FONT_XTINY, WatchUi.loadResource(lines[i]),
                        Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);
        }
    }
}

class HelpDelegate extends WatchUi.BehaviorDelegate {

    function initialize() {
        BehaviorDelegate.initialize();
    }

    function onTap(evt) {
        WatchUi.popView(WatchUi.SLIDE_RIGHT);
        return true;
    }

    function onSelect() {
        WatchUi.popView(WatchUi.SLIDE_RIGHT);
        return true;
    }
}
