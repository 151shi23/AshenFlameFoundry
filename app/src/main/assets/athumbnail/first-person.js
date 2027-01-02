/* A foreground layer in camera space. One model unit is 1/16 of the layer's
   scale. The handle, not the changing extent of the item, anchors each pose. */
(() => {
'use strict';
const C=window.CoverStudio,rad=Math.PI/180;
C.povDefaults={
 x:1020,y:595,width:527,resource:'item/diamond_sword',povSide:'right',povPose:'ready',povFrame:50,
 povSkin:'steve',povSlim:false,povOuter:true,povSleeve:true,povGem:false,
 povScale:100,povPitch:0,povYaw:0,povRoll:0,povGlint:true,povTint:'#a220fa',povWash:72,povBlade:82,povLight:100
};
C.povPoses={ready:'持握',swing:'挥击',guard:'格挡',reach:'前伸',lift:'举起'};
C.validPov=d=>{
 const limits={povFrame:[0,100],povScale:[40,180],povPitch:[-90,90],povYaw:[-90,90],povRoll:[-180,180],povLight:[20,180],povBlade:[45,140],povWash:[0,100]};
 return !d.bind&&!d.solid&&['right','left'].includes(d.povSide)&&typeof d.povPose==='string'&&Object.hasOwn(C.povPoses,d.povPose)&&
  typeof d.resource==='string'&&(d.resource==='none'||C.resourcePattern.test(d.resource))&&
  typeof d.povSkin==='string'&&(!!C.skinInfo(d.povSkin)||/^file-[a-zA-Z0-9_-]{1,100}$/.test(d.povSkin))&&
  typeof d.povTint==='string'&&/^#[0-9a-f]{6}$/i.test(d.povTint)&&
  ['povGlint','povGem','povSlim','povSleeve','povOuter'].every(k=>typeof d[k]==='boolean')&&
  Object.entries(limits).every(([k,[lo,hi]])=>Number.isFinite(d[k])&&d[k]>=lo&&d[k]<=hi);
};
// Screen offsets, forearm pitch/yaw/roll, then the item's display rotation.
// Interpolate in wrist space so a swing never scales the sword or the hand.
const rest=[0,0,124,34,-5,0,0,0];
const frames={
 ready:[[.1,.7,121,33,-7,3,0,-4],rest,[-.2,-.85,130,32,-3,-4,3,5]],
 swing:[rest,[-.55,-2.4,137,27,-10,6,5,-9],[-3.6,-1.7,128,46,0,8,2,47],[-5.2,1,119,55,3,18,-9,78],rest],
 guard:[rest,[-3.5,-1.3,137,50,4,-5,7,68],[-4.1,-1.85,142,55,8,-8,9,83]],
 reach:[rest,[-3.8,-2.2,137,46,0,-15,-32,29],[-4.55,-2.5,142,55,4,-19,-44,38]],
 lift:[rest,[-2.2,-2.55,144,37,10,-14,2,16],[-5.4,-3.4,152,43,19,-29,8,34]]
};
function pose(d){
 const steps=frames[d.povPose],t=(steps.length-1)*d.povFrame/100,i=Math.min(steps.length-2,Math.floor(t));
 const f=t-i,u=f*f*(3-2*f);
 return steps[i].map((v,k)=>v+(steps[i+1][k]-v)*u);
}
function orientation(resource){
 if(resource==='item/shield')return [7,155,10];
 if(resource.startsWith('block/'))return [0,5,9];
 if(resource==='item/trident')return [-79,60,-55];
 if(resource.endsWith('_spear'))return [-47,-75,-45];
 if(resource.endsWith('bow'))return [24,72,26];
 if(resource.includes('lantern')||resource.endsWith('torch'))return [0,20,7];
 if(C.itemAxis(resource))return [-53,75,34];
 return [-74,12,11];
}
function frameFor(d,width,lamp,interactive=false){
 const side=d.povSide,left=side==='left',sign=left?-1:1;
 const [dx,dy,x,y,z,tip,turn,roll]=pose(d);
 const a=C.blankActor('pov','',d.povSkin);
 Object.assign(a,{viewHand:side,hideSleeve:!d.povSleeve,slim:d.povSlim,outer:d.povOuter,pose:'calm',
  pitch:0,yaw:0,roll:0,perspective:95,lensShift:-sign*6,exposure:d.povLight,rim:12,
  angles:{body:[0,0,0],[left?'la':'ra']:[x,sign*y,sign*z]},[side]:d.resource});
 const [p,v,r]=orientation(d.resource),shield=d.resource==='item/shield';
 const display=[p+tip+d.povPitch,sign*(v+turn+d.povYaw),sign*(r+roll*(shield ? .12 : 1)+d.povRoll)];
 const rot=C.wristRotation(a,side,display,shield);
 const hammer=d.povGem&&d.resource==='item/mace';
 const itemScale=hammer?72:d.resource.endsWith('_spear')?73:d.resource.startsWith('block/')?126:100;
 Object.assign(a.hands[side],{
  auto:false,pitch:rot[0],yaw:rot[1],roll:rot[2],scale:itemScale*d.povScale/100,
  depth:133,edgeLight:60,glint:d.povGlint,ownTint:true,tint:d.povTint,shine:143,halo:21,
  profileWidth:d.povBlade,gradient:d.povWash,endTint:C.mix(d.povTint,'#ff92f8',.26),
  amethyst3d:hammer,crystal3d:d.resource==='item/end_crystal'
 });
 const light=lamp?C.lightFor(lamp,{x:d.x,y:d.y,size:0}):C.defaultLight;
 // Reuse a sharp cached render during a drag, and bound the cost of uncached poses.
 const sprite=C.actorRender(a,C.clamp(width*2.4,84,interactive?520:2800),{...light,skipProjection:true},interactive);
 const unit=d.width/16,scale=unit/sprite.sc;
 const ox=dx*unit*sign-sprite.anchors.grip[0]*scale,oy=dy*unit-sprite.anchors.grip[1]*scale;
 const bounds=sprite.bounds||{left:0,top:0,w:sprite.w,h:sprite.h};
 const tx=(ox+(bounds.left+bounds.w/2)*scale)*(d.flip?-1:1),ty=oy+(bounds.top+bounds.h/2)*scale;
 const t=d.angle*rad,cos=Math.cos(t),sin=Math.sin(t);
 const box={uid:d.uid,kind:'label',pov:true,sprite,angle:d.angle,flip:d.flip,mask:d.mask,pivot:[d.x,d.y],
  x:d.x+tx*cos-ty*sin,y:d.y+tx*sin+ty*cos,w:bounds.w*scale,h:bounds.h*scale};
 return {sprite,ox,oy,scale,box};
}
function draw(g,d,frame){
 const {ox,oy,scale,sprite}=frame;
 C.paintMasked(g,d.mask,ctx=>{
  ctx.save();ctx.translate(d.x,d.y);ctx.rotate(d.angle*rad);
  if(d.flip)ctx.scale(-1,1);
  ctx.globalAlpha*=d.opacity/100;ctx.imageSmoothingEnabled=true;
  ctx.drawImage(sprite.img,ox,oy,sprite.w*scale,sprite.h*scale);
  if(sprite.bloom){
   const {img,pad,step}=sprite.bloom;
   ctx.globalCompositeOperation='screen';
   ctx.drawImage(img,ox-pad*scale,oy-pad*scale,img.width*step*scale,img.height*step*scale);
  }
  ctx.restore();
 });
 return frame.box;
}
C.paintPov=(g,d,k,lamp,interactive)=>draw(g,d,frameFor(d,d.width*k,lamp,interactive));
C.povPNG=(d,width,scene)=>{
 const frame=frameFor(d,width,scene?.light),b=frame.box;
 const c=Math.abs(Math.cos(d.angle*rad)),s=Math.abs(Math.sin(d.angle*rad));
 const pad=d.width*(frame.sprite.bloom ? .095 : .015);
 const w=b.w*c+b.h*s+pad*2,h=b.h*c+b.w*s+pad*2;
 const k=Math.min(width/w,4050/Math.max(w,h)),out=C.canvas(Math.ceil(w*k),Math.ceil(h*k));
 const ctx=out.getContext('2d');ctx.translate(out.width/2,out.height/2);ctx.scale(k,k);ctx.translate(-b.x,-b.y);
 draw(ctx,scene?d:{...d,mask:null},frame);
 return out;
};
// Position against the actual output crop, including off-centre vertical shots.
C.povHome=(d,state)=>{
 const b=C.platformBounds(state),left=d.povSide==='left';
 const width=Math.min(C.povDefaults.width,Math.round(b.width*.89));
 const inset=Math.round(Math.min(width*.49,b.width*.24));
 Object.assign(d,{x:b.x+(left?inset:b.width-inset),y:595,width,angle:0,flip:false});
};
})();
