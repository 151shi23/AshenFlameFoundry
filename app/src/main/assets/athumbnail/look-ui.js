(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,icon,btn}=A,shelf=C.personalCatalog('look');
const active=()=>A.space?.draft||A.s;
const alias=id=>({
 _local:'游戏内设置',potato:'极低',minimum:'最低',verylow:'很低',low:'低',medium:'中',high:'高',veryhigh:'很高',ultra:'极高'
})[id.toLowerCase()];
const profileTitle=id=>id==='_local'?'游戏内设置':alias(id)&&typeof alias(id)==='string'?alias(id)+' · '+id:id;
function groups(o){
 const all=Object.keys(o),tags=[];
 for(const [title,re] of [
  ['投影',/SHADOW/],['遮蔽',/AO|OCCLUSION/],['光束',/SHAFT|GODRAY|^VL$/],['光色',/LIGHT_|AMBIENT_|SUN_|ATM_|MOON_/],
  ['云层',/CLOUD|SHADER_STYLE/],['大气',/FOG|SKY_(?!REFLECTIONS)/],['水面',/WATER_|REFLECTIONS/],['泛光',/BLOOM/],['曝光',/EXPOSURE|BRIGHTNESS/],
  ['色彩',/GRADE_|CONTRAST|SATURATION|VIBRANCE|Colorboost/],['景深',/DOF|DEPTH_OF_FIELD/],['暗角',/VIGNETTE/]
 ])if(all.some(k=>re.test(k)))tags.push(title);
 return tags;
}
A.lookButton=look=>`<div class="look-entry">
 <button data-action="import-look" title="导入光影包 ZIP 或 .cube 调色表">${icon('sun')}<span><strong>${look?esc(look.name):'导入光影'}</strong>
 <small>${look?(look.kind==='cube'?'LUT':'光影参数')+' · '+look.amount+'% · 点击调整':'Iris ZIP / .cube'}</small></span>${icon('right')}</button>
 ${look?btn('clear-look','','undo','','icon','移除外部光影'):''}</div>`;
