/* Editable post-production elements. Arrow geometry and heart sample palettes are
   measured separately. Lighting and rendering are never part of this list. */
(() => {
'use strict';
const C=window.CoverStudio, list=[], edge={b:'#050505',w:'#ffffff',y:'#ffe134',s:'#454050',n:'#000000'};
const M=C.measurements||{samples:[],arrows:[]};
const sampled=Object.fromEntries(M.samples.map(v=>[v.id,v]));
const heart='爱心与血量',tag='像素字体',titles='标题字效',guide='箭头与标注',hud='游戏界面',status='状态图标';
// Stable IDs from the original 1,275-cover study. Only the reference
// metadata travels with the library, never the video frame or any user data.
const study={
 "rank":"T024","player":"F056","forward":"F056","backward":"F056","level":"J026","ht":"T026",
 "ht-red":"T027","youtube":"J019","talk":"T015","cannot":"T030","price":"J036","notify":"T003",
 "mystery-user":"T026","level-number":"J026","prize":"T045","tier-tag":"T058","hidden-talk":"J031","vip-chat":"T061",
 "vip-board":"T072","creator-board":"T072","pixel-green":"T076","pixel-gold":"T076","hardcore":"F046","single":"F058",
 "double-life":"F058","hard-life":"T012","last-life":"F068","mystery-life":"J028","mystery":"J028","focus-life":"F046",
 "five":"F058","hundred":"F068","lifewall":"T012","goldwall":"J010","mythwall":"J012","almost":"SB030",
 "voice":"J031","split":"F056","focus":"F046","identify":"J013","corner":"J013",
};
C.elementSources={
 "F046":["FlameFrags","E4FCGpXigs0"],"F056":["FlameFrags","zvJ9Dr3Yp_k"],"F058":["FlameFrags","yrmXaT_6SEc"],
 "F068":["FlameFrags","4Yn4o6xOe-0"],"T003":["Flowtives","4juk0Gy9Sok"],"T012":["Flowtives","uHXeKMLOtF8"],
 "T015":["Flowtives","6uQM80pJ_wQ"],"T024":["Flowtives","NFbr6KXdY64"],"T026":["Flowtives","p39As2Tyr6U"],
 "T027":["Flowtives","A2o-Lw9mFCM"],"T030":["Flowtives","p5Io6blJlow"],"T045":["Flowtives","YK9884purWk"],
 "T058":["Flowtives","iIrhnpA0kS4"],"T061":["Flowtives","3UixUbTsaQk"],"T072":["Flowtives","y05OEFFCdj8"],
 "T076":["Flowtives","A4QKIaYSrlM"],"J010":["Jaden-MAN","RntfFsMVVgo"],"J012":["Jaden-MAN","WgWowgoNZxo"],
 "J013":["Jaden-MAN","62Ty4QBFZJc"],"J019":["Jaden-MAN","KF1IosIlfhU"],"J026":["Jaden-MAN","jCLHVP9U2Jk"],
 "J028":["Jaden-MAN","l1ENOirZuVg"],"J031":["Jaden-MAN","Qg6urD0AePg"],"J036":["Jaden-MAN","ZbNfnzmgLy0"],
 "SB030":["SB737","aSsvVCyaGtM"],
};
function entry(group,type,id,name,ref,options={}){
 list.push({group,type,id,name,ref:study[id]||ref||'',width:184,opacity:100,color:'#ffffff',angle:0,edge:'#000000',border:0,...options});
}
const hudName={normal:'普通',hardcore:'极限',absorbing:'吸收',frozen:'冰冻',poisoned:'中毒',withered:'凋零',vehicle:'坐骑'};
const hueName={count:'数字 1',classic:'经典红心',hard:'极限红心',half:'最后半心',flat:'纯红',empty:'空槽',plain:'普通',earth:'大地',diamond:'钻石',shadow:'暗影',slime:'黏液',gold:'金色',royal:'紫晶'};
C.heartStyles={...hudName,hardcore:'极限模式',absorbing_hardcore:'极限模式 · 吸收',gold_hardcore:'极限模式 · 金色调',mystery:'问号金心',
 ...Object.fromEntries(M.samples.map(m=>[m.id,hueName[m.id]||m.id]))};
entry(heart,'heart','hardcore','极限模式','',{icon:'hardcore',width:178,fill:1});
entry(heart,'heart','single','普通红心','',{icon:'normal',fill:1});
entry(heart,'bar','double-life','双排二十心','',{width:940,icon:'classic',rows:2,cols:10,fill:20,angle:1.1});
entry(heart,'bar','hard-life','极限十心','',{width:685,icon:'hardcore',rows:1,cols:10,fill:10});
entry(heart,'bar','last-life','百心剩半','',{width:485,icon:'hardcore',rows:10,cols:10,fill:.5,angle:3.1});
entry(heart,'bar','mystery-life','未知血量','',{width:720,icon:'mystery',rows:1,cols:10,fill:10,angle:3});
entry(heart,'heart','mystery','问号金心','',{icon:'mystery',fill:1});
entry(heart,'callout','focus-life','极限模式放大框','',{width:475,icon:'hardcore',color:'#ff0000',fill:1});
for(const v of M.samples)entry(heart,'sample','sample-'+v.id,hueName[v.id]||v.id,v.ref,{width:C.clamp(Math.round(v.s*9),105,244),icon:v.id,angle:v.ang||0});
for(const [key,title] of Object.entries(hudName)){
 if(!['normal','hardcore','vehicle'].includes(key))entry(heart,'heart','hp-'+key,title+'红心','',{icon:key,fill:1});
 entry(heart,'heart','half-'+key,title+'半心','',{icon:key,fill:.5});
 entry(heart,'heart','empty-'+key,title+'空槽','',{icon:key,fill:0});
 for(const n of [1,2,3]){
  if(key==='hardcore'&&n===1||key==='normal'&&n===2)continue;
  entry(heart,'bar','life-'+key+n,title+' · '+n*10+' 心','',{width:710,icon:key,rows:n,cols:10,fill:n*10});
 }
}
for(const [id,name,ref,icon,rows,cols,fill,angle] of [
 ['almost','残血','','normal',1,10,.5,.58],['five','五心挑战','','normal',1,5,5,0],
 ['hundred','百心上限','','normal',10,10,100,3.1],['lifewall','极限红心墙','','hardcore',2,10,20,0],
 ['goldwall','金心墙','','absorbing',3,10,30,0],['mythwall','红心墙','','normal',4,10,40,0]
])entry(heart,'bar',id,name,ref,{width:id.endsWith('wall')?1240:610,icon,rows,cols,fill,angle,behind:id.endsWith('wall'),opacity:id.endsWith('wall')?68:100,wide:id.endsWith('wall')});
for(const [id,name,ref,text,color,bracket,bg,width,slant=0,shadow=false] of [
 ['rank','方括号排名','','#1','#ffff00','#ffffff',86,244],
 ['player','半透明玩家名','','Player','#ffffff','',51,310],
 ['forward','右倾玩家名','','FlameFrags','#ffffff','',52,432,.145],
 ['backward','左倾玩家名','','ClownPierce','#ffffff','',52,399,-.18],
 ['level','荧光等级','','LEVEL 1','#ffff00','#96ff00',62,337],
 ['ht','黄色段位框','','HT1','#ffffff','#ffff00',89,298],
 ['ht-red','红色段位框','','HT1','#ffffff','#ff0000',61,301],
 ['youtube','频道头衔','','YOUTUBE','#ffffff','#ef0000',0,490,0,true],
 ['talk','像素对白','','等等我','#ffffff','',0,306,0,true],
 ['cannot','状态对白','',"can't move",'#ffffff','',0,430,0,true],
 ['price','像素价格','','$100','#ffffff','',0,430],
 ['time','倒计时','','03:45','#ff1717','',90,194],
 ['notify','聊天记录','','Player joined the game','#ffffff','',36,555,0,true],
 ['difficulty','灰色难度牌','','Difficulty: Cursed','#ffffff','',63,548,0,true],
 ['mystery-user','隐藏身份','','?','#ffffff','',0,108,0,true],
 ['level-number','经验等级','','1000','#80ff20','',0,260,0,true]
])entry(tag,'name',id,name,ref,{text,color,bracket,bg,width,slant,shadow,...(id==='price'?{x:240,y:128,angle:-17}:{}),...(['talk','cannot'].includes(id)?{textBorder:true}:{})});
// The prefix, main copy and score are independent so a different name
// cannot stretch a rank badge. Draw all three with the current pack font.
for(const [id,name,text,color,bg,width,props] of [
 ['prize','荧光价格','1000$','#70ff54',37,338,{shadow:true}],
 ['tier-tag','发光段位','LT2','#ffffff',55,234,{angle:-4,shine:true}],
 ['hidden-talk','红字遮挡','%#!$&','#ff2020',93,225,{}],
 ['vip-chat','私聊消息','wait for me','#ffffff',55,790,{prefix:'VIP',badgeColor:'#d69819',suffix:'',sender:'Player',shadow:true}],
 ['vip-board','金色排行榜','FLOWTIVES','#ffcb27',54,710,{prefix:'VIP',badgeColor:'#d5a400',suffix:'1046',shadow:true}],
 ['creator-board','红色排行榜','Player','#ff4b54',54,710,{prefix:'YOUTUBE',badgeColor:'#da2a22',suffix:'1044',shadow:true}],
 ['pixel-green','绿字立体','BEST','#39ff21',54,468,{shadow:true,pixelBold:true}],
 ['pixel-gold','金字立体','EUROPE','#ffcc00',54,602,{shadow:true,pixelBold:true}]
])entry(tag,'name',id,name,'',{text,color,bg,width,slant:0,shadow:false,bracket:'',...props});
for(const [id,name,ref,text,color,width] of [
 ['power','黑边大字','','INFINITE POWER','#ffffff',622],
 ['dmg','伤害标题','','DAMAGE','#ffffff',511],
 ['infty','无限符号','','∞','#ffffff',430],
 ['immortal','粗描边标题','',"CAN’T DIE",'#ffffff',632],
 ['countdown','天数','','第 100 天','#ffdf30',480],
 ['unknown','疑问','','???','#ffffff',264]
])entry(titles,'title',id,name,ref,{text,color,width,border:6,edge:'#090608'});
C.titleStyles={classic:'黑边大字',impact:'冲击斜体',island:'方块立体',ice:'冰蓝切面',metal:'金属高光',print:'预告衬线',mono:'等宽字'};
for(const [style,[title]] of Object.entries(C.depthRecipes)){
 C.titleStyles[style]=title;
 entry(titles,'title','font-'+style,title,'',{width:style==='prism'?970:570,...C.titleRecipe(style)});
}
for(const [style,text,color,bottom,edge,border,depth] of [
 ['impact','FINAL ROUND','#fff2bd','#ff5b28','#300c16',7,6],
 ['island','天空之城','#f0ffbf','#62e3ae','#143732',8,14],
 ['ice','FROST','#ffffff','#50b4fc','#153177',6,9],
 ['metal','冠军','#fffdda','#ffae0e','#511910',7,10],
 ['print','THE END','#fff0ce','#dcbc99','#120b23',3,2],
 ['mono','00:01','#f4fff9','#6efdda','#092020',4,0]
])entry(titles,'title','font-'+style,C.titleStyles[style],'',{width:530,text,style,color,bottom,edge,border,depth});
for(const [id,name,ref,color,form] of [
 ['focus','红圈指示','','#ff0000','circle'],['identify','高亮选区','','#ffec00','box'],
 ['voice','语音声波','','#0d0d13','waves'],['corner','四角定位','','#ffdf00','corner'],
 ['aim-ring','瞄准环','','#ff152e','reticle'],['split','斜分割线','','#ffffff','slash']
])entry(guide,'mark',id,name,ref,{color,form,width:id==='split'?186:206,border:id==='split'?20:10});
for(const a of M.arrows)entry(guide,'arrow',a.id,a.name,a.ref,{arrow:a,width:C.clamp(a.w,132,455),color:a.color,edge:edge[a.edge[0]],border:+a.edge.slice(1),shadow:a.edge[0]==='s'});
const groupHud=(id,name,path,width,ref='')=>entry(hud,'sprite',id,name,ref,{path:C.hud+path,width});
for(const [id,f] of Object.entries(C.gameUI?.specs||{})){
 entry(hud,'game-ui',id,f.name,'',{width:f.width,...(f.kind==='button'?{y:120}:{})});
}
entry(hud,'first-person','first-person','第一人称动作','',C.povDefaults);
groupHud('aim','准星','crosshair',106,'');
groupHud('selected','物品栏选中框','hotbar_selection',170,'');
groupHud('hotbar','九格快捷栏','hotbar',841,'');
entry(hud,'exp','experience','经验进度','',{width:800,amount:72});
entry(hud,'exp','jump','跳跃进度','',{width:750,amount:42});
for(const [base,label] of [['armor','护甲'],['food','饥饿值'],['air','氧气']]){
 for(const amount of [10,7.5,3,1])entry(hud,'meter',base+'-bar-'+amount,label+' · '+amount,base==='armor'?'':'',{path:base,width:550,amount});
}
for(const [path,title] of Object.entries({air:'气泡',air_bursting:'破裂气泡',air_empty:'空氧气',armor_full:'护甲',armor_half:'半甲',armor_empty:'空甲',food_full:'饱食',food_half:'饱食一半',food_empty:'饥饿',food_half_hunger:'饥饿半格',food_full_hunger:'饥饿效果',experience_bar_background:'空经验条',experience_bar_progress:'满经验条',hotbar_offhand_left:'左侧副手',hotbar_offhand_right:'右侧副手'}))groupHud('ui-'+path,title,path,path.includes('bar_')&&!path.includes('offhand')?782:130);
for(const key of Object.keys(C.local.packs[C.local.defaultVersion]||{}).filter(n=>n.startsWith('mob_effect/'))){
 const name=C.resourceName(key.replace('mob_effect/','effect/'));
 entry(status,'sprite','icon-'+key.split('/')[1],name,'',{path:key,width:123});
}
entry('场景道具','platform','platform','站脚平台','',C.platformDefaults);
entry(hud,'inventory','inventory-grid','物品背包','',{inventory:'wealth',text:'Inventory',amount:64,rows:8,cols:9,width:861});
entry(hud,'inventory','held-bar','装满的快捷栏','',{inventory:'explore',slot:1,width:990,amount:64});
for(const [id,name,width] of [['floating-crystal','末地水晶',216],['island-frame','空岛边界',650],['red-mushroom','红色蘑菇',86]])entry('场景道具','prop',id,name,'',id==='floating-crystal'?{width,crystalYaw:12,crystalPitch:9,crystalPhase:26,exposure:114}:{width});
for(const [id,[name,,width]] of Object.entries(C.mobs))entry('生物','mob',id,name,'',{...C.mobDefaults,...C.flightDefaults[id],width});
for(const [key,p] of Object.entries(C.particleInfo))entry('原版粒子','particle','particle-'+key,p.name,'',C.particleDefaults(key));
C.labels=list;C.byLabel=Object.fromEntries(list.map(v=>[v.id,v]));
C.byLabel['caption-band']={id:'caption-band',name:'标题衬底',type:'mark',group:titles,width:500,opacity:100,angle:0,color:'#ffffff',border:0,aspect:6};
// Raw icons keep the local pack key. No texture is copied into an .athumb.
C.byLabel['atlas-model']={id:'atlas-model',name:'工坊模型',type:'model',group:'场景道具',width:275,angle:0,color:'#ffffff',opacity:100,modelYaw:328,modelPitch:22,modelRoll:0};
C.byLabel['resource-icon']={id:'resource-icon',name:'物品图标',type:'resource',group:'物品与方块',resource:'item/diamond',solid:false,modelYaw:328,modelPitch:17,modelRoll:0,width:200,angle:0,color:'#ffffff',opacity:100};
C.resourcePattern=/^(?:item|block)\/[a-z0-9_][a-z0-9_/-]{0,118}$/;
C.resourceIcon=key=>{
 if(key==='item/shield'){
  const t=C.shieldTexture({shieldPattern:'vanilla'});if(!t)return null;
  const k=t.width/64,face=C.canvas(12*k,22*k);
  face.getContext('2d').drawImage(t.image,k,k,12*k,22*k,0,0,face.width,face.height);
  return face;
 }
 return (C.handBlock(key)?.[0]||C.tex(key))?.image;
};
C.elementName=d=>d.id==='file'&&d.pixelArt?d.name||'像素画':d.id==='resource-icon'?C.resourceName(d.resource):
 d.id==='atlas-model'&&typeof d.name==='string'&&d.name?d.name.slice(0,64):C.byLabel[d.id]?.name;
C.labelGroups=[...new Set(list.map(d=>d.group))];
C.addStatusIcons=names=>{
 for(const key of names){
  if(!/^mob_effect\/[a-z0-9_]+$/.test(key))continue;
  const id='icon-'+key.slice(11);if(C.byLabel[id])continue;
  entry(status,'sprite',id,C.resourceName(key.replace('mob_effect/','effect/')),'',{path:key,width:123});
  C.byLabel[id]=list.at(-1);
  if(!C.labelGroups.includes(status))C.labelGroups.push(status);
 }
};
C.labelLayer=(id,props={})=>{
 const {name,group,type,arrow,ref,...copy}=C.byLabel[id];
 return {uid:C.uid(),x:640,y:type==='name'?115:type==='bar'?108:type==='title'?115:360,
  visible:true,bind:'',flip:false,behind:false,...copy,...(type==='game-ui'?{gui:C.gameUI.initial(id)}:{}),...props};
};
const cache=new Map(),glyphs=new Map();let area=0;
function glyph(ch){
 const font=C.tex('font/ascii');if(!font||!/^[\x20-\x7e]$/.test(ch))return C.bitmapGlyph(ch);
 const key=C.pack.key+ch;
 if(glyphs.has(key))return glyphs.get(key);
 const code=ch.charCodeAt(0),s=font.width/16,x=(code%16)*s,y=(code>>4)*s;
 const tile=C.canvas(8),g=tile.getContext('2d');g.imageSmoothingEnabled=false;
 g.drawImage(font.image,x,y,s,s,0,0,8,8);
 const p=g.getImageData(0,0,8,8).data;let width=0;
 for(let i=0;i<64;i++)if(p[i*4+3]>64)width=Math.max(width,i%8+1);
 const info={tile,width:ch===' '?3:width||5};glyphs.set(key,info);return info;
}
C.pixelGlyph=glyph;
C.nameFonts={pixel:'原版像素 · 中英',yahei:'微软雅黑',hei:'黑体',deng:'等线',song:'宋体',kai:'楷体',you:'幼圆',block:'粗方体'};
const families={yahei:'"Microsoft YaHei"',hei:'SimHei',deng:'DengXian',song:'SimSun',kai:'KaiTi',you:'YouYuan',block:'"Arial Black",SimHei'};
function nameCard(layer,units){
 const c=C.canvas(1),g=c.getContext('2d');
 const family=families[layer.nameFont]||families.yahei;
 const font=(layer.pixelBold?'900 ':'700 ')+'72px '+family+',"Microsoft YaHei",sans-serif';
 g.font=font;
 let w=layer.bg?12:7;
 for(const q of units){q.x=w;w+=g.measureText(q.ch).width+1}
 const h=layer.bg?102:94;
 c.width=Math.ceil(w+(layer.bg?12:7)+(layer.shadow?5:0));c.height=h+(layer.shadow?5:0);
 g.font=font;g.textBaseline='alphabetic';g.lineJoin='round';
 if(layer.bg){g.fillStyle='rgba(0,0,0,'+layer.bg/100+')';g.fillRect(0,0,c.width,c.height)}
 if(layer.prefix){
  const badge=units.filter(q=>q.badge);
  const left=badge[0]?.x||0,right=badge.at(-1)?.x||0;
  g.fillStyle=layer.badgeColor||'#c99010';g.fillRect(left,6,right-left+14,h-12);
 }
 const metric=g.measureText('国Ag'),y=(h+metric.actualBoundingBoxAscent-metric.actualBoundingBoxDescent)/2;
 for(const pass of layer.shadow?[5,0]:[0]){
  for(const q of units){
   if(q.badge&&pass)continue;
   const x=q.x+pass;
   g.save();g.fillStyle=pass?C.shade(q.col,.22):q.col;
   if(!pass&&layer.textBorder&&!layer.bg){g.lineWidth=8;g.strokeStyle='#090b13';g.strokeText(q.ch,x,y+pass)}
   if(!pass&&layer.shine){g.shadowColor='#fff';g.shadowBlur=11}
   if(layer.pixelBold){g.strokeStyle=g.fillStyle;g.lineWidth=2.4;g.strokeText(q.ch,x,y+pass)}
   g.fillText(q.ch,x,y+pass);g.restore();
  }
 }
 return c;
}
function word(layer){
 const units=[],push=(v,col,badge=false)=>{for(const ch of [...String(v||' ').slice(0,48)])units.push({ch,col,badge})};
 if(layer.prefix){push(' '+String(layer.prefix).slice(0,12)+' ','#ffffff',true);push(' ',layer.color)}
 if(layer.sender!=null){push(layer.sender,'#ffcd24');push(' → You: ','#ff80ca')}
 push(layer.text,layer.color);
 if(layer.suffix){push(' - ','#9d9d9d');push(layer.suffix,'#fff72a')}
 if(layer.bracket){units.unshift({ch:'[',col:layer.bracket});units.push({ch:']',col:layer.bracket})}
 if(layer.nameFont&&layer.nameFont!=='pixel')return nameCard(layer,units);
 const edges=layer.bg?1:0;
 let cursor=edges;
 for(const u of units){u.glyph=glyph(u.ch);u.x=cursor;cursor+=(u.glyph?.width||(/^[\x20-\x7e]$/.test(u.ch)?5:8))+1}
 const w=cursor-1+edges+(layer.shadow||layer.pixelBold?1:0),h=(layer.bg?10:8)+(layer.shadow?1:0);
 const c=C.canvas(w*6,h*6),g=c.getContext('2d');g.scale(6,6);g.imageSmoothingEnabled=false;
 if(layer.bg){g.fillStyle='rgba(0,0,0,'+layer.bg/100+')';g.fillRect(0,0,w,h)}
 if(layer.prefix){
  const end=units.find(u=>!u.badge);
  g.fillStyle=layer.badgeColor||'#c99010';g.fillRect(edges,.6,(end?.x||w)-edges-.5,h-1.5);
  g.fillStyle='#ffffff36';g.fillRect(edges,.6,(end?.x||w)-edges-.5,1.1);
 }
 for(const pass of layer.shadow?[1,0]:[0]){
  for(const {ch,col,x,glyph:m,badge} of units){
   if(badge&&pass)continue;
   const top=(layer.bg?1:0)+pass,color=pass?C.shade(col,.22):col;
   if(m){
    const t=C.canvas(m.tile.width,m.tile.height),ctx=t.getContext('2d');ctx.drawImage(m.tile,0,0);ctx.globalCompositeOperation='source-in';
    ctx.fillStyle=color;ctx.fillRect(0,0,t.width,t.height);
    g.save();
    if(badge){g.translate(0,1);g.scale(1,.83)}
    if(layer.shine){g.shadowBlur=9;g.shadowColor='#fff'}
    const span=8*t.width/t.height;
    g.drawImage(t,x+pass,top,span,8);
    if(layer.pixelBold)g.drawImage(t,x+pass+(m.bits?1/6:.65),top,span,8);
    g.restore();
   }else{
    g.fillStyle=color;g.font='bold 8px "Microsoft YaHei",sans-serif';g.textBaseline='top';g.fillText(ch,x+pass,top,8);
   }
  }
 }
 if(layer.textBorder&&!layer.bg){
  const r=4,out=C.canvas(c.width+r*2,c.height+r*2),pen=out.getContext('2d');
  for(let y=-r;y<=r;y++)for(let x=-r;x<=r;x++)if(x*x+y*y<=r*r)pen.drawImage(c,r+x,r+y);
  pen.globalCompositeOperation='source-in';pen.fillStyle='#080911';pen.fillRect(0,0,out.width,out.height);
  pen.globalCompositeOperation='source-over';pen.drawImage(c,r,r);return out;
 }
 return c;
}
const mask=['001101100','011111110','111111111','111111111','111111111','011111110','001111100','000111000','000010000'];
function sampleHeart(id){
 const row=sampled[id]||sampled.classic,c=C.canvas(9),g=c.getContext('2d');
 if(!row)return c;
 for(let y=0;y<9;y++)for(let x=0;x<9;x++)if(mask[y][x]==='1'){
  g.fillStyle=row.grid[y*9+x];g.fillRect(x,y,1,1);
 }
 return c;
}

function heartTile(icon,fill=1,bright=false){
 if(sampled[icon]&&fill>=1)return sampleHeart(icon);
 const mystery=icon==='mystery',gold=icon==='gold_hardcore';
 const prefix=gold?'hardcore':mystery?'absorbing':sampled[icon]||!icon?'normal':icon;
 const key=prefix.endsWith('hardcore')?'container_hardcore':prefix==='vehicle'?'vehicle_container':'container';
 const img=part=>C.tex(C.hudHeart+part)?.image;
 const shell=img(key),core=img((prefix==='normal'?'':prefix+'_')+(fill>=1?'full':'half'));
 if(!shell)return sampleHeart(fill<=0?'empty':fill<1?'half':prefix==='hardcore'?'hard':'classic');
 const n=Math.max(shell.width,core?.width||9),c=C.canvas(n),g=c.getContext('2d');g.imageSmoothingEnabled=false;
 g.drawImage(shell,0,0,n,n);
 if(bright){
  // Keep the darker empty heart recess intact when outlining a HUD strip.
  const pixels=g.getImageData(0,0,n,n),p=pixels.data;
  for(let i=0;i<p.length;i+=4)if(p[i+3]&&p[i]+p[i+1]+p[i+2]<45)p[i]=p[i+1]=p[i+2]=255;
  g.putImageData(pixels,0,0);
 }
 if(fill>0&&core)g.drawImage(core,0,0,n,n);
 // Tint the actual hardcore sprite for gold walls. Absorption has its own Vanilla art.
 if((gold||mystery)&&fill>0){
  const pixels=g.getImageData(0,0,n,n),p=pixels.data;
  for(let i=0;i<p.length;i+=4)if(p[i+3]){
   const v=p[i];
   if(gold&&v>p[i+1]){
    p[i+1]=Math.round(.84*v+.16*p[i+1]);p[i+2]=Math.round(.05*v+.95*p[i+2]);
   }else if(mystery&&!bright){
    if(v<52){p[i]=60;p[i+1]=49;p[i+2]=7}
    else{p[i]=Math.min(255,v+18);p[i+1]=Math.min(228,Math.round(.87*v+28));p[i+2]=16}
   }
  }
  g.putImageData(pixels,0,0);
 }
 if(mystery&&fill>0){
  g.fillStyle='#ffffff';g.scale(n/9,n/9);
  for(const [x,y] of [[3,2],[4,2],[5,2],[5,3],[4,4],[4,6]])g.fillRect(x,y,1,1);
 }
 return c;
}
function drawBar(d){
 const tile=18,step=d.wide?19:16,dy=d.lineStep??(d.wide?21:20);
 const c=C.canvas((d.cols-1)*step+tile,(d.rows-1)*dy+tile),g=c.getContext('2d');
 const frames=[0,.5,1].map(fill=>heartTile(d.icon,fill,d.brightBorder));
 g.imageSmoothingEnabled=false;
 for(let row=0;row<d.rows;row++)for(let i=0;i<d.cols;i++){
  const state=d.fill-row*d.cols-i;
  g.drawImage(frames[state>=1?2:state>0?1:0],i*step,(d.rows-1-row)*dy,tile,tile);
 }
 return c;
}
function displayTitle(d,sz){
 const c=C.canvas(1),text=String(d.text||' ').slice(0,48),font=({
  impact:'italic 950 105px Impact,"Arial Black","Microsoft YaHei",sans-serif',
  print:'bold 95px Georgia,SimSun,serif',mono:'bold 105px Consolas,"Courier New","Microsoft YaHei",monospace'
 })[d.style]||'1000 100px "Arial Black","Microsoft YaHei",sans-serif';
 const g=c.getContext('2d');g.font=font;g.textAlign='center';
 const m=g.measureText(text),b=d.border||0,z=d.depth||0,pad=b+6;
 const w=Math.max(14,m.actualBoundingBoxLeft+m.actualBoundingBoxRight)+pad*2;
 const h=Math.max(20,m.actualBoundingBoxAscent+m.actualBoundingBoxDescent)+pad*2+z;
 const scale=Math.min(4096/h,sz/w),y=pad+m.actualBoundingBoxAscent,x=pad+m.actualBoundingBoxLeft;
 c.width=Math.ceil(w*scale);c.height=Math.ceil(h*scale);
 g.scale(scale,scale);g.font=font;g.lineJoin=d.style==='island'?'bevel':'round';g.textAlign='center';g.lineWidth=2*b;
 const edge=d.edge,base=d.bottom||d.color;
 if(b){
  g.strokeStyle=edge;
  if(z)g.strokeText(text,x,y+z);
  g.strokeText(text,x,y);
 }
 g.fillStyle=C.shade(base,.42);
 for(let k=z;k>0;k--)g.fillText(text,x,y+k);
 const ink=g.createLinearGradient(0,pad,0,h-pad-z);
 ink.addColorStop(0,d.color);
 if(['metal','ice'].includes(d.style)){
  ink.addColorStop(.43,d.color);ink.addColorStop(.48,base);
  ink.addColorStop(.51,C.shade(base,.72));ink.addColorStop(.95,d.color);
 }
 ink.addColorStop(1,base);g.fillStyle=ink;g.fillText(text,x,y);return c;
}
function asset(d,f,sz){
 if(d.id==='caption-band'){
  const c=C.canvas(sz,Math.max(1,Math.round(sz/C.clamp(d.aspect||6,1,36)))),g=c.getContext('2d');
  g.fillStyle=d.color;g.beginPath();g.roundRect(0,0,c.width,c.height,c.height*d.border/100);g.fill();return c;
 }
 const sprite=key=>C.tex(key)?.image;
 if(['inventory','prop'].includes(f.type))return C.overlayAsset(d,word);
 if(f.type==='name')return word(d);
 if(f.type==='sample')return sampleHeart(d.icon);
 if(f.type==='heart')return heartTile(d.icon,d.fill);
 if(f.type==='bar')return drawBar(d);
 if(f.type==='sprite')return sprite(d.path);
 if(f.type==='meter'){
  const c=C.canvas(81,9),g=c.getContext('2d');g.imageSmoothingEnabled=false;
  for(let i=0;i<10;i++){
   const state=d.amount-i,tail=state>=1?'_full':state>0?'_half':'_empty';
   const key=d.path==='air'?state>=1?'air':state>0?'air_bursting':'air_empty':d.path+tail;
   const back=sprite(C.hud+d.path+'_empty'),front=sprite(C.hud+key);
   if(back)g.drawImage(back,i*8,0,9,9);
   if(front)g.drawImage(front,i*8,0,9,9);
  }return c;
 }
 if(f.type==='exp'){
  const name=C.hud+d.id+'_bar_';
  const b=sprite(name+'background'),a=sprite(name+'progress');
  if(!a||!b)return null;
  const c=C.canvas(b.width,b.height),g=c.getContext('2d');
  g.drawImage(b,0,0);g.beginPath();g.rect(0,0,Math.round(b.width*d.amount/100),b.height);g.clip();g.drawImage(a,0,0,c.width,c.height);return c;
 }
 if(f.type==='arrow'){
  const a=f.arrow,offset=d.border,extra=(d.shadow?4:1)*offset+1,iw=a.w+2*extra,ih=a.h+2*extra;
  const scale=Math.min(4096/ih,sz/iw);
  const c=C.canvas(iw*scale,ih*scale),g=c.getContext('2d');g.scale(scale,scale);g.translate(extra,extra);
  g.lineJoin='round';g.beginPath();
  for(let i=0;i<a.path.length;i+=2)g.lineTo(a.path[i],a.path[i+1]);g.closePath();
  if(d.shadow){g.shadowColor=d.edge;g.shadowBlur=offset*scale*1.35;g.shadowOffsetY=offset*scale*.75}
  else if(offset){g.strokeStyle=d.edge;g.lineWidth=offset*2;g.stroke()}
  g.fillStyle=d.color;g.fill();return c;
 }
 if(f.type==='title'){
  if(Object.hasOwn(C.depthRecipes,d.style))return C.depthTitle(d,sz);
  if(d.style&&d.style!=='classic')return displayTitle(d,sz);
  const c=C.canvas(1),text=d.text||' ',font='1000 '+(d.id==='infty'?'187':'100')+'px "Arial Black","Microsoft YaHei","Segoe UI",sans-serif';
  const g=c.getContext('2d');g.font=font;
  const m=g.measureText(text),w=Math.max(16,m.width)+4*d.border+8,h=Math.max(80,m.actualBoundingBoxAscent+m.actualBoundingBoxDescent)+d.border*4+8;
  const scale=Math.min(sz/w,4096/h);
  c.width=Math.ceil(w*scale);c.height=Math.ceil(h*scale);
  g.scale(scale,scale);g.font=font;g.lineJoin='round';g.textAlign='center';
  const y=(h+m.actualBoundingBoxAscent-m.actualBoundingBoxDescent)/2;
  g.lineWidth=d.border*2;g.strokeStyle=d.edge;g.fillStyle=d.color;
  if(d.border>0)g.strokeText(text,w/2,y);g.fillText(text,w/2,y);return c;
 }
 if(f.type==='callout'){
  const c=C.canvas(sz,sz*684/672),g=c.getContext('2d');g.scale(sz/672,sz/672);
  g.save();g.lineWidth=13;g.strokeStyle=d.color;g.lineJoin='miter';g.beginPath();g.moveTo(232,131);g.lineTo(16,382);g.lineTo(236,558);g.stroke();g.restore();
  g.beginPath();g.ellipse(419,342,237,327,0,0,Math.PI*2);
  g.save();g.clip();g.imageSmoothingEnabled=false;
  const bg=sprite('block/grass_block_top');
  g.fillStyle='#608632';g.fillRect(162,0,510,684);
  if(bg){g.globalCompositeOperation='multiply';g.globalAlpha=.68;g.translate(430,310);g.rotate(.24);g.drawImage(bg,-500,-500,1000,1000);g.rotate(-.24);g.translate(-430,-310);g.globalAlpha=1;g.globalCompositeOperation='source-over'}
  g.drawImage(heartTile(d.icon,d.fill),296,124,264,264);
  const exp=sprite(C.hud+'experience_bar_progress'),hotbar=sprite(C.hud+'hotbar');
  if(exp)g.drawImage(exp,0,0,20,5,213,411,455,114);
  if(hotbar)g.drawImage(hotbar,0,0,22,8,170,570,477,169);
  g.restore();g.lineWidth=22;g.strokeStyle=d.color;g.stroke();return c;
 }
 if(f.type==='mark'){
  const w=240,h=d.form==='slash'?900:240,c=C.canvas(sz,sz*h/w),g=c.getContext('2d');
  g.scale(sz/w,sz/w);g.lineWidth=d.border||1;g.strokeStyle=d.color;g.lineCap='square';g.beginPath();
  if(d.form==='slash'){g.moveTo(220,0);g.lineTo(20,h)}
  if(d.form==='circle')g.arc(120,120,103,0,2*Math.PI);
  if(d.form==='reticle'){
   g.arc(120,120,77,0,2*Math.PI);
   const tip=Math.min(105,119-d.border*.5);
   for(let i=0;i<4;i++){
    const t=i*Math.PI/2,dx=Math.cos(t),dy=Math.sin(t);
    g.moveTo(120+dx*63,120+dy*63);g.lineTo(120+dx*tip,120+dy*tip);
   }
  }
  if(d.form==='box')g.rect(14,14,212,212);
  if(d.form==='corner')for(const dx of [-1,1])for(const dy of [-1,1]){
   g.moveTo(120+dx*46,120+dy*100);g.lineTo(120+dx*100,120+dy*100);g.lineTo(120+dx*100,120+dy*46);
  }
  if(d.form==='waves'){for(let i=0;i<3;i++){g.moveTo(12+(92+i*46)*Math.cos(.54),120-(92+i*46)*Math.sin(.54));g.arc(12,120,92+i*46,-.54,.54)}}
  g.stroke();return c;
 }
}
C.labelImage=(d,width=384,light)=>{
 const f=C.byLabel[d.id];if(!f)return C.images.get(d.file);
 if(d.id==='first-person')return C.povPNG({...d,angle:0,flip:false,opacity:100},width);
 if(f.type==='game-ui')return C.gameUI.image(d);
 if(d.id==='atlas-model')return C.atlasImage(d,width,light);
 if(d.id==='resource-icon')return d.solid?C.solidResourceImage(d,width,light):C.resourceIcon(d.resource);
 if(d.id==='platform')return C.platformImage(d,width);
 if(d.id==='floating-crystal')return C.crystalImage(d,width,light);
 if(f.type==='particle')return C.particleImage(d,width);
 if(f.type==='mob')return C.mobImage(d,width,light);
 const sz=C.clamp(Math.ceil(width),36,3584);
 const key=JSON.stringify([C.pack?.key,d.id,d.color,d.edge,d.border,d.text,d.fill,d.cols,d.rows,d.wide,d.lineStep,d.brightBorder,d.textBorder,d.inventory,d.slot,d.icon,d.amount,d.shadow,d.bracket,d.bg,d.path,d.style,d.bottom,d.depth,d.prefix,d.badgeColor,d.sender,d.suffix,d.shine,d.pixelBold,d.nameFont,d.titleFont,d.sideColor,d.lean,d.vanish,d.fringe,d.drop,d.aspect,['title','callout','arrow','mark'].includes(f.type)?sz:0]);
 if(cache.has(key))return cache.get(key);
 const img=asset(d,f,sz);if(!img)return null;
 while(cache.size&&(area+img.width*img.height>8600000||cache.size>295)){const k=cache.keys().next().value,q=cache.get(k);area-=q.width*q.height;cache.delete(k)}
 if(img.width*img.height<4500000){cache.set(key,img);area+=img.width*img.height}return img;
};
C.paintLabel=(g,d,scale=1,lamp,interactive=false,coverage=null)=>{
 if(d.id==='first-person')return C.paintPov(g,d,scale,lamp,interactive);
 const light=lamp&&(d.solid||C.byLabel[d.id]?.type==='mob'||d.id==='floating-crystal'||d.id==='atlas-model')?C.lightFor(lamp,{x:d.x,y:d.y,size:0}):undefined;
 const image=C.labelImage(d,d.width*scale,light);
 if(!image)return null;
 const wrap=coverage&&C.interleavedTitle(d);
 const t=wrap?coverage.cut(d,image):image;
 const w=d.width,h=w*t.height/t.width;
 C.paintMasked(g,d.mask,g=>{
  g.save();g.translate(d.x,d.y);g.rotate(d.angle*Math.PI/180);
  if(d.flip)g.scale(-1,1);
  if(d.slant)g.transform(1,d.slant,0,1,0,0);
  g.globalAlpha=d.opacity/100;
  g.imageSmoothingEnabled=(!!d.nameFont&&d.nameFont!=='pixel')||d.id==='floating-crystal'||['title','mark','arrow','callout','mob'].includes(C.byLabel[d.id]?.type)||!!d.file&&Math.max(t.width,t.height)>128;
  if(C.byLabel[d.id]?.type==='mob'){
   const soft=(d.depthBlur||0)*scale;
   if(soft)g.filter='blur('+soft+'px)';
   if(d.softShadow){
    g.shadowBlur=21*scale;g.shadowColor='rgba(11,9,35,'+(d.softShadow*.01)+')';g.shadowOffsetY=5*scale;
   }
  }
  g.drawImage(t,-w/2,-h/2,w,h);g.restore();
 });
 return {x:d.x,y:d.y,w,h,angle:d.angle,flip:d.flip,slant:d.slant,uid:d.uid,kind:'label',mask:d.mask,
  ...(C.isParticle(d)||d.id==='aim-ring'||wrap?{cutout:t}:{})};
};
C.labelPNG=(d,width=1080,scene=null)=>{
 if(d.id==='first-person')return C.povPNG(d,width,scene);
 if(C.isParticle(d)&&scene)d={...C.particleAnchored(d,scene.anchors),particleFrom:'',particleTo:''};
 const t=C.labelImage(d,width);if(!t)throw Error('缺少此元素的材质');
 const w=width,h=width*t.height/t.width+Math.abs(d.slant||0)*width,angle=d.angle*Math.PI/180;
 const x=Math.abs(w*Math.cos(angle))+Math.abs(h*Math.sin(angle)),y=Math.abs(h*Math.cos(angle))+Math.abs(w*Math.sin(angle));
 const pad=C.byLabel[d.id]?.type==='mob'?Math.min(512,((d.softShadow?36:0)+3*(d.depthBlur||0))*width/d.width):0;
 const scale=Math.min(1,4050/(Math.max(x,y)+2*pad)),c=C.canvas(Math.ceil((x+2*pad)*scale),Math.ceil((y+2*pad)*scale));
 // Thumbnails show the reusable asset. The standalone export instead
 // applies the same screen-space mask and lighting as the project.
 const g=c.getContext('2d'),k=width*scale/d.width;
 const layer=scene?C.resolvedLabel(d,scene.anchors)||d:{...d,mask:null};
 const platform=d.id==='platform',box=platform?C.platformLayout(layer,[0,0]):layer;
 g.translate(c.width/2,c.height/2);g.scale(k,k);g.translate(-box.x,-box.y);
 if(platform){
  const light=scene?C.lightFor(scene.light,{x:box.middle[0],y:box.middle[1],size:0}):C.defaultLight;
  C.drawPlatform(g,layer,[0,0],k,light);
 }else C.paintLabel(g,layer,k,scene?.light);
 return c;
};
})();
