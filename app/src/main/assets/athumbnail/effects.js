/* Authored graphic primitives. Reference IDs describe visual ideas only, never input pixels. */
(() => {
'use strict';
const C=window.CoverStudio;
const list=[];
function family(family,category,refs,defaultColor,ratio,width,names,defaults={},under=false){
 names.split('|').forEach((name,i)=>{
  let override=defaults[i]||{};
  if(typeof override==='string')override={text:override};
  const ref=(override.refs||refs).split(' ');
  list.push({id:family+'-'+String(i+1).padStart(2,'0'),family,category,name,refs:ref,index:i,
   color:defaultColor,ratio,width,under,opacity:100,...override,refs:ref});
 });
}
const WIDE=16/9;
family('glow','光源与辉光','S012 S005 P001 W007 W018 W022 T023 MT006 J016','#ffbd4d',1,620,
 '柔和点光|发光核心|星芒爆闪|十字镜头光|横向耀斑|月色光轮|放射天光|窗缝斜光|竖直光柱|展台聚光|天际光晕|地面光池|传送光圈|双层能量环|彩色光斑|同心深井|逆光剪影|雾中冷光|余晖漏光|顶端垂光|双侧轮廓|地平线曙光|神秘入口|宝物微光|紫晶流焰|金色焰浪|棱光折射',
 {0:{under:true},1:{color:'#fff2a3',width:395},2:{color:'#ffe688',width:300},3:{color:'#a0eaff',ratio:1.5},4:{color:'#99fcff',ratio:4},5:{color:'#8fbaff',under:true},6:{width:960,under:true},7:{ratio:WIDE,width:1280,under:true},8:{ratio:.62,width:405,color:'#96fbff',under:true},9:{ratio:.82,width:485,under:true},10:{ratio:2.5,width:1100,under:true},11:{ratio:3.7,width:430,color:'#7efaff',under:true,refs:'J017'},12:{color:'#be68ff',under:true},13:{color:'#6affff'},14:{ratio:2.5},15:{color:'#cf7eff',width:880,under:true,refs:'P003'},16:{color:'#ff3a2c',under:true},17:{color:'#5dd8fc',under:true},18:{ratio:WIDE,width:1280},19:{ratio:WIDE,width:1280,under:true},20:{ratio:WIDE,width:1280,under:true},21:{ratio:WIDE,width:1280,under:true},22:{ratio:.8,width:420,color:'#a966ff',under:true},23:{width:298},
  24:{width:570,ratio:3.1,color:'#b51aff',opacity:84,refs:'T016 T005'},
  25:{width:355,ratio:2.45,color:'#ff941e',opacity:77,refs:'T016 F056'},
  26:{width:460,ratio:3.7,color:'#80faff',opacity:73,refs:'T005 P006'}});
family('dust','粒子与天气','W014 W016 S013 S018 S020 T022 P026 J017','#ffaf3a',WIDE,1280,
 '篝火余烬|飘散星尘|像素火花|蓝色浮尘|碎岩飞散|钻石碎片|像素十字|药水螺旋|稀疏星野|背景光斑|火星拖尾|动感雨线|斜落暴雨|远近飞雪|飘落花瓣|飘散树叶|水下泡泡|像素爱心|金色纸屑|四角星光|闪耀簇群|飘动方块|落地尘土|崩解像素|细雪十字',
 {1:{color:'#ffe793'},2:{color:'#fed056'},3:{color:'#64f6ff'},4:{color:'#b8a382',width:470},5:{color:'#39edff'},6:{color:'#fffbdc',width:490},7:{color:'#b588ff',width:520},8:{color:'#dbedff',under:true},9:{color:'#ffac47',under:true},11:{color:'#d2efff'},12:{color:'#c6edff'},13:{color:'#fdfcff'},14:{color:'#ff95bb'},15:{color:'#a1d542'},16:{color:'#5fd7ff'},17:{color:'#ff304d'},18:{color:'#ffdd32'},19:{color:'#ffffe3'},20:{color:'#fff59c',ratio:1,width:410},21:{color:'#a16bff',under:true},22:{color:'#d0afa2',width:570,ratio:3},23:{color:'#e6e7f7',ratio:1,width:530},24:{color:'#f8efff',refs:'J004',amount:130}});
family('motion','动感与冲击','T022 T028 J008 J009 W014 S017','#fffde6',WIDE,1280,
 '漫画集中线|四角速度线|水平加速|斜向冲刺|近景拖影|双侧掠过|落地点冲击|跳跃扬尘|环形扩散|冲击星爆|棱角爆发|弧形轨迹|双重弧光|侧身残影|气流尾迹|盘旋上升|地面裂纹|震动笔触|漫画震惊|弹跳路径',
 {4:{color:'#77ebff'},6:{ratio:2.4,width:580},7:{ratio:2.2,width:510},8:{ratio:1.82,width:720,color:'#59dbff'},9:{ratio:1,width:450,color:'#ffcd54'},10:{ratio:1,width:390,color:'#fff649'},11:{ratio:1.6,width:490},12:{ratio:1.6,width:570,color:'#ca8bff'},13:{ratio:1.6,width:520,color:'#81e6ff'},14:{ratio:2.5,width:670},15:{ratio:1,width:620,color:'#8bfdff'},16:{ratio:2.1,width:930,color:'#1b1830'},17:{ratio:1.5,width:245,color:'#20142b'},18:{ratio:1.6,width:304,color:'#ffeb50'},19:{ratio:2,width:650}});
family('air','气氛与遮罩','W007 W022 W044 P004 F003 F044 T012 J015','#b0d6ff',WIDE,1280,
 '山间雾带|前景白雾|远景云海|紫色毒雾|两侧烟尘|地面扬沙|圆形暗角|冷色压边|顶部渐暗|底部渐暗|侧面留字|中间聚焦|红色警戒|蓝色极寒|熔岩火边|燃烧地平线|环形烈焰|闪电分叉|云层落雷|电流弧链|能量裂隙|底部投影|柔和网纹|复古扫描线',
 {0:{under:true},1:{color:'#ecf3ff'},2:{under:true,color:'#f1f7ff'},3:{color:'#bc67ff',under:true},4:{color:'#8984a0'},5:{color:'#e3b488'},6:{color:'#0e0615'},7:{color:'#081b54'},8:{color:'#100d23'},9:{color:'#120c1f'},10:{color:'#0d1024'},11:{color:'#0f0a20'},12:{color:'#df1b30'},13:{color:'#4facec'},14:{color:'#ff6b16'},15:{color:'#ff942f',under:true},16:{color:'#ff631e',under:true,ratio:1,width:685},17:{ratio:.72,width:389,color:'#9de5ff'},18:{color:'#e0ddff'},19:{ratio:2.3,width:654,color:'#58e9ff'},20:{color:'#d372ff',under:true},21:{ratio:3.5,width:444,color:'#0f0c1d',under:true},22:{color:'#fff5ef',opacity:35},23:{color:'#110928',opacity:36}});
// Fixed frames from the active Java pack. The layer contains only a
// distribution, a seed and the pack-relative sprite names.
const sprites=[
 ['enchanted_hit','附魔星芒','#8fe8ff',35],['critical_hit','暴击粒子','#ffe8af',33],
 ['flame','火焰','#ffffff',32],['soul_fire_flame','灵魂火','#ffffff',34],
 ['sga','附魔符文','#e3c4ff',53,'ring'],['glint','闪光','#ffe7fe',56],
 ['heart','红心','#ffffff',12],['cherry_0','樱花花瓣','#ffcaea',28],
 ['soul_0','灵魂','#ffffff',26],['bubble','气泡','#bcecff',39],
 ['big_smoke_0','烟尘','#cccbef',32],['spark_0','火花','#ffbc66',61]
];
for(const [i,[sprite,name,color,amount,distribution='cloud']] of sprites.entries()){
 const tiles=sprite==='sga'?Array.from('abcdefghijklmnopqrstuvwxyz',l=>'sga_'+l):[sprite];
 list.push({id:'mc-'+sprite,family:'mc',index:i,category:'原版粒子',name,refs:[],tiles,
  color,amount,distribution,ratio:WIDE,width:595,opacity:94,under:false});
}
family('studio','封面光效','XPV001 XMD001','#ff7542',WIDE,1280,
 '熔岩逆光|紫蓝边光|双色隧道|漫画聚焦|暗角聚光|横向镜光|高亮弯箭头|升级对比标记',
 {0:{under:true,opacity:78},1:{under:true,opacity:87,color:'#cb65ff'},2:{under:true,color:'#4689ff',opacity:82},3:{color:'#f0ffff',opacity:65},4:{color:'#0c0717',opacity:93},5:{ratio:4.4,color:'#ffcdfb',width:680},6:{color:'#ff351c',ratio:1.7,width:270},7:{color:'#fff456',ratio:2.35,width:350}});
C.fx=list;C.fxById=Object.fromEntries(list.map(f=>[f.id,f]));C.fxGroups=[...new Set(list.map(f=>f.category))];
C.fxLayer=(id,overrides={})=>{
 const f=C.fxById[id];
 const y=360;
 return {id,uid:C.uid(),color:f.color,x:640,y,width:f.width,opacity:f.opacity,angle:0,behind:f.under,
  ...(f.tiles?{distribution:f.distribution,particleSize:100,seed:17}:{}),amount:f.amount??0,text:f.text||'',anchor:'free',bind:'',flip:false,visible:true,...overrides};
};
C.uid=()=>Math.random().toString(36).slice(2,11);
})();
