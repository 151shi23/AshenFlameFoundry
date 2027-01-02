/* Adapter from artist settings to AThumbNail's own still renderer.
   No pack-name matching. Keep the 2D edit values intact. The 3D scene
   stores its normal light and a separately resolved terrain result. */
(()=>{
'use strict';
const C=window.CoverStudio,{clamp}=C;
const blend=(a,b,t)=>a+(b-a)*t;
const mix=(a,b,t)=>a.map((n,i)=>blend(n,b[i],t));
const tint=(v,k=1)=>v.map(x=>clamp(x*k,0,255));
const hex=v=>'#'+tint(v).map(x=>Math.round(x).toString(16).padStart(2,'0')).join('');
const white=[1,1,1];
const range=(n,max=2)=>clamp(n,0,max);
const part=(v,key)=>Object.assign({},v.options,v.profiles[key-1]?.values);
C.lookValues=v=>part(v,v.choice);
C.measureLook=(look,night=false,dusk=false)=>{
 if(!look?.amount||look.kind!=='iris')return null;
 const o=C.lookValues(look),a=look.amount/100;
 const has=(...keys)=>keys.some(k=>o[k]!=null);
 const rgb=(prefix,scale=1)=>{
  const v=['R','G','B'].map(c=>o[prefix+c]);return v.every(Number.isFinite)?v.map(x=>range(x/scale,2.5)):null;
 };
 const bsl=has('LIGHT_DR','LIGHT_DAY_RED','TONEMAP_WHITE_CURVE','SKY_DENSITY_D','DISABLE_BLOOM');
 const comp=has('SHADER_STYLE','TM_EXPOSURE','T_VIBRANCE');
 const percent=has('LIGHTMAP_SKY_DAY_R','SCREEN_SPACE_AMBIENT_OCCLUSION','GODRAY_STRENGTH')&&has('BRIGHTNESS');
 const relative=(n,start)=>n==null?start:percent?start+n*.01:n;
 const spatial=has('SHADOW','SHADOWS','SHADOW_QUALITY','LIGHT_SHAFT','VL','GODRAYS','SHADOW_PCF','LIGHT_DR','CLOUDS_CUMULUS');
 const q=o.SHADOW_QUALITY,shadows=q!=null?+(q>=0):o.SHADOWS??o.SHADOW??1;
 const ao=o.SSAO_QUALI_DEFINE!=null?+(o.SSAO_QUALI_DEFINE>0):o.GTAO??o.SSAO??o.SCREEN_SPACE_AMBIENT_OCCLUSION??o.AO??1;
 const aoGain=o.SSAO_I!=null?o.SSAO_I/100:o.AO_STRENGTH??(o.SSAO_STRENGTH??.5)*2;
 const bloom=(o.BLOOM_ENABLED??o.BLOOM??+has('BLOOM_INTENSITY','BLOOM_STRENGTH','BLOOM_AMOUNT'))&&!o.DISABLE_BLOOM;
 const vig=o.VIGNETTE??o.VIGNETTE_R??+has('VIGNETTE_INTENSITY','VIGNETTE_STRENGTH');
 const raySwitch=o.LIGHTSHAFT_QUALI_DEFINE!=null?o.LIGHTSHAFT_QUALI_DEFINE>0:o.GODRAYS??o.VL??o.LIGHT_SHAFT;
 const rayScale=night?o.LIGHTSHAFT_NIGHT_I:o.LIGHTSHAFT_DAY_I;
 const EV=bsl?o.EXPOSURE??0:o.MANUAL_EXPOSURE_VALUE??0;
 const gain=2**clamp(EV,-3,3)*(o.GRADE_BRIGHTNESS??o.TM_EXPOSURE??(bsl?1:o.EXPOSURE??1));
 const temp=clamp(((o.GRADE_WHITE_BALANCE??6500)-6500)/3000,-1,1);
 const time=night?'N':dusk?'E':'D',slot=night?'NIGHT':dusk?'MORNING':'NOON';
 const direct=rgb('LIGHT_'+time,255);
 const legacy=night?'LIGHT_NIGHT_':'LIGHT_DAY_';
 const legacyLight=['RED','GREEN','BLUE'].map(c=>o[legacy+c]);
 const mult=o.LIGHT_COLOR_MULTS?rgb('LIGHT_'+slot+'_'):null;
 const sun=direct||(legacyLight.every(Number.isFinite)?legacyLight.map(x=>range(x/205)):null)||mult||
  (night?rgb('MOON_'):rgb(dusk?'SUN_E':'SUN_N')||rgb('SUN_'))||white;
 const energy=direct?(o['LIGHT_'+time+'I']??1.4)/1.4:mult?o['LIGHT_'+slot+'_I']:o[night?'MOON_I':'SUN_I'];
 const ambient=rgb('AMBIENT_'+time,255);
 const energyFill=ambient?(o['AMBIENT_'+time+'I']??.6)/.6:(o.AMBIENT_MULT??100)/100;
 const daySky=rgb('SKY_',255),gradient=rgb('SKY_'+(night?'MIDNIGHT':dusk?'SUNSET':'NOON')+'_');
 const atmosphere=o.ATM_COLOR_MULTS?rgb('ATM_'+slot+'_'):null;
 const fog=o.ATMOSPHERIC_FOG===0?0:o.FOG_DENSITY??o.FOG_AMOUNT??((o.ATM_FOG_MULT??1)*100/Math.max(10,o.ATM_FOG_DISTANCE??100));
 const cloudType=o.CLOUD_STYLE_DEFINE===-1?(o.SHADER_STYLE===4?3:1):o.CLOUD_STYLE_DEFINE??(has('CLOUDS_CUMULUS','CLOUDS_CU')?3:null);
 const cover=o.CLOUDS_CUMULUS===0||o.CLOUDS===0||cloudType===0||o.CLOUDS_CU===0&&o.CLOUDS_CI===0&&o.CLOUDS_AC===0?0:
  o.CLOUDS_CUMULUS_COVERAGE??o.CLOUD_UNBOUND_AMOUNT??(o.CLOUD_AMOUNT??10)/10;
 const lamp=rgb('BLOCKLIGHT_',bsl?255:1);
 return {
  waterGloss:o.ENVIRONMENT_REFLECTIONS===0||o.SKY_REFLECTIONS===0||o.WATER_REFLECT_QUALITY===0?0:range(.58+.12*(o.WATER_REFLECT_QUALITY??2),1),
  waterOpacity:range((o.WATER_ALPHA_MULT??100)/100,2),
  a,spatial,roll:spatial?(night?.185:.41):0,shadow:range(shadows,1),soft:!!(o.SHADOW_FILTERING??o.SHADOW_FILTER??o.SHADOW_PCF??true),quality:clamp(q??2,0,5),
  entity:o.ENTITY_SHADOWS!==0,ao:range(ao*aoGain),fog:range(fog,5),
  shafts:raySwitch?range(o.LIGHT_SHAFT_STRENGTH??(o.GODRAY_STRENGTH!=null?o.GODRAY_STRENGTH*4:(rayScale??100)/100),3):0,
  bloom:bloom?range(o.BLOOM_INTENSITY??o.BLOOM_AMOUNT??(o.BLOOM_STRENGTH??(comp?.12:1))/(comp?.12:1),3):0,
  vignette:vig?range(o.VIGNETTE_INTENSITY??o.VIGNETTE_STRENGTH??1):0,
  coverage:range(cover),opacity:range(o.CLOUD_OPACITY??1),cloudStyle:cloudType,
  sun,energy:range(energy??1,2.5),ambient,fill:range(energyFill,2.5),lamp,
  blockGain:range(o.BLOCKLIGHT_INTENSITY??o.BLOCKLIGHT_I??1),sky:gradient?gradient.map(x=>Math.sqrt(x)*255):!night&&!dusk&&daySky?tint(daySky,255*range(o.SKY_I??1)):null,
  atmosphere,airGain:o.ATM_COLOR_MULTS?range(o['ATM_'+slot+'_I']??1):1,
  density:range((o.SKY_DENSITY_D??.35)/.35,3),
  sat:range(o.GRADE_SATURATION??o.T_SATURATION??relative(o.SATURATION,o.Colorboost?1.23:1),2.5),
  contrast:range(o.GRADE_CONTRAST??o.TM_CONTRAST??relative(o.CONTRAST,1),2.5),
  vibrance:clamp(o.T_VIBRANCE??relative(o.VIBRANCE,1),0,2),gain:range(gain,5),lift:clamp((o.BRIGHTNESS??0)*.01,-.8,.8),
  orange:clamp(o.GRADE_ORANGE_SAT_BOOST??0,-.7,.7),teal:clamp(o.GRADE_TEAL_SAT_BOOST??0,-.7,.7),
  green:clamp(o.GRADE_GREEN_SAT_BOOST??0,-.7,.7),temp
 };
};
C.lookTerrain=(d,l)=>{
 const p=C.measureLook(d.draft.look,l.night,d.weather==='sunset');if(!p)return l;
 const {a}=p,atm=l.atmosphere;
 if(atm&&atm.cloud!=='off'&&d.sky?.lookClouds!==false){
  atm.coverage=Math.round(clamp(atm.coverage*blend(1,p.coverage,a),0,100));
  atm.opacity=Math.round(clamp(atm.opacity*blend(1,p.opacity,a),0,100));
  if(a===1&&!p.coverage)atm.cloud='off';
  else if(p.cloudStyle===3&&atm.cloud==='volume')atm.cloud='billow';
 }
 if(p.sky)l.sky=tint(mix(l.sky,p.sky,a*.82));
 if(p.atmosphere){
  const adjust=v=>tint(v.map((x,i)=>blend(x,x*p.atmosphere[i]*p.airGain,a)));
  l.air=adjust(l.air);l.sky=adjust(l.sky);
 }
 if(p.density!==1&&!l.night)l.air=tint(mix(l.air,p.density<1?l.sky:[220,224,235],Math.min(.46,Math.abs(p.density-1)*.45)*a));
 l.haze=clamp(l.haze*blend(1,p.fog,a),0,3);
 l.smooth=(l.smooth??1)*blend(1,p.ao,a);
 if(!p.spatial)return l;
 const base=d.style==='vanilla',night=!!l.night;
 const fill=night?.38:.62;
 l.style='studio';
 l.soft=p.soft;
 l.ambientTint=p.ambient?mix(white,p.ambient,.52*a):mix(white,night?[.7,.81,1.1]:[.88,.96,1.09],a);
 l.light=mix(l.light||white,p.sun.map((n,i)=>n*(l.light?.[i]??1)),a*.62);
 l.base=blend(l.base??fill,(base?fill:l.base??fill)*p.fill,a);
 l.diffuse=(base?0:l.diffuse??.69)*(1-a)+(base?night?.32:.68:l.diffuse??.69)*p.energy*a;
 l.shadow=clamp(l.shadow*blend(base?0:1,p.shadow,a),0,1.5);
 l.packShadow=p.quality;
 l.waterGloss=p.waterGloss*a;l.waterOpacity=blend(1,p.waterOpacity,a);
 if(p.lamp)l.blockTint=mix([1,.72,.44],p.lamp.map(x=>x*p.blockGain),a);
 if(p.shafts&&!l.noDisc&&atm?.body!=='off')l.shafts=p.shafts*(night?.24:1)*a*(1-(l.cloudCover||0));
 return l;
};
C.lookLight=state=>{
 const v=state.background?.view,l=state.light;
 const p=C.measureLook(state.look,v?.light?.night,v?.weather==='sunset');
 if(!p)return l;
 const {a}=p;
 const out={...l,lookGrade:p,
  bloom:clamp((l.bloom||0)+p.bloom*22*a,0,95),vignette:clamp((l.vignette||0)+p.vignette*17*a,0,90),
  saturation:l.saturation*blend(1,p.sat,a),contrast:l.contrast*blend(1,p.contrast,a)};
 if(p.spatial&&v?.match!==false){
  const base=v?.style==='vanilla',night=!!v?.light?.night,dim=v?.light?.exposure||1;
  const source=C.rgb(l.tint),tinted=source.map((x,i)=>x*p.sun[i]);
  out.tint=hex(mix(source,tinted,.62*a));
  if(p.ambient)out.fill=hex(mix(C.rgb(l.fill||'#afcfff'),tint(p.ambient,255),a*.68));
  out.ambient=blend(l.ambient,(base?(night?51:78)*dim:l.ambient)*p.fill,a);
  out.key=blend(l.key,(base?(night?36:58)*dim:l.key)*p.energy,a);
  out.occlusion=blend(l.occlusion??52,(base?50:l.occlusion??52)*p.ao,a);
  if(base){
   out.shadowMode=p.shadow&&p.entity?'cast':'contact';
   out.specular=44*a;out.cool=blend(l.cool||0,32,a);out.bounce=18*a;
   out.skyReflection=19*a;out.self=71*a;
  }
  if((!p.shadow||!p.entity)&&out.shadowMode==='cast')out.shadowMode='contact';
 }
 return out;
};
// Extra grading is applied to the finished scene, before foreground type.
// Inputs are display-referred RGB. Keep neutral values exactly neutral.
C.extraGrade=(pixels,p)=>{
 const {a,temp,teal,green,orange,vibrance,gain,lift}=p;
 if(!p.roll&&!temp&&!teal&&!green&&!orange&&vibrance===1&&gain===1&&!lift)return;
 const kr=gain*(1+temp*.17),kb=gain*(1-temp*.2),base=lift*255;
 for(let j=0;j<pixels.length;j+=4){
  if(!pixels[j+3])continue;
  const r=pixels[j],g=pixels[j+1],b=pixels[j+2],y=r*.213+g*.715+b*.072;
  const roll=p.roll*(1-y/255);
  const v=1+(vibrance-1)*(1-(Math.max(r,g,b)-Math.min(r,g,b))/255)
    +(green*Math.max(0,g-Math.max(r,b))+orange*Math.max(0,Math.min(r,g)-b)+teal*Math.max(0,Math.min(g,b)-r))/140;
  pixels[j]=blend(r,(y+(r-y)*v)*kr*(1+roll)+base,a);
  pixels[j+1]=blend(g,(y+(g-y)*v)*gain*(1+roll)+base,a);
  pixels[j+2]=blend(b,(y+(b-y)*v)*kb*(1+roll)+base,a);
 }
};
})();
