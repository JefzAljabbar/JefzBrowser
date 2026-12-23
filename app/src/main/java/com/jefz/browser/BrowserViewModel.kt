package com.jefz.browser

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.MutableContextWrapper
import android.view.ContextThemeWrapper
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import android.text.TextUtils
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.webkit.ScriptHandler
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

private const val ERROR_TITLE = "Gagal memuat"
private const val JEFZ_HOST = "jefz.vercel.app"

enum class Screen { BROWSER, TABS, DOWNLOADS, HISTORY, BOOKMARKS, PASSWORDS, SETTINGS }

@Stable
class TabState(val id: Long) {
    var url by mutableStateOf("")
    var title by mutableStateOf("")
    var progress by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var canBack by mutableStateOf(false)
    var canForward by mutableStateOf(false)
    var pinned by mutableStateOf(false)
    var desktop by mutableStateOf(false)
    var started by mutableStateOf(false)
    var favicon by mutableStateOf<Bitmap?>(null)
    var reloadKey by mutableIntStateOf(0)
    var pull by mutableFloatStateOf(0f)
    var header by mutableFloatStateOf(0f)
    /** false untuk halaman seperti aplikasi web (tidak bisa di-scroll): WebView ditaruh di bawah header. */
    var padded by mutableStateOf(true)
    var fabAdd by mutableStateOf(false)
    /** Web berlatar polos yang sudah diberi efek Liquid (WebView dibuat tembus). */
    var glassSite by mutableStateOf(false)
    /** Halaman sudah menutupi latar aplikasi (animasi bawaan boleh berhenti). */
    var covered by mutableStateOf(false)
    var committed = false
    var reloadedAt = 0L
    var parentId: Long? = null
    var popupInit = false
    var webView: WebView? = null
    var scriptHandlers: List<ScriptHandler> = emptyList()
    var scriptJs: String = ""

    val label: String get() = title.ifBlank { if (url.isBlank()) "Tab baru" else displayUrl(url) }
    fun toSaved() = SavedTab(url, title, pinned, desktop)
}

class JsDlg(val message: String, val isConfirm: Boolean, val result: JsResult)
class CtxInfo(val url: String, val isImage: Boolean)
class PendingCred(val host: String, val user: String, val pass: String)

class Snap(val index: Int, val saved: SavedTab)
class Batch(val snaps: List<Snap>) {
    var liveIds: List<Long> = emptyList()
}

class BrowserViewModel(app: Application) : AndroidViewModel(app) {
    val settings = AppSettings(app)
    val data = DataStore(app)
    val tabs = mutableStateListOf<TabState>()
    var activeId by mutableLongStateOf(-1L)
    var screen by mutableStateOf(Screen.BROWSER)
    var menuOpen by mutableStateOf(false)
    var jsDialog by mutableStateOf<JsDlg?>(null)
    var ctxMenu by mutableStateOf<CtxInfo?>(null)
    var pendingCred by mutableStateOf<PendingCred?>(null)
    var customView by mutableStateOf<View?>(null)
    var passwordsUnlocked = false

    var fileChooser: ((ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams) -> Boolean)? = null
    var requestUnlock: (() -> Unit)? = null

    private var customCb: WebChromeClient.CustomViewCallback? = null
    private var activity: Activity? = null
    private val wrappers = ArrayList<MutableContextWrapper>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var nextId = 1L
    private val undoStack = mutableStateListOf<Batch>()
    private val redoStack = mutableStateListOf<Batch>()

    @Volatile
    private var blobUntil = 0L
    private var blobName = ""
    private var blobMime = ""
    private var blobFile: File? = null

    private val baseUa: String by lazy { WebSettings.getDefaultUserAgent(getApplication<Application>()) }
    private val mobileUa: String by lazy {
        baseUa.replace("; wv", "").replace(Regex("Version/\\d+\\.\\d+\\s"), "")
    }
    private val desktopUa: String by lazy {
        val v = Regex("Chrome/([\\d.]+)").find(baseUa)?.groupValues?.get(1) ?: "124.0.0.0"
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$v Safari/537.36"
    }

