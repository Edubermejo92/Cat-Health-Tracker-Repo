# Prompts de Cowork · 7.3.2 (arreglos de la 7.3.0 publicada)

Hay **dos prompts**:
- **A. Ahora:** diagnóstico en Play Console y frenar el reloj si Edu lo confirma. No necesita los
  AAB nuevos.
- **B. Cuando Gemini haya compilado los AAB 732 y 7320** y Claude los haya revisado: prueba
  interna y, después, producción.

## A. Ahora: suscripción, error del reloj y frenar el reloj

```
Google Play Console, cuenta de desarrollador EBLDigital, app "PadelPulseLive Marcador pádel"
(paquete padelpulseapp2.netlify.app). Hoy se publicaron el móvil 731 (7.3.0) y el reloj Wear OS
7290 (7.2.9). El reloj se cierra al abrirlo y, en el móvil, el botón de suscribirse no abre el
pago. Objetivo: averiguar por qué y, si te lo confirmo, frenar el reloj.

REGLAS
- Explícame cada paso antes de hacerlo. Solo MIRAR, salvo lo que te diga en el paso 4.
- NO pulses "Enviar a revisión", "Publicar", "Iniciar lanzamiento", "Detener lanzamiento" ni
  "Detener" sin que yo escriba la frase exacta que te pido en cada caso.
- NO cambies precios, países, firma de apps ni probadores. NO borres nada.
- No copies en el chat contraseñas ni datos de pago.

1. SUSCRIPCIÓN (Monetizar > Productos > Suscripciones)
   a) ¿Existe "padelpulse_premium"? Dime su estado.
   b) Plan base "monthly": ¿existe? ¿estado (Activo / Borrador / Inactivo)? ¿precio en España?
   c) Oferta "prueba-7-dias" dentro de monthly: ¿existe? ¿estado? ¿a quién se ofrece?
   d) Si existe pero algo está en Borrador o Inactivo: dime qué botón aparece ("Activar") y PARA.
      Lo activas solo si escribo: ACTIVA LA SUSCRIPCIÓN.
   e) Si NO existe: PARA y dímelo. Se crea con estos IDs EXACTOS (no se pueden cambiar después):
      ID del producto padelpulse_premium · nombre "PadelPulse Premium" · plan base monthly
      (mensual, renovación automática, 0,99 € en España y precios equivalentes en los demás
      países) · oferta prueba-7-dias (prueba gratuita de 7 días, solo nuevos clientes).
      La creas solo si escribo: CREA LA SUSCRIPCIÓN.
   f) Configuración > Prueba de licencias: ¿qué cuentas hay? ¿Está mi cuenta?

2. ERROR DEL RELOJ
   a) Calidad > Android vitals > Fallos y ANR. Filtro: versión 7290, formato Wear OS (si no
      deja filtrar, mira todo lo de hoy). Abre el primer fallo y copia LITERAL todo el seguimiento
      de pila (stack trace), el modelo del reloj y la versión de Android/Wear OS.
      Si todavía no hay datos (tardan hasta 24 h), dímelo.
   b) Prueba y publicación > Pruebas > Informe previo al lanzamiento: ¿hay informe de la 7290
      con dispositivos Wear OS? Si hay fallos, copia LITERAL el error y el dispositivo.
   c) Lo mismo para el móvil 731: ¿hay fallos en Android vitals o en el informe previo?

3. ESTADO DE LOS LANZAMIENTOS (solo mirar)
   Prueba y publicación > Producción, en el formato Teléfono y en el formato Wear OS:
   - ¿qué versión hay, en qué estado (En revisión / Disponible / Lanzamiento escalonado) y a
     qué % de usuarios?
   - ¿está activada la "Publicación gestionada"?

4. FRENAR EL RELOJ (solo si yo lo confirmo)
   Si el 7290 de Wear OS está en lanzamiento escalonado (menos del 100 %), aparece "Detener
   lanzamiento". Detenerlo hace que no se instale ni se actualice a nadie más. Quien ya la tiene
   se queda con ella hasta que salga la 7320. Quien tenga la 7260 se queda con la 7260, que sí
   abre.
   Explícame qué pone en pantalla y PARA. Lo detienes solo si escribo: DETÉN EL RELOJ.
   Si está al 100 % no se puede detener: dímelo y no toques nada.
   El MÓVIL no se detiene (sus fallos no lo cierran y la 732 los arregla).

AL TERMINAR, dame en un bloque:
  Suscripción:        existe sí/no · monthly (estado, precio) · prueba-7-dias (estado)
  Probadores:         ...
  Fallo del reloj:    stack trace literal o "sin datos todavía"
  Fallos del móvil:   ...
  Teléfono producción: versión, estado, %
  Wear OS producción: versión, estado, %
  Reloj detenido:     sí (hora) / no
```

