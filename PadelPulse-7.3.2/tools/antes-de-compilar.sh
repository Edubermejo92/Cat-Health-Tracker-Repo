#!/usr/bin/env bash
#
# Comprueba que la copia de trabajo esta lista para generar los AAB.
#
# Existe porque dos entregas seguidas salieron con el Kotlin nuevo y los assets
# viejos: el code.html se habia quedado atras y nadie se entera hasta que la app
# esta en manos de los testers, porque compila perfectamente.
#
# Uso:  ./tools/antes-de-compilar.sh
#
set -u
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
A="$ROOT/PadelPulse-Movil/mobile/src/main/assets"
FALLOS=0
AVISOS=0

rojo()  { printf '  \033[31mFALLO\033[0m  %s\n' "$1"; FALLOS=$((FALLOS+1)); }
ambar() { printf '  \033[33mAVISO\033[0m  %s\n' "$1"; AVISOS=$((AVISOS+1)); }
# Carpeta del proyecto (PadelPulse-Movil / PadelPulse-WearOS) de un build.gradle.kts.
# Entre comillas: en Windows la ruta suele tener espacios ("... - RELOJ").
modulo() { basename "$(dirname "$(dirname "$1")")"; }
verde() { printf '  \033[32mOK\033[0m     %s\n' "$1"; }

echo "Comprobando la copia de trabajo..."
echo

# ── 1. Los assets del movil son los que tocan ────────────────────────────────
if [ ! -f "$A/code.html" ]; then
    rojo "no existe mobile/src/main/assets/code.html"
else
    # Ojo: "Google Play" es legitimo. Lo que no puede estar es el login.
    # 'goToAuth' contiene "oAuth", asi que nada de buscar oauth suelto.
    n_google=$(grep -ciE 'con google|with google|GoogleAuth|signInWithGoogle|accounts\.google' "$A/code.html" || true)
    if [ "$n_google" -gt 0 ]; then
        rojo "code.html todavia tiene 'entrar con Google' ($n_google): son los assets VIEJOS"
    else
        verde "code.html no tiene rastro de 'entrar con Google'"
    fi
    if grep -qE 'askAI|AI_PROVIDERS|aiKey' "$A/code.html"; then
        rojo "code.html todavia tiene el arbitro IA: son los assets VIEJOS"
    else
        verde "code.html no tiene rastro del arbitro IA"
    fi

    for marca in syncRev showWheel marcadorCantado shareInvite; do
        if grep -q "$marca" "$A/code.html"; then
            verde "code.html tiene $marca"
        else
            rojo "code.html NO tiene $marca: son los assets VIEJOS"
        fi
    done
fi

# ── 2. Nada de sobra en assets ───────────────────────────────────────────────
# Descomprimir un ZIP encima reemplaza lo que coincide, pero nunca borra lo que
# sobra. Esos restos son la senal de que la carpeta no se limpio.
for sobra in index.html netlify.toml _headers watch_code.html; do
    if [ -e "$A/$sobra" ]; then
        rojo "sobra $sobra en los assets del movil: borra la carpeta y vuelve a descomprimir"
    fi
done
if [ -d "$ROOT/PadelPulse-WearOS/app/src/main/assets" ]; then
    rojo "el reloj no debe tener carpeta assets, y la tiene"
else
    verde "el reloj no tiene assets, como debe ser"
fi

# ── 3. Las versiones cuadran entre si ────────────────────────────────────────
vm=$(grep -oE 'versionCode = [0-9]+'  "$ROOT/PadelPulse-Movil/mobile/build.gradle.kts" | grep -oE '[0-9]+')
vw=$(grep -oE 'versionCode = [0-9]+'  "$ROOT/PadelPulse-WearOS/app/build.gradle.kts"   | grep -oE '[0-9]+')
nm=$(grep -oE 'versionName = "[^"]+"' "$ROOT/PadelPulse-Movil/mobile/build.gradle.kts" | cut -d'"' -f2)
nw=$(grep -oE 'versionName = "[^"]+"' "$ROOT/PadelPulse-WearOS/app/build.gradle.kts"   | cut -d'"' -f2)
web=$(grep -oE "WEB_VERSION = '[^']+'" "$A/code.html" 2>/dev/null | cut -d"'" -f2)

