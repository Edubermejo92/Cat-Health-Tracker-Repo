# Decisiones de la 7.2.9 (17 dic 2026)

Edu delegó las decisiones («toma las decisiones tú de forma profesional»). Las tomadas son estas:

| Tema | Decisión | Por qué |
|---|---|---|
| Qué se publica | La **7.2.9** (729/7290) sustituye a la 7.2.8, que no se compila por separado. | Una sola subida y una sola revisión de Google, con todo dentro. |
| Sincronización móvil-reloj | Se prueba y se distribuye **siempre desde Google Play** (prueba interna y después producción). | Las dos apps llegan con la misma firma; con firmas distintas Android no deja que se hablen. Era la causa más probable del «BUSCANDO…». |
| Diseño del reloj | El del repositorio (7.2.7 + vibraciones + bloqueo Premium). | El reloj tiene que cambiar para el bloqueo, y el código local de Gemini nunca llegó. |
| Web | **Gratis, sin muro**, con un aviso que lleva a la app («Con el reloj, en la app de Android · 7 días gratis»). | Google Play Billing solo existe en la app. La web hace de escaparate. |
| Usuarios actuales | Sin excepciones: todos ven el muro con los **7 días gratis**. | Es la oferta de captación configurada en Play. |
| **Modelo gratuito (lo pidió Edu)** | **Móvil gratis:** el marcador grande en horizontal, a **1 set**. El marcador normal en vertical muestra el muro, con «Seguir gratis · 1 set» justo debajo de la prueba. | Lo que pidió Edu: una opción gratis útil que enseña la app y deja claro qué se gana pagando. |
| Reloj gratis (lo decide Claude) | El marcador **a 1 set, en el reloj solo**: sin sincronizar con el móvil y sin historial ni ficha por jugador. Ajustes > «⭐ PadelPulse Premium» abre el pago en el móvil. | Un reloj totalmente bloqueado arriesga el rechazo de Wear OS por «no funciona sin pagar». Así es coherente con el móvil (gratis = 1 set en un dispositivo) y la sincronización, que es lo que más vale, queda en Premium. |
| Qué es Premium | 3 y 5 sets con súper tie-break, marcador normal del móvil, móvil y reloj sincronizados, historial y estadísticas por jugador en el reloj, árbitro por voz. | Lo que da valor de verdad en la pista. |
| Lo que sigue abierto sin pagar | Salud, Historial, Ajustes y Sincronización del móvil. | Se puede entrar en la cuenta, ver lo jugado y **eliminar la cuenta sin pagar** (Google lo exige). |
| Sin conexión | Se recuerda la última respuesta 30 días. | Quien pagó no se queda bloqueado en una pista sin cobertura. |
| Verificación de compras | En el dispositivo por ahora. En servidor (API de Google Play Developer y notificaciones RTDN) **después** de la prueba interna. | Lo de ahora cubre la prueba con riesgo bajo; lo de servidor requiere cuenta de servicio y Edge Function. |
| Política de privacidad | **Actualizada y publicada el 17 dic.** Añadido: suscripción (estado e identificador de compra), base jurídica (contrato) y Google Play como plataforma de pago. | Hay que tenerla antes de producción. |
| Ficha de Play | Descripción con el **tile** (motivo del rechazo de noviembre) y con Premium (abajo). | Evita otro rechazo y cumple la obligación de informar de la suscripción. |

## Texto para la ficha de Play (es-ES)

**Descripción breve (máx. 80):**
Marcador de pádel para móvil y Wear OS: puntos, saque, historial y pulso.

**Descripción completa:**
PadelPulse Live es el marcador de pádel para tu reloj Wear OS y tu móvil. Lleva el tanteo desde la
muñeca o desde el móvil, y los dos se sincronizan al momento.

• Marcador completo: puntos, juegos y sets, punto de oro, tie-break y súper tie-break.
• Quién saca de los cuatro y desde qué lado, con aviso y vibración.
• Marcador grande: gira el móvil y míralo desde la pista.
• Tile para Wear OS: desliza desde la esfera del reloj y consulta el marcador del partido de un
  vistazo, sin abrir la app.
• Árbitro por voz: di «punto para…» y el marcador cambia.
• Pulso, calorías y distancia del reloj durante el partido.
• Historial de partidos guardado en tu cuenta.

Gratis: marcador grande en el móvil y marcador en el reloj, a 1 set.

PadelPulse Premium (partidos a 3 y 5 sets, móvil y reloj sincronizados, historial por jugador en el
reloj y árbitro por voz): 7 días gratis y después una suscripción mensual (el precio aparece en Google
Play antes de pagar). Un solo pago vale para el móvil y el reloj. Se renueva automáticamente y
puedes cancelarla cuando quieras en Google Play › Pagos y suscripciones. Si cancelas durante la
prueba, no se cobra nada.
