package com.jefz.browser.ui

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.view.Choreographer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.random.Random

/** Port dari js/theme.js (Jefz Liquid Glass): hue bergeser acak + daftar kotak kaca. */
object Liquid {
    private const val DURATION = 30000f
    private var from = Random.nextFloat() * 360f
    private var to = from + 90f
    private var start = SystemClock.uptimeMillis()

    /** Dipanggil kalau posisi kaca berubah, supaya latar langsung digambar ulang. */
    @Volatile
    var onChange: (() -> Unit)? = null

    /** Batas bawah kaca atas (px layar). */
    @Volatile
    var topBar = 0f
        set(value) {
            if (field != value) {
                field = value
                onChange?.invoke()
            }
        }

    /** Posisi atas kolom header (px layar), untuk menghitung letak kaca address bar. */
    @Volatile
    var headerTop = 0f

    /** Tinggi status bar (px layar): di zona ini semua kaca ikut tertimpa kaca atas. */
    @Volatile
    var statusBar = 0f

    /** x, y, lebar, tinggi, radius (px layar); radius negatif = kaca tebal; elemen ke-6 = dalamnya digelapkan. */
    val boxes = ConcurrentHashMap<Any, FloatArray>()

    fun put(key: Any, box: FloatArray) {
        val old = boxes.put(key, box)
        if (old == null || !old.contentEquals(box)) onChange?.invoke()
    }

    fun remove(key: Any) {
        if (boxes.remove(key) != null) onChange?.invoke()
    }

    @Synchronized
    fun hue(): Float {
        val now = SystemClock.uptimeMillis()
        if (now - start >= DURATION) {
            from = to
            start = now
            to = from + (60f + Random.nextFloat() * 120f) * (if (Random.nextBoolean()) 1 else -1)
        }
        val t = (now - start) / DURATION
        return ((from + (to - from) * t * t * (3 - 2 * t)) % 360f + 360f) % 360f
    }

    /** Accent kalem: tidak terlalu terang. */
    fun accent(): Color = Color.hsl(hue(), 0.55f, 0.68f)
}

