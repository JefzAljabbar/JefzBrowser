package com.jefz.browser.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jefz.browser.AppTheme
import com.jefz.browser.BrowserViewModel
import com.jefz.browser.Credential
import com.jefz.browser.DlState
import com.jefz.browser.DownloadCenter
import com.jefz.browser.DownloadItem
import com.jefz.browser.Screen
import com.jefz.browser.TabState
import com.jefz.browser.displayUrl
import com.jefz.browser.formatSize

/** Ruang di akhir daftar supaya item terakhir tidak tertutup navigation bar. */
@Composable
private fun navSpace(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Composable
fun ScreenScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.(top: Dp) -> Unit
) {
    val c = LocalJefz.current
    val density = LocalDensity.current
    val statusPx = statusTopPx()
    val barPx = with(density) { 56.dp.roundToPx() }
    val maxPx = statusPx + barPx
    var off by remember { mutableFloatStateOf(0f) }
    val scroll = remember(maxPx) { followScroll(maxPx.toFloat(), { off }) { off = it } }
    Box(Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)).nestedScroll(scroll)) {
        val topDp = with(density) { maxPx.toDp() }
        Column(Modifier.fillMaxSize().topGlass(c.isDark, WindowInsets.navigationBars.getBottom(density).toFloat()) { maxOf(maxPx - off, statusPx.toFloat()) }) { content(topDp) }
        Box(
            Modifier.fillMaxWidth().height(topDp).clipToBounds().statusGlass(c.isDark, statusPx.toFloat())
        ) {
            Column(Modifier.offset { IntOffset(0, statusPx - off.roundToInt().coerceIn(0, maxPx)) }) {
                Row(Modifier.fillMaxWidth().background(c.bg).height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = c.text)
                    }
                    Text(title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.weight(1f), maxLines = 1)
                    actions()
                }
            }
        }
    }
}

@Composable
private fun TopIcon(icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    val c = LocalJefz.current
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(40.dp)) {
        Icon(icon, null, tint = if (enabled) c.text else c.subtext.copy(alpha = 0.35f), modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun EmptyHint(text: String) {
    val c = LocalJefz.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(text, color = c.subtext) }
}

// ============================================================ TABS
@Composable
fun TabsScreen(vm: BrowserViewModel) {
    val c = LocalJefz.current
    var selectMode by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<Long>() }

    ScreenScaffold(
        title = "Tab (${vm.tabs.size})",
        onBack = { vm.screen = Screen.BROWSER },
        actions = {
            if (selectMode) {
                TopIcon(Icons.Default.SelectAll) { selected.clear(); selected.addAll(vm.tabs.map { it.id }) }
                TopIcon(Icons.Default.Delete, enabled = selected.isNotEmpty()) {
                    vm.closeTabs(selected.toList())
                    selected.clear()
                    selectMode = false
                }
                TopIcon(Icons.Default.Close) { selectMode = false; selected.clear() }
            } else {
                TopIcon(Icons.AutoMirrored.Filled.Undo, vm.canUndo) { vm.undo() }
                TopIcon(Icons.AutoMirrored.Filled.Redo, vm.canRedo) { vm.redo() }
                TopIcon(Icons.Default.CheckBox) { selectMode = true }
                TopIcon(Icons.Default.DeleteSweep) { vm.clearTabs() }
            }
        }
    ) { top ->
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 12.dp, top = top + 12.dp, end = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(vm.tabs, key = { it.id }) { t ->
                TabCard(vm, t, selectMode, t.id in selected) {
                    if (t.id in selected) selected.remove(t.id) else selected.add(t.id)
                }
            }
        }
        Button(
            onClick = { vm.newTab() },
            modifier = Modifier.fillMaxWidth().padding(12.dp).padding(bottom = navSpace()),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
        ) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(8.dp))
            Text("Tab baru")
        }
    }
}

