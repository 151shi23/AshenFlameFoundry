// Guides are overlays in the live viewport, never layers or PNG content.
// Use the actual output crop, including an off-centre portrait framing.
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,btn}=A;
const prefKey='athumbnail.composition.v1';
const styles={thirds:'三分线',gold:'黄金分割',diagonal:'对角线',centre:'中心线',none:'只看安全区'};
const prefs={style:'thirds',safe:false,time:false,snap:false};
try{
 const p=JSON.parse(localStorage.getItem(prefKey));
 if(p&&Object.hasOwn(styles,p.style)&&typeof p.style==='string')prefs.style=p.style;
 for(const k of ['safe','time','snap'])prefs[k]=p?.[k]===true;
}catch{}
const divisions=style=>style==='thirds'?[1/3,2/3]:style==='gold'?[.381966,.618034]:style==='centre'?[.5]:[];
function marks(cfg){
 const grid=divisions(cfg.style).map(n=>`<i style="left:${100*n}%"></i><b style="top:${100*n}%"></b>`).join('');
 return grid+(cfg.style==='diagonal'?'<svg viewBox="0 0 10 10" preserveAspectRatio="none"><path d="M0 0L10 10 M10 0L0 10" vector-effect="non-scaling-stroke"/></svg>':'')+
  (cfg.safe?'<span></span>':'')+(cfg.time?'<em>12:34</em>':'');
}
C.compositionGuide=(el,config=prefs)=>{
 if(!el)return;
 let guide=el.id==='guide'?el:el.querySelector(':scope > .composition-lines');
 if(!guide){guide=document.createElement('div');el.append(guide)}
 guide.classList.add('composition-lines');guide.setAttribute('aria-hidden','true');
 const id=[config.style,config.safe,config.time].join('/');
 if(guide.dataset.config!==id){guide.dataset.config=id;guide.innerHTML=marks(config)}
};
A.compositionMenu=()=>{
 const d=A.space,s=d?.draft||A.s;if(!s||d?.loading)return;
 d?.nav.release();
 const canvas=d?document.querySelector('#camera-monitor:not([hidden]) .monitor-image canvas')||$('worldview'):$('photo');
 const option=(k,title)=>`<label><input type="checkbox" id="compose-${k}" ${prefs[k]?'checked':''}>${title}</label>`;
 A.modal('构图辅助',`<div class="frame-preview compose-preview" id="compose-preview"><canvas width="640" height="360"></canvas></div>
  <div class="compose-choices" id="compose-choices">${Object.entries(styles).map(([key,name])=>`<button type="button" data-guide-style="${key}">${name}</button>`).join('')}</div>
  <div class="compose-options">${option('safe','标题安全区')+option('time','视频时长占位')+(!d?option('snap','拖动吸附对齐'):'')}</div>
  <p class="caption">辅助线跟随工程画幅，不写入导出。${d?'有输出摄像机时在监看画面显示。':'吸附画面中心、辅助线和相邻对象。按住 Alt 临时取消吸附。'}</p>`,
  btn('close','取消')+'<button class="primary" id="compose-apply">应用</button>',555);
 const el=$('compose-preview'),draft={...prefs};
 const {x,right,width}=C.platformBounds(s);
 el.style.setProperty('--cut',x/12.8+'%');el.style.setProperty('--cut-right',right/12.8+'%');
 el.classList.toggle('platform-cut',width<1280);
 el.firstChild.getContext('2d').drawImage(canvas,0,0,640,360);
 const choices=Array.from($('compose-choices').children);
 function update(){
  if(draft.style==='none'&&!draft.safe&&!draft.time){draft.safe=true;$('compose-safe').checked=true}
  for(const b of choices)b.setAttribute('aria-pressed',String(b.dataset.guideStyle===draft.style));
  C.compositionGuide(el,draft);
 }
 for(const b of choices)b.onclick=()=>{draft.style=b.dataset.guideStyle;update()};
 for(const k of ['time','safe','snap']){
  const field=$('compose-'+k);
  if(field)field.onchange=()=>{draft[k]=field.checked;update()};
 }
 $('compose-apply').onclick=()=>{
  Object.assign(prefs,draft);try{localStorage.setItem(prefKey,JSON.stringify(prefs))}catch{}
  A.close();C.compositionGuide($('guide'));
  if(d){$('space-grid').setAttribute('aria-pressed','true');d.cameras.grid(true)}
  else if(document.querySelector('[data-action="grid"]').getAttribute('aria-pressed')!=='true')A.run('grid');
 };
 update();
};
// Capture edge positions at pointer-down. A redraw shifts the live box,
// so deriving the next offset from that box would make a snap oscillate.
const rect=b=>{
 const t=(b.angle||0)*Math.PI/180,c=Math.abs(Math.cos(t)),s=Math.abs(Math.sin(t));
 const w=(b.w*c+b.h*s)*.5,h=(b.h*c+b.w*s)*.5;
 return [[b.x-w,b.x,b.x+w],[b.y-h,b.y,b.y+h]];
};
A.snapSetup=drag=>{
 if(!prefs.snap||drag.op&&drag.op!=='slide'||(!drag.target&&!drag.group)||drag.target?.bind)return;
 const ids=new Set((drag.group||[{a:drag.target}]).map(({a})=>a.uid||a.id));
 const active=drag.box?[drag.box]:A.frame.boxes.filter(b=>ids.has(b.uid));
 if(!active.length)return;
 const boxes=active.map(rect);
 const {width,x}=C.platformBounds(A.s);
 const axis=[[],[]],targets=[[],[]];
 for(let k=0;k<2;k++){
  const lo=Math.min(...boxes.map(b=>b[k][0])),hi=Math.max(...boxes.map(b=>b[k][2]));
  axis[k]=[(lo+hi)/2,lo,hi];
  const start=k?0:x,size=k?720:width;
  const parts=[.5,0,1,...divisions(prefs.style),...(prefs.safe?[.05,.95]:[])];
  targets[k]=parts.map(a=>start+a*size);
 }
 for(const b of A.frame.boxes){
  if(ids.has(b.uid)||b.kind==='army'||b.platform||b.x<x||b.x>x+width||!b.w||!b.h)continue;
  const other=rect(b);
  targets[0].push(...other[0]);targets[1].push(...other[1]);
 }
 drag.magnetic={axis,targets,threshold:Math.min(15,5*1280/Math.max(1,$('surface').clientWidth))};
};
A.snapMove=(drag,dx,dy,disabled)=>{
 const m=drag.magnetic;if(!m)return [dx,dy];
 const pos=[dx,dy],shown=[];
 if(!disabled)for(let i=0;i<2;i++){
  let best=m.threshold;
  for(const origin of m.axis[i])for(const goal of m.targets[i]){
   const offset=goal-origin,diff=Math.abs(offset-(i?dy:dx));
   if(diff<best){best=diff;pos[i]=offset;shown[i]=goal}
  }
 }
 const el=$('alignment-hints');
 el.innerHTML=(shown[0]!=null?`<i style="left:${shown[0]/12.8}%"></i>`:'')+(shown[1]!=null?`<b style="top:${shown[1]/7.2}%"></b>`:'');
 return pos;
};
})();
