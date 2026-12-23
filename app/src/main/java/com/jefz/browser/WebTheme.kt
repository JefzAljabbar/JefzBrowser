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
if(window.__jzT){if(window.__jzT.black!==black)location.reload();return;}
window.__jzT={black:black};
var css='a,a:visited,a h3,a:visited h3{color:var(--jz-a)!important}';
if(black)css+='html,body{background:#000!important;color-scheme:dark}';
var st=document.createElement('style');st.textContent=css;document.head.appendChild(st);
function rgb(v){var m=v.match(/[\d.]+/g);return m?{r:+m[0],g:+m[1],b:+m[2],a:m.length>3?+m[3]:1}:null;}
function blue(c){return c.a>0.5&&c.b>150&&c.b-c.r>50&&c.b>=c.g-10;}
function gray(c){return Math.max(c.r,c.g,c.b)-Math.min(c.r,c.g,c.b)<28;}
function set(e,p,v){e.style.setProperty(p,v,'important');}
function paint(e){
 if(/^(IMG|VIDEO|CANVAS|IFRAME|SCRIPT|STYLE)$/.test(e.tagName))return;
 var s=getComputedStyle(e),bg=rgb(s.backgroundColor),fg=rgb(s.color),bd=rgb(s.borderBottomColor);
 if(bg&&bg.a>0.5){
  if(blue(bg)){set(e,'background-color','var(--jz-a)');set(e,'color','#000');return;}
  if(black&&gray(bg)&&(bg.r<80||bg.r>200))set(e,'background-color','#000');
 }
 if(black&&s.backgroundImage.indexOf('gradient')>=0&&/rgba?\((2\d|3\d|4\d), /.test(s.backgroundImage))set(e,'background-image','none');
 if(fg){
  if(blue(fg))set(e,'color','var(--jz-a)');
  else if(black&&gray(fg)&&fg.r<120)set(e,'color','#C8C8D0');
 }
 if(bd&&blue(bd))set(e,'border-bottom-color','var(--jz-a)');
}
function scan(n){if(n.nodeType!==1)return;paint(n);var l=n.getElementsByTagName('*');for(var i=0;i<l.length;i++)paint(l[i]);}
var timer=0;
function later(){if(!timer)timer=setTimeout(function(){timer=0;scan(document.body);},250);}
scan(document.body);
[600,1500,3000].forEach(function(t){setTimeout(function(){scan(document.body);},t);});
window.addEventListener('load',later);
new MutationObserver(later).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['class']});
"""
