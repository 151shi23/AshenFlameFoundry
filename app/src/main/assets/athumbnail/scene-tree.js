/* The outliner shares IDs and selection with the viewport. Never filter
   the underlying project to simulate solo, temporary hide or shot masks. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,icon}=A;
const viewNames={players:'人物',creatures:'生物',crowds:'人群',blocks:'方块',props:'道具',particles:'粒子'};
const packKey='athumbnail.scene.outliner.1';
const glyph={players:'user',creatures:'bone',crowds:'users',blocks:'box',props:'sticker',particles:'sun'};
const entryKind=a=>!a.uid?'players':Object.hasOwn(C.mobs,a.id)?'creatures':C.isStageBlock(a)?'blocks':C.isParticle(a)?'particles':'props';
const button=(act,title,mark,on,extra='')=>`<button type="button" data-tree-action="${act}" aria-label="${title}" title="${title}" ${on==null?'':'aria-pressed="'+on+'"'} ${extra}>${mark}</button>`;
const small=(act,title,i,on,extra='')=>button(act,title,icon(i),on,'class="tree-icon" '+extra);
const safe=s=>s.replace(/[<>\u0000-\u001f]/g,'').trim().slice(0,48);
const rule=C.objectRule;
const same=(a,b)=>a.length===b.length&&a.every(k=>b.includes(k));
C.sceneTitle=(d,a)=>rule(d,C.subjectId(a)).name||(a.uid?C.elementName(a):a.name);
A.mountOutliner=(d,controls)=>{
 const root=document.createElement('div');
 root.id='scene-tree';root.className='scene-tree';$('finder-pane').after(root);
 root.innerHTML=`<header><button type="button" data-tree-action="toggle" aria-controls="tree-list">${icon('next')}<b>场景对象</b><small></small></button>
  ${small('find','筛选场景对象','search')+small('add','添加场景对象','plus')}</header>
  <div id="tree-list">
   <div class="tree-add" hidden></div>
   <input type="search" placeholder="搜名称、分组、类型" aria-label="筛选场景对象" maxlength="60" hidden>
   <div class="tree-scroll scroll"></div>
   <div class="tree-edit" hidden></div>
   <div class="tree-buttons"></div>
  </div>`;
 const pane=root.querySelector('#tree-list'),scroll=root.querySelector('.tree-scroll'),filter=root.querySelector('input'),
  add=root.querySelector('.tree-add'),edit=root.querySelector('.tree-edit'),bar=root.querySelector('.tree-buttons'),
  toggle=root.querySelector('[data-tree-action=toggle]');
 const fold=new Set(['shots']);
 let expanded=true,batch=[],marker='',groups=[],last='',manage=false;
 try{expanded=localStorage.getItem(packKey)!=='closed'}catch{}
 const status=t=>$('find-status').textContent=t;
 const dim=()=>C.sceneDimension(d.data);
 const cams=()=>d.cameras.list();
 const active=()=>d.cameras.active();
 const current=()=>d.staging.team()?[d.staging.team()]:d.staging.ids();
 function rows(){
  const subjects=new Map(C.stageSubjects(d.draft).map(a=>[C.subjectId(a),a]));
  const out=[];
  for(const p of d.stands){
   const a=subjects.get(p.id);if(!a||p.dim!==dim())continue;
   out.push({key:p.id,a,p,name:C.sceneTitle(d,a),kind:entryKind(a)});
  }
  for(const t of d.teams)if(t.dim===dim())out.push({key:t.id,team:t,name:t.name,kind:'crowds'});
  return out;
 }
 const ids=()=>rows().map(x=>x.key);
 const checked=(entry,k)=>{
  const r=rule(d,entry.key);
  if(k==='shot')return !r.except?.includes(active());
  if(k==='locked'&&entry.team)return entry.team.locked;
  return (k==='editor'||k==='output')?r[k]!==false:!!r[k];
 };
 function rowHTML(x,selected){
  const k=x.key,r=rule(d,k),visible=checked(x,'editor'),shot=checked(x,'shot'),render=checked(x,'output'),lock=checked(x,'locked');
  const off=!visible||d.solo.size&&!d.solo.has(k)||x.team?.visible===false||x.a?.visible===false;
  const desc=esc(x.name+' · '+viewNames[x.kind]+(x.team?' · '+x.team.points.length+' 人':'')+(r.keep?' · 始终渲染':''));
  return `<div data-tree-id="${esc(k)}" class="tree-row${selected?' is-selected':''}${off?' dim':''}">
   <button type="button" class="tree-name" title="${desc} · 双击重命名，Shift 多选" data-tree-action="pick" aria-pressed="${selected}">${icon(glyph[x.kind])}<span class="cut">${esc(x.name)}</span>${r.keep?'<i>常显</i>':''}${x.team?'<small>'+x.team.points.length+'</small>':''}</button>
   ${small('editor','编辑器可见',visible?'eye':'hide',visible)}
   ${small('output','参与最终渲染','camera',render)}
   ${small('shot','在当前机位输出','check',shot,render?'':'disabled')}
   ${small('locked','锁定变换',lock?'lock':'unlock',lock)}</div>`;
 }
 function section(title,code,children,groupKeys=[]){
  if(!children)return '';
  const i=groups.push(groupKeys)-1;
  return `<details data-branch="${esc(code)}" ${fold.has(code)&&!filter.value?'':'open'}><summary><span class="cut">${esc(title)}</span>${groupKeys.length?button('branch','选中整组',groupKeys.length+' 项',null,'data-index="'+i+'"'):''}</summary>${children}</details>`;
 }
 function camerasHTML(q){
  const list=[{id:'',name:'主视角'},...cams()].filter(k=>C.matches(k.name,'机位 摄像机 camera',q));
  return section('摄像机','shots',list.map(k=>{
   const sel=active()===k.id;
   return `<div class="tree-row shot-row" data-tree-camera="${esc(k.id)}">
    ${button('camera','设为输出机位',icon('camera')+'<span class="cut">'+esc(k.name)+'</span>'+(sel?'<i>输出</i>':''),sel,'class="tree-name"')}
    ${k.id?small('cam-rename','重命名摄像机','pen')+small('cam-show','显示机位标记','eye',!k.hidden)+small('cam-lock','锁定机位',k.locked?'lock':'unlock',k.locked):''}
   </div>`;
  }).join(''));
 }
 function sync(force=false){
  root.hidden=!['stage','camera'].includes(d.pane);
  if(root.hidden)return;
  const entries=rows(),keys=new Set(entries.map(o=>o.key)); // current dimension only
  const selection=current().filter(k=>keys.has(k)),sel=selection.join('|');
  const switching=sel!==marker;
  if(switching){batch=[];marker=sel;edit.hidden=true;manage=false}
  batch=batch.filter(k=>keys.has(k));
  for(const k of d.solo)if(!keys.has(k))d.solo.delete(k);
  pane.hidden=!expanded;root.classList.toggle('expanded',expanded);toggle.setAttribute('aria-expanded',String(expanded));
  const selected=batch.length?batch:selection;
  const chosen=entries.filter(o=>selected.includes(o.key));
  root.querySelector('header small').textContent=d.solo.size?'隔离 '+d.solo.size:entries.length+' 项';
  if(!expanded)return;
  const q=filter.value.toLowerCase().trim();
  const token=JSON.stringify([entries.map(x=>[x.key,x.name,x.kind,x.a?.visible,x.team?.points.length,x.team?.visible,x.team?.locked]),selected,d.objects,[...d.solo],active(),cams().map(c=>[c.id,c.name,c.locked,c.hidden]),q]);
  if(!force&&last===token)return;
  last=token;
  const top=scroll.scrollTop;
  groups=[];
  const list=new Map();
  for(const x of entries){
   const g=rule(d,x.key).group;
   const label=g||viewNames[x.kind],id=g?'group:'+g:x.kind;
   if(!C.matches(x.name,[label,x.key,viewNames[x.kind],x.a?.resource,x.a?.id,x.a?.skin,C.byLabel[x.a?.id]?.name].filter(Boolean).join(' '),q))continue;
   if(!list.has(id))list.set(id,{label,items:[]});
   list.get(id).items.push(x);
  }
  const shot=esc(cams().find(k=>k.id===active())?.name||'主视角');
  const heading=`<div class="tree-meta"><span class="cut" title="输出机位">${icon('camera')} ${shot}</span><span title="编辑器可见">编辑</span><span data-en-short="Out" title="参与最终渲染">输出</span><span data-en-short="Cam" title="当前摄像机可见">机位</span><span title="锁定变换">锁定</span></div>`;
  scroll.innerHTML=heading+camerasHTML(q)+[...list].map(([k,g])=>section(g.label,k,g.items.map(x=>rowHTML(x,selected.includes(x.key))).join(''),g.items.map(x=>x.key))).join('')+
   (q&&!list.size?'<small>没有匹配的场景对象</small>':'');
  scroll.scrollTop=top;
  if(switching&&selection.length)reveal();
  for(const n of scroll.querySelectorAll('details'))n.ontoggle=()=>{if(!filter.value&&n.isConnected)fold[n.open?'delete':'add'](n.dataset.branch)};
  const one=selected.length===1;
  bar.innerHTML=(selected.length?
   button('locate','定位对象 (F)',icon('focus')+'定位')+
   (d.solo.size?button('unsolo','退出单独显示','全部显示',true):button('solo','单独显示 · 仅影响布景','单独显示',false))+
   button('manage','分组、重命名与始终渲染','管理'+icon('down'),null,'aria-expanded="'+manage+'" aria-controls="tree-actions"')+
   '<div class="tree-actions" id="tree-actions" '+(manage?'':'hidden')+'>'+
   button('keep','始终渲染 · 保留墙体遮挡','始终渲染',chosen.every(x=>checked(x,'keep')))+
   button('group','新建分组或移入现有分组','分组')+
   (one?button('rename','重命名','重命名'):'<small>已选 '+selected.length+' 项</small>')+'</div>':
   d.solo.size?button('unsolo','退出单独显示','全部显示',true):'');
  bar.hidden=!bar.innerHTML;
 }
 function reveal(){
  if(!expanded||root.hidden)return;
  const focused=scroll.querySelector('.tree-row.is-selected');
  if(!focused?.offsetHeight)return;
  const box=scroll.getBoundingClientRect(),item=focused.getBoundingClientRect();
  const top=box.top+scroll.querySelector('.tree-meta').offsetHeight;
  if(item.top<top)scroll.scrollTop-=top-item.top;
  else if(item.bottom>box.bottom)scroll.scrollTop+=item.bottom-box.bottom+3;
 }
 const viewport=new ResizeObserver(reveal);
 viewport.observe(scroll);
 function show(open=true){
  expanded=open;
  try{localStorage.setItem(packKey,open?'open':'closed')}catch{}
  sync(true);
 }
 function select(keys){
  const targets=rows().filter(r=>keys.includes(r.key)),valid=targets.map(r=>r.key),cast=targets.filter(x=>x.a).map(o=>o.key);
  if(cast.length)d.staging.choose(cast.at(-1),cast);
  else if(targets.length)d.staging.openTeams(valid.at(-1));
  else d.staging.choose('');
  marker=current().filter(k=>ids().includes(k)).join('|');batch=valid;sync(true);
 }
 function apply(change){
  if(d.loading||d.staging.busy())return;
  d.nav.release();d.history.flush();
  change();
  d.staging.refreshTree();controls();sync(true);d.history.flush();d.render();
 }
 function mutable(k){
  if(!Object.hasOwn(d.objects,k))Object.defineProperty(d.objects,k,{value:{},enumerable:true,configurable:true,writable:true});
  return d.objects[k];
 }
 function patch(key,targets){
  const entries=rows().filter(x=>targets.includes(x.key));
  if(!entries.length)return;
  const value=!entries.every(x=>checked(x,key));
  apply(()=>{
   for(const x of entries){
    const r=mutable(x.key);
    if(key==='shot'){
     const hidden=new Set(r.except||[]);
     if(value)hidden.delete(active());else hidden.add(active());
     r.except=[...hidden];
    }else if(key==='locked'&&x.team)x.team.locked=value;
    else{
     r[key]=value;
     if(value&&(key==='editor'||key==='output')&&(x.team||x.a).visible===false)(x.team||x.a).visible=true;
    }
   }
   if(key==='locked'&&value)d.staging.stopTransform();
  });
 }
 function editor(kind,targets){
  const multi=kind==='group',cam=kind==='cam-rename',id=targets[0],objects=rows();
  const current=cam?cams().find(c=>c.id===id)?.name:multi?rule(d,id).group:objects.find(x=>x.key===id)?.name;
  const options=[...new Set(objects.map(x=>rule(d,x.key).group).filter(Boolean))];
  edit.innerHTML=`<input type="text" maxlength="${cam?36:multi?24:32}" aria-label="${multi?'分组名称':'对象名称'}" placeholder="${multi?'输入组名，留空取消分组':'输入名称'}" value="${esc(current||'')}" ${multi?'list="scene-groups"':''}>
   <datalist id="scene-groups">${options.map(n=>'<option value="'+esc(n)+'"></option>').join('')}</datalist>${small('save-name','确认','check')+small('cancel-name','取消','close')}`;
  edit.hidden=false;
  const input=edit.querySelector('input');input.select();
  const submit=()=>{
   const name=safe(input.value);
   if(!name&&!multi){input.focus();return}
   edit.hidden=true;
   if(cam)d.cameras.patch(id,{name});
   else apply(()=>{
    for(const x of objects.filter(x=>targets.includes(x.key))){
     const r=mutable(x.key);
     if(multi){if(name)r.group=name;else delete r.group}
     else if(x.team)x.team.name=name.slice(0,30);
     else if(!x.a.uid)x.a.name=name;
     else r.name=name;
    }
   });
   if(name&&multi)fold.delete('group:'+name);sync(true);
  };
  edit.querySelector('[data-tree-action=save-name]').onclick=submit;
  edit.querySelector('[data-tree-action=cancel-name]').onclick=()=>{edit.hidden=true};
  input.onkeydown=e=>{
   if(e.isComposing)return;
   if(e.key==='Enter'){e.preventDefault();submit()}
   if(e.key==='Escape'){e.preventDefault();e.stopPropagation();edit.hidden=true;$('worldview').focus()}
  };
 }
 function locate(){
  const target=d.teams.find(t=>t.id===d.staging.team());
  if(target?.points.length){
   const mean=i=>target.points.reduce((a,p)=>a+p[i],0)/target.points.length-d.data.origin[i];
   const at=[mean(0),mean(1)+target.height*.45,mean(2)];
   const r=target.points.reduce((m,p)=>Math.max(m,Math.hypot(p[0]-d.data.origin[0]-at[0],p[2]-d.data.origin[2]-at[2])),1);
   d.nav.release();d.selected=-1;d.opt={...d.opt,at,angle:d.opt.angle,elevation:28,distance:Math.max(6,r*2.65),fly:false,eye:false,side:0,shiftY:360};
   controls();d.render();return;
  }
  if(d.stands.some(p=>p.id===d.staging.id()))d.staging.frame();
  else status('先放置一个场景对象');
 }
 root.onclick=e=>{
  const btn=e.target.closest('button'),act=btn?.dataset.treeAction;if(!act||d.loading)return;
  const key=btn.closest('[data-tree-id]')?.dataset.treeId,camera=btn.closest('[data-tree-camera]')?.dataset.treeCamera;
  const selected=batch.length?batch:current().filter(k=>ids().includes(k));
  const targets=key&&!selected.includes(key)?[key]:selected;
  if(act==='toggle'){show(!expanded);return}
  if(act==='manage'){manage=!manage;sync(true);bar.querySelector('[data-tree-action=manage]')?.focus({preventScroll:true});return}
  if(act==='add'){
   show();add.hidden=!add.hidden;
   add.innerHTML=['玩家','生物','人群','方块','道具','粒子','摄像机'].map((name,i)=>button('insert',name,name,null,'data-insert="'+['player','mob','team','block','item','particle','camera'][i]+'"')).join('');
   return;
  }
  if(act==='insert'){
   add.hidden=true;
   if(btn.dataset.insert==='camera')d.cameras.command('add');
   else{
    $('space-search').value='';
    document.querySelector('[data-shelf="'+btn.dataset.insert+'"]')?.click();
    $('space-shelf').scrollTop=0;$('space-search').focus();
   }
   return;
  }
  if(act==='find'){show();filter.hidden=!filter.hidden;if(!filter.hidden)filter.focus();else{filter.value='';sync(true)}return}
  if(act==='camera'){d.cameras.command('select',camera);sync(true);return}
  if(act==='cam-rename'){editor(act,[camera]);return}
  if(act==='cam-lock'||act==='cam-show'){
   const field=act==='cam-lock'?'locked':'hidden';d.cameras.patch(camera,{[field]:!cams().find(c=>c.id===camera)[field]});return;
  }
  if(act==='branch'){e.preventDefault();select(groups[btn.dataset.index]);return}
  if(act==='pick'){
   if(e.detail===2){editor('rename',[key]);return}
   select(e.shiftKey||e.ctrlKey||e.metaKey?selected.includes(key)?selected.filter(k=>k!==key):[...selected,key]:[key]);
  }else if(act==='locate')locate();
  else if(act==='group'||act==='rename'){manage=false;sync(true);editor(act,targets)}
  else if(act==='solo'||act==='unsolo'){
   d.solo=act==='unsolo'||same(targets,[...d.solo])?new Set():new Set(targets);
   d.render();sync(true);
  }else if(['editor','output','shot','keep','locked'].includes(act))patch(act,targets);
 };
 filter.oninput=()=>sync();
 function open(output=false){
  if(!['stage','camera'].includes(d.pane)){d.pane='stage';controls()}
  show();root.closest('.space-inspector').scrollTop=0;
  if(output)status('点「输出」控制全部机位，点「机位」只改当前输出。');
 }
 sync();
 return {open,sync,locate,close:()=>viewport.disconnect()};
};
})();
