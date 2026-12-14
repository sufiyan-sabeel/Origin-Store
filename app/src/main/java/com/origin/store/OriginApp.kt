package com.origin.store

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.allowRgb565
import coil3.request.crossfade
import com.origin.store.data.Device
import com.origin.store.data.Net
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.origin.store.ui.Store
import java.util.concurrent.TimeUnit

class OriginApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        // Before anything can read them: after process death Android restores the activity with saved state, which skips
        // the code path that used to create them, and the first settings read on start crashed the launch
        Store.init(this); com.origin.store.platform.Downloads.attach(this)
        com.origin.store.platform.OriginSounds.init(this)
        Net.init(this)
        Device.isTv = getSystemService(android.app.UiModeManager::class.java)?.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION ||
            packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
        val am = getSystemService(android.app.ActivityManager::class.java)
        Device.lowEnd = am.isLowRamDevice || android.app.ActivityManager.MemoryInfo().also(am::getMemoryInfo).totalMem < 4L * 1024 * 1024 * 1024
    }

    /** Remote images fade in, except in Lite (which also enables RGB565 for opaque images to cut RAM). Applies on the next start. */
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        Store.init(this); val perf = Store.settings.value.perf
        return ImageLoader.Builder(context).crossfade(if (perf == "lite") 0 else 150)
            .allowRgb565(perf == "lite")
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, when (perf) { "lite" -> .14; "boost" -> .32; else -> .24 }).build() }
            // Images go through Origin's DNS fallback too, without the 8 second whole-call cap that big screenshots on slow data would hit
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { Net.client.newBuilder().callTimeout(0, TimeUnit.MILLISECONDS).readTimeout(20, TimeUnit.SECONDS).build() })) }.build()
    }
}
