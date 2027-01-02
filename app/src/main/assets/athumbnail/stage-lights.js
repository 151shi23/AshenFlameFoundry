/* Local light in block space. Cache the world once; camera motion only
   transforms the handful of relevant lights into eye space. Coalesce
   connected patches so a lava lake does not allocate a light per voxel. */
(()=>{
'use strict';
const C=window.CoverStudio;
const buckets=new WeakMap();
const strength=key=>{
 if(key.includes('lit=false'))return 0;
 const k=key.replace(/^(?:(?:minecraft|mc):)?(?:block\/)?/,'').split(/[@#~\[]/)[0];
 if(/^(?:lava|lava_still|lava_flow|fire|campfire|magma|magma_block|light|lamp)$/.test(k))return 1;
 if(/^(?:torch|wall_torch|glowstone|jack_o_lantern|lantern|shroomlight|ochre_froglight|redstone_torch)$/.test(k))return .68;
 return 0;
};
function collect(world){
 if(buckets.has(world))return buckets.get(world);
 const {width:w,height:h,depth:d,cells,ids}=world;
 const emit=new Map(Object.entries(ids||{}).map(([name,i])=>[i,strength(name)]).filter(a=>a[1]));
 const bins=new Map();
 if(emit.size&&cells){
  const power=new Float32Array(Math.max(...emit.keys())+1);
  for(const [i,amount] of emit)power[i]=amount;
  const stride=w*d;
  for(let i=0;i<cells.length;i++){
   const value=power[cells[i]];if(!value)continue;
   // A cell surrounded by the same material cannot directly illuminate
   // an exterior surface. Keep the top and all exposed sides.
   const x=i%w,z=(i%stride-x)/w,y=Math.floor(i/stride);
   if(x&&z&&y&&x<w-1&&z<d-1&&y<h-1&&power[cells[i-1]]&&power[cells[i+1]]&&power[cells[i+w]]&&
      power[cells[i-w]]&&power[cells[i+stride]]&&power[cells[i-stride]])continue;
   const bin=(x>>4)+256*(z>>4)+65536*(y>>4);
   let block=bins.get(bin);if(!block){block=new Map();bins.set(bin,block)}
   const key=(x>>2)+1024*(z>>2)+1048576*(y>>2);
   let q=block.get(key);if(!q){q=[0,0,0,0,0];block.set(key,q)}
   q[0]+=x+.5;q[1]+=y+.6;q[2]+=z+.5;q[3]+=value;q[4]++;
  }
 }
 for(const [bin,points] of bins){
  bins.set(bin,[...points.values()].map(([x,y,z,t,n])=>[x/n,y/n,z/n,t/n*Math.min(1.7,1+Math.log(n)*.18)]));
 }
 buckets.set(world,bins);return bins;
}
// Cache nearby candidates on a stand. Do not rescan the world when the
// editor eye, output camera or an object's pose changes.
const choices=new WeakMap();
function nearby(p,bins,origin,radius){
 if(!bins.size)return [];
 const x=p.at[0]-origin[0],y=p.at[1]+(p.raise||0)+p.height*.65-origin[1],z=p.at[2]-origin[2];
 const prior=choices.get(p);
 if(prior&&prior.bins===bins&&prior.x===x&&prior.y===y&&prior.z===z&&prior.radius===radius)return prior.list;
 const list=[];
 for(let j=Math.max(0,(y-radius)>>4);j<=((y+radius)>>4);j++)
 for(let k=Math.max(0,(z-radius)>>4);k<=((z+radius)>>4);k++)
 for(let i=Math.max(0,(x-radius)>>4);i<=((x+radius)>>4);i++){
  const block=bins.get(i+256*k+65536*j);if(!block)continue;
  for(const q of block){
   const dist=(q[0]-x)**2+(q[1]-y)**2+(q[2]-z)**2;
   if(dist<=radius*radius)list.push([dist/q[3],q]);
  }
 }
 list.sort((a,b)=>a[0]-b[0]);if(list.length>8)list.length=8;
 choices.set(p,{bins,x,y,z,radius,list});return list;
}
C.localEmitters=(d,save)=>{
 const {world,origin}=d.data;
 if(!world||!d.stands?.length||C.renderPrefs(d,save)?.environment===false)return;
 const bins=collect(world),labels=d.draft?.labels||[];
 const sources=new Map(),flags=C.sceneFlags(d,save);
 // A captured frame uses the shot's exclusions even if the editor sees
 // the prop. sceneFlags omits transient fields from the persisted view.
 if(save)flags.outputID=d.outputID??d.cameras?.active()??'';
 for(const p of d.stands){
  if(p.dim!==C.sceneDimension(d.data)||!C.sceneVisible(flags,p.id))continue;
  const a=labels.find(a=>a.uid===p.id);
  const intensity=a&&a.visible&&a.resource&&strength(a.resource);
  if(intensity){
   const q=p.at.map((v,i)=>v-origin[i]);q[1]+=(p.raise||0)+p.height*.25;
   sources.set(q,-intensity);q.push(intensity);continue;
  }
  if(a&&!Object.hasOwn(C.mobs,a.id)||!bins.size)continue;
  const large=a?.id==='mob-ender-dragon',radius=Math.min(52,large?9+5*p.height:8+p.height*1.2);
  for(const [score,q] of nearby(p,bins,origin,radius))sources.set(q,Math.min(score,sources.get(q)??Infinity));
 }
 if(!sources.size)return;
 return [...sources].sort((a,b)=>a[1]-b[1]).slice(0,8).map(([q])=>q.map(v=>+v.toFixed(4)));
};
// A screen tile can represent many guards. Keep spatial lighting outside
// the tile cache, and sample it once when a formation or its support changes.
// Two 6-bit values per member survive a 2D round trip without the ZIP.
const codes='0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ-_';
const samples=new WeakMap(),materials=new WeakMap();
function teamProbes(v){
 let sampler=materials.get(v);if(sampler&&sampler.models===v.models)return sampler;
 const {width:w,depth:d,height:h,cells,models,decals}=v,N=w*d;
 const fire=[],solid=[];
 let hasFire=false;
 for(const [name,id] of Object.entries(v.ids||{})){
  fire[id]=strength(name);
  if(fire[id])hasFire=true;
  solid[id]=id&&models?.[id]!==1&&models?.[id]!==2&&!decals?.[id]&&!/water|lava|leaves|glass|torch|lantern|grass_tuft/.test(name);
 }
 function block(x,y,z){
  const i=Math.floor(x),j=Math.floor(y),k=Math.floor(z);
  return i>=0&&j>=0&&k>=0&&i<w&&j<h&&k<d?cells[i+k*w+j*N]:0;
 }
 function open(x,y,z,u,v,t){
  // Exclude the emitting voxel itself. A nearby pool under a full floor
  // shouldn't light the next storey.
  const dx=u-x,dy=v-y,dz=t-z,n=Math.ceil(2*Math.max(Math.abs(dx),Math.abs(dy),Math.abs(dz)));
  for(let i=1;i<n;i++){
   const f=i/n;
   if(Math.max(Math.abs(dx),Math.abs(dy),Math.abs(dz))*(1-f)<.5)break;
   const a=x+dx*f,b=y+dy*f,c=z+dz*f;
   if(Math.floor(a)===Math.floor(u)&&Math.floor(b)===Math.floor(v)&&Math.floor(c)===Math.floor(t))break;
   if(solid[block(a,b,c)])return false;
  }
  return true;
 }
 sampler=(p,origin,height,props)=>{
  const x=p[0]-origin[0],y=p[1]-origin[1]+height*.29,z=p[2]-origin[2];
  let light=0,shade=0;
  if(!height&&solid[block(x,y,z)])shade=.17;
  // Local sky visibility near a wall, in a recess or under an overhang.
  for(let i=-1;i<=1;i++)for(let k=-1;k<=1;k++){
   if(i||k){
    const wt=i&&k ? .53 : 1;
    if(solid[block(x+i,y+.09,z+k)])shade+=wt*.054;
    if(height&&solid[block(x+i,y+height*.53,z+k)])shade+=wt*.037;
   }
   if(solid[block(x+i,y+(height?height*.83+.35:1),z+k)])shade+=height?.024:.017;
  }
  function add(u,v,t,power,prop=false){
   const r=(u-x)**2+(v-y)**2+(t-z)**2;
   if(r>=16||!open(x,y,z,u,v,t))return;
   light+=power*(1-r/16)**2/(1+.84*r)*(prop?1.25:1);
  }
  if(hasFire)for(let j=Math.max(0,Math.floor(y-4));j<=Math.min(h-1,y+4);j++)
   for(let k=Math.max(0,Math.floor(z-4));k<=Math.min(d-1,z+4);k++)
    for(let i=Math.max(0,Math.floor(x-4));i<=Math.min(w-1,x+4);i++){
     const weight=fire[cells[i+j*N+k*w]];
     if(weight)add(i+.5,j+.5,k+.5,weight);
    }
  for(const q of props)add(q[0],q[1],q[2],q[3],true);
  // The save's diffuse light reaches beyond the short direct-light rays.
  // Read it at the sampled point, not at the creature's centre. A large
  // wing can be over lava while its opposite wing is still in shade.
  let indirect=0;
  if(hasFire&&v.blockLight&&x>=0&&x<w&&y>=0&&y<h&&z>=0&&z<d){
   const level=v.blockLight[Math.floor(x)+Math.floor(z)*w+Math.floor(y)*N]||0;
   indirect=.92*(level/15)**2;
  }
  const heat=Math.round(63*Math.max(indirect,1-Math.exp(-.96*light)));
  return codes[Math.round(63*Math.min(.48,shade))]+codes[heat];
 };
 sampler.models=models;materials.set(v,sampler);return sampler;
}
C.teamIrradiance=(d,save)=>{
 const {origin,world}=d.data,dim=C.sceneDimension(d.data);
 if(!d.teams?.length||!world?.cells||C.renderPrefs(d,save)?.environment===false)return;
 const sample=teamProbes(world),props=lightingProps(d,save);
 const key=origin.join(',')+'|'+JSON.stringify(props),out=Object.create(null);
 let active=false;
 for(const t of d.teams){
  if(t.dim!==dim||!t.points.length)continue;
  let cached=samples.get(t.points);
  if(!cached||cached.key!==key||cached.sample!==sample||cached.height!==t.height||cached.count!==t.points.length){
   const row=t.points.map(p=>sample(p,origin,t.height,props)).join('');
   cached={sample,key,height:t.height,count:t.points.length,row:/[^0]/.test(row)?row:''};
   samples.set(t.points,cached);
  }
  if(cached.row){out[t.id]=cached.row;active=true}
 }
 return active?out:undefined;
};
C.validTeamLight=v=>{
 const data=v.teamLight;
 return data&&typeof data==='object'&&!Array.isArray(data)&&Array.isArray(v.teams)&&
  Object.entries(data).every(([id,s])=>typeof s==='string'&&s.length===v.teams.find(t=>t.id===id)?.points.length*2&&/^[\w-]*$/.test(s));
};
C.memberIrradiance=(view,t,i)=>{
 const key=view.teamLight?.[t.id];
 if(!key||view.match===false||view.render?.environment===false)return [1,0];
 return [1-codes.indexOf(key[2*i])/63,codes.indexOf(key[2*i+1])/63];
};
// Coarse, world-aligned irradiance volumes. Lighting is sampled in space,
// independent of a creature's skin, pose and camera. The same two channels
// (ambient obstruction, warm bounce) are interpolated in the GPU and CPU.
// Keep only occupied neighborhoods, never another full copy of a world.
const fields=new WeakMap(),decoded=new WeakMap(),zero=[0,0,0];
function lightingProps(d,save){
 const {origin}=d.data,dim=C.sceneDimension(d.data),props=[],labels=d.draft?.labels||[];
 if(!labels.length)return props;
 const flags=C.sceneFlags(d,save);
 if(save)flags.outputID=d.outputID??d.cameras?.active()??'';
 for(const p of d.stands||[]){
  if(p.dim!==dim||!C.sceneVisible(flags,p.id))continue;
  const a=labels.find(a=>a.uid===p.id),power=a?.visible&&a.resource&&strength(a.resource);
  if(power)props.push([p.at[0]-origin[0],p.at[1]+(p.raise||0)+p.height*.5-origin[1],p.at[2]-origin[2],power]);
 }
 return props;
}
C.stageIrradiance=(d,save)=>{
 const {world,origin}=d.data;
 if(!world?.cells||!d.stands?.length||C.renderPrefs(d,save)?.environment===false)return ()=>undefined;
 const dim=C.sceneDimension(d.data),props=lightingProps(d,save),sample=teamProbes(world);
 const labels=new Map((d.draft?.labels||[]).map(a=>[a.uid,a.id]));
 const prefix=JSON.stringify(props)+'|';
 let cache=fields.get(world);
 if(!cache||cache.models!==world.models){
  cache={models:world.models,results:new Map(),cells:new Map()};fields.set(world,cache);
 }
 return p=>{
  const kind=labels.get(p.id);
  if(p.dim!==dim||kind&&!Object.hasOwn(C.mobs,kind))return;
  const dragon=kind==='mob-ender-dragon',span=p.height*(dragon?4.9:kind==='mob-phantom'?2:1.05);
  const n=dragon?15:span>3.5?9:5,half=n>>1;
  const step=Math.max(1,Math.ceil(span/half));
  const at=p.at.map((v,i)=>Math.floor(v-origin[i]+(i===1?(p.raise||0)+p.height*.5:0))+.5-step*half);
  const key=prefix+n+':'+step+'|'+at.join(',');
  if(cache.results.has(key))return cache.results.get(key);
  let values='';
  for(let z=0;z<n;z++)for(let y=0;y<n;y++)for(let x=0;x<n;x++){
   const u=at[0]+x*step,v=at[1]+y*step,t=at[2]+z*step;
   // Exact integer cell addresses, also valid at negative coordinates.
   const id=u+65536*(v+65536*t);
   let s=props.length?null:cache.cells.get(id);
   if(!s){
    s=sample([u,v,t],zero,0,props);
    if(!props.length){
     if(cache.cells.size>49152)cache.cells.clear();
     cache.cells.set(id,s);
    }
   }
   values+=s;
  }
  // null distinguishes a measured dark area from older scenes with no
  // grid data. Never substitute a distant lamp through an opaque wall.
  const value=/[^0]/.test(values)?{n,at,step,values}:null;
  if(cache.results.size>=128)cache.results.delete(cache.results.keys().next().value);
  cache.results.set(key,value);return value;
 };
};
C.validLightGrid=g=>g&&[5,9,15].includes(g.n)&&Number.isInteger(g.step)&&g.step>=1&&g.step<=32&&
 Array.isArray(g.at)&&g.at.length===3&&g.at.every(v=>Number.isFinite(v)&&Math.abs(v)<1.3e8)&&
 typeof g.values==='string'&&g.values.length===2*g.n**3&&/^[\w-]+$/.test(g.values);
C.decodeGrid=g=>{
 if(decoded.has(g))return decoded.get(g);
 const row=new Uint8Array(g.values.length);
 for(let i=0;i<row.length;i++)row[i]=Math.round(codes.indexOf(g.values[i])*255/63);
 decoded.set(g,row);return row;
};
// Returns a single lookup function per sprite. Derive the screen-to-grid
// transform once and avoid any allocation in the inner loop.
C.gridSampler=(grid,cam,crop)=>{
 const {n,at,step}=grid,data=C.decodeGrid(grid),s=2*n,t=2*n*n;
 const origin=at.map((v,i)=>(cam.pos[i]-v)/step);
 const point=(x,y)=>C.unprojectPoint(cam,(x-crop.x)/crop.scale,(y-crop.y)/crop.sy,1).map((v,i)=>(v-cam.pos[i])/step);
 const b=point(0,0),a=point(1,0).map((v,i)=>v-b[i]),c=point(0,1).map((v,i)=>v-b[i]);
 const out=[0,0];
 return (x,y,z)=>{
  const u=Math.max(0,Math.min(n-1,origin[0]+z*(b[0]+a[0]*x+c[0]*y)));
  const v=Math.max(0,Math.min(n-1,origin[1]+z*(b[1]+a[1]*x+c[1]*y)));
  const w=Math.max(0,Math.min(n-1,origin[2]+z*(b[2]+a[2]*x+c[2]*y)));
  const i=Math.min(n-2,u|0),j=Math.min(n-2,v|0),k=Math.min(n-2,w|0);
  const r=u-i,p=v-j,q=w-k,left=1-r,top=1-p;
  for(let h=0,l=i*2+j*s+k*t;h<2;h++,l++){
   const m=l+t;
   const low=(data[l]*left+data[l+2]*r)*top+(data[l+s]*left+data[l+s+2]*r)*p;
   const high=(data[m]*left+data[m+2]*r)*top+(data[m+s]*left+data[m+s+2]*r)*p;
   out[h]=(low+(high-low)*q)/255;
  }
  return out;
 };
};
// Each instance can address a small cube in a shared RG8 texture. The atlas
// travels with the instance buffer, so a moving camera never re-uploads it.
C.lightGridAtlas=rows=>{
 let size=0,count=0;
 for(const grid of rows)if(grid){size=Math.max(size,grid.n);count++}
 if(!count){if(!rows.includes(null))return null;size=2;count=1}
 // Align rows for WebGL's default pixel-unpack alignment.
 size+=size&1;
 const cols=Math.min(count,4),lines=Math.min(Math.ceil(count/4),4);
 const w=cols*size,h=lines*size,d=Math.ceil(count/16)*size;
 const texels=new Uint8Array(2*w*h*d),attributes=new Float32Array(8*rows.length);
 let index=0;
 for(let i=0;i<rows.length;i++){
  const grid=rows[i];
  if(!grid){if(grid===null)attributes[i*8+7]=-1;continue}
  const {n,at,step}=grid,s=C.decodeGrid(grid);
  const u=(index%4)*size,v=((index>>2)%4)*size,t=(index>>4)*size;
  attributes.set([...at,1/step,u,v,t,n-1],i*8);
  for(let z=0,k=0;z<n;z++)for(let y=0;y<n;y++,k+=2*n){
   const o=2*(u+w*(v+y+h*(t+z)));
   texels.set(s.subarray(k,k+2*n),o);
  }
  index++;
 }
 return {texels,attributes,w,h,d};
};
C.eyeLights=v=>{
 if(v.match===false||v.render?.environment===false||!v.embers?.length)return;
 return v.embers.map(q=>{
  const p=C.projectPoint(v.cam,q);
  return [p.horizontal,p.vertical,-p.forward,q[3]];
 });
};
})();
