/* Apply measured changes at creation only. Existing projects, custom
   layouts and user motion remain authoritative on load and undo. */
(()=>{
'use strict';
const C=window.CoverStudio,create=C.template;
C.template=request=>{
 const s=create(request),edit=C.layoutAdjustments[s.ref];
 if(!edit){
  // Extra studies are available from the reference library without a
  // generated layout entry. Their hand-adjusted poses still apply.
  C.reviewTemplate(s);
  return s;
 }
 for(const [key,props] of Object.entries(edit)){
  if(key==='fx'){
   for(const [id,x,y,width,color,opacity,angle=0,behind=false] of props){
    if(s.fx.length<24){
     const layer=C.fxLayer(id,{x,y,width,color,opacity,angle,behind});
     if(s.ref==='T005')s.fx.splice(-1,0,layer);
     else s.fx.push(layer);
    }
   }
   continue;
  }
  const obj=/^a\d+$/.test(key)?s.actors[+key.slice(1)]:/^l\d+$/.test(key)?s.labels[+key.slice(1)]:s[key];
  if(obj)Object.assign(obj,structuredClone(props));
 }
 for(const [i,changes] of Object.entries(C.fittedPoses?.[s.ref]||{})){
  const a=s.actors[i];if(!a)continue;
  for(const [path,value] of Object.entries(changes)){
   const [k,child,field]=path.split('.');
   if(k==='hands')a.hands[child][field]=value;
   else if(k==='angles')a.angles[child]=[...value];
   else a[k]=k==='yaw'?C.turn(value):value;
  }
 }
 C.reviewTemplate(s);
 if(C.referenceTones?.[s.ref])s.light.referenceGrade=100;
 return s;
};
})();


// Match light levels before adding editable titles and nameplates. The
// offsets are low-frequency, resolution-independent controls, calculated
// in the same coordinate system in the editor and PNG export.
(()=>{
'use strict';
const C=window.CoverStudio;
const cache=new Map();
function profile(id){
 const data=C.referenceTones?.[id];if(!data)return;
 if(cache.has(id))return cache.get(id);
 const lut=new Float32Array(3*256);
 for(let c=0;c<3;c++)for(let p=0;p<=255;p++){
  const v=p/255*16,j=Math.min(15,Math.floor(v)),a=c*17+j;
  lut[c*256+p]=data[a]+(v-j)*(data[a+1]-data[a]);
 }
 const gain=Float32Array.from(data.slice(51));
 for(let i=0;i<gain.length;i+=5)gain[i+3]*=.01;
 const r={lut,gain};cache.set(id,r);return r;
}
C.canGradeReference=state=>!!(state.ref&&C.referenceTones?.[state.ref]&&state.background?.kind==='plate'&&
 state.background.ref===C.templateById[state.ref]?.plate&&state.light.referenceGrade!=null);
C.gradeReference=(g,w,h,state)=>{
 if(!state.light.referenceGrade||!C.canGradeReference(state))return;
 const {lut,gain}=profile(state.ref),amount=state.light.referenceGrade*.01;
 const image=g.getImageData(0,0,w,h),rgba=image.data;
 const row=new Float32Array(60);
 const x0=new Int16Array(w),mix=new Float32Array(w);
 for(let x=0;x<w;x++){
  const fx=C.clamp((x+.5)*12/w-.5,0,11),i=Math.min(10,fx|0);
  x0[x]=i*5;mix[x]=fx-i;
 }
 for(let y=0,k=0;y<h;y++){
  const fy=C.clamp((y+.5)*7/h-.5,0,6),j=Math.min(5,fy|0),ty=fy-j,lo=j*60;
  for(let i=0;i<60;i++)row[i]=gain[lo+i]*(1-ty)+gain[lo+i+60]*ty;
  for(let x=0;x<w;x++,k+=4){
   const u=rgba[k],v=rgba[k+1],w0=rgba[k+2];
   const a=u+lut[u],b=v+lut[256+v],c=w0+lut[512+w0];
   const y0=.299*a+.587*b+.114*c,p=x0[x],q=mix[x],t=1-q;
   const f=(row[p+3]*t+row[p+8]*q)*(y0-row[p+4]*t-row[p+9]*q);
   const protect=Math.max(.48,1-Math.max(0,Math.abs(y0-128)-66)*.008);
   rgba[k]=u+amount*(a-u+protect*(f+row[p]*t+row[p+5]*q));
   rgba[k+1]=v+amount*(b-v+protect*(f+row[p+1]*t+row[p+6]*q));
   rgba[k+2]=w0+amount*(c-w0+protect*(f+row[p+2]*t+row[p+7]*q));
  }
 }
 g.putImageData(image,0,0);
};
})();
