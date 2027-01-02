/* Wing roots and tips are separate nodes. Steering the torso also
   rotates attached membranes, feet, head and tail. */
(() => {
'use strict';
const C=window.CoverStudio;
C.mobAssemblers.push(r=>{
 const {family,species,root,pose,clock,wave,move,node,head,put,side,sides,tex,leg}=r;
 const still=pose==='idle',dive=pose==='dive',flap=pose==='dash'?1:pose==='stride'?wave:.22;
 if(family==='fairy'){
  const vex=species==='vex',raise=pose==='raise',back=node('torso',[0,6,0],[dive?23:16+wave*move*10,0,0]);
  put(back,[0,-2,0],[3,4,2],0,10);put(back,[0,vex?-3.5:-2.5,0],[3,5,2],0,16,{pad:-.2});
  put(head([0,0,0],[-13,0,0],back),[0,2.5,0],[5,5,5],0,0);
  for(const x of sides){
   const arm=node(side(x,'Arm'),[1.75*x,vex?-.25:-.5,0],[raise?-132:-(vex?32:48),0,x*(raise?38:12+move*7)],back);
   put(arm,[.25*x,-1.5,0],[vex?2:1,4,2],23,x>0?6:0,{pad:vex?-.1:-.01});
   const wing=node(side(x,'Wing'),[.5*x,-1,-1],[24,x*(-42-34*flap),-x*9],back);
   put(wing,[0,-2.5,-4],[0,5,8],16,14,{mirror:vex&&x>0});
  }
 }else if(family==='bat'){
  const hanging=pose==='hang';
  const torso=node('torso',[0,6,0],[hanging?180:49+move*wave*9,0,0]);
  put(torso,[0,-2.5,0],[3,5,2],0,0);
  const skull=head([0,0,0],[hanging?-10:-44,hanging?180:0,0],torso);
  put(skull,[0,1.5,0],[4,3,2],0,7);
  put(node('foot',[0,-5,0],[hanging?0:45,0,0],torso),[0,-1,0],[3,2,0],16,16);
  for(const x of sides){
   put(node(side(x,'Ear'),[x*1.5,2,0],[0,0,-x*6],skull),[x,1.5,0],[3,5,0],x>0?8:1,15);
   const swivel=hanging?76:dive?37:still?11:24-22*flap;
   const wing=node(side(x,'Wing'),[1.5*x,0,0],[0,swivel*x,x*(hanging?0:pose==='stride'?wave*25:7)],torso);
   put(wing,[x,-1.5,0],[2,7,0],12,x>0?7:0);
   put(node(side(x,'Tip'),[2*x,0,0],[0,x*(hanging?65:wave*move*17),-x*move*8],wing),[3*x,-2,0],[6,8,0],16,x>0?8:0);
  }
 }else if(family==='parrot'){
  const perch=pose==='perch'||pose==='look';
  const chest=node('torso',[0,7.5,3],[perch?28:54,0,0]);
  put(chest,[0,-3,0],[3,6,3],2,8);
  const skull=head([0,.65,0],[perch?-27:-49,0,pose==='look'?23:0],chest);
  put(skull,[0,0,0],[2,3,2],2,2);put(skull,[0,2,1],[2,1,4],10,0);
  put(skull,[0,.5,1.5],[1,2,1],11,7);put(skull,[0,.75,2.45],[1,2,1],16,7);
  put(node('crest',[0,2.15,-.15],[-13,0,0],skull),[0,1.5,0],[0,5,4],2,18);
  put(node('tail',[0,-5.2,-1.5],[perch?30:24+wave*16,0,0],chest),[0,-1,.5],[3,4,1],22,1);
  for(const x of sides){
   const wing=node(side(x,'Wing'),[1.5*x,-.18,0],[-12,180,x*(perch?6:72+flap*32)],chest);
   put(wing,[0,-2.5,0],[1,5,3],19,8);
   leg(side(x,'Leg'),[x,-5,.7],perch?-30:17,[1,2,1],14,18,{},chest);
  }
 }else if(family==='breeze'){
  const wind=tex('breeze/breeze_wind'),eyes=tex('breeze/breeze_eyes'),burst=pose==='dash';
  const rise=burst?-2:pose==='stride'?2.4+wave:0;
  const skull=head([0,20+rise,0],[burst?17:0,0,0]);
  for(const [mid,sz,u,v] of [[[0,4,0],[8,8,8],0,0],[[0,3.5,2.2],[10,3,4],4,24]]){
   put(skull,mid,sz,u,v);
   if(eyes&&r.a.eyeLight>0)put(skull,mid,sz,u,v,{image:eyes,pad:.018,luminous:r.a.eyeLight});
  }
  for(let i=0;i<3;i++){
   const angle=clock+i*2*Math.PI/3,dist=burst?7:5;
   const rod=node('blade'+(i+1),[Math.sin(angle)*dist,19+rise,Math.cos(angle)*dist],[burst?-32:22.5,angle*180/Math.PI,0]);
   put(rod,[0,-4,0],[2,8,2],0,17);
  }
  if(wind)for(const [i,bands] of [[[5,7,1,83]],[[12,6,74,28],[8,6,78,32],[5,6,49,71]],[[18,8,0,0],[12,8,6,6],[5,8,105,57]]].entries()){
   const ring=node('ring'+(i+1),[Math.cos(clock+i)*1.2,[3.5,10,17][i]+rise*i/2,Math.sin(clock+i)*1.2],[0,clock*57.3+i*29,0]);
   for(const [w,h,u,v] of bands)put(ring,[0,0,0],[w,h,w],u,v,{image:wind,atlas:128});
  }
 }else return false;
 return true;
});
})();
