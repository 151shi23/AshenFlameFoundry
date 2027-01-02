(() => {
'use strict';
const C=window.CoverStudio,A=C.app;
const initialSplit=s=>({...C.defaultDuel(),paintBackground:s.background.kind==='empty',center:50,angle:0,line:'#ffffff',width:9});
const freePlayers=s=>s.actors.filter(a=>a.visible&&!A.positionLocked(a.id)).sort((a,b)=>a.x-b.x);
let current=0;
A.splitIndex=()=>C.clamp(current,0,A.s.duel?.dividers?.length||0);
A.chooseSplit=i=>{current=Number(i)||0;A.inspector(true);A.redraw()};
const tones=['#21b0fc','#ffc02e','#00bf90','#ff795f','#74a4ff','#eb6cc9'];
function remap(s,fn){
 for(const a of [...s.actors,...s.labels,...s.fx])if(a.lane)a.lane=fn(a.lane);
 if(s.duel.cross&&!['both','none'].includes(s.duel.cross))s.duel.cross=fn(s.duel.cross)||'none';
}
function addLine(){
 const d=A.s.duel,lines=C.splitLines(d);
 if(lines.length>=C.splitLimit-1){A.toast('最多可排成 '+C.splitLimit+' 屏');return}
 A.change(()=>{
  const last=lines.at(-1),x=(last.center+100)*.5;
  const evenlySpaced=lines.every((line,i)=>Math.abs(line.center-100*(i+1)/(lines.length+1))<.12);
  d.dividers??=[];
  d.dividers.push({center:Math.round(x*10)/10,angle:last.angle,line:last.line,width:last.width,tone:tones[lines.length-1]});
  current=lines.length;
  // Split the free space on the right without disturbing custom framing.
  // For a regular grid keep all widths equal.
  const added=d.dividers.at(-1);
  if(evenlySpaced||x>95||[0,720].some(y=>C.seamX(added,y)>1268||C.seamX(added,y)-C.seamX(last,y)<34||C.seamX(d,y)<12))C.spaceSplits(d);
 });
}
function removeLine(){
 const s=A.s,d=s.duel,i=A.splitIndex(),lines=C.splitLines(d),sides=C.splitSides(d);
 if(lines.length===1){A.change(()=>{d.enabled=false});return}
 A.change(()=>{
  const drop=i===0?1:i;
  if(i===0){
   const {width,angle,center,line}=lines[1];Object.assign(d,{width,angle,center,line});
  }else if(i<lines.length-1)lines[i+1].tone=lines[i].tone;
  d.dividers.splice(drop-1,1);
  if(!d.dividers.length){delete d.dividers;d.center=C.clamp(d.center,20,80)}
  const next=C.splitSides(d);
  remap(s,side=>{
   const idx=sides.indexOf(side);
   return next[idx>i?idx-1:idx]||'';
  });
  current=Math.max(0,i-1);
 });
}
A.openSplit=()=>{
 const s=A.s;
 A.canvasStand.off();A.directPose.off2D();A.showGuides=true;
 const open=()=>{A.selectObject('bg',false);A.directPick=true};
 if(!s.duel?.enabled)A.change(()=>{if(!s.duel)current=0;s.duel??=initialSplit(s);s.duel.enabled=true;open()},false);
 else{open();A.refresh(false)}
 const group=document.querySelector('#properties details[data-id="分屏构图"]');
 if(group){group.open=true;group.parentElement.scrollTop=0}
 A.$('stage').focus({preventScroll:true});
};
A.duelActions={
 'split-add':addLine,
 'split-remove':removeLine,
 'split-select':i=>A.chooseSplit(i),
 'split-even':()=>A.change(()=>C.spaceSplits(A.s.duel)),
 'split-pair':()=>{
  const s=A.s,sides=C.splitSides(s.duel),n=sides.length,people=freePlayers(s).slice(0,n);
  if(s.actors.length+(n-people.length)>32){A.toast('人物已满，请先解锁自由人物');return}
  A.change(()=>{
   const d=s.duel;
   while(people.length<n){
    const i=people.length;
    const actor=C.blankActor('actor-'+C.uid(),n>2?'人物 '+(i+1):i?'右侧人物':'左侧人物',i%2?'alex':'steve');
    actor.yaw=i?26:334;actor.pose='calm';s.actors.push(actor);people.push(actor);
   }
   for(const [i,a] of people.entries()){
    a.lane=sides[i];
    const [l,r]=C.sideBounds(d,i);
    a.x=Math.round((l+r)*.5);
    a.y=675;a.size=Math.max(96,Math.min(590,Math.max(390,a.size),n>2?(r-l)*1.72:590));
    if(n>2)a.y=Math.round(360+a.size*.5);
    delete s.background.keptFeet?.[a.id];
   }
  });
 },
 'swap-colors':()=>A.change(()=>{
  const d=A.s.duel,i=A.splitIndex(),j=d.dividers?.length||0;
  const l=i?d.dividers[i-1]:d,r=i<j?d.dividers[i]:d,k=i?'tone':'left',v=i<j?'tone':'right';
  [l[k],r[v]]=[r[v],l[k]];
 }),
 'swap-players':()=>{
  const s=A.s,sides=C.splitSides(s.duel),i=A.splitIndex(),l=s.actors.find(a=>a.lane===sides[i]),r=s.actors.find(a=>a.lane===sides[i+1]);
  if(!l||!r){A.toast('需要在选中分隔线两侧各放一名人物');return}
  if([l,r].some(a=>A.positionLocked(a.id))){A.toast('有锁定的 3D 站位或图层，请在画布调整站位');return}
  A.change(()=>{
   [l.x,r.x]=[r.x,l.x];[l.lane,r.lane]=[r.lane,l.lane];[l.name,r.name]=[r.name,l.name];
   for(const a of [l,r])C.mirrorActor(a);
   for(const m of s.labels){
    if(m.bind===l.id||m.bind===r.id){m.x=-m.x;m.angle=-m.angle}
    else if(sides.length===2&&!m.bind&&m.y>550&&m.text&&Math.abs(m.x-640)>140)m.x=1280-m.x;
   }
  });
 },
 'duel-reset':()=>A.change(()=>{
  current=0;
  A.s.duel=structuredClone((C.templateById[A.s.ref]?C.template(A.s.ref).duel:null)||initialSplit(A.s));
  remap(A.s,side=>C.splitSideValid(A.s.duel,side)?side:'');
 })
};
})();
