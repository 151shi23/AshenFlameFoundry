(function(){
if(window.__mwLibrary)return;window.__mwLibrary=true;
// ============ Mineways 本地作品库 ============
// 纯本地、零后端：快照写在应用私有 exports/library/ 下，索引也是本地 JSON。
// 保存 = 内核 Codecs.project.compile({raw:false}) 的完整项目 JSON；
// 打开 = 内核 Codecs.project.load(parsed,{path})，走原生加载链路（格式/贴图/大纲器全部复用）。
// 入口挂在原生 File 菜单里，不自造主界面。

var ROOT='library';
var INDEX=ROOT+'/index.json';
var MAX_ITEMS=200;
/** 每个作品保留的最近历史版本数（不含当前版本）。 */
var KEEP_VERSIONS=3;

var state={items:[],busy:false,panel:null,action:null,view:null};

function log(){try{console.log.apply(console,['[MW-LIB]'].concat([].slice.call(arguments)));}catch(e){}}
function bridge(){ return window.BBAndroid||null; }

// ---------- 文本读写（优先走 MinewaysFS，回退到裸桥 base64） ----------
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
    var B=bridge(); if(!B||typeof B.readFile!=='function') return null;
    var r=B.readFile(p);
    if(r==null||String(r).indexOf('ERR:')===0) return null;
    return b64dec(r);
  }catch(e){ return null; }
}
function writeText(p,s){
  try{ var f=fs(); if(f){ f.writeText(p,s); return true; } }catch(e){}
  try{
    var B=bridge(); if(!B||typeof B.writeFile!=='function') return false;
    B.writeFile(p,b64enc(s)); return true;
  }catch(e){ return false; }
}
function ensureDir(p){
  try{ var f=fs(); if(f&&f.mkdir){ f.mkdir(p); return; } }catch(e){}
  try{ var B=bridge(); if(B&&B.mkdir) B.mkdir(p); }catch(e){}
}
function removeFile(p){
  try{ var f=fs(); if(f&&f.remove){ f.remove(p); return true; } }catch(e){}
  try{ var B=bridge(); if(B&&B.delete){ B.delete(p); return true; } }catch(e){}
  return false;
}
function listDir(p){
  try{
    var B=bridge(); if(!B||typeof B.listFiles!=='function') return [];
    var raw=B.listFiles(p);
    if(!raw||String(raw).indexOf('ERR:')===0) return [];
    return JSON.parse(raw)||[];
  }catch(e){ return []; }
}

// ---------- 索引 ----------
function loadIndex(){
  var raw=readText(INDEX);
  var data=null;
  if(raw){ try{ data=JSON.parse(raw); }catch(e){ data=null; } }
  var items=(data&&data.items instanceof Array)?data.items:[];
  // 文件被外部删掉时同步剔除，避免列表里出现死条目
  var alive=listDir(ROOT).filter(function(k){ return k.dir===false; }).map(function(k){ return k.name; });
  if(alive.length){
    var set={}; alive.forEach(function(n){ set[n]=1; });
    items=items.filter(function(it){ return it&&it.file&&set[it.file]; });
  }
  items.sort(function(a,b){ return (b.time||0)-(a.time||0); });
  state.items=items;
  return items;
}
function saveIndex(){
  ensureDir(ROOT);
  var payload={version:1,items:state.items.slice(0,MAX_ITEMS)};
  return writeText(INDEX,JSON.stringify(payload,null,1));
}

