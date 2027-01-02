/* Edit a saved stand in a 2D view. The camera and the world-space foot
   remain the source of truth. Screen coordinates are always reprojected. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,btn,esc,icon}=A;
const modes={floor:'贴地',parallel:'等距平移',lift:'升降'};
const hints={floor:'拖动脚印或人物，沿地形移动。远处会变小。',parallel:'沿画面平移，保持镜头距离和大小。可悬空或穿过地形。',lift:'上下拖动，调整离地高度，水平位置保持不变。'};
const plus=(a,b)=>a.map((x,i)=>x+b[i]),minus=(a,b)=>a.map((x,i)=>x-b[i]);
const rounded=n=>Number(n.toFixed(3));
const foot=p=>plus(p.at,[0,(p.raise||0)+(p.cut==='upper'?p.height*.25:0),0]);
const pins=()=>A.s?.background?.view?.stage||[];
const pin=id=>pins().find(p=>p.id===id);
const subject=id=>C.stageSubjects(A.s).find(a=>C.subjectId(a)===id);
const enabled=id=>pin(id)&&!A.locked(id)&&!C.sceneLocked(A.s.background.view,id)&&subject(id)?.visible;
let active=false,mode='floor',recent=null,message='';
const available=()=>pins().length>0;
const dataFor=b=>{
 const data=recent?.file===b.file&&recent.data?recent.data:A.worldData?.frames?.has(b.file)?A.worldData.data:null;
 return C.buildField.matches(data,b.view?.build)?data:null;
};
const selected=()=>A.right==='object'&&A.chosen().length&&A.chosen().every(id=>A.pinned(id));
function sync(){
 if(active&&(!available()||!selected()||A.maskTool||A.space||A.aimPick))active=false;
 const button=$('canvas-tools').querySelector('[data-action="canvas-stand"]');
 button.hidden=!available();button.setAttribute('aria-pressed',String(active));
 $('surface').classList.toggle('stand-mode',active);
 if(active)$('canvas-tools').querySelector('[data-action="canvas-select"]').setAttribute('aria-pressed','false');
}
function off(){active=false;message='';sync()}
function toggle(force){
 if(active&&!force){off();A.refresh(true);return}
 A.directPose.off2D();A.stopMask();
 if(!selected()){
  const key=[A.currentActor,...pins().map(p=>p.id)].find(enabled);
  if(!key){A.toast(available()?'请先显示 3D 对象并解除画布锁定':'请先在 3D 布景放置对象');return}
  A.selectObject(key);
 }
 if(!A.chosen().every(enabled)){A.toast('请先显示所选对象并解除画布锁定');return}
 A.directPick=true;A.showGuides=true;active=true;message='';
 A.refresh(false);$('stage').focus({preventScroll:true});
}
function panel(){
 if(!selected())return '';
 const locked=!A.chosen().every(enabled);
 if(!active){
  if(locked)return A.note('请先显示并解锁对象，再调整 3D 站位。');
  return '<button type="button" class="stand-enter" data-action="canvas-stand" title="保留透视、遮挡和 3D 站位 (G)">'+icon('feet')+'在画布调整站位 <kbd>G</kbd></button>';
 }
 const p=pin(A.selection);
 const tip=mode==='floor'&&!C.stageDepth(A.s.background)?'此工程没有深度图，将沿当前脚底的水平面移动。':hints[mode];
 return '<div class="stand-panel"><div class="stand-head">'+icon('feet')+'<b>调整 3D 站位</b><span class="fill"></span>'+btn('canvas-select','完成','check')+'</div>'+
  '<div class="stand-options">'+Object.entries(modes).map(([key,name])=>`<button data-action="stand-mode" data-val="${key}" aria-pressed="${key===mode}" title="${hints[key]}">${name}</button>`).join('')+'</div>'+
  '<p>'+tip+'</p><div class="world-fields">'+foot(p).map((n,i)=>`<label>${'XYZ'[i]}<input aria-label="世界坐标 ${'XYZ'[i]}" data-world-axis="${i}" type="number" step="0.01" value="${rounded(n)}"></label>`).join('')+'</div>'+
  '<div class="stand-info" role="status"></div></div>';
}
// Intersect a pointer ray with a horizontal plane in world coordinates.
// Skip horizon rays instead of producing a near-infinite displacement.
function plane(view,x,y,height){
 const {cam,origin}=view,ray=minus(C.unprojectPoint(cam,x,y,1),cam.pos);
 if(Math.abs(ray[1])<1e-6)return null;
 const t=(height-origin[1]-cam.pos[1])/ray[1];
 if(!(t>.1&&t<4096))return null;
 return plus(origin,cam.pos.map((v,i)=>v+t*ray[i]));
}
// A reopened project can lack the source world. In that case accept a
// tread only when adjacent pixels support a horizontal surface. Do not
// place a foot on a wall or the sky just because it has screen depth.
function storedGround(b,pic,x,y){
 const {width:w,height:h,depth}=pic,{cam,origin}=b.view;
 const u=Math.floor(x*w/1280),v=Math.floor(y*h/720);
 function sample(i,j){
  if(i<0||i>=w||j<0||j>=h)return null;
  const z=depth[i+w*j];
  return z>.04&&z<4096?C.unprojectPoint(cam,(i+.5)*1280/w,(j+.5)*720/h,z):null;
 }
 const hit=sample(u,v);if(!hit)return null;
 const horizontal=(i,j)=>{
  const pt=sample(i,j);if(!pt)return false;
  const span=Math.hypot(hit[0]-pt[0],hit[2]-pt[2]);
  return Math.abs(pt[1]-hit[1])<.001+span*.05&&span<3;
 };
 if(!(horizontal(u+1,v)||horizontal(u-1,v))||!(horizontal(u,v+1)||horizontal(u,v-1)))return null;
 const h0=hit[1]+origin[1],snap=Math.round(h0*16)/16;
 const at=plane(b.view,x,y,Math.abs(snap-h0)<.002?snap:h0);
 return at&&{at};
}
function support(g,x,y){
 const {b,pic,start,keys,data}=g;
 if(!pic){const at=plane(b.view,x,y,start.at[1]);return at&&{at}}
 let hit=data?C.sceneSupport(pic,b.view.cam,data,x,y,start.height,true):storedGround(b,pic,x,y);
 let depth=hit?C.projectPoint(b.view.cam,minus(hit.at,b.view.origin)).forward:Infinity;
 if(!start.cut)for(const q of g.blocks){
  if(keys.has(q.id))continue;
  const at=plane(b.view,x,y,q.at[1]);
  if(!at||Math.abs(at[0]-q.at[0])>q.r||Math.abs(at[2]-q.at[2])>q.r)continue;
  const z=C.projectPoint(b.view.cam,minus(at,b.view.origin)).forward;
  if(z<depth){depth=z;hit={at,on:q.id,offset:[at[0]-q.at[0],at[2]-q.at[2]]}}
 }
 return hit;
}
function begin(id,x,y){
 const b=A.s.background,stage=pins(),keys=new Set(A.chosen());
 if(!keys.has(id)||![...keys].every(enabled)){A.toast('请先显示所选 3D 对象并解除画布锁定');return}
 const members=stage.filter(p=>keys.has(p.id)||keys.has(p.on));
 if(members.some(p=>A.locked(p.id)||C.sceneLocked(A.s.background.view,p.id))){A.toast('上方有锁定对象，请先解锁');return}
 // If the clicked object rides on another selected object, move the
 // support. Its passenger will follow once, via restack.
 const clicked=pin(id),root=keys.has(clicked.on)?clicked.on:id;
 const base=structuredClone(stage),start=base.find(p=>p.id===root);
 const c=C.stageCrop(b),{cam,origin}=b.view;
 const project=at=>C.projectPoint(cam,minus(at,origin));
 const q=project(mode==='floor'?start.at:foot(start));
 if(q.forward<=.1){A.toast('对象位于镜头后方，请在 3D 布景调整');return}
 const blocks=[];
 for(const p of base){
  const a=subject(p.id);
  if(a?.visible&&C.isStageBlock(a))blocks.push({...C.blockTop(p,a),id:p.id,r:p.height*.25});
 }
 message='';
 return {b,base,keys,members:new Set(members.map(p=>p.id)),start,blocks,q,c,x,y,mode,pic:C.stageDepth(b),data:dataFor(b)};
}
function apply(g,delta,hit=null,lift=false){
 const {b,base,keys,members,start,data}=g;
 if(!delta.every(Number.isFinite))return false;
 const draft=structuredClone(base);
 for(const p of draft){
  if(!keys.has(p.id)||keys.has(p.on))continue;
  if(lift){
   const next=(p.raise||0)+delta[1];
   if(next< -8||next>48)return false;
   p.raise=next;
  }else{
   p.at=plus(p.at,delta);
   if(delta[0]||delta[2]||delta[1]){
    delete p.on;delete p.offset;
    if(p.id===start.id&&hit?.on){p.on=hit.on;p.offset=hit.offset}
   }
  }
 }
 C.restack(draft,C.stageSubjects(A.s));
 const grid=data&&C.stageIrradiance({data,draft:A.s,stands:draft,teams:b.view.teams||[],objects:b.view.objects,outputProfile:b.view.render,outputID:b.view.cameraRig?.active},true);
 for(const p of draft)if(members.has(p.id)){
  if(!p.at.every(n=>Number.isFinite(n)&&Math.abs(n)<=6e7)||C.stageProjection(b,p).hidden)return false;
  // Each update starts at pointerdown. The live 2D coordinates, however,
  // belong to the previous pointermove. Regenerate the projection guard.
  delete p.pin;
  delete p.grid;
  if(data){
   if(b.view.render?.environment!==false)p.grid=grid(p);
   p.brightness=C.standLight(data,p);
   p.daylight=C.standSun(data,p,b.view.light);
  }
 }
 b.view.stage=draft;C.applyStands(A.s,true);
 return true;
}
function move(g,x,y){
 const dx=x-g.x,dy=y-g.y;
 if(!g.moved&&Math.hypot(dx,dy)<1.5)return;
 const {q,c,b,start}=g,{cam,origin}=b.view;
 const u=q.x+dx/c.scale,v=q.y+dy/c.sy;
 let ok=false;
 if(g.mode==='floor'){
  const hit=support(g,u,v);
  if(hit)ok=apply(g,minus(hit.at,start.at),hit);
 }else if(g.mode==='parallel'){
  const at=plus(C.unprojectPoint(cam,u,v,q.forward),origin);
  ok=apply(g,minus(at,foot(start)));
 }else{
  ok=apply(g,[0,-dy*q.forward/(cam.f*c.sy),0],null,true);
 }
 message=ok?'':g.mode==='floor'?'这里无法落脚，试试「等距平移」':'超出可移动范围';
 if(ok)g.moved=true;
 readout();A.redraw();
}
function readout(){
 if(!active)return;
 const p=pin(A.selection);if(!p)return;
 const xyz=foot(p);
 for(const el of $('properties').querySelectorAll('[data-world-axis]'))if(el!==document.activeElement)el.value=rounded(xyz[+el.dataset.worldAxis]);
 const info=$('properties').querySelector('.stand-info');
 if(info){
  info.classList.toggle('warn',!!message);
  info.textContent=message||('镜头深度 '+rounded(C.stageProjection(A.s.background,p).sceneLens.forward)+' 格'+(p.on?' · 站在方块上':'')+(A.many()?' · 整组移动':''));
 }
}
function shift(delta,lift=false){
 const g=begin(A.selection,0,0);if(!g)return;
 const before=A.snapshot();
 if(apply(g,delta,null,lift)){message='';A.finishGesture(before)}
 else{message='超出可移动范围';readout()}
}
$('properties').addEventListener('change',e=>{
 const el=e.target;
 if(!active||!el.hasAttribute('data-world-axis'))return;
 const i=+el.dataset.worldAxis,x=el.valueAsNumber,p=pin(A.selection);if(!p)return;
 const n=foot(p)[i];el.value=rounded(n);if(!Number.isFinite(x)||x===rounded(n))return;
 const delta=[0,0,0];delta[i]=x-n;shift(delta,i===1&&!!p.on);
});
$('properties').addEventListener('keydown',e=>{
 if(!active||!e.target.hasAttribute('data-world-axis'))return;
 if(e.key==='Escape'){e.target.value=rounded(foot(pin(A.selection))[+e.target.dataset.worldAxis]);e.target.blur();e.preventDefault()}
 if(e.key==='Enter'){e.target.blur();e.preventDefault();$('stage').focus({preventScroll:true})}
});
function nudge(key,big){
 const dir={arrowleft:[-1,0],arrowright:[1,0],arrowup:[0,-1],arrowdown:[0,1]}[key];
 if(!dir)return false;
 const [x,y]=dir,f=big?10:1,cam=A.s.background.view.cam;
 if(mode==='parallel'){
  const g=begin(A.selection,0,0);if(!g)return true;
  const {q,c}=g;
  shift(minus(C.unprojectPoint(cam,q.x+x*f/c.scale,q.y+y*f/c.sy,q.forward),C.unprojectPoint(cam,q.x,q.y,q.forward)));
 }else if(mode==='lift')shift([0,(x-y)*f/32,0],true);
 else{
  const r=cam.yaw*Math.PI/180,s=Math.sin(r),c=Math.cos(r),side=cam.java?-x:x;
  shift([(c*side-s*y)*f/32,0,(-s*side-c*y)*f/32]);
 }
 return true;
}
function guides(d){
 const p=pin(A.selection);if(!active||!p)return;
 const b=A.s.background,q=C.stageProjection(b,p);
 if(!q.hidden){
  const c=C.stageCrop(b);
  const proj=v=>{const a=C.projectPoint(b.view.cam,minus(v,b.view.origin));return [c.x+a.x*c.scale,c.y+a.y*c.sy,a.forward]};
  const r=p.height*(p.cut?.25:.15);
  const corners=[[-1,-1],[1,-1],[1,1],[-1,1]].map(([x,z])=>proj(plus(p.at,[r*x,0,r*z])));
  if(corners.every(a=>a[2]>.1))for(let i=0;i<4;i++){
   const [x,y]=corners[i],[u,v]=corners[(i+1)%4];d.line(x,y,u,v,'#61efcd',.82,'4 3');
  }
  const [x,y,z]=proj(p.at);
  if(z>.1&&Math.abs(y-q.y)>4)d.line(x,y,q.x,q.y,'#61efcd',.9,'3 3');
  d.point('world-stand',q.x,q.y,modes[mode],mode==='lift'?'move':'feet',{name:true});
 }
 $('cursor-tip').textContent=message||modes[mode]+' · 拖动调整站位 · 方向键微调 · Esc 退出';
 readout();
}
function hit(x,y){return C.pickAt(A.frame.boxes.filter(v=>enabled(v.uid)),x,y)}
A.canvasStand={active:()=>active,available,sync,off,toggle,panel,begin,move,guides,nudge,hit,readout,
 mode:key=>{if(Object.hasOwn(modes,key)){mode=key;message='';A.refresh(true);$('stage').focus({preventScroll:true})}},
 remember:(b,data)=>{recent={file:b.file,data}}};
})();
