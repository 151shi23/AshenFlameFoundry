/* A character owns its look, never a scene's joints, transform, light, or mask.
   User-provided images are detached from the project before entering storage. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,btn,icon}=A,shelf=C.personalCatalog('character');
const groups={
 skin:'skin slim outer headOverlay eyeLit eyeRow eyeGlow eyeInk uniform uniformColor brim brimHeight brimDepth helmetBand capHeight hatColor cape capeLift capeSwing capeCurve capeText capeColor capeInk elytra wingSpread',
 armor:'armor headItem armorOnly trims trim trimColor trimLight metal glint glintAmount glintColor glintFaces glintDetail glintPhase glintWash',
 held:'right left hands shield shieldText shieldPattern shieldInk'
};
const slots=Object.keys(C.gearSlots),sides=['right','left'];
const slice=(v,n=32)=>String(v||'').replace(/[<>\u0000-\u001f]/g,'').trim().slice(0,n);
const known=(src,keys)=>Object.fromEntries(keys.filter(k=>Object.hasOwn(src,k)).map(k=>[k,structuredClone(src[k])]));
const keys=part=>Object.entries(groups).filter(([k])=>part==='all'||part===k).flatMap(([,v])=>v.split(' '));
function appearance(actor,part='all'){
 const q=known(actor,keys(part));
 if(q.armor)q.armor=known(q.armor,slots);
 if(q.trims)q.trims=Object.fromEntries(slots.map(k=>[k,known(q.trims[k],['trim','trimColor','glint'])]));
 if(q.hands)q.hands=Object.fromEntries(sides.map(k=>[k,known(q.hands[k],[...Object.keys(C.handSettings()),'brace','cuboids','amethyst3d','crystal3d','crystalPhase'])]));
 return q;
}
const state=a=>({background:{},army:{},actors:[a],labels:[]});
const reject=msg=>{throw Error(msg||'角色信息不完整，请重新保存。')};
const placeholder=(look,name)=>{
 const a=Object.assign(C.blankActor('preview',name||'角色'),structuredClone(look));
 C.ensureActor(a);
 C.validateScene({...C.template('F001'),army:C.newCrowd(),actors:[a],labels:[],fx:[],duel:null});
 return a;
};
C.captureCharacter=(a,name)=>{
 name=slice(name);if(!name)reject('先给角色取个名字。');
 const look=appearance(a);
 placeholder(look,name);
 const {files}=C.serialise(state(look));
 return {format:'athumbnail-character',version:1,name,look,files,player:slice(a.player,64)};
};
// The workshop accepts only known built-in resources. The local player
// lookup, PNG bytes, local models and unrelated project fields stay private.
C.publicCharacter=data=>{
 if(data?.format!=='athumbnail-character'||data.version!==1||!slice(data.name)||!data.look)reject();
 const look=appearance(data.look);
 if(!look.hands||!look.armor||!look.trims||!look.skin||!look.left||!look.right)reject();
 const a=placeholder(look);
 if(C.imageReferences(state(a)).size||C.isLocalModel(a.headItem?.key)||sides.some(k=>C.isLocalModel(a[k])))reject('投稿角色请先换用内置皮肤和装备。本机 PNG 和模型包不会公开。');
 if(!C.skinStyles.some(s=>s.id===a.skin)||!slots.every(k=>['none','tint'].includes(a.armor[k])||Object.hasOwn(C.armors,a.armor[k]))||
  !sides.every(k=>C.publicItem(a[k])))reject('请选择内置皮肤、盔甲和手持物品。');
 return {format:'athumbnail-character',version:1,name:slice(data.name),look};
};
C.publicItem=k=>typeof k==='string'&&(Object.hasOwn(C.propNames,k)||k==='item/shield'||!!C.handBlock(k)||(/^(item|block)\/[a-z0-9_/-]+$/.test(k)&&C.pack.names.includes(C.packPath(k))));
function fit(a){
 for(const k of sides)if(a.hands[k].auto)C.fitHand(a,k);
 return a;
}
function portrait(look){
 const actor=fit(placeholder(look)),canvas=document.createElement('canvas');
 canvas.width=250;canvas.height=254;
 C.actorThumb(canvas.getContext('2d'),actor,254);
 return canvas.toDataURL('image/png');
}
C.characterPortrait=portrait;
const caption=a=>{
 const skin=C.skinStyles.find(s=>s.id===a.skin)?.name||'本机皮肤';
 const suits=[...new Set(Object.values(a.armor))].filter(x=>x!=='none');
 const tag=suits.length>1?'混搭':suits.length?C.armors[suits[0]]||'自选装备':'无盔甲';
 return skin+' · '+tag;
};
C.saveCharacter=async(data,id=C.uid())=>{
 const actor=placeholder(data.look);
 const card={name:data.name,description:caption(actor),image:portrait(data.look),personal:!!Object.keys(data.files||{}).length,
  model:C.isLocalModel(actor.headItem?.key)||sides.some(k=>C.isLocalModel(actor[k]))};
 await shelf.set(id,card,data);return id;
};
C.myCharacters=shelf;
// Import only the resources used by this partial operation. Allocate fresh
// file IDs so deleting a card, undo or project cleanup cannot break an actor.
C.wearCharacter=async(data,part='all',asNew=false)=>{
 if(data?.format!=='athumbnail-character'||data.version!==1||!Object.hasOwn(groups,part)&&part!=='all')reject();
 const scene=A.space,target=A.currentPlayer();if(!target&&!asNew)reject('请先添加人物或选择「作为新人物添加」。');
 if(asNew&&(scene?.draft||A.s).actors.length>=32)reject('最多可添加 32 个独立人物。');
 const look=appearance(data.look,asNew?'all':part),q=placeholder(look),remap=new Map();
 try{
  for(const [old,role] of C.imageReferences(state(q))){
   if(!Object.hasOwn(data.files||{},old))reject('缺少角色使用的本机贴图。');
   remap.set(old,await C.registerImage(data.files[old],role));
  }
  for(const [obj,fields] of [[look,['skin','cape',...sides]],[look.armor,slots],[look.headItem,['key']]]){
   if(obj)for(const k of fields)if(remap.has(obj[k]))obj[k]=remap.get(obj[k]);
  }
  if(look.skin)look.player=slice(data.player,64);
  if(look.hands&&!look.shield)look.shield=null;
  const probe=placeholder(look);
  await C.prepareActors(state(probe));
  if(C.missingModels(state(probe)).length)reject('缺少这个角色用的本地模型，请先在装备里加载对应资源包。');
  const put=a=>{
   if(look.armor&&!look.headItem)delete a.headItem;
   Object.assign(a,look);
   if(look.hands)fit(a);
   return a;
  };
  if(A.space!==scene||target!==A.currentPlayer())reject('当前人物已更改，请重新选择。');
  if(scene){
   if(asNew){
    const actor=put(C.blankActor('actor-'+C.uid(),slice(data.name,42)||'我的角色'));
    if(!scene.staging.addCharacter(actor))reject('无法再添加人物，请检查场景人数。');
   }else if(!A.editPlayer(target,put))reject('无法套用，请重新选择人物。');
  }else if(asNew)A.addCharacter(data.name,put);
  else{
   A.change(()=>{
    put(target);A.selectObject(target.id);A.tab=part==='armor'?'trim':part==='held'?'gear':'skin';
   });
  }
 }catch(e){for(const id of remap.values())C.discardImage(id);throw e}
};

function saveDialog(previous=null){
 const a=A.currentPlayer();
 if(!a){A.toast('先添加一个人物。');return}
 const name=previous?.name||a.player||C.skinStyles.find(v=>v.id===a.skin)?.name||a.name;
 const look=appearance(a);
 A.modal(previous?'用当前装扮更新角色':'保存到我的角色',`
 <div class="closet-save"><img class="closet-image" alt="当前装扮" src="${portrait(look)}">
 <div><label class="atelier-label">角色名<input id="closet-name" maxlength="32" value="${esc(name)}"></label>
  <p>${esc(caption(a))}</p>
  <p class="atelier-hint">保留皮肤、披风、头饰、盔甲、纹饰、双手物品和握持微调。动作、站位和镜头由封面决定。</p>
  <p class="atelier-hint">只保存在本机。资源包内的模型需配合原资源包使用。</p>
  <div id="closet-msg" class="error" role="status"></div></div></div>`,
 btn('closet','返回角色库')+`<button id="closet-confirm" class="primary">${icon('save')}${previous?'覆盖「'+esc(previous.name)+'」':'保存角色'}</button>`,610);
 const b=$('closet-confirm'),n=$('closet-name'),msg=$('closet-msg');
 b.onclick=async()=>{
  if(b.disabled)return;b.disabled=true;
  try{
   const data=C.captureCharacter(a,n.value),id=await C.saveCharacter(data,previous?.id);
   if(b.isConnected){await show(id);A.toast('已保存「'+data.name+'」')}
  }catch(e){msg.textContent=e.message;b.disabled=false}
 };
 n.onkeydown=e=>{if(e.key==='Enter'&&!e.isComposing){e.preventDefault();b.click()}};
 n.select();
}
function dropDialog(record){
 A.modal('删除「'+record.name+'」','<p>只从我的角色中移除。已经放进封面的角色和保存过的工程不受影响。</p>',
  btn('closet','取消')+'<button id="closet-drop">删除本机角色</button>',420);
 const b=$('closet-drop');
 b.onclick=async()=>{try{await shelf.set(record.id);if(b.isConnected)await show()}catch(e){A.toast(e.message,true)}};
}
async function show(focus=''){
 const target=A.currentPlayer();
 A.modal('我的角色',`<section class="closet"><div class="closet-head">
  <input type="search" id="closet-search" placeholder="搜名字、皮肤或盔甲" aria-label="搜索我的角色">
  <span class="fill"></span>${target?btn('save-character','保存当前装扮','plus'):''}</div>
  <div class="closet-grid scroll" id="closet-grid"></div>
  <div class="closet-info" id="closet-info"></div></section>`,
  `<span class="atelier-help" id="closet-hint" role="status">${target?'替换「'+esc(target.name)+'」的装扮，保留动作、站位和蒙版。':'选择一个角色作为新人物添加。'}</span><span class="fill"></span>${btn('close','关闭')}
    <button id="closet-new" disabled>${icon('plus')}作为新人物添加</button>
    ${target?'<button class="primary" id="closet-wear" disabled>套用到当前人物</button>':''}`,926);
 const grid=$('closet-grid'),info=$('closet-info'),search=$('closet-search'),wear=$('closet-wear'),add=$('closet-new'),hint=$('closet-hint');
 const fail=e=>{hint.classList.add('error');hint.textContent=e.message};
 let list=[];
 try{list=await shelf.list()}catch(e){fail(e);return}
 if(!grid.isConnected)return;
 let selected=null;
 function choose(row){
  selected=row;
  for(const button of grid.children)button.setAttribute('aria-pressed',button.dataset.id===row?.id);
  if(wear)wear.disabled=!row;add.disabled=!row;
  if(!row){info.innerHTML='';return}
  const old=$('closet-part')?.value||'all';
  info.innerHTML=`<strong class="cut" title="${esc(row.name)}">${esc(row.name)}</strong>
   ${target?'<select id="closet-part" aria-label="套用范围"><option value="all">整套装扮</option><option value="skin">只换皮肤与披风</option><option value="armor">只换头饰、盔甲和纹饰</option><option value="held">只换手持物品</option></select>':''}
   <span class="fill"></span>${row.personal?'含本机图片':row.model?'需模型包':A.workshopPublish?'<button id="closet-share">投稿角色</button>':''}
   ${target?'<button id="closet-update">用当前装扮更新</button>':''}<button id="closet-delete">删除</button>`;
  if(target){$('closet-part').value=old;$('closet-update').onclick=()=>saveDialog(row)}
  $('closet-delete').onclick=()=>dropDialog(row);
  if($('closet-share'))$('closet-share').onclick=async()=>{
   try{const data=C.publicCharacter(await shelf.get(row.id));if(info.isConnected)A.workshopPublish('character',row.name,data)}
   catch(e){fail(e)}
  };
 }
 function paint(){
  const query=search.value.trim().toLowerCase(),rows=list.filter(x=>(x.name+' '+x.description).toLowerCase().includes(query));
  grid.innerHTML=rows.map(d=>`<button data-id="${esc(d.id)}" class="closet-card" title="${esc(d.name)}">
   <img alt="" loading="lazy" class="closet-image" src="${esc(d.image)}"><b class="cut">${esc(d.name)}</b><small class="cut">${esc(d.description)}</small></button>`).join('')||
   `<div class="closet-empty"><b>${list.length?'没有匹配的角色':'把常用的角色存到这里'}</b><p>${list.length?'可以试试别的名称。':'先在封面中搭配皮肤、纹饰和装备，再点「保存当前装扮」。'}</p></div>`;
  choose(rows.find(r=>r.id===(selected?.id||focus))||rows[0]);
 }
 async function apply(asNew){
  const row=selected;if(!row)return;
  const part=$('closet-part')?.value||'all';
  const data=await shelf.get(row.id);
  if(!grid.isConnected)return;
  if(!data)reject('这个角色已被移除，请重新打开角色库。');
  A.close();A.busy('加载装扮…');
  try{await C.wearCharacter(data,part,asNew);A.toast('已套用「'+row.name+'」')}
  finally{A.busy('')}
 }
 grid.onclick=e=>{const b=e.target.closest('button');if(b)choose(list.find(r=>r.id===b.dataset.id))};
 if(wear)wear.onclick=()=>apply(false).catch(e=>A.toast(e.message,true));
 add.onclick=()=>apply(true).catch(e=>A.toast(e.message,true));
 search.oninput=paint;paint();
}
A.characterActions={closet:()=>show(),'save-character':()=>saveDialog()};
})();
