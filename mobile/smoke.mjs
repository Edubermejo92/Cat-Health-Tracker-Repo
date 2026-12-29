// DevTools del WebView de nuestra APK de depuración en un emulador vacío.
import {execFileSync} from 'node:child_process';
import {writeFileSync} from 'node:fs';
import assert from 'node:assert/strict';
import {setTimeout as wait} from 'node:timers/promises';

let app;
for(let i=0;i<30 && !app;i++){
  const pages=await fetch('http://127.0.0.1:9222/json/list').then(r=>r.json()).catch(()=>[]);
  app=pages.find(page=>page.url.startsWith('https://localhost/'));
  if(!app) await wait(1000);
}
assert.ok(app,'La actividad debe cargar el paquete local de Capacitor');
const socket=new WebSocket(app.webSocketDebuggerUrl);
await new Promise((resolve,reject)=>{socket.onopen=resolve; socket.onerror=reject;});
let id=0;
function evaluate(expression){
  return new Promise((resolve,reject)=>{
    const timer=setTimeout(()=>reject(new Error('WebView timeout')),15000);
    socket.onmessage=({data})=>{
      const response=JSON.parse(data);
      if(response.id!==id) return;
      clearTimeout(timer);
      if(response.error || response.result.exceptionDetails) reject(new Error('WebView failed: '+expression));
      else resolve(response.result.result.value);
    };
    socket.send(JSON.stringify({id:++id,method:'Runtime.evaluate',params:{expression,awaitPromise:true,returnByValue:true}}));
  });
}
try{
  assert.ok(await evaluate("window.Capacitor.getPlatform()==='android' && !!window.catMobile && window.Capacitor.isPluginAvailable('AdMob')"));
  for(let i=0;i<20 && !await evaluate("!!document.querySelector('#modal-onboard.open')");i++) await wait(500);
  assert.ok(await evaluate("!!document.querySelector('#modal-onboard.open')"));
  await evaluate("setLang('es')");
  await wait(1500);
  writeFileSync('captures/welcome.png',execFileSync('adb',['exec-out','screencap','-p'],{maxBuffer:8000000}));
  await evaluate("document.querySelector('#modal-onboard .btn-primary').click()");
  await wait(1000);
  assert.ok(await evaluate("document.querySelectorAll('#shop a.affiliate').length===3 && !document.querySelector('#modal-onboard.open')"));
  await evaluate("document.querySelector('#shop button').click()");
  assert.ok(await evaluate("document.querySelectorAll('#modal-shop.open a.affiliate').length===6"));
  await evaluate("document.querySelector('#modal-shop .modal-close').click()");
  // Un anuncio de prueba depende de la red. Distinguir el hueco reservado del banner visible.
  let height=0;
  for(let i=0;i<30 && !height;i++){
    await wait(2000);
    height=await evaluate("window.Capacitor.Plugins.AdMob.getBannerSize().then(s=>s.height).catch(()=>0)");
  }
  console.log('AdMob test banner height from SDK:',height);
  await wait(2500);
  assert.ok(await evaluate("document.getElementById('content').scrollWidth<=document.getElementById('content').clientWidth"));
  const reserved=await evaluate("getComputedStyle(document.documentElement).getPropertyValue('--banner')");
  console.log('Android, AdMob plugin, welcome and shop OK. Banner space:',reserved);
} finally {socket.close();}
