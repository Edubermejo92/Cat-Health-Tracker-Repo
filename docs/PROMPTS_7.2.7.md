# Prompts de la 7.2.7 (móvil 727, reloj 7270)

## A. Android Studio (Gemini), sobre el proyecto local de la 7.2.6

```
Proyecto PadelPulse Live: módulo del reloj (PadelPulse-WearOS) y módulo del móvil
(PadelPulse-Movil). Prepara la versión 7.2.7.
NO toques el applicationId, ni keystore.properties, ni padelpulse.jks.
Explícame cada cambio antes de aplicarlo.

1. RELOJ. PadelPulse-WearOS/app/src/main/AndroidManifest.xml
   - En el <activity> de .MainActivity, quita android:screenOrientation="portrait" y
     tools:ignore="LockedOrientationActivity". En Wear OS no aporta nada, y Play lo
     convierte en la función obligatoria screen.portrait, que los relojes no tienen.
   - Justo debajo de
     <uses-feature android:name="android.hardware.type.watch" android:required="true" />
     añade:
     <uses-feature android:name="android.hardware.screen.portrait" android:required="false" />
   - Comprueba que no queda ningún otro android:screenOrientation en el reloj.

2. RELOJ. Aviso de saque del marcador (ScoreRound.kt, el aviso "🎾 SACA ...").
   Google lo rechaza porque en un reloj redondo, con la fuente por defecto, sale arriba
   del todo, es más ancho que el círculo, se corta por los lados y tapa la hora.
   - Colócalo dentro de la zona segura: centro vertical en -0.25 del radio (nunca más
     arriba de -0.3) y ancho máximo del 62 % del diámetro de la pantalla.
   - Texto en una línea con FitText: que encoja, nunca que se corte. Mantén el padding
     horizontal.
   - Que no tape la hora.
   - Revisa el resto de pantallas del reloj (marcador, menú, ajustes, final de partido)
     con fuente normal y grande: ningún texto ni botón puede salirse del círculo.

3. VERSIONES (tienen que cuadrar todas):
   - PadelPulse-Movil/mobile/build.gradle.kts: versionCode 727, versionName "7.2.7"
   - PadelPulse-WearOS/app/build.gradle.kts:   versionCode 7270, versionName "7.2.7"
   - APP_VERSION = "7.2.7" en los dos MainActivity.kt (móvil y reloj)
   - WEB_VERSION = '7.2.7' en PadelPulse-Movil/mobile/src/main/assets/code.html

4. En la terminal (Git Bash), desde la raíz del proyecto:
   bash tools/antes-de-compilar.sh
   No puede salir ningún FALLO. Si el script no tiene la comprobación de
   screenOrientation, copia tools/antes-de-compilar.sh de la rama
   claude/padelpulse-7.2.4-eliminar-cuenta del repo.

5. Build > Clean Project y después Build > Generate Signed App Bundle, una vez por módulo
   (mobile y app del reloj), con padelpulse.jks. Variante release.

6. Abre el AAB del reloj con Build > Analyze APK > AndroidManifest.xml y confirma:
   - versionCode 7270 y versionName 7.2.7
   - <uses-feature android:name="android.hardware.screen.portrait" android:required="false"/>
   - <uses-feature android:name="android.hardware.type.watch" android:required="true"/>
   - ningún android:screenOrientation
   Dime dónde ha guardado los dos .aab.

7. Prueba el reloj en los emuladores "Wear OS Large Round" y "Wear OS Small Round", con la
   fuente normal y con la grande (Ajustes del reloj > Pantalla > Tamaño de fuente).

8. Git > Commit (todo salvo keystore.properties y *.jks) con el mensaje
   "7.2.7: reloj sin screen.portrait obligatorio y aviso de saque dentro del círculo"
   y Git > Push a una rama NUEVA llamada padelpulse-7.2.7 en origin.
```

### Capturas para Play (a mano, en el emulador redondo)
1. Abre la app en el emulador «Wear OS Large Round» con un partido empezado.
2. En el panel *Running Devices*, pulsa el botón de la cámara (Take screenshot) y **desmarca
   «Show device frame» o «Frame»**.
3. Guarda de 4 a 6 capturas (marcador, saque, salud, menú, final de partido y el tile) en
   `C:\PadelPulse\capturas-wear\`. Tienen que ser cuadradas, de 384 px o más, sin marco ni texto.

## B. Claude Cowork (Play Console)

```
Trabaja en Google Play Console, con la cuenta de desarrollador EBLDigital y la app
"PadelPulseLive Marcador pádel" (padelpulseapp2.netlify.app).
No cambies precios, países, la sección de seguridad de los datos, permisos ni nada que no
esté en esta lista. ANTES de pulsar "Enviar a revisión", PARA y pídeme confirmación.

1. CAPTURAS DE WEAR OS
   Ve a Presencia en Play Store > Ficha principal de la tienda > sección Wear OS.
   - Borra TODAS las capturas de Wear OS actuales: llevan el marco del reloj y Google las
     rechaza.
   - Sube las de la carpeta C:\PadelPulse\capturas-wear\.
   - Antes de subirlas, comprueba que son cuadradas (1:1), de 384 px o más, sin marco de
     reloj, sin texto añadido y sin fondo. Si alguna no cumple, no la subas y dímelo.
   - Haz lo mismo en cada idioma de la ficha que tenga capturas de Wear OS propias.

2. DESCRIPCIÓN
   En la descripción completa de CADA idioma de la ficha, añade un párrafo sobre el tile.
   - Español: "Incluye un tile para Wear OS: desliza desde la esfera del reloj y consulta
     el marcador del partido de un vistazo, sin abrir la app."
   - Inglés: "Includes a Wear OS tile: swipe from your watch face to check the match score
     at a glance, without opening the app."
   - En el resto de idiomas, tradúcelo con el mismo sentido.
   Respeta el límite de 4000 caracteres y no cambies el resto del texto. Guarda.

3. VERSIÓN 7.2.7
   En Prueba y publicación > Producción, y en la pista de Wear OS si es aparte:
   - Crea una versión nueva.
   - Sube los AAB 727 (móvil) y 7270 (reloj), que te diré dónde están.
   - Deja el 726 y el 7260 en "No incluido".
   - Notas de la versión (es-ES): "Mejoras de compatibilidad con relojes Wear OS redondos y
     correcciones en el aviso de saque."
   - Guarda y pulsa "Revisar versión".
   Si Play Console muestra algún error o aviso (por ejemplo, sobre screen.portrait o sobre
   funciones de hardware), NO sigas: cópiame el texto exacto.

4. Cuando todo esté guardado y sin avisos, ve a Resumen de la publicación, enséñame la
   lista de cambios pendientes y espera a que te confirme el envío a revisión.
```
