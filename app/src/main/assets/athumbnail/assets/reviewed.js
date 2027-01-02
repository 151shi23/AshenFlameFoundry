/* Visual review of the 50 authored studies. Work in model and camera space
   so all objects still respond to poses, skin replacement and export. */
(()=>{
'use strict';
const C=window.CoverStudio;
C.reviewTemplate=s=>{
 const a=s.actors;
 // Preserve the measured framing when adjusting proportions. The old and
 // new projections differ most for wide angle shots and tight crops.
 const weight=({F056:.39,SH006:.28,SH030:.38,T016:.61,T005:.3,T031:.7,W011:.15,W034:.15,F015:.18,T024:.18,S034:.21,J028:.22,J006:.28,J005:.23,AC003:1})[s.ref]??.42;
 const blend=(old,n,w)=>Math.round((old+(n-old)*w)*1000)/1000;
 const merge=(obj,values,k=weight)=>{
  for(const [name,v] of Object.entries(values)){
   let w=k;
   if(['armWidth','headScale','brim','capHeight','brimHeight','hatColor','disperse','disperseReach'].includes(name))w=1;
   if(name==='scale'&&['T007','P048','SH030','J010','T024'].includes(s.ref))w=.84;
   if(name==='yaw'&&Math.abs(obj[name]-v)>180)w=1;
   obj[name]=Number.isFinite(v)&&Number.isFinite(obj[name])?blend(obj[name],v,w):v;
  }
 };
 function adjust(i,fields={},bones={},r={},l={}){
  const t=a[i];if(!t)return;
  merge(t,fields);
  const joints=C.actorAngles(t);
  for(const [key,angles] of Object.entries(bones))t.angles[key]=angles.map((n,j)=>blend(joints[key][j],n,Math.max(.24,weight)));
  merge(t.hands.right,r);merge(t.hands.left,l);
 }
 const props=(i,fields)=>merge(s.labels[i],fields);
 const crowd=fields=>{merge(s.army,fields,.26);for(const k of ['rows','columns','blockCols','blockRows'])if(k in fields)s.army[k]=Math.round(s.army[k])};
 const light=(i,fields)=>merge(s.fx[i],fields,.55);
 switch(s.ref){
 case 'DO005':
  // 冰川背景，水晶、冰雾与选手分层。
  Object.assign(a[0],{angles:{head:[22.29,-8.2,-8.61],body:[-8.72,13.41,5.7],ra:[-26.69,-6.95,17.32],la:[-31,2,17],rl:[28,8,-20],ll:[-46,-12,18]},yaw:24.84,pitch:-14.93,roll:-2.51,x:284.21,y:989.9,size:874.74,rim:75,headScale:99.23,perspective:25.27,lensShift:0.49,rimColor:'#ff8190',exposure:109,faceExposure:127,contrast:114,saturation:123,offsets:{head:[0.28,-0.07,-0.11],ra:[0.58,0.55,1.01],la:[-0.68,0.05,0.64]}});
  Object.assign(a[0].hands.right,{scale:108,pitch:-9.04,yaw:2.97,roll:-34.09,x:-1.2,y:1.84,z:1.64,halo:38,tip:70,twist:-14.07,brightness:96,crystalPhase:17});
  Object.assign(a[0].hands.left,{twist:39});
  Object.assign(a[1],{angles:{ra:[-103.64,-8.75,-18],la:[-81.94,9.71,0.2],head:[-19.1,-0.38,3.03],body:[12.75,11.03,0.14],rl:[-13,0,-4],ll:[26,0,13]},yaw:349.19,pitch:13.61,roll:0.71,x:1008.51,y:982.17,size:794.42,rim:73,headScale:104.66,eyeGlow:153,perspective:41.81,lensShift:-1,rimColor:'#78fffc',exposure:113,faceExposure:139,contrast:104,saturation:110,shieldPattern:'gem',shieldInk:'#e4a853',offsets:{head:[-0.12,0.06,0],ra:[0.42,0.42,0.21],la:[0.53,0.11,0.01]},shield:'#054349'});
  Object.assign(a[1].hands.right,{scale:76.16,pitch:-24.78,yaw:-19.16,roll:71.44,x:-1.17,y:-0.51,z:0.53,shine:79,halo:79,depth:106,facet:72,tip:73,twist:2,brightness:128});
  Object.assign(a[1].hands.left,{scale:96.68,pitch:4.42,yaw:-31.21,roll:-23.97,x:-1.23,y:1.87,z:0.86,shieldHeight:53.73,twist:7.25,brightness:99});
  Object.assign(s.labels[0],{x:20,y:-57,width:299});
  Object.assign(s.labels[1],{x:-9,width:261});
  Object.assign(s.labels[2],{x:526,y:692,width:162,opacity:62,exposure:199});
  Object.assign(s.labels[3],{x:28,y:680,width:162,opacity:62,exposure:199});
  Object.assign(s.labels[4],{x:-6,y:391,width:162,opacity:62,exposure:199});
  Object.assign(s.labels[5],{x:65,y:169,width:162,opacity:62,exposure:199});
  Object.assign(s.labels[6],{x:541,y:192,width:162,opacity:62,exposure:199});
  Object.assign(s.labels[7],{x:593,y:377,width:162,opacity:62,exposure:199});
  Object.assign(s.fx[0],{x:431,y:458,width:226,opacity:54});
  Object.assign(s.fx[1],{x:526,y:692,width:356,opacity:90});
  Object.assign(s.fx[2],{x:28,y:680,width:356,opacity:90});
  Object.assign(s.fx[3],{x:-6,y:391,width:356,opacity:90});
  Object.assign(s.fx[4],{x:65,y:169,width:356,opacity:90});
  Object.assign(s.fx[5],{x:541,y:192,width:356,opacity:90});
  Object.assign(s.fx[6],{x:593,y:377,width:356,opacity:90});
  Object.assign(s.fx[7],{color:'#9ffff8',x:976,y:333,width:490,opacity:83});
  Object.assign(s.fx[8],{x:1027,y:326,width:791,opacity:100});
  s.fx.push(C.fxLayer('air-02',{x:992,y:665,width:755,color:'#87cdff',opacity:63,angle:0,behind:false}));
  s.fx.push(C.fxLayer('glow-01',{x:1042,y:512,width:398,color:'#2bcbee',opacity:43,angle:0,behind:false}));
  s.fx.push(C.fxLayer('air-02',{x:205,y:592,width:630,color:'#ae0034',opacity:59,angle:0,behind:false}));
  s.fx.push(C.fxLayer('air-02',{x:1035,y:487,width:572,color:'#2dccff',opacity:54,angle:0,behind:false}));
  Object.assign(s.light,{ambient:89,key:59,vignette:21,contrast:104,bloom:33});
  Object.assign(s.duel,{style:'glacier',left:'#830419',right:'#208ba7',width:21,tint:84,sparks:24,haze:37});
  break;
 case 'DO017':
  // 红墙和紫色殿堂，右手水晶与远处光晕独立。
  Object.assign(a[0],{angles:{ra:[-45.8,43.84,-11.98],la:[-8,17,-7],body:[-6.79,-0.81,-7.54],head:[16.47,-21.47,6.06],rl:[-31,0,-15],ll:[16,3,12]},yaw:25.94,pitch:-4.28,roll:0.5,x:301.16,y:924.87,size:762.1,rim:71,headScale:105.84,perspective:52.69,lensShift:2.13,rimColor:'#ff9e91',exposure:71,faceExposure:118,contrast:112,saturation:105,offsets:{head:[-0.48,-0.58,-0.32],ra:[0.54,-1.26,0.08],la:[-1.3,-0.25,-1.6]}});
  Object.assign(a[0].hands.right,{scale:126.62,pitch:-34.22,yaw:5.82,roll:43.12,x:-0.44,y:0.94,z:1.34,shine:92,halo:57,depth:113,facet:21,edgeLight:87,gradient:82,endTint:'#89e7ff',profileWidth:51,tip:102,armWidth:96,twist:45,brightness:94,tint:'#8255e1'});
  Object.assign(a[0].hands.left,{twist:3.02});
  Object.assign(a[1],{angles:{ra:[-67.08,6.12,26.04],la:[-53,3,30],head:[-12.07,-6.21,2.07],body:[3.48,1.4,-8.51],rl:[-54,-5,-14],ll:[38,6,12]},yaw:345.27,pitch:3.96,roll:5.44,x:957.38,y:852.08,size:691.56,rim:69,headScale:104.14,uniformColor:'#1a1b2a',perspective:38.35,lensShift:0.35,rimWidth:8.2,rimSoft:91,rimColor:'#de9bd6',exposure:103,faceExposure:119,saturation:84,offsets:{head:[0.27,-0.05,-0.02],ra:[-1.73,-0.19,0.44],la:[0.3,-0.48,0.04]}});
  Object.assign(a[1].hands.right,{scale:101,pitch:1.92,yaw:31.6,roll:54.18,x:-0.41,y:0.21,z:1.57,halo:15,twist:12.65,brightness:70,crystalPhase:35.06});
  Object.assign(a[1].hands.left,{twist:-6.15});
  Object.assign(s.labels[0],{x:2,y:-77,width:224});
  Object.assign(s.labels[1],{x:-10,y:-69,width:349});
  Object.assign(s.labels[2],{x:1182,y:564,width:147,opacity:49,exposure:197});
  Object.assign(s.labels[3],{x:762,y:533,width:147,opacity:49,exposure:197});
  Object.assign(s.labels[4],{x:696,y:340,width:147,opacity:49,exposure:197});
  Object.assign(s.labels[5],{x:746,y:134,width:147,opacity:49,exposure:197});
  Object.assign(s.labels[6],{x:1214,y:126,width:147,opacity:49,exposure:197});
  Object.assign(s.labels[7],{x:1261,y:337,width:147,opacity:49,exposure:197});
  Object.assign(s.fx[0],{opacity:42});
  Object.assign(s.fx[1],{color:'#6bc8ff',opacity:53});
  Object.assign(s.fx[2],{x:788,y:416,width:252,opacity:19});
  Object.assign(s.fx[3],{x:1182,y:564,width:359,opacity:97});
  Object.assign(s.fx[4],{x:762,y:533,width:359,opacity:85});
  Object.assign(s.fx[5],{x:696,y:340,width:359,opacity:97});
  Object.assign(s.fx[6],{x:746,y:134,width:359,opacity:97});
  Object.assign(s.fx[7],{x:1214,y:126,width:359,opacity:80});
  Object.assign(s.fx[8],{x:1261,y:337,width:359,opacity:97});
  Object.assign(s.fx[9],{y:659,width:793,opacity:33});
  Object.assign(s.fx[10],{opacity:31});
  Object.assign(s.fx[11],{x:421,y:342,width:325,opacity:66,amount:32});
  s.fx.push(C.fxLayer('glow-26',{x:454,y:289,width:461,color:'#cedaff',opacity:95,angle:-55,behind:false}));
  s.fx.push(C.fxLayer('air-02',{x:357,y:671,width:698,color:'#da2920',opacity:57,angle:0,behind:false}));
  s.fx.push(C.fxLayer('glow-01',{x:413,y:422,width:370,color:'#12bafe',opacity:53,angle:0,behind:false}));
  Object.assign(s.light,{ambient:87,key:56,vignette:23,contrast:106,bloom:34});
  Object.assign(s.duel,{style:'hall',left:'#9b140d',right:'#583780',width:23,angle:16,tint:76,sparks:19,haze:59});
  break;
 case 'F056':
  // 左侧越过白线，右侧斜持木盾，盾面避开袖口。
  Object.assign(a[0],{angles:{body:[5.73,-9.7,7.05],head:[-10.45,2.99,-12.02],ra:[-68.36,24.59,-23.16],la:[-9.49,8.51,-2.63],rl:[-46,-10,-32],ll:[23,6,28]},yaw:17.5,pitch:8.85,roll:-4.48,x:233.82,y:850.99,size:731.22,right:'item/iron_sword',rim:51,headScale:116,brimDepth:1,perspective:6,lensShift:0.12,rimColor:'#ff9a45',exposure:139,faceExposure:137,contrast:99,saturation:101,offsets:{ra:[0.75,1.49,1.1],head:[-0.31,-0.71,-0.08],la:[-1.09,-0.35,-2.31]}});
  Object.assign(a[0].hands.right,{scale:144.26,pitch:26.3,yaw:10.24,roll:66.85,x:0.64,y:0.12,z:1.39,shine:142,halo:70,depth:78,facet:15,edgeLight:86,gradient:98,endTint:'#ffb109',profileWidth:55,tip:110,armWidth:116,twist:33,brightness:140,tint:'#bd9b80'});
  Object.assign(a[0].hands.left,{twist:4.18});
  Object.assign(a[1],{angles:{body:[-0.78,2.35,10.65],head:[9.44,11.8,-5.91],la:[-67.96,-0.37,25.17],ra:[-105.15,-21.61,46.25],ll:[-46,0,51],rl:[32,0,39]},yaw:334.04,pitch:5.03,roll:6.18,x:908.27,y:891.52,size:805.75,rim:39,headScale:90.9,perspective:68.07,lensShift:3.27,rimWidth:4.5,rimColor:'#ffb880',exposure:92,faceExposure:131,contrast:105,saturation:96,shieldPattern:'wood',offsets:{la:[-3,-1.88,1.1],ra:[-0.3,-0.59,-0.61],head:[-0.82,0.47,-0.63],ll:[-0.3,-0.6,0.12]},shield:'#772117'});
  Object.assign(a[1].hands.right,{scale:131.16,pitch:92.72,yaw:39.82,roll:62.19,y:-0.39,z:-0.56,shine:45,halo:24,depth:57,facet:-46,edgeLight:62,gradient:99,endTint:'#fff5d9',tip:37,armWidth:86,twist:-72,brightness:128,tint:'#352125'});
  Object.assign(a[1].hands.left,{scale:89.5,pitch:165.22,yaw:-99.64,roll:-263.49,x:1.13,y:-2.4,z:1.07,profileWidth:81,shieldHeight:75.48,armWidth:91,twist:19.35,brightness:55});
  Object.assign(s.labels[0],{x:-4,y:-26});
  Object.assign(s.labels[1],{x:-11,y:-16,width:404});
  Object.assign(s.fx[0],{x:494,y:338,width:287,opacity:75});
  Object.assign(s.fx[1],{x:305,y:423,width:245,opacity:80,angle:12});
  Object.assign(s.fx[2],{y:705,opacity:67});
  Object.assign(s.fx[3],{color:'#b91428',x:1039,y:658,width:890,opacity:73});
  Object.assign(s.fx[4],{x:907,y:315,width:345,opacity:85});
  s.fx.push(C.fxLayer('air-02',{x:1076,y:697,width:985,color:'#ed1a3c',opacity:86,angle:0,behind:false}));
  s.fx.push(C.fxLayer('air-02',{x:232,y:723,width:752,color:'#ff6508',opacity:84,angle:0,behind:false}));
  s.fx.push(C.fxLayer('glow-25',{x:418,y:383,width:392,color:'#ffb50d',opacity:61,angle:-19,behind:false}));
  s.fx.push(C.fxLayer('glow-26',{x:855,y:289,width:317,color:'#ff9063',opacity:71,angle:26,behind:false}));
  Object.assign(s.light,{ambient:89,key:83,vignette:11,contrast:101,bloom:20});
  Object.assign(s.duel,{cross:'left',style:'embers',left:'#f55905',right:'#952b36',tint:69,sparks:39,haze:90});
  break;
 case 'SH006':
  // 左右手各自握持，披风跟随转身，在两侧留出光效的位置。
  Object.assign(a[0],{angles:{head:[5.34,-13.33,-2.05],ra:[-51.58,17.05,-31.47],la:[13,-2,2],body:[5.03,5.3,1.77],rl:[22,3,-23],ll:[-39,-4,2]},yaw:23.05,pitch:0.09,roll:2.01,x:256.35,y:941.43,size:829.56,rim:68,headScale:100.6,cape:'solid',capeLift:98,capeSwing:-61,capeCurve:38,capeText:'',capeColor:'#1d0309',capeInk:'#b10a19',perspective:31.86,lensShift:-0.31,rotation:1.3,rimColor:'#ff3831',exposure:124,faceExposure:113,contrast:112,saturation:129,offsets:{ra:[-0.32,-0.69,-0.04],head:[0.25,-0.45,0.11],la:[-1,-1,-2.4]},lowerShade:26});
  Object.assign(a[0].hands.right,{scale:148.74,pitch:-1.7,yaw:-3.96,roll:38.03,x:-0.38,y:0.61,z:1.18,shine:91,halo:55,depth:106,facet:-36,edgeLight:62,gradient:99,endTint:'#ff9f2a',profileWidth:48,tip:64,armWidth:116,twist:7,brightness:73,tint:'#882a14'});
  Object.assign(a[0].hands.left,{twist:10.98});
  Object.assign(a[1],{angles:{head:[13.98,21.43,3.15],ra:[-45.24,-6.37,-5.89],la:[-17,-9,-3],body:[-5.09,-4.13,-0.15],rl:[-31,1,-5],ll:[43,0,9]},yaw:347.63,pitch:-1.67,roll:-2.6,x:994.84,y:956.86,size:827.53,left:'item/netherite_sword',rim:39,headScale:102.16,cape:'solid',capeLift:96,capeSwing:-44,capeCurve:51,capeText:'',capeColor:'#2e1a45',capeInk:'#738aff',perspective:38.31,lensShift:-1.19,rotation:-1.3,rimColor:'#76dfff',exposure:94,faceExposure:121,saturation:127,offsets:{ra:[-1.56,0.01,2.9],head:[-0.57,0.26,-0.09],la:[-0.34,-0.19,-0.12]}});
  Object.assign(a[1].hands.right,{scale:106.9,pitch:55.12,yaw:15.09,roll:69.05,x:0.99,y:-1.23,z:-0.56,shine:91,halo:34,depth:90,facet:-25,edgeLight:56,gradient:97,endTint:'#79ebff',profileWidth:47,tip:78,twist:-33,brightness:81,tint:'#532498'});
  Object.assign(a[1].hands.left,{scale:82,pitch:-15.95,yaw:-36.46,roll:124,x:0.54,y:0.71,z:-0.94,glint:true,shine:95,halo:10,depth:91,facet:18,gradient:77,endTint:'#1e5970',profileWidth:53,twist:-31,brightness:88,ownTint:true,tint:'#51209a'});
  Object.assign(s.labels[0],{x:-2,y:-32});
  Object.assign(s.labels[1],{x:13,y:-38});
  Object.assign(s.fx[2],{x:883,y:473,width:181,opacity:37});
  Object.assign(s.fx[4],{x:1042,y:615,opacity:34});
  Object.assign(s.fx[6],{x:876,y:457,width:307,opacity:43});
  s.fx.push(C.fxLayer('glow-25',{x:522,y:346,width:491,color:'#ff9f29',opacity:76,angle:-27,behind:false}));
  s.fx.push(C.fxLayer('glow-26',{x:923,y:462,width:372,color:'#7af5ff',opacity:73,angle:8,behind:false}));
  Object.assign(s.light,{vignette:19,contrast:103,bloom:14});
  Object.assign(s.duel,{cross:'left',style:'frost',left:'#951518',right:'#14749a',center:50.2,tint:71,haze:18});
  break;
 case 'SH030':
  // 左侧收窄剪影，右侧露出斧面。清掉重复的泛光层，保留火花与盾牌。
  Object.assign(a[0],{headOverlay:'sharpnessyt',angles:{body:[11.69,-14.16,3.73],head:[-20.81,0.09,-4.29],ra:[-87,6.2,-47],la:[-13.76,-4.93,6.01],rl:[13,0,-6],ll:[-24,0,1]},yaw:28.64,pitch:14.22,roll:-2.31,x:236.44,y:922.56,size:868.57,left:'item/shield',rim:80,headScale:90,perspective:45.99,lensShift:0.65,rimColor:'#ffeb96',exposure:72,faceExposure:191,saturation:138,shieldPattern:'plain',offsets:{la:[-2.18,-0.75,-1.36],head:[-0.28,-1.17,0.28],ra:[1.43,0.8,0.74]},shield:'#270d17'});
  Object.assign(a[0].hands.right,{scale:109.21,pitch:15.54,yaw:-27.45,roll:22.66,x:-0.06,y:0.33,z:1.41,shine:221,halo:82,depth:45,facet:10,edgeLight:100,gradient:72,endTint:'#fff6ea',profileWidth:40,armWidth:96,twist:4,brightness:253,tint:'#fff4cd'});
  Object.assign(a[0].hands.left,{auto:false,scale:64,pitch:41.26,yaw:-88.13,roll:-152.27,x:1.59,y:1.31,z:-0.58,shieldHeight:80.02,twist:2,brightness:17,brace:true});
  Object.assign(a[1],{angles:{head:[21.92,5.38,2.94],body:[-14.68,-3.19,-4.51],ra:[-3.72,29.45,-0.93],la:[-26.31,9.02,7.85],rl:[-24,3,-9],ll:[38,0,9]},yaw:350.13,pitch:-13.99,roll:1.87,x:975.57,y:930.16,size:829.22,rim:71,headScale:105.54,perspective:49.55,lensShift:-1.21,rotation:-1.12,rimColor:'#93edff',exposure:96,faceExposure:131,saturation:121,offsets:{ra:[0.03,0.82,1.11],la:[-0.1,0.07,-1.64],head:[-0.28,-0.2,0.02]}});
  Object.assign(a[1].hands.right,{scale:93.24,pitch:-50.28,yaw:24.13,roll:138.32,x:-1.44,y:-0.28,z:0.17,shine:126,halo:59,depth:95,facet:13,profileWidth:94,twist:-38,brightness:144});
  Object.assign(a[1].hands.left,{scale:122.27,pitch:-79.23,yaw:-25.54,roll:-24.87,x:-3.83,y:-2.72,z:0.14,shieldHeight:88.71,twist:8.25,brightness:105});
  Object.assign(s.labels[0],{x:42,y:-31});
  Object.assign(s.labels[1],{x:-15,y:-69});
  Object.assign(s.fx[0],{opacity:65});
  Object.assign(s.fx[3],{color:'#ffe7a2',width:334,opacity:61});
  Object.assign(s.fx[7],{x:667,y:462,width:314,opacity:74});
  Object.assign(s.fx[8],{x:431,y:315,width:431,opacity:89,particleSize:124,amount:53});
  Object.assign(s.fx[10],{x:1024,y:499,width:333,opacity:39});
  Object.assign(s.fx[19],{x:1132,y:479,width:229,opacity:39});
  s.fx=s.fx.filter((_,i)=>![2,5,6,9,11,14,17,18].includes(i));
  Object.assign(s.duel,{style:'storm',left:'#e82430',right:'#176792',width:26,center:46.4,tint:67,sparks:25,haze:91});
  break;
 case 'T016':
  // 两人迈步，披风避开脸和物品。前后两把斧子各自保留角度和颜色。
  Object.assign(a[0],{pose:'run',angles:{body:[1,-7,1],head:[9.29,3.49,-3.15],ra:[-38.7,-20.58,-15.84],la:[-16,-1,2],rl:[43,1,-4],ll:[-50,2,8]},yaw:22.33,pitch:1.63,roll:3.95,x:344,y:906.52,size:813.13,rim:23,headScale:106.41,uniform:true,uniformColor:'#fffaff',brim:0.62,capHeight:3.92,brimHeight:4.64,brimDepth:1.1,hatColor:'#ffffff',cape:'solid',capeLift:100,capeSwing:-49,capeCurve:61,capeText:'',capeColor:'#29150f',perspective:14.67,lensShift:0.03,rotation:-0.47,rimColor:'#ffd5ab',exposure:107,faceExposure:119,contrast:103,saturation:103,offsets:{ra:[0.09,-0.2,-0.66],head:[0.28,0,0.13],la:[0.26,-0.96,0.05]}});
  Object.assign(a[0].hands.right,{scale:157,pitch:26.61,yaw:54.21,roll:62.79,x:1.34,y:-0.25,z:1.44,shine:111,halo:29,depth:113,facet:8,gradient:84,endTint:'#ff67fd',profileWidth:60,tip:83,armWidth:114,twist:16,brightness:161,tint:'#6409a7'});
  Object.assign(a[0].hands.left,{scale:111,pitch:-170,yaw:166,roll:3,x:0.42,y:-1.17,z:0.39,depth:127,twist:-11.2,brightness:150});
  Object.assign(a[1],{pose:'run',angles:{body:[3.05,5.15,0.76],head:[-0.3,1.41,2.12],ra:[-44,10,4],la:[-72,12,20],rl:[-36,2,-8],ll:[45,-3,8]},yaw:342.98,pitch:8.01,roll:0.21,x:931.47,y:970.08,size:879.96,right:'item/netherite_axe',left:'item/golden_axe',rim:59,headScale:94.99,cape:'solid',capeLift:91,capeSwing:7,capeCurve:61,capeText:'',capeColor:'#250e39',perspective:26.6,lensShift:-0.3,rotation:-2.25,rimWidth:4.7,rimColor:'#ffcbfd',exposure:91,faceExposure:115,saturation:125,offsets:{la:[-0.36,-0.21,1.23],head:[0.28,-0.53,-0.13],ra:[1.62,-0.93,0.4]}});
  Object.assign(a[1].hands.right,{scale:95,pitch:-48.79,yaw:2.63,roll:124.32,x:-1.76,y:-0.27,z:1.34,glint:true,shine:146,halo:6,depth:148,facet:36,twist:-2,brightness:88,ownTint:true,tint:'#d7000d'});
  Object.assign(a[1].hands.left,{scale:95,pitch:87.56,yaw:58.77,roll:-115.4,x:-1.6,y:0.43,z:1.34,shine:111,halo:12,depth:106,facet:-29,profileWidth:100,tip:0,armWidth:108,twist:18,brightness:102,tint:'#ca8332'});
  Object.assign(s.fx[0],{x:507,y:355,opacity:74});
  Object.assign(s.fx[1],{x:935,y:450,width:271,opacity:61});
  Object.assign(s.fx[2],{color:'#e4c9fa',y:92,opacity:71});
  Object.assign(s.fx[4],{x:30,y:-11,width:360,opacity:72});
  Object.assign(s.fx[5],{width:309,opacity:47});
  Object.assign(s.fx[7],{x:59,y:-3,opacity:41});
  Object.assign(s.fx[8],{opacity:12});
  s.fx.push(C.fxLayer('air-02',{x:378,y:691,width:721,color:'#ca4133',opacity:44,angle:0,behind:false}));
  Object.assign(s.light,{contrast:103,bloom:16});
  s.fx=s.fx.filter((_,i)=>![6].includes(i));
  Object.assign(s.duel,{cross:'left',style:'nebula',left:'#bf7a07',right:'#462861',width:22,center:49.5,angle:-14.4,tint:68,sparks:45,haze:16});
  break;
 case 'P001':
  // 两侧特写向中间交锋，两队向道路中央冲刺。
  Object.assign(a[0],{angles:{body:[-1,1,0],head:[6,-14,-4],ra:[-56.59,11.21,6.16],la:[28,1,1],rl:[9,0,-2],ll:[-21,0,-6]},pitch:-16.6,roll:0.48,x:193.45,y:1205.43,size:1094,rim:5,headScale:99,perspective:48,glintAmount:50,trimLight:49,exposure:81,faceExposure:122,saturation:116,offsets:{ra:[-2.9,-0.64,0.25]}});
  Object.assign(a[0].hands.right,{scale:86.17,pitch:0.26,yaw:-1.95,roll:15.68,x:-0.12,y:-0.14,z:0.85,shine:53,halo:11,depth:99,facet:-1,gradient:50,profileWidth:106,tip:97,armWidth:104,twist:-16,brightness:104});
  Object.assign(a[1],{angles:{body:[-3,-7,0],head:[5,-6,-1],ra:[-51.73,10.11,21.65],la:[1,0,2],rl:[9,0,-2],ll:[-18,0,1]},yaw:281,pitch:-17.9,roll:-0.28,x:1044.42,y:1214.31,size:1091,rim:5,headScale:103,glintAmount:48,trimLight:58,exposure:74,faceExposure:85,saturation:116,offsets:{ra:[-2.66,0.26,0.05]}});
  Object.assign(a[1].hands.right,{scale:85.72,pitch:-2.95,yaw:-20.31,roll:5.59,x:-0.01,y:-0.34,z:0.68,shine:56,halo:9,depth:97,facet:-3,gradient:49,profileWidth:99,tip:93,armWidth:104,twist:-14.66,brightness:106});
  Object.assign(s.fx[0],{color:'#ff632b',width:305,opacity:97});
  Object.assign(s.fx[1],{width:210,opacity:99});
  Object.assign(s.fx[2],{color:'#eb452c',width:179,opacity:38});
  Object.assign(s.fx[3],{width:99,opacity:28});
  Object.assign(s.fx[4],{x:1253,y:695,width:483,opacity:82});
  Object.assign(s.fx[5],{width:103,opacity:27});
  Object.assign(s.light,{specular:23,lightX:641,lightY:126,ambient:71,key:106,contrast:111});
  Object.assign(s.army,{x:645,y:570,bottom:647,top:570,rows:53,columns:15,size:173,bank:119,glintAmount:82,lowerShade:32,saturation:114,fade:12,spread:86,variation:0});
  break;
 case 'T005':
  // 前景从右下探入，后景角色伸手，盾沿留在近景手臂后方。
  Object.assign(a[0],{headOverlay:'none',angles:{body:[26,10,-4.8],head:[-19,-1,4.6],la:[-10.94,-11.69,69.27],ra:[47,1,11],rl:[54,2,-6],ll:[-30,12,2]},yaw:227.12,pitch:9.7,roll:-4.4,x:1096.64,y:951.57,size:962,rim:18,headScale:105.2,capHeight:4.05,brimHeight:4.68,brimDepth:0.96,perspective:89,lensShift:9.3,rotation:0.84,rimColor:'#bbf1ff',exposure:102,faceExposure:105,contrast:105,saturation:94,offsets:{la:[4.52,-2.94,-6],ra:[0.15,0,2.44],head:[0.28,-0.26,0.28],rl:[-0.28,0.58,0.26],ll:[0.52,0.7,0.26]}});
  Object.assign(a[0].hands.right,{armWidth:90,twist:19});
  Object.assign(a[0].hands.left,{scale:70.24,pitch:-128,yaw:73.97,roll:-144.63,x:1.78,y:-0.05,z:2.2,shine:146,halo:26,depth:145,facet:20,edgeLight:84,gradient:22,endTint:'#fc30f8',profileWidth:129,tip:105,armWidth:119.66,twist:-25.21,brightness:187,tint:'#1b8ee9'});
  Object.assign(a[1],{angles:{body:[5.93,-20.07,1.99],head:[-8.37,15.13,3.4],ra:[-22,-14.96,-59.85],la:[-27.7,-10.64,8.19],rl:[21,0.33,0.22],ll:[-40.57,0.72,-2.14]},yaw:18.61,pitch:11.53,roll:-0.46,x:459.83,y:586.68,size:512.3,rim:11,headScale:106.58,perspective:48.58,lensShift:0.87,rotation:-1.26,rimColor:'#fffcea',exposure:113,faceExposure:103,contrast:102,saturation:101,offsets:{ra:[0.82,0.32,-0.4],la:[0.54,1.3,0.27],head:[-0.21,0.02,0.11]}});
  Object.assign(a[1].hands.right,{scale:114.29,pitch:-43.93,yaw:62.27,roll:140.85,x:0.05,y:-1.46,z:0.6,shine:137,halo:29,depth:117,facet:-9,edgeLight:68,gradient:40,endTint:'#e01dff',profileWidth:97,tip:94,twist:42,brightness:168,tint:'#0a4ac0'});
  Object.assign(a[1].hands.left,{scale:147,pitch:-62.47,yaw:-34.66,roll:-0.86,x:2.03,y:-0.8,z:1.91,shieldHeight:82.65,twist:20.19,brightness:120});
  Object.assign(s.fx[0],{x:81,y:113,width:265,opacity:51});
  Object.assign(s.fx[1],{opacity:57});
  Object.assign(s.fx[3],{x:-57,y:-16,width:296,opacity:69});
  Object.assign(s.fx[4],{color:'#b760ff',x:224,y:458,width:346,opacity:37});
  Object.assign(s.fx[12],{x:-141,y:-82,width:493,opacity:64});
  Object.assign(s.fx[13],{x:-138,y:-58,width:520,opacity:53});
  Object.assign(s.fx[14],{x:196,y:451,width:304,opacity:39});
  Object.assign(s.fx[15],{x:-1,y:14,opacity:82});
  s.fx=s.fx.filter((_,i)=>![5,6,8,10,11].includes(i));
  break;
 case 'T028':
  // 近景跨步，空中角色反向抬腿，露出另一手的金苹果。
  Object.assign(a[0],{angles:{ra:[-81.74,-17.7,15.61],rl:[40,-30,-9],ll:[-36,-27,-3],head:[-9.86,-1.46,6.86],body:[5.07,17.67,-3.9],la:[37.94,6.76,7.29]},yaw:114.45,pitch:-4.85,roll:0.8,x:268.97,y:716.64,size:634.93,rim:8,headScale:100.47,uniform:true,uniformColor:'#fafbff',brimHeight:4.88,brimDepth:1.18,helmetBand:true,hatColor:'#d5e4e8',capeLift:32.4,capeSwing:-4,perspective:73.39,lensShift:14.58,rimColor:'#bcf8ff',contrast:98,saturation:96,offsets:{ra:[0.29,0.93,0.37],head:[-0.22,0.28,-0.45],la:[0.14,0.09,0.43],rl:[0,0.16,0.2],ll:[0,0.34,0.13]}});
  Object.assign(a[0].hands.right,{scale:107.25,pitch:2.21,yaw:-31.14,roll:-28.98,x:0.38,y:0.56,z:0.09,shine:94,depth:96,facet:12,edgeLight:44,profileWidth:87,twist:4,brightness:120});
  Object.assign(a[0].hands.left,{scale:114,pitch:-34,yaw:51,roll:32,x:0.1,y:-2.24,z:1.07,depth:92,twist:42.36,brightness:78});
  Object.assign(a[1],{angles:{body:[0.33,4.46,-0.5],head:[9.35,8.1,1.18],ra:[-91.27,1.43,3.2],la:[39.85,-9.27,2.21],rl:[38.32,2.04,0.93],ll:[-50.59,-5.21,8.17]},yaw:329.38,pitch:-5.22,roll:2.35,x:1001.67,y:548.18,size:505.43,rim:19,headScale:99.94,perspective:61.43,lensShift:-3.93,rimColor:'#d7fcff',exposure:99,faceExposure:144,saturation:89,offsets:{ra:[-1.08,0.19,-0.04],ll:[0.18,0.45,0.93],head:[0.02,0.15,-0.13],la:[1.06,0.68,-0.7],rl:[-0.03,0.56,-0.35]},visor:31});
  Object.assign(a[1].hands.right,{scale:80.89,pitch:-42.74,yaw:11.24,roll:101.95,x:-0.26,y:-0.94,z:1.3,depth:95,facet:-11,profileWidth:71,twist:-29.35,brightness:113});
  Object.assign(a[1].hands.left,{scale:102,pitch:-3,yaw:42,roll:-3,x:-0.74,y:-1.87,z:1.88,depth:108,twist:-15.33,brightness:93});
  Object.assign(s.fx[0],{x:1238,y:46});
  Object.assign(s.light,{angle:53,ambient:76,key:93,vignette:12,saturation:96,contrast:109,bloom:6});
  Object.assign(s.background,{brightness:104,blur:1.92,saturation:97});
  break;
 case 'T034':
  // 迈步时臂腿交错，水晶悬在黑曜石上方，跃起角色的影子留在草地。
  Object.assign(a[0],{headOverlay:'none',angles:{ra:[-61.23,4.78,0.76],la:[56,-3,-4],head:[10,0,-1],body:[1.28,-4,0],rl:[-40,0,-0.5],ll:[43,1,-1]},yaw:122.45,pitch:-8.06,roll:0.3,x:250.12,y:669.39,size:645,rim:22,headScale:101,uniformColor:'#fffcf9',brim:0.35,capHeight:4.54,brimHeight:4.32,brimDepth:0.87,perspective:30.19,lensShift:2.07,exposure:99,faceExposure:154,contrast:88,saturation:94,shadow:40,shadowShift:27,offsets:{head:[-0.02,0.28,-0.23],ra:[-0.07,0.09,-0.11],la:[0.08,0.48,0.28],rl:[0.1,2.25,0.03],ll:[-0.1,1.56,-0.42]}});
  Object.assign(a[0].hands.right,{scale:86.06,pitch:5.5,yaw:-41.35,roll:-22.63,x:0.15,y:0.71,z:0.32,shine:126,halo:21,depth:96,facet:16,profileWidth:91,twist:4,brightness:123});
  Object.assign(a[0].hands.left,{scale:91,pitch:-4.54,yaw:4,roll:39,x:-0.52,y:-1.37,z:1.6,shine:144,halo:11,depth:129,facet:-21,twist:3.53,brightness:132});
  Object.assign(a[1],{angles:{head:[13,34,-4],ra:[-85.96,14.8,-6.74],la:[36,-7,9],rl:[-47,-1,5],ll:[58,0,7],body:[6.16,3.86,2.34]},yaw:300.66,pitch:-7,roll:-7,x:1118.23,y:433.66,size:372.35,rim:29,headScale:112,perspective:23.22,lensShift:-0.74,rotation:-2.84,exposure:105,faceExposure:119,contrast:94,shadow:64,shadowDrop:211,shadowShift:-51,offsets:{head:[-0.04,0.03,0.03],ra:[-0.6,-0.06,0.78],la:[-0.21,-1.31,0.57]}});
  Object.assign(a[1].hands.right,{scale:95.16,pitch:12.51,yaw:-7.05,roll:1.78,x:-0.11,y:-0.26,z:-0.49,halo:24,depth:115,facet:-3,profileWidth:83,tip:51,twist:3.09,brightness:153});
  Object.assign(a[1].hands.left,{scale:99,pitch:-37,yaw:106,roll:-52,x:0.25,y:-0.4,z:1.54,twist:-39.34,brightness:101});
  Object.assign(s.labels[0],{y:421,width:275,azimuth:38,tilt:2.4,convergence:12,brightness:95});
  Object.assign(s.labels[1],{x:747,y:244,width:318,angle:-9,crystalYaw:27,crystalPitch:-7,crystalPhase:182,exposure:82});
  Object.assign(s.fx[0],{width:280,opacity:24});
  Object.assign(s.fx[1],{x:473,y:347,width:414,opacity:28});
  Object.assign(s.fx[2],{opacity:41});
  Object.assign(s.fx[3],{x:948,y:178,width:187,opacity:27});
  Object.assign(s.fx[4],{opacity:11});
  Object.assign(s.fx[6],{opacity:38});
  Object.assign(s.light,{occlusion:40,specular:20,shadow:51,shadowSoft:0.45,shadowDepth:18,shadowLength:38,angle:-28,elevation:51,key:49,contrast:100,bloom:2});
  break;
 case 'T031':
  // 同一高机位俯看两名守擂者，细手臂，双脚落在擂台。
  Object.assign(a[0],{angles:{head:[13,7,1.4],ra:[-26.4,5.5,-0.6],la:[-5.6,1,13.3],body:[0,0,0],rl:[0,0,0],ll:[0,0,0]},yaw:159.1,pitch:31.5,roll:2.64,x:322.44,y:706.99,size:675,rim:13,headScale:105.29,uniformColor:'#1e191d',perspective:74.8,lensShift:17.59,saturation:74,offsets:{rl:[0,2.75,0],ll:[0,2.75,0],ra:[-0.25,-0.7,-0.13],la:[-0.06,0.4,0.12],head:[0.08,0.19,0.06]}});
  Object.assign(a[0].hands.right,{scale:120.23,pitch:8.92,yaw:5.37,roll:-31.4,x:0.11,y:-0.86,z:0.85,shine:139,halo:8,depth:78,facet:26,profileWidth:74,tip:28,armWidth:100,twist:-14,brightness:105,tint:'#8d0aea'});
  Object.assign(a[0].hands.left,{armWidth:100,twist:5.33});
  Object.assign(a[1],{headOverlay:'none',angles:{head:[8,-9,-4.7],la:[-27,-6,1.3],ra:[-11,-4,-6],body:[0,0,0],rl:[0,0,0],ll:[0,0,0]},yaw:207.6,pitch:27,roll:-3.5,x:962.82,y:699.75,size:669,rim:4,headScale:102,uniformColor:'#faf8ff',brim:0.32,capHeight:4.44,brimHeight:4,brimDepth:0.85,hatColor:'#f8f5ff',perspective:75.23,lensShift:-20.02,exposure:109,faceExposure:148,contrast:92,saturation:112,offsets:{rl:[0,2.32,0],ll:[0,2.32,0],ra:[-0.23,-0.19,-0.53],la:[-0.46,-1.35,-0.06],head:[-0.07,-0.29,-0.07]}});
  Object.assign(a[1].hands.right,{armWidth:100,twist:-3.41});
  Object.assign(a[1].hands.left,{scale:119.97,pitch:4.59,yaw:-8.31,roll:31.41,x:0.45,y:-0.84,z:0.6,shine:135,halo:9,depth:74,facet:29,profileWidth:76,tip:30,armWidth:100,twist:13,brightness:108,tint:'#8d0aea'});
  Object.assign(s.light,{lowerFade:79,specular:16,shadow:61,shadowSoft:0,shadowDepth:97,shadowLength:77,ambient:92,key:56,contrast:103,bloom:3});
  Object.assign(s.army,{y:-349,bottom:400,top:42,pitch:37,rows:16,columns:62,size:106,visor:59,lowerShade:52,depthCurve:129,farScale:94,exposure:63,saturation:89,fade:21,spread:83,perspective:18,mask:{mode:'edge',points:[[0,372],[1280,372]],enabled:true,invert:false}});
  break;
 case 'MP011':
  // 让青色矛尖在交会处盖过紫色，保留两人各自的姿态和手持设置。
  Object.assign(a[0],{angles:{ra:[-35.1,19.23,12.26],head:[7,-7,3.6],la:[6,-21,-13],body:[-1,-1,0],rl:[-36,0,3],ll:[42,0,2]},yaw:59,pitch:-8.7,roll:3.3,x:260.04,y:1017.78,size:955.36,rim:3,headScale:101,perspective:35.96,glintAmount:44,trimLight:40,exposure:90,faceExposure:108,contrast:88,saturation:116,offsets:{ra:[-2.9,0.76,1.55]},layer2d:'front'});
  Object.assign(a[0].hands.right,{scale:104.8,pitch:4.27,yaw:-17.23,roll:13.93,x:-0.11,y:0.44,z:0.11,shine:155,halo:12,depth:111,facet:-2,profileWidth:92,tip:61,twist:15,brightness:132,tint:'#6308ab'});
  Object.assign(a[1],{angles:{ra:[-46.46,10.73,3.6],head:[10,6,4.8],la:[-46,-13,-1],body:[0.1,3,-0.4],rl:[-36,0,5],ll:[32,0,2]},yaw:300,pitch:-7.6,roll:-0.8,x:1046.7,y:1055.1,size:968.41,rim:2,headScale:102,perspective:35.96,glintAmount:31,trimLight:27,exposure:85,faceExposure:136,contrast:98,saturation:111,offsets:{ra:[-2.44,1.25,1.54],la:[0,0.5,0.29]}});
  Object.assign(a[1].hands.right,{scale:99.1,pitch:8.07,yaw:-15.24,roll:12.12,x:0.37,y:-0.1,z:-0.54,shine:162,halo:16,depth:110,facet:19,profileWidth:87,tip:65,twist:9,brightness:117,tint:'#5809c0'});
  Object.assign(s.fx[0],{x:652,y:243,width:175,opacity:29});
  Object.assign(s.fx[1],{width:161,opacity:22});
  Object.assign(s.fx[2],{opacity:6});
  Object.assign(s.light,{self:33,specular:10,shadow:39,angle:-4,ambient:85,key:37,saturation:106,bloom:5});
  break;
 case 'S001':
  // 方阵前排太大，路面消失，排线没有收向城门。缩小前排并收紧队伍纵深。
  adjust(0,{perspective:61,lensShift:7,pitch:19,size:566,x:247});crowd({size:89,blockCols:8,spread:110,top:215,bottom:619,pitch:28,farScale:79,fade:24});break;
 case 'F001':
  // 紫色队伍近排高，主体右手角度过平。缩小近排并重放主角视线与手腕。
  adjust(0,{pitch:16,perspective:57,lensShift:6,x:273},{head:[4,23,0]},{scale:97,roll:a[0].hands.right.roll+6});
  crowd({size:80,blockCols:8,top:246,bottom:619,pitch:15,fade:42});break;
 case 'W011':
  // 边缘两人的头部被广角拉扯，披风占据右侧过多。四人统一焦距，压回两端。
  [448,822,168,1122].forEach((x,i)=>adjust(i,{x,perspective:56,lensShift:i%2?-6:6,headScale:100,pitch:20},{},{},{scale:i===1||i===3?124:100}));
  crowd({size:58,spread:85,pitch:25});break;
 case 'F014':
  // 三人头小，左右像贴在主角肩上，后排过密。还原头部尺寸并拉开侧翼。
  adjust(0,{headScale:100,perspective:43,rotation:0,pitch:-8,size:544,faceExposure:144});
  adjust(1,{x:409,size:490,yaw:325,pitch:-9,headScale:100,rotation:0},{head:[-6,4,0]});
  adjust(2,{x:867,size:486,yaw:37,pitch:-9,headScale:100},{head:[-4,-7,0]});
  crowd({size:125,fade:30,scatter:53,spread:111});break;
 case 'F017':
  // 盾牌朝内，主体向左歪，左右队列像平墙。摆正身体并降低前排，拉开两翼。
  adjust(0,{yaw:354,rotation:0,perspective:51,pitch:-8,y:679},{la:[-35,4,12]},{scale:76},{scale:112});crowd({size:133,fade:31,spread:111,scatter:53,bank:185});break;
 case 'S003':
  // 由石砖台面的两条内边线反推透视，两队留出同一条向远处收窄的中路。
  Object.assign(a[0],{name:'SpokeIsHere',angles:{body:[3.41,2.77,-3.79],head:[4.39,25.24,1.94],ra:[-17.62,-2.79,-11.93],la:[-7.86,2.9,8.74],rl:[0,0,0],ll:[0,0,0]},yaw:147.92,pitch:34.55,roll:0.73,x:320.04,y:668.73,size:493.69,rim:8,headScale:112.8,perspective:69.45,lensShift:25.51,rotation:-0.7,exposure:137,contrast:104,saturation:144,offsets:{head:[0.08,0.26,0.16],body:[0,0,0],ra:[0.5,0.24,0.11],la:[0.09,-0.24,-0.26],rl:[0,0,0],ll:[0,0,0]}});
  Object.assign(a[0].hands.right,{scale:98,pitch:168,yaw:179,roll:31,x:-1.16,y:-0.43,z:3.95,shine:140,halo:11,gradient:39,endTint:'#df27dc',tip:6,armWidth:107,twist:4.9,brightness:88,tint:'#fd06ec'});
  Object.assign(a[1],{name:'ClownPierce',angles:{body:[-0.86,-9.8,0.82],head:[7.63,-16.89,-6.08],la:[-19.85,-19.04,12.17],ra:[-11.91,-1.32,-7.69],rl:[0,0,0],ll:[0,0,0]},yaw:214.55,pitch:28.39,roll:-2.38,x:955.87,y:667.55,size:478.02,rim:8,headScale:113.72,perspective:86,lensShift:-23.79,exposure:130,contrast:100,saturation:104,offsets:{head:[0,0.16,0.15],body:[0,0,0],ra:[-0.13,0.04,-0.16],la:[-0.06,-0.17,-0.1],rl:[0,0,0],ll:[0,0,0]}});
  Object.assign(a[1].hands.left,{scale:99.7,pitch:-10.76,yaw:60.97,roll:18.54,x:-0.77,y:-1.53,z:-1.33,shine:119,halo:14,depth:107,gradient:68,endTint:'#0cefe9',profileWidth:79,tip:55,armWidth:106,twist:-5,brightness:112,tint:'#082cd7'});
  Object.assign(s.labels[0],{width:744.16,angle:-4.43,rise:4,standU:0.83,standV:0.66,azimuth:10.75,tilt:25.25,convergence:18.58,brightness:96});
  Object.assign(s.labels[1],{flip:true,width:744.17,angle:4.53,span:3,depth:3,rise:4,standU:0.83,standV:0.66,azimuth:11,tilt:25.25,convergence:18.52,brightness:100});
  Object.assign(s.fx[0],{color:'#77daff',x:756,y:349,width:174,opacity:50});
  Object.assign(s.fx[1],{color:'#d763fa',y:52,width:970,opacity:32});
  Object.assign(s.light,{fill:'#dabcff',cool:18,shadowMode:'cast',shadowColor:'#1b1921',shadow:42,shadowSoft:0,shadowDepth:67,shadowLength:62,contact:16,angle:150,ambient:77,key:47,saturation:102,contrast:99,tint:'#faf5ff',bloom:3});
  Object.assign(s.army,{y:4,top:170,pitch:34,rows:59,columns:176,size:89,bank:-5,glintAmount:20,direction:180,gap:186,farScale:109,exposure:92,saturation:84,fade:30,spread:92,perspective:98,variation:12,secondGlintAmount:45});
  break;
 case 'S012':
  // 火把高过眼睛，前排路人挡住主角腿部。降低右臂、减小手持物并下移第一排。
  adjust(0,{pitch:-4,headScale:100,perspective:36,size:571,x:621},{ra:[-78,-18,-11]},{scale:85});
  a.slice(1).forEach(t=>{t.y+=8;t.headScale=100});crowd({size:120,bank:178,fade:40,bottom:650});break;
 case 'J007':
  // 左侧物件太高太大，双手不在一条动作线上。调低左右手并给主体留出轮廓间隙。
  adjust(0,{perspective:39,lensShift:-5,pitch:-7,rotation:0,x:657,size:558},{ra:[-21,12,-7],la:[-21,-16,-3]},{scale:80},{scale:94});
  crowd({size:120,spread:112,scatter:58,fade:28,bank:190});break;
 case 'T046':
  // 三个角色肩线太平，空中生物挤成横排。调开手臂和站位，错开飞行高度。
  adjust(0,{pitch:1,yaw:5,headScale:100,size:488},{ra:[-17,4,-11]});
  adjust(1,{x:367,yaw:3,pitch:-1},{ra:[-27,-9,-18]},{scale:104});
  adjust(2,{x:905,yaw:356,pitch:0,headScale:100},{ra:[-40,-7,-9]},{scale:94});
  [156,222,139,122].forEach((y,i)=>props(i,{y}));crowd({size:111,pitch:6,variation:8});break;
 case 'P006':
  // 人物头部过窄，脚底与平台边缘有偏差。略转头并调整站位和视距。
  adjust(0,{yaw:118,pitch:3,perspective:46,x:217,size:543},{head:[-1,12,0]},{scale:100});break;
 case 'W034':
  // 左侧道具形体抢眼，右侧侧面过宽。拉长焦距并收窄两手的投影。
  adjust(0,{perspective:66,lensShift:17,pitch:-9,size:515,x:274},{},{scale:89},{scale:109,yaw:-12});break;
 case 'F003':
  // 头盔像在水平看墙，缺少仰视城堡的姿态。调整抬头角、侧身与视距。
  adjust(0,{yaw:122,pitch:-14,perspective:34,x:195,roll:-5,rotation:-2},{head:[-17,14,5],ra:[-18,-1,-5]},{scale:93,brightness:128});break;
 case 'W028':
  // 朝金殿站立，确保锤头竖直、握柄穿过手掌。
  Object.assign(a[0],{angles:{ra:[-16.32,4.25,-14.67],head:[-8,33,0],body:[2,-4,0],la:[4,-6,3]},yaw:133.2,pitch:-10.58,roll:0.9,rim:23,headScale:100,perspective:44.8,exposure:88,contrast:104,offsets:{ra:[0.84,-0.98,-0.39]}});
  Object.assign(a[0].hands.right,{scale:101,pitch:-3.4,yaw:-1.41,roll:10.15,x:-0.07,y:1.45,z:-0.1,shine:176,halo:28,depth:122,facet:0.95,edgeLight:43,twist:5,brightness:127});
  Object.assign(s.fx[0],{opacity:69.4});
  break;
 case 'P010':
  // 灯笼像一整块方灯，皇冠太小，角色身体歪斜。收灯笼、放平姿态并恢复头部比例。
  Object.assign(a[0],{angles:{body:[0,0,-2],head:[-14,-11.32,-11.9],ra:[-67.9,6.32,-9.9],la:[-2,0,10]},roll:-8.74,x:279.438,size:480.408,headScale:100,perspective:48.96,rotation:-2.16});
  Object.assign(a[0].hands.right,{scale:100.871,roll:-109.74,brightness:132});
  break;
 case 'S005':
  // 肩膀离脸太近，左侧轮廓太直，底部雾感不足。调整转身、右臂和雾层。
  adjust(0,{yaw:115,pitch:-8,perspective:42,rotation:0,x:195,roll:-8},{head:[-5,11,-3],ra:[-14,4,0]},{scale:101,brightness:115});light(1,{opacity:73});break;
 case 'J006':
  // 左手方块大到贴边，两只手不在同一个台面。缩小近侧方块，收回肩线并对齐手腕。
  adjust(0,{x:307,y:998,yaw:9,perspective:28,rotation:1},{ra:[-39,8,-7],la:[-34,10,4]},{scale:95,roll:10,brightness:80},{scale:90,roll:-4,brightness:78});break;
 case 'P003':
  // 俯视井口时露出手中工具的正面，避免只剩一条侧边。
  Object.assign(a[0],{angles:{head:[4.3,-5.94,0.84],ra:[-43.36,2.97,-12.41],body:[16,1,0],la:[-2,0,0]},yaw:137,pitch:62,roll:7.74,x:243.45,y:693,size:487.21,headScale:109,perspective:89.02,rotation:1.464,exposure:92,offsets:{ra:[1.43,-0.11,-2.21]}});
  Object.assign(a[0].hands.right,{scale:95.79,pitch:-7.82,yaw:0.69,roll:-115.76,x:-1.88,y:-1.26,z:1.94,shine:168,halo:56,depth:124,facet:-21,edgeLight:77,gradient:94,endTint:'#39f3ff',tip:79,twist:-16,brightness:168,tint:'#5d3cff'});
  break;
 case 'W007':
  // 消散区域偏短，肩部过斜，脚部太暗。拉长粒子尾部并调直朝向。
  adjust(0,{yaw:4,headScale:100,pitch:1,perspective:18,disperse:45,disperseReach:80,exposure:103,x:649},{ra:[-5,0,-3]});break;
 case 'W044':
  // 右下角人物后仰太多，手持物像短棒。减小倾斜，露出工具侧面。
  Object.assign(a[0],{angles:{head:[-17.32,-6,0.16],la:[-7.84,1,-1.42],ra:[0,0,-4]},yaw:241,pitch:-13.06,roll:-4.16,x:978.402,perspective:46.86,rotation:-2.784,exposure:108});
  Object.assign(a[0].hands.left,{scale:82,pitch:29.99,yaw:91.43,roll:44.54,x:-0.12,y:-0.93,z:0.12,shine:158,halo:22,depth:122,facet:37,edgeLight:47,tip:81,twist:9,brightness:164,tint:'#040cdc'});
  break;
 case 'F015':
  // 中间人物过亮，两边跑步姿态对称得生硬。压低胸甲高光并错开前排步幅。
  adjust(0,{exposure:81,perspective:17,faceExposure:120},{},{scale:100},{scale:110});
  adjust(3,{rotation:-2,yaw:36},{rl:[-41,0,-2],ll:[33,0,3]});
  adjust(4,{rotation:3},{rl:[29,0,2],ll:[-38,0,-3]});break;
 case 'F020':
  // 背景角色的白亮盾面占比太大，人物像被漂白。缩小盾面并降低轮廓光。
  adjust(0,{perspective:48,pitch:-5},{},{scale:78});
  adjust(1,{perspective:34,lensShift:-11,rim:98},{},{scale:115},{scale:124,brightness:101,yaw:-30});break;
 case 'W025':
  // 近处与远处角色的握点、物品尺寸分别校准。
  Object.assign(a[0],{angles:{body:[0,-2,-2],head:[-19,20,-4],ra:[-21.18,3.53,-5.27],la:[0,9,2]},yaw:145,pitch:-5.74,roll:-0.5,rim:23,headScale:100,perspective:63.34,rotation:1.16,exposure:89,contrast:104,offsets:{ra:[1.55,-0.24,-1.51]}});
  Object.assign(a[0].hands.right,{auto:false,scale:99,pitch:-0.74,yaw:-13.34,roll:3.29,x:0.9,y:0.79,z:-0.03,shine:138,halo:28,depth:122,facet:-5.02,edgeLight:43,twist:5,brightness:98});
  Object.assign(a[1],{angles:{head:[3,-23,12],body:[13,-2,2],ra:[-40,-5,3],la:[-38,-5,8]},pitch:3.58,lensShift:-8.32,exposure:89});
  Object.assign(a[1].hands.right,{auto:false,scale:90,pitch:-8.1,yaw:-9,roll:-3.6,x:-0.7,y:-0.44,z:0.1,shine:139,halo:36,depth:122,facet:7,edgeLight:47,twist:-14,brightness:106});
  Object.assign(a[1].hands.left,{auto:false,scale:104.34,pitch:-61.17,yaw:-31.86,roll:122.72,x:-1.02,y:-2.11,z:-0.24,depth:127,crest:114,brightness:136});
  break;
 case 'T024':
  // 队员交错迈步，留出榜首名牌与双手的间隙。
  Object.assign(a[0],{angles:{head:[-9,28,0],la:[-30.76,-16.8,7.24],body:[1,3,1],ra:[-26.78,35.69,-14.29]},pitch:9.46,x:692,perspective:38.38,offsets:{ra:[0.06,-0.25,0.03]}});
  Object.assign(a[0].hands.right,{auto:false,scale:126.4,pitch:-7.18,yaw:-60.16,roll:-3.33,x:0.03,y:-0.48,z:0.4,shine:135,facet:-2,brightness:138});
  Object.assign(a[0].hands.left,{scale:95.64});
  Object.assign(a[1],{angles:{head:[-1,-12,1],body:[4,2,0],rl:[52,7,1],ll:[-56,4,-2],ra:[-49.28,4,-14.52],la:[-26,7,21]},yaw:20.64,roll:2,x:460.76,headScale:105});
  Object.assign(a[1].hands.right,{scale:91.4});
  Object.assign(a[1].hands.left,{scale:100});
  Object.assign(a[2],{angles:{head:[0,-12,0],body:[4,1,0],rl:[-42,19,2],ll:[28,13,-1],ra:[-67,6,-17],la:[-51,18,5]},yaw:325,pitch:4,roll:-3,x:918.7,headScale:106});
  Object.assign(a[3],{angles:{head:[-7,-4,-7],body:[1,-1,0],ra:[-65.79,45.27,6.27],la:[-21,25,20],rl:[54,-11,5],ll:[-50.82,-15,-4]},roll:1.5,x:126,headScale:106,offsets:{ra:[0.38,-0.07,0.47]}});
  Object.assign(a[3].hands.right,{auto:false,scale:113.01,pitch:-0.87,yaw:33.39,roll:-5.57,x:-0.03,y:-0.59,z:0.45,brightness:118});
  Object.assign(a[3].hands.left,{scale:120.36});
  Object.assign(a[4],{angles:{head:[-8,24,-1],body:[4,8,2],rl:[-35,2,-2],ll:[49,5,-5],ra:[-56,5,-17],la:[-41,20,3]},yaw:318,roll:2.5,x:1133,headScale:101});
  Object.assign(a[4].hands.right,{scale:106.08});
  Object.assign(a[4].hands.left,{scale:122.52});
  break;
 case 'J004':
  // 高台人物身体僵直，左手低垂，近景肩膀过于整齐。调整主角举臂角度和前排视线。
  adjust(0,{pitch:-19,yaw:338,rotation:0,perspective:43},{ra:[-13,4,-13],head:[12,30,-5]},{scale:86});
  adjust(2,{yaw:161,pitch:-5});adjust(3,{yaw:193,pitch:-9});break;
 case 'J005':
  // 主角盾面挡脸，台下人物头部太靠中间。缩小遮挡并增加仰视角度。
  adjust(0,{pitch:-17,perspective:49,x:637,y:357},{head:[13,34,-4]},{scale:94},{scale:129});
  adjust(2,{x:438,pitch:-7});adjust(3,{x:892,pitch:-10});break;
 case 'T001':
  // 保留低视角和五人层次，两侧面向中心。
  Object.assign(a[0],{angles:{ra:[-9,0,-12],head:[0.8,14,1],la:[-6.35,6.27,24.63],rl:[4,0,-12],ll:[-1,0,10],body:[-1,2,3]},yaw:336,pitch:-14,roll:3,x:690,y:762,size:701,headScale:104,brim:0.5,capHeight:3.5,brimHeight:4.75,brimDepth:0.35,hatColor:'#fffdfd',exposure:111,offsets:{la:[-1.42,-0.24,0.5]},layer2d:'front'});
  Object.assign(a[0].hands.left,{scale:105.79,pitch:25.79,yaw:-69.32,roll:-55.87,x:0.1,y:-0.59,z:0.72,depth:117,facet:25,brightness:103});
  Object.assign(a[1],{angles:{ra:[-19.81,0.12,-19.4],head:[12,28,1],body:[0,-8,-1],la:[-6,-1,5]},yaw:316,pitch:-15,x:437,y:752,size:620,right:'item/diamond_axe',rotation:2.884,exposure:120,offsets:{ra:[-0.23,-0.8,-0.01]},layer2d:'auto'});
  Object.assign(a[1].hands.right,{scale:113,pitch:-2.44,yaw:30.19,roll:-57,x:-0.11,y:-0.92,z:0.4,depth:119,facet:45,twist:6,brightness:158});
  Object.assign(a[2],{angles:{head:[7,-25,0],ra:[-34.49,21.71,-20],la:[-54,-21,-38],body:[0,-8,-1]},yaw:44,pitch:-14,roll:-7,x:878,y:735,size:574,headScale:107,rotation:-6.044,exposure:84,faceExposure:76,offsets:{ra:[0.04,0.29,0.08]},layer2d:'auto'});
  Object.assign(a[2].hands.right,{scale:113.8,pitch:67.35,yaw:47.59,roll:48.58,x:0.91,y:-1.29,z:1.2,depth:119,facet:24,brightness:173});
  Object.assign(a[2].hands.left,{scale:135.18});
  Object.assign(a[3],{angles:{ra:[-69.68,-20.82,-14.12],head:[12,-19,-2],body:[-5,-5,2],la:[-18,0,7],rl:[13,0,-10],ll:[-3,0,10]},yaw:16,pitch:-17,roll:4,x:222,y:833,size:575,headScale:108,exposure:87,faceExposure:89,offsets:{ra:[-0.67,-0.26,-0.4]},layer2d:'back'});
  Object.assign(a[3].hands.right,{scale:114,pitch:-21.55,yaw:-42.51,roll:-71.74,x:-0.88,y:-0.59,z:1.48,depth:119,facet:30,brightness:113});
  Object.assign(a[4],{angles:{ra:[-58.84,67.48,-21.24],head:[5,0,-1],body:[5,9,-1],la:[-59,-24,-10],rl:[-28,0,-2],ll:[25,0,2]},yaw:352,roll:-6,x:1144,y:782,size:564,headScale:108,exposure:78,faceExposure:89,offsets:{ra:[0.54,-0.19,-0.28]},layer2d:'back'});
  Object.assign(a[4].hands.right,{scale:102.3,pitch:32.86,yaw:3.53,roll:9.71,x:0.19,y:-0.5,z:0.44,facet:-4,brightness:147});
  break;
 case 'T007':
  // 保留极限模式红心，近景长矛与右脚前伸，后排倒地者侧身落在草上。
  Object.assign(a[0],{angles:{ra:[-62,-3,-123],la:[-55.73,-8.78,76],head:[16,0,20],ll:[45,7,9],body:[5.1,4.1,1.7],rl:[-26,-1,-7]},yaw:10,pitch:-6.3,roll:-10.5,x:665.74,y:699.42,size:607.044,rim:58,headScale:109,perspective:85.56,lensShift:7.885,rimColor:'#ffe2c5',exposure:79,shadow:112,offsets:{head:[-0.36,-0.61,0],ra:[-0.47,0,0.23],la:[0.16,0.1,0.92],ll:[0,0.97,0]}});
  Object.assign(a[0].hands.right,{armWidth:100});
  Object.assign(a[0].hands.left,{scale:145,pitch:-32,yaw:38.05,roll:-132.07,x:-1.5,y:0.67,z:0.53,shine:82,depth:103,facet:2.12,profileWidth:105,tip:36,armWidth:118,twist:10,brightness:123,tint:'#5c0fb7'});
  Object.assign(a[1],{angles:{body:[-15,6,-5],head:[-6,-5,11],ra:[3,9,-39],la:[-19,2,34],rl:[-8,-3,5],ll:[12,0,17]},x:430.54,y:561.7,size:354,perspective:56.7,exposure:104,faceExposure:68});
  Object.assign(a[1].hands.right,{scale:76.97,pitch:16.76,yaw:-21.77,roll:34.28,x:-0.13,y:0.5,z:-0.06,depth:114,facet:21,profileWidth:94,brightness:132});
  Object.assign(a[2],{angles:{head:[22,-4,-23],ra:[8.31,4.42,-57.5],body:[-17,-12,-2],la:[-63,-4,36],ll:[-92,5,18],rl:[-3,-2,18]},headScale:100,perspective:67.18,exposure:101,faceExposure:127,offsets:{ra:[-1.31,1.38,-0.06]}});
  Object.assign(a[2].hands.right,{scale:49.6,pitch:84.75,yaw:-60.53,roll:-14.23,x:-0.06,y:-0.83,z:-0.02,facet:12,brightness:134});
  Object.assign(a[3],{angles:{ra:[-8,0,-145],la:[-1,5,5],body:[-8,-2,-2],head:[-1,2,2],rl:[1,0,-5],ll:[2,0,2]},pitch:11,roll:-3,x:162.34,y:473,size:218,exposure:82});
  Object.assign(a[3].hands.left,{scale:81});
  Object.assign(s.fx[4],{x:1149,width:324,opacity:91});
  Object.assign(s.fx[13],{x:1117,y:383,width:323,opacity:44});
  Object.assign(s.background,{brightness:102,blur:1});
  break;
 case 'TB002':
  // 四层遮挡 · 台后队员、砖台、获胜者与近景头盔。
  Object.assign(a[0],{angles:{head:[-24,32,1],ra:[-16.27,-1.13,-15.53],body:[0,0,0],la:[2,0,3]},yaw:329,pitch:24,roll:1,x:611,y:561,size:498,headScale:111,perspective:57,shadow:152,offsets:{ra:[-0.35,-0.47,0.56]}});
  Object.assign(a[0].hands.right,{scale:112.38,pitch:-7.63,yaw:13.13,roll:-10.17,x:-0.05,y:-0.34,z:0.4,shine:166,facet:33,twist:4,brightness:134});
  Object.assign(a[0].hands.left,{armWidth:111});
  Object.assign(a[1],{angles:{head:[-22,-6,0],ra:[-5,-3,-9]},yaw:19,pitch:22,roll:-13,x:206,y:538,size:414,headScale:104,depthBlur:2.6,trail:75,trailLength:66,trailAngle:173,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[1].hands.right,{roll:-8});
  Object.assign(a[2],{angles:{head:[-22,7,0],ra:[-5,-3,-9]},yaw:341,pitch:22,roll:13,x:1074,y:538,size:414,headScale:104,depthBlur:2.6,trail:75,trailLength:66,trailAngle:7,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[2].hands.right,{roll:-8});
  Object.assign(a[3],{angles:{head:[-22,-6,0],ra:[-5,-3,-9]},yaw:21,pitch:22,roll:-12,x:1,y:612,size:449,headScale:104,depthBlur:2.6,trail:75,trailLength:66,trailAngle:169,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[3].hands.right,{roll:-8});
  Object.assign(a[4],{angles:{head:[-22,6,0],ra:[-5,-3,-9]},yaw:339,pitch:22,roll:12,x:1279,y:581,size:449,headScale:104,depthBlur:2.6,trail:75,trailLength:66,trailAngle:11,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[4].hands.right,{roll:-8});
  Object.assign(a[5],{angles:{head:[-22,-6,0],ra:[-5,-3,-9]},yaw:30,pitch:22,roll:-10,x:-156,y:649,size:536,headScale:104,depthBlur:2,trail:75,trailLength:66,trailAngle:173,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[5].hands.right,{roll:-8});
  Object.assign(a[6],{angles:{head:[-22,6,0],ra:[-5,-3,-9]},yaw:330,pitch:22,roll:10,x:1436,y:625,size:536,headScale:104,depthBlur:2,trail:75,trailLength:66,trailAngle:7,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[6].hands.right,{roll:-8});
  Object.assign(a[7],{angles:{head:[-7,-6,0],ra:[-5,-3,-9]},yaw:16,pitch:22,roll:-13,x:178,y:709,size:478,headScale:104,depthBlur:2,trail:75,trailLength:66,trailAngle:155,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[7].hands.right,{roll:-8});
  Object.assign(a[8],{angles:{head:[-7,6,0],ra:[-96,41,-21]},yaw:344,pitch:22,roll:13,x:1102,y:730,size:478,headScale:104,depthBlur:2,trail:75,trailLength:66,trailAngle:25,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[8].hands.right,{roll:-103,brightness:138});
  Object.assign(a[9],{angles:{head:[-7,-6,0],ra:[-39,-6,-31]},yaw:65,pitch:22,roll:-15,x:-12,y:881,size:528,headScale:104,depthBlur:2.7,trail:75,trailLength:97,trailAngle:150,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[9].hands.right,{scale:101,roll:-13});
  Object.assign(a[10],{angles:{head:[-7,6,0],ra:[-39,-6,-31]},yaw:295,pitch:22,roll:15,x:1292,y:891,size:528,headScale:104,depthBlur:2.7,trail:75,trailLength:97,trailAngle:30,perspective:19,exposure:101,layer2d:'under'});
  Object.assign(a[10].hands.right,{scale:101,roll:-13});
  Object.assign(a[11],{angles:{head:[-7,-6,0],ra:[-5,-3,-9]},yaw:93,pitch:22,roll:-30,x:-86,y:1260,size:612,headScale:104,depthBlur:2.7,trail:75,trailLength:97,trailAngle:134,perspective:19,exposure:101,layer2d:'auto'});
  Object.assign(a[12],{angles:{head:[-7,6,0],ra:[-5,-3,-9]},yaw:267,pitch:22,roll:30,x:1366,y:1216,size:612,headScale:104,depthBlur:2.7,trail:75,trailLength:97,trailAngle:46,perspective:19,exposure:101,layer2d:'auto'});
  Object.assign(a[13],{angles:{head:[-7,-6,0],ra:[-5,-3,-9]},yaw:149,pitch:22,roll:-4,x:465,y:1408,size:731,headScale:104,depthBlur:2.7,trail:75,trailLength:97,trailAngle:99,perspective:19,exposure:101,layer2d:'auto'});
  Object.assign(a[14],{angles:{head:[-7,6,0],ra:[-5,-3,-9]},yaw:211,pitch:22,roll:4,x:1090,y:1415,size:731,headScale:104,depthBlur:2.7,trail:75,trailLength:97,trailAngle:81,perspective:19,exposure:101,layer2d:'auto'});
  Object.assign(s.labels[0],{x:608,y:441,width:648,azimuth:43,tilt:34,convergence:9,brightness:139});
  Object.assign(s.labels[2],{x:877,y:296,width:225,color:'#ff4029',angle:171,border:3});
  Object.assign(s.fx[1],{opacity:80.05});
  break;
 case 'T012':
  // 双排极限心形，木盾的斜度与副手位置单独调整。
  Object.assign(a[0],{angles:{ra:[-90.74,-27.32,-25.58],la:[-15.32,-6.9,31.02],head:[-8,10,-2],body:[0,3,0],ll:[0,0,8],rl:[0,0,-7]},yaw:336.52,size:546.94,headScale:100,perspective:24.32,exposure:83});
  Object.assign(a[0].hands.right,{scale:105.8,shine:103,halo:23,profileWidth:93,brightness:132});
  Object.assign(a[0].hands.left,{scale:139.77,pitch:144.53,yaw:29.97,roll:-145.18,x:1.17,y:3.12,z:1.08,shieldHeight:98.9,twist:-16,brightness:93});
  Object.assign(s.labels[0],{width:1283});
  Object.assign(s.labels[1],{brightness:104.44});
  break;
 case 'T085':
  // 双人同一基线，装备粗细和转身分别控制。
  Object.assign(a[0],{angles:{ra:[-14.3,-3.87,2.65],la:[9,-10,4],head:[0,2,-2]},yaw:19,pitch:3,roll:1,x:303,y:720,size:609,perspective:23.48,exposure:90,offsets:{ra:[0.35,0.07,0.11]}});
  Object.assign(a[0].hands.right,{scale:93.58,pitch:19.62,yaw:26.12,roll:15.57,x:0.02,y:-0.35,z:0.42,facet:-7,profileWidth:116,brightness:132});
  Object.assign(a[1],{angles:{ra:[-4.86,2.98,0.87],la:[-2,4,13],head:[1.42,-18.06,-1]},yaw:40.32,pitch:7.06,size:607.12,headScale:100,perspective:23.9,offsets:{ra:[0,0.02,-0.01]}});
  Object.assign(a[1].hands.right,{scale:134,pitch:0.73,yaw:23.71,roll:14.5,y:-0.39,z:0.4,shine:42,halo:19,facet:36,edgeLight:100,profileWidth:128,brightness:180});
  Object.assign(s.labels[1],{x:974.942,width:540.34});
  break;
 case 'T094':
  // 两周对照，贴近身体的两种侧面。
  Object.assign(a[0],{angles:{ra:[-3,1,1],la:[-1,-3,0],head:[-7,10,1]},yaw:351.94,pitch:4.32,headScale:100,perspective:22.64});
  Object.assign(a[0].hands.right,{scale:80.94,roll:6,y:0.6,glint:true,shine:166,halo:9,facet:34,edgeLight:100,profileWidth:119,brightness:188,ownTint:true,tint:'#fff5c4'});
  Object.assign(a[1],{angles:{ra:[-2.84,9.58,-3],head:[-7,-21,-1],la:[0,-10,-10],body:[-3,-5,0]},yaw:26.52,pitch:4.32,x:995,perspective:22.64});
  Object.assign(a[1].hands.right,{yaw:1.08,roll:-18.8});
  Object.assign(s.labels[0],{y:663.232,width:492.776});
  Object.assign(s.labels[1],{y:660.332,width:501.196});
  break;
 case 'T074':
  // 保持标题留白，正面头部轻偏转。
  Object.assign(a[0],{angles:{head:[0,17,-3],ra:[-5.05,-8.26,-5.98],la:[0,1,3],body:[-1,-1,0]},yaw:341,roll:1.8,x:680.4,headScale:102,perspective:24.74,rotation:-1.884,exposure:99,contrast:112,offsets:{ra:[-0.2,-0.63,0.14]}});
  Object.assign(a[0].hands.right,{scale:74.91,pitch:-23.6,yaw:-29.64,roll:-19.61,x:-0.03,y:-0.62,z:0.44,shine:96,halo:12,depth:126,facet:-3,brightness:145});
  Object.assign(s.labels[1],{x:641,y:610,width:1261});
  Object.assign(s.fx[1],{opacity:30.65});
  break;
 case 'S034':
  // 按宝库的六行循环排列背包，前排保留方块侧面。
  Object.assign(a[0],{angles:{head:[-1,-0.3,-1],ra:[0.6,4.12,-1],la:[1,6,2]},yaw:0,pitch:2.25,x:243,y:878.588,size:839,headScale:106,perspective:8,rotation:-1.422,exposure:109,contrast:113});
  Object.assign(a[0].hands.right,{scale:119,yaw:-28,roll:2.5,x:0.08,y:-1.92,brightness:119});
  Object.assign(s.labels[0],{x:887,y:400,width:885,angle:-4.1,inventory:'vault'});
  break;
 case 'P048':
  // 右臂被加粗到 151%，工具顶端撞上血条。恢复标准臂宽并缩小近手投影。
  Object.assign(a[0],{angles:{ra:[-120.21,3.17,10.26],head:[7,8,-6],body:[-1,-1,-1],la:[-19.9,13.9,0]},yaw:350,pitch:16.16,x:497.44,y:1081.97,size:902.082,headScale:106,perspective:35.8,rotation:-1.044,exposure:81,faceExposure:89,offsets:{ra:[2.74,-1.99,0.05]}});
  Object.assign(a[0].hands.right,{scale:111.13,pitch:43.97,yaw:-5.04,roll:2.64,x:-0.14,y:-0.53,z:0.75,depth:191,facet:-9,edgeLight:26,armWidth:118,twist:-7,brightness:103});
  Object.assign(s.labels[0],{x:1153});
  Object.assign(s.labels[1],{x:506,y:105.176,width:786,angle:2.4});
  break;
 case 'J010':
  // 前景蓝色道具像大色块，遮住胸甲，电光交点偏上。缩短投影并调低手腕。
  Object.assign(a[0],{angles:{head:[-4,-30.32,-1],ra:[-28.16,4,7],body:[0,3,-2],la:[-9,-10,13]},yaw:20.78,pitch:9.64,x:633.68,perspective:23.9,contrast:105});
  Object.assign(a[0].hands.right,{scale:124.76,pitch:-102.19,yaw:11.51,roll:-145.54,x:0.54,y:-0.34,z:1.37,shine:133,depth:114,facet:19,crest:178,tip:71,twist:-8,brightness:81,tint:'#3009ef'});
  Object.assign(s.labels[1],{brightness:131.7});
  break;
 case 'J028':
  // 问号心与经验条间距偏大，指示箭头离目标太远。下移血条和箭头，缩小间隙。
  props(0,{x:635,y:273,width:1170});props(1,{y:411});props(2,{x:1357,y:641});props(3,{x:1065,y:98,width:379});break;
 case 'MP032':
  // 背对镜头，露出任务标题与三行生命值。
  Object.assign(a[0],{angles:{head:[-7,16,-7],la:[-9,-9,0],ra:[-30,0,0]},yaw:195.16,pitch:2.32,roll:1.58,y:1106.46,size:919.96,perspective:46.86,exposure:110,contrast:97,saturation:104});
  Object.assign(a[0].hands.left,{scale:78.28,roll:154,brightness:60.46});
  Object.assign(s.labels[0],{x:653,y:500,width:1467});
  Object.assign(s.labels[1],{x:646,y:88,width:1144,border:1,shadow:true});
  break;
 case 'AC003':
  // 岛屿外框与方块留缝，俯视站位。
  Object.assign(a[0],{angles:{head:[-5,14,0],ra:[-4,0,-4],la:[1,0,6]},yaw:335,pitch:31,roll:1,x:656,size:304,headScale:100,perspective:21});
  Object.assign(s.labels[0],{y:508,width:676});
  Object.assign(s.labels[1],{y:280,width:223,tilt:37,convergence:24});
  Object.assign(s.labels[2],{y:280,width:223,tilt:37,convergence:24});
  Object.assign(s.labels[3],{y:346,width:223,tilt:37,convergence:24});
  Object.assign(s.labels[4],{y:414,width:223,tilt:37,convergence:24});
  Object.assign(s.labels[5],{y:414,width:223,tilt:37,convergence:24});
  break;
 }
};
})();
