# PadelPulse 7.3.2 · Cómo compilar

Esta carpeta tiene los dos proyectos de la versión 7.3.2, listos para abrir en Android Studio:

| App | Carpeta | Módulo | versionCode | versionName | AAB que sale |
|---|---|---|---|---|---|
| Móvil | `PadelPulse-Movil` | `mobile` | 732 | 7.3.2 | `mobile-release.aab` |
| Reloj | `PadelPulse-WearOS` | `app` | 7320 | 7.3.2 | `app-release.aab` |

Las carpetas `PadelPulse-Movil` y `PadelPulse-WearOS` de fuera, en la raíz del repositorio, son
la copia de seguridad y no se tocan.

> **No está compilada.** El entorno donde se preparó no tiene Android SDK. Se ha comprobado
> con `tools/antes-de-compilar.sh` (0 fallos), con pruebas en el navegador del `code.html`
> y con simulaciones del pago y de los anuncios. El primer Gradle de verdad es el tuyo.

Para hacerlo con Gemini en Android Studio, el prompt está en
`docs/PROMPT_ANDROID_STUDIO_7.3.2_CARPETA.md` (en la raíz del repositorio).

---

## 1. La clave de firma (los dos proyectos)

La carpeta no lleva la clave: ni `keystore.properties` ni el `.jks`.

1. Copia **tu** `keystore.properties` en:
   - `PadelPulse-7.3.2\PadelPulse-Movil\keystore.properties`
   - `PadelPulse-7.3.2\PadelPulse-WearOS\keystore.properties`
2. Usa el **mismo** keystore en los dos: comparten applicationId (`padelpulseapp2.netlify.app`)
   y Play rechaza el AAB si la firma no coincide con la de producción.
3. Si en `storeFile` hay una ruta absoluta que sigue existiendo (por ejemplo, la del `.jks` de
   la carpeta de la 7.3.0), no hace falta copiar el `.jks`. Si es relativa, copia también el
   `.jks` junto al `keystore.properties`.

Trampas de Windows ya vistas:

- **`keystore.properties` debe estar en UTF-8 sin BOM.** Con BOM sale
  `getProperty(...) must not be null`.
- **`storeFile` debe ser una ruta absoluta con barras normales**, por ejemplo
  `C:/Users/Edu/claves/padelpulse.jks`.
- **Si Gradle dice "Several environment variables ... Android Preferences folder"**, sobra
  `ANDROID_PREFS_ROOT`: deja solo `ANDROID_USER_HOME`.
- **Si el keytool en español falla con `MissingFormatArgumentException`**, ejecútalo en
  inglés (paso 5).

Sin `keystore.properties`, el comprobador avisa: `el AAB saldria SIN FIRMAR`.

## 2. Comprobar antes de abrir

En Git Bash, desde `PadelPulse-7.3.2`:

```bash
bash tools/antes-de-compilar.sh
```

No puede salir ningún **FALLO**. Debe decir `versionCode: movil 732, reloj 7320` y
`versionName 7.3.2 en las dos apps`. Si ya copiaste la clave, tampoco deben salir los avisos
de keystore.

## 3. Abrir cada proyecto por separado

- **Ventana 1:** File › Open › `PadelPulse-7.3.2\PadelPulse-WearOS`
- **Ventana 2:** File › Open › `PadelPulse-7.3.2\PadelPulse-Movil`

No abras la carpeta `PadelPulse-7.3.2` entera: cada proyecto tiene su `settings.gradle.kts`,
`gradlew` y `gradle/wrapper`.

En cada ventana, haz File › Sync Project with Gradle Files. La primera vez el reloj descarga
Compose 1.7.0 y Wear Compose 1.4.1, así que necesita internet. Si Android Studio crea
`local.properties` con la ruta del SDK, es normal: no se sube al repositorio.

## 4. Generar los App Bundles firmados (release)

En cada ventana:

1. Build › Clean Project.
2. Build › Generate Signed App Bundle or APK › **Android App Bundle**.
3. Elige tu keystore: los datos ya vienen de `keystore.properties` si Android Studio los
   rellena; si no, los escribes tú, y nunca se guardan en el repositorio.
4. Variante: **release**.

Dónde quedan:

- **Reloj:** `PadelPulse-7.3.2\PadelPulse-WearOS\app\build\outputs\bundle\release\app-release.aab`
- **Móvil:** `PadelPulse-7.3.2\PadelPulse-Movil\mobile\build\outputs\bundle\release\mobile-release.aab`

