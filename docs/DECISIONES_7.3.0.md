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
| Identificadores | **Reales en la build release** (la de Google Play) desde la 731; la **debug** (Run desde Android Studio) usa siempre los de prueba de Google. Tocar anuncios reales propios puede suspender la cuenta de AdMob: el móvil de Edu, dado de alta como dispositivo de prueba en AdMob. |

## IDs de AdMob (19 dic 2026; no son secretos)
- Editor: `pub-4839497814812734`
- App: `ca-app-pub-4839497814812734~7043833060` (build.gradle.kts, `admobAppId` de release)
- Banner «PadelPulse banner»: `ca-app-pub-4839497814812734/3142924537`
- Intersticial «PadelPulse fin de partido»: `ca-app-pub-4839497814812734/5128116164`
  (límite en AdMob: 1 cada 4 min por usuario)
- app-ads.txt: `google.com, pub-4839497814812734, DIRECT, f08c47fec0942fa0`
- 730 (prueba interna) lleva los de prueba; **731** (producción) los reales.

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
4. **Política de privacidad:** HECHO el 19 dic (finalidad en la tabla del apartado 4 y
   `#publicidad-app` en el apartado 6 de padelpulselive.com/politica-de-privacidad/).
5. Claude cambia los identificadores de prueba por los reales y genera el ZIP final.
