/* A still-camera depth pass. The voxel map and projected characters both
   store forward depth in blocks. Apply this before flat subjects and text. */
(()=>{
'use strict';
const C=window.CoverStudio,{clamp}=C;
C.newFocus=source=>({mode:'pack',amount:42,distance:6,...source});
C.validFocus=f=>f==null||!!(f&&['pack','off','subject','point','manual'].includes(f.mode)&&
 Number.isFinite(f.amount)&&f.amount>=0&&f.amount<=100&&Number.isFinite(f.distance)&&f.distance>=.1&&f.distance<=4096&&
 (f.mode!=='subject'||typeof f.id==='string'&&f.id.length<=100)&&
 (f.mode!=='point'||Array.isArray(f.at)&&f.at.length===3&&f.at.every(n=>Number.isFinite(n)&&Math.abs(n)<=6e7)&&
 typeof f.dim==='string'&&f.dim.length<=80));
function packFocus(look){
 if(look?.kind!=='iris'||!look.amount)return null;
 const o=C.lookValues(look);
 if(!(o.DOF??o.DEPTH_OF_FIELD))return null;
 return {amount:clamp((o.DOF_STRENGTH??o.DOF_INTENSITY??1)*.44,.06,1)*look.amount,far:!!o.DOF_FAR_BLUR_ONLY};
}
C.focusPlan=(v,look)=>{
 if(!v?.cam||!v.origin||!v.stage)return null;
 const f=v.focus||C.newFocus();
 if(f.mode==='off')return null;
 const fromPack=f.mode==='pack'?packFocus(look):null;
 if(f.mode==='pack'&&!fromPack)return null;
 const out={amount:fromPack?.amount??f.amount,z:f.distance,far:fromPack?.far||false};
 const p=fromPack?v.stage.find(s=>s.dim===v.dimension):f.mode==='subject'?v.stage.find(s=>s.id===f.id&&s.dim===v.dimension):null;
 if(p||f.mode==='point'&&v.dimension===f.dim){
  const at=(p||f).at.map((t,i)=>t-v.origin[i]);
  if(p){
   at[1]+=(p.raise||0)+p.height*(p.cut==='lower'?.125:p.cut==='upper'?.375:p.cut?.25:.6);
   out.id=p.id;
  }
  const q=C.projectPoint(v.cam,at);
  if(q.forward>.06){out.z=clamp(q.forward,.1,4096);out.aim=[q.x,q.y]}
  else out.away=true;
 }else if(fromPack)out.z=clamp(v.cam.distance||f.distance,.1,4096);
 else if(f.mode!=='manual')out.away=true;
 return out;
};
C.captureZ=(v,look)=>!!(v?.cam||v?.stage?.length||C.focusPlan(v,look)?.amount);
// Pre-filter progressively larger footprints. Sharp samples have no
// weight in this pyramid, so a focused face doesn't bleed into the sky.
function reduce(w,h,p,factors){
 const width=w+1>>1,height=h+1>>1,data=new Float32Array(width*height*4);
 for(let y=0,o=0;y<h;y+=2){
  for(let x=0;x<w;x+=2,o+=4){
   let r=0,g=0,b=0,a=0;
   for(let yy=y;yy<y+2&&yy<h;yy++){
    for(let xx=x;xx<x+2&&xx<w;xx++){
     const j=yy*w+xx,i=j*4;
     if(factors){
      const m=Math.min(1,factors[j]/32);
      r+=p[i]*m;g+=p[i+1]*m;b+=p[i+2]*m;a+=m;
     }else{
      r+=p[i];g+=p[i+1];b+=p[i+2];a+=p[i+3];
     }
    }
   }
   data[o]=r;data[o+1]=g;data[o+2]=b;data[o+3]=a;
  }
 }
 return {w:width,h:height,p:data};
}
function gather(rgb,level,x,y,factor){
 const {p,w,h}=level,u=clamp(x*level.scale-.5,0,w-1),v=clamp(y*level.scale-.5,0,h-1);
 const i=u|0,j=v|0,t=u-i,s=v-j,lo=(i+w*j)*4,hi=j+1<h?lo+4*w:lo,d=i+1<w?4:0;
 const a=(1-t)*(1-s),b=t*(1-s),c=(1-t)*s,e=t*s;
 const sum=p[lo+3]*a+p[lo+d+3]*b+p[hi+3]*c+p[hi+d+3]*e;
 if(!sum)return;
 const k=factor/sum;
 for(let q=0;q<3;q++)rgb[q]+=(p[lo+q]*a+p[lo+d+q]*b+p[hi+q]*c+p[hi+d+q]*e)*k;
 rgb[3]+=factor;
}
C.focusPass=(g,w,h,b,plan,occupied,fast=false)=>{
 const map=C.stageDepth(b);
 if(!plan?.amount||!map?.depth)return;
 const c=C.stageCrop(b),z=occupied?.z,owner=occupied?.owner,target=occupied?.focus;
 const u=1280/w,v=720/h,dx=map.width/(1280*c.scale),dy=map.height/(720*c.sy);
 const factors=new Uint8Array(w*h),columns=new Int32Array(w);
 const gain=plan.amount*2.55,limit=plan.z;
 for(let i=0;i<w;i++)columns[i]=clamp(Math.floor(((i+.5)*u-c.x)*dx),0,map.width-1);
 let maximum=0;
 for(let y=0,k=0;y<h;y++){
  const row=clamp(Math.floor(((y+.5)*v-c.y)*dy),0,map.height-1)*map.width;
  for(let x=0;x<w;x++,k++){
   if(target&&owner[k]===target)continue;
   const dist=z?.[k]||map.depth[row+columns[x]];
   const delta=dist>0?1-limit/dist:1;
   const strength=Math.round(clamp(((plan.far?delta:Math.abs(delta))-.055)*1.18)*gain);
   factors[k]=strength;
   if(strength>maximum)maximum=strength;
  }
 }
 if(!maximum)return;
 const image=g.getImageData(0,0,w,h),pixels=image.data;
 const levels=[],lo=new Uint8Array(256),weight=new Float32Array(256),mix=new Float32Array(256);
 const scale=w/1280*17/255;
 let last=0;
 for(let i=1;i<=maximum;i++){
  const radius=i*scale;
  const level=Math.max(0,Math.log2(radius*.62));
  lo[i]=fast?Math.round(level):Math.floor(level);
  weight[i]=fast?0:level-lo[i];
  mix[i]=Math.min(1,radius*.67);last=Math.max(last,lo[i]+(weight[i]>0?1:0));
 }
 let layer={w,h,p:pixels};
 for(let i=0;i<=last;i++){
  layer=reduce(layer.w,layer.h,layer.p,i?null:factors);
  layer.scale=1/(2<<i);levels.push(layer);
 }
 const rgb=new Float64Array(4);
 for(let y=0,k=0;y<h;y++){
  for(let x=0;x<w;x++,k++){
   const f=factors[k];if(!f)continue;
   const t=weight[f],l=lo[f];
   rgb[0]=rgb[1]=rgb[2]=rgb[3]=0;
   gather(rgb,levels[l],x+.5,y+.5,1-t);
   if(t)gather(rgb,levels[l+1],x+.5,y+.5,t);
   if(!rgb[3])continue;
   const blend=mix[f],a=blend/rgb[3];
   for(let i=0;i<3;i++)pixels[k*4+i]=pixels[k*4+i]*(1-blend)+rgb[i]*a;
  }
 }
 g.putImageData(image,0,0);
};

const A=C.app,{$,esc}=A;
function livePlan(d){
 return C.focusPlan({cam:d.frame?.cam,focus:d.focus,stage:d.stands,origin:d.data.origin,dimension:C.sceneDimension(d.data)},d.draft.look);
}
A.revealFocus=()=>$('focus-pick')?.closest('section')?.scrollIntoView({block:'nearest'});
C.focusIndicator=d=>{
 if(!d.remote&&d.cameras?.remote())d=d.cameras.optics();
 const marker=$('focus-point'),hint=$('focus-depth');
 if(!marker)return;
 marker.hidden=true;
 if(d.pane!=='camera'||!hint)return;
 const plan=livePlan(d);
 hint.textContent=d.picking?'点角色或方块 · Esc 取消':!plan?'':plan.away?'目标在画面外':+plan.z.toFixed(2)+' 格';
 if(d.remote||d.picking||!plan?.aim)return;
 const [x,y]=plan.aim;
 if(x<1||x>=1279||y<1||y>=719)return;
 marker.style.left=x/12.8+'%';marker.style.top=y/7.2+'%';marker.hidden=false;
};
C.pickFocus=(d,x,y)=>{
 const {cam,pic}=d.frame||{};
 if(!pic?.depth&&!pic?.sampleDepth||x<0||y<0||x>=1280||y>=720)return false;
 const hit=C.pickAt(d.hitBoxes||[],x,y);
 const col=Math.floor(x*pic.width/1280),row=Math.floor(y*pic.height/720);
 const z=C.pixelDepth(pic,col,row);
 const f=C.newFocus({amount:d.focus.amount||42});
 if(hit&&d.stands.some(p=>p.id===hit.uid)){
  f.mode='subject';f.id=hit.uid;
 }else if(z>.09&&z<4096){
  f.mode='point';f.dim=C.sceneDimension(d.data);f.distance=z;
  f.at=C.unprojectPoint(cam,(col+.5)*1280/pic.width,(row+.5)*720/pic.height,z).map((v,i)=>v+d.data.origin[i]);
 }else return false;
 d.focus=f;d.picking=false;return true;
};
C.focusPanel=(d,maker,controls,draw)=>{
 const f=d.focus,options={},pack=packFocus(d.draft.look);
 const entries=C.stageSubjects(d.draft).filter(a=>a.visible&&d.stands.some(p=>p.id===C.subjectId(a)));
 for(const a of entries)options[C.subjectId(a)]=a.uid?C.elementName(a):a.name;
 const names={off:'全清晰',subject:'跟随角色',manual:'手动距离'};
 if(pack)names.pack='跟随光影包';
 if(f.mode==='point')names.point='锁定方块';
 const key=f.mode==='pack'&&!pack?'off':f.mode;
 const ready=!!entries.length,missing=key==='subject'&&!Object.hasOwn(options,f.id);
 const pair=(title,id,content)=>`<label class="stand-pair"><span>${esc(title)}</span><select id="${id}">${content}</select></label>`;
 const mayBlur=key!=='off'&&key!=='pack';
 $('lens').insertAdjacentHTML('beforeend',`<section class="lens-focus">
  <header><b>景深</b><span id="focus-depth"></span></header>
  ${pair('对焦','focus-mode',A.option(names,key))}
  ${key==='subject'&&ready?pair('目标','focus-subject',(missing?'<option disabled selected>请选择</option>':'')+A.option(options,f.id)):''}
  ${key==='subject'&&!ready?'<p class="caption">先到「布景」放置角色，或点选方块。</p>':''}
  <button id="focus-pick" type="button" class="wide" aria-pressed="${!!d.picking}">${A.icon('camera')} ${d.picking?'取消点选':'点选对焦'}</button>
  ${key==='manual'?maker('距离 (格)','focus-distance',.1,Math.max(96,Math.ceil(f.distance)),f.distance,.1):''}
  ${mayBlur?maker('虚化强度','focus-amount',0,100,f.amount):''}
 </section>`);
 const update=(mode,id)=>{
  d.history?.flush();
  d.picking=false;
  const distance=livePlan(d)?.z||d.frame?.cam?.distance||6;
  d.focus=C.newFocus({mode,amount:f.amount||42,distance:clamp(+distance.toFixed(1),.1,4096)});
  if(mode==='subject')d.focus.id=id||(Object.hasOwn(options,d.staging.id())?d.staging.id():C.subjectId(entries[0]||{})||'');
  controls();draw();d.history?.flush();A.revealFocus();
 };
 $('focus-mode').onchange=e=>update(e.target.value);
 if($('focus-subject'))$('focus-subject').onchange=e=>update('subject',e.target.value);
 $('focus-pick').onclick=()=>{
  if(d.remote){
   if(d.owner.locked)return;
   d.cameras.command('pilot');$('focus-pick').click();return;
  }
  d.nav.release();d.picking=!d.picking;controls();$('worldview').focus({preventScroll:true});A.revealFocus();
 };
 C.focusIndicator(d);
};
})();
