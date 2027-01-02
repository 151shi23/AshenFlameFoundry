/* Quick access to editable type and lighting. A research image contributes
   a palette and measured bounding boxes only, never its raster or title. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,btn,icon}=A;
const domains={XPV:'竞技对战',XHC:'极限生存',XBD:'建筑改造',XRS:'红石机械',XMD:'模组材质'};
const studyName=p=>p.ref==='USER'?'你的示例':p.ref;
C.studyLayers=(p,words=[])=>[
 ...p.bands.map(([x,y,w,h,fill,r=0])=>C.labelLayer('caption-band',{x:(x+w/2)*4,y:(y+h/2)*4,width:w*4,
  aspect:w/h,border:Math.round(100*r/h),color:fill.length<6?'#'+Array.from(fill.slice(1,4),c=>c+c).join(''):fill,opacity:fill.length===5?Math.round(parseInt(fill[4],16)/15*100):100})),
 ...p.lines.map((line,i)=>C.studyLabel(line,words[i]))
];
const studyMeta=p=>C.ideaIndex.find(row=>row[0]===p.ref);
function studyColor(p){
 const colors=studyMeta(p)?.[7];if(!colors)return ['#101320','#100e13'];
 return [colors[0],colors[1]];
}
C.studyPreview=(canvas,p,words=[])=>draw(canvas,C.studyLayers(p,words),[],studyColor(p));
const packs=[
 {name:'绿幕方砖',desc:'三行像素标题 · 轻微左倾',bg:['#00ef09','#03bb10'],
  lines:[['brick','GREEN',310,234,610,-6],['brick','SCREEN',349,359,707,-6],['brick','PACK',344,465,402,-6,{color:'#fff6ff',bottom:'#efbef9',sideColor:'#815787'}]]},
 {name:'熔岩纪念',desc:'金红双行标题 · 余烬与逆光',bg:['#8a1e11','#21030c'],
  lines:[['foil','5 YEARS',828,285,792,0],['ruby','CART',831,460,485,0]],fx:['studio-01','studio-05'],
  lamp:{ambient:64,key:98,tint:'#ffbf85',fill:'#ba5b91',angle:-58,elevation:34,bloom:11,saturation:121,contrast:114,vignette:26}},
 {name:'棱镜大标题',desc:'宽幅中文标题 · 蓝紫轮廓光',bg:['#171026','#03030c'],
  lines:[['prism','免费做MC封面',640,118,1260,0]],fx:['studio-03','studio-02','studio-05'],
  lamp:{ambient:67,key:116,tint:'#ffd8bc',fill:'#a57afe',angle:-71,elevation:47,bloom:8,saturation:113,contrast:115,vignette:19}}
];
function layers(pack){
 return pack.lines.map(([style,text,x,y,width,angle,attrs])=>C.labelLayer('font-'+style,{text,x,y,width,angle,...attrs}));
}
function light(s,pack){
 if(!pack.lamp)return;
 Object.assign(s.light,pack.lamp,{id:'custom',source:'sun'});
 for(const a of s.actors)if(a.visible&&!a.canvasLocked){
  a.rim=Math.max(a.rim||0,pack===packs[2]?74:45);
  a.rimColor=pack===packs[2]?'#e09bff':'#ff8054';
 }
}
function draw(canvas,labels,fx=[],bg=['#242f48','#111624']){
 const g=canvas.getContext('2d'),w=canvas.width,h=canvas.height;
 g.save();const grad=g.createLinearGradient(0,0,w,h);grad.addColorStop(0,bg[0]);grad.addColorStop(1,bg[1]);
 g.fillStyle=grad;g.fillRect(0,0,w,h);g.scale(w/1280,h/720);
 for(const item of fx)C.renderLayer(g,item,item.x,item.y,w/1280);
 for(const label of labels)C.paintLabel(g,label,w/1280);
 g.restore();
}
A.openLooks=ref=>{
 const s=A.s,sel=A.selected(),picked=sel.kind==='label'&&C.byLabel[sel.obj.id]?.type==='title'&&!A.locked(sel.obj.uid)?sel.obj:null;
 const match=C.titleMatches?.[ref?.ref];
 const chosen=C.studyById[ref?.ref]||C.studyById[match?.[0]];
 const recommended=chosen?.lines[chosen.main][0]||'prism';
 const keys=[...new Set(C.typeStudies.flatMap(p=>p.lines.map(l=>l[0])))].sort((a,b)=>(b===recommended)-(a===recommended));
 const studies=C.typeStudies.slice().sort((a,b)=>(b===chosen)-(a===chosen));
 const styles=C.fx.filter(f=>f.family==='studio');
 const tile=(type,id,name,desc='')=>`<button type="button" data-look="${type}" data-which="${id}"><canvas width="416" height="234"></canvas><b>${esc(name)}</b>${desc?`<small>${esc(desc)}</small>`:''}</button>`;
 A.modal('标题与光效',`<div id="looks">
  <div class="looks-nav">
   <button data-page="study" aria-pressed="true">${icon('layers')}封面排版 · ${studies.length}</button>
   <button data-page="type">${icon('type')}单行字效</button>
   <button data-page="pack">带光效组合</button>
   <button data-page="fx">${icon('sun')}光效与标注</button>
  </div>
  <section data-pages="study">
   <div class="study-filters"><button data-family="" aria-pressed="true">全部</button>${Object.entries(domains).map(([id,t])=>`<button data-family="${id}">${t}</button>`).join('')}</div>
   <div class="looks-grid study-cards">${studies.map(p=>tile('study',p.ref,p.name,(p===chosen?'推荐 · ':'')+studyName(p)+' · '+(studyMeta(p)?.[1]||'示例 3')+' · '+p.lines.length+' 段')).join('')}</div>
   <div id="study-edit" hidden></div>
  </section>
  <section data-pages="type" hidden>
   <div class="looks-entry"><input id="look-text" maxlength="48" aria-label="试写标题" placeholder="输入标题，实时预览所有样式" value="${esc(picked?.text||'')}">
    ${picked?'<label><input type="checkbox" id="look-replace" checked> 修改选中标题</label>':''}
   </div>
   ${ref?`<div class="looks-palette"><span>${esc(ref.ref)} · ${esc(ref.layout)}</span><button data-ink="" aria-pressed="true">原色</button>${match?'<button data-ink="auto">提取字色</button>':''}${ref.colors.map(c=>`<button style="background:${c}" data-ink="${c}" title="${c}" aria-label="${c}"></button>`).join('')}</div>`:''}
   <div class="looks-grid">${keys.map(key=>tile('type',key,C.titleStyles[key])).join('')}</div>
  </section>
  <section data-pages="pack" hidden>
   <div class="looks-entry"><label><input id="look-light" type="checkbox" checked> 同时应用组合里的角色受光和光效</label></div>
   <div class="looks-grid">${packs.map((pack,i)=>tile('pack',i,pack.name,pack.desc)).join('')}</div>
   <p>底色仅用于预览。文字和光效分层添加，保留现有背景及人物，支持一次撤销。</p>
  </section>
  <section data-pages="fx" hidden><div class="looks-grid fx">${styles.map(f=>tile('fx',f.id,f.name)).join('')}</div></section>
 </div>`,`<small class="looks-note">选排版后可逐行改字。单行字效直接应用到画布。</small><span class="fill"></span>`+btn('close','取消'),930);
 const root=$('looks'),input=$('look-text'),cards=root.querySelector('.study-cards'),edit=$('study-edit'),filters=root.querySelector('.study-filters');
 let ink='',pending=0,activeStudy=null;
 const words=()=>Array.from(edit.querySelectorAll('input'),i=>i.value.replace(/[<>]/g,'').trim());
 function renderStudy(){
  if(activeStudy)C.studyPreview(edit.querySelector('canvas'),activeStudy,words());
 }
 function detail(p){
  activeStudy=p;cards.hidden=filters.hidden=!!p;edit.hidden=!p;
  if(!p)return;
  const meta=studyMeta(p);
  edit.innerHTML=`<div class="study-sample"><canvas width="768" height="432"></canvas><p>${esc(studyName(p))} · ${esc(meta?.[1]||'示例 3')}　${meta?`<a href="https://www.youtube.com/watch?v=${meta[2]}" target="_blank" rel="noreferrer">查看来源 ↗</a>`:''}</p>
   <p>预览底色取自参考配色。应用时保留工程背景，每段文字可独立调整。</p></div><div class="study-copy"><b>${esc(p.name)}</b>
   ${p.lines.map(([key,text],i)=>`<label>${i+1} · ${esc(C.titleStyles[key])}<input type="text" maxlength="48" value="${esc(text)}"></label>`).join('')}
   <button class="primary" data-add-study>添加到画布</button><button data-back-study>返回排版库</button></div>`;
  edit.oninput=()=>{cancelAnimationFrame(pending);pending=requestAnimationFrame(renderStudy)};
  renderStudy();$('modal-body').scrollTop=0;
 }
 const observer=new IntersectionObserver(entries=>{for(const item of entries)if(item.isIntersecting){
  const el=item.target;observer.unobserve(el);if(el.isConnected)C.studyPreview(el.querySelector('canvas'),C.studyById[el.dataset.which]);
 }},{rootMargin:'240px'});
 for(const el of cards.children)observer.observe(el);
 function recipe(key){
  const cfg=C.titleRecipe(key,input.value.replace(/[<>]/g,'').trim());
  if(ink==='auto'&&match){cfg.color=match[1];cfg.bottom=match[2];cfg.sideColor=C.shade(match[2],.38)}
  else if(ink){cfg.color=C.mix(ink,'#ffffff',.76);cfg.bottom=ink;cfg.sideColor=C.shade(ink,.38)}
  return cfg;
 }
 function refresh(){
  for(const b of root.querySelectorAll('[data-look=type]')){
   const key=b.dataset.which,props=recipe(key);
   const obj=C.labelLayer('font-'+key,{...props,x:640,y:360,width:1155});
   const img=C.labelImage(obj,400);
   obj.width=Math.min(obj.width,512*img.width/img.height);
   draw(b.querySelector('canvas'),[obj]);
  }
 }
 function previews(key){
  if(key==='type')return refresh();
  if(key==='pack')for(const b of root.querySelectorAll('[data-look=pack]')){
   const pack=packs[b.dataset.which];
   draw(b.querySelector('canvas'),layers(pack),(pack.fx||[]).map(f=>C.fxLayer(f)),pack.bg);
  }
  if(key==='fx')for(const b of root.querySelectorAll('[data-look=fx]')){
   const f=C.fxLayer(b.dataset.which);
   f.width=Math.min(1280,680*C.fxById[f.id].ratio);
   draw(b.querySelector('canvas'),[],[f]);
  }
 }
 function apply(kind,key){
  const added=[],fx=[];let lamp=null,replaced=null;
  if(kind==='study')added.push(...C.studyLayers(activeStudy,words()));
  else if(kind==='type'){
   const props=recipe(key);
   if(picked&&$('look-replace')?.checked)replaced=props;
   else{
    const pos=ref?.regions?.[0];
    const obj=C.labelLayer('font-'+key,props),img=C.labelImage(obj,640);
    let width=pos?C.clamp(pos[2]*4.2,215,1220):key==='prism'?1110:672;
    const ratio=img.height/img.width;
    width=Math.min(width,Math.round(502/ratio));
    const bound=width*ratio/2+5;
    const x=pos?C.clamp((pos[0]+pos[2]*.5)*4,width/2,1280-width/2):640;
    const y=C.clamp(pos?(pos[1]+pos[3]*.5)*4:130,bound,720-bound);
    added.push(Object.assign(obj,{width,x,y}));
   }
  }else if(kind==='pack'){
   const p=packs[key];added.push(...layers(p));
   if($('look-light').checked){lamp=p;fx.push(...(p.fx||[]).map(key=>C.fxLayer(key)))}
  }else fx.push(C.fxLayer(key));
  if(added.length+s.labels.length>120||fx.length+s.fx.length>C.effectLimit){A.toast('图层已满，请先移除部分元素或光效');return}
  A.close();A.directPose.off2D();
  A.change(()=>{
   if(replaced){delete picked.aspect;Object.assign(picked,replaced)}
   if(lamp)light(s,lamp);
   s.labels.push(...added);s.fx.push(...fx);
   if(added.length||replaced){
    A.setPicks(replaced?[picked.uid]:added.map(l=>l.uid),true);
    A.fxActive=false;
   }else{
    A.fx=fx[0].uid;A.fxActive=true;A.effectType='studio';A.right='look';
   }
   A.showGuides=true;
  },false);
  A.toast(replaced?'已更新标题':added.length?'已加到画布，双击文字可修改':'已添加光效，可在右侧调整');
 }
 input.oninput=()=>{cancelAnimationFrame(pending);pending=requestAnimationFrame(refresh)};
 root.onclick=e=>{
  const b=e.target.closest('button');if(!b)return;
  if(b.hasAttribute('data-family')){
   for(const el of filters.children)el.setAttribute('aria-pressed',String(el===b));
   for(const el of cards.children)el.hidden=!el.dataset.which.startsWith(b.dataset.family);
   cards.scrollTop=0;
  }else if(b.dataset.look==='study')detail(C.studyById[b.dataset.which]);
  else if(b.hasAttribute('data-back-study'))detail(null);
  else if(b.hasAttribute('data-add-study'))apply('study');
  else if(b.dataset.page){
   for(const t of root.querySelectorAll('[data-page]'))t.setAttribute('aria-pressed',t===b);
   for(const t of root.querySelectorAll('[data-pages]'))t.hidden=t.dataset.pages!==b.dataset.page;
   previews(b.dataset.page);
  }else if(b.hasAttribute('data-ink')){
   ink=b.dataset.ink;for(const t of root.querySelectorAll('[data-ink]'))t.setAttribute('aria-pressed',t===b);
   refresh();
  }else if(b.dataset.look)apply(b.dataset.look,b.dataset.which);
 };
 A.disposePanel=()=>{observer.disconnect();cancelAnimationFrame(pending)};
 if(picked&&!ref)root.querySelector('[data-page=type]').click();
};
})();
