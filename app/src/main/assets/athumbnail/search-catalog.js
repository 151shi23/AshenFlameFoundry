// Global result providers. Building a result never starts a texture load,
// changes a selection, or runs a command. Only explicit activation does.
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$}=A;
const kinds={objects:'当前图层',commands:'功能',templates:'模板',places:'背景',players:'玩家',poses:'动作',mob:'生物',particle:'粒子',font:'字体',label:'元素',fx:'特效',item:'物品',block:'方块',ideas:'参考库'};
const glyph={objects:'layers',commands:'search',templates:'grid',places:'mountain',players:'user',poses:'move',mob:'users',particle:'sun',font:'type',label:'sticker',fx:'paint',item:'sticker',block:'box',ideas:'library'};
const world=a=>C.isParticle(a)||a.type==='mob'||a.id==='floating-crystal'||a.type==='resource'&&(a.id.startsWith('item/')||!!C.handBlock(a.id));
const assetType=a=>a.type==='resource'?a.id.split('/')[0]:['mob','particle'].includes(a.type)?a.type:
 ['像素字体','标题字效'].includes(a.group)?'font':'label';
const named=new WeakMap();
function indexed(item,extra='',id=item.id){
 if(!named.has(item))named.set(item,C.searchTerms(item.name,[id,item.group,item.creator,item.ref,item.title,item.author,item.keywords,extra].flat().filter(Boolean).join(' '),id));
 return named.get(item);
}
function browsePanel(step,query,section){
 if(step==='templates')A.favoritesOnly=false;
 if(section)A.bgGroup=section;
 A.run('step',step);A.query=query;A.library();$('choices').scrollTop=0;
 const row=$('choices').querySelector('[data-action=apply-template],.tile');
 if(row){row.focus({preventScroll:true});row.scrollIntoView({block:'nearest'})}
}
async function place(asset,d,solid=false){
 const resource=asset.type==='resource',key=asset.id,pack=C.pack,source=A.s;
 if(resource){
  if(d||solid)await C.prepareItems([key]);
  else if(!C.handBlock(key))await C.loadTexture(key);
  if(A.space!==d||C.pack!==pack||source!==A.s||d?.loading)return;
 }
 if(d){
  A.run('finder-pane','stage');
  const layer=resource?C.labelLayer('resource-icon',{resource:key,solid:true}):C.labelLayer(key);
  d.staging.addLayer(layer);
 }else A.placeLabel(resource?'resource-icon':key,false,resource?{resource:key,solid}:C.defaultTitle(key));
}
function catalog(d,tools){
 const all=[],current=d?d.draft.actors.find(a=>a.id===d.staging.id()):A.actor();
 const selected=d?current:A.selected().kind==='actor'?current:null;
 const add=(kind,name,hint,terms,verb,exec,other={})=>all.push({kind,name,hint,terms,verb,exec,glyph:glyph[kind],group:kinds[kind],...other});
 const objects=(name,hint,id,exec,words,preview)=>add('objects',name,hint,C.searchTerms(name,'图层 对象 '+words+' '+id),'选中',exec,{id,preview});
 const labels=a=>[a.name,a.player,a.skin,a.id,a.resource,a.text?.slice?.(0,70),C.byLabel[a.id]?.name].filter(Boolean).join(' ');
 for(const action of tools)all.push({...action,kind:'commands',verb:'打开'});
 if(d){
  for(const cam of [{id:'',name:'主视角'},...d.cameras.list()])objects(cam.name,'选择为输出机位',cam.id,()=>d.cameras.command('select',cam.id),'摄像机 相机 镜头 camera');
  const dim=C.sceneDimension(d.data),placed=new Set(d.stands.filter(p=>p.dim===dim).map(p=>p.id));
  for(const a of C.stageSubjects(d.draft)){
   const id=C.subjectId(a);if(!placed.has(id)&&!d.newIDs.includes(id))continue;
   const rule=C.objectRule(d,id),name=C.sceneTitle(d,a);
   objects(name,(rule.group?rule.group+' · ':'')+(placed.has(id)?'场景对象':'等待放置')+(rule.editor===false?' · 编辑器已隐藏':''),
    id,()=>d.staging.choose(id),labels(a)+' '+(rule.group||''));
  }
  for(const t of d.teams)if(t.dim===dim)objects(t.name,'人群 · '+t.points.length+' 人',t.id,()=>d.staging.openTeams(t.id),'人群 队伍 阵型 crowd');
 }else{
  const s=A.s;
  for(const a of s.actors)objects(a.name,'玩家'+(a.visible?'':' · 已隐藏'),a.id,()=>A.run('select',a.id),labels(a),['actor',a.id]);
  if(s.army.show)objects('人群队列','当前人群','army',()=>A.run('select','army'),'军队');
  for(const a of s.labels)objects(C.elementName(a)||'自定义元素',(a.text||C.byLabel[a.id]?.group||'画布元素')+(a.visible===false?' · 已隐藏':''),
   a.uid,()=>A.run('select',a.uid),labels(a),['current-label',a.uid]);
  for(const a of s.fx)objects(C.fxById[a.id]?.name||'光影效果','当前特效',a.uid,()=>{A.run('look');A.run('select-fx',a.uid)},a.id+' 光影 特效',['fx',a.id]);
  objects(s.background.name||'背景','当前背景','bg',()=>A.run('select','bg'),'背景',['bg','']);
 }
 for(const t of C.templateOptions)add('templates',t.name,t.id+' · '+t.creator+' · '+t.group,indexed(t,'模板 封面'),'查看模板',
  ()=>browsePanel('templates',t.id),{id:t.id,photo:C.local.cards[t.id]||C.local.photos[t.plate],flat:true});
 for(const [type,caption,pool] of [['plates','即用背景',C.local.plates],['buildings','建筑',C.buildings],['scenes','自然地形',C.scenes]]){
  for(const b of pool){
   const id=b.ref||b.id;
   add('places',b.name,caption+' · '+id,indexed(b,caption+' 背景',id),'查看背景',
    ()=>browsePanel('backgrounds',id,type),{id,photo:type==='plates'?A.photoPath(b):type==='buildings'?C.local.photos[b.plate]:null,flat:true});
  }
 }
 for(const a of C.skinStyles){
  const verb=d?'添加玩家':current?'换肤':'新增玩家';
  add('players',a.name,d?'添加后点选落脚位置':current?'为「'+current.name+'」更换皮肤':'以此皮肤创建玩家',indexed(a,'玩家 皮肤 player skin'),verb,()=>{
   if(d){A.run('finder-pane','stage');d.staging.addPlayer(a.id)}
   else if(!current)A.addCharacter(a.name,actor=>C.setSkin(actor,{skin:a.id,slim:C.skinSlim(a.id),outer:true,player:''}));
   else{A.run('actor-tab','skin');A.run('pick-skin',a.id)}
  },{id:a.id,preview:['pick-skin',a.id]});
 }
 for(const a of C.poses){
  add('poses',a.name,(a.group||'动作')+' · '+(current?'应用到「'+current.name+'」':'新建玩家并套用'),indexed(a,'玩家 动作 姿势 pose'),'套用动作',()=>{
   if(d){
    A.run('finder-pane','stage');
    if(!current&&!d.staging.addPlayer())return;
    if(current)d.staging.choose(current.id);
    const pick=$('lens').querySelector('[data-setting="pose"]');
    if(!pick)throw Error('请在场景里选中玩家后再套用动作');
    pick.value=a.id;pick.dispatchEvent(new Event('change',{bubbles:true}));
   }else if(!current)A.addCharacter('主角',actor=>C.changePose(actor,a.id,true));
   else{A.run('actor-tab','pose');A.run('pose',a.id)}
  },{id:a.id,preview:['pose',a.id]});
 }
 const lib=C.searchLibrary();
 const ids=new Set(lib.entries.map(e=>e.id));
 const extra=C.spatialChoices().filter(id=>!ids.has(id)).map(C.searchResource);
 for(const a of [...lib.entries,...extra]){
  const kind=assetType(a),three=world(a),resource=a.type==='resource',id=a.id;
  const key=kind==='particle'?C.particleKey(a):kind==='mob'?C.mobSpecies[id]:id;
  const detail=[C.assetFacet(a)||a.group,key].filter(Boolean).join(' · ');
  const action=resource&&C.handBlock(id)&&!C.texSrc(id);
  add(kind,a.name,detail,C.assetTerms(a),d&&three?'放进场景':action?'添加立体方块':'加到画布',()=>place(a,d,!!action),{
   id,asset:a,flat:!three,preview:resource?['item',id]:['label',id],
   equip:resource&&three&&selected?selected:null,solid:!d&&resource&&three&&!action?()=>place(a,d,true):null
  });
 }
 for(const a of C.fx)add('fx',a.name,a.category,indexed(a,'特效 '+a.category+' '+a.family),'添加特效',()=>{A.run('look');A.run('fx',a.id)},
  {id:a.id,preview:['fx',a.id],flat:true});
 for(const hit of all){
  if(d&&hit.flat){
   hit.verb='转到 2D';hit.hint+=' · 2D 画布使用';
   hit.exec=async()=>{
    const key=hit.kind,query=['templates','places'].includes(key)?hit.id:hit.name;
    await A.viewActions['use-view']();
    if(!A.space&&A.canOpenProject())A.findActions['find-tool']({kind:key,query});
   };
  }
 }
 return all;
}
A.searchKinds=kinds;
A.searchCatalog=catalog;
A.ideaHits=q=>C.searchReferences(q).map(a=>({
 kind:'ideas',group:'参考库',id:a.ref,glyph:'library',name:a.ref+' · '+a.author,
 hint:a.title||[a.domain,a.layout].filter(Boolean).join(' · '),verb:'查看参考',
 exec:()=>A.run('ideas',a.ref)
}));
})();
