// Translate data-only vanilla blockstate variants and their inherited
// cuboids to the compact shapes used by the still-image raycaster. No model
// code is executed and a non-cuboid falls back to the normal palette.
(()=>{
'use strict';
const C=window.CoverStudio;
const faces=['west','east','down','up','north','south'];
// Signed one-based axes of a face, as seen from outside the block.
const uAxes=[3,-3,1,1,-1,1],vAxes=[-2,-2,-3,3,-2,-2];
const keyOf=name=>name?.replace(/^(?:minecraft:)?block\//,'');
function rule(table,key){
 const row=table.get(key);
 if(typeof row!=='string')return row;
 const data=JSON.parse(row);table.set(key,data);return data;
}
const eq=(v,terms)=>String(terms).split('|').includes(v);
function testWhen(props,when){
 if(!when)return true;
 return Object.entries(when).every(([k,v])=>k==='OR'?v.some(w=>testWhen(props,w)):
  k==='AND'?v.every(w=>testWhen(props,w)):eq(props[k],v));
}
function variants(state,properties){
 if(state.multipart)return state.multipart.filter(row=>testWhen(properties,row.when)).map(row=>row.apply);
 for(const [condition,pick] of Object.entries(state.variants||{})){
  if(!condition||condition.split(',').every(pair=>{
   const [key,value]=pair.split('=');
   return eq(properties[key],value);
  }))return [pick];
 }
 return [];
}
function definition(models,id){
 const tex=Object.create(null);
 let items,gui,found=false;
 for(let i=0;id&&i<12;i++){
  const part=rule(models,keyOf(id));
  if(!part)break;
  items??=part.elements;
  gui??=part.display?.gui;
  for(const [key,val] of Object.entries(part.textures||{}))tex[key]??=val;
  found=true;id=part.parent;
 }
 if(!items||!found)return null;
 function texture(k){
  if(typeof k==='string'&&Object.hasOwn(tex,k))k=tex[k];
  for(let i=0;i<16;i++){
   if(typeof k==='object')k=k?.sprite;
   if(typeof k!=='string')return null;
   if(!k.startsWith('#'))break;
   k=tex[k.slice(1)];
  }
  const key=keyOf(typeof k==='string'?k:'');
  return key&&/^[a-z0-9_]+$/.test(key)?key:null;
 }
 return {items,texture,gui};
}
const turn=(axis,x,y)=>{
 const rotate=m=>Math.sign(axis)*m[Math.abs(axis)-1];
 for(let j=0;j<x;j+=90)axis=rotate([1,-3,2]);
 for(let j=0;j<y;j+=90)axis=rotate([3,2,-1]);
 return axis;
};
function span(lo,hi,axis){
 return axis>0?[lo[axis-1],hi[axis-1]]:[16-hi[-axis-1],16-lo[-axis-1]];
}
function makeMapping(lo,hi,axis,start,end){
 const i=Math.abs(axis)-1,range=hi[i]-lo[i];
 const a=(axis>0?start:end)/16;
 const slope=range?(axis>0?end-start:start-end)/range:0;
 return [i,slope,a-slope*lo[i]/16];
}
// Rotate the ray back around the element pivot. This preserves the texels
// on diagonal chain links, lantern handles and wall torches.
function rotationMatrix(rotation,axes){
 const {angle,axis,origin,rescale}=rotation;
 const k='xyz'.indexOf(axis);
 if(k<0||!origin)return null;
 const a=angle*Math.PI/180,c=Math.cos(a),s=Math.sin(a);
 const pivot=Array(3);
 for(let i=0;i<3;i++)pivot[Math.abs(axes[i])-1]=coordinate(origin,(i+1)*Math.sign(axes[i]))/16;
 const M=new Float64Array(12);
 const first=(k+1)%3,last=(k+2)%3;
 for(let i=0;i<3;i++){
  const r=axes[i],row=(Math.abs(r)-1)*4,gain=rescale&&i!==k?Math.abs(c):1;
  M[row+3]=pivot[row/4];
  for(let j=0;j<3;j++){
   const h=axes[j],column=Math.abs(h)-1;
   const value=i===j?i===k?1:c:i===first&&j===last?s:i===last&&j===first?-s:0;
   const n=value*gain*Math.sign(r*h);
   M[row+column]=n;M[row+3]-=pivot[column]*n;
  }
 }
 return M;
}
const coordinate=(point,axis)=>axis>0?point[axis-1]:16-point[-axis-1];
function compile(el,variant,texture){
 const {from,to}=el,x=variant.x||0,y=variant.y||0;
 if(!from||!to||x%90||y%90)return null;
 const axes=[1,2,3].map(axis=>turn(axis,x,y)),lo=[],hi=[];
 for(let i=0;i<3;i++){
  const k=axes[i],axis=Math.abs(k)-1;
  lo[axis]=k>0?from[i]:16-to[i];hi[axis]=k>0?to[i]:16-from[i];
 }
 // All candidate surfaces stay within the current DDA cell.
 const matrix=el.rotation?.angle?rotationMatrix(el.rotation,axes):null;
 const box=[...lo,...hi].map(n=>matrix||variant.item?n/16:C.clamp(n/16,0,1));
 const sides=Array(6).fill(null);
 for(let index=0;index<6;index++){
  const desc=el.faces?.[faces[index]];if(!desc)continue;
  const name=texture(desc.texture);if(!name)return null;
  const dir=axes[index>>1]*(index&1?1:-1),target=(Math.abs(dir)-1)*2+(dir>0?1:0);
  const locked=variant.uvlock;
  let u=locked?uAxes[target]:turn(uAxes[index],x,y),v=locked?vAxes[target]:turn(vAxes[index],x,y);
  const [a,b]=span(lo,hi,u),[c,d]=span(lo,hi,v);
  const [u0,v0,u1,v1]=desc.uv||[a,c,b,d];
  for(let j=0;j<(desc.rotation||0);j+=90)[u,v]=[v,-u];
  const [ui,us,uo]=makeMapping(lo,hi,u,u0,u1),[vi,vs,vo]=makeMapping(lo,hi,v,v0,v1);
  sides[target]={name,ui,us,uo,vi,vs,vo};
 }
 return {box,sides,matrix};
}
// Inventory variants use the unpowered / closed state. Waxed copper
// keeps its own ingredient ID even when both blocks share a mesh.
const inventoryNames={
 snow:'snow_height2',beehive:'beehive_empty',bee_nest:'bee_nest_empty',respawn_anchor:'respawn_anchor_0',
 scaffolding:'scaffolding_stable',dried_ghast:'dried_ghast_hydration_0',sculk_sensor:'sculk_sensor_inactive',
 calibrated_sculk_sensor:'calibrated_sculk_sensor_inactive'
};
C.inventoryModel=(rules,name,itemModel)=>{
 // A worn item resolves its own Java model ID, not the placed block state.
 if(!rules||!itemModel&&!rules.states.has(name))return null;
 name=name.replace(/^waxed_/,'');
 const copper=/^(?:(exposed|weathered|oxidized)_)?copper_chest$/.exec(name);
 if(copper||['chest','trapped_chest','ender_chest'].includes(name)){
  const parts=C.entityPieces(rules,copper?'chest':name,{type:'single',facing:'north'},compile);
  if(!parts?.every(Boolean))return null;
  if(copper)for(const p of parts)for(const f of p.sides)if(f)f.name='entity/chest/copper'+(copper[1]?'_'+copper[1]:'');
  return {parts};
 }
 if(name.endsWith('_bed')){
  // In 1.21 the skin is a single entity atlas. Later clients supply
  // separate head and foot models with a one-block offset.
  const parts=[];let gui;
  for(const part of ['head','foot']){
   const model=definition(rules.models,name+'_'+part);
   const boxes=model?model.items.map(e=>compile(e,{},model.texture)):C.entityPieces(rules,name,{part,facing:'north'},compile);
   if(!boxes?.every(Boolean))return null;
   gui??=model?.gui;
   for(const p of boxes)parts.push({...p,offset:[0,0,part==='head'?0:1]});
  }
  return {parts,gui:gui||{rotation:[30,340,0],translation:[2,3,0],scale:[.5325,.5325,.5325]}};
 }
 const id=rules.models.has(name+'_inventory')?name+'_inventory':
  name.endsWith('_trapdoor')?name+'_bottom':inventoryNames[name]||name;
 const model=definition(rules.models,itemModel||id);
 if(!model?.items.length||model.items.length>72)return null;
 const hasBody=model.items.some(el=>el.to.every((n,i)=>n>el.from[i]));
 if(!hasBody&&!itemModel)return null; // Sprites like poppies have no solid part.
 const parts=[];
 for(const el of model.items){
  const part=compile(el,{item:!!itemModel},model.texture);
  if(!part)return null;
  if(el.rotation?.angle){
   const k='xyz'.indexOf(el.rotation.axis);
   if(k<0)return null;
   const a=el.rotation.angle*Math.PI/180,c=Math.cos(a),s=Math.sin(a);
   const i=(k+1)%3,j=(k+2)%3,gain=el.rotation.rescale?1/Math.abs(c):1;
   const pivot=el.rotation.origin.map(n=>n/16-.5);
   part.turn=(p,direction=false)=>{
    const origin=direction?[0,0,0]:pivot,x=p[i]-origin[i],y=p[j]-origin[j];
    p[i]=origin[i]+(x*c-y*s)*(direction?1:gain);
    p[j]=origin[j]+(x*s+y*c)*(direction?1:gain);
   };
  }
  parts.push(part);
 }
 return {parts,gui:model.gui};
};
// Keep a short, deterministic state descriptor only for models where
// connections, the axis, the front face, or partial geometry matter.
// Large fields of earth and grass keep their original fast palette IDs.
const detail=/(?:_(?:log|wood|stem|hyphae|pillar|block_of_bamboo|door|trapdoor|gate|fence|wall|pane|carpet|bars|chain|torch|lantern|button|pressure_plate|candle|cake|shelf|cauldron|copper_grate))$|^(?:ladder|barrel|furnace|blast_furnace|smoker|loom|crafter|carved_pumpkin|pumpkin|jack_o_lantern|crafting_table|stonecutter|smithing_table|cartography_table|fletching_table|beehive|bee_nest|composter|chiseled_bookshelf|brewing_stand|hopper|cauldron|cake|candle|anvil|chipped_anvil|damaged_anvil|lectern|end_portal_frame|chain|torch|lantern|cactus|bone_block|bamboo_block|stripped_bamboo_block|hay_block|basalt|polished_basalt|observer|piston|sticky_piston|dispenser|dropper|redstone_lamp|target|bookshelf|end_rod|lodestone|grindstone|lightning_rod|daylight_detector|tripwire_hook|vault|heavy_core)$/;
const extra=/(?:_(?:rail|bed|sign|campfire|lightning_rod|amethyst_bud))$|^(?:chest|trapped_chest|ender_chest|rail|campfire|enchanting_table|beacon|scaffolding|flower_pot|lever|comparator|repeater|lightning_rod|spawner|trial_spawner|sculk_sensor|calibrated_sculk_sensor|sculk_shrieker|sea_pickle|turtle_egg|sniffer_egg|dragon_egg|cocoa|sugar_cane|bamboo_sapling|cobweb|pointed_dripstone|amethyst_cluster|nether_wart|nether_sprouts|torchflower_crop|cave_vines|cave_vines_plant|vine|crimson_fungus|warped_fungus|crimson_roots|warped_roots|glow_lichen|spore_blossom|azalea|flowering_azalea)$/;
// Plants, crops and thin decorations with non-cube models. Their state
// matters even if the simple colour palette would normally omit them.
const ornaments=/^potted_|_coral(?:_wall)?(?:_fan)?$|^(?:bamboo|hanging_roots|mangrove_propagule|pale_hanging_moss|big_dripleaf|big_dripleaf_stem|small_dripleaf|twisting_vines|twisting_vines_plant|weeping_vines|weeping_vines_plant|kelp|kelp_plant|tall_seagrass|seagrass|wheat|carrots|potatoes|beetroots|sweet_berry_bush|pitcher_crop|pink_petals|wildflowers|leaf_litter|frogspawn|resin_clump|sulfur_spike|sculk_vein|redstone_wire|tripwire|fire|soul_fire|nether_portal|dried_ghast|piston_head|chorus_plant|chorus_flower)$/;
C.thinDetail=name=>ornaments.test(name)&&!name.startsWith('potted_')&&!/^(?:dried_ghast|piston_head|chorus_flower|chorus_plant)$/.test(name)||
 /(?:^|_)rail$|^(?:crimson_roots|warped_roots|crimson_fungus|warped_fungus|nether_wart|nether_sprouts|sugar_cane|pointed_dripstone|bamboo_sapling|cave_vines|cave_vines_plant|vine|glow_lichen|torchflower_crop|lever|comparator|repeater|cobweb)$/.test(name);
const prop=/^(?:leaves|tip|short|tilt|hydration|flower_amount|segment_amount|rotation|part|type|shape|delay|mode|locked|stage|thickness|berries|bloom|charges|eggs|hatch|pickles|sculk_sensor_phase|can_summon|trial_spawner_state|axis|age|facing|half|hinge|open|north|east|south|west|up|down|powered|power|in_wall|hanging|face|lit|extended|level|bites|eye|candles|inverted|honey_level|attached|ominous|vault_state|crafting|triggered|bottom|vertical_direction|orientation|slot_[0-5]_occupied)$/;
C.modelMaterial=(src,base)=>{
 const token=String(typeof src==='string'?src:src?.Name||src?.id||src?.name||'').replace(/^minecraft:/,'');
 const split=token.indexOf('['),name=split<0?token:token.slice(0,split);
 if(name.length>72||!detail.test(name)&&!extra.test(name)&&!ornaments.test(name)||!/^[a-z0-9_]+$/.test(name))return base;
 let props=src?.Properties||src?.properties;
 if(!props&&split>=0)props=Object.fromEntries(token.slice(split+1,-1).split(',').slice(0,36).map(v=>v.split('=')));
 // These three upper variants contain particle data but no geometry.
 if(name==='pitcher_crop'&&props?.half==='upper'&&Number(props.age)<3)return 'air';
 const list=Object.entries(props||{}).filter(([k,v])=>(prop.test(k)||k==='waterlogged'&&name==='sea_pickle')&&/^[a-z0-9_]{1,32}$/.test(v))
  .map(([k,v])=>k+'='+v).sort();
 if(/(?:^|_)rail$/.test(name))base='mc:'+name+'@carpet';
 if(name.endsWith('_sign'))base='plank@door0';
 if(name.endsWith('_bed'))base='mc:'+name.slice(0,-4)+'_wool@bed';
 if(/(?:^|_)chest$/.test(name))base='plank@chest';
 if(name==='enchanting_table')base='mc:enchanting_table@table';
 if(base==='air'){
  if(name.startsWith('potted_'))base='mc:flower_pot@bed';
  else if(ornaments.test(name)||extra.test(name))base='mc:'+name+'@carpet';
  else if(/button$|pressure_plate$|candle$/.test(name))base='stone@carpet';
  else return base;
 }
 return base+(base.includes('@')?'@':'@@')+[name,...list].join(',');
};
C.compileBlock=(rules,key)=>{
 if(!rules||!key)return null;
 const [name,...pairs]=key.split('~')[0].split(','),state=rule(rules.states,name);
 if(!state)return null;
 const props=Object.fromEntries(pairs.map(pair=>pair.split('=')));
 const entity=C.entityPieces(rules,name,props,compile);if(entity)return entity;
 const parts=variants(state,props),pieces=[];
 for(const v of parts){
  const item=Array.isArray(v)?v[0]:v,body=definition(rules.models,item.model);
  if(!body)return null;
  for(const el of body.items){
   const piece=compile(el,item,body.texture);
   if(!piece||pieces.length>=72)return null;
   pieces.push(piece);
  }
 }
 return pieces.length?pieces:null;
};
C.texturedBlock=async(rules,key,get)=>{
 const pieces=C.compileBlock(rules,key);if(!pieces)return null;
 const faces=pieces.flatMap(e=>e.sides.filter(Boolean));
 if(!faces.length)return null;
 await Promise.all(faces.map(async f=>{f.image=await get(f.name)}));
 if(faces.some(f=>!f.image))return null;
 const b=pieces[0].box;
 const solid=pieces.length===1&&!pieces[0].matrix&&b[0]===0&&b[1]===0&&b[2]===0&&b[3]===1&&b[4]===1&&b[5]===1;
 return {geometry:pieces.map(e=>e.box),regions:pieces.map(e=>e.sides),transforms:pieces.map(e=>e.matrix),solid};
};
})();