function set(look){
 const d=A.space;
 if(d)return A.useSceneLook(d,look);
 A.change(()=>{if(look)A.s.look=look;else delete A.s.look});
}
function open(){
 const scene=A.space;if(scene?.loading)return;
 const original=active().look,refocus=!scene&&!!A.s.background.view;
 const width=704,height=396;
 A.modal('导入光影 · '+(scene?'3D 布景':'2D 画布'),`<div id="look-room">
  <div class="look-main">
   <div id="look-compare" style="--split: 40%">
    <canvas id="look-original" width="${width}" height="${height}" aria-label="当前画面"></canvas>
    <canvas id="look-preview" width="${width}" height="${height}" aria-label="光影预览"></canvas>
    <span>当前画面</span><span>试用效果</span><i></i>
    <input type="range" min="0" max="100" value="40" id="look-split" aria-label="拖动分隔线对照光影">
   </div>
   <div class="look-tools">
    <small id="look-status" role="status" aria-live="polite">正在准备画面…</small>
    <div class="bar"><button data-split="100">当前</button><button data-split="50">对照</button><button data-split="0">试用</button></div>
   </div>
   <div class="look-bank"><b>我的光影</b><small>保存在这台电脑</small></div>
   <div id="look-collection" class="scroll"></div>
  </div>
  <aside class="look-settings">
   <button id="look-add" type="button">${icon('folder')}<b>选择光影包或 LUT</b><span>也可以拖到这里</span></button>
   <div id="look-message" role="alert" hidden></div>
   <div id="look-start">
    <b>游戏里的光影</b>
    <p>从 <code>.minecraft/shaderpacks</code> 选择 ZIP。按住 Ctrl 同时选中同名的 <code>.zip.txt</code>，可读取游戏里保存的个人设置。</p>
    <b>后期调色</b><p>选择三维 <code>.cube</code> 调色表。支持 2 到 65 阶，导入后可以调节强度。</p>
   </div>
   <div id="look-tune" hidden>
    <b id="look-name"></b>
    <label id="look-vars">画质档<select id="look-profile" aria-label="光影包画质档"></select></label>
    <label id="look-gain">强度 <output id="look-value" for="look-amount"></output>
     <input type="range" min="0" max="100" step="1" id="look-amount" aria-label="外部光影强度">
    </label>
    <div id="look-info"></div>
   </div>
   <div class="look-help">ZIP 按支持的参数近似渲染。不会运行包内代码，游戏专用的反射、动态光追等效果无法直接还原。${scene?'':'2D 可调画面和人物，地形投影、雾和云需在 3D 布景中调整。'}</div>
  </aside>
 </div>`,`<button id="look-store" disabled>${icon('star')}存为常用</button><span class="fill"></span>${btn('close','取消')}
  ${refocus?'<button id="look-reframe" disabled>应用并重新取景</button>':''}<button id="look-use" class="primary" disabled>应用光影</button>`,1010);
 const root=$('look-room'),preview=$('look-preview'),split=$('look-split'),box=$('look-compare'),message=$('look-message');
 const state=$('look-status'),apply=$('look-use'),save=$('look-store'),reframe=$('look-reframe');
 let look=original?structuredClone(original):null,owned=false,request=0,generation=0,task=null,timer=0;
 function clean(){
  if(owned){C.discardImage(look.file);owned=false}
 }
 A.disposePanel=()=>{
  generation++;request++;task?.abort();clearTimeout(timer);clean();A.finishLookPreview(scene);
 };
 const alive=()=>root.isConnected&&scene===A.space;
 const warn=text=>{message.textContent=text||'';message.hidden=!text};
 const lock=busy=>{apply.disabled=save.disabled=busy||!look;if(reframe)reframe.disabled=apply.disabled};
 const divider=()=>{
  box.style.setProperty('--split',split.value+'%');
  const selected=split.value==0?'0':split.value==100?'100':'50';
  for(const el of root.querySelectorAll('[data-split]')){
   el.setAttribute('aria-pressed',String(el.dataset.split===selected));el.disabled=!look;
  }
  box.dataset.mode=selected;
 };
 split.oninput=divider;
 for(const el of root.querySelectorAll('[data-split]'))el.onclick=()=>{
  split.value=el.dataset.split;divider();
 };
 function fields(){
  $('look-start').hidden=!!look;$('look-tune').hidden=!look;
  split.disabled=!look;divider();
  if(!look)return;
  $('look-name').textContent=look.name;
  const variants=look.kind==='iris'&&look.profiles.length>0;
  $('look-vars').hidden=!variants;
  if(variants)$('look-profile').innerHTML=A.option({0:'光影包默认',...Object.fromEntries(look.profiles.map((p,i)=>[i+1,profileTitle(p.id)]))},look.choice);
  $('look-amount').value=look.amount;amount();
  if(look.kind==='cube'){
   $('look-info').innerHTML=`<div class="look-tags"><span>3D LUT</span><span>${look.size}³</span></div>按 RGB 颜色插值，只改变画面色彩。`;
  }else{
   const values=C.lookValues(look),rows=Object.entries(values).sort();
   $('look-info').innerHTML=`<div class="look-tags">${groups(values).map(t=>'<span>'+t+'</span>').join('')}</div>
    <details><summary>已识别 ${rows.length} 项参数</summary>
    <div class="look-table scroll">${rows.map(([key,n])=>`<div><code>${esc(key)}</code><span>${n}</span></div>`).join('')}</div></details>`;
  }
 }
 async function draw(candidate){
  if(scene)return A.previewSceneLook(scene,candidate,width);
  const s={...A.s,look:candidate};
  return C.exportCanvas(s,A.background,width,'cover',C.multiCast(s)?C.castThumbnail:undefined);
 }
 let base;
 function queue(wait=0){
  clearTimeout(timer);lock(true);
  const mark=++request;
  state.textContent='正在渲染…';
  timer=setTimeout(async()=>{
   try{
    if(!base)base=await draw(original);
    if(!alive()||mark!==request)return;
    if(!base){state.textContent='没有取到预览，重新选择光影即可重试';return}
    $('look-original').getContext('2d').drawImage(base,0,0,width,height);
    const after=(!look||original&&JSON.stringify(look)===JSON.stringify(original))?base:await draw(look);
    if(!alive()||mark!==request)return;
    if(!after){state.textContent='未生成预览，请重试';return}
    const g=preview.getContext('2d');
    g.clearRect(0,0,width,height);g.drawImage(after,0,0,width,height);
    state.textContent=look?'拖动分隔线对照 · '+(scene?'3D 布景':'2D 画布'):'选择光影后，可拖动分隔线对照';
    lock(false);
   }catch(e){if(alive()&&mark===request){state.textContent='预览未完成';warn(e.message)}}
  },wait);
 }
 $('look-profile').onchange=e=>{look.choice=+e.target.value;fields();queue()};
 function amount(){
  $('look-amount').style.setProperty('--pct',look.amount+'%');$('look-value').textContent=look.amount+'%';
 }
 $('look-amount').oninput=e=>{look.amount=+e.target.value;amount();queue(110)};
 async function choose(get){
  const run=++generation;
  task?.abort();task=new AbortController();
  clearTimeout(timer);request++;lock(true);warn('');
  state.textContent='正在本机读取…';
  $('look-tune').inert=true;
  try{
   const pack=await get(task.signal);
   if(!alive()||generation!==run)return;
   if(!pack)throw Error('本机没有找到这套光影，请重新选择');
   const candidate=C.installLook(pack);
   clean();owned=candidate.kind==='cube';look=candidate;
   split.value=40;fields();warn(pack.warning);
   for(const el of root.querySelectorAll('.look-chip'))el.setAttribute('aria-pressed',String(el.dataset.id===pack.id));
  }catch(e){
   if(!alive()||generation!==run)return;
   warn(e.message);
  }finally{
   if(alive()&&generation===run){$('look-tune').inert=false;queue()}
  }
 }
 const read=files=>{if(alive())return choose(signal=>C.readLookFiles(files,signal,n=>{
  if(!signal.aborted)state.textContent='读取光影 · '+Math.round(n*100)+'%';
 }))};
 const drop=$('look-add');
 drop.onclick=()=>A.pick('.zip,.txt,.cube',read,{multiple:true});
 root.ondragover=e=>{e.preventDefault();e.stopPropagation();drop.classList.add('drag')};
 root.ondragleave=e=>{if(!root.contains(e.relatedTarget))drop.classList.remove('drag')};
 root.ondrop=e=>{e.preventDefault();e.stopPropagation();drop.classList.remove('drag');read(Array.from(e.dataTransfer.files))};
 async function list(selected=''){
  const rows=await shelf.list();if(!alive())return;
  const rail=$('look-collection');rail.replaceChildren();
  if(!rows.length){rail.textContent='暂无常用光影。试用满意后，点「存为常用」即可复用。';return}
  for(const card of rows){
   const entry=document.createElement('div'),pick=document.createElement('button'),del=document.createElement('button');
   entry.className='look-saved';
   pick.className='look-chip';pick.dataset.id=card.id;
   pick.setAttribute('aria-pressed',String(card.id===selected));pick.title=card.name;
   pick.innerHTML=`<strong>${esc(card.name)}</strong><small>${esc(card.info)}</small>`;
   pick.onclick=()=>choose(async()=>{const pack=await shelf.get(card.id);if(pack)pack.id=card.id;return pack});
   del.className='icon flat';del.innerHTML=icon('trash');del.title='从常用中移除 '+card.name;del.setAttribute('aria-label',del.title);
   del.onclick=async()=>{
    if(!del.dataset.confirm){del.dataset.confirm='1';del.textContent='确认移除';del.className='danger';return}
    try{await shelf.set(card.id,null);await list()}catch(e){if(alive())warn(e.message)}
   };
   entry.append(pick,del);rail.append(entry);
  }
 }
 save.onclick=async()=>{
  if(!look||save.disabled)return;
  const copy=C.copyLook(look),id=C.uid(),name=look.name;
  const info=(look.kind==='cube'?'LUT · '+look.size+'³':look.choice?profileTitle(look.profiles[look.choice-1].id):'光影包默认')+' · '+look.amount+'%';
  save.disabled=true;
  try{
   await shelf.set(id,{name,info},copy);await list(id);
   if(alive())state.textContent='已存到这台电脑 · '+name;
  }catch(e){if(alive()){save.disabled=false;warn(e.message)}}
 };
 function accept(focus){
  if(!look||apply.disabled||!alive())return;
  owned=false;A.close();set(look);
  if(focus)A.viewActions.reframe({pane:'light'}).catch(A.warn);
 }
 apply.onclick=()=>accept(false);if(reframe)reframe.onclick=()=>accept(true);
 split.value=100;fields();queue();list().catch(e=>{if(alive())warn(e.message)});
}
A.lookActions={'import-look':open,'clear-look':()=>set(null)};
})();
