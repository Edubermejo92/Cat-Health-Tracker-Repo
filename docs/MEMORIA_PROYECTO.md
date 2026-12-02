# Memoria del proyecto: PadelPulse Live

Última actualización: 2 de diciembre de 2026.

## Qué es
- Dos apps con el **mismo applicationId** `padelpulseapp2.netlify.app` y una sola ficha en Play
  («PadelPulseLive Marcador pádel», cuenta de desarrollador EBLDigital):
  - **Reloj** (`PadelPulse-WearOS/`): Compose para Wear OS, con tile del marcador.
  - **Móvil** (`PadelPulse-Movil/`): WebView que carga `file:///android_asset/code.html`.
- Web oficial: `padelpulselive.netlify.app`. Se despliega desde la rama `main` del repo
  `Edubermejo92/padelpulse` (es el mismo `index.html` que el `code.html` del móvil).
- Backend: Supabase, proyecto «PadelPulse Live» (`fdlcdzlvvxqhzougcjwd`, plan gratuito). Tiene
  la Edge Function `delete-account`. Ver `docs/CUENTAS_SUPABASE.md`.
- Este repositorio y `Edubermejo92/cat-health-tracker-repo` tienen las mismas ramas y commits.
- Se compila en Windows con Android Studio (Gemini), con el keystore `padelpulse.jks`. El keystore
  y `keystore.properties` **nunca** se suben al repo.

## Regla de versiones (la comprueba `tools/antes-de-compilar.sh`)
- versionCode del reloj = versionCode del móvil × 10.
- El mismo versionName en las dos apps, en `APP_VERSION` (los dos `MainActivity.kt`) y en
  `WEB_VERSION` (`code.html`).
- Por eso el arreglo del 7260 va como **7.2.7 (727 / 7270)** y no como 7261: 7261 no cumple la regla.

## Historial de versiones
| Versión | Móvil / reloj | Dónde está | Estado en Play |
|---|---|---|---|
| 7.2.3 | 723 / 7230 | repo | publicada |
| 7.2.4 | 724 / 7240 | rama `claude/padelpulse-apps-coordination-dixwgy` | **rechazada el 14 nov**: capturas de Wear con marco, descripción sin el tile |
| 7.2.5 | 725 / 7250 | rama `claude/padelpulse-7.2.4-eliminar-cuenta` | nunca se subió |
| 7.2.6 | 726 / 7260 | **solo en el ordenador de Edu (no está en GitHub)**. Se abandona | **rechazada el 22 nov** (ver abajo) y bloqueada por `screen.portrait` |
| 7.2.7 | 727 / 7270 | rama `claude/padelpulse-7.2.4-eliminar-cuenta` (commit 2f28270) | pendiente de compilar y enviar |
| 7.2.8 | 728 / 7280 | rama `claude/padelpulse-7.2.8` | en desarrollo: marcador grande y vibraciones |

**Decisión del 2 dic:** el repositorio vuelve a ser la fuente de verdad. La 7.2.7 se hace desde la
7.2.5 del repo (más el arreglo de `screen.portrait` y las versiones), y lo que Gemini cambió en local
para la 7.2.6 se pierde. El aviso de saque del repo (centrado en −0.3 del radio, con el 70 % del
ancho y `FitText`) cabe en los relojes redondos.

