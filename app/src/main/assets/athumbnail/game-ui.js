/* The active resource pack provides container panels and widget sprites.
   Projects store slot keys and editable settings, never the texture pixels. */
(()=>{
'use strict';
const C=window.CoverStudio;
C.gameTexture=key=>/^gui\/(?:container\/(?:crafting_table|anvil|furnace|blast_furnace|smoker|generic_54|shulker_box|hopper|dispenser|grindstone|brewing_stand|inventory|smithing)|sprites\/(?:recipe_book\/button|widget\/(?:button|locked_button|unlocked_button|slider|slider_handle)(?:_disabled|_highlighted)?|container\/(?:anvil|furnace|blast_furnace|smoker|grindstone|smithing|brewing_stand)\/[a-z_]+))$/.test(key);
const G=C.gameUI={specs:{},buttons:{normal:'普通',highlighted:'悬停',disabled:'禁用'},locks:{none:'无',locked:'锁定',unlocked:'解锁'}};
const stack=(resource='',count=1,glint=false)=>({resource,count,glint});
G.stack=stack;
G.row=(text,em='',accent='#ffffff',state='normal',half=false)=>({text,em,accent,state,ink:'#ffffff',half,lock:'none',slider:false,value:60});
function add(id,name,kind,width,init,meta={}){
 const gui={title:'',caption:'物品栏',header:'#404040',align:'center',size:100,barWidth:200,shadow:true,bag:false,
  gap:4,progress:65,fuel:72,error:false,rename:'',cost:'',rows:[],slots:[],...init};
 G.specs['gui-'+id]={name,kind,width,gui,...meta};
}
const row=G.row;
add('biome','生物群系 · 问号按钮','button',536,{rows:[row('生物群系: ','???','#ff1313')],barWidth:103,size:125});
add('difficulty','难度选择','button',540,{rows:[{...row('难度: ','困难','#ff5555'),lock:'locked'}],barWidth:151});
add('button','菜单按钮','button',595,{rows:[row('返回游戏')]});
add('mode','游戏模式','button',585,{rows:[row('游戏模式: ','极限模式','#ff5555')],barWidth:148});
add('slider','设置滑块','button',524,{rows:[{...row('视场角: ','90'),slider:true,value:75}],barWidth:150});
add('pause','游戏菜单 · 暂停','menu',626,{title:'游戏菜单',header:'#ffffff',rows:[row('返回游戏'),row('进度','','#ffffff','normal',true),row('统计信息','','#ffffff','normal',true),row('报告漏洞','','#ffffff','normal',true),row('提供反馈','','#ffffff','normal',true),row('选项...','','#ffffff','normal',true),row('对局域网开放','','#ffffff','disabled',true),row('保存并退到标题画面')]});
add('main','主菜单','menu',770,{title:'',header:'#ffffff',rows:[row('单人游戏'),row('多人游戏'),row('Minecraft Realms'),row('选项...','','#ffffff','normal',true),row('退出游戏','','#ffffff','normal',true)]});
add('options','选项菜单','menu',806,{title:'选项',barWidth:306,header:'#ffffff',rows:[
 {...row('视场角: ','正常'),half:true,slider:true,value:40},{...row('难度: ','困难','#ffffff'),half:true,lock:'unlocked'},
 ...['皮肤自定义...','音乐和声音...','视频设置...','控制...','语言...','聊天设置...','资源包...','辅助功能设置...'].map(t=>({...row(t),half:true})),row('完成')]});
add('death','重生界面','menu',660,{title:'你死了！',header:'#ffffff',caption:'分数: &e100',rows:[row('重生'),row('标题画面')],size:100});
add('tooltip','物品提示框','tooltip',398,{title:'附魔书',caption:'经验修补',header:'#ffff55',barWidth:102,rows:[row('稀有物品','','#ffffff'),row('minecraft:enchanted_book')],shadow:true});
const grid=(cols,rows,x,y,step=18)=>Array.from({length:cols*rows},(_,i)=>[x+i%cols*step,y+Math.floor(i/cols)*step]);
const inventory=y=>[...grid(9,3,8,y),...grid(9,1,8,y+58)];
function container(id,name,title,tex,slots,items,opts={}){
 const coords=[...slots,...inventory((opts.height||166)-82)];
 const initial=coords.map((_,i)=>items[i]?stack(...items[i]):stack());
 add(id,name,'container',opts.width||(opts.bag?606:748),{title,slots:initial,...opts.gui,bag:!!opts.bag},
  {tex,coords,count:slots.length,height:opts.height||166,head:opts.head||'center',...opts.meta});
}
container('craft','工作台 · 合成','合成','crafting_table',[...grid(3,3,30,17),[124,35]],
 [...Array(9).fill(['item/diamond']),['block/diamond_block']],{head:'craft',width:528,bag:true,gui:{recipeButton:true}});
container('anvil','铁砧 · 修复与命名','修复与命名','anvil',[[27,47],[76,47],[134,47]],
 [['item/diamond_pickaxe'],['item/enchanted_book',1,true],['item/diamond_pickaxe',1,true]],
 {head:'anvil',gui:{rename:'钻石镐',cost:'附魔费用: 5 级'}});
for(const [id,name,tex] of [['furnace','熔炉','furnace'],['blast','高炉','blast_furnace'],['smoker','烟熏炉','smoker']]){
 container(id,name+' · 烧制',name,tex,[[56,17],[56,53],[116,35]],
  [[id==='smoker'?'item/potato':'item/raw_iron',16],['item/coal',32],[id==='smoker'?'item/baked_potato':'item/iron_ingot',8]],{meta:{smelt:true}});
}
container('grind','砂轮 · 修复与祛魔','修复与祛魔','grindstone',[[49,19],[49,40],[129,34]],
 [['item/diamond_pickaxe',1,true],[],['item/diamond_pickaxe']],{head:'left'});
container('smith','锻造台','升级装备','smithing',[[8,48],[26,48],[44,48],[98,48]],
 [['item/netherite_upgrade_smithing_template'],['item/diamond_chestplate'],['item/netherite_ingot'],['item/netherite_chestplate']],{head:'anvil'});
container('brew','酿造台','酿造台','brewing_stand',[[56,51],[79,58],[102,51],[79,17],[17,17]],
 [['item/glass_bottle'],['item/glass_bottle'],['item/glass_bottle'],['item/nether_wart'],['item/blaze_powder',14]]);
for(const [id,name,rows,tex] of [['chest','箱子',3,'generic_54'],['double','大型箱子',6,'generic_54'],['shulker','潜影盒',3,'shulker_box']]){
 container(id,name,name,tex,grid(9,rows,8,18),
  [['item/diamond',64],['item/emerald',32],['item/gold_ingot',16],['item/iron_ingot',24],['item/enchanted_book',1,true]],{head:'left',height:112+18*rows,bag:id==='double'});
}
container('hopper','漏斗','漏斗','hopper',grid(5,1,44,20),[['item/emerald',41],['item/diamond',1]],{height:133,head:'left'});
container('dispenser','发射器 · 九宫格','发射器','dispenser',grid(3,3,62,17),{4:['item/firework_rocket',64]});
add('hotbar','自定义快捷栏','hotbar',920,{progress:1,slots:['item/diamond_pickaxe','item/golden_apple','item/ender_pearl','block/oak_planks','item/torch','','','',''].map((key,i)=>stack(key,[1,4,16,64,32][i]))},
 {coords:grid(9,1,3,3,20),count:9});
const specs=Object.values(G.specs);
C.gameItems=[...new Set(specs.flatMap(t=>t.gui.slots.map(s=>s.resource)).filter(Boolean))];
G.items=labels=>labels.flatMap(l=>l.gui?.slots?.map(s=>s.resource).filter(Boolean)||[]);
G.initial=id=>{
 const gui=structuredClone(G.specs[id].gui);
 // Translate the sample fields only when creating/resetting a widget.
 // Opening a saved layer or changing language never rewrites its text.
 if(C.i18n?.english){
  for(const k of ['title','caption','rename','cost'])gui[k]=C.i18n.text(gui[k]);
  for(const entry of gui.rows)for(const k of ['text','em']){
   entry[k]=entry[k]==='进度'?'Advancements':C.i18n.text(entry[k]);
  }
 }
 return gui;
};
G.check=(d,ok,range,color)=>{
 const f=G.specs[d.id],u=d.gui;
 const str=(s,max=48)=>typeof s==='string'&&s.length<=max&&!/[<>\x00-\x1f]/.test(s);
 const number=(v,a,b)=>Number.isInteger(v)&&range(v,a,b);
 ok(f&&u&&typeof u==='object'&&['title','caption','rename','cost'].every(k=>str(u[k]))&&color(u.header),'界面文字无效');
 ok(['left','center','right'].includes(u.align)&&['shadow','bag','error'].every(k=>typeof u[k]==='boolean'),'界面选项无效');
 ok(u.recipeButton===undefined||d.id==='gui-craft'&&typeof u.recipeButton==='boolean','配方书选项无效');
 ok(number(u.size,50,180)&&number(u.barWidth,64,340)&&number(u.gap,0,18)&&number(u.fuel,0,100)&&number(u.progress,f.kind==='hotbar'?1:0,f.kind==='hotbar'?9:100),'界面数值超限');
 ok(Array.isArray(u.slots)&&u.slots.length===(f.coords?.length||0)&&Array.isArray(u.rows)&&u.rows.length<=12,'界面槽位数量有误');
 if(f.kind==='button')ok(u.rows.length===1);
 if(f.kind==='menu')ok(u.rows.length>0);
 for(const r of u.rows){
  ok(r&&str(r.text)&&str(r.em)&&color(r.ink)&&color(r.accent)&&Object.hasOwn(G.buttons,r.state)&&Object.hasOwn(G.locks,r.lock),'按钮格式有误');
  ok(typeof r.half==='boolean'&&typeof r.slider==='boolean'&&number(r.value,0,100));
 }
 for(const s of u.slots)ok(s&&typeof s.resource==='string'&&(!s.resource||C.resourcePattern.test(s.resource))&&number(s.count,1,99)&&typeof s.glint==='boolean'&&(s.solid===undefined||typeof s.solid==='boolean'),'物品槽数据无效');
};
const palette=['000000','0000aa','00aa00','00aaaa','aa0000','aa00aa','ffaa00','aaaaaa','555555','5555ff','55ff55','55ffff','ff5555','ff55ff','ffff55','ffffff'];
const letters=new Map();
function glyph(ch,color){
 const key=C.pack.key+'-'+ch+color;if(letters.has(key))return letters.get(key);
 const f=C.pixelGlyph(ch)||C.pixelGlyph('?');if(!f)return;
 const c=C.canvas(f.tile.width,f.tile.height),g=c.getContext('2d');
 g.drawImage(f.tile,0,0);g.globalCompositeOperation='source-in';g.fillStyle=color;g.fillRect(0,0,c.width,c.height);
 const value={tile:c,length:f.width+1};
 if(letters.size>1800)letters.clear();
 letters.set(key,value);return value;
}
// A Chinese cell is 16 by 16. The Latin alphabet in the resource pack
// uses an 8 by 8 cell, so both meet the same baseline at integer scales.
function print(g,text,x,y,limit,color,size=1,align='left',shadow=false,extra='',accent=color){
 let width=0;
 const chars=[];
 for(const [str,ink] of [[text,color],[extra,accent]]){
  let col=ink;
  const seq=Array.from(str||'');
  for(let i=0;i<seq.length;i++){
   const ch=seq[i],next=seq[i+1];
   if((ch==='&'||ch==='\u00a7')&&next&&/^[0-9a-fr]$/i.test(next)){
    col=next.toLowerCase()==='r'?ink:'#'+palette[parseInt(next,16)];i++;continue;
   }
   const f=glyph(ch,col);if(!f)continue;
   chars.push({f,col,ch,offset:width});width+=f.length;
  }
 }
 if(!width)return 0;
 width-=shadow?0:1;size=Math.min(size,limit/width);
 const base=x+(align==='center'?(limit-width*size)/2:align==='right'?limit-width*size:0);
 g.save();g.translate(base,y-4*size);g.scale(size,size);
 for(const pass of shadow?[1,0]:[0])for(const q of chars){
  const f=pass?glyph(q.ch,C.shade(q.col,.245)):q.f;
  g.drawImage(f.tile,pass+q.offset,pass,8*f.tile.width/f.tile.height,8);
 }
 g.restore();return width*size;
}
function surface(w,h){
 const c=C.canvas(w*4,h*4),g=c.getContext('2d');
 g.scale(4,4);g.imageSmoothingEnabled=false;
 return {c,g};
}
const texture=k=>C.tex('gui/'+k)?.image;
function tile(g,key,x,y,w,h){
 const t=texture('sprites/'+key);if(!t)return;
 if(w<=20||t.width===w){g.drawImage(t,x,y,w,h);return}
 const margin=Math.min(4,Math.floor(t.width/4));
 for(const [i,j,a,b] of [[0,0,margin,margin],[margin,margin,t.width-margin*2,w-margin*2],[t.width-margin,w-margin,margin,margin]]){
  g.drawImage(t,i,0,a,t.height,x+j,y,b,h);
 }
}
function widget(g,u,row,x,y,width){
 const suffix=row.state==='normal'?'':'_'+row.state,w=width-(row.lock==='none'?0:22);
 if(row.slider){
  tile(g,'widget/slider'+(row.state==='highlighted'?suffix:''),x,y,w,20);
  tile(g,'widget/slider_handle'+(row.state==='highlighted'?suffix:''),x+Math.round((w-8)*row.value/100),y,8,20);
 }else tile(g,'widget/button'+suffix,x,y,w,20);
 if(row.lock!=='none')tile(g,'widget/'+row.lock+'_button'+suffix,x+w+2,y,20,20);
 const disabled=row.state==='disabled';
 print(g,row.text,x+4,y+9.75,w-8,disabled?'#a0a0a0':row.ink,u.size/100,u.align,u.shadow,row.em,disabled?'#a0a0a0':row.accent);
}
function menu(d,u){
 const w=u.barWidth,tip=d.id==='gui-tooltip',regions=[],dy=u.size/100,death=d.id==='gui-death';
 if(tip){
  const step=Math.ceil(10*dy)+u.gap,h=12+step*(1+u.rows.length+Number(!!u.caption));
  const {c,g}=surface(w,h);
  g.fillStyle='#100014f5';g.fillRect(1,0,w-2,h);g.fillRect(0,1,w,h-2);
  const stroke=g.createLinearGradient(0,0,0,h);stroke.addColorStop(0,'#5000c4');stroke.addColorStop(1,'#290065');
  g.strokeStyle=stroke;g.lineWidth=1;g.strokeRect(1.5,1.5,w-3,h-3);
  let y=6;
  for(const r of [{text:u.title,ink:u.header},...(u.caption?[{text:u.caption,ink:'#aaaaff'}]:[]),...u.rows]){
   print(g,r.text,6,y+5*dy,w-12,r.ink,dy,u.align,u.shadow,r.em,r.accent);
   if(u.rows.includes(r))regions.push([2,y,w-4,step]);y+=step;
  }
  return {c,regions};
 }
 let y=u.title?(death?52:Math.round(14*dy)+7):0;
 for(let i=0;i<u.rows.length;i++){
  const pair=u.rows[i].half&&u.rows[i+1]?.half;
  if(pair){const m=Math.floor((w-4)/2);regions.push([0,y,m,20],[m+4,y,w-m-4,20]);i++}
  else regions.push([0,y,w,20]);
  y+=20+u.gap;
 }
 const {c,g}=surface(w,y-u.gap);
 if(u.title){
  print(g,u.title,2,death?12:Math.ceil(dy*6),w-4,u.header,(death?2:1)*dy,'center',u.shadow);
  if(death)print(g,u.caption,2,34,w-4,'#ffffff',dy,'center',u.shadow);
 }
 for(const [i,[x,y,width]] of regions.entries())widget(g,u,u.rows[i],x,y,width);
 return {c,regions};
}
// Freeze a single frame of the active pack's item foil. Apply the
// additive highlight only to opaque texels, retaining the original alpha.
function foil(g,x,y,w,im){
 const t=C.tex('misc/enchanted_glint_item');
 if(!t)return;
 const c=C.canvas(64),b=c.getContext('2d');b.imageSmoothingEnabled=false;
 const scale=c.width/Math.max(im.width,im.height);
 b.drawImage(im,(64-im.width*scale)/2,(64-im.height*scale)/2,im.width*scale,im.height*scale);
 const p=b.getImageData(0,0,64,64),data=p.data;
 for(let j=0;j<64;j++)for(let i=0;i<64;i++){
  const at=4*(i+j*64);if(!data[at+3])continue;
  const u=(.41+i*.006-j*.0019)%1,v=(.18+i*.0019+j*.006)%1;
  const offset=(Math.floor(v*t.height)*t.width+Math.floor(u*t.width))*4;
  const power=.72*t.p[offset+3]/65025;
  for(let k=0;k<3;k++)data[at+k]+=t.p[offset+k]**2*power;
 }
 b.putImageData(p,0,0);g.drawImage(c,x,y,w,w);
 return true;
}
G.icon=(g,q,x,y,w=16)=>{
 if(!q?.resource)return;
 const im=C.inventoryIcons.icon(q.resource,q.solid);if(!im)return;
 const k=w/Math.max(im.width,im.height),iw=im.width*k,ih=im.height*k;
 if(!q.glint||!foil(g,x,y,w,im))g.drawImage(im,x+(w-iw)/2,y+(w-ih)/2,iw,ih);
 // Java's count anchor is (slot + 17, slot + 9). print takes the
 // vertical midpoint, not the top of the bitmap.
 if(q.count>1)print(g,String(q.count),x,y+13*w/16,17*w/16,'#ffffff',w/16,'right',true);
};
G.recipeButton=[5,34,20,18];
function containerImage(d,u,s){
 const hot=s.kind==='hotbar',w=hot?184:176,h=hot?24:u.bag?s.height:s.height-90+(s.tex==='anvil'?10:0);
 const {c,g}=surface(w,h),tex=texture('container/'+s.tex);
 const region=(y,height,top=y)=>{
  if(tex)g.drawImage(tex,0,y*tex.height/256,w*tex.width/256,height*tex.height/256,0,top,w,height);
 };
 const sprite=(part,x,y,w,h)=>tile(g,'container/'+s.tex+'/'+part,x,y,w,h);
 if(hot){
  tile(g,'hud/hotbar',1,1,182,22);tile(g,'hud/hotbar_selection',20*(u.progress-1),0,24,23);
 }else{
  const chest=s.tex==='generic_54',main=s.height-96;
  region(0,main);
  if(u.bag)region(chest?124:main,96,main);
  else{if(s.tex==='anvil')region(70,10,main);region(chest?214:s.height-6,6,h-6)}
  if(s.head==='craft'&&u.recipeButton)tile(g,'recipe_book/button',...G.recipeButton);
  const head=s.head==='craft'?29:s.head==='anvil'?60:8;
  print(g,u.title,head,10,w-head-8,u.header,u.size/100,s.head==='center'?'center':'left',false);
  if(u.bag)print(g,u.caption,8,main+6,w-16,u.header,u.size/100);
  if(d.id==='gui-anvil'){
   sprite(u.error?'text_field_disabled':'text_field',59,20,110,16);
   print(g,u.rename,62,28,103,'#ffffff',u.size/100,'left',u.shadow);
   if(u.cost){
    const temp=surface(160,13),width=print(temp.g,u.cost,0,5,156,u.error?'#ff6060':'#80ff20',Math.min(1,u.size/100),'right',true);
    const y=u.bag?66:67;
    g.fillStyle='#080808a0';g.fillRect(164-width,y,width+4,11);g.drawImage(temp.c,10,y,160,13);
   }
  }
  if(u.error){
   const err={anvil:[99,45],grindstone:[92,31],smithing:[65,46]}[s.tex];
   if(err)sprite('error',...err,28,21);
  }
  const part=(name,x,y,w,h,vertical,percent,up=false)=>{
   const im=texture('sprites/container/'+s.tex+'/'+name);if(!im||!percent)return;
   const a=vertical?1:percent/100,b=vertical?percent/100:1,top=up?1-b:0;
   g.drawImage(im,0,top*im.height,a*im.width,b*im.height,x,y+h*top,a*w,b*h);
  };
  if(s.smelt){
   part('lit_progress',56,36,14,14,true,u.fuel,true);part('burn_progress',79,34,24,16,false,u.progress);
  }else if(s.tex==='brewing_stand'){
   part('fuel_length',60,44,18,4,false,u.fuel);part('brew_progress',97,16,9,28,true,u.progress);part('bubbles',63,14,12,29,true,100-u.progress,true);
  }
 }
 const coords=s.coords.slice(0,u.bag?s.coords.length:s.count);
 for(const [i,[x,y]] of coords.entries())G.icon(g,u.slots[i],x,y);
 return {c,regions:coords.map(([x,y],i)=>s.head==='craft'&&i===9?[x-5,y-5,26,26]:[x-1,y-1,18,18])};
}
G.draw=d=>{
 const s=G.specs[d.id],u=d.gui||s.gui;
 return s.coords?containerImage(d,u,s):menu(d,u);
};
const images=new Map();
G.prepare=labels=>{
 const keys=G.items(labels);
 if(keys.some(k=>k.startsWith('block/'))){
  C.inventoryIcons.onModelsReady(async()=>{
   await C.inventoryIcons.prepare(keys);
   images.clear();C.app?.redraw?.();
  }).catch(e=>C.app?.warn?.(e));
 }
 return C.inventoryIcons.prepare(keys);
};
G.image=d=>{
 const key=JSON.stringify([C.pack.key,!!C.vanilla.models(C.pack.version),d.id,d.gui]);
 if(images.has(key))return images.get(key);
 const {c}=G.draw(d);
 if(images.size>28)images.delete(images.keys().next().value);
 images.set(key,c);return c;
};
})();
