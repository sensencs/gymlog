package com.example.gymlog

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.decode.GifDecoder
import coil.memory.MemoryCache

/**
 * 显式给全局 Coil ImageLoader 注册 GifDecoder，确保 coil-gif 在所有机型上生效
 * （不仅依赖库的自动注册），并固定磁盘缓存目录，让旧版本缓存和后续更新共享。
 */
class GymLogApplication : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components {
                add(GifDecoder.Factory())
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.05)
                    .build()
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .crossfade(false)
            .build()
}
