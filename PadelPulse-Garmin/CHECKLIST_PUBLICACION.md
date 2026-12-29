# Checklist de publicación · PadelPulse Live para Garmin

> **No se publica ni se envía a revisión sin el OK de Eduardo.**

## 1. Compilar (PC de Eduardo)
- [ ] SDK Manager instalado, último SDK y los 11 relojes del `manifest.xml` descargados
- [ ] Extensión Monkey C en VS Code y *Verify Installation* correcto
- [ ] Clave de desarrollador generada y guardada **fuera del repo** con copia de seguridad (como el .jks)
- [ ] *Build for Device* sin errores en fenix7 (los warnings del icono se pueden ignorar)
- [ ] Si algún id de reloj da error, quitarlo del manifest o descargarlo y anotar cuál

## 2. Probar en el simulador
Relojes: **fenix7** (260 px, botones + táctil), **fr265** (416 px AMOLED), **venu3** (454 px, 2 botones),
**vivoactive5** (390 px) y **fr255** (sin táctil). Revisa cada punto en español y en inglés (*Settings > Language*).
- [ ] Se abre sin errores y se ve el icono en el menú de apps
- [ ] Los números grandes no tocan el nombre de la pareja ni el recuadro de juegos
- [ ] ARRIBA / ABAJO suman a A / B; tocar arriba / abajo también (en los táctiles)
- [ ] Deslizar no suma puntos
- [ ] 40-40 muestra IGUALES; un punto más da VENTAJA y "AD"; vuelve a IGUALES si la pierde
- [ ] 6-4 y 7-5 terminan el partido; 6-5 no
- [ ] 6-6 entra en TIE-BREAK; 7-5 en el tie-break acaba el set como 7-6; 7-6 en el tie-break no
- [ ] La pelota cambia de pareja cada juego y en el tie-break tras el 1er punto y luego cada 2
- [ ] BOLA DE SET aparece solo cuando el siguiente punto da el set
- [ ] ATRÁS deshace; deshacer el punto final reabre el partido
- [ ] ATRÁS sin nada que deshacer pregunta si salir
- [ ] Menú: los 5 puntos funcionan; "Nuevo partido" con No no borra y con Sí sí borra
- [ ] Salir y volver a entrar: el partido sigue igual
- [ ] Vibración: punto, juego, tie-break y fin distintos (en el reloj de verdad)
- [ ] El tiempo de partido corre desde el primer punto y se para al terminar
- [ ] Sacar las capturas reales del simulador (*File > Save Screenshot*) para la ficha

## 3. Probar en un reloj de verdad (si tienes uno)
- [ ] Copiar el `.prg` al reloj (carpeta `GARMIN/APPS` por USB) y jugar un set real
- [ ] Legible al sol y con el brazo en movimiento
- [ ] Con las manos sudadas: ¿se pulsa algo sin querer? Si molesta el táctil, se puede apagar en el reloj

## 4. Ficha de la tienda (Connect IQ Store > Developer Dashboard)
- [ ] Cuenta de desarrollador Garmin activa (y, si la tienda lo pide, perfil de empresa EBLDigital)
- [ ] Nombre, resumen y descripción ES/EN de `FICHA_TIENDA.md`
- [ ] Icono 500x500, cabecera 1440x720, capturas (mejor las del simulador)
- [ ] Gratis; sin compras dentro de la app; sin merchant
- [ ] Email y web de soporte; política de privacidad: "no recoge datos"
- [ ] Subir el `.iq` de *Export Project* (no el `.prg`)
- [ ] Revisar que la lista de relojes que muestra la tienda es la del manifest

## 5. Solo con el OK de Eduardo
- [ ] Enviar a revisión
- [ ] Publicar
