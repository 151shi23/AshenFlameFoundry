/* Defaults for the editable setups. Stage coordinates live in the plate
   catalog and follow the background when it is cropped. Angles are local
   joint rotations in degrees. Each instance receives a deep copy. */
(() => {
'use strict';
const C=window.CoverStudio;
C.audience=[[99,961,798,147],[469,934,497,170],[882,952,588,186],[1446,989,1334,214]];
// Local background adjustments are separate from the figure and full-frame grade.
C.backdropDefaults=ref=>{
 const [detail=0,brightness=100,saturation=100]=({
  F001:[33],P006:[74,99,95],W034:[54,99,88],S001:[39,99,94],
  W025:[37,98,92],F020:[59,95,87],J005:[21,98,81],W011:[27,97,89],F015:[49],T024:[24,97,90]
 })[ref]||[];
 return {zoom:100,dx:0,dy:0,brightness,blur:0,saturation,detail,night:0,skyColor:'#f8103a',skyX:640,
  toneMode:'mono',toneColor:'#249bd9',toneAmount:0};
};
// Keep the chosen background treatment through a reframe or a new plate.
// No part of it is baked into the source PNG or the project skin.
C.backdropTone=b=>b?.toneColor?{toneMode:b.toneMode,toneColor:b.toneColor,toneAmount:b.toneAmount}:{};
C.backdropTones={ice:['冰蓝','#249bd9'],deep:['深蓝','#254396'],fire:['火红','#d6293e'],violet:['紫晶','#9247d7']};
C.coverSetups={
 // 洞窟之门
 F001:{
  light:{fill:'#3377fa',cool:59,bounce:59,self:53,shadowColor:'#110e13',shadow:71,shadowSoft:8,shadowDepth:56,shadowLength:96,angle:95,elevation:36,ambient:75,key:110,vignette:6,saturation:113,contrast:106,tint:'#fffaff',bloom:8,skyReflection:8},
  fx:[
   ['glow-01',885,225,750,'#ffffff',38],
   ['air-03',640,275,1390,'#fff9ff',29],
   ['glow-01',26,374,610,'#dddfff',38],
   ['glow-01',957,699,1200,'#ece0ee',16]
  ],
  cast:[
   {skin:'flamefrags',pose:'horizon',pitch:18,glint:true,rim:18,perspective:74,lensShift:9,trim:'rib',glintColor:'#591ffc',glintAmount:135,glintPhase:66,exposure:108,saturation:129,suit:'diamond',glintWash:0,glintDetail:20,rimWrap:17,contrast:116,slim:true,
    angles:{body:[-4,0,1],head:[6,37,1],ra:[-19,2,-7],la:[-5,-3,-2]},
    right:['diamond_sword',{scale:101,pitch:4,yaw:-6,roll:3,z:0.5,glint:true,shine:156,brightness:133,ownTint:true,tint:'#0906ff',x:-0.1}]},
  ]
 },
 // 云端白城
 P006:{
  light:{fill:'#72aee0',cool:55,bounce:55,self:44,shadowColor:'#070914',shadow:68,shadowSoft:1,shadowDepth:54,shadowLength:98,angle:111,elevation:44,ambient:69,key:118,saturation:103,contrast:101,tint:'#fffde0',bloom:3},
  cast:[
   {skin:'parrotx2',pose:'horizon',outer:false,pitch:4,roll:1,rim:15,perspective:58,lensShift:1,glintColor:'#5716ff',glintPhase:82,glintAmount:104,exposure:101,saturation:114,contrast:105,rimWrap:4,slim:true,
    angles:{head:[-4,29,1],ra:[-19,4,-1],la:[0,0,0],body:[0,-2,2]},
    right:['diamond_pickaxe',{scale:97,pitch:-11,yaw:-17,roll:11,y:0.6,z:0.3,glint:true,shine:179,brightness:132,ownTint:true,tint:'#5700f8',x:0.1}]},
  ]
 },
 // 极冰双峰
 W034:{
  light:{fill:'#a69bff',cool:64,self:30,specular:28,shadowMode:'round',shadowColor:'#211f20',shadow:62,shadowSoft:0,shadowDepth:21,shadowLength:112,contact:12,angle:56,elevation:54,ambient:89,key:97,saturation:104,contrast:109,tint:'#fffaff',bloom:3,skyReflection:21},
  cast:[
   {skin:'wemmbu',pose:'frost',pitch:-11,roll:-1,glint:true,rim:55,perspective:96,lensShift:25,rimWidth:7,rimSoft:82,glintColor:'#6421df',glintAmount:82,glintPhase:44,glintWash:1,exposure:94,saturation:105,shieldPattern:'creeper',shieldInk:'#241035',shield:'#4c08b8',suit:'netherite',glintDetail:44,rimWrap:25,contrast:107,
    angles:{head:[1,30,2],body:[-1,-5,-1],ra:[-21,0,2],la:[-42,6,8]},
    right:['mace',{scale:95,pitch:8,yaw:10,roll:1,x:0.56,y:0.3,z:1.4,glint:true,shine:231,brightness:96,ownTint:true,tint:'#4b03cd'}],
    left:['shield',{scale:123,pitch:37,yaw:-7,roll:23,x:0.2,y:0.4,z:-0.3,glint:true,shine:225,brightness:116}]},
  ]
 },
 // 炽焰要塞
 S001:{
  light:{fill:'#ffd3e4',cool:47,bounce:45,self:53,shadowColor:'#170b12',shadow:74,shadowSoft:4,shadowDepth:53,shadowLength:80,angle:116,elevation:41,ambient:84,key:97,vignette:10,saturation:107,contrast:109,tint:'#ffb77d',bloom:6,skyReflection:5},
  fx:[
   ['glow-01',810,171,740,'#ffd5ac',24],
   ['glow-01',1190,723,980,'#ffb660',77],
   ['glow-01',100,399,570,'#ffb743',71],
   ['glow-01',666,724,997,'#ff9342',43],
   ['air-06',622,700,1400,'#ff794b',33],
   ['glow-01',882,821,1426,'#ff803f',12]
  ],
  cast:[
   {skin:'spokeishere',pose:'overlook',pitch:21,roll:3,rim:9,perspective:87,lensShift:10,glintColor:'#fe244f',glintAmount:102,exposure:104,saturation:114,rimWrap:13,contrast:105,slim:true,
    angles:{body:[2,3,0],head:[-1,17,1],ra:[-23,-9,-1],la:[0,-2,0]},
    right:['totem_of_undying',{scale:111,pitch:8,yaw:10,roll:-3,x:0.2,y:-0.3,z:1.2,glint:true,shine:155,brightness:114,ownTint:true,tint:'#fa2c78'}]},
  ]
 },
 // 巨浪海岸
 W025:{
  light:{cool:28,bounce:13,shadowMode:'round',shadow:50,shadowSoft:0,shadowDepth:29,shadowLength:93,contact:30,angle:102,elevation:37,key:111,saturation:109,contrast:107,tint:'#ffefde',bloom:7,ambient:82},
  cast:[
   {skin:'wemmbu',pose:'horizon',pitch:-3,roll:-1,rim:6,perspective:73,lensShift:1,glintColor:'#5e22ec',glintAmount:100,exposure:85,rimWidth:7,saturation:108,rimWrap:1,contrast:108,
    angles:{body:[0,-2,-2],head:[-13,2,-4],ra:[-21,3,3],la:[-9,3,4]},
    right:['mace',{scale:103,yaw:-9,roll:3,y:0.8,glint:true,shine:184,brightness:103,ownTint:true,tint:'#4e0ae5',pitch:-2,x:0.4}]},
   {skin:'jaden_man',pose:'frost',pitch:4,glint:true,rim:25,perspective:48,lensShift:-10,glintColor:'#592bdd',glintAmount:73,exposure:98,saturation:106,shadow:18,suit:'netherite',roll:-3,glintWash:2,rimWrap:13,glintDetail:61,contrast:112,
    angles:{head:[-1,-4,12],ra:[-40,-5,3],la:[-41,-5,4],body:[13,-2,2]},
    right:['mace',{scale:92,pitch:-2,yaw:-16,roll:-7,y:-0.3,z:-0.6,glint:true,shine:179,ownTint:true,tint:'#812aff',x:-0.1,brightness:109}],
    left:['trident',{scale:118,pitch:-61,yaw:-33,roll:123,y:-0.9,z:-0.3,glint:true,shine:121,brightness:94,ownTint:true,tint:'#7542fe',x:-0.21}]},
  ]
 },
 // 林间对峙
 F020:{
  light:{fill:'#ed8f44',cool:25,bounce:31,shadowMode:'round',shadow:60,shadowSoft:0,shadowDepth:30,shadowLength:76,angle:138,elevation:35,ambient:89,key:174,vignette:20,tint:'#ffe6a3',bloom:15,contrast:107,saturation:117},
  fx:[
   ['glow-01',931,108,784,'#ffdbb0',70]
  ],
  cast:[
   {skin:'flamefrags',pose:'horizon',pitch:-6,roll:-2,rim:23,perspective:63,lensShift:2,rimWidth:5,glintColor:'#5e22ec',glintAmount:96,exposure:111,saturation:131,rimWrap:31,rimSoft:74,contrast:104,slim:true,
    angles:{body:[-3,-1,0],head:[-10,4,1],ra:[-17,-2,-1],la:[-6,21,4]},
    right:['golden_sword',{scale:74,pitch:-6,yaw:-18,roll:27,y:-0.1,z:0.8,shine:65,brightness:74,ownTint:true,tint:'#fc9c0b',x:0.1,glint:true}]},
   {skin:'manepear',pose:'frost',pitch:-15,glint:true,rim:139,perspective:43,lensShift:-19,rimWidth:9,glintColor:'#5f35e6',glintAmount:94,exposure:109,saturation:100,shadow:18,shieldPattern:'bars',shieldInk:'#ffffff',shield:'#ff8991',suit:'netherite',roll:0,glintWash:36,glintPhase:30,glintDetail:20,rimWrap:57,contrast:112,slim:true,
    angles:{head:[19,5,11],ra:[-17,3,-1],la:[-46,-2,-1],body:[5,-4,2]},
    right:['netherite_shovel',{scale:129,pitch:-21,yaw:-21,roll:-6,y:0.2,glint:true,shine:154,brightness:104,ownTint:true,tint:'#8005eb',x:-0.5,z:-0.4}],
    left:['shield',{scale:148,pitch:30,yaw:-25,roll:21,y:-0.7,z:-0.3,glint:true,brightness:119,x:0,shine:96}]},
  ]
 },
 // 落日校场
 W011:{
  light:{fill:'#ffdfff',cool:26,bounce:15,shadowMode:'round',shadowColor:'#090817',shadow:57,shadowSoft:0,shadowDepth:43,shadowLength:68,angle:179,elevation:50,ambient:85,key:187,saturation:110,contrast:108,tint:'#ffc5a8',bloom:14},
  fx:[
   ['glow-01',625,119,861,'#fff0ce',27]
  ],
  cast:[
   {skin:'wemmbu',pose:'horizon',pitch:23,roll:2,rim:72,perspective:85,lensShift:14,rimWidth:12,glintColor:'#6016fa',glintAmount:90,exposure:83,saturation:120,rimWrap:37,contrast:110,
    angles:{head:[6,4,8],ra:[-16,-7,-6],la:[-13,4,-7],body:[-4,0,3]},
    right:['mace',{scale:107,pitch:-3,yaw:6,roll:8,y:-0.7,z:-0.8,glint:true,shine:181,brightness:93,ownTint:true,tint:'#6307ef',x:0.2}]},
   {skin:'parrotx2',pose:'horizon',outer:false,pitch:23,roll:-1,rim:49,perspective:100,lensShift:-16,rimWidth:8,glintColor:'#6016fa',glintAmount:86,exposure:94,saturation:130,rimWrap:38,contrast:118,slim:true,
    angles:{head:[18,3,1],ra:[-19,-8,4],la:[-16,6,6],body:[-4,-6,-6]},
    left:['dragon_breath',{scale:149,pitch:9,yaw:-12,roll:-94,y:-1.6,z:-1.5,glint:true,shine:221,brightness:83,ownTint:true,tint:'#6501ff',x:-1.7}]},
   {skin:'spokeishere',pose:'horizon',pitch:23,roll:2,rim:51,perspective:100,lensShift:8,rimWidth:8,glintColor:'#6016fa',glintAmount:86,exposure:91,saturation:115,rimWrap:29,contrast:102,slim:true,
    angles:{head:[16,-3,1],ra:[-21,-3,-6],la:[-4,-6,-5],body:[-6,1,1]},
    right:['diamond_pickaxe',{scale:71,pitch:-5,yaw:54,roll:1,y:-0.5,z:-0.7}]},
   {skin:'flamefrags',pose:'horizon',pitch:22,roll:-2,rim:55,perspective:94,lensShift:-13,rimWidth:9,glintColor:'#6016fa',glintAmount:86,exposure:126,saturation:112,shieldPattern:'skull',shieldInk:'#ffbb75',shield:'#812347',rimWrap:41,contrast:113,slim:true,
    angles:{head:[8,1,-2],ra:[-14,5,-2],la:[-24,-2,4],body:[4,3,-1]},
    left:['shield',{scale:145,pitch:15,yaw:11,roll:30,y:1.6,z:0.04,glint:true,shine:60,brightness:107,x:-0.1}]},
  ]
 },
 // 山谷之巅
 J005:{
  light:{fill:'#a0c2f8',bounce:18,self:48,shadowMode:'contact',shadow:64,angle:145,elevation:47,ambient:62,key:132,saturation:105,tint:'#fff1e1',bloom:8,cool:51,contrast:106,source:'point',lightX:626,lightY:188,lightZ:-330,falloff:8,skyReflection:68},
  fx:[
   ['glow-01',632,275,711,'#fffdea',34]
  ],
  labels:[
   {id:'platform',x:616,y:504,width:89,azimuth:63,tilt:-23,brightness:155,convergence:6,rise:5,span:1,depth:1}
  ],
  cast:[
   {skin:'jaden_man',pose:'frost',pitch:-18,roll:-1,glint:true,rim:33,perspective:62,lensShift:-1,trim:'flow',trimColor:'lapis',glintColor:'#a527d3',glintAmount:109,glintPhase:45,exposure:149,saturation:104,shieldPattern:'text',shieldText:'HX',shieldInk:'#fffbff',onPillar:true,shield:'#2c23a8',suit:'netherite',glintWash:45,glintDetail:36,rimWidth:5,rimTint:true,rimColor:'#ffbfaf',rimSoft:80,rimWrap:37,contrast:115,
    angles:{head:[14,32,-4],body:[1,-4,4],ra:[-11,7,-5],la:[-10,14,6]},
    right:['mace',{scale:100,pitch:-11,yaw:-4,roll:2,y:0.13,z:1.05,glint:true,shine:144,brightness:112,x:0.25,ownTint:true,tint:'#4619bf'}],
    left:['shield',{scale:150,pitch:-2,yaw:-4,roll:21,y:-0.43,z:0,glint:true,shine:46,brightness:128,x:0.29}]},
   {skin:'steve',pose:'calm',outer:false,pitch:-14,roll:1,glint:true,rim:10,perspective:32,lensShift:-4,glintColor:'#7554c4',glintFaces:'edges',glintAmount:144,glintPhase:26,exposure:76,saturation:108,suit:'diamond',glintWash:65,glintDetail:20,rimWrap:23,
    angles:{head:[-21,2,1],body:[6,-8,2]}},
   {skin:'steve',pose:'calm',outer:false,pitch:-3,roll:-1.5,glint:true,rim:10,perspective:27,lensShift:3,glintColor:'#7554c4',glintFaces:'edges',glintAmount:147,glintPhase:26,exposure:80,saturation:105,suit:'diamond',glintWash:68,glintDetail:20,rimWrap:23,
    angles:{head:[-21,-3,-2],body:[1,0,0]}},
   {skin:'steve',pose:'calm',outer:false,pitch:-7,roll:-1,glint:true,rim:10,perspective:58,lensShift:-5,glintColor:'#7554c4',glintFaces:'edges',glintAmount:139,glintPhase:26,exposure:79,saturation:106,suit:'diamond',glintWash:68,glintDetail:20,rimWrap:23,contrast:101,
    angles:{head:[-24,1,-1],body:[-1,3,0]}},
   {skin:'steve',pose:'calm',outer:false,pitch:-7,roll:3,glint:true,rim:10,perspective:48,lensShift:9,glintColor:'#7554c4',glintFaces:'edges',glintAmount:135,glintPhase:26,exposure:73,saturation:108,suit:'diamond',glintWash:65,glintDetail:20,rimWrap:13,contrast:97,
    angles:{head:[-15,8,0],body:[8,4,-3]}},
  ]
 },
 // 灰堡前庭
 F015:{
  light:{shadowMode:'round',shadow:42,shadowSoft:1,shadowDepth:27,shadowLength:77,angle:-29,elevation:56,ambient:77,key:105,saturation:112,contrast:109,tint:'#fffaff',bloom:7,bounce:11,skyReflection:22,cool:38},
  cast:[
   {skin:'flamefrags',pose:'calm',perspective:18,lensShift:6,trim:'rib',glintColor:'#0042cf',glintAmount:124,saturation:108,shieldPattern:'crescent',shieldInk:'#ff69b9',shield:'#300d76',suit:'diamond',trims:{boots:{trim:'snout',trimColor:'#f2860c',glint:'off'}},roll:0,pitch:6,exposure:105,glintDetail:15,rimWrap:18,rim:41,rimWidth:4,contrast:108,slim:true,
    angles:{head:[-9,18,-1],body:[3,-2,0],ra:[-24,14,-6],la:[-32,9,10]},
    right:['diamond_sword',{pitch:-7,yaw:-24,y:-0.5,z:-0.3,glint:true,shine:105,brightness:123,ownTint:true,tint:'#012aff',scale:107,roll:9,x:0.4}],
    left:['shield',{pitch:-96,yaw:-10,roll:6,y:-0.67,z:0.38,glint:true,brightness:66,scale:119,x:0.18,shine:76,ownTint:true,tint:'#881469'}]},
   {skin:'theg0dofwar',pose:'walk',glint:true,perspective:30,lensShift:-3,glintColor:'#8623ff',glintAmount:119,glintPhase:31,exposure:91,saturation:132,shield:'#6d319a',shieldPattern:'plain',suit:'netherite',glintWash:56,pitch:5,roll:-2.5,glintDetail:36,rimWrap:32,rim:36,contrast:116,
    angles:{head:[-5,-12,3],body:[2,0,-2],rl:[43,1,-4],ll:[-49,3,3],ra:[-50,-17,-11],la:[-48,16,13]},
    right:['netherite_sword',{scale:113,pitch:-8,yaw:5,roll:-22,y:-0.6,z:0.1,glint:true,shine:119,brightness:142,ownTint:true,tint:'#6316bb',x:-1.1}],
    left:['shield',{scale:80,pitch:-14,yaw:-24,roll:-29,y:1.8,z:1.6,glint:true,shine:76,brightness:58,x:-0.2}]},
   {skin:'minutetech',pose:'walk',pitch:3,glint:true,perspective:33,lensShift:3,glintColor:'#8623ff',glintAmount:119,glintPhase:31,exposure:91,saturation:130,shield:'#b7a4d9',shieldPattern:'plain',suit:'netherite',glintWash:56,glintDetail:36,roll:1.5,rimWrap:32,rim:38,outer:true,contrast:114,slim:true,
    angles:{head:[6,3,3],body:[-2,-5,-1],rl:[-52,7,-2],ll:[44,2,-2],ra:[-117,-14,-17],la:[-32,21,21]},
    right:['netherite_sword',{scale:92,pitch:11,yaw:-27,roll:-32,y:1,z:1.5,glint:true,shine:119,brightness:142,ownTint:true,tint:'#6316bb',x:-0.3}],
    left:['shield',{scale:83,pitch:-1,yaw:1,roll:-42,x:0.2,z:0.9,glint:true,brightness:123,y:0.2}]},
   {skin:'lettucek',pose:'walk',pitch:8,roll:-2,glint:true,perspective:30,lensShift:-4,glintColor:'#8623ff',glintAmount:119,glintPhase:31,exposure:91,saturation:131,shield:'#6d319a',shieldPattern:'plain',suit:'netherite',glintWash:56,glintDetail:36,rimWrap:32,rim:36,contrast:119,slim:true,
    angles:{head:[-11,-29,0],body:[5,-2,0],rl:[40,-4,1],ll:[-47,-2,6],ra:[-52,-7,2],la:[-29,19,2]},
    right:['netherite_sword',{scale:111,pitch:-2,yaw:6,roll:12,y:-1.7,z:1.3,glint:true,shine:119,brightness:145,ownTint:true,tint:'#6316bb',x:-0.9}],
    left:['shield',{scale:128,pitch:-108,yaw:-64,roll:-28,y:0.6,z:0,glint:true,shine:76,brightness:78,x:-0.2}]},
   {skin:'sargelaw',pose:'walk',pitch:12,roll:0.5,glint:true,perspective:36,lensShift:2,glintColor:'#8623ff',glintAmount:119,glintPhase:31,exposure:94,saturation:120,shieldPattern:'squares',shield:'#d4b3d7',suit:'netherite',glintWash:56,glintDetail:36,rimWrap:32,rim:36,shieldInk:'#ef893d',contrast:121,
    angles:{head:[-12,9,2],body:[1,5,2],rl:[-46,1,-5],ll:[46,-1,6],ra:[-67,4,9],la:[-12,43,15]},
    right:['netherite_sword',{scale:75,pitch:-6,yaw:-22,roll:-5,z:1.1,glint:true,shine:119,brightness:142,ownTint:true,tint:'#6316bb',x:0.9,y:-1.8}],
    left:['shield',{scale:89,pitch:-85,yaw:-73,roll:-2,z:-0.1,glint:true,shine:62,brightness:88,x:1.2,y:-0.1}]},
  ]
 },
 // 樱林小队
 T024:{
  light:{shadowMode:'round',shadow:61,shadowSoft:1,shadowDepth:33,shadowLength:82,angle:-25,elevation:52,ambient:82,key:91,saturation:115,tint:'#fff8ec',bloom:5,contrast:109,skyReflection:9,cool:47},
  labels:[
   {id:'rank',x:-6,y:-65,width:257,bind:'hero'}
  ],
  cast:[
   {skin:'flowtives',pose:'calm',pitch:10,glint:true,perspective:40,lensShift:2,glintColor:'#b71bfc',glintAmount:113,exposure:103,saturation:113,suit:'netherite',glintWash:56,glintPhase:35,glintDetail:36,rimWrap:32,rim:43,roll:0,slim:false,rimColor:'#ffbbef',rimTint:true,contrast:111,
    angles:{head:[-9,26,0],body:[1,3,1],ra:[-26,34,-16],la:[-28,-24,1]},
    right:['netherite_sword',{scale:136,pitch:-11,yaw:-51,roll:10,y:0.68,z:-0.3,glint:true,shine:138,ownTint:true,tint:'#c311f0',x:1.06,brightness:127}],
    left:['totem_of_undying',{scale:99,pitch:11,yaw:-12,roll:-3,y:-0.66,z:1.23,glint:true,shine:158,ownTint:true,tint:'#fb0484',brightness:125,x:0.7}]},
   {skin:'derapchu',pose:'walk',pitch:1,perspective:48,lensShift:-5,glintColor:'#c014fe',glintAmount:122,exposure:112,saturation:120,shieldPattern:'vanilla',suit:'diamond',rimWrap:10,slim:true,roll:0.5,outer:true,contrast:108,
    angles:{head:[-1,-12,1],body:[4,2,0],rl:[41,7,1],ll:[-45,4,-2],ra:[-46,4,-6],la:[-26,7,21]},
    right:['diamond_sword',{scale:104,pitch:-13,yaw:11,roll:12,y:0.7,z:1,glint:true,shine:78,brightness:121,x:-0.2}],
    left:['shield',{scale:92,pitch:-60,yaw:-15,roll:-8,y:-0.8,z:-0.1,glint:true,shine:76,brightness:77}]},
   {skin:'derapchu',pose:'walk',pitch:5,roll:0,perspective:28,lensShift:9,glintColor:'#c014fe',glintAmount:102,exposure:118,saturation:120,suit:'diamond',rimWrap:9,slim:true,outer:true,contrast:105,
    angles:{head:[-7,-12,0],body:[4,1,0],rl:[-42,19,2],ll:[28,13,-1],ra:[-71,7,0],la:[-15,4,-1]},
    right:['bow',{scale:92,pitch:6,yaw:0,y:-0.1,z:1.4,shine:99,brightness:119,roll:-13,x:0.1}]},
   {skin:'manepear',pose:'walk',pitch:9,roll:0.5,perspective:25,lensShift:-1,glintColor:'#620dee',glintAmount:107,exposure:101,saturation:125,suit:'diamond',rimWrap:19,outer:true,glintWash:71,slim:false,contrast:106,
    angles:{head:[-7,-4,-7],body:[1,-1,0],rl:[45,-11,5],ll:[-42,-15,-4],ra:[-63,37,9],la:[-21,25,20]},
    right:['diamond_sword',{scale:112,pitch:4,yaw:9,roll:37,y:-0.44,z:0.7,glint:true,shine:139,brightness:126,x:1.3,ownTint:true,tint:'#2909ee'}],
    left:['shield',{scale:138,pitch:-104,yaw:-12,roll:111,y:0.5,z:-0.3,glint:true,shine:118,brightness:81,x:1.3,ownTint:true,tint:'#6626dd'}]},
   {skin:'flamefrags',pose:'walk',pitch:0,roll:0.5,perspective:37,lensShift:-1,glintColor:'#c014fe',glintAmount:107,exposure:110,saturation:131,suit:'diamond',rimWrap:12,outer:true,contrast:105,slim:true,
    angles:{head:[-8,1,-1],body:[4,8,2],rl:[-38,2,-2],ll:[50,5,-5],ra:[-44,5,-7],la:[-48,20,3]},
    right:['diamond_axe',{scale:117,pitch:19,yaw:-26,roll:0,y:0,z:1,glint:true,shine:55,brightness:109,x:0.08}],
    left:['shield',{scale:141,pitch:-83,yaw:7,roll:-52,y:0.4,z:0,glint:true,shine:136,brightness:97,x:-0.3,ownTint:true,tint:'#7827ff'}]},
  ]
 },
};
// Named cover poses reuse the same editable skeleton. Equipping a different
// skin, changing armor or choosing a pose never copies another player's gear.
const featured=[
 ['F001',0,'洞窟回望',120],['W034',0,'冰峰举盾',4],['P006',0,'城市远眺',113],
 ['S001',0,'高台领队',126],['F015',0,'并肩迎战',342],['T024',0,'榜首亮相',347],
 ['J005',0,'石柱俯视',350],['W011',0,'落日城墙',120],['W025',1,'双手展示',345],['F020',1,'侧身对峙',342],['F015',3,'迎面奔跑',33],['T024',3,'侧身起跑',47]
];
C.featuredPoses=featured.map(([ref,index,name,defaultYaw])=>{
 const shot=C.coverSetups[ref].cast[index],base=C.poseById[shot.pose];
 const id='cover-'+ref+'-'+index,yaw=shot.yaw??C.local.plates.find(p=>p.ref===ref)?.stands[index]?.[3]??defaultYaw;
 const angles={...base.angles,...shot.angles};
 return C.poseById[id]={id,name,ref,index,yaw,angles,group:'封面动作',shot};
});
C.poses.unshift(...C.featuredPoses);
})();
