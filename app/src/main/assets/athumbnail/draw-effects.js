(() => {
'use strict';
const C=window.CoverStudio,{mix,shade,clamp}=C;
const TAU=Math.PI*2,ink='#141020',white='#ffffff',black='#050710';
function art(g,W,H,d,f,scale){
 const i=f.index,c=d.color||f.color,t=d.text??f.text??'',v=d.amount??f.amount??5;
 const half=W/2,h=H/2,rand=C.random(9407+153*i+f.family.charCodeAt(0)+(d.seed||0));
 const op=(amount,fn)=>{g.save();g.globalAlpha*=clamp(amount);fn();g.restore()};
 const tr=(x,y,angle,fn)=>{g.save();g.translate(x,y);g.rotate(angle);fn();g.restore()};
 const paint=(fill,line,w)=>{
  if(fill){g.fillStyle=fill;g.fill()}
  if(line&&w>0){g.strokeStyle=line;g.lineWidth=w;g.stroke()}
 };
 const rect=(x,y,w,h,fill)=>{g.fillStyle=fill;g.fillRect(x,y,w,h)};
 const box=(x,y,w,h,r,fill,stroke,l=1)=>{g.beginPath();g.roundRect(x,y,w,h,r);paint(fill,stroke,l)};
 const ellipse=(x,y,rx,ry,fill,stroke,l=1)=>{g.beginPath();g.ellipse(x,y,Math.abs(rx),Math.abs(ry),0,0,TAU);paint(fill,stroke,l)};
 const shape=(points,fill,line,w,close=true)=>{
  g.beginPath();g.moveTo(...points[0]);for(const p of points.slice(1))g.lineTo(...p);if(close)g.closePath();paint(fill,line,w);
 };
 const stroke=(points,line,w)=>shape(points,null,line,w,false);
 const grad=(x1,y1,x2,y2,...stops)=>{
  const a=g.createLinearGradient(x1,y1,x2,y2);
  stops.forEach((s,j)=>a.addColorStop(j/(stops.length-1),s));return a;
 };
 const glow=(x,y,rx,ry,col,alpha=1,core=false)=>{
  if(rx<=0||ry<=0)return;
  g.save();g.translate(x,y);g.scale(rx,ry);g.globalAlpha*=clamp(alpha);
  const rad=g.createRadialGradient(0,0,0,0,0,1);
  rad.addColorStop(0,core?white:col);rad.addColorStop(.15,col+'dc');rad.addColorStop(.46,col+'5a');rad.addColorStop(1,col+'00');
  rect(-1,-1,2,2,rad);g.restore();
 };
 const star=(x,y,r,count,ratio,fill,angle=-Math.PI/2,line=null,w=0)=>{
  const p=[];for(let j=0;j<count*2;j++){
   const a=angle+j*Math.PI/count,n=j%2?r*ratio:r;p.push([x+n*Math.cos(a),y+n*Math.sin(a)]);
  }
  shape(p,fill,line,w);
 };
 const heart=(x,y,size,col)=>{
  const sprite=C.tex?.(C.hudHeart+'full');
  if(sprite){g.save();g.imageSmoothingEnabled=false;g.drawImage(sprite.image,x-size/2,y-size/2,size,size);g.restore()}
  else star(x,y,size/2,4,.52,col);
 };
 // Local coordinates are shared by preview, export, and the colour
 // picker. A fixed seed keeps thin filaments stable at different scales.
 function vapour(hot){
  const w=clamp(Math.ceil(W*scale),126,864),rows=Math.round(w*H/W);
  const img=C.canvas(w,rows),ctx=img.getContext('2d'),pix=ctx.createImageData(w,rows);
  const seed=C.random(1881+(d.seed||0)),rgb=C.rgb(c);
  const grid=Float32Array.from({length:4096},()=>seed()*2-1);
  const at=(x,y)=>grid[(x&63)+((y&63)<<6)];
  const smooth=t=>t*t*(3-2*t);
  const lerp=(a,b,q)=>a+(b-a)*q;
  function n(x,y){
   const i=Math.floor(x),j=Math.floor(y),u=smooth(x-i),v=smooth(y-j);
   return lerp(lerp(at(i,j),at(i+1,j),u),lerp(at(i,j+1),at(i+1,j+1),u),v);
  }
  const ridge=x=>1/(1+x*x);
  for(let y=0,k=0;y<rows;y++){
   const v=2*(y+.5)/rows-1;
   for(let x=0;x<w;x++,k+=4){
    const t=(x+.5)/w,u=t*(hot?8:6);
    const rim=smooth(clamp(Math.min(t,1-t)*4.9))*smooth(clamp((1-Math.abs(v))*4));
    const a=n(u*1.5+14,v*2.7+8),b=n(u*2.2+31,v*2+16);
    const x1=u+.29*b+.23*Math.sin(v*6+u*2+a*1.25);
    const y1=v+.26*a+.13*Math.sin(u*5.8+b*1.9);
    const p=n(x1*1.5,y1*2+10)+.34*n(x1*3.7,y1*5.4+12)+.12*n(x1*9,y1*11);
    let light;
    if(hot){
     const f=v-.19+.12*a;
     const tongue=f+.18+.41*p+.09*b;
     light=clamp(f*3.6+.86+1.82*p)*clamp(1.58-3.7*f)+
      .43*ridge(10*tongue)+.35*ridge(f*9);
     light*=clamp((.6-v)*3.8);
    }else{
     const center=y1+p*.28;
     light=.58*ridge(5*center)+.58*ridge(16*center)+.36*ridge(12*(v-p*.46-.08))+
      .21*ridge(38*(y1+.33+.31*b));
    }
    const opaque=clamp(rim*light*(hot?.88:1.22));
    const core=clamp(light*(hot?.79:1.17)-.28);
    for(let i=0;i<3;i++)pix.data[k+i]=rgb[i]+core*(255-rgb[i]);
    pix.data[k+3]=opaque*255;
   }
  }
  ctx.putImageData(pix,0,0);
  g.drawImage(img,0,0,W,H);
 }
 function ribbon(){
  const hot=i===25,prism=i===26;
  const core=mix(c,white,.8);
  g.save();g.globalCompositeOperation='lighter';
  glow(half,h,488,h*.67,c,.42);glow(half,h,431,h*.25,c,.52,true);
  const curve=(j,n)=>{
   const offset=(j+.5)/n-.5,phase=rand()*TAU,drift=rand()*.75-.375;
   const D=hot?63:39,pts=[];
   for(let k=0;k<=D;k++){
    const u=k/D,x=u*1000,taper=Math.sin(u*Math.PI);
    const amp=(.36+Math.abs(offset))*(hot?.61:.29);
    const v=Math.sin(u*15+phase+drift)*.57+Math.sin(u*31+phase*1.7)*.28+Math.sin(u*48+phase)*.15;
    const rise=hot?Math.pow(Math.max(0,Math.sin(phase+u*21+v)),3)*(.72+.19*Math.sin(phase*5+u*17)):0;
    const y=h+(offset*(hot?.77:1.06)+Math.sin(phase*.3+u*8)*.12+(v*amp-rise)*taper+drift*u*.25)*h;
    pts.push([x,y]);
   }
   const opacity=.32+.61*rand();
   const path=new Path2D();path.moveTo(...pts[0]);
   for(let k=1;k<pts.length-1;k++){
    const p=pts[k],q=pts[k+1];path.quadraticCurveTo(p[0],p[1],(p[0]+q[0])*.5,(p[1]+q[1])*.5);
   }
   path.lineTo(...pts.at(-1));
   for(const [w,col,alpha] of [[38,c,.08],[20,c,.13],[10,c,.17],[4,core,.22],[1.7,white,.38]]){
    g.strokeStyle=grad(0,0,W,0,col+'00',col+'ba',col,col+'e1',col+'00');
    g.globalAlpha=alpha*opacity*.46;g.lineWidth=w;g.stroke(path);
   }
   g.globalAlpha=1;
  };
  if(!prism){
   vapour(hot);
   const n=hot?7:4;
   for(let j=0;j<n;j++)curve(j,n);
  }else{
   for(let j=0;j<46;j++){
    const x=90+rand()*820,y=h+(rand()-.5)*h*1.42,s=rand()*33+6;
    op(.16+rand()*.36,()=>tr(x,y,Math.PI*.25,()=>rect(-s/2,-s/2,s,s,grad(-s/2,0,s/2,0,c+'00',core,c+'20'))));
   }
  }
  for(let j=0;j<31;j++){
   const x=39+rand()*922,t=Math.sin(x/W*Math.PI),y=h+h*(rand()-.5)*1.77;
   const size=1.6+rand()**4*6;
   op(t*(.55+.45*rand()),()=>{glow(x,y,size*3,size*3,c,.37);rect(x-size*.5,y-size*.5,size,size,core)});
  }
  g.restore();
  const fade=grad(0,0,0,H,black+'00',black,black,black,black+'00');
  g.save();g.globalCompositeOperation='destination-in';rect(0,0,W,H,fade);g.restore();
 }
 function light(){
  if(i>=24)return ribbon();
  if(i===0||i===1||i===16||i===17){glow(half,h,half,h,c,1,i===1);if(i===1)glow(half,h,141,141,c,.98,true);
   if(i===16){ellipse(half,h,179,249,c+'5f');glow(half,h,283,453,c,.74)}
   if(i===17)for(let j=0;j<22;j++)glow(500+(rand()-.5)*593,h+(rand()-.5)*593,118,104,c,.23);
  }
  if([2,3,4,23].includes(i)){
   glow(half,h,half,h,c,.79,true);
   if(i!==4)for(let j=0;j<(i===2?8:4);j++){
    const a=j*TAU/(i===2?8:4);
    const size=j%2&&i===2?321:i===23?290:480;
    shape([[500+Math.sin(a)*28,h-Math.cos(a)*24],[500+Math.cos(a)*size,h+Math.sin(a)*size*H/W],[500-Math.sin(a)*28,h+Math.cos(a)*24]],i===3?white:c);
   }
   glow(half,h,498,i===4?22:27,c,1,true);glow(half,h,h*.22,h*.22,white,1);
   if(i===23)for(let n=0;n<15;n++){const a=rand()*TAU,r=210+rand()*189;star(500+Math.cos(a)*r,h+Math.sin(a)*r,rand()*48+7,4,.22,white)}
  }
  if([5,12,13,15].includes(i)){
   const count=i===5?1:i===15?9:i===13?2:3;
   for(let j=0;j<count;j++){
    const r=i===15?44+j*48:335+j*35;
    const color=mix(c,white,rand()*.49);
    g.shadowBlur=25*scale;g.shadowColor=c;
    ellipse(half,h,r,r,null,color,i===5?16:8-j*.4);
    g.shadowBlur=0;
    if(i===12||i===13)for(let q=0;q<110;q++){
     const a=rand()*TAU,rr=r+rand()*42-21;
     rect(half+Math.cos(a)*rr,h+Math.sin(a)*rr,rand()*8+3,rand()*9+3,color);
    }
   }
   glow(500,h,489,489,c,.48,i===15);
   if(i===15)glow(500,h,158,158,c,1,true);
  }
  if(i===6){for(let j=0;j<60;j++){
   const a=j*TAU/60+rand()*.045,m=.015+rand()*.077;
   const colors=g.createRadialGradient(500,h,0,500,h,492);colors.addColorStop(0,white);colors.addColorStop(.5,c+'58');colors.addColorStop(1,c+'00');
   shape([[500,h],[500+Math.cos(a-m)*499,h+Math.sin(a-m)*499],[500+Math.cos(a+m)*499,h+Math.sin(a+m)*499]],colors);
  }glow(half,h,490,h,c,.46,true)}
  if(i===7)for(let j=0;j<12;j++){
   const x=rand()*531+451,w=rand()*52+18;shape([[x,0],[x+w,0],[x-390+w*1.9,H],[x-390,H]],grad(x,0,x-390,H,c+'63',c+'00'));
  }
  if(i===8||i===9){
   const width=i===8?240:115;
   const a=grad(0,0,0,H,c+'14',c+'67',c+'1e');
   shape([[500-width,0],[500+width,0],[885,H*.86],[115,H*.86]],a);
   for(let j=0;j<42;j++){const dx=rand()-.5;stroke([[500+dx*width*2,0],[500+dx*717,H*.85]],c+'1a',rand()*14)}
   glow(half,h,417,h,c,.68);glow(half,H*.86,473,H*.12,c,.98,true);
   ellipse(half,H*.85,348,H*.065,null,c,6);
  }
  if(i===10||i===11||i===21){
   const y=i===21?H*.73:h,r=i===21?H*.27:h;
   glow(half,y,half,r,c,.98,i!==11);glow(half,y,466,r*.21,c,.91,true);
   if(i===11)ellipse(half,h,372,h*.46,null,c+'70',8);
  }
  if(i===14)for(let j=0;j<10;j++){
   const r=rand()*74+23,x=92+j*90,y=H*.75-j*21;
   glow(x,y,r,r,j%2?c:'#ff7e8b',.55);ellipse(x,y,r*.52,r*.52,null,c+'96',3);
  }
  if(i===18){glow(28,H*.6,603,476,c,.71);glow(977,6,503,396,'#ff6f52',.51)}
  if(i===19)for(let j=0;j<50;j++){
   let x=rand()*1000,w=rand()*51;rect(x,0,w,H,grad(0,0,0,rand()*H*.9+52,c+'50',c+'00'));
  }
  if(i===20){glow(0,h,389,h*1.6,c,.84);glow(1000,h,389,h*1.6,'#5befff',.82)}
  if(i===22){glow(500,h,490,h,c,.52);box(216,142,568,H-203,50,grad(0,0,0,H,c+'11',c+'e6',white),c,25);glow(500,H*.78,436,H*.22,c,.98,true)}
 }
 function minecraft(){
  const shapes=f.tiles.map(t=>C.tex('particle/'+t)).filter(Boolean).map(src=>{
   if(c.toLowerCase()==='#ffffff')return src.image;
   const tile=C.canvas(src.width,src.height),ctx=tile.getContext('2d');
   ctx.drawImage(src.image,0,0);ctx.globalCompositeOperation='multiply';ctx.fillStyle=c;
   ctx.fillRect(0,0,tile.width,tile.height);
   ctx.globalCompositeOperation='destination-in';ctx.drawImage(src.image,0,0);return tile;
  });
  if(!shapes.length)return;
  const count=clamp(Math.round(v),0,850),diameter=(d.particleSize??100)*.01;
  g.imageSmoothingEnabled=false;
  for(let j=0;j<count;j++){
   const theta=TAU*rand(),depth=rand(),r=rand();
   const s=clamp((18+51*depth*depth)*diameter,1,h*.91);
   let x,y;
   if(d.distribution==='ring'){
    const radius=.61+r*.33;
    x=half+Math.cos(theta)*radius*(half-s/2);y=h+Math.sin(theta)*radius*(h-s/2);
   }else if(d.distribution==='trail'){
    x=s/2+(W-s)*r;y=h+(rand()+rand()-1)*h*.38;
   }else{
    const radius=Math.sqrt(r);
    x=half+Math.cos(theta)*radius*(half-s/2);y=h+Math.sin(theta)*radius*(h-s/2);
   }
   const tile=shapes[Math.floor(rand()*shapes.length)];
   op(.39+.61*depth,()=>g.drawImage(tile,x-s/2,y-s/2,s,s));
  }
 }
 function dust(){
  if(i===24){
   const count=clamp(Math.round(v),0,420);
   for(let n=0;n<count;n++){
    const x=rand()*W,y=rand()*H,z=rand()**3,s=1.1+z*3.1;
    op(.32+rand()*.68,()=>tr(x,y,(rand()-.5)*.93,()=>{
     rect(-s*1.5,-s*.5,s*3,s,c);
     rect(-s*.5,-s*1.5,s,s,c);
     rect(-s*.5,s*.5,s,s,c);
    }));
   }
   return;
  }
  const count=[142,191,88,116,45,32,24,17,206,37,97,153,386,156,76,68,35,28,148,8,18,28,47,198][i];
  for(let n=0;n<count;n++){
   let x=rand()*W,y=rand()*H,k=rand(),s=2+16*k,opacity=.41+rand()*.58;
   const col=mix(c,white,rand()*.65);
   if(i===19){x=(n%2?W-1:0)+(n%2?-1:1)*(46+rand()*166);y=(n%4<2?0:H)+(n%4<2?1:-1)*(57+rand()*123);s=52+rand()*50}
   if(i===20){x=x*.78+111;y=y*.78+111}
   if(i===22)y=h+Math.sin((x-500)*.006)*53+rand()*48;
   if(i===23){x=W*(1-k**.55);y=h+(rand()-.5)*H*Math.max(.21,1-x/W);s=41*k+4}
   if(i===0||i===10)y=H*(1-k*k);
   op(opacity,()=>{
    if(i===0||i===1||i===3||i===8||i===10){
     const r=i===8?4*k+1:s*.41;glow(x,y,r*3,r*3,c,.56);ellipse(x,y,r*.52,r*.52,col);
     if(i===10||i===0)stroke([[x,y],[x+rand()*9,y-6-rand()*(i===10?35:7)]],col,rand()*3+1);
    }else if(i===6||i===20||i===19){glow(x,y,s*2,s*2,c,.4);star(x,y,i===6?s*1.9:i===19?s:s*4,4,.24,col)}
    else if(i===7){
     tr(x,y,rand()*TAU,()=>{const a=s*.61+4;stroke([[-a,1.8*a],[-1.4*a,-a],[a,-a],[a,a],[-.3*a,a],[-.3*a,0]],col,5)});
    }else if(i===9){const r=s*4;ellipse(x,y,r,r,c+'3e',c+'80',2);glow(x,y,r,r,c,.27)}
    else if(i===11||i===12){const a=i===12?48:24;stroke([[x,y],[x-a*.7,y+a]],grad(x,y,x-a*.7,y+a,c+'16',c+'ea'),i===12?1.75:1.21)}
    else if(i===13){ellipse(x,y,s*.33,s*.31,col);if(k>.76)glow(x,y,s,s,col,.68)}
    else if(i===14||i===15||i===18){tr(x,y,rand()*TAU,()=>{
     if(i===18)rect(-s/2,-2,s+4,5,n%3===0?c:n%3===1?'#ff6163':'#ffedd6');
     else shape([[-s,0],[-s*.3,-s*.42],[s,0],[s*.34,s*.45]],n%3===1?shade(c,.76):col);
    })}
    else if(i===16){const r=s+4;ellipse(x,y,r,r,c+'14',c,3);ellipse(x-r*.4,y-r*.4,r*.21,r*.21,white)}
    else if(i===17)heart(x,y,s*2,c);
    else if(i===22){glow(x,y,s*6,s*4,c,.36);rect(x,y,s*1.5,s,shade(c,.8))}
    else if(i===4||i===5||i===21){tr(x,y,rand()*TAU,()=>{
     const a=i===21?s*3:s*1.65;
     shape([[-a,0],[0,-a*.6],[a,0],[0,a*.59]],col);
     shape([[-a,0],[0,a*.59],[0,a*1.53],[-a,a]],shade(c,.65));
     shape([[a,0],[0,a*.59],[0,a*1.53],[a,a]],c);
    })}
    else rect(x,y,s,s,n%2?col:c);
   });
  }
 }

 function motion(){
  if(i<=5){
   for(let j=0;j<143;j++){
    let x=rand()*W,y=rand()*H,z=rand()>.5;
    if(i===0||i===1){
     if(rand()>.5)x=z?0:W;else y=z?0:H;
     const a=(i===1?.66:.34)+rand()*(i===1?.33:.63),ox=(x-500)*a+500,oy=(y-h)*a+h;
     if(i===1&&Math.abs(x-500)<280)continue;
     const r=rand()*7+1;shape([[x-r,y-r],[x+r,y+r],[ox,oy]],c+['67','a4','da','44'][j%4]);
    }else{
     if(i===5)x=z?0:W;else x=rand()*W;
     const w=rand()*313+34,u=i===4?86:rand()*7+3;
     const end= i===5?(z?x+w:x-w):x+w;
     const ty=y+(i===3?-w*.35:0);
     const co=i===4?'14':j%3===0?'44':'b0';shape([[x,y],[x,y+u],[end,ty]],grad(x,y,end,ty,c+co,c+'00'));
    }
   }
  }else if(i===6||i===7||i===8){
   if(i!==7)for(let n=0;n<(i===8?5:2);n++)ellipse(500,H*.65,415-n*53,82-n*12,null,c+(n%2?'88':'ec'),10-n);
   if(i===7)for(let n=0;n<36;n++){
    const x=rand()<.5?rand()*303+32:682+rand()*237,y=H*.64+rand()*106;
    glow(x,y,75,43,c,.57);rect(x,y,6+rand()*29,8+rand()*16,c+'98');
   }
   if(i!==8)for(let j=0;j<55;j++){
    const x=rand()*2-1;
    shape([[500+x*330,H*.68],[500+x*375,H*.68],[500+x*486,H*(.12+rand()*.57)]],i===6?c+'af':c+'70');
   }
   glow(500,H*.65,470,H*.24,c,.65,true);
  }else if(i===9||i===10){const p=[];for(let j=0;j<36;j++){
   const a=TAU*j/36,r=j%2?rand()*99+100:rand()*192+271;
   p.push([500+Math.cos(a)*r,h+Math.sin(a)*r]);
  }shape(p,c,i===10?ink:null,12);star(500,h,276,10,.26,white)}
  else if(i===11||i===12){
   for(let j=0;j<(i===12?2:1);j++){
    const q=j*88;g.beginPath();g.moveTo(42+q,H*.86);g.bezierCurveTo(252,104+q,767,18+q,956,110+q);g.bezierCurveTo(697,88+q,329,270+q,42+q,H*.86);
    paint(grad(132,H,814,119,c+'36',c,white,c+'0e'));
   }
  }else if(i===13||i===14){
   for(let j=0;j<24;j++){
    const y=rand()*H,x=rand()*540,k=i===13?rand()*106:rand()*35;
    shape([[x,y],[967,y-k],[951,y+k]],grad(x,y,967,y,c+'00',c+'73'));
   }
  }else if(i===15){
   const p=[];for(let j=0;j<240;j++){
    const a=j*.098;p.push([500+Math.sin(a)*(420-j*.9),H*.9-j*3.45]);
   }g.shadowColor=c;g.shadowBlur=24*scale;stroke(p,c,13);stroke(p,white,4);g.shadowBlur=0;
  }else if(i===16){
   for(let n=0;n<15;n++){
    const a=rand()*TAU;let p=[[500,h]];
    for(let j=0;j<10;j++)p.push([500+Math.cos(a)*j*47+rand()*38,h+Math.sin(a)*j*17+rand()*36]);
    stroke(p,c,rand()*13+2);
   }
  }else if(i===17){
   for(let j=0;j<4;j++){g.beginPath();g.arc(500,h,219+j%2*110,(j<2?0:Math.PI)-.65,(j<2?0:Math.PI)+.65);paint(null,c,45)}
  }else if(i===18)for(let j=0;j<3;j++)tr(500,H*.87,(j-1)*.78,()=>shape([[-37,0],[37,0],[97,-H*.74],[-82,-H*.72]],c,ink,21));
  else if(i===19){g.beginPath();g.setLineDash([34,24]);g.moveTo(62,H*.82);g.bezierCurveTo(368,0,563,0,932,H*.82);paint(null,c,22);g.setLineDash([]);ellipse(62,H*.82,39,39,c);ellipse(932,H*.82,39,39,c)}
 }
 function air(){
  if(i<=5){
   for(let n=0;n<150;n++){
    const x=i===4?(n%2?rand()*203:1000-rand()*203):rand()*1100-50;
    const y=i===4?rand()*H:H*[.59,.77,.47,.7,.5,.78][i]+(rand()-.5)*H*.19;
    const r=rand()*151+49;
    glow(x,y,r,i===2?r*.44:r*.68,mix(c,n%3===0?white:'#778698',rand()*.38),.09+rand()*.097);
   }
   // A fog patch is movable. Fade it at all four edges so its rectangular
   // texture boundary never becomes visible after repositioning or rotating.
   g.save();g.globalCompositeOperation='destination-in';
   for(const [x,y] of [[W,0],[0,H]]){
    const mask=g.createLinearGradient(0,0,x,y);
    mask.addColorStop(0,'#0000');mask.addColorStop(.14,'#000');mask.addColorStop(.86,'#000');mask.addColorStop(1,'#0000');
    rect(0,0,W,H,mask);
   }
   g.restore();
  }else if([6,7,11,12,13].includes(i)){
   g.save();g.translate(half,h);g.scale(half,h);
   const gr=g.createRadialGradient(0,0,i===11?.26:.54,0,0,i===11?1.03:1.39);
   gr.addColorStop(0,c+'00');gr.addColorStop(.55,c+(i===11?'92':i===12?'52':'46'));gr.addColorStop(1,c+'fa');rect(-1,-1,2,2,gr);g.restore();
   if(i===12||i===13)for(let j=0;j<62;j++){const x=rand()*W,y=rand()>.5?0:H;glow(x,y,rand()*72+10,rand()*104+19,c,.28)}
  }else if(i===8||i===9||i===10){
   const a=i===8?grad(0,0,0,H*.78,c+'ee',c+'00'):i===9?grad(0,H,0,H*.29,c+'f8',c+'00'):grad(0,h,720,h,c+'f3',c+'00');
   rect(0,0,W,H,a);
  }else if(i<=16){
   for(let j=0;j<167;j++){
    const a=rand()*TAU,x=i===16?500+Math.cos(a)*317:rand()*W,y=i===16?h+Math.sin(a)*307:i===15?H*.71:H*.945;
    const size=24+rand()**3*136;
    tr(x,y,i===16?a+Math.PI/2:(rand()-.5)*.6,()=>{
     glow(0,0,size*.61,size,c,.66,true);
     shape([[-size*.34,12],[size*.32,12],[size*.18,-size*.43],[size*.29,-size*.71],[0,-size],[-size*.17,-size*.46]],grad(0,0,0,-size,'#fff689dc',c+'93',c+'11'));
    });
   }
  }else if(i<21){
   const bolt=(x,y,X,Y,m)=>{
    const line=[[x,y]],steps=21;
    for(let n=1;n<=steps;n++){
     const s=n/steps,k=s===1?0:(rand()-.5)*m*6;
     const xx=x+(X-x)*s+(i===19?0:k),yy=y+(Y-y)*s+(i===19?k:0);
     line.push([xx,yy]);
     if(m>7&&n%5===0)bolt(xx,yy,xx+(rand()-.5)*374,yy+(i===19?-1:1)*rand()*191,m*.36);
    }
    g.shadowColor=c;g.shadowBlur=24*scale;stroke(line,c,m*1.65);g.shadowBlur=0;stroke(line,white,m*.54);
   };
   if(i===17)bolt(416,0,587,H,17);
   if(i===18){bolt(327,0,152,H*.88,12);bolt(681,0,808,H*.7,8)}
   if(i===19)bolt(33,h,963,h,12);
   if(i===20){glow(500,h,152,h*1.44,c,.91);bolt(609,0,391,H,17)}
  }else if(i===21){glow(500,h,497,h,c,.99);ellipse(500,h,297,h*.41,c+'83')}
  else if(i===22){for(let j=0;j<H;j+=12)for(let k=0;k<1000;k+=12)ellipse(k+j%24*.5,j,2.7,2.7,c)}
  else for(let j=0;j<H;j+=6)rect(0,j,1000,2,c);
 }
 function studio(){
  const pane=(left,shadeColor)=>{
   g.save();if(!left){g.translate(W,0);g.scale(-1,1)}
   const points=[[-18,99],[337,177],[341,370],[-18,491]];
   shape(points,grad(0,130,330,438,shadeColor+'26',shadeColor+'08','#07092c88'),shadeColor+'95',3);
   g.clip();
   for(let j=0;j<105;j++){
    const y=rand()*H,x=rand()*290;
    const f=rand()*.36+.03;
    stroke([[x,y],[x+(half-x)*f,y+(h-y)*f]],shadeColor+['2d','10','22','12'][j%4],rand()*5+1);
   }
   g.restore();
  };
  if(i===0){
   glow(230,210,380,380,c,.92,true);glow(720,470,620,280,c,.62);
   for(let k=0;k<166;k++){
    const x=rand()*W,y=rand()*H,s=rand()**3*5+.65;
    glow(x,y,s*4,s*4,c,.6);op(rand()*.75+.2,()=>rect(x,y,s,s,C.mix(c,white,.52)));
   }
  }else if(i===1){
   glow(321,275,238,393,c,.94,true);glow(789,274,264,421,'#3c89ff',.88,true);glow(509,15,450,190,'#ffd8d8',.88,true);
  }else if(i===2){
   pane(true,c);pane(false,'#9f66ff');
   glow(197,243,278,162,c,.8,true);glow(918,198,315,203,'#d03281',.55);
  }else if(i===3){
   for(let k=0;k<140;k++){
    const a=rand()*TAU,s=Math.cos(a),q=Math.sin(a),start=rand()*.48+.49,r=rand()*6+.35;
    op(.1+rand()*.7,()=>shape([[half+half*s*start,h+h*q*start],[half+s*918-q*r,h+q*522+s*r],[half+s*918+q*r,h+q*522-s*r]],c));
   }
  }else if(i===4){
   g.save();g.translate(half,h);g.scale(half,h);
   const v=g.createRadialGradient(0,0,.34,0,0,1.29);v.addColorStop(0,c+'00');v.addColorStop(.57,c+'52');v.addColorStop(1,c+'f8');rect(-1,-1,2,2,v);g.restore();
  }else if(i===5){
   glow(500,h,499,34,c,.89,true);glow(500,h,114,h,c,.86,true);glow(500,h,415,4,white,.94,true);
   for(let k=0;k<15;k++)glow(rand()*W,h+(rand()-.5)*22,19*rand()+3,11*rand()+2,c,.48,true);
  }else if(i===6){
   g.beginPath();g.moveTo(45,495);g.quadraticCurveTo(160,146,615,135);g.lineTo(582,34);g.lineTo(951,189);g.lineTo(620,404);g.lineTo(629,287);g.quadraticCurveTo(247,265,45,495);g.closePath();
   g.strokeStyle=ink;g.lineWidth=56;g.stroke();paint(grad(0,90,0,455,C.mix(c,white,.32),c,C.shade(c,.58)),white,24);
  }else{
   for(let x=0;x<3;x++)tr(267*x+59,0,0,()=>shape([[0,37],[187,37],[389,h],[187,H-37],[0,H-37],[170,h]],grad(0,28,0,H,white,c,C.shade(c,.74)),ink,26));
  }
 }
 g.lineJoin='round';g.lineCap='round';
 ({studio,glow:light,dust,motion,air,mc:minecraft})[f.family]();
}
const cache=new Map();let area=0;
C.effectImage=(layer,width=720)=>{
 const f=C.fxById[layer.id];if(!f)throw Error('素材不存在');
 const w=Math.max(40,Math.min(4096,Math.round(width),Math.floor(4096*f.ratio))),h=Math.round(w/f.ratio);
 const key=JSON.stringify([C.pack?.key,f.id,w,layer.text,layer.amount,layer.color,layer.particleSize,layer.distribution,layer.seed]);
 if(cache.has(key)){const a=cache.get(key);cache.delete(key);cache.set(key,a);return a}
 // Render gradients in the same CPU path as the compositor. Switching
 // canvas backends on first read can otherwise change a few alpha values
 // when a large aura is evicted and reconstructed during a project reload.
 const img=C.canvas(w,h),g=img.getContext('2d',{willReadFrequently:true});g.scale(w/1000,h*f.ratio/1000);
 art(g,1000,1000/f.ratio,layer,f,w/1000);
 while(cache.size&&(area+w*h>12000000||cache.size>=120)){const k=cache.keys().next().value,a=cache.get(k);area-=a.width*a.height;cache.delete(k)}
 if(w*h<=5600000){cache.set(key,img);area+=w*h}
 return img;
};
C.renderLayer=(g,layer,x,y,scale=1)=>{
 const asset=C.fxById[layer.id],img=asset?C.effectImage(layer,layer.width*scale):C.images.get(layer.file);
 if(!img)return;
 const w=layer.width,h=w/(asset?.ratio||img.width/img.height);
 g.save();g.globalAlpha=layer.opacity/100;
 if(asset?.family==='glow'&&asset.index>=24||asset?.family==='studio'&&[0,1,2,3,5].includes(asset.index))g.globalCompositeOperation='screen';
 g.translate(x,y);g.rotate(layer.angle*Math.PI/180);if(layer.flip||layer.flipY)g.scale(layer.flip?-1:1,layer.flipY?-1:1);
 g.imageSmoothingEnabled=!layer.pixel;
 g.drawImage(img,-w/2,-h/2,w,h);g.restore();
};
})();
