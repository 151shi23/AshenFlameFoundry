// The atmosphere and the source of blocks are intentionally independent.
// A change of sky must never move a stand, rewrite a world key or open a ZIP.
(()=>{
'use strict';
const C=window.CoverStudio;
const presets={
 wastes:['下界荒地',[27,4,9],[132,33,21],[1.07,.78,.69],[.98,.6,.56]],
 crimson:['绯红森林',[31,3,11],[106,13,30],[1.08,.63,.66],[1,.48,.57]],
 warped:['诡异森林',[5,23,32],[21,78,78],[.62,.96,.96],[.43,.9,.9]],
 valley:['灵魂沙峡谷',[9,26,33],[32,95,108],[.75,.91,1.03],[.5,.85,.97]],
 basalt:['玄武岩三角洲',[22,19,21],[86,76,73],[.98,.88,.84],[.91,.8,.78]],
 end:['末地',[13,7,21],[49,31,63],[.91,.78,1.08],[.79,.64,1.03]]
};
C.realms={auto:'自动',overworld:'主世界',nether:'下界',end:'末地'};
C.netherTypes=Object.fromEntries(Object.entries(presets).filter(([id])=>id!=='end').map(([id,[name]])=>[id,name]));
C.environmentRealm=d=>{
 const explicit=d.sky?.realm;
 if(explicit&&explicit!=='auto')return explicit;
 const dim=d.data?.place?.dim;
 return dim==='minecraft:the_nether'?'nether':dim==='minecraft:the_end'?'end':d.data?.defaultRealm||'overworld';
};
C.realmNames=d=>({...C.realms,auto:'自动 · '+C.realms[C.environmentRealm({data:d.data})]});
C.realmLight=(d,l)=>{
 const realm=C.environmentRealm(d),end=realm==='end';
 if(realm==='overworld')return l;
 const [,sky,air,light,fill]=presets[end?'end':d.sky.netherType]||presets.wastes;
 // Retain artistic directional light and custom material response, but
 // never inherit a sun, moon, sky glow or weather from another dimension.
 const ambient=fill.map((v,i)=>v*(l.ambientTint?.[i]||1));
 const key=light.map((v,i)=>v*(l.light?.[i]||1));
 const density=(d.sky.realmFog??85)/100;
 const atmosphere={...d.sky,origin:[...d.data.origin],cloud:'off',body:'off',weather:'clear',stars:0,amount:0};
 return {...l,realm,sky,air,light:key,ambientTint:d.style==='vanilla'?null:ambient,atmosphere,skyFloor:end?.52:.45,
  groundHeat:(d.sky.realmHeat??62)/100,
  base:l.base??.57,night:false,daylight:end?.72:.78,shadow:(l.shadow??1)*.89,
  diffuse:(l.diffuse??.69)*.78,cloud:false,cloudCover:0,noDisc:true,discAmount:0,starAmount:0,
  shafts:0,glow:null,haze:density*(end?1.32:3.24-.73*density),fogStart:end?3:1.4};
};
C.realmLamp=(d,base,l)=>{
 const exposure=l.exposure??1,ambient=l.ambientTint||presets[l.realm==='end'?'end':d.sky.netherType]?.[4]||l.light;
 const color=v=>'#'+v.map(t=>Math.round(C.clamp(t,0,1)*255).toString(16).padStart(2,'0')).join('');
 const studio=d.style==='studio',t=studio?d.finish:{ambient:85,key:29};
 return {...base,...d.finish,fill:color(ambient),tint:color(l.light),cool:C.clamp((d.sky.realmTint??46)+(studio?(d.finish.cool-27):0),0,100),
  ambient:Math.min(170,Math.round(t.ambient*exposure*(studio?.83:.95))),key:Math.min(155,Math.round(t.key*exposure*(studio?.67:.79))),
  bounce:studio?d.finish.bounce:4,specular:studio?d.finish.specular:0,self:studio?d.finish.self:0,
  occlusion:studio?d.finish.occlusion:0,skyReflection:studio?d.finish.skyReflection:0,
  shadowMode:studio?'cast':'contact',shadow:Math.round(64*l.shadow)};
};
C.realmBar=d=>{
 const {option}=C.app,realm=C.environmentRealm(d),s=d.sky;
 const pick=`<label class="realm-choice"><span>维度</span><select id="realm-select" title="只更换天空和受光，保留地形和站位" aria-label="环境维度">${option(C.realmNames(d),s.realm)}</select></label>`;
 if(realm==='overworld')return pick;
 const alt=realm==='nether'?`<select aria-label="下界群系" id="nether-type">${option(C.netherTypes,s.netherType)}</select>`:'<b>末地</b>';
 return pick+`<div class="realm-night ${realm}" data-biome="${s.netherType}">${alt}<small>无昼夜变化</small>
  <button type="button" data-action="finder-pane" data-val="sky">调节雾气</button></div>`;
};
})();
