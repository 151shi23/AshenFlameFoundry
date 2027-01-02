/* Directional shadow depth on a plane perpendicular to the dominant
   *axis*. The depth/slope equations stay bounded even at sunset. This is
   also serialized into the still worker, so it cannot use the DOM. */
(()=>{
'use strict';
const C=window.CoverStudio;
C.sunField=function sunField(V,dir,quality,ceiling,quick=false){
 const memo=sunField.cache??=new WeakMap(),key=dir.join(',')+';'+quality+';'+V.packKey;
 const prior=memo.get(V);if(prior?.key===key)return prior;
 if(quick)return null;
 const {width:X,depth:Z,height:Y,cells,canopy}=V;
 const sizes=[X,ceiling,Z],stride=X*Z;
 const size=dir.map(Math.abs);
 const axis=size[1]>=size[0]&&size[1]>=size[2]?1:size[0]>=size[2]?0:2;
 const u=(axis+1)%3,v=(axis+2)%3,sign=dir[axis]<0?-1:1;
 const a=dir[u]/size[axis],b=dir[v]/size[axis];
 const su=sizes[u]+Math.abs(a)*sizes[axis],sv=sizes[v]+Math.abs(b)*sizes[axis];
 // The full scene shares a single bounded buffer, independent of export size.
 const scale=Math.min((1460+quality*225)/Math.max(su,sv),6+quality*2);
 const w=Math.ceil(su*scale)+6,h=Math.ceil(sv*scale)+6,step=1/scale;
 const U=3+Math.max(0,a*sign*sizes[axis])*scale,V0=3+Math.max(0,b*sign*sizes[axis])*scale;
 const buffer=new Float32Array(w*h);buffer.fill(-65536);
 const atU=new Float64Array(w),atV=new Float64Array(h);
 for(let k=0;k<w;k++)atU[k]=(k+.5-U)*step;
 for(let k=0;k<h;k++)atV[k]=(k+.5-V0)*step;
 const invU=1/(a||1e-15),invV=1/(b||1e-15);
 function box(t0,t1,x0,x1,y0,y1){
  const lo=sign===1?t0:-t1,hi=sign===1?t1:-t0;
  let i0=Math.ceil((x0-(a>=0?hi:lo)*a)*scale+U-.5000001);
  let i1=Math.floor((x1-(a>=0?lo:hi)*a)*scale+U-.4999999);
  let j0=Math.ceil((y0-(b>=0?hi:lo)*b)*scale+V0-.5000001);
  let j1=Math.floor((y1-(b>=0?lo:hi)*b)*scale+V0-.4999999);
  i0=Math.max(i0,0);i1=Math.min(i1,w-1);j0=Math.max(0,j0);j1=Math.min(h-1,j1);
  for(let j=j0;j<=j1;j++){
   const lower=b===0?lo:Math.max(lo,((b>0?y0:y1)-atV[j])*invV);
   const upper=b===0?hi:Math.min(hi,((b>0?y1:y0)-atV[j])*invV);
   for(let i=i0,k=j*w+i0;i<=i1;i++,k++){
    if(upper<=buffer[k])continue;
    const front=a===0?upper:Math.min(upper,((a>0?x1:x0)-atU[i])*invU);
    if(front>=lower-1e-6&&front>buffer[k]&&(a===0||front+1e-6>=((a>0?x0:x1)-atU[i])*invU))buffer[k]=front;
   }
  }
 }
 const obstruction=new Uint8Array(V.palette.length),shape=V.models,partial=V.geometry;
 for(let i=1;i<obstruction.length;i++){
  const kind=shape?.[i]||0;
  if(V.transparent?.[i]||kind===1||kind===2)continue;
  obstruction[i]=kind>=3&&partial?.[i]?.length?2:1;
 }
 const dx=dir[0]>0?1:-1,dz=dir[2]>0?1:-1;
 for(let z=0;z<Z;z++)for(let x=0;x<X;x++){
  const loc=z*X+x,roof=canopy?Math.min(ceiling,canopy[loc]+1):ceiling;
  for(let y=roof-1,k=loc+y*stride;y>=0;y--,k-=stride){
   const id=cells[k],kind=obstruction[id];if(!kind)continue;
   // Fully buried blocks cannot be the first thing the light reaches.
   if(y+1<Y&&obstruction[cells[k+stride]]===1&&
    (!dir[0]||x+dx>=0&&x+dx<X&&obstruction[cells[k+dx]]===1)&&
    (!dir[2]||z+dz>=0&&z+dz<Z&&obstruction[cells[k+dz*X]]===1))continue;
   const t=axis===0?x:axis===1?y:z,l=u===0?x:u===1?y:z,r=v===0?x:v===1?y:z;
   if(kind===1)box(t,t+1,l,l+1,r,r+1);
   else for(const m of partial[id])box(t+m[axis],t+m[axis+3],l+m[u],l+m[u+3],r+m[v],r+m[v+3]);
  }
 }
 // For each tap, compare on the receiver plane, not a parallel plane
 // through the centre pixel. This avoids striping on level slabs.
 function sample(x,y,z,normal,soft){
  const depth=(axis===0?x:axis===1?y:z)*sign;
  const col=((u===0?x:u===1?y:z)-depth*a)*scale+U-.5;
  const row=((v===0?x:v===1?y:z)-depth*b)*scale+V0-.5;
  if(col<0||row<0||col>=w-1||row>=h-1)return 0;
  const i=col|0,j=row|0,k=i+w*j,fx=col-i,fy=row-j;
  const cf=normal===u&&a?invU*step:0,rf=normal===v&&b?invV*step:0;
  if(!soft){
   const du=fx>.5?1:0,dv=fy>.5?1:0;
   return +(buffer[k+du+dv*w]>depth+.002+cf*(fx-du)+rf*(fy-dv));
  }
  const near=depth+.002+cf*fx+rf*fy;
  const L=buffer[k]>near,R=buffer[k+1]>near-cf;
  const T=buffer[k+w]>near-rf,D=buffer[k+w+1]>near-cf-rf;
  return (L*(1-fx)+R*fx)*(1-fy)+(T*(1-fx)+D*fx)*fy;
 }
 // Integrate only the visible segment of the camera ray. The occluder
 // field includes half-height blocks, so light can pass through gaps.
 function mist(origin,ray,length,n){
  const t=(axis===0?origin[0]:axis===1?origin[1]:origin[2])*sign;
  const dt=ray[axis]*sign;
  const x0=(origin[u]-t*a)*scale+U,y0=(origin[v]-t*b)*scale+V0;
  const vx=(ray[u]-dt*a)*scale,vy=(ray[v]-dt*b)*scale;
  let sum=0;
  for(let i=0;i<n;i++){
   const f=(i+.5)/n,d=length*f*f;
   const x=x0+d*vx,y=y0+d*vy;
   if(x<0||x>=w||y<0||y>=h||buffer[(x|0)+(y|0)*w]<t+d*dt+.02)sum+=1.28-.56*f;
  }
  return sum/n;
 }
 const value={sample,mist,key,w,h};memo.set(V,value);return value;
};
})();