## Bloqueo de la 7.2.6 (7260)
1. **Aviso de Play Console** al enviar: «android.hardware.screen.portrait afecta a los usuarios
   de Wearable».
   - Causa: `android:screenOrientation="portrait"` en el `<activity>` de `MainActivity` del reloj
     (`PadelPulse-WearOS/app/src/main/AndroidManifest.xml`; en la 7.2.5, línea 65).
   - Play convierte una orientación fija en la función obligatoria `screen.portrait`. Los relojes
     no la declaran, así que la app no se puede instalar en ningún Wear OS.
   - Comprobado en el AAB 7260 con `bundletool dump manifest`: `MainActivity` lleva
     `screenOrientation="1"`. La única `<uses-feature>` es `android.hardware.type.watch`
     (`required="true"`, correcto). Ninguna librería añade otras funciones obligatorias.
   - Permisos del 7260: INTERNET, WAKE_LOCK, VIBRATE, RECORD_AUDIO, ACTIVITY_RECOGNITION,
     BODY_SENSORS (máx. SDK 35), health.READ_HEART_RATE, POST_NOTIFICATIONS, FOREGROUND_SERVICE y
     FOREGROUND_SERVICE_HEALTH. Son los mismos de la 7.2.5: no hay nada nuevo que declarar.
   - **Arreglado en este repo (22 nov)**: se quitó `screenOrientation` y se añadió
     `<uses-feature android:name="android.hardware.screen.portrait" android:required="false" />`.
     El comprobador falla si vuelve a aparecer `android:screenOrientation` en el reloj.
2. **Correo de rechazo del 22 nov (versión 7260)**:
   - *Wear screenshots*: las capturas de la ficha siguen con el marco del reloj (correa y bisel).
     Tienen que ser capturas reales de la pantalla, 1:1, de 384 px o más, sin marco, texto ni fondo.
   - *Play listing description*: la descripción no menciona el **tile**.
   - *Watch shapes* (nuevo): en un reloj redondo, con la fuente por defecto, el aviso de saque
     «🎾 SACA · A (REVÉS)» sale arriba del todo, es más ancho que el círculo a esa altura, se
     corta por los lados y tapa la hora.
     - En la 7.2.5 del repo el aviso iba centrado en −0.3 del radio y con el 70 % del ancho. En la
       7.2.6 local se movió más arriba.
     - Arreglo: centrarlo hacia −0.25, con un ancho máximo del 62 % del diámetro y el texto con
       `FitText`.

## Supabase
- El plan gratuito pausa el proyecto tras 7 días casi sin consultas. Se pausó a mediados de
  noviembre (el último inicio de sesión fue el 27 de octubre) y Edu lo restauró el 17 de noviembre.
- Datos intactos tras restaurar: 4 usuarios con perfil y ajustes. Hay 0 partidos y 0 jugadores en
  la nube, igual que antes de la pausa.
- Mientras el proyecto está pausado, nadie puede registrarse ni iniciar sesión.

## Correo
- Los avisos de Google Play llegan a la cuenta personal de Gmail de Edu. El conector de Gmail de
  Claude está enlazado a esa cuenta desde el 22 de noviembre.

## 7.2.8 (rama `claude/padelpulse-7.2.8`)
- **Marcador grande** (móvil, tablet y web): es una capa `#pp-board` fuera de `#app`, en `code.html`
  (`PPBoard`).
  - Sale solo al girar el móvil en horizontal durante el partido (si el alto es de 540 px o menos),
    o con el botón «Marcador grande».
  - Al tocar una mitad se suma el punto; tiene deshacer y un candado.
  - En la app oculta las barras del sistema (`AndroidBridge.setImmersive`); en la web pide el
    wake lock.
  - Ajuste: «Marcador grande al girar» (`S.bigBoardAuto`).
- **Vibraciones por evento**: `PPHaptics` en el móvil y `ScoreHaptics.kt` en el reloj.
  - Comparan el marcador antes y después de cada cambio, así que cubren dedo, voz, corona y el
    otro dispositivo sin vibrar dos veces.
  - Patrones: punto 35–40 ms; punto que llega del otro dispositivo, suave; juego, dos toques;
    set, tres; fin, patrón largo; cambio de saque a mano, solo en el reloj.
  - Deshacer, restar y corregir no vibran.
  - Ajuste «Vibración» en los dos (`S.haptics`, `engine.hapticsEnabled`).
  - Puente nuevo en el móvil: `AndroidBridge.vibratePattern(csv, amplitud)`.
