/* Names and unscaled dimensions only. Textures always come from the
   selected Java Edition client or the user's resource pack. */
(() => {
'use strict';
const C=window.CoverStudio;
const groups=[
 ['farm','农场与宠物','chicken pig cow sheep mooshroom goat cat wolf rabbit horse donkey mule llama'],
 ['wild','野外生物','fox armadillo ocelot panda polar_bear frog turtle camel sniffer'],
 ['water','水中生物','axolotl dolphin squid glow_squid cod salmon tropical_fish pufferfish tadpole nautilus zombie_nautilus guardian elder_guardian'],
 ['air','飞行生物','bee parrot bat allay happy_ghast phantom ghast blaze breeze vex'],
 ['folk','村庄与傀儡','villager wandering_trader trader_llama iron_golem snow_golem copper_golem armor_stand'],
 ['enemy','怪物与袭击者','creeper zombie skeleton spider enderman slime cave_spider stray bogged husk drowned zombie_villager parched camel_husk skeleton_horse zombie_horse silverfish witch vindicator evoker pillager ravager creaking sulfur_cube giant illusioner'],
 ['world','下界与末地','wither_skeleton piglin piglin_brute zombified_piglin hoglin zoglin magma_cube strider shulker endermite'],
 ['boss','首领与监守者','ender_dragon wither warden']
];
const legacy={creeper:'cave-mob',chicken:'hen',magma_cube:'mob-magma'};
C.mobId=species=>legacy[species]||'mob-'+species.replaceAll('_','-');
const species=C.mobSpecies=Object.create(null),family=C.mobFamily=Object.create(null);
C.mobGroups=Object.fromEntries(groups.map(([k,v])=>[k,v]));
C.mobGroup=Object.create(null);
for(const [group,,list] of groups)for(const key of list.split(' ')){
 const id=C.mobId(key);species[id]=key;family[id]=key;C.mobGroup[id]=group;
}
C.expandMobs=(mobs,looks,tiles)=>{
 for(const [key,title,path,width,kind] of [
  ['mooshroom','哞菇','cow/mooshroom_red',258,'bovine'],
  ['goat','山羊','goat/goat',235,'goat'],
  ['cat','猫','cat/cat_tabby',193,'feline'],
  ['wolf','狼','wolf/wolf',204,'wolf'],
  ['rabbit','兔子','rabbit/rabbit_brown',126,'rabbit'],
  ['horse','马','horse/horse_brown',323,'horse'],
  ['donkey','驴','horse/donkey',267,'horse'],
  ['mule','骡','horse/mule',279,'horse'],
  ['llama','羊驼','llama/llama_creamy',215,'llama'],
  ['fox','狐狸','fox/fox',189,'fox'],
  ['armadillo','犰狳','armadillo/armadillo',158,'armadillo'],
  ['ocelot','豹猫','cat/ocelot',202,'feline'],
  ['panda','熊猫','panda/panda',289,'panda'],
  ['polar_bear','北极熊','bear/polarbear',302,'bear'],
  ['frog','青蛙','frog/frog_temperate',109,'frog'],
  ['turtle','海龟','turtle/turtle',199,'turtle'],
  ['camel','骆驼','camel/camel',322,'camel'],
  ['sniffer','嗅探兽','sniffer/sniffer',357,'sniffer'],
  ['axolotl','美西螈','axolotl/axolotl_lucy',145,'axolotl'],
  ['dolphin','海豚','dolphin/dolphin',231,'dolphin'],
  ['glow_squid','发光鱿鱼','squid/glow_squid',225,'squid'],
  ['cod','鳕鱼','fish/cod',122,'fish'],
  ['salmon','鲑鱼','fish/salmon',169,'fish'],
  ['tropical_fish','热带鱼','fish/tropical_a',131,'fish'],
  ['pufferfish','河豚','fish/pufferfish',140,'puffer'],
  ['tadpole','蝌蚪','tadpole/tadpole',81,'fish'],
  ['nautilus','鹦鹉螺','nautilus/nautilus',224,'nautilus'],
  ['zombie_nautilus','僵尸鹦鹉螺','nautilus/zombie_nautilus',224,'nautilus'],
  ['guardian','守卫者','guardian/guardian',215,'guardian'],
  ['elder_guardian','远古守卫者','guardian/guardian_elder',299,'guardian'],
  ['parrot','鹦鹉','parrot/parrot_red_blue',116,'parrot'],
  ['bat','蝙蝠','bat/bat',174,'bat'],
  ['allay','悦灵','allay/allay',134,'fairy'],
  ['breeze','旋风人','breeze/breeze',218,'breeze'],
  ['vex','恼鬼','illager/vex',142,'fairy'],
  ['wandering_trader','流浪商人','wandering_trader/wandering_trader',189,'villager'],
  ['trader_llama','行商羊驼','llama/llama_white',215,'llama'],
  ['copper_golem','铜傀儡','copper_golem/copper_golem',172,'copper'],
  ['armor_stand','盔甲架','armorstand/armorstand',179,'stand'],
  ['cave_spider','洞穴蜘蛛','spider/cave_spider',251,'spider'],
  ['stray','流浪者','skeleton/stray',191,'skeleton'],
  ['bogged','沼骸','skeleton/bogged',193,'skeleton'],
  ['zombie_villager','僵尸村民','zombie_villager/zombie_villager',194,'zombie'],
  ['parched','焦骸','skeleton/parched',191,'skeleton'],
  ['camel_husk','骆驼尸壳','camel/camel_husk',322,'camel'],
  ['skeleton_horse','骷髅马','horse/horse_skeleton',312,'horse'],
  ['zombie_horse','僵尸马','horse/horse_zombie',312,'horse'],
  ['silverfish','蠹虫','silverfish/silverfish',105,'crawler'],
  ['witch','女巫','witch/witch',193,'villager'],
  ['vindicator','卫道士','illager/vindicator',194,'evoker'],
  ['pillager','掠夺者','illager/pillager',194,'evoker'],
  ['ravager','劫掠兽','illager/ravager',360,'ravager'],
  ['creaking','嘎枝','creaking/creaking',217,'creaking'],
  ['sulfur_cube','硫方怪','sulfur_cube/sulfur_cube_outer',223,'sulfur'],
  ['giant','巨人','zombie/zombie',398,'zombie'],
  ['illusioner','幻术师','illager/illusioner',194,'evoker'],
  ['piglin','猪灵','piglin/piglin',207,'piglin'],
  ['piglin_brute','猪灵蛮兵','piglin/piglin_brute',211,'piglin'],
  ['zombified_piglin','僵尸猪灵','piglin/zombified_piglin',207,'piglin'],
  ['hoglin','疣猪兽','hoglin/hoglin',306,'hoglin'],
  ['zoglin','僵尸疣猪兽','hoglin/zoglin',306,'hoglin'],
  ['strider','炽足兽','strider/strider',215,'strider'],
  ['shulker','潜影贝','shulker/shulker',182,'shulker'],
  ['endermite','末影螨','endermite/endermite',110,'crawler'],
  ['ender_dragon','末影龙','enderdragon/dragon',568,'dragon']
 ]){
  const id=C.mobId(key);
  mobs[id]=[title,path,width];family[id]=kind;
 }
 const variants=(key,base,entries)=>{
  const table=looks[C.mobId(key)]??={};
  for(const [name,title] of Object.entries(entries))table[name]=[title,base.replace('*',name)];
 };
 const animals={warm:'温暖群系',cold:'寒冷群系'};
 variants('frog','frog/frog_*',animals);
 variants('fox','fox/*',{fox_snow:'雪狐',fox_sleep:'睡眼',fox_snow_sleep:'雪狐 · 睡眼'});
 variants('cat','cat/cat_*',{all_black:'纯黑',black:'黑白',british_shorthair:'英国短毛猫',calico:'三花',jellie:'Jellie',persian:'波斯',ragdoll:'布偶',red:'橘色',siamese:'暹罗',white:'纯白'});
 variants('rabbit','rabbit/rabbit_*',{black:'黑色',gold:'金色',salt:'椒盐',white:'白色',white_splotched:'黑白斑点',toast:'Toast',caerbannog:'杀手兔'});
 variants('panda','panda/panda_*',{aggressive:'好斗',brown:'棕色',lazy:'懒惰',playful:'顽皮',weak:'体弱',worried:'担忧'});
 variants('wolf','wolf/wolf_*',{ashen:'灰烬',black:'黑色',chestnut:'栗色',rusty:'红褐',snowy:'雪白',spotted:'斑点',striped:'条纹',woods:'森林',tame:'驯服',angry:'生气'});
 variants('horse','horse/horse_*',{black:'黑色',chestnut:'栗色',creamy:'奶油色',darkbrown:'深棕',gray:'灰色',white:'白色'});
 variants('llama','llama/llama_*',{brown:'棕色',gray:'灰色',white:'白色'});
 variants('trader_llama','llama/llama_*',{brown:'棕色',gray:'灰色',creamy:'奶油色'});
 variants('mooshroom','cow/mooshroom_*',{brown:'棕色'});
 variants('axolotl','axolotl/axolotl_*',{blue:'蓝色',cyan:'青色',gold:'金色',wild:'野生型'});
 variants('zombie_nautilus','nautilus/zombie_nautilus_*',{coral:'珊瑚'});
 variants('tropical_fish','fish/tropical_*',{b:'宽身'});
 variants('parrot','parrot/parrot_*',{blue:'蓝色',green:'绿色',grey:'灰色',yellow_blue:'黄蓝'});
 variants('vex','illager/vex_*',{charging:'冲锋'});
 variants('copper_golem','copper_golem/copper_golem_*',{exposed:'斑驳',weathered:'锈蚀',oxidized:'氧化'});
 variants('strider','strider/strider_*',{cold:'受冻'});
 variants('wither','wither/wither_*',{invulnerable:'无敌'});
 variants('shulker','shulker/shulker_*',C.harnessColors);
 tiles.push('creaking/creaking_eyes','equipment/llama_body/trader_llama','skeleton/bogged_overlay','skeleton/stray_overlay',
  'sulfur_cube/sulfur_cube_inner','breeze/breeze_wind','breeze/breeze_eyes','enderdragon/dragon_eyes',
  'copper_golem/copper_golem_eyes',...['exposed','weathered','oxidized'].map(k=>'copper_golem/copper_golem_eyes_'+k),
  'zombie_villager/type/plains','warden/warden_bioluminescent_layer',
  'fish/tropical_a_pattern_4','fish/tropical_b_pattern_6');
};
C.mobAvailable=id=>!!(C.mobs[id]&&C.tex('entity/'+C.mobs[id][1]));
C.availableLabel=d=>d.type==='particle'?C.particleReady(C.particleKey(d)):d.type!=='mob'||C.mobAvailable(d.id);
C.mobFilter=(group='',query='')=>{
 const ids=Object.keys(species).filter(id=>!group||C.mobGroup[id]===group);
 if(!query)return ids;
 if(C.findElements&&C.byLabel)return C.findElements(ids.map(id=>C.byLabel[id]),query).map(d=>d.id);
 const q=query.trim().toLowerCase().replace(/^minecraft:/,'').replace(/[\s_-]+/g,'');
 return ids.filter(id=>(species[id]+C.mobs[id][0]+C.mobGroups[C.mobGroup[id]]).replace(/[\s_-]+/g,'').includes(q));
};
// Java's pre-26 atlas names also occur in custom packs.
const aliases={
 'guardian_elder':'guardian/guardian_elder','armorstand/wood':'armorstand/armorstand','turtle/big_sea_turtle':'turtle/turtle',
 'fox/snow_fox':'fox/fox_snow','fox/snow_fox_sleep':'fox/fox_snow_sleep','cow/red_mooshroom':'cow/mooshroom_red','cow/brown_mooshroom':'cow/mooshroom_brown'
};
for(const s of ['armadillo','bat','dolphin','endermite','guardian','silverfish','wandering_trader','witch'])aliases[s]=s+'/'+s;
C.legacyMobKey=key=>{
 if(!key.startsWith('entity/'))return;
 const s=key.slice(7);
 if(Object.hasOwn(aliases,s))return 'entity/'+aliases[s];
 const [group,file]=s.split('/');
 if(!file)return;
 if(/^(cat|rabbit|llama)$/.test(group)&&!file.startsWith(group+'_')&&file!=='ocelot'&&file!=='spit')return 'entity/'+group+'/'+group+'_'+file;
 if(/^(panda|frog)$/.test(group)&&file.endsWith('_'+group))return 'entity/'+group+'/'+group+'_'+file.slice(0,-group.length-1);
 const oxidation=/^(exposed|weathered|oxidized)_(copper_golem(?:_eyes)?)$/.exec(file);
 if(group==='copper_golem'&&oxidation)return 'entity/copper_golem/'+oxidation[2]+'_'+oxidation[1];
};
})();
