/* User-initiated Java skin imports. Only send a player name or a public texture
   hash. Do not send a project, local file, session cookie or referring page. */
(() => {
'use strict';
const C=window.CoverStudio;
const valid=/^[a-zA-Z0-9_]{1,16}$/,normal=s=>s.toLowerCase();
const match=(a,b)=>normal(a)===normal(b);
class MissingPlayer extends Error {}
const missed=()=>new MissingPlayer('查不到这个 Java 版玩家。请检查游戏内的英文名，或上传 PNG。');
const limited=()=>Error('皮肤服务暂时不可用，请稍后重试或上传 PNG。');
const pngURI=s=>typeof s==='string'&&s.length<400000&&s.startsWith('data:image/png;base64,');
C.recentSkins=[];
C.loadRecentSkins=async()=>{
 try{
  const list=await C.skinHistory();
  if(Array.isArray(list))C.recentSkins=list.filter(d=>d&&typeof d.name==='string'&&valid.test(d.name)&&pngURI(d.uri)&&typeof d.slim==='boolean').slice(0,8);
 }catch{/* Storage may be unavailable on file://. Keep the in-memory list. */}
};
C.rememberSkin=(info,slim)=>{
 const next=info?[{name:info.name,uri:info.uri,slim},...C.recentSkins.filter(d=>!match(d.name,info.name))].slice(0,8):[];
 C.recentSkins=next;
 return C.skinHistory(next).then(()=>true,()=>false);
};
// Time out the response body as well as the headers. The caller can cancel the
// whole lookup, whereas a single source timeout advances to the fallback.
async function request(url,signal,limit){
 const ctl=new AbortController(),abort=()=>ctl.abort();
 signal.throwIfAborted();
 signal.addEventListener('abort',abort,{once:true});
 const timer=setTimeout(abort,5200);
 try{
  const r=await fetch(url,{credentials:'omit',referrerPolicy:'no-referrer',redirect:'error',signal:ctl.signal});
  if(Number(r.headers.get('Content-Length'))>limit)throw limited();
  const bytes=new Uint8Array(await r.arrayBuffer());
  if(bytes.length>limit)throw limited();
  return {r,bytes};
 }finally{
  clearTimeout(timer);signal.removeEventListener('abort',abort);
 }
}
const textureId=url=>typeof url==='string'&&/^https?:\/\/textures\.minecraft\.net\/texture\/([a-f0-9]{56,64})$/i.exec(url)?.[1].toLowerCase();
async function profile(name,signal){
 const {r,bytes}=await request('https://playerdb.co/api/player/minecraft/'+encodeURIComponent(name),signal,131072);
 const data=JSON.parse(new TextDecoder().decode(bytes));
 if(data.code==='minecraft.invalid_username'||data.code==='player.not_found')throw missed();
 const p=data.data?.player;
 if(!r.ok||!p||typeof p.username!=='string'||!match(name,p.username))throw limited();
 let skin;
 const encoded=p.properties?.find(v=>v.name==='textures')?.value;
 if(encoded){
  const textures=JSON.parse(atob(encoded));
  if(textures.profileName&&!match(textures.profileName,p.username))throw limited();
  skin=textures.textures?.SKIN;
  if(!skin&&!p.skin_texture)throw new MissingPlayer('这位玩家没有设置自定义皮肤，可以选用下方的原版皮肤。');
 }
 const hash=textureId(skin?.url||p.skin_texture);
 if(!hash)throw limited();
 return {name:p.username,hash,slim:skin?skin.metadata?.model==='slim':undefined};
}
async function skinPNG(url,signal,hash){
 const {r,bytes}=await request(url,signal,262144);
 if(!r.ok||bytes.length<33||![137,80,78,71,13,10,26,10].every((v,i)=>bytes[i]===v))throw limited();
 const view=new DataView(bytes.buffer),w=view.getUint32(16),h=view.getUint32(20);
 if(w!==64||h!==32&&h!==64)throw limited();
 if(hash&&crypto.subtle){
  const sum=new Uint8Array(await crypto.subtle.digest('SHA-256',bytes));
  const hex=Array.from(sum,b=>b.toString(16).padStart(2,'0')).join('');
  if(hex!==hash.padStart(64,'0'))throw limited();
 }
 // Some texture servers return a valid PNG with an octet-stream MIME type.
 const uri=await C.fileString(new Blob([bytes],{type:'image/png'}));
 const image=await C.loadImage(uri);
 if(image.width!==w||image.height!==h)throw limited();
 return uri;
}
function localSkin(name){
 const saved=C.recentSkins.find(d=>match(d.name,name));
 if(saved)return {...saved,source:'本机记录'};
 const preset=C.skinStyles.find(v=>match(v.id,name)||match(v.name,name));
 if(!preset)return;
 const {id,slim}=preset;
 const uri=C.texSrc(preset.base?'entity/player/'+(slim?'slim/':'wide/')+id:'player/'+id);
 if(pngURI(uri))return {uri,slim,name:match(preset.name,name)?preset.name:name,source:'本机预设'};
}
C.lookupPlayerSkin=async(input,signal=new AbortController().signal,report=()=>{})=>{
 const name=String(input).trim().replace(/^@/,'');
 if(!valid.test(name))throw Error('请输入 1 到 16 位 Java 版玩家名，仅限英文字母、数字和下划线。');
 const local=localSkin(name);
 signal.throwIfAborted();
 if(navigator.onLine===false){
  if(local)return local;
  throw Error('当前离线，没有这位玩家的本机皮肤。联网重试或上传 PNG。');
 }
 let info;
 try{
  report('正在核对 Java 版玩家名…');
  info=await profile(name,signal);
  report('正在下载 '+info.name+' 的皮肤…');
  const uri=await skinPNG('https://textures.minecraft.net/texture/'+info.hash,signal,info.hash);
  return {...info,uri,source:'Minecraft'};
 }catch(e){
  signal.throwIfAborted();
  if(e instanceof MissingPlayer)throw e;
 }
 // This service returns 404 for an unknown name, unlike image endpoints
 // that generate a generic skin for any string.
 try{
  report('正在从备用来源获取皮肤…');
  const uri=await skinPNG('https://vzge.me/skin/'+encodeURIComponent(info?.name||name),signal,info?.hash);
  return {uri,name:info?.name||name,slim:info?.slim,source:'Visage'};
 }catch{
  signal.throwIfAborted();
  if(local)return local;
  throw Error('皮肤下载失败，原皮肤已保留。请检查网络后重试，或上传 PNG。');
 }
};
C.playerSkin=async name=>C.registerImage((await C.lookupPlayerSkin(name)).uri,'skin');
})();
