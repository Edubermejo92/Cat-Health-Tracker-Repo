# Prompts de la 7.2.8 (móvil 728, reloj 7280)

**Se compila cuando Play haya aprobado la 7.2.7.** No se sube nada a Play antes.

Esta tanda incluye:
- marcador grande en horizontal, en tablet y en la web;
- vibraciones distintas en punto, juego, set y fin de partido, en el móvil y en el reloj.

## A. Android Studio (Gemini)

Antes de pegar el prompt:
1. Descomprime `PadelPulse-7.2.8.zip` en `C:\PadelPulse\7.2.8\`.
2. Copia `keystore.properties` y `padelpulse.jks` dentro de `PadelPulse-Movil\` y de
   `PadelPulse-WearOS\`.
3. Abre cada proyecto en su propia ventana de Android Studio.

```
Proyecto PadelPulse Live 7.2.8 (reloj PadelPulse-WearOS y móvil PadelPulse-Movil), en
C:\PadelPulse\7.2.8\. NO cambies código, ni el applicationId, ni el keystore: solo comprueba,
compila y prueba. Si algo no compila, dime el error exacto y no lo arregles por tu cuenta.

1. Versiones: móvil versionCode 728 y versionName "7.2.8"; reloj versionCode 7280 y versionName
   "7.2.8".
2. En la terminal (Git Bash), desde C:\PadelPulse\7.2.8\:
   bash tools/antes-de-compilar.sh
   No puede salir ningún FALLO.
3. Build > Clean Project y Build > Generate Signed App Bundle (release, padelpulse.jks), en los
   dos proyectos.
4. Archivos nuevos o cambiados que deben compilar sin errores:
   - Reloj: ScoreHaptics.kt (nuevo), PadelApp.kt, GameEngine.kt, ScoreRound.kt, PagesAjustes.kt
     y WearListenerService.kt.
   - Móvil: MainActivity.kt (métodos nuevos vibratePattern, setImmersive y setScreenBrightness del
     AndroidBridge)
     y assets/code.html.
5. Dime dónde ha guardado los dos .aab.
```

## B. Pruebas a mano (instálalo desde Android Studio con Run, en tu móvil y tu reloj)

1. **Marcador grande:**
   - Empieza un partido y gira el móvil en horizontal: sale el marcador a pantalla completa, sin
     las barras de Android.
   - Toca la mitad izquierda: punto para la pareja A.
   - Pulsa el candado y vuelve a tocar: no suma.
   - Ponlo en vertical: vuelve a la pantalla normal.
   - Pulsa la ✕ en horizontal: no vuelve a salir hasta que lo pongas en vertical y lo gires de
     nuevo.
   - Toca el nombre de la pareja que saca: cambia quién saca de los dos. Toca el nombre de la otra
     pareja: pasa a sacar ella.
   - Botón **−** bajo cada marcador: quita un punto a esa pareja, para errores.
   - **ORO**: activa o desactiva el punto de oro. **STB**: súper tie-break a 10. Se encienden en
     verde cuando están activos, y arriba sale «TIE-BREAK» o «PUNTO DE ORO» cuando toca.
   - **Micrófono**: árbitro por voz (di «punto para…»). **Altavoz**: silencio y sonido.
     **VOL+**: volumen del móvil al máximo. **Sol**: brillo al máximo; al cerrar el marcador
     vuelve al automático.
2. **Sincronización:** con el móvil en horizontal, marca puntos desde el reloj. El marcador grande
   cambia al momento.
3. **Vibraciones en el reloj:**
   - un punto, un toque;
   - un juego, dos toques;
   - un set, tres toques;
   - fin del partido, un patrón largo;
   - si cambias el saque a mano, un toque largo;
   - si marcas desde el móvil, el reloj da un toque suave;
   - deshacer y restar no vibran.
4. **Vibraciones en el móvil:** las mismas, y un toque suave cuando el punto llega del reloj.
5. **Ajustes:**
   - En el móvil, «Vibración» y «Marcador grande al girar».
   - En el reloj, «Vibración». Al encenderla da dos toques de prueba.
6. **Web:** en `padelpulselive.netlify.app`, el botón «Marcador grande» abre el marcador. El
   cuadrado de la barra central lo pone a pantalla completa, por ejemplo en una tele.
