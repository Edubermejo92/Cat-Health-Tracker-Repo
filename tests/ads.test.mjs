import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {createContext,runInContext} from 'node:vm';
import {createBanner} from '../mobile/banner.mjs';
import {adConfig} from '../mobile/config.mjs';

test('La PWA usa Amazon.es, identifica los enlaces y excluye alimentos clínicos o no aptos',()=>{
  const html=readFileSync(new URL('../index.html',import.meta.url),'utf8');
  const context=createContext({document:{addEventListener(){}},window:{addEventListener(){}},navigator:{},localStorage:{getItem(){return null;}}});
  const run=script=>runInContext(script,context);
  run(html.split('<script>')[1].split('</script>')[0]);
  assert.equal(run('supplies.length'),6);
  for(const item of run('supplies')){
    const url=new URL(run('amazonUrl('+JSON.stringify(item[2])+')'));
    assert.equal(url.origin,'https://www.amazon.es');
    assert.equal(url.searchParams.get('tag'),'ebldigital05-21');
    assert.equal(url.searchParams.get('k'),item[2]);
  }
  assert.ok(run("FOODS.some(canPromoteFood) && FOODS.filter(canPromoteFood).every(f=>!f.clinical && f.apto==='Sí')"));
  assert.match(run('shopCard(supplies[0])'),/noopener noreferrer sponsored/);
  assert.doesNotMatch(html,/ca-app-pub-|bridge\.js/);
});

test('El paquete móvil usa la demo por defecto y rechaza IDs incompletos o de cuentas diferentes',()=>{
  assert.equal(adConfig({}).demo,true);
  const app={ADMOB_ANDROID_APP_ID:'ca-app-pub-1234567890123456~1234567890'};
  assert.throws(()=>adConfig(app));
  assert.throws(()=>adConfig({...app,ADMOB_ANDROID_BANNER_ID:'ca-app-pub-9999999999999999/1234567890'}));
  assert.equal(adConfig({...app,ADMOB_ANDROID_BANNER_ID:'ca-app-pub-1234567890123456/1234567890'}).demo,false);
});

function mock(info={}){
  const events=[];
  const sdk={
    requestConsentInfo:async()=>({canRequestAds:true,...info}),
    showConsentForm:async()=>({canRequestAds:false,privacyOptionsRequirementStatus:'REQUIRED'}),
    showPrivacyOptionsForm:async()=>events.push('privacy'),
    initialize:async()=>events.push('init'),
    getAdaptiveBannerSize:async()=>({height:60}),
    showBanner:async()=>events.push('show'),hideBanner:async()=>events.push('hide'),
    resumeBanner:async()=>events.push('resume'),removeBanner:async()=>events.push('remove')
  };
  const banner=createBanner({sdk,options:{},reserve:h=>events.push(h),privacy:b=>events.push(b)});
  return {events,banner,sdk};
}
test('El banner espera al consentimiento y se retira para Premium',async()=>{
  const {events,banner}=mock();
  await banner.update(false,true);
  assert.deepEqual(events.splice(0),[0]);
  await Promise.all([banner.update(true,true),banner.update(true,true)]);
  await banner.update(true,false);
  await banner.update(true,true);
  await banner.update(false,true);
  banner.size({height:52});
  assert.deepEqual(events,[false,'init',60,'show','hide',0,60,'resume','remove',0]);
});
test('Consentimiento pendiente o denegado evita cargar el anuncio',async()=>{
  const {events,banner}=mock({status:'REQUIRED',isConsentFormAvailable:true,canRequestAds:false});
  await banner.update(true,true);
  assert.deepEqual(events,[true,0]);
  await banner.changePrivacy();
  assert.ok(events.includes('privacy') && !events.includes('show'));
});
test('Un fallo del SDK libera el espacio y permite reintentar',async()=>{
  const {events,banner}=mock();
  await banner.update(true,true);
  await banner.failed();
  assert.equal(events.at(-1),0);
  await banner.retry();
  assert.equal(events.at(-1),'show');
});
test('Cambiar a Premium durante una petición impide mostrar el banner',async()=>{
  const {events,banner,sdk}=mock();
  let resolveConsent;
  sdk.requestConsentInfo=()=>new Promise(resolve=>resolveConsent=resolve);
  const start=banner.update(true,true);
  await Promise.resolve();
  const stop=banner.update(false,true);
  resolveConsent({canRequestAds:true});
  await Promise.all([start,stop]);
  assert.ok(!events.includes('show'));
});
