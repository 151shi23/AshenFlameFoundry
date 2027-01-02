/* Humanoids that differ from the player atlas. Clothing and luminous
   masks share the joint of the corresponding surface. */
(() => {
'use strict';
const C=window.CoverStudio;
C.mobAssemblers.push(r=>{
 const {root,node,pose,side,species:k,family,put,head,leg,sides,swing,wave,a,tex}=r;
 const raise=pose==='raise',sit=pose==='sit';
 if(family==='stand'){
  const frame=node('torso',[0,12,0]);
  put(head([0,23,0]),[0,3.5,0],[2,7,2],0,0);put(frame,[0,10.5,0],[12,3,3],0,26);
  put(frame,[0,1,0],[8,2,2],0,48);put(root,[0,.5,0],[12,1,12],0,32);
  for(const x of sides){
   put(frame,[2*x,5.5,0],[2,7,2],x>0?48:16,x>0?16:0);
   const arm=node(side(x,'Arm'),[6*x,22,0],[swing*x,0,x*(raise&&x<0?149+wave*26:8)]);
   put(arm,[0,-4,0],[2,12,2],x>0?32:24,x>0?16:0,{mirror:x>0});
   leg(side(x,'Leg'),[1.9*x,12,0],-swing*x,[2,11,2],x>0?40:8,x>0?16:0,{mirror:x>0});
  }
 }else if(family==='copper'){
  const eyes=tex('copper_golem/copper_golem_eyes'+(a.mobLook==='classic'?'':'_'+a.mobLook));
  const y=sit?2:5,torso=node('torso',[0,y,0]);
  put(torso,[0,3,0],[8,6,6],0,15);
  const skull=head([0,6,0],[0,0,0],torso);
  put(skull,[0,2.5,0],[8,5,10],0,0,{pad:.015});
  if(eyes)put(skull,[0,2.5,0],[8,5,10],0,0,{image:eyes,pad:.03,luminous:60});
  put(node('nose',[0,2,5],[0,0,0],skull),[0,-1.5,0],[2,3,2],56,0);
  const rod=node('antenna',[0,5,0],[0,0,0],skull);
  put(rod,[0,2,0],[2,4,2],37,8,{pad:-.015});put(rod,[0,6,0],[4,4,4],37,0,{pad:-.015});
  for(const x of sides){
   const arm=node(side(x,'Arm'),[5.5*x,6,0],[raise?-99+wave*14:sit?-27:swing*x,0,x*(sit?16:0)],torso);
   put(arm,[0,-4,0],[3,10,4],x<0?36:50,16);
   leg(side(x,'Leg'),[x*2,y,0],sit?-90:-swing*x,[4,5,4],x>0?16:0,27);
  }
 }else if(family==='creaking'){
  const chest=node('torso',[-1,19,0],[0,swing*.2,0]);
  const skull=head([-3,11,0],[0,0,0],chest),eyes=tex('creaking/creaking_eyes');
  put(skull,[0,5,0],[6,10,6],0,0);put(skull,[0,11.5,0],[6,3,6],28,31);
  if(eyes)put(skull,[0,5,0],[6,10,6],0,0,{pad:.019,image:eyes,luminous:120});
  put(skull,[7.5,6,0],[9,14,0],12,40);put(skull,[-7.5,7,0],[9,14,0],34,12);
  put(chest,[3,3.5,-.5],[6,13,5],0,16);put(chest,[-3,7.5,-.5],[6,7,5],24,0);
  const ra=node('rightArm',[-7.5,9.5,-1.5],[raise?-82+wave*10:-swing,0,-4],chest);
  put(ra,[0,-9,0],[3,21,3],22,13);put(ra,[0,-21.5,0],[3,4,3],46,0);
  const la=node('leftArm',[7.5,9,-.5],[raise?-104-wave*9:swing,0,3],chest);
  put(la,[0,-7,0],[3,16,3],30,40);put(la,[0,3,0],[3,4,3],52,12);put(la,[0,-17,0],[3,4,3],52,19);
  const ll=leg('leftLeg',[1.5,16,-.5],-swing,[3,16,3],42,40);
  put(ll,[1,-15.7,0],[5,0,9],45,55);
  const rl=node('rightLeg',[-2.5,17.5,-.5],[swing,0,0]);
  put(rl,[0,-8,0],[3,19,3],0,34);put(rl,[0,3,0],[3,3,3],12,34);put(rl,[-1,-17.2,0],[5,0,9],45,46);
 }else if(family==='piglin'){
  const skull=head([0,24,0]);
  put(skull,[0,4,0],[10,8,8],0,0);put(skull,[0,2,4.5],[4,4,1],31,1);
  put(root,[0,18,0],[8,12,4],16,16);put(root,[0,18,0],[8,12,4],16,32,{pad:.23});
  for(const x of sides){
   const left=x>0;
   put(skull,[x*2.5,1,4.5],[1,2,1],2,left?4:0);
   if(left||k!=='zombified_piglin')put(node(side(x,'Ear'),[x*4.5,6,0],[0,0,x*(30+swing*.29)],skull),[x*.5,-2.5,0],[1,5,4],left?51:39,6);
   const arm=node(side(x,'Arm'),[x*6,22,0],[x*swing,0,x*(raise?141+wave*12:4)]);
   const lower=node(side(x,'Leg'),[x*2,12,0],[-x*swing,0,0]);
   put(arm,[0,-4,0],[4,12,4],left?32:40,left?48:16);
   put(arm,[0,-4,0],[4,12,4],left?48:40,left?48:32,{pad:.22});
   put(lower,[0,-6,0],[4,12,4],left?16:0,left?48:16);
   put(lower,[0,-6,0],[4,12,4],0,left?48:32,{pad:.22});
  }
 }else if(k==='bogged'||k==='stray'||k==='parched'||k==='zombie_villager'){
  const vill=k==='zombie_villager',headBox=head([0,24,0]);
  const outer=tex(vill?'zombie_villager/type/plains':'skeleton/'+k+'_overlay');
  const layer=(b,mid,size,u,v,opt={})=>{
   put(b,mid,size,u,v,opt);
   if(outer)put(b,mid,size,u,v,{...opt,pad:(opt.pad||0)+(vill?.19:.27),image:outer});
  };
  layer(headBox,[0,vill?5:4,0],[8,vill?10:8,8],0,0);
  if(vill){
   put(headBox,[0,1,5],[2,4,2],24,0);
   put(headBox,[0,5,0],[8,10,8],32,0,{pad:.5});
   layer(root,[0,14,0],[8,20,6],0,38,{pad:.1});
  }
  layer(root,[0,18,0],[8,12,vill?6:4],16,vill?20:16);
  for(const x of sides){
   const arm=node(side(x,'Arm'),[x*(vill?6:5),22,0],[raise?-135+wave*14*x:vill?-84+x*swing*.21:x*swing,0,0]);
   const thigh=node(side(x,'Leg'),[2*x,12,0],[-x*swing,0,0]);
   const dims=vill?[4,12,4]:[2,12,2];
   layer(arm,[0,-4,0],dims,vill?44:40,vill?22:16,{mirror:x>0});
   layer(thigh,[0,-6,0],dims,0,vill?22:16,{mirror:x>0});
  }
  if(k==='bogged')for(const [i,p] of [[3,8,-3],[-3,8,3],[-2,1,-4]].entries()){
   const stem=node('mushroom'+(i+1),p,[i===2?-90:0,45,0],headBox);
   for(const y of [0,90])put(node('',[0,0,0],[0,y,0],stem),[0,1.5,0],[6,4,0],50,16+i*6);
  }
 }else return false;
 return true;
});
})();
