# 7.3.0 · Anuncios solo en la versión gratuita (solo móvil, 730)

Se publica **después** de que Google apruebe la 7.2.9. El reloj no cambia (se queda en 7290) y
**no lleva anuncios**.

## Reglas
| Tema | Decisión |
|---|---|
| Quién ve anuncios | Solo quien no tiene Premium, **y solo cuando Google Play ya lo ha confirmado**. Mientras se comprueba, ninguno, para no enseñárselos a quien paga. |
| Banner | Adaptable, abajo, encima de la barra de pestañas, **solo en Historial y Salud**. |
| Pantalla completa | **Al terminar un partido gratis**, 2,5 s después de ver el resultado. Como mucho **uno cada 4 minutos**. |
| Dónde nunca | Marcador, marcador grande, Ajustes, Sincronización, muro de pago y durante el juego. Tampoco en el reloj ni en la web. |
| Premium | «Sin anuncios» es la primera ventaja del muro. Al pagar, los anuncios desaparecen en el acto (también lo comprueba el nativo). |
| Consentimiento (UE) | Formulario oficial de Google (UMP) antes del primer anuncio. «Ajustes > Más > Privacidad de anuncios» para cambiarlo. |
| Identificadores | **De prueba de Google** en esta rama. Usar los reales mientras se prueba puede suspender la cuenta de AdMob. |

## Código
- `PadelPulse-Movil/mobile/src/main/java/.../ads/AdsManager.kt`: AdMob 23.6.0 + UMP 3.1.0.
- `MainActivity.kt` (AndroidBridge):
  - `adsStart`
  - `adsBanner(show, bottomCssPx)`
  - `adsInterstitial`
  - `adsPrivacyRequired`
  - `adsPrivacyForm`
  - con Premium activo, `AdsManager.disable()`.
- `code.html`: módulo `PPAds` (`sync()` en cada `render`; `afterMatch()` en `_endMatchNow`).
- `build.gradle.kts`: `manifestPlaceholders["admobAppId"]` (ID de la app en AdMob).

## Antes de producción (pasos de Edu)
1. **AdMob** (admob.google.com, con la cuenta de EBLDigital):
   - Añadir la app (Android, «ya está en Google Play», buscar padelpulseapp2.netlify.app).
   - Crear dos bloques:
     - «Banner adaptable» → por ejemplo `PadelPulse banner`;
     - «Intersticial» → `PadelPulse fin de partido`.
   - Pasar a Claude el **ID de la app** (`ca-app-pub-…~…`) y los **dos IDs de bloque**
     (`ca-app-pub-…/…`). No son secretos.
2. **app-ads.txt:** AdMob lo pide en la web de desarrollador de la ficha de Play. Claude lo
   publica en padelpulselive.com con la línea que da AdMob.
3. **Play Console:**
   - Contenido de la app > Anuncios: **Sí, contiene anuncios**.
   - Seguridad de los datos: añadir **Identificadores de dispositivo u otros** (ID de publicidad),
     recogidos y compartidos para **Publicidad o marketing**; no obligatorios para quien es Premium.
   - Declaración del ID de publicidad: **Sí, para publicidad**.
4. **Política de privacidad:** sección de AdMob (Google como proveedor de anuncios, ID de
   publicidad, consentimiento y cómo retirarlo). Claude la publica cuando la 7.3.0 vaya a salir.
5. Claude cambia los identificadores de prueba por los reales y genera el ZIP final.
