/* Water creatures. Thin fins are textured on both sides to keep
   the outline visible when the editor camera moves behind them. */
(() => {
'use strict';
const C=window.CoverStudio;
const dyes=new WeakMap();
function dye(tile,rgb){
 if(!tile)return;
 if(dyes.has(tile))return dyes.get(tile);
 const p=tile.p.slice();
 for(let i=0;i<p.length;i+=4)for(let j=0;j<3;j++)p[i+j]=p[i+j]*rgb[j]/255;
 const t={width:tile.width,height:tile.height,p};dyes.set(tile,t);return t;
}
C.mobAssemblers.push(r=>{
 const {family,species:k,src,pose,a,put,node,root,head,leg,side,legKey,sides,move,wave,clock,tex}=r;
 const swim=wave*move,bend=37*swim;
 if(family==='fish'){
  if(k==='tadpole'){
   put(root,[0,2,1.5],[3,2,3],0,0);
   put(node('tail',[0,2,0],[0,bend,0]),[0,0,-3.5],[0,2,7],0,0);
  }else if(k==='cod'||k==='salmon'){
   const cod=k==='cod',b=node('torso',[0,4,cod?2:7.2],[0,-bend*.35,0]);
   const skull=head([0,0,0],[0,0,0],b);
   put(b,[0,0,cod?-3.5:-4],cod?[2,4,7]:[3,5,8],0,0);
   put(skull,[0,0,1.5],[2,4,3],cod?11:22,0);
   if(cod){
    put(skull,[0,.5,3.5],[2,3,1],0,0);
    put(node('dorsal',[0,2,0],[0,0,0],b),[0,.5,-2],[0,1,6],20,-6);
    put(node('tail',[0,0,-7],[0,bend,0],b),[0,0,-2],[0,4,4],22,3);
   }else{
    const tail=node('tail',[0,0,-8],[0,bend,0],b);
    put(tail,[0,0,-4],[3,5,8],0,13);
    put(node('fluke',[0,0,-8],[0,bend*.36,0],tail),[0,0,-3],[0,5,6],20,10);
    put(b,[0,3.5,-6.5],[0,2,3],2,1);put(tail,[0,3.5,-1],[0,2,4],0,2);
   }
   for(const x of sides){
    const p=node(side(x,'Fin'),[x*(cod?1:1.5),cod?-1:-1.5,0],[0,0,-x*(35+swim*24)],b);
    put(p,[x,0,0],[2,0,2],cod?22:x>0?0:-4,cod?(x>0?4:1):0);
   }
  }else{
   const wide=a.mobLook==='b',h=wide?6:3,y=5;
   const tint=dye(src,wide?[80,202,255]:[255,149,43]),pattern=dye(tex('fish/tropical_'+(wide?'b_pattern_6':'a_pattern_4')),wide?[236,63,158]:[255,255,255]);
   const scales=(p,pos,sz,u,v)=>{
    put(p,pos,sz,u,v,{image:tint});if(pattern)put(p,pos,sz,u,v,{image:pattern,pad:.015});
   };
   scales(root,[0,y,0],[2,h,6],0,wide?20:0);
   scales(node('tail',[0,y,-3],[0,bend,0]),[0,0,wide?-2.5:-3],[0,h,wide?5:6],wide?21:22,wide?16:-6);
   scales(node('dorsal',[0,y+h/2,0]),[0,wide?2:1.5,0],[0,wide?4:3,6],wide?20:10,wide?11:-5);
   if(wide)scales(root,[0,y-5,0],[0,4,6],20,21);
   for(const x of sides)scales(node(side(x,'Fin'),[x,y-(wide?1:.5),0],[0,(45+swim*28)*x,0]),[x,wide?-1:0,0],[2,2,0],2,x>0?12:16);
  }
 }else if(family==='puffer'){
  const small=pose==='small',mid=pose==='medium',h=mid?2.5:4;
  if(small){
   put(root,[0,2,0],[3,2,3],0,27);put(node('tail',[0,2,-1.5]),[0,0,-1.5],[3,0,3],-3,0);
   for(const x of sides){
    put(node(side(x,'Eye'),[x,3.5,1]),[0,0,0],[1,1,1],x>0?28:24,6);
    put(node(side(x,'Fin'),[1.5*x,2,1.5],[0,0,x*18]),[x*.5,0,-1],[1,0,2],25,0);
   }
  }else{
   put(root,[0,5,0],[2*h,2*h,2*h],mid?12:0,mid?22:0);
   for(const x of sides){
    put(node(side(x,'Fin'),[h*x,5+h-1,mid?1.5:2],[0,0,-x*(21+wave*11)]),[x,-.25,0],[2,mid?0:1,2],24,x>0?3:0);
    for(const z of sides){
     put(node(side(x,'Spike',z>0?1:2),[h*x,5,h*z],[0,-x*45*z,0]),[x/2,0,0],[1,h*2,0],z>0?(x>0?1:5):9,17);
     put(node('',[0,5+h*x,h*z],[x*z*45,0,0]),[0,x/2,0],[2*h,1,0],x<0?15:mid?z>0?19:11:z>0?15:23,x<0?20:z>0?17:18);
    }
    if(!mid)put(root,[0,5+x*4.5,0],[8,1,0],15,x>0?17:20);
   }
  }
 }else if(family==='dolphin'){
  const body=node('torso',[0,4,4],[pose==='leap'?-48-wave*16:-swim*13,0,0]);
  put(body,[0,3.5,-6.5],[8,7,13],22,0);
  const skull=head([0,4,3],[0,0,0],body);
  put(skull,[0,-.5,0],[8,7,6],0,0);put(skull,[0,-3,5],[2,2,4],0,13);
  put(node('dorsal',[0,0,0],[60,0,0],body),[0,-2,-10.5],[1,4,5],51,0);
  for(const x of sides)put(node(side(x,'Fin'),[x*2,2,-4],[60,0,x*(-120+swim*16)],body),[0,2,-3.5],[1,4,7],48,20,{mirror:x>0});
  const tail=node('tail',[0,2.5,-11],[-6+swim*21+(pose==='leap'?15:0),0,0],body);
  put(tail,[0,0,-5.5],[4,5,11],0,19);
  put(node('fluke',[0,0,-9],[move*26*Math.sin(clock-.8),0,0],tail),[0,0,-3],[10,1,6],19,20);
 }else if(family==='axolotl'){
  const body=node('torso',[0,4,0],[0,-bend*.3,0]);
  put(body,[0,0,0],[8,4,10],0,11);put(body,[0,.5,-.5],[0,5,9],2,17);
  const skull=head([0,0,5],[0,bend*.5,0],body);
  put(skull,[0,.5,2.5],[8,5,5],0,1,{pad:.001});
  put(node('crest',[0,3,1],[-12+swim*12,0,0],skull),[0,1.5,0],[8,3,0],3,37);
  for(const x of sides){
   put(node(side(x,'Tendril'),[4*x,0,1],[0,9*x,swim*17*x],skull),[x*1.5,1.5,0],[3,7,0],x>0?11:0,40);
   for(const z of sides)put(node(legKey(x,z),[3.5*x,-1,z*3.5+.5],[32-31*x*z*swim,0,50*x],body),[x*.5,-2.5,0],[3,5,0],2,13);
  }
  put(node('tail',[0,0,-5],[0,bend,0],body),[0,.5,-6],[0,5,12],2,19);
 }else if(family==='turtle'){
  const b=node('shell',[0,5,-2],[90,0,0]);
  put(b,[0,-1,-1],[19,20,6],7,37);put(b,[0,0,3.5],[11,18,3],31,1);
  put(head([0,4.5,10]),[0,-1.5,0],[6,5,6],3,0);
  for(const x of sides){
   put(node(side(x,'Flipper'),[5*x,2.3,4],[0,13*x+swim*31*x,swim*21*x]),[6.5*x,0,-.5],[13,1,5],27,x>0?24:30);
   put(node(side(x,'Hindleg'),[3.5*x,1.6,-10],[swim*x*16,-17*x,0]),[0,0,-5],[4,1,10],1,x>0?12:23);
  }
 }else if(family==='frog'){
  const croak=pose==='croak',body=node('torso',[0,2,-4],[move*-15,0,0]);
  put(body,[0,.5,3.5],[7,3,9],3,1);put(body,[0,1,3.5],[7,0,9],23,22);
  const skull=head([0,2,1],[croak?-14:0,0,0],body);
  put(skull,[0,.5,2.5],[7,3,9],0,13);put(skull,[0,1,2.5],[7,0,9],23,13);
  if(croak)put(node('throat',[0,1,5],[0,0,0],body),[0,-.85,1.46],[7,2,3],26,5,{pad:.4+wave*.38});
  for(const x of sides){
   put(node(side(x,'Eye'),[2*x,3,4.5],[0,0,0],skull),[0,0,0],[3,2,3],0,x>0?5:0);
   const arm=node(side(x,'Foreleg'),[4*x,1,6.5],[-move*63,0,x*move*14],body);
   put(arm,[0,-1.5,-.5],[2,3,3],0,x>0?32:38);put(arm,[0,-3,1],[8,0,8],x>0?18:2,40);
   const hip=node(side(x,'Hindleg'),[x*3.5,3,-4],[move*67,0,x*move*14]);
   put(hip,[x*.5,-1.5,0],[3,3,4],x>0?14:0,25);
   put(node(side(x,'Foot'),[x*2,-3,0],[move*17,0,0],hip),[0,0,0],[8,0,8],x>0?2:18,32);
  }
 }else if(family==='nautilus'){
  // The siphon sits behind the shell in the source atlas. Face it
  // towards the scene's forward vector, keeping the shell UV intact.
  const shell=node('shell',[0,8,0],[swim*7,180,0]);
  put(shell,[0,5,-1],[14,10,16],0,0);
  put(shell,[0,-4,-3],[14,8,20],0,26);put(shell,[0,-4,-6],[14,8,0],48,26);
  const skull=head([0,-4.5,pose==='hide'?1:-7.3+move*wave],[0,0,0],shell);
  put(skull,[0,.51,-4],[10,8,14],0,54);put(skull,[0,.51,-7],[10,8,0],0,76);
  put(node('upper',[0,2.51,-7],[swim*17,0,0],skull),[0,0,-2],[10,4,4],54,54,{pad:-.001});
  put(skull,[0,.51,-1.5-7.5],[6,4,4],54,70);
  put(node('jaw',[0,-1.49,-7],[-swim*17,0,0],skull),[0,0,-2],[10,4,4],54,62,{pad:-.001});
 }else if(family==='guardian'){
  const skull=head([0,8,0],[0,-bend*.26,0]);
  put(skull,[0,0,0],[12,12,16],0,0);
  for(const x of sides){
   put(skull,[7*x,0,0],[2,12,12],0,28,{mirror:x>0});put(skull,[0,x*7,0],[12,2,12],16,40);
  }
  put(node('eye',[swim*1.5,pose==='stare'?1:0,8.25],[0,0,0],skull),[0,0,0],[2,2,1],8,0);
  // Twelve diagonal spines. Rotate the Y axis to the bisector of its
  // two adjacent faces. Their tips retract as the tail accelerates.
  const out=pose==='stare'?1.02:.82-move*.23;
  let i=0;
  for(const zero of [0,1,2])for(const x of sides)for(const y of sides){
   const dir=[x,y];dir.splice(zero,0,0);
   const [a,b,c]=dir,rx=Math.asin(c/Math.SQRT2)*180/Math.PI,rz=-Math.atan2(a,b)*180/Math.PI;
   put(node('spike'+(++i),dir.map(v=>v*8*out),[rx,0,rz],skull),[0,0,0],[2,9,2],0,0);
  }
  const tail=node('tail',[0,0,-7],[0,bend,0],skull);
  put(tail,[0,0,-4],[4,4,8],40,0);
  const tip=node('tailTip',[0,0,-7],[0,bend*.72,0],tail);
  put(tip,[0,0,-3.5],[3,3,7],0,54);
  const fin=node('fluke',[0,0,-6],[0,bend*.65,0],tip);
  put(fin,[0,0,-3],[2,2,6],41,32);put(fin,[.5,.5,-7.5],[1,9,9],25,19);
 }else return false;
 return true;
});
})();
