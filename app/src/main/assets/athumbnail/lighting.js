/* Lighting for the still renderer. Light-space depth is shared by self
   shadowing and the cast silhouette. No mask or editor handle is exported. */
(function installLighting(C){
'use strict';
C.installLighting=installLighting;
const {clamp,rgb}=C,deg=Math.PI/180;
const dot=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2];
C.lightDefaults={
 upperFade:0,lowerFade:0,fill:'#afcfff',cool:38,bounce:0,occlusion:52,self:72,specular:42,skyReflection:0,shadowMode:'cast',
 shadowColor:'#100e21',shadow:67,shadowSoft:5,shadowDepth:28,shadowLength:100,contact:76,
 source:'sun',lightX:934,lightY:88,lightZ:390,falloff:14
};
C.lightFor=(l,a)=>{
 const u=l.angle*deg,v=l.elevation*deg;
 let dir=[Math.sin(u)*Math.cos(v),Math.sin(v),Math.cos(u)*Math.cos(v)],power=1,castDir=null;
 if(l.source==='point'){
  const x=l.lightX-(a?.x??640),y=(a?a.y-a.size*.57:360)-l.lightY,z=l.lightZ;
  const dist=Math.max(1,Math.hypot(x,y,z));
  dir=[x/dist,y/dist,z/dist];
  // A lamp below the chin can still be well above the floor.
  if(a)castDir=[x,Math.max(0,a.y-l.lightY),z];
  power=1+(clamp(670/dist,.48,1.85)-1)*l.falloff/100;
 }
 return {dir,castDir,point:l.source==='point',shadowLength:l.shadowLength??100,tint:rgb(l.tint),intensity:l.key/100*power,ambient:l.ambient/100,fill:rgb(l.fill||'#afcfff'),
  cool:(l.cool??38)/100,bounce:(l.bounce??0)/100,occlusion:(l.occlusion??50)/100,self:(l.self??72)/100,specular:(l.specular??42)/100,skyReflection:(l.skyReflection||0)*.01};
};
C.defaultLight=C.lightFor({...C.lightDefaults,angle:-37,elevation:48,tint:'#fff5e6',key:65,ambient:76});
function depthFace(q,proj,zbuf,w,h){
 const [x,y,z]=proj(q.p),[x1,y1,z1]=proj(q.p1),[x2,y2,z2]=proj(q.p2);
 const dx=x1-x,dy=y1-y,ex=x2-x,ey=y2-y,det=dx*ey-dy*ex;
 if(Math.abs(det)<1e-6)return;
 const loX=Math.max(0,Math.floor(Math.min(x,x1,x2,x1+ex))),hiX=Math.min(w,Math.ceil(Math.max(x,x1,x2,x1+ex)));
 const loY=Math.max(0,Math.floor(Math.min(y,y1,y2,y1+ey))),hiY=Math.min(h,Math.ceil(Math.max(y,y1,y2,y1+ey)));
 const [u,v,a,b]=q.uv,t=q.src,m=q.repeat?1:t.width/(q.atlas||64);
 const ds=ey/det,dt=-dy/det;
 for(let j=loY;j<hiY;j++){
  const py=j+.5-y,px=loX+.5-x;
  let s=px*ds-py*ex/det,r=px*dt+py*dx/det;
  for(let i=loX,k=j*w+i;i<hiX;i++,k++,s+=ds,r+=dt){
   if(s<0||s>=1||r<0||r>=1)continue;
   const depth=z+s*(z1-z)+r*(z2-z);
   if(depth<=zbuf[k])continue;
   if(!q.base&&t.p[(Math.floor((v+(q.side?s:r)*b)*m)*t.width+Math.floor((u+s*a)*m))*4+3]<104)continue;
   zbuf[k]=depth;
  }
 }
}
C.shadowMap=(data,dir,scale)=>{
 const [x,y,z]=dir,d=Math.hypot(x,z);
 const I=d>.0001?[z/d,0,-x/d]:[1,0,0],J=d>.0001?[-x*y/d,d,-z*y/d]:[0,0,-1];
 let l=Infinity,t=Infinity,r=-Infinity,b=-Infinity;
 for(const v of data.all){
  const i=dot(v,I),j=dot(v,J);l=Math.min(l,i);r=Math.max(r,i);t=Math.min(t,j);b=Math.max(b,j);
 }
 const f=Math.min(scale,800/Math.max(1,r-l,b-t));
 l-=3/f;t-=3/f;
 const w=Math.ceil((r-l)*f)+3,h=Math.ceil((b-t)*f)+3,depth=new Float32Array(w*h);depth.fill(-Infinity);
 const proj=v=>[(dot(v,I)-l)*f,(dot(v,J)-t)*f,dot(v,dir)];
 for(const q of data.faces)if(dot(q.n,dir)>.00001)depthFace(q,proj,depth,w,h);
 return {proj,w,h,depth,I,J,l,t,f,dir};
};
function lightSurface(q,light,actor){
 const {dir,tint,fill}=light,n=q.n,ld=dot(n,dir);
 if(light.vanilla&&actor.stageBlock){
  const scale=light.level*({top:1,bottom:.5,left:.6,right:.6}[q.name]||.8);
  return {ambient:(light.blockTint||[1,1,1]).map(c=>scale*c),direct:[0,0,0],highlight:[0,0,0],ld:0};
 }
 if(q.interior){
  // Hollow helmets expose the back wall. Let the existing visor slider
  // darken the metal lining when there is no player skin to shade.
  const amount=actor.armorOnly?1.12-.64*clamp((actor.visor??32)*.01):.55;
  const ambient=fill.map(t=>amount*light.ambient*(1-(1-t/255)*light.cool));
  return {ambient,direct:[0,0,0],highlight:[0,0,0],ld:0};
 }
 // A downward-facing skin surface sees little sky. Keep direct light
 // unchanged so an upward light can still illuminate the underside.
 const groundFacing=q.base||(!q.metal&&!q.prop&&q.name==='bottom')?clamp(-n[1]):0;
 const sky=(.935+n[1]*.13)*(1-.45*groundFacing*groundFacing),base=light.ambient*sky*(1-Math.max(0,-ld)*.16);
 // A broad reflector on the camera side can lift the visible arm in
 // a backlit shot without washing out the far side or rotating the cast.
 const reflected=(light.bounce||0)*clamp(1.04*dir[0]*n[0]-.13*n[1]+.58*n[2]);
 const ambient=fill.map((t,i)=>base*(1-(1-t/255)*light.cool)+reflected*(.72+.28*tint[i]/255));
 // A sky card on upward-facing armor reflects the sky even when the
 // sun is below the horizon or behind the figure. Skip held props.
 if(q.slot&&light.skyReflection){
  const skyGain=light.skyReflection*clamp(n[1]*1.45-.13);
  for(let i=0;i<3;i++)ambient[i]+=skyGain*(.5+.5*fill[i]/255);
 }
 const matte=q.metal?.94:1;
 const direct=tint.map(t=>matte*light.intensity*(t/255)*Math.max(0,ld));
 const halfway=Math.max(.01,Math.hypot(dir[0],dir[1],dir[2]+1));
 const spec=Math.pow(clamp((ld+n[2])/halfway),9);
 const fresnel=Math.pow(1-n[2],3);
 const bright=light.intensity*light.specular*(q.metal?92:q.prop?22:9)*spec;
 const highlight=tint.map((t,i)=>t/255*bright+(q.metal?fill[i]*fresnel*light.specular*.18:0));
 // In the End and Nether a dark nonmetal surface otherwise disappears
 // even when it faces a bright sky. Add a broad, grazing-angle reflection
 // in world space. It remains on the visible face, behind normal occluders.
 if(light.skyAxes&&!q.metal&&!actor.stageBlock&&!q.luminous){
  const above=clamp(.34+.67*(n[1]*light.skyAxes[0]+n[2]*light.skyAxes[1]));
  const grazing=(1-Math.abs(n[2]))**2;
  const gain=light.skyReflection*(.25*above+.57*grazing*(.32+.68*above));
  for(let i=0;i<3;i++)highlight[i]+=gain*fill[i];
 }
 return {ambient,direct,highlight,ld};
}
// Bake the character's own colours and UV effects into the navigation
// atlas just once. Directional illumination is applied on the GPU.
const albedoOnly={ambient:[1,1,1],direct:[0,0,0],highlight:[0,0,0],ld:0};
const glintMaps=new WeakMap();
function glossMap(tex){
 if(!tex)return null;
 if(glintMaps.has(tex))return glintMaps.get(tex);
 const values=new Float32Array(tex.width*tex.height);
 for(let i=0;i<values.length;i++)values[i]=Math.max(tex.p[i*4],tex.p[i*4+1],tex.p[i*4+2])*tex.p[i*4+3]/65025;
 const out={v:values,w:tex.width,h:tex.height};
 glintMaps.set(tex,out);return out;
}
const wrap=(x,size)=>Math.floor((x-Math.floor(x))*size);
function gloss(t,u,v,phase){
 // Two oblique samples in the material's coordinates. Each face keeps
 // its own foreshortening, even if a hand turns completely sideways.
 if(!t)return .24;
 const a=wrap(u*.94-v*.34+phase,t.w),b=wrap(v*.94+u*.34+phase*.4,t.h);
 const c=wrap(u*.71+v*.71-phase*.75,t.w),d=wrap(v*.71-u*.71+phase*.22,t.h);
 return t.v[a+b*t.w]*.64+t.v[c+d*t.w]*.36;
}

// A quad cut by the near plane has no finite projected parallelogram.
// Invert its homogeneous basis instead. The two UVs and reciprocal
// depth are affine across scanlines before the perspective divide.
function cutBasis(q,c){
 const {sx,sy,F,f}=c;
 const row=p=>[(p[0]-sx)*f,(sy-p[1])*f,F-p[2]];
 const O=row(q.p),U=row(q.p1).map((v,i)=>v-O[i]),V=row(q.p2).map((v,i)=>v-O[i]);
 const cross=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];
 const d=cross(U,V),s=cross(V,O),t=cross(O,U);
 const det=d[0]*O[0]+d[1]*O[1]+d[2]*O[2];
 if(Math.abs(det)<1e-12)return null;
 return [d,s,t].map(row=>row.map(n=>n/det));
}
// Freeze one of ten damage ticks without recolouring held items. The
// overlay is evaluated only on a visible face, never on transparent texels.
C.hurtMix=(a,q)=>{
 if(a.mob||q.prop||q.hand)return 0;
 if(a.dying&&a.deathRed!==false&&(!q.slot||a.deathArmor))return clamp((a.hurtStrength??42)/100);
 if(!a.hurt||q.slot&&a.hurtArmor===false)return 0;
 const frame=clamp(a.hurtFrame||0,0,9);
 return clamp((a.hurtStrength??42)/100)*(1-(frame/10)**1.6);
};
C.drawRigFace=(q,buf,zBuf,w,h,proj,light,shadow,a,F,emission)=>{
 const hurt=light.albedoOnly?0:C.hurtMix(a,q);
 const litMob=a.mob&&!light.albedoOnly,mobGain=(a.mobLight??100)*.01,mobEmission=(a.mobGlow||0)*.01;
 const inverted=q.hand&&a[q.hand]?.endsWith('_spear');
 const tip=q.hand&&q.glint&&(inverted||a[q.hand]?.endsWith('_sword'))?(a.hands[q.hand].tip||0)*.01:0;
 // Optional two-colour treatment uses the item's actual UVs. Its bright
 // end stays locked to the mesh, including the extruded contour strips.
 const gradient=q.glint&&q.hand&&(inverted||a[q.hand]?.endsWith('_sword'))?(a.hands[q.hand].gradient||0)*.01:0;
 const endTint=gradient?rgb(a.hands[q.hand].endTint||'#ff54af'):null;
 const owner=emission&&q.prop&&q.glint&&q.hand?(q.hand==='right'?1:2):0;
 const parts=proj.parts,region=q.head||q.headPiece?1:q.arm?2:q.prop&&q.hand?3:0;
 const [x0,y0,z0]=proj(q.p),[x1,y1,z1]=proj(q.p1),[x2,y2,z2]=proj(q.p2);
 const ax=x1-x0,ay=y1-y0,bx=x2-x0,by=y2-y0,[x3,y3]=proj(q.p3);
 const clip=proj.clip;
 let cut=null;
 if(clip){
  const nearZ=clip.F-clip.near;
  if(Math.min(q.p[2],q.p1[2],q.p2[2],q.p3[2])>=nearZ)return;
  if(Math.max(q.p[2],q.p1[2],q.p2[2],q.p3[2])>=nearZ){
   cut=cutBasis(q,clip);if(!cut)return;
  }
 }
 const du=F||clip?(F-z0)/(F-z1):1,dv=F||clip?(F-z0)/(F-z2):1;
 const det=ax*by-ay*bx;
 if(!cut&&Math.abs(det)<.0001)return;
 const x0i=cut?0:Math.max(0,Math.floor(Math.min(x0,x1,x2,x3))),x1i=cut?w:Math.min(w,Math.ceil(Math.max(x0,x1,x2,x3)));
 const y0i=cut?0:Math.max(0,Math.floor(Math.min(y0,y1,y2,y3))),y1i=cut?h:Math.min(h,Math.ceil(Math.max(y0,y1,y2,y3)));
 const {ambient,direct,highlight,ld}=light.albedoOnly?albedoOnly:lightSurface(q,light,a);
 const [tu,tv,tw,th]=q.uv,src=q.src,tex=src.p;
 const m=q.repeat?1:src.width/(q.atlas||64);
 const ds=by/det,dt=-ay/det,axz=z1-z0,bxz=z2-z0;
 const receives=ld>.02&&shadow&&light.self>0;
 const P=receives?shadow.proj(q.p):null,S=receives?shadow.proj(q.p1).map((x,i)=>x-P[i]):null,T=receives?shadow.proj(q.p2).map((x,i)=>x-P[i]):null;
 const bias=receives?(.047+1.22*(1-ld)/Math.max(.08,ld)/shadow.f):0;
 const edgeMode=a.glintFaces==='edges',
  edgeChest=edgeMode&&q.slot==='chest'&&q.name==='back';
 const faceGain=q.slot&&(edgeMode||a.glintFaces==='back')&&q.name!=='back'?.035:1;
 const tint=rgb(q.hand&&a.hands[q.hand].ownTint?a.hands[q.hand].tint:a.glintColor||'#8651ff'),power=q.glint?faceGain*(a.glintAmount??60)*.01*(q.hand?(a.hands[q.hand].shine??100)*.01:1):0,phase=(a.glintPhase||0)*.01;
 const lut=power&&glossMap(C.tex?.('misc/enchanted_glint_'+(q.prop?'item':'armor'))||C.tex?.('misc/enchanted_glint_entity'));
 const faceLight=q.head&&!q.metal&&q.name==='front'?(a.faceExposure??100)*.01:1;
 // Selected skin texels participate in the same depth pass as the face.
 const eye=emission&&a.eyeLit&&q.base&&q.head&&q.name==='front'&&!q.metal?rgb(a.eyeInk):null;
 const strength=faceLight*(q.side?.76:1)*(a.exposure??100)/100*(q.hand?(a.hands[q.hand].brightness??100)*.01:1);
 const sat=(a.saturation??100)/100,contrast=(a.contrast??100)/100;
 const enamel=q.metal&&!q.prop&&power?(a.glintWash||0)*power*.009*
  (1-.87*clamp(q.n[1]*1.24))*(1-.28*clamp(ld)):0;
 // A narrow highlight lives only at a solid-to-air edge of the native
 // texture, never on internal texel boundaries. Each strip has its own
 // local directions, so the lit edge changes with the light and wrist.
 const polish=q.hand&&(q.broad||q.side)?(a.hands[q.hand].edgeLight||0)*.01:0;
 const edgeStrength=p=>{
  const axis=p.map((x,i)=>x-q.p[i]);
  return dot(axis,light.dir)/Math.max(.0001,Math.hypot(...axis));
 };
 const acrossU=polish&&!q.side?edgeStrength(q.p1):0,acrossV=polish?edgeStrength(q.p2):0;
 const glintEdge=polish*(.14+.86*light.specular)*(.38+light.intensity);
 const edgeSize=q.side?.145:.145*Math.max(1,src.width/32);
 // Plain faces have constant illumination across each source texel.
 // Reuse the previous opaque result along the scanline. Semitransparent
 // skin layers, shadows and position-dependent effects keep the full path.
 const heat=clip&&light.embers?.length&&!q.luminous?light.embers:null;
 const plain=!heat&&(!litMob||mobGain===1&&!mobEmission)&&!receives&&!power&&!emission&&!polish&&!a.lowerShade&&!q.metal&&!q.shield&&
  !q.luminous&&!gradient&&!tip&&!(q.slot&&src.trimMask&&a.trimLight);
 let previous=-1,copy=0;
 const underHelmet=q.head&&!q.metal&&!a.headItem&&a.armor.helmet!=='none'?(a.visor||0)*.01:0;
 for(let j=y0i;j<y1i;j++){
  const py=j+.5-y0,px=x0i+.5-x0;
  let ss=(px*by-py*bx)/det,tt=(py*ax-px*ay)/det;
  for(let i=x0i,k=j*w+x0i;i<x1i;i++,k++,ss+=ds,tt+=dt){
   let s,t;
   if(cut){
    const px=i+.5-clip.cx,py=j+.5-clip.cy;
    const weight=px*cut[0][0]+py*cut[0][1]+cut[0][2];
    if(weight<=0||weight*clip.near>1)continue;
    s=(px*cut[1][0]+py*cut[1][1]+cut[1][2])/weight;
    t=(px*cut[2][0]+py*cut[2][1]+cut[2][2])/weight;
   }else{
    if(ss<-.00002||tt<-.00002)continue;
    const inv=1/(1+ss*(du-1)+tt*(dv-1));
    s=ss*du*inv;t=tt*dv*inv;
   }
   if(s<-.00001||s>1.00001||t<-.00001||t>1.00001)continue;
   const z=z0+s*axz+t*bxz;
   if(z<=zBuf[k]&&!q.mote)continue;
   const U=tu+tw*clamp(s,.000001,.999999),V=tv+th*clamp(q.side?s:t,.000001,.999999);
   const u=Math.floor(U*m),v=Math.floor(V*m);
   if(u<0||u>=src.width||v<0||v>=src.height)continue;
   const idx=(v*src.width+u)*4,alpha=q.base?255:tex[idx+3];
   if(alpha<12)continue;
   if(parts)parts[k]=region;
   if(q.mote){
    const o=k*4,prior=buf[o+3]*(1-alpha/255),sum=alpha+prior;
    for(let ch=0;ch<3;ch++)buf[o+ch]=(tex[idx+ch]*alpha+buf[o+ch]*prior)/sum;
    buf[o+3]=sum;zBuf[k]=z;continue;
   }
   if(plain&&alpha===255){
    const o=k*4;
    if(idx===previous){
     buf[o]=buf[copy];buf[o+1]=buf[copy+1];buf[o+2]=buf[copy+2];
    }else{
     const lum=tex[idx]*.24+tex[idx+1]*.65+tex[idx+2]*.11;
     for(let ch=0;ch<3;ch++){
      const albedo=lum+(tex[idx+ch]-lum)*sat;
      let val=(albedo*(ambient[ch]+direct[ch])+highlight[ch])*strength;
      if(underHelmet)val+=(light.fill[ch]*.023-val)*underHelmet;
      if(contrast!==1)val=96+(val-96)*contrast;
      if(hurt)val+=((ch?0:255)-val)*hurt;
      buf[o+ch]=val;
     }
     previous=idx;copy=o;
    }
    buf[o+3]=255;zBuf[k]=z;
    if(q.contact&&j>=q.contact.bottom)q.contact.bottom=j+1;
    continue;
   }
   let key=1;
   if(receives){
    const X=P[0]+s*S[0]+t*T[0]-.5,Y=P[1]+s*S[1]+t*T[1]-.5,Z=P[2]+s*S[2]+t*T[2]+bias;
    const i0=Math.floor(X),j0=Math.floor(Y),L=shadow.w,d=shadow.depth,offset=j0*L+i0;
    const fx=X-i0,fy=Y-j0;
    const shade=((d[offset]>Z)*(1-fx)+(d[offset+1]>Z)*fx)*(1-fy)+((d[offset+L]>Z)*(1-fx)+(d[offset+L+1]>Z)*fx)*fy;
    key=1-light.self*shade;
   }
   let glintRim=0;
   if(polish){
    let gain=0;
    if(q.side){
     if(t<edgeSize)gain=(1-t/edgeSize)*clamp(.52-acrossV);
     else if(1-t<edgeSize)gain=(1-(1-t)/edgeSize)*clamp(.52+acrossV);
    }else{
     const x=U-u,y=V-v,stride=src.width*4;
     if(x<edgeSize&&(!u||tex[idx-1]<32))gain=(1-x/edgeSize)*clamp(.39-acrossU);
     if(1-x<edgeSize&&(u===src.width-1||tex[idx+7]<32))gain=Math.max(gain,(1-(1-x)/edgeSize)*clamp(.39+acrossU));
     if(y<edgeSize&&(!v||tex[idx-stride+3]<32))gain=Math.max(gain,(1-y/edgeSize)*clamp(.39-acrossV));
     if(1-y<edgeSize&&(v===src.height-1||tex[idx+stride+3]<32))gain=Math.max(gain,(1-(1-y)/edgeSize)*clamp(.39+acrossV));
    }
    glintRim=glintEdge*gain*(.24+.76*key)*(.72+.46*clamp(ld));
   }
   const target=k*4,opacity=alpha<255&&buf[target+3]===255?alpha/255:1;
   let gleam=0;
   // Follow the item sprite's diagonal, including the exposed side faces.
   const tipU=inverted?1-U/src.width:U/src.width;
   const along=tip||gradient?clamp((tipU+1-V/src.height-.58)*.82):0;
   const fade=gradient?clamp((along-.64)*2.8):0;
   const band=fade*fade*(3-2*fade);
   // A falloff across the blade keeps the native bevel and pixel inlays
    // visible around the highlight. The side facets catch a thinner rim.
    const across=tip?clamp(1-Math.abs((tipU+V/src.height-1)*5)):0;
    const hot=tip*along*along*(q.side?.36+.34*clamp(ld):.68+.42*across);
   if(power){
    const unit=q.repeat?1/src.width:1/21;
    let value=gloss(lut,U*unit,V*unit,phase);
    if(!q.prop&&a.glintDetail<100){
     // Blend the fine atlas with a broad reflection on the same face.
     // Preserve side values, the underlying armor and inlaid pattern.
     const band=.2+.16*clamp(1-Math.abs(((U*.54+V*.31+phase*11)%16)-8)*.17);
     value=band+(value-band)*a.glintDetail*.01;
    }
    gleam=power*(q.prop?.20+.52*value*value:.044+.52*value+.46*value*value)*(.86+.14*key);
   }
   // Keep the center of the backplate legible. Use local texture
   // coordinates so the sheen stays attached when the actor turns.
   // One strong pixel column and a second, dimmer one on either edge.
   // Back faces on the upper arms are only four texels wide.
   const border=Math.floor(Math.min(s,1-s)*Math.abs(tw));
   // A single Java atlas wraps the plank panel, rivets and metal rim.
   // Only the one-texel rim and the iron studs should catch a hard highlight.
   const wood=q.shield&&border>=1&&Math.min(t,1-t)*Math.abs(th)>=1&&
    (a.shieldPattern!=='vanilla'||Math.abs(tex[idx]-tex[idx+2])>9);
   const sheen=wood?.18:1;
   const edgeGain=edgeChest?(Math.abs(tw)<8?.015:border===0?1.24:border===1?.32:.015):1;
   gleam*=edgeGain*(tip?.08+1.85*along:1)*(q.side?.6+.33*clamp(ld):1);
   const fill=1-(1-key)*.115;
   const lum=tex[idx]*.24+tex[idx+1]*.65+tex[idx+2]*.11;
   const height=q.p[1]+(q.p1[1]-q.p[1])*s+(q.p2[1]-q.p[1])*t;
   // A separate low-frequency colour layer is strongest at the crown
   // and boots. It does not increase specular light or cover the pixels
   // of a bare skin or an unenchanted piece.
   const trimLight=q.slot&&src.trimMask&&a.trimLight?src.trimMask[idx>>2]*a.trimLight/25500:0;
   const wash=enamel?clamp(enamel*edgeGain*(edgeChest?.9:.19+.83*clamp(Math.abs(height-5)/16))):0;
   let warmth=0;
   if(heat){
    const x=(q.p[0]-clip.sx+(q.p1[0]-q.p[0])*s+(q.p2[0]-q.p[0])*t)*clip.unit;
    const y=(q.p[1]-clip.sy+(q.p1[1]-q.p[1])*s+(q.p2[1]-q.p[1])*t)*clip.unit;
    const eyeZ=(z-clip.F)*clip.unit;
    for(let i=0;i<heat.length;i++){
     const p=heat[i],X=p[0]-x,Y=p[1]-y,Z=p[2]-eyeZ,r2=X*X+Y*Y+Z*Z;
     if(r2>=49)continue;
     const nd=Math.max(0,(X*q.n[0]+Y*q.n[1]+Z*q.n[2])/Math.sqrt(r2+.02));
     warmth+=p[3]*(1-r2/49)*(.18+.82*nd)/(1+.22*r2);
    }
    warmth=Math.min(1.4,warmth);
   }
   const footShade=a.lowerShade?1-(a.lowerShade*.01)*clamp((14-height)/24):1;
   for(let ch=0;ch<3;ch++){
    const albedo=lum+(tex[idx+ch]-lum)*sat;
    let val=(albedo*(ambient[ch]*fill+direct[ch]*key)+highlight[ch]*key*sheen)*strength;
    if(a.unitDye&&q.metal&&!q.prop){
     const top=clamp(.43+q.n[1]*.06+(height-6)*.048,.285,1.04);
     const hue=ch===0?2.18:ch===1?.78:4.45;
     val=val*(1-power)+hue*top*(val*.75+lum*.54)*power;
    }
    if(gleam&&q.prop){
     // Preserve the highlights of the underlying pixels. The same gleam
     // can tint a dark edge deep blue without turning cyan facets grey.
     const weight=clamp(gleam*(1.1-.5*lum/255),0,1.4);
     const coverage=weight*(1-clamp(val/280));
     val+=tint[ch]*coverage-val*weight*(1-tint[ch]/255)*.26;
     if(hot){
       val+=hot*(.77*lum+47+tint[ch]*.29);
       if(q.side)val+=hot*(17+91*clamp(ld));
      }
    }else if(gleam)val+=gleam*(tint[ch]-val*.32)*(a.unitDye?.28:1);
    if(!a.unit&&q.metal&&!q.prop)val*=.975+clamp(height/21,-.45,1)*.081;
    if(wash)val+=wash*(tint[ch]*(.24+.83*clamp(val/255))-.78*val);
    // Restore the trim's own highlights after the enchantment glaze.
    if(trimLight){
     const trimColor=albedo*(ambient[ch]*fill+direct[ch]*key)*strength+highlight[ch]*key;
     val+=trimLight*(Math.max(trimColor,albedo*.86)*(1.07+.25*clamp(ld))+.18*lum-val);
    }
    if(gradient){
     const hue=tint[ch]*(1-band)+endTint[ch]*band;
     // Modulate a coloured reflection by native luminance and direct
     // light so the flat face, bevel and dark border remain distinct.
     const env=clamp((.86+.46*key+.22*clamp(ld))*strength,.46,1.65);
     const body=(.14*albedo+(.045+lum*.0084)*hue)*env;
     const lightness=hot*(.38*lum+.6*hue+.12*across*lum);
     const art=body*(q.side?.72:1)+lightness+gleam*.21*hue;
     val+=gradient*(art-val);
    }
    if(glintRim)val+=glintRim*(light.tint[ch]*.8+54);
    if(q.crest&&power&&a.hands[q.hand].tip){
     const edge=q.name==='top'?1:q.name==='bottom'?0:1-t;
     val+=edge*edge*a.hands[q.hand].tip*(.75+.5*clamp(ld));
    }
    if(q.luminous)val=albedo*q.luminous*.0125;
    if(warmth)val+=(albedo*.78+56)*warmth*(ch===0?1:ch===1?.32:.07);
    if(litMob)val=val*(q.luminous?1:mobGain)+(albedo*1.35+21.7)*mobEmission;
    if(underHelmet)val+=(fill*light.fill[ch]*.023-val)*underHelmet;
    // Per-character contrast keeps the plate and other actors intact.
    if(contrast!==1)val=96+(val-96)*contrast;
    val*=footShade;
    if(hurt)val+=((ch?0:255)-val)*hurt;
    buf[target+ch]=buf[target+ch]*(1-opacity)+opacity*val;
   }
   buf[target+3]=Math.max(buf[target+3],alpha);zBuf[k]=z;
   if(emission){
    const lit=eye&&Math.floor(t*8)===a.eyeRow-1&&((s>=.125&&s<.375)||(s>=.625&&s<.875));
    emission[k]=lit?4:q.luminous?3:tip&&along<.14?0:owner;
    if(lit)for(let ch=0;ch<3;ch++)buf[target+ch]=Math.max(buf[target+ch],eye[ch]*Math.min(1,a.eyeGlow*.012));
   }
   if(q.contact&&alpha>=64&&j>=q.contact.bottom)q.contact.bottom=j+1;
  }
 }
};
// Small-scale contact occlusion at the joins of cuboids. Ignore a nearly
// coplanar pixel even at grazing view angles to avoid seams in one surface.
C.ambientOcclusion=(buf,z,w,h,sc,power)=>{
 if(!power||sc<2)return;
 const r=Math.max(1,Math.round(sc*.44));
 const near=[r,-r,r*w,-r*w,(r+r*w),(-r+r*w),(-r-r*w),(r-r*w)];
 for(let y=r;y<h-r;y++)for(let i=y*w+r,end=(y+1)*w-r;i<end;i++){
  if(!buf[4*i+3])continue;
  let block=0;
  for(let k=0;k<8;k++){
   const d=z[i+near[k]]-z[i];
   if(d>.55&&d<7)block+=Math.min(1,(d-.55)*1.8)*(1-d/8);
  }
  if(!block)continue;
  const f=1-power*block*.084;
  buf[4*i]*=f;buf[4*i+1]*=f;buf[4*i+2]*=f;
 }
};

