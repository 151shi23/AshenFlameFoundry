/* Open blueprints are packed as data only. A scene keeps the camera and the
   terrain separate from the structure, so users can also save the raw build. */
(() => {
'use strict';
const C=window.CoverStudio;
const presets={
 day:{sky:[42,137,240],air:[219,243,255],base:.57,haze:.44,sun:[-.65,.63,-.42],light:[1.06,1.01,.9]},
 dawn:{sky:[84,121,202],air:[255,195,125],base:.56,haze:.62,sun:[.65,.48,-.52],light:[1.21,.94,.79],disc:[896,174]},
 dusk:{sky:[96,40,113],air:[255,118,65],base:.56,haze:.55,sun:[.61,.39,-.65],light:[1.28,.78,.51],disc:[671,227]},
 frost:{sky:[38,123,192],air:[203,245,255],base:.59,haze:.59,sun:[-.72,.59,-.37],light:[.86,.98,1.1]},
 blue:{sky:[6,13,60],air:[76,148,198],base:.48,haze:.51,sun:[.56,.67,-.48],light:[.69,.95,1.38],disc:[669,144],night:true,cloud:false},
 mist:{sky:[32,111,139],air:[198,237,211],base:.53,haze:.86,sun:[.42,.78,.45],light:[1.01,1.18,1.03]},
 rose:{sky:[131,114,207],air:[255,187,200],base:.62,haze:.63,sun:[-.64,.51,-.51],light:[1.22,.98,.92]}
};
// biome, light, horizontal angle, elevation, distance, framing offset,
// vertical anchor (% of structure height), layers buried into the landscape
const settings={
 cabin:['pine','dawn',-23,5,28,182,42,2],
 pavilion:['sakura','rose',25,7,27,176,42,2],
 bridge:['river','day',-28,10,26,104,42,2],
 tower:['pine','dusk',-27,-8,72,201,44,6],
 briar:['jungle','mist',26,-10,64,-190,46,6],
 lab:['sky','day',-32,-4,29,166,50,-12],
 house:['meadow','day',-147,-10,42,156,43,1],
 temple:['jungle','mist',-28,7,22,177,30,1],
 watch:['snow','blue',45,4,21,184,39,1],
 gate:['meadow','dawn',-14,3,14,140,43,1],
 obelisk:['snow','frost',39,-7,26,192,48,1],
 pyramid:['desert','dusk',-26,8,56,160,34,1],
 wall:['pine','frost',135,4,41,141,50,1],
 statue:['sakura','dawn',24,-8,30,169,44,1],
 torii:['sakura','dusk',-101,3,19,-184,43,1],
 henge:['meadow','blue',-21,12,18,133,39,2]
};
const decode=b=>Uint8Array.from(atob(b.bytes),ch=>ch.charCodeAt(0));
C.buildingFile=b=>new File([decode(b)],b.id+'.'+b.format,{type:'application/octet-stream'});
C.buildings=window.Structures.map(v=>({...v,building:v.id,plate:v.id,group:'建筑'}));
const naturalScene=C.sceneBuilder;
for(const info of C.buildings)C.sceneById[info.id]=info;
const all=[...C.buildings,...C.scenes];
C.local.plates=all.map(v=>{
 const config=settings[v.id],side=(config?.[5]??0)<0,desert=config?.[0]==='desert';
 const block=desert?'sand':['ice','snow','winter'].includes(config?.[0]||v.id)?'snow_block':v.id==='caldera'?'netherrack':'grass_block';
 const front=side?968:286;
 return {ref:v.id,building:v.building,group:v.group,name:v.name,area:v.group,width:1600,height:900,block,
  hint:config?'可打开建筑存档，绕建筑取景并调整日照。':'可在自然地形中重选角度与光影。',
  floor:[],stands:[[front,663,516,side?342:18],[1280-front,625,422,side?24:336],[618,565,338,4],[779,530,281,338],[482,490,205,23]]};
});
C.sceneBuilder=id=>{
 const info=C.sceneById[id];if(!info?.building)return naturalScene(id);
 const [biome,weather,angle,elevation,distance,side,aim,bury]=settings[id];
 const src=C.structureVolume(decode(info)),{width:W,height:H,depth:D}=src.data;
 const seed=Array.from(id).reduce((n,c)=>n*7+c.charCodeAt(0),8);
 const rnd=C.random(seed),theta=angle*Math.PI/180,co=Math.cos(theta),si=Math.sin(theta);
 const N=208,M=N/2,floor=13,height=Math.max(85,H+floor-bury+5);
 const {data,put,box,material}=C.makeVolume(N,N,height);
 const frost=biome==='snow',sand=biome==='desert',flower=biome==='sakura',wild=biome==='jungle',river=biome==='river';
 const earth=sand?'sand':frost?'snow':'grass',rock=sand?'sand':frost?'blueice':wild?'moss':'stone';
 const wave=(x,z)=>Math.sin(x*.137+z*.064)+Math.sin(z*.112-x*.045)*.84+Math.cos(x*.24-z*.017)*.38;
 const trees=[];
 const pathEnd=Math.min(-1,-Math.min(W,D)*.38);
 const support=(x,z)=>Math.hypot(Math.max(0,Math.abs(x)-W*.5),Math.max(0,Math.abs(z)-D*.5));
 const edge=Math.max(W,D)*.48;
 for(let i=0;i<N;i++)for(let k=0;k<N;k++){
  const x=i-M,z=k-M,u=x*co-z*si,v=x*si+z*co;
  const move=support(x,z),lateral=Math.abs(u);
  const hills=C.clamp((move-5)/42);
  const curtain=C.clamp((v-1+Math.max(0,lateral-edge)*.49)/32);
  const mountain=curtain*hills*(8+wave(x,z)*3.7+Math.sin(.09*x+.08*z)*3+Math.max(0,v-33)*.24);
  const y=floor+Math.max(0,Math.floor(mountain));
  const water=river?Math.abs(z+Math.sin(x*.08)*1.6)<4.8:biome==='sky'&&v>0;
  const path=!water&&!sand&&!['river','sky'].includes(biome)&&v<pathEnd&&Math.abs(u+Math.sin(v*.16)*.87)<1.35+rnd()*.8;
  let top=path?(frost?'ice':'mc:dirt_path'):water?'water':y>floor+14?rock:earth;
  if(y>floor+21&&!sand&&!wild)top='snow';
  const level=water?(river?floor:floor-1):y;
  box(i,0,k,1,level-1,1,level>floor+7?rock:sand?'sand':'dirt');
  put(i,level-1,k,top);
  if(water||path||move<2||v<-distance-3)continue;
  if(biome==='sky')continue;
  if(v<-2&&lateral<Math.max(9,(v+distance)*1.16))continue;
  if(y<floor+17&&!sand&&rnd()<(wild?.026:flower?.011:.017)&&v>-(Math.min(D,W)*.6+4))trees.push([i,y,k,lateral]);
  else if(!sand&&!frost&&y<floor+11&&rnd()<.068)put(i,y,k,rnd()>.2?'mc:short_grass':rnd()>.5?'mc:oxeye_daisy':'mc:poppy');
 }
 for(const [x,y,z,lateral] of trees){
  const size=Math.floor((lateral<edge+1?4:wild?12:7)+rnd()*(wild?11:7)),fir=biome==='pine'||frost;
  if(Math.abs(x-M)<W*.5+3&&Math.abs(z-M)<D*.5+3)continue;
  box(x,y,z,1,size,1,fir?'wood':'oak');
  if(fir){
   for(let j=3;j<=size+2;j++){
    const radius=Math.max(0,Math.floor((size+1-j)*.26)+(j%3===1?1:0));
    for(let a=-radius;a<=radius;a++)for(let b=-radius;b<=radius;b++)if(Math.abs(a)+Math.abs(b)<radius*1.62+.1)
     put(x+a,y+j,z+b,frost&&(j===size+2||j%3===2)?'snow':'pine');
   }
  }else{
   const leaf=flower?'cherry':wild?'willow':'leaves';
   for(let j=0;j<8;j++)box(x+rnd()*4-4,y+size+rnd()*3-3,z+rnd()*4-4,3+rnd()*2,2+rnd(),4,flower&&rnd()<.23?'pink':leaf);
  }
 }
 const map=[];
 for(const [key,n] of Object.entries(src.data.ids))map[n]=material(key);
 const sx=M-Math.floor(W/2),sy=floor-bury,sz=M-Math.floor(D/2);
 for(let y=0;y<H;y++)for(let z=0;z<D;z++)for(let x=0;x<W;x++){
  const t=src.get(x,y,z);
  if(t)put(sx+x,sy+y,sz+z,map[t]);
 }
 const focus=[sx+W/2,sy+aim*H/100,sz+D/2];
 const cam=C.orbitCamera({at:focus,distance,angle,elevation,side,shiftY:344,f:773});
 if(biome==='sky')data.plane={height:floor-1,id:data.ids.water};
 return {world:data,building:id,focus,cam,light:{...presets[weather],soft:true}};
};
})();
