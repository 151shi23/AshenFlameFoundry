/* Layered display type. All mattes are constructed from paths or local
   system fonts. No source photographs, font downloads or WebGL needed. */
(()=>{
'use strict';
const C=window.CoverStudio;
C.depthRecipes={
 brick:['像素方砖','GREEN SCREEN','#ffffff','#f2f3f2','#161a22','#573957',3,9,4,0,55,0],
 foil:['熔金立体','5 YEARS','#fff339','#f58606','#3a160e','#7e3008',1,8,5,0,72,0],
 ruby:['赤红立体','CART','#ff352a','#bb0004','#420704','#8c0e10',1,8,5,0,75,0],
 prism:['棱镜白字','免费做MC封面','#ffffff','#f6f7fc','#1c1519','#817675',1,11,8,0,46,1.8],
 polar:['冰蓝霓光','TIER ONE','#ffffff','#54e9ff','#0b1748','#154ab2',2,14,15,-5,62,1],
 arcade:['紫晶切面','VICTORY','#fff4ff','#e079ff','#250a59','#8018e9',2,13,12,-5,62,0]
};
C.depthFonts={auto:'按字效自动选择',brick:'方砖像素 · 中英',heavy:'极粗黑体',yahei:'微软雅黑',hei:'黑体',impact:'Impact 紧凑',round:'幼圆',song:'宋体',kai:'楷体'};
C.titleRecipe=(style,text)=>{
 const [name,sample,color,bottom,edge,sideColor,border,depth,vanish,lean,drop,fringe]=C.depthRecipes[style];
 return {style,text:text||sample,color,bottom,edge,sideColor,border,depth,vanish,lean,drop,fringe,titleFont:'auto'};
};
// Seven-unit modular capitals. Rectangle runs within a row are joined
// into one contour to keep the outline clean at arbitrary output sizes.
const alphabet={
 A:'3e7f63637f6363',B:'7e7f637e637f7e',C:'3f7f6060607f3f',D:'7e7f6363637f7e',
 E:'7f7f607c607f7f',F:'7f7f607e606060',G:'3f7f606f637f3f',H:'6363637f7f6363',
 I:'7f7f1c1c1c7f7f',J:'1f1f0303637f3e',K:'63666c787c6663',L:'60606060607f7f',
 M:'63777f7f6b6363',N:'6373737b6f6763',O:'3e7f6363637f3e',P:'7e7f637f7e6060',
 Q:'3e7f63636f7e37',R:'7e7f637f7c6663',S:'3f7f607e037f7e',T:'7f7f1c1c1c1c1c',
 U:'63636363637f3e',V:'6363636336361c',W:'63636b7f7f7763',X:'6363361c366363',
 Y:'6363361c1c1c1c',Z:'7f7f061c307f7f','0':'3e7f6363637f3e','1':'1c3c1c1c1c7f7f',
 '2':'7e7f037f607f7f','3':'7e7f031e037f7e','4':'6363637f7f0303','5':'7f7f607e037f7e',
 '6':'3f7f607e637f3e','7':'7f7f03060c1818','8':'3e7f633e637f3e','9':'3e7f633f037f7e',
 '!':'1c1c1c1c001c1c','?':'3e7f631e180018','+':'0018187e181800','-':'00007e7e000000',
 '.':'00000000001c1c',':':'001c1c001c1c00','/':'0303060c183060','#':'36367f367f3636',' ':'00000000000000'
};
function glyphs(text){
 const chars=[...text.toUpperCase()];
 const p=new Path2D();let x=0;
 for(const ch of chars){
  if(ch===' '){x+=45;continue}
  if(!alphabet[ch]){
   const glyph=C.bitmapGlyph(ch);
   if(!glyph)return null;
   const {bits,rows}=glyph,cell=98/16;
   for(let y=0;y<16;y++){
    let from=-1;
    for(let i=0;i<=bits;i++){
     if(i<bits&&(rows[y]&(1<<(bits-1-i)))){if(from<0)from=i}
     else if(from>=0){
      p.rect(x+from*cell,y*cell,(i-from)*cell+1.6,cell+.85);from=-1;
     }
    }
   }
   x+=bits*cell+9;continue;
  }
  for(let y=0;y<7;y++){
   const row=parseInt(alphabet[ch].slice(y*2,y*2+2),16);
   let start=-1;
   for(let i=0;i<=7;i++){
    if(i<7&&row&(64>>i)){if(start<0)start=i}
    else if(start>=0){p.rect(x+start*13,y*14,(i-start)*13+.15,14.15);start=-1}
   }
  }
  x+=100;
 }
 return {p,w:Math.max(21,x-9),h:98};
}
const typeface={
 deng:'DengXian,"Microsoft YaHei",sans-serif',
 heavy:'"Arial Black","Microsoft YaHei",SimHei,sans-serif',
 impact:'Impact,"Arial Black","Microsoft YaHei",sans-serif',
 hei:'SimHei,"Microsoft YaHei",sans-serif',yahei:'"Microsoft YaHei",sans-serif',
 round:'YouYuan,"Microsoft YaHei",sans-serif',song:'SimSun,"Microsoft YaHei",serif',kai:'KaiTi,"Microsoft YaHei",serif'
};
function shape(d){
 const text=String(d.text||' ').slice(0,48);
 const material=C.titleMaterials?.[d.style];
 const face=d.titleFont&&d.titleFont!=='auto'?d.titleFont:material?.face||(d.style==='brick'?'brick':'heavy');
 const block=face==='brick'&&glyphs(text);
 if(block)return {...block,weight:0};
 const c=C.canvas(1),g=c.getContext('2d');
 const family=material?.font&&(!d.titleFont||d.titleFont==='auto')?'"Cover-'+material.font+'","Noto Sans SC","Microsoft YaHei",sans-serif':typeface[face]||typeface.heavy;
 const font=(material?.boldness||900)+' 124px '+family;g.font=font;
 const tracking=material?.tracking??(d.style==='prism'?3:1);
 if('letterSpacing' in g)g.letterSpacing=tracking+'px';
 const m=g.measureText(text);
 const weight=face==='heavy'||face==='brick'?(/[\u3400-\u9fff]/.test(text)?2:2.1):1.2;
 return {font,weight:material?.weight??weight,tracking,text,left:m.actualBoundingBoxLeft,top:m.actualBoundingBoxAscent,
  w:Math.max(18,m.actualBoundingBoxLeft+m.actualBoundingBoxRight),
  h:Math.max(20,m.actualBoundingBoxAscent+m.actualBoundingBoxDescent)};
}
const tint=(matte,colour)=>{
 const c=C.canvas(matte.width,matte.height),g=c.getContext('2d');
 g.drawImage(matte,0,0);g.globalCompositeOperation='source-in';g.fillStyle=colour;g.fillRect(0,0,c.width,c.height);return c;
};
C.depthTitle=(input,size)=>{
 const d={...C.titleRecipe(input.style),...input},v=shape(d);
 const m=C.titleMaterials?.[d.style],squeeze=m?.width||1;
 v.w*=squeeze;
 const b=d.border,z=d.depth,rgb=d.fringe,skew=d.lean*.01,pad=b+v.weight+Math.max(rgb*1.6,3)+4+
  (m?.glow?10:0)+(m?.rim?3:0)+Math.abs(m?.slip||0);
 const drop=d.drop/100,spread=drop*13;
 const w=v.w+2*(pad+spread)+Math.abs(skew)*v.h,h=v.h+2*(pad+spread)+z+drop*5;
 const k=Math.min(size/w,3584/h,Math.sqrt(6400000/(w*h)));
 const width=Math.max(2,Math.ceil(w*k)),height=Math.max(2,Math.ceil(h*k));
 const y=(pad+spread)*k,center=width*.5;
 function mask(stroke=0){
  const canvas=C.canvas(width,height),g=canvas.getContext('2d');
  g.translate(center-v.w*k/2-skew*v.h*k/2,y);g.transform(k*squeeze,0,skew*k,k,0,0);
  g.fillStyle=g.strokeStyle='#fff';g.lineJoin=v.p?'miter':'round';g.miterLimit=2;
  g.lineWidth=2*(v.weight+stroke);
  if(v.p){if(stroke>0)g.stroke(v.p);g.fill(v.p)}
  else{
   g.font=v.font;
   if('letterSpacing' in g)g.letterSpacing=v.tracking+'px';
   if(v.weight+stroke>0)g.strokeText(v.text,v.left,v.top);g.fillText(v.text,v.left,v.top);
  }
  return canvas;
 }
 const base=mask(),outer=b>0?mask(b):base,canvas=C.canvas(width,height),g=canvas.getContext('2d');
 const outline=tint(outer,d.edge),side=tint(base,d.sideColor);
 const draw=(src,t,offset=0)=>{
  const ratio=1-d.vanish*.01*t;
  g.drawImage(src,center*(1-ratio)+offset+(m?.slip||0)*k*t,z*k*t,width*ratio,height);
 };
 if(drop){
  g.save();g.shadowColor='rgba(0,0,0,'+Math.min(.98,drop*1.45)+')';g.shadowBlur=Math.max(1,spread*k);
  g.shadowOffsetY=drop*8*k;draw(outline,1);g.restore();
 }
 const steps=C.clamp(Math.ceil(Math.max(k*z,d.vanish*width*.005)),1,52);
 if(z){
  for(let n=steps;n>0;n--)draw(outline,n/steps);
  for(let n=steps;n>0;n--){
   g.globalAlpha=.7;draw(side,n/steps);g.globalAlpha=1;
  }
 }
 if(m?.glow){
  g.save();g.shadowColor=m.glow;g.shadowBlur=Math.max(1,k*12);
  draw(outer,0);draw(outer,0);g.restore();
 }
 if(m?.rim)draw(tint(mask(b+2.6),m.rim),0);
 if(rgb){
  const dx=Math.max(.5,k*rgb);
  draw(tint(outer,'#ff3049'),0,-dx);draw(tint(outer,'#00cfff'),0,dx);
 }
 draw(outline,0);
 const front=m?C.typeGradient(g,d,m,y,v.h*k,width):g.createLinearGradient(0,y,0,y+v.h*k);
 if(!m){
  front.addColorStop(0,d.color);
  if(d.style==='polar'||d.style==='arcade'){
   front.addColorStop(.47,C.mix(d.color,d.bottom,.25));front.addColorStop(.485,C.mix(d.color,d.bottom,.64));
   front.addColorStop(.98,d.bottom);front.addColorStop(1,d.color);
  }else{
   front.addColorStop(.32,C.mix(d.color,d.bottom,.18));front.addColorStop(1,d.bottom);
  }
 }
 const face=tint(base,front);
 g.drawImage(face,0,0);
 if(m?.pattern==='hollow'&&!v.p)draw(tint(mask(-v.weight),C.shade(d.edge,.52)),0);
 function lip(dy,col,opacity){
  const c=tint(base,col),ctx=c.getContext('2d');
  ctx.globalCompositeOperation='destination-out';ctx.drawImage(base,0,dy);
  g.globalAlpha=opacity;g.drawImage(c,0,0);g.globalAlpha=1;
 }
 if(!m||m.lip){
  lip(Math.max(.65,(m?.lip||1.5)*k),'#fff',.62);
  lip(-Math.max(.65,(m?.lip||1.35)*k),d.edge,.34);
 }
 if(d.aspect){
  const fitted=C.canvas(canvas.width,Math.max(2,Math.min(3584,Math.round(canvas.width/d.aspect))));
  const ctx=fitted.getContext('2d');ctx.imageSmoothingQuality='high';
  ctx.drawImage(canvas,0,0,fitted.width,fitted.height);return fitted;
 }
 return canvas;
};
})();
