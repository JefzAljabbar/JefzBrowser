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

fun searchThemeJs(black: Boolean, accent: String): String =
    "(function(black,accent){" + SEARCH_JS + "})($black,'$accent');"

private const val SEARCH_JS = """
var root=document.documentElement;if(!root||!document.body)return;
root.style.setProperty('--jz-a',accent);
if(window.__jzT){if(window.__jzT.black!==black)location.reload();else window.__jzT.tick();return;}
window.__jzT={black:black,tick:function(){}};
var css='a,a:visited,a h3,a:visited h3{color:var(--jz-a)!important}';
if(black)css+='html,body,#main,#cnt,#rcnt,#center_col,#searchform,#appbar,#top_nav,header,footer,#b_content,#b_header{background:#000!important;color-scheme:dark}*::before,*::after{background-image:none!important}';
var st=document.createElement('style');st.textContent=css;document.head.appendChild(st);
var seen=new WeakSet();
function rgb(v){var m=v.match(/[\d.]+/g);return m?{r:+m[0],g:+m[1],b:+m[2],a:m.length>3?+m[3]:1}:null;}
function blue(c){return c.a>0.5&&c.b>150&&c.b-c.r>50&&c.b>=c.g-10;}
function gray(c){return Math.max(c.r,c.g,c.b)-Math.min(c.r,c.g,c.b)<28;}
function set(e,p,v){e.style.setProperty(p,v,'important');}
function paint(e){
 if(seen.has(e)||/^(IMG|VIDEO|CANVAS|IFRAME|SCRIPT|STYLE)$/.test(e.tagName))return;
 seen.add(e);
 var s=getComputedStyle(e),bg=rgb(s.backgroundColor),fg=rgb(s.color),bd=rgb(s.borderBottomColor);
 if(black&&s.backgroundImage.indexOf('gradient')>=0)set(e,'background-image','none');
 if(bg&&bg.a>0.5){
  if(blue(bg)){set(e,'background-color','var(--jz-a)');set(e,'color','#000');return;}
  if(black&&gray(bg)&&(bg.r<80||bg.r>200))set(e,'background-color','#000');
 }
 if(fg){
  if(blue(fg))set(e,'color','var(--jz-a)');
  else if(black&&gray(fg)&&fg.r<120)set(e,'color','#C8C8D0');
 }
 if(bd&&blue(bd))set(e,'border-bottom-color','var(--jz-a)');
}
function scan(n){if(n.nodeType!==1)return;paint(n);var l=n.getElementsByTagName('*');for(var i=0;i<l.length;i++)paint(l[i]);}
scan(document.body);
var n=0;window.__jzT.tick=function(){n++;if(n<6||n%8===0){seen=new WeakSet();scan(document.body);}};
new MutationObserver(function(m){m.forEach(function(x){x.addedNodes.forEach(scan);});}).observe(document.body,{childList:true,subtree:true});
"""
