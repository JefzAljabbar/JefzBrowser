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
 var U={};['res','time','hue','count','bar','stat','box','rad','org','zm'].forEach(function(n){U[n]=gl.getUniformLocation(p,n);});
 var box=new Float32Array(96),rad=new Float32Array(24),have=[];
 var CV='position:absolute!important;left:0!important;top:0!important;width:100%!important;height:100%!important;margin:0!important;display:block!important;z-index:-1!important;pointer-events:none!important;border-radius:inherit!important';
 J=window.__jzL={h:hue,to:hue,vw:vw,den:den,pills:[]};
 function put(i,x,y,bw,bh,r){box[i*4]=x;box[i*4+1]=y;box[i*4+2]=bw;box[i*4+3]=bh;rad[i]=r;}
 function render(count,ox,oy,zm){
  gl.uniform1i(U.count,count);gl.uniform2f(U.org,ox,oy);gl.uniform1f(U.zm,zm);
  gl.uniform4fv(U.box,box);gl.uniform1fv(U.rad,rad);gl.drawArrays(gl.TRIANGLES,0,3);
 }
 J.draw=function(t){
  var f=innerWidth/J.vw,u=f*J.den,k=u*1.25,w=Math.max(1,Math.round(innerWidth/k)),h=Math.max(1,Math.round(innerHeight/k));
  if(c.width!==w||c.height!==h){c.width=w;c.height=h;gl.viewport(0,0,w,h);}
  J.h+=(((J.to-J.h)%360+540)%360-180)*0.04;
  gl.uniform2f(U.res,w*1.25,h*1.25);gl.uniform1f(U.time,t/3000);gl.uniform1f(U.hue,(J.h+360)%360);
  gl.uniform1f(U.bar,0);gl.uniform1f(U.stat,0);
  have=have.filter(function(e){if(e.isConnected&&e.hasAttribute('data-jz-card'))return true;e.__jzCv.remove();e.__jzCv=null;return false;});
  // 1) kaca biasan digambar lalu disalin ke dalam card-nya, jadi ikut ter-scroll
  gl.enable(gl.SCISSOR_TEST);
  [].forEach.call(document.querySelectorAll('[data-jz-card]'),function(e){
   var r=e.getBoundingClientRect();
   if(r.width<=40||r.height<=40||r.bottom<-200||r.top>innerHeight+200)return;
   var s=Math.min(1,w*k/r.width,h*k/r.height),cw=Math.max(1,Math.round(r.width/k*s)),ch=Math.max(1,Math.round(r.height/k*s)),v=e.__jzCv;
   if(!v){
    v=e.__jzCv=document.createElement('canvas');v.className='jz-cv';v.style.cssText=CV;v.x=v.getContext('2d');have.push(e);
    if(getComputedStyle(e).position==='static')e.style.setProperty('position','relative','important');
    e.style.setProperty('isolation','isolate','important');
   }
   if(v.parentNode!==e)e.appendChild(v);
   if(v.width!==cw||v.height!==ch){v.width=cw;v.height=ch;}
   put(0,r.left/u,r.top/u,r.width/u,r.height/u,-1000-28/u);
   gl.scissor(0,h-ch,cw,ch);render(1,r.left/u,r.top/u,1/s-1);
   v.x.drawImage(c,0,0,cw,ch,0,0,cw,ch);
  });
  gl.disable(gl.SCISSOR_TEST);
  // 2) latar layar + kaca address bar
  var n=0,off=window.__jzI&&__jzI.pad?__jzI.off:0;
  J.pills.forEach(function(q){if(n<24)put(n++,q[0]*f/u,(q[1]*f-off)/u,q[2]*f/u,q[3]*f/u,23);});
  render(n,0,0,0);
 };
 J.set=function(hue,vw,den,pills){
  J.to=hue;J.vw=vw;J.den=den;
  J.pills=pills?pills.split(';').map(function(s){return s.split(',').map(Number);}):[];
  if((window.__jzT||window.__jzG)&&window.JzBridge&&JzBridge.onReady)JzBridge.onReady();
 };
 var lt=0;(function loop(t){if(t-lt>=15){lt=t;J.draw(t);}requestAnimationFrame(loop);})(0);
}
J.set(hue,vw,den,pills);
"""
