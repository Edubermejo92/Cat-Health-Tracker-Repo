import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {runInNewContext} from 'node:vm';
import {stripTypeScriptTypes} from 'node:module';

// Ejecuta la misma función que usa Deno, sin red ni credenciales.
const source=readFileSync(new URL('../supabase/functions/send-reminder-pushes/index.ts',import.meta.url),'utf8');
const code=stripTypeScriptTypes(source.replace(/^import webpush .*$/m,''));

function server({at='2026-03-20T23:03:00Z',tz='Europe/Madrid',rows=[],status}={}){
  const messages=[],log=new Set();
  let handler;
  class Clock extends Date{
    constructor(...args){ super(...(args.length?args:[at])); }
  }
  async function fetch(url,options){
    const {pathname,searchParams:q}=new URL(url);
    if(pathname.endsWith('/get_secret')) return Response.json('fake');
    if(pathname.endsWith('/reminders')) return Response.json(rows);
    if(pathname.endsWith('/push_subscriptions')) return Response.json([{id:'sub1',user_id:'u1',tz}]);
    if(pathname.endsWith('/push_log')){
      if(options.method==='POST'){
        const [row]=JSON.parse(options.body);
        const duplicate=log.has(row.dedupe_key);
        log.add(row.dedupe_key);
        return Response.json(duplicate ? [] : [row]);
      }
      if(q.get('subscription_id')==='eq.sub1') log.delete(q.get('dedupe_key').slice(3));
      return Response.json([]);
    }
    throw new Error('Unrecognised request');
  }
  const webpush={setVapidDetails(){},async sendNotification(_,body){
    if(status){const statusCode=status;status=null;throw {statusCode};}
    messages.push(JSON.parse(body));
  }};
  const Deno={serve(fn){handler=fn;},env:{get:()=> 'https://test.invalid'}};
  const helpers=runInNewContext(code+'\n;({deliveryWindow,remOccursOn})',{Deno,webpush,fetch,Response,Date:Clock,console:{error(){}}});
  return {messages,log,...helpers,async run(){
    const res=await handler(new Request('https://test.invalid',{headers:{'x-cron-secret':'fake'}}));
    assert.equal(res.status,200);
    return res.json();
  }};
}

const task={id:'a',user_id:'u1',enabled:true,alarm:1,title:'Test',freq:'once',
  start_date:'2026-03-20',time_of_day:'23:59:00'};

test('Después de medianoche se conserva el día original del aviso y se evitan duplicados',async()=>{
  const mock=server({rows:[task,{...task,id:'muted',alarm:0},{...task,id:'other',user_id:'u2'},
    {...task,id:'old',time_of_day:'23:47:00'},{...task,id:'future',start_date:'2026-03-21'}]});
  assert.equal((await mock.run()).sent,1);
  assert.equal((await mock.run()).skippedDup,1);
  assert.deepEqual(mock.messages.map(m=>m.tag),['a|2026-03-20|23:59']);
});

test('El horario de verano respeta los minutos reales del dispositivo',()=>{
  const {deliveryWindow}=server();
  const slots=deliveryWindow('Europe/Madrid',new Date('2026-03-29T01:03:00Z'));
  assert.ok(slots.has('01:59') && slots.has('03:00'));
  assert.ok(!slots.has('02:59'));
});

test('Tras un rechazo temporal se reintenta solo el aviso pendiente',async()=>{
  for(const status of [429,503]){
    const mock=server({rows:[task],status});
    assert.equal((await mock.run()).errors,1);
    assert.equal(mock.log.size,0);
    assert.equal((await mock.run()).sent,1);
    assert.equal((await mock.run()).sent,0);
  }
});

test('Al tocar un push, el service worker transmite el identificador con la app abierta y cerrada',async()=>{
  const listeners={},results=[];
  const tag='uuid|2026-03-20|23:59';
  const self={registration:{scope:'https://test.invalid/'},addEventListener:(k,fn)=>listeners[k]=fn,
    clients:{matchAll:async()=>[],openWindow:url=>results.push(url)}};
  runInNewContext(readFileSync(new URL('../sw.js',import.meta.url),'utf8'),{self});
  const click=()=>listeners.notificationclick({notification:{close(){},data:{tag}},waitUntil:p=>{pending=p;}});
  let pending;
  click();await pending;
  assert.equal(results.pop(),'./#agenda?tag='+encodeURIComponent(tag));
  self.clients.matchAll=async()=>[{url:'https://test.invalid/',focus(){},postMessage(msg){results.push(msg);}}];
  click();await pending;
  assert.equal(results[0].tag,tag);
  assert.equal(results[0].type,'agenda');
});
