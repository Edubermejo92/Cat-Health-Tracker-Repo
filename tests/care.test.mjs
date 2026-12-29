import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { createContext, runInContext } from 'node:vm';

const html = readFileSync(new URL('../index.html', import.meta.url), 'utf8');
const source = html.split('<script>')[1].split('</script>')[0];

function app() {
  const values = new Map();
  const context = createContext({
    document: { addEventListener() {} }, window: { addEventListener() {} }, navigator: {},
    localStorage: { getItem: key => values.get(key), setItem: (key, value) => values.set(key, value) }
  });
  const run = script => runInContext(script, context);
  run(source);
  return run;
}

test('Instalación limpia sin historial, avisos ni perfiles ficticios', () => {
  assert.equal(app()('historial.length + recordatorios.length + gatos.length'), 0);
});

test('Etapas por meses cumplidos con fechas locales y fin de mes', () => {
  const run = app();
  const stage = birth => run(`stageOf({birth:'${birth}'},new Date(2026,1,28))`);
  for (const [birth, label] of [
    ['', 'unknown'], ['2026-02-29','unknown'], ['2026-03-01','unknown'],
    ['2026-01-01','baby'], ['2025-12-31','kitten'], ['2025-03-01','kitten'],
    ['2025-02-28','adult'], ['2019-03-01','adult'], ['2019-02-28','mature'],
    ['2015-03-01','mature'], ['2015-02-28','senior']
  ]) assert.equal(stage(birth), label, birth);
  assert.equal(run('approximateBirth(1,new Date(2024,2,31))'),'2024-02-29');
  assert.equal(run('approximateBirth(1,new Date(2025,2,31))'),'2025-02-28');
  assert.equal(run("idealRange({birth:isoToday(), breed:'maine_coon'})"), null);
  assert.equal(run("idealRange({breed:'persa'})"), null);
});

test('Cobertura de razas y condiciones en ambos idiomas', () => {
  const run = app();
  assert.equal(run('BREEDS.length'),54);
  assert.equal(run('CONDITIONS.length'),18);
  for (const lang of ['es','en']) {
    run(`currentLang='${lang}'`);
    assert.ok(run(`BREEDS.every(b => CONDITIONS.every(k => {
      const result = careAdvice({breed:b.id,conditions:[k.id]}, 'adult');
      return result.includes(esc(breedName(b))) && result.includes(esc(k[currentLang]))
        && result.includes(esc(dietQuestion(k.id))) && !result.includes('undefined');
    }))`));
  }
});

test('El plan respeta el crecimiento y evita combinar dietas ante varios diagnósticos', () => {
  const run = app();
  const advice = stage => run(`careAdvice({conditions:['diabetes','renal']},'${stage}')`);
  assert.match(advice('kitten'), /crecimiento/);
  assert.match(advice('senior'), /No mezcles piensos/);
  assert.match(advice('baby'), /leche materna/);
  assert.doesNotMatch(advice('baby'), /fósforo controlado/);
  assert.match(run("careAdvice({conditions:['<img>']})"), /&lt;img&gt;/);
  assert.ok(run("needsFeedingPlan({birth:isoToday()}) && needsFeedingPlan({conditions:['diabetes']})"));
  assert.equal(run("FOODS.filter(f=>foodGroup(f)==='clinical').length"),10);
  assert.ok(run("FOODS.filter(f=>foodGroup(f)==='Sí').every(f=>!isClinicalDiet(f))"));
});

test('Los síntomas urgentes se detectan incluso sin datos de peso', () => {
  const run = app();
  run("historial=[{catId:'a',type:'sintoma',date:isoToday(),syms:['Esfuerzo al orinar']}]");
  assert.ok(run("buildVetFindings({id:'a'}).some(f=>f.lvl==='alert' && f.txt.includes('urgencias'))"));
  assert.ok(run("urgentSymptoms(['Breathing oddly'])"));
});

test('Una tarea global distingue gato, hora y día, y se puede desmarcar', () => {
  const run = app();
  run(`renderToday=()=>{}; gatos=[{id:'a'},{id:'b'}]; const reminder={id:'water'};
    setCareDone('a',reminder,'09:00',true)`);
  const complete = () => run("alarmComplete(reminder,'09:00',todayChecks())");
  assert.equal(complete(),false);
  run("setCareDone('b',reminder,'09:00',true)");
  assert.equal(complete(),true);
  assert.equal(run("alarmComplete(reminder,'10:00',todayChecks())"),false);
  run("setCareDone('b',reminder,'09:00',false)");
  assert.equal(complete(),false);
  run("isoToday=()=> '2099-01-01'");
  assert.equal(run('Object.keys(todayChecks().done).length'),0);
});

test('Se conservan las calorías totales tras descontar premios y mezclar alimentos',()=>{
  const run=app();
  for(const pct of [0,30,100]){
    const {dryGrams,wetGrams,total}=run(`rationEstimate({weight:4,factor:1.2,dry:380,wet:80,pct:${pct},treats:10})`);
    assert.ok(Math.abs(dryGrams*3.8+wetGrams*.8+10-total)<1e-8);
  }
  run('const data={weight:4,factor:1.2,dry:380,wet:80,pct:30,treats:10}');
  assert.equal(run("rationEstimate({...data,treats:40}).error"),'treats');
  assert.equal(run("rationEstimate({...data,dry:-1}).error"),'inputs');
  assert.equal(run("rationEstimate({...data,wet:0}).error"),'inputs');
  assert.equal(run("rationEstimate({...data,pct:0,wet:0}).wetGrams"),0);
  assert.equal(run("rationEstimate({...data,pct:100,dry:0}).dryGrams"),0);
});
