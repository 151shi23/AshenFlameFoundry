/* Build directly on the loaded world. This tool owns only the brush and
   its guides. Terrain, history and camera output all use the same field. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc}=A,F=C.buildField,B=C.buildBrush;
const actions={add:'搭建',replace:'替换',erase:'擦除',restore:'还原'};
const shapes={brush:'画笔',line:'直线',rect:'铺面',frame:'围框'};
const anchors={surface:'贴面',air:'悬空',level:'定高'};
const colors={add:'#70ffde',replace:'#ffcd6b',erase:'#ff7586',restore:'#94b8ff'};
const name=k=>C.resourceName('block/'+k);
const beltKey='athumbnail.builder.v1';
const defaults=['stone','grass_block','oak_planks','stone_bricks','glass','sea_lantern','oak_log','cherry_leaves','diamond_block'];
function buttons(k,rows,selected){
 return `<div class="build-options">${Object.entries(rows).map(([id,title])=>
  `<button type="button" data-brush="${k}" data-value="${id}" aria-pressed="${selected===id}">${title}</button>`).join('')}</div>`;
}
function range(label,k,lo,hi,value){
 return `<label class="build-range"><span>${label}</span><input type="range" data-count="${k}" min="${lo}" max="${hi}" value="${value}" aria-label="${label}"><input type="number" id="build-${k}" data-count="${k}" min="${lo}" max="${hi}" value="${value}" aria-label="${label}数值"></label>`;
}
C.setupBlockBuilder=(d,{view,on,coords,markers,shelf,track,status,isShown,active,leave})=>{
 const f=d.blocks.field,ink=markers.getContext('2d'),library=F.materials();
 const list=new Set(library),materials=library.map(k=>'block/'+k);
 const body=view.closest('.space-body');
 const hud=Object.assign(document.createElement('div'),{id:'build-hud',hidden:true});
 const belt=Object.assign(document.createElement('div'),{id:'build-belt',hidden:true});
 belt.setAttribute('aria-label','搭建快捷栏');belt.setAttribute('role','group');
 view.parentElement.append(hud);track.after(belt);
 let recent=defaults.filter(k=>list.has(k)),slot=0;
 try{
  const saved=JSON.parse(localStorage.getItem(beltKey));
  if(Array.isArray(saved?.items))recent=[...new Set([...saved.items.filter(k=>list.has(k)),...recent])].slice(0,9);
  if(Number.isInteger(saved?.slot)&&recent[saved.slot])slot=saved.slot;
 }catch{}
 const tool={block:recent[slot]||library[0],action:'add',shape:'brush',anchor:'surface',
  plane:'auto',cut:'full',distance:5,level:f.low,thickness:1};
 let pointer=null,draw=null,hit=null,pending=[],closed=false,texture=null,loaded='',
  hot=false,frame=0,alt=false;
 const focus=()=>view.focus({preventScroll:true});
 const busy=()=>!!draw;
 const props=()=>d.stands.filter(p=>p.cut&&isShown(p.id));
 const settings=()=>alt&&tool.action==='add'?{...tool,anchor:'air'}:tool;
 const hint=()=>tool.action!=='add'?
  ({erase:'擦除场景方块 · 选「还原」可恢复存档地形',replace:'拖动更换材质 · 保留已有半砖的朝向',restore:'指向修改处恢复原地形 · 包括被擦掉的方块'})[tool.action]:
  ({surface:'左键连续搭建 · 拖动成笔 · 中键取样 · R 悬空',air:'对准空中放置 · 滚轮调远近 · R 回到贴面',level:'在同一高度搭建 · 滚轮升降 · H 回到贴面'})[tool.anchor];
 function mark(){
  for(const tile of shelf.querySelectorAll('[data-kind=block]'))tile.setAttribute('aria-pressed',String(tile.dataset.add==='block/'+tool.block));
 }
 function material(){
  mark();
  const items=recent.map((k,i)=>`<button data-quick="${i}" aria-pressed="${i===slot}" title="${i+1} · ${esc(name(k))}" aria-label="${i+1} ${esc(name(k))}"><small>${i+1}</small>${A.thumb('build-block',k,80,80)}</button>`).join('');
  belt.innerHTML=items;A.previews(belt);
  if(loaded===tool.block)return;
  const k=loaded=tool.block;texture=null;
  C.buildTiles(k).then(tiles=>{if(!closed&&loaded===k){texture=tiles;request()}}).catch(()=>{loaded=''});
 }
 function choose(k){
  if(!list.has(k)||busy())return;
  if(!recent.includes(k))recent=[k,...recent.slice(0,8)];
  slot=recent.indexOf(k);tool.block=k;
  if(['erase','restore'].includes(tool.action))tool.action='add';
  try{localStorage.setItem(beltKey,JSON.stringify({items:recent,slot}))}catch{}
  material();update();
 }
 function show(){
  const add=tool.action==='add',host=$('lens');
  const anchor=add?`<div class="build-group"><b>落点</b>${buttons('anchor',anchors,tool.anchor)}
   ${tool.anchor==='air'?range('距离','distance',1,64,tool.distance):tool.anchor==='level'?range('高度 Y','level',f.low,f.high,tool.level):''}</div>`:'';
  const shape=add?`<div class="build-group"><b>方块</b>${buttons('cut',{full:'整块',lower:'下半砖',upper:'上半砖'},tool.cut)}
    ${range('厚度','thickness',1,32,tool.thickness)}
    ${tool.anchor==='level'?'':`<label class="build-plane">绘制平面<select id="build-plane">${A.option({auto:'自动 · 顺着落点',1:'水平 · XZ',0:'竖直 · YZ',2:'竖直 · XY'},tool.plane)}</select></label>`}</div>`:'';
  host.innerHTML=`<section id="build-inspector">
    <div class="build-title">${A.thumb('build-block',tool.block,84,84)}<div><b class="cut">${esc(name(tool.block))}</b>
    <small id="build-size">本工程修改 ${f.size} 格</small></div><button type="button" id="build-done" title="回到选择工具 (Esc)">完成</button></div>
    <div class="build-group">${buttons('action',actions,tool.action)}${buttons('shape',shapes,tool.shape)}</div>
    ${anchor}${shape}
    <div class="build-tips"><span>${tool.shape==='brush'?'单击放一格，按住左键拖动绘制。':tool.shape==='line'?'拖动连成直线，Shift 锁定在轴上。':'从一个角拖到对角，Shift 画正方形。'}</span>
    <span>右键转镜头　中键取样　1–9 选材质</span>
    <span>R 悬空　H 定高　Ctrl+Z 撤销整笔</span></div>
    <small>仅保存在工程里，原存档保持不变。</small>
   </section>`;
  const ui=$('build-inspector');A.previews(ui);
  ui.onclick=e=>{
   if(busy())return;
   const b=e.target.closest('[data-brush]');
   if(b)set(b.dataset.brush,b.dataset.value);
   if(e.target.closest('#build-done'))leave();
  };
  ui.oninput=e=>{
   const el=e.target,k=el.dataset.count;
   if(k&&el.value!==''&&el.validity.valid){tool[k]=Number(el.value);sync(k);request()}
  };
  ui.onchange=e=>{
   const el=e.target,k=el.dataset.count;
   if(k){
    if(el.value!=='')tool[k]=C.clamp(Math.round(Number(el.value)),+el.min,+el.max);
    sync(k);request();
   }
   if(el.id==='build-plane')set('plane',el.value);
  };
  ui.onkeydown=e=>{if(e.key==='Enter'&&e.target.tagName==='INPUT'){e.preventDefault();focus()}};
  paint();
 }
 function sync(k){
  for(const el of $('lens').querySelectorAll('[data-count="'+k+'"]'))if(+el.value!==tool[k]||el.value==='')el.value=tool[k];
 }
 function update(){
  if(!active())return;
  show();status(hint());focus();
 }
 function set(k,value){
  receipt='';
  if(k==='anchor'){
   if(value==='level'&&tool.anchor!=='level'){
    const c=d.frame?.cam;
    const y=hit?.at?.[1]??lastY??(c?Math.floor(c.pos[1]+f.low)-1:f.low);
    tool.level=C.clamp(y,f.low,f.high);
   }
   tool.action='add';
  }
  tool[k]=value;update();
 }
 function visibility(){
  const show=active();
  if(hot===show)return;
  hot=show;body.classList.toggle('building',show);
  belt.hidden=!show;hud.hidden=!show;
  if(!show){cancel();pointer=null;hit=null;alt=false;receipt='';view.style.cursor=''}
  else{view.style.cursor='crosshair';markers.hidden=false}
 }
 let lastY=null,receipt='',receiptVersion=0;
 function request(){
  if(!frame&&active()&&!closed)frame=requestAnimationFrame(()=>{frame=0;paint()});
 }
 function aim(xy,options,p=props()){
  return d.frame&&xy?B.target(f,d.frame.cam,...xy,options,p):null;
 }
 function paint(){
  if(!active()||closed)return;
  markers.hidden=false;
  ink.setTransform(markers.width/1280,0,0,markers.height/720,0,0);
  ink.clearRect(0,0,1280,720);
  if(!d.frame)return;
  const c=d.frame.cam,guide=C.buildPreview(ink,c,d.data.origin);
  const cfg=draw?.settings||settings(),objects=props();
  const size=$('build-size');if(size&&size.textContent!=='本工程修改 '+f.size+' 格')size.textContent='本工程修改 '+f.size+' 格';
  pending=pending.filter(row=>row.version>d.frame.buildRevision&&row.version<=d.blocks.version);
  for(const row of pending)if(row.version===d.blocks.version||row.version>=(d.blocks.version-6)){
   const rows=row.batch.filter(r=>r.value===null?f.lookup(r.at)===f.original(r.at):f.lookup(r.at)===r.value);
   guide.batch(rows,row.color,row.texture);
  }
  hit=draw?.stroke.start||aim(pointer,cfg,objects);
  let message=cfg.action==='add'&&cfg.anchor==='level'?'对准 Y '+cfg.level+' 所在平面':
   cfg.action==='add'&&cfg.anchor==='surface'?'指向方块，或按 R 凭空搭建':'移动鼠标选择落点';
  let bad=false;
  if(hit){
   lastY=hit.at[1];
   const stroke=draw?.stroke||B.gesture(hit,cfg);
   const result=B.candidates(f,stroke,cfg,objects),{batch,bounds,missed}=result;
   const tint=colors[cfg.action],wantTiles=cfg.action==='add'||cfg.action==='replace';
   bad=!batch.length;
   if(!draw&&cfg.action==='add')guide.grid(hit);
   if(bad)guide.batch([{at:hit.at,part:cfg.cut}],'#ff7776',null,true);
   else guide.batch(batch,tint,wantTiles?texture:null);
   if(draw&&batch.length>1)guide.batch([{at:stroke.tip,part:cfg.cut}],tint,null,true);
   if(bad)message=result.reason||'请重新选择落点';
   else if(draw){
    const dim=bounds[1].map((n,i)=>n-bounds[0][i]+1).join(' × ');
    message=dim+'　'+actions[cfg.action]+' '+batch.length+' 格'+(missed?' · 跳过 '+missed+' 格':'')+'　Esc 取消';
   }else{
    const [x,y,z]=hit.at;
    message=(cfg.action==='add'?anchors[cfg.anchor]+(cfg.anchor==='air'?' '+cfg.distance+' 格':''):actions[cfg.action])+'　X '+x+'   Y '+y+'   Z '+z;
   }
  }
  if(!pointer&&!draw&&receipt&&receiptVersion===d.blocks.version)message=receipt;
  if(hud.textContent!==message)hud.textContent=message;
  hud.classList.toggle('invalid',bad);
 }
 function wheel(e){
  if(!active())return false;
  if(busy())return true;
  alt=e.altKey;pointer=coords(e);
  const cfg=settings();
  if(cfg.action!=='add'||cfg.anchor==='surface')return false;
  const dir=Math.sign(e.deltaY)*(e.shiftKey?4:1);
  if(cfg.anchor==='level'){tool.level=C.clamp(tool.level-dir,f.low,f.high);sync('level')}
  else{tool.distance=C.clamp(tool.distance+dir,1,64);sync('distance')}
  request();return true;
 }
 function key(e){
  const k=e.key.toLowerCase(),cmd=e.ctrlKey||e.metaKey;
  const consume=()=>{e.preventDefault();return true};
  if(busy()){
   if(k==='escape'){cancel();status('已取消这笔搭建')}
   return consume();
  }
  if(cmd)return false;
  if(k==='alt'){alt=true;request();return consume()}
  if(e.altKey)return false;
  if(k==='escape'||k==='b'||k==='v'){if(!e.repeat)leave();return consume()}
  if(/^[1-9]$/.test(k)){
   if(!e.repeat)choose(recent[Number(k)-1]);return consume();
  }
  if(k==='r'||k==='h'){
   const next=k==='r'?'air':'level';
   if(!e.repeat)set('anchor',tool.action==='add'&&tool.anchor===next?'surface':next);
   return consume();
  }
  if(k==='delete'||k==='backspace'){
   if(!e.repeat)set('action',tool.action==='erase'?'add':'erase');return consume();
  }
  return false;
 }
 function pick(xy){
  const s=aim(xy,{...tool,action:'pick'})?.source;
  const raw=s?.object?d.draft.labels.find(a=>a.uid===s.object.id)?.resource?.slice(6):s?.material;
  const k=raw?.split('@')[0];
  if(!list.has(k)){status(s?'这种方块暂不支持取样，试试左侧材质。':'用鼠标中键点一个已有方块');return}
  tool.cut=B.cut(raw);choose(k);status('已取样 · '+name(k));
 }
 function move(e){
  if(!active()||d.loading||!e.isPrimary)return;
  if(draw&&e.pointerId!==draw.id)return;
  if(e.buttons&&!draw){pointer=null;request();return}
  pointer=coords(e);alt=e.altKey;receipt='';
  if(draw){
   const next=B.endpoint(f,draw.cam,draw.stroke.start,...pointer,e.shiftKey,draw.settings.shape);
   if(next)draw.stroke.extend(next);
  }
  request();
 }
 function down(e){
  if(!active()||d.loading||!e.isPrimary)return;
  if(e.button!==0&&e.button!==1){if(busy())e.stopImmediatePropagation();return}
  e.preventDefault();e.stopImmediatePropagation();
  if(busy()||!d.frame||e.buttons&2)return;
  d.nav.release();focus();alt=e.altKey;pointer=coords(e);
  if(e.button===1){pick(pointer);return}
  const cfg={...settings()},start=aim(pointer,cfg);
  if(!start){paint();status(hud.textContent);return}
  d.history.flush();
  draw={id:e.pointerId,cam:d.frame.cam,stroke:B.gesture(start,cfg),settings:cfg,from:pointer};
  view.setPointerCapture(e.pointerId);paint();
 }
 function release(){
  const id=draw?.id;draw=null;
  if(id!=null&&view.hasPointerCapture(id))view.releasePointerCapture(id);
 }
 function cancel(){
  if(!draw)return;
  release();request();
 }
 function finish(e){
  if(!draw||e.pointerId!==draw.id||e.button!==0)return;
  e.preventDefault();e.stopImmediatePropagation();
  const {settings:cfg,stroke,from}=draw;
  if(coords(e).some((n,i)=>Math.abs(n-from[i])>.1))move(e);
  const {batch,reason,missed}=B.candidates(f,stroke,cfg,props());
  release();
  if(!batch.length){status(reason);paint();return}
  try{
   d.blocks.commit(batch);
   pending.push({version:d.blocks.version,batch,color:colors[cfg.action],texture:cfg.action==='add'||cfg.action==='replace'?texture:null});
   d.history.flush();
   // Keep the just-placed block visible. Recast only on actual movement
   // or another click, so an air placement doesn't immediately turn red.
   pointer=null;
   receiptVersion=d.blocks.version;
   receipt='已'+actions[cfg.action]+' '+batch.length+' 格'+(missed?' · 跳过 '+missed+' 格':'')+' · Ctrl+Z 撤销整笔';
   status(receipt);
  }catch(err){status(err.message)}
  paint();
 }
 on(view,'pointerdown',down);on(view,'pointermove',move);
 on(view,'pointerleave',()=>{if(!draw){pointer=null;alt=false;request()}});
 on(view,'pointerup',finish);
 for(const event of ['pointercancel','lostpointercapture'])on(view,event,e=>{if(draw?.id===e.pointerId)cancel()});
 on(window,'blur',()=>{if(active()){alt=false;pointer=null;cancel();request()}});
 on(window,'keyup',e=>{if(alt&&!e.altKey){alt=false;request()}});
 on(belt,'click',e=>{
  const btn=e.target.closest('[data-quick]');if(btn)choose(recent[+btn.dataset.quick]);
 });
 return {active,hint,mark,choose,materials,busy,show,visibility,paint,wheel,key,
  enter(anchor){if(anchor){tool.anchor=anchor;tool.action='add'}material();visibility()},
  exit(){cancel();visibility()},
  close(){closed=true;cancel();cancelAnimationFrame(frame);pending=[];belt.remove();hud.remove()}
 };
};
})();
