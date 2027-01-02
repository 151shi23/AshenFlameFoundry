/* A public recipe is a short, typed description, never a project envelope.
   Parse and bound each field before letting a community entry into the editor. */
(()=>{
'use strict';
const C=window.CoverStudio,W=C.workshop={},ff=window.fflate;
const types=W.types={template:'封面模板',pose:'动作',character:'角色',text:'字体与文字',model:'模型',item:'物品',block:'方块',texture:'盔甲材质'};
const check=(x,msg='投稿数据不完整或版本不支持')=>{if(!x)throw Error(msg)};
const clean=W.clean=(s,max=40)=>typeof s==='string'?s.replace(/[<>\u0000-\u001f\u007f\u202a-\u202e\u2066-\u2069]/g,'').trim().slice(0,max):'';
const safe=(obj,k)=>typeof k==='string'&&Object.hasOwn(obj,k);
function guard(x,depth=0){
 if(typeof x==='number')return check(Number.isFinite(x)&&Math.abs(x)<=100000);
 if(typeof x==='string')return check(x.length<=260&&!/[<>\x00-\x08\x0b-\x1f]/.test(x));
 if(x==null||typeof x==='boolean')return;
 check(typeof x==='object'&&depth<=11);
 if(Array.isArray(x))check(x.length<=512);
 for(const [k,v] of Object.entries(x)){
  check(/^[a-zA-Z0-9_-]{1,64}$/.test(k)&&!['__proto__','prototype','constructor','toString','valueOf'].includes(k));
  guard(v,depth+1);
 }
}
function pick(obj,list,nested=''){
 const out={},allowed=new Set(nested.split(' '));
 for(const k of list.split(' ')){
  if(!Object.hasOwn(obj,k)||obj[k]==null)continue;
  check(allowed.has(k)||typeof obj[k]!=='object');
  out[k]=structuredClone(obj[k]);
 }
 return out;
}
const mask=m=>{
 const data=pick(m,'mode enabled invert feather points handles','points handles');
 if(m.parts)data.parts=m.parts.map(s=>pick(s,'points handles','points handles'));
 return data;
};
const lightFields='referenceGrade upperFade lowerFade fill cool bounce occlusion self specular skyReflection shadowMode shadowColor shadow shadowSoft shadowDepth shadowLength contact source lightX lightY lightZ falloff id angle elevation ambient key vignette saturation contrast tint bloom';
const crowdFields='show shape x y bottom top shift tilt lean pitch rows columns size armor secondArmor trim trimColor secondTrim secondTrimColor bank item left carry pose angles mirror skin skins glint glintAmount secondGlintAmount direction visor lowerShade gap depthCurve farScale blockRows blockCols depthGap exposure saturation fade spread perspective sideDepth armorOnly shieldHorizontal shieldTurn shieldGlint shieldBrightness cast shield shieldInk shieldPattern shieldText facing targetX targetY targetId variation seed scatter rankScatter lookUp canvasLocked';
const actorFields='id hurt hurtStrength hurtFrame hurtArmor dying deathFrame deathSide deathRed deathArmor layer2d headOverlay pose angles offsets yaw pitch roll x y size itemScale itemAngle rim outline visible headScale depthBlur trail trailLength trailAngle disperse disperseSide disperseReach keepView facing targetX targetY perspective lensShift rotation mirror rimWidth rimSoft rimWrap rimInner rimColor rimTint rimSide stroke strokeOpacity strokeSoft exposure faceExposure contrast saturation shadow shadowDrop shadowShift autoShadow lane lowerShade visor onPillar canvasLocked';
const labelFields='id uid mobGlow mobLight mobCast bodyPitch mobRoll wingSpread wingLift neckCurl neckPitch tailCurl tailPitch lane x y visible bind flip behind width opacity color angle edge border text bracket bg slant shadow playerName block span depth rise standU standV azimuth tilt convergence brightness blockScale crystalYaw crystalPitch crystalPhase exposure mobLook mobState mobTint mobYaw mobPitch headTurn headNod mobPose mobBones phase depthBlur softShadow harness goggles riders riderSkin riderArmor riderScale behindCrowd eyeLight icon fill rows cols wide lineStep textBorder inventory amount brightBorder slot path style bottom prefix badgeColor sender suffix shine pixelBold nameFont titleFont sideColor lean vanish fringe drop resource solid blockCut modelYaw modelPitch modelRoll canvasLocked';
const fxFields='id uid lane color x y width opacity angle behind amount text anchor bind pair pairAnchor align flip flipY visible distribution particleSize seed';
const validSkin=id=>typeof id==='string'&&C.skinStyles.some(s=>s.id===id);
function layer(src,fx=false){
 check(!src.file,'请先移除本机图片、外部模型或自定义平台贴图。');
 const d=pick(src,fx?fxFields:labelFields,fx?'':'mobBones');
 if(!fx&&src.titleOverlap&&C.byLabel[src.id]?.type==='title')d.titleOverlap=src.titleOverlap;
 if(!fx&&src.id==='first-person'){
  Object.assign(d,pick(src,Object.keys(C.povDefaults).filter(k=>k.startsWith('pov')).join(' ')));
  check(validSkin(d.povSkin)&&C.validPov(d),'第一人称动作投稿请使用内置皮肤。');
  check(C.publicItem(d.resource),'第一人称动作投稿请使用内置手持物品。');
 }
 if(!fx&&C.isParticle(src)){
  const keys=Object.keys(C.particleDefaults(C.particleKey(src))).filter(k=>k.startsWith('particle'));
  Object.assign(d,pick(src,[...keys,'particleX','particleY'].join(' ')));
  check(C.particleValid(d));
 }
 if(!fx&&src.aspect!=null)d.aspect=src.aspect;
 if(!fx&&C.byLabel[src.id]?.type==='game-ui'){
  const u=d.gui=pick(src.gui,'title caption header align size barWidth shadow bag recipeButton gap progress fuel error rename cost');
  u.rows=src.gui.rows.map(r=>pick(r,'text em accent state ink half lock slider value'));
  u.slots=src.gui.slots.map(q=>pick(q,'resource count glint solid'));
 }
 if(d.mobBones)check(Object.hasOwn(C.mobs,d.id)&&C.validMobBones(d.mobBones));
 if(src.mask&&!fx)d.mask=mask(src.mask);
 check(typeof d.id==='string'&&(!d.bind||typeof d.bind==='string')&&(!d.text||typeof d.text==='string'&&d.text.length<=96));
 if(d.resource)check(C.publicItem(d.resource));
 if(d.riderSkin)check(validSkin(d.riderSkin));
 if(d.id==='atlas-model'||d.id==='file')check(false);
 for(const k of ['color','edge','bracket','bottom','badgeColor'])if(d[k]!=null&&d[k]!=='')check(/^#[\da-f]{6}$/i.test(d[k]));
 return d;
}
function recipe(scene,name){
 check(!scene.look,'当前光影来自本机。投稿前请移除外部光影，原包与调色表不会上传。');
 const b=scene.background,army=scene.army;
 check(b&&['plate','empty'].includes(b.kind)&&(!b.ref||safe(C.plateByRef,b.ref)),'投稿模板请先选择内置背景或纯色背景。存档、截图和本地路径不会公开。');
 const bg=pick(b,'kind ref zoom dx dy brightness blur saturation detail night skyColor skyX snow keptFeet color toneMode toneColor toneAmount','keptFeet');
 if(b.kind==='plate')check(safe(C.plateByRef,b.ref));
 if(scene.ref)check(safe(C.templateById,scene.ref)||safe(C.plateByRef,scene.ref),'请选择当前版本中的模板。');
 const s={version:1,renderVersion:4,name,background:bg,ref:scene.ref||'',light:pick(scene.light,lightFields),army:pick(army,crowdFields,'angles offsets skins')};
 if(army.mask)s.army.mask=mask(army.mask);
 if(scene.duel)s.duel=pick(scene.duel,'enabled left right line width center angle tint sparks haze paintBackground cross style');
 if(scene.duel?.dividers)s.duel.dividers=scene.duel.dividers.map(v=>pick(v,'tone line width center angle'));
 check(validSkin(army.skin)&&(!army.skins||army.skins.every(validSkin))&&C.publicItem(army.left)&&C.publicItem(army.item),'人群请使用内置皮肤与物品。');
 check(['tint','none',...Object.keys(C.armors)].includes(army.armor));
 check(scene.actors.length<=32&&scene.labels.length<=120&&scene.fx.length<=24);
 s.actors=scene.actors.map((a,index)=>{
  const look=C.publicCharacter({format:'athumbnail-character',version:1,name:'角色',look:a}).look;
  const obj={...pick(a,actorFields,'angles offsets'),name:'人物 '+(index+1),...look};
  if(a.mask)obj.mask=mask(a.mask);
  return obj;
 });
 s.labels=scene.labels.map(d=>layer(d));
 s.fx=scene.fx.map(d=>layer(d,true));
 check(C.imageReferences(s).size===0,'投稿模板仅限内置资源。');
 guard(s);C.validateScene(s);return s;
}
W.template=recipe;
W.textStyle=d=>{
 const raw=layer(d);
 check(['name','title'].includes(C.byLabel[raw.id]?.type),'请先在画布上选中像素字体或标题。');
 Object.assign(raw,{uid:'letter',x:640,y:330,bind:'',visible:true,behind:false});
 for(const k of ['mask','playerName','canvasLocked','lane','occlusion'])delete raw[k];
 const s=C.template('F001');s.labels=[raw];s.fx=[];C.validateScene(s);return raw;
};
const pngHeader='data:image/png;base64,';
function png(str,type){
 check(typeof str==='string'&&str.length<200000&&str.startsWith(pngHeader)&&/^[A-Za-z0-9+/]+={0,2}$/.test(str.slice(pngHeader.length)),'需要 PNG 贴图，建议先缩小分辨率。');
 const bytes=ff.strToU8(atob(str.slice(pngHeader.length)),true),dv=new DataView(bytes.buffer,bytes.byteOffset,bytes.byteLength);
 check(bytes.length>=45&&dv.getUint32(0)===0x89504e47&&dv.getUint32(4)===0x0d0a1a0a&&dv.getUint32(8)===13&&dv.getUint32(12)===0x49484452,'无效的 PNG 文件。');
 const w=dv.getUint32(16),h=dv.getUint32(20);
 check(w>0&&h>0&&w<=512&&h<=512,'贴图最大为 512 × 512 像素。');
 if(type==='texture')check(w%64===0&&w===2*h,'盔甲需要 64 × 32 或等比例高清贴图。');
 if(type==='block'||type==='item')check(w===h&&w<=128,'方块和物品请用不超过 128 × 128 的正方形 PNG。');
 let end=false;
 for(let i=8;i<=bytes.length-12;){
  const len=dv.getUint32(i),key=dv.getUint32(i+4);
  check(len<=bytes.length-i-12&&key!==0x6163544c&&(i===8||key!==0x49484452),'请选择单帧 PNG。');
  i+=len+12;
  if(key===0x49454e44){end=i===bytes.length;break}
 }
 check(end,'贴图文件不完整。');
 return {png:str,w,h};
}
W.readPng=async(file,type)=>{
 check(file?.size&&file.size<=1024*1024,'选择 1 MB 以内的 PNG 文件。');
 const uri=await C.fileString(file),{w,h}=png(uri,type);
 const im=await C.loadImage(uri),tile=C.readPixels(im);
 check(im.width===w&&im.height===h);
 check(tile.p.some((v,i)=>i%4===3&&v>15),'贴图全透明。');
 // Re-encode pixels locally to discard comments, paths and EXIF metadata.
 return tile.image.toDataURL('image/png');
};
function validate(raw){
 check(raw?.version===1&&safe(types,raw.type)&&clean(raw.name));
 const {type,data}=raw,name=clean(raw.name),desc=clean(raw.desc,120);
 let result;
 if(['template','pose','character','text'].includes(type)){
  guard(data);
  if(type==='pose')result=C.readPose({...data,name});
  if(type==='character')result=C.publicCharacter({...data,name});
  if(type==='template')result=recipe(data,name);
  if(type==='text')result=W.textStyle(data);
 }else{
  result=png(data?.png,type);
  if(type==='model'){guard(data.cuboids);result.cuboids=C.checkGeometry(data.cuboids)}
 }
 return {version:1,type,name,desc,data:result};
}
W.validate=validate;
W.create=(type,name,desc,data)=>{
 // Clean user-local template metadata before checking the public wire format.
 if(type==='template')data=recipe(data,clean(name));
 return validate({version:1,type,name,desc,data});
};

// One bounded line inside a fenced GitHub issue. Never execute data or fetch
// URLs from the post. A checksum catches accidental edits and incomplete pastes.
const max=512*1024,limit=61000;
function sum(bytes){
 let h=2166136261;
 for(const v of bytes)h=Math.imul(h^v,16777619);
 return (h>>>0).toString(16).padStart(8,'0');
}
W.encode=data=>{
 const bytes=ff.strToU8(JSON.stringify(validate(data)));
 check(bytes.length<=max,'投稿内容太大，请减少元素或缩小贴图。');
 const code=btoa(ff.strFromU8(ff.deflateSync(bytes,{level:7}),true)).replaceAll('+','-').replaceAll('/','_').replace(/=+$/,'');
 check(code.length<=limit,'超过 GitHub 的单条上限，请缩小贴图或简化模型。');
 return 'ATW1:'+bytes.length+':'+sum(bytes)+':'+code;
};
W.decode=code=>{
 check(typeof code==='string'&&code.length<=limit+30);
 const m=/^ATW1:([0-9]{1,6}):([a-f0-9]{8}):([a-zA-Z0-9_-]+)$/.exec(code);
 check(m&&+m[1]>30&&+m[1]<=max);
 const bytes=ff.strToU8(atob(m[3].replaceAll('-','+').replaceAll('_','/')),true);
 const data=ff.inflateSync(bytes,{out:new Uint8Array(+m[1]+1)});
 check(data.length===+m[1]&&m[2]===sum(data),'投稿内容不完整，可能复制时漏了一段。');
 return validate(JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(data)));
};
const repo='Goatamos-oss/AThumbNail',base=W.base='https://github.com/'+repo+'/issues',marker='[AThumbNail 工坊]';
const safeTitle=s=>clean(s).replace(/[@#\[\]]/g,'').trim();
W.share=data=>{
 const q=validate(data),code=W.encode(q);
 const title=marker+' '+types[q.type]+' · '+(safeTitle(q.name)||types[q.type]);
 const body=['AThumbNail · '+types[q.type],'    '+q.desc.replace(/[@#`]/g,' '),'','```text',code,'```','','在 AThumbNail 的创意工坊套用，点 👍 喜欢这个作品。'].join('\n');
 const url=base+'/new?title='+encodeURIComponent(title),full=url+'&body='+encodeURIComponent(body);
 const paste=full.length>1850;
 return {body,title,code,href:paste?url:full,paste};
};
function readIssue(issue){
 if(issue?.state!=='open'||issue.pull_request||typeof issue.title!=='string'||!issue.title.startsWith(marker)||
  !Number.isSafeInteger(issue.number)||issue.number<=0||issue.user?.type!=='User'||!/^[-a-zA-Z0-9]{1,39}$/.test(issue.user?.login))return null;
 const body=issue.body;
 if(typeof body!=='string'||body.length>65536)return null;
 const hit=body.match(/^ATW1:[a-zA-Z0-9:._-]+$/gm);
 if(hit?.length!==1)return null;
 try{
  const data=W.decode(hit[0]),likes=issue.reactions?.['+1'];
  return {number:issue.number,author:issue.user.login,likes:Number.isSafeInteger(likes)&&likes>=0?likes:0,code:hit[0],type:data.type,name:data.name,desc:data.desc};
 }catch{return null}
}
W.readIssue=readIssue;
W.report=(number,reason)=>{
 check(Number.isSafeInteger(number)&&number>0);
 const title='[工坊举报] 作品 #'+number,body='作品链接 '+base+'/'+number+'\n原因 '+clean(reason,40)+'\n\n请维护者核查该投稿。';
 return base+'/new?title='+encodeURIComponent(title)+'&body='+encodeURIComponent(body);
};
W.waitText=()=> 'GitHub 读取次数已用完，预计 '+new Date(W.cooldown).toLocaleTimeString('zh-CN',{hour:'2-digit',minute:'2-digit'})+' 可刷新。仍可打开收藏或粘贴投稿码。';
W.fetchPage=async(page=1,signal)=>{
 check(Number.isInteger(page)&&page>0&&page<=9999);
 const url='https://api.github.com/repos/'+repo+'/issues?state=open&sort=created&direction=desc&per_page=100&page='+page;
 const response=await fetch(url,{signal,cache:'no-store',credentials:'omit',referrerPolicy:'no-referrer',redirect:'error',headers:{Accept:'application/vnd.github+json'}});
 if([403,429].includes(response.status)){
  const reset=Number(response.headers.get('x-ratelimit-reset'))*1000,delay=Number(response.headers.get('retry-after'))*1000;
  if(response.headers.get('x-ratelimit-remaining')==='0'||response.status===429||delay){
   W.cooldown=Date.now()+Math.min(3600000,Math.max(reset-Date.now(),delay,60000));throw Error(W.waitText());
  }
  throw Error('GitHub 暂时未能提供工坊列表。');
 }
 check(response.ok,'暂时无法连接 GitHub。');
 const reader=response.body.getReader(),parts=[];let total=0;
 for(;;){
  const {done,value}=await reader.read();if(done)break;
  total+=value.length;
  if(total>12*1024*1024){await reader.cancel();throw Error('创意工坊响应过大。')}
  parts.push(value);
 }
 const rows=JSON.parse(await new Blob(parts).text());check(Array.isArray(rows)&&rows.length<=100,'无法读取工坊列表。');
 const cards=[];let skipped=0;
 for(const row of rows){
  if(!row?.title?.startsWith?.(marker)||row.pull_request)continue;
  const card=readIssue(row);
  if(card)cards.push(card);else skipped++;
  if((cards.length+skipped)%4===0)await new Promise(done=>setTimeout(done,0));
 }
 return {cards,next:rows.length===100,skipped,page,time:Date.now()};
};
})();
