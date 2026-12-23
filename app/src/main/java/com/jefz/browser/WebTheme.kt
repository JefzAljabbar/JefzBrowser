package com.jefz.browser

import android.net.Uri

fun isSearchPage(url: String): Boolean {
    val u = runCatching { Uri.parse(url) }.getOrNull() ?: return false
    val h = hostOf(url)
    val p = u.path.orEmpty()
    return (h.startsWith("google.") && p.startsWith("/search")) ||
        (h == "bing.com" && p.startsWith("/search")) ||
        h == "search.brave.com" ||
        (h == "duckduckgo.com" && url.contains("q="))
}

fun searchThemeJs(black: Boolean, glass: Boolean, accent: String): String =
    "(function(black,glass,accent){" + SEARCH_JS + "})($black,$glass,'$accent');"

private const val SEARCH_JS = """
var root=document.documentElement;if(!root||!document.body)return;
root.style.setProperty('--jz-a',accent);
// warna judul yang pernah diklik: kebalikan warna accent
function opposite(){
 var n=parseInt(accent.slice(1),16),R=n>>16&255,G=n>>8&255,B=n&255,mx=Math.max(R,G,B),df=mx-Math.min(R,G,B),hue=0;
 if(df)hue=60*(mx===R?((G-B)/df+6)%6:mx===G?(B-R)/df+2:(R-G)/df+4);
 root.style.setProperty('--jz-v','hsl('+Math.round((hue+180)%360)+',85%,'+(window.__jzT&&window.__jzT.light?38:66)+'%)');
}
opposite();
if(window.__jzT){if(window.__jzT.black!==black||window.__jzT.glass!==glass)location.reload();return;}
window.__jzT={black:black,glass:glass};
// ganti variabel warna = seluruh halaman dihitung ulang, jadi dibatasi
var accentAt=0;
window.__jzAccent=function(a){var n=Date.now();if(a===accent||n-accentAt<700)return;accentAt=n;accent=a;root.style.setProperty('--jz-a',a);opposite();};
var TITLE='a h3,a h2,h3 a,h2 a,a [role=heading],.snippet a .title';
var SITE='cite,cite *,.b_attribution,.b_attribution *,[data-testid=result-extras-url-link],[data-testid=result-extras-url-link] *,.snippet-url,.snippet-url *,.netloc,.tjvcx,.tjvcx *,.qLRx3b,.qLRx3b *,.ob9lvb,.ob9lvb *,.result__url';
var NAME='.VuuXrf,.VuuXrf *,.tptt,.site-name';
var URLRE=/^\s*(https?:\/\/)?([a-z0-9-]+\.)+[a-z]{2,}(\s*(\/|›).*)?\s*$/i;
function sumBg(el){var m=getComputedStyle(el).backgroundColor.match(/[\d.]+/g);return m&&(m.length<4||+m[3]>0)?+m[0]+ +m[1]+ +m[2]:null;}
var sum=sumBg(document.body);if(sum===null)sum=sumBg(root);
var dark=black||(sum!==null?sum<300:matchMedia('(prefers-color-scheme: dark)').matches);
var ttl=dark?'#E6E6EC':'#1B1C20';
window.__jzT.light=!dark;opposite();
var std=dark?'#DADCE0':'#202124';
var css='a,a *{color:'+ttl+'!important;-webkit-text-fill-color:'+ttl+'!important}';
css+=SITE+'{color:var(--jz-a)!important;-webkit-text-fill-color:var(--jz-a)!important}';
css+=NAME+'{color:'+std+'!important;-webkit-text-fill-color:'+std+'!important}';
css+=TITLE.split(',').map(function(q){return q+','+q+' *';}).join(',')+'{color:'+ttl+'!important;-webkit-text-fill-color:'+ttl+'!important}';
var seenCss=[];
['a:visited','a[data-jz-seen]'].forEach(function(a){
 [a+' h3',a+' h2',a+' [role=heading]',a+' .title','h3 '+a,'h2 '+a].forEach(function(q){seenCss.push('body '+q,'body '+q+' *');});
});
css+=seenCss.join(',')+'{color:var(--jz-v)!important;-webkit-text-fill-color:var(--jz-v)!important}';
if(black&&!glass)css+='html,body{background:#000!important;color-scheme:dark}';
if(glass){
 css+='html,body,body *,body *::before,body *::after{background-color:transparent!important}html,body{background:transparent!important}';
 css+='body [data-jz-card]{background-image:none!important;border:1px solid rgba(255,255,255,.08)!important;border-top-color:rgba(255,255,255,.42)!important;border-bottom-color:rgba(255,255,255,.20)!important;border-radius:28px!important;box-shadow:none!important;margin:8px 6px!important;overflow:hidden!important;box-sizing:border-box!important}';
 css+='body [data-jz-card]{text-shadow:0 1px 2px rgba(0,0,0,.9),0 0 6px rgba(0,0,0,.6)}';
 css+='body [data-jz-form] *::before,body [data-jz-form] *::after{background-image:none!important;box-shadow:none!important}';
 css+='body [data-jz-bar]{background-color:rgba(0,0,0,.5)!important;border:1px solid rgba(255,255,255,.14)!important;border-top-color:rgba(255,255,255,.42)!important;border-bottom-color:rgba(255,255,255,.22)!important;border-radius:23px!important;box-shadow:inset 0 0 12px rgba(255,255,255,.07)!important;box-sizing:border-box!important}';
 css+='body [data-jz-tab]{display:flex!important;align-items:center!important;justify-content:center!important;height:38px!important;box-sizing:border-box!important;margin:0 2px 0 0!important;padding:0 12px!important;background-color:rgba(255,255,255,.07)!important;border-radius:10px 10px 0 0!important;border-top:2px solid transparent!important;white-space:nowrap}';
 css+='body [data-jz-tab] *{border-color:transparent!important;margin-top:0!important;margin-bottom:0!important}';
 css+='body [data-jz-tab="on"]{background-color:rgba(255,255,255,.18)!important;border-top-color:var(--jz-a)!important}';
 css+='body [data-jz-bar][data-jz-more]{background-color:rgba(14,11,20,.96)!important}';
 css+='body [role=dialog],body [role=menu],body [role=listbox]{background-color:rgba(14,11,20,.9)!important;backdrop-filter:blur(16px)}';
}
var st=document.createElement('style');st.textContent=css;(document.head||root).appendChild(st);
function rgb(v){var m=v.match(/[\d.]+/g);return m?{r:+m[0],g:+m[1],b:+m[2],a:m.length>3?+m[3]:1}:null;}
function blue(c){return c.a>0.5&&c.b>150&&c.b-c.r>50&&c.b>=c.g-10;}
function gray(c){return Math.max(c.r,c.g,c.b)-Math.min(c.r,c.g,c.b)<28;}
function set(e,p,v){e.style.setProperty(p,v,'important');}
function paint(e){
 if(/^(IMG|VIDEO|CANVAS|IFRAME|SCRIPT|STYLE)$/.test(e.tagName))return;
 // judul diwarnai lewat CSS saja, supaya warna "pernah diklik" tidak tertimpa
 if(e.closest(TITLE))return;
 var a=e.closest('a'),h=a&&a.querySelector('h3,[role=heading]');
 var isName=e.matches(NAME),isUrl=!isName&&(e.matches(SITE)||(!e.firstElementChild&&URLRE.test(e.textContent)));
 var isHead=!isUrl&&!e.firstElementChild&&h&&e!==a&&!h.contains(e)&&(h.compareDocumentPosition(e)&2);
 if(isName||isUrl||isHead){var col=isUrl?'var(--jz-a)':std;set(e,'color',col);set(e,'-webkit-text-fill-color',col);if(!glass)return;}
 var s=getComputedStyle(e),bg=rgb(s.backgroundColor),fg=rgb(s.color),bd=rgb(s.borderBottomColor);
 if(bg&&bg.a>0.5){
  if(blue(bg)){set(e,'background-color','var(--jz-a)');set(e,'color','#000');return;}
  if(black&&gray(bg)&&(bg.r<80||bg.r>200)){
   if(!glass)set(e,'background-color','#000');
   else if(/^(fixed|sticky|absolute)$/.test(s.position)&&e.offsetHeight>40){set(e,'background-color','rgba(14,11,20,.86)');set(e,'backdrop-filter','blur(16px)');}
   else set(e,'background-color',/^(INPUT|TEXTAREA|FORM)$/.test(e.tagName)?'rgba(255,255,255,.08)':'transparent');
  }
 }
 if(black&&s.backgroundImage.indexOf('gradient')>=0&&/rgba?\((2\d|3\d|4\d), /.test(s.backgroundImage))set(e,'background-image','none');
 if(fg){
  if(blue(fg))set(e,'color',ttl);
  else if(black&&gray(fg)&&fg.r<120)set(e,'color','#C8C8D0');
 }
 if(bd&&blue(bd))set(e,'border-bottom-color','var(--jz-a)');
}
function target(a){
 try{var u=new URL(a.href,location.href);return u.pathname==='/url'&&(u.searchParams.get('q')||u.searchParams.get('url'))||u.href;}catch(x){return a.href;}
}
function seenList(){try{return JSON.parse(localStorage.getItem('jzSeen'))||[];}catch(x){return [];}}
function seen(){
 var l=seenList();
 [].forEach.call(document.querySelectorAll('a[href]'),function(a){
  if(a.querySelector('h3,h2,[role=heading],.title')||a.closest('h3,h2'))if(l.indexOf(target(a))>=0)a.setAttribute('data-jz-seen','');
 });
}
document.addEventListener('click',function(ev){
 var a=ev.target.closest&&ev.target.closest('a[href]');if(!a)return;
 var l=seenList(),h=target(a);
 if(l.indexOf(h)<0){l.push(h);try{localStorage.setItem('jzSeen',JSON.stringify(l.slice(-300)));}catch(x){}}
 seen();
},true);
// tiap elemen diwarnai sekali saja supaya scroll tidak tersendat
var done=new WeakSet();
function once(e){if(!done.has(e)){done.add(e);paint(e);}}
function scan(n){if(n.nodeType!==1)return;once(n);var l=n.getElementsByTagName('*');for(var i=0;i<l.length;i++)once(l[i]);}
 // tandai tiap kotak hasil. Keputusannya tetap, supaya card tidak pindah-pindah atau bertumpuk
var touched=false;
addEventListener('touchstart',function(){touched=true;},{passive:true,capture:true});
function kids(e){return [].filter.call(e.children,function(k){return k.offsetHeight>44;});}
function mark(e,depth){
 kids(e).forEach(function(k){
  var on=k.hasAttribute('data-jz-card'),h=k.offsetHeight;
  // card yang sudah disentuh/dilihat tidak diubah lagi (mis. "Orang lain juga bertanya" dibuka)
  if(on&&touched&&h<innerHeight*2)return;
  var c=kids(k);
  if(c.length>1&&h>innerHeight*0.9)k.__jzSplit=true;
  if(c.length===1&&h-c[0].offsetHeight<24)k.__jzPass=true;
  if(depth<5&&c.length&&(k.__jzSplit||k.__jzPass&&c.length===1)){
   if(on)k.removeAttribute('data-jz-card');
   mark(k,depth+1);return;
  }
  if(on||k.parentElement.closest('[data-jz-card]'))return;
  if(k.querySelector('[data-jz-card]')){
   // isi menyusul setelah anaknya terlanjur ditandai: satukan, tidak boleh card di dalam card
   if(touched){mark(k,depth+1);return;}
   [].forEach.call(k.querySelectorAll('[data-jz-card]'),function(x){x.removeAttribute('data-jz-card');});
  }
  k.setAttribute('data-jz-card','');k.style.removeProperty('background-color');
 });
}
var barDone=new WeakSet();
function bars(){
 [].forEach.call(document.querySelectorAll('input[name=q],textarea[name=q]'),function(i){
  var e=i;while(e.parentElement&&e.parentElement!==document.body&&e.parentElement.offsetHeight<=60)e=e.parentElement;
  if(e!==i)e.setAttribute('data-jz-bar','');
  // efek pudar putih di ujung kolom search: buang semua gradient di dalam form
  var f=i.closest('form')||e;f.setAttribute('data-jz-form','');
  [f].concat([].slice.call(f.querySelectorAll('*'))).forEach(function(x){
   if(getComputedStyle(x).backgroundImage.indexOf('gradient')>=0)set(x,'background-image','none');
  });
 });
 [].forEach.call(document.querySelectorAll('a,button,[role=button]'),function(e){
  if(barDone.has(e))return;
  var h=e.offsetHeight;if(!h)return;barDone.add(e);
  if(h<28||h>60||e.offsetWidth<64||e.closest('[data-jz-bar],[data-jz-tab]'))return;
  if(/^(tampilkan lainnya|show more)/i.test(e.textContent.trim()))e.setAttribute('data-jz-more','');
  var s=getComputedStyle(e);if(parseFloat(s.borderTopLeftRadius)>=16&&parseFloat(s.borderTopWidth)>0)e.setAttribute('data-jz-bar','');
 });
}
function tabs(){
 var a=[].filter.call(document.querySelectorAll('a[href*="udm="],a[href*="tbm="],.b_scopebar li a'),function(x){var r=x.getBoundingClientRect();return r.height&&r.top+window.scrollY<260;})[0];
 if(!a)return;
 while(a.parentElement&&a.parentElement.children.length<3)a=a.parentElement;
 var row=a.parentElement;if(!row||row===document.body||row.offsetHeight>80)return;
 [].forEach.call(row.children,function(t){
  if(!t.textContent.trim())return;
  var on=t.matches('.b_active,[aria-current],[selected]')||t.querySelector('[aria-current],[selected]')||!(t.matches('a[href]')||t.querySelector('a[href]'));
  t.setAttribute('data-jz-tab',on?'on':'');
 });
}
function all(){
 scan(document.body);
 seen();
 if(glass){tabs();bars();}
 if(glass)[].forEach.call(document.querySelectorAll('#rso,#b_results,#results,[data-testid=mainline]'),function(r){mark(r,0);});
}
// hasil baru cepat diproses (sebelum frame berikutnya), perubahan class saja cukup jarang
var timer=0,last=0,due=0;
function later(gap){
 var at=Math.max(Date.now(),last+gap);
 if(timer){if(at>=due)return;clearTimeout(timer);}
 due=at;timer=setTimeout(function(){requestAnimationFrame(function(){timer=0;last=Date.now();all();});},at-Date.now());
}
all();
[600,1500,3000].forEach(function(t){setTimeout(all,t);});
window.addEventListener('load',function(){done=new WeakSet();barDone=new WeakSet();later(0);});
new MutationObserver(function(m){later(m.some(function(x){return x.type==='childList';})?150:600);})
 .observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['class']});
"""

