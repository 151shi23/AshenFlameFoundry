/* A group lives on a projected ground plane. Each member keeps its own
   foot position, facing and skin. Only the rendered views are shared. */
(() => {
'use strict';
const C=window.CoverStudio;
const d2r=Math.PI/180;
// Keep the pose in the member's coordinate system so changing the
// camera, point target or mirror does not reorient the item in the hand.
C.carryOptions={auto:'跟随动作',up:'举起',out:'向外',across:'横持',low:'放低'};
const carries={up:[-70,-60,-20],out:[42,-60,-100],across:[70,-60,100],low:[70,-40,50]};
C.maxCrowdSize=360;
C.newCrowd=plate=>{
 const [x,y,bottom,top]=plate?.army||[640,184,578,266];
 const g={show:!!plate?.army,shape:'blocks',x,y,bottom,top,shift:0,tilt:0,lean:0,pitch:15,
  rows:42,columns:54,size:74,scatter:0,rankScatter:0,armor:'diamond',secondArmor:'same',trim:'none',trimColor:'redstone',secondTrim:'inherit',secondTrimColor:'inherit',bank:0,item:'none',left:'none',carry:'auto',
  pose:'lineup',angles:{},offsets:{},mirror:false,skin:'steve',skins:['steve','alex','kai','zuri'],
  glint:false,glintAmount:67,secondGlintAmount:null,direction:0,visor:0,lowerShade:0,gap:48,depthCurve:156,farScale:100,blockRows:7,blockCols:6,depthGap:8,
  exposure:100,saturation:100,fade:24,spread:100,perspective:55,sideDepth:0,shieldTurn:10,shieldGlint:false,shieldBrightness:100,cast:18,shield:'#8a57c1',shieldInk:'#ffffff',shieldPattern:'vanilla',shieldText:'MC',
  facing:'fixed',targetX:550,targetY:674,targetId:'hero',variation:0,seed:7531};
 if(plate?.ref==='F001')Object.assign(g,{
  rows:78,columns:98,blockRows:13,blockCols:7,depthGap:8,depthCurve:91,farScale:69,size:89,gap:43,shift:-41,tilt:13,lean:2,pitch:11,cast:54,perspective:94,sideDepth:20,shieldTurn:14,shieldBrightness:157,
  skin:'minutetech',skins:['minutetech','clownpierce'],armor:'netherite',
  angles:{head:[-3,0,0],ra:[-6,15,0],la:[-26,0,3]},visor:71,
  item:'item/netherite_sword',left:'item/shield',shield:'#2d203d',shieldPattern:'circle',
  glint:true,glintAmount:65,direction:354,spread:109,fade:32});
 if(plate?.ref==='S001')Object.assign(g,{
  rows:86,columns:98,blockRows:13,blockCols:7,depthGap:8,depthCurve:88,farScale:81,size:106,gap:52,shift:-44,tilt:27,lean:4,pitch:23,cast:56,perspective:96,sideDepth:32,shieldTurn:23,shieldBrightness:135,
  angles:{head:[-4,0,0],ra:[4,0,0],la:[-23,0,-2]},visor:8,lowerShade:24,skins:['steve','alex','sunny','kai'],skin:'steve',
  item:'item/diamond_sword',left:'item/shield',shield:'#ffffff',shieldPattern:'stripe_middle',shieldInk:'#c068d8',shieldGlint:true,
  glint:false,direction:347,spread:109,fade:8});
 if(plate?.ref==='W011')Object.assign(g,{
  rows:28,columns:134,size:62,shape:'ranks',gap:0,shift:-3,tilt:2,spread:81,fade:31,cast:27,lowerShade:19,pitch:27,perspective:91,angles:{head:[-5,0,0]},
  skin:'steve',skins:['steve','alex','steve','noor'],direction:1});
 return g;
};
C.targetFor=(v,actors=[])=>{
 if(v.facing==='fixed')return null;
 if(v.facing==='actor'){
  const a=actors.find(a=>a.id===v.targetId&&a.visible)||actors.find(a=>a.visible);
  if(a)return {x:a.x,y:a.y,id:a.id,name:a.name};
 }
 return {x:v.targetX,y:v.targetY};
};
// The visible +Z axis is foreshortened by camera pitch. Inverse-project
// the screen vector into each member's local ground plane before atan2.
C.facingAt=(v,x,y,target)=>{
 if(!target||Math.hypot(target.x-x,target.y-y)<.01)return C.turn(v.direction);
 const dx=(target.x-x)*Math.max(.09,Math.abs(Math.sin((v.pitch||0)*d2r)));
 return C.turn(Math.atan2(dx,target.y-y)/d2r);
};
// Both pins represent points on the same ground plane. Account for the
// authored twist of a solo pose so the chest, not the neutral rig, faces it.
const torsoYaw=a=>(a.mirror?-1:1)*C.actorAngles(a).body[1];
const groundPitch=a=>C.clamp(Math.abs(a.pitch),12,80);
C.beginActorAim=a=>{
 const dir=(a.yaw+torsoYaw(a))*d2r;
 const u=Math.sin(dir),v=Math.cos(dir)*Math.sin(groundPitch(a)*d2r);
 const length=245/Math.hypot(u,v);
 Object.assign(a,{facing:'point',targetX:a.x+u*length,targetY:a.y+v*length});
};
C.syncActorFacing=a=>{
 if(a?.facing!=='point'||Math.hypot(a.targetX-a.x,a.targetY-a.y)<.5)return;
 const dir=C.facingAt({pitch:groundPitch(a),direction:a.yaw},a.x,a.y,{x:a.targetX,y:a.targetY});
 a.yaw=C.turn(Math.round((dir-torsoYaw(a))*10)/10);
};
// A foreground audience is composed by the visible roofline of the
// helmets. Its nearest feet sit below the image. Fill the frame with
// successively smaller, staggered rows rather than converging into a wedge.
C.setFormation=(v,shape)=>{
 if(shape===v.shape){v.show=true;return}
 if(shape==='clash'){
  Object.assign(v,{shape,show:true,x:640,y:565,top:570,bottom:672,shift:0,tilt:0,bank:109,lean:0,
   size:183,columns:14,rows:100,spread:100,gap:65,farScale:100,fade:11,variation:0,direction:0,
   facing:'fixed',pitch:5,perspective:12,pose:'run',mirror:false,
   angles:{body:[14,1,1],head:[-15,-5,-2],ra:[-64,4,1],la:[35,0,5],ll:[-47,0,2],rl:[47,0,-1]},
   armor:'diamond',secondArmor:'netherite',secondTrim:'silence',secondTrimColor:'redstone',glint:true,glintAmount:61,cast:19,visor:32,lowerShade:22,
   item:'item/diamond_sword',left:'none'});
 }else if(shape==='terrace'){
  // Keep the first row on the stage. Only rows behind it rise on the wings.
  Object.assign(v,{shape,show:true,x:640,y:246,top:538,bottom:668,shift:0,tilt:0,bank:169,
   size:146,columns:48,rows:7,spread:97,gap:90,farScale:78,fade:15,variation:4,scatter:28,
   facing:'fixed',direction:0,pitch:-9,perspective:32,lean:0,cast:8,visor:36,lowerShade:37});
 }else if(shape==='audience'){
  Object.assign(v,{shape,show:true,x:640,y:322,shift:0,tilt:0,sideDepth:0,top:535,bottom:842,
   rows:6,columns:14,size:244,spread:100,gap:0,farScale:100,fade:17,variation:9,
   facing:'point',direction:180,targetX:640,targetY:248,pitch:17,perspective:68,lean:0,
   pose:'calm',angles:{},item:'none',left:'none',armor:'diamond',glint:false,
   scatter:32,lookUp:13,cast:0,lowerShade:13,visor:0});
 }else{
  if(['audience','clash','terrace'].includes(v.shape)){
   const base=C.newCrowd();
   v.bank=base.bank;v.visor=base.visor;
   if(v.shape==='clash')for(const k of ['lean','glint','item','left','secondArmor','secondTrim','secondTrimColor'])v[k]=base[k];
   for(const k of ['x','y','bottom','top','shift','tilt','pitch','rows','columns','size','gap','farScale','fade','spread','perspective','direction','variation','cast','lowerShade','pose','angles','offsets','facing','targetX','targetY'])v[k]=base[k];
  }
  v.shape=shape;v.show=true;
 }
};
function audience(v,target){
 const out=[],rand=C.random(v.seed),skins=v.skins?.length?v.skins:[v.skin];
 const ratio=C.clamp((v.top-v.y)/Math.max(1,v.bottom-v.y),.12,.98);
 const width=v.size*.46*v.columns*v.spread*.01;
 const scatter=(v.scatter??32)*.01,space=width/v.columns;
 const rowStep=(v.bottom-v.top)/Math.max(1,v.rows-1);
 for(let row=v.rows-1;row>=0;row--){
  const progress=row/Math.max(1,v.rows-1),k=1-progress*(1-ratio);
  const shrink=k*(1+progress*((v.farScale??100)*.01-1));
  const step=space*shrink,gap=v.gap*3.3*k;
  const columns=Math.min(180,Math.ceil(v.columns/shrink));
  const center=v.x+v.shift*k,start=(columns-1)/2;
  const offset=(row%2?.22:-.22)*step;
  for(let i=0;i<columns;i++){
   const x=center+offset+(i-start+(rand()-.5)*scatter)*step+Math.sign(i-start)*gap;
   const y=v.bottom-rowStep*row+(rand()-.5)*scatter*Math.min(v.size*shrink*.38,rowStep*1.6)+v.tilt*.01*(x-center)*k;
   const size=v.size*shrink*(1+(rand()-.5)*scatter*.17);
   const skin=skins[Math.floor(rand()*skins.length)];
   const direction=C.facingAt(v,x,y,target)+(rand()-.5)*v.variation*2;
   if(x+size*.82<0||x-size*.82>1280||y-size*1.5>720||y+size*.15<0)continue;
   out.push({x,y,k,size,row,column:i,skin,direction:C.turn(direction)});
  }
 }
 return out.sort((a,b)=>a.y-b.y);
}
// Oblique rows have a second perspective axis. Keep the aisle centered
// while scaling both column spacing and body height by the same depth.
C.columnScale=(v,u)=>1/C.clamp(1-u*(v.sideDepth||0)/64000,.49,2.1);
// Two fronts approach along the ground from opposite sides. Each row is
// projected about the same vanishing point. The outer columns form tiers.
function clash(v,target){
 const out=[],rand=C.random(v.seed),pool=v.skins?.length?v.skins:[v.skin];
 const height=Math.max(6,v.bottom-v.y),far=C.clamp((v.top-v.y)/height,.033,.95);
 const span=v.size*v.spread/100,edge=span*(.34+v.gap*.0176);
 const stride=span*.65,count=Math.max(2,v.columns),tilt=v.tilt*.01;
 for(let row=v.rows-1;row>=0;row--){
  const z=row/Math.max(1,v.rows-1),k=1/(1+(1/far-1)*z);
  for(let col=count-1;col>=0;col--){
   const side=col%2?1:-1,tier=Math.floor(col/2);
   const lateral=side*(edge+tier*stride);
   const x=v.x+(lateral+v.shift)*k,y=v.y+(height+tilt*lateral-tier*v.bank*.74)*k;
   const size=v.size*k;
   if(x+size<0||x-size>1280||y+size<0||y-size>720)continue;
   const angle=target?C.facingAt(v,x,y,target):v.direction-side*59;
   const skin=pool[Math.floor(rand()*pool.length)];
   out.push({x,y,size,k,row,column:col,skin,side,direction:C.turn(angle+(rand()-.5)*2*v.variation)});
  }
 }
 return out;
}
C.formation=(v,target=null)=>{
 if(v.shape==='clash')return clash(v,target);
 if(v.shape==='audience')return audience(v,target);
 const drawn=[],random=C.random(v.seed),near=Math.max(1,v.bottom-v.y);
 const min=C.clamp((v.top-v.y)/near,.028,.98);
 const {columns,rows}=v,space=v.size*.47*v.spread/100,blocks=v.shape==='blocks';
 const depth=n=>n+(blocks?Math.floor(n/v.blockRows)*v.depthGap:0);
 const length=Math.max(1,depth(rows-1)),gap=v.gap*.034;
 const mixed=v.skins?.length?v.skins:[v.skin];
 const power=blocks?C.clamp((v.depthCurve??156)/100,.65,2.5):1;
 const shrink=C.clamp((v.farScale??100)*.01,.25,1.4)-1;
 const scaleAt=r=>Math.pow(1+depth(r)/length*(Math.pow(min,-1/power)-1),-power);
 for(let row=rows-1;row>=0;row--){
  const k0=scaleAt(row);
  // Full-size front line, tighter groups further back. Keep each block's
  // lanes readable after foreshortening, even at thumbnail resolution.
  const ratio=1+shrink*((1-k0)/(1-min))**1.6;
  const last=blocks?Math.min(rows-1,row+v.blockRows-1-row%v.blockRows):row;
  const k=k0+(scaleAt(last)-k0)*Math.max(0,1-ratio)*.78;
  for(let i=0;i<columns;i++){
   const index=i-(columns-1)/2,side=Math.sign(index);
   let lateral=index;
   if(blocks){
    const group=side*(.5+Math.floor(Math.abs(index)/v.blockCols));
    lateral+=group*gap+(index-group*v.blockCols)*Math.min(0,ratio-1);
   }
   else if(v.shape==='ranks'||v.shape==='terrace')lateral+=side*v.gap*.016;
   const terrace=v.shape==='terrace',lift=terrace?(1-k)/(1-min):1;
   const scatter=terrace?(v.scatter||0)*.01*(.21+.79*lift):v.shape==='ranks'?(v.rankScatter||0)*.01:v.shape==='crowd'?.72:v.shape==='arc'?.11:0;
   // Match centre-to-centre spacing to the smaller distant characters.
   // The nearest feet stay on a common line while upper tiers stagger.
   if(terrace)lateral=lateral*ratio+Math.sign(index)*(row%2?.5:0)*Math.min(1,scatter*4);
   const arc=v.shape==='arc'?1-(index/Math.max(1,columns/2))**2*.44:1;
   const depthX=blocks?C.columnScale(v,lateral*space*k):1;
   const x=v.x+(v.shift+(lateral+(random()-.5)*scatter)*space*depthX)*k;
   const y=v.y+(near*arc+(random()-.5)*v.size*scatter*(terrace?.57*lift:.54))*k+v.tilt*.01*lateral*space*k*k*depthX
    -(v.bank||0)*lift*Math.min(1.2,Math.abs(x-v.x)/640);
   const size=v.size*k*ratio*arc*(1+(random()-.5)*scatter*(terrace?.35:.2))*depthX;
   const skin=mixed[Math.floor(random()*mixed.length)];
   const direction=C.facingAt(v,x,y,target)+(random()-.5)*v.variation*2;
   if(x+size*.84<0||x-size*.84>1280||y-size*1.42>720||y+size*.15<0)continue;
   drawn.push({x,y,k,size,row,column:i,skin,direction:C.turn(direction)});
  }
 }
 // Keep groups in row order. When the vertical drop between neighbours
 // exceeds a hand's width, draw the lower member last. For level rows
 // break the tie with the shield arm so it stays in front of the torso.
 if(blocks||v.shape==='ranks'){
  const slope=v.tilt*.01*space;
  const side=Math.abs(slope)>.108*v.size?-Math.sign(slope):v.mirror||v.item==='item/shield'?-1:1;
  drawn.sort((a,b)=>b.row-a.row||side*(b.x-a.x));
 }else drawn.sort((a,b)=>a.y-b.y);
 return drawn;
};
C.guardActor=(v,skin=v.skin,direction=v.direction,pitch=v.pitch)=>{
 const a=C.blankActor('unit','队员',skin);
 Object.assign(a,{pose:v.pose,angles:v.angles||{},offsets:v.offsets||{},pitch,yaw:direction,roll:-(v.lean||0),mirror:v.mirror,unit:true,
  armorOnly:!!v.armorOnly,trim:v.trim||'none',trimColor:v.trimColor||'redstone',glint:v.glint,glintAmount:v.glintAmount,right:v.item,left:v.left,armor:C.armorSet(v.armor),
  shield:v.shield,shieldText:v.shieldText??'MC',shieldPattern:v.shieldPattern,shieldInk:v.shieldInk,visor:v.visor,lowerShade:v.lowerShade,rim:7});
 if(v.shape==='audience'){
  const j=C.actorAngles(a),[pitch,yaw,roll]=j.head;
  a.angles={...a.angles,head:[pitch-(v.lookUp??13),yaw,roll]};
 }
 const deep=v.armor==='netherite'&&v.glint;
 if(v.armor==='diamond'&&!v.sceneTone)Object.assign(a,v.shape==='audience'?{saturation:111,exposure:104}:{saturation:138,exposure:111});
 if(deep&&!v.sceneTone)Object.assign(a,v.armorOnly?
  {glintColor:'#8338fc',glintDetail:31,glintWash:55}:{glintColor:'#822aff',unitDye:true});
 if(v.shape==='terrace'&&v.armor==='diamond')Object.assign(a,{exposure:88,saturation:111,contrast:106});
 if(v.shape==='clash'){
  Object.assign(a,{glintAmount:deep?v.glintAmount:v.glintAmount*.19,exposure:deep?116:104,saturation:123,glintColor:deep?'#fb1dff':'#5042ff'});
  if(deep)Object.assign(a,{unitDye:false,glintWash:96,glintDetail:51});
 }
 // Fit in a neutral view so the grip turns with the player, including
 // members on opposite sides of an aim point.
 const neutral={...a,yaw:0,roll:0,pitch:0};
 for(const side of ['left','right']){
  if(a[side]==='none')continue;
  const hand=a.hands[side];
  if(v.pose!=='lineup')C.fitHand(neutral,side);
  if(a[side]==='item/shield'){
   const arm=C.actorAngles(a)[side==='left'?'la':'ra'][0],sign=side==='left'?1:-1;
   if(v.pose==='lineup')Object.assign(hand,{pitch:-74-arm,yaw:sign*(v.shieldTurn??10),scale:99});
   else hand.yaw+=sign*((v.shieldTurn??10)-10);
   if(v.shieldHorizontal){
    [hand.pitch,hand.yaw,hand.roll]=C.wristRotation(neutral,side,[1,sign*12,-84],true);
    Object.assign(hand,{scale:89,y:-.7,z:1.4,auto:false});
   }
   Object.assign(hand,{glint:!!v.shieldGlint,shine:deep?105:93,ownTint:true,tint:'#be43ff',brightness:v.shieldBrightness??100});
  }else if(/_sword$/.test(a[side])){
   if(v.pose==='lineup')Object.assign(hand,{pitch:deep?1:7,yaw:side==='right'?-9:9,scale:87});
   Object.assign(hand,{glint:v.glint,brightness:deep?153:103});
   if(v.shape==='terrace'&&v.pose==='run'){
    [hand.pitch,hand.yaw,hand.roll]=C.wristRotation(a,side,[-71,side==='left'?-31:31,4]);
    hand.scale=65;
   }
   if(v.shape==='clash'&&v.pose==='run'){
    [hand.pitch,hand.yaw,hand.roll]=C.wristRotation(a,side,[-55,80,2]);
    Object.assign(hand,{scale:81,brightness:deep?131:108,shine:deep?153:75});
   }
  }
  if(typeof v.carry==='string'&&Object.hasOwn(carries,v.carry)&&a[side]!=='item/shield'){
   const [x,y,z]=carries[v.carry],sign=side==='right'?1:-1;
   [hand.pitch,hand.yaw,hand.roll]=C.wristRotation(neutral,side,[x,y*sign,z*sign]);
   Object.assign(hand,{auto:false,scale:82,glint:v.glint,shine:deep?235:105,brightness:deep?157:107});
   if(deep)Object.assign(hand,{ownTint:true,tint:'#660eff',scale:91});
  }
 }
 a.exposure*=C.clamp((v.exposure??100)/100,.15,2);
 a.saturation*=C.clamp((v.saturation??100)/100,0,2);
 return a;
};
// Preserve the current 1280px preview's orientations for pointer drags.
// Nearest-neighbour cache substitution never affects a final frame.
function viewStyle(v,l){
 return JSON.stringify([C.pack?.key,l,v.shape,v.lookUp,v.armor,v.secondArmor,v.pose,v.angles,v.offsets,v.mirror,v.trim,v.trimColor,v.secondTrim,v.secondTrimColor,v.item,v.left,v.carry,v.shield,v.shieldText,v.shieldPattern,
  v.armorOnly,v.shieldHorizontal,v.shieldInk,v.shieldTurn,v.shieldGlint,v.shieldBrightness,v.lean,v.glint,v.glintAmount,v.secondGlintAmount,v.visor,v.lowerShade,v.exposure,v.saturation,v.cast>0]);
}
function closest(pool,view){
 let best=null,error=42*42;
 for(const candidate of pool||[]){
  const diff=Math.abs(view.bin-candidate.bin);
  const d=Math.min(diff,360-diff)**2+(view.pitch-candidate.pitch)**2;
  if(d<error){error=d;best=candidate.tile;if(!d)break}
 }
 return best;
}
const cache=new Map(),units=new Map();
let atlasArea=0,frameArea=0,previewBank=null;
C.resetCrowdCache=()=>{
 units.clear();cache.clear();atlasArea=frameArea=0;previewBank=null;
};
// Avoid rasterizing the same skin hundreds of times. Quantization only
// affects the tiny pre-rendered impostors, never the saved target or yaw.
function makeCast(sprite){
 const projected=sprite.unitGround;if(!projected)return null;
 const c=C.canvas(88,100),g=c.getContext('2d',{willReadFrequently:true});
 g.save();g.translate(44,4);g.scale(2.1,2.1);g.transform(...projected.transform);
 g.drawImage(projected.mask,0,0);g.restore();
 const gradient=g.createLinearGradient(0,0,0,100);
 gradient.addColorStop(0,'#170e20');gradient.addColorStop(.58,'#1d122186');gradient.addColorStop(1,'#231a2400');
 g.globalCompositeOperation='source-in';g.fillStyle=gradient;g.fillRect(0,0,88,100);
 const out=C.canvas(88,100),ctx=out.getContext('2d',{willReadFrequently:true});ctx.filter='blur(2px)';ctx.drawImage(c,0,0);return out;
}
function figure(v,skin,dir,pitch,nom,light){
 const a=C.guardActor(v,skin,dir,pitch);a.castUnit=v.cast>0;
 const key=JSON.stringify([C.pack?.key,a,nom,light]);
 let result=units.get(key);
 if(result){units.delete(key);units.set(key,result);return result}
 const tile=C.actorRender(a,nom,light);
 const [x,y]=tile.anchors.feet,pad=Math.ceil(nom*.1);
 const image=C.canvas(tile.w+pad*2,tile.h+pad);
 const g=image.getContext('2d',{willReadFrequently:true});
 g.translate(x+pad,y);g.scale(nom/100,nom/100);
 const fill=g.createRadialGradient(0,0,0,0,0,42);
 fill.addColorStop(0,'#12091dfb');fill.addColorStop(.5,'#12091dc2');fill.addColorStop(1,'#12091d00');
 g.save();g.scale(1,.19);g.globalAlpha=.38;g.fillStyle=fill;g.fillRect(-42,-42,84,84);g.restore();
 g.resetTransform();g.drawImage(tile.img,pad,0);
 const area=image.width*image.height+(tile.unitGround?8800:0);
 result={image,fx:x+pad,fy:y,shadow:makeCast(tile),area,nom};
 while(units.size&&(units.size>=256||atlasArea+area>8200000)){
  const oldest=units.keys().next().value;
  atlasArea-=units.get(oldest).area;units.delete(oldest);
 }
 units.set(key,result);atlasArea+=area;return result;
}
// In the reference shots a distant formation receives a different ambient
// fill from the foreground cliff. The user's light changes still reach it.
function formationLight(ref,light){
 const l={...light,occlusion:.21,self:0,castDir:null,shadowLength:100};
 const preset={
  P001:{dir:[0,.97,.2],ambient:1.12,intensity:.85,tint:[246,232,254],fill:[156,192,255],cool:.78},
  S001:{dir:[.05,.98,.22],ambient:1.045,intensity:.87,tint:[216,242,255],fill:[231,173,255],cool:.63},
  F001:{dir:[.06,.93,.36],ambient:.61,intensity:.32,tint:[234,211,255],fill:[238,205,255],cool:.24},
  W011:{dir:[-.21,.91,.36],ambient:.85,intensity:.69,tint:[230,246,255],fill:[246,216,255],cool:.58}
 }[ref];
 if(!preset||!C.plateLight)return l;
 const base=C.lightFor(C.plateLight(C.plateByRef[ref]));
 const adjust=(k,lo,hi)=>C.clamp(preset[k]+light[k]-base[k],lo,hi);
 const delta=(key,max)=>light[key].map((p,i)=>C.clamp(preset[key][i]+p-base[key][i],0,max));
 const dir=light.point?light.dir:light.dir.map((p,i)=>preset.dir[i]+p-base.dir[i]);
 const n=Math.hypot(...dir)||1;
 return {...l,bounce:0,specular:light.specular*.24,dir:dir.map(d=>d/n),tint:delta('tint',255),fill:delta('fill',255),
  ambient:adjust('ambient',.05,1.5),intensity:adjust('intensity',0,2.5),cool:adjust('cool',0,1)};
}
C.crowd=(v,light,scale,ref,actors,interactive=false)=>{
 const target=C.targetFor(v,actors);
 const {mask:ignoreMask,...formation}=v;
 const width=Math.round(1280*scale),key=JSON.stringify([C.pack?.key,formation,light,width,ref,target,interactive]);
 if(cache.has(key))return cache.get(key);
 const result=C.canvas(width,Math.round(width*9/16)),g=result.getContext('2d',{willReadFrequently:true});
 g.scale(scale,scale);g.imageSmoothingEnabled=true;g.imageSmoothingQuality='low';
 const figures=new Map(),drawn=C.formation(v,target);
 const size=interactive?Math.ceil(C.clamp(v.size,94,144)):Math.ceil(C.clamp(v.size*scale,94,258));
 const audienceMode=v.shape==='audience';
 const l=audienceMode?{...light,occlusion:.45,self:0,castDir:null,ambient:C.clamp(light.ambient,.65,.92),intensity:light.intensity*.64,specular:light.specular*.45}:formationLight(ref,light);
 const lens=(v.perspective??0)*.01;
 const skins=new Set(v.skins||[v.skin]).size;
 const dense=drawn.length>160;
 for(const member of drawn){
  const {size:height,skin,direction,x,k}=member;
  // A uniform heading is a world-space angle. The sides of a wide
  // formation reveal different sides of a player and a shield. The target
  // mode already provides screen-relative angles via the inverse projection.
  const heading=direction+(target?0:Math.atan((x-v.x)*lens/749)/d2r);
  const elevation=v.pitch*(1-lens*(1-k));
  const quantum=audienceMode?(interactive?16:8):!dense?1:interactive?(skins>=5?24:12):skins>=5?15:height<36?12:6;
  const bin=target||v.variation||lens?C.turn(Math.round(heading/quantum)*quantum)%360:direction;
  const step=audienceMode?(interactive?10:6):dense?(interactive?16:skins>=5?12:6):1;
  const pitch=lens?Math.round(elevation/step)*step:v.pitch;
  const paired=v.shape==='clash'&&member.side>0;
  const second=!!(paired||(v.shape!=='clash'&&v.secondArmor&&v.secondArmor!=='same'&&x>v.x));
  const styleKey=(second?'other/':'base/')+skin;
  const tag=styleKey+'/'+bin+'/'+pitch;
  let view=figures.get(tag);
  if(!view){view={tag,skin,second,styleKey,bin,pitch,largest:0};figures.set(tag,view)}
  view.largest=Math.max(view.largest,height);
  member.view=view;
 }
 // Share one raster per view. In a large mixed crowd a distant soldier
 // may only cover 12 pixels even at 4K. Avoid allocating a full-height
 // offscreen buffer for every combination of skin, yaw and pitch.
 const budget=interactive?3600000:15500000;
 const many=figures.size*size*size>budget;
 let area=0;
 for(const view of figures.values()){
  view.nom=many?Math.min(size,Math.max(56,Math.ceil(view.largest*scale*1.16/8)*8)):size;
  area+=view.nom*view.nom;
 }
 const factor=Math.min(1,Math.sqrt(budget/Math.max(1,area)));
 const style=viewStyle(v,l),previous=previewBank?.style===style?previewBank:null;
 const next=!interactive&&width===1280?{style,figures,bySkin:new Map()}:null;
 for(const view of figures.values()){
  const nom=Math.max(48,Math.round(view.nom*factor));
  const exact=previous?.figures.get(view.tag)?.tile;
  if(exact?.nom===nom)view.tile=exact;
  if(interactive&&!view.tile&&previous)view.tile=closest(previous.bySkin.get(view.styleKey),view);
  if(!view.tile){
   const unit=view.second?{...v,armor:v.secondArmor==='same'?v.armor:v.secondArmor,
    glintAmount:v.secondGlintAmount??v.glintAmount,
    trim:v.secondTrim&&v.secondTrim!=='inherit'?v.secondTrim:v.trim,
    trimColor:v.secondTrimColor&&v.secondTrimColor!=='inherit'?v.secondTrimColor:v.trimColor,
    mirror:v.shape==='clash'?!v.mirror:v.mirror}:v;
   view.tile=figure(unit,view.skin,view.bin,view.pitch,nom,l);
  }
  if(next){
   if(!next.bySkin.has(view.styleKey))next.bySkin.set(view.styleKey,[]);
   next.bySkin.get(view.styleKey).push(view);
  }
 }
 if(next)previewBank=next;
 if(v.cast>0){
  const power=v.cast*.01;
  for(const {x,y,k,size:height,row,view:{tile}} of drawn){
   if(!tile.shadow||k<.2||v.shape!=='crowd'&&row%3!==0)continue;
   g.save();
   const ratio=height/71;
   g.globalAlpha=power*k;
   g.translate(x,y);g.transform(ratio,0,ratio*(x-v.x)*.001,ratio,0,0);
   g.drawImage(tile.shadow,-44,-4);g.restore();
  }
 }
 for(const {x,y,size:height,k,view:{tile}} of drawn){
  const {image,fx,fy}=tile,factor=height/tile.nom;
  g.globalAlpha=audienceMode?1:1-(1-k)*v.fade/100;
  g.drawImage(image,x-fx*factor,y-fy*factor,image.width*factor,image.height*factor);
 }
 // Darken distant rows in one pass. Fading each sprite separately makes
 // the packed helmets transparent and forces a GPU filter per person.
 if(audienceMode&&v.fade>0&&drawn.length){
  const ratio=C.clamp((v.top-v.y)/Math.max(1,v.bottom-v.y),.12,.98);
  const y=v.top-v.size*ratio*.94;
  const shade=g.createLinearGradient(0,y,0,Math.max(y+1,v.bottom-v.size*.64));
  shade.addColorStop(0,'rgba(4,19,32,'+C.clamp((1-ratio)*v.fade*.012)+')');
  shade.addColorStop(1,'rgba(4,19,32,0)');
  g.save();g.globalCompositeOperation='source-atop';g.fillStyle=shade;
  g.fillRect(0,0,1280,720);g.restore();
 }
 const cost=result.width*result.height;
 while(cache.size&&(cache.size>=3||frameArea+cost>10900000)){
  const id=cache.keys().next().value,old=cache.get(id);
  frameArea-=old.width*old.height;cache.delete(id);
 }
 cache.set(key,result);frameArea+=cost;return result;
};
})();
