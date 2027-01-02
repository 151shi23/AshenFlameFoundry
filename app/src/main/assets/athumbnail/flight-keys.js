// Viewfinder preferences live on this device. Never copy shortcuts into
// a project, exported template, or a downloaded workshop entry.
(()=>{
'use strict';
const C=window.CoverStudio;
const storage='athumbnail.finder.keys.v1';
const common={forward:'KeyW',back:'KeyS',left:'KeyA',right:'KeyD',fine:'Shift'};
const defaults={camera:{...common,up:'Space',down:'Control'},light:{...common}};
const names={
 camera:{forward:'前进',back:'后退',left:'左移',right:'右移',up:'上升',down:'下降',fine:'按住微调'},
 light:{forward:'升高光源',back:'降低光源',left:'向左转光',right:'向右转光',fine:'按住微调'}
};
const labels={Control:'Ctrl',Shift:'Shift',Space:'空格',ArrowUp:'↑',ArrowDown:'↓',ArrowLeft:'←',ArrowRight:'→'};
const label=k=>labels[k]||k.replace(/^(Key|Digit)/,'').replace(/^Numpad/,'Num ');
const allowed=k=>typeof k==='string'&&(Object.hasOwn(labels,k)||/^(Key[A-Z]|(?:Digit|Numpad)\d)$/.test(k));
const code=k=>k.replace(/^(Shift|Control)(?:Left|Right)$/,'$1');
function read(){
 const data=structuredClone(defaults);
 try{
  const saved=JSON.parse(localStorage.getItem(storage));
  for(const mode in data){
   const keys=Object.keys(data[mode]),list=keys.map(k=>saved?.[mode]?.[k]);
   if(list.every(allowed)&&new Set(list).size===keys.length)keys.forEach((k,i)=>data[mode][k]=list[i]);
  }
 }catch{/* Storage may be unavailable in a portable session. */}
 return data;
}
// These are per-device input preferences, never camera/project values.
const prefKey='athumbnail.finder.motion.v1';
const tuning={
 camera:{sensitivity:['转向灵敏度',10,250,100,'%'],speed:['飞行速度',.2,48,14,' 格/秒'],wheel:['滚轮缩放',10,250,100,'%']},
 light:{sensitivity:['转光灵敏度',10,250,100,'%'],speed:['键盘转光速度',10,250,100,'%'],wheel:['滚轮曝光',10,250,100,'%']}
};
function preferences(){
 let saved;
 try{saved=JSON.parse(localStorage.getItem(prefKey))}catch{/* Use defaults. */}
 const result={};
 for(const mode of Object.keys(tuning)){
  const row=result[mode]={invert:saved?.[mode]?.invert===true};
  if(mode==='camera')row.wheelSpeed=saved?.camera?.wheelSpeed!==false;
  for(const [k,[,min,max,initial]] of Object.entries(tuning[mode])){
   const v=saved?.[mode]?.[k];
   const decimal=mode==='camera'&&k==='speed';
   row[k]=(decimal?Number.isFinite(v):Number.isInteger(v))&&v>=min&&v<=max?Math.round(v*10)/10:initial;
  }
 }
 return result;
}
let session=null,motionSession=null;
const hints=(mode,map)=>{
 const tip=(keys,n)=>'<span><kbd>'+keys+'</kbd> '+n+'</span>';
 const directions=['forward','left','back','right'].map(k=>label(map[k]));
 const combo=arr=>arr.join(arr.every(x=>x.length===1)?'':' ');
 return (mode==='camera'?tip('右键','转向')+tip(combo(directions),'移动')+tip(label(map.up),'上升')+tip(label(map.down),'下降'):
  tip('右键','转光')+tip(combo([directions[1],directions[3]]),'左右')+tip(combo([directions[0],directions[2]]),'高度')+tip('滚轮','曝光'))+tip(label(map.fine),'微调');
};
C.flightBindings=(d,{release,focus,signal})=>{
 const $=id=>document.getElementById(id);
 const current=()=>d.pane==='light'?'light':'camera';
 let maps=session||read(),motion=motionSession||preferences(),dialog=null;
 const show=()=>{
  for(const mode in maps)$(mode+'-keys').innerHTML=hints(mode,maps[mode]);
  d.nav?.syncSpeed();
 };
 function setSpeed(speed){
  if(!Number.isFinite(speed)||dialog||d.loading)return;
  const [,min,max]=tuning.camera.speed;
  speed=C.clamp(Math.round(speed*10)/10,min,max);
  if(speed===motion.camera.speed)return;
  motion.camera.speed=speed;motionSession=motion;
  try{localStorage.setItem(prefKey,JSON.stringify(motion))}catch{/* Keep this session's speed. */}
 }
 function edit(){
  if(d.loading||dialog)return;
  release();
  const next=structuredClone(maps),draft=structuredClone(motion);
  let mode=current(),pending='';
  const box=dialog=document.createElement('dialog');
  box.id='flight-settings';box.setAttribute('aria-labelledby','flight-title');
  box.innerHTML=`<header><b id="flight-title">操控设置</b><button class="icon" data-pref="close" aria-label="关闭键位设置">✕</button></header>
   <div class="flight-controls">
    <div class="bar"><button data-config="camera">取景移动</button><button data-config="light">光影调节</button></div>
    <div id="flight-tuning"></div>
    <div class="flight-layouts"><button data-layout="game">Shift 下降</button><button data-layout="arrows">方向键</button>
     <span class="fill"></span><button data-layout="reset" class="flat">恢复默认</button></div>
    <div id="flight-bindings"></div>
    <p id="flight-help" role="status"></p>
   </div><footer><small>保存到这台设备</small><span class="fill"></span><button data-pref="close">取消</button><button class="primary" data-pref="save">保存</button></footer>`;
  document.body.append(box);
  const note=t=>{$('flight-help').textContent=t};
  function refresh(msg){
   for(const el of box.querySelectorAll('[data-config]'))el.setAttribute('aria-pressed',String(el.dataset.config===mode));
   box.querySelector('[data-layout="game"]').hidden=mode!=='camera';
   const m=next[mode],active=mode==='camera'&&m.down==='Shift'&&m.fine==='Control';
   box.querySelector('[data-layout="game"]').setAttribute('aria-pressed',String(active));
   box.querySelector('[data-layout="arrows"]').setAttribute('aria-pressed',String(m.forward==='ArrowUp'&&m.back==='ArrowDown'&&m.left==='ArrowLeft'&&m.right==='ArrowRight'));
   const input=draft[mode];
   $('flight-tuning').innerHTML=Object.entries(tuning[mode]).map(([key,[name,min,max,,unit]])=>
    `<label><span>${name}</span><input type="range" min="${min}" max="${max}" step="${mode==='camera'&&key==='speed'?0.1:1}" id="flight-${key}" aria-label="${name}" data-motion="${key}" value="${input[key]}"><output for="flight-${key}">${input[key]}${unit}</output></label>`
   ).join('')+`<label class="flight-invert"><input type="checkbox" id="flight-invert" ${input.invert?'checked':''}>反转鼠标上下方向</label>`+
    (mode==='camera'?`<label class="flight-invert"><input type="checkbox" id="wheel-speed" ${input.wheelSpeed?'checked':''}>飞行时滚轮调速 · Alt + 滚轮切换为缩放</label>`:'');
   $('flight-tuning').oninput=e=>{
    const key=e.target.dataset.motion;
    if(key){
     input[key]=e.target.valueAsNumber;
     e.target.nextElementSibling.value=input[key]+tuning[mode][key][4];
    }else if(e.target.id==='flight-invert')input.invert=e.target.checked;
    else if(e.target.id==='wheel-speed')input.wheelSpeed=e.target.checked;
   };
   $('flight-bindings').innerHTML=Object.entries(names[mode]).map(([k,text])=>
    `<button type="button" data-bind="${k}" aria-pressed="${pending===k}"><span>${text}</span><kbd>${pending===k?'请按键':label(m[k])}</kbd></button>`).join('');
   box.querySelector('[data-pref="save"]').disabled=!!pending;
   note(msg||'点选动作后按新键，重复键会和原动作互换。左右 Shift、Ctrl 分别通用。');
  }
  function close(){
   dialog=null;box.close();box.remove();release();if(!signal.aborted)focus();
  }
  box.oncancel=e=>{e.preventDefault();if(pending){pending='';refresh()}else close()};
  box.onclick=e=>{
   const b=e.target.closest('button');if(!b)return;
   const {config,bind,pref,layout}=b.dataset;
   if(pref==='close'){close();return}
   if(pref==='save'&&!pending){
    session=maps=next;motionSession=motion=draft;
    let failed=false;
    try{localStorage.setItem(storage,JSON.stringify(maps));localStorage.setItem(prefKey,JSON.stringify(motion))}catch{failed=true}
    close();show();
    if(failed)C.app.warn('设备禁止本地存储，操控设置只在本次运行有效。');
    return;
   }
   pending='';
   if(config)mode=config;
   if(layout){
    if(layout==='reset'){
     next[mode]={...defaults[mode]};draft[mode].invert=false;
     if(mode==='camera')draft.camera.wheelSpeed=true;
     for(const [k,row] of Object.entries(tuning[mode]))draft[mode][k]=row[3];
    }
    if(layout==='game')next.camera={...defaults.camera,down:'Shift',fine:'Control'};
    if(layout==='arrows')next[mode]={...defaults[mode],forward:'ArrowUp',back:'ArrowDown',left:'ArrowLeft',right:'ArrowRight'};
   }
   if(bind){
    pending=bind;refresh('按下新的「'+names[mode][bind]+'」键，Esc 取消改键。');
    box.querySelector('[data-bind="'+bind+'"]').focus();return;
   }
   refresh(layout==='game'?'空格上升，Shift 下降，按住 Ctrl 微调。光影键位保持不变。':'');
  };
  box.onkeydown=e=>{
   if(!pending)return;
   e.preventDefault();e.stopPropagation();
   if(e.repeat||e.isComposing)return;
   const key=code(e.code),action=pending;
   if(key==='Escape'){pending='';refresh('这次改键已取消。')}
   else{
    if(!allowed(key)||e.metaKey||e.altKey||(e.ctrlKey&&key!=='Control')||(e.shiftKey&&key!=='Shift')){
     note('请按单个字母、数字、方向键、空格、Ctrl 或 Shift。按 Esc 可取消。');return;
    }
    const map=next[mode],other=Object.keys(map).find(k=>map[k]===key&&k!==action);
    if(other)map[other]=map[action];
    map[action]=key;pending='';
    refresh(other?'已互换「'+names[mode][action]+'」和「'+names[mode][other]+'」的键位。':names[mode][action]+'已设为 '+label(key)+'。');
   }
   box.querySelector('[data-bind="'+action+'"]').focus();
  };
  refresh();box.showModal();
 }
 show();
 $('flight-config').addEventListener('click',edit,{signal});
 signal.addEventListener('abort',()=>{if(dialog){dialog.close();dialog.remove();dialog=null}},{once:true});
 return {
  setSpeed,
  get camera(){return motion.camera},
  get motion(){return motion[current()]},
  get open(){return !!dialog},
  action:k=>{const m=maps[current()];return Object.keys(m).find(a=>m[a]===code(k))},
  isFine:e=>{const key=maps[current()].fine;return key==='Shift'&&e.shiftKey||key==='Control'&&e.ctrlKey}
 };
};
})();
