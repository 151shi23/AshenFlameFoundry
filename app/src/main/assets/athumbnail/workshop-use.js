(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,W=C.workshop;
const requireActor=()=>{
 const a=A.actor();
 if(!a)throw Error('请先添加人物。');
 return a;
};
const assetRole=type=>type==='texture'?'armor':type==='item'?'item':'label';
const block=file=>C.labelLayer('platform',{span:1,depth:1,rise:1,file,width:285,y:444,behind:false});
function prepare(s){
 for(const a of s.actors){C.ensureActor(a);C.syncActorFacing(a)}
 s.background={...C.backdropDefaults(),...s.background};
 s.army={...C.newCrowd(),...s.army};
 s.light={...C.lightDefaults,...s.light};
 return s;
}
function place(a,side,file,data){
 C.equipHand(a,side,file);
 if(data.cuboids){
  const h=C.handSettings({cuboids:data.cuboids,auto:false});
  a.hands[side]=h;
 }
}
const emptyPreview=a=>({actors:[a],army:{},labels:[],background:{}});
async function previewActor(a){
 await C.prepareActors(emptyPreview(a));
 const canvas=C.canvas(530,420);
 C.actorThumb(canvas.getContext('2d'),a,410);
 return canvas;
}
const previewLook=data=>Object.assign(C.blankActor(),data);
W.preview=async(raw,option='')=>{
 const {type,data}=W.validate(raw);
 if(type==='template'){
  const scene=prepare(data);
  const [bg]=await Promise.all([C.loadBackdrop(scene),C.prepareActors(scene)]);
  const c=C.canvas(640,360);
  C.drawCover(c,scene,bg,640,'',true);return c;
 }
 if(type==='pose'){
  const a=C.blankActor('cast','预览','steve');
  C.applyPose(a,data,{camera:true,grip:true});
  return previewActor(a);
 }
 if(type==='character'){
  const a=previewLook(data.look);
  for(const side of ['left','right'])if(a.hands[side].auto)C.fitHand(a,side);
  return previewActor(a);
 }
 if(type==='text')return C.labelPNG(data,480);
 const image=await C.loadImage(data.png);
 if(image.width!==data.w||image.height!==data.h)throw Error('贴图尺寸与声明不符。');
 const file='preview-'+C.uid();C.images.set(file,image);
 try{
  if(type==='block')return C.platformImage(block(file),310);
  if(type==='model'&&!['left','right'].includes(option))return C.atlasImage(C.labelLayer('atlas-model',{file,cuboids:data.cuboids}),352);
  if(type==='item'&&!['left','right'].includes(option))return image;
  const a=C.blankActor();
  if(type==='texture')a.armor[Object.hasOwn(C.gearSlots,option)?option:'chest']=file;
  else place(a,option,file,data);
  return await previewActor(a);
 }finally{C.removeImage(file)}
};
W.apply=async(raw,option='')=>{
 const q=W.validate(raw),{type,data,name}=q;
 if(type==='template'){
  await A.replace(prepare(data),true);return;
 }
 if(type==='pose'){
  const army=option==='army',a=army?A.s.army:requireActor();
  A.change(()=>{
   C.applyPose(a,data,{army,camera:option==='view'});
   A.selectObject(army?'army':a.id);
   if(army)A.armyTab='pose';else A.tab='pose';
  });
  return;
 }
 if(type==='character')return C.wearCharacter(data,'all',option==='new');
 if(type==='text')return A.addLabel({...data,uid:C.uid()});
 const file=await C.registerImage(data.png,assetRole(type));
 try{
  const image=C.images.get(file);
  if(image.width!==data.w||image.height!==data.h)throw Error('贴图尺寸与声明不符。');
  if(type==='block'){
   const selected=A.selected().obj;
   if(option==='current'&&selected?.id==='platform')A.change(()=>{selected.file=file});
   else A.addLabel(block(file));
  }else if(type==='texture'){
   const a=requireActor(),slot=Object.hasOwn(C.gearSlots,option)?option:'chest';
   A.change(()=>{a.armor[slot]=file;A.selectObject(a.id);A.tab='gear'});
  }else if((type==='item'||type==='model')&&['left','right'].includes(option)){
   const a=requireActor();
   A.change(()=>{place(a,option,file,data);A.selectObject(a.id);A.tab='gear';A.hand=option});
  }else if(type==='model'){
   const d=C.labelLayer('atlas-model',{file,cuboids:data.cuboids});
   C.atlasImage(d,180);
   A.addLabel(d);
  }else if(type==='item'){
   A.addLabel({uid:C.uid(),id:'file',file,x:640,y:360,width:210,visible:true,opacity:100,angle:0,color:'#ffffff',flip:false,behind:false,bind:''});
  }else throw Error('该分类无法套用。');
 }catch(e){C.discardImage(file);throw e}
};
W.actions=type=>{
 const a=A.actor(),army=A.selection==='army',platform=A.selected().obj?.id==='platform';
 switch(type){
  case 'template':return {cover:'整张套用 · 可撤销'};
  case 'pose':return army?{army:'套用到人群',...(a?{actor:'仅人物动作'}:{})}:{actor:'只换动作',view:'动作和视角',army:'套用到人群'};
  case 'character':return {...(a?{actor:'替换当前装扮'}:{}),new:'作为新人物'};
  case 'text':return {label:'添加可编辑文字'};
  case 'model':case 'item':return {label:'作为独立元素',...(a?{right:'放到右手',left:'放到左手'}:{})};
  case 'block':return {...(platform?{current:'替换选中平台纹理'}:{}),new:'添加为 1 × 1 平台'};
  case 'texture':return {chest:'穿在胸甲',helmet:'穿在头盔',legs:'穿在护腿',boots:'穿在靴子'};
 }
};
W.sampleRecipes=()=>{
 const samples=[];
 const sample=(type,name,desc,data)=>{
  const recipe=W.create(type,name,desc,data);
  samples.push({type,name,desc,code:W.encode(recipe),number:0,author:'内置示例'});
 };
 sample('template','红蓝对决','两个前景人物、两军队列与可独立调整的光影。',C.template('P001'));
 sample('pose','背影远眺','保留当前装备，或选择连同预设视角一起套用。',C.capturePose(C.template('T031').actors[0],'背影远眺'));
 sample('character','钻石红纹','试用皮肤、盔甲纹饰和双手装备的组合。',C.captureCharacter(C.template('F001').actors[0],'钻石红纹'));
 sample('text','像素玩家名','半透明底板和可直接编辑的像素文字。',C.labelLayer('player',{text:'DAY 100'}));
 return samples;
};
})();