/** Efek Liquid untuk web lain yang latarnya masih polos (tanpa gambar/canvas sendiri). */
fun siteThemeJs(accent: String, opposite: String): String =
    "(function(accent,opposite){" + SITE_JS + "})('$accent','$opposite');"

private const val SITE_JS = """
var root=document.documentElement,b=document.body;if(!root||!b||!window.JzBridge||!JzBridge.onGlass)return;
root.style.setProperty('--jz-a',accent);root.style.setProperty('--jz-v',opposite);
if(window.__jzG!==undefined){JzBridge.onGlass(window.__jzG);return;}
if(!window.__jzW)window.__jzW=Date.now();
if(document.readyState==='loading'||document.readyState!=='complete'&&Date.now()-window.__jzW<600)return;
function plain(){
 if(getComputedStyle(root).backgroundImage!=='none'||getComputedStyle(b).backgroundImage!=='none')return false;
 var l=b.getElementsByTagName('*');
 for(var i=0;i<l.length;i++){
  var e=l[i];if(e.clientWidth<innerWidth*0.9||e.clientHeight<innerHeight*0.9)continue;
  var s=getComputedStyle(e);
  if((/fixed|absolute/.test(s.position)||+s.zIndex<0)&&(/^(CANVAS|VIDEO|IMG)$/.test(e.tagName)||s.backgroundImage!=='none'))return false;
 }
 return true;
}
window.__jzG=plain();JzBridge.onGlass(window.__jzG);
if(!window.__jzG)return;
var css='html,body{background:transparent!important;color-scheme:dark}body{color:#E6E6EC}'
 +'img[src*="wordmark"],img[class*="wordmark"]{filter:invert(1) hue-rotate(180deg)!important}[data-jz-t]{color:#DCDCE4!important}[data-jz-c]{color:var(--jz-c)!important}'
 +'[data-jz-card]{background-image:none!important;border:1px solid rgba(255,255,255,.08)!important;border-top-color:rgba(255,255,255,.42)!important;border-bottom-color:rgba(255,255,255,.2)!important;border-radius:24px!important;box-shadow:none!important;box-sizing:border-box!important;text-shadow:0 1px 2px rgba(0,0,0,.9)}'
 +'body h1 a:visited,body h2 a:visited,body h3 a:visited,body a:visited h1,body a:visited h2,body a:visited h3{color:var(--jz-v)!important}';
var st=document.createElement('style');st.textContent=css;(document.head||root).appendChild(st);
function rgb(v){var m=v.match(/[\d.]+/g);return m?{r:+m[0],g:+m[1],b:+m[2],a:m.length>3?+m[3]:1}:null;}
function neutral(c){return !!c&&Math.max(c.r,c.g,c.b)-Math.min(c.r,c.g,c.b)<48;}
function set(e,p,v){e.style.setProperty(p,v,'important');}
// false = belum cukup besar (isi masih dimuat), dicoba lagi nanti
function card(e,r){
 if(e===b||e.hasAttribute('data-jz-card'))return true;
 if(r.width<innerWidth*0.6||r.height<70)return false;
 // tidak boleh card di dalam card, dari arah mana pun
 if(r.height>innerHeight*0.9||e.parentElement.closest('[data-jz-card]')||e.querySelector('[data-jz-card]'))return true;
 e.setAttribute('data-jz-card','');e.style.removeProperty('background-color');
 set(e,'background-color','transparent');
 if(parseFloat(getComputedStyle(e).paddingLeft)<8)set(e,'padding','10px');
 return true;
}
var pending=[];
function ask(e,r){if(!card(e,r)&&!e.__jzAsk){e.__jzAsk=true;pending.push(e);}}
function retry(){
 pending=pending.filter(function(e){
  if(e.isConnected&&!card(e,e.getBoundingClientRect()))return true;
  e.__jzAsk=false;return false;
 });
}
function paint(e){
 if(/^(IMG|VIDEO|CANVAS|IFRAME|SCRIPT|STYLE|PICTURE)$/.test(e.tagName)||/svg/.test(e.namespaceURI)||e.hasAttribute('data-jz-p'))return;
 e.setAttribute('data-jz-p','');
 var s=getComputedStyle(e),bg=rgb(s.backgroundColor),fg=rgb(s.color),gi=s.backgroundImage,solid=!!bg&&bg.a>0.5,keep=false;
 if(gi!=='none'&&!e.__jzOn){
  var g=gi.indexOf('url(')<0&&gi.match(/rgba?\([^)]*\)/g);
  if(g&&g.every(function(v){return neutral(rgb(v));}))set(e,'background-image','none');else keep=true;
 }
 // tombol / kotak berwarna dibiarkan apa adanya beserta teksnya
 if(solid&&!neutral(bg))keep=true;
 if(keep&&e!==b)e.setAttribute('data-jz-k','');
 if(solid&&!keep&&e!==b){
  var r=e.getBoundingClientRect();
  if(/fixed|sticky|absolute/.test(s.position)&&r.height>40){set(e,'background-color','rgba(14,11,20,.86)');set(e,'backdrop-filter','blur(16px)');}
  else if(/^(INPUT|TEXTAREA|SELECT|BUTTON)$/.test(e.tagName))set(e,'background-color','rgba(255,255,255,.1)');
  else if(r.height<=60){set(e,'background-color','rgba(255,255,255,.1)');if(/^(DIV|LI|ARTICLE|SECTION)$/.test(e.tagName))ask(e,r);}
  else{set(e,'background-color','transparent');ask(e,r);}
 }else if(!solid&&(e.tagName==='ARTICLE'||/(^|[-_ ])card([-_ ]|$)/i.test(e.className)||s.boxShadow!=='none'))ask(e,e.getBoundingClientRect());
 // teks gelap diterangkan supaya terbaca di atas latar Liquid
 if(fg&&!e.closest('[data-jz-k]')&&(fg.r*0.299+fg.g*0.587+fg.b*0.114)<140){
  if(neutral(fg))e.setAttribute('data-jz-t','');
  else{set(e,'--jz-c','rgb('+[fg.r,fg.g,fg.b].map(function(v){return Math.round(v+(255-v)*0.55);}).join(',')+')');e.setAttribute('data-jz-c','');}
 }
}
function all(){
 paint(b);
 var l=b.getElementsByTagName('*');for(var i=0;i<l.length;i++)paint(l[i]);
 retry();
}
var raf=0,slow=0,added=[];
function fresh(){
 cancelAnimationFrame(raf);clearTimeout(slow);raf=slow=0;
 added.splice(0).forEach(function(n){if(!n.isConnected)return;paint(n);var l=n.getElementsByTagName('*');for(var i=0;i<l.length;i++)paint(l[i]);});
 retry();
}
all();
// CSS yang datang belakangan bisa menghitamkan teks lagi: periksa ulang sedikit demi sedikit,
// tidak saat sedang scroll dan tidak beruntun
var queue=[],busy=false,again=0,lastScroll=0,lastFull=0;
addEventListener('scroll',function(){lastScroll=Date.now();},{passive:true,capture:true});
function step(){
 for(var n=0;queue.length&&n<150;n++){var e=queue.pop();if(e.isConnected){e.removeAttribute('data-jz-p');paint(e);}}
 if(queue.length)setTimeout(step,16);else{busy=false;retry();}
}
function recheck(){
 if(again)return;
 again=setTimeout(function(){
  again=0;
  if(Date.now()-lastScroll<300||Date.now()-lastFull<1500){recheck();return;}
  lastFull=Date.now();
  queue=[b].concat([].slice.call(b.getElementsByTagName('*'))).reverse();if(!busy){busy=true;step();}
 },250);
}
addEventListener('load',recheck);
document.addEventListener('load',function(e){
 if(e.target.tagName==='LINK')recheck();
 else if(e.target.tagName==='IMG'&&!slow)slow=setTimeout(fresh,120);
},true);
if(document.head)new MutationObserver(recheck).observe(document.head,{childList:true});
[1500,4000].forEach(function(w){setTimeout(recheck,w);});
new MutationObserver(function(m){
 var news=false;
 m.forEach(function(x){
  if(x.type==='attributes'){if(x.target===b||x.target===root)recheck();else{x.target.removeAttribute('data-jz-p');added.push(x.target);}}
  [].forEach.call(x.addedNodes,function(n){if(n.nodeType===1){added.push(n);news=true;}});
 });
 // konten baru langsung diwarnai sebelum tampil (tidak berkedip putih)
 if(news){if(!raf)raf=requestAnimationFrame(fresh);}
 else if(!slow&&!raf)slow=setTimeout(fresh,120);
}).observe(b,{childList:true,subtree:true,attributes:true,attributeFilter:['class']});
"""

