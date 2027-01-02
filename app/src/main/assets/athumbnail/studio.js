/* Standalone and embedded shells share the same state and renderer. */
(() => {
'use strict';
const C=window.CoverStudio,A=C.app,{$,icon,btn,esc}=A;
const query=new URLSearchParams(window.location.search);
const page=$('editor'),photo=$('photo'),surface=$('surface'),stage=$('stage');
if(query.has('embedded'))document.body.classList.add('embedded');
document.querySelectorAll('i[data-icon]').forEach(el=>el.innerHTML=icon(el.dataset.icon));
const undo=[],redo=[];let pendingSave=0,version=0,raf=0,replacing=false,grid=false,mini=false,original=false,clean=false,zoom=1,offset=[0,0],drag=null,suppress=false,hover=null;
const copy=structuredClone;
const notice=(text)=>{$('hint').textContent=text};
const isMobile=()=>innerWidth<=850;
page.dataset.fold='library';
function title(){
 $('title').textContent=A.s.name;document.title=A.s.name+' · AThumbNail（测试版）';
 $('pack-name').textContent=C.pack.custom?C.pack.custom.name.slice(0,22):C.pack.version?'Vanilla '+C.pack.version:'选择材质包';
 $('undo').disabled=!undo.length;$('redo').disabled=!redo.length;
 const ref=C.referenceFor(A.s);
 $('source').hidden=!ref;$('compare').disabled=!ref||A.compareBusy;
 if(ref){$('source').textContent=ref.creator+' · '+ref.id+' ↗';$('source').title=ref.title+' · 作者、原视频与离线原图'}
 const t=A.s.background;
 $('reframe').hidden=!A.canReframe(t);
 const p=C.plateByRef[t.ref];
 notice(original?'拖动分隔线看差异 · Esc 返回编辑':A.right==='look'?'实时预览 · 调整光源、渲染和氛围':mini?'160 × 90 · 检查缩略图可读性':clean?'仅查看背景 · 点击山形图标返回':A.step==='templates'?'模板已拆分 · 选择画面内容开始编辑':A.step==='backgrounds'&&p?p.hint:'实时预览 · 拖动对象，方向键微调');
}
// Compare the live canvas with the source at exactly the same crop and zoom.
// Moving this divider never mutates the document, undo history or export.
const reveal=$('compare-position');
function showComparison(){
 const f=Number(reveal.value),split=f>0&&f<100;
 surface.style.setProperty('--reveal',f+'%');
 reveal.hidden=$('compare-tools').hidden=!original;
 $('compare-line').hidden=!original||!split;
 $('split-reference').querySelector('span').textContent=f?'整张原图':'左右对照';
 $('compare-tip').textContent=split?'左侧当前 · 右侧原图':f?'当前封面 · 拖动看原图':'拖动画面可左右对照';
 reveal.setAttribute('aria-valuetext','当前封面 '+f+'%，原图 '+(100-f)+'%');
}
reveal.oninput=showComparison;
function layout(){
 const sw=stage.clientWidth,sh=stage.clientHeight;
 const base=Math.min(sw,sh*16/9);
 const w=mini?160:Math.max(1,base*zoom),h=w*9/16;
 offset=[C.clamp(offset[0],-Math.max(0,(w-sw)/2),Math.max(0,(w-sw)/2)),C.clamp(offset[1],-Math.max(0,(h-sh)/2),Math.max(0,(h-sh)/2))];
 surface.style.width=w+'px';surface.style.height=h+'px';surface.style.transform=mini?'':'translate('+offset[0]+'px,'+offset[1]+'px)';
 $('scale').textContent=zoom===1?'适应':Math.round(zoom*100)+'%';
 if(grid)C.compositionGuide($('guide'));
 $('guide').hidden=!grid||mini||original;$('duration').hidden=!mini;
 $('original').hidden=!original;showComparison();
 A.traceLayer.sync(original||mini||clean);
 for(const [el,value] of [['compare',original],['mini',mini]])$(el).setAttribute('aria-pressed',String(value));
 document.querySelector('[data-action="grid"]').setAttribute('aria-pressed',String(grid));
 document.querySelector('[data-action="clean"]').setAttribute('aria-pressed',String(clean));
}
function updateOutline(uid){
 A.drawControls(uid,original||mini||clean);
}
function pickAim(active=false){
 A.aimPick=active?A.actor()?.id:'';
 surface.classList.toggle('pick-aim',!!A.aimPick);
}
function syncAims(){
 for(const a of A.s.actors)C.syncActorFacing(a);
}
let refining=false;
function paint(){
 raf=0;
 if(!A.s||A.originalPack)return;
 try{
  if(drag||fieldEdit)syncAims();
  if(clean){
   const s={...A.s,actors:[],army:{...A.s.army,show:false},labels:[],fx:[],light:{...A.s.light,vignette:0,bloom:0,contrast:100,saturation:100}};
   A.frame=C.drawCover(photo,s,A.background);
  }else{
   const live=!!(drag&&!drag.pan||fieldEdit?.live||A.previewClip||A.directPose?.busy2D());
   const width=live?Math.min(896,Math.max(576,Math.round(surface.clientWidth/16)*16)):1280;
   A.frame=C.castPreview(photo,A.sampleScene(A.maskPreview(A.s)),A.background,width,live,A.redraw,A.warn);
   if(A.frame.pending){
    refining=true;
    notice('人物精绘 '+(A.frame.total-A.frame.pending)+' / '+A.frame.total+' · 可继续编辑');
   }else if(refining){refining=false;title()}
  }
  updateOutline(hover);
 }catch(e){A.warn(e)}
}
A.redraw=()=>{if(!raf)raf=requestAnimationFrame(paint)};
function editView(){
 if(clean||original||mini){clean=false;original=false;mini=false;layout();A.redraw()}
}
A.leavePreviewModes=editView;
A.refresh=(keep=false)=>{
 if(!A.s)return;
 A.directPose?.sync();
 $('canvas-tools').querySelector('[data-action=canvas-split]').setAttribute('aria-pressed',String(!!A.s.duel?.enabled));
 C.platformGuide(surface,A.s);
 if(A.worldData?.frames?.has(A.s.background.file))A.worldData.file=A.s.background.file;
 const scroll=$('choices').scrollTop,focus=keep?A.keepFocus($('filter'),$('choices')):null;
 title();A.library();A.inspector(keep);A.track();layout();A.redraw();
 if(keep){focus?.();$('choices').scrollTop=scroll}
};
function saved(msg){$('saved').textContent=msg}
A.flushDraft=async()=>{
 if(!A.s||!version)return;
 clearTimeout(pendingSave);
 await C.draft(C.serialise(A.s,true,A.originalPack||C.pack));saved('草稿已保存');
};
A.useTemplate=id=>{
 if(Object.hasOwn(C.templateById,id))dispatch('apply-template',id);
};
A.autosave=()=>{
 const seq=++version;clearTimeout(pendingSave);saved('保存中…');
 pendingSave=setTimeout(async()=>{
  try{
   const data=C.serialise(A.s,true,A.originalPack||C.pack);await C.draft(data);
   if(seq===version){
    saved('草稿已保存');
    if(location.hash)try{window.history.replaceState(null,'',location.href.split('#')[0])}catch{}
   }
  }catch{if(seq===version)saved('按 Ctrl+S 保存工程')}
 },480);
};
const snap=A.snapshot=()=>({state:copy(A.s),pack:{version:C.pack.version,custom:C.pack.custom},
 // Hints only for deleted objects that cannot keep the current selection.
 selection:A.selection,picks:A.picks.slice(),actor:A.currentActor,fx:A.fx,fxActive:A.fxActive});
function record(prev){
 A.protectStands(A.s);syncAims();C.syncStands(A.s);
 if(prev.pack.version===C.pack.version&&prev.pack.custom===C.pack.custom&&JSON.stringify(prev.state)===JSON.stringify(A.s))return false;
 undo.push(prev);redo.length=0;
 if(undo.length>60)undo.shift();
 C.releaseUnused([A.s,...undo.map(r=>r.state),...A.bufferStates()]);
 A.autosave();return true;
}
function commit(prev,keep=true){
 record(prev);editView();A.refresh(keep);
}
A.finishGesture=before=>commit(before,true);
A.finishTrace=before=>{if(record(before))title()};
A.commitPack=before=>{A.sceneThumbs.clear();commit(before)};
A.change=(fn,keep=true)=>{
 const before=snap();
 try{fn();commit(before,keep)}
 catch(e){A.s=before.state;throw e}
};
function setStep(key){
 if(key!==A.step){A.category='';A.query='';A.page=48}
 A.step=key;
}
function select(uid,changeStep=true){
 pickAim();A.stopMask();
 const before=A.selection;
 A.picks=[];A.selection=uid;A.right='object';
 const sel=A.selected();
 if(sel.kind==='actor'){
  A.currentActor=sel.obj.id;if(changeStep)setStep('actors');
 }else if(sel.kind==='army'){
  if(changeStep)setStep('actors');
 }else if(sel.kind==='label'){
  if(changeStep){
   if(C.byLabel[sel.obj.id]?.type==='mob'){setStep('actors');A.tab='mob'}
   else{setStep('elements');A.elementMode=C.isParticle(sel.obj)?'particle':C.isSpatial(sel.obj)?'3d':'2d'}
  }
 }else{
  A.selection='bg';if(changeStep)setStep('backgrounds');
 }
 if(before!==A.selection){A.joint='head';A.category=''}
}
A.selectObject=select;
function fold(which){page.dataset.fold=which}
function goto(step,tab){
 editView();A.right='object';
 setStep(step);A.query='';A.category='';A.page=48;
 if(step==='backgrounds')select('bg',false);
 if(step==='actors'){
  if(tab)A.tab=tab;
  if(!tab&&A.tab==='mob')A.tab='skin';
  if(tab==='gear'&&A.actor()?.[A.hand]==='none'){
   const other=A.hand==='left'?'right':'left';
   if(A.actor()[other]!=='none')A.hand=other;
  }
  if(A.tab!=='mob')select(A.actor()?.id||'army',false);
 }
 if(step==='templates')select(A.actor()?.id||'bg',false);
 fold('library');page.classList.remove('no-left');A.refresh(false);
}
function defaults(keepTool=false){
 pickAim();A.picks=[];if(!keepTool)A.canvasStand.off();A.layerOrder.stop();A.directPose?.off2D();
 A.query='';A.category='';A.fx=A.s.fx[0]?.uid||'';A.effectType='glow';A.tab='skin';
 A.fxActive=false;A.directPick=false;A.hand='right';A.armyTab='shape';A.trimPart='all';A.currentActor=A.s.actors[0]?.id||'';A.selection=A.currentActor||'bg';A.right='object';A.step='templates';A.joint='head';A.page=48;
 zoom=1;offset=[0,0];original=clean=mini=false;fold('library');
}
A.replace=async(state,save=false,prior=null)=>{
 if(replacing)return;
 replacing=true;
 const old=prior||(A.s?snap():null);
 try{
  const [bg]=await Promise.all([C.loadBackdrop(state),C.prepareActors(state)]);
  A.s=state;A.background=bg;defaults();
  if(old&&save)record(old);
  A.cancelComparison();original=false;
  A.refresh();
 }finally{replacing=false}
};
function restoreContext(previous,last){
 const s=A.s,exists=id=>id==='bg'||id==='army'||s.actors.some(a=>a.id===id)||s.labels.some(a=>a.uid===id);
 const fallback=exists(last.selection)?last.selection:s.actors[0]?.id||'bg';
 if(!exists(A.selection)){
  A.selection=fallback;A.picks=(last.picks||[]).filter(exists);
  A.stopMask();pickAim();A.layerOrder.stop();
 }else A.picks=A.picks.filter(exists);
 const actor=s.actors.find(a=>a.id===A.selection)||s.actors.find(a=>a.id===A.currentActor)
  ||s.actors.find(a=>a.id===last.actor)||s.actors[0];
 A.currentActor=actor?.id||'';
 if(A.aimPick&&(actor?.id!==A.aimPick||actor?.facing!=='point'))pickAim();
 if(A.maskTool?.mode==='edit'&&!A.selected().obj.mask)A.stopMask();
 if(A.fxActive&&!s.fx.some(f=>f.uid===A.fx)||!A.fxActive&&last.fxActive&&!previous.fx.some(f=>f.uid===last.fx)){
  A.fx=last.fx;A.fxActive=!!last.fxActive;
 }
 if(!s.fx.some(f=>f.uid===A.fx)){A.fx=s.fx[0]?.uid||'';A.fxActive=false}
 // Rebind disclosure memory to the replacement data, only for matching IDs.
 A.rebindPanels(previous,s);
}
async function history(back){
 if(replacing)return;
 const src=back?undo:redo,target=back?redo:undo,last=src.at(-1);
 if(!last)return;
 replacing=true;
 const prev=snap(),swap=prev.pack.version!==last.pack.version||prev.pack.custom!==last.pack.custom;
 try{
  if(swap){await C.selectPack(last.pack.version,last.pack.custom);A.sceneThumbs.clear()}
  const [bg]=await Promise.all([C.loadBackdrop(last.state),C.prepareActors(last.state)]);
  target.push(prev);src.pop();
  const previous=A.s,selected=A.selection;
  const keep=A.keepDesk($('properties'),$('filter'),$('choices'),$('track'));
  A.s=last.state;A.background=bg;restoreContext(previous,last);
  A.cancelComparison();original=false;
  A.refresh(true);
  if(selected===A.selection)keep();
  A.autosave();
 }catch(e){
  if(swap){await C.selectPack(prev.pack.version,prev.pack.custom);await C.prepareActors(prev.state)}
  throw e;
 }finally{replacing=false}
}
function position(a,i,p){
 delete A.s.background.keptFeet?.[a.id];
 const [x,y,size,yaw]=p.stands[i]||p.stands[0];
 Object.assign(a,{x,y,size,yaw,onPillar:!!p.clip&&i===0});
}
function align(p){
 const s=A.s;
 delete s.background.keptFeet;
 let i=0,hidden=0;
 for(const a of s.actors){
  if(!a.visible&&!a.overflow)continue;
  if(p.stands[i]){
   position(a,i,p);a.visible=true;delete a.overflow;
  }else{a.visible=false;a.overflow=true;a.onPillar=false;hidden++}
  i++;
 }
 if(p.army&&s.army.show){
  const {x,y,bottom,top}=C.newCrowd(p);
  Object.assign(s.army,{x,y,bottom,top});
 }
 if(p.light)s.light.tint=p.light;
 return hidden;
}
function placeInFrame(which,resetCrop=false){
 const s=A.s,b=s.background,p=C.framedPlate(b);
 if(!p)return;
 const all=which==='all',index=all?0:Number(which);
 const selected=p.stands[index]||p.stands[0];
 const outside=all?p.stands.slice(0,Math.max(1,s.actors.filter(a=>a.visible||a.overflow).length)).some(pt=>!C.availableStand(pt)):!C.availableStand(selected);
 if(outside&&!resetCrop){
  A.modal('这个站位已在画面外',A.note('背景放大或移动后，推荐的落脚点被裁掉了。可以恢复完整取景并重新摆放，皮肤和装备会保留。'),
   btn('close','保留取景')+btn('fit-stand','还原取景并摆放','focus',which,'primary'),390);
  return;
 }
 A.close();
 let hidden=0;
 A.change(()=>{
  if(resetCrop)Object.assign(b,{zoom:100,dx:0,dy:0});
  const view=C.framedPlate(b);
  if(all)hidden=align(view);
  else{
   const actor=A.actor();
   position(actor,index,view);actor.visible=true;delete actor.overflow;
  }
 });
 if(hidden)A.toast('已隐藏 '+hidden+' 个多余人物，换到有更多站位的背景可重排找回');
}
function dragStands(actor,x,y,disable){
 const overlay=$('footprints'),p=C.framedPlate(A.s.background);
 if(disable||!actor?.pose){overlay.hidden=true;return null}
 const bases=new Map();
 for(const q of A.frame.boxes)if(q.platform){
  const d=A.s.labels.find(d=>d.uid===q.uid);
  if(d&&!d.bind&&!d.canvasLocked&&!C.maskedAt(d.mask,...q.stand))bases.set(q.stand,d);
 }
 const visible=[...bases.keys(),...(p?.stands||[])].filter(pt=>bases.has(pt)?
  pt[0]>=0&&pt[0]<=1280&&pt[1]>=0&&pt[1]<=720:C.availableStand(pt)
 ).filter(([u,v])=>!A.s.actors.some(a=>a!==actor&&a.visible&&Math.hypot(a.x-u,a.y-v)<22));
 let nearest=null,radius=Math.min(42,13*1280/surface.clientWidth);
 for(const pt of visible){
  const d=Math.hypot(x-pt[0],y-pt[1]);
  if(nearest&&bases.has(nearest)&&!bases.has(pt))continue;
  if(d<radius){nearest=pt;radius=d}
 }
 const html=visible.map(pt=>`<i class="${bases.has(pt)?'platform ':''}${pt===nearest?'on':''}" style="left:${pt[0]/12.8}%;top:${pt[1]/7.2}%"></i>`).join('');
 if(overlay.dataset.markers!==html){overlay.innerHTML=html;overlay.dataset.markers=html}
 overlay.hidden=!visible.length;
 const platform=bases.get(nearest);
 if(!overlay.hidden)$('cursor-tip').textContent=platform?'松手站上平台 · Alt 取消吸附':nearest?'已吸附脚底 · Alt 可自由移动':'对准圆点吸附脚底';
 return nearest?{pt:nearest,platform}:null;
}
A.setBackground=async(image,info,preserve=false,prior=null,syncLight=null,additions=[],draft=null,desk=null)=>{
 const id=typeof image==='string'?image:await C.registerImage(image.toDataURL('image/png'));
 const before=prior||snap(),s=draft||A.s;
 A.s=s;
 if(s.duel&&!draft)s.duel.paintBackground=false;
 s.background={...C.backdropDefaults(),...C.backdropTone(s.background),...info,file:id,keptFeet:draft&&s.ref!==before.state.ref?{}:C.keepFeet(s,A.frame)};
 A.background=C.images.get(id);
 if(additions.length)s.actors.push(...additions);
 C.applyStands(s,preserve);
 if(syncLight)Object.assign(s.light,syncLight);
 if(!preserve){
  if(desk?.ids.length){
   A.setPicks(desk.ids,true);
   if(A.selected().kind==='actor'&&A.tab==='mob')A.tab='skin';
  }else{setStep('backgrounds');select('bg',false)}
  if(['scene','world'].includes(info.kind))A.bgGroup='scenes';
 }
 commit(before,preserve);return s.background;
};
async function backdrop(ref){
 if(!C.plateByRef[ref]||A.s.background.kind==='plate'&&A.s.background.ref===ref)return;
 A.busy('准备背景…');
 try{
  const im=await C.loadPlate(ref),s=A.s,before=snap();
  if(s.duel)s.duel.paintBackground=false;
  s.background={kind:'plate',ref,...C.backdropDefaults(ref),...C.backdropTone(s.background),keptFeet:C.keepFeet(s,A.frame)};A.background=im;
  select('bg',false);commit(before);
  A.toast('仅替换了背景，人物和元素位置已保留');
 }finally{A.busy('')}
}
function next(){
 const ix=A.steps.findIndex(k=>k[0]===A.step);
 if(A.right==='look')return A.dialogActions.export();
 if(ix<3)goto(A.steps[ix+1][0]);else look();
}
function look(){
 pickAim();
 editView();A.right='look';page.classList.remove('no-right');fold('properties');
 A.fxActive=false;A.showGuides=true;A.inspector();title();A.redraw();$('advance').innerHTML=btn('export','导出封面','export');
}
A.addCharacter=(name,put)=>addActor(false,{name,put});
function addActor(clone=false,character=null){
 const s=A.s,src=A.actor(),index=s.actors.length;
 if(index>=32)throw Error('单独编辑的人物最多 32 个，更多角色可用人群队列');
 A.change(()=>{
  const a=clone&&src?copy(src):C.blankActor();
  delete a.lane;delete a.canvasLocked;
  a.id='actor-'+C.uid();a.name=index?(clone?src.name+' 副本':'人物 '+(index+1)):'主角';a.visible=true;
  const p=C.framedPlate(s.background);
  if(!clone&&p?.stands[index]&&C.availableStand(p.stands[index]))position(a,index,p);
  else if(clone&&src){a.x=C.clamp(src.x+75,20,1260);a.y=C.clamp(src.y+16,64,704)}
  else{a.x=index?C.clamp(790+index%3*142,200,1070):590;a.size=421;a.y=642}
  if(character){a.name=character.name;character.put(a)}
  s.actors.push(a);select(a.id);A.tab='skin';
 },false);fold('library');
}
A.addLabel=layer=>{
 if(A.s.labels.length>=120)throw Error('当前封面最多放 120 个元素');
 A.change(()=>{
  if(layer.id==='platform'&&layer.bind){
   for(const other of A.s.labels)if(other.id==='platform'&&other.bind===layer.bind)C.freePlatform(other,A.s);
   delete A.s.background.keptFeet?.[layer.bind];
  }
  const inMobs=A.step==='actors'&&A.tab==='mob'&&C.byLabel[layer.id]?.type==='mob';
  A.s.labels.push(layer);
  if(!inMobs){setStep('elements');A.elementMode=C.isParticle(layer)?'particle':C.isSpatial(layer)?'3d':'2d'}
  select(layer.uid,false);
 },false);
 page.classList.remove('no-right');fold('properties');
};
function label(id,bind=false,extra={}){
 const f=C.byLabel[id];if(!f)return;
 if(f.type==='mob'&&!C.mobAvailable(id)){A.toast('该生物需要 Vanilla 26.2 或更新版本',true);return}
 const layer=C.labelLayer(id,extra);
 if(id==='first-person'){
  A.copyPovSkin(layer,A.actor());C.povHome(layer,A.s);
 }else if(id==='aim-ring')A.aimAtActor(layer);
 if(id==='platform'){
  A.showGuides=true;
  const a=A.actor();
  if(a?.visible){
   Object.assign(layer,{bind:a.id,x:0,y:0,width:Math.round(C.clamp(a.size*1.19,170,2000)),flip:a.x>640});
   const block=C.plateByRef[A.s.background.ref]?.block;
   if(block)layer.block=block;
  }
 }
 if(f.type==='bar'){layer.y=120;if(layer.behind)layer.y=207;if(layer.rows>=5)layer.y=300}
 if(f.type==='heart'||f.type==='sample'){layer.x=995;layer.y=132}
 if(f.type==='callout'){layer.x=917;layer.y=354}
 if(f.type==='arrow'){layer.x=808;layer.y=222}
 if(f.type==='name'&&A.actor()&&(bind||['rank','player','ht','level'].includes(id))){
  const a=A.actor(),head=A.frame?.anchors.get(a.id)?.head;
  if(head&&head[1]>57&&head[1]<670){
   layer.width=Math.max(110,Math.min(layer.width,a.size*.52));
   layer.bind=a.id;layer.x=0;layer.y=-Math.min(head[1]*.5,layer.width*(id==='rank'?.27:.16));
  }
 }
 if(bind&&A.actor())layer.text=A.actor().player||'Player';
 A.addLabel(layer);
 A.rememberElement(id==='resource-icon'?layer.resource:id);
}
A.placeLabel=label;
function deleteObject(){
 const {kind}=A.selected(),s=A.s;
 if(kind==='bg')return;
 const keys=kind==='army'?['army']:A.chosen();
 const ids=new Set(keys.filter(k=>!A.positionLocked(k)));
 if(!ids.size){A.toast(A.pinned(A.selection)?'3D 站位已锁定，请先移回 2D':'请先按 L 解锁，再删除');return}
 A.change(()=>{
  for(const label of s.labels)if(ids.has(label.bind)&&!ids.has(label.uid)){
   if(label.id==='platform'){C.freePlatform(label,s);continue}
   const point=C.resolvedLabel(label,A.frame.anchors);
   Object.assign(label,{x:point?.x??640,y:point?.y??120,bind:''});
  }
  for(const l of s.labels)if(C.isParticle(l)&&(ids.has(l.particleFrom)||ids.has(l.particleTo)))C.releaseParticle(l,A.frame?.anchors);
  for(const f of s.fx)if(ids.has(f.bind)||ids.has(f.pair))C.releaseFx(f,A.frame?.anchors);
  for(const key of ids)delete s.background.keptFeet?.[key];
  s.actors=s.actors.filter(a=>!ids.has(a.id));s.labels=s.labels.filter(d=>!ids.has(d.uid));
  if(ids.has('army'))s.army.show=false;
  if(ids.has(A.currentActor))A.currentActor=s.actors[0]?.id||'';
  const kept=keys.filter(k=>!ids.has(k));
  if(kept.length)A.setPicks(kept);else select(A.actor()?.id||'bg',false);
 },false);
}
function reset(){
 if(A.many()){A.toast('请单独选择需要重置的对象');return}
 A.change(()=>{
  const s=A.s,{kind,obj}=A.selected(),base=C.template(s.variant||s.ref);
  if(A.right!=='look')delete obj.mask;
  if(A.right==='look'){s.light=base.light;s.fx=base.fx;A.fxActive=false;A.fx=s.fx[0]?.uid||''}
  else if(kind==='actor'){
   const a=base.actors.find(a=>a.id===obj.id)||C.blankActor(obj.id,obj.name,obj.skin);
   s.actors[s.actors.indexOf(obj)]={...a,name:obj.name,skin:obj.skin,player:obj.player,slim:obj.slim};
  }else if(kind==='army')s.army=s.ref?base.army:C.newCrowd(C.plateByRef[s.background.ref]);
  else if(kind==='label'&&obj.id==='platform'){
   delete obj.blockScale;Object.assign(obj,C.platformDefaults,{x:obj.bind?0:640,y:obj.bind?0:586,angle:0,flip:false,opacity:100});
  }
  else if(kind==='label'&&obj.id!=='file'){
   delete obj.titleOverlap;
   Object.assign(obj,C.labelLayer(obj.id,{uid:obj.uid}));
   if(obj.id==='first-person')C.povHome(obj,s);
  }
  else if(kind==='label')Object.assign(obj,{width:400,x:640,y:360,angle:0,flip:false,opacity:100,bind:''});
  else if(kind==='bg'&&s.ref&&s.background.ref===base.background.ref){s.background=base.background;if(base.duel)s.duel=base.duel}
  else{
   delete s.background.snow;
   Object.assign(s.background,C.backdropDefaults(s.background.kind==='plate'?s.background.ref:''));
  }
 },false);
}
const changeOrder=dir=>A.layerOrder.step(dir)||A.change(()=>{
 const items=A.s.labels,index=items.findIndex(e=>e.uid===A.selection),to=index+dir;
 if(index>=0&&to>=0&&to<items.length)[items[index],items[to]]=[items[to],items[index]];
});
const setZoom=k=>{mini=false;zoom=C.clamp(k,.5,3);layout();title();updateOutline(hover)};
const actions={...A.lookActions,...A.findActions,...A.layoutActions,...A.modActions,...A.workshopActions,...A.characterActions,...A.poseStudioActions,...A.ideaActions,...A.advancedActions,...A.vaultActions,...A.desktopActions,...A.modelActions,...A.capeActions,...A.personalPoseActions,...A.outputActions,...A.variantActions,...A.referenceActions,...A.updateActions,...A.duelActions,...A.dialogActions,...A.viewActions,...A.maskActions,
 ...A.headActions,...A.povActions,
 'trace-layer':()=>{if(!A.space)editView();A.traceLayer.toggle()},
 'title-overlap':()=>{
  editView();
  const title=A.s.labels.find(d=>d.uid===A.selection&&C.byLabel[d.id]?.type==='title')||
   A.s.labels.findLast(d=>d.visible&&C.byLabel[d.id]?.type==='title');
  if(title)select(title.uid);
  else label('font-hours',false,{text:'BOSS',width:900,y:366});
  page.classList.remove('no-right');fold('properties');A.refresh(false);
  const field=$('properties').querySelector('[data-field="o.titleOverlap"]');
  if(field){
   field.closest('details').open=true;field.scrollIntoView({block:'nearest'});field.focus();
  }
 },
 'bg-tones':()=>{
  editView();select('bg');page.classList.remove('no-right');fold('properties');A.refresh(false);
  const panel=$('properties').querySelector('[data-id="背景滤镜"]');
  if(panel){panel.open=true;panel.scrollIntoView({block:'nearest'})}
 },
 'bg-tone':key=>A.change(()=>{
  const b=A.s.background;
  if(key==='off')b.toneAmount=0;
  else{b.toneColor=C.backdropTones[key][1];if(!b.toneAmount)b.toneAmount=b.toneMode==='solid'?56:88}
 }),
 'attached-particle':A.addAttachedParticle,
 'canvas-select':()=>{editView();A.canvasStand.off();A.directPose.off2D();A.refresh(true);stage.focus({preventScroll:true})},
 'canvas-stand':()=>{editView();A.canvasStand.toggle();if(A.canvasStand.active()){page.classList.remove('no-right');fold('properties')}},
 'stand-mode':key=>A.canvasStand.mode(key),
 'layer-order':key=>{editView();A.layerOrder.set(key)},
 'sample-depth':()=>{editView();A.layerOrder.start()},
 'canvas-split':()=>{editView();page.classList.remove('no-right');fold('properties');A.openSplit()},
 'edit-gui':()=>A.editGameUI(),
 'canvas-pose':()=>{editView();if(A.mobTarget())return A.mobStudio();A.directPose.toggle2D()},
 'open-looks':()=>A.openLooks(),
 'pixel-open':()=>A.pixels(), 'pixel-edit':()=>A.pixels(A.selected().obj),
 'copy-layers':()=>A.copyLayers(),'paste-layers':()=>A.pasteLayers(),
 'align-picks':key=>A.alignPicks(key),'clear-picks':()=>{A.setPicks([]);A.refresh(true)},
 unpick:key=>A.togglePick(key),
 templates:()=>goto('templates'),elements:()=>goto('elements'),skin:()=>goto('actors','skin'),gear:()=>goto('actors','gear'),action:()=>goto('actors','pose'),step:goto,next,look,reset,
 library:()=>fold('library'),properties:()=>{A.right='object';fold('properties');A.inspector()},
 'fold-left':()=>page.classList.toggle('no-left'),'fold-right':()=>page.classList.toggle('no-right'),
 object:()=>{A.right='object';A.inspector();A.library();title();A.redraw()},
 undo:()=>history(true),redo:()=>history(false),
 compare:async()=>{
  if(original){original=false;A.cancelComparison()}
  else{
   if(A.compareBusy)return;
   A.compareBusy=true;$('compare').disabled=true;notice('正在读取原封面…');
   try{original=await A.showOriginal()}finally{A.compareBusy=false}
  }
  clean=false;mini=false;hover=null;reveal.value='0';layout();title();A.redraw()
 },
 'split-reference':()=>{reveal.value=Number(reveal.value)?'0':'50';showComparison();reveal.focus({preventScroll:true})},
 mini:()=>{mini=!mini;hover=null;layout();title();A.redraw()},
 'composition-guide':A.compositionMenu,
 grid:()=>{grid=!grid;layout()},clean:()=>{clean=!clean;original=false;hover=null;layout();title();A.redraw()},
 fit:()=>setZoom(1),'zoom-in':()=>setZoom(zoom+.25),'zoom-out':()=>setZoom(zoom-.25),
 maximize:()=>document.body.classList.toggle('focus'),
 'template-group':id=>{A.category=id;A.library();$('choices').scrollTop=0},
 'structure':id=>A.openBuilding(id),
 'apply-template':async ref=>{
  A.busy('套用模板…');
  const {category,query}=A,scroll=$('choices').scrollTop,keep=A.step==='templates';
  try{
   const next=C.template(ref),kept=A.retainSkin(next);
   for(const key of ['platformRatio','cropPosition','renderWidth'])if(A.s[key]!=null)next[key]=A.s[key];
   await C.preferLocalModels(next);
   const mode=A.templateMode;
   const merged=C.applyForeground(A.s,next,mode);
   if(A.s.trace)merged.trace=structuredClone(A.s.trace);
   A.legacyRef='';await A.replace(merged,true);
   if(keep){A.category=category;A.query=query;A.library();$('choices').scrollTop=scroll}
   A.toast((mode==='add'?'已叠加前景':mode==='keep'?'已保留背景，套用':'已套用')+'「'+next.name+'」'+(kept?' · 已沿用主角皮肤':'')+' · 可撤销')}finally{A.busy('')}
 },
 'bg-group':val=>{A.bgGroup=val;A.query='';A.category='';A.library()},
 backdrop,scene:A.useScene,
 'align-all':()=>placeInFrame('all'),
 'fit-stand':which=>placeInFrame(which,true),
 'actor-tab':val=>goto('actors',val),
 'add-mob':id=>label(id),
 'element-mode':val=>{A.elementMode=val;A.query='';A.category='';A.page=48;A.library()},
 'release-object':()=>A.change(()=>{
  const v=A.s.background.view;
  if(v?.stage)v.stage=v.stage.filter(p=>p.id!==A.selection);
 }),
 'pick-skin':k=>A.pickPlayerSkin(A.currentPlayer(),{skin:k,player:'',slim:C.skinSlim(k),outer:true},C.skinStyles.find(d=>d.id===k)?.name),
 'active-hand':side=>{A.hand=side;A.inspector();updateOutline(null);fold('properties')},
 'swap-hands':()=>{
  const actor=A.currentPlayer(),stage=A.space;
  if(!actor||(stage?stage.staging.ids().length>1||stage.staging.team():A.many()||A.selected().obj!==actor)){
   A.toast('请先选中一位玩家');return;
  }
  if(actor.left==='none'&&actor.right==='none'){A.toast('双手都是空的');return}
  A.editPlayer(actor,a=>{C.swapHands(a);A.followSwappedHand(a)});
 },
 'item-volume':side=>A.editPlayer(A.currentPlayer(),a=>C.itemLook(a,side,true)),
 'item-vanilla':side=>A.editPlayer(A.currentPlayer(),a=>C.itemLook(a,side,false)),
 'reset-hand':side=>A.editPlayer(A.currentPlayer(),a=>{
  const h=C.fitHand(a,side);
  Object.assign(h,{depth:100,profileWidth:100,shieldHeight:100,crest:100,edgeLight:0,facet:0,tip:0});
 }),
 'trim-style':id=>A.editPlayer(A.currentPlayer(),a=>C.setTrim(a,A.activeTrimPart(),'trim',id)),
 'trim-material':id=>A.editPlayer(A.currentPlayer(),a=>C.setTrim(a,A.activeTrimPart(),'trimColor',id)),
 'trim-follow':()=>A.editPlayer(A.currentPlayer(),a=>Object.assign(a.trims[A.activeTrimPart()],{trim:'inherit',trimColor:'inherit'})),
 'trim-reset':()=>A.editPlayer(A.currentPlayer(),a=>{for(const part of Object.values(a.trims))Object.assign(part,{trim:'inherit',trimColor:'inherit',glint:'inherit'})}),
 'actor-facing':()=>A.change(()=>{
  const a=A.actor();pickAim();
  if(a.facing==='point'){a.facing='fixed';return}
  C.beginActorAim(a);a.visible=true;A.showGuides=true;A.directPick=true;pickAim(true);
  A.toast('在画布上点选朝向目标，或拖动橙色靶心');
 }),
 'pick-aim':()=>{A.showGuides=true;A.directPick=true;pickAim(true);editView();A.redraw()},
 turn:yaw=>A.change(()=>{pickAim();Object.assign(A.actor(),{yaw:Number(yaw),facing:'fixed'})}),
 plant:()=>A.change(()=>{C.plantFeet(A.actor());A.actor().rotation=0}),
 mirror:()=>A.change(()=>C.mirrorActor(A.actor())),
 'add-actor':()=>addActor(),
 'joint-reset':()=>A.change(()=>{
  const a=A.actor();delete a.angles[A.joint];
  if(['ra','la'].includes(A.joint))Object.assign(a.hands[A.joint==='ra'?'right':'left'],{twist:0,armWidth:100});
 }),
 pose:id=>A.editPlayer(A.currentPlayer(),a=>{C.changePose(a,id,true);if(!A.space)a.visible=true}),
 suit:key=>A.editPlayer(A.currentPlayer(),a=>a.armor=C.armorSet(key)),
 settle:()=>placeInFrame(String(Math.max(0,A.s.actors.indexOf(A.actor())))),
 put:val=>placeInFrame(val),
 army:()=>{
  if(!A.s.army.show)A.change(()=>{A.s.army.show=true;select('army')},false);
  else{select('army');A.refresh(false)}
  page.classList.remove('no-right');fold('properties');
 },
 shape:shape=>A.change(()=>{C.setFormation(A.s.army,shape);A.showGuides=true},false),
 'army-tab':key=>{A.armyTab=key;A.refresh(false);fold('library')},
 'army-action':key=>A.change(()=>Object.assign(A.s.army,{pose:key,angles:{},offsets:copy(C.poseById[key].offsets||{}),show:true})),
 'army-skin':()=>{if(A.actor())A.change(()=>Object.assign(A.s.army,{skin:A.actor().skin,skins:[A.actor().skin],show:true}))},
 'army-pose':()=>{if(A.actor())A.change(()=>{
  const {pose,angles,offsets,mirror}=A.actor();
  Object.assign(A.s.army,{pose,angles:copy(angles),offsets:copy(offsets||{}),mirror,show:true});
 })},
 'army-mirror':()=>A.change(()=>A.s.army.mirror=!A.s.army.mirror),
 'army-mix':()=>A.change(()=>{
  const pool=[...new Set([...A.s.actors.map(a=>a.skin),'steve','alex','kai','sunny','noor'])];
  A.s.army.skins=pool.slice(0,24);A.s.army.skin=pool[0];A.s.army.show=true;
 }),
 'army-pick':key=>A.change(()=>{
  const v=A.s.army,skins=new Set(v.skins);
  if(skins.has(key)){if(skins.size===1)return;skins.delete(key)}
  else if(skins.size<24)skins.add(key);
  else{A.toast('每组最多 24 种皮肤，先取消一种再添加');return}
  v.skins=[...skins];v.skin=v.skins[0];v.show=true;
 }),
 'army-random':()=>A.change(()=>A.s.army.seed=1+Math.floor(99998*Math.random())),
 facing:key=>A.change(()=>{
  const v=A.s.army;
  if(key==='actor'){
   const a=A.s.actors.find(a=>a.id===v.targetId&&a.visible)||A.s.actors.find(a=>a.visible);
   if(!a){A.toast('请先显示一个人物，也可以拖动目标点');key='point'}
   else v.targetId=a.id;
  }
  v.facing=key;v.show=true;A.showGuides=true;
 }),
 'focus-hero':()=>A.change(()=>{
  const actor=A.s.actors.find(a=>a.id==='hero'&&a.visible)||A.s.actors.find(a=>a.visible);
  if(!actor){A.toast('先显示一名人物');return}
  Object.assign(A.s.army,{targetId:actor.id,facing:'actor',show:true});A.showGuides=true;
 }),
 'center-target':()=>A.change(()=>{
  Object.assign(A.s.army,{targetX:640,targetY:566,facing:'point',show:true});A.showGuides=true;
 }),
 nameplate:()=>label('player',true),
 label:id=>label(id),
 'platform-block':key=>{
  if(A.selected().obj?.id!=='platform'||!C.platformBlocks.includes(key))return;
  if($('modal').open)A.close();
  A.change(()=>{const d=A.selected().obj;d.block=key;delete d.file});
 },
 'platform-more':()=>{
  const d=A.selected().obj,blocks=C.platformBlocks.filter(k=>C.handBlock('block/'+k));
  A.modal('选择平台材质 · '+blocks.length+' 种',A.groupTiles(blocks.map(k=>A.card('platform-block',k,A.thumb('platform-block',k,185,105),C.resourceName('block/'+k),!d.file&&d.block===k))),btn('close','取消'),826);
  A.previews($('modal-body'));
 },
 'platform-center':()=>A.change(()=>{A.showGuides=true;C.movePlatformStand(A.selected().obj,A.s,.5,.5)}),
 'platform-free':()=>A.change(()=>C.freePlatform(A.selected().obj,A.s)),
 'platform-place':()=>A.change(()=>{
  const d=A.selected().obj;
  if(!A.actor()){
   const a=C.blankActor('hero','主角');A.s.actors.push(a);A.currentActor=a.id;
  }
  C.linkPlatform(d,A.s,A.actor().id);A.showGuides=true;
 }),
 'platform-size':key=>A.change(()=>{
  const d=A.selected().obj;
  C.resizePlatform(d,...(key==='swap'?[d.depth,d.span]:key.split('x').map(Number)));
 }),
 'platform-step':key=>A.change(()=>{
  const d=A.selected().obj,delta=key.endsWith('+')?1:-1;
  C.resizePlatform(d,d.span+(key.startsWith('span')?delta:0),d.depth+(key.startsWith('depth')?delta:0));
 }),
 popular:()=>{A.category='';A.query='';A.page=48;A.library()},
 'all-labels':()=>{A.category='*';A.query='';A.page=48;A.library()},
 more:()=>{const top=$('choices').scrollTop;A.page+=48;A.choices();$('choices').scrollTop=top},
 'source-position':()=>A.change(()=>{
  const d=A.selected().obj,a=C.byLabel[d.id].arrow;
  Object.assign(d,{x:a.x+a.w/2,y:a.y+a.h/2,width:a.w+2*(d.border*(d.shadow?4:1)+1),angle:0,flip:false,bind:''});
 }),
 duplicate:()=>{if(A.chosen().length)A.pasteLayers(A.makePacket(A.s,A.chosen(),A.s.background.view?.stage))},
 'move-back':()=>changeOrder(-1),'move-front':()=>changeOrder(1),
 'canvas-lock':id=>{
  const items=A.lockGroup(id),locked=!A.locked(id);
  if(!items.length)return;
  A.change(()=>{for(const v of items)v.canvasLocked=locked});
  A.toast((items.length>1?'人物与站脚平台':'')+(locked?'已锁定画布操作 · L 解锁':'已解除画布锁定'));
 },
 remove:deleteObject,
 toggle:id=>A.change(()=>{
  const s=A.s;
  if(id==='army'){s.army.show=!s.army.show;delete s.army.overflow}
  else{const obj=s.actors.find(a=>a.id===id)||s.labels.find(d=>d.uid===id);if(obj){obj.visible=!obj.visible;delete obj.overflow}}
 }),
 select:id=>{editView();select(id);A.refresh(false);fold('properties')},
 guides:()=>{A.showGuides=!A.showGuides;updateOutline(hover)},
 'source-mode':mode=>A.change(()=>{A.modeLight(mode);A.showGuides=true;A.fxActive=false}),
 'light-home':()=>A.change(()=>{
   const {source,angle,elevation,lightX,lightY,lightZ}=C.template(A.s.variant||A.s.ref).light;
   Object.assign(A.s.light,{source,angle,elevation,lightX,lightY,lightZ});A.showGuides=true;A.fxActive=false;
 }),
 'light-flip':()=>A.change(()=>{
  const [x,y,z]=A.lightPin();A.placeLight(x,y,z?-z:-320);A.showGuides=true;A.fxActive=false;
 }),
 lighting:id=>A.change(()=>{Object.assign(A.s.light,C.lightPresets.find(p=>p.id===id),{source:'sun'});A.showGuides=true;A.fxActive=false}),
 'fx-set':id=>{A.effectType=id;A.inspector(true)},
 'mirror-fx':axis=>A.change(()=>{
  const layer=A.s.fx.find(f=>f.uid===A.fx),key=axis==='flipY'?'flipY':'flip';
  if(layer){layer[key]=!layer[key];A.fxActive=true}
 }),
 'select-fx':id=>{A.fx=id;A.fxActive=true;A.showGuides=true;A.inspector(true);A.redraw()},
 'remove-fx':id=>A.change(()=>{A.s.fx=A.s.fx.filter(f=>f.uid!==id);if(A.fx===id){A.fx=A.s.fx.at(-1)?.uid||'';A.fxActive=false}}),
 'toggle-fx':id=>A.change(()=>{const fx=A.s.fx.find(f=>f.uid===id);fx.visible=!fx.visible}),
 fx:id=>{
  if(A.s.fx.length>=C.effectLimit)throw Error('最多叠加 '+C.effectLimit+' 个效果');
  A.change(()=>{const v=C.fxLayer(id,{opacity:C.fxById[id].family==='glow'?56:68});A.s.fx.push(v);A.fx=v.uid;A.fxActive=true;A.showGuides=true},true);
  $('properties').querySelector('[data-field="f.color"]')?.scrollIntoView({block:'nearest'});
 }
};

let fieldEdit=null;
function completeEdit(){
 if(!fieldEdit)return;
 const {snap:before,key,live}=fieldEdit;fieldEdit=null;
 if(live)A.redraw();
 const modified=record(before);
 if(!modified)return;
 title();A.track();
 if(!/^(?:o\.(?:text|span|depth)|a\.name)$/.test(key))A.inspector(true);
 if(/^(?:a\.(?:slim|outer|armor|trim|trimColor|glint|shield|name)|g\.(?:pose|skin|armor|trim|shield|item|left|shape|glint|mirror))/.test(key))A.library();
 if(key.startsWith('joint.')||key.startsWith('a.'))A.previews($('choices'));
 if(key==='a.name')$('properties').querySelector('.object-head b').textContent=A.actor().name;
}
A.canOpenProject=()=>A.s&&!A.space&&!replacing&&!drag&&!document.querySelector('dialog[open]')&&$('busy').hidden;
A.finishEdit=completeEdit;
A.run=dispatch;
function dispatch(action,arg=''){
 try{
  completeEdit();
  const handler=actions[action];if(!handler)return;
  if(action==='find-tool'){handler(arg);return}
  if(action==='undo'||action==='redo'){handler().catch(A.warn);return}
  if(action!=='sample-depth')A.layerOrder.stop();
  if(action.startsWith('mask-')){editView();pickAim();fold('properties')}
  else if(!['zoom-in','zoom-out','fit','maximize','guides','properties','fold-left','fold-right'].includes(action)){
   if(A.maskTool){A.stopMask();A.inspector(true);A.redraw()}
   if(A.aimPick&&action!=='pick-aim'&&action!=='actor-facing')pickAim();
  }
  const result=handler(arg);if(result?.catch)result.catch(A.warn);
 }catch(e){A.warn(e)}
}
document.addEventListener('click',e=>{
 const target=e.target.closest('[data-action]');
 if(!target||target.disabled)return;
 if(target.dataset.action==='select'&&target.closest('#track')&&(e.shiftKey||e.ctrlKey||e.metaKey)&&!['bg','army'].includes(target.dataset.val)){
  completeEdit();A.togglePick(target.dataset.val);return;
 }
 dispatch(target.dataset.action,target.dataset.val||'');
});
function field(el,finishing=false){
 const key=el.dataset.field;if(!key||!A.s||el.disabled)return;
 if(fieldEdit&&fieldEdit.key!==key)completeEdit();
 if(!fieldEdit)fieldEdit={key,snap:snap(),live:el.type==='range'||el.type==='color'};
 const [obj,k]=A.scope(key);if(!obj)return;
 let v=el.type==='checkbox'?el.checked:el.value;
 if(el.type==='range'||el.type==='number'){
  if(el.value===''||!Number.isFinite(+el.value)){
   if(!finishing)return;v=obj[k];
  }
  v=C.clamp(+v,+el.min,+el.max);
  const step=+el.step||1;v=Number((Math.round(v/step)*step).toFixed(3));
  if(finishing)el.value=v;
  A.synchronise(el,v);
 }
 if(el.type==='text')v=v.replace(/[<>]/g,'');
 if(obj?.playerName&&k==='text')obj.width=C.clamp(v.length*43,177,452);
 if(key==='o.style'||key==='o.text')delete obj.aspect;
 if(key==='o.style'&&Object.hasOwn(C.depthRecipes,v))Object.assign(obj,C.titleRecipe(v,obj.text));
 if(key==='a.yaw'){pickAim();A.actor().facing='fixed'}
 if(key==='f.bind'&&obj.bind!==v){
  if(v){
   obj.anchor='center';obj.x=0;obj.y=0;
   delete obj.pair;delete obj.pairAnchor;delete obj.align;
  }else C.releaseFx(obj,A.frame?.anchors);
 }
 if(key==='f.pair'&&obj.pair!==v){
  obj.pairAnchor=v===obj.bind?(obj.anchor==='rightTip'?'right':'rightTip'):obj.anchor;obj.x=0;obj.y=0;
  if(!v){delete obj.align;delete obj.pairAnchor}
 }
 if(key==='o.bind'&&obj.bind!==v&&obj.id==='platform'){
  C.linkPlatform(obj,A.s,v);A.showGuides=true;
 }else if(key==='o.bind'&&obj.bind!==v){
  if(v&&obj.behind&&!obj.occlusion&&A.layerOrder.applies(obj))obj.occlusion={kind:'back'};
  const src=C.resolvedLabel(obj,A.frame.anchors)||obj;
  const point=A.frame.anchors.get(v)?.head||[0,0];
  obj.x=Math.round(src.x-point[0]);obj.y=Math.round(src.y-point[1]);
  if(v&&obj.id==='aim-ring'){obj.x=0;obj.y=0}
  else if(v&&point[1]>45){obj.x=0;obj.y=-Math.round(Math.min(point[1]/2,obj.width*.19+14))}
 }
 if((key==='o.span'||key==='o.depth')&&obj.id==='platform'){
  C.resizePlatform(obj,k==='span'?v:obj.span,k==='depth'?v:obj.depth);
  A.syncPlatformSize(obj);
 }else if(key==='g.shape'){
  C.setFormation(obj,v);A.showGuides=true;
 }else if(key.startsWith('joint.')){
  const a=A.actor(),part=key.split('.')[1];a.angles[part]=[...obj];a.angles[part][k]=v;
 }else if((k==='trim'||k==='trimColor')&&key.startsWith('a.')){
  C.setTrim(A.actor(),obj===A.actor()?'all':key.split('.')[2],k,v);
 }else if(key.startsWith('duel.')&&(k==='center'||k==='angle')){
  C.moveSplit(A.s.duel,C.splitLines(A.s.duel).indexOf(obj),k,v);
  if(finishing||el.type==='range')el.value=obj[k];
  A.synchronise(el,obj[k]);
 }else if(C.isParticle(obj)&&k.startsWith('particle'))C.particleEdit(obj,k,k==='particleTile'?+v:v);
 else obj[k]=v;
 if(key==='o.povSkin')obj.povSlim=C.skinSlim(v);
 if(key==='o.titleOverlap'&&v!=='none'){
  obj.behind=false;delete obj.occlusion;
 }
 if(key==='o.behind'&&v)delete obj.titleOverlap;
 if((key==='b.toneColor'||key==='b.toneMode')&&!obj.toneAmount)obj.toneAmount=obj.toneMode==='solid'?56:88;
 if(['b.zoom','b.dx','b.dy','b.blur'].includes(key))C.applyStands(A.s,true);
 if(obj.id==='platform'&&['width','azimuth','convergence','tilt','rise'].includes(k))delete obj.blockScale;
 if(key.startsWith('a.hands.')){
  const side=key.split('.')[2];
  if(k==='auto'&&v)C.fitHand(A.actor(),side);
  if(['scale','pitch','yaw','roll','x','y','z'].includes(k))obj.auto=false;
 }
 if(key.startsWith('l.')){A.s.light.id='custom';A.fxActive=false}
 if(key.startsWith('f.'))A.fxActive=true;
 if(key==='g.show')delete obj.overflow;
 if(key==='duel.enabled')$('canvas-tools').querySelector('[data-action=canvas-split]').setAttribute('aria-pressed',String(v));
 if(key==='g.pose'){obj.angles={};obj.offsets=copy(C.poseById[obj.pose]?.offsets||{})}
 if(key==='g.skin'){
  if(v==='mixed')obj.skin=obj.skins[0];
  else obj.skins=[v];
 }
 if(key==='o.cols'||key==='o.rows')obj.fill=Math.min(obj.fill,obj.cols*obj.rows);
 if(key==='g.y')obj.y=Math.min(obj.y,obj.top-4);
 if(key==='g.top')obj.top=C.clamp(obj.top,Math.max(0,obj.y+4),Math.min(720,obj.bottom-4));
 if(key==='g.bottom')obj.bottom=Math.max(obj.bottom,obj.top+4);
 if(key==='g.item'||key==='g.left')C.prepareItems([v]).then(()=>{C.resetRigCache();A.redraw()}).catch(A.warn);
 editView();A.redraw();
}
document.addEventListener('input',e=>{
 try{
  const el=e.target;
  if(el.id==='query'){A.query=el.value;A.page=48;A.choices();return}
  if(el.id==='player'&&$('player-suggestion')){
   $('player-suggestion').hidden=!/^@?jaden[ -]?man$/i.test(el.value.trim());return;
  }
  if(el.id==='item-q'){A.updateItemFilter();return}
  if(el.dataset.camera){if(el.value!=='')A.camSlider(el,C.clamp(+el.value,+el.min,+el.max));return}
  if(el.dataset.field)field(el);
 }catch(e){A.warn(e)}
});
document.addEventListener('change',e=>{
 const el=e.target;
 try{
  if(el.dataset.field){field(el,true);completeEdit();return}
  if(el.id==='keep-skin'){A.keepSkin=el.checked;return}
  if(el.dataset.list==='particle-group'){A.particleGroup=el.value;A.page=48;A.choices()}
  if(el.dataset.list==='mob-group'){A.mobGroup=el.value;A.choices()}
  if(el.dataset.list==='category'){A.category=el.value;A.page=48;A.choices()}
  if(el.dataset.list==='trim-part'){A.trimPart=el.value;A.choices()}
  if(el.dataset.list==='joint'){A.joint=el.value;A.inspector(true)}
  if(el.dataset.list==='actor')dispatch('select',el.value);
 }catch(e){A.warn(e)}
});
function xy(event){
 const r=surface.getBoundingClientRect();
 return [(event.clientX-r.x)*1280/r.width,(event.clientY-r.y)*720/r.height];
}
function pickMovable(x,y){
 const locked=A.lockedIds();
 return C.pickAt(locked.size?A.frame.boxes.filter(b=>!locked.has(b.uid)):A.frame.boxes,x,y);
}
function movable(){
 const {obj,kind}=A.selected();
 if(kind==='bg'||kind==='army'||A.positionLocked(A.selection))return null;
 return obj;
}
surface.onpointerdown=event=>{
 if(!A.frame||mini||original||clean||![0,1].includes(event.button)||drag||!event.isPrimary)return;
 stage.focus({preventScroll:true});
 if(event.button===1){drag={pan:true,x:event.clientX,y:event.clientY,ox:offset[0],oy:offset[1]};surface.setPointerCapture(event.pointerId);event.preventDefault();return}
 completeEdit();
 const [x,y]=xy(event),operation=event.target.closest('[data-drag]')?.dataset.drag;
 if(A.layerOrder.sample(x,y,event.shiftKey)){event.preventDefault();return}
 if(A.canvasStand.active()){
  const hit=operation==='world-stand'?{uid:A.selection}:A.canvasStand.hit(x,y);
  event.preventDefault();
  if(!hit){
   if(zoom>1){drag={pan:true,x:event.clientX,y:event.clientY,ox:offset[0],oy:offset[1]};surface.setPointerCapture(event.pointerId)}
   return;
  }
  if(!operation&&(event.shiftKey||event.ctrlKey||event.metaKey)){A.togglePick(hit.uid);return}
  if(!A.chosen().includes(hit.uid)){select(hit.uid);A.directPick=true;A.refresh(false)}
  const gesture=A.canvasStand.begin(hit.uid,x,y);if(!gesture)return;
  drag={before:snap(),stand:gesture,pointer:event.pointerId};
  hover=null;surface.style.cursor='grabbing';surface.setPointerCapture(event.pointerId);return;
 }
 if(!operation&&A.maskClick(x,y)){event.preventDefault();return}
 if(A.aimPick&&!A.locked(A.selection)&&A.aimPick===A.selection&&A.actor()?.facing==='point'){
  pickAim();
  if(!operation){
   A.change(()=>Object.assign(A.actor(),{targetX:Math.round(x),targetY:Math.round(y)}));
   event.preventDefault();return;
  }
 }
 const effect=A.right==='look'&&A.fxActive&&A.s.fx.find(f=>f.uid===A.fx&&f.visible);
 const fx=effect&&C.resolvedFx(effect,A.frame?.anchors);
 if(operation){
  drag=A.startControl(operation,x,y,snap(),event.target.closest('[data-drag]').hasAttribute('data-proxy'));if(!drag)return;
  hover=null;surface.style.cursor='grabbing';
 }else if(fx&&(!A.s.duel?.enabled||!fx.lane||C.laneAt(A.s.duel,x,y)===fx.lane)&&C.pickAt([{x:fx.x,y:fx.y,w:fx.width,h:fx.width/C.fxById[fx.id].ratio,angle:fx.angle}],x,y)){
  drag=A.startControl('slide',x,y,snap());
 }else{
  const hit=pickMovable(x,y);
  const add=event.shiftKey||event.ctrlKey||event.metaKey;
  if(hit&&add){A.togglePick(hit.uid);event.preventDefault();return}
  if(hit&&A.many()&&A.chosen().includes(hit.uid)){
   drag={before:snap(),group:A.moveSet(),startX:x,startY:y};
  }else if(hit){
   const before=snap();select(hit.uid,true);A.directPick=true;
   let target=movable();
   if(!target){hover=null;A.refresh(false);fold('properties');event.preventDefault();return}
   if(hit.platform&&target.bind&&!event.altKey)target=A.s.actors.find(a=>a.id===target.bind)||target;
   drag={before,target,startX:x,startY:y,x:target.x,y:target.y};
   hover=hit.uid;updateOutline(hover);surface.style.cursor='grabbing';
  }else if(zoom>1&&!add)drag={pan:true,x:event.clientX,y:event.clientY,ox:offset[0],oy:offset[1]};
  else{drag={marquee:A.marquee(surface,[x,y]),original:add?A.chosen():[],startX:x,startY:y};hover=null}
 }
 A.snapSetup(drag);
 surface.setPointerCapture(event.pointerId);event.preventDefault();
};
surface.onpointermove=e=>{
 if(!A.frame||mini||original||clean)return;
 const [x,y]=xy(e);
 if(drag&&surface.hasPointerCapture(e.pointerId)){
  if(drag.stand){A.canvasStand.move(drag.stand,x,y);return}
  if(drag.marquee){if(Math.hypot(x-drag.startX,y-drag.startY)>4)drag.marquee.draw(x,y);return}
  if(drag.group){A.translateSet(drag.group,...A.snapMove(drag,x-drag.startX,y-drag.startY,e.altKey));A.redraw();return}
  if(drag.pan){offset=[drag.ox+e.clientX-drag.x,drag.oy+e.clientY-drag.y];layout();updateOutline(null);return}
  if(drag.op){
   const [dx,dy]=A.snapMove(drag,x-drag.startX,y-drag.startY,e.altKey);
   A.moveControl(drag,drag.startX+dx,drag.startY+dy,e);A.redraw();return;
  }
  const item=drag.target;
  const [dx,dy]=A.snapMove(drag,x-drag.startX,y-drag.startY,e.altKey);
  const u=drag.x+dx,v=drag.y+dy;
  if(e.altKey&&item.pose)for(const base of A.s.labels)if(base.id==='platform'&&base.bind===item.id)C.freePlatform(base,A.s);
  const snapTo=dragStands(item,u,v,e.altKey||A.selected().obj.id==='platform');
  const point=snapTo?.pt;drag.platform=snapTo?.platform;
  item.x=point?point[0]:Math.round(C.clamp(u,-2400,2650));
  item.y=point?point[1]:Math.round(C.clamp(v,-1860,2050));
  if(point){delete A.s.background.keptFeet?.[item.id];item.onPillar=!!C.plateByRef[A.s.background.ref]?.clip}
  A.redraw();return;
 }
 if(A.layerOrder.sampling())return;
 if(A.canvasStand.active()){surface.style.cursor=A.canvasStand.hit(x,y)?'grab':zoom>1?'grab':'default';return}
 if(A.maskMove(x,y)){updateOutline(null);return}
 const hit=pickMovable(x,y);
 hover=hit?.uid||null;surface.style.cursor=hit&&A.positionLocked(hit.uid)?'pointer':hit||zoom>1?'grab':'default';updateOutline(hover);
};
function stopDrag(e){
 if(!drag)return;
 $('alignment-hints').replaceChildren();
 $('footprints').hidden=true;$('cursor-tip').textContent='拖动人物调整站位';
 const last=drag;drag=null;surface.style.cursor='grab';hover=null;updateOutline(null);
 if(last.pan)return;
 if(last.marquee){
  const ids=last.marquee.finish(A.frame.boxes.filter(b=>!A.locked(b.uid)),e?.type==='pointercancel');
  if(e?.type!=='pointercancel'){A.setPicks([...last.original,...ids],ids.length===1);A.refresh(true)}
  return;
 }
 if(e?.type==='pointercancel'){A.s=last.before.state;A.refresh(true);return}
 if(last.stand&&!last.stand.moved){A.refresh(true);return}
 if(last.platform)C.linkPlatform(last.platform,A.s,last.target.id);
 record(last.before);
 A.refresh(true);if(isMobile())fold('properties');
}
surface.onpointerup=surface.onpointercancel=surface.onlostpointercapture=stopDrag;
surface.onpointerleave=()=>{if(!drag){hover=null;updateOutline(null)}};
surface.ondblclick=e=>{
 if(!A.frame||mini||original||A.maskTool||A.canvasStand.active()||e.target.closest('[data-drag]'))return;
 const hit=pickMovable(...xy(e));
 if(hit?.kind==='label'&&A.s.labels.some(d=>d.uid===hit.uid&&Object.hasOwn(C.mobs,d.id))){select(hit.uid);A.mobStudio();return}
 if(hit?.kind==='actor'){select(hit.uid);goto('actors','pose');if(!A.directPose.enabled2D())A.directPose.toggle2D()}
 else if(hit&&A.s.labels.find(v=>v.uid===hit.uid)?.pixelArt){select(hit.uid);dispatch('pixel-edit')}
 else if(hit&&A.s.labels.find(v=>v.uid===hit.uid)?.gui){select(hit.uid);A.refresh(false);dispatch('edit-gui')}
 else if(hit&&A.s.labels.find(v=>v.uid===hit.uid)?.text!=null){
  select(hit.uid);A.refresh(false);
  const input=$('properties').querySelector('input[data-field="o.text"]');
  if(input){input.closest('details').open=true;input.focus();input.select()}
 }else if(!hit)goto('backgrounds');
};
stage.addEventListener('wheel',e=>{
 if(!e.ctrlKey&&!e.shiftKey)return;
 e.preventDefault();setZoom(zoom-.25*Math.sign(e.deltaY));
},{passive:false});
document.addEventListener('keydown',e=>{
 const cmd=e.ctrlKey||e.metaKey,key=e.key.toLowerCase(),editing=!!e.target.closest('input:not([type=range]):not([type=checkbox]):not([type=color]),select,textarea,[contenteditable]');
 if(e.isComposing||e.defaultPrevented)return;
 if(key==='enter'&&!e.isComposing&&e.target.id===(A.space?'stage-player':'player')){if(!e.repeat&&$('busy').hidden)dispatch('player');e.preventDefault();return}
 if(key==='enter'&&e.target.id==='variant-name'){if(!e.repeat)dispatch('save-variant');e.preventDefault();return}
 if(key==='enter'&&e.target.id==='doc-name'){dispatch('rename-ok');e.preventDefault();return}
 if(A.space||$('modal').open||!A.s||!$('busy').hidden)return;
 if(A.layerOrder.sampling()&&key==='escape'){e.preventDefault();A.layerOrder.stop();return}
 if(drag?.stand){
  if(key==='escape'){
   const ptr=drag.pointer;stopDrag({type:'pointercancel'});
   if(surface.hasPointerCapture(ptr))surface.releasePointerCapture(ptr);
  }
  e.preventDefault();return;
 }
 if(cmd&&key==='s'){e.preventDefault();dispatch('save-project');return}
 if(original&&key==='escape'){e.preventDefault();dispatch('compare');$('compare').focus({preventScroll:true});return}
 if(original&&key.startsWith('arrow')&&!editing){
  const step=e.shiftKey?10:1;
  reveal.value=String(+reveal.value+(['arrowleft','arrowdown'].includes(key)?-step:step));
  showComparison();e.preventDefault();return;
 }
 const historyKey=A.historyCommand(e);
 if(!drag&&historyKey&&e.target.matches('input,select')){
  e.preventDefault();dispatch(historyKey);return;
 }
 if(editing||e.target.matches('input')&&!['delete','backspace'].includes(key))return;
 if(!drag&&A.directPose?.keys2D(e))return;
 if(A.directPose?.busy2D()){e.preventDefault();return}
 if(A.maskKeys(key,cmd)){e.preventDefault();return}
 if(drag)return;
 if(key==='x'&&!cmd&&!e.altKey&&!e.shiftKey&&!original&&!mini&&!clean&&A.selected().kind==='actor'&&!A.many()){
  e.preventDefault();if(!e.repeat)dispatch('swap-hands');return;
 }
 if(!cmd&&!e.altKey&&!e.repeat&&key==='g'&&A.canvasStand.available()){e.preventDefault();dispatch('canvas-stand');return}
 if(A.canvasStand.active()&&!cmd&&!e.altKey){
  if(key==='escape'){e.preventDefault();dispatch('canvas-select');return}
  if(!original&&!mini&&!clean&&A.canvasStand.nudge(key,e.shiftKey)){e.preventDefault();return}
 }
 if(!original&&!mini&&!clean&&cmd&&!e.altKey&&['a','c','v','x'].includes(key)){
  e.preventDefault();if(e.repeat)return;
  if(key==='a')A.selectAll();
  else if(key==='v')dispatch('paste-layers');
  else if(key==='c')dispatch('copy-layers');
  else if(A.chosen().some(A.positionLocked))A.toast('所选对象包含锁定项，请先解锁');
  else if(A.copyLayers(true))deleteObject();
  return;
 }
 if(!cmd&&!e.altKey&&!e.repeat&&['v','p','b'].includes(key)){e.preventDefault();dispatch(({v:'canvas-select',p:'canvas-pose',b:'pixel-open'})[key]);return}
 if(key==='l'&&!cmd&&!e.altKey&&!e.repeat&&!drag){
  dispatch('canvas-lock',A.selection);e.preventDefault();return;
 }
 if(key==='m'&&!cmd&&!e.altKey&&!e.repeat){
  if(A.right==='look'&&A.fxActive&&A.fx){e.preventDefault();dispatch('mirror-fx',e.shiftKey?'flipY':'flip');return}
  if(A.locked(A.selection)){A.toast('请先按 L 解锁，再镜像');return}
  const {kind,obj}=A.selected();
  if(kind==='actor')dispatch('mirror');
  else if(kind==='army')dispatch('army-mirror');
  else if(kind==='label')A.change(()=>obj.flip=!obj.flip);
  return;
 }
 if(key==='h'&&!cmd){dispatch('guides');return}
 if(historyKey){e.preventDefault();dispatch(historyKey);return}
 if(cmd&&key==='d'){e.preventDefault();dispatch('duplicate');return}
 if(key==='escape'&&A.many()){dispatch('clear-picks');return}
 if(key==='escape'){pickAim();document.body.classList.remove('focus');editView();A.redraw();return}
 if(key==='delete'||key==='backspace'){
  e.preventDefault();
  if(e.repeat||original||mini||clean)return;
  if(A.right==='look'){
   if(A.fxActive&&A.s.fx.some(f=>f.uid===A.fx))dispatch('remove-fx',A.fx);
   else A.toast('先在「叠加效果」中选择要删除的效果');
  }else dispatch('remove');
  return;
 }
 const dir={arrowleft:[-1,0],arrowright:[1,0],arrowup:[0,-1],arrowdown:[0,1]}[key];
 if(dir&&A.many()){
  e.preventDefault();const factor=e.shiftKey?10:1;
  A.change(()=>A.translateSet(A.moveSet(),dir[0]*factor,dir[1]*factor));return;
 }
 const obj=movable();
 if(dir&&obj){
  e.preventDefault();const factor=e.shiftKey?10:1;
  A.change(()=>{obj.x=C.clamp(obj.x+dir[0]*factor,-2400,2650);obj.y=C.clamp(obj.y+dir[1]*factor,-1860,2050)});
 }
});
new ResizeObserver(()=>{layout();updateOutline(hover)}).observe(stage);
 async function start(version=C.local.defaultVersion,basic=false){
  A.busy(basic?'正在打开本地画布…':'正在准备 Vanilla '+version+' 和玩家皮肤…');
  try{
   await Promise.all([C.selectPack(version,null,basic),C.loadRecentSkins(),C.coverFontsReady]);
  const hash=location.hash.slice(1),requested=Object.hasOwn(C.layoutAliases,hash)?C.layoutAliases[hash]:Object.hasOwn(C.templateById,hash)?hash:'';
  let draft=null;
  try{draft=await C.draft()}catch{/* Use project files if browser storage is disabled. */}
  A.previous=draft;
  let issue=null,initial=false;
  if(A.desktop){
   const preset=C.pack;
   try{
    const opened=await A.desktop.initial();
    if(opened){
     // A file opened from Explorer takes priority. Keep the last draft
     // available until the user actually changes the imported project.
     await A.replace(await C.restore(opened));saved('工程已打开');
    }
   }catch(e){
    issue=e;
    if(C.pack!==preset)await C.selectPack(preset.version,preset.custom);
   }
  }
  if(!A.s&&!requested&&draft?.project){  // A direct template link starts a new editable draft.
   try{
    await A.replace(await C.restore(draft));saved('已恢复草稿');
   }catch{A.toast('无法恢复草稿，可以从工程文件继续',true)}
  }
   if(!A.s){
    initial=!requested&&!query.has('embedded');
    const next=requested&&!basic?C.template(requested):C.emptyProject(false);
    await C.preferLocalModels(next);await A.replace(next);saved('本地编辑');
   }
   if(basic){goto('backgrounds');A.toast('离线画布已打开。使用 Minecraft 材质时，从「材质包」导入本机 Java JAR 或下载原版材质。');}
   else if(C.vanilla.missing().length)A.toast('部分玩家皮肤未载入，暂用原版角色。可在「人物 → 皮肤」中重试。',true);
  else if(!C.vanilla.storage)A.toast('本机缓存不可用，下次打开需要重新获取 Vanilla。',true);
  if(!C.local.plates.length)goto('backgrounds');
  if(issue)A.warn(issue);
   else if(initial&&!basic)A.startScreen();
  else if(A.s.background.view?.workspace==='3d'&&A.canReframe(A.s.background))await A.viewActions.reframe();
  A.desktop?.ready();
 }finally{A.busy('')}
}
function recover(error){
 if(A.s||C.pack?.version){A.warn(error);notice('载入失败，请检查本地缓存和文件路径');return}
 const box=document.createElement('dialog');
 box.style.cssText='max-width:min(430px,91vw);padding:24px;border-radius:14px';
 box.innerHTML='<h2>需要准备 Vanilla 原版材质</h2><p style="margin:16px 0;line-height:1.8">首次打开需从 Mojang 获取约 2.5 MiB 的贴图。也可从电脑选择原版 Java 客户端 JAR，支持 26.2、26.3 和 1.21.11。仅读取材质、方块模型和配方，不运行客户端。</p>'+
 '<p role="alert"></p><div style="display:flex;gap:10px;margin-top:16px"><button type="button">选择本机 JAR</button><button class="primary" type="button">重新连接</button></div><input type="file" accept=".jar" hidden>';
 document.body.append(box);
 const input=box.querySelector('input'),[local,retry]=box.querySelectorAll('button');
 const run=async version=>{box.close();box.remove();try{await start(version)}catch(e){recover(e)}};
 box.addEventListener('cancel',ev=>ev.preventDefault());
 local.onclick=()=>input.click();retry.onclick=()=>run();
 input.onchange=async()=>{
  const file=input.files[0];if(!file)return;
  try{await run(await C.vanilla.importClient(file))}
  catch(e){box.querySelector('[role=alert]').textContent=e.message;input.value=''}
 };
 box.showModal();
}
 C.i18n.ready().then(async()=>{
  if(!window.AThumbNailAndroid&&!query.has('offline'))return start();
  let version;
  try{version=localStorage.getItem('android-vanilla-version')}catch{}
  if(version){try{await start(version);return}catch{}}
  await start(C.local.defaultVersion,true);
 }).catch(recover);
})();