/** Shader Liquid, dipakai juga oleh latar di dalam halaman web. */
internal const val LIQUID_FS = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
const float DIM=0.58;
uniform vec2 res; uniform float time, hue; uniform vec4 box[24]; uniform float rad[24]; uniform int count; uniform float bar, stat;
vec3 pal(float s, float v){ vec3 k=clamp(abs(mod(hue/60.+vec3(0,4,2),6.)-3.)-1.,0.,1.); return v*mix(vec3(1),k,s); }
vec3 wave(vec2 p){
  vec2 q=p/300.;
  q+=.28*vec2(sin(q.y*2.1+time*.55)+.5*sin(q.y*4.3-time*.4), sin(q.x*2.4-time*.45));
  float a=(q.x*.85+q.y*.5)*8.+sin(q.y*2.7+q.x+time*.6)*1.4-time*.5;
  float r=pow(.5+.5*sin(a),2.2);
  float glow=.5+.5*sin(q.x*1.7-q.y*1.1+time*.3);
  return pal(.88, .05+r*(.18+.62*glow)) + pow(r,6.)*glow*.12;
}
void main(){
  vec2 p=gl_FragCoord.xy*1.25; p.y=res.y-p.y;
  vec2 off=vec2(0); float inside=0., edge=0., light=0., shade=0., keep=0.;
  for(int i=0;i<24;i++){
    if(i>=count) break;
    vec2 h=box[i].zw*.5, d=p-box[i].xy-h;
    float big=step(rad[i],-.5);   // radius negatif = kaca tebal (countdown)
    float dimc=step(rad[i],-999.);
    float r=min(abs(rad[i])-1000.*dimc,min(h.x,h.y));
    vec2 c=abs(d)-h+r;
    float s=length(max(c,0.))+min(max(c.x,c.y),0.)-r;
    float cov=clamp(.5-s/1.25,0.,1.);
    if(cov>0.){
      float bevel=min(26.,min(h.x,h.y));
      float e=1.-clamp(-s/bevel,0.,1.);
      vec2 n=(c.x>0.&&c.y>0.)?normalize(c):(c.x>c.y?vec2(1,0):vec2(0,1));
      n*=sign(d+.001);
      off=-n*e*e*e*46.-d*.07; edge=e; inside=cov;
      keep=cov*(1.-dimc);   // kaca address bar tidak ikut tertimpa kaca atas
      // gradasi panjang dari tepi ke tengah: tepi kaca & biasannya bening, gelap hanya di dalam
      float deep=clamp(min(h.x,h.y),24.,56.);
      shade=dimc*.55*pow(smoothstep(6.,deep,-s),1.35);
      light=pow(e,5.)*(.25+.75*abs(dot(n,normalize(vec2(-.5,-.85)))));
      if(big>.5){
        // kaca tebal: background ASLI dibiaskan, tepi lengkungnya lebar sampai ke dalam
        float w=1.-clamp(-s/(min(h.x,h.y)*.85),0.,1.);
        vec2 q=d/h; vec2 m=q*q*q*q*q; m/=max(length(m),.001);
        off=m*w*w*110.-d*.16;
        light=pow(e,6.)*(.15+.55*abs(dot(m,normalize(vec2(-.5,-.85)))));
      }
    }
  }
  vec3 col;
  if(inside>0.){
    col=vec3(wave(p+off*1.12).r, wave(p+off).g, wave(p+off*.88).b);
    col=mix(wave(p)*.9, col*(.9-.12*edge)+light*.45, inside);
  } else col=wave(p)*.9;
  col*=1.-shade;
  keep*=smoothstep(stat-10.,stat+6.,p.y);
  if(bar>0.){
    float k=(1.-smoothstep(bar-8.,bar+18.,p.y))*(1.-keep);
    if(k>0.){
      float e=1.-clamp(abs(p.y-bar+8.)/30.,0.,1.);
      vec2 o=vec2(0.,-34.*e*e);
      col=mix(col, vec3(wave(p+o*1.15).r, wave(p+o).g, wave(p+o*.85).b)*.55, k);
    }
  }
  gl_FragColor=vec4(col*DIM,1); // digelapkan: warna sama, kecerahan diturunkan
}
"""

/** Kaca yang dibiaskan shader (header dan kartu utama). */
fun Modifier.liquidGlass(radius: Dp, thick: Boolean = false): Modifier = composed {
    val key = remember { Any() }
    val r = with(LocalDensity.current) { radius.toPx() }
    DisposableEffect(key) { onDispose { Liquid.remove(key) } }
    val shape = RoundedCornerShape(radius)
    onGloballyPositioned {
        // ukuran penuh, bukan yang terpotong: bentuk kaca tidak berubah saat card keluar layar
        val p = it.positionInWindow()
        Liquid.put(key, floatArrayOf(p.x, p.y, it.size.width.toFloat(), it.size.height.toFloat(), if (thick) -r else r))
    }.border(
        1.dp,
        Brush.verticalGradient(listOf(Color.White.copy(alpha = if (thick) 0.42f else 0.28f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.20f))),
        shape
    )
}

/** Garis tepi card Jefz. */
val JefzRim = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.20f))
)

/** Gaya "card Jefz" untuk semua card; theme non-Liquid memakai warna polos. */
@Composable
fun Modifier.jefzCard(radius: Dp = 28.dp, solid: Color = LocalJefz.current.surfaceHigh): Modifier {
    val base = clip(RoundedCornerShape(radius))
    return if (LocalJefz.current.bg.alpha == 0f) base.liquidGlass(radius, thick = true) else base.background(solid)
}

@Composable
fun LiquidBackground(paused: Boolean = false) {
    val stop = rememberUpdatedState(paused)
    val owner = LocalLifecycleOwner.current
    val holder = remember { arrayOfNulls<LiquidView>(1) }
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE) holder[0]?.onPause()
            if (e == Lifecycle.Event.ON_RESUME && !stop.value) holder[0]?.onResume()
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(paused) { if (paused) holder[0]?.onPause() else holder[0]?.onResume() }
    AndroidView(modifier = Modifier.fillMaxSize(), factory = { LiquidView(it).also { v -> holder[0] = v } })
}

private class LiquidView(ctx: Context) : GLSurfaceView(ctx), Choreographer.FrameCallback {
    private var running = false
    private var paused = false
    private var drawnAt = 0L

    init {
        setEGLContextClientVersion(2)
        setRenderer(LiquidRenderer(this, resources.displayMetrics.density))
        // digambar seirama layar, dan langsung saat card bergeser (tidak antre di belakang)
        renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        // animasi latar cukup ~60 fps
        if (frameTimeNanos - drawnAt >= 15_000_000L) {
            drawnAt = frameTimeNanos
            requestRender()
        }
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun start() {
        if (running || paused) return
        running = true
        requestRender()
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun onResume() {
        super.onResume()
        paused = false
        if (isAttachedToWindow) start()
    }

    override fun onPause() {
        paused = true
        stop()
        super.onPause()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        Liquid.onChange = { if (running) requestRender() }
        start()
    }

    override fun onDetachedFromWindow() {
        stop()
        Liquid.onChange = null
        super.onDetachedFromWindow()
    }

    // canvas diperkecil: 1 piksel = 1.25dp, sama seperti versi web
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val k = resources.displayMetrics.density * 1.25f
        if (w > 0 && h > 0) holder.setFixedSize((w / k).toInt(), (h / k).toInt())
    }
}

private class LiquidRenderer(private val view: GLSurfaceView, private val density: Float) : GLSurfaceView.Renderer {
    private var prog = 0
    private var w = 0
    private var h = 0
    private var last = 0L
    private val t0 = SystemClock.uptimeMillis()
    private val boxes = FloatArray(N * 4)
    private val radii = FloatArray(N)
    private val loc = IntArray(2)
    private val quad = ByteBuffer.allocateDirect(24).order(ByteOrder.nativeOrder()).asFloatBuffer()
        .apply { put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f)); position(0) }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        prog = GLES20.glCreateProgram()
        for ((type, src) in listOf(GLES20.GL_VERTEX_SHADER to VS, GLES20.GL_FRAGMENT_SHADER to LIQUID_FS)) {
            val s = GLES20.glCreateShader(type)
            GLES20.glShaderSource(s, src)
            GLES20.glCompileShader(s)
            GLES20.glAttachShader(prog, s)
        }
        GLES20.glBindAttribLocation(prog, 0, "a")
        GLES20.glLinkProgram(prog)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        w = width
        h = height
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        last = SystemClock.uptimeMillis()

        view.getLocationInWindow(loc)
        var n = 0
        // hanya yang terlihat, urutannya tetap: card dari atas ke bawah, kaca address bar paling atas
        val seen = Liquid.boxes.values.filter {
            val x = it[0] - loc[0]
            val y = it[1] - loc[1]
            it[2] > 0f && it[3] > 0f && x + it[2] > 0f && y + it[3] > 0f && x < view.width && y < view.height
        }
        val pills = seen.filter { it[4] > 0f }.sortedBy { it[1] }.take(N)
        val cards = seen.filter { it[4] <= 0f }.sortedBy { it[1] }.take(N - pills.size)
        for (b in cards + pills) {
            boxes[n * 4] = (b[0] - loc[0]) / density
            boxes[n * 4 + 1] = (b[1] - loc[1]) / density
            boxes[n * 4 + 2] = b[2] / density
            boxes[n * 4 + 3] = b[3] / density
            radii[n] = b[4] / density - (if (b.size > 5) 1000f else 0f)
            n++
        }
        GLES20.glUseProgram(prog)
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, quad)
        fun u(name: String) = GLES20.glGetUniformLocation(prog, name)
        GLES20.glUniform2f(u("res"), w * 1.25f, h * 1.25f)
        GLES20.glUniform1f(u("time"), (last - t0) / 3000f)
        GLES20.glUniform1f(u("hue"), Liquid.hue())
        GLES20.glUniform1i(u("count"), n)
        GLES20.glUniform1f(u("bar"), (Liquid.topBar - loc[1]) / density)
        GLES20.glUniform1f(u("stat"), (Liquid.statusBar - loc[1]) / density)
        GLES20.glUniform4fv(u("box"), N, boxes, 0)
        GLES20.glUniform1fv(u("rad"), N, radii, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)
    }

    private companion object {
        const val N = 24
        const val VS = "attribute vec2 a;void main(){gl_Position=vec4(a,0,1);}"
    }
}
