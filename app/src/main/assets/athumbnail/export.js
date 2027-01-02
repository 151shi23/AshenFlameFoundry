/* Quality-limited single images and sequential, local multi-scene export. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,btn,note}=A;
const extensions={png:'png',jpeg:'jpg',webp:'webp'};
A.outputSettings=()=>`
 <label class="ctrl"><span>分辨率</span><select id="out-width" aria-label="分辨率">
  <option value="1280">1280 × 720</option><option value="1920" selected>1920 × 1080</option>
  <option value="2560">2560 × 1440</option><option value="3413">3413 × 1920</option><option value="3840">3840 × 2160</option>
 </select></label>
 <label class="ctrl"><span>文件格式</span><select id="out-format" aria-label="图片格式">
  <option value="png">PNG · 无损</option><option value="jpeg">JPG · 较小</option><option value="webp">WebP · 较小</option>
 </select></label>
 <label class="ctrl" hidden><span>每张大小上限</span><select id="out-cap" aria-label="每张大小上限">
  <option value="0">不限 · 高画质</option><option value="500000">500 KB</option><option value="1000000">1 MB</option>
  <option value="2000000">2 MB</option><option value="4000000">4 MB</option>
 </select></label>`;
A.syncOutput=(allow=true,label=false)=>{
 const format=$('out-format');
 if(!allow){
  if(!format.disabled)format.dataset.previous=format.value;
  format.value='png';
 }else if(format.disabled)format.value=format.dataset.previous||'png';
 format.disabled=!allow;
 $('out-width').parentElement.hidden=label;
 $('out-cap').parentElement.hidden=!allow||format.value==='png';
};
A.readOutput=()=>{
 const format=$('out-format').value;
 return {format,ext:extensions[format],limit:format==='png'?0:+$('out-cap').value,width:+$('out-width').value};
};
C.outputSize=bytes=>bytes>=1e6?(bytes/1e6).toFixed(2)+' MB':Math.ceil(bytes/1000)+' KB';
C.encodeExport=async(canvas,{format,limit},cancelled=()=>false)=>{
 if(!Object.hasOwn(extensions,format))throw Error('不支持的图片格式');
 const mime='image/'+format;
 const encode=async quality=>{
  if(cancelled())throw new DOMException('已停止导出','AbortError');
  const blob=await C.toBlob(canvas,mime,quality);
  if(blob.type!==mime)throw Error('当前环境无法导出这种格式，请改用 PNG 或 JPG');
  return blob;
 };
 const best=await encode(.96);
 if(!limit||best.size<=limit||format==='png')return best;
 // Search quality only. Never silently downsize a user's chosen resolution.
 let lo=.01,hi=.96,within=await encode(lo);
 if(within.size>limit)throw Error('当前分辨率下无法压到 '+C.outputSize(limit)+' 以内。请降低分辨率或提高大小上限。');
 for(let i=0;i<7;i++){
  const quality=(lo+hi)/2,b=await encode(quality);
  if(b.size<=limit){lo=quality;within=b}else hi=quality;
 }
 return within;
};
async function batchSettings(){
 const source=$('variant-list'),items=await C.variantIndex();
 if(!source?.isConnected)return;
 if(!items.length)throw Error('请先保存一份方案');
 const tiles=items.map(({id,poster,name})=>`<label><input type="checkbox" value="${esc(id)}" checked>
   <img src="${esc(poster)}" alt=""><span class="cut">${esc(name)}</span></label>`).join('');
 A.modal('批量导出封面',`<div class="row"><b id="batch-count"></b><span class="fill"></span>${btn('batch-all','全选')}${btn('batch-none','清空选择')}</div>
  <div id="batch-list" class="scroll">${tiles}</div>`+A.outputSettings()+
  note('用保存时的材质和设置逐张渲染，只把勾选的成片放进一个 ZIP。选择 JPG 或 WebP 可以限制每张图片的大小。'),
  btn('variants','返回方案','back')+'<span class="fill"></span>'+btn('batch-render','导出 ZIP','download','','primary'),570);
 $('out-format').onchange=()=>A.syncOutput();
 $('batch-list').onchange=count;count();
}
const selected=()=>Array.from(document.querySelectorAll('#batch-list input:checked'),el=>el.value);
function count(){
 const n=selected().length;
 $('batch-count').textContent='已选择 '+n+' 份方案';
 $('modal-actions').querySelector('[data-action="batch-render"]').disabled=!n;
}
function selectAll(on){
 for(const el of $('batch-list').querySelectorAll('input'))el.checked=on;
 count();
}
// PNG, JPEG and WebP streams are already compressed. ZipPassThrough keeps
// only the encoded chunks after each canvas is released.
async function archive(ids,settings,progress,cancelled,signal){
 const chunks=[];let failed,done=false,bytes=0;
 const zip=new fflate.Zip((err,data,last)=>{
  if(err){failed=err;return}
  chunks.push(data);bytes+=data.length;done=last;
 });
 const check=()=>{
  if(cancelled())throw new DOMException('已停止导出','AbortError');
  if(failed)throw failed;
 };
 try{
  for(const [index,id] of ids.entries()){
   check();
   const item=await C.getVariant(id);
   if(!item)throw Error('有一份方案已被删除，请重新选择');
   const name=C.filename(item.scene.project.name).slice(0,46);
   progress(index,name);await new Promise(resolve=>setTimeout(resolve,20));check();
   const state=await C.restore(item.scene);
   let canvas;
   try{
    const missing=C.missingModels(state,'cover');
    if(missing.length)throw Error('「'+name+'」缺少 '+missing.map(C.modelName).join('、')+'，请载入资源包或取消勾选这份方案。');
    const bg=await C.loadBackdrop(state);
    check();
    canvas=await C.exportAsync(state,bg,settings.width,'cover',check,signal);
    const blob=await C.encodeExport(C.platformCrop(canvas,state),settings,cancelled);
    check();
    if(bytes+blob.size>256*1024*1024)throw Error('这组图片超过 256 MiB，请减少勾选数量或改用 JPG');
    const tag=String(index+1).padStart(2,'0');
    const entry=new fflate.ZipPassThrough(tag+'-'+name+'-'+settings.width+'.'+settings.ext);
    zip.add(entry);entry.push(new Uint8Array(await blob.arrayBuffer()),true);
   }finally{
    if(canvas)canvas.width=canvas.height=1;
    C.releaseDetached(state);
   }
  }
  check();zip.end();check();
  if(!done)throw Error('打包没有完成，请重试');
  return new Blob(chunks,{type:'application/zip'});
 }finally{if(!done)zip.terminate()}
}
async function renderBatch(){
 if(A.originalPack)return;
 const ids=selected(),out=A.readOutput();
 if(!ids.length)return;
 const pack=A.originalPack=C.pack;
 A.modal('正在逐张渲染','<p class="cut" id="batch-status" role="status">准备素材…</p><progress id="batch-progress" max="'+ids.length+'" value="0"></progress>',btn('close','停止导出'));
 const bar=$('batch-progress'),task=new AbortController(),cancelled=()=>!bar.isConnected;
 $('modal').addEventListener('close',()=>{if(cancelled())task.abort()},{signal:task.signal});
 A.busy('正在导出方案…');
 try{
  const blob=await archive(ids,out,(i,name)=>{
   if(!cancelled()){bar.value=i;$('batch-status').textContent=(i+1)+' / '+ids.length+'　'+name}
  },cancelled,task.signal);
  if(cancelled())return;
  bar.value=ids.length;
  C.download(blob,'AThumbNail-'+ids.length+'张封面-'+out.width+'.zip');
  A.toast('已打包 '+ids.length+' 张封面 · '+C.outputSize(blob.size));
 }catch(e){
  if(e.name==='AbortError')A.toast('已停止，未保存未完成的压缩包');else throw e;
 }finally{
  task.abort();
  try{
   // Rendered variants can select another Java version or a custom atlas.
   // Restore it before allowing edits, even on cancellation and I/O errors.
   if(C.pack!==pack){await C.selectPack(pack.version,pack.custom);A.sceneThumbs.clear();await C.prepareActors(A.s)}
  }finally{
   A.originalPack=null;
   if(!cancelled())A.close();
   A.busy('');A.refresh(true);
  }
 }
}
A.outputActions={'batch-settings':batchSettings,'batch-all':()=>selectAll(true),'batch-none':()=>selectAll(false),'batch-render':renderBatch};
})();
