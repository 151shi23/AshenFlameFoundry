/* Back accessories share the player's body transform and depth buffer. */
(()=>{
'use strict';
const C=window.CoverStudio,A=C.app,{$,btn,note,card}=A;
let cached;
function jersey(a){
 const font=C.tex('font/ascii');
 const word=a.capeText.toUpperCase().replace(/[^A-Z0-9]/g,'').slice(0,2);
 const key=[a.capeColor,a.capeInk,word].join('/');
 if(cached?.key===key&&font===cached.font)return cached.image;
 // Work in the 64x32 atlas layout at 2x. Regular Java font glyphs
 // leave room for two digits, a gold top trim and a contrasting hem.
 const c=C.canvas(128,64),g=c.getContext('2d'),color=a.capeColor;
 g.fillStyle=C.shade(color,.65);g.fillRect(0,0,44,34);
 g.fillStyle=color;g.fillRect(2,2,20,32);
 g.fillStyle=C.shade(color,.77);g.fillRect(4,4,16,26);
 g.fillStyle=C.shade(color,.53);g.fillRect(9,4,6,26);
 g.fillStyle='#f5a019';g.fillRect(0,0,44,2);g.fillRect(0,32,44,2);
 g.fillStyle='#ffca28';g.fillRect(6,8,12,2);
 for(const x of [6,11,16])g.fillRect(x,5,2,3);
 if(font&&word){
  const d=font.width/16;
  for(const [i,ch] of [...word].entries()){
   const code=ch.charCodeAt(0),x=word.length===1?7:4+9*i;
   for(let r=0;r<7;r++)for(let col=0;col<6;col++){
    const u=Math.floor((code%16+(col+.5)/8)*d),v=Math.floor(((code>>4)+(r+.5)/8)*d);
    if(font.p[(u+v*font.width)*4+3]<128)continue;
    g.fillStyle=a.capeInk;
    const edge=n=>Math.round(n*1.4);
    g.fillRect(x+edge(col),13+r*2,edge(col+1)-edge(col),2);
   }
  }
 }
 cached={key,font,image:C.readPixels(c)};return cached.image;
}
C.capeTexture=a=>a.cape==='solid'?C.swatch(a.capeColor||'#822325'):a.cape==='number'?jersey(a):a.cape?.startsWith('file-')?C.customTexture(a.cape):C.vanilla.capes[a.cape]?.texture;
const title=id=>id==='none'?'无披风':id==='solid'?'纯色披风':id==='number'?'自定义号码':id.startsWith('file-')?'本机披风':C.vanilla.capes[id]?.name||'披风';
C.capeTitle=title;
const apply=id=>{
 const a=A.currentPlayer();if(!a)return;
 A.close();A.editPlayer(a,()=>{a.cape=id;if(id!=='none')a.elytra=false});
};
function open(){
 const a=A.currentPlayer();if(!a)return;
 const files=[...new Set((A.space?.draft||A.s).actors.map(q=>q.cape).filter(id=>id?.startsWith('file-')))];
 const ids=['none','solid','number',...files,...Object.keys(C.vanilla.capes)];
 A.modal('选择披风',
  note('预览显示人物背面。选好后可以调飘起角度和左右摆动。鞘翅展开时会收起披风。')+
  '<div class="cape-grid">'+ids.map(id=>card('wear-cape',id,'<canvas width="178" height="208"></canvas>',title(id),!a.elytra&&a.cape===id)).join('')+'</div>'+
  note('原版披风首次使用时从 Minecraft 资源服务器获取并缓存在本机。也可以导入自己的 64×32 PNG。'),
  btn('close','返回编辑')+btn('cape-file','导入披风 PNG','plus','','primary'),666);
 for(const tile of $('modal-body').querySelectorAll('.cape-grid button')){
  const id=tile.dataset.val,g=tile.querySelector('canvas').getContext('2d');
  const update=async()=>{
   tile.disabled=true;
   const info=tile.querySelector('span');
   info.textContent='加载中…';
   try{
    if(id!=='solid')await C.vanilla.loadCape(id);
    if(!tile.isConnected)return;
    const q={...C.blankActor('fitting','试穿',a.skin),outer:a.outer,slim:a.slim,pose:'calm',yaw:191,pitch:6,
     cape:id,capeText:a.capeText,capeInk:a.capeInk,capeColor:a.capeColor};
    C.actorThumb(g,q,244,{...C.defaultLight,skipProjection:true});
    info.textContent=title(id);tile.disabled=false;
   }catch{
    if(!tile.isConnected)return;
    info.textContent='点此重试';tile.disabled=false;
    tile.onclick=e=>{e.stopPropagation();tile.onclick=null;update()};
   }
  };
  update();
 }
}
A.capeActions={
 capes:open,
 'wear-cape':apply,
 'cape-file':()=>{
  const actor=A.currentPlayer();if(!actor)return;
  A.pick('image/png',async([file])=>{
   const id=await C.imageFile(file,'cape');
   if(actor!==A.currentPlayer()){C.discardImage(id);return}
   apply(id);
  });
 }
};
})();
