/* GNU Unifont is packaged as its original compressed HEX file. Decode
   lazily so an ASCII-only document keeps its texture pack and startup path. */
(()=>{
'use strict';
const C=window.CoverStudio,cache=new Map();
let source,offset;
function index(){
 if(offset)return;
 const raw=atob(C.unifontData),bytes=new Uint8Array(raw.length);
 for(let i=0;i<raw.length;i++)bytes[i]=raw.charCodeAt(i);
 source=fflate.strFromU8(fflate.gunzipSync(bytes));
 offset=new Uint32Array(65536);
 for(let i=0;i<source.length;){
  const end=source.indexOf('\n',i);
  if(source[i+4]===':')offset[parseInt(source.slice(i,i+4),16)]=i+5;
  if(end<0)break;
  i=end+1;
 }
}
C.bitmapGlyph=ch=>{
 const code=ch.codePointAt(0);
 if(!C.unifontData||code==null||code<32||code>65535)return null;
 if(cache.has(code))return cache.get(code);
 index();
 const from=offset[code];if(!from)return null;
 const data=source.slice(from,from+64).split(/[\r\n]/)[0];
 if(![32,64].includes(data.length))return null;
 const bits=data.length/4,stride=bits/4,rows=new Uint16Array(16);
 const tile=C.canvas(bits,16),g=tile.getContext('2d');g.fillStyle='#fff';
 for(let y=0;y<16;y++){
  const row=rows[y]=parseInt(data.slice(y*stride,(y+1)*stride),16);
  for(let x=0;x<bits;x++)if(row&(1<<(bits-1-x)))g.fillRect(x,y,1,1);
 }
 const entry={tile,width:bits/2,bits,rows};
 if(cache.size>=768)cache.delete(cache.keys().next().value);
 cache.set(code,entry);return entry;
};
})();
