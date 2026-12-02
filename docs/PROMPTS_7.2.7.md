# Prompts de la 7.2.7 (móvil 727, reloj 7270)

La 7.2.8 tiene los suyos en `docs/PROMPTS_7.2.8.md` (rama `claude/padelpulse-7.2.8`).

## A. Android Studio (Gemini): compilar la 7.2.7 desde el repo

Decidido el 2 dic: la 7.2.7 sale del repositorio, no de la 7.2.6 local.

Antes de pegar el prompt:
1. Descomprime `PadelPulse-7.2.7.zip` en `C:\PadelPulse\7.2.7\`. Lleva `PadelPulse-Movil`,
   `PadelPulse-WearOS`, `tools` y `docs`.
2. Copia tu `keystore.properties` y tu `padelpulse.jks` dentro de `PadelPulse-Movil\` y de
   `PadelPulse-WearOS\`, igual que en tu proyecto de siempre. No van en el ZIP.
3. Abre `PadelPulse-WearOS` en Android Studio. Cuando termines, haz lo mismo con
   `PadelPulse-Movil`, en otra ventana.

```
Proyecto PadelPulse Live 7.2.7 (reloj PadelPulse-WearOS y móvil PadelPulse-Movil), en
C:\PadelPulse\7.2.7\. NO cambies código, ni el applicationId, ni el keystore: solo comprueba
y compila.

1. Comprueba y dime los valores:
   - PadelPulse-Movil/mobile/build.gradle.kts: versionCode 727, versionName "7.2.7"
   - PadelPulse-WearOS/app/build.gradle.kts: versionCode 7270, versionName "7.2.7"
   - PadelPulse-WearOS/app/src/main/AndroidManifest.xml: sin android:screenOrientation y con
     <uses-feature android:name="android.hardware.screen.portrait" android:required="false" />
2. En la terminal (Git Bash), desde C:\PadelPulse\7.2.7\:
   bash tools/antes-de-compilar.sh
   No puede salir ningún FALLO. Los avisos de keystore.properties no cuentan si ya lo has
   copiado.
3. Build > Clean Project y Build > Generate Signed App Bundle, variante release, con
   padelpulse.jks. Una vez en PadelPulse-WearOS (módulo app) y otra en PadelPulse-Movil
   (módulo mobile).
4. Abre el AAB del reloj con Build > Analyze APK > AndroidManifest.xml y confirma:
   versionCode 7270, screen.portrait con required="false" y ningún screenOrientation.
5. Dime dónde ha guardado los dos .aab.
```

Después, pásale a Claude los dos AAB para revisarlos antes de subirlos a Play.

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
