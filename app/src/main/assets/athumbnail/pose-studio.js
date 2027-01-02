(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,btn,icon}=A;
const tool=(k,t,i='')=>`<button data-rig="${k}">${icon(i)}${t}</button>`;
const tick=(k,label,on=true)=>`<label class="atelier-check"><input id="rig-${k}" type="checkbox" ${on?'checked':''}>${label}</label>`;
const camera=a=>({yaw:C.turn(a.yaw),pitch:a.pitch,roll:a.roll,perspective:a.perspective,lensShift:a.lensShift});
function studio(){
 if(A.mobTarget?.())return A.mobStudio();
 const scene=A.space,id=scene?.staging.id(),point=scene?.stands.find(p=>p.id===id);
 const army=!scene&&A.selection==='army',target=scene?scene.draft.actors.find(a=>a.id===id):army?A.s.army:A.actor();
 if(!target){A.toast('先添加一个人物。');return}
 const initial=structuredClone(army?C.guardActor({...target,lookUp:0}):target);
 C.ensureActor(initial);
 let lighting;
 if(scene){
  if(scene.loading||!scene.frame)return;
  scene.history.flush();scene.nav.release();
  if(point){
   const {cam,light,lamp}=scene.frame,view=C.sceneDraft(scene,cam,light);
   const {yaw,x,y,size,hidden}=C.stageProjection({...C.backdropDefaults(),view},point);
   const grade={...C.lightDefaults,...scene.draft.light,...C.finishGrade(scene),...view.match?lamp:null};
   const src=C.lightFor(grade,hidden?initial:{x,y,size});
   lighting=C.localStageLight(C.stageLamp(src,cam),view,id);
   Object.assign(initial,C.worldRig(initial,point),{yaw,pitch:cam.pitch,facing:'fixed',roll:0,rotation:0,lensShift:0});
  }
 }
 let draft=structuredClone(initial),swapped=false,pending=null,saved=[],applying=false;
 const beforeCamera=camera(draft);
 const ui={joint:Object.hasOwn(C.joints,A.joint)?A.joint:'ra',axis:0,move:false,zoom:1,pan:[0,0],view:camera(draft),gear:true,guides:true,floor:true,skeleton:true};
 if(!scene&&!army&&C.placedStand(A.s.background,target)){
  const view=A.s.background.view;
  lighting=C.localStageLight(C.stageLamp(C.lightFor(A.s.light,target),view.cam),view,target.id);
 }
 ui.lighting=lighting;
 const groups=[...new Set(C.poses.map(p=>p.group))];
 const options=groups.map(k=>' <optgroup label="'+esc(k)+'">'+C.poses.filter(p=>p.group===k).map(p=>`<option value="${p.id}">${esc(p.name)}</option>`).join('')+'</optgroup>').join('');
 const jointNames=Object.entries(C.joints);
 const parts=jointNames.map(([key,name])=>`<button data-joint="${key}">${name}</button>`).join('');
 const sliders=['前后','扭转','侧倾'].map((label,i)=>`<div class="rig-axis" data-axis="${i}">
  <label for="rig-deg-${i}"><b>${'XYZ'[i]}</b><span>${label}</span></label>
  <input type="range" min="-180" max="180" step="1" id="rig-range-${i}" aria-label="${label}角度">
  <input type="number" min="-360" max="360" step="0.1" id="rig-deg-${i}" aria-label="${label}度数"></div>`).join('');
 A.modal('3D 动作编排 · '+(army?'人群队员':initial.name),`<div class="atelier rig-editor" id="rig-editor">
  <section class="atelier-main">
   <div class="atelier-tools">${tool('front','正面')}${tool('side','侧面')}${tool('back','背面')}${tool('camera','封面视角','camera')}
    <span class="fill"></span>${tool('undo','撤销','undo')}${tool('redo','重做','redo')}</div>
   <div class="atelier-stage" id="rig-stage">
    <canvas id="rig-canvas" tabindex="0" aria-label="交互三维模型。左键拖动关节，右键转视角，滚轮缩放"></canvas>
    <div class="rig-readout"><b id="rig-readout"></b><span id="rig-view"></span></div>
   </div>
   <div class="atelier-tools lower">${tool('fit','居中','maximize')}<output id="rig-zoom">100%</output><span class="fill"></span>
    ${tick('guides','控制器')}${tick('skeleton','骨架')}${tick('gear','装备')}${tick('floor','地面')}
   </div>
  </section>
  <aside class="atelier-inspector scroll">
   <label class="atelier-label">起始动作<select id="rig-presets"><option value="">当前动作</option>${options}<optgroup id="rig-personal" label="我的动作" hidden></optgroup></select></label>
   <div class="atelier-section">
    <div class="atelier-sub"><b>选择关节</b><span class="fill"></span><small id="rig-bone"></small></div>
    <div class="rig-parts">${parts}</div>
    <div class="bar rig-mode">${tool('rotate','旋转关节')}${tool('translate','自由移动','move')}</div>
    <div class="atelier-hint" id="rig-mode-hint"></div>
    <div class="rig-sliders">${sliders}</div>
    <div class="atelier-actions">${tool('reset-joint','还原关节')}${tool('straight','角度归零')}</div>
   </div>
   <div class="atelier-section">
    <div class="atelier-actions">${tool('mirror','左右镜像','mirror')}${tool('plant','站稳','feet')}</div>
    <div class="atelier-actions">${army?'':tool('swap','换手','swap')}${tool('reset','还原初始动作','undo')}</div>
    ${army?A.note('套用到整队，保留每位队员的朝向。'):tick('adopt',point?'同时调整人物朝向，保持机位':'同时应用当前视角',false)}
   </div>
   <div class="atelier-section">
    <label class="atelier-label">保存到我的动作<input type="text" id="rig-name" maxlength="30" value="${esc((C.i18n.text(C.poseById[draft.pose]?.name||'动作')+' · '+C.i18n.text('自定义')).slice(0,30))}"></label>
    <div class="atelier-actions">${tool('save','保存动作','save')}${A.workshopPublish?tool('share','存后投稿','export'):''}</div>
    <div class="atelier-hint" id="rig-result" role="status">只保存动作和视角参数，皮肤与装备留在角色里。</div>
   </div>
  </aside>
 </div>`,`<span class="atelier-help">G 自由移动 · R 旋转 · Shift 微调 · Ctrl 吸附 · 右键转视角 · 中键平移 · 滚轮缩放</span><span class="fill"></span>${btn('close','取消')}<button class="primary" id="rig-apply">${icon('check')}${army?'应用到人群':'应用动作'}</button>`,1250);
 const root=$('rig-editor'),canvas=$('rig-canvas'),field=$('rig-presets'),msg=$('rig-result'),undo=[],redo=[],controller=new AbortController();
 const action=k=>root.querySelector('[data-rig="'+k+'"]');
 const source=()=>Object.assign(structuredClone(draft),ui.view,{facing:'fixed'});
 const error=err=>{msg.textContent=err.message||'无法绘制人物，请尝试还原动作';msg.className='error'};
 const surface=C.poseViewport.create(canvas,ui,source,onViewport,error);
 let previousPreset='';
 const record=()=>({draft:structuredClone(draft),swapped,preset:field.value});
 const begin=()=>{pending??=record()};
 function finish(cancel=false){
  const item=pending;pending=null;if(!item)return;
  if(cancel){restore(item);return}
  if(JSON.stringify(item.draft)!==JSON.stringify(draft)||item.preset!==field.value){
   undo.push(item);if(undo.length>80)undo.shift();redo.length=0;
  }
 }
 function restore(r){
  draft=r.draft;swapped=r.swapped;field.value=previousPreset=r.preset;surface.render();sync();
 }
 function edit(fn){
  begin();fn();finish();surface.render();sync();
 }
 function view(){
  $('rig-view').textContent='环绕 '+Math.round(ui.view.yaw)+'°　俯仰 '+Math.round(ui.view.pitch)+'°';
  $('rig-zoom').textContent=Math.round(ui.zoom*100)+'%';
 }
 const values=()=>ui.move?C.jointOffset(draft,ui.joint):C.actorAngles(draft)[ui.joint];
 function sync(except){
  const current=values(),off=ui.move;
  action('rotate').setAttribute('aria-pressed',!off);action('translate').setAttribute('aria-pressed',off);
  action('reset-joint').textContent=off?'肢体归位':'还原关节';
  action('straight').textContent=off?'全部归位':'角度归零';
  $('rig-mode-hint').textContent=off?'拖动肢体可脱离关节。拖彩色箭头沿单轴移动，空心圆标记原位。':'拖动白点摆姿势，拖彩环微调角度。';
  const lim=off?C.moveLimit:180;
  $('rig-bone').textContent=C.joints[ui.joint];
  $('rig-readout').textContent=C.joints[ui.joint]+' · '+'XYZ'[ui.axis]+'  '+ +current[ui.axis].toFixed(2)+(off?' 像素':'°');
  for(let i=0;i<3;i++){
   const v=current[i],n=$('rig-deg-'+i),r=$('rig-range-'+i);
   const label=(off?['左右','上下','前后']:['前后','扭转','侧倾'])[i];
   r.parentElement.querySelector('label span').textContent=label;
   for(const input of [n,r]){
    const max=off||input===r?lim:360;
    if(+input.max!==max){
     input.max=max;input.min=-max;input.step=off?(input===r?.1:.01):(input===r?1:.1);
    }
    input.setAttribute('aria-label',label+(off?'位移':'角度'));
   }
   if(except!==n)n.value=+v.toFixed(2);
   if(except!==r)r.value=v>180?v-360:v<-180?v+360:v;
   r.style.setProperty('--pct',50*(+r.value/lim+1)+'%');
   r.parentElement.classList.toggle('is-axis',ui.axis===i);
  }
  action('undo').disabled=!undo.length;action('redo').disabled=!redo.length;
  if(!army)action('swap').disabled=draft.left==='none'&&draft.right==='none';
  action('mirror').setAttribute('aria-pressed',!!draft.mirror);
  root.querySelectorAll('[data-joint]').forEach(b=>{
   b.setAttribute('aria-pressed',ui.joint===b.dataset.joint);
   b.classList.toggle('rig-shifted',!!draft.offsets?.[b.dataset.joint]);
  });
  view();
 }
 function setAxis(i,v){
  const k=ui.joint;
  if(ui.move){const p=values().slice();p[i]=v;C.setJointOffset(draft,k,p);return}
  draft.angles[k]??=C.actorAngles(draft)[k].slice();draft.angles[k][i]=C.clamp(v,-360,360);
 }
 function onViewport(kind,data){
  if(kind==='view'){view();return}
  if(kind==='start')begin();
  if(kind==='angle')setAxis(ui.axis,data);
  if(kind==='offset')C.setJointOffset(draft,ui.joint,data);
  if(kind==='limb')draft.angles[ui.joint]=data.slice();
  if(kind==='end'||kind==='cancel')finish(kind==='cancel');
  sync();
 }
 async function library(){
  saved=await C.personalPoses();if(!root.isConnected)return;
  const group=$('rig-personal'),key=field.value;
  group.hidden=!saved.length;group.replaceChildren();
  for(const row of saved)group.append(new Option(row.data.name,'saved-'+row.id));
  field.value=key;
 }
 const templateName=()=> $('rig-name').value.replace(/[<>\x00-\x1f]/g,'').trim().slice(0,30);
 async function save(publish){
  if(applying)return;
  const name=templateName();
  if(!name){msg.textContent='先给这个动作取个名字。';$('rig-name').focus();return}
  applying=true;
  try{
   const data=C.capturePose(source(),name);
   await C.writePersonalPose(C.uid(),data);
   if(!root.isConnected)return;
   await library();if(!root.isConnected)return;
   msg.textContent='已保存「'+name+'」，可在我的动作中套用。';
   msg.className='atelier-hint saved';
   if(publish)A.workshopPublish('pose',name,data);
  }catch(err){error(err)}
  finally{applying=false}
 }
 // Equipment changes belong only to this player. Saved and shared poses
 // still contain just the pose and its grip parameters.
 function commitSwap(){
  if(!swapped)return;
  target.left=draft.left;target.right=draft.right;
  target.hands=structuredClone(draft.hands);
  A.followSwappedHand(target);
 }
 function apply(){
  if(surface.active())return;
  try{
   const adopt=!!$('rig-adopt')?.checked,payload=C.capturePose(adopt?source():draft,'动作');
   if(scene){
    if(scene!==A.space||scene.loading||!scene.draft.actors.includes(target))return;
    C.applyPose(target,payload,{camera:adopt&&!point});commitSwap();
    if(point&&adopt)point.heading=C.stageHeading(scene.frame.cam,payload.view.yaw);
    A.close();scene.staging.update();scene.history.flush();
    return;
   }
   A.change(()=>{
    C.applyPose(target,payload,{camera:adopt,army});commitSwap();
    if(!army){A.selectObject(target.id);A.tab='pose';A.joint=ui.joint}
    else A.armyTab='pose';
   });
   A.close();
  }catch(e){error(e)}
 }
 function command(key){
  if(surface.active())return;
  if(key==='translate'||key==='rotate'){
   ui.move=key==='translate';ui.guides=true;$('rig-guides').checked=true;
   surface.draw();sync();canvas.focus({preventScroll:true});return;
  }
  if(key==='undo'||key==='redo'){
   // Numeric input may not have blurred yet. Commit this edit once so
   // Ctrl+Z never skips past it into the preceding pose.
   finish();
   const [from,to]=key==='undo'?[undo,redo]:[redo,undo];
   if(from.length){to.push(record());restore(from.pop())}else sync();
   return;
  }
  if(key==='save'||key==='share'){save(key==='share');return}
  if(['front','side','back','camera','fit'].includes(key)){
   if(key==='camera')ui.view={...beforeCamera};
   else if(key!=='fit')ui.view={...ui.view,yaw:({front:0,side:90,back:180})[key],roll:0,pitch:0,lensShift:0};
   ui.zoom=1;ui.pan=[0,0];surface.render();view();return;
  }
  edit(()=>{
   if(key==='reset-joint'){
    if(ui.move)C.setJointOffset(draft,ui.joint,[0,0,0]);else delete draft.angles[ui.joint];
   }
   if(key==='straight'){
    if(ui.move)draft.offsets={};else draft.angles[ui.joint]=[0,0,0];
   }
   if(key==='swap'&&!army){
    C.swapHands(draft);swapped=!swapped;
    ui.gear=$('rig-gear').checked=true;
   }
   if(key==='mirror'){
    C.mirrorActor(draft);ui.view.yaw=C.turn(-ui.view.yaw);ui.view.lensShift=-ui.view.lensShift;ui.view.roll=-ui.view.roll;
   }
   if(key==='plant')C.plantFeet(draft);
   if(key==='reset'){swapped=false;draft=structuredClone(initial);field.value=previousPreset='';ui.view={...beforeCamera}}
  });
 }
 field.addEventListener('change',()=>{
  const key=field.value;
  begin();pending.preset=previousPreset;previousPreset=key;
  if(!key){swapped=false;draft=structuredClone(initial)}
  else if(key.startsWith('saved-')){
   const item=saved.find(v=>v.id===key.slice(6));if(item)C.applyPose(draft,item.data,{camera:true});
  }else{
   draft.keepView=false;draft.facing='fixed';C.changePose(draft,key,true);
  }
  ui.view=camera(draft);finish();surface.render();sync();
 });
 for(let i=0;i<3;i++)for(const id of ['rig-range-','rig-deg-']){
  const el=$(id+i);
  el.addEventListener('focus',()=>{ui.axis=i;surface.draw();sync(el)});
  el.addEventListener('input',()=>{
   if(el.value===''||!Number.isFinite(+el.value))return;
   begin();ui.axis=i;setAxis(i,+el.value);sync(el);surface.render(true);
  });
  const end=()=>{if(pending){finish();surface.render()}sync()};
  el.addEventListener('change',end);el.addEventListener('blur',end);
 }
 for(const key of ['guides','floor','gear','skeleton'])$('rig-'+key).onchange=e=>{
  ui[key]=e.target.checked;if(key==='gear')surface.render();else surface.draw();
 };
 root.addEventListener('click',e=>{
  const b=e.target.closest('button');if(!b)return;
  if(b.dataset.joint){ui.joint=b.dataset.joint;sync();surface.draw();canvas.focus({preventScroll:true})}
  if(b.dataset.rig)command(b.dataset.rig);
 });
 $('rig-apply').onclick=apply;
 A.draftKeys(controller.signal,e=>{
  if(surface.active())return;
  const historyKey=A.historyCommand(e);
  if(historyKey){e.preventDefault();e.stopPropagation();command(historyKey);return}
  if(e.target.matches('input,select,textarea'))return;
  const key=e.key.toLowerCase(),cmd=e.ctrlKey||e.metaKey;
  if(cmd&&key==='s')command('save');
  else if(!cmd&&(key==='g'||key==='r'))command(key==='g'?'translate':'rotate');
  else if(key==='m')command('mirror');
  else if('xyz'.includes(key)&&key.length===1){ui.axis='xyz'.indexOf(key);sync();surface.draw()}
  else if(key.startsWith('arrow')){
   const delta=(e.shiftKey?.1:1)*(['arrowleft','arrowdown'].includes(key)?-1:1);
   edit(()=>setAxis(ui.axis,+((values()[ui.axis]+delta).toFixed(2))));
  }else return;
  e.preventDefault();
 });
 A.disposePanel=()=>{controller.abort();surface.close()};
 sync();library().catch(error);canvas.focus({preventScroll:true});
}
A.poseStudioActions={'pose-studio':studio};
})();
