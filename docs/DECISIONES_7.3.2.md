# 7.3.2 · Arreglos de la 7.3.0 publicada (móvil 732, reloj 7320)

El 23 dic 2026, con el móvil 731 y el reloj 7290 aprobados en Play, Edu encontró tres fallos.
Esta versión los arregla. Hay que subir **las dos apps**, porque el reloj también cambia.

## 1. El muro de pago se queda «pensando» (móvil)
**Qué pasaba.** El botón «Suscribirme / Empezar 7 días gratis» estaba **desactivado** mientras
Google Play no devolvía el precio de `padelpulse_premium`. Si Play no lo devuelve, el muro se
queda en «Cargando el precio…», el botón no hace nada y no dice por qué.

**23 dic, revisión de Cowork en Play Console (solo mirando):**
- La suscripción **existe y está activa**: plan `monthly` activo, a 1,19 € en España con IVA;
  oferta `prueba-7-dias` activa, 7 días gratis solo para quien nunca la ha tenido.
- **No falla la configuración**: falla la respuesta de Play en el móvil, o la app.
- En la 731, «Cargando el precio…» sin mensaje de error quiere decir que Play **no contestó
  nada**: ni precio ni error. Pasa cuando la conexión con el servicio de pagos de Play no
  llega a abrirse o se cierra sola. La 731 no lo apuntaba.
- **No hay probadores de licencia**: una compra de prueba podría cobrarse de verdad (aunque con
  la prueba gratis, cancelando antes de 7 días no se cobra).

**Arreglo:**
- El botón ya no se queda muerto. Sin precio dice «Volver a intentarlo» y vuelve a preguntar a
  Play.
- El muro explica la causa en lenguaje claro:
  - suscripción no disponible en Google Play;
  - Google Play no permite pagos en este móvil;
  - Google Play no responde;
  - no se pudo completar el pago.
- Debajo pone un código pequeño para soporte: `no_product`, `setup · 3`, `query`, `launch`,
  `purchase`.
- A los 12 s sin respuesta avisa de que Play está tardando.
- `PremiumBilling.kt`:
  - manda `errorCode` y `responseCode` a la pantalla;
  - si la conexión con Play no contesta en 15 s, se vuelve a intentar (antes se quedaba esperando
    para siempre);
  - si Play cierra la conexión de pagos, lo dice (`disconnected · -1`);
  - si Play no devuelve la suscripción, pone el motivo que da Play (Billing 8,
    `UnfetchedProduct.statusCode`) en `no_product · N`.

**Siguiente paso:**
- Con la 732, el muro dice el código exacto.
- Antes, con la 731 y el móvil conectado, Gemini lo puede leer en Logcat con la etiqueta
  `PadelPulseBilling` (paso 1b del prompt de Android Studio).
- Para probar el pago sin cobros: añadir la cuenta de Google del móvil de Edu como probador de
  licencias (prompt B de Cowork, paso 0).

## 2. El reloj se cierra al abrirlo (7290)
**Lo que se sabe.** Sin el registro del fallo no hay certeza. Android vitals aún no tiene datos
(23 dic). Comparando el AAB 7260, que abría bien en el reloj de Edu, con el 7290 hay dos
diferencias:

| | 7260 (abría) | 7290 (se cierra) |
|---|---|---|
| Compose | 1.7.0 | 1.6.1 |
| Wear Compose | 1.4.1 | 1.2.0 |
| Lifecycle | 2.8.3 | 2.7.0 |
| Google Play Billing | no | 8.0.0, con Firebase transport y location |

- La 7260 se compiló en el proyecto local de Edu, que Gemini había puesto al día.
- La 7290 se compiló desde una copia limpia del repo, cuyo
  `libs.versions.toml` seguía con Compose 1.6.1 y Wear Compose 1.2.0.
- Además, la 7290 estrenó Play Billing en Wear OS, que no se había probado en ningún reloj.

