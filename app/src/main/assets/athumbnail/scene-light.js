/* One approach to light and colour on both surfaces. The sky and terrain
   stay world-relative. The directional light is rotated into the actor
   camera by the viewfinder before the ordinary 2D material pass. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,btn,bar,line,note}=A;
const grade={saturation:100,contrast:100,vignette:0,bloom:0,lowerFade:0,upperFade:0};
const extras={cool:27,bounce:8,self:64,occlusion:46,specular:36,skyReflection:20};
const settings={saturation:[35,185],contrast:[45,155],bloom:[0,70],vignette:[0,90],bounce:[0,110],cool:[0,100],self:[0,100],
 occlusion:[0,100],specular:[0,100],skyReflection:[0,100],key:[0,155],ambient:[10,170],lowerFade:[0,100],upperFade:[0,100]};
const copy=(src,defaults)=>Object.fromEntries(Object.keys(defaults).map(k=>[k,src[k]??defaults[k]]));
C.defaultFinish=(style,l)=>{
 if(style==='vanilla')return {...grade};
 if(style==='legacy')return copy(l,grade);
 return {...grade,...extras,contrast:106,saturation:109,bloom:12,vignette:9,ambient:73,key:54};
};
C.initFinish=(d,view)=>{
 d.style=view?.style||(view?'legacy':'vanilla');
 d.finish=C.defaultFinish(d.style,d.draft.light);
 d.profile=view?.profile||'';
 if(view)for(const k of Object.keys(d.finish)){
  const n=view.finish?.[k];if(Number.isFinite(n))d.finish[k]=C.clamp(n,...settings[k]);
 }
 // Preserve any subsequent grading or relighting in the 2D workspace.
 if(d.reframe&&view?.style&&view?.match){
  const l=d.draft.light;
  for(const k of Object.keys(d.finish)){
   if(Number.isFinite(l[k])&&l[k]!==view.applied?.[k])d.finish[k]=C.clamp(l[k],...settings[k]);
  }
  if(view.applied&&l.source!=='point'){
   if(l.angle!==view.applied.angle)d.tune.azimuth=wrap(view.cam.yaw+180-(view.cam.java?-1:1)*l.angle);
   if(l.elevation!==view.applied.elevation)d.tune.altitude=C.clamp(l.elevation,5,88);
  }
 }
};
const wrap=n=>((n+540)%360)-180;
const profile=d=>d.profile==='match'?d.draft.light:C.lightPresets.find(p=>p.id===d.profile);
C.applyLightStyle=(d,style,id='')=>{
 if(!['vanilla','studio'].includes(style))return;
 d.style=style;d.profile=id;
 d.finish=C.defaultFinish(style,d.draft.light);
 const l=profile(d);
 if(l&&style==='studio'){
  d.finish={...d.finish,...copy(l,d.finish)};
  d.tune.azimuth=wrap(d.opt.angle+180-(d.data.place?-1:1)*l.angle);
  d.tune.altitude=C.clamp(l.elevation,5,88);
 }
 $('match-light').checked=true;
};
C.terrainFinish=(d,l)=>{
 l.style=d.style;
 if(d.style==='vanilla')l.soft=false;
 if(d.style==='studio'){
  const p=profile(d);
  const rgb=C.rgb(p?.tint||'#fff6e9');
  const tint=l.light||[1,.96,.88];
  l.light=tint.map((x,i)=>.34*x+.66*rgb[i]/255);
  l.base=d.finish.ambient*.0081*(l.daylight!=null?.45+.55*l.daylight:1);
  l.diffuse=d.finish.key*.0106*(l.daylight??1)*(.35+.65*(l.directFade??1));
  l.smooth=d.finish.occlusion/50;
 }
 return C.realmLight(d,C.lookTerrain(d,C.cloudClimate(d,l)));
};
C.finishLamp=(d,base,l)=>{
 if(l.realm)return C.realmLamp(d,base,l);
 if(d.style==='legacy')return base;
 const night=l.night,dim=l.exposure||1;
 const sun=l.daylight==null?(night?0:1):C.clamp((l.daylight-.36)/.64,0,1);
 if(d.style==='vanilla'){
  return {...base,...d.finish,cool:50*(1-sun),self:0,occlusion:0,specular:0,skyReflection:0,bounce:0,shadowMode:'contact',
   shadow:C.clamp(Math.round(57*l.shadow),0,100),fill:night?'#8da9ff':'#ffffff',tint:night?'#bcceff':'#ffffff',
   key:Math.round((14+9*sun)*dim),ambient:Math.round((47+42*sun)*dim)};
 }
 const p=profile(d),warm=.65+sun*.35;
 return {...base,...d.finish,shadowMode:'cast',shadow:Math.round(61*l.shadow),
  fill:d.profile==='match'?p?.fill||base.fill:base.fill,tint:p?.tint||base.tint,
  key:Math.round(d.finish.key*dim*warm*(.35+.65*(l.directFade??1))),ambient:Math.round(d.finish.ambient*dim*warm)};
};
C.finishGrade=d=>copy(d.finish,grade);
// Only save controls the artist set. Project data, imported shader
// profiles, world coordinates and thumbnails stay outside local presets.
const storage='athumbnail.scene.moods.v1';
const tuneRange={azimuth:[-180,180],altitude:[0,90],power:[45,175],shadows:[0,150],fog:[0,130]};
const within=(n,[a,b])=>Number.isFinite(n)&&n>=a&&n<=b;
const valid=p=>p&&typeof p.name==='string'&&p.name.length<=24&&typeof p.weather==='string'&&p.weather.length<32&&
 ['vanilla','studio','legacy'].includes(p.style)&&p.sky&&C.validSky(p.sky)&&
 typeof p.match==='boolean'&&['','match',...C.lightPresets.map(q=>q.id)].includes(p.profile)&&
 p.tune&&Object.entries(tuneRange).every(([k,r])=>within(p.tune[k],r))&&
 (p.tune.time==null||Number.isInteger(p.tune.time)&&within(p.tune.time,[0,1439]))&&
 p.finish&&Object.entries(p.finish).every(([k,n])=>Object.hasOwn(settings,k)&&within(n,settings[k]));
function moods(){
 try{const list=JSON.parse(localStorage.getItem(storage));if(Array.isArray(list))return list.filter(valid).slice(0,24)}catch{}
 return [];
}
function moodPanel(d){
 const list=moods();
 return `<details class="scene-more mood-library" ${d.moodOpen?'open':''}><summary>我的光影与天气 · ${list.length}</summary>
 <div class="mood-line"><input type="text" id="mood-name" maxlength="24" aria-label="光影方案名" placeholder="如 暴雪黄昏">${btn('save-mood','保存','save')}</div>
 <small>保存时刻、光源、云和天气。套用时保留当前机位和光影包。</small>
 ${list.map((p,i)=>`<div class="mood-line"><button data-action="apply-mood" data-val="${i}">${iconTime(p.tune.time)}<span class="cut">${A.esc(p.name)}</span></button>${btn('forget-mood','','trash',String(i),'icon','移除方案 '+p.name)}</div>`).join('')}</details>`;
}
function iconTime(t){return t==null?A.icon('sun'):'<small>'+[Math.floor(t/60),t%60].map(q=>String(q).padStart(2,'0')).join(':')+'</small>'}
C.changeMood=(d,action,index)=>{
 const list=moods(),p=list[index];
 if(action==='apply'){
  if(!p)return false;
  d.history.flush();
  const tune=Object.fromEntries(Object.keys(tuneRange).map(k=>[k,p.tune[k]]));
  if(p.tune.time!=null){
   tune.time=p.tune.time;d.weather=C.timeLight(tune.time).phase;
  }else if(Object.hasOwn(d.lights,p.weather))d.weather=p.weather;
  d.tune=tune;d.style=p.style;d.profile=p.profile;d.sky=C.newSky(d,p.sky);
  d.finish=copy(p.finish,C.defaultFinish(p.style,d.draft.light));
  $('match-light').checked=p.match;
  d.syncChanged=true;
 }else{
  if(action==='save'){
   const name=$('mood-name').value.trim()||'光影方案 '+(list.length+1);
   const t={name,style:d.style,tune:d.tune,sky:d.sky,finish:d.finish,profile:d.profile,weather:d.weather,match:$('match-light').checked};
   if(!valid(t)){A.toast('部分光影参数超出范围，请重置后再存',true);return false}
   if(list.length>=24){A.toast('已保存 24 个方案，请先移除一条',true);return false}
   list.unshift(t);
  }else if(action==='forget'&&p)list.splice(index,1);
  else return false;
  try{localStorage.setItem(storage,JSON.stringify(list))}catch{A.toast('无法写入本地储存，请检查可用空间',true);return false}
 }
 d.moodOpen=true;return true;
};
C.lightPanel=(d,maker)=>{
 const t=d.tune,full=d.style!=='vanilla';
 const trim=(name,k)=>maker(name,'finish-'+k,...settings[k],d.finish[k]);
 const choices=[['vanilla','原版'],['studio','增强']];
 const palettes=[['match','沿用 2D'],...C.lightPresets.map(p=>[p.id,p.name])];
 return A.lookButton(d.draft.look)+moodPanel(d)+bar('light-style',choices,full?'studio':'vanilla')+
  (full?`<div class="light-presets">${palettes.map(([key,name])=>`<button data-action="light-preset-3d" data-val="${key}" aria-pressed="${d.profile===key}">${name}</button>`).join('')}</div>`:
   note('原版方块明暗、存档亮度与脚底阴影。增强模式可调投影、补光和泛光。'))+
  maker('光源方位 (°)','azimuth',-180,180,t.azimuth,.1)+maker('光源高度 (°)','altitude',5,88,t.altitude,.1)+
  maker('曝光 (%)','power',45,175,t.power)+maker(full?'投影强度 (%)':'脚底阴影 (%)','shadows',0,150,t.shadows)+(C.environmentRealm(d)==='overworld'?maker('雾浓度 (%)','fog',0,130,t.fog):maker('雾浓度 (%)','sky-realmFog',0,130,d.sky.realmFog))+
  (full&&d.style==='studio'?
   trim('主光 (%)','key')+trim('环境光 (%)','ambient')+trim('反射补光 (%)','bounce')+
   `<details class="scene-more" open><summary>调色与泛光</summary>${trim('饱和度 (%)','saturation')+trim('对比度 (%)','contrast')+trim('泛光 (%)','bloom')+trim('暗角 (%)','vignette')}</details>
   <details class="scene-more"><summary>材质与阴影</summary>${trim('冷色填充 (%)','cool')+trim('环境遮蔽 (%)','occlusion')+trim('自身阴影 (%)','self')+trim('高光 (%)','specular')+trim('天空反射 (%)','skyReflection')}</details>`:'')+
  line(btn('light-default','重置场景光影','undo'));
};
})();
