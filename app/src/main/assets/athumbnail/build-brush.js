/* Pick the live voxel grid, not a reprojected, potentially stale preview.
   Distances are in the same forward-depth units as scene-stage. */
(()=>{
'use strict';
const C=window.CoverStudio,F=C.buildField;
const delta=(a,b)=>a.map((n,i)=>n-b[i]);
const point=(a,r,t)=>a.map((n,i)=>n+r[i]*t);
const inside=(n,a,b)=>n>=a&&n<b;
const planeAxes=axis=>[0,1,2].filter(i=>i!==axis);
const cut=m=>m?.endsWith('@lower')?'lower':m?.endsWith('@upper')?'upper':'full';
const boxes={
 full:[[0,0,0,1,1,1]],lower:[[0,0,0,1,.5,1]],upper:[[0,.5,0,1,1,1]]
};
function rayAt(field,cam,x,y){
 const pos=cam.pos.map((v,i)=>v+field.lo[i]);
 return {pos,ray:delta(C.unprojectPoint(cam,x,y,1),cam.pos)};
}
function hit(field,{pos,ray},action,stands){
 const v=field.data.world,lo=field.lo,hi=field.hi;
 let start=.026,end=4096,object=null;
 for(const p of stands){
  if(!p.cut||p.dim!==field.dim)continue;
  const face=C.pickBlockFace(pos,ray,p);
  if(face&&face.t<end){end=face.t;object={...face,object:p}}
 }
 for(let i=0;i<3;i++){
  if(Math.abs(ray[i])<1e-10){if(!inside(pos[i],lo[i],hi[i]))return object;continue}
  const a=(lo[i]-pos[i])/ray[i],b=(hi[i]-pos[i])/ray[i];
  start=Math.max(start,Math.min(a,b));end=Math.min(end,Math.max(a,b));
 }
 if(end<start)return object;
 const cell=point(pos,ray,start+1e-6).map(Math.floor);
 const step=ray.map(n=>n<0?-1:1);
 const inc=ray.map(n=>Math.abs(n)<1e-10?Infinity:1/Math.abs(n));
 const edge=ray.map((n,i)=>inc[i]===Infinity?Infinity:(cell[i]+Number(step[i]>0)-pos[i])/n);
 for(let n=0;n<v.width+v.depth+hi[1]-lo[1]+3&&field.within(cell);n++){
  const m=field.edits.get(F.key(cell)),id=field.sourceID(cell);
  const deleted=m==='air';
  const deco=v.models?.[id]===1||v.models?.[id]===2||v.decals?.[id];
  if(m!==undefined?!deleted||action==='restore':id&&(!deco||action!=='add')){
   const list=m!==undefined?boxes[cut(m)]:v.geometry?.[id]?.length?v.geometry[id]:boxes.full;
   const local=delta(pos,cell);let closest=null;
   for(const b of list){
    const face=C.buildRayBox(local,ray,b.slice(0,3),b.slice(3,6));
    if(face&&face.t<=end+.00001&&(!closest||face.t<closest.t))closest=face;
   }
   if(closest)return {...closest,cell,material:field.lookup(cell)};
  }
  const i=edge[0]<=edge[1]&&edge[0]<=edge[2]?0:edge[1]<=edge[2]?1:2;
  if(edge[i]>end+1e-6)break;
  cell[i]+=step[i];edge[i]+=inc[i];
 }
 return object;
}
// The face chosen at pointer-down fixes the whole drawing plane. Looking
// across an existing row must not advance the brush one block per frame.
function target(field,cam,x,y,settings,stands=[]){
 if(!inside(x,0,1280)||!inside(y,0,720))return null;
 const vector=rayAt(field,cam,x,y),{pos,ray}=vector;
 const {anchor,action}=settings;
 let at,axis=1,sign=1,plane,source;
 const onSurface=anchor==='surface'||action!=='add';
 if(onSurface){
  source=hit(field,vector,action,stands);
  if(!source)return null;
  ({axis,sign}=source);
  const touch=point(pos,ray,source.t);
  if(source.object){
   at=touch.map(Math.floor);at[axis]=Math.floor(touch[axis]+sign*.001);
  }else{
   at=source.cell.slice();
   if(action==='add'){
    const half=cut(source.material);
    const combine=axis===1&&(half==='lower'&&sign===1||half==='upper'&&sign===-1)&&
     settings.cut!=='full'&&source.material.split('@')[0]===settings.block;
    if(!combine)at[axis]+=sign;
   }
  }
  plane=touch[axis];
 }else if(anchor==='air'){
  // A fixed camera plane follows the cursor even over empty sky.
  const p=point(pos,ray,settings.distance);
  at=p.map(Math.floor);axis=ray.map(Math.abs).indexOf(Math.max(...ray.map(Math.abs)));
  sign=ray[axis]>0?-1:1;plane=p[axis];
 }else{
  const t=(settings.level-pos[1])/ray[1];
  if(!Number.isFinite(t)||t<.03||t>4096)return null;
  at=point(pos,ray,t).map(Math.floor);at[1]=settings.level;plane=settings.level;
 }
 if(action==='add'&&settings.plane!=='auto'&&anchor!=='level'){
  const a=Number(settings.plane);
  if(axis!==a){axis=a;plane=at[axis]+.5;sign=axis===1?1:ray[axis]>0?-1:1}
 }
 return {at,axis,sign,plane,source};
}
function endpoint(field,cam,start,x,y,snap,shape){
 const {pos,ray}=rayAt(field,cam,x,y),{at,axis,plane}=start;
 const t=(plane-pos[axis])/ray[axis];
 if(!Number.isFinite(t)||t<.03||t>4096)return null;
 const v=point(pos,ray,t).map((n,i)=>C.clamp(Math.floor(n),field.lo[i],field.hi[i]-1));
 v[axis]=at[axis];
 if(snap){
  const [a,b]=planeAxes(axis).sort((a,b)=>Math.abs(v[b]-at[b])-Math.abs(v[a]-at[a]));
  v[b]=shape==='rect'||shape==='frame'?C.clamp(at[b]+(v[b]<at[b]?-1:1)*Math.abs(v[a]-at[a]),field.lo[b],field.hi[b]-1):at[b];
 }
 return v;
}
function line(a,b,visit){
 const dist=Math.max(...delta(b,a).map(Math.abs));
 if(!dist){visit(a);return}
 for(let i=0;i<=dist;i++)visit(a.map((n,k)=>n+Math.round((b[k]-n)*i/dist)));
}
function gesture(start,settings){
 const {axis,sign,at}=start,[a,b]=planeAxes(axis),{shape,action,thickness}=settings;
 let last=at,overflow=false;
 const cells=new Map();
 const add=p=>{
  if(cells.size>F.stroke){overflow=true;return}
  cells.set(F.key(p),p);
 };
 function extend(end){
  if(!end)return;
  if(shape!=='brush'){cells.clear();overflow=false}
  if(shape==='rect'||shape==='frame'){
   const l=Math.min(at[a],end[a]),r=Math.max(at[a],end[a]),t=Math.min(at[b],end[b]),u=Math.max(at[b],end[b]);
   for(let x=l;x<=r&&!overflow;x++)for(let y=t;y<=u&&!overflow;y++){
    if(shape==='frame'&&x!==l&&x!==r&&y!==t&&y!==u)continue;
    const p=at.slice();p[a]=x;p[b]=y;add(p);
   }
  }else line(shape==='brush'?last:at,end,add);
  last=end;
 }
 extend(at);
 return {start,extend,get tip(){return last},points(){
  const count=action==='add'?thickness:1;
  if(overflow||cells.size*count>F.stroke)return null;
  if(count===1)return [...cells.values()];
  const out=[];
  for(const p of cells.values())for(let i=0;i<count;i++){
   const q=p.slice();q[axis]+=sign*i;out.push(q);
  }
  return out;
 }};
}
function candidates(field,draw,settings,stands=[]){
 const points=draw.points(),{action,block}=settings;
 const batch=[],rejects=new Map();
 let reason='',missed=0;
 if(!points)return {batch,missed,reason:'单笔最多 '+F.stroke+' 格，请缩小范围或分笔画'};
 const v=field.data.world,props=stands.filter(p=>p.cut&&p.dim===field.dim);
 const fail=(at,msg)=>{
  reason||=msg;missed++;if(rejects.size<8)rejects.set(F.key(at),{at,msg});
 };
 const chosen=block+(settings.cut==='full'?'':'@'+settings.cut);
 for(const at of points){
  if(!field.within(at)){fail(at,'超出已读取区域，可扩大范围或调近距离');continue}
  const k=F.key(at),edit=field.edits.get(k),current=field.lookup(at),id=field.sourceID(at);
  const replaceable=edit===undefined&&(v.models?.[id]===1||v.models?.[id]===2||v.decals?.[id]);
  if(action!=='add'&&draw.start.source?.object){fail(at,'这是独立道具，请用选择工具调整');continue}
  if(action==='restore'&&edit===undefined){fail(at,'这里已是原地形');continue}
  if((action==='erase'||action==='replace')&&current==='air'){fail(at,'此处没有方块');continue}
  let value=action==='erase'?'air':action==='restore'?null:chosen;
  if(action==='add'&&current!=='air'&&!replaceable){
   if(cut(current)!=='full'&&settings.cut!=='full'&&current.split('@')[0]===block){
    if(cut(current)!==settings.cut||draw.start.source?.cell&&F.key(draw.start.source.cell)===k)value=block;
    else{fail(at,'半砖已占用');continue}
   }else{fail(at,'已有方块，换材质请选「替换」');continue}
  }
  if(action==='replace'){
   // A material swap preserves the existing half, even on an imported slab.
   const part=cut(current);value=block+(part==='full'?'':'@'+part);
   if(value===current){fail(at,'材质相同');continue}
  }
  if(props.length&&action==='add'&&C.occupiedCell({id:'',dim:field.dim,at:[at[0]+.5,at[1],at[2]+.5],heading:180,height:2,cut:cut(value)},props)){
   fail(at,'这里已有独立方块');continue
  }
  batch.push({at,value,part:cut(value===null?field.original(at):value==='air'?current:value)});
 }
 const first=points[0],bounds=first?[first.slice(),first.slice()]:null;
 for(const p of points)for(let i=0;i<3;i++){
  bounds[0][i]=Math.min(bounds[0][i],p[i]);bounds[1][i]=Math.max(bounds[1][i],p[i]);
 }
 if(!batch.length&&rejects.size===1)reason=rejects.values().next().value.msg;
 return {batch,missed,reason,bounds};
}
C.buildBrush={rayAt,hit,target,endpoint,line,gesture,candidates,cut};
})();
