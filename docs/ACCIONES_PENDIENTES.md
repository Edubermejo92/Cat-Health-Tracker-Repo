# Acciones pendientes: PadelPulse Live

Última actualización: 23 de diciembre de 2026. Los prompts están en `docs/PROMPTS_7.2.7.md`.

## 0000. 7.3.2 · Arreglos de la 7.3.0 publicada (móvil 732, reloj 7320), 23 dic
Detalle en `docs/DECISIONES_7.3.2.md`. Se suben **las dos** apps.

**23 dic, tarde: se compila desde la carpeta `PadelPulse-7.3.2/`** (rama
`claude/padelpulse-7.3.2-compilar`) con `PadelPulse-7.3.2/LEEME_COMPILAR.md`. Lleva todo lo de
abajo más los arreglos siguientes. La opción B de `docs/PROMPT_ANDROID_STUDIO_7.3.2.md` (copiar
archivos sueltos) ya **no** vale: le faltan.
- [x] Muro de pago: la web no recibía el precio si Google Play contestaba después de abrirse.
      Faltaba `window.PPPremium`; ver la memoria.
- [x] `PremiumBilling.kt` de Edu puesto tal cual: otra conexión a los 6 s y reintentos.
- [x] Anuncios: reintento del consentimiento (5, 15 y 30 s, y al volver a la app),
      `canRequestAds()` siempre y el banner al arrancar el SDK.
- [x] Estadísticas: fuera las 4 filas estimadas (y el Índice Rendim. del historial), y
      «% Puntos» con «–» si no hay puntos.
- [x] Reloj: revisado el arranque con permisos denegados; sin fallos claros que arreglar.
- [ ] Edu (Gemini, prompt `docs/PROMPT_ANDROID_STUDIO_7.3.2_CARPETA.md`): copiar
      `keystore.properties` a los dos proyectos de `PadelPulse-7.3.2/`, compilar
      `mobile-release.aab` y `app-release.aab` y comprobar la SHA1 (17:97:E9:…:77:D5).
- [ ] Edu: Run de la 7320 en el reloj antes de subirla (¿abre? ¿llega al marcador?).
- [ ] Probar el muro con un probador de licencias: el precio tiene que salir solo, sin
      reiniciar la app. Si no, `adb logcat -d -s PadelPulseBilling BillingClient > pago732.txt`.
- [ ] Web (`web/index.html`, Netlify): no lleva estos cambios de estadísticas. Pasarlos con
      `tools/sync-web.sh` cuando se quiera, desde la raíz.
- [x] Móvil: el muro de pago ya no se queda «pensando» y dice por qué no hay pago. En el marcador
      grande, botón «Nueva partida» al acabar; el aviso de fin de partido sale encima.
- [x] Reloj: las librerías de la 7260 (Compose 1.7.0 y Wear Compose 1.4.1), sin Play Billing, y
      pantalla con el error si se cierra.
- [x] 23 dic, Cowork prompt A (solo mirar):
      - suscripción **existe y activa** (monthly 1,19 € con IVA, prueba-7-dias);
      - sin probadores de licencia;
      - Android vitals sin datos todavía;
      - 731 y 7290 al 100 % en producción. La versión anterior del reloj era la **7270**.
- [ ] Edu: escribir a Cowork «DETÉN EL RELOJ» (se puede aunque esté al 100 %: Play vuelve a
      dar la 7270 a quien no tenga la 7290). Se deshace con «Reanudar lanzamiento».
- [ ] Gemini: Logcat `PadelPulseBilling` del 731 en el móvil (paso 1b) y, si se puede, el
      error del reloj 7290 (paso 1).
- [ ] Cowork, prompt B, paso 0: probador de licencias con la cuenta del móvil de Edu.
- [ ] Edu: compilar 732 y 7320 con `docs/PROMPT_ANDROID_STUDIO_7.3.2.md` y **probar la 7320 en el
      reloj** con Run antes de subirla. Pasar los dos AAB a Claude.