// ---------- 快照 ----------
function safeName(s){
  return String(s||'').replace(/[\\/:*?"<>|\s]+/g,'_').replace(/^_+|_+$/g,'').slice(0,48)||'model';
}
function projectName(){
  try{ if(window.Project&&Project.name) return Project.name; }catch(e){}
  return '未命名';
}
function projectCubes(){
  try{ return (Outliner.elements||[]).filter(function(e){ return e&&e.type==='cube'; }).length; }catch(e){ return 0; }
}
/** 当前格式 id（bbmodel / bedrock / java_block / free …），只用于作品库列表展示。 */
function currentFormat(){
  try{ return (window.Project&&Project.format&&Project.format.id)||'free'; }catch(e){ return 'free'; }
}
/**
 * 当前项目的导出参数快照。内核 export_options 已经会随 compile 写进 .bbmodel，
 * 这里再单独存一份到索引里，好处是「不用打开作品就能在列表上看到上次用的格式/参数」。
 */
function exportOptions(){
  var out={};
  try{
    var po=(window.Project&&Project.export_options)||{};
    for(var k in po) if(Object.prototype.hasOwnProperty.call(po,k)) out[k]=po[k];
  }catch(e){}
  return out;
}

// 缩略图：在同一个任务里先 render 再 drawImage，避免 WebGL 缓冲被合成清空
function grabThumb(){
  try{
    var pv=(window.Preview&&Preview.all||[]).filter(function(p){ return p&&p.renderer&&p.canvas; })[0];
    if(!pv) return '';
    pv.render();
    var W=168,H=126;
    var c=document.createElement('canvas'); c.width=W; c.height=H;
    var ctx=c.getContext('2d');
    if(!ctx) return '';
    ctx.fillStyle='#1b1e22'; ctx.fillRect(0,0,W,H);
    var src=pv.canvas, sw=src.width||1, sh=src.height||1;
    var sc=Math.min(W/sw,H/sh), dw=sw*sc, dh=sh*sc;
    ctx.drawImage(src,(W-dw)/2,(H-dh)/2,dw,dh);
    var url=c.toDataURL('image/jpeg',0.5);
    return (url&&url.length<40000)?url:'';
  }catch(e){ return ''; }
}

function saveSnapshot(name){
  if(state.busy) return false;
  var json=null;
  // history:true 让内核把 Undo.history / history_index 一并写进项目 JSON，
  // load() 会读回 Undo.history（bundle.js: if(i.history&&(Undo.history=i.history.slice(),Undo.index=i.history_index))。
  // export_options 本来就在 compile 输出里，不需要额外开关 —— 这两样跟着快照走，
  // 回滚一个作品时连「上次的导出参数」和「撤销栈」一起回来。
  try{ json=Codecs.project.compile({raw:false,history:true}); }catch(e){ log('compile fail',e); }
  if(!json){ try{ Blockbench.showQuickMessage('当前项目无法导出快照','error'); }catch(e){} return false; }
  state.busy=true;
  try{
    ensureDir(ROOT);
    loadIndex();
    var stamp=Date.now();
    var base=safeName(name||projectName());
    var file=stamp+'_'+base+'.bbmodel';
    if(!writeText(ROOT+'/'+file,json)){ state.busy=false; return false; }
    // 同名作品：把之前的当前版本挪进 versions，最多留 KEEP_VERSIONS 份。
    // 文件名就是历史记录的身份，删除版本 = 删文件，不需要额外的版本目录。
    var prior=state.items.filter(function(it){ return it&&it.name===(name||projectName()); });
    var versions=[];
    prior.forEach(function(p){
      (p.versions||[]).forEach(function(v){ versions.push(v); });
      versions.push({file:p.file,name:p.name,time:p.time,bytes:p.bytes,cubes:p.cubes,thumb:p.thumb,format:p.format,exportOpts:p.exportOpts});
    });
    versions.sort(function(a,b){ return (b.time||0)-(a.time||0); });
    var drop=versions.slice(KEEP_VERSIONS);
    versions=versions.slice(0,KEEP_VERSIONS);
    drop.forEach(function(v){ if(v.file) removeFile(ROOT+'/'+v.file); });
    var entry={
      file:file, name:(name||projectName()),
      time:stamp, bytes:json.length, cubes:projectCubes(), thumb:grabThumb(),
      format:currentFormat(), exportOpts:exportOptions(), versions:versions
    };
    state.items.unshift(entry);
    if(state.items.length>MAX_ITEMS) state.items=state.items.slice(0,MAX_ITEMS);
    saveIndex();
    log('saved',file,json.length);
    try{ Blockbench.showQuickMessage('已保存快照：'+entry.name,'success'); }catch(e){}
    render();
    return true;
  }finally{ state.busy=false; }
}

function openSnapshot(entry,keepPanel){
  var raw=readText(ROOT+'/'+entry.file);
  if(!raw){ try{ Blockbench.showQuickMessage('快照文件丢失','error'); }catch(e){} return false; }
  var data=null;
  try{ data=JSON.parse(raw); }catch(e){}
  if(!data||!data.meta){ try{ Blockbench.showQuickMessage('快照已损坏','error'); }catch(e){} return false; }
  try{
    Codecs.project.load(data,{path:ROOT+'/'+entry.file});
    // 内核用文件路径推导项目名，这里改回快照里记的用户命名
    try{ if(entry.name&&window.Project) Project.name=entry.name; }catch(e){}
    if(keepPanel){ state.view=null; render(); }else{ close(); }
    return true;
  }catch(e){
    log('open fail',e);
    try{ Blockbench.showQuickMessage('打开失败：'+e.message,'error'); }catch(err){}
    return false;
  }
}

/**
 * 回滚到某个历史版本：语义是「把这个版本载入编辑器」，不删当前版本、不删其它历史。
 * 用户确认后点「保存当前」即可生成新的当前版本 —— 万一回滚错了，原版本还在历史里。
 */
function rollback(entry){
  var ok=true;
  try{ ok=window.confirm('把「'+entry.name+'」的这个旧版本载入？当前版本会保留在历史里。'); }catch(e){ ok=true; }
  if(!ok) return;
  if(openSnapshot(entry,true)){
    try{ Blockbench.showQuickMessage('已载入历史版本，确认后点「保存当前」生效','success'); }catch(e){}
  }
}

function deleteSnapshot(entry){
  var ok=true;
  try{ ok=window.confirm('删除快照「'+entry.name+'」？此操作不可撤销。'); }catch(e){ ok=true; }
  if(!ok) return false;
  removeFile(ROOT+'/'+entry.file);
  (entry.versions||[]).forEach(function(v){ if(v.file) removeFile(ROOT+'/'+v.file); });
  state.items=state.items.filter(function(it){ return it.file!==entry.file; });
  saveIndex();
  render();
  return true;
}

function shareSnapshot(entry){
  var f=window.MinewaysFS;
  try{
    if(f&&typeof f.shareFile==='function'){ f.shareFile(ROOT+'/'+entry.file); return; }
  }catch(e){}
  try{ Blockbench.showQuickMessage('分享不可用（缺少文件桥）','error'); }catch(e){}
}

// 从手机任意位置导入一个 .bbmodel 进作品库
function importSnapshot(){
  var f=window.MinewaysFS;
  try{
    if(!f||typeof f.pickFile!=='function') return;
    Promise.resolve(f.pickFile()).then(function(rel){
      if(!rel||String(rel).indexOf('ERR:')===0) return;
      var raw=readText(rel);
      if(!raw) return;
      var data=null; try{ data=JSON.parse(raw); }catch(e){}
      if(!data||!data.meta) { try{Blockbench.showQuickMessage('不是有效的模型文件','error');}catch(e){} return; }
      ensureDir(ROOT);
      loadIndex();
      var stamp=Date.now();
      var base=safeName(data.name||'imported');
      var file=stamp+'_'+base+'.bbmodel';
      writeText(ROOT+'/'+file,raw);
      state.items.unshift({
        file:file, name:String(data.name||base), time:stamp, bytes:raw.length,
        cubes:(data.elements||[]).filter(function(e){return e&&(e.type==='cube'||!e.type);}).length,
        thumb:''
      });
      saveIndex(); render();
    }).catch(function(){});
  }catch(e){}
}

// ---------- 面板 ----------
var CSS=[
  '#mw_lib_panel{position:fixed;z-index:2147483003;width:min(560px,94vw);max-height:78vh;display:flex;flex-direction:column;',
  'background:var(--color-background,#232629);border:1px solid var(--color-border,#444);border-radius:8px;',
  'box-shadow:0 14px 44px rgba(0,0,0,.58);font:12px/1.5 system-ui,sans-serif;color:var(--color-text,#eaeaea);}',
  '#mw_lib_panel .top{display:flex;align-items:center;gap:8px;padding:10px 12px;border-bottom:1px solid var(--color-border,#444);}',
  '#mw_lib_panel .top b{font-size:13px;flex:none;}',
  '#mw_lib_panel .top .sub{flex:1;color:var(--color-subtle,#8d949c);font-size:11px;}',
  '#mw_lib_panel .top .x{cursor:pointer;padding:2px 7px;border-radius:4px;color:var(--color-subtle,#8d949c);}',
  '#mw_lib_panel .top .x:hover{background:var(--color-hover,#3a3f45);color:var(--color-text,#eaeaea);}',
  '#mw_lib_panel .savebar{display:flex;gap:6px;padding:9px 12px;border-bottom:1px solid var(--color-border,#444);}',
  '#mw_lib_panel .savebar input{flex:1;min-width:0;background:var(--color-background,#1a1c1f);border:1px solid var(--color-border,#444);',
  'border-radius:5px;color:var(--color-text,#eaeaea);padding:6px 8px;font-size:12px;}',
  '#mw_lib_panel .filterbar{display:flex;align-items:center;gap:6px;padding:6px 12px;border-bottom:1px solid var(--color-border,#444);}',
  '#mw_lib_panel .filterbar input{flex:1;min-width:0;background:var(--color-background,#1a1c1f);border:1px solid var(--color-border,#444);',
  'border-radius:5px;color:var(--color-text,#eaeaea);padding:6px 8px;font-size:12px;}',
  '#mw_lib_panel .filterbar .clr{cursor:pointer;color:var(--color-subtle,#8d949c);font-size:11px;flex:none;}',
  '#mw_lib_panel button{background:var(--color-button,#3a3f45);color:var(--color-text,#eaeaea);border:1px solid var(--color-border,#444);',
  'border-radius:5px;padding:6px 10px;font-size:12px;cursor:pointer;white-space:nowrap;}',
  '#mw_lib_panel button:hover{background:var(--color-hover,#4a5058);}',
  '#mw_lib_panel button.primary{background:var(--color-accent,#2f6bff);border-color:transparent;color:#fff;}',
  '#mw_lib_panel .body{flex:1;overflow:auto;padding:4px 0;min-height:140px;}',
  '#mw_lib_panel .row{display:flex;align-items:center;gap:10px;padding:8px 12px;border-bottom:1px solid rgba(255,255,255,.05);}',
  '#mw_lib_panel .row:hover{background:var(--color-hover,#3a3f45);}',
  '#mw_lib_panel .th{width:56px;height:42px;flex:none;border-radius:4px;object-fit:cover;background:#15181b;display:block;}',
  '#mw_lib_panel .meta{flex:1;min-width:0;}',
  '#mw_lib_panel .nm{overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-weight:600;}',
  '#mw_lib_panel .sub2{color:var(--color-subtle,#8d949c);font-size:11px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;}',
  '#mw_lib_panel .acts{display:flex;gap:4px;flex:none;}',
  '#mw_lib_panel .acts button{padding:4px 8px;font-size:11px;}',
  '#mw_lib_panel .acts button.hist{color:var(--color-accent,#8ab4ff);}',
  '#mw_lib_panel .histbar{display:none;align-items:center;gap:8px;padding:6px 12px;',
  'border-bottom:1px solid var(--color-border,#444);background:rgba(138,180,255,.08);font-size:11px;}',
  '#mw_lib_panel .histbar .back{cursor:pointer;color:var(--color-accent,#8ab4ff);flex:none;}',
  '#mw_lib_panel .histbar .t{flex:1;color:var(--color-subtle,#8d949c);}',
  '#mw_lib_panel .empty{padding:28px 12px;text-align:center;color:var(--color-subtle,#8d949c);}',
  '#mw_lib_panel .foot{padding:8px 12px;border-top:1px solid var(--color-border,#444);color:var(--color-subtle,#8d949c);font-size:11px;}'
].join('');

function fmtSize(n){
  if(!n) return '0 B';
  if(n<1024) return n+' B';
  if(n<1048576) return (n/1024).toFixed(1)+' KB';
  return (n/1048576).toFixed(2)+' MB';
}
function fmtTime(t){
  try{
    var d=new Date(t), p=function(x){ return (x<10?'0':'')+x; };
    return d.getFullYear()+'-'+p(d.getMonth()+1)+'-'+p(d.getDate())+' '+p(d.getHours())+':'+p(d.getMinutes());
  }catch(e){ return ''; }
}

function ensurePanel(){
  if(state.panel) return state.panel;
  var st=document.createElement('style');
  st.id='mw_lib_style';
  st.textContent=CSS;
  document.head.appendChild(st);

  var root=document.createElement('div');
  root.id='mw_lib_panel';
  root.style.display='none';
  root.innerHTML=
    '<div class=top><b>作品库</b><span class=sub>本地快照 · 无需联网</span><div class=x title=关闭>✕</div></div>'
    +'<div class=savebar><input id=mw_lib_name placeholder="快照名称（默认用项目名）">'
    +'<button id=mw_lib_save class=primary>保存当前</button>'
    +'<button id=mw_lib_import>导入文件</button></div>'
    +'<div class=filterbar><input id=mw_lib_filter type=search placeholder="搜索作品名…">'
    +'<span class=clr id=mw_lib_filter_clr>清除</span></div>'
    +'<div class=histbar><span class=back>← 返回作品</span><span class=t></span></div>'
    +'<div class=body id=mw_lib_body></div>'
    +'<div class=foot></div>';
  document.body.appendChild(root);
  state.panel=root;

  var filter=root.querySelector('#mw_lib_filter');
  filter.addEventListener('input',render);
  root.querySelector('#mw_lib_filter_clr').onclick=function(){ filter.value=''; render(); };
  root.querySelector('.histbar .back').onclick=function(){ state.view=null; render(); };
  root.querySelector('.x').onclick=close;
  root.querySelector('#mw_lib_save').onclick=function(){
    var inp=root.querySelector('#mw_lib_name');
    var v=(inp.value||'').trim();
    if(saveSnapshot(v||projectName())) inp.value='';
  };
  root.querySelector('#mw_lib_import').onclick=importSnapshot;
  root.querySelector('#mw_lib_body').addEventListener('click',function(ev){
    var btn=ev.target.closest('button');
    if(!btn) return;
    var row=btn.closest('.row'); if(!row) return;
    var file=row.getAttribute('data-file');
    var entry=null;
    if(state.view){
      var owner=state.items.filter(function(it){ return it.file===state.view; })[0];
      entry=(owner&&owner.versions||[]).filter(function(v){ return v.file===file; })[0];
    }else{
      entry=state.items.filter(function(it){ return it.file===file; })[0];
    }
    if(!entry) return;
    var act=btn.getAttribute('data-act');
    if(act==='open') openSnapshot(entry);
    else if(act==='share') shareSnapshot(entry);
    else if(act==='del') deleteSnapshot(entry);
    else if(act==='hist'){ state.view=entry.file; render(); }
    else if(act==='rollback') rollback(entry);
  });
  document.addEventListener('pointerdown',function(ev){
    if(root.style.display==='none') return;
    if(root.contains(ev.target)) return;
    if(ev.target.closest&&ev.target.closest('#mw_lib_panel')) return;
    close();
  },true);
  return root;
}

function render(){
  var root=state.panel; if(!root) return;
  var body=root.querySelector('#mw_lib_body');
  var bar=root.querySelector('.histbar');
  loadIndex();
  // 历史视图：列出某个作品保留的前 N 个版本，点「回到这里」= 把该版本载入编辑器，
  // 用户可以再点「保存当前」生成一个新的当前版本（旧版本仍留在历史里）。
  if(state.view){
    var owner=state.items.filter(function(it){ return it.file===state.view; })[0];
    bar.style.display='flex';
    bar.querySelector('.t').textContent=(owner?owner.name:'')+' · 最近 '+KEEP_VERSIONS+' 个历史版本';
    if(!owner||!(owner.versions||[]).length){
      body.innerHTML='<div class=empty>这个作品还没有历史版本。</div>';
      return;
    }
    body.innerHTML=owner.versions.map(function(v){
      var th=v.thumb? '<img class=th src="'+v.thumb+'" alt="">':'<img class=th alt="" style="opacity:.35">';
      return '<div class=row data-file="'+escapeHtml(v.file)+'">'+th
        +'<div class=meta><div class=nm>'+fmtTime(v.time)+'</div>'
        +'<div class=sub2>'+(v.cubes||0)+' 方块 · '+fmtSize(v.bytes)+(v.format?' · '+escapeHtml(v.format):'')+'</div></div>'
        +'<div class=acts><button data-act=rollback>回到这里</button></div></div>';
    }).join('');
    return;
  }
  bar.style.display='none';
  var q='';
  try{ q=(root.querySelector('#mw_lib_filter').value||'').trim().toLowerCase(); }catch(e){}
  var list=q? state.items.filter(function(it){ return String(it.name||'').toLowerCase().indexOf(q)>=0; }) : state.items;
  if(!state.items.length){
    body.innerHTML='<div class=empty>还没有快照。点「保存当前」把当前模型存进本地作品库。</div>';
  }else if(!list.length){
    body.innerHTML='<div class=empty>没有匹配「'+escapeHtml(q)+'」的作品。</div>';
  }else{
    body.innerHTML=list.map(function(it){
      var th=it.thumb? '<img class=th src="'+it.thumb+'" alt="">'
                     : '<img class=th alt="" style="opacity:.35">';
      return '<div class=row data-file="'+it.file+'">'+th
        +'<div class=meta><div class=nm>'+escapeHtml(it.name||'未命名')+'</div>'
        +'<div class=sub2>'+fmtTime(it.time)+' · '+(it.cubes||0)+' 方块 · '+fmtSize(it.bytes)
        +(it.format?' · '+escapeHtml(it.format):'')
        +(it.exportOpts&&Object.keys(it.exportOpts).length?' · 含导出参数':'')+'</div></div>'
        +'<div class=acts>'
        +'<button data-act=open>打开</button>'
        +((it.versions&&it.versions.length)?'<button data-act=hist class=hist>历史('+it.versions.length+')</button>':'')
        +'<button data-act=share>分享</button>'
        +'<button data-act=del>删除</button>'
        +'</div></div>';
    }).join('');
  }
  var foot=root.querySelector('.foot');
  try{
    var rp=bridge()&&bridge().rootPath? bridge().rootPath():'';
    foot.textContent='共 '+state.items.length+' 个快照 · 存放于 '+((rp? rp+'/':'')+ROOT+'/');
  }catch(e){ foot.textContent='共 '+state.items.length+' 个快照'; }
}

function escapeHtml(s){
  return String(s).replace(/[&<>"']/g,function(c){
    return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c];
  });
}

function open(){
  var root=ensurePanel();
  root.style.display='flex';
  root.style.top='68px';
  root.style.left=Math.max(8,(window.innerWidth-560)/2)+'px';
  render();
  var inp=root.querySelector('#mw_lib_name');
  try{ if(!inp.value) inp.placeholder='快照名称（默认：'+projectName()+'）'; }catch(e){}
}
function close(){
  if(state.panel) state.panel.style.display='none';
}
function toggle(){
  if(state.panel&&state.panel.style.display!=='none') close();
  else open();
}

// ---------- 挂到原生 File 菜单 ----------
function registerAction(){
  try{
    if(state.action) return true;
    if(typeof window.Action!=='function'||!window.MenuBar||typeof MenuBar.addAction!=='function') return false;
    if(window.BarItems&&BarItems.mw_library) return true;
    var a=new Action('mw_library',{
      name:'作品库（本地快照）',
      icon:'photo_library',
      description:'把当前模型存成本地快照，随时回滚。无需联网。',
      click:function(){ toggle(); }
    });
    state.action=a;
    MenuBar.addAction(a,'file');
    log('action registered');
    return true;
  }catch(e){ log('action fail',e); return false; }
}

var tries=0;
(function wait(){
  if(registerAction()) { loadIndex(); return; }
  if(++tries<60) setTimeout(wait,500);
})();

window.MWLibrary={
  open:open, close:close, toggle:toggle,
  save:saveSnapshot, list:function(){ return loadIndex(); },
  restore:openSnapshot, remove:deleteSnapshot, importFile:importSnapshot,
  snapshotCount:function(){ return state.items.length; }
};
})();
