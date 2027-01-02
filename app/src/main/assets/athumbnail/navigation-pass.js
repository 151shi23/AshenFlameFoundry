// Runs inside the navigation worker. Its framebuffer contains colour and
// hardware depth for the current viewpoint. Only the finished bitmap travels
// back to the editor. No WebGL object is shared with stills or exports.
(()=>{
'use strict';
window.CoverStudio.navigationPass=function navigationPass(gl,screen){
 const vertex=`#version 300 es
precision highp float;
layout(location=0) in vec3 point;
layout(location=1) in vec3 normal;
layout(location=2) in vec3 tex;
layout(location=3) in vec4 at;
layout(location=4) in vec4 angles;
layout(location=5) in vec4 style;
layout(location=6) in vec4 brightness;
layout(location=7) in vec4 gridOrigin;
layout(location=8) in vec4 gridAtlas;
uniform vec3 eye;
uniform vec4 camera,lens;
uniform vec2 bank;
uniform bool contact;
uniform bool caster;
uniform vec4 shadowOrigin,world;
uniform vec3 response;
uniform vec3 shadowX,shadowY,shadowZ;
out vec3 uv;
out vec3 n;
out vec3 toward;
out vec4 info;
out vec2 groundLight;
out vec3 gridUVW;
flat out vec4 gridTile;
out float opacity;
const float pi=3.14159265;
vec2 rot(vec2 xy,float r){
 float s=sin(r),c=cos(r);
 return vec2(c*xy.x-s*xy.y,s*xy.x+c*xy.y);
}
vec3 view(vec3 p){
 vec2 h=rot(p.xz,camera.x);
 vec3 v=vec3(lens.w*h.x,p.y,h.y);
 v.yz=rot(v.yz,-camera.z);
 return v;
}
vec3 turn(vec3 p,float a){
 p.xz=rot(p.xz,-a);
 p.yz=rot(p.yz,camera.z+angles.y);
 p.xy=rot(p.xy,angles.z);
 return p;
}
void main(){
 vec3 toFoot=at.xyz-eye;
 float face=angles.x;
 // The camera replaces the authored heading, retaining each member's jitter.
 if(style.x>=0.&&dot(toFoot.xz,toFoot.xz)>.000001)face+=atan(-toFoot.x,-toFoot.z)-style.x;
 float yaw=lens.w*(pi+camera.x-face);
 vec3 root=view(toFoot);
 // Only team members that opt into the preview distance have a cutoff.
 // It includes model padding and also applies to picking and shadows.
 bool team=brightness.w==0.;
 if(team&&brightness.z>0.&&root.z>brightness.z){
  gl_Position=vec4(2.,0.,0.,1.);return;
 }
 bool mote=tex.z==5.;
 vec3 local=mote?turn(point-normal,yaw)+normal:turn(point,yaw);
 vec3 v=root+vec3(local.xy,-local.z)*at.w;
 n=mote?vec3(0.,0.,1.):turn(normal,yaw);
 uv=tex;opacity=style.y;
 float castWeight=team?.68:style.z;
 info=vec4(style.w,brightness.x,team?1.:brightness.y,castWeight);
 groundLight=team?vec2(brightness.y,style.z*clamp(1.-.82*point.y/32.,.18,1.)):vec2(1.,-1.);
 if(contact){
  vec2 q=vec2((gl_VertexID==1||gl_VertexID==3)?1.:-1.,gl_VertexID>=2?1.:-1.);
  bool vanilla=world.y>0.;
  float lift=team?0.:brightness.z;
  float radius=team?7.68:vanilla||response.x>=0.?brightness.w:8.3;
  uv=vec3(q,team?0.:vanilla?1.:2.);
  v=view(toFoot+vec3(q.x*radius*at.w,.006-lift,q.y*radius*at.w));
  opacity=castWeight*style.y;
  if(!team){
   if(vanilla)opacity*=max(0.,1.-lift/2.5);
   else if(lift>.65*at.w)opacity=0.;
   if(brightness.w<0.)opacity=0.;
  }
 }
 if(abs(angles.w)>.00001&&root.z>.1&&!contact){
  vec2 foot=root.xy*v.z/root.z;
  v.xy=foot+rot(v.xy-foot,-angles.w);
 }
 if(caster){
  // The same triangle positions and texture cutouts are projected into
  // light space. Screen-space rotation is applied about the same anchor.
  vec3 t=vec3(v.xy,-v.z)-shadowOrigin.xyz;
  gl_Position=vec4(dot(t,shadowX),dot(t,shadowY),-dot(t,shadowZ),1.);
  info.w*=style.y*(world.z>0.?brightness.y:1.);
  opacity=at.w*(response.z>0.?170.:32.)/shadowOrigin.w;
  return;
 }
 gridTile=gridAtlas;gridUVW=vec3(0.);
 if(gridTile.w>0.){
  vec3 worldPos=v;
  worldPos.yz=rot(worldPos.yz,camera.z);
  worldPos.xz=rot(vec2(v.x*lens.w,worldPos.z),-camera.x);
  gridUVW=(worldPos+eye-gridOrigin.xyz)*gridOrigin.w;
 }
 toward=vec3(-v.xy,v.z);
 vec2 xy=vec2(dot(v.xy,bank),dot(v.xy,vec2(-bank.y,bank.x)));
 vec2 clip=vec2(xy.x,-xy.y)*lens.z+v.z*lens.xy;
 gl_Position=vec4(clip/vec2(640.,360.)-v.z,v.z-.08,v.z);
 // Clip triangles in homogeneous space. Never discard geometry by its foot.
}`;
 const fragment=`#version 300 es
precision highp float;
in vec3 uv,n,toward;
in vec4 info;
in vec2 groundLight;
in vec3 gridUVW;
flat in vec4 gridTile;
uniform highp sampler3D irradiance;
in float opacity;
uniform highp sampler2D actors;
uniform vec3 air,dir,tint,fill,blockTint;
uniform vec4 power,world,camera;
uniform vec3 fogRange;
uniform vec2 extra;
uniform vec3 response;
uniform vec4 heaters[8];
uniform int heatersCount;
uniform bool contact;
uniform bool caster;
uniform float shadowAmount,contactPower;
out vec4 color;
void main(){
 if(caster){
  if(texture(actors,uv.xy/vec2(textureSize(actors,0))).a<.33||info.w<=.001)discard;
  // Store blocker depth across two bytes. Leave the other two channels
  // for per-actor shadow strength and a bound on the cast length.
  float d=gl_FragCoord.z*255.;
  color=vec4(floor(d)/255.,fract(d),info.w,opacity);
  return;
 }
 if(contact){
  float r=dot(uv.xy,uv.xy);
  if(r>=1.||opacity<=0.)discard;
  float falloff=uv.z<.5?(1.-r):uv.z<1.5?(.62+max(0.,1.-3.*r)*.25)*pow(1.-r,.55):exp(-3.13*r)*contactPower*.89;
  color=vec4(.035,.038,.083,falloff*opacity*shadowAmount);
  return;
 }
 float facing=dot(n,toward),kind=mod(floor(uv.z+.5),8.);
 if(facing<=0.&&kind!=4.)discard;
 vec4 src=texture(actors,uv.xy/vec2(textureSize(actors,0)));
 if(src.a<.045)discard;
 float h=info.x,warm=info.y*info.y*.95,day=info.z;
 float side=kind==0.?max(0.,-n.y):0.;
 float base=(.935+n.y*.13)*(1.-.45*side*side);
 float direct=dot(n,dir);
 float light=1.,blockLevel=1.;
 bool vanilla=world.y>0.;
 if(vanilla){
  float level=max((.065+.935*h/(4.-3.*h))*world.y,max(fogRange.y,warm));
  blockLevel=level*world.w;
  light=level/world.y;
 }
 float amb=power.x*light*base*(1.-max(-direct,0.)*.16);
 vec3 sky=mix(vec3(1.),fill,power.z);
 float k=power.y*light;
 if(world.z>0.){
  float glow=gridTile.w==0.&&groundLight.y<0.?warm*(1.-h*.65):0.;
  h=max(h,fogRange.y);
  amb=amb*(.48+.52*h)+glow*.52;
  k*=(.12+.88*day)*(.26+.74*h);
  sky=mix(sky,vec3(1.,.73,.44),glow);
 }
 float metal=step(.5,kind)*float(kind!=2.&&kind!=3.);
 vec3 gain=amb*sky+k*tint*max(0.,direct)*(1.-metal*.06);
 float bounce=extra.x+(world.z>0.?clamp(-dir.z*camera.w+dir.y*camera.y,0.,1.)*.155*(.5+.5*day):0.);
 gain+=bounce*clamp(1.04*dir.x*n.x-.13*n.y+.58*n.z,0.,1.)*(.72+.28*tint);
 gain+=metal*extra.y*clamp(n.y*1.45-.13,0.,1.)*(.5+.5*fill);
 float spec=pow(max(dot(n,normalize(dir+vec3(0.,0.,1.00001))),0.),9.);
 vec3 rgb=src.rgb*gain+(k*power.w*spec*(.035+.33*metal))*tint;
 rgb+=metal*fill*power.w*.18*pow(max(0.,1.-n.z),3.);
 if(kind==0.&&fogRange.y>0.&&world.z>0.){
  float above=clamp(.34+.67*(n.y*camera.w+n.z*camera.y),0.,1.),grazing=1.-abs(n.z);
  rgb+=fill*extra.y*(.25*above+.57*grazing*grazing*(.32+.68*above));
 }
 if(facing<0.)rgb=src.rgb*power.x*sky*.55;
 if(vanilla&&kind==2.)rgb=src.rgb*blockTint*blockLevel*(n.y>.5?1.:n.y<-.5?.5:.8);
 // Roll off added light as a surface approaches white; saved block
 // light already contributes to the diffuse term.
 vec3 ember=(rgb*vec3(.54,.21,.05)+vec3(.307,.091,.019))*max(vec3(0.),1.-rgb)*fogRange.z*(1.-.45*warm);
 if(groundLight.y>=0.){
  rgb=rgb*groundLight.x+groundLight.y*ember;
 }else if(gridTile.w>0.){
  vec3 xyz=gridTile.xyz+clamp(gridUVW,vec3(0.),vec3(gridTile.w))+.5;
  vec2 local=texture(irradiance,xyz/vec3(textureSize(irradiance,0))).rg;
  rgb=rgb*(1.-local.r)+local.g*ember;
 }else if(gridTile.w==0.&&heatersCount>0&&kind!=3.){
  float heat=0.;
  for(int i=0;i<8;i++){
   if(i>=heatersCount)break;
   vec3 d=heaters[i].xyz+toward;
   float r=dot(d,d);
   if(r<49.)heat+=heaters[i].w*(1.-r/49.)*(.18+.82*max(0.,dot(n,d)*inversesqrt(r+.02)))/(1.+.22*r);
  }
  rgb+=(src.rgb*.78+vec3(.2196))*min(1.4,heat)*vec3(1.,.32,.07);
 }
 // Emissive layers keep their texture brightness even at zero diffuse gain.
 if(kind==3.)rgb=src.rgb;
 if(response.x>=0.)rgb=rgb*(kind==3.?1.:response.x)+(src.rgb*1.35+vec3(.085))*response.y;
  float reaction=clamp((uv.z-floor(uv.z+.5))*4.,0.,1.);
  rgb=mix(rgb,uv.z>7.5?vec3(1.):vec3(1.,0.,0.),reaction);
 if(kind==5.)rgb=src.rgb;
 float fog=clamp(1.-exp(-max(toward.z-fogRange.x,0.)*world.x*.0085),0.,.87);
 color=vec4(mix(rgb,air,fog),src.a*opacity);
}`;
 const fullscreen=`#version 300 es
out vec2 st;
void main(){
 vec2 v=vec2((gl_VertexID<<1)&2,gl_VertexID&2);
 gl_Position=vec4(v*2.-1.,0.,1.);
 st=vec2(v.x,1.-v.y);
}`;
 const finish=`#version 300 es
precision highp float;
uniform highp sampler2D colourMap;
uniform highp sampler2D sceneDepth,casters;
uniform highp sampler3D tableRGB;
uniform vec3 field,domainMin,domainMax;
uniform vec4 tone,channels;
uniform vec2 castRoll;
uniform float lutAmount;
float blurAt(vec2 xy){
 // Same circle of confusion and clear region as focusPass(). Sampling
 // hardware depth also includes inserted props and every crowd member.
 float diff=1.-field.x*(1.-texture(sceneDepth,xy).r)*25.;
 return clamp(((field.z>0.?diff:abs(diff))-.055)*1.18,0.,1.)*field.y;
}
vec3 defocus(vec3 sharp,vec2 xy){
 float amount=blurAt(xy);
 if(amount<.03)return sharp;
 vec2 radius=vec2(11./1280.,11./720.)*amount;
 vec2 ring=vec2(1.,0.);
 vec3 total=sharp;
 float weight=1.;
 for(int i=0;i<12;i++){
  vec2 q=xy+radius*ring*sqrt((float(i)+.5)/12.);
  float w=smoothstep(.02,.28,blurAt(q)/amount);
  total+=w*texture(colourMap,q).rgb;
  weight+=w;
  ring=mat2(-.73737,.67549,-.67549,-.73737)*ring;
 }
 return mix(sharp,total/weight,min(1.,amount*2.2));
}
vec3 gradeRGB(vec3 rgb){
 vec3 v=clamp(rgb,0.,1.);
 if(castRoll.x>0.){
  float y=dot(v,vec3(.213,.715,.072));
  float spread=max(max(v.x,v.y),v.z)-min(min(v.x,v.y),v.z);
  float extra=channels.y*max(0.,v.g-max(v.r,v.b))+channels.z*max(0.,min(v.r,v.g)-v.b)
   +channels.w*max(0.,min(v.g,v.b)-v.r);
  float vibe=1.+(channels.x-1.)*(1.-spread)+extra*(255./140.);
  v=mix(v,(y+(v-y)*vibe)*tone.rgb*(1.+castRoll.y*(1.-y))+tone.a,castRoll.x);
 }
 if(lutAmount>0.){
  float side=float(textureSize(tableRGB,0).x);
  vec3 xyz=clamp((v-domainMin)/(domainMax-domainMin),0.,1.);
  vec3 lut=texture(tableRGB,(xyz*(side-1.)+.5)/side).rgb;
  v=mix(v,lut,lutAmount);
 }
 return v;
}

uniform vec3 shadowX,shadowY,shadowZ,ink;
uniform vec4 shadowOrigin,lens;
uniform vec2 bank;
uniform float castPower;
float shadeAt(ivec2 uv,float z){
 vec4 v=texelFetch(casters,uv,0);
 float diff=z-v.r-v.g/255.;
 float bias=.00065+.003/shadowOrigin.w;
 return v.b*smoothstep(bias,bias+.00064,diff)*(1.-smoothstep(v.a*1.34,v.a*1.64+.0001,diff));
}
float occlusion(vec3 viewPos){
 vec3 d=viewPos-shadowOrigin.xyz;
 vec3 uv=vec3(dot(d,shadowX),dot(d,shadowY),-dot(d,shadowZ))*.5+.5;
 if(any(lessThan(uv.xy,vec2(.001)))||any(greaterThan(uv.xy,vec2(.999)))||uv.z<0.)return 0.;
 vec2 p=uv.xy*vec2(textureSize(casters,0))-.5,f=fract(p);
 ivec2 q=ivec2(p);
 return mix(mix(shadeAt(q,uv.z),shadeAt(q+ivec2(1,0),uv.z),f.x),
            mix(shadeAt(q+ivec2(0,1),uv.z),shadeAt(q+ivec2(1),uv.z),f.x),f.y);
}
uniform vec4 grade;
uniform vec2 fade;
in vec2 st;
out vec4 color;
void main(){
 vec4 scene=texture(colourMap,st);
 vec3 v=field.y>0.?defocus(scene.rgb,st):scene.rgb;
 if(castPower>0.){
  float z=texture(sceneDepth,st).r;
  if(z<1.){
   float depth=.04/(1.-z);
   vec2 q=(st*vec2(1280.,720.)-lens.xy)*vec2(1.,-1.)/lens.z;
   vec3 p=vec3(dot(q,vec2(bank.x,-bank.y)),dot(q,bank.yx),-1.)*depth;
   v=mix(v,ink,min(.8,occlusion(p)*castPower*.784*mix(.52,1.,scene.a)));
  }
 }
 if(grade.w>0.){
  vec2 u=vec2(.006,.011),t=vec2(u.x,-u.y);
  vec3 glow=(texture(colourMap,st+u).rgb+texture(colourMap,st-u).rgb
    +texture(colourMap,st+t).rgb+texture(colourMap,st-t).rgb)*.25;
  v+=(1.-v)*max(glow*1.38-.32,0.)*grade.w;
 }
 float edge=smoothstep(194.,794.,length((st-.5)*vec2(1280.,1091.)));
 v=mix(v,vec3(.027,.047,.11),grade.z*edge);
 v*=1.-fade.x*(1.-smoothstep(0.,.203,st.y))-fade.y*smoothstep(.707,1.,st.y);
 v=(v-.5)*grade.x+.5;
 v=mix(vec3(dot(v,vec3(.213,.715,.072))),v,grade.y);
 color=vec4(gradeRGB(v),1.);
}`;
 function pipeline(vert,frag){
  const program=gl.createProgram(),locations=new Map();
  for(const [type,source] of [[gl.VERTEX_SHADER,vert],[gl.FRAGMENT_SHADER,frag]]){
   const s=gl.createShader(type);
   gl.shaderSource(s,source);gl.compileShader(s);gl.attachShader(program,s);gl.deleteShader(s);
  }
  gl.linkProgram(program);
  const loc=name=>{
   if(!locations.has(name))locations.set(name,gl.getUniformLocation(program,name));
   return locations.get(name);
  };
  return {program,bind:()=>gl.useProgram(program),
   set:(name,...v)=>gl['uniform'+v.length+'f'](loc(name),...v),
   flag:(name,v)=>gl.uniform1i(loc(name),+v)};
 }
 const mesh=pipeline(vertex,fragment),post=pipeline(fullscreen,finish);
 const texture=()=>{
  const t=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,t);
  for(const k of [gl.TEXTURE_MAG_FILTER,gl.TEXTURE_MIN_FILTER])gl.texParameteri(gl.TEXTURE_2D,k,gl.NEAREST);
  for(const k of [gl.TEXTURE_WRAP_S,gl.TEXTURE_WRAP_T])gl.texParameteri(gl.TEXTURE_2D,k,gl.CLAMP_TO_EDGE);
  return t;
 };
 gl.activeTexture(gl.TEXTURE0+12);
 const material=texture(),scene=texture(),fb=gl.createFramebuffer(),depth=texture();
 gl.activeTexture(gl.TEXTURE0+15);
 const tableRGB=gl.createTexture();
 gl.bindTexture(gl.TEXTURE_3D,tableRGB);
 for(const k of [gl.TEXTURE_MAG_FILTER,gl.TEXTURE_MIN_FILTER])gl.texParameteri(gl.TEXTURE_3D,k,gl.LINEAR);
 for(const k of [gl.TEXTURE_WRAP_S,gl.TEXTURE_WRAP_T,gl.TEXTURE_WRAP_R])gl.texParameteri(gl.TEXTURE_3D,k,gl.CLAMP_TO_EDGE);
 gl.texImage3D(gl.TEXTURE_3D,0,gl.RGB16F,1,1,1,0,gl.RGB,gl.FLOAT,null);
 function uploadTable(table){
  gl.activeTexture(gl.TEXTURE0+15);
  gl.bindTexture(gl.TEXTURE_3D,tableRGB);
  const n=table?.size||1;
  gl.texImage3D(gl.TEXTURE_3D,0,gl.RGB16F,n,n,n,0,gl.RGB,gl.FLOAT,table?.data||null);
  post.bind();post.set('domainMin',...(table?.min||[0,0,0]));post.set('domainMax',...(table?.max||[1,1,1]));
 }
 const lightGrid=gl.createTexture(),anchors=gl.createBuffer();
 let hasFields=false;
 gl.activeTexture(gl.TEXTURE0+13);gl.bindTexture(gl.TEXTURE_3D,lightGrid);
 for(const k of [gl.TEXTURE_MAG_FILTER,gl.TEXTURE_MIN_FILTER])gl.texParameteri(gl.TEXTURE_3D,k,gl.LINEAR);
 for(const k of [gl.TEXTURE_WRAP_S,gl.TEXTURE_WRAP_T,gl.TEXTURE_WRAP_R])gl.texParameteri(gl.TEXTURE_3D,k,gl.CLAMP_TO_EDGE);
 gl.texImage3D(gl.TEXTURE_3D,0,gl.RG8,1,1,1,0,gl.RG,gl.UNSIGNED_BYTE,null);
 function uploadFields(fields){
  hasFields=!!fields;
  if(hasFields){
   gl.activeTexture(gl.TEXTURE0+13);gl.bindTexture(gl.TEXTURE_3D,lightGrid);
   gl.texImage3D(gl.TEXTURE_3D,0,gl.RG8,fields.w,fields.h,fields.d,0,gl.RG,gl.UNSIGNED_BYTE,fields.texels);
   gl.bindBuffer(gl.ARRAY_BUFFER,anchors);
   gl.bufferData(gl.ARRAY_BUFFER,fields.attributes,gl.DYNAMIC_DRAW);
  }
  for(let i=7;i<=8;i++){
   if(hasFields){gl.enableVertexAttribArray(i);gl.vertexAttribDivisor(i,1)}
   else{gl.disableVertexAttribArray(i);gl.vertexAttrib4f(i,0,0,0,0)}
  }
 }
 const verts=gl.createBuffer(),instances=gl.createBuffer(),vao=gl.createVertexArray();
 let width=0,height=0,groups=[],ready=false;
 function validate(){
  if(ready)return;
  for(const {program} of [mesh,post]){
   if(!gl.getProgramParameter(program,gl.LINK_STATUS)){
    const errors=gl.getAttachedShaders(program).map(s=>gl.getShaderInfoLog(s)).join(' ');
    throw Error(errors+gl.getProgramInfoLog(program));
   }
  }
  ready=true;
 }
 function buffer(w,h){
  validate();
  gl.bindFramebuffer(gl.FRAMEBUFFER,fb);
  if(width!==w||height!==h){
   screen.width=width=w;screen.height=height=h;
   gl.activeTexture(gl.TEXTURE0+12);gl.bindTexture(gl.TEXTURE_2D,scene);
   gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA8,w,h,0,gl.RGBA,gl.UNSIGNED_BYTE,null);
   gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,scene,0);
   gl.activeTexture(gl.TEXTURE0+13);gl.bindTexture(gl.TEXTURE_2D,depth);
   gl.texImage2D(gl.TEXTURE_2D,0,gl.DEPTH_COMPONENT24,w,h,0,gl.DEPTH_COMPONENT,gl.UNSIGNED_INT,null);
   gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.DEPTH_ATTACHMENT,gl.TEXTURE_2D,depth,0);
   if(gl.checkFramebufferStatus(gl.FRAMEBUFFER)!==gl.FRAMEBUFFER_COMPLETE)throw Error('No scene depth buffer');
  }
  gl.viewport(0,0,w,h);gl.enable(gl.DEPTH_TEST);gl.depthFunc(gl.ALWAYS);
 }
 function refresh(data){
  groups=data.groups;
  if(Object.hasOwn(data,'table'))uploadTable(data.table);
  gl.bindVertexArray(vao);uploadFields(data.fields);
  gl.bindBuffer(gl.ARRAY_BUFFER,instances);gl.bufferData(gl.ARRAY_BUFFER,data.instances,gl.DYNAMIC_DRAW);
  if(!data.vertices)return;
  gl.bindBuffer(gl.ARRAY_BUFFER,verts);gl.bufferData(gl.ARRAY_BUFFER,data.vertices,gl.STATIC_DRAW);
  for(let i=0;i<3;i++){
   gl.enableVertexAttribArray(i);
   gl.vertexAttribPointer(i,3,gl.FLOAT,false,36,i*12);
  }
  for(let i=3;i<7;i++){gl.enableVertexAttribArray(i);gl.vertexAttribDivisor(i,1)}
  gl.activeTexture(gl.TEXTURE0+12);gl.bindTexture(gl.TEXTURE_2D,material);
  gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA8,data.w,data.h,0,gl.RGBA,gl.UNSIGNED_BYTE,data.pixels);
 }
 // Texture unit 12 holds surface colour, 13 the camera depth and 14
 // the light-space mask. None is read back across the worker boundary.
 const side=1024,shadowBuffer=gl.createFramebuffer(),shadowZ=gl.createRenderbuffer();
 gl.activeTexture(gl.TEXTURE0+14);
 const casters=texture();
 gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA8,1,1,0,gl.RGBA,gl.UNSIGNED_BYTE,null);
 let shadowReady=false;
 function lightSpace(cam,box,dir,bank,lens){
  const [x,y,z,r]=box,dx=x-cam.pos[0],dy=y-cam.pos[1],dz=z-cam.pos[2];
  const rad=Math.PI/180,yaw=cam.yaw*rad,pitch=cam.pitch*rad;
  const u=Math.cos(yaw),v=Math.sin(yaw),s=Math.sin(pitch),c=Math.cos(pitch);
  const horizontal=(dx*u-dz*v)*lens[3],forward=dx*v+dz*u;
  const centre=[horizontal,c*dy+s*forward,s*dy-c*forward,r];
  const [a,b,g]=dir,len=Math.hypot(a,g),l=len>.0001?g/len:1,k=len>.0001?-a/len:0;
  const inverse=1/r;
  for(const p of [mesh,post]){
   p.bind();
   p.set('shadowOrigin',...centre);
   p.set('shadowX',l*inverse,0,k*inverse);
   p.set('shadowY',b*k*inverse,(g*l-a*k)*inverse,-b*l*inverse);
   p.set('shadowZ',a*inverse,b*inverse,g*inverse);
  }
  post.set('bank',...bank);post.set('lens',...lens);
 }
 function lightBuffer(){
  gl.bindFramebuffer(gl.FRAMEBUFFER,shadowBuffer);
  if(!shadowReady){
   gl.activeTexture(gl.TEXTURE0+14);gl.bindTexture(gl.TEXTURE_2D,casters);
   gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA8,side,side,0,gl.RGBA,gl.UNSIGNED_BYTE,null);
   gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,casters,0);
   gl.bindRenderbuffer(gl.RENDERBUFFER,shadowZ);
   gl.renderbufferStorage(gl.RENDERBUFFER,gl.DEPTH_COMPONENT16,side,side);
   gl.framebufferRenderbuffer(gl.FRAMEBUFFER,gl.DEPTH_ATTACHMENT,gl.RENDERBUFFER,shadowZ);
   if(gl.checkFramebufferStatus(gl.FRAMEBUFFER)!==gl.FRAMEBUFFER_COMPLETE)throw Error('No shadow depth buffer');
   shadowReady=true;
  }
  gl.viewport(0,0,side,side);gl.depthMask(true);
  gl.clearColor(0,0,0,0);gl.clear(gl.DEPTH_BUFFER_BIT|gl.COLOR_BUFFER_BIT);
 }
 function batch(contact,primaryOnly=false){
  let receive=true,transparent=false;
  for(const {offset,start,count,n,solid,primary,motes,receive:material} of groups){
   if(motes){
    if(contact||primaryOnly)continue;
    if(!transparent){transparent=true;gl.depthMask(false)}
   }
   const copies=primaryOnly?primary:n;
   if(!copies)continue;
   mesh.set('response',material?.[0]??-1,material?.[1]||0,material?.[2]||0);
   // Preserve receiver coverage under translucent surfaces. Directional
   // shading already accounts for most self-shadow on a character.
   if(!primaryOnly&&!contact&&receive!==solid){
    receive=solid;
    gl.blendFuncSeparate(gl.SRC_ALPHA,gl.ONE_MINUS_SRC_ALPHA,gl.ZERO,solid?gl.ONE:gl.ONE_MINUS_SRC_ALPHA);
   }
   if(hasFields){
    gl.bindBuffer(gl.ARRAY_BUFFER,anchors);
    gl.vertexAttribPointer(7,4,gl.FLOAT,false,32,offset*2);
    gl.vertexAttribPointer(8,4,gl.FLOAT,false,32,offset*2+16);
    gl.bindBuffer(gl.ARRAY_BUFFER,instances);
   }
   for(let i=0;i<4;i++)gl.vertexAttribPointer(3+i,4,gl.FLOAT,false,64,(offset+i*4)*4);
   if(contact)gl.drawArraysInstanced(gl.TRIANGLE_STRIP,0,4,copies);
   else gl.drawArraysInstanced(gl.TRIANGLES,start,count,copies);
  }
  if(transparent)gl.depthMask(true);
 }
 function draw(cam,l,a){
  gl.bindVertexArray(vao);gl.bindBuffer(gl.ARRAY_BUFFER,instances);
  gl.activeTexture(gl.TEXTURE0+12);gl.bindTexture(gl.TEXTURE_2D,material);
  gl.depthFunc(gl.LEQUAL);
  mesh.bind();
  const {set,flag}=mesh,{lamp,match,shadow}=a;
  const rad=Math.PI/180,bank=(cam.bank||0)*rad,yaw=cam.yaw*rad,pitch=cam.pitch*rad;
  const colour=rgb=>rgb.map(x=>x/255);
  const lens=[...(cam.shift||[640,360]),cam.f||775,cam.java?-1:1],roll=[Math.cos(bank),Math.sin(bank)];
  set('camera',yaw,Math.sin(pitch),pitch,Math.cos(pitch));
  set('lens',...lens);set('eye',...cam.pos);set('bank',...roll);
  const [x,y,z]=lamp.dir;
  const dir=[x,y*Math.cos(pitch)-z*Math.sin(pitch),y*Math.sin(pitch)+z*Math.cos(pitch)];
  set('dir',...dir);
  set('tint',...colour(lamp.tint));set('fill',...colour(lamp.fill));
  set('power',lamp.ambient,lamp.intensity,lamp.cool,lamp.specular);
  set('extra',lamp.bounce||0,lamp.skyReflection||0);
  set('air',...colour(l.air||[206,226,254]));
  set('blockTint',...(l.light||[1,1,1]));
  const vanilla=match&&l.style==='vanilla';
  set('fogRange',l.fogStart??7,l.skyFloor||0,l.groundHeat??.62);
  set('world',l.haze??.35,vanilla?l.daylight??(l.night?.39:1):0,Number(match&&l.style==='studio'),l.exposure||1);
  gl.activeTexture(gl.TEXTURE0+13);gl.bindTexture(gl.TEXTURE_3D,lightGrid);flag('irradiance',13);
  flag('heatersCount',a.embers?.length||0);
   if(a.embers)for(let i=0;i<a.embers.length;i++)set('heaters['+i+']',...a.embers[i]);
   set('shadowAmount',shadow);set('contactPower',a.contact);flag('actors',12);
  const cast=!!(a.shadows&&shadow>0&&!vanilla);
  if(cast){
   lightSpace(cam,a.shadows,dir,roll,lens);
   lightBuffer();
   mesh.bind();flag('caster',true);flag('contact',false);
   batch(false,true);
   gl.bindFramebuffer(gl.FRAMEBUFFER,fb);gl.viewport(0,0,width,height);
  }
  gl.enable(gl.BLEND);gl.blendFuncSeparate(gl.SRC_ALPHA,gl.ONE_MINUS_SRC_ALPHA,gl.ZERO,gl.ONE);
  flag('caster',false);
  if(shadow>0&&a.contacts!==false){
   flag('contact',true);gl.depthMask(false);batch(true);gl.depthMask(true);
  }
  if(a.depth===false){gl.clearDepth(1);gl.clear(gl.DEPTH_BUFFER_BIT)}
  flag('contact',false);batch(false);
  gl.bindVertexArray(null);gl.disable(gl.BLEND);
  return cast;
 }
 function display({cam,lighting,appearance,models}){
  if(models){refresh(models);gl.bindVertexArray(null)}
  const cast=groups.length&&draw(cam,lighting,appearance);
  gl.disable(gl.DEPTH_TEST);gl.bindFramebuffer(gl.FRAMEBUFFER,null);
  gl.activeTexture(gl.TEXTURE0+12);gl.bindTexture(gl.TEXTURE_2D,scene);
  gl.activeTexture(gl.TEXTURE0+13);gl.bindTexture(gl.TEXTURE_2D,depth);
  gl.activeTexture(gl.TEXTURE0+14);gl.bindTexture(gl.TEXTURE_2D,casters);
  post.bind();post.flag('colourMap',12);post.flag('sceneDepth',13);post.flag('casters',14);
  post.set('castPower',cast?appearance.shadow:0);
  if(cast)post.set('ink',...appearance.shade.map(n=>n/255));
  const {grade,fade,profile:p,focus,table}=appearance;
  post.set('grade',...grade);post.set('fade',...fade);
  post.set('field',focus?.z||0,(focus?.amount||0)/100,+!!focus?.far);
  post.flag('tableRGB',15);post.set('lutAmount',table);
  post.set('castRoll',p?.a||0,p?.roll||0);
  if(p){
   post.set('tone',p.gain*(1+p.temp*.17),p.gain,p.gain*(1-p.temp*.2),p.lift);
   post.set('channels',p.vibrance,p.green,p.orange,p.teal);
  }
  gl.drawArrays(gl.TRIANGLES,0,3);
  return screen.transferToImageBitmap();
 }
 return {buffer,display,programs:[mesh.program,post.program]};
};
})();
