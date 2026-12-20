package dev.rajab.mobiledesk

import android.app.Application

class MobileDeskApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // GeckoView runs web content in extra processes of this app, which also create an
        // Application; only the main process runs the browser and its UI.
        if (getProcessName() != packageName) return
        container = AppContainer(this)
    }
}
