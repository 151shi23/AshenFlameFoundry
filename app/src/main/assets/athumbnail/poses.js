/* Angles in degrees. Actor's right hand is on the viewer's left in a front view. */
(() => {
'use strict';
const C = window.CoverStudio=window.CoverStudio||{};
const pts = [
 // id, category, title, body, head, right arm, left arm, right leg, left leg, default camera yaw
 ['calm','站姿','双脚站稳',[],[],[0,0,0],[0,0,0],[],[],14],
 ['ready','站姿','主角登场',[0,-8,-1],[-2,14,1],[-24,-16,-5],[5,4,3],[],[],-22],
 ['horizon','站姿','背影远眺',[],[-3,-10,0],[-21,0,0],[-2,0,0],[],[],134],
 ['overlook','站姿','俯瞰队伍',[0,2,0],[7,-5,0],[-32,0,0],[-4,0,0],[],[],128],
 ['frost','站姿','举盾迎风',[5,-9,-3],[-6,13,2],[-55,-14,-7],[-64,9,7],[],[],12],
 ['lineup','站姿','方阵肃立',[],[0,0,0],[0,0,0],[-13,1,1],[],[],0],
 ['turn','站姿','侧身等候',[0,11,0],[1,28,-3],[-14,0,-2],[6,0,2],[],[],227],
 ['look','站姿','回头看',[2,19,0],[4,55,2],[9,0,-2],[-17,6,3],[],[],-127],
 ['glance','站姿','低头观察',[12,6,2],[21,-12,-2],[-12,4,-6],[4,2,7],[],[],35],
 ['sky','站姿','仰望天空',[-5,6,2],[-26,-11,-3],[12,0,-5],[7,0,5],[],[],32],
 ['proud','站姿','昂首领队',[-3,-12,1],[-7,19,-1],[-17,3,-6],[7,0,5],[],[],-23],
 ['guard','站姿','侧身警觉',[4,-19,2],[-1,36,-3],[-36,-5,-11],[-17,5,7],[],[],27],
 ['walk','移动','大步向前',[5,9,-1],[-5,-7,1],[25,-4,-3],[-33,-3,4],[-28,0,-2],[25,0,2],-38],
 ['run','移动','全速奔跑',[17,-12,-3],[-15,10,2],[-79,8,-7],[37,0,8],[51,0,-3],[-43,2,4],44],
 ['chase','移动','边跑边回头',[13,24,4],[-10,55,-4],[-64,4,-8],[34,0,6],[47,0,-4],[-39,2,4],-116],
 ['leap','移动','向前跳跃',[9,7,-4],[-13,-6,3],[43,0,-16],[-113,17,21],[-57,0,-5],[37,0,5],-44],
 ['landing','移动','落地缓冲',[26,-10,3],[-21,9,-4],[-42,-4,-32],[12,3,25],[-26,0,-12],[15,2,13],-36],
 ['sneak','移动','蹲伏潜行',[24,-6,0],[-20,12,1],[-18,-3,-5],[-33,3,5],[-28,0,-3],[-9,0,4],-49],
 ['dodge','移动','侧身闪避',[10,14,-16],[-9,-24,9],[-45,7,-27],[20,0,39],[15,-4,-19],[-18,2,12],24],
 ['glide','移动','滑翔俯冲',[64,-2,0],[-53,0,0],[12,4,-72],[13,-4,72],[67,0,-4],[71,0,4],-41],
 ['prone','倒地','俯身倒地',[-8,1,-1],[8,-9,0],[6,-12,-21],[6,4,132],[2,0,-4],[1,1,4],92],
 ['side-rest','倒地','侧躺',[4,-1,1],[-3,12,0],[-22,-4,-132],[-27,0,10],[-13,0,0],[-37,0,1],87],
 ['on-back','倒地','仰面躺下',[8,0,0],[-13,8,0],[-5,-15,-32],[-5,14,29],[-1,0,-8],[-1,0,9],-92],
 ['point','叙事','指向远方',[3,-7,0],[-4,-28,3],[-96,-31,-3],[4,0,5],[],[],-29],
 ['wave','叙事','招手问候',[1,-6,3],[-3,10,-6],[-28,-4,-137],[-9,0,7],[],[],-12],
 ['cheer','叙事','双手欢呼',[-6,-4,-1],[-10,8,3],[-11,-6,-145],[-7,8,134],[],[],19],
 ['surprise','叙事','惊讶后仰',[-10,-10,4],[4,13,-3],[-66,-7,-19],[-81,11,14],[-8,0,-7],[12,1,5],-30],
 ['sit','叙事','坐在崖边',[2,3,1],[4,-11,0],[7,0,-8],[4,0,7],[-84,-6,-6],[-72,7,5],-32],
 ['peek','叙事','探头看',[6,-7,-16],[-4,18,-6],[-14,0,-9],[-53,6,12],[-4,0,-6],[4,0,6],-14],
 ['lost','叙事','垂头失落',[10,-4,2],[21,-8,3],[-7,0,-3],[-11,0,4],[],[],-25],
 ['balance','叙事','走独木桥',[4,6,6],[8,-6,-3],[0,0,-74],[-8,0,87],[-20,0,-1],[16,0,1],-25],
 ['show','展示','单手展示',[0,-8,0],[-2,18,2],[-73,-15,-7],[1,0,5],[],[],-19],
 ['lift','展示','高举宝物',[-5,-5,2],[-22,-25,-3],[-140,-11,-5],[3,0,6],[],[],-17],
 ['inspect','展示','端详宝物',[3,-4,1],[13,-21,-2],[-73,7,2],[-8,0,3],[],[],-16],
 ['together','展示','双手合握',[19,5,1],[-7,-7,-2],[-32,34,10],[-41,-41,-8],[-17,0,-12],[17,0,17],-33],
 ['give','展示','双手递出',[5,-3,0],[1,3,0],[-81,9,-2],[-81,-9,2],[],[],17],
 ['compare','展示','左右对比',[2,0,-1],[-3,-17,3],[-77,-20,-6],[-72,21,6],[],[],7],
 ['read','展示','阅读地图',[6,0,0],[16,-4,0],[-66,12,0],[-66,-12,0],[],[],-20],
 ['light','展示','提灯探路',[7,10,2],[-8,-6,-2],[-84,-9,-11],[11,0,5],[],[],-35],
 ['salute','展示','庆祝胜利',[-3,7,1],[-7,-11,-1],[-27,0,-154],[7,0,16],[],[],-14]
];
C.joints={body:'躯干',head:'头部',ra:'右臂',la:'左臂',rl:'右腿',ll:'左腿'};
// Offsets are relative to the parent bone, in skin pixels. Sparse maps
// keep existing actor documents and shared poses valid without migration.
C.moveLimit=24;
C.validOffsets=values=>values===undefined||!!values&&typeof values==='object'&&!Array.isArray(values)&&
 Object.entries(values).every(([id,v])=>Object.hasOwn(C.joints,id)&&Array.isArray(v)&&v.length===3&&v.every(n=>Number.isFinite(n)&&Math.abs(n)<=C.moveLimit));
C.jointOffset=(a,key)=>a.offsets?.[key]||[0,0,0];
C.setJointOffset=(a,key,v)=>{
 if(!Object.hasOwn(C.joints,key))return;
 const values=v.map(n=>Math.round(C.clamp(n,-C.moveLimit,C.moveLimit)*100)/100);
 if(values.some(n=>n!==0))(a.offsets??={})[key]=values;
 else if(a.offsets)delete a.offsets[key];
};
C.poses=pts.map(([id,group,name,...rest])=>{
 const yaw=(rest.pop()+360)%360;
 const angles=Object.fromEntries(Object.keys(C.joints).map((key,i)=>[key,rest[i].length?rest[i]:[0,0,0]]));
 // Neutral stances keep both cuboid soles level in model space.
 if(group==='站姿'||['point','wave','cheer','lost','show','inspect','compare','read','salute','light','give','lift'].includes(id)){
  angles.rl=[0,0,0];angles.ll=[0,0,0];
 }
 return {id,group,name,angles,yaw};
});
C.poseById=Object.fromEntries(C.poses.map(p=>[p.id,p]));
C.poseById.together.shot={pitch:-8,perspective:58};
C.poseById.prone.recumbent=[90,0];
C.poseById['side-rest'].recumbent=[90,-79];
C.poseById['on-back'].recumbent=[-90,0];
C.skinStyles=[];
C.gearSlots={helmet:'头盔',chest:'胸甲',legs:'护腿',boots:'靴子'};
C.metals={none:['无',''],blue:['冰晶','#37e3f3'],lilac:['紫晶','#9764f1'],gold:['鎏金','#ffbd39'],silver:['雪银','#c1d0e2'],red:['赤铜','#fa593e'],dark:['夜岩','#514f67'],jade:['翡翠','#3ce991'],tint:['自定义颜色','#61b2fc']};
C.propNames={none:'空手',gem:'棱晶',lantern:'提灯',apple:'金苹果',torch:'火把',map:'地图',book:'古书',compass:'罗盘',flower:'向日葵',orb:'星球',cube:'草地方块',box:'宝箱',ice:'寒冰方块',crystal:'水晶方块',flag:'队旗',scroll:'卷轴',beacon:'灯芯'};
C.turn=value=>value===360?360:Math.round((((value%360)+360)%360)*1e8)/1e8;
// A template costume and a brim can hide a replacement skin. Preserve
// fitted armor and the pose, but expose the new skin's own hat and jacket.
C.setSkin=(actor,profile)=>{
 if(actor.skin!==profile.skin)Object.assign(actor,{uniform:false,brim:0,capHeight:0,helmetBand:false,headOverlay:'skin'});
 Object.assign(actor,profile);
};
C.handSettings=(data={})=>({auto:true,scale:100,pitch:0,yaw:0,roll:0,x:0,y:0,z:0,glint:false,shine:100,halo:0,depth:100,facet:0,edgeLight:0,gradient:0,endTint:'#ff54af',profileWidth:100,shieldHeight:100,crest:100,tip:0,armWidth:100,twist:0,brightness:100,ownTint:false,tint:'#683cff',...data});
// A Java death lasts 20 ticks. Roll accelerates into the first few
// frames, reaching the horizontal hold about two thirds of the way in.
C.deathAngle=(frame,side='right')=>90*Math.sqrt(C.clamp(((frame??2)-1)*1.6/20))*(side==='left'?1:-1);
C.ensureActor=a=>{
 a.yaw=C.turn(a.yaw);
 const hand={scale:a.itemScale??100,pitch:a.itemAngle||0};
 a.hands={right:C.handSettings({...hand,...a.hands?.right}),left:C.handSettings({...hand,...a.hands?.left})};
 a.trims=Object.fromEntries(Object.keys(C.gearSlots).map(k=>[k,{trim:'inherit',trimColor:'inherit',glint:'inherit',...a.trims?.[k]}]));
 const defaults={dying:false,deathFrame:2,deathSide:'right',deathRed:true,deathArmor:false,hurt:false,hurtStrength:42,hurtFrame:0,hurtArmor:true,headScale:100,eyeLit:false,eyeRow:5,eyeGlow:94,eyeInk:'#7ddfff',uniform:false,uniformColor:'#f1f0f7',brim:0,capHeight:0,brimHeight:4.6,brimDepth:.52,helmetBand:false,hatColor:'#fffcff',cape:'none',capeLift:16,capeSwing:0,capeCurve:0,capeText:'15',capeColor:'#ce1021',capeInk:'#fff8f1',elytra:false,wingSpread:0,depthBlur:0,trail:0,trailLength:27,trailAngle:180,disperse:0,disperseSide:'right',disperseReach:58,keepView:false,facing:'fixed',perspective:0,lensShift:0,rotation:0,mirror:false,trim:'none',trimColor:'redstone',rimWidth:4,rimSoft:62,rimWrap:0,rimInner:0,rimColor:'#ffffff',rimTint:false,rimSide:'light',
  shieldText:'MC',glintFaces:'all',glintDetail:100,stroke:'#ffffff',strokeOpacity:100,strokeSoft:0,glintColor:'#8651ff',glintAmount:60,glintPhase:20,glintWash:0,trimLight:0,
  exposure:100,faceExposure:100,contrast:100,saturation:100,shadow:100,shadowDrop:0,shadowShift:0,shieldPattern:a.shield?'plain':'vanilla',shieldInk:'#f2eeff'};
 for(const [k,v] of Object.entries(defaults))a[k]??=v;
 return a;
};
C.blankActor=(id='hero',name='主角',skin='steve')=>C.ensureActor({
 id,name,skin,slim:C.skinSlim?.(skin)||false,outer:true,headOverlay:'skin',pose:'ready',angles:{},yaw:338,pitch:4,roll:0,
 x:640,y:680,size:540,right:'none',left:'none',itemScale:100,itemAngle:0,
 armor:{helmet:'none',chest:'none',legs:'none',boots:'none'},metal:'#39d9dc',glint:false,
 rim:24,outline:0,visible:true
});
C.mirrorActor=a=>{
 a.mirror=!a.mirror;
 // Keep the foot pivot fixed, including when the entire cutout is rotated.
 if(a.yaw!==360)a.yaw=C.turn(-a.yaw);
 if(a.facing==='point')a.targetX=2*a.x-a.targetX;
 a.roll=-a.roll;a.rotation=-(a.rotation||0);a.lensShift=-(a.lensShift||0);
};
C.plantFeet=a=>{
 if(C.poseById[a.pose]?.recumbent)C.changePose(a,'calm',true);
 if(a.offsets){delete a.offsets.rl;delete a.offsets.ll}
 a.angles.rl=[0,0,0];a.angles.ll=[0,0,0];
 a.angles.body=[0,C.actorAngles(a).body[1],0];a.roll=0;
};
C.changePose=(actor,id,angle=false)=>{
 const p=C.poseById[id];if(!p)return;
 actor.pose=p.id;actor.angles={};actor.offsets=structuredClone(p.offsets||{});
 if(angle&&!actor.keepView){
  const sign=actor.mirror?-1:1;
  actor.yaw=C.turn(sign*p.yaw);actor.roll=sign*(p.shot?.roll||0);
  actor.pitch=p.shot?.pitch??({prone:12,'side-rest':12,'on-back':15,leap:-4,run:3,landing:10,sneak:5,glide:16,sit:12,peek:2,read:9,lift:0,sky:-2}[id]??(p.group==='移动'?2:5));
  actor.perspective=p.shot?.perspective??26;actor.lensShift=sign*(p.shot?.lensShift||0);
 }
 C.syncActorFacing?.(actor);
 if(!actor.unit)for(const side of ['right','left'])if(actor.hands[side].auto)C.fitHand(actor,side);
};
// The supporting arm bends forward a little on equip. A joint edit is
// always authoritative. Removing the item restores the original pose.
C.actorAngles=a=>{
 const joints={...C.poseById[a.pose].angles,...a.angles};
 for(const side of ['left','right']){
  const sign=side==='left'?1:-1,key=sign>0?'la':'ra';
  if(!a.hands?.[side]?.brace||a[side]!=='item/shield'||a.angles?.[key])continue;
  const [pitch,yaw,roll]=joints[key];
  if(a.pose==='leap'){joints[key]=[-37,sign*18,sign*15];continue}
  if(a.pose==='surprise'){joints[key]=[-34,sign*16,sign*19];continue}
  if(sign*roll>62)continue;
  if(pitch<-106){
   joints[key]=[-103,sign*22,sign*28];
   continue;
  }
  const running=['walk','run','chase','leap','glide'].includes(a.pose);
  const lean=joints.body[0];
  const raised=['frost','guard','read','give','compare'].includes(a.pose)||pitch<-56;
  const lift=raised?-53:running&&pitch>18?Math.min(27,pitch):-21;
  const wide=a.pose==='read'||a.pose==='give';
  joints[key]=[C.clamp(Math.min(pitch,lift)-Math.max(0,lean)*.32,wide?-60:-72,40),
   sign*C.clamp(sign*yaw,wide?14:raised?9:0,18),sign*C.clamp(sign*roll,wide?13:7,32)];
 }
 return joints;
};
})();
