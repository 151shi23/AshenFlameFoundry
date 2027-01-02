/* Same block field for the bundled scenes and imported Java world regions.
   X points right, Y up, Z toward the horizon. Camera units are blocks. */
(() => {
'use strict';
const C=window.CoverStudio;
const mats={
 stone:'#777584',granite:'#a77465',diorite:'#ceccd1',marble:'#eae7e1',andesite:'#889098',slate:'#474956',brick:'#a74736',basalt:'#30303d',void:'#15141f',slab:'#999393',tuff:'#555d5e',
 grass:'#75ae46',pine:'#15534b',leaves:'#479437',willow:'#448e62',oak:'#80572e',plank:'#cd914c',wood:'#4f3427',dirt:'#775135',vine:'#718b2a',sand:'#ecc777',redstone:'#8d251f',
 water:'#368cca',snow:'#e1f7ff',ice:'#77d7fc',blue:'#2e459a',roof:'#1e6670',black:'#201d2b',lavender:'#8965b4',magenta:'#b047a8',red:'#c1383b',coral:'#f57867',pink:'#f9a3be',white:'#f2f2f2',yellow:'#f7c22f',blueice:'#4d8ad4',
 copper:'#cd6835',gold:'#ebaf32',amethyst:'#7546b4',purple:'#672692',nether:'#5a2534',magma:'#c13714',emerald:'#14a769',teal:'#10919a',lime:'#8fcd35',cyan:'#19c6df',quartz:'#f2ddc1',hay:'#ddb331',
 lamp:'#ffbf44',fire:'#fa6615',lava:'#fd5314',sun:'#fff5c9',light:'#ecfdff',gate:'#feffff',aqua:'#3deffc',magic:'#b657fa',rose:'#f62c5c',moss:'#486d35',cherry:'#e98aa8',glass:'#83cbd7',iron:'#b9bec6'
};
C.mats=mats;
C.volumeId=({ids,palette},key)=>{
  if(!key||key==='air')return 0;
  if(ids[key])return ids[key];
  const base=key.split('@')[0];
  const s=mats[base]||(/^#[\da-f]{6}$/i.test(key)?key:mats.stone);
  const emit=({lamp:1,fire:1,lava:1,magma:3,'mc:magma_block':3,'mc:magma':3,magic:1,light:1,sun:1,gate:2,aqua:1,rose:1})[base]||(/(?:lantern|_light|glowstone|lava|froglight|shroomlight|portal|fire)$/.test(base)?1:0);
  if(palette.length>=65535)return ids.stone||1;
  ids[key]=palette.length;palette.push([...C.rgb(s),emit]);return ids[key];
};
C.makeVolume=(width=224,depth=240,height=112)=>{
 if([width,depth,height].some(k=>!Number.isInteger(k)||k<1)||width*height*depth>30000000)throw Error('选定的区域过大');
 const ids=Object.create(null),palette=[[0,0,0,0]];
 const cells=new Uint16Array(width*height*depth);
 const data={width,height,depth,cells,palette,ids};
 const material=key=>C.volumeId(data,key);
 for(const m in mats)material(m);
 const offset=(x,y,z)=>x+width*(z+y*depth);
 const inBox=(x,y,z)=>x>=0&&y>=0&&z>=0&&x<width&&y<height&&z<depth;
 const get=(x,y,z)=>inBox(x,y,z)?cells[offset(x,y,z)]:0;
 const put=(x,y,z,k)=>{
  x=Math.floor(x);y=Math.floor(y);z=Math.floor(z);
  if(inBox(x,y,z))cells[offset(x,y,z)]=typeof k==='number'?k:material(k);
 };
 const box=(x,y,z,w,h,d,key)=>{
  const id=typeof key==='number'?key:material(key);
  const x1=Math.min(width,Math.floor(x+w)),y1=Math.min(height,Math.floor(y+h)),z1=Math.min(depth,Math.floor(z+d));
  x=Math.max(0,Math.floor(x));y=Math.max(0,Math.floor(y));z=Math.max(0,Math.floor(z));
  if(x>=x1||z>=z1||y>=y1)return;
  for(let j=y;j<y1;j++)for(let k=z;k<z1;k++)cells.fill(id,offset(x,j,k),offset(x1,j,k));
 };
 return {data,material,offset,get,put,box};
};
const makeSky=C.createSky,makeCloudTile=C.cloudTile,makeField=C.sunField,makeWater=C.createWater;
// Self contained so the same function can run in a worker on slower desktops.
function raycast(V,cam,w,h,lighting={},surface=null,left=0,span=w){
 const {width:X,depth:Z,height:Y,cells:B,palette:P,ids,tex=[]}=V;
 const stride=X*Z,clamp=(x,a=0,b=1)=>Math.min(b,Math.max(a,x));
 const [ox,oy,oz]=cam.pos,yaw=cam.yaw*Math.PI/180,pitch=cam.pitch*Math.PI/180;
 const ca=Math.cos(yaw),sa=Math.sin(yaw),st=Math.sin(pitch),ct=Math.cos(pitch);
 const [cx,cy]=cam.shift||[640,360],f=cam.f||775;
 const air=lighting.air||[215,231,255],sky=lighting.sky||[60,147,233],haze=lighting.haze??.36;
 const light=lighting.light||[1,.96,.9],ambient=lighting.base??.57,dir=lighting.sun||[-.53,.66,-.4];
 const cloud=lighting.cloud??true,night=lighting.night||false;
 const [sunX,sunY]=lighting.disc||[825,153],shadow=lighting.shadow??1,exposure=lighting.exposure??1;
 // In Java yaw zero looks south (+Z), with west (-X) on the right.
 const right=cam.java?-1:1;
 const sunForward=dir[0]*sa+dir[2]*ca,sunDepth=sunForward*ct-dir[1]*st;
 const roll=(cam.bank||0)*Math.PI/180,cr=Math.cos(roll),sr=Math.sin(roll);
 const sx0=right*f*(dir[0]*ca-dir[2]*sa)/sunDepth,sy0=f*(dir[1]*ct+sunForward*st)/sunDepth;
 const screenSunX=cx+sx0*cr+sy0*sr,screenSunY=cy-sy0*cr+sx0*sr;
 const [atX,atY]=lighting.focus||[900,192];
 const colors=new Uint8ClampedArray(span*h*4);
 const hash=(x,y,z)=>{
  let u=Math.imul(x,374761393)+Math.imul(y,668265263)+Math.imul(z,1732050807);
  u=Math.imul(u^(u>>>13),1274126177);return ((u^(u>>>16))>>>0)/4294967296;
 };
 const environment=lighting.atmosphere?makeSky(V,cam,{...lighting,air,sky,sun:dir},hash,makeCloudTile):null;
 const vanilla=lighting.style==='vanilla',skyLight=V.skyLight||V.estimatedSky;
 const water=V.water?makeWater(V,cam,lighting):null,levels=V.water?.levels;
 const skyAt=i=>((skyLight[i>>1]??255)>>((i&1)*4))&15;
 const blendLight=vanilla&&!lighting.quick&&lighting.smooth!==0;
 const inBounds=(x,y,z)=>x>=0&&x<X&&y>=0&&y<Y&&z>=0&&z<Z;
 const model=V.models||new Uint8Array(P.length);
 const transparent=V.transparent||new Uint8Array(P.length);
 const solid=id=>(model[id]===0||model[id]===5)&&!transparent[id];
 const hit=(x,y,z)=>inBounds(x,y,z)&&solid(B[x+z*X+y*stride])?B[x+z*X+y*stride]:0;
 // A conservative height bound for each 8x8 stack lets a sky ray skip
 // empty space. Entries are upper bounds, so caves and overhangs still use
 // exact per-block DDA once the ray approaches any solid surface.
 const wide=Math.ceil(X/8);
 if(V.canopy&&!V.cap){
  const cap=new Uint16Array(wide*Math.ceil(Z/8));
  let ceiling=0;
  for(let z=0;z<Z;z++)for(let x=0;x<X;x++){
   const n=(z>>3)*wide+(x>>3),value=V.canopy[z*X+x];
   if(value>cap[n])cap[n]=value;
   if(value>ceiling)ceiling=value;
  }
  V.cap=cap;V.ceiling=ceiling;
 }
 const cap=V.cap,ceiling=V.ceiling||Y;
 // Directional occlusion grid cached until the sun moves.
 const floor=lighting.quick&&V.canopy?Math.max(0,Math.min((oy|0)-24,Math.floor((V.floor||0)-4))):0;
 // Flying can change the quick-pass lower bound every frame. Keep the
 // computed layers and only fill additional depth when the camera descends.
 const shadowKey=dir.join('.'),reuse=V.sunMap&&V.sunKey===shadowKey;
 const field=lighting.packShadow!=null&&(shadow||lighting.shafts)?makeField(V,dir,lighting.packShadow,ceiling,lighting.quick):null;
 const scatter=field&&lighting.shafts>0&&sunDepth>0&&haze>0;
 if(scatter&&!surface)surface=new Float32Array(span*h);
 const indirect=lighting.ambientTint,torch=lighting.blockTint;
 if(!vanilla&&!field&&(!reuse||floor<V.sunFloor)){
  const a=V.sunMap||new Uint8Array(B.length),dx=dir[0]/Math.max(.15,dir[1]),dz=dir[2]/Math.max(.15,dir[1]);
  if(V.sunMap&&!reuse)a.fill(0);
  for(let y=reuse?Math.min(ceiling-2,V.sunFloor-1):ceiling-2;y>=floor;y--){
   const sx=Math.floor((y+1)*dx)-Math.floor(y*dx),sz=Math.floor((y+1)*dz)-Math.floor(y*dz);
   const next=stride+sz*X+sx;
   for(let z=Math.max(-sz,0);z<Math.min(Z,Z-sz);z++){
    const begin=y*stride+z*X;
    for(let j=begin+Math.max(-sx,0),end=begin+Math.min(X,X-sx);j<end;j++)a[j]=B[j+next]&&solid(B[j+next])?244:a[j+next]>2?a[j+next]-2:0;
   }
  }
  V.sunMap=a;V.sunKey=shadowKey;V.sunFloor=floor;
 }
 const plane=cam.extend===false?null:V.plane,far=lighting.far||Infinity;
 const sunMap=V.sunMap,oh=1280/w,ov=720/h,limit=X+Y+Z+6;
 // Estimate the pixel footprint in texels, including foreshortened faces.
 // Blend successive levels only when the surface is receding. Single rays
 // (support and sunlight probes) always test the original cutout.
 const tilePixel=new Float64Array(4),texelScale=w<=4?0:oh/f;
 const texel=(img,u,v,dist,incidence,glass)=>{
  let fine=img,coarse,amount=0;
  if(img.levels?.length&&texelScale>0){
   const size=dist*img.w*texelScale;
   if(size>.07){
    const footprint=size/Math.max(.12,Math.sqrt(Math.abs(incidence)));
    if(footprint>.53){
     const n=Math.min(img.levels.length,footprint<1.65?0:footprint<3.3?1:footprint<6.6?2:footprint<13.2?3:footprint<26.4?4:5);
     if(n)fine=img.levels[n-1];
     if(n<img.levels.length){
      amount=clamp((footprint/(1<<n)-(n?.825:.53))/(n?.825:1.12));
      coarse=img.levels[n];
      if(lighting.quick){if(amount>.48)fine=coarse;amount=0}
     }
    }
   }
  }
  const i=(clamp(v*fine.h|0,0,fine.h-1)*fine.w+clamp(u*fine.w|0,0,fine.w-1))*4;
  const p=fine.p;
  if(!amount){
   if(!glass&&p[i+3]<68)return false;
   tilePixel[0]=p[i];tilePixel[1]=p[i+1];tilePixel[2]=p[i+2];tilePixel[3]=p[i+3];
  }else{
   const j=(clamp(v*coarse.h|0,0,coarse.h-1)*coarse.w+clamp(u*coarse.w|0,0,coarse.w-1))*4;
   const q=coarse.p,alpha=p[i+3]*(1-amount)+q[j+3]*amount;
   if(!glass&&alpha<68)return false;
   const mix=alpha?q[j+3]*amount/alpha:0;
   tilePixel[0]=p[i]+(q[j]-p[i])*mix;
   tilePixel[1]=p[i+1]+(q[j+1]-p[i+1])*mix;
   tilePixel[2]=p[i+2]+(q[j+2]-p[i+2])*mix;
   tilePixel[3]=alpha;
  }
  return true;
 };
 for(let j=0;j<h;j++){
  const py=(j+.5)*ov,sy0=(cy-py)/f;
  for(let i=0;i<span;i++){
   const px=(left+i+.5)*oh,sx0=(px-cx)/f,up=sr*sx0+cr*sy0,rr=right*(cr*sx0-sr*sy0);
   const dy=-st+ct*up||1e-9,fz=ct+st*up,dx=sa*fz+ca*rr||1e-9,dz=ca*fz-sa*rr||1e-9;
   const k=(j*span+i)*4;
   const tx=(dx>0?0:X)-ox,ty=(dy>0?0:ceiling)-oy,tz=(dz>0?0:Z)-oz;
   const ux=tx/dx,uy=ty/dy,uz=tz/dz;
   let t=Math.max(0,ux,uy,uz)+1e-5;
   let x=Math.floor(ox+dx*t),y=Math.floor(oy+dy*t),z=Math.floor(oz+dz*t);
   const sx=dx>=0?1:-1,sy=dy>=0?1:-1,sz=dz>=0?1:-1;
   const vx=Math.abs(1/dx),vy=Math.abs(1/dy),vz=Math.abs(1/dz);
   let nx=(x+(sx===1?1:0)-ox)/dx,ny=(y+(sy===1?1:0)-oy)/dy,nz=(z+(sz===1?1:0)-oz)/dz;
   let id=0,axis=ux>=uy&&ux>=uz?0:uy>=uz?1:2,ptr=x+z*X+y*stride;
   let albedo=null,leaf=0;
   let transmission=1,glassR=0,glassG=0,glassB=0,prev=0;
   for(let steps=0;steps<limit&&t<=far&&x>=0&&y>=0&&z>=0&&x<X&&y<ceiling&&z<Z;steps++){
    if(cap){
     const roof=cap[(z>>3)*wide+(x>>3)];
     if(y>roof+1){
      const tx=nx+vx*(sx>0?7-(x&7):x&7),tz=nz+vz*(sz>0?7-(z&7):z&7);
      const ty=sy<0?ny+vy*(y-roof):Infinity;
      if(tx<ty&&tx<tz){t=tx;axis=0}
      else if(ty<tz){t=ty;axis=1}
      else{t=tz;axis=2}
      x=Math.floor(ox+dx*(t+1e-7));y=Math.floor(oy+dy*(t+1e-7));z=Math.floor(oz+dz*(t+1e-7));
      ptr=x+z*X+y*stride;
      nx=(x+(sx>0?1:0)-ox)/dx;ny=(y+(sy>0?1:0)-oy)/dy;nz=(z+(sz>0?1:0)-oz)/dz;
      continue;
     }
    }
    id=B[ptr];
    if(id){
     const sides=tex[id],shape=model[id],medium=transparent[id];
     const waterEntry=t,entryFace=axis;
     let visible=true,wet=false;
     if(shape>=3){
      // Intersect sub-boxes within this DDA cell. Choose the nearest
      // front face, leaving gaps for the ray to continue into the next cell.
      const list=V.geometry[id],end=Math.min(nx,ny,nz)+1e-6;
      let near=end,normal=0;
      const px=x-ox,py=y-oy,pz=z-oz;
      const regions=shape>=4?V.regions[id]:null;
      for(let b=0;b<list.length;b++){
       const m=regions&&V.transforms[id]?.[b];
       let a=px,c=py,e=pz,lx=dx,ly=dy,lz=dz;
       if(m){
        a=m[0]*px+m[1]*py+m[2]*pz-m[3];
        c=m[4]*px+m[5]*py+m[6]*pz-m[7];
        e=m[8]*px+m[9]*py+m[10]*pz-m[11];
        lx=m[0]*dx+m[1]*dy+m[2]*dz||1e-12;
        ly=m[4]*dx+m[5]*dy+m[6]*dz||1e-12;
        lz=m[8]*dx+m[9]*dy+m[10]*dz||1e-12;
       }
       const box=list[b],xa=(a+box[lx>0?0:3])/lx,xb=(a+box[lx>0?3:0])/lx;
       const ya=(c+box[ly>0?1:4])/ly,yb=(c+box[ly>0?4:1])/ly;
       const za=(e+box[lz>0?2:5])/lz,zb=(e+box[lz>0?5:2])/lz;
       const enter=Math.max(xa,ya,za);
       if(enter>=near||enter<t-2e-5||enter>Math.min(xb,yb,zb))continue;
       const n=enter===xa?0:enter===ya?1:2;
       if(regions){
        // Each cuboid face has its own rotated UV map. A texel in a
        // trapdoor window must leave the next cuboid or cell visible.
        const side=n===0?lx:n===1?ly:lz;
        const face=regions[b][n*2+(side>0?0:1)];if(!face)continue;
        const xx=lx*enter-a,yy=ly*enter-c,zz=lz*enter-e;
        const u=(face.ui===0?xx:face.ui===1?yy:zz)*face.us+face.uo;
        const v=(face.vi===0?xx:face.vi===1?yy:zz)*face.vs+face.vo;
        if(!texel(face.image,u,v,enter,side,medium))continue;
        albedo=tilePixel;
       }
       near=enter;normal=n;
      }
      visible=near<end;
      if(visible){t=near;axis=normal}
     }
     if(water&&levels[id]){
      const end=medium===4||!visible?Math.min(nx,ny,nz):t;
      const sample=water(x,y,z,ptr,levels[id],dx,dy,dz,waterEntry,end,prev===-1,entryFace);
      if(sample){
       const weight=sample[3]*transmission;
       glassR+=sample[0]*weight;glassG+=sample[1]*weight;glassB+=sample[2]*weight;
       transmission-=weight;wet=true;
      }
      if(medium===4)visible=false;
     }
     if(visible&&!sides&&!medium)break;
     if(shape===1||shape===2){
      // Test each two-sided sheet inside THIS cell and choose the first
      // opaque texel. A transparent texel can still reveal the other sheet
      // or the ground behind the stem. Ground petals are one horizontal quad.
      const pic=sides[0],end=Math.min(nx,ny,nz)+1e-7;
      let nearest=end;
      for(let q=0;q<(shape===2?1:2);q++){
       const d=shape===2?(y+.035-oy)/dy:q?(x+z+1-ox-oz)/(dx+dz):(x-z-ox+oz)/(dx-dz);
       if(!(d>=t-1e-5&&d<nearest))continue;
       const u=shape===2?ox+dx*d-x:(ox+dx*d-x-.5)*1.23+.5;
       const v=shape===2?oz+dz*d-z:1-(oy+dy*d-y);
       if(u<0||u>=1||v<0||v>=1)continue;
       if(!texel(pic,u,v,d,shape===2?dy:(q?dx+dz:dx-dz)*.707,0))continue;
       nearest=d;albedo=tilePixel;
      }
      if(nearest<end){leaf=shape;t=nearest;axis=1;break}
     }else if(visible&&sides){
     const img=sides[axis===1?(sy<0?1:2):0];
     let u=axis===0?oz+dz*t-z:ox+dx*t-x;
     const v=axis===1?(sy<0?oz+dz*t-z:1-(oz+dz*t-z)):1-(oy+dy*t-y);
     // On the north face of a Java block, screen right is -X.
     if(axis===0&&sx<0||axis===2&&sz>0)u=1-u;
     if(texel(img,u,v,t,axis===0?dx:axis===1?dy:dz,medium)){albedo=tilePixel;if(!medium)break}
     }
     if(visible&&medium&&albedo){
      // Accumulate glass and water front-to-back. The inner interface of
      // matching neighbours does not turn a window into an opaque wall.
      const a=albedo[3]/255;
      if(prev!==id||medium===4){
       if(medium<=2&&a>.96)break;
       const strength=medium===4?(prev===id?.17:.55):medium===3?.56:medium===2?clamp(a,.27,.89):a;
       const gain=(axis===1?1:axis===2?.9:.8)*(night?.48:1)*transmission*strength;
       glassR+=gain*albedo[0];glassG+=gain*albedo[1];glassB+=gain*albedo[2];
       transmission*=1-strength;
       if(transmission<.018)break;
      }
      prev=id;albedo=null;
     }else prev=wet?-1:0;
     id=0;
    }else prev=0;
    if(nx<ny&&nx<nz){axis=0;t=nx;nx+=vx;x+=sx;ptr+=sx}
    else if(ny<nz){axis=1;t=ny;ny+=vy;y+=sy;ptr+=sy*stride}
    else{axis=2;t=nz;nz+=vz;z+=sz;ptr+=sz*X}
   }
   if(plane&&dy<0&&oy>plane.height){
    const cross=(plane.height-oy)/dy;
    if(!id||cross<t-1e-4){
     const u=ox+dx*cross,v=oz+dz*cross;
     if(u<0||u>=X||v<0||v>=Z||!id){
      x=Math.floor(u);z=Math.floor(v);y=plane.height-1;axis=1;id=plane.id;t=cross;leaf=0;
      ptr=x+z*X+y*stride;
      const img=tex[id]?.[1];
      albedo=img&&texel(img,u-x,1-v+z,t,dy,0)?tilePixel:null;
     }
    }
   }
   if(t>far)id=0;
   // t is forward camera depth, not distance along a unit ray. Preserve
   // it only for a view that needs picking or character occlusion.
   if(surface)surface[k>>2]=id?t:0;
   if(!id&&lighting.transparentSky&&transmission===1)continue;
   let r,g,b,shine=0;
   if(id){
    const c=P[id],magma=c[3]===3,emit=magma?0:c[3],xx=ox+dx*t-x,yy=oy+dy*t-y,zz=oz+dz*t-z;
    const u=axis===0?zz:xx,v=axis===1?zz:yy;
    const ax=axis===0?-sx:0,ay=leaf?0:axis===1?-sy:0,az=axis===2?-sz:0,increment=ax+ay*stride+az*X;
    const direct=leaf?clamp(dir[1]*.8+.16):clamp(ax*dir[0]+ay*dir[1]+az*dir[2]);
    const outside=ptr+increment,inside=inBounds(x+ax,y+ay,z+az);
    let sm=field?field.sample(x+xx,y+yy,z+zz,axis,lighting.soft):!vanilla&&inside?sunMap[outside]/255:0;
    const un=u<.5?-1:1,vn=v<.5?-1:1;
    const ao1=axis===0?hit(x+ax,y,z+un):hit(x+un,y+ay,z+az);
    const ao2=axis===1?hit(x,y+ay,z+vn):hit(x+ax,y+vn,z+az);
    const du=Math.abs(u-.5),dv=Math.abs(v-.5);
    const ao=leaf?1:clamp(1-((ao1?du*.48:0)+(ao2?dv*.48:0))*(lighting.smooth??1),.24,1);
    if(!vanilla&&!field&&inside&&lighting.soft&&!lighting.quick&&x>0&&x<X-1&&y>0&&y<Y-1&&z>0&&z<Z-1){
     const a=outside+un*(axis===0?X:1),b=outside+vn*(axis===1?X:stride);
     sm+=(sunMap[a]/255-sm)*du*.82+(sunMap[b]/255-sm)*dv*.82;
    }
    sm=clamp(sm*shadow);
    let falloff=albedo?1:1+(hash(x,y,z)-.5)*.115;
    if(id===ids.water||id===ids.ice||id===ids.glass)falloff+=.19+Math.sin((x+z)*.66)*.12;
    let m=emit?1.16:falloff*ao*(ambient+(axis===1?.14:axis===0?-.025:.018)+direct*(lighting.diffuse??.69)*(1-sm)-sm*(lighting.style==='studio'?.083:lighting.soft?.19:.09));
    if(emit===2)m=1.75;
    let lamp=false;
    if(vanilla){
     // A top surface stays bright while N/S and E/W faces have their
     // familiar distinct values. No directional cast shadows in this mode.
     const shade=leaf?1:axis===1?(sy<0?1:.5):axis===0?.6:.8;
     const partial=model[id]===3||model[id]===4;
     const lookup=partial&&((axis===1&&yy>.001&&yy<.999)||(axis===0&&xx>.001&&xx<.999)||(axis===2&&zz>.001&&zz<.999))?ptr:outside;
     let v=15;
     if(inside&&skyLight){
      v=skyAt(lookup);
      if(partial&&lookup!==outside)v=Math.max(v,skyAt(outside));
     }else if(inside&&V.canopy){
      const y0=(V.shadeCanopy||V.canopy)[x+ax+X*(z+az)]-y-ay;
      if(y0>0)v=Math.max(5,15-Math.min(9,y0*1.5));
     }
     let local=inside&&V.blockLight?Math.max(V.blockLight[outside],V.blockLight[lookup]):0;
     // Blend neighbouring light samples at the edges of the face. Do
     // not bleed light across a wall or interpolate the texture itself.
     if(blendLight&&inside&&t<72&&!leaf&&!partial&&(skyLight||V.blockLight)&&
        x>0&&x<X-1&&y>0&&y<Y-1&&z>0&&z<Z-1&&!(ao1&&ao2)){
      const a=outside+un*(axis===0?X:1),b=outside+vn*(axis===1?X:stride),c=a+b-outside;
      const corner=!ao1&&!ao2&&(!B[c]||!solid(B[c]));
      if(skyLight){
       const u=ao1?v:skyAt(a),w=ao2?v:skyAt(b),q=corner?skyAt(c):(u+w)*.5;
       v+=(u-v)*du+(w-v)*dv+(v-u-w+q)*du*dv;
      }
      if(V.blockLight){
       const u=ao1?local:V.blockLight[a],w=ao2?local:V.blockLight[b],q=corner?V.blockLight[c]:(u+w)*.5;
       local+=(u-local)*du+(w-local)*dv+(local-u-w+q)*du*dv;
      }
     }
     const intensity=lighting.daylight??(night?.39:lighting.light?.[2]<.8?.84:1);
     const q=v/15;
     const daylight=Math.max(lighting.skyFloor||0,(.065+.935*q/(4-3*q))*intensity);
     const nearLight=local/15;
     const warm=nearLight*nearLight*.95;
     lamp=warm>daylight&&!emit;
     m=shade*(.38+.62*ao)*(emit?1:Math.max(daylight,warm));
    }
    const lit=emit?0:1;
    const groundHaze=plane?Math.max(0,t-Math.max(X,Z,cam.distance||0)*1.6)*.019:0;
    let fog=clamp((1-Math.exp(-Math.max(0,t-(lighting.fogStart??7))*haze*.0085-groundHaze))*(emit?.34:1),0,plane?1:.87);
    if(V.edge&&haze>0&&t>12){
     const k=clamp((V.edge[x+z*X]-1)/V.fadeWidth),ease=k*k*(3-2*k);
     fog+=(1-fog)*(1-ease)*clamp((t-12)/17)*clamp(haze*4);
    }
    const base=albedo||c;
    r=base[0]*m*(lit&&!lamp?light[0]:1)*(1-fog)+air[0]*fog;
    g=base[1]*m*(lamp?.94:lit?light[1]:1)*(1-fog)+air[1]*fog;
    b=base[2]*m*(lamp?.84:lit?light[2]:1)*(1-fog)+air[2]*fog;
    if(magma){
     // Light the cracks, not the whole cube. Keep the dark sides and
     // screen-space material detail even in a zero-skylight chamber.
     const hot=.68*clamp((base[0]-89)/141)*(1-fog)*(lighting.groundHeat??.62);
     r+=hot*(base[0]*.64+72);g+=hot*(base[1]*.68+21);b+=hot*4;
    }
    if(indirect&&!emit){
     // Split the sky bounce and direct light instead of colouring all
     // shadowed walls with the sun. Stored skylight darkens interiors.
     const sky=inside&&skyLight?skyAt(outside)/15:1;
     const hemi=ambient*ao*falloff*(1-fog);
     const occlusion=1-(1-Math.max(sky,lighting.skyFloor||0))*.61;
     r+=base[0]*hemi*(indirect[0]*occlusion-light[0]);
     g+=base[1]*hemi*(indirect[1]*occlusion-light[1]);
     b+=base[2]*hemi*(indirect[2]*occlusion-light[2]);
    }
    // Java stores block light in the air adjacent to each lit face. It
    // remains visible under a roof and with the sun below the horizon.
    if(inside&&V.blockLight&&!emit&&!vanilla){
     const strength=V.blockLight[outside]/15;
     const warm=strength*strength*.98*ao*(1-fog)*(1-.45*direct*(1-sm));
     r+=base[0]*warm*(torch?torch[0]:1);g+=base[1]*warm*(torch?torch[1]:.72);b+=base[2]*warm*(torch?torch[2]:.44);
    }
   }else{
    let a;
    if(lighting.realm){
     const d=Math.sqrt(dx*dx+dy*dy+dz*dz),back=Math.max(0,(dx*dir[0]+dz*dir[2])/d);
     a=(1-.91*Math.abs(dy)/d)**1.52*(1+back*back*.42);
    }else a=(1-clamp(dy*2.91+.14))**1.7;
    r=sky[0]*(1-a)+air[0]*a;g=sky[1]*(1-a)+air[1]*a;b=sky[2]*(1-a)+air[2]*a;
    if(environment){const p=environment.sky(dx,dy,dz,r,g,b);r=p[0];g=p[1];b=p[2]}
    else{
    if(night&&hash(Math.floor(px/2.4),Math.floor(py/2.4),3)>.9974)shine=163;
    if(cloud&&dy>0){
     const uu=Math.floor(dx/dy*12),vv=Math.floor(dz/dy*12);
     const n=.48*hash(Math.floor(uu/9),Math.floor(vv/4),9)+.35*hash(Math.floor(uu/13),Math.floor(vv/11),6)+.17*hash(uu,vv,1);
     if(n>.635)shine+=clamp((n-.632)*6)*89*clamp(dy*8);
    }
    if(lighting.worldSun){
     if(sunDepth>.08&&!lighting.noDisc){
      const dx=(px-screenSunX)*sunDepth/f,dy=(py-screenSunY)*sunDepth/f;
      const halo=Math.exp(-(dx*dx+dy*dy)*17);
      shine+=(Math.max(Math.abs(dx),Math.abs(dy))<.055?210:0)+halo*(night?55:114);
     }
    }else{
     const sun=Math.hypot(px-sunX,py-sunY);
     shine+=(sun<45?212:0)+Math.exp(-(sun*sun)/37555)*119;
    }
    }
   }
   if(transmission<1){
    r=glassR+r*transmission;g=glassG+g*transmission;b=glassB+b*transmission;shine*=transmission;
   }
   if(environment?.weather){
    const amt=environment.weather(dx,dy,dz,id?t:0);
    if(amt){
     const col=environment.snow?255:168,q=amt*(night?.65:1);
     r+=(col-r)*q;g+=((environment.snow?255:203)-g)*q;b+=(255-b)*q;
    }
   }
   if(lighting.glow&&!vanilla){
    const [c0,c1,c2,spread]=lighting.glow;
    const p=Math.exp(-(((px-atX)/spread)**2+((py-atY)/spread)**2));
    r+=p*c0;g+=p*c1;b+=p*c2;
   }
   colors[k]=(r+shine)*exposure;colors[k+1]=(g+shine*.89)*exposure;colors[k+2]=(b+shine*.67)*exposure;colors[k+3]=255;
  }
 }
 if(scatter){
  // March in light space at reduced resolution, then use the exact
  // foreground depth to limit the veil at silhouette edges.
  const step=Math.max(lighting.quick?5:3,Math.ceil(w/410));
  const cols=Math.ceil(span/step)+1,rows=Math.ceil(h/step)+1;
  const values=new Float32Array(cols*rows);
  const power=Math.min(.85,lighting.shafts*sunDepth*.54)*Math.min(1,haze*2.33);
  const tint=[light[0],light[1]*.92,light[2]*.77];
  const ray=[0,0,0],count=lighting.quick?10:30;
  for(let j=0;j<rows;j++){
   const y=Math.min(h-1,j*step),v=(cy-(y+.5)*ov)/f;
   for(let i=0;i<cols;i++){
    const x=Math.min(span-1,i*step),u=((left+x+.5)*oh-cx)/f,rr=right*(u*cr-v*sr),up=u*sr+v*cr,fz=ct+st*up;
    ray[1]=-st+ct*up;
    ray[0]=sa*fz+ca*rr;ray[2]=ca*fz-sa*rr;
    const align=(ray[0]*dir[0]+ray[1]*dir[1]+ray[2]*dir[2])/Math.sqrt(1+up*up+rr*rr);
    if(align<.36)continue;
    const distance=Math.min(surface[y*span+x]||68,68);
    const light=field.mist(cam.pos,ray,distance,count);
    const wave=align*align*align;
    values[j*cols+i]=light*light*power*wave*wave;
   }
  }
  for(let j=0;j<h;j++){
   const v=j/step,row=Math.floor(v)*cols,fy=v-Math.floor(v);
   for(let i=0,k=j*span;i<span;i++,k++){
    const depth=surface[k],u=(i+left)/step-left/step,col=u|0,t=row+col,fx=u-col;
    const q=(1-fy)*(values[t]*(1-fx)+values[t+1]*fx)+fy*(values[t+cols]*(1-fx)+values[t+cols+1]*fx);
    const glow=q*(depth>0?Math.min(1,depth*.056):.84);
    for(let p=k*4,c=0;c<3;c++)colors[p+c]+=(255-colors[p+c])*glow*tint[c];
   }
  }
 }
 return colors;
}
C.raycast=raycast;
// A click arriving between a hardware frame and its still needs one
// precise terrain sample, not a blocking readback of the entire screen.
C.navigationDepth=(pic,world,cam,far)=>{
 const {width,height}=pic,[cx,cy]=cam.shift||[640,360];
 const depth=new Float32Array(1),lighting={style:'vanilla',quick:true,far};
 let last=-1;
 pic.sampleDepth=(col,row)=>{
  const i=col+row*width;
  if(last!==i){
   const shift=[cx,cy+360-(row+.5)*720/height];
   raycast(world,{...cam,shift},width,1,lighting,depth,col,1);
   last=i;
  }
  return depth[0];
 };
};
C.pixelDepth=(pic,col,row)=>pic.sampleDepth?pic.sampleDepth(col,row):pic.depth[row*pic.width+col];
C.rayImage=(V,cam,w=1280,lighting={})=>{
 const h=Math.round(w*9/16),el=C.canvas(w,h),g=el.getContext('2d');
 const depth=lighting.captureDepth?new Float32Array(w*h):null;
 const p=raycast(V,cam,w,h,lighting,depth);if(depth)el.depth=depth;g.putImageData(new ImageData(p,w,h),0,0);return el;
};

// Each worker caches one world. Keep preview workers on machines that can
// afford them, but cap duplicates for large saves and high-resolution packs.
// Tiny angle thumbnails stay on a single worker.
C.rayBudget=(world,cores=navigator.hardwareConcurrency||2,memory=navigator.deviceMemory||4,plan=null)=>{
 let slots=cores>=10?4:cores>=6?3:cores>=4?2:1;
 if(plan?.worldMiB)slots=plan.lanes;
 if((memory<=2&&!plan?.worldMiB)||slots===1)return 1;
 // Only count a shared typed-array buffer once per clone. Account for
 // sunlight, lookup grids and typical worker overhead before the first ray.
 const seen=new Set();
 let bytes=9*1024*1024+world.cells.byteLength/2;
 const visit=v=>{
  if(!v||typeof v!=='object'||seen.has(v))return;
  seen.add(v);
  if(ArrayBuffer.isView(v)){
   if(!seen.has(v.buffer)){seen.add(v.buffer);bytes+=v.buffer.byteLength}
  }else{
   bytes+=96;
   for(const key of Object.keys(v))visit(v[key]);
  }
 };
 visit(world);
 // Charge full copies even when the worker can share the read-only grids.
 // This bounds the fallback on WebView runtimes without shared buffers.
 const budget=(plan?.worldMiB||(memory>=8?136:72))*1024*1024;
 return Math.max(1,Math.min(slots,Math.floor(budget/bytes)));
};
// Only input grids can be shared. Sun maps, shadow fields and the original
// editable array stay private, even when a building stroke changes the world.
function sharedGrids(world){
 const copy={...world};
 try{
  for(const key of ['cells','skyLight','estimatedSky','blockLight','canopy','shadeCanopy']){
   const src=world[key];
   if(!ArrayBuffer.isView(src)||src.byteLength<65536)continue;
   const dest=new src.constructor(new SharedArrayBuffer(src.byteLength));
   dest.set(src);copy[key]=dest;
  }
  return copy;
 }catch{return world}
}
// The cache is per open scene. Keep the terrain alone, never a flattened
// actor or overlay. Both the returned pixels and mutable depth are isolated
// from subsequent PNG quantization, masking and image registration.
function terrainCache(limit){
 const frames=new Map();
 let used=0;
 function clone(pic){
  const c=C.canvas(pic.width,pic.height);
  c.getContext('2d').drawImage(pic,0,0);
  if(pic.depth)c.depth=pic.depth.slice();
  return c;
 }
 return {
  clear(){frames.clear();used=0},
  read(job){
   if(job.stream||job.lighting.quick)return null;
   const bytes=job.w*Math.round(job.w*9/16)*(job.lighting.captureDepth?8:4);
   if(bytes>limit)return null;
   const key=JSON.stringify([job.w,job.cam,{...job.lighting,quick:false}]);
   const item=frames.get(key);
   if(!item){job.keep={key,bytes};return null}
   frames.delete(key);frames.set(key,item);
   return clone(item.pic);
  },
  store({key,bytes},pic){
   while(frames.size&&(used+bytes>limit||frames.size>=5)){
    const first=frames.keys().next().value;
    used-=frames.get(first).bytes;frames.delete(first);
   }
   frames.set(key,{pic:clone(pic),bytes});used+=bytes;
  }
 };
}
// Serialized workers have no imports, network or filesystem access, including under file://.
function rayThread(ray){
 let world;
 self.onmessage=({data:m})=>{
  try{
   if(m.world)world=m.world;
   const {id,w,h,cam,lighting,left,cols,span}=m;
   const depth=lighting.captureDepth?new Float32Array(span*h):null;
   const p=ray(world,cam,w,h,lighting,depth,left,span);
   self.postMessage({id,h,p,depth,left,span,cols},depth?[p.buffer,depth.buffer]:[p.buffer]);
  }catch(e){self.postMessage({id:m.id,error:e.message})}
 };
}
C.makeRayWorker=(maximum=4,plan=null)=>{
 let pool=[],seq=0,current=null,queued=null,last=null,lastPack=null,lastCells=null,lastTex=null,snapshot=null,capacity=1;
 const cache=plan?.cacheMiB?terrainCache(plan.cacheMiB*1048576):null;
 function discard(){
  for(const slot of pool)slot.worker.terminate();
  pool=[];last=lastCells=lastTex=snapshot=null;cache?.clear();
 }
 function complete(r,canvas,error){
  if(current!==r)return;
  current=null;
  if(r.keep&&canvas&&!queued&&!error&&last===r.world){
   try{cache.store(r.keep,canvas)}catch{cache.clear()}
  }
  if(error)r.reject(error);else r.resolve(queued&&!r.stream?null:canvas);
  if(queued){const next=queued;queued=null;run(next)}
 }
 function fallback(r){
  if(!r||current!==r)return;
  discard();
  if(queued&&!r.stream)return complete(r,null);
  try{complete(r,C.rayImage(r.world,r.cam,r.w,r.lighting))}catch(e){complete(r,null,e)}
 }
 function receive(slot,d){
  const r=current;
  if(!r||r.id!==d.id||!pool.includes(slot))return;
  if(d.error){discard();complete(r,null,Error(d.error));return}
  try{
   if(!queued||r.stream){
    const {h,p,depth,left,span,cols}=d;
    const output=r.output??=C.canvas(r.w,h);
    output.getContext('2d').putImageData(new ImageData(p,span,h),left,0,0,0,cols,h);
    if(depth){
     if(cols===r.w)output.depth=depth;
     else{
      const z=output.depth??=new Float32Array(r.w*h);
      for(let i=0;i<h;i++)z.set(depth.subarray(i*span,i*span+cols),i*r.w+left);
     }
    }
   }
   if(!--r.pending)complete(r,r.output);
  }catch(e){discard();complete(r,null,e)}
 }
 function spawn(count){
  const source='const makeCloudTile='+String(makeCloudTile)+';const makeSky='+makeSky.toString()+';const makeField='+String(makeField)+';const makeWater='+String(makeWater)+';('+rayThread.toString()+')('+raycast.toString()+')';
  const url=URL.createObjectURL(new Blob([source],{type:'text/javascript'}));
  try{
   while(pool.length<count){
    const worker=new Worker(url),slot={worker,loaded:false};
    pool.push(slot);
    worker.onmessage=e=>receive(slot,e.data);
    worker.onerror=()=>{if(pool.includes(slot))fallback(current)};
   }
  }finally{URL.revokeObjectURL(url)}
 }
 function run(r){
  current=r;
  try{
   const {id,w,world,lighting,cam}=r,h=Math.round(w*9/16);
   if(last!==world||lastPack!==world.packKey||lastCells!==world.cells||lastTex!==world.tex){
    for(const slot of pool)slot.loaded=false;
    last=world;lastPack=world.packKey;lastCells=world.cells;lastTex=world.tex;
    snapshot=null;cache?.clear();
    capacity=maximum===1?1:Math.max(1,Math.min(maximum,C.rayBudget(world,undefined,undefined,plan)));
    while(pool.length>capacity)pool.pop().worker.terminate();
   }
   if(cache){
    const saved=cache.read(r);
    if(saved){complete(r,saved);return}
   }
   // A low-resolution navigation frame can still use the workers
   // warmed up by the full view. Never start extra workers for a tile.
   const warmed=w>=128?Math.min(pool.length,4):0;
   const wide=plan&&w>=1920&&!lighting.quick;
   const count=r.pending=Math.min(capacity,Math.max(warmed,w<360?1:w<550?2:wide?capacity:4));
   if(pool.length<count)spawn(count);
   if(!snapshot&&plan?.share&&count>=2)snapshot=sharedGrids(world);
   // Align boundaries with the light-shaft sample grid. The preceding
   // stripe needs a single extra depth column for bilinear interpolation.
   const step=lighting.shafts>0?Math.max(lighting.quick?5:3,Math.ceil(w/410)):1;
   const total=Math.ceil(w/step);
   const offset=i=>Math.min(w,Math.floor(i*total/count)*step);
   for(let i=0;i<count;i++){
    const slot=pool[i],left=offset(i),cols=offset(i+1)-left;
    const span=cols+Number(step>1&&i<count-1);
    slot.worker.postMessage({id,w,h,left,cols,span,world:slot.loaded?null:snapshot||world,lighting,cam});
    slot.loaded=true;
   }
  }catch{fallback(r)}
 }
 return {render:(world,cam,w,lighting={},stream=false)=>new Promise((resolve,reject)=>{
  const r={id:++seq,world,cam,w,lighting,stream,resolve,reject};
  if(current){if(queued)queued.resolve(null);queued=r}else run(r);
 }),get workers(){return pool.length},stop(){
  discard();current?.resolve(null);queued?.resolve(null);current=queued=null;
 }};
};
C.makeSceneRenderer=()=>{
 const plan=C.app?.desktop?.acceleration?.plan;
 return plan?C.makeRayWorker(plan.lanes,plan):C.makeRayWorker();
};
C.orbitCamera=({at,angle=0,elevation=16,distance=72,side=0,f=790,shiftY=340,extend=true,bank=0})=>{
 const a=angle*Math.PI/180,b=elevation*Math.PI/180;
 return {pos:[at[0]-Math.sin(a)*Math.cos(b)*distance,at[1]+Math.sin(b)*distance,at[2]-Math.cos(a)*Math.cos(b)*distance],
  yaw:angle,pitch:elevation,f,shift:[640+side,shiftY],extend,distance,...(bank?{bank}:{})};
};
})();