// A narrow slit can still let the background through both cutouts in
// a helmet. Keep those pixels transparent. Suppress only their light
// contribution, bounded by the projected helmet and scaled in model units.
function visorGaps(buf,w,sc,[l,t,r,b]){
 if(r<=l||b<=t)return null;
 const span=r-l,mask=new Uint8Array(span*(b-t)),width=Math.max(1,Math.ceil(sc*1.28));
 const scan=(x,y,n,step,inc)=>{
  let start=-1;
  for(let i=0,k=y*w+x,j=(y-t)*span+x-l;i<n;i++,k+=step,j+=inc){
   if(buf[4*k+3]<64)continue;
   if(start>=0&&i-start<=width+1)for(let d=1;d<i-start;d++)mask[j-inc*d]=1;
   start=i;
  }
 };
 for(let y=t;y<b;y++)scan(l,y,span,1,1);
 for(let x=l;x<r;x++)scan(x,t,b-t,w,span);
 return k=>{
  const x=k%w,y=(k/w)|0;
  return x>=l&&x<r&&y>=t&&y<b&&mask[(y-t)*span+x-l];
 };
}
// Scatter edge light into the subject along the direction of the lamp.
// The previous scan line is sufficient. No full-size blur, alpha expansion
// or extra raster per actor. A depth step inside the silhouette (helmet
// opening, chin, collar) is an occlusion boundary, not a light source.
function wrapLight(buf,z,w,h,sc,dx,dy,tint,power,inner,gap){
 const row=Math.abs(dy)>=Math.abs(dx),count=row?h:w,span=row?w:h;
 const main=row?dy:dx,minor=row?dx:dy,sign=main<0?-1:1;
 const slope=minor/Math.max(.001,Math.abs(main)),step=slope<0?-1:1,mix=Math.min(1,Math.abs(slope));
 const stride=row?w:1,walk=row?1:w,offset=sign*stride;
 const decay=Math.exp(-Math.hypot(1,slope)/Math.max(.8,sc*1.35));
 let before=new Float32Array(span),next=new Float32Array(span);
 for(let line=0;line<count;line++){
  const start=(sign>0?count-line-1:line)*stride;
  for(let j=0,k=start;j<span;j++,k+=walk){
   if(buf[k*4+3]<64){next[j]=0;continue}
   const adjacent=j+step,prev=k+offset;
   const a=line===0?Infinity:z[k]-z[prev];
   const b=line===0||adjacent<0||adjacent>=span?Infinity:z[k]-z[prev+step*walk];
   const u=a===Infinity?(line&&gap?.(prev)?0:1):a>2.4?inner*.39:a< -2.4?0:before[j]*decay;
   const v=b===Infinity?(line&&adjacent>=0&&adjacent<span&&gap?.(prev+step*walk)?0:1):b>2.4?inner*.39:b< -2.4?0:before[adjacent]*decay;
   const wrap=next[j]=u+(v-u)*mix;
   if(wrap<.002)continue;
   for(let ch=0;ch<3;ch++){
    const i=k*4+ch;
    buf[i]+=wrap*power*(tint[ch]/255)*(236-.55*buf[i]);
   }
  }
  const tmp=before;before=next;next=tmp;
 }
}
C.lightRim=(buf,z,w,h,sc,a,light,bounds)=>{
 const softEdge=light.edgeGlow&&!a.stageBlock&&!a.modelOnly?light.edgeGlow:0;
 const power=Math.max((a.rim||0)*.01,softEdge);
 const r=(softEdge&&!a.rim?6:a.rimWidth??4)*sc/17;
 const wrap=Math.max(a.rimWrap||0,softEdge*60);
 if((!power||r<=0)&&!wrap)return;
 const gap=bounds?visorGaps(buf,w,sc,bounds):null;
 const inner=clamp((a.rimInner??0)*.01);
 const tint=a.rimTint?rgb(a.rimColor):light.tint;
 const [lx,ly]=light.dir,dir=a.rimSide;
 let u=dir==='left'?-1:dir==='right'?1:lx,v=dir==='left'||dir==='right'?.28:ly;
 const length=Math.hypot(u,v)||1;u/=length;v/=length;
 if(wrap>0){
  if(dir==='all'){
   for(const [dx,dy] of [[1,0],[-1,0],[0,1],[0,-1]])wrapLight(buf,z,w,h,sc,dx,dy,tint,wrap*.006,inner,gap);
  }else wrapLight(buf,z,w,h,sc,u,v?-v:u?0:-1,tint,wrap*.01,inner,gap);
 }
 if(!power||r<=0)return;
 const softness=(a.rimSoft??55)/100;
 const dirs=dir==='all'?[[1,0],[-1,0],[0,1],[0,-1],[.71,.71],[-.71,.71],[.71,-.71],[-.71,-.71]]:
  [[u*.82+v*.57,v*.82-u*.57],[u,v],[u*.82-v*.57,v*.82+u*.57]];
 const offsets=[],unique=new Set(),steps=clamp(Math.ceil(r),1,12);
 for(let s=1;s<=steps;s++)for(let pass=0;pass<dirs.length;pass++){
  const [nx,ny]=dirs[pass],x=Math.round(nx*s*r/steps),y=-Math.round(ny*s*r/steps);
  if(!x&&!y||unique.has(y*w+x))continue;unique.add(y*w+x);
  offsets.push([x,y,(1-softness*(s-1)/steps)*(dir==='all'||pass===1?1:.68)]);
 }
 for(let j=0;j<h;j++)for(let i=0,k=w*j;i<w;i++,k++){
  if(!buf[k*4+3])continue;
  let strong=0;
  for(let n=0;n<offsets.length;n++){
   const V=offsets[n],x=i+V[0],y=j+V[1],idx=y*w+x;
   const edge=x<0||x>=w||y<0||y>=h||(buf[idx*4+3]<64&&!gap?.(idx));
   if(edge||(inner>0&&buf[idx*4+3]>=64&&z[k]-z[idx]>2.9)){
    strong=Math.max(strong,V[2]*(edge?1:.44*inner));
    if(strong>=.7)break;
   }
  }
  if(!strong)continue;
  for(let ch=0;ch<3;ch++){
   const m=k*4+ch;
   buf[m]+=power*strong*(.68*tint[ch]+.22*(255-buf[m]));
  }
 }
};
// Flatten the orthographic light-space silhouette onto the ground. Its origin
// is shared with the model-space sole vertices, including a raised foot.
C.groundMask=(map,low,unview=v=>v)=>{
 const {depth,dir,I,J,f,w,h,l,t}=map;
 const mask=C.canvas(w,h),ctx=mask.getContext('2d',{willReadFrequently:true}),px=ctx.createImageData(w,h);
 for(let i=0;i<depth.length;i++)if(Number.isFinite(depth[i]))px.data[i*4+3]=255;
 ctx.putImageData(px,0,0);
 const D=unview(dir),tangent=Math.max(.001,D[1]);
 const basis=v=>[v[0]-v[1]*D[0]/tangent,v[2]-v[1]*D[2]/tangent];
 const A=basis(unview(I)),B=basis(unview(J));
 const p=[A[0]*l+B[0]*t+low*D[0]/tangent,A[1]*l+B[1]*t+low*D[2]/tangent];
 return {mask,transform:[A[0]/f,A[1]/f,B[0]/f,B[1]/f,...p]};
};
// The lowest point on screen is not the height of the floor in world space.
// Undo camera pitch first. Length changes the projection ray, never the
// width of the contact patch. Anchor the result at the supporting foot.
C.projectGround=(data,lens,light,sc,selfMap)=>{
 const {view,unview}=data;
 const feet=data.soles.map(group=>group.map(unview));
 const base=group=>Math.min(...group.map(p=>p[1]));
 const low=Math.min(...feet.map(base));
 const support=feet.filter(g=>base(g)-low<1.2).flat();
 const x=support.reduce((sum,v)=>sum+v[0],0)/support.length;
 const z=support.reduce((sum,v)=>sum+v[2],0)/support.length;
 const [px,py,pz]=lens.project(view([x,low,z]));
 const [dx,dy,dz]=light.castDir||unview(light.dir);
 const planar=Math.hypot(dx,dz);
 const len=clamp((light.shadowLength??100)/100,.1,2.5);
 const ray=[dx*len,Math.max(.0001,dy,planar*.235),dz*len];
 const mag=Math.hypot(...ray),direction=view(ray.map(x=>x/mag));
 const useSelf=selfMap&&dot(direction,light.dir)>.999999;
 const map=useSelf?selfMap:C.shadowMap(data,direction,clamp(sc*.65,2.3,10));
 const shape=C.groundMask(map,low,unview);
 return {...shape,x,z,offsetX:px-lens.cx,offsetY:lens.low-py,scale:lens.F?lens.F/(lens.F-pz):1};
};
})(window.CoverStudio);
