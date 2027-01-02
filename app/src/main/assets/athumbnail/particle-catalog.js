/* Public particle identifiers, Chinese names and editable recipes.
   Sequences come from the selected pack. No texture data is embedded. */
(()=>{
'use strict';
const C=window.CoverStudio,{frames,registry,bonus}=C.vanillaParticles;
const topics={
 echo:['幽匿与监守者',`sonic_boom 音波攻击 监守者 声波 冲击波 音爆 warden
shriek 尖啸 幽匿尖啸体
vibration 振动 幽匿感测体 悦灵 音符
sculk_charge 幽匿能量
sculk_charge_pop 幽匿能量消散
sculk_soul 幽匿灵魂`],
 hit:['战斗与反馈',`crit 暴击 会心 PVP
enchanted_hit 附魔命中 魔法暴击
damage_indicator 伤害指示 黑心 受击
sweep_attack 横扫 横扫之刃
totem_of_undying 不死图腾 复活 保命
poof 死亡白烟 消失 死亡 爆散
heart 爱心 繁殖 红心
angry_villager 村民生气 愤怒
happy_villager 村民高兴 绿星 骨粉
raid_omen 袭击之兆
infested 寄生
elder_guardian 远古守卫者显形 远古守卫者幻象 挖掘疲劳
spit 羊驼唾沫
sneeze 熊猫喷嚏
egg_crack 龟蛋破裂
pause_mob_growth 暂停生长
reset_mob_growth 恢复生长`],
 magic:['魔法与传送',`dragon_breath 龙息 末影龙
portal 传送门 下界 末影人 紫色
reverse_portal 反向传送门 末地折跃门
enchant 附魔文字 附魔台 符文
end_rod 末地烛 星光 闪烁
soul 灵魂 灵魂沙
effect 药水效果
instant_effect 瞬间药水
entity_effect 实体药水效果
witch 女巫魔法
ominous_spawning 不祥生成
trial_omen 试炼之兆
trial_spawner_detection 试炼刷怪笼探测
trial_spawner_detection_ominous 不祥试炼探测
vault_connection 宝库连接
trail 粒子轨迹 苍白之园 嘎吱怪
note 音符 音符盒`],
 energy:['火焰与爆炸',`explosion 爆炸 爆破
explosion_emitter 连环爆炸 大爆炸 发射器
flame 火焰 燃烧
small_flame 微小火焰 蜡烛
soul_fire_flame 灵魂火焰 蓝火
copper_fire_flame 铜火焰 绿火
lava 熔岩火星 岩浆
electric_spark 电火花 闪电
flash 烟花闪光
firework 烟花火星 焰火
glow 发光微粒
firefly 萤火虫
gust 风爆 风弹
small_gust 小型风爆
gust_emitter_large 大型风爆群 发射器
gust_emitter_small 小型风爆群 发射器`],
 matter:['方块与物品',`block 方块碎屑 挖掘 破坏
block_crumble 方块崩解
block_marker 方块标记 屏障
dust_pillar 碎屑柱 尘柱
item 物品碎片
item_slime 黏液球碎片 粘液球 史莱姆
item_snowball 雪球碎片
item_cobweb 蜘蛛网碎片
dust 红石粉 红石 粉尘
dust_color_transition 双色渐变粉尘 红石
falling_dust 下落尘屑
dust_plume 扬尘
wax_on 涂蜡 铜
wax_off 去蜡 铜
scrape 刮除氧化层 铜
composter 堆肥桶`],
 water:['水体与海洋',`bubble 气泡 水下
bubble_column_up 上升气泡柱
bubble_pop 气泡破裂
current_down 下拉水流
underwater 水下悬浮物
splash 溅水 水花
fishing 钓鱼水花
dolphin 海豚尾迹
nautilus 鹦鹉螺 潮涌核心
squid_ink 鱿鱼墨汁
glow_squid_ink 发光鱿鱼墨汁
geyser 间歇泉喷发
geyser_base 间歇泉底部
geyser_plume 间歇泉水柱
geyser_poof 间歇泉喷雾
sulfur_bubbles 硫磺气泡
sulfur_cube_goo 硫磺怪黏液`],
 air:['烟雾与天气',`cloud 云团 奔跑
smoke 烟雾
large_smoke 大烟雾
white_smoke 白烟
campfire_cosy_smoke 营火炊烟
campfire_signal_smoke 营火信号烟
noxious_gas 有毒气体
noxious_gas_cloud 毒气云
ash 灰烬 下界
white_ash 白色灰烬
rain 雨滴 下雨
snowflake 雪花 下雪`],
 drops:['水滴与熔岩',`dripping_water 悬挂水滴
falling_water 下落水滴
dripping_dripstone_water 滴水石悬挂水滴
falling_dripstone_water 滴水石下落水滴
dripping_lava 悬挂熔岩滴 岩浆
falling_lava 下落熔岩滴 岩浆
landing_lava 熔岩落地 岩浆
dripping_dripstone_lava 滴水石悬挂熔岩
falling_dripstone_lava 滴水石下落熔岩
dripping_honey 悬挂蜂蜜
falling_honey 下落蜂蜜
landing_honey 蜂蜜落地
falling_nectar 下落花蜜
dripping_obsidian_tear 哭泣黑曜石泪滴
falling_obsidian_tear 黑曜石泪滴下落
landing_obsidian_tear 黑曜石泪滴落地`],
 leaves:['落叶与孢子',`cherry_leaves 樱花飘落 樱花树叶
pale_oak_leaves 苍白橡树落叶
tinted_leaves 染色落叶 树叶
orange_poplar_leaves 橙色杨树落叶
red_poplar_leaves 红色杨树落叶
yellow_poplar_leaves 黄色杨树落叶
mycelium 菌丝
crimson_spore 绯红孢子
warped_spore 诡异孢子
spore_blossom_air 孢子花飘尘
falling_spore_blossom 孢子花掉落`],
 bonus:['额外贴图',`ambient_entity_effect 环境药水气泡 旧版
goldheart 金色爱心 金心`]
};
const entries=Object.entries(topics).flatMap(([group,[,rows]])=>rows.split('\n').map(row=>{
 const [id,name,...tags]=row.split(' ');
 return [id,{id,name,group,search:[id,id.replaceAll('_',' '),name,topics[group][0],...tags].join(' ')}];
}));
C.particleInfo=Object.fromEntries(entries);
C.particleGroups=Object.fromEntries(Object.entries(topics).map(([key,[name]])=>[key,name]));
C.particleShapes={single:'单颗',burst:'爆散',column:'升腾',drift:'飘落',cloud:'飘散',ring:'圆环',ray:'射线',stream:'轨迹',helix:'螺旋',jet:'喷泉'};
C.isParticle=d=>!!d?.id?.startsWith('particle-')&&Object.hasOwn(C.particleInfo,d.id.slice(9));
C.particleKey=d=>d.id.slice(9);
const byVersion=new Map(Object.keys(registry).map(version=>[version,new Set([...registry[version],...bonus[version]])]));
C.particleList=(version=C.pack?.version||'26.2')=>entries.map(([id])=>id).filter(id=>byVersion.get(version)?.has(id));
C.particleReady=k=>!!byVersion.get(C.pack?.version||'26.2')?.has(k);
const source={block:'block/stone',block_crumble:'block/dirt',block_marker:'block/stone',dust_pillar:'block/sand',
 item:'item/diamond',item_snowball:'item/snowball',item_slime:'item/slime_ball',item_cobweb:'block/cobweb'};
const emit={explosion_emitter:'explosion',gust_emitter_large:'gust',gust_emitter_small:'small_gust',geyser:'geyser_plume',noxious_gas_cloud:'noxious_gas'};
C.particleAssets=[...new Set([...Object.values(source),
 ...'diamond_block emerald_block gold_block redstone_block ice glass netherrack end_stone deepslate snow oak_planks obsidian'.split(' ').map(k=>'block/'+k),
 ...'emerald apple golden_apple ender_pearl egg glowstone_dust iron_ingot gold_ingot amethyst_shard'.split(' ').map(k=>'item/'+k)])];
C.particleFrames=(id,custom=C.pack?.custom)=>custom?.particleFrames?.[id]||custom?.particleFrames?.[emit[id]]||frames[emit[id]||id]||[];
C.debrisSources=source;
const hues={
 crit:'#c3baaf',enchanted_hit:'#3b95af',
 dust:'#ff0000',dust_color_transition:'#42fcff',damage_indicator:'#ffffff',ash:'#292932',white_ash:'#c4c3bb',
 cloud:'#f6f5ef',smoke:'#494448',large_smoke:'#323136',white_smoke:'#efeee4',dust_plume:'#c8ad8b',falling_dust:'#e2d4a7',
 happy_villager:'#35ff39',composter:'#62ff62',sneeze:'#97df52',splash:'#78adff',rain:'#82adff',dolphin:'#7daadf',
 totem_of_undying:'#70ff38',portal:'#ad46fc',reverse_portal:'#b143ff',dragon_breath:'#e31aef',witch:'#b222f2',glow:'#47e9b4',
 sculk_charge:'#ffffff',entity_effect:'#8b68ff',ambient_entity_effect:'#a986dd',effect:'#d856ae',instant_effect:'#e14b6b',
 lava:'#ffffff',electric_spark:'#94f3ff',mycelium:'#a5979b',scrape:'#75e0af',wax_off:'#ffffff',wax_on:'#ff9940',
 angry_villager:'#ffffff',spit:'#eeefbe',firework:'#fff29a',squid_ink:'#040618',glow_squid_ink:'#16948b',
 tinted_leaves:'#92c851',trail:'#ff8a2e',underwater:'#70a1ab',crimson_spore:'#aa1423',warped_spore:'#2b9392',
 spore_blossom_air:'#528437',falling_spore_blossom:'#4e8d28',pause_mob_growth:'#f3c049',reset_mob_growth:'#91f467'
};
function color(id){
 if(hues[id])return hues[id];
 if(/_lava$/.test(id))return '#ff620c';
 if(/_water$/.test(id))return '#376aff';
 if(/_honey|_nectar/.test(id))return '#ffaf1d';
 if(id.includes('obsidian_tear'))return '#9f49ec';
 return '#ffffff';
}
C.particleDefaults=id=>{
 const info=C.particleInfo[id],n=frames[emit[id]||id]?.length||1;
 let shape='single',count=1,size=.72,spread=1.6,duration=n>1?n:20,frame=Math.max(1,Math.ceil(duration*.34)),glow=0;
 if(['air','leaves'].includes(info.group)||/underwater|dolphin|crimson_spore|warped_spore|mycelium|firefly/.test(id)){
  shape=/rain|snowflake|leaves|ash|^falling/.test(id)?'drift':'cloud';size=.18;count=32;spread=2.2;
 }else if(/^(crit|enchanted_hit|totem_of_undying|poof|splash|firework|electric_spark|block|block_crumble|scrape|item.*|wax_.*|egg_crack|dust_plume|dust|sculk_charge_pop)$/.test(id)){
  shape='burst';count=22;size=.23;
 }else if(info.group==='drops'){size=.25;count=1}
 if(/^(flame|small_flame|soul_fire_flame|copper_fire_flame|lava|soul|sculk_soul|end_rod|bubble.*|falling_dust|dust_pillar|glow|.*smoke|geyser.*|sulfur_bubbles)$/.test(id)){
  shape='column';count=11;size=/smoke|geyser/.test(id)?.85:id==='small_flame'?.13:.23;spread=/signal/.test(id)?4:2;
 }
 if(/^(portal|reverse_portal|enchant|entity_effect|ambient_entity_effect|effect|instant_effect|witch|trial_omen|raid_omen)$/.test(id)){
  shape='helix';count=22;size=.21;
 }
 if(/^(sonic_boom|vibration|vault_connection|shriek|trail|dust_color_transition|dragon_breath|squid_ink|glow_squid_ink)$/.test(id)){
  shape=id==='sonic_boom'?'ray':'stream';count=shape==='ray'?7:id==='shriek'?3:18;
  size=shape==='ray'?1.65:id==='shriek'?.86:id==='dragon_breath'?.37:.26;spread=shape==='ray'?.02:.3;
 }
 if(id==='explosion'||id==='gust'||id==='sweep_attack')size=2;
 if(emit[id]){
  shape=id==='geyser'?'jet':'cloud';count=id==='explosion_emitter'?10:16;size=id==='gust_emitter_small'?.51:1.28;spread=1.95;
 }
 if(id==='firework'||id==='totem_of_undying'){count=56;size=.19}
 if(id==='elder_guardian')size=2.4;
 if(/sonic|flame|soul|sculk|spark|totem|dragon|glow|lava|firework|flash|end_rod|firefly|trail|portal/.test(id))glow=30;
 // Choose a legible still without shortening the sheet. Several 4-tick
 // animations contain >4 tiles. The tile selector still exposes every one.
 const lifetimes={crit:7,enchanted_hit:7,heart:16,note:6,sweep_attack:4,bubble_pop:4,elder_guardian:30,shriek:30,geyser:20,
  noxious_gas_cloud:20,explosion_emitter:8,sonic_boom:16};
 if(lifetimes[id]){duration=lifetimes[id];frame=Math.max(1,Math.ceil(duration*.4))}
 if(id==='sonic_boom'){frame=10;size=1.5;spread=0;glow=42}
 if(id==='shriek'){shape='column';spread=1.6;size=1.65;count=3}
 if(id==='vibration'||id==='vault_connection'){size=.77;count=1;spread=0}
 if(id==='trail'){size=.49;count=24;spread=.12}
 if(id==='dust_color_transition')size=.54;
 if(id==='dragon_breath'){size=.63;count=36;spread=1.4}
 if(id.endsWith('squid_ink')){size=1.12;count=34;spread=1.2}
 if(['smoke','large_smoke','white_smoke'].includes(id))size=id==='large_smoke'?1.3:.94;
 if(id==='bubble_pop'){shape='single';count=1;size=.49}
 if(id==='current_down'){shape='helix';count=9;size=.24}
 if(id==='falling_dust'){shape='drift';size=.36;count=16}
 if(id==='dripping_lava'||id==='dripping_water')duration=40;
 if(id==='cloud'){size=.6;count=18}
 if(id==='firefly'||id==='underwater'||id==='rain'||id==='ash'||id==='white_ash'||id==='dolphin'||id.endsWith('spore'))size=.36;
 if(id==='firefly')glow=82;
 if(id==='explosion'||id==='gust'||id==='small_gust')frame=Math.ceil(duration*.59);
 if(id==='sculk_charge')size=1.2;
 const multi=shape!=='single';
 return {width:['ray','stream'].includes(shape)?600:multi?380:172,modelYaw:0,modelPitch:0,modelRoll:0,
  particleShape:shape,particleFit:id==='sonic_boom'?'auto':'fixed',particleCount:count,particleSeed:47,particleSize:size,particleSpread:spread,particleLength:6,particleLift:0,
  particleFrame:frame,particleDuration:duration,particleRate:20,particleTile:0,particleSpin:0,particleStagger:id==='sonic_boom'?22:multi?65:0,particleGlow:glow,
  particleTone:'vanilla',particleNote:6,
  particleColor:color(id),particleEnd:id==='crit'?'#c3925d':id==='enchanted_hit'?'#3b755d':id==='totem_of_undying'?'#ffe843':id==='dust_color_transition'?'#f00cff':color(id),
  particleBlock:source[id]||'',particleFrom:'',particleTo:'',particleAnchor:'center',particleGoal:'center',particlePath:0,particleGravity:0,particleFade:0};
};
})();
