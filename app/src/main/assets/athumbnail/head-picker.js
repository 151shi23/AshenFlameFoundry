/* One picker and one inspector for both the canvas and the stage.
   Try-ons live only in the dialog. Apply is one character edit. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,btn,icon,section,search,thumb,details,note}=A;
const hint={
 end_rod:'末地烛从额头向前伸出，形成独角兽的角。',bone:'把骨头横着叼在嘴里。',lead:'把拴绳挂在嘴边。',
 cod:'在脸旁叼一条鳕鱼。',feather:'羽毛竖在后脑勺。',spyglass:'望远镜对准眼睛，镜筒向前。',carved_pumpkin:'像南瓜头盔一样包住头部。',
 jack_o_lantern:'南瓜灯的正面朝向玩家的视线。',amethyst_cluster:'紫水晶簇从头顶长出。',lightning_rod:'避雷针挂在头部一侧。'
};
const keywords={
 end_rod:'独角兽 独角 角 末地杆 末地棒 modizhu mdz unicorn horn',carved_pumpkin:'南瓜头 南瓜头盔 南瓜面具 nangua nanguatou ngt pumpkin',
 jack_o_lantern:'发光南瓜 南瓜头 nangua',lead:'栓绳 绳子 牵引绳',spyglass:'单筒镜 镜筒 wangyuanjing',cod:'鱼 叼鱼',bone:'骨头 叼骨头 gutou',dragon_head:'末影龙头 龙头 龙首'
};
const title=h=>h.key.startsWith('file-')?h.cuboids?'本机模组模型':'本机 PNG':C.headTitle(h.key);
A.headSlot=(a,{toggle,slide})=>{
 const h=a.headItem,show=h?esc(title(h)):'选择头戴物品';
 let out=section('头部佩戴',h?btn('head-clear','摘下','close','','flat'):'');
 out+='<button type="button" class="head-slot" data-action="head-picker" aria-label="选择头戴物品">'+
   thumb('head-icon',h?.key||'block/carved_pumpkin',72,72)+
   '<span><b>'+show+'</b><small>'+(h?'点击更换':'雕刻南瓜、末地烛等')+'</small></span>'+icon('next')+'</button>';
 if(!h)return out;
 out+=toggle('采用原版彩蛋','a.headItem.vanilla');
 if(!C.headModel(h))out+=note('当前材质版本缺少此物品。请切回原版本或重新加载模型。');
 else if(a.armor.helmet!=='none'||a.brim)out+=note('摘下头饰后恢复原来的头盔或帽檐。');
 return out+details('头饰微调',
  slide('大小 (%)','a.headItem.scale',10,250)+slide('左右','a.headItem.x',-16,16,.1)+
  slide('上下','a.headItem.y',-16,16,.1)+slide('前后','a.headItem.z',-16,16,.1)+
  slide('俯仰 (°)','a.headItem.pitch',-180,180)+slide('左右转 (°)','a.headItem.yaw',-180,180)+
  slide('侧倾 (°)','a.headItem.roll',-180,180)+toggle('头饰附魔','a.headItem.glint')+
  btn('head-reset','重置微调','undo','','wide'),false);
};
const pageSize=48;
const filters={all:'全部',easter:'原版彩蛋',skull:'头颅',block:'方块',item:'物品',model:'本机模型'};
const easter=d=>!!hint[d.id]||!!d.preset&&!['stairs','template_fence_gate','template_custom_fence_gate','template_chest','template_shulker_box','calibrated_sculk_sensor','conduit'].includes(d.preset);
const terms=d=>d.terms??=C.searchTerms(d.name,[d.id,...d.id.split('_'),d.key,keywords[d.id]||'',easter(d)?'彩蛋':'',d.skull?'头颅':'']
 .flatMap(t=>t.split(/\s+/)).filter(Boolean),d.id);
function picker(){
 const actor=A.currentPlayer(),scene=A.space,pack=C.pack;
 if(!actor)return A.toast('请先选中一位玩家。');
 const catalog=C.headCatalog(),original=actor.headItem;
 let chosen=original?.key||'block/carved_pumpkin',group='all',count=pageSize;
 let preference=original&&C.headDefault(original.key)?original.vanilla:true;
 const local=[...(C.modelLibrary()?.ids||[])];
 if(original?.key.startsWith('file-'))local.unshift(original.key);
 const options=[...new Set([chosen,...C.headFavorites,...catalog.keys(),...local])]
  .filter(k=>catalog.has(k)||local.includes(k)).map(key=>({
    ...catalog.get(key)||{key,kind:'model',id:key.split('/').pop()},name:key===original?.key?title(original):C.headTitle(key)
  }));
 if(!options.some(d=>d.key===chosen))chosen=options[0].key;
 const tabs=Object.entries(filters).filter(([k])=>k!=='model'||local.length)
  .map(([k,name])=>'<button type="button" data-head-filter="'+k+'" aria-pressed="'+(group===k)+'">'+name+'</button>').join('');
 A.modal('头部佩戴',
  '<div id="head-picker"><div class="head-library">'+search('搜物品、方块或 ID，例如 末地烛','', 'head-query')+
  '<div class="bar" role="group" aria-label="头饰分类">'+tabs+'</div>'+
  '<div id="head-results" class="scroll"></div><small id="head-count"></small></div>'+
  '<section class="head-fit"><div class="head-view"><canvas id="head-preview" width="560" height="590" aria-label="头饰试戴，左右拖动可转动人物"></canvas>'+
   '<span>'+icon('move')+'拖动旋转</span></div>'+
   '<input type="range" id="head-angle" min="-180" max="180" value="30" aria-label="试戴角度">'+
   '<b id="head-name"></b><small id="head-id"></small>'+
   '<label class="ctrl"><span>采用原版彩蛋</span><input type="checkbox" id="head-vanilla" '+(original?.vanilla===false?'':'checked')+'></label>'+
   '<div class="caption" id="head-note" role="status"></div></section></div>',
  btn('head-png','导入 PNG','image')+btn('mod-library','导入模组','box','head')+
  '<span class="fill"></span>'+btn('close','取消')+'<button type="button" id="head-apply" class="primary" disabled>'+icon('check')+'佩戴</button>',910);
 const root=$('head-picker'),list=$('head-results'),input=$('head-query'),toggle=$('head-vanilla'),apply=$('head-apply');
 const angle=$('head-angle'),canvas=$('head-preview'),ctx=canvas.getContext('2d'),status=$('head-note');
 const valid=()=>root.isConnected&&A.space===scene&&A.currentPlayer()===actor&&C.pack===pack;
 let serial=0,drag,frame=0;
 const trial=Object.assign(C.blankActor('try','试戴'),{...actor,id:'try',pose:'calm',angles:{head:[0,0,0]},offsets:{},
  x:0,y:0,pitch:6,roll:0,mirror:false,dying:false,hurt:false,slim:actor.slim,left:'none',right:'none',elytra:false,
  cape:'none',perspective:0,lensShift:0,sceneLens:null,unit:true,armorOnly:false});
 function draw(){
  frame=0;if(!valid()||apply.disabled)return;
  trial.yaw=+angle.value;
  const r=C.actorRender(trial,drag?374:830,{...C.defaultLight,skipProjection:true},false,null,false);
  const box=r.bounds||{left:0,top:0,w:r.w,h:r.h},height=Math.min(box.h,r.anchors.head[1]+r.sc*15-box.top);
  const zoom=Math.min(canvas.width*.93/box.w,canvas.height*.94/height);
  ctx.clearRect(0,0,canvas.width,canvas.height);
  ctx.imageSmoothingEnabled=false;
  ctx.drawImage(r.img,canvas.width/2-(box.left+box.w/2)*zoom,canvas.height*.05-box.top*zoom,r.w*zoom,r.h*zoom);
 }
 function rotate(){if(!frame)frame=requestAnimationFrame(draw)}
 A.disposePanel=()=>{serial++;cancelAnimationFrame(frame)};
 async function tryOn(fresh=false){
  const step=++serial,key=chosen,entry=catalog.get(key);
  apply.disabled=true;
  $('head-name').textContent=key===original?.key?title(original):C.headTitle(key);
  $('head-id').textContent=entry?'minecraft:'+entry.id:'仅保存在本机或工程中';
  status.textContent='正在读取物品…';
  try{
   if(C.isLocalModel(key))await C.loadModel(key);
   else await C.prepareHeadItems([key]);
   if(step!==serial||!valid())return;
   const h=trial.headItem=key===original?.key?{...original,vanilla:toggle.checked}:C.headSettings(key,toggle.checked);
   const model=C.headModel(h);
   if(!model)throw Error('当前版本缺少模型或贴图。请切换物品或导入对应版本的客户端。');
   if(fresh&&C.isLocalModel(key)&&!model.head&&!model.sprite&&key!==original?.key)
    h.vanilla=toggle.checked=false;
   status.textContent=!C.headDefault(key)?(h.vanilla?'原版位置在头部内部，可用「头饰微调」向外移。':'这个物品在原版位置会被头部挡住，已放在头顶。'):
    !h.vanilla?'摆在头顶，可在装备里微调。':entry?.id.endsWith('_helmet')?'使用原版盔甲模型，沿用角色的头盔纹饰。':
    hint[entry?.id]||(entry?.skull?'戴上完整头颅。':entry?.preset?'使用原版模型指定的位置和角度。':
     entry?.kind==='block'?'方块包住头部。关闭彩蛋可放到头顶。':'按模型的头戴方式佩戴。关闭后居中放在头顶。');
   apply.disabled=false;draw();
  }catch(e){
   if(step!==serial||!valid())return;
   apply.disabled=true;ctx.clearRect(0,0,canvas.width,canvas.height);status.textContent=e.message;
  }
 }
 function select(key){
  const fresh=chosen!==key;
  if(fresh)toggle.checked=key===original?.key?original.vanilla:preference&&C.headDefault(key);
  chosen=key;
  for(const el of list.querySelectorAll('[data-head-key]'))el.setAttribute('aria-pressed',el.dataset.headKey===key);
  tryOn(fresh);
 }
 function results(more=false){
  const q=input.value.trim().toLowerCase().replace(/^minecraft:/,'');
  const pool=options.filter(d=>group==='all'||(group==='easter'?easter(d):group==='skull'?d.skull:d.kind===group));
  const found=C.findEntries(pool,q,terms);
  const first=more?count:0;
  count=first+pageSize;
  const cards=found.slice(first,count).map(d=>
   '<button type="button" class="tile" title="'+esc(d.name+' · '+d.id)+'" data-head-key="'+esc(d.key)+'" aria-pressed="'+(chosen===d.key)+'">'+
    thumb('head-icon',d.key,90,90)+'<span class="cut">'+esc(d.name)+'</span></button>').join('');
  if(!more){list.innerHTML=found.length?'<div class="head-grid"></div>':A.blank('没找到物品，试试英文 ID 或切到「全部」。');list.scrollTop=0}
  list.querySelector('.head-more')?.remove();
  list.querySelector('.head-grid')?.insertAdjacentHTML('beforeend',cards);
  if(found.length>count)list.insertAdjacentHTML('beforeend','<button type="button" class="head-more wide">显示更多</button>');
  $('head-count').textContent='Java '+pack.version+'  ·  '+found.length+' 件';
  A.previews(list);
  if(!more&&found.length&&found[0].key!==chosen&&(q||!found.slice(0,count).some(d=>d.key===chosen)))select(found[0].key);
 }
 input.oninput=()=>{count=pageSize;results()};
 input.onkeydown=e=>{if(e.key==='Enter'&&!e.isComposing&&list.querySelector('[aria-pressed=true]')){e.preventDefault();apply.click()}};
 root.onclick=e=>{
  const el=e.target.closest('button');
  if(!el||el.disabled)return;
  if(el.dataset.headKey)select(el.dataset.headKey);
  if(el.classList.contains('head-more'))results(true);
  if(el.dataset.headFilter){
   group=el.dataset.headFilter;
   for(const tab of root.querySelectorAll('[data-head-filter]'))tab.setAttribute('aria-pressed',tab===el);
   count=pageSize;results();
  }
 };
 angle.oninput=rotate;
 toggle.onchange=()=>{if(C.headDefault(chosen))preference=toggle.checked;tryOn()};
 canvas.onpointerdown=e=>{if(e.button===0){canvas.setPointerCapture(e.pointerId);drag=[e.clientX,+angle.value]}};
 canvas.onpointermove=e=>{
  if(!drag||!canvas.hasPointerCapture(e.pointerId))return;
  angle.value=C.turn(drag[1]+(e.clientX-drag[0])*1.2+180)-180;rotate();
 };
 canvas.onlostpointercapture=()=>{drag=null;rotate()};
 apply.onclick=()=>{
  if(apply.disabled||!valid()||trial.headItem?.key!==chosen)return;
  const vanilla=toggle.checked;A.close();
  A.editPlayer(actor,()=>C.equipHead(actor,chosen,vanilla));
 };
 results();tryOn();input.focus();
}
A.headActions={
 'head-picker':picker,
 'head-clear':()=>A.editPlayer(A.currentPlayer(),a=>C.equipHead(a,'none')),
 'head-reset':()=>A.editPlayer(A.currentPlayer(),a=>{
  const h=a.headItem;if(h)Object.assign(h,C.headSettings(h.key,h.vanilla),{glint:h.glint});
 }),
 'head-png':()=>{
  const a=A.currentPlayer(),stage=A.space;
  A.pick('image/png',async([file])=>{
   const key=await C.imageFile(file,'item');
   if(a!==A.currentPlayer()||stage!==A.space||!$('head-picker')){C.discardImage(key);return}
   A.close();if(!A.editPlayer(a,()=>C.equipHead(a,key,false)))C.discardImage(key);
  });
 }
};
})();
