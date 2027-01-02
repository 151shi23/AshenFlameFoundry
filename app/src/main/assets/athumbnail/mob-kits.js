/* Still poses, species-specific controls and atlas helpers. Geometry
   uses the editor's coordinate frame (+Y up, +Z towards the face). */
(() => {
'use strict';
const C=window.CoverStudio;
const wings={idle:'悬停',stride:'振翅',dash:'展翅',bank:'侧飞',dive:'俯冲'};
const fins={idle:'停驻',stride:'游动',dash:'摆尾',bank:'转向',dive:'下潜'};
const land={idle:'静止',stride:'行走',dash:'奔跑',look:'回头'};
const hoof={...land,graze:'低头觅食'};
const jump={idle:'静止',stride:'迈步',dash:'跃起',look:'回头'};
const moods={
 feline:{...hoof,sit:'端坐',stalk:'伏低'},wolf:{...hoof,sit:'端坐',alert:'竖耳'},
 fox:{...hoof,sit:'端坐',curl:'蜷卧'},armadillo:{...hoof,curl:'蜷成球'},rabbit:{...jump,graze:'低头',alert:'竖耳'},
 bear:{...hoof,rear:'站起'},panda:{...land,sit:'坐下',graze:'低头进食'},goat:{...hoof,charge:'抵角'},
 horse:{...hoof,rear:'扬蹄'},llama:{...hoof,alert:'昂首'},camel:{...hoof,sit:'跪坐'},
 hoglin:{...hoof,charge:'冲撞'},sniffer:{...hoof,dig:'拱地'},ravager:{...land,charge:'冲撞',roar:'咆哮'},
 frog:{...jump,croak:'鼓腮'},turtle:{...fins,look:'回头'},fish:fins,puffer:{idle:'圆鼓',small:'放松',medium:'半鼓',bank:'侧游'},
 guardian:{...fins,stare:'张开棘刺'},nautilus:{...fins,hide:'缩进壳里'},dolphin:{...fins,leap:'跃出水面'},
 axolotl:{...fins,look:'回头'},dragon:{...wings,look:'回头',roar:'咆哮'},bat:{...wings,hang:'倒挂'},
 parrot:{...wings,look:'歪头',perch:'站立'},fairy:{...wings,look:'回头',raise:'举手'},breeze:{idle:'旋风',stride:'腾空',dash:'蓄力',lean:'前倾'},
 copper:{...land,raise:'搬运',sit:'坐下'},stand:{...land,raise:'招手',lean:'倾斜'},creaking:{...land,raise:'伸手',lean:'歪斜'},
 crawler:{idle:'静止',stride:'爬行',dash:'蜿蜒'},strider:{...land,shiver:'发抖'},piglin:{...land,raise:'欢呼',lean:'前倾'},
 shulker:{idle:'探头',hide:'合拢',open:'完全打开',look:'回头'},sulfur:{idle:'静止',bounce:'弹跳',dodge:'侧倾'},
 skeleton:{...land,raise:'举手'},zombie:{...land,raise:'伸手'},evoker:{...land,raise:'举起双手'},villager:{...land,raise:'举起双手'},
 bovine:hoof,squid:{idle:'悬停',stride:'游动',dash:'舒展触须',bank:'转向',dive:'下潜'},
 blaze:{idle:'悬浮',stride:'旋转',dash:'蓄力',look:'回头'},wither:{idle:'悬浮',stride:'摆动',dash:'突进',look:'回头'},
 ghast:{idle:'悬停',stride:'漂浮',dash:'舒展触须',bank:'侧飞'},snow_golem:{idle:'静止',stride:'转体',look:'回头',lean:'前倾'}
};
C.speciesMotions=id=>moods[C.mobFamily[id]];
C.phaseControls=pose=>!['idle','look','sit','perch','hang','hide','medium','small','open','curl','stare'].includes(pose);
C.mobHasHead=(id,pose)=>!(pose==='curl'&&C.mobFamily[id]==='armadillo'||pose==='hide'&&C.mobFamily[id]==='shulker'||['tropical_fish','tadpole'].includes(C.mobSpecies[id]))&&!['magma_cube','sulfur','bee','ghast','happy_ghast','squid','puffer','crawler'].includes(C.mobFamily[id]);
C.mobAssemblers=[];
const atlasWidth={
 allay:32,vex:32,parrot:32,bat:32,fox:48,frog:48,camel:128,camel_husk:128,
 cod:32,salmon:32,tropical_fish:32,pufferfish:32,tadpole:16,turtle:128,nautilus:128,zombie_nautilus:128,
 polar_bear:128,hoglin:128,zoglin:128,ravager:128,breeze:32,llama:128,trader_llama:128,
 sulfur_cube:128,sniffer:192,ender_dragon:256
};
// Many fins and feathers contain texels on just one side. For a
// paper-thin part the opposite face must see that same cutout in
// reverse. Preserve distinct front/back paint where both are populated.
const planes=new WeakMap();
function planeUV(tile,atlas,w,h,d,u,v,faces){
 const entry=planes.get(tile)||new Map();
 planes.set(tile,entry);
 const key=[atlas,w,h,d,u,v].join(',');
 if(entry.has(key))return entry.get(key);
 const a=!w?[u,v+d,d,h]:!h?[u+d,v,w,d]:[u,v,w,h];
 const b=[a[0]+a[2],a[1],a[2],a[3]];
 const weight=([x,y,W,H])=>{
  const scale=tile.width/atlas;
  if(x<0||y<0||x+W>atlas||y+H>tile.height/scale)return 0;
  let n=0;
  for(let j=y;j<y+H;j++)for(let i=x;i<x+W;i++){
   const k=Math.floor((i+.5)*scale)+Math.floor((j+.5)*scale)*tile.width;
   if(tile.p[k*4+3]>=104)n++;
  }
  return n;
 };
 const reverse=([x,y,W,H])=>h===0?[x,y+H,W,-H]:[x+W,y,-W,H];
 const p=weight(a),q=weight(b);
 const pair={[faces[0]]:!p&&q?reverse(b):a,[faces[1]]:!q&&p?reverse(a):b};
 entry.set(key,pair);return pair;
}
C.wildGeometry=rig=>{
 const {a,root,species,clock,src,box,joint}=rig,atlas=atlasWidth[species]||64;
 const node=(name,pos,rot=[0,0,0],parent=root)=>joint(pos,rot,name,parent);
 // A zero-width plane has two usable faces in the Java cube net. Its
 // other four faces have no area and are not part of the depth pass.
 function put(bone,mid,size,u,v,options={}){
  const [w,h,d]=size,faces=!w?['right','left']:!d?['front','back']:!h?['top','bottom']:null;
  // The texture is passed once as src. Never keep a DOM image in a face
  // option, which is structured-cloned for the background rasterizer.
  const {image,...props}=options,tile=image||src;
  const tiles=faces?planeUV(tile,props.atlas||atlas,w,h,d,u,v,faces):null;
  box(bone,mid,size,tile,u,v,{atlas,faces,tiles,...props});
 }
 const tex=k=>C.tex('entity/'+k);
 const pose=a.mobPose,wave=Math.sin(clock),move=pose==='dash'?1:pose==='stride'?.5:0;
 const head=(origin,delta=[0,0,0],parent=root)=>node('head',origin,delta.map((v,i)=>v+rig.gaze[i]),parent);
 const leg=(name,point,angle,dimensions,u,v,options,base=root)=>{
  const bone=node(name,point,Array.isArray(angle)?angle:[angle,0,0],base);
  put(bone,[0,-dimensions[1]/2,0],dimensions,u,v,options);return bone;
 };
 const kit={...rig,put,node,head,leg,tex,pose,wave,move,sides:[-1,1],atlas};
 for(const fn of C.mobAssemblers)if(fn(kit))return true;
 return false;
};
})();
