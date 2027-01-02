/* Pixel objects use ordinary embedded, lossless PNG layers. Only apply
   allocates a new file. A cancelled stroke or dialogue leaves no project data. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,icon,btn,esc}=A;
const palette=['ffffff','c9d4ec','828da6','485368','222936','10141d','ffe480','ffb445','d17235','954933','633c31','3f292b','ff9eaa','ff4c62','bd2443','9c51e3','e799ff','61339c','a9ff91','50c968','168568','5af1ec','2396f5','324fda'];
const tools={pen:'画笔',eraser:'橡皮',fill:'填色',pick:'取色',line:'直线',rect:'矩形'};
const hotkeys={b:'pen',e:'eraser',f:'fill',i:'pick',l:'line',r:'rect'};
function open(original=null){
 const img=original&&C.images.get(original.file);
 if(original&&(!img||img.width!==img.height||![16,32,64].includes(img.width)))return A.warn('像素画尺寸无效');
 if(!original&&A.s.labels.length>=120)return A.warn('当前封面最多放 120 个元素');
 const n=img?.width||32;
 const toolset=Object.entries(tools).map(([k,v],i)=>'<button data-px="'+k+'" title="'+v+' ('+Object.keys(hotkeys)[i].toUpperCase()+')">'+v+'</button>').join('');
 A.modal(original?'编辑像素对象':'绘制像素对象',
  '<div id="pixel-editor"><div class="pixel-column"><div class="pixel-top">'+
  '<select id="pixel-size" aria-label="网格尺寸">'+A.option({16:'16 × 16',32:'32 × 32',64:'64 × 64'},n)+'</select>'+
  '<button id="pixel-undo" title="撤销 Ctrl+Z">'+icon('undo')+'</button><button id="pixel-redo" title="重做 Ctrl+Y">'+icon('redo')+'</button>'+
  '<span class="fill"></span><output id="pixel-xy"></output><button aria-pressed="true" id="pixel-grid">'+icon('grid')+'网格</button></div>'+
  '<div id="pixel-board"><canvas id="pixel-paint" width="'+n+'" height="'+n+'" tabindex="0" aria-label="像素画布，左键绘制、右键擦除、Alt 取色"></canvas></div></div>'+
  '<aside><label>图层名称<input id="pixel-name" type="text" maxlength="32" value="'+esc(original?.name||C.i18n.text('像素画'))+'"></label>'+
  A.section('工具')+'<div class="pixel-tools">'+toolset+'</div>'+
  '<div class="pixel-top"><input id="pixel-ink" type="color" aria-label="画笔颜色" value="#5af1ec"><input id="pixel-hex" aria-label="色值" value="#5AF1EC" maxlength="7">'+
  '<select id="pixel-brush" aria-label="笔刷大小">'+A.option({1:'1 px',2:'2 px',3:'3 px',4:'4 px'},1)+'</select></div>'+
  '<div class="pixel-palette">'+palette.map(c=>'<button aria-label="#'+c+'" title="#'+c+'" style="--color:#'+c+'" data-ink="#'+c+'"></button>').join('')+'</div>'+
  '<div class="pixel-top"><button id="pixel-mirror" aria-pressed="false">'+icon('mirror')+'对称绘制</button><button id="pixel-clear">清空</button></div>'+
  '<div class="pixel-last"><canvas id="pixel-thumb" width="'+n+'" height="'+n+'"></canvas><div><b>透明底预览</b>'+A.note('右键擦除，按住 Alt 取色。应用后可双击图层再次编辑。')+'</div></div>'+
  '</aside></div>',
  '<span id="pixel-message" role="status"></span><span class="fill"></span>'+btn('close','取消')+'<button class="primary" id="pixel-apply">'+icon('check')+(original?'应用更改':'加入画布')+'</button>',850);
 const root=$('pixel-editor'),canvas=$('pixel-paint'),preview=$('pixel-thumb'),g=canvas.getContext('2d',{willReadFrequently:true});
 const grid=$('pixel-board'),ink=$('pixel-ink'),hex=$('pixel-hex'),brush=$('pixel-brush'),size=$('pixel-size');
 const undo=[],redo=[];let mode='pen',mirror=false,stroke=null,saving=false;
 const snapshot=()=>g.getImageData(0,0,canvas.width,canvas.height);
 function sync(){
  const w=canvas.width;
  grid.style.setProperty('--cell',100/w+'%');
  preview.width=preview.height=w;preview.getContext('2d').drawImage(canvas,0,0);
  $('pixel-undo').disabled=!undo.length;$('pixel-redo').disabled=!redo.length;
  for(const el of root.querySelectorAll('[data-px]'))el.setAttribute('aria-pressed',el.dataset.px===mode);
  for(const el of root.querySelectorAll('[data-ink]'))el.setAttribute('aria-pressed',el.dataset.ink===ink.value);
  $('pixel-mirror').setAttribute('aria-pressed',mirror);
  canvas.style.cursor=mode==='pick'?'copy':'crosshair';
 }
 const restore=p=>{canvas.width=canvas.height=p.width;size.value=p.width;g.putImageData(p,0,0);sync()};
 const record=p=>{
  const b=snapshot();
  if(p.width===b.width&&p.data.every((v,i)=>b.data[i]===v))return sync();
  undo.push(p);redo.length=0;if(undo.length>100)undo.shift();sync();
 };
 const history=(from,to)=>{if(!stroke&&from.length){to.push(snapshot());restore(from.pop())}};
 function color(c){
  if(/^#?[0-9a-f]{6}$/i.test(c))ink.value='#'+c.slice(-6);
  hex.value=ink.value.toUpperCase();
  if(mode==='pick'||mode==='eraser')mode='pen';sync();
 }
 const coord=e=>{
  const r=canvas.getBoundingClientRect(),w=canvas.width;
  return [C.clamp(Math.floor((e.clientX-r.left)*w/r.width),0,w-1),C.clamp(Math.floor((e.clientY-r.top)*w/r.height),0,w-1)];
 };
 const reflected=(x,y,fn)=>{fn(x,y);if(mirror)fn(canvas.width-1-x,y)};
 function dot(x,y){
  const w=Number(brush.value),left=x-Math.floor(w/2),top=y-Math.floor(w/2);
  const draw=i=>{if(stroke.tool==='eraser')g.clearRect(i,top,w,w);else{g.fillStyle=ink.value;g.fillRect(i,top,w,w)}};
  draw(left);if(mirror)draw(canvas.width-w-left);
 }
 function line([x,y],[X,Y]){
  const n=Math.max(Math.abs(X-x),Math.abs(Y-y))||1;
  for(let i=0;i<=n;i++)dot(Math.round(x+(X-x)*i/n),Math.round(y+(Y-y)*i/n));
 }
 function fill(x,y){
  const img=snapshot(),px=new Uint32Array(img.data.buffer),w=img.width;
  const s=y*w+x,original=px[s],stack=[s];
  const rgb=ink.value.slice(1).match(/../g).map(v=>parseInt(v,16));
  const value=new Uint32Array(Uint8Array.of(...rgb,255).buffer)[0];
  if(original===value)return;
  while(stack.length){
   const i=stack.pop();if(px[i]!==original)continue;
   px[i]=value;
   if(i%w)stack.push(i-1);if(i%w<w-1)stack.push(i+1);
   if(i>=w)stack.push(i-w);if(i<w*(w-1))stack.push(i+w);
  }
  g.putImageData(img,0,0);
 }
 function paint(p){
  const s=stroke;
  if(['rect','line'].includes(s.tool))g.putImageData(s.before,0,0);
  if(s.tool==='rect'){
   const a=s.first,b=[a[0],p[1]],c=[p[0],a[1]];
   line(a,b);line(b,p);line(p,c);line(c,a);
  }else if(s.tool==='line')line(s.first,p);
  else if(s.tool==='fill')reflected(...p,fill);
  else line(s.prev,p);
  s.prev=p;sync();
 }
 canvas.oncontextmenu=e=>e.preventDefault();
 canvas.onpointerdown=e=>{
  if(stroke||![0,2].includes(e.button)||!e.isPrimary)return;
  e.preventDefault();canvas.focus();const xy=coord(e);
  const tool=e.button===2?'eraser':e.altKey?'pick':mode;
  if(tool==='pick'){
   const [r,b,gc,a]=g.getImageData(...xy,1,1).data;
   if(a)color('#'+[r,b,gc].map(v=>v.toString(16).padStart(2,'0')).join(''));
   return;
  }
  stroke={id:e.pointerId,first:xy,prev:xy,before:snapshot(),tool};canvas.setPointerCapture(e.pointerId);paint(xy);
 };
 canvas.onpointermove=e=>{
  const p=coord(e);$('pixel-xy').textContent=p.join(', ');
  if(stroke&&e.pointerId===stroke.id&&stroke.tool!=='fill')paint(p);
 };
 canvas.onpointerup=canvas.onpointercancel=canvas.onlostpointercapture=e=>{
  if(!stroke||e.pointerId!==stroke.id)return;
  const before=stroke.before;stroke=null;
  if(e.type==='pointercancel')restore(before);else record(before);
 };
 size.onchange=()=>{
  const before=snapshot(),r=Number(size.value),tmp=C.canvas(r,r),ctx=tmp.getContext('2d');
  ctx.imageSmoothingEnabled=false;ctx.drawImage(canvas,0,0,r,r);
  restore(ctx.getImageData(0,0,r,r));record(before);
 };
 ink.oninput=()=>color(ink.value);hex.onchange=()=>color(hex.value);
 root.onclick=e=>{
  const b=e.target.closest('button');if(!b||stroke)return;
  if(b.dataset.px)mode=b.dataset.px;
  if(b.dataset.ink)color(b.dataset.ink);
  if(b.id==='pixel-grid')b.setAttribute('aria-pressed',!grid.classList.toggle('no-grid'));
  if(b.id==='pixel-clear'){const p=snapshot();g.clearRect(0,0,p.width,p.height);record(p)}
  if(b.id==='pixel-mirror')mirror=!mirror;
  if(b.id==='pixel-undo')history(undo,redo);
  if(b.id==='pixel-redo')history(redo,undo);
  sync();canvas.focus({preventScroll:true});
 };
 root.onkeydown=e=>{
  if(e.isComposing||e.target.matches('input,select,textarea'))return;
  const k=e.key.toLowerCase();
  if((e.ctrlKey||e.metaKey)&&['z','y'].includes(k)){e.preventDefault();if(k==='z'&&!e.shiftKey)history(undo,redo);else history(redo,undo)}
  else if(!e.ctrlKey&&!e.metaKey&&hotkeys[k]){mode=hotkeys[k];e.preventDefault();sync()}
 };
 $('pixel-apply').onclick=async()=>{
  if(saving||stroke)return;
  if(!new Uint32Array(snapshot().data.buffer).some(Boolean)){$('pixel-message').textContent='先在网格上画几笔';return}
  saving=true;
  try{
   const file=await C.registerImage(canvas.toDataURL('image/png'),'label');
   if(!root.isConnected){C.discardImage(file);return}
   const name=$('pixel-name').value.trim().replace(/[<>]/g,'')||'像素画';
   if(original)A.change(()=>Object.assign(original,{file,name}));
   else A.addLabel({id:'file',pixelArt:true,file,name,x:640,y:360,width:256,angle:0,uid:C.uid(),visible:true,opacity:100,bind:'',color:'#ffffff',flip:false,behind:false});
   A.close();$('stage').focus({preventScroll:true});
  }catch(e){A.warn(e)}finally{saving=false}
 };
 if(img)g.drawImage(img,0,0);
 sync();canvas.focus({preventScroll:true});
}
A.pixels=open;
})();
