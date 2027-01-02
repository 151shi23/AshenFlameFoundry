/* World-space crowd compositor. Near members are rendered through the
   camera lens. Distant members with similar views share colour AND depth.
   Terrain, groups and ordinary objects all test the same forward depth. */
(()=>{
'use strict';
const C=window.CoverStudio,deg=Math.PI/180,{clamp}=C;
let pool=new Map(),cost=0;
C.resetTeamCache=()=>{pool.clear();cost=0};
const round=(v,b)=>Math.round(v/b)*b;
function clipLight(l,view,live){
 let lamp=C.localStageLight(C.stageLamp(C.lightFor(l),view.cam),view,'');
 if(live){
  const dir=lamp.dir.map(x=>round(x,.25)),n=Math.hypot(...dir)||1;
  lamp={...lamp,dir:dir.map(x=>x/n)};
  for(const k of ['edgeGlow','bounce','ambient','intensity'])if(lamp[k]!=null)lamp[k]=round(lamp[k],.08);
 }
 return {...lamp,castDir:null,skipProjection:true};
}
function tileActor(recipe,look,yaw,pitch,lens){
 const a=C.guardActor({...recipe,mirror:look.mirror},look.skin,yaw,pitch);
 a.sceneLens=lens||{unit:1/16,forward:180,horizontal:0,vertical:0};
 return a;
}
function tile({recipe,tag,lamp,prepared},look,yaw,pitch,nom,lens){
 const id=tag+'|'+[look.skin,+look.mirror,yaw,pitch,nom].join('|');
 if(!lens&&pool.has(id)){
  const cached=pool.get(id);pool.delete(id);pool.set(id,cached);return cached;
 }
 const a=tileActor(recipe,look,yaw,pitch,lens);
 const sprite=prepared?.get(C.actorKey(a,nom,lamp))||C.actorRender(a,nom,lamp,false,null,false);
 // Keep only the CPU data required for resampling. Never evict a hero's
 // high-resolution pose from the normal rig cache to display an army.
 const {w,h,sc,surface,alpha,scene,anchors}=sprite;
 const result={w,h,sc,surface,alpha,scene,feet:anchors.feet};
 if(!lens){
  while(pool.size&&(pool.size>=320||cost+w*h>3600000)){
   const first=pool.keys().next().value,t=pool.get(first);
   pool.delete(first);cost-=t.w*t.h;
  }
  pool.set(id,result);cost+=w*h;
 }
 return result;
}
function visibleMembers(b,k,live,l){
 const v=b.view,{cam,origin}=v,entries=[],s=cam.java?-1:1;
 const lamp=clipLight(l,v,live);
 for(const t of v.teams){
  if(!t.visible||t.dim!==v.dimension||!t.points.length||!C.sceneVisible(v,t.id))continue;
  const target=C.teamTarget(t,v),recipe=C.teamRecipe(t,v);
  const tag=JSON.stringify([C.pack?.key,C.teamLook(t),recipe.sceneTone,lamp]);
  const group={recipe,tag,lamp,t,prepared:b.teamSprites};
  for(let index=0;index<t.points.length;index++){
   const p=t.points[index];if(!C.inStageRange(v,t.id,p,t.height,true))continue;
   const look=C.memberLook(t,p,target);
   const q=C.stageProjection(b,{at:p.slice(0,3),height:t.height,dim:t.dim,heading:look.heading});
   if(q.hidden)continue;
   const x=p[0]-origin[0]-cam.pos[0],z=p[2]-origin[2]-cam.pos[2];
   const azimuth=Math.atan2(x,z),slope=Math.atan2(cam.pos[1]+origin[1]-p[1]-t.height*.46,Math.hypot(x,z));
   const localYaw=C.turn(s*(180+azimuth/deg-look.heading));
   entries.push({group,look,index,q,p,azimuth,slope,localYaw,px:k*q.size});
  }
 }
 entries.sort((a,b)=>a.q.sceneLens.forward-b.q.sceneLens.forward);
 if(!live)localLamps(entries,cam);
 return entries;
}
// A cached distant rig is drawn tangent to the member's line of sight,
// then reprojected onto the camera film. Rotate the key light into the
// same tangent space so guards at either edge don't face a different sun.
// Quantize only the reusable light, never the placement. Live meshes already
// use world normals and exact close-ups already use the camera's basis.
function localLamps(entries,cam){
 const many=entries.length>240;
 const a=cam.pitch*deg,ca=Math.cos(a),sa=Math.sin(a);
 for(let i=0;i<entries.length;i++){
  const e=entries[i],g=e.group;
  if(!g.recipe.sceneTone||g.lamp.point||e.px<(many?36:24)||quality(e,i,false).exact)continue;
  const yaw=round(e.localYaw-e.q.yaw,many?30:20)%360;
  const pitch=round(e.slope/deg-cam.pitch,many?30:16);
  if(!yaw&&!pitch)continue;
  const key=yaw+':'+pitch;
  const variants=g.variants??=new Map();
  let lit=variants.get(key);
  if(!lit){
   const dy=yaw*deg,b=a+pitch*deg,[x,y,z]=g.lamp.dir;
   const h=y*ca+z*sa,d=z*ca-y*sa;
   const f=d*Math.cos(dy)-x*Math.sin(dy);
   const dir=[x*Math.cos(dy)+d*Math.sin(dy),h*Math.cos(b)-f*Math.sin(b),h*Math.sin(b)+f*Math.cos(b)];
   lit={recipe:g.recipe,t:g.t,prepared:g.prepared,tag:g.tag+'|'+dir.join(','),lamp:{...g.lamp,dir,skyAxes:g.lamp.skyAxes?[Math.cos(b),Math.sin(b)]:undefined}};
   variants.set(key,lit);
  }
  e.group=lit;
 }
}
// Differential projection of a billboard tangent to the view at the
// member, including the actual pitch, bank and off-axis perspective.
// Its stored depth comes from the 3D rig, not from a flat rectangle.
function transform(e,cam,exact){
 if(exact)return [1,0,0,1,0,0,1];
 const {azimuth,slope,q:{sceneLens:l}}=e,a=azimuth-cam.yaw*deg;
 const sin=Math.sin(a),cos=Math.cos(a),sign=cam.java?-1:1;
 const cp=Math.cos(cam.pitch*deg),sp=Math.sin(cam.pitch*deg),cy=Math.cos(slope),sy=Math.sin(slope);
 const u=l.horizontal/l.forward,v=l.vertical/l.forward;
 const dx=-sign*sin*cp,dy=cy*sp-sy*cos*cp,dz=cos*cy*cp+sp*sy;
 return [cos-u*dx,sign*sin*sp+v*dx,-sign*sin*sy-u*dy,cy*cp+cos*sy*sp+v*dy,dx,dy,dz];
}
function quality(e,i,live){
 const {q,px,localYaw,slope}=e;
 const exact=!live&&px>135&&i<18;
 const nom=exact?clamp(Math.ceil(px*1.28),160,1100):live?(px>112?112:56):px<54?64:px<112?120:196;
 const yaw=exact?q.yaw:round(localYaw,live?30:15)%360,pitch=exact?q.pitch:round(slope/deg,live?15:8);
 return {yaw,pitch,nom,exact};
}
// Schedule large, close-up rigs alongside the terrain pass after a
// camera release. Keep these private to the exact frame that asked
// for them. Only the reusable distant tiles enter the crowd cache.
C.teamSpriteJobs=(s,width)=>{
 const b=s.background;
 if(!b.view.teams?.some(t=>t.visible&&t.points.length))return [];
 const list=visibleMembers(b,width/1280,false,C.lookLight(s)),jobs=[],seen=new Set();
 for(let i=0;i<list.length&&jobs.length<32;i++){
  const e=list[i],{q,group,look}=e,{exact,yaw,pitch,nom}=quality(e,i,false);
  if(!exact){
   const key=group.tag+'|'+[look.skin,+look.mirror,yaw,pitch,nom].join('|');
   if(pool.has(key)||seen.has(key))continue;
   seen.add(key);
  }
  const a=tileActor(group.recipe,look,yaw,pitch,exact?q.sceneLens:null);
  jobs.push({a,height:nom,light:group.lamp,unit:true});
 }
 return jobs;
};
function layout(e,i,v,k,live,memo){
 const {q,px,look,group}=e,{exact,yaw,pitch,nom}=quality(e,i,live);
 const key=exact?'':group.tag+'|'+[look.skin,+look.mirror,yaw,pitch,nom].join('|');
 let t=memo.get(key);
 if(!t){
  t=tile(group,look,yaw,pitch,nom,exact?q.sceneLens:null);
  if(key)memo.set(key,t);
 }
 const scale=px/(t.sc*32),theta=(v.cam.bank||0)*deg,c=Math.cos(theta)*scale,s=Math.sin(theta)*scale;
 const [r,u,j,m,dx,dy,dz]=transform(e,v.cam,exact);
 const A=r*c-u*s,B=r*s+u*c,D=j*c-m*s,E=j*s+m*c,det=A*E-B*D;
 if(!Number.isFinite(det)||Math.abs(det)<1e-9)return false;
 const [fx,fy]=t.feet;
 const x=q.x*k-fx*A-fy*D,y=q.y*k-fx*B-fy*E;
 const x0=x+Math.min(0,t.w*A)+Math.min(0,t.h*D),y0=y+Math.min(0,t.w*B)+Math.min(0,t.h*E);
 const x1=x+Math.max(0,t.w*A)+Math.max(0,t.h*D),y1=y+Math.max(0,t.w*B)+Math.max(0,t.h*E);
 const unit=q.sceneLens.unit;
 Object.assign(e,{t,x,y,x0,y0,x1,y1,ia:E/det,ib:-B/det,id:-D/det,ie:A/det,
  rx:dx*unit/t.sc,ry:dy*unit/t.sc,rz:dz*unit,base:q.sceneLens.forward+(exact?0:t.scene.origin[2]*unit*dz)});
 if(exact)e.base=t.scene.F*unit;
 return true;
}
function shadow(g,e,maps,light){
 const {q,px}=e,{k,zAt,w,h,owner}=maps;
 const x=q.x*k,y=q.y*k,depth=q.sceneLens.forward;
 const r=px*.24,ry=r*clamp(Math.abs(Math.sin(e.slope)),.12,1);
 if(r<.5||x+r<0||x-r>w||y+ry<0||y-ry>h)return;
 // Keep the soft contact within local depth, never across a cliff.
 const spread=e.group.t.height*.34;
 const left=Math.max(0,Math.floor(x-r)),right=Math.min(w,Math.ceil(x+r));
 const top=Math.max(0,Math.floor(y-ry)),bottom=Math.min(h,Math.ceil(y+ry));
 for(let j=top;j<bottom;j++){
  const v=((j+.5-y)/ry)**2;
  for(let i=left,n=j*w+i;i<right;i++,n++){
   const f=1-v-((i+.5-x)/r)**2;
   if(f<=0||owner[n]||Math.abs(zAt(i,j)-depth)>spread)continue;
   const alpha=f*light,gain=1-alpha,a=n*4;
   g[a]=g[a]*gain+8*alpha;g[a+1]=g[a+1]*gain+10*alpha;g[a+2]=g[a+2]*gain+23*alpha;
  }
 }
}
// A placement, material or camera change may land between dispatch and
// composition. Do not pick or draw a stale result in that case.
function signature(b,l,k){
 const v=b.view;
 return JSON.stringify([C.pack?.key,k,b.zoom,b.dx,b.dy,b.blur,v.cam,v.origin,v.dimension,
  v.match,v.light?.haze,v.light?.fogStart,v.light?.groundHeat,v.light?.air,v.render,v.teamLight,clipLight(l,v,true),v.teams,
  v.teams.map(t=>t.follow==='actor'?C.teamTarget(t,v):null)]);
}
function tone(e,v){
 const haze=v.render?.fog===false?0:clamp(v.light?.haze??.35,0,3),fogStart=v.light?.fogStart??7,air=v.light?.air||[206,226,254];
 const {p,q}=e,ground=q.sceneLens.forward;
 const fog=ground<=fogStart||!haze?0:clamp(1-Math.exp(-(ground-fogStart)*haze*.0085),0,.87);
 const [ambient,heat]=C.memberIrradiance(v,e.group.t,e.index);
 const light=v.light||{},sky=(p[4]??15)/15,block=(p[5]??0)/15;
 let lit=1;
 if(v.match!==false&&v.render?.environment!==false){
  if(light.style==='vanilla'){
   const day=light.daylight??(light.night?.39:light.light?.[2]<.8?.84:1);
   lit=Math.max(light.skyFloor||0,day*(.065+.935*sky/(4-3*sky)),block*block*.95)/Math.max(.065,day);
  }else lit=Math.max(.26+.74*Math.max(light.skyFloor||0,sky),block);
 }
 return [(1-fog)*lit*ambient,fog*air[0],fog*air[1],fog*air[2],heat*(1-fog)*(light.groundHeat??.62)*(1-.4275*block*block)];
}
C.prepareTeamStrips=async(lanes,state,w)=>{
 const b=state.background,v=b.view;
 if(!lanes?.active||!b.inMotion||w>1280||!v.teams||C.teamTotal(v.teams)<10)return null;
 const k=w/1280,h=Math.round(w*9/16),l=C.lookLight(state);
 const list=visibleMembers(b,k,true,l);
 if(list.length<10)return null;
 const memo=new Map(),tiles=[],ids=new Map(),stride=22;
 const raw=new Float64Array(list.length*stride);
 let left=w,right=0,top=h,bottom=0,o=0;
 for(let i=0;i<list.length;i++){
  const e=list[i];
  if(!layout(e,i,v,k,true,memo))continue;
  const {t,x,y,x0,y0,x1,y1,ia,ib,id,ie,rx,ry,rz,base}=e;
  const xa=Math.max(0,Math.floor(x0)),xb=Math.min(w,Math.ceil(x1));
  const ya=Math.max(0,Math.floor(y0)),yb=Math.min(h,Math.ceil(y1));
  if(xa>=xb||ya>=yb)continue;
  left=Math.min(left,xa);right=Math.max(right,xb);top=Math.min(top,ya);bottom=Math.max(bottom,yb);
  if(!ids.has(t)){ids.set(t,tiles.length);tiles.push(t)}
  const [f,r,g,blue,heat]=tone(e,v);
  raw.set([xa,xb,ya,yb,x,y,ia,ib,id,ie,rx,ry,rz,base,f,r,g,blue,ids.get(t),i+1,heat,1/(32*t.sc)],o);
  o+=stride;
 }
 const key=signature(b,l,k);
 const strips=await lanes.render({commands:raw.subarray(0,o),stride,tiles,left,right,top,bottom});
 return strips?{strips,list,key,count:memo.size}:null;
};
C.drawWorldTeams=(g,b,l,k,occupied,live,initial)=>{
 const v=b.view,prepared=live&&b.preparedTeam;
 const ready=prepared&&prepared.key===signature(b,l,k)&&prepared.strips.every(s=>s.buffer.byteLength);
 const list=ready?prepared.list:visibleMembers(b,k,live,l),memo=new Map();
 if(!list.length){if(initial)g.putImageData(initial,0,0);return}
 const {w,h,z,owner}=occupied,depth=C.stageDepth(b),crop=C.stageCrop(b);
 const direct=depth?.width===w&&depth.height===h&&crop.scale===1&&crop.sy===1&&!crop.x&&!crop.y;
 const zAt=!depth?()=>0:direct?(x,y)=>depth.depth[y*w+x]:(x,y)=>{
  const X=Math.floor(((x+.5)/k-crop.x)*depth.width/(1280*crop.scale));
  const Y=Math.floor(((y+.5)/k-crop.y)*depth.height/(720*crop.sy));
  return X<0||Y<0||X>=depth.width||Y>=depth.height?0:depth.depth[Y*depth.width+X];
 };
 const directZ=direct?depth.depth:null;
 let image;
 if(initial){
  if(g.canvas.liveCrowd?.width!==w||g.canvas.liveCrowd.height!==h)g.canvas.liveCrowd=new ImageData(w,h);
  image=g.canvas.liveCrowd;image.data.set(initial.data);
 }else image=g.getImageData(0,0,w,h);
 const dest=image.data;
 let pick=null;
 if(b.teamPicking){
  if(live&&g.canvas.teamPick?.length===w*h)pick=g.canvas.teamPick;
  else{pick=new Uint16Array(w*h);if(live)g.canvas.teamPick=pick}
 }
 const shadowPower=v.render?.contact===false||l.shadowMode==='none'?0:clamp((l.shadow??60)/100,0,1)*.71;
 const maps={k,zAt,w,h,owner},occlude=v.render?.depth!==false;
 const stats={visible:0,total:list.length,tiles:0};
 if(ready&&directZ){
  const seen=new Uint8Array(list.length+1);
  C.resolveTeamStrips(prepared.strips,dest,occlude?directZ:null,occupied,pick,seen);
  stats.parallel=prepared.strips.length;stats.tiles=prepared.count;
  for(const flag of seen)stats.visible+=flag;
  if(shadowPower)for(const e of list)shadow(dest,e,maps,shadowPower);
 }else for(let i=0;i<list.length;i++){
  const e=list[i];
  if(shadowPower)shadow(dest,e,maps,shadowPower);
  if(!layout(e,i,v,k,live,memo))continue;
  const {t,x,y,x0,y0,x1,y1,ia,ib,id,ie,rx,ry,rz,base}=e;
  const left=Math.max(0,Math.floor(x0)),right=Math.min(w,Math.ceil(x1));
  const top=Math.max(0,Math.floor(y0)),bottom=Math.min(h,Math.ceil(y1));
  const src=t.alpha,fw=t.w,fh=t.h,[fx,fy]=t.feet,surface=t.surface;
  const [f,R,G,B,heat]=tone(e,v),unit=1/(32*t.sc);
  let pixels=0;
  for(let j=top;j<bottom;j++){
   const dy=j+.5-y;
   let u=(left+.5-x)*ia+dy*id,v=(left+.5-x)*ib+dy*ie;
   for(let X=left,n=j*w+X;X<right;X++,n++,u+=ia,v+=ib){
    if(u<0||v<0||u>=fw||v>=fh)continue;
    const a=(v|0)*fw+(u|0),o=a*4;
    if(src[o+3]<80)continue;
    const Z=base+(u-fx)*rx+(v-fy)*ry-surface[a]*rz;
    if(!(Z>0)||z[n]&&z[n]<=Z)continue;
    const back=directZ?directZ[n]:zAt(X,j);
    if(occlude&&back>0&&back+Math.max(.013,.001*Z)<Z)continue;
    const m=n*4;
    C.shadeMember(dest,m,src,o,f,R,G,B,heat,(fy-v)*unit);
    z[n]=Z;owner[n]=255;if(pick)pick[n]=i+1;pixels++;
   }
  }
  if(pixels)stats.visible++;
 }
 if(!stats.parallel)stats.tiles=memo.size;
 g.putImageData(image,0,0);
 if(pick)b.teamHits={stats,at(x,y){
  const X=Math.floor(x*k),Y=Math.floor(y*k);
  if(X<0||X>=w||Y<0||Y>=h)return null;
  const n=Y*w+X,a=owner[n]===255&&list[pick[n]-1];
  return a?{id:a.group.t.id,index:a.index}:null;
 }};
};
})();
