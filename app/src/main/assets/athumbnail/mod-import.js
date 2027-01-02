/* Read assets from a user-selected JAR without executing any mod code.
   Flatten only the selected static model to the editor's editable atlas
   format. Keep the rest of the archive out of storage and project files. */
(()=>{
'use strict';
const C=window.CoverStudio,MB=1024*1024,decoder=new TextDecoder();
const sides=['north','south','east','west','up','down'];
const check=(ok,msg='不支持这个模型的几何数据')=>{if(!ok)throw Error(msg)};
const safe=s=>typeof s==='string'&&s.length<=240&&/^[a-z0-9_.-]+(?:\/[a-z0-9_.-]+)*$/.test(s)&&!s.split('/').some(k=>k==='.'||k==='..');
const read=async e=>{
 check(e&&e.size>0&&e.size<=MB,'模型数据缺失或超过 1 MB');
 try{return JSON.parse(decoder.decode(await e.read()))}catch{throw Error('模型 JSON 不完整，请试试其他条目。')}
};
const clean=s=>typeof s==='string'?s.replace(/[<>\0-\x1f\u202a-\u202e\u2066-\u2069]/g,'').trim().slice(0,76):'';
const leaf=k=>k.split('/').pop().replace(/\.geo$/,'');
const accepted=/^assets\/[a-z0-9_.-]+\/(?:(?:models|geo|geckolib\/models)\/.+\.json|textures\/.+\.png(?:\.mcmeta)?|lang\/(?:zh_cn|en_us)\.json)$/;
C.scanMod=async(file,signal,progress=()=>{})=>{
 check(file instanceof Blob&&file.size>0&&file.size<=512*MB&&/\.jar$/i.test(file.name),'请选择 512 MB 以内的模组 JAR 文件。');
 const entries=await C.zipEntries(file,n=>n.length<300&&accepted.test(n),signal,progress);
 const rows=[],index=new Map(),tex=[],translations=[];
 const pack={index,rows,tex,parents:new Map(),textures:new Map(),evict:true,pixels:0,title:clean(file.name)};
 for(const e of entries){
  const name=e.name.slice(7);if(!safe(name))continue;
  const [,ns,dir,path]=/^([^/]+)\/(models|geo|geckolib\/models|textures|lang)\/(.+)$/.exec(name)||[];
  if(!path)continue;
  if(dir==='lang'){if(translations.length<16&&e.size<=MB)translations.push(e);continue}
  if(dir==='textures'){
   const meta=path.endsWith('.mcmeta'),key=ns+'/'+path.replace(/\.png(?:\.mcmeta)?$/,'');
   if(!safe(key)||index.has((meta?'anim/':'tex/')+key))continue;
   index.set((meta?'anim/':'tex/')+key,e);if(!meta)tex.push(key);
   continue;
  }
  if(e.size>MB||!e.size)continue;
  const geo=dir!=='models'||path.endsWith('.geo.json');
  const resource=path.slice(0,-5),id=(geo?'geo/':'model/')+ns+'/'+resource;
  if(index.has(id))continue;
  index.set(id,e);
  const type=geo?'geo':/^items?\//.test(resource)?'item':/^block[s]?\//.test(resource)?'block':'other';
  if(rows.length<8192)rows.push({id,type,ns,resource,name:leaf(resource).replaceAll('_',' ')});
 }
 check(rows.length,'没有找到可读取的模型。纯代码模组、渲染插件和仅提供 API 的模组可能不含模型文件。');
 const names=new Map();
 for(const e of translations.sort((a,b)=>Number(a.name.endsWith('zh_cn.json'))-Number(b.name.endsWith('zh_cn.json')))){
  signal?.throwIfAborted();
  const data=await read(e).catch(()=>null);
  if(data)for(const [k,v] of Object.entries(data))if(/^(item|entity|block)\./.test(k)&&clean(v))names.set(k,clean(v));
 }
 for(const r of rows){
  const key=r.ns+'.'+leaf(r.resource);
  r.name=names.get((r.type==='geo'?'entity':r.type)+'.'+key)||names.get('block.'+key)||r.name;
 }
 const pos={geo:0,block:1,item:2,other:3};
 rows.sort((a,b)=>pos[a.type]-pos[b.type]||a.name.localeCompare(b.name));
 return pack;
};
const array=(v,n=3,max=2048)=>Array.isArray(v)&&v.length===n&&v.every(x=>Number.isFinite(x)&&Math.abs(x)<=max);
const add=(a,b)=>a.map((x,i)=>x+b[i]),sub=(a,b)=>a.map((x,i)=>x-b[i]),round=n=>Math.round(n*1e5)/1e5;
const zero=[0,0,0],identity=v=>v;
function rotation(p,rot=zero){
 check(array(p)&&array(rot,3,360));
 // Convert the model's north-facing reference pose into the editor's +Z.
 const [x,y,z]=rot.map((v,i)=>v*Math.PI/180*(i===2?1:-1));
 const a=Math.cos(x),b=Math.sin(x),c=Math.cos(y),d=Math.sin(y),e=Math.cos(z),f=Math.sin(z);
 return q=>{
  const [u,v,w]=sub(q,p),Y=a*v-b*w,Z=b*v+a*w,X=c*u+d*Z;
  return add(p,[e*X-f*Y,f*X+e*Y,c*Z-d*u]);
 };
}
function angles(transform){
 const o=transform(zero),[x,y,z]=[[1,0,0],[0,1,0],[0,0,1]].map(p=>sub(transform(p),o));
 const side=Math.asin(C.clamp(-x[2],-1,1)),stable=Math.abs(x[2])<.999999;
 return [stable?Math.atan2(y[2],z[2]):Math.atan2(-z[1],y[1]),side,stable?Math.atan2(x[1],x[0]):0].map(x=>round(x*180/Math.PI));
}
function textureMatch(pack,row){
 const name=leaf(row.resource),part=row.resource.split('/')[0],key=row.ns+'/'+row.resource.replace(/\.geo$/,'');
 let top=null,score=-1;
 for(const k of pack.tex){
  if(!k.startsWith(row.ns+'/'))continue;
  const id=leaf(k),s=k===key?150:id===name?100:id.startsWith(name+'_')||name.startsWith(id+'_')?70:
    id.includes(name)||name.includes(id)?54:0;
  if(!s)continue;
  const n=s+(k.split('/')[1]===part?15:0)-k.length*.012;
  if(n>score){score=n;top=k}
 }
 return top;
}
const flip=([x,y,z])=>[x,y,-z];
function geoParts(json,tex){
 const data=json?.['minecraft:geometry']?.[0],bones=data?.bones;
 check(Array.isArray(bones)&&bones.length>0&&bones.length<=512,'需要 GeckoLib 方块骨骼模型，不支持自定义网格着色器。');
 const W=data.description?.texture_width||64,H=data.description?.texture_height||64;
 check([W,H].every(v=>Number.isFinite(v)&&v>0&&v<=4096));
 const lookup=new Map(),cache=new Map(),list=[];
 for(const bone of bones){
  check(typeof bone?.name==='string'&&!lookup.has(bone.name));lookup.set(bone.name,bone);
 }
 function pose(b,depth=0){
  if(cache.has(b))return cache.get(b);
  check(b&&depth<48,'骨骼父级缺失或循环');
  const parent=b.parent?pose(lookup.get(b.parent),depth+1):identity;
  check(array(b.pivot||zero));
  const rot=rotation(flip(b.pivot||zero),b.rotation);
  const result=p=>parent(rot(p));cache.set(b,result);return result;
 }
 for(const b of bones){
  const parent=pose(b);
  for(const q of b.cubes||[]){
   check(array(q.origin)&&array(q.size)&&q.size.every(n=>n>=0)&&array(q.pivot||zero));
   const [w,h,d]=q.size,infl=q.inflate??b.inflate??0;
   check(Number.isFinite(infl)&&Math.abs(infl)<64);
   const local=rotation(flip(q.pivot||b.pivot||zero),q.rotation),move=p=>parent(local(p));
   const half=q.size.map(n=>Math.max(.005,n*.5+infl)),center=move(flip(add(q.origin,q.size.map(n=>n*.5))));
   const uv=q.uv,mirror=q.mirror??b.mirror;
   const mat={};
   const map=(name,u,v,du,dv)=>{
    check(array([u,v,du,dv],4,8192));
    // Locator faces are sometimes mapped outside the atlas. Keep the
    // remaining visible geometry, never wrap into an adjacent atlas tile.
    if(Math.min(u,u+du)>=W||Math.max(u,u+du)<=0||Math.min(v,v+dv)>=H||Math.max(v,v+dv)<=0)return;
    if(mirror){u+=du;du*=-1;if(name==='west')name='east';else if(name==='east')name='west'}
    mat[name]={source:tex,uv:[16*u/W,16*v/H,16*(u+du)/W,16*(v+dv)/H]};
   };
   if(array(uv,2,4096)){
    const [u,v]=uv;
    map('south',u+d,v+d,w,h);map('north',u+2*d+w,v+d,w,h);
    map('east',u+d+w,v+d,d,h);map('west',u,v+d,d,h);
    map('up',u+d,v,w,d);map('down',u+d+w,v+d,w,-d);
   }else for(const side of sides){
    const face=uv?.[side];if(!face)continue;
    const name=side==='south'?'north':side==='north'?'south':side;
    const wh=face.uv_size||(['up','down'].includes(side)?[w,d]:['north','south'].includes(side)?[w,h]:[d,h]);
    check(array(face.uv,2,4096)&&array(wh,2,4096));
    map(name,...face.uv,...wh);
   }
   if(Object.keys(mat).length)list.push({from:sub(center,half),to:add(center,half),rot:angles(move),pivot:center,mat});
   check(list.length<=192,'此骨骼网格超过 192 个方块，试试较简单的模型。');
  }
 }
 return list;
}
const cube=(materials,from=[0,0,0],to=[16,16,16])=>({from,to,faces:Object.fromEntries(sides.map((k,i)=>[k,{texture:'#'+materials[i]}]))});
function fallback(m){
 const t=m.textures||{},kind=(m.base||'').split('/').at(-1);
 if(['cube_all','cube_all_inner_faces','leaves'].includes(kind)||t.all)return [cube(Array(6).fill('all'))];
 if(kind.startsWith('cube_column'))return [cube(['side','side','side','side','end','end'])];
 if(kind==='cube'||kind==='cube_directional')return [cube(sides)];
 if(['cube_bottom_top','slab','slab_top'].includes(kind))return [cube(['side','side','side','side','top','bottom'],[0,kind==='slab_top'?8:0,0],[16,kind==='slab'?8:16,16])];
 if(kind==='orientable'||kind==='orientable_with_bottom')return [cube(['front','side','side','side','top',t.bottom?'bottom':'top'])];
 if(kind==='cube_top')return [cube(['side','side','side','side','top','side'])];
 return [];
}
const defaults=([x,y,z],[X,Y,Z])=>[[16-X,16-Y,16-x,16-y],[x,16-Y,X,16-y],[16-Z,16-Y,16-z,16-y],[z,16-Y,Z,16-y],[x,z,X,Z],[x,16-Z,X,16-z]];
function withParent(m){
 const models=C.vanilla.models(C.pack.version)?.models;
 if(!models||m.elements?.length)return m;
 let id=m.base,display=m.display,textures=m.textures;
 for(let depth=0;id&&depth<12;depth++){
  const match=/^(?:minecraft:)?block\/([a-z0-9_]+)$/.exec(id);
  if(!match)break;
  const raw=models.get(match[1]);if(!raw)break;
  const parent=typeof raw==='string'?JSON.parse(raw):raw;
  textures={...parent.textures,...textures};display={...parent.display,...display};
  if(parent.elements?.length)return {...m,textures,display,elements:parent.elements};
  id=parent.parent;
 }
 return m;
}
async function javaParts(pack,row,forced){
 const m=withParent(await C.modelIO.resolveModel(pack,row.id)),parts=m.elements?.length?m.elements:fallback(m);
 const source=value=>{
  if(forced)return forced;
  if(typeof value==='string'&&Object.hasOwn(m.textures,value))value=m.textures[value];
  for(let i=0;i<16;i++){
   if(value&&typeof value==='object')value=value.sprite;
   if(typeof value!=='string'||!value.startsWith('#'))break;
   const id=value.slice(1);value=Object.hasOwn(m.textures,id)?m.textures[id]:null;
  }
  check(typeof value==='string'&&!value.startsWith('#'),'找不到贴图引用，试试手动选一张 PNG。');
  const key=value.includes(':')?value.replace(':','/'):'minecraft/'+value;
  check(safe(key),'不支持这条贴图引用');return key;
 };
 if(!parts.length){
  check(m.textures.layer0||forced,'这个条目由模组代码绘制，试试同名的骨骼模型。');
  return {sprite:source('#layer0'),head:C.modelIO.headDisplay(m.display?.head)};
 }
 check(Array.isArray(parts)&&parts.length<=192,'模型超过 192 个方块，试试其他条目。');
 const shapes=parts.map(b=>{
  check(array(b.from)&&array(b.to));
  const r=b.rotation||{},pivot=r.origin||[8,8,8],rot=[r.x||0,r.y||0,r.z||0];
  if(r.angle!=null){const i=['x','y','z'].indexOf(r.axis);check(i>=0);rot[i]=r.angle}
  check(array(rot,3,360)&&array(pivot));
  const mat={},uv=defaults(b.from,b.to);
  for(const [i,name] of sides.entries()){
   const side=b.faces?.[name];if(!side?.texture)continue;
   // Blockbench emits #missing for the zero-area edges of a plane.
   // Skip only the degenerate edges. Real faces still need a texture.
   const axis=i<2?2:i<4?0:1;
   if(b.from.some((n,k)=>k!==axis&&n===b.to[k]))continue;
   check(array(side.uv??uv[i],4,64));mat[name]={source:source(side.texture),uv:side.uv??uv[i],turn:side.rotation||0};
  }
  return {from:b.from,to:b.to,pivot,rot,rescale:!!r.rescale,mat};
 });
 return {shapes,display:m.display};
}
function normalise(shapes,geo){
 check(shapes?.length,'模型里找不到可见的方块。');
 const all=shapes.flatMap(b=>[b.from,b.to,b.pivot]),dims=[0,1,2].map(i=>all.map(p=>p[i]));
 const min=dims.map(d=>Math.min(...d)),max=dims.map(d=>Math.max(...d));
 if(!geo&&min.every(n=>n>=-16)&&max.every(n=>n<=32))return p=>p;
 const scale=16/Math.max(1,...sub(max,min));
 return p=>p.map((n,i)=>round((n-(min[i]+max[i])*.5)*scale+8));
}
async function resolveTex(pack,key){
 if(key.startsWith('minecraft/')&&!pack.index.has('tex/'+key)){
  const path=key.slice(10),img=C.tex(path)||await C.loadTexture(path);
  if(img?.image)return img.image;
 }
 check(pack.index.has('tex/'+key),'没有找到「'+key+'」。可在右侧指定贴图。');
 return (await C.modelIO.readTexture(pack,key)).image;
}
C.modAsset=async(pack,row,texture='')=>{
 check(!texture||safe(texture)&&pack.index.has('tex/'+texture));
 const geo=row.type==='geo';
 let shapes,display={},matched=texture;
 if(geo){
  matched||=textureMatch(pack,row);check(matched,'没有找到同名贴图，请从右侧选择。');
  shapes=geoParts(await read(pack.index.get(row.id)),matched);
 }else{
  const model=await javaParts(pack,row,texture);
  if(model.sprite)return {image:await resolveTex(pack,model.sprite),matched:model.sprite,head:model.head};
  shapes=model.shapes;display=model.display||{};
 }
 const fit=normalise(shapes,geo),names=[...new Set(shapes.flatMap(b=>Object.values(b.mat).map(f=>f.source)))];
 check(names.length&&names.length<=16,'每个模型最多使用 16 张贴图。');
 const n=names.length<=1?1:names.length<=4?2:4;
 const pics=[];for(const key of names)pics.push(await resolveTex(pack,key));
 const tile=Math.min(512/n,Math.max(...pics.flatMap(p=>[p.width,p.height])));
 const single=n===1&&pics[0].width<=512&&pics[0].height<=512;
 const image=single?pics[0]:C.canvas(n*tile);
 if(!single){
  const g=image.getContext('2d');
  g.imageSmoothingEnabled=false;
  pics.forEach((p,i)=>g.drawImage(p,i%n*tile,Math.floor(i/n)*tile,tile,tile));
 }
 const blocks=shapes.map(b=>[fit(b.from),fit(b.to),b.rot,fit(b.pivot),!!b.rescale,...sides.map(name=>{
  const f=b.mat[name];if(!f)return null;
  const i=names.indexOf(f.source),x=i%n,y=Math.floor(i/n);
  return [...f.uv.map((v,j)=>round((v+(j%2?y:x)*16)/n)),f.turn||0];
 })]);
 const hand=d=>[d?.rotation||zero,d?.translation||zero,d?.scale||[1,1,1]];
 const right=hand(display.thirdperson_righthand),left=display.thirdperson_lefthand?hand(display.thirdperson_lefthand):right;
 const head=C.modelIO.headDisplay(display.head);
 return {image,cuboids:C.checkGeometry({blocks,right,left,...(head?{head:hand(head)}:{})}),matched:matched||names.join('、')};
};
})();