@Composable
private fun TabCard(vm: BrowserViewModel, t: TabState, selectMode: Boolean, isSelected: Boolean, onToggle: () -> Unit) {
    val c = LocalJefz.current
    val shape = RoundedCornerShape(24.dp)
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { v ->
            if (v != SwipeToDismissBoxValue.Settled) {
                vm.closeTabs(listOf(t.id))
                true
            } else false
        },
        // bawaan terlalu peka (56dp): tab ikut tertutup saat cuma scroll agak miring
        positionalThreshold = { distance -> distance * 0.4f }
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = !selectMode,
        enableDismissFromEndToStart = !selectMode,
        backgroundContent = {
            // card kaca tembus pandang: latar merah hanya ada saat digeser
            if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(Modifier.fillMaxSize().clip(shape).background(Color(0xB3B3261E)).padding(horizontal = 20.dp), contentAlignment = Alignment.CenterEnd) {
                    Icon(Icons.Default.Delete, null, tint = Color.White)
                }
            }
        }
    ) {
        val active = t.id == vm.activeId
        Row(
            Modifier.fillMaxWidth().jefzCard(24.dp)
                .then(if (active) Modifier.border(2.dp, c.accent, shape) else Modifier)
                .clickable { if (selectMode) onToggle() else vm.selectTab(t.id) }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectMode) {
                Checkbox(
                    checked = isSelected, onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(checkedColor = c.accent, checkmarkColor = c.onAccent, uncheckedColor = c.subtext)
                )
            }
            Favicon(t, 24.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.label, color = c.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(displayUrl(t.url).ifBlank { "Halaman kosong" }, color = c.subtext, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (t.pinned) Icon(Icons.Default.PushPin, null, tint = c.accent, modifier = Modifier.size(16.dp))
            if (!selectMode) {
                IconButton(onClick = { vm.closeTabs(listOf(t.id)) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, null, tint = c.subtext)
                }
            }
        }
    }
}

// ============================================================ DOWNLOADS
@Composable
fun DownloadsScreen(vm: BrowserViewModel) {
    val c = LocalJefz.current
    val ctx = LocalContext.current
    ScreenScaffold("Download", { vm.screen = Screen.BROWSER }, actions = {
        TopIcon(Icons.Default.DeleteSweep) { DownloadCenter.clearFinished() }
    }) { top ->
        if (DownloadCenter.items.isEmpty()) {
            EmptyHint("Belum ada unduhan")
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 12.dp, top = top + 12.dp, end = 12.dp, bottom = 12.dp + navSpace()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DownloadCenter.items, key = { it.id }) { d -> DownloadRow(d, ctx) }
            }
        }
    }
}

