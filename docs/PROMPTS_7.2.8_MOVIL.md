# 7.2.8 solo del móvil (728)

El reloj **no** se toca ni se compila: se queda con la 7270 publicada.

## A. Android Studio (Gemini)

Antes:
1. Descomprime `PadelPulse-7.2.8-movil.zip` en `C:\PadelPulse\7.2.8\`.
2. Copia tu `keystore.properties` y tu `padelpulse.jks` dentro de `PadelPulse-Movil\`.
3. Abre **solo** `PadelPulse-Movil` en Android Studio.

```
Proyecto PadelPulse Live 7.2.8, SOLO el móvil (PadelPulse-Movil), en C:\PadelPulse\7.2.8\.
NO cambies código, ni el applicationId, ni el keystore: comprueba, compila y prueba.
Si algo no compila, dime el error exacto y no lo arregles por tu cuenta.

1. PadelPulse-Movil/mobile/build.gradle.kts: versionCode 728, versionName "7.2.8".
2. En Git Bash, desde C:\PadelPulse\7.2.8\: bash tools/antes-de-compilar.sh
   No puede salir ningún FALLO. Es normal el AVISO "solo se publica el movil (728); el reloj
   se queda en 7270".
3. Build > Clean Project y Build > Generate Signed App Bundle (módulo mobile, release,
   padelpulse.jks).
4. MainActivity.kt tiene tres métodos nuevos en AndroidBridge: vibratePattern, setImmersive y
   setScreenBrightness. Tienen que compilar sin errores.
5. Dime dónde ha guardado el .aab.
```

## B. Pruebas a mano (instálalo con Run en tu móvil)

1. **Marcador grande:** con un partido empezado, gira el móvil en horizontal.
   - Sale el marcador a pantalla completa.
   - Toca una mitad para sumar un punto.
   - Botones: − para quitar un punto, ORO, STB, micrófono, silencio, VOL+, brillo, candado y ✕.
   - Toca el nombre de la pareja que saca para cambiar de jugador.
2. **Aviso del reloj** debajo del marcador (vertical):
   - en verde, «Sincronizado con OPPO Watch…», cuando el reloj habla;
   - en ámbar, «Abre PadelPulse en el reloj» y, al rato sin respuesta, «El reloj no contesta».
     Tocándolo lleva a Sincronización, que explica qué hacer.
   - La primera vez que el reloj contesta sale «⌚ Reloj sincronizado».
3. **Historial** (pestaña nueva, con la cuenta iniciada):
   - termina un partido en el móvil: sale «☁️ Partido guardado en tu cuenta»;
   - termina otro en el reloj: también se guarda en el móvil y sube.
   - Desinstala, instala y entra con tu cuenta: los partidos vuelven.
4. **Ajustes → Pantalla:** «Marcador grande al girar» y «Vibración».

**Importante:** si instalas esta prueba con Run (firma de tu `padelpulse.jks`) y el reloj viene de
Google Play, **no se hablarán**, porque las firmas no coinciden. Para probar la sincronización
instala los dos desde el mismo sitio.
