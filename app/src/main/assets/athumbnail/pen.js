/* Control vectors are relative to their anchor, in the 1280×720 project
   coordinate system. Screen zoom never changes what is saved or exported. */
(()=>{
'use strict';
const C=window.CoverStudio;
const xy=([x,y])=>[C.clamp(x,0,1280),C.clamp(y,0,720)].map(v=>Math.round(v*100)/100);
const pair=(a,b)=>a.map((v,i)=>v+b[i]);
const diff=(a,b)=>a.map((v,i)=>C.clamp(v-b[i],-1600,1600));
const lerp=(a,b,t)=>a.map((v,i)=>v+t*(b[i]-v));
const empty=()=>[0,0,0,0];
const path=(points=[],handles=points.map(empty))=>({points,handles});
function read(m){
 const work={parts:[],invert:!!m?.invert,feather:m?.feather||0,enabled:m?.enabled!==false,open:false};
 if(!m)return work;
 const {points,handles,parts}=structuredClone(m);
 if(m.mode==='edge'){
  const first=points[0],last=points.at(-1);
  if(first[0]>0)points.unshift([0,first[1]]);
  if(last[0]<1280)points.push([1280,last[1]]);
  points.push([1280,720],[0,720]);
 }
 work.parts=[path(points,handles),...(parts||[])];return work;
}
function write(work){
 const {parts,invert,feather,enabled,open}=work;
 if(!parts.length||open&&parts.length===1)return null;
 const [first,...others]=open?parts.slice(0,-1):parts;
 return {mode:'pen',invert,enabled,feather,...first,parts:others};
}
function handles(p,i,side,delta,split=false){
 const h=p.handles[i],u=delta.map(v=>C.clamp(v,-1600,1600));
 h.splice(side,2,...u);
 if(!split)h.splice(2-side,2,-u[0],-u[1]);
}
function smooth(p,i){
 if(p.handles[i].some(Boolean)){p.handles[i]=empty();return}
 const pts=p.points,n=pts.length;
 const before=pts[(i+n-1)%n],next=pts[(i+1)%n];
 const vec=diff(next,before),r=Math.hypot(...vec)||1;
 const size=Math.min(Math.hypot(...diff(pts[i],before)),Math.hypot(...diff(pts[i],next)))/3;
 handles(p,i,2,vec.map(v=>v*size/r));
}
function segment(p,i){
 const j=(i+1)%p.points.length,a=p.points[i],b=p.points[j];
 return [a,pair(a,p.handles[i].slice(2)),pair(b,p.handles[j].slice(0,2)),b];
}
function divide([a,b,c,d],t){
 const p=lerp(a,b,t),q=lerp(b,c,t),r=lerp(c,d,t),s=lerp(p,q,t),u=lerp(q,r,t);
 return [p,r,s,u,lerp(s,u,t)];
}
// de Casteljau subdivision retains the curve exactly on both sides.
function insert(p,i,t){
 const [a,b,c,d]=segment(p,i),[ab,cd,left,right,middle]=divide([a,b,c,d],t);
 if(middle[0]<0||middle[0]>1280||middle[1]<0||middle[1]>720)return -1;
 const j=(i+1)%p.points.length;
 p.handles[i].splice(2,2,...diff(ab,a));p.handles[j].splice(0,2,...diff(cd,d));
 p.points.splice(i+1,0,middle);
 p.handles.splice(i+1,0,[...diff(left,middle),...diff(right,middle)]);return i+1;
}
function hitEdge(p,q,limit,closed=true){
 let best=limit,match=null;
 for(let i=0;i<p.points.length-(closed?0:1);i++){
  const values=segment(p,i);
  const min=axis=>Math.min(...values.map(a=>a[axis]))-best,max=axis=>Math.max(...values.map(a=>a[axis]))+best;
  if(q[0]<min(0)||q[0]>max(0)||q[1]<min(1)||q[1]>max(1))continue;
  const dist=t=>Math.hypot(...diff(divide(values,t)[4],q));
  let closest=0,dd=Infinity;
  for(let t=0;t<=48;t++){const d=dist(t/48);if(d<dd){dd=d;closest=t}}
  let start=Math.max(0,(closest-1)/48),end=Math.min(1,(closest+1)/48);
  for(let k=0;k<14;k++){
   const a=(2*start+end)/3,b=(start+2*end)/3;
   if(dist(a)<dist(b))end=b;else start=a;
  }
  const t=(start+end)*.5,d=dist(t);
  if(d<best){best=d;match={i,t,d}}
 }
 return match;
}
function shape(a,b,ellipse){
 const l=Math.min(a[0],b[0]),u=Math.min(a[1],b[1]),r=Math.max(a[0],b[0]),d=Math.max(a[1],b[1]);
 if(!ellipse)return path([[l,u],[r,u],[r,d],[l,d]]);
 const x=(l+r)*.5,y=(u+d)*.5,dx=.5522847498*(r-x),dy=.5522847498*(d-y);
 return path([[x,u],[r,y],[x,d],[l,y]],[
  [-dx,0,dx,0],[0,-dy,0,dy],[dx,0,-dx,0],[0,dy,0,-dy]
 ]);
}
C.pen={xy,pair,diff,empty,path,read,write,handles,smooth,insert,hitEdge,shape};
})();
