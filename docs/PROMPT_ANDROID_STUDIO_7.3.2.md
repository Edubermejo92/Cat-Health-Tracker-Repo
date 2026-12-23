# Prompt de Android Studio (Gemini) · ZIP de la 7.3.2 (arreglos)

Del ZIP `PadelPulse-7.3.2-arreglos.zip` salen **dos AAB**, y esta vez hay que subir **los dos**:
- **App 1 · Wear OS (reloj):** `PadelPulse-WearOS`, módulo `app`, versión **7.3.2 (7320)**.
- **App 2 · Móvil:** `PadelPulse-Movil`, módulo `mobile`, versión **7.3.2 (732)**.

Qué arregla: `docs/DECISIONES_7.3.2.md`.

```
Proyecto PadelPulse Live 7.3.2 (arreglos de la 7.3.0 publicada).
Carpeta NUEVA: C:\Users\34620\AndroidStudioProjects\PADELPULSEMAYO2026 - RELOJ\PadelPulse-7.3.2-arreglos\
(descomprime ahí PadelPulse-7.3.2-arreglos.zip).
Hay DOS apps distintas con el mismo applicationId (padelpulseapp2.netlify.app). Salen DOS AAB:
  · APP 1 = RELOJ WEAR OS → carpeta PadelPulse-WearOS, módulo "app",    versión 7.3.2 (7320)
  · APP 2 = MÓVIL ANDROID → carpeta PadelPulse-Movil,  módulo "mobile", versión 7.3.2 (732)
Las dos se firman con LA MISMA clave (padelpulse.jks) para que se sincronicen.
NO cambies código, ni el applicationId, ni el keystore. Si algo no compila, dame el error
exacto (archivo, línea y mensaje) y no lo arregles por tu cuenta. No enseñes contraseñas.
Cada app en su propia ventana de Android Studio.

══════════ 1. ANTES DE NADA: EL ERROR DEL RELOJ 7290 (si se puede, 10 minutos) ══════════
El reloj 7290 instalado desde Google Play se cierra al abrirlo. Necesito el error exacto.
- En el reloj: Ajustes > Sistema > Información (en Galaxy Watch: Ajustes > Acerca del reloj >
  Información de software) y toca 7 veces "Número de compilación" (o "Versión de software").
  Luego Opciones de desarrollador: activa "Depuración ADB" y "Depuración inalámbrica".
  Reloj y PC en la MISMA wifi.
- Android Studio > Device Manager > "Pair Devices Using Wi-Fi" > "Pair using pairing code"
  (en el reloj: Depuración inalámbrica > Vincular nuevo dispositivo). Si no aparece, en una
  terminal:
    "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" pair IP:PUERTO CODIGO
    "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" connect IP:PUERTO_DE_DEPURACION
- Con el reloj conectado:
    adb devices                      (tiene que salir el reloj)
    adb logcat -c
    (abre PadelPulse en el reloj y espera a que se cierre)
    adb logcat -d -b crash > "%USERPROFILE%\Desktop\crash7290.txt"
  Dame el contenido de crash7290.txt entero. Si no consigues conectar el reloj en 10 minutos,
  sáltate este paso y dilo.

══════════ 2. PREPARACIÓN (las dos) ══════════
- Copia keystore.properties y padelpulse.jks desde la carpeta de la 7.3.0
  (...\PadelPulse-7.3.0-anuncios\PadelPulse-WearOS\ y ...\PadelPulse-Movil\) a las mismas
  carpetas de la 7.3.2. El MISMO .jks en los dos. Si storeFile es una ruta absoluta que sigue
  existiendo, no la cambies.
- Trampas de Windows ya vistas:
  · keystore.properties en UTF-8 SIN BOM (con BOM: "getProperty(...) must not be null").
  · storeFile con ruta ABSOLUTA y barras normales.
  · Si Gradle dice "Several environment variables ... Android Preferences folder", sobra
    ANDROID_PREFS_ROOT (deja solo ANDROID_USER_HOME).
  · keytool en español falla con "MissingFormatArgumentException": usa
    "...\jbr\bin\java.exe" "-Duser.language=en" sun.security.tools.keytool.Main -printcert -jarfile RUTA.aab
- Abre PadelPulse-WearOS en una ventana y PadelPulse-Movil en otra; en cada una
  File > Sync Project with Gradle Files. El RELOJ descargará librerías nuevas (Compose 1.7.0 y
  Wear Compose 1.4.1): necesita internet la primera vez.
- En Git Bash, desde la carpeta de la 7.3.2: bash tools/antes-de-compilar.sh
  No puede salir ningún FALLO. Debe decir "versionCode: movil 732, reloj 7320" y
  "versionName 7.3.2 en las dos apps". Los AVISOS de tailwind o de keystore (si ya copiaste
  la clave, no debería salir) no paran.

══════════ 3. COMPROBACIONES Y COMPILACIÓN ══════════
APP 1 · RELOJ (PadelPulse-WearOS):
 a) build.gradle.kts: versionCode 7320, versionName "7.3.2", signingConfig "release" en debug y
    release, y SIN com.android.billingclient (en la 7.3.2 el reloj ya no lleva Play Billing).
 b) gradle\libs.versions.toml: composeBom = "2024.09.00", composeMaterial3 = "1.4.1",
    composeFoundation = "1.4.1".
 c) Existen CrashLog.kt (registro de cierres y pantalla "PadelPulse se cerró") y
    WatchPremium.kt sin BillingClient. MainActivity.kt: APP_VERSION = "7.3.2".
 d) Build > Clean Project y Build > Generate Signed App Bundle > release.
    Dime la ruta de app-release.aab.
APP 2 · MÓVIL (PadelPulse-Movil):
 e) build.gradle.kts: versionCode 732, versionName "7.3.2", admobAppId real
    "ca-app-pub-4839497814812734~7043833060" en defaultConfig y el de prueba en debug.
 f) assets/code.html: WEB_VERSION = '7.3.2' y estos textos: "endBlock(" (botón Nueva partida del
    marcador grande), "problema(st)" (motivos del muro de pago) y "premiumToWatch" en el
    saludo del reloj.
 g) billing/PremiumBilling.kt tiene "errorCode". MainActivity.kt: APP_VERSION = "7.3.2".
 h) Build > Clean Project y Build > Generate Signed App Bundle > release.
    Dime la ruta de mobile-release.aab.
LAS DOS: SHA1 de cada AAB con el keytool en inglés. Tienen que ser IGUALES:
  17:97:E9:54:40:CE:A3:89:07:BD:39:DE:98:30:8C:2E:DB:FC:77:D5

══════════ 4. PRUEBA EN EL RELOJ ANTES DE SUBIR (importante) ══════════
Es la única forma de saber que el reloj ya abre antes de mandarlo a Play.
- Con el reloj conectado (paso 1), en la ventana de PadelPulse-WearOS: Run 'app' en el reloj.
  Si dice INSTALL_FAILED_UPDATE_INCOMPATIBLE o "signatures do not match", desinstala antes
  PadelPulse del reloj (Ajustes > Aplicaciones) y vuelve a Run.
- Dime: ¿abre la app? ¿llega al marcador? ¿puedes sumar puntos y empezar partido nuevo?
- Si en vez del marcador sale la pantalla "PadelPulse se cerró", haz una foto o copia el
  texto: ahí está el error de la vez anterior. Pulsa Continuar y dime si vuelve a cerrarse.
- Si se cierra: adb logcat -d -b crash > "%USERPROFILE%\Desktop\crash7320.txt" y dame el texto.
- Después puedes dejarla o desinstalarla: cuando Play publique la 7320, se instala la buena.
  Si al reinstalar desde Play no deja, desinstala antes la de Android Studio.

Al terminar, dame: crash7290.txt (o por qué no se pudo), el resultado de cada comprobación, las
rutas de los dos .aab, las dos huellas SHA1 y lo que pasó en la prueba del reloj.
```

## Después
1. Pasar los dos AAB a Claude para revisarlos.
2. Cowork: `docs/PROMPT_COWORK_7.3.2.md`. Primero va a **prueba interna**, se prueba en el
   móvil y el reloj de Edu, y después a producción.
