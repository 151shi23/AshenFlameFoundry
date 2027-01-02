// Staging uses an editable draft. Cancelling never moves the 2D layers.
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc}=A;
const qualityKey='athumbnail.viewfinder.quality';
const levels={auto:'自动',full:'完整',three:'3/4',half:'1/2',quarter:'1/4'};
const factors={full:1,three:.75,half:.5,quarter:.25};
C.previewQuality=(el,select,readout)=>{
 const cores=navigator.hardwareConcurrency||4,memory=navigator.deviceMemory||0;
 const tier=cores<=2||memory&&memory<=2?2:cores<8||memory&&memory<6?1:0;
 const full=()=>C.clamp(Math.ceil(el.clientWidth*(devicePixelRatio||1)/16)*16,480,1280);
 const steps=[1,.75,.5,.375,.25],names=['完整','3/4','1/2','3/8','1/4'];
 let auto=tier,requested='auto',slow=0,fast=0,average=0,first=true,gpu=null;
 try{const value=localStorage.getItem(qualityKey);if(Object.hasOwn(levels,value))requested=value}catch{}
 select.innerHTML=A.option(levels,requested);
 const factor=()=>factors[requested]||steps[auto];
 let still=100;
 const width=live=>Math.round(full()*(live?factor():still/100));
 const describe=()=>{
  const label=requested==='auto'?names[auto]:'';
  if(label!==readout.textContent)readout.textContent=label;
  const help='移动时 '+width(true)+' px · 静止 '+width(false)+' px · '+cores+' 个逻辑处理器'+(memory?' · 可用内存分档 '+memory+' GB':'')+
   (average?' · 最近帧耗时 '+Math.round(average)+' ms':'')+'。仅在本机测量，不影响导出。';
  if(readout.title!==help)readout.title=select.title=help;
 };
 function moving(value){
  requested=Object.hasOwn(levels,value)?value:'auto';select.value=requested;
  slow=fast=average=0;
  try{localStorage.setItem(qualityKey,requested)}catch{}
  describe();
 }
 select.onchange=()=>{moving(select.value);el.focus({preventScroll:true})};
 describe();
 return {width,moving,still:n=>{still=n;describe()},backend(accelerated){
  if(gpu===accelerated)return;
  gpu=accelerated;
  // A cold CPU preview must not queue a full-size ray trace on the first
  // drag. Start from a small pixel budget until hardware is ready.
  const maxWidth=[480,360,256][tier];
  auto=gpu?tier:steps.findIndex((s,i)=>full()*s<=maxWidth||i===steps.length-1);
  slow=fast=average=0;first=true;describe();
 },record(ms,backend=gpu){
  if(backend!==gpu)return;
  if(first){first=false;return}
  average=average?.7*average+.3*ms:ms;
  if(requested==='auto'){
   slow=average>38?slow+1:0;fast=average<14?fast+1:0;
   if(slow>=3&&auto<steps.length-1){
    auto=Math.min(steps.length-1,auto+(average>90?2:1));slow=fast=average=0;
   }else if(fast>=12&&auto>0){auto--;slow=fast=average=0}
  }
  describe();
 }};
};
const visible=d=>C.stageSubjects(d.draft).filter(a=>a.visible);

const getID=C.subjectId;
const choice=(name,k,options,value)=>`<label class="stand-pair"><span>${esc(name)}</span>
 <select data-setting="${k}" aria-label="${esc(name)}">${A.option(options,value)}</select></label>`;
