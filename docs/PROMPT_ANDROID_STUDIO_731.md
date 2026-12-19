# Prompt de Android Studio (Gemini) · móvil 731 para producción

La 731 es la 730 con los IDs **reales** de AdMob. Solo cambian dos archivos del móvil; el reloj
no se toca (sigue el 7290 que ya está en Play). Se reutiliza la carpeta de la 7.3.0, que ya tiene
la clave copiada.

```
Vamos a generar el AAB del MÓVIL 731 (PadelPulse Live 7.3.0 con los anuncios reales).
Carpeta: C:\Users\34620\AndroidStudioProjects\PADELPULSEMAYO2026 - RELOJ\PadelPulse-7.3.0-anuncios\
NO toques el reloj (PadelPulse-WearOS), ni el keystore, ni keystore.properties, ni el
applicationId. No enseñes contraseñas.

1. Del ZIP PadelPulse-7.3.1-movil-731.zip copia SOLO estos dos archivos encima de los de la
   carpeta (sustituyéndolos):
   - PadelPulse-Movil\mobile\build.gradle.kts
   - PadelPulse-Movil\mobile\src\main\java\padelpulseapp2\netlify\app\ads\AdsManager.kt
   Y también tools\antes-de-compilar.sh y la carpeta docs\ (son documentación y el comprobador).
2. Comprueba y dime:
   - build.gradle.kts: versionCode = 731, versionName = "7.3.0",
     manifestPlaceholders["admobAppId"] = "ca-app-pub-4839497814812734~7043833060" en
     defaultConfig, y en buildTypes > debug el de prueba "ca-app-pub-3940256099942544~3347511713".
   - AdsManager.kt: BANNER_REAL = "ca-app-pub-4839497814812734/3142924537" e
     INTERSTITIAL_REAL = "ca-app-pub-4839497814812734/5128116164".
3. En Git Bash, desde la carpeta: bash tools/antes-de-compilar.sh. Ningún FALLO (el AVISO de que
   el reloj va por detrás es normal).
4. PadelPulse-Movil: Build > Clean Project y Build > Generate Signed App Bundle > release
   (o gradlew.bat clean bundleRelease con JAVA_HOME = el jbr de Android Studio y sin la
   variable ANDROID_PREFS_ROOT).
5. Firma: "...\jbr\bin\java.exe" "-Duser.language=en" sun.security.tools.keytool.Main
   -printcert -jarfile ...\mobile\build\outputs\bundle\release\mobile-release.aab
   El SHA1 tiene que ser 17:97:E9:54:40:CE:A3:89:07:BD:39:DE:98:30:8C:2E:DB:FC:77:D5.
6. Manifiesto fusionado de release
   (mobile\build\intermediates\merged_manifest\release\...\AndroidManifest.xml):
   versionCode 731 y com.google.android.gms.ads.APPLICATION_ID =
   ca-app-pub-4839497814812734~7043833060.
7. NO instales esta versión con Run en tu móvil para "ver los anuncios": la release enseña
   anuncios REALES. Para probar, Run usa la debug, que siempre lleva los de prueba.

Dame la ruta del mobile-release.aab, el SHA1 y el resultado de cada punto.
```

Después: pasar el AAB a Claude para revisarlo y usar `docs/PROMPT_COWORK_PRODUCCION_7.3.0.md`.
