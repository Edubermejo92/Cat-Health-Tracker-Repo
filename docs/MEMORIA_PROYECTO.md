# Memoria del proyecto: PadelPulse Live

Última actualización: 23 de diciembre de 2026.

## Qué es
- Dos apps con el **mismo applicationId** `padelpulseapp2.netlify.app` y una sola ficha en Play
  («PadelPulseLive Marcador pádel», cuenta de desarrollador EBLDigital):
  - **Reloj** (`PadelPulse-WearOS/`): Compose para Wear OS, con tile del marcador.
  - **Móvil** (`PadelPulse-Movil/`): WebView que carga `file:///android_asset/code.html`.
- Web oficial: `padelpulselive.netlify.app`. Se despliega desde la rama `main` del repo
  `Edubermejo92/padelpulse` (es el mismo `index.html` que el `code.html` del móvil).
- Backend: Supabase, proyecto «PadelPulse Live» (`fdlcdzlvvxqhzougcjwd`, plan gratuito). Tiene
  la Edge Function `delete-account`. Ver `docs/CUENTAS_SUPABASE.md`.
- Este repositorio (`Edubermejo92/Nuevo_repo`) se renombró en GitHub a
  `Edubermejo92/Cat-Health-Tracker-Repo` el 23 dic: es el mismo repo, y la URL antigua redirige.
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
| 7.2.9 / 7.3.0 / 7.3.1 | 731 / 7290 | rama `claude/padelpulse-7.3.0-anuncios` (commit a6e43c1) | **producción al 100 %** (dic). Fallos: muro «Cargando…», reloj se cierra al abrir, no se podía empezar partido nuevo |
| 7.3.2 | 732 / 7320 | carpeta `PadelPulse-7.3.2/`, rama `claude/padelpulse-7.3.2-compilar` | pendiente de compilar (`PadelPulse-7.3.2/LEEME_COMPILAR.md`) |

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

## 7.2.8 solo del móvil (rama `claude/padelpulse-7.2.8-movil`), 16 dic
- **Qué se publicó en la 7.2.7:** Edu compiló su proyecto local (7.2.6 subido a 727/7270), no el
  ZIP del repo. Diseño del móvil publicado: pestañas Marcador · Salud · Ajustes · Sincronización,
  el de la 7.2.4 (commit 07517df).
- **Decisión de Edu:** el móvil mantiene ese diseño y **el reloj se queda como está publicado**
  (7270). La 7.2.8 es **solo del móvil (728)**. El comprobador lo acepta: si el reloj va por detrás,
  da un aviso en lugar de un fallo.
- **Base:** el `code.html` de 07517df, con lo portado encima:
  - quién saca de los cuatro y desde qué lado;
  - el marcador grande con sus controles;
  - las vibraciones;
  - el aviso de sincronización;
  - la pestaña Historial.
  Lo que Gemini cambiara en local en el móvil y no esté en 07517df no está (Edu no ha pasado su ZIP).
- **Historial por usuario. Fallo encontrado el 16 dic:**
  - 0 partidos en la nube de 4 usuarios.
  - `toRow()` no mandaba `user_id`, y en `matches` esa columna es obligatoria y la exige la regla
    RLS: toda subida fallaba.
  - Además, el partido que terminaba en el reloj no se guardaba en el móvil (solo se enseñaba el
    resultado), y lo guardado no subía hasta la siguiente sincronización.
  - Arreglo en la nube (migración `matches_user_id_por_defecto`, aplicada el 16 dic):
    `user_id default auth.uid()` en `matches`, `players` y `settings`. Con eso la **7.2.7 publicada
    ya guarda**. Probado con un usuario de prueba dentro de una transacción deshecha.
  - Arreglo en la app (7.2.8):
    - `pushAll` manda `user_id`;
    - `applyState` guarda el partido acabado en el reloj;
    - `subirHistorialPronto()` lo sube al momento.
