/* Editable vector shapes and locally authored pixel palettes. */
(()=>{
'use strict';
const C=window.CoverStudio;
const straight=[0,51,171,51,171,0,304,88,171,176,171,125,0,125];
const hook=[0,212,16,169,44,130,82,92,127,64,174,45,221,35,215,0,352,52,248,157,238,110,183,115,136,125,89,145,51,166];
const curved=[7,146,44,120,98,105,141,95,182,94,169,140,323,48,145,0,166,44,116,60,73,82,35,108];
const arrows=[];
for(const [tone,label,color,line] of [['red','红','#ff1b23','w8'],['white','白','#fffdf9','b9'],['amber','黄','#ffd117','b8'],['teal','青','#14ffda','s6'],['lime','绿','#a0ed29','b6']]){
 for(const [shape,name,path] of [['','粗箭头',straight],['-arc','弧线箭头',hook],['-slim','细箭头',curved]]){
  const w=Math.max(...path.filter((_,i)=>i%2===0)),h=Math.max(...path.filter((_,i)=>i%2===1));
  arrows.push({id:'pointer-'+tone+shape,name:label+name,color,edge:line,w,h,path,x:640-w/2,y:360-h/2});
 }
}
const samples=Object.entries({classic:'#ff1e36',earth:'#e77728',diamond:'#1af0db',shadow:'#30273b',flat:'#ff0000',plain:'#ffffff'}).map(([id,color])=>{
 const grid=[];
 for(let y=0;y<9;y++)for(let x=0;x<9;x++){
  const ext=x===0||x===8||y===0||y-Math.min(x,8-x)>3;
  grid.push(ext?'#180f19':x===2&&y===2?'#ffffff':C.shade(color,y>4?.76:1));
 }
 return {id,s:18,grid};
});
C.measurements={samples,arrows};
})();