    init {
        CookieManager.getInstance().setAcceptCookie(true)
        val (saved, active) = data.loadSession()
        if (saved.isEmpty()) {
            val t = makeTab()
            tabs.add(t)
            activeId = t.id
        } else {
            saved.forEach { tabs.add(makeTab(it.url, it.title, it.pinned, it.desktop)) }
            activeId = tabs[active.coerceIn(0, tabs.size - 1)].id
        }
        DownloadCenter.connections = settings.connections.value
    }

    val activeTab: TabState? get() = tabs.firstOrNull { it.id == activeId }
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    // ------------------------------------------------------------ lifecycle
    fun attach(a: Activity) {
        activity = a
        wrappers.forEach { it.setBaseContext(webContext()) }
    }

    fun detach(a: Activity) {
        if (activity === a) {
            activity = null
            wrappers.forEach { it.setBaseContext(webContext()) }
        }
    }

    // ------------------------------------------------------------ mode gelap web
    /** Semua tema selain White memberi tahu web bahwa browser memakai mode gelap. */
    private val webDark: Boolean get() = settings.appTheme != AppTheme.WHITE

    /** Konteks WebView: isLightTheme di theme ini yang dibaca web sebagai prefers-color-scheme. */
    private fun webContext(): Context = ContextThemeWrapper(
        activity ?: getApplication<Application>(),
        if (webDark) R.style.Theme_Jefz else R.style.Theme_Jefz_WebLight
    )

    /** Warna dasar WebView. Gelap hanya kalau penggelapan aktif, supaya tidak ada teks hitam di latar hitam. */
    fun webBaseColor(): Int = when {
        !webDark || !settings.forceDark.value -> android.graphics.Color.WHITE
        settings.appTheme == AppTheme.DARK -> 0xFF121317.toInt()
        else -> android.graphics.Color.BLACK
    }

    /** Ganti tema gelap <-> White: WebView yang sudah terbuka diberi tahu lalu dimuat ulang. */
    fun onThemeChanged() {
        wrappers.forEach { it.setBaseContext(webContext()) }
        tabs.forEach { t ->
            val wv = t.webView as? JefzWebView ?: return@forEach
            if (wv.webDark == webDark) return@forEach
            applyDark(wv, refresh = true)
            if (t.url.startsWith("http")) wv.reload()
        }
    }

    fun onResume() {
        activeTab?.webView?.onResume()
    }

    fun onStop() {
        saveSession()
        CookieManager.getInstance().flush()
        passwordsUnlocked = false
        activeTab?.webView?.onPause()
    }

    fun saveSession() {
        data.saveSession(tabs.map { it.toSaved() }, tabs.indexOfFirst { it.id == activeId })
    }

    override fun onCleared() {
        tabs.forEach { destroyTab(it) }
        super.onCleared()
    }

    fun toast(msg: String) {
        Toast.makeText(getApplication<Application>(), msg, Toast.LENGTH_SHORT).show()
    }

    // ------------------------------------------------------------ tabs
    private fun makeTab(url: String = "", title: String = "", pinned: Boolean = false, desktop: Boolean = false): TabState {
        val t = TabState(nextId++)
        t.url = url
        t.title = title
        t.pinned = pinned
        t.desktop = desktop
        t.started = url.isNotBlank()
        return t
    }

    fun newTab(url: String = "", desktop: Boolean = false, parent: TabState? = null, activate: Boolean = true): TabState {
        val t = makeTab(url, desktop = desktop)
        t.parentId = parent?.id
        val pinnedCount = tabs.count { it.pinned }
        var idx = if (parent != null) tabs.indexOf(parent) + 1 else tabs.size
        idx = idx.coerceIn(pinnedCount, tabs.size)
        tabs.add(idx, t)
        if (activate) {
            activeId = t.id
            screen = Screen.BROWSER
        }
        menuOpen = false
        return t
    }

    fun selectTab(id: Long) {
        activeId = id
        screen = Screen.BROWSER
        menuOpen = false
    }

    private fun destroyTab(t: TabState) {
        t.webView?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
        t.webView = null
    }

