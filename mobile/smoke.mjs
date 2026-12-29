// DevTools del WebView de nuestra APK de depuración en un emulador vacío.
import assert from 'node:assert/strict';
import {setTimeout as wait} from 'node:timers/promises';

const pages=await (await fetch('http://127.0.0.1:9222/json/list')).json();
const app=pages.find(page=>page.url.startsWith('https://localhost/'));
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
    socket.send(JSON.stringify({id:++id,method:'Runtime.evaluate',params:{expression,returnByValue:true}}));
  });
}
try{
  assert.ok(await evaluate("window.Capacitor.getPlatform()==='android' && !!window.catMobile && window.Capacitor.isPluginAvailable('AdMob')"));
  for(let i=0;i<20 && !await evaluate("!!document.querySelector('#modal-onboard.open')");i++) await wait(500);
  assert.ok(await evaluate("!!document.querySelector('#modal-onboard.open')"));
  await evaluate("document.querySelector('#modal-onboard .btn-primary').click()");
  await wait(1000);
  assert.ok(await evaluate("document.querySelectorAll('#shop a.affiliate').length===3 && !document.querySelector('#modal-onboard.open')"));
  await evaluate("document.querySelector('#shop button').click()");
  assert.ok(await evaluate("document.querySelectorAll('#modal-shop.open a.affiliate').length===6"));
  await evaluate("document.querySelector('#modal-shop .modal-close').click()");
  await wait(12000);
  assert.ok(await evaluate("document.getElementById('content').scrollWidth<=document.getElementById('content').clientWidth"));
  const reserved=await evaluate("getComputedStyle(document.documentElement).getPropertyValue('--banner')");
  console.log('Android, AdMob plugin, welcome and shop OK. Banner space:',reserved);
} finally {socket.close();}
