(() => {
'use strict';
const C=window.CoverStudio;
function canvas(w,h=w){
 const c=document.createElement('canvas');c.width=Math.max(1,Math.round(w));c.height=Math.max(1,Math.round(h));
 // The context's first acquisition fixes its backing store. Mixing GPU
 // textures and software canvases can change alpha at the next draw,
 // even when a stamp and the saved project are byte-identical.
 c.getContext('2d',{willReadFrequently:true});
 return c;
}
C.canvas=canvas;
const rgb=s=>[1,3,5].map(i=>parseInt(s.slice(i,i+2),16));
const clamp=(x,a=0,b=1)=>Math.min(b,Math.max(a,x));
const hex=vs=>'#'+vs.map(ch=>Math.round(clamp(ch,0,255)).toString(16).padStart(2,'0')).join('');
const mix=(a,b,p)=>{const l=rgb(a),r=rgb(b);return hex(l.map((n,i)=>n*(1-p)+r[i]*p))};
const shade=(color,f)=>hex(rgb(color).map(v=>v*f));
C.clamp=clamp;C.rgb=rgb;C.mix=mix;C.shade=shade;
C.random=seed=>()=>{seed=(Math.imul(1664525,seed)+1013904223)>>>0;return seed/4294967296};
const textures=new Map(), raw=new Map();
C.images=raw;
function pixels(src,width=src.width,height=src.height){
 const s=canvas(width,height),ctx=s.getContext('2d',{willReadFrequently:true});
 ctx.imageSmoothingEnabled=false;ctx.drawImage(src,0,0,width,height);
 return {image:s,width:s.width,height:s.height,p:ctx.getImageData(0,0,s.width,s.height).data};
}
C.readPixels=pixels;
const swatches=new Map();
C.swatch=hex=>{
 if(!swatches.has(hex)){
  if(swatches.size>64)swatches.clear();
  const c=canvas(1),g=c.getContext('2d');g.fillStyle=hex;g.fillRect(0,0,1,1);
  swatches.set(hex,pixels(c));
 }
 return swatches.get(hex);
};
C.skinTexture=(key,slim)=>{
 const preset=C.presetSkin?.(key,slim);
 if(preset)return preset;
 const id='skin/'+key+(slim?'/s':'/c');
 if(textures.has(id))return textures.get(id);
 let t;
 if(raw.has(key)){
  const src=raw.get(key);
  t=pixels(src,Math.min(512,src.width),Math.min(512,src.width)*src.height/src.width);
  if(src.height*2===src.width){
   // Old-format skin exporters occasionally filled the entire hat layer solid.
   const m=t.width/64;
   let transparent=false;
   for(let y=0;y<16*m&&!transparent;y++)for(let x=32*m;x<t.width;x++)if(t.p[(y*t.width+x)*4+3]<128){transparent=true;break}
   if(!transparent)for(let y=0;y<16*m;y++)for(let x=32*m;x<t.width;x++)t.p[(y*t.width+x)*4+3]=0;
  }
 }else{
  // A missing online profile never gets a made-up texture.
  const fallback=C.presetSkin?.(slim?'alex':'steve',slim);
  if(!fallback)throw Error('请先准备好 Vanilla 皮肤');
  return fallback;
 }
 textures.set(id,t);return t;
};
const armWidths=new WeakMap();
C.detectSlim=src=>{
 if(armWidths.has(src))return armWidths.get(src);
 if(src.height!==src.width)return false;
 const t=pixels(src,64,64),empty=(x,y,w,h)=>{
  for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)if(t.p[(j*64+i)*4+3]>10)return false;
  return true;
 };
 const slim=empty(54,20,2,12)&&empty(46,52,2,12)&&empty(50,16,2,4)&&empty(42,48,2,4);
 armWidths.set(src,slim);return slim;
};
function sprite(key){
 const s=canvas(16),g=s.getContext('2d');
 const r=(x,y,w,h,color)=>{g.fillStyle=color;g.fillRect(x,y,w,h)};
 const navy='#142038',brown='#713226',amber='#ffbc24',shine='#fff7bc',aqua='#32e5ed',teal='#057ba5';
 const box=(x,y,w,h,edge,bg)=>{r(x,y,w,h,edge);r(x+1,y+1,w-2,h-2,bg)};
 const diamond=(col,edge)=>{
  for(let i=0;i<12;i++){
   const size=[3,5,6,7,7,7,6,5,4,3,2,1][i];
   r(8-size,i+2,size*2,1,edge);if(i===0||size===1)continue;
   r(9-size,i+2,size*2-2,1,col);r(8,i+2,size-1,1,shade(col,.69));
  }
  r(5,3,5,2,shine);r(3,5,3,2,shine);r(6,5,2,5,mix(col,shine,.5));r(12,6,2,2,mix(col,shine,.58));
 };
 const disc=(outer,inner)=>{
  for(let y=1;y<15;y++){
   let w=[3,5,6,7,7,7,7,7,7,7,7,6,5,3][y-1];
   r(8-w,y,w*2,1,outer);if(y>1&&y<14)r(9-w,y,w*2-2,1,inner);
  }
 };
 switch(key){
  case 'gem':diamond(aqua,navy);break;
  case 'beacon':diamond('#b37aff','#3c165f');r(7,6,2,6,'#fffaff');r(5,8,6,1,'#fffaff');break;
  case 'apple':disc(brown,amber);r(1,1,14,3,'#0000');g.clearRect(1,1,14,3);g.clearRect(1,4,2,2);g.clearRect(13,4,2,2);r(3,4,10,1,brown);r(7,2,2,4,brown);r(9,1,4,2,'#48c764');r(4,6,3,2,shine);r(3,7,2,3,shine);r(10,10,2,2,'#d5631a');break;
  case 'torch':box(6,5,4,11,brown,'#e3a251');r(5,3,6,4,'#ed5423');r(6,2,4,5,amber);r(7,0,2,6,shine);r(5,8,6,2,navy);break;
  case 'lantern':box(5,0,6,6,navy,'#6f758e');g.clearRect(6,1,4,3);box(4,3,8,3,navy,'#6e6c7e');box(2,5,12,10,navy,amber);r(4,7,8,5,shine);r(6,6,4,7,'#ffffff');r(2,10,12,1,brown);r(4,13,8,1,'#a06640');break;
  case 'map':case 'scroll':box(2,2,12,12,brown,'#ffe9a3');r(1,1,14,2,brown);r(1,13,14,2,brown);r(2,1,12,1,'#dc8633');r(2,13,12,1,'#dc8633');
   if(key==='map'){r(4,5,6,5,'#7bb370');r(5,8,8,3,'#539abd');r(5,7,7,1,'#ffe4ae');r(9,4,2,4,'#e2272d');r(8,5,4,2,'#e2272d')}
   else{r(5,5,6,1,brown);r(5,7,4,1,brown);r(8,9,3,3,'#f64142')}break;
  case 'book':box(2,1,12,14,navy,'#973748');r(3,2,2,11,brown);r(4,12,9,2,shine);r(7,4,5,4,amber);r(8,5,3,2,aqua);r(9,12,2,4,'#e52541');break;
  case 'compass':disc(navy,'#7b93ad');box(4,4,8,8,navy,'#252c3c');for(let i=0;i<8;i++)r(4+i,11-i,2,2,i>3?'#ff2c41':shine);r(7,7,2,2,amber);break;
  case 'flower':r(7,6,2,10,'#357c43');r(4,11,3,2,'#70d53d');r(9,12,3,2,'#49bc39');r(6,0,4,10,amber);r(3,3,10,4,amber);r(4,1,8,8,amber);r(6,3,4,4,brown);r(7,4,2,2,'#de672a');break;
  case 'flag':r(3,0,2,16,brown);r(5,1,9,8,'#ed3452');r(6,2,6,6,'#ff8c46');r(8,3,2,4,shine);r(7,4,4,2,shine);r(2,0,4,2,amber);break;
  case 'orb':disc('#281455','#7147ff');r(3,5,8,4,'#a767ff');r(4,4,4,2,'#ffbefc');r(1,8,14,1,'#47ffff');r(0,9,6,1,'#77ffe7');r(10,7,6,1,'#77ffe7');break;
  case 'box':r(0,0,16,16,brown);r(1,1,14,14,'#d4742a');r(1,2,14,2,'#f7ae51');r(0,5,16,2,brown);box(6,4,4,6,navy,'#ebffff');r(1,13,14,2,'#ac531c');break;
  default:{
   const bg=key==='cube'?'#9c5e42':key==='ice'?'#7eebff':'#9158d7',random=C.random(410);
   for(let y=0;y<16;y++)for(let x=0;x<16;x++)r(x,y,1,1,shade(key==='cube'&&y<4+random()*3?'#7aca3f':bg,.68+.56*random()));
   if(key!=='cube')for(let i=0;i<12;i++)r(i,11-i,1,1,'#ffffffa0');
  }
 }
 return pixels(s);
}
C.propTexture=key=>{
 const id='item/'+key;if(textures.has(id))return textures.get(id);
 const src=raw.get(key);
 let t;
 if(src){
  const n=Math.min(128,Math.max(src.width,src.height)),k=n/Math.max(src.width,src.height);
  t=pixels(src,Math.max(1,Math.round(src.width*k)),Math.max(1,Math.round(src.height*k)));
 }else t=sprite(key);
 textures.set(id,t);return t;
};
C.customTexture=key=>{
 if(!raw.has(key))return null;
 if(!textures.has(key))textures.set(key,pixels(raw.get(key)));
 return textures.get(key);
};
C.removeImage=key=>{raw.delete(key);for(const n of [key,'skin/'+key+'/s','skin/'+key+'/c','item/'+key])textures.delete(n)};
})();