    fun closeTabs(ids: Collection<Long>, record: Boolean = true) {
        val idSet = ids.toSet()
        val snaps = tabs.mapIndexedNotNull { i, t -> if (t.id in idSet) Snap(i, t.toSaved()) else null }
        if (snaps.isEmpty()) return
        val activeIdx = tabs.indexOfFirst { it.id == activeId }
        val wasActive = activeId in idSet
        val removed = tabs.filter { it.id in idSet }
        val parentId = removed.firstOrNull { it.id == activeId }?.parentId
        tabs.removeAll(removed)
        removed.forEach { destroyTab(it) }
        if (record) {
            undoStack.add(Batch(snaps))
            redoStack.clear()
        }
        if (tabs.isEmpty()) {
            val t = makeTab()
            tabs.add(t)
            activeId = t.id
        } else if (wasActive) {
            val parent = parentId?.let { pid -> tabs.firstOrNull { it.id == pid } }
            activeId = (parent ?: tabs[activeIdx.coerceIn(0, tabs.size - 1)]).id
        }
    }

    fun clearTabs() {
        closeTabs(tabs.filter { !it.pinned }.map { it.id })
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val b = undoStack.removeAt(undoStack.lastIndex)
        if (tabs.size == 1 && !tabs[0].started && tabs[0].url.isBlank()) {
            destroyTab(tabs[0])
            tabs.clear()
        }
        val ids = ArrayList<Long>()
        b.snaps.sortedBy { it.index }.forEach { s ->
            val t = makeTab(s.saved.url, s.saved.title, s.saved.pinned, s.saved.desktop)
            tabs.add(s.index.coerceIn(0, tabs.size), t)
            ids.add(t.id)
        }
        b.liveIds = ids
        redoStack.add(b)
        if (ids.isNotEmpty()) activeId = ids.last()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val b = redoStack.removeAt(redoStack.lastIndex)
        closeTabs(b.liveIds, record = false)
        undoStack.add(b)
    }

    fun togglePin(tab: TabState) {
        tab.pinned = !tab.pinned
        tabs.remove(tab)
        val pc = tabs.count { it.pinned }
        tabs.add(pc.coerceAtMost(tabs.size), tab)
        menuOpen = false
    }

    fun openSite(url: String, desktop: Boolean = false) {
        val host = hostOf(url)
        val existing = tabs.firstOrNull { hostOf(it.url) == host && it.desktop == desktop }
        if (existing != null) selectTab(existing.id) else newTab(url, desktop = desktop)
    }

    fun openInActive(url: String) {
        val t = activeTab ?: newTab()
        navigate(t, url)
        screen = Screen.BROWSER
    }

    fun handleIntent(i: Intent?) {
        val u = i?.data ?: return
        if (i.action == Intent.ACTION_VIEW && (u.scheme == "http" || u.scheme == "https")) newTab(u.toString())
    }

    fun go(s: Screen) {
        menuOpen = false
        if (s == Screen.PASSWORDS && !passwordsUnlocked) {
            requestUnlock?.invoke() ?: run {
                passwordsUnlocked = true
                screen = s
            }
            return
        }
        screen = s
    }

    // ------------------------------------------------------------ back
    val canHandleBack: Boolean
        get() {
            if (customView != null || menuOpen || screen != Screen.BROWSER) return true
            val t = activeTab ?: return false
            if (t.canBack) return true
            val pid = t.parentId
            return pid != null && tabs.any { it.id == pid }
        }

    fun onBack() {
        if (customView != null) {
            hideCustomView()
            return
        }
        if (menuOpen) {
            menuOpen = false
            return
        }
        if (screen != Screen.BROWSER) {
            screen = Screen.BROWSER
            return
        }
        val t = activeTab ?: return
        if (t.canBack) {
            t.webView?.goBack()
            return
        }
        val pid = t.parentId
        if (pid != null && tabs.any { it.id == pid }) closeTabs(listOf(t.id))
    }

    fun hideCustomView() {
        customView = null
        customCb?.onCustomViewHidden()
        customCb = null
    }

