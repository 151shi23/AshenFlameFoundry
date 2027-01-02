/* Long-necked and large quadrupeds. Each movable subassembly shares
   the same local root in flat and perspective views. */
(() => {
'use strict';
const C=window.CoverStudio;
C.mobAssemblers.push(r=>{
 const {family,species,pose,node,head,leg,legKey,side,sides,swing,wave,move,put,tex,root}=r;
 const rear=pose==='rear',sit=pose==='sit',down=pose==='graze',ram=pose==='charge';
 if(family==='horse'){
  const long=species==='donkey'||species==='mule',rise=rear?45+wave*8:0;
  const body=node('torso',[0,16,-8],[-rise,0,0]);
  put(body,[0,0,9],[10,10,22],0,32,{pad:.05});
  const neck=node('neck',[0,down?2:4,down?21:20],[down?62+wave*4:30+rise*.63,0,0],body);
  put(neck,[0,0,-1.5],[4,12,7],0,35);
  if(!long)put(node('mane',[0,1,-5.95],[0,0,0],neck),[0,2,0],[2,16,2],56,36);
  const skull=head([0,6,0],[down?6:0,0,0],neck);
  put(skull,[0,2.5,-1.5],[6,5,7],0,13);
  put(skull,[0,2.5,4.5],[4,5,5],0,25);
  for(const x of sides){
   if(species!=='skeleton_horse'){
    const ear=node(side(x,'Ear'),[(long?1.25:1.55)*x,4,-4.5],[long?15:0,0,long?-x*15:0],skull);
    put(ear,[0,long?3.5:1.5,0],[2,long?7:3,1],long?0:19,long?12:16,{pad:-.001});
   }
   leg(side(x,'Foreleg'),[3*x,-5,18],rear?-32+x*26:x*swing,[4,11,4],48,21,{mirror:x>0},body);
   leg(side(x,'Hindleg'),[3*x,11,-8],rear?-6:-x*swing,[4,11,4],48,21,{mirror:x>0});
  }
  if(species!=='skeleton_horse')put(node('tail',[0,2,-1],[30+wave*move*20+rise,0,move*12],body),[0,-7,-2],[3,14,4],42,36);
 }else if(family==='camel'){
  const base=sit?3.2:20;
  const body=node('torso',[0,base,0]);
  put(body,[0,6,.5],[15,12,27],0,25);
  put(body,[0,14.5,.5],[9,5,11],74,0);
  put(node('tail',[0,9,-13],[sit?46:8,0,move*wave*18],body),[0,-7,0],[3,14,0],122,0);
  const neck=node('neck',[0,3,10],[down?49:move*wave*6,0,0],body);
  put(neck,[0,3,5.5],[7,8,19],60,24);
  const skull=head([0,14,11.5],[down?-37:0,0,0],neck);
  put(skull,[0,0,0],[7,14,7],21,0);
  put(skull,[0,4.5,6.5],[5,5,6],50,0);
  for(const x of sides){
   put(node(side(x,'Ear'),[2.5*x,6,-2],[0,0,x*4],skull),[x,0,0],[3,1,2],x>0?45:67,0);
   for(const z of sides){
    const front=z>0,u=front?0:(x>0?58:94),v=front?(x>0?0:26):16;
    leg(legKey(x,z),[x*(sit?4.2:4.9),sit?2.51:21,z*(sit?10.5:10)+.5],sit?90*z:swing*x*z,[5,21,5],u,v);
   }
  }
 }else if(family==='llama'){
  const wrap=species==='trader_llama'&&tex('equipment/llama_body/trader_llama');
  const coat=(p,at,sz,u,v)=>{
   put(p,at,sz,u,v);if(wrap)put(p,at,sz,u,v,{image:wrap,pad:.27});
  };
  coat(node('torso',[0,17,-1],[90,0,0]),[0,0,0],[12,18,10],29,0);
  const skull=head([0,15,6],[pose==='alert'?-16:down?19:0,0,0]);
  coat(skull,[0,7,3],[8,18,6],0,14);
  coat(skull,[0,12,5.5],[4,4,9],0,0);
  for(const x of sides){
   coat(node(side(x,'Ear'),[2.5*x,16,3],[0,0,-x*4],skull),[0,1.5,0],[3,3,2],17,0);
   for(const z of sides)coat(node(legKey(x,z),[3.5*x,14,z*5.5-.5],[swing*x*z,0,0]),[0,-7,0],[4,14,4],29,29);
  }
 }else if(family==='hoglin'){
  put(root,[0,17,0],[16,14,26],1,1);
  if(species!=='zoglin')put(node('mane',[0,24,5]),[0,2,0],[0,10,19],90,33);
  const skull=head([0,22,12],[ram?10+wave*9:down?26:50,0,0]);
  put(skull,[0,0,9.5],[14,6,19],61,1);
  for(const x of sides){
   put(node(side(x,'Ear'),[6*x,2,3],[0,0,-x*(40+wave*move*13)],skull),[3*x,.5,0],[6,1,4],1,x<0?1:6);
   put(node(side(x,'Horn'),[7*x,-2,12],[0,0,0],skull),[0,5.5,0],[2,11,2],x<0?10:1,13);
   leg(side(x,'Foreleg'),[4*x,14,8.5],x*(ram?33:swing),[6,14,6],x>0?41:66,42);
   leg(side(x,'Hindleg'),[5*x,11,-10],-x*(ram?33:swing),[5,11,5],x>0?0:21,45);
  }
 }else if(family==='ravager'){
  const roar=pose==='roar',neck=node('neck',[0,31,-5.5],[ram?26:roar?-21:0,0,0]);
  put(neck,[0,-4,9],[10,10,18],68,73);
  const skull=head([0,-16,17],[ram?-21:roar?3:0,0,0],neck);
  put(skull,[0,10,6],[16,20,16],0,0);
  put(skull,[0,2,16],[4,8,4],0,0);
  put(node('jaw',[0,2,-2],[roar?30+wave*12:7,0,0],skull),[0,-1.5,8],[16,3,16],0,36);
  const back=node('torso',[0,23,-2],[90,0,0]);
  put(back,[0,2,3],[14,16,20],0,55);put(back,[0,-12.5,2],[12,13,18],0,91);
  for(const x of sides){
   put(node(side(x,'Horn'),[9*x,14,8],[63,0,0],skull),[0,7,0],[2,14,4],74,55,{mirror:x>0});
   for(const z of sides){
    const legBone=node(legKey(x,z),[x*8,25,z*11.5-6.5],[x*z*(ram?27:swing*.65),0,0]);
    put(legBone,[0,-6.5,0],[8,37,8],z>0?64:96,0,{mirror:x>0});
   }
  }
 }else if(family==='sniffer'){
  const sniff=pose==='dig',body=node('torso',[0,19,0],[sniff?7:0,0,0]);
  put(body,[0,-.5,0],[25,29,40],62,68);
  put(body,[0,2,0],[25,24,40],62,0,{pad:.5});
  put(body,[0,-12,0],[25,0,40],87,68);
  const skull=head([0,-6.5,19.48],[sniff?19+wave*6:down?-17:0,0,0],body);
  put(skull,[0,-1.5,6],[13,18,11],8,15);put(skull,[0,-7.5,6],[13,0,11],8,4);
  put(node('nose',[0,4.5,11.5],[wave*(sniff?19:6),0,0],skull),[0,1,4.5],[13,2,9],10,45);
  put(node('jaw',[0,-2.5,12.5],[0,0,0],skull),[0,1,3.5],[13,12,9],10,57);
  for(const x of sides){
   put(node(side(x,'Ear'),[6.51*x,7.5,4.51],[0,0,0],skull),[.5*x,-9.5,.5],[1,19,7],x>0?2:48,0);
   for(const [i,name] of ['Foreleg','Midleg','Hindleg'].entries())leg(side(x,name),[7.5*x,10,(1-i)*15],(i===1?-1:1)*swing*x,[7,10,8],x>0?0:32,87+18*i);
  }
 }else return false;
 return true;
});
})();
