// Shared by the canvas, object shelves, library and Ctrl+K. No network
// requests, locale-specific sort order or user data in the reading table.
(()=>{
'use strict';
const C=window.CoverStudio;
const han=new Map();
for(const [py,set] of Object.entries(C.readings||{}))for(const ch of set)han.set(ch,py);
const clean=C.searchKey=s=>String(s||'').normalize('NFKC').toLowerCase().replace(/^(?:minecraft|mc):/,'').replace(/[\s_\-·./#]+/g,'');
const fixes=new Map([
 ['乐器','yue'],['乐唱','yue'],['乐盘','yue'],['弹跳','tan'],['弹出','tan'],['行者','xing'],['重叠','chong'],['朝阳','zhao'],['着火','zhao'],['着色','zhuo'],['掉落','diao'],['背包','bei'],['传送','chuan'],['混合','hun'],['模组','mo'],['模板','mu'],
 ['监守者','jian'],['末影','mo'],['乐魂','le'],['音乐','yin'],['重生','chong'],['重复','chong'],['重置','chong'],['重新','chong'],['重锤','zhong'],['重力','zhong'],
 ['长矛','chang'],['长按','chang'],['长剑','chang'],['长臂','chang'],['长宽','chang'],['朝向','chao'],['调整','tiao'],['调节','tiao'],['调色','tiao'],
 ['角色','jue'],['角度','jiao'],['钻石','zuan'],['薄荷','bo'],['行走','xing'],['地面','di'],['地狱','di'],['地形','di'],['地毯','di']
]);
function reading(title){
 let py='',abbr='',has=false;
 for(let i=0;i<title.length;i++){
  const ch=title[i],match=han.get(ch);
  if(!match){py+=ch;abbr+=ch;continue}
  const p=fixes.get(title.slice(i,i+2))||match;
  py+=p;abbr+=p[0];has=true;
 }
 return has?[py,abbr]:['',''];
}
C.searchTerms=(name,labels='',id='')=>{
 const title=clean(name),[py,abbr]=reading(title);
 const words=[...new Set((Array.isArray(labels)?labels:String(labels).split(/\s+/)).filter(Boolean).map(clean).filter(Boolean))];
 const translated=C.i18n?.englishLabel(name);
 const en=translated&&translated!==name?clean(translated):'';
 return {title,labels:words,all:title+words.join(''),py,abbr,code:clean(id),en};
};
// Single edit or adjacent transposition. Do not fuzzy-match numeric
// references (e.g. T031 must not also suggest T013 and T030).
function near(a,b){
 if(!b||Math.abs(a.length-b.length)>1)return false;
 let i=0;while(i<a.length&&a[i]===b[i])i++;
 if(a.length===b.length)return a.slice(i+1)===b.slice(i+1)||
  (a[i]===b[i+1]&&a[i+1]===b[i]&&a.slice(i+2)===b.slice(i+2));
 return a.length>b.length?a.slice(i+1)===b.slice(i):b.slice(i+1)===a.slice(i);
}
function pattern(q){
 return {q,latin:/^[a-z]{2,}$/.test(q),approx:q.length>=4&&q.length<=30&&/^[a-z]+$/.test(q),
         chinese:/^[\u3400-\u9fff]{2,8}$/.test(q)};
}
function rank({title,labels,all,py,abbr,code,en},{q,latin,approx,chinese}){
 if(title===q||en===q)return 110;
 if(code===q)return 108;
 if(latin&&py){
  if(py===q)return 105;
  if(abbr===q)return 96;
 }
 if(title.startsWith(q))return 85;
 if(title.includes(q))return 70;
 if(en&&latin){
  if(en.startsWith(q))return 82;
  if(en.includes(q))return 68;
  if(approx&&near(q,en))return 66;
 }
 if(latin&&q.length>=3&&py){
  if(py.startsWith(q))return 76;
  if(py.includes(q)||abbr.startsWith(q))return 65;
 }
 if(approx&&(near(q,title)||near(q,code)||near(q,py)))return 67;
 if(labels.includes(q))return 62;
 if(labels.some(s=>s.includes(q)))return 48;
 if(q.length>=2&&q.length<=30){
  let i=0;for(const c of title)if(c===q[i])i++;
  if(i===q.length&&(!latin||title.length<=q.length*1.7))return 43;
  if(approx&&labels.some(s=>near(q,s)))return 32;
  // Short mixed Chinese searches like “极限心” or “红箭头”.
  if(chinese&&[...q].every(c=>all.includes(c)))return 21;
 }
 return 0;
}
C.findEntries=(list,query,describe)=>{
 const parts=String(query||'').trim().slice(0,75).split(/\s+/).map(clean).filter(Boolean).map(pattern);
 if(!parts.length)return list;
 const hits=[],whole=parts.length>1?pattern(parts.map(p=>p.q).join('')):null;
 for(const d of list){
  const t=describe(d);let sum=0;
  for(const part of parts){const score=rank(t,part);if(!score){sum=0;break}sum+=score}
  // Preserve the relevance of identifiers such as "sonic boom" and words
  // split by a Chinese IME, and still allow independent terms in any order.
  if(whole){const n=rank(t,whole);if(n)sum=Math.max(sum,n*parts.length)}
  if(sum)hits.push({d,sum});
 }
 return hits.sort((a,b)=>b.sum-a.sum).map(v=>v.d);
};
C.matches=(name,words,query)=>!query||C.findEntries([C.searchTerms(name,words)],query,v=>v).length>0;
const memo=new WeakMap();
C.findNamed=(list,query)=>C.findEntries(list,query,d=>{
 if(memo.has(d))return memo.get(d);
 const val=C.searchTerms(d.name,[d.id,d.group,d.creator,d.title,d.ref,d.player,d.author,d.area,d.path,d.keywords,d.description,d.tags].flat().filter(Boolean).join(' '),d.id);
 memo.set(d,val);return val;
});
})();