- **Sincronización:** con la 7.2.7, el móvil no recibe nada del reloj (sale «BUSCANDO…»).
  - Causa más probable: las dos apps no tienen la misma firma (una de Play y otra de Android
    Studio).
  - Pendiente de que Edu confirme de dónde instaló cada una.
  - La 7.2.8 lo explica en pantalla: aviso en el Marcador, y en Sincronización la tarjeta «El reloj
    no contesta» a los 45 s sin noticias del reloj.

## 7.2.9 · PadelPulse Premium (rama `claude/padelpulse-7.2.9-pagos`), 17 dic
- **Play:** suscripción `padelpulse_premium`, plan base `monthly` (0,99 €/mes) y oferta
  `prueba-7-dias` (7 días gratis). Librería `com.android.billingclient:billing:8.0.0` en las dos
  apps (la 7 deja de admitirse en 2026).
- **Móvil:**
  - `billing/PremiumBilling.kt`: conexión, precio, compra, confirmación (acknowledge) y caché de
    30 días en `pp_premium`.
  - Puente JS: `premiumStatus`, `premiumRefresh`, `premiumBuy`, `premiumManage` y
    `premiumToWatch`.
  - En `code.html`, `PPPremium` y `PaywallView`: el muro sustituye al Marcador y al marcador
    grande mientras no haya Premium. El resto de pestañas siguen abiertas.
  - La web no tiene puente, así que no cobra.
- **Reloj:**
  - `WatchPremium.kt` (regla `decide()`, probada en 9 casos) y `PremiumLockScreen.kt`.
  - Premium = Play del reloj dice que sí **o** el móvil dice que sí (`/padel/premium` o el campo
    `premium` de los ajustes).
  - Si solo se sabe una parte, manda lo guardado. Cuatro segundos de gracia al arrancar.
  - `padelpulse://premium` abre el muro en el móvil.
- **Seguridad:** la compra se valida en el dispositivo; falta la validación en servidor.
- No se pudo compilar aquí (no hay SDK de Android ni acceso a la Maven de Google). El código se
  revisó contra una imitación de la API de Billing 8.

### 7.2.9 · Freemium e historial por jugador (17 dic)
- **Gratis:**
  - Móvil: marcador grande a 1 set (`PPPremium.free`, `enforceFree()` en `render`).
  - Reloj: marcador a 1 set, sin sincronizar (`WatchPremium.allowed` corta `pushStateToPhone` y el
    estado y los comandos que llegan del móvil) y sin historial.
- **Premium:** 3 y 5 sets, sincronización, marcador normal, historial por jugador en el reloj y
  árbitro por voz.
- **Historial por jugador registrado** (los de la agenda):
  - el móvil los manda en `/padel/history` (`players` y `playersA`/`playersB` en cada partido);
  - el reloj los guarda en `CloudHistory.playersJson` y los enseña en Historial > «Por jugador»
    (`PlayerHistory.kt`).

## 7.3.0 · Anuncios en la versión gratuita (rama `claude/padelpulse-7.3.0-anuncios`), 17 dic
- Solo móvil (730). AdMob 23.6.0 + UMP 3.1.0 en `ads/AdsManager.kt`, con los **identificadores de
  prueba** de Google.
- Banner solo en Historial y Salud; pantalla completa al acabar un partido gratis (como mucho cada
  4 min).
- Solo cuando Play confirma que no hay Premium; con Premium, ninguno.
- El reloj y la web, sin anuncios. Pasos para producción en `docs/DECISIONES_7.3.0.md`.

## 7.3.2 · Arreglos de lo publicado (carpeta `PadelPulse-7.3.2/`), 23 dic
- Se compila desde la carpeta **`PadelPulse-7.3.2/`**, que tiene los dos proyectos (cada uno se
  abre por separado) y `tools/`. Las carpetas `PadelPulse-Movil` y `PadelPulse-WearOS` de la raíz
  quedan como copia de seguridad. Pasos en `PadelPulse-7.3.2/LEEME_COMPILAR.md`. Rama:
  `claude/padelpulse-7.3.2-compilar`.
