// Pruebas de la logica del marcador (source/ScoreEngine.mc).
//
// Monkey C solo corre con el SDK de Garmin. Este fichero copia la logica de
// ScoreEngine.mc linea a linea en JavaScript (prototype/engine.js) y
// juega partidos completos para comprobar las reglas.
// Ejecutar:  node tests/engine_test.js
// Si cambias ScoreEngine.mc, cambia tambien prototype/engine.js.

const { ScoreEngine, EV_NONE, EV_POINT, EV_GAME, EV_TIEBREAK, EV_MATCH } = require('../prototype/engine.js');

// ---------------- pruebas ----------------
let fails = 0, passes = 0;
function eq(a, b, msg) {
    const A = JSON.stringify(a), B = JSON.stringify(b);
    if (A === B) passes++; else { fails++; console.log('FALLA: ' + msg + '\n   esperado ' + B + '\n   obtenido ' + A); }
}
const T = 1000;
function play(e, seq) { let ev; for (const c of seq) ev = e.addPoint(c === 'A' ? 0 : 1, T); return ev; }
const game = (t) => t.repeat(4);
const view = (e) => e.pointText(0) + '-' + e.pointText(1);

// 1. Puntos normales 0, 15, 30, 40 y juego
{
    const e = new ScoreEngine();
    eq(view(e), '0-0', 'inicio');
    e.addPoint(0, T); eq(view(e), '15-0', '15-0');
    e.addPoint(0, T); eq(view(e), '30-0', '30-0');
    e.addPoint(1, T); eq(view(e), '30-15', '30-15');
    e.addPoint(0, T); eq(view(e), '40-15', '40-15');
    eq(e.addPoint(0, T), EV_GAME, 'juego devuelve EV_GAME');
    eq([e.games, view(e)], [[1, 0], '0-0'], 'juego para A, puntos a cero');
}
// 2. Iguales y ventaja
{
    const e = new ScoreEngine();
    play(e, 'AAABBB'); eq([view(e), e.deuceState()], ['40-40', 2], 'iguales');
    play(e, 'A'); eq([view(e), e.deuceState()], ['AD-40', 0], 'ventaja A');
    play(e, 'B'); eq([view(e), e.deuceState(), e.pts], ['40-40', 2, [3, 3]], 'vuelta a iguales (se guarda 3-3)');
    play(e, 'B'); eq([view(e), e.deuceState()], ['40-AD', 1], 'ventaja B');
    play(e, 'BA'.slice(0, 1)); eq([e.games, view(e)], [[0, 1], '0-0'], 'B gana el juego tras ventaja');
    // muchas iguales seguidas
    const f = new ScoreEngine(); play(f, 'AAABBB' + 'AB'.repeat(20)); eq([view(f), f.games], ['40-40', [0, 0]], '20 iguales seguidas');
    play(f, 'AA'); eq(f.games, [1, 0], 'A gana tras 20 iguales');
}
// 3. Set 6-4 y fin de partido
{
    const e = new ScoreEngine();
    let ev = play(e, (game('A') + game('B')).repeat(4) + game('A'));
    eq([e.games, ev, e.isOver()], [[5, 4], EV_GAME, false], '5-4');
    play(e, 'AAA'); eq(e.isSetPoint(0), true, 'bola de set A a 40-0 con 5-4');
    ev = play(e, 'A');
    eq([e.games, ev, e.winner], [[6, 4], EV_MATCH, 0], 'A gana 6-4');
    eq(e.addPoint(1, T), EV_NONE, 'tras el final los puntos no cuentan');
    eq(e.games, [6, 4], 'marcador final intacto');
}
// 4. 6-5 no acaba; 7-5 si
{
    const e = new ScoreEngine();
    play(e, (game('A') + game('B')).repeat(5));      // 5-5
    let ev = play(e, game('A')); eq([e.games, ev, e.isOver()], [[6, 5], EV_GAME, false], '6-5 sigue');
    ev = play(e, game('A')); eq([e.games, ev, e.winner], [[7, 5], EV_MATCH, 0], '7-5 gana A');
}
// 5. 6-6 -> tie-break a 7
{
    const e = new ScoreEngine();
    let ev = play(e, (game('A') + game('B')).repeat(6));
    eq([e.games, ev, e.inTb], [[6, 6], EV_TIEBREAK, true], '6-6 tie-break');
    eq(view(e), '0-0', 'tie-break empieza 0-0');
    play(e, 'AAAAAA'); eq([view(e), e.isSetPoint(0)], ['6-0', true], '6-0 en tie-break: bola de set');
    ev = play(e, 'A'); eq([e.games, ev, e.winner], [[7, 6], EV_MATCH, 0], 'tie-break 7-0: set 7-6');
}
// 6. Tie-break con diferencia de 2 (8-6, 12-10)
{
    const e = new ScoreEngine();
    play(e, (game('A') + game('B')).repeat(6));
    play(e, 'AB'.repeat(6)); eq(view(e), '6-6', '6-6 en tie-break');
    let ev = play(e, 'A'); eq([view(e), ev, e.isOver()], ['7-6', EV_POINT, false], '7-6 en tie-break no acaba');
    ev = play(e, 'B'); eq(view(e), '7-7', '7-7');
    play(e, 'AB'.repeat(3)); eq(view(e), '10-10', '10-10');
    ev = play(e, 'BB'); eq([e.games, ev, e.winner], [[6, 7], EV_MATCH, 1], 'B gana 12-10: set 6-7');
}
// 7. Saque: cambia cada juego; en el tie-break tras el 1er punto y luego cada 2
{
    const e = new ScoreEngine();
    eq(e.server, 0, 'empieza sacando A');
    play(e, game('B')); eq(e.server, 1, 'tras 1 juego saca B');
    play(e, game('B')); eq(e.server, 0, 'tras 2 juegos saca A');
    const f = new ScoreEngine();
    play(f, (game('A') + game('B')).repeat(6));      // 12 juegos: vuelve a sacar A
    eq(f.server, 0, 'al empezar el tie-break saca A');
    const seq = [];
    for (let i = 0; i < 7; i++) { f.addPoint(i % 2, T); seq.push(f.server); }
    // tras punto 1 cambia (B), tras 2 sigue B, tras 3 cambia (A), 4 A, 5 B, 6 B, 7 A
    eq(seq, [1, 1, 0, 0, 1, 1, 0], 'rotacion del saque en tie-break');
}
// 8. Deshacer
{
    const e = new ScoreEngine();
    eq(e.undo(), false, 'nada que deshacer al inicio');
    play(e, 'AAA'); e.undo(); eq(view(e), '30-0', 'deshacer un punto');
    play(e, 'AA'); eq(e.games, [1, 0], 'juego');
    e.undo(); eq([e.games, view(e), e.server], [[0, 0], '40-0', 0], 'deshacer el punto que gano el juego (y el saque)');
    // deshacer el final del partido
    const f = new ScoreEngine();
    play(f, game('A').repeat(6)); eq(f.winner, 0, '6-0');
    f.undo(); eq([f.isOver(), f.games, view(f), f.endSec], [false, [5, 0], '40-0', 0], 'deshacer el punto final reabre el partido');
    // deshacer la entrada en tie-break
    const g = new ScoreEngine();
    play(g, (game('A') + game('B')).repeat(6)); g.undo();
    eq([g.inTb, g.games, view(g)], [false, [6, 5], '0-40'], 'deshacer el juego que llevo al tie-break');
    // limite de la pila
    const h = new ScoreEngine(); play(h, 'AB'.repeat(40));
    eq(h.undoStack.length, 40, 'la pila de deshacer guarda 40 como mucho');
    // cambiar saque tambien se deshace
    const k = new ScoreEngine(); k.toggleServer(); eq(k.server, 1, 'cambiar saque'); k.undo(); eq(k.server, 0, 'deshacer cambio de saque');
}
// 9. Nuevo partido y guardar/cargar
{
    const e = new ScoreEngine();
    play(e, game('A') + 'AB');
    const l = new ScoreEngine(); l.load();
    eq([l.games, view(l), l.undoStack.length], [[1, 0], '15-15', 6], 'se recupera el partido guardado');
    l.undo(); eq(view(l), '15-0', 'y se puede deshacer tras recuperar');
    l.newMatch(); eq([l.games, view(l), l.canUndo(), l.winner], [[0, 0], '0-0', false, -1], 'nuevo partido limpia todo');
    const m = new ScoreEngine(); m.load(); eq(m.games, [0, 0], 'el nuevo partido queda guardado');
    ScoreEngine.storage = { st: [99, 1, 2], undo: [] }; const n = new ScoreEngine(); n.load(); eq(view(n), '0-0', 'estado guardado roto: empieza de cero');
}
// 10. Tiempo de partido
{
    const e = new ScoreEngine();
    eq(e.elapsed(5000), 0, 'sin empezar: 0');
    e.addPoint(0, 1000); eq(e.elapsed(1754), 754, 'corre desde el primer punto');
    play(e, 'AAA' + game('A').repeat(5)); // termina en T=1000... forzamos fin en 4000
    const f = new ScoreEngine(); f.addPoint(0, 100); for (let i = 1; i < 24; i++) f.addPoint(0, 100 + i * 100);
    eq([f.isOver(), f.elapsed(99999)], [true, 2300], 'se para al terminar');
}
// 11. Bola de set: solo cuando el siguiente punto da el set
{
    const e = new ScoreEngine();
    play(e, game('A').repeat(5)); eq(e.isSetPoint(0), false, '5-0 y 0-0: aun no');
    play(e, 'AA'); eq(e.isSetPoint(0), false, '30-0: aun no');
    play(e, 'A'); eq([e.isSetPoint(0), e.isSetPoint(1)], [true, false], '40-0: bola de set A');
    const f = new ScoreEngine(); play(f, (game('A') + game('B')).repeat(5)); play(f, 'AAA');
    eq(f.isSetPoint(0), false, '5-5 40-0: gana juego pero no set');
    const g = new ScoreEngine(); play(g, game('A').repeat(5) + 'AAABBB'); eq(g.isSetPoint(0), false, 'iguales: no');
    play(g, 'A'); eq(g.isSetPoint(0), true, 'ventaja A con 5-0: si');
}
// 12. Partidos al azar: siempre termina con un marcador valido
{
    let seed = 7; const rnd = () => (seed = (seed * 1103515245 + 12345) % 2147483648) / 2147483648;
    let bad = 0;
    for (let m = 0; m < 2000; m++) {
        const e = new ScoreEngine(); let n = 0;
        while (!e.isOver() && n < 1000) { e.addPoint(rnd() < 0.5 ? 0 : 1, T); n++; if (rnd() < 0.05) e.undo(); }
        const [a, b] = e.games, w = e.winner, hi = Math.max(a, b), lo = Math.min(a, b);
        const valid = e.isOver() && ((hi == 6 && lo <= 4) || (hi == 7 && (lo == 5 || lo == 6))) && e.games[w] == hi;
        if (!valid) { bad++; if (bad < 4) console.log('marcador raro', e.games, w); }
    }
    eq(bad, 0, '2000 partidos al azar con deshacer: todos acaban 6-x, 7-5 o 7-6');
}

console.log(`\n${passes} pruebas bien, ${fails} fallos`);
process.exit(fails ? 1 : 0);