/**
 * Memberi ruang setinggi header di atas halaman, supaya header bisa bergerak bersama halaman.
 * Elemen fixed/sticky di atas ikut diturunkan sebesar header yang sedang terlihat.
 */
fun insetJs(headerPx: Int, statusPx: Int, navPx: Int, viewWidth: Int, dark: Boolean): String =
    "(function(px,sp,nv,vw,dark){" + INSET_JS + "})($headerPx,$statusPx,$navPx,$viewWidth,$dark);"

private const val INSET_JS = """
var d=document,r=d.documentElement,b=d.body;if(!r||!b||!vw)return;
var s=window.__jzI;
if(!s){
 s=window.__jzI={off:0,last:scrollY,h:0,sp:0,nv:0,pad:false,t:0,dirty:true};
 new MutationObserver(function(m){if(m.some(function(x){return x.target!==r;}))s.dirty=true;})
  .observe(r,{childList:true,subtree:true,attributes:true,attributeFilter:['class','style','hidden']});
 s.st=d.createElement('style');r.appendChild(s.st);
 // kaca status bar & navigation bar dibuat di dalam halaman, supaya isi web benar-benar ikut buram
 s.g=d.createElement('div');s.g.id='jz-glass';r.appendChild(s.g);
 s.n=d.createElement('div');s.n.id='jz-nav';r.appendChild(s.n);
 // bar fixed/sticky milik web dirapatkan: celah bekas bar lain yang disembunyikan web dibuang
 // rapatkan bar web ke address bar, diukur dari isi yang benar-benar terlihat (bukan kotaknya)
 s.bars=[];
 s.tidy=function(){
  if(!s.pad)return;
  var T=parseFloat(r.style.getPropertyValue('--jz-top'))||0,a=[],end=T;
  s.bars.forEach(function(e){
   var c=getComputedStyle(e),g=e.__jzG||0;
   if(!e.isConnected||!/fixed|sticky/.test(c.position)||c.visibility==='hidden'||c.opacity==='0')return;
   if(c.position==='sticky'&&e.getBoundingClientRect().top+g>(parseFloat(c.top)||0)+1){a.push({e:e,top:1e9,bot:0});return;}
   var top=1e9,bot=-1e9,l=e.querySelectorAll('a,button,img,svg,input,[role=tab],[role=button],span');
   for(var i=0;i<l.length&&i<80;i++){
    var q=l[i].getBoundingClientRect();
    if(!q.height||!q.width||q.right<=0||q.left>=innerWidth||q.bottom+g<=T+2)continue;
    top=Math.min(top,q.top+g);bot=Math.max(bot,q.bottom+g);
   }
   // bar yang isinya terlihat menempati seluruh tinggi kotaknya
   if(bot>-1e9)bot=Math.max(bot,e.getBoundingClientRect().bottom+g);
   a.push({e:e,top:top,bot:bot});
  });
  a.sort(function(x,y){return x.top-y.top;}).forEach(function(x){
   var g=0;
   if(x.top<T+140){g=x.top-end>24?Math.round(x.top-end-10):0;end=Math.max(end,x.bot-g);}
   if(g!==(x.e.__jzG||0)){x.e.__jzG=g;if(g)x.e.style.setProperty('translate','0 '+(-g)+'px','important');else x.e.style.removeProperty('translate');}
  });
 };
 // tiap frame selama 0,7 detik setelah scroll / sentuh, supaya tanpa jeda
 s.until=0;s.run=false;
 s.kick=function(){
  s.until=Date.now()+700;if(s.run)return;s.run=true;
  requestAnimationFrame(function f(){s.tidy();if(Date.now()<s.until)requestAnimationFrame(f);else s.run=false;});
 };
 s.top=function(){
  var y=Math.max(scrollY,0);
  s.off=Math.max(0,Math.min(s.off+y-s.last,s.h,y));s.last=y;
  r.style.setProperty('--jz-top',(s.pad?Math.max(s.h-s.off,s.sp):0)+'px');
 };
 addEventListener('scroll',s.top,{passive:true});
 addEventListener('scroll',function(){s.moved=Date.now();s.kick();},{passive:true});
 addEventListener('click',function(){s.kick();},true);
 // menu yang baru dibuka langsung diperiksa
 addEventListener('click',function(){[60,350].forEach(function(w){setTimeout(function(){s.t=0;if(s.scan)s.scan();},w);});},true);
}
var k=innerWidth/vw;
s.h=Math.round(px*k);s.sp=Math.round(sp*k);s.nv=Math.round(nv*k);
// web bergaya aplikasi (menu tetap / kotak scroll sendiri): jangan diubah, taruh di bawah header
function appLike(){
 var l=b.getElementsByTagName('*');
 for(var i=-1;i<l.length;i++){
  var e=i<0?b:l[i],h=e.clientHeight,q=e.getBoundingClientRect();
  if(h>innerHeight*0.6){if(/auto|scroll/.test(getComputedStyle(e).overflowY))return true;}
  else if(q.height&&q.bottom>0&&q.top<s.h+40){
   var c=getComputedStyle(e);
   if(/fixed|sticky/.test(c.position)&&!decor(e,c)&&e.querySelector('a,button,[role=button]'))return true;
  }
 }
 return false;
}
var locked=(d.scrollingElement||r).scrollHeight-(s.pad?s.h+s.nv:0)<=innerHeight+8
 &&(/hidden|clip/.test(getComputedStyle(r).overflowY+getComputedStyle(b).overflowY)||appLike());
s.pad=!locked;
var tone=dark?'0,0,0':'255,255,255';
var clear=(window.__jzT&&window.__jzT.glass)||window.__jzG;
function glass(id,edge,h,dir){
 return '#'+id+'{display:block!important;position:fixed!important;'+edge+':0!important;left:0!important;right:0!important;height:'+h+'!important;'
 +'z-index:2147483647!important;pointer-events:none!important;'
 +'background:linear-gradient('+dir+',rgba('+tone+',.34),rgba('+tone+',.14))!important;'
 +'-webkit-backdrop-filter:blur(8px)!important;backdrop-filter:blur(8px)!important}';
}
var css=s.pad?'html{padding-top:'+s.h+'px!important;padding-bottom:'+s.nv+'px!important}'
 +'[data-jz-fix=f]{margin-top:var(--jz-top)!important}'
 +'[data-jz-fix=F]{padding-top:calc(var(--jz-p,0px) + var(--jz-top))!important;box-sizing:border-box!important}'
 +'[data-jz-fix=s]{top:calc(var(--jz-o,0px) + var(--jz-top))!important}'
 +'[data-jz-fix=a]{margin-top:'+s.h+'px!important}'
 +'[data-jz-bot=f]{margin-bottom:'+s.nv+'px!important}'
 +'[data-jz-bot=F]{padding-bottom:calc(var(--jz-pb,0px) + '+s.nv+'px)!important;box-sizing:border-box!important}'
 +'[data-jz-bot=s]{bottom:calc(var(--jz-ob,0px) + '+s.nv+'px)!important}'
 +glass('jz-glass','top','var(--jz-top)','to bottom')
 +(s.nv?glass('jz-nav','bottom',s.nv+'px','to top'):'#jz-nav{display:none!important}')
 +(clear&&!window.__jzL?'#jz-glass,#jz-nav{display:none!important}':'')
 :'#jz-glass,#jz-nav{display:none!important}';
if(s.st.textContent!==css)s.st.textContent=css;
if(window.JzBridge&&JzBridge.onInset)JzBridge.onInset(s.pad);
s.top();
function inner(e){
 for(var p=e.parentElement;p&&p!==b&&p!==r;p=p.parentElement)if(/auto|scroll/.test(getComputedStyle(p).overflowY))return true;
 return false;
}
// background / hiasan milik web tidak boleh digeser
function decor(e,c){return /^(canvas|video|img|iframe|svg)$/i.test(e.tagName)||c.pointerEvents==='none'||+c.zIndex<0;}
// elemen setinggi layar hanya diberi ruang kalau ada tombol menu yang tertutup
function covered(e,low){
 return [].some.call(e.querySelectorAll('a,button,input,textarea,select,[role=button],[role=menuitem],[role=tab]'),function(x){
  var q=x.getBoundingClientRect();
  return q.height&&(low?q.bottom>innerHeight-s.nv&&q.top<innerHeight:q.top<s.h&&q.bottom>0);
 });
}
// semua menu di area header & navigation bar (fixed, sticky, absolute) digeser supaya tidak tertutup
s.scan=function(){
 var now=Date.now();if(!s.pad||now-s.t<700||now-(s.moved||0)<400)return;
 // halaman tidak berubah dan tidak di-scroll: tidak perlu diperiksa ulang
 if(!s.dirty&&!((s.moved||0)>s.t))return;
 s.dirty=false;s.t=now;
 var l=b.getElementsByTagName('*'),flat=getComputedStyle(b).position==='static',bars=[];
 for(var j=0;j<l.length;j++){
  var x=l[j],w=x.offsetWidth,h=x.offsetHeight;
  if(w<innerWidth*0.9||!h||h>innerHeight*0.4||x.getBoundingClientRect().top>s.h+140)continue;
  if(/fixed|sticky/.test(getComputedStyle(x).position)&&!bars.some(function(o){return o.contains(x);}))bars.push(x);
 }
 s.bars.forEach(function(o){if(bars.indexOf(o)<0&&o.__jzG){o.__jzG=0;o.style.removeProperty('translate');}});
 s.bars=bars;
 for(var i=-1;i<l.length;i++){
  var e=i<0?b:l[i],m=e.getAttribute('data-jz-fix'),n=e.getAttribute('data-jz-bot');
  if(m&&getComputedStyle(e).position!==(m==='s'?'sticky':m==='a'?'absolute':'fixed')){e.removeAttribute('data-jz-fix');m=null;}
  if(n&&getComputedStyle(e).position!==(n==='s'?'sticky':'fixed')){e.removeAttribute('data-jz-bot');n=null;}
  if(m&&n)continue;
  var q=e.getBoundingClientRect();
  if(!q.width||!q.height||q.bottom<=0||q.top>=innerHeight)continue;
  var up=!m&&q.top<s.h,low=!n&&s.nv&&q.bottom>innerHeight-s.nv;
  if(!up&&!low)continue;
  var c=getComputedStyle(e),p=c.position,t=parseFloat(c.top),u=parseFloat(c.bottom),tall=q.height>innerHeight*0.5;
  if(p==='static'||p==='relative'||decor(e,c))continue;
  if(p==='fixed'){
   if(up&&t<s.h&&(!tall||covered(e,false))){
    if(tall)e.style.setProperty('--jz-p',c.paddingTop);
    e.setAttribute('data-jz-fix',tall?'F':'f');
   }
   if(low&&u<s.nv&&(!tall||covered(e,true))){
    if(tall)e.style.setProperty('--jz-pb',c.paddingBottom);
    e.setAttribute('data-jz-bot',tall?'F':'f');
   }
  }else if(p==='sticky'){
   if(inner(e))continue;
   if(up&&t<s.h){e.style.setProperty('--jz-o',Math.max(t,0)+'px');e.setAttribute('data-jz-fix','s');}
   else if(low&&u<s.nv){e.style.setProperty('--jz-ob',Math.max(u,0)+'px');e.setAttribute('data-jz-bot','s');}
  }else if(up&&p==='absolute'&&(!tall||covered(e,false))){
   if((e===b||!e.offsetParent||e.offsetParent===b&&flat)&&q.top+scrollY<s.h-1)e.setAttribute('data-jz-fix','a');
  }
 }
};
var key=[s.h,s.sp,s.nv,s.pad,dark].join(),changed=key!==s.key;
if(changed){s.key=key;s.dirty=true;}
s.scan();
s.tidy();
if(changed)s.kick();
"""