    // ------------------------------------------------------------ navigation
    fun searchUrl(q: String): String {
        val e = URLEncoder.encode(q, "UTF-8")
        return when (settings.searchEngine.value) {
            "duckduckgo" -> "https://duckduckgo.com/?q=$e"
            "bing" -> "https://www.bing.com/search?q=$e"
            "brave" -> "https://search.brave.com/search?q=$e"
            else -> "https://www.google.com/search?q=$e"
        }
    }

    fun resolveInput(raw: String): String {
        val s = raw.trim()
        if (s.isEmpty()) return ""
        if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*").matches(s)) return s
        val looksHost = !s.contains(' ') && (s.contains('.') || s.startsWith("localhost"))
        return if (looksHost) "https://$s" else searchUrl(s)
    }

    fun navigate(tab: TabState, input: String) {
        val url = resolveInput(input)
        if (url.isEmpty()) return
        tab.started = true
        tab.url = url
        webViewFor(tab, autoLoad = false).loadUrl(url)
    }

    fun setDesktop(tab: TabState, on: Boolean) {
        tab.desktop = on
        tab.webView?.let { wv ->
            applyIdentity(wv, on)
            installScripts(wv, tab)
            var url = tab.url
            if (on) url = url.replaceFirst(Regex("^(https?://)(m|mobile)\\."), "$1www.")
            if (url.startsWith("http")) wv.loadUrl(url) else wv.reload()
        }
    }

