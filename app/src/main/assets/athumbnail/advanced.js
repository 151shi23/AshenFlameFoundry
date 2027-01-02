/* Non-destructive path editor. Work copies live only in this dialog.
   Applying all edited subjects makes a single undo step in the main editor. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,P=C.pen,{$,esc,icon,btn}=A;
const button=(key,title,symbol='')=>`<button type="button" data-pen="${key}">${icon(symbol)}${title}</button>`;
const tick=(key,title,checked=false)=>`<label class="atelier-check"><input id="pen-${key}" type="checkbox" ${checked?'checked':''}>${title}</label>`;
const number=(key,title,max)=>`<label>${title}<input type="number" id="pen-${key}" min="0" max="${max}" step="0.1"></label>`;
function advanced(){
 const s=A.s,targets=[
  ...s.actors.filter(a=>a.visible).map(a=>({id:a.id,name:a.name,src:a})),
  ...(s.army.show?[{id:'army',name:'人群',src:s.army}]:[]),
  ...s.labels.filter(l=>l.visible).map(l=>({id:l.uid,name:C.elementName(l)||'图片',src:l}))
 ];
 if(!targets.length){A.toast('先添加或显示一个人物、人群或元素，再来绘制蒙版。');return}
 for(const d of targets){d.work=P.read(d.src.mask);d.initial=JSON.stringify(d.work)}
 let active=targets.find(v=>v.id===A.selection)||targets[0],work=active.work,part=work.parts.length-1,idx=-1;
 const menu=targets.map((d,i)=>`<option value="${i}">${esc(d.name)}${targets.some((v,j)=>j!==i&&v.name===d.name)?' · '+(i+1):''}</option>`).join('');
 A.modal('进阶设置 · 钢笔蒙版',`<div class="atelier pen-editor" id="pen-editor">
  <div class="atelier-main">
   <div class="atelier-tools">${button('pen','钢笔','pen')}${button('rect','矩形','grid')}${button('oval','椭圆','focus')}${button('move','移动路径','move')}
    <span class="fill"></span>${button('undo','撤销','undo')}${button('redo','重做','redo')}
   </div>
   <div class="atelier-stage" id="pen-stage"><canvas id="pen-canvas" tabindex="0" aria-label="绘制蒙版路径，单击放置锚点，按住拖动绘制曲线"></canvas></div>
   <div class="atelier-tools lower">${button('zoom-out','','minus')}<output id="pen-scale"></output>${button('zoom-in','','plus')}${button('fit','适应','maximize')}<span class="fill"></span>
    ${tick('outlines','显示路径',true)}${tick('tint','遮挡区')}${button('compare','原图','eye')}
   </div>
  </div>
  <aside class="atelier-inspector scroll">
   <label class="atelier-label">蒙版对象<select id="pen-target">${menu}</select></label>
   <div class="atelier-section">
    <div class="atelier-sub"><b>路径</b><span class="fill"></span><small id="pen-counter"></small></div>
    <div id="pen-paths"></div>
    <div class="atelier-actions">${button('finish','闭合路径','check')}${button('new','新路径','plus')}</div>
    <div class="atelier-actions">${button('drop','删此路径')}${button('clear','清空蒙版')}</div>
    <p class="atelier-hint">闭合区域会被隐藏。在里面再画一个闭合区域，可以挖空。</p>
   </div>
   <div class="atelier-section">
    <div class="atelier-sub"><b>锚点</b><span class="fill"></span><small id="pen-active"></small></div>
    <div class="atelier-coords">${number('x','X',1280)}${number('y','Y',720)}</div>
    <div class="atelier-actions">${button('smooth','转为曲线')}${button('remove','删锚点')}</div>
   </div>
   <div class="atelier-section">
    <div class="atelier-actions">${tick('enabled','启用蒙版',true)}${tick('invert','反选')}</div>
    <label class="atelier-sub" for="pen-feather">边缘羽化<span class="fill"></span><output id="pen-radius"></output></label>
    <input id="pen-feather" type="range" min="0" max="48" step=".5">
   </div>
  </aside>
 </div>`,`<span class="atelier-help" id="pen-help" role="status"></span><span class="fill"></span>${btn('close','取消')}<button class="primary" id="pen-apply">${icon('check')}应用蒙版</button>`,1400);
 const stage=$('pen-stage'),canvas=$('pen-canvas'),g=canvas.getContext('2d'),modal=$('modal'),controller=new AbortController();
 let tool='pen',zoom=1,pan=[0,0],width=0,height=0,scale=1,offset=[0,0],density=1,space=false;
 let drag=null,cursor=null,beforeRange=null,raf=0,compare=false,dirty=true,still=null;
 const picture=C.canvas(1280,720),untouched=C.canvas(1280,720),absent=C.canvas(1280,720);
 const undo=[],redo=[],q=k=>modal.querySelector('[data-pen="'+k+'"]');
 const current=()=>work.parts[part],selected=()=>current()?.points[idx],total=()=>work.parts.reduce((n,p)=>n+p.points.length,0);
 const more=(n=1)=>total()+n<=256,room=()=>work.parts.length<12;
 const opened=(n=part)=>work.open&&n===work.parts.length-1;
 const snap=()=>({active,data:structuredClone(work),part,idx});
 const resetView=()=>{zoom=1;pan=[0,0];draw()};
 const dpr=()=>Math.min(window.devicePixelRatio||1,2);
 const action=(message='')=>{
  $('pen-help').textContent=message||(!work.parts.length?'单击放点，按住拖动拉出曲线。滚轮缩放，空格拖动画布。':work.open?'点第一个锚点或按 Enter 闭合。按 Backspace 退回一点。':'拖动锚点或控制柄，Alt 单独调一侧。单击曲线可加点。');
 };
 function commit(prev){
  if(JSON.stringify(prev.data)===JSON.stringify(prev.active.work))return false;
  undo.push(prev);if(undo.length>80)undo.shift();redo.length=0;return true;
 }
 function change(fn){
  const prev=snap();fn();commit(prev);update(true);
 }
 function restore(from,to){
  const item=from.pop();if(!item)return;
  const dst=item.active;
  to.push({active:dst,data:structuredClone(dst.work),part:dst===active?part:dst.work.parts.length-1,idx:dst===active?idx:-1});
  dst.work=item.data;activate(dst,item.part,item.idx);
 }
 function activate(d,pathIndex=d.work.parts.length-1,pointIndex=-1){
  active=d;work=d.work;part=pathIndex;idx=pointIndex;
  still=null;drag=null;cursor=null;beforeRange=null;tool='pen';update(true);
 }
 function update(scene=false){
  const has=!!selected(),p=current();
  for(const k of ['pen','move','rect','oval']){const b=q(k);b.setAttribute('aria-pressed',tool===k);b.disabled=work.open&&k!=='pen'}
  $('pen-target').value=String(targets.indexOf(active));
  $('pen-target').disabled=work.open||!!drag;
  $('pen-counter').textContent=work.parts.length+' 条 · '+total()+' 点';
  $('pen-paths').innerHTML=work.parts.map((p,i)=>`<button data-path="${i}" aria-pressed="${i===part}" ${work.open&&i!==part?'disabled':''}>${i+1}${opened(i)?' …':''}</button>`).join('');
  $('pen-active').textContent=has?'第 '+(idx+1)+' 点':'未选择';
  for(const [i,k] of ['x','y'].entries()){
   const input=$('pen-'+k);input.disabled=!has;input.value=has?+selected()[i].toFixed(2):'';
  }
  $('pen-enabled').checked=work.enabled;$('pen-invert').checked=work.invert;
  $('pen-feather').value=work.feather;$('pen-radius').textContent=work.feather+' px';
  $('pen-feather').style.setProperty('--pct',100*work.feather/48+'%');
  q('smooth').textContent=has&&p.handles[idx].some(Boolean)?'转为尖角':'转为曲线';
  q('smooth').disabled=!has||p.points.length<3;q('remove').disabled=!has;
  q('undo').disabled=!undo.length;q('redo').disabled=!redo.length;
  q('finish').disabled=!opened()||p.points.length<3;
  q('new').disabled=work.open||!room()||!more(3);q('drop').disabled=!p;q('clear').disabled=!work.parts.length;
  q('compare').setAttribute('aria-pressed',compare);
  $('pen-apply').disabled=work.open&&p.points.length<3;
  action();draw(scene);
 }
 function mapState(mode){
  const convert=obj=>{
   const d=targets.find(v=>v.src===obj);if(!d)return obj;
   if(d===active&&mode==='absent')return {...obj,show:false,visible:false};
   const mask=d===active&&mode==='unmasked'?null:P.write(d.work);
   return {...obj,mask};
  };
  return {...s,actors:s.actors.map(convert),army:convert(s.army),labels:s.labels.map(convert)};
 }
 function render(dest,mode){
  const state=mapState(mode);
  C.drawCover(dest,state,A.background,1280,'',false,C.multiCast(state)?C.castThumbnail:undefined);
 }
 function draw(scene=false){
  dirty||=scene;
  if(!raf)raf=requestAnimationFrame(paint);
 }
 function layout(){
  width=stage.clientWidth;height=stage.clientHeight;density=dpr();
  canvas.width=Math.max(1,Math.round(width*density));canvas.height=Math.max(1,Math.round(height*density));draw();
 }
 const at=(x,y)=>[x*scale+offset[0],y*scale+offset[1]];
 const screen=e=>{const r=canvas.getBoundingClientRect();return [e.clientX-r.left,e.clientY-r.top]};
 const coord=e=>{const [x,y]=screen(e);return [(x-offset[0])/scale,(y-offset[1])/scale]};
 function paint(){
  raf=0;if(!canvas.isConnected||!width||!height)return;
  scale=Math.min(width/1280,height/720)*zoom;
  const bound=[1280*scale,720*scale];
  pan=pan.map((d,i)=>{const rest=Math.max(0,(bound[i]-[width,height][i])/2);return C.clamp(d,-rest,rest)});
  offset=[(width-bound[0])/2+pan[0],(height-bound[1])/2+pan[1]];
  $('pen-scale').textContent=Math.round(zoom*100)+'%';
  q('zoom-in').disabled=zoom>=10;q('zoom-out').disabled=zoom<=1;
  g.setTransform(density,0,0,density,0,0);g.clearRect(0,0,width,height);
  try{
   if(dirty&&!compare){
    // While dragging a point, re-use the two composited endpoints. A still
    // frame, confirmation and every export always execute the full pass.
    if((drag&&drag.kind!=='pan'||beforeRange)&&P.write(work)){
     if(still!==active){render(untouched,'unmasked');render(absent,'absent');still=active}
     const ctx=picture.getContext('2d');ctx.clearRect(0,0,1280,720);ctx.drawImage(absent,0,0);
     C.paintMasked(ctx,P.write(work),c=>c.drawImage(untouched,0,0));
    }else render(picture,'actual');
    dirty=false;
   }
   if(compare&&still!==active){render(untouched,'unmasked');render(absent,'absent');still=active}
  }catch(e){action(e.message);return}
  g.save();g.translate(...offset);g.scale(scale,scale);g.beginPath();g.rect(0,0,1280,720);g.clip();
  g.imageSmoothingEnabled=zoom<3;g.drawImage(compare?untouched:picture,0,0);
  const show=$('pen-outlines').checked&&!compare;
  if(!compare&&$('pen-tint').checked){
   const path=new Path2D();if(work.invert)path.rect(0,0,1280,720);
   work.parts.forEach((p,i)=>{if(!opened(i))C.maskContour(path,p)});
   g.fillStyle='#f34b744d';g.fill(path,'evenodd');
  }
  g.restore();
  canvas.style.cursor=space||drag?.kind==='pan'?'grab':tool==='move'?'move':'crosshair';
  if(!show)return;
  g.save();g.lineJoin='round';
  for(const [i,p] of work.parts.entries()){
   const path=new Path2D();C.maskContour(path,p,!opened(i));
   g.save();g.translate(...offset);g.scale(scale,scale);
   g.strokeStyle='#07162bd4';g.lineWidth=3/scale;g.stroke(path);
   g.strokeStyle=i===part?'#71f0e0':'#bcd0ff';g.lineWidth=1.45/scale;g.stroke(path);g.restore();
  }
  const p=current();
  if(p){
   if(opened()&&cursor&&!drag&&p.points.length){
    g.save();g.setLineDash([4,4]);g.strokeStyle='#ccecff';g.lineWidth=1.3;g.beginPath();g.moveTo(...at(...p.points.at(-1)));g.lineTo(...at(...cursor));g.stroke();g.restore();
   }
   if(selected()){
    const center=at(...selected());
    for(const k of [0,2]){
     const h=p.handles[idx],pt=at(selected()[0]+h[k],selected()[1]+h[k+1]);
     if(Math.hypot(h[k],h[k+1])*scale<1)continue;
     g.beginPath();g.moveTo(...center);g.lineTo(...pt);g.strokeStyle='#fff';g.lineWidth=1.2;g.stroke();
     g.beginPath();g.arc(...pt,4.3,0,2*Math.PI);g.fillStyle='#ffcf69';g.fill();g.strokeStyle='#442c22';g.stroke();
    }
   }
   p.points.forEach((pt,i)=>{
    const [x,y]=at(...pt),r=i===idx?5.3:4;
    g.fillStyle=i===idx?'#77ffdf':'#fff';g.strokeStyle='#163553';g.lineWidth=1.6;g.beginPath();
    if(i===0&&opened())g.arc(x,y,5.5,0,2*Math.PI);else g.rect(x-r,y-r,r*2,r*2);
    g.fill();g.stroke();
   });
  }
  g.restore();
 }
 function endPath(){
  if(!opened())return true;
  if(current().points.length<3){action('还需要至少三个锚点才能闭合。');return false}
  change(()=>{work.open=false;cursor=null});return true;
 }
 function dropPath(){
  work.parts.splice(part,1);part=Math.min(part,work.parts.length-1);idx=-1;work.open=false;cursor=null;
 }
 function removePoint(){
  const p=current();if(!selected())return;
  change(()=>{
   p.points.splice(idx,1);p.handles.splice(idx,1);
   if(p.points.length<=0)dropPath();
   else{
    if(p.points.length<3){work.parts.push(...work.parts.splice(part,1));part=work.parts.length-1;work.open=true}
    idx=Math.min(idx,p.points.length-1);tool='pen';
   }
  });
 }
 function zoomAt(factor,anchor=[width/2,height/2]){
  const next=C.clamp(zoom*factor,1,10);
  pan=pan.map((v,i)=>v+(anchor[i]-[width,height][i]/2-v)*(1-next/zoom));
  zoom=next;draw();
 }
 function command(key){
  if(drag)return;
  if(['rect','oval','move','pen'].includes(key)){
   tool=key;compare=false;$('pen-outlines').checked=true;update();return;
  }
  if(key==='undo'||key==='redo')return key==='undo'?restore(undo,redo):restore(redo,undo);
  if(key==='clear'&&work.parts.length)change(()=>{work.parts=[];idx=part=-1;work.open=false});
  if(key==='drop'&&current())change(dropPath);
  if(key==='remove')removePoint();
  if(key==='smooth'&&selected())change(()=>P.smooth(current(),idx));
  if(key==='finish')endPath();
  if(key==='new'){part=idx=-1;tool='pen';compare=false;$('pen-outlines').checked=true;update();action('在画面上放置新路径的第一个点。')}
  if(key==='zoom-in')zoomAt(1.4);
  if(key==='zoom-out')zoomAt(1/1.4);
  if(key==='fit')resetView();
  if(key==='compare'){compare=!compare;update()}
  if(key==='apply'){
   if(!endPath())return;
   const edited=targets.filter(v=>v.initial!==JSON.stringify(v.work));
   if(edited.length)A.change(()=>{
    for(const d of edited){
     const mask=P.write(d.work);
     if(mask)d.src.mask=structuredClone(mask);else delete d.src.mask;
    }
    A.selectObject(active.id,false);
   });
   A.close();
  }
 }
 function down(e){
  if(drag||![0,1,2].includes(e.button))return;
  e.preventDefault();canvas.focus({preventScroll:true});
  const pt=coord(e),start=P.xy(pt),prev=snap(),base={prev,start,pointer:e.pointerId};
  const begin=(kind,extra={})=>{
   drag={...base,kind,...extra};canvas.setPointerCapture(e.pointerId);
   update(kind!=='pan');
  };
  if(e.button!==0||space){begin('pan',{view:screen(e),pan});return}
  if(compare||!$('pen-outlines').checked){compare=false;$('pen-outlines').checked=true;update()}
  if(Math.hypot(...P.diff(pt,start))*scale>7)return;
  if(tool==='rect'||tool==='oval'){
   if(!room()||!more(4)){action('蒙版路径数量已达上限。');return}
   part=work.parts.push(P.shape(start,start,tool==='oval'))-1;idx=-1;begin('shape');return;
  }
  const threshold=9/scale,near=p=>Math.hypot(...P.diff(pt,p))<=threshold;
  if(selected()&&tool!=='move'){
   const h=current().handles[idx];
   for(const k of [0,2])if(Math.hypot(h[k],h[k+1])*scale>3&&near(P.pair(selected(),h.slice(k,k+2)))){
    begin('handle',{side:k,split:e.altKey});return;
   }
  }
  const order=work.open||part===-1?[part]:[part,...work.parts.map((_,i)=>i).filter(i=>i!==part)];
  let segment;
  for(const n of order){
   const p=work.parts[n];if(!p)continue;
   const i=p.points.findIndex(near);
   if(tool==='move')continue;
   if(i>=0){
    part=n;idx=i;
    if(i===0&&opened()&&p.points.length>=3){endPath();return}
    if(e.detail>=2&&p.points.length>=3){command('smooth');return}
    if(e.altKey){p.handles[i]=P.empty();begin('handle',{side:2,split:false,create:true});return}
    begin('point',{position:p.points[i]});return;
   }
   if(!opened(n)){
    const hit=P.hitEdge(p,pt,7/scale);
    if(hit&&(!segment||hit.d<segment.d))segment={...hit,n};
   }
  }
  if(tool==='move'){
   for(let n=work.parts.length-1;n>=0;n--){
    const p=work.parts[n];
    if(!C.maskedAt({...p,mode:'pen'},...pt))continue;
    part=n;break;
   }
   if(!current()){action('请先选择或绘制一条路径。');return}
   begin('path',{points:structuredClone(current().points)});return;
  }
  if(segment){
   const p=work.parts[segment.n];
   if(!more()||p.points.length>=96){action('这条路径已达锚点数量上限。');return}
   const index=P.insert(p,segment.i,segment.t);
   if(index>=0){part=segment.n;idx=index;begin('point',{position:p.points[idx]})}
   return;
  }
  if(!work.open){
   if(!room()||!more(3)){action('蒙版路径数量已达上限。');return}
   part=work.parts.push(P.path())-1;work.open=true;
  }
  if(current().points.length>=96||!more()){action('请在这里闭合路径，或删除一些锚点。');return}
  const p=current();idx=p.points.push(start)-1;p.handles.push(P.empty());
  begin('handle',{side:2,create:true});
 }
 function move(e){
  if(!drag){if(opened()){cursor=P.xy(coord(e));draw()}return}
  if(e.pointerId!==drag.pointer)return;
  e.preventDefault();
  const now=coord(e),delta=P.diff(now,drag.start);
  if(drag.kind==='pan'){
   pan=P.pair(drag.pan,P.diff(screen(e),drag.view));draw();return;
  }
  if(drag.kind==='shape')work.parts[part]=P.shape(drag.start,P.xy(now),tool==='oval');
  if(drag.kind==='point'){
   if(e.shiftKey)delta[Math.abs(delta[0])<Math.abs(delta[1])?0:1]=0;
   if(Math.hypot(...delta)*scale>1)current().points[idx]=P.xy(P.pair(drag.position,delta));
  }
  if(drag.kind==='path'){
   const shift=delta.map((d,i)=>{
    const coords=drag.points.map(p=>p[i]);
    return C.clamp(d,-Math.min(...coords),(i?720:1280)-Math.max(...coords));
   });
   current().points=drag.points.map(p=>P.xy(P.pair(p,shift)));
  }
  if(drag.kind==='handle'){
   const v=P.diff(now,selected());
   const length=Math.hypot(...v);
   if(e.shiftKey){
    const angle=Math.round(Math.atan2(v[1],v[0])*12/Math.PI)*Math.PI/12;
    v[0]=length*Math.cos(angle);v[1]=length*Math.sin(angle);
   }
   if(!drag.create||length*scale>=3)P.handles(current(),idx,drag.side,v,drag.split||e.altKey&&!drag.create);
  }
  draw(true);
 }
 function up(e){
  if(!drag||e.pointerId!==drag.pointer)return;
  const d=drag;
  if(e.type==='pointerup'&&d.kind!=='pan'&&d.kind!=='handle')move(e);
  drag=null;if(canvas.hasPointerCapture(e.pointerId))canvas.releasePointerCapture(e.pointerId);
  if(d.kind==='pan'){draw();return}
  const dims=work.parts[part]?.points;
  if(e.type==='pointercancel'||d.kind==='shape'&&[0,1].some(i=>{
   const pts=dims.map(v=>v[i]);return (Math.max(...pts)-Math.min(...pts))*scale<3;
  })){
   active.work=d.prev.data;activate(active,d.prev.part,d.prev.idx);return;
  }
  if(d.kind==='shape')tool='pen';
  commit(d.prev);update(true);
 }
 const on=(target,event,fn,opts={})=>target.addEventListener(event,fn,{...opts,signal:controller.signal});
 on(canvas,'pointerdown',down);on(canvas,'pointermove',move);
 for(const key of ['pointerup','pointercancel','lostpointercapture'])on(canvas,key,up);
 on(canvas,'pointerleave',()=>{cursor=null;draw()});
 on(canvas,'contextmenu',e=>e.preventDefault());
 on(canvas,'wheel',e=>{e.preventDefault();zoomAt(Math.exp(-e.deltaY*.0016),screen(e))},{passive:false});
 on(modal,'click',e=>{
  const el=e.target.closest('button');if(!el)return;
  if(el.dataset.pen)command(el.dataset.pen);
  if(el.id==='pen-apply')command('apply');
  if(el.dataset.path!=null){part=+el.dataset.path;idx=-1;update()}
 });
 on($('pen-target'),'change',e=>activate(targets[+e.target.value]));
 for(const [i,k] of ['x','y'].entries())on($('pen-'+k),'change',e=>{
  if(selected()&&e.target.value!=='')change(()=>{const pt=[...selected()];pt[i]=+e.target.value;current().points[idx]=P.xy(pt)});
 });
 for(const k of ['enabled','invert'])on($('pen-'+k),'change',e=>change(()=>work[k]=e.target.checked));
 for(const k of ['tint','outlines'])on($('pen-'+k),'change',()=>draw());
 on($('pen-feather'),'input',e=>{
  beforeRange??=snap();work.feather=+e.target.value;
  $('pen-radius').textContent=work.feather+' px';e.target.style.setProperty('--pct',100*work.feather/48+'%');draw(true);
 });
 on($('pen-feather'),'change',()=>{if(beforeRange){commit(beforeRange);beforeRange=null;update(true)}});
 on(modal,'keydown',e=>{
  if(e.isComposing||e.target.matches('input,select,textarea'))return;
  const key=e.key.toLowerCase(),cmd=e.ctrlKey||e.metaKey;
  if(key===' '&&!e.target.matches('button')){e.preventDefault();space=true;draw();return}
  if(drag)return;
  if(cmd&&(key==='z'||key==='y'))command(key==='z'&&!e.shiftKey?'undo':'redo');
  else if(key==='backspace'||key==='delete'){if(idx===-1&&opened())idx=current().points.length-1;removePoint()}
  else if(key==='enter'&&opened())endPath();
  else if(key==='p')command('pen');
  else if(key==='h'){$('pen-outlines').checked=!$('pen-outlines').checked;draw()}
  else if(key.startsWith('arrow')&&selected()){
   change(()=>{
    const [x,y]=selected(),k=e.shiftKey?10:1;
    current().points[idx]=P.xy([x+k*((key==='arrowright')-(key==='arrowleft')),y+k*((key==='arrowdown')-(key==='arrowup'))]);
   });
  }else return;
  e.preventDefault();
 });
 on(window,'keyup',e=>{if(e.key===' '){space=false;draw()}});
 on(window,'blur',()=>{space=false});
 const observer=new ResizeObserver(layout);observer.observe(stage);
 A.disposePanel=()=>{
  controller.abort();observer.disconnect();cancelAnimationFrame(raf);
  for(const c of [picture,untouched,absent])c.width=c.height=1;
 };
 layout();update(true);canvas.focus({preventScroll:true});
}
A.advancedActions={advanced};
})();
