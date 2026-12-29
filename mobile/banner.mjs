// Cola única para evitar una segunda carga al cambiar de pestaña o actualizar el plan.
export function createBanner({sdk,options,reserve,privacy}){
  let enabled=false,visible=false,created=false,hidden=false;
  let consent=false,initialized=false,failed=false;
  let queue=Promise.resolve();
  function size({height}){
    if(created && enabled && visible && !hidden && !failed) reserve(height);
  }
  async function remove(){
    if(created) await sdk.removeBanner();
    created=hidden=false;
    reserve(0);
  }
  async function sync(){
    if(!enabled || failed) return remove();
    if(!visible){
      if(created && !hidden){ await sdk.hideBanner(); hidden=true; }
      reserve(0);
      return;
    }
    if(!consent){
      let info=await sdk.requestConsentInfo();
      if(info.status==='REQUIRED' && info.isConsentFormAvailable && enabled && visible){
        info=await sdk.showConsentForm();
      }
      privacy(info.privacyOptionsRequirementStatus==='REQUIRED');
      consent=!!info.canRequestAds;
      if(!consent){ failed=true; return remove(); }
    }
    if(!enabled || !visible) return;
    if(!initialized){ await sdk.initialize(); initialized=true; }
    if(!enabled || !visible) return;
    if(created && !hidden) return;
    const {height}=await sdk.getAdaptiveBannerSize();
    if(!(height>0) || !enabled || !visible) return;
    reserve(height);
    if(hidden){
      hidden=false;
      await sdk.resumeBanner();
    } else {
      created=true;
      await sdk.showBanner(options);
    }
    if(!enabled) await remove();
  }
  function enqueue(change){
    queue=queue.then(async()=>{if(change) await change(); await sync();}).catch(async()=>{
      failed=true;
      try{ await remove(); }catch{ reserve(0); }
    });
    return queue;
  }
  return {
    size,
    update(free,allowed){
      if(enabled===free && visible===allowed) return queue;
      enabled=free; visible=allowed;
      return enqueue();
    },
    failed(){ failed=true; return enqueue(); },
    retry(){ failed=false; return enqueue(); },
    changePrivacy(){
      return enqueue(async()=>{
        await remove();
        consent=false;
        failed=false;
        await sdk.showPrivacyOptionsForm();
      });
    }
  };
}
