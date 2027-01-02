/* Non-destructive night grade for still backdrops. The noise is evaluated
   once in design coordinates and resampled at the final output resolution.
   The background's own ridges and clouds remain visible under the light. */
(()=>{
'use strict';
const C=window.CoverStudio,{clamp}=C;
let haze=null;
function field(){
 if(haze)return haze;
 const w=640,h=360,p=new Float32Array(w*h),rand=C.random(41577);
 // Combined octaves give a soft cloud bank with a few fine vertical wisps.
 for(const [dx,dy,gain] of [[77,37,.98],[36,18,.72],[13,12,.45],[7,4,.29],[2,3,.18],[1,1,.07],[7,44,.16]]){
  const stride=Math.ceil(w/dx)+2,grid=Float32Array.from({length:stride*(Math.ceil(h/dy)+2)},()=>rand()-.5);
  for(let y=0,i=0;y<h;y++){
   const top=Math.floor(y/dy)*stride,b=(y%dy)/dy,v=b*b*(3-2*b);
   for(let x=0;x<w;x++,i++){
    const a=(x%dx)/dx,u=a*a*(3-2*a),j=top+Math.floor(x/dx);
    p[i]+=gain*((1-v)*(grid[j]*(1-u)+grid[j+1]*u)+v*(grid[j+stride]*(1-u)+grid[j+stride+1]*u));
   }
  }
 }
 return haze=p;
}
C.nightGrade=(ctx,b,k)=>{
 if(!b.night)return;
 const w=ctx.canvas.width,h=ctx.canvas.height,map=field(),data=ctx.getImageData(0,0,w,h),p=data.data;
 const [r,g,blue]=C.rgb(b.skyColor||'#ed103c'),amount=clamp(b.night*.01),axis=b.skyX??640;
 const ledge=C.framedPlate(b)?.clip;
 for(let y=0;y<h;y++){
  const row=(y+.5)/k,v=Math.max(0,row*.5-.5),j=Math.min(358,Math.floor(v))*640,fy=clamp(v-j/640);
  const top=clamp(row/330),fade=clamp((row-326)/290),fog=clamp((row-528)/200);
  // Protect the edge of an authored foreground ledge from the sky color.
  let lo=1,hi=0;
  if(ledge&&row>=ledge[1][1]){
   const [L,M,R]=ledge;
   lo=M[0]+(L[0]-M[0])*clamp((row-M[1])/Math.max(.01,L[1]-M[1]));
   hi=M[0]+(R[0]-M[0])*clamp((row-M[1])/Math.max(.01,R[1]-M[1]));
  }
  for(let x=0,i=y*w*4;x<w;x++,i+=4){
   const col=(x+.5)/k;
   const lum=.22*p[i]+.7*p[i+1]+.08*p[i+2];
   if(lo<=hi&&col>=lo-3&&col<hi+3&&lum<194&&Math.abs(p[i]-p[i+2])<75)continue;
   const u=Math.max(0,col*.5-.5),base=Math.min(638,Math.floor(u)),fx=clamp(u-base),m=j+base;
   const noise=(1-fy)*((1-fx)*map[m]+fx*map[m+1])+fy*((1-fx)*map[m+640]+fx*map[m+641]);
   // Two sloping shafts cut through the cloud bank near the horizon.
   const slope=Math.abs(col-axis)/(110+row),rays=clamp(1-Math.abs(slope-.31-noise*.098)*12);
   const distance=Math.abs(col-axis+noise*26)/(42+row*.31);
   const beam=1/(1+distance*distance*distance);
   const reflect=1/(1+distance*distance*.18);
   const sky=clamp((lum-153)/49)*(1-fade);
   const gray=clamp((lum-43)*.0035);
   const cloud=clamp(.195+.495*top+noise*.29+(lum-215)*.0015);
   const glow=clamp(beam*(.65+.35*top+noise*.7)+reflect*.15);
   const light=sky*(cloud*(1-.82*glow)+(1-top)*.02)+(1-sky)*(.045+gray*.36+noise*.023);
   const color=sky*glow*(.642+noise*.19+rays*.158)+reflect*(1-fade)*.136;
   const lift=fog*(42+16*noise);
   const cool=clamp((distance-1.85)*.42)*sky*.59;
   const mist=light*(1.01-rays*.35*sky);
   const R=mist*(202-42*cool)+color*r+lift,G=mist*(207+22*cool)+color*g+lift*1.26,B=mist*(234+15*cool)+color*blue+lift*1.44;
   p[i]+=(R-p[i])*amount;p[i+1]+=(G-p[i+1])*amount;p[i+2]+=(B-p[i+2])*amount;
  }
 }
 ctx.putImageData(data,0,0);
};
// A transparent pass of real blocks. It shares the material pack and
// occlusion renderer with save imports. Keep the picture, not the volume.
let ridge;
async function winterRidges(){
 const rand=C.random(723),width=184,depth=110,N=width*depth;
 const {data,put,box,material}=C.makeVolume(width,depth,64);
 const ground=(x,z)=>{
  const side=Math.abs(x-width*.5);
  const ripple=1.9*Math.sin(x*.18+z*.14)+1.2*Math.sin(x*.38-z*.23)+1.1*Math.cos(z*.26);
  return Math.floor(14+(z-24)*.13+side*.204+ripple);
 };
 for(let z=18;z<depth;z++)for(let x=0;x<width;x++){
  const y=ground(x,z);
  box(x,0,z,1,y,1,'dirt');put(x,y,z,'snow');
 }
 for(let n=0;n<293;n++){
  const x=Math.floor(rand()*width),z=Math.floor(42+rand()*63);
  if(Math.abs(x-width/2)/z<.28)continue;
  const y=ground(x,z)+1,h=6+Math.floor(rand()*9);
  box(x,y,z,1,h,1,'wood');
  for(let j=2;j<=h;j++){
   const r=Math.floor((h-j)*.27+(j%3===0?.8:0));
   for(let dx=-r;dx<=r;dx++)for(let dz=-r;dz<=r;dz++){
    if(Math.abs(dx)+Math.abs(dz)<=r*1.51)put(x+dx,y+j,z+dz,'pine');
   }
  }
 }
 const {cells,ids}=data,cap=material('mc:spruce_leaves');
 data.canopy=new Uint16Array(N);
 for(let i=cells.length-1;i>=0;i--)if(cells[i]){
  if(!data.canopy[i%N])data.canopy[i%N]=Math.floor(i/N)+1;
  if(cells[i]===ids.pine&&!cells[i+N]&&rand()>.08)cells[i]=cap;
 }
 data.ids={wood:ids.wood,pine:ids.pine,dirt:ids.dirt,snow:ids.snow};
 await C.prepareVolume(data);
 const snow=data.tex[ids.snow]?.[0],leaves=data.tex[ids.pine]?.[0];
 if(leaves&&snow){
  // Frost the exposed upper rim. A pack can mix texture resolutions.
  const side={...leaves,p:new Uint8ClampedArray(leaves.p)};
  for(let y=0;y<Math.ceil(side.h*.18);y++)for(let x=0;x<side.w;x++){
   const j=(Math.floor(y*snow.h/side.h)*snow.w+Math.floor(x*snow.w/side.w))*4;
   side.p.set(snow.p.subarray(j,j+4),(y*side.w+x)*4);
  }
  data.tex[cap]=[side,snow,leaves];
 }else data.tex[cap]=data.tex[ids.pine];
 const camera={pos:[92,25,1],f:735,shift:[640,485],yaw:0,pitch:0};
 const light={air:[111,96,128],haze:.44,light:[.61,.68,.77],base:.48,sun:[.58,.72,.42],shadow:.9,transparentSky:true};
 const worker=C.makeRayWorker();
 try{return await worker.render(data,camera,1440,light)}
 finally{worker.stop()}
}
C.prepareRidges=()=>{
 if(ridge?.key===C.pack.key)return ridge.ready;
 const entry=ridge={key:C.pack.key};
 return entry.ready=winterRidges().then(img=>entry.img=img).catch(e=>{if(ridge===entry)ridge=null;throw e});
};
C.drawRidges=(g,b,box)=>{
 if(!b.snow||b.kind!=='plate'||b.ref!=='J005'||!ridge?.img||ridge.key!==C.pack.key)return;
 const clip=C.framedPlate(b).clip;
 g.save();g.beginPath();g.rect(0,0,1280,720);g.moveTo(...clip[0]);
 for(const p of clip.slice(1))g.lineTo(...p);
 g.closePath();g.clip('evenodd');
 g.globalAlpha=clamp(b.snow*.01);g.drawImage(ridge.img,...box);g.restore();
};
C.redValley=()=>{
 // The sister shot shares the unoccupied valley photo. Re-grade it while
 // retaining the stone surface and all five separately editable figures.
 const scene=C.template('J005'),[a,...people]=scene.actors;
 Object.assign(scene.background,{zoom:109,dy:32,night:100,snow:73,skyX:632,skyColor:'#f10736',brightness:101,saturation:102,detail:43});
 const [[x,y,size]]=C.framedPlate(scene.background).stands;
 Object.assign(a,{x:x+2,y,size:size+7,yaw:336,pitch:-19,roll:-1,perspective:56,lensShift:1,trim:'none',
  glintColor:'#991af0',glintPhase:45,glintAmount:105,glintWash:47,glintDetail:29,saturation:106,
  exposure:148,contrast:124,rimTint:true,rimColor:'#ff91ed',rim:35,rimWidth:5,rimWrap:32,
  angles:{la:[-7,8,4],ra:[-10,5,-5],body:[0,-6,6],head:[13,37,-5]}});
 C.equipHand(a,'left','none');
 Object.assign(a.hands.right,{yaw:0,roll:0,pitch:-15,scale:94,x:.37,y:.45,z:1.25,brightness:121,shine:178});
 const positions=[
  [103,923,749,138,-14,2,40,-2,[-25,2,1],[6,3,2],84,91],
  [448,936,494,169,-1,-1,50,7,[-37,-4,-1],[4,0,0],95,93],
  [903,946,571,186,-7,2,42,-8,[-29,4,2],[-1,5,0],95,95],
  [1433,966,1291,220,-8,4,68,15,[-15,8,0],[6,5,-3],81,84]
 ];
 people.forEach((p,i)=>{
  const [x,y,size,yaw,pitch,roll,perspective,lensShift,head,body,exposure,glintAmount]=positions[i];
  Object.assign(p,{x,y,size,yaw,pitch,roll,perspective,lensShift,exposure,angles:{head,body},armor:C.armorSet('netherite'),
   glintColor:'#8221f6',glintPhase:31,glintWash:89,glintDetail:19,glintAmount,glintFaces:'all',saturation:110,contrast:103,
   rimColor:'#fe68e2',rimTint:true,rimWrap:i===1||i===2?48:27,rim:25,rimWidth:5});
 });
 const block=scene.labels.find(d=>d.id==='platform');
 if(block)Object.assign(block,{x:604,y:522,width:86,brightness:144});
 Object.assign(scene.light,{ambient:67,key:139,bounce:15,skyReflection:62,fill:'#baaada',tint:'#ffbdcc',lightX:637,
  lightY:90,lightZ:-318,bloom:9,cool:40,saturation:103,contrast:110,vignette:10,specular:36});
 scene.fx=[
  C.fxLayer('glow-01',{x:624,y:207,width:483,color:'#d61542',opacity:15,behind:true}),
  C.fxLayer('glow-01',{x:198,y:794,width:687,color:'#8cbecd',opacity:29,behind:false}),
  C.fxLayer('glow-01',{x:1117,y:777,width:681,color:'#77acbf',opacity:33,behind:false}),
  C.fxLayer('dust-25',{x:640,y:367,width:1360,color:'#f8efff',opacity:32,behind:false})
 ];
 return {...scene,ref:'J004',name:'赤夜高台'};
};
})();
