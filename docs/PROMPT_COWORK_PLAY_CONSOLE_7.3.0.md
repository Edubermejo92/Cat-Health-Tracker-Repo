# Prompt de Cowork · Play Console para PadelPulse Live 7.3.0 (prueba interna)

Para pegar en Claude Cowork con Play Console abierto en la cuenta de EBLDigital. Sube los dos AAB
revisados el 19 dic 2026 (reloj 7290 y móvil 730, firmados con la misma clave) a la **prueba
interna**. Nada va a producción.

```
Google Play Console, cuenta de desarrollador EBLDigital, app "PadelPulseLive Marcador pádel"
(paquete padelpulseapp2.netlify.app). Objetivo: dejar la versión 7.3.0 en PRUEBA INTERNA con los
dos AAB que te doy, y las declaraciones de anuncios al día.

REGLAS
- Explícame cada paso antes de hacerlo y enséñame la pantalla cuando haya que elegir algo.
- NO publiques nada en producción, ni en prueba abierta o cerrada. NO pulses "Enviar a revisión",
  "Enviar cambios para revisión", "Iniciar lanzamiento" ni "Lanzar" sin que yo te diga "lanza".
- NO cambies el precio de la app, el precio de la suscripción, el país de distribución ni la
  firma de apps. NO borres versiones, pistas, productos ni probadores.
- NO quites nada de lo que ya esté declarado en Seguridad de los datos: solo añades.
- Si algo no coincide con lo que te digo, PARA y enséñamelo en vez de arreglarlo.
- No copies en el chat contraseñas ni datos de pago.

PARTE 1 · CONTENIDO DE LA APP (Política > Contenido de la app)
1. Anuncios: "Sí, mi app contiene anuncios". Guarda.
2. ID de publicidad: "Sí, usa el ID de publicidad". Finalidad: "Publicidad o marketing"
   (y, si lo pide, "Analíticas" y "Prevención de fraude, seguridad y cumplimiento", que son lo que
   hace el SDK de AdMob). Guarda.
3. Público objetivo y contenido: dime qué edades hay marcadas. Si incluye menores de 13 años,
   PARA y avísame antes de seguir (los anuncios para niños tienen otras reglas). Si es 13+ o 18+,
   no lo cambies.
4. Seguridad de los datos: primero enséñame un resumen de lo que hay ahora. Después AÑADE (sin
   quitar nada) lo que recoge AdMob en la versión gratuita:
   - Ubicación > Ubicación aproximada: recogida y compartida; finalidad Publicidad o marketing,
     Analíticas, Prevención de fraude. (AdMob la deduce de la IP.)
   - Actividad en la app > Interacciones con la app: recogida y compartida; Publicidad o
     marketing, Analíticas.
   - Información y rendimiento de la app > Registros de fallos y Diagnósticos: recogidos y
     compartidos; Analíticas, Prevención de fraude.
   - Identificadores del dispositivo u otros: recogidos y compartidos; Publicidad o marketing,
     Analíticas, Prevención de fraude.
   Para todos: tratamiento efímero NO; recogida OPCIONAL (quien paga Premium no ve anuncios y en
   la UE se pide consentimiento); datos cifrados en tránsito SÍ.
   Enséñame el resumen final antes de guardar. Si al guardar pide enviar a revisión, NO lo envíes:
   déjalo en borrador y dímelo.

PARTE 2 · SUSCRIPCIÓN (Monetizar > Productos > Suscripciones > padelpulse_premium)
5. Solo comprueba y dime:
   - La suscripción está ACTIVA.
   - Plan base "monthly": activo, renovación automática mensual, 0,99 € en España.
   - Oferta "prueba-7-dias" del plan "monthly": activa, 7 días gratis, elegibilidad
     "Adquisición de nuevos clientes".
   Si algo falta o está inactivo, dímelo y no lo cambies.
6. Configuración > Pruebas de licencia: dime qué cuentas hay. Pregúntame si añado alguna; la
   respuesta de licencia, "RESPOND_NORMALLY".

PARTE 3 · FICHA (Presencia en Google Play > Ficha de Play Store principal, es-ES)
7. Sustituye las descripciones por estas (respeta 80 y 4000 caracteres). En los demás idiomas
   que haya, tradúcelas con el mismo sentido. Guarda, pero NO envíes a revisión.

   Descripción breve:
   Marcador de pádel para móvil y Wear OS: puntos, saque, historial y pulso.

   Descripción completa:
   PadelPulse Live es el marcador de pádel para tu reloj Wear OS y tu móvil. Lleva el tanteo desde
   la muñeca o desde el móvil, y los dos se sincronizan al momento.

   • Marcador completo: puntos, juegos y sets, punto de oro, tie-break y súper tie-break.
   • Quién saca de los cuatro y desde qué lado, con aviso y vibración.
   • Marcador grande: gira el móvil y míralo desde la pista.
   • Tile para Wear OS: desliza desde la esfera del reloj y consulta el marcador del partido de un
     vistazo, sin abrir la app.
   • Árbitro por voz: di «punto para…» y el marcador cambia.
   • Pulso, calorías y distancia del reloj durante el partido.
   • Historial de partidos guardado en tu cuenta.

   Gratis, con anuncios: marcador grande en el móvil y marcador en el reloj, a 1 set.

   PadelPulse Premium, sin anuncios (partidos a 3 y 5 sets, móvil y reloj sincronizados, historial
   por jugador en el reloj y árbitro por voz): 7 días gratis y después una suscripción mensual (el
   precio aparece en Google Play antes de pagar). Un solo pago vale para el móvil y el reloj. Se
   renueva automáticamente y puedes cancelarla cuando quieras en Google Play › Pagos y
   suscripciones. Si cancelas durante la prueba, no se cobra nada.

8. Capturas de Wear OS (en la ficha, apartado Wear OS): enséñame las que hay. Google rechazó en
   noviembre capturas con marco de reloj o fondo: tienen que ser la pantalla tal cual, cuadradas
   (1:1), sin marco, sin texto añadido. Si alguna tiene marco, NO la borres ni la sustituyas:
   dime cuáles y yo te paso las nuevas.
9. "Detalles de contacto" > Sitio web: dime qué pone (debe ser https://padelpulselive.com, que es
   donde está app-ads.txt). No lo cambies.

PARTE 4 · PRUEBA INTERNA
10. Prueba y publicación > Pruebas > Prueba interna (la del TELÉFONO): Crear versión nueva.
    - Sube mobile-release.aab (versionCode 730, versionName 7.3.0).
    - Nombre de la versión: 7.3.0 (730)
    - Notas (es-ES): Anuncios solo en la versión gratuita y «Sin anuncios» con Premium.
      Marcador grande en horizontal, quién saca y vibraciones. Historial por jugador.
11. Si Wear OS tiene su propia pista (en el selector de formato arriba a la derecha, "Wear OS"),
    ve a su Prueba interna y crea otra versión con app-release.aab (versionCode 7290, 7.2.9).
    Nombre: 7.3.0 reloj (7290). Mismas notas. Si no hay pista aparte, súbelo en la misma versión
    del paso 10.
12. En cada versión: Guardar > "Revisar versión". Copia LITERAL todos los errores y avisos.
    Avisos esperables que NO bloquean: "contiene anuncios", "usa el ID de publicidad" o los de
    permisos de AdMob (ACCESS_ADSERVICES_*). Si sale un ERROR (rojo), PARA.
13. Probadores (pestaña Probadores de la prueba interna): dime qué lista de correo está marcada y
    cuántas personas tiene. Dame el enlace "Unirse en la Web" / "Copiar enlace".
14. PARA AQUÍ. No pulses "Iniciar lanzamiento en prueba interna" hasta que yo te diga "lanza".
    Cuando te lo diga, lánzalo SOLO en prueba interna (teléfono y, si existe, Wear OS).

AL TERMINAR, dame en un bloque:
  Anuncios / ID de publicidad:     declarado sí / no
  Público objetivo:                edades marcadas
  Seguridad de los datos:          guardado / en borrador / pendiente de revisión
  Suscripción, plan y oferta:      activos sí / no (y qué falta)
  Probadores de licencia:          cuentas
  Ficha:                           guardada sí / no; idiomas traducidos
  Capturas Wear OS:                bien / con marco (cuáles)
  Sitio web de la ficha:           ...
  Prueba interna teléfono:         versión, errores, avisos
  Prueba interna Wear OS:          versión, errores, avisos (o "en la misma versión")
  Enlace para probadores:          ...
  Pendiente de Edu:                ...
```

## Después (Edu, con el móvil y el reloj)
1. Desinstalar PadelPulse del móvil y del reloj, unirse con el enlace e instalar desde Play (en el
   reloj aparece solo, o desde su Play Store).
2. Gratis: 1 set, anuncios «Test Ad» en Historial y Salud y al acabar el partido; no sincroniza.
3. Pagar con la cuenta de prueba de licencia (no cobra): sin anuncios, 3 y 5 sets, y el reloj se
   desbloquea y sincroniza.
4. Avisar a Claude de cualquier fallo. Producción será el móvil 731 con los IDs reales de AdMob.
