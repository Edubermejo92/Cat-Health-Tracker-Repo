import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {createContext,runInContext} from 'node:vm';

const source=readFileSync(new URL('../index.html',import.meta.url),'utf8').split('<script>')[1].split('</script>')[0];

function setup(valid){
  const events=[], fields=new Map();
  function field(id){
    if(!fields.has(id)) fields.set(id,{classList:{add(){},remove(){}},reset(){},focus(){}});
    return fields.get(id);
  }
  const context=createContext({
    URL,URLSearchParams,window:{addEventListener(){}},navigator:{},
    document:{addEventListener(){},getElementById:field},
    location:{href:'https://app.test/#type=recovery&access_token=temporary&refresh_token=unused'},
    history:{replaceState(_,title,url){events.push(url);}},
    localStorage:{getItem:key=>key==='cht_session'?JSON.stringify({user:{id:'local'},access_token:'existing'}):null,
      setItem(key,value){if(key!=='cht_onboarded') events.push([key,value]);}},
    async fetch(url,{headers,method}){
      events.push([new URL(url).pathname,method,headers.Authorization]);
      if(!valid) return Response.json({message:'expired'},{status:401});
      return Response.json({id:'recovery-account',email:'recovery@example.org'});
    }
  });
  const run=script=>runInContext(script,context);
  run(source);
  run('toast=()=>{}');
  return {run,events,field};
}

test('El enlace se limpia antes de validar y nunca reemplaza la sesión del móvil',async()=>{
  const {run,events,field}=setup(true);
  await run('finishAuthRedirect()');
  assert.match(field('recovery-status').textContent,/recovery@example.org/);
  field('recovery-password').value='example-new';
  field('recovery-repeat').value='different';
  await run('saveNewPassword()');
  assert.equal(events.length,2);
  field('recovery-repeat').value='example-new';
  await run('saveNewPassword()');
  assert.deepEqual(events,['/',['/auth/v1/user','GET','Bearer temporary'],['/auth/v1/user','PUT','Bearer temporary']]);
  assert.equal(run('session.user.id'),'local');
  assert.equal(run('recovery'),null);
});

test('Un enlace caducado no habilita el cambio de contraseña',async()=>{
  const {run,events,field}=setup(false);
  await run('finishAuthRedirect()');
  assert.equal(field('recovery-form').hidden,true);
  await run('saveNewPassword()');
  assert.equal(events.length,2);
  assert.equal(run('recovery'),null);
});
