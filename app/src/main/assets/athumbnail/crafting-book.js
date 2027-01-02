// Read verified Java Edition JSON only on demand. The saved layer contains
// the chosen stacks, never a dependency on a recipe book or a client file.
(()=>{
'use strict';
const C=window.CoverStudio,G=C.gameUI;
function readRange(data,group,expected){
 const prefix='data/minecraft/'+group+'/',table=new Map();
 // These are contiguous local ZIP records. The central directory belongs
 // to the full client and is deliberately not downloaded.
 const stream=new fflate.Unzip(file=>{
  const path=file.name;if(!path.startsWith(prefix)||!path.endsWith('.json'))return;
  let body='';const text=new TextDecoder();
  file.ondata=(error,bytes,end)=>{
   if(error)throw error;
   body+=text.decode(bytes,{stream:!end});
   if(end)table.set(path.slice(prefix.length,-5),JSON.parse(body));
  };
  file.start();
 });
 stream.register(fflate.UnzipInflate);
 for(let k=0;k<data.length;k+=32768)stream.push(data.subarray(k,k+32768),k+32768>=data.length);
 if(table.size!==expected)throw Error('原版配方数据不完整');
 return table;
}
const books=new Map();
async function load(version){
 if(books.has(version))return books.get(version);
 const [recipes,tags]=await C.vanilla.recipeData(version);
 const meta=window.VanillaIndex[version].recipes;
 const source={recipes:readRange(recipes,'recipe',meta[0].count),tags:readRange(tags,'tags/item',meta[1].count)};
 books.set(version,source);
 return source;
}
const prefer=['diamond_sword','diamond_pickaxe','diamond_block','crafting_table','tnt','chest','shield','golden_apple','stick','oak_planks','bow','arrow','iron_pickaxe','furnace','anvil','enchanting_table','iron_ingot','bread','cake','ladder'];
function catalogue(source,keys){
 const available=new Set(keys),cache=new Map();
 const resolve=id=>{
  if(!id)return;
  const name=id.replace(/^minecraft:/,'');
  for(const key of ['item/'+name,'block/'+name,'item/'+name+'_16','item/'+name+'_standby'])if(available.has(key))return key;
 };
 function expand(item){
  if(Array.isArray(item))return item.flatMap(expand);
  if(typeof item!=='string')return item?.id?expand(item.id):[];
  if(!item.startsWith('#')){
   const key=resolve(item);return key?[key]:[];
  }
  const id=item.slice(1).replace(/^minecraft:/,'');
  if(!cache.has(id)){
   cache.set(id,[]);
   const values=source.tags.get(id)?.values||[];
   cache.set(id,[...new Set(expand(values))]);
  }
  return cache.get(id);
 }
 const list=[],bySize=Array.from({length:10},()=>[]);
 for(const [id,r] of source.recipes){
  const shaped=r.type==='minecraft:crafting_shaped';
  if(!shaped&&r.type!=='minecraft:crafting_shapeless')continue;
  // Component-bearing results can require custom data that an inventory
  // stack cannot represent (for example, a particular dye or potion).
  if(!r.result?.id||r.result.components)continue;
  const key=resolve(r.result.id);if(!key)continue;
  const cells=Array(9).fill(null),pattern=r.pattern?.slice();
  if(shaped){
   // Trim the alignment spaces Mojang includes in some one-column patterns.
   // They are not ingredients and must not prevent offset or mirrored matches.
   const rows=pattern.filter(row=>row.trim());
   const first=Math.min(...rows.map(row=>row.search(/\S/))),end=Math.max(...rows.map(row=>row.trimEnd().length));
   pattern.splice(0,pattern.length,...pattern.slice(pattern.indexOf(rows[0]),pattern.lastIndexOf(rows.at(-1))+1).map(row=>row.slice(first,end)));
  }
  const w=shaped?pattern[0].length:3,h=shaped?pattern.length:3;
  if(shaped){
   const x=w===1?1:0,y=h===1?1:0;
   for(const [j,row] of pattern.entries())for(const [i,ch] of [...row].entries())
    if(ch!==' ')cells[x+i+(y+j)*3]=expand(r.key[ch]);
  }else{
   for(const [i,item] of r.ingredients.entries())cells[i]=expand(item);
  }
  const inputs=cells.filter(Boolean);
  if(!inputs.length||inputs.length>9||inputs.some(values=>!values.length))continue;
  const name=key.slice(key.indexOf('/')+1),rank=prefer.indexOf(name);
  const entry={id,key,count:r.result.count||1,category:r.category||'misc',rank:rank<0?prefer.length:rank,
   cells,inputs,shaped,w,h,x:w===1?1:0,y:h===1?1:0};
  list.push(entry);bySize[inputs.length].push(entry);
 }
 list.sort((a,b)=>a.rank-b.rank||a.id.localeCompare(b.id,'en'));
 function find(slots){
  const taken=[];
  let left=3,top=3,right=-1,bottom=-1;
  for(let i=0;i<9;i++){
   const key=slots[i]?.resource;if(!key)continue;
   const x=i%3,y=Math.floor(i/3);
   taken.push(key);left=Math.min(left,x);top=Math.min(top,y);
   right=Math.max(right,x);bottom=Math.max(bottom,y);
  }
  for(const row of bySize[taken.length]){
   if(!row.shaped){
    if(matchBag(row.inputs,taken))return row;
    continue;
   }
   if(right-left+1!==row.w||bottom-top+1!==row.h)continue;
   for(const flip of [false,true]){
    let ok=true;
    for(let y=0;y<row.h&&ok;y++)for(let x=0;x<row.w;x++){
     const opts=row.cells[row.x+(flip?row.w-x-1:x)+3*(row.y+y)];
     const actual=slots[left+x+3*(top+y)]?.resource;
     if(opts?!opts.includes(actual):!!actual){ok=false;break}
    }
    if(ok)return row;
    if(row.w===1)break;
   }
  }
 }
 return {list,find};
}
// Match bags even when one tag overlaps another. A greedy pass can
// incorrectly consume a plank required by a more specific ingredient.
function matchBag(inputs,taken){
 const assigned=new Int8Array(taken.length).fill(-1);
 function place(k,seen){
  for(let n=0;n<taken.length;n++){
   if(seen[n]||!inputs[k].includes(taken[n]))continue;
   seen[n]=1;
   if(assigned[n]<0||place(assigned[n],seen)){assigned[n]=k;return true}
  }
  return false;
 }
 return inputs.every((_,k)=>place(k,new Uint8Array(taken.length)));
}
function fill(row){
 return [...row.cells.map(options=>G.stack(options?.[0])),G.stack(row.key,row.count)];
}
G.crafting={load,catalogue,fill};
})();
