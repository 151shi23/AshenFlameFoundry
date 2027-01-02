/* Hand model library. Access to the Minecraft cache is opt-in, per import.
   The generic file picker also works in file:// builds. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,btn,card,thumb,search,section,note,bar}=A;
const desktop=location.origin==='https://editor.athumbnail.invalid'&&!!window.chrome?.webview;
const nativeButton=()=>desktop?btn('model-cache','读取本机 Hoplite','box','','primary'):'';
const fromFile=()=>btn('model-file','选择资源包','folder','',desktop?'':'primary');
const imported=()=>btn('model-remove','移除本地包','trash','','flat');
const important=['shadow_blade/normal','poseidon_trident/normal/default','ender_bow/normal/default','midas_sword/normal',
 'emerald_blade/normal','dragon_katana/normal','chrono_sword/normal','excalibur_sword/normal','aiglos/normal/default',
 'artemis_bow/default','cloud_sword/normal','sculkweaver_lantern/normal/default','mjolnir/normal','sakura_tessen/on','void_blossom'];
const alias={shadow_blade:'暗影 影刃',poseidon_trident:'海神 三叉戟',ender_bow:'末影 弓',midas_sword:'迈达斯 金剑 点金',
 dragon_katana:'龙 太刀',emerald_blade:'绿宝石 翡翠',aiglos:'冰',chrono_sword:'时钟 时间',mjolnir:'雷神'};
const terms={sword:'剑',arrow:'箭',axe:'斧',rod:'钓竿',staff:'法杖',bow:'弓',crossbow:'弩',blade:'剑 刃',hammer:'锤',lantern:'灯笼',pickaxe:'镐',trident:'三叉戟'};
const keywords=id=>[C.modelName(id),id,alias[id.split('/tools/')[1]?.split('/')[0]],...Object.keys(terms).filter(k=>id.includes(k)).map(k=>terms[k])].join(' ').toLowerCase();
// These are textureless parents, not independent items. Their children
// remain selectable with all of the child's texture overrides resolved.
const simple=k=>!k.endsWith('/mace/handheld')&&!k.endsWith('/pirates_helm/default')&&!/(?:\/(?:pulling|projectile|previews?|gui|cast|compass_|arrow|loaded|off_flipped|throwing|base|charged|layer\d|_?icon)(?:$|\/|\d|_)|\/\d+$)/.test(k);
const preferred=id=>C.hopliteRoot+id;
let side='right',folder='all',page=0,phrase='',generation=0,working=false;
const copy=matches=>matches.map(({key,approx})=>C.modelName(key)+(approx?'（近似）':'')).join('、');
A.modelButton=(_actor,template=false)=>{
 const matches=C.modelMatches(A.s),applied=matches.filter(m=>m.actor.right===m.key&&C.modelData(m.key)).length;
 const missing=C.missingModels(A.s);
 const title=missing.length? '补齐本地模型 · '+missing.length:matches.length?
  (applied?'Hoplite · '+applied+' / '+matches.length+' 已载入':'匹配 Hoplite 道具'):'本地模型 · 资源包';
 const hand=template&&matches.length?'right':A.hand||'right';
 const menu=btn('local-models',title,'box',hand,'wide model-link',title+(matches.length?' · '+copy(matches):''));
 if(!template||!matches.length)return menu;
 const lib=C.modelLibrary(),canRead=desktop&&!lib;
 if(!missing.length&&applied===matches.length)return menu+
  (matches.some(m=>m.approx)?note('已使用本机模型。右侧道具按参考图近似匹配。'):'');
 const cached=matches.some(m=>m.actor.right!==m.key&&lib?.index.has(m.key));
 const prompt=canRead?'从本机读取并套用':cached?'套用已载入模型':'选择本地资源包';
 const current=!applied&&!missing.length&&matches.every(m=>!C.isLocalModel(m.actor.right))?'当前未套用':'已载入 '+applied+' / '+matches.length;
 return '<div class="hoplite-fit"><b>Hoplite · '+current+'</b>'+
  btn(canRead?'model-cache-fit':cached?'model-apply-local':'local-models',prompt,'box',hand,'wide primary')+
  ((canRead||cached)?btn('local-models','其他启动器或 ZIP','folder',hand,'wide flat'):'')+'</div>';
};
function results(){
 const grid=$('local-model-grid'),lib=C.modelLibrary();
 if(!lib||!grid)return;
 const pins=[...C.modelMatches(A.s).map(m=>m.key),...important.map(preferred)];
 const query=phrase.toLowerCase().trim().split(/\s+/).filter(Boolean);
 let list=folder==='tools'?lib.ids.filter(k=>k.startsWith(C.hopliteRoot)):lib.ids;
 list=[...new Set([...pins.filter(k=>list.includes(k)),...list])].filter(k=>(folder==='all'||simple(k))&&(!query.length||query.every(term=>keywords(k).includes(term))));
 const count=36,max=Math.max(1,Math.ceil(list.length/count));
 page=Math.min(page,max-1);
 const visible=list.slice(page*count,(page+1)*count),current=A.actor()?.[side];
 grid.innerHTML=(list.length?section('第 '+(page+1)+' / '+max+' 页 · '+list.length+' 个条目',
  (page?btn('model-page','上一页','','-1','flat'):'')+(page+1<max?btn('model-page','下一页','','1','flat'):''))+
  '<div class="model-tiles">'+visible.map(key=>card('choose-model',key,thumb('item',key,122,106),C.modelName(key),current===key,'正在加载')).join('')+'</div>':
  A.blank('没有找到，试试英文 ID 或切到全部。'));
 A.previews(grid);
}
function render(){
 const lib=C.modelLibrary(),matches=C.modelMatches(A.s),missing=C.missingModels(A.s),canApply=matches.some(m=>lib?.index.has(m.key));
 const used=matches.some(m=>m.actor.right===m.key);
 const needs=matches.length?'<div class="model-match"><div><b>'+esc(A.s.ref)+' · '+esc(A.s.name)+'</b>'+
  note(copy(matches))+'</div>'+(used?btn('model-vanilla','还原原版道具','undo'):'')+(canApply?btn('model-apply','套用到模板','check','','primary'):'')+'</div>':'';
 const info=missing.length?note('未载入的模型 · '+missing.map(C.modelName).join('、')+'。选择对应包后可恢复原来的手持位置。'):'';
 const text=lib?(lib.hoplite?'Hoplite · ':'')+lib.ids.length+' 个模型文件':'把资源包里的道具放进手中';
 const tip=lib?note('仅在本机缓存当前包。工程只记录模型路径和角度，换电脑后需重新载入资源包。'):
  note((desktop?'玩过 Hoplite 的玩家可读取默认 Minecraft 下载缓存，仅读取匹配的资源包。':'')+
  '也可手选包含 assets 的 Java ZIP 或无扩展名缓存包。使用你有权使用的资源。');
 const guide='<details class="model-guide"><summary>使用其他启动器，或找不到缓存？</summary>'+
  note('只需选择对应游戏目录里的 downloads 或 server-resource-packs 文件夹。只在本机查找匹配的 Hoplite 包。')+
  btn('model-directory','选择缓存文件夹','folder')+'</details>';
 const options=lib?'<div class="model-filter">'+search('搜索模型名或 ID，例如 金剑、Midas',phrase,'model-query')+
  (lib.hoplite?bar('model-folder',[['tools','Hoplite 道具'],['all','全部']],folder):'')+'</div><div id="local-model-grid"></div>':'';
 const auto=lib?.hoplite?'<label class="model-auto"><input id="model-auto" type="checkbox" '+(lib.auto?'checked':'')+'> 切换到匹配的模板时，自动套用本地模型</label>':'';
 A.modal('本地模型 · '+(side==='right'?'右手':'左手'),needs+info+
  section(text,lib?imported():'')+tip+guide+btn('mod-library','导入模组模型 · JAR','box','','wide mod-open')+auto+options,
  nativeButton()+fromFile()+'<span class="fill"></span>'+btn('hand','原版物品','box',side)+btn('close','完成'),lib?754:558);
 if(lib){
  results();
  $('model-query').oninput=e=>{phrase=e.target.value;page=0;results()};
  if($('model-auto'))$('model-auto').onchange=async e=>{
   const old=!!lib.auto;
   lib.auto=e.target.checked;
   try{await C.useModelLibrary(lib)}catch(err){lib.auto=old;e.target.checked=old;A.warn(err)}
  };
 }
}
async function run(task){
 if(working)return;
 working=true;
 const request=++generation;
 const dialog=$('modal'),cancel=()=>{if(request===generation){generation++;working=false}};
 dialog.addEventListener('close',cancel);
 try{await task(()=>request===generation&&dialog.open)}
 finally{dialog.removeEventListener('close',cancel);if(request===generation)working=false}
}
async function fitCurrent(valid){
 const original=A.s,matches=await C.resolveMatches(original);
 if(!valid()||A.s!==original)return;
 if(!matches.length){render();A.warn('本机包里没有当前模板所需的模型。请选择其他资源包。');return}
 const total=C.modelMatches(original).length;
 A.close();A.change(()=>C.applyMatches(matches));
 A.toast('Hoplite · 已载入 '+matches.length+' / '+total+' 件道具，可撤销。');
}
async function load(source,apply=false){
 await run(async valid=>{
  A.modal('正在读取本地模型',note('正在索引包内的模型和贴图…'),btn('close','取消'));
  try{
   const file=await source(valid);
   if(!valid()||!file)return;
   if(file.size>160*1024*1024)throw Error('选择的资源包超过 160 MB');
   // Detach from the native File handle so a moved ZIP remains usable.
   const lib=await C.readModelPack(new Blob([await file.arrayBuffer()],{type:'application/zip'}));
   if(!valid())return;
   // Parent-only entries can come first. Keep the current pack until a
   // complete model has actually loaded, even for large archives.
   let good;
   for(let i=0;!good&&i<lib.ids.length;i+=8){
    if(!valid())return;
    good=await Promise.any(lib.ids.slice(i,i+8).map(id=>C.loadModel(id,lib))).catch(()=>null);
   }
   if(!good)throw Error('包内未找到可以读取的 Java 物品模型');
   if(!valid())return;
   lib.auto=lib.hoplite&&(C.modelLibrary()?.auto??true);
   await C.useModelLibrary(lib);
   folder=lib.hoplite?'tools':'all';page=0;phrase='';
   await C.prepareActors(A.s);
   A.refresh(true);
   if(apply&&valid())return await fitCurrent(valid);
   if(valid())render();
  }catch(e){if(valid()){render();A.warn(e)}}
 });
}
const fromCache=async()=>{
 if(!desktop)throw Error('网页版请手动选择 Java 资源包');
 const response=await fetch('/local/hoplite-pack',{cache:'no-store',headers:{'X-AThumbNail-Local':'models'}});
 if(!response.ok)throw Error('默认 .minecraft/downloads 中未找到匹配的 Hoplite 资源包。也可以点「选择资源包」手动载入。');
 return response.blob();
};
A.modelActions={
 'local-models':async hand=>{
  if(!A.actor())throw Error('请先选择人物');
  side=hand==='left'?'left':'right';page=0;phrase='';
  const lib=await C.modelArchiveReady();folder=lib?.hoplite?'tools':'all';render();
 },
 'model-cache':()=>load(fromCache),
 'model-cache-fit':()=>{side='right';return load(fromCache,true)},
 'model-apply-local':()=>run(valid=>{
  A.modal('匹配本地模型',note('正在载入模型和贴图…'),btn('close','取消'));
  return fitCurrent(valid);
 }),
 'model-directory':()=>A.pick('',files=>load(valid=>C.findHopliteFile(files,valid)),{directory:true}),
 'model-file':()=>A.pick('',([file])=>load(()=>file)),
 'model-remove':()=>A.modal('移除本地资源包',note('仅清除 AThumbNail 的模型缓存。原文件会保留，已经使用的本地模型会暂时隐藏，重新载入即可恢复。'),
   btn('local-models','取消','',side)+btn('model-clear','移除','trash','','primary')),
 'model-clear':async()=>{await C.useModelLibrary(null);A.refresh(true);render()},
 'model-page':n=>{page=Math.max(0,page+Number(n));results();$('modal-body').scrollTop=0},
 'model-folder':id=>{folder=id;page=0;render()},
 'model-vanilla':()=>{
  A.close();A.change(()=>C.restoreVanillaHands(A.s));
  A.toast('已还原模板的原版道具，其他改动已保留');
 },
 'model-apply':()=>run(fitCurrent),
 'choose-model':id=>run(async valid=>{
  await C.loadModel(id);
  if(!valid())return;
  const a=A.actor(),fit=C.modelMatches(A.s).find(m=>m.actor===a&&m.key===id&&side==='right');
  A.close();A.hand=side;
  A.change(()=>{if(fit)C.applyMatches([fit]);else if(a[side]!==id)C.equipHand(a,side,id)},false);
 })
};
})();
