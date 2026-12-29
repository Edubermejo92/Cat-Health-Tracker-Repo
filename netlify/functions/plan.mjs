import {billing} from '../billing.mjs';
// El token del usuario conserva las políticas RLS. Nunca se usa service_role.
const origin = 'https://drlqsrqgvdurrvllyvim.supabase.co';
const apikey = 'sb_publishable_HViAYTHZ8ylzImgRnFr5gQ_-YjlDUIP';
const reply = (data, status=200) => Response.json(data, {
  status, headers:{'Cache-Control':'private, no-store', 'Vary':'Authorization'}
});

export default async function plan(request) {
  // Indicador público para la interfaz. Nunca otorga acceso a informes.
  if(request.method==='GET' && new URL(request.url).searchParams.get('action')==='availability'){
    const {STRIPE_SECRET_KEY,STRIPE_PRICE_ID,CAT_APP_URL}=process.env;
    let available=false;
    try {
      const home=new URL(CAT_APP_URL);
      available=home.protocol==='https:' && !!STRIPE_SECRET_KEY && !!STRIPE_PRICE_ID;
    } catch { /* Sin configuración de cobro se mantiene el acceso local. */ }
    return reply({available});
  }
  if(request.method !== 'POST') return reply({},405);
  const authorization = request.headers.get('authorization');
  if(!authorization?.startsWith('Bearer ')) return reply({},401);
  const headers = {authorization, apikey};
  try {
    const auth = await fetch(origin+'/auth/v1/user',{headers});
    if(!auth.ok) return reply({},auth.status);
    const user = await auth.json();
    const params = new URL(request.url).searchParams;
    const cat = params.get('cat');
    const granted = Date.parse(user.app_metadata?.premium_until) > Date.now();
    const status = await billing(user,cat===null ? params.get('action') : null,granted);
    if(cat === null) return reply(status);
    const {premium} = status;
    if(!premium) return reply({},403);
    if(!cat || cat.length > 128) return reply({},400);
    const date = new Date();
    const end = date.toISOString().slice(0,10);
    date.setUTCDate(date.getUTCDate()-89);
    const start = date.toISOString().slice(0,10);
    const query = new URLSearchParams({
      select:'date,type,weight,length_cm,bcs,severity,symptoms,notes,cats!inner(local_id)',
      user_id:'eq.'+user.id, 'cats.local_id':'eq.'+cat, 'cats.deleted_at':'is.null',
      deleted_at:'is.null', date:'gte.'+start, order:'date.desc,id.desc', limit:'500'
    });
    query.append('date','lte.'+end);
    const records = [];
    // Paginación estable incluso si el límite de PostgREST es inferior a 500.
    for(;;){
      query.set('offset',String(records.length));
      const res = await fetch(origin+'/rest/v1/records?'+query,{headers:{...headers,Prefer:'count=exact'}});
      if(!res.ok) return reply({},502);
      const rows = await res.json();
      if(!rows.length) break;
      records.push(...rows);
      if(records.length > 5000) return reply({},413);
      const range = res.headers.get('content-range')?.split('/')[1];
      if(range && Number(range) <= records.length) break;
    }
    return reply({start,end,records});
  } catch { return reply({},502); }
}
