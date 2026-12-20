(function(){
if(window.__mwTabs)return;window.__mwTabs=true;
// ============ Mineways 标签页会话持久化 ============
// 内核的「标签页」就是 ModelProject.all 里的多个项目实例（点 + 号可多开）。
// 这里把每个标签页的项目快照写到 exports/tabs/<uuid>.bbmodel，并记录顺序与选中项；
// 冷启动时逐个还原（Codecs.project.load 本身就会新建一个标签页），最后选回上次那个。
//
// 保存策略：
//   · 编辑过程中：只保存「当前标签」到它自己的文件（20s 防抖），不切页、不闪屏；
//   · 退后台 / 页面隐藏 / 暂停 / 手动：遍历全部标签逐个保存（此时用户看不到切页）＋写会话索引；
//   · 一句 code 都没打开过时不写会话，避免把上次的会话覆盖成空。

var ROOT='tabs';
var SESSION=ROOT+'/session.json';
var DEBOUNCE=20000;
var MAX_TAB_BYTES=6*1024*1024;   // 单个标签页超过 6MB 不存（避免写盘过久）
var MAX_AUTO_CUBES=6000;         // 元素超过此数的自动快照直接跳过（手动保存不受限）
var MAX_RESTORE=6;               // 最多还原 6 个标签页
var AUTO_KEY='mw_tabs_auto';

var state={sawTab:false,restored:false,dirty:false,timer:null,busy:false,lastSave:0,lastReason:'',panel:null};

function log(){try{console.log.apply(console,['[MW-TABS]'].concat([].slice.call(arguments)));}catch(e){}}

// ---------- 基础 IO（与作品库同一套回退逻辑） ----------
function b64enc(s){
  var b=new TextEncoder().encode(s), out='', CH=8192;
  for(var i=0;i<b.length;i+=CH) out+=String.fromCharCode.apply(null,b.subarray(i,i+CH));
  return btoa(out);
}
function b64dec(s){
  try{
    var bin=atob(s), u=new Uint8Array(bin.length);
    for(var i=0;i<bin.length;i++) u[i]=bin.charCodeAt(i);
    return new TextDecoder('utf-8').decode(u);
  }catch(e){ return ''; }
}
function fs(){ var f=window.MinewaysFS; return (f&&typeof f.readText==='function')?f:null; }
function readText(p){
  try{ var f=fs(); if(f) return f.readText(p); }catch(e){}
  try{
    var B=window.BBAndroid; if(!B||typeof B.readFile!=='function') return null;
    var r=B.readFile(p);
    if(r==null||String(r).indexOf('ERR:')===0) return null;
    return b64dec(r);
  }catch(e){ return null; }
}
function writeText(p,s){
  try{ var f=fs(); if(f){ f.writeText(p,s); return true; } }catch(e){}
  try{
    var B=window.BBAndroid; if(!B||typeof B.writeFile!=='function') return false;
    B.writeFile(p,b64enc(s)); return true;
  }catch(e){ return false; }
}
function removeFile(p){
  try{ var f=fs(); if(f&&f.remove){ f.remove(p); return true; } }catch(e){}
  try{ var B=window.BBAndroid; if(B&&B.delete){ B.delete(p); return true; } }catch(e){}
  return false;
}
function ensureDir(p){
  try{ var f=fs(); if(f&&f.mkdir){ f.mkdir(p); return; } }catch(e){}
  try{ var B=window.BBAndroid; if(B&&B.mkdir) B.mkdir(p); }catch(e){}
}
function listDir(p){
  try{
    var B=window.BBAndroid; if(!B||typeof B.listFiles!=='function') return [];
    var raw=B.listFiles(p);
    if(!raw||String(raw).indexOf('ERR:')===0) return [];
    return JSON.parse(raw)||[];
  }catch(e){ return []; }
}

// ---------- 会话 ----------
function readSession(){
  var raw=readText(SESSION);
  if(!raw) return null;
  try{ var s=JSON.parse(raw); return (s&&s.items instanceof Array)?s:null; }catch(e){ return null; }
}
function tabName(p){
  try{ if(p&&p.name&&String(p.name).length) return String(p.name); }catch(e){}
  return '未命名';
}
function tabFormat(p){
  try{ if(p&&p.format&&p.format.id) return p.format.id; }catch(e){}
  return 'free';
}
function allTabs(){
  try{ return (window.ModelProject&&ModelProject.all)||[]; }catch(e){ return []; }
}
function currentTab(){
  try{ return window.Project||null; }catch(e){ return null; }
}

// 编译当前标签。
// 注意：compile 本身会派发 save_project 事件；若这里不加防重入，save_project 钩子回调
// saveCurrent → compile → save_project → … 会无限递归，UI 线程被灌满（大模型表现为持续卡死）。
// 另外 history:true 会把整个 Undo 栈序列化，模型越大越昂贵 —— 只在小项目上带，大项目不带。
var compiling=false;
function compileCurrent(){
  if(compiling) return null;      // 重入直接放弃，不抛错
  compiling=true;
  try{
    var big=false;
    try{ big=!!(window.Outliner&&Outliner.elements&&Outliner.elements.length>400); }catch(e){}
    return Codecs.project.compile({raw:false, history:!big});
  }catch(e){ log('compile fail',e); }
  finally{ compiling=false; }
  return null;
}

// 遍历全部标签：只在调用者不可见时用（会切页）
function captureAll(){
  var all=allTabs();
  if(!all.length) return [];
  var cur=currentTab(), out=[];
  for(var i=0;i<all.length;i++){
    var p=all[i];
    try{
      if(p!==cur&&p.select) p.select();
      var json=compileCurrent();
      if(!json) continue;
      if(json.length>MAX_TAB_BYTES){ log('skip too large',tabName(p),json.length); continue; }
      out.push({uuid:p.uuid,name:tabName(p),format:tabFormat(p),json:json,bytes:json.length});
    }catch(e){ log('capture fail',e); }
  }
  try{ if(cur&&cur.select) cur.select(); }catch(e){}
  return out;
}

function writeSession(items,activeUuid){
  ensureDir(ROOT);
  var activeIdx=0;
  for(var i=0;i<items.length;i++){ if(items[i].uuid===activeUuid){ activeIdx=i; break; } }
  var payload={
    version:1, time:Date.now(), active:activeIdx,
    items:items.map(function(it){ return {uuid:it.uuid,name:it.name,format:it.format,bytes:it.bytes}; })
  };
  // 先写数据文件，再写索引：索引最后落，避免索引指向还没写完的文件
  var keep={};
  for(var j=0;j<items.length;j++){
    var it=items[j];
    var p=ROOT+'/'+it.uuid+'.bbmodel';
    if(writeText(p,it.json)) keep[it.uuid+'.bbmodel']=1;
  }
  var ok=writeText(SESSION,JSON.stringify(payload));
  // 清理已经不在会话里的旧文件
  try{
    listDir(ROOT).forEach(function(k){
      if(k.dir) return;
      if(k.name==='session.json') return;
      if(!keep[k.name]) removeFile(ROOT+'/'+k.name);
    });
  }catch(e){}
  return ok;
}

// 只保存当前标签（不切页），索引里的其它条目保持不变
function saveCurrent(reason){
  if(state.saving) return false;
  state.saving=true;
  try{ return saveCurrentInner(reason); } finally { state.saving=false; }
}
function saveCurrentInner(reason){
  var cur=currentTab();
  if(!cur) return false;
  var json=compileCurrent();
  if(!json) return false;
  if(json.length>MAX_TAB_BYTES){ log('skip current too large'); return false; }
  ensureDir(ROOT);
  if(!writeText(ROOT+'/'+cur.uuid+'.bbmodel',json)) return false;
  var s=readSession()||{version:1,time:0,active:0,items:[]};
  var found=false;
  for(var i=0;i<s.items.length;i++){
    if(s.items[i].uuid===cur.uuid){
      s.items[i].name=tabName(cur); s.items[i].format=tabFormat(cur); s.items[i].bytes=json.length;
      s.active=i; found=true; break;
    }
  }
  if(!found){
    s.items.push({uuid:cur.uuid,name:tabName(cur),format:tabFormat(cur),bytes:json.length});
    s.active=s.items.length-1;
  }
  s.time=Date.now();
  writeText(SESSION,JSON.stringify(s));
  state.lastSave=performance.now(); state.lastReason=reason||'current';
  log('save current',tabName(cur),json.length,state.lastReason);
  return true;
}

// 保存全部标签（会切页，只在隐藏/暂停/手动时调用）
function saveAll(reason){
  if(state.busy) return false;
  state.busy=true;
  try{
    var all=allTabs();
    if(!all.length){
      // 本会话开过标签才会写空会话（表示「用户确实都关了」）
      if(state.sawTab){ ensureDir(ROOT); writeText(SESSION,JSON.stringify({version:1,time:Date.now(),active:0,items:[]})); }
      return true;
    }
    state.sawTab=true;
    var cur=currentTab();
    var items=captureAll();
    if(!items.length) return false;
    var ok=writeSession(items,cur?cur.uuid:null);
    state.lastSave=performance.now(); state.lastReason=reason||'all';
    log('save all tabs='+items.length+' active='+(cur?tabName(cur):'-')+' reason='+state.lastReason);
    return ok;
  }finally{ state.busy=false; }
}

// ---------- 还原 ----------
function restore(opts){
  opts=opts||{};
  if(state.restored&&!opts.force) return false;
  var s=readSession();
  if(!s||!s.items.length){
    state.restored=true;
    if(opts.verbose){ try{ Blockbench.showQuickMessage('没有可恢复的标签页','info'); }catch(e){} }
    return false;
  }
  // 已经有项目在打开时不要抢（例如用户从外部打开了某个模型）
  if(!opts.force&&allTabs().length>0){ state.restored=true; return false; }

  state.restored=true;
  var restored=0, skipped=0;
  var limit=Math.min(s.items.length,MAX_RESTORE);
  for(var i=0;i<limit;i++){
    var it=s.items[i];
    try{
      var raw=readText(ROOT+'/'+it.uuid+'.bbmodel');
      if(!raw){ skipped++; continue; }
      var data=JSON.parse(raw);
      if(!data||!data.meta){ skipped++; continue; }
      Codecs.project.load(data,{path:ROOT+'/'+it.uuid+'.bbmodel'});
      try{ if(window.Project) Project.name=it.name||Project.name; }catch(e){}
      restored++;
    }catch(e){ log('restore fail',it.uuid,e); skipped++; }
  }
  if(!restored){
    if(opts.verbose){ try{ Blockbench.showQuickMessage('标签页文件缺失，无法恢复','warn'); }catch(e){} }
    return false;
  }
  // 选回上次停留的那个标签
  try{
    var all=allTabs();
    var idx=Math.max(0,Math.min(s.active|0,all.length-1));
    if(all[idx]&&all[idx].select) all[idx].select();
  }catch(e){}
  state.sawTab=true;
  log('restored tabs='+restored+' skipped='+skipped);
  if(opts.verbose){ try{ Blockbench.showQuickMessage('已恢复 '+restored+' 个标签页','success'); }catch(e){} }
  return true;
}

function clearSession(){
  ensureDir(ROOT);
  listDir(ROOT).forEach(function(k){
    if(!k.dir) removeFile(ROOT+'/'+k.name);
  });
  writeText(SESSION,JSON.stringify({version:1,time:Date.now(),active:0,items:[]}));
  try{ Blockbench.showQuickMessage('标签页会话已清除','success'); }catch(e){}
}

// ---------- 自动保存调度 ----------
function markDirty(){
  state.sawTab=true;
  state.dirty=true;
  if(state.timer) clearTimeout(state.timer);
  state.timer=setTimeout(function(){
    state.timer=null;
    if(!state.dirty) return;
    state.dirty=false;
    if(document.hidden) return;       // 隐藏时由 hide 钩子整会话保存
    try{
      if(window.Outliner&&Outliner.elements&&Outliner.elements.length>MAX_AUTO_CUBES){
        log('skip large auto snapshot', Outliner.elements.length);
        return;
      }
    }catch(e){}
    saveCurrent('debounce');
  },DEBOUNCE);
}

function hookEvents(){
  try{
    Blockbench.on('setup_project',function(){ state.sawTab=true; markDirty(); });
    Blockbench.on('finished_edit',markDirty);
    Blockbench.on('undo',markDirty);
    Blockbench.on('redo',markDirty);
    Blockbench.on('add_element',markDirty);
    Blockbench.on('remove_element',markDirty);
  }catch(e){}
  // 不再监听 save_project：Codecs.project.compile 每次都会派发该事件，
  // 在这里编译会把 save_project 变成循环触发器。用户保存的会话刷新由 markDirty 防抖覆盖。
  try{
    Blockbench.on('select_project',function(){
      state.sawTab=true;
      // 切换标签 = 离开旧标签，防抖保存当前（不切页，保存的是新选中的那个）
      markDirty();
    });
  }catch(e){}
  try{
    Blockbench.on('close_project',function(){
      state.sawTab=true;
      if(state.timer) clearTimeout(state.timer);
      state.timer=setTimeout(function(){ state.timer=null; saveAll('close'); },1200);
    });
  }catch(e){}
  // 退后台 / 页面隐藏 / 关闭：整会话保存（用户这时看不到切页）
  document.addEventListener('visibilitychange',function(){
    if(document.hidden) saveAll('hidden');
    else{ state.restored=true; }
  },false);
  window.addEventListener('pagehide',function(){ saveAll('pagehide'); },false);
}

function autoOn(){
  try{ return localStorage.getItem(AUTO_KEY)!=='0'; }catch(e){ return true; }
}

function start(){
  if(!window.Blockbench||!window.ModelProject||!window.Codecs) return false;
  hookEvents();
  if(allTabs().length) state.sawTab=true;
  if(autoOn()){
    // 等启动屏/内核都稳定下来再还原，避免和内核自己的初始化抢
    setTimeout(function(){
      try{ restore({}); }catch(e){ log('auto restore fail',e); }
    },1200);
  }else{
    state.restored=true;
  }
  registerActions();
  log('ready auto='+autoOn());
  return true;
}

// ---------- 会话列表面板（搜索 / 单个恢复） ----------
var PANEL_CSS=[
  '#mw_tabs_panel{position:fixed;z-index:2147483003;width:min(520px,94vw);max-height:76vh;display:flex;flex-direction:column;',
  'background:var(--color-background,#232629);border:1px solid var(--color-border,#444);border-radius:8px;',
  'box-shadow:0 14px 44px rgba(0,0,0,.58);font:12px/1.5 system-ui,sans-serif;color:var(--color-text,#eaeaea);}',
  '#mw_tabs_panel .top{display:flex;align-items:center;gap:8px;padding:10px 12px;border-bottom:1px solid var(--color-border,#444);}',
  '#mw_tabs_panel .top b{font-size:13px;flex:none;}',
  '#mw_tabs_panel .top .sub{flex:1;color:var(--color-subtle,#8d949c);font-size:11px;}',
  '#mw_tabs_panel .top .x{cursor:pointer;padding:2px 7px;color:var(--color-subtle,#8d949c);}',
  '#mw_tabs_panel .find{padding:8px 12px;border-bottom:1px solid var(--color-border,#444);}',
  '#mw_tabs_panel .find input{width:100%;box-sizing:border-box;background:var(--color-background,#1a1c1f);',
  'border:1px solid var(--color-border,#444);border-radius:5px;color:var(--color-text,#eaeaea);padding:6px 8px;font-size:12px;}',
  '#mw_tabs_panel .body{flex:1;overflow:auto;padding:4px 0;min-height:120px;}',
  '#mw_tabs_panel .row{display:flex;align-items:center;gap:8px;padding:8px 12px;border-bottom:1px solid rgba(255,255,255,.05);}',
  '#mw_tabs_panel .row .nm{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;}',
  '#mw_tabs_panel .row .mt{color:var(--color-subtle,#8d949c);font-size:11px;flex:none;}',
  '#mw_tabs_panel button{background:var(--color-button,#3a3f45);color:var(--color-text,#eaeaea);',
  'border:1px solid var(--color-border,#444);border-radius:5px;padding:4px 8px;font-size:11px;cursor:pointer;}',
  '#mw_tabs_panel .empty{padding:24px 12px;text-align:center;color:var(--color-subtle,#8d949c);}'
].join('');

function panelRoot(){
  if(state.panel) return state.panel;
  var st=document.createElement('style'); st.textContent=PANEL_CSS; document.head.appendChild(st);
  var root=document.createElement('div'); root.id='mw_tabs_panel'; root.style.display='none';
  root.innerHTML='<div class=top><b>标签页会话</b><span class=sub>本地保存 · 可搜索</span><span class=x>✕</span></div>'
    +'<div class=find><input type=search placeholder="搜索标签页名称…"></div>'
    +'<div class=body></div>';
  document.body.appendChild(root);
  root.querySelector('.x').onclick=function(){ root.style.display='none'; };
  root.querySelector('.find input').addEventListener('input',renderPanel);
  root.querySelector('.body').addEventListener('click',function(ev){
    var b=ev.target.closest('button'); if(!b) return;
    var row=b.closest('.row'); if(!row) return;
    var uuid=row.getAttribute('data-uuid');
    restoreOne(uuid);
  });
  state.panel=root;
  return root;
}

function fmtBytes(n){
  if(!n) return '0 B';
  if(n<1048576) return (n/1024).toFixed(1)+' KB';
  return (n/1048576).toFixed(2)+' MB';
}

/** 只恢复会话里的某一个标签（不动其它已打开的页）。 */
function restoreOne(uuid){
  var raw=readText(ROOT+'/'+uuid+'.bbmodel');
  if(!raw){ try{Blockbench.showQuickMessage('这个标签页文件已丢失','error');}catch(e){} return; }
  try{
    var data=JSON.parse(raw);
    if(!data||!data.meta) throw new Error('bad');
    Codecs.project.load(data,{path:ROOT+'/'+uuid+'.bbmodel'});
    try{
      var s=readSession();
      if(s&&s.items instanceof Array){
        for(var i=0;i<s.items.length;i++) if(s.items[i].uuid===uuid){
          if(window.Project) Project.name=s.items[i].name||Project.name; break;
        }
      }
    }catch(e){}
    state.sawTab=true;
    if(state.panel) state.panel.style.display='none';
    try{Blockbench.showQuickMessage('已打开标签页','success');}catch(e){}
  }catch(e){ try{Blockbench.showQuickMessage('打不开这个标签页','error');}catch(e2){} }
}

function renderPanel(){
  var root=state.panel; if(!root) return;
  var body=root.querySelector('.body');
  var s=readSession();
  var items=(s&&s.items)||[];
  var q='';
  try{ q=(root.querySelector('.find input').value||'').trim().toLowerCase(); }catch(e){}
  if(q) items=items.filter(function(it){ return String(it.name||'').toLowerCase().indexOf(q)>=0; });
  if(!items.length){
    body.innerHTML='<div class=empty>'+(q?'没有匹配的标签页。':'还没有保存过标签页会话。')+'</div>';
    return;
  }
  body.innerHTML=items.map(function(it){
    var t='';
    try{ var d=new Date(s.time), p=function(x){return (x<10?'0':'')+x;}; t=p(d.getMonth()+1)+'-'+p(d.getDate())+' '+p(d.getHours())+':'+p(d.getMinutes()); }catch(e){}
    function esc(x){ return String(x).replace(/[&<>"']/g,function(c){return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c];}); }
    return '<div class=row data-uuid="'+esc(it.uuid)+'"><div class=nm>'+esc(it.name||'未命名')+'</div>'
      +'<div class=mt>'+fmtBytes(it.bytes)+' · '+t+'</div><button>打开</button></div>';
  }).join('');
}

function openPanel(){
  var root=panelRoot();
  root.style.display='flex';
  root.style.top='68px';
  root.style.left=Math.max(8,(window.innerWidth-520)/2)+'px';
  renderPanel();
}

// ---------- 原生 File 菜单入口 ----------
function registerActions(){
  try{
    if(window.BarItems&&BarItems.mw_tabs_restore) return;
    if(typeof window.Action!=='function'||!window.MenuBar) return;
    var a1=new Action('mw_tabs_restore',{
      name:'恢复上次标签页',
      icon:'restore',
      description:'把上次退出时打开的标签页重新载入。',
      click:function(){ restore({force:true,verbose:true}); }
    });
    MenuBar.addAction(a1,'file');
    var a2=new Action('mw_tabs_save',{
      name:'保存全部标签页',
      icon:'save',
      description:'立即把当前所有标签页写成会话文件。',
      click:function(){
        var ok=saveAll('manual');
        try{ Blockbench.showQuickMessage(ok?'标签页会话已保存':'保存失败','success'); }catch(e){}
      }
    });
    MenuBar.addAction(a2,'file');
    var a3=new Action('mw_tabs_list',{
      name:'标签页会话列表',
      icon:'tab',
      description:'列出上次保存的全部标签页，可按名称搜索并单独打开。',
      click:function(){ openPanel(); }
    });
    MenuBar.addAction(a3,'file');
  }catch(e){ log('actions fail',e); }
}

var tries=0;
(function wait(){
  if(start()) return;
  if(++tries<60) setTimeout(wait,500);
})();

window.MWTabs={
  openPanel:openPanel,
  saveNow:function(reason){ return saveAll(reason||'manual'); },
  saveCurrent:saveCurrent,
  restore:restore,
  clear:clearSession,
  setAuto:function(on){
    try{ localStorage.setItem(AUTO_KEY,on?'1':'0'); }catch(e){}
  },
  status:function(){
    var s=readSession();
    return {
      openTabs:allTabs().length,
      sawTab:state.sawTab, restored:state.restored, auto:autoOn(),
      sessionTabs:s?s.items.length:0,
      sessionTime:s?s.time:0,
      lastReason:state.lastReason
    };
  }
};
})();
