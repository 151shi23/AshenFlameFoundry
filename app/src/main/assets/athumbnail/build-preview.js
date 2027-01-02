/* Lightweight camera-space guides. Only this transparent canvas changes
   during a stroke. Its pixels are never part of the camera or PNG. */
(()=>{
'use strict';
const C=window.CoverStudio;
const cache=new Map();let version;
function material(name){
 if(version!==C.pack.key){cache.clear();version=C.pack.key}
 const tiles=C.handBlock('block/'+name);
 if(tiles)return Promise.resolve(tiles);
 if(!cache.has(name))cache.set(name,C.cubeTiles(name));
 return cache.get(name);
}
C.buildTiles=material;
function quad(g,q,tex,alpha,dim=0){
 const [o,u,v,r]=q;
 if(!tex||q.some(p=>!Number.isFinite(p.x)||!Number.isFinite(p.y)))return;
 // Draw two clipped triangles. A single affine image would leave a
 // protruding corner on close-up walls and the far edge of a platform.
 for(const side of [0,1]){
  const [a,b,c]=side?[r,v,u]:[o,u,v];
  g.save();g.beginPath();g.moveTo(a.x,a.y);g.lineTo(b.x,b.y);g.lineTo(c.x,c.y);g.closePath();g.clip();
  const w=tex.width,h=tex.height;
  g.transform((b.x-a.x)/w,(b.y-a.y)/w,(c.x-a.x)/h,(c.y-a.y)/h,a.x,a.y);
  if(side){g.translate(w,h);g.scale(-1,-1)}
  g.imageSmoothingEnabled=false;g.globalAlpha=alpha;g.drawImage(tex,0,0);
  if(dim){g.globalAlpha=dim;g.fillStyle='#0d1020';g.fillRect(0,0,w,h)}
  g.restore();
 }
}
C.buildThumb=async(g,name)=>{
 const tiles=await material(name);
 if(!tiles)return;
 const {width:w,height:h}=g.canvas,p=(x,y)=>({x:w*x,y:h*y});
 const top=p(.5,.05),l=p(.085,.246),r=p(.915,.246),c=p(.5,.45),lb=p(.085,.736),rb=p(.915,.736),bottom=p(.5,.95);
 quad(g,[top,r,l,c],tiles[1].image,1);
 quad(g,[l,c,lb,bottom],tiles[0].image,1,.1);
 quad(g,[c,r,bottom,rb],tiles[0].image,1,.36);
};
function preview(g,cam,origin){
 const project=p=>C.projectPoint(cam,p.map((v,i)=>v-origin[i]));
 const eye=cam.pos.map((v,i)=>v+origin[i]);
 function line(a,b){
  const p=project(a),q=project(b);
  if(p.forward<.025||q.forward<.025)return;
  g.moveTo(p.x,p.y);g.lineTo(q.x,q.y);
 }
 function cell(lo,hi,ink,tex,strength,outline){
  const corners=Array.from({length:8},(_,i)=>project(lo.map((n,j)=>i&(1<<j)?hi[j]:n)));
  if(corners.every(p=>p.forward<.025))return;
  g.save();
  for(let i=0;i<3;i++){
   if(eye[i]>lo[i]&&eye[i]<hi[i])continue;
   const front=eye[i]>=hi[i],a=front?1<<i:0,u=i===0?4:1,v=i===1?4:2;
   const face=[corners[a],corners[a|u],corners[a|v],corners[a|u|v]];
   if(face.some(p=>p.forward<.025))continue;
   if(tex){
    let q=face;
    if(i!==1)q=front===(i===0)?[face[3],face[2],face[1],face[0]]:[face[2],face[3],face[0],face[1]];
    quad(g,q,tex[i===1?(front?1:2):0].image,.72);
   }
   g.beginPath();for(const k of [0,1,3,2])g.lineTo(face[k].x,face[k].y);
   g.closePath();g.globalAlpha=strength*(i===1?1:i?.65:.85);g.fillStyle=ink;g.fill();
  }
  g.beginPath();
  for(let i=0;i<8;i++)for(const bit of [1,2,4])if(!(i&bit)){
   const a=corners[i],b=corners[i|bit];
   if(a.forward>.025&&b.forward>.025){g.moveTo(a.x,a.y);g.lineTo(b.x,b.y)}
  }
  g.lineJoin='round';g.globalAlpha=outline?.86:.56;
  if(outline){g.strokeStyle='#0f202c';g.lineWidth=5;g.stroke()}
  g.strokeStyle=ink;g.lineWidth=outline?2.6:1.1;g.stroke();g.restore();
 }
 function grid(start){
  const {at,axis,sign}=start,[a,b]=[0,1,2].filter(i=>i!==axis);
  const pos=at.slice();if(sign<0)pos[axis]++;
  g.save();g.beginPath();
  for(const [first,second] of [[a,b],[b,a]])for(let i=-2;i<=3;i++){
   const l=pos.slice(),r=pos.slice();l[first]+=i;r[first]+=i;l[second]-=2;r[second]+=3;line(l,r);
  }
  g.globalAlpha=.36;g.lineWidth=1;g.strokeStyle='#a9fff4';g.stroke();g.restore();
 }
 function batch(rows,color,tiles=null,outline=false){
  if(!rows.length)return;
  if(rows.length>360){
   const lo=rows[0].at.slice(),hi=lo.slice();
   for(const {at} of rows)for(let i=0;i<3;i++){lo[i]=Math.min(lo[i],at[i]);hi[i]=Math.max(hi[i],at[i]+1)}
   cell(lo,hi,color,null,.22,true);return;
  }
  for(const {at,part} of rows){
   const [x,y,z]=at;
   cell([x,y+(part==='upper'?.5:0),z],[x+1,y+(part==='lower'?.5:1),z+1],color,
    rows.length<=12&&part!=='upper'&&part!=='lower'?tiles:null,tiles&&rows.length<=12?.16:.34,outline||rows.length===1);
  }
 }
 return {grid,batch};
}
C.buildPreview=preview;
})();
