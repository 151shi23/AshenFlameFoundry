/* The pose window shares the editor's mesh and pinhole camera. All handles
   are projected from the same transforms, including creature chains, slim arms, mirrored
   rigs and lying poses. No saved image is rotated or stretched. */
(()=>{
'use strict';
const C=window.CoverStudio,{clamp}=C,rad=Math.PI/180;
const palette=['#ff7685','#70e2bc','#73aaff'];
const sq=(a,b)=>Math.hypot(a[0]-b[0],a[1]-b[1]);
const diff=(a,b)=>[a[0]-b[0],a[1]-b[1]];
const turn=v=>Math.round(((v%360+540)%360-180)*10)/10;
const mobUnit=(fit,w,h,zoom)=>Math.max(.15,Math.min((h-85)/(fit.height*1.17),(w-94)/(fit.width*1.16))*zoom);
function screen(a,sprite,w,h,zoom,pan,rig){
 const {l,u,F,floor}=sprite.projection;
 const fit=a.mobFrame,unit=fit?mobUnit(fit,w,h,zoom):Math.min((h-44)/39,(w-80)/43)*zoom;
 const center=fit?(rig||C.poseRig(a)).world(fit.center):[0,4,0];
 const origin=[w*.5+pan[0]-center[0]*unit,h*.5+unit*center[1]+pan[1]];
 const sx=a.lensShift||0;
 const project=([x,y,z])=>{
  const k=F?F/Math.max(5,F-z):1;
  return [origin[0]+((x-sx)*k+sx)*unit,origin[1]-((y-5)*k+5)*unit,z];
 };
 return {project,origin,floor:fit?.floor??floor,unit,F,x:origin[0]+l*unit/sprite.sc,y:origin[1]+u*unit/sprite.sc};
}
function line(g,points,color,width=1){
 g.beginPath();for(const [x,y] of points)g.lineTo(x,y);
 g.strokeStyle=color;g.lineWidth=width;g.stroke();
}
function disk(g,p,r,fill,edge,w=1){
 g.beginPath();g.arc(p[0],p[1],r,0,Math.PI*2);g.fillStyle=fill;g.fill();
 if(edge){g.lineWidth=w;g.strokeStyle=edge;g.stroke()}
}
function floorGrid(g,rig,cam){
 const {project,floor}=cam;
 const map=(x,z)=>project(rig.world([x,floor,z]));
 const edge=32;
 g.save();
 for(let i=-edge;i<=edge;i+=4){
  const ink=i===0?'#93c4ff54':i%16===0?'#91abd639':'#91abd621';
  line(g,[map(i,-edge),map(i,edge)],ink);
  line(g,[map(-edge,i),map(edge,i)],ink);
 }
 g.beginPath();for(let i=0;i<=64;i++){
  const t=i*Math.PI/32;
  const [x,y]=map(9*Math.cos(t),6*Math.sin(t));g.lineTo(x,y);
 }
 g.fillStyle='#05081765';g.fill();
 g.restore();
}
function paint(g,w,h,frame,ui){
 g.clearRect(0,0,w,h);
 if(!frame)return null;
 const {a,sprite}=frame,rig=C.poseRig(a),cam=screen(a,sprite,w,h,ui.zoom,ui.pan,rig);
 const {project,unit,x,y}=cam,k=unit/sprite.sc;
 if(ui.floor)floorGrid(g,rig,cam);
 g.save();g.imageSmoothingEnabled=k<1.05;
 g.drawImage(sprite.img,x,y,sprite.w*k,sprite.h*k);
 if(sprite.bloom&&ui.gear){
  const {img,pad,step}=sprite.bloom;g.globalCompositeOperation='screen';
  g.drawImage(img,x-pad*k,y-pad*k,img.width*step*k,img.height*step*k);
 }
 g.restore();
 const joints=Object.entries(rig.joints).map(([id,b])=>({id,pivot:project(b.center),end:project(b.tip),bone:b})).sort((x,y)=>x.end[2]-y.end[2]);
 const selected=joints.find(b=>b.id===ui.joint)||joints[0],rings=[],arrows=[];
 if(ui.guides){
  g.save();g.lineJoin='round';g.lineCap='round';
  for(const j of joints){
   const active=j.id===ui.joint;
   if(active||ui.skeleton){
    line(g,[j.pivot,j.end],'#07112a9e',4);line(g,[j.pivot,j.end],active?'#ffedb5':'#e2ecff9a',1.65);
    disk(g,j.pivot,3,active?'#ffe3a1':'#eff4ff','#162840',1.4);
   }
  }
  const size=a.mob?C.clamp(67/unit,1,45):(ui.joint==='body'?6.7:ui.joint==='head'?5.8:4.7);
  if(ui.move){
   const {pivot,bone}=selected,anchor=project(bone.anchor);
   if(sq(anchor,pivot)>3){
    g.setLineDash([4,4]);line(g,[anchor,pivot],'#fff5c4c9',1.5);g.setLineDash([]);
    disk(g,anchor,5,'#0a182eab','#ffecb9',1.6);
   }
   const length=clamp(87/unit,3.3,13);
   for(const [axis,v] of bone.basis.entries()){
    const p=project(bone.center.map((q,j)=>q+length*v[j])),n=sq(p,pivot);
    if(n<20)continue;
    arrows.push({axis,p,pivot});
    const hot=axis===ui.axis,ink=palette[axis],u=(p[0]-pivot[0])/n,vv=(p[1]-pivot[1])/n;
    line(g,[pivot,p],'#10182ab3',hot?6:5);line(g,[pivot,p],ink,hot?3.6:2.3);
    g.beginPath();g.moveTo(p[0]+u*6,p[1]+vv*6);
    g.lineTo(p[0]-u*8+vv*5,p[1]-vv*8-u*5);g.lineTo(p[0]-u*8-vv*5,p[1]-vv*8+u*5);
    g.closePath();g.fillStyle=ink;g.fill();
    g.fillStyle='#101824';g.font='bold 12px Segoe UI';g.textAlign='center';g.textBaseline='middle';
    const x=p[0]+u*16,y=p[1]+vv*16;disk(g,[x,y],8,ink);g.fillStyle='#101824';g.fillText('XYZ'[axis],x,y);
   }
   disk(g,pivot,8,'#fff0ba','#271b0f',1.7);
  }else for(let axis=0;axis<3;axis++){
   const points=[];
   for(let i=0;i<=96;i++){
    const t=i*Math.PI/48;points.push(project(selected.bone.ring(axis,t,size)));
   }
   rings.push({axis,points});
   const hot=axis===ui.axis;
   g.globalAlpha=hot?1:.81;line(g,points,'#070a1d91',hot?5.4:4);
   line(g,points,palette[axis],hot?3:2);
   for(let i=0;i<96;i+=24)disk(g,points[i],hot?3.4:2.5,palette[axis],'#16243b');
   g.globalAlpha=1;
  }
  for(const b of joints){
   const on=b.id===ui.joint;
   disk(g,b.end,on?9:6.3,on?'#ffdc87':'#192840d6','#061325c9',3);
   disk(g,b.end,on?8:6,on?'#ffdc87':'#29446e',on?'#fff2c9':'#d1e2ff',1.9);
   if(on)disk(g,b.end,2.5,'#6a4621');
  }
  g.restore();
 }
 // Persistent orientation indicator, independent of the current limb.
 const widget=[w-61,59];
 g.save();g.font='bold 10px "Segoe UI"';g.textAlign='center';g.textBaseline='middle';
 const axes=palette.map((color,i)=>{
  const p=rig.world([0,1,2].map(j=>Number(i===j)*28));
  return {p:[widget[0]+p[0],widget[1]-p[1]],z:p[2],i,color};
 }).sort((a,b)=>a.z-b.z);
 for(const {p,i,color} of axes){
  line(g,[widget,p],color,1.7);disk(g,p,8,color,'#0d1729',1.6);
  g.fillStyle='#101829';g.fillText('XYZ'[i],p[0],p[1]);
 }
 g.restore();
 return {joints,selected,rings,arrows,rig,cam,a};
}
function hitRing(point,points,start=null){
 let best={index:0,d:Infinity};
 for(let i=0;i<96;i++){
  const a=points[i],b=points[i+1],dx=b[0]-a[0],dy=b[1]-a[1];
  const f=clamp(((point[0]-a[0])*dx+(point[1]-a[1])*dy)/(dx*dx+dy*dy||1),0,1);
  const d=sq(point,[a[0]+dx*f,a[1]+dy*f]);
  const index=i+f,dist=start===null?0:Math.min(Math.abs(index-start),96-Math.abs(index-start));
  if(d+dist*.13<best.d)best={d:d+dist*.13,index};
 }
 return best;
}
function pick(frame,p,state){
 if(!frame||!state.guides)return null;
 if(state.move){
  const j=frame.selected;
  if(sq(p,j.pivot)<11)return {kind:'move',...j};
  for(const {axis,p:tip,pivot} of frame.arrows){
   const v=diff(tip,pivot),n=sq(tip,pivot),r=diff(p,pivot),len=(v[0]*r[0]+v[1]*r[1])/n;
   if(len>10&&len<n+25&&Math.abs(r[0]*v[1]-r[1]*v[0])/n<9)return {kind:'axis',axis,...j};
  }
 }
 const ends=frame.joints.filter(j=>sq(j.end,p)<=12);
 if(ends.length)return {kind:state.move?'move':'limb',...ends.at(-1)};
 const rings=frame.rings.map(r=>({...r,...hitRing(p,r.points)})).sort((a,b)=>a.d-b.d);
 if(rings[0]?.d<7)return {kind:'ring',...rings[0]};
 const body=frame.joints.map(j=>{
  const v=diff(j.end,j.pivot),t=clamp(((p[0]-j.pivot[0])*v[0]+(p[1]-j.pivot[1])*v[1])/(v[0]*v[0]+v[1]*v[1]||1),.15,.93);
  return {...j,kind:state.move?'move':'select',d:sq(p,[j.pivot[0]+v[0]*t,j.pivot[1]+v[1]*t])};
 }).sort((a,b)=>a.d-b.d);
 return body[0].d<Math.max(10,frame.cam.unit*1.8)?body[0]:null;
}
// Damped least-squares solve for a rigid limb. The two image coordinates
// leave one free degree of rotation, so use the smallest angular correction.
function reach(a,key,cam,target){
 const angles=a.mob?C.mobBoneValues(a,key):a.angles[key]||=C.actorAngles(a)[key].slice();
 const point=()=>{
  if(a.mob)(a.mobBones??={})[key]=[...angles,...C.mobBoneValues(a,key,true)];
  return cam.project(C.poseRig(a).joints[key].tip);
 };
 const axes=a.mob||key==='head'?[0,1,2]:[0,2];
 for(let step=0;step<9;step++){
  const now=point(),err=diff(target,now);
  if(Math.hypot(...err)<.14)break;
  const matrix=axes.map(i=>{
   const orig=angles[i];angles[i]+=.45;
   const projected=point();angles[i]=orig;
   return diff(projected,now).map(d=>d/.45);
  });
  const damp=Math.max(.035,cam.unit*.018)**2;
  let xx=damp,xy=0,yy=damp;
  for(const [x,y] of matrix){xx+=x*x;xy+=x*y;yy+=y*y}
  const det=xx*yy-xy*xy;
  const u=(yy*err[0]-xy*err[1])/det,v=(xx*err[1]-xy*err[0])/det;
  const da=matrix.map(([x,y])=>x*u+y*v);
  const factor=Math.min(1,13/(Math.hypot(...da)||1));
  for(const [i,axis] of axes.entries())angles[axis]+=da[i]*factor;
 }
 for(const axis of axes)angles[axis]=turn(angles[axis]);
 return angles;
}
// Solve translation on a plane through the picked point at fixed depth.
 // Parent space is orthonormal even after a mirror or a body rotation.
 // For a single gizmo axis use the exact inverse of its projected line.
function displacement({cam,bone,axis,startOffset},dx,dy,snap){
 const depth=cam.F?Math.max(5,cam.F-bone.center[2]):0;
 const pixels=cam.unit*(depth?cam.F/depth:1);
 const change=bone.basis.map(([x,y,z])=>(x*dx-y*dy)/pixels);
 if(axis!=null){
  const vec=bone.basis[axis],at=bone.center;
  const screen0=cam.project(at),screen1=cam.project(at.map((k,i)=>k+vec[i]));
  const [u,v]=diff(screen1,screen0),den=u*u+v*v;
  let amount=den>1e-7?(dx*u+dy*v)/den:0;
  if(depth)amount=amount*depth/Math.max(1,depth+(amount-1)*vec[2]);
  change.fill(0);change[axis]=amount;
 }
 return startOffset.map((v,i)=>snap&&(axis==null||i===axis)?Math.round(v+change[i]):v+change[i]);
}
function create(canvas,ui,source,onChange,onError){
 const g=canvas.getContext('2d'),lane=C.actorLane(),controller=new AbortController();
 const on=(target,event,fn,opts={})=>target.addEventListener(event,fn,{signal:controller.signal,...opts});
 let drag=null,w=0,h=0,frame=null,guides=null,waiting=false,next=null,request=0,refresh=0,closed=false;
 function draw(){
  if(!w||!h||closed)return;
  guides=paint(g,w,h,frame,ui);
 }
 function pump(){
  refresh=0;if(waiting||closed||!next)return;
  const {a,live,id}=next;next=null;waiting=true;
  const light={...(ui.lighting||C.lightFor(C.app.s.light,a)),skipProjection:true};
  const nominal=a.mobFrame?clamp(mobUnit(a.mobFrame,w,h,ui.zoom)*32*(live?.58:1.36),32,2300):live?216:Math.min(880,Math.max(380,Math.round(h*ui.zoom*.94)));
  let result;
  try{result=C.actorRender(a,nominal,light,live,lane)}
  catch(e){waiting=false;onError(e);return}
  Promise.resolve(result).then(sprite=>{
   if(!sprite||closed)return;
   frame={sprite,a};draw();
   if(id===request){canvas.dataset.ready='yes';canvas.setAttribute('aria-busy','false')}
  }).catch(e=>{if(!closed)onError(e)}).finally(()=>{waiting=false;if(next&&!closed)pump()});
 }
 function render(live=false){
  if(closed)return;
  const a=source();
  if(!ui.gear){a.left=a.right='none';a.elytra=false;a.cape='none';delete a.headItem;a.armor=C.armorSet('none')}
  a.disperse=0;
  canvas.dataset.ready='pending';canvas.setAttribute('aria-busy','true');
  next={a,live,id:++request};
  if(!refresh&&!waiting)refresh=requestAnimationFrame(pump);
 }
 const observer=new ResizeObserver(()=>{
  const r=canvas.getBoundingClientRect(),pixel=Math.min(window.devicePixelRatio||1,2);
  w=r.width;h=r.height;
  canvas.width=Math.round(w*pixel);canvas.height=Math.round(h*pixel);g.setTransform(pixel,0,0,pixel,0,0);
  draw();render();
 });
 const pos=e=>{const r=canvas.getBoundingClientRect();return [e.clientX-r.left,e.clientY-r.top]};
 on(canvas,'contextmenu',e=>e.preventDefault());
 on(canvas,'pointerdown',e=>{
  if(drag||!guides||![0,1,2].includes(e.button))return;
  canvas.focus({preventScroll:true});e.preventDefault();
  const p=pos(e),hit=e.button===0&&pick(guides,p,ui);
  if(hit?.kind==='select'){ui.joint=hit.id;onChange('joint');draw();return}
  if(hit?.id)ui.joint=hit.id;
  if(hit?.axis!=null)ui.axis=hit.axis;
  const kind=hit?.kind||(e.button===1?'pan':'view');
  const a=source();
  if(a.mob&&!Object.hasOwn(C.poseRig(a).joints,ui.joint))return;
  drag={...hit,kind,start:p,prev:p,pointer:e.pointerId,cam:guides.cam,progress:0,at:hit?.index,
   move:[0,0],startOffset:a.mob?C.mobBoneValues(a,ui.joint,true):C.jointOffset(a,ui.joint).slice(),
   startAngle:a.mob?C.mobBoneValues(a,ui.joint)[ui.axis]:C.actorAngles(a)[ui.joint][ui.axis]};
  if(kind!=='view'&&kind!=='pan')onChange('start');
  canvas.setPointerCapture(e.pointerId);draw();
 });
 on(canvas,'pointermove',e=>{
  const p=pos(e);
  if(!drag){canvas.style.cursor=pick(guides,p,ui)?'pointer':'grab';return}
  if(e.pointerId!==drag.pointer)return;
  const speed=e.shiftKey?.2:1,[dx,dy]=diff(p,drag.prev);
  drag.prev=p;
  if(drag.kind==='view'){
   ui.view.yaw=C.turn(ui.view.yaw+dx*.53*speed);
   ui.view.pitch=clamp(ui.view.pitch+dy*.42*speed,-89,89);
   onChange('view');render(true);
  }else if(drag.kind==='pan'){
   ui.pan[0]=clamp(ui.pan[0]+dx,-w,w);ui.pan[1]=clamp(ui.pan[1]+dy,-h,h);draw();
  }else if(drag.kind==='move'||drag.kind==='axis'){
   drag.move[0]+=dx*speed;drag.move[1]+=dy*speed;
   onChange('offset',displacement(drag,...drag.move,e.ctrlKey));render(true);
  }else if(drag.kind==='ring'){
   const i=hitRing(p,drag.points,drag.at).index;
   const dt=(i-drag.at+144)%96-48;
   drag.progress+=dt*3.75*speed;drag.at=i;
   const value=drag.startAngle+drag.progress;
   onChange('angle',turn(e.ctrlKey?Math.round(value/15)*15:value));render(true);
  }else if(drag.kind==='limb'){
   const a=source(),target=drag.end.slice(0,2);
   if(!drag.goal)drag.goal=target;
   drag.goal[0]+=dx*speed;drag.goal[1]+=dy*speed;
   onChange('limb',reach(a,ui.joint,drag.cam,drag.goal));render(true);
  }
 });
 const finish=e=>{
  if(!drag||e.pointerId!==drag.pointer)return;
  const saved=drag;drag=null;
  if(canvas.hasPointerCapture(e.pointerId))canvas.releasePointerCapture(e.pointerId);
  if(saved.kind!=='view'&&saved.kind!=='pan')onChange(e.type==='pointercancel'?'cancel':'end');
  render();
 };
 for(const k of ['pointerup','pointercancel','lostpointercapture'])on(canvas,k,finish);
 on(canvas,'wheel',e=>{
  e.preventDefault();if(drag)return;
  ui.zoom=clamp(ui.zoom*Math.exp(-e.deltaY*.0013),.35,3.5);
  draw();onChange('view');render();
 },{passive:false});
 observer.observe(canvas);
 return {render,draw,active:()=>!!drag,close(){
  closed=true;controller.abort();observer.disconnect();cancelAnimationFrame(refresh);lane.close();next=frame=guides=null;
 }};
}
C.poseViewport={create,screen,reach,hitRing,paint,displacement};
})();
