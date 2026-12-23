# PadelPulse Live 7.3.2 · un solo proyecto para el movil y el reloj

Mismo codigo que `PadelPulse-7.3.2/PadelPulse-Movil` y `PadelPulse-7.3.2/PadelPulse-WearOS`,
sin cambiar nada de las apps. Solo se juntan:

- `mobile/` = app del movil (versionCode 732)
- `wear/`   = app del reloj (versionCode 7320)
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
