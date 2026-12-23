package com.jefz.browser

import com.jefz.browser.ui.LIQUID_FS
import org.json.JSONObject

/** Theme Liquid: latar bergerak digambar di dalam halaman; card diwarnai CSS supaya ikut scroll. */
fun liquidPageJs(hue: Float, viewWidth: Int, density: Float, pills: String): String =
    "(function(hue,vw,den,pills,fs){" + LIQUID_PAGE_JS + "})($hue,$viewWidth,$density,'$pills',${JSONObject.quote(LIQUID_FS)});"

private const val LIQUID_PAGE_JS = """
var J=window.__jzL;
if(!J){
 var root=document.documentElement;if(!root||!document.body||!vw)return;
 var c=document.createElement('canvas');c.id='jz-liq';
 c.style.cssText='position:fixed!important;left:0!important;top:0!important;width:100%!important;height:100%!important;z-index:-2147483647!important;pointer-events:none!important;display:block!important';
 var gl=c.getContext('webgl',{alpha:false,antialias:false});if(!gl)return;
 var p=gl.createProgram();
 [[gl.VERTEX_SHADER,'attribute vec2 a;void main(){gl_Position=vec4(a,0,1);}'],[gl.FRAGMENT_SHADER,fs]].forEach(function(x){
  var s=gl.createShader(x[0]);gl.shaderSource(s,x[1]);gl.compileShader(s);gl.attachShader(p,s);
 });
 gl.bindAttribLocation(p,0,'a');gl.linkProgram(p);
 if(!gl.getProgramParameter(p,gl.LINK_STATUS))return;
 gl.useProgram(p);
 gl.bindBuffer(gl.ARRAY_BUFFER,gl.createBuffer());
 gl.bufferData(gl.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),gl.STATIC_DRAW);
 gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,2,gl.FLOAT,false,0,0);
 root.appendChild(c);
 var U={};['res','time','hue','count','bar','stat','box','rad'].forEach(function(n){U[n]=gl.getUniformLocation(p,n);});
 var box=new Float32Array(96),rad=new Float32Array(24),have=[];
 J=window.__jzL={h:hue,to:hue,vw:vw,den:den,pills:[]};
 J.draw=function(t){
  var f=innerWidth/J.vw,u=f*J.den,k=u*1.25,w=Math.max(1,Math.round(innerWidth/k)),h=Math.max(1,Math.round(innerHeight/k));
  if(c.width!==w||c.height!==h){c.width=w;c.height=h;gl.viewport(0,0,w,h);}
  J.h+=(((J.to-J.h)%360+540)%360-180)*0.04;
  var n=0,off=window.__jzI&&__jzI.pad?__jzI.off:0;
  J.pills.forEach(function(q){if(n<24){box[n*4]=q[0]*f/u;box[n*4+1]=(q[1]*f-off)/u;box[n*4+2]=q[2]*f/u;box[n*4+3]=q[3]*f/u;rad[n]=23;n++;}});
  gl.uniform2f(U.res,w*1.25,h*1.25);gl.uniform1f(U.time,t/3000);gl.uniform1f(U.hue,(J.h+360)%360);
  gl.uniform1f(U.bar,0);gl.uniform1f(U.stat,0);gl.uniform1i(U.count,n);
  gl.uniform4fv(U.box,box);gl.uniform1fv(U.rad,rad);gl.drawArrays(gl.TRIANGLES,0,3);
 };
 J.set=function(hue,vw,den,pills){
  J.to=hue;J.vw=vw;J.den=den;
  J.pills=pills?pills.split(';').map(function(s){return s.split(',').map(Number);}):[];
  if((window.__jzT||window.__jzG)&&window.JzBridge&&JzBridge.onReady)JzBridge.onReady();
 };
 var lt=0;(function loop(t){if(t-lt>=15){lt=t;J.draw(t);}requestAnimationFrame(loop);})(0);
 // kaca asli: mesin render membiaskan latar di belakang card tiap frame, posisi card tidak dilacak
 var NS='http://www.w3.org/2000/svg',S=260,made={},count=0,holder=document.createElementNS(NS,'svg');
 holder.setAttribute('width','0');holder.setAttribute('height','0');holder.style.cssText='position:absolute!important';
 document.documentElement.appendChild(holder);
 function cl(v){return v<0?0:v>1?1:v;}
 function maps(w,h,r){
  var mw=Math.ceil(w/2),mh=Math.ceil(h/2),a=document.createElement('canvas'),b=document.createElement('canvas');
  a.width=b.width=mw;a.height=b.height=mh;
  var x=a.getContext('2d'),y=b.getContext('2d'),A=x.createImageData(mw,mh),B=y.createImageData(mw,mh);
  var hx=w/2,hy=h/2,hm=Math.min(hx,hy),rr=Math.min(r,hm),bev=Math.min(26,hm),deep=Math.max(24,Math.min(56,hm)),p=0;
  // rumus optik sama persis dengan shader Liquid (kaca tebal)
  for(var j=0;j<mh;j++)for(var i=0;i<mw;i++,p+=4){
   var dx=(i+.5)*w/mw-hx,dy=(j+.5)*h/mh-hy,cx=Math.abs(dx)-hx+rr,cy=Math.abs(dy)-hy+rr;
   var s=Math.hypot(Math.max(cx,0),Math.max(cy,0))+Math.min(Math.max(cx,cy),0)-rr;
   var e=1-cl(-s/bev),wv=1-cl(-s/(hm*.85)),mx=Math.pow(dx/hx,5),my=Math.pow(dy/hy,5),len=Math.max(Math.hypot(mx,my),.001);
   mx/=len;my/=len;
   A.data[p]=128+(mx*wv*wv*110-dx*.16)/S*255;A.data[p+1]=128+(my*wv*wv*110-dy*.16)/S*255;A.data[p+3]=255;
   var t=cl((-s-6)/(deep-6)),shade=.55*Math.pow(t*t*(3-2*t),1.35);
   var light=Math.pow(e,6)*(.15+.55*Math.abs(mx*-.507+my*-.862)),L=light*.45*(1-shade)*.58;
   var al=Math.max(1-(.9-.12*e)/.9*(1-shade),L),c=al>0?L/al*255:0;
   B.data[p]=B.data[p+1]=B.data[p+2]=c;B.data[p+3]=al*255;
  }
  x.putImageData(A,0,0);y.putImageData(B,0,0);
  return [a.toDataURL(),b.toDataURL()];
 }
 function node(parent,name,at){var n=document.createElementNS(NS,name);for(var k in at)n.setAttribute(k,at[k]);parent.appendChild(n);return n;}
 function lens(w,h,r){
  var key=w+'x'+h+'x'+r;if(made[key])return made[key];
  var m=maps(w,h,r),id='jzf'+(++count);
  var f=node(holder,'filter',{id:id,x:0,y:0,width:w,height:h,filterUnits:'userSpaceOnUse',primitiveUnits:'userSpaceOnUse','color-interpolation-filters':'sRGB'});
  node(f,'feImage',{href:m[0],x:0,y:0,width:w,height:h,preserveAspectRatio:'none',result:'map'});
  // dispersi warna: merah, hijau, biru dibiaskan sedikit berbeda
  [1.12,1,.88].forEach(function(z,i){
   node(f,'feDisplacementMap',{'in':'SourceGraphic',in2:'map',scale:S*z,xChannelSelector:'R',yChannelSelector:'G',result:'d'+i});
   var v=['0 0 0 0 0','0 0 0 0 0','0 0 0 0 0'];v[i]=['1 0 0 0 0','0 1 0 0 0','0 0 1 0 0'][i];
   node(f,'feColorMatrix',{'in':'d'+i,values:v.join(' ')+' 0 0 0 1 0',result:'c'+i});
  });
  node(f,'feBlend',{mode:'screen','in':'c0',in2:'c1',result:'rg'});
  node(f,'feBlend',{mode:'screen','in':'rg',in2:'c2'});
  return made[key]={url:'url(#'+id+')',shade:'url('+m[1]+')'};
 }
 function dress(e){
  if(!e.hasAttribute('data-jz-card'))return;
  var w=e.offsetWidth,h=e.offsetHeight;if(w<40||h<40)return;
  var g=lens(w,h,Math.round(parseFloat(getComputedStyle(e).borderTopLeftRadius)||24));
  function set(p,v){e.style.setProperty(p,v,'important');}
  set('backdrop-filter',g.url);set('background-image',g.shade);set('background-size','100% 100%');set('background-origin','border-box');
  e.__jzOn=true;
 }
 var ro=new ResizeObserver(function(l){l.forEach(function(x){dress(x.target);});});
 function watch(){
  [].forEach.call(document.querySelectorAll('[data-jz-card]'),function(e){if(!e.__jzOn){e.__jzOn=true;ro.observe(e,{box:'border-box'});}});
 }
 new MutationObserver(function(l){
  l.forEach(function(x){
   var e=x.target;
   if(x.type==='attributes'&&e.__jzOn&&!e.hasAttribute('data-jz-card')){
    ro.unobserve(e);e.__jzOn=false;['backdrop-filter','background-image','background-size','background-origin'].forEach(function(p){e.style.removeProperty(p);});
   }
  });
  watch();
 }).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['data-jz-card']});
 watch();
}
J.set(hue,vw,den,pills);
"""
