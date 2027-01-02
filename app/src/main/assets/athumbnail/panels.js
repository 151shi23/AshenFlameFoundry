(() => {
'use strict';
const C=window.CoverStudio;
const paths={
 cursor:'M4 3l16 10-7 1-3 7zM14 14l5 6',bone:'M5 20l4-7 3-4 5 3 4-5M3 6l7 3 6-4M8 13l7 4 1 4M13 3a2 2 0 1 1-4 0 2 2 0 1 1 4 0',
 paste:'M8 5H5v16h14V5h-3M9 3h6v4H9zM8 12h8m-8 4h6',
 pixel:'M3 3h6v6H3zM9 9h6v6H9zM15 3h6v6h-6zM3 15h6v6H3zM15 15h6v6h-6z',
 magnet:'M5 3v10a7 7 0 0 0 14 0V3h-5v10a2 2 0 0 1-4 0V3zM5 8h5m4 0h5',
 pencil:'M4 15l12-12 5 5-12 12-6 1zM13 6l5 5M4 15l5 5',
 lock:'M5 10h14v11H5zM8 10V7a4 4 0 0 1 8 0v3M12 14v3',
 unlock:'M5 10h14v11H5zM8 10V7a4 4 0 0 1 8 0M12 14v3',
 type:'M4 8V4h16v4M12 4v16m-4 0h8',heart:'M12 20 3 11a5.5 5.5 0 0 1 9-7 5.5 5.5 0 0 1 9 7Z',clock:'M22 12A10 10 0 1 1 2 12a10 10 0 1 1 20 0M12 6v6l4 2',
 pen:'M3 21l4-15 8 3 3 8-15 4Zm0 0 7-7m2-3a2 2 0 1 0 0 4 2 2 0 0 0 0-4Zm3-2 3-4 3 3-3 4',
 star:'M12 2.6 15 9l7 .9-5.1 5 .9 7-5.8-3.4-6 3.4 1-7-5-5L9 9Z',
 film:'M3 3h18v18H3zM7 3v18M17 3v18M3 8h4m10 0h4M3 16h4m10 0h4M7 12h10',
 user:'M15.8 7.5a3.8 3.8 0 1 1-7.6 0 3.8 3.8 0 1 1 7.6 0M4.5 21v-2a6 6 0 0 1 6-6h3a6 6 0 0 1 6 6v2',
 users:'M13 7a3 3 0 1 1-6 0 3 3 0 1 1 6 0M3 20v-2a5 5 0 0 1 5-5h4a5 5 0 0 1 5 5v2M16 4q6 3 0 6m3 4q3 1 3 5',
 paint:'m3 12 9-9 9 9-9 9zM4 12h16M3 3l6 6m12 7q-4 5 0 5t0-5',
 box:'m12 2 9 5v10l-9 5-9-5V7zM3 7l9 5 9-5m-9 5v10',
 image:'M4 4h16q1 0 1 1v14q0 1-1 1H4q-1 0-1-1V5q0-1 1-1M3 16l5-5 5 5 3-3 5 5M17 8a1.5 1.5 0 1 1-3 0 1.5 1.5 0 1 1 3 0',
 library:'M3 4h4v16H3zm7 0h3v16h-3zm5 1 3-1 4 15-3 1z',
 info:'M21.5 12a9.5 9.5 0 1 1-19 0 9.5 9.5 0 1 1 19 0M12 11v5m0-9v.5',
 folder:'M3 6h6l2 2h10v11H3zM3 11h18',
 undo:'M9 5 4 10l5 5M4 10h10a6 6 0 0 1 0 12',
 redo:'m15 5 5 5-5 5m5-5H10a6 6 0 0 0 0 12',
 save:'M4 3h13l4 4v14H4zM8 3v6h8V3M8 21v-7h9v7',
 export:'M12 16V3M7 8l5-5 5 5M4 14v6h16v-6',
 download:'M12 3v13M7 11l5 5 5-5M4 16v5h16v-5',
 down:'m6 9 6 6 6-6',next:'m9 6 6 6-6 6',back:'m15 6-6 6 6 6',
 grip:'M7 4h1v1H7zM15 4h1v1h-1zM7 11h1v1H7zM15 11h1v1h-1zM7 18h1v1H7zM15 18h1v1h-1z',
 screen:'M3 4h18v13H3zM8 21h8m-4-4v4',
 split:'M12 2v20M8 5H3v14h5m8 0h5V5h-5',phone:'M6 2h12v20H6zM11 19h2',
 mirror:'M12 2v3m0 3v3m0 3v3m0 3v2M9 5 2 18h7zM15 5l7 13h-7z',
 grid:'M3 3h18v18H3zM9 3v18M15 3v18M3 9h18M3 15h18',
 swap:'M3 8h17l-4-4M21 16H4l4 4',
 feet:'M4 11V7a3 3 0 1 1 6 0v6H4zM4 16h6v2a3 3 0 0 1-6 0zM14 9V5a3 3 0 1 1 6 0v6h-6zM14 14h6v2a3 3 0 0 1-6 0z',
 mountain:'m2 19 6-12 5 9 4-6 5 9zM17 5a2 2 0 1 1-4 0 2 2 0 1 1 4 0',
 minus:'M5 12h14',plus:'M5 12h14M12 5v14',maximize:'M3 9V3h6M15 3h6v6M21 15v6h-6M9 21H3v-6',
 layers:'m2 7 10-5 10 5-10 5zM2 12l10 5 10-5M2 17l10 5 10-5',
 sun:'M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5M17.5 17.5 19 19M5 19l1.5-1.5M17.5 6.5 19 5',
 close:'M5 5l14 14M19 5 5 19',search:'M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0m-2 5 6 6',
 templates:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
 sticker:'M15 21H6q-3 0-3-3V6q0-3 3-3h12q3 0 3 3v9zM15 21v-6h6M8 8v1m7-1v1m-7 3q2 2 4 1',
 eye:'M2 12Q12-3 22 12 12 27 2 12M15 12a3 3 0 1 1-6 0 3 3 0 1 1 6 0',
 hide:'M3 3l18 18M5 8l-3 4q7 10 15 6M9 5q7-2 13 7l-2 3',
 camera:'M3 6h6l2-3h4l2 3h4v14H3zM16 13a4 4 0 1 1-8 0 4 4 0 1 1 8 0',
 tune:'M3 6h5m4 0h9M3 12h12m4 0h2M3 18h3m4 0h11M8 4h4v4H8zm7 6h4v4h-4zm-9 6h4v4H6z',
 copy:'M8 8h13v13H8zM4 16H3V3h13v1',
 trash:'M3 6h18M9 6V3h6v3M6 6l1 15h10l1-15M10 10v7m4-7v7',
 check:'M4 13l5 5L20 6',start:'M4 12h16m-6-6 6 6-6 6',move:'M12 2v20M2 12h20M9 5l3-3 3 3M5 9l-3 3 3 3M19 9l3 3-3 3M9 19l3 3 3-3',
 focus:'M3 9V3h6M15 3h6v6M21 15v6h-6M9 21H3v-6M15 12a3 3 0 1 1-6 0 3 3 0 1 1 6 0'
};
const icon=k=>paths[k]?`<svg aria-hidden="true" viewBox="0 0 24 24" class="svg"><path d="${paths[k]}"/></svg>`:'';
const $=id=>document.getElementById(id),esc=v=>String(v??'').replace(/[&<>"']/g,ch=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[ch]));
const btn=(action,name,ic='',val='',cls='',title='')=>`<button type="button" data-action="${action}" data-val="${esc(val)}" class="${cls}" ${title?`title="${esc(title)}" aria-label="${esc(title)}"`:''}>${icon(ic)}${esc(name)}</button>`;
const act=(action,ic,title,val='')=>btn(action,'',ic,val,'icon',title);
const bar=(action,arr,key)=>`<div class="bar">${arr.map(([k,txt,ic])=>`<button data-action="${action}" data-val="${esc(k)}" aria-pressed="${k===key}">${icon(ic)}${esc(txt)}</button>`).join('')}</div>`;
const option=(list,key)=>Object.entries(list).map(([k,v])=>`<option value="${esc(k)}" ${String(key)===k?'selected':''}>${esc(v)}</option>`).join('');
const choose=(caption,options,val,what)=>`<select aria-label="${esc(caption)}" data-list="${what}">${option(options,val)}</select>`;
const note=txt=>`<p class="caption">${esc(txt)}</p>`;
const line=(...children)=>`<div class="line">${children.join('')}</div>`;
const mirrorButton=(a,action='mirror')=>`<button type="button" data-action="${action}" aria-pressed="${!!a.mirror}" aria-keyshortcuts="M" title="左右镜像 (M)">${icon('mirror')}${a.mirror?'还原镜像':'左右镜像'}</button>`;
const section=(name,extra='')=>`<div class="section">${esc(name)}<span class="fill"></span>${extra}</div>`;
const search=(hint,val,id='query')=>`<label class="search">${icon('search')}<input type="search" id="${id}" autocomplete="off" aria-label="${esc(hint)}" placeholder="${esc(hint)}" value="${esc(val)}"></label>`;
const details=(name,content,open=true,ic='tune')=>`<details class="block" ${open?'open':''} data-id="${esc(name)}"><summary>${icon(ic)}${esc(name)}</summary>${content}</details>`;
const blank=txt=>`<div class="empty">${esc(txt)}</div>`;
const thumb=(type,id,w,h,label='')=>`<canvas data-preview="${type}" data-key="${esc(id)}" width="${w}" height="${h}" aria-label="${esc(label)}"></canvas>`;
const card=(action,key,media,name,selected=false,cap='')=>`<button class="tile" data-action="${action}" data-val="${esc(key)}" title="${esc(name+(cap?' · '+cap:''))}" aria-pressed="${selected}">${media}<span class="cut">${esc(name)}</span>${cap?`<small>${esc(cap)}</small>`:''}</button>`;
const steps=[['templates','选模板','templates'],['backgrounds','换背景','mountain'],['actors','角色','user'],['elements','加元素','sticker']];
const A=C.app={$,esc,icon,btn,act,bar,option,choose,note,line,section,search,details,blank,thumb,card,steps,
 elementMode:'2d',step:'templates',right:'object',selection:'hero',currentActor:'hero',query:'',category:'',tab:'skin',hand:'right',trimPart:'all',armyTab:'shape',bgGroup:'plates',joint:'head',fx:'',effectType:'glow',sceneThumbs:new Map(),page:48};
A.actor=()=>A.s.actors.find(a=>a.id===A.currentActor)||A.s.actors[0];
A.selected=()=>{
 const s=A.s;
 if(A.selection==='bg')return {kind:'bg',obj:s.background,name:'背景'};
 if(A.selection==='army')return {kind:'army',obj:s.army,name:'人群'};
 const a=s.actors.find(a=>a.id===A.selection);if(a)return {kind:'actor',obj:a,name:a.name};
 const label=s.labels.find(d=>d.uid===A.selection);if(label)return {kind:'label',obj:label,name:C.elementName(label)||'自定义元素'};
 return {kind:'bg',obj:s.background,name:'背景'};
};
// A linked stand and its actor share a drag handle. Selecting either one
// must not provide a second way to accidentally move the other.
A.lockGroup=id=>{
 if(id==='army')return [A.s.army];
 const a=A.s.actors.find(v=>v.id===id),d=A.s.labels.find(v=>v.uid===id);
 if(d?.id==='platform'&&d.bind)return [d,A.s.actors.find(v=>v.id===d.bind)].filter(Boolean);
 if(a)return [a,...A.s.labels.filter(v=>v.id==='platform'&&v.bind===id)];
 return d?[d]:[];
};
A.locked=id=>A.lockGroup(id).some(d=>d.canvasLocked);
A.lockedIds=()=>{
 const ids=new Set(A.s.actors.filter(a=>a.canvasLocked).map(a=>a.id));
 for(const d of A.s.labels){
  if(d.canvasLocked)ids.add(d.uid);
  if(d.id==='platform'&&d.bind&&(ids.has(d.bind)||d.canvasLocked)){ids.add(d.uid);ids.add(d.bind)}
 }
 if(A.s.army.canvasLocked)ids.add('army');
 return ids;
};
A.badge=()=>A.s.labels.find(v=>v.bind===A.actor()?.id&&v.playerName);
A.scope=path=>{
 const [type,...parts]=path.split('.');
 const obj=({o:A.selected().obj,a:A.actor(),b:A.s.background,duel:A.s.duel,badge:A.badge(),g:A.s.army,l:A.s.light,f:A.s.fx.find(v=>v.uid===A.fx)})[type];
 if(type==='joint'){
  const a=A.actor(),key=parts[0];return [C.actorAngles(a)[key],parts[1]];
 }
 return [parts.slice(0,-1).reduce((src,k)=>src[k],obj),parts.at(-1)];
};
const read=path=>{const [obj,key]=A.scope(path);return obj?.[key]};
const ctrl=(name,box)=>`<label class="ctrl"><span>${esc(name)}</span>${box}</label>`;
function formFields(valueAt,slot){
 const select=(name,key,options,fallback='',value=valueAt(key)??fallback)=>ctrl(name,`<select data-${slot}="${key}">${option(options,value)}</select>`);
 const toggle=(name,key)=>ctrl(name,`<input type="checkbox" data-${slot}="${key}" ${valueAt(key)?'checked':''}>`);
 const color=(name,key,defaultColor='#ffffff')=>ctrl(name,`<input type="color" data-${slot}="${key}" value="${esc(valueAt(key)||defaultColor)}">`);
 const textField=(name,key,max=40)=>ctrl(name,`<input type="text" data-${slot}="${key}" maxlength="${max}" value="${esc(valueAt(key))}">`);
 const slide=(name,key,min,max,step=1)=>range(name,key,min,max,valueAt(key)??min,step,slot);
 return {select,toggle,color,textField,slide};
}
const canvasFields=formFields(read,'field');
const {select,toggle,color,textField,slide}=canvasFields;
// Bind the very same controls to the scene's working copy. The 2D
// editor stays mounted behind it and must never receive these edits.
const costumeFields=(a,stage)=>stage?formFields(key=>key.split('.').slice(1).reduce((obj,k)=>obj?.[k],a),'wear'):canvasFields;
const pct=(v,min,max)=>C.clamp((v-min)/(max-min||1))*100+'%';
function range(name,key,min,max,v,step=1,slot='field'){
 const attr=`min="${min}" max="${max}" step="${step}" value="${v}" data-${slot}="${key}" aria-label="${esc(name)}"`;
 return `<div class="slide"><div class="row"><span>${esc(name)}</span><input type="number" ${attr}></div><input type="range" ${attr} style="--pct:${pct(v,min,max)}"></div>`;
}
A.range=range;A.pct=pct;
A.synchronise=(el,val)=>{
 const slide=el.closest('.slide');if(!slide)return;
 for(const item of slide.querySelectorAll('input')){
  if(item!==el)item.value=val;
  if(item.type==='range')item.style.setProperty('--pct',pct(val,+item.min,+item.max));
 }
};
A.photoPath=d=>C.local.photos[d.ref];
const groupList=(arr,label)=>({'':label,...Object.fromEntries([...new Set(arr.map(d=>d.group))].map(k=>[k,k]))});
const img=(url,alt)=>`<img loading="lazy" src="${esc(url)}" alt="${esc(alt)}" draggable="false">`;
const poseGroups=groupList(C.poses,'全部动作'),poses=Object.fromEntries(C.poses.map(p=>[p.id,p.name]));
const armors={none:'不穿',...C.armors,tint:'自定义色'};
const gearOptions={none:'空手',...Object.fromEntries(C.defaultItems.map(key=>['item/'+key,C.resourceName('item/'+key)]))};
const skinList=()=>Object.fromEntries(C.skinStyles.map(v=>[v.id,v.name]));
const groupTiles=(tiles,three=false)=>`<div class="tilegrid ${three?'three':''}">${tiles.join('')}</div>`;
A.groupTiles=groupTiles;A.poses=poses;A.gearOptions=gearOptions;


A.currentPlayer=()=>A.space?A.space.draft.actors.find(a=>a.id===A.space.staging?.id()):A.actor();
A.followSwappedHand=a=>{
 if(A.space){A.space.staging.followHand();return}
 const side=A.hand==='right'?'left':'right';
 if(a[side]!=='none')A.hand=side;
};
A.swapButton=(a,stage=false)=>{
 const empty=a.left==='none'&&a.right==='none';
 return `<button type="button" data-action="swap-hands" class="swap-hands${stage?'':' flat'}" aria-label="交换左右手物品" aria-keyshortcuts="X" title="${empty?'双手都是空的':'交换左右手物品 (X)'}" ${empty?'disabled':''}>${icon('swap')}换手</button>`;
};
A.activeTrimPart=()=>A.space?(A.space.trimPart||'all'):A.trimPart;
A.editPlayer=(actor,edit,keep=true)=>{
 if(!actor||actor!==A.currentPlayer())return false;
 const d=A.space;
 if(d){
  if(d.loading)return false;
  d.history.flush();edit(actor,d.draft);d.staging.update();d.history.flush();
 }else A.change(()=>edit(actor,A.s),keep);
 return true;
};
A.pickPlayerSkin=(actor,profile,label)=>{
 A.cancelPlayer?.();
 return A.editPlayer(actor,(a,state)=>{
  C.setSkin(a,profile);
  const badge=state.labels.find(v=>v.bind===a.id&&v.playerName);
  if(label&&badge){badge.text=label;badge.width=C.clamp(label.length*43,177,452)}
 });
};
function glintControls(a,gear,trim,stage=false){
 const {select,toggle,slide,color}=costumeFields(a,stage);
 return details('附魔光泽',toggle('盔甲附魔','a.glint')+color('附魔色','a.glintColor')+
    select('盔甲光泽范围','a.glintFaces',{all:'全部表面',back:'集中在背面',edges:'背面与胸甲边缘'},'all')+slide('整体强度 (%)','a.glintAmount',0,150)+slide('光泽位置','a.glintPhase',0,100)+slide('光泽纹理 (%)','a.glintDetail',0,100)+
    (a.glint||Object.values(a.trims).some(t=>t.glint==='on')?slide('盔甲染色 (%)','a.glintWash',0,100):'')+
    slide('纹饰高光 (%)','a.trimLight',0,100)+
    (trim?'':color('皮革与自定义色','a.metal')),gear,'sun');
}
A.playerPanel=(a,tab,stage=null)=>{
 const {toggle,select,color,textField,slide}=costumeFields(a,stage);
 const queryId=stage?'stage-player':'player';
 const wardrobe=line(btn('closet','我的角色','user'),btn('save-character','保存角色','save'));
 let html='';
 if(tab==='trim'){
  html=trimLibrary(a,stage);
  if(stage)html+=armorControls(a,true,stage);
 }else if(tab==='gear'){
  html=wardrobe;
  if(!stage)html+=section('手持物品',A.swapButton(a)+btn('import-item','导入 PNG','plus','','flat'))+A.modelButton(a)+
   A.handButtons(a)+line(btn('active-hand','微调右手','tune','right'),btn('active-hand','微调左手','tune','left'))+
   line(btn('actor-tab','调整盔甲纹饰','box','trim'));
  html+=A.headSlot(a,{toggle,slide},stage);
  if(stage)html+=section('盔甲与服装');
  html+=toggle('隐身 · 只显示装备','a.armorOnly')+toggle('纯色服装','a.uniform')+(a.uniform?color('衣裤和手套','a.uniformColor'):'');
  const helmet=a.armor.helmet!=='none';
  if(!a.headItem)html+=section(helmet?'头盔饰带':'帽檐')+(helmet?toggle('显示饰带','a.helmetBand'):slide('伸出宽度','a.brim',0,2.5,.05));
  if(!a.headItem&&(helmet?a.helmetBand:a.brim))html+=slide('上下位置','a.brimHeight',0,9,.1)+
   slide(helmet?'饰带宽度':'帽檐厚度','a.brimDepth',.1,2,.01)+(helmet?'':slide('帽冠高度','a.capHeight',0,9,.1))+
   color(helmet?'饰带颜色':'帽子颜色','a.hatColor');
  html+=section('背部')+btn('capes',a.cape==='none'?'选择披风':'披风 · '+C.capeTitle(a.cape)+(a.elytra?'（已收起）':''),'user','','wide');
  if(a.cape!=='none'&&!a.elytra){
   if(a.cape==='solid')html+=color('披风颜色','a.capeColor');
   if(a.cape==='number')html+=textField('数字或字母','a.capeText',2)+color('披风底色','a.capeColor')+color('号码颜色','a.capeInk');
   html+=slide('披风飘起 (°)','a.capeLift',0,110)+slide('左右摆动 (°)','a.capeSwing',-70,70)+slide('随风弯曲 (%)','a.capeCurve',0,100);
  }
  html+=toggle('鞘翅','a.elytra')+(a.elytra?slide('展开程度 (%)','a.wingSpread',0,100):'');
  html+=section('一键换装')+groupTiles(['none',...Object.keys(C.armors)].map(key=>card('suit',key,thumb('suit',key,130,142),armors[key],Object.values(a.armor).every(v=>v===key))),true);
  html+=section('独立部位')+Object.entries(C.gearSlots).map(([k,name])=>select(name,'a.armor.'+k,{...armors,...(a.armor[k].startsWith('file-')?{[a.armor[k]]:'导入贴图'}:{})})).join('');
  html+=btn('import-armor','导入装备贴图','download','','wide');
  if(stage)html+=glintControls(a,false,false,stage);
 }else{
  html=wardrobe+section('我的皮肤')+btn('upload-skin','上传 PNG 皮肤','export','','wide primary')+
   `<div class="nameinput"><input type="text" id="${queryId}" aria-label="Java 版玩家名" aria-describedby="${queryId}-status" placeholder="Java 版玩家名" maxlength="64" autocomplete="off" spellcheck="false" value="${esc(a.player||'')}">${btn('player','获取')}</div>`+
   `<div class="caption player-status" id="${queryId}-status" role="status" aria-live="polite"></div>`+
   '<p class="skin-privacy">用 PlayerDB 查玩家名，失败时试 Visage。上传的 PNG 只在本机处理。</p>';
  if(a.uniform||a.brim)html+=note('更换皮肤会显示新皮肤的衣服和帽子。纯色服装和帽檐可在「装备」中重新开启。');
  if(a.skin.startsWith('file-'))html+=`<button class="current-skin" data-action="preview-skin" title="预览不带装备的皮肤">${thumb('skinface',a.skin,48,48)}<span class="cut">${esc(a.player||'本机皮肤')}<small>${a.slim?'细手臂':'经典'} · 预览皮肤</small></span>${icon('next')}</button>`;
  if(a.armorOnly||stage)html+=toggle('隐身 · 只显示装备','a.armorOnly')+(a.armorOnly?note('关闭后显示玩家皮肤。'):'');
  html+=toggle('细手臂模型','a.slim')+toggle('显示皮肤外层','a.outer');
  if(a.outer&&!a.armorOnly){
   html+=select('头部外层','a.headOverlay',{skin:'跟随皮肤',none:'隐藏头部外层',...skinList()},'',a.headOverlay||'skin');
   if(a.headOverlay&&!['skin','none'].includes(a.headOverlay))html+=note('只借用该皮肤的头发或帽子，脸和衣服仍属于当前角色。');
  }
  if(C.recentSkins.length){
   html+=section('最近获取 · 仅本机',btn('clear-skins','清空','','','flat'))+
    '<div class="recent-skins">'+C.recentSkins.map((v,i)=>`<button data-action="recent-skin" data-val="${i}" title="套用 ${esc(v.name)}">${thumb('recent-face',i,40,40)}<span class="cut">${esc(v.name)}</span></button>`).join('')+'</div>';
  }
  const grid=items=>groupTiles(items.map(v=>card('pick-skin',v.id,thumb('pick-skin',v.id,134,150),v.id==='airokun-classic'?'AiroKun · 经典':v.name,v.id===a.skin)),true);
  const vanilla=C.skinStyles.filter(p=>p.base),accounts=C.skinStyles.filter(p=>!p.base);
  const missing=C.vanilla.missing();
  if(missing.length)html+=note('未载入的账号暂用原版角色。'+missing.map(v=>v.name).join('、'))+btn('retry-players','重新获取皮肤','redo','','wide');
  html+=section('Vanilla 原版 · '+vanilla.length)+grid(vanilla);
  if(accounts.length)html+=section('玩家皮肤 · '+accounts.length)+note('按 Java 账号核对的皮肤快照。输入玩家名可查找当前皮肤。')+grid(accounts);
 }
 return html;
};

function trimLibrary(a,stage){
 const slot=stage?(stage.trimPart||'all'):A.trimPart,all=slot==='all',part=all?a:a.trims[slot];
 const current=C.trimFor(a,slot);
 const mixed=k=>all&&Object.keys(a.trims).some(id=>a.armor[id]!=='none'&&C.trimFor(a,id)[k]!==a[k]);
 const uniform=!mixed('trimColor'),custom=current.trimColor.startsWith('#');
 const name=uniform?(C.trimColors[current.trimColor]||current.trimColor.toUpperCase()):'混搭';
 const caption=part.trimColor==='inherit'?'跟随整套 · '+name:name;
 const key=all?'a.trimColor':'a.trims.'+slot+'.trimColor';
 const reset=!all&&(part.trimColor!=='inherit'||part.trim!=='inherit')?btn('trim-follow','跟随整套','undo','','flat'):'';
 const worn=[...new Set(Object.values(a.armor).filter(v=>v!=='none'))];
 const armor=all?(worn.length===1?worn[0]:null):a.armor[slot];
 const choices=Object.entries(C.trimColors).map(([id,title])=>{
  const src=C.texSrc('item/'+C.trimItems[id]),palette=C.trimPalette(id,armor);
  const swatch=palette?'rgb('+palette.p.slice(4,7).join(',')+')':'#9098ab';
  const pic=src?img(src,''):'<i style="background:'+swatch+'"></i>';
  return `<button type="button" data-action="trim-material" data-val="${id}" aria-pressed="${uniform&&current.trimColor===id}" title="${title}" style="--tone:${swatch}">${pic}<span>${title}</span></button>`;
 }).join('');
 const picker=`<label class="trim-tint ${uniform&&custom?'active':''}" title="自选纹饰颜色"><input type="color" data-${stage?'wear':'field'}="${key}" aria-label="自选纹饰颜色" value="${custom?esc(current.trimColor):'#eb6faf'}"><i></i>自选色</label>`;
 const patterned=!mixed('trim');
 const active=patterned?C.trimStyles[current.trim]:'混搭';
 return '<div class="trim-slot">应用到'+choose('纹饰部位',{all:'整套盔甲',...C.gearSlots},slot,stage?'stage-trim-part':'trim-part')+reset+'</div>'+
  section('纹饰材质','<b class="trim-current">'+esc(caption)+'</b>')+
  '<div class="trim-materials" role="group" aria-label="纹饰材质">'+choices+picker+'</div>'+
  (!C.tex('trims/color_palettes/trim_palette')?note('请先在材质包中导入带盔甲纹饰的 Java 版贴图。'):
  !worn.length||armor==='none'?note('选择材质或花纹时会试穿钻石盔甲。'):'')+
  section('纹饰花纹','<b class="trim-current">'+esc(active)+'</b>')+
  groupTiles(Object.entries(C.trimStyles).map(([id,name])=>card('trim-style',id,thumb('trim',id,128,158),name,patterned&&current.trim===id)),true);
}

A.library=()=>{
 C.prepareSearch();
 const s=A.s,st=A.step,plate=A.bgGroup==='plates';
 $('steps').innerHTML=steps.map(([key,name,ic])=>`<button data-action="step" data-val="${key}" aria-pressed="${st===key}">${icon(ic)}${name}</button>`).join('');
 const next=({templates:'换背景',backgrounds:'调整人物',actors:'加元素',elements:'光影效果'})[st];
 $('advance').innerHTML=A.right==='look'?btn('export','导出封面','export'):btn('next','下一步 · '+next,'start');
 let html='';
 if(st==='templates')html=search('搜作者、标题、题材或编号',A.query)+'<div class="template-filter">'+bar('template-group',[['','全部'],...C.templateGroups.map(n=>[n,n])],A.category)+'</div>'+A.templateTools();
 if(st==='backgrounds'){
  const resume=A.canReframe(s.background);
  html=(resume?line(btn('reframe','重新取景','camera','','primary')):'')+
   line(btn('world',resume?'换存档':'存档取景','camera','',resume?'':'primary'),btn('image','导入图片','image'))+bar('bg-group',[['plates','背景库'],['buildings','建筑存档'],['scenes','自然地形']],A.bgGroup);
  html+=search('搜索背景或建筑',A.query);
 }
 if(st==='actors'){
  const a=A.actor();
  const names=Object.fromEntries(s.actors.map(q=>[q.id,q.name]));
  html=line(choose('选择人物',{...names,army:'人群队列'},A.selection==='army'?'army':a?.id,'actor'),act('add-actor','plus','添加人物'));
  if(A.selection!=='army')html+=bar('actor-tab',[['skin','皮肤'],['pose','动作'],['gear','装备'],['trim','纹饰'],['mob','生物']],A.tab);
  else if(A.tab==='mob')html+=bar('actor-tab',[['skin','皮肤'],['pose','动作'],['mob','生物']],A.tab);
  else html+=bar('army-tab',[['shape','队形'],['skin','队员皮肤'],['pose','动作']],A.armyTab);
  if(A.tab==='mob')html+=search('搜索动物、怪物或英文 ID',A.query)+line(choose('生物分类',{'':'全部生物',...C.mobGroups},A.mobGroup||'','mob-group'));
  if(A.tab==='pose'&&A.selection!=='army')html+=line(choose('动作类别',poseGroups,A.category,'category'));
 }
 if(st==='elements'){
  const particle=A.elementMode==='particle',three=A.elementMode==='3d',pool=C.labels.filter(d=>C.isSpatial(d)===three&&C.availableLabel(d));
  html=bar('element-mode',[['3d','3D 对象','box'],['2d','2D 元素','sticker'],['particle','粒子','sun']],A.elementMode)+
   (particle?btn('vault','大屏浏览粒子','maximize','particles','wide vault-open')+search('搜监守者、音波、图腾、方块…',A.query)+
    line(choose('粒子分类',C.particleOptions(),A.particleGroup||'','particle-group'),btn('pack','材质包','paint')):
   btn('vault','大屏浏览素材','maximize','sidebar','wide vault-open')+search(three?'搜生物、站脚平台、末地水晶…':'搜字体、爱心、箭头、名牌…',A.query)+
   line(choose('元素分类',{...groupList(pool,three?'所有 3D 对象':'常用元素'),...(!three?{'*':'全部元素'}:{})},A.category,'category'),three?btn('space','3D 布景','box'):btn('image-label','图片','plus')+btn('pixel-open','像素画','pixel'))+
   (three?btn('mod-library','导入模组模型 · JAR','box','','wide mod-open'):btn('vault','游戏界面 · 按钮与容器','screen','game-ui','wide')));
 }
 $('filter').innerHTML=html;A.choices();
};
A.choices=()=>{
 A.cancelPlayer?.();
 const q=A.query.toLowerCase().trim(),s=A.s,st=A.step;
 const filtered=arr=>C.findNamed(arr.filter(d=>!A.category||A.category==='*'||A.category===d.group),q);
 const target=$('choices');let html='';
 if(st==='templates'){
  const arr=filtered(C.templateOptions).filter(t=>!A.favoritesOnly||A.favorites.has(t.id));
  html=section(arr.length+' 套模板',q||A.category||A.favoritesOnly?btn('all-templates','显示全部','','','flat'):'')+'<div class="template-list">'+
   arr.map(d=>{
    const chosen=d.id===s.ref,src=C.local.cards[d.id]||C.local.photos[d.plate];
    return `<div class="template-row"><button class="template-card" data-action="apply-template" data-val="${d.id}" aria-pressed="${chosen}" title="${esc(d.creator+' · '+d.title)}">${src?img(src,d.name):'<span class="missing-preview">模板预览</span>'}<span><b class="cut">${esc(d.name)}</b><small>${esc(d.creator)} · ${d.id}${C.hasModelFit(d.id)?' · Hoplite':''}</small></span></button>${A.favoriteButton(d.id)}</div>`;
   }).join('')+'</div>';
  if(C.modelMatches(s).length)html=A.modelButton(A.actor(),true)+html;
  if(!arr.length)html+=blank(A.favoritesOnly&&!A.favorites.size?'还没有收藏。点模板左上角的星标添加。':'没有找到匹配的模板，请试试别的关键词。');
 }
 if(st==='backgrounds'){
  const plate=A.bgGroup==='plates',b=s.background;
  const builds=A.bgGroup==='buildings';
  const arr=filtered(plate?C.local.plates:builds?C.buildings:C.scenes);
  html=section(plate?'即用背景 · '+arr.length:builds?'可自由取景 · '+arr.length:'按当前材质渲染',builds?btn('credits','CC0 来源','info','','flat'):btn('pack','切换材质','','','flat'));
  if(builds)html+=note('选建筑后可转动相机、调整日照，也可保存原始蓝图。');
  html+=groupTiles(arr.map(d=>card(plate?'backdrop':builds?'structure':'scene',d.ref||d.id,plate?img(A.photoPath(d),d.name):builds?img(C.local.photos[d.plate]||'',d.name):thumb('scene',d.id,232,131),d.name,plate?b.kind==='plate'&&b.ref===d.ref:builds?b.building===d.id:b.scene===d.id,plate?d.area:builds?d.format:d.group)));
  if(!arr.length)html+=blank('没有匹配的背景');
 }
 if(st==='actors'){
  const a=A.actor();
  if(A.tab==='mob'){
   const all=C.mobFilter(A.mobGroup||'').filter(C.mobAvailable).map(id=>C.byLabel[id]);
   const found=q&&C.mobFilter(A.mobGroup||'',q);
   const mobs=q?[...new Set([...found.filter(C.mobAvailable).map(id=>C.byLabel[id]),...C.findElements(all,q)])]:all;
   html=btn('space','在 3D 世界里摆放','box','','wide')+section('生物 · '+mobs.length)+
    groupTiles(mobs.map(d=>card('add-mob',d.id,thumb('label',d.id,164,144),d.name,A.selected().obj.id===d.id)),true);
   if(!mobs.length)html+=blank('没有找到匹配的生物');
   if(!C.mobAvailable('mob-sulfur-cube')&&(!q||found?.includes('mob-sulfur-cube')))html+=note('硫方怪需要 Vanilla 26.2 或更新版本。');
  }else if(A.selection==='army'){
   const v=s.army;
   if(A.armyTab==='skin'){
    const marked=[...new Set(v.skins?.length?v.skins:[v.skin])];
    const uploads=[...new Set([...marked,...s.actors.map(a=>a.skin),...(v.customSkins||[])])].filter(k=>k.startsWith('file-')&&C.images.has(k));
    const skins=[...uploads.map((id,i)=>({id,name:'我的皮肤 '+(i+1)})),...C.skinStyles];
    html=btn('army-upload','导入多张皮肤','export','','wide primary')+
     line(btn('army-skin','跟主角一样','user'),btn('army-mix','混合搭配','users'))+
     section(marked.length+' 种队员皮肤')+note('点选多张混用，再点一次取消。队员分配会随工程保存。')+
     groupTiles(skins.map(d=>card('army-pick',d.id,thumb('pick-skin',d.id,134,150),d.name,marked.includes(d.id))),true);
   }else if(A.armyTab==='pose'){
    html=btn('pose-studio','3D 动作编排','box','','wide rig-open')+line(btn('army-pose','套用主角动作','user'),mirrorButton(v,'army-mirror'))+
     btn('personal-poses','我的动作','folder','','wide')+section('全队动作')+groupTiles(C.poses.map(d=>card('army-action',d.id,thumb('pose-army',d.id,130,144),d.name,v.pose===d.id)),true);
   }else{
    html=section('常用构图')+'<div class="audience-pick">'+card('shape','audience',thumb('shape','audience',384,120),'前景围观 · 背对镜头',v.shape==='audience')+'</div>'+
     section('排列方式')+groupTiles([['clash','两军对冲'],['terrace','阶梯看台'],['blocks','分组方阵'],['ranks','整排队列'],['arc','弧形包围'],['crowd','自由散布']].map(([key,name])=>card('shape',key,thumb('shape',key,202,126),name,v.shape===key)))+
     section('画布上的控制点')+note('拖蓝色十字调整消失点。切换「面向目标」后，拖橙色靶心决定全队看向哪里。')+
     section('队员')+line(btn('army-tab','混搭皮肤','users','skin'),btn('army-tab','更换动作','move','pose'))+
     line(btn('army-skin','套用主角皮肤'),btn('army-pose','套用主角动作'));
   }
  }else if(!a)html=blank('还没有人物')+btn('add-actor','添加主角','plus','','wide primary')+btn('closet','我的角色','user','','wide');
  else if(A.tab==='pose'){
   const arr=filtered(C.poses);
   html=btn('pose-studio','3D 动作编排','box','','wide rig-open')+
    btn('label','添加第一人称动作','camera','first-person','wide')+line(mirrorButton(a),btn('plant','站稳','focus'))+
    line(btn('personal-poses','我的动作','folder'),btn('stash-pose','保存动作','plus'))+
    toggle('换动作保留视角','a.keepView')+section(arr.length+' 个可调动作')+groupTiles(arr.map(d=>card('pose',d.id,thumb('pose',d.id,133,157),d.name,a.pose===d.id)),true);
  }else html=A.playerPanel(a,A.tab);
 }
 if(st==='elements'){
  const hot=['first-person','aim-ring','hardcore','rank','player','double-life','pointer-red','pointer-white','focus-life','ht','level','mystery-life','single','voice'];
  const three=A.elementMode==='3d',pool=C.labels.filter(d=>C.isSpatial(d)===three&&C.availableLabel(d)),all=three||!!q||!!A.category;
  const arr=A.elementMode==='particle'?C.particleRows(A.particleGroup,q):all?C.findElements(pool,q).filter(d=>!A.category||A.category==='*'||A.category===d.group):hot.map(k=>C.byLabel[k]).filter(Boolean);
  html=A.elementMode==='particle'?section(arr.length+' 个粒子 · '+C.pack.version)+note('可直接用在 2D 画布，也能放进 3D 场景。'):section(all?arr.length+(three?' 个 3D 对象':' 个元素'):'常用 · '+pool.length+' 个元素',three?'':all?btn('popular','返回常用','','','flat'):btn('all-labels','看全部','','','flat'));
  html+=groupTiles(arr.slice(0,A.page).map(d=>card('label',d.id,thumb('label',d.id,201,110),d.name,A.selected().obj.id===d.id,d.ref)));
  if(three&&!q&&!A.category)html+=btn('vault','更多立体物品与方块','box','solid','wide');
  if(!arr.length)html+=blank('没找到符合条件的素材，可切换 2D / 3D 分类。');
  if(A.page<arr.length)html+=section('',btn('more','显示更多','down','','wide'));
 }
 target.innerHTML=html;target.scrollTop=0;A.previews(target);
};
A.handButtons=a=>[['right','右手'],['left','左手']].map(([k,title])=>{
 const gem=a[k]==='item/mace'&&a.hands[k].amethyst3d;
 const key=gem?'amethyst':a[k],custom=!!a.hands[k].cuboids,name=gem?'紫晶重锤':custom?'立体模型':key.startsWith('file-')?'导入图片':C.propNames[key]||C.resourceName(key);
 return `<button class="slot" data-action="hand" data-val="${k}">${custom?thumb('hand-model',k,68,68):thumb('item',key,68,68)}<small>${title}</small><span class="cut">${esc(name)}</span>${icon('next')}</button>`;
}).join('');
const transform=(p,w)=>slide('水平位置',p+'.x',-800,2080)+slide('垂直位置',p+'.y',-900,1700)+slide('大小',p+'.'+w,30,1700);
const shieldPatterns={vanilla:'Vanilla 原版木盾',wood:'原版木纹调色',plain:'纯色',text:'像素字母',crescent:'弦月',bars:'断纹',squares:'棋格',gem:'方形晶核',circle:'圆形',stripe_center:'竖条',stripe_middle:'横条',rhombus:'菱形',creeper:'苦力怕',cross:'斜十字',skull:'头颅',flower:'花朵',mojang:'徽记',gradient:'渐变',globe:'地球',flow:'涡流',
 border:'边框',bricks:'砖纹',curly_border:'波纹边框',diagonal_left:'左斜分',diagonal_right:'右斜分',
 diagonal_up_left:'左上斜分',diagonal_up_right:'右上斜分',gradient_up:'向上渐变',guster:'旋风',
 half_horizontal:'上半',half_horizontal_bottom:'下半',half_vertical:'左半',half_vertical_right:'右半',
 piglin:'猪鼻',small_stripes:'竖纹',square_bottom_left:'左下方块',square_bottom_right:'右下方块',
 square_top_left:'左上方块',square_top_right:'右上方块',straight_cross:'十字',stripe_bottom:'底边',
 stripe_downleft:'左下斜条',stripe_downright:'右下斜条',stripe_left:'左边',stripe_right:'右边',stripe_top:'顶边',
 triangle_bottom:'底部三角',triangle_top:'顶部三角',triangles_bottom:'底部锯齿',triangles_top:'顶部锯齿'};
function armorControls(a,more=false,stage=null){
 const {select}=costumeFields(a,stage);
 const materials=key=>({...C.trimColors,...(key?.startsWith('#')?{[key]:'自选色 '+key}:{})});
 let content=select('整套纹饰','a.trim',C.trimStyles,'none')+select('整套材质','a.trimColor',materials(a.trimColor),'redstone');
 if(more){
  content+=note('花纹、材质和附魔可分别跟随整套或单独设置。')+
   Object.entries(C.gearSlots).map(([part,name])=>{
    const key='a.trims.'+part;
    return '<div class="trim-piece">'+select(name+'花纹',key+'.trim',{inherit:'跟随整套',...C.trimStyles})+
     select(name+'材质',key+'.trimColor',{inherit:'跟随整套',...materials(a.trims[part].trimColor)})+
     select(name+'附魔',key+'.glint',{inherit:'跟随整套',on:'开启',off:'关闭'})+'</div>';
   }).join('')+line(btn('trim-reset','全部跟随整套','undo'));
 }else content+=line(btn('actor-tab','按部位试纹饰','box','trim'));
 return details(stage?'各部位纹饰与附魔':'盔甲纹饰',content,!stage,'box');
}
A.handControls=handControls;
function handControls(a,side,stage=null){
 const {toggle,color,slide,textField,select}=costumeFields(a,stage);
 const tag=side==='right'?'右手':'左手',d=a[side],key='a.hands.'+side;
 const inHand=a.hands[side];
 const active=d!=='none',name=d==='item/mace'&&inHand.amethyst3d?'紫晶重锤':inHand.cuboids?'立体模型':active?d.startsWith('file-')?'导入物品':C.resourceName(d):'空手';
 const content=line(btn('hand',active?'更换物品':'选择物品','box',side),active?btn('reset-hand','重置握持','undo',side):'')+
  (active?toggle('随动作调整握持',key+'.auto')+toggle('物品附魔',key+'.glint')+(inHand.glint?slide('光泽倍率 (%)',key+'.shine',0,250)+slide('道具泛光 (%)',key+'.halo',0,160)+toggle('独立光泽色',key+'.ownTint')+(inHand.ownTint?color('物品光泽色',key+'.tint'):''):'')+
    slide('物品亮度 (%)',key+'.brightness',30,190)+
    slide('大小 (%)',key+'.scale',20,240)+(!inHand.cuboids&&!(d==='item/end_crystal'&&inHand.crystal3d)&&!(d==='item/mace'&&inHand.amethyst3d)&&C.extrudedItem(d)?
     line(btn('item-vanilla',C.isLocalModel(d)?'默认厚度':'原版厚度','',side),btn('item-volume','显出侧面','box',side))+
     slide('模型厚度 (%)',key+'.depth',30,300)+
     (C.itemAxis(d)?slide('侧面转角 (°)',key+'.facet',-90,90):'')+
     slide('边缘反光 (%)',key+'.edgeLight',0,100):'')+
    (d==='item/mace'?toggle('紫晶重锤 · 立体造型',key+'.amethyst3d')+
     (inHand.amethyst3d&&side==='right'?btn('pose','套用双手合握动作','move','together','wide'):''):'')+
    (d==='item/end_crystal'?toggle('立体末地水晶',key+'.crystal3d')+(inHand.crystal3d?slide('水晶旋转 (°)',key+'.crystalPhase',0,360):''):'')+
    (d==='item/trident'?slide('顶部比例 (%)',key+'.crest',70,240)+(inHand.glint?slide('顶部高光 (%)',key+'.tip',0,200):''):'')+
    (!C.isLocalModel(d)&&/_(sword|spear)$/.test(d)?slide(d.endsWith('_spear')?'长矛宽度 (%)':'剑身宽度 (%)',key+'.profileWidth',40,150)+(inHand.glint?slide(d.endsWith('_spear')?'矛尖高光 (%)':'剑尖高光 (%)',key+'.tip',0,200)+
      slide('双色渐变 (%)',key+'.gradient',0,100)+(inHand.gradient?color('末端光泽',key+'.endTint'):''):''):'')+slide('抬起 (°)',key+'.pitch',-180,180)+
    slide('左右转动 (°)',key+'.yaw',-180,180)+slide('翻转 (°)',key+'.roll',-180,180)+
    slide('左右偏移',key+'.x',-12,12,.1)+slide('上下偏移',key+'.y',-12,12,.1)+slide('前后偏移',key+'.z',-12,12,.1)+
    (d==='item/shield'?slide('盾面高度 (%)',key+'.shieldHeight',45,140)+select('盾面图案','a.shieldPattern',shieldPatterns)+(a.shieldPattern==='vanilla'?'':color('盾面颜色','a.shield','#9255ed')+(a.shieldPattern==='text'?textField('盾面字母或数字','a.shieldText',3):'')+(['plain','wood'].includes(a.shieldPattern)?'':color('图案颜色','a.shieldInk'))):''):'');
 return stage?content:details(tag+' · '+name,content,!!inHand&&side===A.hand,'box');
}
function outlinePanel(a){
 return details('轮廓与融合',
  slide('人物亮度 (%)','a.exposure',35,180)+slide('面部亮度 (%)','a.faceExposure',15,200)+slide('人物对比度 (%)','a.contrast',40,190)+slide('人物饱和度 (%)','a.saturation',0,190)+slide('脚下阴影 (%)','a.shadow',0,135)+
  (A.s.background.view&&!A.pinned(a.id)?ctrl('按地形裁切阴影',`<input type="checkbox" data-field="a.autoShadow" ${a.autoShadow!==false?'checked':''}>`):'')+
  slide('投影下移 (像素)','a.shadowDrop',0,720)+slide('投影水平偏移','a.shadowShift',-640,640)+
  note('跳跃或飞行时，把投影下移到地面。站立时设回 0，恢复脚底接触影。')+
  section('眼部发光')+toggle('点亮双眼','a.eyeLit')+(a.eyeLit?color('眼部光色','a.eyeInk')+
   slide('眼睛所在行','a.eyeRow',1,8)+slide('眼部光晕 (%)','a.eyeGlow',0,200)+note('从头顶向下数第几行。只点亮皮肤正面，头盔或物品挡住时光晕会跟着消失。'):'')+
  section('轮廓光')+select('照亮哪一侧','a.rimSide',{light:'跟随主光',left:'左侧',right:'右侧',all:'全部边缘'})+
  slide('边缘亮度 (%)','a.rim',0,150)+slide('亮边宽度','a.rimWidth',0,28)+slide('羽化 (%)','a.rimSoft',0,100)+slide('柔光过渡 (%)','a.rimWrap',0,100)+
  slide('内部接缝亮度 (%)','a.rimInner',0,100)+note('头盔开口和衣领默认不加亮。调高可突出重叠的部件，100% 恢复旧版亮度。')+
  toggle('单独设颜色','a.rimTint')+(a.rimTint?color('亮边颜色','a.rimColor'):'')+
  section('描边')+slide('描边宽度','a.outline',0,24)+color('描边颜色','a.stroke')+slide('不透明度 (%)','a.strokeOpacity',0,100)+
  slide('柔化','a.strokeSoft',0,26)+slide('人物虚化','a.depthBlur',0,22)+section('运动拖影')+
  slide('拖影强度 (%)','a.trail',0,100)+(a.trail?slide('拖影距离 (%)','a.trailLength',0,120)+slide('拖影方向 (°)','a.trailAngle',0,360):'')+
  section('像素消散')+
  slide('消散范围 (%)','a.disperse',0,100)+(a.disperse?select('消散方向','a.disperseSide',{right:'向右',left:'向左'})+
  slide('粒子距离 (%)','a.disperseReach',0,150):''),false,'sun');
}
function platformSize(d){
 const count=(key,label)=>`<div class="block-count">
  <label for="platform-${key}">${label}（格）</label><div>
  ${btn('platform-step','','minus',key+'-','','减少一格'+label)}
  <input id="platform-${key}" type="number" min="1" max="${C.platformLimits[key]}" step="1" inputmode="numeric"
   aria-label="${label}（格）" data-field="o.${key}" value="${d[key]}">
  ${btn('platform-step','','plus',key+'+','','增加一格'+label)}
  </div></div>`;
 return '<section class="block platform-size"><div class="platform-heading">'+icon('grid')+
  '<b>台面尺寸</b><span id="platform-area" aria-live="polite">共 '+d.span*d.depth+' 格</span>'+
  btn('platform-size','互换','swap','swap','flat','互换宽度和长度')+'</div>'+
  '<div class="platform-axes">'+count('span','宽度')+'<b>×</b>'+count('depth','长度')+'</div>'+
  bar('platform-size',[[1,1],[3,2],[3,3],[5,3]].map(([w,l])=>[w+'x'+l,w+' × '+l]),d.span+'x'+d.depth)+
  slide('厚度 (格)','o.rise',1,C.platformLimits.rise)+slide('画面宽度 (像素)','o.width',12,3600)+'</section>';
}
A.syncPlatformSize=d=>{
 const area=$('platform-area');if(!area)return;
 area.textContent='共 '+d.span*d.depth+' 格';
 const root=area.closest('.platform-size');
 for(const b of root.querySelectorAll('.bar button'))b.setAttribute('aria-pressed',b.dataset.val===d.span+'x'+d.depth);
 const width=root.querySelector('[data-field="o.width"]');width.value=d.width;A.synchronise(width,d.width);
};
function laneOptions(d){
 return d.dividers?.length?Object.fromEntries(C.splitSides(d).map((side,i)=>[side,'第 '+(i+1)+' 屏'])):{left:'只在左侧',right:'只在右侧'};
}
function splitTools(u){
 const n=C.splitSides(u).length,i=A.splitIndex(),p=i?'duel.dividers.'+(i-1):'duel',last=i===n-2;
 const left=i?p+'.tone':'duel.left',right=last?'duel.right':'duel.dividers.'+i+'.tone';
 const label=idx=>n===2?(idx?'右侧':'左侧'):'屏 '+(idx+1);
 const available=A.s.actors.filter(a=>a.visible&&!A.positionLocked(a.id)).length;
 return '<div class="split-rows">'+
  line(n<C.splitLimit?btn('split-add','添加分隔线','plus'):'',btn('split-even','等分 '+n+' 屏','split'))+
  (n>2?'<div class="split-numbers" role="group" aria-label="选择分隔线">'+C.splitLines(u).map((_,j)=>btn('split-select',String(j+1),'',String(j),i===j?'chosen':'','分隔线 '+(j+1))).join('')+btn('split-remove','','trash','','flat','删除选中分隔线并合并两屏')+'</div>':'')+
  slide((n>2?'线 '+(i+1)+' · ':'')+'分界位置 (%)',p+'.center',n>2?4:20,n>2?96:80,n>2?.1:1)+slide('倾斜角 (°)',p+'.angle',-38,38,n>2?.1:1)+
  slide('分隔线宽度',p+'.width',0,45)+color('分隔线颜色',p+'.line')+
  '<div class="duel-colors">'+color(label(i),left)+btn('swap-colors','','swap','','flat','互换两侧颜色')+color(label(i+1),right)+'</div>'+
  line(btn('split-pair',(available<n?'补齐并排布':'左右排布')+(n>2?n+' 人':'双人'),'users'),btn('swap-players','交换站位','swap'))+
  note('拖动分隔点可调位置和角度。选中人物、图片或文字后，在「分屏显示」里指定所在画面。')+
  '</div>';
}
function povPanel(d){
 const active=d.resource!=='none',name=!active?'空手':d.povGem?'紫晶重锤':C.resourceName(d.resource);
 const skins=skinList();
 if(!Object.hasOwn(skins,d.povSkin))skins[d.povSkin]='本机皮肤';
 for(const a of A.s.actors)if(a.skin.startsWith('file-'))skins[a.skin]=a.player||a.name+' · 本机皮肤';
 const item=btn('pov-item',name+' · 换物品','box','','wide');
 return details('第一人称动作',
  line(item,btn('pov-home','贴边','focus','','','将手臂放回当前画幅边缘'))+
  bar('pov-side',[['left','左手'],['right','右手']],d.povSide)+
  bar('pov-pose',Object.entries(C.povPoses),d.povPose)+
  slide('动作进度 (%)','o.povFrame',0,100)+
  (active?toggle('物品附魔','o.povGlint')+(d.povGlint?color('附魔颜色','o.povTint'):''):'')+
  line(btn('pov-reticle','加瞄准环','focus'),btn('pov-aim','瞄准构图','layers'))+
  note('瞄准构图会套用冰蓝背景，添加可编辑的标题和准星。'),true,'camera')+
  details('手臂与物品',
   (active?toggle('显示手臂','o.povSleeve'):'')+
   (!active||d.povSleeve?select('手臂皮肤','o.povSkin',skins)+
     line(btn('pov-skin','导入皮肤','image'),btn('pov-borrow','沿用角色','user'))+
     toggle('细手臂','o.povSlim')+toggle('皮肤外层','o.povOuter'):'')+
   slide('亮度 (%)','o.povLight',20,180)+
   (active?slide('物品大小 (%)','o.povScale',40,180)+
    (/_(sword|spear)$/.test(d.resource)?slide('刃宽 (%)','o.povBlade',45,140)+(d.povGlint?slide('附魔染色 (%)','o.povWash',0,100):''):'')+
    slide('俯仰 (°)','o.povPitch',-90,90)+
    slide('左右转动 (°)','o.povYaw',-90,90)+slide('翻转 (°)','o.povRoll',-180,180)+
    btn('pov-reset','重置握持','undo','','wide'):''),false,'box');
}
function tonePanel(d){
 const key=d.toneAmount?Object.keys(C.backdropTones).find(k=>C.backdropTones[k][1]===d.toneColor):'off';
 return details('背景滤镜',bar('bg-tone',[['off','原色'],...Object.entries(C.backdropTones).map(([k,v])=>[k,v[0]])],key)+
  select('滤镜模式','b.toneMode',{mono:'单色 · 保留明暗',solid:'纯色叠加'},'mono')+
  color('背景色','b.toneColor','#249bd9')+slide('滤镜强度 (%)','b.toneAmount',0,100)+
  note('只改变底图，不影响人物、武器和文字。'),!!d.toneAmount,'paint');
}
A.objectPanel=()=>{
 const {obj:d,kind,name}=A.selected(),a=A.actor(),s=A.s,p=C.plateByRef[s.background.ref];
 let html=`<div class="object-head"><b class="cut">${esc(name)}</b><div class="fill"></div>`;
 const locked=kind!=='bg'&&A.locked(A.selection);
 if(kind!=='bg')html+=act('canvas-lock',locked?'lock':'unlock',locked?'解除画布锁定 (L)':'锁定画布操作 (L)',A.selection);
 if(['label','actor'].includes(kind))html+=act('duplicate','copy','复制')+act('toggle',d.visible?'eye':'hide','显示或隐藏',A.selection)+act('remove','trash','删除');
 html+='</div>';
 if(locked)html+=note('已锁定画布操作。仍可在右侧调整参数，按 L 解锁。');
 if(kind==='actor'||kind==='label')html+=A.layerOrder.panel(d,kind==='actor'?'a':'o');
 if(s.duel?.enabled&&(kind==='actor'||kind==='label'&&d.id!=='platform')){
  html+=select('分屏显示',kind==='actor'?'a.lane':'o.lane',{'':'整幅',...laneOptions(s.duel)},'');
 }
 if(!s.duel&&kind==='bg')html+=btn('canvas-split','开启左右分屏','split','','wide');
 if(kind==='actor'||kind==='label'&&C.spatialLabel(d)){
  const anchored=C.placedStand(s.background,d);
  if(anchored)html+=A.canvasStand.panel();
  html+=line(btn('stage-object',anchored?'进入 3D 布景':'放进 3D 场景','box'),anchored?btn('release-object','移回 2D','layers'):'');
  if(anchored&&!A.canvasStand.active())html+='<div class="pin-note">'+icon('lock')+'<span><b>3D 站位已锁定</b>　按 G 调整站位，按 P 摆动作。移回 2D 后会解除与场景的关联。</span></div>';
 }
 let duel='';
 if(s.duel&&['actor','bg'].includes(kind)){
  const u=s.duel,actors=s.actors.filter(v=>v.lane).sort((a,b)=>a.lane.localeCompare(b.lane));
  duel=details('分屏构图',
   (actors.length&&!u.dividers?.length?line(...actors.slice(0,2).map(v=>btn('select',v.lane==='left'?'左侧人物':'右侧人物','user',v.id,v===d?'chosen':''))):'')+
   (kind==='actor'&&A.badge()?textField('玩家名','badge.text',16):'')+
   toggle('启用分屏','duel.enabled')+
   (u.enabled?splitTools(u)+
    select('跨过分隔线','duel.cross',{none:'都不跨线',...(u.dividers?.length?laneOptions(u):{left:'左侧人物',right:'右侧人物'}),both:'全部人物'},'none')+
    ctrl('分屏背景',`<input type="checkbox" data-field="duel.paintBackground" ${u.paintBackground!==false?'checked':''}>`)+
    select('背景风格','duel.style',C.duelStyles,'burst')+
    slide('背景染色 (%)','duel.tint',0,100)+slide('粒子密度 (%)','duel.sparks',0,100)+slide('底部雾气 (%)','duel.haze',0,100)+
    btn('duel-reset','重置分屏','undo','','wide'):''),
   kind==='bg','split');
  if(kind==='bg')html+=duel;
 }
 if(kind==='actor'){
  const person=A.step==='actors',gear=person&&A.tab==='gear',trim=person&&A.tab==='trim',posing=person&&A.tab==='pose';
  html+='<div class="actor-tabs">'+line(btn('skin','皮肤','user','',person&&A.tab==='skin'?'chosen':''),btn('action','动作库','bone','',posing?'chosen':''),btn('gear','装备','box','',gear||trim?'chosen':''))+'</div>';
  const aiming=a.facing==='point';
  const support=s.labels.find(v=>v.id==='platform'&&v.bind===a.id);
  const heading=details('朝向',
   line(`<button type="button" data-action="actor-facing" aria-pressed="${aiming}" title="切换固定朝向和面向目标">${icon('focus')}面向目标</button>`,
    aiming?btn('pick-aim','重新选点'):btn('turn','面向镜头','','0'))+
   (aiming?note('拖动橙色靶心，或点「重新选点」设置目标。转身会切回固定朝向。'):'')+
   slide('转身 (°)','a.yaw',0,360,.1)+
   line(...[['0','正面'],['90','右转'],['180','背面'],['270','左转']].map(([v,name])=>btn('turn',name,'',v,'','转到 '+v+'°')))+
   slide('俯仰 (°)','a.pitch',-180,180,.1)+slide('身体倾斜 (°)','a.roll',-90,90),false,'focus');
  const joint=choose('关节',C.joints,A.joint,'joint');
  const sleeve=A.joint==='ra'?'a.hands.right':A.joint==='la'?'a.hands.left':'';
  const pose=details('动作',
   btn('pose-studio','3D 动作编排','bone','','wide rig-open')+
   line(mirrorButton(a),btn('plant','站稳','feet'))+
   line(joint,btn('joint-reset','重置关节'))+
   ['前后','左右','摆动'].map((t,i)=>slide(t+' (°)','joint.'+A.joint+'.'+i,-180,180)).join('')+
   (sleeve?slide('手臂扭转 (°)',sleeve+'.twist',-90,90)+slide('手臂粗细 (%)',sleeve+'.armWidth',70,160):''),posing,'bone');
  if(gear||trim){
   if(gear)html+=bar('active-hand',[['right','右手'],['left','左手']],A.hand)+handControls(a,A.hand);
   html+=glintControls(a,gear,trim);
   html+=armorControls(a,trim);
  }
  html+=posing?pose+heading:heading+pose;
  html+=details('受击变红',toggle('受击变红','a.hurt')+
   (a.hurt?slide('变红强度 (%)','a.hurtStrength',0,100)+slide('受击帧','a.hurtFrame',0,9)+A.frameStrip('hurtFrame',0,9)+
    toggle('盔甲同步变红','a.hurtArmor')+note('第 0 帧最强，随后逐渐恢复。手持物不变色。'):''),false,'user');
  html+=details('死亡倒地',toggle('死亡倒地','a.dying')+(a.dying?
   select('倒地方向','a.deathSide',{right:'向右倒',left:'向左倒'})+slide('倒地帧','a.deathFrame',1,20)+A.frameStrip('deathFrame',1,20)+
   toggle('死亡泛红','a.deathRed')+(a.deathRed?toggle('盔甲同步泛红','a.deathArmor')+(!a.hurt?slide('变红强度 (%)','a.hurtStrength',0,100):''):'')+
   note('第 1 帧站立，第 14 帧倒地。保持当前装备和肢体姿势。')+btn('attached-particle','添加死亡白烟','sun','poof','wide'):''),false,'user');
  html+=details('站位与透视',
   (p?.stands.length?line(btn('settle','吸附到站位','focus'),btn('place','选位置','move')):'')+
   (C.placedStand(s.background,a)?note('由 3D 输出镜头控制。按 G 调整站位，进入 3D 布景可重新取景。'):
    slide('近大远小','a.perspective',0,100)+(a.perspective?slide('镜头横移','a.lensShift',-32,32):''))+
   slide('人物高度','a.size',55,1550)+slide('头部大小 (%)','a.headScale',60,180)+slide('水平位置','a.x',-480,1760)+slide('脚底高度坐标','a.y',-200,1600)+
   slide('画布旋转 (°)','a.rotation',-180,180)+textField('名称','a.name',24),false,'move');
  html+=details('站脚与遮挡',
   (C.placedStand(s.background,a)?'':select('前后层级','a.layer2d',{auto:'自动 · 按脚底排序',front:'人物前排',back:'人物后排',under:'站脚平台后方'},'auto'))+
   (support?btn('select','调整站脚平台','box',support.uid,'wide'):btn('label','添加站脚平台','box','platform','wide'))+
   line(btn('mask-line',a.mask?'重设遮挡线':'蒙版遮挡','layers'),btn('advanced','钢笔蒙版','pen'))+A.maskPanel(a,true),false,'layers');
  html+=outlinePanel(a);
  html+=duel;
  html+=line(btn('nameplate','加名牌','sticker'),btn('army',s.army.show?'调整人群':'添加人群','users'));
 }else if(kind==='army'){
  html+=A.maskPanel(d);
  const actorList=Object.fromEntries(s.actors.filter(a=>a.visible).map(a=>[a.id,a.name]));
  const pool=new Set(d.skins);
  html+=details('全队朝向',bar('facing',[['fixed','统一朝向'],['point','面向目标'],['actor','看向人物']],d.facing)+
   (d.facing==='fixed'?slide(d.shape==='clash'?'双方偏转 (°)':'朝向 (°)','g.direction',0,360):
    d.facing==='point'?note('拖动画面上的橙色靶心，每个人都会看向它。')+
     slide('目标 X','g.targetX',0,1280)+slide('目标 Y','g.targetY',0,720):
     select('跟随人物','g.targetId',actorList)+note('人物移动时自动跟随。拖靶心可切换到自由目标。'))+
   line(btn('focus-hero','看向主角','user'),btn('center-target','放置目标','focus'))+
   select('队员动作','g.pose',poses)+toggle('镜像动作','g.mirror'),true,'focus');
  html+=details('人群队列',toggle('显示人群','g.show')+
   select('队形','g.shape',{clash:'两军对冲',terrace:'阶梯看台',audience:'前景围观',blocks:'分组方阵',ranks:'整排队列',arc:'弧形包围',crowd:'自由散布'})+
   (d.shape==='audience'?note('近排脚底可放到画外。拖橙色靶心改变视线，远排会自动补齐两侧。')+slide('抬头 (°)','g.lookUp',-25,45)+slide('自然错位 (%)','g.scatter',0,95):'')+
   (d.shape==='ranks'?slide('自然错位 (%)','g.rankScatter',0,95):'')+
   (d.shape==='terrace'?note('前排保持平齐。用「两翼抬高」控制后排两侧的坡度。')+slide('后排错位 (%)','g.scatter',0,95):d.shape==='clash'?note('两军默认相向冲锋。调节中间留道、两翼高度，或选一个共同目标。'):'')+
   slide(d.shape==='audience'?'近排人数':'每排人数','g.columns',1,180)+slide('排数','g.rows',1,120)+slide('人物大小','g.size',8,C.maxCrowdSize)+
   slide('队员侧倾 (°)','g.lean',-45,45)+slide('队形宽度 (%)','g.spread',30,210)+slide(['audience','clash','terrace','ranks'].includes(d.shape)?'中间留道':'横向间距','g.gap',0,d.shape==='ranks'?260:99)+
   (d.shape==='blocks'?slide('每组列数','g.blockCols',1,36)+slide('每组排数','g.blockRows',1,36)+slide('前后留空 (排)','g.depthGap',0,40)+slide('远排疏密 (%)','g.depthCurve',65,250)+slide('侧向透视 (%)','g.sideDepth',-40,40):''),
   true,'users');
  html+=details('队员外观',line(btn('army-tab','混搭皮肤 · '+pool.size+' 种','users','skin'),btn('army-tab','动作库','move','pose'))+
    select('统一皮肤','g.skin',{...(pool.size>1?{mixed:'混搭中 · '+pool.size+' 种'}:{}),...skinList(),...(d.skin.startsWith('file-')?{[d.skin]:'自定义皮肤'} :{})},'',pool.size>1?'mixed':d.skin)+
    select('盔甲','g.armor',armors)+select('右侧队伍','g.secondArmor',{same:'跟随主队',...armors})+(d.armor!=='none'?slide('头盔下的阴影','g.visor',0,100):'')+slide('队员亮度 (%)','g.exposure',15,200)+slide('队员饱和度 (%)','g.saturation',0,200)+slide('下方压暗 (%)','g.lowerShade',0,100)+toggle('附魔光泽','g.glint')+(d.glint?slide('附魔强度','g.glintAmount',0,140):'')+
    (d.glint&&(d.shape==='clash'||!['same','none'].includes(d.secondArmor))?range('右队附魔强度','g.secondGlintAmount',0,140,d.secondGlintAmount??d.glintAmount):'')+
    (d.armor!=='none'||!['same','none'].includes(d.secondArmor)?select('盔甲纹饰','g.trim',C.trimStyles)+(d.trim&&d.trim!=='none'?select('纹饰材质','g.trimColor',C.trimColors):''):'')+
    (d.shape==='clash'||!['same','none'].includes(d.secondArmor)?select('右队纹饰','g.secondTrim',{inherit:'跟随主队',...C.trimStyles})+
     (d.secondTrim==='none'||d.secondTrim==='inherit'&&d.trim==='none'?'':select('右队材质','g.secondTrimColor',{inherit:'跟随主队',...C.trimColors})):'')+
    toggle('队员隐身 · 只显示装备','g.armorOnly')+select('右手','g.item',gearOptions)+select('左手','g.left',gearOptions)+
    ([d.item,d.left].some(k=>k&&k!=='none'&&k!=='item/shield')?select('持物姿势','g.carry',C.carryOptions,'',d.carry||'auto'):'')+
    ([d.item,d.left].includes('item/shield')?toggle('横向持盾','g.shieldHorizontal')+select('盾面图案','g.shieldPattern',shieldPatterns)+(d.shieldPattern==='vanilla'?'':color('盾面颜色','g.shield')+(d.shieldPattern==='text'?textField('盾面字母或数字','g.shieldText',3):'')+(['plain','wood'].includes(d.shieldPattern)?'':color('图案颜色','g.shieldInk')))+slide('盾面亮度 (%)','g.shieldBrightness',35,190)+slide('盾面转角 (°)','g.shieldTurn',-90,90)+toggle('盾牌附魔','g.shieldGlint'):'')+
    slide('朝向差异 (°)','g.variation',0,75)+line(btn('army-random','重新分配皮肤','redo')),A.armyTab!=='shape','box');
  html+=details('透视与远近',note('蓝色十字是消失点，拖动蓝线两端可改变最近和最远一排的位置。')+
    slide('消失点 X','g.x',-360,1640)+slide('消失点 Y','g.y',-1200,700)+slide('最远一排','g.top',0,720)+slide('最近一排','g.bottom',0,950)+
    slide('横向偏移','g.shift',-800,800)+slide('地面倾斜','g.tilt',-60,60)+(d.shape==='audience'?'':slide('两翼抬高','g.bank',-400,400))+slide('俯仰角 (°)','g.pitch',-60,60)+slide('边缘透视 (%)','g.perspective',0,100)+slide('远排大小 (%)','g.farScale',25,140)+slide(d.shape==='audience'?'远处压暗 (%)':'远处淡化 (%)','g.fade',0,90)+slide('方阵投影 (%)','g.cast',0,100),false,'focus');
 }else if(kind==='bg'){
  const plate=d.kind==='plate'?p:null;
  html+=tonePanel(d);
  html+=details(plate?.name||d.name||'自定义场景',(plate?note(plate.hint):note('双击画面中的人物，切换到对应的动作库。'))+
   line(btn('image','导入图片','image'),btn('world','存档取景','camera'))+
   (plate?line(btn('align-all','按背景重排人物','focus')):'')+
   (plate?line(btn('plate-save','保存背景','download',plate.ref),plate.building?btn('structure','重新取景','camera',plate.building):''):'')+
   (A.canReframe(d)?line(btn('reframe','重新取景','camera')):''),true,'mountain');
  html+=details('画面',slide('背景大小 (%)','b.zoom',100,250)+slide('水平偏移','b.dx',-960,960)+slide('垂直偏移','b.dy',-540,540)+
    slide('背景亮度 (%)','b.brightness',20,170)+slide('背景饱和度 (%)','b.saturation',0,170)+slide('细节清晰度 (%)','b.detail',0,100)+slide('背景虚化','b.blur',0,24));
  html+=details('背景夜色',slide('夜色强度 (%)','b.night',0,100)+color('天光颜色','b.skyColor','#f8103a')+slide('天光横向位置','b.skyX',0,1280),!!d.night,'sun');
  html+=btn('pack','选择材质包','paint','','wide');
 }else if(d.id==='platform'){
  const blocks=C.platformBlocks.filter(k=>C.handBlock('block/'+k)),options=Object.fromEntries(blocks.map(k=>[k,C.resourceName('block/'+k)]));
  const owner=Object.fromEntries(s.actors.map(q=>[q.id,q.name]));
  html+=platformSize(d);
  html+=details('站脚点',select('站立人物','o.bind',{'':'自由摆放',...owner})+
   line(btn('platform-center','站脚点居中','focus'),d.bind?btn('platform-free','取消跟随'):
    btn('platform-place',A.actor()?'人物站上去':'添加人物','user'))+
   note('拖动青色脚印调整站位，按住 Shift 吸附到方块中心。'),true,'feet');
  html+=A.maskPanel(d);
  html+=details('平台材质',(d.file?note('当前使用工坊方块，点下方方块可换回内置纹理。'):select('方块纹理','o.block',options))+
   '<div class="platform-picks">'+blocks.slice(0,12).map(k=>card('platform-block',k,thumb('platform-block',k,116,65),options[k],!d.file&&d.block===k)).join('')+'</div>'+
   line(btn('pack','切换材质包','paint'),btn('platform-more','全部方块','box')),true,'box');
  html+=details('角度与透视',slide('左右转向 (°)','o.azimuth',0,89)+slide('俯仰角 (°)','o.tilt',-65,75)+
   slide('近大远小','o.convergence',0,70)+
   note('负值为仰视，平台前沿会遮住站在台上的脚。')+toggle('水平翻转','o.flip'),true,'move');
  html+=details('平台外观',slide('平台亮度 (%)','o.brightness',20,190)+slide('不透明度 (%)','o.opacity',0,100),false,'sun');
  html+=details('精确位置',slide('水平偏移','o.x',-1500,1920)+slide('垂直偏移','o.y',-1050,1440)+slide('画布旋转 (°)','o.angle',-180,180,.1)+
   line(btn('move-back','下移一层'),btn('move-front','上移一层')),false,'layers');
  html+=btn('export-label','保存透明 PNG','download','','wide');
 }else{
  const f=C.byLabel[d.id],editable=f?.type;
  if(editable==='first-person')html+=povPanel(d);
  html+=A.maskPanel(d);
  let prop='';
  if(editable==='game-ui'){
   html+=btn('edit-gui',d.gui.slots.length?'编辑槽位与界面':'编辑文字与界面','screen','','wide primary');
   if(d.gui.slots.length)prop+=note('双击画布里的界面，可以点选格子放入物品。')+
    (d.id==='gui-hotbar'?slide('选中槽位','o.gui.progress',1,9):textField('界面标题','o.gui.title',48)+toggle('显示下方背包','o.gui.bag')+(d.id==='gui-craft'?toggle('显示配方书按钮','o.gui.recipeButton'):''));
   else if(C.gameUI.specs[d.id].kind==='button'){
    prop+=textField('按钮文字','o.gui.rows.0.text',48)+color('文字颜色','o.gui.rows.0.ink')+
     textField('强调文字','o.gui.rows.0.em',48)+color('强调颜色','o.gui.rows.0.accent')+
     select('按钮状态','o.gui.rows.0.state',C.gameUI.buttons)+slide('按钮宽度','o.gui.barWidth',64,340);
   }else prop+=textField('界面标题','o.gui.title',48);
   prop+=slide('字号 (%)','o.gui.size',50,180)+toggle('文字阴影','o.gui.shadow');
  }
  if(d.id==='file'&&d.pixelArt)prop+=btn('pixel-edit','编辑像素画','pixel','','wide');
  if(d.text!==undefined)prop+=textField('显示文字','o.text',48);
  if(editable==='name')prop+=select('名牌字体','o.nameFont',C.nameFonts,'pixel');
  if(editable==='name'||editable==='title')prop+=btn('publish-letter','投稿文字样式','export','','wide');
  if(d.prefix!=null)prop+=textField('头衔','o.prefix',12)+color('头衔底色','o.badgeColor');
  if(d.sender!=null)prop+=textField('发送者','o.sender',24);
  else if(d.suffix!=null)prop+=textField('分数','o.suffix',12);
  if(['title','name','arrow','mark','callout'].includes(editable))prop+=color('颜色','o.color');
  if(editable==='title'){
   prop+=select('标题穿插','o.titleOverlap',C.titleOverlaps,'none')+
    note('选中的部位会盖住标题，身体留在字后。换动作时自动跟随。');
   prop+=btn('open-looks','浏览立体字与光效','type','','wide')+select('标题字形','o.style',C.titleStyles,'classic');
   if(Object.hasOwn(C.depthRecipes,d.style))prop+=select('字体','o.titleFont',C.depthFonts,'auto')+
    color('侧面颜色','o.sideColor',d.edge)+slide('立体收缩 (%)','o.vanish',0,45)+slide('斜体倾角 (%)','o.lean',-40,40)+
    slide('色散','o.fringe',0,10,.1)+slide('投影强度 (%)','o.drop',0,100);
   if(d.style&&d.style!=='classic')prop+=color('渐变底色','o.bottom',d.color)+slide('立体厚度','o.depth',0,24);
  }
  if(d.bracket)prop+=color('方括号','o.bracket');
  if(d.id==='resource-icon')prop+=toggle('立体模型','o.solid');
  if(d.solid&&C.isStageBlock(d))prop+=select('方块形状','o.blockCut',C.blockCuts,'full');
  if(d.id==='atlas-model'||d.id==='resource-icon'&&d.solid){
   prop+=slide('模型朝向 (°)','o.modelYaw',0,360)+slide('模型俯仰 (°)','o.modelPitch',-90,90)+slide('模型侧倾 (°)','o.modelRoll',-180,180);
  }
  if(d.id==='floating-crystal'){
   prop+=slide('旋转进度 (°)','o.crystalPhase',0,360)+slide('朝向 (°)','o.crystalYaw',0,360)+
    slide('俯仰 (°)','o.crystalPitch',-90,90)+slide('水晶亮度 (%)','o.exposure',20,200);
  }
  if(editable==='particle')html+=A.particlePanel(d);
  if(editable==='mob'){
   html+=btn('pose-studio','3D 动作编排','bone','','wide rig-open');
   if(d.id==='mob-warden')html+=btn('attached-particle','添加音波攻击','sun','sonic_boom','wide');
   if(!C.mobAvailable(d.id))html+=note('此生物需要 Vanilla 26.2 或更新版本。');
   const appearance=C.mobLooks(d.id);
   if(Object.keys(appearance).length>1)prop+=select('外观','o.mobLook',appearance);
   if(d.id==='mob-happy-ghast'){
    prop+=select('挽具颜色','o.harness',{none:'无挽具',...C.harnessColors});
    if(d.harness!=='none'){
     prop+=slide('乘员人数','o.riders',0,4);
     if(d.riders)prop+=select('乘员皮肤','o.riderSkin',skinList())+select('乘员盔甲','o.riderArmor',{none:'不穿',...C.armors})+
      slide('乘员大小 (%)','o.riderScale',35,100)+note('有乘员时自动放下护目镜。换方向或移动时，乘员会跟着乐魂一起走。');
     else prop+=select('护目镜','o.goggles',{raised:'抬起',lowered:'放下'});
    }
   }
   if(Object.hasOwn(C.eyeLayers,d.id))prop+=slide('眼睛发光 (%)','o.eyeLight',0,180);
   prop+=select('生物状态','o.mobState',C.mobStates(d.id));
   if(d.mobState!=='idle')prop+=slide(d.mobState==='flash'?'闪白强度 (%)':'受伤泛红 (%)','o.mobTint',0,100);
   const moves=C.mobMoves(d.id);
   prop+=select('动作','o.mobPose',moves);
   if(['mob-blaze','mob-wither','mob-breeze','mob-ender-dragon'].includes(d.id)||C.phaseControls(d.mobPose))prop+=slide('动作进度 (%)','o.phase',0,100);
   prop+=slide('身体朝向 (°)','o.mobYaw',0,360)+slide('镜头俯仰 (°)','o.mobPitch',-75,75);
   const pinned=A.pinned(d.uid),view=s.background.view;
   const dials=opts=>Object.entries(opts).map(([k,[title,lo,hi]])=>slide(title,'o.'+k,lo,hi)).join('');
   prop+=dials(C.creatureDials);
   if(C.mobHasHead(d.id,d.mobPose)){
    if(pinned&&view)prop+=select('看向','o.gazeTarget',C.gazeChoices({...view,actors:s.actors},d));
    if(!pinned||!d.gazeTarget)prop+=slide('转头 (°)','o.headTurn',-95,95)+slide('抬头与低头 (°)','o.headNod',-65,65);
   }
   html+=details('生物动作与外观',prop,true,'bone');prop='';
   if(d.id==='mob-ender-dragon')html+=details('双翼、颈部和尾巴',dials(C.dragonDials),false,'move');
   html+=details('生物受光与投影',slide('亮度 (%)','o.exposure',20,200)+slide('受光 (%)','o.mobLight',0,160)+slide('自发光 (%)','o.mobGlow',0,200)+
    (pinned?toggle('参与投影','o.mobCast'):'')+slide('景深虚化','o.depthBlur',0,16,.25)+slide('柔边阴影 (%)','o.softShadow',0,100),false,'sun');
  }
  if(editable==='name')prop+=slide('底色不透明度 (%)','o.bg',0,100)+toggle('文字加粗','o.pixelBold')+toggle('发光字','o.shine')+toggle('文字阴影','o.shadow')+(!d.bg?toggle('黑色描边','o.textBorder'):'')+slide('倾斜','o.slant',-.5,.5,.01);
  if(['title','mark','arrow'].includes(editable)){
   if(editable!=='mark')prop+=color('边线颜色','o.edge');
   prop+=slide('边线宽度','o.border',0,45);
  }
  if(editable==='arrow')prop+=toggle('用投影代替描边','o.shadow')+btn('source-position','居中放置','focus','','wide');
  if(['heart','bar','callout'].includes(editable))prop+=select('爱心样式','o.icon',C.heartStyles);
  if(editable==='bar')prop+=slide('每行颗数','o.cols',1,20)+slide('行数','o.rows',1,12)+toggle('宽间距','o.wide')+(d.rows>1?range('行距','o.lineStep',12,36,d.lineStep??(d.wide?21:20)):'')+toggle('白色心框','o.brightBorder');
  if(['heart','bar','callout'].includes(editable))prop+=slide('当前血量','o.fill',0,(d.cols||1)*(d.rows||1),.5);
  if(editable==='inventory')prop+=select('物品组合','o.inventory',C.inventoryTypes)+slide('堆叠数量','o.amount',1,64)+(d.id==='held-bar'?slide('选中槽位','o.slot',1,9):slide('背包行数','o.rows',1,12)+slide('背包列数','o.cols',1,20));
  if(editable==='meter')prop+=slide('数值','o.amount',0,10,.5);
  if(editable==='exp')prop+=slide('进度 (%)','o.amount',0,100);
  if(prop)html+=details(editable==='mob'?'生物动作与外观':'元素内容',prop,true,'sticker');
  html+=details('摆放',(['particle','first-person'].includes(editable)?'':select(d.id==='aim-ring'?'瞄准人物':'跟随头顶','o.bind',{'':'自由摆放',...Object.fromEntries(s.actors.map(v=>[v.id,v.name]))}))+slide('大小','o.width',10,2100)+slide('旋转 (°)','o.angle',-180,180,.1)+slide('不透明度 (%)','o.opacity',0,100)+toggle('水平翻转','o.flip')+
   (!d.bind&&!A.layerOrder.applies(d)&&!A.pinned(d.uid)?toggle('放在人物身后','o.behind')+(d.behind?toggle('放在人群身后','o.behindCrowd'):''):'')+(A.pinned(d.uid)?note('前后顺序由 3D 站位决定。按 G 移动对象。'):line(btn('move-back','下移一层'),btn('move-front','上移一层'))),editable!=='mob','layers');
  html+=details('精确位置',slide('水平位置','o.x',-1500,1920)+slide('垂直位置','o.y',-1050,1440),false,'move');
  html+=btn('export-label','保存透明 PNG','download','','wide');
 }
 return html;
};

A.lookPanel=()=>{
 const s=A.s,layer=s.fx.find(v=>v.uid===A.fx);
 const actorList=(none,except)=>Object.fromEntries([['',none],...s.actors.filter(a=>a.id!==except).map(a=>[a.id,a.name])]);
 const fxFollow=!layer||!s.actors.length?'':select('跟随人物','f.bind',actorList('自由放置'))+
  (layer.bind?select('跟随部位','f.anchor',C.fxPoints,'center')+
   select('第二个跟随点','f.pair',actorList('只跟随一个部位'))+
   (layer.pair?select('另一部位','f.pairAnchor',C.fxPoints,layer.anchor)+toggle('沿两点连线旋转','f.align')+note('效果跟随两个部位的中点，可在画布拖动微调。'):''):'');
 const palette=[['#294267','#e6caac'],['#697987','#ffedce'],['#8f334e','#ffca62'],['#15316f','#8decff'],['#431722','#fa6934'],['#2c2566','#c596fb']];
 let html=A.lookButton(s.look)+details('一键打光',groupTiles(C.lightPresets.map((v,i)=>`<button class="tile" data-action="lighting" data-val="${v.id}" aria-pressed="${s.light.id===v.id}"><span style="display:block;border-radius:4px;aspect-ratio:2.7;width:100%;background:radial-gradient(circle at 70% 20%,${palette[i][1]},${palette[i][0]})"></span>${v.name}</button>`),true),true,'sun');
 const l=s.light;
 if(C.canGradeReference(s))html=details('参考图光色',slide('校准强度 (%)','l.referenceGrade',0,100)+note('只调整模板的色调、分区明暗和对比度。设为 0 关闭。'),true,'sun')+html;
 html+=details('主光位置',note('拖动画布上的太阳移动光源。前后距离决定迎光或逆光。')+
  bar('source-mode',[['sun','平行光'],['point','定点光']],l.source)+
  (l.source==='point'?
   slide('左右位置','l.lightX',-800,2080)+slide('上下位置','l.lightY',-700,1240)+slide('前后距离','l.lightZ',-1250,1250)+slide('距离衰减 (%)','l.falloff',0,100):
   slide('水平方向 (°)','l.angle',-180,180)+slide('光源高度 (°)','l.elevation',-35,90))+
  color('光源颜色','l.tint')+slide('主光强度','l.key',0,230)+slide('环境光','l.ambient',10,150)+
  line(btn('light-flip','前光 / 逆光','sun'),btn('light-home','重置位置','undo')),true,'sun');
 html+=details('落地阴影',select('投影类型','l.shadowMode',{cast:'随灯光投影',round:'游戏椭圆影',contact:'只留接触影',none:'关闭阴影'})+
  color('阴影颜色','l.shadowColor','#100e21')+slide('投影深度 (%)','l.shadow',0,100)+slide('接触影 (%)','l.contact',0,100)+
  slide('投影长度 (%)','l.shadowLength',20,220)+slide('地面纵深','l.shadowDepth',5,90)+slide('柔化','l.shadowSoft',0,38),false,'layers');
 html+=details('明暗与色调',color('环境颜色','l.fill','#afcfff')+slide('环境染色 (%)','l.cool',0,100)+slide('近侧补光 (%)','l.bounce',0,120)+
  slide('自身投影 (%)','l.self',0,100)+slide('关节暗部 (%)','l.occlusion',0,100)+slide('表面反光 (%)','l.specular',0,150)+slide('盔甲天空反光 (%)','l.skyReflection',0,150)+
  slide('泛光','l.bloom',0,90)+slide('暗角','l.vignette',0,92)+slide('背景上方压暗','l.upperFade',0,100)+slide('下方压暗','l.lowerFade',0,100)+slide('饱和度 (%)','l.saturation',0,170)+slide('对比度 (%)','l.contrast',45,155),false,'tune');
 html+=details('叠加效果 · '+s.fx.length,
   '<div class="fx-layers">'+s.fx.map(v=>`<div class="row"><button class="cut" data-action="select-fx" data-val="${v.uid}" aria-pressed="${A.fxActive&&A.fx===v.uid}" title="选中后按 Delete 删除">${C.fxById[v.id].name}</button><div class="fill"></div>${act('toggle-fx',v.visible?'eye':'hide','显示或隐藏',v.uid)}${act('remove-fx','trash','移除效果',v.uid)}</div>`).join('')+'</div>'+
   (layer?line(...[['flip','左右镜像'],['flipY','上下镜像']].map(([key,name])=>`<button type="button" data-action="mirror-fx" data-val="${key}" aria-pressed="${!!layer[key]}" title="${name}${key==='flip'?' (M)':''}">${icon('mirror')}${name}</button>`))+
   (s.duel?.enabled?select('分屏显示','f.lane',{'':'整幅',...laneOptions(s.duel)},''):'')+
   A.layerOrder.panel(layer,'f')+color('效果颜色','f.color')+slide('强度','f.opacity',0,100)+(C.fxById[layer.id].tiles?
     select('粒子分布','f.distribution',{cloud:'散布',ring:'环形',trail:'轨迹'})+slide('粒子数量','f.amount',1,850)+
     slide('单颗大小 (%)','f.particleSize',10,400)+slide('随机种子','f.seed',0,999):
     layer.id==='dust-25'?slide('粒子数量','f.amount',0,420):'')+slide('范围','f.width',40,2800)+
    fxFollow+slide(layer.bind?'水平偏移':'水平位置','f.x',layer.bind?-1500:-500,1750)+slide(layer.bind?'垂直偏移':'垂直位置','f.y',layer.bind?-1200:-400,1250)+slide('旋转 (°)','f.angle',-180,180)+(A.layerOrder.applies(layer)?'':toggle('放在人物身后','f.behind')):note('挑一种效果叠加。可以单独调整强度、位置和颜色。'))+
   bar('fx-set',[['glow','辉光'],['mc','原版粒子'],['dust','天气'],['air','氛围'],['motion','动感'],['studio','封面']],A.effectType)+
   groupTiles(C.fx.filter(f=>f.family===A.effectType).map(f=>card('fx',f.id,thumb('fx',f.id,155,93),f.name,layer?.id===f.id)),true),true,'layers');
 return html;
};
// Store disclosure choices on this editor session only. Undo, a different
// object and a changed tool must never re-open every panel at once.
const panelState=new WeakMap();
// Text fields own their native history. Sliders, selectors and numeric
// controls edit the surrounding draft, even while they have keyboard focus.
A.historyCommand=e=>{
 if(e.defaultPrevented||e.isComposing||e.altKey||!(e.ctrlKey||e.metaKey))return;
 const key=e.key.toLowerCase();
 if(!['z','y'].includes(key)||e.target.closest('textarea,[contenteditable],input:not([type=range],[type=number],[type=checkbox],[type=color])'))return;
 return key==='z'&&!e.shiftKey?'undo':'redo';
};
// Rebuilding a slider on change must not turn the next arrow key into a
// canvas nudge. Match the same input type, not its paired numeric field.
A.keepFocus=(...roots)=>{
 const el=document.activeElement,root=roots.find(r=>r?.contains(el));
 if(!root||!el.matches('input,select,button,textarea'))return;
 const attr=['id','data-field','data-wear','data-list','data-look-tab','data-camera','data-setting','data-team-setting','data-coord','data-gkey','data-gslot','data-action'].find(k=>el.hasAttribute(k));
 if(!attr)return;
 const match=k=>'['+k+'="'+CSS.escape(el.getAttribute(k))+'"]';
 let selector=el.localName+match(attr);
 if(el.hasAttribute('type'))selector+=match('type');
 if(attr==='data-action'&&el.hasAttribute('data-val'))selector+=match('data-val');
 const index=[...root.querySelectorAll(selector)].indexOf(el);
 return ()=>{
  if(el.isConnected||document.activeElement!==document.body)return;
  root.querySelectorAll(selector)[index]?.focus({preventScroll:true});
 };
};
// Remember transient view state across a synchronous inspector rebuild.
// Do not serialize DOM state or apply old disclosures to newly chosen objects.
A.keepDesk=(...roots)=>{
 const scrolls=[],groups=[];
 const focus=A.keepFocus(...roots);
 for(const root of roots.filter(Boolean)){
  const identify=n=>n.id||n.dataset.section||n.dataset.teamPanel||n.dataset.id||n.className;
  const read=(selector,fn)=>{
   const list=[...root.querySelectorAll(selector)];
   for(const [i,n] of list.entries())fn(n,()=>{
    const entries=root.querySelectorAll(selector),id=identify(n);
    return identify(entries[i]||{dataset:{}})===id?entries[i]:id?[...entries].find(a=>identify(a)===id):null;
   });
  };
  const remember=(el,find)=>{const {scrollTop,scrollLeft}=el;scrolls.push(()=>find()?.scrollTo({left:scrollLeft,top:scrollTop,behavior:'instant'}))};
  remember(root,()=>root);
  read('.scroll,.fx-layers,.shelf-grid,.rig-parts',remember);
  read('details',(n,get)=>{const opened=n.open;groups.push(()=>{const el=get();if(el&&el.open!==opened)el.open=opened})});
 }
 return ()=>{
  for(const set of groups)set();
  focus?.();
  for(const set of scrolls)set();
 };
};
A.rebindPanels=(prev,next)=>{
 const bind=(a,b)=>{if(a&&b&&panelState.has(a))panelState.set(b,panelState.get(a))};
 bind(prev,next);
 for(const k of ['background','light','army'])bind(prev[k],next[k]);
 for(const [list,id] of [['actors','id'],['labels','uid']]){
  const old=new Map(prev[list].map(v=>[v[id],v]));
  for(const obj of next[list])bind(old.get(obj[id]),obj);
 }
};
let lastPanel=null;
const groupName=d=>d.dataset.id?.replace(/^(右手|左手|叠加效果) · .+$/,'$1');
A.inspector=(keep=false)=>{
 const panel=$('properties'),scroll=panel.scrollTop;
 const layersScroll=panel.querySelector('.fx-layers')?.scrollTop||0;
 const before=panel.querySelector(':scope > details[open]');
 if(lastPanel)lastPanel.map.set(lastPanel.key, before?groupName(before):'');
 const lighting=A.right==='look',group=A.many(),{obj,kind}=A.selected();
 const item=lighting?A.s.light:group?A.s:obj;
 if(!panelState.has(item))panelState.set(item,new Map());
 const map=panelState.get(item);
 const key=lighting?'light':group?'group':kind==='actor'&&A.step==='actors'?['gear','pose','trim'].includes(A.tab)?A.tab:kind:kind;
 const same=lastPanel?.map===map&&lastPanel?.key===key;
 const focus=keep&&same?A.keepFocus(panel):null;
 let active=map.get(key);
 if(lighting&&A.fxActive&&A.fx&&(!same||A.fx!==lastPanel.fx))active='叠加效果';
 if(key==='gear'&&same&&lastPanel.hand!==A.hand)active=undefined;
 if(A.maskTool&&kind==='actor')active='站脚与遮挡';
 lastPanel={map,key,fx:A.fx,hand:A.hand};
 $('right-switch').querySelectorAll('button').forEach(btn=>btn.setAttribute('aria-pressed',String(A.right===btn.dataset.action)));
 panel.innerHTML=lighting?A.lookPanel():group?A.groupPanel():A.objectPanel();
 A.canvasStand.readout();
 A.guardFields(panel);
 const groups=Array.from(panel.querySelectorAll(':scope > details'));
 const shown=active==null?groups.find(g=>g.open):groups.find(g=>groupName(g)===active);
 for(const d of groups){
  d.open=d===shown;
  d.name='active-property';
 }
 focus?.();
 panel.scrollTop=keep&&same?scroll:0;
 if(lighting){
  const layers=panel.querySelector('.fx-layers'),selected=layers?.querySelector('[aria-pressed=true]');
  if(layers&&keep&&same)layers.scrollTop=layersScroll;
  if(selected&&selected.offsetHeight){
   const y=selected.offsetTop;
   if(y<layers.scrollTop||y+selected.offsetHeight>layers.scrollTop+layers.clientHeight)layers.scrollTop=y-layers.clientHeight*.36;
  }
 }
 A.previews(panel);
};
A.track=()=>{
 const s=A.s,row=$('track'),scroll=row.scrollLeft;
 const locked=A.lockedIds();
 const selected=new Set(A.chosen());
 const chip=(id,type,name,canToggle,visible)=>`<div class="chip ${id===A.selection||selected.has(id)?'chosen':''} ${visible===false?'off':''}"><button data-action="select" aria-pressed="${id===A.selection||selected.has(id)}" data-val="${id}" title="${esc(name)} · Shift 多选">${thumb(type,id,76,66)}<span class="cut">${esc(name)}</span></button>${A.pinned(id)?'<span class="pin-badge" title="3D 站位锁定">'+icon('lock')+'</span>':''}${locked.has(id)?act('canvas-lock','lock','解除画布锁定',id):''}${canToggle?act('toggle',visible?'eye':'hide','显示或隐藏',id):''}</div>`;
 const items=[chip('bg','bg','背景')];
 $('add-army').hidden=s.army.show;
 if(s.army.show||A.selection==='army')items.push(chip('army','army','人群',true,s.army.show));
 const layers=A.layerOrder.ordered(),spatial=!!s.background.view?.stage?.length;
 const first=items.length;
 for(const a of layers)items.push(a.uid?chip(a.uid,'current-label',C.elementName(a)||'图片',true,a.visible):chip(a.id,'actor',a.name,true,a.visible));
 row.innerHTML=items.join('');$('layer-count').textContent=A.many()?'已选 '+selected.size:items.length+' 项'+(spatial?' · 左后右前':'');row.scrollLeft=scroll;
 if(spatial)layers.forEach((obj,i)=>{
  const el=row.children[i+first],button=el.querySelector('[data-action=select]'),id=C.subjectId(obj);
  if(A.pinned(id)){button.title+=' · 3D 站位，按 G 移动';return}
  if(!A.layerOrder.applies(obj)||locked.has(id))return;
  button.draggable=true;button.title+=' · 拖到 3D 对象左侧放到它后面，右侧放到它前面';
  const badge=A.layerOrder.badge(obj);
  if(badge){const tag=document.createElement('small');tag.textContent=badge;el.classList.add('has-order');el.insertBefore(tag,button.nextSibling)}
 });
 const picked=row.querySelector('[data-action="select"][data-val="'+CSS.escape(A.selection)+'"]')?.parentElement;
 if(picked&&picked.offsetWidth){const a=picked.getBoundingClientRect(),b=row.getBoundingClientRect();
  if(a.right>b.right)row.scrollLeft+=a.right-b.right;else if(a.left<b.left)row.scrollLeft+=a.left-b.left;
 }
 A.previews(row);
};
function scalePic(g,src,fill=false,smooth=true){
 if(!src)return;
 const {width:w,height:h}=g.canvas;
 const k=fill?Math.max(w/src.width,h/src.height):.88*Math.min(w/src.width,h/src.height);
 g.imageSmoothingEnabled=smooth;g.drawImage(src,(w-k*src.width)/2,(h-k*src.height)/2,k*src.width,k*src.height);
}
A.preview=async canvas=>{
 const type=canvas.dataset.preview,key=canvas.dataset.key;
 const scene=canvas.closest('[data-stage-appearance]')?A.space:null;
 const s=scene?.draft||A.s,a=scene?A.currentPlayer():A.actor(),g=canvas.getContext('2d'),light=C.defaultLight;
 if(!g||!canvas.isConnected)return;
 const w=canvas.width,h=canvas.height;
 g.clearRect(0,0,w,h);
 if(type==='hand-model'&&a?.hands[key]?.cuboids){
  const d=C.labelLayer('atlas-model',{file:a[key],cuboids:a.hands[key].cuboids});
  scalePic(g,C.atlasImage(d,w));return;
 }
 if(type==='scene'){
  const tag=C.pack.key+'-'+key,existing=A.sceneThumbs.get(tag);
  if(existing){scalePic(g,existing,true);return}
  A.queueScene(canvas,key,tag);return;
 }
 if(type==='bg'){scalePic(g,A.background,true);return}
 if(type==='label'||type==='current-label'){
  const d=type==='label'?C.labelLayer(key):s.labels.find(l=>l.uid===key);
  if(d)scalePic(g,C.labelPNG(d,w*2),false,true);
  return;
 }
 if(type==='fx'){
  const d=C.fxLayer(key),pic=C.effectImage(d,200);
  g.fillStyle='#13161f';g.fillRect(0,0,w,h);scalePic(g,pic,false);return;
 }
 if(type==='build-block')return C.buildThumb(g,key);
 if(type==='platform-block'){
  scalePic(g,C.platformImage({...C.platformDefaults,block:key},w),false);return;
 }
 if(type==='head-icon'){
  const image=await C.headIcon(key,A.currentPlayer()?.headItem);
  if(image)scalePic(g,image,false,false);
  else if(canvas.isConnected)canvas.closest('[data-head-key]')?.setAttribute('disabled','');
  return;
 }
 if(type==='item'){
  if(key==='amethyst'){scalePic(g,C.amethystIcon(),false,false);return}
  if(!key||key==='none')return;
  if(C.isLocalModel(key)){
   try{
    const pic=await C.modelPreview(key);scalePic(g,pic,false,false);
    const button=canvas.closest('[data-action="choose-model"]');
    if(button){
     const type=C.modelData(key)?.sprite?'像素加厚':'立体模型';
     button.dataset.geometry=type;
     button.title=C.modelName(key)+' · '+type+'\n'+key.slice(6);
     button.querySelector('small').textContent=type;
    }
   }
   catch{const button=canvas.closest('[data-action="choose-model"]');
    if(button){button.disabled=true;button.title='缺少贴图或当前格式暂不支持';button.querySelector('small').textContent='不可用'}
    g.fillStyle='#ffbe83';g.font='12px sans-serif';g.textAlign='center';g.fillText('未载入',w/2,h/2+4)}
   return;
  }
  if(key==='item/shield'){
   const t=C.shieldTexture(a);if(t){g.imageSmoothingEnabled=false;const ratio=t.width/64;g.drawImage(t.image,ratio,ratio,12*ratio,22*ratio,w*.24,h*.025,w*.52,h*.95)}return;
  }
  const img=C.handBlock(key)?.[0]||await C.loadTexture(key)||C.propTexture(key);scalePic(g,img.image,false,false);return;
 }
 if(type==='shape'){
  if(key==='clash'||key==='terrace'){
   const v=C.newCrowd();C.setFormation(v,key);
   if(key==='terrace'){
    Object.assign(v,{skins:['steve'],variation:0,rows:5,size:183,bank:225});
    g.fillStyle='#192635';g.fillRect(0,0,w,h);
    g.drawImage(C.crowd(v,C.defaultLight,.4,'',[],true),0,58,512,228,0,0,w,h);return;
   }
   Object.assign(v,{skins:['steve'],rows:16,columns:8,size:280,top:588,gap:46,bank:65,bottom:705});
   const army=C.crowd(v,C.defaultLight,.5,'',[],true);
   g.fillStyle='#202030';g.fillRect(0,0,w,h);
   g.drawImage(army,0,165,640,195,0,0,w,h);return;
  }
  if(key==='audience'){
   const sample=C.newCrowd();C.setFormation(sample,key);
   Object.assign(sample,{skins:['steve'],variation:0,pitch:15,rows:4,columns:13,top:544});
   const crowd=C.crowd(sample,C.defaultLight,.3,'',[],true);
   const sky=g.createLinearGradient(0,0,0,h);
   sky.addColorStop(0,'#263754');sky.addColorStop(1,'#778eac');g.fillStyle=sky;g.fillRect(0,0,w,h);
   g.fillStyle='#c4e1ff';g.fillRect(w/2-13,12,26,21);g.fillRect(w/2-9,33,18,25);
   g.drawImage(crowd,0,96,384,120,0,0,w,h);return;
  }
  const rand=C.random(3);
  g.fillStyle='#172236';g.fillRect(0,0,w,h);
  for(let z=0;z<6;z++)for(let i=-6;i<=6;i++){
   const scale=.49+z*.085;
   const delta=key==='blocks'?(i>0?10:-10):key==='crowd'?(rand()-.5)*18:0;
   const x=w/2+(i*13.9+delta)*scale,y=15+z*15+(key==='arc'?(1-(i/6)**2)*16:key==='crowd'?rand()*13:key==='blocks'&&z>2?12:0);
   g.fillStyle=z>2?'#88baff':'#66d8bf';g.fillRect(x-5*scale,y,10*scale,10*scale);
  }return;
 }
 if(type==='actor'){
  const o=s.actors.find(v=>v.id===key);
  if(o)C.actorThumb(g,o,h,light);return;
 }
 let person=structuredClone(a||C.blankActor());
 if(type==='army'||type==='pose-army'){
  person=C.guardActor(s.army);
 }
 if(type==='trim'){
  const slot=scene?(scene.trimPart||'all'):A.trimPart;
  if(slot==='helmet'||slot==='all')delete person.headItem;
  C.setTrim(person,slot,'trim',key);
  person.right=person.left='none';person.glint=false;person.pose='calm';person.angles={};person.pitch=5;person.yaw=38;person.roll=0;
  person.rotation=0;person.lensShift=0;person.perspective=0;
  for(const p of Object.values(person.trims))p.glint='off';
  if(slot!=='all'){
   // Frame the selected piece instead of shrinking it to a handful of pixels.
   person.unit=true;person.yaw=23;
   const shot=C.actorRender(person,304,{...light,skipProjection:true});
   const [height,extent]={helmet:[28.4,14],chest:[18.5,19.5],legs:[9,14],boots:[3.5,12]}[slot];
   const scale=w/(shot.sc*extent),[x,y]=shot.anchors.feet;
   g.drawImage(shot.img,w/2-x*scale,h/2-(y-height*shot.sc)*scale,shot.w*scale,shot.h*scale);
   return;
  }
 }
 if(type==='pose'||type==='pose-army')C.changePose(person,key,true);
 if(type==='suit'||type==='pick-skin'||type==='skinface'){
  if(type==='suit')person.armor=C.armorSet(key);
  else{
   // Skin cards show the skin itself. Never inherit a template costume,
   // brim, attached wings, projection or the currently selected pose.
   person=C.blankActor('preview','皮肤',key);
  }
  C.changePose(person,'ready',true);person.right=person.left='none';person.pitch=3;person.roll=0;
 }
 if(type==='skinface'||type==='recent-face'){
  const src=type==='skinface'?C.skinTexture(key,false).image:await C.loadImage(C.recentSkins[key].uri);
  const scale=src.width/64;
  g.imageSmoothingEnabled=false;
  for(const u of [8,40])g.drawImage(src,u*scale,8*scale,8*scale,8*scale,0,0,w,h);
  return;
 }
 person.unit=type!=='pose';C.actorThumb(g,person,h,light);
};
const pending=new Set();
const watcher=new IntersectionObserver(entries=>{
 for(const entry of entries)if(entry.isIntersecting){
  pending.delete(entry.target);watcher.unobserve(entry.target);if(!entry.target.isConnected)continue;A.preview(entry.target).catch(e=>console.warn(e.message));
 }
},{rootMargin:'80px'});
A.previews=root=>{
 for(const canvas of pending)if(!canvas.isConnected){watcher.unobserve(canvas);pending.delete(canvas)}
 for(const canvas of root.querySelectorAll('[data-preview]')){pending.add(canvas);watcher.observe(canvas)}
};
})();
