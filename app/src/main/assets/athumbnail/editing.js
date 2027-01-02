/* Non-persistent selection and the editor clipboard. All transforms use
   document coordinates. Handles live outside the exported canvas. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,btn,icon}=A,clone=structuredClone;
const id=C.subjectId;
const all=s=>s.actors.concat(s.labels);
A.picks=[];
A.chosen=()=>A.picks.length&&A.picks.includes(A.selection)?A.picks:
 (A.selection==='bg'||A.selection==='army'?[]:[A.selection]);
A.many=()=>A.right==='object'&&A.chosen().length>1;
A.pinned=(key,s=A.s)=>!!s?.background.view?.stage?.some(p=>p.id===key);
A.positionLocked=key=>A.locked(key)||A.lockGroup(key).some(v=>A.pinned(id(v)));
A.protectStands=s=>{
 const pins=s.background.view?.stage;
 if(!pins?.length)return;
 const anchors=new Map(pins.map(p=>[p.id,p]));
 for(const a of all(s)){
  const p=anchors.get(id(a));
  if(!p?.pin)continue;
  const [x,y,size]=p.pin;
  a.x=x;a.y=y;
  if(a.uid){a.width=size;a.bind='';if(a.id==='resource-icon')a.solid=true}
  else a.size=size;
 }
};
A.guardFields=panel=>{
 if(A.right!=='object'||!A.pinned(A.selection))return;
 for(const input of panel.querySelectorAll('[data-field]')){
  if(!/^(a\.(x|y|size|rotation)|o\.(x|y|width|bind|angle|blockCut|solid))$/.test(input.dataset.field))continue;
  input.disabled=true;input.title='由 3D 镜头投影，按 G 在画布调整站位';
 }
};
A.setPicks=(ids,changeStep=false)=>{
 const exists=new Set(all(A.s).map(id)),keys=[...new Set(ids)].filter(k=>exists.has(k));
 A.selectObject(keys.at(-1)||'bg',changeStep);
 A.picks=keys;A.directPick=!!keys.length;
};
A.togglePick=key=>{
 const ids=A.chosen();
 A.setPicks(ids.includes(key)?ids.filter(v=>v!==key):[...ids,key]);
 A.refresh(true);
};
A.selectAll=()=>{
 A.setPicks(all(A.s).filter(a=>a.visible&&!A.locked(id(a))).map(id));A.refresh(true);
};
A.groupPanel=()=>{
 const keys=A.chosen(),n=keys.filter(A.positionLocked).length;
 const list=all(A.s).filter(v=>keys.includes(id(v))).map(a=>{
  const k=id(a),key=esc(k);
  return '<div class="multi-row"><button class="flat" data-action="select" data-val="'+key+'">'+icon(a.uid?'layers':'user')+
   '<span class="cut">'+esc(a.uid?C.elementName(a)||'图片':a.name)+'</span></button>'+
   (A.positionLocked(k)?icon('lock'):'')+A.act('unpick','close','取消选中',k)+'</div>';
 }).join('');
 return '<div class="object-head"><b>已选 '+keys.length+' 项</b><span class="fill"></span>'+btn('clear-picks','取消选择','','','flat')+'</div>'+
  A.canvasStand.panel()+
  A.line(btn('copy-layers','复制','copy'),btn('duplicate','创建副本','layers'),btn('remove','删除','trash'))+
  A.note(A.canvasStand.active()?'以最后选中的对象为基准，整组保持相对距离。':n?'有 '+n+' 项受保护。普通移动和删除时将保留它们。':'直接拖动选中对象，或用方向键微调。按住 Shift 点击可增减选择。')+
  '<div class="multi-actions">'+[['left','左对齐'],['center','水平居中'],['right','右对齐'],['top','顶对齐'],['middle','垂直居中'],['bottom','底对齐']].map(([k,t])=>btn('align-picks',t,'',k)).join('')+'</div>'+
  A.section('所选图层')+list;
};
A.moveSet=(keys=A.chosen(),s=A.s)=>{
 const selected=new Set(keys),targets=new Map();
 for(let a of all(s)){
  if(!selected.has(id(a))||A.positionLocked(id(a)))continue;
  if(a.uid&&a.bind){
   if(selected.has(a.bind))continue;
   if(a.id==='platform')a=s.actors.find(v=>v.id===a.bind)||a;
  }
  if(A.positionLocked(id(a)))continue;
  targets.set(id(a),{a,x:a.x,y:a.y});
 }
 return [...targets.values()];
};
A.translateSet=(values,dx,dy)=>{
 if(!values.length)return;
 const bounded=(delta,axis)=>C.clamp(Math.round(delta),-4096-Math.min(...values.map(v=>v[axis])),4096-Math.max(...values.map(v=>v[axis])));
 dx=bounded(dx,'x');dy=bounded(dy,'y');
 for(const {a,x,y} of values){a.x=x+dx;a.y=y+dy}
};
const rect=b=>{
 const t=(b.angle||0)*Math.PI/180,c=Math.abs(Math.cos(t)),s=Math.abs(Math.sin(t)),h=b.h+Math.abs(b.slant||0)*b.w;
 const w2=(c*b.w+s*h)/2,h2=(s*b.w+c*h)/2;
 return {left:b.x-w2,right:b.x+w2,top:b.y-h2,bottom:b.y+h2,center:b.x,middle:b.y};
};
A.alignPicks=side=>{
 const rows=A.moveSet().map(v=>{
  const b=A.frame.boxes.find(q=>q.uid===id(v.a));
  return b&&{...v,rect:rect(b)};
 }).filter(Boolean);
 if(rows.length<2)return A.toast('至少需要两个可移动的可见对象');
 const axis=['left','right','center'].includes(side)?'x':'y';
 const lo=Math.min(...rows.map(r=>r.rect[axis==='x'?'left':'top'])),hi=Math.max(...rows.map(r=>r.rect[axis==='x'?'right':'bottom']));
 const pos=['left','top'].includes(side)?lo:['right','bottom'].includes(side)?hi:(lo+hi)/2;
 A.change(()=>{for(const r of rows)r.a[axis]=C.clamp(r[axis]+pos-r.rect[side],-4096,4096)});
};
A.markupBox=(b,cls='')=>{
 const h=b.h+Math.abs(b.slant||0)*b.w;
 return '<i class="selection-rect '+cls+'" style="left:'+((b.x-b.w/2)/12.8)+'%;top:'+((b.y-h/2)/7.2)+'%;width:'+b.w/12.8+'%;height:'+h/7.2+'%;transform:rotate('+(b.angle||0)+'deg)"></i>';
};
A.marquee=(root,start)=>{
 const el=document.createElement('div');el.className='edit-marquee';root.append(el);
 let bounds=null;
 return {
  draw(x,y){
   const l=Math.min(x,start[0]),t=Math.min(y,start[1]),r=Math.max(x,start[0]),b=Math.max(y,start[1]);
   bounds={l,t,r,b};
   Object.assign(el.style,{left:l/12.8+'%',top:t/7.2+'%',width:(r-l)/12.8+'%',height:(b-t)/7.2+'%'});
  },
  finish(boxes,cancel=false){
   el.remove();if(cancel||!bounds)return [];
   const {l,t,r,b}=bounds;
   return [...new Set(boxes.filter(q=>{
    const v=rect(q);return v.left<r&&v.right>l&&v.top<b&&v.bottom>t;
   }).map(q=>q.uid))];
  }
 };
};
// Keep file-backed skins, models and pixel art alive even after Cut,
// replacement of the project or eviction from the undo buffer.
A.makePacket=(s,keys,stands=[],from='2d')=>{
 const set=new Set(keys),actors=clone(s.actors.filter(v=>set.has(v.id))),labels=clone(s.labels.filter(v=>set.has(v.uid)));
 for(const v of labels){
  if(!v.bind||set.has(v.bind))continue;
  if(v.id==='platform')C.freePlatform(v,s);
  else{
   const point=C.resolvedLabel(v,A.frame?.anchors);
   v.x=point?.x??640;v.y=point?.y??360;v.bind='';
  }
 }
 return {actors,labels,stands:clone(stands.filter(p=>set.has(p.id))),from,count:actors.length+labels.length,serial:0};
};
A.materialize=(s,packet,three=false)=>{
 const actors=clone(packet.actors),labels=clone(packet.labels.filter(a=>!three||C.spatialLabel(a)));
 if(!actors.length&&!labels.length)throw Error(three?'只能把人物、生物或立体道具粘贴到 3D 布景':'请先复制一个对象');
 if(s.actors.length+actors.length>32||s.labels.length+labels.length>120)throw Error('空间不足，最多 32 个人物和 120 个元素');
 const mapping=new Map();
 for(const v of [...actors,...labels]){
  const k=id(v),newKey=(v.uid?'':'actor-')+C.uid();
  mapping.set(k,newKey);
  delete v.canvasLocked;delete v.lane;delete v.overflow;
  if(v.uid)v.uid=newKey;
  else{v.id=newKey;v.name=v.name.slice(0,45)+' 副本'}
  v.visible=true;
 }
 for(const a of labels){
  if(a.bind)a.bind=three?'':mapping.get(a.bind)||'';
  for(const key of ['particleFrom','particleTo','gazeTarget']){
   const owner=a[key];if(!owner)continue;
   if(mapping.has(owner))a[key]=mapping.get(owner);
   else if(!C.stageSubjects(s).some(o=>C.subjectId(o)===owner)&&!['camera',...((s.background.view?.cameraRig?.items||[]).map(v=>v.id))].includes(owner))a[key]='';
  }
 }
 for(const v of [...actors,...labels]){
  const o=v.occlusion;
  if(three)delete v.occlusion;
  else if(o?.kind==='under'&&mapping.has(o.id)&&!s.background.view?.stage?.some(p=>p.id===o.id))v.occlusion={kind:'back'};
 }
 const stands=clone(packet.stands.filter(p=>mapping.has(p.id)));
 for(const p of stands){
  p.id=mapping.get(p.id);delete p.pin;
  if(mapping.has(p.on))p.on=mapping.get(p.on);
  else{delete p.on;delete p.offset}
 }
 return {actors,labels,stands,keys:[...mapping.values()]};
};
A.copyLayers=(silent=false)=>{
 const keys=A.chosen(),p=A.makePacket(A.s,keys,A.s.background.view?.stage);
 if(!p.count){A.toast('请先选择要复制的人物或元素');return false}
 A.clip=p;
 if(!silent)A.toast('已复制 '+p.count+' 项 · Ctrl+V 粘贴');
 return true;
};
A.pasteLayers=(packet=A.clip)=>{
 if(!packet?.count){A.toast('请先按 Ctrl+C 复制人物或元素');return}
 const s=A.s,{actors,labels,keys}=A.materialize(s,packet);
 const objects=[...actors,...labels].filter(v=>!v.bind),d=24*(1+packet.serial%8);
 const feasible=(axis,max)=>{
  if(!objects.length)return 0;
  const vs=objects.map(v=>v[axis]),center=vs.reduce((a,b)=>a+b,0)/vs.length;
  return C.clamp(center+d>max-16?-d:d,-4096-Math.min(...vs),4096-Math.max(...vs));
 };
 const dx=feasible('x',1280),dy=feasible('y',720);
 for(const v of objects){v.x+=dx;v.y+=dy}
 A.change(()=>{
  s.actors.push(...actors);s.labels.push(...labels);
  A.setPicks(keys,keys.length===1);
 },false);
 packet.serial++;
 A.toast('已粘贴 '+keys.length+' 项'+(packet.stands.length?' · 副本为自由 2D 图层':''));
};
A.bufferStates=()=>A.clip?[{actors:A.clip.actors,labels:A.clip.labels,background:{},army:{}}]:[];
})();
