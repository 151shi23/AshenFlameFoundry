/* All geometry is authored at 1280 × 720. The same compositor drives thumbnails,
   the stage, layer exports and the final full-resolution render. */
(() => {
'use strict';
const C=window.CoverStudio;
// The studio, gallery and downloadable table share the authored foot positions.
const plates=C.local.plates;
C.plateByRef=Object.fromEntries(plates.map(p=>[p.ref,p]));
C.layoutAliases={};
C.lightPresets=[
 ['original','自然',-39,48,77,44,4,106,103,'#fff6e9'],
 ['hero','明亮主角',35,56,77,60,14,117,108,'#fff2dc'],
 ['warm','夕照',55,23,69,65,19,113,108,'#ffbb70'],
 ['ice','冷月',-45,57,62,68,20,104,112,'#8ecfff'],
 ['flame','熔岩',64,27,62,83,24,125,116,'#ff8545'],
 ['violet','末影',-60,33,68,67,28,121,112,'#d09aff']
].map(([id,name,angle,elevation,ambient,key,vignette,saturation,contrast,tint])=>({id,name,angle,elevation,ambient,key,vignette,saturation,contrast,tint}));
C.armorSet=mat=>Object.fromEntries(Object.keys(C.gearSlots).map(k=>[k,mat]));
C.plateLight=plate=>({...C.lightDefaults,...C.lightPresets[0],bloom:7,...plate?.lighting,...C.coverSetups[plate?.ref]?.light});
C.prepareActors=state=>{
 const b=state.background;
 const items=C.prepareItems([...state.actors.flatMap(a=>[a.left,a.right]),...(state.labels||[]).filter(d=>d.id==='resource-icon'||d.id==='first-person').map(d=>d.resource),state.army.item,state.army.left,...(b?.view?.teams||[]).flatMap(t=>[t.item,t.left])]);
 const capes=state.actors.filter(a=>a.cape&&!a.elytra&&Object.hasOwn(C.vanilla.capes,a.cape)).map(a=>a.cape);
 const cloth=[...new Set(capes)].map(id=>C.vanilla.loadCape(id).catch(()=>{
  C.app?.toast?.('披风未载入，可在「人物 → 装备」里重新选择。',true);
 }));
 const needRidges=state.ref==='J004'||(b?.kind==='plate'&&b.ref==='J005'&&b.snow!=null);
 const headgear=state.actors.map(a=>a.headItem?.key).filter(Boolean);
 return Promise.all([items,headgear.length&&C.prepareHeadItems(headgear),...cloth,needRidges&&C.prepareRidges(),C.gameUI?.prepare(state.labels||[])]);
};
C.loadBackdrop=async state=>{
 const b=state.background;
 if(b.kind==='plate')return C.loadPlate(b.ref);
 return C.images.get(b.file)||null;
};
const coloredMasks=new WeakMap();
function tinted(mask,color){
 const cached=coloredMasks.get(mask);
 if(cached?.color===color)return cached.image;
 const image=C.canvas(mask.width,mask.height),ctx=image.getContext('2d',{willReadFrequently:true});
 ctx.drawImage(mask,0,0);ctx.globalCompositeOperation='source-in';
 ctx.fillStyle=color;ctx.fillRect(0,0,mask.width,mask.height);
 coloredMasks.set(mask,{color,image});return image;
}
// A tiny, reusable premultiplied footprint. Fractional radii matter here:
// a contact shadow is only a few pixels high at thumbnail size. Rasterise
// its coverage once, before compositing against the photographic backdrop.
const ovals=new Map();
let ovalArea=0;
function blurMask(mask,w,h,sigma){
 if(sigma<.12)return;
 const tmp=new Float32Array(w*h);
 // Three sliding-window passes approximate a Gaussian. Interpolate the
 // two adjacent kernels to keep their variance continuous while dragging.
 const r=Math.floor((Math.sqrt(1+4*sigma*sigma)-1)*.5);
 const t=C.clamp((sigma*sigma-r*(r+1))/(2*(r+1)));
 const outer=t/(2*r+3),middle=(1-t)/(2*r+1)+outer;
 function pass(src,dst,len,rows,step,line){
  for(let i=0,start=0;i<rows;i++,start+=line){
   let sum=0;
   for(let j=0;j<=r&&j<len;j++)sum+=src[start+j*step];
   for(let x=0,k=start;x<len;x++,k+=step){
    const left=x>r?src[k-(r+1)*step]:0,right=x+r+1<len?src[k+(r+1)*step]:0;
    dst[k]=middle*sum+outer*(left+right);
    sum+=right-(x>=r?src[k-r*step]:0);
   }
  }
 }
 for(let i=0;i<3;i++){pass(mask,tmp,w,h,1,w);pass(tmp,mask,h,w,w,1)}
}
function footprint(g,x,y,rx,ry,blur,scale,color){
 const factor=Math.min(1,384/(scale*(Math.max(rx,ry)+blur*3)));
 const unit=scale*factor;
 const X=Math.max(.25,Math.round(rx*unit*16)/16),Y=Math.max(.25,Math.round(ry*unit*16)/16);
 const sigma=Math.round(blur*unit*16)/16;
 const id=[X,Y,sigma,color].join(',');
 let image=ovals.get(id);
 if(!image){
  const W=Math.ceil(X+sigma*3+2),H=Math.ceil(Y+sigma*3+2),w=2*W,h=2*H;
  const alpha=new Float32Array(w*h);
  for(let row=Math.floor(H-Y);row<H+Y;row++){
   for(let t=0;t<4;t++){
    const v=(row+.125+.25*t-H)/Y;
    if(Math.abs(v)>=1)continue;
    const z=X*Math.sqrt(1-v*v);
    for(let j=Math.floor(W-z);j<W+z;j++){
     alpha[row*w+j]+=.25*(Math.min(j+1,W+z)-Math.max(j,W-z));
    }
   }
  }
  blurMask(alpha,w,h,sigma);
  image=C.canvas(w,h);
  const ctx=image.getContext('2d',{willReadFrequently:true});
  const data=ctx.createImageData(w,h),p=data.data,[r,g0,b]=C.rgb(color);
  for(let i=0;i<alpha.length;i++){
   p[i*4]=r;p[i*4+1]=g0;p[i*4+2]=b;p[i*4+3]=alpha[i]*255;
  }
  ctx.putImageData(data,0,0);
  while(ovals.size&&(ovalArea+w*h>2200000||ovals.size>=96)){
   const key=ovals.keys().next().value,old=ovals.get(key);
   ovalArea-=old.width*old.height;ovals.delete(key);
  }
  ovals.set(id,image);ovalArea+=w*h;
 }
 const w=image.width/unit,h=image.height/unit;
 g.drawImage(image,x-w/2,y-h/2,w,h);
}
// For a platform viewed from below the far side of a boot should not
// leave a sliver of sky visible. Mask only this figure, never a foreground
// actor or an unrelated annotation. A dragged figure off the ledge is free.
C.ledgeAt=(plate,a,sprite)=>{
 if(!plate||!sprite||Math.abs(a.rotation||0)>30)return null;
 const pillar=plate.clip&&a.onPillar;
 const top=pillar?plate.clip.slice(0,3):plate.upper?.slice(2).reverse();
 if(!top||a.x<top[0][0]||a.x>top.at(-1)[0])return null;
 const height=x=>{
  const i=top.length===3&&x>top[1][0]?1:0;
  const [x1,y1]=top[i],[x2,y2]=top[i+1];
  return y1+(y2-y1)*C.clamp((x-x1)/(x2-x1));
 };
 const sc=a.size/32;
 if(Math.abs(a.y-height(a.x))>Math.max(6,sc*1.22))return null;
 // Derive how much of the sole must be hidden from the projected corners.
 // A lifted foot is not pulled back to the ground by this adjustment.
 let drop=0;
 for(const foot of sprite.soles){
  const low=Math.min(...foot.map(q=>q[1]));
  if(low-sprite.low>1.25)continue;
  for(const [x,y] of foot)if(y-low<.92){
   drop=Math.max(drop,height(a.x+x*sc)-a.y+(y-sprite.low)*sc+1.25);
  }
 }
 return {top,drop:Math.min(sc*1.8,drop),pillar:!!pillar};
};
// A ledge can move the painted figure a few pixels below the placement handle.
// When replacing only the photo, keep that offset, including zero. Otherwise a
// new ledge can also silently move a head-bound nameplate. Explicit snapping
// releases the corresponding foot lock.
function standingOn(box,a){
 if(!box.platform||!a.sceneLens&&a.layer2d==='under'||C.maskedAt(box.mask,a.x,a.y))return false;
 return C.pointInPolygon(box.top,a.x,a.y)||Math.hypot(a.x-box.stand[0],a.y-box.stand[1])<.5;
}
C.keepFeet=(state,frame)=>{
 const b=state.background,p=C.framedPlate(b);
 return Object.fromEntries(state.actors.map(a=>{
  let drop=b.keptFeet?.[a.id];
  if(drop==null&&frame?.boxes.some(q=>standingOn(q,a)))drop=0;
  if(drop==null&&(p?.upper||p?.clip)){
   // In background-only view the frame has no actors.
   const sprite=frame?.boxes.find(q=>q.kind==='actor'&&q.uid===a.id)?.sprite||C.actorRender(a,Math.min(3600,Math.max(a.size,Math.min(1312,a.size*1.7))));
   drop=C.ledgeAt(p,a,sprite)?.drop;
  }
  return [a.id,drop||0];
 }));
};
C.clipLedge=(g,edge)=>{
 if(!edge)return;
 const {top}=edge;
 g.beginPath();g.rect(-4096,-4096,9472,8912);
 g.moveTo(...top[0]);for(const p of top.slice(1))g.lineTo(...p);
 g.lineTo(top.at(-1)[0],4140);g.lineTo(top[0][0],4140);g.closePath();
 g.clip('evenodd');
};
// Distance from a projected sole edge, weighted by its actual height
// above the support plane. The contact band follows the heel and toe
// even in oblique views. Raised corners on a moving foot fade out.
const contactCache=new WeakMap();
function contactMask(g,sprite,feet,angle,res,color,power){
 if(!power)return;
 const unit=C.clamp(Math.ceil(res),8,32);
 const id=[angle,unit,color].join('/');
 let entry=contactCache.get(sprite);
 if(entry?.id!==id){
  const all=feet.flat(),lowest=Math.max(...all.map(p=>p[1]));
  const lift=angle?lowest-Math.max(...all.map(p=>p[1]-p[2])):Infinity;
  const lines=[];
  for(const foot of feet){
   for(let j=0;j<4;j++){
    const [x,y,h]=foot[j],[u,v,b]=foot[(j+1)%4];
    const A=angle?Math.max(h,(lowest-y-lift)*.85):h;
    const B=angle?Math.max(b,(lowest-v-lift)*.85):b;
    if(Math.min(A,B)>2.2)continue;
    lines.push([x,y,u,v,A,B]);
   }
  }
  if(!lines.length)return;
  const xs=lines.flatMap(p=>[p[0],p[2]]),ys=lines.flatMap(p=>[p[1],p[3]]);
  const x=Math.min(...xs)-2.6,y=Math.min(...ys)-1.8;
  const w=Math.ceil((Math.max(...xs)+2.6-x)*unit),h=Math.ceil((Math.max(...ys)+1.8-y)*unit);
  const img=C.canvas(w,h),ctx=img.getContext('2d'),frame=ctx.createImageData(w,h);
  const alpha=frame.data,[red,green,blue]=C.rgb(color);
  for(const [ax,ay,bx,by,A,B] of lines){
   const dx=bx-ax,dy=by-ay,denom=.55*dx*dx+dy*dy||1;
   const left=Math.max(0,Math.floor((Math.min(ax,bx)-x-2.6)*unit)),right=Math.min(w,Math.ceil((Math.max(ax,bx)-x+2.6)*unit));
   const top=Math.max(0,Math.floor((Math.min(ay,by)-y-1.8)*unit)),bottom=Math.min(h,Math.ceil((Math.max(ay,by)-y+1.8)*unit));
   for(let j=top;j<bottom;j++){
    const q=y+(j+.5)/unit-ay;
    for(let i=left,index=(j*w+i)*4;i<right;i++,index+=4){
     const p=x+(i+.5)/unit-ax,t=C.clamp((.55*p*dx+q*dy)/denom);
     const X=p-t*dx,Y=q-t*dy,d=.55*X*X+Y*Y;
     if(d>3.2)continue;
     const elevation=Math.max(0,A+(B-A)*t);
     const strong=.67*C.clamp(1-elevation*1.7)*Math.exp(-d*13);
     const soft=.48*C.clamp(1-elevation*.48)*Math.exp(-d*1.28);
     const value=(strong+soft)*255;
     if(value<=alpha[index+3])continue;
     alpha[index]=red;alpha[index+1]=green;alpha[index+2]=blue;alpha[index+3]=value;
    }
   }
  }
  ctx.putImageData(frame,0,0);
  entry={img,id,x,y,w:w/unit,h:h/unit};
  if(w*h<900000)contactCache.set(sprite,entry);
 }
 g.globalAlpha=power;g.drawImage(entry.img,entry.x,entry.y,entry.w,entry.h);
}
function ground(g,a,sprite,l,k,plate,ledge=null){
 if(!a.shadow||l.shadowMode==='none')return;
 const sc=a.size/32,opacity=C.clamp(l.shadow*a.shadow*.0001);
 const drop=a.shadowDrop||0,x0=a.x+(a.shadowShift||0),y0=a.y+drop;
 const color=l.shadowColor||'#100e21',mode=l.shadowMode;
 g.save();
 if(ledge?.pillar){g.restore();return}
 if(ledge&&plate.upper){
  g.beginPath();plate.upper.forEach(p=>g.lineTo(...p));g.closePath();g.clip();
 }else if(plate?.floor?.length){
  g.beginPath();plate.floor.forEach(p=>g.lineTo(...p));g.closePath();
  if(g.isPointInPath(x0*k,(y0-4)*k))g.clip();
 }
 g.translate(x0,y0);g.scale(sc,sc);g.fillStyle=color;
 const dim=(l.shadowDepth??28)*.01,soft=(l.shadowSoft??5)*sc/17+Math.min(6,drop*.018);
 const blur=s=>g.filter=s>.18?'blur('+s*k+'px)':'none';
 const {ground,soles,low}=sprite;
 const r=(a.rotation||0)*Math.PI/180,c=Math.cos(r),s=Math.sin(r);
 const turn=(x,y)=>[x*c-y*s,y*c+x*s];
 const feet=soles.map(shoe=>shoe.map(([x,y,,height])=>[...turn(x,low-y),height]));
 const flat=feet.flat(),left=Math.min(...flat.map(p=>p[0])),right=Math.max(...flat.map(p=>p[0]));
 const edge=shoe=>Math.max(...shoe.map(p=>p[1]));
 const bottom=Math.max(...feet.map(edge));
 if(opacity&&mode==='cast'&&ground){
  const [x,y]=turn(ground.offsetX,ground.offsetY);
  g.save();g.globalAlpha=opacity;blur(soft);
  g.translate(x,y);g.scale(ground.scale,ground.scale*dim);
  g.translate(-ground.x,-ground.z);
  g.transform(...ground.transform);
  g.drawImage(tinted(ground.mask,color),0,0);g.restore();
 }else if(opacity&&mode==='round'){
  g.globalAlpha=opacity;
  const width=9.65*(l.shadowLength??100)*.01;
  if(sprite.recumbent){
   const y=flat.reduce((total,p)=>total+p[1],0)/flat.length;
   footprint(g,(left+right)*.5,y,Math.max(width,(right-left)*.52),Math.max(.75,dim*5.5),soft/sc,k*sc,color);
  }else footprint(g,(left+right)*.5,bottom-.72,width,Math.max(.48,dim*5.4),soft/sc,k*sc,color);
 }
 // Only a grounded actor makes contact. Keep that contact at its feet
 // even if the projected silhouette has been moved sideways.
 if(!drop){
  g.translate((a.x-x0)/sc,0);
  const strength=C.clamp((l.contact??75)*.01*a.shadow*.01);
  contactMask(g,sprite,feet,a.rotation||0,k*sc,color,strength);
 }
 g.restore();
}
C.drawGround=ground;

// Apply the same cover transform to shot coordinates, foot positions and masks.
function photoBox(bg,b){
 const stretch=Math.max(1280/bg.width,720/bg.height)*b.zoom/100;
 const w=bg.width*stretch,h=bg.height*stretch,ox=(1280-w)/2,oy=(720-h)/2;
 const pad=b.blur*2;
 return [ox+C.clamp(b.dx,ox,-ox)-pad,oy+C.clamp(b.dy,oy,-oy)-pad,w+2*pad,h+2*pad];
}
C.framedPlate=b=>{
 const p=b.kind==='plate'?C.plateByRef[b.ref]:null;
 if(!p||b.zoom===100&&!b.blur)return p;
 const [x,y,w,h]=photoBox(p,b),scale=b.zoom/100;
 const point=([u,v])=>[Math.round(x+w*u/1280),Math.round(y+h*v/720)];
 const stands=p.stands.map(([u,v,s,yaw])=>{
  const [px,py]=point([u,v]);
  // Retain a visible contact strip at the bottom of a cropped platform.
  // A genuinely off-camera stand is still rejected by the placement UI.
  return [px,py<720?Math.min(708,py):py,Math.min(1550,Math.round(s*scale)),yaw];
 });
 const lineup=p.army;
 const army=lineup?[...point(lineup),point([0,lineup[2]])[1],point([0,lineup[3]])[1]]:null;
 return {...p,stands,army,floor:p.floor.map(point),clip:p.clip?.map(point),upper:p.upper?.map(point)};
};
C.availableStand=([x,y])=>x>=18&&x<=1262&&y>=62&&y<=708;
// Keep one flattened photo at the current target size. Both presentation
// canvases and downloads then composite from the same decoded sRGB pixels.
let recentPhoto=null;
// Recover local contrast after resampling a plate. Operate on luminance
// only, cap the gain on high-contrast edges and keep the saved PNG intact.
function clarify(ctx,detail,k){
 if(!detail)return;
 const {width:w,height:h}=ctx.canvas,r=Math.max(1,Math.round(k));
 const frame=ctx.getImageData(0,0,w,h),p=frame.data;
 const y=new Uint8Array(w*h);
 for(let i=0,j=0;i<y.length;i++,j+=4)y[i]=(54*p[j]+183*p[j+1]+19*p[j+2]+128)>>8;
 const dy=w*r,scale=detail*.017;
 for(let v=r;v<h-r;v++){
  for(let i=v*w+r,end=(v+1)*w-r;i<end;i++){
   const u=i-dy,d=i+dy,j=i*4;
   const avg=(2*(y[u]+y[d]+y[i-r]+y[i+r])+y[u-r]+y[u+r]+y[d-r]+y[d+r])/12;
   const diff=y[i]-avg,delta=scale*diff*28/(28+Math.abs(diff));
   p[j]+=delta;p[j+1]+=delta;p[j+2]+=delta;
  }
 }
 ctx.putImageData(frame,0,0);
}
function directFrame(g,bg,b){
 return !b.toneAmount&&b.inMotion&&b.liveDepth===bg&&g.canvas.width===bg.width&&g.canvas.height===bg.height&&
  b.zoom===100&&!b.dx&&!b.dy&&!b.blur&&!b.detail&&!b.night&&!b.snow&&b.brightness===100&&b.saturation===100;
}
// Tint a plate exactly once, before entities, text or translucent effects.
// A single-colour ramp keeps the light and dark parts of a building legible.
function gradeBackground(ctx,b){
 if(!b.toneAmount)return;
 const {width:w,height:h}=ctx.canvas,amount=b.toneAmount/100;
 if(b.toneMode==='solid'){
  ctx.save();ctx.resetTransform();ctx.filter='none';ctx.globalCompositeOperation='source-atop';
  ctx.globalAlpha=amount;ctx.fillStyle=b.toneColor;ctx.fillRect(0,0,w,h);ctx.restore();return;
 }
 const data=ctx.getImageData(0,0,w,h),p=data.data,base=C.rgb(b.toneColor);
 const ramp=new Float32Array(768);
 for(let i=0;i<256;i++){
  const t=i/255,shade=.18+.82*Math.min(1,t/.54),high=Math.max(0,(t-.54)/.46)*.89;
  for(let c=0;c<3;c++)ramp[i*3+c]=(base[c]*shade+(255-base[c])*high)*amount;
 }
 const original=1-amount;
 for(let i=0;i<p.length;i+=4){
  const k=((54*p[i]+183*p[i+1]+19*p[i+2]+128)>>8)*3;
  p[i]=p[i]*original+ramp[k];p[i+1]=p[i+1]*original+ramp[k+1];p[i+2]=p[i+2]*original+ramp[k+2];
 }
 ctx.putImageData(data,0,0);
}
function drawPhoto(g,bg,b,k){
 if(!bg&&!b.toneAmount){g.fillStyle='#282d36';g.fillRect(0,0,1280,720);return}
 // A live terrain frame is already projected for this exact viewport.
 // Place its pixels once. Avoid flattening it as a resampled photograph
 // and evicting the 2D background from recentPhoto on every camera turn.
 if(bg&&directFrame(g,bg,b)){
  if(bg.framePixels)g.putImageData(bg.framePixels,0,0);
  else{g.save();g.resetTransform();g.drawImage(bg,0,0);g.restore()}
  return;
 }
 const key=[k,b.brightness,b.saturation,b.blur,b.zoom,b.dx,b.dy,b.detail,b.night,b.skyX,b.skyColor,b.snow,b.snow&&C.pack.key,b.toneAmount,b.toneMode,b.toneColor].join(',');
 if(!recentPhoto||recentPhoto.src!==bg||recentPhoto.key!==key){
  const photo=C.canvas(1280*k,720*k),ctx=photo.getContext('2d',{willReadFrequently:true});
  ctx.scale(k,k);ctx.imageSmoothingEnabled=true;ctx.imageSmoothingQuality=k>=1?'high':'medium';
  if(b.brightness!==100||b.saturation!==100||b.blur)ctx.filter='brightness('+b.brightness+'%) saturate('+b.saturation+'%) blur('+(b.blur*k)+'px)';
  if(bg){
   const box=photoBox(bg,b);
   ctx.drawImage(bg,...box);
   C.nightGrade(ctx,b,k);
   C.drawRidges(ctx,b,box);
   clarify(ctx,b.detail,k);
  }else{
   ctx.filter='none';ctx.fillStyle='#282d36';ctx.fillRect(0,0,1280,720);
  }
  gradeBackground(ctx,b);
  recentPhoto={src:bg,key,photo};
 }
 g.drawImage(recentPhoto.photo,0,0,1280,720);
}
function silhouette(g,bg,b,area,k){
 g.save();g.beginPath();area.forEach(p=>g.lineTo(p[0],p[1]));g.closePath();g.clip();drawPhoto(g,bg,b,k);g.restore();
}
C.fxPoints={head:'头顶',face:'脸部',center:'身体',feet:'脚下',right:'右手',left:'左手',rightTip:'右手物品末端',leftTip:'左手物品末端'};
C.resolvedFx=(f,anchors)=>{
 if(!f.bind)return f;
 const point=(id,key)=>{
  const points=anchors?.get(id);
  if(!points)return null;
  if(!Object.hasOwn(C.fxPoints,key))key='center';
  return points[key]||points[key.replace(/Tip$/,'')]||null;
 };
 const a=point(f.bind,f.anchor),b=f.pair?point(f.pair,f.pairAnchor):a;
 if(!a||!b)return null;
 const angle=f.angle+(f.pair&&f.align?Math.atan2(b[1]-a[1],b[0]-a[0])*180/Math.PI:0);
 return {...f,x:f.x+(a[0]+b[0])*.5,y:f.y+(a[1]+b[1])*.5,angle};
};
C.releaseFx=(f,points)=>{
 const pos=C.resolvedFx(f,points);
 Object.assign(f,{anchor:'free',bind:'',x:clampFx(pos?.x??640),y:clampFx(pos?.y??360)});
 if(pos)f.angle=Math.round(((pos.angle+540)%360)-180);
 delete f.pair;delete f.pairAnchor;delete f.align;
};
const clampFx=n=>C.clamp(Math.round(n),-4096,4096);
function drawEffect(g,pos,k,duel){
 const side=duel?.enabled&&pos.lane;
 if(side){g.save();C.clipLane(g,duel,side)}
 try{C.renderLayer(g,pos,pos.x,pos.y,k)}finally{if(side)g.restore()}
}
function effects(g,layers,behind,k,anchors,duel){
 for(const layer of layers)if(layer.visible&&!layer.occlusion&&layer.behind===behind){
  const pos=C.resolvedFx(layer,anchors);
  if(pos)drawEffect(g,pos,k,duel);
 }
}
C.resolvedLabel=(layer,actors)=>{
 if(C.isParticle(layer))return C.particleAnchored(layer,actors);
 if(!layer.bind)return layer;
 const target=actors.get(layer.bind);
 if(!target)return null;
 const [x,y]=layer.id==='platform'?target.feet:layer.id==='aim-ring'&&target.center?target.center:target.head;
 return {...layer,x:x+layer.x,y:y+layer.y};
};
/* Downsample the bright pass, blur it with a separable Gaussian and sample
   it back at the original pixel centres. The filter covers a fixed fraction
   of a thumbnail at every export size. All final colour arithmetic runs on
   the same sRGB pixels, including after restoring a saved project. */
function bloomField(data,width,height,live){
 // A small separable bright pass keeps the same spread while navigating.
 // The still preview and all downloads always use the full filter.
 const step=Math.max(1,live?Math.ceil(width/132):Math.round(width/320)),w=Math.ceil(width/step),h=Math.ceil(height/step);
 const sigma=14*width/(1280*step),radius=Math.ceil(3*sigma),table=new Float32Array(256);
 const values=new Float32Array(3*w*h),temp=new Float32Array(values.length);
 const kernel=new Float32Array(2*radius+1);
 let sum=0;
 for(let d=-radius;d<=radius;d++)sum+=kernel[d+radius]=Math.exp(-.5*(d/sigma)**2);
 for(let i=0;i<kernel.length;i++)kernel[i]/=sum;
 for(let i=0;i<256;i++)table[i]=C.clamp(((i-127.5)*1.85+127.5)*.75,0,255)/(255*step*step);
 for(let y=0;y<height;y++){
  let dst=Math.floor(y/step)*w*3;
  for(let x=0,j=y*width*4;x<width;x+=step,dst+=3){
   let r=0,g=0,b=0;
   for(let i=x,n=Math.min(x+step,width);i<n;i++,j+=4){
    const alpha=data[j+3]/255;
    r+=table[data[j]]*alpha;g+=table[data[j+1]]*alpha;b+=table[data[j+2]]*alpha;
   }
   values[dst]+=r;values[dst+1]+=g;values[dst+2]+=b;
  }
 }
 // Zero padding outside the image, matching the transparent canvas edges.
 for(let pass=0;pass<2;pass++){
  const src=pass?temp:values,dst=pass?values:temp;
  const step=pass?w*3:3;
  for(let y=0;y<h;y++)for(let x=0,k=y*w*3;x<w;x++,k+=3){
   let r=0,g=0,b=0;
   const start=Math.max(-radius,pass?-y:-x),end=Math.min(radius,pass?h-1-y:w-1-x);
   for(let t=start,i=k+step*start;t<=end;t++,i+=step){
    const f=kernel[t+radius];
    r+=src[i]*f;g+=src[i+1]*f;b+=src[i+2]*f;
   }
   dst[k]=r;dst[k+1]=g;dst[k+2]=b;
  }
 }
 return {step,w,h,values};
}
// Use the compositor for live contrast/saturation, never a CPU readback
// of the entire frame. Blur only the low-frequency bright pass. A still,
// 2D capture or PNG always receives the exact colour pass below.
C.presentView=(view,joined,live)=>{
 if(joined.bitmap){
  if(view.style.filter)view.style.filter='';
  try{view.getContext('2d').drawImage(joined.bitmap,0,0)}
  finally{joined.bitmap.close();joined.bitmap=null}
  return;
 }
 const g=joined.getContext('2d'),l=live&&joined.motionGrade;
 const filter=l&&(l.contrast!==100||l.saturation!==100)?'contrast('+l.contrast+'%) saturate('+l.saturation+'%)':'';
 if(view.style.filter!==filter)view.style.filter=filter;
 if(l?.bloom){
  const w=Math.min(224,joined.width),h=Math.round(w*joined.height/joined.width);
  const m=view.brightPreview??=C.canvas(w,h),small=view.liveMini??=C.canvas(w,h);
  if(small.width!==w||small.height!==h){small.width=w;small.height=h}
  // The source is already on the CPU. Downscale there to avoid a
  // full-resolution GPU upload followed by a blocking readback for bloom.
  const down=small.getContext('2d',{willReadFrequently:true});
  down.imageSmoothingEnabled=false;down.drawImage(joined,0,0,w,h);
  if(m.width!==w||m.height!==h){m.width=w;m.height=h}
  const ctx=m.getContext('2d',{willReadFrequently:true});
  ctx.save();ctx.clearRect(0,0,w,h);
  ctx.filter='contrast(185%) brightness(75%) blur('+(w*14/1280)+'px)';
  ctx.drawImage(small,0,0);ctx.restore();
  g.save();g.globalCompositeOperation='screen';g.globalAlpha=l.bloom/135;
  g.drawImage(m,0,0,joined.width,joined.height);g.restore();
 }
 if(view!==joined)view.getContext('2d').drawImage(joined,0,0);
};
C.gradeCover=(g,width,height,l,live=false)=>{
 const pixels=g.getImageData(0,0,width,height),p=pixels.data;
 const contrast=l.contrast/100,saturation=l.saturation/100,strength=l.bloom/135;
 const field=strength>0?bloomField(p,width,height,live):null;
 const values=field?.values,row=(field?.w||1)*3;
 for(let y=0;y<height;y++){
  let offset=0,fy=0,below=0;
  if(field){
   const yy=C.clamp((y+.5)/field.step-.5,0,field.h-1);
   offset=Math.floor(yy)*row;fy=yy-Math.floor(yy);
   below=fy>0?row:0;
  }
  for(let x=0,i=y*width*4;x<width;x++,i+=4){
   if(!p[i+3])continue;
   const r=p[i],b=p[i+2],green=p[i+1],lum=.213*r+.715*green+.072*b;
   const base=(lum-127.5)*contrast+127.5,m=contrast*saturation;
   let R=base+(r-lum)*m,G=base+(green-lum)*m,B=base+(b-lum)*m;
   if(field){
    const xx=C.clamp((x+.5)/field.step-.5,0,field.w-1),left=Math.floor(xx);
    const fx=xx-left,j=offset+3*left,k=fx>0?j+3:j,d=j+below,e=k+below;
    const A=(1-fx)*(1-fy)*strength,H=fx*(1-fy)*strength,V=(1-fx)*fy*strength,D=fx*fy*strength;
    R+=(255-R)*(values[j]*A+values[k]*H+values[d]*V+values[e]*D);
    G+=(255-G)*(values[j+1]*A+values[k+1]*H+values[d+1]*V+values[e+1]*D);
    B+=(255-B)*(values[j+2]*A+values[k+2]*H+values[d+2]*V+values[e+2]*D);
   }
   p[i]=R;p[i+1]=G;p[i+2]=B;
  }
 }
 if(l.lookGrade)C.extraGrade(p,l.lookGrade);
 g.putImageData(pixels,0,0);
};
// Integrate the actual lit cutout along a shutter path. The sharp original
// stays at the end of the path. Cache at a bounded working resolution so a
// very long trail on a 4K export cannot allocate another full-size canvas.
const trailCache=new WeakMap();
function motionTrail(g,sprite,a,x,y,scale,fast){
 const rad=(a.trailAngle??180)*Math.PI/180,length=(a.trailLength??27)*.32;
 const key=[rad,length,fast].join('/');
 let entry=trailCache.get(sprite);
 if(entry?.key!==key){
  const dx=Math.cos(rad)*length,dy=Math.sin(rad)*length;
  const b=sprite.bounds||{left:0,top:0,w:sprite.w,h:sprite.h};
  const w=b.w/sprite.sc,h=b.h/sprite.sc,pad=2.4;
  const W=w+Math.abs(dx)+pad*2,H=h+Math.abs(dy)+pad*2;
  const f=Math.min(sprite.sc,(fast?300:880)/Math.max(W,H));
  const u=pad-Math.min(0,dx),v=pad-Math.min(0,dy);
  const temp=C.canvas(Math.ceil(W*f),Math.ceil(H*f)),p=temp.getContext('2d');
  p.scale(f,f);p.globalCompositeOperation='lighter';
  const samples=fast?7:Math.max(12,Math.min(40,Math.ceil(length*2.7)));
  for(let i=1;i<=samples;i++){
   const t=i/samples;
   p.globalAlpha=(1.4-.8*t)/samples;
   p.drawImage(sprite.img,b.left,b.top,b.w,b.h,u+t*dx,v+t*dy,w,h);
  }
  const result=C.canvas(temp.width,temp.height),ctx=result.getContext('2d');
  ctx.filter='blur('+Math.max(.6,f*.49)+'px) saturate(155%)';
  ctx.drawImage(temp,0,0);
  entry={key,img:result,dx:b.left/sprite.sc-u,dy:b.top/sprite.sc-v,w:result.width/f,h:result.height/f};
  trailCache.set(sprite,entry);
 }
 const sc=sprite.sc/scale;
 g.save();g.globalAlpha*=a.trail*.01;
 g.drawImage(entry.img,x+entry.dx*sc,y+entry.dy*sc,entry.w*sc,entry.h*sc);
 g.restore();
}
// Each 2D band still follows the foot line. Subjects attached to a 3D
// camera always use scene depth, even after switching layouts.
const layerRank=a=>a.layer2d==='under'?-2:a.layer2d==='back'?-1:a.layer2d==='front'?1:0;
C.actorDrawOrder=(a,b)=>{
 if(a.sceneLens&&b.sceneLens)return !!a.motes-!!b.motes||!!b.stageBlock-!!a.stageBlock||b.sceneLens.forward-a.sceneLens.forward;
 if(a.sceneLens||b.sceneLens)return a.sceneLens?-1:1;
 return layerRank(a)-layerRank(b)||a.y-b.y;
};
// During a gesture the main light and hero update immediately. A dense
// formation can reuse its last frame until release. Full renders always
// request the exact current light and size.
let lastFormation=null;
// Resolve the lighting and sampling scale once for each independent actor.
// Preview and export use identical jobs. Only scheduling differs.
// Keep the renderer's support-before-passenger order. Inserting a layer
// just before its target preserves normal alpha blending, outlines and
// shadows. The async renderer must yield actors in this very same order.
function stackOrder(jobs,overlays=[]){
 if(!overlays.length&&!jobs.some(job=>!job.a.sceneLens&&job.a.occlusion))return jobs;
 const spatial=jobs.filter(job=>job.a.sceneLens);
 const index=new Map(spatial.map((job,i)=>[job.a.id,i]));
 const rank=job=>{
  if(job.a?.sceneLens)return index.get(job.a.id);
  const o=(job.a||job.label||job.fx).occlusion;
  if(o?.kind==='back')return -1;
  if(o?.kind==='under')return (index.get(o.id)??0)-.5;
  if(o?.kind==='depth')return spatial.length+1/(1+o.z);
  return spatial.length+2;
 };
 return [...jobs,...overlays].sort((a,b)=>rank(a)-rank(b));
}
C.coverJobs=(state,width=1280,solo='',interactive=false)=>{
 const k=width/1280,l=C.lookLight(state),light=C.lightFor(l);
 const titleParts=!solo&&state.labels.some(C.interleavedTitle);
 const jobs=C.sceneActors(state,solo).filter(a=>a.visible&&(!solo||a.id===solo||solo==='*'))
  .sort(C.actorDrawOrder).map(a=>{
  const actual=a.size*(interactive&&a.sceneLens?k:Math.max(.38,k));
  // Resolve hard diagonal silhouettes at higher sampling density without
  // blurring the source texture. Keep full-size frames and drag previews
  // within the per-actor raster budget.
  const height=interactive?Math.min(a.id==='hero'?348:236,actual):Math.min(3600,Math.max(actual,Math.min(1312,actual*1.7)));
  const side=!solo&&state.duel?.enabled&&a.lane;
  let lamp=side?C.laneLight(state.duel,side,l,a):l.source==='point'?C.lightFor(l,a):light;
  if(a.sceneLens){
   const v=state.background.view;
   lamp=C.stageLamp(lamp,v.cam);
   lamp=C.localStageLight(lamp,v,a.id);
  }
  if(titleParts&&!a.stageLabel)lamp={...lamp,titleParts:true};
  const cast=!solo&&a.shadow&&l.shadow&&(a.sceneLens?l.shadowMode!=='none':l.shadowMode==='cast'&&a.y<750);
  return {a,height,side,light:cast?lamp:{...lamp,skipProjection:true},interactive};
 });
 // Keep the exact same order in the compositing generator and export queue.
 const cross=!solo&&state.duel?.enabled&&state.duel.cross;
 if(!cross||cross==='none')return solo?jobs:stackOrder(jobs);
 for(const job of jobs)job.over=!!job.side&&(cross==='both'||cross===job.side);
 return stackOrder(jobs.filter(job=>!job.over).concat(jobs.filter(job=>job.over)));
};
const drawOne=job=>C.actorRender(job.a,job.height,job.light,job.interactive);
C.drawCover=(canvas,state,bg,width=1280,solo='',interactive=false,paint=drawOne)=>{
 const jobs=C.coverJobs(state,width,solo,interactive);
 const layers=compose(canvas,state,bg,width,solo,interactive,jobs,true);
 let current=layers.next();
 while(!current.done)current=layers.next(paint(current.value));
 return current.value;
};
// The generator pauses at a single compositing boundary per actor. This
// keeps masks, occlusion, labels and post-processing identical across paths.
function* compose(canvas,state,bg,width,solo,interactive,jobs,track){
 const k=width/1280,h=Math.round(720*k),boxes=[],anchors=new Map(),l=C.lookLight(state),light=C.lightFor(l),b=state.background;
 const plate=C.framedPlate(b),platforms=[],foreground=new Map();
 const sorted=jobs.map(job=>job.a);
 const underPlatform=a=>!a.sceneLens&&a.layer2d==='under';
 const lastUnder=sorted.findLast(underPlatform);
 const free=b.view?.stage?.length?state.labels.filter(d=>!C.placedStand(b,d)):state.labels;
 const labels=free.filter(d=>!d.occlusion||d.id==='platform');
 const overlays=solo?[]:[...state.fx.filter(f=>f.visible&&f.occlusion).map(fx=>({fx})),
  ...free.filter(d=>d.visible&&d.occlusion&&d.id!=='platform').map(label=>({label}))];
 const schedule=solo?jobs:stackOrder(jobs,overlays);
 const depth=!solo&&schedule.some(t=>!t.a?.sceneLens&&(t.a||t.fx||t.label).occlusion?.kind==='depth')?C.layerDepth(b,width,h):null;
 const earlyMarks=new Map();
 function marks(layer){
  for(const id of [layer.bind,layer.pair,layer.particleFrom,layer.particleTo]){
   if(!id)continue;
   if(anchors.has(id)){earlyMarks.set(id,anchors.get(id));continue}
   if(!earlyMarks.has(id)){
    const a=sorted.find(v=>v.id===id&&!v.stageLabel);
    if(a)earlyMarks.set(id,C.planMarks(a,b.keptFeet?.[id]));
    else if(C.isParticle(layer)){
     const mob=state.labels.find(o=>o.uid===id&&Object.hasOwn(C.mobs,o.id)&&o.visible);
     if(mob)earlyMarks.set(id,C.mobScreenMarks(mob));
    }
   }
  }
  return earlyMarks;
 }
 const receivers=new Set(sorted.filter(a=>a.stageBlock).map(a=>a.id));
 const spatial=jobs.filter(j=>j.a.sceneLens).length;
 let focus=!solo&&C.focusPlan(b.view,state.look);
 const teams=!solo&&b.view?.teams?.some(t=>t.visible&&t.points.length&&t.dim===b.view.dimension);
 let occupied=null;
 if(teams||spatial>1||spatial&&focus?.amount){
  // The next live frame supersedes the old one synchronously. Recycle
  // depth buffers only here, never across exports or async 2D renders.
  const count=width*h,reuse=b.inMotion?canvas.liveBuffers:null;
  const buffers=reuse?.z.length===count?reuse:{owner:new Uint8Array(count),z:new Float32Array(count)};
  if(reuse===buffers){buffers.z.fill(0);buffers.owner.fill(0)}
  if(b.inMotion)canvas.liveBuffers=buffers;
  occupied={index:0,lastBlock:0,k,w:width,h,...buffers};
 }
 if(canvas.width!==width)canvas.width=width;if(canvas.height!==h)canvas.height=h;
 const g=canvas.getContext('2d',{willReadFrequently:true});
 function finishDepth(){
  if(occupied?.casters)C.receiveStageShadows(g,b,l,occupied);
  if(focus?.amount)C.focusPass(g,width,h,b,focus,occupied,interactive);
  focus=null;
 }
 const coverage=!solo&&labels.some(C.interleavedTitle)?C.titleCoverage(width,h):null;
 function paintLabel(d){
  const clip=state.duel?.enabled&&d.lane;
  if(clip){g.save();C.clipLane(g,state.duel,d.lane)}
  try{
   const info=C.paintLabel(g,d,k,l,interactive,coverage);
   if(info)boxes.push(clip?{...info,duel:state.duel,lane:d.lane}:info);
  }finally{if(clip)g.restore()}
 }
 // When the crowd is the first layer over the live GPU terrain,
 // composite a copy of its pixels instead of a put/get round trip.
 const sharedPixels=teams&&bg?.framePixels&&directFrame(g,bg,b)&&!state.duel?.enabled&&
  !state.army.show&&!l.upperFade&&!state.fx.length&&!labels.length?bg.framePixels:null;
 g.save();if(!sharedPixels)g.clearRect(0,0,width,h);g.scale(k,k);
 if(!solo){
  const gradeDuel=state.duel?.enabled&&b.toneAmount;
  if(!sharedPixels)drawPhoto(g,bg,gradeDuel?{...b,toneAmount:0}:b,k);
  if(state.duel?.enabled){
   C.drawDuel(g,state.duel,k,!!bg);
   if(gradeDuel)gradeBackground(g,b);
  }
  // Sky layers pass behind the formation. Foreground creatures can still
  // overlap the ranks while being occluded by the main characters.
  for(const d of labels)if(d.visible&&d.behind&&d.behindCrowd&&!d.bind&&d.id!=='platform'){
   paintLabel(C.isParticle(d)?C.resolvedLabel(d,marks(d)):d);
  }
  if(state.army.show){
   const tag=JSON.stringify([C.pack?.key,plate?.ref,state.army,C.targetFor(state.army,state.actors)]);
   const prior=interactive&&lastFormation?.tag===tag?lastFormation:null;
   const grid=prior?.grid||C.crowd(state.army,light,Math.max(.48,k),plate?.ref,state.actors,interactive);
   if(!interactive&&width===1280)lastFormation={tag,grid,light};
   g.save();
   if(prior){
    const level=l=>l.ambient+.4*l.intensity;
    const f=level(light)/Math.max(.01,level(prior.light));
    if(Math.abs(f-1)>.02)g.filter='brightness('+C.clamp(f,.1,2.5)+')';
   }
   C.paintMasked(g,state.army.mask,ctx=>ctx.drawImage(grid,0,0,1280,720));g.restore();
   if(plate?.occluder?.length)silhouette(g,bg,b,plate.occluder,k);
  }
  if(l.upperFade>0){
   const fade=g.createLinearGradient(0,0,0,146);
   fade.addColorStop(0,'#01030a');fade.addColorStop(.55,'#01030a44');fade.addColorStop(1,'#01030a00');
   g.save();g.fillStyle=fade;g.globalAlpha=l.upperFade*.01;g.fillRect(0,0,1280,146);g.restore();
  }
  for(const fx of state.fx)if(fx.visible&&fx.behind&&fx.bind&&!fx.occlusion)marks(fx);
  effects(g,state.fx,true,k,earlyMarks,state.duel);
  for(const d of labels)if(d.visible){
   if(d.id==='platform'){
    const owner=d.bind&&state.actors.find(a=>a.id===d.bind&&a.visible);
    if((d.bind&&!owner)||!d.opacity)continue;
    const origin=owner?[owner.x,owner.y]:[0,0];
    const [mx,my]=C.platformLayout(d,origin).middle;
    const lighting=l.source==='point'?C.lightFor(l,{x:mx,y:my,size:0}):light;
    // From below, the front of the block covers part of the feet. Draw
    // it once, after its last supported figure, so transparency, masks
    // and pointer picking all agree and closer bystanders stay in front.
    if(d.tilt<=0||lastUnder){
     const shape={...C.platformLayout(d,origin),platform:true,mask:d.mask};
     const last=d.tilt<=0?sorted.findLast(a=>underPlatform(a)||standingOn(shape,a)):lastUnder;
     if(last){
      if(!foreground.has(last))foreground.set(last,[]);
      foreground.get(last).push([d,origin,k,lighting]);
      platforms.push(shape);continue;
     }
    }
    const box=C.drawPlatform(g,d,origin,k,lighting);
    boxes.push(box);platforms.push(box);
   }else if(d.behind&&!d.behindCrowd&&!d.bind){
    paintLabel(C.isParticle(d)?C.resolvedLabel(d,marks(d)):d);
   }
  }
 }
 if(teams)C.drawWorldTeams(g,b,l,k,occupied,interactive,sharedPixels);
 let lineDrawn=false;
 if(teams&&depth)depth.teams(occupied);
 for(const job of schedule){
  const {a,label,fx}=job,side=job.over?null:job.side;
  if(!lineDrawn&&job.over){C.duelSeam(g,state.duel,k);lineDrawn=true}
  const order=!solo&&!a?.sceneLens?(a||label||fx).occlusion:null;
  if(focus&&!a?.sceneLens&&order?.kind!=='back'&&order?.kind!=='under')finishDepth();
  const cut=depth&&order?.kind==='depth';
  if(cut){g.save();depth.clip(g,order.z)}
  if(label||fx){
   if(label){
    const layer=C.resolvedLabel(label,marks(label));
    if(layer){
     const before=boxes.length;paintLabel(layer);
     if(cut&&boxes.length>before)boxes.at(-1).plane=order.z;
    }
   }else{
    const pos=C.resolvedFx(fx,marks(fx));
    if(pos)drawEffect(g,pos,k,state.duel);
   }
   if(cut)g.restore();
   continue;
  }
  let sprite=yield job;
  const kept=b.keptFeet?.[a.id];
  const support=!underPlatform(a)&&platforms.findLast(p=>standingOn(p,a));
  const edge=!solo&&!support&&kept==null?C.ledgeAt(plate,a,sprite):null;
  const drop=kept??edge?.drop??0;
  const scale=sprite.sc*32/a.size;
  const x=a.x-sprite.anchors.feet[0]/scale,y=a.y+drop-sprite.anchors.feet[1]/scale;
  if(sprite.scene&&!solo){
   C.stageShadow(g,sprite,a,b,l,k,occupied);
   if(occupied){occupied.index++;if(a.id===focus?.id)occupied.focus=occupied.index;if(a.stageBlock)occupied.lastBlock=occupied.index}
   sprite=C.stageSurface(sprite,b,a,x,y,scale,occupied);
   if(sprite.hidden)continue;
   depth?.record(sprite,a,x,y,scale);
  }
  coverage?.record(a,sprite,x,y,scale,edge,side,state.duel);
  const outline=Math.ceil(a.outline*scale);
  const {img:shown,pad}=C.actorOutline(sprite,outline,a.stroke||'#ffffff',a);
  const angle=a.rotation||0,t=angle*Math.PI/180,c=Math.cos(t),s=Math.sin(t);
  if(side){g.save();C.clipLane(g,state.duel,side)}
  const local=(u,v)=>[a.x+(u-a.x)*c-(v-a.y)*s,a.y+(u-a.x)*s+(v-a.y)*c];
  C.paintMasked(g,a.mask,g=>{
   if(!solo&&!sprite.scene&&!support?.low&&a.y<750&&!C.maskedAt(a.mask,a.x,a.y)){
    g.save();
    if(support){
     g.beginPath();for(const p of support.top)g.lineTo(...p);
     g.closePath();g.clip();
    }
    const subject=kept?{...a,x:a.x-kept*s,y:a.y+kept*c}:a;
    if(!support&&b.view&&l.shadowMode!=='none')C.clipStageShadow(g,b,subject,receivers,interactive);
    ground(g,subject,sprite,l,k,support?null:plate,edge);
    g.restore();
   }
   g.save();if(a.stageLabel)g.globalAlpha*=a.stageAlpha*.01;C.clipLedge(g,edge);g.translate(a.x,a.y);g.rotate(t);
   if(a.trail>0&&a.trailLength>0)motionTrail(g,sprite,a,x-a.x,y-a.y,scale,interactive);
   if(a.depthBlur>0&&!interactive)g.filter='blur('+a.depthBlur*k+'px)';
   g.drawImage(shown,x-a.x-pad/scale,y-a.y-pad/scale,shown.width/scale,shown.height/scale);
   if(a.depthBlur>0)g.filter='none';
   if(sprite.fragments)for(const [dx,dy,sz,color] of sprite.fragments){
    const u=a.size/32;g.fillStyle=color;g.fillRect(x-a.x+dx*u,y-a.y+dy*u,sz*u,sz*u);
   }
   if(sprite.bloom){
    const {img,pad,step}=sprite.bloom;
    g.globalCompositeOperation='screen';
    g.drawImage(img,x-a.x-pad/scale,y-a.y-pad/scale,img.width*step/scale,img.height*step/scale);
   }
   g.restore();
  });
  if(side)g.restore();
  const points=Object.fromEntries(Object.entries(sprite.anchors).map(([key,pt])=>[key,local(x+pt[0]/scale,y+pt[1]/scale)]));
  if(edge||kept)points.feet=[a.x,a.y];
  anchors.set(a.id,points);
  const bounds=sprite.bounds||{left:0,top:0,w:sprite.w,h:sprite.h};
  const [cx,cy]=local(x+(bounds.left+bounds.w*.5)/scale,y+(bounds.top+bounds.h*.5)/scale);
  if(track)boxes.push({uid:a.id,kind:a.stageLabel?'label':'actor',x:cx,y:cy,w:bounds.w/scale,h:bounds.h/scale,angle,sprite,poseView:{yaw:a.yaw,pitch:a.pitch,roll:a.roll,stagePose:a.stagePose,lensShift:a.lensShift},mask:a.mask,duel:side?state.duel:null,lane:side});
  if(cut){
   if(track)boxes.at(-1).plane=order.z;
   g.restore();
  }
  for(const args of foreground.get(a)||[])boxes.push(C.drawPlatform(g,...args));
 }
 if(!solo){
  finishDepth();
  if(state.duel?.enabled)C.duelHaze(g,state.duel);
  effects(g,state.fx,false,k,anchors,state.duel);
  if(state.duel?.enabled&&!lineDrawn)C.duelSeam(g,state.duel,k);
  for(const [amount,y,extent] of [[l.lowerFade,720,-211]])if(amount>0){
   g.save();
   const fade=g.createLinearGradient(0,y,0,y+extent);
   fade.addColorStop(0,'#06040b');fade.addColorStop(.56,'#06040b70');fade.addColorStop(1,'#06040b00');
   g.globalAlpha=amount*.01;g.fillStyle=fade;g.fillRect(0,y,1280,extent);g.restore();
  }
  if(l.vignette>0){
   g.save();g.translate(640,360);g.scale(1,.66);
   const fade=g.createRadialGradient(0,0,194,0,0,794);fade.addColorStop(0,'#07051c00');fade.addColorStop(1,'#080c1c');
   g.fillStyle=fade;g.globalAlpha=l.vignette/100;g.fillRect(-640,-580,1280,1160);g.restore();
  }
 }
 g.restore();
 if(!solo){
  canvas.motionGrade=null;
  // Use the browser's low-latency approximation while a handle moves.
  // The still preview and every export share the same precise pass.
  if(interactive&&!l.lookGrade&&b.inMotion){
    canvas.motionGrade=l;
   }else if(interactive&&!l.lookGrade){
   const finish=l.saturation!==100||l.contrast!==100;
   if(finish||l.bloom){
    const copy=C.canvas(width,h),ctx=copy.getContext('2d',{willReadFrequently:true});
    ctx.drawImage(canvas,0,0);g.save();
    if(finish){
     g.filter='contrast('+l.contrast+'%) saturate('+l.saturation+'%)';
     g.drawImage(copy,0,0);g.filter='none';
    }
    if(l.bloom){
     g.globalCompositeOperation='screen';g.globalAlpha=l.bloom/135;
     g.filter='contrast(185%) brightness(75%) blur('+(k*14)+'px)';g.drawImage(copy,0,0);
    }
    g.restore();
   }
   }else if(l.saturation!==100||l.contrast!==100||l.bloom||l.lookGrade)C.gradeCover(g,width,h,l,interactive);
  if(state.light.referenceGrade)C.gradeReference?.(g,width,h,state);
  if(state.look?.kind==='cube'&&state.look.amount)C.lookupCube(g,width,h,state.look);
  g.save();g.scale(k,k);
  for(const d of labels)if(d.visible&&d.id!=='platform'&&(!d.behind||d.bind)){
   const layer=C.resolvedLabel(d,C.isParticle(d)?marks(d):anchors);if(!layer)continue;
   paintLabel(layer);
  }
  g.restore();
 }
 if(depth&&track)for(const box of boxes)if(box.plane)box.depthAt=depth.at;
 return {boxes,anchors,depthAt:depth?.at};
}
C.drawCoverLayers=compose;
C.pickAt=(boxes,x,y)=>{
 for(let i=boxes.length-1;i>=0;i--){
  const b=boxes[i],a=-(b.angle||0)*Math.PI/180;
  if(b.depthAt&&b.plane){const z=b.depthAt(x,y);if(z>0&&z<b.plane)continue}
  let u=Math.cos(a)*(x-b.x)-Math.sin(a)*(y-b.y);
  let v=Math.sin(a)*(x-b.x)+Math.cos(a)*(y-b.y);
  if(b.duel&&C.laneAt(b.duel,x,y)!==b.lane)continue;
  if(b.flip)u=-u;
  v-=u*(b.slant||0);
  if(Math.abs(u)>b.w/2||Math.abs(v)>b.h/2||C.maskedAt(b.mask,x,y))continue;
  if(b.hitTest&&!b.hitTest(x,y))continue;
  if(b.platform||b.cutout){
   const img=b.cutout||b.image,px=Math.floor((u/b.w+.5)*img.width),py=Math.floor((v/b.h+.5)*img.height);
   if(!img.getContext('2d').getImageData(px,py,1,1).data[3])continue;
  }
  if(b.sprite){
   const bounds=b.sprite.bounds||{left:0,top:0,w:b.sprite.w,h:b.sprite.h};
   const tx=bounds.left+Math.floor((u/b.w+.5)*bounds.w),ty=bounds.top+Math.floor((v/b.h+.5)*bounds.h);
   if(!b.sprite.alpha[(ty*b.sprite.w+tx)*4+3])continue;
  }
  return b;
 }
};
})();
