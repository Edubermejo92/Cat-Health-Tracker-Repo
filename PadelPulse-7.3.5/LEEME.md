# PadelPulse Live 7.3.5 · un solo proyecto para el movil y el reloj

## Cambios de la 7.3.5 (idiomas)
- Version: movil versionCode 735 / 7.3.5, reloj versionCode 7350 / 7.3.5. Hay que subir LAS DOS.
- Movil: toda la app sale en el idioma elegido (13 idiomas: es, en, it, fr, de, fi, pt, nl, sv, ru, zh, ja, ar).
  Antes, con cualquier idioma que no fuera espanol, unos 370 textos salian en ingles y unos 70 en espanol
  (avisos, dialogo de "otro set", historial, estadisticas, QR, temas...). Las traducciones estan en
  `code.html`, tabla `I2T` (clave = texto en ingles). Si falta una, sale en ingles.
  "Eliminar cuenta" tenia su propia tabla sin portugues: anadido.
- Reloj: los textos que solo tenian espanol/ingles ahora salen en los 14 idiomas del reloj (los 13 + coreano).
  Las traducciones estan en `wear/src/main/resources/padelpulse_i18n.json` y se leen con
  `I18n` / `tr()` / `trf()` (al final de `Translations.kt`). Si falta una, sale en ingles.
  Corregidos restos en espanol del italiano ("Nuova partita", "Al meglio di") y alguna palabra del
  finlandes y portugues.
- No cambia: applicationId, AdMob, padelpulse_premium, plan monthly, oferta prueba-7-dias, protocolo movil-reloj (v3).


Mismo codigo que `PadelPulse-7.3.2/PadelPulse-Movil` y `PadelPulse-7.3.2/PadelPulse-WearOS`,
sin cambiar nada de las apps. Solo se juntan:

- `mobile/` = app del movil (versionCode 735)
- `wear/`   = app del reloj (versionCode 7350)
- Una sola `keystore.properties` aqui, en esta carpeta (sirve para las dos).

## Pasos
1. Copia tu `keystore.properties` a esta carpeta (junto a `settings.gradle.kts`).
   `storeFile` con ruta absoluta y barras normales (/).
2. Android Studio > Open > esta carpeta. Sync.
   Si ofrece actualizar el Android Gradle Plugin o Gradle: **NO** (tiene que seguir en AGP 9.3.0 y Gradle 9.5.0).
3. Para probar: arriba, en el menu de Run, elige
   - `mobile` + el movil (OPPO), o
   - `wear` + el reloj.
   Las dos apps tienen el mismo applicationId: si eliges mal, la del reloj se instala en el movil.
4. Para subir: Build > Generate Signed App Bundle > elige el modulo `mobile` o `wear` > release.
   - movil: `mobile/build/outputs/bundle/release/mobile-release.aab`
   - reloj: `wear/build/outputs/bundle/release/wear-release.aab`
   SHA1 de los dos: 17:97:E9:54:40:CE:A3:89:07:BD:39:DE:98:30:8C:2E:DB:FC:77:D5

No edites archivos con PowerShell (Set-Content, -replace...): rompe `code.html`.

## Cambios de esta carpeta (sincronizacion gratis y arreglo de "El reloj no contesta")
- Unir y sincronizar movil y reloj es gratis para todos. El arbitro por voz del marcador grande, tambien.
  Premium sigue siendo: sin anuncios, 3 y 5 sets, historial y estadisticas.
- Con la app abierta, cada mensaje se atiende en la propia pantalla (MainActivity del movil y del reloj),
  sin depender de que el sistema arranque el servicio en segundo plano (en OPPO/ColorOS a veces no lo hace).
  Los repetidos se descartan por su numero de secuencia.
- Version 7.3.3: versionCode 733 (movil) y 7330 (reloj). Las AAB 7.3.2 firmadas antes NO valen.

## Continuar con Google (7.3.3)
- Boton "Continuar con Google" en la pantalla de entrar/registrarse del movil (solo en la app).
- Para que aparezca: pega el ID de cliente OAuth "Aplicacion web" en
  `mobile/src/main/res/values/google.xml` (sustituye PON_AQUI_EL_ID_DE_CLIENTE_WEB). Es publico.
  El secreto NO va en la app: solo en Supabase > Authentication > Providers > Google.
- Google Cloud: clientes OAuth "Android" con el paquete padelpulseapp2.netlify.app y el SHA1 de tu clave
  (17:97:E9:54:40:CE:A3:89:07:BD:39:DE:98:30:8C:2E:DB:FC:77:D5) y otro con el SHA1 de la firma de Google Play (A9:D0:29:4B:8C:99:E6:7E:10:23:01:CF:76:B5:66:46:1A:5E:5C:98).
- El reloj no cambia: recibe la sesion del movil como siempre.

## 7.3.4 (solo movil, versionCode 734) - "Tester vitalicio 2026"
- El reloj NO cambia: sigue siendo 7330 (la 7.3.3). Solo se sube la AAB del movil.
- Supabase: tabla `premium_testers` (correo, etiqueta "Tester vitalicio 2026", activo).
  Funcion `soy_tester()`: contesta si/no para la cuenta que ha entrado (correo verificado).
  La lista no se puede leer desde la app.
- App: al entrar (Google o correo) pregunta a soy_tester(). Si es tester: Premium sin pagar,
  sin anuncios, 3 y 5 sets, historial y el reloj lo recibe. Al cerrar sesion se quita.
- Clientes normales: igual que antes, pagan por Google Play.
- Anadir un tester (Supabase > SQL Editor):
    insert into public.premium_testers (email) values ('correo@gmail.com');
  Quitarlo: update public.premium_testers set active = false where email = 'correo@gmail.com';