@Composable
private fun DownloadRow(d: DownloadItem, ctx: android.content.Context) {
    val c = LocalJefz.current
    Column(
        Modifier.fillMaxWidth().jefzCard(24.dp)
            .clickable { DownloadCenter.open(ctx, d) }
            .padding(12.dp)
    ) {
        Text(d.fileName, color = c.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        val status = when (d.state) {
            DlState.QUEUED -> "Menunggu…"
            DlState.RUNNING -> "${formatSize(d.done)} / ${formatSize(d.total)} • ${formatSize(d.speed)}/s"
            DlState.PAUSED -> "Dijeda • ${formatSize(d.done)} / ${formatSize(d.total)}"
            DlState.DONE -> "Selesai • ${formatSize(d.total.coerceAtLeast(d.done))}"
            DlState.FAILED -> "Gagal: ${d.error}"
            DlState.CANCELED -> "Dibatalkan"
        }
        Text(status, color = if (d.state == DlState.FAILED) Color(0xFFFF8A80) else c.subtext, fontSize = 12.sp)
        if (d.state == DlState.RUNNING || d.state == DlState.PAUSED || d.state == DlState.QUEUED) {
            Spacer(Modifier.height(8.dp))
            if (d.total > 0) {
                LinearProgressIndicator(
                    progress = { (d.done.toFloat() / d.total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp), color = c.accent, trackColor = c.outline
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(4.dp), color = c.accent, trackColor = c.outline)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            when (d.state) {
                DlState.RUNNING, DlState.QUEUED -> {
                    TopIcon(Icons.Default.Pause) { DownloadCenter.pause(d) }
                    TopIcon(Icons.Default.Cancel) { DownloadCenter.cancel(d) }
                }
                DlState.PAUSED -> {
                    TopIcon(Icons.Default.PlayArrow) { DownloadCenter.resume(d) }
                    TopIcon(Icons.Default.Cancel) { DownloadCenter.cancel(d) }
                }
                DlState.FAILED, DlState.CANCELED -> {
                    TopIcon(Icons.Default.Refresh) { DownloadCenter.resume(d) }
                    TopIcon(Icons.Default.Delete) { DownloadCenter.remove(d) }
                }
                DlState.DONE -> {
                    TopIcon(Icons.AutoMirrored.Filled.OpenInNew) { DownloadCenter.open(ctx, d) }
                    TopIcon(Icons.Default.Delete) { DownloadCenter.remove(d) }
                }
            }
        }
    }
}

// ============================================================ HISTORY
@Composable
fun HistoryScreen(vm: BrowserViewModel) {
    val c = LocalJefz.current
    var q by remember { mutableStateOf("") }
    ScreenScaffold("History", { vm.screen = Screen.BROWSER }, actions = {
        TopIcon(Icons.Default.DeleteSweep) { vm.data.clearHistory() }
    }) { top ->
        val list = vm.data.history.filter { q.isBlank() || it.title.contains(q, true) || it.url.contains(q, true) }.take(300)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 12.dp, top = top + 12.dp, end = 12.dp, bottom = 12.dp + navSpace()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "cari") { SearchBox(q) { q = it } }
            if (list.isEmpty()) {
                item(key = "kosong") { Text("Riwayat kosong", color = c.subtext, modifier = Modifier.padding(16.dp)) }
            }
            items(list, key = { it.url + it.time }) { h ->
                Row(
                    Modifier.fillMaxWidth().jefzCard(22.dp, solid = Color.Transparent).clickable { vm.openInActive(h.url) }
                        .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(h.title, color = c.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(displayUrl(h.url), color = c.subtext, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TopIcon(Icons.Default.Close) { vm.data.removeHistory(h) }
                }
            }
        }
    }
}

@Composable
private fun SearchBox(value: String, onChange: (String) -> Unit) {
    val c = LocalJefz.current
    Box(
        Modifier.fillMaxWidth().height(44.dp).jefzCard(22.dp, solid = c.surface).padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) Text("Cari…", color = c.subtext, fontSize = 14.sp)
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = true,
            textStyle = TextStyle(color = c.text, fontSize = 14.sp), cursorBrush = SolidColor(c.accent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ============================================================ BOOKMARKS
@Composable
fun BookmarksScreen(vm: BrowserViewModel) {
    val c = LocalJefz.current
    ScreenScaffold("Bookmark", { vm.screen = Screen.BROWSER }) { top ->
        if (vm.data.bookmarks.isEmpty()) {
            EmptyHint("Belum ada bookmark.\nTekan ikon bintang di address bar.")
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 12.dp, top = top + 12.dp, end = 12.dp, bottom = 12.dp + navSpace()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.data.bookmarks.toList(), key = { it.url }) { b ->
                    Row(
                        Modifier.fillMaxWidth().jefzCard(22.dp, solid = Color.Transparent).clickable { vm.openInActive(b.url) }.padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(b.title, color = c.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(displayUrl(b.url), color = c.subtext, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        TopIcon(Icons.Default.Delete) { vm.data.removeBookmark(b) }
                    }
                }
            }
        }
    }
}

// ============================================================ PASSWORDS
@Composable
fun PasswordsScreen(vm: BrowserViewModel) {
    val c = LocalJefz.current
    ScreenScaffold("Password tersimpan", { vm.screen = Screen.BROWSER }) { top ->
        if (vm.data.credentials.isEmpty()) {
            EmptyHint("Belum ada kata sandi tersimpan")
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 12.dp, top = top + 12.dp, end = 12.dp, bottom = 12.dp + navSpace()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.data.credentials.toList(), key = { it.host + it.user }) { cr -> CredentialRow(vm, cr) }
            }
        }
    }
}

@Composable
private fun CredentialRow(vm: BrowserViewModel, cr: Credential) {
    val c = LocalJefz.current
    val clip = LocalClipboardManager.current
    var show by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().jefzCard(24.dp).padding(14.dp)) {
        Text(cr.host, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(cr.user.ifBlank { "(tanpa nama pengguna)" }, color = c.subtext, fontSize = 13.sp)
        Text(if (show) cr.pass else "••••••••••", color = c.text, fontSize = 14.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TopIcon(if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility) { show = !show }
            TopIcon(Icons.Default.ContentCopy) { clip.setText(AnnotatedString(cr.pass)); vm.toast("Kata sandi disalin") }
            TopIcon(Icons.Default.Delete) { vm.data.removeCredential(cr) }
        }
    }
}

// ============================================================ SETTINGS
@Composable
private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalJefz.current
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 15.sp)
            if (sub.isNotEmpty()) Text(sub, color = c.subtext, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = c.onAccent))
    }
}

