import {Capacitor,CapacitorHttp} from '@capacitor/core';
import {AdMob,BannerAdPluginEvents,BannerAdPosition,BannerAdSize} from '@capacitor-community/admob';
import {createBanner} from './banner.mjs';

if(Capacitor.getPlatform()==='android'){
  const origin='https://cathealthtrackerapp.netlify.app';
  let free=false, ready=false;
  const banner=createBanner({
    sdk:AdMob,
    options:{adId:AD_UNIT,adSize:BannerAdSize.ADAPTIVE_BANNER,position:BannerAdPosition.BOTTOM_CENTER,margin:0,npa:true},
    reserve:h=>document.documentElement.style.setProperty('--banner',h>0 ? (Math.ceil(h)+10)+'px':'0px'),
    privacy:required=>{document.getElementById('ad-privacy').hidden=!required;}
  });
  const sync=()=>banner.update(free,ready && !document.hidden &&
    !document.querySelector('.modal-overlay.open') && !!document.querySelector('#splash.out'));
  window.catMobile={
    origin,
    setAds(value){free=value; sync();},
    async plan(query,token){
      if(query && !query.startsWith('?cat=')) throw Error('Unsupported mobile action');
      const response=await CapacitorHttp.post({url:origin+'/.netlify/functions/plan'+query,
        headers:{Authorization:'Bearer '+token},disableRedirects:true,connectTimeout:10000,readTimeout:15000});
      if(response.status!==200 || typeof response.data!=='object') throw Error('plan');
      return response.data;
    }
  };
  document.addEventListener('DOMContentLoaded',async()=>{
    document.getElementById('ad-privacy').onclick=()=>banner.changePrivacy();
    document.addEventListener('visibilitychange',sync);
    window.addEventListener('online',()=>banner.retry());
    const observer=new MutationObserver(sync);
    document.querySelectorAll('.modal-overlay,#splash').forEach(el=>observer.observe(el,{attributes:true,attributeFilter:['class']}));
    try{
      await AdMob.addListener(BannerAdPluginEvents.SizeChanged,banner.size);
      await AdMob.addListener(BannerAdPluginEvents.FailedToLoad,banner.failed);
      // Esperar al arranque y al asistente antes de solicitar el consentimiento.
      setTimeout(()=>{ready=true;sync();},2500);
    }catch{ /* La app sigue disponible sin el SDK. */ }
  });
}
