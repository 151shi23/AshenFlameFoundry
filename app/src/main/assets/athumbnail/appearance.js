(()=>{
'use strict';
const A=window.CoverStudio.app,{$,icon,btn}=A,key='athumbnail.appearance',root=document.documentElement;
const styles={classic:['默认界面','原有配色和控件'],graphite:['简洁深色','石墨灰 · 单色图标 · 等宽数字'],paper:['简洁浅色','浅灰面板 · 深色画布 · 等宽数字']};
function set(k){
 if(!Object.hasOwn(styles,k))k='classic';
 root.dataset.ui=k;$('appearance').title='界面风格 · '+styles[k][0];
}
try{set(localStorage.getItem(key))}catch{set('classic')}
$('appearance').onclick=()=>{
 const selected=root.dataset.ui;
 A.modal('界面风格',`<div id="appearance-list">${Object.entries(styles).map(([id,[name,desc]])=>`<button data-theme="${id}" aria-pressed="${id===selected}"><i></i><span><b>${name}</b><small>${desc}</small></span>${id===selected?icon('check'):''}</button>`).join('')}</div>`,
  '<button type="button" aria-haspopup="dialog" data-choose-language>界面语言</button>'+btn('close','返回'),415);
 $('appearance-list').onclick=e=>{
  const k=e.target.closest('[data-theme]')?.dataset.theme;if(!k)return;
  set(k);try{localStorage.setItem(key,k)}catch{}A.close();window.dispatchEvent(new Event('resize'));
 };
};
})();
