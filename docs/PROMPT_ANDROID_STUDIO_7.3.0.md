# Prompt de Android Studio (Gemini) · ZIP de la 7.3.0

Del ZIP `PadelPulse-7.3.0-anuncios.zip` salen **dos AAB distintos**:
- **App 1 · Wear OS (reloj):** `PadelPulse-WearOS`, módulo `app`, versión **7.2.9 (7290)**.
- **App 2 · Móvil:** `PadelPulse-Movil`, módulo `mobile`, versión **7.3.0 (730)**.

Comparten applicationId y clave, para que se sincronicen.

```
Proyecto PadelPulse Live, en C:\PadelPulse\7.3.0\ (ZIP PadelPulse-7.3.0-anuncios.zip).
Hay DOS apps distintas con el mismo applicationId (padelpulseapp2.netlify.app). Se compilan por
separado y salen DOS AAB:
  · APP 1 = RELOJ WEAR OS  → carpeta PadelPulse-WearOS, módulo "app",    versión 7.2.9 (7290)
  · APP 2 = MÓVIL ANDROID  → carpeta PadelPulse-Movil,  módulo "mobile", versión 7.3.0 (730)
Las dos se firman con LA MISMA clave (padelpulse.jks) para que se sincronicen entre sí.
NO cambies código, ni el applicationId, ni el keystore. Si algo no compila, dime el error exacto
y no lo arregles por tu cuenta. No mezcles las dos: cada una en su propia ventana de
Android Studio.

══════════ 0. PREPARACIÓN (las dos) ══════════
- keystore.properties y padelpulse.jks tienen que estar dentro de PadelPulse-WearOS\ y dentro
  de PadelPulse-Movil\: el MISMO .jks en los dos. Si falta en alguno, PARA y avísame.
- Abre PadelPulse-WearOS en una ventana y PadelPulse-Movil en otra. En cada una:
  File > Sync Project with Gradle Files.
- En Git Bash, desde la carpeta del ZIP (en el PC de Edu:
  C:\Users\34620\AndroidStudioProjects\PADELPULSEMAYO2026 - RELOJ\PadelPulse-7.3.0-anuncios\):
  bash tools/antes-de-compilar.sh
  No puede salir ningún FALLO. Es normal el AVISO "el reloj va por detras (7290)": aun así se
  compilan LAS DOS apps, porque Play todavía no tiene el 7290.
- Trampas de Windows ya vistas (19 dic 2026):
  · keystore.properties tiene que ir en UTF-8 SIN BOM. PowerShell 5 con Set-Content -Encoding utf8
    mete el BOM, la primera clave deja de llamarse "storeFile" y Gradle falla con
    "getProperty(...) must not be null" en la línea 37.
  · storeFile con ruta ABSOLUTA y barras normales: Gradle la resuelve desde app\ o mobile\.
  · Si Gradle dice "Several environment variables ... Android Preferences folder", sobra la
    variable ANDROID_PREFS_ROOT (deja solo ANDROID_USER_HOME).
  · keytool en español falla con "MissingFormatArgumentException '%2$s'". Usa el inglés:
    "...\jbr\bin\java.exe" "-Duser.language=en" sun.security.tools.keytool.Main -printcert -jarfile RUTA.aab

══════════ 1. APP 1 · RELOJ WEAR OS (PadelPulse-WearOS, módulo "app") ══════════
Comprueba y dime el resultado de cada punto:
 a) build.gradle.kts: applicationId "padelpulseapp2.netlify.app", versionCode 7290,
    versionName "7.2.9", y debug y release con signingConfig "release".
 b) Dependencia com.android.billingclient:billing:8.0.0 (el reloj solo CONSULTA si hay Premium,
    no vende). NO debe tener play-services-ads (el reloj no lleva anuncios).
 c) AndroidManifest.xml:
    - <uses-feature android:name="android.hardware.type.watch" android:required="true" />
    - <uses-feature android:name="android.hardware.screen.portrait" android:required="false" />
    - SIN android:screenOrientation en ninguna activity
    - meta-data com.google.android.wearable.standalone = false
    - servicio de Wearable con android:pathPrefix="/padel"
 d) res/values/wear.xml anuncia la capacidad "padelpulse_watch".
 e) Estos archivos existen y compilan (son las funciones del reloj):
    - WatchPremium.kt: Premium pagado en el móvil vale en el reloj; además lo consulta en su
      propio Google Play.
    - PremiumLockScreen.kt: pantalla "Suscríbete en el móvil" con el botón "Abrir en el móvil".
    - PlayerHistory.kt: Historial > "Por jugador", con la lista y la ficha de cada jugador.
    - ScoreHaptics.kt: vibración distinta en punto, juego, set y fin de partido.
    - Cambios en PadelApp.kt, PagesAjustes.kt (fila "PadelPulse Premium"; 3 y 5 sets solo
      con Premium), WearListenerService.kt y MainActivity.kt (openPremiumOnPhone,
      recheckPremium).
 f) Build > Clean Project, y después Build > Generate Signed App Bundle > Android App Bundle >
    padelpulse.jks > release. Dime dónde queda el .aab del RELOJ (app-release.aab).

══════════ 2. APP 2 · MÓVIL (PadelPulse-Movil, módulo "mobile") ══════════
Comprueba y dime el resultado de cada punto:
 a) build.gradle.kts: applicationId "padelpulseapp2.netlify.app", versionCode 730,
    versionName "7.3.0", y debug y release con signingConfig "release".
 b) Dependencias:
    - com.android.billingclient:billing:8.0.0 (Premium)
    - com.google.android.gms:play-services-ads:23.6.0 (anuncios de la versión gratuita)
    - com.google.android.ump:user-messaging-platform:3.1.0 (consentimiento de anuncios en la UE)
 c) build.gradle.kts tiene manifestPlaceholders["admobAppId"] =
    "ca-app-pub-3940256099942544~3347511713" (ID DE PRUEBA de Google: déjalo así), y el
    AndroidManifest.xml tiene el meta-data com.google.android.gms.ads.APPLICATION_ID con
    ${admobAppId}.
 d) AndroidManifest.xml: servicio de Wearable con android:pathPrefix="/padel", y el enlace
    padelpulse://premium (además de auth y login).
 e) res/values/wear.xml anuncia la capacidad "padelpulse_phone".
 f) Estos archivos existen y compilan:
    - billing/PremiumBilling.kt: suscripción padelpulse_premium (plan monthly, oferta
      prueba-7-dias), con el precio siempre de Google Play.
    - ads/AdsManager.kt: anuncios solo para la versión gratuita (banner y pantalla completa) y
      el formulario de consentimiento.
    - MainActivity.kt, métodos del AndroidBridge:
      · vibratePattern, setImmersive y setScreenBrightness (marcador grande y vibraciones)
      · premiumStatus, premiumRefresh, premiumBuy, premiumManage y premiumToWatch (paywall)
      · adsStart, adsBanner, adsInterstitial, adsPrivacyRequired y adsPrivacyForm (anuncios)
 g) En assets/code.html (la pantalla del móvil) están estas piezas (busca el texto):
    - "const PPBoard" → MARCADOR GRANDE AL PONER EL MÓVIL EN HORIZONTAL, con quién saca, −,
      ORO, STB, micrófono, silencio, VOL+, brillo, candado y cerrar.
    - "const PaywallView" y "const PPPremium" → PAYWALL: logo, "7 días gratis · Después,
      0,99 € al mes" (precio de Google Play), "Sin anuncios" y "Seguir gratis · 1 set".
    - "const PPAds" → ANUNCIOS solo en la versión gratuita: banner en Historial y Salud y
      pantalla completa al acabar un partido. Nunca con Premium.
    - "const PPHaptics" → vibraciones por evento.
    - "function avisoReloj" → aviso de "Sincronizado con el reloj" en el Marcador.
    - "function subirHistorialPronto" → el historial de cada usuario se sube a su cuenta al
      acabar el partido.
    - WEB_VERSION = '7.3.0'.
 h) Build > Clean Project, y después Build > Generate Signed App Bundle > Android App Bundle >
    padelpulse.jks (el MISMO que el reloj) > release. Dime dónde queda el .aab del MÓVIL
    (mobile-release.aab).

══════════ 3. LAS DOS VAN FIRMADAS IGUAL (es lo que hace que se sincronicen) ══════════
  "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -printcert -jarfile RUTA\app-release.aab
  "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -printcert -jarfile RUTA\mobile-release.aab
Las dos huellas SHA1 tienen que ser IGUALES:
  17:97:E9:54:40:CE:A3:89:07:BD:39:DE:98:30:8C:2E:DB:FC:77:D5
Si no coinciden, PARA y dímelo.

══════════ 4. MANIFIESTOS FINALES (Build > Analyze APK > AndroidManifest.xml) ══════════
- RELOJ (app-release.aab): versionCode 7290; com.android.vending.BILLING; type.watch con
  required="true"; screen.portrait con required="false"; SIN AD_ID ni nada de anuncios.
- MÓVIL (mobile-release.aab): versionCode 730; com.android.vending.BILLING;
  com.google.android.gms.permission.AD_ID; meta-data de AdMob.

══════════ 5. PRUEBA RÁPIDA ANTES DE SUBIR (opcional) ══════════
- Desinstala PadelPulse del móvil Y del reloj.
- Run del módulo "app" en el reloj (depuración inalámbrica) y del módulo "mobile" en el móvil
  (USB).
- MÓVIL:
  · Al abrir sale el paywall con el logo y "Seguir gratis · 1 set".
  · Al girar el móvil en horizontal sale el marcador grande.
  · En Historial y Salud sale un banner de prueba ("Test Ad").
  · Al acabar un partido sale un anuncio de prueba a pantalla completa.
  · En Sincronización pone "El reloj responde".
- RELOJ:
  · Se juega a 1 set; 3 y 5 sets piden Premium.
  · Ajustes > "PadelPulse Premium" abre el paywall en el móvil.
- Así instaladas, Premium no se puede comprar: solo funciona desde Google Play (prueba
  interna). Sin Premium el marcador no se sincroniza entre móvil y reloj (es de Premium).

Al terminar, dame: el resultado de cada comprobación, las rutas de los dos .aab, las dos
huellas SHA1 y lo que hayas visto en la prueba rápida.
```

## Después, en Play Console (Cowork)
1. Pasos 6 a 9 de la parte 2 del prompt de Play Console: anuncios, ID de publicidad, público
   objetivo y seguridad de los datos.
2. Parte 1: suscripción, probadores, ficha y **prueba interna** con el **7290 del reloj** (en la
   pista de Wear OS si es aparte) y el **730 del móvil**. Nombre de la versión: 7.3.0.
3. Instalar las dos desde el enlace de la prueba interna (en el reloj, desde su propia Play
   Store), activar Premium con una cuenta de prueba de licencia y comprobar que sincronizan.

Antes de producción: cambiar los IDs de prueba de AdMob por los reales (los pongo yo).
