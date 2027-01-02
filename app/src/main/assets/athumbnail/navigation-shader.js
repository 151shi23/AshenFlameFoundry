// Only interactive 3D previews use this WebGL 2 kernel. It traverses the
// same world and textured sub-boxes as volume.js. Still images, exports,
// thumbnails, saved depth and offline fallback all retain the CPU renderer.
(()=>{
'use strict';
const C=window.CoverStudio;
C.navigationFragment=`#version 300 es
precision highp float;
precision highp int;
precision highp sampler2D;
precision highp sampler3D;
precision highp usampler3D;
precision highp usampler2D;
layout(location=0) out vec4 colour;
uniform float rows;
uniform bool displayFrame,movingSun;
uniform vec2 bank;

uniform usampler3D cells;
uniform usampler3D lamps;
uniform sampler3D shade;
uniform usampler2D columns;
uniform sampler2D tableData;
uniform sampler2D atlas;
uniform sampler2D clouds, vapour;
uniform ivec3 bounds;
uniform vec3 eye, sun, air, sky, tint, bounce, torch;
uniform vec4 camera, lens, grading, direct, water, glow;
uniform vec4 climate, cloudBank, disc, skyOffset;
uniform vec4 endDome;
uniform vec3 weatherOrigin;
uniform float blockBounce;
uniform vec4 horizon; // ground Y and material, fog start, ambient minimum
uniform vec2 pixel, hotspot;
uniform ivec3 special;
uniform int celestial, rainTile, waterTile, cloudStyle, ceiling;
uniform bool vanilla, night, indirect, cloudMap, flow, snow;
uniform float fadeWidth;
const float inf=1e18;
float sat(float a){return clamp(a,0.,1.);}
float hash3(ivec3 p){
 uint n=uint(p.x)*374761393u+uint(p.y)*668265263u+uint(p.z)*1732050807u;
 n=(n^(n>>13))*1274126177u;
 return float(n^(n>>16))*(1./4294967296.);
}
vec4 meta(int i){return texelFetch(tableData,ivec2(i&1023,i>>10),0);}
vec4 pixelAt(vec4 ref,vec2 uv){
 ivec2 size=ivec2(ref.yz);
 ivec2 p=clamp(ivec2(uv*ref.yz),ivec2(0),size-1);
 int i=int(ref.x)+p.y*size.x+p.x;
 return texelFetch(atlas,ivec2(i&2047,i>>11),0)*255.;
}
vec4 tile(int image,vec2 uv,float t,float incidence){
 vec4 ref=meta(image);
 // Match quick-mode nearest mip selection, including the cutout alpha.
 float d=t*ref.y*pixel.x/lens.z;
 if(ref.w>0.&&d>.07){
  float fp=d/max(.12,sqrt(abs(incidence)));
  int n=fp<1.0676?0:fp<2.442?1:fp<4.884?2:fp<9.768?3:fp<19.536?4:5;
  if(n>0)ref=meta(image+min(n,int(ref.w)));
 }
 return pixelAt(ref,uv);
}
bool inside(ivec3 q){return all(greaterThanEqual(q,ivec3(0)))&&all(lessThan(q,bounds));}
int cell(ivec3 q){return int(texelFetch(cells,q.xzy,0).r);}
bool solid(ivec3 q){
 if(!inside(q))return false;
 int id=cell(q);if(id==0)return false;
 ivec2 k=ivec2(meta(id*3).xy);
 return (k.x==0||k.x==5)&&k.y==0;
}
int level(ivec3 q){return inside(q)?int(meta(cell(q)*3+1).w):0;}
float sourceHeight(ivec3 q,int n){return level(q+ivec3(0,1,0))>0?1.:float(n)/9.;}
float corner(ivec3 q){
 float sum=0.,weight=0.;
 for(int a=-1;a<=0;a++)for(int b=-1;b<=0;b++){
  ivec3 p=q+ivec3(a,0,b);
  int n=level(p);if(n==0)continue;
  float h=sourceHeight(p,n);if(h==1.)return 1.;
  float m=n==8?10.:1.;sum+=h*m;weight+=m;
 }
 return sum/max(1.,weight);
}
float waterDelta(vec3 r,vec4 c,vec3 dir,float t){
 vec3 p=r+t*dir;
 return p.y-mix(mix(c.x,c.y,p.x),mix(c.z,c.w,p.x),p.z);
}
// Only mix the fluid interval before a block hit. A submerged stair or
// slab keeps its own depth and dry upper surface.
vec4 fluid(ivec3 q,int n,vec3 dir,float start,float stop,bool prior,int face){
 if(stop<=start+.000001)return vec4(0.);
 float h=sourceHeight(q,n);
 vec3 r=eye-vec3(q);
 bool slope=flow&&h<1.;
 if(slope){
  vec4 c=vec4(corner(q),corner(q+ivec3(1,0,0)),corner(q+ivec3(0,0,1)),corner(q+ivec3(1,0,1)));
  float a=waterDelta(r,c,dir,start),b=waterDelta(r,c,dir,stop);
  if(a>=0.&&b>=0.)return vec4(0.);
  if((a>=0.)!=(b>=0.)){
   float lo=start,hi=stop;
   for(int i=0;i<9;i++){
    float mid=.5*(lo+hi);
    if((waterDelta(r,c,dir,mid)>=0.)==(a>=0.))lo=mid;else hi=mid;
   }
   if(a>=0.){start=(lo+hi)*.5;face=1;}else stop=(lo+hi)*.5;
  }
 }else{
  float cut=(h-r.y)/dir.y;
  if(dir.y<0.){if(cut>start){start=cut;face=1;}}
  else stop=min(stop,cut);
  if(stop<=start+.000001)return vec4(0.);
 }
 vec3 p=r+start*dir;
 vec4 tex=meta(waterTile);
 vec2 uv=vec2(face==0?p.z:p.x,face==1?p.z:1.-p.y);
 uv.y*=min(tex.y,tex.z)/tex.z;
 vec4 col=pixelAt(tex,uv);
 float dist=length(dir);
 float opacity=prior?0.:.24+.18*col.a/255.;
 col.a=sat((1.-(1.-opacity)/(1.+(stop-start)*dist*.215))*water.x);
 col.rgb*=(face==1?1.:face==2?.87:.75)*(night?.5:1.);
 if(water.y>0.&&face==1&&!prior&&dir.y<0.){
  float spec=sat(dot(dir*vec3(1,-1,1),sun)/dist);
  float fresnel=(.075+.77*pow(max(0.,1.+dir.y/dist),4.))*water.y;
  float spot=(42.*pow(spec,40.)+190.*pow(spec,520.))*water.y;
  col.rgb=mix(col.rgb,sky,fresnel)+spot*tint;
  col.a=sat(col.a+fresnel*.36);
 }
 return col;
}
// Sky, weather and cloud coordinates remain anchored in the world.
ivec2 wrap(ivec2 p,ivec2 size){return (p%size+size)%size;}
bool occupied(ivec2 p){
 float d=climate.x;
 bool raw=cloudMap?texelFetch(clouds,wrap(p,textureSize(clouds,0)),0).r>96./255.:hash3(ivec3(p>>1,6))>.67;
 if(d==.5)return raw;
 float detail=hash3(ivec3(p>>1,652));
 return d<.5?raw&&detail<d*2.:raw||detail<(d-.5)*2.;
}
float noise2d(vec2 p,int s){
 ivec2 ij=ivec2(floor(p));vec2 f=fract(p);f=f*f*(3.-2.*f);
 vec4 q=vec4(hash3(ivec3(ij,s)),hash3(ivec3(ij+ivec2(1,0),s)),
             hash3(ivec3(ij+ivec2(0,1),s)),hash3(ivec3(ij+ivec2(1,1),s)));
 return mix(mix(q.x,q.y,f.x),mix(q.z,q.w,f.x),f.y);
}
float billow(vec2 p){
 return .57*noise2d(p,782)+.25*noise2d(p*2.21,787)+.12*noise2d(p*5.67,792)+.06*noise2d(p*12.38,813);
}
// Same world-space density integral as createSky(). Bilinear texture
// filtering replaces four CPU lookups. Even quick frames keep a stable grid.
vec3 cloudVolume(vec3 dir,float d,float start,float end,float radius,float dp,vec3 rgb){
 float span=cloudBank.y-cloudBank.x,len=(end-start)*d;
 int steps=int(clamp(ceil(len/(span*.075+cloudBank.z*.11)),9.,28.));
 float stride=(end-start)/float(steps),weight=stride*d*10.65/span;
 vec3 pos=skyOffset.xyz+(start+stride*.5)*dir,delta=dir*stride;
 float threshold=.846-climate.x*.60,silver=pow(sat(dp),12.);
 float trans=1.,brightness=0.,depth=0.;
 for(int j=0;j<28;j++,pos+=delta){
  if(j>=steps)break;
  vec4 field=textureLod(vapour,pos.xz/(cloudBank.z*108.)+.5/256.,0.);
  float m=field.x-threshold,h=(pos.y-cloudBank.x)/span-.39-.19*field.a;
  float density=m-h*h*1.82;
  if(density<=-.035)continue;
  float facing=sat(.44+h*.93+.55*sun.y*h-1.63*dot(field.gb-128./255.,sun.xz));
  float edge=sat(1.-m*4.1);
  float lit=.052+.64*facing+.42*edge+silver*(.205+.325*edge);
  float a=trans*sat(weight*smoothstep(0.,1.,sat((density+.035)*7.2))*.72);
  brightness+=a*lit;depth+=a*(start+float(j)*stride);trans-=a;
  if(trans<.008)break;
 }
 float alpha=1.-trans;
 if(alpha<.0001)return rgb;
 float scale=sat(depth*d/(radius*alpha)),rain=climate.w;
 float fade=climate.y*alpha*smoothstep(0.,1.,(1.-scale)*1.66);
 float light=(brightness/alpha)*(1.-.56*rain),warm=sat((air.r-air.b)*.006);
 vec3 col=vec3(99,111,144)+light*vec3(162,150,118)+warm*vec3(28,-11,-39)-rain*vec3(33,37,39);
 col*=mix(vec3(.26,.34,.49),vec3(1.),skyOffset.w);
 return mix(rgb,mix(col,air,sat(.025+scale*1.11)),fade);
}
vec3 voidSky(vec3 dir,vec3 rgb){
 if(endDome.x>=0.){
  vec3 a=abs(dir);
  float m=max(a.x,max(a.y,a.z));
  vec2 face=a.y==m?vec2(dir.x,dir.y>0.?-dir.z:dir.z):
   a.z==m?vec2(dir.x,dir.z>0.?dir.y:-dir.y):vec2(dir.x>0.?dir.y:-dir.y,dir.z);
  vec4 tex=pixelAt(meta(int(endDome.x)),fract(8.*face/m));
  rgb=mix(rgb,tex.rgb*(40./255.),tex.a/255.);
 }
 rgb*=endDome.y;
 float dp=dot(dir,sun);
 if(dp>0.&&endDome.w>0.&&endDome.z>=0.){
  float r=max(.000001,length(sun.xz));
  vec2 uv=vec2(dot(dir.xz,vec2(sun.z,-sun.x))/r,sun.y*dot(dir.xz,sun.xz)/r-dir.y*r)/(1.55*dp)+.5;
  if(all(greaterThanEqual(uv,vec2(0)))&&all(lessThan(uv,vec2(1)))){
   vec4 flash=pixelAt(meta(int(endDome.z)),uv);
   rgb+=flash.rgb*flash.a/255.*endDome.w;
  }
 }
 return rgb;
}
vec3 atmosphere(vec3 dir){
 float d=length(dir),e=dir.y/d,rain=climate.w;
 if(horizon.w>0.){
  float back=max(0.,dot(dir.xz,sun.xz)/d);
  vec3 base=mix(sky,air,pow(1.-.91*abs(e),1.52)*(1.+back*back*.42));
  return endDome.y>=0.?voidSky(dir,base):base;
 }
 vec3 rgb=mix(sky,air,pow(1.-sat(dir.y*2.91+.14),1.7));
 if(night&&e>.01&&disc.y>0.){
  float star=hash3(ivec3(floor(dir/d*329.)));
  if(star>.997)rgb+=vec3((star-.997)*620.*disc.y*(1.-rain));
 }
 float dp=dot(dir,sun)/d;
 bool bankSky=cloudStyle==3&&climate.y>0.&&climate.x>0.;
 if(bankSky){
  rgb=mix(sky,air,smoothstep(0.,1.,1.-e*1.55))*(1.-smoothstep(0.,1.,-e*2.4)*.63);
  rgb=mix(rgb,vec3(255.,240.,240.),.2704*skyOffset.w*(1.-rain)*pow(max(dp,0.),7.));
 }
 if(disc.x>0.&&dp>.4){
  float r=max(.000001,length(sun.xz));
  vec2 uv=vec2(dot(dir.xz,vec2(sun.z,-sun.x))/r,dir.y*r-sun.y*dot(dir.xz,sun.xz)/r)/(d*dp*disc.x);
  float halo=disc.z*exp(-7.*dot(uv,uv))*(1.-rain)*disc.w;
  if(bankSky)rgb=mix(rgb,vec3(261.,255.,245.),sat(halo*.0084));
  else rgb+=vec3(1.,.92,.72)*halo;
  uv=vec2(uv.x,-uv.y)+.5;
  if(all(greaterThanEqual(uv,vec2(0)))&&all(lessThan(uv,vec2(1)))){
   if(celestial>=0){
    vec4 tex=pixelAt(meta(celestial),uv);
    float strength=bankSky&&disc.z>18.?mix(.12,1.,smoothstep(92.,238.,tex.r)):1.;
    rgb+=tex.rgb*tex.a/255.*(1.-rain)*disc.w*strength;
   }
   else if(max(abs(uv.x-.5),abs(uv.y-.5))<.135)rgb+=vec3(210,210,206)*(1.-rain)*disc.w;
  }
 }
 if(cloudStyle==0||climate.y<=0.||climate.x<=0.||abs(dir.y)<.00001)return rgb;
 float radius=cloudStyle==3?max(1210.,132.*cloudBank.z):65.*cloudBank.z;
 float t=max(0.,((dir.y>0.?cloudBank.x:cloudBank.y)-skyOffset.y)/dir.y);
 float end=min(radius/d,((dir.y>0.?cloudBank.y:cloudBank.x)-skyOffset.y)/dir.y);
 if(t>=end)return rgb;
 if(cloudStyle==3)return cloudVolume(dir,d,t,end,radius,dp,rgb);
 if(cloudStyle==2){
  t=mix(t,end,.36);
  vec2 p=(skyOffset.xz+dir.xz*t)/(cloudBank.z*5.);
  float n=billow(p),q=sat((n-.79+climate.x*.65)*6.1);
  if(q>0.){
   float m=climate.y*smoothstep(0.,1.,q)*sat((radius-d*t)/(radius*.41));
   float slope=n-billow(p+sun.xz*(.09+cloudBank.w*.018)),beam=max(0.,dp);
   float light=(.82+sat(.4+slope*3.)*.24-.15*q+.31*pow(beam,7.))*(1.-rain*.48);
   float rim=(1.-q)*pow(beam,12.)*62.;
   vec3 col=light*(vec3(152,162,185)+air*vec3(.49,.39,.25))+rim*vec3(1,.7,.47);
   rgb=mix(rgb,col*(night?vec3(.28,.35,.5):vec3(1.)),m);
  }
 }else{
  ivec2 p=ivec2(floor((skyOffset.xz+dir.xz*t)/cloudBank.z)),s=ivec2(sign(dir.xz));
  vec2 change=((vec2(p+max(s,ivec2(0)))*cloudBank.z)-skyOffset.xz)/dir.xz,delta=abs(cloudBank.z/dir.xz);
  float face=dir.y>0.?.86:1.;
  for(int j=0;j<80&&t<end;j++){
   if(occupied(p)){
    float m=climate.y*sat((radius-d*t)/(radius*.38));
    vec3 cloud=(vec3(210,210,211)+air*vec3(.19,.19,.18))*face*(1.-rain*.44);
    return mix(rgb,cloud*(night?vec3(.33,.4,.54):vec3(1.)),m);
   }
   if(change.x<change.y){t=change.x;p.x+=s.x;change.x+=delta.x;face=.69;}
   else{t=change.y;p.y+=s.y;change.y+=delta.y;face=.77;}
  }
 }
 return rgb;
}
float drops(vec3 dir,float t){
 float r=length(dir.xz);if(r<.12)return 0.;
 float angle=atan(dir.x,dir.z)*.15915494309,amount=0.;
 for(int i=0;i<3;i++){
  float n=float(i),z=(2.4+n*4.35)/r;
  if(t>0.&&z>=t)continue;
  vec3 p=eye+dir*z;ivec2 q=ivec2(floor(p.xz));
  if(all(greaterThanEqual(q,ivec2(0)))&&all(lessThan(q,bounds.xz))&&p.y<float(texelFetch(columns,q,0).g))continue;
  vec2 uv=vec2(angle*(snow?5.+n*7.:8.+n*11.)+n*.36,n*.217-(p.y+weatherOrigin.y)/(snow?8.:6.));
  amount+=pixelAt(meta(rainTile),fract(uv)).a/255.*(.78-.21*n);
 }
 return sat(amount*climate.z)*(night?.65:1.);
}
float smaller(vec3 v){return min(v.x,min(v.y,v.z));}
int major(vec3 v){return v.x>=v.y&&v.x>=v.z?0:v.y>=v.z?1:2;}
int minor(vec3 v){return v.x<v.y&&v.x<v.z?0:v.y<v.z?1:2;}
// Metadata keeps the same UV axes and inverse transforms as each Java
// element. Transparent texels leave the next sub-box eligible to win.
bool boxes(ivec4 kind,vec3 offset,vec3 dir,float stop,inout float t,inout int axis,inout vec4 tex){
 float first=stop+.000001;
 int face=0;
 bool visible=false;
 for(int i=0;i<kind.w;i++){
  int ptr=kind.z+i*(kind.x==3?2:17);
  vec4 mn=meta(ptr),mx=meta(ptr+1);
  vec3 o=offset,d=dir;
  if(mn.w!=0.){
   vec4 x=meta(ptr+2),y=meta(ptr+3),z=meta(ptr+4);
   vec4 p=vec4(offset,-1.);
   o=vec3(dot(x,p),dot(y,p),dot(z,p));
   d=vec3(dot(x.xyz,dir),dot(y.xyz,dir),dot(z.xyz,dir));
   d=mix(d,vec3(1e-12),equal(d,vec3(0.)));
  }
  vec3 a=(o+mn.xyz)/d,b=(o+mx.xyz)/d;
  vec3 lo=min(a,b),hi=max(a,b);
  int n=major(lo);
  float enter=lo[n];
  if(enter>=first||enter<t-.00006||enter>smaller(hi))continue;
  if(kind.x>=4){
   int pos=ptr+5+n*4+(d[n]>0.?0:2);
   vec4 u=meta(pos),v=meta(pos+1);
   if(u.w<0.)continue;
   vec3 p=d*enter-o;
   vec2 uv=vec2(p[int(u.x)]*u.y+u.z,p[int(v.x)]*v.y+v.z);
   vec4 c=tile(int(u.w),uv,enter,d[n]);
   if(kind.y==0&&c.a<68.)continue;
   tex=c;
  }
  first=enter;face=n;visible=true;
 }
 if(visible){axis=face;t=first;}
 return visible;
}
// Follow the same discrete column offsets as the cached shadow volume.
// While the sun is rotating only trace visible receivers. Rebuilding and
// uploading every underground voxel per cursor move can stall large worlds.
float beam(ivec3 q){
 vec2 slope=sun.xz/max(.15,sun.y);
 ivec2 base=q.xz-ivec2(floor(float(q.y)*slope));
 int stop=min(ceiling-q.y,123);
 for(int k=1;k<stop;k++){
  int y=q.y+k;
  ivec2 at=base+ivec2(floor(float(y)*slope));
  if(any(lessThan(at,ivec2(0)))||any(greaterThanEqual(at,bounds.xz)))break;
  if(solid(ivec3(at.x,y,at.y)))return float(246-2*k)/255.;
 }
 return 0.;
}
vec3 lightBlock(ivec3 q,int id,int axis,ivec3 stepDir,vec3 rel,vec4 tex,float t,bool plant){
 vec4 mat=meta(id*3+2);
 bool emissive=mat.a>0.&&mat.a!=3.;
 float u=axis==0?rel.z:rel.x,v=axis==1?rel.z:rel.y;
 ivec3 normal=ivec3(0);if(!plant)normal[axis]=-stepDir[axis];
 ivec3 front=q+normal;
 bool valid=inside(front);
 float diffuse=plant?sat(sun.y*.8+.16):sat(dot(vec3(normal),sun));
 int du=u<.5?-1:1,dv=v<.5?-1:1;
 bool a=solid(front+(axis==0?ivec3(0,0,du):ivec3(du,0,0)));
 bool b=solid(front+(axis==1?ivec3(0,0,dv):ivec3(0,dv,0)));
 float ao=plant?1.:clamp(1.-((a?abs(u-.5)*.48:0.)+(b?abs(v-.5)*.48:0.))*direct.w,.24,1.);
 float shadow=vanilla||!valid||front.y>=ceiling?0.:sat((movingSun?beam(front):texelFetch(shade,front.xzy,0).r)*direct.x);
 float fall=tex.a<0.?1.+(hash3(q)-.5)*.115:1.;
 if(any(equal(special,ivec3(id))))fall+=.19+sin(float(q.x+q.z)*.66)*.12;
 float factor=emissive?(mat.a==2.?1.75:1.16):fall*ao*(grading.y+(axis==1?.14:axis==0?-.025:.018)+diffuse*direct.y*(1.-shadow)-shadow*direct.z);
 bool lamp=false;
 int lit=valid?int(texelFetch(lamps,front.xzy,0).r):15;
 float skyLight=float(lit&15)/15.,local=float(lit>>4)/15.;
 if(vanilla){
  float value=plant?1.:axis==1?(stepDir.y<0?1.:.5):axis==0?.6:.8;
  int kind=int(meta(id*3).x);
  if(valid&&(kind==3||kind==4)&&rel[axis]>.001&&rel[axis]<.999&&inside(q)){
   int back=int(texelFetch(lamps,q.xzy,0).r);
   skyLight=max(skyLight,float(back&15)/15.);
   local=max(local,float(back>>4)/15.);
  }
  float daylight=max(horizon.w,(.065+.935*skyLight/(4.-3.*skyLight))*grading.w);
  float warmth=local*local*.95;
  lamp=warmth>daylight&&!emissive;
  factor=value*(.38+.62*ao)*(emissive?1.:max(daylight,warmth));
 }
 float haze=grading.z;
 float extra=horizon.y>0.?max(0.,t-water.z)*.019:0.;
 float fog=clamp((1.-exp(-max(0.,t-horizon.z)*haze*.0085-extra))*(emissive?.34:1.),0.,horizon.y>0.?1.:.87);
 if(fadeWidth>0.&&haze>0.&&t>12.&&inside(q)){
  float f=sat((float(texelFetch(columns,q.xz,0).a)-1.)/fadeWidth);
  fog+=(1.-fog)*(1.-f*f*(3.-2.*f))*sat((t-12.)/17.)*sat(haze*4.);
 }
 vec3 base=tex.a<0.?mat.rgb:tex.rgb;
 vec3 rgb=mix(base*factor*(emissive?vec3(1.):lamp?vec3(1.,.94,.84):tint),air,fog);
 if(mat.a==3.)rgb+=.68*sat((base.r-89.)/141.)*(1.-fog)*blockBounce*(vec3(.64,.68,0.)*base+vec3(72.,21.,4.));
 if(indirect&&!emissive)rgb+=base*grading.y*ao*fall*(1.-fog)*(bounce*(1.-(1.-max(horizon.w,skyLight))*.61)-tint);
 if(valid&&!emissive&&!vanilla)rgb+=base*local*local*.98*ao*(1.-fog)*(1.-.45*diffuse*(1.-shadow))*torch;
 return rgb;
}
void main(){
 // Use one colour attachment. Some drivers recompile the entire ray
 // traversal synchronously on first use of multiple draw buffers.
 bool depthOnly=!displayFrame&&gl_FragCoord.y>rows;
 vec2 pos=vec2(gl_FragCoord.x,depthOnly?gl_FragCoord.y-rows:gl_FragCoord.y)*pixel;
 vec2 planeUV=vec2(pos.x-lens.x,lens.y-pos.y)/lens.z;
 float up=dot(planeUV,bank.yx),across=lens.w*dot(planeUV,vec2(bank.x,-bank.y));
 float forward=camera.w+camera.z*up;
 vec3 dir=vec3(camera.x*forward+camera.y*across,-camera.z+camera.w*up,camera.y*forward-camera.x*across);
 dir=mix(dir,vec3(1e-9),equal(dir,vec3(0.)));
 ivec3 size=ivec3(bounds.x,ceiling,bounds.z);
 ivec3 stepDir=ivec3(sign(dir));
 vec3 edge=max(sign(dir),vec3(0.));
 vec3 entry=((1.-edge)*vec3(size)-eye)/dir;
 int axis=major(entry);
 // At Y=256 a shallow ray can still round to exactly the top boundary
 // after advancing by epsilon. Test the entire box interval first, then
 // snap to a valid entry cell. Never clamp a ray that missed the box.
 float begin=max(0.,entry[axis]),end=smaller((edge*vec3(size)-eye)/dir);
 float t=begin+.00001;
 ivec3 q=begin<end?clamp(ivec3(floor(eye+dir*t)),ivec3(0),size-1):ivec3(-1);
 vec3 next=(vec3(q)+edge-eye)/dir,delta=abs(1./dir);
 vec4 tex=vec4(-1.);
 bool plant=false;
 int id=0,prior=0;
 float visibility=1.;
 vec3 glass=vec3(0.);
 int count=size.x+size.y+size.z+6;
 for(int steps=0;steps<count;steps++){
  if((water.w>0.&&t>water.w)||any(lessThan(q,ivec3(0)))||any(greaterThanEqual(q,size)))break;
  int roof=int(texelFetch(columns,q.xz,0).r);
  if(q.y>roof+1){
   vec2 sub=vec2(q.xz&7);
   vec2 jump=next.xz+delta.xz*mix(sub,7.-sub,edge.xz);
   vec3 farCell=vec3(jump.x,stepDir.y<0?next.y+delta.y*float(q.y-roof):inf,jump.y);
   axis=minor(farCell);t=farCell[axis];
   // Snap the crossed axis to the next bucket; a small slope must still
   // make forward progress at large coordinates on 32-bit float hardware.
   int boundary=axis==1?roof-1:(q[axis]&~7)+(stepDir[axis]>0?8:-1);
   q=ivec3(floor(eye+dir*(t+.00001)));q[axis]=boundary;
   next=(vec3(q)+edge-eye)/dir;
   continue;
  }
  id=cell(q);
  if(id!=0){
   ivec4 kind=ivec4(meta(id*3));
   ivec4 sides=ivec4(meta(id*3+1));
   int startFace=axis;
   float start=t,stop=smaller(next);
   bool visible=true,wet=false;
   tex=vec4(-1.);
   if(kind.x>=3)visible=boxes(kind,vec3(q)-eye,dir,stop,t,axis,tex);
   if(waterTile>=0&&sides.w>0){
    vec4 waterCol=fluid(q,sides.w,dir,start,(kind.y==4||!visible)?stop:t,prior==-1,startFace);
    if(waterCol.a>0.){
     glass+=waterCol.rgb*visibility*waterCol.a;
     visibility*=1.-waterCol.a;wet=true;
    }
    if(kind.y==4)visible=false;
   }
   if(visible&&sides.x<0&&kind.y==0)break;
   if(kind.x==1||kind.x==2){
    float nearest=stop+.000001;
    vec3 o=vec3(q)-eye;
    for(int n=0;n<2;n++){
     if(kind.x==2&&n>0)break;
     float z=kind.x==2?(o.y+.035)/dir.y:n==1?(o.x+o.z+1.)/(dir.x+dir.z):(o.x-o.z)/(dir.x-dir.z);
     if(!(z>=t-.00005&&z<nearest))continue;
     vec3 h=dir*z-o;
     vec2 uv=kind.x==2?h.xz:vec2((h.x-.5)*1.23+.5,1.-h.y);
     if(any(lessThan(uv,vec2(0.)))||any(greaterThanEqual(uv,vec2(1.))))continue;
     vec4 c=tile(sides.x,uv,z,kind.x==2?dir.y:(n==1?dir.x+dir.z:dir.x-dir.z)*.707);
     if(c.a<68.)continue;
     nearest=z;tex=c;
    }
    if(tex.a>=0.){plant=true;t=nearest;axis=1;break;}
   }else if(visible&&sides.x>=0){
    vec3 h=eye+dir*t-vec3(q);
    float u=axis==0?h.z:h.x,v=axis==1?(stepDir.y<0?h.z:1.-h.z):1.-h.y;
    if((axis==0&&stepDir.x<0)||(axis==2&&stepDir.z>0))u=1.-u;
    int image=axis==1?(stepDir.y<0?sides.y:sides.z):sides.x;
    tex=tile(image,vec2(u,v),t,dir[axis]);
    if(kind.y==0&&tex.a>=68.)break;
   }
   if(visible&&kind.y>0&&tex.a>=0.){
    float opacity=tex.a/255.;
    if(prior!=id||kind.y==4){
     if(kind.y<=2&&opacity>.96)break;
     float strength=kind.y==4?(prior==id?.17:.55):kind.y==3?.56:kind.y==2?clamp(opacity,.27,.89):opacity;
     glass+=(axis==1?1.:axis==2?.9:.8)*(night?.48:1.)*visibility*strength*tex.rgb;
     visibility*=1.-strength;
     if(visibility<.018)break;
    }
    prior=id;
   }else prior=wet?-1:0;
   id=0;
  }else prior=0;
  axis=minor(next);
  t=next[axis];next[axis]+=delta[axis];q[axis]+=stepDir[axis];
 }
 if(horizon.y>0.&&dir.y<0.&&eye.y>horizon.x){
  float z=(horizon.x-eye.y)/dir.y;
  vec2 uv=eye.xz+dir.xz*z;
  if(id==0||(z<t-.0001&&(any(lessThan(uv,vec2(0.)))||any(greaterThanEqual(uv,vec2(bounds.xz)))))){
   t=z;id=int(horizon.y);axis=1;plant=false;
   q=ivec3(floor(vec3(uv.x,horizon.x-1.,uv.y)));
   int img=int(meta(id*3+1).y);
   tex=img<0?vec4(-1.):tile(img,vec2(fract(uv.x),1.-fract(uv.y)),t,dir.y);
  }
 }
 if(water.w>0.&&t>water.w)id=0;
 // Write depth during the colour traversal. The camera plane is at .04
 // blocks in both programs, with a small terrain bias at ground contact.
 gl_FragDepth=displayFrame&&id!=0?1.-.04/max(.04,t+max(.012,.001*t)):1.;
 if(depthOnly){
  uint z=floatBitsToUint(id==0?0.:t);
  colour=vec4(uvec4(z,z>>8,z>>16,z>>24)&255u)/255.;
  return;
 }
 vec3 rgb;
 if(id!=0)rgb=lightBlock(q,id,axis,stepDir,eye+t*dir-vec3(q),tex,t,plant);
 else{t=0.;rgb=atmosphere(dir);}
 if(visibility<1.)rgb=glass+rgb*visibility;
 if(rainTile>=0)rgb=mix(rgb,snow?vec3(255.):vec3(168,203,255),drops(dir,t));
 if(glow.w>0.&&!vanilla){
  vec2 v=(pos-hotspot)/glow.w;
  rgb+=exp(-dot(v,v))*glow.rgb;
 }
 colour=vec4(rgb*(grading.x/255.),1.);
}
`;
})();
