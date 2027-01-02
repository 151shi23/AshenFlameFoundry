/* Source-keyed staging recipes. Measures are in 1280 × 720 editor pixels.
   Camera, item placement and ink are saved into ordinary editable layers. */
(()=>{
'use strict';
const C=window.CoverStudio;
const shots=new Map();
function shot(id,actors,props={}){
 if(!C.refIndex[id]||shots.has(id))throw Error('模板编号异常 '+id);
 shots.set(id,{id,plate:id,light:'original',actors,...props});
}
function actor(skin,pose,x,y,size,yaw,right='',extra={}){
 const {armor,helmet,left,...rest}=extra;
 const item=v=>!v?'none':v.includes('/')?v:'item/'+v;
 return {skin,pose,x,y,size,yaw:C.turn(yaw),right:item(right),left:item(left),
  ...(armor?{armor:{...C.armorSet(armor),helmet:helmet??armor}}:{}),...rest};
}
const mark=(id,x,y,width,props={})=>({id,x,y,width,...props});
const txt=(text,x,y,width,color='#ffffff',angle=0)=>mark('power',x,y,width,{color,text,angle,border:7});
const tag=(text,x,y,width,props={})=>mark('player',x,y,width,{text,bg:46,shadow:true,...props});
const pad=(block,width=615,span=4,depth=3,extra={})=>mark('platform',0,0,width,{block,span,depth,bind:'hero',tilt:17,azimuth:23,...extra});
const fx=(id,opacity=70,extra={})=>({id,opacity,...extra});
const glow=(x,y,width,color,opacity=75)=>fx('glow-01',opacity,{x,y,width,color});

const tool=(scale,view=null,tint=null,shine=165,more={})=>({scale,view,...(tint?{tint,glint:true,ownTint:true,shine,halo:53,brightness:118}:{}),...more});
const gear={armor:'netherite',glint:true,glintAmount:99,glintWash:46,glintDetail:39,glintColor:'#7623ff',contrast:111,saturation:112};
const redTrim={...gear,trim:'rib',trimColor:'redstone'};
const blueTrim={...gear,trim:'flow',trimColor:'lapis'};
const red='flamefrags',violet='wemmbu',green='parrotx2',black='spokeishere',jade='jaden_man',white='flowtives';
const look=(skin,x,y,size,yaw,item,opts={})=>actor(skin,'horizon',x,y,size,yaw,item,{pitch:6,rim:31,perspective:54,...opts});
const star=(x,y,width,color,opacity=72)=>fx('glow-03',opacity,{x,y,width,color,behind:false});
const fog=(x,y,width,color,opacity=56)=>fx('air-02',opacity,{x,y,width,color,behind:false});
const life=(x,y,width,rows,cols,data={})=>mark('mythwall',x,y,width,{rows,cols,fill:rows*cols,angle:0,opacity:90,icon:'normal',behind:true,...data});
const far={shadow:0,rim:80,rimWidth:7,rimSoft:77,rimWrap:26,perspective:41};
const split=(id,plate,left,right,[l,r,line,width,angle,center=50,tint=82,sparks=43],props={})=>{
 shot(id,[{...left,lane:'left',name:'左侧选手'},{...right,lane:'right',name:'右侧选手'}],{
  plate,duel:{...C.defaultDuel(),left:l,right:r,line,width,angle,center,tint,sparks},light:'hero',
  background:{blur:7,brightness:65,saturation:117},
  lighting:{angle:-47,elevation:27,ambient:84,key:102,bloom:27,contrast:118,saturation:124,vignette:29},
  ...props
 });
};
// Additional split-screen studies live in the reference browser. Their
// editable layers are independent of the 50 primary template cards.
C.splitStudies=[
 ['DO017','冷焰与水晶','aVerKM-ZFy4',"I Fought ClownPierce's Minecraft Trainer (Rasplin)",'dda3aef3280e5a6f6821eaf4be0c1504b5cf4a03d51528679bbd8aa77cc201d2'],
 ['DO005','红蓝换边','osUmHcBZMqQ','I Challenged Rasplin in 1.19 PvP..','504ec3ebb8c6dee1b12014c4bb04e9a7d3f91b201c5110133ff3e2a7d67411bd']
].map(([id,name,videoId,title,hash])=>{
 const entry={id,name,creator:'Doly',videoId,title,group:'PVP 对决',plate:'P001',
  reason:'对齐斜分线、双侧像素名牌和人物近景。末地水晶、体积光与色调可分开调整。',
  url:'https://www.youtube.com/watch?v='+videoId,photo:'https://i.ytimg.com/vi/'+videoId+'/maxresdefault.jpg'};
 C.originalHashes[id]=hash;C.refIndex[id]=entry;return entry;
});
const shards=(cx,cy,dx,dy,angles)=>angles.map((ang,i)=>{
 const r=ang*Math.PI/180;
 return mark('floating-crystal',cx+dx*Math.cos(r),cy+dy*Math.sin(r),[134,154,133,148,137,143,136][i%7],
  {angle:ang+18>180?ang-342:ang+18,crystalYaw:25+i*32,crystalPitch:8-i*3,crystalPhase:13+i*18,exposure:192,opacity:71,behind:true});
});
const prism=(x,y,width=267)=>fx('glow-01',51,{x,y,width,color:'#ffaceb',behind:false});
const doly={...far,rim:53,rimTint:true,rimColor:'#85ddff',pitch:0,faceExposure:133,contrast:103,eyeLit:true,eyeRow:6,eyeGlow:157,eyeInk:'#77efff'};
const rasplin={...far,rim:67,rimTint:true,rimColor:'#fba4ff',pitch:0,exposure:107,contrast:100,faceExposure:111};
const splitLight={angle:-36,elevation:24,ambient:85,key:51,bloom:40,contrast:110,saturation:117,vignette:28};
const jewels=shards(986,345,309,323,[39,144,184,217,320,358]);
split('DO017','P001',
 actor('doly','guard',332,1036,827,31,'diamond_sword',{...doly,roll:3,exposure:91,
  angles:{ra:[-57,7,6],la:[-9,0,-2],body:[1,2,0],head:[0,-31,-2],rl:[0,9,-14],ll:[-4,-4,15]},
  main:tool(132,[-30,75,39],'#83dfff',142,{brightness:113,halo:126,tip:98,edgeLight:64,twist:14,profileWidth:55,z:1.2})}),
 actor('rasplin','guard',951,1027,827,346,'end_crystal',{...rasplin,uniform:true,uniformColor:'#222334',
  angles:{ra:[-79,3,-13],la:[-12,-4,18],head:[0,-3,3],body:[1,8,0],rl:[-33,-15,-7],ll:[8,1,6]},
  main:tool(76,[-7,25,-32],null,95,{crystal3d:true,crystalPhase:45,brightness:75,z:1.2})}),
 ['#a41107','#6d4c95','#060512',25,15,50,95,9],{
  labels:[tag('Doly',308,79,235,{slant:.057,bg:43}),tag('Rasplin',975,79,347,{slant:-.058,bg:44}),...jewels.map(d=>({...d,lane:'right'}))],
  lighting:splitLight,background:{blur:15,brightness:48,saturation:88},
  fx:[fx('glow-01',28,{x:307,y:307,width:363,color:'#7addff',behind:false}),glow(451,342,316,'#abf3ff',55),prism(813,432),
   ...jewels.map(p=>prism(p.x,p.y,305)),fx('air-02',46,{x:1113,y:607,width:964,color:'#eab9ff',behind:false}),
   fx('mc-soul_fire_flame',51,{x:477,y:254,width:510,angle:-58,distribution:'trail',amount:26,particleSize:128,seed:31}),
   fx('mc-spark_0',73,{x:445,y:318,width:357,angle:-55,amount:55,seed:9})]
 });
const rubies=shards(311,333,329,368,[47,141,175,211,326,354]);
split('DO005','P001',
 actor('rasplin','guard',335,1048,876,25,'end_crystal',{...rasplin,mirror:true,rimColor:'#ff696a',rim:83,exposure:103,saturation:95,
  angles:{head:[0,12,4],body:[-2,9,1],ra:[-61,10,6],la:[-33,13,21],rl:[-33,-15,-7],ll:[8,1,6]},
  main:tool(77,[-4,-26,31],null,95,{crystal3d:true,crystalPhase:41,brightness:69,z:1.2})}),
 actor('doly','guard',926,1107,906,339,'diamond_axe',{...doly,left:'shield',roll:-3,shield:'#399bad',shieldInk:'#c7faf2',shieldPattern:'rhombus',
  angles:{ra:[-79,12,6],la:[-44,-7,13],head:[4,16,0],body:[2,8,1],rl:[0,9,-14],ll:[-4,-4,15]},
  main:tool(75,[-15,70,79],'#53ddff',75,{halo:47,brightness:121,z:1}),off:{scale:94,view:[-5,52,-42],brightness:97,z:1.1}}),
 ['#9b0018','#0799c5','#090814',20,9,50,97,32],{
  labels:[tag('Rasplin',296,69,311,{slant:.094,bg:46}),tag('Doly',956,76,258,{slant:-.079,bg:48}),...rubies.map(d=>({...d,lane:'left'}))],
  lighting:{...splitLight,saturation:108,bloom:35},background:{blur:10,brightness:52,saturation:105},
  fx:[prism(422,455),...rubies.map(p=>prism(p.x,p.y)),glow(948,297,432,'#77e9ff',64),fx('dust-04',75,{x:1000,y:392,width:1090,color:'#beffff',behind:false})]
 });
// The two portraits in this category have independent hands and light.
split('F056','P001',
 actor(red,'guard',155,1015,837,46,'golden_sword',{...far,rim:44,roll:-7,pitch:-3,rimColor:'#ffbe45',rimTint:true,exposure:138,contrast:98,
  angles:{ra:[-66,2,-11],head:[5,-14,1],la:[-5,1,8],body:[1,-7,1]},
  main:tool(137,[-26,76,1],'#ffb328',86,{halo:95,brightness:128,profileWidth:59,tip:72,armWidth:127,twist:16,z:1.08})}),
 actor('clownpierce','guard',1141,1035,853,318,'iron_sword',{...far,rim:34,pitch:1,roll:7,mirror:true,shield:'#62191b',shieldInk:'#b53034',rimColor:'#ffc6c5',rimTint:true,shieldPattern:'plain',contrast:109,exposure:91,left:'shield',
  angles:{ra:[-74,7,-6],la:[-64,15,13],head:[4,-13,-1]},
  main:tool(124,[-36,74,0],'#ffab90',74,{halo:44,brightness:83,profileWidth:40,armWidth:112,tip:60,z:1.75}),off:{scale:84,view:[-8,21,30],brightness:83,y:1,z:0.85}}),
 ['#f46d0c','#b01f31','#fffdfc',20,12,50,62,47],{
 labels:[mark('player',264,73,432,{text:'FlameFrags',bg:51,shadow:false,slant:0.145}),
  mark('player',1030,91,410,{text:'ClownPierce',bg:54,shadow:false,slant:-0.18})],
 lighting:{angle:-40,elevation:27,ambient:93,key:68,bloom:12,contrast:106,saturation:112,vignette:22},
 fx:[fx('glow-01',56,{x:470,y:328,width:442,color:'#ff9b14',behind:false,angle:0}),
  fx('glow-01',55,{x:222,y:459,width:537,color:'#fc6913',behind:false,angle:0}),
  fx('air-02',58,{x:342,y:671,width:910,color:'#ffb319',behind:false,angle:0}),
  fx('air-02',65,{x:1044,y:582,width:688,color:'#ef2a3c',behind:false,angle:0}),
  fx('glow-01',53,{x:852,y:330,width:422,color:'#ffebd7',behind:true,angle:0})]
});
split('SH006','P001',
 actor('sharpnessyt','ready',302,1042,879,28,'golden_sword',{...far,rim:52,rimTint:true,rimColor:'#ff5222',pitch:0,exposure:103,saturation:121,
  angles:{ra:[-58,12,-10],head:[4,-21,0],la:[-5,0,5]},
  main:tool(126,[-40,80,-1],'#ffb006',71,{halo:85,brightness:85,profileWidth:67,tip:23,z:0.4})}),
 actor('swight','ready',997,1043,877,338,'diamond_sword',{...far,rim:58,mirror:true,rimTint:true,rimColor:'#6be9ff',pitch:4,exposure:103,
  angles:{ra:[-68,24,-5],head:[4,-20,0],la:[-18,4,9]},
  main:tool(88,[-17,71,2],'#710cd4',127,{halo:115,brightness:98,profileWidth:53,tip:74,z:1.2})}),
 ['#ad0913','#0294cb','#090510',24,-14,50,65,41],{
 labels:[mark('player',282,56,478,{text:'Sharpness',bg:46,shadow:true}),
  mark('player',1013,57,363,{text:'Swight',bg:46,shadow:true})],
 lighting:{angle:-47,elevation:27,ambient:83,key:77,bloom:11,contrast:109,saturation:109,vignette:29},
 fx:[fx('glow-01',61,{x:294,y:249,width:364,color:'#fff2c2',behind:false,angle:0}),
  fx('glow-01',46,{x:522,y:324,width:338,color:'#ff991a',behind:false,angle:0}),
  fx('glow-01',66,{x:826,y:470,width:352,color:'#05ffff',behind:false,angle:0}),
  fx('glow-01',31,{x:1057,y:476,width:355,color:'#3800d1',behind:false,angle:0}),
  fx('air-20',42,{x:960,y:556,width:688,color:'#03d2ff',behind:true,angle:16})]
});
split('SH030','P001',
 actor('conexion','ready',271,1041,884,18,'iron_sword',{...far,rim:85,rimTint:true,rimColor:'#ffb299',pitch:4,roll:1,exposure:77,contrast:117,faceExposure:170,lowerShade:93,
  angles:{ra:[-82,11,-14],head:[-2,-5,-4],la:[-41,8,-17]},
  main:tool(109,[-32,73,6],'#ff442d',206,{halo:146,brightness:173,profileWidth:51,tip:79,armWidth:109,y:0.29,z:0.48})}),
 actor('sponker','frost',964,990,845,348,'diamond_axe',{...far,rim:66,roll:0,shield:'#214149',shieldInk:'#1898a6',shieldPattern:'gem',rimTint:true,rimColor:'#53e7ff',pitch:2,exposure:106,contrast:106,lowerShade:34,faceExposure:130,left:'shield',
  angles:{head:[-2,-6,-4],la:[-44,1,14],ra:[-29,24,-13]},
  main:tool(89,[-56,-42,13],'#00bbff',103,{brightness:111}),off:{scale:128,view:[0,-9,-43],x:-0.73,y:1.16,brightness:92,shieldHeight:60,glint:false}}),
 ['#ce0e18','#0371ab','#050410',28,15,45,57,41],{
 labels:[mark('player',268,66,388,{text:'conexion',bg:46,shadow:true,angle:2}),
  mark('player',968,76,376,{text:'Sponker',bg:46,shadow:true,angle:-1})],
 lighting:{angle:-18,elevation:27,ambient:88,key:74,bloom:13,contrast:116,saturation:121,vignette:29,shadow:60},
 fx:[fx('glow-01',47,{x:407,y:351,width:348,color:'#ff213a',behind:false,angle:0}),
  fx('air-02',64,{x:309,y:638,width:990,color:'#9a0d28',behind:false,angle:0}),
  fx('glow-01',41,{x:986,y:232,width:379,color:'#b9fcff',behind:false,angle:0}),
  fx('glow-01',52,{x:222,y:171,width:308,color:'#fff281',behind:false,angle:0}),
  fx('glow-01',28,{x:427,y:315,width:330,color:'#ffbb3c',behind:false,angle:0}),
  fx('air-20',78,{x:1110,y:104,width:760,color:'#48caff',behind:true,angle:75}),
  fx('glow-01',38,{x:935,y:200,width:307,color:'#ebfaff',behind:false,angle:0}),
  fx('glow-01',55,{x:662,y:490,width:239,color:'#05ddff',behind:false,angle:0}),
  fx('mc-spark_0',74,{x:435,y:325,width:340,color:'#fffcc8',behind:false,angle:-24,distribution:'trail',seed:18,particleSize:71,amount:22}),
  fx('glow-01',17,{x:875,y:124,width:244,color:'#fff66a',behind:false,angle:0}),
  fx('glow-01',27,{x:993,y:474,width:367,color:'#fcda63',behind:false,angle:0}),
  fx('air-20',62,{x:958,y:80,width:759,color:'#7aeaff',behind:true,angle:107}),
  fx('glow-01',31,{x:321,y:203,width:343,color:'#ffe675',behind:false,angle:0}),
  fx('glow-01',32,{x:236,y:306,width:340,color:'#fa2349',behind:false,angle:0}),
  fx('glow-01',30,{x:973,y:518,width:290,color:'#fac65a',behind:false,angle:0}),
  fx('glow-01',40,{x:357,y:240,width:483,color:'#ff902c',behind:true,angle:0}),
  fx('air-02',66,{x:191,y:619,width:693,color:'#3a0412',behind:false,angle:0}),
  fx('glow-01',32,{x:289,y:318,width:398,color:'#ec4d27',behind:false,angle:0}),
  fx('glow-01',22,{x:350,y:347,width:282,color:'#ffb12d',behind:false,angle:0}),
  fx('glow-01',22,{x:1053,y:546,width:328,color:'#ffbd4f',behind:false,angle:0})]
});
split('T016','P001',
 actor(white,'guard',284,1027,877,15,'netherite_sword',{...far,pitch:-2,rim:33,exposure:114,contrast:105,left:'golden_apple',
  brim:.51,brimHeight:4.61,capHeight:4.1,
  angles:{body:[0,4,-1],head:[2,-15,0],ra:[-33,-7,-9],la:[-13,1,9]},
  main:tool(140,[-26,74,2],'#3a0094',66,{gradient:70,endTint:'#c637eb',halo:39,brightness:146,profileWidth:65,tip:103,edgeLight:67,facet:10,depth:81,armWidth:113,z:1.4}),
  off:{view:[-16,10,2],scale:91,brightness:135,glint:false,y:-1.1}}),
 actor('swight','ready',1013,962,841,341,'crossbow',{...far,pitch:2,exposure:101,left:'golden_sword',
  angles:{head:[1,7,6],la:[-66,13,12],ra:[-15,-10,-2]},
  main:{scale:77,view:[-53,81,-21]},off:tool(81,[-18,-74,-1],'#ff8321',57,{halo:9,brightness:53,profileWidth:65,tip:18,facet:17})}),
 ['#ae5906','#63258b','#080410',24,-14,49,53,22],{
 lighting:{angle:-47,elevation:27,ambient:88,key:79,bloom:13,fill:'#d2a2fe',cool:47,contrast:108,saturation:107,vignette:29},
 fx:[fx('glow-01',43,{x:478,y:390,width:464,color:'#bf25ff',behind:false}),
  fx('glow-01',42,{x:840,y:403,width:310,color:'#ffb376',behind:false}),
  fx('air-02',55,{x:961,y:175,width:909,color:'#e5cfff',behind:true}),
  fx('glow-01',49,{x:235,y:530,width:678,color:'#ff682f',behind:true}),
  fx('glow-26',90,{x:-11,y:-15,width:364,color:'#ff7c12',bind:'actor2',anchor:'leftTip',pair:'actor2',pairAnchor:'left',align:true}),
  fx('glow-25',37,{x:-18,y:6,width:271,color:'#ff9524',bind:'actor2',anchor:'leftTip',pair:'actor2',pairAnchor:'left',align:true}),
  fx('glow-26',64,{x:0,y:17,width:210,bind:'hero',anchor:'left'}),
  fx('glow-25',87,{x:76,y:-29,width:671,color:'#a008ff',bind:'hero',anchor:'right',pair:'hero',pairAnchor:'rightTip',align:true}),
  fx('glow-25',32,{x:95,y:-36,width:518,color:'#b740ff',bind:'hero',anchor:'right',pair:'hero',pairAnchor:'rightTip',align:true})]
});
// Both the backlight and the foreground bloom follow the point midway
// between the two projected item tips. Adjusting a pose never bakes an FX.
const meeting=(opacity,width,color,behind,x=0,y=0)=>fx('glow-01',opacity,{
 bind:'hero',anchor:'rightTip',pair:'actor2',pairAnchor:'rightTip',x,y,width,color,behind
});
shot('P001',[
 actor(green,'guard',212,1209,1115,72,'netherite_sword',{...far,rim:17,rimWidth:1,perspective:47,pitch:-15,roll:0,trim:'silence',trimColor:'diamond',glint:true,glintColor:'#8711fe',glintAmount:56,glintDetail:98,glintWash:29,trimLight:50,exposure:91,contrast:112,saturation:114,armor:'netherite',
  angles:{body:[-1,-5,1],head:[5,-7,-3],ra:[-57.6,2.1,-5.9],la:[28,1,1],rl:[9,0,-2],ll:[-21,0,2]},
  main:tool(84,[-51,76,4],'#602282',54,{gradient:46,endTint:'#ff5744',halo:0,profileWidth:110,tip:92,facet:-6,depth:95,armWidth:102,twist:-9.3,x:.16,y:-.15,z:.7})}),
 actor('clownpierce','guard',1075,1201,1091,282,'netherite_sword',{...far,rim:17,rimWidth:1,perspective:47,pitch:-16.4,roll:0,trim:'silence',trimColor:'redstone',glint:true,glintColor:'#7915fa',glintAmount:56,glintDetail:67,glintWash:29,trimLight:74,exposure:82,contrast:112,saturation:114,mirror:true,armor:'netherite',
  angles:{body:[-1,-5,1],head:[4,-10,-1],ra:[-55.1,-3.8,-6.4],la:[-8,0,2],rl:[9,0,-2],ll:[-21,0,2]},
  main:tool(78,[-55,76,3],'#602282',54,{gradient:46,endTint:'#ff5744',halo:0,profileWidth:110,tip:61,facet:-6,depth:95,armWidth:112,twist:-3.4,x:.22,y:-.82,z:.94})})
],{
 background:{zoom:110,dy:21,saturation:78,brightness:96},
 army:{show:true,shape:'clash',x:640,y:567,top:571,bottom:671,shift:0,tilt:0,bank:126,lean:0,size:197,columns:14,rows:54,spread:88,gap:75,farScale:100,fade:8,variation:3,direction:0,facing:'fixed',pitch:5,perspective:12,pose:'run',mirror:false,angles:{body:[14,1,1],head:[-15,-5,-2],ra:[-64,4,1],la:[35,0,5],ll:[-47,0,2],rl:[47,0,-1]},armor:'diamond',secondArmor:'netherite',glint:true,glintAmount:83,cast:2,exposure:86,saturation:116,visor:73,lowerShade:35,item:'item/netherite_sword',left:'none',skins:['steve']},
 lighting:{angle:113,elevation:40,ambient:64,key:103,contrast:108,saturation:101,bloom:0,vignette:24,source:'point',lightX:640,lightY:154,lightZ:22,falloff:2,fill:'#dccdff',skyReflection:0,self:25,cool:43,bounce:18,tint:'#f6c7ec'},
 fx:[meeting(94,227,'#ff6a2b',true,0,-3),meeting(100,187,'#fff7ae',true),
  meeting(54,157,'#ff3a08',false,2,4),meeting(42,102,'#ffedc9',false,1,1),
  fx('glow-01',65,{x:1257,y:683,width:430,color:'#e93d11',behind:false}),
  meeting(41,161,'#f7db88',false,0,-10)]
});
shot('T005',[
 actor(white,'run',1127,1046,1015,220,'',{pitch:9,roll:-1.6,perspective:91,exposure:102,contrast:102,rim:43,lensShift:2.2,saturation:116,lowerShade:9,brim:.57,brimHeight:4.64,capHeight:4.2,hatColor:'#ffffff',headScale:99,uniform:false,uniformColor:'#fcfcff',left:'diamond_sword',
  angles:{body:[23,5,-5.7],head:[-21,10,-.7],la:[-17,-4,72],ra:[43,-9,2],rl:[-35,0,5],ll:[58,0,2]},
  offsets:{la:[2.6,-2.65,-3.7],ra:[0,1,1]},
  main:{armWidth:86},off:tool(76,[-41,-64,6],'#1437ff',142,{gradient:31,endTint:'#a501ff',halo:38,brightness:166,profileWidth:111,twist:-23,armWidth:148,tip:120,y:-1,x:1.21,z:1.37,depth:120,edgeLight:95,facet:18})}),
 actor('theobaldthebird','guard',465,624,552,31,'diamond_sword',{pitch:3.4,roll:6,perspective:78,shieldPattern:'vanilla',exposure:106,contrast:103,shadow:25,left:'shield',
  angles:{body:[6,-10,1],head:[-5,-7,1],ra:[-18,-28,-55],la:[-30,-22,16],rl:[30,0,-5],ll:[-33,0,1]},
  main:tool(95,[-76,-70,5],'#3911f7',143,{gradient:19,endTint:'#d831ff',halo:36,brightness:148,profileWidth:93,tip:102,twist:15,x:.38,y:-.06,z:.75,depth:121,edgeLight:33,facet:12}),off:{scale:130,view:[-2.3,-6.3,11.4],x:.95,y:-.62,brightness:118}})
],{
 lighting:{ambient:74,key:83,saturation:110,contrast:102,bloom:4,angle:-40,elevation:53,fill:'#ece9ff',self:30,shadow:76},
 fx:[fx('glow-01',57,{x:65,y:117,width:302,color:'#dc94ff',behind:true}),
  fx('glow-01',44,{x:-12,y:-3,bind:'actor2',anchor:'right',width:263,color:'#8700ff',behind:false}),
  fx('glow-01',25,{x:418,y:440,width:418,color:'#d801fb',behind:true,angle:0}),
  fx('glow-01',46,{x:-55,y:-40,bind:'hero',anchor:'left',width:290,color:'#ff27bd',behind:false}),
  fx('glow-01',27,{x:247,y:461,width:363,color:'#b3d1ff',behind:false,angle:0}),
  fx('air-20',15,{x:210,y:520,width:680,color:'#c320ff',behind:true,angle:14}),
  fx('air-20',25,{x:173,y:471,width:490,color:'#df16ff',behind:true,angle:-16}),
  fx('air-04',25,{x:171,y:444,width:419,color:'#ff6bd5',behind:true,angle:-6}),
  fx('glow-01',36,{x:0,y:0,bind:'actor2',anchor:'rightTip',width:153,color:'#ea69ff',behind:false}),
  fx('air-20',27,{x:120,y:466,width:460,color:'#d032ff',behind:true,angle:31}),
  fx('glow-01',35,{x:-42,y:-29,bind:'hero',anchor:'left',width:300,color:'#fe498e',behind:false}),
  fx('glow-01',25,{x:21,y:7,bind:'hero',anchor:'leftTip',width:235,color:'#e43bff',behind:false}),
  fx('glow-27',94,{bind:'hero',anchor:'left',pair:'hero',pairAnchor:'leftTip',align:true,width:630,x:-14,y:6,color:'#54eeff'}),
  fx('glow-25',30,{bind:'hero',anchor:'left',pair:'hero',pairAnchor:'leftTip',align:true,width:569,x:-60,y:5,color:'#b213fe'}),
  fx('glow-27',74,{bind:'actor2',anchor:'right',pair:'actor2',pairAnchor:'rightTip',align:true,width:375,x:0,y:0,color:'#b888ff'})]
});
shot('T028',[
 actor(white,'run',266,713,633,124,'diamond_sword',{pitch:-3,perspective:53,exposure:95,contrast:104,cape:'number',capeLift:29,capeSwing:-1,saturation:89,shadow:33,left:'golden_apple',armor:'diamond',
  angles:{ra:[-74,9,-23],rl:[-41,0,-6],ll:[39,2,4],head:[-6,-4,11],body:[10,4,-2],la:[8,-6,5]},
  main:{scale:111,view:[-63,46,3],depth:120,brightness:105,z:1.2,y:-0.4},off:{scale:92,view:[-13,46,23],y:-2.55,z:1.4}}),
 actor('airokun-classic','leap',986,536,464,325,'diamond_sword',{pitch:-5,shadow:0,exposure:101,visor:44,lowerShade:14,faceExposure:105,rim:65,left:'golden_apple',armor:'diamond',
  angles:{ra:[-61,-7,-74],la:[14,-6,5],head:[6,0,4],body:[6,4,-8],rl:[-46,1,4],ll:[15,-3,0]},
  main:{scale:86,view:[-46,-37,-8],depth:120,z:1.28,x:-1,y:-0.3},off:{scale:109,view:[-25,-12,23]}})
],{
 light:'hero',
 lighting:{angle:44,key:83,ambient:80,saturation:100,contrast:107,bloom:12,fill:'#bde7ff',cool:67,shadow:55},
 fx:[fx('glow-03',87,{x:1229,y:53,width:439,color:'#ffffff',behind:false})]
});
shot('T034',[
 actor(white,'run',227,670,631,110,'netherite_sword',{pitch:-15,exposure:95,uniform:true,uniformColor:'#f9f4fd',brim:0.32,brimHeight:4.46,roll:0,rim:48,rimTint:true,rimColor:'#ffe6fa',shadow:20,faceExposure:124,left:'end_crystal',
  angles:{ra:[-66,1,-3],la:[52,3,7],head:[1,28,-3],body:[9,-2,0],rl:[-36,3,0],ll:[39,1,2]},
  main:tool(90,[-51,77,3],'#bf00ff',114,{tip:24,profileWidth:96}),off:tool(84,[-66,-53,5],'#dd14ff',121,{brightness:110,x:1.72,z:1.81,y:-1.26})}),
 actor('marlowww','run',1110,438,372,301,'netherite_sword',{pitch:-6,shadow:66,exposure:97,roll:-6,shadowDrop:170,shadowShift:-61,left:'golden_apple',
  angles:{head:[0,26,-7],ra:[-83,6,-8],la:[22,-16,24],rl:[-51,4,0],ll:[44,2,3],body:[9,0,1]},
  main:tool(92,[-71,-54,29],'#d012ff',164,{tip:49}),off:{scale:82,view:[-42,32,3],brightness:154}})
],{
 labels:[mark('platform',745,423,268,{block:'obsidian',span:1,depth:1,bind:'',tilt:3,azimuth:18,brightness:108}),
  mark('floating-crystal',747,229,282,{angle:-4,crystalPhase:14,crystalYaw:41,crystalPitch:-10,exposure:99})],
 lighting:{ambient:75,key:53,shadowMode:'cast',contrast:104,bloom:5,angle:-30,shadow:62,self:9,tint:'#ffebfd',shadowDepth:24,shadowLength:50,shadowSoft:1.2,shadowColor:'#061907',elevation:40,saturation:108},
 fx:[fx('glow-01',35,{x:743,y:236,width:487,color:'#e715e6',behind:false,angle:0}),
  fx('glow-01',35,{x:424,y:416,width:484,color:'#e634f6',behind:false,angle:0}),
  fx('glow-01',36,{x:1033,y:319,width:294,color:'#5ad6ff',behind:false,angle:0}),
  fx('glow-01',58,{x:875,y:151,width:254,color:'#fe69ff',behind:false,angle:0}),
  fx('glow-01',22,{x:1200,y:258,width:238,color:'#04beff',behind:false,angle:0}),
  fx('glow-01',50,{x:39,y:246,width:385,color:'#d6deff',behind:false,angle:0}),
  fx('glow-01',37,{x:765,y:239,width:218,color:'#f915fb',behind:true,angle:0})]
});
shot('T031',[
 actor('airokun-classic','horizon',277,711,567,143,'netherite_sword',{pitch:21,rim:21,perspective:83,exposure:118,lowerShade:18,saturation:79,contrast:103,headScale:131,lensShift:8,uniform:true,uniformColor:'#181417',glintAmount:63,shadow:100,
  angles:{head:[-6,14,3],ra:[-23,1,-11],la:[-4,0,3],body:[4,-4,-4],rl:[1,0,2],ll:[-1,0,-2]},
  main:tool(96,[-63,56,-3],'#ab13ea',144,{halo:25,brightness:86,facet:-11,depth:122,edgeLight:39,profileWidth:84,tip:27,y:-1.23,armWidth:153,twist:5,x:0.06}),off:{armWidth:131}}),
 actor(white,'horizon',987,709,565,218,'',{pitch:21,rim:31,perspective:86,exposure:106,contrast:91,lowerShade:9,headScale:134,lensShift:-8,brim:0.24,brimHeight:4.38,uniform:true,uniformColor:'#f2f0fb',left:'netherite_sword',
  angles:{head:[-5,-14,-2],la:[-24,-2,12],ra:[-4,0,-3],body:[4,4,5],rl:[0,0,2],ll:[-1,0,-2]},
  main:{armWidth:135},off:tool(96,[-62,-56,-3],'#ab13ea',144,{halo:28,brightness:88,facet:-8,depth:123,edgeLight:43,profileWidth:87,tip:22,y:-1.14,armWidth:151,twist:-3,x:-0.09})})
],{
 army:{shape:'ranks',x:640,y:-482,top:43,bottom:375,size:89,rows:18,columns:75,gap:0,pitch:31,spread:93,lowerShade:31,skins:['steve','alex'],visor:35,fade:18,cast:23,exposure:61,saturation:91,perspective:11},
 lighting:{ambient:90,key:54,vignette:11,contrast:106,shadowMode:'round',shadow:49,angle:34,saturation:101,bloom:6,skyReflection:17,contact:20,fill:'#e5dafa',tint:'#f6fafb',upperFade:89,lowerFade:88,shadowLength:93,shadowDepth:99,shadowSoft:1,shadowColor:'#08050c',self:16}
});
shot('MP011',[
 actor('manepear','walk',205,1088,999,67,'diamond_spear',{...far,trim:'rib',trimColor:'copper',pitch:-8,contrast:101,exposure:88,saturation:88,glint:true,glintColor:'#ffd9ad',glintAmount:52,glintWash:18,trimLight:10,armor:'diamond',
  angles:{ra:[-44,1,-6],head:[8,-3,2],la:[19,0,2],body:[1,-4,2]},
  main:tool(99,[-44,74,-5],'#6929f8',174,{halo:19,brightness:124,z:0.79,tip:32,depth:133,profileWidth:98,twist:2})}),
 actor('manepear','walk',1107,1075,969,295,'netherite_spear',{...far,glint:true,glintAmount:49,glintWash:38,glintDetail:39,glintColor:'#7623ff',contrast:100,saturation:94,mirror:true,trim:'rib',trimColor:'gold',pitch:-10,exposure:86,trimLight:18,armor:'netherite',
  angles:{ra:[-44,-5,-6],head:[6,-9,3],la:[19,0,2]},
  main:tool(107,[-46,74,-5],'#8435dc',113,{halo:26,brightness:65,z:0.49,tip:11,depth:142,profileWidth:78,twist:-7})})
],{
 light:'hero',
 lighting:{ambient:91,key:55,contrast:105,saturation:116,bloom:5,angle:10,fill:'#ede5ff'},
 fx:[fx('glow-01',57,{x:627,y:226,width:187,color:'#ff8cf9',behind:false,angle:0}),
  fx('glow-01',70,{x:674,y:142,width:231,color:'#a9ffff',behind:true,angle:0})]
});

// Arrays of people. A bank lifts the two outer flanks on a sloped stand.
const valley=(bottom,bank,extra={})=>({
 shape:'terrace',x:640,y:246,top:539,bottom,bank,columns:58,rows:7,size:143,spread:105,pitch:5,gap:95,cast:7,scatter:39,farScale:73,
 lowerShade:14,skins:['steve','alex'],fade:10,perspective:23,variation:4,visor:19,pose:'run',item:'item/diamond_sword',
 angles:{body:[5,-1,0],head:[-1,2,0],ra:[-48,11,-7],la:[33,2,3],rl:[24,0,-4],ll:[-28,1,3]},
 facing:'point',targetX:640,targetY:836,...extra
});
const battleLight={angle:38,elevation:31,ambient:81,key:87,shadowMode:'contact',shadow:64,shadowLength:28,bloom:17,contrast:115,saturation:121,vignette:20};
shot('F014',[
 actor(red,'proud',638,679,548,352,'',{glint:true,glintAmount:68,glintWash:18,glintDetail:39,glintColor:'#7623ff',contrast:115,saturation:112,trim:'rib',trimColor:'redstone',rim:41,pitch:-9,lensShift:4,exposure:106,perspective:68,armor:'netherite',
  angles:{head:[6,4,0],body:[0,-8,0],ra:[-7,2,-6],la:[-4,0,5]}}),
 actor('manepear','ready',426,669,489,327,'netherite_sword',{glint:true,glintAmount:69,glintWash:46,glintDetail:39,glintColor:'#7623ff',contrast:111,saturation:112,pitch:-8,trim:'rib',trimColor:'gold',exposure:100,perspective:46,armor:'netherite',
  angles:{head:[2,-4,0],ra:[-40,16,-9]},
  main:tool(79,[-38,61,-8],'#7707c5',98,{brightness:138,facet:17,depth:117,tip:47})}),
 actor('clownpierce','ready',846,674,489,39,'',{glint:true,glintAmount:62,glintWash:46,glintDetail:39,glintColor:'#7623ff',contrast:111,saturation:112,pitch:-7,exposure:104,perspective:47,left:'netherite_sword',armor:'netherite',
  angles:{head:[-2,-2,-2],la:[-31,2,1]},
  off:tool(85,[-34,76,6],'#b14bff',109,{brightness:138,facet:18,depth:119,tip:37})})
],{
 army:valley(675,169),
 lighting:{angle:32,elevation:37,ambient:71,key:74,shadowMode:'round',shadow:84,shadowLength:28,bloom:6,contrast:107,saturation:111,vignette:20,tint:'#ffe5e1',fill:'#e1c6f0',cool:52},
 fx:[fx('air-02',27,{x:666,y:637,width:1553,color:'#ffe6a1',behind:false,angle:0}),
  fx('glow-01',21,{x:491,y:166,width:336,color:'#ffba55',behind:false,angle:0})]
});
shot('F017',[
 actor(red,'frost',627,680,538,353,'netherite_sword',{glint:true,glintAmount:85,glintWash:53,glintDetail:58,glintColor:'#6111d4',contrast:116,saturation:123,trimLight:33,lowerShade:18,trim:'rib',trimColor:'redstone',pitch:-7.8,shield:'#330750',shieldInk:'#ff9149',shieldPattern:'crescent',roll:-.35,rim:31,perspective:76,exposure:96,left:'shield',armor:'netherite',
  angles:{head:[2,-7,-2],ra:[-9,-7,-4.7],la:[-31,0,4.9],body:[0,0,0],rl:[0,0,-1],ll:[1,2,2]},
  main:tool(71,[-36.6,-54,9],'#7e0bcb',131,{brightness:121,z:1.5,tip:35,gradient:29,endTint:'#ad2ddd',facet:11,halo:25}),
  off:tool(124,[-50,23,-31],'#f23583',17,{x:-.5,y:.17,brightness:92,z:-.95,shieldHeight:75})})
],{
 light:'ice',
 army:valley(674,169,{pitch:3,perspective:31,top:551,columns:64,rows:7,size:157,exposure:87,visor:29,spread:101,variation:7,farScale:63,scatter:55,cast:6,lowerShade:28,fade:17,gap:87}),
 lighting:{angle:-34,elevation:37,ambient:72,key:94,shadowMode:'round',shadow:60,shadowLength:17,skyReflection:24,self:52,bloom:9,contrast:107,saturation:117,vignette:20,tint:'#c2e7ff',fill:'#e1cef6',cool:52},
 fx:[fx('air-02',39,{x:641,y:657,width:1497,color:'#b4ebff',behind:false,angle:0}),
  fx('dust-12',79,{}),
  fx('glow-01',39,{x:375,y:129,width:678,color:'#bdeeff',behind:true,angle:0}),
  fx('glow-01',58,{x:891,y:396,width:201,color:'#ff8821',behind:false,angle:0}),
  fx('glow-01',35,{x:703,y:142,width:245,color:'#f766ff',behind:false,angle:0}),
  fx('glow-01',27,{x:282,y:729,width:928,color:'#d5faff',behind:false,angle:0})]
});
// Invisible Mafia. Elytra replace the chest plate. Only the three leading
// guards need individual shield angles, the ranks stay a single editable group.
const hiddenKit={...gear,armorOnly:true,visor:12,glintColor:'#8338fc',glintDetail:31,glintWash:55,
 contrast:105,saturation:102,perspective:18,rim:0};
const aerial=[
 [567,145,63.51,11,-44,-114],[740,114,91.35,5,-48,-111],[686,184,66.12,10,-44,-114],
 [805,181,46.98,7,-47,-112],[924,164,68.73,16,-40,-116],[1043,79,79.17,19,-38,-117],
 [1158,140,114.84,13,-42,-115],[1279,53,68.73,11,-44,-114]
].map(([x,y,size,roll,pitch,spin],i)=>actor('efe','glide',x,y,size,345,'netherite_sword',{
 ...hiddenKit,name:'飞行队员 '+(i+1),elytra:true,wingSpread:100,equipment:{chest:'none'},
 glintAmount:52,exposure:140,pitch:-2,roll,shadow:0,
 angles:{body:[32,0,0],head:[-28,15,0],ra:[-25,4,-10],la:[6,2,7],rl:[55,3,1],ll:[54,0,1]},
 offsets:{ra:[0,1,0],rl:[0,3.6,0],ll:[0,3.6,0]},
 main:tool(78,null,'#7912ff',238,{pitch,yaw:32,roll:spin,brightness:80,halo:0})
}));
const frontGuard=[[735,684,228,344,1],[901,693,277,333,0],[1144,687,255,333,-2]].map(
 ([x,y,size,yaw,roll],i)=>actor('efe','run',x,y,size,yaw,'netherite_sword',{
 ...hiddenKit,name:'前排队员 '+(i+1),left:'shield',pitch:-3,roll,shadow:96,
 glintAmount:69,exposure:111,shieldPattern:'vanilla',
 angles:{body:[3,0,0],head:[-1,4,0],ra:[-49,1,-21],la:[-41,1,3],rl:[-43,0,0],ll:[35,0,-4]},
 offsets:{rl:[0,-.8,0]},
 main:tool(93,null,'#9e22ff',189,{pitch:-38,yaw:24,roll:128,brightness:141,halo:0}),
 off:tool(119,null,'#9104ee',146,{pitch:-84+i,yaw:-22,roll:i?-74:-81,x:i?4.46:4.61,y:-4.96,z:2.8,
  profileWidth:109,shieldHeight:69,brightness:98,halo:0})
}));
shot('F027',[
 actor(red,'horizon',257,1038,973.35,137.8,'diamond_sword',{pitch:-.78,roll:-1.08,rim:10,rimColor:'#fff5ef',
  headScale:98.58,perspective:40.27,lensShift:-.27,exposure:169,faceExposure:137,contrast:97,saturation:140,
  angles:{ra:[-17.37,-5.98,-8.13],head:[-3.85,-2.8,-4.42],body:[-.68,4.17,-.78],la:[9.83,13.08,5.16],rl:[0,0,0],ll:[0,0,0]},
  offsets:{head:[-.12,-.2,.03],ra:[.37,.45,-.12],la:[-.28,0,0]},
  main:tool(57.04,null,'#1e13fc',240,{pitch:83.28,yaw:-87.51,roll:-101.78,x:.78,y:-.3,z:-.59,halo:6,depth:159,profileWidth:109,tip:21,twist:4,brightness:123})}),
 ...aerial,...frontGuard
],{
 army:{shape:'ranks',x:1048,y:-482,top:410,bottom:565,size:211,tilt:-8,rows:4,columns:10,bank:2,spread:101,
  pitch:-6,gap:0,rankScatter:22,lowerShade:14,skins:['efe'],fade:5,farScale:110,perspective:20,
  armor:'netherite',armorOnly:true,glint:true,glintAmount:61,pose:'run',left:'none',item:'item/netherite_sword',
  carry:'up',direction:343,variation:9,visor:14,exposure:113,saturation:93,cast:7,shieldGlint:true,shieldHorizontal:true,
  angles:{body:[7,0,0],head:[7,-3,0],ra:[-86,4,-5],la:[-66,10,12],rl:[-42,2,-5],ll:[38,0,2]}},
 lighting:{angle:-35,elevation:31,ambient:89,key:55,shadowMode:'round',shadowColor:'#242814',shadow:91,shadowSoft:0,shadowDepth:19,shadowLength:112,bloom:3,contrast:97,saturation:101,vignette:0}
});
shot('S003',[
 actor(black,'horizon',256,662,466,127,'totem_of_undying',{pitch:16,rim:31,perspective:54,roll:12,exposure:112,
  angles:{body:[13,-4,2],head:[-10,-1,0],ra:[-26,8,-4]},
  main:tool(117,[-37,21,-28],'#ff33ad',95,{brightness:127,tip:17})}),
 actor('clownpierce','horizon',980,658,472,235,'',{pitch:16,rim:31,perspective:54,roll:-13,exposure:92,left:'diamond_sword',
  angles:{body:[10,0,-6],head:[-13,2,4],la:[-30,1,2]},
  off:tool(82,[-51,-71,1],'#02cdff',99,{halo:41})})
],{
 army:{shape:'ranks',x:640,y:-92,top:192,bottom:825,size:91,rows:51,columns:136,bank:0,spread:92,pitch:21,gap:96,lowerShade:58,skins:['steve'],fade:11,perspective:65,shift:0,secondArmor:'netherite',glint:true,glintAmount:56,cast:0,visor:62,variation:0},
 labels:[mark('platform',0,0,726,{block:'end_stone_bricks',span:3,depth:3,standU:0.72,standV:0.67,tilt:24,azimuth:3,bind:'hero',brightness:108,convergence:30}),
  mark('platform',0,0,726,{block:'nether_bricks',span:5,depth:4,standU:0.25,standV:0.67,tilt:24,azimuth:4,bind:'actor2',brightness:109,convergence:30})],
 lighting:{angle:-61,elevation:31,ambient:55,key:73,shadowMode:'round',shadow:83,shadowLength:28,bloom:8,contrast:106,saturation:99,vignette:20},
 fx:[fx('glow-01',60,{x:779,y:443,width:149,color:'#1cedff',behind:false,angle:0}),
  fx('glow-01',27,{x:615,y:27,width:939,color:'#e033b6',behind:true,angle:0})]
});
shot('S012',[
 actor(black,'lift',626,691,562,13,'torch',{pitch:-5,perspective:42,rimColor:'#ffad26',rimTint:true,rim:49,exposure:109,
  angles:{head:[3,-4,-1],ra:[-78,-12,-23],la:[1,1,4],body:[-1,-7,-1]},
  main:{scale:83,view:[-2,3,-2],brightness:125,z:0.24}}),
 actor('steve','calm',116,835,350,12,'',{pitch:-9,name:'前排观众 1',shadow:0,exposure:109,
  angles:{head:[-5,12,-6]}}),
 actor('steve','calm',334,844,350,12,'',{pitch:-9,name:'前排观众 2',shadow:0,exposure:109,
  angles:{head:[-5,12,4]}}),
 actor('steve','calm',925,836,350,348,'',{pitch:-9,name:'前排观众 3',shadow:0,exposure:109,
  angles:{head:[-5,-12,-6]}}),
 actor('steve','calm',1169,844,350,348,'',{pitch:-9,name:'前排观众 4',shadow:0,exposure:109,
  angles:{head:[-5,-12,4]}})
],{
 army:{shape:'terrace',x:640,y:213,top:468,bottom:689,size:143,rows:11,columns:52,bank:158,spread:88,pitch:-6,gap:79,lowerShade:9,skins:['steve'],fade:0,perspective:60,armor:'none',skin:'steve',cast:0,visor:26,variation:4,pose:'calm',angles:{head:[-1,0,0]},facing:'fixed',targetX:640,targetY:752},
 lighting:{angle:-48,elevation:8,ambient:84,key:65,shadowMode:'round',shadow:64,shadowLength:28,bloom:8,contrast:105,saturation:95,vignette:24,tint:'#ffe0bf',fill:'#fff7ec',cool:47},
 fx:[fx('glow-01',68,{x:506,y:202,width:240,color:'#ffad00',behind:false,angle:0}),
  fx('glow-03',85,{x:506,y:181,width:83,color:'#fff8b9',behind:false,angle:0}),
  fx('air-02',63,{x:664,y:658,width:1565,color:'#ffdbb9',behind:false,angle:0}),
  fx('glow-01',22,{x:706,y:587,width:1277,color:'#ffce6a',behind:false,angle:0})]
});
shot('J007',[
 actor(jade,'cover-W025-1',660,683,566,349,'mace',{glint:true,glintAmount:89,glintWash:36,glintDetail:39,glintColor:'#7623ff',contrast:116,saturation:112,trim:'flow',trimColor:'lapis',pitch:-7,roll:1,perspective:56,rim:42,rimColor:'#fff3a5',rimTint:true,exposure:94,left:'trident',armor:'netherite',
  angles:{body:[-2,-5,0],head:[0,5,4],ra:[-46,1,-4],la:[-42,-8,3],rl:[0,0,0],ll:[1,0,0]},
  main:tool(91,[-33,-62,8],'#7813ef',118,{brightness:101,tip:18}),off:tool(99,[-40,180,-24],'#5590ff',90,{brightness:100,y:-1.09,z:-0.32,x:0.4})})
],{
 army:valley(679,172,{lowerShade:31,trim:'rib',trimColor:'lapis'}),
 lighting:{angle:32,elevation:37,ambient:74,key:75,shadowMode:'round',shadow:84,shadowLength:28,bloom:6,contrast:107,saturation:111,vignette:20,tint:'#ffffef',fill:'#fff0c4',cool:52},
 fx:[fx('air-02',31,{x:681,y:650,width:1554,color:'#fff7de',behind:false,angle:0})]
});
shot('T046',[
 actor(white,'calm',636,696,489,7,'trident',{pitch:-1,rim:60,exposure:108,headScale:107,brim:0.46,brimHeight:4.45,uniform:true,uniformColor:'#ebe7ed',lowerShade:18,outline:1.5,stroke:'#292435',strokeOpacity:63,
  angles:{ra:[-10,3,-5],head:[-1,-4,0]},
  main:tool(74,[-61,22,-19],'#43ffff',48,{halo:106,brightness:147,z:1.32,crest:171,tip:81})}),
 actor('fruitberries','calm',374,678,445,3,'netherite_axe',{pitch:-2,rim:54,saturation:94,exposure:111,glintAmount:130,contrast:111,uniform:true,uniformColor:'#39bd23',outer:false,lowerShade:27,outline:1.5,stroke:'#19152b',strokeOpacity:66,
  angles:{ra:[-11,2,-4],head:[0,1,0]},
  main:tool(112,[-53,-42,1],'#608331',63,{halo:73,brightness:73,facet:12,depth:162,edgeLight:69,z:0.3})}),
 actor('feinberg','calm',895,671,453,358,'netherite_sword',{pitch:0,rim:59,glintAmount:86,headScale:103,exposure:110,lowerShade:7,
  angles:{ra:[-11,0,-1]},
  main:tool(94,[-73,-19,-9],'#f800ea',225,{halo:61,brightness:137,tip:47,facet:-16,edgeLight:96,profileWidth:72,y:-1,depth:162})})
],{
 army:{shape:'ranks',x:640,y:108,top:297,bottom:506,size:120,rows:7,columns:54,bank:0,spread:86,pitch:2,gap:0,lowerShade:12,skins:['steve'],fade:36,perspective:17,cast:5,visor:34,exposure:89,saturation:91},
 labels:[mark('mob-happy-ghast',252,184,146,{behind:true,behindCrowd:true,mobPitch:4,mobYaw:4,riders:2,riderScale:69,exposure:105,opacity:88,depthBlur:0.95,softShadow:84}),
  mark('mob-happy-ghast',495,232,120,{behind:true,behindCrowd:true,mobPitch:4,mobYaw:4,riders:2,riderScale:69,exposure:105,opacity:88,depthBlur:0.95,softShadow:84}),
  mark('mob-happy-ghast',678,172,135,{behind:true,behindCrowd:true,mobPitch:4,mobYaw:357,riders:2,riderScale:69,exposure:105,opacity:88,depthBlur:0.95,softShadow:84}),
  mark('mob-happy-ghast',1038,175,164,{behind:true,behindCrowd:true,mobPitch:4,mobYaw:353,riders:2,riderScale:69,exposure:105,opacity:88,depthBlur:0.95,softShadow:84}),
  mark('mob-phantom',42,231,113,{behind:true,mobPitch:-11,mobYaw:5,mobPose:'stride',phase:52,eyeLight:160,angle:0,exposure:117,opacity:100,depthBlur:0.48,softShadow:82}),
  mark('mob-phantom',556,189,136,{behind:true,mobPitch:-13,mobYaw:8,mobPose:'stride',phase:59,eyeLight:160,angle:-4,exposure:117,opacity:100,depthBlur:0.48,softShadow:82}),
  mark('mob-phantom',742,234,205,{behind:true,mobPitch:-12,mobYaw:357,mobPose:'stride',phase:6,eyeLight:160,angle:-2,exposure:117,opacity:100,depthBlur:0.48,softShadow:82}),
  mark('mob-phantom',231,226,411,{behind:true,mobPitch:-14,mobYaw:355,mobPose:'stride',phase:59,eyeLight:160,angle:-3,exposure:117,opacity:100,depthBlur:0.22,softShadow:82}),
  mark('mob-phantom',1056,176,475,{behind:true,mobPitch:-13,mobYaw:4,mobPose:'stride',phase:6,eyeLight:160,angle:-4,exposure:117,opacity:100,depthBlur:0.22,softShadow:82})],
 lighting:{angle:-45,elevation:52,ambient:95,key:41,shadowMode:'cast',shadow:46,shadowLength:137,bloom:19,contrast:110,saturation:109,vignette:3,tint:'#ffe9ff',fill:'#eff0ff',shadowSoft:6,contact:43,shadowDepth:17,shadowColor:'#0b1608',self:11},
 fx:[fx('glow-01',56,{x:544,y:423,width:343,color:'#41dbff',behind:false,angle:0}),
  fx('glow-01',56,{x:793,y:445,width:294,color:'#fb16fa',behind:false,angle:0}),
  fx('glow-01',36,{x:352,y:344,width:347,color:'#34ed54',behind:false,angle:0}),
  fx('glow-01',29,{x:541,y:477,width:153,color:'#edffff',behind:false,angle:0}),
  fx('glow-01',56,{x:799,y:480,width:155,color:'#ff78ff',behind:false,angle:0}),
  fx('glow-01',65,{x:792,y:401,width:184,color:'#ff01fd',behind:false,angle:0}),
  fx('glow-01',60,{x:368,y:350,width:258,color:'#15fefa',behind:false,angle:0}),
  fx('glow-01',30,{x:389,y:402,width:115,color:'#ffffff',behind:false,angle:0}),
  fx('glow-04',91,{x:805,y:546,width:103,color:'#aefff9',behind:false,angle:-18}),
  fx('glow-04',93,{x:190,y:329,width:108,color:'#ffffee',behind:false,angle:-29}),
  fx('glow-03',28,{x:364,y:385,width:160,color:'#d1ffff',behind:false,angle:19}),
  fx('glow-01',96,{x:164,y:374,width:326,color:'#100821',behind:true,angle:0}),
  fx('glow-01',23,{x:735,y:376,width:422,color:'#ef57fb',behind:false,angle:0}),
  fx('glow-01',26,{x:874,y:125,width:768,color:'#ffeaff',behind:true,angle:0}),
  fx('glow-01',23,{x:240,y:75,width:640,color:'#e9e4ff',behind:true,angle:0}),
  fx('mc-big_smoke_0',86,{x:167,y:366,width:348,color:'#1d142a',behind:true,angle:56,distribution:'trail',seed:13,particleSize:192,amount:90}),
  fx('mc-spark_0',68,{x:813,y:499,width:259,color:'#f700ee',behind:false,angle:-78,distribution:'trail',seed:531,particleSize:123,amount:13}),
  fx('glow-01',66,{x:810,y:547,width:104,color:'#9bf8ff',behind:false,angle:-14}),
  fx('glow-01',17,{x:342,y:227,width:426,color:'#cfdeff',behind:true,angle:0}),
  fx('glow-01',22,{x:388,y:628,width:407,color:'#05dffb',behind:true,angle:0}),
  fx('glow-04',44,{x:358,y:372,width:221,color:'#bbfeff',behind:false,angle:-37})]
});

// Architectural views use the terrain in the clean plate. No extra block
// is drawn over an existing ledge.
const dusk={angle:83,elevation:38,ambient:72,key:85,contrast:119,saturation:114,bloom:13,vignette:20};
shot('F003',[
 actor(red,'cover-F001-0',134,924,760,125,'diamond_sword',{...far,rim:37,trim:'rib',trimColor:'redstone',pitch:-13,roll:-7,rimTint:true,rimColor:'#fe2c23',glint:true,glintWash:3,glintAmount:85,contrast:102,exposure:139,glintColor:'#2200ff',armor:'diamond',
  angles:{body:[-7,-2,4],head:[1,4,3],ra:[-18,3,-1],la:[6,0,5]},
  main:tool(89,[-15,69,2],'#3013ff',158,{halo:73,brightness:140,profileWidth:72,tip:80})})
],{
 lighting:{angle:44,elevation:38,ambient:87,key:80,contrast:122,saturation:107,bloom:3,vignette:19,fill:'#453cff',cool:47,tint:'#ffc1ac'},
 fx:[fx('glow-01',59,{x:793,y:345,width:432,color:'#fe2110',behind:true,angle:0}),
  fx('air-02',38,{x:684,y:669,width:1428,color:'#b75048',behind:false,angle:0})]
});
shot('W028',[
 actor(violet,'horizon',166,703,507,137,'mace',{pitch:-11,rim:31,perspective:49,shadow:70,exposure:74,contrast:104,
  angles:{ra:[-16,-1,-6],head:[-9,25,0],body:[2,-4,0],la:[-6,3,1]},
  main:tool(98,[-12,136,-2],'#7242fe',171,{brightness:163,depth:147,facet:6,y:.54})})
],{
 background:{saturation:82,brightness:102},
 lighting:{angle:50,elevation:29,ambient:91,key:97,self:29,occlusion:35,contrast:102,saturation:104,bloom:8,vignette:5,shadowMode:'contact',shadow:52},
 fx:[fx('air-02',76,{x:546,y:391,width:820,color:'#e9faff',behind:true,angle:0}),
  fx('air-02',68,{x:787,y:551,width:1279,color:'#f7ffff',behind:true,angle:0}),
  fx('glow-01',44,{x:511,y:309,width:542,color:'#ffffff',behind:true,angle:0}),
  fx('air-03',48,{x:644,y:382,width:1139,color:'#e4f3ff',behind:true,angle:0})]
});
shot('P010',[
 actor(green,'horizon',240,674,491,122,'lantern',{pitch:-3,rim:36,perspective:54,roll:-10,rimTint:true,rimColor:'#a1d7ff',exposure:110,
  angles:{body:[0,0,-1],head:[-5,-5,-14],ra:[-70,8,-12]},
  main:{scale:103,view:[-4,8,4],brightness:155}})
],{
 lighting:{angle:41,elevation:62,ambient:71,key:74,contrast:108,saturation:97,bloom:10,vignette:20,fill:'#8dc8f0',shadowLength:65,shadowMode:'contact',shadow:59},
 fx:[fx('glow-01',52,{x:1,y:96,width:267,color:'#ff880e',behind:false,bind:'hero',anchor:'right'}),
  fx('glow-01',96,{x:11,y:98,width:60,color:'#fff8c8',behind:false,bind:'hero',anchor:'right'}),
  fx('glow-02',85,{x:16,y:94,width:144,color:'#ffb516',behind:false,bind:'hero',anchor:'right'}),
  fx('air-02',43,{x:871,y:617,width:1357,color:'#c0d7ff',behind:true,angle:0}),
  fx('glow-01',38,{x:501,y:410,width:944,color:'#ffcf9d',behind:true,angle:0})]
});
shot('S005',[
 actor(black,'horizon',191,877,806,121,'diamond_sword',{pitch:-10,rim:19,perspective:54,roll:-7,exposure:88,contrast:108,
  angles:{head:[-9,4,-4],ra:[-15,7,-2],body:[-7,4,-1]},
  main:tool(106,[-10,76,4],'#2216ff',133,{brightness:114,tip:91,profileWidth:76})})
],{
 background:{saturation:95,brightness:105},
 lighting:{angle:-16,elevation:38,ambient:90,key:71,contrast:107,saturation:111,bloom:7,vignette:20,tint:'#ffebfd',fill:'#d323fd',cool:25},
 fx:[fx('glow-01',63,{x:779,y:100,width:356,color:'#fedaff',behind:true,angle:0}),
  fx('air-02',71,{x:580,y:691,width:1760,color:'#c54e78',behind:false,angle:0}),
  fx('dust-03',36,{color:'#2d0027'})]
});
shot('J006',[
 actor(jade,'give',309,999,903,8,'block/diamond_block',{glint:true,glintAmount:126,glintWash:60,glintDetail:39,glintColor:'#7623ff',contrast:119,saturation:122,trim:'flow',trimColor:'lapis',pitch:4,roll:0,perspective:45,exposure:98,left:'block/diamond_block',armor:'netherite',
  angles:{ra:[-46,-2,1],la:[-42,12,2],head:[3,-1,-8],body:[-1,-6,2]},
  main:{scale:96,view:[-8,-4,-5],brightness:65},off:{scale:91,view:[-10,8,4],brightness:66}})
],{
 background:{brightness:94,saturation:74},
 lighting:{angle:43,elevation:38,ambient:77,key:77,contrast:106,saturation:92,bloom:8,vignette:8},
 fx:[fx('glow-01',38,{x:561,y:305,width:451,color:'#fff3b8',behind:true,angle:0})]
});
shot('P003',[
 actor(green,'horizon',294,689,506,138,'diamond_pickaxe',{pitch:52,rim:41,perspective:97,outer:false,roll:13,lensShift:7,rimColor:'#e276ff',rimTint:true,exposure:116,
  angles:{head:[-6,-8,0],ra:[-31,9,-9],body:[16,1,0]},
  main:tool(102,[-55,11,-12],'#2608cf',117,{brightness:163,tip:163})})
],{
 background:{brightness:92,saturation:81},
 lighting:{angle:77,elevation:38,ambient:81,key:115,contrast:107,saturation:127,bloom:6,vignette:20,tint:'#f2f3ff',shadowMode:'cast',shadowLength:61},
 fx:[fx('glow-01',61,{x:677,y:472,width:516,color:'#eb96ff',behind:true,angle:0}),
  fx('dust-02',99,{x:675,y:418,width:988,color:'#fff6ff',behind:true}),
  fx('dust-01',73,{x:643,y:424,width:1052,color:'#e3c4ff',behind:true}),
  fx('mc-sga',87,{x:666,y:414,width:970,color:'#fff3ff',amount:675,particleSize:19,distribution:'ring',behind:true}),
  fx('mc-sga',94,{x:671,y:452,width:697,color:'#ffefff',amount:823,particleSize:21,distribution:'ring',behind:true,seed:426}),
  fx('mc-sga',94,{x:675,y:452,width:510,color:'#ffefff',amount:835,particleSize:19,distribution:'ring',behind:true,seed:148})]
});
shot('W007',[
 actor('eggchan','calm',641,606,303,4,'',{pitch:2,rim:53,rimColor:'#ffca88',rimTint:true,shadow:87,exposure:106,contrast:108,disperse:42,disperseSide:'right',disperseReach:58,
  angles:{head:[-1,5,1],ra:[-11,0,-7]}})
],{
 background:{brightness:104,saturation:89},
 lighting:{angle:45,elevation:38,ambient:88,key:68,contrast:103,saturation:101,bloom:8,vignette:29,tint:'#ffdcc8',shadowMode:'contact',shadowLength:131,shadow:40},
 fx:[fx('air-02',39,{x:623,y:445,width:888,color:'#ff925b',behind:true,angle:0}),
  fx('glow-01',39,{x:713,y:335,width:399,color:'#fff1dc',behind:true,angle:0})]
});
shot('W044',[
 actor(violet,'horizon',995,818,488,249,'',{pitch:-7,rim:31,perspective:54,shadow:0,roll:-5,exposure:101,left:'diamond_pickaxe',
  angles:{head:[-20,3,2],la:[-7,1,3],ra:[9,0,-4]},
  off:tool(78,[-6,-38,8],'#1e11e5',102,{brightness:124})})
],{
 lighting:{angle:-61,elevation:38,ambient:88,key:66,contrast:103,saturation:98,bloom:8,vignette:9},
 fx:[fx('air-02',62,{x:442,y:392,width:822,color:'#f1f9ff',behind:true,angle:0}),
  fx('air-02',32,{x:379,y:334,width:759,color:'#e5edff',behind:true,angle:0})]
});

// Close groups use individual actors. The near and far rows can overlap the
// person in the middle and every member can still be picked in the layer bar.
shot('T001',[
 actor(white,'proud',685,781,732,342,'',{pitch:-10,roll:4,perspective:38,rim:32,exposure:89,contrast:100,left:'diamond_sword',
  angles:{ra:[-25,9,-14],head:[4,-1,1],la:[-20,5,17],rl:[1,0,-10],ll:[-2,0,10],body:[-1,2,0]},
  main:tool(111,[-32,72,9],'#0055ce',28,{brightness:92,z:2.45}),off:{scale:107,view:[-8,-73,-6],brightness:102,z:0.6,y:0.3}}),
 actor(red,'ready',448,754,575,343,'golden_sword',{pitch:-6,rim:69,roll:4,exposure:137,rotation:-2,
  angles:{ra:[-46,17,-24],head:[2,6,1]},
  main:{scale:82,view:[-38,-56,4],z:1.3}}),
 actor('technoblade','ready',848,722,557,32,'crossbow',{pitch:-12,equipment:{helmet:'none'},rim:75,roll:-8,exposure:80,contrast:105,rotation:-5,
  angles:{head:[2,-6,3],ra:[-24,14,-4],la:[-26,-7,10]},
  main:{scale:119,view:[-30,58,-31],brightness:116,z:2.6},off:{scale:144,view:[59,37,15],z:2}}),
 actor('clownpierce','lift',240,782,520,19,'mace',{pitch:-7,rim:52,roll:7,equipment:{boots:'iron',legs:'iron'},exposure:151,armor:'none',
  angles:{ra:[-73,5,-13],head:[1,-4,-6]},
  main:{scale:96,view:[-76,-38,1],x:0.5,y:0,z:1.1}}),
 actor('swight','walk',1103,768,514,336,'bow',{pitch:-9,rim:64,roll:-7,
  angles:{ra:[-55,12,-8],head:[6,1,-6]},
  main:tool(112,[-29,14,7],'#bf2dff',169,{z:1.1})})
],{
 labels:[mark('platform',638,764,1522,{block:'deepslate_tiles',span:5,depth:5,bind:'',tilt:-13,azimuth:45,convergence:8,brightness:179})],
 lighting:{angle:26,elevation:31,ambient:83,key:82,shadowMode:'contact',shadow:64,shadowLength:28,bloom:18,contrast:106,saturation:117,vignette:12},
 fx:[fx('glow-01',64,{x:633,y:237,width:995,color:'#fff0c0',behind:true,angle:0}),
  fx('dust-07',42,{}),
  fx('glow-01',46,{x:221,y:262,width:629,color:'#ff66fd',behind:true,angle:0}),
  fx('glow-01',46,{x:1068,y:272,width:638,color:'#00ff43',behind:true,angle:0}),
  fx('glow-21',30,{x:648,y:218,width:947,color:'#fff7c4',behind:true,angle:0})]
});
// F047. Rows of matching, invisible players share a heading and lighting.
// Keep separate actors so picking, replacement, undo and export still work.
const ranks=[];
for(const [size,positions] of [
 [550,[[-70,478],[98,478],[282,468],[638,448],[813,410],[1020,422],[1195,416]]],
 [608,[[115,686],[290,610],[686,610],[872,592],[1080,571],[1248,602]]],
 [639,[[-90,920],[208,825],[450,731],[918,768],[1110,690],[1340,662]]],
 [763,[[28,1215],[385,1134],[1262,1082]]],
 [834,[[1046,1362]]],[860,[[709,1531]]]
]){
 for(const [x,y] of positions){
  const edge=size===550||x<175||x>1030||y>1300;
  ranks.push(actor('efe','calm',x,y,size,322,'',{...redTrim,name:'隐身队员 '+(ranks.length+1),
   armorOnly:true,pitch:32,shadow:0,angles:{head:[0,0,0]},perspective:18,rim:1,
   trim:'sentry',partTrims:{helmet:{trim:'none'}},trimLight:76,saturation:155,contrast:99,
   glintAmount:25,glintWash:24,glintPhase:26,glintColor:'#778be1',exposure:edge?71:106}));
 }
}
shot('F047',[
 actor(red,'guard',603,852,698,326,'netherite_sword',{...gear,equipment:{chest:'diamond'},
  pitch:34,perspective:41,roll:-4.2,glintAmount:44,glintWash:8,contrast:101,saturation:97,
  rim:47,rimColor:'#cb79ff',trim:'none',trimColor:'diamond',partTrims:{chest:{trim:'ward',trimColor:'diamond',glint:'off'}},
  exposure:88,faceExposure:118,left:'shield',shieldPattern:'vanilla',
  angles:{head:[-33,37,0],body:[0,0,0],ra:[-35,0,-10],la:[-8,0,15]},
  main:{scale:22,pitch:-30,yaw:-47,roll:11,brightness:83},
  off:tool(95,[-45,42,-89],'#cb68ff',74,{brightness:132,halo:39,x:1.7,y:7.4,z:1.05})}),
 ...ranks
],{
 lighting:{angle:-32,elevation:38,ambient:92,key:114,contrast:114,saturation:100,bloom:6,vignette:75,fill:'#778ffa',cool:28,referenceGrade:68},
 fx:[fx('glow-01',46,{x:608,y:456,width:420,color:'#03ebff',behind:false,angle:0}),
  fx('air-07',62,{color:'#090413'})]
});
shot('T007',[
 actor(white,'run',688,697,612,10.8,'',{glint:true,glintAmount:129,glintWash:58,glintDetail:19,glintColor:'#8426e9',contrast:115,saturation:112,trim:'silence',trimColor:'diamond',pitch:-6,roll:-11,rim:61,rimColor:'#ffc7ff',rimTint:true,exposure:100,shadow:104,perspective:99,lensShift:9.25,trimLight:100,trail:48,trailAngle:175,trailLength:28,faceExposure:96,left:'netherite_spear',armor:'netherite',
  angles:{ra:[-62,7,-123],la:[-53,-11,76],head:[10,4,20],ll:[43,-5,4],body:[5.1,4.1,1.7],rl:[-10.3,-5,-7.5]},
  main:{twist:5,armWidth:101},off:tool(153,[-0.48,8,-58.9],'#7400bb',77,{halo:18,brightness:106,profileWidth:108,x:0.7,y:1.37,z:0.1,tip:43,armWidth:108,twist:30,depth:143})}),
 actor(red,'surprise',435,556,353,316,'diamond_sword',{roll:-11.8,rotation:0,pitch:-5.5,shadow:77,perspective:63,lensShift:-0.8,exposure:92,faceExposure:80,trail:43,trailLength:24,trailAngle:184,saturation:108,armor:'diamond',
  angles:{body:[-15,6,-5],head:[-3,-3,11],ra:[0,-1,-35],la:[-19,2,34],rl:[-8,-3,1],ll:[12,0,14]},
  main:tool(94,[-15,-72,6],'#5434ef',174,{tip:46,halo:26,brightness:119,depth:149})}),
 actor('minutetech','landing',347,506,249,43,'diamond_sword',{pitch:-9,rotation:0,depthBlur:0,roll:14,shadow:67,perspective:76,lensShift:-0.1,exposure:86,faceExposure:196,armor:'diamond',
  angles:{head:[17,-4,-23],ra:[-10,3,-55],body:[-17,-9,-3],la:[-63,-4,36],ll:[-92,5,18],rl:[-3,-2,18]},
  main:tool(48,[12,-42,5],'#6404ea',114,{tip:15,depth:146})}),
 actor('clownpierce','prone',164,474,214,94,'',{rotation:0,shadow:116,pitch:12,roll:-6.5,depthBlur:0,exposure:75,left:'diamond_sword',armor:'diamond',
  angles:{ra:[-8,0,-145],la:[-1,5,5],body:[-8,-2,-2],head:[-3,2,2],rl:[1,0,-8],ll:[2,0,11]},
  off:{scale:105,view:[-16,-71,16],depth:142}})
],{
 labels:[mark('hardcore',80,324,88),
  mark('hardcore',277,205,90),
  mark('hardcore',494,112,106)],
 lighting:{angle:24,elevation:16,ambient:86,key:74,shadowMode:'round',shadow:49,shadowLength:91,bloom:11,contrast:107,saturation:103,vignette:8,shadowSoft:1,shadowDepth:35,shadowColor:'#0c1b06',contact:64,fill:'#ead7ff',specular:14,self:60,cool:62},
 fx:[fx('glow-01',61,{x:1147,y:397,width:328,color:'#ff91e2',behind:false}),
  fx('glow-01',51,{x:817,y:53,width:410,color:'#ffaaff',behind:false}),
  fx('glow-01',29,{x:813,y:300,width:810,color:'#ffddff',behind:true}),
  fx('motion-05',61,{x:583,y:354,width:860,color:'#52ffff',behind:true}),
  fx('glow-05',93,{x:1156,y:399,width:372,color:'#ffc7fc',angle:5,behind:false}),
  fx('glow-01',20,{x:497,y:338,width:393,color:'#bd9bff',behind:false}),
  fx('glow-01',21,{x:540,y:519,width:278,color:'#b6d7ff',behind:false}),
  fx('glow-01',42,{x:706,y:213,width:505,color:'#fff399',behind:true}),
  fx('glow-01',19,{x:352,y:401,width:226,color:'#93cbff',behind:false}),
  fx('glow-01',18,{x:169,y:349,width:149,color:'#fe83ff',behind:false}),
  fx('glow-01',17,{behind:false,x:463,y:450,width:451,color:'#7928ff'}),
  fx('glow-01',42,{x:287,y:332,width:222,color:'#743aff',behind:false}),
  fx('glow-01',20,{x:638,y:572,width:256,color:'#ffbaed',behind:false})]
});
const ring=[];
for(const [y,size,x] of [[421,369,375],[505,389,156],[628,418,21],[769,452,-8],[904,484,76],[1078,508,258],[1136,523,505]]){
 for(const px of [x,1280-x]){
  const yaw=C.facingAt({pitch:25},px,y,{x:581,y:554});
  ring.push(actor('steve','calm',px,y,size,yaw,'diamond_sword',{name:'围观者 '+(ring.length+1),armor:'diamond',
   pitch:25,roll:px<640?-11:11,angles:{head:[-6,0,1]},depthBlur:4,rim:6,shadow:14,exposure:98,
   main:tool(76,[-25,px<640?50:-50,0],'#312bc2',62)}));
 }
}
shot('TB002',[
 actor('theobaldthebird','calm',582,556,508,22,'diamond_sword',{pitch:23,outline:4,shadow:110,stroke:'#fffbee',exposure:102,roll:-1,
  angles:{head:[-23,-24,0],ra:[-16,-8,-2],body:[0,6,-1]},
  main:tool(97,[10,-39,3],'#1a18c7',175,{brightness:78})}),
 ...ring
],{
 labels:[mark('platform',604,481,657,{block:'stone_bricks',span:2,depth:2,bind:'',tilt:25,azimuth:44,rise:2,brightness:121}),
  mark('power',947,125,249,{color:'#ffffff',text:'#1',angle:2,border:7}),
  mark('pointer-red-arc',896,276,214,{angle:178,border:5,edge:'#0b0b13'})],
 lighting:{angle:56,elevation:38,ambient:81,key:73,contrast:108,saturation:102,bloom:13,vignette:38,shadowMode:'contact',shadow:112,shadowLength:22},
 fx:[fx('glow-01',15,{x:636,y:69,width:721,color:'#ffe05f',behind:true,angle:0}),
  fx('air-09',96,{behind:true,color:'#03050d'})]
});

// The challenge shots separate UI from lighting. Moving an arrow never
// changes the count, character or time-of-day.
shot('T012',[
 actor(white,'lift',649,703,558,341,'diamond_sword',{pitch:4,shieldPattern:'vanilla',rim:37,roll:0,perspective:26,exposure:92,shadow:80,left:'shield',armor:'diamond',
  angles:{ra:[-92,-19,-25],la:[-33,1,15],head:[-2,-5,-2],body:[0,3,0],ll:[0,0,8],rl:[0,0,-7]},
  main:tool(98,[-84,76,-1],'#ae18ff',150,{brightness:129,tip:130,profileWidth:86,depth:127,facet:-14,edgeLight:41}),off:{scale:117,view:[-20,166,22],brightness:122,x:1.05,y:1.18,z:0.07,shieldHeight:95}})
],{
 labels:[mark('lifewall',640,148,1294,{rows:2,cols:10,fill:20,lineStep:18,wide:false,opacity:72,icon:'hardcore',behind:true}),
  mark('platform',640,752,2147,{block:'deepslate_tiles',azimuth:2,span:11,depth:10,tilt:16,rise:1,opacity:86,brightness:133,convergence:62})],
 lighting:{angle:11,elevation:31,ambient:77,key:78,shadowMode:'contact',shadow:89,shadowLength:28,bloom:15,contrast:104,saturation:99,vignette:14},
 fx:[fx('glow-01',57,{x:454,y:116,width:263,color:'#e219ff',behind:false,angle:0}),
  fx('glow-01',69,{x:496,y:124,width:283,color:'#cd0efe',behind:true,angle:0}),
  fx('glow-01',31,{x:484,y:218,width:199,color:'#fd5787',behind:false,angle:0}),
  fx('mc-sga',99,{x:649,y:310,width:793,color:'#fff4ff',amount:28,distribution:'ring',particleSize:128,seed:361,behind:true})]
});
const versus=(id,first,second,angle,labels)=>split(id,id,first,second,['#43a6fb','#ffc0e3','#ffffff',17,angle,50,0,0],{
 background:{brightness:100,saturation:100,blur:0},lighting:{ambient:87,key:66,angle:33,elevation:48,shadowMode:'round',shadow:43,contrast:106,saturation:110,vignette:4,bloom:5,shadowSoft:2,
   ...(id==='T085'?{self:5,ambient:82,key:65,saturation:118}:{self:3,ambient:88})},labels
});
versus('T085',
 actor(white,'calm',293,727,623,34,'iron_sword',{equipment:{boots:'gold'},pitch:-4,exposure:89,faceExposure:109,uniform:true,uniformColor:'#f6f2fc',brim:0.16,brimHeight:4.62,
  angles:{ra:[-5,1,-5],la:[0,0,4],head:[6,-25,-2]},
  main:{scale:91,view:[11,62,8],y:-0.85,brightness:100,z:1.4,twist:9,depth:119,edgeLight:18,facet:-13,x:0.44}}),
 actor(white,'calm',945,719,610,42,'golden_sword',{equipment:{boots:'netherite'},pitch:1,exposure:93,faceExposure:127,uniform:true,uniformColor:'#fdfdff',outer:true,armor:'diamond',helmet:'gold',
  angles:{ra:[-5,3,1],la:[-2,4,3],head:[1,-31,-1]},
  main:tool(143,[-3,70,0],'#ff9f07',38,{brightness:122,profileWidth:78})}),8,
 [mark('power',317,60,489,{color:'#ffffff',text:'Game: 4',angle:0,border:7}),
  mark('power',952,60,550,{color:'#ffffff',text:'Game: 39',angle:0,border:7}),
  mark('power',99,655,174,{color:'#ffffff',text:'#5',angle:0,border:7})]);
versus('T094',
 actor(white,'calm',342,728,661,356,'golden_sword',{pitch:2,exposure:83,faceExposure:105,contrast:90,saturation:93,uniform:true,uniformColor:'#fff9ff',brim:0.11,armor:'diamond',helmet:'none',
  angles:{ra:[-4,-1,1],la:[-1,-3,0],head:[-1,10,1]},
  main:{scale:90,view:[-1,-38,0],brightness:147,z:1.01}}),
 actor(white,'calm',977,704,657,31,'diamond_sword',{pitch:2,exposure:89,faceExposure:88,elytra:true,wingSpread:8,uniform:true,uniformColor:'#f9f6e8',brim:0.06,brimHeight:4.35,
  angles:{ra:[-2,2,1],head:[0,-35,1]},
  main:{scale:85,view:[10,24,-5],z:1.3,y:0.93,brightness:82,edgeLight:24,depth:125}}),12,
 [mark('player',275,653,528,{text:'GAME 11',bg:0,shadow:false,textBorder:true}),
  mark('player',952,653,528,{text:'GAME 20',bg:0,shadow:false,textBorder:true}),
  mark('player',1205,57,134,{text:'P2',bg:0,shadow:false,textBorder:true})]);
shot('T074',[
 actor(red,'ready',674,665,621,345,'diamond_sword',{pitch:1,rim:45,rimTint:true,rimColor:'#124f93',shadow:0,exposure:100,contrast:96,saturation:123,
  angles:{head:[2,4,1],ra:[-12,-3,-2],la:[0,1,3],body:[-1,-1,0]},
  main:tool(76,[-38,-72,-4],'#156cff',65,{brightness:134,profileWidth:88,tip:62,z:1.9,halo:59,depth:154,edgeLight:67})})
],{
 labels:[mark('mythwall',638,314,1330,{rows:5,cols:9,fill:45,angle:0,opacity:88,icon:'normal',behind:true,wide:true,lineStep:18}),
  mark('immortal',644,628,1281,{text:'IMMORTAL',border:2,edge:'#0c0c16'})],
 lighting:{angle:-4,elevation:31,ambient:93,key:59,shadowMode:'contact',shadow:64,shadowLength:28,bloom:34,contrast:109,saturation:116,vignette:3},
 fx:[fx('air-10',72,{color:'#12102a'}),
  fx('glow-01',29,{x:459,y:415,width:256,color:'#17e5ff',behind:false,angle:0}),
  fx('glow-01',17,{x:633,y:136,width:335,color:'#ee5933',behind:false,angle:0}),
  fx('glow-01',29,{x:368,y:390,width:195,color:'#3bfdff',behind:false,angle:0})]
});
shot('S034',[
 actor(black,'calm',228,813,823,358,'block/tnt',{pitch:4,perspective:23,rim:12,exposure:111,
  angles:{head:[-3,3,2],ra:[1,-4,-2]},
  main:{scale:134,view:[-4,-33,2],brightness:102,y:-1.5,z:1.97}})
],{
 labels:[mark('inventory-grid',916,424,929,{angle:-3.3,cols:10,rows:9})],
 lighting:{ambient:89,key:53,angle:-22,contrast:101,bloom:7,vignette:5,saturation:93}
});
shot('P048',[
 actor(green,'lift',494,1121,952,343,'diamond_pickaxe',{outer:false,pitch:19,shadow:0,rim:9,roll:2,exposure:95,faceExposure:55,saturation:116,perspective:40,uniform:false,armor:'none',
  angles:{ra:[-89,15,1],head:[3,17,-6],body:[-1,-1,-1],la:[-2,6,0]},
  main:{scale:128,view:[-62,-8,9],brightness:97,z:3,y:1.14,armWidth:151,twist:-19}})
],{
 labels:[mark('cave-mob',1162,564,237,{angle:-8,mobYaw:154,mobPitch:7,exposure:85,opacity:100,mobState:'flash',mobTint:53}),
  mark('almost',530,115,806,{fill:1,angle:3.8,brightBorder:true})],
 lighting:{ambient:83,key:74,angle:24,contrast:99,saturation:106,bloom:4,vignette:17,elevation:49,occlusion:8,self:12}
});
shot('J010',[
 actor(jade,'guard',645,667,575,31,'trident',{glint:true,glintAmount:119,glintWash:47,glintDetail:64,glintColor:'#a949fa',contrast:109,saturation:121,trim:'none',trimColor:'amethyst',pitch:4,rim:41,rimColor:'#9c3bf1',rimTint:true,exposure:118,armor:'netherite',
  angles:{head:[-4,-26,-1],ra:[-29,4,8],body:[0,3,-2],la:[-9,-10,3]},
  main:tool(111,[-78,0,-126],'#3513c8',124,{halo:93,brightness:62,z:1.28,tip:83,y:0.16,crest:213})})
],{
 plate:'T012',
 labels:[mark('goldwall',640,272,1260,{rows:4,cols:10,fill:40,angle:0,opacity:82,icon:'gold_hardcore',behind:true,wide:false,lineStep:18}),
  mark('platform',670,743,2219,{block:'deepslate_tiles',azimuth:2,span:12,depth:11,tilt:15,rise:1,opacity:84,brightness:159,convergence:64})],
 lighting:{angle:-29,elevation:31,ambient:79,key:81,shadowMode:'round',shadow:87,shadowLength:87,bloom:12,contrast:109,saturation:112,vignette:64,shadowDepth:31,shadowColor:'#07050a',upperFade:39},
 fx:[fx('glow-01',57,{x:736,y:302,width:214,color:'#d000ff',behind:false,angle:0}),
  fx('glow-01',50,{x:838,y:249,width:292,color:'#1b39ff',behind:false,angle:0}),
  fx('air-20',100,{x:888,y:323,width:198,color:'#ff1658',behind:false,angle:-28}),
  fx('air-20',95,{x:553,y:429,width:313,color:'#ff0b42',behind:false,angle:-31}),
  fx('air-20',100,{x:742,y:306,width:176,color:'#ff1770',behind:false,angle:58}),
  fx('glow-01',49,{x:507,y:106,width:347,color:'#b425fa',behind:true,angle:0}),
  fx('glow-01',32,{x:634,y:687,width:1097,color:'#cd91ff',behind:false,angle:0}),
  fx('air-20',98,{x:821,y:172,width:183,color:'#ed1931',behind:false,angle:-28}),
  fx('glow-01',22,{x:474,y:185,width:227,color:'#ffb7d6',behind:false,angle:0})]
});
shot('J028',[

],{
 background:{blur:1,brightness:91},
 labels:[mark('mystery-life',629,243,1191,{angle:2.2}),
  mark('experience',1265,384,2441,{angle:2.2,amount:0}),
  mark('held-bar',1440,642,2861,{angle:2.2}),
  mark('pointer-red',1043,76,356,{angle:145,border:0})],
 lighting:{ambient:80,contrast:100,saturation:116,bloom:9,vignette:9}
});
shot('MP032',[
 actor('manepear','horizon',709,1113,920,196,'',{pitch:-5,rim:9,perspective:54,shadow:0,exposure:96,roll:2,left:'diamond_sword',
  angles:{head:[6,7,-5],la:[-18,1,0]},
  off:tool(59,[-30,-51,-3],'#632bd0',103,{brightness:81})})
],{
 labels:[mark('mythwall',641,466,1531,{rows:3,cols:8,fill:24,angle:0,opacity:100,icon:'normal',behind:true,wide:false}),
  mark('power',637,90,1170,{text:'20 Hearts',border:1.4,edge:'#173663'})],
 lighting:{contrast:103,bloom:9,vignette:21,saturation:98,key:63,ambient:86,angle:-62}
});
shot('AC003',[
 actor('acookiegod','calm',648,364,306,337,'',{pitch:27,rim:17,perspective:31,exposure:87,
  angles:{head:[-23,4,1],ra:[-2,0,-6],la:[-3,1,5]}})
],{
 labels:[mark('island-frame',643,460,714,{behind:true}),
  mark('platform',522,275,243,{block:'sand',span:1,depth:1,bind:'',tilt:34,azimuth:45,convergence:0,brightness:113}),
  mark('platform',759,275,243,{block:'blue_ice',span:1,depth:1,bind:'',tilt:34,azimuth:45,convergence:0,brightness:113}),
  mark('platform',641,341,243,{block:'grass_block',span:1,depth:1,bind:'',tilt:34,azimuth:45,convergence:0,brightness:99}),
  mark('platform',520,409,243,{block:'lava',span:1,depth:1,bind:'',tilt:34,azimuth:45,convergence:0,brightness:123}),
  mark('platform',760,409,243,{block:'mycelium',span:1,depth:1,bind:'',tilt:34,azimuth:45,convergence:0,brightness:104}),
  mark('hen',499,270,91,{mobYaw:117,mobPitch:31}),
  mark('pointer-red',393,188,133,{angle:-143.87055585675915,border:0}),
  mark('pointer-red',889,188,133,{angle:-36.12944414324086,border:0}),
  mark('pointer-red',393,638,133,{angle:143.87055585675915,border:0}),
  mark('pointer-red',889,638,133,{angle:36.12944414324086,border:0}),
  mark('power',1045,74,461,{color:'#ffffff',text:'DAY 67',angle:0,border:7}),
  mark('red-mushroom',751,370,193)],
 lighting:{ambient:94,key:78,angle:-35,shadowMode:'contact',contrast:109,bloom:8,saturation:123,vignette:7}
});

function character(raw,stand,i,plate){
 const [x,y,size,yaw]=stand;
 const {skin='steve',suit,trims,left,right,...view}=structuredClone(raw||{});
 const title=i?(plate?.ref==='J005'?'观众 ':'队友 ')+i:'主角';
 const a=C.blankActor(i?'actor'+i:'hero',title,skin);
 Object.assign(a,{pose:'calm',...view,slim:C.skinSlim(skin),x,y,size,yaw:C.turn(yaw)});
 const pose=C.featuredPoses.find(p=>p.ref===plate?.ref&&p.index===i);
 if(pose){a.pose=pose.id;a.angles={}}
 if(suit)a.armor=C.armorSet(suit);
 for(const slot in trims){
  Object.assign(a.trims[slot],trims[slot]);
  if(trims[slot].trim==='inherit')a.trims[slot].trimColor='inherit';
 }
 for(const [side,item] of [['right',right],['left',left]])if(item){
  a[side]='item/'+item[0];
  Object.assign(a.hands[side],item[1]);
 }
 return a;
}
function calibrated(ref){
 const plate=C.plateByRef[ref];
 const key=plate?.ref||'',setup=C.coverSetups[key]||{};
 const coords=plate?.stands||[[635,662,510,15]];
 const positions=key==='J005'?[...coords,...C.audience]:coords;
 const actors=positions.map((point,i)=>character(setup.cast?.[i],point,i,plate));
 const light=C.plateLight(plate);
 const labels=(setup.labels||[]).map(({id,...values})=>C.labelLayer(id,values));
 const fx=(setup.fx||[]).map(([type,x,y,width,color,opacity])=>C.fxLayer(type,{x,y,width,color,opacity,behind:true}));
 return {version:1,renderVersion:4,name:plate?.name||'我的封面',ref:key,background:{kind:plate?'plate':'empty',ref:key,...C.backdropDefaults(key)},
  actors,army:C.newCrowd(plate),labels,light,fx};
};

function createActor(a,i){
 const {main,off,equipment,partTrims,...options}=a;
 const item=C.blankActor(i?'actor'+(i+1):'hero',i?'角色 '+(i+1):'主角',a.skin);
 C.changePose(item,a.pose,true);
 Object.assign(item,options,{slim:C.skinSlim(a.skin)});
 if(equipment)Object.assign(item.armor,equipment);
 for(const [slot,style] of Object.entries(partTrims||{}))Object.assign(item.trims[slot],style);
 for(const [side,adjust] of [['right',main],['left',off]]){
  C.fitHand(item,side);
  if(!adjust)continue;
  const {view,...rest}=adjust;
  const h=item.hands[side];
  if(view)[h.pitch,h.yaw,h.roll]=C.wristRotation(item,side,view,item[side]==='item/shield');
  Object.assign(h,rest,{auto:false});
 }
 C.syncActorFacing(item);return item;
}
C.templateOptions=C.references.map(t=>{
 const def=shots.get(t.id),plate=def?.plate||(t.id==='J004'?'J005':t.id);
 if(!def&&!C.coverSetups[plate])throw Error('缺少构图 '+t.id);
 const keywords=[t.title,t.videoId,t.reason,C.hasModelFit(t.id)?'Hoplite 本地模型':'',def?.duel?'分屏 对战':null,...(def?.actors||[]).flatMap(a=>[a.skin,C.poseById[a.pose].name])].filter(Boolean).join(' ');
 return {...t,plate,keywords};
});
C.templateById=Object.fromEntries([...C.templateOptions,...C.splitStudies].map(r=>[r.id,r]));
C.referenceFor=state=>Object.hasOwn(C.templateById,state.ref)?C.templateById[state.ref]:null;
C.emptyProject=(actor=true)=>({
 version:1,renderVersion:4,ref:'',name:'新建封面',
 background:{kind:'empty',...C.backdropDefaults()},actors:actor?[C.blankActor()]:[],
 army:C.newCrowd(),labels:[],fx:[],light:{...C.plateLight(),shadowMode:'cast',shadow:64}
});
C.template=request=>{
 const id=Object.hasOwn(C.templateById,request)?request:C.templateOptions[0].id;
 if(id==='J004')return C.redValley();
 if(C.coverSetups[id])return calibrated(id);
 const def=structuredClone(shots.get(id)),plate=C.plateByRef[def.plate];
 const actors=def.actors.map(createActor),army=C.newCrowd();
 if(def.army){
  C.setFormation(army,def.army.shape||'blocks');Object.assign(army,def.army,{show:true});
 }
 const labels=(def.labels||[]).map(l=>C.labelLayer(l.id,l));
 if(['F056','SH006','SH030','DO017','DO005'].includes(id))labels.filter(l=>l.id==='player').forEach((d,i)=>{
  const a=actors[i];if(!a)return;
  d.bind=a.id;d.playerName=true;const [x,y]=({DO017:[[298,164],[983,162]],DO005:[[302,135],[962,151]],F056:[[267,145],[1020,145]],SH006:[[304,114],[963,104]],SH030:[[245,124],[969,130]]})[def.id][i];
  d.x-=x;d.y-=y;
 });
 return {version:1,renderVersion:4,ref:id,name:C.refIndex[id].name,
  background:{kind:'plate',ref:def.plate,...C.backdropDefaults(),...def.background},
  actors,army,labels,
  light:{...C.plateLight(plate),...C.lightPresets.find(p=>p.id===def.light),...def.lighting},
  fx:(def.fx||[]).map(l=>C.fxLayer(l.id,l)),...(def.duel?{duel:def.duel}:{})
 };
};
})();
