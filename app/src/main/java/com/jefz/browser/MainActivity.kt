package com.jefz.browser

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.jefz.browser.ui.BrowserRoot

class MainActivity : ComponentActivity() {
    private val vm: BrowserViewModel by viewModels()
    private var fileCb: ValueCallback<Array<Uri>>? = null

    private val fileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res.resultCode, res.data))
        fileCb = null
    }

    private val credLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) {
            vm.passwordsUnlocked = true
            vm.screen = Screen.PASSWORDS
        }
    }

    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        vm.attach(this)

        vm.fileChooser = { cb, params ->
            fileCb?.onReceiveValue(null)
            fileCb = cb
            try {
                fileLauncher.launch(params.createIntent())
                true
            } catch (e: Exception) {
                fileCb = null
                false
            }
        }
        vm.requestUnlock = {
            val km = getSystemService(KeyguardManager::class.java)
            val i = if (km != null && km.isDeviceSecure) {
                km.createConfirmDeviceCredentialIntent("Kata sandi tersimpan", "Verifikasi untuk membuka")
            } else null
            if (i != null) {
                credLauncher.launch(i)
            } else {
                vm.passwordsUnlocked = true
                vm.screen = Screen.PASSWORDS
            }
        }

        val perms = ArrayList<String>()
        if (Build.VERSION.SDK_INT >= 33) perms.add(android.Manifest.permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT <= 28) perms.add(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        if (perms.isNotEmpty()) permLauncher.launch(perms.toTypedArray())

        if (savedInstanceState == null) {
            vm.handleIntent(intent)
            openDownload(intent)
        }
        setContent { BrowserRoot(vm) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vm.handleIntent(intent)
        openDownload(intent)
    }

    /** Ketuk notifikasi "Unduhan selesai" langsung membuka file-nya. */
    private fun openDownload(i: Intent?) {
        val id = i?.getLongExtra(DownloadCenter.EXTRA_OPEN, -1L) ?: -1L
        val item = DownloadCenter.items.firstOrNull { it.id == id } ?: return
        i?.removeExtra(DownloadCenter.EXTRA_OPEN)
        vm.screen = Screen.DOWNLOADS
        DownloadCenter.open(this, item)
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    override fun onStop() {
        super.onStop()
        vm.onStop()
    }

    override fun onDestroy() {
        vm.detach(this)
        super.onDestroy()
    }
}