# Version solo del movil (el reloj no se publica esta vez): el reloj se queda
# con una version anterior y no hace falta compilarlo.
SOLO_MOVIL=0
if [ "$vw" = "$((vm * 10))" ]; then
    verde "versionCode: movil $vm, reloj $vw"
elif [ "$vw" -lt "$((vm * 10))" ]; then
    SOLO_MOVIL=1
    ambar "el reloj va por detras ($vw, $nw) y el movil en $vm: compila y sube el reloj solo si Play todavia no tiene el $vw"
else
    rojo  "el versionCode del reloj ($vw) deberia ser el del movil por diez ($((vm * 10)))"
fi
if [ "$nm" = "$nw" ]; then
    verde "versionName $nm en las dos apps"
elif [ "$SOLO_MOVIL" = "1" ]; then
    verde "versionName del movil $nm (reloj en $nw)"
else
    rojo  "versionName distinto: movil $nm, reloj $nw"
fi
[ "$web" = "$nm" ] \
    && verde "WEB_VERSION $web coincide" \
    || rojo  "WEB_VERSION ($web) no coincide con versionName ($nm)"

for f in "PadelPulse-Movil/mobile/src/main/java/padelpulseapp2/netlify/app/MainActivity.kt" \
         "PadelPulse-WearOS/app/src/main/java/padelpulseapp2/netlify/app/MainActivity.kt"; do
    av=$(grep -oE 'APP_VERSION = "[^"]+"' "$ROOT/$f" | cut -d'"' -f2)
    [ "$SOLO_MOVIL" = "1" ] && [ "$av" = "$nw" ] && continue
    [ "$av" = "$nm" ] || rojo "APP_VERSION ($av) no coincide con $nm en ${f%%/*}"
done

# ── 4. El protocolo, igual en los dos lados ──────────────────────────────────
pm=$(grep -oE 'PROTO_VERSION = [0-9]+' "$ROOT/PadelPulse-Movil/mobile/src/main/java/padelpulseapp2/netlify/app/sync/SyncProtocol.kt" 2>/dev/null | grep -oE '[0-9]+')
pw=$(grep -oE 'PROTO_VERSION = [0-9]+' "$ROOT/PadelPulse-WearOS/app/src/main/java/padelpulseapp2/netlify/app/sync/SyncProtocol.kt"   2>/dev/null | grep -oE '[0-9]+')
if [ -n "${pm:-}" ] && [ -n "${pw:-}" ]; then
    [ "$pm" = "$pw" ] && verde "protocolo v$pm en las dos apps" || rojo "protocolo distinto: movil v$pm, reloj v$pw"
fi

for m in "PadelPulse-Movil/mobile/src/main/AndroidManifest.xml" \
         "PadelPulse-WearOS/app/src/main/AndroidManifest.xml"; do
    grep -q 'pathPrefix="/padel"' "$ROOT/$m" \
        || rojo "falta pathPrefix=\"/padel\" en $m"
done
grep -q 'wearable.standalone' "$ROOT/PadelPulse-WearOS/app/src/main/AndroidManifest.xml" \
  && grep -A1 'wearable.standalone' "$ROOT/PadelPulse-WearOS/app/src/main/AndroidManifest.xml" | grep -q 'value="false"' \
  && verde "standalone=false: Play instalara sola la app en el reloj" \
  || rojo "standalone deberia ser false"
# Orientacion fija en el reloj = funcion obligatoria screen.portrait = Play no
# deja instalarla en ningun Wear OS (rechazo del 7260, noviembre de 2026).
WM="$ROOT/PadelPulse-WearOS/app/src/main/AndroidManifest.xml"
grep -q 'android:screenOrientation' "$WM" \
  && rojo "el reloj tiene android:screenOrientation: quitalo (Play exige screen.portrait y los relojes no la tienen)" \
  || verde "el reloj no fija orientacion"
