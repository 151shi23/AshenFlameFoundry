/* Transparent water inside Java block cells. Intersect only the part of
   the ray in front of the actual solid hit. Never replace the hit depth:
   picking, occlusion and player support belong to the slab or the floor. */
(()=>{
'use strict';
const C=window.CoverStudio;
C.createWater=function createWater(V,cam,l){
 const {width:W,depth:D,cells,water:{levels,flow,tile}}=V;
 const span=W*D,[ox,oy,oz]=cam.pos;
 const top=(ptr,n)=>ptr+span<cells.length&&levels[cells[ptr+span]]?1:n/9;
 // A shared corner has one height on either side. Source cells get more
 // weight than thin running water. Isolated source pools remain level.
 function corner(x,y,z){
  let sum=0,weight=0;
  for(let v=z-1;v<=z;v++)for(let u=x-1;u<=x;u++){
   if(u<0||u>=W||v<0||v>=D)continue;
   const index=u+v*W+y*span,n=levels[cells[index]];if(!n)continue;
   const h=top(index,n);if(h===1)return 1;
   const a=n===8?10:1;sum+=a*h;weight+=a;
  }
  return sum/weight;
 }
 // Only cells next to a different water level need a sloping top.
 function uneven(x,y,z,n){
  if(!flow)return false;
  if(n!==8)return true;
  for(let v=Math.max(0,z-1);v<=Math.min(D-1,z+1);v++){
   for(let u=Math.max(0,x-1);u<=Math.min(W-1,x+1);u++){
    const q=levels[cells[u+v*W+y*span]];if(q&&q!==n)return true;
   }
  }
  return false;
 }
 const cache=createWater.cache??=new WeakMap();
 let record=cache.get(V);
 if(!record||record.levels!==levels){record={levels,edges:new Map()};cache.set(V,record)}
 const {edges}=record;
 function edgesAt(ptr,x,y,z,n){
  if(edges.has(ptr))return edges.get(ptr);
  const values=uneven(x,y,z,n)?[corner(x,y,z),corner(x+1,y,z),corner(x,y,z+1),corner(x+1,y,z+1)]:null;
  if(edges.size<65536)edges.set(ptr,values);
  return values;
 }
 const surface=[0,0,0,0];
 const lamp=l.sun,sky=l.sky||[110,165,255],light=l.light||[1,1,1];
 const clamp=v=>v<0?0:v>1?1:v;
 const gloss=l.waterGloss||0;
 return (x,y,z,ptr,n,dx,dy,dz,start,stop,previous,normal)=>{
  if(stop<=start+1e-6)return null;
  const height=top(ptr,n);
  let entry=start,exit=stop,edge=normal;
  const slopes=height<1&&flow?edgesAt(ptr,x,y,z,n):null;
  if(!slopes){
   const hit=(y+height-oy)/dy;
   if(dy<0){
    if(hit>entry){entry=hit;edge=1}
   }else exit=Math.min(exit,hit);
   if(exit<=entry+1e-6)return null;
  }else{
   // Bilinear interpolation is continuous between neighbouring cells.
   const h=(t)=>{
    const u=ox+dx*t-x,v=oz+dz*t-z;
    return oy+dy*t-y-((1-v)*(slopes[0]*(1-u)+slopes[1]*u)+v*(slopes[2]*(1-u)+slopes[3]*u));
   };
   const a=h(start),b=h(stop);
   if(a>=0&&b>=0)return null;
   if((a>=0)!==(b>=0)){
    let lo=start,hi=stop;
    for(let i=0;i<9;i++){const mid=(lo+hi)/2;if((h(mid)>=0)===(a>=0))lo=mid;else hi=mid}
    if(a>=0){entry=(lo+hi)/2;edge=1}else exit=(lo+hi)/2;
   }
  }
  const xx=ox+entry*dx-x,yy=oy+entry*dy-y,zz=oz+entry*dz-z;
  const u=edge===0?zz:xx,v=edge===1?zz:1-yy;
  const side=Math.min(tile.h,tile.w);
  const k=((Math.min(side-1,clamp(v)*side|0))*tile.w+Math.min(tile.w-1,clamp(u)*tile.w|0))*4;
  const length=Math.sqrt(dx*dx+dy*dy+dz*dz);
  const opacity=previous?0:.24+.18*tile.p[k+3]/255;
  const absorb=1/(1+(exit-entry)*length*.215);
  const gain=(edge===1?1:edge===2?.87:.75)*(l.night?.5:1);
  surface[0]=tile.p[k]*gain;surface[1]=tile.p[k+1]*gain;surface[2]=tile.p[k+2]*gain;
  surface[3]=clamp((1-(1-opacity)*absorb)*(l.waterOpacity??1));
  if(gloss&&edge===1&&!previous&&dy<0&&lamp){
   const spec=clamp((dx*lamp[0]-dy*lamp[1]+dz*lamp[2])/length);
   const fresnel=(.075+.77*(1+dy/length)**4)*gloss;
   const spot=(42*spec**40+190*spec**520)*gloss;
   for(let i=0;i<3;i++)surface[i]+=(sky[i]-surface[i])*fresnel+spot*light[i];
   surface[3]=clamp(surface[3]+fresnel*.36);
  }
  return surface;
 };
};
})();
