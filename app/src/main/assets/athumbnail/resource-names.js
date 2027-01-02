/* Human-readable names for vanilla texture identifiers. Keep the original
   identifier selectable/searchable. Preserve names provided by the pack.
   These are labels for the editor, including parts with no in-game item. */
(()=>{
'use strict';
const C=window.CoverStudio;
function dictionary(s){
 const v=Object.create(null);
 for(const entry of s.trim().split(/\s+/)){
  const [id,name]=entry.split(':');v[id]=name;
 }
 return v;
}
const names=dictionary(`
test_block_log:测试方块·记录 white:白色 orange:橙色 magenta:品红色 light_blue:淡蓝色 yellow:黄色 lime:黄绿色 pink:粉红色 gray:灰色
light_gray:淡灰色 cyan:青色 purple:紫色 blue:蓝色 brown:棕色 green:绿色 red:红色 black:黑色
oak:橡木 spruce:云杉 birch:白桦 jungle:丛林 acacia:金合欢 dark_oak:深色橡木 mangrove:红树 cherry:樱花 pale_oak:苍白橡木 poplar_planks:杨木板
poplar:杨木 bamboo:竹 crimson:绯红 warped:诡异
stairs:楼梯 wall:墙 pressure_plate:压力板 heavy_weighted_pressure_plate:重质测重压力板 light_weighted_pressure_plate:轻质测重压力板 wall_sign:墙上的告示牌 wood:木 hyphae:菌核 magma_block:岩浆块
oak_wood:橡木 dark_oak_wood:深色橡木 pale_oak_wood:苍白橡木 stone_brick:石砖 deepslate_tile:深板岩瓦 petrified_oak_slab:石化橡木台阶
log:原木 oak_log:橡木原木 door:门 trapdoor:活板门 button:按钮 fence:栅栏 fence_gate:栅栏门 leaves:树叶 stripped:去皮 planks:木板
oak_planks:橡木板 dark_oak_planks:深色橡木板 pale_oak_planks:苍白橡木板 bamboo_planks:竹板 bamboo_mosaic:竹马赛克 bamboo_block:竹块
bamboo_stalk:竹茎 bamboo_stage0:竹笋 sapling:树苗 shelf:置物架 mosaic:马赛克 slab:台阶 sign:告示牌 hanging_sign:悬挂式告示牌
stone:石 cobblestone:圆石 mossy:苔石 stone_bricks:石砖 mossy_cobblestone:苔石 mossy_stone_bricks:苔石砖 brick:红砖 bricks:红砖块
granite:花岗岩 tuff:凝灰岩 sandstone:砂岩 red_sandstone:红砂岩 red_sand:红沙 sand:沙子 diorite:闪长岩 andesite:安山岩 dirt:泥土 dirt_path:土径
coarse_dirt:砂土 rooted_dirt:缠根泥土 mud:泥巴 mud_bricks:泥砖 packed_mud:泥坯 muddy_mangrove_roots:沾泥的红树根 prismarine:海晶石
dark_prismarine:暗海晶石 prismarine_bricks:海晶石砖 prismarine_crystals:海晶砂粒 prismarine_shard:海晶碎片
ancient_debris:远古残骸 obsidian:黑曜石 crying_obsidian:哭泣的黑曜石 basalt:玄武岩 gilded_blackstone:镶金黑石 blackstone:黑石 deepslate:深板岩
reinforced:强化 cobbled_deepslate:深板岩圆石 deep:深层 chiseled:雕纹 polished:磨制 smooth:平滑 cracked:裂纹 packed:浮 tiles:瓦 bricks:砖
quartz:石英 nether:下界 nether_bricks:下界砖块 red_nether_bricks:红色下界砖块 nether_quartz_ore:下界石英矿石 end_stone:末地石
end_stone_bricks:末地石砖 end:末地 end_rod:末地烛 end_portal_frame:末地传送门框架 end_portal_frame_eye:末地传送门框架·已放眼
nether_portal:下界传送门 purpur:紫珀 pillar:柱
coal:煤炭 charcoal:木炭 coal_ore:煤矿石 coal_block:煤炭块 gold:金 iron:铁 netherite:下界合金 wooden:木制 golden:金 diamond:钻石
emerald:绿宝石 lapis:青金石 redstone:红石 copper:铜 amethyst:紫水晶 raw:粗 ore:矿石 nugget:粒 ingot:锭 scrap:碎片 block:块
waxed:涂蜡 exposed:斑驳的 weathered:锈蚀的 oxidized:氧化的 cut:切制 grate:格栅 bulb:灯 lightning_rod:避雷针 chain:链 bars:栏杆 bud:芽
budding_amethyst:紫水晶母岩 amethyst_cluster:紫水晶簇 resin:树脂 resin_clump:树脂团 cinnabar:朱砂 sulfur:硫磺 potent_sulfur:强效硫磺
sulfur_spike:硫磺锥
suspicious:可疑的 gravel:沙砾 cushion:坐垫 glass:玻璃 pane:板 stained_glass:染色玻璃 tinted_glass:遮光玻璃 glazed_terracotta:带釉陶瓦
terracotta:陶瓦 concrete:混凝土 concrete_powder:混凝土粉末 wool:羊毛 carpet:地毯
bed:床 straw_bed:草垫 chest:箱子 trapped_chest:陷阱箱 ender_chest:末影箱 ladder:梯子 barrel:木桶 shulker_box:潜影盒 bookshelf:书架 crafter:合成器 crafting_table:工作台
smithing_table:锻造台 cartography_table:制图台 fletching_table:制箭台 loom:织布机 enchanting_table:附魔台 lectern:讲台 stonecutter:切石机
saw:锯片 brewing_stand:酿造台 furnace:熔炉 blast_furnace:高炉 smoker:烟熏炉 anvil:铁砧 chipped_anvil:开裂的铁砧 damaged_anvil:损坏的铁砧
grindstone:砂轮 composter:堆肥桶 cauldron:炼药锅 jukebox:唱片机 bell:钟 note_block:音符盒 scaffolding:脚手架 flower_pot:花盆 potted:盆栽
spawner:刷怪笼 trial_spawner:试炼刷怪笼 vault:宝库 beacon:信标 conduit:潮涌核心 lodestone:磁石 respawn_anchor:重生锚 heavy_core:沉重核心
command_block:命令方块 chain_command_block:连锁型命令方块 repeating_command_block:循环型命令方块 structure_block:结构方块
structure_void:结构空位 jigsaw:拼图方块 test_block:测试方块 test_instance_block:测试实例方块 debug:调试 debug2:调试2 barrier:屏障
lever:拉杆 hopper:漏斗 piston:活塞 dispenser:发射器 dropper:投掷器 observer:侦测器 target:标靶 daylight_detector:阳光探测器
comparator:红石比较器 repeater:红石中继器 tripwire:绊线 tripwire_hook:绊线钩 rail:铁轨 powered_rail:动力铁轨 detector_rail:探测铁轨
activator_rail:激活铁轨 redstone_dust:红石粉 redstone_lamp:红石灯 tnt:TNT
light:光源 torch:火把 lantern:提灯 lamp:灯 glowstone:荧石 glowstone_dust:荧石粉 candle:蜡烛 soul:灵魂 soul_soil:灵魂土 fire:火焰
campfire:营火 campfire_log:营火木炭 froglight:蛙明灯 ochre:赭黄 verdant:青翠 pearlescent:珠光 shroomlight:菌光体 lava:岩浆 water:水
lava_still:静态岩浆 lava_flow:流动岩浆 water_still:静态水 water_flow:流动水 ice:冰 frosted_ice:霜冰 packed_ice:浮冰 snow:雪
powder_snow:细雪
grass:草 short_grass:矮草丛 tall_grass:高草丛 grass_block:草方块 short_dry_grass:矮枯草丛 tall_dry_grass:高枯草丛 fern:蕨 large_fern:大型蕨
podzol:灰化土 mycelium:菌丝体 moss:苔藓 pale_moss:苍白苔藓 pale_hanging_moss:垂须苔藓 vine:藤蔓 cave_vines:洞穴藤蔓 twisting_vines:缠怨藤
weeping_vines:垂泪藤 hanging_roots:垂根 roots:根 roots_pot:根盆栽 mangrove_propagule:红树胎生苗 leaf_litter:枯叶层 dead_bush:枯萎的灌木
bush:灌木丛 firefly_bush:萤火虫灌木 shrub:灌丛
dandelion:蒲公英 poppy:虞美人 blue_orchid:兰花 allium:绒球葱 azure_bluet:蓝花美耳草 tulip:郁金香 oxeye_daisy:滨菊 cornflower:矢车菊
lily_of_the_valley:铃兰 wither_rose:凋零玫瑰 sunflower:向日葵 lilac:丁香 rose_bush:玫瑰丛 peony:牡丹 pink_petals:粉红色花簇
wildflowers:野花簇 cactus:仙人掌 cactus_flower:仙人掌花 torchflower:火把花 pitcher_plant:瓶子草 pitcher_crop:瓶子草植株 pitcher_pod:瓶子草荚果
open_eyeblossom:睁眼的眼眸花 closed_eyeblossom:闭眼的眼眸花 spore_blossom:孢子花 azalea:杜鹃花丛 azalea_leaves:杜鹃树叶 azalea_bush:杜鹃花丛
flowering:盛开的
mushroom:蘑菇 mushroom_stem:蘑菇柄 shelf_mushroom:层孔菌 fungus:菌 stem:茎 nylium:菌岩 nether_sprouts:下界苗 nether_wart:下界疣
warped_wart:诡异疣 chorus_flower:紫颂花 chorus_plant:紫颂植株 chorus_fruit:紫颂果 popped_chorus_fruit:爆裂紫颂果
dripstone:滴水石 pointed_dripstone:滴水石锥 dripleaf:垂滴叶 big:大型 small:小型 large:大型 medium:中型 glow_lichen:发光地衣
creaking_heart:嘎枝之心 sculk:幽匿块 sculk_sensor:幽匿感测体 calibrated:校频 sculk_catalyst:幽匿催发体 sculk_vein:幽匿脉络
sculk_shrieker:幽匿尖啸体
sponge:海绵 wet_sponge:湿海绵 lily_pad:睡莲 sea_pickle:海泡菜 seagrass:海草 kelp:海带 dried_kelp:干海带 coral:珊瑚 tube:管脑 bubble:气泡
brain:脑 tube_coral:管珊瑚 brain_coral:脑纹珊瑚 bubble_coral:气泡珊瑚 fire_coral:火珊瑚 horn_coral:鹿角珊瑚 dead:失活的 fan:扇
dragon_egg:龙蛋 sniffer_egg:嗅探兽蛋 turtle_egg:海龟蛋 frogspawn:青蛙卵 cobweb:蜘蛛网 slime_block:黏液块 honey:蜂蜜 honeycomb:蜜脾 beehive:蜂箱 bee_nest:蜂巢 dried_ghast:干燥恶魂
farmland:耕地 crop:植株 seeds:种子 wheat:小麦 hay_block:干草捆 beetroot:甜菜根 beetroots:甜菜根 carrots:胡萝卜 carrot:胡萝卜 potato:马铃薯
potatoes:马铃薯 melon:西瓜 melon_slice:西瓜片 glistering_melon_slice:闪烁的西瓜片 pumpkin:南瓜 carved_pumpkin:雕刻南瓜 jack_o_lantern:南瓜灯
sugar_cane:甘蔗 sweet_berry_bush:甜浆果丛 sweet_berries:甜浆果 glow_berries:发光浆果 cocoa:可可果 cocoa_beans:可可豆 sugar:糖
pumpkin_pie:南瓜派 bread:面包 cake:蛋糕 cookie:曲奇 baked_potato:烤马铃薯 poisonous_potato:毒马铃薯 beetroot_soup:甜菜汤
mushroom_stew:蘑菇煲 suspicious_stew:谜之炖菜 rabbit_stew:兔肉煲
egg:鸡蛋 beef:生牛肉 porkchop:生猪排 mutton:生羊肉 chicken:生鸡肉 rabbit:生兔肉 cod:生鳕鱼 salmon:生鲑鱼 cooked_beef:牛排 cooked_porkchop:熟猪排
cooked_mutton:熟羊肉 cooked_chicken:熟鸡肉 cooked_rabbit:熟兔肉 cooked_cod:熟鳕鱼 cooked_salmon:熟鲑鱼 tropical_fish:热带鱼
pufferfish:河豚 cod_bucket:鳕鱼桶 salmon_bucket:鲑鱼桶 axolotl_bucket:美西螈桶 tadpole_bucket:蝌蚪桶 sulfur_cube_bucket:硫方怪桶
bucket:桶 milk_bucket:奶桶 powder_snow_bucket:细雪桶 honey_bottle:蜂蜜瓶
helmet:头盔 chestplate:胸甲 leggings:护腿 boots:靴子 armor_stand:盔甲架 leather:皮革 chainmail:锁链 horse_armor:马铠 wolf_armor:狼铠
nautilus_armor:鹦鹉螺铠 turtle_helmet:海龟壳 elytra:鞘翅 elytra_broken:破损鞘翅 harness:挽具 saddle:鞍 bundle:收纳袋 name_tag:命名牌
lead:拴绳
hoe:锄 axe:斧 pickaxe:镐 shovel:锹 sword:剑 spear:矛 stone_spear:石矛 wooden_spear:木矛 spectral_arrow:光灵箭 tipped_arrow:药箭
arrow:箭 bow:弓 crossbow:弩 shield:盾牌 blaze_rod:烈焰棒 fishing_rod:钓鱼竿 carrot_on_a_stick:胡萝卜钓竿
warped_fungus_on_a_stick:诡异菌钓竿 brush:刷子 shears:剪刀 flint_and_steel:打火石 spyglass:望远镜 flint:燧石 compass:指南针
recovery_compass:追溯指针 clock:时钟
minecart:矿车 boat:船 raft:筏 chest_boat:运输船 chest_raft:运输筏 chest_minecart:运输矿车 command_block_minecart:命令方块矿车
tnt_minecart:TNT矿车 hopper_minecart:漏斗矿车 furnace_minecart:动力矿车
bowl:碗 stick:木棍 string:线 feather:羽毛 bone:骨头 bone_meal:骨粉 ink_sac:墨囊 glow_ink_sac:荧光墨囊 dye:染料 armadillo_scute:犰狳鳞甲
turtle_scute:海龟鳞甲 goat_horn:山羊角 rabbit_hide:兔子皮 nautilus_shell:鹦鹉螺壳 shulker_shell:潜影壳 ghast_tear:恶魂之泪
phantom_membrane:幻翼膜 spider_eye:蜘蛛眼 fermented_spider_eye:发酵蛛眼 rotten_flesh:腐肉 breeze_rod:旋风棒 wind_charge:风弹
echo_shard:回响碎片
clay:黏土 clay_ball:黏土球 blaze_powder:烈焰粉 gunpowder:火药 firework_star:烟火之星 glass_bottle:玻璃瓶 potion:药水 splash_potion:喷溅药水
lingering_potion:滞留药水 experience_bottle:附魔之瓶 ominous_bottle:不祥之瓶 trial_key:试炼钥匙 ominous_trial_key:不祥试炼钥匙
book:书 writable_book:书与笔 written_book:成书 knowledge_book:知识之书 paper:纸 painting:画 item_frame:物品展示框
glow_item_frame:荧光物品展示框 filled_map:地图 filled_map_markings:地图标记 map:地图 desert:沙漠 snowy:雪原 plains:平原 savanna:热带草原
taiga:针叶林 village:村庄 ocean_monument:海底神殿 warm_ocean_ruins:暖水海底废墟 swamp_hut:沼泽小屋 woodland_mansion:林地府邸 pyramid:神殿
buried_treasure:埋藏的宝藏 buried_mineshaft:地下矿井 buried_ancient_city:地下古城 buried_trial_chambers:地下试炼密室 abandoned_camp:废弃营地
jungle_pyramid:丛林神庙
banner:旗帜 decorated_pot:饰纹陶罐 infested:虫蚀 copper_golem_statue:铜傀儡像
smithing_template:锻造模板 netherite_upgrade:下界合金升级 armor_trim:盔甲纹饰 sentry:哨兵 dune:沙丘 coast:海岸 wild:荒野 ward:监守者 eye:眼眸
vex:恼鬼 tide:潮汐 snout:猪鼻 rib:肋骨 spire:尖塔 wayfinder:向导 raiser:牧民 shaper:塑造者 host:雇主 silence:幽静 flow:涡流 bolt:镶铆
banner_pattern:旗帜图案 bordure_indented:波纹边 field_masoned:砖纹 creeper:苦力怕 skull:头颅 flower:花朵 globe:地球 piglin:猪鼻 guster:旋风 mojang:徽标
pottery_sherd:陶片 angler:垂钓 archer:弓箭举起 arms_up:举臂 blade:利刃 brewer:佳酿 burn:烈焰 danger:危机 explorer:探险 friend:挚友
heartbreak:心碎 heart:爱心 howl:长嚎 miner:采矿 mourner:哀悼 plenty:富饶 prize:珍宝 scrape:刮削 sheaf:麦捆 shelter:树荫 snort:嗅探
`);
const parts=dictionary(`
top:顶面 bottom:底面 up:向上 down:向下 foot:床尾 head:床头 side:侧面 sides:侧面 east:东面 south:南面 west:西面 north:北面 front:正面 back:背面 outside:外侧 inside:内侧 end:端面 base:底座
overlay:叠色层 particle:碎屑 pivot:转轴 round:圆面 corner:转角 vertical:竖向 inner:内部 hand:手持 in_hand:手持模型 model:模型 singleleaf:单叶
tip:尖端 tip_merge:连接尖端 middle:中段 frustum:过渡段
attached:结果 open:打开 closed:关闭 ready:就绪 empty:空 occupied:占用 lit:点亮 powered:通电 on:开启 off:关闭 sticky:黏性 emissive:发光 cast:已抛出 pulling:拉动 standby:待机
active:激活 inactive:未激活 awake:苏醒 dormant:休眠 tendril:触须 input:输入端 can_summon:可召唤 bloom:绽放 honey:满蜜 compost:堆肥 moist:湿润 plant:植株 stem:茎 firework:烟花 snow:覆雪
conditional:有条件 inverted:反向 load:载入 data:数据 save:保存 start:开始 accept:通过 fail:失败 lock:锁定 crafting:合成 triggered:触发 ejecting_reward:弹出奖励 ejecting:弹出 ominous:不祥
not_cracked:完好 slightly_cracked:轻微开裂 very_cracked:即将破壳 hydration:吸水 tentacles:触手 dot:点状 line0:线段一 line1:线段二 hanging:悬垂 dead:枯萎 stage:阶段 small:短 tall:长
`);
const cache=new Map();
function translated(key){
 if(key.endsWith('_spawn_egg')){
  const mob=C.mobId?.(key.slice(0,-10)),name=C.mobs?.[mob]?.[0];
  if(name)return name+'刷怪蛋';
 }
 if(key.startsWith('music_disc_'))return '音乐唱片 · '+key.slice(11).replaceAll('_',' ');
 if(key.startsWith('disc_fragment_'))return '唱片残片 · '+key.slice(14);
 if(key.startsWith('destroy_'))return '破坏进度'+(key.includes('_oit_')?' · 透明':'')+' · '+key.split('_').at(-1);
 const ids=key.split('_'),info=[];let title='';
 for(let i=0;i<ids.length;){
  let found=false;
  for(let n=Math.min(5,ids.length-i);n>0;n--){
   const word=ids.slice(i,i+n).join('_');
   if(title&&parts[word])info.push(parts[word]);
   else if(names[word])title+=names[word];
   else if(parts[word])info.push(parts[word]);
   else if(/^stage\d+$/.test(word))info.push('阶段 '+word.slice(5));
   else if(/^side\d+$/.test(word))info.push('侧面 '+word.slice(4));
   else continue;
   found=true;i+=n;break;
  }
  if(!found){
   const word=ids[i++];
   if(/^\d+$/.test(word))info.push(word);
   else return key.replaceAll('_',' '); // preserve unknown pack IDs
  }
 }
 return [title,...info].filter(Boolean).join(' · ');
}
C.textureLabel=key=>{
 if(cache.has(key))return cache.get(key);
 const title=translated(key);
 C.i18n?.item(title,key);
 if(cache.size>=4096)cache.clear();
 cache.set(key,title);return title;
};
})();
