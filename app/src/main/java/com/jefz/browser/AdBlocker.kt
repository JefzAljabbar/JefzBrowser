package com.jefz.browser

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import org.json.JSONObject
import java.io.ByteArrayInputStream
import kotlin.concurrent.thread

object AdBlocker {
    private val hosts = HashSet<String>(4096)

    @Volatile
    private var ready = false

    private val pathRe = Regex(
        "/(ads?|adserver|adservice|adframe|adview|advert|advertisement|adsbygoogle|pagead|prebid|popunder|popads?|banner-?ads?)[/._?=&-]",
        RegexOption.IGNORE_CASE
    )

    private val gif: ByteArray by lazy {
        Base64.decode("R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7", Base64.DEFAULT)
    }

    fun load(ctx: Context) {
        val app = ctx.applicationContext
        thread(name = "adblock-load") {
            try {
                val set = HashSet<String>(4096)
                app.assets.open("ad_hosts.txt").bufferedReader().useLines { lines ->
                    lines.forEach { l ->
                        val s = l.trim().lowercase()
                        if (s.isNotEmpty() && !s.startsWith("#")) set.add(s)
                    }
                }
                synchronized(hosts) { hosts.addAll(set) }
                ready = true
            } catch (_: Exception) {
            }
        }
    }

    fun isBlockedHost(host: String): Boolean {
        if (!ready) return false
        var h = host.lowercase()
        while (true) {
            if (hosts.contains(h)) return true
            val i = h.indexOf('.')
            if (i < 0) return false
            h = h.substring(i + 1)
            if (!h.contains('.')) return false
        }
    }

    fun shouldBlock(uri: Uri, pageHost: String): Boolean {
        val host = uri.host ?: return false
        if (isBlockedHost(host)) return true
        if (pageHost.isNotEmpty() && registrable(host) != registrable(pageHost)) {
            val p = uri.encodedPath ?: ""
            if (pathRe.containsMatchIn(p)) return true
        }
        return false
    }

    /** Respon kosong tapi sukses (200) supaya situs tidak mendeteksi permintaan yang gagal. */
    fun emptyResponse(request: WebResourceRequest): WebResourceResponse {
        val path = (request.url.lastPathSegment ?: "").lowercase()
        val accept = request.requestHeaders?.get("Accept")?.lowercase() ?: ""
        val mime: String
        val bytes: ByteArray
        when {
            path.endsWith(".js") || path.endsWith(".mjs") || accept.contains("javascript") -> {
                mime = "application/javascript"; bytes = "/* */".toByteArray()
            }
            path.endsWith(".gif") || path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                path.endsWith(".webp") || path.endsWith(".svg") || accept.startsWith("image/") -> {
                mime = "image/gif"; bytes = gif
            }
            path.endsWith(".css") || accept.contains("text/css") -> {
                mime = "text/css"; bytes = "/* */".toByteArray()
            }
            accept.contains("text/html") || path.endsWith(".html") || path.endsWith(".htm") || path.endsWith(".php") -> {
                mime = "text/html"; bytes = "<html><body></body></html>".toByteArray()
            }
            else -> {
                mime = "text/plain"; bytes = ByteArray(0)
            }
        }
        val headers = mapOf("Access-Control-Allow-Origin" to "*", "Cache-Control" to "no-store")
        return WebResourceResponse(mime, "UTF-8", 200, "OK", headers, ByteArrayInputStream(bytes))
    }

    fun emptyHtml(): WebResourceResponse = WebResourceResponse(
        "text/html", "UTF-8", 200, "OK",
        mapOf("Cache-Control" to "no-store"),
        ByteArrayInputStream("<html><body style='background:#000'></body></html>".toByteArray())
    )
}

object PageScripts {
    private const val CSS = """
ins.adsbygoogle[data-ad-client],ins.adsbygoogle[data-ad-status],ins[data-ad-slot],[data-ad-client][data-ad-slot],
iframe[src*="doubleclick.net"],iframe[src*="googlesyndication.com"],iframe[src*="adservice"],
iframe[id^="google_ads_iframe"],iframe[id^="aswift_"],div[id^="google_ads_iframe"],
div[id^="div-gpt-ad"],div[id^="gpt_unit_"],div[data-google-query-id],
div[id^="taboola-"],div[id^="outbrain"],.OUTBRAIN,amp-ad,amp-embed[type="taboola"],amp-embed[type="outbrain"],
a[href*="doubleclick.net/"],a[href*="googleadservices.com/"],a[href*="/aclk?"]
{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;max-height:0!important;margin:0!important;padding:0!important;overflow:hidden!important}
"""

    private const val COSMETIC = """
function addCss(){try{var p=document.head||document.documentElement;if(!p)return false;var s=document.createElement('style');s.textContent=CSS;p.appendChild(s);return true;}catch(e){return false;}}
if(!addCss()){var mo=new MutationObserver(function(){if(addCss())mo.disconnect();});mo.observe(document,{childList:true,subtree:true});}
"""

