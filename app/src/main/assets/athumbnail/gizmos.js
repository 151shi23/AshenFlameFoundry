/* All guides are DOM overlays. The export canvases never contain a gizmo. */
(() => {
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,icon}=A,{clamp}=C;
const extra=document.createElement('div');extra.className='selection-extra';$('surface').append(extra);
const surface=$('surface'),overlay=$('edit-pins'),outline=$('outline');
A.showGuides=true;A.fxActive=false;
const rad=Math.PI/180;
const pinColors={light:'#ffd472',aim:'#ffa460','actor-aim':'#ffa460',vanish:'#6cbcff',near:'#9fd2ff',far:'#9fd2ff',grip:'#4ce1d1',stand:'#62f2db'};
const turnPoint=(x,y,a)=>[x*Math.cos(a)-y*Math.sin(a),x*Math.sin(a)+y*Math.cos(a)];
const signed=v=>Math.round((((v+540)%360)-180)*10)/10;
function centerOfLight(){
 const actor=A.s.actors.find(a=>a.visible&&a.id==='hero')||A.s.actors.find(a=>a.visible);
 return actor?[actor.x,actor.y-actor.size*.57]:[640,360];
}
A.lightPin=()=>{
 const l=A.s.light,[x,y]=centerOfLight();
 if(l.source==='point')return [l.lightX,l.lightY,l.lightZ];
 const [dx,dy,dz]=C.lightFor(l).dir;
 const reach=Math.max(100,Math.min(660,dx>0?(1220-x)/dx:dx<0?(x-60)/-dx:660,
  dy>0?(y-58)/dy:dy<0?(670-y)/-dy:660));
 return [Math.round(x+dx*reach),Math.round(y-dy*reach),Math.round(dz*reach)];
};
A.placeLight=(x,y,z)=>{
 const l=A.s.light,[u,v]=centerOfLight();
 Object.assign(l,{source:'point',id:'custom',lightX:Math.round(clamp(x,-800,2080)),lightY:Math.round(clamp(y,-700,1240)),lightZ:Math.round(clamp(z,-1250,1250))});
 l.angle=Math.round(Math.atan2(l.lightX-u,l.lightZ)/rad);
 l.elevation=Math.round(Math.atan2(v-l.lightY,Math.hypot(l.lightX-u,l.lightZ))/rad);
};
A.modeLight=mode=>{
 const l=A.s.light;
 if(mode===l.source)return;
 A.placeLight(...A.lightPin());
 if(mode==='sun'){l.source=mode;l.elevation=Math.max(-35,l.elevation)}
};
function selection(){
 if(A.right==='look'){
  const f=A.fxActive&&A.s.fx.find(f=>f.visible&&f.uid===A.fx);
  const pos=f&&C.resolvedFx(f,A.frame?.anchors);
  if(pos)return {target:f,box:{x:pos.x,y:pos.y,w:f.width,h:f.width/C.fxById[f.id].ratio,angle:pos.angle,kind:'fx',uid:f.uid}};
  return null;
 }
 const box=A.frame.boxes.find(b=>b.uid===A.selection);
 if(!box||A.locked(A.selection))return null;
 return {box,target:A.selected().obj};
}
function boundBox(b){
 // A first-person sleeve intentionally extends outside the frame. Keep
 // all four controls on the visible part without changing pixel picking.
 if(b.pov){
  const c=Math.abs(Math.cos(b.angle*rad)),s=Math.abs(Math.sin(b.angle*rad));
  const w=(b.w*c+b.h*s)/2,h=(b.w*s+b.h*c)/2;
  const l=Math.max(0,b.x-w),r=Math.min(1280,b.x+w),t=Math.max(0,b.y-h),d=Math.min(720,b.y+h);
  if(r-l>12&&d-t>12&&(r-l<2*w-.01||d-t<2*h-.01))
   return {...b,x:(l+r)/2,y:(t+d)/2,w:r-l,h:d-t,angle:0};
 }
 const skew=Math.abs(b.slant||0)*b.w;
 return {...b,h:b.h+skew};
}
function reframe(box,active){
 outline.hidden=!box;
 if(!box)return;
 const b=boundBox(box);
 Object.assign(outline.style,{left:(b.x-b.w/2)/12.8+'%',top:(b.y-b.h/2)/7.2+'%',
  width:b.w/12.8+'%',height:b.h/7.2+'%',transform:'rotate('+(b.angle||0)+'deg)'});
 outline.classList.toggle('selected',active);
}
function diagram(){
 const box=surface.getBoundingClientRect(),stage=$('stage').getBoundingClientRect();
 const w=box.width||1,h=box.height||1,occupied=[];
 const left=Math.max(0,stage.left-box.left),top=Math.max(0,stage.top-box.top);
 const right=Math.min(w,stage.right-box.left),bottom=Math.min(h,stage.bottom-box.top);
 const lines=[],buttons=[];
 const line=(x,y,X,Y,color,opacity=.88,dots='6 5')=>{
  lines.push(`<line x1="${x}" y1="${y}" x2="${X}" y2="${Y}" stroke="${color}" stroke-opacity="${opacity}" stroke-dasharray="${dots}" vector-effect="non-scaling-stroke"/>`);
 };
 const point=(kind,x,y,label,ic,opts={})=>{
  const color=pinColors[kind==='world-stand'?'stand':kind]||'#c2d9ff',margin=opts.corner?5:16;
  const rawX=x*w/1280,rawY=y*h/720;
  // A fitted canvas can round a fraction of a CSS pixel past the stage.
  const tolerance=opts.corner ? .5 : 0;
  const proxy=rawX<left-tolerance||rawX>right+tolerance||rawY<top-tolerance||rawY>bottom+tolerance;
  // Resize handles stay attached to the exact corners. Guides for lighting
  // and perspective remain reachable even if their points are off screen.
  if(opts.corner&&proxy)return;
  const px=clamp(rawX,left+margin,right-margin),py=clamp(rawY,top+margin,bottom-margin);
  const caption=label+(x<0||x>1280||y<0||y>720?' · 画外':proxy?' · 视野外':'');
  const labelW=opts.name?Math.min(134,Math.ceil(Array.from(caption).reduce((n,ch)=>n+(ch.charCodeAt(0)>255?11:6),0))+16):0;
  const row=opts.cls==='row-pin';
  // Never let e.g. the aim point on top of the vanishing point swallow
  // both controls. Prefer a different caption side before moving the dot.
  const offsets=opts.corner?[[0,0]]:[[0,0],[42,0],[-42,0],[0,47],[0,-47],[49,45],[-49,45],[49,-45],[-49,-45],[98,0],[-98,0],[0,94],[0,-94],[124,45],[-124,45],[124,-45],[-124,-45]];
  let best;
  for(const [dx,dy] of offsets){
   const u=clamp(px+dx,left+margin,right-margin),v=clamp(py+dy,top+margin,bottom-margin);
   const half=opts.corner?8:row?12:16;
   const dot=[u-half,v-half,u+half,v+half];
   const mx=clamp(u-labelW/2,left+2,right-labelW-2);
   const ends=[[mx,v-39],[mx,v+19]];
   const sides=[[u+17,v-10],[u-labelW-17,v-10]];
   const labels=!opts.name?[[u,v]]:row||kind==='stand'?sides.concat(ends):ends.concat(sides);
   for(const [tx,ty] of labels){
    const captionRect=[tx,ty,tx+labelW,ty+20];
    const spill=opts.name&&(tx<left||ty<top||tx+labelW>right||ty+20>bottom);
    const collides=(a,b)=>a[0]<b[2]+3&&b[0]<a[2]+3&&a[1]<b[3]+3&&b[1]<a[3]+3;
    let cost=spill?12:0;
    for(const r of occupied){
     if(collides(dot,r))cost+=r.pin?100:25;
     if(opts.name&&collides(captionRect,r))cost+=r.pin?20:2;
    }
    if(!best||cost<best.cost)best={cost,u,v,tx,ty,dot,captionRect};
    if(!cost)break;
   }
   if(!best.cost)break;
  }
  const {u,v,tx,ty,dot,captionRect}=best;
  dot.pin=true;occupied.push(dot);
  if(opts.name)occupied.push(captionRect);
  if(!opts.corner&&Math.hypot(u-rawX,v-rawY)>3){
   line(x,y,u*1280/w,v*720/h,color,.96,'none');
   if(!proxy)lines.push(`<circle cx="${x}" cy="${y}" r="${3.3*1280/w}" fill="${color}" stroke="#162436" vector-effect="non-scaling-stroke"/>`);
  }
  const description=`${esc(label)} · ${Math.round(x)}, ${Math.round(y)}`;
  const tag=opts.name?`<span style="left:${tx-u}px;top:${ty-v}px;max-width:${labelW}px">${esc(caption)}</span>`:'';
  buttons.push(`<button type="button" data-drag="${kind}" ${proxy?'data-proxy':''} class="grip-pin ${opts.cls||''}" style="--pin:${color};left:${u}px;top:${v}px"
   title="${description}" aria-label="${esc(label)}">${icon(ic)}${tag}</button>`);
 };
 const finish=()=>{
  const html=(lines.length?'<svg class="edit-lines" viewBox="0 0 1280 720">'+lines.join('')+'</svg>':'')+buttons.join('');
  if(overlay.last!==html){overlay.innerHTML=html;overlay.last=html}
 };
 function handles(box){
  const {x,y,w:W,h:H,angle=0}=boundBox(box),a=angle*rad;
  const at=(u,v)=>{const [dx,dy]=turnPoint(u,v,a);return [x+dx,y+dy]};
  if(box.kind==='fx')point('slide',x,y,'移动效果','move',{cls:'fx-grab'});
  for(const [key,i,j,label] of [['nw',-1,-1,'左上'],['ne',1,-1,'右上'],['sw',-1,1,'左下'],['se',1,1,'右下']]){
   const [X,Y]=at(W*i/2,H*j/2);
   if(X<-.001||X>1280.001||Y<-.001||Y>720.001)continue;
   point(key,X,Y,label+'角缩放',null,{cls:'corner',corner:true});
  }
  const [topX,topY]=at(0,-H/2),offset=26*720/h;
  const [tx,ty]=at(0,-H/2-offset);
  const outside=ty<12*720/h||tx<10*1280/w||tx>1280-10*1280/w||ty>720-12*720/h;
  const [rx,ry]=outside?at(0,-H/2+offset):[tx,ty];
  line(topX,topY,rx,ry,'#e3efff',1,'none');
  point('rotate',rx,ry,'旋转 · 按住 Shift 吸附 15°','redo',{cls:'turn'});
 }
 return {line,point,handles,finish};
}
function armyGuides(d){
 const v=A.s.army,target=C.targetFor(v,A.s.actors);
 const light=pinColors.vanish,amber=pinColors.aim;
 const x=v.x+v.shift,y=v.bottom,k=clamp((v.top-v.y)/Math.max(1,y-v.y),.028,.98);
 const size=Math.min(655,Math.max(72,v.size*v.spread*.0047*Math.min(26,v.columns)*.46));
 const row=(u,scale)=>{
  if(v.shape==='blocks')u*=C.columnScale(v,u*scale);
  return [v.x+(v.shift+u)*scale,v.y+(y-v.y)*scale+v.tilt*.01*u*scale*scale];
 };
 for(const u of [-size,0,size])d.line(v.x,v.y,...row(u,1),light,.84);
 for(const j of [1,k])d.line(...row(-size,j),...row(size,j),light,.93,'none');
 d.line(0,v.y,1280,v.y,light,.5,'3 4');
 const [farX,farY]=row(0,k);
 d.line(farX,farY,farX+(farX>940?-155:155),farY,light,.87);
 d.point('vanish',v.x,v.y,'消失点','focus',{name:true});
 if(target){
  for(const u of [-.86,0,.86])d.line(...row(size*u,.65),target.x,target.y,amber,.84,'4 4');
  d.point('aim',target.x,target.y,target.id?'跟随 '+target.name:'朝向目标','move',{name:true});
 }
 d.point('far',farX+(farX>940?-155:155),farY,'远排','grip',{cls:'row-pin',name:true});
 d.point('near',x,y,'前排','grip',{cls:'row-pin',name:true});

}
A.drawControls=(hover,hide=false)=>{
 const pose=A.directPose?.enabled2D();
 const on=!hide&&!!A.frame&&!!A.s&&A.showGuides;
 $('guides-btn').setAttribute('aria-pressed',String(A.showGuides));
 A.directPose?.paint2D(hide);
 extra.innerHTML='';
 overlay.hidden=!on||pose;
 if(A.layerOrder.sampling()){
  outline.hidden=overlay.hidden=true;
  $('cursor-tip').textContent='点击表面取距离 · Shift 放到表面前方 · Esc 取消';return;
 }
 if(pose){outline.hidden=true;return}
 if(on&&A.canvasStand.active()){
  const ids=new Set(A.chosen()),d=diagram();
  extra.innerHTML=A.frame.boxes.filter(b=>ids.has(b.uid)).map(b=>A.markupBox(b,'')).join('');
  outline.hidden=true;A.canvasStand.guides(d);d.finish();return;
 }
 if(on&&A.many()){
  const ids=new Set(A.chosen());
  extra.innerHTML=A.frame.boxes.filter(b=>ids.has(b.uid)).map(b=>A.markupBox(b,A.positionLocked(b.uid)?'fixed':'')).join('');
  outline.hidden=overlay.hidden=true;$('cursor-tip').textContent='已选 '+ids.size+' 项 · 拖动一起移动';return;
 }
 if(!on){outline.hidden=true;if(!hide)$('cursor-tip').textContent='按 H 显示控制点';return}
 const d=diagram(),army=A.selection==='army'&&A.right==='object';
 if(A.maskGuides(d)){outline.hidden=true;d.finish();return}
 const active=selection();
 const selected=active&&(A.right==='look'||A.step!=='templates'||A.directPick);
 if(selected){reframe(active.box,true);if(!A.positionLocked(A.selection)||A.right==='look')d.handles(active.box)}
 else reframe(!army&&A.right==='object'?A.frame.boxes.find(b=>b.uid===hover):null,false);
 let tip='拖动人物或元素';
 if(A.right==='look'){
  const [x,y]=A.lightPin();
  d.line(...centerOfLight(),x,y,pinColors.light,.88,'4 5');
  d.point('light',x,y,A.s.light.source==='point'?'主光源':'平行光','sun',{name:true,cls:'lamp'});
  tip='拖太阳调整主光';
 }else if(A.selection==='bg'&&A.s.duel?.enabled){
  const lines=C.splitLines(A.s.duel),index=A.splitIndex();
  for(const [i,split] of lines.entries()){
   const current=i===index,suffix=i?'-'+i:'';
   d.point('split-center'+suffix,C.seamX(split,360),360,lines.length>1?'线 '+(i+1):'分界位置','move',{name:true});
   if(current)d.point('split-angle'+suffix,C.seamX(split,114),114,'角度','redo',{name:true});
  }
  tip='中点移动分隔线 · 上方圆点旋转 · Shift 吸附';
 }else if(A.pinned(A.selection)){
  tip='按 G 移动 3D 站位 · 按 P 调整动作';
 }else if(A.locked(A.selection)){
  tip='已锁定画布操作 · L 解锁';
 }else if(army&&A.s.army.show){
  armyGuides(d);tip='蓝色调透视 · 橙色调朝向';
 }else if(selected){
  tip='拖角缩放 · 拖圆点旋转';
  if(active.box.platform){
   const {stand,top}=active.box;
   for(let i=0;i<4;i++)d.line(...top[i],...top[(i+1)%4],pinColors.stand,.75,'4 4');
   d.point('stand',...stand,'站脚点','feet',{name:true});
   tip='拖脚印调站位 · Shift 吸附格心';
  }
  if(active.box.kind==='actor'&&active.target.facing==='point'){
   const a=active.target;
   d.line(a.x,a.y,a.targetX,a.targetY,pinColors.aim,.92,'4 4');
   d.point('actor-aim',a.targetX,a.targetY,'朝向目标','focus',{name:true});
   tip=A.aimPick?'在画面上点选目标':'拖橙色靶心调整朝向';
  }
  if(active.box.kind==='actor'&&A.step==='actors'&&A.tab==='gear'&&active.target[A.hand]!=='none'){
   const p=A.frame.anchors.get(active.target.id)[A.hand];
   d.point('grip',p[0],p[1],A.hand==='right'?'右手握点':'左手握点','move',{name:true});
   tip='拖青色点微调握持';
  }
 }
 if($('footprints').hidden)$('cursor-tip').textContent=tip;
 d.finish();
};
const corners={nw:[-1,-1],ne:[1,-1],sw:[-1,1],se:[1,1]};
A.startControl=(op,x,y,before,proxy=false)=>{
 const base={op,before,startX:x,startY:y};
 const v=A.s.army;
 if(op.startsWith('mask-')){
  const mask=A.maskDrag(op,x,y);return mask?{...base,...mask}:null;
 }
 if(op==='light'){const p=A.lightPin();return {...base,initial:proxy?[x,y,p[2]]:p}}
 if(op.startsWith('split-')&&A.s.duel?.enabled){
  const [,tool,n]=op.split('-'),index=Number(n)||0,split=C.splitLines(A.s.duel)[index];if(!split)return null;
  if(index!==A.splitIndex())A.chooseSplit(index);
  return {...base,op:'split-'+tool,index,initial:[split.center,split.angle]};
 }
 if(A.right!=='look'&&A.positionLocked(A.selection))return null;
 if(op==='vanish')return {...base,initial:proxy?[x,y]:[v.x,v.y]};
 if(op==='aim'){
  const t=C.targetFor(v,A.s.actors);return {...base,initial:proxy?[x,y]:[t.x,t.y]};
 }
 if(op==='far'||op==='near')return {...base,initial:[proxy&&op==='near'?x-v.x:v.shift,proxy?y:op==='far'?v.top:v.bottom]};
 const active=selection();if(!active)return null;
 const {target:t}=active, b=boundBox(active.box);
 const angle=b.angle||0;
 if(op==='stand'&&b.platform)return {...base,box:b,target:t,initial:proxy?[x,y]:b.stand};
 if(op==='actor-aim')return {...base,target:t,initial:proxy?[x,y]:[t.targetX,t.targetY]};
 if(op==='grip')return {...base,axis:b.sprite.axes[A.hand],rot:angle,scale:t.size/32,hand:A.hand,values:{...t.hands[A.hand]},target:t};
 const size=b.kind==='actor'?'size':'width',rotation=b.kind==='actor'?'rotation':'angle';
 const drag={...base,target:t,box:b,x:t.x,y:t.y,size,rotation,value:t[size],angle:b.pov?t.angle:angle};
 if(op==='rotate')drag.startAngle=Math.atan2(y-b.y,x-b.x)/rad;
 if(corners[op]){
  const [i,j]=corners[op],vector=turnPoint(i*b.w,j*b.h,angle*rad);
  drag.vector=vector;drag.origin=[b.x-vector[0]*.5,b.y-vector[1]*.5];
 }
 return drag;
};
function syncControls(){
 const props=$('properties');
 for(const el of props.querySelectorAll('input[type=number][data-field]')){
  const [obj,key]=A.scope(el.dataset.field),v=obj?.[key];
  if(v!=null&&el.value!==String(v)){el.value=v;A.synchronise(el,v)}
 }
}
A.moveControl=(d,x,y,e)=>{
 const v=A.s.army,l=A.s.light,dx=x-d.startX,dy=y-d.startY;
 const t=d.target,[u,w,z]=d.initial||[0,0,0],op=d.op;
 if(op.startsWith('mask-')){A.moveMaskPoint(d,dx,dy);return}
 if(op==='split-center'){
  const center=u+dx/12.8;
  C.moveSplit(A.s.duel,d.index,'center',Math.round(e.shiftKey?center/5:Math.abs(center-50)<1?50:center)*(e.shiftKey?5:1));
 }else if(op==='split-angle'){
  const angle=Math.atan2(246*Math.tan(w*rad)+dx,Math.max(2,246-dy))/rad;
  C.moveSplit(A.s.duel,d.index,'angle',Math.round(angle/(e.shiftKey?5:1))*(e.shiftKey?5:1));
 }else if(op==='stand'){
  const [U,V]=C.platformStandAt(t,d.box,u+dx,w+dy,e.shiftKey);
  C.movePlatformStand(t,A.s,U,V,d.box.middle);
 }else if(op==='light')A.placeLight(clamp(u+dx,0,1280),clamp(w+dy,0,720),z);
 else if(op==='actor-aim'){
  t.targetX=Math.round(clamp(u+dx,0,1280));t.targetY=Math.round(clamp(w+dy,0,720));
 }else if(op==='aim'){
  v.facing='point';
  v.targetX=Math.round(clamp(u+dx,0,1280));v.targetY=Math.round(clamp(w+dy,0,720));
 }else if(op==='vanish'){
  v.x=Math.round(clamp(u+dx,-360,1640));
  v.y=Math.round(clamp(w+dy,-360,v.top-4));
 }else if(op==='near'){
  v.bottom=Math.round(clamp(w+dy,v.top+4,950));v.shift=Math.round(clamp(u+dx,-800,800));
 }else if(op==='far')v.top=Math.round(clamp(w+dy,Math.max(0,v.y+4),Math.min(720,v.bottom-4)));
 else if(op==='grip'){
  // Back-project the screen delta into the moving wrist frame at fixed
  // viewing depth. A 3-axis numerical adjustment remains available too.
  const [U,V]=turnPoint(dx,dy,-d.rot*rad);
  if(dx||dy)t.hands[d.hand].auto=false;
  d.axis.forEach(([a,b],i)=>{
   const f='xyz'[i];
   t.hands[d.hand][f]=Math.round(clamp(d.values[f]+(a*U+b*V)/d.scale,-12,12)*10)/10;
  });
 }else if(op==='slide'){
  t.x=Math.round(clamp(d.x+dx,-1300,2600));t.y=Math.round(clamp(d.y+dy,-1100,1850));
 }else if(op==='rotate'){
  const angle=(d.box.kind==='fx'?d.box.angle:d.angle)+Math.atan2(y-d.box.y,x-d.box.x)/rad-d.startAngle;
  t[d.rotation]=signed((e.shiftKey?Math.round(angle/15)*15:angle)+(d.box.kind==='fx'?d.angle-d.box.angle:0));
  if(d.box.kind==='actor'||d.box.pov){
   const [ox,oy]=turnPoint(d.x-d.box.x,d.y-d.box.y,(t[d.rotation]-d.angle)*rad);
   t.x=e.altKey?d.x:Math.round(d.box.x+ox);t.y=e.altKey?d.y:Math.round(d.box.y+oy);
  }
 }else if(d.vector){
  const [a,b]=d.vector,actor=d.box.kind==='actor';
  const fraction=1+(dx*a+dy*b)/Math.max(1,a*a+b*b)*(e.altKey?2:1);
  t[d.size]=Math.round(clamp(d.value*fraction,actor?55:12,actor?1550:d.box.platform?3600:2800));
  if(d.box.platform)delete t.blockScale;
  const factor=t[d.size]/d.value;
  const pivot=actor?[d.x,d.y]:d.box.pivot||[d.box.x,d.box.y];
  if(d.box.platform&&t.bind){syncControls();return}
  t.x=Math.round(clamp(d.x+(e.altKey?0:(pivot[0]-d.origin[0])*(factor-1)),-2800,3300));
  t.y=Math.round(clamp(d.y+(e.altKey?0:(pivot[1]-d.origin[1])*(factor-1)),-2800,3300));
 }
 if(t?.facing==='point')C.syncActorFacing(t);
 syncControls();
};
})();
