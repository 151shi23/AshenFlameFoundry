/* User-initiated updates. The managed Windows app fetches a fixed release
   into its own install folder. Portable and web editions use Save As. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,btn,note,esc,section}=A;
C.version='0.6.13';
C.windowsRevision=0;
const channel='https://amosgame.com/athumbnail/';
const repo='https://github.com/Goatamos-oss/AThumbNail';
const releases=repo+'/releases/latest';
const api='https://api.github.com/repos/Goatamos-oss/AThumbNail/releases/latest';
const version=/^(?:0|[1-9]\d{0,5})(?:\.(?:0|[1-9]\d{0,5})){2}$/;
const fileName=v=>'AThumbNail-'+v+'-win-x64.exe';
const MiB=n=>(n/1048576).toFixed(1)+' MB';
const maxSize=240*1024*1024;
function compare(a,b){
 if(typeof a!=='string'||typeof b!=='string'||!version.test(a)||!version.test(b))throw Error('版本信息不完整');
 const x=a.split('.'),y=b.split('.');
 for(let i=0;i<3;i++)if(+x[i]!==+y[i])return Math.sign(+x[i]-y[i]);
 return 0;
}
function newerBuild(v,revision=0){
 if(!Number.isInteger(revision)||revision<0||revision>65534)throw Error('修订号无效');
 return compare(v,C.version)>0||v===C.version&&revision>C.windowsRevision;
}
function manifest(info,from='website'){
 const gh=from==='github';
 if(gh?info?.draft||info?.prerelease||!String(info?.tag_name||'').startsWith('v'):info?.project!=='AThumbNail')throw Error('发布清单不属于此项目');
 const v=gh?info.tag_name.slice(1):info.version;
 const revision=gh?0:info.windows?.revision??0,newer=newerBuild(v,revision);
 const file=fileName(v),asset=gh?info.assets?.find(a=>a.name===file):info.windows;
 const bytes=gh?asset?.size:asset?.bytes;
 const sha256=(gh?String(asset?.digest||'').replace(/^sha256:/,''):String(asset?.sha256||'')).toLowerCase();
 if((!gh&&asset?.file!==file)||!Number.isSafeInteger(bytes)||bytes<1||bytes>maxSize||!/^[a-f0-9]{64}$/.test(sha256))throw Error('缺少有效的 Windows 版本或校验值');
 let notes=String(gh?info.body||'':info.notes||'').trim();
 // GitHub returns the full Markdown changelog. Use the summary paragraph
 // in the compact dialog, just like the website's release.json.
 if(gh)notes=notes.replace(/^#[^\r\n]*\r?\n+/,'').split(/\r?\n\s*\r?\n/)[0].trim();
 return {file,bytes,sha256,version:v,revision,newer,from,notes:notes.slice(0,700)};
}
async function read(url,signal,limit,onBytes,redirect='error'){
 const response=await fetch(url,{signal,cache:'no-store',credentials:'omit',referrerPolicy:'no-referrer',redirect});
 if(!response.ok||!response.body)throw Error('下载服务暂时不可用');
 if(response.redirected){
  const end=new URL(response.url);
  if(end.protocol!=='https:'||!['release-assets.githubusercontent.com','objects.githubusercontent.com'].includes(end.hostname))throw Error('下载地址异常');
 }
 if(Number(response.headers.get('content-length'))>limit){await response.body.cancel();throw Error('文件长度超出发布记录')}
 const reader=response.body.getReader(),parts=[];let total=0;
 try{
  for(;;){
   const {value,done}=await reader.read();if(done)break;
   total+=value.length;
   if(total>limit){await reader.cancel();throw Error('文件长度超出发布记录')}
   parts.push(value);onBytes?.(total);
  }
 }finally{reader.releaseLock()}
 return new Blob(parts);
}
function updateBridge(){
 return location.origin==='https://editor.athumbnail.invalid'&&window.chrome?.webview;
}
// Public API calls can exhaust an anonymous network quota. The desktop
// host can also read the release record attached to the latest public tag.
// The host checks the redirect path and the editor verifies the tag again.
async function githubRecord(signal){
 const bridge=updateBridge();
 if(!bridge?.postMessage)return null;
 const id=crypto.randomUUID().replaceAll('-','');
 const cancel=()=>bridge.postMessage('update:cancel:'+id);
 signal.throwIfAborted();
 signal.addEventListener('abort',cancel,{once:true});
 try{
  const res=await fetch('/local/update/'+id+'/latest',{
   method:'GET',headers:{'X-AThumbNail-Local':'update'},signal,cache:'no-store',redirect:'error',credentials:'omit',referrerPolicy:'no-referrer'
  });
  const size=Number(res.headers.get('content-length')),tag=res.headers.get('x-athumbnail-version');
  if(!res.ok||!Number.isInteger(size)||size<1||size>32768||!version.test(tag))throw Error('发布清单异常');
  const data=await res.blob();
  if(data.size!==size)throw Error('发布清单不完整');
  const info=manifest(JSON.parse(await data.text()));
  if(tag!==info.version)throw Error('发布清单与标签不一致');
  return {...info,from:'github'};
 }finally{signal.removeEventListener('abort',cancel)}
}
async function lookup(signal){
 // During a rollout the mirror may be exactly the installed version while
 // GitHub already has a newer build. Query both and compare only valid data.
 async function check(from,url){
  signal.throwIfAborted();
  const ctrl=new AbortController(),stop=()=>ctrl.abort();
  signal.addEventListener('abort',stop,{once:true});
  const timeout=setTimeout(stop,7500);
  try{
   if(from==='record')return await githubRecord(ctrl.signal);
   const data=await read(url,ctrl.signal,1024*1024);
   return manifest(JSON.parse(await data.text()),from);
  }catch(error){
   if(signal.aborted)throw error;
   return null;
  }finally{clearTimeout(timeout);signal.removeEventListener('abort',stop)}
 }
 const [site,gh]=await Promise.all([check('website',channel+'release.json'),
  check('github',api).then(info=>info||check('record'))]);
 signal.throwIfAborted();
 if(site&&gh){
  const diff=compare(gh.version,site.version);
  if(compare(gh.version,C.version)<0&&compare(site.version,C.version)<0)throw Error('两个更新源均早于当前版本，请稍后重试。');
  if(diff)return diff>0?gh:site;
  if(gh.bytes!==site.bytes||gh.sha256!==site.sha256)throw Error('官网和 GitHub 的同版校验值不一致。请稍后重试。');
  return {...site,backup:true};
 }
 // The public tag alone cannot distinguish a rebuild of the same release.
 if(!site&&gh?.version===C.version&&!gh.revision){
  const record=await check('record');
  if(record?.version===gh.version&&record.sha256===gh.sha256&&record.bytes===gh.bytes)return {...record,single:true};
 }
 const info=site||gh;
 if(info&&compare(info.version,C.version)>=0)return {...info,single:true};
 throw Error('无法取得可信的新版本信息。检查网络连接后重试，也可以打开 GitHub 发布页。');
}
async function transfer(info,signal,onBytes,installFrom=''){
 const bridge=updateBridge();
 if(!bridge?.postMessage||!bridge?.addEventListener){
  if(installFrom)throw Error('当前环境不支持直接更新。');
  return read(repo+'/releases/download/v'+info.version+'/'+info.file,signal,info.bytes,onBytes,'follow');
 }
 const id=crypto.randomUUID().replaceAll('-',''),prefix='update:bytes:'+id+':';
 const onProgress=e=>{
  if(typeof e.data!=='string'||!e.data.startsWith(prefix)||signal.aborted)return;
  const n=Number(e.data.slice(prefix.length));
  if(Number.isSafeInteger(n)&&n>=0&&n<=info.bytes)onBytes?.(n);
 };
 const cancel=()=>bridge.postMessage('update:cancel:'+id);
 signal.throwIfAborted();
 bridge.addEventListener('message',onProgress);
 signal.addEventListener('abort',cancel,{once:true});
 try{
  const path=(installFrom?'install/'+installFrom+'/':'')+info.version+'/'+info.bytes+(installFrom?'/'+info.sha256:'');
  const res=await fetch('/local/update/'+id+'/'+path,{
   method:installFrom?'POST':'GET',headers:{'X-AThumbNail-Local':'update'},signal,cache:'no-store',redirect:'error',credentials:'omit',referrerPolicy:'no-referrer'
  });
  if(installFrom){
   if(res.status===204)return;
   if(res.status===422)throw Error('校验失败或安装包版本不匹配。');
   if(res.status===502&&installFrom==='website'&&info.backup){
    signal.throwIfAborted();onBytes?.(0);
    return transfer(info,signal,onBytes,'github');
   }
   throw Error(res.status===502?'下载未完成。':'无法更新桌面版，请检查安装目录或另存新版。');
  }
  if(!res.ok||Number(res.headers.get('content-length'))!==info.bytes)throw Error('GitHub 下载未完成。');
  return await res.blob();
 }finally{
  signal.removeEventListener('abort',cancel);
  bridge.removeEventListener?.('message',onProgress);
 }
}
function validate(info){
 if(!info?.newer||!newerBuild(info.version,info.revision)||info.file!==fileName(info.version)||!['website','github'].includes(info.from)||
    !Number.isSafeInteger(info.bytes)||info.bytes<1||info.bytes>maxSize||!/^[a-f0-9]{64}$/.test(info.sha256))throw Error('请重新检查版本');
}
async function binary(info,signal,onBytes){
 validate(info);
 signal.throwIfAborted();
 let blob;
 if(info.from==='github')blob=await transfer(info,signal,onBytes);
 else{
  try{blob=await read(channel+'downloads/'+info.file,signal,info.bytes,onBytes)}
  catch(e){
   if(!info.backup||signal.aborted)throw e;
   onBytes?.(0);
   blob=await transfer(info,signal,onBytes);
  }
 }
 signal.throwIfAborted();
 if(blob.size!==info.bytes)throw Error('下载不完整，已停止保存。');
 const digest=await crypto.subtle.digest('SHA-256',await blob.arrayBuffer());
 const hash=Array.from(new Uint8Array(digest),v=>v.toString(16).padStart(2,'0')).join('');
 if(hash!==info.sha256)throw Error('SHA-256 校验失败，文件没有保存。请稍后重试。');
 signal.throwIfAborted();
 return blob.slice(0,blob.size,'application/octet-stream');
}
const link=(url,s)=>'<a class="external" target="_blank" rel="noopener noreferrer" href="'+esc(url)+'">'+esc(s)+' ↗</a>';
const foot=()=>link(releases,'GitHub 发布页')+'<span class="fill"></span>'+btn('close','关闭');
const head=()=>'<div class="update-lead"><img alt="" src="icon.svg"><div><b>AThumbNail</b><p>当前版本 v'+C.version+'　·　Windows x64　·　免费测试版</p></div></div>';
let active=null,available=null,installed=null;
function start(){
 active?.abort();const ctrl=new AbortController();active=ctrl;
 $('modal').addEventListener('close',()=>ctrl.abort(),{once:true});
 return ctrl;
}
function installedDialog(){
 const canRestart=!A.space;
 A.modal('已更新至 v'+installed.version,head()+note('桌面快捷方式已指向新版。'+(canRestart?'重启后生效，当前草稿会自动保存。':'请先完成 3D 布景，再重启软件。')),
  btn('close',canRestart?'稍后重启':'继续编辑')+(canRestart?btn('restart-update','保存草稿并重启','redo','','primary'):''),491);
}
function restart(){
 if(!installed||A.space)return;
 A.close();updateBridge().postMessage('update:restart');
}
async function update(){
 if(installed)return installedDialog();
 const ctrl=start();available=null;
 A.modal('检查更新',head()+note('正在获取 AThumbNail 的版本信息…'),btn('close','取消'),491);
 try{
  const info=await lookup(ctrl.signal);if(ctrl.signal.aborted)return;
  if(!info.newer){
   A.modal('已是最新版本',head()+note(info.single?'已连接'+(info.from==='github'?' GitHub':'官网')+'，未发现新版本。另一个更新源暂时不可用。':'当前没有需要下载的新版本。'),foot(),491);return;
  }
  available=info;
  const managed=A.desktop?.managed();
  A.modal('发现 v'+info.version+(info.version===C.version?' 修订版':''),head()+section('更新内容')+'<p class="release-notes">'+esc(info.notes||'版本说明见 GitHub 发布页。')+'</p>'+
   note('下载来源为'+(info.from==='github'?' GitHub':'官网')+'。'+(managed?
    '校验通过后替换桌面快捷方式指向的旧版，工程和草稿保留。可以稍后重启。':'校验通过后选择保存位置，退出旧版再打开新文件。')),
   foot()+btn('download-update',(managed?'下载并更新':'下载新版')+' · '+MiB(info.bytes),'download','','primary'),522);
 }catch(e){
  if(!ctrl.signal.aborted)A.modal('未能检查更新',head()+note(e.message),foot()+btn('update','重试','redo','','primary'),491);
 }
}
async function download(saveAs=false){
 if(!available||installed)return;
 const info=available,ctrl=start(),managed=!saveAs&&A.desktop?.managed();
 A.modal('下载 v'+info.version,head()+'<progress id="update-progress" max="100" value="0"></progress><p class="caption" id="update-status">正在连接下载服务…</p>',btn('close','取消下载'),491);
 const timeout=setTimeout(()=>ctrl.abort('timeout'),240000);
 try{
  const progress=n=>{
   if(ctrl.signal.aborted)return;
   $('update-progress').value=100*n/info.bytes;$('update-status').textContent=n===0?'正在切换到 GitHub…':n===info.bytes?'正在校验 SHA-256…':MiB(n)+' / '+MiB(info.bytes);
  };
  if(managed){
   validate(info);
   await transfer(info,ctrl.signal,progress,info.from);
   installed=info;available=null;
   if(!ctrl.signal.aborted)installedDialog();
   return;
  }
  const result=await binary(info,ctrl.signal,progress);
  if(ctrl.signal.aborted)return;
  C.download(result,info.file);
  A.modal('校验通过',head()+note('已请求保存 '+info.file+'。保存完成后请先保存工程，再关闭旧版本并打开新文件。')+
   '<code class="digest">'+esc(info.sha256)+'</code>',btn('close','完成','','','primary'),491);
 }catch(e){
  if(ctrl.signal.aborted&&ctrl.signal.reason!=='timeout')return;
  const msg=ctrl.signal.reason==='timeout'?'下载超时。':e instanceof TypeError?'网络连接失败。':e.message;
  A.modal('未能下载更新',head()+note(msg+' 你可以在 GitHub 发布页手动下载。'),foot()+(managed?btn('save-update','另存新版'):'')+btn('download-update','重新下载','redo','','primary'),535);
 }finally{clearTimeout(timeout)}
}
function credits(){
 const data=C.referenceFor(A.s);
 const attribution=data?section('当前模板 · '+data.id)+'<p>'+link(data.url,data.creator+' · '+data.title)+'</p>'+note(data.reason):'';
 const buildings=C.buildings.map(v=>'<li>'+link(v.url,v.name)+'　'+esc(v.author||v.source)+'</li>').join('');
 A.modal('关于与素材来源',head()+attribution+
  section('软件与图像')+note('编辑器代码使用 MIT 许可。内置角色使用 Vanilla 默认皮肤和已核对的 Java 账号快照，可以用玩家名或 PNG 替换。50 个构图来源列在项目文档中，部分背景经生成式去除人物和补画。作者的原作及参考素材保留原有权利，商用前请确认所用素材的授权。')+
  '<p>'+link(repo,'项目源码')+'　'+link(repo+'/blob/main/docs/REFERENCES.md','50 张原封面索引')+'</p>'+
  section('建筑蓝图 · CC0')+'<ul class="credit-grid">'+buildings+'</ul>'+
  section('基础材质、组件与隐私')+note('首次获取 Vanilla 贴图时从 Mojang 读取，已校验的材质与账号皮肤缓存在本机。内置 fflate 用于解压，桌面版使用 Microsoft WebView2。导入的存档和皮肤文件在本机处理。按玩家名查找、看原封面和检查更新需要联网。')+
  '<p>'+link(repo+'/blob/main/THIRD_PARTY.md','材质与组件许可')+'</p>'+note('非官方 Minecraft 项目，与 Mojang 或 Microsoft 无关联。'),
  link(channel,'Amosgame')+'<span class="fill"></span>'+btn('update','检查更新','redo')+btn('close','完成','','','primary'),595);
}
C.updates={compare,manifest,lookup,binary};
A.updateActions={update,credits,'download-update':()=>download(),'save-update':()=>download(true),'restart-update':restart};
})();
