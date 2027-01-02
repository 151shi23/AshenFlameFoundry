// Hardware preview runs in a disposable, off-screen worker. It never takes
// ownership of the editor canvas, source array buffers or exported images.
(()=>{
'use strict';
const C=window.CoverStudio;
function gpuWorker(buildTile,makePass){
 'use strict';
 let gl,program,pass,buffer,target,shadeTimer,fbW=0,fbH=0,resources,world,stopped=false;
 const slots=new Map(),locations=new Map();
 const fail=error=>{
  if(stopped)return;
  stopped=true;self.postMessage({failure:String(error.message||error).slice(0,380)});
 };
 function check(){
  if(gl.isContextLost()||gl.getError()!==gl.NO_ERROR)throw Error('WebGL memory or device unavailable');
 }
 function start(fragment){
  const screen=new OffscreenCanvas(1,1);
  screen.addEventListener('webglcontextlost',()=>fail('WebGL context lost'));
  gl=screen.getContext('webgl2',{alpha:false,antialias:false,stencil:false,depth:false,failIfMajorPerformanceCaveat:true});
  if(!gl)throw Error('WebGL 2 unavailable');
  const info=gl.getExtension('WEBGL_debug_renderer_info');
  if(info&&/swiftshader|llvmpipe|software rasterizer|basic render driver|softpipe/i.test(gl.getParameter(info.UNMASKED_RENDERER_WEBGL)))throw Error('Software graphics');
  const ext=gl.getExtension('KHR_parallel_shader_compile');
  const shader=(kind,src)=>{
   const s=gl.createShader(kind);gl.shaderSource(s,src);gl.compileShader(s);return s;
  };
  const v=shader(gl.VERTEX_SHADER,'#version 300 es\nvoid main(){vec2 uv=vec2((gl_VertexID<<1)&2,gl_VertexID&2);gl_Position=vec4(uv*2.-1.,0.,1.);}');
  const f=shader(gl.FRAGMENT_SHADER,fragment);
  program=gl.createProgram();gl.attachShader(program,v);gl.attachShader(program,f);gl.linkProgram(program);
  pass=makePass(gl,screen);
  function linked(){
   if(stopped)return;
   try{
    if(ext&&[program,...pass.programs].some(p=>!gl.getProgramParameter(p,ext.COMPLETION_STATUS_KHR))){setTimeout(linked,18);return}
    if(!gl.getProgramParameter(program,gl.LINK_STATUS))throw Error(gl.getShaderInfoLog(f)||gl.getProgramInfoLog(program)||'Could not compile');
    gl.useProgram(program);gl.deleteShader(v);gl.deleteShader(f);gl.disable(gl.DITHER);
    gl.pixelStorei(gl.UNPACK_ALIGNMENT,1);gl.pixelStorei(gl.PACK_ALIGNMENT,1);
    check();self.postMessage({compiled:true});
   }catch(error){fail(error)}
  }
  linked();
 }
 function tex(name,internal,format,type,w,h,pixels,depth=0){
  const unit=slots.get(name)??slots.size;
  slots.set(name,unit);
  gl.activeTexture(gl.TEXTURE0+unit);
  const t=depth?gl.TEXTURE_3D:gl.TEXTURE_2D;
  const old=resources[name];if(old)gl.deleteTexture(old);
  const handle=resources[name]=gl.createTexture();
  gl.bindTexture(t,handle);
  gl.texParameteri(t,gl.TEXTURE_MIN_FILTER,gl.NEAREST);gl.texParameteri(t,gl.TEXTURE_MAG_FILTER,gl.NEAREST);
  gl.texParameteri(t,gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE);gl.texParameteri(t,gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE);
  if(depth){
   gl.texParameteri(t,gl.TEXTURE_WRAP_R,gl.CLAMP_TO_EDGE);
   gl.texImage3D(t,0,internal,w,h,depth,0,format,type,pixels);
  }else gl.texImage2D(t,0,internal,w,h,0,format,type,pixels);
  gl.uniform1i(location(name),unit);
 }
 function location(name){
  if(!locations.has(name))locations.set(name,gl.getUniformLocation(program,name));
  return locations.get(name);
 }
 const set=(name,...vals)=>gl['uniform'+vals.length+'f'](location(name),...vals);
 const flag=(k,x)=>gl.uniform1i(location(k),+x);
 function materials(V){
  // Table rows store three records per material, followed by indexed
  // cuboids, face UV transforms and the mip offsets for each distinct tile.
  const refs=new Map(),layers=[];
  const max=gl.getParameter(gl.MAX_TEXTURE_SIZE);
  const limit=Math.min(16777216,max*2048);
  let size=0,length=V.palette.length*3;
  let rows=new Float32Array(Math.max(16384,length*4));
  function reserve(n){
   const at=length;length+=n;
   if(length>Math.min(max*1024,2097152))throw Error('Too many block elements');
   if(length*4>rows.length){
    const next=new Float32Array(Math.max(length*4,rows.length*2));
    next.set(rows);rows=next;
   }
   return at;
  }
  function ref(img){
   if(!img)return -1;
   if(refs.has(img))return refs.get(img);
   const list=[img,...(img.levels||[])],start=reserve(list.length);
   for(const [i,entry] of list.entries()){
    const {w,h,p}=entry;
    if(size+w*h>limit||p.length!==w*h*4||!w||!h)throw Error('Texture atlas exceeds preview budget');
    rows.set([size,w,h,list.length-i-1],(start+i)*4);
    layers.push(p);size+=w*h;
   }
   refs.set(img,start);return start;
  }
  for(let id=0;id<V.palette.length;id++){
   const shape=V.models?.[id]||0,transparency=V.transparent?.[id]||0;
   const boxes=shape>=3?V.geometry[id]:[],stride=shape===3?2:17;
   const offset=reserve(boxes.length*stride);
   const images=(V.tex?.[id]||[]).map(ref);
   rows.set([shape,transparency,offset,boxes.length],id*12);
   rows.set([images[0]??-1,images[1]??-1,images[2]??-1,V.water?.levels[id]||0],id*12+4);
   rows.set(V.palette[id],id*12+8);
   for(let j=0;j<boxes.length;j++){
    const box=boxes[j],m=V.transforms?.[id]?.[j],pos=(offset+j*stride)*4;
    rows.set([box[0],box[1],box[2],+!!m,box[3],box[4],box[5],0],pos);
    if(shape===3)continue;
    if(m)rows.set(m,pos+8);
    for(let k=0;k<6;k++){
     const face=V.regions[id][j][k],index=ref(face?.image);
     rows.set(face?[face.ui,face.us,face.uo,index,face.vi,face.vs,face.vo,0]:[0,0,0,-1],pos+20+k*8);
    }
   }
  }
  const env={};
  for(const [key,t] of Object.entries(V.environment||{}))if(t.p)env[key]=ref(t);
  const water=ref(V.water?.tile);
  const atlasH=Math.max(1,Math.ceil(size/2048)),tableH=Math.max(1,Math.ceil(length/1024));
  const pixels=new Uint8Array(atlasH*8192);
  let start=0;for(const layer of layers){pixels.set(layer,start);start+=layer.length}
  const data=new Float32Array(tableH*4096);data.set(rows.subarray(0,length*4));
  tex('tableData',gl.RGBA32F,gl.RGBA,gl.FLOAT,1024,tableH,data);
  tex('atlas',gl.RGBA8,gl.RGBA,gl.UNSIGNED_BYTE,2048,atlasH,pixels);
  const clouds=V.environment?.clouds;
  tex('clouds',gl.R8,gl.RED,gl.UNSIGNED_BYTE,clouds?.w||1,clouds?.h||1,clouds?.alpha||null);
  tex('vapour',gl.RGBA8,gl.RGBA,gl.UNSIGNED_BYTE,1,1,null);
  flag('cloudMap',!!clouds);flag('waterTile',water);flag('flow',!!V.water?.flow);
  return env;
 }
 function upload(V){
  const {width:w,height:h,depth:d,canopy,cells}=V;
  if(Math.max(w,h,d)>gl.getParameter(gl.MAX_3D_TEXTURE_SIZE)||cells.length>30000000)throw Error('World exceeds GPU limits');
  if(resources)for(const t of Object.values(resources))gl.deleteTexture(t);
  resources=Object.create(null);
  const env=materials(V);
  const cols=new Uint16Array(w*d*4),wide=Math.ceil(w/8),cap=new Uint16Array(wide*Math.ceil(d/8));
  let ceiling=0;
  if(canopy)for(let z=0;z<d;z++)for(let x=0;x<w;x++){
   const roof=canopy[x+z*w],k=(x>>3)+(z>>3)*wide;
   cap[k]=Math.max(cap[k],roof);ceiling=Math.max(ceiling,roof);
  }
  for(let z=0;z<d;z++)for(let x=0;x<w;x++){
   const i=x+z*w;
   cols[4*i]=canopy?cap[(x>>3)+(z>>3)*wide]:h;
   cols[4*i+1]=canopy?.[i]||0;cols[4*i+3]=V.edge?.[i]||0;
  }
  ceiling||=h;
  tex('cells',gl.R16UI,gl.RED_INTEGER,gl.UNSIGNED_SHORT,w,d,cells,h);
  tex('columns',gl.RGBA16UI,gl.RGBA_INTEGER,gl.UNSIGNED_SHORT,w,d,cols);
  const packed=new Uint8Array(cells.length),sky=V.skyLight||V.estimatedSky,lamps=V.blockLight;
  if(sky){
   for(let i=0;i<cells.length;i+=2){
    const q=sky[i>>1]??255;packed[i]=q&15;packed[i+1]=q>>4;
   }
  }else{
   packed.fill(15);
   const cap=V.shadeCanopy||canopy;
   if(cap)for(let k=0;k<cap.length;k++)for(let y=0;y<cap[k];y++)
    packed[y*w*d+k]=Math.max(5,Math.round(15-Math.min(9,(cap[k]-y)*1.5)));
  }
  if(lamps)for(let i=0;i<cells.length;i++)packed[i]|=lamps[i]<<4;
  tex('lamps',gl.R8UI,gl.RED_INTEGER,gl.UNSIGNED_BYTE,w,d,packed,h);
  tex('shade',gl.R8,gl.RED,gl.UNSIGNED_BYTE,1,1,null,1);
  const ids=V.ids;
  gl.uniform3i(location('special'),ids.water||-1,ids.ice||-1,ids.glass||-1);
  gl.uniform3i(location('bounds'),w,h,d);flag('ceiling',ceiling);
  set('fadeWidth',V.edge?V.fadeWidth:0);
  const opaque=new Uint8Array(V.palette.length);
  for(let id=1;id<opaque.length;id++)opaque[id]=+((!V.models?.[id]||V.models[id]===5)&&!V.transparent?.[id]);
  world={w,h,d,ceiling,env,opaque,cells,plane:V.plane};
  check();
 }
 function sunlight(dir){
  const key=dir.join('/');
  if(world.sunKey===key)return;
  const {w,d,cells,opaque,ceiling}=world,stride=w*d;
  const map=world.sunMap??=new Uint8Array(stride*ceiling);
  const dx=dir[0]/Math.max(.15,dir[1]),dz=dir[2]/Math.max(.15,dir[1]);
  map.fill(0);
  for(let y=ceiling-2;y>=0;y--){
   const sx=Math.floor((y+1)*dx)-Math.floor(y*dx),sz=Math.floor((y+1)*dz)-Math.floor(y*dz);
   const delta=stride+sz*w+sx;
   for(let z=Math.max(-sz,0);z<Math.min(d,d-sz);z++){
    const start=y*stride+z*w;
    for(let i=start+Math.max(-sx,0),end=start+Math.min(w,w-sx);i<end;i++){
     const next=i+delta;
     map[i]=opaque[cells[next]]?244:map[next]>2?map[next]-2:0;
    }
   }
  }
  if(world.sunKey){
   gl.activeTexture(gl.TEXTURE0+slots.get('shade'));
   gl.texSubImage3D(gl.TEXTURE_3D,0,0,0,0,w,d,ceiling,gl.RED,gl.UNSIGNED_BYTE,map);
  }else tex('shade',gl.R8,gl.RED,gl.UNSIGNED_BYTE,w,d,map,ceiling);
  world.sunKey=key;
 }
 function configure(cam,l,w,h,moving){
  const {env}=world;
  const a=cam.yaw*Math.PI/180,b=cam.pitch*Math.PI/180;
  const sun=l.sun||[-.53,.66,-.4],vanilla=l.style==='vanilla',night=!!l.night;
  const plane=cam.extend!==false&&world.plane;
  // Keep the static volume for camera-only movement. Never synchronously
  // rebuild it on every step of a sun drag.
  const dynamic=!vanilla&&moving&&world.sunKey!==sun.join('/');
  flag('movingSun',dynamic);
  if(dynamic){
   const state=world;
   clearTimeout(shadeTimer);
   shadeTimer=setTimeout(()=>{
    if(!stopped&&state===world)try{
     gl.useProgram(program);sunlight(sun);
    }catch(error){fail(error)}
   },240);
  }else{
   clearTimeout(shadeTimer);
   if(!vanilla)sunlight(sun);
  }
  set('pixel',1280/w,720/h);set('rows',h);
  const roll=(cam.bank||0)*Math.PI/180;set('bank',Math.cos(roll),Math.sin(roll));
  set('camera',Math.sin(a),Math.cos(a),Math.sin(b),Math.cos(b));
  set('lens',...(cam.shift||[640,360]),cam.f||775,cam.java?-1:1);
  set('eye',...cam.pos);set('sun',...sun);set('sky',...(l.sky||[60,147,233]));
  set('air',...(l.air||[215,231,255]));set('tint',...(l.light||[1,.96,.9]));
  set('bounce',...(l.ambientTint||[1,1,1]));set('torch',...(l.blockTint||[1,.72,.44]));
  flag('indirect',!!l.ambientTint);flag('night',night);flag('vanilla',vanilla);
  set('direct',l.shadow??1,l.diffuse??.69,l.style==='studio'?.083:l.soft?.19:.09,l.smooth??1);
  set('grading',l.exposure??1,l.base??.57,l.haze??.36,l.daylight??(night?.39:l.light?.[2]<.8?.84:1));
  set('water',l.waterOpacity??1,l.waterGloss||0,Math.max(world.w,world.d,cam.distance||0)*1.6,l.far||0);
  set('blockBounce',l.groundHeat??.62);
  set('horizon',plane?plane.height:0,plane?plane.id:0,l.fogStart??7,l.skyFloor||0);
  set('glow',...(l.glow||[0,0,0,0]));set('hotspot',...(l.focus||[900,192]));
  const s=l.atmosphere,origin=s.origin||[0,0,0],mist=l.cloudCover||0;
  set('endDome',env.end_sky??-1,l.realm==='end'?(s.endSky??100)*.01:-1,env.end_flash??-1,(s.endFlash??0)*.01);
  const moon=s.body==='auto'?night:s.body==='moon';
  const snow=s.weather==='snow',drops=!!s.amount&&['snow','rain','storm'].includes(s.weather);
  flag('snow',snow);
  flag('celestial',env[moon?s.moon:'sun']??-1);
  flag('rainTile',drops?env[snow?'snow':'rain']??-1:-1);
  set('weatherOrigin',...origin);
  set('skyOffset',cam.pos[0]+origin[0]-s.east,cam.pos[1]+origin[1],cam.pos[2]+origin[2]-s.south,
   l.daylight==null?(night?0:1):Math.min(1,Math.max(0,(l.daylight-.36)/.64)));
  set('climate',Math.min(1,s.coverage/100+mist*.4),s.opacity/100,s.amount*.013,mist);
  if(s.cloud==='billow'&&!world.cloudTile){
   tex('vapour',gl.RGBA8,gl.RGBA,gl.UNSIGNED_BYTE,256,256,buildTile());
   gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR);
   gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.LINEAR);
   gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,gl.REPEAT);
   gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,gl.REPEAT);
   world.cloudTile=true;
  }
  const thickness=s.cloud==='flat'?.01:s.cloud==='billow'?s.cloudDepth??44:s.thickness;
  set('cloudBank',s.height,s.height+thickness,s.cell,s.thickness);
  flag('cloudStyle',s.cloud==='off'?0:s.cloud==='soft'?2:s.cloud==='billow'?3:1);
  set('disc',s.body==='off'?0:(moon?.42:.52)*s.disc*.01,s.stars*(l.starAmount??1),moon?18:s.cloud==='billow'&&s.opacity&&s.coverage+mist?81:54,l.discAmount??1);
 }
 function buffers(w,h){
  gl.bindFramebuffer(gl.FRAMEBUFFER,buffer??=gl.createFramebuffer());
  gl.viewport(0,0,w,h);
  if(fbW===w&&fbH===h)return;
  if(!target)target=gl.createTexture();
  gl.activeTexture(gl.TEXTURE0+slots.size);
  gl.bindTexture(gl.TEXTURE_2D,target);
  gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.NEAREST);
  gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.NEAREST);
  gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA8,w,h,0,gl.RGBA,gl.UNSIGNED_BYTE,null);
  gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,target,0);
  gl.bindTexture(gl.TEXTURE_2D,null);
  if(gl.checkFramebufferStatus(gl.FRAMEBUFFER)!==gl.FRAMEBUFFER_COMPLETE)throw Error('Preview framebuffer incomplete');
  fbW=w;fbH=h;
 }
 function paint(m){
  const {cam,lighting,w}=m,h=Math.round(w*9/16);
  gl.useProgram(program);flag('displayFrame',!!m.appearance);
  if(m.appearance)pass.buffer(w,h);else buffers(w,2*h);
  configure(cam,lighting,w,h,!!m.appearance);
  gl.drawArrays(gl.TRIANGLES,0,3);
  if(m.appearance){
   const bitmap=pass.display(m);
   if(m.models)check();
   return {id:m.id,w,h,bitmap};
  }
  // Top half is RGBA, bottom half contains lossless float depth bits.
  // Read once, transfer once. No vertical flip or world buffer transfer.
  const bytes=new Uint8Array(w*h*8);
  gl.readPixels(0,0,w,h*2,gl.RGBA,gl.UNSIGNED_BYTE,bytes);
  check();
  return {id:m.id,w,h,pixels:bytes.buffer};
 }
 self.onmessage=({data:m})=>{
  if(stopped)return;
  try{
   if(m.fragment){start(m.fragment);return}
   if(m.world){
    gl.useProgram(program);upload(m.world);
    // Complete shader and resource initialization on the worker before
    // the camera is allowed to rely on hardware rendering.
    paint({...m,w:96});
    self.postMessage({prepared:m.epoch});
   }else{
    const out=paint(m);
    self.postMessage(out,[out.bitmap||out.pixels]);
   }
  }catch(e){fail(e)}
 };
}
// Navigation is optional. Unsupported drivers, timeouts, a missing worker
// or a lost context fall back to the regular renderer without losing a pose.
C.navigationGPU=()=>{
 let worker=null,compiled=false,failed='',source=null,pack='',epoch=0,ready=0;
 let init=null,active=null,queued=null,timeout=0,sequence=0,sent=0,geometry=null,table=null;
 const clear=()=>{
  clearTimeout(timeout);active?.resolve(null);queued?.resolve(null);init?.resolve(false);
  active=queued=init=source=geometry=table=null;ready=sent=0;
 };
 function disable(message){
  failed=message||'GPU unavailable';worker?.terminate();worker=null;clear();
 }
 const guard=ms=>{
  clearTimeout(timeout);
  timeout=setTimeout(()=>disable('GPU timeout'),ms);
 };
 function upload(){
  if(!compiled||!worker||!init)return;
  const {cam,lighting}=init;
  // Do not retain the importer's region maps, camera history or actor
  // data in a graphics worker. Only the prepared static terrain is sent.
  const keys=['width','height','depth','cells','ids','palette','models','tex','geometry','regions','transforms',
   'transparent','water','environment','canopy','shadeCanopy','edge','fadeWidth','skyLight','estimatedSky','blockLight','plane'];
  const world=Object.fromEntries(keys.map(key=>[key,source[key]]));
  try{worker.postMessage({epoch,world,cam,lighting})}catch(e){disable(e.message)}
 }
 function send(job){
  active=job;guard(2400);
  const {id,cam,w,lighting,motion}=job;
  const models=motion&&motion.serial!==sent?{...motion.data}:null;
  if(models){
   if(geometry===models.vertices){delete models.vertices;delete models.pixels}
   if(table===models.table)delete models.table;
  }
  try{
   worker.postMessage({id,cam,w,lighting,appearance:motion?.appearance,models});
   if(models){sent=motion.serial;geometry=motion.data.vertices;table=motion.data.table}
  }catch(e){disable(e.message)}
 }
 function receive({data:m}){
  if(m.failure){disable(m.failure);return}
  if(m.compiled){compiled=true;upload();return}
  if(m.prepared){
   if(m.prepared===epoch&&init){clearTimeout(timeout);ready=epoch;init.resolve(true);init=null}
   return;
  }
  if(!active||active.id!==m.id){m.bitmap?.close();return}
  try{
   clearTimeout(timeout);
   let pic;
   if(m.bitmap){
    pic={bitmap:m.bitmap,width:m.w,height:m.h,accelerated:true,boxes:active.motion.boxes};
    C.navigationDepth(pic,source,active.cam,active.lighting.far);
    active.motion.pick?.(pic);
   }else{
    pic=C.canvas(m.w,m.h);
    pic.framePixels=new ImageData(new Uint8ClampedArray(m.pixels,0,m.w*m.h*4),m.w,m.h);
    pic.getContext('2d',{willReadFrequently:true}).putImageData(pic.framePixels,0,0);
    pic.depth=new Float32Array(m.pixels,m.w*m.h*4);
   }
   active.resolve(pic);active=null;
   if(queued){const next=queued;queued=null;send(next)}
  }catch(e){disable(e.message)}
 }
 const available=v=>!!worker&&ready===epoch&&source===v&&v.packKey===pack;
 function prepare(v,cam,lighting){
  if(failed||!lighting.atmosphere)return Promise.resolve(false);
  if(available(v))return Promise.resolve(true);
  if(init&&source===v&&v.packKey===pack)return init.promise;
  clear();epoch++;source=v;pack=v.packKey;
  if(typeof Worker!=='function'||typeof OffscreenCanvas!=='function'||!C.navigationFragment||
     v.cells.length>30000000||((navigator.deviceMemory||8)<=2&&v.cells.length>8000000)){
   disable('Unavailable');return Promise.resolve(false);
  }
  let resolve;
  const promise=new Promise(done=>{resolve=done});
  init={promise,resolve,cam,lighting};guard(30000);
  try{
   if(!worker){
    const script='('+gpuWorker.toString()+')('+String(C.cloudTile)+','+String(C.navigationPass)+')';
    const url=URL.createObjectURL(new Blob([script],{type:'text/javascript'}));
    try{worker=new Worker(url)}finally{URL.revokeObjectURL(url)}
    worker.onmessage=receive;
    worker.onerror=e=>{e.preventDefault();disable('GPU worker unavailable')};
    worker.onmessageerror=()=>disable('GPU worker interrupted');
    worker.postMessage({fragment:C.navigationFragment});
   }else upload();
  }catch(e){disable(e.message)}
  return promise;
 }
 function render(v,cam,w,lighting,motion){
  if(!available(v)||!lighting.atmosphere||!lighting.quick||w>1280||w<16)return Promise.resolve(null);
  return new Promise(resolve=>{
   const job={cam,lighting,w,resolve,id:++sequence,motion};
   if(active){queued?.resolve(null);queued=job}else send(job);
  });
 }
 return {prepare,available,render,stop:()=>disable('Stopped'),get reason(){return failed}};
};
// The preference only affects moving frames. Never delay a camera action
// or allocate a second copy of the world while the shader is compiling.
C.navigationPreview=(d,select,refresh)=>{
 const key='athumbnail.viewfinder.graphics';
 let gpu=null,source=null,pack='',ready=false;
 const mode=()=>select.value==='cpu'?'cpu':'auto';
 try{if(localStorage.getItem(key)==='cpu')select.value='cpu'}catch{}
 function update(){
  ready=!!gpu?.available(d.data.world);
  const failed=!!gpu?.reason;
  select.options[0].textContent=ready?'GPU 加速':failed?'自动 · CPU':gpu?'GPU 准备中':'自动加速';
  select.dataset.state=mode()==='cpu'||failed?'cpu':ready?'gpu':'starting';
  select.title=(mode()==='cpu'?'兼容模式，使用处理器预览':failed?'显卡加速不可用，已切换到处理器':ready?'正在使用显卡加速移动预览':'显卡正在后台准备，现在就能用处理器取景')+
   '。停下和导出均使用精绘。';
  d.quality.backend(ready);
 }
 function prepare(world,cam,lighting){
  if(mode()==='cpu'||!lighting.atmosphere)return;
  if(gpu?.reason){if(ready)update();source=null;return}
  if(source===world&&pack===world.packKey)return;
  const task=gpu??=C.navigationGPU();
  source=world;pack=world.packKey;
  task.prepare(world,cam,lighting).then(()=>{
   if(gpu===task&&source===world)update();
  });
  update();
 }
 function stop(){
  gpu?.stop();gpu=source=null;ready=false;
 }
 select.onchange=()=>{
  try{localStorage.setItem(key,mode())}catch{}
  stop();update();
  refresh();
  C.app.$('worldview').focus({preventScroll:true});
 };
 update();
 return {
  prepare,stop,
  get active(){return ready},
  async render(world,cam,width,lighting,motion,request){
   const task=gpu;
   if(ready&&task&&lighting.quick&&lighting.atmosphere){
    const pic=await task.render(world,cam,width,lighting,motion);
    if(pic)return pic;
    if(task!==gpu||source!==world)return null;
    if(task.reason)update();
   }
   // A delayed motion frame (including GPU fallback) must never enter
   // the CPU queue after a newer still. The queue supersedes its last
   // render, so discarding the old frame only at presentation is too late.
   if(request!==undefined&&(world!==d.data.world||request<d.lastStill))return null;
   return d.renderer.render(world,cam,width,lighting,lighting.quick);
  }
 };
};
})();
