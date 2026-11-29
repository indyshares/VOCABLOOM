package com.example.data.mascot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Memory-bounded LRU cache for character base layers, sprite sheets, and cosmetic PNG assets.
 * Decodes lazily on demand (never preloads all 200+ items into RAM) and supports offline loading
 * from installed Source Game directories first, then bundled assets/source_game/.
 */
class CharacterAssetCache(
    private val context: Context
) {
    private val maxCacheBytes = ((Runtime.getRuntime().maxMemory() / 16L)
        .coerceIn(4L * 1024L * 1024L, 16L * 1024L * 1024L)).toInt()

    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val imageBitmapCache = object : LruCache<String, ImageBitmap>(64) {}

    private val sourceModuleRoots = listOf(
        "source_game_core",
        "source_game_cosmetics",
        "source_game_animations",
        "source_game_effects",
        "source_game_scenes"
    )

    fun assetExists(relativePath: String?): Boolean {
        if (relativePath.isNullOrBlank()) return false
        if (relativePath.startsWith("vector://") || relativePath.startsWith("theme://")) return false
        val normalized = relativePath.removePrefix("assets://").removePrefix("source_game/")

        for (mod in sourceModuleRoots) {
            val diskFile = File(context.filesDir, "source_game/$mod/active/$normalized")
            if (diskFile.exists() && diskFile.isFile && diskFile.length() > 0L) return true
        }
        return try {
            context.assets.open("source_game/$normalized").use { true }
        } catch (_: Exception) {
            false
        }
    }

    fun getCachedImageBitmap(relativePath: String?): ImageBitmap? {
        if (relativePath.isNullOrBlank()) return null
        val key = relativePath.removePrefix("assets://").removePrefix("source_game/")
        return imageBitmapCache.get(key)
    }

    fun loadBitmapSync(relativePath: String?): Bitmap? {
        if (relativePath.isNullOrBlank()) return null
        if (relativePath.startsWith("vector://") || relativePath.startsWith("theme://")) return null
        val key = relativePath.removePrefix("assets://").removePrefix("source_game/")
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val decodeOptions = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        // 1. Prefer downloaded/installed Source Game package on internal storage
        for (mod in sourceModuleRoots) {
            val diskFile = File(context.filesDir, "source_game/$mod/active/$key")
            if (diskFile.exists() && diskFile.isFile) {
                val decoded = BitmapFactory.decodeFile(diskFile.absolutePath, decodeOptions)
                if (decoded != null) {
                    bitmapCache.put(key, decoded)
                    return decoded
                }
            }
        }

        // 2. Fallback to bundled offline APK assets
        return try {
            context.assets.open("source_game/$key").use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)?.also { decoded ->
                    bitmapCache.put(key, decoded)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun loadImageBitmapSync(relativePath: String?): ImageBitmap? {
        if (relativePath.isNullOrBlank()) return null
        val key = relativePath.removePrefix("assets://").removePrefix("source_game/")
        imageBitmapCache.get(key)?.let { return it }
        val bmp = loadBitmapSync(key) ?: return null
        val img = bmp.asImageBitmap()
        imageBitmapCache.put(key, img)
        return img
    }

    fun clear() {
        imageBitmapCache.evictAll()
        bitmapCache.evictAll()
    }

    companion object {
        @Volatile
        private var sharedInstance: CharacterAssetCache? = null

        fun getInstance(context: Context): CharacterAssetCache {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: CharacterAssetCache(context.applicationContext).also {
                    sharedInstance = it
                }
            }
        }
    }
}

@Composable
fun rememberMascotAssetImage(relativePath: String?): ImageBitmap? {
    val context = LocalContext.current
    val cache = remember(context) { CharacterAssetCache.getInstance(context) }
    var image by remember(relativePath) {
        mutableStateOf(cache.getCachedImageBitmap(relativePath))
    }

    LaunchedEffect(relativePath) {
        if (relativePath.isNullOrBlank() ||
            relativePath.startsWith("vector://") ||
            relativePath.startsWith("theme://")
        ) {
            image = null
            return@LaunchedEffect
        }
        val cached = cache.getCachedImageBitmap(relativePath)
        if (cached != null) {
            image = cached
        } else {
            val loaded = withContext(Dispatchers.IO) {
                cache.loadImageBitmapSync(relativePath)
            }
            image = loaded
        }
    }
    return image
}