grep -q 'android.hardware.screen.portrait" android:required="false"' "$WM" \
  && verde "screen.portrait declarada como opcional en el reloj" \
  || rojo "falta <uses-feature android:name=\"android.hardware.screen.portrait\" android:required=\"false\" /> en el reloj"
# La release del reloj con R8 se cerraba al abrirla desde Play (la debug, sin
# R8, abria bien). Las dos apps van sin minificar.
for g in "$ROOT/PadelPulse-WearOS/app/build.gradle.kts" "$ROOT/PadelPulse-Movil/mobile/build.gradle.kts"; do
    grep -q 'isMinifyEnabled = true' "$g" \
      && rojo "isMinifyEnabled = true en $(modulo "$g"): la version de Play se cierra al abrir" \
      || verde "sin R8 en $(modulo "$g")"
done
# Play exige targetSdk 35 como minimo (rechazo de la 7150, que salio con 34)
for g in "$ROOT/PadelPulse-WearOS/app/build.gradle.kts" "$ROOT/PadelPulse-Movil/mobile/build.gradle.kts"; do
    t=$(grep -oE 'targetSdk = [0-9]+' "$g" | grep -oE '[0-9]+')
    [ "${t:-0}" -ge 35 ] \
      && verde "targetSdk $t en $(modulo "$g")" \
      || rojo "targetSdk ${t:-?} en $(modulo "$g"): Play exige 35 o mas"
done
grep -q 'MatchOngoingService' "$ROOT/PadelPulse-WearOS/app/src/main/AndroidManifest.xml" \
  && verde "MatchOngoingService declarado (calidad Wear OS)" \
  || rojo "falta MatchOngoingService en el manifiesto del reloj"

# ── 5. Tailwind al dia ───────────────────────────────────────────────────────
if [ -f "$A/tailwind.css" ] && [ "$A/code.html" -nt "$A/tailwind.css" ]; then
    ambar "code.html es mas nuevo que tailwind.css: pasa ./tools/build-web-assets.sh"
fi

# ── 5b. La voz: misma gramatica en las dos apps ─────────────────────────────
G="$ROOT/tools/voice_grammar.json"
if cmp -s "$G" "$ROOT/PadelPulse-WearOS/app/src/main/res/raw/voice_grammar.json"; then
    verde "gramatica de voz del reloj al dia"
else
    rojo "la gramatica de voz del reloj no coincide: pasa ./tools/sync-voice.sh"
fi
# En Windows "python3" suele ser el acceso directo de la Microsoft Store, que no
# ejecuta nada: se busca un Python de verdad.
PY_BIN=""
for c in python3 python py; do
    if "$c" -c 'import sys; sys.exit(0 if sys.version_info[0] == 3 else 1)' >/dev/null 2>&1; then
        PY_BIN="$c"; break
    fi
done
if [ -z "$PY_BIN" ]; then
    rojo "no hay Python 3 para comprobar la gramatica de voz del movil (instala python.org y marca 'Add to PATH')"
elif "$PY_BIN" - "$G" "$ROOT/PadelPulse-Movil/mobile/src/main/assets/code.html" <<'PY'
import json, sys
g = json.dumps(json.load(open(sys.argv[1], encoding='utf-8')), ensure_ascii=False, separators=(',', ':'))
sys.exit(0 if ('const VOICE_GRAMMAR = ' + g + ';') in open(sys.argv[2], encoding='utf-8').read() else 1)
PY
then verde "gramatica de voz del movil al dia"
else rojo "la gramatica de voz de code.html no coincide: pasa ./tools/sync-voice.sh"
fi

# ── 6. La firma ──────────────────────────────────────────────────────────────
for pr in PadelPulse-Movil PadelPulse-WearOS; do
    [ -f "$ROOT/$pr/keystore.properties" ] \
        || ambar "sin $pr/keystore.properties: el AAB saldria SIN FIRMAR"
done

echo
if [ "$FALLOS" -gt 0 ]; then
    echo "  $FALLOS fallo(s). NO compiles hasta arreglarlos."
    exit 1
fi
[ "$AVISOS" -gt 0 ] && echo "  Listo, con $AVISOS aviso(s)." || echo "  Todo en orden. Puedes compilar."
exit 0
