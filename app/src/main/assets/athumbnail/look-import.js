/* Read Iris/OptiFine settings as data. Never import a program, follow a
   shader include or evaluate pack code. Only recognised numbers survive. */
(()=>{
'use strict';
const C=window.CoverStudio,{clamp}=C;
const MiB=1024*1024;
const check=(ok,msg='这份光影设置不完整，请重新导入')=>{if(!ok)throw Error(msg)};
const label=n=>C.filename(n).replace(/[\x7f-\x9f\u202a-\u202e\u2066-\u2069]/g,'').slice(0,64)||'光影';
const fields=new Set((
 'SHADOW SHADOWS SHADOW_QUALITY SHADOW_FILTER SHADOW_FILTERING SHADOW_PCF ENTITY_SHADOWS '+
 'AO AO_STRENGTH SSAO SSAO_I SSAO_STRENGTH SSAO_QUALI_DEFINE SCREEN_SPACE_AMBIENT_OCCLUSION GTAO '+
 'BLOOM BLOOM_ENABLED DISABLE_BLOOM BLOOM_AMOUNT BLOOM_STRENGTH BLOOM_INTENSITY '+
 'DOF DEPTH_OF_FIELD DOF_STRENGTH DOF_INTENSITY DOF_FAR_BLUR_ONLY '+
 'VIGNETTE VIGNETTE_R VIGNETTE_STRENGTH VIGNETTE_INTENSITY '+
 'LIGHTSHAFT_QUALI_DEFINE LIGHT_SHAFT LIGHT_SHAFT_STRENGTH LIGHTSHAFT_DAY_I LIGHTSHAFT_NIGHT_I GODRAYS GODRAY_STRENGTH VL '+
 'FOG_AMOUNT FOG_DENSITY ATMOSPHERIC_FOG ATM_FOG_MULT ATM_FOG_DISTANCE '+
 'SHADER_STYLE CLOUD_STYLE_DEFINE CLOUDS CLOUD_AMOUNT CLOUD_OPACITY CLOUD_UNBOUND_AMOUNT CLOUDS_CUMULUS CLOUDS_CUMULUS_COVERAGE '+
 'WATER_REFLECT_QUALITY WATER_ALPHA_MULT ENVIRONMENT_REFLECTIONS SKY_REFLECTIONS '+
 'CLOUDS_CU CLOUDS_CI CLOUDS_AC SKY_DENSITY_D AMBIENT_MULT LIGHT_COLOR_MULTS ATM_COLOR_MULTS SKY_I BLOCKLIGHT_INTENSITY '+
 'EXPOSURE TM_EXPOSURE MANUAL_EXPOSURE_VALUE GRADE_BRIGHTNESS GRADE_WHITE_BALANCE BRIGHTNESS '+
 'SATURATION T_SATURATION GRADE_SATURATION VIBRANCE T_VIBRANCE CONTRAST TM_CONTRAST GRADE_CONTRAST Colorboost '+
 'GRADE_ORANGE_SAT_BOOST GRADE_TEAL_SAT_BOOST GRADE_GREEN_SAT_BOOST'
).split(' '));
for(const group of ['LIGHT_D','AMBIENT_D','LIGHT_E','AMBIENT_E','LIGHT_N','AMBIENT_N','LIGHT_NOON_','LIGHT_MORNING_','LIGHT_NIGHT_',
 'ATM_NOON_','ATM_MORNING_','ATM_NIGHT_','SKY_','SKY_NOON_','SKY_SUNSET_','SKY_MIDNIGHT_','SUN_','SUN_N','SUN_E','MOON_','BLOCKLIGHT_']){
 for(const ch of 'RGBI')fields.add(group+ch);
}
for(const time of ['DAY','NIGHT'])for(const ch of ['RED','GREEN','BLUE'])fields.add('LIGHT_'+time+'_'+ch);
const identifier=/^[a-zA-Z0-9_-]{1,48}$/;
const numeric=/^[+-]?(?:\d{1,7}(?:\.\d{0,12})?|\.\d{1,12})(?:[Ee][+-]?\d{1,2})?[fF]?$/;
const scalar=v=>v==='true'?1:v==='false'?0:numeric.test(v)?Number(v.replace(/[fF]$/,'')):NaN;
const valid=n=>Number.isFinite(n)&&Math.abs(n)<=10000;
const plain=v=>!!v&&typeof v==='object'&&!Array.isArray(v);
const opts=v=>plain(v)&&Object.entries(v).every(([k,x])=>fields.has(k)&&valid(x));
const known=(v,keys)=>Object.keys(v).every(k=>keys.includes(k));
C.validLook=v=>{
 if(v==null)return true;
 if(!plain(v)||typeof v.name!=='string'||v.name!==label(v.name)||!Number.isFinite(v.amount)||v.amount<0||v.amount>100)return false;
 if(v.kind==='cube')return known(v,['kind','name','amount','file','size'])&&typeof v.file==='string'&&/^file-[\w-]{1,48}$/.test(v.file)&&Number.isInteger(v.size)&&v.size>=2&&v.size<=65;
 return v.kind==='iris'&&known(v,['kind','name','amount','options','choice','profiles'])&&
  opts(v.options)&&Array.isArray(v.profiles)&&v.profiles.length<=26&&Number.isInteger(v.choice)&&v.choice>=0&&v.choice<=v.profiles.length&&
  (Object.keys(v.options).length||v.profiles.length)>0&&v.profiles.every(p=>plain(p)&&known(p,['id','values'])&&typeof p.id==='string'&&identifier.test(p.id)&&opts(p.values));
};
function readSettings(source,options){
 // Prefer declared settings files over later, computed program constants.
 // A disabled //#define is a real switch, not a numeric default.
 const clean=source.replace(/\/\*[\s\S]*?(?:\*\/|$)/g,'');
 for(let line of clean.split(/\r?\n/)){
  if(line.length>8192)continue;
  const toggle=line.match(/^\s*(\/\/\s*)?#\s*define\s+(\w+)(?:\s+([^/\s]+))?\s*(?:\/\/.*)?$/);
  const lit=toggle||line.match(/^\s*()const\s+(?:int|float|bool)\s+(\w+)\s*=\s*([^;\s]+)\s*;\s*(?:\/\/.*)?$/);
  if(!lit||!fields.has(lit[2])||Object.hasOwn(options,lit[2]))continue;
  const value=lit[1]?0:lit[3]==null?1:scalar(lit[3]);
  if(valid(value))options[lit[2]]=value;
 }
}
function properties(text,profiles,extra){
 for(const l of text.replace(/\\\r?\n\s*/g,' ').split(/\r?\n/)){
  if(l.length>16384)continue;
  const m=l.match(/^\s*(?:profile\.([\w-]+)|(\w+))\s*[:=]\s*(.*?)\s*$/);
  if(!m)continue;
  if(m[1]&&profiles&&identifier.test(m[1])){
   check(profiles.size<25,'光影包的画质档超过了 25 个');
   profiles.set(m[1],m[3].split(/\s+/).slice(0,512));
  }else if(extra&&fields.has(m[2])){
   const v=scalar(m[3]);if(valid(v))extra[m[2]]=v;
  }
 }
}
function expand(profiles){
 const done=new Map(),visiting=new Set();
 function resolve(name){
  if(done.has(name))return done.get(name);
  check(!visiting.has(name),'光影包的画质档循环引用，无法读取');
  visiting.add(name);
  const result={};
  for(const part of profiles.get(name)||[]){
   if(part.startsWith('profile.')){
    const parent=part.slice(8);
    if(profiles.has(parent))Object.assign(result,resolve(parent));
    continue;
   }
   const m=part.match(/^(!?)(\w+)(?:[:=](.+))?$/);
   if(!m||!fields.has(m[2]))continue;
   const n=m[1]?0:m[3]?scalar(m[3]):1;
   if(valid(n))result[m[2]]=n;
  }
  visiting.delete(name);done.set(name,result);return result;
 }
 return [...profiles.keys()].map(id=>({id,values:resolve(id)})).filter(p=>Object.keys(p.values).length);
}
async function readIris(file,sidecar,signal,progress){
 check(file.size>0&&file.size<=256*MiB,'请选择 256 MB 以内的光影 ZIP');
 const names=new Set(),sources=[];
 const entries=await C.zipEntries(file,n=>n.length<300&&!/(^|\/)(?:\.{1,2}|__MACOSX)(?:\/|$)/i.test(n)&&
  /(^|\/)shaders\/(?:shaders\.properties|.+\.(?:[fvctg]sh|glsl|inc))$/i.test(n),signal);
 check(entries.length,'没有找到 shaders 目录。请选择光影包 ZIP，材质包请到「材质包」导入。');
 check(entries.length<=1800&&entries.every(e=>e.size<=2*MiB)&&entries.reduce((t,e)=>t+e.size,0)<=12*MiB,'光影配置过大，请选择单个光影包');
 let root;
 for(const e of entries){
  const prefix=e.name.match(/^.*?shaders\//i)[0],name=e.name.slice(prefix.length);
  root??=prefix;
  check(root===prefix&&!names.has(name),'压缩包中有重复配置或多套光影，请单独导入一套');
  names.add(name);
  const priority=/(?:^|\/)(?:settings?|options?|config|common)\.(?:inc|glsl)$/i.test(name)?0:/^lib\//i.test(name)?1:2;
  sources.push({e,name,priority});
 }
 const options={},groups=new Map(),dec=new TextDecoder();
 sources.sort((a,b)=>a.priority-b.priority);
 let last=performance.now();
 for(let i=0;i<sources.length;i+=8){
  signal?.throwIfAborted();
  const batch=sources.slice(i,i+8);
  const bytes=await Promise.all(batch.map(x=>x.e.read()));
  for(let j=0;j<batch.length;j++){
   const source=dec.decode(bytes[j]);
   if(batch[j].name.toLowerCase()==='shaders.properties')properties(source,groups);
   else readSettings(source,options);
  }
  if(performance.now()-last>55){
   progress?.(Math.min(1,(i+8)/sources.length));
   await new Promise(res=>setTimeout(res,0));last=performance.now();
  }
 }
 const profiles=expand(groups);
 let warning='';
 check(Object.keys(options).length||profiles.length,'找到了 shaders 目录，但没有可映射的光影参数。仅含自定义渲染程序的光影暂不支持。');
 if(sidecar){
  check(sidecar.size>0&&sidecar.size<=256*1024,'光影设置 TXT 需小于 256 KB');
  const values={};
  properties(await sidecar.text(),null,values);
  const known=new Set([...Object.keys(options),...profiles.flatMap(p=>Object.keys(p.values))]);
  for(const k of Object.keys(values))if(!known.has(k))delete values[k];
  if(Object.keys(values).length)profiles.unshift({id:'_local',values});
  else warning='TXT 中没有能应用到这套光影的选项，正在预览 ZIP 默认值。';
 }
 const look={kind:'iris',name:label(file.name.slice(0,-4)),amount:100,choice:sidecar&&!warning?1:0,options,profiles};
 check(C.validLook(look));
 return {look,warning};
}
// .cube uses RGB input, with red changing fastest. Preserve float values
// outside 0..1 up to the final interpolation. No 8-bit image round-trip.
const validTable=(size,min,max,data)=>Number.isInteger(size)&&size>=2&&size<=65&&
 min.length===3&&max.length===3&&min.every((v,i)=>valid(v)&&valid(max[i])&&max[i]-v>=1e-7)&&
 data.length===size**3*3&&data.every(valid);
async function readCube(file,signal,progress){
 check(file.size>0&&file.size<=24*MiB,'请选择 24 MB 以内的 .cube 文件');
 let size,min=[0,0,0],max=[1,1,1],data,count=0;
 const bad='需要单个 RGB 三维 LUT，尺寸为 2 至 65。暂不支持一维曲线或混合表。';
 let time=performance.now(),offset=0;
 const text=await file.text(),seen=new Set();
 const triple=v=>v.length===3&&v.every(x=>valid(scalar(x)));
 while(offset<text.length){
  const end=text.indexOf('\n',offset),line=text.substring(offset,end<0?text.length:end).split('#',1)[0].trim();
  offset=end<0?text.length:end+1;
  if(performance.now()-time>32){
   progress?.(offset/text.length);await new Promise(r=>setTimeout(r,0));time=performance.now();
   signal?.throwIfAborted();
  }
  if(!line)continue;
  check(line.length<=2048,bad);
  const v=line.split(/\s+/),key=v[0];
  if(/^[A-Za-z]/.test(key)){
   check(!count&&!seen.has(key),bad);seen.add(key);
   if(key==='TITLE')continue;
   if(key==='LUT_3D_SIZE'){
    size=scalar(v[1]);check(v.length===2&&Number.isInteger(size)&&size>=2&&size<=65,bad);
    data=new Float32Array(size**3*3);
   }else if(key==='DOMAIN_MIN'||key==='DOMAIN_MAX'){
    check(!seen.has('LUT_3D_INPUT_RANGE')&&triple(v.slice(1)),bad);
    if(key==='DOMAIN_MIN')min=v.slice(1).map(scalar);else max=v.slice(1).map(scalar);
   }else if(key==='LUT_3D_INPUT_RANGE'){
    check(!seen.has('DOMAIN_MIN')&&!seen.has('DOMAIN_MAX')&&v.length===3,bad);
    min.fill(scalar(v[1]));max.fill(scalar(v[2]));
   }else throw Error(bad);
  }else{
   check(data&&count<data.length&&v.length===3,bad);
   for(const x of v)data[count++]=scalar(x);
  }
 }
 check(data&&data.length===count&&validTable(size,min,max,data),'LUT 数据行数、颜色值或输入范围有误');
 const look={kind:'cube',name:label(file.name.slice(0,-5)),amount:100,size};
 // Portable payload is kept with the project files, out of undo snapshots.
 const result=new Float32Array(count+6);result.set(min);result.set(max,3);result.set(data,6);
 check(validTable(size,result.subarray(0,3),result.subarray(3,6),data),bad);
 const bytes=new Uint8Array(result.buffer);
 let raw='';for(let i=0;i<bytes.length;i+=16384)raw+=String.fromCharCode(...bytes.subarray(i,i+16384));
 return {look,table:btoa(raw)};
}
C.readLookFiles=async(files,signal,progress)=>{
 signal?.throwIfAborted();
 const list=Array.from(files),one=list.find(f=>/\.(zip|cube)$/i.test(f.name)),extra=list.find(f=>/\.txt$/i.test(f.name));
 check(one&&list.length===(extra?2:1)&&(!extra||/\.zip$/i.test(one.name)),'一次请选择一个光影 ZIP 或 .cube，可与 ZIP 同时选择游戏设置 TXT');
 const result=await (/\.zip$/i.test(one.name)?readIris(one,extra,signal,progress):readCube(one,signal,progress));
 signal?.throwIfAborted();
 return result;
};
const tables=new Map();
C.storeTable=(id,size,table)=>{
 check(typeof table==='string'&&Number.isInteger(size)&&size>=2&&size<=65&&table.length===(size**3+2)*16,'调色表尺寸不正确');
 const raw=atob(table);
 const bytes=Uint8Array.from(raw,c=>c.charCodeAt(0)),floats=new Float32Array(bytes.buffer);
 const min=floats.subarray(0,3),max=floats.subarray(3,6),data=floats.subarray(6);
 check(validTable(size,min,max,data),'调色表有无效的颜色值');
 const axis=[0,1,2].map(i=>Float64Array.from({length:256},(_,v)=>clamp((v/255-min[i])/(max[i]-min[i]),0,1)*(size-1)));
 tables.set(id,{data,size,axis,preview:{data,size,min,max}});
};
// Only validated numerical samples cross into the preview worker.
C.previewTable=look=>look?.kind==='cube'&&look.amount?tables.get(look.file)?.preview:null;
C.dropTable=id=>tables.delete(id);
C.lookupCube=(g,width,height,look)=>{
 const lut=tables.get(look.file);if(!lut)throw Error('没有找到工程的调色表');
 const {data,size,axis:[red,green,blue]}=lut,amount=look.amount/100;
 const pixels=g.getImageData(0,0,width,height),p=pixels.data,dy=3*size,dz=dy*size;
 for(let i=0;i<p.length;i+=4){
  if(!p[i+3])continue;
  const r=red[p[i]],v=green[p[i+1]],b=blue[p[i+2]];
  const x=Math.min(r|0,size-2),y=Math.min(v|0,size-2),z=Math.min(b|0,size-2);
  const u=r-x,w=v-y,t=b-z;
  const j=x*3+y*dy+z*dz,k=j+dy,m=j+dz,n=m+dy;
  const a=(1-w)*(1-t),h=w*(1-t),q=(1-w)*t,e=w*t;
  for(let c=0;c<3;c++){
   const lower=a*data[j+c]+h*data[k+c]+q*data[m+c]+e*data[n+c];
   const upper=a*data[j+c+3]+h*data[k+c+3]+q*data[m+c+3]+e*data[n+c+3];
   const dest=255*(lower+u*(upper-lower));
   p[i+c]+=(dest-p[i+c])*amount;
  }
 }
 g.putImageData(pixels,0,0);
};
})();
