/* Template preferences and local, independently editable scene variants. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,icon,btn,section,note}=A;
const key='athumbnail.favoriteTemplates.v1';
A.favorites=new Set();
try{
 const items=JSON.parse(localStorage.getItem(key)||'[]');
 if(Array.isArray(items))for(const id of items)if(C.refIndex[id])A.favorites.add(id);
}catch{/* Private browsing still supports favorites for this session. */}
A.keepSkin=false;
A.templateMode='all';
const modes=[['all','整套套用'],['keep','保留背景'],['add','叠加前景']];
const modeTips={all:'替换背景和前景',keep:'只换前景，保留背景与 3D 站位',add:'保留当前内容，添加模板前景'};
function placement(){
 return '<div class="template-placement" role="group" aria-label="套用方式">'+A.bar('template-mode',modes,A.templateMode)+
  '<small>'+modeTips[A.templateMode]+'</small></div>';
}
// Build a separate state before any mutation. A 3D anchor belongs to its
// original subject. A template's "hero" is not the previous scene's hero.
C.applyForeground=(current,incoming,mode)=>{
 if(mode==='all')return incoming;
 const add=mode==='add',scene=structuredClone(add?current:incoming);
 scene.background=structuredClone(current.background);
 const anchored=new Set((scene.background.view?.stage||[]).map(p=>p.id));
 const keep=v=>add||anchored.has(C.subjectId(v));
 const actors=structuredClone(current.actors.filter(keep)),labels=structuredClone(current.labels.filter(keep));
 const extra=structuredClone(incoming);
 const effects=add?scene.fx:[];
 if(actors.length+extra.actors.length>32||labels.length+extra.labels.length>120||effects.length+extra.fx.length>C.effectLimit)
  throw Error('添加后会超过 32 人、120 个元素或 '+C.effectLimit+' 层特效。可先删除部分图层，或选择「保留背景」。');
 if(add&&current.army.show&&extra.army.show)throw Error('画面中已有一组人群。请先移除原人群，或选择「保留背景」来替换前景。');
 const used=new Set(['army','bg',...actors.map(v=>v.id),...labels.map(v=>v.uid),...effects.map(v=>v.uid)]);
 const remap=new Map();
 for(const v of [...extra.actors,...extra.labels,...extra.fx]){
  const key=v.uid?'uid':'id',old=v[key];
  if(used.has(old))do{v[key]=(v.uid?'':'actor-')+C.uid()}while(used.has(v[key]));
  used.add(v[key]);remap.set(old,v[key]);
 }
 for(const v of [...extra.labels,...extra.fx]){
  for(const k of ['bind','pair'])if(v[k]&&remap.has(v[k]))v[k]=remap.get(v[k]);
 }
 if(remap.has(extra.army.targetId))extra.army.targetId=remap.get(extra.army.targetId);
 if(!add||extra.army.show)scene.army=extra.army;
 if(!add){
  const feet=scene.background.keptFeet;
  if(feet)for(const key of Object.keys(feet))if(!anchored.has(key))delete feet[key];
  if(current.look)scene.look=structuredClone(current.look);
  if(scene.background.view)scene.light=structuredClone(current.light);
 }
 // The split line belongs to the layout. Its tinted sky does not.
 if(extra.duel&&(!add||!scene.duel?.enabled))scene.duel={...extra.duel,paintBackground:false};
 scene.actors=[...actors,...extra.actors];scene.labels=[...labels,...extra.labels];scene.fx=[...effects,...extra.fx];
 C.validateScene(scene);
 return scene;
};
A.favoritesOnly=false;
A.templateTools=()=>`<div class="shelf-tools">
 <button type="button" data-action="favorites-only" aria-pressed="${A.favoritesOnly}" title="只看收藏的模板">${icon('star')}收藏${A.favorites.size?' '+A.favorites.size:''}</button>
 ${btn('variants','我的方案','layers')}
 ${btn('ideas','封面参考库 · '+C.ideaIndex.length+' 张','library','','open-ideas')}
 </div>${placement()}<label class="carry-skin" title="沿用当前第一个人物的皮肤和手臂模型，使用新模板的站位、动作和装备">
 <input type="checkbox" id="keep-skin" ${A.keepSkin?'checked':''}>换模板时保留主角皮肤</label>`;
