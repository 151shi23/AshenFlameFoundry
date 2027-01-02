/* A 2D cutout has no world transform. A depth plane changes only which
   pixels pass in front of it. Never resize the cutout or move the camera. */
(()=>{
'use strict';
const C=window.CoverStudio;
C.layerDepth=(b,w,h)=>{
 const map=C.stageDepth(b);if(!map)return null;
 const c=C.stageCrop(b),z=new Float32Array(w*h),k=w/1280;
 const cols=new Int32Array(w);
 for(let i=0;i<w;i++)cols[i]=Math.floor(((i+.5)/k-c.x)*map.width/(1280*c.scale));
 for(let j=0;j<h;j++){
  const row=Math.floor(((j+.5)/k-c.y)*map.height/(720*c.sy));
  if(row<0||row>=map.height)continue;
  const off=row*map.width;
  for(let i=0,t=j*w;i<w;i++,t++)if(cols[i]>=0&&cols[i]<map.width)z[t]=map.depth[off+cols[i]];
 }
 // Resample the *visible* silhouette in output space. The live preview
 // deliberately rasterises actors at a lower resolution than the canvas.
 // A scatter of source pixels would leave holes in large silhouettes.
 function record(sprite,a,x,y,scale){
  if(!sprite.scene||!sprite.surface||(a.stageAlpha??100)<50)return;
  const {scene:{F,unit},alpha,surface,w:sw,h:sh}=sprite;
  const angle=(a.rotation||0)*Math.PI/180,co=Math.cos(angle),si=Math.sin(angle);
  const u=x+sw/(scale*2)-a.x,v=y+sh/(scale*2)-a.y;
  const cx=(a.x+u*co-v*si)*k,cy=(a.y+u*si+v*co)*k;
  const ex=(Math.abs(sw*co)+Math.abs(sh*si))*.5*k/scale,ey=(Math.abs(sw*si)+Math.abs(sh*co))*.5*k/scale;
  const x0=Math.max(0,Math.floor(cx-ex)),x1=Math.min(w,Math.ceil(cx+ex));
  const y0=Math.max(0,Math.floor(cy-ey)),y1=Math.min(h,Math.ceil(cy+ey));
  for(let j=y0;j<y1;j++)for(let i=x0,t=j*w+i;i<x1;i++,t++){
   const dx=(i+.5-cx)/k,dy=(j+.5-cy)/k;
   const col=Math.floor(sw*.5+(co*dx+si*dy)*scale),row=Math.floor(sh*.5+(co*dy-si*dx)*scale);
   if(col<0||col>=sw||row<0||row>=sh)continue;
   const at=col+row*sw;
   if(alpha[at*4+3]<128||a.mask&&C.maskedAt(a.mask,(i+.5)/k,(j+.5)/k))continue;
   const n=(F-surface[at])*unit;
   if(n>0&&(!z[t]||n<z[t]))z[t]=n;
  }
 }
 function at(x,y){
  const i=Math.floor(x*k),j=Math.floor(y*k);
  return i>=0&&i<w&&j>=0&&j<h?z[i+j*w]:0;
 }
 let last=0,path;
 // Integer output-pixel spans preserve direct blending against the
 // existing canvas, even for additive glow and masked layers.
 function clip(g,depth){
  if(!path||depth!==last){
   last=depth;path=new Path2D();
   for(let j=0;j<h;j++){
    let start=-1;
    for(let i=0,t=j*w;i<w;i++,t++){
     if(!z[t]||z[t]>=depth){
      if(start===-1)start=i;
     }else if(start!==-1){path.rect(start,j,i-start,1);start=-1}
    }
    if(start!==-1)path.rect(start,j,w-start,1);
   }
  }
  const m=g.getTransform();g.resetTransform();g.clip(path);g.setTransform(m);
 }
 function teams(occupied){
  // 0.6.4 writes the nearest visible member of each painted team with
  // owner 255 before individual stands enter the same depth buffer.
  for(let i=0;i<z.length;i++)if(occupied.owner[i]===255&&occupied.z[i]>0)z[i]=occupied.z[i];
 }
 return {record,at,clip,teams};
};
})();