    /** User-Agent + Client Hints dibuat sama seperti Chrome (bukan "Android WebView"). */
    private fun applyIdentity(wv: WebView, desktop: Boolean) {
        wv.settings.userAgentString = if (desktop) desktopUa else mobileUa
        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) return
            val full = Regex("Chrome/([\\d.]+)").find(baseUa)?.groupValues?.get(1) ?: "124.0.0.0"
            val major = full.substringBefore('.')
            fun brand(name: String, m: String, f: String) =
                UserAgentMetadata.BrandVersion.Builder().setBrand(name).setMajorVersion(m).setFullVersion(f).build()
            val md = UserAgentMetadata.Builder()
                .setBrandVersionList(listOf(brand("Chromium", major, full), brand("Google Chrome", major, full), brand("Not)A;Brand", "99", "99.0.0.0")))
                .setFullVersion(full)
                .setPlatform(if (desktop) "Windows" else "Android")
                .setPlatformVersion(if (desktop) "10.0.0" else Build.VERSION.RELEASE)
                .setArchitecture(if (desktop) "x86" else "")
                .setModel(if (desktop) "" else Build.MODEL)
                .setMobile(!desktop)
                .setBitness(64)
                .setWow64(false)
                .build()
            WebSettingsCompat.setUserAgentMetadata(wv.settings, md)
        } catch (_: Exception) {
        }
    }

    fun reloadOrStop(tab: TabState) {
        val wv = tab.webView ?: return
        // ketukan ganda setelah refresh jangan sampai menghentikan muatan
        if (tab.loading && SystemClock.elapsedRealtime() - tab.reloadedAt > 800) {
            wv.stopLoading()
            tab.loading = false
        } else {
            reload(tab)
        }
    }

    fun reload(tab: TabState) {
        val wv = tab.webView ?: return
        wv.stopLoading()
        tab.reloadedAt = SystemClock.elapsedRealtime()
        tab.loading = true
        tab.progress = 10
        if (wv.title == ERROR_TITLE && tab.url.startsWith("http")) wv.loadUrl(tab.url) else wv.reload()
    }

    fun openInChrome(url: String) {
        try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .setPackage("com.android.chrome")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            (activity ?: getApplication<Application>()).startActivity(i)
        } catch (e: Exception) {
            toast("Chrome tidak ditemukan")
        }
    }

    // ------------------------------------------------------------ settings hooks
    fun onSettingsChanged() {
        DownloadCenter.connections = settings.connections.value
        tabs.forEach { t ->
            t.webView?.let { wv ->
                installScripts(wv, t)
                applyDark(wv)
                CookieManager.getInstance().setAcceptThirdPartyCookies(wv, settings.thirdPartyCookies.value)
            }
        }
    }

    fun clearCache() {
        val w = WebView(getApplication<Application>())
        w.clearCache(true)
        w.destroy()
        tabs.forEach { it.webView?.clearCache(true) }
        toast("Cache dibersihkan")
    }

    fun clearCookies() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        toast("Cookie & data situs dihapus")
    }

    // ------------------------------------------------------------ webview
    fun webViewFor(tab: TabState, autoLoad: Boolean = true): WebView {
        tab.webView?.let { return it }
        val wrapper = MutableContextWrapper(webContext())
        wrappers.add(wrapper)
        val wv = JefzWebView(wrapper)
        wv.onPull = { tab.pull = it }
        wv.getHeader = { tab.header }
        wv.setHeader = { tab.header = it }
        wv.onRefresh = { reload(tab) }
        configure(wv, tab)
        tab.webView = wv
        if (autoLoad && tab.url.isNotBlank()) wv.loadUrl(tab.url)
        return wv
    }

    @Suppress("DEPRECATION")
    private fun applyDark(wv: WebView, refresh: Boolean = false) {
        val on = settings.forceDark.value && webDark
        (wv as? JefzWebView)?.webDark = webDark
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                // nilai dibalik sesaat supaya WebView membaca ulang theme-nya
                if (refresh) WebSettingsCompat.setAlgorithmicDarkeningAllowed(wv.settings, !on)
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(wv.settings, on)
            } else if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                WebSettingsCompat.setForceDark(wv.settings, if (on) WebSettingsCompat.FORCE_DARK_ON else WebSettingsCompat.FORCE_DARK_OFF)
            }
        } catch (_: Exception) {
        }
    }

    private fun installScripts(wv: WebView, tab: TabState) {
        tab.scriptHandlers.forEach { runCatching { it.remove() } }
        tab.scriptHandlers = emptyList()
        val js = PageScripts.build(settings.blockAds.value, settings.antiDetect.value, settings.blockPopups.value, tab.desktop)
        tab.scriptJs = js
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                tab.scriptHandlers = listOf(WebViewCompat.addDocumentStartJavaScript(wv, js, setOf("*")))
            }
        } catch (_: Exception) {
        }
    }

    private fun configure(wv: WebView, tab: TabState) {
        val s = wv.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        s.setSupportZoom(true)
        s.builtInZoomControls = true
        s.displayZoomControls = false
        s.allowFileAccess = false
        s.allowContentAccess = false
        s.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        s.setSupportMultipleWindows(true)
        s.javaScriptCanOpenWindowsAutomatically = true
        s.mediaPlaybackRequiresUserGesture = true
        applyIdentity(wv, tab.desktop)
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, settings.thirdPartyCookies.value)
        applyDark(wv)

        wv.webViewClient = JefzClient(tab)
        wv.webChromeClient = JefzChrome(tab)
        wv.addJavascriptInterface(Bridge(tab), "JzBridge")
        installScripts(wv, tab)

        wv.setDownloadListener { url, ua, cd, mime, len -> onDownload(tab, url, ua, cd, mime, len) }
        wv.setOnLongClickListener { v ->
            val r = (v as WebView).hitTestResult
            val extra = r.extra
            when (r.type) {
                WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                    if (extra != null) ctxMenu = CtxInfo(extra, false)
                    extra != null
                }
                WebView.HitTestResult.IMAGE_TYPE, WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                    if (extra != null) ctxMenu = CtxInfo(extra, true)
                    extra != null
                }
                else -> false
            }
        }
    }

    private fun onDownload(tab: TabState, url: String, ua: String, cd: String?, mime: String?, len: Long) {
        if (url.startsWith("blob:")) {
            blobUntil = SystemClock.elapsedRealtime() + 60_000
            blobName = URLUtil.guessFileName(url, cd, mime)
            blobMime = mime.orEmpty()
            val js = "(function(){var x=new XMLHttpRequest();x.open('GET'," + JSONObject.quote(url) +
                ",true);x.responseType='blob';x.onerror=function(){JzBridge.onBlobFail();};" +
                "x.onload=function(){var b=x.response,o=0,S=524288;JzBridge.onBlobStart();" +
                "(function next(){if(o>=b.size){JzBridge.onBlobEnd(String(b.size),b.type||'');return;}" +
                "var r=new FileReader();r.onerror=function(){JzBridge.onBlobFail();};" +
                "r.onload=function(){var d=r.result;JzBridge.onBlobChunk(d.substring(d.indexOf(',')+1));o+=S;setTimeout(next,0);};" +
                "r.readAsDataURL(b.slice(o,o+S));})();};x.send();})();"
            tab.webView?.evaluateJavascript(js, null)
            return
        }
        val ok = DownloadCenter.enqueue(url, ua, cd, mime, len, tab.url)
        toast(if (ok) "Mengunduh…" else "Jenis tautan tidak didukung")
    }

    private fun openExternal(view: WebView, url: String): Boolean {
        try {
            val i = if (url.startsWith("intent:")) Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
            else Intent(Intent.ACTION_VIEW, Uri.parse(url))
            i.addCategory(Intent.CATEGORY_BROWSABLE)
            i.component = null
            i.selector = null
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            (activity ?: getApplication<Application>()).startActivity(i)
        } catch (e: Exception) {
            val fb = runCatching { Intent.parseUri(url, Intent.URI_INTENT_SCHEME).getStringExtra("browser_fallback_url") }.getOrNull()
            if (fb != null) view.loadUrl(fb) else toast("Tidak ada aplikasi untuk membuka tautan")
        }
        return true
    }

    private fun errorHtml(url: String, desc: String): String {
        val u = TextUtils.htmlEncode(url)
        val d = TextUtils.htmlEncode(desc)
        return "<html><head><title>$ERROR_TITLE</title><meta name='viewport' content='width=device-width,initial-scale=1'></head>" +
            "<body style='background:#101014;color:#eee;font-family:sans-serif;padding:32px;text-align:center'>" +
            "<h2>Tidak dapat membuka halaman</h2><p style='color:#999;word-break:break-all'>$u</p>" +
            "<p style='color:#bbb'>$d</p><p><a style='color:#8ae6ff;font-size:18px' href='$u'>Coba lagi</a></p></body></html>"
    }

    // ------------------------------------------------------------ clients
    inner class JefzClient(val tab: TabState) : WebViewClient() {
        @Volatile
        var pageHost = ""

        @Volatile
        var lastFinish = 0L

        private fun nav(view: WebView) {
            tab.canBack = view.canGoBack()
            tab.canForward = view.canGoForward()
        }

        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
            if (!settings.blockAds.value) return null
            val scheme = request.url.scheme ?: return null
            if (scheme != "http" && scheme != "https") return null
            if (request.isForMainFrame) {
                val h = request.url.host ?: return null
                if (AdBlocker.isBlockedHost(h)) {
                    mainHandler.post {
                        if (tab.popupInit) closeTabs(listOf(tab.id), record = false) else tab.webView?.stopLoading()
                    }
                    return AdBlocker.emptyHtml()
                }
                return null
            }
            return if (AdBlocker.shouldBlock(request.url, pageHost)) AdBlocker.emptyResponse(request) else null
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (request.isForMainFrame && request.hasGesture() && request.url.scheme?.startsWith("http") == true) {
                tab.loading = true
                tab.progress = 8
            }
            val uri = request.url
            val scheme = uri.scheme ?: ""
            val url = uri.toString()
            if (scheme == "http" || scheme == "https") {
                if (!request.isForMainFrame) return false
                val h = uri.host.orEmpty()
                if (settings.blockAds.value) {
                    if (AdBlocker.isBlockedHost(h)) {
                        if (tab.popupInit) mainHandler.post { closeTabs(listOf(tab.id), record = false) }
                        return true
                    }
                    if (settings.blockRedirects.value && !request.hasGesture() && !request.isRedirect &&
                        pageHost.isNotEmpty() && !tab.loading &&
                        registrable(h) != registrable(pageHost) &&
                        SystemClock.elapsedRealtime() - lastFinish > 800
                    ) return true
                }
                pageHost = hostOf(url)
                return false
            }
            if (scheme == "about" || scheme == "data" || scheme == "javascript" || scheme == "blob") return false
            if (!request.hasGesture()) return true
            return openExternal(view, url)
        }

        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
            tab.loading = true
            tab.started = true
            tab.header = 0f
            tab.padded = true
            tab.glassSite = false
            (view as? JefzWebView)?.setCards("")
            tab.covered = false
            tab.committed = false
            // Liquid: sembunyikan sampai theme terpasang, supaya latar bawaan web tidak berkedip
            if (settings.appTheme == AppTheme.LIQUID && url?.startsWith("http") == true) {
                view.alpha = 0.01f
                mainHandler.removeCallbacksAndMessages(view)
                mainHandler.postAtTime({ view.alpha = 1f }, view, SystemClock.uptimeMillis() + 4000)
            } else view.alpha = 1f
            tab.fabAdd = false
            tab.pull = 0f
            if (url != null && url.startsWith("http")) {
                tab.url = url
                pageHost = hostOf(url)
            }
            if (tab.scriptHandlers.isEmpty() && tab.scriptJs.isNotEmpty()) view.evaluateJavascript(tab.scriptJs, null)
            nav(view)
        }

        override fun onPageCommitVisible(view: WebView, url: String?) {
            tab.committed = true
            mainHandler.postAtTime({ view.alpha = 1f }, view, SystemClock.uptimeMillis() + 1200)
        }

        override fun onPageFinished(view: WebView, url: String?) {
            tab.loading = false
            tab.progress = 100
            tab.popupInit = false
            lastFinish = SystemClock.elapsedRealtime()
            nav(view)
            val u = url ?: return
            if (u.startsWith("http")) {
                data.addHistory(u, view.title.orEmpty())
                val cred = data.findCredential(hostOf(u))
                if (cred != null) view.evaluateJavascript(PageScripts.autofill(cred.user, cred.pass), null)
            }
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            if (url != null && url.startsWith("http")) {
                tab.url = url
                pageHost = hostOf(url)
            }
            nav(view)
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame && error.errorCode != ERROR_UNSUPPORTED_SCHEME) {
                val u = request.url.toString()
                view.loadDataWithBaseURL(u, errorHtml(u, error.description?.toString().orEmpty()), "text/html", "utf-8", u)
            }
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            (view.parent as? ViewGroup)?.removeView(view)
            view.destroy()
            tab.webView = null
            tab.scriptHandlers = emptyList()
            tab.loading = false
            tab.reloadKey++
            return true
        }
    }

    inner class JefzChrome(val tab: TabState) : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            tab.progress = newProgress
            if (newProgress >= 100) tab.loading = false
        }

        override fun onReceivedTitle(view: WebView, title: String?) {
            tab.title = title.orEmpty()
        }

        override fun onReceivedIcon(view: WebView, icon: Bitmap?) {
            tab.favicon = icon
        }

        override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
            if (!isUserGesture && settings.blockPopups.value) return false
            val nt = newTab(url = "", desktop = tab.desktop, parent = tab, activate = true)
            nt.started = true
            nt.popupInit = true
            val wv = webViewFor(nt, autoLoad = false)
            (resultMsg.obj as WebView.WebViewTransport).webView = wv
            resultMsg.sendToTarget()
            return true
        }

        override fun onCloseWindow(window: WebView) {
            val t = tabs.firstOrNull { it.webView === window } ?: return
            mainHandler.post { closeTabs(listOf(t.id)) }
        }

        override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
            val ok = fileChooser?.invoke(cb, params) ?: false
            if (!ok) cb.onReceiveValue(null)
            return true
        }

        override fun onJsAlert(view: WebView, url: String?, message: String?, result: JsResult): Boolean {
            if (tab.id != activeId) {
                result.cancel()
                return true
            }
            jsDialog?.result?.cancel()
            jsDialog = JsDlg(message.orEmpty(), false, result)
            return true
        }

        override fun onJsConfirm(view: WebView, url: String?, message: String?, result: JsResult): Boolean {
            if (tab.id != activeId) {
                result.cancel()
                return true
            }
            jsDialog?.result?.cancel()
            jsDialog = JsDlg(message.orEmpty(), true, result)
            return true
        }

        override fun onJsPrompt(view: WebView, url: String?, message: String?, defaultValue: String?, result: JsPromptResult): Boolean {
            result.cancel()
            return true
        }

        override fun onJsBeforeUnload(view: WebView, url: String?, message: String?, result: JsResult): Boolean {
            result.confirm()
            return true
        }

        override fun onPermissionRequest(request: PermissionRequest) {
            // hanya izinkan DRM (video berproteksi), sisanya tetap ditolak
            val drm = request.resources.filter { it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID }
            if (drm.isEmpty()) request.deny() else request.grant(drm.toTypedArray())
        }

        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            customCb?.onCustomViewHidden()
            customView = view
            customCb = callback
        }

        override fun onHideCustomView() {
            hideCustomView()
        }
    }

    fun clickPageFab(tab: TabState) {
        if (hostOf(tab.url) != JEFZ_HOST) return
        tab.webView?.evaluateJavascript("document.getElementById('fabAddNote').click()", null)
    }

    inner class Bridge(val tab: TabState) {
        @JavascriptInterface
        fun onTouchTop(canPull: Boolean) {
            (tab.webView as? JefzWebView)?.domCanPull = canPull
        }

        @JavascriptInterface
        fun onCards(data: String) {
            mainHandler.post {
                val ok = settings.appTheme == AppTheme.LIQUID && (isSearchPage(tab.url) || tab.glassSite)
                (tab.webView as? JefzWebView)?.setCards(if (ok) data else "")
            }
        }

        @JavascriptInterface
        fun onGlass(on: Boolean) {
            mainHandler.post {
                tab.glassSite = on && settings.appTheme == AppTheme.LIQUID
                if (!on && tab.committed) {
                    tab.webView?.alpha = 1f
                    tab.covered = true
                }
            }
        }

        @JavascriptInterface
        fun onReady() {
            mainHandler.post {
                if (!tab.committed) return@post
                tab.webView?.alpha = 1f
                tab.covered = true
            }
        }

        @JavascriptInterface
        fun onInset(padded: Boolean) {
            mainHandler.post { tab.padded = padded }
        }

        @JavascriptInterface
        fun onFab(visible: Boolean) {
            mainHandler.post { tab.fabAdd = visible && hostOf(tab.url) == JEFZ_HOST }
        }

        @JavascriptInterface
        fun onLogin(host: String, user: String, pass: String) {
            mainHandler.post {
                val h = hostOf(tab.url)
                if (h.isEmpty() || pass.isEmpty()) return@post
                val existing = data.credentials.firstOrNull { it.host == h && it.user == user }
                if (existing?.pass == pass) return@post
                pendingCred = PendingCred(h, user, pass)
            }
        }

        @JavascriptInterface
        fun onBlobStart() {
            if (SystemClock.elapsedRealtime() > blobUntil) return
            blobFile?.delete()
            blobFile = File(getApplication<Application>().cacheDir, "blob-${System.currentTimeMillis()}.part")
            blobUntil = SystemClock.elapsedRealtime() + 60_000
            mainHandler.post { toast("Mengunduh…") }
        }

        @JavascriptInterface
        fun onBlobChunk(base64: String) {
            val f = blobFile ?: return
            try {
                FileOutputStream(f, true).use { it.write(Base64.decode(base64, Base64.DEFAULT)) }
                blobUntil = SystemClock.elapsedRealtime() + 60_000
            } catch (_: Exception) {
                onBlobFail()
            }
        }

        @JavascriptInterface
        fun onBlobEnd(size: String, type: String) {
            val f = blobFile ?: return
            blobFile = null
            blobUntil = 0
            if (f.length() != size.toLongOrNull()) {
                f.delete()
                mainHandler.post { toast("Gagal menyimpan file: tidak lengkap") }
                return
            }
            val mime = type.ifBlank { blobMime }.ifBlank { "application/octet-stream" }
            val name = if (blobName.isBlank() || blobName.startsWith("downloadfile")) DownloadCenter.defaultName(mime) else blobName
            DownloadCenter.saveFile(name, mime, f)
        }

        @JavascriptInterface
        fun onBlobFail() {
            blobFile?.delete()
            blobFile = null
            blobUntil = 0
            mainHandler.post { toast("Gagal menyimpan file") }
        }
    }
}
