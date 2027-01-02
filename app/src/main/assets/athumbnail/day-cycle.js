/* Local civil time is only added to a project when the user touches the
   clock. Older projects retain their saved sky, lamp direction and camera. */
(()=>{
'use strict';
const C=window.CoverStudio;
const night=[0,[13,22,54],[71,94,148],[.65,.76,1.13],.35,.36];
const midnight=[1440,...night.slice(1)];
// Minutes, zenith, horizon, direct light, ambient light and block skylight.
const keys=[
 night,
 [264,[21,32,75],[97,125,188],[.75,.85,1.18],.39,.40],
 [314,[53,55,107],[189,149,182],[1.01,.81,.99],.44,.53],
 [360,[103,112,173],[255,175,119],[1.24,.79,.62],.48,.71],
 [420,[83,144,213],[255,215,168],[1.13,.92,.77],.52,.88],
 [540,[70,142,224],[205,227,251],[1.04,.97,.89],.56,.98],
 [720,[62,137,225],[193,227,253],[1,.99,.97],.59,1],
 [900,[74,145,221],[213,233,249],[1.04,.97,.90],.57,.99],
 [1000,[105,131,209],[255,211,161],[1.14,.92,.76],.55,.92],
 [1060,[114,76,137],[255,163,93],[1.23,.80,.60],.51,.82],
 [1095,[77,57,117],[234,123,105],[1.15,.77,.75],.47,.65],
 [1140,[42,49,98],[155,138,180],[.88,.80,1.06],.43,.48],
 [1200,[22,32,75],[99,127,185],[.74,.85,1.19],.39,.40],
 midnight
];
const pad=n=>('0'+n).slice(-2);
const stamp=t=>pad(Math.floor(t/60))+':'+pad(t%60);
const presets={dawn:365,day:720,sunset:1060,night:1320};
const names={dawn:'日出',day:'正午',sunset:'夕阳',night:'月夜'};
const smooth=t=>t*t*(3-2*t);
C.timeLight=t=>{
 const j=keys.findIndex(k=>k[0]>t),a=keys[j-1],b=keys[j],u=smooth((t-a[0])/(b[0]-a[0]));
 const mix=(x,y)=>x+(y-x)*u;
 const vector=k=>a[k].map((x,i)=>mix(x,b[k][i]));
 const dark=t<360||t>=1080,phase=dark?'night':t<451||t>=1000?'sunset':'day';
 // East at sunrise, west at sunset. The moon crosses the other half
 // of the orbit. Fade direct light as a body reaches the horizon.
 const v=(t-360)*Math.PI/720+(dark?Math.PI:0);
 const elevation=Math.sin(v),tilt=.22;
 return {phase,night:dark,sky:vector(1),air:vector(2),light:vector(3),base:mix(a[4],b[4]),daylight:mix(a[5],b[5]),
  directFade:smooth(Math.min(1,Math.abs(elevation)*7)),
  azimuth:+(Math.atan2(Math.cos(v),-elevation*tilt)*180/Math.PI).toFixed(1),
  altitude:Math.max(5,+(Math.asin(elevation*Math.sqrt(1-tilt*tilt))*180/Math.PI).toFixed(1))};
};
C.setTime=(d,t)=>{
 if(!Number.isFinite(t))return;
 t=C.clamp(Math.round(t),0,1439);
 const {phase,azimuth,altitude}=C.timeLight(t);
 d.weather=phase;
 Object.assign(d.tune,{time:t,azimuth,altitude});
};
C.timePreset=(d,key)=>{
 if(!Object.hasOwn(presets,key))return false;
 C.setTime(d,presets[key]);return true;
};
// Draw the small stepped day/night dial once at the current panel width.
// The slider itself is native and stays in the tab order.
function dial(cv){
 const w=cv.width=Math.max(64,Math.round(cv.clientWidth/2)),h=cv.height=12;
 const g=cv.getContext('2d');
 const ramp=g.createLinearGradient(0,0,w,0);
 for(const [t,c] of [[0,'#10132f'],[.15,'#2a2d65'],[.21,'#945880'],[.25,'#fb9047'],[.32,'#53a3dc'],[.51,'#287bc4'],[.68,'#509ddb'],[.75,'#f6893c'],[.79,'#a34367'],[.85,'#343364'],[1,'#10132f']])ramp.addColorStop(t,c);
 g.fillStyle=ramp;g.fillRect(0,0,w,h);
 const haze=g.createLinearGradient(0,0,0,h);haze.addColorStop(.24,'#ffecd000');haze.addColorStop(1,'#ffecd055');
 g.fillStyle=haze;g.fillRect(0,0,w,h);
 const pixel=(p,y,a,b,c)=>{g.fillStyle=c;g.fillRect(Math.round(w*p),y,a,b)};
 for(const x of [.024,.05,.106,.14,.16,.185,.81,.86,.894,.941,.982])pixel(x,Math.round(4+2*Math.sin(x*133)),1,1,'#f3f5ff');
 for(const x of [.34,.405,.555,.62]){
  const y=x<.4||x>.6?3:6;
  pixel(x,y,5,1,'#ffffffd4');pixel(x+1/w,y-1,2,1,'#ffffffd4');pixel(x,y+1,5,1,'#aedcf3aa');
 }
 for(let i=1;i<24;i++)pixel(i/24,i%6?11:9,1,3,'#221c39aa');
 pixel(.5-2/w,3,4,4,'#ffed83');pixel(.5-1/w,4,2,2,'#fffde3');
 for(const x of [.077,.923]){
  pixel(x-2/w,3,4,4,'#eaf3ff');pixel(x,3,1,2,'#b5c6e6');pixel(x-1/w,6,1,1,'#b5c6e6');
 }
}
C.mountClock=(d,live,commit,changeRealm)=>{
 const {$,esc}=C.app,host=$('weather');
 const bar=C.realmBar(d),day=C.environmentRealm(d)==='overworld';
 const bindRealm=()=>{
  const realm=$('realm-select'),biome=$('nether-type');
  realm.onchange=()=>changeRealm('realm',realm.value);
  if(biome)biome.onchange=()=>changeRealm('netherType',biome.value);
 };
 if(!day){host.innerHTML=bar;bindRealm();return}
 const items=Object.entries(d.lights).filter(([k])=>!(k in presets)).map(([k,v])=>[k,v.name]).concat(Object.entries(names));
 host.innerHTML=bar+`<div class="time-presets">${items.map(([k,name])=>`<button type="button" data-action="weather" data-val="${k}" title="${esc(name)}${presets[k]!=null?' · '+stamp(presets[k]):''}">${esc(name)}</button>`).join('')}</div>
  <div class="day-dial"><canvas aria-hidden="true"></canvas><input id="day-minute" type="range" min="0" max="1439" step="1" aria-label="场景时间" title="拖动改变时刻 · 方向键微调一分钟"></div>
  <input id="day-time" type="text" maxlength="5" autocomplete="off" spellcheck="false" aria-label="场景时刻，24 小时制" title="输入时分，如 16:30 · 上下键微调 · Shift 每次一小时">`;
 bindRealm();
 const range=$('day-minute'),input=$('day-time'),cv=host.querySelector('canvas');
 const minute=()=>d.tune.time??presets[d.weather]??720;
 const update=()=>{
  const t=minute();
  for(const b of host.querySelectorAll('button')){
   const k=b.dataset.val;
   b.setAttribute('aria-pressed',String(d.tune.time==null?d.weather===k:presets[k]===t));
  }
  input.value=stamp(t);range.value=t;range.setAttribute('aria-valuetext',stamp(t));
  range.classList.toggle('moon',t>=1080||t<360);
 };
 const start=()=>d.history?.flush();
 const set=t=>{if(!d.loading){C.setTime(d,t);live()}update()};
 range.onpointerdown=start;
 range.oninput=()=>set(+range.value);
 range.onchange=commit;
 input.onfocus=()=>{start();input.select()};
 input.onchange=()=>{
  const p=/^(\d{1,2})[:：]?(\d\d)$/.exec(input.value.trim());
  if(!p||+p[1]>23||+p[2]>59){update();C.app.toast('请输入 00:00 到 23:59 的时间');return}
  set(+p[1]*60+ +p[2]);commit();
 };
 input.onkeydown=e=>{
  if(e.key==='Escape'){e.stopPropagation();update();input.blur();return}
  if(e.key==='Enter'){e.preventDefault();input.blur();return}
  if(['ArrowUp','ArrowDown'].includes(e.key)){
   e.preventDefault();set((minute()+(e.key==='ArrowUp'?1:-1)*(e.shiftKey?60:1)+1440)%1440);commit();
  }
 };
 update();dial(cv);
};
})();
