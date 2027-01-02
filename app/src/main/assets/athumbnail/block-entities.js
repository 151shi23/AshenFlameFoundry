// Some Java versions render these with an entity atlas instead of block
// faces. Resolve only known texture paths from the selected local pack.
// No sign text or other block-entity data needs to be read from the save.
(()=>{
'use strict';
const C=window.CoverStudio;
const parts=['west','east','down','up','north','south'];
const direction=f=>Math.max(0,['north','east','south','west'].indexOf(f))*90;
C.blockTileKey=name=>name.startsWith('entity/')?name:'block/'+name;
C.entityPieces=(rules,name,props,compile)=>{
 const bed=name.endsWith('_bed')&&!rules.models.has('red_bed_head');
 const sign=name.endsWith('_sign')&&!rules.models.has('oak_sign_rot_0');
 const chest=['chest','ender_chest','trapped_chest'].includes(name);
 if(!bed&&!sign&&!chest)return null;
 let texture,variant={y:direction(props.facing)},size=64,rotation;
 const pieces=[];
 const add=(from,to,rects,rotate=rotation)=>{
  const faces={};
  for(let n=0;n<6;n++){
   const rect=rects[n];if(!rect)continue;
   const [u,v,w,h,turn]=rect;
   faces[parts[n]]={uv:[u/4,v*16/size,(u+w)/4,(v+h)*16/size],rotation:turn||0};
  }
  pieces.push(compile({from,to,faces,rotation:rotate},variant,()=>texture));
 };
 if(bed){
  const head=props.part==='head',v=head?6:28;
  texture='entity/bed/'+name.slice(0,-4);
  add([0,3,0],[16,9,16],[[0,v,6,16,270],[22,v,6,16,90],[44,22,-16,-16],[6,v,16,16],
   head?[22,6,-16,-6]:null,head?null:[22,28,16,-6]]);
  const foot=x=>[x,3,3,3],z=head?0:13;
  const sides=head?[[53,59,50,56],[56,50,53,59]]:[[50,56,59,53],[59,53,56,50]];
  for(let i=0;i<2;i++){
   const x=i*13,[w,e,n,s]=sides[i];
   add([x,0,z],[x+3,3,z+3],[foot(w),foot(e),[56,0,3,3],null,foot(n),foot(s)]);
  }
 }else if(sign){
  const wall=name.includes('_wall_'),hang=name.includes('_hanging_');
  const wood=name.replace(/(?:_wall)?(?:_hanging)?_sign$/,'');
  size=32;texture='entity/signs/'+(hang?'hanging/':'')+wood;
  variant.y=wall?(direction(props.facing)+180)%360:0;
  if(!wall&&+props.rotation)rotation={axis:'y',origin:[8,8,8],angle:-(+props.rotation%16)*22.5};
  if(hang){
   add([1,0,7],[15,10,9],[[0,14,2,10],[16,14,2,10],[2,22,14,-2],[2,12,14,2],[18,14,14,10],[2,14,14,10]]);
   if(wall)add([0,14,6],[16,16,10],[[0,4,4,2],[20,4,4,2],[20,0,16,4],[4,0,16,4],[24,4,16,2],[4,4,16,2]]);
   if(!wall&&props.attached==='true'){
    add([2,10,8],[14,16,8],[null,null,null,null,[26,6,-12,6],[14,6,12,6]]);
   }else{
    // Two crossing planes per chain. Rotate them around their anchor
    // first, then carry that rotation with the rest of the sign.
    for(const offset of [-5,5])for(const angle of [-45,45]){
     const a=angle*Math.PI/180,x=8+offset*Math.cos(a),z=8+offset*Math.sin(a);
     const [u,v,h,y]=angle===45?(wall?[0,10,2,10]:[0,6,6,10]):[6,wall?8:7,wall?3:4,11];
     add([x-1.5,y,z],[x+1.5,y+h,z],[null,null,null,null,[u+3,v,-3,h],[u,v,3,h]],
      {axis:'y',origin:[8,8,8],angle:(rotation?.angle||0)+angle});
    }
   }
  }else{
   if(!wall)add([22/3,0,22/3],[26/3,28/3,26/3],[[0,16,2,14],[4,16,2,14],[4,14,2,2],null,[6,16,2,14],[2,16,2,14]]);
   const low=wall?13/3:28/3,z=wall?1/3:22/3;
   add([0,low,z],[16,low+8,z+4/3],[[0,2,2,12],[26,2,2,12],[26,0,24,2],[2,0,24,2],[28,2,24,12],[2,2,24,12]]);
  }
 }else{
  // Model the closed lid, lower case and latch. With a double chest each
  // half reaches the shared edge and owns only its half of the latch.
  const side=name==='ender_chest'?'single':props.type;
  const left=side==='left',right=side==='right',wide=left||right;
  const kind=name==='ender_chest'?'ender':name==='trapped_chest'?'trapped':'normal';
  texture='entity/chest/'+kind+(wide?'_'+side:'');
  const x0=right?0:1,x1=left?16:15,width=x1-x0;
  for(const [lo,hi,y] of [[0,10,33],[9,14,14]]){
   const h=hi-lo;
   // This atlas faces south with the lid upside down. Map it to the
   // north-facing block before applying the stored facing direction.
   const area=(x,w)=>[x+w,y+h,-w,-h];
   add([x0,lo,1],[x1,hi,15],[right?null:area(14+width,14),left?null:area(0,14),
    [14+width,y-14,-width,14],[14+2*width,y,-width,-14],area(28+width,width),area(14,width)]);
  }
  const x=left?15:right?0:7,w=wide?1:2;
  add([x,7,0],[x+w,11,1],[right?null:[1+w,5,1,-4],left?null:[0,5,1,-4],[1,0,w,1],[1+w,0,w,1],[2+w,5,w,-4],null]);
 }
 return pieces;
};
})();
