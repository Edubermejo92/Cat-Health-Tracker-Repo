# Prompt de Android Studio (Gemini) · compilar la 7.3.2 desde la carpeta PadelPulse-7.3.2

Pégalo entero en Gemini. Antes, descomprime `PadelPulse-7.3.2.zip` (o baja la rama
`claude/padelpulse-7.3.2-compilar`) y cambia `RUTA_7.3.2` por la carpeta donde haya quedado.

```
Vamos a compilar PadelPulse Live 7.3.2 desde la carpeta RUTA_7.3.2 (se llama PadelPulse-7.3.2).
Hay DOS apps con el mismo applicationId (padelpulseapp2.netlify.app). Salen DOS AAB:
  · APP 1 = RELOJ WEAR OS → RUTA_7.3.2\PadelPulse-WearOS, módulo "app",    7.3.2 (7320)
  · APP 2 = MÓVIL ANDROID → RUTA_7.3.2\PadelPulse-Movil,  módulo "mobile", 7.3.2 (732)
Las dos se firman con LA MISMA clave (padelpulse.jks).

REGLAS
- NO cambies código, ni el applicationId, ni los versionCode, ni el keystore. Si algo no
  compila, dame el error exacto (archivo, línea y mensaje) y NO lo arregles por tu cuenta.
- No enseñes ni me pidas contraseñas. No completes ninguna compra.
- Cada app en su propia ventana de Android Studio. No abras la carpeta PadelPulse-7.3.2 entera.
- No uses otras carpetas de PadelPulse (7.3.0, PadelPulse-Movil o PadelPulse-WearOS de fuera):
  solo las de RUTA_7.3.2.

══════════ 1. (OPCIONAL, 10 min) EL ERROR DEL RELOJ 7290 ══════════
Solo si el reloj todavía tiene la 7290 de Google Play. Si no, sáltalo y dilo.
- Reloj conectado por depuración inalámbrica (Device Manager > Pair Devices Using Wi-Fi), o:
    "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" pair IP:PUERTO CODIGO
    "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" connect IP:PUERTO_DE_DEPURACION
- adb devices  (tiene que salir el reloj)
  adb logcat -c
  (abre PadelPulse en el reloj y espera a que se cierre)
  adb logcat -d -b crash > "%USERPROFILE%\Desktop\crash7290.txt"
- Dame crash7290.txt entero. Si en 10 minutos no conecta, sigue con el paso 2.

══════════ 2. LA CLAVE (las dos apps) ══════════
- Copia keystore.properties (y padelpulse.jks si storeFile es una ruta relativa) desde la
  carpeta que compiló el 731 a:
    RUTA_7.3.2\PadelPulse-Movil\keystore.properties
    RUTA_7.3.2\PadelPulse-WearOS\keystore.properties
  El MISMO archivo en las dos. Si storeFile es una ruta absoluta que existe, no la cambies.
- Trampas de Windows ya vistas:
  · keystore.properties en UTF-8 SIN BOM (con BOM: "getProperty(...) must not be null").
  · storeFile con ruta ABSOLUTA y barras normales (C:/.../padelpulse.jks).
  · Si Gradle dice "Several environment variables ... Android Preferences folder", sobra
    ANDROID_PREFS_ROOT (deja solo ANDROID_USER_HOME).
- En Git Bash, desde RUTA_7.3.2:  bash tools/antes-de-compilar.sh
  No puede salir ningún FALLO. Tiene que decir "versionCode: movil 732, reloj 7320" y
  "versionName 7.3.2 en las dos apps". Con la clave copiada no debe salir ningún AVISO.
  Dame el final de la salida.

══════════ 3. COMPROBACIONES (solo mirar, no cambiar) ══════════
RELOJ (ventana 1: File > Open > RUTA_7.3.2\PadelPulse-WearOS; luego Sync Project with Gradle
Files; la primera vez descarga Compose 1.7.0 y Wear Compose 1.4.1, necesita internet):
 a) app\build.gradle.kts: versionCode = 7320, versionName = "7.3.2", y NO aparece
    "billingclient" (el reloj ya no lleva Play Billing).
 b) gradle\libs.versions.toml: composeBom = "2024.09.00", composeMaterial3 = "1.4.1",
    composeFoundation = "1.4.1".
 c) Existe app\src\main\java\padelpulseapp2\netlify\app\CrashLog.kt y MainActivity.kt tiene
    APP_VERSION = "7.3.2".
MÓVIL (ventana 2: File > Open > RUTA_7.3.2\PadelPulse-Movil; Sync Project with Gradle Files):
 d) mobile\build.gradle.kts: versionCode = 732, versionName = "7.3.2",
    admobAppId "ca-app-pub-4839497814812734~7043833060" en defaultConfig y el de prueba
    "ca-app-pub-3940256099942544~3347511713" solo en debug.
 e) mobile\src\main\assets\code.html contiene:
      const WEB_VERSION = '7.3.2';
      window.PPPremium = PPPremium;      (arreglo del muro de pago)
    y NO contiene el texto "Hold Saque".
 f) billing\PremiumBilling.kt contiene "CONNECT_STUCK_MS"; ads\AdsManager.kt contiene
    "CONSENT_RETRY_MS"; MainActivity.kt contiene "AdsManager.onReady" y APP_VERSION = "7.3.2".
Si algo de a) a f) no coincide, PARA y dime qué ves.

══════════ 4. COMPILAR (release, firmado) ══════════
En cada ventana: Build > Clean Project y después Build > Generate Signed App Bundle or APK >
Android App Bundle > release (con la clave de keystore.properties).
Dime la ruta exacta de cada uno. Lo normal:
  RUTA_7.3.2\PadelPulse-WearOS\app\build\outputs\bundle\release\app-release.aab
  RUTA_7.3.2\PadelPulse-Movil\mobile\build\outputs\bundle\release\mobile-release.aab
(Si Android Studio los deja en otra carpeta, usa el enlace "locate" del aviso final.)
Huella SHA1 de los dos, con el keytool en inglés (el español falla con
MissingFormatArgumentException):
  "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" "-Duser.language=en" sun.security.tools.keytool.Main -printcert -jarfile RUTA\app-release.aab
  (y lo mismo con mobile-release.aab)
Las dos tienen que ser 17:97:E9:54:40:CE:A3:89:07:BD:39:DE:98:30:8C:2E:DB:FC:77:D5.

══════════ 5. PRUEBA EN EL RELOJ (antes de subir, importante) ══════════
- En la ventana del RELOJ, con el reloj conectado: Run 'app' en el reloj.
  Si dice INSTALL_FAILED_UPDATE_INCOMPATIBLE o "signatures do not match", desinstala
  PadelPulse del reloj (Ajustes > Aplicaciones) y vuelve a Run.
- Dime: ¿abre? ¿llega al marcador? ¿suma puntos? Prueba también a DENEGAR los permisos que
  pida al abrir (actividad física y notificaciones) y a empezar un partido: no debe cerrarse.
- Si sale la pantalla "PadelPulse se cerró": foto o copia del texto, pulsa Continuar y dime
  si vuelve a cerrarse.
- Si se cierra: adb logcat -d -b crash > "%USERPROFILE%\Desktop\crash7320.txt" y dámelo.

══════════ 6. PRUEBA EN EL MÓVIL (opcional, 5 min) ══════════
- Móvil por USB. En la ventana del MÓVIL: Run 'mobile' (instala la versión debug, firmada con
  la misma clave, con anuncios de PRUEBA).
- MUY IMPORTANTE: si dice INSTALL_FAILED_UPDATE_INCOMPATIBLE o "signatures do not match",
  NO desinstales la app del móvil (se perdería el historial de partidos). Sáltate este paso
  y dilo.
- Comprueba y dime:
  · Pulsa "Suscribirte" o abre el muro: ¿sale el precio (1,19 €, 7 días gratis) solo, sin
    reiniciar la app? Espera hasta 1 minuto. NO completes la compra.
    Si sigue en "Cargando el precio de Google Play…" después de 1 minuto:
      adb logcat -d -s PadelPulseBilling BillingClient > "%USERPROFILE%\Desktop\pago732.txt"
  · Salud, sin haber jugado: "% Puntos" con "–" en los dos lados, y sin las filas Hold Saque,
    Break Conv., Breaks ni Eficiencia.
  · Juega un partido a 1 set hasta el final: sale el aviso de fin y el botón "Nueva partida",
    y se puede empezar otro.
  · Historial (sin Premium): sale el banner de prueba de Google abajo.

══════════ AL TERMINAR, DAME ══════════
1) crash7290.txt (o por qué no se pudo), 2) la salida final de antes-de-compilar.sh,
3) el resultado de a) a f), 4) las rutas de los dos .aab y sus dos SHA1,
5) lo que pasó en el reloj, 6) lo que pasó en el móvil (o por qué se saltó),
y pago732.txt / crash7320.txt si hicieron falta.
```
