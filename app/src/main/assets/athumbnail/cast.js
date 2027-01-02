/* Large editable casts. A scene owns just its current working set. The
   thumbnail LRU stays independent, so repainting 25 people can't evict the
   first one before it is used again. No pre-flattened art or special poses. */
(()=>{
'use strict';
const C=window.CoverStudio;
const keyOf=job=>C.actorKey(job.a,job.height,job.light);
const lanes=()=>C.app?.desktop?.acceleration?.plan?.castLanes||C.clamp(Math.floor((navigator.hardwareConcurrency||4)/2),1,4);
const yieldUI=()=>new Promise(resolve=>setTimeout(resolve,0));
C.multiCast=s=>s.actors.filter(a=>a.visible).length>=6;
let scene=null;
C.dropCastPreview=()=>{
 if(!scene)return;
 const old=scene;scene=null;
 clearTimeout(old.repaint);clearTimeout(old.kick);
 for(const lane of old.pool)lane.close();
 old.sprites.clear();old.wanted.clear();old.running.clear();
};
function quick(job){
 const max=job.a.id==='hero'?240:142;
 return C.actorRender(job.a,Math.min(max,job.height),job.light,true);
}
function refresh(s,force=false){
 if(scene!==s||s.live)return;
 if(force)clearTimeout(s.repaint);
 else if(s.repaint)return;
 s.repaint=setTimeout(()=>{
  s.repaint=0;
  if(scene===s&&!s.live)s.notify();
 },force?0:220);
}
async function pump(s,lane){
 if(lane.busy||scene!==s||s.live)return;
 lane.busy=true;
 try{
  while(scene===s&&!s.live){
   const next=[...s.wanted].find(([key])=>!s.sprites.has(key)&&!s.running.has(key)&&!s.errors.has(key));
   if(!next)return;
   const [key,job]=next;
   s.running.add(key);
   try{
    // Never consult a mutable pose after an await. The exact signature
    // still has to be wanted by the latest frame before publishing.
    const sprite=await C.actorRender(structuredClone(job.a),job.height,job.light,false,lane);
    if(scene!==s)return;
    if(sprite&&s.wanted.has(key)){
     s.sprites.set(key,sprite);
     refresh(s,s.sprites.size===s.wanted.size);
    }
   }catch(err){
    if(scene===s&&s.wanted.has(key)){
     s.errors.add(key);s.warn(err);refresh(s,true);
    }
   }finally{s.running.delete(key)}
   if(lane.fallback)await yieldUI();
  }
 }finally{lane.busy=false}
}
function prime(s){
 if(s.live||s.kick)return;
 s.kick=setTimeout(()=>{
  s.kick=0;if(scene!==s||s.live)return;
  if(!s.pool.length)s.pool=Array.from({length:lanes()},()=>C.actorLane());
  for(const lane of s.pool)pump(s,lane).catch(s.warn);
 },0);
}
C.castPreview=(canvas,state,bg,width,live,notify,warn)=>{
 if(!C.multiCast(state)){
  C.dropCastPreview();
  return C.drawCover(canvas,state,bg,width,'',live);
 }
 if(scene&&scene.canvas!==canvas)C.dropCastPreview();
 const s=scene??={canvas,pool:[],sprites:new Map(),running:new Set(),errors:new Set(),notify,warn};
 const jobs=C.coverJobs(state,1280);
 // Only previews of exceptionally large custom casts use adaptive sampling.
 // Exports always use the original scale and discard each finished sprite.
 const factor=Math.min(1,Math.sqrt(36000000/jobs.reduce((n,j)=>n+j.height*j.height,0)));
 const ids=new Map(),wanted=new Map();
 for(const job of jobs.sort((a,b)=>Number(b.a.id==='hero')-Number(a.a.id==='hero'))){
  job.height*=factor;
  const key=keyOf(job);ids.set(job.a.id,key);wanted.set(key,job);
 }
 s.live=live;s.wanted=wanted;
 for(const set of [s.sprites,s.errors])for(const key of set.keys())if(!wanted.has(key))set.delete(key);
 const pending=wanted.size-s.sprites.size-s.errors.size;
 if(pending&&!live)prime(s);
 const frame=C.drawCover(canvas,state,bg,width,'',live,job=>s.sprites.get(ids.get(job.a.id))||quick(job));
 frame.pending=pending;frame.total=wanted.size;
 return frame;
};
// Export-dialog thumbnails can reuse the active full-resolution portraits.
C.castThumbnail=job=>{
 const h=job.a.size;
 const nominal=Math.min(3600,Math.max(h,Math.min(1312,h*1.7)));
 return scene?.sprites.get(C.actorKey(job.a,nominal,job.light))||quick(job);
};
// A single close-up can rasterise millions of pixels. Keep 1080p and
// larger covers responsive without moving small previews to a cold worker.
C.workerExport=(state,width,part='cover')=>
 (part==='cover'||part==='people')&&C.multiCast(state)||
 part==='cover'&&width>=1920&&state.actors.some(a=>a.visible&&a.size*width>=520*1280);
// Full-res export uses a bounded, ordered window of jobs. Work can
// complete out of order, but a foreground actor never swaps with a rear one.
C.exportAsync=async(state,bg,width,part='cover',report=()=>{},signal)=>{
 signal?.throwIfAborted();
 if(!C.workerExport(state,width,part))return C.exportCanvas(state,bg,width,part);
 const canvas=C.canvas(width,Math.round(width*9/16)),people=part==='people';
 const jobs=C.coverJobs(state,width,people?'*':'');
 const remember=jobs.length<6;
 // A 4K close-up can have much larger intermediates than an army member.
 // Extra Windows lanes are reserved for smaller, independent characters.
 const small=jobs.every(j=>j.height<=1320);
 const parallel=small?C.app?.desktop?.acceleration?.plan?.castLanes:0;
 const limit=width>1920?(navigator.deviceMemory<=4?1:Math.max(2,parallel||0)):remember?2:parallel||4;
 const count=Math.min(lanes(),limit,Math.max(1,jobs.length)),pool=Array.from({length:count},()=>C.actorLane());
 const queued=new Map();
 const image=people?null:C.drawCoverLayers(canvas,state,bg,width,'',false,jobs,false);
 const g=people?canvas.getContext('2d'):null;
 const solo=people?C.canvas(canvas.width,canvas.height):null;
 const stop=()=>{for(const lane of pool)lane.close()};
 signal?.addEventListener('abort',stop,{once:true});
 function prepare(i){
  if(i>=jobs.length)return;
  const job=jobs[i],cached=scene?.sprites.get(keyOf(job)),lane=pool[i%count];
  // Observe failures immediately even when an earlier layer is still busy.
  queued.set(i,Promise.resolve().then(()=>cached||C.actorRender(job.a,job.height,job.light,false,lane,remember))
   .then(sprite=>({sprite}),error=>({error})));
 }
 try{
  report(0,jobs.length);
  if(image)image.next();
  for(let i=0;i<count;i++)prepare(i);
  for(let i=0;i<jobs.length;i++){
   const {sprite,error}=await queued.get(i);queued.delete(i);
   signal?.throwIfAborted();
   if(error)throw error;
   if(image)image.next(sprite);
   else{
    C.drawCover(solo,state,bg,width,jobs[i].a.id,false,()=>sprite);
    g.drawImage(solo,0,0);
   }
   report(i+1,jobs.length);
   if(pool[i%count].fallback)await yieldUI();
   signal?.throwIfAborted();
   prepare(i+count);
  }
  return canvas;
 }finally{
  signal?.removeEventListener('abort',stop);stop();queued.clear();
 }
};
})();
