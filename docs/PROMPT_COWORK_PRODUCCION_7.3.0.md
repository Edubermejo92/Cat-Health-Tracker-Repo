# Prompt de Cowork · PadelPulse Live 7.3.0 a PRODUCCIÓN

Requisitos antes de pegarlo:
1. La prueba interna (730 + 7290) probada en el móvil y el reloj: pago con cuenta de prueba,
   sincronización y anuncios.
2. El AAB del móvil **731** con los IDs reales de AdMob (el 730 lleva los de prueba y en
   producción enseñaría «Test Ad» sin generar ingresos). El reloj sigue siendo el **7290**.
3. app-ads.txt publicado en https://padelpulselive.com/app-ads.txt.
4. Contenido de la app (anuncios, ID de publicidad, seguridad de los datos) y ficha ya hechos con
   el prompt de prueba interna.

```
Google Play Console, cuenta de desarrollador EBLDigital, app "PadelPulseLive Marcador pádel"
(paquete padelpulseapp2.netlify.app). Objetivo: preparar la versión 7.3.0 en PRODUCCIÓN, para
teléfono y para Wear OS, y dejarla lista para enviar a revisión. El envío lo autorizo yo.

REGLAS
- Explícame cada paso antes de hacerlo y enséñame la pantalla cuando haya que elegir algo.
- NO pulses "Enviar a revisión", "Enviar X cambios para revisión", "Iniciar lanzamiento en
  producción" ni "Publicar" hasta que yo escriba exactamente: ENVÍA A PRODUCCIÓN.
- NO cambies precios, países, firma de apps, suscripciones ni probadores. NO borres versiones.
- NO toques las pistas de prueba: siguen como están.
- Si algo no coincide con lo que te digo, PARA y enséñamelo.
- No copies en el chat contraseñas ni datos de pago.

1. COMPROBACIONES PREVIAS (solo mirar y decirme)
   a) Panel > avisos de la app: copia LITERAL cualquier aviso o política pendiente.
   b) Política > Contenido de la app: Anuncios "Sí"; ID de publicidad declarado; Seguridad de los
      datos sin pendientes; Público objetivo sin menores de 13. Si algo está en rojo o pendiente,
      PARA.
   c) Monetizar > Suscripciones > padelpulse_premium: activa; plan "monthly" activo a 0,99 €;
      oferta "prueba-7-dias" activa.
   d) Ficha principal: la descripción menciona el tile de Wear OS, "Gratis, con anuncios" y
      "PadelPulse Premium, sin anuncios". Capturas de Wear OS sin marco. Si no, PARA.
   e) Prueba interna: dime qué versiones hay (deberían ser 730 teléfono y 7290 Wear OS).

2. PRODUCCIÓN · TELÉFONO
   Prueba y publicación > Producción (formato Teléfono) > Crear versión nueva.
   - Si te ofrece "Añadir desde la biblioteca", NO uses el 730 (lleva anuncios de prueba).
     Sube mobile-release.aab con versionCode 731 / versionName 7.3.0. Antes de seguir, dime el
     versionCode que muestra Play tras subirlo. Si no es 731, PARA.
   - Nombre de la versión: 7.3.0 (731)
   - Notas de la versión (es-ES; en los demás idiomas, la traducción):
       Novedades de PadelPulse Live 7.3.0:
       • Marcador grande al girar el móvil, con quién saca, punto de oro y súper tie-break.
       • Vibraciones distintas en punto, juego, set y partido.
       • Historial por jugador, también en el reloj.
       • PadelPulse Premium: 3 y 5 sets, móvil y reloj sincronizados, árbitro por voz y sin
         anuncios. 7 días gratis.
       • La versión gratuita (1 set) incluye anuncios.
   - Lanzamiento escalonado: 20 % de los usuarios.
   - Guardar > "Revisar versión". Copia LITERAL errores y avisos. Si hay ERROR rojo, PARA.

3. PRODUCCIÓN · WEAR OS
   Cambia el formato (arriba) a Wear OS > Producción > Crear versión nueva.
   - "Añadir desde la biblioteca" > el 7290 (versionName 7.2.9) que ya está en prueba interna.
     Si no aparece, PARA y te paso el app-release.aab.
   - Nombre: 7.3.0 reloj (7290). Mismas notas.
   - Lanzamiento escalonado: 20 % (si lo permite; si no, dímelo).
   - Guardar > "Revisar versión". Copia LITERAL errores y avisos.

4. RESUMEN Y PARADA
   Ve a "Vista general de la publicación" y dime qué cambios están listos para enviar a revisión
   (versiones, ficha, contenido de la app) y si "Publicación gestionada" está activada.
   PARA AQUÍ. Cuando yo escriba ENVÍA A PRODUCCIÓN, envía los cambios a revisión una sola vez y
   dime la hora y el estado ("En revisión").

AL TERMINAR, dame en un bloque:
  Avisos de la app:            ...
  Contenido de la app:         todo bien / pendientes
  Suscripción:                 activa sí / no
  Teléfono producción:         versionCode, % escalonado, errores, avisos
  Wear OS producción:          versionCode, % escalonado, errores, avisos
  Publicación gestionada:      activada / desactivada
  Cambios listos para revisión: ...
  Estado:                      preparado (sin enviar) / en revisión (hora)
```

## Después
- Revisión: horas o varios días (Wear OS suele tardar más).
- Si va bien a los 2-3 días (Play Console > Android vitals sin fallos nuevos), subir el
  lanzamiento escalonado al 50 % y luego al 100 % (Producción > Gestionar lanzamiento).
- Publicar la web 7.3.0 (Claude) cuando la app salga.
