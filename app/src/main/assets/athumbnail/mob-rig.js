/* Editable local joints. A preset is the rest transform for a still.
   Overrides are local to their parent, so a wing tip moves with its wing. */
(() => {
'use strict';
const C=window.CoverStudio;
const boneTitles={
 body:'整体',hat:'帽子',torso:'躯干',chest:'胸腔',neck:'脖颈',head:'头部',jaw:'下颌',nose:'鼻子',tongue:'舌头',
 tail:'尾巴',tailTip:'尾尖',spine:'脊柱',belly:'腹部',abdomen:'后腹',goggles:'护目镜',
 arm:'手臂',leg:'腿',wing:'翅膀',tip:'翼尖',foreleg:'前腿',hindleg:'后腿',midleg:'中腿',foot:'脚掌',
 headSide:'侧头',ear:'耳朵',fin:'鳍',flipper:'鳍足',antenna:'触角',rib:'肋骨',horn:'角',tendril:'触须',
 shell:'外壳',lid:'上壳',base:'下壳',face:'脸',eye:'眼睛',crest:'冠羽',mane:'鬃毛',throat:'喉囊',
 tentacle:'触手',segment:'体节',blade:'环柱',spike:'棘刺',core:'核心',ring:'旋风',layer:'岩层',claw:'爪',
 back:'背部',flank:'侧面',fluke:'尾鳍',dorsal:'背鳍',plate:'背甲',mushroom:'蘑菇',collar:'颈部',upper:'上身'
};
C.mobBoneTitle=key=>{
 const side=key.startsWith('left')?'左':key.startsWith('right')?'右':'';
 const part=key.replace(/^(left|right)([A-Z])/,(_,a,b)=>b.toLowerCase()),n=part.match(/\d+$/)?.[0]||'';
 return side+(boneTitles[part.slice(0,part.length-n.length)]||part)+(n?' '+n:'');
};
C.bonePair=key=>key.startsWith('left')?'right'+key.slice(4):key.startsWith('right')?'left'+key.slice(5):'';
C.mirrorJoints=bones=>Object.fromEntries(Object.entries(bones||{}).map(([key,d])=>[
 C.bonePair(key)||key,d.map((v,i)=>[1,2,3].includes(i)?-v:v)
]));
C.validMobBones=bones=>{
 if(!bones||typeof bones!=='object'||Array.isArray(bones)||Object.keys(bones).length>64)return false;
 return Object.entries(bones).every(([key,d])=>/^[a-z][a-zA-Z0-9]{0,23}$/.test(key)&&!Object.hasOwn(Object.prototype,key)&&!/[a-z]/i.test(C.mobBoneTitle(key))&&
  Array.isArray(d)&&(d.length===3||d.length===6)&&d.every((v,i)=>Number.isFinite(v)&&Math.abs(v)<=(i<3?180:16)));
};
// Broad pose controls are additive over the selected motion and under
// individual joint edits. A saved pose does not capture a scene target.
C.dragonDials={wingSpread:['双翼展开 (%)',0,100,100],wingLift:['双翼抬起 (°)',-65,65,0],
 neckCurl:['颈部左右弯曲 (°)',-110,110,0],neckPitch:['颈部上下弯曲 (°)',-85,85,0],
 tailCurl:['尾巴左右弯曲 (°)',-145,145,0],tailPitch:['尾巴上下弯曲 (°)',-95,95,0]};
C.creatureDials={bodyPitch:['身体俯仰 (°)',-90,90,0],mobRoll:['身体翻滚 (°)',-180,180,0]};
C.mobFields={...C.creatureDials,...C.dragonDials};
C.mobPoseFields=['mobPose','phase','headNod','headTurn','mobBones',...Object.keys(C.mobFields)];
C.dragonBase=-40;
const zero=[0,0,0];
C.mobSkeleton=(a,view,part,box,anchors,probe)=>{
 const mods=a.mobBones||{},markers=a.mobHandles||probe?new Map():null;
 const side=(x,part,i='')=>(x>0?'left':'right')+part+i;
 const legKey=(x,z)=>side(x,z>0?'Foreleg':'Hindleg');
 function make(key,parent,p,angle,offset){
  const m=key&&Object.hasOwn(mods,key)&&mods[key];
  const at=m&&m.length===6?p.map((v,i)=>v+m[i+3]):p;
  const rot=m?angle.map((v,i)=>v+m[i]):angle;
  const node=part(parent,at,rot,offset);
  if(key&&markers){
   const ancestor=markers.get(parent)?.key||'';
   const pivot=parent(at),mark={key,pivot,ancestor,weight:0};
   markers.set(node,mark);
   anchors['pivot:'+key]=pivot;
   anchors['joint:'+key+':'+ancestor]=pivot;
   if(probe){
    const origin=parent(zero),vector=v=>parent(v).map((q,i)=>q-origin[i]);
    const basis=[[1,0,0],[0,1,0],[0,0,1]].map(vector);
    const frames=[probe.rotate(0,rot[1],rot[2]),probe.rotate(0,0,rot[2]),v=>v];
    const ring=(axis,t,radius)=>{
     const v=[0,0,0];v[(axis+1)%3]=Math.cos(t)*radius;v[(axis+2)%3]=Math.sin(t)*radius;
     return vector(frames[axis](v)).map((n,i)=>n+pivot[i]);
    };
    const tip=node([0,key==='body'?p[1]+1:0,key==='body'?3:1.7]);
    probe.joints[key]={center:pivot,tip,ring,basis,rotation:rot,anchor:parent(p),parent:ancestor};
   }
  }else if(markers&&markers.has(parent))markers.set(node,markers.get(parent));
  return node;
 }
 // The body pivots through the torso. Child coordinates remain in their
 // original frame, including attachments such as the ghast passengers.
 const c=C.mobCenter(a.mob),pivot=[0,c,0];
 const global=C.mobBodyPose(a).slice();
 global[0]+=a.bodyPitch||0;global[2]+=a.mobRoll||0;
 const root=make('body',view,pivot,global,[0,-c,0]);
 const joint=(p,angle=zero,key,parent=root)=>make(key,parent,p,angle);
 const branch=(parent,p,angle=zero,key)=>make(key,parent,p,angle);
 const place=markers?(node,mid,size,...rest)=>{
  if(probe?.box){
   const center=node(mid),base=node(zero),spread=[0,0,0];
   for(let i=0;i<3;i++){
    const axis=node([0,1,2].map(j=>i===j?size[i]*.5:0));
    for(let j=0;j<3;j++)spread[j]+=Math.abs(axis[j]-base[j]);
   }
   for(let i=0;i<3;i++){
    probe.box[0][i]=Math.min(probe.box[0][i],center[i]-spread[i]);
    probe.box[1][i]=Math.max(probe.box[1][i],center[i]+spread[i]);
   }
  }
  const marker=markers.get(node);
  if(marker){
   const weight=size.reduce((q,n)=>q*Math.max(.25,n),1);
   if(weight>marker.weight){
    marker.weight=weight;
    const at=node(mid);
    anchors['joint:'+marker.key+':'+marker.ancestor]=at;
    if(probe&&marker.key!=='body'){
     const j=probe.joints[marker.key];
     const span=at.map((v,i)=>v-j.center[i]);
     if(Math.hypot(...span)>.65){
      const grow=/head|face|eye|lid|shell|torso/i.test(marker.key)?1:1.38;
      j.tip=j.center.map((v,i)=>v+grow*span[i]);
     }else{
      const which=/head|face|eye|shell/.test(marker.key)?2:size.indexOf(Math.max(...size));
      j.tip=node(mid.map((q,i)=>q+(i===which?size[i]*(i===1?.39:.48):0)));
     }
    }
   }
  }
  box(node,mid,size,...rest);
 }:box;
 return {root,joint,branch,place,side,legKey};
};
C.mobViewFrame=actor=>{
 const sample=C.poseRig({...actor,pitch:0,yaw:0,roll:0},true),[lo,hi]=sample.box;
 const span=hi.map((v,i)=>v-lo[i]),center=lo.map((v,i)=>v+span[i]/2);
 const width=Math.max(5,span[0],span[2]),height=Math.max(5,span[1],span[2]*.34);
 return {center,width,height,floor:lo[1]};
};
C.mobBoneValues=(a,key,shift=false)=>{
 const q=a.mobBones?.[key];if(!q||shift&&q.length<6)return [0,0,0];
 return q.slice(shift?3:0,shift?6:3);
};
C.editMobBone=(a,key,values,shift=false)=>{
 const limit=shift?16:180;
 const v=values.slice(0,3).map(t=>+C.clamp(t||0,-limit,limit).toFixed(2));
 const off=shift?v:C.mobBoneValues(a,key,true),rot=shift?C.mobBoneValues(a,key):v;
 a.mobBones??={};
 if(off.some(Boolean))a.mobBones[key]=[...rot,...off];
 else if(rot.some(Boolean))a.mobBones[key]=rot;
 else delete a.mobBones[key];
};
const centers={chicken:7,pig:10,creeper:12,cat:8,fox:8,ocelot:8,wolf:10,rabbit:5,armadillo:5,goat:12,
 polar_bear:14,bat:4,allay:4,vex:5,bee:6,parrot:6,axolotl:3,frog:4,copper_golem:7,iron_golem:24,
 warden:20,slime:4,magma_cube:4,sulfur_cube:8,ghast:22,happy_ghast:8,phantom:1,spider:8,cave_spider:8,
 squid:25,glow_squid:25,ender_dragon:0,shulker:8,endermite:2,silverfish:2,guardian:6,elder_guardian:6,
 turtle:5,blaze:16,snow_golem:12,creaking:18,ravager:21,horse:14,donkey:14,mule:14,nautilus:8,zombie_nautilus:8};
C.mobCenter=id=>centers[C.mobSpecies[id]]??(C.mobGroup[id]==='water'?4:15);
C.mobBodyPose=a=>{
 const step=Math.sin(a.phase*Math.PI/50),pose=a.mobPose;
 if(pose==='lean')return [24+step*7,0,-12];
 if(pose==='bank')return [-6,4,26+step*18];
 if(pose==='dive')return [43+step*28,0,-16];
 if(pose==='float')return [step*9,0,step*6];
 if(pose==='dodge')return [3,step*12,-26+step*9];
 return zero;
};
})();
