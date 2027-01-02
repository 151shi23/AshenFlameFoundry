/* Project rig handles through the sprite's actual camera, crop and rotation.
   The same surface works on a 2D layer and on a depth-tested 3D character. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,icon}=A;
const sq=(p,q)=>Math.hypot(p[0]-q[0],p[1]-q[1]);
const color=['#ff7687','#6bf2bb','#68afff'];
const angle=x=>Math.round(((x%360+540)%360-180)*10)/10;
function projection(b,scale){
 const sp=b.sprite,{l,u,F}=sp.projection,q=sp.scene;
 const bounds=sp.bounds||{left:0,top:0,w:sp.w,h:sp.h};
 const k=b.w/bounds.w,unit=k*sp.sc*scale;
 const rot=(b.angle||0)*Math.PI/180,c=Math.cos(rot),s=Math.sin(rot);
 const sx=q?q.sx:b.poseView.lensShift||0,sy=q?q.sy:5,d=q?F-q.origin[2]:F;
 function project([x,y,z]){
  const t=F?d/Math.max(1.35,F-z):1;
  const dx=(((x-sx)*t+sx)*sp.sc-l-bounds.left-bounds.w/2)*k;
  const dy=(-((y-sy)*t+sy)*sp.sc-u-bounds.top-bounds.h/2)*k;
  return [(b.x+dx*c-dy*s)*scale,(b.y+dx*s+dy*c)*scale,z];
 }
 return {project,unit,F,d,c,s};
}
function create({root,view,actor,box,start,live,done,exit}){
 const layer=document.createElement('div'),dock=document.createElement('div');
 layer.className='direct-pose';dock.className='direct-tools';root.append(layer,dock);
 dock.innerHTML='<select aria-label="预览关节">'+A.option(C.joints,'ra')+'</select>'+
  '<button data-tool="rotate" title="旋转关节 (R)">旋转</button><button data-tool="move" title="移动关节 (G)">移动</button>'+
  '<button data-tool="reset" title="还原当前关节">'+icon('undo')+'</button><button data-tool="done" title="结束动作编辑 (Esc)">'+icon('check')+'完成</button>';
 const field=dock.querySelector('select');
 const button=k=>dock.querySelector('[data-tool="'+k+'"]');
 let joint='ra',moveMode=false,g=null,drag=null,active='',axis=0,hidden=false;
 const focus=()=>(view.id==='surface'?$('stage'):view).focus({preventScroll:true});
 function paint(hide=false){
  hidden=hide;
  const a=actor(),b=a&&box(),w=view.getBoundingClientRect().width,scale=w/1280;
  layer.hidden=dock.hidden=!!hide||!a||!b?.sprite?.projection||!scale;
  if(layer.hidden){g=null;return}
  if(active!==a.id){active=a.id;joint='ra';moveMode=false}
  field.value=joint;
  button('rotate').setAttribute('aria-pressed',String(!moveMode));
  button('move').setAttribute('aria-pressed',String(moveMode));
  const source={...a,...b.poseView};
  const cam=projection(b,scale),rig=C.poseRig(source);
  const joints=Object.entries(rig.joints).map(([id,bone])=>({id,bone,pivot:cam.project(bone.center),end:cam.project(bone.tip)})).sort((a,b)=>a.end[2]-b.end[2]);
  const selected=joints.find(j=>j.id===joint),rings=[],arrows=[];
  g={cam,rig,source,selected,joints,rings,arrows};
  const pt=p=>p[0].toFixed(2)+','+p[1].toFixed(2);
  const line=(points,col,width=2)=>'<polyline points="'+points.map(pt).join(' ')+'" stroke="'+col+'" stroke-width="'+width+'" fill="none" stroke-linecap="round"/>';
  let svg='';
  for(const j of joints)svg+=line([j.pivot,j.end],'#09111fcc',4)+line([j.pivot,j.end],j===selected?'#ffda7b':'#ffffffe0',1.7);
  const radius=C.clamp(46/cam.unit,3,12);
  for(let i=0;i<3;i++){
   const {bone,pivot}=selected;
   if(!moveMode){
    const points=Array.from({length:97},(_,n)=>cam.project(bone.ring(i,n*Math.PI/48,radius)));
    rings.push({points,axis:i});
    svg+=line(points,'#0c122291',4.3)+line(points,color[i],axis===i?2.7:1.9);
   }else{
    const end=cam.project(bone.center.map((v,j)=>v+1.45*radius*bone.basis[i][j]));
    if(sq(end,pivot)<14)continue;
    arrows.push({end,axis:i,pivot});
    svg+=line([pivot,end],'#000a',5)+line([pivot,end],color[i],2.6)+
     '<g transform="translate('+pt(end)+')"><circle r="9" stroke="#132331" fill="'+color[i]+'"/><text y="4" text-anchor="middle" font-size="11" font-weight="bold" fill="#091a30">'+'XYZ'[i]+'</text></g>';
   }
  }
  for(const j of joints){
   svg+='<circle data-joint-tip="'+j.id+'" cx="'+j.end[0]+'" cy="'+j.end[1]+'" r="'+(j===selected?7:5.6)+'" stroke="'+(j===selected?'#fff7ce':'#f4faff')+'" stroke-width="2" fill="'+(j===selected?'#f6ac34':'#19354c')+'"/>';
  }
  layer.innerHTML='<svg width="100%" height="100%" viewBox="0 0 '+w+' '+w*9/16+'">'+svg+'</svg>';
 }
 function pos(e){
  const r=view.getBoundingClientRect();return [e.clientX-r.left,e.clientY-r.top];
 }
 function pick(p){
  if(!g)return null;
  const end=g.joints.slice().sort((a,b)=>sq(p,a.end)-sq(p,b.end))[0];
  if(sq(p,end.end)<12)return {...end,kind:moveMode?'move':'limb'};
  for(const arrow of g.arrows)if(sq(p,arrow.end)<14)return {...g.selected,kind:'axis',axis:arrow.axis};
  const ring=g.rings.map(r=>({...r,...C.poseViewport.hitRing(p,r.points)})).sort((a,b)=>a.d-b.d)[0];
  if(ring?.d<7)return {...g.selected,...ring,kind:'ring'};
  const joint=g.joints.map(j=>{
   const dx=j.end[0]-j.pivot[0],dy=j.end[1]-j.pivot[1];
   const t=C.clamp(((p[0]-j.pivot[0])*dx+(p[1]-j.pivot[1])*dy)/(dx*dx+dy*dy||1),.12,.93);
   return {...j,d:sq(p,[j.pivot[0]+t*dx,j.pivot[1]+t*dy])};
  }).sort((a,b)=>a.d-b.d)[0];
  return joint.d<C.clamp(g.cam.unit*1.8,8,32)?{...joint,kind:moveMode?'move':'limb'}:null;
 }
 function down(e){
  if(e.button!==0||!e.isPrimary||drag||hidden||!actor())return false;
  const p=pos(e),hit=pick(p);
  if(!hit)return false;
  e.preventDefault();e.stopImmediatePropagation();focus();
  const a=actor();start();
  joint=hit.id;axis=hit.axis??axis;
  drag={...hit,a,cam:g.cam,prev:p,dx:0,dy:0,pointer:e.pointerId,at:hit.index,progress:0,source:structuredClone(g.source),
   angles:structuredClone(a.angles),offsets:structuredClone(a.offsets),startOffset:C.jointOffset(a,joint).slice(),startAngle:C.actorAngles(a)[joint][axis]};
  view.setPointerCapture(e.pointerId);view.style.cursor='grabbing';paint();return true;
 }
 function move(e){
  if(!drag){
   if(!actor()||hidden||e.buttons)return false;
   view.style.cursor=pick(pos(e))?'grab':'default';return true;
  }
  const r=drag;
  if(r.pointer!==e.pointerId)return false;
  const p=pos(e),factor=e.shiftKey?.2:1;
  r.dx+=(p[0]-r.prev[0])*factor;r.dy+=(p[1]-r.prev[1])*factor;r.prev=p;
  const a=r.a;
  if(r.kind==='ring'){
   const t=C.poseViewport.hitRing(p,r.points,r.at).index;
   r.progress+=((t-r.at+144)%96-48)*3.75*factor;r.at=t;
   const v=r.startAngle+r.progress;
   (a.angles[joint]??=C.actorAngles(a)[joint].slice())[axis]=angle(e.ctrlKey?Math.round(v/15)*15:v);
  }else if(r.kind==='limb'){
   C.poseViewport.reach(r.source,joint,r.cam,[r.end[0]+r.dx,r.end[1]+r.dy]);
   a.angles[joint]=r.source.angles[joint].slice();
  }else{
   const cam=r.cam,free=r.kind==='move';
   const local={...cam,unit:cam.F?cam.unit*cam.d/cam.F:cam.unit};
   const dx=free?r.dx*cam.c+r.dy*cam.s:r.dx,dy=free?r.dy*cam.c-r.dx*cam.s:r.dy;
   C.setJointOffset(a,joint,C.poseViewport.displacement({...r,cam:local},dx,dy,e.ctrlKey));
  }
  live();paint();return true;
 }
 function end(e,cancel=false){
  if(!drag||e&&e.pointerId!==drag.pointer)return false;
  const r=drag;drag=null;
  if(cancel||e?.type==='pointercancel'){
   r.a.angles=r.angles;if(r.offsets)r.a.offsets=r.offsets;else delete r.a.offsets;
  }
  if(view.hasPointerCapture(r.pointer))view.releasePointerCapture(r.pointer);
  view.style.cursor='';done();paint();return true;
 }
 const command=k=>{
  if(drag||!actor())return;
  if(k==='done'){exit();return}
  if(k==='reset'){
   const a=actor();start();delete a.angles[joint];C.setJointOffset(a,joint,[0,0,0]);done();
  }else moveMode=k==='move';
  focus();paint();
 };
 const key=e=>{
  if(!actor()||hidden||e.altKey||e.metaKey||e.ctrlKey)return false;
  const k=e.key.toLowerCase();
  if(drag){if(k==='escape')end(null,true);e.preventDefault();return true}
  const cmd=({r:'rotate',g:'move',escape:'done',v:'done',p:'done'})[k];
  if(!cmd)return false;
  if(!e.repeat)command(cmd);e.preventDefault();return true;
 };
 dock.onpointerdown=e=>e.stopPropagation();
 dock.ondblclick=e=>e.stopPropagation();
 dock.onclick=e=>{const k=e.target.closest('[data-tool]')?.dataset.tool;if(k)command(k)};
 field.onchange=()=>{joint=field.value;focus();paint()};
 dock.hidden=layer.hidden=true;
 return {paint,down,move,end,key,busy:()=>!!drag,cancel:()=>end(null,true),destroy:()=>{dock.remove();layer.remove()}};
}
let active=false,before=null;
const surface=$('surface');
const current=()=>active&&!A.space&&A.right==='object'&&!A.many()&&!A.maskTool&&A.selected().kind==='actor'&&!A.locked(A.selection)?A.selected().obj:null;
const editor=create({root:surface,view:surface,actor:current,box:()=>A.frame?.boxes.find(b=>b.uid===A.selection),
 start:()=>{A.finishEdit();before=A.snapshot()},live:()=>A.redraw(),
 done:()=>{if(before)A.finishGesture(before);before=null},exit:()=>{off2D();A.redraw()}});
surface.addEventListener('pointerdown',e=>{
 if(!current()||e.button!==0||e.target.closest('.direct-tools')||!surface.querySelector('.direct-pose:not([hidden])'))return;
 if(editor.down(e))return;
 e.preventDefault();e.stopImmediatePropagation();
 const r=surface.getBoundingClientRect();
 const hit=C.pickAt(A.frame.boxes,(e.clientX-r.left)*1280/r.width,(e.clientY-r.top)*720/r.height);
 if(hit?.kind==='actor'&&!A.locked(hit.uid)){A.selectObject(hit.uid);A.tab='pose';A.refresh(false)}
 else{off2D();A.redraw()}
},true);
surface.addEventListener('pointermove',e=>{if(editor.move(e))e.stopImmediatePropagation()},true);
for(const k of ['pointerup','pointercancel','lostpointercapture'])surface.addEventListener(k,e=>{if(editor.end(e))e.stopImmediatePropagation()},true);
function sync(){
 if(active&&!current())active=false;
 for(const k of ['select','pose'])$('canvas-tools').querySelector('[data-action="canvas-'+k+'"]').setAttribute('aria-pressed',String(k==='pose'?active:!active));
 A.canvasStand.sync();
}
function off2D(){active=false;surface.style.cursor='';sync();editor.paint(true)}
function toggle2D(){
 A.canvasStand.off();
 if(active){off2D();A.redraw();return}
 const objs=A.s.actors.filter(a=>a.visible&&!A.locked(a.id)&&A.frame?.boxes.some(b=>b.uid===a.id));
 const a=objs.find(a=>a.id===A.selection)||objs.find(a=>a.id===A.currentActor)||objs[0];
 if(!a){A.toast('请先放置或显示一个未锁定的人物');return}
 A.selectObject(a.id);A.tab='pose';A.showGuides=true;A.directPick=true;active=true;A.refresh(false);$('stage').focus({preventScroll:true});
}
A.directPose={create,enabled2D:()=>!!current(),busy2D:editor.busy,sync,off2D,toggle2D,keys2D:editor.key,
 paint2D(hide){sync();editor.paint(hide);if(current())$('cursor-tip').textContent='拖动关节 · R 旋转 · G 移动 · Esc 完成'}};
})();
