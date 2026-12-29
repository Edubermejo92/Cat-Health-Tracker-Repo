// Stripe Checkout y portal alojados. El cliente nunca decide el precio ni el cliente de Stripe.
async function stripe(path, fields={}, method='GET', key){
  const params = new URLSearchParams(fields);
  const headers = {
    Authorization:'Bearer '+process.env.STRIPE_SECRET_KEY,
    'Stripe-Version':'2026-12-16.endive'
  };
  if(key) headers['Idempotency-Key'] = key;
  const res = await fetch('https://api.stripe.com/v1/'+path+(method==='GET'?'?'+params:''),{
    method,headers,body:method==='POST'?params:undefined
  });
  if(!res.ok) throw new Error('Stripe unavailable');
  return res.json();
}

export function nextMonth(seconds){
  const date = new Date(seconds*1000);
  const day = date.getUTCDate();
  date.setUTCMonth(date.getUTCMonth()+1,1);
  const last = new Date(Date.UTC(date.getUTCFullYear(),date.getUTCMonth()+1,0)).getUTCDate();
  date.setUTCDate(Math.min(day,last));
  return date.getTime()/1000;
}

export async function billing(user, action, granted){
  const { STRIPE_SECRET_KEY, STRIPE_PRICE_ID:price, CAT_APP_URL:site } = process.env;
  const state = {premium:granted, billing:false};
  if(!STRIPE_SECRET_KEY || !price || !site) return state;
  if(!/^[a-f0-9-]{36}$/i.test(user.id) || !user.email_confirmed_at) return state;
  const home = new URL(site);
  if(home.protocol !== 'https:') throw new Error('Invalid origin');
  const uid = user.id;
  const result = await stripe('customers/search',{query:"metadata['cht_uid']:'"+uid+"'"});
  if(result.data.length>1) throw new Error('Ambiguous customer');
  let customer = result.data[0];
  if(customer && customer.metadata.cht_uid !== uid) throw new Error('Invalid customer');
  if(!customer && action==='checkout' && !granted){
    customer = await stripe('customers',{email:user.email,'metadata[cht_uid]':uid},'POST','cht-customer-'+uid);
  }
  state.billing = true;
  if(!customer) return state;

  const subs = await stripe('subscriptions',{customer:customer.id,price,status:'all',limit:100});
  if(subs.has_more) throw new Error('Subscription history exceeds limit');
  const current = subs.data.find(s=>!['canceled','incomplete_expired'].includes(s.status));
  state.manage = subs.data.length>0;
  state.trial = !state.manage;
  state.premium ||= ['active','trialing'].includes(current?.status);
  if(action==='portal' && state.manage){
    const portal = await stripe('billing_portal/sessions',{
      customer:customer.id,return_url:home.origin+'/#premium'
    },'POST');
    return {...state,url:portal.url};
  }
  if(action!=='checkout' || current || granted) return state;

  const item = await stripe('prices/'+encodeURIComponent(price));
  if(!item.active || item.currency!=='eur' || item.unit_amount!==199 ||
    item.recurring?.interval!=='month' || item.recurring.interval_count!==1 ||
    item.recurring.usage_type!=='licensed' || item.billing_scheme!=='per_unit'){
    throw new Error('Incorrect price');
  }
  // Reutilizar la sesión abierta evita duplicar el alta desde distintas pestañas.
  const sessions = await stripe('checkout/sessions',{customer:customer.id,status:'open',limit:100});
  const old = sessions.data.find(s=>s.client_reference_id===uid && s.metadata?.cht_price===price);
  if(old) return {...state,url:old.url};
  const minute = Math.floor(Date.now()/60000);
  const checkout = await stripe('checkout/sessions',{
    mode:'subscription',customer:customer.id,client_reference_id:uid,
    'line_items[0][price]':price,'line_items[0][quantity]':'1','metadata[cht_price]':price,
    ...(state.trial ? {'subscription_data[trial_end]':nextMonth(minute*60)} : {}),
    success_url:home.origin+'/#premium',cancel_url:home.origin+'/#premium'
  },'POST','cht-checkout-'+uid+'-'+minute);
  return {...state,url:checkout.url};
}
