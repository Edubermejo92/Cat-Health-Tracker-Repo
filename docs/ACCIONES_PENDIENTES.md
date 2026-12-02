# Acciones pendientes: PadelPulse Live

Última actualización: 22 de noviembre de 2026. Los prompts están en `docs/PROMPTS_7.2.7.md`.

## 1. Versión 7.2.7 (móvil 727, reloj 7270), sobre el proyecto local de la 7.2.6
- [ ] **Edu, en Android Studio**, sobre la copia local de la 7.2.6:
  - [ ] Quitar `android:screenOrientation` del `MainActivity` del reloj y añadir
        `screen.portrait` con `required="false"`.
  - [ ] Bajar y estrechar el aviso de saque del marcador para que no se corte en relojes redondos.
  - [ ] Subir las versiones a 7.2.7 (727 / 7270), `APP_VERSION` y `WEB_VERSION`.
  - [ ] Pasar `tools/antes-de-compilar.sh` sin ningún FALLO.
- [ ] Generar los **dos AAB firmados con `padelpulse.jks`** (Build > Generate Signed App Bundle).
- [ ] Comprobar con Build > Analyze APK que el manifiesto del reloj lleva `screen.portrait` con
      `required="false"` y no tiene `screenOrientation`. O pasarle el AAB a Claude para que lo revise.
- [ ] Subir la 7.2.7 a GitHub en una rama nueva (`padelpulse-7.2.7`), para que el repo deje de ir
      por detrás del código real.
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

### 7.2.8 · «En pista» (móvil 728, reloj 7280)
- [ ] **Marcador grande** en horizontal (móvil) y en tablet, también en la web.
  - A pantalla completa y con la pantalla siempre encendida.
  - Puntos enormes, juegos y sets, nombres, pelota en quien saca y desde qué lado, reloj y aviso
    de súper tie-break.
  - Cada mitad mirando a una pareja.
  - Zonas grandes para marcar y botón de deshacer.
  - Se sincroniza con el reloj con el protocolo actual.
- [ ] **Vibraciones distintas** según el evento: punto, juego, set, fin de partido y cambio de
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
- [x] 22 nov: localizada la causa del aviso `screen.portrait` (orientación fija en `MainActivity`
      del reloj) y comprobada en el AAB 7260.
- [x] 22 nov: arreglado el manifiesto del reloj en el repo y añadida la comprobación a
      `tools/antes-de-compilar.sh`.
- [x] 17 nov: Supabase restaurado tras la pausa, con los datos intactos.
