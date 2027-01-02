/* Read-only import. No extraction to disk. Reads the ZIP directory then only requested members.
   Anvil layout notes: minecraft.wiki/w/Chunk_format and /w/Region_file_format. */
(() => {
'use strict';
const C=window.CoverStudio,zip=window.fflate,decoder=new TextDecoder();
const MiB=1024*1024,regionName=/(?:^|\/)r\.(-?\d+)\.(-?\d+)\.mca$/i;
const playerFile=/(?:^|\/)(?:playerdata|players\/data)\/([a-f\d-]{32,36})\.dat$/i;
const sleep=()=>new Promise(done=>setTimeout(done,0));
const view=arr=>new DataView(arr.buffer,arr.byteOffset,arr.byteLength);
const bytes=async(file,start,end)=>new Uint8Array(await file.slice(start,end).arrayBuffer());
function check(condition,msg='存档数据不完整，请重新压缩含 level.dat 和 region 的世界为 ZIP'){
 if(!condition)throw Error(msg);
}
function inflate(arr,type,limit){
 if(type===3){check(arr.length<=limit);return arr}
 const pieces=[];let size=0;
 const feed=part=>{size+=part.length;check(size<=limit,'单块存档数据过大，请选较小的区域');pieces.push(part)};
 const stream=type===1?new zip.Gunzip(feed):type===2?new zip.Unzlib(feed):new zip.Inflate(feed);
 for(let i=0;i<arr.length;i+=16384)stream.push(arr.subarray(i,i+16384),i+16384>=arr.length);
 const result=new Uint8Array(size);let n=0;
 for(const piece of pieces){result.set(piece,n);n+=piece.length}
 return result;
}
// Only ask the OS for Level, player and Anvil entries. A directory handle lets
// us skip unrelated folders and defer opening each file until it is sampled.
const relevant=name=>regionName.test(name)||playerFile.test(name)||/(^|\/)level\.dat$/i.test(name)||/\.(schem|litematic|nbt)$/i.test(name);
const ignored=name=>/(?:^|\/)(?:__MACOSX\/|\._)|(?:^|\/)(?:poi|entities)\/r\.-?\d+\.-?\d+\.mca$/i.test(name);
function asEntry(name,file,getFile){
 let pending;
 const resolve=()=>file||(pending??=Promise.resolve().then(getFile).then(f=>file=f));
 return {name,stat:async()=>{await resolve()},get modified(){return file?.lastModified||0},get size(){return file?.size},
  range:async(start,end)=>bytes(await resolve(),start,end),
  read:async(max=96*MiB)=>{
   const f=await resolve();check(f.size<=max,'单个文件过大');return bytes(f,0,f.size);
  }};
}
async function scanFolder(folder,report,signal){
 const entries=[];
 const maybe=async promise=>{try{return await promise}catch(e){if(e.name!=='NotFoundError'&&e.name!=='TypeMismatchError')throw e}};
 const sub=(dir,name)=>maybe(dir.getDirectoryHandle(name));
 const add=(dir,path,name,file)=>entries.push(asEntry(path+'/'+name,file,async()=>{
  signal?.throwIfAborted();
  return (await dir.getFileHandle(name)).getFile();
 }));
 const root=folder.name||'我的世界';
 const scanRegions=async(dir,path)=>{
  if(!dir)return;
  for await(const name of dir.keys()){
   signal?.throwIfAborted();
   if(regionName.test(name)&&!ignored(path+'/'+name)){
    add(dir,path,name);
    if(entries.length%256===0)report('已找到 '+entries.length+' 个存档文件');
   }
  }
 };
 const scanPlayers=async(dir,path)=>{
  if(!dir)return;
  for await(const [name,handle] of dir.entries()){
   signal?.throwIfAborted();
   if(handle.kind==='file'&&playerFile.test(path+'/'+name))add(dir,path,name);
  }
 };
 const dimensions=async(dir,path,depth=0)=>{
  if(!dir||depth>10)return;
  for await(const [name,handle] of dir.entries()){
   signal?.throwIfAborted();
   if(handle.kind!=='directory'||/^(?:entities|poi|data|playerdata|advancements|stats|datapacks|generated|session.lock)$/i.test(name))continue;
   if(name==='region')await scanRegions(handle,path+'/region');
   else await dimensions(handle,path+'/'+name,depth+1);
  }
 };
 signal?.throwIfAborted();
 const level=await maybe(folder.getFileHandle('level.dat'));
 if(level)add(folder,root,'level.dat');
 const [region,nether,end,custom]=await Promise.all(['region','DIM-1','DIM1','dimensions'].map(n=>sub(folder,n)));
 await scanRegions(region,root+'/region');
 if(nether)await scanRegions(await sub(nether,'region'),root+'/DIM-1/region');
 if(end)await scanRegions(await sub(end,'region'),root+'/DIM1/region');
 if(custom)await dimensions(custom,root+'/dimensions');
 if(!entries.some(e=>regionName.test(e.name))){
  // Also allow selecting the region directory itself.
  await scanRegions(folder,root);
 }
 if(level||region||custom||nether||end){
  await scanPlayers(await sub(folder,'playerdata'),root+'/playerdata');
  const players=await sub(folder,'players');
  if(players)await scanPlayers(await sub(players,'data'),root+'/players/data');
 }
 return entries;
}
// Stream DEFLATE members so a large region cannot block the UI or expand
// past its declared size. Old browsers keep the same bounded fflate fallback.
async function regionBytes(blob,limit,signal,report){
 signal?.throwIfAborted();
 let codec;
 try{codec=new DecompressionStream('deflate-raw')}catch{}
 const out=new Uint8Array(limit);
 let written=0,last=performance.now();
 const accept=data=>{
  check(written+data.length<=limit,'ZIP 区域大小与目录不符');
  out.set(data,written);written+=data.length;
  if(performance.now()-last>100){last=performance.now();report('解压附近区域 · '+Math.round(written/Math.max(1,limit)*100)+'%')}
 };
 if(codec){
  const reader=blob.stream().pipeThrough(codec).getReader();
  try{
   while(true){
    signal?.throwIfAborted();
    const {done,value}=await reader.read();if(done)break;
    accept(value);
   }
  }catch(e){reader.cancel().catch(()=>{});throw e}
 }else{
  const decoder=new zip.Inflate(accept),data=new Uint8Array(await blob.arrayBuffer());
  let tick=performance.now();
  for(let i=0;i<data.length;i+=16384){
   signal?.throwIfAborted();
   decoder.push(data.subarray(i,i+16384),i+16384>=data.length);
   if(performance.now()-tick>12){await sleep();tick=performance.now()}
  }
 }
 check(written===limit,'ZIP 区域长度不完整');return out;
}
async function directory(file,allow,signal,report=()=>{}){
 // Single-disk ZIP64 archives are common for long-lived worlds. Read the
 // directory and selected ranges only (PKWARE APPNOTE 4.3.14–16, 4.5.3).
 const len=file.size,tail=await bytes(file,Math.max(0,len-65577),len),end=view(tail);let p=tail.length-22;
 while(p>=0&&(end.getUint32(p,true)!==0x06054b50||p+22+end.getUint16(p+20,true)!==tail.length))p--;
 check(p>=0,'读不到 ZIP 目录。请检查下载是否完整，或重新打包 ZIP。');
 const split='暂不支持分卷 ZIP，请重新打包为单个 ZIP';
 check(end.getUint32(p+4,true)===0&&end.getUint16(p+8,true)===end.getUint16(p+10,true),split);
 const big=(data,i)=>{
  const n=Number(data.getBigUint64(i,true));
  check(Number.isSafeInteger(n),'ZIP 偏移过大');return n;
 };
 let count=end.getUint16(p+10,true),size=end.getUint32(p+12,true),start=end.getUint32(p+16,true);
 if(p>=20&&end.getUint32(p-20,true)===0x07064b50){
  check(end.getUint32(p-16,true)===0&&end.getUint32(p-4,true)===1,split);
  const at=big(end,p-12);
  check(at+56<=len);
  const rec=view(await bytes(file,at,at+56));
  check(rec.byteLength===56&&rec.getUint32(0,true)===0x06064b50&&big(rec,4)>=44,'ZIP64 目录不完整');
  check(big(rec,16)===0&&big(rec,24)===big(rec,32),split);
  count=big(rec,32);size=big(rec,40);start=big(rec,48);
 }
 check(count<=(allow?65535:350000)&&size<48*MiB&&start+size<=len,'此 ZIP 目录过大或不完整，请只打包一个世界后重试');
 const central=await bytes(file,start,start+size),d=view(central),files=[];
 let tick=performance.now();
 for(let j=0,k=0;j<count;j++){
  if(j%512===0&&performance.now()-tick>12){report('正在筛选存档目录 · '+j+' / '+count);await sleep();signal?.throwIfAborted();tick=performance.now()}
  check(k+46<=size&&d.getUint32(k,true)===0x02014b50);
  const flags=d.getUint16(k+8,true),type=d.getUint16(k+10,true);
  let compressed=d.getUint32(k+20,true),unpacked=d.getUint32(k+24,true),local=d.getUint32(k+42,true);
  const nameSize=d.getUint16(k+28,true),extra=d.getUint16(k+30,true),comment=d.getUint16(k+32,true);
  const from=k+46+nameSize;
  check(from+extra+comment<=size);
  const modified=d.getUint32(k+12,true); // DOS date above time, sufficient for sorting.
  const name=decoder.decode(central.subarray(k+46,k+46+nameSize)).replaceAll('\\','/');
  k+=46+nameSize+extra+comment;
  if(allow?!allow(name):!relevant(name)||ignored(name))continue;
  if(compressed===0xffffffff||unpacked===0xffffffff||local===0xffffffff){
   let field=from;
   while(field+4<=from+extra&&d.getUint16(field,true)!==1)field+=4+d.getUint16(field+2,true);
   check(field+4<=from+extra&&d.getUint16(field,true)===1);
   const last=field+4+d.getUint16(field+2,true);field+=4;
   check(last<=from+extra);
   const next=()=>{check(field+8<=last);field+=8;return big(d,field-8)};
   if(unpacked===0xffffffff)unpacked=next();
   if(compressed===0xffffffff)compressed=next();
   if(local===0xffffffff)local=next();
  }
  let dataOffset;
  const region=!allow&&regionName.test(name);
  const offset=async()=>{
   signal?.throwIfAborted();
   if(dataOffset!=null)return dataOffset;
   check(!(flags&1)&&[0,8].includes(type),'不支持加密或特殊压缩，请重新生成普通 ZIP');
   check(compressed<=(allow?5:96)*MiB&&unpacked<=(allow?4:96)*MiB,'单个区域文件超过 96 MiB，请换一个区域');
   const head=view(await bytes(file,local,local+30));
   check(head.byteLength===30&&head.getUint32(0,true)===0x04034b50);
   const start=local+30+head.getUint16(26,true)+head.getUint16(28,true);
   check(start+compressed<=len&&(type!==0||compressed===unpacked));
   dataOffset=start;
   return start;
  };
  const read=async()=>{
   const start=await offset();
   if(type===8&&region)return regionBytes(file.slice(start,start+compressed),unpacked,signal,report);
   const data=await bytes(file,start,start+compressed),result=type===8?inflate(data,0,unpacked):data;
   check(result.length===unpacked);return result;
  };
  // Stored .mca entries are already seekable. Avoid reading an entire region
  // to retrieve its 8 KiB header and the sectors within the camera radius.
  const range=type===0&&region?async(a,b)=>{
   const start=await offset();
   check(a>=0&&a<=b&&a<=unpacked);
   return bytes(file,start+a,start+Math.min(b,unpacked));
  }:undefined;
  files.push({name,read,range,modified,size:unpacked});
 }
 return files;
}
function nbt(buf){
 const v=view(buf);let p=0,budget=1300000;
 const skip=len=>{const k=p;p+=len;check(len>=0&&p<=buf.length,'存档 NBT 截断或结构未知');return k};
 const u8=()=>v.getUint8(skip(1)),i32=()=>v.getInt32(skip(4)),str=()=>{const n=v.getUint16(skip(2));return decoder.decode(buf.subarray(skip(n),p))};
 function read(type,depth,keep=true){
  check(depth<84&&--budget>0,'这个 NBT 数据过于复杂');
  switch(type){
   case 1:return v.getInt8(skip(1));
   case 2:return v.getInt16(skip(2));
   case 3:return i32();
   case 4:{const o=skip(8);return keep?v.getBigInt64(o):null}
   case 5:return v.getFloat32(skip(4));
   case 6:return v.getFloat64(skip(8));
   case 7:{const n=i32();return buf.subarray(skip(n),p)}
   case 8:return str();
   case 9:{
    const k=u8(),n=i32();check(n>=0&&n<=1000000&&(k>0||!n));
    const a=keep?[]:null;
    for(let i=0;i<n;i++){const b=read(k,depth+1,keep);if(keep)a.push(b)}
    return a;
   }
   case 10:{
    const obj=keep?Object.create(null):null;
    while(true){
     const k=u8();if(!k)break;
     const name=str(),retain=keep&&!['entities','Entities','block_entities','TileEntities','structures','Structures','Heightmaps','block_ticks','fluid_ticks','biomes','CarvingMasks','PostProcessing'].includes(name);
     const a=read(k,depth+1,retain);if(retain)obj[name]=a;
    }
    return obj;
   }
   case 11:{const n=i32(),start=skip(4*n);if(!keep)return null;check(n<=500000);return Int32Array.from({length:n},(_,j)=>v.getInt32(start+j*4))}
   case 12:{const n=i32(),start=skip(8*n);if(!keep)return null;return new DataView(buf.buffer,buf.byteOffset+start,n*8)}
   default:throw Error('未知的 NBT 标签类型 '+type);
  }
 }
 check(u8()===10,'文件不是支持的 Java NBT');str();return read(10,0);
}
function unpack(d,count,n=4096,min=4,contiguous=false){
 if(count<=1)return null;
 const index=count<=256?new Uint8Array(n):new Uint16Array(n);
 check(d instanceof DataView&&count<=65536,'区块缺少方块状态数据');
 const bits=Math.max(min,Math.ceil(Math.log2(count))),mask=(1<<bits)-1,per=Math.floor(64/bits);
 const padded=!contiguous&&d.byteLength>=Math.ceil(n/per)*8;
 // Most sections have at most sixteen distinct blocks. Decode both nibbles
 // together and reverse the byte order within each Java long.
 if(bits===4&&d.byteLength>=n/2&&!(n%16)){
  const src=new Uint8Array(d.buffer,d.byteOffset,d.byteLength);
  for(let j=0;j<n/2;j++){
   const v=src[j^7];index[2*j]=v&15;index[2*j+1]=v>>>4;
  }
  return index;
 }
 const word=i=>{
  const off=(i>>1)*8+((i&1)?0:4);
  check(off+4<=d.byteLength,'区块位数与调色板不一致');return d.getUint32(off);
 };
 for(let i=0;i<n;i++){
  const at=padded?Math.floor(i/per)*64+(i%per)*bits:i*bits;
  const offset=at&31,start=at>>5;
  let value=word(start)>>>offset;
  if(offset+bits>32)value|=word(start+1)<<(32-offset);
  index[i]=value&mask;
 }
 return index;
}
const materials=[
 [/(^|_)(air|void_air|cave_air)$|structure_void|barrier|light$|^grass$|seagrass|tall_grass|short_grass|small_dripleaf|fern|mushroom$|rail|tripwire|dead_bush|^snow$|vine$|carpet$|chain$|button$|sapling$|sign$|lever$|roots$|lichen|hanging_|seedling|flower$|tulip$|poppy|dandelion|torchflower|orchid|daisy|azalea$|stem$|coral_fan|kelp|lily_pad/,'air'],
 [/sea_lantern|end_rod|beacon|soul_lantern|soul_torch|froglight/,'aqua'],[/glowstone|lantern|torch|shroomlight|candle|ochre_froglight|campfire|fire$/,'lamp'],[/lava/,'lava'],[/water|bubble_column/,'water'],
 [/magma/,'magma'],[/mossy|moss_block|azalea_leaves/,'moss'],[/grass_block/,'grass'],[/dirt|podzol|farmland|mud|rooted/,'dirt'],[/cherry_leaves/,'pink'],[/spruce_leaves|dark_oak_leaves/,'pine'],[/leaves|cactus/,'leaves'],[/snow|calcite/,'snow'],[/ice/,'ice'],
 [/crimson|nether_brick|netherrack|red_nether/,'nether'],[/obsidian|bedrock|coal_block|sculk|blackstone/,'void'],[/deepslate|polished_basalt|gray_wool/,'slate'],[/basalt/,'basalt'],[/andesite|gravel/,'andesite'],[/tuff/,'tuff'],[/granite/,'granite'],[/diorite/,'diorite'],[/quartz|bone_block/,'quartz'],[/prismarine|oxidized|warped/,'teal'],[/copper|terracotta$|acacia/,'copper'],
 [/birch|sandstone|end_stone/,'quartz'],[/sand|bamboo/,'sand'],[/gold|bell$|honey/,'gold'],[/emerald/,'emerald'],[/lapis/,'blue'],[/diamond/,'aqua'],[/iron/,'iron'],[/hay/,'hay'],[/bookshelf|chest|crafting_table/,'oak'],
 [/spruce|dark_oak|mangrove|mushroom_stem/,'wood'],[/log|wood|barrel/,'oak'],[/planks|oak|jungle|bamboo|fence|door/,'plank'],[/light_blue/,'blueice'],[/light_gray/,'slab'],[/magenta/,'magenta'],[/cherry|pink/,'pink'],[/blue/,'blue'],[/brown/,'wood'],[/cyan/,'cyan'],[/lime/,'lime'],[/green/,'pine'],[/orange/,'copper'],[/redstone/,'redstone'],[/red/,'red'],[/purple|purpur|amethyst/,'amethyst'],[/black/,'black'],[/white/,'white'],[/yellow/,'yellow'],[/glass/,'glass'],[/brick(?!.*stone)/,'brick'],[/slab/,'slab']
];
// A compact descriptor travels with the palette. Do not embed state strings
// from a world directly in material keys or in CSS.
function detailShape(name,src,token){
 if(!/(_slab|_stairs|_fence|_fence_gate|_wall|_pane|_door|_trapdoor|_carpet|_torch|^torch|^lantern|^soul_lantern|^ladder|^iron_bars|^chain|^snow|^dirt_path|^farmland)$/.test(name))return '';
 const props=src?.Properties||src?.properties||{};
 const get=k=>String(props[k]??token.split(k+'=')[1]?.split(/[,\]]/)[0]??'');
 const face=['north','east','south','west'].indexOf(get('facing'));
 const d=Math.max(0,face);
 if(name==='snow')return 'snow'+C.clamp(parseInt(get('layers'))||1,1,8);
 if(name==='dirt_path'||name==='farmland')return 'path';
 if(name.endsWith('_stairs')){
  const corner=get('shape');
  return 'stair'+(d+(get('half')==='top'?4:0))+(/^(inner|outer)_(left|right)$/.test(corner)?corner:'');
 }
 if(name.endsWith('_slab'))return get('type')==='double'?'':get('type')==='top'?'upper':'lower';
 if(/_trapdoor$/.test(name)){
  if(get('open')==='true')return 'door'+d;
  return get('half')==='top'?'lid':'mat';
 }
 if(name.endsWith('_door')||name==='ladder')return 'door'+((d+(get('open')==='true'?get('hinge')==='right'?3:1:0))%4);
 if(name.endsWith('torch'))return 'torch'+(face<0?4:d);
 if(name.endsWith('lantern'))return get('hanging')==='true'?'hanging':'lamp';
 if(name.endsWith('_carpet'))return 'carpet';
 if(name==='chain')return 'chain';
 const cat=name.endsWith('_wall')?'wall':/_pane$|^iron_bars$/.test(name)?'pane':'fence';
 const mask=name.endsWith('_gate')?(d%2?5:10):['north','east','south','west'].reduce((m,k,i)=>m|(['true','low','tall'].includes(get(k))?1<<i:0),0);
 return cat+mask;
}
function materialFor(src){
 const token=String(typeof src==='string'?src:src?.Name||src?.id||src?.name||'air').replace(/^minecraft:/,'');
 const raw=token.split('[')[0];
 const shape=detailShape(raw,src,token);
 if(raw==='farmland'&&String(src?.Properties?.moisture??src?.properties?.moisture??token.match(/moisture=(\d)/)?.[1])==='7')return 'mc:farmland_moist@path';
 if(shape){
  if(raw.endsWith('_carpet'))return (C.blockName(raw.slice(0,-7)+'_wool')||'mc:white_wool')+'@carpet';
  const wood=raw.replace(/_(?:trap)?door$/,'_planks');
  let k=/lantern|torch/.test(raw)?'lamp':raw==='ladder'?'plank':/iron_bars|^chain$/.test(raw)?'iron':baseMaterial(wood);
  if(k!=='air')return k+'@'+shape;
 }
 return baseMaterial(src);
}
C.worldMaterial=materialFor;
function paletteMaterial(src){
 const base=C.modelMaterial(src,materialFor(src));
 // Keep fluid apart from the solid sub-boxes. Upper and lower slabs can
 // have identical textures and very different visible water surfaces.
 const props=src?.Properties||src?.properties;
 const token=typeof src==='string'?src:src?.Name||src?.id||src?.name||'';
 if(base==='mc:water'||base==='water'){
  const level=Number(props?.level??token.match(/(?:\[|,)level=(\d{1,2})[,\]]/)?.[1]);
  return level>=1&&level<8&&Number.isInteger(level)?base+'~'+(8-level):base;
 }
 const wet=props?.waterlogged??/(?:\[|,)waterlogged=true[,\]]/.test(token);
 return (wet===true||wet==='true')&&base.includes('@')?base+'~8':base;
}
C.paletteMaterial=paletteMaterial;
function baseMaterial(src){
 const token=String(typeof src==='string'?src:src?.Name||src?.id||src?.name||'air').replace(/^minecraft:/,'');
 let name=token.split('[')[0];
 if(name==='grass')name='short_grass';
 if(/^(?:wheat|beetroots|carrots|potatoes|sweet_berry_bush)$/.test(name)){
  const age=Number(src?.Properties?.age??src?.properties?.age??token.match(/age=(\d+)/)?.[1]??0);
  name+='_stage'+(/^(?:carrots|potatoes)$/.test(name)?[0,0,1,1,2,2,2,3][age]:age);
 }
 if(/^(?:tall_grass|large_fern|lilac|rose_bush|peony|sunflower|pitcher_plant)$/.test(name)){
  const upper=src?.Properties?.half==='upper'||src?.properties?.half==='upper'||token.includes('half=upper');
  name+=upper?'_top':'_bottom';
 }
 if(/^(?:seagrass|tall_seagrass|kelp|kelp_plant)$/.test(name))return 'mc:water';
 if(/^(air|cave_air|void_air|light|structure_void|barrier|moving_piston)$/.test(name))return 'air';
 if(/(torch|lantern)$/.test(name)&&!name.includes('sea_lantern')&&!name.includes('jack_o'))return 'lamp';
 if(/(_plate|_button|_rail|_sign|_torch|_candle|_fan)$/.test(name))return 'air';
 if(name==='magma_block')return 'magma';
 if(name==='ladder')return 'plank';
 const actual=C.blockName?.(name);if(actual)return actual;
 if(name.startsWith('stone')||name.startsWith('cobblestone'))return 'stone';
 if(name==='sea_lantern'||name==='glowstone'||name==='shroomlight'||name.endsWith('froglight'))return 'lamp';
 for(const [regex,mat] of materials)if(regex.test(name))return mat;
 return 'stone';
}
function chunkIndices(region,rx,rz,length=region.length){
 const v=view(region),r=[];if(region.length<8192)return r;
 for(let j=0;j<1024;j++){
  const val=v.getUint32(j*4),offset=(val>>>8)*4096;if(offset<8192||offset+5>length||!(val&255))continue;
  const x=rx*32+(j%32),z=rz*32+(j>>5);
  r.push({x,z,offset,size:(val&255)*4096});
 }
 return r;
}
function parseChunk(bytes,desc,block){
 const v=view(bytes),p=desc.offset,n=v.getUint32(p),method=bytes[p+4];
 check(n>1&&n+4<=desc.size&&p+n+4<=bytes.length);
 check(method>=1&&method<=3,'区块采用外部或 LZ4 压缩，暂不支持');
 const arr=inflate(bytes.subarray(p+5,p+4+n),method,12*MiB),tag=nbt(arr);
 const root=tag.Level||tag;
 const sections=root.sections||root.Sections||[];
 const out=[];
 for(const section of sections){
  const state=section.block_states||section,palette=state.palette||state.Palette;
  if(!palette?.length){if(section.Blocks)throw Error('暂不支持旧数字方块 ID 的存档，请使用较新的 Java 版世界');continue}
  const table=palette.map(block);
  // Copy only the two 2 KiB light planes. A cached subarray would otherwise
  // retain the complete, uncompressed NBT tree.
  const light=section.BlockLight?.length===2048?section.BlockLight.slice():null;
  const sky=section.SkyLight?.length===2048?section.SkyLight.slice():null;
  if(!light&&table.every(m=>m==='air')&&(!sky||sky.every(x=>x===255)))continue;
  out.push({base:section.Y*16,table,light,sky,data:unpack(state.data||state.BlockStates,table.length)});
 }
 return out;
}

C.zipEntries=directory;
const label=path=>path.replace(/\/?region\/?$/i,'').split('/').filter(Boolean).pop();
const center=(item,size)=>[item.x*size+size/2,item.z*size+size/2];
const sqr=x=>x*x;
const d2=([x,z],[u,v])=>sqr(x-u)+sqr(z-v);
const nearest=(list,pos,size)=>list.reduce((a,b)=>!a||d2(center(a,size),pos)>d2(center(b,size),pos)?b:a,null);
function terrain(v,origin,prefer,metrics){
 const {data:V}=v,{width:X,height:Y,depth:Z,cells:B,ids}=V,stride=X*Z;
 const top=new Uint16Array(stride),heights=new Uint16Array(stride),canopy=new Uint16Array(stride);
 const isPlant=key=>C.plantModel(key)||C.thinDetail(key.split('@')[2]?.split(/[~,]/)[0]||'');
 const natural=new Set(Object.entries(ids).filter(([key])=>isPlant(key)||/leaves|grass|flower|poppy|dandelion|fern|vine|bush|petals|sapling|orchid|lily|tulip|daisy/.test(key)&&!key.includes('grass_block')&&key!=='grass').map(([,id])=>id));
 const plantIds=new Set(Object.entries(ids).filter(([key])=>isPlant(key)).map(([,id])=>id));
 const built=new Set(Object.entries(ids).filter(([key])=>/brick|plank|quartz|bookshelf|terracotta|glass|concrete|redstone|wool|lantern|copper|crafting|smooth_stone|polished|stained|furnace|lamp|prismarine/.test(key)).map(([,id])=>id));
 let count=0,highest=0,lowest=Y,cx=prefer[0],cz=prefer[1],score=-Infinity,spot=null;
 for(let k=0;k<stride;k++){
  let y=Y-1;
  while(y>=0&&!B[y*stride+k])y--;
  if(y<0)continue;
  count++;top[k]=B[y*stride+k];canopy[k]=y+1;
  while(y>0&&natural.has(B[y*stride+k]))y--;
  if(plantIds.has(top[k]))top[k]=B[y*stride+k];
  heights[k]=y+1;
  highest=Math.max(highest,y+1);lowest=Math.min(lowest,y+1);
  const x=k%X,z=Math.floor(k/X);
  if(built.has(top[k])){
   const q=y-Math.hypot(x-cx,z-cz)*.17;
   if(q>score){spot=[x,z];score=q}
  }
 }
 V.canopy=canopy;V.floor=lowest;
 check(count>0,'当前范围没有可见方块，请换另一个区域');
 // Regions can contain many chunks whose headers exist but whose terrain is empty.
 // Keep the initial subject away from these boundaries without inventing terrain.
 const edge=new Uint16Array(stride);
 for(let k=0;k<stride;k++)if(heights[k]){
  edge[k]=1+Math.min(k%X?edge[k-1]:0,k>=X?edge[k-X]:0);
 }
 let margin=1;
 for(let k=stride-1;k>=0;k--)if(edge[k]){
  edge[k]=Math.min(edge[k],1+((k+1)%X?edge[k+1]:0),1+(edge[k+X]||0));
  margin=Math.max(margin,edge[k]);
 }
 let best=Infinity,focus=[cx,cz];
 for(let i=0;i<stride;i++)if(heights[i]){
  const x=i%X,z=Math.floor(i/X),source=spot||[cx,cz];
  const ds=sqr(x-source[0])+sqr(z-source[1])+sqr(Math.max(0,Math.min(48,margin)-edge[i]))*(spot?.35:18);
  if(ds<best){best=ds;focus=[x,z]}
 }
 // Only fade finite world samples. A void around an End island and the
 // silhouette of a standalone schematic are deliberate.
 if(metrics.place?.dim===OVER&&margin>=22){
  V.edge=edge;V.fadeWidth=Math.min(38,margin*.52);
 }
 return {world:V,heights,top,origin,focus,lowest,highest,edge,canopy,...metrics};
}
// Litematica stores signed subregion extents and tightly packed Java longs.
// Normalize all subregions before allocating the shared volume.
function litematic(regions){
 const entries=Object.values(regions),bounds=[Infinity,Infinity,Infinity],high=[-Infinity,-Infinity,-Infinity];
 check(entries.length&&entries.length<=256,'蓝图需要 1 到 256 个区域');
 let work=0;
 const plans=entries.map(r=>{
  const size=[],start=[];
  for(const [i,key] of ['x','y','z'].entries()){
   const v=r.Size?.[key],p=r.Position?.[key];
   check(Number.isInteger(p)&&Number.isInteger(v)&&v!==0&&Math.abs(v)<=512,'蓝图分区尺寸或位置无效');
   size[i]=Math.abs(v);start[i]=p+Math.min(0,v+1);
   bounds[i]=Math.min(bounds[i],start[i]);high[i]=Math.max(high[i],start[i]+size[i]);
  }
  const count=size[0]*size[1]*size[2];work+=count;
  check(work<=20000000,'蓝图分区总格数过大');
  const palette=r.BlockStatePalette;
  check(Array.isArray(palette)&&palette.length&&palette.length<=65536,'蓝图调色板无效');
  if(palette.length>1){
   const bits=Math.max(2,Math.ceil(Math.log2(palette.length)));
   check(r.BlockStates instanceof DataView&&r.BlockStates.byteLength>=8*Math.ceil(count*bits/64),'蓝图方块数据不完整');
  }
  return {r,size,start,count,palette};
 });
 const [W,H,D]=high.map((v,i)=>v-bounds[i]);
 check(Math.max(W,H,D)<=512&&W*H*D<=15300000,'蓝图范围超过 512 格或总体积过大');
 const v=C.makeVolume(W,D,H);
 for(const {r,size:[w,h,d],start,count,palette} of plans){
  const states=unpack(r.BlockStates,palette.length,count,2,true);
  const ids=palette.map(n=>v.material(paletteMaterial(n))),[ox,oy,oz]=start.map((p,i)=>p-bounds[i]);
  let i=0;
  for(let y=0;y<h;y++)for(let z=0;z<d;z++){
   let j=v.offset(ox,oy+y,oz+z);
   for(let x=0;x<w;x++,i++,j++){
    const id=ids[states?states[i]:0];
    check(id!==undefined,'蓝图存在无效方块编号');
    if(id)v.data.cells[j]=id;
   }
  }
 }
 return v;
}
C.structureVolume=raw=>{
 const tag=nbt(raw[0]===31?inflate(raw,1,84*MiB):raw),a=tag.Schematic||tag;
 if(a.Regions)return litematic(a.Regions);
 const W=a.Width||a.size?.[0],D=a.Length||a.size?.[2],H=a.Height||a.size?.[1];
 check([W,D,H].every(n=>Number.isInteger(n)&&n>0&&n<=512)&&W*D*H<=15300000,'蓝图尺寸不支持，请使用单轴不超过 512 格的 .schem 或结构文件');
 const v=C.makeVolume(W,D,H),B=v.data.cells;
 if(a.Palette||a.Blocks?.Palette){
  const b=a.Blocks?.Palette?a.Blocks:a,items=Object.entries(b.Palette),data=b.Data||b.BlockData;
  check(items.length<=65536&&data instanceof Uint8Array,'蓝图调色板不完整');
  const table=Object.create(null);
  for(const [key,i] of items)table[i]=v.material(paletteMaterial(key));
  for(let k=0,p=0;k<B.length;k++){
   let val=0,bits=0,byte;
   do{
    check(p<data.length&&bits<=28,'蓝图方块数据已损坏');
    byte=data[p++];val|=(byte&127)<<bits;bits+=7;
   }while(byte&128);
   check(table[val]!==undefined,'蓝图存在无效的方块编号');B[k]=table[val];
  }
 }else if(Array.isArray(a.blocks)&&Array.isArray(a.palette)){
  const table=a.palette.map(n=>v.material(paletteMaterial(n)));
  for(const b of a.blocks)if(b.pos?.length===3&&table[b.state])v.put(...b.pos,table[b.state]);
 }else throw Error('不支持这个蓝图版本，请选择 Sponge .schem 或 Java 结构 NBT');
 return v;
};
function readSchematic(raw,title){
 const v=C.structureVolume(raw),W=v.data.width,D=v.data.depth;
 const at=terrain(v,[0,0,0],[Math.floor(W/2),Math.floor(D/2)],{chunks:0,failed:0,title});
 measureBuilding(at);
 return {title,regions:[],x:0,z:0,sample:async()=>at};
}
const OVER='minecraft:overworld';
const dimensions={[OVER]:'主世界','minecraft:the_nether':'下界','minecraft:the_end':'末地'};
C.dimensionName=key=>dimensions[key]||String(key||'主世界');
const dimension=value=>{
 if(value==null||value===0)return OVER;
 if(value===-1)return 'minecraft:the_nether';
 if(value===1)return 'minecraft:the_end';
 const id=String(value).toLowerCase();
 return id.includes(':')?id:'minecraft:'+id;
};
function regionEntry(file){
 const m=file.name.match(regionName);if(!m)return;
 const dir=file.name.slice(0,m.index);
 // Region, entity and POI files have the same basename.
 if(/(?:^|\/)(?:poi|entities)$/i.test(dir))return;
 let prefix=dir.replace(/(?:^|\/)region$/i,''),dim=OVER,modern=false;
 const path=prefix.match(/(?:^|\/)dimensions\/([a-z0-9_.-]+)\/([a-z0-9_.\/-]+)$/i);
 const legacy=prefix.match(/(?:^|\/)DIM(-?1)$/i);
 if(path){dim=(path[1]+':'+path[2]).toLowerCase();prefix=prefix.slice(0,path.index);modern=true}
 else if(legacy){dim=dimension(+legacy[1]);prefix=prefix.slice(0,legacy.index)}
 return Object.assign(file,{x:+m[1],z:+m[2],prefix,dim,modern});
}
const uuidKey=value=>{
 if(typeof value==='string')return value.replaceAll('-','').toLowerCase();
 if(value?.length===4)return Array.from(value,n=>(n>>>0).toString(16).padStart(8,'0')).join('');
 return '';
};
async function metadata(entry){
 if(!entry||entry.size>12*MiB)return null;
 try{
  const bytes=await entry.read(12*MiB),root=nbt(bytes[0]===31?inflate(bytes,1,12*MiB):bytes);
  return root.Data||root;
 }catch{return null}
}
const inWorld=n=>Number.isFinite(n)&&Math.abs(n)<=30000000;
function playerPosition(p){
 if(!p)return null;
 const pos=p.Pos||p.pos,rot=p.Rotation||p.rotation;
 if(!pos||![pos[0],pos[1],pos[2]].every(inWorld))return null;
 const yaw=rot?.[0]??rot?.yaw,pitch=rot?.[1]??rot?.pitch;
 const facing=Number.isFinite(yaw)&&Number.isFinite(pitch);
 const pose=String(p.Pose||p.pose||'').toLowerCase();
 return {kind:'player',x:pos[0],y:pos[1],z:pos[2],dim:dimension(p.Dimension??p.dimension),
  yaw:facing?yaw:0,pitch:facing?C.clamp(pitch,-90,90):0,facing,
  eye:pose.includes('crouch')?1.27:/swim|fall_flying/.test(pose)?.4:1.62};
}
// A single-player save can embed the player in level.dat or identify a
// separate UUID file. Do not read every player's inventory on a server map.
async function worldLocations(files,prefix,available,signal){
 const root=prefix?prefix+'/':'';
 const meta=await metadata(files.find(e=>e.name===root+'level.dat'))||{};
 const player=playerPosition(meta.Player||meta.player);
 const owner=uuidKey(meta.singleplayer_uuid||meta.Player?.UUID);
 const records=files.flatMap(file=>{
  const m=playerFile.exec(file.name);
  return m&&file.name.slice(0,m.index)===prefix?[{id:uuidKey(m[1]),file}]:[];
 });
 // Only rank other files by date when there isn't an explicit single-player
 // location. Avoid synchronous stats on every player on large server saves.
 const byDate=!player&&!records.some(r=>r.id===owner)&&records.length>1;
 if(byDate)for(let n=0;n<records.length;n+=16){
  signal?.throwIfAborted();
  await Promise.all(records.slice(n,n+16).map(({file})=>file.stat?.().catch(()=>{})));
 }
 records.sort((a,b)=>Number(b.id===owner)-Number(a.id===owner)||(byDate?(b.file.modified||0)-(a.file.modified||0):0));
 const places=[];
 const add=(name,get,regionDim)=>places.push({key:String(places.length),name,get,regionDim});
 if(player)add('单人玩家',async()=>player);
 const seen=new Set(player&&owner?[owner]:[]);
 for(const {id,file} of records){
  if(seen.has(id))continue;
  seen.add(id);
  const name=id===owner?'单人玩家':records.length===1?'玩家位置':'玩家 · '+id.slice(0,8);
  add(name,async()=>playerPosition(await metadata(file)));
 }
 const spawn=meta.spawn||meta.Spawn,vec=spawn?.pos;
 const x=vec?.[0]??meta.SpawnX,z=vec?.[2]??meta.SpawnZ,dim=dimension(spawn?.dimension);
 const hasSpawn=inWorld(x)&&inWorld(z)&&available.has(dim);
 if(hasSpawn)add('世界出生点',async()=>({x,z,dim,kind:'spawn'}));
 for(const dim of available.keys())add(C.dimensionName(dim)+' · 已生成区域',async()=>({dim,kind:'region'}),dim);
 let notice='',initial;
 for(const place of places){
  const point=await place.get();
  if(point&&available.has(point.dim)){initial={...point,key:place.key,name:place.name,notice};break}
  notice=point?'缺少'+C.dimensionName(point.dim)+'区块':'无法读取玩家坐标';
  // If the owner is missing, fall back to terrain instead of silently
  // opening another player's point of view.
  if(places.length>1){
   const fallback=places.find(v=>v.name==='世界出生点'||v.name.endsWith('已生成区域'));
   initial={...await fallback.get(),key:fallback.key,name:fallback.name,notice};break;
  }
 }
 return {places,initial};
}
C.openWorld=async(files,report=()=>{},signal)=>{
 const folder=files?.kind==='directory'?files:null;
 const chosen=folder?[folder]:Array.from(files||[]);
 check(chosen.length>0,'请选择一个 Java 版存档 ZIP');
 signal?.throwIfAborted();
 report('正在读取存档目录');
 let entries=[];
 if(folder)entries=await scanFolder(folder,report,signal);
 else if(chosen.length===1&&/\.zip$/i.test(chosen[0].name))entries=await directory(chosen[0],null,signal,report);
 else{
  // webkitdirectory fallback. Even File.size and lastModified can involve
  // synchronous disk access in Chromium. Filter by path before reading either.
  let tick=performance.now();
  for(const f of chosen){
   const name=(f.webkitRelativePath||f.name).replaceAll('\\','/');
   if(relevant(name)&&!ignored(name))entries.push(asEntry(name,f));
   if(performance.now()-tick>12){report('正在筛选区块 · '+entries.length+' 个文件');await sleep();signal?.throwIfAborted();tick=performance.now()}
  }
 }
 signal?.throwIfAborted();
 const valid=entries;
 for(const e of valid)e.name=e.name.replace(/^(?:\.\/|\/)+/,'');
 const regions=valid.map(regionEntry).filter(r=>r&&Math.abs(r.x)<60000&&Math.abs(r.z)<60000);
 if(!regions.length){
  const blueprint=valid.find(e=>/\.(schem|nbt|litematic)$/i.test(e.name));
  if(blueprint)return readSchematic(await blueprint.read(),blueprint.name.split('/').pop());
  throw Error('ZIP 中没有找到地形区块。请检查压缩包内有 level.dat 和 region/r.x.z.mca，并确认选择的是 Java 版世界。');
 }
 const roots=new Map();
 for(const r of regions)roots.set(r.prefix,(roots.get(r.prefix)||0)+1);
 const levels=new Set(valid.filter(e=>/(^|\/)level\.dat$/.test(e.name)).map(e=>e.name.replace(/\/?level\.dat$/,'')));
 const prefix=[...roots.keys()].sort((a,b)=>Number(levels.has(b))-Number(levels.has(a))||roots.get(b)-roots.get(a))[0];
 const title=label(prefix)||chosen[0].name.split('/').pop();
 const available=new Map();
 // A partially upgraded save can contain the same coordinates twice.
 for(const r of regions.filter(r=>r.prefix===prefix).sort((a,b)=>Number(b.dim===OVER)-Number(a.dim===OVER))){
  if(!available.has(r.dim))available.set(r.dim,new Map());
  const map=available.get(r.dim),key=r.x+','+r.z;
  if(!map.has(key)||r.modern)map.set(key,r);
 }
 const piecesFor=dim=>Array.from(available.get(dim)?.values()||[]);
 report('正在查找玩家位置…');
 const {places,initial}=await worldLocations(valid,prefix,available,signal);
 signal?.throwIfAborted();
 // Folder imports only slice the Anvil header and requested chunk sectors.
 // ZIP members are decompressed on demand, retaining at most one region.
 let current=null,last=null;
 async function read(region){
  if(current!==region){
   signal?.throwIfAborted();
   const input=region.range?await region.range(0,8192):await region.read();
   const chunks=chunkIndices(input,region.x,region.z,region.size);
   current=region;last={input,chunks};
  }
  return last;
 }
 // Keep compact decoded sectors for radius changes and nearby re-framing.
 // Never share a chunk between worlds, dimensions or changed resource packs.
 const headers=new Map(),parsed=new Map();
 let cacheBytes=0;
 async function indexOfRegion(r){
  if(!headers.has(r))headers.set(r,(await read(r)).chunks);
  return headers.get(r);
 }
 function remember(key,sections){
  const bytes=sections.reduce((n,p)=>n+(p.data?.byteLength||0)+(p.light?.byteLength||0)+(p.sky?.byteLength||0)+p.table.length*48+192,128);
  if(bytes>40*MiB)return;
  while(parsed.size&&(cacheBytes+bytes>40*MiB||parsed.size>=400)){
   const first=parsed.keys().next().value;cacheBytes-=parsed.get(first).bytes;parsed.delete(first);
  }
  parsed.set(key,{sections,bytes});cacheBytes+=bytes;
 }
 async function locate(point){
  const pieces=piecesFor(point.dim);
  check(pieces.length,'没有找到'+C.dimensionName(point.dim)+'的区块');
  const proposed=point.x!=null?[point.x,point.z]:[0,0];
  const closest=pieces.slice().sort((a,b)=>d2(center(a,512),proposed)-d2(center(b,512),proposed));
  const exact=pieces.find(r=>r.x===Math.floor(proposed[0]/512)&&r.z===Math.floor(proposed[1]/512));
  if(exact){closest.splice(closest.indexOf(exact),1);closest.unshift(exact)}
  for(const r of closest.slice(0,8)){
   const chunks=await indexOfRegion(r);if(!chunks.length)continue;
   const pos=point.x!=null?proposed:[0,1].map(i=>chunks.reduce((s,c)=>s+center(c,16)[i],0)/chunks.length);
   // On a chunk boundary, both centres can be equally near. Check the
   // containing chunk first, even at zero and at negative multiples of 16.
   if(point.x!=null){
    const cx=Math.floor(pos[0]/16),cz=Math.floor(pos[1]/16);
    if(chunks.some(chunk=>chunk.x===cx&&chunk.z===cz))return point;
   }
   const [x,z]=center(nearest(chunks,pos,16),16);
   return {...point,x,z,kind:'region',notice:point.x!=null?'目标区块未保存，改用附近已生成区域':point.notice};
  }
  throw Error('没有可读的区块，请选择包含建筑的有效区域文件');
 }
 report('定位玩家附近的区块…');
 const start=await locate(initial);
 async function position(key){
  if(key===start.key&&start.kind!=='region')return start;
  const selected=places.find(p=>p.key===key);
  const point=await selected?.get();
  check(point,'无法读取这个玩家的位置');
  return locate({...point,key,name:selected.name});
 }
 async function sample(cx=start.x,cz=start.z,progress=report,options={}){
  check([cx,cz].every(inWorld),'坐标超出范围');
  const spot=options.place||(cx===start.x&&cz===start.z?start:{kind:'manual',dim:start.dim,x:cx,z:cz});
  const pieces=piecesFor(spot.dim);
  const radius=[4,6,8].includes(options.radius)?options.radius:6,span=radius*32;
  let rx=Math.floor(cx/16)-radius,rz=Math.floor(cz/16)-radius;
  const within=r=>r.x*32<rx+2*radius&&(r.x+1)*32>rx&&r.z*32<rz+2*radius&&(r.z+1)*32>rz;
  let nearby=pieces.filter(within);
  check(nearby.length>0,'选定的坐标不在这些区域里');
  let located=false;
  for(const region of nearby){
   const chunks=await indexOfRegion(region);if(chunks.some(c=>c.x>=rx&&c.z>=rz&&c.x<rx+radius*2&&c.z<rz+radius*2)){located=true;break}
  }
  if(!located){
   const chunks=await indexOfRegion(nearest(nearby,[cx,cz],512));
   check(chunks.length,'这个区域没有可以读取的区块');
   [cx,cz]=center(nearest(chunks,[cx,cz],16),16);rx=Math.floor(cx/16)-radius;rz=Math.floor(cz/16)-radius;
   nearby=pieces.filter(within);
  }
  // Start with the already inflated region selected by locate().
  if(nearby.includes(current))nearby=[current,...nearby.filter(r=>r!==current)];
  const sections=[];let total=0,failed=0,lastError='',min=Infinity,max=-Infinity,playerLoaded=false;
  let tick=performance.now(),reused=0;
  const cover=4*radius*radius;
  progress('准备读取 '+2*radius+' × '+2*radius+' 区块');
  signal?.throwIfAborted();
  const common=new Map();
  const block=src=>{
   const name=src?.Name||src?.id||src?.name;
   if(!name||src.Properties||src.properties)return paletteMaterial(src);
   let key=common.get(name);
   if(key==null){key=paletteMaterial(src);if(common.size<4096)common.set(name,key)}
   return key;
  };
  const append=(item,s)=>{
   if(spot.kind==='player'&&s.length&&item.x===Math.floor(spot.x/16)&&item.z===Math.floor(spot.z/16))playerLoaded=true;
   for(const part of s)if(Number.isInteger(part.base)&&part.base>=-2048&&part.base<2048){
    sections.push({...part,x:(item.x-rx)*16,z:(item.z-rz)*16});
    min=Math.min(min,part.base);max=Math.max(max,part.base+16);
   }
   total++;
  };
  for(const r of nearby){
   const chunks=await indexOfRegion(r),batches=[];
   // File.slice().arrayBuffer() involves a browser round trip. Coalesce
   // neighbouring sectors instead of doing up to 256 separate disk reads.
   for(const item of chunks.slice().sort((a,b)=>a.offset-b.offset)){
    if(item.x<rx||item.z<rz||item.x>=rx+radius*2||item.z>=rz+radius*2)continue;
    const key=C.pack?.key+'|'+r.dim+'|'+item.x+','+item.z,cached=parsed.get(key);
    if(cached){
     parsed.delete(key);parsed.set(key,cached);
     append(item,cached.sections);reused++;continue;
    }
    let group=batches.at(-1);
    if(!group||r.range&&(item.offset-group.end>8192||item.offset+item.size-group.start>2*MiB)){
     group={start:r.range?item.offset:0,end:item.offset,items:[]};batches.push(group);
    }
    group.end=Math.max(group.end,item.offset+item.size);group.items.push({item,key});
   }
   // Limit simultaneous slice reads to four (at most 8 MiB). Parse the
   // result in file order so caches and palettes stay deterministic.
   for(let b=0;b<batches.length;b+=4){
    signal?.throwIfAborted();
    const batch=batches.slice(b,b+4);
    const inputs=r.range?await Promise.all(batch.map(g=>r.range(g.start,g.end))):[(await read(r)).input];
    signal?.throwIfAborted();
    for(const [i,group] of batch.entries()){
     const input=inputs[i];
     for(const {item,key} of group.items){
      try{
       const s=parseChunk(input,{...item,offset:item.offset-group.start},block);
       remember(key,s);append(item,s);
      }catch(err){failed++;lastError=err.message}
      if(performance.now()-tick>12){progress('已读 '+total+' 个区块 · 目标范围 '+radius*2+' × '+radius*2,(total+failed)/cover);await sleep();signal?.throwIfAborted();tick=performance.now()}
     }
    }
   }
  }
  check(sections.length,lastError||'这个范围没有生成区块，请换一个区域');
  signal?.throwIfAborted();
  progress('构建地形 · '+total+' 个区块'+(reused?'，复用 '+reused+' 个':''));
  const limit=Math.min(512,Math.floor(30000000/(span*span*16))*16);
  const low=max-min<=limit?min:spot.kind==='player'?C.clamp(Math.floor(spot.y/16)*16-limit/2,min,max-limit):max-limit;
  const v=C.makeVolume(span,span,Math.min(limit,max-low)),B=v.data.cells;
  const emitted=sections.some(s=>s.light)?new Uint8Array(B.length):null;
  if(emitted)v.data.blockLight=emitted;
  // Keep skylight packed. Two adjacent X coordinates share one byte.
  const sky=sections.some(s=>s.sky)?new Uint8Array(B.length/2):null;
  if(sky){v.data.skyLight=sky;sky.fill(255)}
  for(const s of sections){
   if(performance.now()-tick>13){await sleep();signal?.throwIfAborted();tick=performance.now()}
   if(s.base<low||s.base>=low+v.data.height)continue;
   const map=s.table.map(v.material);
   for(let j=0;j<256;j++){
    const at=s.x+span*(s.z+(j&15)+span*(s.base-low+(j>>>4)));
    if(s.data){for(let i=0;i<16;i++)B[at+i]=map[s.data[(j<<4)+i]]||0}
    else if(map[0])B.fill(map[0],at,at+16);
    if(s.sky)for(let i=0;i<8;i++)sky[(at>>1)+i]=s.sky[j*8+i];
    if(s.light)for(let i=0;i<8;i++){
     const value=s.light[j*8+i];emitted[at+2*i]=value&15;emitted[at+2*i+1]=value>>4;
    }
   }
  }
  const origin=[rx*16,low,rz*16],point=[Math.floor(cx)-origin[0],Math.floor(cz)-origin[2]];
  const place=spot.kind==='player'&&!playerLoaded?{...spot,kind:'region',notice:'玩家区块无法读取，已显示附近地形'}:{...spot};
  const result=terrain(v,origin,point,{chunks:total,reused,failed,title,radius,place});
  if(playerLoaded||place.kind!=='region'&&result.heights[point[0]+point[1]*span])result.focus=point;
  C.netherInterior(result);
  return result;
 }
 return {title,regions:piecesFor(start.dim).map(r=>({x:r.x,z:r.z})),locations:places.map(({key,name,regionDim})=>regionDim?{key,name,regionDim}:{key,name}),position,start,x:start.x,z:start.z,sample};
};
// A schematic is a bounded building. Framing a roof block as though it were a
// landscape feature often places the initial camera on that same roof.
function measureBuilding(data){
 const {world:v,top,heights}=data,{width:W,depth:D,height:H,cells}=v,S=W*D;
 let base=0,first=-1;
 const corners=[W-1,D-1,0,0],groundVotes=new Map();
 for(let y=0;y<H;y++){
  let used=0;
  for(let k=0;k<S;k++)if(cells[k+y*S])used++;
  if(!used&&first<0)continue;
  if(first<0){first=y;base=y}
  if(y>first+Math.min(12,H*.3)||used<S*.72)break;
  base=y+1;
 }
 if(base>=data.highest)base=Math.max(0,data.highest-1);
 let count=0;
 for(let k=0;k<S;k++){
  if(!heights[k])continue;
  if(heights[k]===base){
   groundVotes.set(top[k],1+(groundVotes.get(top[k])||0));
   continue;
  }
  if(heights[k]<=base)continue;
  const x=k%W,z=Math.floor(k/W);
  corners[0]=Math.min(corners[0],x);corners[1]=Math.min(corners[1],z);
  corners[2]=Math.max(corners[2],x);corners[3]=Math.max(corners[3],z);count++;
 }
 if(!count)corners.splice(0,4,0,0,W-1,D-1);
 const [x1,z1,x2,z2]=corners;
 const height=Math.max(base+1,data.highest);
 data.bounds={x1,z1,x2:x2+1,z2:z2+1,base,height};
 data.focus=[Math.floor((x1+x2+1)/2),Math.floor((z1+z2+1)/2)];
 // The optional plane is rendered only for cropped blueprint volumes. Never
 // insert generated blocks into the model or an Anvil world.
 const id=[...groundVotes].sort((a,b)=>b[1]-a[1])[0]?.[0]||v.ids.grass;
 v.plane={height:base,id};
}
function buildingView(data,point,style){
 const {x1,z1,x2,z2,base,height}=data.bounds;
 const angle=[-168,-145,165][style],elevation=[6,27,4][style];
 const side=style===2?193:0,f=style===1?885:940,shiftY=style===1?332:307;
 const focus=[(x1+x2)/2,(base+height)/2,(z1+z2)/2];
 const at=point.every((n,i)=>n===data.focus[i])?focus:[point[0]+.5,focus[1],point[1]+.5];
 const a=angle*Math.PI/180,b=elevation*Math.PI/180;
 const ca=Math.cos(a),sa=Math.sin(a),ct=Math.cos(b),st=Math.sin(b);
 let distance=5;
 // Solve for the minimum distance where all eight corners are in the safe
 // region. This accounts for the near face getting larger in perspective.
 for(const u of [x1,x2])for(const w of [z1,z2])for(const y of [base,height]){
  const dx=u-focus[0],dy=y-focus[1],dz=w-focus[2];
  const horizontal=dx*ca-dz*sa,forward=dx*sa+dz*ca;
  const depth=forward*ct-dy*st,up=dy*ct+forward*st;
  distance=Math.max(distance,Math.abs(horizontal)*f/(552-side)-depth,Math.abs(up)*f/(up>0?shiftY-48:630-shiftY)-depth);
 }
 distance=Math.ceil(distance*1.015);
 return {at,angle,elevation,distance,side,f,shiftY};
}
/* Pick a camera by sampling the real height map. Prefer a clear sight line through
   the central subject and fill the lower half with actual terrain on all three views. */
C.playerView=data=>{
 const p=data.place;
 if(p?.kind!=='player')return null;
 const [x,y,z]=data.origin;
 return {eye:true,at:[p.x-x,p.y+p.eye-y,p.z-z],angle:((-p.yaw%360)+540)%360-180,elevation:p.pitch,
  distance:0,side:0,shiftY:360,f:360/Math.tan(35*Math.PI/180)};
};
// A Nether roof is a ceiling, not usually a useful subject. Keep the full
// volume for flying and lighting, but use open spans for the map and automatic
// shots. Existing player views and reconnections remain authoritative.
C.netherInterior=data=>{
 if(data.place?.dim!=='minecraft:the_nether'||data.place.kind==='player'&&data.place.y>=127)return;
 const {world:v,origin:[,oy],heights}=data,{width:w,depth:d,height:h,cells}=v,N=w*d;
 const roof=127-oy;
 if(roof<4||roof>=h)return;
 let columns=0,covered=0;
 for(let i=0;i<N;i++)if(heights[i]){columns++;if(cells[roof*N+i])covered++}
 // Skyblock maps and open custom worlds can have builds at this altitude.
 if(!covered||covered<columns*.6)return;
 const level=new Uint16Array(N),ceiling=new Uint16Array(N),surface=new Uint16Array(N);
 const preferred=(data.place.y??59)-oy;
 let best=-Infinity,focus,count=0;
 for(let col=0;col<N;col++){
  if(!heights[col])continue;
  let span=-Infinity,top=-1;
  for(let y=roof;y>=0;y--){
   const material=cells[col+y*N];if(!material)continue;
   const gap=top-y-1;
   if(gap>=3){
    const score=Math.min(22,gap)*2-Math.abs(y+2-preferred)*.38;
    if(score>span){
     span=score;level[col]=y+1;ceiling[col]=top;surface[col]=material;
    }
   }
   top=y;
  }
  if(!level[col])continue;
  count++;
  const x=col%w,z=Math.floor(col/w),dist=Math.hypot(x-data.focus[0],z-data.focus[1]);
  const score=Math.min(12,ceiling[col]-level[col])*.45-dist-Math.max(0,5-(data.edge?.[col]??5));
  if(score>best){focus=[x,z];best=score}
 }
 if(count<4)return;
 data.interior={ceiling};data.heights=level;data.top=surface;data.focus=focus;
};
function interiorView(data,point,style){
 const {world:v,heights,interior:{ceiling}}=data,{width:w,depth:d,height:h,cells}=v;
 const [x,z]=point.map(Math.floor),i=x+w*z;
 if(!heights[i])return null;
 const room=ceiling[i]-heights[i],at=[x+.5,heights[i]+Math.min(room*.43,1.55),z+.5];
 let best=-Infinity,shot;
 const clear=(x,y,z)=>x>=0&&z>=0&&y>=0&&x<w&&z<d&&y<h&&!cells[Math.floor(x)+w*(Math.floor(z)+d*Math.floor(y))];
 const target=[15,22,12][style],incline=[8,36,3][style];
 // Follow the complete line of sight. An empty endpoint on the other
 // side of a pillar is not a usable camera position.
 for(let k=0;k<16;k++)for(const elevation of [incline,Math.min(4,incline),0]){
  const angle=k*22.5-180,a=angle*Math.PI/180,b=elevation*Math.PI/180;
  const sx=Math.sin(a)*Math.cos(b),sy=Math.sin(b),sz=Math.cos(a)*Math.cos(b);
  let distance=0;
  for(let t=.25;t<=target;t+=.25){
   const u=at[0]-sx*t,y=at[1]+sy*t,l=at[2]-sz*t;
   if(!clear(u,y,l)||!clear(u,y+.26,l)||!clear(u,y-.26,l))break;
   if(clear(u+.3,y,l)&&clear(u-.3,y,l)&&clear(u,y,l+.3)&&clear(u,y,l-.3))distance=t;
  }
  const score=distance*(elevation===incline?1.8:1)-Math.abs(incline-elevation)*.035;
  if(score>best){
   best=score;shot={at,angle,elevation,distance,side:style===2?150:0,f:style===1?865:920};
  }
 }
 return shot.distance>=1?shot:{...shot,distance:0,eye:true,shiftY:360};
}
C.frameWorld=(data,point=data.focus,style=0)=>{
 if(data.interior){const shot=interiorView(data,point,style);if(shot)return shot}
 if(data.bounds)return buildingView(data,point,style);
 const {world:v,heights,highest}=data;
 const [x,z]=point.map(Math.floor),W=v.width,D=v.depth;
 const surface=(u,w)=>u>=0&&u<W&&w>=0&&w<D?(data.canopy||heights)[Math.floor(u)+Math.floor(w)*W]:0;
 const peak=surface(x,z)||highest;
 const extent=Math.min(W,D);
 const available=data.edge?.[x+z*W]||24;
 const span=Math.max(7,Math.min(47,extent*.21,available*.88));
 let base=peak;
 const surrounding=[];
 for(let i=0;i<54;i++){
  const angle=i*.6981317,r=(1+(i%6))*span/7;
  const y=surface(x+Math.sin(angle)*r,z+Math.cos(angle)*r);
  if(y)surrounding.push(y);
 }
 if(surrounding.length)base=surrounding.sort((a,b)=>a-b)[Math.floor(surrounding.length*.22)];
 const size=Math.max(0,peak-base);
 const distance=C.clamp(Math.max(span*.78,size*1.6+6),6,67);
 const elevation=[14,46,8][style]||16;
 const opt={at:[x+.5,peak-size*.4+.6,z+.5],angle:0,elevation,distance,side:style===2?150:0,f:style===1?865:935};
 let best=-Infinity;
 for(let k=0;k<16;k++){
  const angle=(360*k/16+[-22.5,45,0][style]+540)%360-180;
  const a=angle*Math.PI/180,sn=Math.sin(a),cs=Math.cos(a);
  const range=distance*Math.cos(elevation*Math.PI/180);
  let score=0,raise=0;
  for(let step=1;step<=18;step++){
   const t=step/18;
   const under=surface(x-range*sn*t,z-range*cs*t);
   if(!under)score-=.55;
   else if(step>3)raise=Math.max(raise,(under+1.1-opt.at[1])/t);
  }
  const h=distance*Math.sin(elevation*Math.PI/180);
  score-=Math.max(0,raise-h)*1.9;
  for(let j=-5;j<=5;j++)for(let n=-3;n<10;n++){
   const d=distance*n/5,lateral=(distance+d)*.13*j;
   const y=surface(x+d*sn+lateral*cs,z+d*cs-lateral*sn);
   score+=y?(n<4?1:.48):n<2?-2:-.5;
   if(y&&n>=3)score+=C.clamp((y-base)*.034,-.4,.55);
  }
  if(score>best){
   best=score;
   opt.angle=angle;
   opt.elevation=C.clamp(Math.max(elevation,Math.atan2(raise,range)*180/Math.PI),-15,61);
  }
 }
 return opt;
};
C.worldMap=data=>{
 const {world:V,heights,top}=data,{width:w,depth:h,palette,tex=[]}=V;
 const av=palette.map(([r,g,b],i)=>{
  const u=tex[i]?.[1];if(!u)return [r,g,b];
  let count=0;r=g=b=0;for(let j=0;j<u.p.length;j+=4)if(u.p[j+3]>80){r+=u.p[j];g+=u.p[j+1];b+=u.p[j+2];count++}
  return [r/count,g/count,b/count];
 });
 const c=C.canvas(w,h),g=c.getContext('2d'),img=g.createImageData(w,h);
 for(let i=0;i<top.length;i++){
  if(!top[i])continue;
  const gain=1+C.clamp(heights[i]-(heights[i-w]||heights[i]),-1,1)*.25;
  for(let ch=0;ch<3;ch++)img.data[i*4+ch]=av[top[i]][ch]*gain;
  img.data[i*4+3]=255;
 }
 g.putImageData(img,0,0);return c;
};
})();