    private const val ANTI = """
(function(){
 if(window.__jzAnti)return;window.__jzAnti=1;
 try{
  var a=[];a.loaded=true;a.push=function(){return 0;};
  if(!window.adsbygoogle)window.adsbygoogle=a;
  window.canRunAds=true;window.isAdBlockActive=false;window.adblock=false;
  if(!window.googletag)window.googletag={cmd:{push:function(){}},apiReady:true,pubadsReady:true};
 }catch(e){}
 var bait=/\s(adsbox|ad-banner|ad-placement|ad_unit|pub_300x250|pub_728x90|text-ad|textAd|text_ad|text_ads|text-ads|banner_ad|adbanner|ad-footer|ad-slot|adsbygoogle|sponsored-ad)\s/;
 function isBait(e){try{var c=e.className;return typeof c==='string'&&bait.test(' '+c+' ');}catch(x){return false;}}
 ['offsetHeight','offsetWidth','clientHeight','clientWidth'].forEach(function(p){
  try{
   var d=Object.getOwnPropertyDescriptor(HTMLElement.prototype,p)||Object.getOwnPropertyDescriptor(Element.prototype,p);
   if(!d||!d.get)return;
   Object.defineProperty(HTMLElement.prototype,p,{configurable:true,enumerable:d.enumerable,get:function(){
    var v=d.get.call(this);
    if(v===0&&isBait(this))return p.indexOf('Height')>0?250:300;
    return v;
   }});
  }catch(e){}
 });
})();
"""

    private const val POPUP = """
(function(){
 try{
  var _open=window.open;
  var fake=function(){return {closed:false,focus:function(){},blur:function(){},close:function(){},postMessage:function(){},
   location:{href:'',assign:function(){},replace:function(){}},document:{write:function(){},writeln:function(){},open:function(){},close:function(){}}};};
  window.open=function(){
   var ua=navigator.userActivation;
   if(ua&&!ua.isActive)return fake();
   return _open.apply(window,arguments);
  };
 }catch(e){}
})();
"""

    private const val CAPTURE = """
(function(){
 if(window.top!==window)return;
 if(window.__jzCap)return;window.__jzCap=1;
 function pick(root){
  var p=root.querySelector('input[type="password"]');
  if(!p||!p.value)return null;
  var u='';var ins=root.querySelectorAll('input');
  for(var i=0;i<ins.length;i++){
   var el=ins[i];if(el===p)break;
   var t=(el.type||'text').toLowerCase();
   if((t==='text'||t==='email'||t==='tel')&&el.value)u=el.value;
  }
  return {u:u,p:p.value};
 }
 function report(root){try{var r=pick(root);if(r&&window.JzBridge)JzBridge.onLogin(location.hostname,r.u,r.p);}catch(e){}}
 document.addEventListener('submit',function(e){report(e.target);},true);
 document.addEventListener('click',function(e){
  var b=e.target&&e.target.closest?e.target.closest('button,input[type="submit"],[role="button"]'):null;
  if(!b)return;
  report(b.form||b.closest('form')||document);
 },true);
 document.addEventListener('keydown',function(e){
  if(e.key==='Enter')report(e.target&&e.target.form?e.target.form:document);
 },true);
})();
"""

    private const val CHROME = """
(function(){try{
 if(!window.chrome)window.chrome={app:{},runtime:{},csi:function(){return {};},loadTimes:function(){return {};}};
 if(!window.Notification)window.Notification={permission:'denied',requestPermission:function(){return Promise.resolve('denied');}};
}catch(e){}})();
"""

    private const val DESKTOP = """
(function(){
 if(window.top!==window||window.__jzDesk)return;window.__jzDesk=1;
 try{
  Object.defineProperty(Navigator.prototype,'platform',{configurable:true,get:function(){return 'Win32';}});
  Object.defineProperty(Navigator.prototype,'maxTouchPoints',{configurable:true,get:function(){return 0;}});
  var mm=window.matchMedia.bind(window);
  window.matchMedia=function(q){return mm(String(q).replace(/\((any-)?hover:\s*none\)|\((any-)?pointer:\s*coarse\)/g,'(max-width:0px)').replace(/\((any-)?hover:\s*hover\)|\((any-)?pointer:\s*fine\)/g,'(min-width:0px)'));};
 }catch(e){}
 var want='width=1280, initial-scale='+(screen.width/1280).toFixed(3)+', minimum-scale=0.1, maximum-scale=5, user-scalable=yes';
 try{
  var H=Math.round(screen.height*1280/screen.width);
  [['width',1280],['availWidth',1280],['height',H],['availHeight',H]].forEach(function(p){
   Object.defineProperty(Screen.prototype,p[0],{configurable:true,get:function(){return p[1];}});
  });
  [window,window.Window&&Window.prototype,Document.prototype,HTMLElement.prototype].forEach(function(o){
   if(!o)return;['ontouchstart','ontouchmove','ontouchend','ontouchcancel'].forEach(function(k){try{delete o[k];}catch(e){}});
  });
  window.TouchEvent=undefined;
 }catch(e){}
 function fix(){
  var l=document.querySelectorAll('meta[name="viewport"]');
  if(!l.length&&document.head){var m=document.createElement('meta');m.name='viewport';m.content=want;document.head.appendChild(m);return;}
  for(var i=0;i<l.length;i++)if(l[i].getAttribute('content')!==want)l[i].setAttribute('content',want);
 }
 new MutationObserver(fix).observe(document,{childList:true,subtree:true,attributes:true,attributeFilter:['content']});
 fix();
})();
"""

