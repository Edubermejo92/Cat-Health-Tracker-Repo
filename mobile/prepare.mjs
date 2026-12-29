import {build} from 'esbuild';
import {readFileSync,writeFileSync,existsSync,cpSync,mkdirSync} from 'node:fs';
import {execFileSync} from 'node:child_process';
import {fileURLToPath} from 'node:url';
import {adConfig} from './config.mjs';
process.chdir(fileURLToPath(new URL('.',import.meta.url)));
const read=path=>readFileSync(path,'utf8');
const run=(...args)=>execFileSync(process.execPath,args,{stdio:'inherit'});
const cap=(...args)=>run('node_modules/@capacitor/cli/bin/capacitor',...args);
const ads=adConfig(process.env);
const src=read('../index.html');
const version=src.match(/const APP_VERSION = '([\d.]+)'/)[1];
const [major,minor,patch]=version.split('.').map(Number);
mkdirSync('www',{recursive:true});
cpSync('../img','www/img',{recursive:true});
cpSync('../manifest.json','www/manifest.json');
writeFileSync('www/index.html',src.replace('</head>','<script src="bridge.js"></script></head>'));
await build({entryPoints:['bridge.mjs'],bundle:true,format:'iife',target:'chrome95',outfile:'www/bridge.js',define:{AD_UNIT:JSON.stringify(ads.unit)}});
if(!existsSync('android')) cap('add','android');
const root='android/app/src/main';
const path=root+'/AndroidManifest.xml';
let xml=read(path);
const key='com.google.android.gms.ads.APPLICATION_ID';
if(!xml.includes(key)){
  xml=xml.replace(/<application[^>]*>/,m=>m+'\n        <meta-data android:name="'+key+'" android:value="@string/admob_app_id" />\n        <meta-data android:name="com.google.android.gms.ads.DELAY_APP_MEASUREMENT_INIT" android:value="true" />');
}
xml=xml.replace(/android:allowBackup="true"/,'android:allowBackup="false"')
  .replace(/android:(icon|roundIcon)="[^"]+"/g,'android:$1="@drawable/cat_logo"');
if(!xml.includes('@string/admob_app_id')) throw Error('Revisa AndroidManifest.xml');
writeFileSync(path,xml);
writeFileSync(root+'/res/values/admob.xml','<resources><string name="admob_app_id" translatable="false">'+ads.app+'</string></resources>\n');
const icon=JSON.parse(read('../manifest.json')).icons.find(i=>i.sizes==='512x512');
writeFileSync(root+'/res/drawable/cat_logo.jpg',Buffer.from(icon.src.split(',')[1],'base64'));
const gradle='android/app/build.gradle';
writeFileSync(gradle,read(gradle).replace(/versionName "[^"]+"/,'versionName "'+version+'"')
  .replace(/versionCode \d+/,'versionCode '+(major*10000+minor*100+patch)));
cap('sync','android');
console.log('Android '+version+' · AdMob '+(ads.demo?'de prueba de Google':'configurado mediante variables'));
