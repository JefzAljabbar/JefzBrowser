package com.jefz.browser.ui

import com.jefz.browser.liquidPageJs
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import com.jefz.browser.Blur
import android.view.ViewGroup
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import com.jefz.browser.JefzWebView
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.BorderStroke
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.jefz.browser.AppTheme
import com.jefz.browser.BrowserViewModel
import com.jefz.browser.DownloadCenter
import com.jefz.browser.Screen
import com.jefz.browser.TabState
import com.jefz.browser.displayUrl
import com.jefz.browser.insetJs
import com.jefz.browser.isSearchPage
import com.jefz.browser.searchThemeJs
import com.jefz.browser.siteThemeJs
import kotlinx.coroutines.delay

private const val WA_URL = "https://web.whatsapp.com/"
private const val IG_URL = "https://www.instagram.com/"
private const val FB_URL = "https://m.facebook.com/"

@Composable
fun BrowserRoot(vm: BrowserViewModel) {
    JefzTheme(vm.settings.appTheme) {
        val c = LocalJefz.current
        val activity = LocalContext.current as ComponentActivity
        SideEffect {
            val ctrl = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            ctrl.isAppearanceLightStatusBars = !c.isDark
            ctrl.isAppearanceLightNavigationBars = !c.isDark
        }
        BackHandler(enabled = vm.canHandleBack) { vm.onBack() }
        LaunchedEffect(vm.settings.appTheme) { vm.onThemeChanged() }

        Box(Modifier.fillMaxSize().background(c.bg)) {
            if (vm.settings.appTheme == AppTheme.LIQUID) {
                val t = vm.activeTab
                LiquidBackground(vm.screen == Screen.BROWSER && t != null && t.started && t.padded && t.covered)
            }
            // Ada popup/menu/dialog: isi di belakang diburamkan supaya fokus ke card.
            // window tidak fokus = ada dialog/dropdown lain (mis. <select> di halaman web)
            val popup = vm.menuOpen || vm.jsDialog != null || vm.pendingCred != null || vm.ctxMenu != null ||
                !LocalWindowInfo.current.isWindowFocused
            Box(Modifier.fillMaxSize()) {
                when (vm.screen) {
                    Screen.BROWSER -> BrowserMain(vm)
                    Screen.TABS -> TabsScreen(vm)
                    Screen.DOWNLOADS -> DownloadsScreen(vm)
                    Screen.HISTORY -> HistoryScreen(vm)
                    Screen.BOOKMARKS -> BookmarksScreen(vm)
                    Screen.PASSWORDS -> PasswordsScreen(vm)
                    Screen.SETTINGS -> SettingsScreen(vm)
                }
            }
            if (popup) BlurBehind(if (c.bg.alpha == 0f) Color(0xFF0E0B14) else c.bg)
            AppDialogs(vm)
            vm.customView?.let { cv -> FullscreenCustom(cv) }
        }
    }
}

/** Foto window lalu diburamkan; popup/dialog ada di window sendiri sehingga tidak ikut buram. */
@Composable
private fun BlurBehind(base: Color) {
    val window = (LocalContext.current as ComponentActivity).window
    var shot by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(Unit) {
        delay(60)
        val v = window.decorView
        if (v.width < 8 || v.height < 8) return@LaunchedEffect
        val w = v.width / 4
        val h = v.height / 4
        val main = Handler(Looper.getMainLooper())
        val front = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val back = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        fun finish() {
            // latar Liquid (GLSurfaceView) ada di surface sendiri: ditumpuk di bawah foto window
            android.graphics.Canvas(back).drawBitmap(front, 0f, 0f, null)
            Blur().run(back, 2, 2)
            shot = back
        }
        fun copyWindow() = runCatching {
            PixelCopy.request(window, front, { if (it == PixelCopy.SUCCESS) finish() }, main)
        }
        android.graphics.Canvas(back).drawColor(base.toArgb())
        val gl = findSurface(v)
        if (gl == null || !gl.holder.surface.isValid) copyWindow()
        else runCatching { PixelCopy.request(gl, back, { copyWindow() }, main) }.onFailure { copyWindow() }
    }
    Box(Modifier.fillMaxSize()) {
        shot?.let {
            Box(Modifier.fillMaxSize().background(base))
            Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.12f)))
    }
}

