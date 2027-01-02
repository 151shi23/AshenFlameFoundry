/* World-space sky for stills. A single sampler runs both locally and inside
   the ray worker. Its only inputs are numeric data and decoded pack pixels. */
(()=>{
'use strict';
const C=window.CoverStudio;
const moons={full_moon:'满月',waning_gibbous:'亏凸月',third_quarter:'下弦月',waning_crescent:'残月',new_moon:'新月',waxing_crescent:'娥眉月',first_quarter:'上弦月',waxing_gibbous:'盈凸月'};
const weather={clear:'晴朗',overcast:'阴天',rain:'下雨',storm:'雷雨',snow:'下雪'};
const clouds={volume:'方块云',billow:'体积云',soft:'柔云',flat:'平面云',off:'关闭'};
const bodies={auto:'跟随时段',sun:'太阳',moon:'月亮',off:'隐藏'};
const bounds={height:[-128,512],thickness:[1,24],cloudDepth:[4,128],cell:[4,48],coverage:[0,100],opacity:[0,100],east:[-2048,2048],south:[-2048,2048],
 disc:[15,350],stars:[0,100],amount:[0,100]};
const realmSliders=[['realmFog',130],['realmTint',100],['realmHeat',150],['endSky',200],['endFlash',100]];
C.newSky=(d,prior={})=>{
 // Keep the user's daylight settings dormant while a different sky is active.
 const sky={realm:'auto',realmFog:85,realmTint:46,realmHeat:62,endSky:100,endFlash:0,netherType:'wastes',weather:'clear',cloud:'volume',height:d.data.place?192:84,thickness:4,cloudDepth:44,cell:12,coverage:50,opacity:82,
  east:0,south:0,body:'auto',moon:'full_moon',disc:100,stars:70,amount:68};
 for(const [key,[lo,hi]] of Object.entries(bounds))if(Number.isFinite(prior?.[key]))sky[key]=C.clamp(prior[key],lo,hi);
 for(const [k,items] of Object.entries({weather,cloud:clouds,body:bodies,moon:moons}))if(Object.hasOwn(items,prior?.[k]))sky[k]=prior[k];
 for(const [k,items] of [['realm',C.realms],['netherType',C.netherTypes]]){
  if(typeof prior?.[k]==='string'&&Object.hasOwn(items,prior[k]))sky[k]=prior[k];
 }
 for(const [k,hi] of realmSliders)if(Number.isFinite(prior?.[k]))sky[k]=C.clamp(prior[k],0,hi);
 if(prior?.lookClouds===false)sky.lookClouds=false;
 return sky;
};
C.validSky=s=>{
 if(s===undefined)return true;
 if(!s||typeof s!=='object'||Array.isArray(s)||s.lookClouds!=null&&typeof s.lookClouds!=='boolean')return false;
 if(s.realm!==undefined&&(typeof s.realm!=='string'||!Object.hasOwn(C.realms,s.realm))||
  s.netherType!==undefined&&(typeof s.netherType!=='string'||!Object.hasOwn(C.netherTypes,s.netherType))||
  realmSliders.some(([k,hi])=>s[k]!==undefined&&(!Number.isFinite(s[k])||s[k]<0||s[k]>hi)))return false;
 return Object.entries(bounds).every(([k,[lo,hi]])=>k==='cloudDepth'&&s[k]===undefined||Number.isFinite(s[k])&&s[k]>=lo&&s[k]<=hi)&&
  Object.entries({weather,cloud:clouds,body:bodies,moon:moons}).every(([k,v])=>typeof s[k]==='string'&&Object.hasOwn(v,s[k]));
};
C.environmentTiles=async()=>{
 const keys=['clouds','snow','rain','celestial/sun','end_sky','celestial/end_flash',...Object.keys(moons).map(k=>'celestial/moon/'+k)];
 const out={};
 await Promise.all(keys.map(async path=>{
  const tile=await C.loadTexture('environment/'+path);
  if(!tile)return;
  const {width:w,height:h,p}=tile;
  if(path==='clouds'){
   // Some packs use transparency, others encode coverage in grayscale.
   const alpha=new Uint8Array(w*h);let min=255,max=0;
   for(let i=0;i<alpha.length;i++){const x=p[4*i+3];min=Math.min(min,x);max=Math.max(max,x)}
   for(let i=0;i<alpha.length;i++)alpha[i]=max-min>100?p[i*4+3]:p[i*4];
   out.clouds={w,h,alpha};
  }else out[path.split('/').at(-1)]={w,h,p};
 }));
 return out;
};
C.skyPanel=(d,maker,commit)=>{
 const {esc,option,$,btn,line}=C.app,s=d.sky;
 const packClouds=d.draft.look?.kind==='iris'&&d.draft.look.amount;
 const sel=(key,text,values,choice=s[key])=>`<label class="stand-pair"><span>${esc(text)}</span><select data-sky="${key}" aria-label="${esc(text)}">${option(values,choice)}</select></label>`;
 const slide=(key,name)=>maker(name,'sky-'+key,...bounds[key],s[key]);
 const panel=(name,body)=>`<section class="sky-group"><b>${name}</b>${body}</section>`;
 const follows=packClouds&&s.lookClouds!==false&&s.cloud!=='off';
 const effective=follows?C.measureLook(d.draft.look,d.weather==='night',d.weather==='sunset'):null;
 const billow=s.cloud==='billow'||effective?.cloudStyle===3&&s.cloud==='volume';
 const visible=s.body==='moon'||s.body==='auto'&&d.lights[d.weather].night;
 const realm=C.environmentRealm(d),place=d.data.place,alt=realm!=='overworld';
 const heading=panel('场景环境',sel('realm','维度',C.realmNames(d))+
  (realm==='nether'?sel('netherType','下界群系',C.netherTypes):'')+
  (alt?maker('雾浓度 (%)','sky-realmFog',0,130,s.realmFog):'')+
  C.app.note(alt?'保留地形与站位。此维度无日月、降水和主世界云层。':'只调整天空与环境光，保留场景内的对象。')+
  (place&&$('world-dimension')?btn('finder-pane','切换存档维度','box','camera','wide'):''));
 $('lens').innerHTML=heading+(alt?
  (realm==='end'?panel('末地天幕',maker('天空亮度 (%)','sky-endSky',0,200,s.endSky)+
   (d.data.world.environment?.end_flash?maker('末地闪光 (%)','sky-endFlash',0,100,s.endFlash)+
    line(btn('sky-frame','将闪光移入画面','focus'))+C.app.note('闪光跟随光源方位和高度。它是当前画面的一次定格。'):'')+
   (!d.data.world.environment?.end_sky?C.app.note('当前材质缺少末地天空纹理，使用深紫渐变。'):'')):'')+
  panel('环境光',maker('角色染色 (%)','sky-realmTint',0,100,s.realmTint)+
   maker('方块反光 (%)','sky-realmHeat',0,150,s.realmHeat)+maker('光源方位 (°)','azimuth',-180,180,d.tune.azimuth,.1)+
   maker('光源高度 (°)','altitude',5,88,d.tune.altitude,.1)+maker('曝光 (%)','power',45,175,d.tune.power)+
   line(btn('finder-pane','调光影','sun','light'),btn('sky-reset','重置天空','undo'))):
  panel('天气',sel('weather','天气',weather)+
    (['rain','snow','storm'].includes(s.weather)?slide('amount','强度 (%)'):''))+
  panel('云层',sel('cloud','云样式',packClouds?{pack:'跟随光影包',...clouds}:clouds,follows?'pack':s.cloud)+(s.cloud!=='off'?
   slide('height','云底高度 Y')+(billow?slide('cloudDepth','云层厚度 (格)'):s.cloud!=='flat'?slide('thickness','厚度 (格)'):'')+slide('coverage','云量 (%)')+
   slide('opacity','不透明度 (%)')+slide('cell',billow?'云团大小':'云格大小')+
   `<details class="cloud-move" ${d.cloudMove?'open':''}><summary>移动云层</summary>${slide('east','东西偏移')+slide('south','南北偏移')}</details>`:''))+
  panel('日月与星空',sel('body','天体',bodies)+(visible?sel('moon','月相',moons):'')+
   (s.body==='off'?'':slide('disc','大小 (%)')+
    maker('方位 (°)','azimuth',-180,180,d.tune.azimuth,.1)+maker('高度 (°)','altitude',5,88,d.tune.altitude,.1)+
    line(btn('sky-frame','移入画面','focus'),btn('finder-pane','调光影','sun','light')))+
   (d.lights[d.weather].night?slide('stars','星光 (%)'):''))+
  line(btn('sky-reset','重置天空','undo')));
 for(const el of $('lens').querySelectorAll('[data-sky]'))el.onchange=()=>{
  if(el.dataset.sky==='cloud'&&packClouds){
   if(el.value==='pack'){s.cloud='volume';delete s.lookClouds;commit();return}
   s.lookClouds=false;
  }
  d.history?.flush();s[el.dataset.sky]=el.value;commit();
 };
 const more=$('lens').querySelector('.cloud-move');if(more)more.ontoggle=()=>{if(more.isConnected)d.cloudMove=more.open};
};
C.frameSun=d=>{
 // Prefer visible sky. A fixed screen coordinate often lands on a tree.
 const {cam,pic}=d.frame||{};
 if(!cam||!pic?.depth)return;
 const w=pic.width,h=pic.height,margin=Math.min(154,Math.max(33,cam.f*.068*d.sky.disc/100));
 let best=Infinity,angle,pitch;
 const blocked=(x,y)=>pic.depth[Math.floor(y*h/720)*w+Math.floor(x*w/1280)]>0;
 for(let y=28;y<550;y+=14)for(let x=30;x<1260;x+=15){
  if(blocked(x,y))continue;
  const pos=C.unprojectPoint(cam,x,y,1),v=pos.map((n,i)=>n-cam.pos[i]);
  const p=Math.atan2(v[1],Math.hypot(v[0],v[2]))*180/Math.PI;
  if(p<5||p>88)continue;
  let score=((x-902)*.7)**2+(y-154)**2;
  for(const i of [-1,0,1])for(const j of [-1,0,1]){
   const u=x+i*margin,t=y+j*margin;
   if(u<0||u>=1280||t<0||t>=720||blocked(u,t))score+=30000;
  }
  if(score<best){best=score;angle=Math.atan2(v[0],v[2])*180/Math.PI;pitch=p}
 }
 if(!Number.isFinite(best)){C.app.toast('这台机位看不到足够的天空，先抬高视角。');return}
 d.tune.azimuth=angle;d.tune.altitude=pitch;
 if(C.environmentRealm(d)==='end'&&!d.sky.endFlash)d.sky.endFlash=65;
};
C.cloudClimate=(d,light)=>{
 if(!d.sky)return light;
 if(C.environmentRealm(d)!=='overworld'){
  light.noDisc=true;
  light.atmosphere={...d.sky,origin:[...d.data.origin],weather:'clear',body:'off',cloud:'off',stars:0,amount:0};
  return light;
 }
 const sky=d.sky,wet=sky.weather!=='clear';
 const normal=d.weather==='default'||d.weather==='day';
 if(light.daylight!=null){
  light.starAmount=C.clamp((.71-light.daylight)/.31,0,1);
  light.discAmount=sky.body==='auto'?C.clamp(light.directFade*4,0,1):1;
 }else if(normal&&d.style==='vanilla'){
  light.sky=[120,168,255];light.air=[192,216,255];light.light=[1,1,1];
 }
 if(wet){
  const amount=sky.weather==='storm'?.83:sky.weather==='snow'?.48:sky.weather==='rain'?.68:.44;
  const grey=d.lights[d.weather].night?[30,36,54]:sky.weather==='storm'?[65,77,93]:sky.weather==='snow'?[206,221,235]:[149,162,178];
  const mix=v=>v.map((x,i)=>x+(grey[i]-x)*amount);
  light.air=mix(light.air||[200,220,255]);light.sky=mix(light.sky||[110,165,255]);
  light.haze=Math.min(1.3,light.haze+amount*.58);light.shadow*=1-amount*.86;
  light.cloudCover=amount;light.exposure*=1-.24*amount;
 }
 light.atmosphere={...sky,origin:[...d.data.origin]};
 return light;
};
// Self-contained for worker serialization. A ray crosses at most the cloud
// slab, then steps horizontally only at cell boundaries until its first hit.
// A deterministic periodic weather field shared by the still worker and
// WebGL. Red is the horizontal density, green and blue its partial
// derivatives, alpha displaces the centre of each puff vertically. It is
// generated once per worker, not sent through project or frame messages.
C.cloudTile=function cloudTile(){
 if(cloudTile.data)return cloudTile.data;
 const out=new Uint8ClampedArray(256*256*4);
 const hash=(x,z,seed)=>{
  let v=Math.imul(x,374761393)+Math.imul(z,668265263)+Math.imul(seed,1732050807);
  v=Math.imul(v^(v>>>13),1274126177);return ((v^(v>>>16))>>>0)/4294967296;
 };
 const smooth=t=>t*t*(3-2*t);
 function noise(x,z,span,seed){
  const u=x*span,v=z*span;
  const i=Math.floor(u),j=Math.floor(v),r=smooth(u-i),s=smooth(v-j);
  const i0=(i+span)%span,j0=(j+span)%span,i1=(i0+1)%span,j1=(j0+1)%span;
  return (hash(i0,j0,seed)*(1-r)+hash(i1,j0,seed)*r)*(1-s)+
    (hash(i0,j1,seed)*(1-r)+hash(i1,j1,seed)*r)*s;
 }
 // Cluster rounded volumes around sparse cellular peaks. Warp the cells
 // before adding finer detail so no square grid is visible in the sky.
 for(let j=0;j<256;j++)for(let i=0;i<256;i++){
  const x=i/256,z=j/256,k=(i+j*256)*4;
  const p=x+.022*(noise(x,z,11,13)-.5),q=z+.022*(noise(x,z,11,37)-.5);
  const u=p*11,v=q*11,a=Math.floor(u),b=Math.floor(v);
  let peak=-1,other=-1;
  for(let y=b-1;y<=b+1;y++)for(let t=a-1;t<=a+1;t++){
   const r=(t+11)%11,s=(y+11)%11;
   const dx=u-t-.08-.84*hash(r,s,78),dz=v-y-.08-.84*hash(r,s,47);
   const n=.92-(dx*dx+dz*dz)*(.95+hash(r,s,289)*.59)-hash(r,s,145)*.53;
   if(n>peak){other=peak;peak=n}else if(n>other)other=n;
  }
  const mass=peak+.065*Math.max(0,1-(peak-other)*4)**2;
  const f=noise(x,z,27,11),g=noise(x,z,53,67);
  const height=.66*mass+.26*noise(p,q,5,156)+.19*f+.074*g+.036*noise(x,z,108,15)-.08;
  out[k]=height*255;
  out[k+3]=255*(.56*noise(p,q,15,77)+.31*f+.13*g);
 }
 for(let z=0;z<256;z++)for(let x=0;x<256;x++){
  const k=(x+z*256)*4;
  out[k+1]=128+2*(out[4*(((x+1)&255)+z*256)]-out[4*(((x+255)&255)+z*256)]);
  out[k+2]=128+2*(out[4*(x+((z+1)&255)*256)]-out[4*(x+((z+255)&255)*256)]);
 }
 return cloudTile.data=new Uint8Array(out.buffer);
};
C.createSky=(V,cam,l,hash,buildTile=C.cloudTile)=>{
 const s=l.atmosphere,env=V.environment||{},tile=env.clouds,origin=s.origin||[0,0,0];
 const ox=cam.pos[0]+origin[0]-s.east,oy=cam.pos[1]+origin[1],oz=cam.pos[2]+origin[2]-s.south;
 const base=s.height,top=base+(s.cloud==='flat'?.01:s.cloud==='billow'?s.cloudDepth??44:s.thickness),cell=s.cell;
 const sun=l.sun,night=!!l.night,rain=l.cloudCover||0;
 const opacity=s.opacity/100;
 const density=Math.min(1,s.coverage/100+rain*.4),radius=s.cloud==='billow'?Math.max(1210,cell*132):65*cell;
 const body=s.body==='auto'?(night?'moon':'sun'):s.body;
 const tex=body==='sun'?env.sun:env[s.moon];
 const r0=Math.hypot(sun[0],sun[2])||1;
 const ux=sun[2]/r0,uz=-sun[0]/r0,px=-sun[1]*sun[0]/r0,py=r0,pz=-sun[1]*sun[2]/r0;
 const wrap=(i,n)=>(i%n+n)%n;
 const clamp=x=>Math.min(1,Math.max(0,x));
 const cellFilled=(x,z)=>{
  if(!density)return false;
  let raw=tile?tile.alpha[wrap(z,tile.h)*tile.w+wrap(x,tile.w)]>96:hash(x>>1,z>>1,6)>.67;
  if(density===.5)return raw;
  const detail=hash(x>>1,z>>1,652);
  if(density<.5)return raw&&detail<density*2;
  return raw||detail<(density-.5)*2;
 };
 // An optional, world-locked cloud bank for settings that request soft
 // clouds. Coarse shapes and their finer edges use the same seed in stills
 // and moving frames, independent of camera resolution.
 const smooth=t=>t*t*(3-2*t);
 function noise(x,y,seed){
  const i=Math.floor(x),j=Math.floor(y),a=smooth(x-i),b=smooth(y-j);
  return (hash(i,j,seed)*(1-a)+hash(i+1,j,seed)*a)*(1-b)+
    (hash(i,j+1,seed)*(1-a)+hash(i+1,j+1,seed)*a)*b;
 }
 function field(x,y){
  return .57*noise(x,y,782)+.25*noise(x*2.21,y*2.21,787)+
    .12*noise(x*5.67,y*5.67,792)+.06*noise(x*12.38,y*12.38,813);
 }
 const result=[0,0,0];
 // Integrate density along each camera ray between two world heights.
 // Density tapers independently at the top, bottom and sides. Gradients
 // approximate the sun-facing boundary and the amount of cloud overhead.
 const bank=s.cloud==='billow'&&opacity&&density?buildTile():null;
 const span=top-base,texels=256/(cell*108),cut=.846-density*.60;
 const daylight=l.daylight==null?(night?0:1):clamp((l.daylight-.36)/.64);
 const cr=.26+.74*daylight,cg=.34+.66*daylight,cb=.49+.51*daylight;
 const warm=clamp((l.air[0]-l.air[2])*.006);
 function volume(dx,dy,dz,d,start,end,r,g,b){
  const len=(end-start)*d,spacing=span*.075+cell*.11;
  const steps=Math.min(28,Math.max(9,Math.ceil(len/spacing))),step=(end-start)/steps;
  const x0=dx*step*texels,z0=dz*step*texels,h0=dy*step/span;
  const t=start+.5*step;
  let x=(ox+dx*t)*texels,z=(oz+dz*t)*texels,y=(oy+dy*t-base)/span;
  const beam=clamp((dx*sun[0]+dy*sun[1]+dz*sun[2])/d),silver=beam**12;
  const weight=step*d*10.65/span;
  let trans=1,brightness=0,depth=0;
  for(let j=0;j<steps;j++,x+=x0,z+=z0,y+=h0){
   const ix=Math.floor(x),iz=Math.floor(z),u=x-ix,v=z-iz;
   const i=(ix&255)<<2,k=((ix+1)&255)<<2,row=(iz&255)<<10,next=((iz+1)&255)<<10;
   const a=i+row,f=k+row,c=i+next,e=k+next;
   const p=(1-u)*(1-v),q=u*(1-v),s=(1-u)*v,w=u*v;
   const m=(bank[a]*p+bank[f]*q+bank[c]*s+bank[e]*w)/255-cut;
   if(m<-.035)continue;
   const lift=(bank[a+3]*p+bank[f+3]*q+bank[c+3]*s+bank[e+3]*w)/255;
   const h=y-.39-.19*lift,cloud=m-h*h*1.82;
   if(cloud<=-.035)continue;
   const nx=(bank[a+1]*p+bank[f+1]*q+bank[c+1]*s+bank[e+1]*w-128)/255;
   const nz=(bank[a+2]*p+bank[f+2]*q+bank[c+2]*s+bank[e+2]*w-128)/255;
   const facing=clamp(.44+h*.93+.55*sun[1]*h-1.63*(nx*sun[0]+nz*sun[2]));
   const edge=clamp(1-m*4.1),soft=clamp((cloud+.035)*7.2);
   const dLight=.052+.64*facing+.42*edge+silver*(.205+.325*edge);
   const a0=trans*clamp(weight*smooth(soft)*.72);
   brightness+=a0*dLight;depth+=a0*(start+j*step);trans-=a0;
   if(trans<.008)break;
  }
  const alpha=1-trans;
  if(alpha>.0001){
   const scale=clamp(depth*d/(radius*alpha));
   const fade=opacity*alpha*smooth(clamp((1-scale)*1.66));
   const light=(brightness/alpha)*(1-.56*rain);
   const rr=(99+light*162+warm*28-rain*33)*cr;
   const gg=(111+light*150-warm*11-rain*37)*cg;
   const bb=(144+light*118-warm*39-rain*39)*cb;
   const haze=clamp(.025+scale*1.11);
   r+=((rr*(1-haze)+l.air[0]*haze)-r)*fade;
   g+=((gg*(1-haze)+l.air[1]*haze)-g)*fade;
   b+=((bb*(1-haze)+l.air[2]*haze)-b)*fade;
  }
  result[0]=r;result[1]=g;result[2]=b;return result;
 }
 // Project the installed pack's End sky onto six world-aligned faces.
 // Each face spans sixteen repeats. It is independent of both camera
 // translation and the Overworld's clock. Only the flash faces the light.
 const voidTile=env.end_sky,flash=env.end_flash;
 const shade=(s.endSky??100)/100,burst=(s.endFlash??0)/100;
 function voidSky(x,y,z,r,g,b){
  if(voidTile){
   const ax=Math.abs(x),ay=Math.abs(y),az=Math.abs(z),m=Math.max(ax,ay,az);
   let u,v;
   if(ay===m){u=x;v=y>0?-z:z}
   else if(az===m){u=x;v=z>0?y:-y}
   else{u=x>0?y:-y;v=z}
   u=8*u/m;v=8*v/m;
   const {p,w,h}=voidTile;
   const i=4*(Math.floor((v-Math.floor(v))*h)*w+Math.floor((u-Math.floor(u))*w));
   const a=p[i+3]/255,k=a*40/255;
   r=r*(1-a)+k*p[i];g=g*(1-a)+k*p[i+1];b=b*(1-a)+k*p[i+2];
  }
  r*=shade;g*=shade;b*=shade;
  if(burst&&flash){
   const dp=x*sun[0]+y*sun[1]+z*sun[2];
   if(dp>0){
    const u=.5+(x*ux+z*uz)/(1.55*dp),v=.5-(x*px+y*py+z*pz)/(1.55*dp);
    if(u>=0&&v>=0&&u<1&&v<1){
     const {p,w,h}=flash,i=4*(Math.floor(v*h)*w+Math.floor(u*w)),k=p[i+3]/255*burst;
     r+=p[i]*k;g+=p[i+1]*k;b+=p[i+2]*k;
    }
   }
  }
  result[0]=r;result[1]=g;result[2]=b;return result;
 }
 function sky(dx,dy,dz,r,g,b){
  if(l.realm==='end')return voidSky(dx,dy,dz,r,g,b);
  const dist=Math.hypot(dx,dy,dz),elevation=dy/dist;
  if(bank){
   const t=smooth(clamp(1-elevation*1.55));
   const u=1-smooth(clamp(-elevation*2.4))*.63;
   r=(l.sky[0]*(1-t)+l.air[0]*t)*u;
   g=(l.sky[1]*(1-t)+l.air[1]*t)*u;
   b=(l.sky[2]*(1-t)+l.air[2]*t)*u;
   const wash=52*daylight*(1-rain)*Math.max(0,(dx*sun[0]+dy*sun[1]+dz*sun[2])/dist)**7;
   r+=(255-r)*wash*.0052;g+=(240-g)*wash*.0052;b+=(240-b)*wash*.0052;
  }
  if(night&&elevation>.01&&s.stars){
   const x=Math.floor(dx/dist*329),y=Math.floor(elevation*329),z=Math.floor(dz/dist*329);
   const light=hash(x,y,z,3);
   if(light>.997){
    const q=(light-.997)*620*s.stars*(1-rain)*(l.starAmount??1);
    r+=q;g+=q;b+=q;
   }
  }
  if(body!=='off'){
   const near=(dx*sun[0]+dy*sun[1]+dz*sun[2])/dist;
   if(near>.4){
    const u=(dx*ux+dz*uz)/dist/near,v=(dx*px+dy*py+dz*pz)/dist/near;
    const scale=(body==='moon'?.42:.52)*s.disc*.01;
    const x=u/scale+.5,y=.5-v/scale;
    const strength=(l.discAmount??1)*(1-rain);
    const glow=(body==='moon'?18:bank?81:54)*Math.exp(-7*(u*u+v*v)/(scale*scale))*strength;
    if(bank){
      const scatter=clamp(glow*.0084);r+=(261-r)*scatter;g+=(255-g)*scatter;b+=(245-b)*scatter;
     }else{r+=glow;g+=glow*.92;b+=glow*.72;}
    if(x>=0&&y>=0&&x<1&&y<1){
     if(tex){
      const k=((y*tex.h|0)*tex.w+(x*tex.w|0))*4;
      // The texture can include an outer halo. In the volume sky the
      // atmosphere already lights this area, preserve the square centre.
      const m=tex.p[k+3]/255*strength*(bank&&body==='sun'?.12+.88*smooth(clamp((tex.p[k]-92)/146)):1);
      r+=tex.p[k]*m;g+=tex.p[k+1]*m;b+=tex.p[k+2]*m;
     }else if(Math.max(Math.abs(x-.5),Math.abs(y-.5))<.135){
      r+=210*strength;g+=210*strength;b+=206*strength;
     }
    }
   }
  }
  if(s.cloud!=='off'&&opacity&&density&&Math.abs(dy)>.00001){
   const start=Math.max(0,(dy>0?base-oy:top-oy)/dy);
   const end=Math.min(radius/dist,(dy>0?top-oy:base-oy)/dy);
   if(end>start&&bank)return volume(dx,dy,dz,dist,start,end,r,g,b);
   if(end>start&&s.cloud==='soft'){
    const t=start+(end-start)*.36;
    const x=(ox+dx*t)/(cell*5),z=(oz+dz*t)/(cell*5);
    const n=field(x,z),q=clamp((n-.79+density*.65)*6.1);
    if(q>0){
     const m=opacity*smooth(q)*clamp((radius-dist*t)/(radius*.41));
     const scale=.09+s.thickness*.018;
     const slope=n-field(x+sun[0]*scale,z+sun[2]*scale);
     const cross=Math.max(0,(dx*sun[0]+dy*sun[1]+dz*sun[2])/dist);
     const light=(.82+clamp(.4+slope*3)*.24-.15*q+.31*cross**7)*(1-rain*.48);
     const rim=(1-q)*cross**12*62;
     const R=light*(152+l.air[0]*.49)+rim,G=light*(162+l.air[1]*.39)+rim*.7,B=light*(185+l.air[2]*.25)+rim*.47;
     r+=(R*(night?.28:1)-r)*m;g+=(G*(night?.35:1)-g)*m;b+=(B*(night?.5:1)-b)*m;
    }
   }else if(end>start){
    let t=start,x=Math.floor((ox+dx*t)/cell),z=Math.floor((oz+dz*t)/cell),face=dy>0?.86:1;
    const sx=dx>0?1:-1,sz=dz>0?1:-1;
    let tx=((x+(sx>0?1:0))*cell-ox)/dx,tz=((z+(sz>0?1:0))*cell-oz)/dz;
    const vx=Math.abs(cell/dx),vz=Math.abs(cell/dz);
    for(let n=0;n<80&&t<end;n++){
     if(cellFilled(x,z)){
      const m=opacity*clamp((radius-dist*t)/(radius*.38));
      const brightness=face*(1-rain*.44),shade=night?.33:1;
      r+=((210+l.air[0]*.19)*brightness*shade-r)*m;
      g+=((210+l.air[1]*.19)*brightness*(night?.4:1)-g)*m;
      b+=((211+l.air[2]*.18)*brightness*(night?.54:1)-b)*m;
      break;
     }
     if(tx<tz){t=tx;x+=sx;tx+=vx;face=.69}
     else{t=tz;z+=sz;tz+=vz;face=.77}
    }
   }
  }
  result[0]=r;result[1]=g;result[2]=b;return result;
 }
 const snow=s.weather==='snow',drops=snow?env.snow:env.rain;
 const active=drops&&s.amount&&['snow','rain','storm'].includes(s.weather);
 // Project vertical sheets into the same camera. The depth test prevents
 // distant precipitation showing through a wall, even under a roof.
 function weather(dx,dy,dz,t){
  const r=Math.hypot(dx,dz);if(r<.12)return 0;
  const angle=Math.atan2(dx,dz)/Math.PI*.5;
  let value=0;
  for(let n=0;n<3;n++){
   const depth=(2.4+n*4.35)/r;
   if(t&&depth>=t)continue;
   const ix=Math.floor(cam.pos[0]+dx*depth),iz=Math.floor(cam.pos[2]+dz*depth),y=cam.pos[1]+dy*depth;
   if(ix>=0&&iz>=0&&ix<V.width&&iz<V.depth&&V.canopy&&y<V.canopy[ix+iz*V.width])continue;
   const repeat=snow?5+n*7:8+n*11;
   const u=wrap(Math.floor((angle*repeat+n*.36)*drops.w),drops.w);
   const v=wrap(Math.floor((n*.217-(y+origin[1])/(snow?8:6))*drops.h),drops.h);
   const k=(v*drops.w+u)*4;
   value+=drops.p[k+3]/255*(.78-.21*n);
  }
  return clamp(value*s.amount*.013);
 }
 return {sky,weather:active?weather:null,snow};
};
})();
