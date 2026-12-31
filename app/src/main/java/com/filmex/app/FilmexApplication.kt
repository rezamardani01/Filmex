package com.filmex.app

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

class FilmexApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        Transfers.observeNetwork(this)
    }

    override fun newImageLoader(): ImageLoader {
        val lowRam = getSystemService(ActivityManager::class.java).isLowRamDevice
        val heap = Runtime.getRuntime().maxMemory()
        return ImageLoader.Builder(this)
            .apply {
                if (BuildConfig.APPLICATION_ID.endsWith(".preview")) {
                    okHttpClient { nonMediaClientBuilder().build() }
                }
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizeBytes(minOf(heap / 7, (if (lowRam) 20L else 48L) * 1024 * 1024).toInt())
                    .build()
            }
            .diskCache {
                DiskCache.Builder().directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes((if (lowRam) 48L else 100L) * 1024 * 1024).build()
            }
            .bitmapFactoryMaxParallelism(if (lowRam) 2 else 3)
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
            com.filmex.app.screens.trimArtwork()
        }
    }
}
