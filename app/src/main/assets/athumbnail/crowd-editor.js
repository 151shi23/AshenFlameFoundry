/* Drawing and editing a 3D cast is intentionally independent of the
   2D perspective army. Gestures are transactional and keep the existing
   scene, including its original camera, intact on cancellation. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,icon}=A,deg=Math.PI/180;
const tools={
 brush:['画笔','在地面涂出人群 · 按住 Alt 擦除'],
 route:['路线','沿地面拖动绘制队列，自动绕开障碍'],
 rows:['方阵','从一角拖到对角，按地形排队'],
 ring:['围圈','从圆心向外拉出半径，成员朝向中心'],
 arc:['半圆','从圆心拖向队伍中间，朝向圆心'],
 erase:['橡皮','擦掉本队局部成员，半径 0 可点选单人'],
 pick:['独立成角色','点击一名队员，将其转为独立角色'],
 point:['朝向落点','点选一个方块，让全队看向这里'],
 move:['移动整队','点选整队的新中心，重新匹配地形'],
 copy:['复制整队','点选新队伍中心，原队会保留']
};
const glyphs={
 brush:[[6,6],[12,6],[18,6],[6,12],[12,12],[18,12],[24,12],[12,18],[18,18]],
 route:[[3,19],[8,19],[12,15],[12,9],[16,5],[22,5],[27,5]],
 rows:Array.from({length:12},(_,i)=>[6+i%4*6,6+Math.floor(i/4)*6]),
 erase:[[5,6],[11,6],[17,6],[5,12],[5,18],[11,18],[17,18],[23,18]]
};
for(const [key,n] of [['arc',8],['ring',12]])glyphs[key]=Array.from({length:n},(_,i)=>{
 const a=(key==='ring'?i*2/n:i/(n-1))*Math.PI;
 return [15-Math.cos(a)*11,(key==='arc'?17:12)-Math.sin(a)*9];
});
const glyph=k=>`<svg viewBox="0 0 30 24" aria-hidden="true">${glyphs[k].map(([x,y])=>`<rect x="${x-1.8}" y="${y-1.8}" rx=".55" width="3.6" height="3.6" fill="currentColor"/>`).join('')}${k==='erase'?'<path d="M15 10h11" stroke="#ff9e98" stroke-width="2.5"/>':''}</svg>`;
const select=(label,key,options,value)=>`<label class="stand-pair"><span>${label}</span><select data-team-setting="${key}" aria-label="${label}">${A.option(options,value)}</select></label>`;
const toggle=(text,k,value)=>`<label><input type="checkbox" data-team-setting="${k}" ${value?'checked':''}>${text}</label>`;
const slider=(text,k,min,max,value,unit='',step=1)=>`<label class="team-range"><span>${text}</span><input type="range" aria-label="${text}" data-team-setting="${k}" min="${min}" max="${max}" step="${step}" value="${value}"><output>${value}${unit}</output></label>`;
const action=(name,label,style='',disabled=false,content='')=>`<button type="button" data-team-action="${name}" class="${style}" ${disabled?'disabled':''}>${content}${label}</button>`;
const presetKey='athumbnail.team.styles.v1';
function saved(){
 try{
  const list=JSON.parse(localStorage.getItem(presetKey)||'[]');
  if(Array.isArray(list))return list.filter(r=>r&&typeof r.name==='string'&&r.name.length<=30&&C.validTeamLook(r.look)).slice(0,24);
 }catch{}
 return [];
}
const centre=C.teamCentre;
const colour={diamond:'#55e2ef',netherite:'#b8a3de',leather:'#db9962',gold:'#ffe587',copper:'#f28c5f',none:'#90ecc3'};
C.setupTeamStudio=(d,api)=>{
 const {view,shelf,markers,track,on,coords,controls,draw,refresh,status,dim,leave,selectActor}=api;
 const lens=$('lens'),search=$('space-search').parentElement,mod=search.parentElement.querySelector('.space-mod');
 const isOpen=()=>api.category()==='team',active=()=>isOpen()&&d.pane==='stage';
 const tool={mode:'brush',radius:1,spacing:1,lanes:1,density:100,step:1};
 let selected='',pending=null,stroke=null,hover=null,schedule=0,section='',back=null,loadSeq=0;
 const cur=()=>d.teams.find(t=>t.id===selected)||(pending?.id===selected?pending:null);
 const current=()=>{
  let t=cur();
  if(!t){
   t=d.teams.find(g=>g.dim===dim())||C.worldTeam(dim(),d.teams.length);
   selected=t.id;pending=d.teams.includes(t)?null:t;
  }
  return t;
 };
 const inScene=t=>d.teams.includes(t);
 const rivals=t=>d.teams.filter(u=>u!==t&&u.dim===t.dim&&u.points.length);
 const aimAt=(t,u)=>{
  t.follow='team';t.targetId=u?.id||'';t.target=u?centre(u.points):null;
 };
 const hint=()=>tools[tool.mode][1];
 const panel=(name,title,body)=>`<details data-team-panel="${name}" ${section===name?'open':''}><summary>${title}</summary>${body}</details>`;
 const present=(t,now=true)=>{
  if(t!==cur()||A.space!==d||!isOpen())return;
  if(now){controls();draw();api.showTrack();d.history?.flush()}
  view.focus({preventScroll:true});
 };
 function selectId(id,keepDraft=false){
  if(!keepDraft||pending?.dim!==dim()||d.teams.length>=C.teamLimit)pending=null;
  selected=id||'';hover=null;section='';tool.mode='brush';
  current();lens.closest('.space-inspector').scrollTop=0;
 }
 function resetMode(){
  if(stroke)stop(null,true);
  view.style.cursor='';hover=null;
  search.hidden=mod.hidden=false;
 }
 function create(){
  if(d.teams.length>=C.teamLimit){status('已有 '+C.teamLimit+' 支队伍，可以先移除空队');return}
  if(pending){
   selectId(pending.id,true);
   status('已选中待绘制的队伍，在地面按住左键绘制');return;
  }
  pending=C.worldTeam(dim(),d.teams.length);selected=pending.id;
  tool.mode='brush';section='';status('在地面画出新队伍，松开鼠标完成');
 }
 function palette(){
  const y=shelf.scrollTop,t=current();
  search.hidden=mod.hidden=true;
  const rows=[...d.teams,...pending?[pending]:[]];
  shelf.innerHTML=`<div class="team-shelf">
   <div class="team-top"><b>队伍</b>${action('new',pending?'待绘制':'新建','',pending?t===pending:rows.length>=C.teamLimit,icon('plus'))}</div>
   <div class="team-list">${rows.map(u=>`<div class="team-row" data-team-id="${esc(u.id)}" aria-current="${u===t}">
    <button type="button" data-team-action="switch"><i style="background:${colour[u.armor]||'#aabeda'}"></i><span class="cut">${esc(u.name)}</span><small>${u===pending?'待绘制':u.points.length+' 人'}</small></button>
    <button data-team-action="hide" title="${u.visible?'隐藏':'显示'}队伍" aria-label="${u.visible?'隐藏':'显示'}队伍" aria-pressed="${!u.visible}">${icon(u.visible?'eye':'hide')}</button>
    <button data-team-action="lock" title="${u.locked?'解锁':'锁定'}队伍" aria-label="${u.locked?'解锁':'锁定'}队伍" aria-pressed="${u.locked}">${icon(u.locked?'lock':'unlock')}</button>
   </div>`).join('')}</div>
   <div class="team-top"><b>绘制人群</b><small>${C.teamTotal(d.teams)} / ${C.castLimit}</small></div>
   <div class="team-brushes">${['brush','route','rows','ring','arc','erase'].map(k=>`<button type="button" data-team-mode="${k}" aria-pressed="${tool.mode===k}" title="${tools[k][1]}">${glyph(k)}${tools[k][0]}</button>`).join('')}</div>
   <div class="team-caption">${hint()}</div>
   ${['brush','erase'].includes(tool.mode)?slider('半径','radius',0,12,tool.radius,' 格'):''}
   ${tool.mode==='route'?slider('列数','lanes',1,7,tool.lanes):''}
   ${!['erase','point','pick','move','copy'].includes(tool.mode)?slider('间距','spacing',1,6,tool.spacing,' 格')+slider('密度','density',5,100,tool.density,'%',5):''}
   ${select('跨阶','step',{0:'仅平地','0.5':'半格',1:'一格 · 自动绕行',2:'两格'},tool.step)}
   ${action('overview',back?'返回原机位':'俯看布阵','team-overview',false,icon('focus'))}
  </div>`;
  shelf.scrollTop=y;
 }
 function show(){
  palette();
  const t=current(),count=t.points.length,all=d.draft.actors;
  const roles=Object.fromEntries(all.filter(a=>d.stands.some(q=>q.id===a.id&&q.dim===dim())).map(a=>[a.id,a.name]));
  const poses=Object.fromEntries(C.poses.map(p=>[p.id,p.name]));
  const pool=Object.fromEntries(C.skinStyles.map(p=>[p.id,p.name]));
  const gear=Object.fromEntries([...new Set(['none',t.item,t.left,...C.defaultItems.map(s=>'item/'+s)])].map(k=>[k,k==='none'?'空手':C.resourceName(k)]));
  const looks=saved(),disabled=t.locked||!t.visible||t.dim!==dim();
  const others=rivals(t),rival=others.find(u=>u.id===t.targetId);
  const options=Object.fromEntries(others.map(u=>[u.id,u.name+(u.visible?'':'（隐藏）')]));
  if(!rival)options['']='选择队伍';
  const mutual=rival?.follow==='team'&&rival.targetId===t.id;
  const aim=select('朝向','follow',{camera:'跟随镜头',fixed:'统一方向',path:'沿路线 / 向圆心',point:'朝向指定点',away:'背对指定点',...(Object.keys(roles).length||t.follow==='actor'?{actor:'跟随角色'}:{}),...(others.length||t.follow==='team'?{team:'面向另一队'}:{}),scatter:'随机朝向'},t.follow);
  const mode=(k,text)=>`<button type="button" data-team-mode="${k}" aria-pressed="${tool.mode===k}" ${!count&&k!=='point'||k==='copy'&&d.teams.length+(pending?1:0)>=C.teamLimit?'disabled':''}>${text}</button>`;
  lens.innerHTML=`<section class="stand-pane team-inspector">
   <div class="team-top"><b>人群布景</b><small id="team-count">${count} 人</small></div>
   <div class="team-note" ${!disabled?'hidden':''}>${t.locked?'队伍已锁定，先解锁再编辑。':t.dim!==dim()?'队伍在另一个维度。':'队伍已隐藏，显示后可以编辑。'}</div>
   <fieldset ${disabled?'disabled':''}>
   <label class="stand-pair"><span>队名</span><input type="text" aria-label="队名" maxlength="30" data-team-setting="name" value="${esc(t.name)}"></label>
   <div class="team-line">${mode('move','移动整队')}${mode('copy','复制整队')}${mode('pick','独立成角色')}</div>
   ${aim}
   ${t.follow==='actor'?select('角色','targetId',Object.keys(roles).length?roles:{'':'先放置角色'},t.targetId):''}
   ${t.follow==='team'?select('目标队伍','targetId',options,rival?.id||'')+
    `<div class="team-line">${action('face-both',mutual?'两队已相向':rival?.locked?'目标队伍已锁定':'让两队互相面向','',mutual||!count||!rival||rival.locked||!rival.visible)}</div>`:''}
   ${t.follow==='fixed'?slider('角度','heading',0,360,t.heading,'°'):''}
   ${['point','away'].includes(t.follow)?`<div class="team-line">${mode('point',t.target?'重选落点':'在地面选点')}<small>${t.target?t.target.map(x=>+x.toFixed(1)).join(' / '):'点击地面'}</small></div>`:''}
   ${select('动作','pose',poses,t.pose)}
   ${select('盔甲','armor',{none:'无盔甲',...C.armors},t.armor)}
   ${select('皮肤','skin',{mix:'多款混排 · '+(t.skins.length>1?t.skins.length:4)+' 款',...pool},t.skins.length===1?t.skins[0]:'mix')}
   ${panel('appearance','服装、手持与皮肤混排',
     select('右手','item',gear,t.item)+select('左手','left',gear,t.left)+
     ([t.item,t.left].some(k=>k!=='none'&&k!=='item/shield')?select('持物姿势','carry',C.carryOptions,t.carry||'auto'):'')+
     select('纹饰','trim',C.trimStyles,t.trim)+select('材质','trimColor',C.trimColors,t.trimColor)+
     `<div class="team-checks">${toggle('附魔光泽','glint',t.glint)}${t.armor!=='none'?toggle('隐身留甲','armorOnly',t.armorOnly):''}${t.left==='item/shield'||t.item==='item/shield'?toggle('横向持盾','shieldHorizontal',t.shieldHorizontal):''}</div>
     <div class="team-caption">可混排最多 12 款内置皮肤</div>
     <div class="team-skins scroll">${Object.entries(pool).map(([id,name])=>`<label><input type="checkbox" data-team-skin="${esc(id)}" ${t.skins.includes(id)?'checked':''}>${esc(name)}</label>`).join('')}</div>`)}
   ${panel('variation','变化与队员身高',slider('朝向误差','jitter',0,90,t.jitter,'°')+slider('身高','height',.8,3.5,t.height,' 格',.02)+
    `<div class="team-checks">${toggle('交错步伐','shiftPose',t.shiftPose)}${toggle('动作镜像','mirror',t.mirror)}</div>${action('seed','重新分配皮肤与步伐','team-overview')}`)}
   ${panel('saved','阵容预设',`<div class="team-line">${action('save','保存当前阵容')}${action('from2d','套用 2D 人群外观')}</div><small>只保存外观和动作，站位按新地形绘制。</small>`+
    looks.map((p,i)=>`<div class="team-line" data-team-preset="${i}">${action('load',esc(p.name))}${action('forget','移除')}</div>`).join(''))}
   </fieldset>
   <div class="team-line">${action('clear','清空站位','',disabled||!count)}${action('delete',t===pending?'取消新队伍':'移除队伍','team-danger',t.locked||!inScene(t)&&!d.teams.length)}</div>
  </section>`;
  $('space-current').innerHTML='<b>地形吸附</b>　跳过水面、障碍和头顶空间不足的位置。<br>右键转镜头 · Esc 返回选择';
  for(const el of lens.querySelectorAll('[data-team-panel]'))el.ontoggle=()=>{
   if(!el.isConnected)return;
   if(el.open){
    section=el.dataset.teamPanel;
    for(const other of lens.querySelectorAll('[data-team-panel][open]'))if(other!==el)other.open=false;
   }else if(section===el.dataset.teamPanel)section='';
  };
  counts();
 }
 function counts(){
  const t=cur(),node=$('team-count');if(!node||!t)return;
  const total=t.points.length;
  const text=total+' 人'+(stroke?.plan?.changed?' · '+(stroke.mode==='erase'?'−':'+')+stroke.plan.changed:'');
  if(node.textContent!==text)node.textContent=text;
 }
 function chooseMode(k){
  if(!Object.hasOwn(tools,k)||stroke)return;
  const t=current();
  if(!t.visible||t.locked||t.dim!==dim()){status('先选择当前维度内可见且未锁定的队伍');return}
  d.pane='stage';tool.mode=k;hover=null;view.focus({preventScroll:true});controls();status(hint());
 }
 function overview(){
  if(back){
   d.selected=back.selected;d.opt=back.opt;back=null;
  }else{
   back={selected:d.selected,opt:structuredClone(d.opt)};
   const t=current(),base=d.stands.find(p=>p.dim===dim());
   const at=t.points.length?centre(t.points):base?.at||C.sceneSupport(d.frame?.pic,d.frame?.cam,d.data,640,505)?.at;
   const scene=at?at.map((v,i)=>v-d.data.origin[i]):d.opt.at.slice();
   const r=t.points.reduce((v,p)=>Math.max(v,Math.hypot(p[0]-at[0],p[2]-at[2])),0);
   d.selected=-1;d.opt={at:scene,angle:d.frame?.cam?.yaw??d.opt.angle,elevation:48,distance:Math.max(17,Math.min(168,r*2.55+4)),side:0,shiftY:360,f:771,extend:d.opt.extend,bank:0};
  }
  hover=null;controls();refresh();d.history.flush();
 }
 function updateLook(t,look){
  const n=++loadSeq;
  C.prepareItems([look.item,look.left]).then(()=>{
   if(A.space!==d||n!==loadSeq||t!==cur()||t.locked||d.loading)return;
   d.history.flush();C.applyTeamLook(t,look);present(t);
  }).catch(A.warn);
 }
 function remove(){
  const t=cur();if(!t||t.locked||stroke)return;
  if(t===pending){selectId();controls();api.showTrack();status('已取消新队伍');return}
  if(!inScene(t))return;
  d.history.flush();
  // Keep the last point when a target is removed.
  for(const u of d.teams)if(u.follow==='team'&&u.targetId===t.id){
   if(t.points.length)u.target=centre(t.points);
   u.targetId='';u.follow='point';
  }
  d.teams=d.teams.filter(q=>q!==t);selectId(d.teams[0]?.id||pending?.id,true);
  present(current());status('已移除队伍 · Ctrl+Z 撤销');
 }
 function click(e){
  const el=e.target.closest('button');if(!el||d.loading||stroke)return;
  const k=el.dataset.teamAction,mode=el.dataset.teamMode;
  if(!k&&!mode)return;
  if(mode){chooseMode(mode);return}
  const id=el.closest('[data-team-id]')?.dataset.teamId;
  const t=!id?current():id===pending?.id?pending:d.teams.find(g=>g.id===id);
  if(!t)return;
  d.nav.release();d.history.flush();d.pane='stage';
  if(k==='switch'){if(id!==selected)selectId(id,true);controls();api.showTrack();return}
  if(k==='overview'){overview();return}
  if(k==='new'){create();controls();api.showTrack();return}
  if(k==='delete'){remove();return}
  if(k==='hide')t.visible=!t.visible;
  else if(k==='lock')t.locked=!t.locked;
  else if(t.locked)return;
  else if(k==='face-both'){
   const u=rivals(t).find(p=>p.id===t.targetId);
   if(!u||!u.visible||u.locked||!t.points.length)return;
   aimAt(u,t);status('两队会随对方的位置转向 · Ctrl+Z 撤销');
  }
  else if(k==='seed')t.seed=(t.seed+7919)%99991;
  else if(k==='clear'){t.points=[];tool.mode='brush'}
  else if(k==='from2d'){updateLook(t,d.draft.army);return}
  else if(['load','save','forget'].includes(k)){
   const presets=saved(),index=Number(el.closest('[data-team-preset]')?.dataset.teamPreset);
   if(k==='load'){if(presets[index])updateLook(t,presets[index].look);return}
   if(k==='forget')presets.splice(index,1);
   else presets.unshift({name:t.name,look:C.teamLook(t)});
   try{
    localStorage.setItem(presetKey,JSON.stringify(presets.slice(0,24)));
    status(k==='save'?'阵容已保存到本机':'已移除阵容预设');
   }catch{status('本机空间不足，无法保存阵容')}
   show();return;
  }
  present(current());
 }
 on(shelf,'click',click);on(lens,'click',click);
 function settings(e){
  const el=e.target,k=el.dataset.teamSetting,t=cur(),skin=el.dataset.teamSkin;
  if(!isOpen()||!t||(!k&&!skin)||d.loading||stroke)return;
  if(el.type==='range'){
   const unit=el.nextElementSibling.textContent.replace(/^[\d.-]+/,'');
   el.nextElementSibling.textContent=el.value+unit;
  }
  if(k&&k!=='mode'&&Object.hasOwn(tool,k)){tool[k]=Number(el.value);return}
  if(t.locked||!t.visible||t.dim!==dim())return;
  if(e.type==='input'&&el.type!=='range')return;
  const v=el.type==='checkbox'?el.checked:el.type==='range'?el.valueAsNumber:el.value;
  if(k==='item'||k==='left'){updateLook(t,{...t,[k]:v});return}
  if(k==='skin')t.skins=v==='mix'?['steve','alex','kai','zuri']:[v];
  else if(skin){
   const s=Array.from(lens.querySelectorAll('[data-team-skin]:checked'),n=>n.dataset.teamSkin);
   if(s.length<1||s.length>12){el.checked=!el.checked;status('选择 1 到 12 款皮肤');return}
   t.skins=s;
  }else if(k==='name')t.name=v.replace(/[<>]/g,'').trim().slice(0,30)||t.name;
  else if(k==='carry'||Object.hasOwn(t,k))t[k]=v;
  if(k==='armor'&&v==='none')t.armorOnly=false;
  if(k==='follow'){
   if(v==='team'){
    const other=rivals(t);aimAt(t,other.find(u=>u.visible)||other[0]);
   }
   if(v==='actor'){
    t.targetId=d.stands.find(p=>p.dim===dim()&&d.draft.actors.some(a=>a.id===p.id))?.id||'';
    t.target=d.stands.find(p=>p.id===t.targetId)?.at.slice()||null;
   }
   if(['point','away'].includes(v)){tool.mode='point';status(tools.point[1])}
   else if(tool.mode==='point')tool.mode='brush';
  }
  if(k==='targetId'){
   if(t.follow==='team')aimAt(t,rivals(t).find(u=>u.id===v));
   else t.target=d.stands.find(p=>p.id===v)?.at.slice()||null;
  }
  if(e.type==='input'){api.live();return}
  const scroll=lens.closest('.space-inspector'),st=scroll.scrollTop,sy=lens.querySelector('.team-skins')?.scrollTop;
  controls();draw();api.showTrack();d.history.flush();
  scroll.scrollTop=st;if(sy)lens.querySelector('.team-skins').scrollTop=sy;
 }
 for(const el of [shelf,lens])for(const key of ['input','change'])on(el,key,settings);
 function promote(t,index){
  if(d.stands.length>=32||d.draft.actors.length>=32){status('角色和物体已达上限，先移除一项');return}
  const p=t.points[index],v={cam:d.frame.cam,origin:d.data.origin,stage:d.stands,teams:d.teams,
   match:$('match-light').checked,render:C.renderPrefs(d)};
  const style=C.memberLook(t,p,C.teamTarget(t,v)),a=C.memberActor(t,p,v,0,v.cam.pitch);
  a.name=t.name+' · 队员';a.id='actor-'+C.uid();
  delete a.unit;delete a.unitDye;delete a.castUnit;
  d.draft.actors.push(a);d.newIDs.push(a.id);
  d.stands.push({id:a.id,at:p.slice(0,3),dim:t.dim,height:t.height,heading:style.heading,raise:0});
  t.points.splice(index,1);
  selectActor(a.id);draw();d.history.flush();status('已独立成角色，可改皮肤、装备和动作');
 }
 function relocate(t,hit,copy){
  if(!t.points.length)return;
  if(copy&&(d.teams.length+(pending?1:0)>=C.teamLimit||C.teamTotal(d.teams)+t.points.length>C.castLimit)){
   status('队伍或总人数已达上限');return;
  }
  const c=centre(t.points),delta=hit.map((v,i)=>i===1?v-c[i]:Math.round(v-c[i]));
  const find=C.teamTerrain(d.data,t.height,tool.step,d.frame.cam.extend!==false,d.stands),taken=new Map();
  function reserve(p,height){
   const key=Math.floor(p[0])+','+Math.floor(p[2]);if(!taken.has(key))taken.set(key,[]);
   taken.get(key).push([p[1],height]);
  }
  for(const q of d.teams)if(q.dim===t.dim&&(copy||t!==q))for(const p of q.points)reserve(p,q.height);
  for(const p of d.stands)if(!p.cut&&p.dim===t.dim)reserve([p.at[0],p.at[1]+(p.raise||0),p.at[2]],p.height);
  const dst=[];
  for(const p of t.points){
   const x=p[0]+delta[0],z=p[2]+delta[2],a=Math.floor(x),b=Math.floor(z),h=find(a,b,p[1]+delta[1]);
   if(h==null||taken.get(a+','+b)?.some(([v,y])=>v<h+t.height-.05&&v+y>h+.05)){
    status('地面不完整或有其他人，请换个位置。原队伍已保留');return;
   }
   const at=[x,h,z];reserve(at,t.height);dst.push([...at,p[3],...C.standLight(d.data,{at,height:t.height})]);
  }
  if(copy){
   t={...structuredClone(t),id:'team-'+C.uid(),name:t.name.slice(0,24)+' 副本'};
   d.teams.push(t);selectId(t.id,true);
  }
  t.points=dst;tool.mode='brush';present(t);status(copy?'已复制整队':'已按照地形重新站位');
 }
 function surface(xy,mode,t){
  if(!d.frame)return null;
  if(mode==='erase'){
   const hit=d.teamHits?.at(...xy);
   if(hit?.id===t.id)return t.points[hit.index]?.slice(0,3)||null;
  }
  const {pic,cam}=d.frame;
  return C.teamSurface(pic,cam,d.data,...xy,d.stands,mode==='point'?.1:t.height);
 }
 function append(hit){
  if(!stroke||!hit)return;
  const path=stroke.path,last=path.at(-1);
  if(last&&hit.every((n,i)=>n===last[i]))return;
  if(['rows','ring','arc'].includes(stroke.mode)&&path.length>1)path[1]=hit;
  else if(path.length<300)path.push(hit);
  stroke.dirty=true;
 }
 function update(){
  if(!stroke?.dirty)return;
  stroke.dirty=false;
  stroke.plan=C.planTeam(d.data,stroke.t,stroke.path,{...tool,mode:stroke.mode,extend:d.frame.cam.extend!==false},d.teams,d.stands);
 }
 function paint(){
  if(!active())return;
  if(markers.hidden)markers.hidden=false;
  if(view.style.cursor!=='crosshair')view.style.cursor='crosshair';
  if(!$('stage-snap').hidden)$('stage-snap').hidden=true;
  for(const el of $('stage-tools').querySelectorAll('button')){
   const value=String(el.dataset.stageTool==='team');
   if(el.getAttribute('aria-pressed')!==value)el.setAttribute('aria-pressed',value);
  }
  const caption=tools[tool.mode][0]+' · Esc 返回选择';
  if($('space-instruction').textContent!==caption)$('space-instruction').textContent=caption;
  const cam=d.frame?.cam;if(!cam)return;
  const project=p=>C.projectPoint(cam,p.slice(0,3).map((v,i)=>v-d.data.origin[i]));
  const t=current(),target=C.teamTarget(t,{stage:d.stands,teams:d.teams,origin:d.data.origin,cam}),mode=stroke?.mode||tool.mode;
  const color=mode==='erase'?'#ff8e88':'#7bffe4',g=markers.getContext('2d');
  g.save();g.setTransform(markers.width/1280,0,0,markers.height/720,0,0);
  g.clearRect(0,0,1280,720);g.lineWidth=1.25;g.strokeStyle='#162235';g.fillStyle=color;
  function dot(p,r=4){
   const q=project(p);if(q.forward<.1||q.x<0||q.y<0||q.x>=1280||q.y>=720)return;
   g.beginPath();g.arc(q.x,q.y,r,0,Math.PI*2);g.fill();g.stroke();
  }
  if(hover&&['brush','erase','rows','arc','ring','point','move','copy','route'].includes(mode)){
   const rad=['brush','erase'].includes(mode)?tool.radius+.48:.49;
   const points=Array.from({length:32},(_,i)=>project([hover[0]+rad*Math.cos(i*Math.PI/16),hover[1]+.013,hover[2]+rad*Math.sin(i*Math.PI/16)]));
   if(points.every(p=>p.forward>.05)){
    g.save();g.beginPath();for(const p of points)g.lineTo(p.x,p.y);g.closePath();
    g.globalAlpha=.17;g.fill();g.globalAlpha=1;g.strokeStyle=color;g.lineWidth=2.5;g.stroke();g.restore();
   }
   dot(hover);
  }
  if(stroke?.plan){
   const plan=stroke.plan;
   if(mode==='erase'){
    const kept=new Set(plan.points);
    for(const p of t.points)if(!kept.has(p))dot(p,6);
   }else for(let i=t.points.length;i<plan.points.length;i++)dot(plan.points[i],5);
  }
  if(target&&t.follow!=='camera'&&t.visible){
   const q=project(target);
   if(q.forward>.1){
    g.translate(q.x,q.y);g.strokeStyle='#ffdf8b';g.lineWidth=3;
    g.beginPath();g.arc(0,0,15,0,Math.PI*2);g.moveTo(0,-23);g.lineTo(0,23);g.moveTo(-23,0);g.lineTo(23,0);g.stroke();
   }
  }
  g.restore();counts();
 }
 function stop(e,cancel=false){
  if(!stroke||e&&stroke.pointer!==e.pointerId)return;
  if(schedule){cancelAnimationFrame(schedule);schedule=0}
  if(!cancel){
   if(e)append(surface(coords(e),stroke.mode,stroke.t));
   update();
  }
  const {t,plan,mode,pointer}=stroke;stroke=null;
  if(view.hasPointerCapture(pointer))view.releasePointerCapture(pointer);
  hover=null;
  if(cancel||!plan?.changed){
   paint();status(cancel?'已取消本次绘制':plan?.full?'场景人数已达上限':'没有可修改的落点，检查高度或已有队员');return;
  }
  if(!inScene(t)){d.teams.push(t);pending=null}
  t.points=plan.points;
  if(['route','ring','arc'].includes(mode)&&t.follow==='camera')t.follow='path';
  present(t);
  status((mode==='erase'?'擦除 ':'新增 ')+plan.changed+' 人 · 本队 '+t.points.length+' 人'+(plan.full?' · 已达人数上限':plan.skipped?' · 已跳过障碍':'')+' · Ctrl+Z 撤销');
 }
 on(view,'pointerdown',e=>{
  if(!active()||e.button!==0||!e.isPrimary||d.loading||stroke||!d.frame)return;
  e.preventDefault();e.stopImmediatePropagation();d.nav.release();view.focus({preventScroll:true});d.history.flush();
  const t=current(),mode=e.altKey?'erase':tool.mode,xy=coords(e);
  if(t.locked||!t.visible||t.dim!==dim()){status('先显示并解锁当前维度的队伍');return}
  if(mode==='pick'){
   const member=d.teamHits?.at(...xy);
   if(!member||member.id!==t.id){status('点击当前队伍中可见的成员');return}
   promote(t,member.index);return;
  }
  const hit=surface(xy,mode,t);
  if(!hit){status('请点击有足够站立空间的地面');return}
  if(mode==='move'||mode==='copy'){relocate(t,hit,mode==='copy');return}
  if(mode==='point'){t.target=hit;tool.mode='brush';present(t);status('朝向点已更新');return}
  stroke={t,mode,path:[],pointer:e.pointerId};hover=hit;
  view.setPointerCapture(e.pointerId);append(hit);update();paint();
 });
 on(view,'pointermove',e=>{
  if(!active()||d.loading||!d.frame||e.buttons&2)return;
  e.stopImmediatePropagation();
  const t=current();
  hover=surface(coords(e),stroke?.mode||tool.mode,t);
  if(stroke?.pointer===e.pointerId)append(hover);
  if(!schedule)schedule=requestAnimationFrame(()=>{schedule=0;update();paint()});
 });
 on(view,'pointerleave',()=>{if(!stroke&&active()){hover=null;paint()}});
 for(const name of ['pointerup','pointercancel','lostpointercapture'])on(view,name,e=>{
  if(!stroke||e.pointerId!==stroke.pointer)return;
  e.stopImmediatePropagation();stop(e,name!=='pointerup');
 });
 on(view,'dblclick',e=>{if(active())e.stopImmediatePropagation()});
 return {
  active,selectId,resetMode,palette,show,paint,remove,hint,
  resume(id){selected=id||'';hover=null;pending=null;current()},busy:()=>!!stroke,selected:()=>selected,
  close(){if(schedule)cancelAnimationFrame(schedule);stroke=null},
  key(e){
   const k=e.key.toLowerCase(),cmd=e.ctrlKey||e.metaKey;
   if(k==='escape'){if(stroke)stop(null,true);else if(!['brush','erase'].includes(tool.mode))chooseMode('brush');else leave()}
   else if(stroke)return true;
   else if(k==='delete'||k==='backspace'){if(!e.repeat)remove()}
   else if(cmd&&k==='d'){if(current().points.length)chooseMode('copy')}
   else if(!cmd&&(k==='['||k===']')){tool.radius=C.clamp(tool.radius+(k===']'?1:-1),0,12);palette();paint()}
   else if(!cmd&&k==='v')leave();
   else return false;
   e.preventDefault();return true;
  }
 };
};
})();