- [ ] Cowork, prompt B: prueba interna → probar en el móvil y el reloj → producción (solo con
      «ENVÍA A PRODUCCIÓN»).
- [ ] Si llega la pila del fallo de la 7290, Claude confirma la causa.

## 000. 7.3.0 · Anuncios solo en la versión gratuita (rama `claude/padelpulse-7.3.0-anuncios`)
Solo móvil (730); el reloj se queda en 7290. Se publica **después** de aprobar la 7.2.9.
Detalle en `docs/DECISIONES_7.3.0.md`.
- [x] Código: AdMob y consentimiento UMP. Banner en Historial y Salud; pantalla completa al acabar
      un partido gratis (como mucho cada 4 min); nada con Premium. «Sin anuncios» en el muro.
- [x] 19 dic: Gemini compiló los dos AAB desde el ZIP de la 7.3.0: reloj `app-release.aab`
      (7290) y móvil `mobile-release.aab` (730). Los dos firmados con SHA1 17:97:E9:…:77:D5;
      reloj sin AD_ID y con screen.portrait opcional; móvil con AD_ID y el ID DE PRUEBA de
      AdMob. Valen para la **prueba interna**, NO para producción (falta el ID real de AdMob).
- [ ] 19 dic: Cowork vio que la suscripción **padelpulse_premium NO existe** en Play Console y
      que faltan las declaraciones de anuncios. Orden: AAB en prueba interna (borrador) →
      crear suscripción (IDs exactos: padelpulse_premium / monthly / prueba-7-dias) →
      declaraciones → lanzar prueba interna → probar → móvil 731 con IDs reales → producción.
- [ ] Cowork: subir los dos a prueba interna (reloj en la pista de Wear OS) y probar en los
      dispositivos que sincronizan con Premium de una cuenta de prueba de licencia.
- [x] 19 dic: app y dos bloques creados en AdMob (IDs en `docs/DECISIONES_7.3.0.md`).
- [x] 19 dic: móvil **731** con los IDs reales en release (debug, siempre de prueba).
      Prompt: `docs/PROMPT_ANDROID_STUDIO_731.md`.
- [x] 19 dic: política de privacidad con AdMob publicada.
- [ ] Edu/Cowork: app-ads.txt en padelpulselive.com (fragmento de Code Snippets) y «Buscar
      actualizaciones» en AdMob.
- [ ] Edu: dar de alta su móvil como dispositivo de prueba en AdMob antes de instalar la 731.
- [ ] Play Console: «Contiene anuncios», seguridad de los datos (ID de publicidad) y declaración
      del ID de publicidad.

## 00. PadelPulse Premium (7.2.9, rama `claude/padelpulse-7.2.9-pagos`), 17 dic
Incluye todo lo de la 7.2.8 del móvil; el reloj incluye las vibraciones. Prompts en
`docs/PROMPTS_7.2.9_PREMIUM.md`.
- [x] Código: Play Billing 8 en el móvil (muro antes del marcador, precio de Play) y en el reloj
      (bloqueo; un pago en el móvil vale para los dos).
- [x] Edu: compilar los AAB. Superado: se suben directamente la 730 del móvil y la 7290 del
      reloj (ver la 7.3.0).
- [ ] Play Console (Cowork): revisar la suscripción y la oferta, probadores de licencia y subir a
      **prueba interna**. No a producción.
- [ ] Probar el pago con una cuenta de prueba de licencia, la cancelación y el reloj.
- [x] 17 dic: decisiones tomadas (ver `docs/DECISIONES_7.2.9.md`). La web sigue gratis, con un
      aviso que lleva a la app.
- [x] 17 dic: política de privacidad actualizada y publicada (Premium y Google Play como pago).
- [ ] Ficha de Play: descripción nueva con el tile y Premium (texto en `docs/DECISIONES_7.2.9.md`,
      lo pone Cowork con el prompt B).
