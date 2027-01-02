// The two examples are small, deterministic block fields. Tests can also
// write these fields to a Java region to exercise the real import path.
(()=>{
'use strict';
function cliffs(){
 const blocks=new Map(),points=[],mobs=[];
 const set=(x,y,z,id)=>blocks.set(x+128*(z+y*128),id);
 const rand=(x,z,s)=>{const v=Math.sin(x*13.77+z*53.72+s)*1551.143;return v-Math.floor(v)};
 const rows=[
  [56,[-4,-3,3]],
  [59,[-9,-8,-6,-5,-4,2,4,5,6,8]],
  [63,[-14,-12,-11,-9,-8,-7,-5,-4,0,2,3,4,7,8,10,11,12]],
  [67,[-19,-18,-16,-15,-14,-12,-9,-8,-6,-4,-3,-2,0,1,3,4,5,7,10,11,12,14,16,17,18]],
  [72,[-23,-21,-18,-16,-14,-13,-11,-10,-9,-6,-5,-4,-2,0,1,2,4,5,6,9,10,13,14,17,18,21,22]]
 ];
 for(let z=51;z<=122;z++)for(let x=3;x<125;x++){
  const u=x-64,noise=rand(x,z,2);
  const peak=Math.sin(u*.39+z*.27)+Math.sin(x*.2-z*.13);
  let h=1;
  if(z>=56){
   const f=Math.max(0,u)*.45+Math.max(0,-u)*.24;
   const row=rows.filter(([v])=>z>=v).length-1;
   const rise=[0,1.1,3.4,5.7,8.6][row];
   const edge=(z-53)*1.6,side=Math.max(0,Math.abs(u)-edge*.66);
   h=Math.max(1,Math.min(15,Math.round(1.9+rise+f+side+peak*.58+noise*.74)));
  }
  const mark=rows.find(([a,b])=>a===z&&b.includes(u));
  let rock=noise<.09?'blackstone':noise<.46?'netherrack':'soul_soil';
  let cap=mark||rand(x,z,7)<.5?'magma_block':rock;
  if((z<=55&&Math.abs(u)<3)||(u===0&&z<66))cap='lava';
  if(z>=56&&z<66&&u===0)h=2+Math.floor((z-56)*.53);
  if(z>=77){
   h=Math.max(1,Math.min(16,Math.round(4+rand(x>>2,z>>2,9)*10+peak*3)));rock='basalt';cap=rock;
  }
  for(let i=1;i<h;i++)set(x,i,z,rock);
  set(x,h-1,z,cap);
  if(z>=56&&cap==='lava')set(x,h-2,z,cap);
  if(mark&&cap!=='lava')points.push([x+.5,64+h,z+.5]);
  if(z===56&&u===1)mobs.push(['mob-iron-golem',x+.5,64+h,z+.5,2.7,0]);
  if(z===56&&u===-2)mobs.push(['mob-magma',x+.5,64+h,z+.5,5.2,0]);
 }
 mobs.push(['mob-ghast',64.5,67,71,8,11.7],['mob-blaze',60.4,66,61,2.5,7]);
 return {blocks,points,mobs};
}
function islands(){
 const blocks=new Map();
 const set=(x,y,z,id)=>blocks.set(x+128*(z+128*y),id);
 const islands=[[64,48,11,5],[64,77,22,16],[41,62,6,5],[85,60,5,4],[90,94,17,11],[30,94,20,13]];
 const pillars=[[58,59,1.6,15],[76,63,2,12],[52,73,2.6,12],[73,80,1.8,10],[80,77,1.9,14],[44,78,2.1,15]];
 for(let z=0;z<128;z++)for(let x=0;x<128;x++){
  const score=Math.max(...islands.map(([cx,cz,w,d])=>1-((x-cx)/w)**2-((z-cz)/d)**2));
  const ridge=Math.sin(x*.38+z*.11)*.07+Math.cos(z*.65-x*.14)*.08;
  const path=x>=62&&x<=65&&z>=51&&z<70;
  if(score+ridge>=0||path){
   const top=path||z<55?4:Math.round(2.4+score*1.8+ridge*8);
   const low=path?3:Math.max(0,Math.floor((1-score)*2.5));
   for(let j=low;j<top;j++)set(x,j,z,path?'end_stone_bricks':'end_stone');
  }
  for(const [cx,cz,r,h] of pillars)if((x-cx)**2+(z-cz)**2<r*r)
   for(let j=0;j<h;j++)set(x,j,z,'obsidian');
 }
 return {blocks};
}
if(typeof module==='object'&&module.exports){module.exports={cliffs,islands};return}
const C=window.CoverStudio;
C.realmExamples=[
 {id:'void-crossing',realm:'end',name:'末地 · 虚空长桥',detail:'龙翼遮挡、末地闪光与传送门粒子'},
 {id:'ember-ridge',realm:'nether',name:'下界 · 熔岩山脊',detail:'地形布阵、熔岩反光与环境雾'}
];
for(const scene of C.realmExamples)C.sceneById[scene.id]=scene;
const build=C.sceneBuilder;
C.sceneBuilder=id=>{
 const type=C.sceneById[id]?.realm;
 if(!type)return build(id);
 const end=type==='end',field=end?islands():cliffs();
 const v=C.makeVolume(128,128,52),palette=new Map();
 // Scene cameras look south with +X right. Reflect the Java field and
 // headings together, keeping the same angles as the imported-world shots.
 for(const [i,key] of field.blocks){
  if(!palette.has(key))palette.set(key,v.material(C.paletteMaterial(key)));
  v.put(127-(i%128),8+(i>>14),(i>>7)%128,palette.get(key));
 }
 const cam={pos:[64,end?13.64:10.77,end?46:50],yaw:0,pitch:end?-9:-17,f:end?654:514.133,shift:[640,360],distance:end?17:12};
 const light={sky:[120,168,255],air:[192,216,255],haze:.33,base:.57,sun:[-.53,.66,-.4]};
 return {world:v.data,cam,light,focus:[64,12,64],realm:type,mobs:field.mobs,points:field.points};
};
// Existing projects may use the terrain on its own. Never append, reset
// or duplicate the sample cast when changing a backdrop or reframing.
C.setupRealmExample=d=>{
 const end=d.scene.realm==='end',stage=[],dim=C.sceneDimension(d.data);
 const local=([x,y,z])=>[128-x,y-56,z];
 C.initFinish(d,{style:'studio'});
 Object.assign(d.tune,end?{azimuth:-5,altitude:19,power:104}:{azimuth:-171,altitude:27,power:102});
 Object.assign(d.sky,end?{endFlash:72,realmTint:39,realmFog:89}:{realmTint:37,realmFog:110,realmHeat:43});
 if(end)d.finish.skyReflection=34;
 if(!d.intent?.fresh)return;
 const place=(a,at,height,raise=0,heading=180)=>{
  stage.push({id:C.subjectId(a),at:local(at),height,raise,heading:C.turn(-heading),dim});
  (a.uid?d.draft.labels:d.draft.actors).push(a);
 };
 d.draft.actors=[];d.draft.labels=[];
 if(end){
  const hero=C.blankActor('hero','旅人','alex');
  Object.assign(hero,{armor:C.armorSet('diamond'),pose:'sky',right:'none',left:'none'});
  place(hero,[66.45,68,51.9],1.86,0,351);
  const dragon=C.labelLayer('mob-ender-dragon',{wingLift:12,mobRoll:6,wingSpread:100,mobPose:'roar',
   neckPitch:33,neckCurl:-20,tailCurl:53,phase:44,gazeTarget:hero.id});
  place(dragon,[64,68,64],2.95,2.65,181);
  place(C.labelLayer('mob-enderman'),[59.98,68,51.45],1.9,0,134);
  place(C.labelLayer('mob-enderman'),[67.6,68,67],1.95,0,171);
  place(C.labelLayer('floating-crystal'),[76.5,76,63.5],2.3,.3,230);
  const motes=C.labelLayer('particle-portal',{particleFrame:7,particleDuration:24,particleSpread:1.35,particleSize:.1,particleCount:32,particleGlow:82});
  place(motes,[59.98,68,51.45],2,1.18);
  d.intent.focus=dragon.uid;
 }else{
  const t=C.worldTeam(dim);
  Object.assign(t,{name:'山脊哨兵',follow:'camera',jitter:8});
  t.points=d.scene.points.map(local).map(at=>[...at,0,...C.standLight(d.data,{at,height:t.height})]);
  d.teams=[t];
  for(const [key,x,y,z,height,raise] of d.scene.mobs)place(C.labelLayer(key),[x,y,z],height,raise);
 }
 return {stage};
};
})();
