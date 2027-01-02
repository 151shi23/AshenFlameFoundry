/* Split-screen composition is resolution independent. All operations use
   the same boundary for drawing, clipping and picking through transparency. */
(() => {
'use strict';
const C=window.CoverStudio;
C.defaultDuel=()=>({enabled:true,paintBackground:true,cross:'none',style:'burst',left:'#ff2911',right:'#a529ff',line:'#0c0713',width:17,center:50,angle:15,tint:87,sparks:62,haze:0});
// Keep the first divider in its original fields so a two-pane project has
// exactly its old appearance. Every extra divider has a colour on its left.
C.splitLimit=8;
C.splitLines=d=>[d,...(d.dividers||[])];
C.splitSides=d=>['left',...(d.dividers||[]).map((_,i)=>'pane'+(i+1)),'right'];
C.splitTone=(d,side)=>side==='left'||side==='right'?d[side]:d.dividers?.[+side.slice(4)-1]?.tone||d.left;
C.splitSideValid=(d,v)=>!v||v==='left'||v==='right'||!!d?.dividers?.length&&C.splitSides(d).includes(v);
C.sideBounds=(d,i,y=360)=>{
 const lines=C.splitLines(d);
 return [i?C.seamX(lines[i-1],y):0,i<lines.length?C.seamX(lines[i],y):1280];
};
// Stop neighbouring lines crossing at either end, even when angled in
// opposite directions. Dragging one line never moves the other lines.
C.moveSplit=(d,i,key,value)=>{
 const lines=C.splitLines(d),line=lines[i],multi=lines.length>1;
 if(!line)return;
 if(!multi){line[key]=C.clamp(value,key==='center'?20:-38,key==='center'?80:38);return}
 const previous=lines[i-1],next=lines[i+1],x=line.center*12.8,dy=360*Math.tan(line.angle*Math.PI/180);
 const room=y=>[previous?C.seamX(previous,y)+34:12,next?C.seamX(next,y)-34:1268];
 const [l,r]=room(0),[L,R]=room(720);
 if(key==='center'){
  const low=Math.max(4,Math.ceil(Math.max(l-dy,L+dy)/1.28)/10),high=Math.min(96,Math.floor(Math.min(r-dy,R+dy)/1.28)/10);
  if(low<=high)line.center=C.clamp(value,low,high);
 }else{
  const low=Math.max(-38,Math.ceil(Math.atan2(Math.max(l-x,x-R),360)*1800/Math.PI)/10);
  const high=Math.min(38,Math.floor(Math.atan2(Math.min(r-x,x-L),360)*1800/Math.PI)/10);
  if(low<=high)line.angle=C.clamp(value,low,high);
 }
};
C.spaceSplits=d=>{
 const lines=C.splitLines(d),n=lines.length+1;
 for(const [i,line] of lines.entries())line.center=Math.round(1000*(1+i)/n)/10;
 const angles=lines.map(l=>l.angle);
 for(const line of lines)line.angle=0;
 for(const [i,angle] of angles.entries())C.moveSplit(d,i,'angle',angle);
};
C.checkDuel=(d,check,range,color)=>{
 if(d.dividers!=null)check(Array.isArray(d.dividers)&&d.dividers.length<=C.splitLimit-2,'分隔线数量无效');
 if(d.cross!=null)check(d.cross==='none'||d.cross==='both'||!!d.cross&&C.splitSideValid(d,d.cross),'分屏遮挡参数无效');
 if(d.style!=null)check(Object.hasOwn(C.duelStyles,d.style),'分屏风格无效');
 if(d.haze!=null)check(range(d.haze,0,100),'分屏雾量无效');
 if(d.paintBackground!=null)check(typeof d.paintBackground==='boolean','分屏背景参数无效');
 check(typeof d.enabled==='boolean'&&[d.left,d.right,d.line].every(color),'请检查分屏颜色');
 for(const [k,l,h] of [['tint',0,100],['sparks',0,100]])check(range(d[k],l,h),'分屏参数超出范围');
 const multi=!!d.dividers?.length,lines=C.splitLines(d);
 for(const [i,line] of lines.entries()){
  check(line&&color(line.line)&&(!i||color(line.tone))&&range(line.width,0,45)&&range(line.angle,-38,38)&&range(line.center,multi?4:20,multi?96:80),'分隔线参数超出范围');
  if(multi)for(const y of [0,720]){
   const x=C.seamX(line,y);
   check(x>=0&&x<=1280&&(!i||x>C.seamX(lines[i-1],y)),'相邻分隔线不能交叉');
  }
 }
};
C.duelStyles={burst:'放射光束',embers:'熔焰与红雾',frost:'冰火风暴',storm:'闪电与赤霄',nebula:'金紫星云',glacier:'赤晶与冰川',hall:'赤焰殿堂'};
C.seamX=(d,y)=>d.center*12.8+(360-y)*Math.tan(d.angle*Math.PI/180);
C.laneAt=(d,x,y)=>{
 if(x<C.seamX(d,y))return 'left';
 for(let i=0;i<(d.dividers?.length||0);i++)if(x<C.seamX(d.dividers[i],y))return 'pane'+(i+1);
 return 'right';
};
C.clipLane=(g,d,side)=>{
 const i=C.splitSides(d).indexOf(side);if(i<0)return;
 const [l,r]=C.sideBounds(d,i,0),[L,R]=C.sideBounds(d,i,720);
 g.beginPath();g.moveTo(l,0);g.lineTo(r,0);g.lineTo(R,720);g.lineTo(L,720);g.closePath();g.clip();
};
C.laneLight=(d,side,l,a)=>{
 const blend=d.tint/100,tint=C.splitTone(d,side),src=C.lightFor(l,a);
 const color=C.rgb(tint);
 src.tint=src.tint.map((v,i)=>v+(color[i]-v)*.51*blend);
 src.fill=src.fill.map((v,i)=>v+(color[i]-v)*.72*blend);
 if(!src.point&&side==='right')src.dir[0]*=-1;
 return src;
};
function halo(g,x,y,r,color,opacity){
 const gradient=g.createRadialGradient(x,y,0,x,y,r);
 for(const [t,p] of [[0,1],[.31,.51],[.68,.115],[1,0]])gradient.addColorStop(t,color+Math.round(255*p*opacity).toString(16).padStart(2,'0'));
 g.fillStyle=gradient;g.fillRect(x-r,y-r,2*r,2*r);
}
function sparks(g,d,side,center,accent){
 const rnd=C.random(side==='left'?1891:804),tint=C.splitTone(d,side);
 g.globalCompositeOperation='lighter';
 for(let j=0;j<Math.floor(d.sparks*1.64);j++){
  const x=center+(rnd()-.5)*900,y=rnd()*726,r=2+rnd()**4*17,sign=side==='left'?-1:1;
  g.globalAlpha=.18+.72*rnd();g.fillStyle=j%4?accent:'#fffbfa';
  if(j%9===3){
   // Motion streaks follow each half, independent of camera angle.
   g.beginPath();g.moveTo(x,y);g.lineTo(x-sign*r*2.5,y+r*4.2);g.lineTo(x+r*.62,y);g.fill();
  }else{
   if(r>8)halo(g,x,y,r*3,tint,.46);
   g.fillStyle=j%3?tint:accent;
   g.fillRect(x-r/2,y-r/2,r,r);
   if(j%5===1){g.fillRect(x-r*.16,y-r*1.38,r*.32,r*2.76);g.fillRect(x-r*1.38,y-r*.16,r*2.76,r*.32)}
  }
 }
}
// Two seeded density fields, independent of tint, viewport and render scale.
// A reframe only moves the field. Changing the palette only remaps its pixels.
const clouds=[],atmospheres=new Map(),fieldW=442,fieldH=396;
function field(left){
 const index=left?1:0;
 if(clouds[index])return clouds[index];
 const rnd=C.random(left?73291:6512);
 const grid=Float32Array.from({length:128*128},()=>rnd()-.5);
 function noise(x,y){
  const u=Math.floor(x),v=Math.floor(y),a=(v&127)<<7,b=((v+1)&127)<<7,w=u&127,z=(u+1)&127;
  x-=u;y-=v;x*=x*(3-2*x);y*=y*(3-2*y);
  return (grid[a+w]*(1-x)+grid[a+z]*x)*(1-y)+(grid[b+w]*(1-x)+grid[b+z]*x)*y;
 }
 const pixels=new Float32Array(fieldW*fieldH*3);
 for(let j=0,i=0;j<fieldH;j++)for(let k=0;k<fieldW;k++){
  const x=k*4/fieldW,y=j*4/fieldH;
  const dx=noise(x+13,y-10)+.38*noise(x*3,y*3),dy=noise(x-15,y)+.42*noise(x*3+6,y*3);
  const u=x+dx*.38,v=y+dy*.35;
  const cloud=noise(u,v)+.55*noise(u*2.13,v*2.13)+.27*noise(u*4.39,v*4.39);
  const dust=.16*noise(u*9,v*9)+.108*noise(u*19,v*19)+.068*noise(u*39,v*39)+.05*(rnd()-.5);
  pixels[i++]=cloud+noise(x*.7,y*.8)*.35;
  pixels[i++]=dy+.53*noise(u*2.3,v*2.3)+.23*noise(x*5,y*5);
  pixels[i++]=dust;
 }
 return clouds[index]=pixels;
}
function palette(style,left,color){
 const c=C.rgb(color),mix=(a,b,t)=>a.map((v,i)=>v+(b[i]-v)*t),scale=t=>c.map(v=>v*t);
 const dark=mix(scale(.1),[9,4,15],.46),fire=left&&(style==='embers'||style==='nebula');
 const white=fire?[255,240,176]:left?[255,212,189]:[232,242,255];
 const ice=style==='storm'||style==='frost'||style==='glacier';
 const hot=fire?mix(scale(1.52),[254,174,8],.5):left?mix(scale(1.43),[255,51,45],.46):
  style==='embers'?mix(scale(1.62),[255,137,136],.59):ice?mix(scale(1.76),[71,215,255],.63):mix(scale(2.24),[253,182,214],.76);
 const mid=(style==='nebula'||style==='hall')&&!left?mix(scale(1.27),[58,72,159],.48):scale(1.03);
 const knots=[dark,scale(.34),mid,hot,white,[255,255,255]],lut=new Uint8ClampedArray(256*3);
 for(let i=0;i<256;i++){
  const p=i*5/256,j=Math.floor(p);
  lut.set(mix(knots[j],knots[j+1],p-j),i*3);
 }
 return lut;
}
function smoke(style,left,color){
 const id=style+'|'+left+'|'+color;
 if(atmospheres.has(id))return atmospheres.get(id);
 const src=C.canvas(fieldW,fieldH),ctx=src.getContext('2d'),im=ctx.createImageData(fieldW,fieldH);
 const pixels=field(left),ramp=palette(style,left,color);
 for(let j=0,k=0,p=0;j<fieldH;j++)for(let i=0;i<fieldW;i++){
  const x=left?i/fieldW:1-i/fieldW,y=j/fieldH;
  const cloud=pixels[k++],flow=pixels[k++],grit=pixels[k++];
  const vein=y+.26*flow+.13*cloud, h=.39-x*.38;
  let level;
  if(style==='embers'){
   if(left){
    const spark=1/(1+900*(vein-.88+x*.08)**2);
    level=.416-.28*y+.042*x+.071*cloud+grit*.51+.24*spark;
   }else{
    level=.29-.14*y+.166*cloud+.077*flow+grit*.73+(.26-x*.14)*Math.max(0,1-Math.abs(vein-.39)*2.6);
   }
  }else if(style==='frost'){
   const line=vein-.81+.48*x;
   level=(left?.11:.195)+.31*(1-y)+.139*cloud+.112*flow+grit*.69+
    .119/(1+90*line*line)+.123/(1+740*(line+.034)**2)-h*.19;
  }else if(style==='storm'){
   const shore=y+.05*flow,glow=Math.max(0,1-Math.abs(shore-.68)*6);
   level=left?.46+.088*cloud+grit*.44-.40*y*y+.104*x:.318+.073*cloud+.097*flow+grit*.34+.09*glow-.19*y*y+.155*x;
   if(!left&&shore>.71)level=.10+glow*.18+(1-x)*.14+grit;
  }else if(style==='glacier'){
   level=(left?.32:.44)+.17*cloud+.12*flow+.78*grit-.17*y+.05*x;
  }else if(style==='hall'){
   level=(left?.38:.28)+.118*cloud+.055*flow+grit*.63+(left?-.21*y:.05*y);
  }else{
   const band=vein-.12-x*.55,lane=1/(1+29*band*band);
   level=left?.119+.19*cloud+.15*flow+grit*.71+.148*lane+.061*(1-y)+x*.17:.056+.211*cloud+.11*flow+grit*.83+.247*lane+.19*(1-y)+x*.069;
  }
  const a=Math.max(0,Math.min(255,Math.floor(level*255)))*3;
  im.data[p++]=ramp[a];im.data[p++]=ramp[a+1];im.data[p++]=ramp[a+2];im.data[p++]=255;
 }
 ctx.putImageData(im,0,0);
 if(atmospheres.size===8)atmospheres.delete(atmospheres.keys().next().value);
 atmospheres.set(id,src);
 return src;
}
function lightning(g,rnd,x,y,toX,toY,ink,weight,fork=true){
 function bolt(ax,ay,bx,by,d){
  if(d<4){g.lineTo(bx,by);return}
  const t=.35+rnd()*.3,mx=ax+(bx-ax)*t+(rnd()-.5)*d*.64,my=ay+(by-ay)*t+(rnd()-.5)*d*.39;
  bolt(ax,ay,mx,my,d*.54);bolt(mx,my,bx,by,d*.54);
 }
 g.beginPath();g.moveTo(x,y);bolt(x,y,toX,toY,Math.hypot(toX-x,toY-y)*.25);
 for(const [w,c] of [[19,ink+'1c'],[8,ink+'40'],[3,ink],[1.4,'#ffffff']]){
  g.lineWidth=w*weight;g.strokeStyle=c;g.stroke();
 }
 if(fork)lightning(g,rnd,x,y,toX+(rnd()-.5)*330,toY*.62,ink,weight*.54,false);
}
// Geometry behind the combatants is anchored to the lane, not the canvas.
// Keep the centre open so small previews still separate the held items.
function arena(g,d,left,start,end){
 const frozen=d.style==='glacier',blue=frozen&&!left;
 const rnd=C.random(blue?704:949),color=blue?'#b4faff':left?'#ff693c':'#ddb7ec';
 g.save();g.translate(start,0);g.scale((end-start)/732,1);
 const wash=(y,h,top,bottom)=>{
  const ramp=g.createLinearGradient(0,y,0,y+h);
  ramp.addColorStop(0,top);ramp.addColorStop(1,bottom);g.fillStyle=ramp;g.fillRect(-2,y,736,h);
 };
 if(blue){
  // Translucent ice shelves behind the character.
  for(let i=0;i<14;i++){
   const x=i*59-60,y=75+374*rnd(),w=28+77*rnd();
   g.fillStyle=i%2?'#3168a68c':'#0043716e';g.fillRect(x,y,w,626-y);
   g.fillStyle='#b6faff92';g.fillRect(x,y,w,7);g.fillRect(x,y,3,615-y);
  }
  wash(88,539,'#00387100','#15acda9c');
 }else if(!frozen&&left){
  // Pillars and two lit lintels. Leave the area behind the name unobstructed.
  for(const x of [22,504]){
   g.fillStyle='#2d05169c';g.fillRect(x,0,121,592);
   g.fillStyle='#ff582775';g.fillRect(x+101,15,16,559);
   for(let i=0;i<6;i++){
    g.fillStyle='#5b091675';g.fillRect(x-21,65+i*96,161,26);
    g.fillStyle='#ffb3513f';g.fillRect(x-24,65+i*96,164,4);
   }
  }
  wash(147,52,'#5e0716c0','#ed341863');
  wash(324,17,'#44051292','#ff622044');
  wash(350,264,'#f9320a00','#fa3829b6');
 }
 if(!frozen||blue){
  const y=blue?566:580;
  wash(y,720-y,blue?'#61bbde':'#302038',blue?'#bcedff':'#110e1d');
  let row=y;
  for(let j=0;j<8;j++){
   const h=3.6*1.44**j,w=h*5.6;
   for(let x=-w*rnd();x<736;x+=w){
    g.fillStyle=color+Math.round(15+49*rnd()).toString(16).padStart(2,'0');
    g.fillRect(x,row,w-1,h*.85);
   }
   row+=h;
  }
  halo(g,350,y,437,color,.61);
 }
 if(blue){
  for(let i=0;i<9;i++){
   const x=i*96-35,y=547+136*rnd();
   g.beginPath();g.moveTo(x-111,720);g.lineTo(x,y);g.lineTo(x+101,720);
   g.fillStyle=i%2?'#afe9ff86':'#409ad989';g.fill();
   g.lineTo(x+7,720);g.lineTo(x,y);g.fillStyle='#2872c252';g.fill();
  }
 }
 g.restore();
}
function weather(g,d,side,mid,i){
 const {style}=d,left=side==='left',tint=C.splitTone(d,side);
 const [l,r]=C.sideBounds(d,i,0),[L,R]=C.sideBounds(d,i,720);
 const start=Math.max(0,Math.min(l,L)),end=Math.min(1280,Math.max(r,R));
 g.globalAlpha=Math.min(1,d.tint/65);
 g.imageSmoothingEnabled=true;
 g.drawImage(smoke(style,left,tint),start,0,end-start,720);
 if(style==='glacier'||style==='hall')arena(g,d,left,start,end);
 g.globalCompositeOperation='screen';g.lineJoin='round';
 const rnd=C.random(left?27471:8134),amount=d.tint*.01,amountSparks=d.sparks*.01;
 g.globalAlpha=amount*(style==='nebula'?.54:style==='storm'?.65:.77);
 halo(g,mid+(left?90:-90),279,342,tint,.85);
 halo(g,mid,604,394,tint,.37);
 if(style==='storm'&&!left){
  for(const sign of [-1,1])lightning(g,rnd,mid+sign*92,-11,mid+sign*326,297+rnd()*265,'#36bcff',.61);
  for(let j=0;j<46;j++){
   const x=start+rnd()*(end-start),y=495+226*rnd();
   g.fillStyle='#438aff66';g.fillRect(x,y,48*rnd()+7,rnd()*3);
  }
 }
 if(style==='frost'||style==='nebula'){
  const ink=style==='frost'?left?'#ff240d':'#41d8ff':left?'#ffc047':'#e073ff';
  g.save();
  // One broad strip and a few sharp streaks produce an atmospheric horizon.
  const y=left?564:512;
  const grad=g.createLinearGradient(0,y-93,0,y+120);
  grad.addColorStop(0,ink+'00');grad.addColorStop(.4,ink+'75');grad.addColorStop(1,ink+'00');
  g.fillStyle=grad;g.fillRect(start,y-93,end-start,213);
  for(let i=0;i<17;i++){
   const q=81+i*41+rnd()*28;
   g.strokeStyle=ink+'17';g.lineWidth=rnd()*5+.6;g.beginPath();g.moveTo(start,q+102);g.lineTo(end,q-111);g.stroke();
  }
  g.restore();
 }
 if(style==='embers'&&left){
  for(let i=0;i<5;i++){
   g.beginPath();g.moveTo(-47,610+rnd()*160);
   g.bezierCurveTo(137,745+rnd()*220,334,644+rnd()*45,702,563+82*rnd());
   g.strokeStyle='#ffac211f';g.lineWidth=2+19*rnd();g.stroke();
  }
 }
 const snow=(style==='frost'||style==='glacier')&&!left,space=style==='nebula',color=snow?'#8cf7ff':left?'#ffc450':space?'#edc1ff':'#ffbba4';
 for(let i=0;i<Math.round(d.sparks*(space?10:5.4));i++){
  const x=start+rnd()*(end-start),y=720*rnd(),r=.45+(rnd()**5)*(snow?5:space?2.5:2.7);
  g.globalAlpha=(.15+rnd()*.85)*Math.min(1,amountSparks*3);
  if(r>2.5)halo(g,x,y,r*6,color,.34);
  g.fillStyle=color;g.fillRect(x,y,r,r);
  if(space&&i%13===2){g.fillRect(x-r*2,y,r*5,r*.5);g.fillRect(x,y-r*2,r*.5,r*5)}
  if(!space&&!snow&&i%8===1){
   g.beginPath();g.moveTo(x,y);g.lineTo(x+r,y);g.lineTo(x+4*r,y-7*r);g.fill();
  }
 }
}
C.drawDuel=(g,d)=>{
 if(d.paintBackground===false)return;
 for(const [i,side] of C.splitSides(d).entries()){
  const left=side==='left',tint=C.splitTone(d,side),amount=d.tint/100;
  const [l,r]=C.sideBounds(d,i),mid=(l+r)*.5,bright=C.mix(tint,'#fff8ef',.54);
  g.save();C.clipLane(g,d,side);
  if(d.style&&d.style!=='burst'&&Object.hasOwn(C.duelStyles,d.style)){
   weather(g,d,side,mid,i);g.restore();continue;
  }
  g.globalAlpha=amount;g.globalCompositeOperation='color';g.fillStyle=tint;g.fillRect(0,0,1280,720);
  g.globalCompositeOperation='source-over';
  const fog=g.createRadialGradient(mid,328,34,mid,328,552);
  fog.addColorStop(0,bright+'cc');fog.addColorStop(.47,tint+'b0');fog.addColorStop(.75,C.shade(tint,.58)+'aa');fog.addColorStop(1,C.shade(tint,.18)+'fd');
  g.fillStyle=fog;g.fillRect(0,0,1280,720);
  g.globalCompositeOperation='screen';
  halo(g,mid+(left?115:-115),308,345,tint,.98);
  halo(g,mid+(left?-205:205),355,264,bright,.68);
  const rnd=C.random(757+Number(left));
  for(let i=0;i<48;i++){
   const a=rnd()*Math.PI*2,x=Math.cos(a),y=Math.sin(a),start=130+rnd()*240,r=4+rnd()**2*58;
   g.fillStyle=i%3?tint:bright;g.globalAlpha=amount*(.08+rnd()*.21);
   g.beginPath();g.moveTo(mid+x*start,320+y*start);
   g.lineTo(mid+x*725-y*r,320+y*725+x*r);g.lineTo(mid+x*725+y*r,320+y*725-x*r);g.fill();
  }
  sparks(g,d,side,mid,bright);g.restore();
 }
};
// Feather the bottom of a split portrait. Keep the fog below the nameplates
// and out of transparent exports / the user's own background.
C.duelHaze=(g,d)=>{
 if(!d.haze||d.paintBackground===false)return;
 const weight=d.haze/100;
 for(const [index,side] of C.splitSides(d).entries()){
  const left=side==='left',red=d.style==='embers',storm=d.style==='storm';
  const color=C.splitTone(d,side),ink=red&&left?C.mix(color,'#ffba22',.4):C.mix(color,'#270e28',storm?.62:.19);
  const level=red&&!left?1:storm&&left?.84:.47;
  const fade=g.createLinearGradient(0,733,0,448);
  fade.addColorStop(0,ink);fade.addColorStop(.41,ink+'ae');fade.addColorStop(.84,ink+'1a');fade.addColorStop(1,ink+'00');
  g.save();C.clipLane(g,d,side);g.globalAlpha=weight*level;g.fillStyle=fade;g.fillRect(0,448,1280,272);
  const rnd=C.random(623+Number(left));
  g.globalCompositeOperation='screen';
  if(red&&left){
   // Wind streaks cross the foreground haze, leaving faces and names clear.
   const accent=C.mix(color,'#ffe65e',.54);
   const band=g.createLinearGradient(0,0,680,0);
   band.addColorStop(0,accent+'42');band.addColorStop(.35,color+'05');
   band.addColorStop(.72,accent+'c7');band.addColorStop(1,color+'22');
   g.strokeStyle=band;
   for(let i=0;i<20;i++){
    const y=646+rnd()*92;
    g.globalAlpha=weight*(.13+.35*rnd());g.lineWidth=1+rnd()**3*17;
    g.beginPath();g.moveTo(-10,y-18);g.bezierCurveTo(214,y+19,390,y,653,y-89);g.stroke();
   }
  }
  g.globalAlpha=weight*(storm?.53:.84);
  for(let i=0;i<61;i++){
   const [l,rim]=C.sideBounds(d,index,665);
   const x=d.dividers?.length?l+rnd()*(rim-l):(left?0:640)+rnd()*640,y=649+110*rnd(),r=24+112*rnd();
   halo(g,x,y,r,color,.046+rnd()*.097);
  }
  g.restore();
 }
};
C.duelSeam=(g,d)=>{
 const sides=C.splitSides(d);
 for(const [i,line] of C.splitLines(d).entries())drawSeam(g,{...line,tint:d.tint,style:d.style,left:C.splitTone(d,sides[i]),right:C.splitTone(d,sides[i+1])});
};
function drawSeam(g,d){
 if(!d.width)return;
 g.save();g.lineWidth=d.width;g.strokeStyle=d.line;
 const seam=(width,tint,offset=0)=>{
  g.lineWidth=width;g.strokeStyle=tint;g.beginPath();g.moveTo(C.seamX(d,-32)+offset,-32);g.lineTo(C.seamX(d,752)+offset,752);g.stroke();
 };
 if(d.tint>0&&d.width>7){
  if(d.style==='frost'||d.style==='storm'||d.style==='nebula'){
   const spectrum=d.style==='frost'?['#ff564a','#5ceeff']:d.style==='storm'?['#eb1026','#216e9d']:['#ffd229','#821afa'];
   const edge=d.style==='storm'?.18:.25;
   seam(d.width*edge,spectrum[0],-d.width*.57);seam(d.width*edge,spectrum[1],d.width*.57);
  }
  g.shadowBlur=d.width*.81;g.shadowColor=d.left;seam(d.width*.85,d.left,-d.width*.35);
  g.shadowColor=d.right;seam(d.width*.85,d.right,d.width*.35);
  g.shadowColor='transparent';
 }
 seam(d.width,d.line);g.restore();
};
})();
