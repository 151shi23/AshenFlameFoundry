/* 50 selections from the 1,275-source index. A reference ID always belongs
   to one video. Only the comparison action requests an external thumbnail. */
(()=>{
'use strict';
const C=window.CoverStudio;
const records=[
 ["F056","烈焰对小丑","FlameFrags","zvJ9Dr3Yp_k","FlameFrags VS ClownPierce","PVP 对决","橙红两侧背光，白斜线分割，双名牌顺着头部转向。"],
 ["SH006","冰火双刃","Sharpness","8xePiRSwVfo","I Fought Minecraft's Best PvP Player","PVP 对决","暖色与冷色角色相向，双道发光分隔线，名字在上沿。"],
 ["SH030","红蓝决斗","Sharpness","gfrSW7uHnHs","Sharpness vs Sponker","PVP 对决","红青色斜切，右侧的大盾和左侧的亮刃构成对角线。"],
 ["T016","风暴交锋","Flowtives","FqInsXm76gQ","Flowtives vs Swight","PVP 对决","琥珀与紫色云雾，白衣前景和黑衣对手错开，取消名牌。"],
 ["P001","两界交锋","Parrot","-YEo4K3UcRk","50,000 Player Minecraft War: Nether VS Overworld","PVP 对决","两位阵营首领在画面中央交锋，地面河道通向远处。"],
 ["T005","草地追击","Flowtives","7UAI3Q1Xkuw","Flowtives vs TheobaldTheBird","PVP 对决","右侧白衣背影占近景，左侧黑衣持盾，手中道具压低视线。"],
 ["T028","凌空一击","Flowtives","oi-aXA6H6Eg","Flowtives vs Airokun","PVP 对决","左侧近景背身冲刺，右侧腾空，山谷留在人物之间。"],
 ["T034","水晶攻防","Flowtives","gqw7hT-KQfg","I Fought Marlow, Minecraft's Biggest Cheater","PVP 对决","两人一前一后夹住水晶，底座和水晶可分别调整。"],
 ["T031","双人守擂","Flowtives","bTOlKAjAMVo","100 Players vs 2 Deadliest Players","PVP 对决","双人背影左右呼应，台阶前的钻甲人群仰望他们。"],
 ["MP011","双矛交锋","ManePear","GbzFzRid4Ik","Spear Master VS Spear Pro","PVP 对决","青金与紫金两身盔甲对峙，两支长矛在近景交叉。"],
 ["S001","炽焰要塞","Spoke","FZcTjE_PdBU","10,000 Minecraft Player War: END vs NETHER","军团阵列","红色高台左侧是黑衣背影，钻甲方阵中轴指向远处城门。"],
 ["F001","洞窟之门","FlameFrags","XbNyc7Azh7A","Protecting the Tomb of the Minecraft Mafia","军团阵列","左侧背影俯瞰紫色方阵，洞窟光束指向队列中线。"],
 ["W011","落日校场","Wemmbu","f_aRA-KcTQs","Unstable SMP: The LAW","军团阵列","四个人并排站在城墙上，夕阳和远处城门居中。"],
 ["F014","三人迎战","FlameFrags","41LpV4EqkoA","3 Minecraft Pros VS 1000 Hunters","军团阵列","中央三人背靠背，金色山谷两翼铺开钻甲队伍。"],
 ["F017","冰原独战","FlameFrags","YPWMMa4XxLs","2500 Players VS Minecraft Combat Master","军团阵列","暴风雪中一人举盾，冰台后军团向两侧山坡延伸。"],
 ["F027","空地追兵","FlameFrags","_cyb2yKhKt4","100 Players VS Minecraft Combat Master","军团阵列","左侧前景俯视，地面和空中两批追兵形成纵深。"],
 ["S003","两界冷战","Spoke","y5IdSoHdkgg","10,000 Players Simulate COLD WAR in Minecraft","军团阵列","浅色末地与红色下界平分场地，两位主角分立两端。"],
 ["S012","千人洞厅","Spoke","u21St-Q58GI","Searching For 1000 Players Who Went Missing","军团阵列","中央举灯的主角正对镜头，人群分成两侧看台。"],
 ["J007","王城之战","Jaden-MAN","R63r_wEnnSk","How I Won a Minecraft Civilization War","军团阵列","主角双持居中，暖色城堡和钻甲军团对称展开。"],
 ["T046","三人守线","Flowtives","jI2PXgY2c5I","I Gave Us OP Items to 3v200 (Ft. Feinberg & fruitberries)","军团阵列","三位队友在草坪并排，幻翼从钻甲军阵上空掠过，后方的乐魂载着乘员。"],
 ["P006","云端白城","Parrot","1EgS0othQe4","I Built Minecraft's Most Advanced Civilization","建筑探索","左侧草台上站立的绿衣人望向阳光下的白城。"],
 ["W034","极冰双峰","Wemmbu","8bvsM_u1Lh0","How I DESTROYED the Unstable SMP","建筑探索","紫甲人物举盾站在左前方，双峰和飞雪填充右侧。"],
 ["F003","赤光监牢","FlameFrags","8t8YBu7bdT0","Escaping Terminus: The Deadliest Minecraft Prison","建筑探索","左侧蓝红盔甲背影，手中光刃指向红色塔楼出口。"],
 ["W028","雾上金殿","Wemmbu","QhxnImk2GFQ","I Explored Beyond the Minecraft Void","建筑探索","狭窄草台边缘站着紫衣人，云中宫殿占画面右半。"],
 ["P010","树洞古堡","Parrot","O-ipuD6qy1Q","Searching for a Civilization that Doesn't Exist","建筑探索","左侧绿衣人提灯抬头，冷色巨树框住远处城堡。"],
 ["S005","异界王宫","Spoke","lA1ohDqw8XA","Exploring Minecraft's Forgotten Dimension","建筑探索","黑色背影衬托亮粉高塔，用前景光刃连接宫门。"],
 ["J006","钻石金字塔","Jaden-MAN","g3llOrMtAfM","I Became Rich on a Minecraft Civilization SMP","建筑探索","左边的紫甲角色双手捧方块，右边塔顶露出天际。"],
 ["P003","深渊监狱","Parrot","9-j9GWjyWpY","1000 Players Simulate End Prison in Minecraft","建筑探索","高角度俯视，左下角人物向右看向巨大紫色圆井。"],
 ["W007","失踪的朋友","Wemmbu","ZjO0dep5VjU","Searching For My Friend Who Went Missing","建筑探索","林中小人物居中，背后逆光，像素碎片向右飘散。"],
 ["W044","浮空之城","Wemmbu","haxHwlvEN5g","I Discovered a Minecraft Sky Civilization","建筑探索","草坡的人物靠右抬头，左上方金色浮城是视觉重心。"],
 ["F015","灰堡前庭","FlameFrags","F1awawd96H8","I Joined the Minecraft LAW","人物剧情","钻甲主角站中间，四位紫甲队友从后方跑出。"],
 ["F020","林间对峙","FlameFrags","Wcgk8gEV334","I Got Trained By a Minecraft Spear Master","人物剧情","一人站在草地，一人站在高一格的土坡，侧光穿过树叶。"],
 ["W025","巨浪海岸","Wemmbu","QlW3qCTCfK4","I Secretly Joined My Enemy's Minecraft Team","人物剧情","紫色背影在沙滩上观察高处队友，背景巨浪向右抬起。"],
 ["T024","樱林小队","Flowtives","NFbr6KXdY64","when a top ranked player joins your smp...","人物剧情","榜首名牌悬在中间人物上方，四个队友朝中间聚拢。"],
 ["J004","赤夜高台","Jaden-MAN","oGdemvXZQbE","I Became a Minecraft Villain","人物剧情","红色逆光从石柱背后升起，四个深色背影围观台上的人。"],
 ["J005","山谷之巅","Jaden-MAN","dj_t8waqV1E","I Became a Minecraft Hero","人物剧情","金色天空下的高台演讲，四名钻甲观众从下方仰望。"],
 ["T001","五色擂台","Flowtives","ke5k6EjAdrg","Minecraft's Best Players Simulate PvP Tournament","人物剧情","五位选手站在高台边缘，彩色纵向光束区分人物。"],
 ["F047","潜入隐身方阵","FlameFrags","A6GosR57xEE","I Secretly Joined Lifesteal's Deadliest Empire","人物剧情","Invisible Mafia · 同向排列的隐身队员中，Flame 穿青色胸甲回头看镜头。"],
 ["T007","最后的反击","Flowtives","Saxbu34HaFA","This Server Mocked Me, So I Got Revenge","人物剧情","前景人物朝右冲刺，三颗红心沿倒下的队员递减。"],
 ["TB002","冠军之座","TheobaldTheBird","RtC4Gkun7yM","Dominating Minecraft's Biggest PVP Tournament","人物剧情","中心高台和环形观众，右侧的排名与弯箭头突出获胜者。"],
 ["T012","二十颗心","Flowtives","uHXeKMLOtF8","I Got 20 Hearts on the Lifesteal SMP","挑战对比","两排红心藏在深色背景，中央钻甲角色举起道具。"],
 ["T085","第四场到第三十九场","Flowtives","fN6Io4_XRVQ","I Played 100 Games Of Hoplite, Here's What Happened (Part 5)","挑战对比","亮蓝与粉色斜分屏，顶部的场次和左下排名可以改写。"],
 ["T094","两局对比","Flowtives","TqB7WHtbNGA","I Played 100 Games Of Hoplite, Here's What Happened (Part 2)","挑战对比","白线分开草地和末地，两边的装备、场次和标题独立编辑。"],
 ["T074","不朽之心","Flowtives","0CaP8i6MWLQ","I Fought Minecraft's Immortal Demon","挑战对比","黑色背景上铺满红心，黑衣主角居中，大字压住下沿。"],
 ["S034","满仓财富","Spoke","KyLqZkfv3BU","I Bankrupted Minecraft's Richest Civilization","挑战对比","左侧黑衣角色举着方块，倾斜的背包格子占据右边。"],
 ["P048","仅剩一颗心","Parrot","S7jXoxla3Yw","I Survived Minecraft on 1 Heart","挑战对比","洞穴中手持道具，斜放的生命值只剩一格，右侧有威胁。"],
 ["J010","金心三叉戟","Jaden-MAN","RntfFsMVVgo","I Collected a God Trident","挑战对比","金心网格与深色地面，人物斜持带有光晕的道具。"],
 ["J028","幸运生命值","Jaden-MAN","l1ENOirZuVg","Minecraft, But There Are Custom LUCKY Hearts","挑战对比","放大的道具栏和问号爱心略微倾斜，红色箭头指向其中一格。"],
 ["MP032","满血挑战","ManePear","gpfUdiTcWw4","How I Got 20 Hearts..","挑战对比","蓝天衬托多排红心，黄色背影居中，白色标题贴近顶部。"],
 ["AC003","孤岛生存","aCookieGod","c5Ij6Dl5n84","I Survived 100 Days in EXPANDING BIOMES in Minecraft Hardcore","挑战对比","高空俯视小块地形，四角有向外的箭头，天数在右上。"]
];
C.references=records.map(([id,name,creator,videoId,title,group,reason])=>({
 id,name,creator,videoId,title,group,reason,
 url:'https://www.youtube.com/watch?v='+videoId,
 photo:'https://i.ytimg.com/vi/'+videoId+'/maxresdefault.jpg'
}));
C.originalHashes={
 F056:'60a6c88c27b11207f27af2a702d3c2555487c6c8d788b2d5263ddbcc9be201cc',
 SH006:'02b8f54caf4a52ce1fe016093161b583f1e93934feb307580390993407dd5cf3',
 SH030:'fe53edf6852f62299e0b889f62d71283c4cb6acc227e3d62aaa3ec6b26578af7',
 T016:'45fe69d5595d5fab809b365186312d406e2697fd526a3cf3113b55dbc8be06cf',
 P001:'fb21fd9082a8ac0459c32a96d98a8a683437d6d862b7dd71381f097a5982f1fe',
 T005:'36ed094b12a5e97a8077707b6ee3d251fc030bba694ffd5c07ad9269f006fabc',
 T028:'44deeabfe4b7a8331a968a8affb76e0059477b0d066645baf64ef6af2b92e415',
 T034:'dd38a14e56ec68544554edc603d253aff919817726e1ad39c7f01117a5c25078',
 T031:'fc81b09be53eebfdc6738c63f049588900ff8dee1ee88b4bee75fe80c9763168',
 MP011:'5fe4477eb6016a6b7e76d02daa916f5cd79d12963810cb6c91169588e314985d',
 S001:'b22d25d5413e420e522f1cb4b910bcf290cdb3deac411287bd04bc2381c35942',
 F001:'7d74d267c011548ba9a5bb8fef928ab0b58ae2bb1481ca8f6f75f77bd93e9530',
 W011:'c2114dc10f5aec47dc315f25dde5376aaec1f7b6e590cca5bd3dec473d27076d',
 F014:'b7257badd058ce2ab4b1895e85098eaedd0ec435a9c822841bc5e228b80ec816',
 F017:'6bd49742d493a219a38b2c87b354b87bc4a0dabc31aade2a55793257c6ff4f2f',
 F027:'1da364b374c120d890c4ff5dfb4b6ca3fb8c1b94045d1560b5bcbd2c60cb0c16',
 S003:'a5c59cfc280d101f80aa3ba48c03ad28f6c65396c91e858d080670bbe66fa773',
 S012:'81aad0b4e22634e2419e9ae04144c1523a3c371fa363fa8c95e2eca274e065ad',
 J007:'e5d386f543089c28662059c5a395dd2aff9ae8d75c605328b8193ad91135a6aa',
 T046:'9b2782ef1ff80ec7f075a67690e0169da5d63319df6e86b9f7e12933709c156e',
 P006:'0d17c5d7a745242fbcb5096b14c18402dda4ea5b867469fd73235629bad23946',
 W034:'66045c24c37aab4d6263b9bbc97b5a5a770145942da14da4d79c17c4cdc66922',
 F003:'52dd302685f7143b8b91fb8aeaedc759b55517065de8e73a7d66a5541b63ac76',
 W028:'1a147b02a254fd199458929e76537df00f600eef270f5dc2bad29635a89a7d28',
 P010:'443527929f9b04c7a142d9aae4d7257d3a6851061e75faedd014fd08c88fc70c',
 S005:'00119eecdb0612a4ca20a195b809c5522a20303380948408ebcaf2a785f98bb9',
 J006:'052f56d2bccc2dfeaa663f59743ab12390f3a2a15d7ca3765c060d85e3e69459',
 P003:'6000e3adcd38d38e4cbb758e4fd55da49ed093466b81ca2c8ca56323abfe1911',
 W007:'df857b03958e9f62e243b25f259b494b7fe0d314e61bd201e90afa248cade2e9',
 W044:'6dd834c0a7a58bac94cb2f4027d74f9ae001648dbbe8ed0ebfac9ee8eefd7be8',
 F015:'4c8663a26a064621833d00347e1c69c387c2d96c14b045e40e752253ecc73174',
 F020:'e652eb2782d75dd4302d64c1fce3099d43738951f3f3e1c8eca9b4eba35ff112',
 W025:'95be16d2818774524173b8ffbc1d5d8f93cb78924e8df05f0fa8f3e6e0a23045',
 T024:'25fdccb5284f0e1261eac9920e3c4d82c6006ade7ac3bc7d29190a562b00e98a',
 J004:'ca579ef4e6dd04bf9e1eb671a59ef29afd8265ec7f78bf4ef4b4438eaefcf2a6',
 J005:'0ea52b8ae1891cb3753517cee404e087a635a94b870487b4f4a7d4a2dc768aad',
 T001:'c42f1cfaf56d717e15db7ec51236de45c9a6639573cc1c07470814f513149fa7',
 F047:'db0062c4ecbc863cba8664d9d9ea4a301c20e3faf84aa8cb5fb7e0fe97e65118',
 T007:'a95c77b599880b1f4d66ea67dcd9002c76dd80adde0dbc146156b5e29282d648',
 TB002:'4166eb27973ba592a2d768c502c1b28700e814471c82c4081aee417dc20f4911',
 T012:'865b15278906ad18a52b5d580b10bf0d2e81cc47939e5ff79b07a5b51c62e7de',
 T085:'5ec5a97df481630df9a920bdd44494e5eb085901d810d593590c9cf5c60b9554',
 T094:'4851fff0ee0b6984882d614b3f43b8bd9824f14370d4c62554d2205114c4ca50',
 T074:'753a2dd7a55da4db7ac46f6bfa3d2ddff2756f491f5a2caecbc4ef0c073b8fea',
 S034:'a07a8f3ae203ba67cde1f7489f9cd47b682685e39078defc761d3d71b113ad08',
 P048:'c3cf52cb77326a31b6b993f72e386b69178f3ec8840204a1b5c774e816a7ac23',
 J010:'26073529cac964f73390e119ba6c000f57db564fcecf05f1b6ff97d756abaabd',
 J028:'2a86a78ad645e5e94df38265bf673fdb1ee2c68d8e5d04f6b012d538352b4517',
 MP032:'90235e4e6307b74eb0816a084a87b15d9bc4b7ddf1328b7cb71f61e7f4e0158b',
 AC003:'c894be645a4901c4bf64accb5f06f0ee0a5d85e8446934e56eb4a6aa72bbdfcc'
};
C.refIndex=Object.fromEntries(C.references.map(d=>[d.id,d]));
C.templateGroups=[...new Set(C.references.map(d=>d.group))];
const fixed=[
 {"ref":"F001","name":"洞窟之门","group":"人海阵列","area":"左下石台","hint":"主角站在左下石台，右侧白门前留出队列通道。","stands":[[265,694,535,119]],"floor":[[0,529],[512,605],[380,720],[0,720]],"width":1672,"height":941,"light":"#fff9ef","army":[901,187,633,247]},
 {"ref":"F020","name":"林间对峙","group":"双人互动","area":"双层草台","hint":"左边站在草地上，右边站高一格。两人面对面，留出林间光束。","stands":[[403,636,484,128],[839,445,372,343]],"floor":[[0,596],[520,589],[945,618],[1280,632],[1280,720],[494,677],[0,639]],"upper":[[564,439],[975,439],[975,446],[564,446]],"width":1672,"height":941,"light":"#fff4ac","army":null},
 {"ref":"P006","name":"云端白城","group":"人物与场景","area":"左下草坡","hint":"脚落在左下草坡，侧身望向主塔。正中留空，让天桥延伸到右侧。","stands":[[222,693,545,113]],"floor":[[0,587],[519,643],[399,720],[0,720]],"width":1672,"height":941,"light":"#dcf6ff","army":null},
 {"ref":"T024","name":"樱林小队","group":"小队群像","area":"五人草地","hint":"主角居中，队友分两层站。树下留出头顶空间，可以挂上排名。","stands":[[682,704,541,336],[465,640,465,19],[934,627,434,358],[131,679,517,49],[1136,681,504,334]],"floor":[[0,567],[1280,567],[1280,720],[0,720]],"width":1672,"height":941,"light":"#fff4f1","army":null},
 {"ref":"S001","name":"炽焰要塞","group":"人海阵列","area":"左下岩阶","hint":"左侧岩阶看向右上方的城门，暗红色的平地适合放青色队列。","stands":[[259,678,560,125]],"floor":[[0,448],[519,606],[390,720],[0,720]],"width":1672,"height":941,"light":"#ffb276","army":[852,181,642,210]},
 {"ref":"J005","name":"山谷之巅","group":"小队群像","area":"仰视石柱","hint":"主角站在石柱顶，脚尖由石柱前沿遮住。前排人物可裁成半身。","stands":[[635,354,264,342]],"floor":[[466,379],[544,333],[743,374],[743,396],[465,396]],"clip":[[466,379],[544,333],[743,374],[752,720],[457,720]],"width":1672,"height":941,"light":"#ffdf92","army":null},
 {"ref":"W025","name":"巨浪海岸","group":"双人互动","area":"沙滩与草台","hint":"近处站在左下沙地，远处站在草方块上。把画面右侧留给浪头。","stands":[[412,637,445,144],[827,415,352,345]],"floor":[[0,575],[640,589],[930,603],[930,632],[670,653],[562,707],[0,689]],"upper":[[564,413],[975,413],[975,415],[564,415]],"width":1672,"height":941,"light":"#fff6d8","army":null},
 {"ref":"F015","name":"灰堡前庭","group":"小队群像","area":"宽幅石坪","hint":"主角放前排，队友错开站在两侧，城堡门洞在身后。","stands":[[647,636,471,342],[405,563,340,21],[889,558,342,337],[143,614,417,40],[1132,610,409,326]],"floor":[[0,517],[1280,517],[1280,720],[0,720]],"width":1672,"height":941,"light":"#d6e8ff","army":null},
 {"ref":"W034","name":"极冰双峰","group":"人物与场景","area":"左下雪面","hint":"左下白色雪面适合正面出场，右边的山峰保持完整。","stands":[[272,704,511,4]],"floor":[[0,635],[318,625],[492,670],[788,685],[876,720],[0,720]],"width":1672,"height":941,"light":"#c0edff","army":null},
 {"ref":"W011","name":"落日校场","group":"人海阵列","area":"四人看台","hint":"前排在石砖看台上一字排开，身后是两座塔。中间沙地可以放人群。","stands":[[433,708,458,155],[824,706,454,202],[154,683,448,146],[1135,679,466,207]],"floor":[[0,541],[1280,541],[1280,720],[0,720]],"width":1672,"height":941,"light":"#ffd399","army":[644,168,560,245]}
];
const entries=Object.entries({"F003":[210,695,523,116],"W028":[163,693,486,136],"P010":[269,690,490,116],"S005":[180,709,534,121],"J006":[327,707,586,20],"P003":[203,650,447,131],"W007":[638,602,294,15],"W044":[989,699,451,239],"F014":[640,684,586,2],"F017":[640,677,550,9],"F027":[246,700,545,121],"S003":[253,666,502,126],"S012":[643,684,557,8],"J007":[639,676,563,0],"T046":[635,679,555,0],"P001":[268,687,541,62],"T005":[905,700,542,215],"T028":[312,695,536,131],"T034":[301,668,505,127],"T031":[238,681,536,150],"MP011":[260,691,553,69],"T007":[764,663,554,5],"T085":[284,697,597,14],"T094":[302,695,588,11],"S034":[222,704,588,12],"P048":[417,695,542,18],"J028":[526,691,490,10],"AC003":[643,660,499,15]}).map(([ref,point])=>{
 const t=C.refIndex[ref];
 return {ref,name:t.name,group:t.group,area:t.creator+' · '+t.id,hint:t.reason,
  stands:[point],floor:[],width:1600,height:900};
});
const designs=Object.entries({"T001":"五色舞台","F047":"暗色石地","TB002":"草坪聚光","T012":"深色大厅","T074":"黑色幕布","MP032":"蓝天方云"}).map(([ref,name])=>({
 ref,name,group:'舞台',area:'平面与光效',hint:'可以单独移动人物、文字、爱心和不同的光效。',
 stands:[[640,664,510,11]],floor:[],width:1600,height:900
}));
C.referencePlates=[...fixed,...entries].map(p=>({...p,creator:C.refIndex[p.ref].creator,sourceId:p.ref}));
C.local.plates.unshift(...C.referencePlates,...designs);
})();