    private const val SCROLL = """
(function(){
 if(window.top!==window||window.__jzScroll)return;window.__jzScroll=1;
 var last=new WeakMap(),acc=0,until=0,hidden=null;
 function bars(h){if(h!==hidden&&window.JzBridge){hidden=h;JzBridge.onBars(h);}}
 function canPull(t){
  if(t&&t.nodeType!==1)t=t.parentElement;
  for(;t&&t!==document.body&&t!==document.documentElement;t=t.parentElement){
   if(t.scrollTop>0||/^(CANVAS|INPUT|TEXTAREA)$/.test(t.tagName)||getComputedStyle(t).touchAction==='none')return false;
  }
  var d=document.scrollingElement;return !d||d.scrollTop<=0;
 }
 function active(){until=Date.now()+1500;}
 window.addEventListener('touchstart',function(e){
  active();hidden=null;
  if(window.JzBridge)JzBridge.onTouchTop(canPull(e.composedPath()[0]));
 },{capture:true,passive:true});
 window.addEventListener('touchmove',function(e){
  active();if(e.defaultPrevented&&window.JzBridge)JzBridge.onTouchTop(false);
 },{passive:true});
 window.addEventListener('touchend',active,{capture:true,passive:true});
 document.addEventListener('scroll',function(e){
  var el=e.target===document?document.scrollingElement:e.target;
  if(!el||el.clientHeight<innerHeight*0.5)return;
  var y=el.scrollTop,p=last.has(el)?last.get(el):y;last.set(el,y);
  if(Date.now()>until)return;
  if(y<=0){acc=0;bars(false);return;}
  var d=y-p;acc=(d>0)===(acc>0)?acc+d:d;
  if(acc>24&&el.scrollHeight-el.clientHeight>200)bars(true);else if(acc<-24)bars(false);
 },{capture:true,passive:true});
})();
"""

    /** Khusus situs Jefz: tombol + melayang dipindah ke address bar. */
    private const val JEFZ_FAB = """
(function(){
 if(window.top!==window||location.hostname!=='jefz.vercel.app'||window.__jzFab)return;window.__jzFab=1;
 var st=null;
 setInterval(function(){
  var w=document.getElementById('notesFabWrap'),b=document.getElementById('fabAddNote');
  if(!window.JzBridge)return;
  if(b&&!st){st=document.createElement('style');st.textContent='#fabAddNote{visibility:hidden!important;pointer-events:none!important}';document.head.appendChild(st);}
  JzBridge.onFab(!!(b&&w&&w.getClientRects().length));
 },400);
})();
"""

    fun build(blockAds: Boolean, antiDetect: Boolean, blockPopups: Boolean, desktop: Boolean): String {
        val sb = StringBuilder()
        sb.append(CHROME).append('\n')
        if (desktop) sb.append(DESKTOP).append('\n')
        sb.append(CAPTURE).append('\n')
        sb.append(SCROLL).append('\n')
        sb.append(JEFZ_FAB).append('\n')
        if (blockPopups) sb.append(POPUP).append('\n')
        if (blockAds) {
            sb.append("(function(){var CSS=").append(JSONObject.quote(CSS)).append(";").append(COSMETIC).append("})();\n")
            if (antiDetect) sb.append(ANTI).append('\n')
        }
        return sb.toString()
    }

    fun autofill(user: String, pass: String): String =
        "(function(u,p){try{var pw=document.querySelector('input[type=\"password\"]');if(!pw||pw.value)return;" +
            "var us=null;var ins=document.querySelectorAll('input');" +
            "for(var i=0;i<ins.length;i++){var el=ins[i];if(el===pw)break;var t=(el.type||'text').toLowerCase();if(t==='text'||t==='email'||t==='tel')us=el;}" +
            "function setv(el,v){var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');d.set.call(el,v);" +
            "el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));}" +
            "if(us&&!us.value)setv(us,u);setv(pw,p);}catch(e){}})(" +
            JSONObject.quote(user) + "," + JSONObject.quote(pass) + ");"
}
