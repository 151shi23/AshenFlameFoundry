// Explorer hands the native host a file. The web editor only gets a single-use
// opaque ticket, never a filename, Windows path or generic local file reader.
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,btn,note,section,line}=A;
const bridge=location.origin==='https://editor.athumbnail.invalid'&&window.chrome?.webview;
if(!bridge?.postMessage||!bridge?.addEventListener)return;
// Windows knows how much physical RAM was actually free at launch. Keep
// settings out of .athumb files so someone else's project can't opt us in.
const speedKey='athumbnail.desktop.acceleration';
const tier=[1,2,3].includes(window.athRenderTier)?window.athRenderTier:0;
const cores=navigator.hardwareConcurrency||4;
let enabled=true;
try{enabled=localStorage.getItem(speedKey)!=='off'}catch{}
const slots=cores<4?1:cores<6?2:cores<10?3:4;
const ceiling=Math.max(slots,Math.min([4,4,6,8][tier],Math.floor(cores/2)));
const budget=Object.freeze({
 lanes:ceiling,worldMiB:[0,156,280,456][tier],cacheMiB:[0,24,80,144][tier],
 actorPixels:[10500000,10500000,15500000,21000000][tier],
 castLanes:Math.min(ceiling,Math.floor(cores/2)||1),
 share:!!tier&&window.crossOriginIsolated&&typeof SharedArrayBuffer==='function'
});
const acceleration={
 get active(){return enabled},
 get plan(){return enabled?budget:null},
 set(value){
  enabled=!!value;
  try{localStorage.setItem(speedKey,enabled?'on':'off')}catch{}
 }
};
const send=value=>bridge.postMessage(value);
const states={
 ready:'已注册 .athumb 工程。桌面快捷方式会打开本机安装的最新版。要找回删掉的桌面快捷方式，点「重新创建」。',
 partial:'没有完成桌面设置。请检查桌面和用户文件夹的写入权限，或检查是否有同名文件，然后重试。',
 off:'已停止自动创建快捷方式和注册打开方式。工程与本机草稿仍然保留。',
 newer:'本机的桌面快捷方式指向更新版本。请使用新版更改设置。',
 portable:'当前以便携模式运行，桌面快捷方式和 .athumb 打开方式保持不变。请从「工程」打开文件。'
};
let state='',running=false;
const queue=[],pending=new Set();
function options(){
 const available=state!=='portable'&&state!=='newer';
 A.modal('桌面与打开方式',
  section('桌面快捷方式')+(state==='portable'?'':note('首次启动会在当前用户的程序文件夹保留 AThumbNail 副本。以后可从桌面启动，更新时快捷方式会指向新版。'))+
  '<div id="desktop-state" role="status">'+note(states[state]||'正在读取本机设置…')+'</div>'+
  (available?line(btn('desktop-repair','重新创建','redo'),btn('desktop-remove','移除快捷方式和关联')):'')+
  section('双击打开 .athumb')+note('若 Windows 询问打开方式，请选 AThumbNail 并选择「始终」。也可以在系统的默认应用中搜索 .athumb。不会更改图片、ZIP 或 JSON 文件的打开方式。'),
  btn('project','返回工程')+'<span class="fill"></span>'+(available&&state!=='off'?btn('desktop-defaults','Windows 默认应用','','','primary'):btn('close','完成')),498);
}
A.desktopActions={
 desktop:options,
 'desktop-repair':()=>send('desktop:repair'),
 'desktop-remove':()=>send('desktop:remove'),
 'desktop-defaults':()=>send('desktop:defaults')
};
async function read(id){
 try{
  const res=await fetch('/local/project/'+id,{headers:{'X-AThumbNail-Local':'project'},cache:'no-store',redirect:'error',credentials:'omit'});
  if(res.status===413)throw Error('单个工程不能超过 145 MB');
  if(!res.ok)throw Error('无法打开 .athumb 文件，请确认文件仍在本机且可读取。');
  return await A.parseProjectFile(await res.blob());
 }finally{send('project:done:'+id)}
}
async function openQueued(){
 if(running)return;
 running=true;
 try{
  while(queue.length){
   // Never discard a world capture, an export or the contents of an open dialog.
   while(!A.canOpenProject())await new Promise(done=>setTimeout(done,140));
   const token=queue.shift();
   try{
    A.finishEdit();
    A.busy('读取工程…');
    const data=await read(token);
    const before=C.serialise(A.s,true,A.originalPack||C.pack);
    await A.openSavedScene(data);
    A.previous=before;
    if(!A.space&&A.s.background.view?.workspace!=='3d')A.toast('已打开「'+A.s.name+'」，按 Ctrl+Z 可回到上一张封面。');
   }catch(error){A.warn(error)}
   finally{pending.delete(token);A.busy('')}
  }
 }finally{running=false}
}
bridge.addEventListener('message',e=>{
 if(typeof e.data!=='string')return;
 const status=/^desktop:state:(ready|partial|off|newer|portable)$/.exec(e.data);
 if(status){
  state=status[1];
  if($('desktop-state'))options();
  else if(state==='partial')A.toast('桌面设置未完成，可在「工程 → 桌面与打开方式」中重试。',true);
  return;
 }
 const match=/^project:open:([0-9a-f]{32})$/.exec(e.data);
 if(!match||pending.has(match[1])||pending.size>=8)return;
 pending.add(match[1]);queue.push(match[1]);openQueued();
});
A.desktop={
 acceleration,
 setLanguage:v=>send('desktop:language:'+(v==='en'?'en':'zh-CN')),
 managed:()=>state==='ready',
 initial:async()=>{
  const match=/^#open-([0-9a-f]{32})$/.exec(location.hash);
  if(!match)return null;
  try{return await read(match[1])}
  finally{history.replaceState(null,'',location.pathname)}
 },
 ready:()=>send('desktop:ready')
};
})();