@Composable
private fun SectionTitle(t: String) {
    val c = LocalJefz.current
    Text(t, color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 6.dp))
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalJefz.current
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = c.accent, selectedLabelColor = c.onAccent,
            containerColor = c.surfaceHigh, labelColor = c.text
        )
    )
}

@Composable
fun SettingsScreen(vm: BrowserViewModel) {
    val c = LocalJefz.current
    val s = vm.settings
    ScreenScaffold("Setting", { vm.screen = Screen.BROWSER }) { top ->
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(top))
            SectionTitle("TEMA")
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTheme.values().forEach { t -> Chip(t.label, s.appTheme == t) { s.theme.set(t.name) } }
            }

            SectionTitle("BLOKIR IKLAN")
            SwitchRow("Blokir iklan", "Iklan, tracker, dan skrip iklan diblokir diam-diam", s.blockAds.value) { s.blockAds.set(it); vm.onSettingsChanged() }
            SwitchRow("Blokir popup & tab otomatis", "Tab/jendela baru tanpa sentuhan Anda ditolak", s.blockPopups.value) { s.blockPopups.set(it); vm.onSettingsChanged() }
            SwitchRow("Blokir redirect otomatis", "Loncat ke situs lain tanpa sentuhan dibatalkan", s.blockRedirects.value) { s.blockRedirects.set(it) }
            SwitchRow("Mode anti-deteksi", "Samarkan pemblokir agar situs tidak menyadarinya", s.antiDetect.value) { s.antiDetect.set(it); vm.onSettingsChanged() }

            SectionTitle("BROWSING")
            SwitchRow("Cookie pihak ketiga", "", s.thirdPartyCookies.value) { s.thirdPartyCookies.set(it); vm.onSettingsChanged() }
            SwitchRow("Gelapkan situs tanpa mode gelap", "Matikan kalau warna suatu situs terlihat aneh", s.forceDark.value) { s.forceDark.set(it); vm.onSettingsChanged() }
            Text("Mesin pencari", color = c.text, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 6.dp))
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("google" to "Google", "duckduckgo" to "DuckDuckGo", "bing" to "Bing", "brave" to "Brave").forEach { (k, l) ->
                    Chip(l, s.searchEngine.value == k) { s.searchEngine.set(k) }
                }
            }

            SectionTitle("DOWNLOAD")
            Text("Koneksi paralel per file", color = c.text, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4, 8, 16).forEach { n -> Chip("$n", s.connections.value == n) { s.connections.set(n); vm.onSettingsChanged() } }
            }

            SectionTitle("HAPUS DATA")
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.data.clearHistory(); vm.toast("Riwayat dihapus") }) { Text("Riwayat", color = c.text) }
                OutlinedButton(onClick = { vm.clearCache() }) { Text("Cache", color = c.text) }
                OutlinedButton(onClick = { vm.clearCookies() }) { Text("Cookie", color = c.text) }
            }
            Spacer(Modifier.height(32.dp + navSpace()))
        }
    }
}
