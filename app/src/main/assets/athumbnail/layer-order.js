/* Draw order is independent from binding. A badge can follow a head
   and still pass behind it. All controls write to the project state. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,icon,esc,btn}=A;
const kinds={front:'最前方',under:'对象后',back:'最后方',depth:'按深度'};
const tips={front:'显示在所有 3D 对象前面',under:'放在指定对象与后面的对象之间',back:'显示在所有场景对象后面，背景照片前面',depth:'按镜头距离显示，允许地形和人物挡住图层'};
let sampling=null;
function choices(){
 const b=A.s.background;
 const items=C.stageSubjects(A.s).map(a=>{
  const p=C.placedStand(b,a);if(!p)return null;
  const q=C.stageProjection(b,p);
  const name=a.uid?C.elementName(a)||'道具':a.name;
  return {id:p.id,subject:a,name,z:q.sceneLens.forward,visible:a.visible&&!q.hidden,block:C.isStageBlock(a)};
 }).filter(Boolean);
 // Follow the same order as coverJobs; display front to back.
 return items.sort((a,b)=>Number(b.block)-Number(a.block)||b.z-a.z).reverse();
}
function current(){
 return A.right==='look'?A.s.fx.find(f=>f.uid===A.fx):A.selected().obj;
}
const hasMap=()=>!!C.stageDepth(A.s.background);
const stage=()=>A.s.background.view?.stage?.length>0;
function applies(obj){
 return !!obj&&obj.id!=='platform'&&!A.pinned(C.subjectId(obj))&&
  (stage()||!!obj.occlusion||!!A.s.background.depthFile);
}
const kind=o=>o.occlusion?.kind||(o.behind&&(!o.bind||A.s.fx.includes(o))?'back':'front');
function panel(obj,key){
 if(!applies(obj))return '';
 const order=kind(obj),targets=choices(),data=hasMap();
 let html='<section class="layer-order"><div class="order-cap">'+icon('layers')+'<b>与 3D 场景的前后关系</b></div><div class="order-tabs" role="group" aria-label="遮挡顺序">';
 for(const [k,name] of Object.entries(kinds)){
  if(k==='under'&&!targets.length&&order!==k||k==='depth'&&!data&&order!==k)continue;
  html+=`<button data-action="layer-order" data-val="${k}" title="${tips[k]}" aria-pressed="${order===k}">${name}</button>`;
 }
 html+='</div>';
 if(order==='under'){
  const match=targets.find(t=>t.id===obj.occlusion.id);
  html+='<label class="order-target">放在<select aria-label="放在哪个对象后面" data-order-target>'+
   (!match?'<option value="" selected disabled>原对象不在场景中</option>':'')+
   targets.map(t=>`<option value="${esc(t.id)}" ${match===t?'selected':''}>${esc(t.name)}${t.visible?' · '+Number(t.z.toFixed(2))+' 格':' · 已隐藏'}</option>`).join('')+'</select>后面</label>';
  if(!match?.visible)html+='<p>目标没有显示，图层暂时放在所有对象后面。</p>';
  else html+='<p>该对象和排在它前面的对象会挡住这一层。</p>';
 }else if(order==='depth'){
  const z=obj.occlusion.z,max=Math.min(4096,Math.max(16,Math.ceil((z+1)/8)*8,Math.ceil((targets.findLast(t=>t.visible)?.z||0)*1.5)));
  if(data)html+=A.range('镜头距离（格）',key+'.occlusion.z',.01,max,z,.01)+
   btn('sample-depth',sampling===obj?'取消取距':'点画面取距离','focus','','wide','点表面放到它后面，按住 Shift 可放到它前面')+
   '<p>数值越大，位置越远。树木、地形和人物都能遮住这一层。</p>';
  else html+='<p>当前背景没有深度图，暂时只叠加显示。</p>';
 }else if(order==='back'){
  html+='<p>显示在人物和道具后面，保留背景。</p>';
  if(A.s.army.show&&key==='o'&&!obj.bind)html+='<label class="ctrl"><span>也放在人群后面</span><input type="checkbox" data-field="o.behindCrowd" '+(obj.behindCrowd?'checked':'')+'></label>';
 }
 return html+'</section>';
}
function writeOrder(obj,next,id){
 delete obj.occlusion;
 if(next!=='front')delete obj.titleOverlap;
 if('behind' in obj||obj.uid)obj.behind=next==='back';
 if(next==='back'&&(!obj.uid||obj.bind))obj.occlusion={kind:'back'};
 if(next==='under')obj.occlusion={kind:'under',id};
}
function set(next,target=''){
 const obj=current();if(!applies(obj)||!Object.hasOwn(kinds,next))return;
 const list=choices();
 const t=list.find(t=>t.id===target)||list.find(t=>t.visible&&t.id===obj.bind)||list.find(t=>t.visible)||list[0];
 if(next==='under'&&!t||next==='depth'&&!hasMap())return;
 if(kind(obj)===next&&!target&&!(obj.occlusion?.kind==='under'&&!list.some(t=>t.id===obj.occlusion.id)))return;
 A.change(()=>{
  writeOrder(obj,next,t?.id);
  if(next==='depth')obj.occlusion={kind:'depth',z:C.clamp(Number(((t?.visible?t.z:4)+.35).toFixed(2)),.01,4096)};
  if(A.right==='look')A.fxActive=true;
 });
}
function stop(){
 if(!sampling)return;
 sampling=null;$('surface').classList.remove('sample-distance');
 const el=$('properties').querySelector('[data-action=sample-depth]');
 if(el)el.innerHTML=icon('focus')+'点画面取距离';
 A.redraw();
}
function start(){
 if(sampling){stop();return}
 const obj=current();
 if(obj?.occlusion?.kind!=='depth')return;
 A.directPose.off2D();A.canvasStand.off();
 sampling=obj;$('surface').classList.add('sample-distance');
 A.inspector(true);A.redraw();$('stage').focus({preventScroll:true});
}
function sample(x,y,near){
 if(!sampling)return false;
 const obj=sampling;
 if(current()!==obj||obj.occlusion?.kind!=='depth'){stop();return false}
 const z=A.frame?.depthAt?.(x,y);
 if(!z){A.toast('此处没有可测距离，请点地面、人物或其他实体');return true}
 stop();
 A.change(()=>{obj.occlusion.z=C.clamp(Number((z+(near?-.06:.06)).toFixed(2)),.01,4096)});
 return true;
}
$('properties').addEventListener('change',e=>{
 if(e.target.matches('[data-order-target]')){stop();set('under',e.target.value)}
});
// The strip runs from background (left) to foreground (right). Only
// compositing layers can cross the 3D slots. Real stands stay in world order.
function ordered(){
 const all=[...A.s.actors,...A.s.labels];
 if(!stage())return all;
 const anchors=choices().reverse();
 const ids=new Map(anchors.map((obj,i)=>[obj.id,i]));
 const rank=obj=>{
  if(ids.has(C.subjectId(obj)))return ids.get(C.subjectId(obj));
  if(obj.id==='platform')return -1;
  switch(kind(obj)){
   case 'under':return (ids.get(obj.occlusion.id)??0)-.5;
   case 'depth':return anchors.length+1/(1+obj.occlusion.z);
   case 'back':return obj.occlusion?-1:-2;
   default:return anchors.length+(obj.uid?3:2);
  }
 };
 return all.sort((a,b)=>rank(a)-rank(b)||(!a.uid&&!b.uid?a.y-b.y:0));
}
function putAt(obj,target,after){
 const id=C.subjectId(target),s=A.s;
 if(A.pinned(id)){
  const positions=choices().filter(x=>x.visible);
  const t=after?positions[positions.findIndex(x=>x.id===id)-1]:{id};
  writeOrder(obj,t?'under':'front',t?.id);return;
 }
 if(!target.uid||target.id==='platform'){
  writeOrder(obj,after?'front':'back');return;
 }
 const other=kind(target);
 writeOrder(obj,other,target.occlusion?.id);
 if(other==='depth')obj.occlusion=structuredClone(target.occlusion);
 if(obj.uid){
  s.labels.splice(s.labels.indexOf(obj),1);
  s.labels.splice(s.labels.indexOf(target)+(after?1:0),0,obj);
 }
}
function step(dir){
 const obj=current();
 if(!stage()||!applies(obj)||!A.s.labels.includes(obj))return false;
 const list=ordered(),next=list[list.indexOf(obj)+dir];
 if(next)A.change(()=>putAt(obj,next,dir>0));
 return true;
}
let moving=null;
const track=$('track');
function resetDrop(){
 for(const node of track.querySelectorAll('.drop-before,.drop-after'))node.classList.remove('drop-before','drop-after');
 track.classList.remove('drop-end');
}
function destination(e){
 const target=e.target.closest('.chip'),id=target?.querySelector('[data-action=select]')?.dataset.val;
 const node=target?.getBoundingClientRect(),after=id==='bg'||!node||e.clientX>=node.left+node.width/2;
 return {target,id,after};
}
track.addEventListener('dragstart',e=>{
 const src=e.target.closest('[data-action=select][draggable=true]');if(!src)return;
 moving=src.dataset.val;e.dataTransfer.effectAllowed='move';
 e.dataTransfer.setData('application/x-athumbnail-layer',moving);
});
track.addEventListener('dragover',e=>{
 if(!moving)return;
 e.preventDefault();e.dataTransfer.dropEffect='move';resetDrop();
 const {target,after}=destination(e);
 if(!target)track.classList.add('drop-end');
 else target.classList.add(after?'drop-after':'drop-before');
 const r=track.getBoundingClientRect();
 if(e.clientX>r.right-20)track.scrollLeft+=14;
 else if(e.clientX<r.left+20)track.scrollLeft-=14;
});
track.addEventListener('dragleave',e=>{if(!track.contains(e.relatedTarget))resetDrop()});
track.addEventListener('dragend',()=>{moving=null;resetDrop()});
track.addEventListener('drop',e=>{
 if(!moving)return;
 e.preventDefault();resetDrop();
 const {id,after}=destination(e);
 const items=ordered(),obj=items.find(v=>C.subjectId(v)===moving),target=items.find(v=>C.subjectId(v)===id);
 moving=null;
 if(!obj||target===obj||!applies(obj)||A.locked(C.subjectId(obj)))return;
 A.finishEdit();A.layerOrder.stop();A.directPose.off2D();A.canvasStand.off();
 A.change(()=>{
  A.selectObject(C.subjectId(obj));A.directPick=true;
  if(target)putAt(obj,target,after);
  else writeOrder(obj,id==='bg'||id==='army'?'back':'front');
 },false);
});
A.layerOrder={panel,set,applies,start,stop,sample,ordered,step,sampling:()=>!!sampling,
 badge(obj){
  if(!applies(obj))return '';
  const k=kind(obj);return k==='front'?'':k==='under'?'夹层':k==='depth'?obj.occlusion.z+' 格':'后景';
 }};
})();
