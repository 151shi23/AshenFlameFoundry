/* Large local asset browser. Everything used for a preview is also available
   to the compositor. Keep typography styles editable after insertion. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,icon,btn,act,search}=A;
const typeGroup='像素字体',titleGroup='标题字效',itemGroup='物品图标',blockGroup='方块贴图';
const fonts=d=>d.group===typeGroup||d.group===titleGroup;
const fontKind=d=>d.id==='font-mono'?'数字与段位':d.type==='title'?'大字标题':
 ['talk','notify','cannot','difficulty','hidden-talk','vip-chat'].includes(d.id)?'像素对白':
 ['rank','level','ht','ht-red','price','time','level-number','prize','vip-board','creator-board','tier-tag'].includes(d.id)?'数字与段位':'玩家名牌';
const aliases={
 [typeGroup]:'像素风 MC 字体与文字 文字 字体 字型 文案 字幕 pixel ziti wenzi font type text typography',
 [titleGroup]:'封面标题 大字 字体 文字 标题字效 字幕 花字 title caption',
 玩家名牌:'昵称 玩家名 玩家ID 名字 姓名 标签 名字牌 名字框 头衔 id name tag nametag player mingpai',
 大字标题:'大字 标题 加粗 headline title biaoti 描边',
 像素对白:'像素字 像素风 提示 对话 聊天 字幕 pixel chat duibai',
 数字与段位:'数字 段位 等级 排名 级别 score level number rank',
 爱心与血量:'生命 心心 血条 红心 血量 爱心 生命值 hp hearts health aixin xinxin xueliang',
 箭头与标注:'标记 指示 聚焦 注释 arrow jiantou',
 游戏界面:'物品栏 游戏ui 准星 hud gui game 原版界面',
 原版粒子:'动画帧 特效 粒子 发射器 particle lizi',
 生物:'实体 怪物 动物 mob mobs shengwu',
 状态图标:'状态 buff 药水 effect potion status',
 场景道具:'场景 建筑 道具',
 [itemGroup]:'物品 道具 图标 材料 item items icon wupin',
 [blockGroup]:'方块 材质 贴图 block blocks texture fangkuai'
};
const keywords={
 'first-person':'第一人称 主视角 视角手 手臂 手持 武器 持剑 挥剑 格挡 瞄准 pov first person fps',
 'aim-ring':'准星 瞄准 圆圈 红色 十字 pvp aim guide crosshair reticle',
 'gui-craft':'工作台 合成表 合成界面 自定义合成 配方书 自动匹配成品 recipe book crafting bench gongzuotai peifangshu','gui-anvil':'铁砧 重命名 anvil tiezhen',
 'gui-biome':'生物群系 选项 按钮 问号 biome','gui-difficulty':'和平 简单 普通 困难 难度按钮 difficulty nandu',
 'gui-main':'开始界面 标题画面 主菜单 menu','gui-pause':'退出游戏 暂停游戏 返回菜单 esc menu',
 'gui-chest':'箱子 容器 chest','gui-tooltip':'物品 名称 信息 提示 说明 tooltip',
 player:'玩家名 半透明 名牌 昵称 头顶',talk:'对白 说话 bubble',hardcore:'极限模式 爱心 心心 hardcore jixian',
 'mob-creeper':'苦力怕 爬行者 绿皮 kulipa creeper', 'mob-enderman':'末影人 小黑 enderman',
 'mob-happy-ghast':'乐魂 快乐恶魂 happy ghast le hun','mob-phantom':'幻翼 huanyi phantom',
 platform:'脚下 站台 脚底 站脚平台 地面 平台 立足 落脚 zhanjiao pingtai'
};
const clean=C.searchKey;
// Use identifiers rather than translated names for material filters. A pack
// may change the names or add textures without changing the UI vocabulary.
const itemFacets=[
 ['装备与工具',/_(helmet|chestplate|leggings|boots|sword|axe|pickaxe|hoe|shovel|spear|armor|harness)$|^(elytra|trident|shield|mace|bow|crossbow|arrow|totem|shears|flint_and_steel|fishing_rod|brush|spyglass|compass|clock|lead|saddle|bundle|spectral_arrow|tipped_arrow|recovery_compass|goat_horn|carrot_on_a_stick|warped_fungus_on_a_stick)/],
 ['食物与药水',/(?:^|_)(apple|carrot|potato|beef|porkchop|chicken|rabbit|mutton|salmon|cod|pufferfish|tropical_fish|cake|honey_bottle|milk_bucket|bread|cookie|melon_slice|beetroot|stew|soup|berries|chorus_fruit|spider_eye|pie|potion|bottle|popped_chorus_fruit|rotten_flesh|dried_kelp|honeycomb)(?:_|$)/],
 ['生物与召唤',/spawn_egg$|_bucket$|^egg$|_egg$|^name_tag$|scute/],
 ['载具与装饰',/music_disc|boat|raft|minecart|painting|_sign$|dye$|banner_pattern|pottery_sherd|armor_trim|smithing_template|firework|decorated_pot/],
 ['材料与其他',null]
];
const blockFacets=[
 ['自然地形',/grass_block|dirt|gravel|^sand$|^red_sand$|sandstone|clay$|tuff|netherrack|deepslate$|^stone$|^end_stone$|basalt|soul_sand|soul_soil|obsidian|^mud$|^snow|packed_ice|^ice$|blue_ice|bedrock|amethyst|cobblestone|andesite|granite|diorite|^water|^lava|podzol|mycelium|^calcite|dripstone/],
 ['树木与植物',/sapling|leaves|stem|log|wood$|roots|moss|azalea|bush|flower|tulip|grass|fern|poppy|dandelion|orchid|bamboo|cactus|vine|lily|crop|kelp|wheat|carrot|potato|beetroot|mushroom|melon|pumpkin|cocoa|petal|vines|coral|fungus/],
 ['建筑材料',/planks|bricks?|stair|slab|quartz|pillar|tiles?|glass|wool|carpet|terracotta|concrete|fence|door|purpur|polished|prismarine|resin|bars|wall|chiseled|copper/],
 ['矿石与金属',/_ore|(?:iron|gold|emerald|diamond|lapis|coal|netherite|raw_.*)_block/],
 ['照明与红石',/torch|lamp|light|lantern|glowstone|fire|redstone|piston|lever|rail|hopper|power|sensor|repeater|comparator|observer|tnt|candle|beacon|magma/],
 ['功能与其他',null]
];
function facet(d){
 if(fonts(d))return fontKind(d);
 if(d.type==='particle')return C.particleCategory(d);
 if(d.type==='mob')return C.mobGroups[C.mobGroup[d.id]];
 if(d.type!=='resource')return '';
 const kinds=d.id.startsWith('item/')?itemFacets:blockFacets,id=d.id.split('/').at(-1);
 return kinds.find(([,re])=>!re||re.test(id))[0];
}
C.assetFacet=facet;
C.facetOptions=group=>{
 const choices=group===itemGroup?itemFacets:group===blockGroup?blockFacets:null;
 if(choices)return ['',...choices.map(([name])=>name)];
 if(group===typeGroup)return ['','玩家名牌','像素对白','数字与段位'];
 if(group==='原版粒子')return Object.keys(C.particleOptions());
 if(group==='生物')return ['',...Object.values(C.mobGroups)];
 return [];
};
const tokens=new WeakMap();
function terms(d){
 if(tokens.has(d))return tokens.get(d);
 const sub=d.type==='mob'&&C.mobGroup[d.id]==='boss'?'首领 boss':facet(d);
 const extra=[d.id,d.id.split('/').at(-1),d.group,sub,d.text,d.ref,C.elementSources[d.ref]?.[0],d.icon,d.type,aliases[d.group],aliases[sub],keywords[d.id],d.type==='particle'?C.particleInfo[C.particleKey(d)].search:'',
  d.type==='name'?'像素字体':d.type==='arrow'?'箭头':'',
  d.icon==='hardcore'?'极限模式 hardcore jixian':null,d.id.includes('diamond')?'钻石 钻 zuanshi':null,
  d.id.includes('netherite')?'下界合金 xiajiehejin':null,d.name.includes('玩家')?'玩家 wanjia':null];
 const labels=[...new Set(extra.filter(Boolean).flatMap(t=>[clean(t),...t.split(/[\s_\/-]/).map(clean)]).filter(Boolean))];
 const val=C.searchTerms(d.name,labels,d.id.replace(/^(particle-|mob-|item\/|block\/)/,''));
 tokens.set(d,val);return val;
}
C.findElements=(list,query)=>C.findEntries(list,query,terms);
C.assetTerms=terms;
const pref='athumbnail.vault.';
function get(key,fallback){
 try{const v=JSON.parse(localStorage.getItem(pref+key));if(Array.isArray(v)&&v.every(t=>typeof t==='string'))return v.slice(0,1800)}catch{}
 return fallback;
}
function save(key,v){try{localStorage.setItem(pref+key,JSON.stringify(v))}catch{}}
const starred=new Set(get('stars',[]));
let recent=get('recent',[]);
A.rememberElement=key=>{recent=[key,...recent.filter(x=>x!==key)].slice(0,48);save('recent',recent)};
const glyphs={[typeGroup]:'type',[titleGroup]:'paint',爱心与血量:'heart',箭头与标注:'move',生物:'users',场景道具:'mountain',游戏界面:'screen',状态图标:'sun',[itemGroup]:'sticker',[blockGroup]:'box'};
let cached;
function collection(){
 if(cached?.pack===C.pack&&cached.items===C.paletteItems&&cached.labelCount===C.labels.length)return cached;
 const seen=new Set(),resources=[];
 for(const key of [...C.paletteItems,...C.pack.names.filter(k=>k.startsWith('block/'))]){
  if(seen.has(key)||!C.resourcePattern.test(key))continue;
  seen.add(key);
  resources.push({id:key,name:C.resourceName(key),group:key.startsWith('item/')?itemGroup:blockGroup,type:'resource'});
 }
 const popular=['player','hardcore','pointer-red','platform','talk','double-life','mob-happy-ghast','focus-life','rank','font-metal','mob-enderman','floating-crystal','font-impact','font-island','font-ice','font-print','font-mono'];
 const entries=[...popular.map (k=>C.byLabel[k]).filter(Boolean),...C.labels.filter(d=>!popular.includes(d.id)),...resources].filter(C.availableLabel);
 return cached={pack:C.pack,labelCount:C.labels.length,items:C.paletteItems,entries,byId:new Map(entries.map(d=>[d.id,d]))};
}
// Older template layers keep their exact original look. In the browser each
// title preset has a distinct treatment even with identical trial copy.
const titleLooks={
 dmg:{style:'impact',color:'#ff7d7d',bottom:'#fa2747',edge:'#2b0010',depth:5,border:7},
 infty:{style:'print',color:'#f7faff',bottom:'#a2c1ff',edge:'#254ea6',depth:1,border:4},
 immortal:{style:'island',color:'#ffffff',bottom:'#d5dfea',edge:'#12161b',depth:12,border:12},
 unknown:{style:'metal',color:'#fff3fd',bottom:'#ef6bff',edge:'#4f1d80',depth:6,border:8}
};
C.searchLibrary=collection;
C.searchResource=id=>{
 const {byId}=collection();
 if(!byId.has(id))byId.set(id,{id,name:C.resourceName(id),group:id.startsWith('item/')?itemGroup:blockGroup,type:'resource'});
 return byId.get(id);
};
// Yield between chunks so opening an old project is never blocked by
// indexing two thousand texture names on the first Ctrl+K.
let warm;
C.prepareSearch=()=>{
 if(!C.pack||warm===C.pack)return;
 const pack=warm=C.pack;
 let i=0;
 const idle=window.requestIdleCallback||((fn)=>setTimeout(()=>fn({timeRemaining:()=>5}),16));
 function batch(time){
  if(warm!==pack||C.pack!==pack||!C.paletteItems)return;
  const {entries}=collection();
  for(let n=0;i<entries.length&&n<96&&time.timeRemaining()>1;n++,i++)terms(entries[i]);
  if(i<entries.length)idle(batch);
 }
 idle(batch);
};
C.defaultTitle=id=>({...titleLooks[id]});
const memo={group:'',sub:'',key:'',query:'',size:get('size',['medium'])[0],matte:get('matte',['grid'])[0]};
function vault(origin){
 const {entries,byId}=collection();
 let dimension=origin==='sidebar'?A.elementMode:origin==='solid'?'3d':'all';
 const solid=d=>d.type==='resource'&&(d.id.startsWith('item/')||C.handBlock(d.id));
 const matches=d=>dimension==='all'||C.isParticle(d)||(dimension==='3d'?C.isSpatial(d)||solid(d):!C.isSpatial(d));
 const groups=[typeGroup,titleGroup,...C.labelGroups.filter(n=>![typeGroup,titleGroup].includes(n)),itemGroup,blockGroup];
 const categories=[['','全部素材','grid'],['star','我的收藏','star'],['recent','最近使用','clock'],...groups.map(k=>[k,k,glyphs[k]||'layers'])];
 let {group,sub,key,query,size,matte}=memo;
 if(origin==='particles'||origin==='sidebar'&&A.elementMode==='particle'){group='原版粒子';sub=A.particleGroup||'';query=A.query;dimension='all'}
 if(origin==='solid'){group=blockGroup;sub='';query=''}
 if(origin==='sidebar'&&A.elementMode!=='particle'){
  group='';sub='';query='';
  if(A.query||A.category){query=A.query;group=groups.includes(A.category)?A.category:'';sub=''}
 }
 if(origin?.startsWith('ref:')){group=typeGroup;sub='';query=origin.slice(4)}
 if(origin?.startsWith('query:')){group=sub='';query=origin.slice(6,81)}
 if(origin==='fonts'){group=typeGroup;sub='';query=''}
 if(origin==='game-ui'){group='游戏界面';sub='';query='';dimension='2d'}
 if(!['small','medium','large'].includes(size))size='medium';
 if(!['grid','dark','light'].includes(matte))matte='grid';
 const sizes={small:'小图',medium:'中图',large:'大图'};
 A.modal('素材库',`<div class="vault" id="vault">
  <aside class="vault-nav scroll" id="vault-nav" aria-label="素材分类"></aside>
  <section class="vault-main">
   <div class="vault-tools">${search('搜索名称、拼音、首字母或 ID',query,'vault-search')}
   <div class="bar" aria-label="卡片大小">${Object.entries(sizes).map(([v,n])=>`<button data-size="${v}">${n}</button>`).join('')}</div></div>
   <div id="vault-sub" class="vault-sub"></div>
   <label id="vault-try" hidden>${icon('type')}<input type="text" maxlength="48" id="vault-sample" aria-label="试写文字" placeholder="试写一段文字，在所有样式上同时预览"><button class="flat" data-cleartext>还原示例</button></label>
   <div id="vault-scroll" class="scroll"><div id="vault-grid"></div><div id="vault-next"></div></div>
  </section>
  <aside class="vault-peek scroll">
   <div class="vault-mattes"><strong>预览</strong><span class="fill"></span>${['grid','dark','light'].map((m,i)=>`<button class="matte" data-matte="${m}" aria-label="${['透明棋盘','深色底','浅色底'][i]}" title="${['透明棋盘','深色底','浅色底'][i]}"></button>`).join('')}</div>
   <div id="vault-big"></div>
   <div id="vault-info"></div>
   <div id="vault-status" role="status"></div>
   <div class="fill"></div>
   <button class="primary" id="vault-add">${icon('plus')}添加到画布</button>
   <label class="vault-stay"><input type="checkbox" id="vault-keep">添加后留在素材库</label>
   <button id="vault-png">${icon('download')}保存透明 PNG</button>
  </aside>
 </div>`,`<span class="vault-hint">双击卡片快速添加　·　方向键选择　·　Enter 添加</span><span class="fill"></span>${btn('close','返回编辑')}`,1680);
 const root=$('vault'),grid=$('vault-grid'),list=$('vault-scroll'),peek=$('vault-big'),sample=$('vault-sample'),q=$('vault-search');
 let results=[],shown=0,busy=false,preview=0,scheduled=0;
 const last=()=>byId.get(key);
 const copyFor=d=>{
  if(d.type==='resource')return {resource:d.id,solid:dimension==='3d'};
  const text=sample.value.replace(/[<>]/g,'').trim().slice(0,48);
  return {...titleLooks[d.id],...(fonts(d)&&text?{text}:{})};
 };
 const layerFor=d=>C.labelLayer(d.type==='resource'?'resource-icon':d.id,copyFor(d));
 async function render(canvas,d){
  if(d.type==='resource')await C.loadTexture(d.id);
  if(!canvas.isConnected)return;
  const width=canvas.width;
  const src=d.type==='resource'&&dimension!=='3d'?C.resourceIcon(d.id):C.labelPNG(layerFor(d),width);
  if(!src)throw Error('当前材质包没有这张贴图');
  const g=canvas.getContext('2d'),k=.82*Math.min(width/src.width,canvas.height/src.height);
  g.imageSmoothingEnabled=d.type!=='resource'&&(d.type!=='name'||k<1);
  g.drawImage(src,(width-k*src.width)/2,(canvas.height-k*src.height)/2,k*src.width,k*src.height);
 }
 function failed(c){if(c.isConnected)c.replaceWith(document.createTextNode('未载入'))}
 const observer=new IntersectionObserver(changes=>{
  for(const ch of changes)if(ch.isIntersecting){
   const el=ch.target;observer.unobserve(el);
   if(el.isConnected)render(el,byId.get(el.dataset.asset)).catch(()=>failed(el));
  }
 },{root:list,rootMargin:'130px'});
 const state=(el,yes)=>el.setAttribute('aria-pressed',String(yes));
 const isStar=d=>starred.has(d.id);
 function favorite(d,large=false){
  const label=(isStar(d)?'取消收藏':'收藏')+d.name;
  return `<button class="vault-star ${large?'':'icon'}" data-star="${esc(d.id)}" aria-pressed="${isStar(d)}" aria-label="${esc(label)}" title="${esc(label)}">${icon('star')}</button>`;
 }
 function tally(){
  const counts=new Map();
  const visible=entries.filter(matches);
  for(const d of visible)counts.set(d.group,(counts.get(d.group)||0)+1);
  counts.set('',visible.length);counts.set('recent',recent.filter(k=>byId.has(k)&&matches(byId.get(k))).length);
  counts.set('star',visible.filter(isStar).length);
  const dims=[['all','全部'],['3d','3D'],['2d','2D']];
  $('vault-nav').innerHTML='<div class="bar vault-dim">'+dims.map(([key,name])=>`<button data-dimension="${key}" aria-pressed="${key===dimension}">${name}</button>`).join('')+'</div>'+
  categories.filter(([k],i)=>i<3||counts.get(k)).map(([k,title,ic],i)=>
   (i===3?'<div class="vault-separator">分类</div>':'')+
   `<button data-group="${esc(k)}" aria-pressed="${group===k}">${icon(ic)}${esc(dimension==='3d'&&k===itemGroup?'立体物品':dimension==='3d'&&k===blockGroup?'立体方块':title)}<small>${counts.get(k)||0}</small></button>`).join('');
 }
 function settings(){
  root.dataset.size=size;root.dataset.background=matte;
  root.querySelectorAll('[data-size]').forEach(b=>state(b,b.dataset.size===size));
  root.querySelectorAll('[data-matte]').forEach(b=>state(b,b.dataset.matte===matte));
 }
 function detail(){
  const d=last(),load=++preview;
  const source=C.elementSources[d?.ref];
  for(const k of ['vault-add','vault-png'])$(k).disabled=!d||busy;
  $('vault-status').textContent='';
  peek.replaceChildren();
  if(!d){$('vault-info').innerHTML=A.note('选中素材后在这里看大图');return}
  const img=C.canvas(610,510);img.ariaLabel=d.name;peek.append(img);
  render(img,d).catch(e=>{if(preview===load){failed(img);$('vault-status').textContent=e.message}});
  $('vault-info').innerHTML=`<div><b>${esc(d.name)}</b>${favorite(d,true)}</div>
   <small>${esc(d.group)}${facet(d)?' · '+esc(facet(d)):''}</small>
   ${source?`<a class="vault-origin" href="https://www.youtube.com/watch?v=${source[1]}" target="_blank" rel="noopener noreferrer">参考封面 · ${esc(d.ref)} · ${esc(source[0])} ↗</a>`:''}
   <p>${esc(fonts(d)?'添加后可以修改文字、颜色和大小。':d.type==='resource'?d.id:d.type==='mob'?'添加后可以调整生物的姿势和视角。':d.id==='platform'?'自动对齐选中人物的脚底，支持更换方块。':'添加后可以调整位置、大小和角度。')}</p>`;
 }
 function append(){
  if(shown>=results.length)return;
  const batch=results.slice(shown,shown+60),fragment=document.createDocumentFragment();
  for(const d of batch){
   const el=document.createElement('div');el.className='vault-card';
   el.innerHTML=`<button data-asset-id="${esc(d.id)}" aria-pressed="${d.id===key}" title="${esc(d.name)}"><canvas width="336" height="188" data-asset="${esc(d.id)}"></canvas><span>${esc(d.name)}${d.ref?`<small>${esc(d.ref)}</small>`:''}</span></button>${favorite(d)}`;
   observer.observe(el.querySelector('canvas'));fragment.append(el);
  }
  shown+=batch.length;grid.append(fragment);
  $('vault-next').innerHTML=shown>=results.length?'':'<button data-more>显示更多</button>';
 }
 function nearEnd(){if(list.scrollHeight-list.scrollTop-list.clientHeight<245)append()}
 function select(id,focus=false){
  if(!byId.has(id))return;
  key=id;detail();
  for(const el of grid.querySelectorAll('[data-asset-id]')){
   const chosen=el.dataset.assetId===key;state(el,chosen);
   if(focus&&chosen){el.focus({preventScroll:true});el.scrollIntoView({block:'nearest'})}
  }
 }
 function refresh(){
  const pool=group==='star'? entries.filter(isStar):group==='recent'?recent.map(id=>byId.get(id)).filter(Boolean):group?entries.filter(d=>d.group===group):entries;
  const found=C.findElements(pool.filter(matches),query);
  const slices=C.facetOptions(group);
  if(!slices.includes(sub))sub='';
  results=sub?found.filter(d=>facet(d)===sub):found;
  const tabs=slices.length?slices.map(v=>`<button data-sub="${v}" aria-pressed="${sub===v}">${v||'全部'}</button>`).join(''):`<strong>${esc(query?'搜索结果':categories.find(v=>v[0]===group)?.[1]||'全部素材')}</strong>`;
  $('vault-sub').classList.toggle('vault-particles',group==='原版粒子');
  $('vault-sub').innerHTML=tabs+`<small>${results.length} 项</small>`;
  $('vault-try').hidden=!(group===typeGroup||results.some(fonts)&&(sample.value||results.every(fonts)));
  if(!results.some(d=>d.id===key))key=results[0]?.id||'';
  tally();settings();observer.disconnect();grid.replaceChildren();list.scrollTop=0;shown=0;
  $('vault-next').innerHTML='';append();
  if(!results.length)grid.innerHTML=`<div class="vault-blank">${icon('search')}<b>${!query&&group==='star'?'还没有收藏，点卡片上的星标试试':!query&&group==='recent'?'添加到画布的素材会出现在这里':'没有找到匹配的素材'}</b><button data-reset>${query&&group?'在全部素材里搜索':'浏览全部素材'}</button></div>`;
  detail();requestAnimationFrame(nearEnd);
 }
 function tryText(){
  cancelAnimationFrame(scheduled);
  scheduled=requestAnimationFrame(()=>{
   if(!root.isConnected)return;
   for(const c of grid.querySelectorAll('canvas')){
    if(!fonts(byId.get(c.dataset.asset)))continue;
    observer.unobserve(c);
    const blank=c.cloneNode(false);c.replaceWith(blank);observer.observe(blank);
   }
   detail();
  });
 }
 async function use(download=false){
  const d=last();if(!d||busy)return;
  busy=true;
  const opts=copyFor(d),keep=$('vault-keep').checked;
  try{
   if(d.type==='resource')await C.loadTexture(d.id);
   if(!root.isConnected)return;
   if(d.type==='resource'&&!C.resourceIcon(d.id))throw Error('这张贴图暂时无法读取');
   if(download){
    const width=d.type==='resource'?Math.max(1,C.resourceIcon(d.id).width):1080;
    const file=await C.toBlob(C.labelPNG(layerFor(d),width));
    if(root.isConnected)C.download(file,d.name+'.png');
   }else{
    A.placeLabel(d.type==='resource'?'resource-icon':d.id,false,opts);
    if(!keep){A.close();return}
    if(group==='recent')refresh();else tally();
    $('vault-status').textContent='已添加「'+d.name+'」';
   }
  }catch(e){if(root.isConnected)$('vault-status').textContent=e.message}
  finally{busy=false;if(root.isConnected)for(const k of ['vault-add','vault-png'])$(k).disabled=!last()}
 }
 function toggleStar(id){
  if(starred.has(id))starred.delete(id);else starred.add(id);
  save('stars',[...starred]);
  if(group==='star'){refresh();return}
  tally();
  for(const b of root.querySelectorAll('[data-star]'))if(b.dataset.star===id){
   state(b,starred.has(id));b.title=(starred.has(id)?'取消收藏':'收藏')+byId.get(id).name;b.ariaLabel=b.title;
  }
 }
 root.addEventListener('click',e=>{
  const b=e.target.closest('button');if(!b)return;
  const v=b.dataset;
  if(v.dimension!=null){dimension=v.dimension;group='';sub='';refresh()}
  else if(v.group!=null){group=v.group;sub='';query=q.value='';refresh()}
  else if(v.sub!=null){sub=v.sub;refresh()}
  else if(v.assetId)select(v.assetId);
  else if(v.star)toggleStar(v.star);
  else if(v.matte){matte=v.matte;save('matte',[matte]);settings()}
  else if(v.size){size=v.size;save('size',[size]);settings();nearEnd()}
  else if(v.more!=null)append();
  else if(v.cleartext!=null){sample.value='';tryText();sample.focus()}
  else if(v.reset!=null){dimension='all';if(!group)query=q.value='';group='';refresh()}
  else if(b.id==='vault-add'||b.id==='vault-png')use(b.id==='vault-png');
 });
 root.addEventListener('keydown',e=>{
  if(e.isComposing)return;
  const keyName=e.key,edit=e.target.matches('input'),selected=e.target.closest('[data-asset-id]');
  if(e.ctrlKey&&keyName.toLowerCase()==='f'){e.preventDefault();q.focus();q.select();return}
  if(keyName==='Enter'&&(edit||selected)&&!e.repeat){e.preventDefault();use();return}
  if(keyName==='ArrowDown'&&edit&&results.length){e.preventDefault();select(results[0].id,true);return}
  if(!selected||!/^Arrow(Left|Right|Up|Down)$/.test(keyName))return;
  e.preventDefault();
  const cols=getComputedStyle(grid).gridTemplateColumns.split(' ').length;
  const index=results.findIndex(d=>d.id===selected.dataset.assetId);
  const next=index+({ArrowLeft:-1,ArrowRight:1,ArrowUp:-cols,ArrowDown:cols})[keyName];
  if(next>=shown)append();
  if(results[next])select(results[next].id,true);
 });
 grid.addEventListener('dblclick',e=>{if(e.target.closest('[data-asset-id]'))use()});
 q.addEventListener('input',()=>{query=q.value;refresh()});
 sample.addEventListener('input',tryText);
 list.addEventListener('scroll',nearEnd,{passive:true});
 A.disposePanel=()=>{
  cancelAnimationFrame(scheduled);observer.disconnect();
  Object.assign(memo,{group,sub,key,query,size,matte});
 };
 refresh();q.focus({preventScroll:true});
}
A.vaultActions={vault};
})();
