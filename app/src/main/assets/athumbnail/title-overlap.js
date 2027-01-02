/* The ID pass is only requested by foreground titles with interleaving on.
   RGB channels carry head / arm / held-item coverage. Nearer subjects write
   even their unselected pixels, so a hidden sword never cuts a hole in type. */
(() => {
'use strict';
const C=window.CoverStudio;
C.titleOverlaps=Object.freeze({none:'按图层顺序',items:'仅手持物',arms:'双臂和手持物',head:'头部和头盔',upper:'头部、双臂和手持物'});
C.interleavedTitle=d=>d.visible&&!d.behind&&!d.occlusion&&d.titleOverlap&&d.titleOverlap!=='none'&&C.byLabel[d.id]?.type==='title';
const stamps=new WeakMap();
function stamp(sprite){
 const {w,h,parts,alpha}=sprite;
 if(stamps.has(sprite))return stamps.get(sprite);
 const canvas=C.canvas(w,h),g=canvas.getContext('2d'),pixels=g.createImageData(w,h),p=pixels.data;
 for(let k=0,i=0;k<w*h;k++,i+=4){
  if(parts?.[k])p[i+parts[k]-1]=255;
  p[i+3]=alpha[i+3];
 }
 g.putImageData(pixels,0,0);
 if(w*h<=1600000)stamps.set(sprite,canvas);
 return canvas;
}
C.titleCoverage=(w,h)=>{
 const map=C.canvas(w,h),g=map.getContext('2d');
 g.scale(w/1280,w/1280);
 return {
  record(a,sprite,x,y,scale,edge,side,duel){
   g.save();
   if(side)C.clipLane(g,duel,side);
   C.paintMasked(g,a.mask,ctx=>{
    ctx.save();C.clipLedge(ctx,edge);ctx.translate(a.x,a.y);ctx.rotate((a.rotation||0)*Math.PI/180);
    if(a.stageLabel)ctx.globalAlpha*=a.stageAlpha*.01;
    ctx.drawImage(stamp(sprite),x-a.x,y-a.y,sprite.w/scale,sprite.h/scale);
    ctx.restore();
   });
   g.restore();
  },
  cut(d,img){
   // Sample at the title's native resolution inverting its exact transform.
   // The cached original is also used by the library and must stay intact.
   const {width:w,height:h}=img,c=C.canvas(w,h),ctx=c.getContext('2d',{willReadFrequently:true});
   ctx.save();ctx.translate(w/2,h/2);ctx.scale(w/d.width,w/d.width);
   if(d.slant)ctx.transform(1,-d.slant,0,1,0,0);
   if(d.flip)ctx.scale(-1,1);
   ctx.rotate(-d.angle*Math.PI/180);ctx.translate(-d.x,-d.y);
   ctx.drawImage(map,0,0,1280,720);ctx.restore();
   const pixels=ctx.getImageData(0,0,w,h),p=pixels.data,mode=d.titleOverlap;
   const head=mode==='head'||mode==='upper',arms=mode==='arms'||mode==='upper',items=mode!=='head';
   for(let i=0;i<p.length;i+=4){
    const coverage=(head?p[i]:0)+(arms?p[i+1]:0)+(items?p[i+2]:0);
    p[i+3]=p[i+3]*coverage/255;
   }
   ctx.putImageData(pixels,0,0);
   ctx.globalCompositeOperation='source-out';ctx.drawImage(img,0,0);
   return c;
  }
 };
};
})();
