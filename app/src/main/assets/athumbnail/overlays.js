/* Game UI graphics are built in editable layers, with the active resource
   pack supplying the pixels. No YouTube image is ever read by the renderer. */
(()=>{
'use strict';
const C=window.CoverStudio;
C.inventoryTypes={wealth:'钻石宝库',vault:'附魔宝库',duel:'对决背包',builder:'建筑材料',explore:'生存补给'};
const inventories={
 wealth:['netherite_sword','netherite_helmet','netherite_chestplate','netherite_leggings','netherite_boots','diamond_block','diamond_block','diamond_block','diamond_block',
  'gold_block','gold_block','gold_block','gold_block','mace','mace','mace','mace','gold_block',
  'nether_star','nether_star','nether_star','nether_star','nether_star','nether_star','nether_star','nether_star','nether_star',
  'ender_eye','ender_eye','ender_eye','ender_eye','golden_apple','golden_apple','golden_apple','golden_apple','ender_eye'],
 duel:['diamond_sword','diamond_axe','mace','ender_pearl','golden_apple','obsidian','end_crystal','trident','totem_of_undying'],
 builder:['stone','grass_block','oak_log','sand','glowstone','diamond_block','oak_planks','stone_bricks','obsidian'],
 explore:['netherite_sword','golden_apple','diamond','emerald','diamond_pickaxe','ender_pearl','lantern','oak_planks','compass_16']
};
// Six-row inventory. Repeating a partial row to the right keeps the
// item groups aligned when the user widens a panel beyond nine slots.
inventories.vault=[...inventories.wealth.slice(0,9),
 ...Array(5).fill('gold_block'),...Array(4).fill('mace'),
 ...Array(9).fill('nether_star'),...Array(4).fill('ender_pearl'),...Array(5).fill('golden_apple')];
inventories.vault.push(...inventories.vault.slice(0,18));
function icon(g,id,x,y,w,enchanted){
 const tile=C.handBlock('block/'+id);
 if(!tile){
  const img=C.tex('item/'+id)?.image;
  if(img){
   g.drawImage(img,x,y,w,w);
   if(enchanted){
    const mask=C.canvas(img.width,img.height),t=mask.getContext('2d');
    t.drawImage(img,0,0);t.globalCompositeOperation='source-in';
    if(enchanted==='vault'){
     const sheen=t.createLinearGradient(0,0,img.width,img.height);
     const gold=id==='golden_apple',star=id==='nether_star';
     sheen.addColorStop(0,gold?'#ff3a39a0':'#361463a1');
     sheen.addColorStop(.42,gold?'#ff5b7820':star?'#4831ed2a':'#711dd05a');
     sheen.addColorStop(.53,star||gold?'#fff3ff66':'#ecdeff3a');
     sheen.addColorStop(.69,gold?'#ff47062b':star?'#6658ff55':'#7030e481');
     sheen.addColorStop(1,gold?'#ff58f694':'#2004439a');
     t.fillStyle=sheen;
    }else t.fillStyle='#9342ff66';
    t.fillRect(0,0,mask.width,mask.height);g.drawImage(mask,x,y,w,w);
   }
  }
  return;
 }
 const image=C.inventoryIcons.icon('block/'+id);
 if(image)g.drawImage(image,x,y,w,w);
}
C.gameBlockIcon=icon;
function bag(d,bar,word){
 const cols=bar?9:d.cols||9,rows=bar?1:d.rows,scale=4;
 const tile=bar?20:18,head=bar?1:16,w=cols*tile+(bar?2:14),h=head+rows*tile+(bar?1:7);
 const c=C.canvas(w*scale,h*scale),g=c.getContext('2d');g.scale(scale,scale);g.imageSmoothingEnabled=false;
 const rect=(x,y,w,h,tone)=>{g.fillStyle=tone;g.fillRect(x,y,w,h)};
 function border(x,y,w,h,a,b){
  rect(x,y,w,1,a);rect(x,y,1,h,a);rect(x+1,y+h-1,w-1,1,b);rect(x+w-1,y+1,1,h-1,b);
 }
 if(bar){
  rect(0,0,w,h,'#080a0ec0');border(0,0,w,h,'#111111','#111111');
 }else{
  rect(0,0,w,h,'#c6c6c6');border(0,0,w,h,'#0f0f0f','#121212');
  for(let i=1;i<3;i++)border(i,i,w-2*i,h-2*i,'#fcfcfc','#565656');
  const name=word({...d,text:d.text||'Inventory',bg:0,shadow:false,color:'#292536',bracket:''});
  g.drawImage(name,8,5,Math.min(154,name.width/6),8);
 }
 const list=inventories[d.inventory]||inventories.wealth;
 const vault=d.inventory==='vault',grouped=vault||d.inventory==='wealth';
 const count=d.amount>1?word({...d,text:String(d.amount),bg:0,bracket:'',shadow:true,color:'#ffffff'}):null;
 for(let j=0;j<rows;j++)for(let i=0;i<cols;i++){
  const x=tile*i+(bar?1:7),y=head+j*tile,item=list[grouped?(j*9+i%9)%list.length:(j*cols+i)%list.length];
  if(!bar)rect(x,y,tile,tile,'#8b8b8b');
  border(x,y,tile,tile,bar?'#838283':'#383638',bar?'#656563':'#e7e7e7');
  if(bar)border(x+1,y+1,tile-2,tile-2,'#191a19','#181818');
  const gear=/(?:helmet|chestplate|leggings|boots|sword|_axe|pickaxe|mace|trident)$/.test(item);
  const enchanted=grouped&&(gear||vault&&(item==='golden_apple'||item==='nether_star'));
  icon(g,item,x+tile/2-8,y+tile/2-8,16,enchanted&&d.inventory);
  if(count&&!gear){
   const tw=count.width/6;
   g.drawImage(count,x+tile-tw,y+tile-8,tw,9);
  }
 }
 if(bar){
  const x=(d.slot-1)*20;border(x,0,22,22,'#f7f5ee','#cbcbc7');border(x+1,1,20,20,'#d2d1cf','#f6f6ff');
 }
 return c;
}
// The built-in Java entity atlas has two glass shells and a separate
// core. Use the same depth buffer as the player rig for a still frame.
C.crystalImage=(d,width,light=C.defaultLight)=>{
 if(!C.tex('entity/end_crystal/end_crystal'))return C.tex('item/end_crystal')?.image;
 const actor=Object.assign(C.blankActor(),{
  crystalOnly:true,unit:true,pose:'calm',yaw:d.crystalYaw??12,pitch:d.crystalPitch??9,
  crystalPhase:d.crystalPhase??26,exposure:d.exposure??114,perspective:0,rim:0
 });
 return C.actorRender(actor,C.clamp(width*3.4,240,3600),{...light,skipProjection:true}).img;
};
function frame(d){
 const c=C.canvas(852,546),g=c.getContext('2d');
 g.lineWidth=8;g.strokeStyle=d.color;g.shadowColor='#00000075';g.shadowOffsetY=8;g.lineJoin='round';
 g.setLineDash([32,19]);g.beginPath();
 for(const [x,y] of [[11,227],[424,10],[839,227],[424,444],[11,227],[11,301],[424,522],[839,301],[839,227]])g.lineTo(x,y);
 g.moveTo(424,444);g.lineTo(424,522);g.stroke();return c;
}
C.overlayAsset=(d,word)=>{
 switch(d.id){
  case 'inventory-grid':return bag(d,false,word);
  case 'held-bar':return bag(d,true,word);
  case 'island-frame':return frame(d);
  case 'red-mushroom':return C.tex('block/red_mushroom')?.image;
 }
};
})();
