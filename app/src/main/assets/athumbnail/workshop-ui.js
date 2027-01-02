(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,W=C.workshop,{$,btn,esc,icon,search}=A;
const badge={template:'image',pose:'move',character:'user',text:'type',item:'sticker',block:'box',model:'box',texture:'paint'};
const local=C.personalCatalog('workshop'),hiddenKey='athumbnail.hidden.issues.v1';
const hidden=new Set();
try{for(const n of JSON.parse(localStorage.getItem(hiddenKey)||'[]'))if(Number.isSafeInteger(n))hidden.add(n)}catch{}
const hide=(n,flag)=>{
 if(flag)hidden.add(n);else hidden.delete(n);
 try{localStorage.setItem(hiddenKey,JSON.stringify([...hidden]))}catch{A.toast('本机存储不可用，这次隐藏只在当前窗口生效。',true)}
};
const select=(id,list,label,choice)=>`<select id="${id}" aria-label="${label}">${Object.entries(list).map(([k,v])=>`<option value="${esc(k)}" ${choice===k?'selected':''}>${esc(v)}</option>`).join('')}</select>`;
const link=(id,url,label,main=false)=>`<a id="${id}" class="work-link ${main?'primary':''}" href="${esc(url)}" target="_blank" rel="noopener noreferrer" referrerpolicy="no-referrer">${esc(label)} ↗</a>`;
const tool=(id,label,ic='')=>`<button id="${id}">${ic?icon(ic):''}${esc(label)}</button>`;
const label=(k,t)=>`<span class="work-badge" data-kind="${k}">${icon(badge[k])}${esc(t||W.types[k])}</span>`;
const append=(el,im,style)=>{
 el.replaceChildren(im);
 im.className=style||'';im.setAttribute('aria-label','作品预览');
};
const fresh=(code)=>W.decode(code);
async function use(recipe,opt){
 A.close();A.busy('套用「'+recipe.name+'」…');
 try{await W.apply(recipe,opt);A.toast('已套用「'+recipe.name+'」 · 可撤销')}
 catch(e){A.toast(e.message,true)}
 finally{A.busy('')}
}
function pasted(){
 A.modal('从 GitHub 投稿正文套用',`<div id="work-paste">
  <label class="atelier-label">从 GitHub 已发布的作品复制整段正文或 ATW1 代码
  <textarea maxlength="65536" id="work-raw" rows="4" spellcheck="false" placeholder="ATW1:…"></textarea></label>
  <div class="work-line">${link('paste-source',W.base+'?q=is%3Aissue+is%3Aopen+%22AThumbNail%22+in%3Atitle','浏览 GitHub 原帖')}
  <span class="fill"></span>${tool('work-read','检查并预览')}</div>
  <div class="work-stage" id="paste-art">仅在本机读取，不会发布或修改原帖。</div>
  <span class="work-hint" id="paste-hint" role="status"></span></div>`,tool('paste-return','返回工坊')+'<span class="fill"></span><span id="paste-options"></span><button class="primary" id="paste-use" disabled>套用</button>',650);
 const input=$('work-raw'),go=$('paste-use'),art=$('paste-art'),tip=$('paste-hint'),opts=$('paste-options');
 let seq=0;
 $('paste-return').onclick=()=>show();
 input.oninput=()=>{seq++;go.disabled=true;opts.replaceChildren();tip.textContent='';art.textContent='点击检查并预览'};
 $('work-read').onclick=async()=>{
  const n=++seq;go.disabled=true;opts.replaceChildren();
  try{
   const hits=input.value.match(/^ATW1:[a-zA-Z0-9:._-]+$/gm);
   if(hits?.length!==1)throw Error('请粘贴一个完整投稿的正文或 ATW1 代码。');
   const q=W.decode(hits[0]);tip.textContent=W.types[q.type]+' · '+q.name;
   const im=await W.preview(q);
   if(!art.isConnected||seq!==n)return;
   append(art,im,q.type);
   opts.innerHTML=select('paste-choice',W.actions(q.type),'套用方式');
   go.disabled=false;go.onclick=()=>use(q,$('paste-choice').value);
  }catch(e){if(n===seq){art.textContent='无法预览';tip.textContent=e.message}}
 };
}
function report(item){
 const options=['搬运或侵权','骚扰或不当内容','广告和垃圾内容','虚假描述或无法使用','其他'];
 A.modal('举报作品 #'+item.number,`<div class="work-report">
 <b>${esc(item.name)}</b>
 <label class="atelier-label">举报原因${select('work-reason',Object.fromEntries(options.map(s=>[s,s])),'举报原因')}</label>
 <p>仅隐藏会立即在本机屏蔽这件作品。举报会打开 GitHub 的公开反馈页，你可以补充说明，再登录提交。请勿填写个人信息。</p>
 <p>维护者核查后可关闭原投稿，刷新后它将从公开列表移除。</p>
 <div id="work-report-link"></div></div>`,
 tool('work-cancel-report','返回工坊')+tool('work-hide','仅本机隐藏'),458);
 const update=()=>{
  $('work-report-link').innerHTML=link('work-flag',W.report(item.number,$('work-reason').value),'去 GitHub 举报并在本机隐藏',true);
  $('work-flag').onclick=()=>{hide(item.number,true);setTimeout(()=>{if($('work-flag'))show()},0)};
 };
 $('work-cancel-report').onclick=()=>show();$('work-hide').onclick=()=>{hide(item.number,true);show()};
 $('work-reason').onchange=update;update();
}
const keyOf=row=>row.number?'issue-'+row.number:'example-'+row.type;
const copyHint='浏览和套用免登录，投稿与点赞需要登录 GitHub。';
function valid(row){
 try{return (row.number===0||Number.isSafeInteger(row.number)&&row.number>0)&&W.decode(row.code).type===row.type}catch{return false}
}
async function show(){
 const controller=new AbortController(),signal=controller.signal;
 A.modal('创意工坊',`<div id="workshop">
 <div class="work-toolbar">${search('搜索作品、分类或作者','','work-query')}
  ${select('work-sort',{fresh:'最新发布',likes:'最多点赞'},'排序')}<span class="fill"></span>
  ${tool('work-paste-open','粘贴投稿码')}${tool('work-refresh','刷新','redo')}<button id="work-publish" class="primary">${icon('plus')}我要投稿</button>
 </div>
 <div class="work-tabs" id="work-types">${Object.entries({all:'全部',...W.types}).map(([k,t])=>`<button data-kind="${k}" aria-pressed="${k==='all'}">${t}</button>`).join('')}</div>
 <div class="work-split">
 <div class="work-list"><div class="work-toolbar minor">${select('work-source',{online:'社区与示例',saved:'本机收藏',muted:'已隐藏'},'来源')}<span class="fill"></span><span id="work-count"></span></div>
  <div class="scroll" id="work-cards"></div></div>
 <section id="work-detail"><div id="work-art" class="work-stage"></div>
 <div class="work-info scroll" id="work-info"></div></section>
 </div></div>`,
 `<span class="atelier-help" id="work-status" role="status">正在载入本机收藏…</span><span class="fill"></span><span id="work-options"></span><button id="work-apply" class="primary" disabled>${icon('check')}套用</button>`,1110);
 const art=$('work-art'),cards=$('work-cards'),info=$('work-info'),actions=$('work-options'),apply=$('work-apply'),
  src=$('work-source'),sort=$('work-sort'),filter=$('work-query'),status=$('work-status'),refresh=$('work-refresh');
 let dead=false,generation=0,type='all',current,visible=[],more=false,page=0,loading=false,timeout=0;
 let posts=[],samples=[],saved=new Map();
 A.disposePanel=()=>{dead=true;generation++;clearTimeout(timeout);controller.abort()};
 const say=(msg,bad=false)=>{status.textContent=msg;status.classList.toggle('error',bad)};
 function star(item){
  const b=$('work-save');
  const on=saved.has(keyOf(item));
  b.innerHTML=icon('star')+(on?'已收藏':'收藏');b.setAttribute('aria-pressed',on);
  b.onclick=async()=>{
   b.disabled=true;
   try{
    const k=keyOf(item);
    if(on){await local.set(k);saved.delete(k)}
    else{await local.set(k,item,{code:item.code});saved.set(k,item)}
    if(dead)return;
    if(src.value==='saved')paint();
    else if(item===current){star(item);say(on?'已取消收藏。':'已保存到本机，离线也能套用。')}
   }catch(e){say(e.message,true)}finally{b.disabled=false}
  };
 }
 async function preview(row){
  const seq=++generation;
  apply.disabled=true;art.textContent='正在绘制预览…';
  try{
   const q=fresh(row.code),image=await W.preview(q,$('work-choice')?.value);
   if(seq!==generation||dead)return;
   append(art,image,q.type);apply.disabled=false;
  }catch(e){if(seq===generation&&!dead)art.textContent=e.message}
 }
 function choose(item){
  current=item;
  for(const b of cards.querySelectorAll('[data-entry]'))b.setAttribute('aria-pressed',b.dataset.entry===keyOf(item||{}));
  if(!item){
   generation++;apply.disabled=true;actions.replaceChildren();info.replaceChildren();
   art.textContent=src.value==='muted'?'这里会列出你隐藏的投稿。':src.value==='saved'?'点击作品下方的收藏，保存一份到本机。':'这个分类还没有匹配的作品。';
   return;
  }
  const isReal=item.number>0,muted=hidden.has(item.number);
  info.innerHTML=`<div class="work-line">${label(item.type)}<b class="cut">${esc(item.name)}</b><span class="fill"></span>
   ${isReal?'#'+item.number+' · '+esc(item.author):'内置示例'}</div>
   <p>${esc(item.desc||'作者未填写说明。')}</p>
   <div class="work-line wrap">${tool('work-save','收藏','star')}
    ${isReal?link('work-like',W.base+'/'+item.number,'GitHub 点赞 · '+item.likes):''}
    ${item.type==='pose'?tool('work-keep','存到我的动作'):item.type==='character'?tool('work-keep','存到我的角色'):''}
    <span class="fill"></span>${isReal?tool(muted?'work-unhide':'work-report',muted?'取消隐藏':'举报 / 隐藏'):''}
   </div>
   <div class="work-hint">${isReal?'在 GitHub 原帖上点 👍，返回后点刷新查看票数。':copyHint}</div>`;
  actions.innerHTML=select('work-choice',W.actions(item.type),'套用方式');
  $('work-choice').onchange=()=>preview(item);
  star(item);
  if($('work-keep'))$('work-keep').onclick=async e=>{
   const b=e.currentTarget;b.disabled=true;
   try{
    const {type,data}=fresh(item.code);
    if(type==='pose')await C.writePersonalPose(C.uid(),data);
    else{await C.prepareActors({actors:[data.look],army:{},labels:[],background:{}});await C.saveCharacter(data)}
    b.textContent=type==='pose'?'已存入我的动作':'已存入我的角色';
   }catch(err){b.disabled=false;say(err.message,true)}
  };
  if($('work-report'))$('work-report').onclick=()=>report(item);
  if($('work-unhide'))$('work-unhide').onclick=()=>{hide(item.number,false);paint()};
  apply.onclick=()=>use(fresh(item.code),$('work-choice').value);
  if(muted){generation++;art.textContent='作品已隐藏。取消隐藏后可预览。';apply.disabled=true;return}
  preview(item);
 }
 function paint(){
  const q=filter.value.trim().toLowerCase().split(/\s+/).filter(Boolean);
  const muted=src.value==='muted',favorites=src.value==='saved';
  const from=favorites?[...saved.values()]:muted?[...new Map([...saved.values(),...posts].map(i=>[keyOf(i),i])).values()]:[...posts,...samples];
  visible=from.filter(item=>(type==='all'||item.type===type)&&hidden.has(item.number)===muted&&q.every(k=>
   (item.name+' '+W.types[item.type]+' '+item.author+' '+item.desc+' #'+item.number).toLowerCase().includes(k)));
  if(sort.value==='likes')visible.sort((a,b)=>(b.likes||0)-(a.likes||0)||b.number-a.number);
  const online=visible.filter(v=>v.number).length;
  $('work-count').textContent=src.value==='online'?online+' 件投稿 · '+(visible.length-online)+' 个示例':visible.length+' 件作品';
  cards.innerHTML=visible.map((item,i)=>`<button data-entry="${keyOf(item)}" data-index="${i}" class="work-card">
   ${label(item.type)}<b class="cut">${esc(item.name)}</b><small>${item.number?'👍 '+item.likes:'示例'}</small>
   <span class="cut">${item.number?esc(item.author)+'　·　#'+item.number:'内置示例'}${item.desc?'　'+esc(item.desc):''}</span></button>`).join('')+
   (more&&!favorites?tool('work-more','加载更多'):'')+
   (muted&&hidden.size?tool('work-unhide-all','取消所有隐藏'):'');
  const item=visible.find(i=>keyOf(i)===keyOf(current||{}))||visible[0];
  choose(item);
 }
 async function feed(n=1){
  if(loading||dead)return;
  if(W.cooldown>Date.now()){say(W.waitText(),true);return}
  loading=true;refresh.disabled=true;
  const ctrl=new AbortController(),stop=()=>ctrl.abort();
  signal.addEventListener('abort',stop,{once:true});timeout=setTimeout(stop,12000);
  say('正在从 GitHub 读取公开投稿…');
  try{
   const data=await W.fetchPage(n,ctrl.signal);
   if(dead)return;
   posts=n===1?data.cards:[...new Map([...posts,...data.cards].map(x=>[x.number,x])).values()];
   page=n;more=data.next;
   if(n===1)C.workshopFeed(data).catch(()=>{});
   if(n===1&&posts.length&&current?.number===0)current=null;
   paint();
   say((data.skipped?'已跳过 '+data.skipped+' 件格式异常的投稿。':'')+(posts.length?'已同步 '+posts.length+' 件公开作品。':'目前没有公开投稿，先试试内置示例。')+copyHint);
  }catch(e){
   if(dead)return;
   say((ctrl.signal.aborted?'连接 GitHub 超时。':e.message)+'正在显示本机缓存与示例。',true);
  }finally{
   clearTimeout(timeout);signal.removeEventListener('abort',stop);loading=false;refresh.disabled=false;
  }
 }
 cards.onclick=e=>{
  const b=e.target.closest('button');if(!b)return;
  if(b.id==='work-more'){feed(page+1);return}
  if(b.id==='work-unhide-all'){for(const n of hidden)hide(n,false);paint();return}
  const item=visible[+b.dataset.index];if(item)choose(item);
 };
 $('work-types').onclick=e=>{
  const b=e.target.closest('button');if(!b)return;
  type=b.dataset.kind;
  for(const t of b.parentNode.children)t.setAttribute('aria-pressed',t===b);
  cards.scrollTop=0;paint();
 };
 $('work-paste-open').onclick=pasted;
 $('work-publish').onclick=()=>publish(type==='all'?'template':type);
 filter.oninput=paint;sort.onchange=src.onchange=paint;refresh.onclick=()=>feed();
 try{samples=W.sampleRecipes()}catch(e){say(e.message,true)}
 const [stored,cache]=await Promise.all([local.list().catch(()=>[]),C.workshopFeed().catch(()=>null)]);
 if(dead)return;
 saved=new Map(stored.filter(valid).map(item=>[keyOf(item),item]));
 if(cache?.cards?.length){posts=cache.cards.filter(valid);more=cache.next;page=1}
 paint();
 if(cache?.time&&Date.now()-cache.time>=0&&Date.now()-cache.time<300000)say('正在显示最近 5 分钟的列表，点刷新可同步。'+copyHint);
 else feed();
}

const instructions={
 template:'发布当前画面的可编辑构图，包括人物、标注文字、光影和效果。可见文字也会公开。仅支持内置资源。请先去掉私人名牌、存档截图和外部图片。',
 pose:'只分享关节、镜头与手部参数，不包含玩家名、皮肤或物品文件。可从「我的动作」中选择已保存的动作。',
 character:'分享内置皮肤、装备、纹饰和手持微调。玩家名查询记录和私有 PNG 不会公开。',
 text:'选择当前画布的像素名牌或标题样式。文字可继续编辑，套用后是独立元素。',
 model:'选择带 elements 的 Java 版模型 JSON 和单张 PNG 图集，最多 96 个长方体、512 × 512 像素。支持各面的 UV 和旋转。请先合并多个贴图。',
 item:'正方形透明 PNG，建议 16 × 16，最大 128 × 128。可以当作可手持的立体物品或单独添加。',
 block:'正方形 PNG，最大 128 × 128。可作为独立方块使用，也可以替换已选站脚平台的所有表面。',
 texture:'Java 版装备贴图 PNG，64 × 32 或等比高清，最大 512 × 256。可分别套到四个盔甲部位。'
};
function publish(type='template',name='',supplied=null){
 if(!Object.hasOwn(W.types,type))type='template';
 const actor=A.actor(),selected=A.selected(),isArmy=A.selection==='army';
 const raw=type==='pose'&&isArmy?C.guardActor({...A.s.army,lookUp:0}):actor;
 const title=name||(type==='template'?A.s.name:type==='pose'?C.poseById[raw?.pose]?.name:type==='character'?actor?.name:type==='text'?C.byLabel[selected.obj?.id]?.name:'')||'';
 const nophoto=['pose','text','character','template'].includes(type);
 A.modal('投稿到创意工坊',`<div id="work-post" class="work-split">
  <section class="work-form scroll">
   <label class="atelier-label">投稿分类${select('publish-type',W.types,'投稿分类',type)}</label>
   <label class="atelier-label">作品名<input id="publish-name" maxlength="40" value="${esc(title)}" placeholder="为作品命名"></label>
   <label class="atelier-label">作品说明<input id="publish-desc" maxlength="120" placeholder="可选，描述适用的场景或使用方法"></label>
   ${nophoto?'':`<label class="atelier-label">PNG 贴图<input id="publish-image" type="file" accept=".png,image/png"></label>`}
   ${type==='model'?'<label class="atelier-label">Java 模型 JSON<input type="file" id="publish-json" accept=".json,application/json"></label>':''}
   <p class="work-prompt">${esc(instructions[type])}</p>
   <button class="wide" id="publish-build">${icon('image')}检查并预览</button>
   <div class="work-hint" id="publish-status" role="status"></div>
  </section>
  <section class="work-post-result">
   <div class="work-stage" id="publish-art">检查后显示要公开的内容</div>
   <div class="work-consent">
    <label class="atelier-check"><input type="checkbox" id="publish-check" disabled>我有权分享这件作品，并同意公开到 GitHub。</label>
    <p id="publish-hint">只在本机准备。打开 GitHub 后，请检查发布内容，登录并亲自提交。</p>
    <textarea id="publish-body" spellcheck="false" aria-label="投稿正文" rows="3" readonly hidden></textarea>
    <div class="work-line" id="publish-link"></div>
   </div>
  </section>
 </div>`,
 tool('publish-back','返回工坊')+'<span class="fill"></span><span class="atelier-help">发布后回到工坊点刷新。关闭 GitHub 原帖即可从公共列表撤下。</span>'+btn('close','取消'),980);
 const root=$('work-post'),art=$('publish-art'),msg=$('publish-status'),ready=$('publish-check'),out=$('publish-body'),hint=$('publish-hint'),
  submit=$('publish-link'),build=$('publish-build'),n=$('publish-name'),desc=$('publish-desc');
 let seq=0,share=null;
 const invalidate=()=>{
  seq++;share=null;ready.checked=false;ready.disabled=true;submit.replaceChildren();out.value='';out.hidden=true;msg.textContent='';
  art.textContent='检查后显示要公开的内容';hint.textContent='先检查预览，再决定是否公开。';build.disabled=false;
 };
 function controls(){
  if(!share||!ready.checked){submit.replaceChildren();out.hidden=true;return}
  out.hidden=!share.paste;
  submit.innerHTML=(share.paste?tool('publish-copy','复制投稿正文','copy'):'')+
   link('publish-github',share.href,share.paste?'去 GitHub 粘贴发布':'去 GitHub 确认发布',true);
  if($('publish-copy'))$('publish-copy').onclick=async e=>{
   const b=e.currentTarget;
   try{await navigator.clipboard.writeText(share.body);b.textContent='已复制正文'}
   catch{out.focus();out.select();b.textContent='请按 Ctrl+C 复制'}
  };
 }
 const form=async()=>{
  const mine=++seq;
  build.disabled=true;msg.classList.remove('error');msg.textContent='检查并绘制预览…';
  try{
   const name=W.clean(n.value);
   if(!name)throw Error('请先填写作品名。');
   let data=supplied;
   if(!data){
    if(type==='template')data=A.s;
    else if(type==='text'){
     if(selected.kind!=='label')throw Error('请在画布选中一个像素文字或标题。');
     data=selected.obj;
    }else if(type==='pose'||type==='character'){
     if(!raw)throw Error('请先在封面中添加人物。');
     data=type==='pose'?C.capturePose(raw,name):C.publicCharacter(C.captureCharacter(raw,name));
    }else{
     const im=$('publish-image')?.files[0],json=$('publish-json')?.files[0];
     if(!im)throw Error('请选择 PNG 贴图。');
     data={png:await W.readPng(im,type)};
     if(type==='model'){
      if(!json||json.size>512*1024)throw Error('请选择 512 KB 以内的 Java 模型 JSON。');
      let obj;
      try{obj=JSON.parse(await json.text())}catch{throw Error('无法解析模型 JSON。')}
      data.cuboids=C.javaGeometry(obj);
     }
    }
   }
   if(seq!==mine||!root.isConnected)return;
   const q=W.create(type,name,desc.value,data);
   const im=await W.preview(q);
   if(seq!==mine||!root.isConnected)return;
   append(art,im,type);
   share=W.share(q);out.value=share.body;ready.disabled=false;
   hint.textContent=share.paste?'内容较长。请复制正文，在 GitHub 新建页面的正文框粘贴，登录后确认提交。':'打开 GitHub 将预填标题和正文。登录后请确认提交。';
   msg.textContent='已检查 · '+W.types[type]+' · '+share.body.length.toLocaleString()+' 字符。';
   controls();
  }catch(e){
   if(seq===mine){msg.textContent=e.message;msg.classList.add('error');art.textContent='请按提示调整再检查。'}
  }finally{if(root.isConnected&&seq===mine)build.disabled=false}
 };
 $('publish-type').onchange=e=>publish(e.target.value);
 $('publish-back').onclick=()=>show();
 for(const input of root.querySelectorAll('.work-form input'))input.oninput=invalidate;
 ready.onchange=controls;build.onclick=form;
 if(nophoto&&title)form();
}
A.workshopPublish=publish;
A.workshopActions={workshop:()=>show(),'publish-template':()=>publish('template'),'publish-letter':()=>publish('text')};
})();