- **La versión anterior en producción era la 7270** (del 4 al 23 dic), no la 7260. Entre la
  7270 y la 7290, en el repositorio, el manifiesto y las librerías solo se diferencian en Play
  Billing. No hay AAB de la 7270 para saber con qué librerías se compiló.
- **Hipótesis de Cowork, descartada:** el servicio en primer plano de tipo salud, sin permiso.
  Ese servicio solo arranca al empezar un partido, no al abrir la app, y desde antes de la 7270
  comprueba el permiso y captura el error.

Se ha descartado una llamada a un método inexistente: se analizaron los dex de los dos AAB y no
falta ningún método ni campo (las únicas clases que faltan son las del sistema del reloj,
`com.google.wear.*`).

**Arreglo:**
- Las mismas librerías que la 7260: Compose BOM 2024.09.00 (Compose 1.7.0) y Wear Compose 1.4.1.
- **Sin Google Play Billing en el reloj.** El Premium lo dice el móvil, que es donde se paga:
  - con el mensaje `/padel/premium` al cambiar;
  - ahora también **cada vez que el reloj saluda**, aunque sea gratis.
  - Un «no» del móvil solo quita Premium si el móvil ya lo ha comprobado con Google Play
    (`checked`).
  - El reloj recuerda lo último 30 días.
- **Registro de cierres** (`CrashLog.kt`):
  - Si la app se cae, el error se guarda en el reloj.
  - La siguiente vez que se abre sale la pantalla «PadelPulse se cerró», con el error resumido y
    el botón Continuar.
  - Basta una foto para saber la causa, sin cables. El error sigue llegando a Android vitals.

**Sin comprobar:** que la 7320 abra en el reloj. Gemini tiene que instalarla en el reloj antes de
subirla (paso 4 del prompt de Android Studio). Si se puede, hay que sacar antes el registro del
fallo de la 7290, en el paso 1 de ese prompt.

## 3. No se puede empezar otro partido al acabar el set (móvil, vertical y horizontal)
**Qué pasaba.** En la versión gratuita (a 1 set) se juega en el marcador grande:
- Al acabar, el aviso «¡Partido finalizado!», con su botón «Nuevo», se abría **por debajo** del
  marcador grande (capa 50 frente a 145): no se veía ni se podía pulsar.
- El marcador ponía «FIN DEL PARTIDO» y los toques no hacían nada.
- Al cerrarlo se volvía al muro de pago.
- Reproducido en el navegador con el 731.

**Arreglo:**
- En el marcador grande, con el partido acabado, sale un botón grande **«Nueva partida»** y, en
  gratis, el aviso «Gratis: 1 set · 3 y 5 sets con Premium».
- Tocar el marcador con el partido acabado dice dónde está el botón.
- El aviso de fin de partido sale **encima** del marcador grande.
- En horizontal es más compacto y se desplaza si no cabe: antes se cortaba por arriba.
- Probado en el navegador, en vertical (390×844) y horizontal (844×390): fin de partido, aviso
  encima, Nueva partida, confirmar, 0-0 y primer punto (15).

## Versiones
- Móvil 732, «7.3.2». Reloj 7320, «7.3.2». `APP_VERSION` y `WEB_VERSION`: «7.3.2».
- La web (`web/index.html`) está sincronizada, pero no hace falta publicarla por estos arreglos.

## Pruebas hechas aquí (23 dic)
- Navegador (Playwright), sin errores de JavaScript:
  - fin de partido en el marcador grande, en vertical y horizontal;
  - los seis estados del muro: cargando, tarda, sin producto, Play sin pagos, con precio y fallo
    al abrir el pago;
  - las pruebas de antes: gratis, pago, anuncios e historial por jugador.
- `WatchPremium.decide` y la secuencia de mensajes del móvil, compilados con kotlinc: todo OK.
- Comprobador `tools/antes-de-compilar.sh`: sin fallos.
- **No se ha compilado con Gradle** (aquí no hay SDK de Android). Lo compila Gemini.
