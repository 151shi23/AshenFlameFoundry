/* A tracing sheet lives above the preview, below all handles. The render
   and workshop paths never draw or publish local comparison images. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,icon}=A;
const modes={normal:'正常',difference:'差值',multiply:'正片叠底',screen:'滤色',overlay:'叠加',
 'soft-light':'柔光','hard-light':'强光',darken:'变暗',lighten:'变亮',exclusion:'排除',luminosity:'明度',color:'颜色'};
const fits={contain:'完整显示',cover:'铺满画幅',fill:'拉伸对齐'};
const bounds={opacity:[0,100],cut:[0,100],scale:[5,600],angle:[-180,180],x:[-300,300],y:[-300,300]};
const initial={fit:'contain',x:0,y:0,scale:100,angle:0,flip:false};
const make=source=>({...source,...initial,visible:true,opacity:50,mode:'normal',split:false,cut:50});
const keys=new Set([...Object.keys(make({})),'file','proof']);
const catalogUrl=id=>typeof id==='string'&&id.length<=48&&(Object.hasOwn(C.templateById,id)?C.templateById[id].photo:C.ideaSource?.(id));
C.validTraceLayer=t=>!!t&&typeof t==='object'&&!Array.isArray(t)&&
 Object.keys(t).every(k=>keys.has(k))&&
 (typeof t.file==='string'&&/^file-[a-zA-Z0-9_-]{1,60}$/.test(t.file)&&t.proof===undefined||
  !!catalogUrl(t.proof)&&t.file===undefined)&&
 ['visible','flip','split'].every(k=>typeof t[k]==='boolean')&&
 typeof t.fit==='string'&&Object.hasOwn(fits,t.fit)&&typeof t.mode==='string'&&Object.hasOwn(modes,t.mode)&&
 Object.entries(bounds).every(([k,[a,b]])=>Number.isFinite(t[k])&&t[k]>=a&&t[k]<=b);
const panel=Object.assign(document.createElement('section'),{id:'trace-panel',hidden:true});
panel.setAttribute('aria-label','对照图设置');
const overlay=Object.assign(document.createElement('div'),{id:'trace-image',hidden:true});
const image=new Image();image.draggable=false;image.alt='仅供对照';image.referrerPolicy='no-referrer';overlay.append(image);
const align=Object.assign(document.createElement('div'),{id:'trace-target',hidden:true});
const seam=Object.assign(document.createElement('div'),{id:'trace-seam',hidden:true,tabIndex:0});
seam.setAttribute('role','slider');seam.setAttribute('aria-label','左右对照分隔线');seam.setAttribute('aria-valuemin',0);seam.setAttribute('aria-valuemax',100);
seam.innerHTML=icon('split');
document.body.append(panel);
let space=null,blocked=false,aligning=false,drag=null,panelDrag=null,peek=null,location=null,source='',ticket=0,
 proof='',proofUrl='',attempt='',reading=false,signature='',change=null,wheelTimer;
const doc=()=>space?.draft||A.s;
const sheet=()=>doc()?.trace;
const button=()=>$(space?'space-trace-tool':'trace-tool');
const drawing=()=>$(space?'worldview':'stage');
const round=(k,v)=>C.clamp(Math.round(v*100)/100,...bounds[k]);
const inUse=()=>!!(A.s&&!document.querySelector('dialog[open]')&&!space?.loading&&!space?.staging?.busy?.());
const attach=el=>{
 const root=el.parentElement;
 root.classList.add('trace-host');el.after(overlay,seam,align);
};
function releaseProof(){
 if(proofUrl.startsWith('blob:'))URL.revokeObjectURL(proofUrl);
 proofUrl=proof='';attempt='';
}
async function readProof(id,explicit){
 const url=catalogUrl(id);if(!url)return;
 const target=doc(),prior=sheet(),key=++ticket;
 const stale=()=>key!==ticket||doc()!==target||sheet()!==prior;
 attempt=id;reading=true;render();
 let temp='',timer;
 try{
  const blob=await A.localProof(id);
  if(stale())return;
  if(!blob&&!explicit)return;
  // A project never specifies a URL. Only an explicit click can load
  // a source from the trusted, bundled template catalog.
  const uri=blob?(temp=URL.createObjectURL(blob)):url;
  const pic=new Image();pic.referrerPolicy='no-referrer';pic.src=uri;
  await Promise.race([pic.decode(),new Promise((_,fail)=>{timer=setTimeout(()=>fail(Error()),9000)})]);
  if(stale())return;
  if(pic.naturalWidth<480||Math.abs(pic.naturalWidth/pic.naturalHeight-16/9)>.08)throw Error();
  releaseProof();proof=id;proofUrl=uri;temp='';
  if(explicit&&sheet()?.proof!==id)replace(make({proof:id}));
  else if(explicit&&!sheet()?.visible)modify({visible:true});
 }catch{
  if(!stale()&&explicit)A.warn('原封面暂时无法读取。可以导入本地图片对照。');
 }finally{
  if(temp)URL.revokeObjectURL(temp);clearTimeout(timer);
  if(key===ticket){reading=false;sync()}
 }
}
function begin(){
 if(change||!inUse())return;
 A.finishEdit?.();
 space?.nav?.release();space?.history?.flush();
 change={state:doc(),before:space?null:A.snapshot(),original:structuredClone(sheet())};
}
function finish(cancel=false){
 clearTimeout(wheelTimer);
 const edit=change;change=null;
 if(!edit||edit.state!==doc())return;
 if(cancel){
  if(edit.original)doc().trace=edit.original;else delete doc().trace;
  sync();return;
 }
 if(space)space.history.flush();
 else A.finishTrace(edit.before);
}
function modify(values,live=false){
 if(!sheet())return;
 begin();if(!change)return;
 Object.assign(sheet(),values);
 if(!sheet().visible)aligning=false;
 sync();if(!live)finish();
}
function replace(t){
 finish();begin();if(!change)return;
 aligning=false;drag=null;
 if(t)doc().trace=t;else delete doc().trace;
 sync();finish();
}
async function importFile(file){
 if(!inUse())return;
 const state=doc(),key=++ticket;
 reading=true;render();
 try{
  const id=await C.imageFile(file,'reference');
  if(key!==ticket||doc()!==state||!inUse()){C.discardImage(id);return}
  releaseProof();
  if(!space&&blocked)A.leavePreviewModes();
  replace(make({file:id}));open();
 }finally{if(key===ticket){reading=false;sync()}}
}
function place(){
 if(panel.hidden)return;
 const {width,height}=panel.getBoundingClientRect();
 const target=document.querySelector(space?'.space-stage':'#preview').getBoundingClientRect();
 const left=location?.x??(innerWidth-target.right>width+8?target.right+7:innerWidth-width-15);
 const top=location?.y??target.top+6;
 panel.style.left=C.clamp(left,6,Math.max(6,innerWidth-width-6))+'px';
 panel.style.top=C.clamp(top,6,Math.max(6,innerHeight-height-6))+'px';
}
function item(key,label,unit='',min=bounds[key][0],max=bounds[key][1]){
 return `<div class="trace-range"><label for="trace-${key}">${label}</label><input type="range" id="trace-${key}" min="${min}" max="${max}" data-trace-field="${key}" step="1" aria-label="对照图${label}"><span><input type="number" min="${bounds[key][0]}" max="${bounds[key][1]}" data-trace-field="${key}" step="any" aria-label="对照图${label}数值">${unit}</span></div>`;
}
const buttonRow=(cmd,title,glyph='')=>`<button type="button" data-trace="${cmd}" id="trace-${cmd}" title="${title}" aria-label="${title}">${glyph?icon(glyph):''}${title}</button>`;
function render(){
 if(panel.hidden||!doc())return;
 const t=sheet(),ref=C.referenceFor(doc()),has=!!t;
 const missing=t?.proof&&proof!==t.proof,src=missing?t.proof:ref?.id;
 const key=[has,src,!!missing,reading].join('|');
 if(key!==signature){
  signature=key;
  panel.innerHTML=`<header>${icon('layers')}<strong>对照图</strong><small>仅预览</small><button class="icon" data-trace="close" title="收起面板，保留对照图" aria-label="收起对照图设置">${icon('close')}</button></header>
   <div class="trace-body">
    <div class="trace-row">${buttonRow('pick',has?'更换图片':'导入图片','folder')}${buttonRow('library','参考库','library')}</div>
    ${src?buttonRow('proof',missing?'载入 '+src:'用模板原图 · '+src):''}
    ${reading?'<small role="status">正在读取对照图…</small>':''}
    ${has?`<div class="trace-row trace-kind">${buttonRow('toggle','显示','eye')}${buttonRow('overlay','叠图')}${buttonRow('split','左右对照')}</div>
     <div id="trace-effects">
      ${item('opacity','透明度','%')}
      <label class="trace-select">混合模式<select id="trace-mode" aria-label="对照图混合模式">${A.option(modes,t.mode)}</select></label>
     </div>
     <div id="trace-divider">${item('cut','分隔线','%')}</div>
     <small id="trace-help"></small>
     <div class="trace-row">${buttonRow('align','对齐图片','move')}${buttonRow('flip','镜像')}${buttonRow('reset','复位')}</div>
     <div id="trace-transform">
      <label class="trace-select">适配画幅<select id="trace-fit">${A.option(fits,t.fit)}</select></label>
      ${item('scale','缩放','%')}${item('angle','旋转','°')}
      <small>拖动图片移位，滚轮缩放，方向键微调。</small>
     </div>
     <div class="trace-bottom"><small><kbd>\\</kbd> 显隐</small><button type="button" id="trace-peek" title="按住此按钮或数字 1 左侧的键查看原图，松开还原">按住看原图 <kbd>&#96;</kbd></button>${buttonRow('delete','移除','trash')}</div>`:
     `<button class="trace-drop" data-trace="pick">${icon('plus')}将 PNG、JPG 或 WebP 拖到这里<br>也可以直接粘贴截图</button>
     <small>可以透过图片摆人物、调镜头。对照图会保存在工程里，不会出现在成品中。</small>`}
   </div>`;
  const load=$('trace-proof');if(load){load.disabled=reading;load.title='优先使用本地原图，缺图时联网读取'}
  place();
 }
 if(!t)return;
 $('trace-effects').hidden=t.split;$('trace-divider').hidden=!t.split;
 $('trace-transform').hidden=!aligning;
 for(const [id,v] of Object.entries({overlay:!t.split,split:t.split,flip:t.flip,align:aligning,toggle:t.visible})){
  $('trace-'+id).setAttribute('aria-pressed',String(v));
 }
 const toggle=$('trace-toggle');
 toggle.title=t.visible?'隐藏对照图':'显示对照图';
 toggle.lastChild.textContent=t.visible?'已显示':'已隐藏';
 $('trace-align').lastChild.textContent=aligning?'完成对齐':'对齐图片';
 $('trace-peek').setAttribute('aria-pressed',String(!!peek));
 $('trace-peek').disabled=!source;
 $('trace-mode').value=t.mode;$('trace-fit').value=t.fit;
 for(const el of panel.querySelectorAll('[data-trace-field]')){
  const n=t[el.dataset.traceField];
  if(el.value===''||+el.value!==n)el.value=n;
 }
 const info=$('trace-help');
 const help=t.split?'左侧看作品，右侧看原图，可直接拖动分隔线。':t.mode==='difference'?'透明度调到 100% 时，完全重合的颜色呈黑色。':'可以穿透对照图，直接编辑下方的对象。';
 if(info.textContent!==help)info.textContent=help;
 place();
}
function sync(hide){
 if(typeof hide==='boolean')blocked=hide;
 const t=sheet(),canShow=!!t&&(!blocked||space);
 if(!canShow)aligning=false;
 if(t?.proof&&proof!==t.proof&&!reading&&attempt!==t.proof)readProof(t.proof,false);
 const path=t?.file?C.images.get(t.file)?.src:t?.proof&&t.proof===proof?proofUrl:'';
 if(source!==path){
  if(path)image.src=path;else image.removeAttribute('src');source=path;
 }
 if(!canShow||!path||peek?.sheet!==t)peek=null;
 const visible=!!(path&&canShow&&(t.visible||peek)),split=t?.split&&!peek;
 overlay.hidden=!visible;align.hidden=!(visible&&aligning&&!peek);seam.hidden=!(visible&&split&&!aligning);
 const btn=button();
 btn?.setAttribute('aria-pressed',String(visible));
 btn?.setAttribute('aria-expanded',String(!panel.hidden));
 if(!space&&blocked){panel.hidden=true;btn?.setAttribute('aria-expanded','false')}
 if(t&&visible){
  const {x,width}=C.platformBounds(doc()),left=x/12.8,w=width/12.8;
  for(const el of [overlay,align]){el.style.left=left+'%';el.style.width=w+'%'}
  image.style.objectFit=t.fit;
  image.style.transform=`translate(${t.x}%,${t.y}%) rotate(${t.angle}deg) scale(${(t.flip?-1:1)*t.scale/100},${t.scale/100})`;
  overlay.style.opacity=split||peek?'1':String(t.opacity/100);
  overlay.style.mixBlendMode=split||peek?'normal':t.mode;
  overlay.style.clipPath=split?'inset(0 0 0 '+t.cut+'%)':'';
  seam.style.left=(left+t.cut*w/100)+'%';seam.setAttribute('aria-valuenow',t.cut);
 }
 render();
}
function open(){
 if(!inUse())return;
 if(!space&&blocked)A.leavePreviewModes();
 panel.hidden=false;signature='';sync();place();
}
function close(){
 finish();aligning=false;drag=null;panelDrag=peek=null;
 panel.hidden=true;sync();drawing()?.focus({preventScroll:true});
}
function click(action){
 const t=sheet();
 if(action==='close'){close();return}
 if(!inUse())return;
 if(action==='pick'){
  A.pick('image/png,image/jpeg,image/webp',([file])=>importFile(file));return;
 }
 if(action==='library'){
  finish();space?.nav.release();A.ideaActions.ideas(t?.proof||'',true);return;
 }
 if(action==='proof'){
  const id=t?.proof&&proof!==t.proof?t.proof:C.referenceFor(doc())?.id;
  if(id)readProof(id,true);
  return;
 }
 if(!t)return;
 if(action==='delete'){ticket++;reading=false;replace(null);releaseProof();return}
 if(action==='toggle'){if(t.proof&&proof!==t.proof){readProof(t.proof,true);return}modify({visible:!t.visible});return}
 if(action==='align'){
  aligning=!aligning;if(aligning&&!t.visible)modify({visible:true});
  sync();drawing()?.focus({preventScroll:true});return;
 }
 if(action==='split'||action==='overlay')modify({split:action==='split',visible:true});
 if(action==='flip')modify({flip:!t.flip,visible:true});
 if(action==='reset')modify({...initial,cut:50,visible:true});
}
panel.onclick=e=>{const b=e.target.closest('[data-trace]');if(b)click(b.dataset.trace)};
panel.oninput=e=>{
 const el=e.target,k=el.dataset.traceField;if(!k||el.value===''||!el.validity.valid)return;
 modify({[k]:round(k,+el.value),visible:true},true);
};
panel.onchange=e=>{
 const el=e.target,k=el.dataset.traceField;
 if(k){
  if(el.value!=='')modify({[k]:round(k,+el.value),visible:true});
  else{finish();render()}
 }
 if(el.id==='trace-mode')modify({mode:el.value,visible:true});
 if(el.id==='trace-fit')modify({fit:el.value,visible:true});
};
panel.onfocusout=()=>{if(!drag)finish()};
// Hold to inspect the original at full opacity without recording an edit.
function inspect(input){
 if(peek||drag||!sheet()||!source||!inUse()||!space&&blocked)return false;
 peek={input,sheet:sheet()};sync();return true;
}
function release(input){
 if(peek&&(input==null||peek.input===input)){peek=null;sync()}
}
panel.onpointerdown=e=>{
 const hold=e.target.closest('#trace-peek');
 if(hold&&e.isPrimary&&!e.button){
  if(inspect(e.pointerId)){e.preventDefault();hold.setPointerCapture(e.pointerId)}
  return;
 }
 if(e.button||!e.target.closest('header')||e.target.closest('button'))return;
 const r=panel.getBoundingClientRect();panelDrag=[e.clientX-r.x,e.clientY-r.y];
 panel.setPointerCapture(e.pointerId);e.preventDefault();
};
panel.onpointermove=e=>{
 if(!panelDrag||!panel.hasPointerCapture(e.pointerId))return;
 location={x:e.clientX-panelDrag[0],y:e.clientY-panelDrag[1]};place();
};
panel.onlostpointercapture=e=>{panelDrag=null;release(e.pointerId)};
panel.onpointerup=panel.onpointercancel=e=>release(e.pointerId);
window.addEventListener('resize',place);
function end(e,cancel=false){
 if(!drag||e&&drag.id!==e.pointerId)return;
 const {el,id}=drag;drag=null;
 if(el.hasPointerCapture(id))el.releasePointerCapture(id);
 finish(cancel);
}
function shift(e){
 if(!drag||e.pointerId!==drag.id)return;
 const r=overlay.getBoundingClientRect(),{start,el,from}=drag;
 if(el===seam)modify({cut:round('cut',(e.clientX-r.left)*100/r.width)},true);
 else modify({x:round('x',start.x+(e.clientX-from[0])*100/r.width),y:round('y',start.y+(e.clientY-from[1])*100/r.height)},true);
}
for(const el of [align,seam]){
 el.onpointerdown=e=>{
  e.stopPropagation();e.preventDefault();
  if(e.button||!inUse()||!e.isPrimary||drag)return;
  drawing()?.focus({preventScroll:true});finish();begin();
  drag={el,id:e.pointerId,start:{...sheet()},from:[e.clientX,e.clientY]};
  el.setPointerCapture(e.pointerId);
 };
 el.onpointermove=e=>{e.stopPropagation();shift(e)};
 el.onpointerup=e=>{e.stopPropagation();shift(e);end(e)};
 el.onpointercancel=el.onlostpointercapture=e=>{e.stopPropagation();end(e,true)};
 el.ondblclick=e=>{e.stopPropagation();modify(el===align?initial:{cut:50})};
 el.oncontextmenu=e=>{e.preventDefault();e.stopPropagation()};
}
align.addEventListener('wheel',e=>{
 e.preventDefault();e.stopPropagation();if(!inUse()||drag||!e.deltaY)return;
 const t=sheet(),r=overlay.getBoundingClientRect();
 const scale=round('scale',t.scale*(e.deltaY>0?1/1.08:1.08));
 const shift=(k,n)=>round(k,n+(t[k]-n)*scale/t.scale);
 modify({scale,x:shift('x',100*(e.clientX-r.left)/r.width-50),y:shift('y',100*(e.clientY-r.top)/r.height-50)},true);
 clearTimeout(wheelTimer);wheelTimer=setTimeout(()=>finish(),220);
},{passive:false});
document.addEventListener('keydown',e=>{
 if(e.isComposing||e.defaultPrevented||!inUse())return;
 const t=sheet();
 if(!panel.hidden&&e.key==='Escape'){
  e.preventDefault();e.stopImmediatePropagation();
  if(drag)end(null,true);else if(aligning){finish();aligning=false;sync()}else close();return;
 }
 if(e.target.closest?.('input:not([type=range]),textarea,select,[contenteditable]'))return;
 if(t&&!e.altKey&&!e.ctrlKey&&!e.metaKey&&!e.shiftKey&&
    (e.code==='Backquote'||e.target.id==='trace-peek'&&['Space','Enter'].includes(e.code))){
  if(peek?.input===e.code||!e.repeat&&inspect(e.code)){e.preventDefault();e.stopImmediatePropagation()}
  return;
 }
 if(!panel.hidden&&(e.ctrlKey||e.metaKey)&&e.key.toLowerCase()==='v'){
  // Let the OS dispatch an actual paste, without duplicating any selected actor.
  e.stopImmediatePropagation();return;
 }
 if(drag){e.preventDefault();e.stopImmediatePropagation();return}
 if(e.code==='Backslash'&&!e.altKey&&!e.ctrlKey&&!e.metaKey){
  e.preventDefault();e.stopImmediatePropagation();
  if(!e.repeat){
   if(!t||e.shiftKey){if(panel.hidden)open();else close()}
   else{if(!space&&blocked)A.leavePreviewModes();click('toggle')}
  }
  return;
 }
 if(!t||!aligning&&e.target!==seam)return;
 const xy={ArrowLeft:[-1,0],ArrowRight:[1,0],ArrowUp:[0,-1],ArrowDown:[0,1]}[e.key];
 if(!xy)return;
 e.preventDefault();e.stopImmediatePropagation();
 const amount=e.shiftKey?10:1;
 if(e.target===seam)modify({cut:round('cut',t.cut+(xy[0]||xy[1])*amount)});
 else modify({x:round('x',t.x+xy[0]*amount*100/C.platformBounds(doc()).width),y:round('y',t.y+xy[1]*amount*100/720)});
},true);
document.addEventListener('keyup',e=>release(e.code),true);
window.addEventListener('blur',()=>{release();if(drag)end(null,true);else finish()});
const picture=items=>Array.from(items||[]).find(f=>['image/png','image/jpeg','image/webp'].includes(f.type));
document.addEventListener('paste',e=>{
 if(panel.hidden||!inUse()||e.target.closest?.('input:not([type=range]),textarea,[contenteditable]'))return;
 const file=picture(e.clipboardData?.files);
 if(file){e.preventDefault();e.stopImmediatePropagation();importFile(file).catch(A.warn)}
},true);
panel.ondragover=e=>{if(e.dataTransfer.types.includes('Files')){e.preventDefault();e.stopPropagation();panel.classList.add('accept-file')}};
panel.ondragleave=()=>panel.classList.remove('accept-file');
panel.ondrop=e=>{
 e.preventDefault();e.stopPropagation();panel.classList.remove('accept-file');$('stage').classList.remove('drop-target');
 const file=picture(e.dataTransfer.files);
 if(file)importFile(file).catch(A.warn);else A.warn('请选择 PNG、JPG 或 WebP 图片');
};
attach($('photo'));
A.traceLayer={sync,importFile,toggle:()=>panel.hidden?open():close(),
 fromCatalog(id){if(!inUse())return;open();return readProof(id,true)},
 mount(d){
  finish();space=d;ticket++;reading=false;
  panel.hidden=true;location=drag=null;aligning=false;attach($('worldview'));sync();
 },
 unmount(d){
  if(space!==d)return;
  ticket++;reading=false;change=null;drag=null;panel.hidden=true;location=null;aligning=false;
  space=null;attach($('photo'));sync();
 }};
})();