- [ ] Más adelante: verificar las compras en servidor (API de Google Play Developer y
      notificaciones RTDN).

## 0. Ahora (16 dic)
- [ ] **Edu: averiguar de dónde viene cada app.**
  - En la Play Store del reloj, ¿qué sale en PadelPulse?
  - En el móvil, Detalles de la app: ¿«Instalada desde Google Play»?
  - Si no coinciden, reinstalar la del reloj desde su Play Store.
- [ ] **Edu: compilar la 7.2.8 del móvil** (728) desde `PadelPulse-7.2.8-movil.zip`
      (`docs/PROMPTS_7.2.8_MOVIL.md`). **El reloj no se compila.**
- [ ] Pasar el AAB a Claude para revisarlo, subirlo a Play (solo el móvil) y enviarlo a revisión.
- [ ] Publicar la web 7.2.8 cuando salga la app.
- [x] 16 dic: la nube guarda los partidos sin `user_id` (valor por defecto `auth.uid()`). La 7.2.7
      publicada ya sube el historial.

## 1. Versión 7.2.7 (móvil 727, reloj 7270), desde el repo
Decidido el 2 dic: se hace desde la 7.2.5 del repo, no desde la 7.2.6 local.
- [x] Código listo en la rama `claude/padelpulse-7.2.4-eliminar-cuenta`:
  - reloj sin `screenOrientation` y con `screen.portrait` opcional;
  - versiones 7.2.7 en los dos módulos, en `APP_VERSION` y en `WEB_VERSION`;
  - `tools/antes-de-compilar.sh` sin ningún FALLO.
- [ ] **Edu:** abrir esa rama (o el ZIP de entrega) en Android Studio y generar los **dos AAB
      firmados con `padelpulse.jks`**. Prompt en `docs/PROMPTS_7.2.7.md`.
- [ ] Pasarle los dos AAB a Claude para revisar el manifiesto y las versiones.
- [ ] Probar en los emuladores «Wear OS Large Round» y «Small Round», con fuente normal y grande:
      no se puede cortar ningún texto ni botón.

## 2. Ficha de Google Play
- [ ] Sustituir las capturas de Wear OS por capturas reales del emulador o del reloj: 1:1, de
      384 px o más, sin marco, sin texto y sin fondo añadido.
- [ ] Añadir el párrafo del tile a la descripción completa, en todos los idiomas de la ficha.

## 3. Release en Play Console
- [ ] En cada pista donde estén el 726 y el 7260 (producción del móvil y de Wear OS): dejar el
      726 y el 7260 en «No incluido» y añadir el 727 y el 7270.
- [ ] Notas de la versión y «Enviar a revisión».

## 4. Supabase
- [ ] Evitar otra pausa por inactividad. La opción recomendada es una tarea programada diaria de
      GitHub en `Edubermejo92/padelpulse` que haga una consulta de solo lectura. La alternativa es
      el plan Pro (25 $/mes).

## 5. Funciones nuevas (ideas de la competencia, con diseño y textos propios)
Se hacen después de que Play apruebe la 7.2.7, y siempre sobre el código real subido a GitHub
(rama `padelpulse-7.2.7` o posterior).

Regla: copiamos **funciones**, no el aspecto. Nada de su nombre, textos, iconos, estructura de
pantallas idéntica ni su catálogo de palas: Google Play rechaza las apps que imitan a otras.

### 7.2.8 · «En pista» (móvil 728, reloj 7280), rama `claude/padelpulse-7.2.8`
Primera tanda hecha el 2 dic: marcador grande y vibraciones. Se compila después de que Play apruebe
la 7.2.7.
- [x] **Marcador grande** en horizontal (móvil) y en tablet, también en la web.
  - A pantalla completa y con la pantalla siempre encendida.
  - Puntos enormes, juegos y sets, nombres, pelota en quien saca y desde qué lado, reloj y aviso
    de súper tie-break.
  - Cada mitad mirando a una pareja.
  - Zonas grandes para marcar y botón de deshacer.
  - Se sincroniza con el reloj con el protocolo actual.
