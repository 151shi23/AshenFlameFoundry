/* Shared controls keep a sampled frame editable after a round-trip via 3D. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{esc,icon}=A;
const particleGroup='原版粒子';
C.particleCategory=o=>C.particleGroups[C.particleInfo[C.particleKey(o)]?.group]||'';
C.particleRows=(group='',q='')=>C.findElements(C.particleList().map(id=>C.byLabel['particle-'+id])
 .filter(d=>!group||C.particleCategory(d)===group),q);
C.particleOptions=()=>Object.fromEntries(['',...Object.values(C.particleGroups)].map(k=>[k,k||'全部粒子']));
A.particleFilter=group=>'<label class="mob-cat">分类<select aria-label="粒子分类" id="space-particle-group">'+A.option(C.particleOptions(),group)+'</select></label>';
A.syncParticleStrip=(root,a)=>{
 const strip=root.querySelector('[data-clip=particleFrame]');if(!strip)return;
 strip.dataset.rate=a.particleRate;strip.dataset.last=a.particleDuration;
 const controls=root.querySelectorAll('[data-camera=stand-particleFrame],[data-field="o.particleFrame"]');
 for(const el of controls){
  el.max=a.particleDuration;el.value=a.particleFrame;
  if(el.type==='range')el.style.setProperty('--pct',A.pct(a.particleFrame,1,Math.max(2,a.particleDuration)));
 }
};
A.particlePanel=(a,d=null)=>{
 const id=C.particleKey(a),line=C.particleLine(a),seq=C.particleFrames(id),s=d?d.draft:A.s;
 const inWorld=d||A.pinned(a.uid),placed=new Set((d?.stands||s.background.view?.stage||[]).map(p=>p.id));
 const subjects=C.stageSubjects(s).filter(o=>!C.isParticle(o)&&(inWorld?placed.has(C.subjectId(o)):
  !o.uid||Object.hasOwn(C.mobs,o.id)||placed.has(o.uid)));
 const targets=Object.fromEntries(subjects.map(o=>[C.subjectId(o),C.sceneTitle(d||s.background.view,o)]));
 const attr=k=>d?'data-setting="'+k+'"':'data-field="o.'+k+'"';
 const option=(name,k,opts)=>`<label class="${d?'stand-pair':'ctrl'}"><span>${name}</span>
  <select ${attr(k)} aria-label="${name}">${A.option(opts,a[k])}</select></label>`;
 const slide=(name,k,step=1,max)=>{
  const [lo,hi]=C.particleLimits[k],range=max??hi;
  if(lo===range&&k!=='particleFrame')return '';
  return A.range(name,(d?'stand-':'o.')+k,lo,range,a[k],step,d?'camera':'field');
 };
 const col=(name,k)=>`<label class="ctrl"><span>${name}</span><input type="color" ${attr(k)} value="${esc(a[k])}" aria-label="${name}"></label>`;
 const field=(key,title,content,ic='tune')=>{
  const section='particles-'+key,
   open=d?d.particleFolds?.[section]??(key==='time'):key==='time';
  return `<details class="${d?'stage-group':'block'} particle-group" data-id="${title}" data-section="${section}" ${open?'open':''}><summary>${d?'':icon(ic)}${title}</summary>${content}</details>`;
 };
 const pos=(k,title)=>{
  const choices={...targets};if(k==='particleTo')delete choices[a.particleFrom];
  if(a[k]&&!Object.hasOwn(choices,a[k]))choices[a[k]]='未找到目标';
  return option(title,k,{'':k==='particleTo'?'手动长度':inWorld?'独立放置':'自由摆放',...choices});
 };
 const sequence=seq.length<2?'':`<div class="particle-sheet">
  <input type="hidden" ${attr('particleTile')} value="${a.particleTile}">
  <div class="sheet-title"><span>贴图帧 · ${a.particleTile?'第 '+a.particleTile+' 帧':seq.length+' 帧'}</span>
   <button type="button" data-particle-auto aria-pressed="${!a.particleTile}" title="跟随画面帧自动切换贴图">自动</button></div>
  <div class="tile-strip scroll" style="--cols:${Math.min(seq.length,8)}" role="group" aria-label="选中贴图帧">${seq.map((tile,i)=>{
   const uri=C.particleTilePreview(a,i+1);
   return `<button type="button" data-particle-tile="${i+1}" aria-label="贴图第 ${i+1} 帧" title="第 ${i+1} 帧 · ${esc(tile)}" aria-pressed="${a.particleTile===i+1}">${uri?' <img alt="" src="'+esc(uri)+'">':''}<small>${i+1}</small></button>`
  }).join('')}</div></div>`;
 const scene=field('path','发射位置与目标',pos('particleFrom','跟随对象')+
  (a.particleFrom?option('发射部位','particleAnchor',C.fxPoints):'')+
  (line?pos('particleTo','终点对象')+(a.particleTo?option('到达部位','particleGoal',C.fxPoints):''):'')+
  (inWorld&&a.particleShape==='ray'&&a.particleTo?option('近距离间隔','particleFit',{auto:'自动减少重叠',fixed:'按指定数量'}):'')+
  A.note(line?'绑定后，轨迹会随两个对象移动。取消绑定可恢复手动摆放。':'想连到另一个对象？将分布改成射线或轨迹。'),'move');
 const single=a.particleShape==='single';
 const shading=option('着色','particleTone',C.particleTones)+
  (a.particleTone==='custom'?col('起始颜色','particleColor')+col('结束颜色','particleEnd'):
   a.particleTone==='raw'?'':id==='note'?slide('音高','particleNote'):
   id==='dust_color_transition'?col('起始颜色','particleColor')+col('结束颜色','particleEnd'):
   C.particleParamColor(id)?col('基础色','particleColor'):'');
 const look=field('style','分布与颜色',
  option('分布','particleShape',C.particleShapes)+
  (C.debrisSources[id]?option('取样贴图','particleBlock',Object.fromEntries(C.particleAssets.filter(k=>C.tex(k)).map(k=>[k,C.resourceName(k)]))):'')+
  (single?'':slide('数量','particleCount'))+(single&&!inWorld?A.range('颗粒宽度','o.width',10,2100,a.width):slide('颗粒大小','particleSize',.01))+
  (single?'':slide('扩散范围','particleSpread',.05))+
  (line&&!a.particleTo?slide('轨迹长度','particleLength',.1):'')+
  slide('发光 (%)','particleGlow')+
  (!single?slide('随机种子','particleSeed')+A.note('固定种子，预览与导出使用同一组位置。'):''),'sun');
 return (!C.particleReady(id)?A.note('当前版本缺少该粒子，请切换到 Vanilla 26.3。'):'')+
  field('time','动画与定格',slide('画面帧','particleFrame',1,a.particleDuration)+
   A.frameStrip('particleFrame',1,a.particleDuration,a.particleRate)+shading+sequence+
   A.note('播放用于预览，点「定格」保留当前帧。')+
   `<button type="button" class="particle-ref" title="${particleGroup} · ${esc(C.particleCategory(a))} · 点击复制 ID" aria-label="复制粒子 ID minecraft:${esc(id)}">minecraft:${esc(id)}${icon('copy')}</button>`,'clock')+
  look+scene+field('motion','运动与时长',slide('总帧数','particleDuration')+slide('帧率 (FPS)','particleRate')+
   (!single?slide('错开进度 (%)','particleStagger'):'')+
   (line?slide('轨迹弧高','particlePath',.05):'')+slide('上升高度','particleLift',.05)+
   slide('重力下落','particleGravity',.05)+slide('自转 (°)','particleSpin')+slide('淡出 (%)','particleFade'),'tune');
};
A.addAttachedParticle=id=>{
 if(!C.particleReady(id))return;
 const d=A.space,s=d?.draft||A.s,owner=d?d.staging.id():A.selection;
 const source=C.stageSubjects(s).find(o=>C.subjectId(o)===owner);if(!source)return;
 const beam=id==='sonic_boom';
 const target=beam&&s.actors.find(a=>a.id!==owner&&a.visible&&(!d||d.stands.some(p=>p.id===a.id)));
 const layer=C.labelLayer('particle-'+id,{particleFrom:owner,particleAnchor:'center',
  particleTo:target?.id||'',particleGoal:'center',angle:beam&&!target&&!d&&source.x>640?180:0});
 if(id==='poof')Object.assign(layer,{particleSize:.4,particleCount:16,particleSpread:1.15,particleLift:.36,particleFrame:5});
 layer.particleX=layer.x;layer.particleY=layer.y;
 if(d)d.staging.attachParticle(layer);else A.addLabel(layer);
};
async function copyParticleID(button){
 try{await navigator.clipboard.writeText(button.textContent);A.toast('已复制粒子 ID')}
 catch{A.toast('无法复制粒子 ID，请检查剪贴板权限',true)}
}
document.addEventListener('click',e=>{
 const ref=e.target.closest('button.particle-ref');if(ref)return copyParticleID(ref);
 const button=e.target.closest('[data-particle-tile],[data-particle-auto]');if(!button)return;
 const sheet=button.closest('.particle-sheet'),select=sheet.querySelector('input');
 const next=button.dataset.particleTile||'0',offset=sheet.querySelector('.tile-strip').scrollTop;
 select.value=select.value===next?'0':next;
 select.dispatchEvent(new Event('change',{bubbles:true}));
 const strip=(A.space?A.$('lens'):A.$('properties')).querySelector('.tile-strip');
 if(strip){
  strip.scrollTop=offset;
  const input=strip.closest('.particle-sheet').querySelector('input');
  const selector=input.value==='0'?'[data-particle-auto]':'[data-particle-tile="'+input.value+'"]';
  strip.closest('.particle-sheet').querySelector(selector)?.focus({preventScroll:true});
 }
});
})();
