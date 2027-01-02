/* Project the emitter, not a flattened image of the effect. Each sampled
   particle has an independent centre, perspective scale and depth. */
(()=>{
'use strict';
const C=window.CoverStudio,zero=[0,0,0];
const points=new Map();
const basis=(p,v)=>C.stageBasis(p,v.cam.java);
function attachment(s,v,id,name){
 const p=id&&v.stage.find(p=>p.id===id&&p.dim===v.dimension);
 if(!p)return;
 const owner=s.actors.find(a=>a.id===id)||s.labels.find(a=>a.uid===id);
 if(!owner||C.isParticle(owner))return;
 const foot=C.subjectPoint(v,id,0);
 if(!foot||name==='feet')return foot;
 const body=C.navigationSubject(owner.gazeTarget?C.lookMob(owner,v,p):owner,p);
 if(!body)return;
 if(body.mob)body.mobHandles=true;
 const key=C.pack?.key+'|'+C.rigGeneration()+'|'+C.actorKey(body,32,null);
 let hits=points.get(key);
 if(!hits){
  const {origin,anchors}=C.navigationModel(body);
  hits=Object.fromEntries(Object.entries(anchors).map(([k,pt])=>[k,pt.map((n,i)=>n-origin[i])]));
  if(points.size>=64)points.delete(points.keys().next().value);
  points.set(key,hits);
 }
 const joint=name==='center'?'body':name==='face'?'head':name.replace(/Tip$/,'')+'Arm';
 const hit=hits[name]||hits[name.replace(/Tip$/,'')]||hits[Object.keys(hits).find(k=>k.startsWith('joint:'+joint+':'))];
 if(!hit)return C.subjectPoint(v,id,name==='head'?.98:name==='face'?.86:.5);
 const axes=basis(p,v);
 return foot.map((n,i)=>n+(hit[0]*axes[0][i]+hit[1]*axes[1][i]+hit[2]*axes[2][i])*p.height/32);
}
// Derived placements never replace the manual stand. Detach restores it.
C.stageEmitter=(a,v,p,s)=>{
 const start=attachment(s,v,a.particleFrom,a.particleAnchor);
 const end=C.particleLine(a)&&attachment(s,v,a.particleTo,a.particleGoal);
 if(start)p={...p,at:start,raise:0};
 if(end){
  const delta=end.map((n,i)=>n-p.at[i]-(i===1?p.raise||0:0));
  if(Math.hypot(...delta)<256){
   p={...p,tilt:0};
   const vector=basis(p,v).map(row=>row.reduce((t,q,i)=>t+q*delta[i],0)*2/p.height);
   a={...a,particleVector:vector,modelRoll:0,angle:0,flip:false};
  }
 }
 return {a,p};
};
C.particleMesh=(a,rotate)=>{
 const d=a.motes,yaw=rotate(0,a.yaw),view=rotate(a.pitch,0,a.roll),sign=d.flip?-1:1;
 const faces=C.moteLayout(d).map(({x,y,z,w,h,tile,turn})=>{
  const m=view(yaw([sign*x*16,y*16,z*16])),c=Math.cos(turn),s=Math.sin(turn);
  const corner=(u,v)=>[m[0]+(u*w*c-v*h*s)*8,m[1]+(v*h*c+u*w*s)*8,m[2]];
  return {p:corner(-1,1),p1:corner(1,1),p2:corner(-1,-1),p3:corner(1,-1),
   n:[0,0,1],mote:m,src:tile,atlas:tile.width,uv:[0,0,tile.width,tile.height]};
 }).sort((a,b)=>a.p[2]-b.p[2]);
 const all=faces.flatMap(f=>[f.p,f.p1,f.p2,f.p3]);
 if(!all.length)all.push(zero);
 return {view,unview:v=>v,faces,all,low:0,soles:[[zero]],contacts:[{bottom:0}],axes:{},anchors:{center:zero}};
};
})();
