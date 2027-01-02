/* Preview belongs to the workstation. Camera output belongs to the project.
   Only the latter goes into history, project JSON or the camera monitor. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,icon,option}=A;
const key='athumbnail.render.preview.1';
const fx={cast:'实体投影',contact:'接触阴影',environment:'环境受光',depth:'实体深度遮挡',fog:'距离雾化'};
const hints={
 cast:'把人物和生物的轮廓投到地面和建筑上。原版模式使用游戏圆影。',
 contact:'让站立的对象在脚底留下轻微的暗部。',
 environment:'根据附近的方块光、天光和遮阴调整明暗。主光方向由「同步角色受光」控制。',
 depth:'按每个像素的距离处理实体与地形遮挡。关闭后可以查看墙后的对象。',
 fog:'远处的景物和角色会融入天空的颜色。雾量可在光影中调整。'
};
const modes={fast:'性能优先',balanced:'均衡',quality:'质量优先'};
const effects=()=>Object.fromEntries(Object.keys(fx).map(k=>[k,true]));
const output=()=>({...effects(),quality:'high'});
const presets={
 fast:{moving:'half',still:75,distance:64,cast:false},
 balanced:{moving:'auto',still:100,distance:0},
 quality:{moving:'full',still:100,distance:0}
};
const limits={0:'完整场景',16:'16 格',32:'32 格',48:'48 格',64:'64 格',96:'96 格',128:'128 格',192:'192 格',256:'256 格'};
const preview=(mode='balanced')=>({...effects(),mode,keepPeople:true,...presets[mode]});
function read(){
 let p;
 try{p=JSON.parse(localStorage.getItem(key))}catch{}
 if(!p||!Object.hasOwn(modes,p.mode))return preview();
 const v=preview(p.mode);
 for(const k of Object.keys(v))if(typeof v[k]==='boolean'&&typeof p[k]==='boolean')v[k]=p[k];
 if([50,75,100].includes(p.still))v.still=p.still;
 if(Number.isInteger(p.distance)&&Object.hasOwn(limits,p.distance))v.distance=p.distance;
 return v;
}
C.validRenderProfile=v=>v==null||!!v&&typeof v==='object'&&!Array.isArray(v)&&['high','standard'].includes(v.quality)&&
 Object.keys(v).every(k=>k==='quality'||Object.hasOwn(fx,k)&&typeof v[k]==='boolean');
C.defaultOutput=output;
C.renderPrefs=(d,save=false)=>d.delivery||save?d.outputProfile:d.previewProfile;
C.renderLight=(d,light,live=false,cam)=>{
 const profile=C.renderPrefs(d);
 if(!profile)return light;
 if(!profile.fog)light.haze=0;
 if(!d.delivery&&profile.distance)light.far=C.occlusionRange(d,cam);
 if(d.delivery&&profile.quality==='standard')light.quick=true;
 if(live&&profile.mode==='fast'){
  light.shafts=0;light.smooth=0;light.shadow*=.55;
  if(light.packShadow!=null)light.packShadow=Math.min(96,light.packShadow);
 }
 return light;
};
C.initRenderProfiles=(d,view)=>{
 d.previewProfile=read();
 d.outputProfile={...output(),...view?.render};
};
A.mountRenderPanel=d=>{
 const trigger=$('render-open'),space=$('space-editor'),panel=document.createElement('section');
 panel.className='render-menu panel';panel.id='render-panel';panel.hidden=true;panel.tabIndex=-1;
 panel.setAttribute('aria-label','渲染设置');space.append(panel);
 let target='preview';
 const selector=(label,name,choices,value)=>`<label><span>${label}</span><select data-render="${name}" aria-label="${label}">${option(choices,value)}</select></label>`;
 const toggle=(name,label,on,title)=>`<label class="render-toggle" title="${title}"><span>${label}</span><input type="checkbox" role="switch" aria-label="${label}" data-render="${name}" ${on?'checked':''}></label>`;
 const acceleration=A.desktop?.acceleration;
 function accelerate(value){
  if(!acceleration||acceleration.active===value)return;
  acceleration.set(value);
  d.renderer.stop();d.renderer=C.makeSceneRenderer();
 }
 function place(){
  if(panel.hidden)return;
  const r=trigger.getBoundingClientRect();
  panel.style.top=r.bottom+6+'px';panel.style.right=Math.max(10,innerWidth-r.left-panel.offsetWidth)+'px';
  panel.style.maxHeight=(innerHeight-r.bottom-18)+'px';
 }
 function sync(){
  const p=d.previewProfile;
  trigger.title='渲染设置 · '+modes[p.mode]+'预览，输出'+(d.outputProfile.quality==='high'?'高质量':'标准');
  if(panel.hidden)return;
  const current=target==='preview',opts=current?p:d.outputProfile;
  const focus=panel.contains(document.activeElement)?document.activeElement.dataset.render:'';
  const moving=$('preview-quality');
  panel.innerHTML=`<header><b>${icon('tune')} 渲染设置</b><button type="button" data-rp="reset">恢复默认</button><button class="icon flat" data-rp="close" aria-label="关闭渲染设置">${icon('close')}</button></header>
   <div class="rp-tabs"><button data-rp="preview" aria-pressed="${current}">${icon('eye')}实时预览</button><button data-rp="output" aria-pressed="${!current}">${icon('camera')}摄像机输出</button></div>
   ${current?`<div class="rp-modes">${Object.entries(modes).map(([k,v])=>`<button data-mode="${k}" aria-pressed="${k===p.mode}">${v}</button>`).join('')}</div>
   <small>${{fast:'减轻远景与阴影负担，适合大场景。',balanced:'按实际帧耗时调整移动时的清晰度。',quality:'保留完整分辨率和远景细节。'}[p.mode]}</small>
   ${selector('移动分辨率','moving',{auto:'自动',full:'100%',three:'75%',half:'50%',quarter:'25%'},moving.value)}
   ${selector('静止分辨率','still',{100:'100%',75:'75%',50:'50%'},p.still)}
   ${selector('渲染距离','distance',limits,p.distance)}
   ${acceleration?toggle('acceleration','桌面加速',acceleration.active,'按本机内存和处理器调度。关闭后释放场景缓存。')+
    (acceleration.plan?`<small>精绘最多 ${acceleration.plan.lanes} 线程 · ${acceleration.plan.cacheMiB?'更换角色时复用场景':'复用取景线程'}</small>`:''):''}
   ${p.distance&&p.depth?'<small>遇到远处的保留人物或常显对象，会延长距离以保留遮挡。</small>':''}
   ${toggle('keepPeople','保留全部人物',p.keepPeople,'保留远处的人物和人群，同时保留遮挡他们的地形。')}`:
   `${selector('渲染质量','quality',{high:'高质量',standard:'标准 · 快速'},opts.quality)}
   ${selector('输出分辨率','resolution',{1280:'720p',1920:'1080p',3840:'4K'},$('world-output').value)}
   <button data-rp="objects" type="button" class="wide">${icon('layers')} 管理输出对象</button>`}
   <div class="rp-effect"><b>场景效果</b>${Object.keys(fx).map(k=>toggle(k,fx[k],opts[k],hints[k])).join('')}</div>
   <footer>${current?'仅在此电脑生效，不改变摄像机输出。':'用于摄像机监看、2D 画布和导出，随工程保存。'}</footer>`;
  if(focus)panel.querySelector('[data-render="'+focus+'"]')?.focus({preventScroll:true});
  place();
 }
 function hide(focus=false){
  panel.hidden=true;trigger.setAttribute('aria-expanded','false');
  if(focus)trigger.focus({preventScroll:true});
 }
 function show(which='preview'){
  target=which;d.nav?.release();panel.hidden=false;trigger.setAttribute('aria-expanded','true');
  sync();panel.focus({preventScroll:true});
 }
 function changed(){
  if(target==='preview'){
   try{localStorage.setItem(key,JSON.stringify(d.previewProfile))}catch{}
   d.quality.still(d.previewProfile.still);
   d.render();
  }else{
   d.history.flush();d.cameras.paint();
  }
  sync();
 }
 function setPreview(mode){
  d.previewProfile=preview(mode);d.quality.moving(d.previewProfile.moving);changed();
 }
 trigger.onclick=()=>panel.hidden?show():hide();
 panel.onclick=e=>{
  const el=e.target.closest('button');if(!el)return;
  const {rp,mode}=el.dataset;
  if(rp==='close')hide(true);
  else if(rp==='preview'||rp==='output'){target=rp;sync();panel.querySelector('[data-rp="'+target+'"]').focus()}
  else if(rp==='objects'){hide();d.outliner?.open(true)}
  else if(mode)setPreview(mode);
  else if(rp==='reset'){
   if(target==='preview'){accelerate(true);setPreview('balanced')}
   else{d.history.flush();d.outputProfile=output();$('world-output').value='1920';changed()}
  }
 };
 panel.onchange=e=>{
  const el=e.target,k=el.dataset.render;
  if(!k)return;
  if(target==='output')d.history.flush();
  const state=target==='preview'?d.previewProfile:d.outputProfile;
  if(k==='acceleration')accelerate(el.checked);
  else if(k==='moving')d.quality.moving(el.value);
  else if(k==='resolution'){$('world-output').value=el.value;$('world-output').dispatchEvent(new Event('change'))}
  else if(Object.hasOwn(state,k))state[k]=el.type==='checkbox'?el.checked:typeof state[k]==='number'?Number(el.value):el.value;
  changed();
 };
 const abort=new AbortController(),cfg={capture:true,signal:abort.signal};
 document.addEventListener('pointerdown',e=>{if(!panel.hidden&&!panel.contains(e.target)&&!trigger.contains(e.target))hide()},cfg);
 document.addEventListener('keydown',e=>{if(!panel.hidden&&e.key==='Escape'){e.preventDefault();e.stopPropagation();hide(true)}},cfg);
 window.addEventListener('resize',place,cfg);
 d.quality.still(d.previewProfile.still);sync();
 return {show,hide,sync,close:()=>abort.abort()};
};
})();
