/* Editing the camera hand must never change the player facing the camera. */
(() => {
'use strict';
const C=window.CoverStudio,A=C.app;
const current=()=>{
 const d=A.selected().obj;
 return d.id==='first-person'?d:null;
};
const edit=fn=>{
 const d=current();if(d)A.change(()=>fn(d));
};
const reset=d=>Object.assign(d,{povPitch:0,povYaw:0,povRoll:0,povScale:100,povBlade:C.povDefaults.povBlade});
A.copyPovSkin=(d,a)=>{
 if(a)Object.assign(d,{povSkin:a.skin,povSlim:!!a.slim,povOuter:!!a.outer});
};
A.preparePovItem=async(key,panel)=>{
 const d=current(),gem=key==='amethyst',pack=C.pack;
 if(!d)return;
 const resource=gem?'item/mace':key;
 await C.prepareItems([resource]);
 if(!panel.isConnected||current()!==d||C.pack!==pack)return;
 A.close();A.change(()=>{
  if(d.resource!==resource||d.povGem!==gem)reset(d);
  d.resource=resource;d.povGem=gem;
  if(resource==='none')d.povSleeve=true;
 });
};
A.aimAtActor=d=>{
 const {x,width}=C.platformBounds(A.s),a=A.actor();
 const p=a?.visible&&A.frame?.anchors.get(a.id)?.center;
 const follow=p&&p[0]>x&&p[0]<x+width&&p[1]>0&&p[1]<720;
 Object.assign(d,{width:Math.min(212,Math.round(width*.25)),border:18,bind:follow?a.id:'',
  x:follow?0:Math.round(x+width/2),y:follow?0:360});
 return d;
};
function aimLayout(){
 const s=A.s,{x,width}=C.platformBounds(s);
 const ring=s.labels.some(d=>d.id==='aim-ring'&&d.visible);
 const title=s.labels.some(d=>d.visible&&C.byLabel[d.id]?.type==='title');
 if(s.labels.length+Number(!ring)+Number(!title)>120)throw Error('画布已满，请先移除不需要的元素');
 A.change(()=>{
  Object.assign(s.background,{toneMode:'mono',toneColor:C.backdropTones.ice[1],toneAmount:92});
  if(!title)s.labels.unshift(C.labelLayer('font-hours',{text:'AIM GUIDE',x:Math.round(x+width/2),
   y:Math.round(26+width*.075),width:Math.round(width*.985),behind:true,edge:'#164460',border:0}));
  if(!ring)s.labels.push(A.aimAtActor(C.labelLayer('aim-ring')));
 });
 A.toast('已套用瞄准构图 · Ctrl+Z 撤销');
}
A.povActions={
 'pov-pose':key=>edit(d=>{if(Object.hasOwn(C.povPoses,key)&&d.povPose!==key){d.povPose=key;d.povFrame=50}}),
 'pov-side':side=>edit(d=>{
  if(side===d.povSide)return;
  const b=C.platformBounds(A.s);
  d.povSide=side;d.x=Math.round(2*b.x+b.width-d.x);d.angle=-d.angle;
 }),
 'pov-home':()=>edit(d=>C.povHome(d,A.s)),
 'pov-reset':()=>edit(reset),
 'pov-borrow':()=>{
  if(!A.actor())return A.toast('先在画布添加人物，或直接导入 PNG 皮肤');
  edit(d=>A.copyPovSkin(d,A.actor()));A.toast('已复制「'+A.actor().name+'」的手臂皮肤');
 },
 'pov-skin':()=>{
  const d=current();if(!d)return;
  A.pick('image/png',async([file])=>{
   const key=await C.imageFile(file,'skin');
   if(d!==current()){C.discardImage(key);return}
   A.change(()=>Object.assign(d,{povSkin:key,povSlim:C.skinSlim(key),povOuter:true}));
  });
 },
 'pov-reticle':()=>A.placeLabel('aim-ring'),
 'pov-aim':aimLayout
};
})();
