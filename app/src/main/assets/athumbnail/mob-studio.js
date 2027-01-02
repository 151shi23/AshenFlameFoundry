/* The same pose viewport drives players and mobs. Preview changes are
   isolated until Apply. Local saves contain a pose only (never an atlas). */
(() => {
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,btn,icon}=A;
A.mobTarget=()=>{
 const stage=A.space,target=stage?stage.draft?.labels.find(d=>d.uid===stage.staging?.id()):A.s&&A.selected().obj;
 return target?.uid&&Object.hasOwn(C.mobs,target.id)?target:null;
};
const tool=(key,label,i='')=>`<button type="button" data-rig="${key}">${icon(i)}${label}</button>`;
const tick=(key,label,checked=false)=>`<label class="atelier-check"><input type="checkbox" id="rig-${key}" ${checked?'checked':''}>${label}</label>`;
const control=(name,i)=>`<div class="rig-axis" data-axis="${i}">
 <label for="rig-deg-${i}"><b>${'XYZ'[i]}</b><span>${name}</span></label>
 <input type="range" id="rig-range-${i}"><input type="number" id="rig-deg-${i}"></div>`;
const fields=layer=>Object.fromEntries(C.mobPoseFields.map(k=>[k,structuredClone(layer[k]??(k==='mobBones'?{}:C.mobDefaults[k]))]));
const storage=id=>'athumbnail.mob.pose.1.'+id;
function local(id){
 const inRange=(v,min,max)=>Number.isFinite(v)&&v>=min&&v<=max;
 try{
  const values=JSON.parse(localStorage.getItem(storage(id))||'[]');
  if(Array.isArray(values))return values.filter(v=>v&&typeof v.name==='string'&&v.name.length<=30&&v.data&&
   Object.hasOwn(C.mobMoves(id),v.data.mobPose)&&inRange(v.data.phase,0,100)&&inRange(v.data.headNod,-65,65)&&
   inRange(v.data.headTurn,-95,95)&&Object.entries(C.mobFields).every(([k,[,lo,hi]])=>v.data[k]==null||inRange(v.data[k],lo,hi))&&C.validMobBones(v.data.mobBones)).slice(0,32).map(v=>({name:v.name,data:fields(v.data)}));
 }catch{}
 return [];
}
A.mobStudio=()=>{
 const scene=A.space,target=A.mobTarget();if(!target)return;
 if(!C.mobAvailable(target.id)){A.toast('该生物需要 Vanilla 26.2 或更新版本',true);return}
 if(scene&&(scene.loading||!scene.frame||scene.staging.busy()))return;
 if(!scene&&A.locked(target.uid)){A.toast('请先解锁这个生物');return}
 const id=target.id,name=C.mobs[id][0],poses=C.mobMoves(id),original=fields(target);
 if(!Object.hasOwn(poses,original.mobPose))original.mobPose='idle';
 const base=C.mobActor(target),point=scene?.stands.find(p=>p.id===target.uid),pinned=!scene&&C.placedStand(A.s.background,target);
 let lamp=C.lightFor(A.s.light,{...target,size:target.width});
 if(scene){
  scene.history.flush();scene.nav.release();
  if(point){
   const cam=scene.frame.cam,view=C.sceneDraft(scene,cam,scene.frame.light);
   const q=C.stageProjection({...C.backdropDefaults(),view},point);
   if(!q.hidden)Object.assign(base,C.navigationSubject(target,point),{yaw:q.yaw,pitch:cam.pitch});
   const grade={...C.lightDefaults,...scene.draft.light,...C.finishGrade(scene),...view.match?scene.frame.lamp:null};
   lamp=C.localStageLight(C.stageLamp(C.lightFor(grade,q.hidden?base:q),cam),view,target.uid);
  }
 }else if(pinned){
  const view=A.s.background.view;
  lamp=C.localStageLight(C.stageLamp(lamp,view.cam),view,target.uid);
 }
 const view0={yaw:base.yaw,pitch:C.clamp(base.pitch,-75,75)};
 let draft=structuredClone(original),fit,joints=[],pending,localPoses=local(id),chosen='';
 const ui={view:{...view0},zoom:1,pan:[0,0],joint:'head',axis:0,move:false,guides:true,skeleton:true,floor:false,gear:true,lighting:lamp};
 // Keep the zoom scale and body origin stable throughout a drag.
 const source=()=>({...base,...structuredClone(draft),...ui.view,mobFrame:fit});
 const opts=Object.entries(poses).map(([key,label])=>`<option value="${key}">${esc(label)}</option>`).join('');
 A.modal('3D 动作编排 · '+name,`<div class="atelier rig-editor mob-editor" id="rig-editor">
  <section class="atelier-main">
   <div class="atelier-tools">${tool('front','正面')}${tool('side','侧面')}${tool('back','背面')}${tool('camera','封面视角','camera')}
    <span class="fill"></span>${tool('undo','撤销','undo')}${tool('redo','重做','redo')}</div>
   <div class="atelier-stage" id="rig-stage">
    <canvas id="rig-canvas" tabindex="0" aria-label="生物骨架。拖动关节点或圆环，右键转视角，滚轮缩放"></canvas>
    <div class="rig-readout"><b id="rig-readout"></b><span id="rig-view"></span></div>
   </div>
   <div class="atelier-tools lower">${tool('fit','居中','maximize')}<output id="rig-zoom"></output><span class="fill"></span>
    ${tick('guides','控制器',true)}${tick('skeleton','骨架',true)}${tick('floor','地面')}</div>
  </section>
  <aside class="atelier-inspector scroll">
   <label class="atelier-label">起始动作<select id="rig-presets">${opts}<optgroup id="rig-personal" label="我的动作" hidden></optgroup></select></label>
   <label class="mob-phase"><span>进度</span><input type="range" id="mob-phase" min="0" max="100"><output id="mob-step"></output></label>
   <div class="atelier-section">
    <div class="atelier-sub"><b>选择关节</b><span class="fill"></span><small id="rig-bone"></small></div>
    <div class="rig-parts scroll"></div>
    <div class="bar rig-mode">${tool('rotate','旋转关节')}${tool('translate','自由移动','move')}</div>
    <div class="atelier-hint" id="rig-mode-hint"></div>
    <div class="rig-sliders">${['前后','扭转','侧倾'].map(control).join('')}</div>
    <div class="mob-pair">${tick('link','左右联动')}<span class="fill"></span>${tool('reset-joint','还原关节')}</div>
   </div>
   <div class="atelier-section">
    <div class="atelier-actions">${tool('mirror','镜像调整','mirror')}${tool('reset','恢复初始','undo')}</div>
    ${pinned?'':tick('adopt',point?'同时应用生物朝向':'同时应用当前视角')}
    <label class="atelier-label mob-naming">我的动作<div><input type="text" id="rig-name" placeholder="给动作命名" maxlength="30">
     ${tool('save','保存','save')}${tool('forget','移除','trash')}</div></label>
    <div id="rig-result" role="status" class="atelier-hint">保存在这台电脑上，下次选择同种生物可从起始动作中套用。</div>
   </div>
  </aside>
 </div>`,`<span class="atelier-help">G 移动 · R 旋转 · Shift 微调 · Ctrl 吸附 · 右键环绕 · 中键平移 · 滚轮缩放</span><span class="fill"></span><button id="mob-save-as">${icon('save')}存为动作</button>${btn('close','取消')}<button class="primary" id="rig-apply">${icon('check')}应用动作</button>`,1250);
 const root=$('rig-editor'),canvas=$('rig-canvas'),presets=$('rig-presets'),parts=root.querySelector('.rig-parts'),msg=$('rig-result'),undo=[],redo=[],ctrl=new AbortController();
 const action=key=>root.querySelector('[data-rig="'+key+'"]'),alert=(note,ok=false)=>{msg.className=ok?'atelier-hint saved':'error';msg.textContent=note};
 const surface=C.poseViewport.create(canvas,ui,source,onViewport,e=>alert(e.message||'无法预览这个动作'));
 const values=()=>C.mobBoneValues(draft,ui.joint,ui.move);
 const capture=()=>({pose:structuredClone(draft),chosen});
 function begin(){pending??=capture()}
 function end(cancel=false){
  const before=pending;pending=null;if(!before)return;
  if(cancel){restore(before);return}
  if(JSON.stringify(before.pose)!==JSON.stringify(draft)){undo.push(before);if(undo.length>80)undo.shift();redo.length=0}
 }
 function restore(record){
  const keep=A.keepDesk(root.querySelector('.atelier-inspector'));
  draft=record.pose;chosen=record.chosen;refresh();keep();
 }
 function edit(fn,rebuild=false){
  begin();fn();end();
  if(rebuild)refresh();else{sync();surface.render()}
 }
 function refresh(){
  const current=source();
  fit=C.mobViewFrame(current);joints=Object.keys(C.poseRig(current).joints);
  if(!joints.includes(ui.joint))ui.joint=joints.find(k=>k!=='body')||'body';
  parts.replaceChildren();
  for(const k of joints){
   const b=document.createElement('button');
   b.dataset.joint=k;b.textContent=C.mobBoneTitle(k);b.type='button';parts.append(b);
  }
  sync();surface.render();
 }
 function view(){
  $('rig-view').textContent='环绕 '+Math.round(ui.view.yaw)+'°　俯仰 '+Math.round(ui.view.pitch)+'°';
  $('rig-zoom').textContent=Math.round(ui.zoom*100)+'%';
 }
 function sync(ignore){
  if(ui.joint==='body')ui.move=false;
  const v=values(),joint=C.mobBoneTitle(ui.joint),offset=ui.move,lim=offset?16:180;
  presets.value=chosen||draft.mobPose;
  $('mob-phase').value=draft.phase;
  $('mob-phase').parentNode.hidden=!C.phaseControls(draft.mobPose)&&!['mob-blaze','mob-wither','mob-breeze'].includes(id);
  $('mob-step').textContent=draft.phase+'%';
  $('rig-bone').textContent=joints.length+' 个 · '+joint;
  $('rig-readout').textContent=joint+' · '+'XYZ'[ui.axis]+'  '+v[ui.axis]+(offset?' 像素':'°');
  action('rotate').setAttribute('aria-pressed',!offset);action('translate').setAttribute('aria-pressed',offset);
  action('translate').disabled=ui.joint==='body';
  $('rig-mode-hint').textContent=offset?'拖关节可脱离身体。拖彩色箭头沿单轴移动。':'拖白点摆姿势，拖彩环调角度。';
  $('rig-link').disabled=!joints.includes(C.bonePair(ui.joint));
  for(let i=0;i<3;i++){
   const label=(offset?['左右','上下','前后']:['前后','扭转','侧倾'])[i];
   const input=$('rig-deg-'+i),range=$('rig-range-'+i);
   range.parentElement.querySelector('label span').textContent=label;
   for(const el of [input,range]){
    el.min=-lim;el.max=lim;el.step=offset?(el===range?.1:.01):(el===range?1:.1);
    el.setAttribute('aria-label',label+(offset?'位移':'角度'));
    if(el!==ignore)el.value=v[i];
   }
   range.style.setProperty('--pct',50*(v[i]/lim+1)+'%');range.parentElement.classList.toggle('is-axis',i===ui.axis);
  }
  for(const b of parts.children){
   b.setAttribute('aria-pressed',b.dataset.joint===ui.joint);
   b.classList.toggle('rig-shifted',Object.hasOwn(draft.mobBones,b.dataset.joint));
  }
  action('undo').disabled=!undo.length;action('redo').disabled=!redo.length;
  action('forget').hidden=!chosen;
  action('mirror').disabled=!Object.keys(draft.mobBones).length&&!draft.headTurn&&!draft.neckCurl&&!draft.tailCurl&&!draft.mobRoll;
  view();
 }
 function showPart(){
  const button=parts.querySelector('[data-joint="'+ui.joint+'"]');if(!button)return;
  const top=button.offsetTop,bottom=top+button.offsetHeight;
  if(top<parts.scrollTop)parts.scrollTop=top;
  else if(bottom>parts.scrollTop+parts.clientHeight)parts.scrollTop=bottom-parts.clientHeight;
 }
 function linked(){
  const partner=C.bonePair(ui.joint);return $('rig-link').checked&&joints.includes(partner)?partner:'';
 }
 function set(next,off){
  if(off&&ui.joint==='body')return;
  C.editMobBone(draft,ui.joint,next,off);
  const pair=linked();
  if(pair)C.editMobBone(draft,pair,next.map((n,i)=>(off?i===0:i!==0)?-n:n),off);
 }
 function axis(i,value){
  const q=values();q[i]=value;ui.axis=i;set(q,ui.move);
 }
 function onViewport(kind,data){
  if(kind==='view'){view();return}
  if(kind==='start')begin();
  if(kind==='limb')set(data,false);
  if(kind==='angle')axis(ui.axis,data);
  if(kind==='offset')set(data,true);
  if(kind==='end'||kind==='cancel')end(kind==='cancel');
  if(kind==='start'||kind==='joint')showPart();
  sync();
 }
 function library(){
  const group=$('rig-personal');group.replaceChildren();group.hidden=!localPoses.length;
  for(const [i,v] of localPoses.entries())group.append(new Option(v.name,'local-'+i));
 }
 function write(next){
  try{localStorage.setItem(storage(id),JSON.stringify(next))}
  catch{alert('本机储存空间不足，动作尚未保存。');return false}
  localPoses=next;library();return true;
 }
 function save(){
  const input=$('rig-name'),label=input.value.replace(/[<>\x00-\x1f]/g,'').trim().slice(0,30);
  if(!label){alert('先给这个动作取个名字。');input.focus();return}
  const existing=localPoses.findIndex(v=>v.name===label);
  if(existing>=0&&chosen!=='local-'+existing){alert('这个名字已用过。改个名字，或选中原动作后再保存。');return}
  if(existing<0&&localPoses.length>=32){alert('此生物已有 32 个动作，可先移除不需要的动作。');return}
  const next=[{name:label,data:fields(draft)},...localPoses.filter((_,i)=>i!==existing)];
  if(!write(next))return;
  for(const record of [...undo,...redo])record.chosen='';
  chosen='local-0';sync();alert('已保存「'+label+'」。',true);
 }
 function forget(){
  if(!chosen)return;
  const pos=+chosen.slice(6);
  if(!localPoses[pos]||!confirm(C.i18n?.english?'Remove “'+localPoses[pos].name+'” from My poses? Your current pose will stay.':'从我的动作里移除「'+localPoses[pos].name+'」？当前姿势会保留。'))return;
  if(!write(localPoses.filter((_,i)=>i!==pos)))return;
  for(const record of [...undo,...redo])record.chosen='';
  chosen='';$('rig-name').value='';sync();alert('已从本机动作列表移除。',true);
 }
 function apply(){
  if(surface.active())return;
  const take=$('rig-adopt')?.checked;
  const store=()=>{
   Object.assign(target,fields(draft));
   if(!Object.keys(target.mobBones).length)delete target.mobBones;
   if(!take)return;
   if(point)point.heading=C.stageHeading(scene.frame.cam,ui.view.yaw);
   else{target.mobYaw=C.turn(ui.view.yaw);target.mobPitch=C.clamp(ui.view.pitch,-75,75)}
  };
  if(scene){
   if(A.space!==scene||!scene.draft.labels.includes(target)||scene.loading)return;
   store();A.close();scene.staging.update();scene.history.flush();
  }else{
   if(!A.s.labels.includes(target))return;
   A.change(store);A.close();
  }
 }
 function command(key){
  if(surface.active())return;
  if(key==='save'){save();return}
  if(key==='forget'){forget();return}
  if(key==='undo'||key==='redo'){
   end();
   const [from,to]=key==='undo'?[undo,redo]:[redo,undo];
   if(from.length){to.push(capture());restore(from.pop())}else sync();
   return;
  }
  if(key==='rotate'||key==='translate'){
   ui.move=key==='translate';ui.guides=true;$('rig-guides').checked=true;
   sync();surface.draw();canvas.focus({preventScroll:true});return;
  }
  if(key==='reset-joint'){
   edit(()=>{delete draft.mobBones[ui.joint];if(linked())delete draft.mobBones[linked()]});return;
  }
  if(key==='mirror'){
   edit(()=>{draft.mobBones=C.mirrorJoints(draft.mobBones);draft.headTurn=-draft.headTurn;
    for(const k of ['neckCurl','tailCurl','mobRoll'])draft[k]=-draft[k];
    const k=C.bonePair(ui.joint);if(joints.includes(k))ui.joint=k;
   });return;
  }
  if(key==='reset'){edit(()=>{draft=structuredClone(original);chosen=''},true);return}
  if(key==='fit'){ui.pan=[0,0];ui.zoom=1;fit=C.mobViewFrame(source())}
  if(key==='camera')ui.view={...view0};
  if(['front','side','back'].includes(key))ui.view={yaw:{front:0,side:90,back:180}[key],pitch:0};
  view();surface.render();
 }
 presets.onchange=()=>{
  const value=presets.value,item=value.startsWith('local-')&&localPoses[+value.slice(6)];
  edit(()=>{
   chosen=item?value:'';
   draft=item?fields(item.data):{...fields({}),mobPose:value};
   $('rig-name').value=item?item.name:'';
  },true);
 };
 for(const k of ['skeleton','floor','guides'])$('rig-'+k).onchange=e=>{ui[k]=e.target.checked;surface.draw()};
 root.oninput=e=>{
  const el=e.target,row=el.closest('.rig-axis');
  if(!row&&el.id!=='mob-phase'||el.value===''||!Number.isFinite(+el.value))return;
  begin();
  if(row)axis(+row.dataset.axis,+el.value);else draft.phase=+el.value;
  sync(el);surface.render(true);
 };
 root.onchange=e=>{
  if(e.target.closest('.rig-axis')||e.target.id==='mob-phase'){end();sync();surface.render()}
 };
 root.onclick=e=>{
  const b=e.target.closest('button');if(!b)return;
  if(b.dataset.joint){ui.joint=b.dataset.joint;sync();surface.draw();canvas.focus({preventScroll:true})}
  if(b.dataset.rig)command(b.dataset.rig);
 };
 $('mob-save-as').onclick=()=>{$('rig-name').focus();$('rig-name').select()};
 $('rig-apply').onclick=apply;
 A.draftKeys(ctrl.signal,e=>{
  if(surface.active())return;
  const historyKey=A.historyCommand(e);
  if(historyKey){e.preventDefault();e.stopPropagation();command(historyKey);return}
  if(e.target.matches('input,select,textarea'))return;
  const k=e.key.toLowerCase(),cmd=e.ctrlKey||e.metaKey;
  if(cmd&&k==='s')command('save');
  else if(k==='r'||k==='g')command(k==='r'?'rotate':'translate');
  else if(k==='m')command('mirror');
  else if(['x','y','z'].includes(k)){ui.axis='xyz'.indexOf(k);sync();surface.draw()}
  else if(k.startsWith('arrow'))edit(()=>axis(ui.axis,values()[ui.axis]+(e.shiftKey?.1:1)*(['arrowleft','arrowdown'].includes(k)?-1:1)));
  else return;
  e.preventDefault();e.stopPropagation();
 });
 A.disposePanel=()=>{ctrl.abort();surface.close()};
 library();refresh();canvas.focus({preventScroll:true});
};
})();
