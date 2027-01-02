/* Editable foreground blocks. Project the top and both visible sides with
   a common camera so the texture grid, foot anchor and shadow clip agree. */
(()=>{
'use strict';
const C=window.CoverStudio,rad=Math.PI/180;
C.platformBlocks=['stone','grass_block','stone_bricks','netherrack','snow_block','deepslate_tiles','oak_planks','blackstone',
 'cobblestone','polished_andesite','polished_deepslate','end_stone','end_stone_bricks','dirt','moss_block','podzol','mycelium','lava','sand','sandstone','red_sandstone',
 'gravel','andesite','diorite','granite','tuff','obsidian','bedrock','bricks','mossy_stone_bricks','cracked_stone_bricks',
 'polished_blackstone_bricks','nether_bricks','red_nether_bricks','basalt','magma','soul_sand','quartz_block','calcite','smooth_stone',
 'packed_ice','blue_ice','prismarine','dark_prismarine','sea_lantern','glowstone','oak_log','spruce_planks','dark_oak_planks','cherry_planks',
 'bamboo_planks','warped_planks','crimson_planks','iron_block','gold_block','diamond_block','emerald_block','amethyst_block','oxidized_copper'];
C.platformLimits={span:64,depth:64,rise:5};
C.platformDefaults={behind:true,block:'stone',span:3,depth:2,rise:1,standU:.5,standV:.5,azimuth:24,tilt:18,convergence:21,brightness:100,width:640,y:586};
function project(d){
 const a=d.azimuth*rad,p=d.tilt*rad,c=Math.cos(a),s=Math.sin(a),up=Math.sin(p),fwd=Math.cos(p);
 const w=d.span,b=d.depth,h=d.rise;
 const lens=d.convergence*.008/Math.max(w,b,h);
 const pt=(x,y,z)=>{
  x-=w/2;z-=b/2;
  const u=x*c-z*s,v=x*s+z*c;
  const D=1-lens*(v*fwd-y*up);
  return [u,v*up+y*fwd,D];
 };
 const top=[pt(0,0,0),pt(w,0,0),pt(w,0,b),pt(0,0,b)];
 const bottom=[pt(0,h,0),pt(w,h,0),pt(w,h,b),pt(0,h,b)];
 const corners=[...top,...bottom],X=corners.map(([x,,w])=>x/w),Y=corners.map(([,y,w])=>y/w);
 const x0=Math.min(...X),x1=Math.max(...X),y0=Math.min(...Y),y1=Math.max(...Y);
 const ratio=(y1-y0)/(x1-x0);
 const screen=([x,y,w])=>[(x/w-x0)/(x1-x0)-.5,(y/w-y0)/(x1-x0)-ratio*.5];
 // Test the camera against each block plane. At a low angle the top is
 // hidden and the underside can become visible beneath a short ledge.
 const faces=[];
 if(up>0)faces.push([top[0],top[1],top[3],w,b,1,[0,fwd,-up]]);
 if(-up>h*lens)faces.push([bottom[0],bottom[1],bottom[3],w,b,2,[0,-fwd,up]]);
 if(c*fwd>b*lens/2)faces.push([top[3],top[2],bottom[3],w,h,0,[-s,up*c,c*fwd]]);
 if(s*fwd>w*lens/2)faces.push([top[2],top[1],bottom[2],b,h,0,[c,up*s,s*fwd]]);
 const center=screen([0,0,1]),stand=screen(pt(w*(d.standU??.5),0,b*(d.standV??.5)));
 return {faces,ratio,x0,x1,y0,y1,center,stand,top:top.map(screen),lens};
}
// Add/remove blocks without shrinking the other axis. Remember the scale
// before a very large preset hits the display limit, even across saves.
C.resizePlatform=(d,span,depth)=>{
 const before=project(d),extent=before.x1-before.x0;
 const size=(shape,scale)=>C.clamp(Math.round((shape.x1-shape.x0)*scale),12,3600);
 if(!d.blockScale||size(before,d.blockScale)!==d.width)d.blockScale=d.width/extent;
 d.span=C.clamp(Math.round(span),1,C.platformLimits.span);
 d.depth=C.clamp(Math.round(depth),1,C.platformLimits.depth);
 d.width=size(project(d),d.blockScale);
};
// A free platform stays still while its marker moves. A linked platform
// pivots around the marker so that a change of camera or size keeps the
// same spot under the actor's feet. Old saves default to the top centre.
C.platformLayout=(d,foot)=>{
 const {ratio,center,stand,top}=project(d),a=d.angle*rad,c=Math.cos(a),s=Math.sin(a);
 const anchor=d.bind?stand:center;
 const transform=([u,v])=>{
  const x=(u-anchor[0])*d.width*(d.flip?-1:1),y=(v-anchor[1])*d.width;
  return [foot[0]+d.x+x*c-y*s,foot[1]+d.y+x*s+y*c];
 };
 const [x,y]=transform([0,0]);
 return {x,y,w:d.width,h:d.width*ratio,top:top.map(transform),pivot:[foot[0]+d.x,foot[1]+d.y],
  middle:transform(center),stand:transform(stand),low:d.tilt<=0};
};
// Invert the top plane's perspective. Outside the top use the nearest
// segment in screen space, so the pin slides along the edge without jumping.
C.platformStandAt=(d,box,x,y,snap=false)=>{
 const {top,middle}=box;
 if(!C.pointInPolygon(top,x,y)){
  let best=Infinity,point;
  top.forEach(([u,v],i)=>{
   const [r,t]=top[(i+1)%4],dx=r-u,dy=t-v;
   const k=C.clamp(((x-u)*dx+(y-v)*dy)/(dx*dx+dy*dy||1));
   const X=u+dx*k,Y=v+dy*k,dist=(X-x)**2+(Y-y)**2;
   if(dist<best){best=dist;point=[X,Y]}
  });
  [x,y]=point;
 }
 const {x0,x1,lens}=project(d),a=d.angle*rad,c=Math.cos(a),s=Math.sin(a);
 const dx=x-middle[0],dy=y-middle[1],scale=(x1-x0)/d.width;
 const X=(c*dx+s*dy)*scale*(d.flip?-1:1),Y=(c*dy-s*dx)*scale;
 const p=d.tilt*rad,b=d.azimuth*rad,Ca=Math.cos(b),Sa=Math.sin(b);
 let u,v;
 if(d.tilt===0){
  // Edge-on, only one coordinate is observable. Use the visible diagonal.
  const k=X/(d.span*Ca+d.depth*Sa+X*lens*(d.span*Sa-d.depth*Ca));
  u=.5+k;v=.5-k;
 }else{
  const z=Y/Math.sin(p),D=1/(1+z*lens*Math.cos(p));
  u=.5+(X*Ca+z*Sa)*D/d.span;
  v=.5+(z*Ca-X*Sa)*D/d.depth;
 }
 const fit=(k,n)=>snap?(C.clamp(Math.floor(k*n),0,n-1)+.5)/n:C.clamp(k);
 return [fit(u,d.span),fit(v,d.depth)];
};
const owner=(d,s)=>d.bind&&s.actors.find(a=>a.id===d.bind);
C.platformInScene=(d,s)=>{
 const a=owner(d,s);
 return C.platformLayout(d,a?[a.x,a.y]:[0,0]);
};
C.freePlatform=(d,s)=>{
 if(!d.bind)return;
 const [x,y]=C.platformInScene(d,s).middle;
 Object.assign(d,{bind:'',x,y});
};
function placeActor(a,s,[x,y]){
 delete s.background.keptFeet?.[a.id];
 delete a.overflow;
 Object.assign(a,{visible:true,onPillar:false,x,y});
}
C.linkPlatform=(d,s,id)=>{
 const a=s.actors.find(a=>a.id===id);
 if(!a){C.freePlatform(d,s);return}
 const pt=C.platformInScene(d,s).stand;
 if(pt.some(n=>Math.abs(n)>4096))throw Error('请先把平台移回画面');
 for(const other of s.labels)if(other!==d&&other.id==='platform'&&other.bind===id)C.freePlatform(other,s);
 Object.assign(d,{bind:id,x:0,y:0,visible:true});
 placeActor(a,s,pt);
};
C.movePlatformStand=(d,s,u,v,middle=C.platformInScene(d,s).middle)=>{
 const a=owner(d,s);
 if(a){
  // Hold the surface fixed. Move only the figure as the local pin slides.
  const local={...d,standU:u,standV:v,x:middle[0],y:middle[1],bind:''};
  const pt=C.platformLayout(local,[0,0]).stand;
  if(pt.some(n=>Math.abs(n)>4096))return;
  placeActor(a,s,pt);d.x=d.y=0;
 }
 d.standU=u;d.standV=v;
};
const cache=new Map();let size=0;
// Solve the inverse homography per texel. This avoids seams between
// triangles and keeps pixels crisp even on the foreshortened top face.
C.platformImage=(d,width,light=C.defaultLight)=>{
 const shape=project(d),{ratio,faces,x0,x1,y0,y1}=shape;
 const W=Math.max(16,Math.min(4096,Math.round(width),Math.floor(4096/ratio),Math.floor(Math.sqrt(5600000/ratio))));
 const H=Math.ceil(W*ratio);
 const id=JSON.stringify([C.pack?.key,W,d.block,d.file,d.span,d.depth,d.rise,d.azimuth,d.tilt,d.convergence,d.brightness,light.dir,light.tint,light.fill,light.ambient,light.intensity]);
 if(cache.has(id))return cache.get(id);
 const img=C.canvas(W,H),g=img.getContext('2d'),pixels=g.createImageData(W,H),out=pixels.data;
 const custom=C.images.get(d.file);
 const tile=custom?Array(6).fill(C.atlasPixels(custom)):C.handBlock('block/'+d.block)||C.handBlock('block/stone');
 if(!tile)return img;
 const sub=(a,b)=>a.map((v,i)=>v-b[i]);
 for(const [O,A,B,cols,rows,side,n] of faces){
  const {width:tw,height:th,p}=tile[side],U=sub(A,O),V=sub(B,O);
  const diffuse=Math.max(0,n.reduce((sum,val,i)=>sum+val*light.dir[i],0));
  const shade=side===2?.44:side===1?1.09:.38+.36*n[2];
  const gain=light.tint.map((v,i)=>d.brightness*.01*C.clamp(
   (.51+.35*light.ambient)*(.81+.19*light.fill[i]/255)*shade+diffuse*(.14+light.intensity*.31)*v/255,.23,1.33));
  for(let j=0;j<H;j++){
   const y=y0+(j+.5)*(y1-y0)/H;
   const a=U[1]-y*U[2],b=V[1]-y*V[2],k=y*O[2]-O[1];
   for(let i=0;i<W;i++){
    const x=x0+(i+.5)*(x1-x0)/W,l=U[0]-x*U[2],m=V[0]-x*V[2],t=x*O[2]-O[0];
    const det=l*b-m*a,u=(t*b-m*k)/det,v=(l*k-t*a)/det;
    if(!(u>=0&&u<1&&v>=0&&v<1))continue;
    const src=((Math.floor(v*rows*th)%th)*tw+Math.floor(u*cols*tw)%tw)*4,dst=(j*W+i)*4;
    const shadow=side?1:1-.21*v;
    out[dst]=p[src]*gain[0]*shadow;out[dst+1]=p[src+1]*gain[1]*shadow;out[dst+2]=p[src+2]*gain[2]*shadow;out[dst+3]=p[src+3];
   }
  }
 }
 g.putImageData(pixels,0,0);
 while(cache.size&&(size+W*H>7200000||cache.size>=32)){
  const key=cache.keys().next().value,prev=cache.get(key);size-=prev.width*prev.height;cache.delete(key);
 }
 cache.set(id,img);size+=W*H;return img;
};
C.drawPlatform=(g,d,feet,k,light)=>{
 const box=C.platformLayout(d,feet),tile=C.platformImage(d,d.width*k,light);
 C.paintMasked(g,d.mask,g=>{
  g.save();g.translate(box.x,box.y);g.rotate(d.angle*rad);
  if(d.flip)g.scale(-1,1);
  g.globalAlpha=d.opacity/100;g.imageSmoothingEnabled=true;
  g.drawImage(tile,-box.w/2,-box.h/2,box.w,box.h);g.restore();
 });
 return {...box,angle:d.angle,flip:d.flip,kind:'label',uid:d.uid,platform:true,mask:d.mask,image:tile};
};
C.pointInPolygon=(points,x,y)=>{
 let inside=false;
 for(let i=0,j=points.length-1;i<points.length;j=i++){
  const [ax,ay]=points[i],[bx,by]=points[j];
  if(ay>y!==by>y&&x<(bx-ax)*(y-ay)/(by-ay)+ax)inside=!inside;
 }
 return inside;
};
})();
