/* A single draft is committed to history on Apply. Clickable cells and the
   exported image always use coordinates from the same pack layout. */
(()=>{
'use strict';
const C=window.CoverStudio,G=C.gameUI,A=C.app,{$,esc,btn,icon,option}=A;
const align={left:'左对齐',center:'居中',right:'右对齐'};
const field=(title,key,u,type='text',opts)=>`<label class="gui-control"><span>${esc(title)}</span>${type==='select'?`<select data-gkey="${key}">${option(opts,u[key])}</select>`:
 `<input data-gkey="${key}" type="${type}" ${type==='checkbox'?u[key]?'checked':'':`value="${esc(String(u[key]))}"`}
 ${type==='number'?`min="${opts[0]}" max="${opts[1]}" step="1"`:type==='text'?'maxlength="48"':''}>`}</label>`;
const act=(key,label,ic='')=>`<button type="button" data-gdo="${key}">${ic?icon(ic):''}${label}</button>`;
const section=t=>`<b class="gui-section">${t}</b>`;
const row=(...cols)=>`<div class="gui-row">${cols.join('')}</div>`;
const group=(o,fields)=>fields.map(([name,key,type,opts])=>field(name,key,o,type,opts)).join('');
// Keep the short in-game title in the crafting window, but index the
// Chinese library label as well as the Vanilla ID in both search modes.
const itemName=key=>key==='block/tnt'?'TNT':C.resourceName(key);
function items(){
 const models=new Set(C.inventoryIcons.blocks());
 // Face textures from the pack (e.g. furnace_top) are not inventory
 // items. Keep saved keys readable but do not present cut-up models.
 const states=C.vanilla.models(C.pack.version)?.states;
 const sprites=C.pack.names.filter(k=>k.startsWith('block/')&&
  (!states||states.has(k.slice(6))||C.pack.custom?.assets?.[k]));
 const keys=new Set([...C.gameItems,...C.handBlocks.map(k=>'block/'+k),...C.paletteItems.map(k=>
  k==='item/crossbow_standby'?'item/crossbow':k),...models,...sprites]);
 return [...keys].filter(key=>C.resourcePattern.test(key)&&(C.handBlock(key)||C.texSrc(key)||models.has(key)||key==='item/shield'))
  .map(key=>{
   const name=itemName(key),alias=key==='block/tnt'?' 火药 爆炸物':key.endsWith('_slab')?' 半砖 半方块':key.endsWith('_stairs')?' 阶梯':'';
   return {key,name,term:C.searchTerms(C.resourceName(key),key+' '+key.replace(/[_/]/g,' ')+alias,key.split('/').pop())};
  });
}
G.inventoryItems=items;
A.editGameUI=()=>{
 const {obj,kind}=A.selected(),s=G.specs[obj?.id];if(kind!=='label'||!s)return;
 const craft=obj.id==='gui-craft';
 const isSlot=!!s.coords,hot=s.kind==='hotbar',button=s.kind==='button',tip=s.kind==='tooltip',menu=s.kind==='menu';
 let u=structuredClone(obj.gui),active=0,generation=0,from=-1,clip,query='',batch=60,dead=false,changeId=0,pending=0;
 const past=[],future=[];
 let editing=null,resources=isSlot?items():[];
 const shortcuts=isSlot?'单击选择格子，拖动互换。右键清空，Shift 点击复制上一格。':'点预览里的按钮，编辑这一行。';
 A.modal('编辑游戏界面 · '+s.name,`<div id="gui-editor">
  <div class="gui-left"><section class="gui-preview">
   <div class="gui-canvas" id="gui-canvas"></div>
   <div class="gui-legend">${icon(isSlot?'box':'type')}<span>${shortcuts}</span></div>
  </section><section id="gui-common"></section></div>
  <aside class="gui-right">
   ${craft?`<div class="gui-mode">
    <div class="gui-tabs" role="group" aria-label="选择物品或配方">
     <button type="button" data-gmode="items">物品</button><button type="button" data-gmode="recipes">配方书</button>
    </div>
    <label title="按九宫格自动更新成品，手动改成品即关闭"><input id="gui-auto" type="checkbox">自动匹配成品</label>
   </div>`:''}
   <div id="gui-selection"></div>
   ${isSlot?`<div class="gui-query">${A.search('搜索物品、方块或英文 ID','','gui-query')}</div>
   <div class="gui-list scroll" id="gui-items"></div>`:''}
  </aside>
 </div>`,`<div class="gui-history">${act('undo','撤销','undo')}${act('redo','重做','redo')}${act('reset','恢复默认')}</div>
   <span class="fill"></span>${btn('close','取消')}<button class="primary" id="gui-apply">${icon('check')}应用到画布</button>`,999);
 const root=$('gui-editor'),view=$('gui-canvas'),common=$('gui-common'),right=$('gui-selection'),list=$('gui-items'),apply=$('gui-apply');
 const activeObject=()=>(isSlot?u.slots:u.rows)[active];
 // Results are ordinary editable stacks. Matching is an opt-in tool for
 // this editing session. A project never changes when the book loads.
 const craftState=craft?{mode:'items',query:{items:'',recipes:''},auto:false,loading:false,category:'all'}:null;
 const autoButton=$('gui-auto'),queryField=$('gui-query');
 const categories={all:'全部',equipment:'装备',building:'建筑',redstone:'红石',misc:'其他'};
 function indexBook(){
  const b=G.crafting.catalogue(craftState.source,resources.map(e=>e.key));
  for(const recipe of b.list){
   recipe.name=itemName(recipe.key);
   recipe.parts=[...new Set(recipe.inputs.map(a=>itemName(a[0])))].join('、');
   recipe.term=C.searchTerms(C.resourceName(recipe.key),recipe.parts+' '+recipe.id.replaceAll('_',' '),recipe.id);
  }
  craftState.book=b;
 }
 function updateBookControls(){
  if(!craft)return;
  const recipes=craftState.mode==='recipes';
  root.classList.toggle('gui-book-open',recipes);
  for(const b of root.querySelectorAll('[data-gmode]'))b.setAttribute('aria-pressed',String(b.dataset.gmode===craftState.mode));
  autoButton.checked=craftState.auto||autoButton.disabled;
  const toggle=view.querySelector('[data-gdo=book]');
  if(toggle)toggle.setAttribute('aria-pressed',String(recipes));
  queryField.placeholder=recipes?'搜索成品、材料或配方 ID':'搜索物品、方块或英文 ID';
  queryField.setAttribute('aria-label',queryField.placeholder);
  list.classList.toggle('gui-recipes',recipes);
 }
 async function loadBook(){
  if(craftState.book)return true;
  if(craftState.loading)return craftState.loading;
  craftState.error=false;
  craftState.loading=G.crafting.load(C.pack.version).then(source=>{
   if(dead)return false;
   craftState.source=source;indexBook();return true;
  }).catch(()=>{
   craftState.error=true;return false;
  }).finally(()=>{
   craftState.loading=null;
   if(!dead&&craftState.mode==='recipes'){choices();search()}
  });
  return craftState.loading;
 }
 function setMode(mode){
  if(!craft||mode===craftState.mode)return;
  craftState.query[craftState.mode]=query;
  craftState.mode=mode;query=queryField.value=craftState.query[mode];
  batch=60;list.scrollTop=0;editing=null;
  if(mode==='recipes')loadBook();
  choices();search();
 }
 function updateResult(...touched){
  if(!craftState?.auto)return;
  // An explicit output edit always wins over the matcher.
  if(touched.includes(9)){craftState.auto=autoButton.checked=false;return}
  if(!touched.some(i=>i>=0&&i<9))return;
  const match=craftState.book.find(u.slots);
  const result=u.slots[9]=match?G.stack(match.key,match.count):G.stack();
  if(!match)return;
  pending++;status();
  C.inventoryIcons.prepare([match.key]).then(()=>{
   if(!dead&&u.slots[9]===result){render();choices()}
  }).catch(e=>{if(!dead)A.warn(e)}).finally(()=>{pending--;if(!dead)status()});
 }
 async function chooseRecipe(id){
  const entry=craftState.book?.list.find(r=>r.id===id);if(!entry)return;
  const next=G.crafting.fill(entry),keys=next.map(s=>s.resource).filter(Boolean),n=++changeId;
  pending++;status();
  try{
   await C.inventoryIcons.prepare(keys);
   if(dead||n!==changeId)return;
   if(keys.some(key=>!C.inventoryIcons.icon(key)))throw Error('当前材质包缺少配方所需的贴图');
   remember();u.slots.splice(0,10,...next);active=9;
   if(craftState.mode!=='items')setMode('items');else choices();
   render();
  }catch(e){if(!dead)A.warn(e)}
  finally{pending--;if(!dead)status()}
 }
 function recipeList(run){
  const {book,error,category}=craftState;
  if(!book){
   list.innerHTML=error?'<small>配方读取失败。可重试或在材质包中导入客户端 JAR，仍可手动摆放物品。</small>'+act('retry','重试'):'<small>正在读取原版配方…</small>';
   return;
  }
  const pool=category==='all'?book.list:book.list.filter(r=>r.category===category);
  const results=C.findEntries(pool,query,r=>r.term);
  for(const entry of results.slice(0,batch)){
   const b=document.createElement('button');
   b.type='button';b.dataset.recipe=entry.id;
   b.title=entry.name+' × '+entry.count+' · '+entry.parts+' · '+entry.id;
   b.innerHTML='<canvas width="64" height="64"></canvas><span><b>'+esc(entry.name)+(entry.count>1?' × '+entry.count:'')+'</b><small>'+esc(entry.parts)+'</small></span>';
   list.append(b);
   C.inventoryIcons.prepare([entry.key]).then(()=>{
    if(dead||run!==generation)return;
    const g=b.firstChild.getContext('2d');g.imageSmoothingEnabled=false;
    G.icon(g,G.stack(entry.key),0,0,64);
   }).catch(()=>{b.disabled=true});
  }
  if(!results.length)list.innerHTML='<small>没有匹配的配方。试试成品名，或切回物品手动摆放。</small>';
  else if(results.length>batch)list.insertAdjacentHTML('beforeend',act('more','显示更多 · 共 '+results.length+' 项'));
 }
 function status(){
  $('modal-actions').querySelector('[data-gdo="undo"]').disabled=!past.length;
  $('modal-actions').querySelector('[data-gdo="redo"]').disabled=!future.length;
  apply.disabled=!!pending;
 }
 function remember(control){
  if(!control||editing!==control){
   past.push([structuredClone(u),active,craftState?.auto]);if(past.length>80)past.shift();future.length=0;
  }
  editing=control||null;status();
 }
 function render(){
  const {c,regions}=G.draw({...obj,gui:u});
  if(dead)return;
  if(active>=regions.length)active=0;
  view.style.aspectRatio=c.width+'/'+c.height;
  view.style.setProperty('--gui-aspect',c.width/c.height);
  view.style.setProperty('--gui-ideal',Math.round(c.width/c.height*(craft&&u.bag?498:isSlot?328:300))+'px');
  const focus=A.keepFocus(view);
  view.replaceChildren(c);
  if(craft&&u.recipeButton){
   const [x,y,w,h]=G.recipeButton;
   const b=document.createElement('button');b.type='button';b.title='配方书';
   b.setAttribute('aria-label','切换配方书');b.dataset.gdo='book';
   Object.assign(b.style,{left:x*400/c.width+'%',top:y*400/c.height+'%',width:w*400/c.width+'%',height:h*400/c.height+'%'});
   view.append(b);
  }
  updateBookControls();
  for(const [i,[x,y,w,h]] of regions.entries()){
   const b=document.createElement('button'),entry=(isSlot?u.slots:u.rows)[i];
   const caption=isSlot?((craft&&i===9?'成品':'槽位 '+(i+1))+' · '+(entry.resource?itemName(entry.resource)+' × '+entry.count:'空')):entry.text||'第 '+(i+1)+' 行';
   b.type='button';b.title=caption;b.setAttribute('aria-label',caption);
   b.setAttribute('aria-pressed',String(i===active));b.dataset.gslot=i;b.draggable=isSlot;
   Object.assign(b.style,{left:x*400/c.width+'%',top:y*400/c.height+'%',width:w*400/c.width+'%',height:h*400/c.height+'%'});
   view.append(b);
  }
  focus?.();status();
 }
 function settings(){
  if(craft){
   common.innerHTML=row(field('标题','title',u),field('标题色','header',u,'color'),field('字号 %','size',u,'number',[50,180]))+
    row(field('显示背包','bag',u,'checkbox'),field('配方书按钮','recipeButton',u,'checkbox'),
     u.bag?field('背包标题','caption',u):'');
   return;
  }
  let tmpl=section('界面设置');
  if(hot)tmpl+=field('选中槽位','progress',u,'number',[1,9]);
  if(!hot&&!button)tmpl+=row(field('标题','title',u),field('标题色','header',u,'color'));
  if(isSlot&&!hot){
   tmpl+=row(field('显示下方背包','bag',u,'checkbox'),field('背包标题','caption',u));
   if(obj.id==='gui-anvil')tmpl+=row(field('重命名','rename',u),field('费用','cost',u));
   if(['anvil','grindstone','smithing'].includes(s.tex))tmpl+=field('显示失败标记','error',u,'checkbox');
   if(s.smelt||s.tex==='brewing_stand')tmpl+=row(field('进度 %','progress',u,'number',[0,100]),field('燃料 %','fuel',u,'number',[0,100]));
  }
  if(!isSlot){
   if(tip||obj.id==='gui-death')tmpl+=field('副标题','caption',u);
   tmpl+=row(field('界面宽度','barWidth',u,'number',[64,340]),field('文字对齐','align',u,'select',align));
   if(!button)tmpl+=field('行间距','gap',u,'number',[0,18]);
  }
  if(!hot)tmpl+=row(field('字号 %','size',u,'number',[50,180]),field('文字阴影','shadow',u,'checkbox'));
  common.innerHTML=tmpl;
 }
 function choices(){
  updateBookControls();
  if(craftState?.mode==='recipes'){
   right.innerHTML='<div class="gui-row gui-group"><b>Vanilla '+esc(C.pack.version)+'</b><select aria-label="配方分类" id="gui-group">'+option(categories,craftState.category)+'</select></div>'+
    '<small>选择配方，填入材料和成品。下方背包保持不变。</small>';
   return;
  }
  const t=activeObject();
  if(isSlot){
   const batchActions=craft&&active<10?row(act('fill','填满九宫格'),act('clear-all','清空九宫格')):row(act('fill','填满本区'),act('clear-all','清空本区'));
   right.innerHTML=section((craft&&active===9?'成品':'槽位 '+(active+1))+' · '+(t.resource?esc(itemName(t.resource)):'空'))+
    row(field('数量','count',t,'number',[1,99]),field('附魔光效','glint',t,'checkbox'),
     t.resource.startsWith('item/')?field('立体','solid',t,'checkbox'):'')+
    row(act('clear','清空本格'),act('copy','复制'),act('paste','粘贴'))+
    (craft&&active===9?'':batchActions);
   right.querySelector('[data-gdo=paste]').disabled=!clip;
   const fill=right.querySelector('[data-gdo=fill]');if(fill)fill.disabled=!t.resource;
   for(const el of list.querySelectorAll('[data-gitem]'))el.setAttribute('aria-pressed',String(t.resource===el.dataset.gitem));
   return;
  }
  right.innerHTML=(button?'':section('第 '+(active+1)+' 行 / 共 '+u.rows.length+' 行')+
   row(act('add','添加行','plus'),act('up','上移'),act('down','下移'),act('remove','删除')))+
   section('按钮文字')+row(field('正文','text',t),field('字色','ink',t,'color'))+
   row(field('强调','em',t),field('颜色','accent',t,'color'))+
   '<small>支持颜色代码，例如 &amp;f生物群系: &amp;c???。使用 &amp;r 恢复原色。</small>'+
   (!tip?section('外观')+group(t,[['状态','state','select',G.buttons],['难度锁','lock','select',G.locks],['显示滑块','slider','checkbox']])+
    (t.slider?field('滑块位置 %','value',t,'number',[0,100]):'')+
    (menu?field('与相邻半宽按钮并排','half',t,'checkbox'):''):'');
  for(const [key,disabled] of [['add',u.rows.length>=12],['remove',u.rows.length<=1],['down',active>=u.rows.length-1],['up',!active]]){
   const el=right.querySelector('[data-gdo='+key+']');if(el)el.disabled=disabled;
  }
 }
 function refresh(){render();settings();choices()}
 function search(){
  const run=++generation;list.replaceChildren();
  if(craftState?.mode==='recipes')return recipeList(run);
  const results=C.findEntries(resources,query,e=>e.term);
  for(const entry of results.slice(0,batch)){
   const b=document.createElement('button'),c=document.createElement('canvas');
   b.type='button';b.title=entry.name+' · '+entry.key;b.setAttribute('aria-label',b.title);b.dataset.gitem=entry.key;
   b.setAttribute('aria-pressed',String(entry.key===activeObject().resource));c.width=c.height=64;
   b.append(c);list.append(b);
   C.inventoryIcons.prepare([entry.key]).then(()=>{
    if(dead||run!==generation)return;
    const g=c.getContext('2d');g.imageSmoothingEnabled=false;G.icon(g,G.stack(entry.key),0,0,c.width);
   }).catch(()=>{b.disabled=true});
  }
  if(!results.length)list.innerHTML='<small>没有找到匹配的物品或方块</small>';
  else if(results.length>batch)list.insertAdjacentHTML('beforeend',act('more','显示更多 · 共 '+results.length+' 项'));
 }
 function restore(back){
  const [src,dst]=back?[past,future]:[future,past];
  if(!src.length)return;
  const keep=A.keepDesk(root);
  dst.push([u,active,craftState?.auto]);const saved=src.pop();u=saved[0];
  // A different slot may be selected since the edit. Only fall back if
  // undo removed the selected row or hid the inventory it belongs to.
  if(!isSlot||active>=(u.bag?s.coords.length:s.count))active=saved[1];
  if(craftState)craftState.auto=saved[2];
  editing=null;changeId++;refresh();keep();
 }
 function perform(cmd){
  const values=isSlot?u.slots:u.rows,t=values[active];
  if(cmd==='undo'||cmd==='redo')return restore(cmd==='undo');
  if(cmd==='book')return setMode(craftState.mode==='items'?'recipes':'items');
  if(cmd==='retry'){loadBook();search();return}
  if(cmd==='more'){batch+=72;return search()}
  if(cmd==='copy'){clip=structuredClone(t);choices();return}
  if(cmd==='paste'&&!clip)return;
  remember();changeId++;
  if(cmd==='reset'){u=G.initial(obj.id);active=0;if(craftState)craftState.auto=false}
  else if(cmd==='clear')values[active]=G.stack();
  else if(cmd==='paste')values[active]=structuredClone(clip);
  else if(cmd==='clear-all'||cmd==='fill'){
   const bag=active>=s.count;
   for(let i=0;i<values.length;i++)if((i>=s.count)===bag&&!(craft&&i===9))values[i]=cmd==='fill'?structuredClone(t):G.stack();
  }else if(cmd==='add'&&values.length<12){
   values.splice(active+1,0,G.row(tip?'新的一行':'新按钮'));active++;
  }else if(cmd==='remove'&&values.length>1){
   values.splice(active,1);active=Math.min(values.length-1,active);
  }else if(cmd==='up'||cmd==='down'){
   const next=C.clamp(active+(cmd==='up'?-1:1),0,values.length-1);
   [values[active],values[next]]=[values[next],values[active]];active=next;
  }
  if(['clear','paste','fill','clear-all'].includes(cmd))updateResult(active);
  refresh();
 }
 root.oninput=e=>{
  const el=e.target,key=el.dataset.gkey;
  if(el===autoButton){
   if(!el.checked){craftState.auto=false;return}
   const n=++changeId;autoButton.disabled=true;
   loadBook().then(ok=>{
    if(dead)return;
    autoButton.disabled=false;
    if(!ok||n!==changeId){
     autoButton.checked=false;
     if(!ok)A.warn(Error('无法读取当前版本的配方，仍可自由填写成品'));
     return;
    }
    remember();craftState.auto=true;updateResult(0);render();choices();
   });
   return;
  }
  if(el.id==='gui-group'){craftState.category=el.value;batch=60;list.scrollTop=0;search();return}
  if(el.id==='gui-query'){query=el.value;batch=60;list.scrollTop=0;search();return}
  if(!key)return;
  const target=el.closest('#gui-common')?u:activeObject();
  if(el.type==='number'&&el.value==='')return;
  const value=el.type==='checkbox'?el.checked:el.type==='number'?C.clamp(Math.round(+el.value),+el.min,+el.max):el.value.replace(/[<>]/g,'');
  remember(el);target[key]=value;
  if(craft&&key==='bag')settings();
  if(craft&&target===u.slots[9]){++changeId;updateResult(9)}
  const previous=active;render();if(previous!==active||key==='slider')choices();
 };
 root.onchange=e=>{
  const el=e.target;
  if(el.dataset.gkey&&el.type==='number')el.value=(el.closest('#gui-common')?u:activeObject())[el.dataset.gkey];
  editing=null;
 };
 root.onclick=e=>{
  const b=e.target.closest('button');if(!b)return;
  if(b.dataset.gmode)return setMode(b.dataset.gmode);
  if(b.dataset.recipe)return chooseRecipe(b.dataset.recipe);
  if(b.dataset.gdo)return perform(b.dataset.gdo);
  if(b.dataset.gitem){
   const value=b.dataset.gitem,slot=activeObject(),pos=active,n=++changeId;
   pending++;status();
   C.inventoryIcons.prepare([value]).then(()=>{
    if(dead||n!==changeId)return;
    if(!C.inventoryIcons.icon(value))throw Error('当前材质包没有该贴图');
    remember();slot.resource=value;
    if(!value.startsWith('item/'))delete slot.solid;
    updateResult(pos);
    render();choices();
   }).catch(error=>{if(!dead)A.warn(error)}).finally(()=>{pending--;if(!dead)status()});
  }else if(b.hasAttribute('data-gslot')){
   const i=+b.dataset.gslot;
   if(craft)setMode('items');
   if(isSlot&&e.shiftKey){++changeId;remember();u.slots[i]=structuredClone(activeObject());updateResult(i)}
   active=i;editing=null;render();choices();
  }
 };
 view.oncontextmenu=e=>{
  const target=e.target.closest('[data-gslot]');if(!isSlot||!target)return;
  e.preventDefault();active=+target.dataset.gslot;perform('clear');
 };
 view.ondragstart=e=>{
  const b=e.target.closest('[data-gslot]');if(!isSlot||!b)return;
  from=+b.dataset.gslot;e.dataTransfer.setData('text/plain',String(from));e.dataTransfer.effectAllowed='move';
 };
 view.ondragover=e=>{if(from>=0)e.preventDefault()};
 view.ondrop=e=>{
  e.preventDefault();const b=e.target.closest('[data-gslot]');if(!b||from<0)return;
  const i=+b.dataset.gslot;
  if(i!==from){++changeId;remember();[u.slots[i],u.slots[from]]=[u.slots[from],u.slots[i]];updateResult(i,from);active=i;refresh()}
  from=-1;
 };
 view.ondragend=()=>{from=-1};
 const controller=new AbortController();
 A.draftKeys(controller.signal,e=>{
  const historyKey=A.historyCommand(e);
  if(historyKey){e.preventDefault();perform(historyKey);return}
  if(e.target.matches('input:not([type="checkbox"]),select,textarea'))return;
  const cmd=e.ctrlKey||e.metaKey,key=e.key.toLowerCase();
  const action=cmd?({c:isSlot?'copy':'',v:isSlot?'paste':''})[key]:isSlot&&['backspace','delete'].includes(key)?'clear':'';
  if(action){e.preventDefault();perform(action)}
 });
 for(const b of $('modal-actions').querySelectorAll('[data-gdo]'))b.onclick=()=>perform(b.dataset.gdo);
 apply.onclick=()=>{
  if(pending)return;
  try{
   const candidate={...obj,gui:u};C.validateScene({...A.s,labels:A.s.labels.map(l=>l===obj?candidate:l)});
   A.close();A.change(()=>{obj.gui=u});
  }catch(error){A.warn(error)}
 };
 A.disposePanel=()=>{dead=true;controller.abort()};
 refresh();
 if(isSlot){
  search();
  C.inventoryIcons.onModelsReady(async()=>{
   if(dead)return;
   resources=items();if(craftState?.source)indexBook();
   await C.inventoryIcons.prepare(G.items([{gui:u}]));
   if(!dead){render();search()}
  }).catch(e=>{if(!dead)A.warn(e)});
 }
};
})();
