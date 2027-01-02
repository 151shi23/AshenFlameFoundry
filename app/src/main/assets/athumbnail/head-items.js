/* Static player head attachments. All measurements below use skin pixels,
   before the player's head pivot, scale, pose and camera are applied. */
(()=>{
'use strict';
const C=window.CoverStudio,{groups,transforms}=window.JavaHeadIndex;
const catalogs=new Map(),all=new Set();
for(const g of Object.values(groups))for(const kind of ['item','block']){
 for(const id of g[kind].split(' '))if(id)all.add(kind+'/'+id);
}
const skulls={
 player_head:'player/wide/steve',creeper_head:'creeper/creeper',zombie_head:'zombie/zombie',
 skeleton_skull:'skeleton/skeleton',wither_skeleton_skull:'skeleton/wither_skeleton',
 piglin_head:'piglin/piglin',dragon_head:'enderdragon/dragon'
};
const names={carved_pumpkin:'雕刻南瓜',jack_o_lantern:'南瓜灯',end_rod:'末地烛',lead:'拴绳',cod:'鳕鱼',
 player_head:'玩家的头',creeper_head:'苦力怕的头',zombie_head:'僵尸的头',skeleton_skull:'骷髅头颅',
 wither_skeleton_skull:'凋灵骷髅头颅',piglin_head:'猪灵的头',dragon_head:'龙首',spyglass:'望远镜'};
C.headFavorites=['block/carved_pumpkin','block/end_rod','item/bone','item/feather','item/cod','item/spyglass',
 'block/creeper_head','block/dragon_head','block/jack_o_lantern','item/amethyst_cluster','item/lead','block/lightning_rod',
 'block/tnt','block/skeleton_skull','block/grass_block','item/diamond_sword'];
C.headCatalog=(version=C.pack.version)=>{
 if(catalogs.has(version))return catalogs.get(version);
 const list=new Map();
 for(const [vs,g] of Object.entries(groups)){
  if(vs!=='*'&&!vs.split(',').includes(version))continue;
  for(const kind of ['item','block'])for(const id of g[kind].split(' ')){
   if(!id)continue;
   const key=kind+'/'+id,meta=g.extra[key]||{};
   list.set(key,{...meta,key,id,kind,skull:Object.hasOwn(skulls,id)});
  }
 }
 catalogs.set(version,list);return list;
};
C.headTitle=key=>key.startsWith('file-')?'本机头饰':C.isLocalModel(key)?C.modelName(key):names[key.split('/')[1]]||C.resourceName(key);
// These inventory meshes fit entirely inside the player's skull. Start on
// the crown, but leave the exact Java placement available for fine tuning.
C.headDefault=key=>key!=='block/conduit'&&!key.endsWith('_button');
C.headSettings=(key,vanilla=C.headDefault(key))=>({key,vanilla,x:0,y:0,z:0,scale:100,pitch:0,yaw:0,roll:0,glint:false});
C.equipHead=(a,key,vanilla,extras={})=>{
 if(!key||key==='none'){delete a.headItem;return}
 // Keep the helmet and its per-piece trims intact under the item slot.
 const h=a.headItem?.key===key?a.headItem:C.headSettings(key);
 a.headItem={...h,vanilla:vanilla??h.vanilla,...extras};
};
C.validHeadItem=h=>{
 if(!h||typeof h!=='object'||typeof h.key!=='string'||typeof h.vanilla!=='boolean'||typeof h.glint!=='boolean')return false;
 const file=/^file-[a-zA-Z0-9_-]{1,80}$/.test(h.key);
 if(!file&&!all.has(h.key)&&!C.validLocalModel(h.key))return false;
 if(h.cuboids!=null){if(!file)return false;C.checkGeometry(h.cuboids)}
 if(h.display!=null){
  if(!file||h.cuboids||!C.modelIO.headDisplay(h.display))return false;
  if(Object.keys(h.display).sort().join(',')!=='rotation,scale,translation')return false;
 }
 const inRange=(k,min,max)=>Number.isFinite(h[k])&&h[k]>=min&&h[k]<=max;
 return inRange('scale',10,250)&&['x','y','z'].every(k=>inRange(k,-16,16))&&['yaw','pitch','roll'].every(k=>inRange(k,-180,180))&&
  Object.keys(h).every(k=>Object.hasOwn(C.headSettings(h.key),k)||k==='cuboids'||k==='display');
};
const palettes=new WeakMap();
function dye(src,value){
 if(!src||value==null||value===0xffffff)return src;
 if(!palettes.has(src))palettes.set(src,new Map());
 const map=palettes.get(src);
 if(!map.has(value)){
  const color=[value>>16&255,value>>8&255,value&255],tex=C.readPixels(src.image);
  for(let i=0;i<tex.p.length;i+=4)for(let k=0;k<3;k++)tex.p[i+k]*=color[k]/255;
  tex.image.getContext('2d').putImageData(new ImageData(tex.p,tex.width,tex.height),0,0);
  map.set(value,tex);
 }
 return map.get(value);
}
function spriteModel(sprite,head=transforms.generated){
 if(!sprite)return null;
 let row=sprite.height-1;
 // The transparent border is not a stand. Anchor the last opaque row.
 for(;row>0;row--){
  let inside=false;
  for(let x=0;x<sprite.width;x++)if(sprite.p[(row*sprite.width+x)*4+3]>=12){inside=true;break}
  if(inside)break;
 }
 return {sprite,head,base:16*(sprite.height/2-row-1)/Math.max(sprite.width,sprite.height)};
}
async function sprite(pack,d){
 const layers=await Promise.all((d.layers||[d.key]).map(async(k,i)=>dye(await pack.load(k),d.tints?.[i])));
 if(!layers.every(Boolean))return null;
 let tex=layers[0];
 if(layers.length>1){
  const sheet=C.canvas(tex.width,tex.height),ctx=sheet.getContext('2d');
  ctx.imageSmoothingEnabled=false;
  for(const layer of layers)ctx.drawImage(layer.image,0,0,sheet.width,sheet.height);
  tex=C.readPixels(sheet);
 }
 const model=spriteModel(tex,d.neutral?{}:transforms[d.preset]);
 if(d.id.endsWith('_helmet')){
  const material=d.id.slice(0,-7);
  model.helmet=({golden:'gold',turtle:'turtle_scute'})[material]||material;
 }
 return model;
}
// Convert the same resolved block geometry as inventory previews, keeping
// the untouched UV spans before element rotation. A cutout is never a cube.
async function blockModel(pack,d,rules){
 const model=C.inventoryModel(rules,d.id,d.type?undefined:d.model||d.id);
 if(!model)return null;
 const tiles=C.handBlock(d.key),names=tiles?C.blockFaces('mc:'+d.id):[];
 const sources=new Map(),faces=[];
 let base=Infinity;
 for(const p of model.parts)for(const f of p.sides)if(f&&!sources.has(f.name)){
  const t=tiles?.[names.indexOf(f.name)],color=C.blockTint(f.name);
  sources.set(f.name,t||dye(await pack.load(C.blockTileKey(f.name)),color?parseInt(color.slice(1),16):null));
 }
 for(const {box,sides,turn,offset} of model.parts)for(const [i,f] of sides.entries()){
  if(!f||tiles&&f.name==='grass_block_side_overlay')continue;
  const tex=sources.get(f.name);
  if(!tex)return null;
  const axis=i>>1,n=[0,0,0],a=box.slice(0,3).map(x=>x-.5);
  n[axis]=(i&1)?1:-1;if(i&1)a[axis]=box[axis+3]-.5;
  const b=a.slice(),c=a.slice();
  b[f.ui]=box[f.ui+3]-.5;c[f.vi]=box[f.vi+3]-.5;
  const uv=[(f.uo+box[f.ui]*f.us)*tex.width,(f.vo+box[f.vi]*f.vs)*tex.height,
   (b[f.ui]-a[f.ui])*f.us*tex.width,(c[f.vi]-a[f.vi])*f.vs*tex.height];
  if(turn){turn(a);turn(b);turn(c);turn(n,true)}
  for(const v of [a,b,c])for(let j=0;j<3;j++)v[j]=(v[j]+(offset?.[j]||0))*16;
  base=Math.min(base,a[1],b[1],c[1],b[1]+c[1]-a[1]);
  faces.push({a,b,c,tex,uv,n});
 }
 // entityPieces has already turned the vanilla chest latch to north.
 return faces.length?{faces,base,head:d.type==='chest'?{}:transforms[d.preset]}:null;
}
const dyes={white:0xf9fffe,orange:0xf9801d,magenta:0xc74ebd,light_blue:0x3ab3da,yellow:0xfed83d,lime:0x80c71f,
 pink:0xf38baa,gray:0x474f52,light_gray:0x9d9d97,cyan:0x169c9c,purple:0x8932b8,blue:0x3c44aa,
 brown:0x835432,green:0x5e7c16,red:0xb02e26,black:0x1d1d21};
async function special(pack,d){
 const id=d.id,model={id,type:d.type,head:transforms[d.preset],base:-8};
 let key;
 switch(d.type){
  case 'head':case 'player_head':key='entity/'+skulls[id];model.base=id==='dragon_head'?-6:-4;break;
  case 'spyglass':key='item/spyglass_model';model.base=-5.6;break;
  case 'shulker_box':key='entity/shulker/shulker'+(id==='shulker_box'?'':'_'+id.slice(0,-12));break;
  case 'shield':key='entity/shield/shield_base_nopattern';model.base=-11;break;
  case 'trident':key='entity/trident/trident';model.base=-27;break;
  case 'conduit':key='entity/conduit/base';model.base=-3;break;
  case 'copper_golem_statue':key=C.vanilla.textureKey(d.tile);model.base=0;break;
  case 'banner':key='entity/banner/banner_base';model.base=0;break;
  case 'decorated_pot':
   key='entity/decorated_pot/decorated_pot_side';
   model.lid=await pack.load('entity/decorated_pot/decorated_pot_base');if(!model.lid)return null;break;
  default:return null;
 }
 model.tex=await pack.load(key);
 if(d.type==='banner')model.cloth=dye(model.tex,dyes[id.slice(0,-7)]);
 return model.tex?model:null;
}
// Older offline installations may have only the verified texture range.
// The two featured shapes still work without the optional block download.
async function fallback(pack,d){
 if(d.id==='end_rod'){
  const tex=await pack.load('block/end_rod');
  return tex?{type:'rod',head:transforms.end_rod,base:-8,tex}:null;
 }
 const pumpkin=['carved_pumpkin','pumpkin','jack_o_lantern'].includes(d.id);
 // Only use a box when the item is a known full block. An unavailable
 // stair, button or flower must never silently turn into a solid cube.
 if(!pumpkin&&!C.handBlock(d.key))return null;
 const [side,top=side,bottom=top]=pumpkin?['pumpkin_side','pumpkin_top']:C.blockFaces('mc:'+d.id);
 const tiles=await Promise.all([side,top,bottom,pumpkin&&d.id!=='pumpkin'?d.id:side].map(k=>pack.load('block/'+k)));
 if(tiles.every(Boolean))return {type:'cube',tiles,base:-8};
 return null;
}
const models=new WeakMap(),pending=new WeakMap();
function table(map,pack){
 if(!map.has(pack))map.set(pack,new Map());
 return map.get(pack);
}
async function loadOne(pack,key){
 const d=C.headCatalog(pack.version).get(key);
 if(!d)return null;
 if(d.skull||d.type&&!['bed','chest'].includes(d.type))return special(pack,d);
 if(d.kind==='item')return sprite(pack,d);
 // Reuse the pack's verified range request. Keep the featured shapes
 // immediately usable while a slow first download is still in progress.
 let rules=C.vanilla.models(pack.version);
 if(!rules&&!['end_rod','carved_pumpkin','pumpkin','jack_o_lantern'].includes(d.id))
  rules=await C.vanilla.pendingModels(pack.version);
 if(C.pack!==pack)return null;
 return await blockModel(pack,d,rules)||fallback(pack,d);
}
C.prepareHeadItems=async keys=>{
 const pack=C.pack,store=table(models,pack),jobs=table(pending,pack);
 await Promise.all([...new Set(keys)].filter(Boolean).map(async key=>{
  if(C.isLocalModel(key))return C.loadModel(key).catch(()=>null);
  if(['cube','rod'].includes(store.get(key)?.type)&&C.vanilla.models(pack.version))store.delete(key);
  if(key.startsWith('file-')||store.has(key))return;
  if(!jobs.has(key))jobs.set(key,loadOne(pack,key).then(model=>{
   if(model)store.set(key,model);
  }).finally(()=>jobs.delete(key)));
  await jobs.get(key);
 }));
};
C.headModel=h=>{
 if(!h)return null;
 if(h.key.startsWith('file-'))return h.cuboids?C.atlasModel(h.cuboids,h.key):C.images.has(h.key)?spriteModel(C.propTexture(h.key),h.display):null;
 if(C.isLocalModel(h.key))return C.modelData(h.key);
 return models.get(C.pack)?.get(h.key);
};
C.headIcon=async(key,h)=>{
 const pack=C.pack;
 await C.prepareHeadItems([key]);
 if(C.pack!==pack)return null;
 const attachment=h?.key===key?h:C.headSettings(key);
 const model=C.headModel(attachment);
 if(!model)return null;
 if(model.sprite)return model.sprite.image;
 const a=Object.assign(C.blankActor('head-icon','头饰'),{pose:'calm',modelOnly:true,unit:true,
  yaw:32,pitch:21,roll:0,headItem:{...C.headSettings(key,false),cuboids:attachment.cuboids}});
 return C.actorRender(a,186,{...C.defaultLight,skipProjection:true}).img;
};
// The model's front is north (-Z). In the player rig the face points
// towards +Z. Apply the Java head-layer half turn *after* display.head.
// ItemTransform rotation order is Z, Y, X, not the actor's X, Y, Z.
// Many skins have a transparent hat top. Leave clearance only for visible
// hair at the support point so small items don't hover above the skull.
const hatTops=new WeakMap();
function crownHeight(layer){
 if(!layer)return 0;
 if(hatTops.has(layer))return hatTops.get(layer);
 const m=layer.width/64;
 let raised=false;
 for(let y=3*m;y<5*m&&!raised;y++)for(let x=43*m;x<45*m;x++)
  if(layer.p[(Math.floor(y)*layer.width+Math.floor(x))*4+3]>=128){raised=true;break}
 const pad=raised?.47:0;
 hatTops.set(layer,pad);return pad;
}
C.emitHeadItem=({a,model,head,box,addFace,fn,add,hatLayer,preview=false})=>{
 const h=a.headItem;
 if(!model||!h)return;
 const {sprite,faces,parts,tex,id,type}=model;
 const skull=type==='head'||type==='player_head',vanilla=h.vanilla&&!preview;
 const preset=vanilla?model.head||(sprite?transforms.generated:{}):{};
 const [x,y,z]=preset.rotation||[0,0,0],offset=preset.translation||[0,0,0],scale=preset.scale||[1,1,1];
 const rx=fn(x),ry=fn(0,y),rz=fn(0,0,z),manual=fn(h.pitch,h.yaw,h.roll);
 const k=h.scale*.01*(skull?1.1875:.625);
 let base=model.base;
 if(base==null&&parts){
  base=Infinity;
  for(const p of parts)for(const f of p.sides)for(const v of f.points)base=Math.min(base,v[1]-8);
 }
 const outer=vanilla||preview?0:crownHeight(hatLayer);
 const centre=vanilla?(skull?k*(id==='dragon_head'?7.986666:4):4):preview?0:8+outer-k*(base??-8);
 const at=p=>head(add([h.x,centre+h.y,h.z],manual(p.map(v=>v*k))));
 const frame=p=>{
  const q=add(offset,rx(ry(rz(p.map((v,i)=>v*scale[i])))));
  return at([-q[0],q[1],-q[2]]);
 };
 const style={prop:true,headItem:true,glint:h.glint,repeat:!!(faces||parts||sprite)};
 if(vanilla&&model.helmet){
  // Real armor uses the equipment atlas. In crown mode the same item
  // becomes a raised inventory icon, like the rest of the item library.
  const src=C.armorAtlas('helmet',model.helmet,a);
  if(src){
   const fitted=p=>at(p.map(v=>v/.625));
   box(fitted,[0,0,0],[8,8,8],src,0,0,{pad:.79,metal:true,slot:'helmet',headItem:true,glint:h.glint});
   return;
  }
 }
 if(faces){
  for(const f of faces)addFace(frame,f.a,f.b,f.c,f.tex,f.uv,f.n,style);
 }else if(sprite){
  C.extrudeSprite(vanilla?frame:at,sprite,addFace,style,16,.5,.5,1);
 }else if(parts){
  C.emitElementFaces(model,p=>frame(p.map(v=>v-8)),fn,addFace,style);
 }else{
  // Entity texture atlases use the rig's face order. Cases whose actual
  // mesh faces south keep that orientation before their Y half turn.
  // Special items also have a local transform between their entity
  // coordinate system and display.head. Keep that pivot out of crown mode.
  function mount([u,v,w]){
   if(id==='dragon_head')return at([u*.75,v*.75,w*.75]);
   if(skull||!vanilla)return at([u,v,w]);
   if(type==='copper_golem_statue')return frame([-u,16-v,w]);
   if(type==='banner')return frame([u*2/3,v*2/3-8,w*2/3]);
   if(type==='trident'||type==='shield')return frame([u-8,v-8,w-8]);
   return frame([-u,v,-w]);
  }
  const piece=(p,size,u=0,v=0,atlas=64,opts={},src=tex,f=mount)=>box(f,p,size,src,u,v,{...style,atlas,...opts});
  const tile=(p,size,tiles)=>piece(p,size,0,0,16,{tiles});
  switch(type){
   case 'head':case 'player_head':
    if(id==='dragon_head'){
     piece([0,0,2],[16,16,16],112,30,256);
     piece([0,-1.5,16],[12,5,16],176,44,256);
     piece([0,-6,16],[12,4,16],176,65,256);
     for(const side of [-1,1]){
      piece([side*4,10,1],[2,4,6],0,0,256);
      piece([side*4,2,20],[2,2,4],112,0,256);
     }
    }else if(id==='piglin_head'){
     piece([0,0,0],[10,8,8]);
     piece([0,-2,4.5],[4,4,1],31,1);
     for(const side of [-1,1]){
      piece([side*2.5,-2.5,4.5],[1,2,1],2,side<0?4:0);
      piece([side*5.9,1,0],[2,5,1],side<0?39:51,6);
     }
    }else{
     piece([0,0,0],[8,8,8]);
     if(id==='player_head'||id==='zombie_head')piece([0,0,0],[8,8,8],32,0,64,{pad:.48});
    }
    break;
   case 'spyglass':
    tile([0,3,0],[2,5,2],{side:[0,2,2,5],top:[0,0,2,2],bottom:[0,7,2,2]});
    tile([0,-2.5,0],[2.2,6.2,2.2],{side:[0,7,2,6],top:[0,5,2,2],bottom:[0,13,2,2]});break;
   case 'shield':
     piece([0,0,1.5],[12,22,1]);piece([0,0,-2],[2,6,6],26,0);break;
    case 'trident':
     piece([0,-14.5,0],[1,25,1],0,6,32);
     piece([0,-1,0],[3,2,1],4,0,32);
     for(const i of [-1,0,1])piece([2*i,i?1:2,0],[1,4,1],i?4:0,i?3:0,32);
    break;
   case 'conduit':piece([0,0,0],[6,6,6],0,0,32);break;
   case 'shulker_box':
    piece([0,-4,0],[16,8,16],0,28);piece([0,2,0],[16,12,16],0,0,64,{pad:.01});break;
   case 'banner':
     piece([0,21,0],[2,42,2],44,0);
     piece([0,43,0],[20,2,2],0,42);
     piece([0,24,1.5],[20,40,1],0,0,64,{},model.cloth);break;
    case 'decorated_pot':
     piece([0,0,0],[14,16,14],0,0,16,{faces:['front','back','left','right'],tiles:{side:[1,0,14,16]}});
     piece([0,0,0],[14,16,14],0,0,32,{faces:['top','bottom'],tiles:{side:[0,13,14,14]}},model.lid);
     piece([0,8.5,0],[6,1,6],0,5,32,{},model.lid);
     piece([0,10.5,0],[8,3,8],0,0,32,{},model.lid);break;
    case 'copper_golem_statue':{
     const part=(p,size,u,v)=>piece(p,size,u,v,64);
    part([0,8,0],[8,6,6],0,15);part([0,13.5,0],[8,5,10],0,0);
    part([0,11.5,5],[2,3,2],56,0);part([0,18,0],[2,4,2],37,8);part([0,22,0],[4,4,4],37,0);
    for(const i of [-1,1]){
     part([5.5*i,7,0],[3,10,4],i<0?36:50,16);part([i*2,2.5,0],[4,5,4],i>0?16:0,27);
    }
    break;
   }
   case 'rod':
    tile([0,-7.5,0],[4,1,4],{side:[2,6,4,1],top:[2,2,4,4],bottom:[2,2,4,4]});
    tile([0,.5,0],[2,15,2],{side:[0,0,2,15],top:[2,0,2,2]});break;
   case 'cube':
    for(const [i,names] of [['back','left','right'],['top'],['bottom'],['front']].entries())
     piece([0,0,0],[16,16,16],0,0,16,{faces:names,repeat:true},model.tiles[i]||model.tiles[0]);
    break;
  }
 }
};
})();
