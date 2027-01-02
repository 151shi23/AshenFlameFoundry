// Orthographic inventory camera. Work in block units, independent of the
// slot's screen size. The picker and exports both use four samples per GUI unit.
(()=>{
'use strict';
const C=window.CoverStudio,N=64;
const standard={rotation:[30,225,0],scale:[.625,.625,.625]};
function surface(gui=standard){
 const [ax,ay,az]=(gui.rotation||[0,0,0]).map(a=>a*Math.PI/180);
 const [sx,sy,sz]=gui.scale||[1,1,1],[tx,ty,tz]=gui.translation||[0,0,0];
 const cx=Math.cos(ax),cy=Math.cos(ay),cz=Math.cos(az),rx=Math.sin(ax),ry=Math.sin(ay),rz=Math.sin(az);
 const rotate=([x,y,z])=>{
  const a=x*cz-y*rz,b=x*rz+y*cz,d=z*cy-a*ry;
  return [a*cy+z*ry,b*cx-d*rx,b*rx+d*cx];
 };
 const project=([x,y,z])=>{
  const [u,v,w]=rotate([x*sx,y*sy,z*sz]);
  return [(u+.5+tx/16)*N,(.5-v-ty/16)*N,w+tz/16];
 };
 const canvas=C.canvas(N),g=canvas.getContext('2d'),img=g.createImageData(N,N),dst=img.data;
 const depth=new Float32Array(N*N).fill(-Infinity);
 let hits=0;
 // A projected quad is affine. Test pixel centers against the same basis
 // for every face, including the one-pixel edges of extruded sprites.
 function face(A,B,D,tex,uv,normal,tint,side=false){
  const [nx,ny,nz]=rotate(normal);
  if(nz<1e-6)return;
  const [x,y,z]=project(A),p=project(B),q=project(D);
  const ux=p[0]-x,uy=p[1]-y,uz=p[2]-z,vx=q[0]-x,vy=q[1]-y,vz=q[2]-z;
  const det=ux*vy-uy*vx;if(Math.abs(det)<1e-7)return;
  const l=Math.max(0,Math.floor(x+Math.min(ux,0)+Math.min(vx,0)));
  const r=Math.min(N,Math.ceil(x+Math.max(ux,0)+Math.max(vx,0)));
  const t=Math.max(0,Math.floor(y+Math.min(uy,0)+Math.min(vy,0)));
  const b=Math.min(N,Math.ceil(y+Math.max(uy,0)+Math.max(vy,0)));
  const [u0,v0,du,dv]=uv,{width:w,height:h,p:data}=tex;
  const light=side ? .57 : C.clamp(.84+ny*.29-nx*.16,.55,1);
  const [red,green,blue]=tint?C.rgb(tint).map(n=>light*n/255):[light,light,light];
  for(let j=t;j<b;j++)for(let i=l;i<r;i++){
   const dx=i+.5-x,dy=j+.5-y;
   const u=(dx*vy-dy*vx)/det,v=(dy*ux-dx*uy)/det;
   if(u< -1e-7||v< -1e-7||u>1.0000001||v>1.0000001)continue;
   const at=j*N+i,d=z+uz*u+vz*v;if(d+1e-6<depth[at])continue;
   const col=C.clamp(Math.floor(u0+u*du),0,w-1);
   const row=C.clamp(Math.floor(v0+(side?u:v)*dv),0,h-1);
   const k=(col+row*w)*4;if(!data[k+3])continue;
   depth[at]=d;hits++;
   const a=at*4;
   dst[a]=data[k]*red;dst[a+1]=data[k+1]*green;dst[a+2]=data[k+2]*blue;dst[a+3]=data[k+3];
  }
 }
 return {face,finish(){if(!hits)return null;g.putImageData(img,0,0);return canvas}};
}
function sprite(key){
 const tex=key==='item/shield'?C.resourceIcon(key):null;
 const src=tex?C.readPixels(tex):C.tex(key);if(!src)return null;
 const view=surface({rotation:[14,-28,0],scale:[.93,.93,.93]});
 C.extrudeSprite(p=>p,src,(_,a,b,d,t,uv,n,opt)=>view.face(a,b,d,t,uv,n,null,opt.side),{},1,.5,.5,.14);
 return view.finish();
}
// A pack can be usable before optional model ranges arrive, or offline.
// Keep the same camera for the known full blocks already decoded for hands.
function cube(tiles){
 const view=surface(),x=.5;
 const draw=(a,b,d,n,tex)=>view.face(a,b,d,tex,[0,0,tex.width,tex.height],n);
 draw([x,x,x],[x,x,-x],[x,-x,x],[1,0,0],tiles[0]);
 draw([x,x,-x],[-x,x,-x],[x,-x,-x],[0,0,-1],tiles[0]);
 draw([-x,x,-x],[x,x,-x],[-x,x,x],[0,1,0],tiles[1]);
 return view.finish();
}
const definitions=new WeakMap();
function definition(key){
 const rules=C.vanilla.models(C.pack.version);
 if(!rules||!key.startsWith('block/'))return null;
 if(!definitions.has(rules))definitions.set(rules,new Map());
 const table=definitions.get(rules);
 if(!table.has(key))table.set(key,C.inventoryModel(rules,key.slice(6)));
 return table.get(key);
}
function modelIcon(key,model,tiles){
 const view=surface(model.gui),names=tiles?C.blockFaces('mc:'+key.slice(6)):[];
 for(const {box,sides,turn,offset} of model.parts)for(const [idx,f] of sides.entries()){
  if(!f)continue;
  // The preloaded grass side already contains the tinted overlay.
  if(tiles&&f.name==='grass_block_side_overlay')continue;
  const tile=tiles?.[names.indexOf(f.name)],tex=tile||C.tex(C.blockTileKey(f.name));
  if(!tex)return null;
  const axis=idx>>1,positive=idx&1,normal=[0,0,0];
  normal[axis]=positive?1:-1;
  const a=box.slice(0,3).map(n=>n-.5);if(positive)a[axis]=box[axis+3]-.5;
  const b=a.slice(),d=a.slice();
  b[f.ui]=box[f.ui+3]-.5;d[f.vi]=box[f.vi+3]-.5;
  const u=(f.uo+box[f.ui]*f.us)*tex.width,v=(f.vo+box[f.vi]*f.vs)*tex.height;
  if(turn){turn(a);turn(b);turn(d);turn(normal,true)}
  if(offset)for(let j=0;j<3;j++){a[j]+=offset[j];b[j]+=offset[j];d[j]+=offset[j]}
  view.face(a,b,d,tex,[u,v,(b[f.ui]-a[f.ui])*f.us*tex.width,(d[f.vi]-a[f.vi])*f.vs*tex.height],normal,tile?null:C.blockTint(f.name));
 }
 return view.finish();
}
// Vanilla inventory sprites whose filenames differ from the item ID.
// Keep the logical ID for recipe matching. Sharing a texture is not the
// same as being interchangeable ingredients (glass and panes, for example).
function alternate(key){
 const name=key.slice(key.indexOf('/')+1),base=name.replace(/^waxed_/,'');
 if(base.endsWith('glass_pane'))return 'block/'+base.slice(0,-5);
 if(['lilac','peony','tall_grass','rose_bush','large_fern'].includes(base))return 'block/'+base+'_top';
 if(base==='sunflower')return 'block/sunflower_front';
 if(name!==base){
  if(C.texSrc('item/'+base))return 'item/'+base;
  if(C.texSrc('block/'+base))return 'block/'+base;
 }
}
let active,cache=new Map();
function icon(key,solid=false){
 const block=key.startsWith('block/');
 if(!block&&!solid)return C.resourceIcon(key);
 if(active!==C.pack){active=C.pack;cache.clear()}
 const model=block&&definition(key);
 const cached=cache.get(key);
 if(cached&&cached.model===model)return cached.image;
 const tiles=C.handBlock(key);
 const image=block?(model&&modelIcon(key,model,tiles))||(!model&&tiles&&cube(tiles)):sprite(key);
 if(!image){
  const spriteKey=block&&alternate(key);
  return tiles?cube(tiles):(spriteKey&&C.tex(spriteKey)?.image)||C.resourceIcon(key);
 }
 if(cache.size>=320)cache.delete(cache.keys().next().value);
 cache.set(key,{model,image});return image;
}
async function prepare(keys){
 if(!keys.length)return;
 const pack=C.pack;
 // Loading a saved inventory can race the optional block model download.
 // Never delay ordinary items or the editor's startup on a network request.
 if(!C.vanilla.models(pack.version)&&keys.some(k=>k.startsWith('block/')&&!C.handBlock(k))){
  await C.vanilla.readyModels(pack.version);
  if(C.pack!==pack)return;
 }
 const resources=new Set(keys);
 for(const key of keys){
  const model=definition(key);
  if(!model){
   const spriteKey=key.startsWith('block/')&&alternate(key);
   if(spriteKey)resources.add(spriteKey);
   continue;
  }
  for(const part of model.parts)for(const f of part.sides)if(f)resources.add(C.blockTileKey(f.name));
 }
 await C.prepareItems([...resources]);
}
function blocks(){
 const rules=C.vanilla.models(C.pack.version);if(!rules)return [];
 const keys=[];
 for(const name of rules.states.keys()){
  const key='block/'+name;
  if(name.endsWith('_wall_sign')||C.texSrc(key)||C.texSrc('item/'+name))continue;
  const spriteKey=alternate(key);
  if(C.handBlock(key)||(spriteKey&&C.texSrc(spriteKey))||definition(key))keys.push(key);
 }
 return keys;
}
// A slow optional model range must not leave an open picker or project
// permanently showing a flat fallback. Never start another download here.
async function onModelsReady(fn){
 const pack=C.pack;
 if(C.vanilla.models(pack.version))return;
 const rules=await C.vanilla.pendingModels(pack.version);
 if(rules&&C.pack===pack)await fn();
}
C.inventoryIcons={icon,prepare,blocks,onModelsReady};
})();
