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

## Hecho
- [x] 22 nov: localizada la causa del aviso `screen.portrait` (orientación fija en `MainActivity`
      del reloj) y comprobada en el AAB 7260.
- [x] 22 nov: arreglado el manifiesto del reloj en el repo y añadida la comprobación a
      `tools/antes-de-compilar.sh`.
- [x] 17 nov: Supabase restaurado tras la pausa, con los datos intactos.
