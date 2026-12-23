package com.jefz.browser

import com.jefz.browser.ui.LIQUID_FS
import org.json.JSONObject

/**
 * Theme Liquid: latar digambar di dalam halaman (shader yang sama), sehingga halaman tidak tembus
 * dan backdrop-filter benar-benar memburamkan isi di belakang address bar.
 * [pills] = kotak kaca header "x,y,lebar,tinggi;..." (px layar, relatif WebView, posisi sebelum digeser).
 */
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
 var box=new Float32Array(96),rad=new Float32Array(24),last=0;
 J=window.__jzL={h:hue,to:hue,u:1,f:1,pills:[]};
 J.draw=function(){
  last=performance.now();
  var u=J.u,w=Math.max(1,Math.round(innerWidth/u/1.25)),h=Math.max(1,Math.round(innerHeight/u/1.25));
  if(c.width!==w||c.height!==h){c.width=w;c.height=h;gl.viewport(0,0,w,h);}
  var n=0,off=window.__jzI&&__jzI.pad?__jzI.off:0;
  function add(x,y,bw,bh,r){box[n*4]=x/u;box[n*4+1]=y/u;box[n*4+2]=bw/u;box[n*4+3]=bh/u;rad[n]=r;n++;}
  var l=document.querySelectorAll('[data-jz-card]');
  for(var i=0;i<l.length&&n<24-J.pills.length;i++){
   var q=l[i].getBoundingClientRect();
   if(q.width>40&&q.height>40&&q.bottom>0&&q.top<innerHeight)add(q.left,q.top,q.width,q.height,-1000-28/u);
  }
  J.pills.forEach(function(k){if(n<24)add(k[0]*J.f,k[1]*J.f-off,k[2]*J.f,k[3]*J.f,23);});
  J.h+=(((J.to-J.h)%360+540)%360-180)*0.08;
  gl.uniform2f(U.res,w*1.25,h*1.25);
  gl.uniform1f(U.time,last/3000);
  gl.uniform1f(U.hue,(J.h+360)%360);
  gl.uniform1i(U.count,n);
  gl.uniform1f(U.bar,0);gl.uniform1f(U.stat,0);
  gl.uniform4fv(U.box,box);gl.uniform1fv(U.rad,rad);
  gl.drawArrays(gl.TRIANGLES,0,3);
 };
 addEventListener('scroll',function(){requestAnimationFrame(J.draw);},{passive:true});
 (function loop(t){if(t-last>=33)J.draw();requestAnimationFrame(loop);})(0);
}
J.to=hue;J.f=innerWidth/vw;J.u=J.f*den;
J.pills=pills?pills.split(';').map(function(s){return s.split(',').map(Number);}):[];
J.draw();
if(window.JzBridge&&JzBridge.onReady)JzBridge.onReady();
"""