Si Android Studio los deja en otra carpeta (algunas versiones usan `app\release\` o
`mobile\release\`), la ventana de "Generate Signed Bundle" enseña un enlace **locate** con la
ruta exacta.

Sin Android Studio, la línea de comandos equivalente, desde cada carpeta de proyecto:

```bat
gradlew.bat clean :app:bundleRelease       (en PadelPulse-WearOS)
gradlew.bat clean :mobile:bundleRelease    (en PadelPulse-Movil)
```

## 5. Comprobar la firma de los dos AAB

Las dos huellas SHA1 tienen que ser **iguales** a esta:

```
17:97:E9:54:40:CE:A3:89:07:BD:39:DE:98:30:8C:2E:DB:FC:77:D5
```

Con el keytool de Android Studio, en inglés:

```bat
"C:\Program Files\Android\Android Studio\jbr\bin\java.exe" "-Duser.language=en" sun.security.tools.keytool.Main -printcert -jarfile RUTA\app-release.aab
"C:\Program Files\Android\Android Studio\jbr\bin\java.exe" "-Duser.language=en" sun.security.tools.keytool.Main -printcert -jarfile RUTA\mobile-release.aab
```

## 6. Probar el reloj antes de subir

1. Con el reloj conectado por depuración inalámbrica, en la ventana de `PadelPulse-WearOS`,
   pulsa Run 'app'. Si sale `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, desinstala antes PadelPulse
   del reloj.
2. Comprueba:
   - ¿Abre?
   - ¿Llega al marcador?
   - ¿Suma puntos?
3. Si sale la pantalla «PadelPulse se cerró», haz una foto: ahí está el error real de la vez
   anterior.
4. Si se cierra, saca el registro y pásamelo:

   ```bat
   adb logcat -d -b crash > "%USERPROFILE%\Desktop\crash7320.txt"
   ```

## 7. Probar el pago en el móvil

Para esta prueba necesitas una cuenta de probador de licencias en Play Console y la app
instalada desde Play (prueba interna). Abre el muro:

- **Debe pasar:** el precio (1,19 € al mes, 7 días gratis) aparece solo, sin reiniciar.
- **Si se queda en «Cargando…»**, guarda el registro y pásamelo:

  ```bat
  adb logcat -d -s PadelPulseBilling BillingClient > pago732.txt
  ```

---

### Qué cambia en esta carpeta frente a las originales

Solo cambian 4 archivos del móvil. El reloj es idéntico al de la copia de seguridad (7320).

- **`mobile/src/main/java/padelpulseapp2/netlify/app/billing/PremiumBilling.kt`**: el adjunto
  de Edu, sin tocar.
  - Abre otra conexión si la primera no contesta en 6 s.
  - Aprovecha la primera si contesta tarde.
  - Vuelve a pedir el precio a los 2, 6, 12, 20, 35 y 65 s.
- **`mobile/src/main/java/padelpulseapp2/netlify/app/ads/AdsManager.kt`**:
  - Si falla, la consulta del consentimiento se reintenta a los 5, 15 y 30 s, y también al
    volver a la app.
  - Nunca se piden anuncios sin `canRequestAds()`.
  - Avisa cuando el SDK termina de arrancar.
- **`mobile/src/main/java/padelpulseapp2/netlify/app/MainActivity.kt`**:
  - Al volver a la app, reintenta el consentimiento.
  - Cuando el SDK está listo, llama a `PPAds.sync()` en la web, para que salga el banner si ya
    estabas en Historial o Salud.
- **`mobile/src/main/assets/code.html`**:
  - `window.PPPremium`, `window.PPAds` y `window.Auth`. Sin esto, el aviso del móvil «ya ha
    llegado el precio» no llegaba a la web. Era la causa de que el muro se quedara en
    «Cargando el precio de Google Play…» cuando Play contestaba después de abrir la web.
  - Estadísticas: fuera Hold Saque, Break Conv., Breaks, Eficiencia e Índice Rendim. (eran
    estimaciones).
  - Sin puntos, «% Puntos» enseña «–» en los dos lados, con barras iguales.
  - **Marcador en vertical** (solo cambia el estilo, en horizontal y en el ordenador se ve
    igual que antes):
    - Marcador grande: en un móvil de 640-800 px de alto los puntos de la pareja B salían
      cortados abajo. Ahora los puntos se ajustan a la altura, los botones van en 2 filas y
      SET, sets y reloj en una línea. Cabe entero de 360x600 a 412x900, también con el
      partido acabado y el botón «Nueva partida».
    - Marcador normal (Premium): los botones de abajo (− pareja, Deshacer, Corregir, Faltas,
      Nueva, Fin) quedaban tapados. Ahora se compacta según la altura. En pantallas muy bajas
      se ocultan el pulso, las kcal y el aviso «Sin reloj», que también están en Salud y en
      Sincronización. Si aun así no cabe (letra del sistema muy grande), se desliza.

> **No dejes que Gemini edite `code.html`.** Es un archivo de 540 KB y los reemplazos con
> PowerShell lo rompen. Si hace falta cambiarlo, se cambia aquí y se prueba en el navegador.
