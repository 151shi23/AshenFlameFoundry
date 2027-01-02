/* Still cameras. Scene objects, weather and light are shared. A camera owns
   its projection, position, lens shift, focus and framing. The editor eye
   is kept separate even when an output camera is currently being piloted. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,icon,option}=A;
const clone=structuredClone,deg=Math.PI/180,limit=16;
const xyz=a=>Array.isArray(a)&&a.length===3&&a.every(n=>Number.isFinite(n)&&Math.abs(n)<=6e7);
function validCapture(k){
 const o=k?.opt;
 return !!o&&xyz(k.origin)&&xyz(o.at)&&typeof k.dim==='string'&&k.dim.length<=80&&
  C.validFocus(k.focus)&&typeof k.extend==='boolean'&&Number.isInteger(k.selected)&&k.selected>=-1&&k.selected<=20&&
  C.validStage({opt:o})&&Number.isFinite(o.f)&&o.f>=60&&o.f<=6500&&Math.abs(o.angle)<=720&&Math.abs(o.elevation)<=90&&
  Math.abs(o.side??0)<=1100&&Math.abs(o.shiftY??340)<=1600&&o.distance>=0&&o.distance<=16384&&
  Math.abs(o.bank??0)<=180&&(o.orbit==null||Number.isFinite(o.orbit)&&o.orbit>=0&&o.orbit<=16384);
}
C.validCameraRig=r=>{
 if(r==null)return true;
 if(!Array.isArray(r.items)||r.items.length>limit||!validCapture(r.main))return false;
 const ids=new Set();
 for(const k of r.items){
  if(!validCapture(k)||typeof k.name!=='string'||!k.name.trim()||k.name.length>36||typeof k.locked!=='boolean'||k.hidden!=null&&typeof k.hidden!=='boolean'||
    typeof k.id!=='string'||!/^cam-[a-z0-9_-]{1,64}$/i.test(k.id)||ids.has(k.id))return false;
  ids.add(k.id);
 }
 return (r.active===''||ids.has(r.active))&&(!r.editing||r.editing===r.active&&!r.items.find(k=>k.id===r.active)?.locked);
};
C.setupCameras=(d,initial,{controls,preview})=>{
 const body=$('space-editor'),pic=$('worldview').parentElement;
 const dim=()=>C.sceneDimension(d.data);
 const capture=()=>clone({opt:d.opt,focus:d.focus,extend:d.extend,selected:d.selected,origin:d.data.origin,dim:dim()});
 let items=[],active='',editing='',main=null,guide=true,mini=true,delay=0,serial=0,last='',stopped=false;
 const chosen=()=>items.find(k=>k.id===active&&k.dim===dim());
 const uid=()=>('cam-'+C.uid()).slice(0,64);
 const current=k=>{
  const opt=clone(k.opt);
  for(let i=0;i<3;i++){
   const change=k.origin[i]-d.data.origin[i];
   opt.at[i]+=change;
   if(opt.borders){opt.borders[i*2]+=change;opt.borders[i*2+1]+=change}
  }
  return {opt,focus:clone(k.focus),selected:k.selected,extend:k.extend};
 };
 const apply=k=>{Object.assign(d,current(k));d.picking=false};
 function write(){
  if(!editing)return;
  const k=chosen();if(k&&!k.locked)Object.assign(k,capture());
 }
 function save(){
  if(!items.length)return undefined;
  write();return clone({items,active,editing,main:editing?main:capture()});
 }
 function load(r,reposition=true){
  items=clone(r?.items||[]);main=r?.main?clone(r.main):null;active=r?.active||'';editing=r?.editing||'';
  if(!chosen()){active='';editing=''}
  if(reposition&&main&&main.dim===dim())apply(editing?chosen():main);
  last='';
 }
 function output(){
  write();const k=chosen();return {...d,...(k?current(k):{}),delivery:true,outputID:k?.id||''};
 }
 // Inspector inputs always describe the destination shown in the header.
 // Moving around in the working view must not edit its focus by accident.
 const remote=()=>!editing&&chosen();
 function inspector(){
  const k=remote();if(!k)return d;
  if(k.origin.some((n,i)=>n!==d.data.origin[i])){
   k.opt=current(k).opt;k.origin=d.data.origin.slice();
  }
  return Object.assign(Object.create(d),{opt:k.opt,frame:{cam:C.orbitCamera(k.opt)},remote:true},{
   get owner(){return k}
  });
 }
 function optics(){
  const x=inspector(),k=x.owner;
  if(k)Object.defineProperties(x,{
   focus:{get:()=>k.focus,set:v=>{k.focus=v}},
   extend:{get:()=>k.extend,set:v=>{k.extend=v}}
  });
  return x;
 }
 function changed(){
  if(!remote())return;
  if(!mini){mini=true;header()}
  d.history?.schedule();last='';paint();C.focusIndicator(d);
 }
 function depart(){
  if(!editing)return;
  write();editing='';apply(main);main=null;
 }
 function enter(){
  const k=chosen();if(!k||k.locked||editing)return;
  main=capture();editing=active;apply(k);
 }
 function nextName(){
  let i=1;while(items.some(k=>k.name==='摄像机 '+i))i++;return '摄像机 '+i;
 }
 const note=t=>{if(t){$('find-status').textContent=t;A.notice?.(t)}};
 const button=(act,title,symbol='',off=false)=>`<button type="button" data-rig="${act}" ${off?'disabled':''}>${icon(symbol)}${esc(title)}</button>`;
 const top=document.createElement('div');top.id='camera-rack';
 top.innerHTML=`<button id="camera-add" type="button" data-rig="add" title="按当前主视角放置一台独立的输出摄像机">${icon('camera')}<span>放置摄像机</span></button>
  <label id="camera-dest" title="转到 2D、保存 PNG 和工程使用此视角" hidden><span>输出</span><select id="camera-active" aria-label="输出摄像机"></select></label>
  <button id="camera-through" data-rig="pilot" type="button" hidden></button>`;
 $('space-name').after(top);
 const pane=document.createElement('section');pane.id='camera-inspector';
 $('map-area').before(pane);
 const markers=document.createElementNS('http://www.w3.org/2000/svg','svg');
 markers.id='camera-pins';markers.setAttribute('viewBox','0 0 1280 720');pic.append(markers);
 const monitor=document.createElement('div');monitor.id='camera-monitor';monitor.hidden=true;
 monitor.innerHTML=`<button data-rig="monitor" type="button" aria-label="打开摄像机设置"><div class="monitor-image"><canvas width="320" height="180"></canvas></div><span></span></button><button type="button" data-rig="hide" aria-label="收起监看">${icon('close')}</button>`;
 pic.append(monitor);
 function grid(reveal=false){
  const active=$('space-grid')?.getAttribute('aria-pressed')==='true';
  const inMonitor=!!chosen()&&!editing;
  C.platformGuide(pic,inMonitor?null:d.draft);
  C.platformGuide(monitor.querySelector('.monitor-image'),inMonitor?d.draft:null);
  if(active&&reveal&&inMonitor&&!mini){
   mini=true;last='';settings();paint();
  }
  if(active)C.compositionGuide(inMonitor?monitor.querySelector('.monitor-image'):pic);
  pic.classList.toggle('world-grid',active&&!inMonitor);
  monitor.querySelector('.monitor-image').classList.toggle('world-grid',active&&inMonitor);
 }
 const badge=document.createElement('button');badge.id='pilot-label';badge.hidden=true;badge.dataset.rig='pilot';pic.append(badge);
 function header(){
  const k=chosen(),list=items.filter(v=>v.dim===dim());
  $('camera-add').disabled=items.length>=limit;
  $('camera-dest').hidden=!list.length;
  const select=$('camera-active');
  select.innerHTML=option({'':'主视角',...Object.fromEntries(list.map(v=>[v.id,(v.locked?'🔒 ':'')+v.name]))},active);
  const pilot=$('camera-through');pilot.hidden=!k;
  pilot.textContent=editing?'回主视角':k?.locked?'查看机位':'编辑机位';
  pilot.setAttribute('aria-pressed',String(!!editing));
  badge.hidden=!editing;badge.textContent=(k?.name||'')+' · 正在调整　返回主视角';
  monitor.hidden=!k||!!editing||!mini||d.picking;
  grid();
  $('space-dof').disabled=!!k?.locked;
  if(k)monitor.querySelector('span').textContent='输出 · '+k.name;
  $('accept-view').title=$('save-view').title=$('camera-dest').title='输出视角 · '+(k?.name||'主视角');
  $('accept-view').querySelector('span').textContent=k?'摄像机 → 2D':'回到 2D 画布';
 }
 function settings(){
  header();pane.hidden=d.pane!=='camera';
  if(pane.hidden)return;
  const k=chosen();
  const lock=!!k?.locked;
  pane.innerHTML=`<div class="rig-caption"><b>${icon('camera')}${editing?'正在调整摄像机':k?'输出摄像机':'主视角'}</b><small>${items.length} / ${limit}</small></div>
   ${k?`<input id="rig-name" aria-label="摄像机名称" maxlength="36" value="${esc(k.name)}">
    <div class="rig-line">${button('pilot',editing?'返回主视角':lock?'复制到主视角':'进入机位','camera') +button('lock',lock?'解锁':'锁定',lock?'unlock':'lock')}</div>
    <div class="rig-line">${button('copy','复制','copy',items.length>=limit)+button('remove','删除','trash',lock)}</div>
    <div class="rig-line">${button('update','用主视角更新','',lock||!!editing)+button('watch','对准所选','',lock||!target())}</div>
    <p>${lock?'机位已锁定，解锁后可调镜头和景深。':editing?'正在通过镜头编辑，移动和对焦会写入这台摄像机。':'镜头和景深调整输出机位。拖动画面只移动主视角。'}</p>
    <div class="rig-line">${button('hide',mini?'关闭监看':'开启监看')+button('guide',guide?'隐藏机位':'显示机位')}</div>`:
    `<div class="rig-line">${button('add','从主视角放置摄像机','plus',items.length>=limit)}</div><p>可先确定构图，再自由移动视角布景。</p>`}`;
  if(k)$('rig-name').onchange=e=>command('rename',e.target.value);
 }
 function position(){
  const cam=C.orbitCamera(optics().opt);
  for(let i=0;i<3;i++){
   const el=$('lens-pos-'+i),value=+(cam.pos[i]+d.data.origin[i]).toFixed(3);
   if(el&&el!==document.activeElement&&el.valueAsNumber!==value)el.value=value;
  }
  const mm=$('lens-mm'),value=+(cam.f*36/1280).toFixed(1)+' mm';
  if(mm&&mm.textContent!==value)mm.textContent=value;
 }
 function lens(){
  const blk=document.createElement('section');blk.className='rig-optics';
  blk.innerHTML=`<div class="rig-caption"><b>${esc(chosen()?.name||'主视角')} · 镜头</b><small id="lens-mm"></small></div>
   <div class="rig-xyz">${[0,1,2].map(i=>`<label>${'XYZ'[i]}<input type="number" step="0.05" aria-label="镜头位置 ${'XYZ'[i]}" id="lens-pos-${i}"></label>`).join('')}</div>
   <div class="rig-line rig-mm">${[18,24,35,50,85,135].map(mm=>`<button type="button" title="全画幅横向等效焦距 ${mm} mm" data-mm="${mm}">${mm}</button>`).join('')}</div>`;
  $('lens').prepend(blk);position();
  for(let i=0;i<3;i++)$('lens-pos-'+i).onchange=e=>command('coord',[i,e.target.valueAsNumber]);
 }
 function target(){
  return d.stands.find(s=>s.dim===dim()&&s.id===d.staging.id());
 }
 function watch(k){
  const p=target();if(!p)return;
  const o=k.opt,cam=C.orbitCamera(o),v=p.at.map((n,i)=>n-k.origin[i]-cam.pos[i]);
  v[1]+=(p.raise||0)+p.height*.65;
  const dist=Math.hypot(...v);if(dist<.1)return;
  o.angle=Math.atan2(v[0],v[2])/deg;o.elevation=-Math.asin(C.clamp(v[1]/dist,-1,1))/deg;
  o.at=cam.pos.map((n,i)=>n+v[i]*o.distance/dist);
  o.side=0;o.shiftY=360;k.selected=-1;
  k.focus={...C.newFocus(),mode:'subject',amount:k.focus.amount||42,id:p.id,distance:C.clamp(dist,.1,4096)};
  if(editing)apply(k);
 }
 function command(act,value){
  if(stopped||d.loading||d.staging?.busy?.())return;
  d.nav.release();d.history?.flush();write();
  const k=chosen();let msg='',scroll=false;
  if(act==='select'){
   depart();active=value||'';mini=true;
   if(!chosen())active='';
  }else if(act==='add'||act==='copy'){
   if(items.length>=limit)return note('当前工程最多放置 16 台摄像机');
   const from=act==='copy'&&k?clone(k):editing&&main?clone(main):capture();
   depart();
   const fresh={...from,id:uid(),name:nextName(),locked:false};
   if(act==='copy')for(const r of Object.values(d.objects||{}))if(r.except?.includes(k.id))r.except.push(fresh.id);
   items.push(fresh);active=fresh.id;mini=true;msg='已将 '+fresh.name+' 设为输出机位';
   if(act==='add'){d.pane='camera';scroll=true}
  }else if(act==='coord'){
   if(k?.locked)return;
   const o=optics().opt,[i,n]=value,cam=C.orbitCamera(o);
   if(!Number.isFinite(n)){position();return}
   const v=C.clamp(n-d.data.origin[i],-4096,4096);
   o.at[i]+=v-cam.pos[i];(remote()||d).selected=-1;
  }else if(act==='mm'){
   if(k?.locked)return;
   optics().opt.f=value*1280/36;(remote()||d).selected=-1;
  }else if(k){
   if(act==='pilot'){
    if(editing)depart();
    else if(k.locked){apply(k);msg='已复制锁定机位到主视角'}
    else enter();
    d.pane='camera';scroll=true;
   }else if(act==='monitor'){d.pane='camera';scroll=true}
   else if(act==='lock'){depart();k.locked=!k.locked}
   else if(act==='remove'&&!k.locked){
    depart();
    for(const r of Object.values(d.objects||{}))if(r.except)r.except=r.except.filter(v=>v!==k.id);
    items=items.filter(v=>v!==k);active=items.find(v=>v.dim===dim())?.id||'';
   }else if(act==='rename'){k.name=String(value).replace(/[<>\u0000-\u001f]/g,'').trim().slice(0,36)||k.name}
   else if(act==='update'&&!k.locked&&!editing){Object.assign(k,capture());msg='已更新 '+k.name}
   else if(act==='watch'&&!k.locked)watch(k);
   else if(act==='hide')mini=!mini;
   else if(act==='guide')guide=!guide;
  }
  last='';controls();d.history?.flush();d.render();note(msg);
  if(scroll)pane.closest('.space-inspector').scrollTop=0;
  $('worldview').focus({preventScroll:true});
 }
 $('camera-active').onchange=e=>command('select',e.target.value);
 function click(e){
  const b=e.target.closest('[data-rig],[data-shot-id],[data-mm]');if(!b||b.disabled)return;
  if(b.dataset.shotId){command('select',b.dataset.shotId);command('monitor')}
  else if(b.dataset.mm)command('mm',Number(b.dataset.mm));
  else command(b.dataset.rig);
 }
 body.addEventListener('click',click);
 let pinKey='';
 function paint(live=false){
  if(stopped||!d.frame)return;
  position();const k=chosen();
  const hidden=!guide||d.picking||!!editing||d.pane==='light'||d.pane==='sky'||!items.length;
  if(hidden!==markers.hasAttribute('hidden'))markers.toggleAttribute('hidden',hidden);
  if(!hidden){
   // Keep the interactive SVG nodes alive across frames. Rebuilding them
   // on pointer-down could lose a click as the preview refines.
   const key=JSON.stringify([k?.id,items.map(t=>[t.id,t.name])]);
   if(pinKey!==key){
    markers.innerHTML=items.map(t=>`<g stroke="${t===k?'#62f4cd':'#acbfff'}" stroke-width="2.4"><path fill="none"/>
     <g data-shot-id="${esc(t.id)}"><title>${esc(t.name)} · 设为输出机位</title>
      <rect x="-18" y="-13" width="36" height="26" rx="5" fill="#101c33"/><circle r="8" fill="#244c6a"/>
      <text stroke="#081221" stroke-width="5" paint-order="stroke" text-anchor="middle" y="-22" fill="white" font-size="19">${esc(t.name)}</text></g></g>`).join('');
    pinKey=key;
   }
   for(const [i,t] of items.entries()){
    const node=markers.children[i],cam=C.orbitCamera(current(t).opt),q=C.projectPoint(d.frame.cam,cam.pos);
    if(t.dim!==dim()||t.hidden||q.forward<.15||q.x<0||q.x>1280||q.y<0||q.y>720){node.style.display='none';continue}
    node.style.display='';
    const vertices=[[0,0],[1280,0],[1280,720],[0,720]].map(([x,y])=>C.projectPoint(d.frame.cam,C.unprojectPoint(cam,x,y,.65)));
    const path=vertices.every(u=>u.forward>.1)?vertices.map(u=>'M'+q.x+','+q.y+' L'+u.x+','+u.y).join(' ')+ ' M'+vertices.map(u=>u.x+','+u.y).join(' L')+' Z':'';
    node.firstElementChild.setAttribute('d',path);
    node.lastElementChild.setAttribute('transform',`translate(${q.x} ${q.y})`);
   }
  }
  if(!k||monitor.hidden||live)return;
  const token=JSON.stringify([k,d.buildRevision,d.outputProfile,d.objects,d.stands,d.teams,d.draft.actors,d.draft.labels,d.tune,d.sky,d.weather,d.finish,d.profile,d.draft.look,$('match-light').checked]);
  if(token===last)return;
  last=token;const id=++serial;
  clearTimeout(delay);delay=setTimeout(async()=>{
   if(stopped||id!==serial)return;
   // A quick Save can span the debounce window. Let the return to the
   // editor retry the exact same camera instead of caching an empty image.
   if(monitor.hidden||d.loading){last='';return}
   try{
    const scene=output(),image=await preview(scene);
    if(!stopped&&image&&id===serial&&!monitor.hidden)monitor.querySelector('canvas').getContext('2d').drawImage(image,0,0,320,180);
    else if(id===serial)last='';
   }catch{last='';monitor.querySelector('span').textContent='监看暂不可用'}
  },170);
 }
 function map(g,u){
  if(!guide)return;
  for(const k of items){
   if(k.dim!==dim()||k.hidden||k.id===editing)continue;
   const cam=C.orbitCamera(current(k).opt),[x,,z]=cam.pos,a=cam.yaw*deg,offset=Math.atan(640/cam.f);
   g.save();g.strokeStyle=k.id===active?'#70ffd6':'#ffe993';g.lineWidth=u*1.2;
   g.beginPath();g.moveTo(x,z);g.arc(x,z,u*13,Math.PI/2-a-offset,Math.PI/2-a+offset);g.closePath();g.stroke();
   g.fillStyle=g.strokeStyle;g.beginPath();g.arc(x,z,u*2.7,0,Math.PI*2);g.fill();g.restore();
  }
 }
 load(initial);
 function patch(id,change){
  const k=items.find(t=>t.id===id);if(!k||stopped||d.loading)return;
  d.nav.release();d.history.flush();write();
  if(change.locked&&id===editing)depart();
  if(typeof change.hidden==='boolean')k.hidden=change.hidden;
  if(typeof change.locked==='boolean')k.locked=change.locked;
  if(change.name)k.name=change.name.slice(0,36);
  last='';controls();d.history.flush();d.render();
 }
 return {list:()=>items.filter(k=>k.dim===dim()),active:()=>active,patch,save,load,output,settings,lens,paint,map,grid,command,remote,optics,changed,close(){stopped=true;clearTimeout(delay);body.removeEventListener('click',click)}};
};
})();
