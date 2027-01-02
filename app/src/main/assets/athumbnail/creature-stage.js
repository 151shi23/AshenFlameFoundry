/* Pose in world space. Both renderers use the same posed landmarks; a
   simulated look-at is evaluated at render time, never baked into a layer. */
(()=>{
'use strict';
const C=window.CoverStudio,R=Math.PI/180;
const minus=(a,b)=>a.map((n,i)=>n-b[i]);
const dot=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2];
C.gazeChoices=(d,a)=>{
 const named=d.cameras?.list()||d.cameraRig?.items||[];
 const cams=named.filter(k=>!d.dimension||k.dim===d.dimension);
 const options={'':'手动','camera':'当前镜头',...Object.fromEntries(cams.map(k=>[k.id,k.name]))};
 const people=(d.draft||d).actors||[];
 for(const p of d.stands||d.stage||[]){
  const who=people.find(x=>x.id===p.id);if(!who)continue;
  options[p.id]=C.objectRule(d,p.id).name||who.name||'人物';
 }
 if(a.gazeTarget&&!Object.hasOwn(options,a.gazeTarget))options[a.gazeTarget]='目标不在场景中';
 return options;
};
C.subjectPoint=(v,id,ratio=.83)=>{
 if(id==='camera')return v.cam.pos.map((q,i)=>q+v.origin[i]);
 const k=(v.cameraRig?.items||v.targets)?.find(x=>x.id===id&&x.dim===v.dimension);
 if(k)return C.orbitCamera(k.opt).pos.map((q,i)=>q+k.origin[i]);
 const p=v.stage.find(x=>x.id===id&&x.dim===v.dimension);
 if(p)return [p.at[0],p.at[1]+(p.raise||0)+p.height*ratio,p.at[2]];
};
function poseInfo(d,p){
 const a=C.navigationSubject(d,p);if(!a)return;
 const probe=C.poseRig({...a,yaw:0,pitch:0,roll:0,mirror:!!d.flip},true);
 probe.base=a.mob==='mob-ender-dragon'?C.dragonBase:probe.box[0][1];
 return probe;
}
function basis(p,v){
 const yaw=p.heading*R,c=Math.cos(yaw),s=Math.sin(yaw),sign=v.cam.java?-1:1;
 return [[-sign*c,0,sign*s],[0,1,0],[s,0,c]];
}
C.lookMob=(d,v,p)=>{
 if(!d.gazeTarget||!Object.hasOwn(C.mobs,d.id)||!p)return d;
 const at=C.subjectPoint(v,d.gazeTarget);
 if(!at)return d;
 const probe=poseInfo(d,p),head=probe?.joints.head;
 if(!head)return d;
 const delta=minus(at,p.at);delta[1]-=p.raise||0;
 const local=basis(p,v).map((ax,i)=>dot(delta,ax)*32/p.height+(i===1?probe.base:0));
 const to=minus(local,head.center);
 if(Math.hypot(...to)<.1)return d;
 // Parent basis includes every neck segment, roll and mirrored skeleton.
 const [x,y,z]=head.basis.map(ax=>dot(to,ax)),[rx,ry,rz]=head.rotation;
 const c=Math.cos(rz*R),s=Math.sin(rz*R),u=x*c+y*s,w=y*c-x*s;
 const turn=Math.atan2(u,z)/R-ry+d.headTurn,nod=-Math.atan2(w,Math.hypot(u,z))/R-rx+d.headNod;
 const angle=C.turn(turn+180)-180;
 return {...d,headTurn:C.clamp(Math.round(angle),-95,95),headNod:C.clamp(Math.round(nod),-65,65)};
};
// Map exact joint pivots into the editor viewport. No depth buffer
// readback, picking plane, or persistent 2D position is involved.
C.creaturePoints=(d,v,p)=>{
 const probe=poseInfo(C.lookMob(d,v,p),p);if(!probe)return {};
 const axes=basis(p,v),o=minus(p.at,v.origin);
 o[1]+=p.raise||0;
 const points={};
 for(const [id,joint] of Object.entries(probe.joints)){
  const u=minus(joint.center,d.id==='mob-ender-dragon'?probe.root([0,probe.base,0]):[0,probe.base,0]);
  const pos=o.map((q,i)=>q+(axes[0][i]*u[0]+u[1]*axes[1][i]+u[2]*axes[2][i])*p.height/32);
  points[id]=C.projectPoint(v.cam,pos);
 }
 return points;
};

// A compact row of two-axis drag pads remains available when a joint is
// outside the frame. Pins under the pointer share exactly the same edits.
C.creatureHandles=(d,{view,active,locked,done,live,exit})=>{
 const root=document.createElement('div');root.className='creature-hud';root.hidden=true;
 root.innerHTML='<div class="creature-pins"></div><div class="creature-toolbar"><output></output><div role="group" aria-label="画面摆姿"></div></div>';
 view.parentElement.append(root);
 const [pins,bar]=root.children,read=bar.firstChild,tools=bar.lastChild;
 const fields={
  body:['身体','body',['heading','转身',0,360],['bodyPitch','俯仰',-90,90]],
  roll:['翻滚',null,['mobRoll','翻滚',-180,180]],
  head:['头部','head',['headTurn','转头',-95,95],['headNod','抬低',-65,65]],
  wings:['双翼','leftTip',['wingSpread','展开',0,100],['wingLift','抬起',-65,65,-1]],
  neck:['颈部','neck3',['neckCurl','转颈',-110,110],['neckPitch','弯曲',-85,85]],
  tail:['尾巴','tail10',['tailCurl','摆尾',-145,145],['tailPitch','弯曲',-95,95]],
  time:['进度',null,['phase','动作进度',0,100]],
  light:['光照',null,['mobLight','受光',0,160],['mobGlow','自发光',0,200,-1]]
 };
 let shown='',drag,targets=[],states,prev='';
 const layer=()=>active()?.a;
 const position=()=>active()?.p;
 const hint=key=>{
  if(!fields[key])return '拖动圆点或下方按钮 · Shift 微调';
  const [, ,u,v]=fields[key];
  return '↔ '+u[1]+(v?'　↕ '+v[1]:'')+'  ·  Shift 微调';
 };
 function paint(){
  const ctx=active();root.hidden=!ctx;
  if(!ctx){shown='';return}
  const {a,p}=ctx,dragon=a.id==='mob-ender-dragon';
  const token=[a.uid,a.mobPose,locked(),a.mobCast].join('/');
  if(token!==shown&&!drag){
   const keys=['body','roll',...(C.mobHasHead(a.id,a.mobPose)?['head']:[]),...(dragon?['wings','neck','tail']:[]),
    ...(dragon||C.phaseControls(a.mobPose)?['time']:[]),'light'];
   const button=(k,caption,cls='')=>' <button type="button" data-creature="'+k+'" class="'+cls+'" title="'+(fields[k]?fields[k][0]+' · '+hint(k):caption)+'" aria-label="'+(fields[k]?.[0]||caption)+'" '+(locked()&&['body','roll'].includes(k)?'disabled':'')+'>'+caption+'</button>';
   tools.innerHTML=keys.map(k=>button(k,fields[k][0])).join('')+button('cast',a.mobCast===false?'投影关':'投影开','cast')+button('done','完成','done');
   const knobs=keys.filter(k=>fields[k][1]);if(dragon)knobs.push('wings');
   pins.innerHTML=knobs.map(k=>button(k,'','dot')).join('');
   targets=Array.from(pins.children).map((el,i)=>[el,i===knobs.length-1&&dragon?'rightTip':fields[knobs[i]][1]]);
   shown=token;read.textContent=hint();prev='';
  }
  const cam=d.frame?.cam;if(!cam)return;
  const v={origin:d.data.origin,cam,stage:d.stands,dimension:C.sceneDimension(d.data),targets:d.cameras?.list()};
  const key=JSON.stringify([a,p,cam,a.gazeTarget&&C.subjectPoint(v,a.gazeTarget)]);
  if(prev===key)return;prev=key;
  const points=C.creaturePoints(a,v,p);
  for(const [el,k] of targets){
   const q=points[k];el.hidden=!q||q.forward<.04||q.x<4||q.y<4||q.x>1276||q.y>716;
   if(!el.hidden){el.style.left=q.x/12.8+'%';el.style.top=q.y/7.2+'%'}
  }
 }
 function start(el,e){
  if(d.loading||drag||!layer()||!position()||el.disabled)return;
  const key=el.dataset.creature;if(!fields[key])return;
  d.nav.release();d.history.flush();
  const a=layer(),p=position();
  const changes=fields[key].slice(2).map(([k,name,min,max,s=1])=>{
   const who=k==='heading'?p:a;
   return {k,name,who,old:who[k]??C.mobDefaults[k],min,max,s};
  });
  drag={el,key,a,changes,look:a.gazeTarget,x:e.clientX,y:e.clientY,id:e.pointerId};
  if(e.pointerId!=null){el.setPointerCapture(e.pointerId);el.classList.add('dragging')}
  read.textContent=hint(key);
 }
 function move(x,y){
  if(!drag)return;
  if(drag.key==='head')drag.a.gazeTarget='';
  const msg=drag.changes.map(({k,name,who,old,min,max,s},i)=>{
   const amount=old+(i===0?x:y)*s;
   who[k]=+(k==='heading'?C.turn(amount):C.clamp(amount,min,max)).toFixed(1);
   return name+' '+who[k]+(k==='phase'||k==='wingSpread'||k==='mobLight'||k==='mobGlow'?'%':'°');
  });
  read.textContent=msg.join('　');paint();live();
 }
 function end(cancel){
  if(!drag)return;
  const {el,a,changes,look,id}=drag;drag=null;
  el.classList.remove('dragging');
  if(id!=null&&el.hasPointerCapture(id))el.releasePointerCapture(id);
  if(cancel){for(const {who,k,old} of changes)who[k]=old;a.gazeTarget=look}
  done();paint();read.textContent=hint();
  view.focus({preventScroll:true});
 }
 root.onpointerdown=e=>{
  const el=e.target.closest('button');
  if(!el||e.button||!e.isPrimary||!fields[el.dataset.creature])return;
  e.preventDefault();e.stopPropagation();view.focus({preventScroll:true});start(el,e);
 };
 root.onpointermove=e=>{
  if(!drag||drag.id!==e.pointerId)return;
  const scale=e.shiftKey?.12:.7;move((e.clientX-drag.x)*scale,(e.clientY-drag.y)*scale);
 };
 root.onpointerup=e=>{if(drag?.id===e.pointerId)end(false)};
 root.onpointercancel=e=>{if(drag?.id===e.pointerId)end(true)};
 root.addEventListener('lostpointercapture',e=>{if(drag?.id===e.pointerId)end(true)});
 root.onpointerover=e=>{if(!drag)read.textContent=hint(e.target.closest('button')?.dataset.creature)};
 root.onpointerout=()=>{if(!drag)read.textContent=hint()};
 root.onclick=e=>{
  const k=e.target.closest('button')?.dataset.creature;
  if(!active()||drag||d.loading)return;
  if(k==='done')exit();
  if(k==='cast'){d.history.flush();layer().mobCast=layer().mobCast===false;done()}
 };
 root.onkeydown=e=>{
  const el=e.target.closest('button'),k=el?.dataset.creature;
  if(!fields[k]||!['ArrowUp','ArrowDown','ArrowLeft','ArrowRight'].includes(e.key))return;
  e.stopPropagation();e.preventDefault();start(el,{});
  const scale=e.shiftKey?.1:1;move(((e.key==='ArrowRight')-(e.key==='ArrowLeft'))*scale,((e.key==='ArrowDown')-(e.key==='ArrowUp'))*scale);
  end(false);el.focus({preventScroll:true});
 };
 return {paint,cancel:()=>end(true),busy:()=>!!drag,destroy:()=>root.remove()};
};
})();