## B. Prueba interna con 732 + 7320 y, después, producción

Requisitos:
- Los dos AAB nuevos, `mobile-release.aab` (732) y `app-release.aab` (7320), compilados con
  `docs/PROMPT_ANDROID_STUDIO_7.3.2.md` y revisados por Claude.
- La suscripción, activa: comprobado el 23 dic (monthly a 1,19 € y prueba-7-dias, activos).

```
Google Play Console, cuenta EBLDigital, app "PadelPulseLive Marcador pádel"
(padelpulseapp2.netlify.app). Versión 7.3.2 con arreglos: móvil 732 y reloj Wear OS 7320.
Primero PRUEBA INTERNA, para probarla en mi móvil y mi reloj; después PRODUCCIÓN, que la envío
yo.

REGLAS
- Explícame cada paso antes de hacerlo.
- NO pulses "Enviar a revisión", "Enviar X cambios para revisión", "Iniciar lanzamiento en
  producción" ni "Publicar" en PRODUCCIÓN hasta que yo escriba: ENVÍA A PRODUCCIÓN.
  En PRUEBA INTERNA sí puedes guardar y lanzar.
- NO cambies precios, países, firma ni suscripciones. NO borres versiones. Probadores: solo
  lo del paso 0.
- Si algo no coincide con lo que te digo, PARA y enséñamelo.

0. PROBADOR DE LICENCIAS (para probar el pago sin que se cobre)
   Configuración > Prueba de licencias (desde "Gestionar cuenta" / Configuración de la cuenta
   de desarrollador). Ahora no hay ninguna lista marcada.
   - Te digo la cuenta de Google que uso en la Play Store de mi móvil (no la escribas en ningún
     sitio más).
   - Crea una lista "PadelPulse pagos" con esa cuenta, márcala y guarda. NO marques las listas
     que ya existen (CHV, FORMULARIO PADEL, Testers TestudoTracker v1).
   - Antes de guardar, enséñame la pantalla y PARA. Guardas solo si escribo: AÑADE EL PROBADOR.
   Con eso, en mi móvil el pago sale con "Tarjeta de prueba" y no se cobra nada.

1. PRUEBA INTERNA · TELÉFONO
   Prueba y publicación > Pruebas > Prueba interna (formato Teléfono) > Crear versión nueva.
   Sube mobile-release.aab. Tiene que mostrar versionCode 732 y versionName 7.3.2; si no, PARA.
   Nombre: 7.3.2 (732). Notas (es-ES):
     Arreglos: el botón de suscribirse explica qué pasa si Google Play no responde; se puede
     empezar otro partido al acabar el set en el marcador grande.
   Guardar > Revisar versión > copia LITERAL errores y avisos > Lanzar en prueba interna.
2. PRUEBA INTERNA · WEAR OS
   Cambia el formato a Wear OS > Prueba interna > Crear versión nueva. Sube app-release.aab:
   versionCode 7320, versionName 7.3.2; si no, PARA.
   Nombre: 7.3.2 reloj (7320). Notas (es-ES): Arreglado el cierre del reloj al abrir la app.
   Guardar > Revisar versión > copia errores y avisos > Lanzar en prueba interna.
3. Dame el enlace de participación de la prueba interna y PARA. Yo instalo y pruebo en mi móvil
   y en mi reloj, y te digo si sigue. En el móvil pruebo el pago con la "Tarjeta de prueba";
   si el muro enseña un "Código: …", te lo paso.

--- Solo cuando yo escriba: SIGUE CON PRODUCCIÓN ---
4. PRODUCCIÓN · TELÉFONO: Producción > Crear versión nueva > "Añadir desde la biblioteca" el 732.
   Nombre 7.3.2 (732). Mismas notas. Lanzamiento escalonado al 20 %. Guardar > Revisar versión.
5. PRODUCCIÓN · WEAR OS: formato Wear OS > Producción > Crear versión nueva > biblioteca > 7320.
   Nombre 7.3.2 reloj (7320). Escalonado al 20 % si lo permite. Guardar > Revisar versión.
   Si el 7290 estaba detenido, la versión nueva lo sustituye (se publica sobre la 7270).
6. Vista general de la publicación: dime qué cambios están listos y PARA.
   Cuando yo escriba ENVÍA A PRODUCCIÓN, envíalos a revisión UNA vez y dime la hora y el estado.

AL TERMINAR, dame en un bloque: versiones en prueba interna, enlace de participación, errores y
avisos, versiones en producción (sin enviar / en revisión) y hora.
```

## Después
- Si Android vitals da la pila del fallo de la 7290, pásasela a Claude: confirma si la 7320 lo
  arregla o si hace falta algo más.
- Con la 7320 en el reloj, si sale la pantalla «PadelPulse se cerró», hazle una foto y pásasela
  a Claude.
