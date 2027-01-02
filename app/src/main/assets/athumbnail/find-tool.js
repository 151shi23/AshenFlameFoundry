// Both workspaces use this launcher. Keep search read-only. Only Enter
// or a click on a result may change the user's scene or open a picker.
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,esc,icon,btn}=A;
A.focusSpaceTool=key=>{
 if(!A.space)return;
 if(key==='render'||key==='output')A.space.renderPanel?.show(key==='output'?'output':'preview');
 else if(key==='outliner')A.space.outliner?.open();
 else if(key==='team')A.space.staging.openTeams();
 else if(key==='air'||key==='build')A.space.staging.openBuild(key==='air'?'air':'surface');
 else if(key==='keys')$('flight-config').click();
 else if(key==='focus')$('focus-pick')?.focus();
 else if(key==='quality')$('preview-quality').focus();
 else if(key==='graphics')$('preview-backend').focus();
 else if(key==='block'){
  document.querySelector('#space-categories [data-shelf="block"]')?.click();
  $('space-search').focus();
 }
};
function shortcuts(d){
 const list=[];
 const add=(group,name,glyph,hint,words,action,arg='')=>{
  const aliases=[words,group,hint].join(' ').split(/\s+/);
  const translated=aliases.map(k=>C.i18n.englishLabel(k)).filter((v,i)=>v!==aliases[i]);
  const terms=C.searchTerms(name,[...aliases,...translated]);
  list.push({name,group,hint,glyph,terms,exec:typeof action==='function'?action:()=>A.run(action,arg)});
 };
 const pane=key=>()=>d?A.run('finder-pane',key):A.openSpace(key);
 const shelf=key=>()=>{
  A.run('finder-pane','stage');
  document.querySelector('#space-categories [data-shelf="'+key+'"]')?.click();
  $('space-search').focus();
 };
 const hasPlayer=d?d.draft.actors.some(a=>a.id===d.staging.id()):A.selection==='army'||!!A.actor();
 const pose=translate=>()=>{
  if(!hasPlayer&&!A.mobTarget()){
   if(d)return shelf('player')();
   A.run('add-actor');
  }
  A.run('pose-studio');
  if(translate)document.querySelector('#rig-editor [data-rig="translate"]')?.click();
 };
 add('角色','生物骨骼与动作','bone','选择生物后打开 3D 动作编排','动物 骨架 怪物 翅膀 触手 尾巴 关节 预设 保存动作 mob bones creature',()=>A.mobTarget()?A.mobStudio():d?shelf('mob')():A.run('actor-tab','mob'));
 const actorHelp=hasPlayer?'动作编排':d?'先在左侧选玩家并点地面放置':'添加一个人物并打开动作编排';
 add('布景','绘制 3D 人群','users','地面画笔 · 路线 · 方阵 · 围圈 · 单独编辑队员','军队 士兵 部队 阵容 队伍 画笔 包围 散布 朝向队员 3d人群 crowd renqun',()=>d?d.staging.openTeams():A.openSpace('stage','','team'));
 add('布景','天空与天气','sun',d?'天空 · 维度、云层与环境光':'3D 布景 → 天空','维度 环境 切换维度 主世界 下界 地狱 末地 末地闪光 末地天幕 星空亮度 末地天空 end_flash end_sky DIM1 下界荒地 绯红森林 诡异森林 灵魂沙峡谷 环境雾 nether dimension overworld end 换天 换天空 云 方块云 体积云 时间 日夜 钟表 太阳 月亮 月相 星空 雪 雷暴 雨 天气 sky weather yuntian tiankong',pane('sky'));
 if(!d){
  add('角色','添加第一人称动作','camera','角色 → 动作 · 独立前景','第一人称 POV first person 手持 手臂 持剑 挥剑 格挡 瞄准 视角手 fps','label','first-person');
  add('后期','背景滤镜','paint','换背景 → 背景滤镜','背景蓝色滤镜 冰蓝 单色 调色 纯色叠加 蓝色染色 tint filter','bg-tones');
  add('素材','添加瞄准环','focus','加元素 → 箭头与标注','准星 红色 十字 aim guide crosshair reticle','label','aim-ring');
  add('后期','标题穿插','type','选择标题 → 元素内容 · 没有标题时添加一个','标题遮挡 人物压字 文字穿插 手臂 武器 手持物 遮住字 抠图 蒙版 标题前后关系','title-overlap');
  add('素材','立体标题与光效','type','预览工具栏 → 字效','3d字 3D字体 立体文字 标题 金红 渐变 字效 光影 特效 像素方砖 霓虹 打字','open-looks');
  add('素材','像素字体与名牌','type','素材库 → 像素字体','字体 文字 像素字 像素风 玩家名牌 昵称 对白 字幕 聊天 字效 font pixel ziti','vault','fonts');
  add('素材','绘制像素对象','pixel','画笔、填色、取色、对称绘制 · B','画板 画图 像素画 自定义图标 pixel draw','pixel-open');
  add('后期','钢笔蒙版','pen','进阶设置 · 遮住不该露出的部分','遮挡 遮腿 抠图 剪切 羽化 曲线 钢笔工具 蒙板 mengban mask pen','advanced');
 }
 add('角色','自由移动肢体','move',actorHelp+(hasPlayer?' → 自由移动 · G':''),'脱离肢体 分离 手臂分开 手脚 arm 手臂位置 拉开 平移 移动关节 pose offset limb',pose(true));
 add('编辑','构图辅助','grid',d?'辅助线 · 安全区 · 时长占位':'三分线 · 吸附 · 安全区','对齐 磁吸 辅助线 网格 缩略图 视频时长 黄金分割 参考线 guide composition snap 安全框 居中','composition-guide');
 if(!d)add('编辑','多屏构图','split','添加、等分或合并分隔线','PVP 双人 左右 分屏 对比 对决 分割线 隔断 split duel','canvas-split');
 if(!d)add('素材','游戏界面','screen','编辑原版按钮、菜单和容器','工作台 配方书 自动匹配成品 自定义合成 合成表 recipe crafting 铁砧 难度 游戏菜单 按钮 生物群系 物品栏 gui ui','vault','game-ui');
 add('工程','工程设置','tune','调整画幅、构图和导出分辨率','画布 尺寸 画幅 比例 横屏 竖屏 横版 竖版 裁剪 裁切 16:9 4:3 1:1 3:4 9:16 ratio','project-settings');
 if(!d)add('布景','导入存档 ZIP','folder','换背景 → 存档取景 · 本机读取','我的世界 压缩包 文件 世界 区块 导入地图 存档上传 world cun dang cundang','world');
 else add('布景','取景键位设置','tune','画面下方 · 支持 Shift 下降','向下 按键 快捷键 改键 控制 飞行 下降 下蹲 shift ctrl wasd jianwei',()=>$('flight-config').click());
 if(d)add('布景','调整移动速度','move','飞行时滚轮调速 · 室内慢速','灵敏度 飞行速度 滚轮 快速 慢速 走路 前进 建筑 室内 speed',()=>{if(d.pane==='light')A.run('finder-pane','stage');if($('rate-menu').hidden)$('fly-rate').click()});
 add('布景',d?'镜头与取景':'重新取景','camera',d?'取景 · 角度和视野':A.canReframe(A.s.background)?'保留上次的机位、光照和站位':'选择可转动的 3D 世界','摄影机 相机 自由飞行 镜头 透视 机位 视角 视野 FOV camera qujing',pane('camera'));
 if(d)add('布景','放置摄像机','camera','复制当前视角，设为 2D 输出镜头','机位 相机 摄像机 镜头 焦距 监看 多机位 camera',()=>d.cameras.command('add'));
 add('布景','景深与点选对焦','camera','取景 → 景深 · 跟随角色或锁定方块','景深 背景虚化 焦点 景深模糊 跟焦 镜头 对焦 depth of field DOF focus jing shen duijiao',()=>{
  if(d){A.run('finder-pane','camera');A.focusSpaceTool('focus')}else A.openSpace('camera','','focus');
 });
 add('后期','导入光影包与 LUT','sun',d?'光影 → 导入光影':'光影效果 → 导入光影','光影包 光影 导入光影 调色 预设 参数 zip Iris OptiFine shader shaderpacks bsl complementary photon .cube lut guangying','import-look');
 add('布景','3D 显卡加速','screen',d?'画面下方 · 自动或仅 CPU':'3D 布景 → 画面下方的加速选项','gpu cpu webgl 硬件加速 兼容模式 处理器 xian ka jia su 掉帧 黑屏 卡顿',()=>{
  if(d)A.focusSpaceTool('graphics');else A.openSpace('camera','','graphics');
 });
 add('布景','3D 光影与渲染','sun',d?'光影 · 原版、增强、光源方向':'3D 布景 → 光影','保存天气 光影方案 原版 光源 太阳高度 方向 打光 光线 阴影 逆光 渲染模式 增强 vanilla light guangying',pane('light'));
 add('素材','导入模组模型','box','打开 JAR · 选择静态模型','mod model jar geckolib 物品模型 方块模型 自定义模型 模组 moxing','mod-library');
 add('编辑','选择与框选','cursor','按住 Shift 多选 · Ctrl+A 全选','选中 多选 选择模式 框选 批量',()=>d?document.querySelector('[data-stage-tool="select"]').click():A.run('canvas-select'));
 if(d)add('编辑','整格与自由摆放','magnet','自由放置 · N 切换','吸附 半格 非整格 坐标 网格 对齐',()=>{A.run('finder-pane','stage');$('stage-snap').click()});
 add('角色','旋转关节与姿势','user',actorHelp,'动作编排 动作窗口 pose studio posestudio 关节 摆动作 保存动作 动作模板 dongzuo',pose(false));
 add('编辑','界面语言','tune','简体中文 / English','英文 中文 切换语言 language english chinese locale',()=>C.i18n.show());
 if(d){
  add('布景','移动预览分辨率','screen','画面下方 · 自动、完整、1/2 或 1/4','性能模式 画质 模糊 清晰度 移动时掉分辨率 卡顿 帧率 低配 流畅 quality fps',()=>$('preview-quality').focus());
  add('布景','放置对象与站位','feet','布景 · 放置和拖动角色','地面 脚底 落脚 站脚 站不稳 朝向 朝向点 高度 位置 坐标 透视 选择对象',pane('stage'));
  add('角色','添加生物','users','左侧 → 生物','怪物 动物 幻翼 乐魂 村民 苦力怕 怪物 mob animal shengwu',shelf('mob'));
  add('角色','添加玩家','user','左侧 → 玩家','角色 人物 皮肤 玩家 steve player skin',shelf('player'));
  add('素材','方块与半砖','box','放入方块后，在布景里选上半砖或下半砖','方块形状 半方块 下半砖 上半砖 台阶 脚下 支撑 站脚平台 slab block fangkuai',()=>{
   const a=d.draft.labels.find(a=>a.uid===d.staging.id());
   if(!C.isStageBlock(a))return shelf('block')();
   A.run('finder-pane','stage');document.querySelector('#lens [data-setting="blockCut"]')?.focus();
  });
  add('素材','添加道具','sticker','左侧 → 道具','物品 立体 item wupin',shelf('item'));
  add('工程','保存 3D 工程','save','保留机位和站位 · Ctrl S','保存工程 存档为 打包 项目 save project','space-save');
  add('工程','回到 2D 画布','image','应用机位后继续后期制作','切换 2d 布局 后期 蒙版 文字 字体 贴纸 元素 图层 名牌 特效 标注 人群 画布','use-view');
  if($('save-view')&&!$('save-view').disabled)add('工程','保存场景 PNG','download','当前 3D 取景','图片 导出 保存 png export','save-view');
 }else{
  add('素材','添加站脚平台','feet','加元素 → 3D 对象 · 可改长宽和纹理','落脚 站脚点 地面 站台 站立 脚下 平台 zhanjiao pingtai platform','label','platform');
  add('角色','添加生物','users','角色 → 生物','迷你生物 动物 幻翼 乐魂 怪物 苦力怕 mob shengwu','actor-tab','mob');
  add('角色','我的角色','user','查看保存在本机的角色搭配','保存角色 角色库 自定义角色 搭配 外观 人设 衣柜 closet','closet');
  add('后期','2D 光影与特效','sun','光影效果 · 光源、粒子和辉光','光影 后期 光效 特效 打光 光源 渲染 阴影 曝光 粒子 辉光 光晕 跟随 颜色 light guangying','look');
  add('布景','3D 布景','box','转动镜头，把人物放到方块上','3d 切换3d 3d布局 编辑器 透视 点击放人 布置场景 站位 3d世界','space');
  if(A.canvasStand.available())add('编辑','在画布调整 3D 站位','feet','按 G · 贴地、等距平移或升降','移动 3d图层 2d 坐标 站位 解锁 位置 拖动 调整 高度 平移',()=>{if(!A.canvasStand.active())A.run('canvas-stand')});
  add('布景','取景键位设置','tune','3D 布景 → 键位设置','向下 按键 快捷键 改键 控制 飞行 下降 下蹲 shift ctrl wasd jianwei',()=>A.openSpace('camera','','keys'));
  add('布景','移动预览分辨率','screen','3D 布景 → 移动预览','性能模式 画质 模糊 清晰度 移动时掉分辨率 卡顿 帧率 低配 流畅 quality fps',()=>A.openSpace('camera','','quality'));
  add('布景','方块与半砖','box','3D 布景 → 方块 · 放入后选方块形状','方块形状 半方块 下半砖 上半砖 台阶 支撑 slab block fangkuai',()=>A.openSpace('stage','','block'));
  add('素材','浏览封面参考库','library','按作者或编号找原图和可用模板','参考图 参考封面 样本 油管 视频封面 原封面 原图 youtube 2814 灵感 pvp 竞技对战 极限生存 建筑改造 红石机械 模组材质','ideas');
  add('素材','完整素材库','layers','大屏浏览 · 支持拼音和模糊搜索','元素 贴纸 收藏 最近使用 图标 爱心 标注 箭头 极限模式 心心 血量 素材库 大屏 vault sucai','vault');
  add('角色','添加人物','plus','新建一个独立角色','玩家 新人物 主角 新角色 添加角色 player','add-actor');
  add('角色','添加或编辑人群','users','人物 → 人群队列 · 阵型、朝向与消失点','军队 军团 方阵 人群朝向 对撞 相撞 观众 目标 消失点 army renqun','army');
  const have=!!A.actor(),tab=(name,glyph,hint,words,key)=>add('角色',name,glyph,have?hint:'添加一个人物并打开'+name,words,()=>{if(!have)A.run('add-actor');A.run('actor-tab',key)});
  tab('导入玩家皮肤','user','人物 → 皮肤 · 玩家名或 PNG','用户名 名字 查询 导入皮肤 换肤 上传皮肤 皮肤包 skin id pifu','skin');
  tab('装备与手持物品','box','人物 → 装备','手持物 微调 道具 盔甲 主手 副手 盾牌 附魔 左手 右手 装备 armor item','gear');
  add('角色','头部佩戴','box','人物 → 装备 · 试戴物品','头戴 头饰 帽子 南瓜头 雕刻南瓜 末地烛 独角兽 原版彩蛋 头颅 head hat end rod pumpkin',()=>{
   if(!have)A.run('add-actor');A.run('actor-tab','gear');A.run('head-picker');
  });
  tab('盔甲纹饰','paint','人物 → 纹饰 · 图案和材料','锻造 装饰 纹饰材质 trim wenshi','trim');
  tab('动作与镜像','mirror','人物 → 动作 · 按 M 镜像选中对象','左右翻转 翻面 镜像 朝向 姿势 动作库 摆动作 站稳 mirror flip','pose');
  add('布景','维度示例地形','sun','保留当前图层，打开末地或下界地形','虚空长桥 熔岩山脊 末地地图 地狱地图 下界地形 示例场景 realm examples',()=>A.run('examples-3d'));
  add('布景','建筑蓝图','box','3D 布景 → 16 个建筑，可重新取景','建筑存档 房子 建筑库 蓝图 建筑物 castle build',()=>A.run('buildings-3d'));
  add('布景','背景库','mountain','换背景 · 图片和内置场景','背景图 地形 建筑 现成背景 自然地形 background','step','backgrounds');
  add('素材','切换材质包','paint','原版资源或自己的 ZIP','资源包 材质 纹理 贴图 vanilla texture pack caizhi','pack');
  add('素材','创意工坊','users','浏览和套用作品','社区 点赞 分享 投稿 举报 github workshop chuangyi gongfang','workshop');
  add('工程','本机方案与对比','split','工程 → 本机方案','历史 多个版本 备选 方案对比 比较 草稿','variants');
  add('工程','新建工程','plus','选择 2D 画布或 3D 布景','新项目 新布局 新文件 new','new-document');
  add('工程','打开工程','folder','选择工程文件','项目 打开文件 .athumb open','open-project');
  add('工程','保存工程','save','保存为 .athumb · Ctrl S','保存项目 打包 另存为 save','save-project');
  add('工程','导出封面','export','PNG、JPG 或 WebP','导出图片 保存图片 成品 png jpg webp export','export');
  if(A.desktop)add('工程','桌面与打开方式','screen','快捷方式与工程文件关联','默认打开方式 桌面图标 文件关联','desktop');
  add('工程','检查更新','redo','查看版本与下载选项','升级 版本 下载 update','update');
 }
 const reveal=(field,section)=>()=>{
  let target;
  if(d){
   const a=d.draft.actors.find(a=>a.id===d.staging.id())||d.draft.actors.find(a=>d.stands.some(p=>p.id===a.id&&p.dim===C.sceneDimension(d.data)));
   if(!a)return shelf('player')();
   d.staging.choose(a.id);
   target=$('lens').querySelector('[data-section="'+section+'"] summary');
  }else{
   if(!A.actor())return A.run('actor-tab','skin');
   A.run('select',A.actor().id);
   $('editor').classList.remove('no-right');
   target=$('properties').querySelector('[data-field="a.'+field+'"]')?.closest('details')?.querySelector('summary');
  }
  if(!target)return;
  target.parentElement.open=true;
  target.focus({preventScroll:true});target.scrollIntoView({block:'center'});
 };
 const stageTool=key=>()=>d?A.focusSpaceTool(key):A.openSpace('stage','',key);
 add('构图','对照图','layers','导入参考图，叠加、差值或左右对比','临摹 复刻 对照图层 参考图 透明度 融合方式 混合模式 差值 正片叠底 跟图 原图 参考线 tracing overlay reference','trace-layer');
 add('布景','连续搭建方块','box','3D 布景 → 搭建 · B','存档 放置 搭方块 铺路 平台 笔刷 拉墙 直线 围框 擦除 替换 还原 建造 build blocks',stageTool('build'));
 add('布景','悬空放置方块','box','搭建 → 悬空 · 滚轮调距离','凭空 空中 浮空 方块 高度 定高 fangkuai air',stageTool('air'));
 add('角色','交换左右手物品','swap','选中一位玩家 · X','快速换手 互换 切换左右手 主手 副手 手持物品 交换武器 huanshou swap hands','swap-hands');
 add('角色','受击变红','heart','玩家 → 受击帧与强度','受伤 掉血 红闪 红色 伤害 变色 hurt damage hit hong shouji',reveal('hurt','hurt'));
 add('角色','死亡倒地','move','玩家 → 选择方向、播放或定格','死亡动画 死亡姿势 倒下 横躺 倒地帧 躺下 death fall siwang',reveal('dying','death'));
 add('素材','原版粒子','sun','监守者音波 · 图腾 · 选帧与轨迹','粒子效果 粒子动画 游戏粒子 发射器 选择帧 动画帧 轨迹 跟随 particles particle lizi',d?shelf('particle'):()=>{A.run('step','elements');A.run('element-mode','particle')});
 add('布景','场景对象管理器','layers','3D 布景 → 场景对象','大纲视图 物体列表 重命名 批量 锁定 隔离 单独显示 始终渲染 隐藏 参与渲染 摄像机可见性 outliner',stageTool('outliner'));
 add('布景','渲染设置','tune','3D 右上角 · 实时预览','性能优先 均衡模式 质量优先 距离 受光 遮挡 接触阴影 雾化 render',stageTool('render'));
 add('布景','摄像机输出设置','camera','3D 右上角 · 摄像机输出','输出质量 最终渲染 场景效果 透明遮挡 投影 分辨率 export render output',stageTool('output'));
 if(d){
  const outfit=tab=>()=>{
   const actor=d.draft.actors.find(a=>a.id===d.staging.id())||d.draft.actors.find(a=>d.stands.some(p=>p.id===a.id&&p.dim===C.sceneDimension(d.data)))||d.draft.actors[0];
   if(!actor){shelf('player')();A.toast('先从左侧添加一位玩家，再调整外观。');return}
   d.staging.choose(actor.id);d.staging.openWardrobe(tab);
  };
  add('角色','导入玩家皮肤','user','布景 → 皮肤 · 玩家名或 PNG','用户名 名字 查询 导入皮肤 换肤 上传皮肤 皮肤包 skin id pifu 经典 细手臂 皮肤外层 头部外层 隐身',outfit('skin'));
  add('角色','我的角色','user','查看保存在本机的角色搭配','保存角色 角色库 自定义角色 搭配 外观 人设 衣柜 closet','closet');
  add('角色','装备与手持物品','box','布景 → 装备','左右手 道具 护甲 盔甲 手持 装备 披风 鞘翅 附魔 armor item',outfit('gear'));
  add('角色','头部佩戴','box','布景 → 装备 · 试戴物品','头戴 头饰 帽子 南瓜头 雕刻南瓜 末地烛 独角兽 原版彩蛋 头颅 head hat end rod pumpkin',()=>{
   outfit('gear')();if(A.currentPlayer())A.run('head-picker');
  });
  add('角色','盔甲纹饰','paint','布景 → 纹饰 · 图案和材料','锻造 装饰 纹饰材质 trim wenshi',outfit('trim'));
  add('布景','定位选中对象','cursor','将视角移向当前选择 · F','查找玩家 看清 聚焦 找回 居中 跳转 focus',()=>d.staging.frame());
 }
 return list;
}
function launch(options={}){
 const scene=A.space;
 if(!A.s||scene?.loading||scene?.staging.busy()||!$('busy').hidden||document.querySelector('dialog[open]'))return;
 scene?.nav.release();
 const tools=shortcuts(scene),kinds={'all':'全部',...A.searchKinds};
 const mode=scene?'3D 布景':'2D 画布';
 const all=A.searchCatalog(scene,tools);
 const primary=Object.hasOwn(kinds,options.kind)?options.kind:'all';
 A.modal('全局搜索 · '+mode,`<div id="tool-search">
  <label class="tool-input">${icon('search')}<input type="search" spellcheck="false" autocomplete="off" id="tool-query" aria-label="搜索功能、对象和素材" maxlength="75" role="combobox" aria-autocomplete="list" aria-expanded="true" aria-controls="tool-list" placeholder="搜索素材、功能、图层… 支持拼音、首字母和英文 ID"><kbd>Esc</kbd></label>
  <div class="tool-layout">
   <nav class="tool-kind scroll" aria-label="搜索范围">${Object.entries(kinds).map(([id,name])=>`<button type="button" data-kind-filter="${id}"><span>${name}</span><small></small></button>`).join('')}</nav>
   <div class="tool-results">
    <div id="tool-groups" aria-label="功能分类">${['全部',...new Set(tools.map(x=>x.group))].map(g=>`<button type="button" data-tools="${g}">${g}</button>`).join('')}</div>
    <div class="tool-summary" role="status" aria-live="polite"></div>
    <div id="tool-list" role="listbox" aria-label="搜索结果" class="scroll"></div>
   </div>
  </div>
 </div>`,`<small class="tool-foot">↑ ↓ 选择　Enter 打开　Esc 返回</small><span class="fill"></span><div id="tool-extra"></div>`+btn('close','取消'),816);
 const root=$('tool-search'),input=$('tool-query'),list=$('tool-list'),groups=$('tool-groups'),tabs=root.querySelector('.tool-kind');
 const extra=$('tool-extra'),foot=document.querySelector('.tool-foot'),summary=root.querySelector('.tool-summary');
 let kind=primary,group='全部',results=[],active=-1,total=[],prev=null,first=-1,batch=0;
 const rowH=54;
 const row=(o,i)=>{
  const thumb=o.photo?`<img alt="" loading="lazy" src="${esc(o.photo)}">`:o.preview?A.thumb(...o.preview,82,74):icon(o.glyph);
  return `<div id="tool-${i}" role="option" data-command="${i}" data-result-kind="${o.kind}" data-result-id="${esc(o.id||'')}" aria-posinset="${i+1}" aria-setsize="${results.length}" aria-selected="${active===i}">
    <div class="tool-thumb">${thumb}</div><span><b class="cut">${esc(o.name)}</b><small class="cut">${esc(o.hint||'')}</small></span><small class="tool-bucket">${esc(o.group)}</small>
    ${o.equip?`<div class="tool-hands" aria-hidden="true"><small data-pick-hand="left">左手</small><small data-pick-hand="right">右手</small></div>`:''}<small class="tool-verb">${o.verb}</small>${icon('next')}</div>`;
 };
 function paint(force=false){
  const n=results.length;
  if(!n)return;
  // Keep the list bounded even when a texture pack has thousands of items.
  const start=Math.max(0,Math.floor(list.scrollTop/rowH)-6);
  if(start===first&&!force)return;
  first=start;
  const end=Math.min(n,first+Math.max(24,Math.ceil(list.clientHeight/rowH)+12));
  list.innerHTML=`<div role="presentation" style="height:${first*rowH}px"></div>`+
   results.slice(first,end).map((v,i)=>row(v,i+first)).join('')+`<div role="presentation" style="height:${(n-end)*rowH}px"></div>`;
  if(active>=first&&active<end)input.setAttribute('aria-activedescendant','tool-'+active);
  else input.removeAttribute('aria-activedescendant');
  clearTimeout(batch);batch=setTimeout(()=>{if(root.isConnected)A.previews(list)},65);
 }
 function actions(){
  const o=results[active];
  const hand=name=>`<button type="button" data-hold="${name}" title="放到「${esc(o.equip.name)}」的${name==='right'?'右':'左'}手">${name==='right'?'右':'左'}手持有</button>`;
  extra.innerHTML=(o?.solid?'<button type="button" data-hold="solid">添加立体模型</button>':'')+(o?.equip?hand('right')+hand('left'):'');
  foot.hidden=!!extra.firstChild;
 }
 function select(i){
  $('tool-'+active)?.setAttribute('aria-selected','false');
  active=i;
  if(!results[i]){input.removeAttribute('aria-activedescendant');actions();return}
  if(i*rowH<list.scrollTop)list.scrollTop=i*rowH;
  else if((i+1)*rowH>list.scrollTop+list.clientHeight)list.scrollTop=(i+1)*rowH-list.clientHeight;
  paint();
  $('tool-'+i)?.setAttribute('aria-selected','true');
  input.setAttribute('aria-activedescendant','tool-'+i);actions();
 }
 function refresh(){
  const query=input.value.trim();
  if(query!==prev){
   total=query?C.findEntries(all,query,x=>x.terms).concat(A.ideaHits(query)):all;
   prev=query;
  }
  const counts={};
  for(const x of total)counts[x.kind]=(counts[x.kind]||0)+1;
  if(!query)counts.ideas=C.ideaIndex.length;
  for(const b of tabs.children){
   const key=b.dataset.kindFilter;
   b.setAttribute('aria-pressed',String(key===kind));
   b.lastChild.textContent=key==='all'?'':counts[key]||'0';
  }
  groups.hidden=kind!=='commands'&&(kind!=='all'||!!query);
  for(const b of groups.children)b.setAttribute('aria-pressed',String(b.dataset.tools===group));
  results=kind==='all'?(query?total:total.filter(x=>x.kind==='commands')):
   kind==='ideas'&&!query?A.ideaHits(''):total.filter(x=>x.kind===kind);
  if(group!=='全部')results=results.filter(r=>r.group===group);
  const n=results.length;
  summary.textContent=!query&&kind==='all'?'常用功能 · 输入关键词搜索全部分类':
   n?`${kinds[kind]} · ${n.toLocaleString('zh-CN')} 项`:'没有匹配的结果';
  if(query&&!scene&&(kind==='all'||kind==='commands'&&group==='素材'))results=results.concat({
   name:'在素材库搜「'+query+'」',kind:'commands',group:'素材库',glyph:'search',verb:'浏览',hint:'大屏查看、收藏或导出单个素材',
   exec:()=>A.run('vault','query:'+query)
  });
  list.scrollTop=0;first=-1;active=-1;
  if(results.length)select(0);
  else{
   list.innerHTML=`<div class="tool-empty">${icon('search')}<p>试试更短的词或英文 ID</p><button type="button" data-reset-scope>${kind!=='all'&&total.length?'搜索全部分类':'清空搜索'}</button></div>`;
   select(-1);
  }
 }
 function choose(i,sub){
  const result=results[i];
  if(!result||A.space!==scene)return;
  const use=sub==='solid'?result.solid:sub&&result.equip?()=>A.prepareHand(sub,result.id):result.exec;
  A.close();
  try{Promise.resolve(use()).catch(A.warn)}catch(e){A.warn(e)}
 }
 tabs.onclick=e=>{
  const tab=e.target.closest('[data-kind-filter]');if(!tab)return;
  kind=tab.dataset.kindFilter;group='全部';refresh();input.focus();
 };
 groups.onclick=e=>{const g=e.target.dataset.tools;if(g){kind='commands';group=g;refresh();input.focus()}};
 list.onscroll=()=>paint();
 list.onclick=e=>{
  if(e.target.closest('[data-reset-scope]')){
   if(!total.length||kind==='all')input.value='';
   kind='all';group='全部';refresh();input.focus();return;
  }
  const r=e.target.closest('[data-command]');if(r)choose(+r.dataset.command,e.target.closest('[data-pick-hand]')?.dataset.pickHand);
 };
 extra.onclick=e=>{const sub=e.target.closest('[data-hold]')?.dataset.hold;if(sub)choose(active,sub)};
 input.oninput=e=>{if(!e.isComposing)refresh()};
 input.oncompositionend=refresh;
 input.onkeydown=e=>{
  if(e.isComposing||e.keyCode===229)return;
  if(e.key==='Escape'){e.preventDefault();e.stopPropagation();A.close();return}
  if(!results.length)return;
  if(e.key==='Enter'){e.preventDefault();if(!e.repeat)choose(active)}
  if(['ArrowUp','ArrowDown'].includes(e.key)){
   e.preventDefault();select((active+(e.key==='ArrowDown'?1:-1)+results.length)%results.length);
  }
 };
 input.value=options.query||'';
 A.disposePanel=()=>{clearTimeout(batch);list.onscroll=null};
 refresh();input.focus();
 if(primary!=='all')tabs.querySelector('[aria-pressed=true]')?.scrollIntoView({block:'nearest'});
}
A.findActions={'find-tool':launch};
document.addEventListener('keydown',e=>{
 if(e.isComposing||e.altKey||!(e.ctrlKey||e.metaKey)||e.key.toLowerCase()!=='k'||!A.s)return;
 if(document.querySelector('dialog[open]')&&!$('tool-search'))return;
 e.preventDefault();
 if(e.repeat)return;
 if($('tool-search'))A.close();
 else if(A.space||A.canOpenProject())A.run('find-tool');
},true);
})();
