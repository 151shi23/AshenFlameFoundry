// CPU and WebGL share the same shaded atlas. The grayscale source sprite
// is multiplied once, before adding bloom. No random values are pulled from
// the motion generator here, so switching a color mode never moves a mote.
(()=>{
'use strict';
const C=window.CoverStudio;
C.particleTones={vanilla:'原版着色',custom:'自定义渐变',raw:'贴图原色'};
C.particleParamColor=id=>/^(dust|dust_color_transition|trail|tinted_leaves|falling_dust|entity_effect|ambient_entity_effect|instant_effect|effect|firework|flash)$/.test(id);
const rgb=(r,g=r,b=r)=>'#'+[r,g,b].map(t=>Math.round(C.clamp(t,0,1)*255).toString(16).padStart(2,'0')).join('');
const water='#334dff',tear=rgb(.51171875,.03125,.890625),spore=rgb(.32,.5,.22);
const fixed={
 falling_lava:rgb(1,2/7,1/12),landing_lava:rgb(1,2/7,1/12),falling_dripstone_lava:rgb(1,2/7,1/12),
 dripping_dripstone_water:water,falling_dripstone_water:water,dripping_water:water,falling_water:water,
 dripping_honey:rgb(.622,.508,.082),falling_honey:rgb(.582,.448,.082),landing_honey:rgb(.522,.408,.082),
 falling_nectar:rgb(.92,.782,.72),falling_spore_blossom:spore,spore_blossom_air:spore,
 dripping_obsidian_tear:tear,falling_obsidian_tear:tear,landing_obsidian_tear:tear,
 white_smoke:'#bab1c2',white_ash:'#bab1c2',snowflake:rgb(.923,.964,.999),
 crimson_spore:rgb(.9,.4,.5),warped_spore:rgb(.1,.1,.3),underwater:rgb(.4,.4,.7),dolphin:rgb(.3,.5,1),
 glow_squid_ink:rgb(.2,.8,.6),squid_ink:'#000000',sneeze:rgb(.22,1,.53),
 wax_on:rgb(.91,.55,.08),wax_off:rgb(1,.9,1),electric_spark:rgb(1,.9,1),
 block:'#999999',block_crumble:'#999999',dust_pillar:'#999999'
};
const part=t=>t-Math.floor(t);
const tint=(hex,...scale)=>rgb(...C.rgb(hex).map((v,i)=>v/255*(scale[i]??scale[0])));
const mix=(d,f)=>d.particleColor===d.particleEnd?d.particleColor:C.mix(d.particleColor,d.particleEnd,f);
C.particleShade=(id,d,m)=>{
 const u=m.noise,t=m.age;
 if(d.particleTone==='raw')return '#ffffff';
 if(d.particleTone==='custom'||!d.particleTone)return mix(d,Math.round(t*32)/32);
 if(fixed[id])return fixed[id];
 // Three decorrelated channels, held fixed over the life of each particle.
 const v=part(u*93.137),w=part(u*527.793);
 switch(id){
  case 'crit':case 'enchanted_hit':case 'damage_indicator':{
   const light=.6+.3*u,enchanted=id==='enchanted_hit';
   // The provider runs one tick before the first draw. A stretched clip
   // traverses the same native lifetime instead of over-darkening the tail.
   const life=id==='damage_indicator'?20:Math.floor(6/(.6+.8*v));
   const tick=1+Math.round(t*(life-1));
   return rgb(light*(enchanted?.3:1),light*(enchanted?.8:1)*.96**tick,light*.9**tick);
  }
  case 'note':{
   const pitch=(d.particleNote??6)/24;
   const band=k=>Math.sin((pitch+k/3)*2*Math.PI)*.65+.35;
   return rgb(band(0),band(1),band(2));
  }
  case 'dripping_lava':case 'dripping_dripstone_lava':{
   const tick=Math.round(39*t);return rgb(1,16/(16+tick),4/(8+tick));
  }
  case 'totem_of_undying':return u<.25?rgb(.6+.2*v,.6+.3*w,.2*part(u*37)):rgb(.1+.2*v,.4+.3*w,.2*part(u*37));
  case 'glow':return u<.5?rgb(.6,1,.8):rgb(.08,.4,.4);
  case 'scrape':return u<.5?rgb(.29,.58,.51):rgb(.43,.77,.62);
  case 'end_rod':return C.mix('#ffffff','#f2dec9',1-.8**Math.max(0,Math.round((t-.5)*(60+12*u))));
  case 'portal':case 'reverse_portal':{const k=.4+.6*u;return rgb(.9*k,.3*k,k)}
  case 'witch':return rgb(.35+.5*u,0,.35+.5*u);
  case 'dragon_breath':return rgb((183+40*u)/255,0,(210+39*v)/255);
  case 'explosion':case 'explosion_emitter':case 'sweep_attack':return rgb(.4+.6*u);
  case 'poof':return rgb(.7+.3*u);
  case 'smoke':case 'large_smoke':return rgb(u*.3);
  case 'ash':return rgb(u*.5);
  case 'mycelium':return rgb(.2+.1*u);
  case 'cloud':return rgb(1-.3*u);
  case 'dust_plume':return rgb(186/255-u*.2,177/255-u*.2,194/255-u*.2);
  case 'dust':case 'dust_color_transition':{
   const shade=.6+.4*u;
   const c=id==='dust'?d.particleColor:mix(d,(1+t*(d.particleDuration-1))/(d.particleDuration+1));
   return tint(c,shade*(.8+.2*v),shade*(.8+.2*w),shade*(.8+.2*part(u*37)));
  }
  case 'trail':return tint(d.particleColor,.875+.25*u,.875+.25*v,.875+.25*w);
 }
 return C.particleParamColor(id)?d.particleColor:'#ffffff';
};
C.particleShadeAlpha=(id,d,m)=>{
 if(d.particleTone!=='vanilla')return 1;
 const t=m.age;
 if(id==='sneeze')return .4;
 if(id==='campfire_cosy_smoke')return .9;
 if(id==='campfire_signal_smoke')return .95;
 if(id==='dolphin')return 1-.7*m.noise;
 if(/^(end_rod|totem_of_undying|squid_ink|glow_squid_ink|firework)$/.test(id))return 1-Math.max(0,t-.5);
 return 1;
};
})();
