# Prompt de Android Studio (Gemini) · móvil 731 para producción

La 731 es la 730 con los IDs **reales** de AdMob. Se hace **en la misma carpeta de la 7.3.0** (la
que generó el 730 y ya tiene la clave), editando a mano solo dos archivos del móvil. Sin ZIP. El
reloj no se toca (sigue el 7290 que ya está en Play).

```
Vamos a generar el AAB del MÓVIL 731 (PadelPulse Live 7.3.0 con los anuncios reales), en la MISMA
carpeta donde se compiló el 730:
C:\Users\34620\AndroidStudioProjects\PADELPULSEMAYO2026 - RELOJ\PadelPulse-7.3.0-anuncios\
NO toques el reloj (PadelPulse-WearOS), ni el keystore, ni keystore.properties, ni el
applicationId. No enseñes contraseñas. Solo se editan los dos archivos de abajo.

1. PadelPulse-Movil\mobile\build.gradle.kts
   a) En defaultConfig cambia:
        versionCode = 730   →   versionCode = 731
      (versionName se queda "7.3.0")
   b) En defaultConfig cambia la línea del ID de la app de AdMob por el REAL:
        manifestPlaceholders["admobAppId"] = "ca-app-pub-4839497814812734~7043833060"
   c) En buildTypes > debug { ... } añade, debajo de la línea de signingConfig:
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
      (así "Run" desde Android Studio sigue usando el ID DE PRUEBA de Google)
   No toques buildTypes > release.

2. PadelPulse-Movil\mobile\src\main\java\padelpulseapp2\netlify\app\ads\AdsManager.kt
   a) Añade el import:  import android.content.pm.ApplicationInfo
   b) Sustituye las dos constantes BANNER_UNIT e INTERSTITIAL_UNIT por esto:
        // Reales (AdMob, app ca-app-pub-4839497814812734~7043833060)
        private const val BANNER_REAL = "ca-app-pub-4839497814812734/3142924537"        // PadelPulse banner
        private const val INTERSTITIAL_REAL = "ca-app-pub-4839497814812734/5128116164"  // PadelPulse fin de partido
        // De prueba de Google (solo en la build debug)
        private const val BANNER_TEST = "ca-app-pub-3940256099942544/9214589741"
        private const val INTERSTITIAL_TEST = "ca-app-pub-3940256099942544/1033173712"

        private fun isDebug(activity: Activity) =
            (activity.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        private fun bannerUnit(activity: Activity) = if (isDebug(activity)) BANNER_TEST else BANNER_REAL
        private fun interstitialUnit(activity: Activity) =
            if (isDebug(activity)) INTERSTITIAL_TEST else INTERSTITIAL_REAL
   c) Donde se usaba BANNER_UNIT:        v.adUnitId = bannerUnit(activity)
      Donde se usaba INTERSTITIAL_UNIT:  InterstitialAd.load(activity, interstitialUnit(activity), ...
   d) Busca en todo el proyecto del móvil "BANNER_UNIT" e "INTERSTITIAL_UNIT": no debe quedar
      ninguno. Si aparecen en otro archivo, PARA y dímelo antes de cambiar nada más.

3. Compila: PadelPulse-Movil > Build > Clean Project y Build > Generate Signed App Bundle >
   release (o gradlew.bat clean bundleRelease con JAVA_HOME = el jbr de Android Studio y sin la
   variable ANDROID_PREFS_ROOT). Si hay errores de compilación, cópiamelos tal cual.

4. Firma: "...\jbr\bin\java.exe" "-Duser.language=en" sun.security.tools.keytool.Main
   -printcert -jarfile ...\mobile\build\outputs\bundle\release\mobile-release.aab
   El SHA1 tiene que ser 17:97:E9:54:40:CE:A3:89:07:BD:39:DE:98:30:8C:2E:DB:FC:77:D5.

5. Manifiesto fusionado de release
   (mobile\build\intermediates\merged_manifest\release\...\AndroidManifest.xml):
   versionCode 731 y com.google.android.gms.ads.APPLICATION_ID =
   ca-app-pub-4839497814812734~7043833060.

6. NO instales esta versión con Run en tu móvil para "ver los anuncios": la release enseña
   anuncios REALES. Para probar, Run usa la debug, que siempre lleva los de prueba.

Dame la ruta del mobile-release.aab, el SHA1 y el resultado de cada punto.
```

Después: pasar el AAB a Claude para revisarlo y sustituir el 730 por el 731 en producción.
