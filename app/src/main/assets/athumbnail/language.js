/* Presentation only. Keys in project files, preset IDs, input values and
   the pixels of a thumbnail are independent of the UI language. */
(()=>{
'use strict';
const C=window.CoverStudio,root=document.documentElement;
const picker=document.getElementById('editor-language'),remember=document.getElementById('remember-editor-language');
const key='athumbnail.editor.language',han=/[\u3400-\u9fff]/;
const terms=new Map(Object.entries(C.englishLabels));
const cache=new Map();
const human=id=>id.split('/').at(-1).replaceAll('_',' ').replace(/\b[a-z]/g,c=>c.toUpperCase());
function item(label,id){
 if(label&&han.test(label)&&id&&!terms.has(label)){
  terms.set(label,human(id));
  cache.delete(label);
 }
}
for(const [id,label] of Object.entries(window.VanillaLabels||{}))item(label,id);
for(const [id,row] of Object.entries(C.mobs||{}))item(row[0],C.mobSpecies[id]);
for(const {id,name} of Object.values(C.particleInfo||{}))item(name,id);
const dictionaries=[...terms.keys()].filter(k=>k.length>1&&han.test(k));
const groups=new Map();
for(const label of dictionaries){
 const initial=label[0];
 if(!groups.has(initial))groups.set(initial,[]);
 groups.get(initial).push(label);
}
for(const words of groups.values())words.sort((a,b)=>b.length-a.length);
function dynamic(s){
 let m;
 if((m=/^([\d,]+) 套模板$/.exec(s)))return m[1]+' template'+(m[1]==='1'?'':'s');
 if((m=/^封面参考库 · ([\d,]+) 张$/.exec(s)))return 'Inspiration · '+m[1];
 if((m=/^正在准备 Vanilla (.*?) 和玩家皮肤，首次使用需要联网…$/.exec(s)))return 'Loading Vanilla '+m[1]+' and player skins. First launch needs internet access…';
 if((m=/^(.+) · AThumbNail（测试版）$/.exec(s)))return title(m[1])+' · AThumbNail (Beta)';
 if((m=/^第\s*(\d+)\s*帧$/.exec(s)))return 'Frame '+m[1];
 if((m=/^第\s*(\d+)\s*屏$/.exec(s)))return 'Panel '+m[1];
 if((m=/^第\s*(\d+)\s*(?:个|位)人物$/.exec(s)))return 'Player '+m[1];
 if((m=/^([\d,]+)\s*(个元素|个可调动作|项|个对象|个人物|个粒子|个效果|份方案|人|格)$/.exec(s))){
  const label={'个元素':'element','个可调动作':'editable pose','项':'item','个对象':'object','个人物':'player','个粒子':'particle','个效果':'effect','份方案':'variant','人':'player','格':'block'}[m[2]];
  return m[1]+' '+label+(m[1]==='1'?'':'s');
 }
}
function title(s){
 return s==='新建封面'||s==='未命名封面'||C.references?.some(r=>r.name===s)?terms.get(s)||s:s;
}
function compose(s){
 if(terms.has(s))return terms.get(s);
 // A mixed label can contain an ID, a version, a count or a shortcut.
 // Translate only complete, known terms. Never guess at a user's text.
 let out='',gap=false;
 for(let i=0;i<s.length;){
  const c=s[i],entry=groups.get(c)?.find(k=>s.startsWith(k,i))||(han.test(c)&&terms.has(c)?c:null);
  if(entry){
   const piece=terms.get(entry);
   if(/[\w)]$/.test(out)&&/^\w/.test(piece))out+=' ';
   out+=piece;i+=entry.length;gap=true;
  }else{
   if(han.test(c))return s;
   if(gap&&/[\w]$/.test(out)&&/[\w(]/.test(c))out+=' ';
   gap=false;out+=c;i++;
  }
 }
 return out.replaceAll('（',' (').replaceAll('）',')').replace(/[、，]/g,', ').replaceAll('：',': ')
  .replaceAll('。','. ').replaceAll('！','!').replaceAll('？','?').replaceAll('「','“').replaceAll('」','”')
  .replace(/ +/g,' ').trim();
}
function english(text){
 if(!text||typeof text!=='string'||!han.test(text))return text;
 const s=text.trim();
 if(!s)return text;
 if(!cache.has(s)){
  const translated=terms.get(s)??dynamic(s)??compose(s);
  if(cache.size>4096)cache.clear();
  cache.set(s,translated);
 }
 const result=cache.get(s);
 return s===text?result:text.replace(s,()=>result);
}
const attrs=['title','placeholder','aria-label','aria-description','aria-valuetext','alt','label'];
const memo=new WeakMap(),skip='script,style,noscript,textarea,[translate="no"],[contenteditable="true"]';
let locale='zh-CN',started=false,complete;
function convert(node,attr){
 const text=attr?node.getAttribute(attr):node.data;
 const prior=memo.get(node),last=prior?.[attr];
 if(!text)return;
 if(locale!=='en'){
  if(last&&text===last.value){
   if(attr)node.setAttribute(attr,last.source);
   else node.data=last.source;
  }
  return;
 }
 if(!han.test(text)||text===last?.value)return;
 const parent=attr?null:node.parentElement;
 const next=parent?.id==='title'?title(text):parent?.dataset?.enShort||english(text);
 if(next===text)return;
 const map=prior||Object.create(null);
 map[attr]={source:text,value:next};memo.set(node,map);
 if(attr)node.setAttribute(attr,next);
 else{
  // In the few selects with an implicit value, keep the original value
  // when the text visible to the user changes.
  const el=node.parentElement;
  if(el?.tagName==='OPTION'&&!el.hasAttribute('value'))el.value=el.value;
  node.data=next;
 }
}
function visit(node){
 if(node.nodeType===Node.TEXT_NODE){convert(node,'');return}
 if(node.nodeType!==Node.ELEMENT_NODE||node.matches(skip))return;
 for(const attr of attrs)if(node.hasAttribute(attr))convert(node,attr);
 if(node.tagName==='SVG'||node.tagName==='CANVAS')return;
 for(let ch=node.firstChild;ch;ch=ch.nextSibling)visit(ch);
}
const observer=new MutationObserver(records=>{
 // Avoid watching the writes made by this pass. Inside a large grid most
 // changes are canvas drawings, which require no translation at all.
 observer.disconnect();
 try{
  for(const r of records){
   if(!r.target.isConnected)continue;
   const el=r.target.nodeType===Node.TEXT_NODE?r.target.parentElement:r.target;
   if(el?.closest(skip))continue;
   if(r.type==='attributes')convert(r.target,r.attributeName);
   else if(r.type==='characterData')convert(r.target,'');
   else for(const n of r.addedNodes)if(n.isConnected)visit(n);
  }
 }finally{observe()}
});
function observe(){
 if(locale!=='en')return;
 const options={childList:true,characterData:true,subtree:true,attributeFilter:attrs};
 observer.observe(document.body,options);
 observer.observe(document.querySelector('title'),{characterData:true,childList:true,subtree:true});
}
function valid(v){return v==='en'||v==='zh-CN'}
function preferred(){
 try{const v=localStorage.getItem(key);return valid(v)?v:null}catch{return null}
}
function apply(v){
 observer.disconnect();locale=v;root.lang=v;
 C.app.desktop?.setLanguage?.(v);
 if(v==='en'||started){
  visit(document.body);visit(document.querySelector('title'));
 }
 for(const el of document.querySelectorAll('.language-switch b')){
  el.lang=v==='en'?'zh-CN':'en';el.textContent=v==='en'?'中':'EN';
 }
 observe();
 root.removeAttribute('data-language-pending');
 if(started)window.dispatchEvent(new Event('resize'));
 started=true;
}
function show(){
 if(picker.open)return;
 remember.checked=!started||!!preferred();
 for(const button of picker.querySelectorAll('[data-locale]')){
  if(started)button.setAttribute('aria-pressed',String(button.dataset.locale===locale));
  else button.removeAttribute('aria-pressed');
 }
 picker.showModal();
 picker.querySelector(started?'[aria-pressed=true]':'[data-locale]').focus({preventScroll:true});
}
picker.addEventListener('cancel',e=>{if(!started)e.preventDefault()});
picker.addEventListener('keydown',e=>e.stopPropagation());
picker.addEventListener('click',e=>{
 e.stopPropagation();
 const v=e.target.closest('[data-locale]')?.dataset.locale;
 if(!valid(v))return;
 let failed=false;
 try{if(remember.checked)localStorage.setItem(key,v);else localStorage.removeItem(key)}catch{failed=remember.checked}
 apply(v);picker.close();
 complete?.();complete=null;
 if(failed)C.app.toast('无法保存语言偏好，本次打开仍可使用。',true);
});
document.addEventListener('click',e=>{
 if(e.target.closest('[data-choose-language]')){e.preventDefault();e.stopPropagation();show()}
},true);
C.i18n={
 get english(){return locale==='en'},
 get locale(){return locale},
 text:s=>locale==='en'?english(s):s,
 englishLabel:english,
 item,show,
 ready:async()=>{
  const selected=preferred();
  if(selected){apply(selected);return}
  await new Promise(resolve=>{complete=resolve;show()});
 }
};
})();
