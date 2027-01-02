/* Persistent object rules are keyed by stable IDs. Isolation and the
   working view are local to this session and never baked into a shot. */
(()=>{
'use strict';
const C=window.CoverStudio;
const id=v=>typeof v==='string'&&v.length<=100&&v!=='__proto__'&&v!=='constructor'&&v!=='prototype';
const valid=(k,v)=>['editor','output','keep','locked'].includes(k)?typeof v==='boolean':
 k==='except'?Array.isArray(v)&&v.length<=17&&v.every(id):
 ['name','group'].includes(k)&&typeof v==='string'&&v.length<=48;
C.validSceneObjects=meta=>meta==null||typeof meta==='object'&&!Array.isArray(meta)&&Object.keys(meta).length<=192&&
 Object.entries(meta).every(([key,v])=>id(key)&&v&&typeof v==='object'&&!Array.isArray(v)&&Object.entries(v).every(([k,x])=>valid(k,x)));
C.objectRule=(d,id)=>d?.objects&&Object.hasOwn(d.objects,id)?d.objects[id]:{};
C.sceneLocked=(d,id)=>C.objectRule(d,id).locked===true;
C.sceneFlags=(d,save)=>{
 const editor=!d.delivery&&!save;
 let objects=d.objects;
 if(save&&objects){
  const ids=new Set([...d.stands,...d.teams].map(a=>a.id));
  objects=Object.fromEntries(Object.entries(objects).filter(([id])=>ids.has(id)));
 }
 return {
  objects:objects&&Object.keys(objects).length?objects:undefined,
  ...(editor?{working:true,solo:d.solo?.size?[...d.solo]:undefined}:!save?{outputID:d.outputID||''}:{})
 };
};
C.sceneVisible=(v,id)=>{
 const info=C.objectRule(v,id);
 if(v?.working)return info.editor!==false&&(!v.solo?.length||v.solo.includes(id));
 return info.output!==false&&!info.except?.includes(v?.outputID??v?.cameraRig?.active??'');
};
// A distance preference only limits preview detail. If the editor keeps
// someone past it, terrain up to that person must also write colour and
// depth. Use a common plane to avoid a rectangular seam around the actor.
// Quantise extensions to avoid sliding the horizon with sub-pixel edits.
C.occlusionRange=(d,cam)=>{
 const {distance,depth,keepPeople}=d.previewProfile;
 if(!distance||!depth||!cam||!d.data||!d.draft)return distance;
 const v=C.sceneFlags(d),dim=C.sceneDimension(d.data),origin=d.data.origin;
 const visible=new Map(C.stageSubjects(d.draft).filter(a=>a.visible).map(a=>[C.subjectId(a),a]));
 const eye=cam.pos.map((p,i)=>p+origin[i]);
 const [x,y,z]=C.unprojectPoint(cam,...cam.shift,1).map((p,i)=>p-cam.pos[i]);
 let far=distance;
 function extend(at,lift,pad){
  const t=(at[0]-eye[0])*x+(at[1]+lift-eye[1])*y+(at[2]-eye[2])*z;
  far=Math.max(far,t+pad);
 }
 for(const p of d.stands||[]){
  const a=visible.get(p.id);
  if(!a||p.dim!==dim||!C.sceneVisible(v,p.id))continue;
  if(!C.objectRule(v,p.id).keep&&(a.uid||!keepPeople))continue;
  extend(p.at,p.raise||0,p.height*(a.uid?6:1.65));
 }
 for(const t of d.teams||[]){
  if(!t.visible||t.dim!==dim||!C.sceneVisible(v,t.id)||!keepPeople&&!C.objectRule(v,t.id).keep)continue;
  for(const at of t.points)extend(at,0,t.height*1.65);
 }
 return Math.ceil(far/4)*4;
};
C.teamCutoff=(v,t)=>!v.working||!v.render?.distance||v.render.keepPeople!==false||C.objectRule(v,t.id).keep?
 0:v.render.distance+t.height*1.65;
C.inStageRange=(v,id,at,height,human=false,raise=0)=>{
 const far=v.render?.distance;
 if(!v.working||!far||human&&v.render.keepPeople!==false||C.objectRule(v,id).keep)return true;
 const {cam,origin}=v;
 const p=C.projectPoint(cam,[at[0]-origin[0],at[1]+raise-origin[1],at[2]-origin[2]]);
 // Scene blocks may themselves be occluders in front of a retained actor.
 return p.forward<=(human?far:Math.max(far,v.light?.far||0))+height*(human?1.65:6);
};
C.stageIncluded=(v,a,p)=>!p||C.sceneVisible(v,p.id)&&C.inStageRange(v,p.id,p.at,p.height,!a.uid,p.raise||0);
})();