- [x] **Vibraciones distintas** según el evento: punto, juego, set, fin de partido y cambio de
      saque. Un toque suave cuando el punto llega del otro dispositivo. Interruptor en Ajustes
      del reloj y del móvil.
- [ ] **Partidas guardadas**:
  - Estándar, Punto de oro, Súper tie-break y Un set.
  - **Americano** a X puntos con saque 1‑2‑2.
  - **Partido por tiempo**: 15, 30, 60 minutos o a medida.
- [ ] **Temporizadores** sincronizados entre reloj y móvil:
  - entre puntos (15, 20 o 25 s);
  - cambio de lado (1, 1:30 o 2 min);
  - fin de set;
  - calentamiento (2, 3 o 5 min).
- [ ] **Aviso de cambio de lado** a pantalla completa en el reloj, con vibración.
- [ ] Reloj: **tocar en cualquier sitio** (1 toque pareja A, 2 toques pareja B, 3 toques deshacer)
      como forma de marcar opcional, además de los botones y la corona.

### 7.2.9 · «Compartir»
- [ ] **Marcador en directo en cualquier navegador** con una clave o un QR (Supabase Realtime).
- [ ] **Unirse a un partido** desde otro reloj o móvil con un código o QR.
- [ ] **Locutor**: la app canta el marcador en voz alta (móvil o altavoz Bluetooth).
- [ ] **Lugar del partido** en el historial, y estadísticas ampliadas: % de victorias, racha y
      minutos jugados.

### 7.3.0 · «Cuenta y comunidad»
- [ ] **Acceso con Google** en la app:
  - Credential Manager en el móvil y `signInWithIdToken` de Supabase;
  - en la web, la redirección normal de Supabase.
  - Hace falta:
    - un cliente Web para Supabase, con la redirección
      `https://fdlcdzlvvxqhzougcjwd.supabase.co/auth/v1/callback`;
    - dos clientes Android para `padelpulseapp2.netlify.app`: uno con el SHA-1 de subida
      `17:97:E9:54:40:CE:A3:89:07:BD:39:DE:98:30:8C:2E:DB:FC:77:D5` y otro con el SHA-1 de la
      firma de Play.
  - Actualizar la política de privacidad.
- [ ] **@usuario** y perfil: lado de la pista, mano dominante y país.
- [ ] **Asistente inicial**:
  - dispositivos;
  - posiciones en la pista;
  - opciones del reloj;
  - temporizadores;
  - formas de marcar.
- [ ] **Material** (pala, pelotas, zapatillas, overgrip) con desgaste. Sin catálogo de marcas
      ajeno: texto libre o una lista propia corta.
- [ ] **Próximos partidos**.

### Más adelante o descartado por ahora
- [ ] Comunidad: buscar jugadores, seguir y ver sus partidos.
- [ ] Pista habitual con mapa de clubes.
- [ ] Strava.
- [-] Emisión a YouTube o Twitch con marcador superpuesto, app para Garmin y botón Bluetooth:
      demasiado trabajo para lo que aportan ahora.

## Hecho
- [x] 2 dic: 7.2.7 lista desde el repo (727/7270).
- [x] 2 dic: 7.2.8, primera tanda (marcador grande y vibraciones en móvil, web y reloj), probada en
      navegador con Playwright y con la lógica del reloj probada con kotlinc.
- [x] 22 nov: localizada la causa del aviso `screen.portrait` (orientación fija en `MainActivity`
      del reloj) y comprobada en el AAB 7260.
- [x] 22 nov: arreglado el manifiesto del reloj en el repo y añadida la comprobación a
      `tools/antes-de-compilar.sh`.
- [x] 17 nov: Supabase restaurado tras la pausa, con los datos intactos.