private fun findSurface(v: android.view.View): android.view.SurfaceView? {
    if (v is android.view.SurfaceView) return v
    if (v is ViewGroup) for (i in 0 until v.childCount) findSurface(v.getChildAt(i))?.let { return it }
    return null
}

@Composable
private fun FullscreenCustom(cv: android.view.View) {
    val activity = LocalContext.current as ComponentActivity
    DisposableEffect(cv) {
        val ctrl = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        ctrl.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { ctrl.show(WindowInsetsCompat.Type.systemBars()) }
    }
    AndroidView(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        factory = { _ ->
            (cv.parent as? ViewGroup)?.removeView(cv)
            cv
        }
    )
}

// ---------------------------------------------------------------- main browser column
@Composable
private fun BrowserMain(vm: BrowserViewModel) {
    val c = LocalJefz.current
    val tab = vm.activeTab
    val density = LocalDensity.current
    val statusPx = statusTopPx()
    // isi lewat di bawah navigation bar; saat keyboard terbuka tidak perlu ruang lagi
    val navPx = if (WindowInsets.ime.getBottom(density) > 0) 0 else WindowInsets.navigationBars.getBottom(density)
    val chromePx = with(density) { 90.dp.roundToPx() } // TabBar 42 + address bar 48
    // halaman bisa naik sampai y = 0, yaitu lewat di bawah status bar
    val maxPx = statusPx + chromePx
    val web = tab != null && tab.started
    Liquid.statusBar = statusPx.toFloat()

    SearchTheme(vm, tab)

    var startOff by remember(tab?.id) { mutableFloatStateOf(0f) }
    val startScroll = remember(tab?.id, maxPx) { followScroll(maxPx.toFloat(), { startOff }) { startOff = it } }
    // dibaca saat layout saja, jadi tidak recompose tiap frame
    fun offset() = when {
        vm.menuOpen -> 0f
        web -> if (tab!!.padded) tab.header else 0f
        else -> startOff
    }.coerceIn(0f, maxPx.toFloat())

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)).imePadding()) {
        // isi mulai dari y = 0; ruang untuk header ada di dalam halaman, jadi ikut ter-scroll
        val topDp = with(density) { maxPx.toDp() }
        val navDp = with(density) { navPx.toDp() }
        val glassBottom = { maxOf(maxPx - offset(), statusPx.toFloat()) }
        Box(
            Modifier.fillMaxSize().then(
                // halaman web diburamkan dari dalam halaman; di sini cukup batas kaca Liquid
                if (web) Modifier.drawBehind { Liquid.topBar = glassBottom() }
                else Modifier.topGlass(c.isDark, navPx.toFloat(), glassBottom)
            )
        ) {
            if (tab == null || !tab.started) {
                Box(Modifier.nestedScroll(startScroll)) { StartPage(vm, topDp, navDp) }
            } else {
                // aplikasi web yang tidak bisa di-scroll tetap diletakkan di bawah header
                Box(Modifier.fillMaxSize().padding(top = if (tab.padded) 0.dp else topDp, bottom = if (tab.padded) 0.dp else navDp)) {
                    WebArea(vm, tab, maxPx, statusPx, navPx)
                }
            }
        }
        // TabBar + address bar sembunyi bersamaan, lewat di bawah status bar seperti halaman
        Box(
            Modifier.fillMaxWidth().height(topDp).clipToBounds().statusGlass(c.isDark, statusPx.toFloat())
        ) {
            Column(
                Modifier.fillMaxWidth().offset { IntOffset(0, statusPx - offset().roundToInt()) }
                    .onGloballyPositioned { Liquid.headerTop = it.positionInWindow().y }
            ) {
                // theme Liquid: latar header = kaca atas, tanpa garis potong
                Box(Modifier.fillMaxWidth().background(if (c.bg.alpha == 0f) Color.Transparent else c.surface)) { TabStrip(vm) }
                Column(Modifier.fillMaxWidth().background(c.bg)) {
                    AddressBar(vm, tab)
                    Box(Modifier.fillMaxWidth().height(2.dp)) {
                        if (tab != null && tab.loading) {
                            LinearProgressIndicator(
                                progress = { tab.progress / 100f },
                                modifier = Modifier.fillMaxSize(),
                                color = c.accent,
                                trackColor = Color.Transparent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebArea(vm: BrowserViewModel, tab: TabState, headerPx: Int, statusPx: Int, navPx: Int) {
    @Suppress("UNUSED_VARIABLE")
    val key = tab.reloadKey
    // Theme Liquid: WebView halaman search & web berlatar polos tembus; card kaca dibuat di WebTheme.
    val glass = vm.settings.appTheme == AppTheme.LIQUID && (isSearchPage(tab.url) || tab.glassSite)
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx -> FrameLayout(ctx) },
        update = { frame ->
            val wv = vm.webViewFor(tab)
            (wv as? JefzWebView)?.headerMax = headerPx.toFloat()
            if (frame.childCount != 1 || frame.getChildAt(0) !== wv) {
                frame.removeAllViews()
                (wv.parent as? ViewGroup)?.removeView(wv)
                frame.addView(wv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            }
            wv.setBackgroundColor(if (glass) android.graphics.Color.TRANSPARENT else vm.webBaseColor())
            wv.onResume()
            vm.tabs.forEach { if (it !== tab) it.webView?.onPause() }
        },
        onRelease = { it.removeAllViews() }
    )
    val dark = LocalJefz.current.isDark
    LaunchedEffect(tab.id, tab.url, tab.reloadKey, headerPx, navPx, dark, glass) {
        var n = 0
        while (true) {
            tab.webView?.let {
                if (it.width > 0) {
                    if (glass) {
                        val h = Liquid.hue()
                        val d = it.resources.displayMetrics.density
                        val p = headerPills(it, headerPx, statusPx)
                        it.evaluateJavascript("window.__jzL?(__jzL.set($h,${it.width},$d,'$p'),1):0") { r ->
                            if (r != "1") it.evaluateJavascript(liquidPageJs(h, it.width, d, p), null)
                        }
                    }
                    it.evaluateJavascript(insetJs(headerPx, statusPx, navPx, it.width, dark), null)
                }
            }
            // cepat saat halaman baru dibuka, setelah itu jarang supaya scroll tidak terganggu
            val calm = if (vm.settings.appTheme == AppTheme.LIQUID) tab.covered else n++ >= 40
            delay(if (calm) 250L else 60L)
        }
    }
    Box(Modifier.padding(top = if (tab.padded) with(LocalDensity.current) { headerPx.toDp() } else 0.dp)) {
        PullIndicator(tab.pull)
    }
}

/** Kotak kaca address bar, supaya ikut digambar latar di dalam halaman. */
private fun headerPills(wv: android.view.View, headerPx: Int, statusPx: Int): String {
    val at = IntArray(2)
    wv.getLocationInWindow(at)
    return Liquid.boxes.values
        .filter { it.size == 5 && it[4] > 0f && it[2] > 0f && it[1] - at[1] + it[3] <= headerPx + 8 }
        // letak saat header tampil penuh; geserannya dikurangi di dalam halaman
        .joinToString(";") { "${it[0] - at[0]},${it[1] - Liquid.headerTop + statusPx - at[1]},${it[2]},${it[3]}" }
}

@Composable
private fun PullIndicator(pull: Float) {
    if (pull <= 0f) return
    val c = LocalJefz.current
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier.offset(y = (pull.coerceAtMost(1f) * 48f - 24f).dp).size(40.dp)
                .shadow(6.dp, CircleShape).clip(CircleShape).background(c.surfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Refresh, null, tint = if (pull >= 1f) c.accent else c.subtext, modifier = Modifier.rotate(pull * 270f))
        }
    }
}

/** Samakan warna halaman hasil pencarian dengan theme & accent aplikasi. */
@Composable
private fun SearchTheme(vm: BrowserViewModel, tab: TabState?) {
    val c = LocalJefz.current
    val black = vm.settings.appTheme == AppTheme.BLACK || vm.settings.appTheme == AppTheme.LIQUID
    val glass = vm.settings.appTheme == AppTheme.LIQUID
    LaunchedEffect(tab?.id, tab?.url, tab?.reloadKey, tab?.glassSite, black, glass, c) {
        val t = tab ?: return@LaunchedEffect
        val search = isSearchPage(t.url)
        // WebView dibuat tembus hanya di theme Liquid: halaman search & web berlatar polos.
        t.webView?.setBackgroundColor(if (glass && (search || t.glassSite)) android.graphics.Color.TRANSPARENT else vm.webBaseColor())
        if (!search) {
            if (!t.url.startsWith("http")) return@LaunchedEffect
            if (!glass) {
                t.webView?.evaluateJavascript("if(window.__jzG)location.reload()", null)
                return@LaunchedEffect
            }
            while (true) {
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(c.accent.toArgb(), hsv)
                hsv[0] = (hsv[0] + 180f) % 360f
                val a = "#%06X".format(c.accent.toArgb() and 0xFFFFFF)
                val v = "#%06X".format(android.graphics.Color.HSVToColor(hsv) and 0xFFFFFF)
                val css = "document.documentElement.style.setProperty"
                t.webView?.evaluateJavascript("window.__jzG===undefined?0:($css('--jz-a','$a'),$css('--jz-v','$v'),JzBridge.onGlass(!!window.__jzG),1)") { r ->
                    if (r != "1") t.webView?.evaluateJavascript(siteThemeJs(a, v), null)
                }
                delay(if (t.covered) 800L else 60L)
            }
        }
        while (true) {
            val hex = "#%06X".format(c.accent.toArgb() and 0xFFFFFF)
            t.webView?.evaluateJavascript("window.__jzT&&__jzT.black===$black&&__jzT.glass===$glass?(__jzAccent('$hex'),1):0") { r ->
                if (r != "1") t.webView?.evaluateJavascript(searchThemeJs(black, glass, hex), null)
            }
            delay(if (t.covered) 300L else 60L)
        }
    }
}

// ---------------------------------------------------------------- tab strip (gaya Opera)
@Composable
private fun TabStrip(vm: BrowserViewModel) {
    val c = LocalJefz.current
    val listState = rememberLazyListState()
    LaunchedEffect(vm.activeId, vm.tabs.size) {
        val i = vm.tabs.indexOfFirst { it.id == vm.activeId }
        if (i >= 0) listState.animateScrollToItem(i)
    }
    Row(
        Modifier.fillMaxWidth().height(42.dp).padding(top = 4.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(vm.tabs, key = { it.id }) { t -> TabChip(vm, t, t.id == vm.activeId) }
        }
        IconButton(onClick = { vm.newTab() }, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Default.Add, null, tint = c.text)
        }
        Box(
            Modifier.padding(end = 8.dp, bottom = 5.dp).size(26.dp)
                .border(1.5.dp, c.text, RoundedCornerShape(7.dp))
                .clip(RoundedCornerShape(7.dp))
                .clickable { vm.screen = Screen.TABS },
            contentAlignment = Alignment.Center
        ) {
            Text("${vm.tabs.size}", color = c.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TabChip(vm: BrowserViewModel, t: TabState, active: Boolean) {
    val c = LocalJefz.current
    val shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
    Row(
        Modifier.height(38.dp).width(if (t.pinned) 46.dp else 150.dp)
            .clip(shape)
            .background(if (c.bg.alpha == 0f) Color.White.copy(alpha = if (active) 0.12f else 0.05f) else if (active) c.bg else c.surfaceHigh)
            .drawBehind {
                if (active) drawRect(c.accent, topLeft = androidx.compose.ui.geometry.Offset(0f, 0f), size = Size(size.width, 2.dp.toPx()))
            }
            .clickable { vm.selectTab(t.id) }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (t.pinned) Arrangement.Center else Arrangement.Start
    ) {
        Favicon(t, 16.dp)
        if (!t.pinned) {
            Spacer(Modifier.width(6.dp))
            Text(
                t.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp,
                color = if (active) c.text else c.subtext, modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Default.Close, null, tint = c.subtext,
                modifier = Modifier.size(16.dp).clickable { vm.closeTabs(listOf(t.id)) }
            )
        }
    }
}

@Composable
fun Favicon(t: TabState, size: Dp) {
    val c = LocalJefz.current
    val bmp = t.favicon
    if (bmp != null) {
        Image(bmp.asImageBitmap(), null, Modifier.size(size).clip(RoundedCornerShape(3.dp)))
    } else {
        Icon(if (t.pinned) Icons.Default.PushPin else Icons.Default.Public, null, tint = c.subtext, modifier = Modifier.size(size))
    }
}

// ---------------------------------------------------------------- address bar
@Composable
private fun NavButton(icon: ImageVector, enabled: Boolean = true, tint: Color? = null, onClick: () -> Unit) {
    val c = LocalJefz.current
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(34.dp)) {
        Icon(icon, null, tint = tint ?: if (enabled) c.text else c.subtext.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun AddressBar(vm: BrowserViewModel, tab: TabState?) {
    val c = LocalJefz.current
    Row(
        (if (c.bg.alpha == 0f) Modifier.fillMaxWidth().padding(horizontal = 6.dp).liquidGlass(23.dp)
            else Modifier.fillMaxWidth().background(c.bg)).padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavButton(Icons.AutoMirrored.Filled.ArrowBack, tab?.canBack == true) { tab?.webView?.goBack() }
        NavButton(Icons.AutoMirrored.Filled.ArrowForward, tab?.canForward == true) { tab?.webView?.goForward() }
        val spin = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current
        Box(Modifier.rotate(spin.value)) {
            NavButton(if (tab?.loading == true) Icons.Default.Close else Icons.Default.Refresh, tab?.started == true) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch { spin.snapTo(0f); spin.animateTo(360f, tween(450)) }
                tab?.let { vm.reloadOrStop(it) }
            }
        }
        Box(
            Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(19.dp)).background(c.surface).padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            UrlField(vm, tab)
        }
        val marked = tab != null && vm.data.isBookmarked(tab.url)
        NavButton(
            if (marked) Icons.Default.Star else Icons.Default.StarBorder,
            tab != null && tab.url.startsWith("http"),
            tint = if (marked) c.accent else null
        ) { tab?.let { vm.data.toggleBookmark(it.url, it.title) } }
        if (tab != null && tab.fabAdd) {
            NavButton(Icons.Default.Add, tint = c.accent) { vm.clickPageFab(tab) }
        }
        MenuButton(vm)
    }
}

@Composable
private fun UrlField(vm: BrowserViewModel, tab: TabState?) {
    val c = LocalJefz.current
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    var tfv by remember { mutableStateOf(TextFieldValue("")) }
    LaunchedEffect(tab?.id, tab?.url, focused) {
        if (!focused) tfv = TextFieldValue(displayUrl(tab?.url.orEmpty()))
    }
    BasicTextField(
        value = tfv,
        onValueChange = { tfv = it },
        singleLine = true,
        textStyle = TextStyle(color = c.text, fontSize = 14.sp),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, keyboardType = KeyboardType.Uri),
        keyboardActions = KeyboardActions(onGo = {
            val t = tab ?: vm.newTab()
            vm.navigate(t, tfv.text)
            focusManager.clearFocus()
        }),
        modifier = Modifier.fillMaxWidth().onFocusChanged {
            if (it.isFocused && !focused) {
                val u = tab?.url.orEmpty()
                tfv = TextFieldValue(u, TextRange(0, u.length))
            }
            focused = it.isFocused
        },
        decorationBox = { inner ->
            if (tfv.text.isEmpty()) Text("Cari atau ketik alamat", color = c.subtext, fontSize = 14.sp)
            inner()
        }
    )
}

// ---------------------------------------------------------------- start page
@Composable
private fun StartPage(vm: BrowserViewModel, top: Dp, bottom: Dp) {
    val c = LocalJefz.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(top))
        Column(
            if (c.bg.alpha == 0f) Modifier.fillMaxWidth().jefzCard().padding(vertical = 24.dp) else Modifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Jefz", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = c.accent)
            Text("Browser cepat • tanpa iklan", color = c.subtext, fontSize = 14.sp)
        }
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Tile("WhatsApp", Icons.Default.Phone) { vm.openSite(WA_URL, desktop = true) }
            Tile("Instagram", Icons.Default.PhotoCamera) { vm.openSite(IG_URL) }
            Tile("Facebook", Icons.Default.Public) { vm.openSite(FB_URL) }
        }
        if (vm.data.bookmarks.isNotEmpty()) {
            Spacer(Modifier.height(30.dp))
            Text("Bookmark", color = c.subtext, fontSize = 13.sp, modifier = Modifier.align(Alignment.Start))
            Spacer(Modifier.height(10.dp))
            vm.data.bookmarks.take(12).chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { b ->
                        Box(Modifier.weight(1f)) {
                            Tile(b.title.ifBlank { displayUrl(b.url) }, Icons.Default.Bookmark) { vm.openInActive(b.url) }
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.height(bottom))
    }
}

@Composable
private fun Tile(label: String, icon: ImageVector, onClick: () -> Unit) {
    val c = LocalJefz.current
    Column(
        Modifier.width(76.dp).jefzCard(24.dp, solid = Color.Transparent)
            .clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(c.surfaceHigh), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.accent)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = c.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------- menu button
private class MenuPos(val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = anchorBounds.right - popupContentSize.width
        val y = anchorBounds.bottom + gap
        return IntOffset(
            x.coerceIn(0, maxOf(0, windowSize.width - popupContentSize.width)),
            y.coerceIn(0, maxOf(0, windowSize.height - popupContentSize.height))
        )
    }
}

@Composable
private fun MenuButton(vm: BrowserViewModel) {
    val c = LocalJefz.current
    val density = LocalDensity.current
    Box {
        NavButton(if (vm.menuOpen) Icons.Default.Close else Icons.Default.Menu, tint = c.accent) { vm.menuOpen = !vm.menuOpen }
        if (vm.menuOpen) {
            Popup(
                popupPositionProvider = MenuPos(with(density) { 8.dp.roundToPx() }),
                onDismissRequest = { vm.menuOpen = false },
                properties = PopupProperties(focusable = true)
            ) { MenuPanel(vm) }
        }
    }
}

@Composable
private fun MenuItem(icon: ImageVector, label: String, trailing: ImageVector? = null, onClick: () -> Unit) {
    val c = LocalJefz.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = c.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        if (trailing != null) Icon(trailing, null, tint = c.subtext, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun MenuPanel(vm: BrowserViewModel) {
    val c = LocalJefz.current
    var themeOpen by remember { mutableStateOf(false) }
    var sitesOpen by remember { mutableStateOf(false) }
    val tab = vm.activeTab
    Surface(
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, JefzRim),
        color = c.surfaceHigh,
        shadowElevation = 12.dp,
        modifier = Modifier.width(240.dp).heightIn(max = 540.dp)
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
            MenuItem(Icons.Default.Add, "Tab baru") { vm.newTab() }
            MenuItem(Icons.Default.Download, "Download") { vm.go(Screen.DOWNLOADS) }
            MenuItem(Icons.Default.Settings, "Setting") { vm.go(Screen.SETTINGS) }
            MenuItem(Icons.Default.Palette, "Theme", if (themeOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore) { themeOpen = !themeOpen }
            AnimatedVisibility(themeOpen) {
                Column {
                    AppTheme.values().forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.settings.theme.set(t.name) }.padding(start = 40.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = vm.settings.appTheme == t,
                                onClick = { vm.settings.theme.set(t.name) },
                                colors = RadioButtonDefaults.colors(selectedColor = c.accent, unselectedColor = c.subtext)
                            )
                            Text(t.label, color = c.text, fontSize = 14.sp)
                        }
                    }
                }
            }
            MenuItem(Icons.Default.History, "History") { vm.go(Screen.HISTORY) }
            MenuItem(Icons.Default.Bookmark, "Bookmark") { vm.go(Screen.BOOKMARKS) }
            MenuItem(Icons.Default.PushPin, if (tab?.pinned == true) "Lepas pin tab" else "Pin tab") { tab?.let { vm.togglePin(it) } }
            MenuItem(Icons.Default.Key, "Password tersimpan") { vm.go(Screen.PASSWORDS) }
            MenuItem(Icons.Default.Public, "Buka di Chrome") {
                vm.menuOpen = false
                tab?.url?.takeIf { it.startsWith("http") }?.let { vm.openInChrome(it) }
            }
            MenuItem(Icons.Default.Public, "Situs", if (sitesOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore) { sitesOpen = !sitesOpen }
            AnimatedVisibility(sitesOpen) {
                Column(Modifier.padding(start = 24.dp)) {
                    MenuItem(Icons.Default.Phone, "WhatsApp Web") { vm.menuOpen = false; vm.openSite(WA_URL, desktop = true) }
                    MenuItem(Icons.Default.PhotoCamera, "Instagram") { vm.menuOpen = false; vm.openSite(IG_URL) }
                    MenuItem(Icons.Default.Public, "Facebook") { vm.menuOpen = false; vm.openSite(FB_URL) }
                }
            }
            Row(
                Modifier.fillMaxWidth().clickable { tab?.let { vm.setDesktop(it, !it.desktop) } }.padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.DesktopWindows, null, tint = c.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(14.dp))
                Text("Mode desktop", color = c.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Switch(
                    checked = tab?.desktop == true,
                    onCheckedChange = { on -> tab?.let { vm.setDesktop(it, on) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = c.onAccent)
                )
            }
        }
    }
}

// ---------------------------------------------------------------- dialogs
@Composable
private fun AppDialogs(vm: BrowserViewModel) {
    val c = LocalJefz.current
    val clipboard = LocalClipboardManager.current
    val ctx = LocalContext.current

    vm.jsDialog?.let { d ->
        AlertDialog(
            onDismissRequest = { d.result.cancel(); vm.jsDialog = null },
            modifier = Modifier.border(1.dp, JefzRim, RoundedCornerShape(28.dp)),
            containerColor = c.surfaceHigh,
            textContentColor = c.text,
            text = { Text(d.message) },
            confirmButton = { TextButton(onClick = { d.result.confirm(); vm.jsDialog = null }) { Text("OK", color = c.accent) } },
            dismissButton = if (d.isConfirm) {
                { TextButton(onClick = { d.result.cancel(); vm.jsDialog = null }) { Text("Batal", color = c.subtext) } }
            } else null
        )
    }

    vm.pendingCred?.let { p ->
        AlertDialog(
            onDismissRequest = { vm.pendingCred = null },
            modifier = Modifier.border(1.dp, JefzRim, RoundedCornerShape(28.dp)),
            containerColor = c.surfaceHigh,
            titleContentColor = c.text,
            textContentColor = c.text,
            title = { Text("Simpan kata sandi?") },
            text = { Text("${p.host}\n${p.user.ifBlank { "(tanpa nama pengguna)" }}") },
            confirmButton = {
                TextButton(onClick = { vm.data.saveCredential(p.host, p.user, p.pass); vm.pendingCred = null }) { Text("Simpan", color = c.accent) }
            },
            dismissButton = { TextButton(onClick = { vm.pendingCred = null }) { Text("Nanti", color = c.subtext) } }
        )
    }

    vm.ctxMenu?.let { info ->
        AlertDialog(
            onDismissRequest = { vm.ctxMenu = null },
            modifier = Modifier.border(1.dp, JefzRim, RoundedCornerShape(28.dp)),
            containerColor = c.surfaceHigh,
            textContentColor = c.text,
            confirmButton = {},
            text = {
                Column {
                    Text(info.url, maxLines = 2, overflow = TextOverflow.Ellipsis, color = c.subtext, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { vm.newTab(info.url, parent = vm.activeTab); vm.ctxMenu = null }) {
                        Text(if (info.isImage) "Buka gambar di tab baru" else "Buka di tab baru", color = c.text)
                    }
                    if (info.isImage) {
                        TextButton(onClick = {
                            val ua = vm.activeTab?.webView?.settings?.userAgentString.orEmpty()
                            DownloadCenter.enqueue(info.url, ua, null, null, -1, vm.activeTab?.url.orEmpty())
                            vm.toast("Mengunduh…")
                            vm.ctxMenu = null
                        }) { Text("Unduh gambar", color = c.text) }
                    }
                    TextButton(onClick = { clipboard.setText(AnnotatedString(info.url)); vm.ctxMenu = null }) {
                        Text("Salin link", color = c.text)
                    }
                }
            }
        )
    }
}
