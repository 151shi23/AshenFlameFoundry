/* World-space cast. Points are [X,Y,Z,route heading,sky light,block light].
   Persist positions, not references to the user's save. Reframing, undo
   and PNG export must work after the original ZIP is disconnected. */
(()=>{
'use strict';
const C=window.CoverStudio;
const finite=(x,min,max)=>Number.isFinite(x)&&x>=min&&x<=max;
const world=n=>finite(n,-60000000,60000000);
const colour=s=>typeof s==='string'&&/^#[\da-f]{6}$/i.test(s);
const styles=['armor','item','left','carry','trim','trimColor','pose','armorOnly','glint','shieldHorizontal','shield','shieldPattern','shieldInk','mirror','shieldGlint'];
const item=k=>k==='none'||typeof k==='string'&&/^item\/[a-z\d_]{1,80}$/.test(k);
const namedSkin=k=>typeof k==='string'&&/^[a-zA-Z\d_-]{1,64}$/.test(k)&&!k.startsWith('file-');
const facing=['fixed','camera','path','point','actor','team','away','scatter'];
C.teamLimit=8;
C.castLimit=1600;
C.teamTotal=groups=>(groups||[]).reduce((n,t)=>n+t.points.length,0);
C.worldTeam=(dim='local',i=0)=>({
 id:'team-'+C.uid(),dim,name:'队伍 '+(i+1),locked:false,visible:true,points:[],
 height:1.84,heading:180,follow:'camera',target:null,targetId:'',jitter:0,seed:7531+i*91,
 shiftPose:false,skins:['steve','alex','kai','zuri'],pose:'lineup',armor:i%2?'netherite':'diamond',
 glint:false,trim:'none',trimColor:'gold',mirror:false,item:'none',left:'none',carry:'auto',armorOnly:false,
 shieldPattern:'vanilla',shield:'#8a57c1',shieldInk:'#ffffff',shieldHorizontal:false,shieldGlint:false
});
C.teamLook=t=>{
 const out=Object.fromEntries(styles.map(k=>[k,t[k]]));
 const skins=t.skins?.filter(namedSkin).slice(0,12)||[];
 return {...out,carry:t.carry??'auto',skins:skins.length?skins:['steve'],shiftPose:!!t.shiftPose};
};
C.applyTeamLook=(t,v)=>{
 const look=C.teamLook({...C.worldTeam(),...v});
 if(!item(look.item))look.item='none';
 if(!item(look.left))look.left='none';
 if(!Object.hasOwn(C.armors,look.armor))look.armor='none';
 if(look.armor==='none')look.armorOnly=false;
 if(C.validTeamLook(look))Object.assign(t,look);
};
C.validTeamLook=t=>!!t&&Array.isArray(t.skins)&&t.skins.length>0&&t.skins.length<=12&&t.skins.every(namedSkin)&&
 (t.carry==null||typeof t.carry==='string'&&Object.hasOwn(C.carryOptions,t.carry))&&Object.hasOwn(C.poseById,t.pose)&&(Object.hasOwn(C.armors,t.armor)||t.armor==='none'&&!t.armorOnly)&&
 Object.hasOwn(C.trimStyles,t.trim)&&Object.hasOwn(C.trimColors,t.trimColor)&&item(t.item)&&item(t.left)&&
 typeof t.shieldPattern==='string'&&/^[a-z0-9_]{1,40}$/.test(t.shieldPattern)&&colour(t.shield)&&colour(t.shieldInk)&&
 ['armorOnly','mirror','glint','shiftPose','shieldHorizontal','shieldGlint'].every(k=>typeof t[k]==='boolean');
C.validWorldTeams=list=>{
 if(list==null)return true;
 if(!Array.isArray(list)||list.length>C.teamLimit)return false;
 const ids=new Set();let count=0;
 for(const t of list){
  if(!C.validTeamLook(t)||typeof t.id!=='string'||!/^team-[\w-]{1,80}$/.test(t.id)||ids.has(t.id)||
   typeof t.dim!=='string'||t.dim.length>80||typeof t.name!=='string'||t.name.length>30||
   typeof t.locked!=='boolean'||typeof t.visible!=='boolean'||typeof t.targetId!=='string'||t.targetId.length>100||
   !finite(t.height,.5,4)||!finite(t.jitter,0,180)||!finite(t.heading,-360,360)||!facing.includes(t.follow)||
   !Number.isInteger(t.seed)||t.seed<0||t.seed>100000||
   t.target!=null&&(!Array.isArray(t.target)||t.target.length!==3||!t.target.every(world))||
   !Array.isArray(t.points)||(count+=t.points.length)>C.castLimit)return false;
  ids.add(t.id);
  for(const p of t.points)if(!Array.isArray(p)||p.length!==6||!world(p[0])||!world(p[1])||!world(p[2])||
   !finite(p[3],-360,360)||!finite(p[4],0,15)||!finite(p[5],0,15))return false;
 }
 return true;
};
const deg=Math.PI/180;
const angle=(a,b)=>C.turn(Math.atan2(b[0]-a[0],b[2]-a[2])/deg);
const hash=(x,z,seed)=>{
 let v=Math.imul(Math.floor(x),0x85ebca77)^Math.imul(Math.floor(z),0xc2b2ae3d)^seed;
 v=Math.imul(v^(v>>>16),0x7feb352d);v=Math.imul(v^(v>>>15),0x846ca68b);
 return (v^(v>>>16))>>>0;
};
C.teamCentre=function centre(points){
 const sum=[0,0,0];for(const p of points)for(let i=0;i<3;i++)sum[i]+=p[i];
 return sum.map(v=>v/points.length);
};
C.teamTarget=(t,view)=>{
 if(t.follow==='camera')return view.cam.pos.map((v,i)=>v+view.origin[i]);
 if(t.follow==='team'){
  // Resolve by ID in the current shot, so a move, copy or undo never
  // leaves a formation facing an unrelated row with the same index.
  const other=view.teams?.find(p=>p!==t&&p.id===t.targetId&&p.dim===t.dim);
  return other?.points.length?C.teamCentre(other.points):t.target;
 }
 if(t.follow==='actor')return view.stage.find(p=>p.id===t.targetId&&p.dim===t.dim)?.at||t.target;
 return t.follow==='point'||t.follow==='away'?t.target:null;
};
C.memberLook=(t,p,target)=>{
 const s=hash(p[0],p[2],t.seed);
 let yaw=t.follow==='path'?p[3]:t.heading;
 if(t.follow==='scatter')yaw=(s>>>8)*360/16777216;
 if(target&&Math.hypot(target[0]-p[0],target[2]-p[2])>.001)yaw=angle(p,target)+(t.follow==='away'?180:0);
 if(t.jitter)yaw+=t.jitter*((s>>>16)/32767.5-1);
 const skin=t.skins[s%t.skins.length];
 return {skin,mirror:t.shiftPose?!!(s&65536):t.mirror,heading:C.turn(yaw)};
};
// 2D crowd artwork deliberately pushes diamond saturation. In a staged
// shot, a member and the same actor standing next to them share albedo.
C.teamRecipe=(t,v)=>Object.assign(C.newCrowd(),C.teamLook(t),
 {cast:0,sceneTone:v.match!==false&&v.render?.environment!==false});
C.memberActor=(t,p,view,yaw,pitch)=>{
 const style=C.memberLook(t,p,C.teamTarget(t,view));
 const recipe={...C.teamRecipe(t,view),mirror:style.mirror};
 return C.guardActor(recipe,style.skin,yaw,pitch);
};
// Limit flood fill to reachable surfaces. A column may have a bridge
// above a path. Start at the clicked elevation and never jump to its roof.
const tagged=new WeakMap();
function blocked(v){
 let mask=tagged.get(v);
 if(!mask){
  mask=[];
  for(const [k,id] of Object.entries(v.ids))if(/(?:^|:|_)(?:water|lava|fire|cactus|leaves|fence|wall|bars|pane|powder_snow|sweet_berry_bush|campfire)(?:$|[~@#\[])/.test(k)||/@(?:wall|fence|pane|lamp|door|chain)/.test(k))mask[id]=true;
  tagged.set(v,mask);
 }
 return mask;
}
C.teamTerrain=(data,height=1.84,step=1,extend=true,stands=[])=>{
 const v=data.world,avoid=blocked(v),{width:w,height:h,depth:d,cells,models,geometry}=v,[ox,oy,oz]=data.origin;
 const air=id=>!id||models?.[id]===1||models?.[id]===2||v.decals?.[id];
 const boxes=id=>models?.[id]===3||models?.[id]===4?geometry?.[id]:null;
 const underFoot=b=>b[0]<.78&&b[2]<.78&&b[3]>.22&&b[5]>.22;
 const middle=b=>b[0]<=.5&&b[2]<=.5&&b[3]>=.5&&b[5]>=.5;
 const limit=step+.001;
 function terrain(x,z,y){
  const i=x-ox,k=z-oz,j=y-oy;
  if(i<0||k<0||i>=w||k>=d)return extend&&v.plane&&!avoid[v.plane.id]&&Math.abs(v.plane.height-j)<=limit?v.plane.height+oy:null;
  const index=i+w*k,layer=w*d;
  // Ignore plant sprites and check the lower face of each ceiling box.
  for(let b=Math.min(h-1,Math.floor(j+limit));b>=Math.max(0,Math.floor(j-limit)-1);b--){
   const id=cells[index+b*layer];if(air(id)||avoid[id])continue;
   const shape=boxes(id);
   let top=1;
   if(shape){
    top=0;
    for(const q of shape)if(middle(q))top=Math.max(top,q[4]);
    if(!top||shape.some(q=>underFoot(q)&&q[4]>top+.001))continue;
   }
   if(v.water?.levels[id]&&top<1)continue;
   const floor=b+top;
   if(Math.abs(floor-j)>limit)continue;
   let fits=true;
   for(let n=b+1;n<Math.min(h,floor+height-1e-5);n++){
    const above=cells[index+n*layer];
    if(!above)continue;
    if(avoid[above]){fits=false;break}
    if(air(above))continue;
    const parts=boxes(above);
    if(!parts||parts.some(q=>underFoot(q)&&n+q[1]<floor+height-1e-5)){fits=false;break}
   }
   if(fits)return floor+oy;
  }
  return null;
 }
 const platforms=C.teamPlatforms(stands,C.sceneDimension(data));
 function find(x,z,y){
  const levels=platforms.get(key(x,z));
  if(!levels)return terrain(x,z,y);
  const clear=base=>!levels.some(p=>p.lo<base+height-.001&&p.hi>base+.001);
  const i=x-ox,k=z-oz,inside=i>=0&&i<w&&k>=0&&k<d;
  const open=base=>{
   if(!inside)return !extend||!v.plane||base-oy>=v.plane.height-.001;
   for(let n=Math.max(0,Math.floor(base-oy+.001));n<Math.min(h,base-oy+height-.001);n++){
    const id=cells[i+w*(k+d*n)];
    if(!id)continue;
    if(avoid[id])return false;
    if(air(id))continue;
    const parts=boxes(id);
    if(!parts||parts.some(q=>underFoot(q)&&n+q[1]<base-oy+height-.001&&n+q[4]>base-oy+.001))return false;
   }
   return true;
  };
  let top=terrain(x,z,y);
  if(top!=null&&!clear(top))top=null;
  for(const p of levels){
   if(p.support&&Math.abs(p.hi-y)<=limit&&(top==null||p.hi>top)&&clear(p.hi)&&open(p.hi))top=p.hi;
  }
  return top;
 }
 return platforms.size?find:terrain;
};
const key=(x,z)=>x+','+z;
const dist=(a,b)=>Math.hypot(a[0]-b[0],a[2]-b[2]);
const directions=[[1,0],[0,1],[-1,0],[0,-1]];
// Try a direct stroke, then a cardinal search with a small margin so
// close-by obstacles can be skirted. Never cross a corner diagonally.
function walk(find,from,goal){
 const marks=new Map(),queue=[{p:from,prev:null}];
 const ax=from[0],az=from[2],bx=goal[0],bz=goal[2];
 // Keep sparse pointer events on the drawn line. Only take a diagonal
 // if both surrounding columns are traversable from both ends. Otherwise
 // fall back to the obstacle search instead of cutting through a corner.
 const dx=bx-ax,dz=bz-az,steps=Math.max(Math.abs(dx),Math.abs(dz));
 const direct=[from];
 for(let n=1;n<=steps&&n<=120;n++){
  const [u,h,v]=direct.at(-1),x=Math.round(ax+n*dx/steps),z=Math.round(az+n*dz/steps),y=find(x,z,h);
  if(y==null)break;
  if(x!==u&&z!==v){
   const l=find(x,v,h),r=find(u,z,h);
   if(l==null||r==null||find(x,z,l)!==y||find(x,z,r)!==y)break;
  }
  direct.push([x,y,z]);
 }
 if(direct.length===steps+1&&Math.abs(direct.at(-1)[1]-goal[1])<.7)return direct;
 const x0=Math.min(ax,bx)-6,x1=Math.max(ax,bx)+6,z0=Math.min(az,bz)-6,z1=Math.max(az,bz)+6;
 marks.set(key(ax,az),true);
 for(let n=0;n<queue.length&&n<6000;n++){
  const node=queue[n],[x,y,z]=node.p;
  if(x===bx&&z===bz&&Math.abs(y-goal[1])<.7){
   const path=[];for(let it=node;it;it=it.prev)path.push(it.p);
   return path.reverse();
  }
  for(const [dx,dz] of directions){
   const a=x+dx,b=z+dz,k=key(a,b);
   if(a<x0||a>x1||b<z0||b>z1||marks.has(k))continue;
   const h=find(a,b,y);
   if(h==null)continue;
   marks.set(k,true);queue.push({p:[a,h,b],prev:node});
  }
 }
 return null;
}
C.teamWalk=walk;
// All tools share a stroke planner. Points are deduplicated by column,
// and a second store tracks height so a bridge and the path under it
// can both carry people. A failed stroke leaves the saved list intact.
C.planTeam=(data,t,stroke,tool,groups=[],stands=[])=>{
 const {mode='brush',radius=2,spacing=1,step=1,density=100,lanes=1,extend=true}=tool;
 const original=t.points,begin=stroke[0],end=stroke.at(-1);
 const skipped=new Set(),empty={points:original,changed:0,skipped:0};
 if(!begin||t.locked||!t.visible||t.dim!==C.sceneDimension(data))return empty;
 const find=C.teamTerrain(data,t.height,step,extend,stands),seeds=[],visited=new Set();
 const other=groups.filter(g=>g.id!==t.id),budget=C.castLimit-C.teamTotal(other);
 const table=new Map();
 function reserve(x,y,z,h){
  const k=key(Math.floor(x),Math.floor(z));
  if(!table.has(k))table.set(k,[]);
  table.get(k).push([y,h]);
 }
 for(const g of [...other,t]){
  if(g.dim!==t.dim)continue;
  for(const p of g.points)reserve(...p.slice(0,3),g.height);
 }
 for(const p of stands)if(!p.cut&&p.dim===t.dim)reserve(p.at[0],p.at[1]+(p.raise||0),p.at[2],p.height);
 const points=original.slice(),origin=begin.map(Math.floor);
 let full=false;
 const stamp=(x,y,z,yaw=t.heading,aligned=false)=>{
  if(points.length>=budget){full=true;return}
  const k=key(x,z);if(visited.has(k))return;
  visited.add(k);
  if(!aligned&&spacing>1&&((x-origin[0])%spacing||(z-origin[2])%spacing))return;
  if(density<100&&hash(x,z,t.seed)%100>=density)return;
  if(y==null||table.get(k)?.some(([lo,h])=>lo+tolerance<y+t.height&&lo+h>y+tolerance)){
   skipped.add(k);return;
  }
  const at=[x+.5,y,z+.5];
  const light=C.standLight(data,{at,height:t.height});
  points.push([...at,yaw,...light]);
 };
 const tolerance=.05;
 const cell=p=>[Math.floor(p[0]),p[1],Math.floor(p[2])];
 // Reachable cells for area, ring and brush. Do not scale the brush with
 // screen distance. Radius zero is an explicit one-block pencil.
 function area(p,bounds,accept,yaw){
  const [i,y,k]=p,base=find(i,k,y);
  if(base==null||Math.abs(base-y)>1.01){skipped.add(key(i,k));return}
  const queue=[[i,base,k]],seen=new Set([key(i,k)]);
  for(let n=0;n<queue.length&&!full&&n<18000;n++){
   const [x,h,z]=queue[n];
   if(accept(x,z))stamp(x,h,z,yaw?yaw(x,z):t.heading,!!yaw);
   for(const [dx,dz] of directions){
    const u=x+dx,v=z+dz,a=key(u,v);
    if(!bounds(u,v)||seen.has(a))continue;
    const level=find(u,v,h);
    if(level==null){if(accept(u,v))skipped.add(a);continue}
    seen.add(a);queue.push([u,level,v]);
   }
  }
 }
 if(mode==='erase'){
  // Restrict the eraser to the same floor near the hit. An overhead
  // bridge must not lose its team when a tunnel is being edited.
  const samples=[];
  for(const v of stroke.slice(0,300)){
   const point=cell(v),from=samples.at(-1);
   if(from){
    const d=Math.max(Math.abs(point[0]-from[0]),Math.abs(point[2]-from[2]));
    if(d<=96&&Math.abs(point[1]-from[1])<=Math.max(.6,d*step)){
     for(let i=1;i<d;i++)samples.push(point.map((n,j)=>{
      const q=from[j]+i*(n-from[j])/d;return j===1?q:Math.round(q);
     }));
    }
   }
   samples.push(point);
  }
  const size=radius+.15,band=Math.max(.6,Math.min(1.4,radius));
  const kept=original.filter(p=>!samples.some(q=>Math.abs(p[1]-q[1])<=band&&
   (p[0]-q[0]-.5)**2+(p[2]-q[2]-.5)**2<=size*size));
  return {points:kept,changed:original.length-kept.length,skipped:0};
 }
 if(mode==='rows'){
  const [i,,k]=cell(begin),[j,,l]=cell(end);
  const bounds=(x,z)=>x>=Math.min(i,j)&&x<=Math.max(i,j)&&z>=Math.min(k,l)&&z<=Math.max(k,l);
  area(cell(begin),bounds,bounds);
 }else if(mode==='ring'||mode==='arc'){
  const [i,,k]=cell(begin),reach=C.clamp(Math.round(dist(begin,end))||radius,1,48);
  const a=mode==='arc'?Math.PI:Math.PI*2,n=Math.max(2,Math.round(reach*a/spacing));
  const start=mode==='arc'?(dist(begin,end)>.4?angle(begin,end)*deg:0)-Math.PI/2:0;
  const set=new Set();
  for(let m=0;m<=n;m++)set.add(key(i+Math.round(Math.sin(start+m*a/n)*reach),k+Math.round(Math.cos(start+m*a/n)*reach)));
  area(cell(begin),(x,z)=>Math.hypot(x-i,z-k)<reach+1.5,(x,z)=>set.has(key(x,z)),(x,z)=>angle([x,0,z],[i,0,k]));
 }else{
  let last=null;
  for(const hit of stroke.slice(0,300)){
   const p=cell(hit);
   if(last&&p[0]===last[0]&&p[2]===last[2])continue;
   const y=find(p[0],p[2],p[1]);
   if(y==null){skipped.add(key(p[0],p[2]));continue}
   p[1]=y;
   if(!last)seeds.push(p);
   else if(dist(last,p)>96||seeds.length>=900){skipped.add('distance');break}
   else{
    const path=walk(find,last,p);
    if(!path){skipped.add(key(p[0],p[2]));continue}
    seeds.push(...path.slice(1));
   }
   last=p;
  }
  for(let n=0;n<seeds.length&&!full;n++){
   const p=seeds[n],[i,y,k]=p;
   if(mode==='route'){
    if(n%spacing)continue;
    const yaw=seeds.length===1?t.heading:angle(seeds[Math.max(0,n-1)],seeds[Math.min(seeds.length-1,n+1)]);
    for(let lane=0;lane<lanes;lane++){
     const side=Math.ceil(lane/2)*(lane%2?1:-1)*spacing;
     const x=i+Math.round(Math.cos(yaw*deg)*side),z=k-Math.round(Math.sin(yaw*deg)*side);
     const level=find(x,z,y);
     if(side&&level!=null&&!walk(find,p,[x,level,z]))continue;
     stamp(x,level,z,yaw,true);
    }
   }else{
    const bounds=(x,z)=>(x-i)**2+(z-k)**2<=(radius+.15)**2;
    area(p,bounds,bounds);
   }
  }
 }
 for(const k of visited)if(table.has(k))skipped.delete(k);
 return {points,changed:points.length-original.length,skipped:skipped.size,full};
};
})();
