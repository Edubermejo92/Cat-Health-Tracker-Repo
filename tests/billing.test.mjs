import assert from 'node:assert/strict';
import test from 'node:test';
import {billing,nextMonth} from '../netlify/billing.mjs';

const user = {id:'12345678-1111-2222-3333-0123456789ab',email_confirmed_at:'confirmed',email:'signed-in@example.org'};
Object.assign(process.env,{STRIPE_SECRET_KEY:'mock',STRIPE_PRICE_ID:'price_test',CAT_APP_URL:'https://app.test/'});

test('El mes inicial respeta el fin de mes',()=>{
  assert.equal(nextMonth(Date.UTC(2028,0,31)/1000),Date.UTC(2028,1,29)/1000);
  assert.equal(nextMonth(Date.UTC(2027,0,31)/1000),Date.UTC(2027,1,28)/1000);
});
test('Solo la primera suscripción recibe el mes de prueba y solo se usa el cliente de esta cuenta', async t=>{
  let status, price = 199;
  const posts=[];
  t.mock.method(globalThis,'fetch',async(url,{method,body})=>{
    const route = new URL(url).pathname.slice(4);
    if(method==='POST'){
      assert.equal(body.get('customer'),'cus_1');
      posts.push(body);
      return Response.json({url:'https://checkout.stripe.com/mock'});
    }
    if(route==='customers/search') return Response.json({data:[{id:'cus_1',metadata:{cht_uid:user.id}}]});
    if(route==='subscriptions') return Response.json({data:status?[{status}]:[]});
    if(route==='prices/price_test') return Response.json({active:true,currency:'eur',unit_amount:price,billing_scheme:'per_unit',recurring:{interval:'month',interval_count:1,usage_type:'licensed'}});
    if(route==='checkout/sessions') return Response.json({data:[]});
    throw Error(route);
  });
  await billing(user,'checkout',false);
  assert.ok(posts[0].has('subscription_data[trial_end]'));
  status='canceled';
  await billing(user,'checkout',false);
  assert.ok(!posts[1].has('subscription_data[trial_end]'));
  price=299;
  await assert.rejects(billing(user,'checkout',false),/Incorrect price/);
  status='trialing';
  assert.equal((await billing(user,'checkout',false)).premium,true);
  status='active';
  assert.equal((await billing(user,null,false)).premium,true);
  status='past_due';
  assert.equal((await billing(user,null,false)).premium,false);
  assert.equal(posts.length,2);
  await billing(user,'portal',false);
  assert.equal(posts[2].get('return_url'),'https://app.test/#premium');
});
