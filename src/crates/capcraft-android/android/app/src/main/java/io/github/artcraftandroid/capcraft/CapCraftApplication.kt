package io.github.artcraftandroid.capcraft

import android.app.Application
import android.content.ComponentCallbacks2
import android.system.Os
import io.github.artcraftandroid.capcraft.core.init
import io.github.artcraftandroid.capcraft.core.trimMemory
import io.github.artcraftandroid.capcraft.ui.editor.Thumbs
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class CapCraftApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The engine, started once per process on a background thread. */
    val engine: Deferred<Result<Unit>> by lazy {
        scope.async {
            runCatching {
                // Rust's temporary folder and home on Android are not the app's own: point them at
                // it before the library first reads them.
                Os.setenv("TMPDIR", cacheDir.absolutePath, true)
                Os.setenv("HOME", filesDir.absolutePath, true)
                File(cacheDir, "exports").mkdirs()
                init(filesDir.absolutePath, cacheDir.absolutePath)
                NativeContext.start(this@CapCraftApplication)
                engineLoaded = true
            }
        }
    }

    @Volatile
    private var engineLoaded = false

    override fun onCreate() {
        super.onCreate()
        Thumbs.configure(Runtime.getRuntime().maxMemory())
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        val lowForeground = level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
        val hidden = level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        if (hidden || lowForeground) {
            Thumbs.trim(clearAll = hidden)
            if (engineLoaded) {
                scope.launch { runCatching { trimMemory() } }
            }
        }
    }
}
