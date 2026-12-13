(function(){
if(window.__mwBatch)return;window.__mwBatch=true;
// ============ Mineways 几何批处理渲染层 v2 ============
// 目标：巨大模型移动端卡顿。根因是「每个 cube 一个独立 THREE.Mesh = 一次 draw call」。
// 做法：按材质把静态 cube 的几何烘焙世界矩阵后合并成少量大 Mesh；原 mesh 移到 phantom
// layer（相机不渲染、射线照常命中）；选中/拖动中的 cube 在合并几何里「挖洞」并恢复
// 独立渲染。功能零删减：拾取、选择、高亮、编辑、撤销全走内核原路径。
//
// v2 相对 v1：
//   1) 合并分帧（8ms 预算 + setTimeout 让出主线程），打开大模型不再二次长卡；
//   2) 拖动不再撤下整个合并层 —— 只对受影响子树「挖洞」，draw call 稳定在十几个；
//   3) 选区变化只做增量挖洞/回填，不再整模型重建；
//   4) 全局给 Raycaster 补 phantom layer，杜绝新开预览窗拾取失效；
//   5) 不可见元素不参与合并（否则隐藏的方块会被画出来）；
//   6) 隐藏元素/增删通过低频签名校验兜底重建（事件漏发也不会错）。

var PHANTOM=30;              // 不渲染、可拾取
var MERGE_THRESHOLD=120;     // cube 数超过此值才启用批处理
var MASK_LIMIT=6000;         // 拖动/全选时最多挖多少个洞，超过退回全量渲染
var SLICE_MS=6;              // 每帧合并预算
var MAX_MERGE_CUBES=80000;   // 超过此量不合并，避免几何双份导致内存爆掉

var state={
  active:false, merges:[], ranges:null, building:false, buildToken:0,
  rebuildTimer:null, dirty:false, projectUid:null,
  dragActive:false, transforming:false,
  lastBuildMs:0, lastCpuMs:0, sig:'', progressEl:null, progressAt:0
};
var excluded=new Set();
var elemMap=new Map();
// 注意：THREE 由内核在页面后才注入，模块顶层不能碰它，全部延迟到首次使用时创建。
var _nm=null, _v=null;
function tmp(){
  if(!_nm){ _nm=new THREE.Matrix3(); _v=new THREE.Vector3(); }
}

function log(){try{console.log.apply(console,['[MW-BATCH]'].concat([].slice.call(arguments)));}catch(e){}}

// ---------- 拾取通道：全局补 phantom layer ----------
// 内核 raycast 是「遍历 Outliner.elements 取 mesh」的形式，合并 mesh 不在其中，
// 所以只要让每个 Raycaster 都能看见 phantom 层，拾取行为与优化前完全一致。
function patchRaycaster(){
  try{
    var R=THREE.Raycaster;
    if(!R||!R.prototype||R.prototype.__mwPhantom) return;
    ['intersectObjects','intersectObject'].forEach(function(fn){
      var orig=R.prototype[fn];
      if(typeof orig!=='function') return;
      R.prototype[fn]=function(){
        try{ if(this.layers&&this.layers.enable) this.layers.enable(PHANTOM); }catch(e){}
        return orig.apply(this,arguments);
      };
    });
    R.prototype.__mwPhantom=true;
  }catch(e){}
}

function ensureLayers(){
  try{
    (Preview.all||[]).forEach(function(p){
      if(p&&p.raycaster&&p.raycaster.layers) p.raycaster.layers.enable(PHANTOM);
    });
  }catch(e){}
}

// ---------- 元素收集 ----------
function getCubes(){
  var out=[];
  elemMap=new Map();
  try{
    (Outliner.elements||[]).forEach(function(e){
      if(!e) return;
      if(e.uuid) elemMap.set(e.uuid,e);
      if(e.type==='cube'&&e.mesh&&e.mesh.geometry&&e.mesh.geometry.attributes
         &&e.mesh.geometry.attributes.position) out.push(e);
    });
  }catch(e){}
  return out;
}

function visibleOf(e){
  try{
    if(e.visibility===false) return false;
    var m=e.mesh;
    if(m&&m.visible===false) return false;
  }catch(err){}
  return true;
}

// 材质分组键：有贴图时按贴图分组（同一贴图的不同材质实例可合并），
// 但颜色/透明度/混合方式必须一致，否则视觉会串。
function keyOf(m){
  var mat=m.material;
  if(!mat) return 'none';
  var props='';
  try{
    props=(mat.color?mat.color.getHexString():'-')+'|'
      +String(mat.opacity)+'|'+(mat.transparent?1:0)+'|'
      +String(mat.alphaTest||0)+'|'+String(mat.side||0)+'|'+(mat.blending|0);
  }catch(e){}
  var tex=(mat.map&&mat.map.uuid)?('t:'+mat.map.uuid):('m:'+mat.uuid);
  return tex+'|'+props;
}

// ---------- 合并构建器（预分配 + 可分片推进） ----------
// 用 Array.push 累积百万级浮点很慢（数组反复扩容），这里先扫一遍算总顶点数，
// 直接开 Float32Array 写游标，速度提升数倍。
function Builder(){
  tmp();
  this.pos=null; this.nor=null; this.uv=null; this.hl=null; this.idx=null;
  this.vp=0; this.np=0; this.up=0; this.hp=0; this.ip=0;
  this.vOff=0; this.ranges=[];
  this.hasNorm=true; this.hasUV=true; this.hasHL=true;
}
Builder.prototype.prepare=function(list){
  var v=0, ix=0;
  for(var i=0;i<list.length;i++){
    var g=list[i].mesh&&list[i].mesh.geometry;
    if(!g||!g.attributes||!g.attributes.position) continue;
    v+=g.attributes.position.count;
    ix+=g.index?g.index.count:g.attributes.position.count;
    if(!g.attributes.normal) this.hasNorm=false;
    if(!g.attributes.uv) this.hasUV=false;
    if(!g.attributes.highlight) this.hasHL=false;
  }
  this.vTotal=v;
  this.pos=new Float32Array(v*3);
  this.nor=this.hasNorm?new Float32Array(v*3):null;
  this.uv=this.hasUV?new Float32Array(v*2):null;
  this.hl=this.hasHL?new Float32Array(v):null;
  this.idx=(ix>65535)?new Uint32Array(ix):new Uint16Array(ix);
};
Builder.prototype.add=function(e){
  var m=e.mesh, g=m&&m.geometry;
  if(!g||!g.attributes||!g.attributes.position) return;
  tmp();
  var pos=g.attributes.position, nor=g.attributes.normal, uv=g.attributes.uv, hl=g.attributes.highlight;
  m.updateMatrixWorld(true);
  var mw=m.matrixWorld;
  _nm.getNormalMatrix(mw);
  var start=this.vOff;
  var vp=this.vp, np=this.np, up=this.up, hp=this.hp;
  for(var i=0;i<pos.count;i++){
    _v.fromBufferAttribute(pos,i).applyMatrix4(mw);
    this.pos[vp++]=_v.x; this.pos[vp++]=_v.y; this.pos[vp++]=_v.z;
    if(nor&&this.nor){ _v.fromBufferAttribute(nor,i).applyMatrix3(_nm).normalize(); this.nor[np++]=_v.x; this.nor[np++]=_v.y; this.nor[np++]=_v.z; }
    if(uv&&this.uv){ this.uv[up++]=uv.getX(i); this.uv[up++]=uv.getY(i); }
    if(hl&&this.hl){ this.hl[hp++]=hl.getX(i); }
  }
  this.vp=vp; this.np=np; this.up=up; this.hp=hp;
  if(g.index){ for(var j=0;j<g.index.count;j++) this.idx[this.ip++]=g.index.getX(j)+start; }
  else { for(var k=0;k<pos.count;k++) this.idx[this.ip++]=k+start; }
  this.ranges.push({uuid:e.uuid, vStart:start, vCount:pos.count});
  this.vOff+=pos.count;
};
Builder.prototype.finish=function(mat){
  if(!this.vTotal||!this.ip) return null;
  var vn=this.vp/3, un=this.up/2;
  var o=new THREE.BufferGeometry();
  o.setAttribute('position',new THREE.Float32BufferAttribute(this.pos.subarray(0,this.vp),3));
  if(this.nor&&this.np) o.setAttribute('normal',new THREE.Float32BufferAttribute(this.nor.subarray(0,this.np),3));
  if(this.uv&&un) o.setAttribute('uv',new THREE.Float32BufferAttribute(this.uv.subarray(0,this.up),2));
  if(this.hl&&this.hp) o.setAttribute('highlight',new THREE.Float32BufferAttribute(this.hl.subarray(0,this.hp),1));
  o.setIndex(new THREE.BufferAttribute(this.idx.subarray(0,this.ip),1));
  o.computeBoundingSphere();
  return {geometry:o, ranges:this.ranges, material:mat};
};

// ---------- 进度提示（只在合并确实耗时可见时出现） ----------
function showProgress(ratio){
  try{
    if(state.progressAt===0) state.progressAt=performance.now();
    if(!state.progressEl){
      var d=document.createElement('div');
      d.id='mw_batch_progress';
      d.style.cssText='position:fixed;left:12px;bottom:12px;z-index:2147483001;'
        +'padding:5px 10px;border-radius:6px;font:11px/1.6 system-ui,sans-serif;'
        +'background:rgba(0,0,0,.72);color:#eaeaea;pointer-events:none;'
        +'border:1px solid rgba(255,255,255,.14);';
      d.textContent='正在优化大模型…';
      document.body.appendChild(d);
      state.progressEl=d;
    }
    var pct=Math.max(0,Math.min(99,Math.round((ratio||0)*100)));
    state.progressEl.textContent='正在优化大模型… '+pct+'%';
  }catch(e){}
}
function hideProgress(){
  try{ if(state.progressEl&&state.progressEl.parentNode) state.progressEl.parentNode.removeChild(state.progressEl); }catch(e){}
  state.progressEl=null; state.progressAt=0;
}

// ---------- 拆掉合并层，恢复正常渲染 ----------
function detachAll(){
  state.merges.forEach(function(m){ try{Canvas.scene.remove(m);m.geometry.dispose();}catch(e){} });
  state.merges=[]; state.ranges=null; state.active=false;
  elemMap.forEach(function(e){ if(e.mesh&&e.mesh.layers) e.mesh.layers.set(0); });
  getCubes().forEach(function(e){ if(e.mesh&&e.mesh.layers) e.mesh.layers.set(0); });
  hideProgress();
}

// ---------- 挖洞 / 回填（合并几何里的顶点段） ----------
function touchAttr(attr,offset,count){
  try{
    if(typeof attr.addUpdateRange==='function'){ attr.addUpdateRange(offset,count); }
    else if(attr.updateRange){ attr.updateRange.offset=offset; attr.updateRange.count=count; }
  }catch(e){}
  attr.needsUpdate=true;
}
function maskElement(id,on){
  var r=state.ranges&&state.ranges[id];
  if(!r||!r.mesh||!r.mesh.geometry) return false;
  var attr=r.mesh.geometry.attributes.position;
  if(!attr||!attr.array) return false;
  var a=attr.array, s=r.vStart*3, c=r.vCount*3;
  if(s<0||s+c>a.length) return false;
  if(on){
    if(r.saved) return true;
    try{ r.saved=a.slice(s,s+c); }catch(e){ r.saved=null; }
    for(var i=0;i<c;i++) a[s+i]=0;
    touchAttr(attr,s,c);
  }else{
    if(!r.saved) return true;
    for(var j=0;j<c;j++) a[s+j]=r.saved[j];
    r.saved=null;
    touchAttr(attr,s,c);
  }
  return true;
}

// ---------- 选区 -> 独立渲染 ----------
function applyExclusions(next){
  var added=[],removed=[];
  next.forEach(function(id){ if(!excluded.has(id)) added.push(id); });
  excluded.forEach(function(id){ if(!next.has(id)) removed.push(id); });
  excluded=next;
  if(!state.ranges){ if(added.length||removed.length) scheduleRebuild(60); return; }
  // 全选级别：挖洞不划算，直接退回全量渲染
  if(next.size>MASK_LIMIT){ detachAll(); return; }
  added.forEach(function(id){
    maskElement(id,true);
    var e=elemMap.get(id); if(e&&e.mesh&&e.mesh.layers) e.mesh.layers.set(0);
  });
  removed.forEach(function(id){
    maskElement(id,false);
    var e=elemMap.get(id); if(e&&e.mesh&&e.mesh.layers) e.mesh.layers.set(PHANTOM);
  });
}

function collectSelected(){
  var next=new Set();
  try{
    (Outliner.elements||[]).forEach(function(e){
      if(e&&e.selected===true&&e.type==='cube'&&e.mesh) next.add(e.uuid);
    });
    if(window.Transformer&&Transformer.selected) collectSubtree(Transformer.selected,next);
  }catch(e){}
  return next;
}

// 组/网格被选中时，其所有 cube 后代都会一起变换 -> 全部要挖洞
function collectSubtree(el,set){
  try{
    if(!el) return;
    if(el.type==='cube'){ if(el.mesh) set.add(el.uuid); return; }
    var kids=el.children;
    if(!kids) return;
    for(var i=0;i<kids.length;i++) collectSubtree(kids[i],set);
  }catch(e){}
}

function collectAffected(){
  var set=collectSelected();
  try{
    (Outliner.elements||[]).forEach(function(e){
      if(e&&e.selected===true&&e.type!=='cube') collectSubtree(e,set);
    });
  }catch(e){}
  return set;
}

function refreshExclusions(){
  applyExclusions(collectSelected());
}

// ---------- 重建（分帧） ----------
function scheduleRebuild(delay){
  state.dirty=true;
  if(state.dragActive) return;
  if(state.rebuildTimer) clearTimeout(state.rebuildTimer);
  state.rebuildTimer=setTimeout(function(){
    state.rebuildTimer=null;
    if(state.dirty){ state.dirty=false; rebuild(); }
  },delay||120);
}

function rebuild(){
  if(state.building) return false;
  if(animPlaying) return false;
  var cubes=getCubes();
  var uid=(window.Project&&Project.uuid)||'none';
  if(uid!==state.projectUid){ state.projectUid=uid; excluded=new Set(); }

  detachAll();
  if(cubes.length<MERGE_THRESHOLD||cubes.length>MAX_MERGE_CUBES){
    state.building=false;
    log('skip cubes='+cubes.length);
    return false;
  }
  // 选中量过大（全选/框选）时挖洞不比全量渲染划算，直接不合并
  if(excluded.size>MASK_LIMIT){ state.building=false; return false; }

  // 分组（跳过不可见元素 —— 否则隐藏的方块会被合并层画出来）
  var groups={}, order=[], skipped=0;
  cubes.forEach(function(e){
    if(!visibleOf(e)){ skipped++; return; }
    var k=keyOf(e.mesh);
    if(!groups[k]){ groups[k]=[]; order.push(k); }
    groups[k].push(e);
  });
  order=order.filter(function(k){ return groups[k].length>=2; });
  if(!order.length){ state.building=false; return false; }

  state.building=true;
  var token=++state.buildToken;
  var t0=performance.now();
  var total=0;
  order.forEach(function(k){ total+=groups[k].length; });
  var done=0, ki=0, list=null, b=null, li=0, cpuMs=0;
  var created=[], ranges={};
  var showAt=cubes.length>=2000;
  if(showAt) showProgress(0);

  function bail(){ state.building=false; hideProgress(); return; }

  function nextGroup(){
    if(token!==state.buildToken) return bail();
    if(ki>=order.length) return finishAll();
    list=groups[order[ki]];
    b=new Builder();
    b.prepare(list);
    li=0;
    slice();
  }

  function slice(){
    if(token!==state.buildToken) return bail();
    var t1=performance.now();
    var deadline=t1+SLICE_MS;
    while(li<list.length&&performance.now()<deadline){ b.add(list[li]); li++; done++; }
    cpuMs+=performance.now()-t1;
    if(li<list.length){
      if(showAt) showProgress(done/total);
      setTimeout(slice,0);
      return;
    }
    var res=null;
    try{ res=b.finish(list[0].mesh.material); }catch(err){ log('merge fail',err); }
    if(res){
      var mesh=new THREE.Mesh(res.geometry,res.material);
      mesh.name='mw_batch'; mesh.isElement=false;
      mesh.frustumCulled=true;
      mesh.matrixAutoUpdate=false; mesh.updateMatrix();
      created.push(mesh);
      for(var i=0;i<res.ranges.length;i++){
        var r=res.ranges[i];
        ranges[r.uuid]={mesh:mesh,vStart:r.vStart,vCount:r.vCount,saved:null};
      }
    }
    b=null; ki++;
    setTimeout(nextGroup,0);
  }

  function finishAll(){
    if(token!==state.buildToken) return bail();
    if(!created.length){ return bail(); }
    // 先让原 mesh 退出渲染，再把合并层挂上去（同一同步块，无视觉空档）
    cubes.forEach(function(e){
      if(!visibleOf(e)) return;                 // 不可见元素保持内核原有 visible 状态
      if(e.mesh&&e.mesh.layers) e.mesh.layers.set(PHANTOM);
    });
    created.forEach(function(m){ Canvas.scene.add(m); });
    state.merges=created;
    state.ranges=ranges;
    state.active=true;
    state.building=false;
    state.lastBuildMs=+(performance.now()-t0).toFixed(1);
    state.lastCpuMs=+cpuMs.toFixed(1);
    state.sig=signature(cubes);
    // 选中项保持独立渲染 + 挖洞
    if(excluded.size<=MASK_LIMIT){
      excluded.forEach(function(id){
        maskElement(id,true);
        var e=elemMap.get(id);
        if(e&&e.mesh&&e.mesh.layers) e.mesh.layers.set(0);
      });
    }
    ensureLayers();
    hideProgress();
    log('rebuild cubes='+cubes.length+' merges='+created.length+' skipped='+skipped+' ms='+state.lastBuildMs);
  }

  nextGroup();
  return true;
}

function signature(cubes){
  var vis=0;
  for(var i=0;i<cubes.length;i++){ if(visibleOf(cubes[i])) vis++; }
  return cubes.length+':'+vis+':'+state.merges.length;
}

// 看门狗专用的轻量统计：不建 Map、不建数组，避免周期性触发 GC 造成掉帧。
// 过滤条件必须与 getCubes() 完全一致，否则签名永不相等会导致反复重建。
function quickCount(){
  var all=0, vis=0;
  var els=Outliner.elements||[];
  for(var i=0;i<els.length;i++){
    var e=els[i];
    if(!e||e.type!=='cube'||!e.mesh) continue;
    var g=e.mesh.geometry;
    if(!g||!g.attributes||!g.attributes.position) continue;
    all++;
    if(visibleOf(e)) vis++;
  }
  return {all:all, vis:vis};
}

// ---------- 动画播放：合并层会过期 ----------
var animPlaying=false;
function onTimelinePlay(){
  animPlaying=true;
  detachAll();
}
function onTimelinePause(){
  animPlaying=false;
  scheduleRebuild(300);
}

// ---------- 拖动：只挖洞，不撤整个合并层 ----------
function onUpdateTransform(){
  if(!state.active||!state.ranges) return;
  if(state.dragActive) return;
  state.dragActive=true;
  var aff=collectAffected();
  if(aff.size===0||aff.size>MASK_LIMIT){
    // 没有明确受影响集合（或过大会得不偿失）-> 退回全量渲染保证正确
    state.transforming=true;
    detachAll();
    return;
  }
  var ok=0;
  aff.forEach(function(id){
    if(maskElement(id,true)) ok++;
    var e=elemMap.get(id);
    if(e&&e.mesh&&e.mesh.layers) e.mesh.layers.set(0);
  });
  if(ok===0){ state.transforming=true; detachAll(); }
}

function endTransform(){
  if(state.dragActive||state.transforming){
    state.dragActive=false;
    state.transforming=false;
    scheduleRebuild(140);
  }
}

// ---------- 事件挂接 ----------
function hookEvents(){
  try{
    Blockbench.on('update_selection',function(){ refreshExclusions(); });
    Blockbench.on('select_all',function(){ refreshExclusions(); });
    Blockbench.on('unselect_all',function(){ refreshExclusions(); });
  }catch(e){}
  try{
    Blockbench.on('finished_edit',function(){ endTransform(); if(!state.dragActive) scheduleRebuild(200); });
    Blockbench.on('undo',function(){ scheduleRebuild(200); });
    Blockbench.on('redo',function(){ scheduleRebuild(200); });
    Blockbench.on('add_element',function(){ scheduleRebuild(250); });
    Blockbench.on('remove_element',function(){ scheduleRebuild(250); });
  }catch(e){}
  try{
    Blockbench.on('timeline_play',onTimelinePlay);
    Blockbench.on('timeline_pause',onTimelinePause);
  }catch(e){}
  try{
    Blockbench.on('close_project',function(){ animPlaying=true; detachAll(); state.projectUid=null; state.sig=''; });
    Blockbench.on('setup_project',function(){
      animPlaying=true; detachAll();
      state.projectUid=null; state.sig=''; excluded=new Set();
      animPlaying=false;
      scheduleRebuild(600);
    });
  }catch(e){}
  try{
    Blockbench.on('update_transform',onUpdateTransform);
    Blockbench.on('moved_to',endTransform);
  }catch(e){}
}

function start(){
  if(!window.Blockbench||!window.Outliner||!window.Canvas||!window.THREE) return false;
  patchRaycaster();
  hookEvents();
  setTimeout(function(){ scheduleRebuild(500); },1200);
  // 兜底：隐藏元素切换/增删时事件可能漏发，低频比对签名（只读，不分配内存）
  setInterval(function(){
    if(state.building||state.dragActive||state.transforming||animPlaying) return;
    if(document.hidden) return;
    if(!state.active){
      var c0=quickCount();
      if(c0.all>=MERGE_THRESHOLD&&c0.all<=MAX_MERGE_CUBES&&excluded.size<=MASK_LIMIT) scheduleRebuild(200);
      return;
    }
    if(state.merges.length&&state.merges[0].parent!==Canvas.scene){
      state.merges=[]; state.ranges=null; state.active=false; return;
    }
    var c=quickCount();
    if(state.sig&&(c.all+':'+c.vis+':'+state.merges.length)!==state.sig) scheduleRebuild(200);
  },2000);
  log('ready');
  return true;
}

var tries=0;
(function wait(){
  if(start()) return;
  if(++tries<40) setTimeout(wait,500);
})();

// ---------- 调试接口 ----------
window.MWBatch={
  rebuild:rebuild,
  detach:detachAll,
  stats:function(){
    var pv=(Preview&&Preview.all||[]).find(function(p){return p.renderer;});
    var masked=0;
    if(state.ranges) state.ranges.forEach&&0;
    if(state.ranges){ for(var k in state.ranges){ if(state.ranges[k].saved) masked++; } }
    return {
      active:state.active, merges:state.merges.length,
      cubes:getCubes().length, excluded:excluded.size, masked:masked,
      buildMs:state.lastBuildMs, cpuMs:state.lastCpuMs, dragActive:state.dragActive,
      drawCalls:pv&&pv.renderer? pv.renderer.info.render.calls : null,
      triangles:pv&&pv.renderer? pv.renderer.info.render.triangles : null
    };
  },
  materials:function(){
    var map={};
    getCubes().forEach(function(e){
      if(!visibleOf(e)) return;
      var k=keyOf(e.mesh);
      map[k]=(map[k]||0)+1;
    });
    return Object.keys(map).map(function(k){ return {key:k.slice(0,48), cubes:map[k]}; })
      .sort(function(a,b){ return b.cubes-a.cubes; });
  },
  memory:function(){
    var bytes=0, verts=0;
    state.merges.forEach(function(m){
      var g=m.geometry;
      if(!g||!g.attributes) return;
      for(var k in g.attributes){
        var a=g.attributes[k];
        if(a&&a.array) bytes+=a.array.byteLength;
        if(k==='position'&&a) verts+=a.count;
      }
      if(g.index&&g.index.array) bytes+=g.index.array.byteLength;
    });
    return {mergedMB:+(bytes/1048576).toFixed(2), mergedVerts:verts,
      estCubesMB:+(getCubes().length*36*8*4/1048576).toFixed(2)};
  },
  // 直接跑 n 帧取中位/95 分位耗时
  frameTest:function(n){
    n=n||60;
    return new Promise(function(res){
      var a=[],last=performance.now(),k=0;
      function loop(){
        var now=performance.now(); a.push(now-last); last=now; k++;
        if(k<n) requestAnimationFrame(loop);
        else { a.sort(function(x,y){return x-y;});
          res({median:+a[Math.floor(n/2)].toFixed(2), p95:+a[Math.floor(n*0.95)].toFixed(2), frames:n}); }
      }
      requestAnimationFrame(loop);
    });
  },
  setThreshold:function(n){ MERGE_THRESHOLD=n|0; }
};
})();
