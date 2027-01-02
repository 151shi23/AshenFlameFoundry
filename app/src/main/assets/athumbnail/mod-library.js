(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,btn,esc,icon}=A;
const kinds={all:'全部',geo:'骨骼',block:'方块',item:'物品',other:'其他'};
let last=null;
const pick=where=>A.pick('.jar',([file])=>A.openMod(file,where));
function intro(where){
 if(last)return browse(last.pack,last.row,where==='head'?'head':last.side);
 A.modal('导入模组模型',A.note('选择 Minecraft Java 版 mods 文件夹里的 JAR。在本机读取模型和贴图，不启动游戏，也不执行模组。')+
  btn('mod-file','选择模组 JAR','folder',where==='head'?'head':'','primary wide')+
  A.note('支持常见 Java 物品、方块和 GeckoLib 方块骨骼的静态姿势。只用代码绘制的模型和自定义着色器暂不支持。'),btn('close','取消'),465);
}
A.openMod=async(file,where='label')=>{
 const task=new AbortController();
 A.modal('读取模组资源','<p class="caption" id="mod-progress">正在筛选模型和贴图…</p>',btn('close','取消'),400);
 A.disposePanel=()=>task.abort();
 try{
  const pack=await C.scanMod(file,task.signal,s=>{if(!task.signal.aborted)$('mod-progress').textContent=s});
  if(task.signal.aborted)return;
  // The entries retain this signal for their later lazy reads. Replacing
  // the progress sheet must not cancel a successfully indexed archive.
  A.disposePanel=null;
  browse(pack,pack.rows[0],where);
 }catch(e){if(!task.signal.aborted){intro(where);A.warn(e)}}
};
function spriteMesh(image){
 const scale=8/Math.max(image.width,image.height),w=image.width*scale,h=image.height*scale;
 const hand=[[0,0,0],[0,0,0],[1,1,1]];
 return C.checkGeometry({blocks:[[[8-w,8-h,8],[8+w,8+h,8],[0,0,0],[8,8,8],false,
  [16,0,0,16,0],[0,0,16,16,0],null,null,null,null]],right:hand,left:hand});
}
function browse(pack,start,where){
 const scene=A.space,actor=scene?scene.draft.actors.find(a=>a.id===scene.staging.id()):A.actor();
 const choices={label:'作为独立元素',...(actor?{right:'放到右手',left:'放到左手',head:'佩戴在头部'}:{})};
 const catalog=last={pack,row:start,side:Object.hasOwn(choices,where)?where:'label'};
 const controls=btn('mod-file','换一个 JAR','folder')+btn('mod-forget','关闭模组','trash','','flat')+
  '<span class="fill"></span><select id="mod-use" aria-label="添加方式">'+A.option(choices,catalog.side)+'</select>'+
  '<button id="mod-add" class="primary" disabled>'+(scene?'添加到布景':'添加到封面')+'</button>';
 A.modal('模组模型 · '+pack.title,`<div id="mod-library">
  <div class="mod-browser">
   <input type="search" id="mod-search" aria-label="搜索模组模型" placeholder="搜索中文名、模型 ID 或路径">
   <div class="bar">${Object.entries(kinds).filter(([k])=>k==='all'||pack.rows.some(r=>r.type===k)).map(([k,t])=>`<button data-type="${k}">${t}</button>`).join('')}</div>
   <div id="mod-list" class="scroll"></div>
   <div class="line"><button class="flat" id="mod-prev">上一页</button><small id="mod-page"></small><button class="flat" id="mod-next">下一页</button></div>
  </div>
  <div class="mod-preview">
   <canvas id="mod-canvas" width="550" height="414" aria-label="模型预览，左右拖动旋转"></canvas>
   <div id="mod-info" role="status"></div>
   <label>贴图<select id="mod-tex"><option value="">自动匹配</option></select></label>
   <p class="caption">左右拖动预览旋转。只把选中模型的静态几何和贴图存到工程里，关闭模组不影响已添加的元素。</p>
  </div>
 </div>`,controls,805);
 const root=$('mod-library'),list=$('mod-list'),canvas=$('mod-canvas'),g=canvas.getContext('2d'),tip=$('mod-info'),tex=$('mod-tex'),add=$('mod-add');
 let query='',type='all',page=Math.max(0,Math.floor(pack.rows.indexOf(start)/60)),row=start,asset=null,generation=0,yaw=328,pitch=20,drag=null;
 let tmp='preview-'+C.uid();
 A.disposePanel=()=>{generation++;C.removeImage(tmp)};
 for(const key of pack.tex.slice(0,8192))tex.add(new Option(key,key));
 const normal=s=>s.toLowerCase().replace(/[\s_\-.:/]/g,'');
 function results(){
  const matches=pack.rows.filter(r=>(type==='all'||type===r.type)&&(!query||normal(r.name+r.id).includes(query)));
  const pages=Math.max(1,Math.ceil(matches.length/60));page=C.clamp(page,0,pages-1);
  for(const b of root.querySelectorAll('[data-type]'))b.setAttribute('aria-pressed',b.dataset.type===type);
  list.replaceChildren();
  for(const r of matches.slice(page*60,page*60+60)){
   const b=document.createElement('button');
   b.title=r.id;b.dataset.model=r.id;b.setAttribute('aria-pressed',r===row);
   b.innerHTML='<span>'+kinds[r.type]+'</span><strong class="cut">'+esc(r.name)+'</strong><small class="cut">'+esc(r.ns+':'+r.resource)+'</small>';
   b.onclick=()=>{row=r;catalog.row=r;tex.value='';yaw=328;pitch=20;select()};list.append(b);
  }
  if(!matches.length)list.textContent='没有匹配的模型';
  $('mod-prev').disabled=page===0;$('mod-next').disabled=page===pages-1;
  $('mod-page').textContent=matches.length+' 项 · '+(page+1)+' / '+pages;
  list.scrollTop=0;
 }
 function draw(){
  g.clearRect(0,0,canvas.width,canvas.height);
  if(!asset)return;
  const img=asset.cuboids?C.atlasImage(C.labelLayer('atlas-model',{file:tmp,cuboids:asset.cuboids,modelYaw:yaw,modelPitch:pitch}),340):asset.image;
  const f=Math.min(490/img.width,374/img.height);
  g.imageSmoothingEnabled=f<1;
  g.drawImage(img,(canvas.width-img.width*f)/2,(canvas.height-img.height*f)/2,img.width*f,img.height*f);
 }
 async function select(){
  const turn=++generation;
  for(const el of list.children)el.setAttribute('aria-pressed',el.dataset.model===row.id);
  tip.textContent='正在载入 '+row.name+'…';tip.className='';
  add.disabled=true;asset=null;draw();C.removeImage(tmp);tmp='preview-'+C.uid();
  try{
   const result=await C.modAsset(pack,row,tex.value);
   if(turn!==generation||!root.isConnected)return;
   asset=result;C.images.set(tmp,asset.image);draw();
   const visible=()=>{
    const pixels=g.getImageData(0,0,canvas.width,canvas.height).data;
    for(let j=3;j<pixels.length;j+=4)if(pixels[j]>=12)return true;
    return false;
   };
   if(!visible()){
    if(asset.cuboids){yaw=C.turn(yaw+180);draw()}
    if(!visible())throw Error('预览全透明，请换一张贴图，或选择其他模型。');
   }
   tip.textContent=row.name+' · '+(asset.cuboids?'立体模型 · '+asset.cuboids.blocks.length+' 个方块':'像素贴图 · 可手持');
   tex.options[0].textContent='自动匹配'+(!tex.value?' · '+result.matched.slice(0,65):'');
   tip.title=result.matched;add.disabled=false;
  }catch(e){if(turn===generation){tip.className='error';tip.textContent=e.message;tex.options[0].textContent='自动匹配'}}
 }
 $('mod-search').oninput=e=>{query=normal(e.target.value);page=0;results()};
 for(const b of root.querySelectorAll('[data-type]'))b.onclick=()=>{type=b.dataset.type;page=0;results()};
 $('mod-prev').onclick=()=>{page--;results()};$('mod-next').onclick=()=>{page++;results()};
 $('mod-use').onchange=e=>catalog.side=e.target.value;tex.onchange=select;
 canvas.onpointerdown=e=>{if(e.button===0&&asset?.cuboids){canvas.setPointerCapture(e.pointerId);drag=[e.clientX,e.clientY]}};
 canvas.onpointermove=e=>{
  if(!drag||!canvas.hasPointerCapture(e.pointerId))return;
  yaw=C.turn(yaw+(e.clientX-drag[0])*.7);pitch=C.clamp(pitch+(e.clientY-drag[1])*.5,-90,90);drag=[e.clientX,e.clientY];draw();
 };
 canvas.onlostpointercapture=()=>drag=null;
 add.onclick=async()=>{
  if(!asset||add.disabled)return;
  const current=generation,side=catalog.side,{image,cuboids}=asset;
  add.disabled=true;let file;
  try{
   file=await C.registerImage(image.toDataURL(),'item');
   if(generation!==current||!root.isConnected){C.discardImage(file);return}
   if(side==='head'&&actor){
    if(scene!==A.space||actor!==A.currentPlayer()){C.discardImage(file);return}
    A.close();
    const extras=cuboids?{cuboids}:asset.head?{display:asset.head}:{};
    if(!A.editPlayer(actor,()=>C.equipHead(actor,file,!!(cuboids?.head||asset.head),extras)))C.discardImage(file);
    return;
   }
   const target=actor&&['left','right'].includes(side);
   // A generated item without cuboids remains a two-sided flat sprite.
   // Use the same saved atlas schema to place it in a 3D workspace.
   const mesh=cuboids||scene&&!target&&spriteMesh(image);
   const layer=target?null:mesh?C.labelLayer('atlas-model',{file,cuboids:mesh,modelYaw:yaw,modelPitch:pitch}):
    {uid:C.uid(),id:'file',file,x:640,y:360,width:215,angle:0,color:'#ffffff',opacity:100,bind:'',visible:true,flip:false,behind:false};
   if(layer)layer.name=cleanName(row.name);
   A.close();
   if(scene){
    if(scene!==A.space){C.discardImage(file);return}
    scene.history.flush();
    if(layer){if(!scene.staging.addLayer(layer))C.discardImage(file)}
    else{
     C.equipHand(actor,side,file);
     if(cuboids)actor.hands[side]=C.handSettings({cuboids,auto:false});
    }
    scene.staging.update();
   }else if(layer)A.addLabel(layer);
   else A.change(()=>{
    C.equipHand(actor,side,file);
    if(cuboids)actor.hands[side]=C.handSettings({cuboids,auto:false});
    A.selectObject(actor.id);A.tab='gear';A.hand=side;
   });
  }catch(e){if(file)C.discardImage(file);if(root.isConnected)add.disabled=false;A.warn(e)}
 };
 function cleanName(n){return n.slice(0,28)}
 results();select();list.querySelector('[aria-pressed=true]')?.scrollIntoView({block:'nearest'});
}
A.modActions={'mod-library':intro,'mod-file':pick,'mod-forget':()=>{last=null;A.close()}};
})();
