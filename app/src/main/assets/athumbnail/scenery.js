/* Optional natural terrain only. Material names resolve through the user's active pack. */
(() => {
'use strict';
const C=window.CoverStudio;
C.scenes=[
 ['orchard','樱之原野','自然','meadow',23],['winter','极光雪岭','自然','meadow',67],
 ['cedar','日照林间','自然','forest',73],['forest','蓝雾松林','自然','forest',125],
 ['ice','蓝冰裂谷','峡谷','canyon',167],['bamboo','青竹花谷','自然','forest',182],
 ['fall','枫林小径','自然','meadow',195],['caldera','赤色熔谷','峡谷','canyon',221],
 ['spring','向日葵田','自然','meadow',249]
].map(([id,name,group,kind,seed])=>({id,name,group,kind,seed}));
C.sceneById=Object.fromEntries(C.scenes.map(s=>[s.id,s]));
C.sceneBuilder=id=>{
 const {kind,seed}=C.sceneById[id],rand=C.random(seed),pick=items=>items[Math.floor(rand()*items.length)];
 const volume=C.makeVolume(256,256,122),{data,box,put,get}=volume;
 const wr=(x,y,z,w,h,d,key)=>box(x+128,y,z,w,h,d,key);
 const dot=(x,y,z,key)=>put(x+128,y,z,key);
 const wave=(x,z)=>Math.sin(x*.085+z*.042)+.6*Math.cos(z*.123-x*.018)+.6*Math.sin(x*.206+z*.074);
 const lightDay={sky:[45,148,224],air:[224,242,255],haze:.35,base:.53,sun:[-.67,.69,-.22]};
 const lightEvening={sky:[113,63,124],air:[255,151,77],haze:.42,light:[1.2,.85,.76],disc:[785,182],sun:[.64,.43,-.49],base:.45};
 const lightNight={sky:[10,14,54],air:[62,95,147],cloud:false,night:true,haze:.29,light:[.62,.78,1.14],disc:[798,124],sun:[-.56,.66,-.5],base:.48};
 let cam={pos:[128,20,4],yaw:0,pitch:1,f:798,shift:[640,275]},light={...lightDay};
 function pine(x,y,z,size=10,leaf='pine',snow=false){
  const n=Math.floor(size);
  wr(x,y,z,1,n,1,'wood');
  for(let j=2;j<n+2;j++){
   const width=Math.floor(Math.max(0,(n-j)*.28+(j%3===0?.82:0)));
   for(let a=-width;a<=width;a++)for(let b=-width;b<=width;b++){
    if(Math.abs(a)+Math.abs(b)>1.6*width)continue;
    dot(x+a,y+j,z+b,snow&&(j%2===1||j===n+1)?'snow':leaf);
   }
  }
  dot(x,y+n+2,z,snow?'snow':leaf);
 }
 function tree(x,y,z,s=8,leaf='leaves'){
  wr(x-1,y,z-1,2,s,2,'oak');
  for(let n=0;n<14;n++){
   const dx=Math.round((rand()-.5)*s),dz=Math.round((rand()-.5)*s);
   const size=2+Math.floor(rand()*4);
   wr(x+dx-size*.5,y+s-3+rand()*4,z+dz-size*.5,size,size*.67+1,size,rand()<.2&&leaf==='cherry'?'pink':leaf);
  }
 }
 function peaks(ground,far=153,cold=false){
  for(let j=0;j<42;j++){
   const seedx=rand()*248-124,z0=far+rand()*(249-far),r=12+rand()*33,h=10+rand()*32;
   for(let dx=-r;dx<=r;dx+=2)for(let dz=-r;dz<=r;dz+=2){
    const d=Math.sqrt(dx**2+dz**2),n=Math.floor(h*(1-d/r)+wave(seedx+dx,z0+dz)*2+rand()*2.1);
    if(n<1)continue;
    wr(seedx+dx,ground,z0+dz,2,n,2,n>13?'slate':'stone');
    wr(seedx+dx,ground+n,z0+dz,2,1,2,cold||n>26?'snow':n<11?'moss':'andesite');
   }
  }
 }
 if(kind==='meadow'||kind==='forest'){
  const snow=id==='winter',fall=id==='fall',blossom=id==='orchard',dense=kind==='forest',bamboo=id==='bamboo',cedar=id==='cedar';
  const plant=snow?'pine':fall?'coral':blossom?'cherry':bamboo?'lime':'leaves';
  cam={pos:[128,dense?13:16,4],yaw:0,pitch:dense?0:2,f:dense?703:780,shift:[dense?750:655,dense?377:285]};
  light=snow?{...lightNight,haze:.47,light:[.85,.96,1.2],air:[90,167,206]}:fall||cedar?{...lightEvening,air:[255,191,105],base:.61,haze:.69,disc:[777,287]}:
   id==='forest'?{...lightDay,sky:[36,100,147],air:[162,218,236],haze:.86}:lightDay;
  peaks(7,162,snow);
  for(let x=-128;x<127;x++)for(let z=0;z<206;z++){
   const hill=(.11*Math.max(0,z-48)+.096*Math.abs(x));
   let y=Math.floor(9+Math.max(0,wave(x,z)*hill*.37+hill*.56));
   if(z<40&&Math.abs(x)<26)y=9;
   const gap=Math.abs(x-5*Math.sin(z*.058));
   const path=dense&&gap<4+rand()*1.9;
   const river=!dense&&z>46&&Math.abs(z-79-x*.33+wave(x,z)*2)<10;
   wr(x,0,z,1,river?8:y,1,'dirt');
   dot(x,river?8:y,z,river?(snow?'ice':'water'):path?'mc:dirt_path':snow?'snow':'grass');
   if(path||river)continue;
   if((dense&&Math.abs(x)<(z<30?17:11))||(!dense&&Math.abs(x)<24&&z<65)){
    if(!dense&&!snow&&rand()<.052&&z>29)dot(x,y+1,z,pick(['mc:short_grass','mc:short_grass','mc:short_grass','mc:dandelion','mc:oxeye_daisy','mc:poppy']));
    continue;
   }
   const frequency=dense?(bamboo?.041:.018):.008;
   if(rand()<frequency){
    if(bamboo){
     const length=16+Math.floor(rand()*32);
     wr(x,y,z,1,length,1,rand()>.2?'moss':'lime');
     for(let j=6;j<length;j+=7)wr(x-1,y+j,z-1,3,1,3,'leaves');
    }else if(snow||dense)pine(x,y,z,dense?12+rand()*23:8+rand()*13,cedar?'leaves':'pine',snow);
    else tree(x,y,z,8+rand()*6,plant);
   }
  }
  if(id==='spring')for(let j=0;j<100;j++){
   const x=rand()*80-40,z=21+rand()*46;
   const gx=Math.floor(x)+128,gz=Math.floor(z);
   for(let y=18;y>=9;y--)if(get(gx,y,gz)===data.ids.grass){
    dot(x,y+1,z,'mc:sunflower_bottom');dot(x,y+2,z,'mc:sunflower_top');break;
   }
  }
 }
 if(kind==='canyon'){
  const ice=id==='ice';light=ice?lightDay:lightEvening;
  cam={pos:[128,19,0],yaw:0,pitch:-3,f:697,shift:[666,355]};
  wr(-128,0,0,256,7,256,ice?'ice':'lava');
  for(let z=0;z<221;z+=2)for(const s of [-1,1])for(let n=0;n<25;n++){
   const x=s*(20+Math.sin(z*.067)*8+n*3),h=20+n*.77+Math.sin(z*.14+5)*7+rand()*14;
   wr(x,0,z,3,h,3,ice?(rand()<.54?'blueice':'ice'):(rand()<.4?'nether':'basalt'));wr(x,h,z,3,1,3,ice?'snow':'magma');
  }
  wr(-12,14,0,25,2,40,ice?'mc:packed_ice':'basalt');
 }
 return {world:data,cam,light};
};
})();
