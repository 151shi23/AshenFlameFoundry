/* Non-biped still models. Atlas coordinates are in logical texels. */
(() => {
'use strict';
const C=window.CoverStudio;
C.extraMobGeometry=({a,root,id,clock,swing,gaze,joint,cube,part,box,passengers,side,legKey,species})=>{
 const sides=[-1,1],raise=a.mobPose==='raise',wave=Math.sin(clock);
 const move=a.mobPose==='dash'?1:a.mobPose==='stride'?.55:0;
 if(id==='mob-happy-ghast'){
  // Local units are 1/16 of the body. The harness follows the body,
  // and the goggles pivot at the top front edge when lifted.
  cube(root,[0,8,0],[16,16,16],0,0);
  const harness=a.harness!=='none'&&C.tex('entity/equipment/happy_ghast_body/'+a.harness+'_harness');
  if(harness){
   box(root,[0,8,0],[16,16,16],harness,0,0,{pad:.085});
   const lifted=a.goggles==='raised'&&!a.riders;
   const goggles=joint([0,lifted?15:10,5.5],[lifted?-45:0,0,0],'goggles');
   box(goggles,[0,0,0],[16,5,5],harness,0,32,{pad:.15});
   if(a.riders)passengers(root);
  }
  for(const [i,h] of [5,7,4,5,5,7,8,8,5].entries()){
   const r=Math.floor(i/3),x=(i%3-1)*5+(r===1?-1.25:1.25),z=5-r*5;
   const bone=joint([x,1,z],[8+move*(18*Math.sin(clock+i)-z*3),0,move*x*4],'tentacle'+(i+1));
   cube(bone,[0,-h/2,0],[2,h,2],0,0);
  }
 }else if(id==='mob-phantom'){
  // The two wing sections pivot on separate joints, with the outer
  // membrane lagging behind the shoulder. Do not fill the alpha gaps.
  const diving=a.mobPose==='dash';
  const tilt=diving?21+wave*9:0;
  const body=joint([0,0,0],[tilt-5.7,0,0],'torso');
  cube(body,[0,.5,3.5],[5,3,9],0,8);
  const head=part(body,[0,-1,7],[11+gaze[0],gaze[1],0],'head');
  cube(head,[0,.5,2.5],[7,3,5],0,0);
  const eyes=C.tex('entity/phantom/phantom_eyes');
  if(eyes&&a.eyeLight>0)box(head,[0,.5,2.5],[7,3,5],eyes,0,0,{pad:.018,luminous:a.eyeLight});
  const tail=part(body,[0,2,-1],[-4+move*14*Math.sin(clock-.4),0,0],'tail');
  cube(tail,[0,-1,-3],[3,2,6],3,20);
  const end=part(tail,[0,-.5,-6],[move*18*Math.sin(clock-.9),0,0],'tailTip');
  cube(end,[0,-.5,-3],[1,1,6],4,29);
  for(const sign of sides){
   const flap=diving?13+wave*14:move?wave*25:2;
   const bend=diving?-24:move?Math.sin(clock-.85)*19:5;
   const wing=part(body,[2.5*sign,2,8],[0,0,sign*flap],side(sign,'Wing'));
   cube(wing,[3*sign,-1,-4.5],[6,2,9],23,12,{mirror:sign<0});
   const tip=part(wing,[sign*6,0,0],[0,sign*(diving?26:0),sign*bend],side(sign,'Tip'));
   cube(tip,[6.5*sign,-.5,-4.5],[13,1,9],16,24,{mirror:sign<0});
  }
 }else if(id==='mob-cow'||id==='mob-sheep'){
  const cow=id==='mob-cow',wool=!cow&&C.tex('entity/sheep/sheep_wool');
  const nibble=a.mobPose==='graze',drop=nibble?5+wave:0;
  const head=joint([0,18-drop,8],gaze,'head'),torso=joint([0,cow?15.5:15,0],[90,0,0],'torso');
  if(cow){
   cube(head,[0,1,2],[8,8,6],0,0);
   const warm=a.mobLook==='warm',cold=a.mobLook==='cold';
   cube(head,[0,-1.5,5.1],[6,3,2],cold?8:0,32);
   for(const side of sides){
    const mirror=side<0;
    if(warm){
     cube(head,[side*5.9,3,2],[4,2,2],27,0,{mirror});
     cube(head,[side*7,5,2],[2,2,2],39,0,{mirror});
    }else if(cold){
     cube(head,[side*5,3,2],[2,3,2],0,32,{mirror});
     cube(head,[side*5,1,2],[2,2,2],0,40,{mirror});
    }else cube(head,[4.5*side,4,1],[1,3,1],22,0,{mirror});
   }
   cube(torso,[0,0,0],[12,18,10],18,4);
   if(cold)cube(torso,[0,0,0],[12,18,10],20,32,{pad:.5});
   if(species==='mooshroom'){
    const m=C.tex('block/'+(a.mobLook==='brown'?'brown':'red')+'_mushroom');
    if(m)for(const [i,[parent,pos]] of [[head,[0,5,2]],[torso,[-2,4,-5]],[torso,[2,-5,-5]]].entries()){
     const stem=part(parent,pos,[i?-90:0,45,0],'mushroom'+(i+1));
     for(const angle of [0,90])box(part(stem,[0,0,0],[0,angle,0]),[0,4,0],[9,9,.04],m,0,0,{atlas:16,tiles:{side:[0,0,16,16]},faces:['front','back']});
    }
   }
  }else{
   cube(head,[0,0,3],[6,6,8],0,0);
   cube(torso,[0,0,0],[8,16,6],28,8);
   if(wool){
    box(head,[0,0,2],[6,6,6],wool,0,0,{pad:.6});
    box(torso,[0,0,0],[8,12,6],wool,28,8,{pad:1.75});
   }
  }
  for(const x of sides)for(const z of sides){
   const leg=joint([x*(cow?4:3),12,z*(cow?6:5)],[x*z*swing,0,0],legKey(x,z));
   cube(leg,[0,-6,0],[4,12,4],0,16,{mirror:x<0});
   if(wool)box(leg,[0,-3,0],[4,6,4],wool,0,16,{mirror:x<0,pad:.5});
  }
 }else if(id==='mob-villager'||id==='mob-evoker'){
  const civilian=id==='mob-villager',clothes=species==='villager'&&C.tex('entity/villager/type/plains');
  const garment=(bone,at,sz,u,v,mirror=false,tiles=null)=>{
   cube(bone,at,sz,u,v,{mirror,tiles});
   if(clothes)box(bone,at,sz,clothes,u,v,{mirror,tiles,pad:.17});
  };
  const head=joint([0,24,0],gaze,'head');
  cube(head,[0,5,0],[8,10,8],0,0);
  cube(head,[0,1,5],[2,4,2],24,0);
  if(species==='witch'){
   const hat=part(head,[0,10.03,0],[0,0,0],'hat');
   cube(hat,[0,-1,0],[10,2,10],0,64);
   const brim=part(hat,[.25,0,-.5],[-3,0,-1.5]);
   cube(brim,[0,2,0],[7,4,7],0,76);
   const cone=part(brim,[.25,4,-.5],[-6,0,-3]);
   cube(cone,[0,2,0],[4,4,4],0,87);
   cube(part(cone,[.25,4,-.5],[-12,0,-6]),[0,1,0],[1,2,1],0,95,{pad:.25});
   cube(head,[.5,.7,6.1],[1,1,1],0,0,{pad:-.25});
  }else if(species==='wandering_trader'||species==='illusioner'||species==='zombie_villager')cube(head,[0,5,0],[8,10,8],32,0,{pad:.5});
  garment(root,[0,18,0],[8,12,6],16,20);
  cube(root,[0,15,0],[8,18,6],0,38,{pad:.47});
  if(clothes)box(root,[0,15,0],[8,18,6],clothes,0,38,{pad:.53});
  // The folded sleeve texture is absent on pillagers. Their ordinary
  // arms are mapped on a different atlas strip. On folded robes attach
  // each half of the cuff to its own arm instead of floating between them.
  const folded=!raise&&species!=='pillager'?joint([0,24,1],[0,0,0],'chest'):null;
  for(const x of sides){
   garment(joint([2*x,12,0],[-x*swing,0,0],side(x,'Leg')),[0,-6,0],[4,12,4],0,22,x>0);
   if(raise){
    const arm=joint([5.75*x,22,0],[-26,0,x*(126+21*wave)],side(x,'Arm'));
    if(civilian){
     garment(arm,[0,-3,0],[4,8,4],44,22,x>0);
     cube(arm,[0,-8,0],[3.75,2,3.75],0,0,{tiles:{side:[9,9,3,2]}});
    }else cube(arm,[0,-4,0],[4,12,4],40,46,{mirror:x>0});
   }else if(folded){
    const arm=part(folded,[6*x,0,0],[-38,0,0],side(x,'Arm'));
    garment(arm,[0,-4,0],[4,8,4],44,22,x>0);
    const cuff=part(arm,[0,-7.2,0],[38,0,0]),t=x>0?4:0;
    garment(cuff,[-4*x,0,0],[4,4,4],40,38,false,{
     front:[44+t,42,4,4],back:[60-t,42,4,4],top:[44+t,38,4,4],
     bottom:[52+t,38,4,4],right:[40,42,4,4],left:[52,42,4,4]
    });
   }else cube(joint([5.9*x,22,0],[swing*x-9,0,4*x],side(x,'Arm')),[0,-4,0],[4,12,4],40,46,{mirror:x>0});
  }
 }else if(id==='mob-iron-golem'){
  const atlas=128,head=joint([0,30,3.5],gaze,'head');
  cube(head,[0,5,0],[8,10,8],0,0,{atlas});
  cube(head,[0,1,5],[2,4,2],24,0,{atlas});
  cube(root,[0,24,0],[18,12,11],0,40,{atlas});
  cube(root,[0,16,0],[9,5,6],0,70,{atlas,pad:.5});
  for(const x of sides){
   const arm=joint([11*x,28,0],[raise?-120-39*wave:swing*x*.65,0,raise?x*10:0],side(x,'Arm'));
   cube(arm,[0,-12,0],[4,30,6],60,x<0?21:58,{atlas});
   cube(joint([4*x,16,0],[-x*swing*.72,0,0],side(x,'Leg')),[0,-8,0],[6,16,5],x<0?37:60,0,{atlas});
  }
 }else if(id==='mob-snow-golem'){
  const body=joint([0,11,0],[0,swing*.75,0],'torso');
  cube(root,[0,6,0],[12,12,12],0,36);
  cube(body,[0,4,0],[10,10,10],0,16);
  cube(joint([0,19,0],gaze,'head'),[0,4,0],[8,8,8],0,0);
  for(const x of sides)cube(part(body,[4*x,5,0],[0,0,x*18],side(x,'Arm')),[x*6,0,0],[12,2,2],32,0,{mirror:x<0});
 }else if(id==='mob-ghast'){
  cube(root,[0,22,0],[16,16,16],0,0);
  for(let i=0;i<9;i++){
   const x=i%3-1,z=Math.floor(i/3)-1,len=[11,8,12,10,13,9,10,12,8][i];
   const tentacle=joint([x*5+z*.7,14,z*5],[8+move*25*Math.sin(i+clock)-move*z*16,0,move*x*21],'tentacle'+(i+1));
   cube(tentacle,[0,-len/2,0],[2,len,2],0,0);
  }
 }else if(id==='mob-squid'){
  cube(root,[0,25,0],[12,16,12],0,0);
  for(let i=0;i<8;i++){
   const t=i*Math.PI/4,leg=joint([5*Math.sin(t),17,5*Math.cos(t)],[0,45*i,0],'tentacle'+(i+1));
   cube(part(leg,[0,0,0],[-9-move*(36+25*Math.sin(clock+i*.33)),0,0]),[0,-9,0],[2,18,2],48,0);
  }
 }else if(id==='mob-spider'){
  const head=joint([0,8,3],gaze,'head'),eyes=C.tex('entity/spider/spider_eyes');
  cube(head,[0,0,3],[8,8,8],32,4);
  if(eyes&&a.eyeLight>0)box(head,[0,0,3],[8,8,8],eyes,32,4,{pad:.025,luminous:a.eyeLight});
  cube(root,[0,8,0],[6,6,6],0,0);
  cube(joint([0,8,-2],[0,0,0],'abdomen'),[0,0,-5],[10,8,10],0,12);
  for(const x of sides)for(let i=0;i<4;i++){
   const step=move*Math.sin(clock+i*Math.PI)*x;
   const swivel=joint([3*x,8,i*2-3],[0,x*(46-31*i+step*19),0],side(x,'Leg',i+1));
   const leg=part(swivel,[0,0,0],[0,0,-x*(27-step*15)]);
   cube(leg,[x*7,0,0],[16,2,2],18,0,{mirror:x>0});
  }
 }else if(id==='mob-magma'){
  const hop=a.mobPose==='bounce'?(1-Math.cos(clock))*.59:0;
  cube(root,[0,4+hop*3.5,0],[4,4,4],24,40);
  // The atlas runs down the first column before the second. Rows 2 and
  // 3 are the orange and yellow halves of the same pair of eyes.
  for(let i=0;i<8;i++)cube(joint([0,.5+(7-i)*(1+hop),0],[0,0,0],'layer'+(i+1)),[0,0,0],[8,1,8],Math.floor(i/4)*32,(i%4)*9);
 }else if(id==='mob-drowned'){
  const outer=C.tex('entity/zombie/drowned_outer_layer');
  const soaked=(bone,at,sz,u,v)=>{
   cube(bone,at,sz,u,v);
   if(outer)box(bone,at,sz,outer,u,v,{pad:.25});
  };
  soaked(joint([0,24,0],gaze,'head'),[0,4,0],[8,8,8],0,0);
  soaked(root,[0,18,0],[8,12,4],16,16);
  for(const x of sides){
   soaked(joint([6*x,24,0],[-82+x*(6+swing*.26),0,0],side(x,'Arm')),[0,-6,0],[4,12,4],x<0?40:32,x<0?16:48);
   soaked(joint([2*x,12,0],[-x*swing,0,0],side(x,'Leg')),[0,-6,0],[4,12,4],x<0?0:16,x<0?16:48);
  }
 }else if(id==='mob-bee'){
  const body=joint([0,6,0],[move*wave*11,0,0],'torso');
  cube(body,[0,0,0],[7,7,10],0,0);
  const dark={tiles:{side:[27,4,1,1]}};
  cube(body,[0,-.7,-5.8],[.6,.6,1.6],0,0,dark);
  for(const x of sides){
   const wing=part(body,[1.75*x,3.4,.4],[0,x*(move?14:58),x*(move?23+wave*48*move:9)],side(x,'Wing'));
   cube(wing,[x*3.5,0,-1.4],[7,.08,6],0,0,{tiles:{side:[8,18,7,6]},faces:['top','bottom'],mirror:x>0});
   const feeler=part(body,[2*x,3.5,3.8],[0,0,0],side(x,'Antenna'));
   cube(feeler,[0,.62,0],[.55,1.5,.55],0,0,dark);
   cube(feeler,[0,1.48,.53],[.55,.55,1.58],0,0,dark);
   for(const [i,z] of [-3,-1,1].entries())cube(part(body,[1.6*x,-3.5,z],[0,0,0],side(x,'Leg',i+1)),[0,-.6,0],[.64,1.45,.61],0,0,dark);
  }
 }else if(id==='mob-warden'){
  const atlas=128,roar=a.mobPose==='roar';
  const chest=joint([0,13,0],[roar?-12:7,0,0],'chest');
  cube(chest,[0,10.5,0],[18,21,11],0,0,{atlas});
  const heart=C.tex('entity/warden/warden_heart');
  if(heart)box(chest,[0,10.5,0],[18,21,11],heart,0,0,{atlas,pad:.04});
  const head=part(chest,[0,18,3.9],gaze,'head');
  cube(head,[0,6,1.2],[16,16,10],0,32,{atlas});
  for(const x of sides){
   cube(part(head,[8*x,9,2.2],[0,0,0],side(x,'Tendril')),[5*x,0,0],[10,10,.12],0,0,{atlas,tiles:{side:[58,x>0?6:38,10,10]}});
   const arm=part(chest,[13*x,18,0],[roar?-26:swing*x*.8,0,x*(roar?44+wave*12:5)],side(x,'Arm'));
   cube(arm,[0,-10,0],[8,28,8],x<0?0:44,x<0?58:50,{atlas});
   cube(joint([5.9*x,13,0],[-x*swing,0,0],side(x,'Leg')),[0,-6.5,0],[6,13,6],76,x<0?48:76,{atlas});
  }
 }else return false;
 return true;
};
})();
