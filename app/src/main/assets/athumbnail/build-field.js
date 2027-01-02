/* Edits belong to a thumbnail, never to an archive. Keep one immutable
   source region and an ordered, sparse set of changed world coordinates.
   Identical cells along X share a run in projects and in the undo stack. */
(()=>{
'use strict';
const C=window.CoverStudio;
const dimensions=['local','minecraft:overworld','minecraft:the_nether','minecraft:the_end'];
const validDimension=id=>typeof id==='string'&&id.length<=80&&(id==='local'||/^[a-z0-9_.-]+:[a-z0-9_.-]+(?:\/[a-z0-9_.-]+)*$/.test(id)&&!id.includes('..'));
const dyes='white light_gray gray black brown red orange yellow lime green cyan light_blue blue purple magenta pink'.split(' ');
const woods='oak spruce birch jungle acacia dark_oak mangrove cherry pale_oak'.split(' ');
const blocks=new Set([...C.handBlocks,...C.platformBlocks,
 ...'glass tinted_glass water stone andesite polished_diorite polished_granite cobbled_deepslate deepslate deepslate_bricks deepslate_tiles blackstone gilded_blackstone smooth_basalt calcite chiseled_stone_bricks mossy_cobblestone mud_bricks packed_mud mud rooted_dirt coarse_dirt terracotta crying_obsidian purpur_block nether_wart_block soul_soil bone_block copper_block cut_copper hay_block bookshelf jack_o_lantern shroomlight honeycomb_block slime_block honey_block dried_kelp_block lapis_ore gold_ore copper_ore diamond_ore redstone_ore emerald_ore iron_ore coal_ore coal_block netherite_block ancient_debris'.split(' '),
 ...woods.flatMap(k=>['planks','leaves','log'].map(s=>k+'_'+s)),
 ...dyes.flatMap(k=>['wool','concrete','terracotta','stained_glass'].map(s=>k+'_'+s))]);
const max=32768,stroke=8192;
const key=at=>at.join(',');
function goodMaterial(m){
 if(typeof m!=='string'||m.length>68)return false;
 if(m==='air')return true;
 const [name,cut,...other]=m.split('@');
 return blocks.has(name)&&!other.length&&(cut===undefined||cut==='lower'||cut==='upper');
}
function valid(plan){
 if(!Array.isArray(plan)||plan.length>max)return false;
 let size=0,prev=null;
 for(const r of plan){
  if(!Array.isArray(r)||r.length!==6||!validDimension(r[0])||!goodMaterial(r[5]))return false;
  const [,x,y,z,count]=r;
  if(![x,y,z,count].every(Number.isSafeInteger)||Math.abs(x)>60000000||Math.abs(z)>60000000||Math.abs(y)>65536||
    count<1||x+count>60000001||(size+=count)>max)return false;
  if(prev&&(compare(prev,r)>=0||prev[0]===r[0]&&prev[2]===y&&prev[3]===z&&prev[1]+prev[4]>x))return false;
  prev=r;
 }
 return true;
}
function compare(a,b){
 if(a[0]!==b[0])return dimensions.indexOf(a[0])-dimensions.indexOf(b[0])||(a[0]<b[0]?-1:1);
 return a[2]-b[2]||a[3]-b[3]||a[1]-b[1];
}
function encode(dim,changes,other){
 const rows=other.map(r=>r.slice());
 for(const [k,m] of changes)rows.push([dim,...k.split(',').map(Number),1,m]);
 const out=[];
 for(const r of rows.sort(compare)){
  const p=out.at(-1);
  if(p&&r[0]===p[0]&&r[2]===p[2]&&r[3]===p[3]&&r[5]===p[5]&&p[1]+p[4]===r[1])p[4]+=r[4];
  else out.push(r);
 }
 return out.length?out:undefined;
}
const lower=(n,a,b)=>n>=a&&n<b;
const material=m=>m==='air'?'air':'mc:'+m;
function trim(name){
 if(!name)return 'air';
 const [base,shape]=name.split('~')[0].split('@');
 const k=base.startsWith('mc:')?base.slice(3):C.baseBlockName(base);
 return k+(shape==='lower'||shape==='upper'?'@'+shape:'');
}
const originals=new WeakMap(),snapshots=new WeakMap();
const baseData=data=>originals.get(data)||data;
// History can revisit different construction states using the same save.
// In that case use the saved depth image until the right volume is loaded.
const matches=(data,plan)=>!!data&&(snapshots.get(data)||'[]')===JSON.stringify(plan||[]);
function field(raw,plan){
 const data=baseData(raw),v=data.world,[ox,oy,oz]=data.origin,w=v.width,d=v.depth,dim=C.sceneDimension(data);
 // Flat saves can end one layer above the grass. Grow the volume upwards
 // on demand without changing its origin, existing cameras or foot anchors.
 const limit=Math.min(Math.max(v.height,512),Math.floor(30000000/(w*d)));
 const within=([x,y,z])=>lower(x,ox,ox+w)&&lower(y,oy,oy+limit)&&lower(z,oz,oz+d);
 const index=([x,y,z])=>x-ox+w*(z-oz+d*(y-oy));
 const sourceID=at=>within(at)?v.cells[index(at)]||0:0;
 const palette=[];
 for(const [k,i] of Object.entries(v.ids))palette[i]=k;
 const original=at=>trim(palette[sourceID(at)]);
 let edits,other,reserved;
 function reset(rows){
  edits=new Map();other=[];reserved=0;
  for(const row of rows||[]){
   const [where,x,y,z,n,m]=row;
   if(where!==dim){other.push(row);reserved+=n;continue}
   for(let i=0;i<n;i++)edits.set(key([x+i,y,z]),m);
  }
 }
 reset(plan);
 function lookup(at){return edits.get(key(at))??original(at)}
 function apply(batch){
  const updates=new Map();
  let count=edits.size+reserved;
  for(const {at,value} of batch){
   if(!within(at)||!at.every(Number.isInteger)||value!=null&&!goodMaterial(value))throw Error('超出当前可搭建范围');
   const k=key(at),next=value==null||value===original(at)?undefined:value;
   const before=updates.has(k)?updates.get(k):edits.get(k);
   count+=Number(next!==undefined)-Number(before!==undefined);
   updates.set(k,next);
  }
  if(count>max)throw Error('本工程最多修改 '+max+' 格，请先还原部分方块');
  for(const [k,m] of updates)if(m===undefined)edits.delete(k);else edits.set(k,m);
  return encode(dim,edits,other);
 }
 return {data,dim,within,index,sourceID,original,lookup,apply,reset,
  get edits(){return edits},get size(){return reserved+edits.size},
  low:oy,high:oy+limit-1,lo:[ox,oy,oz],hi:[ox+w,oy+limit,oz+d]};
}
// The cache key in the ray and navigation workers is the volume object.
// Publish a fresh one only after all cells, textures and light are ready.
// No pointermove writes to this buffer, including while dragging a wall.
async function bake(raw,plan){
 const base=baseData(raw);
 if(!plan?.length)return base;
 const f=field(base,plan),v=base.world,w=v.width,d=v.depth,stride=w*d;
 const dirty=new Set(),writes=[];
 let height=v.height;
 for(const [k,m] of f.edits){
  const at=k.split(',').map(Number);
  if(!f.within(at))continue; // Kept across radius and dimension changes.
  const i=f.index(at);
  height=Math.max(height,at[1]-f.low+1);
  dirty.add(i%stride);writes.push([i,material(m)]);
 }
 if(!writes.length)return base;
 const cells=new Uint16Array(stride*height);cells.set(v.cells);
 const world={...v,height,cells,ids:Object.assign(Object.create(null),v.ids),palette:v.palette.slice(),
  packKey:null,cap:null,ceiling:null,canopy:v.canopy.slice(),sunMap:null,sunKey:'',estimatedSky:null,blockLight:null};
 const top=base.top.slice(),heights=base.heights.slice();
 for(const [i,m] of writes){
  const id=C.volumeId(world,m);
  if(m!=='air'&&world.ids[m]!==id)throw Error('该区域的方块种类过多，请缩小取景范围');
  cells[i]=id;
 }
 if(v.edge)world.edge=v.edge.slice();
 for(const k of dirty){
  let y=height-1;
  while(y>=0&&!cells[y*stride+k])y--;
  top[k]=y<0?0:cells[y*stride+k];heights[k]=world.canopy[k]=y+1;
  if(v.edge)world.edge[k]=Math.max(v.edge[k],Math.ceil(v.fadeWidth||0)+1);
 }
 // A saved section may contain lighting for blocks we can't simulate.
 // Preserve those samples outside the edit. Newly added sky is open air.
 if(v.skyLight){
  const sky=world.skyLight=new Uint8Array(Math.ceil(cells.length/2));sky.fill(255);sky.set(v.skyLight);
  const lightAt=i=>((v.skyLight[i>>1]??255)>>((i&1)*4))&15;
  const pass=new Set(Object.entries(world.ids).filter(([name])=>/glass|ice|leaves|water|@lower|@upper/.test(name)).map(([,i])=>i));
  for(const k of dirty){
   const x=k%w,z=Math.floor(k/w);
   let ceiling=15,changed=false;
   for(let i=k+stride*(world.canopy[k]>v.canopy[k]?world.canopy[k]-1:v.canopy[k]-1);i>=0;i-=stride){
    const id=cells[i],previous=v.cells[i]||0;
    if(id!==previous)changed=true;
    if(!changed){ceiling=lightAt(i);continue}
    const solid=id&&!pass.has(id)&&!v.models[id];
    const side=Math.max(x?lightAt(i-1):0,x+1<w?lightAt(i+1):0,z?lightAt(i-w):0,z+1<d?lightAt(i+w):0)-1;
    ceiling=solid?0:Math.max(0,ceiling===15?15:ceiling-1,side);
    const shift=(i&1)*4;
    sky[i>>1]=(sky[i>>1]&~(15<<shift))|(ceiling<<shift);
    if(solid&&id===previous)changed=false;
   }
  }
 }
 if(v.blockLight){
  world.blockLight=new Uint8Array(cells.length);
  world.blockLight.set(v.blockLight);
 }
 await C.prepareVolume(world,v);
 if(v.blockLight)await C.relightEdits(world,writes);
 const data={...base,world,canopy:world.canopy,top,heights,edge:world.edge||base.edge};
 originals.set(data,base);snapshots.set(data,JSON.stringify(plan));
 return data;
}
C.buildField={max,stroke,baseData,matches,field,bake,key,valid,goodMaterial,validDimension,
 materials:()=>[...blocks].filter(k=>C.handBlock('block/'+k)||C.texSrc('block/'+C.blockFaces('mc:'+k)[0]))};
// A stroke is synchronous for picking/history. Only the most recent snapshot
// may enter a worker. Coalesce consecutive clicks and never bake on drag.
C.attachBuildField=(d,initial,notify)=>{
 const f=field(d.data,initial);
 let revision=0,ready=0,task=null,timer,closed=false;
 d.buildPlan=initial;d.buildRevision=0;
 async function settle(){
  clearTimeout(timer);
  while(!closed&&ready!==revision){
   if(!task){
    const expected=revision;
    task=bake(f.data,d.buildPlan).then(data=>{
     if(closed||revision!==expected)return;
     ready=expected;d.buildRevision=ready;
     notify(data);
    }).finally(()=>{task=null});
   }
   await task;
  }
 }
 function enqueue(plan){
  d.buildPlan=plan;revision++;
  clearTimeout(timer);
  timer=setTimeout(()=>settle().catch(e=>{if(!closed)C.app.warn(e)}),85);
 }
 return {
  field:f,commit:batch=>enqueue(f.apply(batch)),
  restore(plan){
   if(JSON.stringify(plan)===JSON.stringify(d.buildPlan))return;
   f.reset(plan);enqueue(plan);
  },
  settle,get pending(){return ready!==revision},get version(){return revision},
  close(){clearTimeout(timer);closed=true}
 };
};
})();
