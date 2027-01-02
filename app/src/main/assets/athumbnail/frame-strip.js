/* A clip is preview-only. Its timing never enters the document, history,
   user assets, output camera, thumbnails, or a pending export. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app;
let raf=0;
A.frameStrip=(key,min,max,fps=20)=>`<div class="frame-strip" data-clip="${key}" data-rate="${fps}" data-first="${min}" data-last="${max}">
 <button type="button" data-frame-step="-1" title="上一帧" aria-label="上一帧">‹</button>
 <button type="button" data-frame-play aria-label="播放预览">▶ 播放预览</button>
 <button type="button" data-frame-step="1" title="下一帧" aria-label="下一帧">›</button></div>`;
C.sampleActor=(d,a)=>{
 const t=A.previewClip;
 return t&&t.d===d&&!d?.delivery&&t.id===C.subjectId(a)?{...a,[t.key]:t.frame}:a;
};
A.sampleScene=s=>!A.previewClip||A.previewClip.d?s:{...s,
 actors:s.actors.map(a=>C.sampleActor(null,a)),labels:s.labels.map(a=>C.sampleActor(null,a))};
const draw=(t,on)=>{
 if(!t.d)A.redraw();
 else if(A.space===t.d&&!t.d.loading)t.d.staging.sample(on);
};
function stop(t,hold=false){
 if(t!==A.previewClip||!t)return;
 A.previewClip=null;cancelAnimationFrame(raf);
 t.play.textContent='▶ 播放预览';t.play.setAttribute('aria-label','播放预览');
 if(hold&&t.control.isConnected&&+t.control.value!==t.frame){
  t.control.value=t.frame;
  t.control.dispatchEvent(new Event('input',{bubbles:true}));
  t.control.dispatchEvent(new Event('change',{bubbles:true}));
 }
 draw(t,false);
}
function step(now){
 const t=A.previewClip;if(!t)return;
 if(!t.control.isConnected||document.hidden||A.space!==t.space||t.d?.loading){stop(t);return}
 // The first RAF timestamp can predate the click within the same refresh.
 const n=t.first+Math.floor(Math.max(0,now-t.start)*t.rate/1000);
 if(n>t.last){stop(t);return}
 if(n!==t.frame){
  t.frame=n;t.play.textContent='定格 · '+n+' / '+t.last;
  draw(t,true);
 }
 raf=requestAnimationFrame(step);
}
document.addEventListener('click',e=>{
 const button=e.target.closest('.frame-strip button');if(!button)return;
 const strip=button.closest('[data-clip]'),{clip:key,first,last,rate}=strip.dataset;
 const play=strip.querySelector('[data-frame-play]'),running=A.previewClip;
 if(running){stop(running,running.play===button);if(running.play===button)return}
 const d=A.space||null,sel=d?d.staging.id():C.subjectId(A.selected().obj);
 const panel=strip.closest('details')||strip.parentElement;
 const control=panel.querySelector('input[type=range]'+(d?'[data-camera$="-'+key+'"]':'[data-field$=".'+key+'"]'));
 if(!sel||!control||control.disabled||d?.loading)return;
 if(button!==play){
  const val=C.clamp(+control.value+Number(button.dataset.frameStep),+first,+last);
  if(val===+control.value)return;
  control.value=val;control.dispatchEvent(new Event('input',{bubbles:true}));control.dispatchEvent(new Event('change',{bubbles:true}));
  return;
 }
 play.setAttribute('aria-label','定格当前帧');
 A.previewClip={d,space:A.space,id:sel,key,control,play,frame:null,start:performance.now(),first:+first,last:+last,rate:+rate};
 step(A.previewClip.start);
});
document.addEventListener('pointerdown',e=>{
 if(A.previewClip&&!e.target.closest('[data-frame-play]'))stop(A.previewClip);
},true);
document.addEventListener('keydown',e=>{
 if(!A.previewClip||e.target.closest?.('[data-frame-play]')&&['Enter',' '].includes(e.key))return;
 stop(A.previewClip);
 if(e.key==='Escape'){e.preventDefault();e.stopImmediatePropagation()}
},true);
document.addEventListener('visibilitychange',()=>{if(document.hidden)stop(A.previewClip)});
})();
