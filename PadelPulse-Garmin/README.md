# PadelPulse Live · Garmin Connect IQ (MVP 1.0.0)

Marcador de pádel para relojes Garmin. App de dispositivo (*watch-app*) en Monkey C.
**Gratis, offline, sin cuenta, sin anuncios.** No es un port de Wear OS: es una reescritura.
No comparte código, claves ni IDs con las apps de Android, Wear OS ni la web.

## Qué hace
- 1 set completo: 15-30-40, **iguales y ventaja** (sin punto de oro), set a 6 con 2 de diferencia
  (6-4, 7-5), **tie-break a 7** con 2 de diferencia a 6-6 (el set queda 7-6).
- Saque: la pelota amarilla marca quién saca. Cambia cada juego; en el tie-break, tras el
  1er punto y luego cada 2. "Cambiar saque" en el menú, por si empezó la otra pareja.
- **Deshacer** (hasta 40 puntos atrás), también el punto que cerró un juego, el tie-break o el partido.
- **Nuevo partido** con confirmación.
- **Botones y táctil**, **vibración** distinta para punto, juego, tie-break y fin
  (respeta el ajuste de vibración del reloj).
- Pantalla para leerse de un vistazo: fondo negro, puntos grandes, juegos en recuadro verde,
  estado en el centro (IGUALES, VENTAJA A, TIE-BREAK, BOLA DE SET, GANA PAREJA A) y tiempo de partido.
- Se guarda tras cada punto: si sales de la app o se apaga el reloj, sigues donde estabas.
- Textos en **español** (reloj en español) e **inglés** (resto de idiomas).

## Controles
| | Relojes de 5 botones (fēnix, Forerunner) | Táctiles de 2 botones (Venu, vívoactive) |
|---|---|---|
| Punto pareja A | ARRIBA | tocar la mitad de arriba |
| Punto pareja B | ABAJO | tocar la mitad de abajo |
| Deshacer | ATRÁS | botón de abajo (ATRÁS) |
| Menú | START (o mantener ARRIBA) | botón de arriba |

En los fēnix 7 y Forerunner 265/965, que tienen botones y pantalla táctil, funcionan las dos cosas.
Deslizar el dedo no hace nada, para que un roce no sume un punto.
Si al pulsar ATRÁS no hay nada que deshacer, pregunta si quieres salir. El partido queda guardado igualmente.

Menú: Deshacer punto · Cambiar saque · Nuevo partido · Controles · Salir.

## Relojes (matriz corta, todos redondos)
fēnix 6 Pro, fēnix 7, fēnix 7 Pro · Forerunner 255, 265, 955, 965 · Venu 2, Venu 3 · vívoactive 4, vívoactive 5.
`minApiLevel` 3.1.0. Para añadir más: SDK Manager > descarga el reloj > añádelo en `manifest.xml`.

## Estructura
```
manifest.xml            id de la app, tipo, relojes, idiomas (sin permisos)
monkey.jungle           proyecto (carpetas por defecto)
source/
  PadelPulseApp.mc      entrada: carga y guarda el partido
  ScoreEngine.mc        reglas del marcador (sin pantalla: se prueba sola)
  ScoreView.mc          pantalla del partido
  ScoreDelegate.mc      botones, táctil, menú y confirmaciones
  Haptics.mc            vibraciones
  HelpView.mc           pantalla "Controles"
resources/              textos en inglés + icono del reloj (70x70)
resources-spa/          textos en español
prototype/              prototipo en el navegador (index.html) + copia JS del motor (engine.js)
tests/engine_test.js    pruebas de las reglas: node tests/engine_test.js
tools/                  scripts de iconos, capturas e imagen de cabecera
store/                  icono 500x500 y 128x128, cabecera 1440x720 (es/en), capturas
FICHA_TIENDA.md         textos de la tienda ES/EN
CHECKLIST_PUBLICACION.md
```

## Compilar y probar en el simulador (en el PC de Eduardo, Windows)
1. Instala el **SDK Manager** de Connect IQ (developer.garmin.com > Connect IQ > SDK). Entra con tu cuenta Garmin.
   Descarga el **último SDK** y los relojes de la lista de arriba.
2. VS Code + extensión **Monkey C** (de Garmin). `Ctrl+Shift+P` > *Monkey C: Verify Installation*.
3. Clave de desarrollador: `Ctrl+Shift+P` > *Monkey C: Generate a Developer Key*. Guárdala **fuera del repo**
   (como el .jks: si se pierde no se puede actualizar la app). No la subas ni la mandes por chat.
4. Abre la carpeta `PadelPulse-Garmin`. `Ctrl+Shift+P` > *Monkey C: Build for Device* > fenix7 → crea `bin/*.prg`.
5. Simulador: *Run > Run Without Debugging* (F5) y elige el reloj. Prueba en fenix7, fr265, venu3 y vivoactive5.
   En el simulador: *Settings > Language* para ver español e inglés.
6. Para la tienda: `Ctrl+Shift+P` > *Monkey C: Export Project* → crea `PadelPulse-Garmin.iq` (el que se sube).

Desde la línea de comandos (equivalente al punto 4):
```
monkeyc -f monkey.jungle -d fenix7 -o bin/PadelPulse.prg -y <ruta a tu developer_key.der>
connectiq            (abre el simulador)
monkeydo bin/PadelPulse.prg fenix7
```

## Pruebas que no necesitan Garmin
- `node tests/engine_test.js`: 60 comprobaciones de las reglas, incluidos 2000 partidos al azar con deshacer.
- Abre `prototype/index.html` en el navegador: la misma pantalla y los mismos controles con teclado y ratón.
- `node tools/capture.js`: prueba los botones del prototipo y rehace las capturas (necesita Playwright).

**Importante:** `prototype/engine.js` es una copia a mano de `ScoreEngine.mc`. Si cambias las reglas, cambia los dos.
