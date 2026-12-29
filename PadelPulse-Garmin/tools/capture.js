// Prueba el prototipo con botones y toques y saca las capturas de la tienda.
// Uso: node tools/capture.js   (necesita Playwright)
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
const ROOT = path.resolve(__dirname, '..');
(async () => {
  const b = await chromium.launch(); const p = await b.newPage({ deviceScaleFactor: 1 });
  const errs = []; p.on('pageerror', e => errs.push(e.message));
  await p.goto('file://' + ROOT + '/prototype/index.html'); await p.waitForTimeout(400);
  let fails = 0; const eq = (a, b, m) => { if (JSON.stringify(a) !== JSON.stringify(b)) { fails++; console.log('FALLA', m, JSON.stringify(a), '!=', JSON.stringify(b)); } else console.log('ok  ', m); };
  const st = () => p.evaluate(() => ({ v: PP.engine.pointText(0) + '-' + PP.engine.pointText(1), g: PP.engine.games, s: PP.stack.map(x => x.type), srv: PP.engine.server, over: PP.engine.isOver() }));
  const key = async (k, n = 1) => { for (let i = 0; i < n; i++) await p.keyboard.press(k); };

  // --- controles ---
  await key('ArrowUp'); eq((await st()).v, '15-0', 'ARRIBA = punto A');
  await key('ArrowDown', 2); eq((await st()).v, '15-30', 'ABAJO = punto B');
  await key('Escape'); eq((await st()).v, '15-15', 'ATRAS = deshacer');
  const box = await p.locator('#c').boundingBox();
  await p.mouse.click(box.x + box.width / 2, box.y + box.height * 0.25); eq((await st()).v, '30-15', 'tocar arriba = punto A');
  await p.mouse.click(box.x + box.width / 2, box.y + box.height * 0.75); eq((await st()).v, '30-30', 'tocar abajo = punto B');
  await key('Enter'); eq((await st()).s, ['menu'], 'START abre el menu');
  await key('ArrowDown'); await key('Enter'); eq([(await st()).s, (await st()).srv], [[], 1], 'menu > cambiar saque');
  await key('Enter'); await key('ArrowDown', 2); await key('Enter'); eq((await st()).s, ['confirm'], 'menu > nuevo partido pide confirmar');
  await key('Enter'); eq([(await st()).v, (await st()).s], ['30-30', []], 'confirmar con No: no borra');
  await key('Enter'); await key('ArrowDown', 2); await key('Enter'); await key('ArrowUp'); await key('Enter');
  eq([(await st()).v, (await st()).g], ['0-0', [0, 0]], 'confirmar con Si: partido nuevo');
  await key('Escape'); eq((await st()).s, ['confirm'], 'ATRAS sin nada que deshacer pregunta si salir');
  await key('Escape'); eq((await st()).s, [], 'ATRAS en la pregunta: vuelve al marcador');
  await key('Enter'); await key('Enter'); eq((await st()).s, [], 'menu > deshacer sin nada: aviso, sin romper');
  await key('Enter'); await key('ArrowDown', 3); await key('Enter'); eq((await st()).s, ['help'], 'menu > controles');
  await key('Escape'); eq((await st()).s, [], 'ATRAS cierra controles');

  // --- capturas ---
  const out = path.join(ROOT, 'store', 'screenshots'); fs.mkdirSync(out, { recursive: true });
  const shot = async (name) => {
    await p.evaluate(() => PP.draw());
    const data = await p.evaluate(() => document.getElementById('c').toDataURL('image/png'));
    fs.writeFileSync(path.join(out, name + '.png'), Buffer.from(data.split(',')[1], 'base64'));
  };
  const setup = (lang, devc, seq, extra) => p.evaluate(([lang, devc, seq, extra]) => {
    PP.setDevice(devc); PP.setLang(lang); const e = new (PP.engine.constructor)(); PP.engine = e; PP.stack.length = 0; PP.clearToast();
    let t = 1000; for (const c of seq) { t += 31; e.addPoint(c == 'A' ? 0 : 1, t); }
    PP.setNow(t + (extra || 0)); if (e.startSec) { e.startSec = t - 1754; }
  }, [lang, devc, seq, extra]);
  const G = (t) => t.repeat(4);
  for (const [lang, devc] of [['es', 'fr265'], ['en', 'fr265'], ['es', 'fenix7']]) {
    const sfx = '_' + lang + '_' + devc;
    await setup(lang, devc, ''); await shot('01_inicio' + sfx);
    await setup(lang, devc, G('A') + G('B') + G('A') + G('B') + G('A') + 'AABAB'); await shot('02_partido' + sfx);
    await setup(lang, devc, G('A') + G('B') + G('A') + 'AAABBBA'); await shot('03_ventaja' + sfx);
    await setup(lang, devc, (G('A') + G('B')).repeat(6) + 'ABAABBA'); await shot('04_tiebreak' + sfx);
    await setup(lang, devc, (G('A') + G('B')).repeat(4) + G('A') + 'AAA'); await shot('05_bola_de_set' + sfx);
    await setup(lang, devc, (G('A') + G('B')).repeat(4) + G('A') + G('A')); await shot('06_fin' + sfx);
    await setup(lang, devc, G('A') + 'AB'); await p.evaluate(() => PP.onStart()); await shot('07_menu' + sfx);
  }
  console.log('errores JS:', errs); await b.close(); process.exit(fails || errs.length ? 1 : 0);
})();