A.favoriteButton=id=>{
 const on=A.favorites.has(id),title=(on?'取消收藏':'收藏模板')+' '+id;
 return `<button class="pin-favorite" type="button" data-val="${esc(id)}" data-action="favorite" aria-pressed="${on}" title="${title}" aria-label="${title}">${icon('star')}</button>`;
};
A.retainSkin=next=>{
 const prior=A.s?.actors[0],a=next.actors[0];
 if(!prior||!a||!A.keepSkin)return false;
 const {skin,player='',slim,outer}=prior;
 C.setSkin(a,{skin,player,slim,outer});
 const name=player||C.skinStyles.find(p=>p.id===skin)?.name||'玩家';
 for(const label of next.labels)if(label.bind===a.id&&label.playerName){
  label.text=name;label.width=C.clamp(name.length*43,177,452);
 }
 return true;
};
const safeName=text=>text.replace(/[<>]/g,'').trim().slice(0,52);
const render=()=>C.exportAsync(structuredClone(A.s),A.background,1280,'cover');
const thumb=canvas=>{
 const c=C.canvas(320,180),g=c.getContext('2d');
 g.imageSmoothingQuality='high';g.drawImage(canvas,0,0,320,180);
 return c.toDataURL('image/webp',.88);
};
const timeLabel=time=>new Date(time).toLocaleString('zh-CN',{month:'numeric',day:'numeric',hour:'2-digit',minute:'2-digit',hour12:false});
async function variants(){
 const body='<div class="variant-entry"><input id="variant-name" type="text" aria-label="方案名称" maxlength="52" value="'+esc(A.s.name)+'" placeholder="给这份方案起个名字">'+
  btn('save-variant','保存当前方案','plus','','primary')+'</div>'+
  note('每次保存都会新增一份。方案只存在本机，换电脑前请另存工程文件。')+
  '<div id="variant-list" aria-live="polite">正在读取…</div>';
 A.modal('我的方案',body,btn('close','返回编辑'),805);
 const el=$('variant-list');
 let items;
 try{items=await C.variantIndex()}catch{throw Error('无法读取本机存储，请改用「工程 → 保存工程」')}
 if(!el.isConnected)return;
 if(!items.length){el.innerHTML=A.blank('还没有方案。调好第一版后保存，就能随时打开或对比。');return}
 el.innerHTML=section(items.length+' 份方案',btn('batch-settings','批量导出 ZIP','download'))+'<div class="variant-grid">'+items.map(({id,name,time,ref,poster})=>
  `<article><button class="variant-pic" data-action="open-variant" data-val="${esc(id)}" title="打开 ${esc(name)}">
   <img loading="lazy" src="${esc(poster)}" alt="${esc(name)}"><b class="cut">${esc(name)}</b></button>
   <span>${esc(ref||'自定义')} · ${timeLabel(time)}</span>
   <div class="row">${btn('open-variant','打开','',id)}${btn('compare-variant','对比','split',id)}<span class="fill"></span>${A.act('delete-variant','trash','删除方案 '+name,id)}</div></article>`
 ).join('')+'</div>';
}
const read=async id=>{
 const result=await C.getVariant(id);
 if(!result)throw Error('找不到这份方案，请重新打开「我的方案」');
 return result;
};
async function saveVariant(){
 const input=$('variant-name');
 if(!input||input.disabled)return;
 const name=safeName(input.value);
 if(!name){input.focus();throw Error('请填写方案名称')}
 input.disabled=true;
 const list=$('variant-list'),save=$('modal-body').querySelector('[data-action="save-variant"]');
 save.disabled=true;save.textContent='正在保存…';
 try{
  const project=C.serialise(A.s,true),time=Date.now(),id=C.uid(),ref=A.s.ref;
  // Clone the document before any async boundary, without renaming the draft.
  const scene=structuredClone(project);scene.project.name=name;
  const canvas=await render();
  const preview=canvas.toDataURL('image/webp',.96);
  await C.putVariant(id,{name,time,ref,poster:thumb(canvas)},{scene,preview});
  if(list.isConnected)await variants();
  else A.toast('已保存「'+name+'」');
 }finally{
  if(input.isConnected){input.disabled=false;save.disabled=false;save.textContent='保存当前方案'}
 }
}
async function compareVariant(id){
 const body=$('variant-list'),data=await read(id);
 if(!body?.isConnected)return;
 const name=data.scene.project.name;
 A.modal('对比方案',`<div class="variant-sides"><span>当前画面</span><strong class="cut">${esc(name)}</strong></div>
  <div id="variant-compare" style="--split:50%">
   <img alt="保存时的画面" src="${esc(data.preview)}">
   <canvas id="compare-live" width="1280" height="720"></canvas><i aria-hidden="true"></i>
   <input type="range" min="0" max="100" value="50" id="variant-divider" aria-label="当前画面所占比例">
  </div>`+note('拖动分隔线，比较当前画面和保存时的画面。对比不会修改工程。'),
  btn('variants','返回方案','back')+'<span class="fill"></span>'+btn('close','继续编辑')+btn('open-variant','打开这份方案','folder',id,'primary'),1020);
 const live=$('compare-live');
 const slider=$('variant-divider');
 slider.oninput=()=>$('variant-compare').style.setProperty('--split',slider.value+'%');
 slider.focus({preventScroll:true});
 if(C.multiCast(A.s))live.getContext('2d').drawImage($('photo'),0,0,1280,720);
 const image=await render();
 if(live.isConnected)live.getContext('2d').drawImage(image,0,0);
}
A.variantActions={
 favorite:id=>{
  if(!Object.hasOwn(C.refIndex,id))return;
  if(A.favorites.has(id))A.favorites.delete(id);else A.favorites.add(id);
  try{localStorage.setItem(key,JSON.stringify([...A.favorites]))}catch{A.toast('浏览器存储不可用，收藏仅在这次打开期间有效',true)}
  const y=$('choices').scrollTop;A.library();$('choices').scrollTop=y;
  document.querySelector('[data-action="favorite"][data-val="'+id+'"]')?.focus({preventScroll:true});
 },
 'template-mode':value=>{
  if(!Object.hasOwn(modeTips,value))return;
  const scroll=$('choices').scrollTop;A.templateMode=value;
  const el=document.querySelector('.template-placement');
  if(el)el.outerHTML=placement();
  $('choices').scrollTop=scroll;
 },
 'favorites-only':()=>{A.favoritesOnly=!A.favoritesOnly;A.library()},
 'all-templates':()=>{A.favoritesOnly=false;A.query='';A.category='';A.library()},
 variants,'save-variant':saveVariant,'compare-variant':compareVariant,
 'open-variant':async id=>{
  const page=$('modal-body').firstElementChild,{scene}=await read(id);
  if(page?.isConnected)await A.openSavedScene(scene);
 },
 'delete-variant':async id=>{
  const list=$('variant-list'),{scene}=await read(id);
  if(list?.isConnected)A.modal('删除本机方案',note('要删除「'+scene.project.name+'」吗？当前画布和另存到电脑的工程文件会保留。'),
   btn('variants','取消')+btn('delete-variant-ok','确认删除','trash',id,'danger'));
 },
 'delete-variant-ok':async id=>{
  const button=$('modal-actions').querySelector('[data-action="delete-variant-ok"]');
  if(!button||button.disabled||button.dataset.val!==id)return;
  button.disabled=true;
  try{await C.putVariant(id,null);if(button.isConnected)await variants()}finally{button.disabled=false}
 }
};
})();