C.sceneDraft=(d,cam,light,save=false)=>{
 const grid=C.stageIrradiance(d,save),render=C.renderPrefs(d,save);
 const axes=p=>p.poseAxes?.slice()||(save&&d.draft.actors.some(a=>a.id===p.id&&(p.tilt||a.roll||a.rotation))?[0,0]:undefined);
 return {
 ...C.sceneFlags(d,save),
 embers:C.localEmitters(d,save),teamLight:C.teamIrradiance(d,save),
 targets:!save&&d.draft?.labels.some(a=>a.gazeTarget?.startsWith('cam-'))?d.cameras?.list():undefined,
 cam,light,render,teams:d.teams?.length?d.teams:undefined,focus:C.newFocus(d.focus),style:d.style,weather:d.weather,match:$('match-light').checked,stage:d.stands.map(p=>({id:p.id,at:p.at.slice(),heading:p.heading,tilt:p.tilt||0,poseAxes:axes(p),legacyLift:p.legacyLift,height:p.height,dim:p.dim,raise:p.raise||0,on:p.on,offset:p.offset?.slice(),cut:p.cut,grid:grid(p),brightness:render?.environment===false?[15,0]:C.standLight(d.data,p),daylight:render?.environment===false?1:C.standSun(d.data,p,light)})),
 dimension:C.sceneDimension(d.data),origin:[...d.data.origin]
 };
};
function standState(d,pic,cam,light,personLight,live){
 const view=C.sceneDraft(d,cam,light);
 const b={...C.backdropDefaults(),kind:'world',liveDepth:pic,view,inMotion:live,teamPicking:d.frame?.pic===pic};
 const l={...C.lightDefaults,...d.draft.light,...C.finishGrade(d),...personLight};
 const shown=new Set(d.stands.map(p=>p.id));
 const placed=list=>list.filter(a=>shown.has(getID(a))&&a.visible).map(a=>({...C.sampleActor(d,a)}));
 const s={background:b,look:d.draft.look,actors:placed(d.draft.actors),army:{show:false},light:l,fx:[],labels:placed(d.draft.labels)};
 C.applyStands(s);
 return s;
}
// Render independent character surfaces while the terrain worker is
// tracing the same camera. The final compositor still owns depth, fog,
// shadows, and ordering. Match signatures at presentation so a pose edit
// made while a worker is busy can never be overwritten by old pixels.
const keyOf=job=>C.actorKey(job.a,job.height,job.light);
C.stageCast=d=>{
 const pool=[],cores=navigator.hardwareConcurrency||4;
 const limit=cores<=2?0:cores<=4?1:Math.min(4,Math.floor(cores/3));
 let busy=false,closed=false;
 async function primeActors(width,cam,light,personLight,live){
  if(closed||busy||!limit||!d.stands.length&&(live||!d.teams?.length))return null;
  const s=standState(d,null,cam,light,personLight,live);
  const jobs=C.coverJobs(s,width,'',live).filter(q=>q.height>=55&&q.height<=1100).sort((a,b)=>b.height-a.height);
  if(!live)jobs.push(...C.teamSpriteJobs(s,width));
  if(!jobs.length)return null;
  const rendered=new Map(),pack=C.pack?.key;
  let pixels=0,next=0;
  busy=true;
  async function paint(lane){
   while(next<jobs.length&&!closed&&pack===C.pack?.key){
    const job=jobs[next++],key=keyOf(job);
    if(rendered.has(key))continue;
    const a=job.a;
    rendered.set(key,null);
    const sprite=await C.actorRender(a,job.height,job.light,live,lane,!live&&!job.unit);
    if(!sprite)return;
    rendered.set(key,sprite);
    pixels+=sprite.w*sprite.h;
    if(pixels>1400000)next=jobs.length;
   }
  }
  const count=Math.min(limit,jobs.length);
  while(pool.length<count)pool.push(C.actorLane());
  const timer=setTimeout(()=>{
   // A browser suspending a worker must never leave a camera input stuck.
   for(const lane of pool)lane.close();
   pool.length=0;next=jobs.length;
  },live?1250:4500);
  try{await Promise.allSettled(pool.slice(0,count).map(paint))}
  finally{clearTimeout(timer);busy=false}
  return {pack,rendered};
 }
 const stripes=C.teamLanes();
 async function prime(width,cam,light,personLight,live=true){
  const actors=primeActors(width,cam,light,personLight,live);
  if(!live||closed||!stripes.active||!d.teams?.some(t=>t.visible&&t.points.length))return actors;
  const state=standState(d,null,cam,light,personLight,true);
  const [cast,team]=await Promise.all([actors,C.prepareTeamStrips(stripes,state,width)]);
  return team?{...cast,team}:cast;
 }
 return {prime,close(){closed=true;stripes.close();for(const lane of pool)lane.close();pool.length=0}};
};
C.renderStands=(d,pic,cam,light,personLight,live=false,primed=null,destination=null)=>{
 if(!d.teams?.some(t=>t.visible&&t.points.length)&&!d.draft.look?.amount&&(!d.focus||!d.focus.amount||['off','pack'].includes(d.focus.mode))&&!d.stands.length&&!d.finish.bloom&&!d.finish.vignette&&!d.finish.lowerFade&&!d.finish.upperFade&&d.finish.saturation===100&&d.finish.contrast===100){d.hitBoxes=[];d.teamHits=null;return pic}
 const s=standState(d,pic,cam,light,personLight,live);
 // Transient frames can reuse a compositor surface. PNG and project
 // captures own their canvas and never alias the next moving frame.
 const canvas=live?(destination??(d.liveCanvas??=C.canvas(pic.width,pic.height))):C.canvas(pic.width,pic.height);
 const paint=primed&&primed.pack===C.pack?.key?job=>primed.rendered.get(keyOf(job))||
  C.actorRender(job.a,job.height,job.light,live,null,!live):undefined;
 if(primed?.team)s.background.preparedTeam=primed.team;
 if(!live&&paint)s.background.teamSprites=primed.rendered;
 const result=C.drawCover(canvas,s,pic,pic.width,'',live,paint);
 if(pic===d.frame?.pic){d.hitBoxes=result.boxes;d.teamHits=s.background.teamHits||null}
 return canvas;
};
// Calculate a shot from this particular pose. Use the stand's actual origin
// (feet), so a long tail, spread wing or offset head never shifts the anchor.
C.frameCreature=(d,p,piece,opt,crop)=>{
 const a=C.navigationSubject(piece,p);if(!a)return;
 const unit=p.height/32,java=!!d.data.place,pose={...a,pitch:opt.elevation,roll:0,
  yaw:C.turn((java?-1:1)*(180+opt.angle-p.heading)),mirror:!!piece.flip};
 const points=C.mobShotPoints(pose),bank=(opt.bank||0)*Math.PI/180,bx=Math.cos(bank),by=Math.sin(bank);
 const x=[],y=[],z=[];
 for(const [u,v,w] of points){
  x.push((u*bx+v*by)*unit);y.push((v*bx-u*by)*unit);z.push(w*unit);
 }
 const near=Math.max(...z);
 const {width}=C.platformBounds(d.draft);
 const factor=crop==='close'?1.78:crop==='medium'?1.34:1;
 const targetW=width*.72*factor,targetH=488*factor;
 // Project the real corners. Re-centre for the perspective shift of
 // the nearer end of the model instead of aiming at its bounding sphere.
 let dx=(Math.max(...x)+Math.min(...x))/2,dy=(Math.max(...y)+Math.min(...y))/2;
 let dist=Math.max(.85,near+unit*1.7,p.height*opt.f/2300);
 for(let pass=0;pass<4;pass++){
  dist=Math.max(.85,near+unit*1.7,p.height*opt.f/2300);
  for(let i=0;i<z.length;i++)dist=Math.max(dist,z[i]+2*opt.f*Math.max(Math.abs(x[i]-dx)/targetW,Math.abs(y[i]-dy)/targetH));
  const center=(v,a)=>{
   let lo=Infinity,hi=-Infinity;
   for(let i=0;i<z.length;i++){const d=(v[i]-a)/(dist-z[i]);lo=Math.min(lo,d);hi=Math.max(hi,d)}
   return a+(hi+lo)*.5*(dist-near);
  };
  if(pass<3){dx=center(x,dx);dy=center(y,dy)}
 }
 const camera={...C.orbitCamera({...opt,distance:1}),java};
 opt.at=C.unprojectPoint(camera,camera.shift[0]+dx*opt.f,camera.shift[1]-dy*opt.f,1);
 opt.distance=dist;
};
// A gliding player's body can be more than a block away from the
// upright mid-point. Keep the orbit target in the rig, independent of
// the angle of observation. Only the framing distance depends on the view.
function framePosedPlayer(d,p,a,opt,crop){
 const model=C.navigationSubject(a,p),{anchors,origin,faces}=C.navigationModel(model);
 const java=!!d.data.place,axes=C.stageBasis(p,java),unit=p.height/32;
 const foot=p.at.map((v,i)=>v-d.data.origin[i]+(i===1?p.raise||0:0));
 const point=q=>foot.map((n,i)=>n+unit*((q[0]-origin[0])*axes[0][i]+(q[1]-origin[1])*axes[1][i]+(q[2]-origin[2])*axes[2][i]));
 let focus=anchors.center;
 if(crop!=='full'){
  const neck=C.poseRig({...model,yaw:0,pitch:0,roll:0}).joints.head.center;
  const k=crop==='close'?1:.54;
  focus=focus.map((v,i)=>v+k*((neck[i]+anchors.head[i])*.5-v));
 }
 opt.at=point(focus);
 if(crop!=='full')return;
 const cam={...C.orbitCamera(opt),java},bounds=C.platformBounds(d.draft);
 const halfWidth=.86*Math.max(1,Math.min(cam.shift[0]-bounds.x,1280-bounds.right-cam.shift[0]));
 const halfHeight=720*.405,bank=(opt.bank||0)*Math.PI/180,cs=Math.cos(bank),sn=Math.sin(bank);
 let back=0;
 for(const face of faces)for(const q of [face.p,face.p1,face.p2,face.p3]){
  const {horizontal:x,vertical:y,forward}=C.projectPoint(cam,point(q));
  const need=cam.f*Math.max(Math.abs(x*cs+y*sn)/halfWidth,Math.abs(y*cs-x*sn)/halfHeight);
  back=Math.max(back,Math.max(.12,need)-forward);
 }
 opt.distance+=back;
}
C.frameStanding=(d,p,side=0,crop='full')=>{
 const {origin}=d.data;
 const piece=C.stageSubjects(d.draft).find(a=>getID(a)===p.id);
 const creature=piece?.uid&&C.mobs[piece.id];
 const typical=creature?0:piece?.uid?p.height*(piece.id==='resource-icon'?.5:.79):p.height;
 const upright=!piece?.uid;
 const [centre,pixels]=crop==='close'?(upright?[.813,1180]:[.61,768]):
  crop==='medium'?(upright?[.694,783]:[.56,615]):[.49,472];
 const at=p.at.map((v,i)=>v-origin[i]);at[1]+=typical*centre+(p.raise||0);
 // Orbit around the torso so a horizontal drag keeps it in the chosen third.
 const f=C.clamp(d.opt.f,600,1400),distance=Math.max(.85,typical*f/pixels);
 d.selected=-1;d.opt={at,angle:d.opt.angle,elevation:8,distance,side,shiftY:360,f,extend:d.opt.extend,bank:d.opt.bank||0};
 if(creature)C.frameCreature(d,p,piece,d.opt,crop);
 else if(piece&&!piece.uid&&(piece.elytra||piece.dying||piece.pose==='glide'||C.poseById[piece.pose]?.recumbent||
  p.raise||p.tilt||piece.rotation||piece.roll))framePosedPlayer(d,p,piece,d.opt,crop);
};
C.setupStaging=(d,restore,opts)=>{
 const {view,draw,controls,cam,refresh}=opts;
 const controller=new AbortController(),on=(target,event,fn)=>target.addEventListener(event,fn,{signal:controller.signal,capture:true});
 const actors=visible(d);
 d.stands=(restore?.stage||[]).filter(p=>actors.some(a=>getID(a)===p.id)).map(p=>structuredClone(p));
 for(const p of d.stands)if(restore?.cam){
  const a=actors.find(a=>getID(a)===p.id);
  C.restoreStagePose(a,p,restore.cam);
 }
 const stack=()=>C.restack(d.stands,C.stageSubjects(d.draft));
 stack();
 let id=d.intent?.focus||restore?.focusActor||A.actor()?.id||'',hover=null,last='',grab=null,prior=null,category='player',selectionRun=0;
 if(!actors.some(a=>getID(a)===id))id=getID(actors[0]||{})||'';
 const markers=$('stand-markers'),shelf=$('space-shelf'),track=$('space-track');
 const title=a=>C.sceneTitle(d,a);
 const isShown=k=>C.sceneVisible({objects:d.objects,working:true,solo:d.solo?.size?[...d.solo]:undefined},k);
 const stand=(value=id)=>d.stands.find(p=>p.id===value);
 const subject=()=>visible(d).find(a=>getID(a)===id);
 function locked(k){
  if(C.sceneLocked(d,k))return true;
  // Moving a supporting block must not drag a locked child with it.
  return d.stands.some(s=>{
   if(!s.on||!C.sceneLocked(d,s.id))return false;
   for(let t=s,i=0;t?.on&&i<d.stands.length;i++,t=stand(t.on))if(t.on===k)return true;
   return false;
  });
 }
 const blocked=()=>selection.some(locked);
 const explain=()=>status('所选对象或其上方的对象已锁定，可在场景对象中解锁。');
 const project=(pos,c)=>C.projectPoint(c,pos.map((x,i)=>x-d.data.origin[i]));
 const label=p=>p.at.map((n,i)=>'XYZ'[i]+' '+(+n.toFixed(2))).join('　');
 const status=t=>$('find-status').textContent=t;
 let copyPreset=null,selection=id?[id]:[],mode=id&&!stand()?'place':'select',snap=true;
 try{snap=localStorage.getItem('athumbnail.stage.grid')!=='free'}catch{}
 const tools=$('stage-tools'),grid=$('stage-snap');
 const addKeys=e=>e.ctrlKey||e.metaKey||e.shiftKey;
 const dim=()=>C.sceneDimension(d.data);
 // A different inspector pane hides the handles, but doesn't deselect
 // the pose tool. Only losing its target should end a pose on undo.
 const canPoseSubject=a=>a&&(a.uid?Object.hasOwn(C.mobs,a.id):!!stand());
 const posed=()=>d.pane==='stage'&&mode==='pose'&&stand()&&subject()&&!subject().uid;
 const pose=A.directPose.create({
  root:view.parentElement,view,actor:()=>posed()?subject():null,
  box:()=>d.hitBoxes?.find(v=>v.uid===id),start:()=>{d.nav.release();d.history.flush()},
  live:()=>opts.live(),done:()=>{controls();draw();d.history.flush()},
  exit:()=>setTool('select')
 });
 const creature=()=>d.pane==='stage'&&mode==='pose'&&stand()&&subject()?.uid&&Object.hasOwn(C.mobs,subject().id)?{a:subject(),p:stand()}:null;
 const handles=C.creatureHandles(d,{view,active:creature,locked:()=>locked(id),live:opts.live,
  done:()=>{controls();draw();d.history.flush()},exit:()=>setTool('select')});
 const hint=()=>mode==='build'?builder.hint():creature()?'拖动关节圆点或画面下方的按钮 · Shift 微调 · Esc 完成':teams.active()?teams.hint():mode==='pose'?'拖白点摆姿势 · 拖彩环旋转 · G 移动关节 · Esc 完成':
  mode==='place'?(C.isStageBlock(subject())?'点方块表面放置邻格 · Alt 忽略方块 · Esc 取消':'点击地面放置 · Shift 临时切换吸附 · Esc 取消'):
  selection.length>1?'已选 '+selection.length+' 项 · 拖动一起移动 · Ctrl+D 创建副本':
  '左键选择或框选 · Shift 加选 · 右键转动镜头';
 let previousToolbar='';
 function toolbar(){
  const active=d.pane==='stage';
  const actor=subject(),canPose=canPoseSubject(actor);
  if(!canPose&&mode==='pose')mode='select';
  const next=[active,mode,!!canPose,!!actor?.uid,snap,C.isStageBlock(actor)].join('|');
  if(next===previousToolbar)return;
  previousToolbar=next;
  for(const b of tools.querySelectorAll('button')){
   b.setAttribute('aria-pressed',String(active&&b.dataset.stageTool===mode));
   if(b.dataset.stageTool==='pose'){
    b.disabled=!canPose;b.title=canPose?(actor.uid?'编排生物动作 (P)':'预览中调整动作 (P)'):'先选中人物或生物';
   }
  }
  grid.hidden=!active||mode==='pose'||mode==='build';
  grid.setAttribute('aria-pressed',String(snap));
  grid.querySelector('span').textContent=snap?'整格':'自由';
  view.classList.toggle('placing',active&&(mode==='place'||mode==='build'));
  view.classList.toggle('selecting',active&&mode==='select');
  if(active)$('space-instruction').textContent=mode==='build'?'R 悬空 · 中键取样':mode==='pose'?'拖动关节':mode==='place'?(C.isStageBlock(actor)?'点方块面搭建':'点地面放置'):'Shift 多选';
 }
 function setTool(tool,direct=false){
  if(!canEdit()||grab||pose.busy()||handles.busy()||teams.busy()||builder.busy())return;
  if(tool==='build'){openBuild();return}
  if(tool==='team'){openTeams();return}
  if(tool==='place'&&blocked()){explain();return}
  closeTeams();
  if(tool==='pose'&&subject()?.uid&&Object.hasOwn(C.mobs,subject().id)){if(!direct||!stand()){A.run('pose-studio');return}}
  if(tool==='pose'&&(!subject()||subject().uid&&!direct||!stand())){status('先选择已放置的人物');return}
  if(tool==='select'&&mode==='place'&&!stand()&&d.newIDs.includes(id)){
   remove();return;
  }
  closeBuild();d.nav.release();mode=tool;hover=null;last='';d.pane='stage';
  if(tool!=='select')selection=id?[id]:[];
  controls();showTrack();status(hint());view.focus({preventScroll:true});
 }
 on(tools,'click',e=>{const k=e.target.closest('[data-stage-tool]')?.dataset.stageTool;if(k)setTool(k)});
 on(grid,'click',()=>{
  if(!canEdit())return;
  snap=!snap;hover=null;
  try{localStorage.setItem('athumbnail.stage.grid',snap?'center':'free')}catch{}
  toolbar();paint();status(snap?'整格吸附 · 按住 Shift 临时自由摆放':'自由摆放 · 按住 Shift 临时吸附格心');view.focus({preventScroll:true});
 });
 const placed=()=>selection.map(k=>stand(k)).filter(Boolean);
 const closeRow=(p,key,at)=>{
  const parent=stand(key);
  if(!parent)return false;
  const dx=at[0]-parent.at[0],dz=at[2]-parent.at[2];
  if(Math.max(Math.abs(dx),Math.abs(dz))>parent.height*.25+1e-5)return false;
  p.on=key;p.offset=[dx,dz];return true;
 };
 function shift(delta,base=d.stands,hit=null){
  for(const p of placed()){
   const start=base.find(v=>v.id===p.id);
   if(!start||start.dim!==dim())continue;
   if(start.on&&selection.includes(start.on))continue;
   const at=start.at.map((v,i)=>C.clamp(v+delta[i],-6e7,6e7));
   p.at=at;delete p.on;delete p.offset;
   if(hit&&p.id===id){if(hit.on){p.on=hit.on;p.offset=hit.offset}}
   else if(start.on&&Math.abs(delta[1])<1e-6)closeRow(p,start.on,at);
  }
  stack();
 }
 function adjust(delta){
  if(!stand())return;
  if(blocked()){explain();return}
  d.history.flush();shift(delta,structuredClone(d.stands));controls();draw();d.history.flush();status(label(stand()));
 }
 function copyPacket(silent=false){
  const packet=A.makePacket(d.draft,selection,d.stands,'3d');
  if(!packet.count){status('请先选择对象');return}
  if(!silent){A.clip=packet;status('已复制 '+packet.count+' 项 · Ctrl+V 粘贴')}
  return packet;
 }
 function paste(packet){
  if(!packet?.count){status('请先复制人物或道具');return}
  if(!d.frame||!canEdit())return;
  let group;
  try{group=A.materialize(d.draft,packet,true)}catch(e){status(e.message);return}
  const {actors,labels,stands,keys}=group;
  if(d.stands.length+keys.length>32){status('当前场景最多放置 32 个对象');return}
  const c=d.frame.cam,theta=c.yaw*Math.PI/180,dir=c.java?-1:1;
  const step=(1+packet.serial%9)*(snap?1:.45);
  const right=[Math.cos(theta)*dir,0,-Math.sin(theta)*dir];
  const dx=snap?Math.round(right[0]):right[0],dz=snap?Math.round(right[2]):right[2];
  const need=keys.filter(k=>!stands.some(s=>s.id===k&&s.dim===dim()));
  const ground=need.length&&(hover||C.sceneSupport(d.frame.pic,c,d.data,640,565,1.84,!snap)||stand()||d.stands.find(p=>p.dim===dim()));
  if(need.length&&!ground){
   if(keys.length===1){create(actors[0]||labels[0]);return}
   status('请先让镜头对准可落脚的地面');return;
  }
  const ready=stands.filter(s=>s.dim===dim());
  for(const p of ready){p.at[0]+=step*dx;p.at[2]+=step*dz}
  for(const [i,k] of need.entries()){
   const a=[...actors,...labels].find(v=>getID(v)===k),v=i-(need.length-1)/2;
   const at=ground.at.slice();at[0]+=dx*v;at[2]+=dz*v;
   ready.push({id:k,at,dim:dim(),height:a.uid?C.stageScale(a):1.84,heading:C.isStageBlock(a)?180:C.lookAtCamera(c,d.data.origin,{at}),tilt:a.uid?0:a.pitch-c.pitch,raise:a.uid?C.stageLift(a):0});
   if(!a.uid)ready.at(-1).poseAxes=C.stageAxes(c,ready.at(-1));
  }
  d.history.flush();d.draft.actors.push(...actors);d.draft.labels.push(...labels);d.newIDs.push(...keys);
  d.stands.push(...ready);stack();packet.serial++;mode='select';changeSelection(keys.at(-1),keys);
  draw();d.history.flush();status('已粘贴 '+keys.length+' 项 · 可整体拖动');
 }
 function keys(e){
  const key=e.key.toLowerCase(),cmd=e.ctrlKey||e.metaKey;
  if(builder.active())return builder.key(e);
  if(key==='b'&&!cmd&&!e.altKey){e.preventDefault();if(!e.repeat)openBuild();return true}
  if(teams.active())return teams.key(e);
  if(e.altKey||d.pane!=='stage')return false;
  const handled=()=>{e.preventDefault();return true};
  if(grab||pose.busy()||handles.busy()){
   if(key==='escape'){pose.cancel();handles.cancel();finishGrab(null,true)}
   return handled();
  }
  if(cmd&&['c','v','x','a','d'].includes(key)){
   e.preventDefault();d.nav.release();if(e.repeat)return true;
   if(key==='a'){
    const ids=d.stands.filter(p=>p.dim===dim()).map(p=>p.id);
    mode='select';changeSelection(ids.at(-1)||'',ids);
   }else if(key==='v')paste(A.clip);
   else if(key==='d')paste(copyPacket(true));
   else if(copyPacket()&&key==='x')remove();
   return true;
  }
  if(cmd)return false;
  if(mode==='pose'&&pose.key(e))return true;
  if(key==='x'&&!e.shiftKey&&selection.length<=1&&A.currentPlayer()){
   if(!e.repeat)A.run('swap-hands');
   return handled();
  }
  if(key==='escape'&&mode!=='select'){setTool('select');return handled()}
  if(key==='escape'&&selection.length>1){changeSelection('');return handled()}
  if(['v','g','p','n'].includes(key)){
   if(!e.repeat){
    if(key==='n')grid.click();
    else setTool(({v:'select',g:'place',p:'pose'})[key]);
   }
   return handled();
  }
  const arrows={arrowleft:[-1,0],arrowright:[1,0],arrowup:[0,1],arrowdown:[0,-1]};
  if(arrows[key]&&stand()){
   const [u,v]=arrows[key],theta=d.frame.cam.yaw*Math.PI/180,sign=d.frame.cam.java?-1:1;
   const step=e.shiftKey?.01:snap?1:.1;
   const x=sign*u*Math.cos(theta)+v*Math.sin(theta),z=-sign*u*Math.sin(theta)+v*Math.cos(theta);
   adjust([(snap?Math.round(x):x)*step,0,(snap?Math.round(z):z)*step]);return handled();
  }
  return false;
 }

 // The selection layer has its own surface. Replacing an SVG tree every
 // camera tick makes Chromium invalidate and rasterize the editor UI, and
 // can make the worker wait on the compositor even with an empty world.
 const ink=markers.getContext('2d');
 function marker(point,c,selected,hit=false){
  if(point.dim!==C.sceneDimension(d.data))return;
  if(hit&&C.isStageBlock(subject())){
   const corners=C.blockOutline(blockParameters(point.at)).map(v=>project(v,c));
   ink.beginPath();
   for(let i=0;i<8;i++)for(const bit of [1,2,4])if(!(i&bit)){
    const a=corners[i],b=corners[i|bit];
    if(a.forward>.025&&b.forward>.025){ink.moveTo(a.x,a.y);ink.lineTo(b.x,b.y)}
   }
   ink.strokeStyle='#13252b';ink.lineWidth=4.5;ink.stroke();
   ink.strokeStyle='#86ffdf';ink.lineWidth=2;ink.stroke();return;
  }
  const [x,y,z]=point.at;
  const positions=[[-.5,-.5],[.5,-.5],[.5,.5],[-.5,.5]].map(([u,v])=>project([x+u,y+.012,z+v],c));
  if(positions.some(p=>p.forward<.025))return;
  const tint=hit?'#88ffe5':selected?'#ffd486':'#e6f0ff';
  const q=project(point.at,c);
  ink.beginPath();for(const p of positions)ink.lineTo(p.x,p.y);ink.closePath();
  ink.fillStyle=tint;ink.globalAlpha=hit?.28:.1;ink.fill();ink.globalAlpha=1;
  ink.strokeStyle=tint;ink.lineWidth=2.6;ink.stroke();
  ink.beginPath();ink.arc(q.x,q.y,5,0,Math.PI*2);ink.fill();ink.strokeStyle='#101727';ink.lineWidth=2;ink.stroke();
  if(selected&&point.raise){
   const r=project([x,y+point.raise,z],c);
   if(r.forward>.025){
    ink.beginPath();ink.moveTo(q.x,q.y);ink.lineTo(r.x,r.y);ink.strokeStyle=tint;
    ink.setLineDash([5,5]);ink.stroke();ink.setLineDash([]);
   }
  }
 }
 function paint(){
  toolbar();pose.paint();handles.paint();
  builder.visibility();
  if(builder.active()){last='';builder.paint();return}
  if(teams.active()){last='';teams.paint();return}
  const active=d.pane==='stage'&&mode!=='pose';
  if(markers.hidden===active)markers.hidden=!active;
  if(!active){last='';hover=null;return}
  const c=d.frame?.cam||cam(),key=JSON.stringify([c,id,selection,mode,markers.width,d.stands.map(p=>[p.at,p.raise,isShown(p.id)]),hover?.at,d.hitBoxes?.map(b=>[b.uid,b.x,b.y,b.w,b.h,b.angle])]);
  if(last===key)return;last=key;
  ink.setTransform(markers.width/1280,0,0,markers.height/720,0,0);
  ink.clearRect(0,0,1280,720);
  for(const point of d.stands)if(isShown(point.id))marker(point,c,selection.includes(point.id));
  if(hover)marker(hover,c,false,true);
  for(const b of d.hitBoxes||[])if(selection.includes(b.uid)){
   ink.save();ink.translate(b.x,b.y);ink.rotate((b.angle||0)*Math.PI/180);
   ink.strokeStyle=b.uid===id?'#ffe2a2':'#75ebd7';ink.lineWidth=1.65;ink.globalAlpha=.9;
   ink.beginPath();ink.roundRect(-b.w/2-5,-b.h/2-5,b.w+10,b.h+10,4);ink.stroke();ink.restore();
  }
  const el=$('stand-point'),p=stand();
  if(el){
   const q=p?project(p.at,c):null;
   const away=q&&(p.dim!==C.sceneDimension(d.data)||q.forward<.1||q.x<0||q.x>1280||q.y<0||q.y>720);
   const text=hover?'落点　'+label(hover):p?(away?'脚底在画外 · ':'')+label(p):mode==='place'?'点击地面放置':'从左侧挑选素材，或在预览里框选';
   if(el.textContent!==text)el.textContent=text;
  }
 }
 // A suspended object may be visible while its ground marker is behind
 // the camera or off-screen. Use a plane through the picked point. Anchor
 // the ray at pointer-down, so grabbing a corner never centres the block.
 function airPlane(p,xy,c,screen=false){
  const centre=[...p.at];centre[1]+=(p.raise||0)+p.height*(p.cut==='lower'?.125:p.cut==='upper'?.375:p.cut==='full'?.25:.44);
  const depth=project(centre,c).forward;
  if(!(depth>.025&&Number.isFinite(depth)))return null;
  const point=C.unprojectPoint(c,...xy,depth);
  const rise=point[1]-c.pos[1];
  return {c,depth,point,rise,screen:screen||Math.abs(rise)<depth*.07};
 }
 function airMove(plane,xy,base,free){
  const {c,depth,point,rise,screen}=plane;
  const ray=C.unprojectPoint(c,...xy,1);
  // Very close to the horizon a horizontal plane would place the
  // selection kilometres away. Limit travel or use camera-plane dragging.
  const z=screen?depth:rise/(ray[1]-c.pos[1]);
  if(!Number.isFinite(z)||z<.03||z>depth*5)return null;
  const at=C.unprojectPoint(c,...xy,z).map((n,i)=>base.at[i]+n-point[i]);
  if(!screen)at[1]=base.at[1];
  if(!free)for(const i of [0,2])at[i]=Math.floor(at[i])+.5;
  return {at,dim:base.dim};
 }
 function showTrack(){
  d.outliner?.sync();
  const list=visible(d);
  track.innerHTML='<small>'+(selection.length>1?'已选 '+selection.length:'场景 '+d.stands.length)+'</small>'+list.map(a=>{
   const key=getID(a),ready=!!stand(key);
   return `<button data-entry="${esc(key)}" aria-pressed="${!teams.active()&&selection.includes(key)}" title="${esc(title(a))}${ready?'':' · 点地面放置'}" class="${ready?'':'pending'}">
    ${A.icon(a.uid?'box':'user')}<span class="cut">${esc(title(a))}</span>${ready?'':'<small>待放</small>'}</button>`;
  }).join('')+(!list.length?'<small>从左侧选择角色或道具</small>':'');
  for(const t of d.teams)track.insertAdjacentHTML('beforeend',`<button data-team-track="${esc(t.id)}" aria-pressed="${teams.active()&&t.id===teams.selected()}">${A.icon('users')}<span class="cut">${esc(t.name)}</span><small>${t.points.length} 人</small></button>`);
  if(teams.active())return;
  const note=$('space-current'),a=subject();
  note.innerHTML=selection.length>1?'已选 '+selection.length+' 项 · Ctrl+C 复制 · Ctrl+V 粘贴':a?`<b>${esc(title(a))}</b>　${stand()?'拖动可换位置，左键点其他角色可选中。':C.isStageBlock(a)?'点方块表面放置邻格，或点地面放置。':'点地面放置，未放置的新素材不会加入画布。'}`:'选择素材后点地面放置。2D 文字与特效将在切回画布后显示。';
 }
 const coords=e=>{
  const r=view.getBoundingClientRect();
  return [(e.clientX-r.left)*1280/r.width,(e.clientY-r.top)*720/r.height];
 };
 const blockParameters=(at=[0,0,0])=>{
  const p=stand()||(copyPreset?.id===id?copyPreset:null);
  return {at,id,dim:dim(),height:p?.height??2,heading:p?.heading??180,raise:p?.raise||0,cut:subject()?.blockCut||'full'};
 };
 const target=(e,xy=coords(e))=>{
  if(!d.frame)return null;
  const free=snap===e.shiftKey,block=C.isStageBlock(subject());
  const verify=hit=>hit&&(!block||!C.occupiedCell(blockParameters(hit.at),d.stands))?hit:null;
  if(!e.altKey){
   const blocks=d.hitBoxes?.filter(b=>!selection.includes(b.uid)&&C.isStageBlock(d.draft.labels.find(a=>a.uid===b.uid)))||[];
   const found=C.pickAt(blocks,...xy),p=found&&stand(found.uid);
   if(block){
    const next=blockParameters(),{cam,pic}=d.frame;
    if(p)return verify(C.blockNeighbour(cam,d.data.origin,...xy,p,next));
    const beside=C.worldNeighbour(pic,cam,d.data,...xy,next);
    if(beside)return verify(beside);
   }
   if(p){
    const hit=C.blockTop(p,d.draft.labels.find(a=>a.uid===p.id));
    if(free){
     const cam=d.frame.cam,at=C.unprojectPoint(cam,...xy,1),r=at.map((v,i)=>v-cam.pos[i]);
     const t=(hit.at[1]-d.data.origin[1]-cam.pos[1])/r[1];
     if(t>0&&Number.isFinite(t)){
      const max=p.height*.25;
      hit.offset=[0,2].map(i=>C.clamp(cam.pos[i]+t*r[i]+d.data.origin[i]-p.at[i],-max,max));
      hit.at[0]+=hit.offset[0];hit.at[2]+=hit.offset[1];
     }
    }
    return hit;
   }
  }
  const a=subject(),p=stand();
  let height=p?.height??(a?.uid?C.stageScale(a):1.84);
  if(C.isStageBlock(a))height*=a.blockCut==='lower'?.25:.5;
  return verify(C.sceneSupport(d.frame.pic,d.frame.cam,d.data,...xy,height,free));
 };
 function changeSelection(key,keys=key?[key]:[],tool=''){
  closeBuild();closeTeams();
  if(key!==id){A.cancelPlayer?.();expanded.clear();lookSections.clear();d.appearanceTab='skin';d.trimPart='all';d.particleFolds={};const panel=$('lens').closest('.space-inspector');if(panel)panel.scrollTop=0}
  d.nav?.release();id=key;selection=[...new Set(keys)];hover=null;d.pane='stage';
  mode=tool||(id&&!stand()?'place':'select');view.style.cursor='';
  controls();showTrack();status(hint());
  Array.from(track.querySelectorAll('[data-entry]')).find(b=>b.dataset.entry===id)?.scrollIntoView({block:'nearest',inline:'nearest'});
  view.focus({preventScroll:true});
 }
 const canEdit=()=>!d.loading&&A.space===d;
 function remove(){
  if(builder.active())return;
  if(teams.active())return teams.remove();
  if(!id||!canEdit()||grab||pose.busy()||handles.busy())return;
  if(blocked()){explain();return}
  d.history?.flush();
  const keys=new Set(selection),pending=new Set(d.newIDs.filter(k=>keys.has(k)));
  for(const child of d.stands)if(keys.has(child.on)){
   const base=stand(child.on);delete child.on;delete child.offset;
   if(base)child.at=base.at.slice();
  }
  for(const a of d.draft.labels){
   if(keys.has(a.gazeTarget))a.gazeTarget='';
   if(C.isParticle(a)){
    if(keys.has(a.particleFrom))a.particleFrom='';
    if(keys.has(a.particleTo))a.particleTo='';
   }
  }
  d.stands=d.stands.filter(p=>!keys.has(p.id));
  d.newIDs=d.newIDs.filter(k=>!pending.has(k));
  d.draft.actors=d.draft.actors.filter(a=>!pending.has(a.id));
  d.draft.labels=d.draft.labels.filter(a=>!pending.has(a.uid));
  changeSelection(d.stands.at(-1)?.id||'');
  draw();d.history?.flush();
  status(pending.size===keys.size?'已移除 '+keys.size+' 项 · Ctrl+Z 撤销':'已取消站位，原有图层保留在 2D 画布');
 }
 function create(a){
  if(d.newIDs.includes(id)&&!stand())remove();
  const list=a.uid?d.draft.labels:d.draft.actors,max=a.uid?120:32;
  if(list.length>=max||d.stands.length>=32){status('最多同时摆放 32 个对象。可移除对象再试。');return false}
  d.history?.flush();
  list.push(a);id=getID(a);d.newIDs.push(id);changeSelection(id);
  status((C.isStageBlock(a)?'点地面或方块表面放置「':'点地面放置「')+title(a)+'」');return true;
 }
 function add(skin='steve'){
  const n=d.draft.actors.length;
  const a=C.blankActor(n?'actor-'+C.uid():'hero',n?'人物 '+(n+1):'主角',skin);
  a.pose='calm';a.rim=10;return create(a);
 }
 function place(hit,dragging=false){
  if(!hit){status('这里没有足够的落脚空间，请点地面或台阶。');return false}
  if(!id&&!add())return false;
  if(blocked()){explain();return false}
  let p=stand();const a=subject();if(!a)return false;
  if(dragging&&p&&p.dim===hit.dim&&p.on===hit.on&&p.at.every((n,i)=>n===hit.at[i]))return true;
  if(!p){
   if(d.stands.length>=32){status('最多同时摆放 32 个对象');return false}
   p={id,...hit,height:a.uid?C.stageScale(a):1.84,heading:a.resource?.startsWith('block/')?180:C.lookAtCamera(d.frame.cam,d.data.origin,hit),raise:a.uid?C.stageLift(a):0};
   if(!a.uid&&!d.newIDs.includes(id)){
    p.tilt=a.pitch-d.frame.cam.pitch;p.heading=C.stageHeading(d.frame.cam,a.yaw);
    if(p.tilt||a.roll||a.rotation)p.poseAxes=C.stageAxes(d.frame.cam,p);
   }
   if(copyPreset?.id===id){const {heading,height,raise,tilt,poseAxes,legacyLift}=copyPreset;Object.assign(p,{heading,height,raise,tilt,poseAxes,legacyLift});copyPreset=null}
   d.stands.push(p);
  }else{p.at=hit.at;p.dim=hit.dim;p.on=hit.on;p.offset=hit.offset}
  if(!dragging&&C.isStageBlock(a)){
   // A block added under an already posed player also becomes the
   // support, avoiding a new solid cutting straight through both legs.
   const subjects=visible(d);
   for(const other of d.stands){
    if(other===p||other.on||other.dim!==p.dim||other.raise||!other.at.every((x,i)=>Math.abs(x-p.at[i])<.001))continue;
    const obj=subjects.find(a=>getID(a)===other.id);
    if(obj&&(!obj.uid||Object.hasOwn(C.mobs,obj.id)))other.on=p.id;
   }
  }
  stack();
  hover=null;if(d.stands.length===1&&!d.syncChanged)$('match-light').checked=true;
  if(!dragging){controls();showTrack();draw();status('已放置「'+title(a)+'」 · 拖动换位，右键转动镜头')}
  else{d.history.schedule();opts.live()}
  return true;
 }
 let crop='full',third=0;
 function frame(side,shot){
  const p=stand();if(!p||p.dim!==C.sceneDimension(d.data))return;
  if(!prior)prior=structuredClone(d.opt);
  if(shot)crop=shot;
  if(side!=null)third=side;
  const {x,width}=C.platformBounds(d.draft);
  C.frameStanding(d,p,x+width/2-640+third*width/6,crop);refresh();
 }
 function seed(){
  if(d.stands.length||!d.frame)return;
  const hit=C.sceneSupport(d.frame.pic,d.frame.cam,d.data,623,573);
  if(hit&&add()&&place(hit)){
   stand().heading=C.turn(stand().heading+19);mode='select';frame(0);prior=null;controls();
  }else refresh();
 }
 const groups={
  player:['玩家','user'],mob:['生物','users'],team:['人群','users'],block:['方块','box'],item:['道具','sticker'],particle:['粒子','sun']
 };
 const teams=C.setupTeamStudio(d,{...opts,shelf,track,markers,on,coords,status,dim,showTrack,category:()=>category,selectActor:changeSelection,leave:()=>setTool('select')});
 const builder=C.setupBlockBuilder(d,{view,on,coords,markers,shelf,track,status,isShown,active:()=>mode==='build'&&d.pane==='stage',leave:()=>setTool('select')});
 function closeBuild(){
  if(mode!=='build')return;
  mode='select';builder.exit();last='';browse();
 }
 function openBuild(anchor){
  if(!canEdit()||grab||pose.busy()||handles.busy()||teams.busy()||builder.busy())return;
  if(mode==='place'&&d.newIDs.includes(id)&&!stand())remove();
  selectionRun++;closeTeams();d.nav.release();d.history.flush();
  d.pane='stage';category='block';mode='build';hover=null;last='';
  $('space-search').value='';builder.enter(anchor);
  browse();controls();showTrack();status(hint());view.focus({preventScroll:true});
 }
 on($('build-enter'),'click',()=>openBuild());
 on($('build-prop'),'click',()=>{setTool('select');status('独立方块可以旋转、缩放和移动 · 左侧选择方块')});
 function closeTeams(){
  if(category!=='team')return;
  category='player';teams.resetMode();last='';browse();
 }
 function openTeams(key){
  if(!canEdit()||grab||pose.busy()||handles.busy()||teams.busy())return;
  closeBuild();
  if(mode==='place'&&d.newIDs.includes(id)&&!stand())remove();
  d.nav.release();d.history.flush();d.pane='stage';category='team';mode='select';hover=null;last='';
  $('space-search').value='';
  if(key||!teams.selected())teams.selectId(key);
  browse();controls();showTrack();status(teams.hint());view.focus({preventScroll:true});
 }
 let mobGroup='',particleGroup='',blockGroup='',itemGroup='',limits={},priorQuery='';
 function browse(){
  $('build-switch').hidden=category!=='block';
  $('build-enter').setAttribute('aria-pressed',String(mode==='build'));
  $('build-prop').setAttribute('aria-pressed',String(mode!=='build'));
  const building=mode==='build';
  $('space-search').placeholder=building?'搜索搭建材质、拼音或 ID':'跨分类搜名称、拼音或 ID';
  $('space-categories').innerHTML=`<div class="bar">${Object.entries(groups).map(([key,[name]])=>`<button data-shelf="${key}" aria-pressed="${category===key}">${name}</button>`).join('')}</div>`;
  if(category==='team'){teams.palette();return}
  const q=$('space-search').value.trim(),stamp=category+'|'+q;
  if(stamp!==priorQuery){limits={};priorQuery=stamp}
  const data={},catalog=C.searchLibrary();
  const facet={item:itemGroup,block:blockGroup};
  const resources=(key,ids)=>{
   const filter=q?'':facet[key];
   const rows=ids.map(C.searchResource).filter(d=>!filter||C.assetFacet(d)===filter);
   return C.findElements(rows,q).map(d=>[d.id,d.name,key==='block'?(building?'build-block':'platform-block'):'item',key==='block'?d.id.slice(6):null]);
  };
  if(q&&!building||category==='player')data.player=C.findNamed(C.skinStyles,q).map(s=>[s.id,s.name,'pick-skin']);
  if(q&&!building||category==='mob')data.mob=C.mobFilter(q?'':mobGroup,q).filter(C.mobAvailable).map(k=>[k,C.mobs[k][0],'label']);
  if(q&&!building||category==='particle')data.particle=C.particleRows(q?'':particleGroup,q).map(el=>[el.id,el.name,'label']);
  if(q||category==='block')data.block=resources('block',building?builder.materials:C.spatialChoices());
  if(q&&!building||category==='item'){
   data.item=resources('item',C.paletteItems.filter(k=>k.startsWith('item/')));
   const crystal=catalog.byId.get('floating-crystal');
   if(!itemGroup||q)if(crystal&&C.findElements([crystal],q).length)data.item.unshift([crystal.id,crystal.name,'label']);
  }
  const section=(key,rows)=>{
   const n=limits[key]||({particle:160,mob:120}[key]||72);
   const quick=key==='player'?'<button type="button" class="flat" data-edit-player>换当前皮肤</button>':'';
   return A.section((key==='player'?'添加玩家':groups[key][0])+' · '+rows.length,quick)+`<div class="shelf-grid">${rows.slice(0,n).map(([val,name,type,pic])=>
    `<button class="tile" data-kind="${key}" data-add="${esc(val)}" title="${building?'用来搭建':'放入场景'} · ${esc(name)}">${A.thumb(type,pic||val,116,116)}<span class="cut">${esc(name)}</span></button>`).join('')}</div>`+
    (rows.length>n?`<button class="wide shelf-next" type="button" data-shelf-more="${key}">显示更多${groups[key][0]} · 还有 ${rows.length-n} 项</button>`:'');
  };
  const sections=Object.entries(data).filter(([,a])=>a.length);
  if(q){
   const score=([key,rows])=>{
    const [id,name]=rows[0],t=C.searchKey(q);
    return (t===C.searchKey(name)||t===C.searchKey(id.replace(/^(mob-|particle-|block\/|item\/)/,''))?100:0)+(key===category?1:0);
   };
   sections.sort((a,b)=>score(b)-score(a));
  }
  const html=sections.map(([k,rows])=>section(k,rows)).join('');
  const asset=category==='item'||category==='block',title=groups[category][0];
  let picker='';
  if(q)picker=`<button type="button" data-shelf-clear class="wide shelf-clear">${building?'搭建材质':'跨分类搜索'} · 清除${A.icon('close')}</button>`;
  else if(category==='particle')picker=A.particleFilter(particleGroup);
  else if(asset||category==='mob'){
   const opts=asset?Object.fromEntries(C.facetOptions(category==='item'?'物品图标':'方块贴图').map(k=>[k,k||'全部'+title])):{'':'全部生物',...C.mobGroups};
   picker=`<label class="mob-cat">分类<select aria-label="${title}分类" id="space-${category}-group">${A.option(opts,asset?facet[category]:mobGroup)}</select></label>`;
  }
  shelf.innerHTML=picker+(html||A.blank('换个名称、拼音或英文 ID 试试'));
  const select=shelf.querySelector('.mob-cat select');
  if(select)select.onchange=()=>{
   if(category==='particle')particleGroup=select.value;
   if(category==='mob')mobGroup=select.value;
   if(category==='item')itemGroup=select.value;
   if(category==='block')blockGroup=select.value;
   limits={};browse();
  };
  shelf.scrollTop=0;A.previews(shelf);if(building)builder.mark();
 }
 on($('space-categories'),'click',e=>{
  const key=e.target.closest('[data-shelf]')?.dataset.shelf;if(!key)return;
  if(key==='team'){openTeams();return}
  if(key==='block'){openBuild();return}
  const reset=category==='team'||mode==='build';closeTeams();closeBuild();category=key;$('space-search').value='';browse();
  if(reset){controls();showTrack();status(hint())}
 });
 on($('space-search'),'input',browse);
 on(shelf,'click',e=>{
  if(e.target.closest('[data-edit-player]')){
   if(!canEdit())return;
   if(!subject()||subject().uid||selection.length!==1||teams.active()){status('先选中一位玩家，再换皮肤。');return}
   if(d.pane!=='stage')changeSelection(id);
   openWardrobe('skin');return;
  }
  if(e.target.closest('[data-shelf-clear]')){$('space-search').value='';browse();$('space-search').focus();return}
  const more=e.target.closest('[data-shelf-more]')?.dataset.shelfMore;
  if(more){
   const last=shelf.scrollTop;limits[more]=(limits[more]||72)+72;browse();shelf.scrollTop=last;return;
  }
  const tile=e.target.closest('[data-add]');if(!tile||!canEdit())return;
  const {kind,add:key}=tile.dataset,run=++selectionRun;
  if(kind==='block'&&mode==='build'){if(!builder.active())openBuild();builder.choose(key.slice(6));return}
  if(kind==='player'){add(key);return}
  if(kind==='mob'||kind==='particle'||key==='floating-crystal'){create(C.labelLayer(key));return}
  C.prepareItems([key]).then(()=>{
   if(canEdit()&&run===selectionRun)create(C.labelLayer('resource-icon',{resource:key,solid:true}));
  }).catch(A.warn);
 });
 on(track,'click',e=>{
  const team=e.target.closest('[data-team-track]')?.dataset.teamTrack;
  if(team){openTeams(team);return}
  const key=e.target.closest('[data-entry]')?.dataset.entry;
  if(!key||!canEdit())return;
  if(addKeys(e)&&stand(key)){toggle(key);return}
  changeSelection(key);
 });
 function toggle(key){
  const ids=selection.filter(k=>stand(k));
  if(ids.includes(key))ids.splice(ids.indexOf(key),1);else ids.push(key);
  mode='select';changeSelection(ids.at(-1)||'',ids);
 }
 on(view,'pointermove',e=>{
  if(d.pane!=='stage'||d.loading||mode==='build'||pose.move(e))return;
  if(grab&&e.pointerId===grab.pointer){
   if(!grab.moving&&Math.hypot(e.clientX-grab.x,e.clientY-grab.y)<4)return;
   grab.moving=true;
   if(grab.marquee){grab.marquee.draw(...coords(e));return}
   const pos=coords(e),base=grab.stands.find(p=>p.id===id);
   if(!base)return;
   let hit=grab.air?airMove(grab.air,pos,base,snap===e.shiftKey):target(e,[pos[0]+grab.dx,pos[1]+grab.dy]);
   if(!hit&&!grab.air&&(pos[0]+grab.dx<0||pos[0]+grab.dx>=1280||pos[1]+grab.dy<0||pos[1]+grab.dy>=720)){
    // The support point just left the viewport. Continue from the last
    // valid contact without projecting through missing terrain pixels.
    const prior=grab.last||grab.start;
    grab.air=airPlane(stand(),prior,d.frame.cam);
    if(grab.air)grab.origin=structuredClone(stand());
   }
   if(grab.air&&grab.origin)hit=airMove(grab.air,pos,grab.origin,snap===e.shiftKey);
   if(hit){
    grab.last=pos;
    shift(hit.at.map((v,i)=>v-base.at[i]),grab.stands,hit);
    hover=null;opts.live();
   }
   return;
  }
  if(e.buttons)return;
  hover=mode==='place'?target(e):null;
  if(mode==='select')view.style.cursor=C.pickAt(d.hitBoxes||[],...coords(e))?'grab':'default';
  else if(mode!=='pose')view.style.cursor='';
  paint();
 });
 on(view,'pointerleave',()=>{hover=null;paint()});
 on(view,'pointerdown',e=>{
  if(d.picking&&d.pane==='camera'&&e.button===0&&e.isPrimary&&!d.loading){
   e.preventDefault();e.stopImmediatePropagation();view.focus({preventScroll:true});d.history?.flush();
   if(!C.pickFocus(d,...coords(e))){status('这里是天空，请点选角色或方块');return}
   controls();draw();d.history?.flush();A.revealFocus();
   status(d.focus.mode==='subject'?'已跟随目标 · 移动镜头会自动对焦':'已锁定这个位置 · 移动镜头会自动对焦');return;
  }
  if(d.pane!=='stage'||mode==='build'||e.button!==0||!e.isPrimary||d.loading||grab)return;
  e.preventDefault();e.stopImmediatePropagation();view.focus({preventScroll:true});
  d.nav.release();d.history?.flush();
  const xy=coords(e),found=C.pickAt(d.hitBoxes||[],...xy);
  if(mode==='pose'){
   if(pose.down(e))return;
   if(found&&d.draft.actors.some(a=>a.id===found.uid))changeSelection(found.uid,[found.uid],'pose');
   return;
  }
  if(mode==='place'){
   const hit=target(e);
   if(!hit){status(C.isStageBlock(subject())?'这里已被占用或没有着点，请点另一个方块面':'这里没有合适的落点，请点击地面或台阶');return}
   if(place(hit)){mode='select';selection=[id];showTrack();controls();d.history.flush()}
   return;
  }
  if(!found){const t=d.teamHits?.at(...xy);if(t){openTeams(t.id);return}}
  if(found&&addKeys(e)){toggle(found.uid);return}
  if(found){
   const ids=selection.includes(found.uid)?selection:[found.uid];
   changeSelection(found.uid,ids);
   if(blocked()){explain();return}
   const anchor=stand(),p=project(anchor.at,d.frame.cam);
   const floating=!!anchor.raise||p.forward<.025||p.x<0||p.x>=1280||p.y<0||p.y>=720;
   const air=floating||e.altKey?airPlane(anchor,xy,d.frame.cam,e.altKey):null;
   grab={dx:p.x-xy[0],dy:p.y-xy[1],stands:structuredClone(d.stands),air,start:xy};
   view.style.cursor='grabbing';status(air?(air.screen?'沿画面移动 · Esc 取消':'保持高度移动 · Alt 拖动可上下调整'):'已选中 '+(selection.length>1?selection.length+' 项':'「'+title(subject())+'」')+' · 拖动换位');
  }else grab={marquee:A.marquee(view.parentElement,xy),original:addKeys(e)?[...selection]:[]};
  Object.assign(grab,{pointer:e.pointerId,x:e.clientX,y:e.clientY});
  view.setPointerCapture(e.pointerId);
 });
 function finishGrab(e,cancel=false){
  if(e&&pose.end(e))return;
  if(!grab||e&&grab.pointer!==e.pointerId)return;
  const start=grab;grab=null;
  if(view.hasPointerCapture(start.pointer))view.releasePointerCapture(start.pointer);
  view.style.cursor='';
  if(start.marquee){
   const hits=start.marquee.finish(d.hitBoxes||[],cancel);
   if(!cancel){
    const ids=[...new Set([...start.original,...hits])];
    changeSelection(ids.at(-1)||'',ids);
    status(ids.length?'已选中 '+ids.length+' 项':hint());
   }
   return;
  }
  if(start.moving){
   if(cancel)d.stands=start.stands;
   controls();draw();d.history.flush();status(cancel?'已取消移动':'已移动 · '+label(stand()));
  }
 }
 for(const key of ['pointerup','pointercancel','lostpointercapture'])on(view,key,e=>finishGrab(e,key==='pointercancel'));
 on(view,'dblclick',e=>{
  if(d.pane!=='stage'||d.loading||mode!=='select')return;
  const hit=C.pickAt(d.hitBoxes||[],...coords(e));
  if(hit?.kind==='actor'||d.draft.labels.some(v=>hit&&v.uid===hit.uid&&Object.hasOwn(C.mobs,v.id))){changeSelection(hit.uid);setTool('pose')}
 });
 on($('lens'),'change',e=>{
  if(e.target.dataset.coord===undefined||!stand()||!canEdit())return;
  const index=Number(e.target.dataset.coord),v=e.target.valueAsNumber;
  if(!Number.isFinite(v)||Math.abs(v)>59999999){e.target.value=+stand().at[index].toFixed(3);return}
  const delta=[0,0,0];delta[index]=v-stand().at[index];
  adjust(delta);
 });
 const click=(id,fn)=>{const el=$(id);if(el)el.onclick=()=>{if(d.loading)return;d.history?.flush();fn();controls();draw();view.focus({preventScroll:true})}};
 const asOptions=list=>Object.fromEntries(list.map(a=>[a.id,a.name]));
 const skins=()=>asOptions(C.skinStyles);
 function outfit(a){
  if(!a||a.uid)return '';
  const hands=['right','left'].map(side=>{
   const key=a[side],h=a.hands[side],name=side==='right'?'右手':'左手';
   const title=key==='none'?'空手':key==='item/mace'&&h.amethyst3d?'紫晶重锤':h.cuboids?'立体模型':key.startsWith('file-')?'本地物品':C.propNames[key]||C.resourceName(key);
   return `<button data-action="hand" data-val="${side}" title="更换${name}物品 · ${esc(title)}"><small>${name}</small><span class="cut">${esc(title)}</span>${A.icon('next')}</button>`;
  }).join(A.swapButton(a,true));
  return '<div class="stage-hands">'+hands+'</div>';
 }
 const expanded=new Set();
 function group(key,name,content){
  return `<details class="stage-group" data-section="${key}" ${expanded.has(key)?'open':''}><summary>${name}</summary>${content}</details>`;
 }
 function objectBar(a,p,options){
  // The outliner already selects placed subjects. Keep the picker available
  // for waiting subjects, other dimensions and a collapsed outliner.
  const ready=p&&options.every(x=>stand(getID(x))?.dim===C.sceneDimension(d.data));
  const button=(key,glyph,name)=>`<button type="button" id="stand-${key}" title="${name}" aria-label="${name}">${A.icon(glyph)}</button>`;
  const names=options.map(x=>`<option value="${esc(getID(x))}" ${id===getID(x)?'selected':''}>${esc(title(x))}${stand(getID(x))?'':' · 待放置'}</option>`);
  const detach=d.newIDs.includes(id);
  const key=a?C.sceneTitle(d,a):'';
  return `<div class="stand-object${ready?' all-placed':''}">
   ${ready?`<strong class="cut" title="${esc(key)}">${esc(key)}</strong>`:''}
   <select id="stand-person" aria-label="布景对象" title="切换布景对象">${id?'':'<option value="">选择对象</option>'}${names.join('')}</select>
   ${a?.uid?'':button('new','plus','新增玩家')}
   ${a?button('copy','copy','复制放置'):''}
   ${a&&(p||detach)?button('detach',detach?'trash':'undo',detach?'从场景移除':'移回 2D 画布'):''}
  </div>`;
 }
 function framing(){
  return group('framing','快速构图',
   '<div class="stage-compose"><button id="stand-third" title="主体居左，右侧留白">靠左</button><button id="stand-frame" title="将主体居中">居中</button><button id="stand-right" title="主体居右，左侧留白">靠右</button></div>'+
   '<div class="line stage-shots"><button id="stand-full">全身</button><button id="stand-medium">半身</button><button id="stand-close">特写</button></div>'+
   (prior?'<button id="stand-back" class="wide" title="返回选构图前的机位">还原机位</button>':''));
 }
 // Do not build the skin gallery while navigating a scene with a closed
 // inspector. Only the pane that is open owns live input and previews.
 const lookSections=new Set();
 function wardrobe(a){
  const title=a.player||C.skinStyles.find(k=>k.id===a.skin)?.name||'本机皮肤';
  return group('appearance','皮肤、装备与纹饰 <small class="cut">'+esc(title)+'</small>',
   '<div data-stage-appearance></div>');
 }
 function fillWardrobe(){
  const a=subject(),root=$('lens').querySelector('[data-stage-appearance]');
  if(!root||!a||a.uid||!root.closest('details').open)return;
  const tab=d.appearanceTab||'skin';
  root.innerHTML='<div class="bar look-tabs" role="group" aria-label="角色外观">'+
   [['skin','皮肤'],['gear','装备'],['trim','纹饰']].map(([key,name])=>
    '<button type="button" data-look-tab="'+key+'" aria-pressed="'+(key===tab)+'">'+name+'</button>').join('')+'</div>'+
   (tab==='skin'?choice('快速切换','skin',{[a.skin]:a.player||'本机皮肤',...skins()},a.skin):'')+
   A.playerPanel(a,tab,d);
  for(const item of root.querySelectorAll('details[data-id]')){
   item.open=lookSections.has(item.dataset.id);
   item.ontoggle=()=>{if(item.isConnected)lookSections[item.open?'add':'delete'](item.dataset.id)};
  }
  A.previews(root);
 }
 function openWardrobe(tab='skin'){
  const node=$('lens').querySelector('[data-section="appearance"]');
  if(!node||!canEdit()||!['skin','gear','trim'].includes(tab))return;
  d.appearanceTab=tab;expanded.add('appearance');node.open=true;fillWardrobe();
  node.querySelector('[data-look-tab="'+tab+'"]')?.focus({preventScroll:true});
  node.scrollIntoView({block:'start'});
 }
 on($('lens'),'click',e=>{
  const tab=e.target.closest('[data-look-tab]')?.dataset.lookTab;
  if(tab)openWardrobe(tab);
 });
 // A gesture is one undo step. Rebuild fields on commit, so pointer
 // capture and typing survive the intermediate previews.
 let editingLook=null;
 function wearInput(e){
  const el=e.target,path=el.dataset.wear,a=subject();
  if(!canEdit()||!a||a.uid||!path||!path.startsWith('a.')||!el.isConnected)return;
  const done=e.type==='change',parts=path.split('.').slice(1),key=parts.pop();
  const dest=parts.reduce((v,k)=>Object.hasOwn(v,k)?v[k]:null,a);
  // A new player and older projects omit these optional properties.
  const optional=dest===a&&['armorOnly','shield','headOverlay'].includes(key)||
   (dest===a.hands.right||dest===a.hands.left)&&['amethyst3d','crystal3d','crystalPhase'].includes(key);
  if(!dest||!Object.hasOwn(dest,key)&&!optional)return;
  let value=el.type==='checkbox'?el.checked:el.value;
  if(el.type==='number'||el.type==='range'){
   if(value===''||!Number.isFinite(+value)){if(done){el.value=dest[key];editingLook=null}return}
   const step=+el.step||1;
   value=+C.clamp(Math.round(+value/step)*step,+el.min,+el.max).toFixed(3);
   A.synchronise(el,value);
  }else if(el.type==='text')value=value.replace(/[<>]/g,'').slice(0,el.maxLength);
  if(editingLook!==el){d.history.flush();editingLook=el}
  if(key==='trim'||key==='trimColor')C.setTrim(a,parts[1]||'all',key,value);
  else dest[key]=value;
  if(parts[0]==='hands'){
   if(key==='auto'&&value)C.fitHand(a,parts[1]);
   if(['pitch','yaw','roll','scale','x','y','z'].includes(key))dest.auto=false;
  }
  if(done){
   editingLook=null;
   const keep=A.keepDesk($('lens').closest('.space-inspector'));
   controls();showTrack();d.history.flush();keep();
  }
  draw();
 }
 on($('lens'),'input',wearInput);
 on($('lens'),'change',e=>{
  if(e.target.dataset.list==='stage-trim-part'){
   d.trimPart=e.target.value;fillWardrobe();return;
  }
  wearInput(e);
 });
 function grip(a){
  if(!a||a.uid)return '';
  return ['right','left'].map(side=>{
   if(!a[side]||a[side]==='none')return '';
   const key='hand-'+side;
   return group(key,side==='right'?'微调右手':'微调左手',
    '<div data-hand-settings="'+side+'">'+(expanded.has(key)?A.handControls(a,side,d):'')+'</div>');
  }).join('');
 }
 function styling(a,maker){
  if(!a)return '';
  if(C.isParticle(a))return A.particlePanel(a,d);
  if(C.isStageBlock(a)){
   return choice('方块形状','blockCut',C.blockCuts,a.blockCut||'full')+A.note('点地面或方块表面放置相邻方块。用「复制放置」继续搭建。站在方块上的角色会一起移动。');
  }
  if(Object.hasOwn(C.mobs,a.id)){
   const looks=C.mobLooks(a.id),p=stand(),head=C.mobHasHead(a.id,a.mobPose);
   const slider=(key,name,min,max)=>maker(name,'stand-mob-'+key,min,max,a[key]??C.flightDefaults[a.id]?.[key]??C.mobDefaults[key]);
   const dials=opts=>Object.entries(opts).map(([k,[title,lo,hi]])=>slider(k,title,lo,hi)).join('');
   const target=choice('看向','gazeTarget',C.gazeChoices(d,a),a.gazeTarget||'');
   return '<div class="line stage-actions">'+(p?'<button type="button" id="mob-direct">'+A.icon('move')+(mode==='pose'?'完成摆姿':'画面摆姿')+'</button>':'')+
    '<button type="button" class="rig-open" data-action="pose-studio" id="stand-pose">'+A.icon('bone')+' 骨骼编排</button></div>'+
    (a.id==='mob-warden'&&p?A.btn('attached-particle','添加音波攻击','sun','sonic_boom','wide'):'')+
    (Object.keys(looks).length>1?choice('外观','mobLook',looks,a.mobLook):'')+
    choice('动作','mobPose',C.mobMoves(a.id),a.mobPose)+
    ((C.phaseControls(a.mobPose)||a.id==='mob-ender-dragon')?slider('phase','动作进度 (%)',0,100):'')+
    (head?group('mob-head','头部与视线',(p?target:'')+(p&&a.gazeTarget?A.note('跟随目标。改回手动可以单独转头。'):
     slider('headTurn','转头 (°)',-95,95)+slider('headNod','抬头与低头 (°)',-65,65))):'')+
    (a.id==='mob-ender-dragon'?group('mob-pose','双翼、颈部和尾巴',dials(C.dragonDials)):'')+
    group('mob-light','状态与受光',choice('状态','mobState',C.mobStates(a.id),a.mobState)+
     (a.mobState!=='idle'?slider('mobTint','变色强度 (%)',0,100):'')+
     slider('exposure','亮度 (%)',20,200)+slider('mobLight','受光 (%)',0,160)+slider('mobGlow','自发光 (%)',0,200)+
     (Object.hasOwn(C.eyeLayers,a.id)?slider('eyeLight','眼睛发光 (%)',0,180):'')+
     choice('参与投影','mobCast',{yes:'开启',no:'关闭'},a.mobCast===false?'no':'yes'));
  }
  return '';
 }
 function change(e){
  const k=e.target.dataset.setting,v=e.target.value,a=subject();if(!k||!a||!canEdit())return;
  d.history.flush();
  if(C.isParticle(a)&&k.startsWith('particle'))C.particleEdit(a,k,k==='particleTile'?+v:v);
  else if(k==='pose')C.changePose(a,v);
  else if(k==='skin')return A.run('pick-skin',v);
  else if(['hurt','hurtArmor','mobCast','dying','deathRed','deathArmor'].includes(k))a[k]=v==='yes';
  else a[k]=v;
  const keep=A.keepDesk($('lens').closest('.space-inspector'));
  stack();controls();draw();keep();
 }
 on($('lens'),'change',change);
 browse();showTrack();
 return {
  paint,seed,remove,key:keys,hint,ids:()=>selection.slice(),mode:()=>mode,
  busy:()=>!!grab||pose.busy()||handles.busy()||teams.busy()||builder.busy(),close(){A.cancelPlayer?.();builder.close();teams.close();pose.destroy();handles.destroy();controller.abort()},id:()=>id,
  openBuild,buildWheel:builder.wheel,
  team:()=>teams.active()?teams.selected():null,openTeams,openWardrobe,
  choose:changeSelection,poseCreature:()=>setTool('pose',true),refreshTree:showTrack,frame:()=>frame(0,'full'),
  followHand(){
   // keepDesk captures open sections synchronously before rebuilding the
   // inspector. Follow the held item there as well as in the stored folds.
   const left=$('lens').querySelector('[data-section="hand-left"]');
   const right=$('lens').querySelector('[data-section="hand-right"]');
   if(!!left?.open===!!right?.open)return;
   const next=left?.open?'hand-right':'hand-left';
   expanded.delete(left?.open?'hand-left':'hand-right');
   expanded.add(next);
   for(const el of [left,right])if(el)el.open=el.dataset.section===next;
  },
  addCharacter(a){if(!canEdit()||teams.active())return false;return create(a)},
  stopTransform(){if(mode==='place'&&stand())mode='select';last=''},
  addLayer:layer=>create(layer),addPlayer:add,
  attachParticle(layer){
   const p=stand();
   if(!p||!canEdit()||!create(layer))return;
   if(place({dim:p.dim,at:p.at.slice()})){
    selection=[id];mode='select';controls();showTrack();d.history.flush();
    status('已跟随角色 · 在「发射位置与目标」里可更改绑定');
   }
  },
  sample:on=>on?opts.live():draw(),
  update(){
   const keep=A.keepDesk($('lens').closest('.space-inspector'));
   controls();draw();showTrack();d.history.schedule();keep();
   if(!$('lens').contains(document.activeElement))view.focus({preventScroll:true});
  },
  select(v,keys,team,hadTeams){
   if(category==='team'){
    const exists=d.teams.some(t=>t.id===teams.selected());
    if(!exists||team&&!hadTeams.has(team))teams.resume(team);
   }
   const ids=new Set(visible(d).map(getID)),stay=ids.has(id);
   selection=(stay?selection:keys||[]).filter(k=>ids.has(k));
   if(!stay)id=ids.has(v)?v:selection[0]||'';
   if(id&&!selection.includes(id))selection.push(id);
   if(mode!=='build'&&(!stay||mode==='pose'&&(!stand()||!canPoseSubject(subject()))||mode==='place'&&stand()&&!copyPreset))mode=id&&!stand()?'place':'select';
   hover=null;last='';showTrack()
  },
  show(maker){
   if(builder.active()){builder.show();return}
   if(teams.active()){teams.show();return}
   const options=visible(d),p=stand(),a=subject(),mob=a?.uid;
   const particle=C.isParticle(a),character=a&&(!mob||Object.hasOwn(C.mobs,a.id));
   const facing=character?'<div class="line"><button id="stand-face">面向镜头</button><button id="stand-flip">转身 180°</button></div>':'';
   if(selection.length>1){
    $('lens').innerHTML='<section class="stand-pane"><div class="stand-title"><b>已选择 '+selection.length+' 个对象</b></div>'+
     A.line('<button id="stand-copy">复制</button>','<button id="stand-duplicate">创建副本</button>')+
     '<button id="stand-detach" class="wide">批量移出场景</button>'+
     A.note('拖动任意选中项一起移动。方向键微调，Shift 点击增减选择。')+
     selection.map(k=>'<button class="multi-select wide" data-one="'+esc(k)+'">'+A.icon(k===id?'check':'box')+esc(title(options.find(v=>getID(v)===k)))+'</button>').join('')+'</section>';
    click('stand-copy',()=>copyPacket());click('stand-duplicate',()=>paste(copyPacket(true)));click('stand-detach',remove);
    for(const b of $('lens').querySelectorAll('[data-one]'))b.onclick=e=>addKeys(e)?toggle(b.dataset.one):changeSelection(b.dataset.one);
    last='';paint();return;
   }
   $('lens').innerHTML=`<section class="stand-pane">
    ${objectBar(a,p,options)}
    <div id="stand-point"></div>
    ${outfit(a)}
    ${a&&!mob?'<div class="line stage-actions">'+choice('动作','pose',asOptions(C.poses),a.pose)+
     '<button type="button" data-action="pose-studio" id="stand-pose">'+A.icon('move')+' 动作编排</button></div>':''}
    ${particle?styling(a,maker):''}
    ${a&&!mob?wardrobe(a):''}
    ${p&&character?framing():''}
    ${p&&!(particle&&a.particleTo)?group('orientation',particle?'发射方向':'朝向与倾斜',facing+
      maker('世界朝向 (°)','stand-heading',0,360,p.heading,.1)+
      '<div class="line">'+['正面','右侧','背面','左侧'].map((n,i)=>'<button id="stand-turn-'+i+'">'+n+'</button>').join('')+'</div>'+
      (mob&&Object.hasOwn(C.mobs,a.id)?Object.entries(C.creatureDials).map(([k,[title,lo,hi]])=>maker(title,'stand-mob-'+k,lo,hi,a[k]||0)).join(''):
       maker('身体俯仰 (°)','stand-pitch',mob?-75:-180,mob?75:180,C.clamp(p.tilt||0,mob?-75:-180,mob?75:180),.1))+
      (!mob?maker('身体倾斜 (°)','stand-roll',-90,90,a.roll||0,.1)+
       maker('定轴旋转 (°)','stand-rotation',-180,180,a.rotation||0,.1)+
       '<div class="line"><button id="stand-mirror">'+(a.mirror?'还原镜像':'左右镜像')+'</button><button id="stand-straight">重置倾斜</button></div>':'')):''}
    ${a&&!mob?group('hurt','受击变红',choice('受击变红','hurt',{no:'关闭',yes:'开启'},a.hurt?'yes':'no')+
     (a.hurt?maker('变红强度 (%)','stand-hurtStrength',0,100,a.hurtStrength??42)+maker('受击帧','stand-hurtFrame',0,9,a.hurtFrame||0)+A.frameStrip('hurtFrame',0,9)+
      choice('盔甲','hurtArmor',{yes:'同步变红',no:'保持原色'},a.hurtArmor===false?'no':'yes')+A.note('第 0 帧最强，随后逐渐恢复。手持物不变色。'):'')):''}
    ${a&&!mob?group('death','死亡倒地',choice('死亡倒地','dying',{no:'关闭',yes:'开启'},a.dying?'yes':'no')+
     (a.dying?choice('倒地方向','deathSide',{right:'向右倒',left:'向左倒'},a.deathSide)+maker('倒地帧','stand-deathFrame',1,20,a.deathFrame||2)+
      A.frameStrip('deathFrame',1,20)+choice('死亡泛红','deathRed',{yes:'开启',no:'关闭'},a.deathRed===false?'no':'yes')+
      (a.deathRed===false?'':choice('盔甲','deathArmor',{no:'保持原色',yes:'同步泛红'},a.deathArmor?'yes':'no')+(!a.hurt?maker('变红强度 (%)','stand-hurtStrength',0,100,a.hurtStrength??42):''))+
      (p?A.btn('attached-particle','添加死亡白烟','sun','poof','wide'):''):'')):''}
    ${!particle&&mob?styling(a,maker):''}
    ${grip(a)}
    ${p?group('transform','位置与大小',
      '<div class="stage-coords">'+p.at.map((n,i)=>'<label><b>'+'XYZ'[i]+'</b><input type="number" aria-label="世界坐标 '+'XYZ'[i]+'" step="0.01" data-coord="'+i+'" value="'+(+n.toFixed(3))+'"></label>').join('')+'</div>'+
      (mob?maker('大小 (%)','stand-scale',Math.ceil(30/C.stageScale(a)),Math.floor(1600/C.stageScale(a)),p.height*100/C.stageScale(a)):maker('身高 (格)','stand-height',.5,8,p.height,.01))+
      maker('悬空 (格)','stand-raise',-8,48,p.raise||0,.05)+
      (mob?'':maker('头部大小 (%)','stand-head',60,180,a.headScale||100)+
       ['right','left'].map(side=>maker((side==='right'?'右':'左')+'臂粗细 (%)','stand-width-'+side,70,160,a.hands[side].armWidth??100)+
        maker((side==='right'?'右':'左')+'臂扭转 (°)','stand-twist-'+side,-90,90,a.hands[side].twist||0)).join('')+
       '<button id="stand-normal" class="wide">恢复标准比例</button>')):''}
    <p class="caption">${p?.on?'已站在方块上。拖动到地面可分开。':''}${hint()}</p>
   </section>`;
   for(const section of $('lens').querySelectorAll('.stage-group'))section.ontoggle=()=>{
    if(section.isConnected){
     if(section.dataset.section==='appearance'){
      const holder=section.querySelector('[data-stage-appearance]');
      if(!section.open){A.cancelPlayer?.();holder.replaceChildren()}
      else if(!holder.firstChild){fillWardrobe();section.scrollIntoView({block:'start'})}
     }
     const hand=section.querySelector('[data-hand-settings]');
     if(hand){
      if(!section.open)hand.replaceChildren();
      else if(!hand.firstChild)hand.innerHTML=A.handControls(a,hand.dataset.handSettings,d);
     }
     if(section.classList.contains('particle-group'))(d.particleFolds??={})[section.dataset.section]=section.open;
     else expanded[section.open?'add':'delete'](section.dataset.section);
    }
   };
   if(a&&!mob&&expanded.has('appearance'))fillWardrobe();
   $('stand-person').onchange=e=>changeSelection(e.target.value);
   click('stand-new',()=>add());
   if($('mob-direct'))$('mob-direct').onclick=()=>setTool(mode==='pose'?'select':'pose',true);
   click('stand-copy',()=>{
    const copy=structuredClone(a);
    if(C.isParticle(copy))copy.particleFrom=copy.particleTo='';
    if(a.uid)copy.uid=C.uid();else{copy.id='actor-'+C.uid();copy.name=copy.name.slice(0,48)+' 副本'}
    delete copy.mask;if(create(copy)&&p){copyPreset={id:getID(copy),heading:p.heading,height:p.height,raise:p.raise||0,tilt:p.tilt||0,poseAxes:p.poseAxes?.slice(),legacyLift:p.legacyLift}}
   });
   click('stand-face',()=>p.heading=C.lookAtCamera(cam(),d.data.origin,p));
   click('stand-flip',()=>p.heading=C.turn(p.heading+180));
   for(let i=0;i<4;i++)click('stand-turn-'+i,()=>p.heading=C.stageHeading(cam(),i*90));
   click('stand-mirror',()=>{a.mirror=!a.mirror;a.roll=-a.roll;a.rotation=-a.rotation});
   click('stand-straight',()=>{p.tilt=0;delete p.poseAxes;delete p.legacyLift;a.rotation=a.roll=0});
   click('stand-normal',()=>{a.headScale=100;a.hands.left.armWidth=a.hands.right.armWidth=100});
   click('stand-frame',()=>frame(0));click('stand-third',()=>frame(-1));click('stand-right',()=>frame(1));
   for(const shot of ['full','medium','close'])click('stand-'+shot,()=>frame(null,shot));
   click('stand-back',()=>{d.opt=prior;prior=null;third=0;crop='full';refresh()});
   click('stand-detach',remove);
   if(locked(id)){
    for(const node of $('lens').querySelectorAll('[data-section=orientation] :is(input,button),[data-section=transform] :is(input,button),#stand-face,#stand-flip,#stand-detach'))node.disabled=true;
    $('stand-point').insertAdjacentHTML('beforebegin','<small class="pin-note">变换已锁定</small>');
   }
   last='';paint();
  },
  set(k,v){
   const p=stand();if(!p||locked(id)&&/^stand-(heading|pitch|roll|rotation|height|scale|raise)$/.test(k))return;
   if(k==='stand-heading')p.heading=v;
   if(k==='stand-pitch'){p.tilt=v;if(!subject()?.uid)p.poseAxes??=[0,0]}
   const a=subject();
   if(k.startsWith('stand-mob-')&&a?.uid&&Object.hasOwn(C.mobs,a.id)){
    const key=k.slice(10);
    if(locked(id)&&Object.hasOwn(C.creatureDials,key))return;
    if(key==='eyeLight'&&Object.hasOwn(C.eyeLayers,a.id))a.eyeLight=C.clamp(v,0,180);
    else if(Object.hasOwn(C.mobDefaults,key)&&typeof C.mobDefaults[key]==='number')a[key]=v;
    return;
   }
   if(C.isParticle(a)&&k.startsWith('stand-particle')){
    const key=k.slice(6);
    if(Object.hasOwn(C.particleLimits,key)){
     C.particleEdit(a,key,v);
     if(key==='particleDuration'||key==='particleRate')A.syncParticleStrip($('lens'),a);
    }
    return;
   }
   if(k==='stand-deathFrame')a.deathFrame=v;
   if(k==='stand-hurtStrength')a.hurtStrength=v;
   if(k==='stand-hurtFrame')a.hurtFrame=v;
   if(k==='stand-roll'){a.roll=v;p.poseAxes??=[0,0]}
   if(k==='stand-rotation'){p.poseAxes??=C.stageAxes(cam(),p);a.rotation=v}
   if(k==='stand-head')a.headScale=v;
   if(k.startsWith('stand-width-'))a.hands[k.slice(12)].armWidth=v;
   if(k.startsWith('stand-twist-'))a.hands[k.slice(12)].twist=v;
   if(k==='stand-height')p.height=v;
   if(k==='stand-scale')p.height=C.clamp(v*C.stageScale(subject())/100,.3,16);
   if(k==='stand-raise')p.raise=v;
   stack();
  }
 };
};
})();
