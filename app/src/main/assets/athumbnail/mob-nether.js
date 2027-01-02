/* Extra world creatures. Long chains are bent segment by segment,
   so posing the base also carries the attached tip. */
(() => {
'use strict';
const C=window.CoverStudio;
C.mobAssemblers.push(r=>{
 const {species:k,family,pose,put,node,head,leg,side,sides,root,move,clock,wave,swing,tex}=r;
 if(family==='dragon'){
  const {wingSpread=100,wingLift=0,neckCurl=0,neckPitch=0,tailCurl=0,tailPitch=0}=r.a;
  const fold=1-wingSpread/100;
  const roar=pose==='roar',eyes=tex('enderdragon/dragon_eyes');
  const torso=node('torso',[0,0,-10],[-4+wave*3*move,0,0]);
  put(torso,[0,0,-5],[24,24,64],0,0);
  for(const z of [-26,-6,14])put(torso,[0,15,z],[2,6,12],220,53);
  function chain(n,z,dir){
   let parent=torso;
   for(let i=0;i<n;i++){
    const pitch=dir===1?(i?-1:roar?-24:-11):Math.sin(clock-i*.36)*4.5;
    const yaw=dir===1?Math.sin(i*.6+clock)*3:-5+Math.cos(clock*.5-i*.3)*7;
    parent=node((dir===1?'neck':'tail')+(i+1),[0,i?0:4,i?dir*10:z],[
     pitch+(dir===1?neckPitch:-tailPitch)/n,yaw+(dir===1?neckCurl:-tailCurl)/n,0],parent);
    put(parent,[0,0,dir*5],[10,10,10],192,104);
    put(parent,[0,7,dir*5],[2,4,6],48,0);
   }
   return parent;
  }
  const neck=chain(5,24,1);chain(12,-36,-1);
  const skull=head([0,0,11],[roar?-12:19,0,0],neck);
  put(skull,[0,0,2],[16,16,16],112,30);
  if(eyes&&r.a.eyeLight>0)put(skull,[0,0,2],[16,16,16],112,30,{image:eyes,pad:.08,luminous:r.a.eyeLight});
  put(skull,[0,-1.5,16],[12,5,16],176,44);
  put(node('jaw',[0,-4,8],[roar?29+wave*13:6,0,0],skull),[0,-2,8],[12,4,16],176,65);
  for(const x of sides){
   put(skull,[4*x,10,1],[2,4,6],0,0);put(skull,[4*x,2,20],[2,2,4],112,0);
   const flip={mirror:x>0},sweep=pose==='dive'?50:9;
   const flap=pose==='stride'?45*wave:pose==='dash'?3:20;
   const wing=node(side(x,'Wing'),[12*x,10,19],[5,(sweep+(78-sweep)*fold)*x,x*(flap+wingLift-12*fold)],torso);
   put(wing,[28*x,0,0],[56,8,8],112,88,flip);put(wing,[28*x,0,-30],[56,0,56],-56,88,flip);
   const tip=node(side(x,'Tip'),[56*x,0,0],[0,x*(10+fold*17),x*((pose==='dash'?-4:-28+move*wave*17)-fold*93)],wing);
   put(tip,[28*x,0,0],[56,4,4],112,136,flip);put(tip,[28*x,0,-30],[56,0,56],-56,144,flip);
   const fore=node(side(x,'Foreleg'),[12*x,-4,19],[74,0,0],torso);
   put(fore,[0,-8,0],[8,24,8],112,104);
   const shin=node(side(x,'Leg',1),[0,-20,1],[-29,0,0],fore);
   put(shin,[0,-11,0],[6,24,6],226,138);
   put(node(side(x,'Foot',1),[0,-23,0],[43,0,0],shin),[0,-2,4],[8,4,16],144,104);
   const hind=node(side(x,'Hindleg'),[16*x,0,-21],[57,0,0],torso);
   put(hind,[0,-12,0],[16,32,16],0,0);
   const ankle=node(side(x,'Leg',2),[0,-29,4],[29,0,0],hind);
   put(ankle,[0,-14,-6],[12,32,12],196,0);
   put(node(side(x,'Foot',2),[0,-29,-4],[43,0,0],ankle),[0,-3,8],[18,6,24],112,0);
  }
 }else if(family==='strider'){
  const tremor=pose==='shiver'?wave*8:0;
  const face=head([0,23,0],[0,0,tremor+swing*.09]);
  put(face,[0,-1,0],[16,14,16],0,0);
  for(const x of sides){
   leg(side(x,'Leg'),[4*x,16,0],x*swing,[4,16,4],0,x<0?32:55);
   for(let i=0;i<3;i++){
    const hair=node(side(x,'Tendril',i+1),[8*x,5-4.5*i+(x>0?1:0),0],[0,0,-x*([50,65,70][i]+tremor+move*wave*8)],face);
    put(hair,[x*6,0,0],[12,0,16],16,33+i*16,{mirror:x<0});
   }
  }
 }else if(family==='shulker'){
  const h=pose==='hide'?0:pose==='open'?12:7;
  put(node('base',[0,4,0]),[0,0,0],[16,8,16],0,28,{twoSided:true});
  put(node('lid',[0,10+h,0],[0,pose==='open'?22:0,0]),[0,0,0],[16,12,16],0,0,{twoSided:true});
  put(head([0,9.5,0]),[0,0,0],[6,6,6],0,52);
 }else if(family==='sulfur'){
  const t=pose==='bounce'?wave*12:0;
  const inside=tex('sulfur_cube/sulfur_cube_inner');
  if(inside)put(node('core',[0,9,0],[t,t,0]),[0,0,0],[16,16,16],0,36,{image:inside});
  put(node('shell',[0,9,0],[0,0,-t*.52]),[0,0,0],[18,18,18],0,0);
 }else if(family==='crawler'){
  const beetle=k==='silverfish';
  const rows=beetle?[[3,2,2,0,0],[4,3,2,0,4],[6,4,3,0,9],[3,3,3,0,16],[2,2,3,0,22],[2,1,2,11,0],[1,1,2,13,4]]:
   [[4,3,2,0,0],[6,4,5,0,5],[3,3,1,0,14],[1,2,1,0,18]];
  let z=beetle?8.5:4.5;
  for(const [i,[w,h,d,u,v]] of rows.entries()){
   z-=d*.5;
   const spin=move*Math.sin(clock-i*1.65);
   const piece=node('segment'+(i+1),[spin*.86,h/2,z],[0,spin*16,0]);
   put(piece,[0,0,0],[w,h,d],u,v);
   if(beetle){
    if(i===2)put(piece,[0,2,0],[10,8,3],20,0);
    if(i===4)put(piece,[0,1.5,0],[4,4,3],20,11);
    if(i===1)put(piece,[0,1.5,0],[6,5,2],20,18);
   }
   z-=d*.5;
  }
 }else return false;
 return true;
});
})();
