/* Reusable joint presets. Files contain only numeric controls and a display
   name. Item IDs, textures, player names and project positions stay private. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,btn,note}=A;
const groups={all:Object.keys(C.joints),upper:['body','head','ra','la'],arms:['ra','la'],head:['head'],legs:['rl','ll']};
const view={yaw:[0,360],pitch:[-180,180],roll:[-360,360],perspective:[0,100],lensShift:[-40,40]};
const hand={x:[-16,16],y:[-16,16],z:[-16,16],pitch:[-360,360],yaw:[-360,360],roll:[-360,360],scale:[20,300],twist:[-90,90],armWidth:[70,160],depth:[30,300],edgeLight:[0,100],facet:[-90,90],profileWidth:[40,150]};
const sides=['right','left'];
const clean=name=>typeof name==='string'?name.replace(/[<>\u0000-\u001f]/g,'').trim().slice(0,30):'';
function check(ok){if(!ok)throw Error('无法识别动作。请选择 AThumbNail 导出的动作 JSON 文件。')}
const valid=(n,lo,hi)=>Number.isFinite(n)&&n>=lo&&n<=hi;
const fields=(src,ranges)=>Object.fromEntries(Object.entries(ranges).map(([key,[lo,hi]])=>{
 check(valid(src?.[key],lo,hi));return [key,src[key]];
}));
C.readPose=data=>{
 check(data?.format==='athumbnail-pose'&&data.version===1&&clean(data.name));
 check(typeof data.pose==='string'&&Object.hasOwn(C.poseById,data.pose)&&typeof data.mirror==='boolean');
 check(C.validOffsets(data.offsets));
 const angles={};
 for(const key of groups.all){
  const v=data.angles?.[key];
  check(Array.isArray(v)&&v.length===3&&v.every(n=>valid(n,-360,360)));
  angles[key]=v.slice();
 }
 const hands=Object.fromEntries(sides.map(side=>[side,fields({edgeLight:0,facet:0,...data.hands?.[side]},hand)]));
 return {format:'athumbnail-pose',version:1,name:clean(data.name),pose:data.pose,mirror:data.mirror,angles,offsets:structuredClone(data.offsets||{}),hands,view:fields(data.view,view)};
};
C.capturePose=(a,name)=>C.readPose({
 format:'athumbnail-pose',version:1,name,pose:a.pose,mirror:!!a.mirror,angles:C.actorAngles(a),offsets:a.offsets,hands:a.hands,view:{...a,yaw:a.yaw<0||a.yaw>360?C.turn(a.yaw):a.yaw}
});
C.applyPose=(target,pose,{part='all',camera=false,grip=false,army=false}={})=>{
 const data=C.readPose(pose),keys=groups[part];
 check(Array.isArray(keys));
 if(part==='all'){
  target.pose=data.pose;target.mirror=data.mirror;
  if(camera&&!army)Object.assign(target,data.view,{facing:'fixed'});
 }
 target.angles={...target.angles};
 target.offsets={...target.offsets};
 for(const joint of keys){
  target.angles[joint]=data.angles[joint];
  if(data.offsets[joint])target.offsets[joint]=data.offsets[joint];else delete target.offsets[joint];
 }
 if(army){target.show=true;return}
 C.syncActorFacing?.(target);
 for(const side of sides){
  if(!keys.includes(side==='left'?'la':'ra'))continue;
  const h=target.hands[side],src=data.hands[side];
  if(grip)Object.assign(h,src,{auto:false});
  else if(h.auto)C.fitHand(target,side);
  h.twist=src.twist;h.armWidth=src.armWidth;
 }
};
const current=()=>A.selection==='army'?C.guardActor({...A.s.army,lookUp:0}):A.actor();
const paint=(canvas,actor)=>{
 const g=canvas.getContext('2d');C.actorThumb(g,actor,canvas.height,C.lightFor(A.s.light));
};
const meta=(name,pose)=>({name:clean(name),pose:C.poseById[pose].name});
let items=[],cursor=0;
const item=id=>{
 const saved=items.find(v=>v.id===id);
 if(!saved)throw Error('未找到对应动作，请重新打开「我的动作」');
 return saved;
};
function entry(data,previous=''){
 const preview=structuredClone(current());
 // When importing, show the intended camera with the destination's outfit.
 C.applyPose(preview,data,{camera:true,grip:true});
 A.modal(previous?'重命名动作':'保存到我的动作',
  '<div class="pose-edit"><canvas id="pose-preview" width="270" height="300"></canvas>'+
  '<div><label for="pose-name">动作名称</label><input type="text" id="pose-name" maxlength="30" placeholder="例如 回头招手" value="'+esc(data.name)+'">'+
  note('只保存姿势、镜像、镜头与手持微调。再次使用时，保留新人物的皮肤、装备和站位。')+'</div></div>',
  btn('close','取消')+btn('pose-confirm','保存动作','check','','primary'),510);
 const name=$('pose-name');
 const save=$('modal-actions').querySelector('[data-action="pose-confirm"]');
 paint($('pose-preview'),preview);name.focus();name.select();
 name.onkeydown=e=>{
  if(e.key==='Enter'&&!e.isComposing&&!e.repeat){e.preventDefault();save.click()}
 };
 save.onclick=async()=>{
  if(!clean(name.value)){name.focus();A.warn(Error('请填写动作名称'));return}
  save.disabled=true;
  try{
   await C.writePersonalPose(previous||C.uid(),C.readPose({...data,name:name.value}));
   if(name.isConnected){await library();A.toast('动作已保存在本机')}
  }catch(e){save.disabled=false;A.warn(e)}
 };
}
const getOptions=()=>({
 part:$('pose-part').value,camera:!!$('pose-camera')?.checked,grip:!!$('pose-grip')?.checked,army:A.selection==='army'
});
function render(){
 const grid=$('pose-grid'),options=getOptions();
 if(!grid)return;
 const search=$('pose-filter').value.trim().toLowerCase();
 const list=items.filter(({data})=>[data.name,C.poseById[data.pose].name].some(s=>s.toLowerCase().includes(search)));
 const pages=Math.ceil(list.length/8);
 cursor=Math.max(0,Math.min(cursor,pages-1));
 const visible=list.slice(cursor*8,cursor*8+8);
 $('pose-index').textContent=pages?(cursor+1)+' / '+pages:'';
 $('pose-pages').hidden=pages<2;
 $('pose-go-back').disabled=cursor===0;$('pose-go-next').disabled=cursor+1===pages;
 if(!options.army){
  $('pose-camera').disabled=options.part!=='all';
  $('pose-grip').disabled=!groups[options.part].includes('la');
 }
 if(!visible.length){
  grid.innerHTML=A.blank(!items.length?'还没有自定义动作。先在人物面板中调好姿势，再点「保存动作」。':'没有匹配的动作');
  return;
 }
 grid.innerHTML=visible.map(({id,data})=>{
  const {name,pose}=meta(data.name,data.pose);
  return '<article><button type="button" data-action="use-personal-pose" data-val="'+esc(id)+'" title="套用 '+esc(name)+'">'+
   '<canvas width="212" height="230"></canvas><strong class="cut">'+esc(name)+'</strong><span>'+esc(pose)+(data.mirror?' · 镜像':'')+'</span></button>'+
   '<div class="row">'+btn('pose-rename','改名','',id,'flat')+A.act('pose-share','export','投稿动作 '+name,id)+A.act('pose-export','download','导出动作 '+name,id)+A.act('pose-delete','trash','删除动作 '+name,id)+'</div></article>';
 }).join('');
 const canvases=grid.querySelectorAll('canvas');
 let i=0;
 const next=()=>{
  if(i>=canvases.length||!canvases[i].isConnected)return;
  const d=visible[i].data,actor=structuredClone(options.army?A.s.army:A.actor());
  C.applyPose(actor,d,options);
  paint(canvases[i++],options.army?C.guardActor(actor):actor);
  requestAnimationFrame(next);
 };
 next();
}
async function library(){
 const army=A.selection==='army',person=current();
 if(!person){A.toast('请先选中想套用动作的人物');return}
 const pick='<div class="pose-options"><input id="pose-filter" type="search" aria-label="搜动作" placeholder="搜动作">'+
  '<select id="pose-part" aria-label="套用部位"><option value="all">全身动作</option><option value="upper">只换上半身</option><option value="arms">只换双臂</option><option value="head">只换头部</option><option value="legs">只换双腿</option></select>'+
  (army?'':'<label><input type="checkbox" id="pose-camera" '+(person.keepView||person.facing==='point'?'':'checked')+'>套用镜头</label><label><input id="pose-grip" type="checkbox">套用手持微调</label>')+'</div>';
 A.modal('我的动作',pick+note(army?'点选动作套用到全队，保留每支队伍的朝向和装备。':'用当前人物预览。点击动作即可套用，试完可以撤销。选定局部时保留人物朝向和镜像。')+
  '<div id="pose-grid">读取中…</div><div id="pose-pages" hidden><button id="pose-go-back" type="button">上一页</button><span id="pose-index"></span><button id="pose-go-next" type="button">下一页</button></div>',
  btn('pose-import','导入动作','folder')+'<span class="fill"></span>'+btn('close','返回编辑')+(army?'':btn('stash-pose','保存动作','plus','','primary')),768);
 const grid=$('pose-grid');cursor=0;items=[];
 const poses=await C.personalPoses();
 if(!grid.isConnected)return;
 items=poses;
 $('pose-filter').oninput=()=>{cursor=0;render()};
 $('pose-part').onchange=render;
 if(!army)$('pose-camera').onchange=$('pose-grip').onchange=render;
 $('pose-go-back').onclick=()=>{cursor--;render()};$('pose-go-next').onclick=()=>{cursor++;render()};
 render();
}
A.personalPoseActions={
 'personal-poses':library,
 'stash-pose':()=>{const a=A.actor();if(a)entry(C.capturePose(a,C.poseById[a.pose].name+' · 自定义'))},
 'pose-rename':id=>entry(item(id).data,id),
 'pose-share':id=>{const data=C.readPose(item(id).data);A.workshopPublish('pose',data.name,data)},
 'pose-export':id=>{
  const {data}=item(id);
  C.download(new Blob([JSON.stringify(C.readPose(data),null,2)],{type:'application/json'}),C.filename(data.name)+'.pose.json');
 },
 'pose-import':()=>A.pick('.json,application/json',async([file])=>{
  if(!file||file.size>16384)throw Error('动作 JSON 文件不能超过 16 KB');
  let value;
  try{value=JSON.parse(await file.text())}catch{throw Error('无法读取动作文件')};
  entry(C.readPose(value));
 }),
 'use-personal-pose':id=>{
  const {data}=item(id),options=getOptions();
  const target=options.army?A.s.army:A.actor();
  A.close();A.change(()=>C.applyPose(target,data,options));
  A.toast('已套用「'+data.name+'」');
 },
 'pose-delete':id=>{
  const {data}=item(id);
  A.modal('删除动作','<p>从本机删除「'+esc(data.name)+'」？已套用该动作的人物会保持原样。</p>',
   btn('personal-poses','取消')+btn('pose-delete-ok','确认删除','trash',id,'danger'));
 },
 'pose-delete-ok':async id=>{
  const button=$('modal-actions').querySelector('[data-action="pose-delete-ok"]');button.disabled=true;
  await C.writePersonalPose(id,null);
  if(button.isConnected)await library();
 }
};
})();
