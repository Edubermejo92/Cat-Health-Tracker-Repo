import test from 'node:test';
import assert from 'node:assert/strict';
import plan from '../netlify/functions/plan.mjs';

const request = (search='',headers={authorization:'Bearer test'}) =>
  new Request('https://app.test/.netlify/functions/plan'+search,{method:'POST',headers});

test('El informe requiere sesión y permisos vigentes de servidor',async t=>{
  assert.equal((await plan(request('?cat=c1',{}))).status,401);
  const future = new Date(Date.now()+3600000).toISOString();
  const user = {id:'account',user_metadata:{premium_until:future},app_metadata:{}};
  const fetch = t.mock.method(globalThis,'fetch',async()=>Response.json(user));
  assert.deepEqual(await (await plan(request())).json(),{premium:false,billing:false});
  assert.equal((await plan(request('?cat=c1'))).status,403);
  user.app_metadata.premium_until = '2000-01-01T00:00:00Z';
  assert.equal((await plan(request('?cat=c1'))).status,403);
  assert.equal(fetch.mock.callCount(),3);
});

test('Se aplica la sesión del usuario, el gato y el intervalo de 90 días sin cachear',async t=>{
  const data = [{weight:4.2},{weight:4.3}];
  t.mock.method(globalThis,'fetch',async(url,{headers})=>{
    assert.equal(headers.authorization,'Bearer test');
    if(url.endsWith('/auth/v1/user')) return Response.json({
      id:'account',app_metadata:{premium_until:new Date(Date.now()+3600000).toISOString()}
    });
    const q = new URL(url).searchParams;
    assert.equal(q.get('user_id'),'eq.account');
    assert.equal(q.get('cats.local_id'),'eq.cat&other');
    assert.equal(q.get('deleted_at'),'is.null');
    assert.equal(q.get('cats.deleted_at'),'is.null');
    const [start,end] = q.getAll('date').map(s=>Date.parse(s.slice(4)));
    assert.equal(end-start,89*86400000);
    const i = Number(q.get('offset'));
    return Response.json(data.slice(i,i+1),{headers:{'Content-Range':i+'-'+i+'/2'}});
  });
  const result = await plan(request('?cat=cat%26other'));
  assert.equal(result.status,200);
  assert.match(result.headers.get('Cache-Control'),/no-store/);
  assert.deepEqual((await result.json()).records,data);
});

test('El estado público de suscripciones solo devuelve un booleano y no da acceso a informes', async t=>{
  const endpoint='https://app.test/.netlify/functions/plan?action=availability';
  const fetch=t.mock.method(globalThis,'fetch',()=>{throw new Error('unexpected network')});
  const env={STRIPE_SECRET_KEY:'mock',STRIPE_PRICE_ID:'price_test',CAT_APP_URL:'https://app.test/'};
  const before=Object.fromEntries(Object.keys(env).map(key=>[key,process.env[key]]));
  t.after(()=>{for(const [key,value] of Object.entries(before)){
    if(value===undefined) delete process.env[key]; else process.env[key]=value;
  }});
  Object.assign(process.env,env);
  assert.deepEqual(await (await plan(new Request(endpoint))).json(),{available:true});
  for(const key of Object.keys(env)){
    delete process.env[key];
    assert.deepEqual(await (await plan(new Request(endpoint))).json(),{available:false});
    Object.assign(process.env,env);
  }
  assert.equal((await plan(new Request(endpoint+'&cat=c1',{method:'POST'}))).status,401);
  assert.equal(fetch.mock.callCount(),0);
});
