# 7.2.9 · PadelPulse Premium con Google Play Billing (móvil 729, reloj 7290)

**Solo para la pista de prueba interna.** No se publica en producción y no se cambia nada del
precio de la app en Play.

Cómo funciona:
- Suscripción `padelpulse_premium`, plan base `monthly`, oferta `prueba-7-dias` (7 días gratis).
- El precio y la prueba salen siempre de Google Play: en la app no hay ningún importe escrito.
- **Gratis:** en el móvil, el marcador grande en horizontal a 1 set; en el reloj, el marcador a 1
  set, solo en el reloj. Lo demás del móvil (Salud, Historial, Ajustes, Sincronización) sigue
  abierto.
- **Premium:** 3 y 5 sets, marcador normal del móvil, móvil y reloj sincronizados, historial por
  jugador en el reloj y árbitro por voz. **Un solo pago en el móvil vale para los dos.**
  - El móvil se lo dice al reloj: mensaje `/padel/premium` y campo `premium` de los ajustes.
  - El reloj además lo pregunta a su propio Google Play.
  - Basta con que uno de los dos diga que sí.
- Sin conexión: se recuerda lo último (hasta 30 días) para no bloquear a quien ya pagó.
- La web (`padelpulselive.netlify.app`) no cobra ni bloquea.

## A. Android Studio (Gemini)

Antes:
1. Descomprime `PadelPulse-7.2.9-premium.zip` en `C:\PadelPulse\7.2.9\`.
2. Copia `keystore.properties` y `padelpulse.jks` en `PadelPulse-Movil\` y en `PadelPulse-WearOS\`.

```
Proyecto PadelPulse Live 7.2.9 (móvil PadelPulse-Movil y reloj PadelPulse-WearOS), en
C:\PadelPulse\7.2.9\. NO cambies el applicationId ni el keystore. Si algo no compila, dime el
error exacto antes de cambiar nada.

1. Las dos apps usan Google Play Billing 8:
   implementation("com.android.billingclient:billing:8.0.0")
   Haz Sync de Gradle. Si Android Studio propone una 8.x más nueva, puedes aceptarla; no bajes
   a la 7 (Play ya no la admite).
2. Archivos nuevos que deben compilar:
   - Móvil: billing/PremiumBilling.kt y, en MainActivity.kt, los métodos premiumStatus,
     premiumRefresh, premiumBuy, premiumManage y premiumToWatch del AndroidBridge, y
     sendPremiumToWatch().
   - Reloj: WatchPremium.kt y PremiumLockScreen.kt, más los cambios en PadelApp.kt,
     MainActivity.kt (openPremiumOnPhone, recheckPremium) y WearListenerService.kt.
3. Versiones: móvil versionCode 729 y versionName "7.2.9"; reloj versionCode 7290 y versionName
   "7.2.9".
4. En Git Bash, desde C:\PadelPulse\7.2.9\: bash tools/antes-de-compilar.sh
   Sin ningún FALLO.
5. Build > Generate Signed App Bundle (release, padelpulse.jks) en los dos proyectos.
6. Con Build > Analyze APK, mira el AndroidManifest.xml de los dos AAB: tiene que aparecer el
   permiso com.android.vending.BILLING (lo añade la librería).
7. Dime dónde están los dos .aab.
```

## B. Play Console (Claude Cowork). Solo prueba interna

```
Google Play Console, cuenta EBLDigital, app "PadelPulseLive Marcador pádel"
(padelpulseapp2.netlify.app). NO publiques nada en producción, NO cambies el precio de la app
ni la ficha. Antes de enviar algo a revisión, PARA y pregúntame.

1. Monetizar > Productos > Suscripciones > padelpulse_premium. Comprueba y dime:
   - La suscripción está ACTIVA.
   - El plan base "monthly": activo, renovación automática mensual, precio 0,99 € en España
     (y los demás países con el precio que propone Play).
   - La oferta "prueba-7-dias" del plan "monthly": activa, fase de prueba gratuita de 7 días,
     elegibilidad "Adquisición de nuevos clientes" (quien nunca ha tenido esta suscripción).
   Si algo no está activo, dímelo y no lo cambies sin preguntar.
2. Configuración > Pruebas de licencia: añade las cuentas de Google con las que voy a probar
   (pregúntame cuáles) con la respuesta "RESPOND_NORMALLY".
3. Prueba y publicación > Prueba interna:
   - Crea una versión nueva y sube los dos AAB que te diré (729 del móvil y 7290 del reloj; si
     Wear OS tiene su propia pista de prueba interna, el 7290 va allí).
   - Notas: "Prueba de PadelPulse Premium".
   - Guarda y pulsa "Revisar versión". Si sale algún error o aviso, cópiamelo tal cual.
   - Comprueba que los probadores de la prueba interna incluyen mis cuentas de prueba y dame el
     enlace de participación.
4. Presencia en Play Store > Ficha principal (es-ES): sustituye la descripción breve y la
   completa por las de docs/DECISIONES_7.2.9.md (te las paso). En los demás idiomas, tradúcelas con
   el mismo sentido. Respeta 80 y 4000 caracteres. Guarda, pero NO envíes a revisión.
5. Para y espera a que confirme antes de lanzar la versión a la prueba interna.
```

## C. Pruebas a mano (instalando desde el enlace de la prueba interna, móvil y reloj)

Con una cuenta de **prueba de licencia**, Google no cobra. Además, en las pruebas las
renovaciones van aceleradas: un mes dura unos 5 minutos y la prueba gratis, unos 3.

1. **Móvil gratis:**
   - Al abrir sale el muro con «7 días gratis · Después, 0,99 € al mes» y «Seguir gratis · 1 set».
   - «Seguir gratis», o girar el móvil, abre el marcador grande a 1 set. Elegir 3 o 5 sets avisa de
     que es Premium.
   - El micrófono pide Premium. No se sincroniza con el reloj.
   - Salud, Historial y Ajustes se abren sin pagar.
2. **Reloj gratis:**
   - Se juega a 1 set; 3 y 5 avisan de que es Premium.
   - Historial muestra «Suscríbete en el móvil».
   - Ajustes > «⭐ PadelPulse Premium» abre el muro en el móvil.
3. **Pagar en el móvil:** «Empezar 7 días gratis» → hoja de Google Play → pagar con la tarjeta
   de prueba. Vuelve al marcador y sale «⭐ Premium activo en el móvil y el reloj». **En el reloj
   desaparece el bloqueo** solo, o con «Ya pagué: comprobar».
4. **Ajustes → Más → PadelPulse Premium** → abre Google Play para gestionar o cancelar.
5. **Cancelar** en Google Play y esperar a que caduque (en prueba, minutos): el móvil y el reloj
   vuelven a bloquearse al abrirlos.
6. **Sin conexión, ya suscrito:** se puede seguir jugando.
7. **Otra cuenta que ya usó la prueba:** el muro enseña solo «0,99 € al mes» (Google no le da la
   prueba otra vez).

**Importante:** la compra solo funciona en apps instaladas desde Google Play (la prueba interna
vale). Si instalas con Run desde Android Studio, el muro dirá que Google Play no responde.
