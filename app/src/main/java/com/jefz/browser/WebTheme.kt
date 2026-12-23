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
if(window.__jzT){if(window.__jzT.black!==black||window.__jzT.glass!==glass)location.reload();return;}
window.__jzT={black:black,glass:glass};
var TITLE='a h3,a h2,h3 a,h2 a,a [role=heading],.snippet a .title';
var SITE='cite,cite *,.b_attribution,.b_attribution *,.tptt,[data-testid=result-extras-url-link],[data-testid=result-extras-url-link] *,.snippet-url,.snippet-url *,.site-name,.netloc,.VuuXrf,.VuuXrf *,.tjvcx,.tjvcx *,.qLRx3b,.qLRx3b *,.ob9lvb,.ob9lvb *,.b_tpcn,.b_tpcn *,.result__url';
var URLRE=/^\s*(https?:\/\/)?([a-z0-9-]+\.)+[a-z]{2,}(\s*(\/|›).*)?\s*$/i;
var m0=getComputedStyle(document.body).backgroundColor.match(/[\d.]+/g);
var dark=black||(m0&&(m0.length<4||+m0[3]>0)&&+m0[0]+ +m0[1]+ +m0[2]<300);
var ttl=dark?'#E6E6EC':'#1B1C20';
var css='a,a:visited,'+SITE+'{color:var(--jz-a)!important;-webkit-text-fill-color:var(--jz-a)!important}';
css+=TITLE.split(',').map(function(q){return q+','+q+' *';}).join(',')+'{color:'+ttl+'!important;-webkit-text-fill-color:'+ttl+'!important}';
if(black&&!glass)css+='html,body{background:#000!important;color-scheme:dark}';
if(glass){
 css+='html,body,body *,body *::before,body *::after{background-color:transparent!important}html,body{background:transparent!important}';
 css+='body [data-jz-card]{background-image:linear-gradient(135deg,rgba(255,255,255,.12),rgba(0,0,0,.66) 30%,rgba(0,0,0,.60) 75%,rgba(255,255,255,.08))!important;border:1px solid rgba(255,255,255,.14)!important;border-top-color:rgba(255,255,255,.42)!important;border-bottom-color:rgba(255,255,255,.22)!important;border-radius:28px!important;box-shadow:inset 0 0 18px rgba(255,255,255,.08),0 6px 16px rgba(0,0,0,.4)!important;margin:8px 6px!important;overflow:hidden!important;box-sizing:border-box!important}';
 css+='body [data-jz-bar]{background-color:rgba(0,0,0,.5)!important;border:1px solid rgba(255,255,255,.14)!important;border-top-color:rgba(255,255,255,.42)!important;border-bottom-color:rgba(255,255,255,.22)!important;border-radius:23px!important;box-shadow:inset 0 0 12px rgba(255,255,255,.07)!important;box-sizing:border-box!important}';
 css+='body [data-jz-tab]{display:flex!important;align-items:center!important;justify-content:center!important;height:38px!important;box-sizing:border-box!important;margin:0 2px 0 0!important;padding:0 12px!important;background-color:rgba(255,255,255,.07)!important;border-radius:10px 10px 0 0!important;border-top:2px solid transparent!important;white-space:nowrap}';
 css+='body [data-jz-tab] *{border-color:transparent!important;margin-top:0!important;margin-bottom:0!important}';
 css+='body [data-jz-tab="on"]{background-color:rgba(255,255,255,.18)!important;border-top-color:var(--jz-a)!important}';
 css+='body [role=dialog],body [role=menu],body [role=listbox]{background-color:rgba(14,11,20,.9)!important;backdrop-filter:blur(16px)}';
}
var st=document.createElement('style');st.textContent=css;document.head.appendChild(st);
function rgb(v){var m=v.match(/[\d.]+/g);return m?{r:+m[0],g:+m[1],b:+m[2],a:m.length>3?+m[3]:1}:null;}
function blue(c){return c.a>0.5&&c.b>150&&c.b-c.r>50&&c.b>=c.g-10;}
function gray(c){return Math.max(c.r,c.g,c.b)-Math.min(c.r,c.g,c.b)<28;}
function set(e,p,v){e.style.setProperty(p,v,'important');}
function paint(e){
 if(/^(IMG|VIDEO|CANVAS|IFRAME|SCRIPT|STYLE)$/.test(e.tagName))return;
 if(e.closest(TITLE)||(e.querySelector('h3,h2,[role=heading]')&&e.tagName==='A')){
  if(e.closest(TITLE))set(e,'color',ttl);
  if(e.tagName!=='A')return;
 }
 var a=e.closest('a'),h=a&&a.querySelector('h3,[role=heading]');
 if((!e.firstElementChild&&URLRE.test(e.textContent))||e.matches(SITE)||(h&&e!==a&&!h.contains(e)&&!e.contains(h)&&(h.compareDocumentPosition(e)&2))){set(e,'color','var(--jz-a)');set(e,'-webkit-text-fill-color','var(--jz-a)');if(!glass)return;}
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
  if(blue(fg))set(e,'color','var(--jz-a)');
  else if(black&&gray(fg)&&fg.r<120)set(e,'color','#C8C8D0');
 }
 if(bd&&blue(bd))set(e,'border-bottom-color','var(--jz-a)');
}
function scan(n){if(n.nodeType!==1)return;paint(n);var l=n.getElementsByTagName('*');for(var i=0;i<l.length;i++)paint(l[i]);}
// tandai tiap kotak hasil; pembungkus yang terlalu tinggi dipecah lagi
function kids(e){return [].filter.call(e.children,function(k){return k.offsetHeight>44;});}
function mark(e,depth){
 kids(e).forEach(function(k){
  var c=kids(k);
  if(depth<5&&c.length&&(c.length===1&&k.offsetHeight-c[0].offsetHeight<24||c.length>1&&k.offsetHeight>innerHeight*0.9)){k.removeAttribute('data-jz-card');mark(k,depth+1);}
  else if(!k.parentElement.closest('[data-jz-card]'))k.setAttribute('data-jz-card','');
 });
}
function bars(){
 [].forEach.call(document.querySelectorAll('input[name=q],textarea[name=q]'),function(i){
  var e=i;while(e.parentElement&&e.parentElement!==document.body&&e.parentElement.offsetHeight<=60)e=e.parentElement;
  if(e!==i)e.setAttribute('data-jz-bar','');
 });
 [].forEach.call(document.querySelectorAll('a,button,[role=button]'),function(e){
  var h=e.offsetHeight;if(h<28||h>60||e.offsetWidth<64||e.closest('[data-jz-bar],[data-jz-tab]'))return;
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
 if(glass){tabs();bars();}
 if(glass)[].forEach.call(document.querySelectorAll('#rso,#b_results,#results,[data-testid=mainline]'),function(r){mark(r,0);});
}
var timer=0;
function later(){if(!timer)timer=setTimeout(function(){timer=0;all();},250);}
all();
[600,1500,3000].forEach(function(t){setTimeout(all,t);});
window.addEventListener('load',later);
new MutationObserver(later).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['class']});
"""

fun statusLensJs(on: Boolean, heightPx: Int, widthPx: Int, rgb: Int): String =
    "(function(on,px,vw,c){" + LENS_JS + "})($on,$heightPx,$widthPx,'#%06X');".format(rgb)

private const val LENS_JS = """
var d=document,old=d.getElementById('__jzLens');
if(!on){if(old)old.remove();return;}
if(!d.body||!vw)return;
var h=Math.ceil(px*window.innerWidth/vw),NS='http://www.w3.org/2000/svg';
if(old)old.remove();
var box=d.createElement('div');box.id='__jzLens';
box.style.cssText='position:fixed;left:0;top:0;right:0;height:'+h+'px;z-index:2147483647;pointer-events:none';
function el(p,n,at){var e=d.createElementNS(NS,n);for(var k in at)e.setAttribute(k,at[k]);p.appendChild(e);return e;}
var svg=el(box,'svg',{width:0,height:0});
var f=el(svg,'filter',{id:'__jzF',x:'0',y:'0',width:'100%',height:'100%','color-interpolation-filters':'sRGB'});
el(f,'feTurbulence',{type:'fractalNoise',baseFrequency:'0.008 0.045',numOctaves:'1',seed:'7',result:'n'});
el(f,'feDisplacementMap',{'in':'SourceGraphic',in2:'n',scale:'34',xChannelSelector:'R',yChannelSelector:'G'});
var g=d.createElement('div');
g.style.cssText='position:absolute;left:0;top:0;right:0;bottom:0;border-bottom:1px solid rgba(255,255,255,.22);box-shadow:inset 0 -2px 3px rgba(255,255,255,.14);background:'+c+'59';
g.style.backdropFilter='blur(7px) saturate(150%)';
g.style.backdropFilter='url(#__jzF) blur(5px) saturate(150%)';
box.appendChild(g);d.documentElement.appendChild(box);
"""
