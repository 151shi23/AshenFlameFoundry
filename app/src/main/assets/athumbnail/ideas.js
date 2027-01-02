/* Research references stay outside the compositing surface. No original
   pixels travel in a template, thumbnail export or workshop submission. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,btn,icon,esc,option,search}=A;
const items=C.ideaIndex.map(([ref,author,video,layout,features,_,hash,colors,domain,title,style,regions])=>({ref,author,video,layout,features,newer:Number(!!domain),hash,colors,domain,title,style,regions}));
const domains=Array.from(new Set(items.map(d=>d.domain).filter(Boolean)));
let previewLoad;
function loadPack(){
 // Only the local preview server may supply an optional personal contact
 // sheet. Public builds display the palette until the user opts in to images.
 if(C.referencePreviews||!['localhost','127.0.0.1','[::1]'].includes(location.hostname))return Promise.resolve();
 if(!previewLoad)previewLoad=new Promise(resolve=>{
  const tag=document.createElement('script');tag.src='assets/reference-previews.js';
  tag.onload=tag.onerror=resolve;document.head.append(tag);
 });
 return previewLoad;
}
const byRef=new Map(items.map(d=>[d.ref,d])),shelf=new Map();
// Project files can name a known reference, never a network location.
C.ideaSource=id=>{
 const v=byRef.get(id)?.video;
 return typeof v==='string'&&/^[A-Za-z0-9_-]{11}$/.test(v)?'https://i.ytimg.com/vi/'+v+'/maxresdefault.jpg':'';
};
const files=new Map(),saved='athumbnail.idea.stars';
C.linkedOriginal=id=>shelf.get(files.get(id))?files.get(id):null;
let fav=new Set();
try{fav=new Set(JSON.parse(localStorage.getItem(saved)||'[]').filter(id=>byRef.has(id)))}catch{}
const normalize=value=>String(value).normalize('NFKC').toLowerCase().replace(/[._\s-]/g,'');
const templates=new Set(Object.keys(C.templateById));
const priority=['DO017','DO005','MW004','RA002','LW008','SP028','T058','T061','T072','F056','T046','P001'];
for(const d of items){
 const source=C.refIndex[d.ref];
 d.key=normalize([d.ref,d.author,d.video,d.layout,d.features,d.domain,d.title,...d.colors,source?.name,source?.title,
  d.layout==='分屏对比'||d.layout==='双人互动'?'pvp对决':null,d.features.includes('角色名牌')?'玩家名ID':null,
  d.features.includes('像素文字')?'像素字体文字':null].join(' '));
 d.names=C.labels.filter(v=>v.ref===d.ref&&v.type==='name').map(v=>v.id);
}
const ranked=items.slice().sort((a,b)=>{
 const i=priority.indexOf(a.ref),j=priority.indexOf(b.ref);
 return (i<0?100:i)-(j<0?100:j)||b.newer-a.newer||+a.ref.slice(-3)- +b.ref.slice(-3);
});
const choices=(attr,label)=>({'':label,...Object.fromEntries([...new Set(items.map(d=>d[attr]))].sort().map(k=>[k,k]))});
C.searchReferences=query=>{
 const words=query.trim().split(/\s+/).map(normalize).filter(Boolean);
 if(!words.length)return ranked;
 const direct=words.length===1&&byRef.get(words[0].toUpperCase());
 if(direct)return [direct];
 return ranked.filter(t=>words.every(word=>t.key.includes(word)));
};
function browse(ref,forTrace=false){
 A.modal('封面参考库 · '+items.length.toLocaleString('zh-CN')+' 张',`<div id="ideas">
  <div class="idea-controls">${search('搜标题、作者、编号、配色或构图','','idea-q')}
   <select aria-label="频道" id="idea-author">${option(choices('author','所有频道'),'')}</select>
   <select aria-label="构图" id="idea-layout">${option(choices('layout','全部构图'),'')}</select>
   <button id="idea-files">${icon('folder')}本地图库</button>
   <input type="file" id="idea-dir" webkitdirectory multiple hidden>
  </div>
  <div class="idea-controls" id="idea-modes">${[['all','全部'],['new','新增 1,000'],['pixel','像素文字'],['editable','可套用 '+templates.size],['stars','已收藏']].map(([key,label])=>`<button data-mode="${key}">${label}</button>`).join('')}<span class="fill"></span><small id="idea-count"></small></div>
  <div id="idea-domains" class="idea-controls" role="group" aria-label="新增五个领域">${domains.map(k=>`<button data-domain="${esc(k)}">${esc(k)} <small>200</small></button>`).join('')}<span class="fill"></span><button id="idea-reset">清空筛选</button></div>
  <div class="idea-split"><div id="idea-list" class="scroll"></div>
   <aside class="scroll" id="idea-detail"></aside>
  </div>
 </div>`,`<small class="idea-note" role="status" id="idea-status"></small><span class="fill"></span><button id="idea-online">联网预览</button>${btn('close','返回编辑')}`,1520);
 const root=$('ideas'),grid=$('idea-list'),detail=$('idea-detail'),status=$('idea-status'),modeButtons=$('idea-modes');
 let shown=0,hits=[],selection='DO017',mode='all',domain='',online=false,pending=0;
 const urls=new Map();
 const visible=new IntersectionObserver(changes=>{
  for(const {isIntersecting,target} of changes)if(isIntersecting){
   visible.unobserve(target);load(target).catch(()=>{target.textContent='图片不可用'});
  }
 },{root:grid,rootMargin:'85px'});
 async function load(box){
  const d=byRef.get(box.dataset.picture);if(!d||!box.isConnected)return;
  const src=files.get(d.ref);
  let url=urls.get(d.ref);
  if(src&&!url){
   if(!shelf.has(src)){
    const hash=await crypto.subtle.digest('SHA-256',await src.arrayBuffer());
    const match=Array.from(new Uint8Array(hash),v=>v.toString(16).padStart(2,'0')).join('')===d.hash;
    if(!box.isConnected)return;shelf.set(src,match);
   }
   if(!shelf.get(src)){box.textContent='原图校验不符';return}
   url=urls.get(d.ref)||URL.createObjectURL(src);urls.set(d.ref,url);
  }
  if(!url&&!online&&d.domain){
   await loadPack();if(!box.isConnected)return;
   url=C.referencePreviews?.[d.ref];
  }
  const preview=!url&&!online&&(C.local.cards[d.ref]||C.local.studies?.[d.ref]);
  box.classList.toggle('idea-render',!!preview);
  if(!url&&!online&&!preview){
   box.innerHTML='<span>'+esc(d.layout)+'</span><div class="swatches">'+d.colors.map(c=>'<i style="background:'+c+'"></i>').join('')+'</div>';box.classList.add('idea-id');return;
  }
  box.classList.remove('idea-id');
  const img=document.createElement('img');
  img.alt=d.author+' · '+d.ref;img.referrerPolicy='no-referrer';img.decoding='async';
  img.onerror=()=>{
   if(online&&d.domain&&img.src.includes('/maxresdefault.')){img.src=img.src.replace('maxresdefault','mqdefault');return}
   box.textContent='暂时无法载入';
  };
  if(preview)img.alt+=' · 可编辑模板预览';
  img.src=url||preview||'https://i.ytimg.com/vi/'+d.video+'/'+(box.closest('#idea-detail')?'maxresdefault':'mqdefault')+'.jpg';
  box.replaceChildren(img);
 }
 const release=()=>{for(const url of urls.values())URL.revokeObjectURL(url);urls.clear()};
 function info(text){
  status.textContent=text||(online?'预览直接从 YouTube 读取，作者可能已经更换封面。':files.size?'已关联 '+files.size+' 张本机图片，显示前逐张校验。':'离线可查构图与配色。关联本地图库或开启联网预览可看原图。');
  $('idea-online').textContent=online?'关闭联网预览':'联网预览';
 }
 function show(id){
  const d=byRef.get(id);selection=d?.ref||'';
  grid.querySelectorAll('button[data-id]').forEach(b=>b.setAttribute('aria-pressed',b.dataset.id===id));
  if(!d){detail.innerHTML=A.blank('试试其他筛选条件');return}
  const editable=templates.has(id),title=C.refIndex[id]?.name;
  detail.innerHTML=`<div class="idea-img" data-picture="${id}"></div>
   <div class="idea-head"><b>${esc(d.author)} · ${id}</b><button id="idea-fav" aria-pressed="${fav.has(id)}">${icon('star')}${fav.has(id)?'已收藏':'收藏'}</button></div>
   ${d.title?`<strong class="idea-name">${esc(d.title)}</strong>`:''}
   <div class="idea-tags">${[d.domain,d.layout,...d.features.split(' ')].filter(Boolean).map(t=>'<span>'+esc(t)+'</span>').join('')}</div>
   ${editable?`<button id="idea-use" class="primary wide">${C.splitStudies.some(t=>t.id===id)?'套用分屏构图':'套用模板'} · ${esc(title||id)}</button>`:d.domain?`<div class="idea-colors" aria-label="参考配色">${d.colors.map(c=>`<button style="--chip:${c}" data-color="${c}" title="复制 ${c}" aria-label="复制 ${c}"></button>`).join('')}</div>
    ${A.openLooks?`<button id="idea-style" class="wide">${icon('type')}${C.studyById?.[id]?'编辑同款标题':C.titleMatches?.[id]?'查看相近排版':'参考配色做标题'} · ${esc(C.studyById?.[C.titleMatches?.[id]?.[0]]?.name||'字效')}</button>`:''}
    <small class="idea-hint">文字位置与色彩由软件估算，仅供参考。原图不会加入画布。</small>`:A.note('这张图仅供构图参考。')}
   <button class="wide" id="idea-trace">${icon('layers')}${C.linkedOriginal(id)||online?'用作对照图':'用作对照图 · 优先本地，缺图时联网'}</button>
   ${d.names.length?`<button class="wide" id="idea-type">${icon('type')}查看同款像素字体</button>`:''}
   <a href="https://www.youtube.com/watch?v=${d.video}" rel="noopener noreferrer" class="external" target="_blank">打开 YouTube 原视频 ↗</a>`;
  if(forTrace){
   for(const b of detail.querySelectorAll('#idea-use,#idea-style,#idea-type'))b.remove();
   const use=$('idea-trace');
   use.classList.add('primary');detail.querySelector('.idea-head').after(use);
  }
  load(detail.querySelector('[data-picture]')).catch(()=>info('本地图片读取失败'));
 }
 function more(){
  const rows=hits.slice(shown,shown+36);shown+=rows.length;
  const fragment=document.createDocumentFragment();
  for(const d of rows){
   const b=document.createElement('button');b.dataset.id=d.ref;b.title=d.title||d.author;b.setAttribute('aria-pressed',d.ref===selection);
   b.innerHTML=`<div class="idea-img" data-picture="${d.ref}"></div><span>${esc(d.author)} · ${d.ref}</span>${templates.has(d.ref)?'<small>可套用</small>':''}`;
   fragment.append(b);visible.observe(b.firstElementChild);
  }
  grid.append(fragment);
 }
 function refresh(){
  const terms=$('idea-q').value.slice(0,120).split(/\s+/).map(normalize),author=$('idea-author').value,layout=$('idea-layout').value;
  const ok=({all:()=>true,new:d=>d.newer,pixel:d=>d.features.includes('像素文字')||d.names.length,editable:d=>templates.has(d.ref),stars:d=>fav.has(d.ref)})[mode];
  hits=ranked.filter(d=>ok(d)&&(!domain||d.domain===domain)&&(!author||d.author===author)&&(!layout||d.layout===layout)&&terms.every(t=>d.key.includes(t)));
  $('idea-count').textContent=hits.length+' 张';
  for(const b of modeButtons.querySelectorAll('[data-mode]'))b.setAttribute('aria-pressed',b.dataset.mode===mode);
  for(const b of root.querySelectorAll('[data-domain]'))b.setAttribute('aria-pressed',b.dataset.domain===domain);
  shown=0;visible.disconnect();grid.replaceChildren();grid.scrollTop=0;
  if(!hits.length)grid.innerHTML=A.blank('没有匹配的参考图');
  more();show(hits.find(d=>d.ref===selection)?.ref||hits[0]?.ref);info();
 }
 grid.addEventListener('scroll',()=>{if(grid.scrollTop+grid.clientHeight>grid.scrollHeight-130&&shown<hits.length)more()});
 root.addEventListener('click',e=>{
  const b=e.target.closest('button');if(!b)return;
  if(b.dataset.mode){mode=b.dataset.mode;domain='';refresh()}
  if(b.dataset.domain){domain=domain===b.dataset.domain?'':b.dataset.domain;mode='new';refresh()}
  if(b.id==='idea-reset'){mode='all';domain='';$('idea-q').value=$('idea-author').value=$('idea-layout').value='';refresh()}
  if(b.dataset.color)navigator.clipboard.writeText(b.dataset.color).then(()=>info('已复制 '+b.dataset.color),()=>info('颜色值 '+b.dataset.color));
  if(b.id==='idea-style'){const d=byRef.get(selection);A.close();A.openLooks(d)}
  if(b.dataset.id)show(b.dataset.id);
  if(b.id==='idea-files')$('idea-dir').click();
  if(b.id==='idea-fav'){
   if(fav.has(selection))fav.delete(selection);else fav.add(selection);
   try{localStorage.setItem(saved,JSON.stringify([...fav]))}catch{}
   if(mode==='stars')refresh();else show(selection);
  }
  if(b.id==='idea-use'){A.close();A.useTemplate(selection)}
  if(b.id==='idea-trace'){A.close();A.traceLayer.fromCatalog(selection)}
  if(b.id==='idea-type')A.vaultActions.vault('ref:'+selection);
 });
 $('idea-dir').onchange=e=>{
  const tmp=new Map();
  for(const f of e.target.files){
   const m=/^([a-z]{1,4}\d{3})(?:_[\w-]{11})?\.jpe?g$/i.exec(f.name),k=m?.[1].toUpperCase();
   if(f.size<=4*1024*1024&&byRef.has(k))tmp.set(k,f);
  }
  if(!tmp.size){info('未找到匹配的 JPG。请选包含编号图片的目录。');return}
  release();files.clear();shelf.clear();for(const [k,f] of tmp)files.set(k,f);
  online=false;refresh();
 };
 $('idea-online').onclick=()=>{online=!online;refresh()};
 $('idea-q').oninput=()=>{clearTimeout(pending);pending=setTimeout(refresh,90)};
 $('idea-author').onchange=$('idea-layout').onchange=refresh;
 A.disposePanel=()=>{clearTimeout(pending);visible.disconnect();release()};
 if(byRef.has(ref)){$('idea-q').value=ref;selection=ref}
 refresh();
 if(byRef.has(ref))grid.querySelector('button[aria-pressed="true"]')?.focus();
 else $('idea-q').focus();
}
A.ideaActions={ideas:browse};
})();
