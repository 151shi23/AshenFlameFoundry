// Paint screen-space strips while terrain and individual actors render.
// Each worker sees only a tile cache and numeric transforms. It owns its
// buffers until it posts them back. No project, world or network access.
(()=>{
'use strict';
const C=window.CoverStudio;
// Use exactly the same colour math in parallel strips and final output.
// Ground bounce falls off from boots to helmet before atmospheric fog.
function shadePixel(dst,m,src,o,f,R,G,B,heat,altitude){
 if(heat){
  const glow=heat*Math.max(.18,Math.min(1,1-.82*altitude));
  R+=(src[o]*.54+78.3)*glow*(1-src[o]/255);
  G+=(src[o+1]*.21+23.2)*glow*(1-src[o+1]/255);
  B+=(src[o+2]*.05+4.8)*glow*(1-src[o+2]/255);
 }
 dst[m]=src[o]*f+R;dst[m+1]=src[o+1]*f+G;dst[m+2]=src[o+2]*f+B;dst[m+3]=255;
}
C.shadeMember=shadePixel;
function rasterWorker(shade){
 'use strict';
 const cache=new Map();
 self.onmessage=({data:m})=>{
  const {refs,add,commands:a,stride,lo,hi,top,bottom}=m;
  const keep=new Set(refs);
  for(const id of cache.keys())if(!keep.has(id))cache.delete(id);
  for(const tile of add)cache.set(tile.id,tile);
  const tiles=refs.map(k=>cache.get(k));
  const w=hi-lo,count=w*(bottom-top);
  const buffer=m.buffer?.byteLength>=count*10?m.buffer:new ArrayBuffer(Math.ceil(count*10/65536)*65536);
  const z=new Float32Array(buffer,0,count),dest=new Uint8ClampedArray(buffer,count*4,count*4);
  const pick=new Uint16Array(buffer,count*8,count);
  z.fill(0);
  for(let o=0;o<a.length;o+=stride){
   const left=Math.max(lo,a[o]),right=Math.min(hi,a[o+1]);
   if(right<=left)continue;
   const y0=a[o+2],y1=a[o+3],x=a[o+4],y=a[o+5];
   const ia=a[o+6],ib=a[o+7],id=a[o+8],ie=a[o+9];
   const rx=a[o+10],ry=a[o+11],rz=a[o+12],base=a[o+13];
   const f=a[o+14],R=a[o+15],G=a[o+16],B=a[o+17],member=a[o+19],heat=a[o+20],unit=a[o+21];
   const {w:fw,h:fh,feet:[fx,fy],surface,alpha:src}=tiles[a[o+18]];
   // Restart at the global left edge, as in the single-threaded sampler.
   // Keep the same subpixel phase at strip boundaries.
   for(let j=y0;j<y1;j++){
    const dy=j+.5-y;
    let u=(a[o]+.5-x)*ia+dy*id,v=(a[o]+.5-x)*ib+dy*ie;
    for(let i=a[o];i<left;i++){u+=ia;v+=ib}
    for(let X=left,n=(j-top)*w+X-lo;X<right;X++,n++,u+=ia,v+=ib){
     if(u<0||v<0||u>=fw||v>=fh)continue;
     const index=(v|0)*fw+(u|0),t=index*4;
     if(src[t+3]<80)continue;
     const depth=base+(u-fx)*rx+(v-fy)*ry-surface[index]*rz;
     if(!(depth>0)||z[n]&&z[n]<=depth)continue;
     const dst=n*4;
     shade(dest,dst,src,t,f,R,G,B,heat,(fy-v)*unit);
     z[n]=depth;pick[n]=member;
    }
   }
  }
  self.postMessage({buffer,top,bottom,lo,hi},[buffer]);
 };
}
C.teamLanes=()=>{
 const cores=navigator.hardwareConcurrency||4,mem=navigator.deviceMemory||8;
 const count=cores<6||mem<4||typeof Worker!=='function'?0:Math.min(4,Math.floor(cores/3));
 const lanes=[],ids=new WeakMap();
 let seq=0,stopped=false,busy=false;
 function close(){
  stopped=true;
  for(const l of lanes){l.worker.terminate();l.resolve?.(null);l.resolve=null;l.buffer=null}
  lanes.length=0;
 }
 function lane(){
  const url=URL.createObjectURL(new Blob(['(',rasterWorker.toString(),')(',shadePixel.toString(),')'],{type:'text/javascript'}));
  let worker;
  try{worker=new Worker(url)}finally{URL.revokeObjectURL(url)}
  const l={worker,ids:new Set(),buffer:null,resolve:null};
  worker.onerror=e=>{e.preventDefault();close()};
  worker.onmessageerror=close;
  worker.onmessage=({data})=>{
   if(!l.resolve)return;
   l.buffer=data.buffer;l.resolve(data);l.resolve=null;
  };
  return l;
 }
 async function render(plan){
  if(stopped||!plan||busy||!count)return null;
  const {commands,stride,tiles,left,right,top,bottom}=plan;
  if(tiles.length>110||right<=left||bottom<=top)return null;
  const refs=tiles.map(t=>{if(!ids.has(t))ids.set(t,++seq);return ids.get(t)});
  const n=Math.min(count,Math.ceil((right-left)*(bottom-top)/90000));
  busy=true;
  const timer=setTimeout(close,750);
  try{
   while(lanes.length<n)lanes.push(lane());
   const strips=await Promise.all(lanes.slice(0,n).map((l,i)=>new Promise(resolve=>{
    const lo=left+Math.floor((right-left)*i/n),hi=left+Math.floor((right-left)*(i+1)/n),add=[];
    for(let k=0;k<tiles.length;k++)if(!l.ids.has(refs[k])){
     const {w,h,alpha,surface,feet}=tiles[k];
     add.push({id:refs[k],w,h,alpha,surface,feet});
    }
    l.ids=new Set(refs);l.resolve=resolve;
    const buffer=l.buffer;l.buffer=null;
    l.worker.postMessage({refs,add,commands,stride,lo,hi,top,bottom,buffer},buffer?[buffer]:[]);
   })));
   return !stopped&&strips.every(Boolean)?strips:null;
  }catch{close();return null}finally{busy=false;clearTimeout(timer)}
 }
 return {close,render,get active(){return count&&!stopped&&!busy}};
};
// Occlusion by terrain is monotone with forward distance. Only the
// nearest member per pixel can be visible, even on a half slab.
C.resolveTeamStrips=(strips,rgba,terrain,occupied,pick,seen)=>{
 const {owner,z,w}=occupied,dst=new Uint32Array(rgba.buffer,rgba.byteOffset,rgba.length/4);

 for(const {buffer,lo,hi,top,bottom} of strips){
  const size=(hi-lo)*(bottom-top);
  const depth=new Float32Array(buffer,0,size),src=new Uint32Array(buffer,size*4,size);
  const member=new Uint16Array(buffer,size*8,size);
  for(let j=top,t=0;j<bottom;j++){
   for(let n=j*w+lo,end=j*w+hi;n<end;n++,t++){
    const d=depth[t];
    if(!d)continue;
    const ground=terrain?terrain[n]:0;
    if(ground>0&&ground+Math.max(.013,.001*d)<d)continue;
    dst[n]=src[t];z[n]=d;owner[n]=255;
    if(pick)pick[n]=member[t];
    seen[member[t]]=1;
   }
  }
 }

};
})();
