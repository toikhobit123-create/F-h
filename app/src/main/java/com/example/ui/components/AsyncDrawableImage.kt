package com.example.ui.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

internal fun calculateInSampleSize(
    srcWidth: Int,
    srcHeight: Int,
    reqWidth: Int,
    reqHeight: Int
): Int {
    if (srcWidth <= 0 || srcHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
    var inSampleSize = 1
    if (srcHeight > reqHeight || srcWidth > reqWidth) {
        val halfHeight = srcHeight / 2
        val halfWidth = srcWidth / 2
        while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}

internal fun quantizeTargetDim(px: Int, maxDim: Int = 1440): Int {
    if (px <= 0) return 64
    val clamped = px.coerceIn(64, maxDim)
    return (((clamped + 63) / 64) * 64).coerceAtMost(maxDim)
}

internal fun preferredBitmapConfigForMime(mimeType: String?): Bitmap.Config {
    return if (mimeType.equals("image/jpeg", ignoreCase = true)) {
        Bitmap.Config.RGB_565
    } else {
        Bitmap.Config.ARGB_8888
    }
}

private data class CachedDecodedDrawable(
    val imageBitmap: ImageBitmap,
    val byteCount: Int
)

private object AsyncDrawableCache {
    private val maxCacheKb: Int = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L)
        .toInt()
        .coerceIn(8 * 1024, 32 * 1024)

    private val memoryCache = object : LruCache<String, CachedDecodedDrawable>(maxCacheKb) {
        override fun sizeOf(key: String, value: CachedDecodedDrawable): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    private val nonBitmapResIds = ConcurrentHashMap<Int, Boolean>()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val decodeDispatcher = Dispatchers.IO.limitedParallelism(4)

    fun cacheKey(@DrawableRes resId: Int, widthPx: Int, heightPx: Int): String =
        "${resId}_${widthPx}x${heightPx}"

    fun getCached(key: String): ImageBitmap? = memoryCache.get(key)?.imageBitmap

    fun isKnownNonBitmap(@DrawableRes resId: Int): Boolean = nonBitmapResIds.containsKey(resId)

    suspend fun loadOrDecode(
        resources: Resources,
        @DrawableRes resId: Int,
        reqWidth: Int,
        reqHeight: Int
    ): ImageBitmap? {
        val key = cacheKey(resId, reqWidth, reqHeight)
        memoryCache.get(key)?.let { return it.imageBitmap }
        if (nonBitmapResIds.containsKey(resId)) return null

        return withContext(decodeDispatcher) {
            memoryCache.get(key)?.let { return@withContext it.imageBitmap }
            if (nonBitmapResIds.containsKey(resId)) return@withContext null

            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeResource(resources, resId, boundsOptions)
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                nonBitmapResIds[resId] = true
                return@withContext null
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(
                    srcWidth = boundsOptions.outWidth,
                    srcHeight = boundsOptions.outHeight,
                    reqWidth = reqWidth,
                    reqHeight = reqHeight
                )
                inPreferredConfig = preferredBitmapConfigForMime(boundsOptions.outMimeType)
                inScaled = false
            }

            val decoded = BitmapFactory.decodeResource(resources, resId, decodeOptions)
                ?: run {
                    nonBitmapResIds[resId] = true
                    return@withContext null
                }

            val imageBitmap = decoded.asImageBitmap()
            memoryCache.put(
                key,
                CachedDecodedDrawable(
                    imageBitmap = imageBitmap,
                    byteCount = decoded.allocationByteCount
                )
            )
            imageBitmap
        }
    }
}

@Composable
fun AsyncDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = null,
    placeholderColor: Color = Color.Transparent
) {
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            modifier = modifier,
            alignment = alignment,
            contentScale = contentScale,
            alpha = alpha,
            colorFilter = colorFilter
        )
        return
    }

    val context = LocalContext.current
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = alignment
    ) {
        val rawWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else 720
        val rawHeight = if (constraints.hasBoundedHeight) constraints.maxHeight else 720
        val reqWidth = quantizeTargetDim(rawWidth)
        val reqHeight = quantizeTargetDim(rawHeight)
        val cacheKey = remember(resId, reqWidth, reqHeight) {
            AsyncDrawableCache.cacheKey(resId, reqWidth, reqHeight)
        }

        val immediateCached = remember(cacheKey) { AsyncDrawableCache.getCached(cacheKey) }
        var decodedBitmap by remember(cacheKey) { mutableStateOf(immediateCached) }
        var isNonBitmap by remember(resId) { mutableStateOf(AsyncDrawableCache.isKnownNonBitmap(resId)) }

        LaunchedEffect(cacheKey, isNonBitmap) {
            if (decodedBitmap == null && !isNonBitmap) {
                val loaded = AsyncDrawableCache.loadOrDecode(
                    resources = context.resources,
                    resId = resId,
                    reqWidth = reqWidth,
                    reqHeight = reqHeight
                )
                if (loaded != null) {
                    decodedBitmap = loaded
                } else {
                    isNonBitmap = true
                }
            }
        }

        val innerModifier = when {
            constraints.hasFixedWidth && constraints.hasFixedHeight -> Modifier.fillMaxSize()
            constraints.hasFixedWidth -> Modifier.fillMaxWidth()
            constraints.hasFixedHeight -> Modifier.fillMaxHeight()
            else -> Modifier
        }

        val readyBitmap = decodedBitmap
        when {
            readyBitmap != null -> {
                Image(
                    bitmap = readyBitmap,
                    contentDescription = contentDescription,
                    modifier = innerModifier,
                    alignment = alignment,
                    contentScale = contentScale,
                    alpha = alpha,
                    colorFilter = colorFilter
                )
            }
            isNonBitmap -> {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = contentDescription,
                    modifier = innerModifier,
                    alignment = alignment,
                    contentScale = contentScale,
                    alpha = alpha,
                    colorFilter = colorFilter
                )
            }
            else -> {
                if (placeholderColor != Color.Transparent) {
                    Box(modifier = innerModifier.background(placeholderColor))
                } else {
                    Spacer(modifier = innerModifier)
                }
            }
        }
    }
}
