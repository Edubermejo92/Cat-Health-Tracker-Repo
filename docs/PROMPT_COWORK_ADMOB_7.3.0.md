# Prompt de Cowork · AdMob para PadelPulse Live 7.3.0

Para pegar en Claude Cowork, con el navegador en la cuenta de Google de EBLDigital (la misma de
Play Console). El resultado (IDs y línea de app-ads.txt) se le pasa después a Claude Code, que
los pone en la app, publica app-ads.txt y actualiza la política de privacidad.

```
Vas a configurar AdMob para mi app de Android "PadelPulseLive Marcador pádel"
(paquete padelpulseapp2.netlify.app, ya publicada en Google Play con la cuenta de desarrollador
EBLDigital). Trabaja en https://admob.google.com con la cuenta de Google que ya tengo abierta.

REGLAS
- Explícame cada paso antes de hacerlo y enséñame la pantalla cuando haya que elegir algo.
- PARA y pregúntame antes de: aceptar condiciones legales, meter datos de pago, fiscales,
  bancarios o de identidad (perfil de pagos, NIF, dirección), verificar la cuenta por teléfono o
  correo, vincular cuentas o activar cualquier cosa que cueste dinero. Eso lo hago yo.
- NO actives mediación, ni "anuncios automáticos", ni campañas, ni cambies la configuración de
  pagos. NO hagas clic en anuncios de mi app.
- NO borres ni cambies apps o bloques que ya existan: si ya hay una app PadelPulse, úsala y
  dime qué tenía.
- No copies en el chat contraseñas ni datos de pago. Los IDs de AdMob (ca-app-pub-...) NO son
  secretos: esos sí me los das.

1. CUENTA
   - Si AdMob pide crear la cuenta: país España, zona horaria Europe/Madrid, moneda EUR.
     Cuando llegue a las condiciones o a los datos de pago, PARA y avísame.
   - Si la cuenta ya existe, dime el ID de editor (pub-XXXXXXXXXXXXXXXX), que está en
     Configuración > Información de la cuenta.

2. AÑADIR LA APP
   Apps > Añadir app > Android > "¿Está la app en una tienda compatible?": Sí.
   Busca "padelpulseapp2.netlify.app" (o "PadelPulse") y elige la de EBLDigital.
   Si no aparece en la búsqueda, PARA y dímelo (no la añadas como "no publicada").
   Métricas de usuario: déjalo como venga.
   Apunta el ID DE LA APP: ca-app-pub-XXXXXXXXXXXXXXXX~NNNNNNNNNN

3. BLOQUE 1 · BANNER
   En la app: Bloques de anuncios > Añadir bloque > Banner.
   - Nombre: PadelPulse banner
   - Lo demás por defecto (el tamaño adaptable lo pone la app; no hace falta tocar nada).
   Apunta el ID: ca-app-pub-XXXXXXXXXXXXXXXX/NNNNNNNNNN

4. BLOQUE 2 · PANTALLA COMPLETA AL ACABAR EL PARTIDO
   Añadir bloque > Intersticial.
   - Nombre: PadelPulse fin de partido
   - Tipo de anuncio: imagen y vídeo (por defecto).
   - Configuración avanzada > Límite de frecuencia: actívalo con 1 impresión cada 4 minutos
     por usuario (la app ya lo limita igual; esto es doble seguro). Lo demás por defecto.
   Apunta el ID: ca-app-pub-XXXXXXXXXXXXXXXX/NNNNNNNNNN

5. CONSENTIMIENTO RGPD (Privacidad y mensajes > Reglamentos europeos)
   Crear mensaje:
   - App: PadelPulseLive Marcador pádel
   - Idiomas: español (predeterminado) e inglés
   - URL de la política de privacidad: https://padelpulselive.com/politica-de-privacidad/
   - Opciones del usuario: "Consentir", "No consentir" y "Gestionar opciones"
     (que rechazar sea igual de fácil que aceptar).
   - Proveedores de tecnología publicitaria: la lista por defecto de Google.
   - Estilo: el que venga; si deja, color de botones #00FD87 (verde de la app).
   Enséñame la vista previa. Si te lo pido, publícalo: solo aparece en la versión 7.3.0, que
   todavía no está en producción, así que no afecta a la app publicada.
   NO crees mensajes de "Estados de EE. UU." ni de "Volver a solicitar consentimiento" salvo
   que te lo pida.

6. APP-ADS.TXT
   Apps > Ver todas las apps > pestaña app-ads.txt > "Cómo configurar app-ads.txt".
   Copia LITERAL la línea que da AdMob (tiene esta forma):
     google.com, pub-XXXXXXXXXXXXXXXX, DIRECT, f08c47fec0942fa0
   No la publiques tú: se la paso a Claude Code, que la sube a https://padelpulselive.com/app-ads.txt
   Comprueba además en Play Console > Presencia en Google Play > Ficha de Play Store principal
   > Detalles de contacto que el "Sitio web" es https://padelpulselive.com (sin cambiarlo; solo
   dime qué pone).

7. NO HAGAS
   - No pongas estos IDs en ningún sitio ni los pruebes desde un móvil.
   - No añadas dispositivos de prueba ni toques "Bloquear anuncios" salvo que te lo pida.

AL TERMINAR, dame en un bloque:
  ID de editor:              pub-...
  ID de la app:              ca-app-pub-...~...
  Bloque banner:             ca-app-pub-.../...   (PadelPulse banner)
  Bloque intersticial:       ca-app-pub-.../...   (PadelPulse fin de partido)
  Línea de app-ads.txt:      google.com, pub-..., DIRECT, f08c47fec0942fa0
  Mensaje RGPD:              borrador / publicado
  Estado de la app en AdMob: (p. ej. "Requiere revisión" o "Lista")
  Sitio web de la ficha de Play: ...
  Pendiente de Edu:          (pagos, verificación, condiciones, lo que hayas dejado parado)
```

## Después (Claude Code)
1. Poner el ID de la app en `PadelPulse-Movil/mobile/build.gradle.kts` (`admobAppId`) y los dos
   bloques en `ads/AdsManager.kt` (`BANNER_UNIT`, `INTERSTITIAL_UNIT`). Las compilaciones de
   prueba siguen usando anuncios de prueba (nunca anuncios reales en el móvil de Edu).
2. Publicar `app-ads.txt` en la raíz de padelpulselive.com.
3. Añadir AdMob a la política de privacidad (Google como proveedor de anuncios, ID de
   publicidad, consentimiento y cómo retirarlo desde Ajustes > Más > Privacidad de anuncios).
4. Nuevo ZIP y AAB del móvil (versionCode 731) para producción.

AdMob revisa la app antes de servir anuncios reales: puede tardar días y exige que app-ads.txt
esté publicado en el sitio web de la ficha de Play.