- **Marcador en vertical (code.html, solo CSS + la clase `ppb-over`):**
  - Marcador grande: A + centro + B sumaban ~830 px y la pareja B quedaba cortada en móviles de
    640-800 px. Los puntos van con `calc((100dvh - 450px)/1.8)`, herramientas en 5 columnas y
    SET/sets/reloj en una línea. Con el partido acabado, `#pp-board.ppb-over` encoge los puntos.
  - Marcador normal: necesitaba ~665 px y había 450-630. Reglas `max-height` 820/740/660 en
    vertical y `.dk-main` con scroll como red. Clases nuevas: `dk-health`, `dk-name-btn`,
    `dk-serve`, `dk-aviso(-info)`, `dk-big-btn`, `dk-pills`.
  - Gemini rompió `code.html` con `-replace` de PowerShell: **no dejarle editar ese archivo**.
- **Causa del muro «Cargando el precio de Google Play…» (731):**
  - El móvil avisa a la web con `evalJs("if(window.PPPremium) PPPremium.onNative(...)")`.
  - En `code.html`, `PPPremium` es un `const`, y un `const` **no** queda en `window`, así que el
    aviso no hacía nada.
  - La web solo leía el estado una vez, al arrancar. Si Google Play contestaba después, el precio
    no se pintaba nunca: eso explica «pasa a ratos y a veces no se recupera».
  - Lo mismo pasaba con el Premium recién comprado, con los anuncios (que esperan a saber que no
    hay Premium) y con el inicio de sesión por enlace del correo (`Auth`).
  - Arreglo: `window.PPPremium = PPPremium; window.PPAds = PPAds; window.Auth = Auth;`, como
    ya tenía `PPSync`.
  - **Regla:** cualquier objeto al que llame el nativo con `if(window.X)` tiene que estar en
    `window`. Las `function` sí quedan; `const` y `let`, no.
- `PremiumBilling.kt` es el que escribió Edu:
  - Si la conexión no contesta en 6 s, abre otra; si la primera contesta tarde, la aprovecha.
  - Vuelve a pedir el precio a los 2, 6, 12, 20 (cliente nuevo), 35 y 65 s, y luego en cada
    vuelta a la app.
  - Revisado con una simulación de 7 casos: sin fallos.
- Anuncios (`AdsManager.kt`):
  - Si falla, la consulta del consentimiento se reintenta a los 5, 15 y 30 s, y al volver a la
    app.
  - Nunca se piden anuncios sin `canRequestAds()`.
  - Al arrancar el SDK, la web llama a `PPAds.sync()`: el banner sale aunque ya estés en
    Historial o Salud.
- Estadísticas:
  - Fuera Hold Saque, Break Conv., Breaks, Eficiencia e Índice Rendim. Eran estimaciones: el
    partido no guarda quién sacó cada juego.
  - Sin puntos, «% Puntos» es «–».
  - `statRow` acepta valores sin número: barras iguales y ningún lado resaltado.
- Reloj 7320 (sin cambios en esta carpeta):
  - Sin Play Billing.
  - Compose 1.7.0 y Wear Compose 1.4.1.
  - `CrashLog`: si se cierra, al abrir de nuevo enseña el error.
  - Revisado el arranque con permisos denegados:
    - el servicio «health» solo arranca con ACTIVITY_RECOGNITION (o BODY_SENSORS hasta API 35);
    - los sensores miran el permiso;
    - Health Services y Wearable van protegidos.
  - Sin el error real de la 7290, la causa no está confirmada.
- Lección de entorno: en este entorno de Claude no hay Android SDK. Nada de esto está
  compilado hasta que Edu lo compile.
