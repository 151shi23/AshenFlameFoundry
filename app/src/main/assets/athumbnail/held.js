/* Third-person stills. All distances are in player model pixels. A hand frame
   inherits the arm's full rigid transform. There is no camera-facing sprite. */
(() => {
'use strict';
const C=window.CoverStudio;
const contours=new WeakMap();
function edges(texture){
 if(contours.has(texture))return contours.get(texture);
 // Form strips along the exposed edges of the alpha mask, including inner holes.
 // Only the silhouette is sampled at lower resolution for large imported PNGs.
 const {width:w,height:h,p}=texture,scale=Math.min(1,128/Math.max(w,h));
 const W=Math.max(1,Math.round(w*scale)),H=Math.max(1,Math.round(h*scale)),pixels=new Uint8Array(W*H);
 for(let y=0;y<H;y++)for(let x=0;x<W;x++){
  const i=Math.floor((y+.5)*h/H)*w+Math.floor((x+.5)*w/W);
  pixels[y*W+x]=p[i*4+3]>=12;
 }
 const inside=(x,y)=>x>=0&&x<W&&y>=0&&y<H&&pixels[y*W+x];
 const strips=[];
 for(const side of [-1,1]){
  for(let y=0;y<H;y++){
   let start=-1;
   for(let x=0;x<=W;x++){
    if(inside(x,y)&&!inside(x,y+side)){if(start<0)start=x}
    else if(start>=0){
     const j=(y+(side>0?1:0))/H;
     strips.push([start/W,j,x/W,j,[start*w/W,(y+.5)*h/H,(x-start)*w/W,0],[0,-side,0]]);
     start=-1;
    }
   }
  }
  for(let x=0;x<W;x++){
   let start=-1;
   for(let y=0;y<=H;y++){
    if(inside(x,y)&&!inside(x+side,y)){if(start<0)start=y}
    else if(start>=0){
     const i=(x+(side>0?1:0))/W;
     strips.push([i,start/H,i,y/H,[(x+.5)*w/W,start*h/H,0,(y-start)*h/H],[side,0,0]]);
     start=-1;
    }
   }
  }
 }
 contours.set(texture,strips);return strips;
}
function extrude(f,tex,face,opt,size,cx,cy,depth){
 const w=size*tex.width/Math.max(tex.width,tex.height),h=w*tex.height/tex.width,r=depth*.5;
 const point=(i,j,z)=>[(i-cx)*w,(cy-j)*h,z];
 for(const z of [-1,1])face(f,point(0,0,z*r),point(1,0,z*r),point(0,1,z*r),tex,[0,0,tex.width,tex.height],[0,0,z],{...opt,broad:z});
 // The first edge of every side quad follows the silhouette. Its
 // second edge is the extrusion axis, across which the UV stays fixed.
 const side={...opt,side:true};
 for(const [i,j,I,J,uv,normal] of edges(tex)){
  face(f,point(i,j,-r),point(I,J,-r),point(i,j,r),tex,uv,normal,side);
 }
}
C.extrudeSprite=extrude;
// Grip UV and display orientation for item families. The flat/generated and the
// handheld model parents in Java have different third-person transforms.
function profile(k,t){
 if(/_spear$/.test(k))return [t.width>16?25.6:17,.55,.55,45,0,0,1];
 if(k==='item/trident')return [22,.34,.66,45,-6,0,1.24];
 if(k==='item/mace')return [16,3.55/16,12.45/16,55,0,0,1];
 if(/_(sword|axe|hoe|pickaxe|shovel)$/.test(k))return [13.6,3.65/16,12.35/16,55,0,0,.86];
 if(/(?:fishing_rod|_on_a_stick|brush|breeze_rod|blaze_rod|stick|bone)$/.test(k))return [13.6,.28,.72,45,0,0,.85];
 if(/\/bow(_pulling_\d)?$/.test(k))return [14.4,.35,.38,-29,0,0,.94];
 if(k.includes('crossbow'))return [14.4,.68,.68,45,0,90,.94];
 if(/torch$/.test(k))return [13,.5,.76,10,-10,0,1.18];
 if(/(?:lantern)$/.test(k))return [10,.5,.19,0,0,0,1];
 if(k==='item/spyglass')return [13,.5,.62,56,0,0,1];
 if(/(?:map|book|paper|bottle|totem_of_undying|clock|compass|apple|ender_pearl|potion)/.test(k))
  return [8.8,.5,.81,89,0,90,.65];
 return [8.8,.5,.78,89,0,90,.62];
}
const kind=raw=>{
 const k=C.packPath?.(raw)||raw||'none';
 if(C.isLocalModel?.(k))return 'model';
 if(k==='none')return 'empty';
 if(k==='item/shield'||k==='item/trident'||k==='item/mace'||k==='item/bow')return k.slice(5);
 if(/_(sword|axe|hoe|pickaxe|shovel|spear)$/.test(k)||k.includes('crossbow')||k==='item/spyglass')return 'tool';
 if(k.startsWith('block/')&&!k.endsWith('torch'))return 'block';
 if(k.endsWith('torch')||k.endsWith('lantern'))return 'lamp';
 return 'small';
};
C.itemAxis=key=>!C.isLocalModel?.(key)&&(/_(?:sword|spear|axe|hoe|pickaxe|shovel)$/.test(key)||key==='item/mace');
C.extrudedItem=key=>{
 if(C.isLocalModel?.(key))return !!C.modelData(key)?.sprite;
 if(!key||key==='none'||['cube','box','ice','crystal','item/shield','item/trident'].includes(key))return false;
 const item=C.packPath?.(key)||key;
 return !(item.startsWith('block/')||item.endsWith('torch')||item.endsWith('lantern')||item==='item/spyglass');
};
const controls=['scale','pitch','yaw','roll','x','y','z'];
// Choose a starting pose once. The item then stays rigidly attached to the
// same wrist throughout a full turn. A user's offsets can be locked per hand.
C.fitHand=(a,side)=>{
 const old=a.hands[side],h=C.handSettings(),group=kind(a[side]);
 const recipe=C.poseById[a.pose]?.shot?.[side];
 const fitted=recipe&&kind('item/'+recipe[0])===group;
 if(group==='shield'&&!a.unit&&!fitted)old.brace=true;
 else delete old.brace;
 if(a.pose==='together'&&group==='mace'){
  // Preserve the artist's pose as the camera orbits a placed figure.
  const front={...a,yaw:327,pitch:-8,roll:0,mirror:false};
  [h.pitch,h.yaw,h.roll]=C.wristRotation(front,side,[-5,-25,13]);
  h.scale=102;
 }else if(fitted){
  Object.assign(h,recipe[1]);
 }else if(group!=='empty'){
  const left=side==='left',sign=left?1:-1,joints=C.actorAngles(a);
  const [pitch,,swing]=left?joints.la:joints.ra;
  const facing=((a.yaw*(a.mirror?-1:1)+540)%360)-180;
  const id=a.pose,front=Math.abs(facing)<100;
  const out=sign*(front||id==='chase'?1:-1);
  const set=(x,y,z=0)=>{[h.pitch,h.yaw,h.roll]=C.wristRotation(a,side,[x,y,z],group==='shield')};
  if(group==='model'){
   set(-34,out*30,out*8);
  }else if(group==='shield'){
   // Work in the actor's frame. Front, profile and rear views must all
   // attach the same shield to the same side of the palm.
   const neutral={...a,yaw:0,pitch:0,roll:0,mirror:false};
   const high=pitch<-96||Math.abs(swing)>60,back=pitch>5;
   const open=id==='dodge'?17:high?28:back?56:pitch<-48?24:32;
   const lean=({run:17,walk:9,chase:13,glide:43,landing:12,frost:-7,guard:4}[id]??3);
   const angle=joints.body[1]+sign*open;
   [h.pitch,h.yaw,h.roll]=C.wristRotation(neutral,side,[back?8:-4,angle,sign*lean+joints.body[2]*.3],true);
   h.x=sign*.18;h.y=.3;h.z=.25;
  }else if(group==='small'){
   set(-72,out*18,out*12);h.y=-.85;h.z=.45;
  }else if(group==='block'){
   h.pitch=C.clamp(-pitch*.75,-62,75);h.y=.4;
  }else if(group==='lamp'){
   set(0,out*29);h.z=1.2;
  }else{
   const angle={calm:-20,ready:-35,sky:4,glance:-15,walk:3,run:-41,chase:-20,leap:2,landing:-17,
    sneak:0,sit:-3,dodge:-12,glide:-3,wave:-71,cheer:-62,salute:-68,lift:-77,surprise:-59,compare:-61,
    light:-60,give:6,show:-41,lost:11,balance:-12,peek:-22}[id]??(front?-32:-15);
   const tilt=group==='bow'?-12:angle+(group==='trident'?8:0);
   const turn=Math.abs(tilt)>52?72:front?58:67;
   set(tilt,out*turn);
  }
 }
 for(const name of controls)old[name]=h[name];
 old.auto=true;
 return old;
};
C.equipHand=(a,side,key)=>{
 const glint=a.hands[side]?.glint||false;
 a[side]=key;a.hands[side]=C.handSettings({glint});
 C.fitHand(a,side);
};
// Swap the items, not the pose. Sleeve width and twist belong to the arm.
C.swapHands=a=>{
 const {right,left}=a.hands;
 // Some templates keep auto enabled for future pose changes but already
 // have authored grip corrections. Only refit unaltered automatic grips.
 const fitted=side=>{
  const h=a.hands[side];
  if(!h.auto||a[side]==='none')return false;
  const standard=C.fitHand({...a,hands:{...a.hands,[side]:{}}},side);
  return !!h.brace===!!standard.brace&&controls.every(k=>h[k]===standard[k]);
 };
 const refit={left:fitted('right'),right:fitted('left')};
 const transfer=(item,arm)=>({...item,twist:arm.twist,armWidth:arm.armWidth});
 [a.right,a.left]=[a.left,a.right];
 a.hands={right:transfer(left,right),left:transfer(right,left)};
 for(const side of ['right','left']){
  const h=a.hands[side];
  if(a[side]==='none')continue;
  if(refit[side])C.fitHand(a,side);
  else{
   // Reflect hand-local transforms in the player's sagittal plane.
   // Item UVs and the opposite arm's pose are already handled by the rig.
   for(const key of ['x','yaw','roll'])if(h[key])h[key]=-h[key];
  }
 }
};
C.emitCrystal=({at,box,fn,phase,style={}})=>{
 const tile=C.tex('entity/end_crystal/end_crystal'),tilt=fn(60),spin=fn(0,phase);
 const align=fn(0,45),undo=fn(0,-45);
 // The inner frames tilt around a diagonal while the central core glows.
 const diagonal=v=>undo(tilt(align(v)));
 const transform=(parent,k)=>v=>parent(diagonal(spin(v.map(n=>n*k))));
 const outer=v=>at(spin(diagonal(v))),inner=transform(outer,.875),core=transform(inner,.875);
 box(core,[0,0,0],[8,8,8],tile,32,0,{...style,luminous:89});
 box(inner,[0,0,0],[8,8,8],tile,0,0,style);
 box(outer,[0,0,0],[8,8,8],tile,0,0,style);
};
// A decorative, original cover prop. Kept separate from vanilla textures
// and from resource-pack items. Draw the actual mesh for its browser icon.
let amethystTiles;
function gemTiles(){
 const palette=['#2c184b','#4b296b','#673993','#8449b2','#9d61ca','#b881de','#d5a3f3','#f3d8ff'];
 const pixels=rows=>{
  const tile=C.canvas(rows[0].length,rows.length),ctx=tile.getContext('2d');
  rows.forEach((row,y)=>[...row].forEach((i,x)=>{ctx.fillStyle=palette[+i];ctx.fillRect(x,y,1,1)}));
  return C.readPixels(tile);
 };
 return {
  prism:pixels(['76665555','53433324','64554424','53544323','53443323','53443323','53322213','54433333']),
  crown:pixels(['7776665556','5333422224','4655554444','2322221112']),
  shadow:pixels(['21222211','11111110']),
  inset:pixels(['54443343','43332233','32111123','32100122','32100122','32111122','32222212','33222222']),
  jewel:pixels(['6554','5332','4332','4112']),
  rod:pixels(['01221331','02232442','13332332','01121221']),
  rim:pixels(['76666655','55554544'])
 };
}
C.emitAmethyst=({at,box,fn,s,style})=>{
 const t=amethystTiles??=gemTiles(),tilt=fn(10);
 const frame=p=>at(tilt(p.map(n=>n*s)));
 const block=(p,size,src,extra={})=>box(frame,p,size,src,0,0,{...style,repeat:true,metal:true,...extra});
 block([0,0,2.1],[1.7,1.7,13.6],t.rod,{metal:false});
 block([0,0,-4.5],[2.35,2.35,1.2],t.jewel);
 block([0,0,6.8],[2.6,2.6,1.4],t.jewel);
 const z=11.55;
 block([0,0,z],[8.2,8.2,8.2],t.inset);
 for(const side of [-1,1]){
  block([0,0,z+4.08*side],[8.2,8.2,.36],t.prism);
  block([0,0,z+4.68*side],[2.05,2.05,1.24],t.jewel);
  block([0,0,z+5.27*side],[1.94,1.94,.18],t.jewel);
  block([0,4.53*side,z],[7.48,1.06,7.58],t.shadow);
  block([0,6.01*side,z],[9.24,2.14,9.24],t.crown);
  block([0,6.98*side,z],[9.32,.28,9.32],t.rim);
  block([0,7.15*side,z],[8.56,.32,8.56],t.prism);
 }
};
C.amethystIcon=()=>{
 const a=Object.assign(C.blankActor(),{pose:'calm',modelOnly:true,unit:true,yaw:0,pitch:0,roll:0,right:'item/mace'});
 a.hands.right=C.handSettings({amethyst3d:true,pitch:-37,yaw:53,roll:-16});
 return C.actorRender(a,210,{...C.defaultLight,skipProjection:true}).img;
};
C.heldModel=({a,side,arm,sign,box,addFace,fn,add})=>{
 const key=a[side],gear=a.hands?.[side]||C.handSettings({scale:a.itemScale,pitch:a.itemAngle});
 const s=C.clamp(gear.scale/100,.2,2.6);
 const handed=sign<0?1:-1;
 const pivot=[gear.x,-8.6+gear.y,.35+gear.z];
 const rotate=fn(gear.pitch,gear.yaw,gear.roll);
 const at=p=>arm(add(pivot,rotate(p)));
 const grip=at([0,0,0]);
 if(!key||key==='none')return grip;
 const glint=gear.glint,style={repeat:true,prop:true,glint,hand:side};
 if(C.isLocalModel?.(key)||gear.cuboids){
  const model=gear.cuboids?C.atlasModel(gear.cuboids,key):C.modelData(key);
  if(model)C.emitLocalModel({model,side,at:a.modelOnly?arm:at,fn,addFace,extrude,style,s,icon:!!a.modelOnly,depth:C.clamp((gear.depth??100)*.01,.3,3)});
  return grip;
 }
 if(key==='item/mace'&&gear.amethyst3d){
  C.emitAmethyst({at,box,fn,s,style});
  return grip;
 }
 if(key==='item/end_crystal'&&gear.crystal3d){
  const frame=p=>at(p.map(v=>v*s*.8));
  C.emitCrystal({at:frame,box,fn,phase:gear.crystalPhase??0,style:{prop:true,hand:side,glint}});
  return grip;
 }
 if(key==='item/shield'&&C.shieldTexture?.(a)){
  const tex=C.shieldTexture(a);
  const face=fn(0,sign*58,0),up=fn(74,0,0);
  // Keep the panel beyond the wrist's outer corner when it is oblique.
  // The stem still reaches the grip if the user shrinks the shield.
  const n=rotate(up(face([0,0,1]))),scale=s*.72;
  const wrist=Math.abs(n[0])*(a.slim?1.66:2.16)+Math.abs(n[1])*(n[1]>0?2.1:1.55)+Math.abs(n[2])*2.15;
  const margin=Math.max(0,(wrist+.14)/scale-3);
  const frame=p=>at(up(face(p.map(v=>v*scale))));
  const panel=([x,y,z])=>frame([x,y*(gear.shieldHeight??100)*.01,z]);
  box(panel,[0,0,3.5+margin],[12,22,1],tex,0,0,{metal:true,shield:true,prop:true,glint,hand:side});
  // Remap the six-pixel grip texture from the palm to the inside of the
  // shield. Extending it symmetrically pokes a grey bar through the wrist.
  const handle=p=>frame([p[0],p[1],-.6+(p[2]+3)*(3.6+margin)/6]);
  box(handle,[0,0,0],[2,6,6],tex,26,0,{prop:true,glint,hand:side});
  return grip;
 }
 // Java uses a separate 32px entity atlas for this long inventory item.
 if(key==='item/trident'&&C.tex?.('entity/trident/trident')){
  const tex=C.tex('entity/trident/trident'),basis=fn(84,-handed*68,0);
  const frame=p=>at(basis(p.map(v=>v*s*.82)));
  // Pose-space emphasis for a close-up, anchored above the grip.
  // At 100% this is the unmodified Java entity silhouette and atlas.
  const accent=(gear.crest??100)*.01;
  const end=([x,y,z])=>frame([x*accent,12.5+(y-12.5)*accent,z*accent]);
  const part=(y,w,h,u,v,x=0)=>box(y?end:frame,[x,y,0],[w,h,1],tex,u,v,{prop:true,atlas:32,hand:side,glint,crest:y>14});
  part(0,1,25,0,6);
  part(13.5,3,2,4,0);
  part(16,1,4,0,0);
  part(15.5,1,4,4,3,-2);part(15.5,1,4,4,3,2);
  return grip;
 }
 const resource=C.packPath?.(key)||key;
 // Models that ship separate block or in-hand atlas tiles should not use
 // their inventory icon for all six sides.
 const parts=(src,size,rotate)=>{
  const frame=p=>at(rotate(p.map(x=>x*size*s)));
  return (mid,dimensions,tiles)=>box(frame,mid,dimensions,src,0,0,{tiles,atlas:16,prop:true,glint,hand:side});
 };
 if(resource==='item/spyglass'&&C.tex?.('item/spyglass_model')){
  const piece=parts(C.tex('item/spyglass_model'),1.2,fn(78,0,0));
  piece([0,.8,0],[2,11,2],{side:[0,2,2,11],top:[0,0,2,2],bottom:[0,13,2,2]});
  return grip;
 }
 if(resource.endsWith('torch')&&C.tex?.(resource)){
  const piece=parts(C.tex(resource),.91,fn(0,22,0));
  piece([0,1.9,0],[2,10,2],{side:[7,6,2,10],top:[7,6,2,2],bottom:[7,14,2,2]});
  return grip;
 }
 if(resource.startsWith('item/')&&resource.endsWith('lantern')){
  const tex=C.tex?.(resource.replace('item/','block/'));
  if(tex){
   const piece=parts(tex,.81,fn(0,34,0));
   piece([0,-7.5,0],[6,7,6],{side:[0,2,6,7],top:[0,9,6,6],bottom:[0,9,6,6]});
   piece([0,-3,0],[4,2,4],{side:[1,0,4,2],top:[1,10,4,4]});
   piece([0,-.62,0],[3,3.6,.75],{side:[11,1,3,4]});
   return grip;
  }
 }
 const t=C.tex?.(key.replace(/_spear$/,'_spear_in_hand'))||C.tex?.(key)||C.propTexture(key);
 if(['cube','box','ice','crystal'].includes(key)||key.startsWith('block/')&&!key.endsWith('torch')){
  const blocks=C.handBlock?.(key),turn=fn(12,handed*31,0);
  const frame=p=>at(add([0,.55*s,3.15*s],turn(p)));
  const pieces=blocks?[[['front','back','left','right'],blocks[0]],[['top'],blocks[1]],[['bottom'],blocks[2]]]:[[null,t]];
  for(const [faces,src] of pieces)box(frame,[0,0,0],[6*s,6*s,6*s],src||t,0,0,{...style,faces});
  return grip;
 }
 const [size,cx,cy,x,y,z,thick]=profile(C.packPath?.(key)||key,t);
 // With a +Z forward rig the texture's horizontal axis is the avatar's
 // fore-aft axis. The depth axis is perpendicular to it, in the hand.
 const orient=fn(x,y*handed,z*handed);
 const reverse=resource.endsWith('_spear')||resource.includes('crossbow');
 const narrow=/_(?:sword|spear)$/.test(resource)?(1-(gear.profileWidth??100)*.01)*.5:0;
 // Adjust the transverse axis of the pixel model, keeping the grip and tip
 // on the same diagonal. The two broad faces and side facets stay aligned.
 // Roll a pixel model around its own diagonal. Tilting about the wrist
 // would move the tip, changing the composition and the point of contact.
 const spin=C.itemAxis(resource)?(gear.facet||0)*Math.PI/180:0;
 const co=Math.cos(spin),si=Math.sin(spin);
 const frame=([u,v,d])=>{
  const forward=reverse?-u:u,delta=(v-forward)*narrow;
  if(!spin)return at(orient([d*handed,v-delta,forward+delta]));
  const axis=(v+forward)*.5,cross=(v-forward)*(.5-narrow);
  const flipped=co*cross+si*d*Math.SQRT1_2;
  return at(orient([(co*d-si*cross*Math.SQRT2)*handed,axis+flipped,axis-flipped]));
 };
 // Keep the grip centered while moving the two outside faces equally.
 const depth=C.clamp((gear.depth??100)*.01,.3,3);
 extrude(frame,t,addFace,style,size*s,cx,cy,thick*s*depth);
 return grip;
};
})();
