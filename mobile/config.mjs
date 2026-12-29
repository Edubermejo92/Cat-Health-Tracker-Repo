export function adConfig(env){
  const app=env.ADMOB_ANDROID_APP_ID?.trim(), unit=env.ADMOB_ANDROID_BANNER_ID?.trim();
  if(!app && !unit) return {app:'ca-app-pub-3940256099942544~3347511713',unit:'ca-app-pub-3940256099942544/6300978111',demo:true};
  if(!/^ca-app-pub-\d{16}~\d{10}$/.test(app) || !/^ca-app-pub-\d{16}\/\d{10}$/.test(unit)
    || app.split('~')[0]!==unit.split('/')[0]) throw Error('Faltan los dos IDs de AdMob de Android de la misma cuenta o su formato es incorrecto.');
  return {app,unit,demo:false};
}
