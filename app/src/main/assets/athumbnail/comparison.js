/* Original comparisons are opt-in and are never drawn to the export surface.
   An offline library is accepted only when the image hashes match the sources. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,btn,esc,note,section}=A;
let local=null,url='',epoch=0;
const getLocal=async()=>local||=await C.offlineOriginals().catch(()=>null)||{};
A.localProof=async id=>C.linkedOriginal?.(id)||(await getLocal())[id];
const idFrom=f=>f.split(/[\\/]/).pop().match(/^([A-Z]{1,3}\d{3})(?:_[\w-]{11})?\.jpe?g$/i)?.[1]?.toUpperCase();
const allowed=f=>Object.hasOwn(C.originalHashes,idFrom(f));
async function take(files){
 const found=new Map();
 for(const file of files){
  if(/\.zip$/i.test(file.name)){
   if(file.size>400*1024*1024)throw Error('请选择不超过 400 MB 的原图包');
   for(const d of await C.zipEntries(file,allowed))found.set(idFrom(d.name),d.read);
  }else if(allowed(file.name)&&file.size<=2*1024*1024)found.set(idFrom(file.name),async()=>new Uint8Array(await file.arrayBuffer()));
 }
 const verified={};
 for(const [id,read] of found){
  const bytes=await read();if(bytes.length>2*1024*1024)continue;
  const hash=await crypto.subtle.digest('SHA-256',bytes);
  if(Array.from(new Uint8Array(hash),v=>v.toString(16).padStart(2,'0')).join('')!==C.originalHashes[id])continue;
  verified[id]=new Blob([bytes],{type:'image/jpeg'});
 }
 if(!Object.keys(verified).length)throw Error('没有找到编号和校验值都匹配的原封面。可以选择配套 ZIP，或选择按编号命名的原图 JPG。');
 const merged={...await getLocal(),...verified};
 await C.offlineOriginals(merged);local=merged;
 A.close();A.toast('已核对并保存 '+Object.keys(verified).length+' 张原图，可离线对照');
}
C.importReferences=take;
function showSource(){
 const ref=C.referenceFor(A.s);if(!ref)return;
 A.modal('原视频与构图 · '+ref.id,
  '<div class="ref-intro"><span>'+esc(ref.group)+' · '+esc(ref.creator)+'</span><strong>'+esc(ref.title)+'</strong>'+
  '<a class="external" href="'+esc(ref.url)+'" target="_blank" rel="noopener noreferrer">打开 YouTube 原视频 ↗</a></div>'+
  section('拆分方式')+note(ref.reason)+note('模板里的皮肤、装备和被遮挡的背景有重建差异。原图仅在对比时显示，不会出现在导出图片里。')+
  section('离线对照')+'<p id="ref-count" class="caption">正在查看本机原图库…</p>'+
  note('可以导入按编号保存的 JPG 或原图 ZIP。仅保存校验一致的图片，不会上传。没有离线图片时，点击原封面会从 YouTube 加载。'),
  btn('forget-refs','清除本机原图','','','flat')+'<span class="fill"></span>'+btn('import-refs','导入原图','folder')+btn('close','完成','','','primary'),503);
 getLocal().then(data=>{
  const field=$('ref-count');
  if(field)field.textContent='已保存 '+Object.keys(data).length+' / '+Object.keys(C.originalHashes).length+' 张'+(data[ref.id]?'，当前模板可离线对照。':'，本机暂时没有这张原图。');
 });
}
A.referenceActions={
 source:showSource,
 'import-refs':()=>A.pick('.jpg,.jpeg,.zip',take,{multiple:true}),
 'forget-refs':async()=>{
  await C.offlineOriginals({});local={};showSource();A.toast('本机对照图库已清空，工程文件保留');
 }
};
A.cancelComparison=()=>{
 epoch++;const image=$('original');
 image.removeAttribute('src');if(url){URL.revokeObjectURL(url);url=''}
};
A.showOriginal=async()=>{
 A.cancelComparison();
 const ref=C.referenceFor(A.s),ticket=epoch;if(!ref)return false;
 const data=await getLocal();if(ticket!==epoch||A.s.ref!==ref.id)return false;
 const localSource=C.linkedOriginal?.(ref.id)||data[ref.id];
 let timeout;
 try{
  const img=new Image();img.referrerPolicy='no-referrer';
  if(localSource)url=URL.createObjectURL(localSource);
  img.src=url||ref.photo;
  await Promise.race([img.decode(),new Promise((_,fail)=>{timeout=setTimeout(fail,8000)})]);
  if(ticket!==epoch||A.s.ref!==ref.id)return false;
  if(img.naturalWidth<480||Math.abs(img.naturalWidth/img.naturalHeight-16/9)>.08)throw Error('原图尺寸异常');
  $('original').src=img.src;$('original').alt=ref.creator+' · '+ref.title;
  return true;
 }catch{
  if(ticket===epoch&&A.s.ref===ref.id){
   if(!$('modal').open)showSource();
   A.warn('原图暂时无法载入。可以打开原视频，或导入本地原图库。');
  }
  return false;
 }finally{clearTimeout(timeout)}
};
})();
