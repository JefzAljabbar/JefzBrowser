package com.jefz.browser

import android.app.Application

class JefzApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AdBlocker.load(this)
        DownloadCenter.init(this)
    }
}
