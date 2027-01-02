(() => {
'use strict';
const C=window.CoverStudio;
const originals=new Map();
C.aspectRatios=Object.freeze({'16:9':16/9,'4:3':4/3,'1:1':1,'3:4':3/4,'9:16':9/16});
C.renderWidths=Object.freeze([1280,1920,2560,3413,3840]);
const check=(test,reason='工程数据不完整或格式不兼容')=>{if(!test)throw Error(reason)};
C.registerImage=async(uri,role='background')=>{
 check(typeof uri==='string'&&/^data:image\/(png|jpeg|webp);base64,[A-Za-z0-9+/=]+$/.test(uri),'需要 PNG、JPG 或 WebP 图片');
 check(uri.length<44500000,'单张图片请选 32 MB 以内');
 const im=await C.loadImage(uri);
 check(im.width*im.height<=33554432&&im.width<16385&&im.height<16385,'图片尺寸过大，请换一张较小的图');
 if(role==='depth')check(uri.startsWith('data:image/png;')&&im.width<=3840&&im.height===Math.round(im.width*9/16),'场景深度图尺寸无效');
 if(role==='skin')check(uri.startsWith('data:image/png;')&&im.width%64===0&&(im.width===im.height||im.width===im.height*2)&&im.width<=1024,'请输入 64×64 或 64×32 的 Java 版 PNG 皮肤，也支持等比高清图');
 if(role==='cape')check(uri.startsWith('data:image/png;')&&im.width%64===0&&im.width===im.height*2&&im.width<=1024,'披风需要 64×32 或等比高清的 Java 版 PNG 贴图');
 if(role==='armor')check(im.width%64===0&&im.width===im.height*2&&im.width<=1024,'盔甲需要 64×32 或等比例的 Java 版装备贴图');
 const id='file-'+C.uid();originals.set(id,uri);C.images.set(id,im);return id;
};
C.imageFile=async(file,role)=>{
 check(file?.size&&file.size<32*1024*1024,'文件为空或超过 32 MB');
 return C.registerImage(await C.fileString(file),role);
};
C.discardImage=id=>{originals.delete(id);C.dropTable(id);C.removeImage(id)};
function registerTable(size,table){
 const id='file-'+C.uid();C.storeTable(id,size,table);originals.set(id,table);return id;
}
C.installLook=pack=>{
 const look=structuredClone(pack.look);
 if(look?.kind==='cube')look.file=registerTable(look.size,pack.table);
 if(!look||!C.validLook(look)){
  if(look?.kind==='cube')C.discardImage(look.file);
  throw Error('光影数据不完整，请重新导入');
 }
 return look;
};
C.copyLook=look=>({look:structuredClone(look),table:look.kind==='cube'?originals.get(look.file):undefined});
C.filename=str=>String(str||'AThumbNail').replace(/[<>:"/\\|?*\x00-\x1f]/g,'_').trim().slice(0,70)||'AThumbNail';
C.download=(blob,name)=>{
 const a=document.createElement('a'),url=URL.createObjectURL(blob);
 a.href=url;a.download=C.filename(name);a.hidden=true;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),60000);
};
C.toBlob=(canvas,type='image/png',quality=.96)=>new Promise((yes,no)=>canvas.toBlob(blob=>blob?yes(blob):no(Error('导出图片失败，请降低输出尺寸重试')),type,quality));
C.exportCanvas=(state,bg,width,part='cover',paint)=>{
 const canvas=C.canvas(width,Math.round(width*9/16));
 if(part==='background'){
  const s={...state,look:null,actors:[],army:{...state.army,show:false},labels:[],fx:[],light:{...state.light,vignette:0,upperFade:0,lowerFade:0,bloom:0,saturation:100,contrast:100}};
  C.drawCover(canvas,s,bg,width);
 }else if(part==='army'){
  if(!state.army.show)throw Error('请先显示人群');
  const g=canvas.getContext('2d'),k=width/1280,p=C.framedPlate(state.background);
  const grid=C.crowd(state.army,C.lightFor(state.light),Math.max(.48,k),p?.ref,state.actors,false);
  g.save();g.scale(k,k);C.paintMasked(g,state.army.mask,ctx=>ctx.drawImage(grid,0,0,1280,720));g.restore();
 }else if(part==='people'){
  const s={...state,labels:[],fx:[],army:{...state.army,show:false},light:{...state.light,vignette:0,upperFade:0,lowerFade:0,bloom:0,saturation:100,contrast:100}};
  const g=canvas.getContext('2d');
  for(const a of [...s.actors].filter(a=>a.visible).sort(C.actorDrawOrder)){
   const solo=C.canvas(width,canvas.height);
   C.drawCover(solo,s,bg,width,a.id,false,paint);g.drawImage(solo,0,0);
  }
 }else C.drawCover(canvas,state,bg,width,part==='cover'?'':part,false,paint);
 return canvas;
};
function references(s){
 const roles=new Map();
 const file=(id,type)=>{if(typeof id==='string'&&id.startsWith('file-'))roles.set(id,type)};
 if(s.look?.kind==='cube')file(s.look.file,'cube');
 if(s.trace?.file)file(s.trace.file,'reference');
 file(s.background.file,'background');file(s.background.depthFile,'depth');
 for(const a of s.actors){
  file(a.skin,'skin');file(a.cape,'cape');file(a.right,'item');file(a.left,'item');
  if(a.headItem)file(a.headItem.key,'item');
  Object.values(a.armor).forEach(k=>file(k,'armor'));
 }
 for(const l of s.labels){
  file(l.file,'label');
  if(l.id==='first-person')file(l.povSkin,'skin');
 }
 file(s.army.skin,'skin');file(s.army.item,'item');file(s.army.left,'item');
 for(const id of [...s.army.skins||[],...s.army.customSkins||[]])file(id,'skin');
 return roles;
}
// Scenes returned by restore() have fresh file IDs and own their images.
C.releaseDetached=state=>{
 for(const id of references(state).keys())C.discardImage(id);
};
C.releaseUnused=states=>{
 const keep=new Set(states.flatMap(s=>Array.from(references(s).keys())));
 for(const id of originals.keys())if(!keep.has(id))C.discardImage(id);
};
C.serialise=(state,full=false,pack=C.pack)=>{
 const files=Object.create(null);
 for(const id of references(state).keys()){
  check(originals.has(id),'工程缺少已导入的图片');files[id]=originals.get(id);
 }
 const custom=pack.custom;
 return {format:'athumbnail',version:1,skinProfiles:1,project:state,files,pack:pack.version,
  custom:full&&custom?{name:custom.name,assets:custom.assets}:null,
  customName:custom?.name||''};
};
// Two complete 24-effect templates can share a local canvas. Workshop
// submissions retain their existing per-template limit.
C.effectLimit=48;
function validate(s){
 check(s.version===1&&typeof s.name==='string'&&s.name.length<130);
 check(s.platformRatio==null||typeof s.platformRatio==='string'&&Object.hasOwn(C.aspectRatios,s.platformRatio),'工程的画幅比例无效');
 check(s.cropPosition==null||Number.isFinite(s.cropPosition)&&s.cropPosition>=0&&s.cropPosition<=100,'工程的取景位置无效');
 check(s.renderWidth==null||C.renderWidths.includes(s.renderWidth),'工程的分辨率无效');
 if(s.trace!=null)check(C.validTraceLayer(s.trace),'对照图设置无效');
 check(Array.isArray(s.actors)&&s.actors.length<=32&&Array.isArray(s.labels)&&s.labels.length<=120&&Array.isArray(s.fx)&&s.fx.length<=C.effectLimit);
 const safeID=k=>typeof k==='string'&&/^[\w-]{1,52}$/.test(k);
 const range=(x,min,max)=>Number.isFinite(x)&&x>=min&&x<=max;
 for(const obj of [...s.actors,...s.labels,...s.fx])if(obj?.occlusion!=null){
  const o=obj.occlusion;
  check(o.kind==='back'||o.kind==='under'&&safeID(o.id)&&o.id!==C.subjectId(obj)||
   o.kind==='depth'&&range(o.z,.01,4096),'图层遮挡参数无效');
 }
 const color=k=>typeof k==='string'&&/^#[0-9a-f]{6}$/i.test(k);
 const rect=q=>range(q.x,-4096,4096)&&range(q.y,-4096,4096);
 const limits=(obj,checks)=>{
  for(const [k,[lo,hi]] of Object.entries(checks))if(obj[k]!=null)check(range(obj[k],lo,hi));
 };
 check(C.validLook(s.look),'光影参数不完整或超出支持范围');
 if(s.duel)C.checkDuel(s.duel,check,range,color);
 if(s.ref)check(typeof s.ref==='string'&&/^[a-zA-Z0-9_-]{1,40}$/.test(s.ref));
 const keys=new Set(['army','bg']);
 const id=k=>{check(safeID(k)&&!keys.has(k));keys.add(k)};
 const view=s.background?.view;
 const worldCoords=new Set([view?.origin,view?.light?.atmosphere?.origin,view?.focus?.at,...(Array.isArray(view?.stage)?view.stage.map(p=>p?.at):[])]);
 if(view?.build!=null){
  check(C.buildField.valid(view.build),'搭建数据无效或超过方块数量限制');
  for(const row of view.build)worldCoords.add(row);
 }
 if(view?.teams!=null){
  check(C.validWorldTeams(view.teams),'人群站位或外观参数无效');
  for(const t of view.teams){
   if(t.target)worldCoords.add(t.target);
   for(const p of t.points)worldCoords.add(p);
  }
 }
 if(view?.cameraRig){
  check(C.validCameraRig?.(view.cameraRig),'摄像机数据无效');
  for(const k of [view.cameraRig.main,...view.cameraRig.items]){
   worldCoords.add(k.origin);worldCoords.add(k.focus?.at);
  }
 }
 // Light samples are bounded by an exact grid or cast size. Exempt only
 // those validated numeric payloads from the short text-field limit.
 const grids=new Set();
 if(Array.isArray(view?.stage))for(const p of view.stage)if(p?.grid!=null){
  check(C.validLightGrid(p.grid),'局部受光数据无效');
  grids.add(p.grid);worldCoords.add(p.grid.at);
 }
 if(view?.teamLight!=null)check(C.validTeamLight(view),'人群受光数据无效');
 function guard(obj,depth=0){
  check(depth<=9);
  for(const [k,v] of Object.entries(obj)){
   check(!['__proto__','prototype','constructor'].includes(k));
   if(typeof v==='string'&&(obj===view?.teamLight||k==='values'&&grids.has(obj)))continue;
   if(typeof v==='string')check(v.length<=260&&!v.includes('<')&&!v.includes('>'),'字段过长或包含不支持的符号');
   else if(typeof v==='number')check(worldCoords.has(obj)?range(v,-6e7,6e7):range(v,-100000,100000));
   else if(v&&typeof v==='object')guard(v,depth+1);
   else check(v==null||typeof v==='boolean');
  }
 }
 guard(s);
 for(const v of [...s.actors,...s.labels,s.army])if(v?.canvasLocked!=null)check(typeof v.canvasLocked==='boolean');
 for(const obj of [...s.actors,s.army,...s.labels]){
  const m=obj?.mask;if(m==null)continue;
  check(['edge','polygon','pen'].includes(m.mode)&&typeof m.enabled==='boolean'&&typeof m.invert==='boolean','蒙版格式有误');
  if(m.feather!=null)check(range(m.feather,0,48),'羽化范围无效');
  if(m.parts!=null)check(m.mode==='pen'&&Array.isArray(m.parts)&&m.parts.length<12,'蒙版路径过多');
  let total=0;
  for(const part of [m,...(m.parts||[])]){
   check(Array.isArray(part?.points)&&part.points.length>=(m.mode==='edge'?2:3)&&part.points.length<=(m.mode==='pen'?100:96),'蒙版点数无效');
   total+=part.points.length;check(total<=256,'请减少蒙版锚点');
   if(m.mode==='pen'){
    check(Array.isArray(part.handles)&&part.handles.length===part.points.length,'钢笔控制柄数量不符');
    for(const h of part.handles)check(Array.isArray(h)&&h.length===4&&h.every(v=>range(v,-1600,1600)),'钢笔控制柄无效');
   }
   for(const [i,p] of part.points.entries()){
    check(Array.isArray(p)&&p.length===2&&range(p[0],0,1280)&&range(p[1],0,720),'蒙版坐标无效');
    if(m.mode==='edge'&&i)check(p[0]>=part.points[i-1][0]);
   }
  }
 }
 for(const a of s.actors){
  id(a.id);check(a.sceneLens==null&&a.stagePose==null&&a.mob==null&&a.modelOnly==null&&a.crystalOnly==null&&a.stageBlock==null&&a.stageLabel==null&&a.motes==null&&a.viewHand==null);
  for(const key of [a.left,a.right])if(C.isLocalModel(key))check(C.validLocalModel(key));
  if(a.lane)check(C.splitSideValid(s.duel,a.lane));check(rect(a)&&range(a.size,1,2400)&&range(a.itemScale,20,300)&&range(a.outline,0,32));
  check(typeof a.name==='string'&&typeof a.skin==='string'&&typeof a.left==='string'&&typeof a.right==='string'&&color(a.metal)&&Object.hasOwn(C.poseById,a.pose));
  check(a.armor&&Object.keys(C.gearSlots).every(k=>typeof a.armor[k]==='string'));
  if(a.disperseSide!=null)check(['left','right'].includes(a.disperseSide));
  if(a.deathFrame!=null)check(Number.isInteger(a.deathFrame)&&range(a.deathFrame,1,20),'倒地帧无效');
  if(a.deathSide!=null)check(['left','right'].includes(a.deathSide),'倒地方向无效');
  for(const k of ['hurt','hurtArmor','dying','deathRed','deathArmor'])if(a[k]!=null)check(typeof a[k]==='boolean','受击开关无效');
  if(a.hurtStrength!=null)check(range(a.hurtStrength,0,100),'受击强度无效');
  if(a.hurtFrame!=null)check(Number.isInteger(a.hurtFrame)&&range(a.hurtFrame,0,9),'受击帧无效');
  if(a.eyeLit!=null)check(typeof a.eyeLit==='boolean');
  if(a.eyeInk!=null)check(color(a.eyeInk));
  if(a.eyeRow!=null)check(Number.isInteger(a.eyeRow)&&range(a.eyeRow,1,8));
  if(a.eyeGlow!=null)check(range(a.eyeGlow,0,200));
  if(a.elytra!=null)check(typeof a.elytra==='boolean');
  if(a.autoShadow!=null)check(typeof a.autoShadow==='boolean');
  if(a.layer2d!=null)check(['auto','under','back','front'].includes(a.layer2d));
  if(a.headOverlay!=null)check(['skin','none'].includes(a.headOverlay)||C.skinStyles.some(d=>d.id===a.headOverlay));
  if(a.helmetBand!=null)check(typeof a.helmetBand==='boolean');
  if(a.headItem!=null)check(C.validHeadItem(a.headItem),'头部佩戴物品或微调参数无效');
  if(a.armorOnly!=null)check(typeof a.armorOnly==='boolean');
  if(a.uniform!=null)check(typeof a.uniform==='boolean');
  if(a.cape!=null)check(safeID(a.cape)&&(a.cape==='none'||a.cape==='solid'||a.cape==='number'||a.cape.startsWith('file-')||Object.hasOwn(C.vanilla.capes,a.cape)));
  if(a.capeText!=null)check(typeof a.capeText==='string'&&a.capeText.length<=2);
  for(const col of [a.capeColor,a.capeInk,a.hatColor,a.uniformColor])if(col!=null)check(color(col));
  limits(a,{headScale:[60,180],brim:[0,2.5],brimHeight:[0,9],brimDepth:[.1,2],capHeight:[0,9],capeLift:[0,110],capeSwing:[-70,70],capeCurve:[0,100],wingSpread:[0,100],depthBlur:[0,22],trail:[0,100],trailLength:[0,120],trailAngle:[0,360],disperse:[0,100],disperseReach:[0,150],pitch:[-180,180],yaw:[-720,720],roll:[-360,360],rotation:[-360,360],perspective:[0,100],lensShift:[-40,40],
   rimWidth:[0,40],rimSoft:[0,100],rimWrap:[0,100],rimInner:[0,100],shadow:[0,180],shadowDrop:[0,720],shadowShift:[-640,640],strokeSoft:[0,64],strokeOpacity:[0,100],exposure:[0,300],faceExposure:[15,200],contrast:[40,190],saturation:[0,300],glintAmount:[0,250],glintDetail:[0,100],glintWash:[0,100],trimLight:[0,100]});
  if(a.hands)for(const side of ['right','left']){
   const h=a.hands[side];check(h&&range(h.scale,20,300)&&['x','y','z'].every(k=>range(h[k],-16,16)));
   check(['pitch','yaw','roll'].every(k=>range(h[k],-360,360))&&(h.shine==null||range(h.shine,0,250)));
   if(h.amethyst3d!=null)check(typeof h.amethyst3d==='boolean');
   if(h.crystal3d!=null)check(typeof h.crystal3d==='boolean');
   if(h.crystalPhase!=null)check(range(h.crystalPhase,0,360));
   if(h.cuboids!=null){check(a[side].startsWith('file-'));C.checkGeometry(h.cuboids)}
   if(h.tint!=null)check(color(h.tint));
   if(h.endTint!=null)check(color(h.endTint));
   if(h.auto!=null)check(typeof h.auto==='boolean');
   limits(h,{brightness:[0,260],halo:[0,160],gradient:[0,100],depth:[30,300],edgeLight:[0,100],facet:[-90,90],profileWidth:[40,150],shieldHeight:[45,140],crest:[70,240],twist:[-90,90],armWidth:[70,160],tip:[0,200]});
  }
  const material=id=>typeof id==='string'&&(Object.hasOwn(C.trimColors,id)||color(id));
  if(a.trim!=null)check(Object.hasOwn(C.trimStyles,a.trim));
  if(a.trimColor!=null)check(material(a.trimColor));
  if(a.shieldText!=null)check(typeof a.shieldText==='string'&&a.shieldText.length<=3);
  if(a.glintFaces!=null)check(['all','back','edges'].includes(a.glintFaces));
  if(a.facing!=null)check(['fixed','point'].includes(a.facing));
  if(a.facing==='point')check(range(a.targetX,-100000,100000)&&range(a.targetY,-100000,100000));
  if(a.trims)for(const [part,data] of Object.entries(a.trims)){
   check(Object.hasOwn(C.gearSlots,part)&&data&&(data.trim==='inherit'||Object.hasOwn(C.trimStyles,data.trim)));
   check((data.trimColor==='inherit'||material(data.trimColor))&&(!data.glint||['inherit','on','off'].includes(data.glint)));
  }
  for(const k of ['shield','shieldInk','glintColor','stroke','rimColor'])if(a[k])check(color(a[k]));
  check(C.validOffsets(a.offsets));
  for(const [key,v] of Object.entries(a.angles))check(Object.hasOwn(C.joints,key)&&Array.isArray(v)&&v.length===3&&v.every(n=>range(n,-360,360)));
 }
 for(const l of [...s.labels,...s.fx]){
  if(C.byLabel[l.id]?.type==='game-ui')C.gameUI.check(l,check,range,color);
  else check(l.gui==null,'界面配置与图层不匹配');
  if(l.lane!=null)check(typeof l.lane==='string'&&C.splitSideValid(s.duel,l.lane));
  id(l.uid);check(rect(l)&&range(l.width,1,3600)&&range(l.opacity,0,100)&&range(l.angle,-360,360));
  check(color(l.color)&&(!l.edge||color(l.edge))&&(!l.bracket||color(l.bracket)));
  if(s.fx.includes(l)){
   check(Object.hasOwn(C.fxById,l.id));
   if(l.flipY!=null)check(typeof l.flipY==='boolean');
   if(l.bind)check(safeID(l.bind)&&Object.hasOwn(C.fxPoints,l.anchor));
   if(l.pair)check(l.bind&&safeID(l.pair)&&Object.hasOwn(C.fxPoints,l.pairAnchor));
   if(l.align!=null)check(typeof l.align==='boolean');
   if(C.fxById[l.id].tiles){
    check(['cloud','ring','trail'].includes(l.distribution));
    limits(l,{amount:[1,850],particleSize:[10,400],seed:[0,999]});
   }
  }
  else{
   check(Object.hasOwn(C.byLabel,l.id)||l.id==='file'&&typeof l.file==='string'&&l.file.startsWith('file-'),'所选工程的元素版本不可用');
   if(C.isParticle(l))check(C.particleValid(l),'粒子的时间、形状或贴图参数无效');
   if(l.pixelArt!=null)check(l.pixelArt===true&&l.id==='file'&&typeof l.name==='string'&&l.name.length<=32);
   if(C.byLabel[l.id]?.type==='name'){
    if(l.nameFont!=null)check(typeof l.nameFont==='string'&&Object.hasOwn(C.nameFonts,l.nameFont),'名牌字体无效');
    for(const [k,limit] of [['prefix',12],['sender',24],['suffix',12]])if(l[k]!=null)check(typeof l[k]==='string'&&l[k].length<=limit);
    if(l.badgeColor!=null)check(color(l.badgeColor));
    for(const k of ['shine','pixelBold'])if(l[k]!=null)check(typeof l[k]==='boolean');
   }
   if(l.id==='caption-band')check(range(l.aspect,1,36));
   if(C.byLabel[l.id]?.type==='title'){
    if(l.titleOverlap!=null)check(typeof l.titleOverlap==='string'&&Object.hasOwn(C.titleOverlaps,l.titleOverlap),'标题穿插选项无效');
    if(l.aspect!=null)check(range(l.aspect,.1,40),'字形比例无效');
    if(l.style!=null)check(Object.hasOwn(C.titleStyles,l.style)&&typeof l.style==='string');
    if(l.bottom!=null)check(color(l.bottom));
    if(l.sideColor!=null)check(color(l.sideColor));
    if(l.titleFont!=null)check(typeof l.titleFont==='string'&&Object.hasOwn(C.depthFonts,l.titleFont));
    limits(l,{depth:[0,24],lean:[-40,40],vanish:[0,45],fringe:[0,10],drop:[0,100]});
   }
   if(l.id==='atlas-model'){
    check(typeof l.file==='string'&&l.file.startsWith('file-'));
    C.checkGeometry(l.cuboids);
    check(range(l.modelYaw,0,360)&&range(l.modelPitch,-90,90)&&range(l.modelRoll,-180,180));
   }
   if(l.id==='resource-icon'&&l.solid!=null){
    check(typeof l.solid==='boolean');
    if(l.blockCut!=null)check(C.isStageBlock(l)&&Object.hasOwn(C.blockCuts,l.blockCut));
    limits(l,{modelYaw:[0,360],modelPitch:[-90,90],modelRoll:[-180,180]});
   }
   if(l.id==='resource-icon')check(typeof l.resource==='string'&&C.resourcePattern.test(l.resource),'无效的物品图标');
   if(l.id==='first-person')check(C.validPov(l),'第一人称动作、皮肤或手持物参数无效');
   if(l.id==='platform'){
    check(C.platformBlocks.includes(l.block)&&typeof l.bind==='string');
    if(l.file!=null)check(typeof l.file==='string'&&l.file.startsWith('file-'));
    for(const [k,n] of Object.entries(C.platformLimits))check(Number.isInteger(l[k])&&range(l[k],1,n));
    limits(l,{standU:[0,1],standV:[0,1],blockScale:[.001,5000]});
    check(range(l.azimuth,0,89)&&range(l.tilt,-65,75)&&range(l.convergence,0,70)&&range(l.brightness,20,190));
   }
   if(l.id==='floating-crystal')limits(l,{crystalYaw:[0,360],crystalPitch:[-90,90],crystalPhase:[0,360],exposure:[20,200]});
   if(l.behindCrowd!=null)check(typeof l.behindCrowd==='boolean');
   if(C.byLabel[l.id]?.type==='mob'){
    if(l.id==='mob-happy-ghast'){
     if(l.harness!=null)check(l.harness==='none'||Object.hasOwn(C.harnessColors,l.harness));
     if(l.goggles!=null)check(['lowered','raised'].includes(l.goggles));
     if(l.riders!=null)check(Number.isInteger(l.riders)&&l.riders>=0&&l.riders<=4);
     if(l.riderSkin!=null)check(typeof l.riderSkin==='string'&&C.vanilla.restoreId(l.riderSkin)===l.riderSkin&&!l.riderSkin.startsWith('file-'));
     if(l.riderArmor!=null)check(l.riderArmor==='none'||Object.hasOwn(C.armors,l.riderArmor));
     limits(l,{riderScale:[35,100]});
    }
    if(Object.hasOwn(C.eyeLayers,l.id))limits(l,{eyeLight:[0,180]});
    limits(l,{mobYaw:[0,360],mobPitch:[-75,75],headTurn:[-95,95],headNod:[-65,65],phase:[0,100],mobTint:[0,100],exposure:[20,200],depthBlur:[0,16],softShadow:[0,100]});
    limits(l,{mobGlow:[0,200],mobLight:[0,160],...Object.fromEntries(Object.entries(C.mobFields).map(([k,[,min,max]])=>[k,[min,max]]))});
    if(l.mobCast!=null)check(typeof l.mobCast==='boolean');
    if(l.gazeTarget!=null)check(typeof l.gazeTarget==='string'&&/^[\w.-]{0,100}$/.test(l.gazeTarget));
    if(l.mobBones!=null)check(C.validMobBones(l.mobBones));
    if(l.mobState!=null)check(Object.hasOwn(C.mobStates(l.id),l.mobState));
    if(l.mobPose!=null)check(Object.hasOwn(C.mobPoses,l.mobPose)||Object.hasOwn(C.mobMoves(l.id),l.mobPose));
    if(l.mobLook!=null)check(Object.hasOwn(C.mobLooks(l.id),l.mobLook));
   }
   if(l.lineStep!=null)check(Number.isInteger(l.lineStep)&&range(l.lineStep,12,36));
   if(l.icon!=null&&['heart','bar','callout'].includes(C.byLabel[l.id]?.type))check(Object.hasOwn(C.heartStyles,l.icon));
   if(l.cols!=null||l.rows!=null)check(Number.isInteger(l.cols)&&Number.isInteger(l.rows)&&range(l.cols,1,20)&&range(l.rows,1,12));
   if(l.inventory!=null)check(Object.hasOwn(C.inventoryTypes,l.inventory)&&range(l.amount,1,64)&&(!l.slot||range(l.slot,1,9)));
   if(l.border!=null)check(range(l.border,0,70));
   if(l.path)check(typeof l.path==='string'&&l.path===C.byLabel[l.id]?.path);
   check(!l.slant||range(l.slant,-1,1));
  }
 }
 const b=s.background,c=s.army;
 check(b.liveDepth==null&&C.validStage(b.view),'存档布景的机位或人物位置无效');
 if(b.depthFile!=null)check(typeof b.depthFile==='string'&&b.depthFile.startsWith('file-')&&['scene','world'].includes(b.kind));
 check(['plate','scene','world','image','empty'].includes(b.kind)&&range(b.zoom,100,300)&&range(b.blur,0,40));
 limits(b,{detail:[0,100],night:[0,100],skyX:[-1280,2560],snow:[0,100],toneAmount:[0,100]});
 if(b.toneColor!=null||b.toneAmount)check(color(b.toneColor),'无效的背景滤镜颜色');
 if(b.toneMode!=null)check(['mono','solid'].includes(b.toneMode),'无效的背景滤镜类型');
 if(b.skyColor!=null)check(color(b.skyColor));
 if(b.keptFeet!=null){
  check(typeof b.keptFeet==='object'&&!Array.isArray(b.keptFeet));
  for(const [id,drop] of Object.entries(b.keptFeet))check(s.actors.some(a=>a.id===id)&&range(drop,0,102));
 }
 if(b.kind==='plate')check(C.plateByRef[b.ref],'本机缺少工程引用的背景 '+b.ref);
 else if(b.kind!=='empty')check(typeof b.file==='string'&&b.file.startsWith('file-'));
 check(c&&rect(c)&&Number.isInteger(c.rows)&&Number.isInteger(c.columns)&&range(c.rows,1,120)&&range(c.columns,1,180)&&range(c.size,8,C.maxCrowdSize)&&Object.hasOwn(C.poseById,c.pose));
 for(const pool of [c.skins,c.customSkins])if(pool)check(Array.isArray(pool)&&pool.length<=24&&pool.every(id=>typeof id==='string'));
 check(C.validOffsets(c.offsets));
 if(c.angles)for(const [key,v] of Object.entries(c.angles))check(Object.hasOwn(C.joints,key)&&Array.isArray(v)&&v.length===3&&v.every(n=>range(n,-360,360)));
 for(const key of ['blockRows','blockCols'])if(c[key]!=null)check(Number.isInteger(c[key])&&range(c[key],1,180));
 if(c.carry!=null)check(typeof c.carry==='string'&&Object.hasOwn(C.carryOptions,c.carry));
 if(c.armorOnly!=null)check(typeof c.armorOnly==='boolean');
 if(c.shieldHorizontal!=null)check(typeof c.shieldHorizontal==='boolean');
 if(c.shieldText!=null)check(typeof c.shieldText==='string'&&c.shieldText.length<=3);
 if(c.facing)check(['fixed','point','actor'].includes(c.facing));
 if(c.shape)check(['blocks','ranks','crowd','arc','grid','audience','clash','terrace'].includes(c.shape));
 if(c.trim!=null)check(Object.hasOwn(C.trimStyles,c.trim));
 if(c.trimColor!=null)check(Object.hasOwn(C.trimColors,c.trimColor));
 if(c.secondGlintAmount!=null)check(range(c.secondGlintAmount,0,140));
 if(c.secondTrim!=null)check(c.secondTrim==='inherit'||Object.hasOwn(C.trimStyles,c.secondTrim));
 if(c.secondTrimColor!=null)check(c.secondTrimColor==='inherit'||Object.hasOwn(C.trimColors,c.secondTrimColor));
 if(c.secondArmor!=null)check(['same','tint','none',...Object.keys(C.armors)].includes(c.secondArmor));
 limits(c,{exposure:[15,200],saturation:[0,200],bank:[-400,400],sideDepth:[-40,40],lookUp:[-75,75],scatter:[0,100],rankScatter:[0,100],direction:[-720,720],targetX:[-4096,4096],targetY:[-4096,4096],top:[-3000,4096],bottom:[-3000,4096],
  pitch:[-90,90],lean:[-45,45],variation:[0,180],depthGap:[0,96],depthCurve:[65,250],farScale:[25,140],visor:[0,100],lowerShade:[0,100],spread:[0,400],perspective:[0,100],cast:[0,100],shieldBrightness:[0,260],shieldTurn:[-180,180]});
 if(s.light.source)check(['sun','point'].includes(s.light.source));
 if(s.light.shadowMode)check(['cast','round','contact','none'].includes(s.light.shadowMode));
 limits(s.light,{referenceGrade:[0,100],upperFade:[0,100],lowerFade:[0,100],angle:[-720,720],elevation:[-180,180],shadowLength:[0,300],shadowDepth:[0,120],shadowSoft:[0,80],
  lightX:[-4096,4096],lightY:[-4096,4096],lightZ:[-4096,4096],key:[0,350],ambient:[0,300],bounce:[0,200],skyReflection:[0,150]});
 for(const v of [s.light.fill,s.light.shadowColor,c.shield,c.shieldInk])if(v)check(color(v));
 check(color(s.light.tint));
}
C.restore=async data=>{
 check(['athumbnail','cutecube-cover'].includes(data?.format)&&data.version===1&&data.project,'请选择 AThumbNail 工程文件 .athumb');
 const s=structuredClone(data.project);
 // Early particle drafts stored a manual tint only. Leave all modified palettes intact.
 if(Array.isArray(s.labels))for(const l of s.labels)if(l&&C.isParticle(l)){
  if(l.particleTone===undefined)l.particleTone=l.particleColor==='#ffffff'&&l.particleEnd==='#ffffff'?'vanilla':'custom';
  if(l.particleNote===undefined)l.particleNote=6;
 }
 validate(s);
 // Older projects only knew the saved view. Capture its axes once so
 // subsequent camera edits cannot redefine an authored flight pose.
 const view=s.background.view;
 for(const p of view?.stage||[]){
  const a=s.actors.find(row=>row.id===p.id);
  C.restoreStagePose(a,p,view.cam);
 }
 // Retired procedural scenes still carry the original full-size raster.
 // Keep it as a normal background without offering an invalid camera.
 if(s.background.kind==='scene'&&!Object.hasOwn(C.sceneById,s.background.scene)){
  s.background.kind='image';delete s.background.scene;delete s.background.view;
 }
 // Fill new controls alongside a v1 draft without replacing any saved layout,
 // imported texture, player name, joint override or existing hand assignment.
 s.light={...C.lightDefaults,...s.light};
 s.background={...C.backdropDefaults(),...s.background};
 for(const a of s.actors){
  if((s.renderVersion||1)<3&&a.hands){
   for(const hand of Object.values(a.hands))hand.auto??=false;
  }
  if(!data.skinProfiles&&a.shieldPattern==='bars'&&['#ab6c32','#a77c44'].includes(a.shield))a.shieldPattern='vanilla';
  const skin=C.vanilla.restoreId(a.skin);
  if(skin!==a.skin||(!data.skinProfiles&&!skin.startsWith('file-')))a.slim=C.skinSlim(skin);
  a.skin=skin;
  C.ensureActor(a);
  C.syncActorFacing(a);
  // Older versions stored a spare material even on slots that inherited
  // both properties. It was never rendered, so don't turn it into an override.
  if((s.renderVersion||1)<4)for(const t of Object.values(a.trims)){
   if(t.trim==='inherit')t.trimColor='inherit';
  }
 }
 for(const label of s.labels)if(label.id==='floating-crystal'){
  for(const k of ['crystalYaw','crystalPitch','crystalPhase','exposure'])label[k]??=C.byLabel[label.id][k];
 }
 for(const mob of s.labels)if(C.byLabel[mob.id]?.type==='mob'){
  // Only the original placeholder in the legacy P048 scene represents
  // the final pale frame. Never recolor a user-placed creeper on load.
  if(!data.skinProfiles&&s.ref==='P048'&&mob.id==='cave-mob'&&mob.mobState==null&&
    mob.x===1148&&mob.y===626&&mob.width===277&&mob.angle===-8&&!mob.bind){
   const ref=C.template('P048').labels.find(v=>v.id==='cave-mob');
   for(const k of ['x','y','width','mobYaw','mobPitch','mobState','mobTint','exposure'])mob[k]=ref[k];
  }
  for(const [key,value] of Object.entries({...C.mobDefaults,...C.flightDefaults[mob.id]}))mob[key]??=value;
 }
 // Match the untouched 0.5.0 T012 wall only. Respect moved or replaced layers.
 if(!data.skinProfiles&&s.ref==='T012'){
  const wall=s.labels.find(o=>o.id==='mythwall'&&o.icon==='normal'&&o.cols===10&&o.rows===2&&o.fill===20&&
   o.x===640&&o.y===146&&o.width===1277&&o.opacity===70&&!o.angle&&o.behind&&!o.bind);
  if(wall)Object.assign(wall,{id:'lifewall',icon:'hardcore',wide:false,lineStep:18});
 }
 if(s.army.shape==='grid')s.army.shape='ranks';
 s.army.skin=C.vanilla.restoreId(s.army.skin);
 if(!s.army.skins)s.army.skins=[s.army.skin];
 s.army.skins=[...new Set(s.army.skins.map(C.vanilla.restoreId))];
 if(s.army.customSkins)s.army.customSkins=s.army.customSkins.map(C.vanilla.restoreId);
 s.army={...C.newCrowd(),...s.army,direction:C.turn(s.army.direction||0)};
 s.renderVersion=4;
 const remap=new Map();
 try{
  for(const [old,role] of references(s)){
   check(Object.hasOwn(data.files,old),'工程缺少图片');
   remap.set(old,role==='cube'?registerTable(s.look.size,data.files[old]):await C.registerImage(data.files[old],role));
  }
  const resolve=(obj,field)=>{if(remap.has(obj[field]))obj[field]=remap.get(obj[field])};
  for(const a of s.actors){
   for(const k of ['skin','cape','right','left'])resolve(a,k);
   if(a.headItem)resolve(a.headItem,'key');
   for(const k in a.armor)resolve(a.armor,k);
  }
  for(const l of s.labels){
   resolve(l,'file');
   if(l.id==='first-person')resolve(l,'povSkin');
  }
  if(s.look?.kind==='cube')resolve(s.look,'file');
  if(s.trace?.file)resolve(s.trace,'file');
  resolve(s.background,'file');resolve(s.background,'depthFile');resolve(s.army,'skin');resolve(s.army,'item');resolve(s.army,'left');
  for(const key of ['skins','customSkins'])if(s.army[key])s.army[key]=s.army[key].map(id=>remap.get(id)||id);
  const version=Object.hasOwn(C.local.packs,data.pack)?data.pack:C.local.defaultVersion;
  if(data.custom){
   const {assets,name}=data.custom;check(typeof name==='string'&&name.length<260&&Object.keys(assets).length<5801);
   for(const [k,v] of Object.entries(assets))check(/^[a-z0-9_]+(?:\/[a-z0-9_]+)+$/.test(k)&&v.length<5800000&&/^data:image\/png;base64,[A-Za-z0-9+/=]+$/.test(v));
  }
  if(version!==C.pack.version||data.custom||C.pack.custom)await C.selectPack(version,data.custom||null);
  await C.prepareActors(s);return s;
 }catch(e){for(const id of remap.values())C.discardImage(id);throw e}
};
let db;
const database=()=>db||(db=new Promise((resolve,reject)=>{
 const r=indexedDB.open('athumbnail-projects',1);
 r.onupgradeneeded=()=>{r.result.createObjectStore('work')};
 r.onsuccess=()=>resolve(r.result);r.onerror=()=>reject(r.error);
}));
async function stored(key,value){
 const db=await database();
 return new Promise((resolve,reject)=>{
  const tx=db.transaction('work',value===undefined?'readonly':'readwrite'),store=tx.objectStore('work');
  const req=value===undefined?store.get(key):store.put(value,key);
  tx.oncomplete=()=>resolve(req.result);tx.onabort=tx.onerror=()=>reject(tx.error||Error('无法持久保存'));
 });
}
C.modelArchive=value=>stored('item-model-pack-v1',value);
C.offlineOriginals=value=>stored('reference-proofs-v1',value);
C.draft=value=>stored('draft',value);
// Keep the index independent from full saves so opening the list doesn't
// deserialize every world capture, pack and uploaded PNG. Both entries
// are created/deleted atomically even when two editor windows are open.
const sceneKey=id=>{
 check(typeof id==='string'&&/^[\w-]{1,52}$/.test(id),'无效的方案编号');
 return 'scene-v1:'+id;
};
C.getVariant=id=>stored(sceneKey(id));
C.variantIndex=async()=>{
 const db=await database();
 return new Promise((resolve,reject)=>{
  const tx=db.transaction('work'),data=tx.objectStore('work').getAll(IDBKeyRange.bound('tile-v1:','tile-v1:\uffff'));
  tx.oncomplete=()=>resolve(data.result.sort((a,b)=>b.time-a.time));
  tx.onabort=()=>reject(tx.error||Error('无法读取本机方案'));
 });
};
C.putVariant=async(id,info,save)=>{
 const name=sceneKey(id),tile='tile-v1:'+id,db=await database();
 return new Promise((resolve,reject)=>{
  const tx=db.transaction('work','readwrite'),store=tx.objectStore('work');
  tx.oncomplete=()=>resolve();
  tx.onabort=()=>reject(tx.error?.name==='QuotaExceededError'?Error('本机可用空间不足，请先保存工程文件'):tx.error||Error('本机存储不可用'));
  try{
   if(info){store.add({...info,id},tile);store.add(save,name)}
   else{store.delete(tile);store.delete(name)}
  }catch(e){tx.abort();reject(e)}
 });
};
// One record per saved pose. Independent keys avoid overwriting presets
// created by another editor window after the dialog was opened.
C.personalPoses=async()=>{
 const db=await database();
 return new Promise((resolve,reject)=>{
  const tx=db.transaction('work'),rows=tx.objectStore('work').getAll(IDBKeyRange.bound('pose-v1:','pose-v1:\uffff'));
  tx.oncomplete=()=>resolve(rows.result.sort((a,b)=>b.time-a.time));
  tx.onerror=tx.onabort=()=>reject(Error('读取我的动作失败'));
 });
};
C.writePersonalPose=async(id,data)=>{
 check(typeof id==='string'&&/^[\w-]{1,52}$/.test(id),'动作编号无效');
 const db=await database(),key='pose-v1:'+id;
 const record=data&&{id,time:Date.now(),data:C.readPose(data)};
 return new Promise((resolve,reject)=>{
  const tx=db.transaction('work','readwrite'),table=tx.objectStore('work');
  if(record)table.put(record,key);
  else table.delete(key);
  tx.oncomplete=()=>resolve();
  tx.onerror=tx.onabort=()=>reject(Error('无法更新动作库，请检查本机存储'));
 });
};
// Keep thumbnails and metadata separate from private PNGs. The two writes
// share a transaction so a storage/quota failure cannot create a broken card.
C.personalCatalog=kind=>{
 check(['character','workshop','look'].includes(kind));
 const key=(part,id='')=>{
  check(typeof id==='string'&&/^[\w-]{0,52}$/.test(id));
  return 'shelf-'+kind+'-'+part+'-v1:'+id;
 };
 return {
  get:id=>stored(key('content',id)),
  async list(){
   const prefix=key('card'),db=await database();
   return new Promise((resolve,reject)=>{
    const tx=db.transaction('work'),cards=tx.objectStore('work').getAll(IDBKeyRange.bound(prefix,prefix+'\uffff'));
    tx.oncomplete=()=>resolve(cards.result.sort((a,b)=>b.time-a.time));
    tx.onerror=tx.onabort=()=>reject(Error('未能读取本机收藏'));
   });
  },
  async set(id,card,content){
   check(id);const head=key('card',id),body=key('content',id),db=await database();
   return new Promise((resolve,reject)=>{
    const tx=db.transaction('work','readwrite'),s=tx.objectStore('work');
    tx.oncomplete=()=>resolve();
    tx.onerror=tx.onabort=()=>reject(Error('本机保存失败，请检查可用空间'));
    try{
     if(card){s.put({...card,id,time:Date.now()},head);s.put(content,body)}
     else{s.delete(head);s.delete(body)}
    }catch(e){tx.abort();reject(e)}
   });
  }
 };
};
C.workshopFeed=value=>stored('workshop-public-feed-v1',value);
C.validateScene=validate;
C.imageReferences=references;
C.skinHistory=value=>stored('player-skins',value);
})();
