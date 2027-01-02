/* Land animals. Heads, tails and legs rotate about the anatomical
   attachment, not the centre of the enclosing sprite. */
(() => {
'use strict';
const C=window.CoverStudio;
C.mobAssemblers.push(r=>{
 const {species:k,family,put,node,head,leg,side,legKey,sides,pose,wave,move,swing,src}=r;
 const sit=pose==='sit',low=pose==='graze',alert=pose==='alert';
 if(family==='feline'){
  const sneak=pose==='stalk',y=sit?7:sneak?6:9,roll=sit?32:0;
  put(node('torso',[0,y,0],[90-roll,0,0]),[0,0,0],[4,16,6],20,0);
  const skull=head([0,y+(sit?4:low?-2:0),sit?6:9],[sneak?-9:0,0,0]);
  put(skull,[0,0,.5],[5,4,5],0,0);
  put(skull,[0,-1,3.5],[3,2,2],0,24);
  for(const x of sides){
   put(node(side(x,'Ear'),[1.5*x,2,-1],[0,0,x*(sneak?-22:0)],skull),[0,.5,0],[1,1,2],x<0?0:6,10);
   leg(side(x,'Foreleg'),[1.2*x,sneak?7:10,5],sneak?38:5+x*swing,[2,10,2],40,0);
   leg(side(x,'Hindleg'),[1.1*x,sit?1.2:sneak?4:6,sit?-4:-6],sit?-88:sneak?-43:-x*swing,[2,6,2],8,13);
  }
  const tail=node('tail',[0,sit?3:y,sit?-6:-7.8],[sit?76:sneak?94:move?75:55,0,0]);
  put(tail,[0,-4,0],[1,8,1],0,15);
  put(node('tailTip',[0,-8,0],[sit?17:54+wave*18,0,move*wave*22],tail),[0,-4,0],[1,8,1],4,15,{pad:-.02});
 }else if(family==='wolf'){
  const y=sit?7.5:10;
  put(node('torso',[0,y,-2],[sit?48:90,0,0]),[0,0,0],[6,9,6],18,14);
  put(node('chest',[0,sit?11.35:10,3],[sit?71:90,0,0]),[0,-.3,-.5],[8,6,7],21,0);
  const skull=head([0,sit?12.3:low?8:10.5,sit?6.65:7],[alert?-12:0,0,alert?13:0]);
  put(skull,[0,0,0],[6,6,4],0,0);put(skull,[0,-1.5,3],[3,3,4],0,10);
  const tail=node('tail',[0,sit?4:11,sit?-4.4:-6],[sit?70:alert?122:46+wave*12*move,move*17*wave,0]);
  put(tail,[0,-4,0],[2,8,2],9,18);
  for(const x of sides){
   put(node(side(x,'Ear'),[2*x,3,-1],[0,0,alert?0:x*6],skull),[0,1,.5],[2,2,1],16,14);
   leg(side(x,'Foreleg'),[1.5*x,8,4],swing*x,[2,8,2],0,18,{mirror:x<0});
   leg(side(x,'Hindleg'),[1.5*x,sit?1.2:8,sit?-5:-6],sit?-90:-swing*x,[2,8,2],0,18,{mirror:x<0});
  }
 }else if(family==='fox'){
  const curl=pose==='curl',y=curl?3.15:sit?5.6:7.2;
  put(node('torso',[0,y,-3.5],[sit?48:90,0,0]),[0,0,0],[6,11,6],24,15);
  const skull=head([0,sit?9:low?5.4:y,sit?1.4:2.6],[0,curl?39:0,curl?-8:0]);
  put(skull,[0,-1,2],[8,6,6],1,5);put(skull,[0,-3,6.5],[4,2,3],6,18);
  for(const x of sides){
   put(node(side(x,'Ear'),[x*3,2,3],[0,0,x*5],skull),[0,1,.5],[2,2,1],x<0?8:15,1);
   if(!curl){
    leg(side(x,'Foreleg'),[x*2,6,.1],x*swing,[2,6,2],x<0?13:4,24);
    leg(side(x,'Hindleg'),[x*2,sit?1.35:6,-7],sit?-87:-x*swing,[2,6,2],x<0?13:4,24);
   }
  }
  const tail=node('tail',[0,sit?3:y,-8.3],[sit||curl?89:move?94:75,sit?-66:curl?113:wave*move*20,0]);
  put(tail,[0,-4.5,.5],[4,9,5],30,0);
 }else if(family==='rabbit'){
  const old=src.height*2===src.width,tuck=26+wave*move*34;
  const spine=node('torso',[0,1,-4],[low?0:-tuck,0,0]);
  if(old){
   put(spine,[0,2.5,4.5],[6,5,10],0,0);
   put(node('tail',[0,4,0],[36,0,0],spine),[0,0,-1.5],[3,3,3],52,6);
  }else{
   put(spine,[0,3,4],[8,6,10],0,0);
   put(node('tail',[0,5,-1],[0,0,0],spine),[0,.9,0],[4,4,4],20,16);
  }
  const skull=head([0,old?5:5.3,8.1],[low?0:tuck-(alert?9:0),0,0],spine);
  put(skull,[0,.5,1.5],[5,old?4:5,5],old?32:0,old?0:16);
  if(old)put(skull,[0,.2,4.5],[1,1,1],32,9);
  for(const x of sides){
   const ear=node(side(x,'Ear'),[1.5*x,2.3,.8],[alert?3:-20+wave*move*22,0,-x*(alert?2:12)],skull);
   put(ear,[0,2.6,0],[2,5,1],old?(x>0?58:52):(x>0?32:26),0);
   leg(side(x,'Foreleg'),[2*x,old?3.1:1.6,6],low?-52:tuck-7-move*30,[2,old?7:4,2],old?8:(x<0?36:44),old?15:18,{},spine);
   const hind=node(side(x,'Hindleg'),[x*(old?2.9:3),.56,-4],[move?-wave*47*move:0,22*x,0]);
   if(old)put(hind,[0,3.2,1],[2,4,5],x<0?30:16,15);
   put(hind,[0,0,2],[2,1,old?7:6],old?(x<0?18:0):(x<0?20:36),old?23:24);
  }
 }else if(family==='armadillo'){
  if(pose==='curl'){
   put(node('shell',[0,5,1]),[0,0,0],[10,10,10],0,0);
  }else{
   const torso=node('shell',[0,6,0]);
   put(torso,[0,0,0],[8,8,12],0,20,{pad:.3});put(torso,[0,0,0],[8,8,12],0,40);
   const skull=head([0,5,7],[-22.5,0,0]);
   put(skull,[0,-1.5,0],[3,5,2],43,15);
   for(const x of sides){
    put(node(side(x,'Ear'),[1.5*x,1,.65],[33,-22*x,-4*x],skull),[x,.5,0],[2,5,0],x>0?47:43,10);
    for(const z of sides)leg(legKey(x,z),[2*x,3,z*4],x*z*swing,[2,3,2],x>0?42:51,z>0?43:31);
   }
   put(node('tail',[0,6,-5],[29+wave*move*16,0,0]),[0,-3,-.5],[1,6,1],44,53);
  }
 }else if(family==='goat'){
  const ram=pose==='charge';
  put(r.root,[0,11.5,-1],[9,11,16],1,1);
  put(node('chest',[0,11,2.5]),[0,0,0],[11,14,11],0,28);
  const skull=head([0,low?12:ram?14:18,8],[ram?70+wave*11:0,0,0]);
  put(node('nose',[0,0,0],[55,0,0],skull),[0,.5,3],[5,7,10],34,46);
  put(skull,[0,-8.5,3.5],[0,7,5],23,52,{mirror:true});
  for(const x of sides){
   put(node(side(x,'Ear'),[3.9*x,2,1.5],[0,0,-6*x],skull),[0,0,0],[3,2,1],2,61,{mirror:x>0});
   put(node(side(x,'Horn'),[1.5*x,1,1],[0,0,0],skull),[0,3.5,0],[2,7,2],12,55);
   leg(side(x,'Foreleg'),[2*x,10,4.5],x*(ram?22:swing),[3,10,3],x>0?49:35,2);
   leg(side(x,'Hindleg'),[2*x,6,-5.5],-x*swing,[3,6,3],x>0?36:49,29);
  }
 }else if(family==='panda'||family==='bear'){
  const panda=family==='panda',rear=pose==='rear',up=sit||rear;
  const base=node('torso',[0,up?(sit?9.6:11):14,up?-6:0],[up?-66:0,0,0]);
  const mid=up?8:0;
  const tube=node('spine',[0,0,mid],[90,0,0],base);
  if(panda)put(tube,[0,0,0],[19,26,13],0,25);
  else{
   put(tube,[0,-6,-1.5],[14,14,11],0,19);put(tube,[0,7,-2],[12,12,10],39,0);
  }
  const skull=head([0,low?-4:panda?-1.5:0,(panda?16:15)+mid],[up?62+wave*3:0,0,0],base);
  put(skull,[0,panda?0:-.5,-.5],panda?[13,10,9]:[7,7,7],0,panda?6:0);
  put(skull,[0,-2.5,panda?5:4.5],panda?[7,5,2]:[5,3,3],panda?45:0,panda?16:44);
  for(const x of sides){
   put(node(side(x,'Ear'),[(panda?6:3.5)*x,panda?4:3,0],[0,0,-5*x],skull),[0,1,0],panda?[5,4,1]:[2,2,1],panda?52:26,panda?25:0,{mirror:x>0});
   leg(side(x,'Foreleg'),[(panda?5.5:3.5)*x,panda?-5:-4,9+mid],up?[rear?-3:36,0,x*(rear?29+wave*18:5)]:swing*x,panda?[6,9,6]:[4,10,6],panda?40:50,panda?0:40,{},base);
   leg(side(x,'Hindleg'),[(panda?5.5:4.5)*x,sit?3.4:panda?9:10,up?-5:-9],sit?-84:-swing*x,panda?[6,9,6]:[4,10,8],panda?40:50,panda?0:22);
  }
 }else return false;
 return true;
});
})();
